package com.bossguard.app

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val cGreen = Color.parseColor("#35E58F")
    private val cText = Color.WHITE
    private val cMuted = Color.parseColor("#9FB5AE")
    private val cBad = Color.parseColor("#FF6B6B")

    private lateinit var scroll: ScrollView
    private lateinit var pages: List<LinearLayout>
    private val navCells = ArrayList<LinearLayout>()
    private val navLabels = ArrayList<TextView>()

    private lateinit var shield: ShieldView
    private lateinit var pill: TextView
    private lateinit var tvShieldState: TextView
    private lateinit var sw: Switch
    private lateinit var tvBlocked: TextView
    private lateinit var tvLast: TextView
    private val permBadges = ArrayList<TextView>()
    private lateinit var logBox: LinearLayout
    private lateinit var tvStrict: TextView
    private lateinit var pin: EditText
    private lateinit var extra: EditText
    private lateinit var swBtn: Button

    // ---------- helpers ----------
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun withAlpha(c: Int, a: Int) = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))

    private fun glass(radius: Int = 20): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0x2EFFFFFF, 0x0DFFFFFF)).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), 0x40FFFFFF)
        }

    private fun tint(color: Int, radius: Int = 20): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(withAlpha(color, 0x3A), withAlpha(color, 0x12))).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), withAlpha(color, 0x88))
        }

    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = t
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun lp(top: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(top) }

    private fun vertical(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun btn(t: String, primary: Boolean, onClick: () -> Unit): Button =
        Button(this).apply {
            text = t
            isAllCaps = false
            textSize = 15f
            stateListAnimator = null
            setTextColor(if (primary) Color.parseColor("#03120F") else cText)
            background = if (primary) {
                GradientDrawable().apply { setColor(cGreen); cornerRadius = dp(14).toFloat() }
            } else glass(14)
            minHeight = dp(48)
            minimumHeight = dp(48)
            setOnClickListener { onClick() }
        }

    private fun input(hintText: String): EditText =
        EditText(this).apply {
            hint = hintText
            setHintTextColor(cMuted)
            setTextColor(cText)
            background = GradientDrawable().apply {
                setColor(0x33000000)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0x40FFFFFF)
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

    private fun label(t: String): TextView =
        tv(t, 13f, cMuted, true).apply { letterSpacing = 0.08f }

    private fun glassCard(): LinearLayout = vertical().apply {
        background = glass(20)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    private fun card(title: String, body: String?): LinearLayout = glassCard().apply {
        addView(tv(title, 16f, cText, true))
        if (body != null) addView(tv(body, 13.5f, cMuted).apply { setPadding(0, dp(6), 0, 0) }, lp())
    }

    private fun prefs() = getSharedPreferences("guard", MODE_PRIVATE)

    // ---------- screen ----------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#03120F")
        window.navigationBarColor = Color.parseColor("#010505")

        val frame = FrameLayout(this)
        frame.addView(GlowBackground(this), FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val column = vertical()
        scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val holder = vertical().apply { setPadding(dp(18), dp(24), dp(18), dp(16)) }
        scroll.addView(holder)
        column.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        column.addView(buildNav(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(16), dp(4), dp(16), dp(14)) })
        frame.addView(column, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        setContentView(frame)

        pages = listOf(buildHome(), buildActivity(), buildRules(), buildSettings())
        for (p in pages) holder.addView(p, lp())
        select(0)
    }

    private fun buildNav(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = glass(28)
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        val items = listOf("🏠" to "Home", "📈" to "Activity", "🛡️" to "Rules", "⚙️" to "Settings")
        items.forEachIndexed { i, item ->
            val cell = vertical().apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(8))
                setOnClickListener { select(i) }
            }
            cell.addView(tv(item.first, 20f, cText).apply { gravity = Gravity.CENTER })
            val l = tv(item.second, 11f, cMuted).apply { gravity = Gravity.CENTER }
            cell.addView(l)
            bar.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            navCells.add(cell)
            navLabels.add(l)
        }
        return bar
    }

    private fun select(i: Int) {
        pages.forEachIndexed { j, p -> p.visibility = if (j == i) View.VISIBLE else View.GONE }
        navCells.forEachIndexed { j, c -> c.background = if (j == i) tint(cGreen, 22) else null }
        navLabels.forEachIndexed { j, l -> l.setTextColor(if (j == i) cGreen else cMuted) }
        scroll.scrollTo(0, 0)
        refresh()
    }

    // ---------- Home ----------
    private fun buildHome(): LinearLayout {
        val p = vertical()

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(ImageView(this).apply {
            setImageResource(R.drawable.app_icon)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }, LinearLayout.LayoutParams(dp(68), dp(68)))
        val col = vertical().apply { setPadding(dp(14), 0, 0, 0) }
        col.addView(tv("AURA FANG", 24f, cText, true))
        col.addView(tv("Universal Adult Content Blocker", 13f, cMuted))
        pill = tv("", 12f, cGreen, true).apply { setPadding(dp(12), dp(4), dp(12), dp(4)) }
        col.addView(pill, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })
        head.addView(col)
        p.addView(head, lp())

        shield = ShieldView(this)
        p.addView(shield, LinearLayout.LayoutParams(dp(260), dp(260)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(12)
        })

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        row.addView(tv("SHIELD: ", 30f, cText, true))
        tvShieldState = tv("", 30f, cGreen, true)
        row.addView(tvShieldState)
        sw = Switch(this).apply {
            isClickable = false
            thumbTintList = ColorStateList.valueOf(cGreen)
            trackTintList = ColorStateList.valueOf(withAlpha(cGreen, 110))
        }
        row.addView(sw, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { leftMargin = dp(14) })
        p.addView(row, lp(8))
        p.addView(tv("Screen par adult shabd dikhte hi turant block (tap karke ON/OFF settings kholo)", 13.5f, cMuted)
            .apply { gravity = Gravity.CENTER }, lp(6))

        p.addView(label("LIVE ACTIVITY"), lp(24))
        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tvBlocked = tv("0", 30f, cText, true)
        tvLast = tv("-", 19f, cText, true).apply { setPadding(0, dp(6), 0, dp(4)) }
        val c1 = glassCard().apply {
            addView(tv("Blocked attempts", 12.5f, cMuted))
            addView(tvBlocked, lp(4))
        }
        val c2 = glassCard().apply {
            addView(tv("Pichla block", 12.5f, cMuted))
            addView(tvLast, lp(4))
        }
        stats.addView(c1, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { rightMargin = dp(6) })
        stats.addView(c2, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { leftMargin = dp(6) })
        p.addView(stats, lp(8))

        p.addView(label("REQUIRED PERMISSIONS"), lp(22))
        val perms = glassCard()
        perms.addView(permRow("Accessibility Service") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        perms.addView(permRow("Uninstall protection") { openAdmin() })
        perms.addView(permRow("Private DNS filter") { startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) })
        p.addView(perms, lp(8))

        p.addView(label("PROTECTED APPS"), lp(22))
        val grid = glassCard()
        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r1.addView(appItem("Instagram"), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        r1.addView(appItem("YouTube"), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r2.addView(appItem("Facebook"), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        r2.addView(appItem("Browsers"), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        grid.addView(r1)
        grid.addView(r2, lp(12))
        grid.addView(tv("Dhyan: ye screen par likha text (caption, search, naam) padhta hai. Video ke andar ki tasveer nahi dekh sakta.", 12f, cMuted), lp(12))
        p.addView(grid, lp(8))
        return p
    }

    private fun permRow(name: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
            isClickable = true
            setOnClickListener { onClick() }
        }
        row.addView(tv(name, 15f, cText), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val badge = tv("", 11.5f, cGreen, true).apply { setPadding(dp(12), dp(5), dp(12), dp(5)) }
        row.addView(badge)
        permBadges.add(badge)
        return row
    }

    private fun appItem(name: String): LinearLayout {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        item.addView(tv("✓", 16f, cGreen, true).apply {
            gravity = Gravity.CENTER
            background = tint(cGreen, 14)
        }, LinearLayout.LayoutParams(dp(36), dp(36)))
        val c = vertical().apply { setPadding(dp(10), 0, 0, 0) }
        c.addView(tv(name, 14.5f, cText))
        c.addView(tv("Watching", 12.5f, cGreen, true))
        item.addView(c)
        return item
    }

    // ---------- Activity ----------
    private fun buildActivity(): LinearLayout {
        val p = vertical()
        p.addView(tv("Activity", 26f, cText, true))
        p.addView(tv("Pichle block hue attempts (max 30)", 13.5f, cMuted), lp(2))
        logBox = vertical()
        p.addView(logBox, lp(10))
        return p
    }

    private fun appName(pkg: String): String = when {
        pkg.contains("instagram") -> "Instagram"
        pkg.contains("youtube") -> "YouTube"
        pkg.contains("chrome") -> "Chrome"
        pkg.contains("facebook") -> "Facebook"
        pkg.contains("sbrowser") -> "Samsung Internet"
        pkg.contains("settings") -> "Settings (guard)"
        pkg.isEmpty() -> "App"
        else -> pkg
    }

    private fun rebuildLog() {
        logBox.removeAllViews()
        val lines = (prefs().getString("log", "") ?: "").split("\n").filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            logBox.addView(tv("Abhi tak koi block nahi hua.", 14f, cMuted), lp(8))
            return
        }
        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        for (l in lines) {
            val parts = l.split("|")
            val t = parts[0].toLongOrNull() ?: 0L
            val pk = parts.getOrElse(1) { "" }
            val row = vertical().apply {
                background = glass(16)
                setPadding(dp(14), dp(10), dp(14), dp(10))
            }
            row.addView(tv(appName(pk), 15f, cText, true))
            row.addView(tv(fmt.format(Date(t)), 12f, cMuted))
            logBox.addView(row, lp(8))
        }
    }

    // ---------- Rules ----------
    private fun buildRules(): LinearLayout {
        val p = vertical()
        p.addView(tv("Shield Rules", 26f, cText, true))
        p.addView(tv("Kin shabdon par block hoga", 13.5f, cMuted), lp(2))

        val c = card("Apne shabd",
            "Jin shabdon par bhi block chahiye, comma se alag karke likho. Jo shabd normal cheezein bhi block kare, use mat likho.")
        extra = input("jaise: item song, romance").apply { setText(prefs().getString("extra", "")) }
        c.addView(extra, lp(12))
        c.addView(btn("Words save karo", true) {
            prefs().edit().putString("extra", extra.text.toString()).apply()
            toast("Save ho gaya")
        }, lp(10))
        p.addView(c, lp(14))

        val c2 = card("Halke shabd", "sexy, bikini, lingerie, hot girl jaise shabd. Zyada block karta hai, kabhi-kabhi galat bhi.")
        swBtn = btn("", false) {
            val q = prefs()
            q.edit().putBoolean("strictwords", !q.getBoolean("strictwords", false)).apply()
            refresh()
        }
        c2.addView(swBtn, lp(12))
        p.addView(c2, lp(12))

        p.addView(card("Built-in list", "25+ explicit shabd aur site ke naam (English aur Hindi) pehle se laga hai. Ye hamesha ON hai.")
            , lp(12))
        return p
    }

    // ---------- Settings ----------
    private fun buildSettings(): LinearLayout {
        val p = vertical()
        p.addView(tv("Settings", 26f, cText, true))
        p.addView(tv("Setup ke steps", 13.5f, cMuted), lp(2))

        val c1 = card("1  Accessibility ON karo",
            "Yahi asli blocker hai. Samsung/Android 13+ par pehle App info kholo, upar ⋮ dabao aur \"Allow restricted settings\" chuno.")
        c1.addView(btn("Accessibility settings kholo", true) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }, lp(12))
        c1.addView(btn("App info kholo", false) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }, lp(8))
        p.addView(c1, lp(14))

        val c2 = card("2  Uninstall protection", "Aura Fang ko hatana mushkil ho jata hai (Device Admin).")
        c2.addView(btn("Uninstall protection ON karo", true) { openAdmin() }, lp(12))
        p.addView(c2, lp(12))

        val c3 = card("3  Private DNS (extra suraksha)",
            "Settings me Private DNS dhundo, 'Private DNS provider hostname' chuno aur likho:\nfamily.cloudflare-dns.com\n\nInternet slow lage to ise OFF kar do. Blocker phir bhi chalega.")
        c3.addView(btn("Network settings kholo", false) {
            startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        }, lp(12))
        p.addView(c3, lp(12))

        val c4 = card("4  Strict mode (PIN)",
            "ON hone par Settings me Aura Fang ka koi bhi screen khulte hi band ho jayega. OFF karne ke liye yahi PIN chahiye. PIN kisi dost ko rakhne do.")
        tvStrict = tv("", 14f, cGreen, true)
        c4.addView(tvStrict, lp(10))
        pin = input("4 se 8 ank ka PIN").apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        c4.addView(pin, lp(10))
        c4.addView(btn("Strict mode ON (ye PIN set hoga)", true) { strictOn() }, lp(10))
        c4.addView(btn("Strict mode OFF (PIN daalo)", false) { strictOff() }, lp(8))
        p.addView(c4, lp(12))
        return p
    }

    // ---------- state ----------
    override fun onResume() {
        super.onResume()
        if (::pages.isInitialized) refresh()
    }

    private fun serviceOn(): Boolean {
        val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return s.contains(packageName)
    }

    private fun adminOn(): Boolean = try {
        (getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager)
            .isAdminActive(ComponentName(this, AdminReceiver::class.java))
    } catch (e: Exception) { false }

    private fun dnsOn(): Boolean = try {
        val mode = Settings.Global.getString(contentResolver, "private_dns_mode")
        val spec = Settings.Global.getString(contentResolver, "private_dns_specifier") ?: ""
        mode == "hostname" && spec.contains("cloudflare-dns.com")
    } catch (e: Exception) { false }

    private fun openAdmin() {
        val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(this, AdminReceiver::class.java))
        i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Aura Fang ko hatana mushkil karne ke liye.")
        startActivity(i)
    }

    private fun ago(ms: Long): String {
        if (ms <= 0L) return "Abhi tak nahi"
        val d = (System.currentTimeMillis() - ms) / 1000
        return when {
            d < 60 -> "Abhi abhi"
            d < 3600 -> "${d / 60} min pehle"
            d < 86400 -> "${d / 3600} ghante pehle"
            else -> "${d / 86400} din pehle"
        }
    }

    private fun setBadge(b: TextView, ok: Boolean) {
        val col = if (ok) cGreen else cBad
        b.text = if (ok) "ACTIVE ✓" else "OFF"
        b.setTextColor(col)
        b.background = tint(col, 14)
    }

    private fun refresh() {
        val p = prefs()
        val on = serviceOn()
        shield.on = on
        val col = if (on) cGreen else cBad
        pill.text = "v1.0 · " + (if (on) "Shield Active" else "Shield Off")
        pill.setTextColor(col)
        pill.background = tint(col, 14)
        tvShieldState.text = if (on) "ON" else "OFF"
        tvShieldState.setTextColor(col)
        sw.isChecked = on
        tvBlocked.text = p.getInt("attempts", 0).toString()
        tvLast.text = ago(p.getLong("last", 0L))
        if (permBadges.size >= 3) {
            setBadge(permBadges[0], on)
            setBadge(permBadges[1], adminOn())
            setBadge(permBadges[2], dnsOn())
        }
        tvStrict.text = "Strict mode: " + (if (p.getBoolean("strict", false)) "ON" else "OFF")
        swBtn.text = "Halke shabd: " + (if (p.getBoolean("strictwords", false)) "ON" else "OFF") + "  (badalne ke liye dabao)"
        rebuildLog()
    }

    private fun strictOn() {
        val v = pin.text.toString()
        if (v.length < 4 || v.length > 8) { toast("PIN 4 se 8 ank ka rakho"); return }
        prefs().edit().putString("pin", v).putBoolean("strict", true).apply()
        pin.setText("")
        toast("Strict mode ON")
        refresh()
    }

    private fun strictOff() {
        val saved = prefs().getString("pin", null)
        if (saved != null && pin.text.toString() == saved) {
            prefs().edit().putBoolean("strict", false).apply()
            pin.setText("")
            toast("Strict mode OFF")
        } else {
            toast("PIN galat hai")
        }
        refresh()
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
}
