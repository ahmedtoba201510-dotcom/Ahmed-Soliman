package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.ContractorCatalog
import com.example.data.ContractorScope
import com.example.data.MainFaultCategory
import com.example.data.MaintenanceContractor
import com.example.data.RegionalBranchCatalog
import com.example.data.StoreBranch
import com.example.data.TicketPhoto
import com.example.data.WorkOrderStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.media.PhotoProcessor
import com.example.ui.theme.JetBrainsMonoFontFamily

fun MainFaultCategory.icon(): ImageVector = when (this) {
    MainFaultCategory.MEP -> Icons.Filled.Bolt
    MainFaultCategory.CIVIL_WORK -> Icons.Filled.Construction
    MainFaultCategory.FIRE_PROTECTION -> Icons.Filled.LocalFireDepartment
    MainFaultCategory.SIGNAGE -> Icons.Filled.Signpost
}

fun mainCategoryColors(category: MainFaultCategory): Pair<Color, Color> = when (category) {
    MainFaultCategory.MEP -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
    MainFaultCategory.CIVIL_WORK -> Color(0xFFFEF3C7) to Color(0xFFB45309)
    MainFaultCategory.FIRE_PROTECTION -> Color(0xFFFEE2E2) to Color(0xFFDC2626)
    MainFaultCategory.SIGNAGE -> Color(0xFFEDE9FE) to Color(0xFF6D28D9)
}

fun ContractorScope.icon(): ImageVector = when (this) {
    ContractorScope.COLD_ROOMS -> Icons.Filled.AcUnit
    ContractorScope.GENERAL_MAINTENANCE -> Icons.Filled.Handyman
    ContractorScope.FIRE_MAINTENANCE -> Icons.Filled.LocalFireDepartment
    ContractorScope.SIGNAGE_MAINTENANCE -> Icons.Filled.Signpost
}

fun contractorScopeColors(scope: ContractorScope): Pair<Color, Color> = when (scope) {
    ContractorScope.COLD_ROOMS -> Color(0xFFE0F2FE) to Color(0xFF0284C7)
    ContractorScope.GENERAL_MAINTENANCE -> Color(0xFFD1FAE5) to Color(0xFF047857)
    ContractorScope.FIRE_MAINTENANCE -> Color(0xFFFEE2E2) to Color(0xFFDC2626)
    ContractorScope.SIGNAGE_MAINTENANCE -> Color(0xFFEDE9FE) to Color(0xFF6D28D9)
}

