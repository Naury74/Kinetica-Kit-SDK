package com.example.size

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KineticaTheme

// kinetica-ui를 넣고 테마와 버튼 하나만 쓴다.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KineticaTheme { KButton("Hello", onClick = {}) } }
    }
}
