package com.coreywarren.wordalicious.game

/**
 * Word themes. To add a theme: create a word file in app/src/main/assets/words/
 * and add one line here. "All" combines every other theme automatically.
 */
enum class Theme(val id: String, val label: String, val file: String?) {
    ALL("all", "All", null),
    HRM("hrm", "HRM", "words/hrm.txt"),
    SCM("scm", "SCM", "words/scm.txt"),
    BUSINESS("business", "Business", "words/business.txt"),
    SOCIAL("social", "Social Studies", "words/social_studies.txt");

    companion object {
        fun fromId(id: String?): Theme = entries.firstOrNull { it.id == id } ?: ALL
    }
}
