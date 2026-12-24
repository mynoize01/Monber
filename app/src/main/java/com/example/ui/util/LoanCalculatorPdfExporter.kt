package com.example.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.ui.components.AmortizationScheduleResult
import com.example.ui.components.LoanProductOption
import com.example.ui.components.computeInstallmentDateMillis
import com.example.ui.components.formatInstallmentDateFull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LoanSimulationPdfRequest(
    val product: LoanProductOption,
    val customerName: String? = null,
    val accountNumber: String? = null,
    val plafon: Long,
    val annualRateDisplay: String,
    val tenorMonths: Int,
    val realisasiDateMillis: Long,
    val schedule: AmortizationScheduleResult
)

object LoanCalculatorPdfExporter {
    private const val PAGE_WIDTH = 595 // A4 points (72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 32f
    private const val MARGIN_TOP = 32f
    private const val MARGIN_BOTTOM = 42f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    private const val COLOR_PRIMARY = 0xFF005FAF.toInt()
    private const val COLOR_PRIMARY_DARK = 0xFF003B73.toInt()
    private const val COLOR_TEXT_DARK = 0xFF0F172A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF475569.toInt()
    private const val COLOR_BORDER = 0xFFCBD5E1.toInt()
    private const val COLOR_ROW_ALT = 0xFFF8FAFC.toInt()
    private const val COLOR_INFO_BG = 0xFFEFF6FF.toInt()
    private const val COLOR_INFO_BORDER = 0xFFBFDBFE.toInt()

