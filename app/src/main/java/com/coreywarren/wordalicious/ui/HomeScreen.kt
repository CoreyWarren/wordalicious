package com.coreywarren.wordalicious.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coreywarren.wordalicious.data.Stats
import com.coreywarren.wordalicious.game.DailyPuzzles
import com.coreywarren.wordalicious.game.GameRecord
import com.coreywarren.wordalicious.game.Theme
import com.coreywarren.wordalicious.update.UpdateController
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun HomeScreen(
    stats: Stats,
    theme: Theme,
    dailyGames: List<GameRecord?>,
    practiceLength: Int,
    update: UpdateController,
    onTheme: (Theme) -> Unit,
    onOpenDaily: (slot: Int) -> Unit,
    onPracticeLength: (Int) -> Unit,
    onPractice: () -> Unit,
    onStats: () -> Unit,
) {
    val colors = LocalGameColors.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TitleTiles(Modifier.align(Alignment.CenterHorizontally))
        LevelBar(stats.xp)

        if (update.updateAvailable) UpdateCard(update)

        // Theme picker
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Theme.entries.forEach { t -> Chip(t.label, selected = t == theme, onClick = { onTheme(t) }) }
        }

        // Today's puzzles
        val solved = dailyGames.count { it?.won == true }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Today's puzzles", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Text("$solved / ${DailyPuzzles.count} solved", color = colors.muted, fontSize = 14.sp)
        }
        DailyPuzzles.lengthRanges.forEachIndexed { slot, range ->
            PuzzleCard(slot, range, dailyGames.getOrNull(slot), onClick = { onOpenDaily(slot) })
        }
        NextPuzzlesCountdown()

        // Practice
        Card {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Practice", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Unlimited words. Not counted in stats.", color = colors.muted, fontSize = 13.sp)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Chip("Any", practiceLength == 0) { onPracticeLength(0) }
                    for (n in 4..8) Chip("$n", practiceLength == n) { onPracticeLength(n) }
                }
                SmallButton("Play practice", filled = true, onClick = onPractice, modifier = Modifier.fillMaxWidth())
            }
        }

        // Quick stats
        Card(onClick = onStats) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MiniStat("Played", stats.played.toString())
                MiniStat("Win %", stats.winPercent.toString())
                MiniStat("Streak", stats.winStreak.toString())
                MiniStat("Badges", stats.badges.size.toString())
            }
        }
        SmallButton("All stats and badges", filled = false, onClick = onStats, modifier = Modifier.fillMaxWidth())

        // Build info and manual update check
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Build ${update.currentBuild}", color = colors.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            SmallButton(
                if (update.checking) "Checking..." else "Check for updates",
                filled = false,
                onClick = { update.check(manual = true) },
            )
        }
        update.message?.let {
            Text(it, color = colors.muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun UpdateCard(update: UpdateController) {
    val colors = LocalGameColors.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.accentSoft)
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Update ready: build ${update.latest?.build}",
                fontWeight = FontWeight.Bold,
                color = colors.accent,
            )
            val progress = update.progress
            if (progress != null) {
                Text("Downloading... ${(progress * 100).toInt()}%", fontSize = 13.sp)
            } else {
                SmallButton("Update now", filled = true, onClick = { update.downloadAndInstall() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PuzzleCard(slot: Int, range: IntRange, game: GameRecord?, onClick: () -> Unit) {
    val colors = LocalGameColors.current
    val (status, statusColor) = when {
        game == null -> "Not started" to colors.muted
        game.won -> "Solved in ${game.guesses.size}" to colors.correct
        game.lost -> "Missed: ${game.answer.uppercase()}" to colors.absent
        game.guesses.isEmpty() -> "Not started" to colors.muted
        else -> "In progress  ${game.guesses.size} / ${game.maxGuesses}" to colors.present
    }
    Card(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            game?.won == true -> colors.correct
                            game?.lost == true -> colors.absent
                            (game?.guesses?.size ?: 0) > 0 -> colors.present
                            else -> colors.accent
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text("${slot + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val lengthText = if (game != null) "${game.answer.length} letters" else "${range.first}-${range.last} letters"
                Text("Puzzle ${slot + 1}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(lengthText, color = colors.muted, fontSize = 13.sp)
            }
            Text(status, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun NextPuzzlesCountdown() {
    var text by remember { mutableStateOf(countdownText()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            text = countdownText()
        }
    }
    Text(
        text,
        color = LocalGameColors.current.muted,
        fontSize = 13.sp,
        modifier = Modifier.fillMaxWidth(),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

private fun countdownText(): String {
    val now = LocalDateTime.now()
    val minutes = Duration.between(now, LocalDate.now().plusDays(1).atStartOfDay()).toMinutes()
    return "New puzzles in ${minutes / 60}h ${minutes % 60}m"
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
        Text(label, fontSize = 12.sp, color = LocalGameColors.current.muted)
    }
}
