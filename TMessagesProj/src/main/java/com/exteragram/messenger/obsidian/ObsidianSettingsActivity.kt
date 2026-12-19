package com.exteragram.messenger.obsidian

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Cells.TextInfoPrivacyCell
import org.telegram.ui.Cells.TextSettingsCell
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView

internal fun applyObsidianCardStyle(view: View, top: Boolean, bottom: Boolean) {
    val r = AndroidUtilities.dp(16f).toFloat()
    view.background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Theme.getColor(Theme.key_windowBackgroundWhite))
        cornerRadii = floatArrayOf(
            if (top) r else 0f, if (top) r else 0f,
            if (top) r else 0f, if (top) r else 0f,
            if (bottom) r else 0f, if (bottom) r else 0f,
            if (bottom) r else 0f, if (bottom) r else 0f
        )
    }
    view.clipToOutline = true
    val lp = (view.layoutParams as? RecyclerView.LayoutParams) ?: RecyclerView.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
    val h = AndroidUtilities.dp(12f)
    lp.setMargins(h, 0, h, if (bottom) AndroidUtilities.dp(4f) else 0)
    view.layoutParams = lp
}

private class ObsidianIconDrawable(private val kind: Int, color: Int) : Drawable() {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.9f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        this.color = color
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }
    private val path = Path()
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return
        canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.scale(w / 24f, h / 24f)

        when (kind) {
            0 -> { // Ghost
                path.reset()
                path.moveTo(6f, 19f)
                path.lineTo(6f, 10f)
                rect.set(6f, 4f, 18f, 16f)
                path.arcTo(rect, 180f, 180f, false)
                path.lineTo(18f, 19f)
                path.lineTo(15f, 17f)
                path.lineTo(12f, 19f)
                path.lineTo(9f, 17f)
                path.close()
                canvas.drawPath(path, stroke)
                canvas.drawCircle(9.8f, 10.5f, 1.15f, fill)
                canvas.drawCircle(14.2f, 10.5f, 1.15f, fill)
            }
            1 -> { // Spy
                rect.set(5f, 8f, 19f, 19f)
                canvas.drawRoundRect(rect, 4f, 4f, stroke)
                canvas.drawLine(12f, 8f, 12f, 5f, stroke)
                canvas.drawCircle(12f, 4f, 1f, fill)
                canvas.drawCircle(9.5f, 13f, 1.1f, fill)
                canvas.drawCircle(14.5f, 13f, 1.1f, fill)
                canvas.drawLine(9.5f, 16f, 14.5f, 16f, stroke)
            }
            2 -> { // Shield
                path.reset()
                path.moveTo(12f, 3.5f)
                path.lineTo(19f, 6.5f)
                path.lineTo(19f, 12f)
                path.quadTo(19f, 17.5f, 12f, 20.5f)
                path.quadTo(5f, 17.5f, 5f, 12f)
                path.lineTo(5f, 6.5f)
                path.close()
                canvas.drawPath(path, stroke)
                path.reset()
                path.moveTo(9f, 12f)
                path.lineTo(11.2f, 14.2f)
                path.lineTo(15.2f, 10f)
                canvas.drawPath(path, stroke)
            }
            3 -> { // Glass Touch
                canvas.drawCircle(12f, 12f, 8f, stroke)
                path.reset()
                path.moveTo(12f, 7f)
                path.quadTo(12f, 12f, 17f, 12f)
                path.quadTo(12f, 12f, 12f, 17f)
                path.quadTo(12f, 12f, 7f, 12f)
                path.quadTo(12f, 12f, 12f, 7f)
                canvas.drawPath(path, stroke)
            }
            4 -> { // Translit
                canvas.drawCircle(12f, 12f, 8.2f, stroke)
                rect.set(8.2f, 3.8f, 15.8f, 20.2f)
                canvas.drawOval(rect, stroke)
                canvas.drawLine(4f, 12f, 20f, 12f, stroke)
            }
            5 -> { // Release channel (megaphone)
                path.reset()
                path.moveTo(4.5f, 10f)
                path.lineTo(8.5f, 10f)
                path.lineTo(16.5f, 6f)
                path.lineTo(16.5f, 18f)
                path.lineTo(8.5f, 14f)
                path.lineTo(4.5f, 14f)
                path.close()
                canvas.drawPath(path, stroke)
                canvas.drawLine(8.5f, 14f, 9.8f, 19f, stroke)
                rect.set(17.5f, 9.5f, 20.5f, 14.5f)
                canvas.drawArc(rect, -60f, 120f, false, stroke)
            }
            else -> { // News channel (broadcast)
                canvas.drawCircle(12f, 12f, 1.8f, fill)
                rect.set(7.5f, 7.5f, 16.5f, 16.5f)
                canvas.drawArc(rect, -45f, 90f, false, stroke)
                canvas.drawArc(rect, 135f, 90f, false, stroke)
                rect.set(4f, 4f, 20f, 20f)
                canvas.drawArc(rect, -45f, 90f, false, stroke)
                canvas.drawArc(rect, 135f, 90f, false, stroke)
            }
        }
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {
        stroke.alpha = alpha
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        stroke.colorFilter = colorFilter
        fill.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

private class ObsidianMenuRow(context: Context) : FrameLayout(context) {
    private val iconView = ImageView(context)
    private val titleView = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
        setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
    }
    private val valueView = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
        setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText))
    }
    private val divider = View(context).apply {
        setBackgroundColor(Theme.getColor(Theme.key_divider))
    }

    init {
        minimumHeight = AndroidUtilities.dp(50f)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(11f))
        }
        row.addView(iconView, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
            marginEnd = AndroidUtilities.dp(18f)
        })
        row.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(valueView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = AndroidUtilities.dp(12f)
        })
        addView(row, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
        addView(divider, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 1f, Gravity.BOTTOM, 58f, 0f, 0f, 0f))
    }

    fun bind(iconKind: Int, title: String, value: String? = null, showDivider: Boolean) {
        iconView.setImageDrawable(ObsidianIconDrawable(iconKind, Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon)))
        titleView.text = title
        if (value.isNullOrEmpty()) {
            valueView.visibility = View.GONE
        } else {
            valueView.text = value
            valueView.visibility = View.VISIBLE
        }
        divider.visibility = if (showDivider) View.VISIBLE else View.GONE
    }
}

