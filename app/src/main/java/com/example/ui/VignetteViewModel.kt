package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiModuleParser
import com.example.data.ai.GenerationStep
import com.example.data.db.VignetteDatabase
import com.example.data.model.DifficultyTier
import com.example.data.model.DrillMode
import com.example.data.model.FontScalePreference
import com.example.data.model.LocalStatsSnapshot
import com.example.data.model.ModuleSummary
import com.example.data.model.OptionBalancer
import com.example.data.model.PdfMetadata
import com.example.data.model.QuizQuestion
import com.example.data.model.StudySection
import com.example.data.model.ThemePreference
import com.example.data.model.UserPreferences
import com.example.data.network.NetworkMonitor
import com.example.data.pdf.PdfDocumentHelper
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.VignetteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "VignetteViewModel"

enum class ImportSourceMode { PDF, TEXT }

sealed interface ImportGenerationState {
    data object Idle : ImportGenerationState
    data class Generating(val currentStep: GenerationStep) : ImportGenerationState
    data class Success(val moduleId: Long) : ImportGenerationState
    data class Error(val message: String) : ImportGenerationState
}

data class ImportFormState(
    val sourceMode: ImportSourceMode = ImportSourceMode.PDF,
    val selectedPdf: PdfMetadata? = null,
    val isInspectingPdf: Boolean = false,
    val pdfInspectError: String? = null,
    val useAllPages: Boolean = true,
    val startPageInput: String = "1",
    val endPageInput: String = "15",
    val pastedText: String = "",
    val subjectTag: String = "Medicine",
    val difficulty: DifficultyTier = DifficultyTier.APPLIED_SCENARIO,
    val questionCount: Int = 10,
    val generationState: ImportGenerationState = ImportGenerationState.Idle
)

data class DrillSessionState(
    val isActive: Boolean = false,
    val sessionTitle: String = "",
    val mode: DrillMode = DrillMode.TUTOR,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Long, Int> = emptyMap(),
    val lockedQuestions: Set<Long> = emptySet(),
    val eliminatedOptions: Map<Long, Set<Int>> = emptyMap(),
    val elapsedSessionSeconds: Int = 0,
    val questionStartSecond: Int = 0,
    val timePerQuestionSeconds: Map<Long, Int> = emptyMap(),
    val isCompleted: Boolean = false
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)

    val correctCount: Int
        get() = questions.count { q -> selectedAnswers[q.id] == q.correctOptionIndex }
}

