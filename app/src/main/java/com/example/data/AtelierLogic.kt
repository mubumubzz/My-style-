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

    const val DEFAULT_NAME_AR = "ماي ستايل للملابس الرجالية"
    const val DEFAULT_ADDRESS_AR = "قرية الفلاح الجديدة 2، بلوك ب، بالقرب من ستاربكس، محل رقم V2 G7، أبوظبي - الإمارات العربية المتحدة"

    fun toArabicDigits(value: String): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder(value.length)
        for (ch in value) {
            if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun shopNameAr(settings: ShopSettings): String =
        settings.nameAr.ifBlank { DEFAULT_NAME_AR }

    fun shopAddressAr(settings: ShopSettings): String =
        settings.addressAr.ifBlank { DEFAULT_ADDRESS_AR }

    fun shopPhoneAr(settings: ShopSettings): String =
        if (settings.phone.isBlank()) "" else toArabicDigits(settings.phone.trim())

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

    /** Only Saudi, Kuwaiti, Jallabiya, and Qatari kandooras have a chest pocket — never Emirati / Arabic. */
    fun supportsChestPocket(style: String): Boolean {
        val st = style.trim().lowercase()
        return st.contains("kuwait") ||
            st.contains("jallabi") ||
            st.contains("saudi") ||
            st.contains("qatar")
    }

    /** Returns true only when the style supports a chest pocket AND a non-None pocket model is chosen. */
    fun shouldShowChestPocket(spec: BespokeKandooraItem): Boolean {
        if (!supportsChestPocket(spec.style)) return false
        val pm = spec.chestPocketModel.trim().lowercase()
        return pm.isNotEmpty() && !pm.startsWith("none") && !pm.contains("no pocket") && pm != "clean chest"
    }

    /** Tarboosha (TH SADA / TH SP) is only supported for Emirati style. */
    fun supportsTarboosha(style: String): Boolean =
        style.trim().lowercase().contains("emirat")

    fun formatBillNo(prefix: String, number: Int, fallbackPrefix: String = "K-"): String {
        val clean = prefix.trim().replace(Regex("\\s+"), "").ifBlank { fallbackPrefix }
        return "$clean${number.coerceAtLeast(1)}"
    }

    /** Formats decimal inch measurements (e.g. 58.75 -> 58¾, 55.5 -> 55½, 69.25 -> 69¼). */
    fun formatFraction(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return ""
        val d = t.toDoubleOrNull() ?: return t
        return formatFractionDouble(d)
    }

    fun formatFractionDouble(value: Double): String {
        if (!value.isFinite()) return ""
        val sign = if (value < 0.0) "-" else ""
        val absVal = abs(value)
        var whole = kotlin.math.floor(absVal + 1e-9).toLong()
        val frac = absVal - whole
        val fracGlyph = when {
            frac < 0.06 -> ""
            abs(frac - 0.25) < 0.06 -> "¼"
            abs(frac - 0.50) < 0.06 -> "½"
            abs(frac - 0.75) < 0.06 -> "¾"
            frac > 0.94 -> {
                whole += 1L
                ""
            }
            else -> return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
        return when {
            fracGlyph.isEmpty() -> "$sign$whole"
            whole == 0L -> "$sign$fracGlyph"
            else -> "$sign$whole$fracGlyph"
        }
    }

    fun kotOpeningCode(spec: BespokeKandooraItem): String {
        val btn = spec.emiratiButtonType.lowercase()
        val pl = spec.placketType.lowercase()
        // Respect explicit user choice on Opening / Button first (default SADA)
        if (btn.contains("chain") || btn.contains("zip") || btn.contains("تشين") || btn.contains("سحاب")) return "CHAIN"
        if (btn.contains("press") || btn.contains("tich") || btn.contains("snap") || btn.contains("طقطق")) return "PRESS"
        if (btn.contains("saada") || btn.contains("sada") || btn.contains("سادة")) return "SADA"
        if (pl.contains("chain") || pl.contains("zip") || pl.contains("تشين") || pl.contains("سحاب")) return "CHAIN"
        if (pl.contains("press") || pl.contains("tich") || pl.contains("snap") || pl.contains("طقطق")) return "PRESS"
        return "SADA"
    }

    fun kotTarbooshaCode(spec: BespokeKandooraItem): String {
        if (!supportsTarboosha(spec.style)) return ""
        val t = "${spec.tarbooshaType} ${spec.tarbooshaNote}".lowercase()
        return when {
            t.isBlank() || t.contains("none") || t.contains("clean") || t.contains("بدون") -> ""
            t.contains("th sp") || t.contains("mutar") || t.contains("muthar") || t.contains("special") || t.contains("long") || t.contains("مطرح") -> "TH SP"
            t.contains("th sada") || t.contains("tabooth") || t.contains("thabooth") || t.contains("sada") || t.contains("short") || t.contains("سادة") -> "TH SADA"
            else -> ""
        }
    }

    fun kotFinishCode(spec: BespokeKandooraItem): String {
        val f = spec.finishStyle.lowercase()
        return if (f.contains("bath") || f.contains("باث") || f.contains("بث")) "BATH" else "SADA"
    }

    fun kotStyleCodeParts(spec: BespokeKandooraItem): List<String> {
        val parts = mutableListOf(kotFinishCode(spec))
        val open = kotOpeningCode(spec)
        if (open != "SADA") parts.add(open)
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

    fun isFabricRoll(product: ProductItem): Boolean =
        product.isFabricMeters || product.kind.equals("fabric", ignoreCase = true) || product.stockMeters > 0.0 || product.variants.isNotEmpty()

    fun isFootwearProduct(product: ProductItem): Boolean =
        !isFabricRoll(product) && (product.isFootwear || product.kind.equals("footwear", ignoreCase = true) || product.footwearSizes.isNotEmpty())

    fun totalFootwearPairs(product: ProductItem): Int =
        if (product.footwearSizes.isNotEmpty()) {
            product.footwearSizes.sumOf { it.stockQty.coerceAtLeast(0) }
        } else {
            product.stock.coerceAtLeast(0)
        }

    fun findFootwearSize(
        product: ProductItem,
        variantId: String = "",
        sizeLabel: String = ""
    ): FootwearSizeVariant? {
        if (product.footwearSizes.isEmpty()) return null
        val vid = variantId.trim()
        if (vid.isNotEmpty()) {
            product.footwearSizes.find { it.id == vid }?.let { return it }
        }
        val sz = sizeLabel.trim()
        if (sz.isNotEmpty()) {
            product.footwearSizes.find { it.size.equals(sz, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    fun adjustFootwearSizeQty(
        product: ProductItem,
        variantId: String,
        sizeLabel: String = "",
        delta: Int
    ): ProductItem {
        if (product.footwearSizes.isEmpty()) {
            return product.copy(stock = (product.stock + delta).coerceAtLeast(0))
        }
        val match = findFootwearSize(product, variantId, sizeLabel) ?: return product
        val nextSizes = product.footwearSizes.map { v ->
            if (v.id == match.id) v.copy(stockQty = (v.stockQty + delta).coerceAtLeast(0)) else v
        }
        return product.copy(
            footwearSizes = nextSizes,
            stock = nextSizes.sumOf { it.stockQty.coerceAtLeast(0) },
            isFootwear = true,
            kind = "footwear"
        )
    }

    fun formatCartLineSpec(line: RetailCartLine): String = buildList {
        if (line.brandName.isNotBlank()) add(line.brandName.trim())
        if (line.modelNumber.isNotBlank()) add("Model ${line.modelNumber.trim()}")
        if (line.selectedSize.isNotBlank()) add("Size ${line.selectedSize.trim()}")
    }.joinToString(" · ")

    fun isFootwearCategoryName(name: String): Boolean {
        val n = name.trim().lowercase()
        if (n.isEmpty()) return false
        return listOf("footwear", "sandal", "shoe", "slipper", "chappal", "naal", "na'al", "نعال", "صندل", "حذاء", "أحذية")
            .any { n.contains(it) }
    }

    fun findFootwearCategory(categories: List<Category>): Category? =
        categories.firstOrNull { isFootwearCategoryName(it.name) }

    fun hasFabricVariants(product: ProductItem): Boolean =
        product.variants.isNotEmpty()

    fun totalFabricMeters(product: ProductItem): Double =
        if (product.variants.isNotEmpty()) {
            roundMeters(product.variants.sumOf { it.stockMeters.coerceAtLeast(0.0) })
        } else {
            roundMeters(product.stockMeters.coerceAtLeast(0.0))
        }

    fun stitchablePiecesForProduct(product: ProductItem, perPieceMeters: Double): Int =
        if (product.variants.isNotEmpty()) {
            product.variants.sumOf { stitchablePieces(it.stockMeters, perPieceMeters) }
        } else {
            stitchablePieces(product.stockMeters, perPieceMeters)
        }

    fun normalizeVariantNumber(raw: String): String =
        raw.trim().removePrefix("#").trim().lowercase(java.util.Locale.US)

    fun findMatchingVariant(
        product: ProductItem,
        variantId: String = "",
        colorNumber: String = "",
        colorName: String = ""
    ): FabricVariant? {
        if (product.variants.isEmpty()) return null
        val vid = variantId.trim()
        if (vid.isNotEmpty()) {
            product.variants.find { it.id == vid }?.let { return it }
        }
        val numNorm = normalizeVariantNumber(colorNumber)
        if (numNorm.isNotEmpty()) {
            product.variants.find { normalizeVariantNumber(it.number) == numNorm }?.let { return it }
        }
        val nameNorm = colorName.trim().lowercase(java.util.Locale.US)
        if (nameNorm.isNotEmpty()) {
            product.variants.find { it.colorName.trim().lowercase(java.util.Locale.US) == nameNorm }?.let { return it }
        }
        return null
    }

    fun roundMeters(value: Double): Double =
        kotlin.math.round(value * 100.0) / 100.0

    fun formatMeters(value: Double): String {
        val r = roundMeters(value.coerceAtLeast(0.0))
        return if (r % 1.0 == 0.0) "${r.toInt()} m" else String.format(java.util.Locale.US, "%.2f", r).trimEnd('0').trimEnd('.') + " m"
    }

    fun requiredMetersPerPiece(lengthStr: String, settings: ShopSettings): Double {
        val std = if (settings.fabricMetersStandard > 0.0) settings.fabricMetersStandard else 3.5
        val u48 = if (settings.fabricMetersUnder48 > 0.0) settings.fabricMetersUnder48 else 3.0
        return if (isUnder48Length(lengthStr)) u48 else std
    }

    /**
     * Resolves the cloth measurement (meters per piece) for a specific fabric/variant.
     * Priority: variant.perPieceMeters > product.perPieceMeters > settings.fabricMetersMap > length-based default.
     */
    fun resolveFabricPerPieceMeters(
        fabricName: String,
        lengthStr: String,
        products: List<ProductItem>,
        settings: ShopSettings,
        variant: FabricVariant? = null,
        product: ProductItem? = null
    ): Double {
        if (variant != null && variant.perPieceMeters > 0.0) return roundMeters(variant.perPieceMeters)
        val matched = product ?: findMatchingFabricProduct(products, fabricName)
        if (matched != null && matched.perPieceMeters > 0.0) return roundMeters(matched.perPieceMeters)
        val needle = fabricName.trim().lowercase(Locale.US)
        if (needle.isNotEmpty()) {
            settings.fabricMetersMap.entries.firstOrNull {
                val k = it.key.trim().lowercase(Locale.US)
                k == needle || needle.contains(k) || k.contains(needle)
            }?.value?.takeIf { it > 0.0 }?.let { return roundMeters(it) }
        }
        return requiredMetersPerPiece(lengthStr, settings)
    }

    /**
     * Resolves the Kandoora bespoke stitching-inclusive rate for a given fabric/variant.
     * Priority: variant.orderRate > product.bespokeRate > settings.fabricPrices > DEFAULT_FABRIC_PRICES.
     */
    fun resolveFabricRate(
        fabricName: String,
        products: List<ProductItem>,
        settings: ShopSettings,
        variant: FabricVariant? = null,
        product: ProductItem? = null
    ): Double? {
        if (variant != null && variant.orderRate > 0.0) return variant.orderRate
        val matched = product ?: findMatchingFabricProduct(products, fabricName)
        if (matched != null && matched.bespokeRate > 0.0) return matched.bespokeRate
        val needle = fabricName.trim().lowercase(Locale.US)
        if (needle.isNotEmpty()) {
            settings.fabricPrices.entries.firstOrNull {
                it.key.trim().lowercase(Locale.US) == needle
            }?.value?.takeIf { it > 0.0 }?.let { return it }
            settings.fabricPrices.entries.firstOrNull {
                val k = it.key.trim().lowercase(Locale.US)
                k.isNotEmpty() && (needle.contains(k) || k.contains(needle))
            }?.value?.takeIf { it > 0.0 }?.let { return it }
            AtelierConstants.DEFAULT_FABRIC_PRICES.entries.firstOrNull {
                it.key.trim().lowercase(Locale.US) == needle
            }?.value?.takeIf { it > 0.0 }?.let { return it }
            AtelierConstants.DEFAULT_FABRIC_PRICES.entries.firstOrNull {
                val k = it.key.trim().lowercase(Locale.US)
                k.isNotEmpty() && (needle.contains(k) || k.contains(needle))
            }?.value?.takeIf { it > 0.0 }?.let { return it }
        }
        return null
    }

    fun isCustomerProvidedFabric(spec: BespokeKandooraItem): Boolean {
        val src = spec.fabricSource.lowercase(java.util.Locale.US)
        val fab = spec.fabric.lowercase(java.util.Locale.US)
        return src.contains("customer") || fab.contains("customer own")
    }

    fun requiredMetersForItem(
        item: BespokeKandooraItemWithMeasurements,
        settings: ShopSettings,
        products: List<ProductItem> = emptyList()
    ): Double {
        if (isCustomerProvidedFabric(item.spec)) return 0.0
        val matched = if (products.isNotEmpty()) findMatchingFabricProduct(products, item.spec.fabric) else null
        val matchedVar = if (matched != null && matched.variants.isNotEmpty()) {
            findMatchingVariant(
                product = matched,
                variantId = item.spec.deductedVariantId,
                colorNumber = item.spec.fabricColorNumber,
                colorName = item.spec.fabricColorName
            )
        } else null
        val perPc = resolveFabricPerPieceMeters(
            fabricName = item.spec.fabric,
            lengthStr = item.measurements.length,
            products = products,
            settings = settings,
            variant = matchedVar,
            product = matched
        )
        return roundMeters(perPc * item.spec.quantity.coerceAtLeast(1))
    }

    fun stitchablePieces(meters: Double, perPieceMeters: Double): Int {
        if (perPieceMeters <= 0.0 || meters <= 0.0) return 0
        return kotlin.math.floor((meters + 1e-6) / perPieceMeters).toInt().coerceAtLeast(0)
    }

    fun findMatchingFabricProduct(products: List<ProductItem>, fabricName: String): ProductItem? {
        val needle = fabricName.trim().lowercase(java.util.Locale.US)
        if (needle.isEmpty()) return null
        val rolls = products.filter { isFabricRoll(it) }
        return rolls.find { it.fabric?.trim()?.lowercase(java.util.Locale.US) == needle }
            ?: rolls.find { it.name.trim().lowercase(java.util.Locale.US) == needle }
            ?: rolls.find {
                val fn = it.fabric?.trim()?.lowercase(java.util.Locale.US).orEmpty()
                val nm = it.name.trim().lowercase(java.util.Locale.US)
                (fn.isNotEmpty() && (needle.contains(fn) || fn.contains(needle))) ||
                    (nm.isNotEmpty() && (needle.contains(nm) || nm.contains(needle)))
            }
    }

    fun deductFabricForOrder(
        order: BespokeOrder,
        products: List<ProductItem>,
        settings: ShopSettings
    ): Triple<BespokeOrder, List<ProductItem>, Double> {
        val mutableProducts = products.toMutableList()
        val std = if (settings.fabricMetersStandard > 0.0) settings.fabricMetersStandard else 3.5
        var totalDeducted = 0.0
        val updatedItems = order.items.map { item ->
            if (isCustomerProvidedFabric(item.spec)) return@map item
            val matched = findMatchingFabricProduct(mutableProducts, item.spec.fabric) ?: return@map item
            val idx = mutableProducts.indexOfFirst { it.id == matched.id }
            if (idx < 0) return@map item
            val cur = mutableProducts[idx]
            val targetVar = if (cur.variants.isNotEmpty()) {
                findMatchingVariant(
                    product = cur,
                    variantId = item.spec.deductedVariantId,
                    colorNumber = item.spec.fabricColorNumber,
                    colorName = item.spec.fabricColorName
                ) ?: cur.variants.firstOrNull()
            } else null
            val perPc = resolveFabricPerPieceMeters(
                fabricName = item.spec.fabric,
                lengthStr = item.measurements.length,
                products = mutableProducts,
                settings = settings,
                variant = targetVar,
                product = cur
            )
            val need = roundMeters(perPc * item.spec.quantity.coerceAtLeast(1))
            if (need <= 0.0) return@map item
            val perPcStr = formatMeters(perPc).replace(" ", "")
            if (cur.variants.isNotEmpty() && targetVar != null) {
                val nextVarM = roundMeters((targetVar.stockMeters - need).coerceAtLeast(0.0))
                val actualDeducted = roundMeters((targetVar.stockMeters - nextVarM).coerceAtLeast(0.0))
                val nextVariants = cur.variants.map { v ->
                    if (v.id == targetVar.id) v.copy(stockMeters = nextVarM) else v
                }
                val updatedRoll = cur.copy(
                    isFabricMeters = true,
                    kind = "fabric",
                    variants = nextVariants,
                    stockMeters = roundMeters(nextVariants.sumOf { it.stockMeters.coerceAtLeast(0.0) })
                )
                mutableProducts[idx] = updatedRoll.copy(stock = stitchablePiecesForProduct(updatedRoll, std))
                totalDeducted = roundMeters(totalDeducted + actualDeducted)
                item.copy(
                    spec = item.spec.copy(
                        fabricMeters = perPcStr,
                        fabricColorNumber = targetVar.number,
                        fabricColorName = targetVar.colorName.ifBlank { item.spec.fabricColorName },
                        fabricColorHex = targetVar.colorHex.ifBlank { item.spec.fabricColorHex },
                        deductedMeters = actualDeducted,
                        deductedProductId = cur.id,
                        deductedVariantId = targetVar.id,
                        deductedVariantNumber = targetVar.number
                    )
                )
            } else {
                val nextMeters = roundMeters((cur.stockMeters - need).coerceAtLeast(0.0))
                val actualDeducted = roundMeters((cur.stockMeters - nextMeters).coerceAtLeast(0.0))
                mutableProducts[idx] = cur.copy(
                    isFabricMeters = true,
                    kind = "fabric",
                    stockMeters = nextMeters,
                    stock = stitchablePieces(nextMeters, std)
                )
                totalDeducted = roundMeters(totalDeducted + actualDeducted)
                item.copy(
                    spec = item.spec.copy(
                        fabricMeters = perPcStr,
                        deductedMeters = actualDeducted,
                        deductedProductId = cur.id,
                        deductedVariantId = "",
                        deductedVariantNumber = ""
                    )
                )
            }
        }
        return Triple(order.copy(items = updatedItems), mutableProducts, totalDeducted)
    }

    fun restoreFabricForOrder(
        order: BespokeOrder,
        products: List<ProductItem>,
        settings: ShopSettings
    ): Pair<List<ProductItem>, Double> {
        val std = if (settings.fabricMetersStandard > 0.0) settings.fabricMetersStandard else 3.5
        val mutableProducts = products.toMutableList()
        var restoredTotal = 0.0
        order.items.forEach { item ->
            val meters = item.spec.deductedMeters
            val pid = item.spec.deductedProductId
            if (meters <= 0.0 || pid.isBlank()) return@forEach
            val idx = mutableProducts.indexOfFirst { it.id == pid }
            if (idx < 0) return@forEach
            val cur = mutableProducts[idx]
            val vid = item.spec.deductedVariantId
            val vnum = item.spec.deductedVariantNumber
            if (cur.variants.isNotEmpty() && (vid.isNotBlank() || vnum.isNotBlank())) {
                val matchedVar = findMatchingVariant(cur, variantId = vid, colorNumber = vnum)
                if (matchedVar != null) {
                    val nextVariants = cur.variants.map { v ->
                        if (v.id == matchedVar.id) v.copy(stockMeters = roundMeters(v.stockMeters + meters)) else v
                    }
                    val updatedRoll = cur.copy(
                        isFabricMeters = true,
                        kind = "fabric",
                        variants = nextVariants,
                        stockMeters = roundMeters(nextVariants.sumOf { it.stockMeters.coerceAtLeast(0.0) })
                    )
                    mutableProducts[idx] = updatedRoll.copy(stock = stitchablePiecesForProduct(updatedRoll, std))
                    restoredTotal = roundMeters(restoredTotal + meters)
                    return@forEach
                }
            }
            val nextMeters = roundMeters(cur.stockMeters + meters)
            mutableProducts[idx] = cur.copy(
                isFabricMeters = true,
                kind = "fabric",
                stockMeters = nextMeters,
                stock = stitchablePieces(nextMeters, std)
            )
            restoredTotal = roundMeters(restoredTotal + meters)
        }
        return mutableProducts to restoredTotal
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
                    val unitRate = bd.total
                    val isBath = bd.bath > 0 || kotFinishCode(item.spec) == "BATH"
                    val isSada = !isBath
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
            val pocketPart = if (shouldShowChestPocket(s)) "Pocket: ${s.chestPocketModel} | " else ""
            sb.appendLine("   ${pocketPart}Finish: ${s.finishStyle}")
            sb.appendLine("   KOT: ${buildKotBreadcrumb(s)} | Tailor: ${s.assignedTailor.ifEmpty { "Unassigned" }}")
            sb.appendLine("   Sizes: L:${formatFraction(m.length)} Sh:${formatFraction(m.shoulder)} HandL:${formatFraction(m.sleeve)} Open:${formatFraction(m.cuff)} Righal:${formatFraction(m.armhole)} Body:${formatFraction(m.chest)} Hip:${formatFraction(m.hip)} Bot:${formatFraction(m.bottomFlare)} Neck:${formatFraction(m.neck)} NeckTot:${formatFraction(m.neckTotal).ifEmpty { "-" }} Seat:${formatFraction(m.seat)} BodyFull:${formatFraction(m.bodyFull)}")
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

    fun orderStatusAr(status: String): String = when (status.trim()) {
        OrderStatuses.IN_CUTTING -> "قيد القص"
        OrderStatuses.CUTTING_DONE -> "اكتمل القص"
        OrderStatuses.IN_STITCHING -> "قيد الخياطة"
        OrderStatuses.READY -> "جاهز للاستلام"
        OrderStatuses.DELIVERED -> "تم التسليم"
        OrderStatuses.CANCELLED -> "ملغى"
        OrderStatuses.REFUNDED -> "تم الاسترجاع"
        else -> status
    }

    fun buildOrderStatusWhatsAppMessage(
        order: BespokeOrder,
        shopName: String,
        shopNameAr: String,
        currency: String
    ): String {
        val bal = orderBalanceDue(order)
        val pcs = orderTotalPieces(order)
        val arName = shopNameAr.ifBlank { "ماي ستايل للملابس الرجالية" }
        val statusAr = orderStatusAr(order.status)
        val balEn = if (bal > 0.01) "Balance due: ${formatMoney(bal, currency)}." else "Paid in full."
        val balAr = if (bal > 0.01) "المبلغ المتبقي: ${formatMoney(bal, currency)}." else "تم الدفع بالكامل."
        val deliveredNoteEn = if (order.status == OrderStatuses.DELIVERED) "\nThank you for choosing $shopName!" else ""
        val deliveredNoteAr = if (order.status == OrderStatuses.DELIVERED) "\nشكراً لاختياركم $arName!" else ""
        val readyNoteEn = if (order.status == OrderStatuses.READY) "\nPlease collect at your convenience." else ""
        val readyNoteAr = if (order.status == OrderStatuses.READY) "\nيرجى الاستلام في الوقت المناسب لكم." else ""
        return buildString {
            append("Assalamu Alaikum ${order.customerName},\n")
            append("Your order ${order.invoiceNo} ($pcs pcs) at $shopName status: *${order.status}*.\n")
            append("$balEn$readyNoteEn$deliveredNoteEn\n\n")
            append("السلام عليكم ورحمة الله وبركاته ${order.customerName}،\n")
            append("حالة طلبكم رقم ${order.invoiceNo} ($pcs قطعة) لدى $arName: *$statusAr*.\n")
            append("$balAr$readyNoteAr$deliveredNoteAr")
        }
    }

    fun buildClientGreetingWhatsAppMessage(
        clientName: String,
        shopName: String,
        shopNameAr: String,
        loyaltyAvailablePoints: Int = 0
    ): String {
        val arName = shopNameAr.ifBlank { "ماي ستايل للملابس الرجالية" }
        val ptsEn = if (loyaltyAvailablePoints > 0) " You currently have *$loyaltyAvailablePoints* loyalty points available." else ""
        val ptsAr = if (loyaltyAvailablePoints > 0) " لديكم حالياً *$loyaltyAvailablePoints* نقطة ولاء متاحة." else ""
        return buildString {
            append("Assalamu Alaikum $clientName, greetings from $shopName!$ptsEn How may we assist you with your next kandoora?\n\n")
            append("السلام عليكم ورحمة الله وبركاته $clientName، تحياتنا من $arName!$ptsAr كيف يمكننا خدمتكم في كندورتكم القادمة؟")
        }
    }

    fun buildPickupReminderMessage(
        order: BespokeOrder,
        shopName: String,
        currency: String,
        shopNameAr: String = "ماي ستايل للملابس الرجالية"
    ): String {
        val bal = orderBalanceDue(order)
        val pcs = orderTotalPieces(order)
        val arName = shopNameAr.ifBlank { "ماي ستايل للملابس الرجالية" }
        val balEn = if (bal > 0.01) "Balance due: ${formatMoney(bal, currency)}." else "Paid in full."
        val balAr = if (bal > 0.01) "المبلغ المتبقي: ${formatMoney(bal, currency)}." else "تم الدفع بالكامل."
        val remEn = if (order.reminderCount > 0) " (Reminder #${order.reminderCount + 1})" else ""
        val remAr = if (order.reminderCount > 0) " (تذكير رقم #${order.reminderCount + 1})" else ""
        return buildString {
            append("Assalamu Alaikum ${order.customerName},\n")
            append("Friendly reminder$remEn: your order ${order.invoiceNo} ($pcs pcs) at $shopName is *READY for pickup*!\n")
            append("$balEn Please collect at your convenience. JazakAllah Khair!\n\n")
            append("السلام عليكم ورحمة الله وبركاته ${order.customerName}،\n")
            append("تذكير لطيف$remAr: طلبكم رقم ${order.invoiceNo} ($pcs قطعة) لدى $arName *جاهز للاستلام*!\n")
            append("$balAr يرجى الاستلام في الوقت المناسب لكم. جزاكم الله خيراً!")
        }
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

    const val DEFAULT_COST_CIPHER_KEY = "BLACKHORSE"

    fun isValidCostCipherKey(raw: String): Boolean {
        val letters = raw.trim().uppercase().filter { it in 'A'..'Z' }
        return letters.length == 10 && letters.toSet().size == 10
    }

    fun normalizeCostCipherKey(raw: String): String {
        val letters = raw.trim().uppercase().filter { it in 'A'..'Z' }
        return if (letters.length == 10 && letters.toSet().size == 10) letters else DEFAULT_COST_CIPHER_KEY
    }

    /**
     * Encodes a numeric cost price into a 10-letter merchant cipher code.
     * Mapping: digits 1..9 -> key[0..8], digit 0 -> key[9].
     * Default BLACKHORSE: 1=B, 2=L, 3=A, 4=C, 5=K, 6=H, 7=O, 8=R, 9=S, 0=E.
     */
    fun encodeCostCipher(costPrice: Double, cipherKey: String = DEFAULT_COST_CIPHER_KEY): String {
        if (!costPrice.isFinite() || costPrice <= 0.0) return ""
        val key = normalizeCostCipherKey(cipherKey)
        val formatted = if (costPrice % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", costPrice)
        } else {
            String.format(Locale.US, "%.2f", costPrice).trimEnd('0').trimEnd('.')
        }
        val sb = StringBuilder(formatted.length)
        for (ch in formatted) {
            when (ch) {
                in '1'..'9' -> sb.append(key[ch - '1'])
                '0' -> sb.append(key[9])
                '.' -> sb.append('.')
            }
        }
        return sb.toString()
    }

    fun effectiveCostCode(product: ProductItem, settings: ShopSettings): String {
        val manual = product.costCode.trim().uppercase()
        return manual.ifEmpty { encodeCostCipher(product.costPrice, settings.costCipherKey) }
    }

    fun posExchangeDays(settings: ShopSettings): Int =
        settings.posExchangeDays.coerceIn(1, 90)

    fun tailorAlterationDays(settings: ShopSettings): Int =
        settings.tailorAlterationDays.coerceIn(1, 60)

    fun uncollectedHoldDays(settings: ShopSettings): Int =
        settings.uncollectedHoldDays.coerceIn(7, 180)

    fun posPolicyLinesEn(settings: ShopSettings): List<String> {
        val d = posExchangeDays(settings)
        return listOf(
            "No cash refund. Exchange or store credit only.",
            "Exchange within $d days of purchase with original invoice, unused, unwashed & original tags intact.",
            "Non-exchangeable: opened perfumes/oud, ghutra/caps/undergarments (hygiene), altered & sale items.",
            "Please check items before leaving the shop. Defective items handled per UAE Consumer Protection Law (Federal Law No. 15 of 2020)."
        )
    }

    fun posPolicySummaryAr(settings: ShopSettings): String {
        val d = posExchangeDays(settings)
        return "لا يوجد استرجاع نقدي. الاستبدال خلال $d يوماً بالفاتورة الأصلية وبحالة غير مستخدمة مع البطاقات. العطور والعود المفتوحة والملابس الداخلية وأصناف التصفية غير قابلة للاستبدال. تُعالج العيوب المصنعية وفق قانون حماية المستهلك الإماراتي (15/2020)."
    }

    fun posThermalPolicyLines(settings: ShopSettings): List<String> {
        val d = posExchangeDays(settings)
        return listOf(
            "NO CASH REFUND · لا يوجد استرجاع نقدي",
            "Exchange within $d days w/ receipt & tags (unused)",
            "الاستبدال خلال $d يوماً بالفاتورة الأصلية",
            "Opened oud/perfume, hygiene & sale: no exchange",
            "Defective items: UAE Law No. 15/2020 applies"
        )
    }

    fun posPolicyWhatsApp(settings: ShopSettings): String {
        val d = posExchangeDays(settings)
        return "Policy: No cash refund. Exchange within $d days with original invoice, unused & tags intact. Opened perfumes/oud, ghutra/caps/hygiene & sale items non-exchangeable. Defective items handled per UAE Consumer Protection Law (Federal Law No. 15 of 2020).\n" +
            "السياسة: لا يوجد استرجاع نقدي. الاستبدال خلال $d يوماً بالفاتورة الأصلية وبحالة غير مستخدمة مع البطاقات. العطور والعود المفتوحة والملابس الداخلية وأصناف التصفية غير قابلة للاستبدال. تُعالج العيوب المصنعية وفق قانون حماية المستهلك الإماراتي (15/2020)."
    }

    fun tailoringPolicyLinesEn(settings: ShopSettings): List<String> {
        val alt = tailorAlterationDays(settings)
        val hold = uncollectedHoldDays(settings)
        return listOf(
            "No cash refund. Bespoke/stitched Kandooras cannot be refunded or exchanged once fabric is cut or stitched. Pre-cutting cancellations convert to store credit only.",
            "Free minor fitting/alteration within $alt days of delivery with original invoice (unworn). Faulty tailoring or wrong specs handled per UAE Consumer Protection Law (No. 15/2020).",
            "Advance deposit is required to confirm cutting & is non-refundable once cutting starts. Original invoice is required at collection.",
            "Please inspect stitching, measurements & fabric at pickup. No claims for damage from improper washing, bleach, or ironing. Uncollected garments held up to $hold days.",
            "Delivery dates are estimates; delays due to late trial/measurement approval are excluded."
        )
    }

    fun tailoringPolicySummaryAr(settings: ShopSettings): String {
        val alt = tailorAlterationDays(settings)
        val hold = uncollectedHoldDays(settings)
        return "لا يوجد استرجاع نقدي. الكندورة المفصلة غير قابلة للاسترجاع أو الاستبدال بعد القص أو الخياطة. تعديل مقاس بسيط مجاناً خلال $alt أيام من التسليم بالفاتورة الأصلية. العربون غير مسترد بعد بدء القص. لا نتحمل تلف الغسيل أو الكي الخاطئ، وتُحفظ الطلبات غير المستلمة حتى $hold يوماً. تُعالج أخطاء التفصيل وفق قانون حماية المستهلك الإماراتي."
    }

    data class LoyaltySummary(
        val earnedPoints: Int,
        val redeemedPoints: Int,
        val availablePoints: Int,
        val valueAed: Double
    )

    fun loyaltyEarnPer100(settings: ShopSettings): Double =
        settings.loyaltyEarnPer100Aed.takeIf { it.isFinite() && it >= 0.0 } ?: 5.0

    fun loyaltyRedeemValue(settings: ShopSettings): Double =
        settings.loyaltyRedeemValuePerPoint.takeIf { it.isFinite() && it > 0.0 } ?: 1.0

    fun loyaltyMinRedeem(settings: ShopSettings): Int =
        settings.loyaltyMinRedeemPoints.coerceIn(1, 10000)

    fun calculateEarnedPoints(amount: Double, settings: ShopSettings): Int {
        if (!settings.loyaltyEnabled) return 0
        val earnRate = loyaltyEarnPer100(settings)
        if (earnRate <= 0.0 || !amount.isFinite() || amount <= 0.0) return 0
        return kotlin.math.floor((amount * earnRate) / 100.0 + 1e-9).toInt().coerceAtLeast(0)
    }

    private fun loyaltyPhoneDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 9) digits.takeLast(9) else digits
    }

    private fun matchesLoyaltyClient(
        targetPhoneDigits: String,
        targetNameLow: String,
        rowPhone: String,
        rowName: String
    ): Boolean {
        val rowDigits = loyaltyPhoneDigits(rowPhone)
        if (targetPhoneDigits.length >= 6 && rowDigits.length >= 6) {
            return targetPhoneDigits == rowDigits
        }
        val rowNameLow = rowName.trim().lowercase()
        return targetNameLow.isNotBlank() &&
            targetNameLow != "walk-in customer" &&
            targetNameLow != "walk-in client" &&
            targetNameLow == rowNameLow
    }

    fun customerLoyaltySummary(
        phone: String,
        name: String,
        orders: List<BespokeOrder>,
        retailSales: List<RetailSale>,
        settings: ShopSettings
    ): LoyaltySummary {
        if (!settings.loyaltyEnabled) return LoyaltySummary(0, 0, 0, 0.0)
        val phoneKey = loyaltyPhoneDigits(phone)
        val nameKey = name.trim().lowercase()
        if (phoneKey.length < 6 && (nameKey.isBlank() || nameKey == "walk-in customer" || nameKey == "walk-in client")) {
            return LoyaltySummary(0, 0, 0, 0.0)
        }
        var earned = 0
        var redeemed = 0
        orders.forEach { o ->
            val closed = o.status.equals(OrderStatuses.CANCELLED, true) || o.status.equals(OrderStatuses.REFUNDED, true)
            if (!closed && matchesLoyaltyClient(phoneKey, nameKey, o.customerPhone, o.customerName)) {
                earned += calculateEarnedPoints(o.totalAmount, settings)
                redeemed += o.loyaltyPointsRedeemed.coerceAtLeast(0)
            }
        }
        retailSales.forEach { s ->
            val closed = s.status.equals("Cancelled", true) || s.status.equals("Refunded", true)
            if (!closed && matchesLoyaltyClient(phoneKey, nameKey, s.customerPhone, s.customerName)) {
                earned += calculateEarnedPoints(s.totalAmount, settings)
                redeemed += s.loyaltyPointsRedeemed.coerceAtLeast(0)
            }
        }
        val avail = (earned - redeemed).coerceAtLeast(0)
        val valAed = kotlin.math.round(avail * loyaltyRedeemValue(settings) * 100.0) / 100.0
        return LoyaltySummary(earned, redeemed, avail, valAed)
    }

    fun maxRedeemablePoints(availablePoints: Int, subtotal: Double, settings: ShopSettings): Int {
        if (!settings.loyaltyEnabled) return 0
        val minReq = loyaltyMinRedeem(settings)
        val unitVal = loyaltyRedeemValue(settings)
        if (availablePoints < minReq || unitVal <= 0.0 || subtotal <= 0.0) return 0
        val bySubtotal = kotlin.math.floor(subtotal / unitVal + 1e-9).toInt().coerceAtLeast(0)
        return minOf(availablePoints, bySubtotal)
    }

    fun loyaltyValueAed(points: Int, settings: ShopSettings): Double {
        if (points <= 0) return 0.0
        return kotlin.math.round(points * loyaltyRedeemValue(settings) * 100.0) / 100.0
    }

    data class SavedCustomerOption(
        val key: String,
        val name: String,
        val phone: String,
        val phoneDigits: String,
        val count: Int,
        val loyaltyPoints: Int = 0
    )

    fun savedCustomers(
        orders: List<BespokeOrder>,
        retailSales: List<RetailSale>,
        settings: ShopSettings
    ): List<SavedCustomerOption> {
        data class Acc(var name: String, var phone: String, var digits: String, var count: Int)
        val map = LinkedHashMap<String, Acc>()
        fun add(rawName: String, rawPhone: String) {
            val nm = rawName.trim()
            val ph = rawPhone.trim()
            val lowNm = nm.lowercase()
            val isWalkIn = lowNm.isBlank() || lowNm == "walk-in customer" || lowNm == "walk-in client"
            val digits = ph.filter { it.isDigit() }
            val normDigits = if (digits.length > 9) digits.takeLast(9) else digits
            if (normDigits.length < 4 && isWalkIn) return
            val key = if (normDigits.length >= 6) "p:$normDigits" else "n:$lowNm"
            val existing = map[key]
            if (existing == null) {
                map[key] = Acc(
                    name = if (isWalkIn) "" else nm,
                    phone = ph,
                    digits = digits,
                    count = 1
                )
            } else {
                existing.count += 1
                if (existing.name.isBlank() && !isWalkIn) existing.name = nm
                if (existing.phone.isBlank() && ph.isNotBlank()) {
                    existing.phone = ph
                    existing.digits = digits
                }
            }
        }
        orders.forEach { add(it.customerName, it.customerPhone) }
        retailSales.forEach { add(it.customerName, it.customerPhone) }
        return map.entries.map { (k, v) ->
            val loyPts = if (settings.loyaltyEnabled) {
                customerLoyaltySummary(v.phone, v.name, orders, retailSales, settings).availablePoints
            } else 0
            SavedCustomerOption(
                key = k,
                name = v.name,
                phone = v.phone,
                phoneDigits = v.digits,
                count = v.count,
                loyaltyPoints = loyPts
            )
        }
    }

    fun findSavedCustomerByPhone(
        rawPhone: String,
        options: List<SavedCustomerOption>
    ): SavedCustomerOption? {
        val d = rawPhone.filter { it.isDigit() }
        if (d.length < 6) return null
        val norm = if (d.length > 9) d.takeLast(9) else d
        return options.firstOrNull { opt ->
            val od = opt.phoneDigits
            val oNorm = if (od.length > 9) od.takeLast(9) else od
            oNorm.isNotEmpty() && (oNorm == norm || od == d)
        }
    }

    fun buildLoyaltyBarcode(phone: String, key: String): String {
        val digits = phone.filter { it.isDigit() }
        val tail = when {
            digits.length >= 9 -> digits.takeLast(9)
            digits.length >= 4 -> digits
            else -> key.filter { it.isLetterOrDigit() }.takeLast(8).uppercase().ifBlank { "MEMBER" }
        }
        return "LOY-$tail"
    }

    fun buildLoyaltyQrPayload(
        name: String,
        phone: String,
        key: String,
        loyalty: LoyaltySummary,
        settings: ShopSettings
    ): String {
        val passId = buildLoyaltyBarcode(phone, key)
        val valStr = String.format(java.util.Locale.US, "%.2f", loyalty.valueAed)
        return "LOYALTY:$passId|NAME:$name|TEL:$phone|PTS:${loyalty.availablePoints}|VAL:$valStr|SHOP:${settings.name}"
    }

    fun buildWalletPassLink(
        baseUrl: String,
        walletType: String,
        name: String,
        phone: String,
        passId: String,
        points: Int,
        valueAed: Double,
        shopName: String
    ): String? {
        val clean = baseUrl.trim().trimEnd('/')
        if (!clean.startsWith("https://", true) && !clean.startsWith("http://", true)) return null
        val sep = if (clean.contains("?")) "&" else "?"
        val enc = { s: String -> java.net.URLEncoder.encode(s, "UTF-8") }
        val valStr = String.format(java.util.Locale.US, "%.2f", valueAed)
        return "$clean${sep}wallet=${enc(walletType)}&id=${enc(passId)}&name=${enc(name)}&phone=${enc(phone)}&pts=$points&val=$valStr&shop=${enc(shopName)}"
    }

    fun buildLoyaltyPassWhatsAppMessage(
        name: String,
        phone: String,
        key: String,
        loyalty: LoyaltySummary,
        settings: ShopSettings
    ): String {
        val passId = buildLoyaltyBarcode(phone, key)
        val arName = shopNameAr(settings)
        val money = formatMoney(loyalty.valueAed, settings.currency)
        val appleLink = buildWalletPassLink(settings.walletPassBaseUrl, "apple", name, phone, passId, loyalty.availablePoints, loyalty.valueAed, settings.name)
        val googleLink = buildWalletPassLink(settings.walletPassBaseUrl, "google", name, phone, passId, loyalty.availablePoints, loyalty.valueAed, settings.name)
        return buildString {
            append("*${settings.name} — Loyalty Pass*\n")
            append("${arName} — بطاقة الولاء\n")
            append("----------------\n")
            append("Member / العضو: $name\n")
            if (phone.isNotBlank()) append("Mobile / الهاتف: $phone\n")
            append("Pass ID / رقم البطاقة: *$passId*\n")
            append("*Balance / الرصيد: ${loyalty.availablePoints} pts = $money*\n")
            append("Show this pass or QR/Barcode at checkout to earn & redeem points.\n")
            append("أبرز هذه البطاقة أو رمز QR/الباركود عند الدفع لكسب واستبدال النقاط.")
            if (appleLink != null || googleLink != null) {
                append("\n----------------")
                appleLink?.let { append("\nApple Wallet: $it") }
                googleLink?.let { append("\nGoogle Wallet: $it") }
            }
        }
    }

    data class ScannedCustomerMatch(
        val name: String,
        val phone: String,
        val passId: String,
        val matchedSaved: SavedCustomerOption?
    )

    fun parseScannedCustomerCode(
        raw: String,
        savedOptions: List<SavedCustomerOption>,
        allowPlainPhone: Boolean = false
    ): ScannedCustomerMatch? {
        val code = raw.trim()
        if (code.isBlank()) return null
        val upper = code.uppercase()
        val isExplicitLoyalty = upper.startsWith("LOYALTY:") || upper.startsWith("CLIENT:") || upper.startsWith("LOY-")
        val kv = mutableMapOf<String, String>()
        if (code.contains("|") && code.contains(":")) {
            code.split("|").forEach { seg ->
                val idx = seg.indexOf(':')
                if (idx > 0) kv[seg.substring(0, idx).trim().uppercase()] = seg.substring(idx + 1).trim()
            }
        }
        val parsedTel = kv["TEL"] ?: ""
        val parsedName = kv["NAME"] ?: ""
        val parsedPass = kv["LOYALTY"] ?: if (upper.startsWith("LOY-")) upper else ""
        val parsedClientKey = kv["CLIENT"] ?: ""

        if (isExplicitLoyalty || parsedPass.isNotBlank() || parsedClientKey.isNotBlank()) {
            val byPhone = findSavedCustomerByPhone(parsedTel.ifBlank { parsedPass }, savedOptions)
            val byKey = if (byPhone == null && parsedClientKey.isNotBlank()) {
                savedOptions.firstOrNull { opt ->
                    val kDigits = parsedClientKey.filter { it.isDigit() }
                    (kDigits.length >= 6 && opt.phoneDigits.endsWith(kDigits.takeLast(9))) ||
                        opt.name.equals(parsedClientKey, true)
                }
            } else null
            val byName = if (byPhone == null && byKey == null && parsedName.isNotBlank()) {
                savedOptions.firstOrNull { it.name.equals(parsedName, true) }
            } else null
            val hit = byPhone ?: byKey ?: byName
            val finalName = hit?.name?.ifBlank { parsedName } ?: parsedName
            val finalPhone = hit?.phone?.ifBlank { parsedTel } ?: parsedTel
            if (finalName.isNotBlank() || finalPhone.isNotBlank()) {
                return ScannedCustomerMatch(
                    name = finalName,
                    phone = finalPhone,
                    passId = parsedPass.ifBlank { buildLoyaltyBarcode(finalPhone, finalName) },
                    matchedSaved = hit
                )
            }
        }
        if (allowPlainPhone && !code.any { it.isLetter() }) {
            val d = code.filter { it.isDigit() }
            if (d.length >= 7) {
                val hit = findSavedCustomerByPhone(d, savedOptions)
                if (hit != null) {
                    return ScannedCustomerMatch(
                        name = hit.name,
                        phone = hit.phone,
                        passId = buildLoyaltyBarcode(hit.phone, hit.key),
                        matchedSaved = hit
                    )
                }
            }
        }
        return null
    }

    private fun csvEscape(v: String): String =
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) "\"${v.replace("\"", "\"\"")}\"" else v
}
