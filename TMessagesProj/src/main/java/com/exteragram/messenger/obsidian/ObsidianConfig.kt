package com.exteragram.messenger.obsidian

import android.content.Context
import android.content.SharedPreferences
import org.telegram.messenger.ApplicationLoader

object ObsidianConfig {
    const val RELEASE_CHANNEL_USERNAME = "Obsidian_release"
    const val RELEASE_CHANNEL_URL = "https://t.me/Obsidian_release"
    const val NEWS_CHANNEL_USERNAME = "obsidian_hq"
    const val NEWS_CHANNEL_URL = "https://t.me/obsidian_hq"

    private val prefs: SharedPreferences by lazy {
        ApplicationLoader.applicationContext.getSharedPreferences("obsidian_config", Context.MODE_PRIVATE)
    }

    // --- Anti-Scam Qalqon 1.3 ---
    var antiScamEnabled: Boolean
        get() = prefs.getBoolean("anti_scam", true)
        set(v) = prefs.edit().putBoolean("anti_scam", v).apply()

    var protectApk: Boolean
        get() = prefs.getBoolean("protect_apk", true)
        set(v) = prefs.edit().putBoolean("protect_apk", v).apply()

    var protectLinks: Boolean
        get() = prefs.getBoolean("protect_links", true)
        set(v) = prefs.edit().putBoolean("protect_links", v).apply()

    var block777000: Boolean
        get() = prefs.getBoolean("block_777000", true)
        set(v) = prefs.edit().putBoolean("block_777000", v).apply()

    var protectContact: Boolean
        get() = prefs.getBoolean("protect_contact", true)
        set(v) = prefs.edit().putBoolean("protect_contact", v).apply()

    var socialWarning: Boolean
        get() = prefs.getBoolean("social_warning", true)
        set(v) = prefs.edit().putBoolean("social_warning", v).apply()

    var customWhitelist: String
        get() = prefs.getString("custom_whitelist", "uzum.uz, gov.uz, my.gov.uz") ?: "uzum.uz, gov.uz, my.gov.uz"
        set(v) = prefs.edit().putString("custom_whitelist", v).apply()

    // --- Glass Touch 1.0 ---
    var pressEnabled: Boolean
        get() = prefs.getBoolean("press_enabled", true)
        set(v) = prefs.edit().putBoolean("press_enabled", v).apply()

    var pressStyle: Int
        get() = prefs.getInt("press_style", 1)
        set(v) = prefs.edit().putInt("press_style", v).apply()

    var pressDepth: Int
        get() = prefs.getInt("press_depth", 1)
        set(v) = prefs.edit().putInt("press_depth", v).apply()

    var hapticLevel: Int
        get() = prefs.getInt("haptic_level", 1)
        set(v) = prefs.edit().putInt("haptic_level", v).apply()

    var pressButtons: Boolean
        get() = prefs.getBoolean("press_buttons", true)
        set(v) = prefs.edit().putBoolean("press_buttons", v).apply()

    var pressLists: Boolean
        get() = prefs.getBoolean("press_lists", true)
        set(v) = prefs.edit().putBoolean("press_lists", v).apply()

    var pressTiles: Boolean
        get() = prefs.getBoolean("press_tiles", true)
        set(v) = prefs.edit().putBoolean("press_tiles", v).apply()

    var pressTabbar: Boolean
        get() = prefs.getBoolean("press_tabbar", true)
        set(v) = prefs.edit().putBoolean("press_tabbar", v).apply()

    var pressMenuItems: Boolean
        get() = prefs.getBoolean("press_menu_items", true)
        set(v) = prefs.edit().putBoolean("press_menu_items", v).apply()

    var pressInputs: Boolean
        get() = prefs.getBoolean("press_inputs", true)
        set(v) = prefs.edit().putBoolean("press_inputs", v).apply()

    var lensEnabled: Boolean
        get() = prefs.getBoolean("lens_enabled", true)
        set(v) = prefs.edit().putBoolean("lens_enabled", v).apply()

    var lensFollow: Boolean
        get() = prefs.getBoolean("lens_follow", true)
        set(v) = prefs.edit().putBoolean("lens_follow", v).apply()

    var shineEnabled: Boolean
        get() = prefs.getBoolean("shine_enabled", true)
        set(v) = prefs.edit().putBoolean("shine_enabled", v).apply()