private class ObsidianHeaderCard(context: Context) : LinearLayout(context) {
    init {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(22f), AndroidUtilities.dp(16f), AndroidUtilities.dp(18f))

        val iconHolder = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = AndroidUtilities.dp(20f).toFloat()
                setColor(Theme.getColor(Theme.key_windowBackgroundWhite))
            }
            clipToOutline = true
        }
        val iconView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            val drawable = try {
                context.packageManager.getApplicationIcon(context.applicationInfo)
            } catch (_: Exception) {
                null
            }
            setImageDrawable(drawable)
        }
        iconHolder.addView(iconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        addView(iconHolder, LinearLayout.LayoutParams(AndroidUtilities.dp(76f), AndroidUtilities.dp(76f)))

        val titleView = TextView(context).apply {
            text = "Obsidian"
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f)
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
        }
        addView(titleView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(12f)
        })

        val versionText = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "13.2.2"
        } catch (_: Exception) {
            "13.2.2"
        }
        val versionView = TextView(context).apply {
            text = versionText
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText))
        }
        addView(versionView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
    }
}

private class ObsidianAttachmentLimitCell(context: Context) : LinearLayout(context) {
    private val labels = arrayOf("300 MB", "1 GB", "2 GB", "5 GB", "16 GB", "Cheksiz")
    private val labelViews = ArrayList<TextView>()
    private val seekBar = SeekBar(context)

    init {
        orientation = LinearLayout.VERTICAL
        setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f))

        val labelsRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEachIndexed { idx, label ->
            val tv = TextView(context).apply {
                text = label
                gravity = if (idx == 0) Gravity.START else if (idx == labels.lastIndex) Gravity.END else Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            }
            labelViews.add(tv)
            labelsRow.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        addView(labelsRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        seekBar.max = labels.lastIndex
        seekBar.progress = ObsidianConfig.spyAttachmentsLimitIndex.coerceIn(0, labels.lastIndex)
        updateLabels(seekBar.progress)
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                ObsidianConfig.spyAttachmentsLimitIndex = progress
                updateLabels(progress)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        addView(seekBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(6f)
        })
    }

    private fun updateLabels(active: Int) {
        val activeColor = Theme.getColor(Theme.key_windowBackgroundWhiteValueText)
        val idleColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText)
        labelViews.forEachIndexed { idx, tv ->
            tv.setTextColor(if (idx == active) activeColor else idleColor)
            tv.typeface = if (idx == active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }
}

class ObsidianSettingsActivity : BaseFragment() {

    private lateinit var listView: RecyclerListView
    private lateinit var adapter: ListAdapter

    private val heroRow = 0
    private val catHeaderRow = 1
    private val ghostRow = 2
    private val spyRow = 3
    private val antiScamRow = 4
    private val glassRow = 5
    private val translitRow = 6
    private val linksHeaderRow = 7
    private val releaseRow = 8
    private val newsRow = 9
    private val footerRow = 10
    private val rowCount = 11

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val frame = FrameLayout(context).apply {
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        }
        fragmentView = frame

        adapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = this@ObsidianSettingsActivity.adapter
            setOnItemClickListener { _, position -> handleItemClick(position) }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) adapter.notifyDataSetChanged()
    }

    private fun handleItemClick(position: Int) {
        val ctx = parentActivity ?: return
        when (position) {
            ghostRow -> presentFragment(ObsidianGhostActivity())
            spyRow -> presentFragment(ObsidianSpyActivity())
            antiScamRow -> presentFragment(ObsidianAntiScamActivity())
            glassRow -> presentFragment(ObsidianGlassActivity())
            translitRow -> {
                val modes = arrayOf(
                    "O\u02bbchiq",
                    "Lotin \u2192 Kirill",
                    "Kirill \u2192 Lotin",
                    "Yangi alifbo (\u00f6, \u011f, \u015f, \u00e7)"
                )
                AlertDialog.Builder(ctx)
                    .setTitle("Obsidian Tarjima")
                    .setItems(modes) { _, which ->
                        ObsidianConfig.uzbekTranslitMode = which
                        ObsidianConfig.uzbekTranslitEnabled = (which != 0)
                        adapter.notifyItemChanged(translitRow)
                    }
                    .setNegativeButton("Bekor qilish", null)
                    .show()
            }
            releaseRow -> Browser.openUrl(ctx, ObsidianConfig.RELEASE_CHANNEL_URL)
            newsRow -> Browser.openUrl(ctx, ObsidianConfig.NEWS_CHANNEL_URL)
        }
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean = holder.itemViewType == 2

        override fun getItemViewType(position: Int): Int = when (position) {
            heroRow -> 0
            catHeaderRow, linksHeaderRow -> 1
            footerRow -> 3
            else -> 2
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                0 -> ObsidianHeaderCard(context)
                1 -> HeaderCell(context).apply { setBackgroundColor(Color.TRANSPARENT) }
                2 -> ObsidianMenuRow(context)
                else -> TextInfoPrivacyCell(context)
            }
            view.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (position) {
                catHeaderRow -> (holder.itemView as HeaderCell).setText("Turkum")
                linksHeaderRow -> (holder.itemView as HeaderCell).setText("Havolalar")
                ghostRow -> {
                    val row = holder.itemView as ObsidianMenuRow
                    val active = ObsidianConfig.ghostEnabledCount()
                    row.bind(0, "Ghost Mode", if (active > 0) "$active/5" else null, true)
                    applyObsidianCardStyle(row, top = true, bottom = false)
                }
                spyRow -> {
                    val row = holder.itemView as ObsidianMenuRow
                    row.bind(1, "Spy", null, true)
                    applyObsidianCardStyle(row, top = false, bottom = false)
                }
                antiScamRow -> {
                    val row = holder.itemView as ObsidianMenuRow
                    row.bind(2, "Anti-Scam Qalqon", if (ObsidianConfig.antiScamEnabled) "Faol" else "Oʻchiq", true)
                    applyObsidianCardStyle(row, top = false, bottom = false)
                }
                glassRow -> {
                    val row = holder.itemView as ObsidianMenuRow
                    row.bind(3, "Glass Touch", null, true)
                    applyObsidianCardStyle(row, top = false, bottom = false)
                }
                translitRow -> {
                    val row = holder.itemView as ObsidianMenuRow
                    val modeLabels = arrayOf("O\u02bbchiq", "Lotin \u2192 Kirill", "Kirill \u2192 Lotin", "Yangi alifbo")
                    val curMode = if (ObsidianConfig.uzbekTranslitEnabled) ObsidianConfig.uzbekTranslitMode.coerceIn(0, 3) else 0
                    row.bind(4, "Lotin \u2194 Kirill", modeLabels[curMode], false)
                    applyObsidianCardStyle(row, top = false, bottom = true)
                }
                releaseRow -> {
                    val row = holder.itemView as ObsidianMenuRow
                    row.bind(5, "Relizlar", "@${ObsidianConfig.RELEASE_CHANNEL_USERNAME}", true)
                    applyObsidianCardStyle(row, top = true, bottom = false)
                }
                newsRow -> {
                    val row = holder.itemView as ObsidianMenuRow
                    row.bind(6, "Yangiliklar", "@${ObsidianConfig.NEWS_CHANNEL_USERNAME}", false)
                    applyObsidianCardStyle(row, top = false, bottom = true)
                }
                footerRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Obsidian • Shohruh tomonidan maxsus yigʻilgan kiberxavfsizlik va Liquid Glass mijozi."
                )
            }
        }
    }
}

class ObsidianGhostActivity : BaseFragment() {

    private lateinit var adapter: ListAdapter
    private var expanded = false
    private val soundOptions = arrayOf("Hech qachon", "Doim", "Ghost rejimda")

    private var rowCount = 0
    private var headerRow = -1
    private var masterRow = -1
    private var expandRow = -1
    private var hideOnlineRow = -1
    private var hideReadRow = -1
    private var hideStoriesRow = -1
    private var hideTypingRow = -1
    private var hideAudioRow = -1
    private var readOnInteractRow = -1
    private var readOnInteractInfoRow = -1
    private var scheduleRow = -1
    private var scheduleInfoRow = -1
    private var soundRow = -1
    private var soundInfoRow = -1
    private var storyAlertRow = -1
    private var storyAlertInfoRow = -1

    override fun onFragmentCreate(): Boolean {
        updateRows()
        return super.onFragmentCreate()
    }

