package com.example.data.model

import kotlin.random.Random

object OptionBalancer {

    private val LEADING_OPTION_PREFIX_REGEX =
        Regex("^\\s*(?:Option\\s+)?\\(?([A-Da-d])\\)?\\s*[\\.:\\)\\-–—]\\s*")

    fun stripLeadingLetterPrefix(text: String): String {
        return text.trim().replaceFirst(LEADING_OPTION_PREFIX_REGEX, "").trim()
    }

    /**
     * Generates a randomized sequence of target answer indices (0..optionCount-1)
     * whose frequency counts differ by at most 1 (e.g., for 15 questions across 4 options:
     * counts are strictly {4, 4, 4, 3}) and avoids 3 consecutive identical letters.
     */
    fun generateBalancedTargetIndices(
        count: Int,
        optionCount: Int = 4,
        random: Random = Random.Default
    ): List<Int> {
        if (count <= 0) return emptyList()
        if (optionCount <= 1) return List(count) { 0 }

        val fullBlocks = count / optionCount
        val remainder = count % optionCount

        val pool = MutableList(fullBlocks * optionCount) { idx -> idx % optionCount }
        if (remainder > 0) {
            pool.addAll((0 until optionCount).shuffled(random).take(remainder))
        }
        pool.shuffle(random)

        // Break up any runs of 3+ identical letters while preserving exact counts
        for (i in 2 until pool.size) {
            if (pool[i] == pool[i - 1] && pool[i] == pool[i - 2]) {
                val swapIdx = (i + 1 until pool.size).firstOrNull { j ->
                    pool[j] != pool[i]
                } ?: (0 until i - 1).firstOrNull { j ->
                    pool[j] != pool[i] &&
                        (j < 2 || !(pool[j - 1] == pool[i] && pool[j - 2] == pool[i])) &&
                        (j + 2 >= pool.size || !(pool[j + 1] == pool[i] && pool[j + 2] == pool[i]))
                }
                if (swapIdx != null) {
                    val tmp = pool[i]
                    pool[i] = pool[swapIdx]
                    pool[swapIdx] = tmp
                }
            }
        }
        return pool
    }

    fun rebalanceParsedQuestions(
        questions: List<ParsedQuestionPayload>,
        random: Random = Random.Default
    ): List<ParsedQuestionPayload> {
        if (questions.isEmpty()) return emptyList()
        val targets = generateBalancedTargetIndices(questions.size, optionCount = 4, random = random)

        return questions.mapIndexed { idx, q ->
            val n = q.options.size
            if (n < 2) return@mapIndexed q

            val safeCorrect = q.correctOptionIndex.coerceIn(0, n - 1)
            val targetSlot = targets[idx].coerceIn(0, n - 1)

            val permutation = buildOptionPermutation(
                optionCount = n,
                originalCorrectIndex = safeCorrect,
                targetCorrectIndex = targetSlot,
                random = random
            )

            val newOptions = permutation.map { origIdx ->
                stripLeadingLetterPrefix(q.options[origIdx])
            }
            val newBreakdown = if (q.distractorBreakdown.size == n) {
                permutation.map { origIdx ->
                    stripLeadingLetterPrefix(q.distractorBreakdown[origIdx])
                }
            } else {
                q.distractorBreakdown.map { stripLeadingLetterPrefix(it) }
            }

            q.copy(
                options = newOptions,
                correctOptionIndex = targetSlot,
                distractorBreakdown = newBreakdown
            )
        }
    }

    fun rebalanceQuizQuestions(
        questions: List<QuizQuestion>,
        random: Random = Random.Default
    ): List<QuizQuestion> {
        if (questions.isEmpty()) return emptyList()
        val targets = generateBalancedTargetIndices(questions.size, optionCount = 4, random = random)

        return questions.mapIndexed { idx, q ->
            val n = q.options.size
            if (n < 2) return@mapIndexed q

            val safeCorrect = q.correctOptionIndex.coerceIn(0, n - 1)
            val targetSlot = targets[idx].coerceIn(0, n - 1)

            val permutation = buildOptionPermutation(
                optionCount = n,
                originalCorrectIndex = safeCorrect,
                targetCorrectIndex = targetSlot,
                random = random
            )

            val newOptions = permutation.map { origIdx ->
                stripLeadingLetterPrefix(q.options[origIdx])
            }
            val newBreakdown = if (q.distractorBreakdown.size == n) {
                permutation.map { origIdx ->
                    stripLeadingLetterPrefix(q.distractorBreakdown[origIdx])
                }
            } else {
                q.distractorBreakdown.map { stripLeadingLetterPrefix(it) }
            }

            q.copy(
                options = newOptions,
                correctOptionIndex = targetSlot,
                distractorBreakdown = newBreakdown
            )
        }
    }

    private fun buildOptionPermutation(
        optionCount: Int,
        originalCorrectIndex: Int,
        targetCorrectIndex: Int,
        random: Random
    ): List<Int> {
        val distractors = (0 until optionCount)
            .filter { it != originalCorrectIndex }
            .shuffled(random)
            .iterator()

        return List(optionCount) { slot ->
            if (slot == targetCorrectIndex) originalCorrectIndex else distractors.next()
        }
    }
}
