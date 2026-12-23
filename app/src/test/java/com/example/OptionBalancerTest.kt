package com.example

import com.example.data.model.OptionBalancer
import com.example.data.model.ParsedQuestionPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OptionBalancerTest {

    @Test
    fun rebalance15BiasedQuestions_balancesEvenlyAndPreservesAnswerMapping() {
        // Simulate heavily B-biased LLM output: 11 B's, 3 C's, 1 A
        val biasedCorrectIndices = List(11) { 1 } + List(3) { 2 } + listOf(0)
        val input = biasedCorrectIndices.mapIndexed { idx, correctIdx ->
            val options = List(4) { opt ->
                val letter = ('A' + opt)
                if (opt == correctIdx) "$letter. CORRECT_TEXT_$idx" else "$letter. WRONG_${idx}_$opt"
            }
            val breakdown = List(4) { opt ->
                val letter = ('A' + opt)
                if (opt == correctIdx) "Option $letter: Correct mechanism $idx" else "$letter: Wrong reason ${idx}_$opt"
            }
            ParsedQuestionPayload(
                sectionOrder = (idx / 5) + 1,
                vignettePrompt = "Vignette $idx",
                options = options,
                correctOptionIndex = correctIdx,
                coreExplanation = "Core $idx",
                distractorBreakdown = breakdown
            )
        }

        val balanced = OptionBalancer.rebalanceParsedQuestions(input, Random(42))
        assertEquals(15, balanced.size)

        // 1. Check strict balance across A, B, C, D: max count - min count <= 1 (i.e. {4, 4, 4, 3})
        val counts = IntArray(4)
        balanced.forEach { q -> counts[q.correctOptionIndex]++ }
        val maxCount = counts.max()
        val minCount = counts.min()
        assertEquals(4, maxCount)
        assertEquals(3, minCount)

        // 2. Check no 3 consecutive identical letters
        for (i in 2 until balanced.size) {
            val triple = balanced[i].correctOptionIndex == balanced[i - 1].correctOptionIndex &&
                balanced[i].correctOptionIndex == balanced[i - 2].correctOptionIndex
            assertTrue("Found 3 consecutive identical answers at index $i", !triple)
        }

        // 3. Check every question's correctOptionIndex points to the exact right option & aligned breakdown
        balanced.forEachIndexed { idx, q ->
            assertEquals("CORRECT_TEXT_$idx", q.options[q.correctOptionIndex])
            assertEquals("Correct mechanism $idx", q.distractorBreakdown[q.correctOptionIndex])
            q.options.forEachIndexed { optIdx, text ->
                if (optIdx != q.correctOptionIndex) {
                    assertTrue(text.startsWith("WRONG_${idx}_"))
                    assertTrue(q.distractorBreakdown[optIdx].startsWith("Wrong reason ${idx}_"))
                }
            }
        }
    }
}
