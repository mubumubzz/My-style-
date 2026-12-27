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
    val updatedAt: String? = null,
    val fallbackItems: List<ProductItem> = emptyList()
)
data class CloudBranchListResult(
    val ok: Boolean,
    val message: String,
    val branches: List<BranchInfo> = emptyList()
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
        categories: List<Category> = emptyList(),
        branchWebhookUrl: String = ""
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
                if (branchWebhookUrl.isNotBlank()) {
                    put("branchWebhookUrl", branchWebhookUrl.trim())
                }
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
                val fallbackItems = mutableListOf<ProductItem>()
                val itemsArr = obj.optJSONArray("itemRows")
                if (itemsArr != null) {
                    for (i in 0 until itemsArr.length()) {
                        val itObj = itemsArr.optJSONObject(i) ?: continue
                        val name = itObj.optString("name", "").trim()
                        if (name.isBlank()) continue
                        val sku = itObj.optString("sku", "SKU-${i + 1}").ifBlank { "SKU-${i + 1}" }
                        val barcode = itObj.optString("barcode", sku).ifBlank { sku }
                        fallbackItems.add(
                            ProductItem(
                                id = "sheet_${safeBranch}_$sku",
                                name = name,
                                sku = sku,
                                barcode = barcode,
                                categoryId = "cat_retail",
                                kind = itObj.optString("kind", "retail").ifBlank { "retail" },
                                style = itObj.optString("style", "").takeIf { s -> s.isNotBlank() },
                                fabric = itObj.optString("fabric", "").takeIf { s -> s.isNotBlank() },
                                costPrice = itObj.optDouble("costPrice", 0.0),
                                price = itObj.optDouble("price", 0.0),
                                stock = itObj.optInt("stock", 0),
                                imageKey = "img_kandoora_emirati",
                                description = itObj.optString("description", "")
                            )
                        )
                    }
                }
                if ((!hasState || dbJson.isBlank()) && fallbackItems.isEmpty()) {
                    return@withContext PullStateResult(
                        false,
                        "No cloud backup found yet. Push Full Backup first (and make sure Apps Script is redeployed with the latest code)."
                    )
                }
                PullStateResult(
                    ok = true,
                    message = if (hasState && dbJson.isNotBlank()) {
                        "Pulled latest backup from Google Sheet${if (updatedAt.isNotBlank()) " ($updatedAt)" else ""}."
                    } else {
                        "Recovered ${fallbackItems.size} item(s) from Google Sheet Items tab."
                    },
                    dbJson = dbJson.takeIf { hasState && it.isNotBlank() },
                    updatedAt = updatedAt,
                    fallbackItems = fallbackItems
                )
            }
        } catch (e: Exception) {
            PullStateResult(false, "Pull failed: ${e.message ?: "Check URL & internet"}")
        }
    }

    suspend fun listCloudBranches(webhookUrl: String): CloudBranchListResult = withContext(Dispatchers.IO) {
        val url = webhookUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return@withContext CloudBranchListResult(false, "Enter a valid webhook URL.")
        }
        try {
            val getUrl = if (url.contains("?")) "$url&list=1" else "$url?list=1"
            val req = Request.Builder().url(getUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext CloudBranchListResult(false, "Cloud branch list failed: HTTP ${resp.code}.")
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext CloudBranchListResult(false, "Empty cloud branch list response.")
                }
                val obj = JSONObject(body)
                if (!obj.optBoolean("ok", false)) {
                    return@withContext CloudBranchListResult(false, obj.optString("error", "Apps Script error"))
                }
                val arr = obj.optJSONArray("branches")
                val out = mutableListOf<BranchInfo>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val b = arr.optJSONObject(i) ?: continue
                        val id = b.optString("id", "").trim()
                        if (id.isBlank()) continue
                        out.add(
                            BranchInfo(
                                id = id,
                                label = b.optString("label", id).ifBlank { id },
                                shopName = b.optString("shopName", id).ifBlank { id },
                                address = b.optString("address", ""),
                                phone = b.optString("phone", ""),
                                trn = b.optString("trn", ""),
                                webhookUrl = b.optString("webhookUrl", "").trim().ifBlank { url },
                                createdAtIso = b.optString("updatedAt", nowIso())
                            )
                        )
                    }
                }
                CloudBranchListResult(true, "Found ${out.size} branch(es) in cloud.", out)
            }
        } catch (e: Exception) {
            CloudBranchListResult(false, "Cloud branch list failed: ${e.message ?: "Check connection"}")
        }
    }
}