    private fun updateRows() {
        rowCount = 0
        headerRow = rowCount++
        masterRow = rowCount++
        expandRow = rowCount++
        if (expanded) {
            hideOnlineRow = rowCount++
            hideReadRow = rowCount++
            hideStoriesRow = rowCount++
            hideTypingRow = rowCount++
            hideAudioRow = rowCount++
        } else {
            hideOnlineRow = -1
            hideReadRow = -1
            hideStoriesRow = -1
            hideTypingRow = -1
            hideAudioRow = -1
        }
        readOnInteractRow = rowCount++
        readOnInteractInfoRow = rowCount++
        scheduleRow = rowCount++
        scheduleInfoRow = rowCount++
        soundRow = rowCount++
        soundInfoRow = rowCount++
        storyAlertRow = rowCount++
        storyAlertInfoRow = rowCount++
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Ghost Mode")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val frame = FrameLayout(context).apply {
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        }
        fragmentView = frame
        adapter = ListAdapter(context)
        val listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = this@ObsidianGhostActivity.adapter
            setOnItemClickListener { view, position -> handleClick(view, position) }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private fun handleClick(view: View, position: Int) {
        val ctx = parentActivity ?: return
        when (position) {
            masterRow -> {
                val enableAll = ObsidianConfig.ghostEnabledCount() < 5
                ObsidianConfig.setAllGhostFlags(enableAll)
                adapter.notifyDataSetChanged()
            }
            expandRow -> {
                expanded = !expanded
                updateRows()
                adapter.notifyDataSetChanged()
            }
            hideOnlineRow -> toggleSub(view, !ObsidianConfig.ghostHideOnline) { ObsidianConfig.ghostHideOnline = it }
            hideReadRow -> toggleSub(view, !ObsidianConfig.ghostHideRead) { ObsidianConfig.ghostHideRead = it }
            hideStoriesRow -> toggleSub(view, !ObsidianConfig.ghostHideStories) { ObsidianConfig.ghostHideStories = it }
            hideTypingRow -> toggleSub(view, !ObsidianConfig.ghostHideTyping) { ObsidianConfig.ghostHideTyping = it }
            hideAudioRow -> toggleSub(view, !ObsidianConfig.ghostHideAudioRead) { ObsidianConfig.ghostHideAudioRead = it }
            readOnInteractRow -> {
                val nv = !ObsidianConfig.ghostReadOnInteract
                ObsidianConfig.ghostReadOnInteract = nv
                (view as? TextCheckCell)?.isChecked = nv
            }
            scheduleRow -> {
                val nv = !ObsidianConfig.ghostScheduleMessages
                ObsidianConfig.ghostScheduleMessages = nv
                (view as? TextCheckCell)?.isChecked = nv
            }
            soundRow -> {
                AlertDialog.Builder(ctx)
                    .setTitle("Ovozsiz yuborish")
                    .setItems(soundOptions) { _, which ->
                        ObsidianConfig.ghostSendWithoutSound = which
                        adapter.notifyItemChanged(soundRow)
                    }
                    .setNegativeButton("Bekor qilish", null)
                    .show()
            }
            storyAlertRow -> {
                val nv = !ObsidianConfig.ghostStoryAlert
                ObsidianConfig.ghostStoryAlert = nv
                (view as? TextCheckCell)?.isChecked = nv
            }
        }
    }

    private fun toggleSub(view: View, newVal: Boolean, setter: (Boolean) -> Unit) {
        setter(newVal)
        ObsidianConfig.ghostModeEnabled = ObsidianConfig.ghostEnabledCount() > 0
        (view as? TextCheckCell)?.isChecked = newVal
        adapter.notifyItemChanged(masterRow)
        adapter.notifyItemChanged(expandRow)
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            return holder.itemViewType == 1 || holder.itemViewType == 2
        }

        override fun getItemViewType(position: Int): Int = when (position) {
            headerRow -> 0
            expandRow, soundRow -> 2
            readOnInteractInfoRow, scheduleInfoRow, soundInfoRow, storyAlertInfoRow -> 3
            else -> 1
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                0 -> HeaderCell(context).apply { setBackgroundColor(Color.TRANSPARENT) }
                1 -> TextCheckCell(context)
                2 -> TextSettingsCell(context)
                else -> TextInfoPrivacyCell(context)
            }
            view.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val count = ObsidianConfig.ghostEnabledCount()
            when (position) {
                headerRow -> (holder.itemView as HeaderCell).setText("Ghost essentials")
                masterRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Ghost Mode $count/5", count > 0, true)
                    applyObsidianCardStyle(cell, top = true, bottom = false)
                }
                expandRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextAndValue("Bandlarni koʻrsatish", "$count/5 ${if (expanded) "▲" else "▼"}", true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                hideOnlineRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Onlayn holatni yashirish", ObsidianConfig.ghostHideOnline, true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                hideReadRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Oʻqilganini yashirish", ObsidianConfig.ghostHideRead, true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                hideStoriesRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Hikoyalarni yashirin koʻrish", ObsidianConfig.ghostHideStories, true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                hideTypingRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Yozmoqda holatini yashirish", ObsidianConfig.ghostHideTyping, true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                hideAudioRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Ovozli xabar oʻqilganini yashirish", ObsidianConfig.ghostHideAudioRead, true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                readOnInteractRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Read on Interact", ObsidianConfig.ghostReadOnInteract, false)
                    applyObsidianCardStyle(cell, top = false, bottom = true)
                }
                readOnInteractInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Yangi xabar yuborilganda yoki reaksiya bosilganda chatni avtomatik oʻqilgan deb belgilaydi."
                )
                scheduleRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Schedule Messages", ObsidianConfig.ghostScheduleMessages, false)
                    applyObsidianCardStyle(cell, top = true, bottom = true)
                }
                scheduleInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Onlayn koʻrinmaslik uchun xabarlarni ~12 soniyaga rejalashtirib yuboradi (kuchsiz tarmoqda tavsiya etilmaydi)."
                )
                soundRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextAndValue("Send without Sound", soundOptions[ObsidianConfig.ghostSendWithoutSound.coerceIn(0, 2)], false)
                    applyObsidianCardStyle(cell, top = true, bottom = true)
                }
                soundInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Yuboriladigan xabarlarni sukut boʻyicha ovozsiz joʻnatadi."
                )
                storyAlertRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Story Ghost Mode Alert", ObsidianConfig.ghostStoryAlert, false)
                    applyObsidianCardStyle(cell, top = true, bottom = true)
                }
                storyAlertInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Hikoya ochishdan oldin Ghost Mode yoqishni taklif qiladi. Izoh: server soʻrovlarini tutuvchi yadro 2-qadamda ulanadi."
                )
            }
        }
    }
}

