package com.northfield.resinscale.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.northfield.resinscale.ResinScaleApp

class PotLifeActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? ResinScaleApp ?: return
        when (intent?.action) {
            PotLifeTimerService.ACTION_EXTEND_5M -> app.timerController.extendFiveMinutes()
            PotLifeTimerService.ACTION_POURED -> app.timerController.markPoured()
        }
    }
}
