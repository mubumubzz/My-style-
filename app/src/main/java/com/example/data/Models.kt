package com.example.data

import com.squareup.moshi.JsonClass

enum class AtelierWorkspace(val label: String) {
    BESPOKE("Bespoke"),
    POS("POS"),
    ORDERS("Orders"),
    KOT("KOT"),
    CLIENTS("Clients"),
    DASHBOARD("Dashboard"),
    SHEETS("Sheets"),
    SETTINGS("Settings")
}

object OrderStatuses {
    const val IN_CUTTING = "In Cutting"
    const val CUTTING_DONE = "Cutting Done"
    const val IN_STITCHING = "In Stitching"
    const val READY = "Ready for Dispatch"
    const val DELIVERED = "Delivered"
    const val REFUNDED = "Refunded"
    const val CANCELLED = "Cancelled"

    val ALL = listOf(
        IN_CUTTING,
        CUTTING_DONE,
        IN_STITCHING,
        READY,
        DELIVERED,
        REFUNDED,
        CANCELLED
    )
}

object PaymentModes {
    const val CASH = "Cash"
    const val CARD = "Card"
    const val BANK_TRANSFER = "Bank Transfer"
    const val SPLIT = "Split"

    val ALL = listOf(CASH, CARD, BANK_TRANSFER, SPLIT)
    val SIMPLE = listOf(CASH, CARD, BANK_TRANSFER)
}

@JsonClass(generateAdapter = true)
data class CustomMeasurementEntry(
    val id: String,
    val label: String,
    val value: String
)

