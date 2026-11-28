package com.coreywarren.wordalicious.data

import android.content.Context
import com.coreywarren.wordalicious.game.DailyPuzzles
import com.coreywarren.wordalicious.game.GameRecord
import com.coreywarren.wordalicious.game.Mode
import com.coreywarren.wordalicious.game.Theme
import org.json.JSONObject

/** Saves games, stats and settings on the phone (SharedPreferences, stored as JSON). */
class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("wordalicious", Context.MODE_PRIVATE)

    // ---- Settings ----

    var theme: Theme
        get() = Theme.fromId(prefs.getString("theme", null))
        set(value) = prefs.edit().putString("theme", value.id).apply()

    /** 0 means any length. */
    var practiceLength: Int
        get() = prefs.getInt("practiceLength", 0)
        set(value) = prefs.edit().putInt("practiceLength", value).apply()

    // ---- Games ----

    fun loadGame(key: String): GameRecord? =
        prefs.getString(GAME_PREFIX + key, null)?.let { runCatching { GameRecord.fromJson(JSONObject(it)) }.getOrNull() }

    fun saveGame(game: GameRecord) {
        prefs.edit().putString(GAME_PREFIX + game.key, game.toJson().toString()).apply()
    }

    /** Daily wins today in one theme (used for the Full Shift badge). */
    fun dailyWins(day: Long, theme: Theme): Int =
        (0 until DailyPuzzles.count).count { loadGame(DailyPuzzles.key(day, theme, it))?.won == true }

    /** Deletes saved daily games older than a week. */
    fun pruneOldGames(today: Long) {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(GAME_PREFIX + "daily:") }.forEach { key ->
            val day = key.split(":").getOrNull(2)?.toLongOrNull()
            if (day == null || day < today - 7) editor.remove(key)
        }
        editor.apply()
    }

    // ---- Stats ----

    fun loadStats(): Stats =
        prefs.getString("stats", null)?.let { runCatching { Stats.fromJson(JSONObject(it)) }.getOrNull() } ?: Stats()

    private fun saveStats(stats: Stats) {
        prefs.edit().putString("stats", stats.toJson().toString()).apply()
    }

    /**
     * Records a finished daily game in the stats exactly once.
     * Returns the reward to show, or null if it was already counted or isn't a daily game.
     */
    fun recordResult(game: GameRecord): Pair<GameRecord, GameReward?> {
        if (game.mode != Mode.DAILY || !game.finished || game.counted) return game to null
        val counted = game.copy(counted = true)
        saveGame(counted)
        val (stats, reward) = Progression.record(loadStats(), counted, dailyWins(game.day, game.theme))
        saveStats(stats)
        return counted to reward
    }

    private companion object {
        const val GAME_PREFIX = "game:"
    }
}
