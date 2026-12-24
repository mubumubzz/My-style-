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
        val retailRev = db.retailSales.filter { it.status != "Refunded" }.sumOf { it.totalAmount }
        val totalRev = bespokeRev + retailRev
        val bespokePaid = activeOrders.sumOf { it.advancePaid + it.balancePaid }
        val balanceDue = activeOrders.sumOf { AtelierLogic.orderBalanceDue(it) }
        val totalPieces = activeOrders.sumOf { o -> o.items.sumOf { it.spec.quantity.coerceAtLeast(1) } }
        val totalExpenses = db.expenses.sumOf { it.amount }
        val outputVat = activeOrders.sumOf { it.vatAmount } +
            db.retailSales.filter { it.status != "Refunded" }.sumOf { it.vatAmount }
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
              <td><span class="badge ${if (r.status == "Refunded") "b-red" else "b-green"}">${esc(r.status)}</span></td>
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
    <div>
      <h1>${esc(s.name)}</h1>
      ${if (s.nameAr.isNotBlank()) "<div class='ar'>${esc(s.nameAr)}</div>" else ""}
      <div class="meta">TRN: ${esc(s.trn)} · ${esc(s.phone)}<br>${esc(s.address)}</div>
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

    fun buildStandaloneAppHtml(db: AtelierDatabase, dbJson: String): String {
        val shopName = esc(db.settings.name)
        val embeddedJson = safeJsonForScript(dbJson)

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
<meta name="theme-color" content="#0B1426">
<meta name="apple-mobile-web-app-capable" content="yes">
<title>$shopName — Standalone HTML App</title>
<style>
  :root{--navy:#0B1426;--navy2:#162441;--gold:#C5A059;--gold-light:#E8D39E;--bg:#EEF2F7;--card:#FFFFFF;--border:#DCE3EC;--text:#0F172A;--muted:#64748B;--green:#047857;--red:#B91C1C}
  *{box-sizing:border-box}
  body{margin:0;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;background:linear-gradient(160deg,#F5F7FB,#E7EEF7 55%,#F4EFE4);color:var(--text);min-height:100vh;padding-bottom:84px}
  header{background:var(--navy);color:#fff;padding:12px 16px;position:sticky;top:0;z-index:40;display:flex;align-items:center;justify-content:space-between;border-bottom:3px solid var(--gold)}
  header .brand{font-weight:800;font-size:16px;letter-spacing:.3px}
  header .sub{font-size:11px;color:var(--gold-light)}
  main{max-width:1100px;margin:0 auto;padding:14px}
  .card{background:var(--card);border:1px solid var(--border);border-radius:16px;padding:15px;margin-bottom:12px;box-shadow:0 4px 18px rgba(11,20,38,.05)}
  .title{font-size:17px;font-weight:800;color:var(--navy);margin:0 0 4px}
  .muted{color:var(--muted);font-size:12px}
  .grid2{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:10px}
  .grid4{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:10px}
  label{display:block;font-size:11px;font-weight:700;color:#475569;margin:0 0 4px}
  input,select,textarea{width:100%;padding:10px 11px;border:1px solid var(--border);border-radius:10px;font-size:13px;background:#fff;color:var(--text)}
  input:focus,select:focus,textarea:focus{outline:2px solid var(--gold);border-color:var(--gold)}
  .btn{border:none;border-radius:10px;padding:10px 14px;font-weight:700;font-size:13px;cursor:pointer;display:inline-flex;align-items:center;justify-content:center;gap:6px}
  .btn-gold{background:linear-gradient(135deg,#D4B26A,#B88E3E);color:var(--navy)}
  .btn-navy{background:var(--navy);color:#fff}
  .btn-outline{background:#fff;color:var(--navy);border:1px solid var(--border)}
  .btn-red{background:#FEE2E2;color:var(--red)}
  .btn-green{background:#D1FAE5;color:#065F46}
  .btn-sm{padding:6px 10px;font-size:11px;border-radius:8px}
  .row{display:flex;gap:8px;align-items:center;flex-wrap:wrap}
  .between{display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap}
  .badge{display:inline-block;padding:2px 8px;border-radius:999px;font-size:10px;font-weight:700}
  .b-navy{background:#E2E8F0;color:var(--navy)}
  .b-gold{background:#FEF3C7;color:#92400E}
  .b-green{background:#D1FAE5;color:#065F46}
  .b-red{background:#FEE2E2;color:var(--red)}
  .kpi{background:var(--card);border:1px solid var(--border);border-radius:14px;padding:13px}
  .kpi .k{font-size:10px;font-weight:700;color:var(--muted);text-transform:uppercase}
  .kpi .v{font-size:18px;font-weight:800;color:var(--navy);margin-top:3px}
  .tbl-wrap{overflow-x:auto}
  table{width:100%;border-collapse:collapse;font-size:12px}
  th,td{padding:8px;border-bottom:1px solid var(--border);text-align:left;vertical-align:top}
  th{background:#F8FAFC;font-size:11px;text-transform:uppercase;color:#475569;white-space:nowrap}
  .num{text-align:right;white-space:nowrap}
  .mono{font-family:ui-monospace,SFMono-Regular,Menlo,monospace}
  .nav{position:fixed;bottom:8px;left:50%;transform:translateX(-50%);width:min(98%,760px);background:rgba(255,255,255,.94);backdrop-filter:blur(12px);border:1px solid var(--border);border-radius:18px;padding:5px;display:flex;gap:2px;box-shadow:0 8px 28px rgba(11,20,38,.16);z-index:50}
  .nav button{flex:1;border:none;background:transparent;border-radius:12px;padding:8px 3px;font-size:10px;font-weight:700;color:#475569;cursor:pointer;min-height:46px}
  .nav button.active{background:var(--navy);color:var(--gold-light)}
  .toast{position:fixed;top:66px;right:14px;background:var(--navy);color:#fff;padding:10px 14px;border-radius:10px;font-size:12px;font-weight:600;border-left:4px solid var(--gold);box-shadow:0 8px 24px rgba(0,0,0,.22);z-index:100;display:none}
  .modal-bg{position:fixed;inset:0;background:rgba(11,20,38,.58);display:none;align-items:center;justify-content:center;padding:14px;z-index:90}
  .modal{background:#fff;border-radius:16px;padding:18px;max-width:680px;width:100%;max-height:90vh;overflow:auto}
  .slip{border:1px dashed #94A3B8;border-radius:12px;padding:14px;margin-top:8px}
  .hidden{display:none!important}
  .pos-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(160px,1fr));gap:10px}
  .pos-item{border:1px solid var(--border);border-radius:12px;padding:11px;background:#fff;display:flex;flex-direction:column;justify-content:space-between;gap:6px}
  @media print{
    header,.nav,.no-print,.toast{display:none!important}
    body{background:#fff;padding:0}
    .modal-bg{position:static;background:none;display:block!important;padding:0}
    .modal{max-height:none;box-shadow:none;padding:0;max-width:100%}
    #appMain{display:none!important}
  }
</style>
</head>
<body>
<header>
  <div>
    <div class="brand" id="hdrShop">$shopName</div>
    <div class="sub">Offline HTML Atelier · Local Backup + Google Sheets</div>
  </div>
  <div class="row">
    <button class="btn btn-gold btn-sm" onclick="downloadJsonBackup()">Backup</button>
    <button class="btn btn-outline btn-sm" onclick="window.print()">Print</button>
  </div>
</header>
<div class="toast" id="toast"></div>
<main id="appMain"></main>

<nav class="nav">
  <button data-tab="bespoke" class="active" onclick="goTab('bespoke')">Bespoke</button>
  <button data-tab="orders" onclick="goTab('orders')">Orders</button>
  <button data-tab="pos" onclick="goTab('pos')">POS</button>
  <button data-tab="kot" onclick="goTab('kot')">KOT</button>
  <button data-tab="clients" onclick="goTab('clients')">Clients</button>
  <button data-tab="dashboard" onclick="goTab('dashboard')">Reports</button>
  <button data-tab="sheets" onclick="goTab('sheets')">Sheets</button>
</nav>

<div class="modal-bg" id="modalBg" onclick="if(event.target===this)closeModal()">
  <div class="modal" id="modalContent"></div>
</div>

<script id="seedData" type="application/json">$embeddedJson</script>
<script>
(function(){
  var STORAGE_KEY = 'mystyle_standalone_html_db_v1';
  var seed = JSON.parse(document.getElementById('seedData').textContent || '{}');
  var db;
  try {
    var saved = localStorage.getItem(STORAGE_KEY);
    db = saved ? JSON.parse(saved) : seed;
  } catch (e) {
    db = seed;
  }
  db.settings = db.settings || {};
  db.orders = db.orders || [];
  db.retailSales = db.retailSales || [];
  db.products = db.products || [];
  db.tailors = db.tailors || [];
  db.expenses = db.expenses || [];
  var activeTab = 'bespoke';
  var orderFilter = 'ALL';
  var orderSearch = '';
  var kotTailor = 'ALL';
  var cart = [];

  function save() {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(db)); } catch (e) {}
  }
  function esc(v) {
    return String(v == null ? '' : v)
      .replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
      .replace(/"/g,'&quot;').replace(/'/g,'&#39;');
  }
  function cur() { return db.settings.currency || 'AED'; }
  function money(n) {
    var x = Number(n);
    if (!isFinite(x)) x = 0;
    return cur() + ' ' + x.toLocaleString('en-US',{minimumFractionDigits:2,maximumFractionDigits:2});
  }
  function today() { return new Date().toISOString().slice(0,10); }
  function toast(msg) {
    var el = document.getElementById('toast');
    el.textContent = msg; el.style.display = 'block';
    clearTimeout(toast._t);
    toast._t = setTimeout(function(){ el.style.display='none'; }, 2800);
  }
  function orderDue(o) {
    if (o.status === 'Refunded' || o.status === 'Cancelled') return 0;
    return Math.max(0, (Number(o.totalAmount)||0) - (Number(o.advancePaid)||0) - (Number(o.balancePaid)||0));
  }
  function vatOf(gross) {
    var r = Number(db.settings.vatRate) || 0.05;
    return Math.round((gross * r / (1 + r)) * 100) / 100;
  }
  function statusBadge(st) {
    if (st === 'Delivered') return 'b-green';
    if (st === 'Ready for Dispatch') return 'b-gold';
    if (st === 'Refunded' || st === 'Cancelled') return 'b-red';
    return 'b-navy';
  }
  window.goTab = function(t) {
    activeTab = t;
    document.querySelectorAll('.nav button').forEach(function(b){
      b.classList.toggle('active', b.getAttribute('data-tab') === t);
    });
    render();
  };
  window.closeModal = function() {
    document.getElementById('modalBg').style.display = 'none';
  };
  function openModal(html) {
    document.getElementById('modalContent').innerHTML = html;
    document.getElementById('modalBg').style.display = 'flex';
  }

  function buildOrderRowsForWebhook(orders) {
    return orders.map(function(o){
      var item = (o.items && o.items[0]) || { spec:{}, measurements:{} };
      var sp = item.spec || {};
      var m = item.measurements || {};
      var pcs = (o.items||[]).reduce(function(s,it){ return s + (Number((it.spec||{}).quantity)||1); }, 0);
      return {
        invoiceNo: o.invoiceNo,
        date: (o.createdAtIso||'').slice(0,10),
        deliveryDate: o.deliveryDate || '',
        customerName: o.customerName || '',
        phone: o.customerPhone || '',
        style: sp.style || '',
        pieces: pcs,
        tailor: sp.assignedTailor || '',
        length: m.length || '',
        shoulder: m.shoulder || '',
        chest: m.chest || '',
        sleeve: m.sleeve || '',
        neck: m.neck || '',
        total: o.totalAmount || 0,
        paid: (Number(o.advancePaid)||0) + (Number(o.balancePaid)||0),
        balance: orderDue(o),
        status: o.status || 'In Cutting'
      };
    });
  }

  function pushWebhook(event, orders, silent) {
    var url = (db.settings.webhookUrl || '').trim();
    if (!url) { if (!silent) toast('Enter Google Apps Script URL first'); return; }
    var payload = {
      event: event,
      shopName: db.settings.name || 'MY STYLE Gents Garments',
      sentAt: new Date().toISOString(),
      orderCount: orders.length,
      rows: buildOrderRowsForWebhook(orders)
    };
    fetch(url, {
      method: 'POST',
      mode: 'no-cors',
      headers: { 'Content-Type': 'text/plain;charset=utf-8' },
      body: JSON.stringify(payload)
    }).then(function(){
      db.settings.lastWebhookStatus = 'Sent ' + event + ' at ' + new Date().toLocaleTimeString();
      save();
      if (!silent) { toast('Sent to Google Sheet (' + event + ')'); if (activeTab === 'sheets') render(); }
    }).catch(function(err){
      db.settings.lastWebhookStatus = 'Error: ' + err.message;
      save();
      if (!silent) toast('Sync failed: ' + err.message);
    });
  }

  window.downloadJsonBackup = function() {
    var blob = new Blob([JSON.stringify(db, null, 2)], { type: 'application/json' });
    var a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'MY_STYLE_Backup_' + today() + '.json';
    a.click();
    toast('JSON backup downloaded');
  };

  window.exportOrdersCsv = function() {
    var header = ['Invoice','Date','Customer','Phone','Pieces','Total','Paid','Balance','Status'];
    var lines = [header.join(',')];
    db.orders.forEach(function(o){
      var pcs = (o.items||[]).reduce(function(s,it){ return s+(Number((it.spec||{}).quantity)||1); },0);
      var paid = (Number(o.advancePaid)||0)+(Number(o.balancePaid)||0);
      lines.push([o.invoiceNo,(o.createdAtIso||'').slice(0,10),o.customerName,o.customerPhone,pcs,o.totalAmount,paid,orderDue(o),o.status]
        .map(function(v){ return '"'+String(v==null?'':v).replace(/"/g,'""')+'"'; }).join(','));
    });
    var blob = new Blob([lines.join('\n')], { type: 'text/csv' });
    var a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'MY_STYLE_Orders_' + today() + '.csv';
    a.click();
    toast('Orders CSV downloaded');
  };

  function renderBespoke() {
    var nextNo = '#K-' + (db.settings.nextOrderNumber || (1001 + db.orders.length));
    var tailorOpts = db.tailors.map(function(t){ return '<option>'+esc(t.name)+'</option>'; }).join('');
    return '<div class="card">' +
      '<div class="between"><div><div class="title">New Bespoke Order <span style="color:#B88E3E">'+esc(nextNo)+'</span></div><div class="muted">Saves offline &amp; auto-syncs to Google Sheet</div></div></div>' +
      '<form onsubmit="return submitOrder(event)" style="margin-top:12px">' +
      '<div class="grid2">' +
      '<div><label>Customer Name *</label><input id="fName" required placeholder="Client name"></div>' +
      '<div><label>Mobile / WhatsApp *</label><input id="fPhone" required placeholder="050 123 4567"></div>' +
      '<div><label>Delivery Date</label><input id="fDelivery" type="date" value="'+today()+'"></div>' +
      '<div><label>Style</label><select id="fStyle"><option>Emirati (UAE)</option><option>Kuwaiti</option><option>Saudi</option><option>Jallabiya</option><option>Qatari</option><option>Bahraini</option></select></div>' +
      '<div><label>Finish</label><select id="fFinish"><option>Sada (سادة)</option><option>Bath (باث)</option><option>None</option></select></div>' +
      '<div><label>Assigned Tailor</label><select id="fTailor">'+tailorOpts+'</select></div>' +
      '<div><label>Fabric</label><input id="fFabric" value="Japanese Toyobo (Super 100)"></div>' +
      '<div><label>Quantity (PCS)</label><input id="fQty" type="number" min="1" value="1"></div>' +
      '<div><label>Total Price ('+esc(cur())+') *</label><input id="fPrice" type="number" step="0.01" required value="420"></div>' +
      '<div><label>Advance Paid ('+esc(cur())+')</label><input id="fAdv" type="number" step="0.01" value="0"></div>' +
      '</div>' +
      '<div style="margin-top:12px;font-weight:800;font-size:13px;color:var(--navy)">Measurements (inches)</div>' +
      '<div class="grid4" style="margin-top:6px">' +
      '<div><label>Length</label><input id="mLen" placeholder="58"></div>' +
      '<div><label>Shoulder</label><input id="mSh" placeholder="19"></div>' +
      '<div><label>Chest</label><input id="mCh" placeholder="24"></div>' +
      '<div><label>Waist</label><input id="mWa" placeholder="23"></div>' +
      '<div><label>Sleeve</label><input id="mSl" placeholder="25"></div>' +
      '<div><label>Neck</label><input id="mNe" placeholder="16.5"></div>' +
      '<div><label>Cuff</label><input id="mCu" placeholder="9"></div>' +
      '<div><label>Urgent?</label><select id="fUrgent"><option value="0">Normal</option><option value="1">URGENT</option></select></div>' +
      '</div>' +
      '<div style="margin-top:10px"><label>Notes</label><textarea id="fNotes" rows="2" placeholder="Tarboosha, pocket, stitch notes..."></textarea></div>' +
      '<div class="row" style="margin-top:12px"><button type="submit" class="btn btn-gold" style="flex:1">Save Order &amp; Sync</button></div>' +
      '</form></div>';
  }

  window.submitOrder = function(ev) {
    ev.preventDefault();
    var qty = Math.max(1, parseInt(document.getElementById('fQty').value,10)||1);
    var total = Math.max(0, parseFloat(document.getElementById('fPrice').value)||0);
    var adv = Math.max(0, parseFloat(document.getElementById('fAdv').value)||0);
    var invNo = '#K-' + (db.settings.nextOrderNumber || (1001 + db.orders.length));
    db.settings.nextOrderNumber = (db.settings.nextOrderNumber || 1005) + 1;
    var order = {
      id: 'ord-' + Date.now(),
      invoiceNo: invNo,
      customerName: document.getElementById('fName').value.trim(),
      customerPhone: document.getElementById('fPhone').value.trim(),
      staffName: 'Web App',
      createdAtIso: new Date().toISOString(),
      deliveryDate: document.getElementById('fDelivery').value,
      subtotal: total, totalAmount: total, vatAmount: vatOf(total),
      advancePaid: adv, balancePaid: 0,
      status: 'In Cutting',
      isUrgent: document.getElementById('fUrgent').value === '1',
      notes: document.getElementById('fNotes').value.trim(),
      items: [{
        spec: {
          id: 'it-' + Date.now(),
          style: document.getElementById('fStyle').value,
          finishStyle: document.getElementById('fFinish').value,
          assignedTailor: document.getElementById('fTailor').value,
          fabric: document.getElementById('fFabric').value,
          quantity: qty,
          price: qty ? total / qty : total
        },
        measurements: {
          length: document.getElementById('mLen').value.trim(),
          shoulder: document.getElementById('mSh').value.trim(),
          chest: document.getElementById('mCh').value.trim(),
          waist: document.getElementById('mWa').value.trim(),
          sleeve: document.getElementById('mSl').value.trim(),
          neck: document.getElementById('mNe').value.trim(),
          cuff: document.getElementById('mCu').value.trim()
        }
      }]
    };
    db.orders.unshift(order);
    save();
    if (db.settings.autoWebhookBackup && db.settings.webhookUrl) {
      pushWebhook('new_order', [order], true);
    }
    toast('Saved ' + invNo);
    goTab('orders');
    return false;
  };

  function renderOrders() {
    var filters = ['ALL','In Cutting','In Stitching','Ready for Dispatch','Delivered'];
    var list = db.orders.filter(function(o){
      if (orderFilter !== 'ALL' && o.status !== orderFilter) return false;
      if (!orderSearch) return true;
      var hay = (o.invoiceNo+' '+o.customerName+' '+o.customerPhone).toLowerCase();
      return hay.indexOf(orderSearch.toLowerCase()) !== -1;
    });
    var chips = filters.map(function(f){
      return '<button class="btn btn-sm '+(orderFilter===f?'btn-navy':'btn-outline')+'" onclick="setOrderFilter(\''+esc(f)+'\')">'+esc(f)+'</button>';
    }).join('');
    var cards = list.map(function(o){
      var due = orderDue(o);
      var pcs = (o.items||[]).reduce(function(s,it){ return s+(Number((it.spec||{}).quantity)||1); },0);
      var st0 = ((o.items||[])[0]||{}).spec||{};
      return '<div class="card">' +
        '<div class="between"><div><span class="mono" style="font-weight:800">'+esc(o.invoiceNo)+'</span> '+
        '<span class="badge '+statusBadge(o.status)+'">'+esc(o.status)+'</span> '+
        (o.isUrgent?'<span class="badge b-red">URGENT</span>':'')+
        '<div style="font-weight:700;margin-top:4px">'+esc(o.customerName)+' · <span class="muted">'+esc(o.customerPhone)+'</span></div>'+
        '<div class="muted">'+esc(st0.style||'')+' · '+pcs+' pc · Tailor: '+esc(st0.assignedTailor||'—')+' · Due: '+esc(o.deliveryDate||'')+'</div></div>'+
        '<div style="text-align:right"><div style="font-weight:800">'+esc(money(o.totalAmount))+'</div>'+
        '<div class="muted" style="color:'+(due>0.01?'var(--red)':'var(--green)')+'">Bal: '+esc(money(due))+'</div></div></div>'+
        '<div class="row" style="margin-top:10px">'+
        '<button class="btn btn-outline btn-sm" onclick="printOrderSlip(\''+esc(o.id)+'\')">Print Slip</button>'+
        (o.status!=='Ready for Dispatch'&&o.status!=='Delivered'?'<button class="btn btn-gold btn-sm" onclick="setStatus(\''+esc(o.id)+'\',\'Ready for Dispatch\')">Mark Ready</button>':'')+
        (o.status!=='Delivered'?'<button class="btn btn-green btn-sm" onclick="settleOrder(\''+esc(o.id)+'\')">Settle &amp; Deliver</button>':'')+
        '<button class="btn btn-red btn-sm" onclick="deleteOrder(\''+esc(o.id)+'\')">Delete</button>'+
        '</div></div>';
    }).join('') || '<div class="card muted">No matching orders.</div>';
    return '<div class="card"><div class="between"><div class="title">Orders ('+list.length+')</div>'+
      '<input placeholder="Search invoice / client / phone..." value="'+esc(orderSearch)+'" oninput="setOrderSearch(this.value)" style="max-width:260px"></div>'+
      '<div class="row" style="margin-top:10px">'+chips+'</div></div>' + cards;
  }
  window.setOrderFilter = function(f){ orderFilter = f; render(); };
  window.setOrderSearch = function(v){ orderSearch = v; render(); };
  window.setStatus = function(id, st){
    var o = db.orders.find(function(x){ return x.id===id; });
    if (o){ o.status = st; save(); toast(o.invoiceNo + ' → ' + st); render(); }
  };
  window.settleOrder = function(id){
    var o = db.orders.find(function(x){ return x.id===id; });
    if (o){
      o.balancePaid = (Number(o.balancePaid)||0) + orderDue(o);
      o.status = 'Delivered';
      o.deliveredAtIso = new Date().toISOString();
      save(); toast(o.invoiceNo + ' settled & delivered'); render();
    }
  };
  window.deleteOrder = function(id){
    if (!confirm('Delete this order?')) return;
    db.orders = db.orders.filter(function(x){ return x.id!==id; });
    save(); render();
  };
  window.printOrderSlip = function(id){
    var o = db.orders.find(function(x){ return x.id===id; });
    if (!o) return;
    var pcs = (o.items||[]).reduce(function(s,it){ return s+(Number((it.spec||{}).quantity)||1); },0);
    var it = (o.items||[])[0] || { spec:{}, measurements:{} };
    var sp = it.spec||{}, m = it.measurements||{};
    var due = orderDue(o);
    openModal(
      '<div class="between no-print"><strong>3-in-1 Print Slip</strong><div class="row">'+
      '<button class="btn btn-gold btn-sm" onclick="window.print()">Print / PDF</button>'+
      '<button class="btn btn-outline btn-sm" onclick="closeModal()">Close</button></div></div>'+
      '<div class="slip"><div style="font-weight:800;font-size:15px">'+esc(db.settings.name)+'</div>'+
      '<div class="muted">TRN: '+esc(db.settings.trn)+' · '+esc(db.settings.phone)+'</div><hr>'+
      '<div><strong>DELIVERY SLIP</strong> · '+esc(o.invoiceNo)+'</div>'+
      '<div>Name: <strong>'+esc(o.customerName)+'</strong> · '+esc(o.customerPhone)+'</div>'+
      '<div>Pieces: <strong>'+pcs+'</strong> · Due Date: '+esc(o.deliveryDate||'')+'</div>'+
      '<div>Total: '+esc(money(o.totalAmount))+' · Paid: '+esc(money((Number(o.advancePaid)||0)+(Number(o.balancePaid)||0)))+' · <strong>Balance: '+esc(money(due))+'</strong></div></div>'+
      '<div class="slip"><strong>TAILOR KOT</strong> · '+esc(o.invoiceNo)+' · Tailor: <strong>'+esc(sp.assignedTailor||'Unassigned')+'</strong><br>'+
      'Style: '+esc(sp.style||'')+' · Finish: '+esc(sp.finishStyle||'')+' · Fabric: '+esc(sp.fabric||'')+'<br>'+
      'Len: '+esc(m.length||'-')+' | Sh: '+esc(m.shoulder||'-')+' | Ch: '+esc(m.chest||'-')+' | Wa: '+esc(m.waist||'-')+' | Sl: '+esc(m.sleeve||'-')+' | Nk: '+esc(m.neck||'-')+' | Cf: '+esc(m.cuff||'-')+
      (o.notes?'<div style="margin-top:4px">Note: '+esc(o.notes)+'</div>':'')+'</div>'
    );
  };

  function renderPos() {
    var total = cart.reduce(function(s,c){ return s + c.price*c.qty; }, 0);
    var grid = db.products.map(function(p){
      return '<div class="pos-item"><div><div style="font-weight:700;font-size:13px">'+esc(p.name)+'</div><div class="muted">'+esc(p.sku)+' · Stock '+esc(p.stock)+'</div></div>'+
        '<div class="between"><strong>'+esc(money(p.price))+'</strong><button class="btn btn-navy btn-sm" onclick="addCart(\''+esc(p.id)+'\')">+</button></div></div>';
    }).join('');
    var cartHtml = cart.map(function(c,i){
      return '<div class="between" style="padding:4px 0"><span>'+esc(c.name)+' ×'+c.qty+'</span><span>'+esc(money(c.price*c.qty))+' <button class="btn btn-red btn-sm" onclick="remCart('+i+')">×</button></span></div>';
    }).join('') || '<div class="muted">Cart is empty.</div>';
    return '<div class="card"><div class="title">POS Cart</div>'+cartHtml+
      '<div class="between" style="margin-top:8px"><strong>Total: '+esc(money(total))+'</strong>'+
      '<button class="btn btn-gold" onclick="checkoutPos()" '+(cart.length?'':'disabled')+'>Checkout (Cash)</button></div></div>'+
      '<div class="pos-grid">'+grid+'</div>';
  }
  window.addCart = function(id){
    var p = db.products.find(function(x){ return x.id===id; });
    if (!p) return;
    var ex = cart.find(function(x){ return x.id===id; });
    if (ex) ex.qty++; else cart.push({ id:p.id, name:p.name, sku:p.sku, price:Number(p.price)||0, qty:1 });
    render();
  };
  window.remCart = function(i){ cart.splice(i,1); render(); };
  window.checkoutPos = function(){
    if (!cart.length) return;
    var total = cart.reduce(function(s,c){ return s+c.price*c.qty; },0);
    var billNo = '#POS-' + (db.settings.nextRetailBillNumber || (501 + db.retailSales.length));
    db.settings.nextRetailBillNumber = (db.settings.nextRetailBillNumber || 503) + 1;
    db.retailSales.unshift({
      id:'pos-'+Date.now(), billNo:billNo, customerName:'Walk-in Client', customerPhone:'',
      staffName:'Web App', dateIso:new Date().toISOString(), items:cart.slice(),
      subtotal:total, totalAmount:total, vatAmount:vatOf(total), paymentMode:'Cash', status:'Paid'
    });
    cart = []; save(); toast('Sale saved: '+billNo); render();
  };

  function renderKot() {
    var names = ['ALL'].concat(db.tailors.map(function(t){ return t.name; }));
    var chips = names.map(function(n){
      return '<button class="btn btn-sm '+(kotTailor===n?'btn-navy':'btn-outline')+'" onclick="setKotTailor(\''+esc(n)+'\')">'+esc(n)+'</button>';
    }).join('');
    var cards = [];
    db.orders.forEach(function(o){
      if (o.status === 'Delivered' || o.status === 'Cancelled' || o.status === 'Refunded') return;
      (o.items||[]).forEach(function(it){
        var sp = it.spec||{}, m = it.measurements||{};
        if (kotTailor !== 'ALL' && sp.assignedTailor !== kotTailor) return;
        cards.push('<div class="card"><div class="between"><span class="mono" style="font-weight:800">'+esc(o.invoiceNo)+'</span><span class="badge b-gold">'+esc(sp.assignedTailor||'Unassigned')+'</span></div>'+
          '<div style="font-weight:700;margin-top:4px">'+esc(sp.style||'')+' · '+esc(sp.finishStyle||'')+' ('+(sp.quantity||1)+' pc)</div>'+
          '<div class="muted">Fabric: '+esc(sp.fabric||'')+' · Due: '+esc(o.deliveryDate||'')+'</div>'+
          '<div style="margin-top:6px;font-size:12px">Len <b>'+esc(m.length||'-')+'</b> · Sh <b>'+esc(m.shoulder||'-')+'</b> · Ch <b>'+esc(m.chest||'-')+'</b> · Wa <b>'+esc(m.waist||'-')+'</b> · Sl <b>'+esc(m.sleeve||'-')+'</b> · Nk <b>'+esc(m.neck||'-')+'</b></div></div>');
      });
    });
    return '<div class="card"><div class="title">Tailor KOT Workshop</div><div class="row" style="margin-top:8px">'+chips+'</div></div>'+
      (cards.join('') || '<div class="card muted">No open tailor jobs.</div>');
  }
  window.setKotTailor = function(n){ kotTailor = n; render(); };

  function renderClients() {
    var map = {};
    db.orders.forEach(function(o){
      var key = (o.customerPhone||o.customerName||'').replace(/[^0-9+]/g,'') || (o.customerName||'').toLowerCase();
      if (!key) return;
      if (!map[key]) map[key] = { name:o.customerName, phone:o.customerPhone, count:0, spent:0, due:0 };
      map[key].count++;
      if (o.status!=='Cancelled'&&o.status!=='Refunded') map[key].spent += Number(o.totalAmount)||0;
      map[key].due += orderDue(o);
    });
    var list = Object.keys(map).map(function(k){ return map[k]; }).sort(function(a,b){ return b.spent-a.spent; });
    var rows = list.map(function(c){
      var digits = (c.phone||'').replace(/\D/g,'');
      var wa = digits ? 'https://wa.me/'+(digits.charAt(0)==='0'?'971'+digits.slice(1):digits) : '#';
      return '<tr><td><b>'+esc(c.name)+'</b></td><td>'+esc(c.phone)+'</td><td class="num">'+c.count+'</td><td class="num">'+esc(money(c.spent))+'</td><td class="num" style="color:'+(c.due>0.01?'var(--red)':'var(--muted)')+'">'+esc(money(c.due))+'</td><td>'+(digits?'<a class="btn btn-green btn-sm" target="_blank" href="'+esc(wa)+'">WhatsApp</a>':'')+'</td></tr>';
    }).join('') || '<tr><td colspan="6" class="muted">No clients yet.</td></tr>';
    return '<div class="card"><div class="title">Clients CRM ('+list.length+')</div><div class="tbl-wrap" style="margin-top:8px"><table><thead><tr><th>Name</th><th>Phone</th><th class="num">Orders</th><th class="num">Spent</th><th class="num">Balance</th><th>Chat</th></tr></thead><tbody>'+rows+'</tbody></table></div></div>';
  }

  function renderDashboard() {
    var active = db.orders.filter(function(o){ return o.status!=='Cancelled'&&o.status!=='Refunded'; });
    var rev = active.reduce(function(s,o){ return s+(Number(o.totalAmount)||0); },0) + db.retailSales.filter(function(r){ return r.status!=='Refunded'; }).reduce(function(s,r){ return s+(Number(r.totalAmount)||0); },0);
    var bal = active.reduce(function(s,o){ return s+orderDue(o); },0);
    var exp = db.expenses.reduce(function(s,e){ return s+(Number(e.amount)||0); },0);
    var outVat = active.reduce(function(s,o){ return s+(Number(o.vatAmount)||0); },0) + db.retailSales.filter(function(r){ return r.status!=='Refunded'; }).reduce(function(s,r){ return s+(Number(r.vatAmount)||0); },0);
    var inVat = db.expenses.reduce(function(s,e){ return s+(Number(e.vatAmount)||0); },0);
    var expRows = db.expenses.map(function(e){
      return '<tr><td>'+esc((e.dateIso||'').slice(0,10))+'</td><td>'+esc(e.title)+'</td><td>'+esc(e.category)+'</td><td class="num">'+esc(money(e.amount))+'</td><td class="num">'+esc(money(e.vatAmount))+'</td></tr>';
    }).join('') || '<tr><td colspan="5" class="muted">No expenses yet.</td></tr>';
    return '<div class="grid4" style="margin-bottom:12px">'+
      '<div class="kpi"><div class="k">Total Revenue</div><div class="v">'+esc(money(rev))+'</div></div>'+
      '<div class="kpi"><div class="k">Pending Balance</div><div class="v" style="color:var(--red)">'+esc(money(bal))+'</div></div>'+
      '<div class="kpi"><div class="k">Expenses</div><div class="v">'+esc(money(exp))+'</div></div>'+
      '<div class="kpi"><div class="k">Net VAT (5%)</div><div class="v">'+esc(money(outVat-inVat))+'</div></div></div>'+
      '<div class="card"><div class="title">Add Expense</div><form onsubmit="return addExpense(event)" class="row" style="margin-top:8px">'+
      '<input id="eTitle" required placeholder="Expense title" style="flex:2;min-width:140px">'+
      '<input id="eCat" value="Fabric" placeholder="Category" style="flex:1;min-width:100px">'+
      '<input id="eAmt" type="number" step="0.01" required placeholder="Amount" style="flex:1;min-width:90px">'+
      '<button class="btn btn-gold" type="submit">Add</button></form></div>'+
      '<div class="card"><div class="title">Expenses ('+db.expenses.length+')</div><div class="tbl-wrap" style="margin-top:8px"><table><thead><tr><th>Date</th><th>Title</th><th>Category</th><th class="num">Amount</th><th class="num">Input VAT</th></tr></thead><tbody>'+expRows+'</tbody></table></div></div>';
  }
  window.addExpense = function(ev){
    ev.preventDefault();
    var amt = Math.max(0, parseFloat(document.getElementById('eAmt').value)||0);
    db.expenses.unshift({
      id:'exp-'+Date.now(),
      title:document.getElementById('eTitle').value.trim(),
      category:document.getElementById('eCat').value.trim()||'General',
      amount:amt, vatIncluded:true, vatAmount:vatOf(amt), paymentMode:'Cash', dateIso:new Date().toISOString()
    });
    save(); toast('Expense added'); render(); return false;
  };

  function renderSheets() {
    return '<div class="card"><div class="title">Google Sheets Webhook Sync</div>'+
      '<label style="margin-top:10px">Apps Script Web App URL</label>'+
      '<input id="wUrl" value="'+esc(db.settings.webhookUrl||'')+'" placeholder="https://script.google.com/macros/s/.../exec">'+
      '<div class="row" style="margin-top:10px">'+
      '<button class="btn btn-outline" onclick="saveWebhook()">Save URL</button>'+
      '<button class="btn btn-navy" onclick="saveWebhook();testPing()">Test Ping</button>'+
      '<button class="btn btn-gold" onclick="saveWebhook();syncAll()">Sync All ('+db.orders.length+')</button></div>'+
      '<div class="muted" style="margin-top:8px">'+esc(db.settings.lastWebhookStatus||'Ready to sync.')+'</div></div>'+
      '<div class="card"><div class="title">Data Exports</div><div class="row" style="margin-top:8px">'+
      '<button class="btn btn-outline" onclick="exportOrdersCsv()">Export Orders CSV</button>'+
      '<button class="btn btn-outline" onclick="downloadJsonBackup()">Download JSON Backup</button>'+
      '<button class="btn btn-outline" onclick="window.print()">Print Report</button></div></div>';
  }
  window.saveWebhook = function(){
    db.settings.webhookUrl = document.getElementById('wUrl').value.trim();
    save();
  };
  window.testPing = function(){ pushWebhook('ping', [], false); };
  window.syncAll = function(){ pushWebhook('sync_all', db.orders, false); };

  function render() {
    document.getElementById('hdrShop').textContent = db.settings.name || 'MY STYLE Gents Garments';
    var main = document.getElementById('appMain');
    if (activeTab === 'bespoke') main.innerHTML = renderBespoke();
    else if (activeTab === 'orders') main.innerHTML = renderOrders();
    else if (activeTab === 'pos') main.innerHTML = renderPos();
    else if (activeTab === 'kot') main.innerHTML = renderKot();
    else if (activeTab === 'clients') main.innerHTML = renderClients();
    else if (activeTab === 'dashboard') main.innerHTML = renderDashboard();
    else main.innerHTML = renderSheets();
  }
  render();
})();
</script>
</body>
</html>
        """.trimIndent()
    }
}
