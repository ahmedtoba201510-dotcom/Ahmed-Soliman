package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.data.Asset
import com.example.data.AssetCondition
import com.example.data.MaintenanceCategory
import com.example.data.RegionalBranchCatalog
import com.example.data.StoreBranch
import com.example.data.UiState
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.example.i18n.LocalStrings
import com.example.ui.components.BranchSelectorField
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.RegionBranchFilterBar
import com.example.ui.components.StatusPill
import com.example.ui.components.conditionColors
import com.example.ui.components.label
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors

@Composable
fun AssetsScreen(
    assetsState: UiState<List<Asset>>,
    workOrders: List<WorkOrder>,
    selectedRegion: String?,
    selectedBranchCode: String?,
    onSelectRegion: (String?) -> Unit,
    onSelectBranch: (StoreBranch?) -> Unit,
    onSelectAsset: (Asset) -> Unit,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCondition by rememberSaveable { mutableStateOf<String?>(null) }

    val openFaultsByAsset = remember(workOrders) {
        workOrders
            .filter {
                val st = it.statusEnum()
                !it.assetId.isNullOrBlank() && (st == WorkOrderStatus.OPEN || st == WorkOrderStatus.IN_PROGRESS)
            }
            .groupingBy { it.assetId!! }
            .eachCount()
    }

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

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchAssetsHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assets_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCondition == null,
                    onClick = { selectedCondition = null },
                    label = { Text(strings.condAll) },
                    modifier = Modifier.testTag("asset_filter_all")
                )
                AssetCondition.entries.forEach { cond ->
                    FilterChip(
                        selected = selectedCondition == cond.wireValue,
                        onClick = {
                            selectedCondition = if (selectedCondition == cond.wireValue) null else cond.wireValue
                        },
                        label = { Text(cond.label(strings)) },
                        modifier = Modifier.testTag("asset_filter_${cond.wireValue}")
                    )
                }
            }
        }

        when (assetsState) {
            is UiState.Loading -> LoadingStateBox()
            is UiState.Error -> {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    ErrorStateCard(assetsState.message)
                }
            }
            is UiState.Success -> {
                val filtered = remember(assetsState.data, searchQuery, selectedCondition) {
                    val q = searchQuery.trim().lowercase()
                    assetsState.data.filter { asset ->
                        val condMatch = selectedCondition == null || asset.condition == selectedCondition
                        val queryMatch = q.isEmpty() ||
                            asset.assetCode.lowercase().contains(q) ||
                            asset.name.lowercase().contains(q) ||
                            asset.location.lowercase().contains(q) ||
                            (asset.manufacturer?.lowercase()?.contains(q) == true)
                        condMatch && queryMatch
                    }
                }

                if (filtered.isEmpty()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        EmptyStateCard(
                            icon = Icons.Filled.PrecisionManufacturing,
                            title = strings.emptyAssetsTitle,
                            body = strings.emptyAssetsBody,
                            actionLabel = strings.addAssetTitle,
                            onAction = onCreateClick
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { asset ->
                            AssetListCard(
                                asset = asset,
                                openFaultsCount = openFaultsByAsset[asset.id] ?: 0,
                                onClick = { onSelectAsset(asset) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetListCard(
    asset: Asset,
    openFaultsCount: Int,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current
    val (condBg, condFg) = conditionColors(asset.conditionEnum())
    val sc = LocalStatusColors.current

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("asset_card_${asset.id}")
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
                CategoryIconBadge(category = asset.categoryEnum())
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = asset.assetCode,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            monospace = true
                        )
                        StatusPill(
                            text = asset.conditionEnum().label(strings),
                            containerColor = condBg,
                            contentColor = condFg
                        )
                    }
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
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
                        text = listOfNotNull(
                            asset.location,
                            asset.manufacturer?.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (openFaultsCount > 0) {
                    Surface(
                        color = sc.emergencyContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = sc.emergency,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$openFaultsCount ${strings.openFaultsCountLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sc.emergency,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAssetSheet(
    initialRegion: String?,
    initialBranchCode: String?,
    isBusy: Boolean,
    onSubmit: (
        assetCode: String,
        name: String,
        category: MaintenanceCategory,
        branch: StoreBranch?,
        location: String,
        manufacturer: String?,
        modelNumber: String?,
        condition: AssetCondition,
        notes: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedBranch by remember { mutableStateOf(RegionalBranchCatalog.findBranch(initialBranchCode)) }
    var category by remember { mutableStateOf(MaintenanceCategory.REFRIGERATION) }
    var assetCode by remember { mutableStateOf("COLD-01") }
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var manufacturer by remember { mutableStateOf("") }
    var modelNumber by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf(AssetCondition.OPERATIONAL) }
    var notes by remember { mutableStateOf("") }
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
                text = strings.addAssetTitle,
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
                            onClick = {
                                val oldPrefix = category.codePrefix
                                category = cat
                                if (assetCode.startsWith("$oldPrefix-") || assetCode.isBlank()) {
                                    assetCode = "${cat.codePrefix}-01"
                                }
                            },
                            label = { Text(cat.label(strings)) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = assetCode,
                onValueChange = {
                    assetCode = it.uppercase().take(32)
                    validationError = null
                },
                label = { Text(strings.assetCodeLabel) },
                placeholder = { Text(strings.assetCodePlaceholder) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_code_input")
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(120)
                    validationError = null
                },
                label = { Text(strings.assetNameLabel) },
                placeholder = { Text(strings.assetNamePlaceholder) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_name_input")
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
                    .testTag("asset_location_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it.take(80) },
                    label = { Text(strings.manufacturerLabel) },
                    placeholder = { Text(strings.manufacturerPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = modelNumber,
                    onValueChange = { modelNumber = it.take(80) },
                    label = { Text(strings.modelNumberLabel) },
                    placeholder = { Text(strings.modelNumberPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.conditionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssetCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text(cond.label(strings)) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text(strings.notesLabel) },
                placeholder = { Text(strings.notesPlaceholder) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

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
                    if (assetCode.trim().length < 2 || name.trim().length < 2 || effectiveLocation.isEmpty()) {
                        validationError = strings.validationRequiredFields
                    } else {
                        onSubmit(
                            assetCode.trim(),
                            name.trim(),
                            category,
                            selectedBranch,
                            effectiveLocation,
                            manufacturer.trim().ifBlank { null },
                            modelNumber.trim().ifBlank { null },
                            condition,
                            notes.trim().ifBlank { null }
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("asset_submit_button")
            ) {
                Text(strings.registerAssetButton, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailSheet(
    asset: Asset,
    linkedOpenOrders: List<WorkOrder>,
    canDelete: Boolean,
    isBusy: Boolean,
    onUpdateCondition: (condition: AssetCondition, notes: String?) -> Unit,
    onReportFaultForAsset: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCondition by remember(asset.id) { mutableStateOf(asset.conditionEnum()) }
    var notes by remember(asset.id) { mutableStateOf(asset.notes.orEmpty()) }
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = asset.assetCode,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    monospace = true
                )
                val (bg, fg) = conditionColors(selectedCondition)
                StatusPill(
                    text = selectedCondition.label(strings),
                    containerColor = bg,
                    contentColor = fg
                )
            }

            Text(
                text = asset.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${asset.categoryEnum().label(strings)} • ${asset.location}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val specLine = listOfNotNull(
                        asset.manufacturer?.takeIf { it.isNotBlank() },
                        asset.modelNumber?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (specLine.isNotEmpty()) {
                        Text(
                            text = specLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (linkedOpenOrders.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Text(
                            text = "${linkedOpenOrders.size} ${strings.openFaultsCountLabel}: ${
                                linkedOpenOrders.joinToString(", ") { it.ticketNumber }
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.conditionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssetCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = selectedCondition == cond,
                            onClick = { selectedCondition = cond },
                            label = { Text(cond.label(strings)) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text(strings.notesLabel) },
                placeholder = { Text(strings.notesPlaceholder) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onUpdateCondition(selectedCondition, notes.trim()) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("asset_save_condition_button")
            ) {
                Text(strings.saveChanges, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onReportFaultForAsset,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_report_fault_button")
            ) {
                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.reportFaultForAsset)
            }

            if (canDelete) {
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("asset_delete_button")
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
