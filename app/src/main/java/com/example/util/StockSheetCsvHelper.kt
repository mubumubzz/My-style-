package com.example.util

import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.BranchInfo
import com.example.data.Category
import com.example.data.ProductItem

data class CsvImportResult(
    val updatedProducts: List<ProductItem>,
    val updatedCategories: List<Category>,
    val addedCount: Int,
    val updatedCount: Int,
    val createdCategoriesCount: Int,
    val skippedRows: Int
)

object StockSheetCsvHelper {
    private const val UTF8_BOM = "\uFEFF"

    private val BRANCH_HEADERS = listOf(
        "SKU",
        "Barcode",
        "Name",
        "Category",
        "Kind",
        "Style",
        "Fabric",
        "Cost Price",
        "Sell Price",
        "Stock Qty",
        "Total Cost",
        "Total Sell",
        "Est Profit",
        "Description"
    )

    private val ALL_BRANCH_HEADERS = listOf("Branch ID", "Branch Name") + BRANCH_HEADERS

    private val PALETTE = listOf("#0F172A", "#C5A059", "#1E3A5F", "#15803D", "#7C2D12", "#475569")

    fun exportBranchItemsCsv(
        products: List<ProductItem>,
        categories: List<Category>
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(BRANCH_HEADERS.joinToString(",") { escapeCsv(it) }).append("\r\n")
        val catById = categories.associateBy { it.id }
        for (p in products) {
            val catName = catById[p.categoryId]?.name ?: "Retail"
            sb.append(rowForProduct(p, catName).joinToString(",") { escapeCsv(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun exportAllBranchesItemsCsv(
        branches: List<BranchInfo>,
        dbByBranch: Map<String, AtelierDatabase>
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(ALL_BRANCH_HEADERS.joinToString(",") { escapeCsv(it) }).append("\r\n")
        for (br in branches) {
            val db = dbByBranch[br.id] ?: continue
            val catById = db.categories.associateBy { it.id }
            for (p in db.products) {
                val catName = catById[p.categoryId]?.name ?: "Retail"
                val row = listOf(br.id, br.label) + rowForProduct(p, catName)
                sb.append(row.joinToString(",") { escapeCsv(it) }).append("\r\n")
            }
        }
        return sb.toString()
    }

    fun sampleTemplateCsv(): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(BRANCH_HEADERS.joinToString(",") { escapeCsv(it) }).append("\r\n")
        val sampleRows = listOf(
            listOf(
                "FAB-001", "629100001001", "Toyobo Royal White (3.5m)", "Fabrics",
                "fabric", "Arabic", "Japanese Toyobo", "95", "185", "12", "1140", "2220", "1080",
                "Premium white cotton-touch fabric"
            ),
            listOf(
                "ACC-002", "629100002002", "Emirati Tarboosh Set", "Accessories",
                "retail", "", "", "18", "45", "20", "360", "900", "540",
                "Handcrafted tassel set"
            )
        )
        for (r in sampleRows) {
            sb.append(r.joinToString(",") { escapeCsv(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun parseItemsCsv(
        csvText: String,
        existingProducts: List<ProductItem>,
        existingCategories: List<Category>
    ): CsvImportResult {
        val clean = csvText.removePrefix(UTF8_BOM).trim()
        if (clean.isBlank()) {
            return CsvImportResult(existingProducts, existingCategories, 0, 0, 0, 0)
        }
        val rows = parseCsvRows(clean)
        if (rows.size < 2) {
            return CsvImportResult(existingProducts, existingCategories, 0, 0, 0, 0)
        }
        val headerIndex = mutableMapOf<String, Int>()
        rows.first().forEachIndexed { idx, raw ->
            val key = raw.trim().lowercase().replace(Regex("[^a-z0-9]+"), "")
            if (key.isNotEmpty() && !headerIndex.containsKey(key)) {
                headerIndex[key] = idx
            }
        }
        fun col(row: List<String>, vararg aliases: String): String {
            for (alias in aliases) {
                val idx = headerIndex[alias]
                if (idx != null && idx < row.size) {
                    return row[idx].trim()
                }
            }
            return ""
        }

        val mutableCategories = existingCategories.toMutableList()
        val mutableProducts = existingProducts.toMutableList()
        var addedCount = 0
        var updatedCount = 0
        var createdCatCount = 0
        var skipped = 0

        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.all { it.isBlank() }) continue

            val name = col(row, "name", "itemname", "productname", "item", "product")
            if (name.isBlank()) {
                skipped++
                continue
            }
            val skuRaw = col(row, "sku", "itemcode", "code")
            val barcodeRaw = col(row, "barcode", "ean", "upc")
            val catRaw = col(row, "category", "cat", "group").ifBlank { "Retail" }
            val kindRaw = col(row, "kind", "type").ifBlank { "retail" }.lowercase()
            val styleRaw = col(row, "style").ifBlank { null }
            val fabricRaw = col(row, "fabric").ifBlank { null }
            val cost = col(row, "costprice", "cost", "unitcost", "buyingprice").replace(",", "").toDoubleOrNull() ?: 0.0
            val sell = col(row, "sellprice", "price", "sellingprice", "unitprice", "rate").replace(",", "").toDoubleOrNull() ?: 0.0
            val stock = col(row, "stockqty", "stock", "qty", "quantity", "pcs").replace(",", "").toDoubleOrNull()?.toInt()?.coerceAtLeast(0) ?: 0
            val desc = col(row, "description", "desc", "notes", "note")

            var cat = mutableCategories.find { it.name.equals(catRaw, ignoreCase = true) }
            if (cat == null) {
                cat = Category(
                    id = AtelierLogic.uid("cat"),
                    name = catRaw,
                    colorHex = PALETTE[mutableCategories.size % PALETTE.size]
                )
                mutableCategories.add(cat)
                createdCatCount++
            }

            val existingIdx = mutableProducts.indexOfFirst { p ->
                (skuRaw.isNotBlank() && p.sku.equals(skuRaw, ignoreCase = true)) ||
                    (barcodeRaw.isNotBlank() && p.barcode.equals(barcodeRaw, ignoreCase = true))
            }

            if (existingIdx >= 0) {
                val existing = mutableProducts[existingIdx]
                mutableProducts[existingIdx] = existing.copy(
                    name = name,
                    sku = skuRaw.ifBlank { existing.sku },
                    barcode = barcodeRaw.ifBlank { existing.barcode },
                    categoryId = cat.id,
                    kind = kindRaw.ifBlank { existing.kind },
                    style = styleRaw ?: existing.style,
                    fabric = fabricRaw ?: existing.fabric,
                    costPrice = cost.coerceAtLeast(0.0),
                    price = sell.coerceAtLeast(0.0),
                    stock = stock,
                    description = desc.ifBlank { existing.description }
                    // Preserve existing imageBase64 and imageKey!
                )
                updatedCount++
            } else {
                val finalSku = skuRaw.ifBlank { "SKU-${(100..999).random()}-${i}" }
                val finalBarcode = barcodeRaw.ifBlank { finalSku }
                mutableProducts.add(
                    0,
                    ProductItem(
                        id = AtelierLogic.uid("pr"),
                        sku = finalSku,
                        barcode = finalBarcode,
                        name = name,
                        categoryId = cat.id,
                        kind = kindRaw,
                        style = styleRaw,
                        fabric = fabricRaw,
                        price = sell.coerceAtLeast(0.0),
                        costPrice = cost.coerceAtLeast(0.0),
                        stock = stock,
                        imageKey = "pos_custom",
                        description = desc,
                        imageBase64 = ""
                    )
                )
                addedCount++
            }
        }

        return CsvImportResult(
            updatedProducts = mutableProducts,
            updatedCategories = mutableCategories,
            addedCount = addedCount,
            updatedCount = updatedCount,
            createdCategoriesCount = createdCatCount,
            skippedRows = skipped
        )
    }

    private fun rowForProduct(p: ProductItem, categoryName: String): List<String> {
        val totalCost = p.costPrice * p.stock
        val totalSell = p.price * p.stock
        val estProfit = totalSell - totalCost
        return listOf(
            p.sku,
            p.barcode,
            p.name,
            categoryName,
            p.kind,
            p.style.orEmpty(),
            p.fabric.orEmpty(),
            formatNum(p.costPrice),
            formatNum(p.price),
            p.stock.toString(),
            formatNum(totalCost),
            formatNum(totalSell),
            formatNum(estProfit),
            p.description
        )
    }

    private fun formatNum(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else String.format(java.util.Locale.US, "%.2f", v)

    private fun escapeCsv(raw: String): String {
        val s = raw.replace("\r", " ").replace("\n", " ")
        return if (s.contains(",") || s.contains("\"") || s.contains("\t")) {
            "\"" + s.replace("\"", "\"\"") + "\""
        } else {
            s
        }
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        row.add(field.toString())
                        field.clear()
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        row.add(field.toString())
                        field.clear()
                        rows.add(row)
                        row = mutableListOf()
                    }
                    '\n' -> {
                        row.add(field.toString())
                        field.clear()
                        rows.add(row)
                        row = mutableListOf()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }
}
