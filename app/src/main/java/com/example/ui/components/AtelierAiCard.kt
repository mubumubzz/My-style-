package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AtelierDatabase
import com.example.ui.AiAssistantViewModel
import com.example.ui.AiUiState
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AtelierAiCard(
    db: AtelierDatabase,
    aiVm: AiAssistantViewModel = viewModel()
) {
    val context = LocalContext.current
    val aiState by aiVm.uiState.collectAsStateWithLifecycle()
    var prompt by remember { mutableStateOf("") }

    val readyCount = remember(db.orders) { db.orders.count { it.status.equals("Ready for Dispatch", ignoreCase = true) } }
    val activeCount = remember(db.orders) {
        db.orders.count {
            val s = it.status.lowercase()
            s != "delivered" && s != "cancelled" && s != "refunded"
        }
    }

    AtelierCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Atelier AI Assistant (Gemini)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Powered by Firebase AI Logic · Draft Arabic/English replies & shop insights",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (aiState !is AiUiState.Idle) {
                IconButton(onClick = { aiVm.clear() }, modifier = Modifier.testTag("ai_clear_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Clear AI response")
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SelectChip(
                label = "Pickup Msg (AR/EN)",
                selected = false,
                onClick = {
                    val q = "Write a polite, short WhatsApp pickup reminder in both English and Arabic for ${db.settings.name} (${db.settings.phone})."
                    prompt = q
                    aiVm.generateStream(q)
                }
            )
            SelectChip(
                label = "Orders Summary",
                selected = false,
                onClick = {
                    val q = "Give a short operational summary and 2 practical tips for today: $activeCount active orders, $readyCount ready for pickup, ${db.tailors.count { it.active }} active tailors, ${db.products.size} stock items."
                    prompt = q
                    aiVm.generateStream(q)
                }
            )
            SelectChip(
                label = "Fabric Pairing",
                selected = false,
                onClick = {
                    val q = "Suggest 3 popular Emirati/Kuwaiti Kandoora fabric and collar pairing ideas for Abu Dhabi weather in 4 short lines."
                    prompt = q
                    aiVm.generateStream(q)
                }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Ask Gemini for help") },
            placeholder = { Text("e.g., Draft a VIP Eid offer in Arabic & English") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        GoldPrimaryButton(
            text = if (aiState is AiUiState.Loading) "Thinking..." else "Ask Gemini",
            onClick = { aiVm.generateStream(prompt) },
            enabled = prompt.isNotBlank() && aiState !is AiUiState.Loading,
            modifier = Modifier.fillMaxWidth().testTag("ai_send_button")
        )

        when (val st = aiState) {
            AiUiState.Idle -> Unit
            AiUiState.Loading -> {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = BurnishedGold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Generating response...", style = MaterialTheme.typography.bodySmall)
                }
            }
            is AiUiState.Streaming -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = st.text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp).testTag("ai_streaming_text")
                    )
                }
            }
            is AiUiState.Success -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = st.text,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("ai_response_text")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(
                                onClick = { shareText(context, "MY STYLE AI Draft", st.text) },
                                modifier = Modifier.testTag("ai_share_response_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share AI response", tint = BurnishedGold)
                            }
                        }
                    }
                }
            }
            is AiUiState.Error -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonSoft,
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = st.message,
                        color = CrimsonError,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp).testTag("ai_error_text")
                    )
                }
            }
        }
    }
}
