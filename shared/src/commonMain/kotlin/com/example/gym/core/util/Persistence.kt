package com.example.gym.core.util

expect fun saveStringData(key: String, value: String)
expect fun getStringData(key: String): String?
expect fun saveStringDataAtomically(key: String, value: String): Boolean
expect fun removeStringDataAtomically(key: String): Boolean
