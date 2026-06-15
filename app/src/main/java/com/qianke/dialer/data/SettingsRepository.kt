package com.qianke.dialer.data

import android.content.Context
import androidx.core.content.edit

data class DialSettings(
    val callsPerSim: Int = 10,
    val dialIntervalSec: Int = 3,
    val minGapSec: Int = 1,
    val sim1SubscriptionId: Int = -1,
    val sim2SubscriptionId: Int = -1,
    val disclaimerAccepted: Boolean = false
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("dial_settings", Context.MODE_PRIVATE)

    fun getSettings(): DialSettings {
        return DialSettings(
            callsPerSim = prefs.getInt(KEY_CALLS_PER_SIM, 10),
            dialIntervalSec = prefs.getInt(KEY_DIAL_INTERVAL, 3),
            minGapSec = prefs.getInt(KEY_MIN_GAP, 1),
            sim1SubscriptionId = prefs.getInt(KEY_SIM1_SUB, -1),
            sim2SubscriptionId = prefs.getInt(KEY_SIM2_SUB, -1),
            disclaimerAccepted = prefs.getBoolean(KEY_DISCLAIMER, false)
        )
    }

    fun saveSettings(settings: DialSettings) {
        prefs.edit {
            putInt(KEY_CALLS_PER_SIM, settings.callsPerSim)
            putInt(KEY_DIAL_INTERVAL, settings.dialIntervalSec)
            putInt(KEY_MIN_GAP, settings.minGapSec)
            putInt(KEY_SIM1_SUB, settings.sim1SubscriptionId)
            putInt(KEY_SIM2_SUB, settings.sim2SubscriptionId)
            putBoolean(KEY_DISCLAIMER, settings.disclaimerAccepted)
        }
    }

    fun acceptDisclaimer() {
        prefs.edit { putBoolean(KEY_DISCLAIMER, true) }
    }

    companion object {
        private const val KEY_CALLS_PER_SIM = "calls_per_sim"
        private const val KEY_DIAL_INTERVAL = "dial_interval"
        private const val KEY_MIN_GAP = "min_gap"
        private const val KEY_SIM1_SUB = "sim1_sub"
        private const val KEY_SIM2_SUB = "sim2_sub"
        private const val KEY_DISCLAIMER = "disclaimer"
    }
}
