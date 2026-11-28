package com.coreywarren.wordalicious.data

import com.coreywarren.wordalicious.game.GameRecord
import com.coreywarren.wordalicious.game.Theme
import org.json.JSONArray
import org.json.JSONObject

/** Lifetime stats for daily puzzles. Practice games are not counted. */
data class Stats(
    val played: Int = 0,
    val won: Int = 0,
    val winStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val dayStreak: Int = 0,
    val bestDayStreak: Int = 0,
    val lastDayPlayed: Long = Long.MIN_VALUE,
    val guessesInWins: Int = 0,
    /** Wins by number of guesses used (key 1..9). */
    val guessDistribution: Map<Int, Int> = emptyMap(),
    val playedByTheme: Map<String, Int> = emptyMap(),
    val wonByTheme: Map<String, Int> = emptyMap(),
    val playedByLength: Map<Int, Int> = emptyMap(),
    val wonByLength: Map<Int, Int> = emptyMap(),
    val fullDays: Int = 0,
    val xp: Int = 0,
    val badges: Set<String> = emptySet(),
) {
    val losses: Int get() = played - won
    val winPercent: Int get() = if (played == 0) 0 else Math.round(won * 100f / played)
    val averageGuesses: Float get() = if (won == 0) 0f else guessesInWins.toFloat() / won

    fun toJson(): JSONObject = JSONObject()
        .put("played", played)
        .put("won", won)
        .put("winStreak", winStreak)
        .put("bestWinStreak", bestWinStreak)
        .put("dayStreak", dayStreak)
        .put("bestDayStreak", bestDayStreak)
        .put("lastDayPlayed", lastDayPlayed)
        .put("guessesInWins", guessesInWins)
        .put("guessDistribution", intMapToJson(guessDistribution))
        .put("playedByTheme", JSONObject(playedByTheme))
        .put("wonByTheme", JSONObject(wonByTheme))
        .put("playedByLength", intMapToJson(playedByLength))
        .put("wonByLength", intMapToJson(wonByLength))
        .put("fullDays", fullDays)
        .put("xp", xp)
        .put("badges", JSONArray(badges.toList()))

    companion object {
        fun fromJson(json: JSONObject): Stats = Stats(
            played = json.optInt("played"),
            won = json.optInt("won"),
            winStreak = json.optInt("winStreak"),
            bestWinStreak = json.optInt("bestWinStreak"),
            dayStreak = json.optInt("dayStreak"),
            bestDayStreak = json.optInt("bestDayStreak"),
            lastDayPlayed = json.optLong("lastDayPlayed", Long.MIN_VALUE),
            guessesInWins = json.optInt("guessesInWins"),
            guessDistribution = jsonToIntMap(json.optJSONObject("guessDistribution")),
            playedByTheme = jsonToStringMap(json.optJSONObject("playedByTheme")),
            wonByTheme = jsonToStringMap(json.optJSONObject("wonByTheme")),
            playedByLength = jsonToIntMap(json.optJSONObject("playedByLength")),
            wonByLength = jsonToIntMap(json.optJSONObject("wonByLength")),
            fullDays = json.optInt("fullDays"),
            xp = json.optInt("xp"),
            badges = json.optJSONArray("badges")?.let { a -> List(a.length()) { a.getString(it) }.toSet() }
                ?: emptySet(),
        )

        private fun intMapToJson(map: Map<Int, Int>) =
            JSONObject().apply { map.forEach { (k, v) -> put(k.toString(), v) } }

        private fun jsonToIntMap(json: JSONObject?): Map<Int, Int> {
            if (json == null) return emptyMap()
            return json.keys().asSequence().associate { it.toInt() to json.getInt(it) }
        }

        private fun jsonToStringMap(json: JSONObject?): Map<String, Int> {
            if (json == null) return emptyMap()
            return json.keys().asSequence().associate { it to json.getInt(it) }
        }
    }
}

/** What a finished daily game earned, shown on the end-of-game panel. */
data class GameReward(
    val xpGained: Int,
    val oldLevel: Int,
    val newLevel: Int,
    val newBadges: List<Badge>,
)

object Progression {

    /** XP for one daily game: longer words and fewer guesses earn more. */
    fun xpFor(game: GameRecord): Int =
        if (game.won) game.answer.length * 10 + (game.maxGuesses - game.guesses.size) * 5 else 5

    /** Level 1 needs 100 XP to reach level 2, level 2 needs 200 more, and so on. */
    fun levelFor(xp: Int): Int = levelProgress(xp).level

    data class LevelProgress(val level: Int, val xpIntoLevel: Int, val xpForNextLevel: Int)

    fun levelProgress(xp: Int): LevelProgress {
        var level = 1
        var remaining = xp
        while (remaining >= level * 100) {
            remaining -= level * 100
            level++
        }
        return LevelProgress(level, remaining, level * 100)
    }