class VignetteViewModel(
    private val repository: VignetteRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.observeIsOnline()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val userPreferences: StateFlow<UserPreferences> = repository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val modules: StateFlow<List<ModuleSummary>> = repository.moduleSummaries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val sectionsByModule: StateFlow<Map<Long, List<StudySection>>> = repository.allSectionsMap
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val allQuestions: StateFlow<List<QuizQuestion>> = repository.allQuestions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val localStats: StateFlow<LocalStatsSnapshot> = repository.localStats
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LocalStatsSnapshot()
        )

    private val _importForm = MutableStateFlow(ImportFormState())
    val importForm: StateFlow<ImportFormState> = _importForm.asStateFlow()

    private val _preferredDrillMode = MutableStateFlow(DrillMode.TUTOR)
    val preferredDrillMode: StateFlow<DrillMode> = _preferredDrillMode.asStateFlow()

    private val _drillState = MutableStateFlow(DrillSessionState())
    val drillState: StateFlow<DrillSessionState> = _drillState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSampleSeededIfFirstLaunch()
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    // --- Preferences & Vault Settings ---

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    fun setFontScale(scale: FontScalePreference) {
        viewModelScope.launch { repository.setFontScale(scale) }
    }

    fun deleteModule(moduleId: Long) {
        viewModelScope.launch {
            repository.deleteModule(moduleId)
            _snackbarMessage.value = "Module removed from local vault."
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            _snackbarMessage.value = "All local modules and analytics cleared."
        }
    }

    fun restoreSampleModule() {
        viewModelScope.launch {
            repository.restoreSampleModule()
            _snackbarMessage.value = "Sample offline module restored."
        }
    }

    suspend fun buildExportJson(): String = repository.exportLocalVaultAsJson()

    // --- Sequential Reader Actions ---

    fun toggleSectionCompleted(section: StudySection) {
        viewModelScope.launch {
            repository.toggleSectionCompleted(section.id, !section.isCompleted)
        }
    }

    // --- Import & Generate Sheet Actions ---

    fun updateImportSourceMode(mode: ImportSourceMode) {
        _importForm.update { it.copy(sourceMode = mode, generationState = ImportGenerationState.Idle) }
    }

    fun onPdfSelected(uri: Uri) {
        viewModelScope.launch {
            _importForm.update {
                it.copy(
                    isInspectingPdf = true,
                    pdfInspectError = null,
                    generationState = ImportGenerationState.Idle
                )
            }
            val result = repository.inspectPdf(uri)
            result.onSuccess { meta ->
                val defaultEnd = minOf(15, meta.pageCount)
                _importForm.update {
                    it.copy(
                        selectedPdf = meta,
                        isInspectingPdf = false,
                        pdfInspectError = null,
                        useAllPages = meta.pageCount <= 15,
                        startPageInput = "1",
                        endPageInput = defaultEnd.toString()
                    )
                }
            }.onFailure { err ->
                _importForm.update {
                    it.copy(
                        isInspectingPdf = false,
                        pdfInspectError = err.localizedMessage ?: "Unable to read the selected PDF."
                    )
                }
            }
        }
    }

    fun updateUseAllPages(useAll: Boolean) {
        _importForm.update { it.copy(useAllPages = useAll) }
    }

    fun updatePageRange(start: String, end: String) {
        _importForm.update {
            it.copy(
                startPageInput = start.filter { ch -> ch.isDigit() }.take(4),
                endPageInput = end.filter { ch -> ch.isDigit() }.take(4)
            )
        }
    }

    fun updatePastedText(text: String) {
        _importForm.update { it.copy(pastedText = text) }
    }

    fun updateSubjectTag(tag: String) {
        _importForm.update { it.copy(subjectTag = tag) }
    }

    fun updateDifficulty(tier: DifficultyTier) {
        _importForm.update { it.copy(difficulty = tier) }
    }

    fun updateQuestionCount(count: Int) {
        _importForm.update { it.copy(questionCount = count.coerceIn(5, 30)) }
    }

    fun resetImportGenerationState() {
        _importForm.update { it.copy(generationState = ImportGenerationState.Idle) }
    }

    fun startModuleGeneration(onSuccessModuleCreated: (Long) -> Unit) {
        if (!isOnline.value) {
            _importForm.update {
                it.copy(
                    generationState = ImportGenerationState.Error(
                        "You are currently offline. Reconnect to generate new modules with Gemini."
                    )
                )
            }
            return
        }

        val form = _importForm.value
        val cleanSubject = form.subjectTag.trim().ifBlank { "General Study" }

        viewModelScope.launch {
            _importForm.update {
                it.copy(generationState = ImportGenerationState.Generating(GenerationStep.READING_DOCUMENT))
            }
            try {
                val moduleId = when (form.sourceMode) {
                    ImportSourceMode.TEXT -> {
                        if (form.pastedText.trim().length < 40) {
                            throw IllegalArgumentException("Please paste at least a short paragraph of study notes (40+ characters).")
                        }
                        repository.generateModuleFromText(
                            rawText = form.pastedText,
                            subjectTag = cleanSubject,
                            difficulty = form.difficulty,
                            questionCount = form.questionCount,
                            onStepChanged = { step ->
                                _importForm.update {
                                    it.copy(generationState = ImportGenerationState.Generating(step))
                                }
                            }
                        )
                    }

                    ImportSourceMode.PDF -> {
                        val pdfMeta = form.selectedPdf
                            ?: throw IllegalArgumentException("Please select a PDF document first.")
                        val startPage = if (form.useAllPages) 1 else {
                            (form.startPageInput.toIntOrNull() ?: 1).coerceIn(1, pdfMeta.pageCount)
                        }
                        val endPage = if (form.useAllPages) pdfMeta.pageCount else {
                            (form.endPageInput.toIntOrNull() ?: pdfMeta.pageCount).coerceIn(startPage, pdfMeta.pageCount)
                        }
                        repository.generateModuleFromPdf(
                            uri = Uri.parse(pdfMeta.uriString),
                            metadata = pdfMeta,
                            startPage = startPage,
                            endPage = endPage,
                            subjectTag = cleanSubject,
                            difficulty = form.difficulty,
                            questionCount = form.questionCount,
                            onStepChanged = { step ->
                                _importForm.update {
                                    it.copy(generationState = ImportGenerationState.Generating(step))
                                }
                            }
                        )
                    }
                }

                _importForm.value = ImportFormState(
                    subjectTag = cleanSubject,
                    difficulty = form.difficulty,
                    questionCount = form.questionCount,
                    generationState = ImportGenerationState.Success(moduleId)
                )
                _snackbarMessage.value = "Module saved to offline vault."
                onSuccessModuleCreated(moduleId)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini generation timed out", e)
                _importForm.update {
                    it.copy(
                        generationState = ImportGenerationState.Error(
                            "Generation timed out. Try a narrower page range or fewer questions, then tap Retry."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Module generation failed", e)
                _importForm.update {
                    it.copy(
                        generationState = ImportGenerationState.Error(
                            e.localizedMessage ?: "Failed to parse notes with Gemini. Please retry."
                        )
                    )
                }
            }
        }
    }

    // --- Drill Engine Actions ---

    fun setPreferredDrillMode(mode: DrillMode) {
        _preferredDrillMode.value = mode
    }

    fun startSectionDrill(
        moduleId: Long,
        sectionId: Long,
        title: String,
        mode: DrillMode = _preferredDrillMode.value,
        onLaunched: () -> Unit
    ) {
        viewModelScope.launch {
            val pool = allQuestions.value.ifEmpty { repository.getAllQuestionsOnce() }
            val qs = pool.filter { it.moduleId == moduleId && it.sectionId == sectionId }
            if (launchDrillSession(qs, title, mode)) {
                onLaunched()
            }
        }
    }

    fun startModuleDrill(
        moduleId: Long,
        title: String,
        mode: DrillMode = _preferredDrillMode.value,
        onLaunched: () -> Unit
    ) {
        viewModelScope.launch {
            val pool = allQuestions.value.ifEmpty { repository.getAllQuestionsOnce() }
            val qs = pool.filter { it.moduleId == moduleId }
            if (launchDrillSession(qs, title, mode)) {
                onLaunched()
            }
        }
    }

    fun startWeakSpotsDrill(
        sectionIdFilter: Long? = null,
        mode: DrillMode = _preferredDrillMode.value,
        onLaunched: () -> Unit
    ) {
        viewModelScope.launch {
            val pool = allQuestions.value.ifEmpty { repository.getAllQuestionsOnce() }
            val base = pool.filter { q ->
                val isWeak = q.lastAttemptCorrect == false || q.isFlagged
                isWeak && (sectionIdFilter == null || q.sectionId == sectionIdFilter)
            }
            val title = if (sectionIdFilter != null) "Section Weak Spots" else "Weak Spots Drill"
            if (launchDrillSession(base, title, mode)) {
                onLaunched()
            }
        }
    }

    private fun launchDrillSession(
        questions: List<QuizQuestion>,
        title: String,
        mode: DrillMode
    ): Boolean {
        if (questions.isEmpty()) {
            _snackbarMessage.value = "No questions available for this drill yet."
            return false
        }
        stopTimer()
        val balancedQuestions = OptionBalancer.rebalanceQuizQuestions(questions)
        _drillState.value = DrillSessionState(
            isActive = true,
            sessionTitle = title,
            mode = mode,
            questions = balancedQuestions,
            currentIndex = 0,
            elapsedSessionSeconds = 0,
            questionStartSecond = 0,
            isCompleted = false
        )
        startTimer()
        return true
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _drillState.update { state ->
                    if (state.isActive && !state.isCompleted) {
                        state.copy(elapsedSessionSeconds = state.elapsedSessionSeconds + 1)
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun toggleOptionStrikethrough(questionId: Long, optionIndex: Int) {
        _drillState.update { state ->
            if (questionId in state.lockedQuestions) return@update state
            val currentSet = state.eliminatedOptions[questionId].orEmpty()
            val updatedSet = if (optionIndex in currentSet) currentSet - optionIndex else currentSet + optionIndex
            state.copy(eliminatedOptions = state.eliminatedOptions + (questionId to updatedSet))
        }
    }

    fun selectAnswerOption(question: QuizQuestion, optionIndex: Int) {
        val state = _drillState.value
        if (!state.isActive || state.isCompleted) return

        // In Tutor Mode, once locked, cannot change answer
        if (state.mode == DrillMode.TUTOR && question.id in state.lockedQuestions) return

        val spentSeconds = (state.elapsedSessionSeconds - state.questionStartSecond).coerceAtLeast(1)

        if (state.mode == DrillMode.TUTOR) {
            _drillState.update { s ->
                s.copy(
                    selectedAnswers = s.selectedAnswers + (question.id to optionIndex),
                    lockedQuestions = s.lockedQuestions + question.id,
                    timePerQuestionSeconds = s.timePerQuestionSeconds + (question.id to spentSeconds)
                )
            }
            viewModelScope.launch {
                repository.recordQuestionAttempt(
                    question = question,
                    selectedOptionIndex = optionIndex,
                    timeSpentSeconds = spentSeconds,
                    drillMode = DrillMode.TUTOR
                )
            }
        } else {
            // In Exam Mode, user can switch selection until moving on / finishing
            _drillState.update { s ->
                s.copy(
                    selectedAnswers = s.selectedAnswers + (question.id to optionIndex),
                    timePerQuestionSeconds = s.timePerQuestionSeconds + (question.id to spentSeconds)
                )
            }
        }
    }

    fun toggleFlagCurrentQuestion(question: QuizQuestion) {
        val newFlag = !question.isFlagged
        _drillState.update { state ->
            state.copy(
                questions = state.questions.map { q ->
                    if (q.id == question.id) q.copy(isFlagged = newFlag) else q
                }
            )
        }
        viewModelScope.launch {
            repository.toggleQuestionFlagged(question.id, newFlag)
        }
    }

    fun advanceToNextQuestion() {
        val state = _drillState.value
        if (!state.isActive || state.isCompleted) return

        val currentQ = state.currentQuestion
        if (state.mode == DrillMode.EXAM && currentQ != null) {
            val spent = (state.elapsedSessionSeconds - state.questionStartSecond).coerceAtLeast(1)
            val prevAccumulated = state.timePerQuestionSeconds[currentQ.id] ?: 0
            _drillState.update {
                it.copy(
                    timePerQuestionSeconds = it.timePerQuestionSeconds + (currentQ.id to maxOf(prevAccumulated, spent))
                )
            }
        }

        if (state.currentIndex < state.questions.lastIndex) {
            _drillState.update { s ->
                s.copy(
                    currentIndex = s.currentIndex + 1,
                    questionStartSecond = s.elapsedSessionSeconds
                )
            }
        } else {
            finishDrillSession()
        }
    }

    fun finishDrillSession() {
        val state = _drillState.value
        if (!state.isActive || state.isCompleted) return

        stopTimer()

        if (state.mode == DrillMode.EXAM) {
            // Persist all answered exam attempts locally to Room
            viewModelScope.launch {
                state.questions.forEach { q ->
                    val chosen = state.selectedAnswers[q.id]
                    if (chosen != null) {
                        val timeSpent = state.timePerQuestionSeconds[q.id]
                            ?: (state.elapsedSessionSeconds / state.questions.size.coerceAtLeast(1)).coerceAtLeast(1)
                        repository.recordQuestionAttempt(
                            question = q,
                            selectedOptionIndex = chosen,
                            timeSpentSeconds = timeSpent,
                            drillMode = DrillMode.EXAM
                        )
                    }
                }
            }
        }

        _drillState.update { it.copy(isCompleted = true) }
    }

    fun closeDrillSession() {
        stopTimer()
        _drillState.value = DrillSessionState()
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}

class VignetteViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContext = context.applicationContext
        val database = VignetteDatabase.getInstance(appContext)
        val prefs = UserPreferencesRepository(appContext)
        val pdfHelper = PdfDocumentHelper(appContext)
        val parser = GeminiModuleParser()
        val repository = VignetteRepository(
            dao = database.vignetteDao(),
            prefsRepo = prefs,
            pdfHelper = pdfHelper,
            geminiParser = parser
        )
        val networkMonitor = NetworkMonitor(appContext)
        return VignetteViewModel(repository, networkMonitor) as T
    }
}