class ObsidianSpyActivity : BaseFragment() {

    private lateinit var adapter: ListAdapter

    private val headerRow = 0
    private val saveDeletedRow = 1
    private val saveEditsRow = 2
    private val exclusionsRow = 3
    private val gap1Row = 4
    private val saveAttachRow = 5
    private val attachFolderRow = 6
    private val attachSliderRow = 7
    private val attachInfoRow = 8
    private val saveReadDateRow = 9
    private val readDateInfoRow = 10
    private val saveLastSeenRow = 11
    private val lastSeenInfoRow = 12
    private val exportDbRow = 13
    private val importDbRow = 14
    private val footerRow = 15
    private val rowCount = 16

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Spy")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val frame = FrameLayout(context).apply {
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        }
        fragmentView = frame
        adapter = ListAdapter(context)
        val listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = this@ObsidianSpyActivity.adapter
            setOnItemClickListener { view, position -> handleClick(view, position) }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private fun handleClick(view: View, position: Int) {
        val ctx = parentActivity ?: return
        when (position) {
            saveDeletedRow -> toggle(view, !ObsidianConfig.antiDeleteEnabled) { ObsidianConfig.antiDeleteEnabled = it }
            saveEditsRow -> toggle(view, !ObsidianConfig.spySaveEdits) { ObsidianConfig.spySaveEdits = it }
            exclusionsRow -> showExclusionsDialog(ctx)
            saveAttachRow -> toggle(view, !ObsidianConfig.spySaveAttachments) { ObsidianConfig.spySaveAttachments = it }
            attachFolderRow -> ObsidianSpy.showAttachmentsFolderDialog(ctx)
            saveReadDateRow -> toggle(view, !ObsidianConfig.spySaveReadDate) { ObsidianConfig.spySaveReadDate = it }
            saveLastSeenRow -> toggle(view, !ObsidianConfig.spySaveLastSeen) { ObsidianConfig.spySaveLastSeen = it }
            exportDbRow, importDbRow -> {
                AlertDialog.Builder(ctx)
                    .setTitle(if (position == exportDbRow) "Export Database" else "Import Database")
                    .setMessage("SQLite baza bilan ishlash 2-qadamda ulanadi.")
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
    }

    private fun toggle(view: View, newVal: Boolean, setter: (Boolean) -> Unit) {
        setter(newVal)
        (view as? TextCheckCell)?.isChecked = newVal
    }

    private fun showExclusionsDialog(ctx: Context) {
        val container = FrameLayout(ctx)
        val pad = AndroidUtilities.dp(24f)
        container.setPadding(pad, AndroidUtilities.dp(8f), pad, AndroidUtilities.dp(4f))
        val edit = EditText(ctx).apply {
            setText(ObsidianConfig.spyExclusions)
            hint = "@username yoki chat ID (vergul bilan)"
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        container.addView(edit)
        AlertDialog.Builder(ctx)
            .setTitle("Manage Exclusions")
            .setView(container)
            .setPositiveButton("Saqlash") { _, _ ->
                ObsidianConfig.spyExclusions = edit.text.toString().trim()
                adapter.notifyItemChanged(exclusionsRow)
            }
            .setNegativeButton("Bekor qilish", null)
            .show()
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            return holder.itemViewType == 1 || holder.itemViewType == 2
        }

        override fun getItemViewType(position: Int): Int = when (position) {
            headerRow -> 0
            saveDeletedRow, saveEditsRow, saveAttachRow, saveReadDateRow, saveLastSeenRow -> 1
            exclusionsRow, attachFolderRow, exportDbRow, importDbRow -> 2
            attachSliderRow -> 3
            gap1Row -> 4
            else -> 5
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                0 -> HeaderCell(context).apply { setBackgroundColor(Color.TRANSPARENT) }
                1 -> TextCheckCell(context)
                2 -> TextSettingsCell(context)
                3 -> ObsidianAttachmentLimitCell(context)
                4 -> View(context).apply {
                    layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(12f))
                }
                else -> TextInfoPrivacyCell(context)
            }
            if (viewType != 4) {
                view.layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (position) {
                headerRow -> (holder.itemView as HeaderCell).setText("Spy essentials")
                saveDeletedRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Save Deleted Messages", ObsidianConfig.antiDeleteEnabled, true)
                    applyObsidianCardStyle(cell, top = true, bottom = false)
                }
                saveEditsRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Save Edits History", ObsidianConfig.spySaveEdits, true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                exclusionsRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    val v = ObsidianConfig.spyExclusions.ifEmpty { "Yoʻq" }
                    cell.setTextAndValue("Manage Exclusions", if (v.length > 18) v.take(18) + "…" else v, false)
                    applyObsidianCardStyle(cell, top = false, bottom = true)
                }
                saveAttachRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Save Attachments", ObsidianConfig.spySaveAttachments, true)
                    applyObsidianCardStyle(cell, top = true, bottom = false)
                }
                attachFolderRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextAndValue("Attachments Folder", "Saved Attachments", true)
                    applyObsidianCardStyle(cell, top = false, bottom = false)
                }
                attachSliderRow -> applyObsidianCardStyle(holder.itemView, top = false, bottom = true)
                attachInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Fayllar avtomatik oʻchirilmaydi. Hajm chegarasini slayder orqali belgilash mumkin."
                )
                saveReadDateRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Save Read Date", ObsidianConfig.spySaveReadDate, false)
                    applyObsidianCardStyle(cell, top = true, bottom = true)
                }
                readDateInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Telegram oʻqilgan vaqtni koʻrsatmasa, mahalliy saqlangan vaqt koʻrinadi."
                )
                saveLastSeenRow -> {
                    val cell = holder.itemView as TextCheckCell
                    cell.setTextAndCheck("Save Last Seen Date", ObsidianConfig.spySaveLastSeen, false)
                    applyObsidianCardStyle(cell, top = true, bottom = true)
                }
                lastSeenInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Onlayn holati yashirilgan foydalanuvchilarning taxminiy oxirgi faolligini saqlaydi."
                )
                exportDbRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setText("Export Database", true)
                    applyObsidianCardStyle(cell, top = true, bottom = false)
                }
                importDbRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setText("Import Database", false)
                    applyObsidianCardStyle(cell, top = false, bottom = true)
                }
                footerRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Izoh: SQLite baza va media fayllarni saqlash mexanizmi 2-qadamda ulanadi."
                )
            }
        }
    }
}

