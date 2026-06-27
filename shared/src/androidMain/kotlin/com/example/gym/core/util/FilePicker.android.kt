package com.example.gym.core.util

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberFilePickerLauncher(
    onFilePicked: (String?) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val currentOnFilePicked by rememberUpdatedState(onFilePicked)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader().use { it.readText() }
                }
                currentOnFilePicked(content)
            } catch (e: Exception) {
                currentOnFilePicked(null)
            }
        } else {
            currentOnFilePicked(null)
        }
    }
    return { launcher.launch("*/*") } 
}

@Composable
actual fun rememberFileSaverLauncher(
    fileName: String,
    content: String,
    onResult: (Boolean) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val currentContent by rememberUpdatedState(content)
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.bufferedWriter().use { it.write(currentContent) }
                }
                currentOnResult(true)
            } catch (e: Exception) {
                currentOnResult(false)
            }
        } else {
            currentOnResult(false)
        }
    }
    return { launcher.launch(fileName) }
}
