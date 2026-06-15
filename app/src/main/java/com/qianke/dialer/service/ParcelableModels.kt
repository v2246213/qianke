package com.qianke.dialer.service

import android.os.Parcelable
import com.qianke.dialer.data.DialSettings
import com.qianke.dialer.data.PhoneNumber
import kotlinx.parcelize.Parcelize

@Parcelize
data class PhoneNumberParcelable(
    val id: Long,
    val name: String,
    val number: String,
    val importedAt: Long
) : Parcelable {
    fun toPhoneNumber() = PhoneNumber(id, name, number, importedAt)

    companion object {
        fun from(p: PhoneNumber) = PhoneNumberParcelable(p.id, p.name, p.number, p.importedAt)
    }
}

@Parcelize
data class DialSettingsParcelable(
    val callsPerSim: Int,
    val dialIntervalSec: Int,
    val minGapSec: Int,
    val sim1SubscriptionId: Int,
    val sim2SubscriptionId: Int
) : Parcelable {
    fun toDialSettings() = DialSettings(
        callsPerSim = callsPerSim,
        dialIntervalSec = dialIntervalSec,
        minGapSec = minGapSec,
        sim1SubscriptionId = sim1SubscriptionId,
        sim2SubscriptionId = sim2SubscriptionId
    )

    companion object {
        fun from(s: DialSettings) = DialSettingsParcelable(
            callsPerSim = s.callsPerSim,
            dialIntervalSec = s.dialIntervalSec,
            minGapSec = s.minGapSec,
            sim1SubscriptionId = s.sim1SubscriptionId,
            sim2SubscriptionId = s.sim2SubscriptionId
        )
    }
}