class ObsidianAntiScamActivity : BaseFragment() {

    private lateinit var adapter: ListAdapter
    private val headerRow = 0
    private val antiScamRow = 1
    private val protectApkRow = 2
    private val protectLinksRow = 3
    private val block777000Row = 4
    private val protectContactRow = 5
    private val socialWarningRow = 6
    private val whitelistRow = 7
    private val shadowRow = 8
    private val rowCount = 9

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Anti-Scam Qalqon")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })
        val frame = FrameLayout(context).apply { setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray)) }
        fragmentView = frame
        adapter = ListAdapter(context)
        val listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = this@ObsidianAntiScamActivity.adapter
            setOnItemClickListener { view, position ->
                val ctx = parentActivity ?: return@setOnItemClickListener
                when (position) {
                    antiScamRow -> toggle(view, !ObsidianConfig.antiScamEnabled) { ObsidianConfig.antiScamEnabled = it }
                    protectApkRow -> toggle(view, !ObsidianConfig.protectApk) { ObsidianConfig.protectApk = it }
                    protectLinksRow -> toggle(view, !ObsidianConfig.protectLinks) { ObsidianConfig.protectLinks = it }
                    block777000Row -> toggle(view, !ObsidianConfig.block777000) { ObsidianConfig.block777000 = it }
                    protectContactRow -> toggle(view, !ObsidianConfig.protectContact) { ObsidianConfig.protectContact = it }
                    socialWarningRow -> toggle(view, !ObsidianConfig.socialWarning) { ObsidianConfig.socialWarning = it }
                    whitelistRow -> showWhitelistDialog(ctx)
                }
            }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private fun toggle(view: View, newVal: Boolean, setter: (Boolean) -> Unit) {
        setter(newVal)
        (view as? TextCheckCell)?.isChecked = newVal
    }

    private fun showWhitelistDialog(ctx: Context) {
        val container = FrameLayout(ctx)
        val pad = AndroidUtilities.dp(24f)
        container.setPadding(pad, AndroidUtilities.dp(8f), pad, AndroidUtilities.dp(4f))
        val editText = EditText(ctx).apply {
            setText(ObsidianConfig.customWhitelist)
            hint = "uzum.uz, gov.uz, my.gov.uz"
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        container.addView(editText)
        AlertDialog.Builder(ctx)
            .setTitle("Ishonchli domenlar")
            .setView(container)
            .setPositiveButton("Saqlash") { _, _ ->
                ObsidianConfig.customWhitelist = editText.text.toString().trim()
                adapter.notifyItemChanged(whitelistRow)
            }
            .setNegativeButton("Bekor qilish", null)
            .show()
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = rowCount
        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean = holder.itemViewType == 1 || holder.itemViewType == 2
        override fun getItemViewType(position: Int): Int = when (position) {
            headerRow -> 0
            whitelistRow -> 2
            shadowRow -> 3
            else -> 1
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                0 -> HeaderCell(context).apply { setBackgroundColor(Color.TRANSPARENT) }
                1 -> TextCheckCell(context)
                2 -> TextSettingsCell(context)
                else -> ShadowSectionCell(context)
            }
            view.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (position) {
                headerRow -> (holder.itemView as HeaderCell).setText("Anti-Scam Qalqon 1.3")
                antiScamRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Anti-Scam Qalqon", ObsidianConfig.antiScamEnabled, true)
                    applyObsidianCardStyle(it, true, false)
                }
                protectApkRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("APK ruxsatlar skaneri", ObsidianConfig.protectApk, true)
                    applyObsidianCardStyle(it, false, false)
                }
                protectLinksRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Fishing havolalarni bloklash", ObsidianConfig.protectLinks, true)
                    applyObsidianCardStyle(it, false, false)
                }
                block777000Row -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("777000 kodlarini himoyalash", ObsidianConfig.block777000, true)
                    applyObsidianCardStyle(it, false, false)
                }
                protectContactRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Raqam ulashish qulfi", ObsidianConfig.protectContact, true)
                    applyObsidianCardStyle(it, false, false)
                }
                socialWarningRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Tashqi tarmoq ogohlantirishi", ObsidianConfig.socialWarning, true)
                    applyObsidianCardStyle(it, false, false)
                }
                whitelistRow -> (holder.itemView as TextSettingsCell).also {
                    val v = ObsidianConfig.customWhitelist.ifEmpty { "Boʻsh" }
                    it.setTextAndValue("Ishonchli domenlar", if (v.length > 22) v.take(22) + "…" else v, false)
                    applyObsidianCardStyle(it, false, true)
                }
            }
        }
    }
}

