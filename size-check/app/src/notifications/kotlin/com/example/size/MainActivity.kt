package com.example.size

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.naury.kinetica.ui.notifications.KLiveActivityNotificationEffect
import com.naury.kinetica.ui.rememberKLiveActivityState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KitScreen {
                val live = rememberKLiveActivityState()
                KLiveActivityNotificationEffect(live, channelId = "live") { null }
            }
        }
    }
}
