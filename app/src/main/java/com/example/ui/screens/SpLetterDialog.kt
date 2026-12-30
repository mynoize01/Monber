package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.CustomerEntity
import com.example.data.model.desa
import com.example.ui.util.SpType
import com.example.ui.util.SuratSpGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SpLetterDialog(
    customer: CustomerEntity,
    spType: SpType,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val idLocale = remember { Locale("in", "ID") }
    val currencyFormat = remember {
        NumberFormat.getNumberInstance(idLocale).apply { maximumFractionDigits = 0 }
    }

    val currentDate = remember { Date() }
    val fullDateStr = remember(currentDate) {
        SimpleDateFormat("d MMMM yyyy", idLocale).format(currentDate)
    }

    val deadlineDateStr = remember(currentDate, spType) {
        val cal = Calendar.getInstance().apply {
            time = currentDate
            val days = when (spType) {
                SpType.SP1 -> 13
                SpType.SP2 -> 7
                SpType.SP3 -> 10
                SpType.PANGGILAN -> 3
            }
            add(Calendar.DAY_OF_MONTH, days)
        }
        SimpleDateFormat("d MMMM yyyy", idLocale).format(cal.time)
    }

    val coroutineScope = rememberCoroutineScope()
    var isGeneratingWaPdf by remember { mutableStateOf(false) }
    val isSp2 = spType == SpType.SP2
    val isSp3 = spType == SpType.SP3
    val isSp2Or3 = isSp2 || isSp3
    var sp1Number by remember(spType) { mutableStateOf("") }
    var sp1Date by remember(spType) { mutableStateOf("") }
    var sp2Number by remember(spType) { mutableStateOf("") }
    var sp2Date by remember(spType) { mutableStateOf("") }
    val posisiDateStr = remember(currentDate) {
        val cal = Calendar.getInstance().apply { time = currentDate }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthStr = SimpleDateFormat("MMMM", idLocale).format(currentDate)
        val year = cal.get(Calendar.YEAR)
        "$day $monthStr tahun $year"
    }
    val rekPrefix = remember(customer.noRekening, customer.cif) {
        val r = if (customer.noRekening.isNotBlank()) customer.noRekening else customer.cif
        if (r.length >= 4) r.take(4) else "3289"
    }
    val currentYear = remember(currentDate) {
        Calendar.getInstance().apply { time = currentDate }.get(Calendar.YEAR)
    }
    val resolvedSp1No = sp1Number.trim().ifBlank { "..../SP1/$rekPrefix/..../$currentYear" }
    val resolvedSp1Date = sp1Date.trim().ifBlank { "..../..../$currentYear" }
    val resolvedSp2No = sp2Number.trim().ifBlank { "..../SP2/$rekPrefix/..../$currentYear" }
    val resolvedSp2Date = sp2Date.trim().ifBlank { "..../..../$currentYear" }

    // Extract debtor phone number if available in extraColumns
    val phone = remember(customer.extraColumns) {
        val entries = customer.extraColumns.split("||").mapNotNull { entry ->
            val parts = entry.split("::")
            if (parts.size >= 2) parts[0].trim() to parts[1].trim() else null
        }
        val preferred = entries.firstOrNull { (k, v) ->
            val lower = k.lowercase()
            v.replace(Regex("[^0-9]"), "").length >= 6 &&
                (lower == "no hp 1" || lower == "no hp 2" || lower == "hp" || lower == "telp" || lower == "no_hp" || lower.contains("hp") || lower.contains("telp"))
        }?.second ?: ""
        preferred
    }

    val rek = if (customer.noRekening.isNotBlank()) customer.noRekening else customer.cif
    val calcTotal = if (customer.totalTunggakan > 0) {
        customer.totalTunggakan
    } else {
        (if (customer.tunggakanPokok > 0) customer.tunggakanPokok else customer.osPinjaman) + customer.tunggakanBunga + customer.pinalty
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFF8FAFC),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header Pop-up
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF005FAF).copy(alpha = 0.12f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = Color(0xFF005FAF),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "${spType.title} (${spType.code})",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "${customer.namaNasabah} • $rek",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.Gray)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFE2E8F0))

                // Optional SP1 / SP2 reference inputs for SP2 & SP3
                if (isSp2Or3) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = sp1Number,
                                onValueChange = { sp1Number = it },
                                label = { Text("No. SP1 (opsional)", fontSize = 10.sp) },
                                placeholder = { Text("0299/SP1/$rekPrefix/...", fontSize = 10.sp) },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedTextField(
                                value = sp1Date,
                                onValueChange = { sp1Date = it },
                                label = { Text("Tgl SP1", fontSize = 10.sp) },
                                placeholder = { Text("08/10/$currentYear", fontSize = 10.sp) },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                        if (isSp3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = sp2Number,
                                    onValueChange = { sp2Number = it },
                                    label = { Text("No. SP2 (opsional)", fontSize = 10.sp) },
                                    placeholder = { Text("0338/SP2/$rekPrefix/...", fontSize = 10.sp) },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                    modifier = Modifier.weight(1.3f)
                                )
                                OutlinedTextField(
                                    value = sp2Date,
                                    onValueChange = { sp2Date = it },
                                    label = { Text("Tgl SP2", fontSize = 10.sp) },
                                    placeholder = { Text("29/12/$currentYear", fontSize = 10.sp) },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                    }
                }

                // Scrollable Paper Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.White, shape = RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFCBD5E1), shape = RoundedCornerShape(8.dp))
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Kop Surat Preview
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logobri2),
                                contentDescription = "BRI Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(44.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "PT. BANK RAKYAT INDONESIA (PERSERO) TBK.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "KC SOREANG",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "UNIT KATAPANG",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.size(40.dp))
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Nomor & Kepada Yth
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text("Nomor   : 316/${spType.code}/${rek.take(4)}/Okt/2026", fontSize = 9.sp, color = Color.Black)
                                Text("Perihal : ${spType.perihal}", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text("Kab Bandung, $fullDateStr", fontSize = 9.sp, color = Color.Black)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Kepada Yth,", fontSize = 9.sp, color = Color.Black, textAlign = TextAlign.End)
                                Text(customer.namaNasabah.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black, textAlign = TextAlign.End)
                                Text(customer.alamat.ifBlank { "Kp Pasung Rt 2 Rw 5" }, fontSize = 8.5.sp, color = Color.Black, textAlign = TextAlign.End)
                                Text(customer.desa.ifBlank { "Sukamukti" }, fontSize = 8.5.sp, color = Color.Black, textAlign = TextAlign.End)
                                Text("Kec. Katapang", fontSize = 8.5.sp, color = Color.Black, textAlign = TextAlign.End)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        if (isSp2) {
                            Text(
                                text = "1. Surat Pengakuan Hutang Nomor $rek/$rekPrefix/${currentYear.toString().takeLast(2)}",
                                fontSize = 8.5.sp,
                                color = Color.Black
                            )
                            Text(
                                text = "2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date",
                                fontSize = 8.5.sp,
                                color = Color.Black
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Menunjuk Surat Pengakuan Hutang dan Surat Peringatan Pertama tersebut di atas, kami sampaikan bahwa sampai dengan saat ini Saudara masih belum menyelesaikan kewajiban di BRI. Dengan ini kami sampaikan kewajiban kredit Saudara posisi tanggal $posisiDateStr adalah sebagai berikut:",
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Justify
                            )
                        } else if (isSp3) {
                            Text(
                                text = "1. Surat Pengakuan Hutang Nomor $rek/$rekPrefix/${currentYear.toString().takeLast(2)}",
                                fontSize = 8.5.sp,
                                color = Color.Black
                            )
                            Text(
                                text = "2. Surat Peringatan Pertama No $resolvedSp1No Tanggal $resolvedSp1Date",
                                fontSize = 8.5.sp,
                                color = Color.Black
                            )
                            Text(
                                text = "3. Surat Peringatan Kedua No $resolvedSp2No Tanggal $resolvedSp2Date",
                                fontSize = 8.5.sp,
                                color = Color.Black
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Menunjuk Surat Pengakuan Hutang dan Surat-surat Peringatan tersebut di atas, kami sampaikan bahwa sampai dengan saat ini ternyata Saudara tidak memenuhi kewajiban kredit Saudara yang telah menunggak.",
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Justify
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = buildAnnotatedString {
                                    append("Bersama ini kami sampaikan ")
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append("\"Peringatan Ketiga\"")
                                    }
                                    append(" kepada saudara untuk segera menyelesaikan semua kewajiban yang tertunggak di BRI dimana kewajiban kredit saudara posisi tanggal $posisiDateStr adalah sebagai berikut:")
                                },
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Justify
                            )
                        } else {
                            Text(
                                text = "Surat Pengakuan Hutang Nomor $rek/${rek.take(4)}/21",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )
                            HorizontalDivider(thickness = 1.dp, color = Color.Black, modifier = Modifier.padding(vertical = 4.dp))

                            // Paragraf Pembuka
                            Text(
                                text = "Menunjuk Surat Pengakuan Hutang tersebut diatas dengan ini kami sampaikan bahwa berdasarkan catatan administrasi yang ada pada BRI, berikut kami sampaikan kewajiban kredit Saudara posisi tanggal $fullDateStr untuk segera diselesaikan dengan rincian sebagai berikut :",
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Justify
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Ringkasan Tabel Angka (Card Ringkas)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(4.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF94A3B8))
                        ) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("No Rekening", fontSize = 8.5.sp, color = Color.DarkGray)
                                    Text(rek, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Plafond Pinjaman", fontSize = 8.5.sp, color = Color.DarkGray)
                                    Text("Rp ${currencyFormat.format(customer.plafond.toLong())}", fontSize = 8.5.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sisa Pokok (OS)", fontSize = 8.5.sp, color = Color.DarkGray)
                                    Text("Rp ${currencyFormat.format(customer.osPinjaman.toLong())}", fontSize = 8.5.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Tunggakan Pokok", fontSize = 8.5.sp, color = Color.DarkGray)
                                    val tgkPokok = if (customer.tunggakanPokok > 0) customer.tunggakanPokok else customer.osPinjaman
                                    Text("Rp ${currencyFormat.format(tgkPokok.toLong())}", fontSize = 8.5.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Tunggakan Bunga", fontSize = 8.5.sp, color = Color.DarkGray)
                                    Text("Rp ${currencyFormat.format(customer.tunggakanBunga.toLong())}", fontSize = 8.5.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Penalty / Denda", fontSize = 8.5.sp, color = Color.DarkGray)
                                    Text("Rp ${currencyFormat.format(customer.pinalty.toLong())}", fontSize = 8.5.sp, color = Color.Black)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = Color(0xFFCBD5E1))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total Kewajiban", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isSp2Or3) Color.Black else Color(0xFFD32F2F))
                                    Text("Rp. ${currencyFormat.format(calcTotal.toLong())}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (isSp2Or3) Color.Black else Color(0xFFD32F2F))
                                }
                            }
                        }

                        if (isSp2Or3) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Catatan : Kewajiban tersebut diatas belum termasuk bunga, denda dan biaya lain yang akan timbul kemudian hari",
                                fontSize = 7.sp,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 9.sp,
                                color = Color.Black
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Paragraf Peringatan
                        if (isSp3) {
                            Text(
                                text = buildAnnotatedString {
                                    append("Mengingat sampai saat ini kami belum mendapatkan kepastian penyelesaian / pembayaran kewajiban sebagaimana tercatat diatas, maka diharapkan Saudara untuk ")
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append("segera")
                                    }
                                    append(" menyelesaikan / melunasi kewajiban tunggakan tersebut selambat-lambatnya tanggal $deadlineDateStr")
                                },
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Justify
                            )
                        } else {
                            val warningText = when (spType) {
                                SpType.SP1 -> "Sehubungan dengan hal tersebut diatas, apabila Saudara tidak memenuhi panggilan tunggakan tersebut selambat - lambatnya tanggal $deadlineDateStr maka untuk selanjutnya BRI akan melakukan langkah hukum berupa penyelesaian melalui saluran hukum sesuai dengan ketentuan yang berlaku."
                                SpType.SP2 -> "Sehubungan dengan hal tersebut di atas, maka diharapkan Saudara untuk segera menyelesaikan / melunasi kewajiban tunggakan tersebut selambat - lambatnya tanggal $deadlineDateStr"
                                SpType.SP3 -> ""
                                SpType.PANGGILAN -> "Sehubungan dengan penyelesaian kewajiban kredit Saudara pada BRI, dengan ini kami mengharapkan kehadiran Saudara di Kantor BRI Unit Katapang selambat - lambatnya tanggal $deadlineDateStr pukul 09.00 WIB untuk bermusyawarah mencari solusi penyelesaian kewajiban kredit Saudara."
                            }
                            Text(
                                text = warningText,
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Justify
                            )
                        }

                        if (isSp2Or3) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Demikian, atas perhatian dan kerjasamanya Saudara kami sampaikan terima kasih.",
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                color = Color.Black
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Tanda Tangan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("PT. BANK RAKYAT INDONESIA (Persero) Tbk.", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text("BRI UNIT KATAPANG", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Spacer(modifier = Modifier.height(28.dp))
                                Text("Atep Dani Nugraha", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline, color = Color.Black)
                                Text("Kepala Unit", fontSize = 8.sp, color = Color.Black)
                            }
                        }

                        if (isSp2Or3) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column {
                                Text("Tindasan :", fontSize = 8.sp, color = Color.Black)
                                Text("- Arsip", fontSize = 8.sp, color = Color.Black)
                                Text("- Branch Office", fontSize = 8.sp, color = Color.Black)
                                if (isSp3) {
                                    Text("- Regional Office", fontSize = 8.sp, color = Color.Black)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Buttons: [Simpan PDF] & [Kirim ke WA]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tombol Simpan PDF (PrintManager ke PDF)
                    Button(
                        onClick = {
                            val html = SuratSpGenerator.generateHtml(
                                context = context,
                                customer = customer,
                                spType = spType,
                                customDate = currentDate,
                                sp1Number = sp1Number,
                                sp1Date = sp1Date,
                                sp2Number = sp2Number,
                                sp2Date = sp2Date
                            )
                            val jobName = "${spType.code}_${customer.namaNasabah.replace(' ', '_')}"
                            SuratSpGenerator.printDocument(context, html, jobName)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF005FAF)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Simpan PDF",
                            modifier = Modifier.size(16.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Simpan PDF",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Tombol Kirim ke WA (File PDF)
                    Button(
                        enabled = !isGeneratingWaPdf,
                        onClick = {
                            if (isGeneratingWaPdf) return@Button
                            isGeneratingWaPdf = true
                            coroutineScope.launch {
                                val pdfFile = withContext(Dispatchers.IO) {
                                    SuratSpGenerator.generatePdfFile(
                                        context = context,
                                        customer = customer,
                                        spType = spType,
                                        customDate = currentDate,
                                        sp1Number = sp1Number,
                                        sp1Date = sp1Date,
                                        sp2Number = sp2Number,
                                        sp2Date = sp2Date
                                    )
                                }
                                isGeneratingWaPdf = false
                                if (pdfFile != null) {
                                    val caption = "Yth. Bapak/Ibu ${customer.namaNasabah.uppercase()}, terlampir kami sampaikan ${spType.title} (${spType.code}) BRI Unit Katapang."
                                    SuratSpGenerator.sendPdfToWhatsApp(
                                        context = context,
                                        targetPhone = phone,
                                        pdfFile = pdfFile,
                                        caption = caption
                                    )
                                } else {
                                    Toast.makeText(context, "Gagal membuat file PDF surat", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        if (isGeneratingWaPdf) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_whatsapp),
                                contentDescription = "Kirim WA PDF",
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isGeneratingWaPdf) "Menyiapkan PDF..." else "Kirim ke WA",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
