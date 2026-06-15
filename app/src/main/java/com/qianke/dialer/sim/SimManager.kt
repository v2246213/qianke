package com.qianke.dialer.sim

import android.content.Context
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager

data class SimInfo(
    val slotIndex: Int,
    val subscriptionId: Int,
    val displayName: String,
    val carrierName: String,
    val phoneAccountHandle: PhoneAccountHandle?
)

class SimManager(private val context: Context) {

    private val subscriptionManager: SubscriptionManager? =
        context.getSystemService(SubscriptionManager::class.java)

    private val telecomManager: TelecomManager? =
        context.getSystemService(TelecomManager::class.java)

    fun getActiveSims(): List<SimInfo> {
        val subs = subscriptionManager?.activeSubscriptionInfoList.orEmpty()
        val accounts = telecomManager?.callCapablePhoneAccounts.orEmpty()

        return subs.mapIndexed { index, sub ->
            SimInfo(
                slotIndex = index,
                subscriptionId = sub.subscriptionId,
                displayName = sub.displayName?.toString() ?: "SIM ${index + 1}",
                carrierName = sub.carrierName?.toString() ?: "",
                phoneAccountHandle = findPhoneAccount(sub, accounts)
            )
        }
    }

    fun hasDualSim(): Boolean = getActiveSims().size >= 2

    fun getPhoneAccountForSlot(
        slotIndex: Int,
        sim1SubId: Int = -1,
        sim2SubId: Int = -1
    ): PhoneAccountHandle? {
        val sims = getActiveSims()
        if (sims.isEmpty()) return null

        val targetSubId = when (slotIndex) {
            0 -> if (sim1SubId != -1) sim1SubId else sims.getOrNull(0)?.subscriptionId
            1 -> if (sim2SubId != -1) sim2SubId else sims.getOrNull(1)?.subscriptionId
            else -> null
        } ?: return null

        return sims.firstOrNull { it.subscriptionId == targetSubId }?.phoneAccountHandle
            ?: findPhoneAccountBySubId(targetSubId)
    }

    private fun findPhoneAccountBySubId(subscriptionId: Int): PhoneAccountHandle? {
        val accounts = telecomManager?.callCapablePhoneAccounts.orEmpty()
        val sub = subscriptionManager?.activeSubscriptionInfoList
            ?.firstOrNull { it.subscriptionId == subscriptionId }
            ?: return null
        return findPhoneAccount(sub, accounts)
    }

    private fun findPhoneAccount(
        sub: SubscriptionInfo,
        accounts: List<PhoneAccountHandle>
    ): PhoneAccountHandle? {
        val subIdStr = sub.subscriptionId.toString()
        val iccId = sub.iccId

        return accounts.firstOrNull { handle ->
            val id = handle.id
            id.contains(subIdStr) ||
                (iccId.isNotEmpty() && id.contains(iccId)) ||
                id.endsWith(subIdStr)
        } ?: accounts.getOrNull(sub.simSlotIndex)
    }
}