class ObsidianGlassActivity : BaseFragment() {

    private lateinit var adapter: ListAdapter
    private val pressStyles = arrayOf("Siqish (Squeeze)", "Prujina (Spring)", "Jele (Jelly)", "Koʻtarish (Lift)", "Oʻchiq")
    private val depthLevels = arrayOf("Yengil", "Oʻrtacha", "Kuchli")
    private val hapticLevels = arrayOf("Oʻchiq", "Yumshoq", "Aniq")
    private val glassTypes = arrayOf("Oʻchiq", "Xira (Frosted)", "Suyuq (Liquid)", "Rangli (Tinted)", "Zoom", "Qovurgʻali (Ribbed)")
    private val transStyles = arrayOf("Chuqurlik", "Yaqinlashish", "Qatlam", "Prujina", "Oʻchiq")
    private val selectAnims = arrayOf("Oddiy", "Silliq", "Sakrash", "Toʻlqin (Pulse)")
    private val speedNames = arrayOf("Tez", "Oddiy", "Sekin")

    private val headerRow = 0
    private val pressEnabledRow = 1
    private val pressStyleRow = 2
    private val pressDepthRow = 3
    private val hapticRow = 4
    private val lensEnabledRow = 5
    private val lensFollowRow = 6
    private val shineEnabledRow = 7
    private val selectEnabledRow = 8
    private val selectAnimRow = 9
    private val transEnabledRow = 10
    private val glassTypeRow = 11
    private val transStyleRow = 12
    private val backFollowRow = 13
    private val animSpeedRow = 14
    private val shadowRow = 15
    private val rowCount = 16

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Glass Touch")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })
        val frame = FrameLayout(context).apply { setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray)) }
        fragmentView = frame
        adapter = ListAdapter(context)
        val listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = this@ObsidianGlassActivity.adapter
            setOnItemClickListener { view, position ->
                val ctx = parentActivity ?: return@setOnItemClickListener
                when (position) {
                    pressEnabledRow -> toggle(view, !ObsidianConfig.pressEnabled) { ObsidianConfig.pressEnabled = it }
                    pressStyleRow -> pick(ctx, "Bosish animatsiyasi", pressStyles, position) { ObsidianConfig.pressStyle = it }
                    pressDepthRow -> pick(ctx, "Bosish chuqurligi", depthLevels, position) { ObsidianConfig.pressDepth = it }
                    hapticRow -> pick(ctx, "Vibratsiya (Haptic)", hapticLevels, position) { ObsidianConfig.hapticLevel = it }
                    lensEnabledRow -> toggle(view, !ObsidianConfig.lensEnabled) { ObsidianConfig.lensEnabled = it }
                    lensFollowRow -> toggle(view, !ObsidianConfig.lensFollow) { ObsidianConfig.lensFollow = it }
                    shineEnabledRow -> toggle(view, !ObsidianConfig.shineEnabled) { ObsidianConfig.shineEnabled = it }
                    selectEnabledRow -> toggle(view, !ObsidianConfig.selectEnabled) { ObsidianConfig.selectEnabled = it }
                    selectAnimRow -> pick(ctx, "Tanlash animatsiyasi", selectAnims, position) { ObsidianConfig.selectAnim = it }
                    transEnabledRow -> toggle(view, !ObsidianConfig.transEnabled) { ObsidianConfig.transEnabled = it }
                    glassTypeRow -> pick(ctx, "Shisha turi (AGSL)", glassTypes, position) { ObsidianConfig.glassType = it }
                    transStyleRow -> pick(ctx, "Oyna oʻtish uslubi", transStyles, position) { ObsidianConfig.transStyle = it }
                    backFollowRow -> toggle(view, !ObsidianConfig.backFollow) { ObsidianConfig.backFollow = it }
                    animSpeedRow -> pick(ctx, "Animatsiya tezligi", speedNames, position) { ObsidianConfig.animSpeed = it }
                }
            }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private fun toggle(view: View, newVal: Boolean, setter: (Boolean) -> Unit) {
        setter(newVal)
        (view as? TextCheckCell)?.isChecked = newVal
    }

    private fun pick(ctx: Context, title: String, items: Array<String>, pos: Int, setter: (Int) -> Unit) {
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setItems(items) { _, which ->
                setter(which)
                adapter.notifyItemChanged(pos)
            }
            .setNegativeButton("Bekor qilish", null)
            .show()
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = rowCount
        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean = holder.itemViewType == 1 || holder.itemViewType == 2
        override fun getItemViewType(position: Int): Int = when (position) {
            headerRow -> 0
            pressStyleRow, pressDepthRow, hapticRow, selectAnimRow, glassTypeRow, transStyleRow, animSpeedRow -> 2
            shadowRow -> 3
            else -> 1
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                0 -> HeaderCell(context).apply { setBackgroundColor(Color.TRANSPARENT) }
                1 -> TextCheckCell(context)
                2 -> TextSettingsCell(context)
                else -> ShadowSectionCell(context)
            }
            view.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (position) {
                headerRow -> (holder.itemView as HeaderCell).setText("Glass Touch 1.0 (Liquid Glass)")
                pressEnabledRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Teginish fizikasi", ObsidianConfig.pressEnabled, true)
                    applyObsidianCardStyle(it, true, false)
                }
                pressStyleRow -> (holder.itemView as TextSettingsCell).also {
                    it.setTextAndValue("Bosish uslubi", pressStyles[ObsidianConfig.pressStyle.coerceIn(0, 4)], true)
                    applyObsidianCardStyle(it, false, false)
                }
                pressDepthRow -> (holder.itemView as TextSettingsCell).also {
                    it.setTextAndValue("Bosish chuqurligi", depthLevels[ObsidianConfig.pressDepth.coerceIn(0, 2)], true)
                    applyObsidianCardStyle(it, false, false)
                }
                hapticRow -> (holder.itemView as TextSettingsCell).also {
                    it.setTextAndValue("Vibratsiya", hapticLevels[ObsidianConfig.hapticLevel.coerceIn(0, 2)], true)
                    applyObsidianCardStyle(it, false, false)
                }
                lensEnabledRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Barmoq linzasi (Android 13+)", ObsidianConfig.lensEnabled, true)
                    applyObsidianCardStyle(it, false, false)
                }
                lensFollowRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Linza barmoqni kuzatsin", ObsidianConfig.lensFollow, true)
                    applyObsidianCardStyle(it, false, false)
                }
                shineEnabledRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Shisha yaltirashi (Shine)", ObsidianConfig.shineEnabled, true)
                    applyObsidianCardStyle(it, false, false)
                }
                selectEnabledRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Albom va xabar shisha ramkasi", ObsidianConfig.selectEnabled, true)
                    applyObsidianCardStyle(it, false, false)
                }
                selectAnimRow -> (holder.itemView as TextSettingsCell).also {
                    it.setTextAndValue("Tanlash animatsiyasi", selectAnims[ObsidianConfig.selectAnim.coerceIn(0, 3)], true)
                    applyObsidianCardStyle(it, false, false)
                }
                transEnabledRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Oyna oʻtish effektlari", ObsidianConfig.transEnabled, true)
                    applyObsidianCardStyle(it, false, false)
                }
                glassTypeRow -> (holder.itemView as TextSettingsCell).also {
                    it.setTextAndValue("Shisha turi (AGSL)", glassTypes[ObsidianConfig.glassType.coerceIn(0, 5)], true)
                    applyObsidianCardStyle(it, false, false)
                }
                transStyleRow -> (holder.itemView as TextSettingsCell).also {
                    it.setTextAndValue("Oʻtish uslubi", transStyles[ObsidianConfig.transStyle.coerceIn(0, 4)], true)
                    applyObsidianCardStyle(it, false, false)
                }
                backFollowRow -> (holder.itemView as TextCheckCell).also {
                    it.setTextAndCheck("Orqaga surish shishasi", ObsidianConfig.backFollow, true)
                    applyObsidianCardStyle(it, false, false)
                }
                animSpeedRow -> (holder.itemView as TextSettingsCell).also {
                    it.setTextAndValue("Animatsiya tezligi", speedNames[ObsidianConfig.animSpeed.coerceIn(0, 2)], false)
                    applyObsidianCardStyle(it, false, true)
                }
            }
        }
    }
}
