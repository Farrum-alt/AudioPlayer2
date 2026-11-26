package com.example.audioplayer

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.audioplayer.ui.navigation.AppRoot
import com.example.audioplayer.ui.theme.AudioPlayerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighRefreshRate()
        setContent {
            AudioPlayerTheme {
                AppRoot()
            }
        }
    }

    /** Просим максимальную частоту экрана, но не выше 120 Гц. */
    private fun requestHighRefreshRate() {
        if (Build.VERSION.SDK_INT >= 30) {
            val best = display?.supportedModes
                ?.filter { it.refreshRate <= 120.5f }
                ?.maxByOrNull { it.refreshRate }
            if (best != null) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = best.modeId
                }
            }
        } else {
            @Suppress("DEPRECATION")
            window.attributes = window.attributes.apply {
                preferredRefreshRate = 120f
            }
        }
    }
}