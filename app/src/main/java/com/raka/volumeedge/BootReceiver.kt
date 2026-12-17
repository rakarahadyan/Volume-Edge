package com.raka.volumeedge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val on = context.getSharedPreferences("cfg", Context.MODE_PRIVATE).getBoolean("on", false)
        if (on && Settings.canDrawOverlays(context)) {
            context.startForegroundService(Intent(context, EdgeService::class.java))
        }
    }
}
