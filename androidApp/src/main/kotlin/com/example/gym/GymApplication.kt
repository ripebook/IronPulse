package com.example.gym

import android.app.Application
import com.example.gym.di.initKoin

class GymApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin()
    }
}
