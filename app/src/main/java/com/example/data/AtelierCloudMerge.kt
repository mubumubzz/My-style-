package com.example.data

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class CloudMergeResult(
    val merged: AtelierDatabase,
    val changedLocally: Boolean,
    val needsPushBack: Boolean
)

/**
 * Conflict-free two-way merge for any branch database (main or secondary).
 * Merges products, orders, retail sales, expenses, call logs, cash sessions,
 * categories, staff, and tailors by ID so changes made simultaneously on two
 * phones never overwrite each other.
 */
object AtelierCloudMerge {

    fun parseIsoMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return try {
            java.time.Instant.parse(iso.trim()).toEpochMilli()
        } catch (_: Exception) {
            try {
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(iso.trim().take(19))?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }

    private fun orderProgressScore(o: BespokeOrder): Long {
        val statusScore = when (o.status) {
            OrderStatuses.DELIVERED -> 5000L
            OrderStatuses.READY -> 4000L
            OrderStatuses.IN_STITCHING -> 3000L
            OrderStatuses.CUTTING_DONE -> 2000L
            OrderStatuses.CANCELLED, OrderStatuses.REFUNDED -> 6000L
            else -> 1000L
        }
        val completed = o.items.sumOf { it.spec.completedQty }
        val pay = (o.balancePaid * 100).toLong() + (o.advancePaid * 100).toLong()
        return statusScore * 1_000_000L + completed * 10_000L + pay
    }

    fun merge(
        local: AtelierDatabase,
        cloud: AtelierDatabase,
        branchId: String,
        branchLabel: String,
        branchWebhook: String,
        cloudUpdatedAt: String?,
        fallbackItems: List<ProductItem> = emptyList(),
        replaceWithCloud: Boolean = false
    ): CloudMergeResult {
        if (replaceWithCloud) {
            val base = cloud.copy(
                settings = cloud.settings.copy(
                    branchId = branchId,
                    branchLabel = branchLabel.ifBlank { cloud.settings.branchLabel },
                    webhookUrl = branchWebhook.ifBlank { cloud.settings.webhookUrl },
                    darkMode = local.settings.darkMode,
                    appLanguage = local.settings.appLanguage,
                    lastWebhookSyncIso = cloudUpdatedAt?.takeIf { it.isNotBlank() } ?: nowIso()
                )
            )
            return CloudMergeResult(merged = base, changedLocally = true, needsPushBack = false)
        }

        val cloudMs = parseIsoMs(cloudUpdatedAt)
        val localSyncMs = parseIsoMs(local.settings.lastWebhookSyncIso)
        val preferCloudOnTie = cloudMs > 0L && cloudMs >= localSyncMs

        val delOrderSet = (local.settings.deletedOrderIds + cloud.settings.deletedOrderIds)
            .map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val delProdSet = (local.settings.deletedProductIds + cloud.settings.deletedProductIds)
            .map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val delBranchSet = (local.settings.deletedBranchIds + cloud.settings.deletedBranchIds)
            .map { it.trim() }.filter { it.isNotBlank() && it != "main" }.toSet()

        var changedLocally = false
        var needsPushBack = false

        // --- 1) PRODUCTS (ITEMS) ---
        fun prodKey(p: ProductItem): String = p.id.trim().ifBlank { "sku:${p.sku.lowercase(Locale.US)}" }
        val localProdMap = LinkedHashMap<String, ProductItem>()
        for (p in local.products) {
            if (p.id in delProdSet) {
                needsPushBack = true
                continue
            }
            localProdMap[prodKey(p)] = p
        }
        val cloudProdMap = LinkedHashMap<String, ProductItem>()
        for (p in cloud.products) {
            if (p.id in delProdSet) {
                needsPushBack = true
                continue
            }
            cloudProdMap[prodKey(p)] = p
        }

        val mergedProdList = mutableListOf<ProductItem>()
        val seenSkus = mutableSetOf<String>()
        val allProdKeys = LinkedHashSet<String>().apply {
            addAll(cloudProdMap.keys)
            addAll(localProdMap.keys)
        }
        for (k in allProdKeys) {
            val lp = localProdMap[k]
            val cp = cloudProdMap[k]
            val winner = when {
                lp == null && cp != null -> {
                    changedLocally = true
                    cp
                }
                lp != null && cp == null -> {
                    // Check if a sheet-recovered item matches by SKU
                    val skuLow = lp.sku.trim().lowercase(Locale.US)
                    val matchingCloudBySku = if (skuLow.isNotBlank() && lp.id.startsWith("sheet_")) {
                        cloud.products.find { it.sku.trim().lowercase(Locale.US) == skuLow && it.id !in delProdSet }
                    } else null
                    if (matchingCloudBySku != null) {
                        changedLocally = true
                        continue
                    }
                    needsPushBack = true
                    lp
                }
                lp != null && cp != null -> {
                    val lm = parseIsoMs(lp.updatedAtIso)
                    val cm = parseIsoMs(cp.updatedAtIso)
                    val pickCloud = when {
                        cm > lm -> true
                        lm > cm -> false
                        else -> preferCloudOnTie
                    }
                    val base = if (pickCloud) cp else lp
                    val other = if (pickCloud) lp else cp
                    val mergedImg = base.imageBase64.ifBlank { other.imageBase64 }
                    val resolved = if (mergedImg != base.imageBase64) base.copy(imageBase64 = mergedImg) else base
                    if (resolved != lp) changedLocally = true
                    if (resolved != cp) needsPushBack = true
                    resolved
                }
                else -> continue
            }
            mergedProdList.add(winner)
            if (winner.sku.isNotBlank()) seenSkus.add(winner.sku.trim().lowercase(Locale.US))
        }
        // Merge any extra items from Google Sheet Items_<branchId> tab not already present
        for (fb in fallbackItems) {
            if (fb.id in delProdSet) continue
            val skuLow = fb.sku.trim().lowercase(Locale.US)
            if (mergedProdList.any { it.id == fb.id } || (skuLow.isNotBlank() && skuLow in seenSkus)) continue
            mergedProdList.add(fb)
            if (skuLow.isNotBlank()) seenSkus.add(skuLow)
            changedLocally = true
            needsPushBack = true
        }
        if (local.products.any { it.id in delProdSet }) changedLocally = true

        // --- 2) ORDERS ---
        val localOrderMap = LinkedHashMap<String, BespokeOrder>()
        for (o in local.orders) {
            if (o.id in delOrderSet) {
                needsPushBack = true
                continue
            }
            localOrderMap[o.id] = o
        }
        val cloudOrderMap = LinkedHashMap<String, BespokeOrder>()
        for (o in cloud.orders) {
            if (o.id in delOrderSet) {
                needsPushBack = true
                continue
            }
            cloudOrderMap[o.id] = o
        }
        val allOrderIds = LinkedHashSet<String>().apply {
            addAll(cloudOrderMap.keys)
            addAll(localOrderMap.keys)
        }
        val mergedOrders = mutableListOf<BespokeOrder>()
        for (oid in allOrderIds) {
            val lo = localOrderMap[oid]
            val co = cloudOrderMap[oid]
            val winner = when {
                lo == null && co != null -> {
                    changedLocally = true
                    co
                }
                lo != null && co == null -> {
                    needsPushBack = true
                    lo
                }
                lo != null && co != null -> {
                    val lm = parseIsoMs(lo.updatedAtIso)
                    val cm = parseIsoMs(co.updatedAtIso)
                    val pickCloud = when {
                        cm > lm -> true
                        lm > cm -> false
                        else -> {
                            val ls = orderProgressScore(lo)
                            val cs = orderProgressScore(co)
                            if (cs != ls) cs > ls else preferCloudOnTie
                        }
                    }
                    val resolved = if (pickCloud) co else lo
                    if (resolved != lo) changedLocally = true
                    if (resolved != co) needsPushBack = true
                    resolved
                }
                else -> continue
            }
            mergedOrders.add(winner)
        }
        mergedOrders.sortByDescending { parseIsoMs(it.createdAtIso) }
        if (local.orders.any { it.id in delOrderSet }) changedLocally = true

        // --- 3) RETAIL SALES, EXPENSES, CALL LOGS, CASH SESSIONS ---
        fun <T> mergeById(
            localList: List<T>,
            cloudList: List<T>,
            idOf: (T) -> String,
            preferCloud: Boolean
        ): List<T> {
            val lMap = LinkedHashMap<String, T>().apply { localList.forEach { put(idOf(it), it) } }
            val cMap = LinkedHashMap<String, T>().apply { cloudList.forEach { put(idOf(it), it) } }
            val keys = LinkedHashSet<String>().apply { addAll(cMap.keys); addAll(lMap.keys) }
            val out = mutableListOf<T>()
            for (k in keys) {
                val lv = lMap[k]
                val cv = cMap[k]
                val w = when {
                    lv == null && cv != null -> {
                        changedLocally = true
                        cv
                    }
                    lv != null && cv == null -> {
                        needsPushBack = true
                        lv
                    }
                    lv != null && cv != null -> {
                        val pick = if (preferCloud) cv else lv
                        if (pick != lv) changedLocally = true
                        if (pick != cv) needsPushBack = true
                        pick
                    }
                    else -> continue
                }
                out.add(w)
            }
            return out
        }

        val mergedRetail = mergeById(local.retailSales, cloud.retailSales, { it.id }, preferCloudOnTie)
        val mergedExpenses = mergeById(local.expenses, cloud.expenses, { it.id }, preferCloudOnTie)
        val mergedCalls = mergeById(local.callLogs, cloud.callLogs, { it.id }, preferCloudOnTie)
        val mergedCash = mergeById(local.cashSessions, cloud.cashSessions, { it.id }, preferCloudOnTie)
        val mergedCategories = mergeById(local.categories, cloud.categories, { it.id }, preferCloudOnTie)
        val mergedStaff = mergeById(local.staff, cloud.staff, { it.id }, preferCloudOnTie)
        val mergedTailors = mergeById(local.tailors, cloud.tailors, { it.id }, preferCloudOnTie)

        // --- 4) SETTINGS (preserve device-only UI prefs; max counters; non-blank logo) ---
        val winSettings = if (preferCloudOnTie) cloud.settings else local.settings
        val otherSettings = if (preferCloudOnTie) local.settings else cloud.settings
        val mergedSettings = winSettings.copy(
            branchId = branchId,
            branchLabel = branchLabel.ifBlank { winSettings.branchLabel },
            webhookUrl = branchWebhook.ifBlank { winSettings.webhookUrl },
            darkMode = local.settings.darkMode,
            appLanguage = local.settings.appLanguage,
            logoBase64 = winSettings.logoBase64.ifBlank { otherSettings.logoBase64 },
            nextOrderNumber = maxOf(local.settings.nextOrderNumber, cloud.settings.nextOrderNumber),
            nextRetailBillNumber = maxOf(local.settings.nextRetailBillNumber, cloud.settings.nextRetailBillNumber),
            deletedBranchIds = delBranchSet.toList(),
            deletedOrderIds = delOrderSet.toList(),
            deletedProductIds = delProdSet.toList(),
            lastWebhookSyncIso = if (preferCloudOnTie && !cloudUpdatedAt.isNullOrBlank()) cloudUpdatedAt else local.settings.lastWebhookSyncIso.ifBlank { cloudUpdatedAt ?: nowIso() }
        )

        if (mergedSettings.nextOrderNumber != local.settings.nextOrderNumber ||
            mergedSettings.nextRetailBillNumber != local.settings.nextRetailBillNumber ||
            mergedSettings.logoBase64 != local.settings.logoBase64
        ) {
            changedLocally = true
        }
        if (mergedSettings.nextOrderNumber != cloud.settings.nextOrderNumber ||
            mergedSettings.nextRetailBillNumber != cloud.settings.nextRetailBillNumber ||
            delOrderSet.size > cloud.settings.deletedOrderIds.size ||
            delProdSet.size > cloud.settings.deletedProductIds.size
        ) {
            needsPushBack = true
        }

        val mergedDb = (if (preferCloudOnTie) cloud else local).copy(
            settings = mergedSettings,
            categories = mergedCategories,
            staff = mergedStaff,
            tailors = mergedTailors,
            products = mergedProdList,
            orders = mergedOrders,
            retailSales = mergedRetail,
            expenses = mergedExpenses,
            callLogs = mergedCalls,
            cashSessions = mergedCash
        )
        return CloudMergeResult(
            merged = mergedDb,
            changedLocally = changedLocally,
            needsPushBack = needsPushBack
        )
    }
}
