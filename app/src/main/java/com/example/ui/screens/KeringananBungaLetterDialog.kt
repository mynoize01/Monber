package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.util.KeringananBungaPdfGenerator
import com.example.ui.util.KeringananComputedData
import kotlinx.coroutines.launch
import java.text.NumberFormat

@Composable
fun KeringananBungaLetterPreview(
    formData: KeringananBungaFormData,
    formatter: NumberFormat,
    onCopyText: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExportingPdf by remember { mutableStateOf(false) }

    val d = remember(formData) { KeringananBungaPdfGenerator.computeData(formData) }
    val fmt: (Long) -> String = remember(formatter) { { v -> formatter.format(v) } }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("keringanan_bunga_preview"),
        color = Color(0xFFE2E8F0)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Top blue header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF003B73), Color(0xFF005FAF))
                        ),
                        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                    )
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("keringanan_preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Form",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preview 6 Halaman Surat",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${d.namaNasabah} • 1 File PDF (Hal. 1–6)",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Scrollable preview of all 6 pages strictly ordered 1 → 6
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PreviewPageCard(1, "Surat Permohonan Keringanan (Nasabah)") { PreviewPage1(d) }
                PreviewPageCard(2, "Berita Acara Negosiasi Penyelesaian Kupedes") { PreviewPage2(d, fmt) }
                PreviewPageCard(3, "Surat Permohonan Keringanan (Unit ke KC)") { PreviewPage3(d, fmt) }
                PreviewPageCard(4, "Analisis Penyelesaian Kupedes (I & II)") { PreviewPage4(d, fmt) }
                PreviewPageCard(5, "Lembaran Lanjutan ke-2 (Perhitungan & Kesimpulan)") { PreviewPage5(d, fmt) }
                PreviewPageCard(6, "Lembaran Lanjutan ke-3 (Usul/Putusan & Pemutus)") { PreviewPage6(d, fmt) }
            }

            // Bottom action bar: Copy + Export 1 PDF (6 pages)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyText,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Salin Teks",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155)
                        )
                    }

                    Button(
                        onClick = {
                            if (isExportingPdf) return@Button
                            isExportingPdf = true
                            scope.launch {
                                val res = KeringananBungaPdfGenerator.generatePdf(context, formData, formatter)
                                isExportingPdf = false
                                res.onSuccess { pdfFile ->
                                    val shared = KeringananBungaPdfGenerator.sharePdf(context, pdfFile, d.namaNasabah)
                                    if (!shared) {
                                        Toast.makeText(context, "PDF dibuat, namun gagal membuka menu bagikan", Toast.LENGTH_SHORT).show()
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(context, "Gagal membuat PDF: ${err.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF005FAF)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = 48.dp)
                            .testTag("keringanan_export_pdf_button")
                    ) {
                        if (isExportingPdf) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Membuat PDF...", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export PDF (6 Hal)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPageCard(pageNo: Int, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF003B73)
        ) {
            Text(
                text = "Halaman $pageNo/6 • $title",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                content = content
            )
        }
    }
}

@Composable
private fun BriMiniHeader() {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("PT. BANK RAKYAT INDONESIA (PERSERO) Tbk.", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black, textAlign = TextAlign.Center)
        Text("UNIT KATAPANG KANTOR CABANG SOREANG", fontSize = 8.5.sp, color = Color.Black, textAlign = TextAlign.Center)
        Text("Jl Raya Katapang KM 11.5 Katapang", fontSize = 7.5.sp, color = Color(0xFF334155), textAlign = TextAlign.Center)
    }
}

@Composable
private fun KvLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 8.8.sp, fontFamily = FontFamily.Serif, color = Color.Black, modifier = Modifier.weight(0.34f))
        Text(": ", fontSize = 8.8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
        Text(value, fontSize = 8.8.sp, fontFamily = FontFamily.Serif, color = Color.Black, modifier = Modifier.weight(0.66f))
    }
}

