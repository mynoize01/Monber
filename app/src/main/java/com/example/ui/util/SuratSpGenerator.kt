package com.example.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.CustomerEntity
import com.example.data.model.desa
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class SpType(val code: String, val title: String, val perihal: String) {
    SP1("SP1", "Surat Peringatan Pertama", "Surat Peringatan Pertama"),
    SP2("SP2", "Surat Peringatan Kedua", "Surat Peringatan Kedua"),
    SP3("SP3", "Surat Peringatan Ketiga", "Surat Peringatan Ketiga"),
    PANGGILAN("SPg", "Surat Panggilan", "Surat Panggilan");

    companion object {
        fun fromLabel(label: String): SpType {
            return when (label.uppercase()) {
                "SP1" -> SP1
                "SP2" -> SP2
                "SP3" -> SP3
                else -> PANGGILAN
            }
        }
    }
}

object SuratSpGenerator {

    private val idLocale = Locale("in", "ID")
    private val currencyFormat = NumberFormat.getNumberInstance(idLocale).apply {
        maximumFractionDigits = 0
    }

    private fun formatRupiah(value: Double): String {
        return currencyFormat.format(value.toLong())
    }

    private fun getMonthRoman(monthIndex: Int): String {
        return when (monthIndex + 1) {
            1 -> "I"
            2 -> "II"
            3 -> "III"
            4 -> "IV"
            5 -> "V"
            6 -> "VI"
            7 -> "VII"
            8 -> "VIII"
            9 -> "IX"
            10 -> "X"
            11 -> "XI"
            12 -> "XII"
            else -> "Okt"
        }
    }

    private fun getMonthShort(monthIndex: Int): String {
        return when (monthIndex + 1) {
            1 -> "Jan"
            2 -> "Feb"
            3 -> "Mar"
            4 -> "Apr"
            5 -> "Mei"
            6 -> "Jun"
            7 -> "Jul"
            8 -> "Agu"
            9 -> "Sep"
            10 -> "Okt"
            11 -> "Nov"
            12 -> "Des"
            else -> "Okt"
        }
    }

