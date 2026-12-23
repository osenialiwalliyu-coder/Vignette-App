package com.example.data.model

import org.json.JSONArray

enum class ThemePreference(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    OLED_BLACK("OLED Black"),
    SYSTEM("System")
}

enum class FontScalePreference(val label: String, val scaleFactor: Float) {
    COMPACT("Compact", 0.90f),
    DEFAULT("Default", 1.00f),
    LARGE("Large", 1.15f)
}

enum class DifficultyTier(val displayName: String, val promptDirective: String) {
    STANDARD(
        "Standard",
        "Intermediate clinical/applied understanding testing clear mechanism recall and direct application."
    ),
    APPLIED_SCENARIO(
        "Applied Scenario",
        "Multi-step, real-world applied scenario vignettes requiring second-order reasoning, cause-and-effect deduction, and distinguishing closely related mechanisms."
    ),
    BRUTAL_EXAM(
        "Brutal Exam",
        "Board-exam / fellowship-level difficult multi-step vignettes with subtle distractors, edge cases, counter-regulatory compensations, and third-order reasoning."
    );

    companion object {
        fun fromString(value: String): DifficultyTier =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: APPLIED_SCENARIO
    }
}

enum class DrillMode(val label: String, val subtitle: String) {
    TUTOR("Tutor Mode", "Instant explanation & distractor breakdown"),
    EXAM("Exam Mode", "Timed simulation — review breakdown at the end")
}

data class UserPreferences(
    val theme: ThemePreference = ThemePreference.LIGHT,
    val fontScale: FontScalePreference = FontScalePreference.DEFAULT
)

data class StudySection(
    val id: Long,
    val moduleId: Long,
    val sectionOrder: Int,
    val title: String,
    val highYieldNotes: List<String>,
    val keyMechanismsOrTerms: List<String>,
    val isCompleted: Boolean,
    val questionCount: Int = 0
)

data class QuizQuestion(
    val id: Long,
    val moduleId: Long,
    val sectionId: Long,
    val sectionOrder: Int,
    val sectionTitle: String,
    val moduleTitle: String,
    val questionOrder: Int,
    val vignettePrompt: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val coreExplanation: String,
    val distractorBreakdown: List<String>,
    val isFlagged: Boolean,
    val lastAttemptCorrect: Boolean?
)

data class ModuleSummary(
    val id: Long,
    val title: String,
    val subjectTag: String,
    val difficultyTier: DifficultyTier,
    val sourceType: String,
    val sourceSummary: String,
    val createdAt: Long,
    val sectionCount: Int,
    val completedSectionCount: Int,
    val questionCount: Int,
    val masteredQuestionCount: Int,
    val missedOrFlaggedCount: Int
) {
    val masteryPercent: Int
        get() = when {
            questionCount > 0 -> ((masteredQuestionCount.toFloat() / questionCount) * 100).toInt().coerceIn(0, 100)
            sectionCount > 0 -> ((completedSectionCount.toFloat() / sectionCount) * 100).toInt().coerceIn(0, 100)
            else -> 0
        }
}

data class SectionWeakness(
    val sectionId: Long,
    val moduleId: Long,
    val sectionOrder: Int,
    val sectionTitle: String,
    val moduleTitle: String,
    val subjectTag: String,
    val totalAttempts: Int,
    val correctAttempts: Int,
    val missedOrFlaggedCount: Int
) {
    val accuracyPercent: Int
        get() = if (totalAttempts == 0) 0 else ((correctAttempts.toFloat() / totalAttempts) * 100).toInt()
}

data class LocalStatsSnapshot(
    val overallAccuracyPercent: Int = 0,
    val totalQuestionsDrilled: Int = 0,
    val currentDailyStreak: Int = 0,
    val weakSpotCount: Int = 0,
    val flaggedCount: Int = 0,
    val totalStudyMinutes: Int = 0,
    val weakestSections: List<SectionWeakness> = emptyList()
)

data class PdfMetadata(
    val uriString: String,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long
)

data class ParsedSectionPayload(
    val sectionOrder: Int,
    val title: String,
    val highYieldNotes: List<String>,
    val keyMechanismsOrTerms: List<String>
)

data class ParsedQuestionPayload(
    val sectionOrder: Int,
    val vignettePrompt: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val coreExplanation: String,
    val distractorBreakdown: List<String>
)

data class ParsedModulePayload(
    val title: String,
    val sections: List<ParsedSectionPayload>,
    val questions: List<ParsedQuestionPayload>
)

object JsonListCodec {
    fun encode(items: List<String>): String {
        val array = JSONArray()
        items.forEach { array.put(it) }
        return array.toString()
    }

    fun decode(json: String): List<String> {
        return try {
            val array = JSONArray(json)
            List(array.length()) { index -> array.optString(index, "") }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