@JsonClass(generateAdapter = true)
data class KandooraMeasurements(
    val length: String = "",
    val shoulder: String = "",
    val chest: String = "",
    val waist: String = "",
    val hip: String = "",
    val bottomFlare: String = "",
    val sleeve: String = "",
    val armhole: String = "",
    val elbow: String = "",
    val cuff: String = "",
    val neck: String = "",
    val placketLength: String = "",
    val sarwalLength: String = "",
    val sarwalWaist: String = "",
    val sarwalHip: String = "",
    val sarwalBottom: String = "",
    val seat: String = "",
    val bodyFull: String = "",
    val neckTotal: String = "",
    val extraMeasurements: List<CustomMeasurementEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SketchPoint(
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class SketchStroke(
    val points: List<SketchPoint> = emptyList(),
    val colorHex: Long = 0xFF0F172A,
    val width: Float = 5f,
    val isEraser: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BespokeKandooraItem(
    val id: String,
    val modelNumber: String = "KDR-EM-01",
    val barcode: String = "",
    val selectedModelLabel: String = "Royal Emirati Toyobo White",
    val style: String = "Emirati (UAE)",
    val collarType: String = "Collarless Round (Emirati)",
    val collarShape: String = "Normal (عادي)",
    val placketType: String = "Saada (سادة)",
    val sleeveCuffType: String = "Open Straight (Emirati)",
    val tarbooshaType: String = "None (Clean Placket)",
    val tarbooshaModelNumber: String = "",
    val tarbooshaNote: String = "",
    val finishStyle: String = "Sada (سادة)",
    val outStitch: Boolean = false,
    val handCuff: Boolean = false,
    val includeKuwaitiTag: Boolean = false,
    val measurementSystem: String = "Arabic (عربي)",
    val emiratiButtonType: String = "Saada Button (زر سادة)",
    val emiratiBuildMode: String = "Both: Button + Stitching (الاثنين)",
    val emiratiWorks: List<String> = emptyList(),
    val chestPocketModel: String = "None (Clean Chest)",
    val penPocket: String = "None (بدون)",
    val mobilePocket: String = "1 Side - Right (يمين)",
    val pleatType: String = "None (بدون)",
    val pockets: List<String> = listOf("Hidden Side Pockets (جيب جنب مخفي)"),
    val stitchingType: String = "Japanese Fine Stitch",
    val fit: String = "Classic Traditional",
    val fabric: String = "Japanese Toyobo (Super 100)",
    val fabricColorName: String = "Pure White",
    val fabricColorHex: String = "#FFFFFF",
    val fabricColorNumber: String = "1",
    val fabricSource: String = "Shop Fabric",
    val fabricMeters: String = "3.5m",
    val innerCloth: String = "None",
    val price: Double = 420.0,
    val assignedTailor: String = "",
    val tailorPieceRate: Double = 0.0,
    val quantity: Int = 1,
    val notes: String = "",
    val drawingNotes: String = "",
    val workTags: List<String> = emptyList(),
    val sketchGuide: String = "EMIRATI_FRONT",
    val sketchStrokes: List<SketchStroke> = emptyList(),
    val imageKey: String = "emirati_white",
    val itemStatus: String = OrderStatuses.IN_CUTTING,
    val handKuwaiti: Boolean = false,
    val completedQty: Int = 0,
    val completedPieceNumbers: List<Int> = emptyList(),
    val pocketSketchStrokes: List<SketchStroke> = emptyList(),
    val pocketSketchNote: String = "",
    val deductedMeters: Double = 0.0,
    val deductedProductId: String = "",
    val deductedVariantId: String = "",
    val deductedVariantNumber: String = ""
)

@JsonClass(generateAdapter = true)
data class BespokeKandooraItemWithMeasurements(
    val spec: BespokeKandooraItem,
    val measurements: KandooraMeasurements = KandooraMeasurements()
)

@JsonClass(generateAdapter = true)
data class TailorPricingConfig(
    val arabicOver48: Double = 22.0,
    val arabicUnder48: Double = 16.0,
    val kuwaitiOver48: Double = 18.0,
    val kuwaitiUnder48: Double = 14.0,
    val bathExtra: Double = 4.0,
    val outStitchExtra: Double = 3.0,
    val handCuffExtra: Double = 4.0
)

@JsonClass(generateAdapter = true)
data class ShopSettings(
    val name: String = "MY STYLE Gents Garments",
    val nameAr: String = "ماي ستايل للملابس الرجالية",
    val trn: String = "100365353000003",
    val phone: String = "050 449 4169",
    val address: String = "New Al Falah Village 2 B Block, Near Starbucks, Shop No. V2 G7, Abu Dhabi - U.A.E",
    val addressAr: String = "قرية الفلاح الجديدة 2، بلوك ب، بالقرب من ستاربكس، محل رقم V2 G7، أبوظبي - الإمارات العربية المتحدة",
    val website: String = "",
    val socialMedia: String = "@mystylegents",
    val orderBillPrefix: String = "K-",
    val nextOrderNumber: Int = 1005,
    val posBillPrefix: String = "R-",
    val nextRetailBillNumber: Int = 503,
    val vatRate: Double = 0.05,
    val currency: String = "AED",
    val darkMode: Boolean = false,
    val glassStyle: Boolean = true,
    val pinLockEnabled: Boolean = false,
    val tailorPricing: TailorPricingConfig = TailorPricingConfig(),
    val webhookUrl: String = AtelierConstants.DEFAULT_WEBHOOK_URL,
    val autoWebhookBackup: Boolean = true,
    val lastWebhookSyncIso: String = "",
    val lastWebhookStatus: String = "",
    val hiddenCollarModels: List<String> = emptyList(),
    val customCollarModels: List<String> = emptyList(),
    val renamedCollarLabels: Map<String, String> = emptyMap(),
    val hiddenPlacketModels: List<String> = emptyList(),
    val customPlacketModels: List<String> = emptyList(),
    val renamedPlacketLabels: Map<String, String> = emptyMap(),
    val reminderIntervalDays: Int = 7,
    val logoBase64: String = "",
    val branchId: String = "main",
    val branchLabel: String = "Main Branch",
    val piecesPerTailorPerDay: Int = 5,
    val deliveryLeadDays: Int = 7,
    val fabricMetersStandard: Double = 3.5,
    val fabricMetersUnder48: Double = 3.0,
    val cloudBranches: List<BranchInfo> = emptyList(),
    val deletedBranchIds: List<String> = emptyList(),
    val deletedOrderIds: List<String> = emptyList(),
    val deletedProductIds: List<String> = emptyList(),
    val deletedFabricOptions: List<String> = emptyList(),
    val appLanguage: String = "en",
    val costCipherKey: String = "BLACKHORSE",
    val showCostCodeOnLabels: Boolean = true,
    val fabricPrices: Map<String, Double> = emptyMap(),
    val fabricMetersMap: Map<String, Double> = emptyMap(),
    val posExchangeDays: Int = 14,
    val tailorAlterationDays: Int = 7,
    val uncollectedHoldDays: Int = 60,
    val loyaltyEnabled: Boolean = false,
    val loyaltyEarnPer100Aed: Double = 5.0,
    val loyaltyRedeemValuePerPoint: Double = 1.0,
    val loyaltyMinRedeemPoints: Int = 10,
    val walletPassBaseUrl: String = "",
    val androidApkUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class StaffMember(
    val id: String,
    val name: String,
    val role: String,
    val roleLabel: String,
    val pin: String,
    val avatar: String,
    val linkedTailorName: String = ""
)

@JsonClass(generateAdapter = true)
data class TailorMaster(
    val id: String,
    val name: String,
    val specialty: String,
    val skills: List<String> = listOf("arabic"),
    val rate: Double = 22.0,
    val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class Category(
    val id: String,
    val name: String,
    val colorHex: String
)

@JsonClass(generateAdapter = true)
data class FabricVariant(
    val id: String = "",
    val number: String = "1",
    val colorName: String = "",
    val colorHex: String = "#FFFFFF",
    val stockMeters: Double = 0.0,
    val orderRate: Double = 0.0,
    val perPieceMeters: Double = 0.0,
    val widthLabel: String = "",
    val imageBase64: String = ""
)

@JsonClass(generateAdapter = true)
data class FootwearSizeVariant(
    val id: String = "",
    val size: String = "",
    val color: String = "",
    val stockQty: Int = 0,
    val barcode: String = ""
)

@JsonClass(generateAdapter = true)
data class ProductItem(
    val id: String,
    val sku: String,
    val barcode: String,
    val name: String,
    val categoryId: String,
    val kind: String,
    val style: String? = null,
    val fabric: String? = null,
    val price: Double,
    val costPrice: Double,
    val stock: Int,
    val imageKey: String,
    val description: String,
    val imageBase64: String = "",
    val isFabricMeters: Boolean = false,
    val stockMeters: Double = 0.0,
    val variants: List<FabricVariant> = emptyList(),
    val updatedAtIso: String = "",
    val costCode: String = "",
    val bespokeRate: Double = 0.0,
    val perPieceMeters: Double = 0.0,
    val brandName: String = "",
    val modelNumber: String = "",
    val isFootwear: Boolean = false,
    val footwearSizes: List<FootwearSizeVariant> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SplitPayment(
    val cash: Double = 0.0,
    val card: Double = 0.0,
    val transfer: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class BespokeOrder(
    val id: String,
    val invoiceNo: String,
    val customerName: String,
    val customerPhone: String,
    val staffName: String,
    val createdAtIso: String,
    val deliveryDate: String,
    val items: List<BespokeKandooraItemWithMeasurements>,
    val subtotal: Double,
    val discountType: String = "",
    val discountValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double,
    val vatAmount: Double,
    val advancePaid: Double = 0.0,
    val advancePaymentMode: String = PaymentModes.CASH,
    val balancePaid: Double = 0.0,
    val balancePaymentMode: String? = null,
    val balanceSplit: SplitPayment? = null,
    val status: String = OrderStatuses.IN_CUTTING,
    val refundAmount: Double = 0.0,
    val refundReason: String? = null,
    val refundedDateIso: String? = null,
    val deliveredAtIso: String? = null,
    val isUrgent: Boolean = false,
    val notes: String = "",
    val lastReminderSentIso: String = "",
    val reminderCount: Int = 0,
    val updatedAtIso: String = "",
    val loyaltyPointsRedeemed: Int = 0
)

@JsonClass(generateAdapter = true)
data class RetailCartLine(
    val productId: String,
    val sku: String,
    val name: String,
    val price: Double,
    val qty: Int,
    val note: String = "",
    val selectedSize: String = "",
    val selectedSizeVariantId: String = "",
    val brandName: String = "",
    val modelNumber: String = ""
)

@JsonClass(generateAdapter = true)
data class RetailSale(
    val id: String,
    val billNo: String,
    val customerName: String,
    val customerPhone: String,
    val staffName: String,
    val dateIso: String,
    val items: List<RetailCartLine>,
    val subtotal: Double,
    val discountType: String = "",
    val discountValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double,
    val vatAmount: Double,
    val paymentMode: String = PaymentModes.CASH,
    val cashAmount: Double = 0.0,
    val cardAmount: Double = 0.0,
    val transferAmount: Double = 0.0,
    val cashTendered: Double = 0.0,
    val changeDue: Double = 0.0,
    val status: String = "Paid",
    val refundReason: String? = null,
    val shippingAmount: Double = 0.0,
    val taxRemoved: Boolean = false,
    val billNote: String = "",
    val paidAmount: Double = -1.0,
    val dueAmount: Double = 0.0,
    val loyaltyPointsRedeemed: Int = 0
)

@JsonClass(generateAdapter = true)
data class HeldPosBill(
    val id: String,
    val label: String,
    val customerName: String = "",
    val customerPhone: String = "",
    val items: List<RetailCartLine> = emptyList(),
    val discountType: String = "",
    val discountValue: Double = 0.0,
    val removeTax: Boolean = false,
    val shippingAmount: Double = 0.0,
    val billNote: String = "",
    val savedAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class ExpenseRecord(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val vatIncluded: Boolean = true,
    val vatAmount: Double = 0.0,
    val paymentMode: String = PaymentModes.CASH,
    val notes: String = "",
    val staff: String = "",
    val dateIso: String = ""
)

@JsonClass(generateAdapter = true)
data class CallLogRecord(
    val id: String,
    val customerName: String,
    val customerPhone: String,
    val invoiceNo: String? = null,
    val calledBy: String,
    val dateTimeDisplay: String,
    val type: String,
    val note: String
)

@JsonClass(generateAdapter = true)
data class CashSessionRecord(
    val id: String,
    val dateIso: String,
    val staffName: String,
    val type: String,
    val amount: Double,
    val note: String,
    val timestampDisplay: String
)

@JsonClass(generateAdapter = true)
data class AtelierDatabase(
    val settings: ShopSettings = ShopSettings(),
    val activeStaffId: String = "st1",
    val staff: List<StaffMember> = emptyList(),
    val tailors: List<TailorMaster> = emptyList(),
    val categories: List<Category> = emptyList(),
    val products: List<ProductItem> = emptyList(),
    val orders: List<BespokeOrder> = emptyList(),
    val retailSales: List<RetailSale> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val callLogs: List<CallLogRecord> = emptyList(),
    val cashSessions: List<CashSessionRecord> = emptyList(),
    val fabricOptions: List<String> = emptyList(),
    val innerClothOptions: List<String> = emptyList(),
    val workTagOptions: List<String> = emptyList(),
    val pocketOptions: List<String> = emptyList(),
    val heldPosBills: List<HeldPosBill> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BranchInfo(
    val id: String,
    val label: String,
    val shopName: String,
    val address: String = "",
    val phone: String = "",
    val trn: String = "",
    val webhookUrl: String = "",
    val createdAtIso: String = "",
    val orderBillPrefix: String = "K-",
    val orderStartNumber: Int = 1001,
    val posBillPrefix: String = "R-",
    val posStartNumber: Int = 1
)

data class BranchSummary(
    val branch: BranchInfo,
    val orderCount: Int = 0,
    val customerCount: Int = 0,
    val productCount: Int = 0,
    val stockPieces: Int = 0,
    val stockCostValue: Double = 0.0,
    val stockSellValue: Double = 0.0,
    val bespokeRevenue: Double = 0.0,
    val retailRevenue: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalDue: Double = 0.0,
    val expensesTotal: Double = 0.0
) {
    val totalRevenue: Double get() = bespokeRevenue + retailRevenue
}
