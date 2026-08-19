package com.example.gym

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.gym.core.navigation.WorkoutLaunchRequest
import com.example.gym.core.util.TimerNotificationManager
import com.example.gym.di.initKoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleWorkoutIntent(intent)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWorkoutIntent(intent)
    }

    private fun handleWorkoutIntent(intent: Intent?) {
        intent?.getStringExtra(TimerNotificationManager.EXTRA_SESSION_ID)?.let {
            WorkoutLaunchRequest.open(it)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    initKoin()
    App()
}
