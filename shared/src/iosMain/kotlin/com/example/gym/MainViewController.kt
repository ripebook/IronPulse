package com.example.gym

import androidx.compose.ui.window.ComposeUIViewController
import com.example.gym.di.initKoin

fun MainViewController() = ComposeUIViewController {
    initKoin()
    App()
}
