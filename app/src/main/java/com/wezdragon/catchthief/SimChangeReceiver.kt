package com.wezdragon.catchthief

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SimChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "android.intent.action.SIM_STATE_CHANGED") {
            // Ενέργεια όταν αλλάζει η κατάσταση της SIM
        }
    }
}