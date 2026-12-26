package com.example.data

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

data class CutConversion(
    val needed: Boolean,
    val fromSystem: String,
    val toSystem: String,
    val delta: Double,
    val deltaLabel: String,
    val isOver50: Boolean,
    val originalLength: Double?,
    val cutLength: Double?,
    val summaryText: String
)

data class TailorRateBreakdown(
    val isKuwaitiRate: Boolean,
    val isOver48: Boolean,
    val base: Double,
    val bath: Double,
    val outStitch: Double,
    val handCuff: Double,
    val total: Double,
    val parts: List<String>
)

data class CustomerSummary(
    val key: String,
    val name: String,
    val phone: String,
    val ordersCount: Int,
    val totalSpent: Double,
    val outstandingDue: Double,
    val vipTier: String,
    val readinessTone: String,
    val readinessLabel: String,
    val lastOrderDate: String,
    val lastOrder: BespokeOrder?,
    val orders: List<BespokeOrder>
)

data class TailorMonthlyRow(
    val tailorName: String,
    val active: Boolean,
    val totalPieces: Int,
    val bathCount: Int,
    val sadaCount: Int,
    val outStitchCount: Int,
    val under48Count: Int,
    val over48Count: Int,
    val handCuffCount: Int,
    val arabicPieces: Int,
    val kuwaitiPieces: Int,
    val totalWages: Double,
    val completedPieces: Int = 0,
    val pendingPieces: Int = 0,
    val completedWages: Double = 0.0
)

object AtelierLogic {
    fun isOwnerOrManager(staff: StaffMember?): Boolean {
        val r = staff?.role?.lowercase()?.trim() ?: return true
        return r == "owner" || r == "manager"
    }

    fun isTailorUser(staff: StaffMember?): Boolean =
        staff?.role?.lowercase()?.trim() == "tailor"

    fun canViewFinancials(staff: StaffMember?): Boolean =
        isOwnerOrManager(staff)

    fun canViewTailorStatsAndWages(staff: StaffMember?): Boolean =
        isOwnerOrManager(staff)

    fun canAccessWorkspace(staff: StaffMember?, workspace: AtelierWorkspace): Boolean = when {
        isTailorUser(staff) -> workspace == AtelierWorkspace.KOT
        isOwnerOrManager(staff) -> true
        else -> workspace != AtelierWorkspace.DASHBOARD &&
            workspace != AtelierWorkspace.SHEETS &&
            workspace != AtelierWorkspace.SETTINGS
    }

    fun roleBadgeLabel(role: String): String = when (role.lowercase().trim()) {
        "owner" -> "OWNER"
        "manager" -> "MANAGER"
        "tailor" -> "TAILOR"
        "stylist", "staff", "shopper" -> "SHOP STAFF"
        else -> role.uppercase()
    }

    fun uid(prefix: String = "id"): String =
        "$prefix-${UUID.randomUUID().toString().take(8)}"

    fun formatMoney(amount: Double, currency: String = "AED"): String {
        val safe = if (amount.isFinite()) amount else 0.0
        return String.format(Locale.US, "%s %,.2f", currency, safe)
    }

    fun formatCompactMoney(amount: Double, currency: String = "AED"): String {
        val safe = if (amount.isFinite()) amount else 0.0
        return String.format(Locale.US, "%s %,.0f", currency, safe)
    }

    fun extractIncludedVat(grossInclusive: Double, vatRate: Double = 0.05): Double {
        if (grossInclusive <= 0.0) return 0.0
        return round((grossInclusive * vatRate / (1.0 + vatRate)) * 100.0) / 100.0
    }

    fun computeDiscount(subtotal: Double, type: String, rawValue: Double): Double {
        if (subtotal <= 0.0 || type.isEmpty() || !rawValue.isFinite() || rawValue <= 0.0) return 0.0
        return if (type == "percent") {
            val pct = min(rawValue, 100.0)
            round((subtotal * pct / 100.0) * 100.0) / 100.0
        } else {
            min(rawValue, subtotal)
        }
    }

    fun orderBalanceDue(order: BespokeOrder): Double {
        if (order.status == OrderStatuses.REFUNDED || order.status == OrderStatuses.CANCELLED) return 0.0
        return max(0.0, round((order.totalAmount - order.advancePaid - order.balancePaid) * 100.0) / 100.0)
    }

