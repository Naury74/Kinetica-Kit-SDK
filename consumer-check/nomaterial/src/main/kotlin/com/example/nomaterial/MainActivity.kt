package com.example.nomaterial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.naury.kinetica.presets.EffectPresets
import com.naury.kinetica.ui.KAdaptiveSurfaces
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KSheet
import com.naury.kinetica.ui.KSwitch
import com.naury.kinetica.ui.KineticaColors
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme

/** Material 3 없이 Compose foundation과 kinetica-ui만으로 만든 화면 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // presets(JVM 모듈)를 실제로 써서 R8이 지우지 않게 한다.
        val effectCount = EffectPresets.button.press.size
        setContent {
            KineticaTheme(surface = KAdaptiveSurfaces.Clean, colors = KineticaColors(accent = Color(0xFF3B5BDB))) {
                var open by remember { mutableStateOf(false) }
                var on by remember { mutableStateOf(true) }
                KineticaScaffold { padding ->
                    Column(Modifier.padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        KButton("효과 $effectCount", onClick = { open = true })
                        KSwitch(on, { on = it })
                    }
                    KSheet(open, onDismissRequest = { open = false }) {
                        KListItem("닫기", onClick = { open = false })
                    }
                }
            }
        }
    }
}
