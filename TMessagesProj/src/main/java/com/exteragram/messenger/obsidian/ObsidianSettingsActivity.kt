package com.exteragram.messenger.obsidian

import android.content.Context
import android.text.InputType
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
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

class ObsidianSettingsActivity : BaseFragment() {

    private lateinit var listView: RecyclerListView
    private lateinit var adapter: ListAdapter

    private val pressStyles = arrayOf("Siqish (Squeeze)", "Prujina (Spring)", "Jele (Jelly)", "Koʻtarish (Lift)", "Oʻchiq")
    private val depthLevels = arrayOf("Yengil", "Oʻrtacha", "Kuchli")
    private val hapticLevels = arrayOf("Oʻchiq", "Yumshoq", "Aniq")
    private val glassTypes = arrayOf("Oʻchiq", "Xira (Frosted)", "Suyuq (Liquid)", "Rangli (Tinted)", "Zoom", "Qovurgʻali (Ribbed)")
    private val transStyles = arrayOf("Chuqurlik", "Yaqinlashish", "Qatlam", "Prujina", "Oʻchiq")
    private val selectAnims = arrayOf("Oddiy", "Silliq", "Sakrash", "Toʻlqin (Pulse)")
    private val speedNames = arrayOf("Tez", "Oddiy", "Sekin")

    private var rowCount = 0

    // Anti-Scam 1.3
    private var secHeaderRow = -1
    private var antiScamRow = -1
    private var protectApkRow = -1
    private var protectLinksRow = -1
    private var block777000Row = -1
    private var protectContactRow = -1
    private var socialWarningRow = -1
    private var whitelistRow = -1
    private var secShadowRow = -1

    // Glass Touch 1.0
    private var glassHeaderRow = -1
    private var pressEnabledRow = -1
    private var pressStyleRow = -1
    private var pressDepthRow = -1
    private var hapticRow = -1
    private var lensEnabledRow = -1
    private var lensFollowRow = -1
    private var shineEnabledRow = -1
    private var selectEnabledRow = -1
    private var selectAnimRow = -1
    private var transEnabledRow = -1
    private var glassTypeRow = -1
    private var transStyleRow = -1
    private var backFollowRow = -1
    private var animSpeedRow = -1
    private var glassShadowRow = -1

    // Obsidian Extra
    private var extraHeaderRow = -1
    private var translitRow = -1
    private var ghostRow = -1
    private var antiDeleteRow = -1
    private var footerInfoRow = -1

    override fun onFragmentCreate(): Boolean {
        updateRows()
        return super.onFragmentCreate()
    }

    private fun updateRows() {
        rowCount = 0
        secHeaderRow = rowCount++
        antiScamRow = rowCount++
        protectApkRow = rowCount++
        protectLinksRow = rowCount++
        block777000Row = rowCount++
        protectContactRow = rowCount++
        socialWarningRow = rowCount++
        whitelistRow = rowCount++
        secShadowRow = rowCount++

        glassHeaderRow = rowCount++
        pressEnabledRow = rowCount++
        pressStyleRow = rowCount++
        pressDepthRow = rowCount++
        hapticRow = rowCount++
        lensEnabledRow = rowCount++
        lensFollowRow = rowCount++
        shineEnabledRow = rowCount++
        selectEnabledRow = rowCount++
        selectAnimRow = rowCount++
        transEnabledRow = rowCount++
        glassTypeRow = rowCount++
        transStyleRow = rowCount++
        backFollowRow = rowCount++
        animSpeedRow = rowCount++
        glassShadowRow = rowCount++

        extraHeaderRow = rowCount++
        translitRow = rowCount++
        ghostRow = rowCount++
        antiDeleteRow = rowCount++
        footerInfoRow = rowCount++
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Obsidian")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val frameLayout = FrameLayout(context).apply {
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        }
        fragmentView = frameLayout

        adapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = this@ObsidianSettingsActivity.adapter
            setOnItemClickListener { view, position -> handleItemClick(view, position) }
        }
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private fun handleItemClick(view: View, position: Int) {
        val ctx = parentActivity ?: return
        when (position) {
            antiScamRow -> toggleCheck(view, !ObsidianConfig.antiScamEnabled) { ObsidianConfig.antiScamEnabled = it }
            protectApkRow -> toggleCheck(view, !ObsidianConfig.protectApk) { ObsidianConfig.protectApk = it }
            protectLinksRow -> toggleCheck(view, !ObsidianConfig.protectLinks) { ObsidianConfig.protectLinks = it }
            block777000Row -> toggleCheck(view, !ObsidianConfig.block777000) { ObsidianConfig.block777000 = it }
            protectContactRow -> toggleCheck(view, !ObsidianConfig.protectContact) { ObsidianConfig.protectContact = it }
            socialWarningRow -> toggleCheck(view, !ObsidianConfig.socialWarning) { ObsidianConfig.socialWarning = it }
            whitelistRow -> showWhitelistDialog(ctx, position)

            pressEnabledRow -> toggleCheck(view, !ObsidianConfig.pressEnabled) { ObsidianConfig.pressEnabled = it }
            pressStyleRow -> showChoiceDialog(ctx, "Bosish animatsiyasi", pressStyles) {
                ObsidianConfig.pressStyle = it; adapter.notifyItemChanged(position)
            }
            pressDepthRow -> showChoiceDialog(ctx, "Bosish chuqurligi", depthLevels) {
                ObsidianConfig.pressDepth = it; adapter.notifyItemChanged(position)
            }
            hapticRow -> showChoiceDialog(ctx, "Vibratsiya (Haptic)", hapticLevels) {
                ObsidianConfig.hapticLevel = it; adapter.notifyItemChanged(position)
            }
            lensEnabledRow -> toggleCheck(view, !ObsidianConfig.lensEnabled) { ObsidianConfig.lensEnabled = it }
            lensFollowRow -> toggleCheck(view, !ObsidianConfig.lensFollow) { ObsidianConfig.lensFollow = it }
            shineEnabledRow -> toggleCheck(view, !ObsidianConfig.shineEnabled) { ObsidianConfig.shineEnabled = it }
            selectEnabledRow -> toggleCheck(view, !ObsidianConfig.selectEnabled) { ObsidianConfig.selectEnabled = it }
            selectAnimRow -> showChoiceDialog(ctx, "Tanlash animatsiyasi", selectAnims) {
                ObsidianConfig.selectAnim = it; adapter.notifyItemChanged(position)
            }
            transEnabledRow -> toggleCheck(view, !ObsidianConfig.transEnabled) { ObsidianConfig.transEnabled = it }
            glassTypeRow -> showChoiceDialog(ctx, "Shisha turi (AGSL)", glassTypes) {
                ObsidianConfig.glassType = it; adapter.notifyItemChanged(position)
            }
            transStyleRow -> showChoiceDialog(ctx, "Oyna oʻtish uslubi", transStyles) {
                ObsidianConfig.transStyle = it; adapter.notifyItemChanged(position)
            }
            backFollowRow -> toggleCheck(view, !ObsidianConfig.backFollow) { ObsidianConfig.backFollow = it }
            animSpeedRow -> showChoiceDialog(ctx, "Animatsiya tezligi", speedNames) {
                ObsidianConfig.animSpeed = it; adapter.notifyItemChanged(position)
            }

            translitRow -> toggleCheck(view, !ObsidianConfig.uzbekTranslitEnabled) { ObsidianConfig.uzbekTranslitEnabled = it }
            ghostRow -> toggleCheck(view, !ObsidianConfig.ghostModeEnabled) { ObsidianConfig.ghostModeEnabled = it }
            antiDeleteRow -> toggleCheck(view, !ObsidianConfig.antiDeleteEnabled) { ObsidianConfig.antiDeleteEnabled = it }
        }
    }

    private fun toggleCheck(view: View, newVal: Boolean, setter: (Boolean) -> Unit) {
        setter(newVal)
        (view as? TextCheckCell)?.isChecked = newVal
    }

    private fun showChoiceDialog(ctx: Context, title: String, items: Array<String>, onSelect: (Int) -> Unit) {
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setItems(items) { _, which -> onSelect(which) }
            .setNegativeButton("Bekor qilish", null)
            .show()
    }

    private fun showWhitelistDialog(ctx: Context, position: Int) {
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
                adapter.notifyItemChanged(position)
            }
            .setNegativeButton("Bekor qilish", null)
            .show()
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            val type = holder.itemViewType
            return type == 1 || type == 2
        }

        override fun getItemViewType(position: Int): Int {
            return when (position) {
                secHeaderRow, glassHeaderRow, extraHeaderRow -> 0
                antiScamRow, protectApkRow, protectLinksRow, block777000Row, protectContactRow, socialWarningRow,
                pressEnabledRow, lensEnabledRow, lensFollowRow, shineEnabledRow, selectEnabledRow,
                transEnabledRow, backFollowRow, translitRow, ghostRow, antiDeleteRow -> 1
                whitelistRow, pressStyleRow, pressDepthRow, hapticRow, selectAnimRow,
                glassTypeRow, transStyleRow, animSpeedRow -> 2
                secShadowRow, glassShadowRow -> 3
                else -> 4
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                0 -> HeaderCell(context).apply { setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite)) }
                1 -> TextCheckCell(context).apply { setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite)) }
                2 -> TextSettingsCell(context).apply { setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite)) }
                3 -> ShadowSectionCell(context)
                else -> TextInfoPrivacyCell(context)
            }
            view.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (holder.itemViewType) {
                0 -> {
                    val cell = holder.itemView as HeaderCell
                    when (position) {
                        secHeaderRow -> cell.setText("Anti-Scam Qalqon 1.3")
                        glassHeaderRow -> cell.setText("Glass Touch 1.0 (Liquid Glass)")
                        extraHeaderRow -> cell.setText("Obsidian Qoʻshimcha")
                    }
                }
                1 -> {
                    val cell = holder.itemView as TextCheckCell
                    when (position) {
                        antiScamRow -> cell.setTextAndCheck("Anti-Scam Qalqon", ObsidianConfig.antiScamEnabled, true)
                        protectApkRow -> cell.setTextAndCheck("APK ruxsatlar skaneri", ObsidianConfig.protectApk, true)
                        protectLinksRow -> cell.setTextAndCheck("Fishing havolalarni bloklash", ObsidianConfig.protectLinks, true)
                        block777000Row -> cell.setTextAndCheck("777000 kodlarini himoyalash", ObsidianConfig.block777000, true)
                        protectContactRow -> cell.setTextAndCheck("Raqam ulashish qulfi", ObsidianConfig.protectContact, true)
                        socialWarningRow -> cell.setTextAndCheck("Tashqi tarmoq ogohlantirishi", ObsidianConfig.socialWarning, true)

                        pressEnabledRow -> cell.setTextAndCheck("Teginish fizikasi", ObsidianConfig.pressEnabled, true)
                        lensEnabledRow -> cell.setTextAndCheck("Barmoq linzasi (Android 13+)", ObsidianConfig.lensEnabled, true)
                        lensFollowRow -> cell.setTextAndCheck("Linza barmoqni kuzatsin", ObsidianConfig.lensFollow, true)
                        shineEnabledRow -> cell.setTextAndCheck("Shisha yaltirashi (Shine)", ObsidianConfig.shineEnabled, true)
                        selectEnabledRow -> cell.setTextAndCheck("Albom va xabar shisha ramkasi", ObsidianConfig.selectEnabled, true)
                        transEnabledRow -> cell.setTextAndCheck("Oyna oʻtish effektlari", ObsidianConfig.transEnabled, true)
                        backFollowRow -> cell.setTextAndCheck("Orqaga surish shishasi", ObsidianConfig.backFollow, true)

                        translitRow -> cell.setTextAndCheck("Lotin ↔ Kirill oʻgirgich", ObsidianConfig.uzbekTranslitEnabled, true)
                        ghostRow -> cell.setTextAndCheck("Ghost Mode (Oʻqilganini yashirish)", ObsidianConfig.ghostModeEnabled, true)
                        antiDeleteRow -> cell.setTextAndCheck("Anti-Delete (Oʻchirilgan xabarlar)", ObsidianConfig.antiDeleteEnabled, false)
                    }
                }
                2 -> {
                    val cell = holder.itemView as TextSettingsCell
                    when (position) {
                        whitelistRow -> {
                            val v = ObsidianConfig.customWhitelist.ifEmpty { "Boʻsh" }
                            cell.setTextAndValue("Ishonchli domenlar", if (v.length > 22) v.take(22) + "…" else v, false)
                        }
                        pressStyleRow -> cell.setTextAndValue("Bosish uslubi", pressStyles[ObsidianConfig.pressStyle.coerceIn(0, 4)], true)
                        pressDepthRow -> cell.setTextAndValue("Bosish chuqurligi", depthLevels[ObsidianConfig.pressDepth.coerceIn(0, 2)], true)
                        hapticRow -> cell.setTextAndValue("Vibratsiya", hapticLevels[ObsidianConfig.hapticLevel.coerceIn(0, 2)], true)
                        selectAnimRow -> cell.setTextAndValue("Tanlash animatsiyasi", selectAnims[ObsidianConfig.selectAnim.coerceIn(0, 3)], true)
                        glassTypeRow -> cell.setTextAndValue("Shisha turi (AGSL)", glassTypes[ObsidianConfig.glassType.coerceIn(0, 5)], true)
                        transStyleRow -> cell.setTextAndValue("Oʻtish uslubi", transStyles[ObsidianConfig.transStyle.coerceIn(0, 4)], true)
                        animSpeedRow -> cell.setTextAndValue("Animatsiya tezligi", speedNames[ObsidianConfig.animSpeed.coerceIn(0, 2)], false)
                    }
                }
                4 -> {
                    val cell = holder.itemView as TextInfoPrivacyCell
                    cell.setText("Obsidian • Shohruh tomonidan maxsus yigʻilgan kiberxavfsizlik va Liquid Glass mijozi.")
                }
            }
        }
    }
}