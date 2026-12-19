package com.exteragram.messenger.obsidian

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.SystemClock
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.SendMessagesHelper
import org.telegram.messenger.UserConfig
import java.io.File
import java.net.IDN
import java.net.URI
import java.util.Locale

object ObsidianSecurity {
    private const val CONFIRM_WORD = "tasdiqlayman"

    private val DANGEROUS_EXTS = listOf(".apk", ".xapk", ".apkm", ".apks", ".exe", ".bat", ".sh")
    private val APK_MIME_TYPES = listOf("application/vnd.android.package-archive", "application/x-authorware-bin")

    private val CRITICAL_PERMS = linkedMapOf(
        "android.permission.READ_SMS" to "SMS-kodlarni oʻqish (READ_SMS)",
        "android.permission.RECEIVE_SMS" to "Kelgan SMS-kodlarni tutish (RECEIVE_SMS)",
        "android.permission.SEND_SMS" to "Pullik SMS yuborish (SEND_SMS)",
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to "Ekranni toʻliq boshqarish (Accessibility)",
        "android.permission.SYSTEM_ALERT_WINDOW" to "Boshqa ilovalar ustidan oyna chiqarish",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "Yashirincha boshqa APK oʻrnatish"
    )

    private val SENSITIVE_PERMS = linkedMapOf(
        "android.permission.READ_CONTACTS" to "Kontaktlarni oʻqish",
        "android.permission.READ_CALL_LOG" to "Qoʻngʻiroqlar tarixini oʻqish",
        "android.permission.CAMERA" to "Kameraga kirish",
        "android.permission.RECORD_AUDIO" to "Mikrofon orqali ovoz yozish"
    )

    private val PHISHING_KEYWORDS = listOf(
        "ovoz", "golos", "vote", "aksiya", "bonus", "sovrin", "yutuq",
        "konkurs", "verify", "tasdiq", "login", "signin", "auth",
        "uzcard", "humo", "payme", "click", "telegram", "premium",
        "tekin", "gift", "podarok", "airdrop", "claim", "wallet"
    )

    private val SOCIAL_DOMAINS = listOf(
        "instagram.com", "tiktok.com", "vm.tiktok.com", "vt.tiktok.com",
        "youtube.com", "youtu.be", "m.youtube.com", "pinterest.com", "pin.it",
        "t.me", "telegram.me", "telegram.org"
    )

    data class ApkScanResult(
        val scanned: Boolean,
        val packageName: String,
        val critical: List<String>,
        val sensitive: List<String>
    )

    @Volatile private var allowUntilMs: Long = 0L
    @Volatile private var dialogOpen: Boolean = false
    @Volatile private var lastApkName: String = ""
    @Volatile private var lastApkScan: ApkScanResult? = null
    @Volatile private var lastApkTimeMs: Long = 0L
    @Volatile private var lastWarnHost: String = ""
    @Volatile private var lastWarnTimeMs: Long = 0L
    @Volatile private var last777TimeMs: Long = 0L
    @Volatile private var activeActivityRef: java.lang.ref.WeakReference<Activity>? = null

    fun setCurrentActivity(activity: Activity?) {
        if (activity != null) {
            activeActivityRef = java.lang.ref.WeakReference(activity)
        }
    }

