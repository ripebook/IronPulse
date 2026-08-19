package com.example.gym.core.util

import android.content.Context

private val testMap = mutableMapOf<String, String>()

actual fun saveStringData(key: String, value: String) {
    val context = GymContextInitProvider.appContext
    if (context == null) {
        testMap[key] = value
        return
    }
    val prefs = context.getSharedPreferences("gym_app_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString(key, value).apply()
}

actual fun getStringData(key: String): String? {
    val context = GymContextInitProvider.appContext
    if (context == null) {
        return testMap[key]
    }
    val prefs = context.getSharedPreferences("gym_app_prefs", Context.MODE_PRIVATE)
    return prefs.getString(key, null)
}

actual fun saveStringDataAtomically(key: String, value: String): Boolean {
    val context = GymContextInitProvider.appContext
    if (context == null) {
        testMap[key] = value
        return true
    }
    val prefs = context.getSharedPreferences("gym_app_prefs", Context.MODE_PRIVATE)
    return prefs.edit().putString(key, value).commit()
}

actual fun removeStringDataAtomically(key: String): Boolean {
    val context = GymContextInitProvider.appContext
    if (context == null) {
        testMap.remove(key)
        return true
    }
    val prefs = context.getSharedPreferences("gym_app_prefs", Context.MODE_PRIVATE)
    return prefs.edit().remove(key).commit()
}
