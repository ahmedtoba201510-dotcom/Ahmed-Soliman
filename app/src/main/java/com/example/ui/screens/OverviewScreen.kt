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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MainFaultCategory
import com.example.data.PreventiveSchedule
import com.example.data.RegionalBranchCatalog
import com.example.data.StoreBranch
import com.example.data.UiState
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.example.data.Workspace
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.ContractorBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MainCategoryBadge
import com.example.ui.components.RegionBranchFilterBar
import com.example.ui.components.StatusPill
import com.example.ui.components.contractorScopeColors
import com.example.ui.components.formatRelativeDue
import com.example.ui.components.icon
import com.example.ui.components.label
import com.example.ui.components.mainCategoryColors
import com.example.ui.components.priorityColors
import com.example.ui.components.statusColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import com.example.viewmodel.DashboardKpis

@Composable
fun OverviewScreen(
    workspace: Workspace,
    kpis: DashboardKpis,
    workOrdersState: UiState<List<WorkOrder>>,
    pmSchedulesState: UiState<List<PreventiveSchedule>>,
    selectedRegion: String?,
    selectedBranchCode: String?,
    onSelectRegion: (String?) -> Unit,
    onSelectBranch: (StoreBranch?) -> Unit,
    onSelectContractor: (String) -> Unit,
    onOpenExportSheet: () -> Unit,
    onOpenWorkOrdersTab: () -> Unit,
    onOpenPreventiveTab: () -> Unit,
    onOpenAssetsTab: () -> Unit,
    onSelectWorkOrder: (WorkOrder) -> Unit,
    onSelectPmSchedule: (PreventiveSchedule) -> Unit,
    onOpenWorkspaceSheet: () -> Unit,
    onReportFaultClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val statusColors = LocalStatusColors.current

    val urgentOrders = ((workOrdersState as? UiState.Success)?.data.orEmpty())
        .filter {
            val st = it.statusEnum()
            st == WorkOrderStatus.OPEN || st == WorkOrderStatus.IN_PROGRESS
        }
        .sortedBy { it.priorityEnum().sortWeight }
        .take(4)

    val upcomingSchedules = ((pmSchedulesState as? UiState.Success)?.data.orEmpty())
        .sortedBy { it.nextDueEpochMs }
        .take(4)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dark Store Operations Hero Banner
        item(key = "hero_banner") {
            Card(
                onClick = onOpenWorkspaceSheet,
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F4C5C)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overview_workspace_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_darkstore_hero_1796594630961),
                        contentDescription = workspace.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEB0A3642),
                                        Color(0xBF0F4C5C),
                                        Color(0x700A3642)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = strings.syncedWithCloud,
                                        tint = Color(0xFF8FF3CC),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${RegionalBranchCatalog.branches.size} ${if (isArabic) "فرعاً" else "Branches"} • ${strings.syncedWithCloud}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                color = Color(0xFFD97706),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = workspace.inviteCode,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = workspace.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!workspace.location.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = workspace.location,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${workspace.memberUids.size} ${strings.membersCountSuffix}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Global Region -> Branch Filter Bar
        item(key = "region_branch_filter") {
            RegionBranchFilterBar(
                selectedRegion = selectedRegion,
                selectedBranchCode = selectedBranchCode,
                onSelectRegion = onSelectRegion,
                onSelectBranch = onSelectBranch
            )
        }

        // Export PDF & Excel Dashboard Banner
        item(key = "export_card") {
            Card(
                onClick = onOpenExportSheet,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overview_export_reports_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.exportReportsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "PDF + Photos • Excel (.xlsx) Dashboard",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Button(
                        onClick = onOpenExportSheet,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("overview_export_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "تصدير" else "Export", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2x2 KPI Bento Grid
        item(key = "kpi_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = strings.kpiOpenFaults,
                        value = kpis.openFaults.toString(),
                        icon = Icons.Filled.Build,
                        accentColor = statusColors.inProgress,
                        accentContainer = statusColors.inProgressContainer,
                        onClick = onOpenWorkOrdersTab,
                        modifier = Modifier.weight(1f),
                        testTag = "kpi_open_faults"
                    )
                    KpiCard(
                        label = strings.kpiUrgentTickets,
                        value = kpis.urgentTickets.toString(),
                        icon = Icons.Filled.PriorityHigh,
                        accentColor = statusColors.emergency,
                        accentContainer = statusColors.emergencyContainer,
                        onClick = onOpenWorkOrdersTab,
                        modifier = Modifier.weight(1f),
                        testTag = "kpi_urgent_tickets"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = strings.kpiPmDue,
                        value = kpis.pmDueSoon.toString(),
                        icon = Icons.Filled.EventRepeat,
                        accentColor = statusColors.warning,
                        accentContainer = statusColors.warningContainer,
                        onClick = onOpenPreventiveTab,
                        modifier = Modifier.weight(1f),
                        testTag = "kpi_pm_due"
                    )
                    KpiCard(
                        label = strings.kpiOperationalAssets,
                        value = "${kpis.operationalAssets}/${kpis.totalAssets}",
                        icon = Icons.Filled.PrecisionManufacturing,
                        accentColor = statusColors.operational,
                        accentContainer = statusColors.operationalContainer,
                        onClick = onOpenAssetsTab,
                        modifier = Modifier.weight(1f),
                        testTag = "kpi_operational_assets"
                    )
                }
            }
        }

        // 4-Category Breakdown Card (MEP / Civil Work / Fire Protection / Signage)
        item(key = "pillar_breakdown") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.categoryBreakdownTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val total = kpis.totalTickets.coerceAtLeast(1)
                    val rows = listOf(
                        Triple(MainFaultCategory.MEP, kpis.mepCount, mainCategoryColors(MainFaultCategory.MEP)),
                        Triple(MainFaultCategory.CIVIL_WORK, kpis.civilCount, mainCategoryColors(MainFaultCategory.CIVIL_WORK)),
                        Triple(MainFaultCategory.FIRE_PROTECTION, kpis.fireCount, mainCategoryColors(MainFaultCategory.FIRE_PROTECTION)),
                        Triple(MainFaultCategory.SIGNAGE, kpis.signageCount, mainCategoryColors(MainFaultCategory.SIGNAGE))
                    )
                    rows.forEach { (pillar, count, colors) ->
                        val fraction = if (kpis.totalTickets == 0) 0f else count.toFloat() / total.toFloat()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = pillar.icon(),
                                        contentDescription = null,
                                        tint = colors.second,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = pillar.shortLabel(isArabic),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "$count (${(fraction * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.second
                                )
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = colors.second,
                                trackColor = colors.first
                            )
                        }
                    }
                }
            }
        }

        // Contractor Workload Breakdown Card (FTC, EPTA, Qanater, Al Nahid, Protection Plan, Semat)
        if (kpis.contractorStats.isNotEmpty()) {
            item(key = "contractor_workload") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.contractorWorkloadTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        kpis.contractorStats.forEach { stat ->
                            val (cBg, cFg) = contractorScopeColors(stat.contractor.scope)
                            Surface(
                                onClick = { onSelectContractor(stat.contractor.name) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("overview_contractor_${stat.contractor.id}")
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(cBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = stat.contractor.scope.icon(),
                                                contentDescription = null,
                                                tint = cFg,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = stat.contractor.displayName(isArabic),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stat.contractor.scope.shortLabel(isArabic),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cFg
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(
                                            text = "${stat.activeTickets} ${strings.statusOpen}",
                                            containerColor = if (stat.activeTickets > 0) statusColors.warningContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (stat.activeTickets > 0) statusColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        StatusPill(
                                            text = stat.totalTickets.toString(),
                                            containerColor = cBg,
                                            contentColor = cFg,
                                            monospace = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Active Branches Card
        if (kpis.topBranches.isNotEmpty()) {
            item(key = "top_branches") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.topBranchesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        kpis.topBranches.forEach { stat ->
                            Surface(
                                onClick = {
                                    RegionalBranchCatalog.findBranch(stat.branchCode)?.let(onSelectBranch)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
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
                                        Column {
                                            Text(
                                                text = "${stat.branchCode} • ${stat.branchName}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = RegionalBranchCatalog.regionDisplayName(stat.region, isArabic),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(
                                            text = "${stat.activeTickets} ${strings.statusOpen}",
                                            containerColor = statusColors.warningContainer,
                                            contentColor = statusColors.warning
                                        )
                                        StatusPill(
                                            text = stat.totalTickets.toString(),
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            monospace = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Priority Work Orders Header
        item(key = "urgent_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.urgentWorkOrdersSection,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onOpenWorkOrdersTab) {
                    Text(strings.viewAll)
                }
            }
        }

        when (workOrdersState) {
            is UiState.Loading -> item(key = "wo_loading") { LoadingStateBox() }
            is UiState.Error -> item(key = "wo_error") { ErrorStateCard(workOrdersState.message) }
            is UiState.Success -> {
                if (urgentOrders.isEmpty()) {
                    item(key = "wo_empty") {
                        EmptyStateCard(
                            icon = Icons.Filled.CheckCircle,
                            title = strings.noUrgentFaultsTitle,
                            body = strings.noUrgentFaultsBody,
                            actionLabel = strings.quickReportFault,
                            onAction = onReportFaultClick
                        )
                    }
                } else {
                    items(urgentOrders, key = { "dash_wo_${it.id}" }) { wo ->
                        OverviewWorkOrderItem(
                            workOrder = wo,
                            onClick = { onSelectWorkOrder(wo) }
                        )
                    }
                }
            }
        }

        // Upcoming Preventive Maintenance Header
        item(key = "pm_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.upcomingPmSection,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onOpenPreventiveTab) {
                    Text(strings.viewAll)
                }
            }
        }

        when (pmSchedulesState) {
            is UiState.Loading -> item(key = "pm_loading") { LoadingStateBox() }
            is UiState.Error -> item(key = "pm_error") { ErrorStateCard(pmSchedulesState.message) }
            is UiState.Success -> {
                if (upcomingSchedules.isEmpty()) {
                    item(key = "pm_empty") {
                        EmptyStateCard(
                            icon = Icons.Filled.EventRepeat,
                            title = strings.noUpcomingPmTitle,
                            body = strings.noUpcomingPmBody,
                            actionLabel = strings.newPmScheduleTitle,
                            onAction = onOpenPreventiveTab
                        )
                    }
                } else {
                    items(upcomingSchedules, key = { "dash_pm_${it.id}" }) { schedule ->
                        OverviewPmItem(
                            schedule = schedule,
                            onClick = { onSelectPmSchedule(schedule) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewWorkOrderItem(
    workOrder: WorkOrder,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val (prioBg, prioFg) = priorityColors(workOrder.priorityEnum())
    val (stBg, stFg) = statusColors(workOrder.statusEnum())

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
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
                StatusPill(
                    text = workOrder.priorityEnum().label(strings),
                    containerColor = prioBg,
                    contentColor = prioFg
                )
                StatusPill(
                    text = workOrder.statusEnum().label(strings),
                    containerColor = stBg,
                    contentColor = stFg
                )
            }
            Text(
                text = workOrder.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = workOrder.branchDisplayLabel(isArabic),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!workOrder.contractorName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    ContractorBadge(
                        contractorName = workOrder.contractorName,
                        contractorScope = workOrder.contractorScopeEnum()
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewPmItem(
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    CategoryIconBadge(category = schedule.categoryEnum())
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = schedule.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${schedule.location} • ${schedule.frequencyEnum().label(strings)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    text = dueText,
                    containerColor = if (overdue) sc.emergencyContainer else sc.warningContainer,
                    contentColor = if (overdue) sc.emergency else sc.warning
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
        }
    }
}
