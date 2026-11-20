package com.example.size

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.text.BasicText
import com.naury.kinetica.board.BoardWidget
import com.naury.kinetica.board.KineticaBoard
import com.naury.kinetica.board.KineticaBoardState
import com.naury.kinetica.editor.KineticaEditor
import com.naury.kinetica.history.KineticaSession
import com.naury.kinetica.history.SessionOpenResult
import com.naury.kinetica.player.KineticaPlayer

class MainActivity : ComponentActivity() {
    private val board by lazy { KineticaBoardState.create(listOf(BoardWidget("a", "A"), BoardWidget("b", "B"))) }
    private val session by lazy { (KineticaSession.create(SampleScene.document) as SessionOpenResult.Opened).session }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KitScreen {
                KineticaBoard(board) { key -> BasicText(key) }
                KineticaPlayer(SampleScene.document)
                KineticaEditor(session)
            }
        }
    }
}
