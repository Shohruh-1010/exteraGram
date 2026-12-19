package com.exteragram.messenger.obsidian

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesStorage
import org.telegram.messenger.UserConfig
import org.telegram.messenger.Utilities
import org.telegram.tgnet.TLRPC
import org.telegram.ui.LaunchActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object ObsidianSpy {

    private val prefs: SharedPreferences by lazy {
        ApplicationLoader.applicationContext.getSharedPreferences("obsidian_spy", Context.MODE_PRIVATE)
    }

    private val deletedSet = LinkedHashSet<String>()
    @Volatile
    private var deletedLoaded = false

    private const val MAX_DELETED_CACHE = 1500
    private const val EDIT_SEP = "\u001e"
    private const val TS_SEP = "\u001f"

    private fun ensureDeletedLoaded() {
        if (deletedLoaded) return
        deletedLoaded = true
        val saved = prefs.getString("deleted_ids", null)
        if (!saved.isNullOrEmpty()) {
            for (item in saved.split(',')) {
                val clean = item.trim()
                if (clean.isNotEmpty()) {
                    deletedSet.add(clean)
                }
            }
        }
    }

    private fun persistDeletedLocked() {
        while (deletedSet.size > MAX_DELETED_CACHE) {
            val it = deletedSet.iterator()
            if (it.hasNext()) {
                it.next()
                it.remove()
            }
        }
        prefs.edit().putString("deleted_ids", deletedSet.joinToString(",")).apply()
    }

    @JvmStatic
    fun isExcluded(dialogId: Long): Boolean {
        if (dialogId == 0L) return false
        val raw = ObsidianConfig.spyExclusions.trim()
        if (raw.isEmpty()) return false
        val absId = abs(dialogId).toString()
        val parts = raw.split(',', ';', ' ', '\n', '\t')
        for (part in parts) {
            val clean = part.trim()
            if (clean.isEmpty()) continue
            val norm = clean.removePrefix("-100").removePrefix("-")
            if (clean == dialogId.toString() || norm == absId) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun shouldKeepDeleted(dialogId: Long, msgIds: List<Int>?): Boolean {
        return shouldKeepDeleted(UserConfig.selectedAccount, dialogId, msgIds)
    }

    @JvmStatic
    fun shouldKeepDeleted(currentAccount: Int, dialogId: Long, msgIds: List<Int>?): Boolean {
        if (!ObsidianConfig.antiDeleteEnabled || isExcluded(dialogId)) {
            return false
        }
        if (msgIds != null && msgIds.isNotEmpty()) {
            synchronized(deletedSet) {
                ensureDeletedLoaded()
                for (id in msgIds) {
                    val key = "$dialogId:$id"
                    deletedSet.remove(key)
                    deletedSet.add(key)
                }
                persistDeletedLocked()
            }
            requestUiRefresh()
            val idsCopy = ArrayList(msgIds)
            if (dialogId == 0L || ObsidianConfig.spySaveAttachments) {
                Utilities.globalQueue.postRunnable {
                    processDeletedMessagesAsync(currentAccount, dialogId, idsCopy)
                }
            }
        }
        return true
    }

    private fun processDeletedMessagesAsync(currentAccount: Int, dialogId: Long, msgIds: ArrayList<Int>) {
        try {
            val msgs = MessagesStorage.getInstance(currentAccount).obsidianGetMessagesForSpy(dialogId, msgIds)
            if (msgs == null || msgs.isEmpty()) return
            var changed = false
            val mediaDir = if (ObsidianConfig.spySaveAttachments) getMediaDir() else null
            for (msg in msgs) {
                val realDid = try { MessageObject.getDialogId(msg) } catch (_: Throwable) { dialogId }
                if (dialogId == 0L && realDid != 0L) {
                    synchronized(deletedSet) {
                        ensureDeletedLoaded()
                        deletedSet.remove("0:${msg.id}")
                        if (!isExcluded(realDid)) {
                            val k = "$realDid:${msg.id}"
                            deletedSet.remove(k)
                            deletedSet.add(k)
                        }
                        changed = true
                    }
                }
                if (mediaDir != null && !isExcluded(realDid) && msg.media != null && msg.media !is TLRPC.TL_messageMediaEmpty) {
                    try {
                        val f = FileLoader.getInstance(currentAccount).getPathToMessage(msg)
                        if (f != null && f.exists() && f.isFile && f.length() > 0L) {
                            copyToMediaDir(mediaDir, f, "msg_${realDid}_${msg.id}_${f.name}")
                        } else if (!msg.attachPath.isNullOrEmpty()) {
                            val af = File(msg.attachPath)
                            if (af.exists() && af.isFile && af.length() > 0L) {
                                copyToMediaDir(mediaDir, af, "msg_${realDid}_${msg.id}_${af.name}")
                            }
                        }
                    } catch (_: Throwable) {}
                }
            }
            if (changed) {
                synchronized(deletedSet) {
                    persistDeletedLocked()
                }
                requestUiRefresh()
            }
            if (mediaDir != null) {
                enforceMediaLimit(mediaDir)
            }
        } catch (_: Throwable) {}
    }

    private fun requestUiRefresh() {
        AndroidUtilities.runOnUIThread {
            try {
                val frag = LaunchActivity.getLastFragment()
                frag?.fragmentView?.let { invalidateTree(it) }
            } catch (_: Throwable) {}
        }
    }

    private fun invalidateTree(v: View) {
        v.invalidate()
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                invalidateTree(v.getChildAt(i))
            }
        }
    }

    @JvmStatic
    fun isDeleted(dialogId: Long, msgId: Int): Boolean {
        return isDeleted(dialogId, msgId, false)
    }

    @JvmStatic
    fun isDeleted(dialogId: Long, msgId: Int, isChannel: Boolean): Boolean {
        synchronized(deletedSet) {
            ensureDeletedLoaded()
            if (deletedSet.contains("$dialogId:$msgId")) return true
            if (!isChannel && deletedSet.contains("0:$msgId")) return true
            return false
        }
    }

    // --- Save Attachments ---
    private fun getMediaDir(): File {
        val ctx = ApplicationLoader.applicationContext
        val base = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        val dir = File(base, "obsidian_spy_media")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun getMediaLimitBytes(): Long = when (ObsidianConfig.spyAttachmentsLimitIndex) {
        0 -> 300L * 1024L * 1024L
        1 -> 1024L * 1024L * 1024L
        2 -> 2L * 1024L * 1024L * 1024L
        3 -> 5L * 1024L * 1024L * 1024L
        4 -> 16L * 1024L * 1024L * 1024L
        else -> Long.MAX_VALUE
    }

    private fun copyToMediaDir(dir: File, src: File, targetName: String) {
        val safeName = targetName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val dst = File(dir, safeName)
        if (dst.exists() && dst.length() == src.length()) return
        try {
            src.inputStream().use { inp ->
                dst.outputStream().use { out ->
                    inp.copyTo(out)
                }
            }
        } catch (_: Throwable) {
            try { if (dst.exists()) dst.delete() } catch (_: Throwable) {}
        }
    }

    private fun enforceMediaLimit(dir: File) {
        val limit = getMediaLimitBytes()
        if (limit == Long.MAX_VALUE) return
        val files = dir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() }?.toMutableList() ?: return
        var total = files.sumOf { it.length() }
        var idx = 0
        while (total > limit && idx < files.size) {
            val f = files[idx++]
            val len = f.length()
            if (f.delete()) {
                total -= len
            }
        }
    }

    @JvmStatic
    fun backupFilesBeforeDelete(files: List<File>?) {
        if (!ObsidianConfig.spySaveAttachments || files.isNullOrEmpty()) return
        val copyList = ArrayList(files)
        Utilities.globalQueue.postRunnable {
            try {
                val dir = getMediaDir()
                for (f in copyList) {
                    if (f.exists() && f.isFile && f.length() > 0L) {
                        copyToMediaDir(dir, f, "del_${f.length()}_${f.name}")
                    }
                }
                enforceMediaLimit(dir)
            } catch (_: Throwable) {}
        }
    }

    @JvmStatic
    fun showAttachmentsFolderDialog(ctx: Context) {
        val dir = getMediaDir()
        val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
        val totalBytes = files.sumOf { it.length() }
        val sizeStr = if (totalBytes >= 1024L * 1024L * 1024L) {
            String.format(Locale.US, "%.2f GB", totalBytes / (1024.0 * 1024.0 * 1024.0))
        } else {
            String.format(Locale.US, "%.2f MB", totalBytes / (1024.0 * 1024.0))
        }
        val limitLabels = arrayOf("300 MB", "1 GB", "2 GB", "5 GB", "16 GB", "Cheksiz")
        val limitLabel = limitLabels[ObsidianConfig.spyAttachmentsLimitIndex.coerceIn(0, limitLabels.lastIndex)]
        AlertDialog.Builder(ctx)
            .setTitle("Attachments Folder")
            .setMessage("Papka:\n${dir.absolutePath}\n\nFayllar soni: ${files.size}\nHajmi: $sizeStr\nChegara: $limitLabel")
            .setPositiveButton("OK", null)
            .setNeutralButton("Tozalash") { _, _ ->
                for (f in files) {
                    try { f.delete() } catch (_: Throwable) {}
                }
                Toast.makeText(ctx, "Saqlangan fayllar tozalandi", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    // --- Edit History (Variant 1: current on top, previous below) ---
    private fun parseEntry(raw: String): Pair<Int, String> {
        val idx = raw.indexOf(TS_SEP)
        if (idx > 0) {
            val ts = raw.substring(0, idx).toIntOrNull() ?: 0
            return ts to raw.substring(idx + 1)
        }
        return 0 to raw
    }

    private fun loadEditEntries(currentAccount: Int, dialogId: Long, msgId: Int): MutableList<Pair<Int, String>> {
        val key = "ed_${currentAccount}_${dialogId}_$msgId"
        val prev = prefs.getString(key, null)
        if (prev.isNullOrEmpty()) return mutableListOf()
        return prev.split(EDIT_SEP).map { parseEntry(it) }.toMutableList()
    }

    @JvmStatic
    fun onEditMessage(currentAccount: Int, message: TLRPC.Message?) {
        if (!ObsidianConfig.spySaveEdits || message == null) return
        val newText = message.message ?: return
        if (newText.isEmpty()) return
        val did = try { MessageObject.getDialogId(message) } catch (_: Throwable) { 0L }
        if (isExcluded(did)) return
        val key = "ed_${currentAccount}_${did}_${message.id}"
        val entries = loadEditEntries(currentAccount, did, message.id)
        if (entries.isEmpty()) {
            try {
                val oldMsg = MessagesStorage.getInstance(currentAccount).getMessage(did, message.id.toLong())
                if (oldMsg != null && !oldMsg.message.isNullOrEmpty() && oldMsg.message != newText) {
                    val oldTs = if (oldMsg.edit_date > 0) oldMsg.edit_date else oldMsg.date
                    entries.add(oldTs to oldMsg.message)
                }
            } catch (_: Throwable) {}
        }
        if (entries.lastOrNull()?.second == newText) return
        val newTs = if (message.edit_date > 0) message.edit_date else (System.currentTimeMillis() / 1000L).toInt()
        entries.add(newTs to newText)
        while (entries.size > 15) {
            entries.removeAt(0)
        }
        val encoded = entries.joinToString(EDIT_SEP) { "${it.first}$TS_SEP${it.second}" }
        prefs.edit().putString(key, encoded).apply()
    }

    private fun getPreviousText(currentAccount: Int, dialogId: Long, msgId: Int, currentText: String): String? {
        val entries = loadEditEntries(currentAccount, dialogId, msgId)
        for (i in entries.size - 1 downTo 0) {
            val t = entries[i].second
            if (t.isNotEmpty() && t != currentText) {
                return t
            }
        }
        return null
    }

    @JvmStatic
    fun hasEditHistory(currentAccount: Int, dialogId: Long, msgId: Int): Boolean {
        val entries = loadEditEntries(currentAccount, dialogId, msgId)
        return entries.size >= 2
    }

    @JvmStatic
    fun formatEditHistoryPreview(
        currentAccount: Int,
        dialogId: Long,
        msgId: Int,
        currentText: CharSequence?
    ): CharSequence? {
        if (currentText == null || currentText.isEmpty()) return null
        val curStr = currentText.toString()
        if (curStr.contains("\nOldingi: ")) return null
        val prev = getPreviousText(currentAccount, dialogId, msgId, curStr) ?: return null
        val cleanPrev = prev.replace('\n', ' ').trim()
        val shortPrev = if (cleanPrev.length > 140) cleanPrev.substring(0, 140) + "\u2026" else cleanPrev
        val tail = SpannableStringBuilder("\nOldingi: $shortPrev")
        tail.setSpan(RelativeSizeSpan(0.82f), 1, tail.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        tail.setSpan(ForegroundColorSpan(0xFF9E9E9E.toInt()), 1, tail.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        tail.setSpan(StyleSpan(Typeface.ITALIC), 1, tail.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return TextUtils.concat(currentText, tail)
    }

    @JvmStatic
    fun showEditHistoryDialog(ctx: Context?, currentAccount: Int, dialogId: Long, msgId: Int) {
        if (ctx == null) return
        val entries = loadEditEntries(currentAccount, dialogId, msgId).reversed()
        if (entries.isEmpty()) {
            Toast.makeText(ctx, "Tahrirlash tarixi topilmadi", Toast.LENGTH_SHORT).show()
            return
        }
        val fmt = SimpleDateFormat("dd.MM HH:mm", Locale.US)
        val labels = Array(entries.size) { idx ->
            val (ts, text) = entries[idx]
            val role = when (idx) {
                0 -> "Hozirgi"
                entries.lastIndex -> "Asl xabar"
                else -> "Oldingi #$idx"
            }
            val timeStr = if (ts > 0) " (${fmt.format(Date(ts * 1000L))})" else ""
            "$role$timeStr:\n$text"
        }
        AlertDialog.Builder(ctx)
            .setTitle("Tahrirlash tarixi")
            .setItems(labels) { _, which ->
                try {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("obsidian_edit", entries[which].second))
                    Toast.makeText(ctx, "Nusxalandi", Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) {}
            }
            .setPositiveButton("Yopish", null)
            .show()
    }

    // --- Save Read Date ---
    @JvmStatic
    fun saveMessageReadDate(currentAccount: Int, dialogId: Long, msgId: Int, dateSec: Int) {
        if (!ObsidianConfig.spySaveReadDate || dialogId == 0L || msgId <= 0 || dateSec <= 0) return
        prefs.edit().putInt("rd_${currentAccount}_${dialogId}_$msgId", dateSec).apply()
    }

    @JvmStatic
    fun saveOutboxReadDate(currentAccount: Int, dialogId: Long, maxId: Int, dateSec: Int) {
        if (!ObsidianConfig.spySaveReadDate || dialogId == 0L || maxId <= 0 || dateSec <= 0) return
        val key = "ob_${currentAccount}_$dialogId"
        val raw = prefs.getString(key, null)
        val map = LinkedHashMap<Int, Int>()
        if (!raw.isNullOrEmpty()) {
            for (item in raw.split(',')) {
                val p = item.split(':')
                if (p.size == 2) {
                    val id = p[0].toIntOrNull()
                    val dt = p[1].toIntOrNull()
                    if (id != null && dt != null && id > 0 && dt > 0) {
                        map[id] = dt
                    }
                }
            }
        }
        if (!map.containsKey(maxId)) {
            map[maxId] = dateSec
            val sorted = map.entries.sortedBy { it.key }.takeLast(40)
            prefs.edit().putString(key, sorted.joinToString(",") { "${it.key}:${it.value}" }).apply()
        }
    }

    @JvmStatic
    fun getSavedReadDate(currentAccount: Int, dialogId: Long, msgId: Int): Int {
        if (dialogId == 0L || msgId <= 0) return 0
        val exact = prefs.getInt("rd_${currentAccount}_${dialogId}_$msgId", 0)
        if (exact > 0) return exact
        val raw = prefs.getString("ob_${currentAccount}_$dialogId", null) ?: return 0
        var bestId = Int.MAX_VALUE
        var bestDate = 0
        for (item in raw.split(',')) {
            val p = item.split(':')
            if (p.size == 2) {
                val id = p[0].toIntOrNull() ?: continue
                val dt = p[1].toIntOrNull() ?: continue
                if (id >= msgId && id < bestId && dt > 0) {
                    bestId = id
                    bestDate = dt
                }
            }
        }
        return bestDate
    }

    // --- Last Seen ---
    @JvmStatic
    fun onUserStatusUpdate(currentAccount: Int, userId: Long, status: TLRPC.UserStatus?): TLRPC.UserStatus? {
        if (status == null || !ObsidianConfig.spySaveLastSeen || userId == 0L) return status
        val key = "ls_${currentAccount}_$userId"
        if (status is TLRPC.TL_userStatusOnline) {
            val nowSec = (System.currentTimeMillis() / 1000L).toInt()
            prefs.edit().putInt(key, nowSec).apply()
            return status
        }
        if (status is TLRPC.TL_userStatusOffline && status.expires > 0) {
            prefs.edit().putInt(key, status.expires).apply()
            return status
        }
        if (status.expires <= -100) {
            val saved = prefs.getInt(key, 0)
            if (saved > 0) {
                val offline = TLRPC.TL_userStatusOffline()
                offline.expires = saved
                return offline
            }
        }
        return status
    }
}