package com.example.data

import com.example.R

data class KandooraStylePreset(
    val value: String,
    val label: String,
    val labelAr: String,
    val defaultCollar: String,
    val defaultPlacket: String,
    val defaultCuff: String,
    val defaultTarboosha: String,
    val defaultGuide: String,
    val summary: String,
    val imageRes: Int
)

data class VisualModelOption(
    val value: String,
    val label: String,
    val labelAr: String,
    val shape: String,
    val photoRes: Int? = null
)

data class FabricSwatch(val name: String, val hex: String)

data class EmiratiWorkOption(val value: String, val label: String, val labelAr: String, val note: String)

data class MeasurementFieldSpec(
    val key: String,
    val index: String,
    val label: String,
    val ar: String,
    val placeholder: String,
    val required: Boolean = false
)

object AtelierConstants {
    const val LEGACY_WEBHOOK_URL =
        "https://script.google.com/macros/s/AKfycbxfe08XgDmD3r7P64gvERAoVzcGoRtNCkhXtD5VeNY9WmS3zZTbwqsjzAvEAwGMJ1iR/exec"
    const val DEFAULT_WEBHOOK_URL =
        "https://script.google.com/macros/s/AKfycbx6gb_5i-NduKEtbpPxHZV0G3YUFKhGKe1LBmAWM4mQ81NuGHzPbXKrx3Rz0qXsaGJW/exec"

    fun drawableForKey(key: String): Int = when (key) {
        "emirati_white" -> R.drawable.img_kandoora_emirati_white
        "saudi_sand" -> R.drawable.img_kandoora_saudi_sand
        "accessories_bisht" -> R.drawable.img_kandoora_accessories_bisht
        "collar_round" -> R.drawable.img_kuwaiti_collar_round
        "collar_single" -> R.drawable.img_collar_single_btn
        "collar_double" -> R.drawable.img_collar_double_btn
        "collar_no_btn" -> R.drawable.img_collar_no_btn
        "collar_open" -> R.drawable.img_collar_open_neck
        "brand_icon" -> R.drawable.img_my_style_icon
        "brand_logo" -> R.drawable.img_my_style_logo
        else -> R.drawable.img_kandoora_emirati_white
    }

    val KANDOORA_STYLES = listOf(
        KandooraStylePreset(
            "Emirati (UAE)", "Emirati", "إماراتي",
            "Collarless Round (Emirati)", "Saada (سادة)", "Open Straight (Emirati)",
            "None (Clean Placket)", "EMIRATI_FRONT",
            "Collarless round neck, optional TH SADA / TH SP tarboosha, open straight sleeve.",
            R.drawable.img_kandoora_emirati_white
        ),
        KandooraStylePreset(
            "Kuwaiti", "Kuwaiti", "كويتي",
            "Kuwaiti Single Button", "Hidden Button (In-Button)", "Buttoned Cuff (1-Btn)",
            "None (Clean Placket)", "SAUDI_COLLAR",
            "Slim mandarin band collar, crisp front placket, single-button cuff.",
            R.drawable.img_kandoora_saudi_sand
        ),
        KandooraStylePreset(
            "Jallabiya", "Jallabiya", "جلابية",
            "Kuwaiti Single Button", "Hidden Button (In-Button)", "Open Straight (Emirati)",
            "None (Clean Placket)", "SAUDI_COLLAR",
            "Same tailoring flow as Kuwaiti — collar, placket, pocket, pen & mobile pocket.",
            R.drawable.img_kandoora_emirati_white
        ),
        KandooraStylePreset(
            "Saudi", "Saudi", "سعودي",
            "Kuwaiti Double Button", "Hidden Button (In-Button)", "Buttoned Cuff (2-Btn)",
            "None (Clean Placket)", "SAUDI_COLLAR",
            "Structured upright 2-button collar, crisp placket, tailored barrel or French cuff.",
            R.drawable.img_kandoora_saudi_sand
        ),
        KandooraStylePreset(
            "Qatari", "Qatari", "قطري",
            "Soft Shirt Collar (Qatari)", "Hidden Snap (Tich)", "Buttoned Cuff (1-Btn)",
            "None (Clean Placket)", "SAUDI_COLLAR",
            "Soft shirt-inspired collar, relaxed drape, subtle chest pocket option.",
            R.drawable.img_kandoora_saudi_sand
        ),
        KandooraStylePreset(
            "Omani", "Omani", "عماني",
            "Omani Embroidered Neck", "Single Loop Closure", "Open Straight (Emirati)",
            "Short Side Farkha (Omani)", "OMANI_NECK",
            "Collarless round neck with curved embroidered placket and side farkha tassel.",
            R.drawable.img_kandoora_emirati_white
        ),
        KandooraStylePreset(
            "Bahraini", "Bahraini", "بحريني",
            "Half-Collar V-Neck", "Tich + Hidden Zip", "Plain Single Cuff",
            "None (Clean Placket)", "SAUDI_COLLAR",
            "Soft minimal half-collar with clean neat single-stitch placket.",
            R.drawable.img_kandoora_emirati_white
        ),
        KandooraStylePreset(
            "Custom Half-Collar", "Custom", "تفصيل خاص",
            "Half-Collar V-Neck", "Hidden Zip", "French Cuff (Cufflinks)",
            "Detachable Tassel", "EMIRATI_FRONT",
            "Bespoke collar, placket, and cuff combination specified below.",
            R.drawable.img_kandoora_saudi_sand
        )
    )

