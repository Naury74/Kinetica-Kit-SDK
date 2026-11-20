package com.naury.kinetica.player

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.core.geometry.Size
import com.naury.kinetica.core.geometry.Transform2D
import com.naury.kinetica.core.scene.Artboard
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.NodeId
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.scene.SceneNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 서버 문서에 든 모르는 호스트 뷰 키를 호스트가 거절할 수 있는지 확인한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class KineticaPlayerViewSlotsTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun `팩토리가 거절한 키는 View를 만들지 않는다`() {
        val chart = SceneNode(NodeId("chart"), NodeContent.HostSlot(Size(500.0, 300.0), "chart"))
        val secret = SceneNode(
            NodeId("secret"),
            NodeContent.HostSlot(Size(500.0, 300.0), "admin.panel"),
            transform = Transform2D(translationY = 350.0),
        )
        val document = SceneDocument("x", Artboard(500.0, 700.0), listOf(chart, secret).associateBy { it.id }, listOf(chart.id, secret.id))
        val requested = mutableListOf<String>()
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val player = KineticaPlayerView(activity)
                activity.setContentView(player, ViewGroup.LayoutParams(800, 1120))
                player.setHostViews(
                    SceneViewFactory.only(setOf("chart")) { key: String, context: Context ->
                        requested += key
                        TextView(context).apply { tag = key } as View
                    },
                )
                player.setDocument(document)
                shadowOf(Looper.getMainLooper()).idle()
                compose.waitForIdle()

                assertThat(requested).containsExactly("chart")
                assertThat(player.findViewWithTag<View>("admin.panel")).isNull()
            }
        }
    }
}
