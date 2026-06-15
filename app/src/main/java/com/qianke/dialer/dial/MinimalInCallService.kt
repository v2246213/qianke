package com.qianke.dialer.dial

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService
import com.qianke.dialer.InCallActivity
import java.lang.ref.WeakReference

class MinimalInCallService : InCallService() {

    override fun onCallAdded(call: Call) {
        activeCallRef = WeakReference(call)
        val number = call.details.handle?.schemeSpecificPart.orEmpty()
        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(InCallActivity.EXTRA_NUMBER, number)
        }
        startActivity(intent)

        call.registerCallback(object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                if (state == Call.STATE_DISCONNECTED) {
                    activeCallRef = null
                }
            }
        })
    }

    override fun onCallRemoved(call: Call) {
        if (activeCallRef?.get() == call) {
            activeCallRef = null
        }
    }

    companion object {
        @Volatile
        private var activeCallRef: WeakReference<Call>? = null

        fun disconnectActiveCall(): Boolean {
            val call = activeCallRef?.get() ?: return false
            return try {
                call.disconnect()
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
