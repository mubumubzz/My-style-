package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
    val branchSummaries: List<BranchSummary> = emptyList()
)

class AtelierViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AtelierRepository = AtelierRepository(
        AtelierRoomDatabase.getInstance(application).atelierDao()
    )
    private val branchStore: BranchStore = BranchStore(application.applicationContext, repository)

    private val _uiState = MutableStateFlow(AtelierUiState())
    val uiState: StateFlow<AtelierUiState> = _uiState.asStateFlow()

    private var autoSyncJob: Job? = null
    private var suppressAutoSync = false

    val activeStaff: StaffMember?
        get() {
            val db = _uiState.value.db
            return db.staff.find { it.id == db.activeStaffId } ?: db.staff.firstOrNull()
        }

    init {
        viewModelScope.launch {
            val mainDb = repository.ensureSeeded()
            val registry = branchStore.loadRegistry(mainDb)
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
        val updatedBranches = state.branches.map { br ->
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
        val metaChanged = updatedBranches != state.branches
        _uiState.update { it.copy(db = next, branches = updatedBranches) }
        viewModelScope.launch {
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
            delay(2200)
            val state = _uiState.value
            if (state.activeBranchId != targetBranchId) return@launch
            val snapshot = state.db
            val url = snapshot.settings.webhookUrl.trim()
            if (!snapshot.settings.autoWebhookBackup || url.isBlank()) return@launch
            val json = repository.exportJson(snapshot)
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
        webhookUrl: String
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
        val newInfo = BranchInfo(
            id = newId,
            label = cleanLabel,
            shopName = cleanShop,
            address = address.trim(),
            phone = phone.trim(),
            trn = trn.trim(),
            webhookUrl = resolvedUrl,
            createdAtIso = nowIso()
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
            ownerPin = curOwner?.pin ?: "1234"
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
                    toastMessage = "Created clean branch: $cleanLabel"
                )
            }
        }
    }

    fun updateBranchMeta(
        branchId: String,
        label: String,
        shopName: String,
        address: String,
        phone: String,
        trn: String,
        webhookUrl: String
    ) {
        val state = _uiState.value
        val existing = state.branches.find { it.id == branchId } ?: return
        val cleanLabel = label.trim().ifBlank { existing.label }
        val cleanShop = shopName.trim().ifBlank { cleanLabel }
        val cleanUrl = webhookUrl.trim().ifBlank { existing.webhookUrl }
        val nextBranches = state.branches.map { br ->
            if (br.id == branchId) br.copy(
                label = cleanLabel,
                shopName = cleanShop,
                address = address.trim(),
                phone = phone.trim(),
                trn = trn.trim(),
                webhookUrl = cleanUrl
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
                        webhookUrl = cleanUrl
                    )
                )
                branchStore.saveBranch(branchId, updatedDb)
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update { it.copy(db = updatedDb, branches = nextBranches, branchSummaries = summaries, toastMessage = "Updated $cleanLabel") }
            } else {
                val otherDb = branchStore.loadBranch(branchId)
                val updatedOther = otherDb.copy(
                    settings = otherDb.settings.copy(
                        branchLabel = cleanLabel,
                        name = cleanShop,
                        address = address.trim(),
                        phone = phone.trim(),
                        trn = trn.trim(),
                        webhookUrl = cleanUrl
                    )
                )
                branchStore.saveBranch(branchId, updatedOther)
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update { it.copy(branches = nextBranches, branchSummaries = summaries, toastMessage = "Updated $cleanLabel") }
            }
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
        val nextBranches = state.branches.filterNot { it.id == branchId }
        viewModelScope.launch {
            branchStore.deleteBranchData(branchId)
            branchStore.saveRegistry(nextBranches)
            if (state.activeBranchId == branchId) {
                val fallback = nextBranches.first()
                val loaded = branchStore.loadBranch(fallback.id)
                branchStore.setActiveBranchId(fallback.id)
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update {
                    it.copy(
                        db = loaded,
                        branches = nextBranches,
                        activeBranchId = fallback.id,
                        branchSummaries = summaries,
                        toastMessage = "Branch deleted. Switched to ${fallback.label}."
                    )
                }
            } else {
                val summaries = branchStore.computeSummaries(nextBranches)
                _uiState.update { it.copy(branches = nextBranches, branchSummaries = summaries, toastMessage = "Branch deleted.") }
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
        val state = _uiState.value
        val targetInfo = state.branches.find { it.id == branchId }
        val brLabel = targetInfo?.label ?: branchId
        if (branchId == state.activeBranchId) {
            updateDb { prev -> prev.copy(products = listOf(product) + prev.products) }
            refreshBranchSummaries()
            showToast("Added ${product.name} to $brLabel")
            return
        }
        viewModelScope.launch {
            val updatedOther = branchStore.addProductToBranch(branchId, product)
            val summaries = branchStore.computeSummaries(_uiState.value.branches)
            _uiState.update {
                it.copy(
                    branchSummaries = summaries,
                    toastMessage = "Added ${product.name} to $brLabel"
                )
            }
            val url = updatedOther.settings.webhookUrl.trim()
            if (updatedOther.settings.autoWebhookBackup && url.isNotBlank()) {
                val json = repository.exportJson(updatedOther)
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
        val settings = _uiState.value.db.settings
        updateDb { prev ->
            prev.copy(
                orders = listOf(order) + prev.orders,
                settings = prev.settings.copy(nextOrderNumber = prev.settings.nextOrderNumber + 1)
            )
        }
        _uiState.update {
            it.copy(
                toastMessage = "Order ${order.invoiceNo} saved!",
                printSlip = if (openPrint) PrintSlipState(order, "ALL") else it.printSlip
            )
        }
        if (settings.autoWebhookBackup && settings.webhookUrl.isNotBlank()) {
            scheduleAutoFullSync(_uiState.value.activeBranchId)
        }
    }

    fun completeRetailSale(sale: RetailSale) {
        updateDb { prev ->
            prev.copy(
                retailSales = listOf(sale) + prev.retailSales,
                products = prev.products.map { p ->
                    val sold = sale.items.find { it.productId == p.id }
                    if (sold != null) p.copy(stock = (p.stock - sold.qty).coerceAtLeast(0)) else p
                },
                settings = prev.settings.copy(nextRetailBillNumber = prev.settings.nextRetailBillNumber + 1)
            )
        }
        showToast("Retail bill ${sale.billNo} completed!")
    }

    fun addCategory(category: Category) {
        updateDb { prev -> prev.copy(categories = prev.categories + category) }
        showToast("Category added.")
    }

    fun addProduct(product: ProductItem) {
        updateDb { prev -> prev.copy(products = listOf(product) + prev.products) }
        showToast("Product added to catalog.")
    }

    fun updateProductStock(productId: String, delta: Int) {
        updateDb { prev ->
            prev.copy(products = prev.products.map {
                if (it.id == productId) it.copy(stock = (it.stock + delta).coerceAtLeast(0)) else it
            })
        }
    }

    fun setProductStock(productId: String, newStock: Int) {
        val safe = newStock.coerceAtLeast(0)
        updateDb { prev ->
            prev.copy(products = prev.products.map {
                if (it.id == productId) it.copy(stock = safe) else it
            })
        }
    }

    fun updateProduct(product: ProductItem) {
        updateDb { prev ->
            prev.copy(products = prev.products.map {
                if (it.id == product.id) product else it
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
        updateDb { prev ->
            prev.copy(
                orders = prev.orders.map { o ->
                    if (o.id == orderId) {
                        o.copy(
                            status = OrderStatuses.CANCELLED,
                            refundReason = reason.ifBlank { "Order cancelled" },
                            refundedDateIso = nowIso().take(10)
                        )
                    } else o
                }
            )
        }
        showToast("Order cancelled.")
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
                    val line = target.items.find { it.productId == p.id }
                    if (line != null) p.copy(stock = p.stock + line.qty) else p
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
                    val line = target.items.find { it.productId == p.id }
                    if (line != null) p.copy(stock = p.stock + line.qty) else p
                }
            )
        }
        showToast("Retail bill refunded & stock restored.")
    }

    fun deleteOrder(orderId: String) {
        updateDb { prev -> prev.copy(orders = prev.orders.filterNot { it.id == orderId }) }
        showToast("Order deleted.")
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
        updateDb { prev -> prev.copy(settings = transform(prev.settings)) }
    }

    fun addFabricOption(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        updateDb { prev ->
            if (prev.fabricOptions.contains(clean)) prev
            else prev.copy(fabricOptions = listOf(clean) + prev.fabricOptions)
        }
        showToast("Fabric \"$clean\" added.")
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
            val fullJson = repository.exportJson(db)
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
                    val merged = parsed.copy(
                        settings = parsed.settings.copy(
                            webhookUrl = url.trim(),
                            branchId = brId,
                            branchLabel = brLabel,
                            lastWebhookSyncIso = nowIso(),
                            lastWebhookStatus = res.message
                        )
                    )
                    updateDb(triggerSync = false) { merged }
                    suppressAutoSync = false
                    _uiState.update { it.copy(isSyncingWebhook = false, toastMessage = "Synced [$brLabel] from Google Sheet!") }
                    return@launch
                }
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
