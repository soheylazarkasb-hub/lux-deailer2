package com.luxdialer.app

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService

class LuxInCallService : InCallService() {
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        ActiveCall.current = call
        ActiveCall.service = this
        val screen = Intent(this, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(screen)
    }
    override fun onCallRemoved(call: Call) {
        if (ActiveCall.current === call) ActiveCall.current = null
        super.onCallRemoved(call)
    }
}

object ActiveCall { @Volatile var current: Call? = null; @Volatile var service: LuxInCallService? = null }