    private fun resolveActivity(context: Context?): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return activeActivityRef?.get()
    }

    fun isBypassActive(): Boolean = SystemClock.uptimeMillis() < allowUntilMs

    fun grantBypass(seconds: Double = 3.0) {
        allowUntilMs = SystemClock.uptimeMillis() + (seconds * 1000).toLong()
    }

    // --- 1. APK VA XAVFLI FAYLLAR HIMOYASI ---

    @JvmStatic
    fun interceptDocumentOpen(message: MessageObject?, activity: Activity?, onProceed: Runnable): Boolean {
        if (!ObsidianConfig.antiScamEnabled || !ObsidianConfig.protectApk || isBypassActive() || message == null) {
            return false
        }
        val fname = try {
            val docAttr = message.messageOwner?.media?.document?.attributes
                ?.filterIsInstance<org.telegram.tgnet.TLRPC.TL_documentAttributeFilename>()
                ?.firstOrNull { !it.file_name.isNullOrEmpty() }
                ?.file_name
            when {
                !docAttr.isNullOrEmpty() -> docAttr
                !message.documentName.isNullOrEmpty() -> message.documentName
                else -> message.fileName ?: ""
            }
        } catch (_: Throwable) {
            ""
        }
        val low = fname.lowercase(Locale.ROOT).trim()
        if (DANGEROUS_EXTS.none { low.endsWith(it) }) return false

        val apkPath = resolveMessageFilePath(message)
        val scan = scanApkPermissions(apkPath)
        lastApkName = fname
        lastApkScan = scan
        lastApkTimeMs = SystemClock.uptimeMillis()

        if (!dialogOpen) {
            presentApkDialog(activity ?: resolveActivity(null), fname, scan, onProceed)
        }
        return true
    }

    @JvmStatic
    fun interceptStartActivity(context: Context?, intent: Intent?, onProceed: Runnable): Boolean {
        if (!ObsidianConfig.antiScamEnabled || !ObsidianConfig.protectApk || isBypassActive() || intent == null) {
            return false
        }
        val action = intent.action ?: ""
        if (action != Intent.ACTION_VIEW && action != "android.intent.action.INSTALL_PACKAGE") {
            return false
        }
        val mime = (intent.type ?: "").lowercase(Locale.ROOT).trim()
        val dataStr = intent.dataString ?: ""
        val lowData = dataStr.lowercase(Locale.ROOT)
        val isApk = mime in APK_MIME_TYPES ||
                DANGEROUS_EXTS.any { lowData.endsWith(it) || lowData.contains("$it?") } ||
                action == "android.intent.action.INSTALL_PACKAGE"
        if (!isApk) return false

        val recent = (SystemClock.uptimeMillis() - lastApkTimeMs) < 15000L
        var fname = if (recent && lastApkName.isNotEmpty()) lastApkName else ""
        var scan = if (recent) lastApkScan else null

        if (fname.isEmpty() && dataStr.isNotEmpty()) {
            fname = dataStr.substringBefore("?").substringAfterLast("/", "Nomaʼlum.apk").ifEmpty { "Nomaʼlum.apk" }
        }
        if (fname.isEmpty()) fname = "Nomaʼlum.apk"
        if (scan == null && dataStr.startsWith("file://")) {
            scan = scanApkPermissions(dataStr.removePrefix("file://"))
        }

        if (!dialogOpen) {
            presentApkDialog(resolveActivity(context), fname, scan, onProceed)
        }
        return true
    }

    private fun resolveMessageFilePath(message: MessageObject): String {
        return try {
            val mo = message.messageOwner
            if (mo != null && !mo.attachPath.isNullOrEmpty() && File(mo.attachPath).exists()) {
                return mo.attachPath
            }
            val fl = FileLoader.getInstance(UserConfig.selectedAccount)
            val f = if (mo != null) fl.getPathToMessage(mo) else null
            if (f != null && f.exists()) f.absolutePath else ""
        } catch (_: Throwable) {
            ""
        }
    }

    @Suppress("DEPRECATION")
    fun scanApkPermissions(apkPath: String): ApkScanResult {
        if (apkPath.isEmpty() || !apkPath.lowercase(Locale.ROOT).endsWith(".apk") || !File(apkPath).exists()) {
            return ApkScanResult(false, "", emptyList(), emptyList())
        }
        return try {
            val pm = ApplicationLoader.applicationContext.packageManager
            val info = pm.getPackageArchiveInfo(apkPath, PackageManager.GET_PERMISSIONS)
                ?: return ApkScanResult(false, "", emptyList(), emptyList())
            val critical = ArrayList<String>()
            val sensitive = ArrayList<String>()
            info.requestedPermissions?.forEach { perm ->
                CRITICAL_PERMS[perm]?.let { if (it !in critical) critical.add(it) }
                SENSITIVE_PERMS[perm]?.let { if (it !in sensitive) sensitive.add(it) }
            }
            ApkScanResult(true, info.packageName ?: "", critical, sensitive)
        } catch (_: Throwable) {
            ApkScanResult(false, "", emptyList(), emptyList())
        }
    }

    private fun presentApkDialog(activity: Activity?, fname: String, scan: ApkScanResult?, onProceed: Runnable) {
        val critical = scan?.critical ?: emptyList()
        val sensitive = scan?.sensitive ?: emptyList()
        val scanned = scan?.scanned ?: false
        val pkg = scan?.packageName ?: ""
        val highRisk = critical.isNotEmpty()
        val badges = critical + sensitive.take(2)
        val safeBadge = if (scanned && badges.isEmpty()) "Xavfli SMS yoki ekran boshqaruvi ruxsatlari topilmadi" else ""
        val targetText = if (pkg.isNotEmpty()) "$fname ($pkg)" else fname

        val category = if (highRisk) "YUQORI XAVF • BANK TROJANI BELGILARI" else "XAVFSIZLIK TEKSHIRUVI"
        val title = if (highRisk) "Xavfli ruxsatli APK" else "Xavfli fayl aniqlandi"
        val desc = if (highRisk) {
            "Ushbu ilova SMS-kodlarni oʻqish yoki ekraningizni boshqarish ruxsatini soʻramoqda. Oʻrnatish akkaunt va kartalaringiz uchun oʻta xavfli."
        } else {
            "Nomaʼlum dastur oʻrnatish shaxsiy maʼlumotlar va akkauntingiz xavfsizligiga tahdid solishi mumkin. Davom etish uchun tasdiqlayman soʻzini kiriting."
        }

        showConfirmDialog(
            activity = activity,
            category = category,
            title = title,
            targetLabel = targetText,
            badges = badges,
            safeBadge = safeBadge,
            desc = desc,
            btnText = "Oʻrnatish",
            highRisk = highRisk,
            onProceed = onProceed
        )
    }

    // --- 2. FISHING VA TASHQI HAVOLALAR HIMOYASI ---

    @JvmStatic
    fun interceptUrlOpen(context: Context?, uri: Uri?, onProceed: Runnable): Boolean {
        if (!ObsidianConfig.antiScamEnabled || isBypassActive() || uri == null) return false
        val urlStr = uri.toString()
        val low = urlStr.lowercase(Locale.ROOT).trim()
        if (low.startsWith("tg://") || low.startsWith("ton://") || low.startsWith("mailto:") || low.startsWith("tel:")) {
            return false
        }
        val (host, rawHost) = extractHosts(urlStr)
        if (host.isEmpty()) return false

        if (isDomainInList(host, SOCIAL_DOMAINS)) {
            if (ObsidianConfig.socialWarning) showWarningToast("Tashqi havola: $host")
            return false
        }
        if (isDomainInList(host, getCustomWhitelist())) return false
        if (!ObsidianConfig.protectLinks) return false

        val reasons = ArrayList<String>()
        if (rawHost.contains("xn--") || host.any { it.code > 127 }) {
            reasons.add("Soxta harflar (Kirill/Punycode) ishlatilgan domen")
        }
        val matchedKw = PHISHING_KEYWORDS.filter { low.contains(it) }
        if (matchedKw.isNotEmpty()) {
            reasons.add("Fishing kalit soʻzlari: ${matchedKw.take(3).joinToString(", ")}")
        }
        val highRisk = reasons.isNotEmpty()
        if (!dialogOpen) {
            val category = if (highRisk) "YUQORI XAVF • FISHING ANIQLANDI" else "TASHQI HAVOLA HIMOYASI"
            val title = if (highRisk) "Soxta yoki xavfli sayt" else "Tasdiqlanmagan sayt"
            val desc = if (highRisk) {
                "Ushbu havolada fishing belgilari aniqlandi. Parol va SMS-kodlaringiz oʻgʻirlanishi mumkin. Baribir ochish uchun pastga tasdiqlayman soʻzini kiriting."
            } else {
                "Ushbu manzil ishonchli saytlar roʻyxatida mavjud emas. Brauzerda ochish uchun pastga tasdiqlayman soʻzini kiriting."
            }
            showConfirmDialog(
                activity = resolveActivity(context),
                category = category,
                title = title,
                targetLabel = host,
                badges = reasons,
                safeBadge = "",
                desc = desc,
                btnText = "Ochish",
                highRisk = highRisk,
                onProceed = onProceed
            )
        }
        return true
    }

    private fun extractHosts(urlStr: String): Pair<String, String> {
        return try {
            val normalized = if ("://" in urlStr) urlStr.trim() else "https://${urlStr.trim()}"
            var rawHost = (URI(normalized).host ?: "").lowercase(Locale.ROOT).trim('.')
            if (rawHost.startsWith("www.")) rawHost = rawHost.removePrefix("www.")
            val decoded = if ("xn--" in rawHost) IDN.toUnicode(rawHost) else rawHost
            Pair(decoded, rawHost)
        } catch (_: Throwable) {
            Pair("", "")
        }
    }

    private fun getCustomWhitelist(): List<String> {
        return ObsidianConfig.customWhitelist.split(",").mapNotNull { part ->
            var d = part.trim().lowercase(Locale.ROOT)
            if ("://" in d) d = extractHosts(d).first
            if (d.startsWith("www.")) d = d.removePrefix("www.")
            d.ifEmpty { null }
        }
    }

    private fun isDomainInList(host: String, list: List<String>): Boolean {
        return list.any { d -> host == d || host.endsWith(".$d") }
    }

    // --- 3. 777000 KODLARINI FORWARD QILISH VA KONTAKT ULASHISH HIMOYASI ---

    @JvmStatic
    fun interceptSendMessage(params: SendMessagesHelper.SendMessageParams?, onProceed: Runnable): Boolean {
        if (!ObsidianConfig.antiScamEnabled || params == null) return false

        if (ObsidianConfig.block777000 && contains777000(params)) {
            val now = SystemClock.uptimeMillis()
            if (now - last777TimeMs > 1500L) {
                last777TimeMs = now
                showWarningToast("777000 kirish kodini boshqa chatga uzatish bloklandi!")
            }
            return true
        }

        if (ObsidianConfig.protectContact && !isBypassActive() && params.user != null) {
            val u = params.user
            val phoneLabel = if (u.self || u.phone.isNullOrEmpty()) {
                getOwnPhoneLabel()
            } else {
                if (u.phone.startsWith("+")) u.phone else "+${u.phone}"
            }
            if (!dialogOpen) {
                showConfirmDialog(
                    activity = resolveActivity(null),
                    category = "SHAXSIY MAʼLUMOT HIMOYASI",
                    title = "Telefon raqamini ulashish",
                    targetLabel = phoneLabel,
                    badges = listOf("Raqamingiz begona bot yoki foydalanuvchiga yuboriladi"),
                    safeBadge = "",
                    desc = "Telefon raqamingizni yuborish uni spam roʻyxatlariga tushishiga olib kelishi mumkin. Tasdiqlash uchun pastga tasdiqlayman soʻzini kiriting.",
                    btnText = "Ulashish",
                    highRisk = false,
                    onProceed = onProceed
                )
            }
            return true
        }
        return false
    }

    @JvmStatic
    fun interceptShareMyContact(activity: Activity?, onProceed: Runnable): Boolean {
        if (!ObsidianConfig.antiScamEnabled || !ObsidianConfig.protectContact || isBypassActive()) {
            return false
        }
        if (!dialogOpen) {
            showConfirmDialog(
                activity = activity ?: resolveActivity(null),
                category = "SHAXSIY MAʼLUMOT HIMOYASI",
                title = "Telefon raqamini ulashish",
                targetLabel = getOwnPhoneLabel(),
                badges = listOf("Bot sizning telefon raqamingizni soʻramoqda"),
                safeBadge = "",
                desc = "Raqamingizni ulashishdan oldin bot ishonchli ekanligiga ishonch hosil qiling. Davom etish uchun pastga tasdiqlayman soʻzini kiriting.",
                btnText = "Ulashish",
                highRisk = false,
                onProceed = onProceed
            )
        }
        return true
    }

    private fun contains777000(params: SendMessagesHelper.SendMessageParams): Boolean {
    if (is777000Message(params.replyToMsg)) return true
    if (is777000Message(params.replyToTopMsg)) return true
    return false
    }

    private fun is777000Message(msg: MessageObject?): Boolean {
        if (msg == null) return false
        return try {
            if (msg.dialogId == 777000L || msg.fromChatId == 777000L) return true
            val mo = msg.messageOwner ?: return false
            (mo.from_id?.user_id == 777000L) ||
                    (mo.peer_id?.user_id == 777000L) ||
                    (mo.fwd_from?.from_id?.user_id == 777000L)
        } catch (_: Throwable) {
            false
        }
    }

    private fun getOwnPhoneLabel(): String {
        return try {
            val user = UserConfig.getInstance(UserConfig.selectedAccount).currentUser
            val p = user?.phone
            if (!p.isNullOrEmpty()) (if (p.startsWith("+")) p else "+$p") else "Shaxsiy telefon raqamingiz"
        } catch (_: Throwable) {
            "Shaxsiy telefon raqamingiz"
        }
    }

    private fun showWarningToast(text: String) {
        val now = SystemClock.uptimeMillis()
        if (text == lastWarnHost && now - lastWarnTimeMs < 2000L) return
        lastWarnHost = text
        lastWarnTimeMs = now
        AndroidUtilities.runOnUIThread {
            Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }

    // --- iOS 26 LIQUID GLASS TASDIQLASH OYNASI ---

    private fun dp(v: Float): Int = AndroidUtilities.dp(v)

    private fun font(bold: Boolean): Typeface =
        Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)

    private fun liquidModalBg(highRisk: Boolean): Drawable {
        val rad = dp(28f).toFloat()
        val baseCols = if (highRisk) {
            intArrayOf(Color.parseColor("#EE241222"), Color.parseColor("#E6130B16"), Color.parseColor("#EE291426"))
        } else {
            intArrayOf(Color.parseColor("#EB131B2E"), Color.parseColor("#E30B101D"), Color.parseColor("#EB162038"))
        }
        val base = GradientDrawable(GradientDrawable.Orientation.TL_BR, baseCols).apply {
            cornerRadius = rad
            setStroke(maxOf(1, dp(1.2f)), Color.parseColor(if (highRisk) "#78FB7185" else "#54FFFFFF"))
        }
        val topSheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#2EFFFFFF"), Color.parseColor("#0AFFFFFF"), Color.TRANSPARENT)
        ).apply { cornerRadius = rad }
        val botGlow = GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(Color.parseColor(if (highRisk) "#24FB7185" else "#1C7DD3FC"), Color.TRANSPARENT)
        ).apply { cornerRadius = rad }

        val ld = LayerDrawable(arrayOf<Drawable>(base, topSheen, botGlow))
        val inset = maxOf(1, dp(1.2f))
        ld.setLayerInset(1, inset, inset, inset, dp(18f))
        ld.setLayerInset(2, inset, dp(24f), inset, inset)
        return ld
    }

    private fun glassPillBg(fillHex: String, strokeHex: String, radiusDp: Float = 15f): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(maxOf(1, dp(1f)), Color.parseColor(strokeHex))
        }
    }

    private fun activeDangerBtnBg(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#EF4444"), Color.parseColor("#DC2626"))
        ).apply {
            cornerRadius = dp(15f).toFloat()
            setStroke(maxOf(1, dp(1f)), Color.parseColor("#80FFFFFF"))
        }
    }

    fun showConfirmDialog(
        activity: Activity?,
        category: String,
        title: String,
        targetLabel: String,
        badges: List<String>,
        safeBadge: String,
        desc: String,
        btnText: String,
        highRisk: Boolean,
        onProceed: Runnable
    ) {
        val act = activity ?: return
        if (act.isFinishing || act.isDestroyed) return
        dialogOpen = true

        AndroidUtilities.runOnUIThread {
            try {
                if (act.isFinishing || act.isDestroyed) {
                    dialogOpen = false
                    return@runOnUIThread
                }
                val outer = LinearLayout(act).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
                }
                val card = LinearLayout(act).apply {
                    orientation = LinearLayout.VERTICAL
                    background = liquidModalBg(highRisk)
                    setPadding(dp(22f), dp(22f), dp(22f), dp(20f))
                }

                val headerRow = LinearLayout(act).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val dot = View(act).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor(if (highRisk) "#F43F5E" else "#FB7185"))
                    }
                }
                headerRow.addView(dot, LinearLayout.LayoutParams(dp(7f), dp(7f)).apply { rightMargin = dp(8f) })

                val catTv = TextView(act).apply {
                    text = category
                    setTextColor(Color.parseColor("#FDA4AF"))
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
                    typeface = font(true)
                    isSingleLine = true
                }
                headerRow.addView(catTv)
                card.addView(headerRow, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8f) })

                val titleTv = TextView(act).apply {
                    text = title
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f)
                    typeface = font(true)
                }
                card.addView(titleTv, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10f) })

                val targetTv = TextView(act).apply {
                    text = targetLabel
                    setTextColor(Color.parseColor("#7DD3FC"))
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                    typeface = font(true)
                    setPadding(dp(12f), dp(7f), dp(12f), dp(7f))
                    background = glassPillBg("#14FFFFFF", "#2EFFFFFF", 12f)
                }
                card.addView(targetTv, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12f) })

                if (badges.isNotEmpty()) {
                    badges.take(4).forEach { bText ->
                        val bTv = TextView(act).apply {
                            text = bText
                            setTextColor(Color.parseColor(if (highRisk) "#FECDD3" else "#FDE68A"))
                            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                            typeface = font(true)
                            setPadding(dp(11f), dp(6f), dp(11f), dp(6f))
                            background = glassPillBg(
                                if (highRisk) "#2BE11D48" else "#22F59E0B",
                                if (highRisk) "#55FB7185" else "#44FBBF24",
                                11f
                            )
                        }
                        card.addView(bTv, LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(8f) })
                    }
                } else if (safeBadge.isNotEmpty()) {
                    val sTv = TextView(act).apply {
                        text = safeBadge
                        setTextColor(Color.parseColor("#6EE7B7"))
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                        typeface = font(true)
                        setPadding(dp(11f), dp(6f), dp(11f), dp(6f))
                        background = glassPillBg("#1E10B981", "#4434D399", 11f)
                    }
                    card.addView(sTv, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(10f) })
                }

                val descTv = TextView(act).apply {
                    text = desc
                    setTextColor(Color.parseColor("#CBD5E1"))
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                    typeface = font(false)
                    setLineSpacing(dp(3f).toFloat(), 1f)
                }
                card.addView(descTv, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(16f) })

                val inBg = glassPillBg("#1AFFFFFF", "#36FFFFFF", 15f)
                val inputEt = EditText(act).apply {
                    hint = "$CONFIRM_WORD soʻzini yozing"
                    setTextColor(Color.WHITE)
                    setHintTextColor(Color.parseColor("#64748B"))
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
                    typeface = font(true)
                    isSingleLine = true
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    setPadding(dp(15f), dp(12f), dp(15f), dp(12f))
                    background = inBg
                }
                card.addView(inputEt, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(18f) })

                val btnRow = LinearLayout(act).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val cancelBtn = TextView(act).apply {
                    text = "Bekor qilish"
                    setTextColor(Color.parseColor("#E2E8F0"))
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                    typeface = font(true)
                    gravity = Gravity.CENTER
                    setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
                    background = glassPillBg("#1AFFFFFF", "#30FFFFFF", 15f)
                }
                val confirmBtn = TextView(act).apply {
                    text = btnText
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                    typeface = font(true)
                    gravity = Gravity.CENTER
                    setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
                    background = glassPillBg("#26EF4444", "#33FDA4AF", 15f)
                    isEnabled = false
                    alpha = 0.42f
                }
                btnRow.addView(cancelBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = dp(10f)
                })
                btnRow.addView(confirmBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                card.addView(btnRow)
                outer.addView(card)

                val dialog = AlertDialog.Builder(act)
                    .setView(outer)
                    .setCancelable(true)
                    .create()
                dialog.setOnDismissListener { dialogOpen = false }
                dialog.show()

                dialog.window?.apply {
                    setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                    setDimAmount(0.58f)
                }

                card.scaleX = 0.94f
                card.scaleY = 0.94f
                card.alpha = 0f
                card.animate().scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(220L)
                    .setInterpolator(DecelerateInterpolator(1.6f))
                    .start()

                cancelBtn.setOnClickListener {
                    dialogOpen = false
                    try { dialog.dismiss() } catch (_: Throwable) {}
                }
                confirmBtn.setOnClickListener {
                    if (!confirmBtn.isEnabled) return@setOnClickListener
                    dialogOpen = false
                    try { dialog.dismiss() } catch (_: Throwable) {}
                    grantBypass(3.0)
                    onProceed.run()
                }
                inputEt.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        val matched = (s?.toString() ?: "").trim().lowercase(Locale.ROOT) == CONFIRM_WORD
                        confirmBtn.isEnabled = matched
                        if (matched) {
                            confirmBtn.alpha = 1f
                            confirmBtn.background = activeDangerBtnBg()
                            inBg.setStroke(maxOf(1, dp(1.4f)), Color.parseColor("#34D399"))
                        } else {
                            confirmBtn.alpha = 0.42f
                            confirmBtn.background = glassPillBg("#26EF4444", "#33FDA4AF", 15f)
                            inBg.setStroke(maxOf(1, dp(1f)), Color.parseColor("#36FFFFFF"))
                        }
                    }
                    override fun afterTextChanged(s: Editable?) {}
                })
            } catch (_: Throwable) {
                dialogOpen = false
            }
        }
    }
}
