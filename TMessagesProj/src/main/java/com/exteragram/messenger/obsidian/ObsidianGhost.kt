package com.exteragram.messenger.obsidian

import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import java.util.concurrent.ConcurrentHashMap

object ObsidianGhost {

    private val readAllowUntil = ConcurrentHashMap<Long, Long>()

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
            return true
        }

        if (ObsidianConfig.ghostHideRead && isReadHistoryRequest(name)) {
            if (ObsidianConfig.ghostReadOnInteract) {
                val did = extractDialogId(obj)
                if (did != 0L) {
                    val until = readAllowUntil[did] ?: 0L
                    if (System.currentTimeMillis() < until) {
                        return false
                    }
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
}