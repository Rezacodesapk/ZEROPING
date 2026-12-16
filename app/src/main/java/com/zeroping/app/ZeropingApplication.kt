package com.zeroping.app

import android.app.Application
import com.zeroping.app.core.AppGraph

class ZeropingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.initialize(this)
    }
}
