package com.example.myapplication.data.model

import java.util.UUID

enum class MistakeCategory(val displayName: String, val description: String) {
    OMISSION("Omission (Tark)", "Skipped word, phrase, or ayah"),
    SUBSTITUTION("Substitution (Tbdil)", "Substituted wrong word or harakah"),
    REPETITION("Repetition (Tadrid)", "Unnecessary repetition or hesitation"),
    TAJWEED("Tajweed", "Flaw in Tajweed rule (Ghunna, Ikhfa, Qalqalah, Mad, etc.)")
}

enum class MistakeSeverity(val displayName: String) {
    MINOR("Minor (Light mistake)"),
    MAJOR("Major (Critical mistake)")
}

data class MistakeRecord(
    val id: String = UUID.randomUUID().toString(),
    val category: MistakeCategory,
    val surahNumber: Int,
    val ayahNumber: Int,
    val wordIndex: Int? = null,
    val lineIndex: Int? = null,
    val audioTimestampMs: Long? = null,
    val severity: MistakeSeverity = MistakeSeverity.MINOR,
    val note: String = ""
)