    fun formatDiscountTag(type: String, value: Double): String = when {
        value <= 0.0 || type.isEmpty() -> ""
        type == "percent" -> {
            val v = if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
            "$v%"
        }
        else -> "Fixed"
    }

    fun effectiveCompletedPieceNumbers(spec: BespokeKandooraItem): Set<Int> {
        val qty = max(1, spec.quantity)
        if (spec.itemStatus == "Ready") return (1..qty).toSet()
        if (spec.completedPieceNumbers.isNotEmpty()) {
            return spec.completedPieceNumbers.filter { it in 1..qty }.toSet()
        }
        if (spec.completedQty > 0) {
            return (1..spec.completedQty.coerceIn(0, qty)).toSet()
        }
        return emptySet()
    }

    fun effectiveCompletedQty(spec: BespokeKandooraItem): Int =
        effectiveCompletedPieceNumbers(spec).size

    fun orderTotalPieces(order: BespokeOrder): Int =
        order.items.sumOf { max(1, it.spec.quantity) }

    fun orderCompletedPieces(order: BespokeOrder): Int {
        if (order.status == OrderStatuses.READY || order.status == OrderStatuses.DELIVERED) {
            return orderTotalPieces(order)
        }
        return order.items.sumOf { effectiveCompletedQty(it.spec) }
    }

    fun normalizePhone(phone: String): String = phone.filter { it.isDigit() || it == '+' }

    fun toUaeWhatsappUrl(phone: String, message: String): String {
        val digits = phone.filter { it.isDigit() }
        val uae = when {
            digits.startsWith("0") -> "971${digits.drop(1)}"
            digits.startsWith("971") -> digits
            else -> "971$digits"
        }
        val encoded = java.net.URLEncoder.encode(message, "UTF-8")
        return "https://wa.me/$uae?text=$encoded"
    }

    fun getStyleSkillCategory(style: String): String = when (style) {
        "Kuwaiti", "Jallabiya", "Saudi", "Qatari", "Bahraini", "Custom Half-Collar" -> "kuwaiti"
        else -> "arabic"
    }

    fun kotOpeningCode(spec: BespokeKandooraItem): String {
        val hay = "${spec.emiratiButtonType} ${spec.placketType} ${spec.finishStyle}".lowercase()
        return when {
            hay.contains("chain") || hay.contains("zip") || hay.contains("تشين") || hay.contains("سحاب") -> "CHAIN"
            hay.contains("press") || hay.contains("tich") || hay.contains("snap") || hay.contains("طقطق") -> "PRESS"
            spec.finishStyle.lowercase().contains("bath") || spec.finishStyle.contains("باث") -> "BATH"
            else -> "SADA"
        }
    }

    fun kotTarbooshaCode(spec: BespokeKandooraItem): String {
        val t = "${spec.tarbooshaType} ${spec.tarbooshaNote}".lowercase()
        return when {
            t.isBlank() || t.contains("none") || t.contains("clean") || t.contains("بدون") -> ""
            t.contains("th sp") || t.contains("mutar") || t.contains("muthar") || t.contains("special") || t.contains("long") || t.contains("മുത്തറ") || t.contains("مطرح") -> "TH SP"
            t.contains("th sada") || t.contains("tabooth") || t.contains("thabooth") || t.contains("sada") || t.contains("short") || t.contains("സാദ") || t.contains("താബൂത്ത") || t.contains("سادة") -> "TH SADA"
            else -> ""
        }
    }

    fun kotStyleCodeParts(spec: BespokeKandooraItem): List<String> {
        val parts = mutableListOf(kotOpeningCode(spec))
        val th = kotTarbooshaCode(spec)
        if (th.isNotEmpty()) parts.add(th)
        return parts
    }

    fun buildKotBreadcrumb(spec: BespokeKandooraItem): String {
        val prefix = if (getStyleSkillCategory(spec.style) == "kuwaiti") "KW" else "AR"
        val codes = kotStyleCodeParts(spec).joinToString(" · ")
        return "$prefix · $codes"
    }

