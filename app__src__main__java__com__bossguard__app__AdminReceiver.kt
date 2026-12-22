package com.bossguard.app

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Boss, Aura Fang band karoge to aapki taakat phir waste ho sakti hai. Pakka band karna hai?"
    }
}