    suspend fun generatePdf(
        context: Context,
        request: LoanSimulationPdfRequest
    ): Result<File> = withContext(Dispatchers.IO) {
        val pdfDocument = PdfDocument()
        try {
            val idLocale = Locale.forLanguageTag("id-ID")
            val rupiahFormatter = NumberFormat.getNumberInstance(idLocale).apply {
                maximumFractionDigits = 0
            }
            val dateStr = SimpleDateFormat("dd MMMM yyyy", idLocale).format(Date())

            val colWidths = floatArrayOf(
                CONTENT_WIDTH * 0.07f, // No
                CONTENT_WIDTH * 0.17f, // Bulan (tanggal jatuh tempo)
                CONTENT_WIDTH * 0.19f, // Angsuran
                CONTENT_WIDTH * 0.19f, // Pokok
                CONTENT_WIDTH * 0.17f, // Bunga
                CONTENT_WIDTH * 0.21f  // Sisa Pokok
            )
            val rowHeight = 18f
            val tableHeaderHeight = 22f
            val footerReserve = MARGIN_BOTTOM + 16f
            val maxY = PAGE_HEIGHT - footerReserve

            var pageNumber = 1
            var page = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas = page.canvas
            var y = MARGIN_TOP

            // First page header banner
            val bannerHeight = 62f
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_PRIMARY }
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + bannerHeight),
                10f,
                10f,
                bannerPaint
            )
            val titlePaint = makePaint(15f, bold = true, color = Color.WHITE)
            val subPaint = makePaint(9.5f, bold = false, color = 0xFFE0F2FE.toInt())
            canvas.drawText("SIMULASI ANGSURAN PINJAMAN", MARGIN_X + 16f, y + 26f, titlePaint)
            canvas.drawText("Tanggal Cetak: $dateStr", MARGIN_X + 16f, y + 45f, subPaint)
            y += bannerHeight + 14f

            // Summary info box
            val infoLines = mutableListOf<Pair<String, String>>()
            infoLines.add("Produk Pinjaman" to request.product.label)
            if (!request.customerName.isNullOrBlank()) {
                val labelName = if (!request.accountNumber.isNullOrBlank()) {
                    "${request.customerName} (${request.accountNumber})"
                } else {
                    request.customerName
                }
                infoLines.add("Nama Nasabah" to labelName)
            }
            infoLines.add("Tanggal Realisasi" to formatInstallmentDateFull(request.realisasiDateMillis))
            infoLines.add("Plafon Pengajuan" to "Rp ${rupiahFormatter.format(request.plafon)}")
            infoLines.add("Bunga" to "${request.annualRateDisplay}% / tahun")
            infoLines.add("Tenor" to "${request.tenorMonths} bulan")
            infoLines.add("Jumlah Angsuran / Bulan" to "Rp ${rupiahFormatter.format(request.schedule.monthlyInstallment)} / bln")
            infoLines.add("Total Angsuran" to "Rp ${rupiahFormatter.format(request.schedule.totalPayment)}")
            infoLines.add("Total Bunga" to "Rp ${rupiahFormatter.format(request.schedule.totalInterest)}")

            val infoLineHeight = 16f
            val infoBoxHeight = (infoLines.size * infoLineHeight) + 20f
            val infoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_INFO_BG }
            val infoBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INFO_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val infoRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + infoBoxHeight)
            canvas.drawRoundRect(infoRect, 8f, 8f, infoBgPaint)
            canvas.drawRoundRect(infoRect, 8f, 8f, infoBorderPaint)

            val labelPaint = makePaint(9.5f, bold = false, color = COLOR_TEXT_MUTED)
            val valPaint = makePaint(9.5f, bold = true, color = COLOR_PRIMARY_DARK)
            val highlightValPaint = makePaint(10.5f, bold = true, color = COLOR_PRIMARY)
            var infoY = y + 20f
            for ((label, value) in infoLines) {
                val isHighlight = label == "Jumlah Angsuran / Bulan"
                canvas.drawText(label, MARGIN_X + 14f, infoY, labelPaint)
                canvas.drawText(":", MARGIN_X + 150f, infoY, labelPaint)
                canvas.drawText(
                    value,
                    MARGIN_X + 160f,
                    infoY,
                    if (isHighlight) highlightValPaint else valPaint
                )
                infoY += infoLineHeight
            }
            y += infoBoxHeight + 16f

            // Table section title
            val sectionTitlePaint = makePaint(11f, bold = true, color = COLOR_PRIMARY_DARK)
            canvas.drawText("Tabel Angsuran", MARGIN_X, y, sectionTitlePaint)
            y += 8f

            // Helper to start continuation page when needed
            val startNewPage: () -> Unit = {
                drawFooter(canvas, pageNumber)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                y = MARGIN_TOP
                val contPaint = makePaint(9.5f, bold = true, color = COLOR_PRIMARY_DARK)
                canvas.drawText(
                    "Tabel Angsuran (Lanjutan) - ${request.product.label}",
                    MARGIN_X,
                    y + 10f,
                    contPaint
                )
                y += 18f
                drawTableHeader(canvas, y, colWidths, tableHeaderHeight)
                y += tableHeaderHeight
            }

            drawTableHeader(canvas, y, colWidths, tableHeaderHeight)
            y += tableHeaderHeight

            val cellPaint = makePaint(8.5f, bold = false, color = COLOR_TEXT_DARK)
            val cellBoldPaint = makePaint(8.5f, bold = true, color = COLOR_TEXT_DARK)
            val rowAltPaint = Paint().apply { color = COLOR_ROW_ALT }
            val linePaint = Paint().apply {
                color = COLOR_BORDER
                strokeWidth = 0.5f
            }

            request.schedule.rows.forEachIndexed { index, row ->
                if (y + rowHeight > maxY) {
                    startNewPage()
                }

                if (index % 2 == 1) {
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, rowAltPaint)
                }

                val installmentDateStr = formatInstallmentDateFull(
                    computeInstallmentDateMillis(request.realisasiDateMillis, row.month)
                )
                val values = arrayOf(
                    row.month.toString(),
                    installmentDateStr,
                    rupiahFormatter.format(row.installment),
                    rupiahFormatter.format(row.principal),
                    rupiahFormatter.format(row.interest),
                    rupiahFormatter.format(row.remainingBalance)
                )
                var x = MARGIN_X
                val textY = y + 12.5f
                values.forEachIndexed { colIdx, text ->
                    val paint = if (colIdx == 0 || colIdx == 2) cellBoldPaint else cellPaint
                    paint.textAlign = when (colIdx) {
                        0, 1 -> Paint.Align.CENTER
                        else -> Paint.Align.RIGHT
                    }
                    val drawX = when (colIdx) {
                        0, 1 -> x + colWidths[colIdx] / 2f
                        else -> x + colWidths[colIdx] - 8f
                    }
                    canvas.drawText(text, drawX, textY, paint)
                    x += colWidths[colIdx]
                }

                // Borders
                canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, linePaint)
                canvas.drawLine(MARGIN_X, y, MARGIN_X, y + rowHeight, linePaint)
                canvas.drawLine(PAGE_WIDTH - MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, linePaint)
                y += rowHeight
            }

            // Total footer row (merging No + Bulan for "Total")
            if (y + rowHeight + 4f > maxY) {
                startNewPage()
            }
            val totalBgPaint = Paint().apply { color = COLOR_INFO_BG }
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + tableHeaderHeight, totalBgPaint)
            val totalPaint = makePaint(8.8f, bold = true, color = COLOR_PRIMARY_DARK)
            val mergedLabelWidth = colWidths[0] + colWidths[1]
            val totalTextY = y + 14.5f

            totalPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Total", MARGIN_X + mergedLabelWidth / 2f, totalTextY, totalPaint)

            val totalValues = arrayOf(
                rupiahFormatter.format(request.schedule.totalPayment),
                rupiahFormatter.format(request.schedule.totalPrincipal),
                rupiahFormatter.format(request.schedule.totalInterest),
                "0"
            )
            var tx = MARGIN_X + mergedLabelWidth
            totalValues.forEachIndexed { idx, text ->
                val colWidth = colWidths[idx + 2]
                totalPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(text, tx + colWidth - 8f, totalTextY, totalPaint)
                tx += colWidth
            }
            canvas.drawRect(
                MARGIN_X,
                y,
                PAGE_WIDTH - MARGIN_X,
                y + tableHeaderHeight,
                Paint().apply {
                    color = COLOR_INFO_BORDER
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                }
            )

            drawFooter(canvas, pageNumber)
            pdfDocument.finishPage(page)

            val outputDir = File(context.cacheDir, "loan_simulations").apply { mkdirs() }
            outputDir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.extension.equals("pdf", ignoreCase = true)) {
                    runCatching { oldFile.delete() }
                }
            }

            val safeProduct = request.product.label.replace(Regex("[^A-Za-z0-9]+"), "_")
            val safeCustomer = request.customerName
                ?.replace(Regex("[^A-Za-z0-9]+"), "_")
                ?.trim('_')
                ?.takeIf { it.isNotBlank() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val fileName = if (safeCustomer != null) {
                "Simulasi_${safeProduct}_${safeCustomer}_$stamp.pdf"
            } else {
                "Simulasi_${safeProduct}_${request.tenorMonths}Bln_$stamp.pdf"
            }

            val pdfFile = File(outputDir, fileName)
            FileOutputStream(pdfFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdfDocument.close()
        }
    }

    fun sharePdf(context: Context, pdfFile: File, title: String = "Simulasi Angsuran Pinjaman"): Boolean {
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
            val chooser = Intent.createChooser(sendIntent, "Export PDF Simulasi").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun drawTableHeader(
        canvas: Canvas,
        y: Float,
        colWidths: FloatArray,
        height: Float
    ) {
        val headerBg = Paint().apply { color = COLOR_PRIMARY }
        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + height, headerBg)
        val headers = arrayOf("No", "Bulan", "Angsuran", "Pokok", "Bunga", "Sisa Pokok")
        val headerPaint = makePaint(8.8f, bold = true, color = Color.WHITE)
        var x = MARGIN_X
        val textY = y + 14.5f
        headers.forEachIndexed { colIdx, text ->
            headerPaint.textAlign = when (colIdx) {
                0, 1 -> Paint.Align.CENTER
                else -> Paint.Align.RIGHT
            }
            val drawX = when (colIdx) {
                0, 1 -> x + colWidths[colIdx] / 2f
                else -> x + colWidths[colIdx] - 8f
            }
            canvas.drawText(text, drawX, textY, headerPaint)
            x += colWidths[colIdx]
        }
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int) {
        val footerPaint = makePaint(8f, bold = false, color = COLOR_TEXT_MUTED)
        footerPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("MonBer • Simulasi Angsuran Anuitas", MARGIN_X, PAGE_HEIGHT - 22f, footerPaint)
        footerPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Halaman $pageNumber", PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 22f, footerPaint)
    }

    private fun makePaint(
        textSize: Float,
        bold: Boolean = false,
        color: Int = COLOR_TEXT_DARK
    ): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            this.color = color
            this.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }
}
