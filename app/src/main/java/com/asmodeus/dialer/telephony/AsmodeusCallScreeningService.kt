package com.asmodeus.dialer.telephony

import android.telecom.Call
import android.telecom.CallScreeningService

class AsmodeusCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart.orEmpty()
        val prefs = getSharedPreferences("asmodeus_prefs", MODE_PRIVATE)
        val blocked = prefs.getStringSet("blocked_numbers", emptySet()) ?: emptySet()
        val isBlocked = number.isNotBlank() && blocked.any { com.asmodeus.dialer.data.DialerRepository.sameNumber(it, number) }

        val response = CallResponse.Builder()
            .setDisallowCall(isBlocked)
            .setRejectCall(isBlocked)
            .setSkipCallLog(false)
            .setSkipNotification(isBlocked)
            .build()
        respondToCall(callDetails, response)
    }
}
