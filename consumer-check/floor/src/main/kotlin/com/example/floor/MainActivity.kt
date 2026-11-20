package com.example.floor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.naury.kinetica.board.BoardWidget
import com.naury.kinetica.board.KineticaBoard
import com.naury.kinetica.board.KineticaBoardState
import com.naury.kinetica.core.animation.AnimatableProperty
import com.naury.kinetica.core.animation.KeyValue
import com.naury.kinetica.core.animation.Keyframe
import com.naury.kinetica.core.animation.PropertyTrack
import com.naury.kinetica.core.animation.Timeline
import com.naury.kinetica.core.geometry.Size
import com.naury.kinetica.core.scene.ArgbColor
import com.naury.kinetica.core.scene.Artboard
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.NodeId
import com.naury.kinetica.core.scene.NodeStyle
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.scene.SceneNode
import com.naury.kinetica.editor.KineticaEditor
import com.naury.kinetica.history.KineticaSession
import com.naury.kinetica.history.SessionOpenResult
import com.naury.kinetica.player.KineticaPlayer
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KSheet
import com.naury.kinetica.ui.KSlider
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.notifications.KLiveActivityNotificationEffect
import com.naury.kinetica.ui.rememberKLiveActivityState

// Kotlin 2.2, Compose 1.10, compileSdk 36으로 빌드한 호스트가 Kinetica의 주요 진입점을 컴파일하고 R8을 통과하는지 본다.
class MainActivity : ComponentActivity() {
    private val box = SceneNode(NodeId("box"), NodeContent.Rectangle(Size(400.0, 400.0)), style = NodeStyle(fill = ArgbColor(0xFF7C8CFF.toInt())))
    private val fade = Timeline("main", 1_000, listOf(PropertyTrack(box.id, AnimatableProperty.Opacity, listOf(Keyframe(0, KeyValue.Scalar(0.0)), Keyframe(1_000, KeyValue.Scalar(1.0))))))
    private val document = SceneDocument("floor", Artboard(1080.0, 1920.0), mapOf(box.id to box), listOf(box.id), listOf(fade))
    private val board by lazy { KineticaBoardState.create(listOf(BoardWidget("a", "A"), BoardWidget("b", "B"))) }
    private val session by lazy { (KineticaSession.create(document) as SessionOpenResult.Opened).session }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                KineticaTheme {
                    var sheet by remember { mutableStateOf(false) }
                    var level by remember { mutableFloatStateOf(0.5f) }
                    val live = rememberKLiveActivityState()
                    KLiveActivityNotificationEffect(live, channelId = "live") { null }
                    KineticaScaffold { padding ->
                        Column(Modifier.padding(padding)) {
                            Text("Material 3")
                            KButton("Sheet", onClick = { sheet = true })
                            KSlider(level, { level = it })
                            KineticaPlayer(document, Modifier.fillMaxWidth().height(120.dp))
                            KineticaBoard(board, Modifier.height(200.dp)) { key -> Text(key) }
                            KineticaEditor(session, Modifier.height(300.dp))
                        }
                        KSheet(sheet, onDismissRequest = { sheet = false }) { KListItem("Close", onClick = { sheet = false }) }
                    }
                }
            }
        }
    }
}
