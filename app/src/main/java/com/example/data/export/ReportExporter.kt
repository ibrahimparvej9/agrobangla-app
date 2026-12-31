package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Farm
import com.example.data.model.FeedRecord
import com.example.data.model.LedgerEntry
import com.example.data.model.ProductionLog
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object ReportExporter {

    private fun resolvePdfTypeface(context: Context, lang: AppLanguage): Typeface {
        return if (lang == AppLanguage.BN) {
            runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
                ?: Typeface.DEFAULT
        } else {
            Typeface.DEFAULT
        }
    }

    private fun ensureExportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun exportCsv(
        context: Context,
        title: String,
        headers: List<String>,
        rows: List<List<String>>
    ): File {
        val dir = ensureExportDir(context)
        val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val file = File(dir, "${safeName.ifBlank { "agrobangla_report" }}.csv")
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel properly renders Bangla Unicode characters
        sb.append('\uFEFF')
        sb.appendLine(headers.joinToString(",") { csvEscape(it) })
        rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { csvEscape(it) })
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", title)
        return file
    }

    fun exportExcelSpreadsheet(
        context: Context,
        title: String,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>
    ): File {
        val dir = ensureExportDir(context)
        val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val file = File(dir, "${safeName.ifBlank { "agrobangla_report" }}.xls")
        fun xmlEscape(s: String) = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""<Styles><Style ss:ID="Header"><Font ss:Bold="1" ss:Color="#FFFFFF"/><Interior ss:Color="#14532D" ss:Pattern="Solid"/></Style></Styles>""")
        sb.appendLine("""<Worksheet ss:Name="${xmlEscape(sheetName.take(31))}"><Table>""")
        sb.append("<Row>")
        headers.forEach { h ->
            sb.append("""<Cell ss:StyleID="Header"><Data ss:Type="String">${xmlEscape(h)}</Data></Cell>""")
        }
        sb.appendLine("</Row>")
        rows.forEach { row ->
            sb.append("<Row>")
            row.forEach { cell ->
                val isNum = cell.toDoubleOrNull() != null && cell.isNotBlank()
                val type = if (isNum) "Number" else "String"
                sb.append("""<Cell><Data ss:Type="$type">${xmlEscape(cell)}</Data></Cell>""")
            }
            sb.appendLine("</Row>")
        }
        sb.appendLine("</Table></Worksheet></Workbook>")
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "application/vnd.ms-excel", title)
        return file
    }

    fun exportPdfReport(
        context: Context,
        language: AppLanguage,
        title: String,
        farm: Farm?,
        income: Double,
        expense: Double,
        dues: Double,
        ledger: List<LedgerEntry>,
        production: List<ProductionLog>
    ): File {
        val dir = ensureExportDir(context)
        val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val file = File(dir, "${safeName.ifBlank { "agrobangla_report" }}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val isBn = language == AppLanguage.BN
        val pdfTypeface = resolvePdfTypeface(context, language)
        val headerBg = Paint().apply { color = Color.parseColor("#14532D") }
        canvas.drawRect(0f, 0f, 595f, 92f, headerBg)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 21f
            typeface = pdfTypeface
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 11.5f
            typeface = pdfTypeface
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#14532D")
            textSize = 13.5f
            typeface = pdfTypeface
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
            typeface = pdfTypeface
            isAntiAlias = true
        }
        val kpiBg = Paint().apply { color = Color.parseColor("#F1F5F1") }

        canvas.drawText(title, 32f, 44f, titlePaint)
        val subText = if (farm != null) {
            "${farm.name} • ${farm.upazila}, ${farm.district}, ${farm.division} • ${farm.areaLabel}"
        } else {
            if (isBn) "এগ্রোবাংলা সামগ্রিক খামার রিপোর্ট" else "AgroBangla Comprehensive Agro Report"
        }
        canvas.drawText(subText, 32f, 68f, subtitlePaint)

        // KPI Row
        val profit = income - expense
        val kpis = listOf(
            (if (isBn) "মোট আয়" else "Income") to "৳${"%,.0f".format(income)}",
            (if (isBn) "মোট ব্যয়" else "Expense") to "৳${"%,.0f".format(expense)}",
            (if (isBn) "নিট লাভ" else "Net Profit") to "৳${"%,.0f".format(profit)}",
            (if (isBn) "বাকি / পাওনা" else "Credit / Dues") to "৳${"%,.0f".format(dues)}"
        )
        kpis.forEachIndexed { i, (label, value) ->
            val left = 32f + i * 134f
            canvas.drawRoundRect(left, 112f, left + 124f, 162f, 8f, 8f, kpiBg)
            canvas.drawText(label, left + 10f, 131f, bodyPaint)
            canvas.drawText(value, left + 10f, 150f, sectionPaint.apply { textSize = 12f })
        }

        sectionPaint.textSize = 13.5f
        var y = 196f
        canvas.drawText(if (isBn) "লেনদেনের তালিকা (${ledger.size})" else "Ledger Entries (${ledger.size})", 32f, y, sectionPaint)
        y += 18f
        canvas.drawLine(32f, y, 563f, y, Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f })
        y += 16f
        ledger.take(14).forEach { entry ->
            val line = "${entry.date}  |  ${entry.entryType}  |  ${entry.category}  |  ৳${"%,.0f".format(entry.amount)}  |  ${entry.counterparty}"
            canvas.drawText(line.take(86), 32f, y, bodyPaint)
            y += 17f
        }

        y += 16f
        canvas.drawText(if (isBn) "উৎপাদন লগ (${production.size})" else "Production Logs (${production.size})", 32f, y, sectionPaint)
        y += 18f
        canvas.drawLine(32f, y, 563f, y, Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f })
        y += 16f
        production.take(12).forEach { p ->
            val line = "${p.date}  |  ${p.itemType}  |  ${p.quantity} ${p.unit}  |  ৳${"%,.0f".format(p.totalValue)}"
            canvas.drawText(line.take(86), 32f, y, bodyPaint)
            y += 17f
        }

        val footerPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            typeface = pdfTypeface
            isAntiAlias = true
        }
        canvas.drawText(
            if (isBn) "এগ্রোবাংলা কর্তৃক তৈরি • গুগল শিট সিঙ্কড প্ল্যাটফর্ম" else "Generated by AgroBangla • Google Sheets Synced Platform",
            32f, 816f, footerPaint
        )

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        shareFile(context, file, "application/pdf", title)
        return file
    }

    fun exportJsonBackup(context: Context, payload: JSONObject): File {
        val dir = ensureExportDir(context)
        val file = File(dir, "agrobangla_backup.json")
        file.writeText(payload.toString(2), Charsets.UTF_8)
        shareFile(context, file, "application/json", "AgroBangla JSON Backup")
        return file
    }

    fun buildBackupJson(
        farms: List<Farm>,
        ledger: List<LedgerEntry>,
        production: List<ProductionLog>,
        appUrl: String
    ): JSONObject = JSONObject().apply {
        put("app", "AgroBangla")
        put("exportedAt", java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()))
        put("backendUrl", appUrl)
        put("farmsCount", farms.size)
        put("farms", JSONArray().apply {
            farms.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("categoryId", f.categoryId)
                    put("division", f.division)
                    put("district", f.district)
                    put("upazila", f.upazila)
                    put("areaLabel", f.areaLabel)
                })
            }
        })
        put("ledger", JSONArray().apply {
            ledger.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("farmId", l.farmId)
                    put("type", l.entryType)
                    put("category", l.category)
                    put("amount", l.amount)
                    put("date", l.date)
                    put("counterparty", l.counterparty)
                })
            }
        })
        put("production", JSONArray().apply {
            production.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("farmId", p.farmId)
                    put("itemType", p.itemType)
                    put("quantity", p.quantity)
                    put("unit", p.unit)
                    put("totalValue", p.totalValue)
                    put("date", p.date)
                })
            }
        })
    }

    data class MonthlyReportSummary(
        val yearMonth: String, // "yyyy-MM" or "ALL"
        val monthLabel: String,
        val totalIncome: Double,
        val totalExpense: Double,
        val totalDues: Double,
        val netProfit: Double,
        val transactions: List<LedgerEntry>,
        val incomeByCategory: List<Pair<String, Double>>,
        val expenseByCategory: List<Pair<String, Double>>,
        val productionValue: Double,
        val productionCount: Int,
        val feedCost: Double
    )

    private val bnMonths = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val enMonths = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private fun toBnDigits(s: String): String {
        val digits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        return s.map { ch -> if (ch in '0'..'9') digits[ch - '0'] else ch }.joinToString("")
    }

    fun currentYearMonth(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    fun formatMonthLabel(yearMonth: String, lang: AppLanguage): String {
        if (yearMonth == "ALL") {
            return if (lang == AppLanguage.BN) "সকল মাসের হিসাব" else "All Months"
        }
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0) ?: return yearMonth
        val monthIdx = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        return if (lang == AppLanguage.BN) {
            "${bnMonths[monthIdx]} ${toBnDigits(year)}"
        } else {
            "${enMonths[monthIdx]} $year"
        }
    }

    fun availableMonths(
        ledger: List<LedgerEntry>,
        production: List<ProductionLog>,
        feeds: List<FeedRecord>
    ): List<String> {
        val set = linkedSetOf(currentYearMonth())
        ledger.forEach { if (it.date.length >= 7) set.add(it.date.take(7)) }
        production.forEach { if (it.date.length >= 7) set.add(it.date.take(7)) }
        feeds.forEach { if (it.date.length >= 7) set.add(it.date.take(7)) }
        return set.filter { Regex("""^\d{4}-\d{2}$""").matches(it) }.sortedDescending()
    }

    fun computeMonthlySummary(
        yearMonth: String,
        lang: AppLanguage,
        ledger: List<LedgerEntry>,
        production: List<ProductionLog>,
        feeds: List<FeedRecord>
    ): MonthlyReportSummary {
        fun matches(date: String): Boolean = yearMonth == "ALL" || date.startsWith(yearMonth)
        val filteredTx = ledger.filter { matches(it.date) }.sortedByDescending { it.date }
        val filteredProd = production.filter { matches(it.date) }
        val filteredFeeds = feeds.filter { matches(it.date) }

        val income = filteredTx.filter { it.entryType == "Income" }.sumOf { it.amount }
        val expense = filteredTx.filter { it.entryType == "Expense" }.sumOf { it.amount }
        val dues = filteredTx.sumOf {
            if (!it.settled) (if (it.dueAmount > 0.0) it.dueAmount else it.amount) else 0.0
        }
        val incomeByCat = filteredTx
            .filter { it.entryType == "Income" }
            .groupBy { it.category.ifBlank { "Other" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }
        val expenseByCat = filteredTx
            .filter { it.entryType == "Expense" }
            .groupBy { it.category.ifBlank { "Other" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }

        return MonthlyReportSummary(
            yearMonth = yearMonth,
            monthLabel = formatMonthLabel(yearMonth, lang),
            totalIncome = income,
            totalExpense = expense,
            totalDues = dues,
            netProfit = income - expense,
            transactions = filteredTx,
            incomeByCategory = incomeByCat,
            expenseByCategory = expenseByCat,
            productionValue = filteredProd.sumOf { it.totalValue },
            productionCount = filteredProd.size,
            feedCost = filteredFeeds.sumOf { it.totalCost }
        )
    }

    fun exportMonthlyCsv(
        context: Context,
        lang: AppLanguage,
        farm: Farm?,
        summary: MonthlyReportSummary
    ): File {
        val dir = ensureExportDir(context)
        val safeFarm = (farm?.name ?: "agrobangla_farm")
            .lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "farm" }
        val safeMonth = summary.yearMonth.lowercase().replace(Regex("[^a-z0-9-]+"), "_")
        val file = File(dir, "${safeFarm}_monthly_${safeMonth}.csv")
        val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for proper Bangla display in Excel
        sb.appendLine(listOf("AgroBangla Monthly Profit, Loss & Transaction Report", summary.monthLabel).joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf("Farm", farm?.name ?: "All Farms").joinToString(",") { csvEscape(it) })
        if (farm != null) {
            sb.appendLine(listOf("Location", "${farm.upazila}, ${farm.district}, ${farm.division}").joinToString(",") { csvEscape(it) })
            sb.appendLine(listOf("Area / Size", farm.areaLabel).joinToString(",") { csvEscape(it) })
        }
        sb.appendLine(listOf("Exported At", exportedAt).joinToString(",") { csvEscape(it) })
        sb.appendLine()

        // Summary block
        sb.appendLine(listOf("SUMMARY", "AMOUNT (BDT)").joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf(if (lang == AppLanguage.BN) "মোট আয় (Total Income)" else "Total Income", "%.2f".format(Locale.US, summary.totalIncome)).joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf(if (lang == AppLanguage.BN) "মোট ব্যয় (Total Expense)" else "Total Expense", "%.2f".format(Locale.US, summary.totalExpense)).joinToString(",") { csvEscape(it) })
        val netLabel = if (summary.netProfit >= 0) {
            if (lang == AppLanguage.BN) "নিট লাভ (Net Profit)" else "Net Profit"
        } else {
            if (lang == AppLanguage.BN) "নিট ক্ষতি (Net Loss)" else "Net Loss"
        }
        sb.appendLine(listOf(netLabel, "%.2f".format(Locale.US, summary.netProfit)).joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf(if (lang == AppLanguage.BN) "বাকি / পাওনা (Credit/Dues)" else "Credit / Dues", "%.2f".format(Locale.US, summary.totalDues)).joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf(if (lang == AppLanguage.BN) "উৎপাদন মূল্য (Production Value)" else "Production Value", "%.2f".format(Locale.US, summary.productionValue)).joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf(if (lang == AppLanguage.BN) "খাদ্য খরচ (Feed Cost)" else "Feed Cost", "%.2f".format(Locale.US, summary.feedCost)).joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf(if (lang == AppLanguage.BN) "মোট লেনদেন (Transactions)" else "Total Transactions", summary.transactions.size.toString()).joinToString(",") { csvEscape(it) })
        sb.appendLine()

        // Category breakdown
        if (summary.incomeByCategory.isNotEmpty() || summary.expenseByCategory.isNotEmpty()) {
            sb.appendLine(listOf("CATEGORY BREAKDOWN", "TYPE", "AMOUNT (BDT)").joinToString(",") { csvEscape(it) })
            summary.incomeByCategory.forEach { (cat, amt) ->
                sb.appendLine(listOf(cat, "Income", "%.2f".format(Locale.US, amt)).joinToString(",") { csvEscape(it) })
            }
            summary.expenseByCategory.forEach { (cat, amt) ->
                sb.appendLine(listOf(cat, "Expense", "%.2f".format(Locale.US, amt)).joinToString(",") { csvEscape(it) })
            }
            sb.appendLine()
        }

        // Full transaction table
        sb.appendLine(
            listOf("Date", "Type", "Category", "Party / Counterparty", "Amount (BDT)", "Due (BDT)", "Status", "Notes")
                .joinToString(",") { csvEscape(it) }
        )
        summary.transactions.forEach { l ->
            sb.appendLine(
                listOf(
                    l.date,
                    l.entryType,
                    l.category,
                    l.counterparty,
                    "%.2f".format(Locale.US, l.amount),
                    "%.2f".format(Locale.US, l.dueAmount),
                    if (l.settled) "Settled" else "Pending",
                    l.notes
                ).joinToString(",") { csvEscape(it) }
            )
        }

        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "AgroBangla ${summary.monthLabel} Report")
        return file
    }

    fun exportMonthlyPdf(
        context: Context,
        lang: AppLanguage,
        farm: Farm?,
        summary: MonthlyReportSummary
    ): File {
        val dir = ensureExportDir(context)
        val safeFarm = (farm?.name ?: "agrobangla_farm")
            .lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "farm" }
        val safeMonth = summary.yearMonth.lowercase().replace(Regex("[^a-z0-9-]+"), "_")
        val file = File(dir, "${safeFarm}_monthly_${safeMonth}.pdf")
        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        val pageW = 595
        val pageH = 842
        val marginX = 32f
        val contentRight = pageW - marginX
        val contentW = contentRight - marginX

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas

        val isBn = lang == AppLanguage.BN
        val pdfTypeface = resolvePdfTypeface(context, lang)
        val headerBg = Paint().apply { color = Color.parseColor("#0F3D28") }
        val accentStrip = Paint().apply { color = Color.parseColor("#2ECC71") }
        val whiteBold = Paint().apply { color = Color.WHITE; textSize = 18.5f; typeface = pdfTypeface; isFakeBoldText = true; isAntiAlias = true }
        val whiteSub = Paint().apply { color = Color.parseColor("#D1FAE5"); textSize = 10.2f; typeface = pdfTypeface; isAntiAlias = true }
        val sectionTitle = Paint().apply { color = Color.parseColor("#0F3D28"); textSize = 12.2f; typeface = pdfTypeface; isFakeBoldText = true; isAntiAlias = true }
        val labelPaint = Paint().apply { color = Color.parseColor("#475569"); textSize = 9.0f; typeface = pdfTypeface; isAntiAlias = true }
        val valuePaint = Paint().apply { color = Color.parseColor("#0F172A"); textSize = 11.2f; typeface = pdfTypeface; isFakeBoldText = true; isAntiAlias = true }
        val rowText = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 9.0f; typeface = pdfTypeface; isAntiAlias = true }
        val rowBold = Paint().apply { color = Color.parseColor("#0F172A"); textSize = 9.0f; typeface = pdfTypeface; isFakeBoldText = true; isAntiAlias = true }
        val rulePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.8f }
        val footerPaint = Paint().apply { color = Color.parseColor("#64748B"); textSize = 8.4f; typeface = pdfTypeface; isAntiAlias = true }

        fun localizedType(t: String): String = if (!isBn) t else when (t) {
            "Income" -> "আয়"
            "Expense" -> "ব্যয়"
            "Credit" -> "পাওনা"
            "Due" -> "বাকি"
            else -> t
        }

        fun drawFooter(num: Int) {
            canvas.drawLine(marginX, pageH - 42f, contentRight, pageH - 42f, rulePaint)
            val leftFooter = if (isBn) {
                "এগ্রোবাংলা • মাসিক আর্থিক রিপোর্ট • তৈরি: $generatedAt"
            } else {
                "AgroBangla • Monthly Financial Report • Generated $generatedAt"
            }
            canvas.drawText(leftFooter, marginX, pageH - 26f, footerPaint)
            val pageStr = if (isBn) "পৃষ্ঠা ${toBnDigits(num.toString())}" else "Page $num"
            canvas.drawText(pageStr, contentRight - footerPaint.measureText(pageStr), pageH - 26f, footerPaint)
        }

        fun drawContinuationHeader(): Float {
            canvas.drawRect(0f, 0f, pageW.toFloat(), 44f, headerBg)
            canvas.drawRect(0f, 44f, pageW.toFloat(), 47f, accentStrip)
            val contTag = if (isBn) "(চলমান)" else "(cont.)"
            val headTxt = "${farm?.name ?: if (isBn) "এগ্রোবাংলা" else "AgroBangla"} • ${summary.monthLabel} $contTag"
            canvas.drawText(headTxt, marginX, 27f, Paint(whiteSub).apply { color = Color.WHITE; isFakeBoldText = true; textSize = 11.2f })
            return 68f
        }

        fun drawTableHeader(yStart: Float): Float {
            canvas.drawRoundRect(marginX, yStart, contentRight, yStart + 22f, 4f, 4f, headerBg)
            val hp = Paint(whiteSub).apply { color = Color.WHITE; isFakeBoldText = true; textSize = 8.8f }
            canvas.drawText(if (isBn) "তারিখ" else "Date", marginX + 6f, yStart + 14.5f, hp)
            canvas.drawText(if (isBn) "ধরন" else "Type", marginX + 68f, yStart + 14.5f, hp)
            canvas.drawText(if (isBn) "খাত" else "Category", marginX + 122f, yStart + 14.5f, hp)
            canvas.drawText(if (isBn) "পক্ষ/নাম" else "Party", marginX + 225f, yStart + 14.5f, hp)
            canvas.drawText(if (isBn) "অবস্থা" else "Status", marginX + 345f, yStart + 14.5f, hp)
            val amtHeader = if (isBn) "পরিমাণ (৳)" else "Amount (BDT)"
            canvas.drawText(amtHeader, contentRight - 8f - hp.measureText(amtHeader), yStart + 14.5f, hp)
            return yStart + 28f
        }

        fun startNextPage(withTableHeader: Boolean): Float {
            drawFooter(pageNum)
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            val yAfter = drawContinuationHeader()
            return if (withTableHeader) drawTableHeader(yAfter) else yAfter
        }

        // Page 1 Hero Header
        canvas.drawRect(0f, 0f, pageW.toFloat(), 96f, headerBg)
        canvas.drawRect(0f, 96f, pageW.toFloat(), 100f, accentStrip)
        val reportHeading = if (isBn) "এগ্রোবাংলা মাসিক লাভ-ক্ষতি রিপোর্ট" else "AgroBangla Monthly P&L Report"
        canvas.drawText(reportHeading, marginX, 38f, whiteBold)
        val farmLine = if (farm != null) {
            "${farm.name} • ${farm.upazila}, ${farm.district}, ${farm.division} • ${farm.areaLabel}"
        } else {
            if (isBn) "সকল নিবন্ধিত খামার" else "All Registered Farms"
        }
        canvas.drawText(farmLine.take(78), marginX, 60f, whiteSub)
        val periodLine = if (isBn) {
            "সময়কাল: ${summary.monthLabel}   |   মোট লেনদেন: ${toBnDigits(summary.transactions.size.toString())}"
        } else {
            "Period: ${summary.monthLabel}   |   Transactions: ${summary.transactions.size}"
        }
        canvas.drawText(periodLine, marginX, 80f, whiteSub)

        // 4-Card KPI Row
        val isProfit = summary.netProfit >= 0.0
        val kpiGap = 10f
        val kpiW = (contentW - kpiGap * 3) / 4f
        val kpis = listOf(
            Triple(if (isBn) "মোট আয়" else "TOTAL INCOME", "৳${"%,.0f".format(summary.totalIncome)}", "#15803D"),
            Triple(if (isBn) "মোট ব্যয়" else "TOTAL EXPENSE", "৳${"%,.0f".format(summary.totalExpense)}", "#DC2626"),
            Triple(
                if (isProfit) (if (isBn) "নিট লাভ" else "NET PROFIT") else (if (isBn) "নিট ক্ষতি" else "NET LOSS"),
                "${if (!isProfit) "-" else ""}৳${"%,.0f".format(abs(summary.netProfit))}",
                if (isProfit) "#0F766E" else "#B91C1C"
            ),
            Triple(if (isBn) "বাকি / পাওনা" else "CREDIT / DUES", "৳${"%,.0f".format(summary.totalDues)}", "#B45309")
        )
        val kpiTop = 118f
        val kpiBottom = 172f
        kpis.forEachIndexed { idx, (lbl, valStr, accentHex) ->
            val left = marginX + idx * (kpiW + kpiGap)
            canvas.drawRoundRect(left, kpiTop, left + kpiW, kpiBottom, 8f, 8f, Paint().apply { color = Color.parseColor("#F1F5F2") })
            canvas.drawRoundRect(left, kpiTop, left + kpiW, kpiTop + 4f, 4f, 4f, Paint().apply { color = Color.parseColor(accentHex) })
            canvas.drawText(lbl, left + 9f, kpiTop + 21f, labelPaint)
            canvas.drawText(valStr, left + 9f, kpiTop + 42f, Paint(valuePaint).apply { color = Color.parseColor(accentHex); textSize = 11f })
        }

        // Visual Income vs Expense bar + supplementary farm metrics
        var y = 192f
        val totalFlow = (summary.totalIncome + summary.totalExpense).coerceAtLeast(1.0)
        val incRatio = (summary.totalIncome / totalFlow).toFloat().coerceIn(0f, 1f)
        val barW = contentW
        canvas.drawRoundRect(marginX, y, marginX + barW, y + 12f, 6f, 6f, Paint().apply { color = Color.parseColor("#FEE2E2") })
        if (summary.totalIncome > 0) {
            canvas.drawRoundRect(marginX, y, marginX + (barW * incRatio).coerceAtLeast(8f), y + 12f, 6f, 6f, Paint().apply { color = Color.parseColor("#22C55E") })
        }
        y += 28f
        val marginPct = if (summary.totalIncome > 0) (summary.netProfit / summary.totalIncome) * 100.0 else 0.0
        val metaLine = if (isBn) {
            "মার্জিন: ${"%.1f".format(Locale.US, marginPct)}%   •   উৎপাদন মূল্য: ৳${"%,.0f".format(summary.productionValue)} (${toBnDigits(summary.productionCount.toString())} লগ)   •   খাদ্য খরচ: ৳${"%,.0f".format(summary.feedCost)}"
        } else {
            "Margin: ${"%.1f".format(Locale.US, marginPct)}%   •   Production Value: BDT ${"%,.0f".format(summary.productionValue)} (${summary.productionCount} logs)   •   Feed Cost: BDT ${"%,.0f".format(summary.feedCost)}"
        }
        canvas.drawText(metaLine, marginX, y, labelPaint)
        y += 22f

        // Category Breakdown (side-by-side compact columns)
        if (summary.incomeByCategory.isNotEmpty() || summary.expenseByCategory.isNotEmpty()) {
            canvas.drawText(if (isBn) "খাতভিত্তিক সারসংক্ষেপ" else "Category Summary", marginX, y, sectionTitle)
            y += 10f
            canvas.drawLine(marginX, y, contentRight, y, rulePaint)
            y += 14f
            val colW = (contentW - 20f) / 2f
            val maxRows = maxOf(summary.incomeByCategory.take(5).size, summary.expenseByCategory.take(5).size)
            canvas.drawText(if (isBn) "আয়ের খাত" else "Income Categories", marginX, y, Paint(rowBold).apply { color = Color.parseColor("#15803D") })
            canvas.drawText(if (isBn) "ব্যয়ের খাত" else "Expense Categories", marginX + colW + 20f, y, Paint(rowBold).apply { color = Color.parseColor("#B91C1C") })
            y += 14f
            for (i in 0 until maxRows) {
                summary.incomeByCategory.getOrNull(i)?.let { (cat, amt) ->
                    val amtStr = "৳${"%,.0f".format(amt)}"
                    canvas.drawText(cat.take(20), marginX, y, rowText)
                    canvas.drawText(amtStr, marginX + colW - rowBold.measureText(amtStr), y, rowBold)
                }
                summary.expenseByCategory.getOrNull(i)?.let { (cat, amt) ->
                    val x = marginX + colW + 20f
                    val amtStr = "৳${"%,.0f".format(amt)}"
                    canvas.drawText(cat.take(20), x, y, rowText)
                    canvas.drawText(amtStr, contentRight - rowBold.measureText(amtStr), y, rowBold)
                }
                y += 14f
            }
            y += 10f
        }

        // Full Transaction Table
        val ledgerHeading = if (isBn) {
            "লেনদেনের তালিকা (${toBnDigits(summary.transactions.size.toString())})"
        } else {
            "Transaction Ledger (${summary.transactions.size})"
        }
        canvas.drawText(ledgerHeading, marginX, y, sectionTitle)
        y += 10f
        y = drawTableHeader(y)

        if (summary.transactions.isEmpty()) {
            canvas.drawText(
                if (isBn) "এই সময়ে কোনো লেনদেন পাওয়া যায়নি।" else "No transactions recorded for this period.",
                marginX + 6f, y + 10f, labelPaint
            )
        } else {
            val stripePaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
            summary.transactions.forEachIndexed { idx, entry ->
                if (y > pageH - 68f) {
                    y = startNextPage(withTableHeader = true)
                }
                if (idx % 2 == 1) {
                    canvas.drawRect(marginX, y - 11f, contentRight, y + 6f, stripePaint)
                }
                val typeColor = when (entry.entryType) {
                    "Income" -> Color.parseColor("#15803D")
                    "Expense" -> Color.parseColor("#DC2626")
                    else -> Color.parseColor("#B45309")
                }
                canvas.drawText(entry.date.take(10), marginX + 6f, y, rowText)
                canvas.drawText(localizedType(entry.entryType).take(8), marginX + 68f, y, Paint(rowBold).apply { color = typeColor })
                canvas.drawText(entry.category.take(16), marginX + 122f, y, rowText)
                canvas.drawText(entry.counterparty.ifBlank { "-" }.take(18), marginX + 225f, y, rowText)
                val statusStr = if (entry.settled) {
                    if (isBn) "পরিশোধিত" else "Settled"
                } else {
                    if (isBn) "বাকি" else "Pending"
                }
                canvas.drawText(statusStr, marginX + 345f, y, rowText)
                val amtTxt = "${if (entry.entryType == "Expense") "-" else ""}${"%,.0f".format(entry.amount)}"
                canvas.drawText(amtTxt, contentRight - 8f - rowBold.measureText(amtTxt), y, Paint(rowBold).apply { color = typeColor })
                y += 17f
            }
        }

        drawFooter(pageNum)
        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        shareFile(context, file, "application/pdf", "AgroBangla ${summary.monthLabel} Report")
        return file
    }
}
