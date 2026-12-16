package com.example.wahideai

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class HideService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val overlays = mutableListOf<View>()
    private var last: List<Rect> = emptyList()
    private var lastDump: String = ""
    private val waPackages = setOf("com.whatsapp", "com.whatsapp.w4b")
    private val noiseIds = listOf("conversations_row", "contact_selector", "contact_photo",
        "single_msg_tv", "msg_from_tv", "archive")

    private val scanRunnable = Runnable { scan() }
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        last = emptyList()
        scheduleScan()
    }

    private lateinit var wm: WindowManager

    override fun onServiceConnected() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        Prefs.sp(this).registerOnSharedPreferenceChangeListener(prefListener)
        scheduleScan()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.packageName?.toString() == packageName) return
        scheduleScan()
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        handler.removeCallbacks(scanRunnable)
        Prefs.sp(this).unregisterOnSharedPreferenceChangeListener(prefListener)
        clearOverlays()
        return super.onUnbind(intent)
    }

    private fun scheduleScan() {
        handler.removeCallbacks(scanRunnable)
        handler.postDelayed(scanRunnable, 80)
    }

    private fun scan() {
        val root = rootInActiveWindow ?: return
        try {
            val pkg = root.packageName?.toString() ?: ""
            if (pkg !in waPackages) {
                if (last.isNotEmpty()) {
                    clearOverlays()
                    last = emptyList()
                }
                return
            }
            val screenW = resources.displayMetrics.widthPixels

            if (Prefs.sp(this).getBoolean(Prefs.DEBUG, false)) {
                val sb = StringBuilder()
                dump(root, screenW, sb, 0)
                val s = sb.toString()
                if (s != lastDump) {
                    lastDump = s
                    Prefs.dumpSp(this).edit().putString("dump", s).apply()
                }
            }

            val found = ArrayList<Rect>()
            collect(root, keywords(), screenW, found, 0)
            if (found == last) return
            last = found
            render(found)
        } finally {
            if (Build.VERSION.SDK_INT < 33) root.recycle()
        }
    }

    private fun keywords(): List<String> {
        val extra = Prefs.sp(this).getString(Prefs.KEYWORDS, "").orEmpty()
            .split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        return listOf("meta ai", "meta_ai", "metaai") + extra
    }

    private fun small(r: Rect, screenW: Int): Boolean {
        val limit = (screenW * 0.4).toInt()
        return !r.isEmpty && r.width() <= limit && r.height() <= limit
    }

    private fun collect(
        n: AccessibilityNodeInfo, keys: List<String>, screenW: Int,
        out: MutableList<Rect>, depth: Int
    ) {
        if (depth > 40) return
        if (n.isVisibleToUser && !n.isEditable) {
            val desc = n.contentDescription?.toString()?.lowercase()
            val txt = n.text?.toString()?.lowercase()
            val id = n.viewIdResourceName?.lowercase()
            val descHit = desc != null && keys.any { desc.contains(it) }
            val otherHit = n.isClickable &&
                ((txt != null && keys.any { txt.contains(it) }) ||
                    (id != null && keys.any { id.contains(it) }))
            if (descHit || otherHit) {
                val r = Rect()
                n.getBoundsInScreen(r)
                if (small(r, screenW)) {
                    out.add(r)
                    return
                }
            }
        }
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            collect(c, keys, screenW, out, depth + 1)
            if (Build.VERSION.SDK_INT < 33) c.recycle()
        }
    }

    private fun dump(n: AccessibilityNodeInfo, screenW: Int, sb: StringBuilder, depth: Int) {
        if (depth > 40 || sb.length > 20000) return
        if (n.isVisibleToUser) {
            val r = Rect()
            n.getBoundsInScreen(r)
            val id = n.viewIdResourceName
            val desc = n.contentDescription
            val noise = id != null && noiseIds.any { id.contains(it) }
            val interesting = !noise && (n.isClickable || desc != null || id != null)
            if (interesting && small(r, screenW)) {
                sb.append(n.className).append(" | id=").append(id)
                    .append(" | desc=").append(desc)
                    .append(" | text=").append(n.text)
                    .append(" | click=").append(n.isClickable)
                    .append(" | ").append(r.flattenToString()).append("\n")
            }
        }
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            dump(c, screenW, sb, depth + 1)
            if (Build.VERSION.SDK_INT < 33) c.recycle()
        }
    }

    private fun coverColor(): Int {
        val sp = Prefs.sp(this)
        val custom = sp.getString(Prefs.COLOR, "").orEmpty().trim()
        if (custom.isNotEmpty()) {
            try {
                return Color.parseColor(if (custom.startsWith("#")) custom else "#$custom")
            } catch (e: IllegalArgumentException) { }
        }
        val dark = when (sp.getInt(Prefs.MODE, 0)) {
            1 -> false
            2 -> true
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
        return if (dark) Color.parseColor("#0B141A") else Color.WHITE
    }

    private fun render(rects: List<Rect>) {
        clearOverlays()
        val pad = (6 * resources.displayMetrics.density).toInt()
        val color = coverColor()
        for (r in rects) {
            val v = View(this)
            v.setBackgroundColor(color)
            val lp = WindowManager.LayoutParams(
                r.width() + pad * 2,
                r.height() + pad * 2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.OPAQUE
            )
            lp.gravity = Gravity.TOP or Gravity.START
            lp.x = r.left - pad
            lp.y = r.top - pad
            try {
                wm.addView(v, lp)
                overlays.add(v)
            } catch (e: Exception) { }
        }
    }

    private fun clearOverlays() {
        for (v in overlays) {
            try { wm.removeView(v) } catch (e: Exception) { }
        }
        overlays.clear()
    }
}
