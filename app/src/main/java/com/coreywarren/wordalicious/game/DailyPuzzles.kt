package com.coreywarren.wordalicious.game

import java.time.LocalDate
import java.util.Collections
import java.util.Random

/**
 * The 4 daily puzzles. They get longer through the set. Every puzzle opens at midnight
 * (phone time), and the same date and theme always give the same words.
 */
object DailyPuzzles {
    val lengthRanges: List<IntRange> = listOf(4..5, 5..6, 6..7, 7..8)
    val count: Int get() = lengthRanges.size

    fun today(): Long = LocalDate.now().toEpochDay()

    fun key(day: Long, theme: Theme, slot: Int): String = "daily:$day:${theme.id}:$slot"

    /** Today's answers for a theme, one per slot, with no word repeated in the same day. */
    fun answers(bank: WordBank, theme: Theme, day: Long): List<String> {
        val used = HashSet<String>()
        return lengthRanges.mapIndexed { slot, range ->
            var pool = bank.answersFor(theme).filter { it.length in range }
            if (pool.isEmpty()) pool = bank.answersFor(Theme.ALL).filter { it.length in range }
            val shuffled = pool.toMutableList()
            // java.util.Random gives the same order on every phone and every app version.
            Collections.shuffle(shuffled, Random(theme.id.hashCode() * 1000L + slot))
            var index = Math.floorMod(day, shuffled.size.toLong()).toInt()
            var tries = 0
            while (shuffled[index] in used && tries < shuffled.size) {
                index = (index + 1) % shuffled.size
                tries++
            }
            shuffled[index].also { used.add(it) }
        }
    }

    fun newGame(bank: WordBank, theme: Theme, day: Long, slot: Int): GameRecord =
        GameRecord(
            key = key(day, theme, slot),
            mode = Mode.DAILY,
            theme = theme,
            slot = slot,
            day = day,
            answer = answers(bank, theme, day)[slot],
            guesses = emptyList(),
        )
}

object Practice {
    const val KEY = "practice"

    /** length = null means any length from 4 to 8. */
    fun newGame(bank: WordBank, theme: Theme, length: Int?, avoid: String? = null): GameRecord {
        var pool = bank.answersFor(theme).filter { length == null || it.length == length }
        if (pool.isEmpty()) pool = bank.answersFor(Theme.ALL)
        val choices = if (pool.size > 1) pool.filter { it != avoid } else pool
        return GameRecord(
            key = KEY,
            mode = Mode.PRACTICE,
            theme = theme,
            slot = -1,
            day = DailyPuzzles.today(),
            answer = choices.random(),
            guesses = emptyList(),
        )
    }
}
