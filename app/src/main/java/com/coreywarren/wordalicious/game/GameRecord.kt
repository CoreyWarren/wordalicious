package com.coreywarren.wordalicious.game

import org.json.JSONArray
import org.json.JSONObject

enum class Mode { DAILY, PRACTICE }

/** One game, saved after every guess so it survives closing the app. */
data class GameRecord(
    val key: String,
    val mode: Mode,
    val theme: Theme,
    val slot: Int,
    val day: Long,
    val answer: String,
    val guesses: List<String>,
    /** True once this game's result has been added to stats (daily games only). */
    val counted: Boolean = false,
) {
    /** Every word gets its letter count + 1 guesses. */
    val maxGuesses: Int get() = answer.length + 1
    val won: Boolean get() = guesses.lastOrNull() == answer
    val lost: Boolean get() = !won && guesses.size >= maxGuesses
    val finished: Boolean get() = won || lost

    fun toJson(): JSONObject = JSONObject()
        .put("key", key)
        .put("mode", mode.name)
        .put("theme", theme.id)
        .put("slot", slot)
        .put("day", day)
        .put("answer", answer)
        .put("guesses", JSONArray(guesses))
        .put("counted", counted)

    companion object {
        fun fromJson(json: JSONObject): GameRecord? = try {
            val list = json.getJSONArray("guesses")
            GameRecord(
                key = json.getString("key"),
                mode = Mode.valueOf(json.getString("mode")),
                theme = Theme.fromId(json.getString("theme")),
                slot = json.getInt("slot"),
                day = json.getLong("day"),
                answer = json.getString("answer"),
                guesses = List(list.length()) { list.getString(it) },
                counted = json.optBoolean("counted", false),
            )
        } catch (e: Exception) {
            null
        }
    }
}