    val COLLAR_MODELS = listOf(
        VisualModelOption("Kuwaiti Single Button", "Single Button", "زر واحد", "single", R.drawable.img_collar_single_btn),
        VisualModelOption("Kuwaiti Double Button", "Double Button", "زرين", "double", R.drawable.img_collar_double_btn),
        VisualModelOption("Kuwaiti Press 1 (ضغط واحد)", "Press 1", "ضغط واحد", "press_1"),
        VisualModelOption("Kuwaiti Press 2 (ضغط اثنين)", "Press 2", "ضغط اثنين", "press_2"),
        VisualModelOption("Kuwaiti Round Collar", "Round Collar", "كولر دائري", "round", R.drawable.img_kuwaiti_collar_round),
        VisualModelOption("No Button Collar (بدون زر)", "No Button", "بدون زر", "no_btn", R.drawable.img_collar_no_btn),
        VisualModelOption("Open Neck (رقبة مفتوحة)", "Open Neck", "رقبة مفتوحة", "open_neck", R.drawable.img_collar_open_neck),
        VisualModelOption("Kuwaiti Square / Sharp Tip", "Square Tip", "كولر مربع", "square"),
        VisualModelOption("Hidden Snap Collar", "Hidden Snap", "طقطق مخفي", "snap"),
        VisualModelOption("Soft Shirt Collar (Qatari)", "Qatari Shirt", "ياقة قطري", "shirt"),
        VisualModelOption("Half-Collar V-Neck", "Half Collar", "نصف ياقة", "half_v"),
        VisualModelOption("None (بدون ياقة)", "None", "بدون ياقة", "none")
    )

    val COLLAR_SHAPES = listOf("Normal (عادي)", "Round (دائري)", "None (بدون)")

    val PLACKET_MODELS = listOf(
        VisualModelOption("Hidden Button (In-Button)", "In-Button", "أزرار مخفية", "in_button"),
        VisualModelOption("Visible Shell Buttons", "Out-Button", "أزرار ظاهرة", "visible"),
        VisualModelOption("Hidden Zip", "Chain / Zip", "سحاب / تشين", "zip"),
        VisualModelOption("Saada Button (زر سادة)", "Saada Button", "زر سادة", "saada"),
        VisualModelOption("Hidden Snap (Tich)", "Press Button", "طقطق مخفي", "tich"),
        VisualModelOption("Double Buttons Placket", "Double Btn", "أزرار مزدوجة", "double"),
        VisualModelOption("Fabric-Covered Buttons", "Covered Btn", "أزرار قماش", "covered"),
        VisualModelOption("Tich + Hidden Zip", "Zip + Snap", "سحاب + طقطق", "combo"),
        VisualModelOption("Single Loop Closure", "Omani Loop", "عروة عمانية", "loop"),
        VisualModelOption("None (بدون أزرار / سحاب)", "None", "بدون", "none")
    )

