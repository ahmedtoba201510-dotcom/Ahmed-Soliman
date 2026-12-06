package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContractorCatalog
import com.example.data.MainFaultCategory
import com.example.data.RegionalBranchCatalog
import com.example.data.TicketPhoto
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.example.export.ExcelReportExporter
import com.example.export.PdfReportExporter
import com.example.export.ReportShareHelper
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.RegionBranchFilterBar
import com.example.ui.components.icon
import com.example.ui.components.label
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    workspaceName: String,
    allWorkOrders: List<WorkOrder>,
    photosByOrderId: Map<String, List<TicketPhoto>>,
    initialRegion: String?,
    initialBranchCode: String?,
    initialContractor: String? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedRegion by remember { mutableStateOf(initialRegion) }
    var selectedBranchCode by remember { mutableStateOf(initialBranchCode) }
    var selectedPillar by remember { mutableStateOf<MainFaultCategory?>(null) }
    var selectedContractor by remember { mutableStateOf(initialContractor) }
    var selectedStatus by remember { mutableStateOf<WorkOrderStatus?>(null) }

    var isGenerating by remember { mutableStateOf(false) }
    var generatedFile by remember { mutableStateOf<File?>(null) }
    var generatedMime by remember { mutableStateOf<String?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val filteredOrders = remember(allWorkOrders, selectedRegion, selectedBranchCode, selectedPillar, selectedContractor, selectedStatus) {
        allWorkOrders.filter { wo ->
            val regionOk = selectedRegion == null || wo.region.equals(selectedRegion, ignoreCase = true)
            val branchOk = selectedBranchCode == null || wo.branchCode.equals(selectedBranchCode, ignoreCase = true)
            val pillarOk = selectedPillar == null || wo.mainCategoryEnum() == selectedPillar
            val contractorOk = selectedContractor == null || wo.contractorName.equals(selectedContractor, ignoreCase = true)
            val statusOk = selectedStatus == null || wo.statusEnum() == selectedStatus
            regionOk && branchOk && pillarOk && contractorOk && statusOk
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    val matchingPhotoCount = remember(filteredOrders, photosByOrderId) {
        filteredOrders.sumOf { wo -> photosByOrderId[wo.id].orEmpty().size }
    }

    val scopeLabel = remember(selectedRegion, selectedBranchCode, selectedPillar, selectedContractor, selectedStatus, isArabic) {
        val parts = mutableListOf<String>()
        val branch = RegionalBranchCatalog.findBranch(selectedBranchCode)
        when {
            branch != null -> parts.add(branch.fullLabel(isArabic))
            selectedRegion != null -> parts.add(RegionalBranchCatalog.regionDisplayName(selectedRegion, isArabic))
            else -> parts.add("${strings.allRegions} (${RegionalBranchCatalog.branches.size})")
        }
        selectedPillar?.let { parts.add(it.shortLabel(isArabic)) }
        selectedContractor?.let { parts.add(it) }
        selectedStatus?.let { parts.add(it.label(strings)) }
        parts.joinToString(" • ")
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ReportShareHelper.MIME_PDF)
    ) { uri ->
        val src = generatedFile
        if (uri != null && src != null) {
            scope.launch {
                val res = ReportShareHelper.copyFileToUri(context, src, uri)
                if (res.isSuccess) {
                    feedbackMessage = strings.exportSavedMsg
                    feedbackIsError = false
                } else {
                    feedbackMessage = res.exceptionOrNull()?.localizedMessage ?: strings.exportFailedMsg
                    feedbackIsError = true
                }
            }
        }
    }

    val saveExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ReportShareHelper.MIME_XLSX)
    ) { uri ->
        val src = generatedFile
        if (uri != null && src != null) {
            scope.launch {
                val res = ReportShareHelper.copyFileToUri(context, src, uri)
                if (res.isSuccess) {
                    feedbackMessage = strings.exportSavedMsg
                    feedbackIsError = false
                } else {
                    feedbackMessage = res.exceptionOrNull()?.localizedMessage ?: strings.exportFailedMsg
                    feedbackIsError = true
                }
            }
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.exportReportsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.exportReportsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Region & Branch Scope Filter
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.exportFilterScope,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RegionBranchFilterBar(
                    selectedRegion = selectedRegion,
                    selectedBranchCode = selectedBranchCode,
                    onSelectRegion = { reg ->
                        selectedRegion = reg
                        val cur = RegionalBranchCatalog.findBranch(selectedBranchCode)
                        if (reg != null && cur != null && !cur.region.equals(reg, ignoreCase = true)) {
                            selectedBranchCode = null
                        }
                        generatedFile = null
                    },
                    onSelectBranch = { branch ->
                        selectedBranchCode = branch?.code
                        if (branch != null) selectedRegion = branch.region
                        generatedFile = null
                    }
                )
            }

            // 2. Main Category Filter (MEP / Civil Work / Fire Protection)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.mainCategoryLabel,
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
                        selected = selectedPillar == null,
                        onClick = {
                            selectedPillar = null
                            generatedFile = null
                        },
                        label = { Text(strings.allCategories) }
                    )
                    MainFaultCategory.entries.forEach { pillar ->
                        FilterChip(
                            selected = selectedPillar == pillar,
                            onClick = {
                                selectedPillar = if (selectedPillar == pillar) null else pillar
                                generatedFile = null
                            },
                            leadingIcon = {
                                Icon(pillar.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(pillar.shortLabel(isArabic)) }
                        )
                    }
                }
            }

            // 2b. Contractor Filter (FTC, EPTA, Qanater, Al Nahid, Protection Plan, Semat)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.contractorLabel,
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
                        selected = selectedContractor == null,
                        onClick = {
                            selectedContractor = null
                            generatedFile = null
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(strings.allContractors) }
                    )
                    ContractorCatalog.contractors.forEach { contractor ->
                        val isSelected = selectedContractor.equals(contractor.name, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedContractor = if (isSelected) null else contractor.name
                                generatedFile = null
                            },
                            leadingIcon = {
                                Icon(contractor.scope.icon(), contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            label = { Text(contractor.name) }
                        )
                    }
                }
            }

            // 3. Status Filter
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.statusAll,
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
                        selected = selectedStatus == null,
                        onClick = {
                            selectedStatus = null
                            generatedFile = null
                        },
                        label = { Text(strings.statusAll) }
                    )
                    WorkOrderStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = {
                                selectedStatus = if (selectedStatus == st) null else st
                                generatedFile = null
                            },
                            label = { Text(st.label(strings)) }
                        )
                    }
                }
            }

            // Live Match Preview Banner
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = String.format(
                                Locale.US,
                                strings.matchingTicketsFormat,
                                filteredOrders.size,
                                matchingPhotoCount
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = scopeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Action Buttons: PDF with Photos & Multi-Sheet Excel with Dashboard
            Button(
                onClick = {
                    if (filteredOrders.isEmpty()) {
                        feedbackMessage = strings.noTicketsToExport
                        feedbackIsError = true
                        return@Button
                    }
                    scope.launch {
                        isGenerating = true
                        feedbackMessage = null
                        feedbackIsError = false
                        val res = runCatching {
                            PdfReportExporter.generatePdfReport(
                                context = context,
                                workspaceName = workspaceName,
                                scopeLabel = scopeLabel,
                                workOrders = filteredOrders,
                                photosByOrderId = photosByOrderId,
                                isArabic = isArabic
                            )
                        }
                        isGenerating = false
                        res.onSuccess { file ->
                            generatedFile = file
                            generatedMime = ReportShareHelper.MIME_PDF
                            feedbackMessage = strings.exportReadyMsg
                            feedbackIsError = false
                        }.onFailure { err ->
                            feedbackMessage = err.localizedMessage ?: strings.exportFailedMsg
                            feedbackIsError = true
                        }
                    }
                },
                enabled = !isGenerating,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("export_pdf_button")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.generatingReport)
                } else {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.exportPdfButton, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        isGenerating = true
                        feedbackMessage = null
                        feedbackIsError = false
                        val res = runCatching {
                            ExcelReportExporter.generateExcelWorkbook(
                                context = context,
                                workspaceName = workspaceName,
                                scopeLabel = scopeLabel,
                                workOrders = filteredOrders,
                                photosByOrderId = photosByOrderId,
                                isArabic = isArabic
                            )
                        }
                        isGenerating = false
                        res.onSuccess { file ->
                            generatedFile = file
                            generatedMime = ReportShareHelper.MIME_XLSX
                            feedbackMessage = strings.exportReadyMsg
                            feedbackIsError = false
                        }.onFailure { err ->
                            feedbackMessage = err.localizedMessage ?: strings.exportFailedMsg
                            feedbackIsError = true
                        }
                    }
                },
                enabled = !isGenerating,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("export_excel_button")
            ) {
                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.exportExcelButton, fontWeight = FontWeight.Bold)
            }

            // Status / Error Banner
            if (feedbackMessage != null) {
                Text(
                    text = feedbackMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (feedbackIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            // Ready File Card (Share or Save to Device)
            val readyFile = generatedFile
            val readyMime = generatedMime
            if (readyFile != null && readyMime != null) {
                val kb = ((readyFile.length() + 1023L) / 1024L).coerceAtLeast(1L)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = readyFile.name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$kb KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    ReportShareHelper.shareFile(
                                        context = context,
                                        file = readyFile,
                                        mimeType = readyMime,
                                        chooserTitle = strings.exportReportsTitle
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_share_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.shareFileAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (readyMime == ReportShareHelper.MIME_PDF) {
                                        savePdfLauncher.launch(readyFile.name)
                                    } else {
                                        saveExcelLauncher.launch(readyFile.name)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_save_button")
                            ) {
                                Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.saveFileAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
