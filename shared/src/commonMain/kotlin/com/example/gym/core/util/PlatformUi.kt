package com.example.gym.core.util

import androidx.compose.runtime.Composable

interface TimerNotificationPermissionController {
    val permissionGranted: Boolean
    val permissionRequired: Boolean
    fun requestPermission()
    fun openSettings()
}

@Composable
expect fun rememberTimerNotificationPermissionController(): TimerNotificationPermissionController

@Composable
expect fun KeepScreenOn(enabled: Boolean)
