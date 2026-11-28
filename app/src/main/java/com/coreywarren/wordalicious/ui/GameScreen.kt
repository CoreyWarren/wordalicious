package com.coreywarren.wordalicious.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.coreywarren.wordalicious.data.GameReward
import com.coreywarren.wordalicious.game.GameRecord
import com.coreywarren.wordalicious.game.LetterState
import com.coreywarren.wordalicious.game.Mode
import com.coreywarren.wordalicious.game.Scoring
import com.coreywarren.wordalicious.game.WordBank
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val FLIP_MS = 320
private const val FLIP_STAGGER_MS = 160

/**
 * One game. The screen owns typing; every submitted guess is handed to [onGuess],
 * which saves it and returns the updated record plus any reward (daily games).
 */
@Composable
fun GameScreen(
    bank: WordBank,
    initial: GameRecord,
    title: String,
    onGuess: (GameRecord) -> Pair<GameRecord, GameReward?>,
    onBack: () -> Unit,
    onNewPractice: (() -> Unit)?,
) {
    val colors = LocalGameColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var record by remember(initial.key, initial.answer) { mutableStateOf(initial) }
    var typed by remember(initial.key, initial.answer) { mutableStateOf("") }
    var revealRow by remember(initial.key, initial.answer) { mutableIntStateOf(-1) }
    var reward by remember(initial.key, initial.answer) { mutableStateOf<GameReward?>(null) }
    var showPanel by remember(initial.key, initial.answer) { mutableStateOf(initial.finished) }
    var toast by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }

    val length = record.answer.length
    val keyStates = remember(record.guesses, record.answer) { Scoring.keyboardStates(record.guesses, record.answer) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1600)
            toast = null
        }
    }

    fun shakeRow() {
        scope.launch {
            for (x in listOf(14f, -14f, 10f, -10f, 5f, 0f)) shake.animateTo(x, tween(45))
        }
    }

    fun submit() {
        if (record.finished) return
        when {
            typed.length < length -> { toast = "Not enough letters"; shakeRow() }
            !bank.isValidGuess(typed) -> { toast = "Not in word list"; shakeRow() }
            else -> {
                val (saved, gained) = onGuess(record.copy(guesses = record.guesses + typed))
                revealRow = saved.guesses.size - 1
                typed = ""
                record = saved
                if (gained != null) reward = gained
                if (saved.finished) {
                    scope.launch {
                        delay((length - 1L) * FLIP_STAGGER_MS + FLIP_MS + 350L)
                        showPanel = true
                    }
                }
            }
        }
    }

    fun press(key: String) {
        if (record.finished) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (key) {
            "ENTER" -> submit()
            "DEL" -> if (typed.isNotEmpty()) typed = typed.dropLast(1)
            else -> if (typed.length < length) typed += key.lowercase()
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = title,
            onBack = onBack,
            action = if (onNewPractice != null) {
                { SmallButton("New word", filled = false, onClick = onNewPractice, modifier = Modifier.padding(end = 8.dp)) }
            } else {
                null
            },
        )
        Text(
            "$length letters  ·  ${record.maxGuesses} guesses",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            color = colors.muted,
        )

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val gap = 5.dp
            val byWidth = (maxWidth - gap * (length - 1)) / length
            val byHeight = (maxHeight - gap * (record.maxGuesses - 1)) / record.maxGuesses
            val tile = min(min(byWidth, byHeight), 62.dp)
            key(record.key, record.answer) {
                Grid(record, typed, revealRow, tile, gap, shake.value)
            }
            if (toast != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.onBackground)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(toast!!, color = MaterialTheme.colorScheme.background, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showPanel && record.finished) {
            EndPanel(record, reward, onBack, onNewPractice)
        } else {
            Keyboard(keyStates, enabled = !record.finished, onKey = ::press)
        }
    }
}

@Composable
private fun Grid(record: GameRecord, typed: String, revealRow: Int, tile: Dp, gap: Dp, shakeX: Float) {
    val currentRow = record.guesses.size
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in 0 until record.maxGuesses) {
            val guess = record.guesses.getOrNull(row)
            val states = guess?.let { Scoring.score(it, record.answer) }
            val rowModifier = if (row == currentRow) Modifier.offset { IntOffset(shakeX.roundToInt(), 0) } else Modifier
            Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (col in 0 until record.answer.length) {
                    val letter = guess?.get(col) ?: if (row == currentRow) typed.getOrNull(col) else null
                    Tile(
                        letter = letter,
                        state = states?.get(col),
                        size = tile,
                        animate = row == revealRow,
                        delayMs = col * FLIP_STAGGER_MS,
                    )
                }
            }
        }
    }
}

