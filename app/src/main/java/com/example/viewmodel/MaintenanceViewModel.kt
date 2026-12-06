package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Asset
import com.example.data.AssetCondition
import com.example.data.ContractorCatalog
import com.example.data.ContractorScope
import com.example.data.FaultCatalog
import com.example.data.MainFaultCategory
import com.example.data.MaintenanceCategory
import com.example.data.MaintenanceContractor
import com.example.data.MaintenanceRepository
import com.example.data.PhotoStage
import com.example.data.PmFrequency
import com.example.data.PreventiveSchedule
import com.example.data.RegionalBranchCatalog
import com.example.data.StoreBranch
import com.example.data.TicketPhoto
import com.example.data.UiState
import com.example.data.WorkOrder
import com.example.data.WorkOrderPriority
import com.example.data.WorkOrderStatus
import com.example.data.Workspace
import com.example.i18n.AppPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FeedbackEventKey {
    WORKSPACE_CREATED,
    WORKSPACE_JOINED,
    INVALID_INVITE_CODE,
    WORK_ORDER_CREATED,
    WORK_ORDER_UPDATED,
    WORK_ORDER_DELETED,
    PHOTOS_UPLOADED,
    PHOTO_DELETED,
    PM_CREATED,
    PM_PROGRESS_SAVED,
    PM_COMPLETED,
    PM_DELETED,
    ASSET_CREATED,
    ASSET_UPDATED,
    ASSET_DELETED,
    GENERIC_ERROR
}

data class FeedbackEvent(
    val key: FeedbackEventKey,
    val detail: String? = null
)

data class BranchStat(
    val branchCode: String,
    val branchName: String,
    val region: String,
    val totalTickets: Int,
    val activeTickets: Int
)

data class ContractorStat(
    val contractor: MaintenanceContractor,
    val totalTickets: Int,
    val activeTickets: Int,
    val resolvedTickets: Int
)

data class DashboardKpis(
    val openFaults: Int = 0,
    val urgentTickets: Int = 0,
    val pmDueSoon: Int = 0,
    val operationalAssets: Int = 0,
    val totalAssets: Int = 0,
    val totalTickets: Int = 0,
    val mepCount: Int = 0,
    val civilCount: Int = 0,
    val fireCount: Int = 0,
    val signageCount: Int = 0,
    val activeBranchesCount: Int = 0,
    val topBranches: List<BranchStat> = emptyList(),
    val contractorStats: List<ContractorStat> = emptyList()
)

