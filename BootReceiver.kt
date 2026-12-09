package com.wamda.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED && Store.bool(c, "run", false) &&
            Store.bool(c, "boot", true) && Settings.canDrawOverlays(c)) {
            ContextCompat.startForegroundService(c, Intent(c, OverlayService::class.java))
        }
    }
}
