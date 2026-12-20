package com.bossguard.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class GuardService : AccessibilityService() {

    private var overlay: View? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lastScan = 0L
    private var lastBlock = 0L
    private var dialogues: List<String> = listOf("Boss, main aapki taakat waste nahi hone dunga.")
    private val handler = Handler(Looper.getMainLooper())

    // Lambe/unique shabd: text me kahin bhi mile to block
    private val containsTerms = listOf(
        "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn", "brazzers",
        "onlyfans", "hentai", "porn", "sex video", "sexvideo", "sex movie", "blue film",
        "bf video", "chudai", "nangi", "xxx video", "desi sex", "hot sex",
        "सेक्स वीडियो", "पोर्न", "नंगी", "चुदाई", "ब्लू फिल्म"
    )
    // Chhote shabd: poora shabd hona chahiye
    private val wordRegex = Regex("(?<![a-z])(xxx|nude|nudes|sexy video|nsfw)(?![a-z])")

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            dialogues = resources.openRawResource(R.raw.dialogues).bufferedReader().readLines()
                .map { it.trim() }.filter { it.isNotEmpty() }
        } catch (e: Exception) { /* default message use hoga */ }
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(Locale("hi", "IN"))
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
                ttsReady = true
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        val now = SystemClock.elapsedRealtime()
        if (now - lastScan < 600) return
        lastScan = now

        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collect(root, sb, intArrayOf(0))
        val text = sb.toString().lowercase()
        if (text.isEmpty()) return

        val prefs = getSharedPreferences("guard", MODE_PRIVATE)
        val strict = prefs.getBoolean("strict", false)
        val isSettingsLike = pkg.contains("settings") || pkg.contains("packageinstaller") ||
                pkg.contains("permissioncontroller")
        if (strict && isSettingsLike && text.contains("boss guard")) {
            block(prefs)
            return
        }
        if (isAdult(text) || isExtra(text, prefs)) block(prefs)
    }

    // Strict words: halke/romantic shabd. Settings me ON/OFF kar sakte ho.
    private val strictRegex = Regex("(?<![a-z])(kiss|kissing|kisses|sexy|bikini|lingerie|hot girl|hot girls|seductive|seduce)(?![a-z])")

    private fun isExtra(text: String, prefs: android.content.SharedPreferences): Boolean {
        if (prefs.getBoolean("strictwords", true) && strictRegex.containsMatchIn(text)) return true
        val extra = prefs.getString("extra", "") ?: ""
        for (w in extra.split(",", "\n")) {
            val t = w.trim().lowercase()
            if (t.length >= 2 && text.contains(t)) return true
        }
        return false
    }

    private fun isAdult(text: String): Boolean {
        for (t in containsTerms) if (text.contains(t)) return true
        return wordRegex.containsMatchIn(text)
    }

    private fun collect(node: AccessibilityNodeInfo?, sb: StringBuilder, count: IntArray) {
        if (node == null || count[0] > 400) return
        count[0]++
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until node.childCount) collect(node.getChild(i), sb, count)
    }

    private fun block(prefs: android.content.SharedPreferences) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBlock < 2500) return
        lastBlock = now
        prefs.edit().putInt("attempts", prefs.getInt("attempts", 0) + 1).apply()
        performGlobalAction(GLOBAL_ACTION_HOME)
        val line = dialogues.random()
        showOverlay(line)
        if (ttsReady) tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "guard")
    }

    private fun showOverlay(line: String) {
        removeOverlay()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(60, 60, 60, 60)
        }
        val msg = TextView(this).apply {
            text = line
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val btn = Button(this).apply {
            text = "ठीक है बॉस, वापस जाता हूँ"
            setOnClickListener { removeOverlay() }
        }
        box.addView(msg)
        box.addView(btn)

        val frame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#F2101018"))
            addView(box, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT))
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(frame, lp)
            overlay = frame
            handler.postDelayed({ removeOverlay() }, 7000)
        } catch (e: Exception) { overlay = null }
    }

    private fun removeOverlay() {
        val v = overlay ?: return
        try {
            (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(v)
        } catch (e: Exception) { }
        overlay = null
    }

    override fun onInterrupt() { removeOverlay() }

    override fun onDestroy() {
        removeOverlay()
        tts?.shutdown()
        super.onDestroy()
    }
}