    val CHEST_POCKET_MODELS = listOf(
        VisualModelOption("Center Single Line (خط وسط مفرد)", "Center Line", "خط وسط مفرد", "p_r1_1"),
        VisualModelOption("Center Double Line (خط وسط مزدوج)", "Center 2-Line", "خط وسط مزدوج", "p_r1_2"),
        VisualModelOption("Curved Right Double (قوس يمين مزدوج)", "Curve Right 2", "قوس يمين مزدوج", "p_r1_3"),
        VisualModelOption("Curved Center Slant (قوس وسط مائل)", "Curve Slant", "قوس وسط مائل", "p_r1_4"),
        VisualModelOption("Kuwaiti Round (دائري كويتي)", "Round", "دائري كويتي", "p_r1_5"),
        VisualModelOption("Left Single Line (خط يسار مفرد)", "Left Line", "خط يسار مفرد", "p_r1_6"),
        VisualModelOption("Wave V-Top (قصة سبعة موجة)", "Wave V-Top", "قصة موجة", "p_r2_1"),
        VisualModelOption("U-Curve Center Line (قوس علوي بخط)", "U-Curve Line", "قوس علوي بخط", "p_r2_2"),
        VisualModelOption("Thin Center Strip (شريط وسط رفيع)", "Thin Strip", "شريط وسط رفيع", "p_r2_3"),
        VisualModelOption("Soft Arch Slant (قوس خفيف مائل)", "Arch Slant", "قوس خفيف مائل", "p_r2_4"),
        VisualModelOption("Curved Cross Double (قوس كروس مزدوج)", "Curve Cross 2", "قوس كروس مزدوج", "p_r2_5"),
        VisualModelOption("Diagonal Cross Single (كروس مائل مفرد)", "Cross Single", "كروس مائل مفرد", "p_r3_1"),
        VisualModelOption("Diagonal Cross Double (كروس مائل مزدوج)", "Cross Double", "كروس مائل مزدوج", "p_r3_2"),
        VisualModelOption("Right Corner Slant (زاوية يمين مائل)", "Right Corner", "زاوية يمين", "p_r3_3"),
        VisualModelOption("Left Corner Slant (زاوية يسار مائل)", "Left Corner", "زاوية يسار", "p_r3_4"),
        VisualModelOption("Plain Straight (سادة مستقيم)", "Plain Straight", "سادة مستقيم", "p_r3_5")
    )

    fun chestPocketShapeForValue(value: String): String =
        CHEST_POCKET_MODELS.find { it.value == value }?.shape ?: when {
            value.contains("Round", true) -> "p_r1_5"
            value.contains("V-Point", true) || value.contains("Wave", true) -> "p_r2_1"
            value.contains("Cross", true) -> "p_r3_1"
            value.contains("Side Line", true) -> "p_r1_4"
            else -> "p_r3_5"
        }

    fun chestPocketOptionForValue(value: String): VisualModelOption =
        CHEST_POCKET_MODELS.find { it.value == value }
            ?: CHEST_POCKET_MODELS.find { it.shape == chestPocketShapeForValue(value) }
            ?: CHEST_POCKET_MODELS.last()

    fun chestPocketModelNumber(value: String): Int {
        val shape = chestPocketShapeForValue(value)
        val idx = CHEST_POCKET_MODELS.indexOfFirst { it.value == value || it.shape == shape }
        return if (idx >= 0) idx + 1 else CHEST_POCKET_MODELS.size
    }

    val EMIRATI_WORKS = listOf(
        EmiratiWorkOption("Tarboosha (طربوشة)", "Tarboosha", "طربوشة", "Traditional hanging tassel"),
        EmiratiWorkOption("Mutharraqoon (مطرقون)", "Mutharraq", "مطرق", "Stitched & pressed trim"),
        EmiratiWorkOption("Thabit (ثابت)", "Thabit", "ثابت", "Fixed stitched braid tassel"),
        EmiratiWorkOption("Tawthoon (تاوتون)", "Tawthoon", "تاوتون", "Neck & placket braid work"),
        EmiratiWorkOption("Farkha (فروخة)", "Farkha", "فروخة", "Short braided side tassel"),
        EmiratiWorkOption("Hand Tatreez (تطريز يدوي)", "Tatreez", "تطريز", "Fine silk thread embroidery"),
        EmiratiWorkOption("Talli / Zari (تلي / زري)", "Talli / Zari", "تلي / زري", "Metallic Emirati border"),
        EmiratiWorkOption("Clean No Work (سادة بدون)", "None (Plain)", "بدون", "Minimal plain neck")
    )

