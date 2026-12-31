package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.AtelierConstants
import com.example.data.AtelierLogic
import com.example.data.Category
import com.example.data.FabricVariant
import com.example.data.ProductItem
import com.example.data.ShopSettings
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.util.FabricVariantIcon
import com.example.util.LogoHelper

private data class FabricDraftVariant(
    val id: String,
    val number: String,
    val colorName: String,
    val colorHex: String,
    val metersText: String,
    val orderRateText: String = "",
    val perPieceMetersText: String = "",
    val widthLabel: String = "",
    val imageBase64: String = ""
)

@Composable
fun AddFabricDialog(
    initial: ProductItem? = null,
    categories: List<Category>,
    fabricOptions: List<String>,
    settings: ShopSettings,
    onSave: (product: ProductItem, registeredFabricName: String, defaultRate: Double?, defaultPerPcMeters: Double?) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEdit = initial != null
    var confirmDeleteRoll by remember { mutableStateOf(false) }
    val stdMeters = settings.fabricMetersStandard.takeIf { it > 0.0 } ?: 3.5
    val u48Meters = settings.fabricMetersUnder48.takeIf { it > 0.0 } ?: 3.0

    val deletedSet = remember(settings.deletedFabricOptions) {
        settings.deletedFabricOptions.map { it.trim().lowercase() }.toSet()
    }
    val allFabrics = remember(fabricOptions, deletedSet) {
        (fabricOptions + AtelierConstants.DEFAULT_FABRICS)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.contains("customer own", ignoreCase = true) && it.lowercase() !in deletedSet }
            .distinctBy { it.lowercase() }
    }

    var fabricName by remember(initial) {
        mutableStateOf(initial?.fabric?.ifBlank { initial.name } ?: "")
    }
    var rollTitle by remember(initial) {
        mutableStateOf(initial?.name ?: "")
    }
    var bespokeRateStr by remember(initial) {
        mutableStateOf(
            initial?.bespokeRate?.takeIf { it > 0.0 }?.let { formatCompactNum(it) } ?: ""
        )
    }
    var perPcStr by remember(initial) {
        mutableStateOf(
            initial?.perPieceMeters?.takeIf { it > 0.0 }?.let { formatCompactNum(it) } ?: formatCompactNum(stdMeters)
        )
    }
    var costPerMStr by remember(initial) {
        mutableStateOf(initial?.costPrice?.takeIf { it > 0.0 }?.let { formatCompactNum(it) } ?: "")
    }
    var sellPerMStr by remember(initial) {
        mutableStateOf(initial?.price?.takeIf { it > 0.0 }?.let { formatCompactNum(it) } ?: "")
    }
    var variants by remember(initial) {
        val seedList = initial?.variants?.map { v ->
            FabricDraftVariant(
                id = v.id.ifBlank { AtelierLogic.uid("fv") },
                number = v.number.ifBlank { "1" },
                colorName = v.colorName,
                colorHex = v.colorHex.ifBlank { "#FFFFFF" },
                metersText = formatCompactNum(v.stockMeters),
                orderRateText = v.orderRate.takeIf { it > 0.0 }?.let { formatCompactNum(it) } ?: "",
                perPieceMetersText = v.perPieceMeters.takeIf { it > 0.0 }?.let { formatCompactNum(it) } ?: "",
                widthLabel = v.widthLabel,
                imageBase64 = v.imageBase64
            )
        }?.takeIf { it.isNotEmpty() } ?: listOf(
            FabricDraftVariant(
                id = AtelierLogic.uid("fv"),
                number = "1",
                colorName = AtelierConstants.FABRIC_SWATCHES.first().name,
                colorHex = AtelierConstants.FABRIC_SWATCHES.first().hex,
                metersText = "35"
            )
        )
        mutableStateOf(seedList)
    }
    var photoTargetIdx by remember { mutableIntStateOf(-1) }
    var statusError by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val idx = photoTargetIdx
        photoTargetIdx = -1
        if (uri != null && idx in variants.indices) {
            val encoded = LogoHelper.encodePickedProductPhotoToDataUrl(context, uri)
            if (encoded != null) {
                variants = variants.mapIndexed { i, item ->
                    if (i == idx) item.copy(imageBase64 = encoded) else item
                }
                statusError = null
            } else {
                statusError = "Could not load selected photo. Try another image."
            }
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        val idx = photoTargetIdx
        photoTargetIdx = -1
        if (bitmap != null && idx in variants.indices) {
            val encoded = LogoHelper.encodeBitmapToDataUrl(bitmap, maxDim = 280)
            if (encoded != null) {
                variants = variants.mapIndexed { i, item ->
                    if (i == idx) item.copy(imageBase64 = encoded) else item
                }
                statusError = null
            } else {
                statusError = "Could not save captured photo."
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPreviewLauncher.launch(null)
        } else {
            photoTargetIdx = -1
            statusError = "Camera permission is required to capture fabric photos."
        }
    }

    fun launchCameraFor(idx: Int) {
        photoTargetIdx = idx
        val hasPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            cameraPreviewLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGalleryFor(idx: Int) {
        photoTargetIdx = idx
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val fabricCategoryId = remember(categories, initial) {
        initial?.categoryId?.takeIf { it.isNotBlank() }
            ?: categories.firstOrNull { it.name.contains("fabric", ignoreCase = true) }?.id
            ?: categories.firstOrNull()?.id.orEmpty()
    }

    val defaultPerPc = perPcStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: stdMeters
    val totalMeters = AtelierLogic.roundMeters(
        variants.sumOf { (it.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) }
    )
    val totalPcs = variants.sumOf { vr ->
        val vm = (vr.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val vPer = vr.perPieceMetersText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: defaultPerPc
        AtelierLogic.stitchablePieces(vm, vPer)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, NavyObsidian)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavyObsidian,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = GoldLight,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                if (isEdit) "Edit Fabric & Colors" else "Add New Fabric",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            Text(
                                "Color variations, meters & swatch photos",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("add_fabric_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close add fabric dialog")
                    }
                }

                // Quick pick existing fabric chips
                if (allFabrics.isNotEmpty() && !isEdit) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "QUICK SELECT FABRIC",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldDark,
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allFabrics.forEach { fab ->
                                val selected = fabricName.equals(fab, ignoreCase = true)
                                val presetRate = settings.fabricPrices[fab]
                                    ?: AtelierConstants.DEFAULT_FABRIC_PRICES[fab]
                                    ?: 0.0
                                Surface(
                                    onClick = {
                                        fabricName = fab
                                        if (rollTitle.isBlank() || allFabrics.any { it.equals(rollTitle, true) }) {
                                            rollTitle = fab
                                        }
                                        if (presetRate > 0.0) {
                                            bespokeRateStr = formatCompactNum(presetRate)
                                        }
                                        settings.fabricMetersMap[fab]?.takeIf { it > 0.0 }?.let { m ->
                                            perPcStr = formatCompactNum(m)
                                        }
                                        statusError = null
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) NavyObsidian else Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, if (selected) BurnishedGold else Color(0xFFCBD5E1)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            fab.substringBefore(" ("),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else NavyObsidian
                                        )
                                        if (presetRate > 0.0) {
                                            DirhamAmountText(
                                                amount = presetRate,
                                                currency = settings.currency,
                                                decimals = 0,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) GoldLight else GoldDark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Fabric Name & Roll Label
                OutlinedTextField(
                    value = fabricName,
                    onValueChange = {
                        fabricName = it
                        statusError = null
                    },
                    label = { Text("Fabric Name *") },
                    placeholder = { Text("e.g. Riyala (ريالة) or Royal Silk") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_fabric_name_input")
                )

                OutlinedTextField(
                    value = rollTitle,
                    onValueChange = { rollTitle = it },
                    label = { Text("Display / Roll Title (optional)") },
                    placeholder = { Text(fabricName.ifBlank { "Same as Fabric Name" }) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_fabric_title_input")
                )

                // Order Rate & Default Cloth per Piece
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = bespokeRateStr,
                        onValueChange = { bespokeRateStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Order Rate / Pc", fontSize = 11.sp) },
                        placeholder = { Text("e.g. 800", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("add_fabric_rate_input")
                    )
                    OutlinedTextField(
                        value = perPcStr,
                        onValueChange = { perPcStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Default m / pc", fontSize = 11.sp) },
                        placeholder = { Text("3.5", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("add_fabric_per_pc_input")
                    )
                }

                // Cost / Sell per meter (optional valuation)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = costPerMStr,
                        onValueChange = { costPerMStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Cost / m (opt)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellPerMStr,
                        onValueChange = { sellPerMStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Sell / m (opt)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Color Variations Section with Camera/Gallery Photo per Color
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Color Variations (${variants.size})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyObsidian
                                )
                                Text(
                                    "Add meters & capture a photo for each color icon",
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Button(
                                onClick = {
                                    val nextNum = (variants.size + 1).toString()
                                    val sw = AtelierConstants.FABRIC_SWATCHES[variants.size % AtelierConstants.FABRIC_SWATCHES.size]
                                    variants = variants + FabricDraftVariant(
                                        id = AtelierLogic.uid("fv"),
                                        number = nextNum,
                                        colorName = sw.name,
                                        colorHex = sw.hex,
                                        metersText = "35"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NavyObsidian,
                                    contentColor = GoldLight
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("add_fabric_add_color_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Add Color", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        variants.forEachIndexed { idx, vr ->
                            val vM = (vr.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val vPer = vr.perPieceMetersText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: defaultPerPc
                            val vPcs = AtelierLogic.stitchablePieces(vM, vPer)
                            val hasPhoto = vr.imageBase64.isNotBlank()

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(
                                    1.dp,
                                    if (hasPhoto) BurnishedGold else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Top Row: Photo Icon + Camera / Gallery Buttons + Remove
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clickable { launchCameraFor(idx) }
                                                .testTag("add_fabric_color_icon_$idx")
                                        ) {
                                            FabricVariantIcon(
                                                imageBase64 = vr.imageBase64,
                                                colorHex = vr.colorHex,
                                                contentDescription = "Color #${vr.number} ${vr.colorName} photo icon",
                                                shape = RoundedCornerShape(12.dp),
                                                borderColor = if (hasPhoto) BurnishedGold else Color(0xFF94A3B8),
                                                borderWidth = 1.5.dp,
                                                modifier = Modifier.size(58.dp)
                                            )
                                            if (!hasPhoto) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(3.dp)
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(NavyObsidian),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Default.CameraAlt,
                                                        contentDescription = null,
                                                        tint = GoldLight,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    if (hasPhoto) "Color #${vr.number} · Photo Icon Ready" else "Color #${vr.number} · Tap Camera or Photo",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (hasPhoto) EmeraldSuccess else NavyObsidian,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (variants.size > 1) {
                                                    IconButton(
                                                        onClick = {
                                                            variants = variants.filterIndexed { i, _ -> i != idx }
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.DeleteOutline,
                                                            contentDescription = "Remove color variant",
                                                            tint = CrimsonError,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Button(
                                                    onClick = { launchCameraFor(idx) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = BurnishedGold,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(9.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .weight(1f)
                                                        .testTag("add_fabric_camera_$idx")
                                                ) {
                                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Camera", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = { launchGalleryFor(idx) },
                                                    shape = RoundedCornerShape(9.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .weight(1f)
                                                        .testTag("add_fabric_gallery_$idx")
                                                ) {
                                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                                if (hasPhoto) {
                                                    IconButton(
                                                        onClick = {
                                                            variants = variants.mapIndexed { i, item ->
                                                                if (i == idx) item.copy(imageBase64 = "") else item
                                                            }
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.DeleteOutline,
                                                            contentDescription = "Clear color photo",
                                                            tint = CrimsonError,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Color No. + Name + Fallback Swatch Cycle
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = {
                                                val curIdx = AtelierConstants.FABRIC_SWATCHES.indexOfFirst {
                                                    it.hex.equals(vr.colorHex, true)
                                                }
                                                val nextSw = AtelierConstants.FABRIC_SWATCHES[(curIdx + 1) % AtelierConstants.FABRIC_SWATCHES.size]
                                                variants = variants.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(colorHex = nextSw.hex, colorName = nextSw.name) else item
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFF1F5F9),
                                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                val dotCol = runCatching {
                                                    Color(android.graphics.Color.parseColor(vr.colorHex))
                                                }.getOrDefault(Color.White)
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(dotCol)
                                                        .border(1.5.dp, Color(0xFF475569), CircleShape)
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = vr.number,
                                            onValueChange = { nv ->
                                                variants = variants.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(number = nv.take(6)) else item
                                                }
                                            },
                                            label = { Text("No.", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.width(60.dp)
                                        )
                                        OutlinedTextField(
                                            value = vr.colorName,
                                            onValueChange = { nc ->
                                                variants = variants.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(colorName = nc) else item
                                                }
                                            },
                                            label = { Text("Color Name", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("add_fabric_color_name_$idx")
                                        )
                                    }

                                    // Meters + Rate + Stitchable preview
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = vr.metersText,
                                            onValueChange = { nm ->
                                                val filtered = nm.filter { ch -> ch.isDigit() || ch == '.' }
                                                variants = variants.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(metersText = filtered) else item
                                                }
                                            },
                                            label = { Text("Meters (m) *", fontSize = 10.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("add_fabric_color_meters_$idx")
                                        )
                                        OutlinedTextField(
                                            value = vr.orderRateText,
                                            onValueChange = { nr ->
                                                val filtered = nr.filter { ch -> ch.isDigit() || ch == '.' }
                                                variants = variants.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(orderRateText = filtered) else item
                                                }
                                            },
                                            label = { Text("Rate (opt)", fontSize = 10.sp) },
                                            placeholder = { Text(bespokeRateStr.ifBlank { "auto" }, fontSize = 10.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldSoft
                                        ) {
                                            Text(
                                                "~$vPcs pcs",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldSuccess,
                                                fontFamily = JetBrainsMonoFamily,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    // Per-color m/pc and width
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = vr.perPieceMetersText,
                                            onValueChange = { np ->
                                                val filtered = np.filter { ch -> ch.isDigit() || ch == '.' }
                                                variants = variants.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(perPieceMetersText = filtered) else item
                                                }
                                            },
                                            label = { Text("m / pc (opt)", fontSize = 10.sp) },
                                            placeholder = { Text(formatCompactNum(defaultPerPc), fontSize = 10.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = vr.widthLabel,
                                            onValueChange = { nw ->
                                                variants = variants.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(widthLabel = nw.take(18)) else item
                                                }
                                            },
                                            label = { Text("Width / Note", fontSize = 10.sp) },
                                            placeholder = { Text("58\" Wide", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live summary banner
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${variants.size} color(s) · Total ${AtelierLogic.formatMeters(totalMeters)} → ~$totalPcs pcs stitchable (${AtelierLogic.formatMeters(defaultPerPc)}/pc default · <48\" ${AtelierLogic.formatMeters(u48Meters)}/pc)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (statusError != null) {
                    Text(
                        statusError!!,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CrimsonError
                    )
                }

                // Action buttons
                if (isEdit && onDelete != null) {
                    OutlinedButton(
                        onClick = { confirmDeleteRoll = true },
                        border = BorderStroke(1.dp, CrimsonError),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_fabric_delete_button")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = CrimsonError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete This Fabric Roll", color = CrimsonError, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val cleanFab = fabricName.trim()
                            if (cleanFab.isEmpty()) {
                                statusError = "Please enter a fabric name."
                                return@Button
                            }
                            if (variants.isEmpty()) {
                                statusError = "Please add at least one color variation."
                                return@Button
                            }
                            val savedVariants = variants.mapIndexed { idx, vr ->
                                FabricVariant(
                                    id = vr.id.ifBlank { AtelierLogic.uid("fv") },
                                    number = vr.number.trim().removePrefix("#").ifBlank { (idx + 1).toString() },
                                    colorName = vr.colorName.trim().ifBlank { "Color ${idx + 1}" },
                                    colorHex = vr.colorHex.ifBlank { "#FFFFFF" },
                                    stockMeters = AtelierLogic.roundMeters((vr.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)),
                                    orderRate = (vr.orderRateText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                    perPieceMeters = AtelierLogic.roundMeters((vr.perPieceMetersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)),
                                    widthLabel = vr.widthLabel.trim(),
                                    imageBase64 = vr.imageBase64
                                )
                            }
                            val sumM = AtelierLogic.roundMeters(savedVariants.sumOf { it.stockMeters })
                            val defRate = bespokeRateStr.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val defPerPc = perPcStr.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { AtelierLogic.roundMeters(it) }
                            val sumPcs = savedVariants.sumOf { sv ->
                                val per = if (sv.perPieceMeters > 0.0) sv.perPieceMeters else (defPerPc ?: stdMeters)
                                AtelierLogic.stitchablePieces(sv.stockMeters, per)
                            }
                            val coverPhoto = initial?.imageBase64?.takeIf { it.isNotBlank() }
                                ?: savedVariants.firstOrNull { it.imageBase64.isNotBlank() }?.imageBase64
                                ?: ""
                            val productName = rollTitle.trim().ifBlank { cleanFab }
                            val savedProduct = ProductItem(
                                id = initial?.id ?: AtelierLogic.uid("fab"),
                                sku = initial?.sku?.ifBlank { "FAB-${(100..999).random()}" } ?: "FAB-${(100..999).random()}",
                                barcode = initial?.barcode?.ifBlank { "629${(100000..999999).random()}" } ?: "629${(100000..999999).random()}",
                                name = productName,
                                categoryId = fabricCategoryId,
                                kind = "fabric",
                                style = initial?.style,
                                fabric = cleanFab,
                                price = (sellPerMStr.toDoubleOrNull() ?: initial?.price ?: 0.0).coerceAtLeast(0.0),
                                costPrice = (costPerMStr.toDoubleOrNull() ?: initial?.costPrice ?: 0.0).coerceAtLeast(0.0),
                                stock = sumPcs,
                                imageKey = initial?.imageKey?.ifBlank { "fabric_roll" } ?: "fabric_roll",
                                description = initial?.description ?: "",
                                imageBase64 = coverPhoto,
                                isFabricMeters = true,
                                stockMeters = sumM,
                                variants = savedVariants,
                                bespokeRate = defRate ?: 0.0,
                                perPieceMeters = defPerPc ?: 0.0
                            )
                            onSave(savedProduct, cleanFab, defRate, defPerPc)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyObsidian,
                            contentColor = GoldLight
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("add_fabric_save_button")
                    ) {
                        Text(
                            if (isEdit) "Save Fabric Roll" else "Save Fabric",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (confirmDeleteRoll && onDelete != null && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteRoll = false },
            title = { Text("Delete Fabric Roll?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${initial.name}\" and all its color variations from Stock?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteRoll = false
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_delete_fabric_roll_button")
                ) {
                    Text("Delete", color = CrimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteRoll = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatCompactNum(v: Double): String {
    val r = AtelierLogic.roundMeters(v)
    return if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
}
