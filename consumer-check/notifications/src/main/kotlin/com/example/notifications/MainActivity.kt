package com.example.notifications

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KAdaptiveSurfaces
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KLiveActivityHost
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.notifications.KLiveActivityNotification
import com.naury.kinetica.ui.notifications.KLiveActivityNotificationEffect
import com.naury.kinetica.ui.rememberKLiveActivityState

/** 앱 안 라이브 활동을 시스템 알림으로도 보이는 화면. 권한 요청은 실제 앱이라면 호스트가 한다. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KineticaTheme(surface = KAdaptiveSurfaces.Clean) {
                val live = rememberKLiveActivityState()
                KLiveActivityNotificationEffect(live, channelId = "live") { activity ->
                    KLiveActivityNotification(android.R.drawable.stat_sys_download, activity.title, activity.status)
                }
                KineticaScaffold { padding ->
                    KButton("배달 시작", onClick = {}, modifier = Modifier.padding(padding).padding(24.dp))
                    KLiveActivityHost(live)
                }
            }
        }
    }
}