@Composable
private fun PreviewPage1(d: KeringananComputedData) {
    Spacer(Modifier.height(6.dp))
    Text("SURAT PERMOHONAN KERINGANAN\nPEMBAYARAN BUNGA PINJAMAN", fontSize = 9.8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    Text("Saya yang bertanda tangan di bawah ini :", fontSize = 8.8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    KvLine("Nama", d.namaNasabah)
    KvLine("Alamat", d.alamat)
    Spacer(Modifier.height(4.dp))
    Text("Mengajukan permohonan keringanan pembayaran bunga pinjaman dengan nomor rekening ${d.noRekPinjaman}.", fontSize = 8.8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("Mengingat usaha ${d.jenisUsaha} saya mengalami kemacetan/kebangkrutan, maka dalam melunasi tunggakan pinjaman saya memohon keringanan pembayaran bunga.", fontSize = 8.8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("Demikian surat permohonan ini saya sampaikan. Atas perhatiannya saya ucapkan terima kasih.", fontSize = 8.8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Spacer(Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Hormat saya,\n${d.todayFull}", fontSize = 8.6.sp, fontFamily = FontFamily.Serif, textAlign = TextAlign.Center, color = Color.Black)
            Spacer(Modifier.height(28.dp))
            Text("( ${d.namaNasabah} )", fontSize = 8.8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black)
        }
    }
}

@Composable
private fun PreviewPage2(d: KeringananComputedData, fmt: (Long) -> String) {
    BriMiniHeader()
    Spacer(Modifier.height(4.dp))
    Text("BERITA ACARA", fontSize = 9.8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text("NEGOSIASI PENYELESAIAN KUPEDES", fontSize = 9.8.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
    Text("Pada Hari Ini ${d.todayDayName} Tanggal ${d.todayFull}, Yang bertanda tangan dibawah ini :", fontSize = 8.5.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    KvLine("Nama", d.namaNasabah)
    KvLine("Alamat", d.alamat)
    KvLine("Jenis Usaha", "Mengingat usaha (${d.jenisUsaha}) ymp sudah mengalami kemacetan, maka untuk melunasi tunggakan pinjamannya akan dibayar dari simpanan.")
    Text("selanjutnya di sebut PIHAK PERTAMA", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black)
    Spacer(Modifier.height(2.dp))
    KvLine("Nama", d.namaKaunit)
    KvLine("Unit Kerja", "BRI Unit Katapang")
    KvLine("Jabatan", "Kepala Unit")
    Text("selanjutnya di sebut PIHAK KEDUA", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black)
    Spacer(Modifier.height(4.dp))
    Text("Telah melakukan negosiasi penyelesaian Kupedes atas nama ${d.namaNasabah} Dengan nomor rekening ${d.noRekPinjaman}.", fontSize = 8.5.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    listOf(
        "1, Sisa seluruh kewajiban debitur (pokok + bunga) sebesar Rp. ${fmt(d.jumlahTunggakan)},-",
        "2, Kemampuan debitur membayar sebesar Rp. ${fmt(d.totalPelunasan)},-",
        "3, Keringanan bunga yang diberikan sebesar Rp. ${fmt(d.keringananBunga)},-",
        "4, Sumber pembayaran pelunasan KUPEDES dari rekening ${d.jenisSimpanan} ${d.namaRekening} No. ${d.noRekSimpanan}",
        "5, Batas waktu pelunasan/penyelesaian maksimal 30 (tiga puluh) hari kerja setelah tanggal putusan",
        "6, Syarat batal"
    ).forEach { Text(it, fontSize = 8.4.sp, fontFamily = FontFamily.Serif, color = Color.Black) }
    Text("Demikian, negosiasi ini kami lakukan tanpa adanya tekanan dari pihak manapun.", fontSize = 8.4.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Spacer(Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("PIHAK KEDUA", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black)
            Spacer(Modifier.height(28.dp))
            Text("( ${d.namaKaunit} )", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black)
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("PIHAK PERTAMA", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black)
            Spacer(Modifier.height(28.dp))
            Text("( ${d.namaNasabah} )", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.Black)
        }
    }
}

@Composable
private fun PreviewPage3(d: KeringananComputedData, fmt: (Long) -> String) {
    BriMiniHeader()
    HorizontalDivider(color = Color.Black, thickness = 0.9.dp)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(0.55f)) {
            Text("Nomor : B.   /MKR/${d.romanMonth}/${d.yearStr}", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
            Text("Lampiran :", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
            Text("Perihal : Permohonan Keringanan Pembayaran Bunga", fontSize = 8.2.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black)
        }
        Column(modifier = Modifier.weight(0.45f)) {
            Text(d.todayFull, fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
            Text("Kepada Yth.\nBapak Pemimpin Cabang\nBank Rakyat Indonesia\nKantor Cabang Soreang\nDi Tempat", fontSize = 8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
        }
    }
    Text("Dengan hormat,\nSehubungan dengan adanya permohonan keringanan bunga pada tanggal ${d.todayFull} atas nama ${d.namaNasabah} yang sekarang dalam status ${d.kolektibilitas}.", fontSize = 8.3.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("Adapun rincian rekening ymp. adalah sebagai berikut :", fontSize = 8.3.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    KvLine("Jaminan", "${d.buktiKepemilikan}, No. ${d.nomorAgunan}\nAn. ${d.namaPemilikAgunan}\nLuas ${d.luasTanah} m²")
    KvLine("THLS", "Rp. ${fmt(d.thlsRealisasi)},-")
    KvLine("No. Rekening", d.noRekPinjaman)
    KvLine("Status Tunggakan", d.kolektibilitas)
    KvLine("Atas Nama", d.namaNasabah)
    KvLine("Alamat", d.alamat)
    KvLine("Tgl. Realisasi", "${d.tglRealisasiLong} • JW: ${if (d.tenorBulan > 0) "${d.tenorBulan} bln" else "-"}")
    KvLine("Plafond Awal", "Rp. ${fmt(d.plafondAwal)},-")
    KvLine("Bunga", "Rp. ${fmt(d.kewajibanBunga)},-")
    KvLine("Pokok dibayar", "Rp. ${fmt(d.pokokDibayar)},-")
    KvLine("Bunga dibayar", "Rp. ${fmt(d.bungaDibayar)},-")
    Text("Adapun rincian tunggakan ymp. :", fontSize = 8.3.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif, color = Color.Black)
    KvLine("Tunggakan Pokok", "Rp. ${fmt(d.tunggakanPokok)},-")
    KvLine("Tunggakan Bunga", "Rp. ${fmt(d.tunggakanBunga)},- (+)")
    KvLine("Jumlah Tunggakan", "Rp. ${fmt(d.jumlahTunggakan)},-")
    Text("(${d.terbilangTunggakan})", fontSize = 7.9.sp, fontStyle = FontStyle.Italic, fontFamily = FontFamily.Serif, color = Color(0xFF334155))
    KvLine("Perm. Keringanan Bunga", "Rp. ${fmt(d.keringananBunga)},-")
    Text("Sumber bayar: ${d.jenisSimpanan} • No. Rek ${d.noRekSimpanan} • A.n. ${d.namaRekening}", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("BANK RAKYAT INDONESIA\nUNIT KATAPANG", fontSize = 8.2.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, textAlign = TextAlign.Center, color = Color.Black)
            Spacer(Modifier.height(22.dp))
            Text(d.namaKaunit, fontSize = 8.3.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black)
            Text("Kepala Unit", fontSize = 8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
        }
    }
}

@Composable
private fun PreviewPage4(d: KeringananComputedData, fmt: (Long) -> String) {
    BriMiniHeader()
    Text("ANALISIS PENYELESAIAN KUPEDES", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text("I. DATA DEBITUR", fontSize = 8.8.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black)
    KvLine("1. Nama", d.namaNasabah)
    KvLine("2. Alamat", d.alamat)
    KvLine("3. Jenis Usaha", d.jenisUsaha)
    Text("4. Data pinjaman posisi s/d ${d.todayDmy}: Rp. ${fmt(d.jumlahTunggakan)},-", fontSize = 8.3.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    MiniGridTable(
        headers = listOf("Fasilitas", "Plafond", "Pokok", "Tgk Bng", "Jumlah"),
        rows = listOf(
            listOf(d.segmenFasilitas, fmt(d.plafondAwal), fmt(d.tunggakanPokok), fmt(d.tunggakanBunga), fmt(d.jumlahTunggakan)),
            listOf("Jumlah", fmt(d.plafondAwal), fmt(d.tunggakanPokok), fmt(d.tunggakanBunga), fmt(d.jumlahTunggakan))
        )
    )
    Text("Tgl. Realisasi: ${d.tglRealisasiDmy} • Tgl. Jt. Tempo: ${d.tglJtDmy}", fontSize = 7.8.sp, fontFamily = FontFamily.Serif, color = Color(0xFF334155))
    Text("5. Bunga diterima sejak realisasi: Rp. ${fmt(d.bungaDibayar)},-", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("6. Kolektibilitas: ${d.kolektibilitas}", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("8. Data Agunan:", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    MiniGridTable(
        headers = listOf("Jenis", "Bukti/No", "THLS Kini", "THLS Real", "Pengikatan"),
        rows = listOf(
            listOf(d.jenisAgunan, "${d.buktiKepemilikan} ${d.nomorAgunan}", fmt(d.thlsSaatIni), fmt(d.thlsRealisasi), "${d.pengikatan} ${d.noPengikatan}".trim())
        )
    )
    Text("II. DATA DEBITUR", fontSize = 8.8.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("1. Tujuan Semula: Tambahan modal ${d.jenisUsaha}\n2. Realisasi Penggunaan: Tambahan modal ${d.jenisUsaha}\n3. Integritas: Debitur mempunyai itikad baik melunasi pinjaman di BRI Unit Katapang\n4. Penyebab Bermasalah: Usaha ymp. (${d.jenisUsaha}) mengalami kemacetan", fontSize = 8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
}

@Composable
private fun PreviewPage5(d: KeringananComputedData, fmt: (Long) -> String) {
    Text("Lembaran lanjutan ke-2", fontSize = 7.5.sp, color = Color(0xFF475569), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
    Text("PT. BANK RAKYAT INDONESIA (PERSERO) Tbk.", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
    Text("5. Alternatif Penyelesaian Masalah — a. Perhitungan Keringanan Bunga", fontSize = 8.3.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    val totalKewajiban = d.plafondAwal + d.kewajibanBunga
    val totalSetoran = d.pokokDibayar + d.bungaDibayar
    MiniGridTable(
        headers = listOf("Keterangan", "Pokok", "Bunga", "Jumlah"),
        rows = listOf(
            listOf("Kewajiban sejak realisasi", fmt(d.plafondAwal), fmt(d.kewajibanBunga), fmt(totalKewajiban)),
            listOf("Setoran diterima", fmt(d.pokokDibayar), fmt(d.bungaDibayar), fmt(totalSetoran)),
            listOf("Sisa kewajiban", fmt(d.tunggakanPokok), fmt(d.tunggakanBunga), fmt(d.jumlahTunggakan)),
            listOf("Kesanggupan membayar", fmt(d.tunggakanPokok), fmt(d.kesanggupanBunga), fmt(d.totalPelunasan)),
            listOf("Keringanan", "-", fmt(d.keringananBunga), fmt(d.keringananBunga)),
            listOf("% keringanan", "-", d.persenKeringananStr, "-")
        )
    )
    Text("b. Alternatif Penyelesaian Lainnya: Tidak ada", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("6. Pertimbangan: Debitur siap bertanggung jawab dan melunasi sisa pinjamannya di BRI Unit Katapang", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("III. KESIMPULAN", fontSize = 8.8.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black)
    Text("a. Usaha ymp. (${d.jenisUsaha}) mengalami kemacetan\nb. Sumber keuangan pembayaran Kupedes dari rekening ${d.jenisSimpanan} norek. ${d.noRekSimpanan} a.n. ${d.namaRekening}", fontSize = 8.2.sp, fontFamily = FontFamily.Serif, color = Color.Black)
}

@Composable
private fun PreviewPage6(d: KeringananComputedData, fmt: (Long) -> String) {
    Text("Lembaran lanjutan ke-3", fontSize = 7.5.sp, color = Color(0xFF475569), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
    Text("PT. BANK RAKYAT INDONESIA (PERSERO) Tbk.", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
    Text("IV. USUL/PUTUSAN PENYELESAIAN KREDIT", fontSize = 8.8.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black)
    KvLine("Nama Pemohon", d.namaNasabah)
    KvLine("Usul Pokok", "Rp. ${fmt(d.tunggakanPokok)}")
    KvLine("Usul Bunga", "Rp. ${fmt(d.kesanggupanBunga)},- (+)")
    KvLine("Jumlah Bayar", "Rp. ${fmt(d.totalPelunasan)},-")
    KvLine("Keringanan Bunga", "Rp. ${fmt(d.keringananBunga)},-")
    KvLine("Jangka Waktu", "Maksimal 30 (tiga puluh) hari kerja setelah tanggal putusan")
    KvLine("Kolektibilitas", d.kolektibilitas)
    Text("2. Syarat & Ketentuan: Dana dipastikan ada di rekening BRI; apabila lewat waktu disepakati debitur tidak menyelesaikan maka putusan batal.", fontSize = 8.sp, fontFamily = FontFamily.Serif, color = Color.Black)
    Spacer(Modifier.height(4.dp))
    Text("V. PEJABAT PEMRAKARSA & PEMUTUS", fontSize = 8.8.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, fontFamily = FontFamily.Serif, color = Color.Black)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniSignCol("Mantri", d.namaMantri, d.todayFull, Modifier.weight(1f))
        MiniSignCol("Kepala Unit", d.namaKaunit, d.todayFull, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniSignCol(d.jabatanPemutus1, d.namaPemutus1, d.monthYear, Modifier.weight(1f))
        MiniSignCol(d.jabatanPemutus2, d.namaPemutus2, d.monthYear, Modifier.weight(1f))
    }
}

@Composable
private fun MiniGridTable(headers: List<String>, rows: List<List<String>>) {
    Column(modifier = Modifier.fillMaxWidth().border(0.7.dp, Color.Black)) {
        Row(modifier = Modifier.fillMaxWidth().background(Color(0xFFD9D9D9))) {
            headers.forEachIndexed { idx, h ->
                Text(
                    h,
                    fontSize = 7.4.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(if (idx == 0) 1.5f else 1f).padding(horizontal = 3.dp, vertical = 3.dp)
                )
            }
        }
        rows.forEach { cols ->
            HorizontalDivider(color = Color.Black, thickness = 0.6.dp)
            Row(modifier = Modifier.fillMaxWidth()) {
                cols.forEachIndexed { idx, v ->
                    Text(
                        v,
                        fontSize = 7.2.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color.Black,
                        textAlign = if (idx == 0) TextAlign.Start else TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(if (idx == 0) 1.5f else 1f).padding(horizontal = 3.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSignCol(role: String, name: String, date: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .border(0.6.dp, Color(0xFF94A3B8), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(role, fontSize = 7.8.sp, color = Color(0xFF475569), fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(date, fontSize = 7.sp, color = Color(0xFF64748B), fontFamily = FontFamily.Serif, maxLines = 1)
        Spacer(Modifier.height(16.dp))
        Text(name, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.Black, fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
