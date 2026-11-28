package com.coreywarren.wordalicious

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.coreywarren.wordalicious.data.Storage
import com.coreywarren.wordalicious.game.DailyPuzzles
import com.coreywarren.wordalicious.game.GameRecord
import com.coreywarren.wordalicious.game.Practice
import com.coreywarren.wordalicious.game.WordBank
import com.coreywarren.wordalicious.ui.AppTheme
import com.coreywarren.wordalicious.ui.GameScreen
import com.coreywarren.wordalicious.ui.HomeScreen
import com.coreywarren.wordalicious.ui.StatsScreen
import com.coreywarren.wordalicious.update.UpdateController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val storage = Storage(applicationContext)
        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        WordaliciousApp(storage)
                    }
                }
            }
        }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data class Daily(val slot: Int) : Screen
    data object PracticeGame : Screen
    data object Stats : Screen
}

@Composable
private fun WordaliciousApp(storage: Storage) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val update = remember { UpdateController(context.applicationContext, scope) }

    var bank by remember { mutableStateOf<WordBank?>(null) }
    LaunchedEffect(Unit) {
        bank = withContext(Dispatchers.IO) {
            storage.pruneOldGames(DailyPuzzles.today())
            WordBank.load(context.applicationContext)
        }
        update.check(manual = false)
    }

    val words = bank
    if (words == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading words...") }
    } else {
        AppContent(words, storage, update)
    }
}

@Composable
private fun AppContent(words: WordBank, storage: Storage, update: UpdateController) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var theme by remember { mutableStateOf(storage.theme) }
    var practiceLength by remember { mutableIntStateOf(storage.practiceLength) }
    // Bumped whenever saved data changes so the home screen re-reads it.
    var refresh by remember { mutableIntStateOf(0) }
    var practiceGame by remember { mutableStateOf<GameRecord?>(null) }

    BackHandler(enabled = screen != Screen.Home) {
        screen = Screen.Home
        refresh++
    }

    fun goHome() {
        screen = Screen.Home
        refresh++
    }

    fun newPractice(avoid: String? = null) {
        val game = Practice.newGame(words, theme, practiceLength.takeIf { it > 0 }, avoid)
        storage.saveGame(game)
        practiceGame = game
    }

    when (val s = screen) {
        Screen.Home -> {
            val day = DailyPuzzles.today()
            val dailyGames = remember(refresh, theme, day) {
                (0 until DailyPuzzles.count).map { storage.loadGame(DailyPuzzles.key(day, theme, it)) }
            }
            val stats = remember(refresh) { storage.loadStats() }
            HomeScreen(
                stats = stats,
                theme = theme,
                dailyGames = dailyGames,
                practiceLength = practiceLength,
                update = update,
                onTheme = {
                    theme = it
                    storage.theme = it
                },
                onOpenDaily = { screen = Screen.Daily(it) },
                onPracticeLength = {
                    practiceLength = it
                    storage.practiceLength = it
                },
                onPractice = {
                    val saved = storage.loadGame(Practice.KEY)
                    val settingsMatch = saved != null && saved.theme == theme &&
                        (practiceLength == 0 || saved.answer.length == practiceLength)
                    if (saved != null && !saved.finished && settingsMatch) practiceGame = saved else newPractice()
                    screen = Screen.PracticeGame
                },
                onStats = { screen = Screen.Stats },
            )
        }

        is Screen.Daily -> {
            val day = DailyPuzzles.today()
            val game = remember(s.slot, theme, day) {
                storage.loadGame(DailyPuzzles.key(day, theme, s.slot))
                    ?: DailyPuzzles.newGame(words, theme, day, s.slot).also { storage.saveGame(it) }
            }
            GameScreen(
                bank = words,
                initial = game,
                title = "Puzzle ${s.slot + 1}  ·  ${theme.label}",
                onGuess = { updated ->
                    storage.saveGame(updated)
                    storage.recordResult(updated)
                },
                onBack = ::goHome,
                onNewPractice = null,
            )
        }

        Screen.PracticeGame -> {
            val game = practiceGame
            if (game == null) {
                LaunchedEffect(Unit) { goHome() }
                return
            }
            GameScreen(
                bank = words,
                initial = game,
                title = "Practice  ·  ${game.theme.label}",
                onGuess = { updated ->
                    storage.saveGame(updated)
                    practiceGame = updated
                    updated to null
                },
                onBack = ::goHome,
                onNewPractice = { newPractice(avoid = game.answer) },
            )
        }

        Screen.Stats -> StatsScreen(storage.loadStats(), onBack = ::goHome)
    }
}
