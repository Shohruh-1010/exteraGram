package com.exteragram.messenger.obsidian

import android.content.Context
import android.content.SharedPreferences
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.MessageObject
import org.telegram.tgnet.TLRPC
import kotlin.math.abs

object ObsidianSpy {

    private val prefs: SharedPreferences by lazy {
        ApplicationLoader.applicationContext.getSharedPreferences("obsidian_spy", Context.MODE_PRIVATE)
    }

    private val deletedSet = LinkedHashSet<String>()
    private const val MAX_DELETED_CACHE = 1000
    private const val EDIT_SEP = "\u001e"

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
        if (!ObsidianConfig.antiDeleteEnabled || isExcluded(dialogId)) {
            return false
        }
        if (msgIds != null && msgIds.isNotEmpty()) {
            synchronized(deletedSet) {
                for (id in msgIds) {
                    val key = "$dialogId:$id"
                    deletedSet.remove(key)
                    deletedSet.add(key)
                }
                while (deletedSet.size > MAX_DELETED_CACHE) {
                    val it = deletedSet.iterator()
                    if (it.hasNext()) {
                        it.next()
                        it.remove()
                    }
                }
            }
        }
        return true
    }

    @JvmStatic
    fun isDeleted(dialogId: Long, msgId: Int): Boolean {
        synchronized(deletedSet) {
            return deletedSet.contains("$dialogId:$msgId") || deletedSet.contains("0:$msgId")
        }
    }

    @JvmStatic
    fun onEditMessage(currentAccount: Int, message: TLRPC.Message?) {
        if (!ObsidianConfig.spySaveEdits || message == null) return
        val text = message.message ?: return
        if (text.isEmpty()) return
        val did = try { MessageObject.getDialogId(message) } catch (_: Throwable) { 0L }
        if (isExcluded(did)) return
        val key = "ed_${currentAccount}_${did}_${message.id}"
        val prev = prefs.getString(key, null)
        val entries = if (prev.isNullOrEmpty()) mutableListOf() else prev.split(EDIT_SEP).toMutableList()
        if (entries.lastOrNull() == text) return
        entries.add(text)
        while (entries.size > 10) {
            entries.removeAt(0)
        }
        prefs.edit().putString(key, entries.joinToString(EDIT_SEP)).apply()
    }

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