package com.example.nutriflow

import android.app.Application
import cn.bmob.v3.Bmob

class NutriFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize Bmob SDK
        Bmob.initialize(this, BuildConfig.BMOB_APP_ID)
    }
}
