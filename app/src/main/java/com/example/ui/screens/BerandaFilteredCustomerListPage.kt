package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GroupOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomerEntity
import com.example.data.model.desa
import com.example.data.util.DateTenorUtils
import com.example.ui.components.LazyLoadingFooterRow
import com.example.ui.components.rememberLazyPagedItems
import java.text.NumberFormat
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow

enum class BerandaListFilterType {
    KUALITAS,
    SEGMEN,
    REALISASI,
    PIPELINE,
    TUSIM,
    TUCIL,
    TUNGGAKAN_UNDER_6,
    NEW_SML,
    NEW_NPL
}

data class BerandaCustomerListPageRequest(
    val filterType: BerandaListFilterType,
    val filterValue: String,
    val scopeLabel: String,
    val customers: List<CustomerEntity>,
    val savingsSaldoByKey: Map<String, Double> = emptyMap(),
    val kolekTransitionByKey: Map<String, String> = emptyMap(),
    val pipelineKupedesKuningKeys: Set<String> = emptySet(),
    val pipelineLupusKeys: Set<String> = emptySet(),
    val pipelineLupusPaidLabelByKey: Map<String, String> = emptyMap(),
    val collectionReportMap: Map<String, com.example.data.network.CollectionReportInfo> = emptyMap()
)

private fun resolveBerandaRequestKey(customer: CustomerEntity): String {
    val rek = customer.noRekening.trim()
    if (rek.isNotBlank()) return rek
    val cif = customer.cif.trim()
    if (cif.isNotBlank()) return cif
    return customer.namaNasabah.trim()
}

private fun lookupDoubleByCustomer(map: Map<String, Double>, customer: CustomerEntity): Double? {
    if (map.isEmpty()) return null
    val rek = customer.noRekening.trim()
    val cleanRek = rek.filter { it.isDigit() }
    val noZero = cleanRek.trimStart('0')
    val cif = customer.cif.trim()
    val isRealCif = cif.isNotBlank() && !cif.equals("CIF-382910", ignoreCase = true)
    val normCif = if (isRealCif) {
        cif.uppercase().removePrefix("CIF-").removePrefix("CIF").filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
    } else ""
    val name = customer.namaNasabah.trim()
    return map[rek]
        ?: (if (cleanRek.isNotBlank()) map[cleanRek] else null)
        ?: (if (noZero.isNotBlank()) map[noZero] else null)
        ?: (if (isRealCif) map[cif] else null)
        ?: (if (normCif.length >= 4) map[normCif] else null)
        ?: (if (name.isNotBlank()) map[name] else null)
}

private fun lookupStringByCustomer(map: Map<String, String>, customer: CustomerEntity): String? {
    if (map.isEmpty()) return null
    val rek = customer.noRekening.trim()
    val cleanRek = rek.filter { it.isDigit() }
    val noZero = cleanRek.trimStart('0')
    val fmt15 = com.example.data.network.SpreadsheetService.formatRekening15(rek)
    val cif = customer.cif.trim()
    val isRealCif = cif.isNotBlank() && !cif.equals("CIF-382910", ignoreCase = true)
    val normCif = if (isRealCif) {
        cif.uppercase().removePrefix("CIF-").removePrefix("CIF").filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
    } else ""
    val name = customer.namaNasabah.trim()
    return map[rek]
        ?: (if (cleanRek.isNotBlank()) map[cleanRek] else null)
        ?: (if (noZero.isNotBlank()) map[noZero] else null)
        ?: (if (fmt15.isNotBlank()) map[fmt15] else null)
        ?: (if (isRealCif) map[cif.uppercase()] ?: map[cif] else null)
        ?: (if (normCif.length >= 4) map[normCif] else null)
        ?: (if (name.isNotBlank()) map[name] else null)
}

private fun containsCustomerInKeySet(keySet: Set<String>, customer: CustomerEntity): Boolean {
    if (keySet.isEmpty()) return false
    val rek = customer.noRekening.trim()
    val cleanRek = rek.filter { it.isDigit() }
    val noZero = cleanRek.trimStart('0')
    val fmt15 = com.example.data.network.SpreadsheetService.formatRekening15(rek)
    val cif = customer.cif.trim()
    val isRealCif = cif.isNotBlank() && !cif.equals("CIF-382910", ignoreCase = true)
    val normCif = if (isRealCif) {
        cif.uppercase().removePrefix("CIF-").removePrefix("CIF").filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
    } else ""
    val name = customer.namaNasabah.trim()
    return (rek.isNotBlank() && rek in keySet) ||
        (cleanRek.isNotBlank() && cleanRek in keySet) ||
        (noZero.isNotBlank() && noZero in keySet) ||
        (fmt15.isNotBlank() && fmt15 in keySet) ||
        (isRealCif && (cif in keySet || cif.uppercase() in keySet)) ||
        (normCif.length >= 4 && normCif in keySet) ||
        (rek.isBlank() && !isRealCif && name.isNotBlank() && name in keySet)
}

private enum class BerandaListSortOption(val key: String, val label: String) {
    SALDO_DESC("saldo_desc", "Saldo Terbesar"),
    OS_DESC("os_desc", "OS Terbesar"),
    SISA_ASC("sisa_asc", "Lunas Terdekat"),
    PLAFOND_DESC("plafond_desc", "Plafond"),
    TUNGGAKAN_DESC("tgk_desc", "Tunggakan"),
    UMUR_TGK_DESC("umur_desc", "Umur Tgk"),
    NAMA_ASC("nama_asc", "Nama A-Z")
}

private enum class PipelineSegmenFilter(val key: String, val label: String) {
    SEMUA("semua", "Semua"),
    KUR("kur", "KUR"),
    KUPEDES("kupedes", "Kupedes"),
    KUPEDES_KUNING("kupedes_kuning", "Kupedes (kuning)"),
    LUPUS("lupus", "Lupus")
}

private enum class SmlStatusFilter(val key: String, val label: String, val dotColorHex: Long) {
    SEMUA("semua", "Semua", 0xFFD97706),
    KEMBALI_LANCAR("kembali_lancar", "Kembali Lancar", 0xFF16A34A),
    TETAP_SML("tetap_sml", "Tetap SML", 0xFFEA580C)
}

