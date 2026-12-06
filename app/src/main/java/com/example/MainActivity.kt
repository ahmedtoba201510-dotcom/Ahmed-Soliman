package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Asset
import com.example.data.MaintenanceRepository
import com.example.data.PreventiveSchedule
import com.example.data.UiState
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.signOutFromGoogle
import com.example.export.PdfReportExporter
import com.example.export.ReportShareHelper
import com.example.i18n.AppLanguage
import com.example.i18n.AppPreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.LoadingStateBox
import com.example.ui.screens.AssetDetailSheet
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateAssetSheet
import com.example.ui.screens.CreatePmScheduleSheet
import com.example.ui.screens.CreateWorkOrderSheet
import com.example.ui.screens.ExportReportSheet
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PmExecutionSheet
import com.example.ui.screens.PreventiveScreen
import com.example.ui.screens.WorkOrderDetailSheet
import com.example.ui.screens.WorkOrdersScreen
import com.example.ui.screens.WorkspaceOnboardingScreen
import com.example.ui.screens.WorkspaceSheet
import com.example.ui.theme.QanaterTheme
import com.example.viewmodel.FeedbackEventKey
import com.example.viewmodel.MaintenanceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW("overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    WORK_ORDERS("work_orders", Icons.Filled.Build, Icons.Outlined.Build),
    PREVENTIVE("preventive", Icons.Filled.EventRepeat, Icons.Outlined.EventRepeat),
    ASSETS("assets", Icons.Filled.PrecisionManufacturing, Icons.Outlined.PrecisionManufacturing)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QanaterRootApp()
        }
    }
}

@Composable
private fun QanaterRootApp() {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context.applicationContext) }
    val language by preferences.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val scope = rememberCoroutineScope()

    val toggleLanguage: () -> Unit = {
        scope.launch { preferences.setLanguage(language.toggled()) }
    }

    QanaterTheme(language = language) {
        AuthGate(
            preferences = preferences,
            onToggleLanguage = toggleLanguage
        )
    }
}