    var shineLevel: Int
        get() = prefs.getInt("shine_level", 1)
        set(v) = prefs.edit().putInt("shine_level", v).apply()

    var selectEnabled: Boolean
        get() = prefs.getBoolean("select_enabled", true)
        set(v) = prefs.edit().putBoolean("select_enabled", v).apply()

    var selectAnim: Int
        get() = prefs.getInt("select_anim", 3)
        set(v) = prefs.edit().putInt("select_anim", v).apply()

    var selectHaptic: Boolean
        get() = prefs.getBoolean("select_haptic", true)
        set(v) = prefs.edit().putBoolean("select_haptic", v).apply()

    var selectChats: Boolean
        get() = prefs.getBoolean("select_chats", true)
        set(v) = prefs.edit().putBoolean("select_chats", v).apply()

    var transEnabled: Boolean
        get() = prefs.getBoolean("trans_enabled", true)
        set(v) = prefs.edit().putBoolean("trans_enabled", v).apply()

    var transOpen: Boolean
        get() = prefs.getBoolean("trans_open", true)
        set(v) = prefs.edit().putBoolean("trans_open", v).apply()

    var transClose: Boolean
        get() = prefs.getBoolean("trans_close", true)
        set(v) = prefs.edit().putBoolean("trans_close", v).apply()

    var transStyle: Int
        get() = prefs.getInt("trans_style", 0)
        set(v) = prefs.edit().putInt("trans_style", v).apply()

    var transLevel: Int
        get() = prefs.getInt("trans_level", 1)
        set(v) = prefs.edit().putInt("trans_level", v).apply()

    var glassType: Int
        get() = prefs.getInt("glass_type", 2)
        set(v) = prefs.edit().putInt("glass_type", v).apply()

    var glassLevel: Int
        get() = prefs.getInt("glass_level", 1)
        set(v) = prefs.edit().putInt("glass_level", v).apply()

    var backFollow: Boolean
        get() = prefs.getBoolean("back_follow", true)
        set(v) = prefs.edit().putBoolean("back_follow", v).apply()

    var backScale: Boolean
        get() = prefs.getBoolean("back_scale", true)
        set(v) = prefs.edit().putBoolean("back_scale", v).apply()

    var fastBack: Boolean
        get() = prefs.getBoolean("fast_back", false)
        set(v) = prefs.edit().putBoolean("fast_back", v).apply()

    var tabSwitch: Boolean
        get() = prefs.getBoolean("tab_switch", true)
        set(v) = prefs.edit().putBoolean("tab_switch", v).apply()

    var folderSwitch: Boolean
        get() = prefs.getBoolean("folder_switch", true)
        set(v) = prefs.edit().putBoolean("folder_switch", v).apply()

    var menusEnabled: Boolean
        get() = prefs.getBoolean("menus_enabled", true)
        set(v) = prefs.edit().putBoolean("menus_enabled", v).apply()

    var menuBlur: Boolean
        get() = prefs.getBoolean("menu_blur", true)
        set(v) = prefs.edit().putBoolean("menu_blur", v).apply()

    var dialogsEnabled: Boolean
        get() = prefs.getBoolean("dialogs_enabled", true)
        set(v) = prefs.edit().putBoolean("dialogs_enabled", v).apply()

    var dialogZoom: Boolean
        get() = prefs.getBoolean("dialog_zoom", true)
        set(v) = prefs.edit().putBoolean("dialog_zoom", v).apply()

    var animSpeed: Int
        get() = prefs.getInt("anim_speed", 1)
        set(v) = prefs.edit().putInt("anim_speed", v).apply()

    // --- Obsidian Qoʻshimcha ---
    var uzbekTranslitEnabled: Boolean
        get() = prefs.getBoolean("uzbek_translit", false)
        set(v) = prefs.edit().putBoolean("uzbek_translit", v).apply()

    // 0: O'chiq, 1: Lotin -> Kirill, 2: Kirill -> Lotin, 3: Yangi alifbo (ö, ğ, ş, ç)
    var uzbekTranslitMode: Int
        get() = prefs.getInt("uzbek_translit_mode", 0)
        set(v) = prefs.edit().putInt("uzbek_translit_mode", v).apply()

