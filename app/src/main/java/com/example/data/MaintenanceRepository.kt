package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class MaintenanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun currentDisplayName(): String {
        val user = auth.currentUser
        val candidate = user?.displayName?.trim()
            ?: user?.email?.substringBefore("@")?.trim()
            ?: "Technician"
        return candidate.take(80).ifBlank { "Technician" }
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            append("QN")
            repeat(4) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    private fun generateTicketNumber(): String {
        return "WO-${Random.nextInt(1000, 9999)}"
    }

    // -------------------------------------------------------------------------
    // Real-time Scoped Snapshot Listeners (Single-Field array-contains -> zero composite index)
    // -------------------------------------------------------------------------
    fun observeWorkspaces(userId: String): Flow<List<Workspace>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = COLLECTION_WORKSPACES
        emitAll(
            db.collection(COLLECTION_WORKSPACES)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Workspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logScopedStreamError(error, userId, path)
                    throw error
                }
        )
    }

    fun observeWorkOrders(userId: String): Flow<List<WorkOrder>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = COLLECTION_WORK_ORDERS
        emitAll(
            db.collection(COLLECTION_WORK_ORDERS)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logScopedStreamError(error, userId, path)
                    throw error
                }
        )
    }

    fun observeTicketPhotos(userId: String): Flow<List<TicketPhoto>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = COLLECTION_TICKET_PHOTOS
        emitAll(
            db.collection(COLLECTION_TICKET_PHOTOS)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TicketPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logScopedStreamError(error, userId, path)
                    throw error
                }
        )
    }

    fun observePmSchedules(userId: String): Flow<List<PreventiveSchedule>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = COLLECTION_PM_SCHEDULES
        emitAll(
            db.collection(COLLECTION_PM_SCHEDULES)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PreventiveSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.nextDueEpochMs }
                }
                .catch { error ->
                    logScopedStreamError(error, userId, path)
                    throw error
                }
        )
    }

    fun observeAssets(userId: String): Flow<List<Asset>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = COLLECTION_ASSETS
        emitAll(
            db.collection(COLLECTION_ASSETS)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Asset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.assetCode.lowercase() }
                }
                .catch { error ->
                    logScopedStreamError(error, userId, path)
                    throw error
                }
        )
    }

    private fun logScopedStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    // -------------------------------------------------------------------------
    // Workspaces & Invite Codes
    // -------------------------------------------------------------------------
    suspend fun createWorkspace(name: String, location: String?): Result<String> {
        var docPath = COLLECTION_WORKSPACES
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            require(trimmedName.length in 2..80) { "Workspace name must be 2-80 characters." }
            val trimmedLocation = location?.trim()?.takeIf { it.isNotEmpty() }?.take(120)

            val wsRef = db.collection(COLLECTION_WORKSPACES).document()
            docPath = wsRef.path
            val inviteCode = generateInviteCode()
            val inviteRef = db.collection(COLLECTION_INVITE_CODES).document(inviteCode)

            val wsPayload = buildMap<String, Any> {
                put("name", trimmedName)
                if (trimmedLocation != null) put("location", trimmedLocation)
                put("inviteCode", inviteCode)
                put("ownerId", uid)
                put("ownerName", currentDisplayName())
                put("memberUids", listOf(uid))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val invitePayload = mapOf<String, Any>(
                "workspaceId" to wsRef.id,
                "workspaceName" to trimmedName,
                "ownerId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(wsRef, wsPayload)
                batch.set(inviteRef, invitePayload)
            }.await()

            Result.success(wsRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinWorkspaceByCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase().replace(" ", "")
        var docPath = "$COLLECTION_INVITE_CODES/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 6..12 && code.all { it.isLetterOrDigit() }) {
                "INVALID_CODE"
            }

            val inviteSnap = db.collection(COLLECTION_INVITE_CODES).document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("INVALID_CODE"))
            }
            val workspaceId = inviteSnap.getString("workspaceId")
            if (workspaceId.isNullOrBlank()) {
                return Result.failure(IllegalArgumentException("INVALID_CODE"))
            }

            val wsRef = db.collection(COLLECTION_WORKSPACES).document(workspaceId)
            docPath = wsRef.path
            wsRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(workspaceId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncWorkspaceMembersToRecords(
        workspace: Workspace,
        workOrders: List<WorkOrder>,
        schedules: List<PreventiveSchedule>,
        assets: List<Asset>,
        photos: List<TicketPhoto>
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (uid !in workspace.memberUids) return Result.success(Unit)
            val targetMembers = workspace.memberUids

            val staleWorkOrders = workOrders.filter {
                it.workspaceId == workspace.id && it.memberUids != targetMembers
            }
            val staleSchedules = schedules.filter {
                it.workspaceId == workspace.id && it.memberUids != targetMembers
            }
            val staleAssets = assets.filter {
                it.workspaceId == workspace.id && it.memberUids != targetMembers
            }
            val stalePhotos = photos.filter {
                it.workspaceId == workspace.id && it.memberUids != targetMembers
            }

            if (staleWorkOrders.isEmpty() && staleSchedules.isEmpty() && staleAssets.isEmpty() && stalePhotos.isEmpty()) {
                return Result.success(Unit)
            }

            val updateMap = mapOf<String, Any>(
                "memberUids" to targetMembers,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val photoUpdateMap = mapOf<String, Any>(
                "memberUids" to targetMembers
            )

            val batch = db.batch()
            var ops = 0
            for (wo in staleWorkOrders) {
                if (ops >= 400) break
                batch.update(db.collection(COLLECTION_WORK_ORDERS).document(wo.id), updateMap)
                ops++
            }
            for (pm in staleSchedules) {
                if (ops >= 400) break
                batch.update(db.collection(COLLECTION_PM_SCHEDULES).document(pm.id), updateMap)
                ops++
            }
            for (asset in staleAssets) {
                if (ops >= 400) break
                batch.update(db.collection(COLLECTION_ASSETS).document(asset.id), updateMap)
                ops++
            }
            for (photo in stalePhotos) {
                if (ops >= 400) break
                batch.update(db.collection(COLLECTION_TICKET_PHOTOS).document(photo.id), photoUpdateMap)
                ops++
            }
            if (ops > 0) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sync_members/${workspace.id}")
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Work Orders & Before/After Photos
    // -------------------------------------------------------------------------
    suspend fun createWorkOrder(
        workspace: Workspace,
        title: String,
        description: String?,
        mainCategory: MainFaultCategory,
        selectedFaults: List<String>,
        category: MaintenanceCategory,
        priority: WorkOrderPriority,
        branch: StoreBranch,
        zoneDetail: String?,
        assetId: String?,
        assetName: String?,
        contractorName: String?,
        contractorScope: ContractorScope?,
        assigneeName: String?,
        beforePhotosBase64: List<String>
    ): Result<String> {
        var docPath = COLLECTION_WORK_ORDERS
        return try {
            val uid = requireUserId()
            val trimmedTitle = title.trim().take(120)
            require(trimmedTitle.length >= 2) { "Title must be at least 2 characters." }
            val locationSummary = buildString {
                append("${branch.region} • ${branch.code} (${branch.name})")
                val zone = zoneDetail?.trim()?.takeIf { it.isNotEmpty() }
                if (zone != null) append(" - $zone")
            }.take(120)

            val docRef = db.collection(COLLECTION_WORK_ORDERS).document()
            docPath = docRef.path
            val members = workspace.memberUids.ifEmpty { listOf(uid) }
            val cleanPhotos = beforePhotosBase64
                .filter { it.length in 10..480_000 }
                .take(MAX_PHOTOS_PER_STAGE)

            val rawMap = mapOf<String, Any?>(
                "workspaceId" to workspace.id,
                "memberUids" to members,
                "ticketNumber" to generateTicketNumber(),
                "title" to trimmedTitle,
                "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                "category" to category.wireValue,
                "mainCategory" to mainCategory.wireValue,
                "selectedFaults" to selectedFaults.take(30),
                "priority" to priority.wireValue,
                "status" to WorkOrderStatus.OPEN.wireValue,
                "region" to branch.region.take(60),
                "branchCode" to branch.code.take(40),
                "branchName" to branch.name.take(80),
                "location" to locationSummary,
                "assetId" to assetId?.trim()?.takeIf { it.isNotEmpty() },
                "assetName" to assetName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "reporterId" to uid,
                "reporterName" to currentDisplayName(),
                "contractorName" to contractorName?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "contractorScope" to contractorScope?.wireValue,
                "assigneeName" to assigneeName?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "beforePhotoCount" to cleanPhotos.size,
                "afterPhotoCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()

            // Upload each before-photo as its own document in /ticketPhotos
            val uploaderName = currentDisplayName()
            for (b64 in cleanPhotos) {
                val photoRef = db.collection(COLLECTION_TICKET_PHOTOS).document()
                val photoPayload = mapOf<String, Any>(
                    "workspaceId" to workspace.id,
                    "workOrderId" to docRef.id,
                    "memberUids" to members,
                    "stage" to PhotoStage.BEFORE.wireValue,
                    "imageBase64" to b64,
                    "uploadedBy" to uid,
                    "uploadedByName" to uploaderName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                photoRef.set(photoPayload).await()
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTicketPhotos(
        workspace: Workspace,
        workOrder: WorkOrder,
        stage: PhotoStage,
        photosBase64: List<String>,
        currentStagePhotoCount: Int
    ): Result<Int> {
        var docPath = COLLECTION_TICKET_PHOTOS
        return try {
            val uid = requireUserId()
            val members = workspace.memberUids.ifEmpty { listOf(uid) }
            val uploaderName = currentDisplayName()
            val remainingSlots = (MAX_PHOTOS_PER_STAGE - currentStagePhotoCount).coerceAtLeast(0)
            val cleanPhotos = photosBase64
                .filter { it.length in 10..480_000 }
                .take(remainingSlots)

            if (cleanPhotos.isEmpty()) return Result.success(0)

            var uploaded = 0
            for (b64 in cleanPhotos) {
                val photoRef = db.collection(COLLECTION_TICKET_PHOTOS).document()
                docPath = photoRef.path
                val photoPayload = mapOf<String, Any>(
                    "workspaceId" to workspace.id,
                    "workOrderId" to workOrder.id,
                    "memberUids" to members,
                    "stage" to stage.wireValue,
                    "imageBase64" to b64,
                    "uploadedBy" to uid,
                    "uploadedByName" to uploaderName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                photoRef.set(photoPayload).await()
                uploaded++
            }

            // Update photo counter on the work order if not closed
            if (workOrder.statusEnum() != WorkOrderStatus.CLOSED) {
                val countField = if (stage == PhotoStage.BEFORE) "beforePhotoCount" else "afterPhotoCount"
                val newCount = (currentStagePhotoCount + uploaded).coerceAtMost(30)
                db.collection(COLLECTION_WORK_ORDERS).document(workOrder.id)
                    .update(
                        mapOf(
                            countField to newCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            Result.success(uploaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTicketPhoto(
        photo: TicketPhoto,
        workOrder: WorkOrder,
        remainingCountForStage: Int
    ): Result<Unit> {
        val docPath = "$COLLECTION_TICKET_PHOTOS/${photo.id}"
        return try {
            requireUserId()
            require(photo.id.isNotBlank())
            db.collection(COLLECTION_TICKET_PHOTOS).document(photo.id).delete().await()
            if (workOrder.statusEnum() != WorkOrderStatus.CLOSED) {
                val countField = if (photo.stageEnum() == PhotoStage.BEFORE) "beforePhotoCount" else "afterPhotoCount"
                db.collection(COLLECTION_WORK_ORDERS).document(workOrder.id)
                    .update(
                        mapOf(
                            countField to remainingCountForStage.coerceIn(0, 30),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWorkOrder(
        workOrderId: String,
        status: WorkOrderStatus,
        contractorName: String?,
        contractorScope: ContractorScope?,
        assigneeName: String?,
        resolutionNotes: String?,
        priority: WorkOrderPriority? = null
    ): Result<Unit> {
        val docPath = "$COLLECTION_WORK_ORDERS/$workOrderId"
        return try {
            requireUserId()
            require(workOrderId.isNotBlank()) { "Work order ID must not be blank" }

            val updates = buildMap<String, Any> {
                put("status", status.wireValue)
                if (priority != null) put("priority", priority.wireValue)
                if (!contractorName.isNullOrBlank()) put("contractorName", contractorName.trim().take(80))
                if (contractorScope != null) put("contractorScope", contractorScope.wireValue)
                if (assigneeName != null) put("assigneeName", assigneeName.trim().take(80))
                if (resolutionNotes != null) put("resolutionNotes", resolutionNotes.trim().take(1000))
                put("updatedAt", FieldValue.serverTimestamp())
            }

            db.collection(COLLECTION_WORK_ORDERS).document(workOrderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkOrder(workOrderId: String, linkedPhotoIds: List<String> = emptyList()): Result<Unit> {
        val docPath = "$COLLECTION_WORK_ORDERS/$workOrderId"
        return try {
            requireUserId()
            require(workOrderId.isNotBlank())
            db.collection(COLLECTION_WORK_ORDERS).document(workOrderId).delete().await()
            for (photoId in linkedPhotoIds) {
                runCatching {
                    db.collection(COLLECTION_TICKET_PHOTOS).document(photoId).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Preventive Maintenance Schedules & Checklists
    // -------------------------------------------------------------------------
    suspend fun createPmSchedule(
        workspace: Workspace,
        title: String,
        category: MaintenanceCategory,
        branch: StoreBranch?,
        location: String,
        frequency: PmFrequency,
        checklistItems: List<String>,
        assetId: String?,
        assetName: String?,
        nextDueEpochMs: Long
    ): Result<String> {
        var docPath = COLLECTION_PM_SCHEDULES
        return try {
            val uid = requireUserId()
            val trimmedTitle = title.trim()
            val trimmedLocation = location.trim().ifBlank {
                branch?.let { "${it.region} • ${it.code} (${it.name})" }.orEmpty()
            }.take(120)
            val cleanSteps = checklistItems.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
            require(trimmedTitle.length in 2..120) { "Title must be 2-120 characters." }
            require(trimmedLocation.length in 1..120) { "Location must be 1-120 characters." }
            require(cleanSteps.isNotEmpty()) { "At least one checklist item is required." }

            val docRef = db.collection(COLLECTION_PM_SCHEDULES).document()
            docPath = docRef.path

            val rawMap = mapOf<String, Any?>(
                "workspaceId" to workspace.id,
                "memberUids" to workspace.memberUids.ifEmpty { listOf(uid) },
                "title" to trimmedTitle,
                "category" to category.wireValue,
                "region" to branch?.region?.take(60),
                "branchCode" to branch?.code?.take(40),
                "branchName" to branch?.name?.take(80),
                "location" to trimmedLocation,
                "assetId" to assetId?.trim()?.takeIf { it.isNotEmpty() },
                "assetName" to assetName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "frequency" to frequency.wireValue,
                "nextDueEpochMs" to nextDueEpochMs.coerceAtLeast(0L),
                "checklistItems" to cleanSteps,
                "checkedIndices" to emptyList<Int>(),
                "completionCount" to 0L,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePmChecklistProgress(
        scheduleId: String,
        checkedIndices: List<Int>,
        notes: String?
    ): Result<Unit> {
        val docPath = "$COLLECTION_PM_SCHEDULES/$scheduleId"
        return try {
            requireUserId()
            require(scheduleId.isNotBlank())
            val updates = buildMap<String, Any> {
                put("checkedIndices", checkedIndices.distinct().sorted().take(20))
                if (notes != null) put("lastNotes", notes.trim().take(1000))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_PM_SCHEDULES).document(scheduleId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completePmInspection(
        schedule: PreventiveSchedule,
        notes: String?
    ): Result<Unit> {
        val docPath = "$COLLECTION_PM_SCHEDULES/${schedule.id}"
        return try {
            requireUserId()
            require(schedule.id.isNotBlank())
            val intervalMs = schedule.frequencyEnum().intervalDays * 24L * 60L * 60L * 1000L
            val nextDue = System.currentTimeMillis() + intervalMs

            val updates = buildMap<String, Any> {
                put("checkedIndices", emptyList<Int>())
                put("nextDueEpochMs", nextDue)
                put("lastCompletedAt", FieldValue.serverTimestamp())
                put("lastCompletedBy", currentDisplayName())
                if (notes != null) put("lastNotes", notes.trim().take(1000))
                put("completionCount", schedule.completionCount + 1L)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_PM_SCHEDULES).document(schedule.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePmSchedule(scheduleId: String): Result<Unit> {
        val docPath = "$COLLECTION_PM_SCHEDULES/$scheduleId"
        return try {
            requireUserId()
            require(scheduleId.isNotBlank())
            db.collection(COLLECTION_PM_SCHEDULES).document(scheduleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Assets & Equipment Inventory
    // -------------------------------------------------------------------------
    suspend fun createAsset(
        workspace: Workspace,
        assetCode: String,
        name: String,
        category: MaintenanceCategory,
        branch: StoreBranch?,
        location: String,
        manufacturer: String?,
        modelNumber: String?,
        condition: AssetCondition,
        notes: String?
    ): Result<String> {
        var docPath = COLLECTION_ASSETS
        return try {
            val uid = requireUserId()
            val trimmedCode = assetCode.trim().uppercase()
            val trimmedName = name.trim()
            val trimmedLocation = location.trim().ifBlank {
                branch?.let { "${it.region} • ${it.code} (${it.name})" }.orEmpty()
            }.take(120)
            require(trimmedCode.length in 2..32) { "Asset code must be 2-32 characters." }
            require(trimmedName.length in 2..120) { "Asset name must be 2-120 characters." }
            require(trimmedLocation.length in 1..120) { "Location must be 1-120 characters." }

            val docRef = db.collection(COLLECTION_ASSETS).document()
            docPath = docRef.path

            val rawMap = mapOf<String, Any?>(
                "workspaceId" to workspace.id,
                "memberUids" to workspace.memberUids.ifEmpty { listOf(uid) },
                "assetCode" to trimmedCode,
                "name" to trimmedName,
                "category" to category.wireValue,
                "region" to branch?.region?.take(60),
                "branchCode" to branch?.code?.take(40),
                "branchName" to branch?.name?.take(80),
                "location" to trimmedLocation,
                "manufacturer" to manufacturer?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "modelNumber" to modelNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "condition" to condition.wireValue,
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAssetCondition(
        assetId: String,
        condition: AssetCondition,
        notes: String?
    ): Result<Unit> {
        val docPath = "$COLLECTION_ASSETS/$assetId"
        return try {
            requireUserId()
            require(assetId.isNotBlank())
            val updates = buildMap<String, Any> {
                put("condition", condition.wireValue)
                if (notes != null) put("notes", notes.trim().take(1000))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_ASSETS).document(assetId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(assetId: String): Result<Unit> {
        val docPath = "$COLLECTION_ASSETS/$assetId"
        return try {
            requireUserId()
            require(assetId.isNotBlank())
            db.collection(COLLECTION_ASSETS).document(assetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_WORKSPACES = "workspaces"
        const val COLLECTION_INVITE_CODES = "inviteCodes"
        const val COLLECTION_WORK_ORDERS = "workOrders"
        const val COLLECTION_TICKET_PHOTOS = "ticketPhotos"
        const val COLLECTION_PM_SCHEDULES = "pmSchedules"
        const val COLLECTION_ASSETS = "assets"
        const val MAX_PHOTOS_PER_STAGE = 6
    }
}