private enum class NplStatusFilter(val key: String, val label: String, val dotColorHex: Long) {
    SEMUA("semua", "Semua", 0xFFDC2626),
    KEMBALI_SML("kembali_sml", "Kembali SML", 0xFFD97706),
    TETAP_NPL("tetap_npl", "Tetap NPL", 0xFF991B1B)
}

internal fun getBaseTunggakan(cust: CustomerEntity): Double {
    return if (cust.totalTunggakan > 0.0) {
        cust.totalTunggakan
    } else {
        cust.tunggakanPokok + cust.tunggakanBunga + cust.pinalty
    }
}

internal fun getActivityTodayDeduction(
    collectionReportMap: Map<String, com.example.data.network.CollectionReportInfo>,
    cust: CustomerEntity
): Double {
    if (collectionReportMap.isEmpty()) return 0.0
    val info = com.example.data.network.SpreadsheetService.findCollectionReportForCustomer(
        collectionReportMap,
        cust.noRekening
    ) ?: return 0.0
    val raw = info.activityToday
    if (!com.example.data.network.SpreadsheetService.isMeaningfulActivityToday(raw)) return 0.0
    return com.example.data.network.SpreadsheetService.parseNumericActivityToday(raw)?.takeIf { it > 0.0 } ?: 0.0
}

private fun estimateMonthlyAnnuity(plafond: Double, annualRatePct: Double, tenorMonths: Int): Double {
    if (plafond <= 0.0 || tenorMonths <= 0) return 0.0
    val r = (annualRatePct.coerceAtLeast(0.0) / 100.0) / 12.0
    return if (r > 0.0) {
        plafond * r / (1.0 - (1.0 + r).pow(-tenorMonths))
    } else {
        plafond / tenorMonths.toDouble()
    }
}

internal fun calculateMinAngsuranForNpl(cust: CustomerEntity): Double? {
    val currentKolekRaw = cust.kolek.trim().uppercase()
    val currentKolekNormalized = currentKolekRaw.replace(" ", "")
    val isSml3 = currentKolekNormalized == "SML3" || currentKolekNormalized == "SML-3"
    val isKl = currentKolekNormalized == "KL" || currentKolekRaw == "KURANG LANCAR"
    if (!isSml3 && !isKl) return null

    val baseTunggakan = getBaseTunggakan(cust)
    if (baseTunggakan <= 0.0) return null

    val resolvedTenor = if (cust.tenor in 1..240) {
        cust.tenor
    } else {
        DateTenorUtils.effectiveTenor(cust.tenor, cust.tglReal, cust.tglLunas) ?: cust.tenor
    }
    val jumlahAngsuran = DateTenorUtils.calculateMonthlyInstallment(
        plafond = cust.plafond,
        annualRatePercent = cust.rate,
        tenorMonths = resolvedTenor,
        flag = cust.flag
    )
    if (jumlahAngsuran <= 0.0) return null

    return if (isKl) {
        baseTunggakan - (jumlahAngsuran * 3.0)
    } else {
        baseTunggakan - (jumlahAngsuran * 2.0)
    }
}

private fun isSmlKembaliLancar(cust: CustomerEntity, activityTodayAmount: Double): Boolean {
    if (activityTodayAmount <= 1.0) return false
    val baseTunggakan = getBaseTunggakan(cust)
    val sisa = (baseTunggakan - activityTodayAmount).coerceAtLeast(0.0)
    return sisa <= 0.5
}

internal fun isTunggakanClosedByActivityToday(cust: CustomerEntity, activityTodayAmount: Double): Boolean {
    if (activityTodayAmount <= 1.0) return false
    val baseTunggakan = getBaseTunggakan(cust)
    if (baseTunggakan <= 0.0) return false
    val sisa = (baseTunggakan - activityTodayAmount).coerceAtLeast(0.0)
    return sisa <= 0.5
}

private fun isNplKembaliSml(cust: CustomerEntity, activityTodayAmount: Double): Boolean {
    val baseTunggakan = getBaseTunggakan(cust)
    val sisa = (baseTunggakan - activityTodayAmount).coerceAtLeast(0.0)
    if (sisa <= 0.5) return true
    if (activityTodayAmount <= 0.0) return false
    val max3Bulan = if (cust.umurTgk > 90) {
        baseTunggakan * (90.0 / cust.umurTgk.toDouble())
    } else if (cust.plafond > 0.0 && cust.tenor > 0) {
        estimateMonthlyAnnuity(cust.plafond, cust.rate, cust.tenor) * 3.0
    } else {
        0.0
    }
    return max3Bulan > 0.0 && sisa <= max3Bulan + 0.5
}

internal fun isNplClosedByActivityToday(cust: CustomerEntity, activityTodayAmount: Double): Boolean {
    if (activityTodayAmount <= 1.0) return false
    val baseTunggakan = getBaseTunggakan(cust)
    val sisa = (baseTunggakan - activityTodayAmount).coerceAtLeast(0.0)
    if (sisa <= 0.5) return true
    val minAngsuran = calculateMinAngsuranForNpl(cust)
    if (minAngsuran != null && minAngsuran > 0.0) {
        return activityTodayAmount >= minAngsuran - 0.5
    }
    return isNplKembaliSml(cust, activityTodayAmount)
}

private data class ProcessedBerandaCustomerList(
    val categoryCount: Int = 0,
    val filteredCustomers: List<CustomerEntity> = emptyList(),
    val totalOs: Double = 0.0,
    val totalPlafond: Double = 0.0,
    val totalTunggakan: Double = 0.0
)

