package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContractorCatalog
import com.example.data.FaultCatalog
import com.example.data.MainFaultCategory
import com.example.data.PhotoStage
import com.example.data.StoreBranch
import com.example.data.TicketPhoto
import com.example.data.UiState
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ContractorBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MainCategoryBadge
import com.example.ui.components.RegionBranchFilterBar
import com.example.ui.components.StatusPill
import com.example.ui.components.icon
import com.example.ui.components.label
import com.example.ui.components.priorityColors
import com.example.ui.components.statusColors

@Composable
fun WorkOrdersScreen(
    workOrdersState: UiState<List<WorkOrder>>,
    photosByWorkOrder: Map<String, List<TicketPhoto>>,
    selectedRegion: String?,
    selectedBranchCode: String?,
    selectedContractor: String?,
    onSelectRegion: (String?) -> Unit,
    onSelectBranch: (StoreBranch?) -> Unit,
    onSelectContractor: (String?) -> Unit,
    onSelectWorkOrder: (WorkOrder) -> Unit,
    onCreateClick: () -> Unit,
    onOpenExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedPillar by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Regional Filter + Search + Pillar, Contractor & Status Chips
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchWorkOrdersHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("work_orders_search_input")
                )
                OutlinedButton(
                    onClick = onOpenExportClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("wo_open_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = strings.exportReportsTitle,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Main Pillar Filter Row (MEP / Civil Work / Fire Protection / Signage)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedPillar == null,
                    onClick = { selectedPillar = null },
                    label = { Text(strings.allCategories) },
                    modifier = Modifier.testTag("wo_pillar_all")
                )
                MainFaultCategory.entries.forEach { pillar ->
                    FilterChip(
                        selected = selectedPillar == pillar.wireValue,
                        onClick = {
                            selectedPillar = if (selectedPillar == pillar.wireValue) null else pillar.wireValue
                        },
                        leadingIcon = {
                            Icon(pillar.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(pillar.shortLabel(isArabic)) },
                        modifier = Modifier.testTag("wo_pillar_${pillar.wireValue}")
                    )
                }
            }

            // Contractor Filter Row (FTC, EPTA, Qanater, Al Nahid, Protection Plan, Semat)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedContractor == null,
                    onClick = { onSelectContractor(null) },
                    leadingIcon = {
                        Icon(Icons.Filled.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(strings.allContractors) },
                    modifier = Modifier.testTag("wo_contractor_all")
                )
                ContractorCatalog.contractors.forEach { contractor ->
                    val isSelected = selectedContractor.equals(contractor.name, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSelectContractor(if (isSelected) null else contractor.name)
                        },
                        leadingIcon = {
                            Icon(contractor.scope.icon(), contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        label = { Text(contractor.name) },
                        modifier = Modifier.testTag("wo_contractor_${contractor.id}")
                    )
                }
            }

            // Status Filter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text(strings.statusAll) },
                    modifier = Modifier.testTag("wo_filter_all")
                )
                WorkOrderStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStatus == st.wireValue,
                        onClick = {
                            selectedStatus = if (selectedStatus == st.wireValue) null else st.wireValue
                        },
                        label = { Text(st.label(strings)) },
                        modifier = Modifier.testTag("wo_filter_${st.wireValue}")
                    )
                }
            }
        }

        when (workOrdersState) {
            is UiState.Loading -> LoadingStateBox()
            is UiState.Error -> BoxPadding { ErrorStateCard(workOrdersState.message) }
            is UiState.Success -> {
                val filtered = remember(workOrdersState.data, searchQuery, selectedStatus, selectedPillar, isArabic) {
                    val q = searchQuery.trim().lowercase()
                    workOrdersState.data.filter { wo ->
                        val statusMatch = selectedStatus == null || wo.status == selectedStatus
                        val pillarMatch = selectedPillar == null || wo.mainCategoryEnum().wireValue == selectedPillar
                        val queryMatch = q.isEmpty() ||
                            wo.title.lowercase().contains(q) ||
                            wo.ticketNumber.lowercase().contains(q) ||
                            wo.location.lowercase().contains(q) ||
                            (wo.branchCode?.lowercase()?.contains(q) == true) ||
                            (wo.branchName?.lowercase()?.contains(q) == true) ||
                            (wo.region?.lowercase()?.contains(q) == true) ||
                            (wo.assigneeName?.lowercase()?.contains(q) == true) ||
                            (wo.contractorName?.lowercase()?.contains(q) == true) ||
                            FaultCatalog.resolveLabels(wo.selectedFaults, isArabic).any { it.lowercase().contains(q) }
                        statusMatch && pillarMatch && queryMatch
                    }.sortedWith(
                        compareBy<WorkOrder> { if (it.statusEnum() == WorkOrderStatus.CLOSED) 1 else 0 }
                            .thenBy { it.priorityEnum().sortWeight }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }

                if (filtered.isEmpty()) {
                    BoxPadding {
                        EmptyStateCard(
                            icon = Icons.Filled.Build,
                            title = strings.emptyWorkOrdersTitle,
                            body = strings.emptyWorkOrdersBody,
                            actionLabel = strings.quickReportFault,
                            onAction = onCreateClick
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { wo ->
                            val woPhotos = photosByWorkOrder[wo.id].orEmpty()
                            val beforeCount = maxOf(wo.beforePhotoCount, woPhotos.count { it.stageEnum() == PhotoStage.BEFORE })
                            val afterCount = maxOf(wo.afterPhotoCount, woPhotos.count { it.stageEnum() == PhotoStage.AFTER })
                            WorkOrderListCard(
                                workOrder = wo,
                                beforePhotoCount = beforeCount,
                                afterPhotoCount = afterCount,
                                onClick = { onSelectWorkOrder(wo) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxPadding(content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        content()
    }
}

@Composable
private fun WorkOrderListCard(
    workOrder: WorkOrder,
    beforePhotoCount: Int,
    afterPhotoCount: Int,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val (prioBg, prioFg) = priorityColors(workOrder.priorityEnum())
    val (stBg, stFg) = statusColors(workOrder.statusEnum())
    val faultSummary = remember(workOrder.selectedFaults, workOrder.title, isArabic) {
        if (workOrder.selectedFaults.isNotEmpty()) {
            FaultCatalog.buildSummaryTitle(workOrder.selectedFaults, isArabic)
        } else {
            workOrder.title
        }
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("work_order_card_${workOrder.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                text = faultSummary,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = workOrder.branchDisplayLabel(isArabic),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!workOrder.assigneeName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = workOrder.assigneeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Contractor badge, photo counts & asset chip row
            if (!workOrder.contractorName.isNullOrBlank() || beforePhotoCount > 0 || afterPhotoCount > 0 || !workOrder.assetName.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!workOrder.contractorName.isNullOrBlank()) {
                        ContractorBadge(
                            contractorName = workOrder.contractorName,
                            contractorScope = workOrder.contractorScopeEnum()
                        )
                    }
                    if (beforePhotoCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${strings.beforeBadge}: $beforePhotoCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (afterPhotoCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${strings.afterBadge}: $afterPhotoCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (!workOrder.assetName.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PrecisionManufacturing,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = workOrder.assetName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
