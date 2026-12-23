package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.GenerationStep
import com.example.data.model.DifficultyTier
import com.example.ui.ImportFormState
import com.example.ui.ImportGenerationState
import com.example.ui.ImportSourceMode
import com.example.ui.theme.LocalVignetteColors
import kotlin.math.roundToInt

private val SUBJECT_PRESETS = listOf(
    "Medicine", "Pathophysiology", "Pharmacology", "Law", "Computer Science", "Finance", "Biology"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportGenerateSheet(
    formState: ImportFormState,
    isOnline: Boolean,
    onDismiss: () -> Unit,
    onSourceModeChange: (ImportSourceMode) -> Unit,
    onPdfPicked: (Uri) -> Unit,
    onUseAllPagesChange: (Boolean) -> Unit,
    onPageRangeChange: (String, String) -> Unit,
    onPastedTextChange: (String) -> Unit,
    onSubjectTagChange: (String) -> Unit,
    onDifficultyChange: (DifficultyTier) -> Unit,
    onQuestionCountChange: (Int) -> Unit,
    onGenerateClick: () -> Unit
) {
    val ext = LocalVignetteColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isGenerating = formState.generationState is ImportGenerationState.Generating

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPdfPicked(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.import_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Strict sequential parsing saved locally for offline study",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                IconButton(
                    onClick = { if (!isGenerating) onDismiss() },
                    enabled = !isGenerating,
                    modifier = Modifier.testTag("close_import_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close import sheet"
                    )
                }
            }

            if (formState.generationState is ImportGenerationState.Generating) {
                GenerationProgressCard(activeStep = formState.generationState.currentStep)
            } else {
                // Source Selector: PDF vs Paste Text
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = formState.sourceMode == ImportSourceMode.PDF,
                        onClick = { onSourceModeChange(ImportSourceMode.PDF) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("import_mode_pdf")
                    ) {
                        Text(stringResource(R.string.import_source_pdf))
                    }
                    SegmentedButton(
                        selected = formState.sourceMode == ImportSourceMode.TEXT,
                        onClick = { onSourceModeChange(ImportSourceMode.TEXT) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("import_mode_text")
                    ) {
                        Text(stringResource(R.string.import_source_text))
                    }
                }

                // Source Content Input
                when (formState.sourceMode) {
                    ImportSourceMode.PDF -> {
                        PdfPickerSection(
                            formState = formState,
                            onPickClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            onUseAllPagesChange = onUseAllPagesChange,
                            onPageRangeChange = onPageRangeChange
                        )
                    }

                    ImportSourceMode.TEXT -> {
                        OutlinedTextField(
                            value = formState.pastedText,
                            onValueChange = onPastedTextChange,
                            label = { Text("Paste Lecture Notes or Textbook Chapter") },
                            placeholder = {
                                Text("Paste dense notes, outlines, or chapter excerpts here. Gemini will structure them strictly in sequential order...")
                            },
                            minLines = 5,
                            maxLines = 9,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paste_notes_input")
                        )
                    }
                }

                // Subject Tag
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.import_subject_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = formState.subjectTag,
                        onValueChange = onSubjectTagChange,
                        singleLine = true,
                        placeholder = { Text("e.g., Cardiology, Constitutional Law, Algorithms") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subject_tag_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUBJECT_PRESETS.forEach { preset ->
                            val selected = formState.subjectTag.equals(preset, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onSubjectTagChange(preset) },
                                label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.emeraldSurface,
                                    selectedLabelColor = ext.onEmeraldSurface
                                )
                            )
                        }
                    }
                }

                // Difficulty Tier
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.import_difficulty_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DifficultyTier.entries.forEach { tier ->
                            val selected = formState.difficulty == tier
                            FilterChip(
                                selected = selected,
                                onClick = { onDifficultyChange(tier) },
                                label = {
                                    Text(
                                        text = tier.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.emeraldSurface,
                                    selectedLabelColor = ext.onEmeraldSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("difficulty_chip_${tier.name.lowercase()}")
                            )
                        }
                    }
                }

                // Question Count Slider (5..30)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.import_question_count_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = ext.emeraldSurface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${formState.questionCount} questions",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.onEmeraldSurface,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Slider(
                        value = formState.questionCount.toFloat(),
                        onValueChange = { onQuestionCountChange(it.roundToInt()) },
                        valueRange = 5f..30f,
                        steps = 24,
                        colors = SliderDefaults.colors(
                            thumbColor = ext.emerald,
                            activeTrackColor = ext.emerald
                        ),
                        modifier = Modifier.testTag("question_count_slider")
                    )
                }

                // Error Banner with Retry
                if (formState.generationState is ImportGenerationState.Error) {
                    Surface(
                        color = ext.crimsonSurface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, ext.crimson.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = ext.crimson,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = formState.generationState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.onCrimsonSurface
                            )
                        }
                    }
                }

                // Generate / Retry CTA
                val canSubmit = isOnline && when (formState.sourceMode) {
                    ImportSourceMode.PDF -> formState.selectedPdf != null && !formState.isInspectingPdf
                    ImportSourceMode.TEXT -> formState.pastedText.trim().length >= 40
                }
                val isError = formState.generationState is ImportGenerationState.Error

                Button(
                    onClick = onGenerateClick,
                    enabled = canSubmit,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("generate_module_button")
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Rounded.Refresh else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isError) stringResource(R.string.import_retry_button)
                        else stringResource(R.string.import_generate_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPickerSection(
    formState: ImportFormState,
    onPickClick: () -> Unit,
    onUseAllPagesChange: (Boolean) -> Unit,
    onPageRangeChange: (String, String) -> Unit
) {
    val ext = LocalVignetteColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, ext.subtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (formState.isInspectingPdf) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = ext.emerald
                        )
                        Text(
                            text = "Inspecting PDF page count...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else if (formState.selectedPdf != null) {
                    val pdf = formState.selectedPdf
                    val sizeMb = String.format("%.1f MB", pdf.sizeBytes / (1024f * 1024f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ext.emeraldSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    tint = ext.emerald
                                )
                            }
                            Column {
                                Text(
                                    text = pdf.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pdf.pageCount} pages • $sizeMb",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onPickClick,
                            modifier = Modifier.testTag("change_pdf_button")
                        ) {
                            Text("Change")
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onPickClick,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pick_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.import_pick_pdf))
                    }
                }

                formState.pdfInspectError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.crimson
                    )
                }
            }
        }

        // Page Range Selector
        if (formState.selectedPdf != null) {
            val maxPage = formState.selectedPdf.pageCount
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.import_page_range_label),
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = formState.useAllPages,
                        onClick = { onUseAllPagesChange(true) },
                        label = { Text("All ($maxPage pages)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.emeraldSurface,
                            selectedLabelColor = ext.onEmeraldSurface
                        ),
                        modifier = Modifier.testTag("page_range_all_chip")
                    )
                    FilterChip(
                        selected = !formState.useAllPages,
                        onClick = { onUseAllPagesChange(false) },
                        label = { Text("Pages ${formState.startPageInput}–${formState.endPageInput}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.emeraldSurface,
                            selectedLabelColor = ext.onEmeraldSurface
                        ),
                        modifier = Modifier.testTag("page_range_custom_chip")
                    )
                }

                if (!formState.useAllPages) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = formState.startPageInput,
                            onValueChange = { onPageRangeChange(it, formState.endPageInput) },
                            label = { Text("Start Page") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("page_start_input")
                        )
                        OutlinedTextField(
                            value = formState.endPageInput,
                            onValueChange = { onPageRangeChange(formState.startPageInput, it) },
                            label = { Text("End Page (max $maxPage)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("page_end_input")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenerationProgressCard(activeStep: GenerationStep) {
    val ext = LocalVignetteColors.current
    val allSteps = GenerationStep.entries
    val activeOrdinal = activeStep.ordinal

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, ext.subtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("generation_progress_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Building Your Offline Study Module",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            allSteps.forEachIndexed { index, step ->
                val isDone = index < activeOrdinal
                val isCurrent = index == activeOrdinal

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when {
                        isDone -> {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ext.emerald,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        isCurrent -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = ext.emerald
                            )
                        }

                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                    }

                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent || isDone) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.onSurface
                            isDone -> ext.emerald
                            else -> ext.mutedText
                        }
                    )
                }
            }
        }
    }
}