    val SLEEVE_CUFF_TYPES = listOf(
        "Open Straight (Emirati)",
        "Plain Single Cuff",
        "Buttoned Cuff (1-Btn)",
        "Buttoned Cuff (2-Btn)",
        "French Cuff (Cufflinks)",
        "Double-Stitch Hem",
        "None (بدون كف)"
    )

    val TARBOOSHA_TYPES = listOf(
        "TH SP (Tarboosha Mutarak)",
        "TH SADA (Tarboosha Sada / Tabootha)",
        "Long Hanging (Emirati)",
        "Short Side Farkha (Omani)",
        "Detachable Tassel",
        "None (Clean Placket)"
    )

    val FINISH_STYLES = listOf("Sada (سادة)", "Bath (باث)")

    val MEASUREMENT_SYSTEMS = listOf("Arabic (عربي)", "Kuwaiti (كويتي)")

    val EMIRATI_BUTTON_TYPES = listOf(
        "Press Button (طقطق)",
        "Saada Button (زر سادة)",
        "Dori Button (عروة / خيط)",
        "Zip / Chain (سحاب / تشين)",
        "Both (Press + Dori)",
        "None (بدون أزرار)"
    )

    val EMIRATI_BUILD_MODES = listOf(
        "Button Only (أزرار)",
        "Stitching Only (خياطة)",
        "Both: Button + Stitching (الاثنين)",
        "None (بدون)"
    )

    val PEN_POCKETS = listOf("Yes (جيب قلم)", "None (بدون)")
    val MOBILE_POCKETS = listOf("2 Side (جهتين)", "1 Side - Right (يمين)", "1 Side - Left (يسار)", "None (بدون)")
    val PLEAT_TYPES = listOf("Front Only (أمام فقط)", "Back Only (خلف فقط)", "Front & Back (أمام وخلف)", "None (بدون)")

    val FIT_PROFILES = listOf(
        "Classic Traditional",
        "Tailored Slim",
        "Relaxed Comfort",
        "Wide Gulf Cut"
    )

    val STITCHING_TYPES = listOf(
        "None",
        "Normal Single Stitch",
        "Double Stitch (Heavy)",
        "Hand-Stitch Edge (Tathrees)",
        "Silk Thread Embroidery",
        "Contrast Piping",
        "Japanese Fine Stitch"
    )

    val FABRIC_SWATCHES = listOf(
        FabricSwatch("Pure White", "#FFFFFF"),
        FabricSwatch("Warm Cream", "#EFE6D2"),
        FabricSwatch("Sand Beige", "#D8C3A5"),
        FabricSwatch("Light Blue", "#93C5FD"),
        FabricSwatch("Blue", "#1D4ED8"),
        FabricSwatch("Royal Navy", "#1E2A44"),
        FabricSwatch("Light Yellow", "#FEF08A"),
        FabricSwatch("Charcoal", "#334155")
    )