    fun computeCutConversion(
        style: String,
        measurementSystem: String,
        lengthStr: String
    ): CutConversion {
        val toSystem = if (getStyleSkillCategory(style) == "kuwaiti") "Kuwaiti" else "Arabic"
        val fromSystem = if (measurementSystem.lowercase().contains("kuwait") || measurementSystem.contains("كويتي")) "Kuwaiti" else "Arabic"
        val lenNum = lengthStr.toDoubleOrNull()
        val hasLen = lenNum != null && lenNum > 0.0
        val isOver50 = !hasLen || (lenNum ?: 0.0) >= 50.0
        if (fromSystem == toSystem) {
            return CutConversion(false, fromSystem, toSystem, 0.0, "0\"", isOver50, lenNum, lenNum, "")
        }
        val mag = if (isOver50) 0.75 else 0.5
        // Model (top) = Arabic & Size (bottom) = Kuwaiti -> MINUS 3/4" (50+) or 1/2" (<50)
        // Model (top) = Kuwaiti & Size (bottom) = Arabic -> PLUS 3/4" (50+) or 1/2" (<50)
        val delta = if (toSystem == "Arabic" && fromSystem == "Kuwaiti") -mag else mag
        val sign = if (delta > 0) "+" else "−"
        val frac = if (isOver50) "¾\"" else "½\""
        val deltaLabel = String.format(Locale.US, "%s%.2f\" (%s%s)", sign, abs(delta), sign, frac)
        val cutLength = lenNum?.let { round((it + delta) * 100.0) / 100.0 }
        val cutStr = cutLength?.let {
            if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.')
        }
        val summary = if (hasLen && cutStr != null) {
            "Size $fromSystem → Model $toSystem: $deltaLabel · Tailor Cut $cutStr\" (Orig ${lengthStr}\")"
        } else {
            "Size $fromSystem → Model $toSystem: $deltaLabel (${if (isOver50) "50\"+" else "<50\""})"
        }
        return CutConversion(true, fromSystem, toSystem, delta, deltaLabel, isOver50, lenNum, cutLength, summary)
    }

    fun calculateTailorPieceRate(
        item: BespokeKandooraItemWithMeasurements,
        pricing: TailorPricingConfig = TailorPricingConfig()
    ): TailorRateBreakdown {
        val spec = item.spec
        val isKw = getStyleSkillCategory(spec.style) == "kuwaiti"
        val lenNum = item.measurements.length.toDoubleOrNull()
        val isOver48 = lenNum == null || lenNum <= 0.0 || lenNum >= 48.0
        val base = if (isKw) {
            if (isOver48) pricing.kuwaitiOver48 else pricing.kuwaitiUnder48
        } else {
            if (isOver48) pricing.arabicOver48 else pricing.arabicUnder48
        }
        val finishLower = spec.finishStyle.lowercase()
        val isBath = finishLower.contains("bath") || finishLower.contains("باث") || finishLower.contains("بث")
        val bath = if (isBath) pricing.bathExtra else 0.0
        val stitchLower = spec.stitchingType.lowercase()
        val hasOut = spec.outStitch || stitchLower.contains("out") || (isBath && stitchLower.contains("double"))
        val outStitch = if (hasOut) pricing.outStitchExtra else 0.0
        val cuff = spec.sleeveCuffType
        val hasHandCuff = isKw && (spec.handCuff || cuff.contains("Single Cuff") || cuff.contains("Buttoned Cuff") || cuff.contains("French Cuff"))
        val handCuff = if (hasHandCuff) pricing.handCuffExtra else 0.0
        val total = base + bath + outStitch + handCuff
        val parts = mutableListOf("${if (isKw) "KW" else "AR"} ${if (isOver48) "48+" else "<48"}: ${base.toInt()}")
        if (bath > 0) parts += "Bath: +${bath.toInt()}"
        if (outStitch > 0) parts += "Out Stitch: +${outStitch.toInt()}"
        if (handCuff > 0) parts += "Hand Cuff: +${handCuff.toInt()}"
        return TailorRateBreakdown(isKw, isOver48, base, bath, outStitch, handCuff, total, parts)
    }

    fun isUnder48Length(lengthStr: String): Boolean {
        val lenNum = lengthStr.trim().toDoubleOrNull() ?: return false
        return lenNum > 0.0 && lenNum < 48.0
    }

    fun getTailorPieceCounts(
        orders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        extraItems: List<BespokeKandooraItemWithMeasurements> = emptyList()
    ): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        tailors.forEach { counts[it.name] = 0 }
        orders.filter { it.status != OrderStatuses.CANCELLED && it.status != OrderStatuses.REFUNDED }
            .forEach { order ->
                order.items.forEach { item ->
                    val name = item.spec.assignedTailor.trim()
                    if (name.isNotEmpty()) counts[name] = (counts[name] ?: 0) + max(1, item.spec.quantity)
                }
            }
        extraItems.forEach { item ->
            val name = item.spec.assignedTailor.trim()
            if (name.isNotEmpty()) counts[name] = (counts[name] ?: 0) + max(1, item.spec.quantity)
        }
        return counts
    }

    fun getMonthlyUnder48Counts(
        orders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        monthKey: String = todayDateStr().take(7),
        extraItems: List<BespokeKandooraItemWithMeasurements> = emptyList()
    ): Map<String, Int> {
        val counts = linkedMapOf<String, Int>()
        tailors.forEach { counts[it.name] = 0 }
        orders.filter { it.status != OrderStatuses.CANCELLED && it.status != OrderStatuses.REFUNDED }
            .filter { monthKey == "ALL" || it.createdAtIso.take(7) == monthKey }
            .forEach { order ->
                order.items.forEach { item ->
                    val name = item.spec.assignedTailor.trim()
                    if (name.isNotEmpty() && isUnder48Length(item.measurements.length)) {
                        counts[name] = (counts[name] ?: 0) + max(1, item.spec.quantity)
                    }
                }
            }
        extraItems.forEach { item ->
            val name = item.spec.assignedTailor.trim()
            if (name.isNotEmpty() && isUnder48Length(item.measurements.length)) {
                counts[name] = (counts[name] ?: 0) + max(1, item.spec.quantity)
            }
        }
        return counts
    }

    fun getMonthlyTotalCounts(
        orders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        monthKey: String = todayDateStr().take(7),
        extraItems: List<BespokeKandooraItemWithMeasurements> = emptyList()
    ): Map<String, Int> {
        val counts = linkedMapOf<String, Int>()
        tailors.forEach { counts[it.name] = 0 }
        orders.filter { it.status != OrderStatuses.CANCELLED && it.status != OrderStatuses.REFUNDED }
            .filter { monthKey == "ALL" || it.createdAtIso.take(7) == monthKey }
            .forEach { order ->
                order.items.forEach { item ->
                    val name = item.spec.assignedTailor.trim()
                    if (name.isNotEmpty()) {
                        counts[name] = (counts[name] ?: 0) + max(1, item.spec.quantity)
                    }
                }
            }
        extraItems.forEach { item ->
            val name = item.spec.assignedTailor.trim()
            if (name.isNotEmpty()) {
                counts[name] = (counts[name] ?: 0) + max(1, item.spec.quantity)
            }
        }
        return counts
    }

    fun pickNextFairTailor(
        orders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        style: String,
        extraItems: List<BespokeKandooraItemWithMeasurements> = emptyList(),
        lengthStr: String = "",
        monthKey: String = todayDateStr().take(7)
    ): TailorMaster? {
        val active = tailors.filter { it.active }
        if (active.isEmpty()) return tailors.firstOrNull()
        val skill = getStyleSkillCategory(style)
        val matched = active.filter { it.skills.contains(skill) }
        val pool = if (matched.isNotEmpty()) matched else active
        return if (isUnder48Length(lengthStr)) {
            val u48Counts = getMonthlyUnder48Counts(orders, active, monthKey, extraItems)
            val totalCounts = getMonthlyTotalCounts(orders, active, monthKey, extraItems)
            pool.minWithOrNull(compareBy({ u48Counts[it.name] ?: 0 }, { totalCounts[it.name] ?: 0 }))
        } else {
            val counts = getMonthlyTotalCounts(orders, active, monthKey, extraItems)
            pool.minByOrNull { counts[it.name] ?: 0 }
        }
    }

    /**
     * Computes a fair monthly split map (tailorName -> qty) for an under-48" multi-piece item
     * so one tailor never gets all pieces when a single customer orders e.g. 5 pieces under 48".
     */
    fun previewUnder48Split(
        item: BespokeKandooraItemWithMeasurements,
        orders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        monthKey: String = todayDateStr().take(7)
    ): Map<String, Int> {
        val qty = max(1, item.spec.quantity)
        val active = tailors.filter { it.active }
        if (active.isEmpty() || !isUnder48Length(item.measurements.length)) return emptyMap()
        val skill = getStyleSkillCategory(item.spec.style)
        val matched = active.filter { it.skills.contains(skill) }
        val pool = if (matched.isNotEmpty()) matched else active
        val u48 = getMonthlyUnder48Counts(orders, active, monthKey).toMutableMap()
        val tot = getMonthlyTotalCounts(orders, active, monthKey).toMutableMap()
        val alloc = linkedMapOf<String, Int>()
        repeat(qty) {
            val chosen = pool.minWithOrNull(compareBy({ u48[it.name] ?: 0 }, { tot[it.name] ?: 0 })) ?: return@repeat
            alloc[chosen.name] = (alloc[chosen.name] ?: 0) + 1
            u48[chosen.name] = (u48[chosen.name] ?: 0) + 1
            tot[chosen.name] = (tot[chosen.name] ?: 0) + 1
        }
        return alloc
    }

    /**
     * Splits any under-48" items fairly across active matching tailors so monthly under-48"
     * workloads stay balanced across all tailors (even when 1 customer orders 5 pcs under 48").
     */
    fun splitUnder48ItemsFairly(
        items: List<BespokeKandooraItemWithMeasurements>,
        existingOrders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        pricing: TailorPricingConfig,
        monthKey: String = todayDateStr().take(7)
    ): Pair<List<BespokeKandooraItemWithMeasurements>, Boolean> {
        val active = tailors.filter { it.active }
        if (active.isEmpty()) return items to false
        val u48 = getMonthlyUnder48Counts(existingOrders, active, monthKey).toMutableMap()
        val tot = getMonthlyTotalCounts(existingOrders, active, monthKey).toMutableMap()
        val result = mutableListOf<BespokeKandooraItemWithMeasurements>()
        var didSplit = false

        items.forEach { item ->
            val qty = max(1, item.spec.quantity)
            val bd = calculateTailorPieceRate(item, pricing)
            val isKw = getStyleSkillCategory(item.spec.style) == "kuwaiti"
            val cleanSpec = if (isKw) item.spec else item.spec.copy(sleeveCuffType = "None (بدون كف)", handCuff = false)

            if (isUnder48Length(item.measurements.length)) {
                val skill = getStyleSkillCategory(cleanSpec.style)
                val matched = active.filter { it.skills.contains(skill) }
                val pool = if (matched.isNotEmpty()) matched else active
                if (pool.size > 1 && qty > 1) {
                    val alloc = linkedMapOf<String, Int>()
                    repeat(qty) {
                        val chosen = pool.minWithOrNull(compareBy({ u48[it.name] ?: 0 }, { tot[it.name] ?: 0 })) ?: return@repeat
                        alloc[chosen.name] = (alloc[chosen.name] ?: 0) + 1
                        u48[chosen.name] = (u48[chosen.name] ?: 0) + 1
                        tot[chosen.name] = (tot[chosen.name] ?: 0) + 1
                    }
                    didSplit = alloc.size > 1
                    alloc.entries.forEachIndexed { idx, (tName, tQty) ->
                        val pieceId = if (idx == 0) cleanSpec.id else uid("it")
                        result += item.copy(
                            spec = cleanSpec.copy(
                                id = pieceId,
                                quantity = tQty,
                                assignedTailor = tName,
                                tailorPieceRate = bd.total,
                                completedQty = 0,
                                completedPieceNumbers = emptyList()
                            )
                        )
                    }
                } else {
                    val chosenName = cleanSpec.assignedTailor.ifBlank {
                        pool.minWithOrNull(compareBy({ u48[it.name] ?: 0 }, { tot[it.name] ?: 0 }))?.name ?: ""
                    }
                    if (chosenName.isNotEmpty()) {
                        u48[chosenName] = (u48[chosenName] ?: 0) + qty
                        tot[chosenName] = (tot[chosenName] ?: 0) + qty
                    }
                    result += item.copy(spec = cleanSpec.copy(assignedTailor = chosenName, tailorPieceRate = bd.total))
                }
            } else {
                val chosenName = cleanSpec.assignedTailor.ifBlank {
                    val skill = getStyleSkillCategory(cleanSpec.style)
                    val matched = active.filter { it.skills.contains(skill) }
                    val pool = if (matched.isNotEmpty()) matched else active
                    pool.minByOrNull { tot[it.name] ?: 0 }?.name ?: ""
                }
                if (chosenName.isNotEmpty()) {
                    tot[chosenName] = (tot[chosenName] ?: 0) + qty
                }
                result += item.copy(spec = cleanSpec.copy(assignedTailor = chosenName, tailorPieceRate = bd.total))
            }
        }
        return result to didSplit
    }

    fun aggregateCustomers(orders: List<BespokeOrder>): List<CustomerSummary> {
        val sorted = orders.sortedByDescending { it.createdAtIso }
        val grouped = linkedMapOf<String, MutableList<BespokeOrder>>()
        for (o in sorted) {
            val key = normalizePhone(o.customerPhone).ifEmpty { o.customerName.trim().lowercase() }
            if (key.isEmpty()) continue
            grouped.getOrPut(key) { mutableListOf() }.add(o)
        }
        return grouped.map { (key, list) ->
            val latest = list.first()
            val spent = list.sumOf {
                if (it.status == OrderStatuses.REFUNDED || it.status == OrderStatuses.CANCELLED) 0.0 else it.totalAmount
            }
            val due = list.sumOf { orderBalanceDue(it) }
            val tier = when {
                spent >= 2000.0 || list.size >= 4 -> "Platinum"
                spent >= 800.0 || list.size >= 2 -> "Gold"
                else -> "Regular"
            }
            val readyCount = list.count { it.status == OrderStatuses.READY }
            val pendingCount = list.count {
                it.status == OrderStatuses.IN_CUTTING || it.status == OrderStatuses.CUTTING_DONE || it.status == OrderStatuses.IN_STITCHING
            }
            val (tone, rLabel) = when {
                readyCount > 0 -> "ready" to "$readyCount Ready for Pickup"
                pendingCount > 0 -> "pending" to "$pendingCount In Workshop"
                else -> "delivered" to "All Delivered"
            }
            CustomerSummary(
                key = key,
                name = latest.customerName,
                phone = latest.customerPhone,
                ordersCount = list.size,
                totalSpent = spent,
                outstandingDue = due,
                vipTier = tier,
                readinessTone = tone,
                readinessLabel = rLabel,
                lastOrderDate = latest.createdAtIso.take(10),
                lastOrder = latest,
                orders = list
            )
        }.sortedByDescending { it.totalSpent }
    }

    fun buildMonthlyTailorReport(
        orders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        pricing: TailorPricingConfig,
        monthKey: String = "ALL"
    ): List<TailorMonthlyRow> {
        val map = linkedMapOf<String, TailorMonthlyRow>()
        tailors.forEach { t ->
            map[t.name] = TailorMonthlyRow(t.name, t.active, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0)
        }
        orders.filter { it.status != OrderStatuses.CANCELLED && it.status != OrderStatuses.REFUNDED }
            .filter { monthKey == "ALL" || it.createdAtIso.take(7) == monthKey }
            .forEach { order ->
                order.items.forEach { item ->
                    val name = item.spec.assignedTailor.trim().ifEmpty { "Unassigned" }
                    val cur = map[name] ?: TailorMonthlyRow(name, true, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0)
                    val qty = max(1, item.spec.quantity)
                    val doneQty = if (order.status == OrderStatuses.READY || order.status == OrderStatuses.DELIVERED) {
                        qty
                    } else {
                        effectiveCompletedQty(item.spec).coerceIn(0, qty)
                    }
                    val pendQty = (qty - doneQty).coerceAtLeast(0)
                    val bd = calculateTailorPieceRate(item, pricing)
                    val unitRate = if (item.spec.tailorPieceRate > 0) item.spec.tailorPieceRate else bd.total
                    val finish = item.spec.finishStyle.lowercase()
                    val isBath = bd.bath > 0 || finish.contains("bath") || finish.contains("باث")
                    val isSada = !isBath && (finish.contains("sada") || finish.contains("سادة"))
                    map[name] = cur.copy(
                        totalPieces = cur.totalPieces + qty,
                        bathCount = cur.bathCount + if (isBath) qty else 0,
                        sadaCount = cur.sadaCount + if (isSada) qty else 0,
                        outStitchCount = cur.outStitchCount + if (bd.outStitch > 0 || item.spec.outStitch) qty else 0,
                        under48Count = cur.under48Count + if (!bd.isOver48) qty else 0,
                        over48Count = cur.over48Count + if (bd.isOver48) qty else 0,
                        handCuffCount = cur.handCuffCount + if (bd.handCuff > 0 || item.spec.handCuff) qty else 0,
                        arabicPieces = cur.arabicPieces + if (!bd.isKuwaitiRate) qty else 0,
                        kuwaitiPieces = cur.kuwaitiPieces + if (bd.isKuwaitiRate) qty else 0,
                        totalWages = cur.totalWages + (unitRate * qty),
                        completedPieces = cur.completedPieces + doneQty,
                        pendingPieces = cur.pendingPieces + pendQty,
                        completedWages = cur.completedWages + (unitRate * doneQty)
                    )
                }
            }
        return map.values.filter { it.active || it.totalPieces > 0 }
            .sortedByDescending { it.totalPieces }
    }

    fun buildOrdersCsv(orders: List<BespokeOrder>, currency: String = "AED"): String {
        val header = "Invoice,Order Date,Due Date,Status,Customer,Phone,Style,Finish,Qty,Collar,Placket,Chest Pocket,Fabric,Color,Tailor,Order Total ($currency),Advance,Balance Due,Length,Shoulder,Hand Length,Hand Open,Righal,Body,Hip,Bottom,Neck,Neck Total,Seat,Body Full"
        val rows = mutableListOf(header)
        for (o in orders) {
            val bal = orderBalanceDue(o)
            for (it in o.items) {
                val s = it.spec
                val m = it.measurements
                rows += listOf(
                    o.invoiceNo, o.createdAtIso.take(10), o.deliveryDate, o.status,
                    csvEscape(o.customerName), csvEscape(o.customerPhone), csvEscape(s.style),
                    csvEscape(s.finishStyle), s.quantity.toString(), csvEscape(s.collarType),
                    csvEscape(s.placketType), csvEscape(s.chestPocketModel), csvEscape(s.fabric),
                    csvEscape(s.fabricColorName), csvEscape(s.assignedTailor),
                    String.format(Locale.US, "%.2f", o.totalAmount),
                    String.format(Locale.US, "%.2f", o.advancePaid),
                    String.format(Locale.US, "%.2f", bal),
                    m.length, m.shoulder, m.sleeve, m.cuff, m.armhole, m.chest, m.hip, m.bottomFlare, m.neck, m.neckTotal, m.seat, m.bodyFull
                ).joinToString(",")
            }
        }
        return rows.joinToString("\n")
    }

    fun buildTailorReportCsv(rows: List<TailorMonthlyRow>, monthKey: String, currency: String = "AED"): String {
        val lines = mutableListOf("Period,Tailor,Total Pieces,Done Pieces,Pending Pieces,Bath,Out Stitch,Under 48,48+,Hand Cuff,Arabic Pcs,Kuwaiti Pcs,Completed Wages ($currency),Total Wages ($currency)")
        for (r in rows) {
            lines += listOf(
                monthKey, csvEscape(r.tailorName), r.totalPieces, r.completedPieces, r.pendingPieces, r.bathCount, r.outStitchCount,
                r.under48Count, r.over48Count, r.handCuffCount, r.arabicPieces, r.kuwaitiPieces,
                String.format(Locale.US, "%.2f", r.completedWages),
                String.format(Locale.US, "%.2f", r.totalWages)
            ).joinToString(",")
        }
        return lines.joinToString("\n")
    }

    fun buildOrderSlipText(order: BespokeOrder, settings: ShopSettings, tab: String): String {
        val sb = StringBuilder()
        sb.appendLine(settings.name)
        if (settings.nameAr.isNotEmpty()) sb.appendLine(settings.nameAr)
        sb.appendLine("TRN: ${settings.trn} · Tel: ${settings.phone}")
        sb.appendLine("--------------------------------")
        sb.appendLine("[$tab] Invoice: ${order.invoiceNo}${if (order.isUrgent) "  [URGENT]" else ""}")
        sb.appendLine("Customer: ${order.customerName} (${order.customerPhone})")
        sb.appendLine("Order: ${order.createdAtIso.take(10)} · Due: ${order.deliveryDate}")
        sb.appendLine("Status: ${order.status}")
        sb.appendLine("--------------------------------")
        order.items.forEachIndexed { idx, item ->
            val s = item.spec
            val m = item.measurements
            val done = effectiveCompletedQty(s)
            sb.appendLine("#${idx + 1} ${s.selectedModelLabel} (${s.style}) x${s.quantity} [Done: $done/${max(1, s.quantity)}]")
            sb.appendLine("   Fabric: ${s.fabric} · ${s.fabricColorName} (#${s.fabricColorNumber})")
            sb.appendLine("   Collar: ${s.collarType} | Placket: ${s.placketType}")
            sb.appendLine("   Pocket: ${s.chestPocketModel} | Finish: ${s.finishStyle}")
            sb.appendLine("   Tailor: ${s.assignedTailor.ifEmpty { "Unassigned" }}")
            sb.appendLine("   Sizes: L:${m.length} Sh:${m.shoulder} HandL:${m.sleeve} Open:${m.cuff} Righal:${m.armhole} Body:${m.chest} Hip:${m.hip} Bot:${m.bottomFlare} Neck:${m.neck} NeckTot:${m.neckTotal.ifEmpty { "-" }} Seat:${m.seat} BodyFull:${m.bodyFull}")
            val conv = computeCutConversion(s.style, s.measurementSystem, m.length)
            if (conv.needed) sb.appendLine("   CUT ALERT: ${conv.summaryText}")
            if (s.notes.isNotBlank()) sb.appendLine("   Note: ${s.notes}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("Subtotal: ${formatMoney(order.subtotal, settings.currency)}")
        if (order.discountAmount > 0) {
            val tag = formatDiscountTag(order.discountType, order.discountValue)
            sb.appendLine("Discount${if (tag.isNotEmpty()) " ($tag)" else ""}: -${formatMoney(order.discountAmount, settings.currency)}")
        }
        sb.appendLine("Total (incl. 5% VAT): ${formatMoney(order.totalAmount, settings.currency)}")
        sb.appendLine("VAT Included: ${formatMoney(order.vatAmount, settings.currency)}")
        sb.appendLine("Advance Paid: ${formatMoney(order.advancePaid, settings.currency)} (${order.advancePaymentMode})")
        sb.appendLine("Balance Due: ${formatMoney(orderBalanceDue(order), settings.currency)}")
        return sb.toString()
    }

    fun daysSinceIso(iso: String): Long = try {
        if (iso.isBlank()) 0L else ChronoUnit.DAYS.between(Instant.parse(iso), Instant.now()).coerceAtLeast(0L)
    } catch (_: Exception) {
        0L
    }

    fun isReadyReminderDue(order: BespokeOrder, intervalDays: Int = 7): Boolean {
        if (order.status != OrderStatuses.READY) return false
        if (order.lastReminderSentIso.isBlank()) return true
        return daysSinceIso(order.lastReminderSentIso) >= intervalDays.coerceAtLeast(1)
    }

    fun readyOrdersNeedingReminder(orders: List<BespokeOrder>, intervalDays: Int = 7): List<BespokeOrder> =
        orders.filter { isReadyReminderDue(it, intervalDays) }

    fun buildPickupReminderMessage(order: BespokeOrder, shopName: String, currency: String): String {
        val bal = orderBalanceDue(order)
        val pcs = orderTotalPieces(order)
        val balText = if (bal > 0.01) "Balance due: ${formatMoney(bal, currency)}." else "Paid in full."
        val remTag = if (order.reminderCount > 0) " (Reminder #${order.reminderCount + 1})" else ""
        return "Assalamu Alaikum ${order.customerName}, friendly reminder$remTag: your order ${order.invoiceNo} ($pcs pcs) at $shopName is READY for pickup! $balText Please collect at your convenience. JazakAllah Khair!"
    }

    fun buildWeeklyReminderSummary(orders: List<BespokeOrder>, shopName: String, currency: String, intervalDays: Int = 7): String {
        val due = readyOrdersNeedingReminder(orders, intervalDays)
        if (due.isEmpty()) return "No ready orders need a pickup reminder right now."
        val sb = StringBuilder()
        sb.appendLine("$shopName — Weekly Ready Pickup Reminders (${due.size} orders)")
        sb.appendLine("--------------------------------")
        due.forEachIndexed { i, o ->
            val bal = orderBalanceDue(o)
            val sentInfo = if (o.lastReminderSentIso.isBlank()) "Never reminded" else "Last sent ${daysSinceIso(o.lastReminderSentIso)}d ago (#${o.reminderCount})"
            sb.appendLine("${i + 1}. ${o.invoiceNo} · ${o.customerName} (${o.customerPhone}) · Bal: ${formatMoney(bal, currency)} · $sentInfo")
        }
        return sb.toString()
    }

    private fun csvEscape(v: String): String =
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) "\"${v.replace("\"", "\"\"")}\"" else v
}
