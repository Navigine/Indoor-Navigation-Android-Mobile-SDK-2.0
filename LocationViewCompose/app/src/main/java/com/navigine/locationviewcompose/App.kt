package com.navigine.locationviewcompose

import android.app.Application
import com.navigine.sdk.Navigine

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        Navigine.initialize(this)
    }
}