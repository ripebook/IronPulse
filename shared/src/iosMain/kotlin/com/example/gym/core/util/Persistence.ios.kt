package com.example.gym.core.util

import platform.Foundation.NSUserDefaults

actual fun saveStringData(key: String, value: String) {
    NSUserDefaults.standardUserDefaults.setObject(value, forKey = key)
}

actual fun getStringData(key: String): String? {
    return NSUserDefaults.standardUserDefaults.stringForKey(key)
}
