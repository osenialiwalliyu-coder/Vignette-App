package com.example.data.ai

import android.util.Log
import com.example.data.model.DifficultyTier
import com.example.data.model.OptionBalancer
import com.example.data.model.ParsedModulePayload
import com.example.data.model.ParsedQuestionPayload
import com.example.data.model.ParsedSectionPayload
import com.example.data.pdf.PreparedPdfPayload
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiModuleParser"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class GenerationStep(val label: String) {
    READING_DOCUMENT("Reading document..."),
    STRUCTURING_SECTIONS("Structuring sequential sections..."),
    BUILDING_VIGNETTES("Building exam vignettes..."),
    SAVING_VAULT("Saving to offline vault...")
}

class GeminiModuleParser {

    private val moduleSchema: Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise, authoritative study module title"),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionOrder" to Schema.integer(description = "Strict 1-based sequential order matching the source material"),
                        "title" to Schema.string(description = "Clear heading for this section"),
                        "highYieldNotes" to Schema.array(
                            items = Schema.string(),
                            description = "3 to 6 concise, high-yield exam study bullet points extracted strictly in order"
                        ),
                        "keyMechanismsOrTerms" to Schema.array(
                            items = Schema.string(),
                            description = "3 to 6 essential mechanisms, pathways, formulas, or key terms"
                        )
                    )
                ),
                description = "Sequential study sections ordered strictly from beginning to end without skipping"
            ),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionOrder" to Schema.integer(description = "The 1-based sectionOrder this vignette tests"),
                        "vignettePrompt" to Schema.string(description = "Multi-step, applied scenario question stem testing second-order reasoning, cause-and-effect, or edge cases"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices corresponding to A, B, C, and D"
                        ),
                        "correctOptionIndex" to Schema.integer(description = "0-based index (0=A, 1=B, 2=C, 3=D) of the single best answer"),
                        "coreExplanation" to Schema.string(description = "Concise 2-3 sentence explanation of the core mechanism behind the right answer"),
                        "distractorBreakdown" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 concise 1-sentence explanations corresponding to options A, B, C, and D explaining why the correct choice fits and specifically why each wrong distractor is incorrect"
                        )
                    )
                ),
                description = "High-difficulty applied scenario MCQs mapped across the sequential sections"
            )
        )
    )

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = moduleSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun generateFromText(
        rawText: String,
        subjectTag: String,
        difficulty: DifficultyTier,
        questionCount: Int,
        onStepChanged: (GenerationStep) -> Unit
    ): ParsedModulePayload = withContext(Dispatchers.IO) {
        onStepChanged(GenerationStep.READING_DOCUMENT)
        val trimmedText = rawText.trim().take(60_000)
        val promptContent = content {
            text(
                buildPromptInstructions(
                    subjectTag = subjectTag,
                    difficulty = difficulty,
                    questionCount = questionCount,
                    pageRangeDirective = null
                )
            )
            text("\n--- SOURCE STUDY MATERIAL (PARSE SEQUENTIALLY FROM START TO END) ---\n$trimmedText")
        }
        streamAndParse(promptContent, onStepChanged)
    }

    suspend fun generateFromPdf(
        payload: PreparedPdfPayload,
        subjectTag: String,
        difficulty: DifficultyTier,
        questionCount: Int,
        onStepChanged: (GenerationStep) -> Unit
    ): ParsedModulePayload = withContext(Dispatchers.IO) {
        onStepChanged(GenerationStep.READING_DOCUMENT)
        val promptContent = when (payload) {
            is PreparedPdfPayload.RawPdfBytes -> {
                val rangeNote = if (payload.startPage == 1 && payload.endPage == payload.totalPages) {
                    "Parse the entire PDF (${payload.totalPages} pages) strictly from page 1 to page ${payload.totalPages}."
                } else {
                    "Focus strictly on pages ${payload.startPage} through ${payload.endPage} of this ${payload.totalPages}-page PDF, in strict sequential order from page ${payload.startPage} to page ${payload.endPage}."
                }
                content {
                    text(
                        buildPromptInstructions(
                            subjectTag = subjectTag,
                            difficulty = difficulty,
                            questionCount = questionCount,
                            pageRangeDirective = rangeNote
                        )
                    )
                    inlineData(payload.bytes, "application/pdf")
                }
            }

            is PreparedPdfPayload.RenderedPageBitmaps -> {
                val rangeNote =
                    "The attached images are sequential pages ${payload.startPage} through ${payload.endPage} of \"${payload.displayName}\". Parse them strictly in order from first image to last."
                content {
                    text(
                        buildPromptInstructions(
                            subjectTag = subjectTag,
                            difficulty = difficulty,
                            questionCount = questionCount,
                            pageRangeDirective = rangeNote
                        )
                    )
                    payload.pages.forEach { bitmap ->
                        image(bitmap)
                    }
                }
            }
        }
        try {
            streamAndParse(promptContent, onStepChanged)
        } finally {
            if (payload is PreparedPdfPayload.RenderedPageBitmaps) {
                payload.pages.forEach { bmp ->
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
        }
    }

    private suspend fun streamAndParse(
        promptContent: Content,
        onStepChanged: (GenerationStep) -> Unit
    ): ParsedModulePayload {
        val rawJson = runWithFallback { model ->
            onStepChanged(GenerationStep.STRUCTURING_SECTIONS)
            val buffer = StringBuilder()
            var switchedToVignettes = false

            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    if (!switchedToVignettes && buffer.contains("\"questions\"")) {
                        switchedToVignettes = true
                        onStepChanged(GenerationStep.BUILDING_VIGNETTES)
                    }
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        onStepChanged(GenerationStep.BUILDING_VIGNETTES)
        return parseStrictJson(rawJson)
    }

    private fun buildPromptInstructions(
        subjectTag: String,
        difficulty: DifficultyTier,
        questionCount: Int,
        pageRangeDirective: String?
    ): String {
        val rangeLine = pageRangeDirective?.let { "- Scope: $it\n" } ?: ""
        return """
            You are an elite academic and board-exam educator designing a structured offline study module for the subject "$subjectTag".
            
            STRICT RULES:
            $rangeLine- Sequential Fidelity: Break the source material into logical, ordered sequential sections (sectionOrder = 1, 2, 3, ... from beginning to end without skipping topics or reordering).
            - High-Yield Notes: For each section, write 3 to 5 crisp, dense, exam-focused bullet points and 3 to 5 keyMechanismsOrTerms.
            - Scenario-Based Questions: Generate exactly $questionCount multiple-choice questions distributed sequentially across all sections.
            - Difficulty Tier (${difficulty.displayName}): ${difficulty.promptDirective}
            - Avoid trivial definition or "what is X?" recall questions. Test second-order reasoning, multi-step cause-and-effect, predictions, and subtle edge cases grounded strictly in the source material.
            - Options & Breakdown: Every question MUST have exactly 4 options, a valid 0-based correctOptionIndex (0..3), a crisp 2-3 sentence coreExplanation, and a 4-item distractorBreakdown array (1 concise sentence per option explaining why the correct answer holds and specifically why each wrong option is incorrect).
            - Balanced & Letter-Free Options: Distribute correct answers evenly across indices 0, 1, 2, and 3. Do NOT prefix options or distractorBreakdown items with letters ("A.", "Option B:", etc.) and do NOT mention option letters inside coreExplanation or distractorBreakdown—refer to concepts directly.
            - Conciseness Budget: Keep every field crisp and focused so the complete JSON finishes cleanly without truncation.
        """.trimIndent()
    }

    private fun parseStrictJson(rawJson: String): ParsedModulePayload {
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            Log.e(TAG, "JSON parsing failed", e)
            throw IllegalStateException(
                "Received incomplete structured output from Gemini. Try reducing the question count or narrowing the page range, then retry."
            )
        }

        val title = root.optString("title").trim().ifBlank { "Untitled Study Module" }
        val sectionsArray = root.optJSONArray("sections")
            ?: throw IllegalStateException("Generated response is missing study sections. Please retry.")

        val sections = mutableListOf<ParsedSectionPayload>()
        for (i in 0 until sectionsArray.length()) {
            val sObj = sectionsArray.optJSONObject(i) ?: continue
            val order = sObj.optInt("sectionOrder", i + 1)
            val sTitle = sObj.optString("title").trim().ifBlank { "Section ${i + 1}" }
            val notesJson = sObj.optJSONArray("highYieldNotes")
            val notes = mutableListOf<String>()
            if (notesJson != null) {
                for (j in 0 until notesJson.length()) {
                    val note = notesJson.optString(j).trim()
                    if (note.isNotBlank()) notes.add(note)
                }
            }
            val termsJson = sObj.optJSONArray("keyMechanismsOrTerms")
            val terms = mutableListOf<String>()
            if (termsJson != null) {
                for (j in 0 until termsJson.length()) {
                    val term = termsJson.optString(j).trim()
                    if (term.isNotBlank()) terms.add(term)
                }
            }
            sections.add(
                ParsedSectionPayload(
                    sectionOrder = order,
                    title = sTitle,
                    highYieldNotes = notes.ifEmpty { listOf("Review source material for this section.") },
                    keyMechanismsOrTerms = terms
                )
            )
        }

        if (sections.isEmpty()) {
            throw IllegalStateException("No sequential sections could be parsed from the source material.")
        }

        val questionsArray = root.optJSONArray("questions")
        val questions = mutableListOf<ParsedQuestionPayload>()
        if (questionsArray != null) {
            for (i in 0 until questionsArray.length()) {
                val qObj = questionsArray.optJSONObject(i) ?: continue
                val sectionOrder = qObj.optInt("sectionOrder", 1)
                val prompt = qObj.optString("vignettePrompt").trim()
                if (prompt.isBlank()) continue

                val optionsArr = qObj.optJSONArray("options")
                val options = mutableListOf<String>()
                if (optionsArr != null) {
                    for (j in 0 until optionsArr.length()) {
                        options.add(optionsArr.optString(j).trim())
                    }
                }
                if (options.size < 2) continue

                val breakdownArr = qObj.optJSONArray("distractorBreakdown")
                val breakdown = mutableListOf<String>()
                if (breakdownArr != null) {
                    for (j in 0 until breakdownArr.length()) {
                        breakdown.add(breakdownArr.optString(j).trim())
                    }
                }

                val correctIndex = qObj.optInt("correctOptionIndex", 0).coerceIn(0, options.size - 1)
                val coreExplanation = qObj.optString("coreExplanation").trim()
                    .ifBlank { "Refer to the high-yield section notes for the underlying mechanism." }

                questions.add(
                    ParsedQuestionPayload(
                        sectionOrder = sectionOrder,
                        vignettePrompt = prompt,
                        options = options,
                        correctOptionIndex = correctIndex,
                        coreExplanation = coreExplanation,
                        distractorBreakdown = breakdown
                    )
                )
            }
        }

        if (questions.isEmpty()) {
            throw IllegalStateException("No valid scenario questions were generated. Please retry.")
        }

        val balancedQuestions = OptionBalancer.rebalanceParsedQuestions(questions)

        return ParsedModulePayload(
            title = title,
            sections = sections.sortedBy { it.sectionOrder },
            questions = balancedQuestions
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
