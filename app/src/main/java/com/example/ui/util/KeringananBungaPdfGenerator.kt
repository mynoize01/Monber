package com.example.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.desa
import com.example.data.util.DateTenorUtils
import com.example.ui.screens.KeringananBungaFormData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class KeringananComputedData(
    val namaNasabah: String,
    val alamat: String,
    val noRekPinjaman: String,
    val segmenFasilitas: String,
    val kolektibilitas: String,
    val tenorBulan: Int,
    val jenisUsaha: String,
    val tglRealisasiDmy: String,
    val tglRealisasiLong: String,
    val tglJtDmy: String,
    val plafondAwal: Long,
    val kewajibanBunga: Long,
    val tunggakanPokok: Long,
    val tunggakanBunga: Long,
    val jumlahTunggakan: Long,
    val pokokDibayar: Long,
    val bungaDibayar: Long,
    val keringananBunga: Long,
    val kesanggupanBunga: Long,
    val totalPelunasan: Long,
    val persenKeringananStr: String,
    val terbilangTunggakan: String,
    val noRekSimpanan: String,
    val namaRekening: String,
    val jenisSimpanan: String,
    val jenisAgunan: String,
    val buktiKepemilikan: String,
    val nomorAgunan: String,
    val namaPemilikAgunan: String,
    val luasTanah: String,
    val thlsRealisasi: Long,
    val thlsSaatIni: Long,
    val pengikatan: String,
    val noPengikatan: String,
    val namaMantri: String,
    val namaKaunit: String,
    val namaPemutus1: String,
    val jabatanPemutus1: String,
    val namaPemutus2: String,
    val jabatanPemutus2: String,
    val todayDayName: String,
    val todayFull: String,
    val todayDmy: String,
    val monthYear: String,
    val romanMonth: String,
    val yearStr: String
)

object KeringananBungaPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_L = 48f
    private const val MARGIN_R = 48f
    private const val CONTENT_W = PAGE_WIDTH - MARGIN_L - MARGIN_R

    private val idLocale = Locale.forLanguageTag("id-ID")
    private val fullMonthNames = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val romanMonths = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")

    fun computeData(form: KeringananBungaFormData, now: Date = Date()): KeringananComputedData {
        val cust = form.customer
        val cal = Calendar.getInstance().apply { time = now }
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val yearInt = cal.get(Calendar.YEAR)

        val todayDayName = SimpleDateFormat("EEEE", idLocale).format(now)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(idLocale) else it.toString() }
        val todayFull = SimpleDateFormat("dd MMMM yyyy", idLocale).format(now)
        val todayDmy = SimpleDateFormat("dd-MM-yyyy", idLocale).format(now)
        val monthYear = "${fullMonthNames[monthIdx]} $yearInt"
        val romanMonth = romanMonths[monthIdx]

        val rawAlamat = cust?.alamat?.trim().orEmpty()
        val desaVal = cust?.desa?.trim().orEmpty()
        val fullAlamat = when {
            rawAlamat.isBlank() && desaVal.isNotBlank() -> desaVal
            desaVal.isNotBlank() && !rawAlamat.contains(desaVal, ignoreCase = true) -> "$rawAlamat $desaVal"
            rawAlamat.isNotBlank() -> rawAlamat
            else -> "-"
        }

        val kolekRaw = cust?.kolek?.trim().orEmpty()
        val kolekText = when {
            cust?.menuType == "EKSTRAKOMP" -> "Daftar Hitam"
            kolekRaw.equals("DH", ignoreCase = true) -> "Daftar Hitam"
            kolekRaw == "1" -> "Lancar"
            kolekRaw == "2" -> "Dalam Perhatian Khusus"
            kolekRaw == "3" -> "Kurang Lancar"
            kolekRaw == "4" -> "Diragukan"
            kolekRaw == "5" -> "Macet"
            kolekRaw.isNotBlank() -> kolekRaw
            else -> "-"
        }

        val tglRealParsed = DateTenorUtils.parseYearMonthDay(form.tglRealisasi)
            ?: DateTenorUtils.parseYearMonthDay(cust?.tglReal.orEmpty())
        val tglRealDmy = if (tglRealParsed != null) {
            "${tglRealParsed.third.toString().padStart(2, '0')}-${tglRealParsed.second.toString().padStart(2, '0')}-${tglRealParsed.first}"
        } else form.tglRealisasi.trim().ifBlank { "-" }
        val tglRealLong = if (tglRealParsed != null) {
            val mName = fullMonthNames.getOrElse(tglRealParsed.second - 1) { "" }
            "${tglRealParsed.third.toString().padStart(2, '0')} $mName ${tglRealParsed.first}"
        } else form.tglRealisasi.trim().ifBlank { "-" }

        val tglJtParsed = DateTenorUtils.parseYearMonthDay(cust?.tglLunas.orEmpty())
        val tglJtDmy = if (tglJtParsed != null) {
            "${tglJtParsed.third.toString().padStart(2, '0')}-${tglJtParsed.second.toString().padStart(2, '0')}-${tglJtParsed.first}"
        } else cust?.tglLunas?.trim()?.ifBlank { "-" } ?: "-"

        val plafondAwal = form.plafondAwal.toLongOrNull() ?: 0L
        val kewajibanBunga = form.kewajibanBunga.toLongOrNull() ?: 0L
        val tunggakanPokok = form.tunggakanPokok.toLongOrNull() ?: 0L
        val tunggakanBunga = form.tunggakanBunga.toLongOrNull() ?: 0L
        val jumlahTunggakan = tunggakanPokok + tunggakanBunga
        val pokokDibayar = (plafondAwal - tunggakanPokok).coerceAtLeast(0L)
        val bungaDibayar = (kewajibanBunga - tunggakanBunga).coerceAtLeast(0L)
        val keringananBunga = form.keringananBunga.toLongOrNull() ?: 0L
        val kesanggupanBunga = (tunggakanBunga - keringananBunga).coerceAtLeast(0L)
        val totalPelunasan = form.totalPelunasan.toLongOrNull()
            ?: (tunggakanPokok + kesanggupanBunga).coerceAtLeast(0L)
        val persenStr = if (tunggakanBunga > 0L) {
            val pct = (keringananBunga.toDouble() / tunggakanBunga.toDouble()) * 100.0
            "${String.format(idLocale, "%.2f", pct)}%"
        } else "0,00%"

        val namaNasabah = cust?.namaNasabah?.trim().orEmpty().ifBlank { "-" }

        return KeringananComputedData(
            namaNasabah = namaNasabah,
            alamat = fullAlamat,
            noRekPinjaman = cust?.noRekening?.trim().orEmpty().ifBlank { "-" },
            segmenFasilitas = cust?.segmen?.trim().orEmpty().ifBlank { "Kupedes" },
            kolektibilitas = kolekText,
            tenorBulan = cust?.tenor?.takeIf { it > 0 } ?: 0,
            jenisUsaha = form.jenisUsaha.trim().ifBlank { "-" },
            tglRealisasiDmy = tglRealDmy,
            tglRealisasiLong = tglRealLong,
            tglJtDmy = tglJtDmy,
            plafondAwal = plafondAwal,
            kewajibanBunga = kewajibanBunga,
            tunggakanPokok = tunggakanPokok,
            tunggakanBunga = tunggakanBunga,
            jumlahTunggakan = jumlahTunggakan,
            pokokDibayar = pokokDibayar,
            bungaDibayar = bungaDibayar,
            keringananBunga = keringananBunga,
            kesanggupanBunga = kesanggupanBunga,
            totalPelunasan = totalPelunasan,
            persenKeringananStr = persenStr,
            terbilangTunggakan = if (jumlahTunggakan > 0L) "${toTerbilang(jumlahTunggakan).replaceFirstChar { it.titlecase(idLocale) }} rupiah" else "Nol rupiah",
            noRekSimpanan = form.noRekSimpanan.trim().ifBlank { "-" },
            namaRekening = form.namaRekening.trim().ifBlank { namaNasabah },
            jenisSimpanan = form.jenisSimpanan.trim().ifBlank { "-" },
            jenisAgunan = form.jenisAgunan.trim().ifBlank { "-" },
            buktiKepemilikan = form.buktiKepemilikan.trim().ifBlank { "-" },
            nomorAgunan = form.nomorAgunan.trim().ifBlank { "-" },
            namaPemilikAgunan = form.namaPemilikAgunan.trim().ifBlank { namaNasabah },
            luasTanah = form.luasTanah.trim().ifBlank { "-" },
            thlsRealisasi = form.thlsRealisasi.toLongOrNull() ?: 0L,
            thlsSaatIni = form.thlsSaatIni.toLongOrNull() ?: 0L,
            pengikatan = form.pengikatan.trim().ifBlank { "-" },
            noPengikatan = form.noPengikatan.trim().ifBlank { "-" },
            namaMantri = form.namaMantri.trim().ifBlank { "-" },
            namaKaunit = form.namaKaunit.trim().ifBlank { "Atep Dani Nugraha" },
            namaPemutus1 = form.namaPemutus1.trim().ifBlank { "-" },
            jabatanPemutus1 = form.jabatanPemutus1.trim().ifBlank { "-" },
            namaPemutus2 = form.namaPemutus2.trim().ifBlank { "-" },
            jabatanPemutus2 = form.jabatanPemutus2.trim().ifBlank { "-" },
            todayDayName = todayDayName,
            todayFull = todayFull,
            todayDmy = todayDmy,
            monthYear = monthYear,
            romanMonth = romanMonth,
            yearStr = yearInt.toString()
        )
    }

    suspend fun generatePdf(
        context: Context,
        form: KeringananBungaFormData,
        formatter: NumberFormat
    ): Result<File> = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        try {
            val d = computeData(form)
            val fmt: (Long) -> String = { formatter.format(it) }

            // Page 1: Surat Permohonan Keringanan Pembayaran Bunga Pinjaman (Nasabah)
            drawPage(pdf, 1) { c -> drawPage1PermohonanNasabah(c, d) }
            // Page 2: Berita Acara Negosiasi Penyelesaian Kupedes
            drawPage(pdf, 2) { c -> drawPage2BeritaAcara(c, d, fmt) }
            // Page 3: Surat Pengantar Permohonan Keringanan Pembayaran Bunga (Unit ke KC)
            drawPage(pdf, 3) { c -> drawPage3SuratUnit(c, d, fmt) }
            // Page 4: Analisis Penyelesaian Kupedes (I & II)
            drawPage(pdf, 4) { c -> drawPage4Analisis(c, d, fmt) }
            // Page 5: Lembaran lanjutan ke-2 (5. Alternatif, 6. Pertimbangan, III. Kesimpulan)
            drawPage(pdf, 5) { c -> drawPage5Perhitungan(c, d, fmt) }
            // Page 6: Lembaran lanjutan ke-3 (IV. Usul/Putusan, V. Pejabat Pemrakarsa & Pemutus)
            drawPage(pdf, 6) { c -> drawPage6UsulPutusan(c, d, fmt) }

            val outputDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = d.namaNasabah.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Nasabah" }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val pdfFile = File(outputDir, "Permohonan_Keringanan_Bunga_${safeName}_$stamp.pdf")
            FileOutputStream(pdfFile).use { fos -> pdf.writeTo(fos) }
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdf.close()
        }
    }

    fun sharePdf(context: Context, pdfFile: File, customerName: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
            val title = "Permohonan Keringanan Bunga - $customerName"
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = ClipData.newRawUri(title, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Bagikan PDF Permohonan Keringanan Bunga").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun drawPage(pdf: PdfDocument, number: Int, block: (Canvas) -> Unit) {
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create())
        block(page.canvas)
        pdf.finishPage(page)
    }

    private fun serifPaint(size: Float, bold: Boolean = false, italic: Boolean = false, color: Int = Color.BLACK, align: Paint.Align = Paint.Align.LEFT): Paint {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SERIF, style)
            textAlign = align
        }
    }

    private fun sansPaint(size: Float, bold: Boolean = false, color: Int = Color.BLACK, align: Paint.Align = Paint.Align.LEFT): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }
    }

    private fun drawBriHeader(c: Canvas, startY: Float): Float {
        var y = startY
        val cx = PAGE_WIDTH / 2f
        c.drawText("PT. BANK RAKYAT INDONESIA (PERSERO) Tbk.", cx, y, sansPaint(13f, bold = true, align = Paint.Align.CENTER))
        y += 15f
        c.drawText("UNIT KATAPANG KANTOR CABANG SOREANG", cx, y, sansPaint(9.5f, bold = false, align = Paint.Align.CENTER))
        y += 12f
        c.drawText("Jl Raya Katapang KM 11.5 Katapang", cx, y, sansPaint(8f, bold = false, align = Paint.Align.CENTER))
        return y + 18f
    }

    private fun drawUnderlinedCentered(c: Canvas, text: String, y: Float, paint: Paint) {
        c.drawText(text, PAGE_WIDTH / 2f, y, paint)
        val w = paint.measureText(text)
        val cx = PAGE_WIDTH / 2f
        c.drawLine(cx - w / 2f, y + 2f, cx + w / 2f, y + 2f, Paint().apply {
            color = paint.color
            strokeWidth = 0.9f
        })
    }

    private fun drawUnderlinedLeft(c: Canvas, text: String, x: Float, y: Float, paint: Paint) {
        c.drawText(text, x, y, paint)
        val w = paint.measureText(text)
        c.drawLine(x, y + 1.8f, x + w, y + 1.8f, Paint().apply {
            color = paint.color
            strokeWidth = 0.8f
        })
    }

    private fun drawWrappedText(c: Canvas, text: String, x: Float, startY: Float, maxWidth: Float, lineHeight: Float, paint: Paint): Float {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return startY + lineHeight
        var line = StringBuilder()
        var y = startY
        words.forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) {
                line = StringBuilder(candidate)
            } else {
                c.drawText(line.toString(), x, y, paint)
                y += lineHeight
                line = StringBuilder(word)
            }
        }
        if (line.isNotEmpty()) {
            c.drawText(line.toString(), x, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun drawKeyValueWrapped(c: Canvas, label: String, value: String, labelX: Float, colonX: Float, startY: Float, lineHeight: Float, paint: Paint): Float {
        c.drawText(label, labelX, startY, paint)
        c.drawText(":", colonX, startY, paint)
        val valX = colonX + 9f
        return drawWrappedText(c, value, valX, startY, PAGE_WIDTH - MARGIN_R - valX, lineHeight, paint)
    }

    // ====================== PAGE 1 ======================
    private fun drawPage1PermohonanNasabah(c: Canvas, d: KeringananComputedData) {
        val pTitle = serifPaint(11.5f, bold = true, align = Paint.Align.CENTER)
        val pBody = serifPaint(10.5f)
        var y = 148f
        c.drawText("SURAT PERMOHONAN KERINGANAN", PAGE_WIDTH / 2f, y, pTitle)
        y += 15f
        c.drawText("PEMBAYARAN BUNGA PINJAMAN", PAGE_WIDTH / 2f, y, pTitle)
        y += 52f

        c.drawText("Saya yang bertanda tangan di bawah ini :", MARGIN_L, y, pBody)
        y += 20f
        y = drawKeyValueWrapped(c, "Nama", d.namaNasabah, MARGIN_L, MARGIN_L + 68f, y, 16f, pBody)
        y += 3f
        y = drawKeyValueWrapped(c, "Alamat", d.alamat, MARGIN_L, MARGIN_L + 68f, y, 16f, pBody)
        y += 18f

        y = drawWrappedText(
            c,
            "Mengajukan permohonan keringanan pembayaran bunga pinjaman dengan nomor rekening ${d.noRekPinjaman}.",
            MARGIN_L, y, CONTENT_W, 16f, pBody
        )
        y += 12f
        y = drawWrappedText(
            c,
            "Mengingat usaha ${d.jenisUsaha} saya mengalami kemacetan/kebangkrutan, maka dalam melunasi tunggakan pinjaman saya memohon keringanan pembayaran bunga.",
            MARGIN_L, y, CONTENT_W, 16f, pBody
        )
        y += 12f
        y = drawWrappedText(
            c,
            "Demikian surat permohonan ini saya sampaikan. Atas perhatiannya saya ucapkan terima kasih.",
            MARGIN_L, y, CONTENT_W, 16f, pBody
        )
        y += 48f

        val sigX = PAGE_WIDTH - MARGIN_R - 95f
        val pCenter = serifPaint(10.5f, align = Paint.Align.CENTER)
        val pCenterBold = serifPaint(10.5f, bold = true, align = Paint.Align.CENTER)
        c.drawText("Hormat saya,", sigX, y, pCenter)
        y += 15f
        c.drawText(d.todayFull, sigX, y, pCenter)
        y += 72f
        c.drawText("( ${d.namaNasabah} )", sigX, y, pCenterBold)
    }

    // ====================== PAGE 2 ======================
    private fun drawPage2BeritaAcara(c: Canvas, d: KeringananComputedData, fmt: (Long) -> String) {
        var y = drawBriHeader(c, 74f) + 6f
        val pTitle = serifPaint(11.5f, bold = true, align = Paint.Align.CENTER)
        c.drawText("BERITA ACARA", PAGE_WIDTH / 2f, y, pTitle)
        y += 15f
        drawUnderlinedCentered(c, "NEGOSIASI PENYELESAIAN KUPEDES", y, pTitle)
        y += 38f

        val pBody = serifPaint(10.2f)
        val pBold = serifPaint(10.2f, bold = true)
        y = drawWrappedText(c, "Pada Hari Ini ${d.todayDayName} Tanggal ${d.todayFull}, Yang bertanda tangan dibawah ini :", MARGIN_L, y, CONTENT_W, 15f, pBody)
        y += 10f
        y = drawKeyValueWrapped(c, "Nama", d.namaNasabah, MARGIN_L, MARGIN_L + 72f, y, 15f, pBody)
        y += 2f
        y = drawKeyValueWrapped(c, "Alamat", d.alamat, MARGIN_L, MARGIN_L + 72f, y, 15f, pBody)
        y += 2f
        y = drawKeyValueWrapped(
            c, "Jenis Usaha",
            "Mengingat usaha (${d.jenisUsaha}) ymp sudah mengalami kemacetan, maka untuk melunasi tunggakan pinjamannya akan dibayar dari simpanan.",
            MARGIN_L, MARGIN_L + 72f, y, 15f, pBody
        )
        y += 6f
        c.drawText("selanjutnya di sebut ", MARGIN_L, y, pBody)
        drawUnderlinedLeft(c, "PIHAK PERTAMA", MARGIN_L + pBody.measureText("selanjutnya di sebut "), y, pBold)
        y += 22f

        y = drawKeyValueWrapped(c, "Nama", d.namaKaunit, MARGIN_L, MARGIN_L + 72f, y, 15f, pBody)
        y += 2f
        y = drawKeyValueWrapped(c, "Unit Kerja", "BRI Unit Katapang", MARGIN_L, MARGIN_L + 72f, y, 15f, pBody)
        y += 2f
        y = drawKeyValueWrapped(c, "Jabatan", "Kepala Unit", MARGIN_L, MARGIN_L + 72f, y, 15f, pBody)
        y += 6f
        c.drawText("selanjutnya di sebut ", MARGIN_L, y, pBody)
        drawUnderlinedLeft(c, "PIHAK KEDUA", MARGIN_L + pBody.measureText("selanjutnya di sebut "), y, pBold)
        y += 24f

        y = drawWrappedText(
            c,
            "Telah melakukan negosiasi penyelesaian Kupedes atas nama ${d.namaNasabah} Dengan nomor rekening ${d.noRekPinjaman}.",
            MARGIN_L, y, CONTENT_W, 15f, pBody
        )
        y += 14f

        val items = listOf(
            "1," to "Sisa seluruh kewajiban debitur (pokok + bunga) sebesar Rp. ${fmt(d.jumlahTunggakan)},-",
            "2," to "Kemampuan debitur membayar sebesar Rp. ${fmt(d.totalPelunasan)},-",
            "3," to "Keringanan bunga yang diberikan sebesar Rp. ${fmt(d.keringananBunga)},-",
            "4," to "Sumber pembayaran pelunasan KUPEDES dari rekening ${d.jenisSimpanan} ${d.namaRekening} No. ${d.noRekSimpanan}",
            "5," to "Batas waktu pelunasan/penyelesaian maksimal 30 (tiga puluh) hari kerja setelah tanggal putusan",
            "6," to "Syarat batal"
        )
        items.forEach { (num, text) ->
            c.drawText(num, MARGIN_L + 4f, y, pBody)
            y = drawWrappedText(c, text, MARGIN_L + 22f, y, CONTENT_W - 22f, 15f, pBody)
            y += 3f
        }
        y += 14f
        c.drawText("Demikian, negosiasi ini kami lakukan tanpa adanya tekanan dari pihak manapun.", MARGIN_L, y, pBody)
        y += 44f

        val leftX = MARGIN_L + 85f
        val rightX = PAGE_WIDTH - MARGIN_R - 85f
        val pC = serifPaint(10.2f, bold = true, align = Paint.Align.CENTER)
        c.drawText("PIHAK KEDUA", leftX, y, pC)
        c.drawText("PIHAK PERTAMA", rightX, y, pC)
        y += 88f
        c.drawText("( ${d.namaKaunit} )", leftX, y, pC)
        c.drawText("( ${d.namaNasabah} )", rightX, y, pC)
    }

    // ====================== PAGE 3 ======================
    private fun drawPage3SuratUnit(c: Canvas, d: KeringananComputedData, fmt: (Long) -> String) {
        var y = drawBriHeader(c, 74f) - 4f
        c.drawLine(MARGIN_L, y, PAGE_WIDTH - MARGIN_R, y, Paint().apply { strokeWidth = 1f; color = Color.BLACK })
        y += 16f

        val pBody = serifPaint(9.6f)
        val pBold = serifPaint(9.6f, bold = true)
        val pItalic = serifPaint(9.3f, italic = true)

        val rightColX = PAGE_WIDTH - MARGIN_R - 148f
        c.drawText("Nomor", MARGIN_L, y, pBody)
        c.drawText(": B.      /MKR/${d.romanMonth}/${d.yearStr}", MARGIN_L + 54f, y, pBody)
        c.drawText(d.todayFull, rightColX, y, pBody)
        y += 13f
        c.drawText("Lampiran", MARGIN_L, y, pBody)
        c.drawText(":", MARGIN_L + 54f, y, pBody)
        y += 13f
        c.drawText("Perihal", MARGIN_L, y, pBody)
        c.drawText(":", MARGIN_L + 54f, y, pBody)
        drawUnderlinedLeft(c, "Permohonan Keringanan", MARGIN_L + 62f, y, pBold)
        c.drawText("Kepada Yth.", rightColX, y, pBody)
        y += 13f
        drawUnderlinedLeft(c, "Pembayaran Bunga", MARGIN_L + 62f, y, pBold)
        c.drawText("Bapak Pemimpin Cabang", rightColX, y, pBody)
        y += 13f
        c.drawText("Bank Rakyat Indonesia", rightColX, y, pBody)
        y += 13f
        c.drawText("Kantor Cabang Soreang", rightColX, y, pBody)
        y += 13f
        c.drawText("Di", rightColX, y, pBody)
        y += 13f
        c.drawText("Tempat", rightColX, y, pBody)
        y += 22f

        c.drawText("Dengan hormat,", MARGIN_L, y, pBody)
        y += 14f
        y = drawWrappedText(
            c,
            "Sehubungan dengan adanya permohonan keringanan bunga pada tanggal ${d.todayFull} atas nama ${d.namaNasabah} yang sekarang dalam status ${d.kolektibilitas}.",
            MARGIN_L, y, CONTENT_W, 14f, pBody
        )
        y += 12f

        c.drawText("Adapun rincian rekening ymp. adalah sebagai berikut :", MARGIN_L, y, pBody)
        y += 14f
        val colLabel = MARGIN_L + 18f
        val colColon = MARGIN_L + 168f
        val colVal = colColon + 8f
        val colRpValRight = colVal + 115f

        fun drawRpLine(label: String, value: Long, suffix: String = ",-", drawPlus: Boolean = false) {
            c.drawText(label, colLabel, y, pBody)
            c.drawText(": Rp.", colColon, y, pBody)
            val rpPaint = serifPaint(9.6f, align = Paint.Align.RIGHT)
            c.drawText("${fmt(value)}$suffix", colRpValRight, y, rpPaint)
            if (drawPlus) {
                c.drawText("+", colRpValRight + 8f, y, pBody)
                c.drawLine(colColon + 8f, y + 3f, colRpValRight + 4f, y + 3f, Paint().apply { strokeWidth = 0.8f; color = Color.BLACK })
            }
            y += 13.5f
        }

        c.drawText("Jaminan", colLabel, y, pBody)
        c.drawText(":", colColon, y, pBody)
        c.drawText("${d.buktiKepemilikan}, No. ${d.nomorAgunan}", colVal, y, pBody)
        y += 13f
        c.drawText("An. ${d.namaPemilikAgunan}", colVal, y, pBody)
        y += 13f
        c.drawText("Luas ${d.luasTanah} m²", colVal, y, pBody)
        y += 13.5f

        drawRpLine("THLS", d.thlsRealisasi)
        y = drawKeyValueWrapped(c, "No. Rekening", d.noRekPinjaman, colLabel, colColon, y, 13.5f, pBody)
        y = drawKeyValueWrapped(c, "Status Tunggakan", d.kolektibilitas, colLabel, colColon, y, 13.5f, pBody)
        y = drawKeyValueWrapped(c, "Atas Nama", d.namaNasabah, colLabel, colColon, y, 13.5f, pBody)
        y = drawKeyValueWrapped(c, "Alamat", d.alamat, colLabel, colColon, y, 13.5f, pBody)
        val tenorTxt = if (d.tenorBulan > 0) "${d.tenorBulan} bulan" else "- bulan"
        y = drawKeyValueWrapped(c, "Tgl. Realisasi", "${d.tglRealisasiLong}     Jangka Waktu : $tenorTxt", colLabel, colColon, y, 13.5f, pBody)
        drawRpLine("Plafond Awal", d.plafondAwal)
        drawRpLine("Bunga", d.kewajibanBunga)
        drawRpLine("Jml. Pokok yang telah dibayar", d.pokokDibayar)
        drawRpLine("Jml. Bunga yang telah dibayar", d.bungaDibayar)
        y += 6f

        c.drawText("Adapun rincian tunggakan ymp. adalah sebagai berikut :", MARGIN_L, y, pBody)
        y += 14f
        drawRpLine("Tunggakan Pokok", d.tunggakanPokok)
        drawRpLine("Tunggakan Bunga", d.tunggakanBunga, drawPlus = true)
        drawRpLine("Jumlah Tunggakan", d.jumlahTunggakan)
        y = drawWrappedText(c, "(${d.terbilangTunggakan})", colLabel, y, CONTENT_W - 18f, 13f, pItalic)
        y += 2f
        drawRpLine("Perm. Keringanan Bunga", d.keringananBunga)
        y += 6f

        y = drawWrappedText(
            c,
            "Mengingat usaha (${d.jenisUsaha}) ymp sudah mengalami kemacetan, maka untuk melunasi tunggakan pinjamannya akan dibayar dari :",
            MARGIN_L, y, CONTENT_W, 13.5f, pBody
        )
        y += 4f
        y = drawKeyValueWrapped(c, "Simpanan", d.jenisSimpanan, colLabel, MARGIN_L + 100f, y, 13.5f, pBody)
        y = drawKeyValueWrapped(c, "No. Rekening", d.noRekSimpanan, colLabel, MARGIN_L + 100f, y, 13.5f, pBody)
        y = drawKeyValueWrapped(c, "A.n.", d.namaRekening, colLabel, MARGIN_L + 100f, y, 13.5f, pBody)
        y += 10f

        c.drawText("Demikian permohonan ini kami sampaikan. Atas perhatiannya kami ucapkan terima kasih", MARGIN_L, y, pBody)
        y += 28f

        val sigCx = PAGE_WIDTH - MARGIN_R - 86f
        val pCB = serifPaint(9.6f, bold = true, align = Paint.Align.CENTER)
        c.drawText("BANK RAKYAT INDONESIA", sigCx, y, pCB)
        y += 13f
        c.drawText("UNIT KATAPANG", sigCx, y, pCB)
        y += 58f
        c.drawText(d.namaKaunit, sigCx, y, pCB)
        val w = pCB.measureText(d.namaKaunit)
        c.drawLine(sigCx - w / 2f, y + 2f, sigCx + w / 2f, y + 2f, Paint().apply { strokeWidth = 0.8f; color = Color.BLACK })
        y += 13f
        c.drawText("Kepala Unit", sigCx, y, pCB)
    }

    // ====================== PAGE 4 ======================
    private fun drawPage4Analisis(c: Canvas, d: KeringananComputedData, fmt: (Long) -> String) {
        var y = drawBriHeader(c, 74f) + 2f
        val pTitle = serifPaint(11f, bold = true, align = Paint.Align.CENTER)
        drawUnderlinedCentered(c, "ANALISIS PENYELESAIAN KUPEDES", y, pTitle)
        y += 28f

        val pSec = serifPaint(9.8f, bold = true)
        val pBody = serifPaint(9.2f)
        val pSmall = serifPaint(8f)
        val pSmallB = serifPaint(8f, bold = true)
        val pSmallBC = serifPaint(8f, bold = true, align = Paint.Align.CENTER)
        val pSmallR = serifPaint(8f, align = Paint.Align.RIGHT)
        val pSmallRB = serifPaint(8f, bold = true, align = Paint.Align.RIGHT)
        val stroke = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.7f; color = Color.BLACK }
        val grayFill = Paint().apply { style = Paint.Style.FILL; color = 0xFFD9D9D9.toInt() }

        drawUnderlinedLeft(c, "I.   DATA DEBITUR", MARGIN_L, y, pSec)
        y += 16f
        y = drawKeyValueWrapped(c, "1.  Nama", d.namaNasabah, MARGIN_L + 10f, MARGIN_L + 95f, y, 13.5f, pBody)
        y = drawKeyValueWrapped(c, "2.  Alamat", d.alamat, MARGIN_L + 10f, MARGIN_L + 95f, y, 13.5f, pBody)
        y = drawKeyValueWrapped(
            c, "3.  Jenis Usaha",
            "Mengingat usaha (${d.jenisUsaha}) ymp sudah mengalami kemacetan, maka untuk melunasi tunggakan pinjamannya akan dibayar dari simpanan.",
            MARGIN_L + 10f, MARGIN_L + 95f, y, 13.5f, pBody
        )
        c.drawText("4,  Data pinjaman posisi terakhir s/d tgl. ${d.todayDmy} : Rp. ${fmt(d.jumlahTunggakan)},-", MARGIN_L + 10f, y, pBody)
        y += 8f

        // Table 1: Fasilitas Kredit
        val t1X = MARGIN_L + 10f
        val t1W = CONTENT_W - 10f
        val t1Cols = floatArrayOf(t1W * 0.21f, t1W * 0.14f, t1W * 0.13f, t1W * 0.14f, t1W * 0.14f, t1W * 0.24f)
        val t1Headers = listOf("Fasilitas Kredit\n(Kupedes ...)", "Plafond", "Sisa Pokok", "Tunggakan\nBunga", "Jumlah", "Tgl. Realisasi &\nJatuh Tempo")
        val h1 = 26f
        var x = t1X
        t1Headers.forEachIndexed { idx, h ->
            c.drawRect(x, y, x + t1Cols[idx], y + h1, grayFill)
            c.drawRect(x, y, x + t1Cols[idx], y + h1, stroke)
            val lines = h.split("\n")
            if (lines.size == 1) c.drawText(lines[0], x + t1Cols[idx] / 2f, y + 16f, pSmallBC)
            else {
                c.drawText(lines[0], x + t1Cols[idx] / 2f, y + 11f, pSmallBC)
                c.drawText(lines[1], x + t1Cols[idx] / 2f, y + 21f, pSmallBC)
            }
            x += t1Cols[idx]
        }
        y += h1

        val r1H = 30f
        x = t1X
        val r1Vals = listOf(d.segmenFasilitas, fmt(d.plafondAwal), fmt(d.tunggakanPokok), fmt(d.tunggakanBunga), fmt(d.jumlahTunggakan), "")
        r1Vals.forEachIndexed { idx, v ->
            c.drawRect(x, y, x + t1Cols[idx], y + r1H, stroke)
            when (idx) {
                0 -> c.drawText(v, x + 4f, y + 13f, pSmall)
                5 -> {
                    c.drawText("Tgl. Realisasi ${d.tglRealisasiDmy}", x + 4f, y + 12f, pSmall)
                    c.drawText("Tgl. Jt. Tempo ${d.tglJtDmy}", x + 4f, y + 24f, pSmall)
                }
                else -> c.drawText(v, x + t1Cols[idx] - 4f, y + 13f, pSmallR)
            }
            x += t1Cols[idx]
        }
        y += r1H

        val totH = 18f
        x = t1X
        val totVals = listOf("Jumlah", fmt(d.plafondAwal), fmt(d.tunggakanPokok), fmt(d.tunggakanBunga), fmt(d.jumlahTunggakan), "")
        totVals.forEachIndexed { idx, v ->
            c.drawRect(x, y, x + t1Cols[idx], y + totH, grayFill)
            c.drawRect(x, y, x + t1Cols[idx], y + totH, stroke)
            if (idx == 0) c.drawText(v, x + t1Cols[idx] / 2f, y + 12f, pSmallBC)
            else if (idx in 1..4) c.drawText(v, x + t1Cols[idx] - 4f, y + 12f, pSmallRB)
            x += t1Cols[idx]
        }
        y += totH + 16f

        c.drawText("5,  Bunga yang diterima sejak realisasi kredit terakhir Rp. ${fmt(d.bungaDibayar)},-", MARGIN_L + 10f, y, pBody)
        y += 14f
        c.drawText("6,  Kolektibilitas  :  ${d.kolektibilitas}", MARGIN_L + 10f, y, pBody)
        y += 14f
        c.drawText("7,  Tanggal penyerahan ke saluran hukum :  -", MARGIN_L + 10f, y, pBody)
        y += 14f
        c.drawText("8,  Data Agunan", MARGIN_L + 10f, y, pBody)
        y += 8f

        // Table 2: Agunan
        val t2Cols = floatArrayOf(t1W * 0.05f, t1W * 0.14f, t1W * 0.21f, t1W * 0.13f, t1W * 0.13f, t1W * 0.12f, t1W * 0.10f, t1W * 0.12f)
        val t2Headers = listOf("No", "Jenis\nAgunan", "No. Bukti\nAgunan", "THLS\nSaat Ini", "THLS\nRealisasi", "Jenis\nPengikatan", "Nomor\nPengikatan", "Nilai\nPengikatan")
        x = t1X
        t2Headers.forEachIndexed { idx, h ->
            c.drawRect(x, y, x + t2Cols[idx], y + h1, grayFill)
            c.drawRect(x, y, x + t2Cols[idx], y + h1, stroke)
            val lines = h.split("\n")
            if (lines.size == 1) c.drawText(lines[0], x + t2Cols[idx] / 2f, y + 16f, pSmallBC)
            else {
                c.drawText(lines[0], x + t2Cols[idx] / 2f, y + 11f, pSmallBC)
                c.drawText(lines[1], x + t2Cols[idx] / 2f, y + 21f, pSmallBC)
            }
            x += t2Cols[idx]
        }
        y += h1

        val agH = 34f
        x = t1X
        val agVals = listOf("1,", d.jenisAgunan, "${d.buktiKepemilikan}\nNo. ${d.nomorAgunan}", fmt(d.thlsSaatIni), fmt(d.thlsRealisasi), d.pengikatan, d.noPengikatan, fmt(d.plafondAwal))
        agVals.forEachIndexed { idx, v ->
            c.drawRect(x, y, x + t2Cols[idx], y + agH, stroke)
            when (idx) {
                0 -> c.drawText(v, x + 4f, y + 13f, pSmall)
                1 -> drawWrappedText(c, v, x + 3f, y + 13f, t2Cols[idx] - 6f, 10f, pSmall)
                2 -> {
                    val ls = v.split("\n")
                    drawWrappedText(c, ls[0], x + 3f, y + 12f, t2Cols[idx] - 6f, 10f, pSmall)
                    drawWrappedText(c, ls[1], x + 3f, y + 23f, t2Cols[idx] - 6f, 10f, pSmall)
                }
                5, 6 -> drawWrappedText(c, v, x + 3f, y + 13f, t2Cols[idx] - 6f, 10f, pSmall)
                else -> c.drawText(v, x + t2Cols[idx] - 3f, y + 13f, pSmallR)
            }
            x += t2Cols[idx]
        }
        y += agH

        x = t1X
        val spanW = t2Cols[0] + t2Cols[1] + t2Cols[2]
        c.drawRect(x, y, x + spanW, y + totH, grayFill)
        c.drawRect(x, y, x + spanW, y + totH, stroke)
        c.drawText("Total Agunan", x + spanW / 2f, y + 12f, pSmallBC)
        x += spanW
        val agTot = listOf(fmt(d.thlsSaatIni), fmt(d.thlsRealisasi), "", "", fmt(d.plafondAwal))
        agTot.forEachIndexed { i, v ->
            val colW = t2Cols[i + 3]
            c.drawRect(x, y, x + colW, y + totH, grayFill)
            c.drawRect(x, y, x + colW, y + totH, stroke)
            if (v.isNotEmpty()) c.drawText(v, x + colW - 3f, y + 12f, pSmallRB)
            x += colW
        }
        y += totH + 22f

        drawUnderlinedLeft(c, "II.  DATA DEBITUR", MARGIN_L, y, pSec)
        y += 16f
        val iiItems = listOf(
            "1,  Tujuan Semula Penggunaan Kredit :" to "Tambahan modal ${d.jenisUsaha}",
            "2,  Realisasi Penggunaan Kredit :" to "Tambahan modal ${d.jenisUsaha}",
            "3,  Integritas Debitur" to "Debitur mempunyai itikad baik untuk melunasi pinjamannya di BRI Unit Katapang",
            "4,  Penyebab Kredit Bermasalah" to "Usaha ymp. (${d.jenisUsaha}) mengalami kemacetan"
        )
        iiItems.forEach { (h, desc) ->
            c.drawText(h, MARGIN_L + 10f, y, pBody)
            y += 13f
            y = drawWrappedText(c, desc, MARGIN_L + 22f, y, CONTENT_W - 22f, 13f, pBody)
            y += 8f
        }

        drawUnderlinedLeft(c, "5. Alternatif ....", PAGE_WIDTH - MARGIN_R - 72f, PAGE_HEIGHT - 68f, pSmallB)
        c.drawText("Model 54 lanjutan", PAGE_WIDTH - MARGIN_R, PAGE_HEIGHT - 56f, serifPaint(8f, align = Paint.Align.RIGHT))
    }

    // ====================== PAGE 5 ======================
    private fun drawPage5Perhitungan(c: Canvas, d: KeringananComputedData, fmt: (Long) -> String) {
        c.drawText("Lembaran lanjutan ke-2", PAGE_WIDTH - MARGIN_R, 56f, sansPaint(8.5f, align = Paint.Align.RIGHT))
        var y = 84f
        c.drawText("PT. BANK RAKYAT INDONESIA (PERSERO) Tbk.", MARGIN_L, y, sansPaint(12f, bold = true))
        y += 30f

        val pBody = serifPaint(9.8f)
        val pSec = serifPaint(9.8f, bold = true)
        val pSmall = serifPaint(8.4f)
        val pSmallR = serifPaint(8.4f, align = Paint.Align.RIGHT)
        val pSmallBC = serifPaint(8.4f, bold = true, align = Paint.Align.CENTER)
        val stroke = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.7f; color = Color.BLACK }
        val grayFill = Paint().apply { style = Paint.Style.FILL; color = 0xFFD9D9D9.toInt() }

        c.drawText("5,  Alternatif Penyelesaian Masalah", MARGIN_L, y, pBody)
        y += 16f
        c.drawText("a.  Perhitungan Keringanan Bunga", MARGIN_L + 16f, y, pBody)
        y += 8f

        val tx = MARGIN_L + 16f
        val tw = CONTENT_W - 16f
        val cols = floatArrayOf(tw * 0.44f, tw * 0.14f, tw * 0.14f, tw * 0.12f, tw * 0.16f)
        val headers = listOf("Keterangan", "Pokok", "Bunga", "Penalty", "Jumlah")
        val rowH = 22f
        var x = tx
        headers.forEachIndexed { idx, h ->
            c.drawRect(x, y, x + cols[idx], y + rowH, grayFill)
            c.drawRect(x, y, x + cols[idx], y + rowH, stroke)
            c.drawText(h, x + cols[idx] / 2f, y + 14f, pSmallBC)
            x += cols[idx]
        }
        y += rowH

        val totalKewajiban = d.plafondAwal + d.kewajibanBunga
        val totalSetoran = d.pokokDibayar + d.bungaDibayar
        val tableRows = listOf(
            listOf("Jumlah kewajiban debitur sejak realisasi terakhir", fmt(d.plafondAwal), fmt(d.kewajibanBunga), "-", fmt(totalKewajiban)),
            listOf("Setoran yang diterima sejak realisasi terakhir", fmt(d.pokokDibayar), fmt(d.bungaDibayar), "-", fmt(totalSetoran)),
            listOf("Sisa kewajiban debitur yang harus dibayar", fmt(d.tunggakanPokok), fmt(d.tunggakanBunga), "-", fmt(d.jumlahTunggakan)),
            listOf("Kesanggupan debitur membayar", fmt(d.tunggakanPokok), fmt(d.kesanggupanBunga), "-", fmt(d.totalPelunasan)),
            listOf("Keringanan yang dipertimbangkan", "-", fmt(d.keringananBunga), "-", fmt(d.keringananBunga)),
            listOf("% keringanan", "-", d.persenKeringananStr, "-", "")
        )
        tableRows.forEachIndexed { rIdx, vals ->
            x = tx
            vals.forEachIndexed { cIdx, v ->
                if (rIdx == 5 && cIdx == 4) c.drawRect(x, y, x + cols[cIdx], y + rowH, grayFill)
                c.drawRect(x, y, x + cols[cIdx], y + rowH, stroke)
                if (cIdx == 0) {
                    c.drawText(v, x + 5f, y + 14f, pSmall)
                } else {
                    c.drawText(v, x + cols[cIdx] - 5f, y + 14f, pSmallR)
                }
                x += cols[cIdx]
            }
            y += rowH
        }
        y += 18f

        c.drawText("b.  Alternatif Penyelesaian Lainnya", MARGIN_L + 16f, y, pBody)
        y += 14f
        c.drawText("Tidak ada", MARGIN_L + 28f, y, pBody)
        y += 28f

        c.drawText("6,  Pertimbangan (Aspek Positif Yang Mendukung Usulan)", MARGIN_L, y, pBody)
        y += 15f
        y = drawWrappedText(c, "Debitur siap bertanggung jawab dan melunasi sisa pinjamannya di BRI Unit Katapang", MARGIN_L + 16f, y, CONTENT_W - 16f, 14f, pBody)
        y += 32f

        drawUnderlinedLeft(c, "III.  KESIMPULAN", MARGIN_L, y, pSec)
        y += 16f
        y = drawWrappedText(c, "a.  Usaha ymp. (${d.jenisUsaha}) mengalami kemacetan", MARGIN_L + 12f, y, CONTENT_W - 12f, 14f, pBody)
        y += 4f
        y = drawWrappedText(
            c,
            "b.  Sumber keuangan yang akan digunakan untuk pembayaran Kupedes dari rekening ${d.jenisSimpanan} norek. ${d.noRekSimpanan} a.n. ${d.namaRekening}",
            MARGIN_L + 12f, y, CONTENT_W - 12f, 14f, pBody
        )

        drawUnderlinedLeft(c, "IV. USUL/PUTUSAN ....", PAGE_WIDTH - MARGIN_R - 92f, PAGE_HEIGHT - 68f, serifPaint(8f, bold = true))
        c.drawText("Model 54 lanjutan", PAGE_WIDTH - MARGIN_R, PAGE_HEIGHT - 56f, serifPaint(8f, align = Paint.Align.RIGHT))
    }

    // ====================== PAGE 6 ======================
    private fun drawPage6UsulPutusan(c: Canvas, d: KeringananComputedData, fmt: (Long) -> String) {
        c.drawText("Lembaran lanjutan ke-3", PAGE_WIDTH - MARGIN_R, 56f, sansPaint(8.5f, align = Paint.Align.RIGHT))
        var y = 84f
        c.drawText("PT. BANK RAKYAT INDONESIA (PERSERO) Tbk.", MARGIN_L, y, sansPaint(12f, bold = true))
        y += 26f

        val pSec = serifPaint(9.8f, bold = true)
        val pBody = serifPaint(9.6f)
        val pBodyR = serifPaint(9.6f, align = Paint.Align.RIGHT)

        drawUnderlinedLeft(c, "IV.  USUL/PUTUSAN PENYELESAIAN KREDIT", MARGIN_L, y, pSec)
        y += 18f
        c.drawText("1.  Usul Penyelesaian", MARGIN_L + 12f, y, pBody)
        y += 15f
        y = drawKeyValueWrapped(c, "Nama Pemohon", d.namaNasabah, MARGIN_L + 24f, MARGIN_L + 132f, y, 14f, pBody)
        c.drawText("Usul Penyelesaian", MARGIN_L + 24f, y, pBody)
        y += 14f

        val rpRightX = MARGIN_L + 248f
        fun usulRp(label: String, amount: Long, plusUnderline: Boolean = false) {
            c.drawText(label, MARGIN_L + 26f, y, pBody)
            c.drawText(": Rp.", MARGIN_L + 132f, y, pBody)
            val txt = if (plusUnderline) "${fmt(amount)},-" else fmt(amount)
            c.drawText(txt, rpRightX, y, pBodyR)
            if (plusUnderline) {
                c.drawText("+", rpRightX + 8f, y, pBody)
                c.drawLine(MARGIN_L + 140f, y + 3f, rpRightX + 4f, y + 3f, Paint().apply { strokeWidth = 0.8f; color = Color.BLACK })
            }
            y += 14f
        }
        usulRp("-   Pokok", d.tunggakanPokok)
        usulRp("-   Bunga", d.kesanggupanBunga, plusUnderline = true)
        usulRp("-   Jumlah", d.totalPelunasan)
        usulRp("Keringanan Bunga", d.keringananBunga)
        y = drawKeyValueWrapped(c, "Jangka Waktu", "Maksimal 30 (tiga puluh) hari kerja setelah tanggal putusan", MARGIN_L + 24f, MARGIN_L + 132f, y, 14f, pBody)
        y += 2f
        c.drawText("Kolektibilitas :  ${d.kolektibilitas}", MARGIN_L + 95f, y, pBody)
        y += 18f

        c.drawText("2,  Syarat dan Ketentuan", MARGIN_L + 12f, y, pBody)
        y += 15f
        y = drawWrappedText(c, "-   Dana untuk penyelesaian Kupedes dipastikan ada di rekening BRI", MARGIN_L + 24f, y, CONTENT_W - 24f, 14f, pBody)
        y = drawWrappedText(c, "-   Apabila telah lewat waktu yang disepakati debitur tidak dapat menyelesaikan pinjaman tersebut, maka keputusan ini dinyatakan batal.", MARGIN_L + 24f, y, CONTENT_W - 24f, 14f, pBody)
        y = drawWrappedText(c, "-   Dan lain-lain.", MARGIN_L + 24f, y, CONTENT_W - 24f, 14f, pBody)
        y += 24f

        drawUnderlinedLeft(c, "V.   PEJABAT PEMRAKARSA", MARGIN_L, y, pSec)
        y += 20f

        val rightCol = MARGIN_L + CONTENT_W * 0.53f
        fun drawSignBlock(x: Float, topY: Float, nama: String, jabatan: String, tanggal: String) {
            var sy = topY
            c.drawText("Nama", x, sy, pBody); c.drawText(":  $nama", x + 68f, sy, pBody); sy += 14f
            c.drawText("Jabatan", x, sy, pBody); c.drawText(":  $jabatan", x + 68f, sy, pBody); sy += 14f
            c.drawText("Tanggal", x, sy, pBody); c.drawText(":  $tanggal", x + 68f, sy, pBody); sy += 14f
            c.drawText("Tanda tangan", x, sy, pBody)
        }

        drawSignBlock(MARGIN_L, y, d.namaMantri, "Mantri", d.todayFull)
        drawSignBlock(rightCol, y, d.namaKaunit, "Kepala Unit", d.todayFull)
        y += 108f

        // Pemutus 1
        drawSignBlock(MARGIN_L, y, d.namaPemutus1, d.jabatanPemutus1, d.monthYear)
        y += 108f

        // Pejabat Pemutus (Pemutus 2)
        drawUnderlinedLeft(c, "PEJABAT PEMUTUS", MARGIN_L, y, pSec)
        y += 18f
        drawSignBlock(MARGIN_L, y, d.namaPemutus2, d.jabatanPemutus2, d.monthYear)
    }

    // Indonesian terbilang converter
    private fun toTerbilang(n: Long): String {
        val units = arrayOf("", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas")
        val v = abs(n)
        return when {
            v < 12L -> units[v.toInt()]
            v < 20L -> "${units[(v - 10L).toInt()]} belas"
            v < 100L -> "${units[(v / 10L).toInt()]} puluh ${toTerbilang(v % 10L)}".trim()
            v < 200L -> "seratus ${toTerbilang(v - 100L)}".trim()
            v < 1_000L -> "${units[(v / 100L).toInt()]} ratus ${toTerbilang(v % 100L)}".trim()
            v < 2_000L -> "seribu ${toTerbilang(v - 1_000L)}".trim()
            v < 1_000_000L -> "${toTerbilang(v / 1_000L)} ribu ${toTerbilang(v % 1_000L)}".trim()
            v < 1_000_000_000L -> "${toTerbilang(v / 1_000_000L)} juta ${toTerbilang(v % 1_000_000L)}".trim()
            v < 1_000_000_000_000L -> "${toTerbilang(v / 1_000_000_000L)} miliar ${toTerbilang(v % 1_000_000_000L)}".trim()
            else -> "${toTerbilang(v / 1_000_000_000_000L)} triliun ${toTerbilang(v % 1_000_000_000_000L)}".trim()
        }.replace(Regex("\\s+"), " ").trim()
    }
}
