package com.exteragram.messenger.obsidian

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.ChatObject
import org.telegram.messenger.MessagesController
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import java.util.concurrent.ConcurrentHashMap

object ObsidianGhost {

    private val readAllowUntil = ConcurrentHashMap<Long, Long>()
    @Volatile
    private var audioReadAllowUntil = 0L
    @Volatile
    private var storyAlertBypass = false

    @JvmStatic
    fun onMessageSent(peerId: Long) {
        if (peerId != 0L && ObsidianConfig.ghostHideRead && ObsidianConfig.ghostReadOnInteract) {
            readAllowUntil[peerId] = System.currentTimeMillis() + 5000L
        }
    }

    @JvmStatic
    fun shouldSendSilent(): Boolean = when (ObsidianConfig.ghostSendWithoutSound) {
        1 -> true
        2 -> ObsidianConfig.ghostEnabledCount() > 0
        else -> false
    }

    @JvmStatic
    fun shouldInterceptStoryOpen(context: Context?, onProceed: Runnable, onCancel: Runnable): Boolean {
        if (!ObsidianConfig.ghostStoryAlert) return false
        if (storyAlertBypass) {
            storyAlertBypass = false
            return false
        }
        if (ObsidianConfig.ghostHideStories) {
            AndroidUtilities.runOnUIThread {
                try {
                    val c = context ?: ApplicationLoader.applicationContext
                    Toast.makeText(c, "Ghost faol \u2014 hikoya yashirin ko\u02bbrilmoqda", Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) {}
            }
            return false
        }
        val act = findActivity(context) ?: return false
        if (act.isFinishing || act.isDestroyed) return false
        return try {
            var handled = false
            AlertDialog.Builder(act)
                .setTitle("Story Ghost Mode Alert")
                .setMessage("Hikoyani yashirin ko\u02bbrish o\u02bbchiq. Ochilsa, ko\u02bbrganingiz qarshi tomonga bilinadi. Davom etasizmi?")
                .setPositiveButton("Ochish") { _, _ ->
                    handled = true
                    storyAlertBypass = true
                    onProceed.run()
                }
                .setNegativeButton("Bekor qilish") { _, _ ->
                    if (!handled) {
                        handled = true
                        onCancel.run()
                    }
                }
                .setOnCancelListener {
                    if (!handled) {
                        handled = true
                        onCancel.run()
                    }
                }
                .show()
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun markSingleMessageRead(
        currentAccount: Int,
        dialogId: Long,
        msgId: Int,
        msgDate: Int,
        topicId: Long,
        readMediaContent: Boolean
    ) {
        if (dialogId == 0L || msgId <= 0) return
        val now = System.currentTimeMillis()
        readAllowUntil[dialogId] = now + 10000L
        val mc = MessagesController.getInstance(currentAccount)
        mc.markDialogAsRead(dialogId, msgId, 0, msgDate, false, topicId, 0, true, 0)
        if (dialogId < 0L) {
            mc.markMentionsAsRead(dialogId, topicId)
        }
        if (readMediaContent) {
            audioReadAllowUntil = now + 6000L
            val chat = if (dialogId < 0L) mc.getChat(-dialogId) else null
            if (chat != null && ChatObject.isChannel(chat)) {
                val req = TLRPC.TL_channels_readMessageContents()
                val ch = TLRPC.TL_inputChannel()
                ch.channel_id = chat.id
                ch.access_hash = chat.access_hash
                req.channel = ch
                req.id.add(msgId)
                ConnectionsManager.getInstance(currentAccount).sendRequest(req, null)
            } else {
                val req = TLRPC.TL_messages_readMessageContents()
                req.id.add(msgId)
                ConnectionsManager.getInstance(currentAccount).sendRequest(req, null)
            }
        }
        AndroidUtilities.runOnUIThread {
            try {
                Toast.makeText(
                    ApplicationLoader.applicationContext,
                    "Xabar o\u02bbqilgan qilib belgilandi",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Throwable) {}
        }
    }

    @JvmStatic
    fun clearAllMentions(currentAccount: Int, dialogId: Long, topicId: Long) {
        if (dialogId == 0L) return
        readAllowUntil[dialogId] = System.currentTimeMillis() + 10000L
        MessagesController.getInstance(currentAccount).markMentionsAsRead(dialogId, topicId)
        AndroidUtilities.runOnUIThread {
            try {
                Toast.makeText(
                    ApplicationLoader.applicationContext,
                    "Barcha @ eslatmalar tozalandi",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Throwable) {}
        }
    }

    @JvmStatic
    fun shouldBlockRequest(obj: TLObject?): Boolean {
        if (obj == null) return false
        val name = obj.javaClass.simpleName

        if (ObsidianConfig.ghostHideOnline && (name == "TL_account_updateStatus" || name == "updateStatus")) {
            return try {
                val field = obj.javaClass.getField("offline")
                if (!field.getBoolean(obj)) {
                    field.setBoolean(obj, true)
                }
                false
            } catch (_: Throwable) {
                true
            }
        }

        if (ObsidianConfig.ghostHideTyping && (
                name == "TL_messages_setTyping" ||
                name == "TL_messages_setEncryptedTyping" ||
                name.contains("setTyping") ||
                name.contains("setEncryptedTyping")
            )
        ) {
            return true
        }

        if (ObsidianConfig.ghostHideStories && (
                name == "TL_stories_readStories" ||
                name == "TL_stories_incrementStoryViews" ||
                name.contains("readStories") ||
                name.contains("incrementStoryViews")
            )
        ) {
            return true
        }

        if (ObsidianConfig.ghostHideAudioRead && (
                name == "TL_messages_readMessageContents" ||
                name == "TL_channels_readMessageContents" ||
                name.contains("readMessageContents")
            )
        ) {
            if (System.currentTimeMillis() < audioReadAllowUntil) {
                return false
            }
            return true
        }

        if (ObsidianConfig.ghostHideRead && isReadHistoryRequest(name)) {
            val did = extractDialogId(obj)
            if (did != 0L) {
                val until = readAllowUntil[did] ?: 0L
                if (System.currentTimeMillis() < until) {
                    return false
                }
            }
            return true
        }

        return false
    }

    private fun isReadHistoryRequest(name: String): Boolean =
        name == "TL_messages_readHistory" ||
        name == "TL_channels_readHistory" ||
        name == "TL_messages_readEncryptedHistory" ||
        name == "TL_messages_readDiscussion" ||
        name == "TL_messages_readMentions" ||
        name == "TL_messages_readReactions" ||
        name == "TL_messages_readSavedHistory"

    private fun extractDialogId(obj: TLObject): Long = try {
        when (obj) {
            is TLRPC.TL_messages_readHistory -> peerToDialogId(obj.peer)
            is TLRPC.TL_channels_readHistory -> obj.channel?.let { -it.channel_id } ?: 0L
            else -> {
                val peerObj = obj.javaClass.getField("peer").get(obj) as? TLRPC.InputPeer
                peerToDialogId(peerObj)
            }
        }
    } catch (_: Throwable) {
        0L
    }

    private fun peerToDialogId(peer: TLRPC.InputPeer?): Long = when (peer) {
        is TLRPC.TL_inputPeerUser -> peer.user_id
        is TLRPC.TL_inputPeerChat -> -peer.chat_id
        is TLRPC.TL_inputPeerChannel -> -peer.channel_id
        else -> 0L
    }

    private fun findActivity(ctx: Context?): Activity? {
        var c = ctx
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }
}