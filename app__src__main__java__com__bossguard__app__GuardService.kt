package com.bossguard.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.graphics.Typeface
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
        License.startTrialIfNeeded(this)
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

    private var lastPkg: String? = null
    private var pending = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        if (!License.active(this)) { showExpiredOnce(); return }
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg.contains("launcher") ||
            pkg.contains("inputmethod") || pkg.contains("honeyboard")) return
        lastPkg = pkg

        val now = SystemClock.elapsedRealtime()
        if (now - lastScan < 250) {
            // Event chhoot na jaye: thodi der baad ek baar aur scan karo
            if (!pending) {
                pending = true
                handler.postDelayed({ pending = false; scan() }, 300)
            }
            return
        }
        scan()
    }

    private fun showExpiredOnce() {
        val pr = getSharedPreferences("guard", MODE_PRIVATE)
        if (pr.getBoolean("expired_shown", false)) return
        pr.edit().putBoolean("expired_shown", true).apply()
        showOverlay("Trial khatam ho gaya. Blocker chalu rakhne ke liye Aura Fang app kholo aur license key daalo.", -1)
    }

    private fun scan() {
        lastScan = SystemClock.elapsedRealtime()
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: lastPkg ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        val sb = StringBuilder()
        collect(root, sb, intArrayOf(0))
        val text = sb.toString().lowercase()
        if (text.isEmpty()) return

        val prefs = getSharedPreferences("guard", MODE_PRIVATE)
        val strict = prefs.getBoolean("strict", false)
        val isSettingsLike = pkg.contains("settings") || pkg.contains("packageinstaller") ||
                pkg.contains("permissioncontroller")
        if (strict && isSettingsLike && text.contains(getString(R.string.app_name).lowercase())) {
            block(prefs)
            return
        }
        if (isAdult(text) || isExtra(text, prefs)) block(prefs)
    }

    // Strict words: halke/romantic shabd. Settings me ON/OFF kar sakte ho.
    private val strictRegex = Regex("(?<![a-z])(sexy|bikini|lingerie|hot girl|hot girls|seductive)(?![a-z])")

    private fun isExtra(text: String, prefs: android.content.SharedPreferences): Boolean {
        if (prefs.getBoolean("strictwords", false) && strictRegex.containsMatchIn(text)) return true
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
        if (node == null || count[0] > 300) return
        count[0]++
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until node.childCount) collect(node.getChild(i), sb, count)
    }

    private fun block(prefs: android.content.SharedPreferences) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBlock < 2500) return
        lastBlock = now
        val stamp = System.currentTimeMillis()
        val oldLog = prefs.getString("log", "") ?: ""
        val lines = (listOf("$stamp|${lastPkg ?: ""}") + oldLog.split("\n").filter { it.isNotBlank() }).take(30)
        prefs.edit()
            .putInt("attempts", prefs.getInt("attempts", 0) + 1)
            .putLong("last", stamp)
            .putString("log", lines.joinToString("\n"))
            .apply()
        performGlobalAction(GLOBAL_ACTION_HOME)
        val line = dialogues.random()
        showOverlay(line, prefs.getInt("attempts", 0))
        if (ttsReady) tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "guard")
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun showOverlay(line: String, attempts: Int) {
        removeOverlay()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val match = FrameLayout.LayoutParams.MATCH_PARENT
        val accent = Color.parseColor("#7CFFCB")

        val frame = FrameLayout(this)
        frame.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#05070A"), Color.parseColor("#0B1A17"))
        )
        val bgId = resources.getIdentifier("block_bg", "drawable", packageName)
        if (bgId != 0) {
            frame.addView(ImageView(this).apply {
                setImageResource(bgId)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }, FrameLayout.LayoutParams(match, match))
            frame.addView(View(this).apply {
                setBackgroundColor(Color.parseColor("#9905070A"))
            }, FrameLayout.LayoutParams(match, match))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#55FFFFFF"), Color.parseColor("#1AFFFFFF"))
            ).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.parseColor("#66FFFFFF"))
            }
        }
        card.addView(ImageView(this).apply {
            setImageResource(R.drawable.app_icon)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }, LinearLayout.LayoutParams(dp(96), dp(96)))
        card.addView(TextView(this).apply {
            text = "AURA FANG"; textSize = 13f; setTextColor(accent)
            letterSpacing = 0.2f; gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, 0)
        })
        card.addView(TextView(this).apply {
            text = line; textSize = 22f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setLineSpacing(0f, 1.2f)
            setPadding(0, dp(18), 0, 0)
        })
        card.addView(TextView(this).apply {
            text = if (attempts >= 0) "Ab tak $attempts baar roka gaya" else ""
            textSize = 12f; setTextColor(Color.parseColor("#7D8590"))
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(18))
        })
        card.addView(Button(this).apply {
            text = "Theek hai boss, wapas jata hoon"
            isAllCaps = false; textSize = 15f
            stateListAnimator = null
            setTextColor(Color.parseColor("#05070A"))
            background = GradientDrawable().apply {
                setColor(accent); cornerRadius = dp(12).toFloat()
            }
            minHeight = dp(48); minimumHeight = dp(48)
            setOnClickListener { removeOverlay() }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val cardLp = FrameLayout.LayoutParams(match, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        cardLp.setMargins(dp(20), 0, dp(20), 0)
        frame.addView(card, cardLp)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        try {
            frame.alpha = 0f
            wm.addView(frame, lp)
            frame.animate().alpha(1f).setDuration(180).start()
            overlay = frame
            handler.postDelayed({ removeOverlay() }, 8000)
        } catch (ex: Exception) { overlay = null }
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
