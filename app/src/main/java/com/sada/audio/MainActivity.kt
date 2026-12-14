package com.sada.audio

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sada.audio.ui.SadaApp
import com.sada.audio.ui.theme.SadaTheme

/**
 * The single activity. Playback outlives it through [com.sada.audio.playback.SadaMediaService],
 * so configuration changes and backgrounding never restart the player.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            SadaTheme {
                SadaApp()
            }
        }
    }
}
