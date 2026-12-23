package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ModuleSummary
import com.example.ui.components.EditorialTagPill
import com.example.ui.components.MasteryProgressBar
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.OnlineDotIndicator
import com.example.ui.components.ReadyOfflineBadge
import com.example.ui.theme.LocalVignetteColors

@Composable
fun LibraryScreen(
    modules: List<ModuleSummary>,
    isOnline: Boolean,
    onModuleClick: (Long) -> Unit,
    onOpenImportSheet: () -> Unit,
    onOfflineImportBlocked: () -> Unit,
    onDeleteModule: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVignetteColors.current
    var pendingDeleteModule by remember { mutableStateOf<ModuleSummary?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Editorial Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.library_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OnlineDotIndicator(isOnline = isOnline)
                        }
                        Text(
                            text = stringResource(R.string.library_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("library_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Offline Status Pill (subtle top banner when offline)
            item {
                OfflineStatusPill(isOnline = isOnline)
            }

            // Editorial Vault Hero Card
            item {
                VaultHeroBanner(
                    moduleCount = modules.size,
                    totalQuestions = modules.sumOf { it.questionCount },
                    isOnline = isOnline
                )
            }

            if (modules.isEmpty()) {
                item {
                    EmptyVaultCard(
                        isOnline = isOnline,
                        onImportClick = if (isOnline) onOpenImportSheet else onOfflineImportBlocked
                    )
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SAVED MODULES (${modules.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText
                        )
                        Text(
                            text = "100% LOCAL ROOM VAULT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.emerald
                        )
                    }
                }

                items(modules, key = { it.id }) { module ->
                    ModuleCard(
                        module = module,
                        onClick = { onModuleClick(module.id) },
                        onDeleteClick = { pendingDeleteModule = module }
                    )
                }
            }
        }

        // Primary FAB: "+ Import Notes" (disabled visually & functionally when offline)
        ExtendedFloatingActionButton(
            onClick = {
                if (isOnline) onOpenImportSheet() else onOfflineImportBlocked()
            },
            containerColor = if (isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (isOnline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .alpha(if (isOnline) 1f else 0.72f)
                .testTag("import_notes_fab"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null
                )
            },
            text = {
                Text(
                    text = if (isOnline) stringResource(R.string.fab_import_notes) else "Import (Offline)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        )
    }

    pendingDeleteModule?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteModule = null },
            title = { Text("Delete Module?") },
            text = {
                Text("Remove \"${toDelete.title}\" and all its local sections and questions from your offline vault?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteModule(toDelete.id)
                        pendingDeleteModule = null
                    },
                    modifier = Modifier.testTag("confirm_delete_module_button")
                ) {
                    Text("Delete", color = ext.crimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteModule = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VaultHeroBanner(
    moduleCount: Int,
    totalQuestions: Int,
    isOnline: Boolean
) {
    val ext = LocalVignetteColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, ext.subtleBorder),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vault_banner_1797991350000),
                contentDescription = stringResource(R.string.cd_vault_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (ext.isDark) 0.24f else 0.42f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.25f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isOnline) "DISTILL ONCE. DRILL ANYWHERE." else "LOCAL VAULT ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.emerald,
                    fontWeight = FontWeight.SemiBold
                )
                Column {
                    Text(
                        text = "$moduleCount ${if (moduleCount == 1) "Module" else "Modules"} • $totalQuestions Vignettes",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sequential reading & CBT scenario drills cached locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(
    module: ModuleSummary,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val ext = LocalVignetteColors.current
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, ext.subtleBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("module_card_${module.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    EditorialTagPill(
                        text = module.subjectTag,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    ReadyOfflineBadge()
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_module_${module.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_module),
                        tint = ext.mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${module.difficultyTier.displayName} • ${module.sourceSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = ext.mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${module.sectionCount} sections",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Quiz,
                            contentDescription = null,
                            tint = ext.mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${module.questionCount} questions",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${module.masteryPercent}% Mastery",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.emerald,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = ext.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            MasteryProgressBar(percent = module.masteryPercent)
        }
    }
}

@Composable
private fun EmptyVaultCard(
    isOnline: Boolean,
    onImportClick: () -> Unit
) {
    val ext = LocalVignetteColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, ext.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.emeraldSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = null,
                    tint = ext.emerald,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_library_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_library_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
            if (isOnline) {
                TextButton(
                    onClick = onImportClick,
                    modifier = Modifier.testTag("empty_state_import_button")
                ) {
                    Text("+ Import Your First Notes", color = ext.emerald)
                }
            }
        }
    }
}
