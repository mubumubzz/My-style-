package com.example.util

import android.content.Context
import android.content.Intent
import android.provider.ContactsContract
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.CustomerSummary
import com.example.data.ShopSettings
import java.io.File

object ContactsHelper {
    /**
     * Format contact name with the customer's latest bill number so native Android/iOS Caller ID
     * automatically pops up the last bill number on incoming calls without any restricted permissions.
     */
    fun buildContactDisplayName(name: String, lastInvoiceNo: String?): String {
        val cleanName = name.trim().ifBlank { "Customer" }
        val cleanInv = lastInvoiceNo?.trim().orEmpty()
        return if (cleanInv.isNotBlank()) "$cleanName [$cleanInv]" else cleanName
    }

    fun saveCustomerToContacts(
        context: Context,
        name: String,
        phone: String,
        lastInvoiceNo: String?,
        shopName: String,
        note: String = ""
    ) {
        val displayName = buildContactDisplayName(name, lastInvoiceNo)
        val cleanPhone = phone.trim()
        val billPart = lastInvoiceNo?.trim().takeIf { !it.isNullOrBlank() }?.let { "Last Bill: $it" } ?: "Customer"
        val fullNote = listOf(shopName, billPart, note.trim()).filter { it.isNotBlank() }.joinToString(" · ")
        try {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                putExtra(ContactsContract.Intents.Insert.NAME, displayName)
                if (cleanPhone.isNotBlank()) {
                    putExtra(ContactsContract.Intents.Insert.PHONE, cleanPhone)
                    putExtra(ContactsContract.Intents.Insert.PHONE_TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                }
                putExtra(ContactsContract.Intents.Insert.COMPANY, shopName)
                putExtra(ContactsContract.Intents.Insert.JOB_TITLE, billPart)
                putExtra(ContactsContract.Intents.Insert.NOTES, fullNote)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open Contacts app on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildVcardEntry(
        name: String,
        phone: String,
        lastInvoiceNo: String?,
        shopName: String,
        note: String = ""
    ): String {
        val displayName = buildContactDisplayName(name, lastInvoiceNo)
        val esc: (String) -> String = { s ->
            s.replace("\\", "\\\\").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,")
        }
        val billPart = lastInvoiceNo?.trim().takeIf { !it.isNullOrBlank() }?.let { "Last Bill: $it" } ?: "Customer"
        val fullNote = listOf(shopName, billPart, note.trim()).filter { it.isNotBlank() }.joinToString(" | ")
        return buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${esc(displayName)}")
            appendLine("N:${esc(displayName)};;;;")
            if (phone.isNotBlank()) appendLine("TEL;TYPE=CELL:${phone.trim()}")
            if (shopName.isNotBlank()) appendLine("ORG:${esc(shopName)}")
            appendLine("TITLE:${esc(billPart)}")
            appendLine("NOTE:${esc(fullNote)}")
            appendLine("END:VCARD")
        }
    }

    fun exportAllClientsVcard(
        context: Context,
        customers: List<CustomerSummary>,
        settings: ShopSettings
    ): Boolean {
        if (customers.isEmpty()) {
            Toast.makeText(context, "No customers to export yet.", Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val content = customers.joinToString("\n") { c ->
                val lastInv = c.lastOrder?.invoiceNo
                val statusNote = c.lastOrder?.status.orEmpty()
                buildVcardEntry(
                    name = c.name,
                    phone = c.phone,
                    lastInvoiceNo = lastInv,
                    shopName = settings.name,
                    note = listOf(c.vipTier, statusNote).filter { it.isNotBlank() }.joinToString(" · ")
                )
            }
            val dir = File(context.cacheDir, "vcards").apply { mkdirs() }
            val file = File(dir, "MY_STYLE_Contacts_With_Bills.vcf")
            file.writeText(content)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/x-vcard"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${settings.name} Contacts (${customers.size} clients with Last Bill #)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Save / Import Contacts (.vcf)"))
            true
        } catch (_: Exception) {
            Toast.makeText(context, "Failed to export contacts.", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
