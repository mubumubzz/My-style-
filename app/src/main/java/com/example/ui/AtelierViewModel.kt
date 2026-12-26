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
    val isSyncingWebhook: Boolean = false
)

class AtelierViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AtelierRepository = AtelierRepository(
        AtelierRoomDatabase.getInstance(application).atelierDao()
    )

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
            val loaded = repository.ensureSeeded()
            val curWebhook = loaded.settings.webhookUrl.trim()
            val seeded = if (curWebhook.isBlank() || curWebhook == com.example.data.AtelierConstants.LEGACY_WEBHOOK_URL) {
                val patched = loaded.copy(
                    settings = loaded.settings.copy(
                        webhookUrl = com.example.data.AtelierConstants.DEFAULT_WEBHOOK_URL,
                        autoWebhookBackup = true
                    )
                )
                repository.save(patched)
                patched
            } else {
                loaded
            }
            _uiState.update {
                it.copy(
                    db = seeded,
                    isLoading = false,
                    isLocked = seeded.settings.pinLockEnabled
                )
            }
            repository.databaseFlow.collect { latest ->
                _uiState.update { it.copy(db = latest, isLoading = false) }
            }
        }
    }

    private fun updateDb(triggerSync: Boolean = true, transform: (AtelierDatabase) -> AtelierDatabase) {
        val next = transform(_uiState.value.db)
        _uiState.update { it.copy(db = next) }
        viewModelScope.launch { repository.save(next) }
        if (triggerSync && !suppressAutoSync && next.settings.autoWebhookBackup && next.settings.webhookUrl.isNotBlank()) {
            scheduleAutoFullSync()
        }
    }

    private fun scheduleAutoFullSync() {
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(2200)
            val snapshot = _uiState.value.db
            val url = snapshot.settings.webhookUrl.trim()
            if (!snapshot.settings.autoWebhookBackup || url.isBlank()) return@launch
            val json = repository.exportJson(snapshot)
            val res = WebhookService.sendOrders(url, "full_sync", snapshot.orders, snapshot.settings.name, json)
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
            scheduleAutoFullSync()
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
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingWebhook = true) }
            val res: WebhookResult = WebhookService.sendOrders(
                url, "test_ping", emptyList(), _uiState.value.db.settings.name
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
        val db = _uiState.value.db.copy(settings = _uiState.value.db.settings.copy(webhookUrl = url.trim()))
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingWebhook = true) }
            val fullJson = repository.exportJson(db)
            val res = WebhookService.sendOrders(url, "full_sync", db.orders, db.settings.name, fullJson)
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
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingWebhook = true) }
            val res = WebhookService.pullFullState(url)
            if (res.ok && !res.dbJson.isNullOrBlank()) {
                val parsed = repository.importJson(res.dbJson)
                if (parsed != null) {
                    suppressAutoSync = true
                    val merged = parsed.copy(
                        settings = parsed.settings.copy(
                            webhookUrl = url.trim(),
                            lastWebhookSyncIso = nowIso(),
                            lastWebhookStatus = res.message
                        )
                    )
                    updateDb(triggerSync = false) { merged }
                    suppressAutoSync = false
                    _uiState.update { it.copy(isSyncingWebhook = false, toastMessage = "Synced from Google Sheet!") }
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
        val seed = createSeedDatabase()
        updateDb { seed }
        showToast("Reset to default demo atelier data.")
    }
}
