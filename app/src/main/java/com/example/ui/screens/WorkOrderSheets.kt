package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.Asset
import com.example.data.ContractorCatalog
import com.example.data.ContractorScope
import com.example.data.FaultCatalog
import com.example.data.MainFaultCategory
import com.example.data.MaintenanceContractor
import com.example.data.MaintenanceRepository
import com.example.data.PhotoStage
import com.example.data.RegionalBranchCatalog
import com.example.data.StoreBranch
import com.example.data.TicketPhoto
import com.example.data.WorkOrder
import com.example.data.WorkOrderPriority
import com.example.data.WorkOrderStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.media.PhotoProcessor
import com.example.ui.components.BranchSelectorField
import com.example.ui.components.ContractorBadge
import com.example.ui.components.ContractorSelectorSection
import com.example.ui.components.FullscreenPhotoDialog
import com.example.ui.components.LocalPhotoAttachmentStrip
import com.example.ui.components.MainCategoryBadge
import com.example.ui.components.RepairLifecycleStageBar
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncedPhotoGalleryStrip
import com.example.ui.components.WizardStepProgressBar
import com.example.ui.components.formatTimestamp
import com.example.ui.components.icon
import com.example.ui.components.label
import com.example.ui.components.mainCategoryColors
import com.example.ui.components.priorityColors
import com.example.ui.components.statusColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Strict 4-Step Gated Ticket Creation Wizard:
 * Step 1: Dark Store Branch (required to unlock Step 2)
 * Step 2: Main Category (MEP / Civil / Fire / Signage) & Multi-Select Faults (>=1 required to unlock Step 3)
 * Step 3: Smart-Matched Contractor & Priority (Contractor required to unlock Step 4)
 * Step 4: Before Photos, Additional Notes & Review Summary -> Create Work Order
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateWorkOrderSheet(
    assets: List<Asset>,
    prefilledAsset: Asset?,
    initialRegion: String?,
    initialBranchCode: String?,
    isBusy: Boolean,
    onSubmit: (
        branch: StoreBranch,
        zoneDetail: String?,
        mainCategory: MainFaultCategory,
        selectedFaults: List<String>,
        description: String?,
        priority: WorkOrderPriority,
        assetId: String?,
        assetName: String?,
        assigneeName: String?,
        contractorName: String?,
        contractorScope: ContractorScope?,
        beforePhotosBase64: List<String>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialBranch = remember(prefilledAsset, initialBranchCode) {
        RegionalBranchCatalog.findBranch(prefilledAsset?.branchCode)
            ?: RegionalBranchCatalog.findBranch(initialBranchCode)
    }

    var currentStep by remember { mutableIntStateOf(1) }
    var selectedBranch by remember { mutableStateOf(initialBranch) }
    var zoneDetail by remember { mutableStateOf(prefilledAsset?.location.orEmpty()) }
    var mainCategory by remember {
        mutableStateOf(
            prefilledAsset?.let { MainFaultCategory.fromLegacyCategory(it.categoryEnum()) }
                ?: MainFaultCategory.MEP
        )
    }
    val selectedFaultIds = remember { mutableStateListOf<String>() }
    var faultSearch by remember { mutableStateOf("") }
    var selectedContractor by remember { mutableStateOf<MaintenanceContractor?>(null) }
    var showAllContractors by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf(WorkOrderPriority.HIGH) }
    var selectedAssetId by remember { mutableStateOf(prefilledAsset?.id) }
    var assigneeName by remember { mutableStateOf("") }
    var additionalNotes by remember { mutableStateOf("") }
    val pendingBeforeUris = remember { mutableStateListOf<Uri>() }
    var compressingPhotos by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val recommendedScope = remember(mainCategory, selectedFaultIds.toList()) {
        ContractorCatalog.recommendedScopeFor(mainCategory, selectedFaultIds.toList())
    }

    // Strict step completion gates
    val step1Valid = selectedBranch != null
    val step2Valid = step1Valid && selectedFaultIds.isNotEmpty()
    val step3Valid = step2Valid && selectedContractor != null

    val highestUnlockedStep = when {
        step3Valid -> 4
        step2Valid -> 3
        step1Valid -> 2
        else -> 1
    }

    val currentStepValid = when (currentStep) {
        1 -> step1Valid
        2 -> step2Valid
        3 -> step3Valid
        else -> step3Valid
    }

    val subGroups = remember(mainCategory, faultSearch, isArabic) {
        val q = faultSearch.trim().lowercase()
        FaultCatalog.subGroupsFor(mainCategory).mapNotNull { group ->
            val matched = if (q.isEmpty()) {
                group.options
            } else {
                group.options.filter { opt ->
                    opt.labelEn.lowercase().contains(q) ||
                        opt.labelAr.contains(q) ||
                        opt.subGroupEn.lowercase().contains(q) ||
                        opt.subGroupAr.contains(q)
                }
            }
            if (matched.isEmpty()) null else group.copy(options = matched)
        }
    }

    val stepLabels = listOf(
        strings.wizardStepBranch,
        strings.wizardStepFaults,
        strings.wizardStepContractor,
        strings.wizardStepEvidence
    )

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
            // Wizard Header + Step Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.reportFaultTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = String.format(Locale.US, strings.wizardStepCounterFormat, currentStep),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    monospace = true
                )
            }

            // 4-Step Gated Progress Bar (future steps locked)
            WizardStepProgressBar(
                currentStep = currentStep,
                highestUnlockedStep = highestUnlockedStep,
                stepLabels = stepLabels,
                onStepSelected = { target ->
                    if (target <= highestUnlockedStep) {
                        currentStep = target
                        validationError = null
                    }
                }
            )

            // Step Content
            AnimatedContent(targetState = currentStep, label = "wizard_step_content") { step ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (step) {
                        1 -> {
                            // STEP 1: Dark Store Branch & Zone
                            BranchSelectorField(
                                selectedBranch = selectedBranch,
                                initialRegion = initialRegion,
                                onSelectBranch = { branch ->
                                    selectedBranch = branch
                                    validationError = null
                                }
                            )

                            OutlinedTextField(
                                value = zoneDetail,
                                onValueChange = { zoneDetail = it.take(60) },
                                label = { Text(strings.zoneDetailLabel) },
                                placeholder = { Text(strings.zoneDetailPlaceholder) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wo_zone_input")
                            )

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
                                                    RegionalBranchCatalog.findBranch(asset.branchCode)?.let { selectedBranch = it }
                                                },
                                                label = { Text("${asset.assetCode} • ${asset.name}", maxLines = 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            // STEP 2: 4 Main Categories (2x2 grid) + Multi-Select Faults
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = strings.mainCategoryLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val categories = MainFaultCategory.entries
                                categories.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { pillar ->
                                            val selected = mainCategory == pillar
                                            val (bg, fg) = mainCategoryColors(pillar)
                                            Surface(
                                                onClick = {
                                                    if (mainCategory != pillar) {
                                                        mainCategory = pillar
                                                        selectedFaultIds.clear()
                                                        faultSearch = ""
                                                        selectedContractor = null
                                                        showAllContractors = false
                                                    }
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) bg else MaterialTheme.colorScheme.surfaceContainer,
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) fg else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("create_pillar_${pillar.wireValue}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = pillar.icon(),
                                                        contentDescription = null,
                                                        tint = if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = pillar.shortLabel(isArabic),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) fg else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Multi-Select Fault Checklist
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.selectFaultsLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (selectedFaultIds.isNotEmpty()) {
                                        StatusPill(
                                            text = String.format(Locale.US, strings.selectedFaultsCountFormat, selectedFaultIds.size),
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = faultSearch,
                                    onValueChange = { faultSearch = it },
                                    placeholder = { Text(strings.searchFaultsHint) },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                subGroups.forEach { group ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = group.title(isArabic),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                group.options.forEach { option ->
                                                    val isChecked = option.id in selectedFaultIds
                                                    FilterChip(
                                                        selected = isChecked,
                                                        onClick = {
                                                            if (isChecked) selectedFaultIds.remove(option.id)
                                                            else selectedFaultIds.add(option.id)
                                                            // Keep contractor aligned with newly smart-matched scope
                                                            val newScope = ContractorCatalog.recommendedScopeFor(
                                                                mainCategory,
                                                                selectedFaultIds.toList()
                                                            )
                                                            if (!showAllContractors && selectedContractor != null && selectedContractor?.scope != newScope) {
                                                                selectedContractor = null
                                                            }
                                                            validationError = null
                                                        },
                                                        leadingIcon = if (isChecked) {
                                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                                        } else null,
                                                        label = {
                                                            Text(
                                                                text = option.label(isArabic),
                                                                style = MaterialTheme.typography.bodySmall
                                                            )
                                                        },
                                                        modifier = Modifier.testTag("fault_opt_${option.id}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            // STEP 3: Smart-Matched Contractor & Priority
                            ContractorSelectorSection(
                                recommendedScope = recommendedScope,
                                selectedContractor = selectedContractor,
                                showAllContractors = showAllContractors,
                                onToggleShowAll = { showAllContractors = it },
                                onSelectContractor = {
                                    selectedContractor = it
                                    validationError = null
                                }
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.priorityLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WorkOrderPriority.entries.forEach { pr ->
                                        FilterChip(
                                            selected = priority == pr,
                                            onClick = { priority = pr },
                                            label = { Text(pr.label(strings)) }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = assigneeName,
                                onValueChange = { assigneeName = it.take(80) },
                                label = { Text(strings.assigneeLabel) },
                                placeholder = { Text(strings.assigneePlaceholder) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            // STEP 4: Before Photos, Optional Notes & Review Summary
                            LocalPhotoAttachmentStrip(
                                title = strings.beforePhotosTitle,
                                photoUris = pendingBeforeUris,
                                maxPhotos = MaintenanceRepository.MAX_PHOTOS_PER_STAGE,
                                onAddUris = { uris ->
                                    val available = (MaintenanceRepository.MAX_PHOTOS_PER_STAGE - pendingBeforeUris.size).coerceAtLeast(0)
                                    uris.filterNot { it in pendingBeforeUris }.take(available).forEach {
                                        pendingBeforeUris.add(it)
                                    }
                                },
                                onRemoveUri = { pendingBeforeUris.remove(it) },
                                onPermissionDenied = { validationError = strings.cameraPermissionDenied }
                            )

                            OutlinedTextField(
                                value = additionalNotes,
                                onValueChange = { additionalNotes = it.take(1000) },
                                label = { Text(strings.additionalNotesLabel) },
                                placeholder = { Text(strings.additionalNotesPlaceholder) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Compact Ticket Review Summary Card
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.reviewSummaryTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    selectedBranch?.let { br ->
                                        Text(
                                            text = "${br.fullLabel(isArabic)}${if (zoneDetail.isNotBlank()) " — ${zoneDetail.trim()}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MainCategoryBadge(category = mainCategory)
                                        ContractorBadge(
                                            contractorName = selectedContractor?.name,
                                            contractorScope = selectedContractor?.scope
                                        )
                                        val (pBg, pFg) = priorityColors(priority)
                                        StatusPill(
                                            text = priority.label(strings),
                                            containerColor = pBg,
                                            contentColor = pFg
                                        )
                                    }
                                    Text(
                                        text = FaultCatalog.buildSummaryTitle(selectedFaultIds.toList(), isArabic),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Locked Step Guidance Hint when current step isn't complete yet
            if (!currentStepValid) {
                val hintText = when (currentStep) {
                    1 -> strings.validationBranchRequired
                    2 -> strings.validationFaultRequired
                    3 -> strings.validationContractorRequired
                    else -> strings.completeCurrentStepHint
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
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

            // Stepper Navigation Footer (Back + Next / Submit)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 1) {
                    OutlinedButton(
                        onClick = {
                            currentStep -= 1
                            validationError = null
                        },
                        enabled = !isBusy && !compressingPhotos,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("wizard_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.previousStepAction, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (currentStep < 4) {
                    Button(
                        onClick = {
                            if (currentStepValid) {
                                currentStep += 1
                                validationError = null
                            }
                        },
                        enabled = currentStepValid && !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("wizard_next_button")
                    ) {
                        Text(strings.nextStepAction, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = {
                            val branch = selectedBranch
                            val contractor = selectedContractor
                            when {
                                branch == null -> validationError = strings.validationBranchRequired
                                selectedFaultIds.isEmpty() -> validationError = strings.validationFaultRequired
                                contractor == null -> validationError = strings.validationContractorRequired
                                else -> {
                                    scope.launch {
                                        compressingPhotos = true
                                        val encoded = pendingBeforeUris.mapNotNull { uri ->
                                            PhotoProcessor.compressUriToBase64(context, uri)
                                        }
                                        compressingPhotos = false
                                        val chosenAsset = assets.firstOrNull { it.id == selectedAssetId }
                                        onSubmit(
                                            branch,
                                            zoneDetail.trim().ifBlank { null },
                                            mainCategory,
                                            selectedFaultIds.toList(),
                                            additionalNotes.trim().ifBlank { null },
                                            priority,
                                            chosenAsset?.id,
                                            chosenAsset?.let { "${it.assetCode} - ${it.name}" },
                                            assigneeName.trim().ifBlank { null },
                                            contractor.name,
                                            contractor.scope,
                                            encoded
                                        )
                                    }
                                }
                            }
                        },
                        enabled = step3Valid && !isBusy && !compressingPhotos,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("wo_submit_button")
                    ) {
                        if (isBusy || compressingPhotos) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (compressingPhotos) strings.uploadingPhotos else strings.submitWorkOrder)
                        } else {
                            Text(strings.submitWorkOrder, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * Ticket Detail & Gated Repair Lifecycle Sheet:
 * Stage 1 -> 2 (Open -> In Progress): Requires Contractor + Technician/Team Lead Name
 * Stage 2 -> 3 (In Progress -> Resolved): Requires >=1 After-Repair Photo + Resolution Notes
 * Stage 3 -> 4 (Resolved -> Closed): Unlocks final Close & Archive (or Return to In Progress)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkOrderDetailSheet(
    workOrder: WorkOrder,
    photos: List<TicketPhoto>,
    currentUserId: String,
    isWorkspaceOwner: Boolean,
    canDelete: Boolean,
    isBusy: Boolean,
    onUploadPhotos: (stage: PhotoStage, photosBase64: List<String>) -> Unit,
    onDeletePhoto: (TicketPhoto) -> Unit,
    onExportSinglePdf: () -> Unit,
    onUpdate: (
        status: WorkOrderStatus,
        assigneeName: String?,
        contractorName: String?,
        contractorScope: ContractorScope?,
        resolutionNotes: String?
    ) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val statusColors = LocalStatusColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentStatus = workOrder.statusEnum()
    val isClosed = currentStatus == WorkOrderStatus.CLOSED
    val (prioBg, prioFg) = priorityColors(workOrder.priorityEnum())
    val (stBg, stFg) = statusColors(currentStatus)

    val beforePhotos = remember(photos) { photos.filter { it.stageEnum() == PhotoStage.BEFORE } }
    val afterPhotos = remember(photos) { photos.filter { it.stageEnum() == PhotoStage.AFTER } }

    val recommendedScope = remember(workOrder.id, workOrder.mainCategory, workOrder.selectedFaults) {
        ContractorCatalog.recommendedScopeFor(workOrder.mainCategoryEnum(), workOrder.selectedFaults)
    }
    var selectedContractor by remember(workOrder.id) {
        mutableStateOf(ContractorCatalog.findByName(workOrder.contractorName))
    }
    var showAllContractors by remember(workOrder.id) {
        val current = ContractorCatalog.findByName(workOrder.contractorName)
        mutableStateOf(current != null && current.scope != recommendedScope)
    }
    var assignee by remember(workOrder.id) { mutableStateOf(workOrder.assigneeName.orEmpty()) }
    var resolutionNotes by remember(workOrder.id) { mutableStateOf(workOrder.resolutionNotes.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var fullscreenPhoto by remember { mutableStateOf<TicketPhoto?>(null) }
    var uploadingStage by remember { mutableStateOf<PhotoStage?>(null) }
    var photoStatusError by remember { mutableStateOf<String?>(null) }

    // Repair lifecycle gate conditions
    val hasContractor = selectedContractor != null || !workOrder.contractorName.isNullOrBlank()
    val hasTechnician = assignee.trim().length >= 2
    val canStartWork = hasContractor && hasTechnician && !isBusy

    val hasAfterPhoto = afterPhotos.isNotEmpty()
    val hasResolutionNotes = resolutionNotes.trim().length >= 3
    val canMarkResolved = hasAfterPhoto && hasResolutionNotes && !isBusy

    val effectiveContractorName = selectedContractor?.name ?: workOrder.contractorName
    val effectiveContractorScope = selectedContractor?.scope ?: workOrder.contractorScopeEnum()

    // Stage-aware Gallery & Camera launchers for adding Before or After repair photos
    var activeUploadTargetStage by remember { mutableStateOf(PhotoStage.AFTER) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun processAndUploadUris(uris: List<Uri>, stage: PhotoStage) {
        if (uris.isEmpty()) return
        scope.launch {
            uploadingStage = stage
            photoStatusError = null
            val encoded = uris.mapNotNull { PhotoProcessor.compressUriToBase64(context, it) }
            uploadingStage = null
            if (encoded.isNotEmpty()) {
                onUploadPhotos(stage, encoded)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = MaintenanceRepository.MAX_PHOTOS_PER_STAGE)
    ) { uris ->
        processAndUploadUris(uris, activeUploadTargetStage)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            processAndUploadUris(listOf(uri), activeUploadTargetStage)
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = PhotoProcessor.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            photoStatusError = strings.cameraPermissionDenied
        }
    }

    fun launchGallery(stage: PhotoStage) {
        activeUploadTargetStage = stage
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchCamera(stage: PhotoStage) {
        activeUploadTargetStage = stage
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = PhotoProcessor.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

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
            // Header Badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = workOrder.ticketNumber,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    monospace = true
                )
                MainCategoryBadge(category = workOrder.mainCategoryEnum())
                if (!effectiveContractorName.isNullOrBlank()) {
                    ContractorBadge(
                        contractorName = effectiveContractorName,
                        contractorScope = effectiveContractorScope
                    )
                }
                StatusPill(
                    text = workOrder.priorityEnum().label(strings),
                    containerColor = prioBg,
                    contentColor = prioFg
                )
                StatusPill(
                    text = currentStatus.label(strings),
                    containerColor = stBg,
                    contentColor = stFg
                )
            }

            // 4-Stage Sequential Repair Lifecycle Stepper
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.repairWorkflowTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RepairLifecycleStageBar(currentStatus = currentStatus)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = workOrder.branchDisplayLabel(isArabic),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatTimestamp(workOrder.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Selected Faults & Ticket Info Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (workOrder.selectedFaults.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FaultCatalog.resolveLabels(workOrder.selectedFaults, isArabic).forEach { faultLabel ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "• $faultLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = workOrder.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "${strings.reportedByLabel}: ${workOrder.reporterName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!effectiveContractorName.isNullOrBlank()) {
                        Text(
                            text = "${strings.contractorLabel}: $effectiveContractorName${
                                effectiveContractorScope?.let { " (${it.shortLabel(isArabic)})" }.orEmpty()
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (workOrder.location.isNotBlank()) {
                        Text(
                            text = workOrder.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!workOrder.assetName.isNullOrBlank()) {
                        Text(
                            text = "${strings.linkedAssetLabel}: ${workOrder.assetName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!workOrder.description.isNullOrBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = workOrder.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // BEFORE REPAIR PHOTOS SECTION
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.beforePhotosTitle} (${beforePhotos.size}/${MaintenanceRepository.MAX_PHOTOS_PER_STAGE})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isClosed && beforePhotos.size < MaintenanceRepository.MAX_PHOTOS_PER_STAGE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { launchGallery(PhotoStage.BEFORE) },
                                enabled = uploadingStage == null && !isBusy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.addFromGallery, style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(
                                onClick = { launchCamera(PhotoStage.BEFORE) },
                                enabled = uploadingStage == null && !isBusy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.takePhoto, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                if (uploadingStage == PhotoStage.BEFORE) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(strings.uploadingPhotos, style = MaterialTheme.typography.bodySmall)
                    }
                }
                SyncedPhotoGalleryStrip(
                    photos = beforePhotos,
                    emptyText = strings.noBeforePhotos,
                    canDeletePhoto = { !isClosed && (it.uploadedBy == currentUserId || isWorkspaceOwner) },
                    onDeletePhoto = onDeletePhoto,
                    onViewPhoto = { fullscreenPhoto = it }
                )
            }

            // AFTER REPAIR PHOTOS SECTION (Technician Completion Evidence)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.afterPhotosTitle} (${afterPhotos.size}/${MaintenanceRepository.MAX_PHOTOS_PER_STAGE})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!isClosed && afterPhotos.size < MaintenanceRepository.MAX_PHOTOS_PER_STAGE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { launchGallery(PhotoStage.AFTER) },
                            enabled = uploadingStage == null && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("after_photo_gallery_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addFromGallery, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { launchCamera(PhotoStage.AFTER) },
                            enabled = uploadingStage == null && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("after_photo_camera_button")
                        ) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.takePhoto, maxLines = 1)
                        }
                    }
                }

                if (uploadingStage == PhotoStage.AFTER) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(strings.uploadingPhotos, style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (photoStatusError != null) {
                    Text(
                        text = photoStatusError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                SyncedPhotoGalleryStrip(
                    photos = afterPhotos,
                    emptyText = strings.noAfterPhotos,
                    canDeletePhoto = { !isClosed && (it.uploadedBy == currentUserId || isWorkspaceOwner) },
                    onDeletePhoto = onDeletePhoto,
                    onViewPhoto = { fullscreenPhoto = it }
                )
            }

            // Export Single Ticket PDF Button
            OutlinedButton(
                onClick = onExportSinglePdf,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wo_export_single_pdf_button")
            ) {
                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.exportSingleTicketPdf, fontWeight = FontWeight.SemiBold)
            }

            if (isClosed) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = strings.ticketClosedLockedHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!workOrder.resolutionNotes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = workOrder.resolutionNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                // Editable Contractor Assignment
                ContractorSelectorSection(
                    recommendedScope = recommendedScope,
                    selectedContractor = selectedContractor,
                    showAllContractors = showAllContractors,
                    onToggleShowAll = { showAllContractors = it },
                    onSelectContractor = { selectedContractor = it },
                    enabled = !isBusy
                )

                OutlinedTextField(
                    value = assignee,
                    onValueChange = { assignee = it.take(80) },
                    label = { Text(strings.assigneeLabel) },
                    placeholder = { Text(strings.assigneePlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wo_detail_assignee_input")
                )

                OutlinedTextField(
                    value = resolutionNotes,
                    onValueChange = { resolutionNotes = it.take(1000) },
                    label = { Text(strings.resolutionNotesLabel) },
                    placeholder = { Text(strings.resolutionNotesPlaceholder) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wo_detail_resolution_input")
                )

                // Live Prerequisite Gate Checklist Card
                when (currentStatus) {
                    WorkOrderStatus.OPEN -> {
                        GateChecklistCard(
                            title = strings.gateRequirementsTitle,
                            readyMessage = if (hasContractor && hasTechnician) strings.gateReadyToStart else null,
                            items = listOf(
                                GateRequirement(strings.gateNeedsContractor, hasContractor),
                                GateRequirement(strings.gateNeedsTechnician, hasTechnician)
                            ),
                            successColor = statusColors.operational,
                            warningColor = statusColors.warning
                        )
                    }
                    WorkOrderStatus.IN_PROGRESS -> {
                        GateChecklistCard(
                            title = strings.gateRequirementsTitle,
                            readyMessage = if (hasAfterPhoto && hasResolutionNotes) strings.gateReadyToResolve else null,
                            items = listOf(
                                GateRequirement(strings.gateNeedsAfterPhoto, hasAfterPhoto),
                                GateRequirement(strings.gateNeedsResolutionNotes, hasResolutionNotes)
                            ),
                            successColor = statusColors.operational,
                            warningColor = statusColors.warning
                        )
                    }
                    WorkOrderStatus.RESOLVED -> {
                        Surface(
                            color = statusColors.operationalContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = statusColors.operational,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.gateReadyToClose,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColors.operational
                                )
                            }
                        }
                    }
                    WorkOrderStatus.CLOSED -> Unit
                }

                // Gated Stage Transition Actions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (currentStatus) {
                        WorkOrderStatus.OPEN -> {
                            Button(
                                onClick = {
                                    onUpdate(
                                        WorkOrderStatus.IN_PROGRESS,
                                        assignee.trim(),
                                        effectiveContractorName,
                                        effectiveContractorScope,
                                        resolutionNotes.trim()
                                    )
                                },
                                enabled = canStartWork,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wo_start_work_button")
                            ) {
                                Icon(
                                    imageVector = if (canStartWork) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.startWorkAction, fontWeight = FontWeight.Bold)
                            }
                        }
                        WorkOrderStatus.IN_PROGRESS -> {
                            Button(
                                onClick = {
                                    onUpdate(
                                        WorkOrderStatus.RESOLVED,
                                        assignee.trim(),
                                        effectiveContractorName,
                                        effectiveContractorScope,
                                        resolutionNotes.trim()
                                    )
                                },
                                enabled = canMarkResolved,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wo_resolve_button")
                            ) {
                                Icon(
                                    imageVector = if (canMarkResolved) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.markResolvedAction, fontWeight = FontWeight.Bold)
                            }
                        }
                        WorkOrderStatus.RESOLVED -> {
                            Button(
                                onClick = {
                                    onUpdate(
                                        WorkOrderStatus.CLOSED,
                                        assignee.trim(),
                                        effectiveContractorName,
                                        effectiveContractorScope,
                                        resolutionNotes.trim()
                                    )
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wo_close_button")
                            ) {
                                Icon(Icons.Filled.TaskAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.closeTicketAction, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdate(
                                        WorkOrderStatus.IN_PROGRESS,
                                        assignee.trim(),
                                        effectiveContractorName,
                                        effectiveContractorScope,
                                        resolutionNotes.trim()
                                    )
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.reopenToProgressAction)
                            }
                        }
                        WorkOrderStatus.CLOSED -> Unit
                    }

                    OutlinedButton(
                        onClick = {
                            onUpdate(
                                currentStatus,
                                assignee.trim(),
                                effectiveContractorName,
                                effectiveContractorScope,
                                resolutionNotes.trim()
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wo_save_notes_button")
                    ) {
                        Text(strings.saveChanges)
                    }
                }
            }

            if (canDelete) {
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("wo_delete_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.deleteRecord)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (fullscreenPhoto != null) {
        FullscreenPhotoDialog(
            photo = fullscreenPhoto!!,
            onDismiss = { fullscreenPhoto = null }
        )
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

private data class GateRequirement(
    val label: String,
    val satisfied: Boolean
)

@Composable
private fun GateChecklistCard(
    title: String,
    readyMessage: String?,
    items: List<GateRequirement>,
    successColor: Color,
    warningColor: Color
) {
    val allDone = items.all { it.satisfied }
    Surface(
        color = if (allDone) successColor.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (allDone) successColor.copy(alpha = 0.45f) else warningColor.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (allDone) Icons.Filled.CheckCircle else Icons.Filled.Info,
                    contentDescription = null,
                    tint = if (allDone) successColor else warningColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = readyMessage ?: title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (allDone) successColor else MaterialTheme.colorScheme.onSurface
                )
            }
            items.forEach { req ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (req.satisfied) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (req.satisfied) successColor else warningColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = req.label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (req.satisfied) FontWeight.Medium else FontWeight.SemiBold,
                        color = if (req.satisfied) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
