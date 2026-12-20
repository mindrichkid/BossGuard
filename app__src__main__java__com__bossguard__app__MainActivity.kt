package com.bossguard.app

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var pin: EditText
    private lateinit var extra: EditText
    private lateinit var swBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 60)
        }
        fun label(t: String, size: Float = 16f, color: Int = Color.WHITE) = TextView(this).apply {
            text = t; textSize = size; setTextColor(color); setPadding(0, 24, 0, 8)
        }
        fun button(t: String, onClick: () -> Unit) = Button(this).apply {
            text = t; setOnClickListener { onClick() }
        }

        col.addView(label("Boss Guard", 30f))
        status = label("", 16f, Color.parseColor("#F4C27A"))
        col.addView(status)

        col.addView(label("Step 1: Accessibility ON karo (yahi asli blocker hai)"))
        col.addView(button("Accessibility settings kholo") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        col.addView(label("Android 13+ par agar ON nahi ho raha: App info kholo, upar teen dots (⋮) dabao, \"Allow restricted settings\" chuno, phir Step 1 dobara karo.", 14f, Color.LTGRAY))
        col.addView(button("App info kholo") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })

        col.addView(label("Step 2: Uninstall protection (Device Admin)"))
        col.addView(button("Uninstall protection ON karo") {
            val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(this, AdminReceiver::class.java))
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Boss Guard ko hatana mushkil karne ke liye.")
            startActivity(i)
        })

        col.addView(label("Step 3 (extra suraksha): Private DNS. Settings me Private DNS dhundo, 'Private DNS provider hostname' chuno aur likho: family.cloudflare-dns.com", 14f, Color.LTGRAY))
        col.addView(button("Network settings kholo") {
            startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        })

        col.addView(label("Step 4: Strict mode (PIN). ON hone par Settings me Boss Guard ka koi bhi screen khulte hi band ho jayega. OFF karne ke liye yahi PIN chahiye. PIN kisi dost ko rakhne do."))
        pin = EditText(this).apply {
            hint = "4 se 8 ank ka PIN"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        col.addView(pin)
        col.addView(button("Strict mode ON (ye PIN set hoga)") { strictOn() })
        col.addView(button("Strict mode OFF (PIN daalo)") { strictOff() })

        col.addView(label("Extra words: jin shabdon par bhi block chahiye, comma se alag karke likho."))
        extra = EditText(this).apply {
            hint = "jaise: kiss, bikini, item song"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setText(prefs().getString("extra", ""))
        }
        col.addView(extra)
        col.addView(button("Words save karo") {
            prefs().edit().putString("extra", extra.text.toString()).apply()
            toast("Save ho gaya")
        })
        swBtn = button("") {
            val p = prefs()
            p.edit().putBoolean("strictwords", !p.getBoolean("strictwords", true)).apply()
            refresh()
        }
        col.addView(swBtn)

        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun prefs() = getSharedPreferences("guard", MODE_PRIVATE)

    private fun serviceOn(): Boolean {
        val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return s.contains(packageName)
    }

    private fun refresh() {
        val p = prefs()
        status.text = "Blocker: " + (if (serviceOn()) "ON ✅" else "OFF ❌ (Step 1 karo)") +
                "\nStrict mode: " + (if (p.getBoolean("strict", false)) "ON" else "OFF") +
                "\nBlock kiye gaye attempts: " + p.getInt("attempts", 0)
        swBtn.text = "Strict words (kiss, sexy, bikini...): " +
                (if (p.getBoolean("strictwords", true)) "ON" else "OFF") + "  (badalne ke liye dabao)"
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
