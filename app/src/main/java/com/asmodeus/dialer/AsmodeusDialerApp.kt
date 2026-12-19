package com.asmodeus.dialer

import android.app.Application
import androidx.work.Configuration
import com.jemcik.jemrec.JemRecBridge

class AsmodeusDialerApp : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = JemRecBridge.workManagerConfiguration(this)

    override fun onCreate() {
        super.onCreate()
        JemRecBridge.init(this)
    }
}
