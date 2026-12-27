package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AtelierLogic
import com.example.data.ShopSettings
import com.example.data.StaffMember
import com.example.util.ShopLogoImage
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.NavySlate

@Composable
fun PinLockScreen(
    settings: ShopSettings,
    staff: List<StaffMember>,
    onUnlock: (StaffMember) -> Unit
) {
    var selected by remember(staff) { mutableStateOf(staff.firstOrNull()) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    fun onDigit(d: String) {
        if (pin.length >= 4) return
        val next = pin + d
        pin = next
        error = ""
        if (next.length == 4) {
            val match = selected?.takeIf { it.pin == next } ?: staff.find { it.pin == next }
            if (match != null) {
                onUnlock(match)
            } else {
                error = "Incorrect PIN. Please try again."
                pin = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyObsidian, NavySlate, Color(0xFF0B1120)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ShopLogoImage(
                settings = settings,
                contentDescription = settings.name,
                useFullDefaultLogo = true,
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(8.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(settings.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(
                selected?.let { "Enter 4-digit PIN for ${it.name} (${AtelierLogic.roleBadgeLabel(it.role)})" }
                    ?: "Enter 4-digit user PIN to unlock",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1)
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                staff.forEach { member ->
                    val active = selected?.id == member.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) BurnishedGold else Color(0xFF1E293B),
                        border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFF334155)),
                        modifier = Modifier.clickable { selected = member; pin = ""; error = "" }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                member.avatar,
                                fontWeight = FontWeight.Bold,
                                color = if (active) NavyObsidian else Color.White
                            )
                            Text(
                                member.name.split(" ").first(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) NavyObsidian else Color(0xFFCBD5E1)
                            )
                            Text(
                                AtelierLogic.roleBadgeLabel(member.role),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) NavyObsidian.copy(alpha = 0.75f) else BurnishedGold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { i ->
                    val filled = i < pin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) BurnishedGold else Color(0xFF334155))
                    )
                }
            }
            if (error.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(error, color = CrimsonError, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(modifier = Modifier.height(20.dp))

            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "DEL"))
            rows.forEach { r ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    r.forEach { key ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clickable {
                                    when (key) {
                                        "C" -> { pin = ""; error = "" }
                                        "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        else -> onDigit(key)
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = Color.White)
                                } else {
                                    Text(key, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
