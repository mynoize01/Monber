package com.example.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.data.model.CustomerEntity
import com.example.data.network.CollectionReportInfo
import com.example.data.network.SpreadsheetService
import com.example.ui.screens.RealizedCustomerItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DashboardCustomerPdfRequest(
    val title: String,
    val mantriFilterLabel: String,
    val searchQuery: String = "",
    val customers: List<CustomerEntity>,
    val dailyDataMap: Map<String, CustomerEntity> = emptyMap(),
    val collectionReportMap: Map<String, CollectionReportInfo> = emptyMap(),
    val showMasukColumn: Boolean = false
)

data class DashboardRealizedPdfRequest(
    val mantriName: String,
    val filterStatusLabel: String = "Semua",
    val searchQuery: String = "",
    val items: List<RealizedCustomerItem>
)

object DashboardTablePdfExporter {
    // A4 Landscape (72 dpi points) for crisp multi-column tables
    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595
    private const val MARGIN_X = 28f
    private const val MARGIN_TOP = 26f
    private const val MARGIN_BOTTOM = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    private const val COLOR_PRIMARY_DARK = 0xFF003B73.toInt()
    private const val COLOR_PRIMARY_MID = 0xFF004788.toInt()
    private const val COLOR_PRIMARY = 0xFF005FAF.toInt()
    private const val COLOR_TEXT_DARK = 0xFF0F172A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF475569.toInt()
    private const val COLOR_BORDER = 0xFFCBD5E1.toInt()
    private const val COLOR_ROW_ALT = 0xFFF1F5F9.toInt()
    private const val COLOR_TOTAL_BG = 0xFFEFF6FF.toInt()
    private const val COLOR_TOTAL_BORDER = 0xFF93C5FD.toInt()
    private const val COLOR_GREEN = 0xFF166534.toInt()
    private const val COLOR_RED = 0xFFC62828.toInt()

    private const val EXPORT_DIR_NAME = "dashboard_exports"

    private data class ColumnSpec(
        val title: String,
        val widthRatio: Float,
        val align: Paint.Align
    )

