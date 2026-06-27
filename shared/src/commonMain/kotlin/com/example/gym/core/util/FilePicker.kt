package com.example.gym.core.util

import androidx.compose.runtime.Composable

@Composable
expect fun rememberFilePickerLauncher(
    onFilePicked: (String?) -> Unit
): () -> Unit

@Composable
expect fun rememberFileSaverLauncher(
    fileName: String,
    content: String,
    onResult: (Boolean) -> Unit
): () -> Unit
