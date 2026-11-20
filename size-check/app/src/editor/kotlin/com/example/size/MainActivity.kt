package com.example.size

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.naury.kinetica.editor.KineticaEditor
import com.naury.kinetica.history.KineticaSession
import com.naury.kinetica.history.SessionOpenResult

class MainActivity : ComponentActivity() {
    private val session by lazy { (KineticaSession.create(SampleScene.document) as SessionOpenResult.Opened).session }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KitScreen { KineticaEditor(session) } }
    }
}