class MaintenanceViewModel(
    private val repository: MaintenanceRepository,
    private val preferences: AppPreferences,
    val currentUserId: String,
    val currentUserName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tag", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val workspacesState: StateFlow<UiState<List<Workspace>>> =
        repository.observeWorkspaces(currentUserId).toUiState("workspaces")

    private val allWorkOrdersState: StateFlow<UiState<List<WorkOrder>>> =
        repository.observeWorkOrders(currentUserId).toUiState("workOrders")

    private val allTicketPhotosState: StateFlow<UiState<List<TicketPhoto>>> =
        repository.observeTicketPhotos(currentUserId).toUiState("ticketPhotos")

    private val allPmSchedulesState: StateFlow<UiState<List<PreventiveSchedule>>> =
        repository.observePmSchedules(currentUserId).toUiState("pmSchedules")

    private val allAssetsState: StateFlow<UiState<List<Asset>>> =
        repository.observeAssets(currentUserId).toUiState("assets")

    private val savedWorkspaceId: StateFlow<String?> = preferences.activeWorkspaceIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val activeWorkspace: StateFlow<Workspace?> = combine(workspacesState, savedWorkspaceId) { wsState, savedId ->
        val list = (wsState as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == savedId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    // Global Regional & Branch Filters across Dashboard, Work Orders, PM, Assets
    private val _selectedRegion = MutableStateFlow<String?>(null)
    val selectedRegion: StateFlow<String?> = _selectedRegion.asStateFlow()

    private val _selectedBranchCode = MutableStateFlow<String?>(null)
    val selectedBranchCode: StateFlow<String?> = _selectedBranchCode.asStateFlow()

    private val _selectedContractor = MutableStateFlow<String?>(null)
    val selectedContractor: StateFlow<String?> = _selectedContractor.asStateFlow()

    fun selectRegion(region: String?) {
        _selectedRegion.value = region
        val currentBranch = _selectedBranchCode.value?.let { RegionalBranchCatalog.findBranch(it) }
        if (region != null && currentBranch != null && !currentBranch.region.equals(region, ignoreCase = true)) {
            _selectedBranchCode.value = null
        }
    }

    fun selectBranch(branch: StoreBranch?) {
        _selectedBranchCode.value = branch?.code
        if (branch != null) {
            _selectedRegion.value = branch.region
        }
    }

    fun selectContractor(contractorName: String?) {
        _selectedContractor.value = contractorName?.trim()?.ifBlank { null }
    }

    fun clearLocationFilters() {
        _selectedRegion.value = null
        _selectedBranchCode.value = null
    }

    // All work orders in active workspace (unfiltered by region/branch — used by Export Sheet)
    val workspaceWorkOrders: StateFlow<List<WorkOrder>> = combine(
        allWorkOrdersState,
        activeWorkspace
    ) { state, ws ->
        if (ws == null) emptyList()
        else (state as? UiState.Success)?.data.orEmpty().filter { it.workspaceId == ws.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    // All ticket photos in active workspace grouped by workOrderId
    val photosByWorkOrder: StateFlow<Map<String, List<TicketPhoto>>> = combine(
        allTicketPhotosState,
        activeWorkspace
    ) { state, ws ->
        if (ws == null) emptyMap()
        else (state as? UiState.Success)?.data.orEmpty()
            .filter { it.workspaceId == ws.id }
            .groupBy { it.workOrderId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    // Region + Branch filtered Work Orders (used for Dashboard KPIs & Contractor Breakdown)
    private val regionBranchWorkOrdersState: StateFlow<UiState<List<WorkOrder>>> = combine(
        allWorkOrdersState,
        activeWorkspace,
        selectedRegion,
        selectedBranchCode
    ) { state, ws, region, branchCode ->
        val result: UiState<List<WorkOrder>> = when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                if (ws == null) emptyList()
                else state.data.filter { wo ->
                    wo.workspaceId == ws.id &&
                        (region == null || wo.region.equals(region, ignoreCase = true)) &&
                        (branchCode == null || wo.branchCode.equals(branchCode, ignoreCase = true))
                }
            )
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    // Filtered Work Orders (workspace + region + branch + contractor)
    val workOrdersState: StateFlow<UiState<List<WorkOrder>>> = combine(
        regionBranchWorkOrdersState,
        selectedContractor
    ) { state, contractor ->
        val result: UiState<List<WorkOrder>> = when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                if (contractor == null) state.data
                else state.data.filter { it.contractorName.equals(contractor, ignoreCase = true) }
            )
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    // Filtered Preventive Schedules
    val pmSchedulesState: StateFlow<UiState<List<PreventiveSchedule>>> = combine(
        allPmSchedulesState,
        activeWorkspace,
        selectedRegion,
        selectedBranchCode
    ) { state, ws, region, branchCode ->
        val result: UiState<List<PreventiveSchedule>> = when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                if (ws == null) emptyList()
                else state.data.filter { pm ->
                    pm.workspaceId == ws.id &&
                        (region == null || pm.region.equals(region, ignoreCase = true)) &&
                        (branchCode == null || pm.branchCode.equals(branchCode, ignoreCase = true))
                }
            )
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    // Filtered Assets
    val assetsState: StateFlow<UiState<List<Asset>>> = combine(
        allAssetsState,
        activeWorkspace,
        selectedRegion,
        selectedBranchCode
    ) { state, ws, region, branchCode ->
        val result: UiState<List<Asset>> = when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                if (ws == null) emptyList()
                else state.data.filter { asset ->
                    asset.workspaceId == ws.id &&
                        (region == null || asset.region.equals(region, ignoreCase = true)) &&
                        (branchCode == null || asset.branchCode.equals(branchCode, ignoreCase = true))
                }
            )
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val kpis: StateFlow<DashboardKpis> = combine(
        regionBranchWorkOrdersState,
        pmSchedulesState,
        assetsState
    ) { woState, pmState, assetState ->
        val wos = (woState as? UiState.Success)?.data.orEmpty()
        val pms = (pmState as? UiState.Success)?.data.orEmpty()
        val assets = (assetState as? UiState.Success)?.data.orEmpty()

        val activeWos = wos.filter {
            val st = it.statusEnum()
            st == WorkOrderStatus.OPEN || st == WorkOrderStatus.IN_PROGRESS
        }
        val urgentCount = activeWos.count {
            val pr = it.priorityEnum()
            pr == WorkOrderPriority.EMERGENCY || pr == WorkOrderPriority.HIGH
        }
        val sevenDaysFromNow = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
        val pmDueSoonCount = pms.count { it.nextDueEpochMs <= sevenDaysFromNow }
        val operationalCount = assets.count { it.conditionEnum() == AssetCondition.OPERATIONAL }

        val mepCount = wos.count { it.mainCategoryEnum() == MainFaultCategory.MEP }
        val civilCount = wos.count { it.mainCategoryEnum() == MainFaultCategory.CIVIL_WORK }
        val fireCount = wos.count { it.mainCategoryEnum() == MainFaultCategory.FIRE_PROTECTION }
        val signageCount = wos.count { it.mainCategoryEnum() == MainFaultCategory.SIGNAGE }

        val branchStats = wos
            .filter { !it.branchCode.isNullOrBlank() }
            .groupBy { it.branchCode!! }
            .map { (code, list) ->
                val sample = list.first()
                val branchInfo = RegionalBranchCatalog.findBranch(code)
                val active = list.count {
                    val st = it.statusEnum()
                    st == WorkOrderStatus.OPEN || st == WorkOrderStatus.IN_PROGRESS
                }
                BranchStat(
                    branchCode = code,
                    branchName = sample.branchName ?: branchInfo?.name ?: code,
                    region = sample.region ?: branchInfo?.region ?: "",
                    totalTickets = list.size,
                    activeTickets = active
                )
            }
            .sortedWith(compareByDescending<BranchStat> { it.activeTickets }.thenByDescending { it.totalTickets })

        val contractorStats = ContractorCatalog.contractors.map { contractor ->
            val matching = wos.filter { it.contractorName.equals(contractor.name, ignoreCase = true) }
            val active = matching.count {
                val st = it.statusEnum()
                st == WorkOrderStatus.OPEN || st == WorkOrderStatus.IN_PROGRESS
            }
            val resolved = matching.count {
                val st = it.statusEnum()
                st == WorkOrderStatus.RESOLVED || st == WorkOrderStatus.CLOSED
            }
            ContractorStat(
                contractor = contractor,
                totalTickets = matching.size,
                activeTickets = active,
                resolvedTickets = resolved
            )
        }

        DashboardKpis(
            openFaults = activeWos.size,
            urgentTickets = urgentCount,
            pmDueSoon = pmDueSoonCount,
            operationalAssets = operationalCount,
            totalAssets = assets.size,
            totalTickets = wos.size,
            mepCount = mepCount,
            civilCount = civilCount,
            fireCount = fireCount,
            signageCount = signageCount,
            activeBranchesCount = branchStats.count { it.activeTickets > 0 },
            topBranches = branchStats.take(5),
            contractorStats = contractorStats
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DashboardKpis())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedback = MutableSharedFlow<FeedbackEvent>(extraBufferCapacity = 8)
    val feedback: SharedFlow<FeedbackEvent> = _feedback.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                activeWorkspace,
                allWorkOrdersState,
                allPmSchedulesState,
                allAssetsState,
                allTicketPhotosState
            ) { ws, wos, pms, assets, photos ->
                if (ws != null && ws.memberUids.size > 1) {
                    MemberSyncBundle(
                        workspace = ws,
                        workOrders = (wos as? UiState.Success)?.data.orEmpty(),
                        schedules = (pms as? UiState.Success)?.data.orEmpty(),
                        assets = (assets as? UiState.Success)?.data.orEmpty(),
                        photos = (photos as? UiState.Success)?.data.orEmpty()
                    )
                } else null
            }.collect { bundle ->
                if (bundle != null) {
                    repository.syncWorkspaceMembersToRecords(
                        workspace = bundle.workspace,
                        workOrders = bundle.workOrders,
                        schedules = bundle.schedules,
                        assets = bundle.assets,
                        photos = bundle.photos
                    )
                }
            }
        }
    }

    private data class MemberSyncBundle(
        val workspace: Workspace,
        val workOrders: List<WorkOrder>,
        val schedules: List<PreventiveSchedule>,
        val assets: List<Asset>,
        val photos: List<TicketPhoto>
    )

    fun selectWorkspace(workspaceId: String) {
        viewModelScope.launch {
            preferences.setActiveWorkspaceId(workspaceId)
        }
    }

    fun createWorkspace(name: String, location: String?, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.createWorkspace(name, location)
            _busy.value = false
            result.onSuccess { wsId ->
                preferences.setActiveWorkspaceId(wsId)
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.WORKSPACE_CREATED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun joinWorkspace(code: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.joinWorkspaceByCode(code)
            _busy.value = false
            result.onSuccess { wsId ->
                preferences.setActiveWorkspaceId(wsId)
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.WORKSPACE_JOINED))
                onDone()
            }.onFailure { err ->
                if (err.message == "INVALID_CODE") {
                    _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.INVALID_INVITE_CODE))
                } else {
                    _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
                }
            }
        }
    }

    fun createWorkOrder(
        branch: StoreBranch,
        zoneDetail: String?,
        mainCategory: MainFaultCategory,
        selectedFaults: List<String>,
        isArabicTitle: Boolean,
        description: String?,
        priority: WorkOrderPriority,
        assetId: String?,
        assetName: String?,
        assigneeName: String?,
        contractorName: String?,
        contractorScope: ContractorScope?,
        beforePhotosBase64: List<String>,
        onDone: () -> Unit = {}
    ) {
        val ws = activeWorkspace.value ?: return
        val generatedTitle = FaultCatalog.buildSummaryTitle(selectedFaults, isArabicTitle)
        val derivedCategory = FaultCatalog.deriveLegacyCategory(mainCategory, selectedFaults)
        viewModelScope.launch {
            _busy.value = true
            val result = repository.createWorkOrder(
                workspace = ws,
                title = generatedTitle,
                description = description,
                mainCategory = mainCategory,
                selectedFaults = selectedFaults,
                category = derivedCategory,
                priority = priority,
                branch = branch,
                zoneDetail = zoneDetail,
                assetId = assetId,
                assetName = assetName,
                assigneeName = assigneeName,
                contractorName = contractorName,
                contractorScope = contractorScope,
                beforePhotosBase64 = beforePhotosBase64
            )
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.WORK_ORDER_CREATED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun uploadTicketPhotos(
        workOrder: WorkOrder,
        stage: PhotoStage,
        photosBase64: List<String>,
        onDone: () -> Unit = {}
    ) {
        val ws = activeWorkspace.value ?: return
        val existingCount = photosByWorkOrder.value[workOrder.id]
            .orEmpty()
            .count { it.stageEnum() == stage }
        viewModelScope.launch {
            _busy.value = true
            val result = repository.addTicketPhotos(
                workspace = ws,
                workOrder = workOrder,
                stage = stage,
                photosBase64 = photosBase64,
                currentStagePhotoCount = existingCount
            )
            _busy.value = false
            result.onSuccess { count ->
                if (count > 0) {
                    _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.PHOTOS_UPLOADED))
                }
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun deleteTicketPhoto(photo: TicketPhoto, workOrder: WorkOrder) {
        val existingCount = photosByWorkOrder.value[workOrder.id]
            .orEmpty()
            .count { it.stageEnum() == photo.stageEnum() }
        val remaining = (existingCount - 1).coerceAtLeast(0)
        viewModelScope.launch {
            _busy.value = true
            val result = repository.deleteTicketPhoto(photo, workOrder, remaining)
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.PHOTO_DELETED))
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun updateWorkOrder(
        workOrderId: String,
        status: WorkOrderStatus,
        assigneeName: String?,
        contractorName: String? = null,
        contractorScope: ContractorScope? = null,
        resolutionNotes: String?,
        priority: WorkOrderPriority? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateWorkOrder(
                workOrderId = workOrderId,
                status = status,
                assigneeName = assigneeName,
                contractorName = contractorName,
                contractorScope = contractorScope,
                resolutionNotes = resolutionNotes,
                priority = priority
            )
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.WORK_ORDER_UPDATED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun deleteWorkOrder(workOrderId: String, onDone: () -> Unit = {}) {
        val linkedPhotoIds = photosByWorkOrder.value[workOrderId].orEmpty().map { it.id }
        viewModelScope.launch {
            _busy.value = true
            val result = repository.deleteWorkOrder(workOrderId, linkedPhotoIds)
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.WORK_ORDER_DELETED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun createPmSchedule(
        title: String,
        category: MaintenanceCategory,
        branch: StoreBranch?,
        location: String,
        frequency: PmFrequency,
        checklistItems: List<String>,
        assetId: String?,
        assetName: String?,
        onDone: () -> Unit = {}
    ) {
        val ws = activeWorkspace.value ?: return
        val initialDueMs = System.currentTimeMillis() + frequency.intervalDays * 24L * 60L * 60L * 1000L
        viewModelScope.launch {
            _busy.value = true
            val result = repository.createPmSchedule(
                workspace = ws,
                title = title,
                category = category,
                branch = branch,
                location = location,
                frequency = frequency,
                checklistItems = checklistItems,
                assetId = assetId,
                assetName = assetName,
                nextDueEpochMs = initialDueMs
            )
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.PM_CREATED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun savePmProgress(scheduleId: String, checkedIndices: List<Int>, notes: String?, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.savePmChecklistProgress(scheduleId, checkedIndices, notes)
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.PM_PROGRESS_SAVED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun completePmInspection(schedule: PreventiveSchedule, notes: String?, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.completePmInspection(schedule, notes)
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.PM_COMPLETED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun deletePmSchedule(scheduleId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.deletePmSchedule(scheduleId)
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.PM_DELETED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun createAsset(
        assetCode: String,
        name: String,
        category: MaintenanceCategory,
        branch: StoreBranch?,
        location: String,
        manufacturer: String?,
        modelNumber: String?,
        condition: AssetCondition,
        notes: String?,
        onDone: () -> Unit = {}
    ) {
        val ws = activeWorkspace.value ?: return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.createAsset(
                workspace = ws,
                assetCode = assetCode,
                name = name,
                category = category,
                branch = branch,
                location = location,
                manufacturer = manufacturer,
                modelNumber = modelNumber,
                condition = condition,
                notes = notes
            )
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.ASSET_CREATED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun updateAssetCondition(
        assetId: String,
        condition: AssetCondition,
        notes: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateAssetCondition(assetId, condition, notes)
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.ASSET_UPDATED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    fun deleteAsset(assetId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.deleteAsset(assetId)
            _busy.value = false
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.ASSET_DELETED))
                onDone()
            }.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent(FeedbackEventKey.GENERIC_ERROR, err.localizedMessage))
            }
        }
    }

    private companion object {
        const val TAG = "MaintenanceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