@Composable
private fun AuthGate(
    preferences: AppPreferences,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var attemptedSilentSignIn by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser == null && !attemptedSilentSignIn) {
            attemptedSilentSignIn = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {},
                onUnauthenticated = {}
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onToggleLanguage = onToggleLanguage,
            onAuthSuccess = {}
        )
    } else {
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Technician"
        key(user.uid) {
            AuthenticatedMaintenanceApp(
                currentUserId = user.uid,
                currentUserName = displayName,
                currentUserEmail = user.email,
                preferences = preferences,
                onToggleLanguage = onToggleLanguage,
                onSignOut = {
                    signOutFromGoogle(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMaintenanceApp(
    currentUserId: String,
    currentUserName: String,
    currentUserEmail: String?,
    preferences: AppPreferences,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val context = LocalContext.current
    val viewModel: MaintenanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MaintenanceViewModel(
                    repository = MaintenanceRepository(db),
                    preferences = preferences,
                    currentUserId = currentUserId,
                    currentUserName = currentUserName
                )
            }
        }
    )

    val workspacesState by viewModel.workspacesState.collectAsStateWithLifecycle()
    val activeWorkspace by viewModel.activeWorkspace.collectAsStateWithLifecycle()
    val workOrdersState by viewModel.workOrdersState.collectAsStateWithLifecycle()
    val workspaceWorkOrders by viewModel.workspaceWorkOrders.collectAsStateWithLifecycle()
    val photosByWorkOrder by viewModel.photosByWorkOrder.collectAsStateWithLifecycle()
    val pmSchedulesState by viewModel.pmSchedulesState.collectAsStateWithLifecycle()
    val assetsState by viewModel.assetsState.collectAsStateWithLifecycle()
    val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()
    val selectedBranchCode by viewModel.selectedBranchCode.collectAsStateWithLifecycle()
    val selectedContractor by viewModel.selectedContractor.collectAsStateWithLifecycle()
    val kpis by viewModel.kpis.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel, strings) {
        viewModel.feedback.collect { event ->
            val msg = when (event.key) {
                FeedbackEventKey.WORKSPACE_CREATED -> strings.workspaceCreatedMsg
                FeedbackEventKey.WORKSPACE_JOINED -> strings.workspaceJoinedMsg
                FeedbackEventKey.INVALID_INVITE_CODE -> strings.invalidInviteCodeMsg
                FeedbackEventKey.WORK_ORDER_CREATED -> strings.workOrderCreatedMsg
                FeedbackEventKey.WORK_ORDER_UPDATED -> strings.workOrderUpdatedMsg
                FeedbackEventKey.WORK_ORDER_DELETED -> strings.workOrderDeletedMsg
                FeedbackEventKey.PHOTOS_UPLOADED -> strings.photosAttachedMsg
                FeedbackEventKey.PHOTO_DELETED -> strings.photoDeletedMsg
                FeedbackEventKey.PM_CREATED -> strings.pmCreatedMsg
                FeedbackEventKey.PM_PROGRESS_SAVED -> strings.pmProgressSavedMsg
                FeedbackEventKey.PM_COMPLETED -> strings.pmCompletedMsg
                FeedbackEventKey.PM_DELETED -> strings.pmDeletedMsg
                FeedbackEventKey.ASSET_CREATED -> strings.assetCreatedMsg
                FeedbackEventKey.ASSET_UPDATED -> strings.assetUpdatedMsg
                FeedbackEventKey.ASSET_DELETED -> strings.assetDeletedMsg
                FeedbackEventKey.GENERIC_ERROR -> event.detail ?: strings.errorLoadingData
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (val wsState = workspacesState) {
        is UiState.Loading -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoadingStateBox()
                }
            }
            return
        }
        is UiState.Error -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorStateCard(wsState.message)
                }
            }
            return
        }
        is UiState.Success -> {
            if (wsState.data.isEmpty() || activeWorkspace == null) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        WorkspaceOnboardingScreen(
                            userName = currentUserName,
                            isBusy = isBusy,
                            onCreateWorkspace = { name, location ->
                                viewModel.createWorkspace(name, location)
                            },
                            onJoinWorkspace = { code ->
                                viewModel.joinWorkspace(code)
                            },
                            onToggleLanguage = onToggleLanguage,
                            onSignOut = onSignOut
                        )
                    }
                }
                return
            }
        }
    }

    val workspace = activeWorkspace ?: return
    val allWorkspaces = (workspacesState as? UiState.Success)?.data.orEmpty()
    val allWorkOrders = (workOrdersState as? UiState.Success)?.data.orEmpty()
    val allAssets = (assetsState as? UiState.Success)?.data.orEmpty()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.OVERVIEW) }
    var showWorkspaceSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showCreateWorkOrder by remember { mutableStateOf(false) }
    var prefilledAssetForWo by remember { mutableStateOf<Asset?>(null) }
    var showCreatePm by remember { mutableStateOf(false) }
    var showCreateAsset by remember { mutableStateOf(false) }

    var selectedWorkOrderId by remember { mutableStateOf<String?>(null) }
    var selectedPmId by remember { mutableStateOf<String?>(null) }
    var selectedAssetId by remember { mutableStateOf<String?>(null) }

    val selectedWorkOrder = workspaceWorkOrders.firstOrNull { it.id == selectedWorkOrderId }
        ?: allWorkOrders.firstOrNull { it.id == selectedWorkOrderId }
    val selectedPm = ((pmSchedulesState as? UiState.Success)?.data.orEmpty())
        .firstOrNull { it.id == selectedPmId }
    val selectedAsset = allAssets.firstOrNull { it.id == selectedAssetId }

    // BackHandler returns secondary tabs to Overview smoothly
    BackHandler(enabled = currentTab != MainTab.OVERVIEW) {
        currentTab = MainTab.OVERVIEW
    }

    val tabLabel: (MainTab) -> String = { tab ->
        when (tab) {
            MainTab.OVERVIEW -> strings.navOverview
            MainTab.WORK_ORDERS -> strings.navWorkOrders
            MainTab.PREVENTIVE -> strings.navPreventive
            MainTab.ASSETS -> strings.navAssets
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = workspace.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showExportSheet = true },
                            modifier = Modifier.testTag("topbar_export_reports_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileDownload,
                                contentDescription = strings.exportReportsTitle,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        LanguageToggleChip(onToggle = onToggleLanguage)
                        IconButton(
                            onClick = { showWorkspaceSheet = true },
                            modifier = Modifier.testTag("open_workspace_sheet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = strings.teamWorkspaceTitle,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                val (fabLabel, fabTag, onFabClick) = when (currentTab) {
                    MainTab.OVERVIEW, MainTab.WORK_ORDERS -> Triple(
                        strings.quickReportFault,
                        "fab_report_fault"
                    ) {
                        prefilledAssetForWo = null
                        showCreateWorkOrder = true
                    }
                    MainTab.PREVENTIVE -> Triple(
                        strings.newPmScheduleTitle,
                        "fab_new_pm"
                    ) {
                        showCreatePm = true
                    }
                    MainTab.ASSETS -> Triple(
                        strings.addAssetTitle,
                        "fab_add_asset"
                    ) {
                        showCreateAsset = true
                    }
                }

                ExtendedFloatingActionButton(
                    onClick = onFabClick,
                    icon = { Icon(Icons.Filled.Add, contentDescription = fabLabel) },
                    text = { Text(fabLabel, fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag(fabTag)
                )
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab),
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        when (currentTab) {
                            MainTab.OVERVIEW -> OverviewScreen(
                                workspace = workspace,
                                kpis = kpis,
                                workOrdersState = workOrdersState,
                                pmSchedulesState = pmSchedulesState,
                                selectedRegion = selectedRegion,
                                selectedBranchCode = selectedBranchCode,
                                onSelectRegion = viewModel::selectRegion,
                                onSelectBranch = viewModel::selectBranch,
                                onSelectContractor = { contractor ->
                                    viewModel.selectContractor(contractor)
                                    currentTab = MainTab.WORK_ORDERS
                                },
                                onOpenExportSheet = { showExportSheet = true },
                                onOpenWorkOrdersTab = { currentTab = MainTab.WORK_ORDERS },
                                onOpenPreventiveTab = { currentTab = MainTab.PREVENTIVE },
                                onOpenAssetsTab = { currentTab = MainTab.ASSETS },
                                onSelectWorkOrder = { selectedWorkOrderId = it.id },
                                onSelectPmSchedule = { selectedPmId = it.id },
                                onOpenWorkspaceSheet = { showWorkspaceSheet = true },
                                onReportFaultClick = {
                                    prefilledAssetForWo = null
                                    showCreateWorkOrder = true
                                }
                            )
                            MainTab.WORK_ORDERS -> WorkOrdersScreen(
                                workOrdersState = workOrdersState,
                                photosByWorkOrder = photosByWorkOrder,
                                selectedRegion = selectedRegion,
                                selectedBranchCode = selectedBranchCode,
                                selectedContractor = selectedContractor,
                                onSelectRegion = viewModel::selectRegion,
                                onSelectBranch = viewModel::selectBranch,
                                onSelectContractor = viewModel::selectContractor,
                                onSelectWorkOrder = { selectedWorkOrderId = it.id },
                                onCreateClick = {
                                    prefilledAssetForWo = null
                                    showCreateWorkOrder = true
                                },
                                onOpenExportClick = { showExportSheet = true }
                            )
                            MainTab.PREVENTIVE -> PreventiveScreen(
                                schedulesState = pmSchedulesState,
                                selectedRegion = selectedRegion,
                                selectedBranchCode = selectedBranchCode,
                                onSelectRegion = viewModel::selectRegion,
                                onSelectBranch = viewModel::selectBranch,
                                onSelectSchedule = { selectedPmId = it.id },
                                onCreateClick = { showCreatePm = true }
                            )
                            MainTab.ASSETS -> AssetsScreen(
                                assetsState = assetsState,
                                workOrders = allWorkOrders,
                                selectedRegion = selectedRegion,
                                selectedBranchCode = selectedBranchCode,
                                onSelectRegion = viewModel::selectRegion,
                                onSelectBranch = viewModel::selectBranch,
                                onSelectAsset = { selectedAssetId = it.id },
                                onCreateClick = { showCreateAsset = true }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Sheets
    if (showWorkspaceSheet) {
        WorkspaceSheet(
            userName = currentUserName,
            userEmail = currentUserEmail,
            activeWorkspace = workspace,
            workspaces = allWorkspaces,
            isBusy = isBusy,
            onSelectWorkspace = { viewModel.selectWorkspace(it) },
            onCreateWorkspace = { name, location -> viewModel.createWorkspace(name, location) },
            onJoinWorkspace = { code -> viewModel.joinWorkspace(code) },
            onCopyInviteCode = {
                scope.launch { snackbarHostState.showSnackbar(strings.codeCopied) }
            },
            onToggleLanguage = onToggleLanguage,
            onSignOut = onSignOut,
            onDismiss = { showWorkspaceSheet = false }
        )
    }

    if (showExportSheet) {
        ExportReportSheet(
            workspaceName = workspace.name,
            allWorkOrders = workspaceWorkOrders,
            photosByOrderId = photosByWorkOrder,
            initialRegion = selectedRegion,
            initialBranchCode = selectedBranchCode,
            initialContractor = selectedContractor,
            onDismiss = { showExportSheet = false }
        )
    }

    if (showCreateWorkOrder) {
        CreateWorkOrderSheet(
            assets = allAssets,
            prefilledAsset = prefilledAssetForWo,
            initialRegion = selectedRegion,
            initialBranchCode = selectedBranchCode,
            isBusy = isBusy,
            onSubmit = { branch, zoneDetail, mainCategory, selectedFaults, desc, prio, assetId, assetName, assignee, contractorName, contractorScope, beforePhotos ->
                viewModel.createWorkOrder(
                    branch = branch,
                    zoneDetail = zoneDetail,
                    mainCategory = mainCategory,
                    selectedFaults = selectedFaults,
                    isArabicTitle = isArabic,
                    description = desc,
                    priority = prio,
                    assetId = assetId,
                    assetName = assetName,
                    assigneeName = assignee,
                    contractorName = contractorName,
                    contractorScope = contractorScope,
                    beforePhotosBase64 = beforePhotos,
                    onDone = {
                        showCreateWorkOrder = false
                        prefilledAssetForWo = null
                    }
                )
            },
            onDismiss = {
                showCreateWorkOrder = false
                prefilledAssetForWo = null
            }
        )
    }

    if (selectedWorkOrder != null) {
        val ticketPhotos = photosByWorkOrder[selectedWorkOrder.id].orEmpty()
        WorkOrderDetailSheet(
            workOrder = selectedWorkOrder,
            photos = ticketPhotos,
            currentUserId = currentUserId,
            isWorkspaceOwner = workspace.ownerId == currentUserId,
            canDelete = selectedWorkOrder.reporterId == currentUserId || workspace.ownerId == currentUserId,
            isBusy = isBusy,
            onUploadPhotos = { stage, photosBase64 ->
                viewModel.uploadTicketPhotos(
                    workOrder = selectedWorkOrder,
                    stage = stage,
                    photosBase64 = photosBase64
                )
            },
            onDeletePhoto = { photo ->
                viewModel.deleteTicketPhoto(photo, selectedWorkOrder)
            },
            onExportSinglePdf = {
                scope.launch {
                    val res = runCatching {
                        PdfReportExporter.generatePdfReport(
                            context = context,
                            workspaceName = workspace.name,
                            scopeLabel = "${selectedWorkOrder.ticketNumber} • ${selectedWorkOrder.branchDisplayLabel(isArabic)}",
                            workOrders = listOf(selectedWorkOrder),
                            photosByOrderId = mapOf(selectedWorkOrder.id to ticketPhotos),
                            isArabic = isArabic
                        )
                    }
                    res.onSuccess { file ->
                        ReportShareHelper.shareFile(
                            context = context,
                            file = file,
                            mimeType = ReportShareHelper.MIME_PDF,
                            chooserTitle = strings.exportSingleTicketPdf
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.localizedMessage ?: strings.exportFailedMsg)
                    }
                }
            },
            onUpdate = { status, assignee, contractorName, contractorScope, notes ->
                viewModel.updateWorkOrder(
                    workOrderId = selectedWorkOrder.id,
                    status = status,
                    assigneeName = assignee,
                    contractorName = contractorName,
                    contractorScope = contractorScope,
                    resolutionNotes = notes,
                    onDone = { selectedWorkOrderId = null }
                )
            },
            onDelete = {
                viewModel.deleteWorkOrder(
                    workOrderId = selectedWorkOrder.id,
                    onDone = { selectedWorkOrderId = null }
                )
            },
            onDismiss = { selectedWorkOrderId = null }
        )
    }

    if (showCreatePm) {
        CreatePmScheduleSheet(
            assets = allAssets,
            initialRegion = selectedRegion,
            initialBranchCode = selectedBranchCode,
            isBusy = isBusy,
            onSubmit = { title, cat, branch, loc, freq, items, assetId, assetName ->
                viewModel.createPmSchedule(
                    title = title,
                    category = cat,
                    branch = branch,
                    location = loc,
                    frequency = freq,
                    checklistItems = items,
                    assetId = assetId,
                    assetName = assetName,
                    onDone = { showCreatePm = false }
                )
            },
            onDismiss = { showCreatePm = false }
        )
    }

    if (selectedPm != null) {
        PmExecutionSheet(
            schedule = selectedPm,
            canDelete = selectedPm.createdBy == currentUserId || workspace.ownerId == currentUserId,
            isBusy = isBusy,
            onSaveProgress = { indices, notes ->
                viewModel.savePmProgress(
                    scheduleId = selectedPm.id,
                    checkedIndices = indices,
                    notes = notes,
                    onDone = { selectedPmId = null }
                )
            },
            onCompleteInspection = { notes ->
                viewModel.completePmInspection(
                    schedule = selectedPm,
                    notes = notes,
                    onDone = { selectedPmId = null }
                )
            },
            onDelete = {
                viewModel.deletePmSchedule(
                    scheduleId = selectedPm.id,
                    onDone = { selectedPmId = null }
                )
            },
            onDismiss = { selectedPmId = null }
        )
    }

    if (showCreateAsset) {
        CreateAssetSheet(
            initialRegion = selectedRegion,
            initialBranchCode = selectedBranchCode,
            isBusy = isBusy,
            onSubmit = { code, name, cat, branch, loc, mfg, model, cond, notes ->
                viewModel.createAsset(
                    assetCode = code,
                    name = name,
                    category = cat,
                    branch = branch,
                    location = loc,
                    manufacturer = mfg,
                    modelNumber = model,
                    condition = cond,
                    notes = notes,
                    onDone = { showCreateAsset = false }
                )
            },
            onDismiss = { showCreateAsset = false }
        )
    }

    if (selectedAsset != null) {
        val linkedOpen = remember(allWorkOrders, selectedAsset.id) {
            allWorkOrders.filter {
                it.assetId == selectedAsset.id &&
                    (it.statusEnum() == WorkOrderStatus.OPEN || it.statusEnum() == WorkOrderStatus.IN_PROGRESS)
            }
        }
        AssetDetailSheet(
            asset = selectedAsset,
            linkedOpenOrders = linkedOpen,
            canDelete = selectedAsset.createdBy == currentUserId || workspace.ownerId == currentUserId,
            isBusy = isBusy,
            onUpdateCondition = { cond, notes ->
                viewModel.updateAssetCondition(
                    assetId = selectedAsset.id,
                    condition = cond,
                    notes = notes,
                    onDone = { selectedAssetId = null }
                )
            },
            onReportFaultForAsset = {
                val assetToReport = selectedAsset
                selectedAssetId = null
                prefilledAssetForWo = assetToReport
                showCreateWorkOrder = true
            },
            onDelete = {
                viewModel.deleteAsset(
                    assetId = selectedAsset.id,
                    onDone = { selectedAssetId = null }
                )
            },
            onDismiss = { selectedAssetId = null }
        )
    }
}
