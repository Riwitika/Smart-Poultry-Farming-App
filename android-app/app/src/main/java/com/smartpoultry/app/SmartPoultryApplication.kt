package com.smartpoultry.app

import android.app.Application
import android.content.Context
import com.smartpoultry.app.util.LocaleHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SmartPoultryApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(base))
    }
}
