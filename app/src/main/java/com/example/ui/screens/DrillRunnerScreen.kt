package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DrillMode
import com.example.data.model.QuizQuestion
import com.example.ui.DrillSessionState
import com.example.ui.components.EditorialTagPill
import com.example.ui.theme.LocalVignetteColors

private val OPTION_LETTERS = listOf("A", "B", "C", "D")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DrillRunnerScreen(
    state: DrillSessionState,
    onSelectOption: (QuizQuestion, Int) -> Unit,
    onToggleStrikethrough: (Long, Int) -> Unit,
    onToggleFlag: (QuizQuestion) -> Unit,
    onNextOrFinish: () -> Unit,
    onExitDrill: () -> Unit
) {
    BackHandler { onExitDrill() }

    if (state.isCompleted) {
        DrillSummaryScreen(
            state = state,
            onDone = onExitDrill
        )
        return
    }

    val question = state.currentQuestion ?: run {
        onExitDrill()
        return
    }

    val ext = LocalVignetteColors.current
    val haptic = LocalHapticFeedback.current
    val selectedOption = state.selectedAnswers[question.id]
    val isLocked = question.id in state.lockedQuestions
    val eliminatedSet = state.eliminatedOptions[question.id].orEmpty()
    val showFeedbackNow = state.mode == DrillMode.TUTOR && isLocked
    val isLastQuestion = state.currentIndex == state.questions.lastIndex
    val progress = (state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onExitDrill,
                            modifier = Modifier.testTag("drill_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_drill)
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${state.currentIndex + 1} / ${state.questions.size}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            EditorialTagPill(
                                text = if (state.mode == DrillMode.EXAM) formatClock(state.elapsedSessionSeconds) else "Tutor",
                                containerColor = if (state.mode == DrillMode.EXAM) ext.emeraldSurface else MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = if (state.mode == DrillMode.EXAM) ext.onEmeraldSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { onToggleFlag(question) },
                            modifier = Modifier.testTag("drill_flag_button")
                        ) {
                            Icon(
                                imageVector = if (question.isFlagged) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.cd_flag_question),
                                tint = if (question.isFlagged) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = ext.emerald,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    drawStopIndicator = {}
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val canProceed = selectedOption != null
                    Button(
                        onClick = onNextOrFinish,
                        enabled = canProceed,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .height(54.dp)
                            .testTag("drill_next_button")
                    ) {
                        Text(
                            text = if (isLastQuestion) stringResource(R.string.drill_finish_session)
                            else stringResource(R.string.drill_next_question),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Context Tag
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialTagPill(
                        text = "SECTION ${question.sectionOrder}",
                        containerColor = ext.emeraldSurface,
                        contentColor = ext.onEmeraldSurface
                    )
                    if (question.isFlagged) {
                        EditorialTagPill(
                            text = "FLAGGED",
                            containerColor = ext.amberSurface,
                            contentColor = ext.onAmberSurface
                        )
                    }
                }

                // Vignette Stem
                Text(
                    text = question.vignettePrompt,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("drill_vignette_prompt")
                )

                // Strike-through helper hint
                if (!showFeedbackNow) {
                    Text(
                        text = stringResource(R.string.drill_strike_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                }

                // Answer Options (A-D) with Long-Press Strike-Through
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    question.options.forEachIndexed { idx, optionText ->
                        val letter = OPTION_LETTERS.getOrElse(idx) { "${idx + 1}" }
                        val isSelected = selectedOption == idx
                        val isCorrectOption = idx == question.correctOptionIndex
                        val isEliminated = idx in eliminatedSet

                        val containerColor = when {
                            showFeedbackNow && isCorrectOption -> ext.emeraldSurface
                            showFeedbackNow && isSelected && !isCorrectOption -> ext.crimsonSurface
                            !showFeedbackNow && isSelected -> ext.emeraldSurface
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }

                        val borderColor = when {
                            showFeedbackNow && isCorrectOption -> ext.emerald
                            showFeedbackNow && isSelected && !isCorrectOption -> ext.crimson
                            !showFeedbackNow && isSelected -> ext.emerald
                            else -> ext.subtleBorder
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = containerColor,
                            border = BorderStroke(if (isSelected || (showFeedbackNow && isCorrectOption)) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .combinedClickable(
                                    enabled = !showFeedbackNow,
                                    onClick = { onSelectOption(question, idx) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleStrikethrough(question.id, idx)
                                    }
                                )
                                .testTag("drill_option_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                showFeedbackNow && isCorrectOption -> ext.emerald
                                                showFeedbackNow && isSelected && !isCorrectOption -> ext.crimson
                                                !showFeedbackNow && isSelected -> ext.emerald
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected || (showFeedbackNow && isCorrectOption)) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }

                                Text(
                                    text = optionText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (isEliminated && !showFeedbackNow) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (isEliminated && !showFeedbackNow) {
                                        ext.mutedText.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                if (showFeedbackNow && isCorrectOption) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Correct option",
                                        tint = ext.emerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else if (showFeedbackNow && isSelected && !isCorrectOption) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cancel,
                                        contentDescription = "Incorrect choice",
                                        tint = ext.crimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Tutor Mode Immediate Explanation + Distractor Breakdown
                AnimatedVisibility(visible = showFeedbackNow) {
                    ExplanationBreakdownCard(question = question)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ExplanationBreakdownCard(question: QuizQuestion) {
    val ext = LocalVignetteColors.current

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, ext.subtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explanation_breakdown_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.drill_core_explanation).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = ext.emerald,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = question.coreExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (question.distractorBreakdown.isNotEmpty()) {
                HorizontalDivider(color = ext.subtleBorder)
                Text(
                    text = stringResource(R.string.drill_distractor_breakdown).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText
                )
                question.distractorBreakdown.forEachIndexed { idx, explanation ->
                    val letter = OPTION_LETTERS.getOrElse(idx) { "${idx + 1}" }
                    val isRight = idx == question.correctOptionIndex
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "$letter:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isRight) ext.emerald else ext.crimson
                        )
                        Text(
                            text = explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DrillSummaryScreen(
    state: DrillSessionState,
    onDone: () -> Unit
) {
    val ext = LocalVignetteColors.current
    val total = state.questions.size.coerceAtLeast(1)
    val correct = state.correctCount
    val accuracy = (correct * 100) / total

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Session Review", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(onClick = onDone, modifier = Modifier.testTag("summary_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close review")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.subtleBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onDone,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .height(52.dp)
                            .testTag("summary_done_button")
                    ) {
                        Text("Back to Vault")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.emeraldSurface,
                    border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${state.mode.label.uppercase()} COMPLETE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.onEmeraldSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "$accuracy%",
                                style = MaterialTheme.typography.displaySmall,
                                color = ext.emerald
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$correct / $total correct",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ext.onEmeraldSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Timer,
                                        contentDescription = null,
                                        tint = ext.onEmeraldSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = formatClock(state.elapsedSessionSeconds),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.onEmeraldSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "QUESTION BREAKDOWN",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText
                )
            }

            itemsIndexed(state.questions, key = { _, q -> q.id }) { index, q ->
                val chosen = state.selectedAnswers[q.id]
                val isCorrect = chosen == q.correctOptionIndex
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (isCorrect) ext.emerald.copy(alpha = 0.45f) else ext.crimson.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Question ${index + 1}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            EditorialTagPill(
                                text = if (isCorrect) "CORRECT" else "MISSED",
                                containerColor = if (isCorrect) ext.emeraldSurface else ext.crimsonSurface,
                                contentColor = if (isCorrect) ext.onEmeraldSurface else ext.onCrimsonSurface
                            )
                        }
                        Text(
                            text = q.vignettePrompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Correct Answer (${OPTION_LETTERS.getOrElse(q.correctOptionIndex) { "?" }}): ${q.options.getOrElse(q.correctOptionIndex) { "" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.emerald,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (chosen != null && !isCorrect) {
                            Text(
                                text = "Your Choice (${OPTION_LETTERS.getOrElse(chosen) { "?" }}): ${q.options.getOrElse(chosen) { "" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.crimson
                            )
                        }
                        ExplanationBreakdownCard(question = q)
                    }
                }
            }
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format("%02d:%02d", mins, secs)
}
