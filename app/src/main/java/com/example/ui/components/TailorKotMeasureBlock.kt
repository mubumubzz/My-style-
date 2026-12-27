package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierLogic
import com.example.data.BespokeKandooraItem
import com.example.data.CutConversion
import com.example.data.KandooraMeasurements
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian

/**
 * Exact workshop Tailor KOT measurement card:
 *   Row 1: Length  |  Hand Len  |  Open / Righal (stacked fraction)  |  N <Neck>
 *   Row 2: Body    |  Hip       |  Bottom
 *   Row 3: SADA / PRESS / CHAIN  ·  TH SP / TH SADA
 */
@Composable
fun TailorKotMeasureBlock(
    spec: BespokeKandooraItem,
    measurements: KandooraMeasurements,
    conversion: CutConversion,
    modifier: Modifier = Modifier
) {
    val isConvertedLen = conversion.needed && conversion.cutLength != null
    val displayLen = if (isConvertedLen) {
        AtelierLogic.formatFractionDouble(conversion.cutLength!!)
    } else {
        AtelierLogic.formatFraction(measurements.length)
    }
    val openCode = AtelierLogic.kotOpeningCode(spec)
    val thCode = AtelierLogic.kotTarbooshaCode(spec)
    val borderColor = Color(0xFFCBD5E1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.8.dp, NavyObsidian, RoundedCornerShape(12.dp))
    ) {
        // Row 1: Length | Hand Len | Open / Righal | N Neck
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (isConvertedLen) AmberSoft else Color.White)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    if (isConvertedLen) "CUT LEN" else "LENGTH",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isConvertedLen) AmberHighlight else MutedSlate,
                    maxLines = 1
                )
                Text(
                    displayLen.ifBlank { "—" },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (isConvertedLen) Color(0xFF92400E) else NavyObsidian,
                    maxLines = 1
                )
                if (isConvertedLen) {
                    Text(
                        "Orig ${AtelierLogic.formatFraction(measurements.length)}\"",
                        fontSize = 8.sp,
                        color = AmberHighlight,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(borderColor))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("HAND LEN", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate, maxLines = 1)
                Text(
                    AtelierLogic.formatFraction(measurements.sleeve).ifBlank { "—" },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = NavyObsidian,
                    maxLines = 1
                )
            }

            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(borderColor))

            // Open over horizontal divider over Righal
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 6.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("OPEN/RIGHAL", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate, maxLines = 1)
                Text(
                    AtelierLogic.formatFraction(measurements.cuff).ifBlank { "—" },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = NavyObsidian,
                    maxLines = 1
                )
                HorizontalDivider(
                    thickness = 2.dp,
                    color = NavyObsidian,
                    modifier = Modifier.fillMaxWidth(0.75f).padding(vertical = 2.dp)
                )
                Text(
                    AtelierLogic.formatFraction(measurements.armhole).ifBlank { "—" },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = NavyObsidian,
                    maxLines = 1
                )
            }

            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(borderColor))

            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("NECK", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate, maxLines = 1)
                Text(
                    "N ${AtelierLogic.formatFraction(measurements.neck).ifBlank { "—" }}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = NavyObsidian,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }

        HorizontalDivider(thickness = 1.2.dp, color = borderColor)

        // Row 2: Body | Hip | Bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            listOf(
                "BODY" to measurements.chest,
                "HIP" to measurements.hip,
                "BOTTOM" to measurements.bottomFlare
            ).forEachIndexed { idx, (lbl, v) ->
                if (idx > 0) {
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(borderColor))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(lbl, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate, maxLines = 1)
                    Text(
                        AtelierLogic.formatFraction(v).ifBlank { "—" },
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = NavyObsidian,
                        maxLines = 1
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.2.dp, color = borderColor)

        // Row 3: Shorthand Style Code Strip (SADA / PRESS / CHAIN  ·  TH SP / TH SADA)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFBF6EA))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = NavyObsidian
            ) {
                Text(
                    openCode,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            if (thCode.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, BurnishedGold)
                ) {
                    Text(
                        thCode,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = GoldDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    val extras = listOfNotNull(
        measurements.shoulder.takeIf { it.isNotBlank() }?.let { "Sh: ${AtelierLogic.formatFraction(it)}" },
        measurements.neckTotal.takeIf { it.isNotBlank() }?.let { "Neck Tot: ${AtelierLogic.formatFraction(it)}" },
        measurements.seat.takeIf { it.isNotBlank() }?.let { "Seat: ${AtelierLogic.formatFraction(it)}" },
        measurements.bodyFull.takeIf { it.isNotBlank() }?.let { "Body Full: ${AtelierLogic.formatFraction(it)}" }
    )
    if (extras.isNotEmpty()) {
        Text(
            "Extra ref: ${extras.joinToString(" · ")}",
            fontSize = 10.sp,
            color = MutedSlate,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}