    val COLOR_NUMBER_PRESETS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "10")

    val DEFAULT_FABRICS = listOf(
        "Riyala (ريالة)",
        "Japanese Toyobo (Super 100)",
        "Shikibo 100% Cotton",
        "Sumitex Cool Linen",
        "Korean Silk-Touch",
        "Swiss Voile (Fual)",
        "Egyptian Giza Cotton",
        "Italian Wool Blend (Winter)",
        "Semiramis Classic",
        "Al Sado Winter Twill",
        "Tokiwa Wrinkle-Free"
    )

    val DEFAULT_FABRIC_PRICES = mapOf(
        "Riyala (ريالة)" to 800.0,
        "Japanese Toyobo (Super 100)" to 420.0,
        "Shikibo 100% Cotton" to 460.0,
        "Sumitex Cool Linen" to 540.0,
        "Korean Silk-Touch" to 380.0,
        "Swiss Voile (Fual)" to 520.0,
        "Egyptian Giza Cotton" to 580.0,
        "Italian Wool Blend (Winter)" to 690.0,
        "Semiramis Classic" to 360.0,
        "Al Sado Winter Twill" to 620.0,
        "Tokiwa Wrinkle-Free" to 440.0
    )

    val DEFAULT_INNER_CLOTHS = listOf(
        "None",
        "Same as Kandoora",
        "Light White Voile",
        "Egyptian Soft Cotton",
        "Emirati Wizar Cotton"
    )

    val DEFAULT_POCKETS = listOf(
        "Hidden Side Pockets (جيب جنب مخفي)",
        "Right Mobile Pocket (جيب جوال يمين)",
        "Left Mobile Pocket (جيب جوال يسار)",
        "Inner Coin / Pen Pocket (جيب داخلي صغير)",
        "Inner Zip Wallet Pocket (جيب سحاب داخلي)",
        "Double Side Zip Pocket (سحاب جانبي مزدوج)",
        "Wide Kuwaiti Side Pocket (جيب كويتي واسع)",
        "Split Phone + Keys Pocket (جيب مقسم للجوال)"
    )

    val DEFAULT_WORK_TAGS = listOf(
        "Tathrees",
        "Tarboosha (طربوشة)",
        "Tawthoon (تاوتون)",
        "Mutharraqoon (مطرقون)",
        "Hand Stitch",
        "Silk Embroidery",
        "Heavy Pressing",
        "Urgent",
        "CP Fabric",
        "Cufflinks Slot"
    )

    val FOOTWEAR_SIZES = listOf("38", "39", "40", "41", "42", "43", "44", "45", "46")
    val FOOTWEAR_RUN_PRESET = listOf("39", "40", "41", "42", "43", "44")

    val EXPENSE_CATEGORIES = listOf(
        "Fabric Rolls",
        "Tarboosha & Trims",
        "Tailor Wages",
        "Shop Rent",
        "Utilities & DEWA",
        "Packaging & Bags",
        "Marketing",
        "Equipment & Maintenance",
        "Other"
    )

    val PRIMARY_MEASUREMENTS = listOf(
        MeasurementFieldSpec("length", "1", "Length", "الطول", "58", true),
        MeasurementFieldSpec("shoulder", "2", "Shoulder", "الكتف", "18.5", true),
        MeasurementFieldSpec("sleeve", "3", "Hand Length", "طول الكم", "24.5", true),
        MeasurementFieldSpec("cuff", "4", "Hand Open", "فتحة الكم", "5.5", true),
        MeasurementFieldSpec("armhole", "5", "Righal", "الرقال", "10", true),
        MeasurementFieldSpec("chest", "6", "Body", "الجسم", "23", true),
        MeasurementFieldSpec("hip", "7", "Hip", "الورك", "24", false),
        MeasurementFieldSpec("bottomFlare", "8", "Bottom", "الوسع", "30", true),
        MeasurementFieldSpec("neck", "9", "Neck", "الرقبة", "16.5", true),
        MeasurementFieldSpec("neckTotal", "10", "Neck Total (opt)", "محيط الرقبة", "17.5", false),
        MeasurementFieldSpec("seat", "11", "Seat", "المقعد", "25", false),
        MeasurementFieldSpec("bodyFull", "12", "Body Full", "الجسم كامل", "46", false)
    )

    val SKETCH_GUIDES = listOf(
        "POCKET_ONLY" to "Pocket",
        "SAUDI_COLLAR" to "Collar Spec",
        "CUFF_POCKET" to "Cuff & Pocket",
        "EMIRATI_FRONT" to "Emirati Front",
        "OMANI_NECK" to "Omani Neck",
        "NONE" to "Blank Canvas"
    )

    val APPS_SCRIPT_SNIPPET = """
// Paste this entire code into your Google Sheet:
// Extensions -> Apps Script -> Code.gs -> Save
// First time: Deploy -> New deployment -> Web app -> Execute as: Me | Who has access: Anyone
// Updating existing URL: Deploy -> Manage deployments -> Edit -> New version -> Deploy

var CHUNK_SIZE = 38000;
var BACKUP_SHEET = 'StateBackup';
var INDEX_SHEET = 'BranchesIndex';

function cleanBranchId(raw) {
  var s = String(raw || 'main').replace(/[^A-Za-z0-9_-]/g, '');
  return s || 'main';
}
function backupSheetName(branchId) {
  return branchId === 'main' ? BACKUP_SHEET : (BACKUP_SHEET + '_' + branchId);
}
function ordersSheetName(branchId) {
  return branchId === 'main' ? 'Orders' : ('Orders_' + branchId);
}
function itemsSheetName(branchId) {
  return branchId === 'main' ? 'Items' : ('Items_' + branchId);
}
function updateBranchIndex(ss, branchId, branchLabel, shopName, address, phone, updatedAt) {
  var idx = ss.getSheetByName(INDEX_SHEET) || ss.insertSheet(INDEX_SHEET);
  if (idx.getLastRow() === 0) {
    idx.appendRow(['Branch ID', 'Branch Label', 'Shop Name', 'Address', 'Phone', 'Updated At']);
    idx.getRange(1, 1, 1, 6).setFontWeight('bold');
    idx.setFrozenRows(1);
  }
  var rowData = [branchId, branchLabel || branchId, shopName || '', address || '', phone || '', updatedAt || new Date().toISOString()];
  var last = idx.getLastRow();
  if (last >= 2) {
    var ids = idx.getRange(2, 1, last - 1, 1).getValues();
    for (var i = 0; i < ids.length; i++) {
      if (String(ids[i][0]) === branchId) {
        idx.getRange(i + 2, 1, 1, 6).setValues([rowData]);
        return;
      }
    }
  }
  idx.appendRow(rowData);
}
function deleteBranchFromIndex(ss, branchId) {
  var idx = ss.getSheetByName(INDEX_SHEET);
  if (!idx || idx.getLastRow() < 2) return;
  var ids = idx.getRange(2, 1, idx.getLastRow() - 1, 1).getValues();
  for (var i = ids.length - 1; i >= 0; i--) {
    if (String(ids[i][0]) === branchId) {
      idx.deleteRow(i + 2);
    }
  }
}

function doPost(e) {
  try {
    var raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    var data = JSON.parse(raw);
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var branchId = cleanBranchId(data.branchId);
    var branchLabel = data.branchLabel || (branchId === 'main' ? 'Main Branch' : branchId);

    if (data.event === 'test_ping') {
      return jsonResponse({ ok: true, branchId: branchId, message: 'Connected to ' + ss.getName() });
    }
    if (data.event === 'delete_branch') {
      if (branchId !== 'main') deleteBranchFromIndex(ss, branchId);
      return jsonResponse({ ok: true, branchId: branchId, deleted: true });
    }
    if (data.event === 'register_branch') {
      updateBranchIndex(ss, branchId, branchLabel, data.shopName || '', data.shopAddress || '', data.shopPhone || '', data.sentAt || new Date().toISOString());
      return jsonResponse({ ok: true, branchId: branchId, registered: true });
    }

    // 1) Save full isolated JSON snapshot per branch
    if (data.dbJson) {
      var bName = backupSheetName(branchId);
      var bSheet = ss.getSheetByName(bName) || ss.insertSheet(bName);
      bSheet.clearContents();
      var fullStr = String(data.dbJson);
      var chunks = [];
      for (var p = 0; p < fullStr.length; p += CHUNK_SIZE) {
        chunks.push([chunks.length + 1, fullStr.substring(p, p + CHUNK_SIZE)]);
      }
      bSheet.getRange(1, 1, 1, 4).setValues([['UpdatedAt', data.sentAt || new Date().toISOString(), chunks.length, branchId]]);
      if (chunks.length > 0) {
        bSheet.getRange(2, 1, chunks.length, 2).setValues(chunks);
      }
      updateBranchIndex(ss, branchId, branchLabel, data.shopName || '', data.shopAddress || '', data.shopPhone || '', data.sentAt || new Date().toISOString());
    }

    // 2) Update human-readable Orders sheet tab per branch
    var oName = ordersSheetName(branchId);
    var sheet = ss.getSheetByName(oName) || ss.insertSheet(oName);
    var headers = [
      'Sent At', 'Branch', 'Event', 'Invoice', 'Piece #', 'Order Date', 'Due Date',
      'Status', 'Customer Name', 'Mobile / WhatsApp', 'Style', 'Finish',
      'Size Type', 'Qty', 'Collar', 'Placket', 'Chest Pocket',
      'Fabric', 'Color', 'Assigned Tailor',
      'Line Total', 'Order Total', 'Advance Paid', 'Balance Due',
      'Length', 'Shoulder', 'Body', 'Hip', 'Bottom',
      'Hand Len', 'Righal', 'Hand Open', 'Neck', 'Neck Total', 'Seat', 'Body Full', 'Notes'
    ];

    var rows = data.rows || [];
    if (data.event === 'full_sync' && rows.length >= 0) {
      sheet.clearContents();
      sheet.appendRow(headers);
      sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
      sheet.setFrozenRows(1);
    } else if (sheet.getLastRow() === 0) {
      sheet.appendRow(headers);
      sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
      sheet.setFrozenRows(1);
    }

    var output = [];
    for (var i = 0; i < rows.length; i++) {
      var r = rows[i];
      output.push([
        data.sentAt || new Date().toISOString(),
        branchLabel,
        data.event || 'sync',
        r.invoiceNo || '',
        r.pieceIndex || 1,
        r.createdAt || '',
        r.deliveryDate || '',
        r.status || '',
        r.customerName || '',
        r.customerPhone || '',
        r.style || '',
        r.finish || '',
        r.measurementSystem || '',
        r.quantity || 1,
        r.collarType || '',
        r.placketType || '',
        r.chestPocket || '',
        r.fabric || '',
        r.colorName || '',
        r.assignedTailor || '',
        r.lineTotal || 0,
        r.orderTotal || 0,
        r.advancePaid || 0,
        r.balanceDue || 0,
        r.length || '',
        r.shoulder || '',
        r.chest || '',
        r.hip || '',
        r.bottom || '',
        r.sleeve || '',
        r.armhole || '',
        r.cuff || '',
        r.neck || '',
        r.neckTotal || '',
        r.seat || '',
        r.bodyFull || '',
        r.notes || ''
      ]);
    }

    if (output.length > 0) {
      var startRow = sheet.getLastRow() + 1;
      sheet.getRange(startRow, 1, output.length, headers.length).setValues(output);
    }

    // 3) Update human-readable Items / Stock sheet tab per branch
    var itemRows = data.itemRows || [];
    if (Array.isArray(data.itemRows)) {
      var iName = itemsSheetName(branchId);
      var iSheet = ss.getSheetByName(iName) || ss.insertSheet(iName);
      var iHeaders = ['SKU', 'Barcode', 'Name', 'Category', 'Kind', 'Style', 'Fabric', 'Cost Price', 'Sell Price', 'Stock Qty', 'Total Cost', 'Total Sell', 'Est Profit', 'Description'];
      iSheet.clearContents();
      iSheet.appendRow(iHeaders);
      iSheet.getRange(1, 1, 1, iHeaders.length).setFontWeight('bold');
      iSheet.setFrozenRows(1);
      var iOut = [];
      for (var j = 0; j < itemRows.length; j++) {
        var it = itemRows[j];
        iOut.push([it.sku||'', it.barcode||'', it.name||'', it.category||'', it.kind||'retail', it.style||'', it.fabric||'', it.costPrice||0, it.price||0, it.stock||0, it.totalCost||0, it.totalSell||0, it.estProfit||0, it.description||'']);
      }
      if (iOut.length > 0) {
        iSheet.getRange(2, 1, iOut.length, iHeaders.length).setValues(iOut);
      }
    }

    return jsonResponse({ ok: true, branchId: branchId, rows: output.length, items: itemRows.length, savedBackup: !!data.dbJson, updatedAt: data.sentAt || new Date().toISOString() });
  } catch (err) {
    return jsonResponse({ ok: false, error: String(err) });
  }
}

function readSheetItemRows(ss, branchId) {
  var iSheet = ss.getSheetByName(itemsSheetName(branchId));
  if (!iSheet || iSheet.getLastRow() < 2) return [];
  var vals = iSheet.getRange(2, 1, iSheet.getLastRow() - 1, 14).getValues();
  var out = [];
  for (var i = 0; i < vals.length; i++) {
    var r = vals[i];
    if (!String(r[2] || '').trim()) continue;
    out.push({
      sku: String(r[0] || ''),
      barcode: String(r[1] || r[0] || ''),
      name: String(r[2] || ''),
      category: String(r[3] || 'Retail'),
      kind: String(r[4] || 'retail'),
      style: String(r[5] || ''),
      fabric: String(r[6] || ''),
      costPrice: Number(r[7] || 0),
      price: Number(r[8] || 0),
      stock: Number(r[9] || 0),
      totalCost: Number(r[10] || 0),
      totalSell: Number(r[11] || 0),
      estProfit: Number(r[12] || 0),
      description: String(r[13] || '')
    });
  }
  return out;
}

function doGet(e) {
  try {
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var params = (e && e.parameter) ? e.parameter : {};
    if (String(params.list || '') === '1') {
      var idx = ss.getSheetByName(INDEX_SHEET);
      var outList = [];
      var seenIds = {};
      if (idx && idx.getLastRow() >= 2) {
        var rows = idx.getRange(2, 1, idx.getLastRow() - 1, 6).getValues();
        for (var k = 0; k < rows.length; k++) {
          var rid = cleanBranchId(rows[k][0] || '');
          if (!rid || seenIds[rid]) continue;
          seenIds[rid] = true;
          outList.push({ id: rid, label: String(rows[k][1] || rid), shopName: String(rows[k][2] || rid), address: String(rows[k][3] || ''), phone: String(rows[k][4] || ''), updatedAt: String(rows[k][5] || '') });
        }
      }
      // Also auto-discover any branch tabs created before BranchesIndex existed
      var sheets = ss.getSheets();
      for (var s = 0; s < sheets.length; s++) {
        var sName = sheets[s].getName();
        var discoveredId = '';
        if (sName === BACKUP_SHEET || sName === 'Items' || sName === 'Orders') discoveredId = 'main';
        else if (sName.indexOf(BACKUP_SHEET + '_') === 0) discoveredId = cleanBranchId(sName.substring(BACKUP_SHEET.length + 1));
        else if (sName.indexOf('Items_') === 0) discoveredId = cleanBranchId(sName.substring(6));
        else if (sName.indexOf('Orders_') === 0) discoveredId = cleanBranchId(sName.substring(7));
        if (discoveredId && !seenIds[discoveredId] && sheets[s].getLastRow() >= 2) {
          seenIds[discoveredId] = true;
          outList.push({ id: discoveredId, label: discoveredId === 'main' ? 'Main Branch' : discoveredId, shopName: discoveredId === 'main' ? 'MY STYLE' : discoveredId, address: '', phone: '', updatedAt: '' });
        }
      }
      return jsonResponse({ ok: true, branches: outList });
    }
    var branchId = cleanBranchId(params.branchId);
    var bSheet = ss.getSheetByName(backupSheetName(branchId));
    var itemRows = readSheetItemRows(ss, branchId);
    if (!bSheet || bSheet.getLastRow() < 2) {
      return jsonResponse({ ok: true, hasState: false, branchId: branchId, itemRows: itemRows, service: 'MY STYLE Multi-Branch Webhook Active' });
    }
    var meta = bSheet.getRange(1, 1, 1, 3).getValues()[0];
    var updatedAt = String(meta[1] || '');
    var chunkCount = Number(meta[2] || (bSheet.getLastRow() - 1));
    var values = bSheet.getRange(2, 2, Math.max(0, chunkCount), 1).getValues();
    var assembled = '';
    for (var i = 0; i < values.length; i++) {
      assembled += String(values[i][0] || '');
    }
    return jsonResponse({ ok: true, hasState: assembled.length > 2, branchId: branchId, updatedAt: updatedAt, dbJson: assembled, itemRows: itemRows });
  } catch (err) {
    return jsonResponse({ ok: false, error: String(err) });
  }
}

function jsonResponse(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
""".trimIndent()
}
