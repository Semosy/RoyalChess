package com.royalchess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.royalchess.ui.GameScreen
import com.royalchess.ui.GuideScreen
import com.royalchess.ui.HomeScreen
import com.royalchess.ui.PuzzleScreen
import com.royalchess.ui.LocalArabic

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

@Composable
fun App(vm: GameViewModel = viewModel()) {
    val ar = vm.arabic
    CompositionLocalProvider(
        LocalArabic provides ar,
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = Color(0xFFE2B857), onPrimary = Color(0xFF14110A),
                background = Color(0xFF0A1414), surface = Color(0xFF141F1E),
            ),
        ) {
            var screen by rememberSaveable { mutableStateOf("home") }
            BackHandler(enabled = screen != "home") { screen = "home" }
            when (screen) {
                "game" -> GameScreen(vm) { screen = "home" }
                "guide" -> GuideScreen(vm) { screen = "home" }
                "puzzles" -> PuzzleScreen(vm) { screen = "home" }
                else -> HomeScreen(vm, onPlay = { screen = "game" }, onGuide = { screen = "guide" }, onPuzzles = { screen = "puzzles" })
            }
        }
    }
}