@Composable
private fun Tile(letter: Char?, state: LetterState?, size: Dp, animate: Boolean, delayMs: Int) {
    val colors = LocalGameColors.current
    // 0..180 degrees. Past 90 the tile shows its revealed color.
    val flip = remember { Animatable(if (state != null && !animate) 180f else 0f) }
    val pop = remember { Animatable(1f) }

    LaunchedEffect(state, animate) {
        when {
            state == null -> flip.snapTo(0f)
            animate -> {
                delay(delayMs.toLong())
                flip.animateTo(180f, tween(FLIP_MS))
            }
            else -> flip.snapTo(180f)
        }
    }
    LaunchedEffect(letter) {
        if (letter != null && state == null) {
            pop.snapTo(1.12f)
            pop.animateTo(1f, tween(90))
        }
    }

    val angle = flip.value
    val revealed = state != null && angle > 90f
    val background = if (revealed) colors.forState(state) else Color.Transparent
    val border = when {
        revealed -> Color.Transparent
        letter != null -> colors.filledBorder
        else -> colors.emptyBorder
    }

    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                rotationX = if (angle > 90f) angle - 180f else angle
                scaleX = pop.value
                scaleY = pop.value
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .border(2.dp, border, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letter?.uppercaseChar()?.toString() ?: "",
            fontSize = (size.value * 0.5f).sp,
            fontWeight = FontWeight.Bold,
            color = if (revealed) colors.revealedText else colors.tileText,
        )
    }
}

private val KEY_ROWS = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")

@Composable
private fun Keyboard(states: Map<Char, LetterState>, enabled: Boolean, onKey: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        KEY_ROWS.forEachIndexed { index, letters ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (index == 1) Spacer(Modifier.weight(0.5f))
                if (index == 2) Key("ENTER", null, 1.5f, enabled, onKey)
                letters.forEach { c -> Key(c.toString(), states[c.lowercaseChar()], 1f, enabled, onKey) }
                if (index == 2) Key("DEL", null, 1.5f, enabled, onKey)
                if (index == 1) Spacer(Modifier.weight(0.5f))
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Key(
    label: String,
    state: LetterState?,
    weight: Float,
    enabled: Boolean,
    onKey: (String) -> Unit,
) {
    val colors = LocalGameColors.current
    val known = state != null && state != LetterState.UNKNOWN
    Box(
        Modifier
            .weight(weight)
            .height(56.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(colors.forState(state))
            .clickable(enabled = enabled) { onKey(label) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = if (label.length > 1) 12.sp else 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (known) Color.White else colors.keyText,
        )
    }
}

@Composable
private fun EndPanel(record: GameRecord, reward: GameReward?, onBack: () -> Unit, onNewPractice: (() -> Unit)?) {
    val colors = LocalGameColors.current
    val uri = LocalUriHandler.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (record.won) "Solved in ${record.guesses.size} / ${record.maxGuesses}" else "Out of guesses",
            fontSize = 15.sp,
            color = colors.muted,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            record.answer.uppercase(),
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
            color = if (record.won) colors.correct else MaterialTheme.colorScheme.onBackground,
        )
        if (reward != null) {
            Spacer(Modifier.height(8.dp))
            Text("+${reward.xpGained} XP", fontWeight = FontWeight.Bold, color = colors.accent, fontSize = 18.sp)
            if (reward.newLevel > reward.oldLevel) {
                Text("Level up! You reached level ${reward.newLevel}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            reward.newBadges.forEach {
                Text("Badge unlocked: ${it.title}", fontWeight = FontWeight.Bold, color = colors.present, fontSize = 15.sp)
            }
        } else if (record.mode == Mode.PRACTICE) {
            Spacer(Modifier.height(4.dp))
            Text("Practice round (not counted in stats)", fontSize = 13.sp, color = colors.muted)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallButton(
                "Merriam-Webster",
                filled = false,
                onClick = { uri.openUri("https://www.merriam-webster.com/dictionary/${record.answer}") },
                modifier = Modifier.weight(1f),
            )
            if (onNewPractice != null) {
                SmallButton("New word", filled = true, onClick = onNewPractice, modifier = Modifier.weight(1f))
            } else {
                SmallButton("Back to puzzles", filled = true, onClick = onBack, modifier = Modifier.weight(1f))
            }
        }
    }
}
