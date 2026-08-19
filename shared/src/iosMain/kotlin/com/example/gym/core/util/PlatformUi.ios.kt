package com.example.gym.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberTimerNotificationPermissionController(): TimerNotificationPermissionController = remember {
    object : TimerNotificationPermissionController {
        override val permissionGranted = true
        override val permissionRequired = false
        override fun requestPermission() = Unit
        override fun openSettings() = Unit
    }
}

@Composable
actual fun KeepScreenOn(enabled: Boolean) = Unit