    /**
     * Adds a finished daily game to the stats.
     * [themeWinsToday] = daily wins today in this game's theme, including this one.
     */
    fun record(stats: Stats, game: GameRecord, themeWinsToday: Int): Pair<Stats, GameReward> {
        val won = game.won
        val length = game.answer.length
        val theme = game.theme.id

        val dayStreak = when (stats.lastDayPlayed) {
            game.day -> stats.dayStreak
            game.day - 1 -> stats.dayStreak + 1
            else -> 1
        }
        val winStreak = if (won) stats.winStreak + 1 else 0
        val fullDay = won && themeWinsToday == DailyCount

        val gained = xpFor(game)
        var updated = stats.copy(
            played = stats.played + 1,
            won = stats.won + if (won) 1 else 0,
            winStreak = winStreak,
            bestWinStreak = maxOf(stats.bestWinStreak, winStreak),
            dayStreak = dayStreak,
            bestDayStreak = maxOf(stats.bestDayStreak, dayStreak),
            lastDayPlayed = maxOf(stats.lastDayPlayed, game.day),
            guessesInWins = stats.guessesInWins + if (won) game.guesses.size else 0,
            guessDistribution = if (won) stats.guessDistribution.plusOne(game.guesses.size) else stats.guessDistribution,
            playedByTheme = stats.playedByTheme.plusOne(theme),
            wonByTheme = if (won) stats.wonByTheme.plusOne(theme) else stats.wonByTheme,
            playedByLength = stats.playedByLength.plusOne(length),
            wonByLength = if (won) stats.wonByLength.plusOne(length) else stats.wonByLength,
            fullDays = stats.fullDays + if (fullDay) 1 else 0,
            xp = stats.xp + gained,
        )

        val newBadges = Badge.entries.filter { it.id !in updated.badges && it.earned(updated, game, fullDay) }
        updated = updated.copy(badges = updated.badges + newBadges.map { it.id })

        return updated to GameReward(
            xpGained = gained,
            oldLevel = levelFor(stats.xp),
            newLevel = levelFor(updated.xp),
            newBadges = newBadges,
        )
    }

    private const val DailyCount = 4

    private fun <K> Map<K, Int>.plusOne(key: K): Map<K, Int> = this + (key to (this[key] ?: 0) + 1)
}

/** Badges. To add one: add a line here with its rule. */
enum class Badge(val id: String, val title: String, val description: String) {
    FIRST_WIN("first_win", "First Word", "Win a daily puzzle"),
    SHARP_EYE("sharp_eye", "Sharp Eye", "Win a daily puzzle in 2 guesses or fewer"),
    LONG_HAUL("long_haul", "Long Haul", "Win an 8-letter puzzle"),
    FULL_SHIFT("full_shift", "Full Shift", "Win all 4 puzzles in one theme on the same day"),
    ON_A_ROLL("on_a_roll", "On a Roll", "Win 5 daily puzzles in a row"),
    UNSTOPPABLE("unstoppable", "Unstoppable", "Win 20 daily puzzles in a row"),
    REGULAR("regular", "Regular", "Play 7 days in a row"),
    DEVOTED("devoted", "Devoted", "Play 30 days in a row"),
    HR_PRO("hr_pro", "HR Pro", "Win 10 HRM puzzles"),
    SUPPLY_BOSS("supply_boss", "Supply Boss", "Win 10 SCM puzzles"),
    DEAL_MAKER("deal_maker", "Deal Maker", "Win 10 Business puzzles"),
    SCHOLAR("scholar", "Scholar", "Win 10 Social Studies puzzles"),
    GENERALIST("generalist", "Generalist", "Win 25 puzzles in the All theme"),
    VETERAN("veteran", "Veteran", "Win 100 daily puzzles");

    fun earned(stats: Stats, game: GameRecord, fullDay: Boolean): Boolean = when (this) {
        FIRST_WIN -> stats.won >= 1
        SHARP_EYE -> game.won && game.guesses.size <= 2
        LONG_HAUL -> game.won && game.answer.length == 8
        FULL_SHIFT -> fullDay
        ON_A_ROLL -> stats.winStreak >= 5
        UNSTOPPABLE -> stats.winStreak >= 20
        REGULAR -> stats.dayStreak >= 7
        DEVOTED -> stats.dayStreak >= 30
        HR_PRO -> (stats.wonByTheme[Theme.HRM.id] ?: 0) >= 10
        SUPPLY_BOSS -> (stats.wonByTheme[Theme.SCM.id] ?: 0) >= 10
        DEAL_MAKER -> (stats.wonByTheme[Theme.BUSINESS.id] ?: 0) >= 10
        SCHOLAR -> (stats.wonByTheme[Theme.SOCIAL.id] ?: 0) >= 10
        GENERALIST -> (stats.wonByTheme[Theme.ALL.id] ?: 0) >= 25
        VETERAN -> stats.won >= 100
    }
}