    suspend fun generateCustomerTablePdf(
        context: Context,
        request: DashboardCustomerPdfRequest
    ): Result<File> = withContext(Dispatchers.IO) {
        val pdfDocument = PdfDocument()
        try {
            val idLocale = Locale.forLanguageTag("id-ID")
            val numFmt = NumberFormat.getNumberInstance(idLocale).apply {
                maximumFractionDigits = 0
            }
            val dateStr = SimpleDateFormat("dd MMMM yyyy HH:mm", idLocale).format(Date())

            // Columns with Tunggakan explicitly placed between OS Pinjaman and Segmen
            val columns = if (request.showMasukColumn) {
                listOf(
                    ColumnSpec("NO", 0.04f, Paint.Align.CENTER),
                    ColumnSpec("NAMA NASABAH", 0.19f, Paint.Align.LEFT),
                    ColumnSpec("PLAFOND", 0.10f, Paint.Align.RIGHT),
                    ColumnSpec("OS PINJAMAN", 0.10f, Paint.Align.RIGHT),
                    ColumnSpec("TUNGGAKAN", 0.10f, Paint.Align.RIGHT),
                    ColumnSpec("MASUK", 0.10f, Paint.Align.RIGHT),
                    ColumnSpec("SEGMEN", 0.08f, Paint.Align.CENTER),
                    ColumnSpec("KOLEK", 0.05f, Paint.Align.CENTER),
                    ColumnSpec("NPD", 0.05f, Paint.Align.CENTER),
                    ColumnSpec("NAMA MANTRI", 0.19f, Paint.Align.LEFT)
                )
            } else {
                listOf(
                    ColumnSpec("NO", 0.04f, Paint.Align.CENTER),
                    ColumnSpec("NAMA NASABAH", 0.21f, Paint.Align.LEFT),
                    ColumnSpec("PLAFOND", 0.11f, Paint.Align.RIGHT),
                    ColumnSpec("OS PINJAMAN", 0.11f, Paint.Align.RIGHT),
                    ColumnSpec("TUNGGAKAN", 0.11f, Paint.Align.RIGHT),
                    ColumnSpec("SEGMEN", 0.09f, Paint.Align.CENTER),
                    ColumnSpec("KOLEK", 0.06f, Paint.Align.CENTER),
                    ColumnSpec("NPD", 0.06f, Paint.Align.CENTER),
                    ColumnSpec("NAMA MANTRI", 0.21f, Paint.Align.LEFT)
                )
            }
            val colWidths = FloatArray(columns.size) { CONTENT_WIDTH * columns[it].widthRatio }

            val rows = request.customers.map { cust ->
                val tunggakan = resolveEffectiveTunggakan(cust, request.dailyDataMap)
                val masuk = if (request.showMasukColumn && request.collectionReportMap.isNotEmpty()) {
                    val info = SpreadsheetService.findCollectionReportForCustomer(
                        request.collectionReportMap,
                        cust.noRekening
                    )
                    SpreadsheetService.parseNumericActivityToday(info?.activityToday.orEmpty()) ?: 0.0
                } else {
                    0.0
                }
                Triple(cust, tunggakan, masuk)
            }

            val totalPlafond = rows.sumOf { it.first.plafond }
            val totalOs = rows.sumOf { it.first.osPinjaman }
            val totalTunggakan = rows.sumOf { it.second }
            val totalMasuk = rows.sumOf { it.third }

            val rowHeight = 16.5f
            val headerHeight = 20f
            val maxY = PAGE_HEIGHT - MARGIN_BOTTOM - 12f

            var pageNumber = 1
            var page = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas = page.canvas
            var y = MARGIN_TOP

            // Gradient banner on page 1 matching Dashboard header
            val bannerHeight = 60f
            drawGradientBanner(
                canvas = canvas,
                y = y,
                height = bannerHeight,
                title = request.title.uppercase(idLocale),
                subtitleLine1 = "Pilihan Mantri: ${request.mantriFilterLabel}" +
                    (if (request.searchQuery.isNotBlank()) "  •  Pencarian: \"${request.searchQuery.trim()}\"" else "") +
                    "  •  Tanggal Cetak: $dateStr",
                subtitleLine2 = if (request.showMasukColumn) {
                    "Total Debitur: ${rows.size}  |  Total OS: Rp ${numFmt.format(totalOs)}  |  Total Tunggakan: Rp ${numFmt.format(totalTunggakan)}  |  Total Masuk: Rp ${numFmt.format(totalMasuk)}"
                } else {
                    "Total Debitur: ${rows.size}  |  Total OS: Rp ${numFmt.format(totalOs)}  |  Total Tunggakan: Rp ${numFmt.format(totalTunggakan)}"
                }
            )
            y += bannerHeight + 10f

            drawTableHeader(canvas, y, columns, colWidths, headerHeight)
            y += headerHeight

            val cellPaint = makeTextPaint(7.6f, bold = false, color = COLOR_TEXT_DARK)
            val cellBoldPaint = makeTextPaint(7.6f, bold = true, color = COLOR_TEXT_DARK)
            val altBgPaint = Paint().apply { color = COLOR_ROW_ALT }
            val whiteBgPaint = Paint().apply { color = Color.WHITE }
            val borderPaint = Paint().apply {
                color = COLOR_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.5f
            }

            rows.forEachIndexed { idx, (cust, tunggakan, masuk) ->
                if (y + rowHeight > maxY) {
                    drawFooter(canvas, "MonBer • ${request.title}", pageNumber)
                    pdfDocument.finishPage(page)
                    pageNumber++
                    page = pdfDocument.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    )
                    canvas = page.canvas
                    y = MARGIN_TOP
                    drawContinuationHeader(canvas, y, request.title, request.mantriFilterLabel)
                    y += 18f
                    drawTableHeader(canvas, y, columns, colWidths, headerHeight)
                    y += headerHeight
                }

                canvas.drawRect(
                    MARGIN_X,
                    y,
                    PAGE_WIDTH - MARGIN_X,
                    y + rowHeight,
                    if (idx % 2 == 1) altBgPaint else whiteBgPaint
                )

                val cleanMantri = cleanMantriNameForPdf(cust.namaMantri)
                val npdVal = cust.npd.trim().ifBlank { "-" }
                val values = if (request.showMasukColumn) {
                    arrayOf(
                        (idx + 1).toString(),
                        cust.namaNasabah.trim().uppercase(idLocale),
                        numFmt.format(cust.plafond),
                        numFmt.format(cust.osPinjaman),
                        numFmt.format(tunggakan),
                        if (masuk > 0.0) numFmt.format(masuk) else "-",
                        cust.segmen.trim().ifBlank { "-" },
                        cust.kolek.trim().ifBlank { "-" },
                        npdVal,
                        cleanMantri
                    )
                } else {
                    arrayOf(
                        (idx + 1).toString(),
                        cust.namaNasabah.trim().uppercase(idLocale),
                        numFmt.format(cust.plafond),
                        numFmt.format(cust.osPinjaman),
                        numFmt.format(tunggakan),
                        cust.segmen.trim().ifBlank { "-" },
                        cust.kolek.trim().ifBlank { "-" },
                        npdVal,
                        cleanMantri
                    )
                }

                var x = MARGIN_X
                val textY = y + 11.2f
                columns.forEachIndexed { colIdx, spec ->
                    val w = colWidths[colIdx]
                    val paint = when {
                        colIdx == 1 || colIdx == 3 -> cellBoldPaint
                        request.showMasukColumn && colIdx == 5 && masuk > 0.0 -> {
                            cellBoldPaint.apply { color = COLOR_GREEN }
                        }
                        colIdx == 4 && tunggakan > 0.0 -> {
                            cellBoldPaint.apply { color = COLOR_RED }
                        }
                        else -> cellPaint
                    }
                    if (paint === cellPaint) {
                        paint.color = COLOR_TEXT_DARK
                    }
                    val pad = 5f
                    val availableW = (w - pad * 2f).coerceAtLeast(10f)
                    val text = TextUtils.ellipsize(
                        values[colIdx],
                        paint,
                        availableW,
                        TextUtils.TruncateAt.END
                    ).toString()
                    paint.textAlign = spec.align
                    val drawX = when (spec.align) {
                        Paint.Align.LEFT -> x + pad
                        Paint.Align.CENTER -> x + w / 2f
                        Paint.Align.RIGHT -> x + w - pad
                    }
                    canvas.drawText(text, drawX, textY, paint)
                    // Reset color on shared bold paint
                    cellBoldPaint.color = COLOR_TEXT_DARK
                    x += w
                }

                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
                y += rowHeight
            }

            // Total summary row
            if (y + headerHeight > maxY) {
                drawFooter(canvas, "MonBer • ${request.title}", pageNumber)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                y = MARGIN_TOP
                drawContinuationHeader(canvas, y, request.title, request.mantriFilterLabel)
                y += 18f
                drawTableHeader(canvas, y, columns, colWidths, headerHeight)
                y += headerHeight
            }

            canvas.drawRect(
                MARGIN_X,
                y,
                PAGE_WIDTH - MARGIN_X,
                y + headerHeight,
                Paint().apply { color = COLOR_TOTAL_BG }
            )
            val totalPaint = makeTextPaint(7.8f, bold = true, color = COLOR_PRIMARY_DARK)
            val totalTextY = y + 13f
            totalPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(
                "TOTAL (${rows.size} Debitur)",
                MARGIN_X + 6f,
                totalTextY,
                totalPaint
            )

            // Draw numeric totals aligned to their columns
            val colStartX = FloatArray(columns.size)
            var accumX = MARGIN_X
            for (i in columns.indices) {
                colStartX[i] = accumX
                accumX += colWidths[i]
            }
            fun drawTotalAt(colIndex: Int, valueText: String, color: Int = COLOR_PRIMARY_DARK) {
                totalPaint.color = color
                totalPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    valueText,
                    colStartX[colIndex] + colWidths[colIndex] - 5f,
                    totalTextY,
                    totalPaint
                )
            }
            drawTotalAt(2, numFmt.format(totalPlafond))
            drawTotalAt(3, numFmt.format(totalOs))
            drawTotalAt(4, numFmt.format(totalTunggakan), if (totalTunggakan > 0.0) COLOR_RED else COLOR_PRIMARY_DARK)
            if (request.showMasukColumn) {
                drawTotalAt(5, numFmt.format(totalMasuk), COLOR_GREEN)
            }

