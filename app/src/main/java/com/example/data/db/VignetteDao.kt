package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.JsonListCodec
import com.example.data.model.ParsedModulePayload
import com.example.data.model.QuestionAttemptEntity
import com.example.data.model.QuestionEntity
import com.example.data.model.StudyModuleEntity
import com.example.data.model.StudySectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VignetteDao {

    @Query("SELECT * FROM study_modules ORDER BY createdAt DESC")
    fun observeAllModules(): Flow<List<StudyModuleEntity>>

    @Query("SELECT * FROM study_sections ORDER BY moduleId ASC, sectionOrder ASC")
    fun observeAllSections(): Flow<List<StudySectionEntity>>

    @Query("SELECT * FROM study_sections WHERE moduleId = :moduleId ORDER BY sectionOrder ASC")
    fun observeSectionsForModule(moduleId: Long): Flow<List<StudySectionEntity>>

    @Query("SELECT * FROM questions ORDER BY moduleId ASC, sectionOrder ASC, questionOrder ASC")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM question_attempts ORDER BY attemptedAt DESC")
    fun observeAllAttempts(): Flow<List<QuestionAttemptEntity>>

    @Query("SELECT COUNT(*) FROM study_modules")
    suspend fun getModuleCount(): Int

    @Query("SELECT * FROM study_modules ORDER BY createdAt DESC")
    suspend fun getAllModulesOnce(): List<StudyModuleEntity>

    @Query("SELECT * FROM study_sections ORDER BY moduleId ASC, sectionOrder ASC")
    suspend fun getAllSectionsOnce(): List<StudySectionEntity>

    @Query("SELECT * FROM questions ORDER BY moduleId ASC, sectionOrder ASC, questionOrder ASC")
    suspend fun getAllQuestionsOnce(): List<QuestionEntity>

    @Query("SELECT * FROM question_attempts ORDER BY attemptedAt DESC")
    suspend fun getAllAttemptsOnce(): List<QuestionAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModule(module: StudyModuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSection(section: StudySectionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: QuestionAttemptEntity)

    @Query("UPDATE study_sections SET isCompleted = :isCompleted WHERE id = :sectionId")
    suspend fun updateSectionCompleted(sectionId: Long, isCompleted: Boolean)

    @Query("UPDATE questions SET isFlagged = :isFlagged WHERE id = :questionId")
    suspend fun updateQuestionFlagged(questionId: Long, isFlagged: Boolean)

    @Query("UPDATE questions SET lastAttemptCorrect = :isCorrect WHERE id = :questionId")
    suspend fun updateQuestionLastResult(questionId: Long, isCorrect: Boolean)

    @Query("DELETE FROM study_modules WHERE id = :moduleId")
    suspend fun deleteModuleById(moduleId: Long)

    @Query("DELETE FROM question_attempts")
    suspend fun clearAttempts()

    @Query("DELETE FROM study_modules")
    suspend fun clearAllModules()

    @Transaction
    suspend fun recordAttemptAtomically(attempt: QuestionAttemptEntity) {
        insertAttempt(attempt)
        updateQuestionLastResult(attempt.questionId, attempt.isCorrect)
    }

    @Transaction
    suspend fun insertParsedModuleAtomically(
        parsed: ParsedModulePayload,
        subjectTag: String,
        difficultyTier: String,
        sourceType: String,
        sourceSummary: String
    ): Long {
        val moduleId = insertModule(
            StudyModuleEntity(
                title = parsed.title.trim(),
                subjectTag = subjectTag.trim().ifBlank { "General" },
                difficultyTier = difficultyTier,
                sourceType = sourceType,
                sourceSummary = sourceSummary,
                createdAt = System.currentTimeMillis()
            )
        )

        val sortedSections = parsed.sections.sortedBy { it.sectionOrder }
        val sectionIdByOrder = mutableMapOf<Int, Long>()
        var fallbackSectionId = -1L

        sortedSections.forEachIndexed { idx, section ->
            val orderNum = if (section.sectionOrder > 0) section.sectionOrder else idx + 1
            val sectionId = insertSection(
                StudySectionEntity(
                    moduleId = moduleId,
                    sectionOrder = orderNum,
                    title = section.title.trim(),
                    highYieldNotesJson = JsonListCodec.encode(section.highYieldNotes),
                    keyTermsJson = JsonListCodec.encode(section.keyMechanismsOrTerms),
                    isCompleted = false
                )
            )
            sectionIdByOrder[orderNum] = sectionId
            if (fallbackSectionId == -1L) {
                fallbackSectionId = sectionId
            }
        }

        if (fallbackSectionId == -1L) {
            fallbackSectionId = insertSection(
                StudySectionEntity(
                    moduleId = moduleId,
                    sectionOrder = 1,
                    title = "Core Study Notes",
                    highYieldNotesJson = JsonListCodec.encode(listOf("Generated study notes saved locally.")),
                    keyTermsJson = JsonListCodec.encode(emptyList()),
                    isCompleted = false
                )
            )
            sectionIdByOrder[1] = fallbackSectionId
        }

        val questionEntities = parsed.questions.mapIndexed { idx, q ->
            val targetSectionId = sectionIdByOrder[q.sectionOrder] ?: fallbackSectionId
            val normalizedOptions = q.options.take(4).let { opts ->
                if (opts.size == 4) opts else opts + List(4 - opts.size) { "Option ${('A' + opts.size + it)}" }
            }
            val normalizedBreakdowns = q.distractorBreakdown.take(4).let { list ->
                if (list.size == 4) list else list + List(4 - list.size) { "See core explanation for mechanism comparison." }
            }
            QuestionEntity(
                moduleId = moduleId,
                sectionId = targetSectionId,
                sectionOrder = q.sectionOrder.coerceAtLeast(1),
                questionOrder = idx + 1,
                vignettePrompt = q.vignettePrompt.trim(),
                optionsJson = JsonListCodec.encode(normalizedOptions),
                correctOptionIndex = q.correctOptionIndex.coerceIn(0, 3),
                coreExplanation = q.coreExplanation.trim(),
                distractorBreakdownJson = JsonListCodec.encode(normalizedBreakdowns),
                isFlagged = false,
                lastAttemptCorrect = null
            )
        }

        if (questionEntities.isNotEmpty()) {
            insertQuestions(questionEntities)
        }
        return moduleId
    }
}
