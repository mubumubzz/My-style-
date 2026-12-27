package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class WebhookResult(val ok: Boolean, val message: String)
data class PullStateResult(
    val ok: Boolean,
    val message: String,
    val dbJson: String? = null,
    val updatedAt: String? = null
)

object WebhookService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val jsonType = "text/plain; charset=utf-8".toMediaType()

    suspend fun sendOrders(
        webhookUrl: String,
        event: String,
        orders: List<BespokeOrder>,
        shopName: String,
        dbJson: String? = null,
        branchId: String = "main",
        branchLabel: String = "Main Branch",
        shopAddress: String = "",
        shopPhone: String = "",
        products: List<ProductItem> = emptyList(),
        categories: List<Category> = emptyList()
    ): WebhookResult = withContext(Dispatchers.IO) {
        val url = webhookUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return@withContext WebhookResult(false, "Enter a valid http:// or https:// webhook URL.")
        }
        try {
            val rows = JSONArray()
            for (o in orders) {
                val bal = AtelierLogic.orderBalanceDue(o)
                o.items.forEachIndexed { idx, item ->
                    val s = item.spec
                    val m = item.measurements
                    rows.put(
                        JSONObject().apply {
                            put("branchId", branchId)
                            put("branchLabel", branchLabel)
                            put("invoiceNo", o.invoiceNo)
                            put("pieceIndex", idx + 1)
                            put("createdAt", o.createdAtIso.take(10))
                            put("deliveryDate", o.deliveryDate)
                            put("status", o.status)
                            put("customerName", o.customerName)
                            put("customerPhone", o.customerPhone)
                            put("style", s.style)
                            put("finish", s.finishStyle)
                            put("measurementSystem", s.measurementSystem)
                            put("quantity", s.quantity)
                            put("collarType", s.collarType)
                            put("placketType", s.placketType)
                            put("chestPocket", s.chestPocketModel)
                            put("fabric", s.fabric)
                            put("colorName", s.fabricColorName)
                            put("assignedTailor", s.assignedTailor)
                            put("lineTotal", s.price * s.quantity)
                            put("orderTotal", o.totalAmount)
                            put("advancePaid", o.advancePaid)
                            put("balanceDue", bal)
                            put("length", m.length)
                            put("shoulder", m.shoulder)
                            put("chest", m.chest)
                            put("waist", m.waist)
                            put("hip", m.hip)
                            put("bottom", m.bottomFlare)
                            put("sleeve", m.sleeve)
                            put("armhole", m.armhole)
                            put("elbow", m.elbow)
                            put("cuff", m.cuff)
                            put("neck", m.neck)
                            put("neckTotal", m.neckTotal)
                            put("seat", m.seat)
                            put("bodyFull", m.bodyFull)
                            put("placketLength", m.placketLength)
                            put("notes", s.notes)
                        }
                    )
                }
            }
            val payload = JSONObject().apply {
                put("event", event)
                put("branchId", branchId)
                put("branchLabel", branchLabel)
                put("shopName", shopName)
                put("shopAddress", shopAddress)
                put("shopPhone", shopPhone)
                put("sentAt", nowIso())
                put("orderCount", orders.size)
                put("rows", rows)
                if (products.isNotEmpty() || event == "full_sync") {
                    val catById = categories.associateBy { it.id }
                    val itemRows = JSONArray()
                    for (p in products) {
                        val totalCost = p.costPrice * p.stock
                        val totalSell = p.price * p.stock
                        itemRows.put(
                            JSONObject().apply {
                                put("sku", p.sku)
                                put("barcode", p.barcode)
                                put("name", p.name)
                                put("category", catById[p.categoryId]?.name ?: "Retail")
                                put("kind", p.kind)
                                put("style", p.style.orEmpty())
                                put("fabric", p.fabric.orEmpty())
                                put("costPrice", p.costPrice)
                                put("price", p.price)
                                put("stock", p.stock)
                                put("totalCost", totalCost)
                                put("totalSell", totalSell)
                                put("estProfit", totalSell - totalCost)
                                put("description", p.description)
                            }
                        )
                    }
                    put("itemRows", itemRows)
                }
                if (!dbJson.isNullOrBlank()) {
                    put("dbJson", dbJson)
                }
            }
            val req = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful || resp.code in 200..399) {
                    val msg = when {
                        event == "test_ping" -> "Webhook connected! Ping accepted (${resp.code})."
                        !dbJson.isNullOrBlank() -> "Synced [$branchLabel] backup (${orders.size} orders) to Google Sheet."
                        else -> "Sent ${rows.length()} row(s) [$branchLabel] to Google Sheets webhook."
                    }
                    WebhookResult(true, msg)
                } else {
                    WebhookResult(false, "Webhook returned HTTP ${resp.code}.")
                }
            }
        } catch (e: Exception) {
            WebhookResult(false, "Sync failed: ${e.message ?: "Check URL & connection"}")
        }
    }

    suspend fun pullFullState(
        webhookUrl: String,
        branchId: String = "main"
    ): PullStateResult = withContext(Dispatchers.IO) {
        val url = webhookUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return@withContext PullStateResult(false, "Enter a valid http:// or https:// webhook URL.")
        }
        try {
            val safeBranch = branchId.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "main" }
            val getUrl = if (url.contains("?")) "$url&branchId=$safeBranch" else "$url?branchId=$safeBranch"
            val req = Request.Builder().url(getUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext PullStateResult(false, "Pull failed: HTTP ${resp.code}.")
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext PullStateResult(false, "Empty response from Google Sheet.")
                }
                val obj = JSONObject(body)
                if (!obj.optBoolean("ok", false)) {
                    return@withContext PullStateResult(false, obj.optString("error", "Apps Script returned error."))
                }
                val hasState = obj.optBoolean("hasState", false)
                val dbJson = obj.optString("dbJson", "")
                val updatedAt = obj.optString("updatedAt", "")
                if (!hasState || dbJson.isBlank()) {
                    return@withContext PullStateResult(
                        false,
                        "No cloud backup found yet. Push Full Backup first (and make sure Apps Script is redeployed with the latest code)."
                    )
                }
                PullStateResult(
                    ok = true,
                    message = "Pulled latest backup from Google Sheet${if (updatedAt.isNotBlank()) " ($updatedAt)" else ""}.",
                    dbJson = dbJson,
                    updatedAt = updatedAt
                )
            }
        } catch (e: Exception) {
            PullStateResult(false, "Pull failed: ${e.message ?: "Check URL & internet"}")
        }
    }
}
