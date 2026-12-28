package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.ShopSettings
import com.example.ui.components.AtelierCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.shareText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.CrimsonError
import com.example.util.HtmlExportEngine
import com.example.util.tr
import com.example.util.PdfReportType
import com.example.util.PdfReportsEngine

@Composable
fun SheetsScreen(
    db: AtelierDatabase,
    isSyncing: Boolean,
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit,
    onTestWebhook: (String) -> Unit,
    onSyncOrders: (String) -> Unit,
    onPullWebhook: (String) -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var webhookUrl by remember(db.settings.webhookUrl) { mutableStateOf(db.settings.webhookUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
    ) {
        item {
            SectionHeader(
                tr("Google Sheets & Webhook Sync", "مزامنة جوجل شيتس"),
                tr("Push orders & measurements directly to Sheets", "إرسال الطلبات والمقاسات مباشرة إلى جوجل شيتس")
            )
        }

        item {
            AtelierCard {
                Text(tr("Apps Script Webhook URL", "رابط Webhook لجوجل شيتس"), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = webhookUrl,
                    onValueChange = { webhookUrl = it },
                    label = { Text("https://script.google.com/macros/s/.../exec") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-sync all updates", style = MaterialTheme.typography.bodyMedium)
                        Text("Automatically saves orders, POS, settings & logo to Google Sheet", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = db.settings.autoWebhookBackup,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(autoWebhookBackup = enabled, webhookUrl = webhookUrl.trim()) }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onTestWebhook(webhookUrl) },
                        enabled = !isSyncing,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Test Ping")
                    }
                    GoldPrimaryButton(
                        text = if (isSyncing) "Syncing..." else "Push Full Sync",
                        onClick = { onSyncOrders(webhookUrl) },
                        enabled = !isSyncing,
                        modifier = Modifier.weight(1.25f),
                        leadingIcon = {
                            if (isSyncing) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onPullWebhook(webhookUrl) },
                    enabled = !isSyncing,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pull / Restore from Google Sheet (Android ↔ HTML)")
                }
                if (db.settings.lastWebhookStatus.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Last status: ${db.settings.lastWebhookStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            AtelierCard {
                SectionHeader("Export Reports (CSV & A4 PDF)", "Download or print Expenses, VAT, Monthly & Tailor reports")
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.EXPENSES, "ALL") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonError)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Expense PDF")
                    }
                    OutlinedButton(
                        onClick = { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.VAT, "ALL") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonError)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("VAT PDF")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.MONTHLY, "ALL") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonError)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Monthly PDF")
                    }
                    OutlinedButton(
                        onClick = { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.TAILOR, "ALL") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonError)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tailor PDF")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val csv = AtelierLogic.buildOrdersCsv(db.orders, db.settings.currency)
                            shareText(context, "My Style Orders CSV", csv)
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Orders CSV")
                    }
                    OutlinedButton(
                        onClick = {
                            val rows = AtelierLogic.buildMonthlyTailorReport(db.orders, db.tailors, db.settings.tailorPricing)
                            val csv = AtelierLogic.buildTailorReportCsv(rows, "ALL", db.settings.currency)
                            shareText(context, "Tailor Wages CSV", csv)
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tailor CSV")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val html = HtmlExportEngine.buildOrdersReportHtml(db)
                            HtmlExportEngine.shareHtmlFile(
                                context,
                                HtmlExportEngine.ORDERS_REPORT_FILENAME,
                                html,
                                "MY STYLE Orders Report (.html)"
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Orders HTML")
                    }
                    OutlinedButton(
                        onClick = {
                            HtmlExportEngine.openHtmlInBrowser(
                                context,
                                HtmlExportEngine.ORDERS_REPORT_FILENAME,
                                HtmlExportEngine.buildOrdersReportHtml(db)
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview HTML")
                    }
                }
            }
        }

        item {
            AtelierCard {
                SectionHeader(
                    "Google Apps Script Setup",
                    "Paste into Extensions → Apps Script in your Sheet",
                    trailing = {
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(AtelierConstants.APPS_SCRIPT_SNIPPET))
                            onShowToast("Apps Script copied to clipboard!")
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy")
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "1. Open Google Sheet → Extensions → Apps Script\n2. Replace all code in Code.gs with the script below & Save\n3. New URL: Deploy → New deployment → Web app → Execute as: Me → Anyone\n4. Existing URL: Deploy → Manage deployments → Edit → New version → Deploy\n(This enables two-way auto-sync of Orders, POS, Logo & Settings between Android and HTML.)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavyObsidian)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = AtelierConstants.APPS_SCRIPT_SNIPPET,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }
    }
}
