package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Asset
import com.example.data.MaintenanceCategory
import com.example.data.PmChecklistTemplates
import com.example.data.PmFrequency
import com.example.data.PreventiveSchedule
import com.example.data.RegionalBranchCatalog
import com.example.data.StoreBranch
import com.example.data.UiState
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.BranchSelectorField
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.RegionBranchFilterBar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRelativeDue
import com.example.ui.components.formatTimestamp
import com.example.ui.components.label
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import java.util.Locale

private enum class PmFilterMode { ALL, OVERDUE, DUE_SOON }

@Composable
fun PreventiveScreen(
    schedulesState: UiState<List<PreventiveSchedule>>,
    selectedRegion: String?,
    selectedBranchCode: String?,
    onSelectRegion: (String?) -> Unit,
    onSelectBranch: (StoreBranch?) -> Unit,
    onSelectSchedule: (PreventiveSchedule) -> Unit,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var filterMode by rememberSaveable { mutableStateOf(PmFilterMode.ALL) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RegionBranchFilterBar(
                selectedRegion = selectedRegion,
                selectedBranchCode = selectedBranchCode,
                onSelectRegion = onSelectRegion,
                onSelectBranch = onSelectBranch
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterMode == PmFilterMode.ALL,
                    onClick = { filterMode = PmFilterMode.ALL },
                    label = { Text(strings.pmFilterAll) },
                    modifier = Modifier.testTag("pm_filter_all")
                )
                FilterChip(
                    selected = filterMode == PmFilterMode.OVERDUE,
                    onClick = { filterMode = PmFilterMode.OVERDUE },
                    label = { Text(strings.pmFilterOverdue) },
                    modifier = Modifier.testTag("pm_filter_overdue")
                )
                FilterChip(
                    selected = filterMode == PmFilterMode.DUE_SOON,
                    onClick = { filterMode = PmFilterMode.DUE_SOON },
                    label = { Text(strings.pmFilterDueSoon) },
                    modifier = Modifier.testTag("pm_filter_due_soon")
                )
            }
        }

        when (schedulesState) {
            is UiState.Loading -> LoadingStateBox()
            is UiState.Error -> {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    ErrorStateCard(schedulesState.message)
                }
            }
            is UiState.Success -> {
                val now = System.currentTimeMillis()
                val sevenDays = 7L * 24L * 60L * 60L * 1000L
                val filtered = remember(schedulesState.data, filterMode) {
                    schedulesState.data.filter { pm ->
                        when (filterMode) {
                            PmFilterMode.ALL -> true
                            PmFilterMode.OVERDUE -> pm.nextDueEpochMs < now
                            PmFilterMode.DUE_SOON -> pm.nextDueEpochMs <= now + sevenDays
                        }
                    }.sortedBy { it.nextDueEpochMs }
                }

                if (filtered.isEmpty()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        EmptyStateCard(
                            icon = Icons.Filled.EventRepeat,
                            title = strings.emptyPmTitle,
                            body = strings.emptyPmBody,
                            actionLabel = strings.newPmScheduleTitle,
                            onAction = onCreateClick
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { schedule ->
                            PmScheduleCard(
                                schedule = schedule,
                                onClick = { onSelectSchedule(schedule) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PmScheduleCard(
    schedule: PreventiveSchedule,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current
    val sc = LocalStatusColors.current
    val (dueText, overdue) = formatRelativeDue(schedule.nextDueEpochMs, strings)
    val totalSteps = schedule.checklistItems.size.coerceAtLeast(1)
    val doneSteps = schedule.checkedIndices.size.coerceIn(0, totalSteps)
    val progress = doneSteps.toFloat() / totalSteps.toFloat()

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pm_card_${schedule.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIconBadge(category = schedule.categoryEnum())
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = schedule.frequencyEnum().label(strings),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        StatusPill(
                            text = dueText,
                            containerColor = if (overdue) sc.emergencyContainer else sc.warningContainer,
                            contentColor = if (overdue) sc.emergency else sc.warning
                        )
                    }
                    Text(
                        text = schedule.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = schedule.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = String.format(Locale.US, strings.stepsCompletedFormat, doneSteps, totalSteps),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (schedule.lastCompletedAt != null) {
                        "${strings.lastCompletedLabel}: ${formatTimestamp(schedule.lastCompletedAt)}"
                    } else {
                        strings.neverCompleted
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${strings.completedCyclesLabel}: ${schedule.completionCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePmScheduleSheet(
    assets: List<Asset>,
    initialRegion: String?,
    initialBranchCode: String?,
    isBusy: Boolean,
    onSubmit: (
        title: String,
        category: MaintenanceCategory,
        branch: StoreBranch?,
        location: String,
        frequency: PmFrequency,
        checklistItems: List<String>,
        assetId: String?,
        assetName: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedBranch by remember { mutableStateOf(RegionalBranchCatalog.findBranch(initialBranchCode)) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MaintenanceCategory.REFRIGERATION) }
    var location by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf(PmFrequency.DAILY) }
    var selectedAssetId by remember { mutableStateOf<String?>(null) }
    var stepInput by remember { mutableStateOf("") }
    val steps = remember {
        mutableStateListOf<String>().apply {
            addAll(PmChecklistTemplates.stepsFor(MaintenanceCategory.REFRIGERATION, isArabic))
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.newPmScheduleTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            BranchSelectorField(
                selectedBranch = selectedBranch,
                initialRegion = initialRegion,
                onSelectBranch = { branch ->
                    selectedBranch = branch
                    if (location.isBlank()) location = branch.displayTitle()
                    validationError = null
                },
                isRequired = false
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(120)
                    validationError = null
                },
                label = { Text(strings.pmTitleLabel) },
                placeholder = { Text(strings.pmTitlePlaceholder) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pm_title_input")
            )

            OutlinedTextField(
                value = location,
                onValueChange = {
                    location = it.take(120)
                    validationError = null
                },
                label = { Text(strings.locationLabel) },
                placeholder = { Text(strings.locationPlaceholder) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pm_location_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.categoryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MaintenanceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label(strings)) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.frequencyLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PmFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.label(strings)) }
                        )
                    }
                }
            }

            if (assets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.linkedAssetLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedAssetId == null,
                            onClick = { selectedAssetId = null },
                            label = { Text(strings.noLinkedAsset) }
                        )
                        assets.forEach { asset ->
                            FilterChip(
                                selected = selectedAssetId == asset.id,
                                onClick = {
                                    selectedAssetId = asset.id
                                    category = asset.categoryEnum()
                                    if (location.isBlank()) location = asset.location
                                },
                                label = { Text("${asset.assetCode} • ${asset.name}", maxLines = 1) }
                            )
                        }
                    }
                }
            }

            // Checklist Builder
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.checklistStepsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            steps.clear()
                            steps.addAll(PmChecklistTemplates.stepsFor(category, isArabic))
                        }
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.useCategoryTemplate)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = stepInput,
                        onValueChange = { stepInput = it.take(140) },
                        placeholder = { Text(strings.addStepHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = stepInput.trim()
                            if (clean.isNotEmpty() && steps.size < 20) {
                                steps.add(clean)
                                stepInput = ""
                                validationError = null
                            }
                        },
                        enabled = stepInput.trim().isNotEmpty() && steps.size < 20,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = strings.addStepButton)
                    }
                }

                steps.forEachIndexed { idx, step ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { steps.removeAt(idx) }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.deleteRecord,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val effectiveLocation = location.trim().ifBlank { selectedBranch?.displayTitle().orEmpty() }
                    when {
                        title.trim().length < 2 || effectiveLocation.isEmpty() -> {
                            validationError = strings.validationRequiredFields
                        }
                        steps.isEmpty() -> {
                            validationError = strings.validationChecklistRequired
                        }
                        else -> {
                            val chosenAsset = assets.firstOrNull { it.id == selectedAssetId }
                            onSubmit(
                                title.trim(),
                                category,
                                selectedBranch,
                                effectiveLocation,
                                frequency,
                                steps.toList(),
                                chosenAsset?.id,
                                chosenAsset?.let { "${it.assetCode} - ${it.name}" }
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pm_submit_button")
            ) {
                Text(strings.createScheduleButton, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmExecutionSheet(
    schedule: PreventiveSchedule,
    canDelete: Boolean,
    isBusy: Boolean,
    onSaveProgress: (checkedIndices: List<Int>, notes: String?) -> Unit,
    onCompleteInspection: (notes: String?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val checked = remember(schedule.id) {
        mutableStateListOf<Int>().apply { addAll(schedule.checkedIndices) }
    }
    var notes by remember(schedule.id) { mutableStateOf(schedule.lastNotes.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.executeChecklistTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = schedule.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${schedule.categoryEnum().label(strings)} • ${schedule.location} • ${schedule.frequencyEnum().label(strings)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Interactive Checklist Steps
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                schedule.checklistItems.forEachIndexed { idx, step ->
                    val isChecked = idx in checked
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isChecked) checked.remove(idx) else checked.add(idx)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { nowChecked ->
                                    if (nowChecked) {
                                        if (idx !in checked) checked.add(idx)
                                    } else {
                                        checked.remove(idx)
                                    }
                                }
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (isChecked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text(strings.inspectionNotesLabel) },
                placeholder = { Text(strings.inspectionNotesPlaceholder) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onCompleteInspection(notes.trim().ifBlank { null }) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pm_complete_inspection_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.completeInspectionAction, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { onSaveProgress(checked.toList(), notes.trim().ifBlank { null }) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pm_save_progress_button")
            ) {
                Text(strings.saveProgressAction)
            }

            if (canDelete) {
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("pm_delete_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.deleteRecord)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.deleteRecord)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
