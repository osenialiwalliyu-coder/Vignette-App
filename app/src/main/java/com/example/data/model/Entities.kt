package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "study_modules")
data class StudyModuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subjectTag: String,
    val difficultyTier: String,
    val sourceType: String,
    val sourceSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "study_sections",
    foreignKeys = [
        ForeignKey(
            entity = StudyModuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["moduleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("moduleId")]
)
data class StudySectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val moduleId: Long,
    val sectionOrder: Int,
    val title: String,
    val highYieldNotesJson: String,
    val keyTermsJson: String,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = StudyModuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["moduleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudySectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("moduleId"), Index("sectionId")]
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val moduleId: Long,
    val sectionId: Long,
    val sectionOrder: Int,
    val questionOrder: Int,
    val vignettePrompt: String,
    val optionsJson: String,
    val correctOptionIndex: Int,
    val coreExplanation: String,
    val distractorBreakdownJson: String,
    val isFlagged: Boolean = false,
    val lastAttemptCorrect: Boolean? = null
)

@Entity(
    tableName = "question_attempts",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("questionId"), Index("moduleId"), Index("sectionId")]
)
data class QuestionAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val moduleId: Long,
    val sectionId: Long,
    val selectedOptionIndex: Int,
    val isCorrect: Boolean,
    val timeSpentSeconds: Int,
    val drillMode: String,
    val attemptedAt: Long = System.currentTimeMillis()
)
