package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AtelierLogic
import com.example.data.Category
import com.example.data.ProductItem
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian

private val CATEGORY_COLOR_PALETTE = listOf(
    "#0F172A", "#C5A059", "#4338CA", "#059669",
    "#1D4ED8", "#B45309", "#BE123C", "#475569"
)

private fun parseCategoryColor(hex: String): Color = runCatching {
    val clean = hex.trim().removePrefix("#")
    Color(android.graphics.Color.parseColor("#$clean"))
}.getOrDefault(NavyObsidian)

@Composable
fun CategoryManagerDialog(
    categories: List<Category>,
    products: List<ProductItem>,
    onAddCategory: (Category) -> Unit,
    onUpdateCategory: (Category) -> Unit,
    onMoveCategory: (String, Int) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onMoveAllFootwearToCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf(CATEGORY_COLOR_PALETTE[2]) }
    var editingCat by remember { mutableStateOf<Category?>(null) }
    var editName by remember { mutableStateOf("") }
    var editColor by remember { mutableStateOf(CATEGORY_COLOR_PALETTE[0]) }
    var pendingDelete by remember { mutableStateOf<Category?>(null) }

    val totalFootwearCount = remember(products) { products.count { AtelierLogic.isFootwearProduct(it) } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "MANAGE CATEGORIES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMonoFamily,
                            color = GoldDark,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            "Edit, Arrange & Assign (${categories.size})",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyObsidian
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("cat_manager_close")) {
                        Icon(Icons.Default.Close, contentDescription = "Close categories", tint = NavyObsidian)
                    }
                }

                Text(
                    "Use arrows to arrange the order shown in POS and Stock. Naming a category \"Footwear\" automatically moves all footwear items into it.",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )

                // Add New Category box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Add New Category", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                placeholder = { Text("e.g., Footwear, Perfumes") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("cat_new_name_input")
                            )
                            Button(
                                onClick = {
                                    val clean = newName.trim()
                                    if (clean.isNotEmpty()) {
                                        onAddCategory(Category(AtelierLogic.uid("cat"), clean, newColor))
                                        newName = ""
                                    }
                                },
                                enabled = newName.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.height(52.dp).testTag("cat_add_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        ColorSwatchRow(selectedHex = newColor, onPick = { newColor = it })
                    }
                }

                // Inline edit form when a category is selected for editing
                editingCat?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFAF6EC),
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Editing: ${target.name}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldDark
                            )
                            OutlinedTextField(
                                value = editName,
                                onValueChange = { editName = it },
                                label = { Text("Category Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("cat_edit_name_input")
                            )
                            ColorSwatchRow(selectedHex = editColor, onPick = { editColor = it })
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { editingCat = null },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = {
                                        val clean = editName.trim()
                                        if (clean.isNotEmpty()) {
                                            onUpdateCategory(target.copy(name = clean, colorHex = editColor))
                                            editingCat = null
                                        }
                                    },
                                    enabled = editName.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("cat_edit_save_button")
                                ) {
                                    Text("Save Changes", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Category List with Reorder, Edit, Move Footwear, Delete
                if (categories.isEmpty()) {
                    Text(
                        "No categories yet. Add your first category above.",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEachIndexed { idx, cat ->
                            val itemCount = products.count { it.categoryId == cat.id }
                            val isFwCat = AtelierLogic.isFootwearCategoryName(cat.name)
                            val fwOutside = if (isFwCat) {
                                products.count { AtelierLogic.isFootwearProduct(it) && it.categoryId != cat.id }
                            } else 0
                            val swatch = parseCategoryColor(cat.colorHex)

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, if (isFwCat) Color(0xFF4338CA).copy(alpha = 0.55f) else Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(swatch),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${idx + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = Color.White
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                cat.name,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = NavyObsidian,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "$itemCount item${if (itemCount == 1) "" else "s"}${if (isFwCat) " · Footwear Category" else ""}",
                                                fontSize = 10.5.sp,
                                                color = if (isFwCat) Color(0xFF4338CA) else Color(0xFF64748B)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMoveCategory(cat.id, -1) },
                                            enabled = idx > 0,
                                            modifier = Modifier.testTag("cat_up_${idx}")
                                        ) {
                                            Icon(
                                                Icons.Default.ArrowUpward,
                                                contentDescription = "Move ${cat.name} up",
                                                tint = if (idx > 0) NavyObsidian else Color(0xFFCBD5E1),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMoveCategory(cat.id, 1) },
                                            enabled = idx < categories.lastIndex,
                                            modifier = Modifier.testTag("cat_down_${idx}")
                                        ) {
                                            Icon(
                                                Icons.Default.ArrowDownward,
                                                contentDescription = "Move ${cat.name} down",
                                                tint = if (idx < categories.lastIndex) NavyObsidian else Color(0xFFCBD5E1),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingCat = cat
                                                editName = cat.name
                                                editColor = cat.colorHex.ifBlank { CATEGORY_COLOR_PALETTE[0] }
                                            },
                                            modifier = Modifier.testTag("cat_edit_${idx}")
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit ${cat.name}",
                                                tint = GoldDark,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        if (categories.size > 1) {
                                            IconButton(
                                                onClick = { pendingDelete = cat },
                                                modifier = Modifier.testTag("cat_delete_${idx}")
                                            ) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete ${cat.name}",
                                                    tint = CrimsonError,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (isFwCat && totalFootwearCount > 0 && fwOutside > 0) {
                                        OutlinedButton(
                                            onClick = { onMoveAllFootwearToCategory(cat.id) },
                                            border = BorderStroke(1.dp, Color(0xFF4338CA)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cat_move_footwear_button")
                                        ) {
                                            Text(
                                                "Move All $fwOutside Footwear Item${if (fwOutside == 1) "" else "s"} Here",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF4338CA)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        val count = products.count { it.categoryId == target.id }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Category?") },
            text = {
                Text(
                    if (count > 0) {
                        "Delete \"${target.name}\"? Its $count item${if (count == 1) "" else "s"} will be safely moved to the first remaining category."
                    } else {
                        "Delete \"${target.name}\"?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(target.id)
                        if (editingCat?.id == target.id) editingCat = null
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = CrimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ColorSwatchRow(
    selectedHex: String,
    onPick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CATEGORY_COLOR_PALETTE.forEach { hex ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            val color = parseCategoryColor(hex)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) BurnishedGold else Color(0xFFCBD5E1),
                        shape = CircleShape
                    )
                    .clickable { onPick(hex) }
            )
        }
    }
}
