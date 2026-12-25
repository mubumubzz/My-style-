package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SketchStroke
import com.example.data.VisualModelOption
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.GoldDark
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian

@Composable
fun OptionEditorDialog(
    title: String,
    subtitle: String,
    addPlaceholder: String,
    defaults: List<VisualModelOption>,
    hiddenValues: List<String>,
    customValues: List<String>,
    renamedLabels: Map<String, String>,
    onToggleHidden: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onAddCustom: (String) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    var newOptionText by remember { mutableStateOf("") }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = NavyObsidian)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Add new custom option row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newOptionText,
                        onValueChange = { newOptionText = it },
                        placeholder = { Text(addPlaceholder, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("option_editor_add_input")
                    )
                    Button(
                        onClick = {
                            val clean = newOptionText.trim()
                            if (clean.isNotEmpty()) {
                                onAddCustom(clean)
                                newOptionText = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("option_editor_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add option", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(defaults, key = { "def_${it.value}" }) { opt ->
                        val isVisible = !hiddenValues.contains(opt.value)
                        val displayLabel = renamedLabels[opt.value]?.takeIf { it.isNotBlank() } ?: opt.label
                        val isEditing = editingKey == opt.value

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isVisible) Color(0xFFF8FAFC) else Color(0xFFF1F5F9).copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, if (isVisible) Color(0xFFDDE3EC) else Color(0xFFE2E8F0))
                        ) {
                            if (isEditing) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = editingText,
                                        onValueChange = { editingText = it },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val clean = editingText.trim()
                                            if (clean.isNotEmpty()) onRename(opt.value, clean)
                                            editingKey = null
                                        }
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "Save name", tint = NavyObsidian)
                                    }
                                    IconButton(onClick = { editingKey = null }) {
                                        Icon(Icons.Default.Close, contentDescription = "Cancel edit", tint = MutedSlate)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleHidden(opt.value) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isVisible,
                                        onCheckedChange = { onToggleHidden(opt.value) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isVisible) NavyObsidian else MutedSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (opt.labelAr.isNotEmpty()) {
                                            Text(
                                                text = opt.labelAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isVisible) GoldDark else MutedSlate
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            editingKey = opt.value
                                            editingText = displayLabel
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Rename $displayLabel",
                                            tint = MutedSlate,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (customValues.isNotEmpty()) {
                        item {
                            Text(
                                "Custom Added",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldDark,
                                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                            )
                        }
                        items(customValues, key = { "cst_$it" }) { custom ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BurnishedGold.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        custom,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = NavyObsidian,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(onClick = { onDeleteCustom(custom) }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete $custom",
                                            tint = CrimsonError,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onResetDefaults) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restore All")
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                        modifier = Modifier.testTag("option_editor_done_button")
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SketchPadDialog(
    title: String,
    initialGuide: String,
    initialStrokes: List<SketchStroke>,
    initialNotes: String,
    onSave: (guide: String, strokes: List<SketchStroke>, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var guide by remember { mutableStateOf(initialGuide) }
    var strokes by remember { mutableStateOf(initialStrokes) }
    var notes by remember { mutableStateOf(initialNotes) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = NavyObsidian)
                        Text(
                            "Draw custom pocket or collar details for the tailor",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                KandooraSketchCanvas(
                    guide = guide,
                    strokes = strokes,
                    onGuideChange = { guide = it },
                    onStrokesChange = { strokes = it },
                    canvasHeightDp = 290
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Drawing note (optional)") },
                    placeholder = { Text("e.g., Pen slot on left, curved bottom...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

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
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSave(guide, strokes, notes.trim()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("sketch_dialog_save_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Sketch", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
