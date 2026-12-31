package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomerEntity
import com.example.data.model.SavingsAccount
import com.example.data.util.DateTenorUtils
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

data class KeringananBungaFormData(
    val customer: CustomerEntity? = null,
    val tglRealisasi: String = "",
    val jenisUsaha: String = "",
    val plafondAwal: String = "",
    val kewajibanBunga: String = "",
    val tunggakanPokok: String = "",
    val tunggakanBunga: String = "",
    val totalPelunasan: String = "",
    val keringananBunga: String = "",
    val noRekSimpanan: String = "",
    val namaRekening: String = "",
    val jenisSimpanan: String = "",
    val jenisAgunan: String = "",
    val buktiKepemilikan: String = "",
    val nomorAgunan: String = "",
    val namaPemilikAgunan: String = "",
    val luasTanah: String = "",
    val thlsRealisasi: String = "",
    val thlsSaatIni: String = "",
    val pengikatan: String = "",
    val noPengikatan: String = "",
    val namaMantri: String = "",
    val namaKaunit: String = "Atep Dani Nugraha",
    val namaPemutus1: String = "",
    val jabatanPemutus1: String = "",
    val namaPemutus2: String = "",
    val jabatanPemutus2: String = ""
)

private val JENIS_SIMPANAN_PRESETS = listOf("Simpedes", "BritAma", "BritAma Bisnis", "Tabunganku")
private val JENIS_AGUNAN_PRESETS = listOf("Tanah & Bangunan", "Tanah Kosong", "BPKB Kendaraan", "Deposito", "SK")
private val BUKTI_KEPEMILIKAN_PRESETS = listOf("SHM", "SHGB", "AJB", "Letter C / Girik", "BPKB")
private val PENGIKATAN_PRESETS = listOf("HT", "SKMHT", "Fidusia", "Gadai", "Bawah Tangan")

