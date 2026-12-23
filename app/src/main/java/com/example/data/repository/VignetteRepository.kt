package com.example.data.repository

import android.net.Uri
import com.example.data.ai.GeminiModuleParser
import com.example.data.ai.GenerationStep
import com.example.data.db.SampleModuleSeeder
import com.example.data.db.VignetteDao
import com.example.data.model.DifficultyTier
import com.example.data.model.DrillMode
import com.example.data.model.FontScalePreference
import com.example.data.model.JsonListCodec
import com.example.data.model.LocalStatsSnapshot
import com.example.data.model.ModuleSummary
import com.example.data.model.PdfMetadata
import com.example.data.model.QuestionAttemptEntity
import com.example.data.model.QuestionEntity
import com.example.data.model.QuizQuestion
import com.example.data.model.SectionWeakness
import com.example.data.model.StudyModuleEntity
import com.example.data.model.StudySection
import com.example.data.model.StudySectionEntity
import com.example.data.model.ThemePreference
import com.example.data.model.UserPreferences
import com.example.data.pdf.PdfDocumentHelper
import com.example.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.TimeUnit

class VignetteRepository(
    private val dao: VignetteDao,
    private val prefsRepo: UserPreferencesRepository,
    private val pdfHelper: PdfDocumentHelper,
    private val geminiParser: GeminiModuleParser
) {

    val userPreferences: Flow<UserPreferences> = prefsRepo.preferencesFlow

    val moduleSummaries: Flow<List<ModuleSummary>> = combine(
        dao.observeAllModules(),
        dao.observeAllSections(),
        dao.observeAllQuestions()
    ) { modules, sections, questions ->
        val sectionsByModule = sections.groupBy { it.moduleId }
        val questionsByModule = questions.groupBy { it.moduleId }

        modules.map { module ->
            val modSections = sectionsByModule[module.id].orEmpty()
            val modQuestions = questionsByModule[module.id].orEmpty()
            ModuleSummary(
                id = module.id,
                title = module.title,
                subjectTag = module.subjectTag,
                difficultyTier = DifficultyTier.fromString(module.difficultyTier),
                sourceType = module.sourceType,
                sourceSummary = module.sourceSummary,
                createdAt = module.createdAt,
                sectionCount = modSections.size,
                completedSectionCount = modSections.count { it.isCompleted },
                questionCount = modQuestions.size,
                masteredQuestionCount = modQuestions.count { it.lastAttemptCorrect == true },
                missedOrFlaggedCount = modQuestions.count { it.lastAttemptCorrect == false || it.isFlagged }
            )
        }
    }

    val allSectionsMap: Flow<Map<Long, List<StudySection>>> = combine(
        dao.observeAllSections(),
        dao.observeAllQuestions()
    ) { sections, questions ->
        val qCountBySection = questions.groupingBy { it.sectionId }.eachCount()
        sections.groupBy { it.moduleId }.mapValues { (_, list) ->
            list.sortedBy { it.sectionOrder }.map { entity ->
                entity.toDomain(qCountBySection[entity.id] ?: 0)
            }
        }
    }

    val allQuestions: Flow<List<QuizQuestion>> = combine(
        dao.observeAllModules(),
        dao.observeAllSections(),
        dao.observeAllQuestions()
    ) { modules, sections, questions ->
        val moduleTitleMap = modules.associate { it.id to it.title }
        val sectionTitleMap = sections.associate { it.id to it.title }
        questions.map { entity ->
            entity.toDomain(
                moduleTitle = moduleTitleMap[entity.moduleId].orEmpty(),
                sectionTitle = sectionTitleMap[entity.sectionId].orEmpty()
            )
        }
    }

    suspend fun getAllQuestionsOnce(): List<QuizQuestion> = withContext(Dispatchers.IO) {
        val moduleTitleMap = dao.getAllModulesOnce().associate { it.id to it.title }
        val sectionTitleMap = dao.getAllSectionsOnce().associate { it.id to it.title }
        dao.getAllQuestionsOnce().map { entity ->
            entity.toDomain(
                moduleTitle = moduleTitleMap[entity.moduleId].orEmpty(),
                sectionTitle = sectionTitleMap[entity.sectionId].orEmpty()
            )
        }
    }

    val localStats: Flow<LocalStatsSnapshot> = combine(
        dao.observeAllModules(),
        dao.observeAllSections(),
        dao.observeAllQuestions(),
        dao.observeAllAttempts()
    ) { modules, sections, questions, attempts ->
        computeLocalStats(modules, sections, questions, attempts)
    }

    suspend fun ensureSampleSeededIfFirstLaunch() = withContext(Dispatchers.IO) {
        if (!prefsRepo.isSampleSeeded()) {
            if (dao.getModuleCount() == 0) {
                dao.insertParsedModuleAtomically(
                    parsed = SampleModuleSeeder.buildSampleModulePayload(),
                    subjectTag = SampleModuleSeeder.SAMPLE_SUBJECT_TAG,
                    difficultyTier = SampleModuleSeeder.SAMPLE_DIFFICULTY,
                    sourceType = SampleModuleSeeder.SAMPLE_SOURCE_TYPE,
                    sourceSummary = SampleModuleSeeder.SAMPLE_SOURCE_SUMMARY
                )
            }
            prefsRepo.markSampleSeeded(true)
        }
    }

    suspend fun restoreSampleModule() = withContext(Dispatchers.IO) {
        dao.insertParsedModuleAtomically(
            parsed = SampleModuleSeeder.buildSampleModulePayload(),
            subjectTag = SampleModuleSeeder.SAMPLE_SUBJECT_TAG,
            difficultyTier = SampleModuleSeeder.SAMPLE_DIFFICULTY,
            sourceType = SampleModuleSeeder.SAMPLE_SOURCE_TYPE,
            sourceSummary = SampleModuleSeeder.SAMPLE_SOURCE_SUMMARY
        )
        prefsRepo.markSampleSeeded(true)
    }

    suspend fun inspectPdf(uri: Uri): Result<PdfMetadata> = pdfHelper.inspectPdf(uri)

    suspend fun generateModuleFromText(
        rawText: String,
        subjectTag: String,
        difficulty: DifficultyTier,
        questionCount: Int,
        onStepChanged: (GenerationStep) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        val parsed = geminiParser.generateFromText(
            rawText = rawText,
            subjectTag = subjectTag,
            difficulty = difficulty,
            questionCount = questionCount,
            onStepChanged = onStepChanged
        )
        onStepChanged(GenerationStep.SAVING_VAULT)
        val wordCount = rawText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        dao.insertParsedModuleAtomically(
            parsed = parsed,
            subjectTag = subjectTag,
            difficultyTier = difficulty.name,
            sourceType = "TEXT",
            sourceSummary = "Pasted Notes • ~$wordCount words"
        )
    }

    suspend fun generateModuleFromPdf(
        uri: Uri,
        metadata: PdfMetadata,
        startPage: Int,
        endPage: Int,
        subjectTag: String,
        difficulty: DifficultyTier,
        questionCount: Int,
        onStepChanged: (GenerationStep) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        onStepChanged(GenerationStep.READING_DOCUMENT)
        val prepared = pdfHelper.preparePdfForGemini(
            uri = uri,
            metadata = metadata,
            startPage = startPage,
            endPage = endPage
        )
        val parsed = geminiParser.generateFromPdf(
            payload = prepared,
            subjectTag = subjectTag,
            difficulty = difficulty,
            questionCount = questionCount,
            onStepChanged = onStepChanged
        )
        onStepChanged(GenerationStep.SAVING_VAULT)
        val rangeLabel = if (startPage == 1 && endPage == metadata.pageCount) {
            "PDF • All ${metadata.pageCount} pages"
        } else {
            "PDF • Pages $startPage–$endPage"
        }
        dao.insertParsedModuleAtomically(
            parsed = parsed,
            subjectTag = subjectTag,
            difficultyTier = difficulty.name,
            sourceType = "PDF",
            sourceSummary = rangeLabel
        )
    }

    suspend fun toggleSectionCompleted(sectionId: Long, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        dao.updateSectionCompleted(sectionId, isCompleted)
    }

    suspend fun toggleQuestionFlagged(questionId: Long, isFlagged: Boolean) = withContext(Dispatchers.IO) {
        dao.updateQuestionFlagged(questionId, isFlagged)
    }

    suspend fun recordQuestionAttempt(
        question: QuizQuestion,
        selectedOptionIndex: Int,
        timeSpentSeconds: Int,
        drillMode: DrillMode
    ) = withContext(Dispatchers.IO) {
        val isCorrect = selectedOptionIndex == question.correctOptionIndex
        dao.recordAttemptAtomically(
            QuestionAttemptEntity(
                questionId = question.id,
                moduleId = question.moduleId,
                sectionId = question.sectionId,
                selectedOptionIndex = selectedOptionIndex,
                isCorrect = isCorrect,
                timeSpentSeconds = timeSpentSeconds.coerceAtLeast(1),
                drillMode = drillMode.name,
                attemptedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteModule(moduleId: Long) = withContext(Dispatchers.IO) {
        dao.deleteModuleById(moduleId)
    }

    suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        dao.clearAttempts()
        dao.clearAllModules()
    }

    suspend fun setTheme(theme: ThemePreference) = prefsRepo.setTheme(theme)

    suspend fun setFontScale(scale: FontScalePreference) = prefsRepo.setFontScale(scale)

    suspend fun exportLocalVaultAsJson(): String = withContext(Dispatchers.IO) {
        val modules = dao.getAllModulesOnce()
        val sections = dao.getAllSectionsOnce().groupBy { it.moduleId }
        val questions = dao.getAllQuestionsOnce().groupBy { it.sectionId }
        val attempts = dao.getAllAttemptsOnce()

        val root = JSONObject().apply {
            put("app", "Vignette")
            put("exportedAt", System.currentTimeMillis())
            put("totalAttempts", attempts.size)
            put("overallAccuracyPercent", if (attempts.isEmpty()) 0 else (attempts.count { it.isCorrect } * 100 / attempts.size))
        }

        val modulesArray = JSONArray()
        modules.forEach { mod ->
            val modJson = JSONObject().apply {
                put("title", mod.title)
                put("subjectTag", mod.subjectTag)
                put("difficultyTier", mod.difficultyTier)
                put("sourceSummary", mod.sourceSummary)
                put("createdAt", mod.createdAt)
            }
            val secArray = JSONArray()
            sections[mod.id].orEmpty().forEach { sec ->
                val secJson = JSONObject().apply {
                    put("sectionOrder", sec.sectionOrder)
                    put("title", sec.title)
                    put("isCompleted", sec.isCompleted)
                    put("highYieldNotes", JSONArray(sec.highYieldNotesJson))
                    put("keyMechanismsOrTerms", JSONArray(sec.keyTermsJson))
                }
                val qArray = JSONArray()
                questions[sec.id].orEmpty().forEach { q ->
                    qArray.put(
                        JSONObject().apply {
                            put("vignettePrompt", q.vignettePrompt)
                            put("options", JSONArray(q.optionsJson))
                            put("correctOptionIndex", q.correctOptionIndex)
                            put("coreExplanation", q.coreExplanation)
                            put("distractorBreakdown", JSONArray(q.distractorBreakdownJson))
                            put("isFlagged", q.isFlagged)
                        }
                    )
                }
                secJson.put("questions", qArray)
                secArray.put(secJson)
            }
            modJson.put("sections", secArray)
            modulesArray.put(modJson)
        }
        root.put("modules", modulesArray)
        root.toString(2)
    }

    private fun computeLocalStats(
        modules: List<StudyModuleEntity>,
        sections: List<StudySectionEntity>,
        questions: List<QuestionEntity>,
        attempts: List<QuestionAttemptEntity>
    ): LocalStatsSnapshot {
        val totalDrilled = attempts.size
        val totalCorrect = attempts.count { it.isCorrect }
        val overallAccuracy = if (totalDrilled == 0) 0 else ((totalCorrect.toFloat() / totalDrilled) * 100).toInt()
        val streak = calculateDailyStreak(attempts.map { it.attemptedAt })
        val weakSpotCount = questions.count { it.lastAttemptCorrect == false || it.isFlagged }
        val flaggedCount = questions.count { it.isFlagged }
        val totalMinutes = (attempts.sumOf { it.timeSpentSeconds } / 60).coerceAtLeast(if (attempts.isNotEmpty()) 1 else 0)

        val moduleMap = modules.associateBy { it.id }
        val attemptsBySection = attempts.groupBy { it.sectionId }
        val questionsBySection = questions.groupBy { it.sectionId }

        val weakest = sections.mapNotNull { section ->
            val secAttempts = attemptsBySection[section.id].orEmpty()
            val secQuestions = questionsBySection[section.id].orEmpty()
            val missedOrFlagged = secQuestions.count { it.lastAttemptCorrect == false || it.isFlagged }
            if (secAttempts.isEmpty() && missedOrFlagged == 0) return@mapNotNull null

            val mod = moduleMap[section.moduleId]
            SectionWeakness(
                sectionId = section.id,
                moduleId = section.moduleId,
                sectionOrder = section.sectionOrder,
                sectionTitle = section.title,
                moduleTitle = mod?.title ?: "Module",
                subjectTag = mod?.subjectTag ?: "General",
                totalAttempts = secAttempts.size,
                correctAttempts = secAttempts.count { it.isCorrect },
                missedOrFlaggedCount = missedOrFlagged
            )
        }.sortedWith(
            compareBy<SectionWeakness> { it.accuracyPercent }
                .thenByDescending { it.missedOrFlaggedCount }
                .thenByDescending { it.totalAttempts }
        )

        return LocalStatsSnapshot(
            overallAccuracyPercent = overallAccuracy,
            totalQuestionsDrilled = totalDrilled,
            currentDailyStreak = streak,
            weakSpotCount = weakSpotCount,
            flaggedCount = flaggedCount,
            totalStudyMinutes = totalMinutes,
            weakestSections = weakest
        )
    }

    private fun calculateDailyStreak(timestamps: List<Long>): Int {
        if (timestamps.isEmpty()) return 0
        val uniqueDays = timestamps.map { toEpochDay(it) }.toSortedSet(compareByDescending { it })
        val today = toEpochDay(System.currentTimeMillis())
        val latest = uniqueDays.first()
        if (latest < today - 1) return 0

        var streak = 0
        var expectedDay = latest
        for (day in uniqueDays) {
            if (day == expectedDay) {
                streak++
                expectedDay--
            } else if (day < expectedDay) {
                break
            }
        }
        return streak
    }

    private fun toEpochDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
    }

    private fun StudySectionEntity.toDomain(questionCount: Int): StudySection = StudySection(
        id = id,
        moduleId = moduleId,
        sectionOrder = sectionOrder,
        title = title,
        highYieldNotes = JsonListCodec.decode(highYieldNotesJson),
        keyMechanismsOrTerms = JsonListCodec.decode(keyTermsJson),
        isCompleted = isCompleted,
        questionCount = questionCount
    )

    private fun QuestionEntity.toDomain(
        moduleTitle: String,
        sectionTitle: String
    ): QuizQuestion = QuizQuestion(
        id = id,
        moduleId = moduleId,
        sectionId = sectionId,
        sectionOrder = sectionOrder,
        sectionTitle = sectionTitle,
        moduleTitle = moduleTitle,
        questionOrder = questionOrder,
        vignettePrompt = vignettePrompt,
        options = JsonListCodec.decode(optionsJson),
        correctOptionIndex = correctOptionIndex,
        coreExplanation = coreExplanation,
        distractorBreakdown = JsonListCodec.decode(distractorBreakdownJson),
        isFlagged = isFlagged,
        lastAttemptCorrect = lastAttemptCorrect
    )
}
