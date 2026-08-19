package com.example.gym.core.util

import platform.Foundation.NSUserDefaults

actual fun saveStringData(key: String, value: String) {
    NSUserDefaults.standardUserDefaults.setObject(value, forKey = key)
}

actual fun getStringData(key: String): String? {
    return NSUserDefaults.standardUserDefaults.stringForKey(key)
}

actual fun saveStringDataAtomically(key: String, value: String): Boolean {
    NSUserDefaults.standardUserDefaults.setObject(value, forKey = key)
    return NSUserDefaults.standardUserDefaults.synchronize()
}

actual fun removeStringDataAtomically(key: String): Boolean {
    NSUserDefaults.standardUserDefaults.removeObjectForKey(key)
    return NSUserDefaults.standardUserDefaults.synchronize()
}
