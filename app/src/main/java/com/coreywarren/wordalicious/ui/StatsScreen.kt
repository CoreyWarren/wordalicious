package com.coreywarren.wordalicious.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coreywarren.wordalicious.data.Badge
import com.coreywarren.wordalicious.data.Stats
import com.coreywarren.wordalicious.game.Theme
import java.util.Locale

@Composable
fun StatsScreen(stats: Stats, onBack: () -> Unit) {
    val colors = LocalGameColors.current
    Column(Modifier.fillMaxSize()) {
        TopBar("Stats", onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LevelBar(stats.xp)
            Text("Total XP: ${stats.xp}", color = colors.muted, fontSize = 13.sp)

            Card {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BigStat("Played", stats.played.toString())
                        BigStat("Win %", stats.winPercent.toString())
                        BigStat("Win streak", stats.winStreak.toString())
                        BigStat("Best", stats.bestWinStreak.toString())
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BigStat("Day streak", stats.dayStreak.toString())
                        BigStat("Best days", stats.bestDayStreak.toString())
                        BigStat("Avg guesses", if (stats.won == 0) "-" else String.format(Locale.US, "%.1f", stats.averageGuesses))
                        BigStat("Full days", stats.fullDays.toString())
                    }
                }
            }

            SectionTitle("Guesses used in wins")
            Card { Distribution(stats) }

            SectionTitle("By theme")
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TableRow("Theme", "Played", "Won", "Win %", header = true)
                    Theme.entries.forEach { t ->
                        val played = stats.playedByTheme[t.id] ?: 0
                        val won = stats.wonByTheme[t.id] ?: 0
                        TableRow(t.label, "$played", "$won", percent(won, played))
                    }
                }
            }

            SectionTitle("By word length")
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TableRow("Letters", "Played", "Won", "Win %", header = true)
                    for (n in 4..8) {
                        val played = stats.playedByLength[n] ?: 0
                        val won = stats.wonByLength[n] ?: 0
                        TableRow("$n", "$played", "$won", percent(won, played))
                    }
                }
            }

            SectionTitle("Badges  ${stats.badges.size} / ${Badge.entries.size}")
            Badge.entries.forEach { badge -> BadgeRow(badge, badge.id in stats.badges) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun percent(won: Int, played: Int) = if (played == 0) "-" else "${Math.round(won * 100f / played)}"

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
}

@Composable
private fun BigStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
        Text(label, fontSize = 11.sp, color = LocalGameColors.current.muted)
    }
}

@Composable
private fun Distribution(stats: Stats) {
    val colors = LocalGameColors.current
    val rows: List<Pair<String, Int>> = (1..9).map { "$it" to (stats.guessDistribution[it] ?: 0) } +
        ("X" to stats.losses)
    val max = rows.maxOf { it.second }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { (label, count) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, modifier = Modifier.width(18.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Box(Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .fillMaxWidth((0.08f + 0.92f * count / max).coerceAtMost(1f))
                            .height(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (label == "X") colors.absent else if (count > 0) colors.correct else colors.emptyBorder),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Text("$count", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TableRow(a: String, b: String, c: String, d: String, header: Boolean = false) {
    val weight = if (header) FontWeight.Bold else FontWeight.Normal
    val color = if (header) LocalGameColors.current.muted else MaterialTheme.colorScheme.onBackground
    Row(Modifier.fillMaxWidth()) {
        Text(a, Modifier.weight(2f), fontWeight = weight, color = color, fontSize = 14.sp)
        Text(b, Modifier.weight(1f), fontWeight = weight, color = color, fontSize = 14.sp)
        Text(c, Modifier.weight(1f), fontWeight = weight, color = color, fontSize = 14.sp)
        Text(d, Modifier.weight(1f), fontWeight = weight, color = color, fontSize = 14.sp)
    }
}

@Composable
private fun BadgeRow(badge: Badge, unlocked: Boolean) {
    val colors = LocalGameColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.card)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (unlocked) colors.present else colors.emptyBorder),
            contentAlignment = Alignment.Center,
        ) {
            Text(badge.title.first().toString(), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                badge.title,
                fontWeight = FontWeight.Bold,
                color = if (unlocked) MaterialTheme.colorScheme.onBackground else colors.muted,
            )
            Text(badge.description, fontSize = 13.sp, color = colors.muted)
        }
    }
}
