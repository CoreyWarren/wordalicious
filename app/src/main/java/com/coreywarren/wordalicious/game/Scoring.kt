package com.coreywarren.wordalicious.game

/** Color of one letter. `rank` decides which color wins on the keyboard. */
enum class LetterState(val rank: Int) {
    UNKNOWN(0),
    ABSENT(1),
    PRESENT(2),
    CORRECT(3),
}

object Scoring {

    /**
     * Colors one guess against the answer.
     *
     * Pass 1 marks exact matches green. Pass 2 marks a letter yellow only while the answer
     * still has an unmatched copy of it, so repeated letters are colored as many times as
     * the answer actually contains them, and the extra copies are gray.
     */
    fun score(guess: String, answer: String): List<LetterState> {
        require(guess.length == answer.length) { "Guess and answer must be the same length" }
        val result = MutableList(guess.length) { LetterState.ABSENT }
        val unmatched = IntArray(26)

        for (i in guess.indices) {
            if (guess[i] == answer[i]) {
                result[i] = LetterState.CORRECT
            } else {
                unmatched[answer[i] - 'a']++
            }
        }
        for (i in guess.indices) {
            if (result[i] == LetterState.CORRECT) continue
            val letter = guess[i] - 'a'
            if (unmatched[letter] > 0) {
                result[i] = LetterState.PRESENT
                unmatched[letter]--
            }
        }
        return result
    }

    /** Keyboard colors: each key shows the best color its letter has earned so far. */
    fun keyboardStates(guesses: List<String>, answer: String): Map<Char, LetterState> {
        val states = HashMap<Char, LetterState>()
        for (guess in guesses) {
            val colors = score(guess, answer)
            guess.forEachIndexed { i, letter ->
                val current = states[letter]
                if (current == null || colors[i].rank > current.rank) states[letter] = colors[i]
            }
        }
        return states
    }
}
