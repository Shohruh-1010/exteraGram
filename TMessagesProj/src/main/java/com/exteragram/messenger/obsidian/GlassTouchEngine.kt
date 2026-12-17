package com.exteragram.messenger.obsidian

import android.animation.Animator
import android.animation.ObjectAnimator
import android.app.Activity
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.os.Build
import android.os.SystemClock
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.annotation.RequiresApi
import androidx.recyclerview.widget.RecyclerView
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.SharedConfig
import org.telegram.ui.ActionBar.ActionBarLayout
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.ChatMessageCell
import org.telegram.ui.Cells.DialogCell
import java.lang.reflect.Field
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object GlassTouchEngine : Choreographer.FrameCallback {

    private val SDK = Build.VERSION.SDK_INT
    private val DEPTH_VALUES = floatArrayOf(0.05f, 0.09f, 0.14f)
    private val LENS_VALUES = floatArrayOf(0.65f, 1.0f, 1.45f)
    private val SHINE_VALUES = floatArrayOf(0.6f, 1.0f, 1.6f)
    private val TRANS_VALUES = floatArrayOf(0.6f, 1.0f, 1.7f)
    private val GLASS_BLUR_DP = floatArrayOf(10f, 20f, 34f)
    private val GLASS_POWER = floatArrayOf(0.6f, 1.0f, 1.5f)
    private val SPEED_VALUES = floatArrayOf(0.7f, 1.0f, 1.5f)
    private val HAPTIC_VALUES = intArrayOf(-1, 4, 3)

    private const val PRESS_DELAY_MS = 70L
    private const val TAP_PULSE_MS = 140L
    private const val SELECT_POP_MS = 420f
    private const val SELECT_RING_MS = 560f
    private const val SELECT_DIE_MS = 220f
    private const val FRAME_BUDGET_NS = 4_000_000L

    private const val LIQUID_SHADER = """
uniform shader img;
uniform float2 size;
uniform float p;
half4 main(float2 xy) {
    if (xy.x < 0.0 || xy.y < 0.0 || xy.x > size.x || xy.y > size.y) return img.eval(xy);
    float2 c = size * 0.5;
    float2 d = (xy - c) / c;
    float r2 = dot(d, d);
    float2 lo = float2(0.5, 0.5);
    float2 hi = max(lo, size - float2(0.5, 0.5));
    float2 uv = xy - d * c * r2 * 0.07 * p;
    float2 ca = d * (2.0 + 10.0 * r2) * p;
    half4 g = img.eval(clamp(uv, lo, hi));
    half4 r = img.eval(clamp(uv + ca, lo, hi));
    half4 b = img.eval(clamp(uv - ca, lo, hi));
    half4 col = half4(r.r, g.g, b.b, g.a);
    float t = (xy.x + xy.y) / (size.x + size.y);
    float s = (t - (1.15 - p * 1.3)) * 7.0;
    float h = exp(-s * s) * 0.10 * p;
    col.rgb += half3(h, h, h) * col.a;
    return col;
}"""

    private const val ZOOM_SHADER = """
uniform shader img;
uniform float2 size;
uniform float p;
half4 main(float2 xy) {
    if (xy.x < 0.0 || xy.y < 0.0 || xy.x > size.x || xy.y > size.y) return img.eval(xy);
    float2 c = size * 0.5;
    float2 d = xy - c;
    float2 lo = float2(0.5, 0.5);
    float2 hi = max(lo, size - float2(0.5, 0.5));
    half4 acc = half4(0.0, 0.0, 0.0, 0.0);
    for (int i = 0; i < 12; i++) {
        float s = 1.0 - p * 0.14 * float(i) / 11.0;
        acc += img.eval(clamp(c + d * s, lo, hi));
    }
    return acc / 12.0;
}"""

    private const val RIBBED_SHADER = """
uniform shader img;
uniform float2 size;
uniform float cell;
uniform float p;
half4 main(float2 xy) {
    if (xy.x < 0.0 || xy.y < 0.0 || xy.x > size.x || xy.y > size.y) return img.eval(xy);
    float2 lo = float2(0.5, 0.5);
    float2 hi = max(lo, size - float2(0.5, 0.5));
    float ph = fract(xy.x / cell);
    float w = sin(ph * 6.2831853);
    float2 uv = float2(xy.x + w * cell * 0.9 * p, xy.y);
    half4 col = img.eval(clamp(uv, lo, hi));
    float h = (0.5 + 0.5 * cos(ph * 6.2831853)) * 0.07 * p;
    col.rgb += half3(h, h, h) * col.a;
    return col;
}"""

    private const val LENS_SHADER = """
uniform shader img;
uniform float2 size;
uniform float2 center;
uniform float radius;
uniform float rim;
uniform float p;
half4 main(float2 xy) {
    if (xy.x < 0.0 || xy.y < 0.0 || xy.x > size.x || xy.y > size.y) return img.eval(xy);
    float2 lo = float2(0.5, 0.5);
    float2 hi = max(lo, size - float2(0.5, 0.5));
    float2 d = xy - center;
    float dist = length(d);
    float t = clamp(1.0 - dist / radius, 0.0, 1.0);
    float f = t * t * (3.0 - 2.0 * t);
    float2 n = d / (dist + 0.001);
    float m = clamp(0.38 * p, -0.25, 0.5);
    float2 uv = xy - d * f * m;
    float2 ca = n * f * 3.0 * p;
    half4 g = img.eval(clamp(uv, lo, hi));
    half4 r = img.eval(clamp(uv + ca, lo, hi));
    half4 b = img.eval(clamp(uv - ca, lo, hi));
    half4 col = half4(r.r, g.g, b.b, g.a);
    float ring = smoothstep(0.0, 0.3, t) * (1.0 - smoothstep(0.3, 0.75, t));
    float h = (ring * 0.10 * rim + f * 0.04) * min(abs(p), 1.2);
    col.rgb += half3(h, h, h) * col.a;
    return col;
}"""

    private val shaders = HashMap<String, Any?>()
    private var shadersInitialized = false

    private val fx = HashMap<String, FrameEffect>()
    private var ticking = false
    private var slowFrame = false

    private val tracked = WeakHashMap<View, Boolean>()
    private val shines = WeakHashMap<View, GradientDrawable>()
    private val shineAnims = WeakHashMap<View, ObjectAnimator>()
    private val settleMap = WeakHashMap<View, Int>()
    private val baseTransY = WeakHashMap<View, Float>()
    private val pressTokens = WeakHashMap<View, Int>()
    private var settleSeq = 0
    private var pressSeq = 0

    private var gDown = -1L
    private var gToken = 0
    private var gCandidate: View? = null
    private var gApplied: View? = null
    private var gDone = true
    private var gKind = 1
    private var gX = 0f
    private var gY = 0f

    private var lensOwner: View? = null
    private var lensHost: View? = null
    private var follow = false
    private var mvTime = -1L
    private var lensBaseW = 1f
    private var lensBaseH = 1f
    private var lensMargin = 0f
    private val locBuf = IntArray(2)

    private var lastHaptic = 0L
    private var lastTransition = 0L
    private var lastBackFinish = 0L
    private var lastPopup = 0L
    private var tabPos = -1
    @Volatile var backPred = 0f

    private val decel = DecelerateInterpolator(1.6f)
    private val trInterp = DecelerateInterpolator(1.0f)
    private val overshoots = HashMap<Float, OvershootInterpolator>()
    private val fieldsCache = HashMap<String, Field?>()

    private val checkedCells = WeakHashMap<ChatMessageCell, Boolean>()
    private val knownCells = WeakHashMap<ChatMessageCell, Boolean>()
    private val freshKeys = HashSet<String>()
    private var selectionLayer: SelectionLayer? = null

    private interface FrameEffect {
        fun step(now: Long, heavy: Boolean): Boolean
        fun stop()
    }

    private fun speed(): Float = SPEED_VALUES[ObsidianConfig.animSpeed.coerceIn(0, 2)]
    private fun level(idx: Int, arr: FloatArray): Float = arr[idx.coerceIn(0, arr.size - 1)]
    private fun density(v: View): Float = v.resources.displayMetrics.density

    private fun overshoot(tension: Float): OvershootInterpolator =
        overshoots.getOrPut(tension) { OvershootInterpolator(tension) }

    private fun ensureShaders() {
        if (shadersInitialized) return
        shadersInitialized = true
        if (SDK < 33) return
        initRuntimeShaders()
    }

    @RequiresApi(33)
    private fun initRuntimeShaders() {
        mapOf("liquid" to LIQUID_SHADER, "zoom" to ZOOM_SHADER, "ribbed" to RIBBED_SHADER, "lens" to LENS_SHADER)
            .forEach { (k, src) ->
                shaders[k] = try { RuntimeShader(src) } catch (_: Throwable) { null }
            }
    }

    private fun runEffect(slot: String, effect: FrameEffect) {
        fx.remove(slot)?.stop()
        fx[slot] = effect
        if (!ticking) {
            ticking = true
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun stopSlot(slot: String) {
        fx.remove(slot)?.stop()
    }

    override fun doFrame(frameTimeNanos: Long) {
        val startNs = System.nanoTime()
        val now = SystemClock.uptimeMillis()
        val heavy = !slowFrame
        slowFrame = false

        val it = fx.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            val alive = try {
                entry.value.step(now, heavy)
            } catch (_: Throwable) {
                try { entry.value.stop() } catch (_: Throwable) {}
                false
            }
            if (!alive) it.remove()
        }

        if (heavy && (System.nanoTime() - startNs) > FRAME_BUDGET_NS) {
            slowFrame = true
        }
        if (fx.isNotEmpty()) {
            Choreographer.getInstance().postFrameCallback(this)
        } else {
            ticking = false
        }
    }

    fun clearEffect(view: View?) {
        if (view != null && SDK >= 31) {
            clearRenderEffect31(view)
        }
    }

    @RequiresApi(31)
    private fun clearRenderEffect31(view: View) {
        try { view.setRenderEffect(null) } catch (_: Throwable) {}
    }

    fun applyGlass(view: View, k: Float) {
        val variant = ObsidianConfig.glassType
        if (SDK < 31 || variant == 0) return
        ensureShaders()
        applyGlass31(view, k, variant)
    }

    @RequiresApi(31)
    private fun applyGlass31(view: View, k: Float, variant: Int) {
        if (k < 0.015f) {
            clearRenderEffect31(view)
            return
        }
        val d = density(view)
        val radius = level(ObsidianConfig.glassLevel, GLASS_BLUR_DP) * d * k
        val power = level(ObsidianConfig.glassLevel, GLASS_POWER) * k
        val w = view.width.toFloat()
        val h = view.height.toFloat()
        val sized = w >= 1f && h >= 1f
        var effect: RenderEffect? = null

        if (SDK >= 33 && sized) {
            effect = buildShaderGlass33(variant, w, h, d, radius, power)
        }
        if (effect == null && variant == 3) {
            val cm = ColorMatrix().apply { setSaturation(1f + 0.5f * power) }
            val b = 1f - min(0.3f, 0.2f * power)
            cm.postConcat(ColorMatrix().apply { setScale(b, b, b, 1f) })
            val cf = ColorMatrixColorFilter(cm)
            val blur = if (radius >= 1f) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP) else null
            effect = if (blur != null) RenderEffect.createColorFilterEffect(cf, blur)
            else RenderEffect.createColorFilterEffect(cf)
        }
        if (effect == null && radius >= 1f) {
            effect = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
        }
        try { view.setRenderEffect(effect) } catch (_: Throwable) {}
    }

    @RequiresApi(33)
    private fun buildShaderGlass33(variant: Int, w: Float, h: Float, d: Float, radius: Float, power: Float): RenderEffect? {
        return try {
            when (variant) {
                2 -> {
                    val s = shaders["liquid"] as? RuntimeShader ?: return null
                    s.setFloatUniform("size", w, h)
                    s.setFloatUniform("p", power)
                    var e = RenderEffect.createRuntimeShaderEffect(s, "img")
                    if (radius * 0.45f >= 1f) {
                        val b = RenderEffect.createBlurEffect(radius * 0.45f, radius * 0.45f, Shader.TileMode.CLAMP)
                        e = RenderEffect.createChainEffect(e, b)
                    }
                    e
                }
                4 -> {
                    val s = shaders["zoom"] as? RuntimeShader ?: return null
                    s.setFloatUniform("size", w, h)
                    s.setFloatUniform("p", power)
                    RenderEffect.createRuntimeShaderEffect(s, "img")
                }
                5 -> {
                    val s = shaders["ribbed"] as? RuntimeShader ?: return null
                    s.setFloatUniform("size", w, h)
                    s.setFloatUniform("cell", max(1f, 14f * d))
                    s.setFloatUniform("p", power)
                    var e = RenderEffect.createRuntimeShaderEffect(s, "img")
                    if (radius * 0.3f >= 1f) {
                        val b = RenderEffect.createBlurEffect(radius * 0.3f, radius * 0.3f, Shader.TileMode.CLAMP)
                        e = RenderEffect.createChainEffect(e, b)
                    }
                    e
                }
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyLens(view: View, cx: Float, cy: Float, radius: Float, p: Float, rim: Float) {
        if (SDK < 33) return
        ensureShaders()
        applyLens33(view, cx, cy, radius, p, rim)
    }

    @RequiresApi(33)
    private fun applyLens33(view: View, cx: Float, cy: Float, radius: Float, p: Float, rim: Float) {
        val s = shaders["lens"] as? RuntimeShader ?: return
        if (radius <= 1f || view.width <= 0 || view.height <= 0 || abs(p) < 0.01f) {
            clearRenderEffect31(view)
            return
        }
        try {
            s.setFloatUniform("size", view.width.toFloat(), view.height.toFloat())
            s.setFloatUniform("center", cx, cy)
            s.setFloatUniform("radius", radius)
            s.setFloatUniform("rim", rim)
            s.setFloatUniform("p", p)
            view.setRenderEffect(RenderEffect.createRuntimeShaderEffect(s, "img"))
        } catch (_: Throwable) {}
    }

    // --- 1. TOUCH & LENS ---

    @JvmStatic
    fun onActivityTouch(activity: Activity, event: MotionEvent) {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            ObsidianSecurity.setCurrentActivity(activity)
        }
        if (!ObsidianConfig.pressEnabled) return
        if (action == MotionEvent.ACTION_MOVE) {
            if (follow) onMove(event)
            return
        }
        if (action == MotionEvent.ACTION_DOWN) {
            val down = event.downTime
            if (down != gDown) {
                gApplied?.let { releaseView(it) }
                gDown = down
                gToken++
                gCandidate = null
                gApplied = null
                gDone = false
                val token = gToken
                AndroidUtilities.runOnUIThread({ applyPress(token) }, PRESS_DELAY_MS)
            }
            val decor = activity.window?.decorView ?: return
            findTarget(decor, event.rawX, event.rawY)
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            endGesture(action)
        }
    }

    private fun findTarget(view: View, rawX: Float, rawY: Float): Boolean {
        if (view.visibility != View.VISIBLE || !view.isEnabled) return false
        view.getLocationOnScreen(locBuf)
        val l = locBuf[0].toFloat()
        val t = locBuf[1].toFloat()
        val r = l + view.width * view.scaleX
        val b = t + view.height * view.scaleY
        if (rawX < l || rawX > r || rawY < t || rawY > b) return false

        if (view is ViewGroup) {
            for (i in view.childCount - 1 downTo 0) {
                val child = view.getChildAt(i) ?: continue
                if (findTarget(child, rawX, rawY)) return true
            }
        }
        val kind = qualifies(view)
        if (kind < 0) {
            gCandidate = null
            return true
        }
        if (kind > 0) {
            gCandidate = view
            gKind = kind
            gX = (rawX - l) / (if (view.scaleX != 0f) view.scaleX else 1f)
            gY = (rawY - t) / (if (view.scaleY != 0f) view.scaleY else 1f)
            if (kind == 5) {
                val token = gToken
                AndroidUtilities.runOnUIThread { applyPress(token) }
            } else if (kind == 4) {
                watchTabs(view)
            }
            return true
        }
        return false
    }

    private fun qualifies(view: View): Int {
        val h = view.height
        val w = view.width
        if (w <= 0 || h <= 0) return 0
        val screenH = view.resources.displayMetrics.heightPixels
        if (h > screenH * 0.5f) return 0
        if (view.onCheckIsTextEditor()) return if (ObsidianConfig.pressInputs) 3 else -1

        val name = view.javaClass.name
        if ("ChatMessageCell" in name) return -1
        val parent = view.parent
        if (parent is RecyclerView) {
            val fullRow = w >= parent.width * 0.85f
            return if (fullRow) {
                if (ObsidianConfig.pressLists) 2 else -1
            } else {
                if (ObsidianConfig.pressTiles) 4 else -1
            }
        }
        if (name.endsWith("GlassTabView")) return if (ObsidianConfig.pressTabbar) 4 else -1
        if (name.endsWith("ActionBarMenuSubItem")) return if (ObsidianConfig.pressMenuItems) 5 else -1
        if (!view.isClickable) return 0
        return if (ObsidianConfig.pressButtons) 1 else -1
    }

    private fun applyPress(token: Int) {
        if (token != gToken || gDone || gApplied != null) return
        val cand = gCandidate ?: return
        if (pressView(cand)) gApplied = cand
    }

    private fun pressView(view: View): Boolean {
        val isTracked = tracked.containsKey(view)
        if (!isTracked && (abs(view.scaleX - 1f) > 0.01f || abs(view.scaleY - 1f) > 0.01f)) return false

        val w = view.width
        val h = view.height
        val d = density(view)
        tracked[view] = true
        pressTokens[view] = ++pressSeq
        haptic(view)

        val kind = gKind
        val editor = kind == 3
        val style = ObsidianConfig.pressStyle
        if (editor && style != 4) {
            val depth = level(ObsidianConfig.pressDepth, DEPTH_VALUES)
            val eff = min(depth * 0.4f, 5f * d / max(w, h).toFloat())
            view.animate().scaleX(1f - eff).scaleY(1f - eff)
                .setDuration((110 * speed()).toLong()).setInterpolator(decel).start()
        } else if (!editor && style != 4) {
            val depth = level(ObsidianConfig.pressDepth, DEPTH_VALUES)
            val maxPx = 16f * d * (depth / 0.09f)
            val eff = min(depth, maxPx / max(w, h).toFloat())
            val sx: Float
            val sy: Float
            when (style) {
                2 -> { sx = 1f + eff * 0.5f; sy = 1f - eff }
                3 -> { sx = 1f + eff * 0.6f; sy = sx }
                else -> { sx = 1f - eff; sy = sx }
            }
            view.animate().scaleX(sx).scaleY(sy)
                .setDuration((110 * speed()).toLong()).setInterpolator(decel).start()
        }

        ensureShaders()
        val hasLens = ObsidianConfig.lensEnabled && !editor && SDK >= 33 && shaders["lens"] != null
        val square = kind == 1 && abs(w - h) <= 6f * d
        val small = square && max(w, h) <= 64f * d
        var cx = gX
        var cy = gY
        if (cx !in 0f..w.toFloat() || cy !in 0f..h.toFloat()) {
            cx = w / 2f
            cy = h / 2f
        }

        if (hasLens) {
            var radius = min(max(max(w, h) * 0.5f, 48f * d), 96f * d)
            var lx = if (small) w / 2f else cx
            var ly = if (small) h / 2f else cy
            var margin = 0f
            if (kind == 1 || kind == 4) {
                radius = min(radius, min(w, h) * 0.5f)
                margin = radius
                lx = lx.coerceIn(margin, max(margin, w - margin))
                ly = ly.coerceIn(margin, max(margin, h - margin))
            }
            runEffect("lens", LensEffect(view, lx, ly, radius, level(ObsidianConfig.pressDepth, LENS_VALUES), style in 1..2, if (kind == 2) 1f else 0f))
            lensBaseW = w.toFloat()
            lensBaseH = h.toFloat()
            lensMargin = margin
            lensOwner = view
            lensHost = view
            follow = !small && ObsidianConfig.lensFollow
        }

        if (ObsidianConfig.shineEnabled && (kind in listOf(2, 4, 5) || small)) {
            shine(view, true, w, h, d, if (hasLens) 0.6f else 1f, cx, cy, kind)
        }
        return true
    }

    private fun onMove(event: MotionEvent) {
        val stamp = event.eventTime
        if (stamp == mvTime) return
        mvTime = stamp
        val lens = fx["lens"] as? LensEffect
        val host = lensHost
        if (lens == null || lens.target == 0f || host == null) {
            follow = false
            return
        }
        host.getLocationOnScreen(locBuf)
        val sx = if (host.scaleX != 0f) host.scaleX else 1f
        val sy = if (host.scaleY != 0f) host.scaleY else 1f
        val x = (event.rawX - locBuf[0]) / sx
        val y = (event.rawY - locBuf[1]) / sy
        lens.cx = x.coerceIn(lensMargin, max(lensMargin, lensBaseW - lensMargin))
        lens.cy = y.coerceIn(lensMargin, max(lensMargin, lensBaseH - lensMargin))
    }

    private fun endGesture(action: Int) {
        if (gDone || !ObsidianConfig.pressEnabled) return
        gDone = true
        gToken++
        val applied = gApplied
        val cand = gCandidate
        gApplied = null
        gCandidate = null
        if (applied != null) {
            releaseView(applied)
        } else if (action == MotionEvent.ACTION_UP && cand != null) {
            if (pressView(cand)) {
                val pToken = pressTokens[cand]
                val pulse = TAP_PULSE_MS + (if (gKind == 5) 60L else 0L)
                AndroidUtilities.runOnUIThread({
                    if (pressTokens[cand] == pToken) releaseView(cand)
                }, pulse)
            }
        }
    }

    private fun releaseView(view: View) {
        if (!tracked.containsKey(view)) return
        pressTokens[view] = ++pressSeq
        val style = ObsidianConfig.pressStyle
        val sp = speed()
        val (interp, dur) = when (style) {
            1 -> overshoot(3.0f) to 340
            2 -> overshoot(4.5f) to 420
            3 -> overshoot(2.0f) to 320
            else -> decel to 240
        }
        if (style != 4 || abs(view.scaleX - 1f) > 0.001f) {
            view.animate().scaleX(1f).scaleY(1f)
                .setDuration((dur * sp).toLong()).setInterpolator(interp).start()
        }
        val lens = fx["lens"] as? LensEffect
        if (lens != null && lensOwner === view) {
            lens.target = 0f
            follow = false
        }
        if (shines.containsKey(view)) {
            shine(view, false, view.width, view.height, density(view), 1f, null, null, 1)
        }
    }

    private fun haptic(view: View) {
        val code = HAPTIC_VALUES[ObsidianConfig.hapticLevel.coerceIn(0, 2)]
        if (code < 0) return
        val now = SystemClock.uptimeMillis()
        if (now - lastHaptic < 60L) return
        lastHaptic = now
        try { view.performHapticFeedback(code) } catch (_: Throwable) {}
    }

    private fun shineColors(gain: Float): IntArray {
        val k = level(ObsidianConfig.shineLevel, SHINE_VALUES) * gain
        fun a(v: Int) = min(255, (v * k).toInt())
        return if (Theme.isCurrentThemeDark()) {
            intArrayOf(Color.argb(a(70), 255, 255, 255), Color.argb(a(10), 255, 255, 255), Color.argb(a(100), 255, 255, 255))
        } else {
            intArrayOf(Color.argb(a(12), 0, 0, 0), Color.argb(a(34), 0, 0, 0), Color.argb(a(170), 255, 255, 255))
        }
    }

    private fun shine(view: View, show: Boolean, w: Int, h: Int, d: Float, gain: Float, cx: Float?, cy: Float?, kind: Int) {
        try {
            var drawable = shines[view]
            if (drawable == null) {
                if (!show) return
                drawable = GradientDrawable().apply {
                    orientation = GradientDrawable.Orientation.TL_BR
                    alpha = 0
                }
                view.overlay.add(drawable)
                shines[view] = drawable
            }
            if (show && w > 0 && h > 0) {
                val cols = shineColors(gain)
                drawable.colors = intArrayOf(cols[0], cols[1])
                drawable.setStroke(max(1, d.toInt()), cols[2])
                when (kind) {
                    5 -> {
                        val inset = (6f * d).toInt()
                        drawable.cornerRadius = 12f * d
                        drawable.setBounds(inset, (2f * d).toInt(), w - inset, h - (2f * d).toInt())
                    }
                    4 -> {
                        drawable.cornerRadius = if (h <= 48f * d) h / 2f else 14f * d
                        drawable.setBounds(0, 0, w, h)
                    }
                    2 -> {
                        val inset = if (w > 200f * d) (3f * d).toInt() else 0
                        drawable.cornerRadius = min((h - 2 * inset) / 2f, 16f * d)
                        drawable.setBounds(inset, inset, w - inset, h - inset)
                    }
                    else -> {
                        val r = min(min(w, h) / 2f, 44f * d)
                        val x = if (kind == 1 && abs(w - h) <= 6f * d) w / 2f else (cx ?: (w / 2f)).coerceIn(r, max(r, w - r))
                        val y = if (kind == 1 && abs(w - h) <= 6f * d) h / 2f else (cy ?: (h / 2f)).coerceIn(r, max(r, h - r))
                        drawable.cornerRadius = r
                        drawable.setBounds((x - r).toInt(), (y - r).toInt(), (x + r).toInt(), (y + r).toInt())
                    }
                }
            }
            shineAnims[view]?.cancel()
            val anim = ObjectAnimator.ofInt(drawable, "alpha", drawable.alpha, if (show) 255 else 0).apply {
                duration = ((if (show) 110 else 300) * speed()).toLong()
                interpolator = decel
            }
            shineAnims[view] = anim
            anim.start()
        } catch (_: Throwable) {}
    }

    private fun watchTabs(tab: View) {
        if (!tab.javaClass.name.endsWith("GlassTabView")) return
        val layout = tab.parent as? ViewGroup ?: return
        if (!layout.javaClass.name.endsWith("MainTabsLayout")) return
        runEffect("glide", TabGlideEffect(layout))
    }

    // --- 2. SCREEN TRANSITIONS & BACK GESTURE ---

    @JvmStatic
    fun onTransition(fragment: BaseFragment?, backward: Boolean) {
        if (fragment == null || !ObsidianConfig.transEnabled) return
        if (if (backward) !ObsidianConfig.transClose else !ObsidianConfig.transOpen) return
        val now = SystemClock.uptimeMillis()
        if (backward && (now - lastBackFinish < 250L || fx["screen"] is BackTrackEffect)) return
        if (now - lastTransition < 80L) return
        val view = fragment.fragmentView ?: return
        if (view.parent == null) return
        lastTransition = now

        val d = density(view)
        val k = level(ObsidianConfig.transLevel, TRANS_VALUES)
        val style = ObsidianConfig.transStyle
        val dur = (380 * speed()).toLong()
        var interp: android.animation.TimeInterpolator = trInterp
        var sx0 = 1f
        var sy0 = 1f
        var ty0 = 0f

        when (style) {
            0 -> { sx0 = if (backward) 1f + 0.06f * k else 1f - 0.07f * k; sy0 = sx0 }
            1 -> { sx0 = if (backward) 1f - 0.07f * k else 1f + 0.09f * k; sy0 = sx0 }
            2 -> { sx0 = 1f - 0.02f * k; sy0 = sx0; ty0 = (if (backward) -28f else 44f) * d * k }
            3 -> {
                if (backward) { sx0 = 1f + 0.05f * k; sy0 = 1f - 0.05f * k }
                else { sx0 = 1f - 0.06f * k; sy0 = 1f + 0.05f * k }
                interp = overshoot(1.8f)
            }
        }

        if (ObsidianConfig.glassType != 0 && SDK >= 31) {
            runEffect("screen", GlassFadeEffect(view, dur, 1f))
        } else {
            stopSlot("screen")
        }
        animateIn(view, sx0, sy0, ty0, dur, interp)
    }

    private fun animateIn(view: View, sx0: Float, sy0: Float, ty0: Float, duration: Long, interp: android.animation.TimeInterpolator) {
        if (sx0 == 1f && sy0 == 1f && ty0 == 0f) return
        val hadPending = baseTransY.containsKey(view)
        val baseTy = if (hadPending) baseTransY[view]!! else view.translationY
        if (ty0 != 0f && !hadPending) baseTransY[view] = baseTy
        view.animate().cancel()
        val token = ++settleSeq
        settleMap[view] = token
        view.scaleX = sx0
        view.scaleY = sy0
        val anim = view.animate().scaleX(1f).scaleY(1f)
        if (ty0 != 0f) {
            view.translationY = baseTy + ty0
            anim.translationY(baseTy)
        } else if (hadPending) {
            anim.translationY(baseTy)
        }
        anim.setStartDelay(0L).setDuration(duration).setInterpolator(interp).start()
        AndroidUtilities.runOnUIThread({
            if (settleMap[view] == token) {
                settleMap.remove(view)
                val savedTy = baseTransY.remove(view)
                try {
                    view.scaleX = 1f
                    view.scaleY = 1f
                    if (savedTy != null) view.translationY = savedTy
                } catch (_: Throwable) {}
            }
        }, duration + 80L)
    }

    @JvmStatic
    fun onBackStart(layout: ActionBarLayout) {
        if (!ObsidianConfig.transEnabled || !ObsidianConfig.backFollow) return
        val stack = layout.fragmentStack ?: return
        if (stack.size < 2) return
        val view = stack[stack.size - 2]?.fragmentView ?: return
        val container = readField(layout, "containerView") as? View ?: return
        val scaleDelta = if (ObsidianConfig.transStyle != 4 && ObsidianConfig.backScale) {
            0.06f * level(ObsidianConfig.transLevel, TRANS_VALUES)
        } else 0f
        if (scaleDelta == 0f && (ObsidianConfig.glassType == 0 || SDK < 31)) return
        backPred = 0f
        settleMap.remove(view)
        baseTransY.remove(view)?.let { try { view.translationY = it } catch (_: Throwable) {} }
        try { view.animate().cancel() } catch (_: Throwable) {}
        val predictive = (readField(layout, "predictiveInput") as? Boolean) ?: false
        runEffect("screen", BackTrackEffect(view, container, max(1, container.measuredWidth).toFloat(), scaleDelta, predictive))
    }

    @JvmStatic
    fun onBackProgress(progress: Float) {
        backPred = progress.coerceIn(0f, 1f)
    }

    @JvmStatic
    fun onBackEnd(layout: ActionBarLayout, cancelled: Boolean) {
        if (!cancelled && ObsidianConfig.fastBack && ObsidianConfig.transEnabled) {
            val animator = readField(layout, "backAnimator") as? Animator
            if (animator != null && animator.totalDuration >= 300L) {
                val delay = (animator.totalDuration * 0.6f).toLong()
                AndroidUtilities.runOnUIThread({
                    try {
                        val cur = readField(layout, "backAnimator") as? Animator
                        if (cur === animator && animator.isRunning) animator.end()
                    } catch (_: Throwable) {}
                }, delay)
            }
        }
        val track = fx["screen"] as? BackTrackEffect
        if (track != null) {
            if (cancelled) {
                backPred = 0f
                stopSlot("screen")
            } else {
                lastBackFinish = SystemClock.uptimeMillis()
                if (!track.fading) {
                    settleMap.remove(track.view)
                    track.startFade()
                }
            }
        }
    }

    @JvmStatic
    fun onSlideAnimationEnd(cancelled: Boolean) {
        val track = fx["screen"] as? BackTrackEffect ?: return
        backPred = 0f
        if (cancelled) {
            stopSlot("screen")
        } else {
            lastBackFinish = SystemClock.uptimeMillis()
            if (!track.fading) {
                settleMap.remove(track.view)
                track.startFade()
            }
        }
    }

    @JvmStatic
    fun onTabSelected(pager: View?, position: Int, currentPos: Int, isTouch: Boolean, animated: Boolean) {
        val prev = tabPos
        tabPos = position
        if (!animated || position == prev || !ObsidianConfig.tabSwitch || !ObsidianConfig.transEnabled || pager == null) return
        if (currentPos == position || isTouch) return
        runTabFx(pager)
    }

    @JvmStatic
    fun onTabsBack(pager: View?) {
        if (ObsidianConfig.tabSwitch && ObsidianConfig.transEnabled && pager != null) {
            runTabFx(pager)
        }
    }

    private fun runTabFx(pager: View) {
        val dur = (320 * speed()).toLong()
        if (ObsidianConfig.glassType != 0 && SDK >= 31) {
            runEffect("screen", GlassFadeEffect(pager, dur, 0.7f))
        }
        if (ObsidianConfig.transStyle != 4) {
            animateIn(pager, 0.975f, 0.975f, 0f, dur, trInterp)
        }
    }

    @JvmStatic
    fun onFolderSwitch(incomingPage: View?) {
        if (!ObsidianConfig.folderSwitch || !ObsidianConfig.transEnabled || incomingPage == null) return
        if (ObsidianConfig.glassType != 0 && SDK >= 31) {
            runEffect("screen", PageTrackEffect(incomingPage, 0.7f))
        }
    }

    @JvmStatic
    fun onPopupShow(contentView: View?, isDialog: Boolean, isFullscreen: Boolean) {
        if (contentView == null) return
        val now = SystemClock.uptimeMillis()
        if (now - lastPopup < 60L) return
        lastPopup = now
        val sp = speed()
        if (!isDialog) {
            if (!ObsidianConfig.menusEnabled && !ObsidianConfig.menuBlur) return
            val dur = (200 * sp).toLong()
            if (SDK >= 31 && ObsidianConfig.menuBlur) {
                runEffect("popup", MenuBlurEffect(contentView, 6f * density(contentView), dur))
            }
            if (ObsidianConfig.menusEnabled) {
                if (contentView.height > 0) contentView.pivotY = 0f
                animateIn(contentView, 0.95f, 0.95f, 0f, dur, decel)
            }
        } else {
            if (!ObsidianConfig.dialogsEnabled && !ObsidianConfig.dialogZoom) return
            val dur = (280 * sp).toLong()
            if (ObsidianConfig.dialogsEnabled && ObsidianConfig.glassType != 0 && SDK >= 31) {
                runEffect("popup", GlassFadeEffect(contentView, dur, 1f))
            }
            if (!isFullscreen && ObsidianConfig.dialogZoom) {
                animateIn(contentView, 0.9f, 0.9f, 0f, dur, overshoot(1.6f))
            }
        }
    }

    // --- 3. MESSAGE & ALBUM SELECTION GLASS FRAME ---

    @JvmStatic
    fun onDialogChecked(cell: DialogCell, checked: Boolean, animated: Boolean) {
        if (checked && animated) {
            if (ObsidianConfig.selectChats) {
                val d = density(cell)
                val w = cell.width
                val h = cell.height
                if (w > 0 && h > 0) {
                    val glass = buildFrameDrawable(d).apply { cornerRadius = min(18f * d, (h - 4 * d) / 2f) }
                    val frame = InsetDrawable(glass, (4 * d).toInt(), (2 * d).toInt(), (4 * d).toInt(), (2 * d).toInt())
                    cell.foreground = frame
                    val dur = (520 * speed()).toLong()
                    ObjectAnimator.ofInt(frame, "alpha", 0, 255, 0).apply {
                        duration = dur
                        interpolator = decel
                        start()
                    }
                    animateIn(cell, 0.975f, 0.975f, 0f, (320 * speed()).toLong(), overshoot(2.0f))
                    AndroidUtilities.runOnUIThread({ try { cell.foreground = null } catch (_: Throwable) {} }, dur + 40L)
                }
            }
            if (ObsidianConfig.selectHaptic) haptic(cell)
        }
    }

    @JvmStatic
    fun onMessageChecked(cell: ChatMessageCell, checked: Boolean, allChecked: Boolean, animated: Boolean) {
        knownCells[cell] = true
        val on = checked || allChecked
        val was = checkedCells.containsKey(cell)
        if (on) {
            if (!was) checkedCells[cell] = true
        } else if (was) {
            checkedCells.remove(cell)
        }
        val byFinger = on && animated && !was
        if (byFinger && ObsidianConfig.selectHaptic) haptic(cell)
        if (!ObsidianConfig.selectEnabled) return
        if (byFinger) {
            cellKey(cell)?.let { freshKeys.add(it) }
        }
        val list = cell.parent as? RecyclerView
        if (on && list != null) {
            val layer = selectionLayer
            if (layer == null || layer.list !== list || !layer.alive) {
                selectionLayer?.destroy()
                selectionLayer = SelectionLayer(list)
            }
            selectionLayer?.keepUntil = SystemClock.uptimeMillis() + 600L
            list.invalidate()
        } else {
            selectionLayer?.list?.invalidate()
        }
    }

    private fun cellKey(cell: ChatMessageCell): String? {
        return try {
            val group = cell.currentMessagesGroup
            if (group != null && group.messages.size > 1) "g${group.groupId}"
            else cell.messageObject?.let { "m${it.id}" }
        } catch (_: Throwable) {
            null
        }
    }

    private fun buildFrameDrawable(d: Float): GradientDrawable {
        val dark = Theme.isCurrentThemeDark()
        return GradientDrawable().apply {
            orientation = GradientDrawable.Orientation.TL_BR
            colors = if (dark) intArrayOf(Color.argb(44, 255, 255, 255), Color.argb(6, 255, 255, 255))
            else intArrayOf(Color.argb(8, 0, 0, 0), Color.argb(28, 0, 0, 0))
            setStroke(max(1, d.toInt()), if (dark) Color.argb(130, 255, 255, 255) else Color.argb(190, 255, 255, 255))
        }
    }

    private fun buildRingDrawable(d: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(max(2, (2 * d).toInt()), if (Theme.isCurrentThemeDark()) Color.WHITE else Color.argb(150, 0, 0, 0))
        }
    }

    private class SelectionLayer(val list: RecyclerView) : ViewTreeObserver.OnPreDrawListener {
        private data class Entry(
            val d: GradientDrawable,
            var t0: Long?,
            val style: Int,
            val density: Float,
            var rect: FloatArray = FloatArray(4),
            var radiiF: FloatArray = FloatArray(4),
            var ring: GradientDrawable? = null,
            var ringT0: Long = 0L
        )
        private data class Dying(
            val d: GradientDrawable,
            val rect: FloatArray,
            val radiiF: FloatArray,
            val t0: Long,
            val a0: Float,
            val shrink: Boolean,
            val density: Float
        )

        private val frames = HashMap<String, Entry>()
        private val dying = ArrayList<Dying>()
        var alive = true
        var keepUntil = 0L
        private val observer: ViewTreeObserver = list.viewTreeObserver

        init {
            observer.addOnPreDrawListener(this)
        }

        override fun onPreDraw(): Boolean {
            if (!alive) return true
            if (selectionLayer !== this || !ObsidianConfig.selectEnabled || !list.isAttachedToWindow) {
                destroy()
                return true
            }
            val now = SystemClock.uptimeMillis()
            val grace = now < keepUntil
            var mode = false
            val found = ArrayList<Pair<ChatMessageCell, String>>()
            val selected = HashSet<String>()

            for (i in 0 until list.childCount) {
                val cell = list.getChildAt(i) as? ChatMessageCell ?: continue
                if (!knownCells.containsKey(cell)) continue
                val cbVisible = (readField(cell, "checkBox") as? View)?.visibility == View.VISIBLE ||
                        (invokeZeroArg(cell, "isCheckBoxVisible") as? Boolean == true)
                if (cbVisible) mode = true else if (!grace) continue
                if (cell.visibility != View.VISIBLE || cell.alpha < 0.05f) continue
                val key = cellKey(cell) ?: continue
                found.add(cell to key)
                if (checkedCells.containsKey(cell)) selected.add(key)
            }

            if (!mode && !grace) {
                freshKeys.clear()
                frames.keys.toList().forEach { retire(it, now, true) }
                tickDying(now)
                if (dying.isNotEmpty()) list.postInvalidateOnAnimation() else destroy()
                return true
            }

            val d = density(list)
            val radCfg = try { SharedConfig.bubbleRadius.toFloat() } catch (_: Throwable) { 17f }
            val shapes = HashMap<String, ArrayList<Pair<FloatArray, FloatArray>>>()
            for ((cell, key) in found) {
                if (key !in selected) continue
                bubbleGeometry(cell, d, radCfg)?.let { shapes.getOrPut(key) { ArrayList() }.add(it) }
            }

            val visibleKeys = found.map { it.second }.toSet()
            frames.keys.toList().forEach { key ->
                if (key !in shapes) retire(key, now, key in visibleKeys)
            }
            for ((key, parts) in shapes) place(key, parts, d, now)
            tickDying(now)
            if (dying.isNotEmpty() || frames.values.any { it.t0 != null || it.ring != null }) {
                list.postInvalidateOnAnimation()
            }
            return true
        }

        private fun place(key: String, parts: List<Pair<FloatArray, FloatArray>>, d: Float, now: Long) {
            val l = parts.minOf { it.first[0] }
            val t = parts.minOf { it.first[1] }
            val r = parts.maxOf { it.first[2] }
            val b = parts.maxOf { it.first[3] }
            val radii = if (parts.size == 1) parts[0].second else {
                val out = FloatArray(4)
                val corners = arrayOf(l to t, r to t, r to b, l to b)
                for (idx in 0..3) {
                    val (cx, cy) = corners[idx]
                    var best = 0f
                    var bestDist = Float.MAX_VALUE
                    for ((rect, rad) in parts) {
                        val px = if (idx == 0 || idx == 3) rect[0] else rect[2]
                        val py = if (idx == 0 || idx == 1) rect[1] else rect[3]
                        val dist = abs(px - cx) + abs(py - cy)
                        if (dist < bestDist) { bestDist = dist; best = rad[idx] }
                    }
                    out[idx] = best
                }
                out
            }
            val rect = floatArrayOf(l, t, r, b)
            val sp = speed()
            var entry = frames[key]
            if (entry == null) {
                val style = ObsidianConfig.selectAnim
                val fresh = freshKeys.remove(key) && style > 0
                val dr = buildFrameDrawable(d).apply { alpha = if (fresh) 0 else 255 }
                list.overlay.add(dr)
                entry = Entry(dr, if (fresh) now else null, style, d)
                if (fresh && style == 3) {
                    val ring = buildRingDrawable(d).apply { alpha = 0 }
                    list.overlay.add(ring)
                    entry.ring = ring
                    entry.ringT0 = now
                }
                frames[key] = entry
            }
            entry.rect = rect
            entry.radiiF = radii

            var scale = 1f
            var alpha = 255f
            val t0 = entry.t0
            if (t0 != null) {
                val progress = (now - t0) / (SELECT_POP_MS * sp)
                if (progress >= 1f) entry.t0 = null
                else {
                    val p = max(0f, progress)
                    alpha = 255f * min(1f, p / 0.4f)
                    if (entry.style >= 2) scale = 0.9f + 0.1f * overshoot(2.4f).getInterpolation(p)
                }
            }
            applyDrawable(entry.d, rect, radii, scale, alpha, d, 0f)

            val ring = entry.ring
            if (ring != null) {
                val p = (now - entry.ringT0) / (SELECT_RING_MS * sp)
                if (p >= 1f) {
                    try { list.overlay.remove(ring) } catch (_: Throwable) {}
                    entry.ring = null
                } else {
                    val tClamped = max(0f, p)
                    val e = 1f - (1f - tClamped) * (1f - tClamped)
                    applyDrawable(ring, rect, radii, 1f, 190f * (1f - tClamped) * (1f - tClamped), d, e * 14f * d)
                }
            }
        }

        private fun applyDrawable(dr: GradientDrawable, rect: FloatArray, radii: FloatArray, scale: Float, alpha: Float, d: Float, grow: Float) {
            var l = rect[0]; var t = rect[1]; var r = rect[2]; var b = rect[3]
            val rad = radii.copyOf()
            if (scale != 1f) {
                val cx = (l + r) * 0.5f; val cy = (t + b) * 0.5f
                l = cx + (l - cx) * scale; r = cx + (r - cx) * scale
                t = cy + (t - cy) * scale; b = cy + (b - cy) * scale
                for (i in 0..3) rad[i] *= scale
            }
            if (grow != 0f) for (i in 0..3) rad[i] += grow
            val half = max(1f, d) * 0.5f + grow
            dr.cornerRadii = floatArrayOf(rad[0], rad[0], rad[1], rad[1], rad[2], rad[2], rad[3], rad[3])
            dr.setBounds((l - half).toInt(), (t - half).toInt(), (r + half).toInt(), (b + half).toInt())
            dr.alpha = alpha.toInt().coerceIn(0, 255)
            dr.invalidateSelf()
        }

        private fun retire(key: String, now: Long, animate: Boolean) {
            val entry = frames.remove(key) ?: return
            entry.ring?.let { try { list.overlay.remove(it) } catch (_: Throwable) {} }
            val style = ObsidianConfig.selectAnim
            if (!animate || style == 0) {
                try { list.overlay.remove(entry.d) } catch (_: Throwable) {}
                return
            }
            dying.add(Dying(entry.d, entry.rect, entry.radiiF, now, entry.d.alpha.toFloat(), style >= 2, entry.density))
        }

        private fun tickDying(now: Long) {
            if (dying.isEmpty()) return
            val dur = SELECT_DIE_MS * speed()
            val it = dying.iterator()
            while (it.hasNext()) {
                val fx = it.next()
                val t = (now - fx.t0) / dur
                if (t >= 1f) {
                    try { list.overlay.remove(fx.d) } catch (_: Throwable) {}
                    it.remove()
                } else {
                    val e = 1f - (1f - t) * (1f - t)
                    applyDrawable(fx.d, fx.rect, fx.radiiF, if (fx.shrink) 1f - 0.06f * e else 1f, fx.a0 * (1f - e), fx.density, 0f)
                }
            }
        }

        private fun bubbleGeometry(cell: ChatMessageCell, d: Float, radCfg: Float): Pair<FloatArray, FloatArray>? {
            val msg = cell.messageObject ?: return null
            var rect: FloatArray? = null
            var radii: FloatArray? = null
            if (msg.shouldDrawWithoutBackground()) {
                val img = cell.photoImage
                if (img != null && img.imageWidth > 0f && img.imageHeight > 0f) {
                    val l = img.imageX; val t = img.imageY
                    rect = floatArrayOf(l, t, l + img.imageWidth, t + img.imageHeight)
                    val rr = if (msg.isRoundVideo) min(img.imageWidth, img.imageHeight) / 2f else 12f * d
                    radii = floatArrayOf(rr, rr, rr, rr)
                }
            }
            if (rect == null) {
                val out = msg.isOutOwner
                val bgL = cell.backgroundDrawableLeft.toFloat()
                val bgR = cell.backgroundDrawableRight.toFloat()
                val bgT = cell.backgroundDrawableTop.toFloat()
                val bgB = cell.backgroundDrawableBottom.toFloat()
                val pinTop = (readField(cell, "drawPinnedTop") as? Boolean) ?: false
                val pinBot = (readField(cell, "drawPinnedBottom") as? Boolean) ?: false
                val mediaBg = (readField(cell, "mediaBackground") as? Boolean) ?: false
                val tail = !mediaBg && !pinBot
                val pad = 2f * d
                val l = bgL + (if (tail && !out) 8f * d else pad)
                val r = bgR - (if (tail && out) 8f * d else pad)
                val t = bgT + pad
                val b = bgB - pad
                if (r - l < 8f * d || b - t < 8f * d) return null
                val rad = min(radCfg * d, (b - t) / 2f)
                val near = min(min(6f, radCfg) * d, rad)
                val topSide = if (pinTop) near else rad
                val botSide = if (pinBot || tail) near else rad
                rect = floatArrayOf(l, t, r, b)
                radii = if (out) floatArrayOf(rad, topSide, botSide, rad) else floatArrayOf(topSide, rad, rad, botSide)
            }
            val safeRadii = radii ?: return null
            val sx = cell.scaleX; val sy = cell.scaleY
            val px = cell.pivotX; val py = cell.pivotY
            val x0 = cell.left + cell.translationX
            val y0 = cell.top + cell.translationY
            val k = min(sx, sy)
            return Pair(
                floatArrayOf(x0 + px + (rect[0] - px) * sx, y0 + py + (rect[1] - py) * sy, x0 + px + (rect[2] - px) * sx, y0 + py + (rect[3] - py) * sy),
                floatArrayOf(safeRadii[0] * k, safeRadii[1] * k, safeRadii[2] * k, safeRadii[3] * k)
            )
        }

        fun destroy() {
            if (!alive) return
            alive = false
            if (selectionLayer === this) selectionLayer = null
            try { if (observer.isAlive) observer.removeOnPreDrawListener(this) } catch (_: Throwable) {}
            frames.values.forEach { e ->
                try { list.overlay.remove(e.d) } catch (_: Throwable) {}
                e.ring?.let { try { list.overlay.remove(it) } catch (_: Throwable) {} }
            }
            frames.clear()
            dying.forEach { try { list.overlay.remove(it.d) } catch (_: Throwable) {} }
            dying.clear()
            list.invalidate()
        }
    }

    // --- FRAME EFFECTS ---

    private class GlassFadeEffect(val view: View, duration: Long, val start: Float) : FrameEffect {
        val dur = max(1L, duration).toFloat()
        val t0 = SystemClock.uptimeMillis()
        override fun step(now: Long, heavy: Boolean): Boolean {
            val t = (now - t0) / dur
            if (t >= 1f) { stop(); return false }
            if (heavy) applyGlass(view, start * (1f - t) * (1f - t))
            return true
        }
        override fun stop() = clearEffect(view)
    }

    private class MenuBlurEffect(val view: View, val radius: Float, duration: Long) : FrameEffect {
        val dur = max(1L, duration).toFloat()
        val t0 = SystemClock.uptimeMillis()
        override fun step(now: Long, heavy: Boolean): Boolean {
            val t = (now - t0) / dur
            if (t >= 1f) { stop(); return false }
            if (heavy && SDK >= 31) applyBlur31(view, radius * (1f - t) * (1f - t))
            return true
        }
        @RequiresApi(31)
        private fun applyBlur31(v: View, r: Float) {
            try {
                v.setRenderEffect(if (r >= 1f) RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP) else null)
            } catch (_: Throwable) {}
        }
        override fun stop() = clearEffect(view)
    }

    private class BackTrackEffect(
        val view: View, val container: View, val width: Float, val scaleDelta: Float, val predictive: Boolean
    ) : FrameEffect {
        var fading = false
        var fadeT0 = 0L
        var fadeK0 = 1f
        var fadeMs = 380f
        var q = 0f
        var k = 1f
        var lastK = -1f
        var lastS = -1f
        var t0 = SystemClock.uptimeMillis()

        fun startFade() {
            if (fading) return
            fading = true
            fadeT0 = SystemClock.uptimeMillis()
            fadeK0 = k
            fadeMs = 380f * speed()
            t0 = fadeT0
        }

        override fun step(now: Long, heavy: Boolean): Boolean {
            if (now - t0 > 8000L) { stop(); return false }
            if (!fading) {
                val target = if (predictive) backPred else (container.translationX / width).coerceIn(0f, 1f)
                q += (target - q) * 0.5f
                k = (1f - 0.85f * q).coerceIn(0f, 1f)
            }
            if (fading) {
                val t = (now - fadeT0) / fadeMs
                if (t >= 1f) { stop(); return false }
                val rest = 1f - t
                k = fadeK0 * rest * rest
            }
            if (scaleDelta != 0f) {
                val s = 1f - scaleDelta * k
                if (abs(s - lastS) > 0.0003f) { lastS = s; view.scaleX = s; view.scaleY = s }
            }
            if (heavy && abs(k - lastK) > 0.012f) { lastK = k; applyGlass(view, k) }
            return true
        }

        override fun stop() {
            clearEffect(view)
            try { view.scaleX = 1f; view.scaleY = 1f } catch (_: Throwable) {}
        }
    }

    private class LensEffect(
        val view: View, var cx: Float, var cy: Float, val radius: Float,
        val power: Float, val bouncy: Boolean, val rim: Float
    ) : FrameEffect {
        var target = 1f
        var p = 0f
        var v = 0f
        var lastP = -99f; var lastX = -99f; var lastY = -99f
        val t0 = SystemClock.uptimeMillis()
        var last = t0

        override fun step(now: Long, heavy: Boolean): Boolean {
            val dt = min((now - last) / 1000f, 0.032f)
            last = now
            if (target > 0f && now - t0 > 10000L) target = 0f
            val stiffness = if (target > 0f) 520f else 260f
            val damping = 2f * sqrt(stiffness) * (if (bouncy) 0.5f else 1f)
            val sp = 1f / speed()
            v += ((target - p) * stiffness - v * damping) * dt * sp
            p += v * dt * sp
            if (target == 0f && abs(p) < 0.012f && abs(v) < 0.12f) { stop(); return false }
            if (heavy) {
                val curP = p * power
                if (abs(curP - lastP) > 0.004f || abs(cx - lastX) > 0.5f || abs(cy - lastY) > 0.5f) {
                    lastP = curP; lastX = cx; lastY = cy
                    applyLens(view, cx, cy, radius, curP, rim)
                }
            }
            return true
        }
        override fun stop() = clearEffect(view)
    }

    private class PageTrackEffect(val page: View, val start: Float) : FrameEffect {
        var lastK = -1f
        var moved = false
        val t0 = SystemClock.uptimeMillis()
        override fun step(now: Long, heavy: Boolean): Boolean {
            if (now - t0 > 15000L || page.visibility != View.VISIBLE) { stop(); return false }
            val w = page.width.toFloat()
            if (w <= 0f) return true
            val shift = abs(page.translationX)
            if (shift >= 1f) {
                moved = true
            } else if (moved || now - t0 > 250L) {
                stop()
                return false
            } else {
                return true
            }
            val k = start * min(shift / w, 1f)
            if (heavy && abs(k - lastK) > 0.03f) { lastK = k; applyGlass(page, k) }
            return true
        }
        override fun stop() = clearEffect(page)
    }

    private class TabGlideEffect(val layout: ViewGroup) : FrameEffect {
        var started = false
        var drawable: GradientDrawable? = null
        var alpha = 0f
        var fadeT0 = 0L
        var fadeA0 = 0f
        val t0 = SystemClock.uptimeMillis()
        var last = t0

        override fun step(now: Long, heavy: Boolean): Boolean {
            val dt = now - last
            last = now
            if (now - t0 > 15000L) { stop(); return false }
            val dragging = (readField(layout, "isInLongPress") as? Boolean) ?: false
            if (!started) {
                if (!dragging) return !gDone
                started = true
                gToken++; gCandidate = null
                gApplied?.let { releaseView(it) }; gApplied = null
                if (ObsidianConfig.shineEnabled) {
                    val d = density(layout)
                    val cols = shineColors(1f)
                    drawable = GradientDrawable().apply {
                        orientation = GradientDrawable.Orientation.TL_BR
                        colors = intArrayOf(cols[0], cols[1])
                        setStroke(max(1, d.toInt()), cols[2])
                        alpha = 0
                    }
                    layout.overlay.add(drawable!!)
                }
            }
            val sp = speed()
            if (dragging) {
                fadeT0 = 0L
                alpha = min(1f, alpha + dt / (120f * sp))
            } else {
                if (fadeT0 == 0L) { fadeT0 = now; fadeA0 = alpha }
                val t = (now - fadeT0) / (280f * sp)
                if (t >= 1f) { stop(); return false }
                alpha = fadeA0 * (1f - t) * (1f - t)
            }
            drawable?.let { dr ->
                val cx = (readField(layout, "animatedLongSelectedViewCenterX") as? Float) ?: return@let
                val ox = (readField(layout, "animatedLongSelectedViewOffsetX") as? Float) ?: return@let
                val x = cx + ox
                val h = layout.height - layout.paddingTop - layout.paddingBottom
                val w = max(h.toFloat(), layout.width / 4f)
                val top = (layout.height - h) / 2f
                dr.cornerRadius = h / 2f
                dr.setBounds((x - w / 2f).toInt(), top.toInt(), (x + w / 2f).toInt(), (top + h).toInt())
                dr.alpha = (255 * alpha).toInt().coerceIn(0, 255)
                dr.invalidateSelf()
            }
            return true
        }
        override fun stop() {
            drawable?.let { try { layout.overlay.remove(it) } catch (_: Throwable) {} }
            drawable = null
        }
    }

    private fun readField(obj: Any, name: String): Any? {
        val key = "${obj.javaClass.name}.$name"
        val field = fieldsCache.getOrPut(key) {
            var cls: Class<*>? = obj.javaClass
            var found: Field? = null
            while (cls != null) {
                try {
                    found = cls.getDeclaredField(name).apply { isAccessible = true }
                    break
                } catch (_: Throwable) {
                    cls = cls.superclass
                }
            }
            found
        } ?: return null
        return try { field.get(obj) } catch (_: Throwable) { null }
    }

    private fun invokeZeroArg(obj: Any, name: String): Any? {
        return try {
            val m = obj.javaClass.getMethod(name)
            m.invoke(obj)
        } catch (_: Throwable) {
            null
        }
    }
}
