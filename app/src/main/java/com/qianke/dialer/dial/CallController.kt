package com.qianke.dialer.dial

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class CallController(private val context: Context) {

    private val telecomManager: TelecomManager? =
        context.getSystemService(TelecomManager::class.java)

    private val telephonyManager: TelephonyManager =
        context.getSystemService(TelephonyManager::class.java)

    fun dial(number: String, phoneAccountHandle: PhoneAccountHandle?) {
        val uri = Uri.fromParts("tel", number, null)
        val extras = Bundle()
        phoneAccountHandle?.let {
            extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it)
        }
        telecomManager?.placeCall(uri, extras)
    }

    fun hangUp(): Boolean {
        return try {
            telecomManager?.endCall() == true
        } catch (_: SecurityException) {
            MinimalInCallService.disconnectActiveCall()
        }
    }

    suspend fun awaitIdle(timeoutMs: Long = 15_000): Boolean {
        if (getCallState() == TelephonyManager.CALL_STATE_IDLE) return true

        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        if (state == TelephonyManager.CALL_STATE_IDLE && cont.isActive) {
                            cont.resume(true)
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    telephonyManager.registerTelephonyCallback(
                        context.mainExecutor,
                        callback
                    )
                } else {
                    @Suppress("DEPRECATION")
                    telephonyManager.listen(
                        object : android.telephony.PhoneStateListener() {
                            @Deprecated("Deprecated in Java")
                            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                                if (state == TelephonyManager.CALL_STATE_IDLE && cont.isActive) {
                                    cont.resume(true)
                                }
                            }
                        },
                        android.telephony.PhoneStateListener.LISTEN_CALL_STATE
                    )
                }

                cont.invokeOnCancellation {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        try {
                            telephonyManager.unregisterTelephonyCallback(callback)
                        } catch (_: Exception) {
                        }
                    }
                }

                if (getCallState() == TelephonyManager.CALL_STATE_IDLE) {
                    cont.resume(true)
                }
            }
        } ?: false
    }

    @Suppress("DEPRECATION")
    private fun getCallState(): Int = telephonyManager.callState
}
