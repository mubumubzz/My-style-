package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.OrderStatuses
import com.example.data.todayDateStr
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale

object HtmlExportEngine {

    const val FULL_APP_FILENAME = "MY_STYLE_Atelier_App.html"
    const val ORDERS_REPORT_FILENAME = "MY_STYLE_Orders_Report.html"

    fun esc(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    private fun safeJsonForScript(json: String): String = json
        .replace("</", "<\\/")
        .replace("<", "\\u003c")
        .replace("\u2028", "\\u2028")
        .replace("\u2029", "\\u2029")

    private fun fmt(value: Double, currency: String): String =
        String.format(Locale.US, "%s %,.2f", currency, if (value.isFinite()) value else 0.0)

    private fun writeCacheHtml(context: Context, fileName: String, html: String): File {
        val dir = File(context.cacheDir, "html").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(html, StandardCharsets.UTF_8)
        return file
    }

    fun writeHtmlToUri(context: Context, uri: Uri, html: String): Boolean = try {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(html.toByteArray(StandardCharsets.UTF_8))
            out.flush()
        } != null
    } catch (_: Exception) {
        false
    }

    fun shareHtmlFile(context: Context, fileName: String, html: String, subject: String) {
        try {
            val file = writeCacheHtml(context, fileName, html)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, subject))
        } catch (e: Exception) {
            Toast.makeText(context, "Could not share HTML: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun openHtmlInBrowser(context: Context, fileName: String, html: String) {
        try {
            val file = writeCacheHtml(context, fileName, html)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open HTML with"))
        } catch (e: Exception) {
            Toast.makeText(context, "No HTML viewer available. Use Download or Share.", Toast.LENGTH_LONG).show()
        }
    }

    fun buildOrdersReportHtml(db: AtelierDatabase): String {
        val s = db.settings
        val cur = s.currency
        val activeOrders = db.orders.filter {
            it.status != OrderStatuses.CANCELLED && it.status != OrderStatuses.REFUNDED
        }
        val bespokeRev = activeOrders.sumOf { it.totalAmount }
        val retailRev = db.retailSales.filter { it.status != "Refunded" && it.status != "Cancelled" }.sumOf { it.totalAmount }
        val totalRev = bespokeRev + retailRev
        val bespokePaid = activeOrders.sumOf { it.advancePaid + it.balancePaid }
        val balanceDue = activeOrders.sumOf { AtelierLogic.orderBalanceDue(it) }
        val totalPieces = activeOrders.sumOf { o -> o.items.sumOf { it.spec.quantity.coerceAtLeast(1) } }
        val totalExpenses = db.expenses.sumOf { it.amount }
        val outputVat = activeOrders.sumOf { it.vatAmount } +
            db.retailSales.filter { it.status != "Refunded" && it.status != "Cancelled" }.sumOf { it.vatAmount }
        val inputVat = db.expenses.sumOf { it.vatAmount }
        val netVat = outputVat - inputVat
        val netProfit = totalRev - totalExpenses
        val tailorRows = AtelierLogic.buildMonthlyTailorReport(db.orders, db.tailors, s.tailorPricing)
        val totalWages = tailorRows.sumOf { it.totalWages }

        val orderRowsHtml = db.orders.sortedByDescending { it.createdAtIso }.joinToString("\n") { o ->
            val pieces = o.items.sumOf { it.spec.quantity.coerceAtLeast(1) }
            val styles = o.items.joinToString(", ") {
                "${esc(it.spec.style)} (${it.spec.quantity}pc)"
            }
            val tailors = o.items.map { it.spec.assignedTailor.substringBefore(" (").trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(", ")
                .ifBlank { "Unassigned" }
            val paid = o.advancePaid + o.balancePaid
            val due = AtelierLogic.orderBalanceDue(o)
            val badgeClass = when (o.status) {
                OrderStatuses.DELIVERED -> "b-green"
                OrderStatuses.READY -> "b-gold"
                OrderStatuses.REFUNDED, OrderStatuses.CANCELLED -> "b-red"
                else -> "b-navy"
            }
            val searchKey = "${o.invoiceNo} ${o.customerName} ${o.customerPhone} $tailors ${o.status}".lowercase()
            """
            <tr data-search="${esc(searchKey)}">
              <td class="mono fw">${esc(o.invoiceNo)}${if (o.isUrgent) " <span class='badge b-red'>URGENT</span>" else ""}</td>
              <td>${esc(o.createdAtIso.take(10))}</td>
              <td><div class="fw">${esc(o.customerName)}</div><div class="muted">${esc(o.customerPhone)}</div></td>
              <td>$styles<div class="muted">$pieces pcs · Due ${esc(o.deliveryDate)}</div></td>
              <td>${esc(tailors)}</td>
              <td><span class="badge $badgeClass">${esc(o.status)}</span></td>
              <td class="num fw">${esc(fmt(o.totalAmount, cur))}</td>
              <td class="num green">${esc(fmt(paid, cur))}</td>
              <td class="num ${if (due > 0.01) "red fw" else "muted"}">${esc(fmt(due, cur))}</td>
            </tr>
            """.trimIndent()
        }.ifBlank { "<tr><td colspan='9' class='empty'>No bespoke orders yet.</td></tr>" }

        val retailRowsHtml = db.retailSales.sortedByDescending { it.dateIso }.joinToString("\n") { r ->
            val itemsSummary = r.items.joinToString(", ") { "${esc(it.name)} ×${it.qty}" }
            """
            <tr>
              <td class="mono fw">${esc(r.billNo)}</td>
              <td>${esc(r.dateIso.take(10))}</td>
              <td><div class="fw">${esc(r.customerName)}</div><div class="muted">${esc(r.customerPhone)}</div></td>
              <td>$itemsSummary</td>
              <td>${esc(r.paymentMode)}</td>
              <td><span class="badge ${if (r.status == "Refunded" || r.status == "Cancelled") "b-red" else "b-green"}">${esc(r.status)}</span></td>
              <td class="num fw">${esc(fmt(r.totalAmount, cur))}</td>
              <td class="num muted">${esc(fmt(r.vatAmount, cur))}</td>
            </tr>
            """.trimIndent()
        }.ifBlank { "<tr><td colspan='8' class='empty'>No retail POS sales yet.</td></tr>" }

        val expenseRowsHtml = db.expenses.sortedByDescending { it.dateIso }.joinToString("\n") { e ->
            """
            <tr>
              <td>${esc(e.dateIso.take(10))}</td>
              <td class="fw">${esc(e.title)}</td>
              <td>${esc(e.category)}</td>
              <td>${esc(e.paymentMode)}</td>
              <td>${esc(e.staff)}</td>
              <td class="num fw red">${esc(fmt(e.amount, cur))}</td>
              <td class="num muted">${esc(fmt(e.vatAmount, cur))}</td>
            </tr>
            """.trimIndent()
        }.ifBlank { "<tr><td colspan='7' class='empty'>No expenses recorded yet.</td></tr>" }

        val tailorRowsHtml = tailorRows.joinToString("\n") { t ->
            """
            <tr>
              <td class="fw">${esc(t.tailorName)}</td>
              <td class="num">${t.totalPieces}</td>
              <td class="num">${t.arabicPieces}</td>
              <td class="num">${t.kuwaitiPieces}</td>
              <td class="num">${t.bathCount}</td>
              <td class="num">${t.sadaCount}</td>
              <td class="num">${t.outStitchCount}</td>
              <td class="num">${t.under48Count} / ${t.over48Count}</td>
              <td class="num fw">${esc(fmt(t.totalWages, cur))}</td>
            </tr>
            """.trimIndent()
        }.ifBlank { "<tr><td colspan='9' class='empty'>No tailor jobs assigned yet.</td></tr>" }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>${esc(s.name)} — Orders &amp; Business Report</title>
<style>
  :root{--navy:#0B1426;--gold:#C5A059;--gold-bg:#FBF6EA;--bg:#F1F5F9;--card:#FFFFFF;--border:#E2E8F0;--text:#0F172A;--muted:#64748B;--green:#047857;--red:#B91C1C}
  *{box-sizing:border-box}
  body{margin:0;padding:18px;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;background:var(--bg);color:var(--text);font-size:13px;line-height:1.45}
  .wrap{max-width:1160px;margin:0 auto}
  .hero{background:linear-gradient(135deg,#0B1426,#172542);color:#fff;border-radius:16px;padding:22px 24px;display:flex;justify-content:space-between;align-items:flex-start;gap:16px;flex-wrap:wrap;border-bottom:4px solid var(--gold)}
  .hero h1{margin:0;font-size:22px;letter-spacing:.3px}
  .hero .ar{color:#E6D2A2;font-size:14px;margin-top:2px}
  .hero .meta{font-size:12px;color:#CBD5E1;margin-top:6px}
  .btn-print{background:var(--gold);color:#0B1426;border:none;border-radius:10px;padding:10px 16px;font-weight:700;cursor:pointer;font-size:13px}
  .kpis{display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:12px;margin:16px 0}
  .kpi{background:var(--card);border:1px solid var(--border);border-radius:14px;padding:14px 16px}
  .kpi .lbl{font-size:11px;text-transform:uppercase;color:var(--muted);font-weight:600;letter-spacing:.4px}
  .kpi .val{font-size:19px;font-weight:800;margin-top:4px;color:var(--navy)}
  .kpi .sub{font-size:11px;color:var(--muted);margin-top:2px}
  .card{background:var(--card);border:1px solid var(--border);border-radius:14px;padding:16px;margin-bottom:14px;overflow:hidden}
  .card-head{display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:10px}
  h2{margin:0;font-size:15px;color:var(--navy)}
  input[type=search]{padding:8px 12px;border:1px solid var(--border);border-radius:10px;min-width:220px;font-size:13px}
  .tbl-wrap{overflow-x:auto}
  table{width:100%;border-collapse:collapse;font-size:12px}
  th,td{padding:9px 10px;border-bottom:1px solid var(--border);text-align:left;vertical-align:top}
  th{background:#F8FAFC;color:#475569;font-weight:700;font-size:11px;text-transform:uppercase;letter-spacing:.3px;white-space:nowrap}
  tr:hover td{background:#F8FAFC}
  .num{text-align:right;white-space:nowrap}
  .mono{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;white-space:nowrap}
  .fw{font-weight:700}
  .muted{color:var(--muted);font-size:11px}
  .green{color:var(--green)}
  .red{color:var(--red)}
  .empty{text-align:center;color:var(--muted);padding:18px}
  .badge{display:inline-block;padding:2px 8px;border-radius:999px;font-size:10px;font-weight:700;white-space:nowrap}
  .b-navy{background:#E2E8F0;color:#0B1426}
  .b-gold{background:#FEF3C7;color:#92400E}
  .b-green{background:#D1FAE5;color:#065F46}
  .b-red{background:#FEE2E2;color:#991B1B}
  .foot{text-align:center;color:var(--muted);font-size:11px;margin-top:12px}
  @media print{
    body{background:#fff;padding:0}
    .btn-print,input[type=search]{display:none!important}
    .card,.hero,.kpi{box-shadow:none;break-inside:avoid}
    .hero{-webkit-print-color-adjust:exact;print-color-adjust:exact}
  }
</style>
</head>
<body>
<div class="wrap">
  <div class="hero">
    <div style="display:flex;align-items:center;gap:14px">
      ${if (s.logoBase64.isNotBlank()) "<img src='${esc(s.logoBase64)}' alt='Logo' style='width:56px;height:56px;object-fit:contain;border-radius:12px;background:#fff;padding:4px'>" else ""}
      <div>
        <h1>${esc(s.name)}</h1>
        ${if (s.nameAr.isNotBlank()) "<div class='ar'>${esc(s.nameAr)}</div>" else ""}
        <div class="meta">TRN: ${esc(s.trn)} · ${esc(s.phone)}<br>${esc(s.address)}</div>
      </div>
    </div>
    <div style="text-align:right">
      <div style="font-size:12px;color:#E6D2A2;font-weight:700">ORDERS &amp; BUSINESS REPORT</div>
      <div style="font-size:12px;color:#CBD5E1;margin:4px 0 10px">Generated: ${esc(todayDateStr())}</div>
      <button class="btn-print" onclick="window.print()">Print / Save PDF</button>
    </div>
  </div>

  <div class="kpis">
    <div class="kpi"><div class="lbl">Total Revenue</div><div class="val">${esc(fmt(totalRev, cur))}</div><div class="sub">Bespoke ${esc(fmt(bespokeRev, cur))} + POS ${esc(fmt(retailRev, cur))}</div></div>
    <div class="kpi"><div class="lbl">Collected (Bespoke)</div><div class="val green">${esc(fmt(bespokePaid, cur))}</div><div class="sub">${activeOrders.size} active orders · $totalPieces pcs</div></div>
    <div class="kpi"><div class="lbl">Pending Balance</div><div class="val ${if (balanceDue > 0.01) "red" else ""}">${esc(fmt(balanceDue, cur))}</div><div class="sub">To collect on delivery</div></div>
    <div class="kpi"><div class="lbl">Expenses</div><div class="val red">${esc(fmt(totalExpenses, cur))}</div><div class="sub">${db.expenses.size} entries · Wages ${esc(fmt(totalWages, cur))}</div></div>
    <div class="kpi"><div class="lbl">Net Profit</div><div class="val ${if (netProfit >= 0) "green" else "red"}">${esc(fmt(netProfit, cur))}</div><div class="sub">Revenue minus expenses</div></div>
    <div class="kpi"><div class="lbl">UAE 5% VAT Payable</div><div class="val">${esc(fmt(netVat, cur))}</div><div class="sub">Out ${esc(fmt(outputVat, cur))} − In ${esc(fmt(inputVat, cur))}</div></div>
  </div>

  <div class="card">
    <div class="card-head">
      <h2>Bespoke Kandoora Orders (${db.orders.size})</h2>
      <input type="search" id="orderSearch" placeholder="Search invoice, client, phone, tailor..." oninput="filterOrders(this.value)">
    </div>
    <div class="tbl-wrap">
      <table id="ordersTable">
        <thead><tr><th>Invoice</th><th>Date</th><th>Customer</th><th>Items &amp; Delivery</th><th>Tailor</th><th>Status</th><th class="num">Total</th><th class="num">Paid</th><th class="num">Balance</th></tr></thead>
        <tbody>$orderRowsHtml</tbody>
      </table>
    </div>
  </div>

  <div class="card">
    <div class="card-head"><h2>Tailor Wages Summary (${tailorRows.size})</h2></div>
    <div class="tbl-wrap">
      <table>
        <thead><tr><th>Tailor</th><th class="num">Pcs</th><th class="num">AR</th><th class="num">KW</th><th class="num">Bath</th><th class="num">Sada</th><th class="num">Out St.</th><th class="num">&lt;48 / 48+</th><th class="num">Wages</th></tr></thead>
        <tbody>$tailorRowsHtml</tbody>
      </table>
    </div>
  </div>

  <div class="card">
    <div class="card-head"><h2>Retail POS Sales (${db.retailSales.size})</h2></div>
    <div class="tbl-wrap">
      <table>
        <thead><tr><th>Bill #</th><th>Date</th><th>Customer</th><th>Items</th><th>Mode</th><th>Status</th><th class="num">Total</th><th class="num">VAT (5%)</th></tr></thead>
        <tbody>$retailRowsHtml</tbody>
      </table>
    </div>
  </div>

  <div class="card">
    <div class="card-head"><h2>Expenses &amp; Input VAT (${db.expenses.size})</h2></div>
    <div class="tbl-wrap">
      <table>
        <thead><tr><th>Date</th><th>Title</th><th>Category</th><th>Mode</th><th>Staff</th><th class="num">Amount</th><th class="num">Input VAT</th></tr></thead>
        <tbody>$expenseRowsHtml</tbody>
      </table>
    </div>
  </div>

  <div class="foot">${esc(s.name)} · Exported HTML Report · ${esc(todayDateStr())}</div>
</div>
<script>
function filterOrders(q){
  var v=(q||'').toLowerCase().trim();
  var rows=document.querySelectorAll('#ordersTable tbody tr');
  rows.forEach(function(tr){
    var hay=tr.getAttribute('data-search')||'';
    tr.style.display=(!v||hay.indexOf(v)!==-1)?'':'none';
  });
}
</script>
</body>
</html>
        """.trimIndent()
    }

    fun buildStandaloneAppHtml(context: Context, db: AtelierDatabase, dbJson: String): String {
        val template = try {
            context.assets.open("atelier_app.html").bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            return buildOrdersReportHtml(db)
        }
        val embeddedJson = safeJsonForScript(dbJson)
        val defaultLogoJson = safeJsonForScript("\"" + LogoHelper.defaultIconDataUrl(context) + "\"")
        val safeTitle = esc(db.settings.name)
        return template
            .replace("MY STYLE Gents Garments — Atelier", "$safeTitle — Atelier")
            .replace("/*__SEED_DATA__*/null", embeddedJson)
            .replace("/*__DEFAULT_LOGO__*/null", defaultLogoJson)
    }
}