    // --- Ghost Mode (5/5) ---
    var ghostModeEnabled: Boolean
        get() = prefs.getBoolean("ghost_mode", false)
        set(v) = prefs.edit().putBoolean("ghost_mode", v).apply()

    var ghostHideOnline: Boolean
        get() = prefs.getBoolean("ghost_hide_online", false)
        set(v) = prefs.edit().putBoolean("ghost_hide_online", v).apply()

    var ghostHideRead: Boolean
        get() = prefs.getBoolean("ghost_hide_read", false)
        set(v) = prefs.edit().putBoolean("ghost_hide_read", v).apply()

    var ghostHideStories: Boolean
        get() = prefs.getBoolean("ghost_hide_stories", false)
        set(v) = prefs.edit().putBoolean("ghost_hide_stories", v).apply()

    var ghostHideTyping: Boolean
        get() = prefs.getBoolean("ghost_hide_typing", false)
        set(v) = prefs.edit().putBoolean("ghost_hide_typing", v).apply()

    var ghostHideAudioRead: Boolean
        get() = prefs.getBoolean("ghost_hide_audio_read", false)
        set(v) = prefs.edit().putBoolean("ghost_hide_audio_read", v).apply()

    var ghostReadOnInteract: Boolean
        get() = prefs.getBoolean("ghost_read_on_interact", true)
        set(v) = prefs.edit().putBoolean("ghost_read_on_interact", v).apply()

    var ghostScheduleMessages: Boolean
        get() = prefs.getBoolean("ghost_schedule_messages", false)
        set(v) = prefs.edit().putBoolean("ghost_schedule_messages", v).apply()

    var ghostSendWithoutSound: Int
        get() = prefs.getInt("ghost_send_without_sound", 0) // 0: Hech qachon, 1: Doim, 2: Ghost rejimda
        set(v) = prefs.edit().putInt("ghost_send_without_sound", v).apply()

    var ghostStoryAlert: Boolean
        get() = prefs.getBoolean("ghost_story_alert", true)
        set(v) = prefs.edit().putBoolean("ghost_story_alert", v).apply()

    fun ghostEnabledCount(): Int {
        var count = 0
        if (ghostHideOnline) count++
        if (ghostHideRead) count++
        if (ghostHideStories) count++
        if (ghostHideTyping) count++
        if (ghostHideAudioRead) count++
        return count
    }

    fun setAllGhostFlags(enabled: Boolean) {
        prefs.edit()
            .putBoolean("ghost_mode", enabled)
            .putBoolean("ghost_hide_online", enabled)
            .putBoolean("ghost_hide_read", enabled)
            .putBoolean("ghost_hide_stories", enabled)
            .putBoolean("ghost_hide_typing", enabled)
            .putBoolean("ghost_hide_audio_read", enabled)
            .apply()
    }

    // --- Spy ---
    var antiDeleteEnabled: Boolean
        get() = prefs.getBoolean("anti_delete", true)
        set(v) = prefs.edit().putBoolean("anti_delete", v).apply()

    var spySaveEdits: Boolean
        get() = prefs.getBoolean("spy_save_edits", true)
        set(v) = prefs.edit().putBoolean("spy_save_edits", v).apply()

    var spyExclusions: String
        get() = prefs.getString("spy_exclusions", "") ?: ""
        set(v) = prefs.edit().putString("spy_exclusions", v).apply()

    var spySaveAttachments: Boolean
        get() = prefs.getBoolean("spy_save_attachments", true)
        set(v) = prefs.edit().putBoolean("spy_save_attachments", v).apply()

    var spyAttachmentsLimitIndex: Int
        get() = prefs.getInt("spy_attachments_limit_idx", 5) // 0: 300 MB .. 5: Cheksiz
        set(v) = prefs.edit().putInt("spy_attachments_limit_idx", v).apply()

    var spySaveReadDate: Boolean
        get() = prefs.getBoolean("spy_save_read_date", false)
        set(v) = prefs.edit().putBoolean("spy_save_read_date", v).apply()

    var spySaveLastSeen: Boolean
        get() = prefs.getBoolean("spy_save_last_seen", false)
        set(v) = prefs.edit().putBoolean("spy_save_last_seen", v).apply()
}
