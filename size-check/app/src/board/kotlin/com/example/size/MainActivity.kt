package com.example.size

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.text.BasicText
import com.naury.kinetica.board.BoardWidget
import com.naury.kinetica.board.KineticaBoard
import com.naury.kinetica.board.KineticaBoardState

class MainActivity : ComponentActivity() {
    private val board by lazy { KineticaBoardState.create(listOf(BoardWidget("a", "A"), BoardWidget("b", "B"))) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KitScreen { KineticaBoard(board) { key -> BasicText(key) } } }
    }
}
