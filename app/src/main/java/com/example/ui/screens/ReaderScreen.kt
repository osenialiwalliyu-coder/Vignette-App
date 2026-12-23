package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ModuleSummary
import com.example.data.model.StudySection
import com.example.ui.components.EditorialTagPill
import com.example.ui.components.OfflineStatusPill
import com.example.ui.theme.LocalVignetteColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    module: ModuleSummary?,
    sections: List<StudySection>,
    isOnline: Boolean,
    onNavigateBack: () -> Unit,
    onToggleSectionCompleted: (StudySection) -> Unit,
    onDrillSection: (StudySection) -> Unit,
    onDrillEntireModule: () -> Unit
) {
    val ext = LocalVignetteColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val completedCount = sections.count { it.isCompleted }
    val progressFraction = if (sections.isEmpty()) 0f else completedCount.toFloat() / sections.size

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
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("reader_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_back)
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = module?.title ?: "Study Module",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Sequential Reading • $completedCount / ${sections.size} completed",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.emerald
                            )
                        }
                    },
                    actions = {
                        if (module != null && module.questionCount > 0) {
                            OutlinedButton(
                                onClick = onDrillEntireModule,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .testTag("reader_drill_all_button")
                            ) {
                                Text("Drill All", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                )
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = ext.emerald,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    drawStopIndicator = {}
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (!isOnline) {
                    item {
                        OfflineStatusPill(isOnline = false)
                    }
                }

                // Compact Sequential Section Strip (Section 1 -> Section N)
                if (sections.isNotEmpty()) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(sections) { index, section ->
                                FilterChip(
                                    selected = section.isCompleted,
                                    onClick = {
                                        scope.launch {
                                            // Offset for header items above sections
                                            val headerOffset = if (isOnline) 1 else 2
                                            listState.animateScrollToItem(index + headerOffset)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = "Sec ${section.sectionOrder}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    leadingIcon = if (section.isCompleted) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ext.emeraldSurface,
                                        selectedLabelColor = ext.onEmeraldSurface,
                                        selectedLeadingIconColor = ext.emerald
                                    )
                                )
                            }
                        }
                    }
                }

                itemsIndexed(sections, key = { _, sec -> sec.id }) { _, section ->
                    SequentialSectionCard(
                        section = section,
                        onToggleCompleted = { onToggleSectionCompleted(section) },
                        onDrillSection = { onDrillSection(section) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SequentialSectionCard(
    section: StudySection,
    onToggleCompleted: () -> Unit,
    onDrillSection: () -> Unit
) {
    val ext = LocalVignetteColors.current

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (section.isCompleted) ext.emerald.copy(alpha = 0.45f) else ext.subtleBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reader_section_card_${section.sectionOrder}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section Order Badge + Title
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialTagPill(
                        text = "SECTION ${section.sectionOrder}",
                        containerColor = ext.emeraldSurface,
                        contentColor = ext.onEmeraldSurface
                    )
                    if (section.isCompleted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ext.emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.reader_completed),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.emerald
                            )
                        }
                    }
                }
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // High-Yield Bullet Notes
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.reader_high_yield_notes).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText
                )
                section.highYieldNotes.forEach { bullet ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 9.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ext.emerald)
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Key Mechanisms & Terms
            if (section.keyMechanismsOrTerms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.reader_key_mechanisms).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        section.keyMechanismsOrTerms.forEach { term ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ext.subtleBorder)
                            ) {
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ext.subtleBorder)

            // Action Row: Drill This Section + Mark Completed toggle
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (section.questionCount > 0) {
                    Button(
                        onClick = onDrillSection,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("drill_section_button_${section.sectionOrder}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${stringResource(R.string.reader_drill_section)} (${section.questionCount} Q)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                OutlinedButton(
                    onClick = onToggleCompleted,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        1.dp,
                        if (section.isCompleted) ext.emerald else ext.subtleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("toggle_complete_section_${section.sectionOrder}")
                ) {
                    Icon(
                        imageVector = if (section.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (section.isCompleted) ext.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (section.isCompleted) "Completed — Tap to Unmark"
                        else stringResource(R.string.reader_mark_completed),
                        color = if (section.isCompleted) ext.emerald else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
