package com.coreywarren.wordalicious.game

import android.content.Context
import java.io.IOException

/**
 * All words the game knows.
 *  - answers: the themed lists the puzzles are picked from
 *  - valid guesses: a large English word list plus every answer word
 */
class WordBank(
    private val answers: Map<Theme, List<String>>,
    private val validGuesses: Set<String>,
) {
    fun isValidGuess(word: String): Boolean = word in validGuesses

    fun answersFor(theme: Theme): List<String> = answers[theme].orEmpty()

    companion object {
        const val MIN_LENGTH = 4
        const val MAX_LENGTH = 8
        private const val GUESS_FILE = "words/valid_guesses.txt"
        private val WORD = Regex("^[a-z]{$MIN_LENGTH,$MAX_LENGTH}$")

        /** Reads the word files. Slow-ish (large file), so call it off the main thread. */
        fun load(context: Context): WordBank {
            val assets = context.assets

            fun read(path: String): List<String> = try {
                assets.open(path).bufferedReader().useLines { lines ->
                    lines.flatMap { it.split(' ', '\t').asSequence() }
                        .map { it.trim().lowercase() }
                        .filter { WORD.matches(it) }
                        .toList()
                }
            } catch (e: IOException) {
                emptyList()
            }

            val perTheme = Theme.entries
                .filter { it.file != null }
                .associateWith { read(it.file!!).distinct().sorted() }
            val everyAnswer = perTheme.values.flatten().distinct().sorted()

            val valid = HashSet<String>(200_000)
            valid.addAll(read(GUESS_FILE))
            valid.addAll(everyAnswer)

            return WordBank(perTheme + (Theme.ALL to everyAnswer), valid)
        }
    }
}
