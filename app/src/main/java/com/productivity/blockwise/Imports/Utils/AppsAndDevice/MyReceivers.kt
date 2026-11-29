package com.productivity.blockwise.Imports.Utils.AppsAndDevice

import android.content.*
import android.content.Intent
import com.productivity.blockwise.Imports.Utils.*


class BootReceiver : BroadcastReceiver() {
	override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // startForeground(BackgroundService::class)
        }
	}
}