            canvas.drawRect(
                MARGIN_X,
                y,
                PAGE_WIDTH - MARGIN_X,
                y + headerHeight,
                Paint().apply {
                    color = COLOR_TOTAL_BORDER
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                }
            )

            drawFooter(canvas, "MonBer • ${request.title}", pageNumber)
            pdfDocument.finishPage(page)

            val safeTitle = sanitizeFileSegment(request.title).take(40)
            val safeMantri = sanitizeFileSegment(request.mantriFilterLabel).take(24)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val pdfFile = prepareExportFile(context, "Dashboard_${safeTitle}_${safeMantri}_$stamp.pdf")
            FileOutputStream(pdfFile).use { fos -> pdfDocument.writeTo(fos) }
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdfDocument.close()
        }
    }

    suspend fun generateRealizedTablePdf(
        context: Context,
        request: DashboardRealizedPdfRequest
    ): Result<File> = withContext(Dispatchers.IO) {
        val pdfDocument = PdfDocument()
        try {
            val idLocale = Locale.forLanguageTag("id-ID")
            val numFmt = NumberFormat.getNumberInstance(idLocale).apply {
                maximumFractionDigits = 0
            }
            val dateStr = SimpleDateFormat("dd MMMM yyyy HH:mm", idLocale).format(Date())
            val cleanMantri = cleanMantriNameForPdf(request.mantriName)
            val title = "NASABAH REALISASI - $cleanMantri"

            val columns = listOf(
                ColumnSpec("NO", 0.04f, Paint.Align.CENTER),
                ColumnSpec("NAMA NASABAH", 0.24f, Paint.Align.LEFT),
                ColumnSpec("NO REKENING", 0.14f, Paint.Align.LEFT),
                ColumnSpec("CIF", 0.09f, Paint.Align.CENTER),
                ColumnSpec("TGL REAL", 0.09f, Paint.Align.CENTER),
                ColumnSpec("PLAFOND", 0.11f, Paint.Align.RIGHT),
                ColumnSpec("OS LALU", 0.10f, Paint.Align.RIGHT),
                ColumnSpec("NET DISBURS", 0.11f, Paint.Align.RIGHT),
                ColumnSpec("STATUS", 0.08f, Paint.Align.CENTER)
            )
            val colWidths = FloatArray(columns.size) { CONTENT_WIDTH * columns[it].widthRatio }

            val sumPlafond = request.items.sumOf { it.plafondBaru }
            val sumOsLalu = request.items.sumOf { it.osBlnLalu }
            val sumNetDisburs = request.items.sumOf { it.netDisburs }

            val rowHeight = 16.5f
            val headerHeight = 20f
            val maxY = PAGE_HEIGHT - MARGIN_BOTTOM - 12f

            var pageNumber = 1
            var page = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas = page.canvas
            var y = MARGIN_TOP

            val bannerHeight = 60f
            drawGradientBanner(
                canvas = canvas,
                y = y,
                height = bannerHeight,
                title = title,
                subtitleLine1 = "Status: ${request.filterStatusLabel}" +
                    (if (request.searchQuery.isNotBlank()) "  •  Pencarian: \"${request.searchQuery.trim()}\"" else "") +
                    "  •  Tanggal Cetak: $dateStr",
                subtitleLine2 = "Total Debitur: ${request.items.size}  |  Total Plafond: Rp ${numFmt.format(sumPlafond)}  |  Net Disburs: Rp ${numFmt.format(sumNetDisburs)}"
            )
            y += bannerHeight + 10f

            drawTableHeader(canvas, y, columns, colWidths, headerHeight)
            y += headerHeight

            val cellPaint = makeTextPaint(7.6f, bold = false, color = COLOR_TEXT_DARK)
            val cellBoldPaint = makeTextPaint(7.6f, bold = true, color = COLOR_TEXT_DARK)
            val altBgPaint = Paint().apply { color = COLOR_ROW_ALT }
            val whiteBgPaint = Paint().apply { color = Color.WHITE }
            val borderPaint = Paint().apply {
                color = COLOR_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.5f
            }

            request.items.forEachIndexed { idx, item ->
                if (y + rowHeight > maxY) {
                    drawFooter(canvas, "MonBer • Nasabah Realisasi", pageNumber)
                    pdfDocument.finishPage(page)
                    pageNumber++
                    page = pdfDocument.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    )
                    canvas = page.canvas
                    y = MARGIN_TOP
                    drawContinuationHeader(canvas, y, "Nasabah Realisasi", cleanMantri)
                    y += 18f
                    drawTableHeader(canvas, y, columns, colWidths, headerHeight)
                    y += headerHeight
                }

                canvas.drawRect(
                    MARGIN_X,
                    y,
                    PAGE_WIDTH - MARGIN_X,
                    y + rowHeight,
                    if (idx % 2 == 1) altBgPaint else whiteBgPaint
                )

                val values = arrayOf(
                    (idx + 1).toString(),
                    item.customer.namaNasabah.trim().uppercase(idLocale),
                    item.customer.noRekening.trim(),
                    item.customer.cif.trim(),
                    item.customer.tglReal.trim(),
                    numFmt.format(item.plafondBaru),
                    if (item.osBlnLalu > 0.0) numFmt.format(item.osBlnLalu) else "-",
                    numFmt.format(item.netDisburs),
                    if (item.isNasabahBaru) "Baru" else "Suplesi"
                )

                var x = MARGIN_X
                val textY = y + 11.2f
                columns.forEachIndexed { colIdx, spec ->
                    val w = colWidths[colIdx]
                    val paint = when (colIdx) {
                        1, 5 -> cellBoldPaint.apply { color = COLOR_TEXT_DARK }
                        7 -> cellBoldPaint.apply { color = if (item.netDisburs >= 0.0) COLOR_GREEN else COLOR_RED }
                        8 -> cellBoldPaint.apply { color = if (item.isNasabahBaru) COLOR_GREEN else COLOR_PRIMARY }
                        else -> cellPaint.apply { color = COLOR_TEXT_DARK }
                    }
                    val pad = 5f
                    val availableW = (w - pad * 2f).coerceAtLeast(10f)
                    val text = TextUtils.ellipsize(
                        values[colIdx],
                        paint,
                        availableW,
                        TextUtils.TruncateAt.END
                    ).toString()
                    paint.textAlign = spec.align
                    val drawX = when (spec.align) {
                        Paint.Align.LEFT -> x + pad
                        Paint.Align.CENTER -> x + w / 2f
                        Paint.Align.RIGHT -> x + w - pad
                    }
                    canvas.drawText(text, drawX, textY, paint)
                    x += w
                }
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
                y += rowHeight
            }

            if (y + headerHeight > maxY) {
                drawFooter(canvas, "MonBer • Nasabah Realisasi", pageNumber)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                y = MARGIN_TOP
                drawContinuationHeader(canvas, y, "Nasabah Realisasi", cleanMantri)
                y += 18f
                drawTableHeader(canvas, y, columns, colWidths, headerHeight)
                y += headerHeight
            }

            canvas.drawRect(
                MARGIN_X,
                y,
                PAGE_WIDTH - MARGIN_X,
                y + headerHeight,
                Paint().apply { color = COLOR_TOTAL_BG }
            )
            val totalPaint = makeTextPaint(7.8f, bold = true, color = COLOR_PRIMARY_DARK)
            val totalTextY = y + 13f
            totalPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("TOTAL (${request.items.size} Debitur)", MARGIN_X + 6f, totalTextY, totalPaint)

            val colStartX = FloatArray(columns.size)
            var accumX = MARGIN_X
            for (i in columns.indices) {
                colStartX[i] = accumX
                accumX += colWidths[i]
            }
            totalPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(numFmt.format(sumPlafond), colStartX[5] + colWidths[5] - 5f, totalTextY, totalPaint)
            canvas.drawText(numFmt.format(sumOsLalu), colStartX[6] + colWidths[6] - 5f, totalTextY, totalPaint)
            totalPaint.color = if (sumNetDisburs >= 0.0) COLOR_GREEN else COLOR_RED
            canvas.drawText(numFmt.format(sumNetDisburs), colStartX[7] + colWidths[7] - 5f, totalTextY, totalPaint)

            canvas.drawRect(
                MARGIN_X,
                y,
                PAGE_WIDTH - MARGIN_X,
                y + headerHeight,
                Paint().apply {
                    color = COLOR_TOTAL_BORDER
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                }
            )

            drawFooter(canvas, "MonBer • Nasabah Realisasi", pageNumber)
            pdfDocument.finishPage(page)

            val safeMantri = sanitizeFileSegment(cleanMantri).take(24)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val pdfFile = prepareExportFile(context, "Realisasi_${safeMantri}_$stamp.pdf")
            FileOutputStream(pdfFile).use { fos -> pdfDocument.writeTo(fos) }
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdfDocument.close()
        }
    }

    fun sharePdf(context: Context, pdfFile: File, title: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = ClipData.newRawUri(title, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Export PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveEffectiveTunggakan(
        cust: CustomerEntity,
        dailyDataMap: Map<String, CustomerEntity>
    ): Double {
        val dCust = if (dailyDataMap.isNotEmpty()) {
            dailyDataMap[cust.noRekening.trim()]
                ?: (if (cust.noRekening.isNotBlank()) dailyDataMap[cust.noRekening.filter { it.isDigit() }] else null)
        } else null
        return when {
            dCust != null && dCust.totalTunggakan > 0.0 -> dCust.totalTunggakan
            cust.totalTunggakan > 0.0 -> cust.totalTunggakan
            dCust != null && (dCust.tunggakanPokok + dCust.tunggakanBunga) > 0.0 -> dCust.tunggakanPokok + dCust.tunggakanBunga
            (cust.tunggakanPokok + cust.tunggakanBunga) > 0.0 -> cust.tunggakanPokok + cust.tunggakanBunga
            else -> 0.0
        }
    }

    private fun cleanMantriNameForPdf(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.equals("TANPA NAMA", ignoreCase = true)) return "Blank PN"
        val withoutPn = if (trimmed.contains(" - ")) {
            val parts = trimmed.split(" - ", limit = 2)
            if (parts[0].any { it.isDigit() }) parts[1].trim() else trimmed
        } else {
            trimmed
        }
        return withoutPn.ifBlank { "Blank PN" }
    }

    private fun drawGradientBanner(
        canvas: Canvas,
        y: Float,
        height: Float,
        title: String,
        subtitleLine1: String,
        subtitleLine2: String
    ) {
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                MARGIN_X,
                y,
                MARGIN_X,
                y + height,
                intArrayOf(COLOR_PRIMARY_DARK, COLOR_PRIMARY_MID, COLOR_PRIMARY),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + height),
            12f,
            12f,
            bannerPaint
        )
        val titlePaint = makeTextPaint(13f, bold = true, color = Color.WHITE)
        val subPaint = makeTextPaint(8.2f, bold = false, color = 0xFFE0F2FE.toInt())
        val subBoldPaint = makeTextPaint(8.4f, bold = true, color = Color.WHITE)
        val maxTextW = CONTENT_WIDTH - 28f
        canvas.drawText(
            TextUtils.ellipsize(title, titlePaint, maxTextW, TextUtils.TruncateAt.END).toString(),
            MARGIN_X + 14f,
            y + 21f,
            titlePaint
        )
        canvas.drawText(
            TextUtils.ellipsize(subtitleLine1, subPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
            MARGIN_X + 14f,
            y + 36f,
            subPaint
        )
        canvas.drawText(
            TextUtils.ellipsize(subtitleLine2, subBoldPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
            MARGIN_X + 14f,
            y + 50f,
            subBoldPaint
        )
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        y: Float,
        title: String,
        mantriLabel: String
    ) {
        val paint = makeTextPaint(9f, bold = true, color = COLOR_PRIMARY_DARK)
        canvas.drawText("$title — Mantri: $mantriLabel (lanjutan)", MARGIN_X, y + 12f, paint)
    }

    private fun drawTableHeader(
        canvas: Canvas,
        y: Float,
        columns: List<ColumnSpec>,
        colWidths: FloatArray,
        height: Float
    ) {
        val headerBg = Paint().apply { color = COLOR_PRIMARY }
        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + height, headerBg)
        val headerPaint = makeTextPaint(7.4f, bold = true, color = Color.WHITE)
        var x = MARGIN_X
        val textY = y + 13f
        columns.forEachIndexed { colIdx, spec ->
            val w = colWidths[colIdx]
            headerPaint.textAlign = spec.align
            val drawX = when (spec.align) {
                Paint.Align.LEFT -> x + 5f
                Paint.Align.CENTER -> x + w / 2f
                Paint.Align.RIGHT -> x + w - 5f
            }
            canvas.drawText(spec.title, drawX, textY, headerPaint)
            x += w
        }
    }

    private fun drawFooter(canvas: Canvas, label: String, pageNumber: Int) {
        val footerPaint = makeTextPaint(7.8f, bold = false, color = COLOR_TEXT_MUTED)
        footerPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(label, MARGIN_X, PAGE_HEIGHT - 16f, footerPaint)
        footerPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Halaman $pageNumber", PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 16f, footerPaint)
    }

    private fun prepareExportFile(context: Context, fileName: String): File {
        val outputDir = File(context.cacheDir, EXPORT_DIR_NAME).apply { mkdirs() }
        outputDir.listFiles()?.forEach { oldFile ->
            if (oldFile.isFile && oldFile.extension.equals("pdf", ignoreCase = true)) {
                runCatching { oldFile.delete() }
            }
        }
        return File(outputDir, fileName)
    }

    private fun sanitizeFileSegment(raw: String): String {
        return raw.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Data" }
    }

    private fun makeTextPaint(
        textSize: Float,
        bold: Boolean = false,
        color: Int = COLOR_TEXT_DARK
    ): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            this.color = color
            this.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }
}
