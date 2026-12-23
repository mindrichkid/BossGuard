package com.bossguard.app

import android.content.Context

object License {
    const val TRIAL_MS = 5 * 60 * 1000L

    private fun p(c: Context) = c.getSharedPreferences("guard", Context.MODE_PRIVATE)

    fun isLicensed(c: Context): Boolean = p(c).getBoolean("licensed", false)

    fun setLicensed(c: Context, key: String) {
        p(c).edit().putBoolean("licensed", true).putString("lic_key", key).apply()
    }

    fun trialStarted(c: Context): Boolean = p(c).getLong("trial_start", 0L) != 0L

    /** Accessibility ON hote hi 5 minute ka trial shuru hota hai. */
    fun startTrialIfNeeded(c: Context) {
        if (trialStarted(c)) return
        val now = System.currentTimeMillis()
        p(c).edit().putLong("trial_start", now).putLong("last_seen", now).apply()
    }

    fun trialLeftMs(c: Context): Long {
        val pr = p(c)
        val start = pr.getLong("trial_start", 0L)
        if (start == 0L) return TRIAL_MS
        val now = System.currentTimeMillis()
        val last = pr.getLong("last_seen", start)
        if (now < last) return 0L // phone ki ghadi peeche ki gayi
        if (now - last > 10_000L) pr.edit().putLong("last_seen", now).apply()
        return maxOf(0L, TRIAL_MS - (now - start))
    }

    fun active(c: Context): Boolean {
        if (!Config.LICENSE_REQUIRED) return true
        return isLicensed(c) || trialLeftMs(c) > 0L
    }
}