@Composable
fun BerandaFilteredCustomerListPage(
    request: BerandaCustomerListPageRequest,
    formatter: NumberFormat,
    onBack: () -> Unit,
    onCustomerClick: (CustomerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRealisasi = request.filterType == BerandaListFilterType.REALISASI
    val isPipeline = request.filterType == BerandaListFilterType.PIPELINE
    val isTusim = request.filterType == BerandaListFilterType.TUSIM
    val isTucil = request.filterType == BerandaListFilterType.TUCIL
    val isTunggakanUnder6 = request.filterType == BerandaListFilterType.TUNGGAKAN_UNDER_6
    val isNewSml = request.filterType == BerandaListFilterType.NEW_SML
    val isNewNpl = request.filterType == BerandaListFilterType.NEW_NPL
    val isPantauan = isTusim || isTucil || isTunggakanUnder6 || isNewSml || isNewNpl
    val showSaldoInfo = isTusim || isTucil || isNewSml || isNewNpl
    val isKualitasSml = request.filterType == BerandaListFilterType.KUALITAS &&
        request.filterValue.equals("SML", ignoreCase = true)
    val isKualitasNpl = request.filterType == BerandaListFilterType.KUALITAS &&
        request.filterValue.equals("NPL", ignoreCase = true)
    val isUrgentKolek = isKualitasSml || isKualitasNpl ||
        isTucil || isTunggakanUnder6 || isNewSml || isNewNpl

    var searchQuery by remember(request.filterType, request.filterValue, request.scopeLabel) { mutableStateOf("") }
    var pipelineSegmenFilter by remember(request.filterType, request.filterValue, request.scopeLabel) {
        mutableStateOf(PipelineSegmenFilter.SEMUA)
    }
    var smlStatusFilter by remember(request.filterType, request.filterValue, request.scopeLabel) {
        mutableStateOf(SmlStatusFilter.SEMUA)
    }
    var nplStatusFilter by remember(request.filterType, request.filterValue, request.scopeLabel) {
        mutableStateOf(NplStatusFilter.SEMUA)
    }
    var sortOption by remember(request.filterType, request.filterValue, request.scopeLabel) {
        mutableStateOf(
            when {
                isTusim -> BerandaListSortOption.SALDO_DESC
                isRealisasi -> BerandaListSortOption.PLAFOND_DESC
                isPipeline -> BerandaListSortOption.SISA_ASC
                isUrgentKolek -> BerandaListSortOption.TUNGGAKAN_DESC
                else -> BerandaListSortOption.OS_DESC
            }
        )
    }

    val (accentColor, badgeBgColor, badgeBorderColor) = remember(request.filterType, request.filterValue) {
        when {
            request.filterType == BerandaListFilterType.PIPELINE ->
                Triple(Color(0xFF047857), Color(0xFFECFDF5), Color(0xFFA7F3D0))
            request.filterType == BerandaListFilterType.TUSIM ->
                Triple(Color(0xFF0F766E), Color(0xFFF0FDFA), Color(0xFF99F6E4))
            request.filterType == BerandaListFilterType.TUCIL ->
                Triple(Color(0xFFC2410C), Color(0xFFFFF7ED), Color(0xFFFED7AA))
            request.filterType == BerandaListFilterType.TUNGGAKAN_UNDER_6 ->
                Triple(Color(0xFFBE123C), Color(0xFFFFF1F2), Color(0xFFFECDD3))
            request.filterType == BerandaListFilterType.NEW_SML ->
                Triple(Color(0xFFD97706), Color(0xFFFFFBEB), Color(0xFFFDE68A))
            request.filterType == BerandaListFilterType.NEW_NPL ->
                Triple(Color(0xFF9F1239), Color(0xFFFFF1F2), Color(0xFFFDA4AF))
            request.filterType == BerandaListFilterType.KUALITAS && request.filterValue.equals("Lancar", ignoreCase = true) ->
                Triple(Color(0xFF16A34A), Color(0xFFF0FDF4), Color(0xFFBBF7D0))
            request.filterType == BerandaListFilterType.KUALITAS && request.filterValue.equals("SML", ignoreCase = true) ->
                Triple(Color(0xFFD97706), Color(0xFFFFFBEB), Color(0xFFFDE68A))
            request.filterType == BerandaListFilterType.KUALITAS && request.filterValue.equals("NPL", ignoreCase = true) ->
                Triple(Color(0xFFDC2626), Color(0xFFFEF2F2), Color(0xFFFECACA))
            else ->
                Triple(Color(0xFF005FAF), Color(0xFFEFF6FF), Color(0xFFBFDBFE))
        }
    }

    val pageTitle = remember(request.filterType, request.filterValue) {
        when (request.filterType) {
            BerandaListFilterType.KUALITAS -> "Nasabah ${request.filterValue}"
            BerandaListFilterType.SEGMEN -> "Segmen ${request.filterValue}"
            BerandaListFilterType.REALISASI -> "Realisasi ${request.filterValue}"
            BerandaListFilterType.PIPELINE -> "Pipeline Pinjaman"
            BerandaListFilterType.TUSIM -> "Tusim"
            BerandaListFilterType.TUCIL -> "Tucil <100 rb"
            BerandaListFilterType.TUNGGAKAN_UNDER_6 -> "Tunggakan <6 bln"
            BerandaListFilterType.NEW_SML -> "New SML"
            BerandaListFilterType.NEW_NPL -> "New NPL"
        }
    }

    val categoryTagLabel = remember(request.filterType, request.filterValue) {
        when (request.filterType) {
            BerandaListFilterType.KUALITAS -> when (request.filterValue.uppercase()) {
                "LANCAR" -> "Kolektibilitas 1 (Lancar)"
                "SML" -> "Dalam Perhatian Khusus"
                "NPL" -> "Kurang Lancar, Diragukan & Macet"
                else -> "Kualitas Kredit"
            }
            BerandaListFilterType.SEGMEN -> "Daftar Nasabah Segmen"
            BerandaListFilterType.REALISASI -> "Daftar Debitur Realisasi Kredit"
            BerandaListFilterType.PIPELINE -> "Kolek Lancar • <6 Bln, 1/2 Jangka Waktu & Lupus"
            BerandaListFilterType.TUSIM -> "Tunggakan dengan Saldo Tabungan > Rp 25.001"
            BerandaListFilterType.TUCIL -> "Nominal Tunggakan di Bawah Rp 100.000"
            BerandaListFilterType.TUNGGAKAN_UNDER_6 -> "Pinjaman Usia < 6 Bulan yang Menunggak"
            BerandaListFilterType.NEW_SML -> "Akhir Bulan Lancar ke Daily SML"
            BerandaListFilterType.NEW_NPL -> "Akhir Bulan SML ke Daily NPL"
        }
    }

    // Filter kategori, pencarian, dan pengurutan dijalankan di Dispatchers.Default
    // agar pembukaan halaman tetap instan dan responsif walaupun memuat ratusan data nasabah.
    var processedState by remember(request.filterType, request.filterValue, request.scopeLabel) {
        mutableStateOf(ProcessedBerandaCustomerList())
    }
    var isProcessing by remember(request.filterType, request.filterValue, request.scopeLabel) {
        mutableStateOf(true)
    }

    LaunchedEffect(request, searchQuery, sortOption, pipelineSegmenFilter, smlStatusFilter, nplStatusFilter) {
        isProcessing = processedState.filteredCustomers.isEmpty() && processedState.categoryCount == 0
        val result = withContext(Dispatchers.Default) {
            val nowDate = LocalDate.now()
            val targetValueUpper = request.filterValue.trim().uppercase()
            val categoryMatched = when (request.filterType) {
                BerandaListFilterType.KUALITAS -> request.customers.filter { cust ->
                    val k = cust.kolek.trim().uppercase()
                    val kolekMatches = when (targetValueUpper) {
                        "LANCAR" -> k == "L" || k == "LANCAR" || k == "1" || (k.contains("LANCAR") && !k.contains("KURANG"))
                        "SML" -> k.startsWith("SML") || k.contains("DPK") || k == "2"
                        "NPL" -> k == "KL" || k.contains("KURANG") || k == "D" || k.contains("DIRAGUKAN") ||
                            k == "M" || k.contains("MACET") || k == "3" || k == "4" || k == "5" || k == "NPL"
                        else -> false
                    }
                    if (!kolekMatches) return@filter false
                    when (targetValueUpper) {
                        "SML" -> when (smlStatusFilter) {
                            SmlStatusFilter.SEMUA -> true
                            SmlStatusFilter.KEMBALI_LANCAR -> {
                                val act = getActivityTodayDeduction(request.collectionReportMap, cust)
                                isSmlKembaliLancar(cust, act)
                            }
                            SmlStatusFilter.TETAP_SML -> {
                                val act = getActivityTodayDeduction(request.collectionReportMap, cust)
                                !isSmlKembaliLancar(cust, act)
                            }
                        }
                        "NPL" -> when (nplStatusFilter) {
                            NplStatusFilter.SEMUA -> true
                            NplStatusFilter.KEMBALI_SML -> {
                                val act = getActivityTodayDeduction(request.collectionReportMap, cust)
                                isNplKembaliSml(cust, act)
                            }
                            NplStatusFilter.TETAP_NPL -> {
                                val act = getActivityTodayDeduction(request.collectionReportMap, cust)
                                !isNplKembaliSml(cust, act)
                            }
                        }
                        else -> true
                    }
                }
                BerandaListFilterType.SEGMEN -> request.customers.filter { cust ->
                    cust.segmen.trim().uppercase().ifBlank { "LAINNYA" } == targetValueUpper
                }
                BerandaListFilterType.REALISASI,
                BerandaListFilterType.TUSIM -> request.customers
                BerandaListFilterType.TUCIL,
                BerandaListFilterType.TUNGGAKAN_UNDER_6,
                BerandaListFilterType.NEW_SML -> request.customers.filter { cust ->
                    val act = getActivityTodayDeduction(request.collectionReportMap, cust)
                    !isTunggakanClosedByActivityToday(cust, act)
                }
                BerandaListFilterType.NEW_NPL -> request.customers.filter { cust ->
                    val act = getActivityTodayDeduction(request.collectionReportMap, cust)
                    !isNplClosedByActivityToday(cust, act)
                }
                BerandaListFilterType.PIPELINE -> when (pipelineSegmenFilter) {
                    PipelineSegmenFilter.SEMUA -> request.customers
                    PipelineSegmenFilter.KUR -> request.customers.filter { cust ->
                        if (containsCustomerInKeySet(request.pipelineLupusKeys, cust)) return@filter false
                        val seg = cust.segmen.trim().uppercase()
                        seg.contains("KUR") && !seg.contains("KUPRA")
                    }
                    PipelineSegmenFilter.KUPEDES -> request.customers.filter { cust ->
                        if (containsCustomerInKeySet(request.pipelineLupusKeys, cust)) return@filter false
                        val seg = cust.segmen.trim().uppercase()
                        val isKur = seg.contains("KUR") && !seg.contains("KUPRA")
                        val isPumk = seg.contains("PUMK")
                        !isKur && !isPumk && !containsCustomerInKeySet(request.pipelineKupedesKuningKeys, cust)
                    }
                    PipelineSegmenFilter.KUPEDES_KUNING -> request.customers.filter { cust ->
                        if (containsCustomerInKeySet(request.pipelineLupusKeys, cust)) return@filter false
                        val seg = cust.segmen.trim().uppercase()
                        val isKur = seg.contains("KUR") && !seg.contains("KUPRA")
                        val isPumk = seg.contains("PUMK")
                        !isKur && !isPumk && containsCustomerInKeySet(request.pipelineKupedesKuningKeys, cust)
                    }
                    PipelineSegmenFilter.LUPUS -> request.customers.filter { cust ->
                        containsCustomerInKeySet(request.pipelineLupusKeys, cust)
                    }
                }
            }

            val q = searchQuery.trim()
            val filtered = if (q.isEmpty()) {
                categoryMatched
            } else {
                categoryMatched.filter { cust ->
                    cust.namaNasabah.contains(q, ignoreCase = true) ||
                        cust.noRekening.contains(q, ignoreCase = true) ||
                        cust.cif.contains(q, ignoreCase = true) ||
                        cust.namaMantri.contains(q, ignoreCase = true) ||
                        cust.segmen.contains(q, ignoreCase = true) ||
                        cust.desa.contains(q, ignoreCase = true) ||
                        cust.alamat.contains(q, ignoreCase = true)
                }
            }

            val sorted = when (sortOption) {
                BerandaListSortOption.SALDO_DESC -> filtered.sortedWith(
                    compareByDescending<CustomerEntity> { lookupDoubleByCustomer(request.savingsSaldoByKey, it) ?: 0.0 }
                        .thenByDescending { it.totalTunggakan }
                        .thenByDescending { it.osPinjaman }
                        .thenBy { it.namaNasabah.lowercase() }
                )
                BerandaListSortOption.OS_DESC -> filtered.sortedWith(
                    compareByDescending<CustomerEntity> { it.osPinjaman }
                        .thenByDescending { it.totalTunggakan }
                        .thenBy { it.namaNasabah.lowercase() }
                )
                BerandaListSortOption.SISA_ASC -> filtered.sortedWith(
                    compareBy<CustomerEntity> { cust ->
                        if (isPipeline && containsCustomerInKeySet(request.pipelineLupusKeys, cust)) 1 else 0
                    }
                        .thenBy { cust ->
                            if (isPipeline && containsCustomerInKeySet(request.pipelineLupusKeys, cust)) {
                                Int.MAX_VALUE
                            } else {
                                DateTenorUtils.monthsRemainingUntil(cust.tglLunas, nowDate) ?: Int.MAX_VALUE
                            }
                        }
                        .thenByDescending { it.osPinjaman }
                        .thenByDescending { it.plafond }
                        .thenBy { it.namaNasabah.lowercase() }
                )
                BerandaListSortOption.PLAFOND_DESC -> filtered.sortedWith(
                    compareByDescending<CustomerEntity> { it.plafond }
                        .thenByDescending { it.osPinjaman }
                        .thenBy { it.namaNasabah.lowercase() }
                )
                BerandaListSortOption.TUNGGAKAN_DESC -> filtered.sortedWith(
                    compareByDescending<CustomerEntity> { it.totalTunggakan }
                        .thenByDescending { it.osPinjaman }
                        .thenBy { it.namaNasabah.lowercase() }
                )
                BerandaListSortOption.UMUR_TGK_DESC -> filtered.sortedWith(
                    compareByDescending<CustomerEntity> { it.umurTgk }
                        .thenByDescending { it.totalTunggakan }
                        .thenByDescending { it.osPinjaman }
                )
                BerandaListSortOption.NAMA_ASC -> filtered.sortedBy { it.namaNasabah.trim().lowercase() }
            }

            ProcessedBerandaCustomerList(
                categoryCount = if (isPipeline) request.customers.size else categoryMatched.size,
                filteredCustomers = sorted,
                totalOs = sorted.sumOf { it.osPinjaman },
                totalPlafond = sorted.sumOf { it.plafond },
                totalTunggakan = sorted.sumOf { it.totalTunggakan }
            )
        }
        processedState = result
        isProcessing = false
    }

    val listState = rememberLazyListState()
    val paginationResetKey = Triple(
        "${request.filterType}_${request.filterValue}_${request.scopeLabel}_${pipelineSegmenFilter.key}_${smlStatusFilter.key}_${nplStatusFilter.key}",
        searchQuery.trim(),
        sortOption
    )
    LaunchedEffect(paginationResetKey) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    val pagedResult = rememberLazyPagedItems(
        items = processedState.filteredCustomers,
        listState = listState,
        pageSize = 30,
        prefetchDistance = 6,
        resetKey = paginationResetKey
    )

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("beranda_filtered_customer_list_page"),
        color = Color(0xFFF3F6FB)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Top Gradient Header with Back Navigation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF003B73), Color(0xFF005FAF))
                        ),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("beranda_list_page_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali ke Beranda",
                                tint = Color.White
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pageTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = categoryTagLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = request.scopeLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Summary Metrics Card inside header
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isRealisasi) "Total Realisasi" else "Total OS Pinjaman",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                                Text(
                                    text = "Rp ${formatDoubleClean(if (isRealisasi) processedState.totalPlafond else processedState.totalOs, formatter)}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!isRealisasi && processedState.totalTunggakan > 0.0) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(end = 10.dp)
                                ) {
                                    Text(
                                        text = "Total Tunggakan",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFFDE68A)
                                    )
                                    Text(
                                        text = "Rp ${formatDoubleClean(processedState.totalTunggakan, formatter)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFEF08A),
                                        maxLines = 1
                                    )
                                }
                            } else if (isRealisasi || isPipeline) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(end = 10.dp)
                                ) {
                                    Text(
                                        text = if (isPipeline) "Total Plafond" else "Posisi OS",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFBAE6FD)
                                    )
                                    Text(
                                        text = "Rp ${formatDoubleClean(if (isPipeline) processedState.totalPlafond else processedState.totalOs, formatter)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFE0F2FE),
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "Jumlah Debitur",
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = formatter.format(processedState.filteredCustomers.size),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search & Sort Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                val searchInteraction = remember { MutableInteractionSource() }
                val isSearchFocused by searchInteraction.collectIsFocusedAsState()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("beranda_list_page_search"),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(
                        width = if (isSearchFocused) 1.3.dp else 1.dp,
                        color = if (isSearchFocused) accentColor else Color(0xFFCBD5E1)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari nama, no. rekening, CIF, desa, mantri...",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                interactionSource = searchInteraction,
                                cursorBrush = SolidColor(accentColor),
                                textStyle = TextStyle(
                                    fontSize = 12.sp,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { searchQuery = "" }
                                    .testTag("beranda_list_page_clear_search"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hapus pencarian",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Single unified Filter & Sort Dropdown Button (never scrolls horizontally)
                val visibleSortOptions = remember(isPipeline, showSaldoInfo) {
                    when {
                        isPipeline -> listOf(
                            BerandaListSortOption.SISA_ASC,
                            BerandaListSortOption.OS_DESC,
                            BerandaListSortOption.PLAFOND_DESC,
                            BerandaListSortOption.NAMA_ASC
                        )
                        showSaldoInfo -> listOf(
                            BerandaListSortOption.SALDO_DESC,
                            BerandaListSortOption.TUNGGAKAN_DESC,
                            BerandaListSortOption.OS_DESC,
                            BerandaListSortOption.UMUR_TGK_DESC,
                            BerandaListSortOption.NAMA_ASC
                        )
                        else -> BerandaListSortOption.entries.filter {
                            it != BerandaListSortOption.SISA_ASC && it != BerandaListSortOption.SALDO_DESC
                        }
                    }
                }
                var filterMenuExpanded by remember(request.filterType, request.filterValue, request.scopeLabel) {
                    mutableStateOf(false)
                }
                val hasActiveSubFilter = (isPipeline && pipelineSegmenFilter != PipelineSegmenFilter.SEMUA) ||
                    (isKualitasSml && smlStatusFilter != SmlStatusFilter.SEMUA) ||
                    (isKualitasNpl && nplStatusFilter != NplStatusFilter.SEMUA)
                val dropdownLabel = when {
                    isPipeline -> "Segmen: ${pipelineSegmenFilter.label}  •  ${sortOption.label}"
                    isKualitasSml -> "Status: ${smlStatusFilter.label}  •  ${sortOption.label}"
                    isKualitasNpl -> "Status: ${nplStatusFilter.label}  •  ${sortOption.label}"
                    else -> "Urutkan: ${sortOption.label}"
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { filterMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beranda_list_page_filter_dropdown"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (hasActiveSubFilter) badgeBgColor else Color.White,
                        border = BorderStroke(
                            width = if (filterMenuExpanded || hasActiveSubFilter) 1.2.dp else 1.dp,
                            color = if (filterMenuExpanded || hasActiveSubFilter) accentColor else Color(0xFFCBD5E1)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Filter dan urutkan",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = dropdownLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasActiveSubFilter) accentColor else Color(0xFF1E293B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (filterMenuExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = if (hasActiveSubFilter) accentColor else Color(0xFF64748B),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Anchor DropdownMenu to bottom-right so popup list opens on the right side
                    Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                        DropdownMenu(
                            expanded = filterMenuExpanded,
                            onDismissRequest = { filterMenuExpanded = false },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.widthIn(min = 230.dp)
                        ) {
                            if (isPipeline) {
                                Text(
                                    text = "FILTER SEGMEN",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                PipelineSegmenFilter.entries.forEach { segFilter ->
                                    val selected = pipelineSegmenFilter == segFilter
                                    val dotColor = when (segFilter) {
                                        PipelineSegmenFilter.KUPEDES_KUNING -> Color(0xFFD97706)
                                        PipelineSegmenFilter.LUPUS -> Color(0xFF0369A1)
                                        else -> Color(0xFF047857)
                                    }
                                    DropdownMenuItem(
                                        modifier = Modifier.testTag("beranda_pipeline_segmen_${segFilter.key}"),
                                        text = {
                                            Text(
                                                text = segFilter.label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) dotColor else Color(0xFF1E293B)
                                            )
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(dotColor, CircleShape)
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Terpilih",
                                                    tint = dotColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            pipelineSegmenFilter = segFilter
                                            filterMenuExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = Color(0xFFE2E8F0)
                                )
                            } else if (isKualitasSml) {
                                Text(
                                    text = "FILTER STATUS SML",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                SmlStatusFilter.entries.forEach { stFilter ->
                                    val selected = smlStatusFilter == stFilter
                                    val dotColor = Color(stFilter.dotColorHex)
                                    DropdownMenuItem(
                                        modifier = Modifier.testTag("beranda_sml_status_${stFilter.key}"),
                                        text = {
                                            Text(
                                                text = stFilter.label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) dotColor else Color(0xFF1E293B)
                                            )
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(dotColor, CircleShape)
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Terpilih",
                                                    tint = dotColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            smlStatusFilter = stFilter
                                            filterMenuExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = Color(0xFFE2E8F0)
                                )
                            } else if (isKualitasNpl) {
                                Text(
                                    text = "FILTER STATUS NPL",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                NplStatusFilter.entries.forEach { stFilter ->
                                    val selected = nplStatusFilter == stFilter
                                    val dotColor = Color(stFilter.dotColorHex)
                                    DropdownMenuItem(
                                        modifier = Modifier.testTag("beranda_npl_status_${stFilter.key}"),
                                        text = {
                                            Text(
                                                text = stFilter.label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) dotColor else Color(0xFF1E293B)
                                            )
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(dotColor, CircleShape)
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Terpilih",
                                                    tint = dotColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            nplStatusFilter = stFilter
                                            filterMenuExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = Color(0xFFE2E8F0)
                                )
                            }

                            Text(
                                text = "URUTKAN",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            visibleSortOptions.forEach { option ->
                                val selected = sortOption == option
                                DropdownMenuItem(
                                    modifier = Modifier.testTag("beranda_list_page_sort_${option.key}"),
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) accentColor else Color(0xFF1E293B)
                                        )
                                    },
                                    trailingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Terpilih",
                                                tint = accentColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        sortOption = option
                                        filterMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isProcessing) {
                            "Menyiapkan daftar nasabah..."
                        } else if (searchQuery.isBlank()) {
                            if (pagedResult.hasMore) {
                                "Menampilkan ${pagedResult.visibleItems.size} dari ${formatter.format(pagedResult.totalCount)} nasabah"
                            } else {
                                "Menampilkan ${formatter.format(pagedResult.totalCount)} nasabah"
                            }
                        } else {
                            "Ditemukan ${formatter.format(pagedResult.totalCount)} dari ${formatter.format(processedState.categoryCount)} nasabah"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                    Text(
                        text = "Ketuk kartu untuk rincian",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Customer List, Loading, or Empty State
                val listStateKey = Triple(
                    isProcessing,
                    (processedState.categoryCount == 0) to processedState.filteredCustomers.isEmpty(),
                    sortOption
                )
                AnimatedContent(
                    targetState = listStateKey,
                    transitionSpec = {
                        (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 16 }) togetherWith
                            (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { -it / 20 })
                    },
                    modifier = Modifier.weight(1f),
                    label = "beranda_filtered_list_content"
                ) { (loadingNow, emptyFlags, _) ->
                    val (isSourceEmpty, isSearchEmpty) = emptyFlags
                    when {
                        loadingNow -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = accentColor,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "Memuat data nasabah...",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                        isSourceEmpty || isSearchEmpty -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .background(badgeBgColor, CircleShape)
                                                .border(1.dp, badgeBorderColor, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.GroupOff,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isSourceEmpty) {
                                                "Belum Ada Nasabah di Kategori Ini"
                                            } else {
                                                "Nasabah Tidak Ditemukan"
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = if (isSourceEmpty) {
                                                "Tidak terdapat data nasabah untuk ${request.filterValue} pada cakupan ${request.scopeLabel}."
                                            } else {
                                                "Tidak ada nasabah yang cocok dengan kata kunci \"${searchQuery.trim()}\"."
                                            },
                                            fontSize = 12.5.sp,
                                            color = Color(0xFF64748B),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("beranda_list_page_recycler"),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                itemsIndexed(
                                    items = pagedResult.visibleItems,
                                    key = { idx, cust -> "${cust.noRekening}_${cust.cif}_${cust.namaNasabah}_$idx" }
                                ) { idx, customer ->
                                    val custSaldo = if (showSaldoInfo) {
                                        lookupDoubleByCustomer(request.savingsSaldoByKey, customer) ?: 0.0
                                    } else null
                                    val custActivityToday = if (isNewSml || isNewNpl) {
                                        getActivityTodayDeduction(request.collectionReportMap, customer)
                                    } else 0.0
                                    val isKupedesKuningItem = isPipeline &&
                                        containsCustomerInKeySet(request.pipelineKupedesKuningKeys, customer)
                                    val isLupusItem = isPipeline &&
                                        containsCustomerInKeySet(request.pipelineLupusKeys, customer)
                                    val lupusPaidLabel = if (isLupusItem) {
                                        lookupStringByCustomer(request.pipelineLupusPaidLabelByKey, customer)
                                    } else null

                                    BerandaFilteredCustomerCard(
                                        index = idx + 1,
                                        customer = customer,
                                        showMantri = request.scopeLabel.equals("Unit", ignoreCase = true),
                                        isRealisasiMode = isRealisasi,
                                        isPipelineMode = isPipeline,
                                        isKupedesKuning = isKupedesKuningItem,
                                        isLupus = isLupusItem,
                                        lupusPaidLabel = lupusPaidLabel,
                                        isTunggakanUnder6Mode = isTunggakanUnder6,
                                        isNewSmlOrNplMode = isNewSml || isNewNpl,
                                        activityTodayAmount = custActivityToday,
                                        kolekTransitionText = null,
                                        saldoTabungan = custSaldo,
                                        accentColor = accentColor,
                                        badgeBgColor = badgeBgColor,
                                        badgeBorderColor = badgeBorderColor,
                                        formatter = formatter,
                                        onClick = { onCustomerClick(customer) },
                                        modifier = Modifier
                                            .animateItem()
                                            .testTag("beranda_list_page_item_$idx")
                                    )
                                }

                                if (pagedResult.hasMore) {
                                    item(key = "beranda_list_lazy_footer") {
                                        LazyLoadingFooterRow(
                                            visibleCount = pagedResult.visibleItems.size,
                                            totalCount = pagedResult.totalCount,
                                            accentColor = accentColor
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BerandaFilteredCustomerCard(
    index: Int,
    customer: CustomerEntity,
    showMantri: Boolean,
    isRealisasiMode: Boolean,
    isPipelineMode: Boolean,
    isKupedesKuning: Boolean = false,
    isLupus: Boolean = false,
    lupusPaidLabel: String? = null,
    isTunggakanUnder6Mode: Boolean = false,
    isNewSmlOrNplMode: Boolean = false,
    activityTodayAmount: Double = 0.0,
    kolekTransitionText: String? = null,
    saldoTabungan: Double? = null,
    accentColor: Color,
    badgeBgColor: Color,
    badgeBorderColor: Color,
    formatter: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kolekText = customer.kolek.trim().ifBlank { "-" }
    val (kolekAccent, kolekBg, kolekBorder) = remember(kolekText) {
        val k = kolekText.uppercase()
        when {
            k == "KL" || k.contains("KURANG") || k == "D" || k.contains("DIRAGUKAN") ||
                k == "M" || k.contains("MACET") || k == "3" || k == "4" || k == "5" || k == "NPL" ->
                Triple(Color(0xFFDC2626), Color(0xFFFEF2F2), Color(0xFFFECACA))
            k.startsWith("SML") || k.contains("DPK") || k == "2" ->
                Triple(Color(0xFFD97706), Color(0xFFFFFBEB), Color(0xFFFDE68A))
            else ->
                Triple(Color(0xFF16A34A), Color(0xFFF0FDF4), Color(0xFFBBF7D0))
        }
    }

    val desaLabel = customer.desa.trim().ifBlank { customer.alamat.trim() }
    val mantriLabel = cleanMantriNameOnly(customer.namaMantri).ifBlank { customer.namaMantri.trim() }
    val metaLine = buildList {
        if (customer.noRekening.isNotBlank()) add(customer.noRekening.trim())
        if (customer.segmen.isNotBlank()) add(customer.segmen.trim())
        if (showMantri && mantriLabel.isNotBlank() && !mantriLabel.equals("Blank PN", ignoreCase = true)) {
            add(mantriLabel)
        }
    }.joinToString(" • ")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(badgeBgColor, CircleShape)
                        .border(1.dp, badgeBorderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$index",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        maxLines = 1
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = customer.namaNasabah.trim().ifBlank { "Tanpa Nama" },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (desaLabel.isNotBlank()) {
                        Text(
                            text = desaLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Lihat detail nasabah",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(20.dp)
                )
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isNewSmlOrNplMode) {
                        if (customer.umurTgk > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFFF1F2),
                                border = BorderStroke(0.8.dp, Color(0xFFFECDD3))
                            ) {
                                Text(
                                    text = "Tgk ${customer.umurTgk} hr",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFBE123C),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (saldoTabungan != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF0FDFA),
                                border = BorderStroke(0.8.dp, Color(0xFF99F6E4))
                            ) {
                                Text(
                                    text = "Saldo Rp ${formatDoubleClean(saldoTabungan, formatter)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F766E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (activityTodayAmount > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF0FDF4),
                                border = BorderStroke(0.8.dp, Color(0xFF86EFAC))
                            ) {
                                Text(
                                    text = "Activity Today Rp ${formatDoubleClean(activityTodayAmount, formatter)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF15803D),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    } else {
                        val primaryPillText = kolekTransitionText?.takeIf { it.isNotBlank() } ?: kolekText
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = kolekBg,
                            border = BorderStroke(0.8.dp, kolekBorder)
                        ) {
                            Text(
                                text = primaryPillText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = kolekAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (saldoTabungan != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF0FDFA),
                                border = BorderStroke(0.8.dp, Color(0xFF99F6E4))
                            ) {
                                Text(
                                    text = "Saldo Rp ${formatDoubleClean(saldoTabungan, formatter)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F766E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (isTunggakanUnder6Mode) {
                        val nowDate = remember { LocalDate.now() }
                        val elapsedMonths = remember(customer.tglReal) {
                            DateTenorUtils.monthsElapsedSince(customer.tglReal, nowDate)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFF1F2),
                            border = BorderStroke(0.8.dp, Color(0xFFFECDD3))
                        ) {
                            Text(
                                text = "Usia ${elapsedMonths?.let { "$it bln" } ?: "<6 bln"}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBE123C),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isPipelineMode) {
                        if (isLupus) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF0F9FF),
                                border = BorderStroke(0.8.dp, Color(0xFFBAE6FD))
                            ) {
                                Text(
                                    text = lupusPaidLabel?.takeIf { it.isNotBlank() } ?: "Lunas <6 Bln",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0369A1),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE0F2FE),
                                border = BorderStroke(0.8.dp, Color(0xFF7DD3FC))
                            ) {
                                Text(
                                    text = "Lupus",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0284C7),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            val nowDate = remember { LocalDate.now() }
                            val rawRemMonths = remember(customer.tglLunas, nowDate) {
                                DateTenorUtils.monthsRemainingUntil(customer.tglLunas, nowDate)
                            }
                            val elapsedMonths = remember(customer.tglReal, nowDate) {
                                DateTenorUtils.monthsElapsedSince(customer.tglReal, nowDate)
                            }
                            val effTenor = remember(customer.tenor, customer.tglReal, customer.tglLunas) {
                                DateTenorUtils.effectiveTenor(customer.tenor, customer.tglReal, customer.tglLunas)
                            }
                            val remMonths = rawRemMonths ?: if (elapsedMonths != null && effTenor != null) {
                                (effTenor - elapsedMonths).coerceAtLeast(0)
                            } else null
                            val hasHalfTenor = elapsedMonths != null && effTenor != null &&
                                effTenor > 0 && (elapsedMonths * 2 >= effTenor)
                            val isKurSeg = remember(customer.segmen) {
                                val seg = customer.segmen.trim().uppercase()
                                seg.contains("KUR") && !seg.contains("KUPRA")
                            }
                            val remLabel = when (remMonths) {
                                0 -> "JT Bln Ini"
                                null -> if (!isKurSeg && hasHalfTenor) "1/2 Jangka Waktu" else "<6 Bln"
                                else -> "Sisa $remMonths Bln"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFECFDF5),
                                border = BorderStroke(0.8.dp, Color(0xFFA7F3D0))
                            ) {
                                Text(
                                    text = remLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF047857),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (elapsedMonths != null && effTenor != null && effTenor > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFEFF6FF),
                                    border = BorderStroke(0.8.dp, Color(0xFFBFDBFE))
                                ) {
                                    Text(
                                        text = "$elapsedMonths/${effTenor} bln",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1D4ED8),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (!isKurSeg && hasHalfTenor && remLabel != "1/2 Jangka Waktu") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFEEF2FF),
                                    border = BorderStroke(0.8.dp, Color(0xFFC7D2FE))
                                ) {
                                    Text(
                                        text = "1/2 Jangka Waktu",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4338CA),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isKupedesKuning) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFFBEB),
                                    border = BorderStroke(0.8.dp, Color(0xFFFCD34D))
                                ) {
                                    Text(
                                        text = "Pernah SML 12 Bln",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (isRealisasiMode && customer.tglReal.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(0.8.dp, Color(0xFFBFDBFE))
                        ) {
                            Text(
                                text = "Real: ${customer.tglReal.trim()}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (!isNewSmlOrNplMode && customer.umurTgk > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFF1F2),
                            border = BorderStroke(0.8.dp, Color(0xFFFECDD3))
                        ) {
                            Text(
                                text = "Tgk ${customer.umurTgk} hr",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBE123C),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (isRealisasiMode) {
                        Text(
                            text = "Plafond Rp ${formatDoubleClean(customer.plafond, formatter)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF005FAF),
                            maxLines = 1
                        )
                        Text(
                            text = "OS Rp ${formatDoubleClean(customer.osPinjaman, formatter)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569),
                            maxLines = 1
                        )
                    } else if (isPipelineMode && isLupus) {
                        Text(
                            text = "Plafond Rp ${formatDoubleClean(customer.plafond, formatter)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0369A1),
                            maxLines = 1
                        )
                        Text(
                            text = "Lunas (OS Rp 0)",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B),
                            maxLines = 1
                        )
                    } else if (isPipelineMode) {
                        Text(
                            text = "OS Rp ${formatDoubleClean(customer.osPinjaman, formatter)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF047857),
                            maxLines = 1
                        )
                        Text(
                            text = "Plafond Rp ${formatDoubleClean(customer.plafond, formatter)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569),
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = "Rp ${formatDoubleClean(customer.osPinjaman, formatter)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1
                        )
                        if (customer.totalTunggakan > 0.0) {
                            Text(
                                text = "Tgk Rp ${formatDoubleClean(customer.totalTunggakan, formatter)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBE123C),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