private class RupiahDigitsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.filter { it.isDigit() }
        if (raw.isEmpty()) return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        val formatted = buildString {
            raw.forEachIndexed { idx, ch ->
                if (idx > 0 && (raw.length - idx) % 3 == 0) append('.')
                append(ch)
            }
        }
        val origToTrans = IntArray(raw.length + 1)
        var tIdx = 0
        for (oIdx in raw.indices) {
            if (oIdx > 0 && (raw.length - oIdx) % 3 == 0) tIdx++
            origToTrans[oIdx] = tIdx
            tIdx++
        }
        origToTrans[raw.length] = formatted.length

        val transToOrig = IntArray(formatted.length + 1)
        var oCursor = 0
        for (tPos in formatted.indices) {
            transToOrig[tPos] = oCursor
            if (formatted[tPos] != '.') oCursor++
        }
        transToOrig[formatted.length] = raw.length

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, raw.length)
                return origToTrans[safe]
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, formatted.length)
                return transToOrig[safe]
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeringananBungaPage(
    onBack: () -> Unit,
    customers: List<CustomerEntity>,
    dailyDataMap: Map<String, CustomerEntity>,
    savingsMap: Map<String, List<SavingsAccount>>,
    formatter: NumberFormat,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val rupiahTransformation = remember { RupiahDigitsVisualTransformation() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var formData by remember { mutableStateOf(KeringananBungaFormData()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showPermohonanPreview by remember { mutableStateOf(false) }

    BackHandler(enabled = showPermohonanPreview) {
        showPermohonanPreview = false
    }

    // Deduplicated Intra + Ekstra customer list for search
    val searchableCustomers = remember(customers) {
        customers
            .filter { it.menuType == "INTRAKOMP" || it.menuType == "EKSTRAKOMP" }
            .distinctBy { "${it.menuType}|${it.noRekening.trim()}|${it.cif.trim()}|${it.namaNasabah.trim().uppercase()}" }
            .sortedWith(compareBy({ it.namaNasabah.lowercase() }, { it.menuType }))
    }

    val filteredCustomers = remember(searchableCustomers, searchQuery, selectedCustomer) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            if (selectedCustomer == null) searchableCustomers.take(15) else emptyList()
        } else {
            searchableCustomers.filter { cust ->
                cust.namaNasabah.lowercase().contains(q) ||
                    cust.noRekening.lowercase().contains(q) ||
                    cust.cif.lowercase().contains(q)
            }.take(25)
        }
    }

    fun resolveDailyCustomer(cust: CustomerEntity): CustomerEntity {
        if (cust.menuType == "EKSTRAKOMP" || dailyDataMap.isEmpty()) return cust
        val rawRek = cust.noRekening.trim()
        val cleanRek = rawRek.filter { it.isDigit() }
        val cleanCif = cust.cif.trim().uppercase().filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
        return dailyDataMap[rawRek]
            ?: (if (cleanRek.isNotBlank()) dailyDataMap[cleanRek] else null)
            ?: (if (cleanRek.length >= 15) dailyDataMap[cleanRek.takeLast(15)] else null)
            ?: (if (cleanRek.isNotBlank()) dailyDataMap[cleanRek.trimStart('0')] else null)
            ?: (if (cust.cif.isNotBlank()) dailyDataMap[cust.cif] else null)
            ?: (if (cleanCif.isNotBlank()) dailyDataMap[cleanCif] ?: dailyDataMap["CIF-$cleanCif"] else null)
            ?: cust
    }

    fun findCustomerSavings(cust: CustomerEntity): List<SavingsAccount> {
        val clean = cust.cif.trim().uppercase().filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
        if (clean.isBlank()) return emptyList()
        return savingsMap[clean].orEmpty().sortedByDescending { it.saldo }
    }

    fun buildInitialFormForCustomer(cust: CustomerEntity): KeringananBungaFormData {
        val resolved = resolveDailyCustomer(cust)
        val effectiveTglReal = resolved.tglReal.ifBlank { cust.tglReal }
        val formattedTglReal = formatRawDateToDmy(effectiveTglReal)
        val plafond = (if (resolved.plafond > 0.0) resolved.plafond else cust.plafond).roundToLong().coerceAtLeast(0L)
        val os = (if (resolved.osPinjaman > 0.0) resolved.osPinjaman else cust.osPinjaman).roundToLong().coerceAtLeast(0L)
        val tgkPokok = resolved.tunggakanPokok.roundToLong().coerceAtLeast(0L)
        val tgkBunga = resolved.tunggakanBunga.roundToLong().coerceAtLeast(0L)
        val pinalty = resolved.pinalty.roundToLong().coerceAtLeast(0L)
        val totalPelunasanDefault = (os + tgkBunga + pinalty).coerceAtLeast(0L)
        val matchedSavings = findCustomerSavings(cust)
        val topSaving = matchedSavings.firstOrNull()
        val mantriClean = cust.namaMantri.trim().ifBlank { resolved.namaMantri.trim() }

        return KeringananBungaFormData(
            customer = cust,
            tglRealisasi = formattedTglReal,
            plafondAwal = if (plafond > 0L) plafond.toString() else "",
            kewajibanBunga = if (tgkBunga > 0L) tgkBunga.toString() else "",
            tunggakanPokok = if (tgkPokok > 0L) tgkPokok.toString() else "",
            tunggakanBunga = if (tgkBunga > 0L) tgkBunga.toString() else "",
            totalPelunasan = if (totalPelunasanDefault > 0L) totalPelunasanDefault.toString() else "",
            keringananBunga = "",
            noRekSimpanan = topSaving?.noRekening.orEmpty(),
            namaRekening = if (topSaving != null) cust.namaNasabah.trim() else "",
            jenisSimpanan = "",
            namaMantri = mantriClean,
            namaKaunit = "Atep Dani Nugraha"
        )
    }

    val selectedSavings = remember(selectedCustomer, savingsMap) {
        selectedCustomer?.let { findCustomerSavings(it) }.orEmpty()
    }
    val selectedResolved = remember(selectedCustomer, dailyDataMap) {
        selectedCustomer?.let { resolveDailyCustomer(it) }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance().apply { timeInMillis = millis }
                        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
                        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
                        val y = cal.get(Calendar.YEAR)
                        formData = formData.copy(tglRealisasi = "$d/$m/$y")
                    }
                    showDatePicker = false
                }) {
                    Text("Pilih", fontWeight = FontWeight.Bold, color = Color(0xFF005FAF))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal", color = Color(0xFF64748B))
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = Color(0xFF005FAF),
                    todayDateBorderColor = Color(0xFF005FAF),
                    todayContentColor = Color(0xFF005FAF)
                )
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("keringanan_bunga_page"),
            color = Color(0xFFF3F6FB)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Gradient Header matching LoanCalculatorPage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF003B73), Color(0xFF005FAF))
                        ),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("keringanan_bunga_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Setting",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Pengajuan Keringanan Bunga",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Input data permohonan nasabah Intra & Ekstra",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Top Search Card (Intra & Ekstra)
                    item(key = "search_customer_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PersonSearch,
                                            contentDescription = null,
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Cari Nasabah (Intra / Ekstra)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    }
                                    Text(
                                        text = "${searchableCustomers.size} data",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF64748B)
                                    )
                                }

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { q ->
                                        searchQuery = q
                                        if (selectedCustomer != null &&
                                            !q.equals(selectedCustomer?.namaNasabah, ignoreCase = true)
                                        ) {
                                            selectedCustomer = null
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            "Ketik nama nasabah, no. rekening, atau CIF...",
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (searchQuery.isNotEmpty() || selectedCustomer != null) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    searchQuery = ""
                                                    selectedCustomer = null
                                                    formData = KeringananBungaFormData()
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Hapus pilihan nasabah",
                                                    tint = Color(0xFF64748B),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF005FAF),
                                        unfocusedBorderColor = Color(0xFFCBD5E1),
                                        focusedContainerColor = Color(0xFFF8FAFC),
                                        unfocusedContainerColor = Color(0xFFF8FAFC)
                                    ),
                                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = Color(0xFF0F172A)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("keringanan_bunga_search_input")
                                )

                                // Selected customer compact badge
                                selectedCustomer?.let { sel ->
                                    val isEkstra = sel.menuType == "EKSTRAKOMP"
                                    val sourceBg = if (isEkstra) Color(0xFFFFF7ED) else Color(0xFFEFF6FF)
                                    val sourceBorder = if (isEkstra) Color(0xFFFDBA74) else Color(0xFF93C5FD)
                                    val sourceColor = if (isEkstra) Color(0xFFC2410C) else Color(0xFF005FAF)
                                    val osDisplay = (selectedResolved?.osPinjaman?.takeIf { it > 0.0 } ?: sel.osPinjaman)

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = sourceBg,
                                        border = BorderStroke(1.dp, sourceBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = sel.namaNasabah,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF0F172A),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = sourceColor
                                                    ) {
                                                        Text(
                                                            text = if (isEkstra) "EKSTRA" else "INTRA",
                                                            fontSize = 8.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "Rek: ${sel.noRekening.ifBlank { "-" }} • CIF: ${sel.cif.ifBlank { "-" }} • Kol: ${sel.kolek.ifBlank { "-" }}",
                                                    fontSize = 10.sp,
                                                    color = Color(0xFF334155),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Sisa Pokok (OS): Rp ${formatter.format(osDisplay.roundToLong())}",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = sourceColor
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    selectedCustomer = null
                                                    searchQuery = ""
                                                    formData = KeringananBungaFormData()
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(
                                                    text = "Ganti",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = sourceColor
                                                )
                                            }
                                        }
                                    }
                                }

                                // Live search results list (hidden once a customer is selected)
                                AnimatedVisibility(
                                    visible = selectedCustomer == null,
                                    enter = expandVertically(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ) + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (filteredCustomers.isEmpty()) {
                                            Text(
                                                text = if (searchableCustomers.isEmpty()) {
                                                    "Data nasabah Intra/Ekstra belum tersedia. Silakan sinkronkan data terlebih dahulu."
                                                } else {
                                                    "Nasabah tidak ditemukan untuk \"$searchQuery\"."
                                                },
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF64748B),
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                            )
                                        } else {
                                            Text(
                                                text = if (searchQuery.isBlank()) {
                                                    "Pilih nasabah di bawah atau ketik nama untuk mencari:"
                                                } else {
                                                    "Hasil pencarian (${filteredCustomers.size}):"
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF64748B),
                                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 260.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFFF8FAFC))
                                                    .padding(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                filteredCustomers.take(12).forEach { cust ->
                                                    val isEkstra = cust.menuType == "EKSTRAKOMP"
                                                    val badgeBg = if (isEkstra) Color(0xFFFFF7ED) else Color(0xFFEFF6FF)
                                                    val badgeFg = if (isEkstra) Color(0xFFC2410C) else Color(0xFF005FAF)
                                                    Surface(
                                                        onClick = {
                                                            selectedCustomer = cust
                                                            searchQuery = cust.namaNasabah
                                                            formData = buildInitialFormForCustomer(cust)
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color.White,
                                                        border = BorderStroke(0.8.dp, Color(0xFFE2E8F0)),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = cust.namaNasabah,
                                                                    fontSize = 12.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color(0xFF0F172A),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = "Rek: ${cust.noRekening.ifBlank { "-" }} • Kol ${cust.kolek.ifBlank { "-" }} • OS Rp ${formatter.format(cust.osPinjaman.roundToLong())}",
                                                                    fontSize = 10.sp,
                                                                    color = Color(0xFF64748B),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = badgeBg
                                                            ) {
                                                                Text(
                                                                    text = if (isEkstra) "EKSTRA" else "INTRA",
                                                                    fontSize = 8.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = badgeFg,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Show all 25 input fields only after a customer is selected
                    if (selectedCustomer != null) {
                        // Section 1: Data Pinjaman & Keringanan (7 fields)
                        item(key = "section_pinjaman") {
                            FormSectionCard(
                                title = "Data Pinjaman & Keringanan",
                                subtitle = "Otomatis terisi dari data nasabah (dapat diedit)",
                                icon = Icons.Default.AccountBalance
                            ) {
                                // Tgl Realisasi with DatePicker icon
                                OutlinedTextField(
                                    value = formData.tglRealisasi,
                                    onValueChange = { formData = formData.copy(tglRealisasi = it) },
                                    label = { Text("Tgl Realisasi", fontSize = 11.5.sp) },
                                    placeholder = { Text("dd/mm/yyyy", fontSize = 12.sp) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showDatePicker = true },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = "Pilih tanggal realisasi",
                                                tint = Color(0xFF005FAF),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = formFieldColors(),
                                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                PlainTextInputField(
                                    label = "Jenis Usaha",
                                    value = formData.jenisUsaha,
                                    onValueChange = { formData = formData.copy(jenisUsaha = it) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("keringanan_bunga_jenis_usaha_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RupiahInputField(
                                        label = "Plafond Awal",
                                        value = formData.plafondAwal,
                                        onValueChange = { formData = formData.copy(plafondAwal = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RupiahInputField(
                                        label = "Kewajiban Bunga",
                                        value = formData.kewajibanBunga,
                                        onValueChange = { formData = formData.copy(kewajibanBunga = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RupiahInputField(
                                        label = "Tunggakan Pokok",
                                        value = formData.tunggakanPokok,
                                        onValueChange = { formData = formData.copy(tunggakanPokok = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RupiahInputField(
                                        label = "Tunggakan Bunga",
                                        value = formData.tunggakanBunga,
                                        onValueChange = { formData = formData.copy(tunggakanBunga = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                val kewajibanBungaNum = formData.kewajibanBunga.toLongOrNull() ?: 0L
                                val keringananNum = formData.keringananBunga.toLongOrNull() ?: 0L
                                val osNum = (selectedResolved?.osPinjaman?.takeIf { it > 0.0 }
                                    ?: selectedCustomer?.osPinjaman ?: 0.0).roundToLong().coerceAtLeast(0L)
                                val pinaltyNum = (selectedResolved?.pinalty ?: selectedCustomer?.pinalty ?: 0.0)
                                    .roundToLong().coerceAtLeast(0L)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RupiahInputField(
                                        label = "Total Pelunasan",
                                        value = formData.totalPelunasan,
                                        onValueChange = { formData = formData.copy(totalPelunasan = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RupiahInputField(
                                        label = "Keringanan Bunga",
                                        value = formData.keringananBunga,
                                        onValueChange = { formData = formData.copy(keringananBunga = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Live helper bar: auto-calculate Total Pelunasan + % keringanan
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFEFF6FF))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val pctText = if (kewajibanBungaNum > 0L && keringananNum > 0L) {
                                        val pct = (keringananNum.toDouble() / kewajibanBungaNum.toDouble()) * 100.0
                                        "Keringanan ${String.format(Locale.forLanguageTag("id-ID"), "%.1f", pct)}%"
                                    } else {
                                        "OS + Bunga + Pinalty − Keringanan"
                                    }
                                    Text(
                                        text = pctText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF1E40AF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            val computed = (osNum + kewajibanBungaNum + pinaltyNum - keringananNum)
                                                .coerceAtLeast(0L)
                                            formData = formData.copy(totalPelunasan = computed.toString())
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = "Hitung Ulang",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF005FAF)
                                        )
                                    }
                                }
                            }
                        }

                        // Section 2: Data Simpanan (3 fields)
                        item(key = "section_simpanan") {
                            FormSectionCard(
                                title = "Data Simpanan",
                                subtitle = "Rekening sumber dana pelunasan",
                                icon = Icons.Default.Savings
                            ) {
                                if (selectedSavings.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Rekening simpanan terdeteksi (ketuk untuk pilih):",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF0F766E)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            selectedSavings.forEach { acc ->
                                                val isChosen = formData.noRekSimpanan == acc.noRekening
                                                Surface(
                                                    onClick = {
                                                        formData = formData.copy(
                                                            noRekSimpanan = acc.noRekening,
                                                            namaRekening = selectedCustomer?.namaNasabah?.trim().orEmpty()
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isChosen) Color(0xFF0F766E) else Color(0xFFF0FDFA),
                                                    border = BorderStroke(0.8.dp, Color(0xFF5EEAD4)),
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Text(
                                                        text = "${acc.noRekening} • Rp ${formatter.format(acc.saldo.roundToLong())}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isChosen) Color.White else Color(0xFF0F766E),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                PlainTextInputField(
                                    label = "No Rek Simpanan",
                                    value = formData.noRekSimpanan,
                                    onValueChange = { formData = formData.copy(noRekSimpanan = it) },
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                PlainTextInputField(
                                    label = "Nama Rekening",
                                    value = formData.namaRekening,
                                    onValueChange = { formData = formData.copy(namaRekening = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                PlainTextInputField(
                                    label = "Jenis Simpanan",
                                    value = formData.jenisSimpanan,
                                    onValueChange = { formData = formData.copy(jenisSimpanan = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                QuickPresetRow(
                                    presets = JENIS_SIMPANAN_PRESETS,
                                    selectedValue = formData.jenisSimpanan,
                                    onSelect = { formData = formData.copy(jenisSimpanan = it) }
                                )
                            }
                        }

                        // Section 3: Data Agunan & Pengikatan (9 fields)
                        item(key = "section_agunan") {
                            FormSectionCard(
                                title = "Data Agunan & Pengikatan",
                                subtitle = "Rincian jaminan, nilai THLS & pengikatan",
                                icon = Icons.Default.Security
                            ) {
                                PlainTextInputField(
                                    label = "Jenis Agunan",
                                    value = formData.jenisAgunan,
                                    onValueChange = { formData = formData.copy(jenisAgunan = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                QuickPresetRow(
                                    presets = JENIS_AGUNAN_PRESETS,
                                    selectedValue = formData.jenisAgunan,
                                    onSelect = { formData = formData.copy(jenisAgunan = it) }
                                )

                                PlainTextInputField(
                                    label = "Bukti Kepemilikan",
                                    value = formData.buktiKepemilikan,
                                    onValueChange = { formData = formData.copy(buktiKepemilikan = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                QuickPresetRow(
                                    presets = BUKTI_KEPEMILIKAN_PRESETS,
                                    selectedValue = formData.buktiKepemilikan,
                                    onSelect = { formData = formData.copy(buktiKepemilikan = it) }
                                )

                                PlainTextInputField(
                                    label = "Nomor Agunan",
                                    value = formData.nomorAgunan,
                                    onValueChange = { formData = formData.copy(nomorAgunan = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PlainTextInputField(
                                        label = "Nama Pemilik Agunan",
                                        value = formData.namaPemilikAgunan,
                                        onValueChange = { formData = formData.copy(namaPemilikAgunan = it) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    selectedCustomer?.namaNasabah?.takeIf { it.isNotBlank() }?.let { custName ->
                                        Surface(
                                            onClick = { formData = formData.copy(namaPemilikAgunan = custName.trim()) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xFFF1F5F9),
                                            border = BorderStroke(0.7.dp, Color(0xFFCBD5E1)),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(
                                                text = "Sama dengan nama nasabah",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF005FAF),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                PlainTextInputField(
                                    label = "Luas Tanah (m²)",
                                    value = formData.luasTanah,
                                    onValueChange = { formData = formData.copy(luasTanah = it) },
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RupiahInputField(
                                        label = "THLS Realisasi",
                                        value = formData.thlsRealisasi,
                                        onValueChange = { formData = formData.copy(thlsRealisasi = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RupiahInputField(
                                        label = "THLS Saat Ini",
                                        value = formData.thlsSaatIni,
                                        onValueChange = { formData = formData.copy(thlsSaatIni = it) },
                                        transformation = rupiahTransformation,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(vertical = 2.dp))

                                PlainTextInputField(
                                    label = "Pengikatan",
                                    value = formData.pengikatan,
                                    onValueChange = { formData = formData.copy(pengikatan = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                QuickPresetRow(
                                    presets = PENGIKATAN_PRESETS,
                                    selectedValue = formData.pengikatan,
                                    onSelect = { formData = formData.copy(pengikatan = it) }
                                )

                                PlainTextInputField(
                                    label = "No Pengikatan",
                                    value = formData.noPengikatan,
                                    onValueChange = { formData = formData.copy(noPengikatan = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Section 4: Pejabat & Pemutus (6 fields)
                        item(key = "section_pejabat") {
                            FormSectionCard(
                                title = "Mantri, Kaunit & Pemutus",
                                subtitle = "Nama dan jabatan penandatangan surat permohonan",
                                icon = Icons.Default.Gavel
                            ) {
                                PlainTextInputField(
                                    label = "Nama Mantri",
                                    value = formData.namaMantri,
                                    onValueChange = { formData = formData.copy(namaMantri = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                PlainTextInputField(
                                    label = "Nama Kaunit",
                                    value = formData.namaKaunit,
                                    onValueChange = { formData = formData.copy(namaKaunit = it) },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(vertical = 2.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PlainTextInputField(
                                        label = "Nama Pemutus 1",
                                        value = formData.namaPemutus1,
                                        onValueChange = { formData = formData.copy(namaPemutus1 = it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PlainTextInputField(
                                        label = "Jabatan Pemutus 1",
                                        value = formData.jabatanPemutus1,
                                        onValueChange = { formData = formData.copy(jabatanPemutus1 = it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PlainTextInputField(
                                        label = "Nama Pemutus 2",
                                        value = formData.namaPemutus2,
                                        onValueChange = { formData = formData.copy(namaPemutus2 = it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PlainTextInputField(
                                        label = "Jabatan Pemutus 2",
                                        value = formData.jabatanPemutus2,
                                        onValueChange = { formData = formData.copy(jabatanPemutus2 = it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Bottom Actions: Reset + Salin Ringkasan + Primary "Buat Permohonan Keringanan Bunga"
                        item(key = "actions_section") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedCustomer?.let {
                                                formData = buildInitialFormForCustomer(it)
                                                Toast.makeText(context, "Form direset ke data awal nasabah", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("keringanan_bunga_reset_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            tint = Color(0xFF475569),
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Reset",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF334155)
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val summaryText = buildKeringananSummaryText(formData, formatter)
                                            clipboardManager.setText(AnnotatedString(summaryText))
                                            Toast.makeText(context, "Ringkasan data pengajuan disalin", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .heightIn(min = 48.dp)
                                            .testTag("keringanan_bunga_copy_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Salin Ringkasan",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF005FAF)
                                        )
                                    }
                                }

                                Button(
                                    onClick = { showPermohonanPreview = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF005FAF)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("buat_permohonan_keringanan_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Buat Permohonan Keringanan Bunga",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    } else {
                        // Gentle placeholder before a customer is selected
                        item(key = "select_customer_hint") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .background(Color(0xFFEFF6FF), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Text(
                                        text = "Pilih Nasabah Terlebih Dahulu",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "Setelah nasabah Intra atau Ekstra dipilih, kolom isian data pinjaman, simpanan, agunan, pengikatan, dan pemutus akan muncul otomatis di sini.",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF64748B),
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
        }

        AnimatedVisibility(
            visible = showPermohonanPreview,
            enter = slideInHorizontally(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                initialOffsetX = { fullWidth -> fullWidth }
            ) + fadeIn(tween(180)),
            exit = slideOutHorizontally(
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                targetOffsetX = { fullWidth -> fullWidth }
            ) + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            KeringananBungaLetterPreview(
                formData = formData,
                formatter = formatter,
                onCopyText = {
                    val summaryText = buildKeringananSummaryText(formData, formatter)
                    clipboardManager.setText(AnnotatedString(summaryText))
                    Toast.makeText(context, "Ringkasan data pengajuan disalin", Toast.LENGTH_SHORT).show()
                },
                onBack = { showPermohonanPreview = false },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(Color(0xFFEFF6FF), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF005FAF),
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))
            content()
        }
    }
}

@Composable
private fun RupiahInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    transformation: VisualTransformation,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }.take(15)) },
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        prefix = { Text("Rp ", fontSize = 11.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = transformation,
        shape = RoundedCornerShape(10.dp),
        colors = formFieldColors(),
        textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
        modifier = modifier
    )
}

@Composable
private fun PlainTextInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(10.dp),
        colors = formFieldColors(),
        textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
        modifier = modifier
    )
}

@Composable
private fun QuickPresetRow(
    presets: List<String>,
    selectedValue: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        presets.forEach { preset ->
            val isSelected = selectedValue.equals(preset, ignoreCase = true)
            Surface(
                onClick = { onSelect(preset) },
                shape = RoundedCornerShape(999.dp),
                color = if (isSelected) Color(0xFF005FAF) else Color(0xFFF1F5F9),
                border = BorderStroke(0.7.dp, if (isSelected) Color(0xFF005FAF) else Color(0xFFCBD5E1)),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = preset,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Color(0xFF334155),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun formFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF005FAF),
    unfocusedBorderColor = Color(0xFFCBD5E1),
    focusedLabelColor = Color(0xFF005FAF),
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color(0xFFF8FAFC)
)

private fun formatRawDateToDmy(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    val parsed = DateTenorUtils.parseYearMonthDay(trimmed)
    return if (parsed != null) {
        val (year, month, day) = parsed
        "${day.toString().padStart(2, '0')}/${month.toString().padStart(2, '0')}/$year"
    } else {
        trimmed
    }
}

private fun formatDigitsRp(digits: String, formatter: NumberFormat): String {
    val num = digits.toLongOrNull() ?: return "-"
    return "Rp ${formatter.format(num)}"
}

private fun buildKeringananSummaryText(data: KeringananBungaFormData, formatter: NumberFormat): String {
    val cust = data.customer
    val sumber = when (cust?.menuType) {
        "EKSTRAKOMP" -> "EKSTRAKOMP"
        "INTRAKOMP" -> "INTRAKOMP"
        else -> "-"
    }
    return buildString {
        appendLine("PENGAJUAN KERINGANAN BUNGA")
        appendLine("Nasabah: ${cust?.namaNasabah ?: "-"} ($sumber)")
        appendLine("No. Rekening Pinjaman: ${cust?.noRekening?.ifBlank { "-" } ?: "-"}")
        appendLine("CIF: ${cust?.cif?.ifBlank { "-" } ?: "-"}")
        appendLine("Tgl Realisasi: ${data.tglRealisasi.ifBlank { "-" }}")
        appendLine("Jenis Usaha: ${data.jenisUsaha.ifBlank { "-" }}")
        appendLine("Plafond Awal: ${formatDigitsRp(data.plafondAwal, formatter)}")
        appendLine("Kewajiban Bunga: ${formatDigitsRp(data.kewajibanBunga, formatter)}")
        appendLine("Tunggakan Pokok: ${formatDigitsRp(data.tunggakanPokok, formatter)}")
        appendLine("Tunggakan Bunga: ${formatDigitsRp(data.tunggakanBunga, formatter)}")
        appendLine("Total Pelunasan: ${formatDigitsRp(data.totalPelunasan, formatter)}")
        appendLine("Keringanan Bunga: ${formatDigitsRp(data.keringananBunga, formatter)}")
        appendLine("No Rek Simpanan: ${data.noRekSimpanan.ifBlank { "-" }}")
        appendLine("Nama Rekening: ${data.namaRekening.ifBlank { "-" }}")
        appendLine("Jenis Simpanan: ${data.jenisSimpanan.ifBlank { "-" }}")
        appendLine("Jenis Agunan: ${data.jenisAgunan.ifBlank { "-" }}")
        appendLine("Bukti Kepemilikan: ${data.buktiKepemilikan.ifBlank { "-" }}")
        appendLine("Nomor Agunan: ${data.nomorAgunan.ifBlank { "-" }}")
        appendLine("Nama Pemilik Agunan: ${data.namaPemilikAgunan.ifBlank { "-" }}")
        appendLine("Luas Tanah: ${data.luasTanah.ifBlank { "-" }}${if (data.luasTanah.isNotBlank()) " m²" else ""}")
        appendLine("THLS Realisasi: ${formatDigitsRp(data.thlsRealisasi, formatter)}")
        appendLine("THLS Saat Ini: ${formatDigitsRp(data.thlsSaatIni, formatter)}")
        appendLine("Pengikatan: ${data.pengikatan.ifBlank { "-" }}")
        appendLine("No Pengikatan: ${data.noPengikatan.ifBlank { "-" }}")
        appendLine("Nama Mantri: ${data.namaMantri.ifBlank { "-" }}")
        appendLine("Nama Kaunit: ${data.namaKaunit.ifBlank { "-" }}")
        appendLine("Pemutus 1: ${data.namaPemutus1.ifBlank { "-" }} (${data.jabatanPemutus1.ifBlank { "-" }})")
        append("Pemutus 2: ${data.namaPemutus2.ifBlank { "-" }} (${data.jabatanPemutus2.ifBlank { "-" }})")
    }
}
