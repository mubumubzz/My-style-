package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AtelierCloudMerge
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.AtelierRepository
import com.example.data.AtelierRoomDatabase
import com.example.data.AtelierWorkspace
import com.example.data.BespokeOrder
import com.example.data.BranchInfo
import com.example.data.BranchStore
import com.example.data.BranchSummary
import com.example.data.CallLogRecord
import com.example.data.CashSessionRecord
import com.example.data.Category
import com.example.data.ExpenseRecord
import com.example.data.HeldPosBill
import com.example.data.OrderStatuses
import com.example.data.ProductItem
import com.example.data.RetailSale
import com.example.data.ShopSettings
import com.example.data.StaffMember
import com.example.data.TailorMaster
import com.example.data.WebhookResult
import com.example.data.WebhookService
import com.example.data.createEmptyBranchDatabase
import com.example.data.createSeedDatabase
import com.example.data.displayTimestamp
import com.example.data.nowIso
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrintSlipState(
    val order: BespokeOrder,
    val tab: String = "ALL"
)

data class AtelierUiState(
    val db: AtelierDatabase = AtelierDatabase(),
    val isLoading: Boolean = true,
    val workspace: AtelierWorkspace = AtelierWorkspace.BESPOKE,
    val isLocked: Boolean = false,
    val printSlip: PrintSlipState? = null,
    val prefillOrder: BespokeOrder? = null,
    val toastMessage: String? = null,
    val isSyncingWebhook: Boolean = false,
    val branches: List<BranchInfo> = emptyList(),
    val activeBranchId: String = "main",
    val branchSummaries: List<BranchSummary> = emptyList(),
    val isSyncingBranches: Boolean = false,
    val cloudBranchStatus: String = ""
)

class AtelierViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AtelierRepository = AtelierRepository(
        AtelierRoomDatabase.getInstance(application).atelierDao()
    )
    private val branchStore: BranchStore = BranchStore(application.applicationContext, repository)

    private val _uiState = MutableStateFlow(AtelierUiState())
    val uiState: StateFlow<AtelierUiState> = _uiState.asStateFlow()

    private var autoSyncJob: Job? = null
    private var localSaveJob: Job? = null
    private var suppressAutoSync = false
    @Volatile private var lastCloudSyncMs: Long = 0L
    @Volatile private var pendingFreshInstallRestore: Boolean = false

    private fun parseIsoMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return try {
            java.time.Instant.parse(iso.trim()).toEpochMilli()
        } catch (_: Exception) {
            try {
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.parse(iso.trim().take(19))?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }

    val activeStaff: StaffMember?
        get() {
            val db = _uiState.value.db
            return db.staff.find { it.id == db.activeStaffId } ?: db.staff.firstOrNull()
        }

    init {
        viewModelScope.launch {
            val hadExistingMain = repository.hasExistingState()
            pendingFreshInstallRestore = !hadExistingMain
            val mainDb = repository.ensureSeeded()
            branchStore.cacheBranch("main", mainDb)
            val deletedAtBoot = mainDb.settings.deletedBranchIds.map { it.trim() }.filter { it.isNotBlank() && it != "main" }.toSet()
            val baseRegistry = branchStore.loadRegistry(mainDb).filterNot { it.id in deletedAtBoot }
            val registry = baseRegistry.toMutableList().apply {
                for (cb in mainDb.settings.cloudBranches) {
                    if (cb.id.isBlank() || cb.id == "main" || cb.id in deletedAtBoot) continue
                    val idx = indexOfFirst { it.id == cb.id }
                    if (idx < 0) add(cb)
                    else if (this[idx].webhookUrl.isBlank() && cb.webhookUrl.isNotBlank()) {
                        this[idx] = this[idx].copy(webhookUrl = cb.webhookUrl)
                    }
                }
            }.toList()
            val savedActive = branchStore.getActiveBranchId()
            val resolvedId = if (registry.any { it.id == savedActive }) savedActive else registry.first().id
            branchStore.setActiveBranchId(resolvedId)
            val loaded = branchStore.loadBranch(resolvedId)
            val curWebhook = loaded.settings.webhookUrl.trim()
            val brLabel = registry.find { it.id == resolvedId }?.label ?: loaded.settings.branchLabel.ifBlank { "Main Branch" }
            val seeded = if (curWebhook.isBlank() || curWebhook == com.example.data.AtelierConstants.LEGACY_WEBHOOK_URL) {
                val patched = loaded.copy(
                    settings = loaded.settings.copy(
                        webhookUrl = com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL,
                        autoWebhookBackup = true,
                        branchId = resolvedId,
                        branchLabel = brLabel
                    )
                )
                branchStore.saveBranch(resolvedId, patched)
                patched
            } else {
                loaded.copy(settings = loaded.settings.copy(branchId = resolvedId, branchLabel = brLabel))
            }
            branchStore.cacheBranch(resolvedId, seeded)
            val summaries = branchStore.computeSummaries(registry)
            _uiState.update {
                it.copy(
                    db = seeded,
                    branches = registry,
                    activeBranchId = resolvedId,
                    branchSummaries = summaries,
                    isLoading = false,
                    isLocked = seeded.settings.pinLockEnabled
                )
            }
            // Restore all cloud branches from Google Sheets in the background (runs immediately on reinstall!)
            syncAllBranchesFromCloud(silent = true, force = pendingFreshInstallRestore)
        }
    }

    private fun updateDb(triggerSync: Boolean = true, transform: (AtelierDatabase) -> AtelierDatabase) {
        val state = _uiState.value
        val brId = state.activeBranchId
        val next = transform(state.db).let { updated ->
            val brInfo = state.branches.find { it.id == brId }
            updated.copy(
                settings = updated.settings.copy(
                    branchId = brId,
                    branchLabel = updated.settings.branchLabel.ifBlank { brInfo?.label ?: "Main Branch" }
                )
            )
        }
        val oldBr = state.branches.find { it.id == brId }
        val metaChanged = oldBr != null && (
            oldBr.label != next.settings.branchLabel.ifBlank { oldBr.label } ||
                oldBr.shopName != next.settings.name ||
                oldBr.address != next.settings.address ||
                oldBr.phone != next.settings.phone ||
                oldBr.trn != next.settings.trn ||
                oldBr.webhookUrl != next.settings.webhookUrl
            )
        val updatedBranches = if (metaChanged) {
            state.branches.map { br ->
                if (br.id == brId) {
                    br.copy(
                        label = next.settings.branchLabel.ifBlank { br.label },
                        shopName = next.settings.name,
                        address = next.settings.address,
                        phone = next.settings.phone,
                        trn = next.settings.trn,
                        webhookUrl = next.settings.webhookUrl
                    )
                } else br
            }
        } else {
            state.branches
        }
        // Instant memory update keeps Compose UI snappy with zero disk blocking
        branchStore.cacheBranch(brId, next)
        _uiState.update { it.copy(db = next, branches = updatedBranches) }

        // Debounce rapid local disk writes to avoid hammering Room / flash storage
        localSaveJob?.cancel()
        localSaveJob = viewModelScope.launch {
            delay(350)
            branchStore.saveBranch(brId, next)
            if (metaChanged) branchStore.saveRegistry(updatedBranches)
        }
        if (triggerSync && !suppressAutoSync && next.settings.autoWebhookBackup && next.settings.webhookUrl.isNotBlank()) {
            scheduleAutoFullSync(brId)
        }
    }

    private fun scheduleAutoFullSync(targetBranchId: String) {
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(1000)
            val state = _uiState.value
            if (state.activeBranchId != targetBranchId) return@launch
            val snapshot = state.db
            val url = snapshot.settings.webhookUrl.trim()
            if (!snapshot.settings.autoWebhookBackup || url.isBlank()) return@launch
            localSaveJob?.cancel()
            branchStore.saveBranch(targetBranchId, snapshot)
            val json = repository.exportJsonCompact(snapshot)
            val res = WebhookService.sendOrders(
                webhookUrl = url,
                event = "full_sync",
                orders = snapshot.orders,
                shopName = snapshot.settings.name,
                dbJson = json,
                branchId = targetBranchId,
                branchLabel = snapshot.settings.branchLabel.ifBlank { targetBranchId },
                shopAddress = snapshot.settings.address,
                shopPhone = snapshot.settings.phone,
                products = snapshot.products,
                categories = snapshot.categories
            )
            if (_uiState.value.activeBranchId != targetBranchId) return@launch
            updateDb(triggerSync = false) { prev ->
                prev.copy(
                    settings = prev.settings.copy(
                        lastWebhookSyncIso = if (res.ok) nowIso() else prev.settings.lastWebhookSyncIso,
                        lastWebhookStatus = if (res.ok) "Auto-synced ${nowIso().take(16).replace("T", " ")}" else res.message
                    )
                )
            }
        }
    }

    /** Flush any pending debounced auto-sync right away (e.g. when app goes to background). */
    fun flushPendingSync() {
        val job = autoSyncJob
        if (job?.isActive != true) return
        val brId = _uiState.value.activeBranchId
        job.cancel()
        autoSyncJob = viewModelScope.launch {
            val state = _uiState.value
            if (state.activeBranchId != brId) return@launch
            val snapshot = state.db
            val url = snapshot.settings.webhookUrl.trim()
            if (!snapshot.settings.autoWebhookBackup || url.isBlank()) return@launch
            branchStore.saveBranch(brId, snapshot)
            val json = repository.exportJsonCompact(snapshot)
            WebhookService.sendOrders(
                webhookUrl = url,
                event = "full_sync",
                orders = snapshot.orders,
                shopName = snapshot.settings.name,
                dbJson = json,
                branchId = brId,
                branchLabel = snapshot.settings.branchLabel.ifBlank { brId },
                shopAddress = snapshot.settings.address,
                shopPhone = snapshot.settings.phone,
                products = snapshot.products,
                categories = snapshot.categories
            )
        }
    }

    fun refreshBranchSummaries() {
        viewModelScope.launch {
            val state = _uiState.value
            branchStore.saveBranch(state.activeBranchId, state.db)
            val summaries = branchStore.computeSummaries(state.branches)
            _uiState.update { it.copy(branchSummaries = summaries) }
        }
    }

    fun switchBranch(branchId: String) {
        val state = _uiState.value
        if (branchId == state.activeBranchId) return
        val target = state.branches.find { it.id == branchId } ?: return
        autoSyncJob?.cancel()
        viewModelScope.launch {
            branchStore.saveBranch(state.activeBranchId, state.db)
            val loaded = branchStore.loadBranch(branchId)
            val normalized = loaded.copy(
                settings = loaded.settings.copy(
                    branchId = target.id,
                    branchLabel = target.label
                )
            )
            branchStore.setActiveBranchId(target.id)
            val summaries = branchStore.computeSummaries(state.branches)
            _uiState.update {
                it.copy(
                    db = normalized,
                    activeBranchId = target.id,
                    branchSummaries = summaries,
                    prefillOrder = null,
                    printSlip = null,
                    toastMessage = "Switched to ${target.label} (${target.shopName})"
                )
            }
        }
    }

    fun createBranch(
        label: String,
        shopName: String,
        address: String,
        phone: String,
        trn: String,
        webhookUrl: String,
        orderPrefix: String = "K-",
        orderStart: Int = 1001,
        posPrefix: String = "R-",
        posStart: Int = 1
    ) {
        val cleanLabel = label.trim()
        val cleanShop = shopName.trim().ifBlank { cleanLabel }
        if (cleanLabel.isBlank()) {
            showToast("Enter a branch name.")
            return
        }
        autoSyncJob?.cancel()
        val state = _uiState.value
        val curOwner = state.db.staff.find { it.role.equals("owner", ignoreCase = true) }
        val newId = "br_${System.currentTimeMillis().toString(36)}"
        val resolvedUrl = webhookUrl.trim().ifBlank { com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL }
        val cleanOrderPrefix = orderPrefix.trim().replace(Regex("\\s+"), "").ifBlank { "K-" }
        val cleanOrderStart = orderStart.coerceAtLeast(1)
        val cleanPosPrefix = posPrefix.trim().replace(Regex("\\s+"), "").ifBlank { "R-" }
        val cleanPosStart = posStart.coerceAtLeast(1)
        val newInfo = BranchInfo(
            id = newId,
            label = cleanLabel,
            shopName = cleanShop,
            address = address.trim(),
            phone = phone.trim(),
            trn = trn.trim(),
            webhookUrl = resolvedUrl,
            createdAtIso = nowIso(),
            orderBillPrefix = cleanOrderPrefix,
            orderStartNumber = cleanOrderStart,
            posBillPrefix = cleanPosPrefix,
            posStartNumber = cleanPosStart
        )
        val newDb = createEmptyBranchDatabase(
            branchId = newId,
            branchLabel = cleanLabel,
            shopName = cleanShop,
            address = address.trim(),
            phone = phone.trim(),
            trn = trn.trim(),
            webhookUrl = resolvedUrl,
            ownerName = curOwner?.name ?: "Owner",
            ownerPin = curOwner?.pin ?: "1234",
            orderBillPrefix = cleanOrderPrefix,
            orderStartNumber = cleanOrderStart,
            posBillPrefix = cleanPosPrefix,
            posStartNumber = cleanPosStart
        )
        val nextBranches = state.branches + newInfo
        viewModelScope.launch {
            branchStore.saveBranch(state.activeBranchId, state.db)
            branchStore.saveBranch(newId, newDb)
            branchStore.saveRegistry(nextBranches)
            branchStore.setActiveBranchId(newId)
            val summaries = branchStore.computeSummaries(nextBranches)
            _uiState.update {
                it.copy(
                    db = newDb,
                    branches = nextBranches,
                    activeBranchId = newId,
                    branchSummaries = summaries,
                    prefillOrder = null,
                    printSlip = null,
                    toastMessage = "Created & syncing branch: $cleanLabel"
                )
            }
            // Immediately push new branch to its own Sheet AND register in Master Registry (DEFAULT_WEBHOOK + main.settings.cloudBranches)
            val res = WebhookService.sendOrders(
                webhookUrl = resolvedUrl,
                event = "full_sync",
                orders = newDb.orders,
                shopName = newDb.settings.name,
                dbJson = repository.exportJsonCompact(newDb),
                branchId = newId,
                branchLabel = cleanLabel,
                shopAddress = newDb.settings.address,
                shopPhone = newDb.settings.phone,
                products = newDb.products,
                categories = newDb.categories,
                branchWebhookUrl = resolvedUrl
            )
            val regOk = syncRegistryToMaster(nextBranches, registerTarget = newInfo)
            if (res.ok || regOk) {
                _uiState.update { it.copy(cloudBranchStatus = "Cloud saved: $cleanLabel") }
            }
        }
    }

    private fun resolveMasterRegistryUrls(branches: List<BranchInfo>, activeDb: AtelierDatabase): List<String> {
        val mainUrl = branches.find { it.id == "main" }?.webhookUrl?.trim().orEmpty()
        val activeUrl = activeDb.settings.webhookUrl.trim()
        return listOf(com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL, mainUrl, activeUrl)
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()
    }

    private suspend fun syncRegistryToMaster(
        nextBranches: List<BranchInfo>,
        registerTarget: BranchInfo? = null,
        deleteBranchId: String? = null,
        deleteTargetUrl: String? = null
    ): Boolean {
        val mainLocal = branchStore.loadBranch("main")
        val nextDeleted = mainLocal.settings.deletedBranchIds
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "main" }
            .toMutableSet()
        if (!deleteBranchId.isNullOrBlank() && deleteBranchId != "main") {
            nextDeleted.add(deleteBranchId.trim())
        }
        if (registerTarget != null && registerTarget.id.isNotBlank()) {
            nextDeleted.remove(registerTarget.id.trim())
        }
        val cleanDeletedList = nextDeleted.toList()
        val cloudList = nextBranches.filter { it.id != "main" && it.id !in nextDeleted }
        val updatedMain = mainLocal.copy(
            settings = mainLocal.settings.copy(
                cloudBranches = cloudList,
                deletedBranchIds = cleanDeletedList
            )
        )
        branchStore.saveBranch("main", updatedMain)
        branchStore.cacheBranch("main", updatedMain)
        if (_uiState.value.activeBranchId == "main") {
            _uiState.update { it.copy(db = updatedMain) }
        }
        val mainUrl = updatedMain.settings.webhookUrl.trim()
        val masterUrls = listOfNotNull(
            com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL,
            mainUrl.takeIf { it.isNotBlank() },
            deleteTargetUrl?.trim()?.takeIf { it.isNotBlank() }
        ).filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()
        var anyOk = false
        for (mUrl in masterUrls) {
            if (registerTarget != null && (mUrl == com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL || mUrl == mainUrl)) {
                val r = WebhookService.sendOrders(
                    webhookUrl = mUrl,
                    event = "register_branch",
                    orders = emptyList(),
                    shopName = registerTarget.shopName,
                    branchId = registerTarget.id,
                    branchLabel = registerTarget.label,
                    shopAddress = registerTarget.address,
                    shopPhone = registerTarget.phone,
                    branchWebhookUrl = registerTarget.webhookUrl
                )
                if (r.ok) anyOk = true
            }
            if (deleteBranchId != null) {
                val d = WebhookService.sendOrders(
                    webhookUrl = mUrl,
                    event = "delete_branch",
                    orders = emptyList(),
                    shopName = updatedMain.settings.name,
                    branchId = deleteBranchId,
                    branchLabel = deleteBranchId
                )
                if (d.ok) anyOk = true
            }
            if (mUrl == com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL || mUrl == mainUrl) {
                val m = WebhookService.sendOrders(
                    webhookUrl = mUrl,
                    event = "full_sync",
                    orders = updatedMain.orders,
                    shopName = updatedMain.settings.name,
                    dbJson = repository.exportJsonCompact(updatedMain),
                    branchId = "main",
                    branchLabel = updatedMain.settings.branchLabel.ifBlank { "Main Branch" },
                    shopAddress = updatedMain.settings.address,
                    shopPhone = updatedMain.settings.phone,
                    products = updatedMain.products,
                    categories = updatedMain.categories
                )
                if (m.ok) anyOk = true
            }
        }
        return anyOk
    }

    fun updateBranchMeta(
        branchId: String,
        label: String,
        shopName: String,
        address: String,
        phone: String,
        trn: String,
        webhookUrl: String,
        orderPrefix: String = "K-",
        orderStart: Int = 1001,
        posPrefix: String = "R-",
        posStart: Int = 1
    ) {
        val state = _uiState.value
        val existing = state.branches.find { it.id == branchId } ?: return
        val cleanLabel = label.trim().ifBlank { existing.label }
        val cleanShop = shopName.trim().ifBlank { cleanLabel }
        val cleanUrl = webhookUrl.trim().ifBlank { existing.webhookUrl }
        val cleanOrderPrefix = orderPrefix.trim().replace(Regex("\\s+"), "").ifBlank { existing.orderBillPrefix.ifBlank { "K-" } }
        val cleanOrderStart = orderStart.coerceAtLeast(1)
        val cleanPosPrefix = posPrefix.trim().replace(Regex("\\s+"), "").ifBlank { existing.posBillPrefix.ifBlank { "R-" } }
        val cleanPosStart = posStart.coerceAtLeast(1)
        val nextBranches = state.branches.map { br ->
            if (br.id == branchId) br.copy(
                label = cleanLabel,
                shopName = cleanShop,
                address = address.trim(),
                phone = phone.trim(),
                trn = trn.trim(),
                webhookUrl = cleanUrl,
                orderBillPrefix = cleanOrderPrefix,
                orderStartNumber = cleanOrderStart,
                posBillPrefix = cleanPosPrefix,
                posStartNumber = cleanPosStart
            ) else br
        }
        viewModelScope.launch {
            branchStore.saveRegistry(nextBranches)
            if (branchId == state.activeBranchId) {
                val updatedDb = state.db.copy(
                    settings = state.db.settings.copy(
                        branchLabel = cleanLabel,
                        name = cleanShop,
                        address = address.trim(),
                        phone = phone.trim(),
                        trn = trn.trim(),
                        webhookUrl = cleanUrl,
                        orderBillPrefix = cleanOrderPrefix,
                        nextOrderNumber = cleanOrderStart,
                        posBillPrefix = cleanPosPrefix,
                        nextRetailBillNumber = cleanPosStart
                    )
                )
                branchStore.saveBranch(branchId, updatedDb)
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update { it.copy(db = updatedDb, branches = nextBranches, branchSummaries = summaries, toastMessage = "Updated $cleanLabel") }
                WebhookService.sendOrders(
                    webhookUrl = cleanUrl,
                    event = "full_sync",
                    orders = updatedDb.orders,
                    shopName = updatedDb.settings.name,
                    dbJson = repository.exportJsonCompact(updatedDb),
                    branchId = branchId,
                    branchLabel = cleanLabel,
                    shopAddress = updatedDb.settings.address,
                    shopPhone = updatedDb.settings.phone,
                    products = updatedDb.products,
                    categories = updatedDb.categories,
                    branchWebhookUrl = cleanUrl
                )
            } else {
                val otherDb = branchStore.loadBranch(branchId)
                val updatedOther = otherDb.copy(
                    settings = otherDb.settings.copy(
                        branchLabel = cleanLabel,
                        name = cleanShop,
                        address = address.trim(),
                        phone = phone.trim(),
                        trn = trn.trim(),
                        webhookUrl = cleanUrl,
                        orderBillPrefix = cleanOrderPrefix,
                        nextOrderNumber = cleanOrderStart,
                        posBillPrefix = cleanPosPrefix,
                        nextRetailBillNumber = cleanPosStart
                    )
                )
                branchStore.saveBranch(branchId, updatedOther)
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update { it.copy(branches = nextBranches, branchSummaries = summaries, toastMessage = "Updated $cleanLabel") }
                WebhookService.sendOrders(
                    webhookUrl = cleanUrl,
                    event = "full_sync",
                    orders = updatedOther.orders,
                    shopName = updatedOther.settings.name,
                    dbJson = repository.exportJsonCompact(updatedOther),
                    branchId = branchId,
                    branchLabel = cleanLabel,
                    shopAddress = updatedOther.settings.address,
                    shopPhone = updatedOther.settings.phone,
                    products = updatedOther.products,
                    categories = updatedOther.categories,
                    branchWebhookUrl = cleanUrl
                )
            }
            val updatedInfo = nextBranches.find { it.id == branchId }
            syncRegistryToMaster(nextBranches, registerTarget = if (branchId != "main") updatedInfo else null)
        }
    }

    fun deleteBranch(branchId: String) {
        val state = _uiState.value
        if (branchId == "main") {
            showToast("Main branch cannot be deleted.")
            return
        }
        if (state.branches.size <= 1) {
            showToast("At least one branch is required.")
            return
        }
        val deletedInfo = state.branches.find { it.id == branchId }
        val nextBranches = state.branches.filterNot { it.id == branchId }
        viewModelScope.launch {
            // Immediately record tombstone in main DB so cloud pull can NEVER resurrect this branch
            val mainLocal = branchStore.loadBranch("main")
            val nextDeleted = (mainLocal.settings.deletedBranchIds + branchId)
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "main" }
                .distinct()
            val updatedMain = mainLocal.copy(
                settings = mainLocal.settings.copy(
                    cloudBranches = nextBranches.filter { it.id != "main" },
                    deletedBranchIds = nextDeleted
                )
            )
            branchStore.saveBranch("main", updatedMain)
            branchStore.cacheBranch("main", updatedMain)
            branchStore.deleteBranchData(branchId)
            branchStore.saveRegistry(nextBranches)
            if (state.activeBranchId == branchId) {
                val fallback = nextBranches.first()
                val loaded = if (fallback.id == "main") updatedMain else branchStore.loadBranch(fallback.id)
                branchStore.setActiveBranchId(fallback.id)
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update {
                    it.copy(
                        db = loaded,
                        branches = nextBranches,
                        activeBranchId = fallback.id,
                        branchSummaries = summaries,
                        toastMessage = "Branch deleted permanently. Switched to ${fallback.label}."
                    )
                }
            } else {
                if (state.activeBranchId == "main") {
                    _uiState.update { it.copy(db = updatedMain) }
                }
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update { it.copy(branches = nextBranches, branchSummaries = summaries, toastMessage = "Branch deleted permanently.") }
            }
            syncRegistryToMaster(nextBranches, deleteBranchId = branchId, deleteTargetUrl = deletedInfo?.webhookUrl)
        }
    }

    fun syncAllBranchesFromCloud(silent: Boolean = false, force: Boolean = false) {
        val startState = _uiState.value
        if (startState.isSyncingBranches) return
        val nowMs = System.currentTimeMillis()
        if (silent && !force && lastCloudSyncMs > 0L && (nowMs - lastCloudSyncMs) < 8_000L) return
        val masterUrls = resolveMasterRegistryUrls(startState.branches, startState.db)
        if (masterUrls.isEmpty()) return
        val primaryMasterUrl = masterUrls.first()
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingBranches = true) }
            // Query ALL known registry URLs in parallel (DEFAULT_WEBHOOK, Main URL, active URL)
            val listResults = coroutineScope {
                masterUrls.map { u -> async { u to WebhookService.listCloudBranches(u) } }.awaitAll()
            }
            val okLists = listResults.filter { it.second.ok }
            if (okLists.isEmpty()) {
                val firstErr = listResults.firstOrNull()?.second?.message ?: "Cloud branch list failed."
                _uiState.update {
                    it.copy(
                        isSyncingBranches = false,
                        cloudBranchStatus = firstErr,
                        toastMessage = if (!silent) firstErr else it.toastMessage
                    )
                }
                return@launch
            }
            val localNow = _uiState.value
            val discoveredMap = LinkedHashMap<String, BranchInfo>()
            for ((srcUrl, res) in okLists) {
                for (cb in res.branches) {
                    val cleanCb = cb.copy(webhookUrl = cb.webhookUrl.ifBlank { srcUrl })
                    val prev = discoveredMap[cb.id]
                    if (prev == null) {
                        discoveredMap[cb.id] = cleanCb
                    } else {
                        val preferCustomUrl = when {
                            cleanCb.webhookUrl.isNotBlank() && cleanCb.webhookUrl != com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL -> cleanCb.webhookUrl
                            prev.webhookUrl.isNotBlank() -> prev.webhookUrl
                            else -> srcUrl
                        }
                        discoveredMap[cb.id] = prev.copy(
                            label = cleanCb.label.ifBlank { prev.label },
                            shopName = cleanCb.shopName.ifBlank { prev.shopName },
                            address = cleanCb.address.ifBlank { prev.address },
                            phone = cleanCb.phone.ifBlank { prev.phone },
                            trn = cleanCb.trn.ifBlank { prev.trn },
                            webhookUrl = preferCustomUrl
                        )
                    }
                }
            }

            // Ensure 'main' is pulled first so we can merge main.settings.cloudBranches & deletedBranchIds tombstones!
            val localMainBefore = branchStore.loadBranch("main")
            val mainPullUrl = discoveredMap["main"]?.webhookUrl?.ifBlank { primaryMasterUrl } ?: primaryMasterUrl
            val mainPull = WebhookService.pullFullState(mainPullUrl, "main")
            var mainParsed: AtelierDatabase? = null
            if (mainPull.ok && !mainPull.dbJson.isNullOrBlank()) {
                mainParsed = repository.importJson(mainPull.dbJson)
            }
            val deletedSet = (
                localMainBefore.settings.deletedBranchIds +
                    (mainParsed?.settings?.deletedBranchIds ?: emptyList())
                ).map { it.trim() }
                .filter { it.isNotBlank() && it != "main" }
                .toSet()

            // Remove any deleted branches from discoveredMap BEFORE merging
            deletedSet.forEach { discoveredMap.remove(it) }

            mainParsed?.settings?.cloudBranches?.forEach { cb ->
                if (cb.id.isBlank() || cb.id == "main" || cb.id in deletedSet) return@forEach
                val cleanUrl = cb.webhookUrl.trim().ifBlank { primaryMasterUrl }
                val prev = discoveredMap[cb.id]
                if (prev == null) {
                    discoveredMap[cb.id] = cb.copy(webhookUrl = cleanUrl)
                } else {
                    val customUrl = if (cleanUrl != com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL) cleanUrl else prev.webhookUrl.ifBlank { cleanUrl }
                    discoveredMap[cb.id] = prev.copy(
                        label = cb.label.ifBlank { prev.label },
                        shopName = cb.shopName.ifBlank { prev.shopName },
                        address = cb.address.ifBlank { prev.address },
                        phone = cb.phone.ifBlank { prev.phone },
                        trn = cb.trn.ifBlank { prev.trn },
                        webhookUrl = customUrl,
                        orderBillPrefix = cb.orderBillPrefix.ifBlank { prev.orderBillPrefix },
                        orderStartNumber = if (cb.orderStartNumber > 0) cb.orderStartNumber else prev.orderStartNumber,
                        posBillPrefix = cb.posBillPrefix.ifBlank { prev.posBillPrefix },
                        posStartNumber = if (cb.posStartNumber > 0) cb.posStartNumber else prev.posStartNumber
                    )
                }
            }

            // Persist merged tombstones into local main so deletions stay permanent
            val mergedDeletedList = deletedSet.toList()
            var removedCount = 0
            val allDiscovered = discoveredMap.values.filterNot { it.id in deletedSet }
            val merged = localNow.branches.filterNot {
                val drop = it.id in deletedSet
                if (drop) removedCount++
                drop
            }.toMutableList()
            for (delId in deletedSet) {
                branchStore.deleteBranchData(delId)
            }
            val cloudIds = allDiscovered.map { it.id }.toSet()
            var addedCount = 0
            var updatedCount = 0
            val wasFreshInstall = pendingFreshInstallRestore
            val newIds = mutableSetOf<String>()

            for (cb in allDiscovered) {
                if (cb.id in deletedSet) continue
                val existingIdx = merged.indexOfFirst { it.id == cb.id }
                if (existingIdx < 0) {
                    merged.add(cb)
                    newIds.add(cb.id)
                    addedCount++
                } else {
                    val cur = merged[existingIdx]
                    val nextUrl = when {
                        cb.webhookUrl.isNotBlank() && cb.webhookUrl != com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL -> cb.webhookUrl
                        cur.webhookUrl.isNotBlank() -> cur.webhookUrl
                        else -> cb.webhookUrl.ifBlank { primaryMasterUrl }
                    }
                    merged[existingIdx] = cur.copy(
                        label = cb.label.ifBlank { cur.label },
                        shopName = cb.shopName.ifBlank { cur.shopName },
                        address = cb.address.ifBlank { cur.address },
                        phone = cb.phone.ifBlank { cur.phone },
                        trn = cb.trn.ifBlank { cur.trn },
                        webhookUrl = nextUrl,
                        orderBillPrefix = cb.orderBillPrefix.ifBlank { cur.orderBillPrefix },
                        orderStartNumber = if (cb.orderStartNumber > 0) cb.orderStartNumber else cur.orderStartNumber,
                        posBillPrefix = cb.posBillPrefix.ifBlank { cur.posBillPrefix },
                        posStartNumber = if (cb.posStartNumber > 0) cb.posStartNumber else cur.posStartNumber
                    )
                }
            }

            // 1) Pull ALL non-main cloud branches in parallel from EACH branch's own webhookUrl!
            val otherPulls = coroutineScope {
                allDiscovered.filter { it.id != "main" }.map { cb ->
                    val targetUrl = cb.webhookUrl.ifBlank { primaryMasterUrl }
                    async { cb to WebhookService.pullFullState(targetUrl, cb.id) }
                }.awaitAll()
            }
            val mainCb = discoveredMap["main"]
            val pullResults = buildList {
                if (mainCb != null) add(mainCb to mainPull)
                addAll(otherPulls)
            }

            val hasPendingLocalWrite = autoSyncJob?.isActive == true
            val pushBackTargets = mutableListOf<Triple<BranchInfo, AtelierDatabase, String>>()
            for ((cb, pull) in pullResults) {
                if (!pull.ok || cb.id in deletedSet) continue
                val isNewLocal = cb.id in newIds
                val localBranch = if (cb.id == _uiState.value.activeBranchId) _uiState.value.db else branchStore.loadBranch(cb.id)
                val branchWebhook = merged.find { it.id == cb.id }?.webhookUrl?.ifBlank { primaryMasterUrl } ?: cb.webhookUrl.ifBlank { primaryMasterUrl }

                if (!pull.dbJson.isNullOrBlank()) {
                    val parsed = if (cb.id == "main" && mainParsed != null) mainParsed else repository.importJson(pull.dbJson)
                    if (parsed != null) {
                        val replaceWithCloud = wasFreshInstall || isNewLocal
                        val mergeRes = AtelierCloudMerge.merge(
                            local = localBranch,
                            cloud = parsed,
                            branchId = cb.id,
                            branchLabel = cb.label.ifBlank { parsed.settings.branchLabel },
                            branchWebhook = branchWebhook,
                            cloudUpdatedAt = pull.updatedAt,
                            fallbackItems = pull.fallbackItems,
                            replaceWithCloud = replaceWithCloud
                        )
                        val normalized = mergeRes.merged.copy(
                            settings = mergeRes.merged.settings.copy(
                                cloudBranches = if (cb.id == "main") merged.filter { it.id != "main" } else mergeRes.merged.settings.cloudBranches,
                                deletedBranchIds = if (cb.id == "main") mergedDeletedList else mergeRes.merged.settings.deletedBranchIds
                            )
                        )
                        val mainMetaChanged = cb.id == "main" && (
                            localBranch.settings.deletedBranchIds.toSet() != deletedSet ||
                                localBranch.settings.cloudBranches.any { it.id in deletedSet }
                            )
                        if (mergeRes.changedLocally || mainMetaChanged) {
                            branchStore.saveBranch(cb.id, normalized)
                            if (cb.id == _uiState.value.activeBranchId) {
                                _uiState.update { st ->
                                    st.copy(
                                        db = normalized,
                                        isLocked = if (wasFreshInstall) normalized.settings.pinLockEnabled else st.isLocked
                                    )
                                }
                            }
                            if (mergeRes.changedLocally) updatedCount++
                        }
                        if (mergeRes.needsPushBack && !(cb.id == localNow.activeBranchId && hasPendingLocalWrite)) {
                            pushBackTargets.add(Triple(cb.copy(webhookUrl = branchWebhook), normalized, branchWebhook))
                        }
                    }
                } else if (pull.fallbackItems.isNotEmpty()) {
                    // Merge any items recovered directly from Google Sheets Items_<branchId> tab!
                    val existingSkus = localBranch.products.map { it.sku.trim().lowercase() }.toMutableSet()
                    val delProdSet = localBranch.settings.deletedProductIds.toSet()
                    val extraItems = pull.fallbackItems.filter { fb ->
                        fb.id !in delProdSet &&
                            localBranch.products.none { it.id == fb.id } &&
                            (fb.sku.isBlank() || fb.sku.trim().lowercase() !in existingSkus)
                    }
                    if (extraItems.isNotEmpty()) {
                        val recovered = localBranch.copy(
                            products = localBranch.products + extraItems,
                            settings = localBranch.settings.copy(
                                branchId = cb.id,
                                branchLabel = cb.label.ifBlank { localBranch.settings.branchLabel },
                                webhookUrl = branchWebhook,
                                lastWebhookSyncIso = nowIso()
                            )
                        )
                        branchStore.saveBranch(cb.id, recovered)
                        if (cb.id == _uiState.value.activeBranchId) {
                            _uiState.update { st -> st.copy(db = recovered) }
                        }
                        updatedCount++
                    }
                }
            }

            // Push back merged databases that contained local-only items/orders so other phones receive them automatically!
            if (pushBackTargets.isNotEmpty()) {
                coroutineScope {
                    pushBackTargets.map { (cb, mergedDb, targetUrl) ->
                        async {
                            val ok = WebhookService.sendOrders(
                                webhookUrl = targetUrl,
                                event = "full_sync",
                                orders = mergedDb.orders,
                                shopName = mergedDb.settings.name,
                                dbJson = repository.exportJsonCompact(mergedDb),
                                branchId = cb.id,
                                branchLabel = cb.label.ifBlank { mergedDb.settings.branchLabel },
                                shopAddress = mergedDb.settings.address,
                                shopPhone = mergedDb.settings.phone,
                                products = mergedDb.products,
                                categories = mergedDb.categories,
                                branchWebhookUrl = targetUrl
                            ).ok
                            if (ok) {
                                val stamped = mergedDb.copy(
                                    settings = mergedDb.settings.copy(lastWebhookSyncIso = nowIso())
                                )
                                branchStore.saveBranch(cb.id, stamped)
                                if (cb.id == _uiState.value.activeBranchId && autoSyncJob?.isActive != true) {
                                    _uiState.update { st -> st.copy(db = stamped) }
                                }
                            }
                        }
                    }.awaitAll()
                }
            }

            if (wasFreshInstall && allDiscovered.isNotEmpty()) {
                pendingFreshInstallRestore = false
            }

            // 2) Upload any local-only branch not yet registered in Google Sheets AND register in master registry
            val localOnly = merged.filter { it.id !in cloudIds && it.id !in deletedSet }
            val pushedLocalCount = if (localOnly.isNotEmpty()) {
                val uploaded = coroutineScope {
                    localOnly.map { lb ->
                        async {
                            val ldb = branchStore.loadBranch(lb.id)
                            val targetUrl = lb.webhookUrl.ifBlank { primaryMasterUrl }
                            val ok = WebhookService.sendOrders(
                                webhookUrl = targetUrl,
                                event = "full_sync",
                                orders = ldb.orders,
                                shopName = ldb.settings.name,
                                dbJson = repository.exportJsonCompact(ldb),
                                branchId = lb.id,
                                branchLabel = lb.label,
                                shopAddress = ldb.settings.address,
                                shopPhone = ldb.settings.phone,
                                products = ldb.products,
                                categories = ldb.categories,
                                branchWebhookUrl = targetUrl
                            ).ok
                            if (ok) lb else null
                        }
                    }.awaitAll().filterNotNull()
                }
                if (uploaded.isNotEmpty()) {
                    for (lb in uploaded) {
                        syncRegistryToMaster(merged, registerTarget = if (lb.id != "main") lb else null)
                    }
                }
                uploaded.size
            } else 0

            lastCloudSyncMs = System.currentTimeMillis()
            val finalActiveId = if (_uiState.value.activeBranchId in deletedSet) {
                val fallback = merged.firstOrNull()?.id ?: "main"
                branchStore.setActiveBranchId(fallback)
                fallback
            } else _uiState.value.activeBranchId
            val finalActiveDb = if (finalActiveId != _uiState.value.activeBranchId) branchStore.loadBranch(finalActiveId) else _uiState.value.db
            branchStore.saveRegistry(merged)
            val summaries = branchStore.computeSummaries(merged)
            val statusTxt = "Cloud synced · ${merged.size} branch(es)" +
                (if (addedCount > 0) " (+$addedCount pulled)" else "") +
                (if (removedCount > 0) " (-$removedCount deleted)" else "") +
                (if (updatedCount > 0) " ($updatedCount updated)" else "") +
                (if (pushedLocalCount > 0) " (+$pushedLocalCount uploaded)" else "")
            _uiState.update {
                it.copy(
                    db = finalActiveDb,
                    activeBranchId = finalActiveId,
                    branches = merged,
                    branchSummaries = summaries,
                    isSyncingBranches = false,
                    cloudBranchStatus = statusTxt,
                    toastMessage = if (!silent || addedCount > 0 || updatedCount > 0 || removedCount > 0) statusTxt else it.toastMessage
                )
            }
        }
    }

    fun exportAllBranchesJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            branchStore.saveBranch(state.activeBranchId, state.db)
            val json = branchStore.exportAllBranchesJson(state.branches)
            onReady(json)
        }
    }

    fun importAllBranchesJson(json: String) {
        autoSyncJob?.cancel()
        viewModelScope.launch {
            val restored = branchStore.importAllBranchesJson(json)
            if (restored.isNullOrEmpty()) {
                showToast("Invalid backup file. Choose a MY STYLE .json backup.")
                return@launch
            }
            val nextActiveId = restored.find { it.id == _uiState.value.activeBranchId }?.id ?: restored.first().id
            branchStore.setActiveBranchId(nextActiveId)
            val loaded = branchStore.loadBranch(nextActiveId)
            val summaries = branchStore.computeSummaries(restored)
            _uiState.update {
                it.copy(
                    db = loaded,
                    branches = restored,
                    activeBranchId = nextActiveId,
                    branchSummaries = summaries,
                    toastMessage = "Restored ${restored.size} branch(es) permanently!"
                )
            }
        }
    }

    fun loadBranchCategories(branchId: String, onReady: (List<Category>) -> Unit) {
        val state = _uiState.value
        if (branchId == state.activeBranchId) {
            onReady(state.db.categories)
            return
        }
        viewModelScope.launch {
            val targetDb = branchStore.loadBranch(branchId)
            onReady(targetDb.categories)
        }
    }

    fun addProductToBranch(branchId: String, product: ProductItem) {
        val stampedProduct = product.copy(updatedAtIso = nowIso())
        val state = _uiState.value
        val targetInfo = state.branches.find { it.id == branchId }
        val brLabel = targetInfo?.label ?: branchId
        if (branchId == state.activeBranchId) {
            updateDb { prev -> prev.copy(products = listOf(stampedProduct) + prev.products) }
            refreshBranchSummaries()
            showToast("Added ${product.name} to $brLabel")
            return
        }
        viewModelScope.launch {
            val updatedOther = branchStore.addProductToBranch(branchId, stampedProduct)
            val summaries = branchStore.computeSummaries(_uiState.value.branches)
            _uiState.update {
                it.copy(
                    branchSummaries = summaries,
                    toastMessage = "Added ${product.name} to $brLabel"
                )
            }
            val url = updatedOther.settings.webhookUrl.trim()
            if (updatedOther.settings.autoWebhookBackup && url.isNotBlank()) {
                val json = repository.exportJsonCompact(updatedOther)
                WebhookService.sendOrders(
                    webhookUrl = url,
                    event = "full_sync",
                    orders = updatedOther.orders,
                    shopName = updatedOther.settings.name,
                    dbJson = json,
                    branchId = branchId,
                    branchLabel = brLabel,
                    shopAddress = updatedOther.settings.address,
                    shopPhone = updatedOther.settings.phone,
                    products = updatedOther.products,
                    categories = updatedOther.categories
                )
            }
        }
    }

    fun exportActiveStockCsv(): String {
        val db = _uiState.value.db
        return com.example.util.StockSheetCsvHelper.exportBranchItemsCsv(db.products, db.categories)
    }

    fun exportAllBranchesStockCsv(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            branchStore.saveBranch(state.activeBranchId, state.db)
            val map = linkedMapOf<String, AtelierDatabase>()
            for (br in state.branches) {
                map[br.id] = if (br.id == state.activeBranchId) state.db else branchStore.loadBranch(br.id)
            }
            onReady(com.example.util.StockSheetCsvHelper.exportAllBranchesItemsCsv(state.branches, map))
        }
    }

    fun importStockCsvIntoActiveBranch(csvText: String) {
        val state = _uiState.value
        val result = com.example.util.StockSheetCsvHelper.parseItemsCsv(
            csvText = csvText,
            existingProducts = state.db.products,
            existingCategories = state.db.categories
        )
        if (result.addedCount == 0 && result.updatedCount == 0) {
            showToast("No valid item rows found in CSV sheet.")
            return
        }
        updateDb { prev ->
            prev.copy(
                products = result.updatedProducts,
                categories = result.updatedCategories
            )
        }
        refreshBranchSummaries()
        val catNote = if (result.createdCategoriesCount > 0) ", ${result.createdCategoriesCount} new cat" else ""
        showToast("Sheet imported: ${result.addedCount} added, ${result.updatedCount} updated$catNote")
    }

    fun navigate(workspace: AtelierWorkspace) {
        val staff = activeStaff
        if (!AtelierLogic.canAccessWorkspace(staff, workspace)) {
            showToast("Owner or Shop Manager access required.")
            return
        }
        _uiState.update { it.copy(workspace = workspace) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun setLocked(locked: Boolean) {
        _uiState.update { it.copy(isLocked = locked) }
    }

    fun unlockWithStaff(member: StaffMember) {
        val dest = if (AtelierLogic.isTailorUser(member)) AtelierWorkspace.KOT else AtelierWorkspace.BESPOKE
        updateDb { it.copy(activeStaffId = member.id) }
        _uiState.update {
            it.copy(
                isLocked = false,
                workspace = dest,
                toastMessage = when {
                    AtelierLogic.isTailorUser(member) -> "Tailor view: ${member.name}"
                    AtelierLogic.isOwnerOrManager(member) -> "Welcome, ${member.name} (${AtelierLogic.roleBadgeLabel(member.role)})"
                    else -> "Shop Staff view: ${member.name}"
                }
            )
        }
    }

    fun addStaffMember(member: StaffMember) {
        updateDb { prev -> prev.copy(staff = prev.staff + member) }
        showToast("User \"${member.name}\" created (PIN: ${member.pin}).")
    }

    fun updateStaffPin(staffId: String, newPin: String) {
        val clean = newPin.filter { it.isDigit() }.take(4)
        if (clean.length != 4) {
            showToast("PIN must be exactly 4 digits.")
            return
        }
        updateDb { prev ->
            prev.copy(staff = prev.staff.map { if (it.id == staffId) it.copy(pin = clean) else it })
        }
        showToast("PIN updated.")
    }

    fun deleteStaffMember(staffId: String) {
        val db = _uiState.value.db
        if (db.staff.size <= 1) {
            showToast("At least one user account must remain.")
            return
        }
        if (db.activeStaffId == staffId) {
            showToast("Cannot delete the currently logged-in user.")
            return
        }
        updateDb { prev -> prev.copy(staff = prev.staff.filterNot { it.id == staffId }) }
        showToast("User removed.")
    }

    fun openPrintSlip(order: BespokeOrder, tab: String = "ALL") {
        _uiState.update { it.copy(printSlip = PrintSlipState(order, tab)) }
    }

    fun closePrintSlip() {
        _uiState.update { it.copy(printSlip = null) }
    }

    fun startReorderWithMeasurements(order: BespokeOrder) {
        _uiState.update { it.copy(prefillOrder = order, workspace = AtelierWorkspace.BESPOKE) }
    }

    fun consumePrefillOrder() {
        _uiState.update { it.copy(prefillOrder = null) }
    }

    fun saveOrder(order: BespokeOrder, openPrint: Boolean) {
        var deductedMeters = 0.0
        var savedOrderRef = order
        updateDb { prev ->
            val (updatedOrder, updatedProducts, totalDeducted) = AtelierLogic.deductFabricForOrder(
                order = order,
                products = prev.products,
                settings = prev.settings
            )
            val stampedOrder = updatedOrder.copy(updatedAtIso = nowIso())
            deductedMeters = totalDeducted
            savedOrderRef = stampedOrder
            prev.copy(
                orders = listOf(stampedOrder) + prev.orders,
                products = updatedProducts,
                settings = prev.settings.copy(nextOrderNumber = prev.settings.nextOrderNumber + 1)
            )
        }
        val msg = if (deductedMeters > 0.0) {
            "Order ${savedOrderRef.invoiceNo} saved! (-${AtelierLogic.formatMeters(deductedMeters)} fabric)"
        } else {
            "Order ${savedOrderRef.invoiceNo} saved!"
        }
        _uiState.update {
            it.copy(
                toastMessage = msg,
                printSlip = if (openPrint) PrintSlipState(savedOrderRef, "ALL") else it.printSlip
            )
        }
    }

    fun updateOrderDetails(updated: BespokeOrder) {
        var restoredM = 0.0
        var deductedM = 0.0
        updateDb { prev ->
            val existing = prev.orders.find { it.id == updated.id } ?: return@updateDb prev
            val isClosed = existing.status == OrderStatuses.CANCELLED || existing.status == OrderStatuses.REFUNDED
            val (productsAfterRestore, rM) = if (!isClosed) {
                AtelierLogic.restoreFabricForOrder(existing, prev.products, prev.settings)
            } else {
                prev.products to 0.0
            }
            restoredM = rM
            val itemsWithRates = updated.items.map { item ->
                val bd = AtelierLogic.calculateTailorPieceRate(item, prev.settings.tailorPricing)
                item.copy(
                    spec = item.spec.copy(
                        tailorPieceRate = bd.total,
                        deductedMeters = 0.0,
                        deductedProductId = ""
                    )
                )
            }
            val subtotal = itemsWithRates.sumOf { it.spec.price * it.spec.quantity.coerceAtLeast(1) }
            val discountAmt = AtelierLogic.computeDiscount(subtotal, updated.discountType, updated.discountValue)
            val totalAmt = (subtotal - discountAmt).coerceAtLeast(0.0)
            val vatAmt = AtelierLogic.extractIncludedVat(totalAmt, prev.settings.vatRate)
            val preDeductionOrder = updated.copy(
                items = itemsWithRates,
                subtotal = subtotal,
                discountAmount = discountAmt,
                totalAmount = totalAmt,
                vatAmount = vatAmt,
                updatedAtIso = nowIso()
            )
            val (finalOrder, finalProducts, dM) = if (!isClosed) {
                AtelierLogic.deductFabricForOrder(preDeductionOrder, productsAfterRestore, prev.settings)
            } else {
                Triple(preDeductionOrder, productsAfterRestore, 0.0)
            }
            deductedM = dM
            prev.copy(
                orders = prev.orders.map { if (it.id == finalOrder.id) finalOrder else it },
                products = finalProducts
            )
        }
        val netDelta = AtelierLogic.roundMeters(deductedM - restoredM)
        val note = when {
            netDelta > 0.01 -> " (-${AtelierLogic.formatMeters(netDelta)} fabric)"
            netDelta < -0.01 -> " (+${AtelierLogic.formatMeters(-netDelta)} fabric restored)"
            else -> ""
        }
        showToast("Order ${updated.invoiceNo} updated!$note")
    }

    fun completeRetailSale(sale: RetailSale) {
        updateDb { prev ->
            prev.copy(
                retailSales = listOf(sale) + prev.retailSales,
                products = prev.products.map { p ->
                    val lines = sale.items.filter { it.productId == p.id }
                    if (lines.isEmpty()) p
                    else if (AtelierLogic.isFootwearProduct(p) && p.footwearSizes.isNotEmpty()) {
                        lines.fold(p) { acc, line ->
                            AtelierLogic.adjustFootwearSizeQty(acc, line.selectedSizeVariantId, line.selectedSize, -line.qty)
                        }
                    } else {
                        val totSold = lines.sumOf { it.qty }
                        p.copy(stock = (p.stock - totSold).coerceAtLeast(0))
                    }
                },
                settings = prev.settings.copy(nextRetailBillNumber = prev.settings.nextRetailBillNumber + 1)
            )
        }
        showToast("Retail bill ${sale.billNo} completed!")
    }

    fun adjustProductFootwearSizeQty(productId: String, variantId: String, sizeLabel: String, delta: Int) {
        val ts = nowIso()
        updateDb { prev ->
            prev.copy(products = prev.products.map { p ->
                if (p.id == productId) {
                    AtelierLogic.adjustFootwearSizeQty(p, variantId, sizeLabel, delta).copy(updatedAtIso = ts)
                } else p
            })
        }
    }

    fun saveHeldPosBill(held: HeldPosBill) {
        updateDb { prev ->
            prev.copy(heldPosBills = listOf(held) + prev.heldPosBills.filterNot { it.id == held.id })
        }
        showToast("Bill held: ${held.label}")
    }

    fun deleteHeldPosBill(heldId: String) {
        updateDb { prev ->
            prev.copy(heldPosBills = prev.heldPosBills.filterNot { it.id == heldId })
        }
    }

    fun addCategory(category: Category) {
        val isFwCat = AtelierLogic.isFootwearCategoryName(category.name)
        var movedCount = 0
        val ts = nowIso()
        updateDb { prev ->
            val nextCats = prev.categories + category
            val nextProds = if (isFwCat) {
                prev.products.map { p ->
                    val currCatName = prev.categories.find { it.id == p.categoryId }?.name.orEmpty()
                    if (AtelierLogic.isFootwearProduct(p) && !AtelierLogic.isFootwearCategoryName(currCatName)) {
                        movedCount++
                        p.copy(categoryId = category.id, updatedAtIso = ts)
                    } else p
                }
            } else prev.products
            prev.copy(categories = nextCats, products = nextProds)
        }
        if (movedCount > 0) {
            showToast("Added ${category.name} & moved $movedCount footwear item${if (movedCount == 1) "" else "s"} into it.")
        } else {
            showToast("Category added.")
        }
    }

    fun updateCategory(category: Category) {
        val isFwCat = AtelierLogic.isFootwearCategoryName(category.name)
        var movedCount = 0
        val ts = nowIso()
        updateDb { prev ->
            val nextCats = prev.categories.map { if (it.id == category.id) category else it }
            val nextProds = if (isFwCat) {
                prev.products.map { p ->
                    val currCatName = prev.categories.find { it.id == p.categoryId }?.name.orEmpty()
                    if (AtelierLogic.isFootwearProduct(p) && p.categoryId != category.id && !AtelierLogic.isFootwearCategoryName(currCatName)) {
                        movedCount++
                        p.copy(categoryId = category.id, updatedAtIso = ts)
                    } else p
                }
            } else prev.products
            prev.copy(categories = nextCats, products = nextProds)
        }
        if (movedCount > 0) {
            showToast("Updated ${category.name} & moved $movedCount footwear item${if (movedCount == 1) "" else "s"} into it.")
        } else {
            showToast("Category updated.")
        }
    }

    fun moveCategory(categoryId: String, delta: Int) {
        updateDb { prev ->
            val list = prev.categories.toMutableList()
            val idx = list.indexOfFirst { it.id == categoryId }
            val target = idx + delta
            if (idx !in list.indices || target !in list.indices) return@updateDb prev
            val item = list.removeAt(idx)
            list.add(target, item)
            prev.copy(categories = list)
        }
    }

    fun deleteCategory(categoryId: String) {
        var movedCount = 0
        val ts = nowIso()
        updateDb { prev ->
            if (prev.categories.size <= 1) return@updateDb prev
            val nextCats = prev.categories.filterNot { it.id == categoryId }
            val fallbackId = nextCats.firstOrNull()?.id.orEmpty()
            val nextProds = prev.products.map { p ->
                if (p.categoryId == categoryId) {
                    movedCount++
                    p.copy(categoryId = fallbackId, updatedAtIso = ts)
                } else p
            }
            prev.copy(categories = nextCats, products = nextProds)
        }
        if (movedCount > 0) {
            showToast("Category deleted ($movedCount item${if (movedCount == 1) "" else "s"} moved).")
        } else {
            showToast("Category deleted.")
        }
    }

    fun moveAllFootwearToCategory(categoryId: String) {
        var movedCount = 0
        val ts = nowIso()
        var catName = "Footwear"
        updateDb { prev ->
            catName = prev.categories.find { it.id == categoryId }?.name ?: "Footwear"
            val nextProds = prev.products.map { p ->
                if (AtelierLogic.isFootwearProduct(p) && p.categoryId != categoryId) {
                    movedCount++
                    p.copy(categoryId = categoryId, updatedAtIso = ts)
                } else p
            }
            prev.copy(products = nextProds)
        }
        if (movedCount > 0) {
            showToast("Moved $movedCount footwear item${if (movedCount == 1) "" else "s"} into $catName.")
        } else {
            showToast("All footwear items are already in $catName.")
        }
    }

    fun addProduct(product: ProductItem) {
        val stamped = product.copy(updatedAtIso = nowIso())
        updateDb { prev -> prev.copy(products = listOf(stamped) + prev.products) }
        showToast("Product added to catalog.")
    }

    fun updateProductStock(productId: String, delta: Int) {
        val ts = nowIso()
        updateDb { prev ->
            prev.copy(products = prev.products.map {
                if (it.id == productId) it.copy(stock = (it.stock + delta).coerceAtLeast(0), updatedAtIso = ts) else it
            })
        }
    }

    fun setProductStock(productId: String, newStock: Int) {
        val safe = newStock.coerceAtLeast(0)
        val ts = nowIso()
        updateDb { prev ->
            prev.copy(products = prev.products.map {
                if (it.id == productId) it.copy(stock = safe, updatedAtIso = ts) else it
            })
        }
    }

    fun adjustProductMeters(productId: String, deltaMeters: Double) {
        updateDb { prev ->
            val std = if (prev.settings.fabricMetersStandard > 0.0) prev.settings.fabricMetersStandard else 3.5
            prev.copy(products = prev.products.map { p ->
                if (p.id == productId) {
                    val nextM = AtelierLogic.roundMeters((p.stockMeters + deltaMeters).coerceAtLeast(0.0))
                    p.copy(
                        isFabricMeters = true,
                        stockMeters = nextM,
                        stock = AtelierLogic.stitchablePieces(nextM, std)
                    )
                } else p
            })
        }
    }

    fun setProductMeters(productId: String, newMeters: Double) {
        val safeM = AtelierLogic.roundMeters(newMeters.coerceAtLeast(0.0))
        updateDb { prev ->
            val std = if (prev.settings.fabricMetersStandard > 0.0) prev.settings.fabricMetersStandard else 3.5
            prev.copy(products = prev.products.map { p ->
                if (p.id == productId) {
                    p.copy(
                        isFabricMeters = true,
                        stockMeters = safeM,
                        stock = AtelierLogic.stitchablePieces(safeM, std)
                    )
                } else p
            })
        }
    }

    fun adjustProductVariantMeters(productId: String, variantId: String, deltaMeters: Double) {
        updateDb { prev ->
            val std = if (prev.settings.fabricMetersStandard > 0.0) prev.settings.fabricMetersStandard else 3.5
            prev.copy(products = prev.products.map { p ->
                if (p.id == productId && p.variants.isNotEmpty()) {
                    val nextVariants = p.variants.map { v ->
                        if (v.id == variantId) {
                            v.copy(stockMeters = AtelierLogic.roundMeters((v.stockMeters + deltaMeters).coerceAtLeast(0.0)))
                        } else v
                    }
                    val totalM = AtelierLogic.roundMeters(nextVariants.sumOf { it.stockMeters.coerceAtLeast(0.0) })
                    val updated = p.copy(
                        isFabricMeters = true,
                        kind = "fabric",
                        variants = nextVariants,
                        stockMeters = totalM
                    )
                    updated.copy(stock = AtelierLogic.stitchablePiecesForProduct(updated, std))
                } else p
            })
        }
    }

    fun setProductVariantMeters(productId: String, variantId: String, newMeters: Double) {
        val safeM = AtelierLogic.roundMeters(newMeters.coerceAtLeast(0.0))
        updateDb { prev ->
            val std = if (prev.settings.fabricMetersStandard > 0.0) prev.settings.fabricMetersStandard else 3.5
            prev.copy(products = prev.products.map { p ->
                if (p.id == productId && p.variants.isNotEmpty()) {
                    val nextVariants = p.variants.map { v ->
                        if (v.id == variantId) v.copy(stockMeters = safeM) else v
                    }
                    val totalM = AtelierLogic.roundMeters(nextVariants.sumOf { it.stockMeters.coerceAtLeast(0.0) })
                    val updated = p.copy(
                        isFabricMeters = true,
                        kind = "fabric",
                        variants = nextVariants,
                        stockMeters = totalM
                    )
                    updated.copy(stock = AtelierLogic.stitchablePiecesForProduct(updated, std))
                } else p
            })
        }
    }

    fun updateProduct(product: ProductItem) {
        val stamped = product.copy(updatedAtIso = nowIso())
        updateDb { prev ->
            prev.copy(products = prev.products.map {
                if (it.id == stamped.id) stamped else it
            })
        }
        showToast("Updated ${product.name}.")
    }

    fun updateOrderStatus(orderId: String, status: String) {
        val mappedItemStatus = when (status) {
            OrderStatuses.IN_CUTTING -> "In Cutting"
            OrderStatuses.CUTTING_DONE -> "Cutting Done"
            OrderStatuses.IN_STITCHING -> "In Stitching"
            else -> "Ready"
        }
        val markAllDone = mappedItemStatus == "Ready"
        val resetDone = mappedItemStatus == "In Cutting" || mappedItemStatus == "Cutting Done"
        updateDb { prev ->
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        o.copy(
                            status = status,
                            items = o.items.map { item ->
                                val qty = item.spec.quantity.coerceAtLeast(1)
                                val nextNums = when {
                                    markAllDone -> (1..qty).toList()
                                    resetDone -> emptyList()
                                    else -> item.spec.completedPieceNumbers.filter { it in 1..qty }
                                }
                                item.copy(
                                    spec = item.spec.copy(
                                        itemStatus = mappedItemStatus,
                                        completedQty = nextNums.size,
                                        completedPieceNumbers = nextNums
                                    )
                                )
                            }
                        )
                    } else o
                }
            )
        }
        showToast("Status updated to $status")
    }

    fun updateOrderItemStatus(orderId: String, itemId: String, itemStatus: String) {
        updateDb { prev ->
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        val updatedItems = o.items.map { item ->
                            if (item.spec.id == itemId) {
                                val qty = item.spec.quantity.coerceAtLeast(1)
                                val nextNums = when (itemStatus) {
                                    "Ready" -> (1..qty).toList()
                                    "In Cutting", "Cutting Done" -> emptyList()
                                    else -> item.spec.completedPieceNumbers.filter { it in 1..qty }
                                }
                                item.copy(
                                    spec = item.spec.copy(
                                        itemStatus = itemStatus,
                                        completedQty = nextNums.size,
                                        completedPieceNumbers = nextNums
                                    )
                                )
                            } else item
                        }
                        val allReady = updatedItems.all { it.spec.itemStatus == "Ready" }
                        val anyStitch = updatedItems.any { it.spec.itemStatus == "In Stitching" || it.spec.itemStatus == "Ready" }
                        val anyCutDone = updatedItems.any { it.spec.itemStatus == "Cutting Done" }
                        val newOrderStatus = when {
                            allReady -> OrderStatuses.READY
                            anyStitch -> OrderStatuses.IN_STITCHING
                            anyCutDone -> OrderStatuses.CUTTING_DONE
                            else -> OrderStatuses.IN_CUTTING
                        }
                        o.copy(items = updatedItems, status = newOrderStatus)
                    } else o
                }
            )
        }
    }

    fun toggleOrderPieceCompleted(orderId: String, itemId: String, pieceNumber: Int) {
        var toastMsg: String? = null
        updateDb { prev ->
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        val updatedItems = o.items.map { item ->
                            if (item.spec.id == itemId) {
                                val qty = item.spec.quantity.coerceAtLeast(1)
                                val safeNum = pieceNumber.coerceIn(1, qty)
                                val current = AtelierLogic.effectiveCompletedPieceNumbers(item.spec).toMutableSet()
                                val nowDone = if (current.contains(safeNum)) {
                                    current.remove(safeNum)
                                    false
                                } else {
                                    current.add(safeNum)
                                    true
                                }
                                val sortedNums = current.sorted()
                                val nextItemStatus = when {
                                    sortedNums.size >= qty -> "Ready"
                                    sortedNums.isNotEmpty() -> "In Stitching"
                                    item.spec.itemStatus == "Ready" -> "In Stitching"
                                    else -> item.spec.itemStatus
                                }
                                toastMsg = "Piece P$safeNum ${if (nowDone) "done ✓" else "pending"} (${sortedNums.size}/$qty)"
                                item.copy(
                                    spec = item.spec.copy(
                                        itemStatus = nextItemStatus,
                                        completedQty = sortedNums.size,
                                        completedPieceNumbers = sortedNums
                                    )
                                )
                            } else item
                        }
                        val allReady = updatedItems.all { it.spec.itemStatus == "Ready" }
                        val anyInProgress = updatedItems.any {
                            it.spec.itemStatus == "In Stitching" || it.spec.itemStatus == "Ready" || it.spec.completedQty > 0
                        }
                        val anyCutDone = updatedItems.any { it.spec.itemStatus == "Cutting Done" }
                        val newOrderStatus = when {
                            o.status == OrderStatuses.DELIVERED || o.status == OrderStatuses.REFUNDED || o.status == OrderStatuses.CANCELLED -> o.status
                            allReady -> OrderStatuses.READY
                            anyInProgress -> OrderStatuses.IN_STITCHING
                            anyCutDone -> OrderStatuses.CUTTING_DONE
                            else -> OrderStatuses.IN_CUTTING
                        }
                        o.copy(items = updatedItems, status = newOrderStatus)
                    } else o
                }
            )
        }
        toastMsg?.let { showToast(it) }
    }

    fun stepOrderItemCompletedQty(orderId: String, itemId: String, delta: Int) {
        val order = _uiState.value.db.orders.find { it.id == orderId } ?: return
        val item = order.items.find { it.spec.id == itemId } ?: return
        val qty = item.spec.quantity.coerceAtLeast(1)
        val current = AtelierLogic.effectiveCompletedPieceNumbers(item.spec)
        val targetPiece = if (delta > 0) {
            (1..qty).firstOrNull { !current.contains(it) }
        } else {
            current.maxOrNull()
        } ?: return
        toggleOrderPieceCompleted(orderId, itemId, targetPiece)
    }

    fun settleAndDeliver(orderId: String, balanceAmount: Double, mode: String) {
        updateDb { prev ->
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        o.copy(
                            balancePaid = o.balancePaid + balanceAmount,
                            balancePaymentMode = mode,
                            status = OrderStatuses.DELIVERED,
                            deliveredAtIso = nowIso(),
                            items = o.items.map { item ->
                                val qty = item.spec.quantity.coerceAtLeast(1)
                                item.copy(
                                    spec = item.spec.copy(
                                        itemStatus = "Ready",
                                        completedQty = qty,
                                        completedPieceNumbers = (1..qty).toList()
                                    )
                                )
                            }
                        )
                    } else o
                }
            )
        }
        showToast("Order settled & marked Delivered!")
    }

    fun refundOrder(orderId: String, amount: Double, reason: String) {
        updateDb { prev ->
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        val paid = o.advancePaid + o.balancePaid
                        val safeRefund = if (amount >= 0.0) amount.coerceAtMost(o.totalAmount) else paid
                        o.copy(
                            status = OrderStatuses.REFUNDED,
                            refundAmount = safeRefund,
                            refundReason = reason.ifBlank { "Order refunded" },
                            refundedDateIso = nowIso().take(10)
                        )
                    } else o
                }
            )
        }
        showToast("Order marked Refunded.")
    }

    fun cancelOrder(orderId: String, reason: String) {
        var restored = 0.0
        updateDb { prev ->
            val target = prev.orders.find { it.id == orderId } ?: return@updateDb prev
            val alreadyClosed = target.status == OrderStatuses.CANCELLED || target.status == OrderStatuses.REFUNDED
            val (nextProducts, restoredM) = if (!alreadyClosed) {
                AtelierLogic.restoreFabricForOrder(target, prev.products, prev.settings)
            } else {
                prev.products to 0.0
            }
            restored = restoredM
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        o.copy(
                            status = OrderStatuses.CANCELLED,
                            refundReason = reason.ifBlank { "Order cancelled" },
                            refundedDateIso = nowIso().take(10)
                        )
                    } else o
                },
                products = nextProducts
            )
        }
        showToast(if (restored > 0.0) "Order cancelled (+${AtelierLogic.formatMeters(restored)} fabric restored)." else "Order cancelled.")
    }

    fun cancelRetailSale(saleId: String, reason: String) {
        updateDb { prev ->
            val target = prev.retailSales.find { it.id == saleId } ?: return@updateDb prev
            if (target.status == "Cancelled" || target.status == "Refunded") return@updateDb prev
            prev.copy(
                retailSales = prev.retailSales.map { s ->
                    if (s.id == saleId) s.copy(status = "Cancelled", refundReason = reason.ifBlank { "Bill cancelled" }) else s
                },
                products = prev.products.map { p ->
                    val lines = target.items.filter { it.productId == p.id }
                    if (lines.isEmpty()) p
                    else if (AtelierLogic.isFootwearProduct(p) && p.footwearSizes.isNotEmpty()) {
                        lines.fold(p) { acc, line ->
                            AtelierLogic.adjustFootwearSizeQty(acc, line.selectedSizeVariantId, line.selectedSize, line.qty)
                        }
                    } else {
                        p.copy(stock = p.stock + lines.sumOf { it.qty })
                    }
                }
            )
        }
        showToast("Retail bill cancelled & stock restored.")
    }

    fun refundRetailSale(saleId: String, reason: String) {
        updateDb { prev ->
            val target = prev.retailSales.find { it.id == saleId } ?: return@updateDb prev
            if (target.status == "Cancelled" || target.status == "Refunded") return@updateDb prev
            prev.copy(
                retailSales = prev.retailSales.map { s ->
                    if (s.id == saleId) s.copy(status = "Refunded", refundReason = reason.ifBlank { "Customer refunded" }) else s
                },
                products = prev.products.map { p ->
                    val lines = target.items.filter { it.productId == p.id }
                    if (lines.isEmpty()) p
                    else if (AtelierLogic.isFootwearProduct(p) && p.footwearSizes.isNotEmpty()) {
                        lines.fold(p) { acc, line ->
                            AtelierLogic.adjustFootwearSizeQty(acc, line.selectedSizeVariantId, line.selectedSize, line.qty)
                        }
                    } else {
                        p.copy(stock = p.stock + lines.sumOf { it.qty })
                    }
                }
            )
        }
        showToast("Retail bill refunded & stock restored.")
    }

    fun deleteOrder(orderId: String) {
        var restored = 0.0
        updateDb { prev ->
            val target = prev.orders.find { it.id == orderId }
            val (nextProducts, restoredM) = if (target != null && target.status != OrderStatuses.CANCELLED && target.status != OrderStatuses.REFUNDED) {
                AtelierLogic.restoreFabricForOrder(target, prev.products, prev.settings)
            } else {
                prev.products to 0.0
            }
            restored = restoredM
            prev.copy(
                orders = prev.orders.filterNot { it.id == orderId },
                products = nextProducts,
                settings = prev.settings.copy(
                    deletedOrderIds = (prev.settings.deletedOrderIds + orderId).distinct()
                )
            )
        }
        showToast(if (restored > 0.0) "Order deleted (+${AtelierLogic.formatMeters(restored)} fabric restored)." else "Order deleted.")
    }

    fun logCall(customerName: String, customerPhone: String, invoiceNo: String?, type: String, note: String) {
        val staffName = activeStaff?.name ?: "Staff"
        val rec = CallLogRecord(
            id = AtelierLogic.uid("cl"),
            customerName = customerName,
            customerPhone = customerPhone,
            invoiceNo = invoiceNo,
            calledBy = staffName,
            dateTimeDisplay = displayTimestamp(),
            type = type,
            note = note
        )
        updateDb { prev -> prev.copy(callLogs = listOf(rec) + prev.callLogs) }
    }

    fun markReminderSent(orderId: String) {
        val order = _uiState.value.db.orders.find { it.id == orderId } ?: return
        val nextCount = order.reminderCount + 1
        val staffName = activeStaff?.name ?: "Staff"
        val rec = CallLogRecord(
            id = AtelierLogic.uid("cl"),
            customerName = order.customerName,
            customerPhone = order.customerPhone,
            invoiceNo = order.invoiceNo,
            calledBy = staffName,
            dateTimeDisplay = displayTimestamp(),
            type = "WhatsApp Reminder",
            note = "Weekly ready pickup reminder #$nextCount sent"
        )
        updateDb { prev ->
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        o.copy(lastReminderSentIso = nowIso(), reminderCount = nextCount)
                    } else o
                },
                callLogs = listOf(rec) + prev.callLogs
            )
        }
        showToast("Reminder #$nextCount logged for ${order.invoiceNo}")
    }

    fun updateSettings(transform: (ShopSettings) -> ShopSettings) {
        var changedBranchSeq: ShopSettings? = null
        val curBranchId = _uiState.value.activeBranchId
        updateDb { prev ->
            val nextSettings = transform(prev.settings)
            if (
                nextSettings.orderBillPrefix != prev.settings.orderBillPrefix ||
                nextSettings.nextOrderNumber != prev.settings.nextOrderNumber ||
                nextSettings.posBillPrefix != prev.settings.posBillPrefix ||
                nextSettings.nextRetailBillNumber != prev.settings.nextRetailBillNumber
            ) {
                changedBranchSeq = nextSettings
            }
            val nextProducts = if (nextSettings.fabricMetersStandard != prev.settings.fabricMetersStandard) {
                val std = if (nextSettings.fabricMetersStandard > 0.0) nextSettings.fabricMetersStandard else 3.5
                prev.products.map { p ->
                    if (AtelierLogic.isFabricRoll(p)) {
                        p.copy(stock = AtelierLogic.stitchablePiecesForProduct(p, std))
                    } else p
                }
            } else prev.products
            prev.copy(settings = nextSettings, products = nextProducts)
        }
        changedBranchSeq?.let { ns ->
            val nextBranches = _uiState.value.branches.map { br ->
                if (br.id == curBranchId) br.copy(
                    orderBillPrefix = ns.orderBillPrefix.trim().ifBlank { "K-" },
                    orderStartNumber = ns.nextOrderNumber.coerceAtLeast(1),
                    posBillPrefix = ns.posBillPrefix.trim().ifBlank { "R-" },
                    posStartNumber = ns.nextRetailBillNumber.coerceAtLeast(1)
                ) else br
            }
            viewModelScope.launch {
                branchStore.saveRegistry(nextBranches)
                _uiState.update { it.copy(branches = nextBranches) }
            }
        }
    }

    fun addFabricOption(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        updateDb { prev ->
            val nextDeleted = prev.settings.deletedFabricOptions.filterNot { it.equals(clean, ignoreCase = true) }
            val nextOpts = if (prev.fabricOptions.any { it.equals(clean, ignoreCase = true) }) {
                prev.fabricOptions
            } else {
                listOf(clean) + prev.fabricOptions
            }
            prev.copy(
                fabricOptions = nextOpts,
                settings = prev.settings.copy(deletedFabricOptions = nextDeleted)
            )
        }
        showToast("Fabric \"$clean\" added.")
    }

    fun deleteFabricOption(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        var removed = false
        updateDb { prev ->
            val nextDeleted = (prev.settings.deletedFabricOptions + clean)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            val deletedSet = nextDeleted.map { it.lowercase() }.toSet()
            val combinedRemaining = (prev.fabricOptions + AtelierConstants.DEFAULT_FABRICS)
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.lowercase() !in deletedSet }
                .distinctBy { it.lowercase() }
            if (combinedRemaining.isEmpty()) {
                prev
            } else {
                removed = true
                prev.copy(
                    fabricOptions = prev.fabricOptions.filterNot { it.trim().equals(clean, ignoreCase = true) },
                    settings = prev.settings.copy(
                        deletedFabricOptions = nextDeleted,
                        fabricPrices = prev.settings.fabricPrices.filterKeys { !it.trim().equals(clean, ignoreCase = true) },
                        fabricMetersMap = prev.settings.fabricMetersMap.filterKeys { !it.trim().equals(clean, ignoreCase = true) }
                    )
                )
            }
        }
        if (removed) showToast("Deleted fabric \"$clean\".")
        else showToast("Keep at least 1 fabric option.")
    }

    fun deleteProduct(productId: String) {
        val clean = productId.trim()
        if (clean.isEmpty()) return
        var removedName = ""
        updateDb { prev ->
            val target = prev.products.find { it.id == clean }
            if (target == null) prev
            else {
                removedName = target.name
                val nextDeleted = (prev.settings.deletedProductIds + clean).distinct()
                prev.copy(
                    products = prev.products.filterNot { it.id == clean },
                    settings = prev.settings.copy(deletedProductIds = nextDeleted)
                )
            }
        }
        if (removedName.isNotBlank()) {
            showToast("Deleted \"$removedName\".")
        }
    }

    fun addWorkTagOption(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        updateDb { prev ->
            if (prev.workTagOptions.contains(clean)) prev
            else prev.copy(workTagOptions = prev.workTagOptions + clean)
        }
        showToast("Work option added.")
    }

    fun addTailor(tailor: TailorMaster) {
        updateDb { prev -> prev.copy(tailors = prev.tailors + tailor) }
        showToast("Tailor ${tailor.name} added.")
    }

    fun toggleTailorActive(id: String) {
        updateDb { prev ->
            prev.copy(tailors = prev.tailors.map { if (it.id == id) it.copy(active = !it.active) else it })
        }
    }

    fun deleteTailor(id: String) {
        updateDb { prev -> prev.copy(tailors = prev.tailors.filterNot { it.id == id }) }
    }

    fun addExpense(expense: ExpenseRecord) {
        updateDb { prev -> prev.copy(expenses = listOf(expense) + prev.expenses) }
        showToast("Expense logged.")
    }

    fun addCashSession(record: CashSessionRecord) {
        updateDb { prev -> prev.copy(cashSessions = listOf(record) + prev.cashSessions) }
        showToast("Cash drawer entry recorded.")
    }

    fun testWebhook(url: String) {
        val state = _uiState.value
        val brId = state.activeBranchId
        val brLabel = state.db.settings.branchLabel.ifBlank { brId }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingWebhook = true) }
            val res: WebhookResult = WebhookService.sendOrders(
                webhookUrl = url,
                event = "test_ping",
                orders = emptyList(),
                shopName = state.db.settings.name,
                branchId = brId,
                branchLabel = brLabel,
                shopAddress = state.db.settings.address,
                shopPhone = state.db.settings.phone
            )
            updateDb(triggerSync = false) { prev ->
                prev.copy(
                    settings = prev.settings.copy(
                        webhookUrl = url.trim(),
                        lastWebhookSyncIso = if (res.ok) nowIso() else prev.settings.lastWebhookSyncIso,
                        lastWebhookStatus = res.message
                    )
                )
            }
            _uiState.update { it.copy(isSyncingWebhook = false, toastMessage = res.message) }
        }
    }

    fun syncAllOrdersToWebhook(url: String) {
        val state = _uiState.value
        val brId = state.activeBranchId
        val brLabel = state.db.settings.branchLabel.ifBlank { brId }
        val db = state.db.copy(settings = state.db.settings.copy(webhookUrl = url.trim(), branchId = brId, branchLabel = brLabel))
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingWebhook = true) }
            val fullJson = repository.exportJsonCompact(db)
            val res = WebhookService.sendOrders(
                webhookUrl = url,
                event = "full_sync",
                orders = db.orders,
                shopName = db.settings.name,
                dbJson = fullJson,
                branchId = brId,
                branchLabel = brLabel,
                shopAddress = db.settings.address,
                shopPhone = db.settings.phone,
                products = db.products,
                categories = db.categories
            )
            updateDb(triggerSync = false) { prev ->
                prev.copy(
                    settings = prev.settings.copy(
                        webhookUrl = url.trim(),
                        lastWebhookSyncIso = if (res.ok) nowIso() else prev.settings.lastWebhookSyncIso,
                        lastWebhookStatus = res.message
                    )
                )
            }
            _uiState.update { it.copy(isSyncingWebhook = false, toastMessage = res.message) }
        }
    }

    fun pullFromWebhook(url: String) {
        val state = _uiState.value
        val brId = state.activeBranchId
        val brLabel = state.db.settings.branchLabel.ifBlank { brId }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingWebhook = true) }
            val res = WebhookService.pullFullState(url, branchId = brId)
            if (res.ok && !res.dbJson.isNullOrBlank()) {
                val parsed = repository.importJson(res.dbJson)
                if (parsed != null) {
                    suppressAutoSync = true
                    val mergeRes = AtelierCloudMerge.merge(
                        local = _uiState.value.db,
                        cloud = parsed,
                        branchId = brId,
                        branchLabel = brLabel,
                        branchWebhook = url.trim(),
                        cloudUpdatedAt = res.updatedAt,
                        fallbackItems = res.fallbackItems,
                        replaceWithCloud = false
                    )
                    val merged = mergeRes.merged.copy(
                        settings = mergeRes.merged.settings.copy(
                            webhookUrl = url.trim(),
                            branchId = brId,
                            branchLabel = brLabel,
                            lastWebhookSyncIso = nowIso(),
                            lastWebhookStatus = res.message
                        )
                    )
                    updateDb(triggerSync = mergeRes.needsPushBack) { merged }
                    suppressAutoSync = false
                    _uiState.update { it.copy(isSyncingWebhook = false, toastMessage = "Synced [$brLabel] from Google Sheet!") }
                    return@launch
                }
            } else if (res.ok && res.fallbackItems.isNotEmpty()) {
                val cur = _uiState.value.db
                val existingSkus = cur.products.map { it.sku.trim().lowercase() }.toSet()
                val extra = res.fallbackItems.filter { it.sku.isBlank() || it.sku.trim().lowercase() !in existingSkus }
                if (extra.isNotEmpty()) {
                    updateDb(triggerSync = true) { prev -> prev.copy(products = prev.products + extra) }
                }
                _uiState.update { it.copy(isSyncingWebhook = false, toastMessage = "Merged ${extra.size} item(s) from Google Sheet.") }
                return@launch
            }
            updateDb(triggerSync = false) { prev ->
                prev.copy(
                    settings = prev.settings.copy(
                        webhookUrl = url.trim(),
                        lastWebhookStatus = res.message
                    )
                )
            }
            _uiState.update { it.copy(isSyncingWebhook = false, toastMessage = res.message) }
        }
    }

    fun exportBackupJson(): String = repository.exportJson(_uiState.value.db)

    fun resetToDemoData() {
        val brId = _uiState.value.activeBranchId
        if (brId == "main") {
            val seed = createSeedDatabase()
            updateDb { seed }
            showToast("Reset Main Branch to default demo data.")
        } else {
            val info = _uiState.value.branches.find { it.id == brId } ?: return
            val empty = createEmptyBranchDatabase(
                branchId = info.id,
                branchLabel = info.label,
                shopName = info.shopName,
                address = info.address,
                phone = info.phone,
                trn = info.trn,
                webhookUrl = info.webhookUrl
            )
            updateDb { empty }
            showToast("Cleared ${info.label} back to empty branch.")
        }
    }
}