    fun getLogoBase64(context: Context): String {
        return try {
            val bitmap = BitmapFactory.decodeResource(context.resources, com.example.R.drawable.logobri2)
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }

    fun generateHtml(
        context: Context,
        customer: CustomerEntity,
        spType: SpType,
        customDate: Date = Date(),
        unitName: String = "KATAPANG",
        branchName: String = "SOREANG",
        city: String = "Kab. Bandung",
        kaunitName: String = "Atep Dani Nugraha",
        sp1Number: String = "",
        sp1Date: String = "",
        sp2Number: String = "",
        sp2Date: String = ""
    ): String {
        val cal = Calendar.getInstance().apply { time = customDate }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthStr = SimpleDateFormat("MMMM", idLocale).format(customDate)
        val monthShort = getMonthShort(cal.get(Calendar.MONTH))
        val year = cal.get(Calendar.YEAR)
        val fullDateStr = "$day $monthStr $year"

        val deadlineCal = Calendar.getInstance().apply {
            time = customDate
            val daysToAdd = when (spType) {
                SpType.SP1 -> 13
                SpType.SP2 -> 7
                SpType.SP3 -> 10
                SpType.PANGGILAN -> 3
            }
            add(Calendar.DAY_OF_MONTH, daysToAdd)
        }
        val deadlineDateStr = SimpleDateFormat("d MMMM yyyy", idLocale).format(deadlineCal.time)
        val deadlineDayName = SimpleDateFormat("EEEE", idLocale).format(deadlineCal.time)

        val rek = if (customer.noRekening.isNotBlank()) customer.noRekening else customer.cif
        val rekPrefix = if (rek.length >= 4) rek.take(4) else "3289"
        val noSurat = "316/${spType.code}/$rekPrefix/$monthShort/$year"
        val sphNomor = "$rek/$rekPrefix/${year.toString().takeLast(2)}"

        val plafondFormatted = formatRupiah(customer.plafond)
        val osFormatted = formatRupiah(customer.osPinjaman)
        val tgkPokokFormatted = formatRupiah(if (customer.tunggakanPokok > 0) customer.tunggakanPokok else customer.osPinjaman)
        val tgkBungaFormatted = formatRupiah(customer.tunggakanBunga)
        val penaltyFormatted = formatRupiah(customer.pinalty)
        
        val calcTotal = if (customer.totalTunggakan > 0) {
            customer.totalTunggakan
        } else {
            (if (customer.tunggakanPokok > 0) customer.tunggakanPokok else customer.osPinjaman) + customer.tunggakanBunga + customer.pinalty
        }
        val totalFormatted = formatRupiah(calcTotal)

        val logoBase64 = getLogoBase64(context)
        val logoTag = if (logoBase64.isNotBlank()) {
            "<img src=\"data:image/png;base64,$logoBase64\" style=\"height: 52px; vertical-align: middle;\" alt=\"BRI Logo\" />"
        } else {
            "<div style=\"font-size: 26px; font-weight: bold; color: #005FAF;\">BRI</div>"
        }

        val desaStr = customer.desa.ifBlank { "Sukamukti" }
        val alamatStr = customer.alamat.ifBlank { "Kp Pasung Rt 2 Rw 5" }

        val isSp2 = spType == SpType.SP2
        val isSp3 = spType == SpType.SP3
        val isSp2Or3 = isSp2 || isSp3
        val resolvedSp1No = sp1Number.trim().ifBlank { "..../SP1/$rekPrefix/..../$year" }
        val resolvedSp1Date = sp1Date.trim().ifBlank { "..../..../$year" }
        val resolvedSp2No = sp2Number.trim().ifBlank { "..../SP2/$rekPrefix/..../$year" }
        val resolvedSp2Date = sp2Date.trim().ifBlank { "..../..../$year" }
        val posisiDateStr = "$day $monthStr tahun $year"

        val bodyParagraph2 = when (spType) {
            SpType.SP1 -> {
                "Sehubungan dengan hal tersebut diatas, apabila Saudara tidak memenuhi panggilan tunggakan tersebut selambat - lambatnya tanggal <b>$deadlineDateStr</b> maka untuk selanjutnya BRI akan melakukan langkah hukum berupa penyelesaian melalui saluran hukum sesuai dengan ketentuan yang berlaku."
            }
            SpType.SP2 -> {
                "Sehubungan dengan hal tersebut di atas, maka diharapkan Saudara untuk segera menyelesaikan / melunasi kewajiban tunggakan tersebut selambat - lambatnya tanggal <b>$deadlineDateStr</b>"
            }
            SpType.SP3 -> {
                "Mengingat sampai saat ini kami belum mendapatkan kepastian penyelesaian / pembayaran kewajiban sebagaimana tercatat diatas, maka diharapkan Saudara untuk <b>segera</b> menyelesaikan / melunasi kewajiban tunggakan tersebut selambat-lambatnya tanggal $deadlineDateStr"
            }
            SpType.PANGGILAN -> {
                "Sehubungan dengan penyelesaian kewajiban kredit Saudara pada BRI, dengan ini kami mengharapkan kehadiran Saudara di Kantor BRI Unit $unitName pada hari <b>$deadlineDayName</b>, tanggal <b>$deadlineDateStr</b> pukul 09.00 WIB untuk bermusyawarah mencari solusi penyelesaian kewajiban kredit Saudara."
            }
        }

        return """
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <title>${spType.title} - ${customer.namaNasabah}</title>
    <style>
        @page {
            size: A4;
            margin: 20mm 15mm 20mm 15mm;
        }
        body {
            font-family: Arial, Helvetica, sans-serif;
            font-size: 11pt;
            line-height: 1.35;
            color: #000;
            margin: 0;
            padding: 10px 25px;
        }
        .header-table {
            width: 100%;
            border-collapse: collapse;
            margin-bottom: 25px;
        }
        .header-table td {
            vertical-align: middle;
        }
        .kop-text {
            text-align: center;
        }
        .kop-title {
            font-size: 14pt;
            font-weight: bold;
            letter-spacing: 0.5px;
            margin: 0;
        }
        .kop-branch {
            font-size: 12pt;
            font-weight: bold;
            margin: 2px 0 0 0;
        }
        .kop-unit {
            font-size: 12pt;
            font-weight: bold;
            margin: 2px 0 0 0;
        }
        .meta-table {
            width: 100%;
            border-collapse: collapse;
            margin-bottom: 25px;
        }
        .meta-table td {
            vertical-align: top;
            font-size: 11pt;
        }
        .sph-title {
            font-size: 10.5pt;
            margin-top: 15px;
            margin-bottom: 4px;
        }
        .divider {
            border-top: 1.5px solid #000;
            margin-bottom: 15px;
        }
        .content-p {
            font-size: 11pt;
            text-align: justify;
            margin-bottom: 12px;
        }
        .data-table {
            width: 100%;
            border-collapse: collapse;
            margin: 15px 0 18px 0;
            font-size: 10pt;
        }
        .data-table th, .data-table td {
            border: 1px solid #000;
            padding: 6px 4px;
            text-align: center;
            vertical-align: middle;
        }
        .data-table th {
            font-weight: normal;
        }
        .data-table .col-sub {
            font-size: 8.5pt;
        }
        .data-table td.bold {
            font-weight: bold;
        }
        .signature-table {
            width: 100%;
            border-collapse: collapse;
            margin-top: 25px;
        }
        .signature-table td {
            vertical-align: top;
            text-align: center;
        }
        .tindasan {
            font-size: 9pt;
            margin-top: 35px;
        }
        .qr-placeholder {
            width: 80px;
            height: 80px;
            margin: 10px auto;
            border: 1px dashed #666;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 8pt;
            color: #444;
        }
    </style>
</head>
<body>
    <!-- KOP SURAT -->
    <table class="header-table">
        <tr>
            <td style="width: 18%; text-align: left;">
                $logoTag
            </td>
            <td class="kop-text" style="width: 82%; padding-right: 18%;">
                <div class="kop-title">PT. BANK RAKYAT INDONESIA (PERSERO) TBK.</div>
                <div class="kop-branch">KC $branchName</div>
                <div class="kop-unit">UNIT $unitName</div>
            </td>
        </tr>
    </table>

    <!-- NOMOR, PERIHAL & TUJUAN -->
    <table class="meta-table">
        <tr>
            <td style="width: 12%;">Nomor</td>
            <td style="width: 3%;">:</td>
            <td style="width: 45%;">$noSurat</td>
            <td style="width: 40%;">$city, &nbsp;$fullDateStr</td>
        </tr>
        <tr>
            <td>Perihal</td>
            <td>:</td>
            <td>${spType.perihal}</td>
            <td>
                Kepada Yth,<br/>
                <b>${customer.namaNasabah.uppercase()}</b><br/>
                $alamatStr<br/>
                $desaStr<br/>
                Kec. $unitName
            </td>
        </tr>
    </table>

    ${when {
        isSp2 -> """
    <div class="sph-title" style="line-height: 1.5; margin-bottom: 14px;">
        1. Surat Pengakuan Hutang Nomor $sphNomor<br/>
        2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date
    </div>

    <div class="content-p">
        Menunjuk Surat Pengakuan Hutang dan Surat Peringatan Pertama tersebut di atas, kami sampaikan bahwa sampai dengan saat ini Saudara masih belum menyelesaikan kewajiban di BRI. Dengan ini kami sampaikan kewajiban kredit Saudara posisi tanggal $posisiDateStr adalah sebagai berikut:
    </div>
    """
        isSp3 -> """
    <div class="sph-title" style="line-height: 1.5; margin-bottom: 14px;">
        1. Surat Pengakuan Hutang Nomor $sphNomor<br/>
        2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date<br/>
        3. Surat Peringatan Kedua No $resolvedSp2No Tanggal $resolvedSp2Date
    </div>

    <div class="content-p">
        Menunjuk Surat Pengakuan Hutang dan Surat-surat Peringatan tersebut di atas, kami sampaikan bahwa sampai dengan saat ini ternyata Saudara tidak memenuhi kewajiban kredit Saudara yang telah menunggak.
    </div>

    <div class="content-p">
        Bersama ini kami sampaikan <b>"Peringatan Ketiga"</b> kepada saudara untuk segera menyelesaikan semua kewajiban yang tertunggak di BRI dimana kewajiban kredit saudara posisi tanggal $posisiDateStr adalah sebagai berikut:
    </div>
    """
        else -> """
    <div class="sph-title">Surat Pengakuan Hutang Nomor $sphNomor</div>
    <div class="divider"></div>

    <div class="content-p">
        Menunjuk Surat Pengakuan Hutang tersebut diatas dengan ini kami sampaikan bahwa berdasarkan catatan administrasi yang ada pada BRI, berikut kami sampaikan kewajiban kredit Saudara posisi tanggal $fullDateStr untuk segera diselesaikan dengan rincian sebagai berikut :
    </div>
    """
    }}

    <!-- TABEL RINCIAN -->
    <table class="data-table" ${if (isSp2Or3) "style=\"margin-bottom: 4px;\"" else ""}>
        <thead>
            <tr>
                <th rowspan="2" style="width: 20%;">Nomor Rekening</th>
                <th rowspan="2" style="width: 15%;">Plafond</th>
                <th rowspan="2" style="width: 15%;">Sisa Pokok</th>
                <th colspan="2" style="width: 28%;">Tunggakan</th>
                <th rowspan="2" style="width: 10%;">Penalty</th>
                <th rowspan="2" style="width: 12%;">Total Kewajiban Tunggakan</th>
            </tr>
            <tr>
                <th>Pokok</th>
                <th>Bunga</th>
            </tr>
            <tr class="col-sub">
                <td>(1)</td>
                <td>(2)</td>
                <td>(3)</td>
                <td>(4)</td>
                <td>(5)</td>
                <td>(6)</td>
                <td></td>
            </tr>
        </thead>
        <tbody>
            <tr>
                <td>$rek</td>
                <td>${if (isSp2Or3) "Rp.<br/>$plafondFormatted" else plafondFormatted}</td>
                <td>${if (isSp2Or3) "Rp.<br/>$osFormatted" else osFormatted}</td>
                <td>${if (isSp2Or3) "Rp.<br/>$tgkPokokFormatted" else tgkPokokFormatted}</td>
                <td>${if (isSp2Or3) "Rp.<br/>$tgkBungaFormatted" else tgkBungaFormatted}</td>
                <td>${if (isSp2Or3) "Rp.<br/>$penaltyFormatted" else penaltyFormatted}</td>
                <td class="bold">${if (isSp2Or3) "Rp.<br/>$totalFormatted" else totalFormatted}</td>
            </tr>
        </tbody>
    </table>
    ${if (isSp2Or3) """<div style="font-size: 7.5pt; font-style: italic; margin: 2px 0 14px 0;">Catatan : Kewajiban tersebut diatas belum termasuk bunga, denda dan biaya lain yang akan timbul kemudian hari</div>""" else ""}

    <div class="content-p">
        $bodyParagraph2
    </div>

    <div class="content-p">
        Demikian, atas perhatian dan kerjasamanya Saudara kami sampaikan terima kasih.
    </div>

    <!-- TANDA TANGAN -->
    <table class="signature-table">
        <tr>
            <td style="width: 50%;"></td>
            <td style="width: 50%;">
                <b>PT. BANK RAKYAT INDONESIA (Persero) Tbk.</b><br/>
                <b>BRI UNIT $unitName</b><br/>
                
                <!-- QR Code Validasi Resmi -->
                <div style="margin: 10px 0;">
                    <svg width="76" height="76" viewBox="0 0 76 76" style="margin: 0 auto; display: block;">
                        <rect width="76" height="76" fill="white" />
                        <!-- Outer border and corner squares for authentic QR appearance -->
                        <rect x="4" y="4" width="22" height="22" fill="none" stroke="black" stroke-width="3"/>
                        <rect x="9" y="9" width="12" height="12" fill="black"/>
                        <rect x="50" y="4" width="22" height="22" fill="none" stroke="black" stroke-width="3"/>
                        <rect x="55" y="9" width="12" height="12" fill="black"/>
                        <rect x="4" y="50" width="22" height="22" fill="none" stroke="black" stroke-width="3"/>
                        <rect x="9" y="55" width="12" height="12" fill="black"/>
                        <!-- QR Matrix modules -->
                        <rect x="32" y="6" width="4" height="4" fill="black"/>
                        <rect x="40" y="6" width="4" height="4" fill="black"/>
                        <rect x="36" y="14" width="4" height="4" fill="black"/>
                        <rect x="32" y="22" width="8" height="4" fill="black"/>
                        <rect x="8" y="32" width="4" height="8" fill="black"/>
                        <rect x="18" y="36" width="6" height="4" fill="black"/>
                        <rect x="28" y="30" width="6" height="6" fill="black"/>
                        <rect x="40" y="32" width="6" height="6" fill="black"/>
                        <rect x="52" y="30" width="8" height="4" fill="black"/>
                        <rect x="64" y="34" width="6" height="6" fill="black"/>
                        <rect x="32" y="42" width="6" height="6" fill="black"/>
                        <rect x="42" y="44" width="8" height="4" fill="black"/>
                        <rect x="54" y="42" width="4" height="8" fill="black"/>
                        <rect x="62" y="50" width="6" height="4" fill="black"/>
                        <rect x="32" y="54" width="4" height="8" fill="black"/>
                        <rect x="40" y="56" width="6" height="6" fill="black"/>
                        <rect x="50" y="56" width="6" height="4" fill="black"/>
                        <rect x="60" y="62" width="8" height="6" fill="black"/>
                        <rect x="34" y="66" width="8" height="4" fill="black"/>
                        <rect x="46" y="64" width="6" height="6" fill="black"/>
                    </svg>
                </div>

                <u><b>$kaunitName</b></u><br/>
                Kepala Unit
            </td>
        </tr>
    </table>

    <div class="tindasan">
        Tindasan :<br/>
        - Arsip${if (isSp2Or3) "<br/>\n        - Branch Office" else ""}${if (isSp3) "<br/>\n        - Regional Office" else ""}
    </div>
</body>
</html>
        """.trimIndent()
    }

    fun printDocument(context: Context, htmlContent: String, jobTitle: String) {
        try {
            val webView = WebView(context)
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    val printAdapter = webView.createPrintDocumentAdapter(jobTitle)
                    val attributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    printManager?.print(jobTitle, printAdapter, attributes)
                }
            }
            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal memulai cetak: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun generateWhatsAppText(
        customer: CustomerEntity,
        spType: SpType,
        customDate: Date = Date(),
        unitName: String = "KATAPANG",
        branchName: String = "SOREANG",
        kaunitName: String = "Atep Dani Nugraha",
        sp1Number: String = "",
        sp1Date: String = "",
        sp2Number: String = "",
        sp2Date: String = ""
    ): String {
        val cal = Calendar.getInstance().apply { time = customDate }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthStr = SimpleDateFormat("MMMM", idLocale).format(customDate)
        val monthShort = getMonthShort(cal.get(Calendar.MONTH))
        val year = cal.get(Calendar.YEAR)
        val fullDateStr = "$day $monthStr $year"

        val deadlineCal = Calendar.getInstance().apply {
            time = customDate
            val daysToAdd = when (spType) {
                SpType.SP1 -> 13
                SpType.SP2 -> 7
                SpType.SP3 -> 10
                SpType.PANGGILAN -> 3
            }
            add(Calendar.DAY_OF_MONTH, daysToAdd)
        }
        val deadlineDateStr = SimpleDateFormat("d MMMM yyyy", idLocale).format(deadlineCal.time)
        val deadlineDayName = SimpleDateFormat("EEEE", idLocale).format(deadlineCal.time)

        val rek = if (customer.noRekening.isNotBlank()) customer.noRekening else customer.cif
        val rekPrefix = if (rek.length >= 4) rek.take(4) else "3289"
        val noSurat = "316/${spType.code}/$rekPrefix/$monthShort/$year"
        val sphNomor = "$rek/$rekPrefix/${year.toString().takeLast(2)}"

        val plafondFormatted = formatRupiah(customer.plafond)
        val osFormatted = formatRupiah(customer.osPinjaman)
        val tgkPokokFormatted = formatRupiah(if (customer.tunggakanPokok > 0) customer.tunggakanPokok else customer.osPinjaman)
        val tgkBungaFormatted = formatRupiah(customer.tunggakanBunga)
        val penaltyFormatted = formatRupiah(customer.pinalty)

        val calcTotal = if (customer.totalTunggakan > 0) {
            customer.totalTunggakan
        } else {
            (if (customer.tunggakanPokok > 0) customer.tunggakanPokok else customer.osPinjaman) + customer.tunggakanBunga + customer.pinalty
        }
        val totalFormatted = formatRupiah(calcTotal)

        val isSp2 = spType == SpType.SP2
        val isSp3 = spType == SpType.SP3
        val resolvedSp1No = sp1Number.trim().ifBlank { "..../SP1/$rekPrefix/..../$year" }
        val resolvedSp1Date = sp1Date.trim().ifBlank { "..../..../$year" }
        val resolvedSp2No = sp2Number.trim().ifBlank { "..../SP2/$rekPrefix/..../$year" }
        val resolvedSp2Date = sp2Date.trim().ifBlank { "..../..../$year" }
        val posisiDateStr = "$day $monthStr tahun $year"

        val bodyWarning = when (spType) {
            SpType.SP1 -> "Sehubungan dengan hal tersebut diatas, apabila Saudara tidak menyelesaikan tunggakan tersebut selambat-lambatnya tanggal *$deadlineDateStr*, maka untuk selanjutnya BRI akan melakukan langkah hukum berupa penyelesaian melalui saluran hukum sesuai ketentuan yang berlaku."
            SpType.SP2 -> "Sehubungan dengan hal tersebut di atas, maka diharapkan Saudara untuk segera menyelesaikan / melunasi kewajiban tunggakan tersebut selambat - lambatnya tanggal *$deadlineDateStr*"
            SpType.SP3 -> "Mengingat sampai saat ini kami belum mendapatkan kepastian penyelesaian / pembayaran kewajiban sebagaimana tercatat diatas, maka diharapkan Saudara untuk *segera* menyelesaikan / melunasi kewajiban tunggakan tersebut selambat-lambatnya tanggal $deadlineDateStr"
            SpType.PANGGILAN -> "Kami mengharapkan kehadiran Saudara di Kantor BRI Unit $unitName pada hari *$deadlineDayName*, tanggal *$deadlineDateStr* pukul 09.00 WIB untuk bermusyawarah mencari solusi penyelesaian kewajiban kredit Saudara."
        }

        val openingSection = when {
            isSp2 -> """
1. Surat Pengakuan Hutang Nomor $sphNomor
2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date

Menunjuk Surat Pengakuan Hutang dan Surat Peringatan Pertama tersebut di atas, kami sampaikan bahwa sampai dengan saat ini Saudara masih belum menyelesaikan kewajiban di BRI. Dengan ini kami sampaikan kewajiban kredit Saudara posisi tanggal $posisiDateStr adalah sebagai berikut:
            """.trimIndent()
            isSp3 -> """
1. Surat Pengakuan Hutang Nomor $sphNomor
2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date
3. Surat Peringatan Kedua No $resolvedSp2No Tanggal $resolvedSp2Date

Menunjuk Surat Pengakuan Hutang dan Surat-surat Peringatan tersebut di atas, kami sampaikan bahwa sampai dengan saat ini ternyata Saudara tidak memenuhi kewajiban kredit Saudara yang telah menunggak.

Bersama ini kami sampaikan *"Peringatan Ketiga"* kepada saudara untuk segera menyelesaikan semua kewajiban yang tertunggak di BRI dimana kewajiban kredit saudara posisi tanggal $posisiDateStr adalah sebagai berikut:
            """.trimIndent()
            else -> "Menunjuk Surat Pengakuan Hutang Nomor $sphNomor, dengan ini kami sampaikan catatan kewajiban kredit Saudara posisi tanggal $fullDateStr untuk segera diselesaikan dengan rincian sebagai berikut:"
        }

        return """
*PT. BANK RAKYAT INDONESIA (PERSERO) TBK.*
*KC $branchName - UNIT $unitName*
━━━━━━━━━━━━━━━━━━━━━━━━━━
Nomor   : $noSurat
Perihal : *${spType.perihal}*

Kepada Yth.
Bapak/Ibu *${customer.namaNasabah.uppercase()}*
Di Tempat

$openingSection

• *No. Rekening* : $rek
• *Plafond* : Rp $plafondFormatted
• *Sisa Pokok* : Rp $osFormatted
• *Tunggakan Pokok* : Rp $tgkPokokFormatted
• *Tunggakan Bunga* : Rp $tgkBungaFormatted
• *Penalty* : Rp $penaltyFormatted
──────────────────────────
*TOTAL KEWAJIBAN : Rp $totalFormatted*
──────────────────────────

$bodyWarning

Demikian, atas perhatian dan kerjasamanya Saudara kami sampaikan terima kasih.

*PT. BANK RAKYAT INDONESIA (Persero) Tbk.*
*BRI UNIT $unitName*

*$kaunitName*
Kepala Unit
        """.trimIndent()
    }

    fun generatePdfFile(
        context: Context,
        customer: CustomerEntity,
        spType: SpType,
        customDate: Date = Date(),
        unitName: String = "KATAPANG",
        branchName: String = "SOREANG",
        city: String = "Kab. Bandung",
        kaunitName: String = "Atep Dani Nugraha",
        sp1Number: String = "",
        sp1Date: String = "",
        sp2Number: String = "",
        sp2Date: String = ""
    ): File? {
        val pdfDocument = PdfDocument()
        return try {
            val cal = Calendar.getInstance().apply { time = customDate }
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val monthStr = SimpleDateFormat("MMMM", idLocale).format(customDate)
            val monthShort = getMonthShort(cal.get(Calendar.MONTH))
            val year = cal.get(Calendar.YEAR)
            val fullDateStr = "$day $monthStr $year"

            val deadlineCal = Calendar.getInstance().apply {
                time = customDate
                val daysToAdd = when (spType) {
                    SpType.SP1 -> 13
                    SpType.SP2 -> 7
                    SpType.SP3 -> 10
                    SpType.PANGGILAN -> 3
                }
                add(Calendar.DAY_OF_MONTH, daysToAdd)
            }
            val deadlineDateStr = SimpleDateFormat("d MMMM yyyy", idLocale).format(deadlineCal.time)
            val deadlineDayName = SimpleDateFormat("EEEE", idLocale).format(deadlineCal.time)

            val rek = if (customer.noRekening.isNotBlank()) customer.noRekening else customer.cif
            val rekPrefix = if (rek.length >= 4) rek.take(4) else "3289"
            val noSurat = "316/${spType.code}/$rekPrefix/$monthShort/$year"
            val sphNomor = "$rek/$rekPrefix/${year.toString().takeLast(2)}"

            val plafondFormatted = formatRupiah(customer.plafond)
            val osFormatted = formatRupiah(customer.osPinjaman)
            val tgkPokokVal = if (customer.tunggakanPokok > 0) customer.tunggakanPokok else customer.osPinjaman
            val tgkPokokFormatted = formatRupiah(tgkPokokVal)
            val tgkBungaFormatted = formatRupiah(customer.tunggakanBunga)
            val penaltyFormatted = formatRupiah(customer.pinalty)

            val calcTotal = if (customer.totalTunggakan > 0) {
                customer.totalTunggakan
            } else {
                tgkPokokVal + customer.tunggakanBunga + customer.pinalty
            }
            val totalFormatted = formatRupiah(calcTotal)

            val desaStr = customer.desa.ifBlank { "Sukamukti" }
            val alamatStr = customer.alamat.ifBlank { "Kp Pasung Rt 2 Rw 5" }

            val isSp2 = spType == SpType.SP2
            val isSp3 = spType == SpType.SP3
            val isSp2Or3 = isSp2 || isSp3
            val resolvedSp1No = sp1Number.trim().ifBlank { "..../SP1/$rekPrefix/..../$year" }
            val resolvedSp1Date = sp1Date.trim().ifBlank { "..../..../$year" }
            val resolvedSp2No = sp2Number.trim().ifBlank { "..../SP2/$rekPrefix/..../$year" }
            val resolvedSp2Date = sp2Date.trim().ifBlank { "..../..../$year" }
            val posisiDateStr = "$day $monthStr tahun $year"

            val bodyParagraph2: CharSequence = when (spType) {
                SpType.SP1 -> {
                    "Sehubungan dengan hal tersebut diatas, apabila Saudara tidak memenuhi panggilan tunggakan tersebut selambat - lambatnya tanggal $deadlineDateStr maka untuk selanjutnya BRI akan melakukan langkah hukum berupa penyelesaian melalui saluran hukum sesuai dengan ketentuan yang berlaku."
                }
                SpType.SP2 -> {
                    "Sehubungan dengan hal tersebut di atas, maka diharapkan Saudara untuk segera menyelesaikan / melunasi kewajiban tunggakan tersebut selambat - lambatnya tanggal $deadlineDateStr"
                }
                SpType.SP3 -> {
                    val prefix = "Mengingat sampai saat ini kami belum mendapatkan kepastian penyelesaian / pembayaran kewajiban sebagaimana tercatat diatas, maka diharapkan Saudara untuk "
                    val boldWord = "segera"
                    val suffix = " menyelesaikan / melunasi kewajiban tunggakan tersebut selambat-lambatnya tanggal $deadlineDateStr"
                    SpannableStringBuilder(prefix + boldWord + suffix).apply {
                        setSpan(StyleSpan(Typeface.BOLD), prefix.length, prefix.length + boldWord.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
                SpType.PANGGILAN -> {
                    "Sehubungan dengan penyelesaian kewajiban kredit Saudara pada BRI, dengan ini kami mengharapkan kehadiran Saudara di Kantor BRI Unit $unitName pada hari $deadlineDayName, tanggal $deadlineDateStr pukul 09.00 WIB untuk bermusyawarah mencari solusi penyelesaian kewajiban kredit Saudara."
                }
            }

            val pageWidth = 595
            val pageHeight = 842
            val marginLeft = 46f
            val marginRight = 46f
            val contentWidth = pageWidth - marginLeft - marginRight

            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val regularTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            val boldTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                strokeWidth = 1f
                style = Paint.Style.STROKE
            }
            val boldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                strokeWidth = 1.6f
                style = Paint.Style.STROKE
            }
            val fillBlackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            val tableHeaderFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(241, 245, 249)
                style = Paint.Style.FILL
            }

            fun makePaint(size: Float, bold: Boolean = false, color: Int = Color.BLACK): TextPaint {
                return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = size
                    typeface = if (bold) boldTypeface else regularTypeface
                    this.color = color
                }
            }

            fun buildLayout(text: CharSequence, paint: TextPaint, width: Int, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout {
                return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
                    .setAlignment(align)
                    .setLineSpacing(2f, 1.15f)
                    .setIncludePad(false)
                    .build()
            }

            var y = 44f

            // 1. KOP SURAT: Logo BRI + Header Text
            val logoBitmap = try {
                BitmapFactory.decodeResource(context.resources, com.example.R.drawable.logobri2)
            } catch (_: Exception) {
                null
            }
            val logoSize = 54f
            if (logoBitmap != null) {
                val aspect = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
                val drawH = logoSize
                val drawW = drawH * aspect
                val dst = RectF(marginLeft, y, marginLeft + drawW, y + drawH)
                canvas.drawBitmap(logoBitmap, null, dst, null)
            }

            val kopTitlePaint = makePaint(13f, bold = true)
            val kopSubPaint = makePaint(11.5f, bold = true)
            val kopCenterX = pageWidth / 2f
            kopTitlePaint.textAlign = Paint.Align.CENTER
            kopSubPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("PT. BANK RAKYAT INDONESIA (PERSERO) TBK.", kopCenterX, y + 18f, kopTitlePaint)
            canvas.drawText("KC $branchName", kopCenterX, y + 34f, kopSubPaint)
            canvas.drawText("UNIT $unitName", kopCenterX, y + 50f, kopSubPaint)

            y += 74f

            // 2. NOMOR, PERIHAL & TUJUAN
            val metaPaint = makePaint(10f, bold = false)
            val metaBoldPaint = makePaint(10f, bold = true)
            val rightBlockX = marginLeft + contentWidth * 0.56f
            val rightBlockW = (pageWidth - marginRight - rightBlockX).toInt()

            canvas.drawText("Nomor   : $noSurat", marginLeft, y, metaPaint)
            canvas.drawText("$city, $fullDateStr", rightBlockX, y, metaPaint)

            canvas.drawText("Perihal : ${spType.perihal}", marginLeft, y + 16f, metaBoldPaint)

            val recipientY = y + 18f
            canvas.drawText("Kepada Yth,", rightBlockX, recipientY, metaPaint)
            val nameLayout = buildLayout(customer.namaNasabah.uppercase(), metaBoldPaint, rightBlockW)
            canvas.save()
            canvas.translate(rightBlockX, recipientY + 5f)
            nameLayout.draw(canvas)
            canvas.restore()

            val addrText = "$alamatStr\n$desaStr\nKec. $unitName"
            val addrLayout = buildLayout(addrText, metaPaint, rightBlockW)
            canvas.save()
            canvas.translate(rightBlockX, recipientY + 5f + nameLayout.height + 2f)
            addrLayout.draw(canvas)
            canvas.restore()

            val rightTotalBottom = recipientY + 5f + nameLayout.height + 2f + addrLayout.height
            y = maxOf(y + 40f, rightTotalBottom) + 18f

            // 3. SPH / Referensi Surat
            val bodyPaint = makePaint(10f, bold = false)
            if (isSp2) {
                val refText = "1. Surat Pengakuan Hutang Nomor $sphNomor\n2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date"
                val refLayout = buildLayout(refText, bodyPaint, contentWidth.toInt())
                canvas.save()
                canvas.translate(marginLeft, y)
                refLayout.draw(canvas)
                canvas.restore()
                y += refLayout.height + 16f

                val openingText = "Menunjuk Surat Pengakuan Hutang dan Surat Peringatan Pertama tersebut di atas, kami sampaikan bahwa sampai dengan saat ini Saudara masih belum menyelesaikan kewajiban di BRI. Dengan ini kami sampaikan kewajiban kredit Saudara posisi tanggal $posisiDateStr adalah sebagai berikut:"
                val openingLayout = buildLayout(openingText, bodyPaint, contentWidth.toInt())
                canvas.save()
                canvas.translate(marginLeft, y)
                openingLayout.draw(canvas)
                canvas.restore()
                y += openingLayout.height + 14f
            } else if (isSp3) {
                val refText = "1. Surat Pengakuan Hutang Nomor $sphNomor\n2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date\n3. Surat Peringatan Kedua No $resolvedSp2No Tanggal $resolvedSp2Date"
                val refLayout = buildLayout(refText, bodyPaint, contentWidth.toInt())
                canvas.save()
                canvas.translate(marginLeft, y)
                refLayout.draw(canvas)
                canvas.restore()
                y += refLayout.height + 16f

                val opening1 = "Menunjuk Surat Pengakuan Hutang dan Surat-surat Peringatan tersebut di atas, kami sampaikan bahwa sampai dengan saat ini ternyata Saudara tidak memenuhi kewajiban kredit Saudara yang telah menunggak."
                val opening1Layout = buildLayout(opening1, bodyPaint, contentWidth.toInt())
                canvas.save()
                canvas.translate(marginLeft, y)
                opening1Layout.draw(canvas)
                canvas.restore()
                y += opening1Layout.height + 10f

                val p2Prefix = "Bersama ini kami sampaikan "
                val p2Bold = "\"Peringatan Ketiga\""
                val p2Suffix = " kepada saudara untuk segera menyelesaikan semua kewajiban yang tertunggak di BRI dimana kewajiban kredit saudara posisi tanggal $posisiDateStr adalah sebagai berikut:"
                val opening2 = SpannableStringBuilder(p2Prefix + p2Bold + p2Suffix).apply {
                    setSpan(StyleSpan(Typeface.BOLD), p2Prefix.length, p2Prefix.length + p2Bold.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                val opening2Layout = buildLayout(opening2, bodyPaint, contentWidth.toInt())
                canvas.save()
                canvas.translate(marginLeft, y)
                opening2Layout.draw(canvas)
                canvas.restore()
                y += opening2Layout.height + 14f
            } else {
                val sphPaint = makePaint(10f, bold = true)
                canvas.drawText("Surat Pengakuan Hutang Nomor $sphNomor", marginLeft, y, sphPaint)
                y += 7f
                canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, boldLinePaint)
                y += 16f

                val openingText = "Menunjuk Surat Pengakuan Hutang tersebut diatas dengan ini kami sampaikan bahwa berdasarkan catatan administrasi yang ada pada BRI, berikut kami sampaikan kewajiban kredit Saudara posisi tanggal $fullDateStr untuk segera diselesaikan dengan rincian sebagai berikut :"
                val openingLayout = buildLayout(openingText, bodyPaint, contentWidth.toInt())
                canvas.save()
                canvas.translate(marginLeft, y)
                openingLayout.draw(canvas)
                canvas.restore()
                y += openingLayout.height + 14f
            }

            // 5. TABEL RINCIAN (7 kolom matching HTML)
            val colFractions = floatArrayOf(0.20f, 0.13f, 0.13f, 0.13f, 0.13f, 0.11f, 0.17f)
            val colWidths = colFractions.map { it * contentWidth }
            val colXs = FloatArray(colWidths.size + 1)
            colXs[0] = marginLeft
            for (i in colWidths.indices) {
                colXs[i + 1] = colXs[i] + colWidths[i]
            }

            val row1H = 22f
            val row2H = 18f
            val rowSubH = 15f
            val rowDataH = 26f
            val tableTop = y
            val headerBottom = tableTop + row1H + row2H + rowSubH
            val tableBottom = headerBottom + rowDataH

            // Header shaded background
            canvas.drawRect(colXs[0], tableTop, colXs[7], tableTop + row1H + row2H, tableHeaderFillPaint)
            // Outer border
            canvas.drawRect(colXs[0], tableTop, colXs[7], tableBottom, linePaint)

            // Vertical dividers
            for (i in 1..6) {
                val startY = if (i == 4) tableTop + row1H else tableTop
                canvas.drawLine(colXs[i], startY, colXs[i], tableBottom, linePaint)
            }
            // Horizontal dividers
            canvas.drawLine(colXs[3], tableTop + row1H, colXs[5], tableTop + row1H, linePaint)
            canvas.drawLine(colXs[0], tableTop + row1H + row2H, colXs[7], tableTop + row1H + row2H, linePaint)
            canvas.drawLine(colXs[0], headerBottom, colXs[7], headerBottom, linePaint)

            val thPaint = makePaint(8f, bold = true)
            val thSmallPaint = makePaint(7.5f, bold = false)
            val tdPaint = makePaint(8f, bold = false)
            val tdBoldPaint = makePaint(8f, bold = true, color = Color.rgb(185, 28, 28))

            fun drawCenteredInCell(text: String, left: Float, top: Float, right: Float, bottom: Float, paint: TextPaint) {
                val w = ((right - left) - 4f).toInt().coerceAtLeast(1)
                val layout = buildLayout(text, paint, w, Layout.Alignment.ALIGN_CENTER)
                val dy = top + ((bottom - top) - layout.height) / 2f
                canvas.save()
                canvas.translate(left + 2f, dy)
                layout.draw(canvas)
                canvas.restore()
            }

            val h1Bottom = tableTop + row1H + row2H
            drawCenteredInCell("Nomor\nRekening", colXs[0], tableTop, colXs[1], h1Bottom, thPaint)
            drawCenteredInCell("Plafond", colXs[1], tableTop, colXs[2], h1Bottom, thPaint)
            drawCenteredInCell("Sisa\nPokok", colXs[2], tableTop, colXs[3], h1Bottom, thPaint)
            drawCenteredInCell("Tunggakan", colXs[3], tableTop, colXs[5], tableTop + row1H, thPaint)
            drawCenteredInCell("Pokok", colXs[3], tableTop + row1H, colXs[4], h1Bottom, thPaint)
            drawCenteredInCell("Bunga", colXs[4], tableTop + row1H, colXs[5], h1Bottom, thPaint)
            drawCenteredInCell("Penalty", colXs[5], tableTop, colXs[6], h1Bottom, thPaint)
            drawCenteredInCell("Total Kewajiban\nTunggakan", colXs[6], tableTop, colXs[7], h1Bottom, thPaint)

            val subLabels = listOf("(1)", "(2)", "(3)", "(4)", "(5)", "(6)", "")
            for (i in subLabels.indices) {
                drawCenteredInCell(subLabels[i], colXs[i], h1Bottom, colXs[i + 1], headerBottom, thSmallPaint)
            }

            val rowValues = if (isSp2Or3) {
                listOf(
                    rek,
                    "Rp.\n$plafondFormatted",
                    "Rp.\n$osFormatted",
                    "Rp.\n$tgkPokokFormatted",
                    "Rp.\n$tgkBungaFormatted",
                    "Rp.\n$penaltyFormatted",
                    "Rp.\n$totalFormatted"
                )
            } else {
                listOf(
                    rek,
                    plafondFormatted,
                    osFormatted,
                    tgkPokokFormatted,
                    tgkBungaFormatted,
                    penaltyFormatted,
                    totalFormatted
                )
            }
            val sp2TotalPaint = makePaint(8f, bold = true, color = Color.BLACK)
            for (i in rowValues.indices) {
                drawCenteredInCell(
                    rowValues[i],
                    colXs[i],
                    headerBottom,
                    colXs[i + 1],
                    tableBottom,
                    when {
                        i == rowValues.lastIndex && isSp2Or3 -> sp2TotalPaint
                        i == rowValues.lastIndex -> tdBoldPaint
                        else -> tdPaint
                    }
                )
            }

            if (isSp2Or3) {
                val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 7f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                    color = Color.BLACK
                }
                canvas.drawText(
                    "Catatan : Kewajiban tersebut diatas belum termasuk bunga, denda dan biaya lain yang akan timbul kemudian hari",
                    marginLeft,
                    tableBottom + 10f,
                    notePaint
                )
                y = tableBottom + 24f
            } else {
                y = tableBottom + 16f
            }

            // 6. PARAGRAF PERINGATAN + PENUTUP
            val warningLayout = buildLayout(bodyParagraph2, bodyPaint, contentWidth.toInt())
            canvas.save()
            canvas.translate(marginLeft, y)
            warningLayout.draw(canvas)
            canvas.restore()
            y += warningLayout.height + 12f

            val closingText = "Demikian, atas perhatian dan kerjasamanya Saudara kami sampaikan terima kasih."
            val closingLayout = buildLayout(closingText, bodyPaint, contentWidth.toInt())
            canvas.save()
            canvas.translate(marginLeft, y)
            closingLayout.draw(canvas)
            canvas.restore()
            y += closingLayout.height + 24f

            // 7. BLOK TANDA TANGAN + QR VALIDASI
            val sigCenterX = marginLeft + contentWidth * 0.75f
            val sigPaint = makePaint(9.5f, bold = true).apply { textAlign = Paint.Align.CENTER }
            val sigSubPaint = makePaint(9.5f, bold = false).apply { textAlign = Paint.Align.CENTER }
            val sigUnderlinePaint = makePaint(9.5f, bold = true).apply {
                textAlign = Paint.Align.CENTER
                isUnderlineText = true
            }

            canvas.drawText("PT. BANK RAKYAT INDONESIA (Persero) Tbk.", sigCenterX, y, sigPaint)
            canvas.drawText("BRI UNIT $unitName", sigCenterX, y + 14f, sigPaint)

            val qrTop = y + 24f
            val qrSize = 64f
            val qrLeft = sigCenterX - qrSize / 2f
            val scale = qrSize / 76f

            fun drawQrRect(rx: Float, ry: Float, rw: Float, rh: Float, strokeOnly: Boolean = false) {
                val r = RectF(
                    qrLeft + rx * scale,
                    qrTop + ry * scale,
                    qrLeft + (rx + rw) * scale,
                    qrTop + (ry + rh) * scale
                )
                if (strokeOnly) {
                    val qrStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.BLACK
                        style = Paint.Style.STROKE
                        strokeWidth = 2.5f * scale
                    }
                    canvas.drawRect(r, qrStroke)
                } else {
                    canvas.drawRect(r, fillBlackPaint)
                }
            }

            drawQrRect(4f, 4f, 22f, 22f, strokeOnly = true)
            drawQrRect(9f, 9f, 12f, 12f)
            drawQrRect(50f, 4f, 22f, 22f, strokeOnly = true)
            drawQrRect(55f, 9f, 12f, 12f)
            drawQrRect(4f, 50f, 22f, 22f, strokeOnly = true)
            drawQrRect(9f, 55f, 12f, 12f)
            drawQrRect(32f, 6f, 4f, 4f)
            drawQrRect(40f, 6f, 4f, 4f)
            drawQrRect(36f, 14f, 4f, 4f)
            drawQrRect(32f, 22f, 8f, 4f)
            drawQrRect(8f, 32f, 4f, 8f)
            drawQrRect(18f, 36f, 6f, 4f)
            drawQrRect(28f, 30f, 6f, 6f)
            drawQrRect(40f, 32f, 6f, 6f)
            drawQrRect(52f, 30f, 8f, 4f)
            drawQrRect(64f, 34f, 6f, 6f)
            drawQrRect(32f, 42f, 6f, 6f)
            drawQrRect(42f, 44f, 8f, 4f)
            drawQrRect(54f, 42f, 4f, 8f)
            drawQrRect(62f, 50f, 6f, 4f)
            drawQrRect(32f, 54f, 4f, 8f)
            drawQrRect(40f, 56f, 6f, 6f)
            drawQrRect(50f, 56f, 6f, 4f)
            drawQrRect(60f, 62f, 8f, 6f)
            drawQrRect(34f, 66f, 8f, 4f)
            drawQrRect(46f, 64f, 6f, 6f)

            val kaunitY = qrTop + qrSize + 16f
            canvas.drawText(kaunitName, sigCenterX, kaunitY, sigUnderlinePaint)
            canvas.drawText("Kepala Unit", sigCenterX, kaunitY + 14f, sigSubPaint)

            // 8. TINDASAN
            val tindasanPaint = makePaint(8.5f, bold = false)
            val tindasanY = maxOf(kaunitY + 34f, pageHeight - 74f)
            canvas.drawText("Tindasan :", marginLeft, tindasanY, tindasanPaint)
            canvas.drawText("- Arsip", marginLeft, tindasanY + 12f, tindasanPaint)
            if (isSp2Or3) {
                canvas.drawText("- Branch Office", marginLeft, tindasanY + 24f, tindasanPaint)
            }
            if (isSp3) {
                canvas.drawText("- Regional Office", marginLeft, tindasanY + 36f, tindasanPaint)
            }

            pdfDocument.finishPage(page)

            val outputDir = File(context.cacheDir, "sp_letters").apply { mkdirs() }
            val safeName = customer.namaNasabah
                .replace(Regex("[^A-Za-z0-9_-]+"), "_")
                .trim('_')
                .ifBlank { "Nasabah" }
            val pdfFile = File(outputDir, "${spType.code}_${safeName}.pdf")
            FileOutputStream(pdfFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
            pdfFile
        } catch (e: Exception) {
            null
        } finally {
            pdfDocument.close()
        }
    }

    fun sendPdfToWhatsApp(
        context: Context,
        targetPhone: String,
        pdfFile: File,
        caption: String = ""
    ) {
        try {
            val pdfUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            var cleanPhone = targetPhone.replace(Regex("[^0-9]"), "")
            if (cleanPhone.startsWith("8")) {
                cleanPhone = "0$cleanPhone"
            }
            val formattedPhone = if (cleanPhone.startsWith("0")) {
                "62${cleanPhone.substring(1)}"
            } else {
                cleanPhone
            }

            val pm = context.packageManager
            val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0)
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdfUri)
                if (caption.isNotBlank()) {
                    putExtra(Intent.EXTRA_TEXT, caption)
                }
                clipData = ClipData.newRawUri("Surat Peringatan", pdfUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (waPackage != null) {
                    setPackage(waPackage)
                    if (formattedPhone.length >= 9) {
                        putExtra("jid", "$formattedPhone@s.whatsapp.net")
                    }
                }
            }

            if (waPackage != null) {
                try {
                    context.startActivity(shareIntent)
                    return
                } catch (_: Exception) {
                    // Fall through to generic chooser
                }
            }

            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdfUri)
                if (caption.isNotBlank()) {
                    putExtra(Intent.EXTRA_TEXT, caption)
                }
                clipData = ClipData.newRawUri("Surat Peringatan", pdfUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(fallbackIntent, "Kirim Surat PDF ke WhatsApp").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal mengirim PDF ke WhatsApp: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendToWhatsApp(context: Context, targetPhone: String, message: String) {
        try {
            var cleanPhone = targetPhone.replace(Regex("[^0-9]"), "")
            if (cleanPhone.startsWith("8")) {
                cleanPhone = "0" + cleanPhone
            }
            val formattedPhone = if (cleanPhone.startsWith("0")) {
                "62" + cleanPhone.substring(1)
            } else {
                cleanPhone
            }

            val encodedMsg = URLEncoder.encode(message, "UTF-8")
            val uri = if (formattedPhone.length >= 7) {
                Uri.parse("whatsapp://send?phone=$formattedPhone&text=$encodedMsg")
            } else {
                Uri.parse("whatsapp://send?text=$encodedMsg")
            }

            val intent = Intent(Intent.ACTION_VIEW, uri)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                // Fallback to general share intent if direct whatsapp schema fails
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    setPackage("com.whatsapp")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(shareIntent)
            } catch (ex: Exception) {
                Toast.makeText(context, "Aplikasi WhatsApp tidak ditemukan!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
