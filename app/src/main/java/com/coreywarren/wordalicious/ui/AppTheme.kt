package com.coreywarren.wordalicious.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.coreywarren.wordalicious.game.LetterState

/** All game colors in one place. Light and dark versions follow the phone's setting. */
@Immutable
data class GameColors(
    val correct: Color,
    val present: Color,
    val absent: Color,
    val emptyBorder: Color,
    val filledBorder: Color,
    val tileText: Color,
    val revealedText: Color,
    val key: Color,
    val keyText: Color,
    val accent: Color,
    val accentSoft: Color,
    val card: Color,
    val muted: Color,
) {
    fun forState(state: LetterState?): Color = when (state) {
        LetterState.CORRECT -> correct
        LetterState.PRESENT -> present
        LetterState.ABSENT -> absent
        else -> key
    }
}

private val LightGame = GameColors(
    correct = Color(0xFF3FA35B),
    present = Color(0xFFE0B13A),
    absent = Color(0xFF7A7F86),
    emptyBorder = Color(0xFFD6D8DC),
    filledBorder = Color(0xFF8A8E95),
    tileText = Color(0xFF16161A),
    revealedText = Color.White,
    key = Color(0xFFDCDEE3),
    keyText = Color(0xFF16161A),
    accent = Color(0xFF6A4CE8),
    accentSoft = Color(0xFFE9E4FD),
    card = Color(0xFFF4F4F7),
    muted = Color(0xFF6B6F76),
)

private val DarkGame = GameColors(
    correct = Color(0xFF3A944F),
    present = Color(0xFFC79B2C),
    absent = Color(0xFF3B3E44),
    emptyBorder = Color(0xFF34363C),
    filledBorder = Color(0xFF5E626A),
    tileText = Color(0xFFF2F2F5),
    revealedText = Color.White,
    key = Color(0xFF7D8189),
    keyText = Color.White,
    accent = Color(0xFF8E74FF),
    accentSoft = Color(0xFF2B2547),
    card = Color(0xFF1E1E23),
    muted = Color(0xFF9A9EA6),
)

val LocalGameColors = staticCompositionLocalOf { LightGame }

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val game = if (dark) DarkGame else LightGame
    val scheme = if (dark) {
        darkColorScheme(
            primary = game.accent,
            background = Color(0xFF141417),
            surface = Color(0xFF141417),
        )
    } else {
        lightColorScheme(
            primary = game.accent,
            background = Color.White,
            surface = Color.White,
        )
    }
    CompositionLocalProvider(LocalGameColors provides game) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