@Composable
fun ContractorBadge(
    contractorName: String?,
    contractorScope: ContractorScope?,
    modifier: Modifier = Modifier
) {
    if (contractorName.isNullOrBlank()) return
    val resolvedScope = contractorScope ?: ContractorCatalog.findByName(contractorName)?.scope
    val (bg, fg) = if (resolvedScope != null) {
        contractorScopeColors(resolvedScope)
    } else {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = resolvedScope?.icon() ?: Icons.Filled.Engineering,
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = contractorName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ContractorSelectorSection(
    recommendedScope: ContractorScope,
    selectedContractor: MaintenanceContractor?,
    showAllContractors: Boolean,
    onToggleShowAll: (Boolean) -> Unit,
    onSelectContractor: (MaintenanceContractor) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val (scopeBg, scopeFg) = contractorScopeColors(recommendedScope)

    val displayedContractors = remember(recommendedScope, showAllContractors) {
        if (showAllContractors) ContractorCatalog.contractors
        else ContractorCatalog.contractorsForScope(recommendedScope)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.selectContractorLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (enabled) {
                TextButton(
                    onClick = { onToggleShowAll(!showAllContractors) },
                    modifier = Modifier.testTag("toggle_all_contractors")
                ) {
                    Text(
                        text = if (showAllContractors) strings.showRecommendedOnlyToggle else strings.showAllContractorsToggle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Smart-matched Scope Banner
        Surface(
            color = scopeBg.copy(alpha = 0.72f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, scopeFg.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = recommendedScope.icon(),
                    contentDescription = null,
                    tint = scopeFg,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.recommendedContractorsLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = scopeFg.copy(alpha = 0.85f)
                    )
                    Text(
                        text = recommendedScope.label(isArabic),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scopeFg
                    )
                }
            }
        }

        // Contractor Selection Cards
        displayedContractors.forEach { contractor ->
            val isSelected = selectedContractor?.id == contractor.id
            val (cBg, cFg) = contractorScopeColors(contractor.scope)
            val isRecommended = contractor.scope == recommendedScope
            Surface(
                onClick = { if (enabled) onSelectContractor(contractor) },
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) cBg else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) cFg else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contractor_option_${contractor.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = contractor.scope.icon(),
                                contentDescription = null,
                                tint = cFg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = contractor.displayName(isArabic),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) cFg else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (showAllContractors && isRecommended) {
                                    Surface(
                                        color = cFg.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = contractor.scope.shortLabel(isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = contractor.specialty(isArabic),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) cFg else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4-Step Gated Progress Stepper for Ticket Creation Wizard.
 * Future steps remain locked until preceding steps pass validation.
 */
@Composable
fun WizardStepProgressBar(
    currentStep: Int,
    highestUnlockedStep: Int,
    stepLabels: List<String>,
    onStepSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stepLabels.forEachIndexed { index, label ->
            val stepNum = index + 1
            val isActive = stepNum == currentStep
            val isCompleted = stepNum < currentStep
            val isUnlocked = stepNum <= highestUnlockedStep

            val containerColor = when {
                isActive -> MaterialTheme.colorScheme.primary
                isCompleted -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
            val contentColor = when {
                isActive -> MaterialTheme.colorScheme.onPrimary
                isCompleted -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            }

            Surface(
                onClick = { if (isUnlocked) onStepSelected(stepNum) },
                enabled = isUnlocked,
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                border = BorderStroke(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = when {
                        isActive -> MaterialTheme.colorScheme.primary
                        isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("wizard_step_pill_$stepNum")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isActive -> Color.White.copy(alpha = 0.22f)
                                    isCompleted -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isCompleted -> Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            !isUnlocked -> Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(11.dp)
                            )
                            else -> Text(
                                text = stepNum.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = contentColor
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive || isCompleted) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 4-Stage Sequential Repair Lifecycle Bar for Ticket Detail Sheet:
 * 1. Open -> 2. In Progress -> 3. Resolved -> 4. Closed
 */
@Composable
fun RepairLifecycleStageBar(
    currentStatus: WorkOrderStatus,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val stages = listOf(
        WorkOrderStatus.OPEN,
        WorkOrderStatus.IN_PROGRESS,
        WorkOrderStatus.RESOLVED,
        WorkOrderStatus.CLOSED
    )
    val activeIndex = stages.indexOf(currentStatus).coerceAtLeast(0)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stages.forEachIndexed { idx, stage ->
            val isDone = idx < activeIndex || (stage == WorkOrderStatus.CLOSED && currentStatus == WorkOrderStatus.CLOSED)
            val isCurrent = idx == activeIndex && currentStatus != WorkOrderStatus.CLOSED
            val isLocked = idx > activeIndex
            val (bg, fg) = statusColors(stage)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isCurrent -> bg
                    isDone -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = when {
                        isCurrent -> fg
                        isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isDone -> Icons.Filled.Check
                            isLocked -> Icons.Filled.Lock
                            else -> Icons.Filled.Engineering
                        },
                        contentDescription = null,
                        tint = when {
                            isCurrent -> fg
                            isDone -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stage.label(strings),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent || isDone) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isCurrent -> fg
                            isDone -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MainCategoryBadge(
    category: MainFaultCategory,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val (bg, fg) = mainCategoryColors(category)
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = category.icon(),
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = category.shortLabel(isArabic),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RegionBranchFilterBar(
    selectedRegion: String?,
    selectedBranchCode: String?,
    onSelectRegion: (String?) -> Unit,
    onSelectBranch: (StoreBranch?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    var showBranchDialog by remember { mutableStateOf(false) }

    val activeBranch = remember(selectedBranchCode) {
        RegionalBranchCatalog.findBranch(selectedBranchCode)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Horizontal Region Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedRegion == null,
                onClick = {
                    onSelectRegion(null)
                    onSelectBranch(null)
                },
                label = { Text("${strings.allRegions} (${RegionalBranchCatalog.branches.size})") },
                modifier = Modifier.testTag("region_filter_all")
            )
            RegionalBranchCatalog.regions.forEach { region ->
                val isSelected = selectedRegion.equals(region.name, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isSelected) {
                            onSelectRegion(null)
                            onSelectBranch(null)
                        } else {
                            onSelectRegion(region.name)
                        }
                    },
                    label = { Text("${region.displayName(isArabic)} (${region.branches.size})") },
                    modifier = Modifier.testTag("region_filter_${region.name.lowercase().replace(" ", "_")}")
                )
            }
        }

        // Branch Selector Strip
        Surface(
            onClick = { showBranchDialog = true },
            shape = RoundedCornerShape(14.dp),
            color = if (activeBranch != null) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                1.dp,
                if (activeBranch != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("branch_filter_selector")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = activeBranch?.fullLabel(isArabic)
                            ?: if (selectedRegion != null) {
                                "${RegionalBranchCatalog.regionDisplayName(selectedRegion, isArabic)} — ${strings.allBranches}"
                            } else {
                                "${strings.allBranches} (${RegionalBranchCatalog.branches.size})"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (activeBranch != null) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeBranch != null) {
                        IconButton(
                            onClick = { onSelectBranch(null) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.close,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showBranchDialog) {
        BranchPickerDialog(
            initialRegion = selectedRegion,
            selectedBranchCode = selectedBranchCode,
            allowAllBranchesOption = true,
            onSelectBranch = { branch ->
                onSelectBranch(branch)
                showBranchDialog = false
            },
            onDismiss = { showBranchDialog = false }
        )
    }
}

@Composable
fun BranchSelectorField(
    selectedBranch: StoreBranch?,
    initialRegion: String?,
    onSelectBranch: (StoreBranch) -> Unit,
    modifier: Modifier = Modifier,
    isRequired: Boolean = true
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = strings.selectBranchLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (selectedBranch != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("form_branch_selector_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = if (selectedBranch != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selectedBranch != null) {
                        Column {
                            Text(
                                text = selectedBranch.displayTitle(),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = RegionalBranchCatalog.regionDisplayName(selectedBranch.region, isArabic),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Text(
                            text = if (isRequired) strings.selectBranchLabel else strings.allBranches,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showPicker) {
        BranchPickerDialog(
            initialRegion = selectedBranch?.region ?: initialRegion,
            selectedBranchCode = selectedBranch?.code,
            allowAllBranchesOption = false,
            onSelectBranch = { branch ->
                if (branch != null) onSelectBranch(branch)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
fun BranchPickerDialog(
    initialRegion: String?,
    selectedBranchCode: String?,
    allowAllBranchesOption: Boolean,
    onSelectBranch: (StoreBranch?) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    var regionFilter by remember { mutableStateOf(initialRegion) }
    var search by remember { mutableStateOf("") }

    val filteredBranches = remember(regionFilter, search) {
        val q = search.trim().lowercase()
        RegionalBranchCatalog.branchesForRegion(regionFilter).filter { branch ->
            q.isEmpty() ||
                branch.code.lowercase().contains(q) ||
                branch.name.lowercase().contains(q) ||
                branch.region.lowercase().contains(q) ||
                branch.regionAr.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.branchDirectoryTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.searchBranchHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = regionFilter == null,
                        onClick = { regionFilter = null },
                        label = { Text(strings.allRegions) }
                    )
                    RegionalBranchCatalog.regions.forEach { reg ->
                        FilterChip(
                            selected = regionFilter.equals(reg.name, ignoreCase = true),
                            onClick = { regionFilter = if (regionFilter == reg.name) null else reg.name },
                            label = { Text("${reg.displayName(isArabic)} (${reg.branches.size})") }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (allowAllBranchesOption) {
                        item(key = "all_branches_opt") {
                            Surface(
                                onClick = { onSelectBranch(null) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedBranchCode == null) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.allBranches,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (selectedBranchCode == null) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    items(filteredBranches, key = { it.code }) { branch ->
                        val isSelected = selectedBranchCode.equals(branch.code, ignoreCase = true)
                        Surface(
                            onClick = { onSelectBranch(branch) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = branch.code,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${branch.name} • ${RegionalBranchCatalog.regionDisplayName(branch.region, isArabic)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}

/**
 * Local photo attachment picker (Gallery multi-select + Camera capture) used during ticket creation.
 */
@Composable
fun LocalPhotoAttachmentStrip(
    title: String,
    photoUris: List<Uri>,
    maxPhotos: Int,
    onAddUris: (List<Uri>) -> Unit,
    onRemoveUri: (Uri) -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxPhotos.coerceAtLeast(2))
    ) { uris ->
        if (uris.isNotEmpty()) onAddUris(uris)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAddUris(listOf(uri))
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
            onPermissionDenied()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$title (${photoUris.size}/$maxPhotos)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = strings.photosLimitHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (photoUris.size < maxPhotos) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("photo_gallery_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addFromGallery, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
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
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("photo_camera_button")
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.takePhoto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (photoUris.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                photoUris.forEach { uri ->
                    LocalUriPhotoThumbnail(
                        uri = uri,
                        onRemove = { onRemoveUri(uri) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalUriPhotoThumbnail(
    uri: Uri,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uri) {
        bitmap = PhotoProcessor.decodeUriThumbnail(context, uri, 320)
    }

    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.Center),
                strokeWidth = 2.dp
            )
        }

        Surface(
            onClick = onRemove,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Synced Cloud Photo Strip (used for Before & After galleries in Ticket Detail Sheet).
 */
@Composable
fun SyncedPhotoGalleryStrip(
    photos: List<TicketPhoto>,
    emptyText: String,
    canDeletePhoto: (TicketPhoto) -> Boolean,
    onDeletePhoto: (TicketPhoto) -> Unit,
    onViewPhoto: (TicketPhoto) -> Unit,
    modifier: Modifier = Modifier
) {
    if (photos.isEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
            )
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        photos.forEach { photo ->
            val bitmap = remember(photo.id, photo.imageBase64) {
                PhotoProcessor.decodeBase64Bitmap(photo.id, photo.imageBase64)
            }
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onViewPhoto(photo) }
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = photo.stage,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (canDeletePhoto(photo)) {
                    Surface(
                        onClick = { onDeletePhoto(photo) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Delete",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FullscreenPhotoDialog(
    photo: TicketPhoto,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val bitmap = remember(photo.id, photo.imageBase64) {
        PhotoProcessor.decodeBase64Bitmap(photo.id, photo.imageBase64)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = photo.stage,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (photo.stage == "after") strings.afterPhotosTitle else strings.beforePhotosTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${photo.uploadedByName} • ${formatTimestamp(photo.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.close,
                        tint = Color.White
                    )
                }
            }
        }
    }
}
