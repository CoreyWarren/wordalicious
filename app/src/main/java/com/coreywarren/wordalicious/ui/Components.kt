package com.coreywarren.wordalicious.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.coreywarren.wordalicious.data.Progression

/** "WORDALICIOUS" spelled in small tiles. */
@Composable
fun TitleTiles(modifier: Modifier = Modifier) {
    val colors = LocalGameColors.current
    val letters = "WORDALICIOUS"
    val pattern = listOf(colors.correct, colors.present, colors.absent)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        letters.forEachIndexed { i, c ->
            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(pattern[(i * 7 + 1) % 3]),
                contentAlignment = Alignment.Center,
            ) {
                Text(c.toString(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

/** Level badge with an XP bar. */
@Composable
fun LevelBar(xp: Int, modifier: Modifier = Modifier) {
    val colors = LocalGameColors.current
    val p = Progression.levelProgress(xp)
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accent)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text("LV ${p.level}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text("${p.xpIntoLevel} / ${p.xpForNextLevel} XP", fontSize = 13.sp, color = colors.muted)
        }
        Spacer(Modifier.height(6.dp))
        val fraction = (p.xpIntoLevel.toFloat() / p.xpForNextLevel).coerceIn(0f, 1f)
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.accentSoft),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.accent),
            )
        }
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalGameColors.current
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) colors.accent else colors.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp,
        )
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val colors = LocalGameColors.current
    var m = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(colors.card)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m.padding(14.dp)) { content() }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "< Back",
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            fontSize = 15.sp,
            color = LocalGameColors.current.accent,
            fontWeight = FontWeight.Bold,
        )
        Text(
            title,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            maxLines = 1,
        )
        if (action != null) action()
    }
}

@Composable
fun SmallButton(label: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalGameColors.current
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (filled) colors.accent else colors.accentSoft)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (filled) Color.White else colors.accent,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
    }
}
