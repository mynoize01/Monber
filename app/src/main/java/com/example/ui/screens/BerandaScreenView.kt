package com.example.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.LocalSummaryCache
import com.example.data.model.CustomerEntity
import com.example.data.util.DateTenorUtils
import com.example.ui.components.LazyLoadingFooterRow
import com.example.ui.components.rememberLazyPagedItems
import com.example.ui.viewmodel.CustomerViewModel
import com.example.ui.viewmodel.KolekSummaryData
import com.example.ui.viewmodel.MantriDetailData
import com.example.ui.viewmodel.RealisasiNetMetrics
import com.example.ui.viewmodel.UnitSummaryData
import com.example.update.AppUpdateState
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BERANDA_PN_DIGITS_REGEX = Regex("""\d{4,9}""")

private fun extractBerandaExtraField(extraColumns: String, vararg prefixes: String): String {
    if (extraColumns.isEmpty()) return ""
    for (prefix in prefixes) {
        var searchFrom = 0
        while (searchFrom < extraColumns.length) {
            val idx = extraColumns.indexOf(prefix, startIndex = searchFrom, ignoreCase = true)
            if (idx < 0) break
            val isStartOfToken = idx == 0 || (idx >= 2 && extraColumns[idx - 1] == '|' && extraColumns[idx - 2] == '|')
            if (isStartOfToken) {
                val valStart = idx + prefix.length
                val endIdx = extraColumns.indexOf("||", startIndex = valStart)
                val raw = if (endIdx < 0) extraColumns.substring(valStart) else extraColumns.substring(valStart, endIdx)
                return raw.trim()
            }
            searchFrom = idx + prefix.length
        }
    }
    return ""
}

private data class MonthlyRealisasiPoint(
    val monthNumber: Int,
    val yearNumber: Int,
    val shortLabel: String,
    val fullLabel: String,
    val realisasi: Double,
    val netDisburs: Double,
    val debtors: Int,
    val hasData: Boolean,
    val customers: List<CustomerEntity> = emptyList()
)

private data class MonthlyKolekTrendPoint(
    val monthNumber: Int,
    val yearNumber: Int,
    val shortLabel: String,
    val fullLabel: String,
    val totalOs: Double,
    val smlOs: Double,
    val smlDeb: Int,
    val smlPct: Double,
    val nplOs: Double,
    val nplDeb: Int,
    val nplPct: Double,
    val hasData: Boolean
)

private enum class KolekTrendFocus {
    ALL,
    SML,
    NPL
}

private enum class BerandaScope(val label: String) {
    UNIT("Unit"),
    KELOLAAN("Kelolaan")
}

private enum class BerandaChartTab(val label: String) {
    REALISASI("Realisasi"),
    TREND_HEALTH("SML & NPL")
}

private enum class BerandaChartRangeMode(val label: String) {
    REPORT_YEAR("Tahun Laporan"),
    LAST_12_MONTHS("12 Bulan Terakhir")
}

private enum class PantauanCategory(
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val containerColor: Color,
    val borderColor: Color
) {
    TUSIM(
        title = "Tusim",
        subtitle = "Nasabah bertunggakan dengan saldo tabungan di atas Rp 25.001",
        accentColor = Color(0xFF0F766E),
        containerColor = Color(0xFFF0FDFA),
        borderColor = Color(0xFF99F6E4)
    ),
    TUCIL(
        title = "Tucil <100 rb",
        subtitle = "Nasabah dengan nominal tunggakan di bawah Rp 100.000",
        accentColor = Color(0xFFC2410C),
        containerColor = Color(0xFFFFF7ED),
        borderColor = Color(0xFFFED7AA)
    ),
    TUNGGAKAN_UNDER_6(
        title = "Tunggakan <6 bln",
        subtitle = "Pinjaman baru berjalan kurang dari 6 bulan yang sudah menunggak",
        accentColor = Color(0xFFBE123C),
        containerColor = Color(0xFFFFF1F2),
        borderColor = Color(0xFFFECDD3)
    ),
    NEW_SML(
        title = "New SML",
        subtitle = "Nasabah dengan kolek Akhir Bulan Lancar yang pada posisi Daily menjadi SML",
        accentColor = Color(0xFFD97706),
        containerColor = Color(0xFFFFFBEB),
        borderColor = Color(0xFFFDE68A)
    ),
    NEW_NPL(
        title = "New NPL",
        subtitle = "Nasabah dengan kolek Akhir Bulan SML yang pada posisi Daily menjadi NPL",
        accentColor = Color(0xFF9F1239),
        containerColor = Color(0xFFFFF1F2),
        borderColor = Color(0xFFFDA4AF)
    )
}

private data class BerandaAlertCustomerItem(
    val namaNasabah: String,
    val noRekening: String,
    val kolek: String,
    val kolekBulanLalu: String = "",
    val kolekAkhirBulan: String = "",
    val osPinjaman: Double,
    val totalTunggakan: Double,
    val saldoTabungan: Double,
    val umurTunggakanHari: Int,
    val lamaPinjamanBulan: Int?,
    val namaMantri: String,
    val segmen: String,
    val customer: CustomerEntity,
    val activityTodayAmount: Double = 0.0
)

private data class BerandaAlertCategoryData(
    val summary: UnitSummaryData = UnitSummaryData(),
    val customers: List<BerandaAlertCustomerItem> = emptyList()
)

private enum class NotifFilterTab(val label: String) {
    SEMUA("Semua"),
    JATUH_TEMPO("Jatuh Tempo"),
    ACTIVITY_TODAY("Activity Today")
}

private data class BerandaNotificationCustomerItem(
    val namaNasabah: String,
    val noRekening: String,
    val kolek: String,
    val osPinjaman: Double,
    val totalTunggakan: Double,
    val npd: String,
    val namaMantri: String,
    val segmen: String,
    val isJatuhTempo: Boolean,
    val isActivityToday: Boolean,
    val activityTodayAmount: Double = 0.0,
    val activityTodayRaw: String = "",
    val customer: CustomerEntity
)

private data class BerandaUnitBaseDerived(
    val fallbackUnitSummary: UnitSummaryData = UnitSummaryData(),
    val fallbackUnitKolek: KolekSummaryData = KolekSummaryData(),
    val kelolaanCustomers: List<CustomerEntity> = emptyList(),
    val kelolaanCustomersSummary: UnitSummaryData = UnitSummaryData(),
    val kelolaanCustomersKolek: KolekSummaryData = KolekSummaryData()
)

private class BerandaUnitBaseCacheEntry(
    val monitoring: List<CustomerEntity>,
    val loggedInPN: String,
    val cleanPnDigits: String,
    val displayName: String,
    val result: BerandaUnitBaseDerived
)

private data class BerandaPipelineCandidate(
    val customer: CustomerEntity,
    val rawRek: String,
    val digitsRek: String,
    val noZeroRek: String,
    val fmt15Rek: String,
    val last15Rek: String,
    val rawCifUpper: String,
    val normCif: String,
    val rawBlnLaluKolek: String,
    val rawAkhirBulanKolek: String,
    val rawTglReal: String,
    val rawTglLunas: String,
    val isKurSeg: Boolean,
    val pipelineKolekStr: String
)

private data class BerandaCorePortfolioDerived(
    val kelolaanSegmenSource: List<CustomerEntity> = emptyList(),
    val resolvedBerandaCustomers: List<CustomerEntity> = emptyList(),
    val segmenKelolaanGroups: List<Triple<String, Double, Int>> = emptyList(),
    val tusimData: BerandaAlertCategoryData = BerandaAlertCategoryData(),
    val tucilData: BerandaAlertCategoryData = BerandaAlertCategoryData(),
    val tunggakanUnder6Data: BerandaAlertCategoryData = BerandaAlertCategoryData(),
    val newSmlData: BerandaAlertCategoryData = BerandaAlertCategoryData(),
    val newNplData: BerandaAlertCategoryData = BerandaAlertCategoryData(),
    val savingsSaldoByKey: Map<String, Double> = emptyMap(),
    val kolekTransitionByKey: Map<String, String> = emptyMap(),
    val notificationCustomers: List<BerandaNotificationCustomerItem> = emptyList(),
    val mainByRek: Map<String, CustomerEntity> = emptyMap(),
    val mainByCif: Map<String, CustomerEntity> = emptyMap(),
    val activeLoanKeys: Set<String> = emptySet(),
    val pipelineActiveCandidates: List<BerandaPipelineCandidate> = emptyList(),
    val refYear: Int = 0,
    val refMonth: Int = 0,
    val nowDate: LocalDate = LocalDate.now()
)

private class BerandaCorePortfolioCacheEntry(
    val monitoring: List<CustomerEntity>,
    val daily: List<CustomerEntity>,
    val akhir: List<CustomerEntity>,
    val bulanLalu: List<CustomerEntity>,
    val kelolaanCustomers: List<CustomerEntity>,
    val dailyDataMap: Map<String, CustomerEntity>,
    val priorMonthLw321KolekMap: Map<String, String>,
    val periodDateDaily: String,
    val periodDateAkhirBulan: String,
    val periodDateBulanLalu: String,
    val di319Rows: List<com.example.data.model.Di319Row>,
    val collectionReportMap: Map<String, com.example.data.network.CollectionReportInfo>,
    val loggedInPN: String,
    val cleanPnDigits: String,
    val displayName: String,
    val effectiveScope: BerandaScope,
    val result: BerandaCorePortfolioDerived
)

private data class BerandaPipelineDerived(
    val pipelineCustomers: List<CustomerEntity> = emptyList(),
    val pipelineSummary: UnitSummaryData = UnitSummaryData(),
    val pipelineKurCount: Int = 0,
    val pipelineKupedesCount: Int = 0,
    val pipelineKupedesKuningCount: Int = 0,
    val pipelineLupusCount: Int = 0,
    val pipelineKupedesKuningKeys: Set<String> = emptySet(),
    val pipelineLupusKeys: Set<String> = emptySet(),
    val pipelineLupusPaidLabelByKey: Map<String, String> = emptyMap()
)

private class BerandaPipelineCacheEntry(
    val coreResult: BerandaCorePortfolioDerived,
    val monthlyKolekHistoryByMonth: Map<Int, Map<String, String>>,
    val monthlyCustomersByMonth: Map<Int, List<CustomerEntity>>,
    val daily: List<CustomerEntity>,
    val akhir: List<CustomerEntity>,
    val bulanLalu: List<CustomerEntity>,
    val periodDateBulanLalu: String,
    val loggedInPN: String,
    val cleanPnDigits: String,
    val displayName: String,
    val effectiveScope: BerandaScope,
    val result: BerandaPipelineDerived
)

@Volatile private var cachedBerandaBgBitmap: ImageBitmap? = null
@Volatile private var cachedUnitBaseEntry: BerandaUnitBaseCacheEntry? = null
@Volatile private var cachedCorePortfolioEntry: BerandaCorePortfolioCacheEntry? = null
@Volatile private var cachedPipelineEntry: BerandaPipelineCacheEntry? = null

@Composable
fun BerandaScreenView(
    viewModel: CustomerViewModel,
    formatter: NumberFormat,
    onOpenGlobalSearch: () -> Unit,
    onOpenKelolaan: () -> Unit,
    onOpenKunjungan: () -> Unit,
    onOpenMonitoring: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onOpenCustomerListPage: (BerandaCustomerListPageRequest) -> Unit,
    onOpenCustomerDetail: (CustomerEntity) -> Unit,
    onOpenRealisasiDetail: (BerandaRealisasiDetailRequest) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val loggedInPN by viewModel.loggedInPN.collectAsState()
    val loggedInMantriDetails by viewModel.loggedInMantriDetails.collectAsState()
    val summaryDaily by viewModel.summaryDaily.collectAsState()
    val summaryAkhirBulan by viewModel.summaryAkhirBulan.collectAsState()
    val summaryBulanLalu by viewModel.summaryBulanLalu.collectAsState()
    val kolekSummaryDaily by viewModel.kolekSummaryDaily.collectAsState()
    val kolekSummaryAkhirBulan by viewModel.kolekSummaryAkhirBulan.collectAsState()
    val kolekSummaryBulanLalu by viewModel.kolekSummaryBulanLalu.collectAsState()
    val mantriSummaryDaily by viewModel.mantriSummaryDaily.collectAsState()
    val mantriSummaryAkhirBulan by viewModel.mantriSummaryAkhirBulan.collectAsState()
    val mantriSummaryBulanLalu by viewModel.mantriSummaryBulanLalu.collectAsState()

    val dashboardMonthlySummary by viewModel.dashboardMonthlySummary.collectAsState()
    val dashboardMonthlyKolekSummary by viewModel.dashboardMonthlyKolekSummary.collectAsState()
    val dashboardMonthlyMantriSummary by viewModel.dashboardMonthlyMantriSummary.collectAsState()
    val dashboardMonthlyRealisasi by viewModel.dashboardMonthlyRealisasi.collectAsState()
    val berandaQuickSnapshots by viewModel.berandaQuickSnapshots.collectAsState()

    val periodDateDaily by viewModel.periodDateDaily.collectAsState()
    val periodDateAkhirBulan by viewModel.periodDateAkhirBulan.collectAsState()
    val periodDateBulanLalu by viewModel.periodDateBulanLalu.collectAsState()

    val monitoringCustomers by viewModel.monitoringCustomers.collectAsState()
    val dailyCustomers by viewModel.dailyCustomers.collectAsState()
    val akhirBulanCustomers by viewModel.akhirBulanCustomers.collectAsState()
    val bulanLaluCustomers by viewModel.bulanLaluCustomers.collectAsState()
    val dailyDataMap by viewModel.dailyDataMap.collectAsState()
    val priorMonthLw321KolekMap by viewModel.priorMonthLw321KolekMap.collectAsState()
    val monthlyKolekHistoryByMonth by viewModel.monthlyKolekHistoryByMonth.collectAsState()
    val monthlyCustomersByMonth by viewModel.monthlyCustomersByMonth.collectAsState()
    val di319Rows by viewModel.di319Rows.collectAsState()
    val collectionReportMap by viewModel.collectionReportMap.collectAsState()
    val kunjunganKeys by viewModel.kunjunganKeys.collectAsState()
    val activeVisitDateStr by viewModel.activeVisitDateStr.collectAsState()
    val dueTodayCount by viewModel.dueTodayCount.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isShowingCachedOfflineData by viewModel.isShowingCachedOfflineData.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadAllMonthlyChartData()
        viewModel.ensureMonthlyKolekHistoryLoaded()
        if (summaryDaily.debtors == 0 && dailyCustomers.isEmpty()) {
            viewModel.loadSummaryForPeriod("DAILY")
        }
        if (summaryAkhirBulan.debtors == 0 && akhirBulanCustomers.isEmpty()) {
            viewModel.loadSummaryForPeriod("AKHIR_BULAN")
        }
        if (summaryBulanLalu.debtors == 0 && bulanLaluCustomers.isEmpty()) {
            viewModel.loadSummaryForPeriod("BULAN_LALU")
        }
    }

    LaunchedEffect(dailyCustomers.size, akhirBulanCustomers.size, monitoringCustomers.size) {
        if (dailyCustomers.isNotEmpty() || akhirBulanCustomers.isNotEmpty() || monitoringCustomers.isNotEmpty()) {
            viewModel.refreshMonthlyRealisasiChart()
        }
    }

    val cleanPnDigits = remember(loggedInPN) {
        val raw = loggedInPN.trim()
        val digits = BERANDA_PN_DIGITS_REGEX.find(raw)?.value ?: raw
        digits.trimStart('0').ifEmpty { digits }
    }

    val displayName = remember(loggedInPN, loggedInMantriDetails, cleanPnDigits) {
        when {
            loggedInPN.isBlank() -> "Mantri BRI"
            loggedInMantriDetails.contains(" - ") ->
                loggedInMantriDetails.substringAfter(" - ").trim().ifBlank { "Nurul Mubin" }
            loggedInMantriDetails.isNotBlank() && !loggedInMantriDetails.contains("Mikro", ignoreCase = true) ->
                loggedInMantriDetails.trim()
            cleanPnDigits == "207803" -> "Nurul Mubin"
            else -> "Mantri $cleanPnDigits"
        }
    }

    var berandaScope by remember(loggedInPN) {
        mutableStateOf(if (loggedInPN.isNotBlank()) BerandaScope.KELOLAAN else BerandaScope.UNIT)
    }
    var activeChartTab by remember { mutableStateOf(BerandaChartTab.REALISASI) }
    var chartRangeMode by remember { mutableStateOf(BerandaChartRangeMode.REPORT_YEAR) }
    var showChartRangeMenu by remember { mutableStateOf(false) }
    var selectedChartMonthIndex by remember { mutableIntStateOf(-1) }
    var showKualitasSheet by remember { mutableStateOf(false) }
    var showSegmenSheet by remember { mutableStateOf(false) }
    var selectedTrendMonthIndex by remember { mutableIntStateOf(-1) }
    var trendFocus by remember { mutableStateOf(KolekTrendFocus.ALL) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    // Helper to look up Mantri stats cleanly inside MantriDetailData map
    fun findMantriDetail(map: Map<String, MantriDetailData>): MantriDetailData? {
        if (loggedInPN.isBlank() || map.isEmpty()) return null
        val targetClean = cleanMantriNameOnly(displayName)
        return map.entries.firstOrNull { entry ->
            val keyClean = cleanMantriNameOnly(entry.key)
            keyClean.equals(targetClean, ignoreCase = true) ||
                entry.key.contains(displayName, ignoreCase = true) ||
                (cleanPnDigits.isNotBlank() && entry.key.contains(cleanPnDigits))
        }?.value
    }

    // Compute Unit fallback & Kelolaan base off the main thread with instant reference cache
    val matchedUnitBaseCache = remember(monitoringCustomers, loggedInPN, cleanPnDigits, displayName) {
        val cached = cachedUnitBaseEntry
        if (cached != null &&
            cached.monitoring === monitoringCustomers &&
            cached.loggedInPN == loggedInPN &&
            cached.cleanPnDigits == cleanPnDigits &&
            cached.displayName == displayName
        ) {
            cached.result
        } else {
            null
        }
    }
    val unitBaseDerived by produceState(
        initialValue = matchedUnitBaseCache ?: cachedUnitBaseEntry?.result ?: BerandaUnitBaseDerived(),
        monitoringCustomers,
        loggedInPN,
        cleanPnDigits,
        displayName
    ) {
        if (matchedUnitBaseCache != null) {
            value = matchedUnitBaseCache
            return@produceState
        }
        val computed = withContext(Dispatchers.Default) {
            val unitSum = UnitSummaryData(
                os = monitoringCustomers.sumOf { it.osPinjaman },
                debtors = monitoringCustomers.size
            )
            val unitKol = calculateKolekSummaryFromList(monitoringCustomers)
            val kelolaanList = if (loggedInPN.isBlank()) {
                emptyList()
            } else {
                monitoringCustomers.filter { cust ->
                    val custPnDigits = cust.pnMantri.filter { it.isDigit() }.trimStart('0')
                    (cleanPnDigits.isNotBlank() && custPnDigits == cleanPnDigits) ||
                        cust.pnMantri.trim().equals(loggedInPN.trim(), ignoreCase = true) ||
                        cust.namaMantri.contains(loggedInPN.trim(), ignoreCase = true) ||
                        cust.namaMantri.contains(displayName, ignoreCase = true)
                }
            }
            val kelolaanSum = UnitSummaryData(
                os = kelolaanList.sumOf { it.osPinjaman },
                debtors = kelolaanList.size
            )
            val kelolaanKol = calculateKolekSummaryFromList(kelolaanList)
            BerandaUnitBaseDerived(
                fallbackUnitSummary = unitSum,
                fallbackUnitKolek = unitKol,
                kelolaanCustomers = kelolaanList,
                kelolaanCustomersSummary = kelolaanSum,
                kelolaanCustomersKolek = kelolaanKol
            )
        }
        cachedUnitBaseEntry = BerandaUnitBaseCacheEntry(
            monitoring = monitoringCustomers,
            loggedInPN = loggedInPN,
            cleanPnDigits = cleanPnDigits,
            displayName = displayName,
            result = computed
        )
        value = computed
    }

    val fallbackUnitSummary = unitBaseDerived.fallbackUnitSummary
    val fallbackUnitKolek = unitBaseDerived.fallbackUnitKolek
    val kelolaanCustomers = unitBaseDerived.kelolaanCustomers

    val kelolaanSummaryFromDaily = remember(mantriSummaryDaily, unitBaseDerived, displayName, cleanPnDigits) {
        val dailyMantri = findMantriDetail(mantriSummaryDaily)
        when {
            dailyMantri != null && dailyMantri.total.debtors > 0 -> dailyMantri.total
            unitBaseDerived.kelolaanCustomersSummary.debtors > 0 -> unitBaseDerived.kelolaanCustomersSummary
            else -> {
                val akhirMantri = findMantriDetail(mantriSummaryAkhirBulan)
                akhirMantri?.total ?: UnitSummaryData()
            }
        }
    }

    // Active Unit summary (Daily -> Akhir Bulan -> Bulan Lalu -> monitoringCustomers)
    val unitActiveSummary = remember(summaryDaily, summaryAkhirBulan, summaryBulanLalu, fallbackUnitSummary) {
        when {
            summaryDaily.debtors > 0 -> summaryDaily
            summaryAkhirBulan.debtors > 0 -> summaryAkhirBulan
            summaryBulanLalu.debtors > 0 -> summaryBulanLalu
            else -> fallbackUnitSummary
        }
    }
    val unitActiveKolek = remember(kolekSummaryDaily, kolekSummaryAkhirBulan, kolekSummaryBulanLalu, fallbackUnitKolek) {
        when {
            kolekSummaryDaily.lancar.debtors > 0 || kolekSummaryDaily.npl.debtors > 0 -> kolekSummaryDaily
            kolekSummaryAkhirBulan.lancar.debtors > 0 || kolekSummaryAkhirBulan.npl.debtors > 0 -> kolekSummaryAkhirBulan
            kolekSummaryBulanLalu.lancar.debtors > 0 || kolekSummaryBulanLalu.npl.debtors > 0 -> kolekSummaryBulanLalu
            else -> fallbackUnitKolek
        }
    }

    // Active Kelolaan summary & kolek
    val kelolaanActiveSummary = remember(
        kelolaanSummaryFromDaily,
        mantriSummaryAkhirBulan,
        mantriSummaryBulanLalu,
        unitBaseDerived,
        displayName,
        cleanPnDigits
    ) {
        if (kelolaanSummaryFromDaily.debtors > 0) {
            kelolaanSummaryFromDaily
        } else {
            findMantriDetail(mantriSummaryAkhirBulan)?.total
                ?: findMantriDetail(mantriSummaryBulanLalu)?.total
                ?: unitBaseDerived.kelolaanCustomersSummary
        }
    }
    val kelolaanActiveKolek = remember(
        mantriSummaryDaily,
        mantriSummaryAkhirBulan,
        mantriSummaryBulanLalu,
        unitBaseDerived,
        displayName,
        cleanPnDigits
    ) {
        val mDaily = findMantriDetail(mantriSummaryDaily)
        val mAkhir = findMantriDetail(mantriSummaryAkhirBulan)
        val mBln = findMantriDetail(mantriSummaryBulanLalu)
        val target = when {
            mDaily != null && mDaily.total.debtors > 0 -> mDaily
            mAkhir != null && mAkhir.total.debtors > 0 -> mAkhir
            mBln != null && mBln.total.debtors > 0 -> mBln
            else -> null
        }
        if (target != null) {
            KolekSummaryData(
                lancar = target.lancar,
                sml = target.sml,
                npl = target.npl
            )
        } else {
            unitBaseDerived.kelolaanCustomersKolek
        }
    }

    // Resolve active scope data (if Kelolaan chosen & logged in with data, use Kelolaan, else Unit)
    val effectiveScope = if (berandaScope == BerandaScope.KELOLAAN && loggedInPN.isNotBlank() && kelolaanActiveSummary.debtors > 0) {
        BerandaScope.KELOLAAN
    } else {
        BerandaScope.UNIT
    }

    val activeScopeSummary = if (effectiveScope == BerandaScope.KELOLAAN) kelolaanActiveSummary else unitActiveSummary
    val activeScopeKolek = if (effectiveScope == BerandaScope.KELOLAAN) kelolaanActiveKolek else unitActiveKolek

    val latestDateText = remember(periodDateDaily, periodDateAkhirBulan, periodDateBulanLalu) {
        formatShortDisplayDate(
            periodDateDaily.ifBlank { periodDateAkhirBulan.ifBlank { periodDateBulanLalu } }
        )
    }

    // Build Tahun Laporan (default) or 12-month rolling timeline for Realisasi & Netdisburse
    val reportChartYear = remember(periodDateDaily, periodDateAkhirBulan, periodDateBulanLalu) {
        val cal = Calendar.getInstance()
        val activeDateRaw = periodDateDaily
            .ifBlank { periodDateAkhirBulan.ifBlank { periodDateBulanLalu } }
        DateTenorUtils.parseYearMonthDay(activeDateRaw)?.first ?: cal.get(Calendar.YEAR)
    }

    val realisasiPoints = remember(
        effectiveScope,
        chartRangeMode,
        dashboardMonthlyRealisasi,
        summaryDaily,
        summaryAkhirBulan,
        summaryBulanLalu,
        periodDateDaily,
        periodDateAkhirBulan,
        periodDateBulanLalu,
        displayName,
        cleanPnDigits,
        loggedInPN
    ) {
        val shortMonthNames = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
        val fullMonthNames = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )

        val cal = Calendar.getInstance()
        val fallbackY = cal.get(Calendar.YEAR)
        val fallbackM = cal.get(Calendar.MONTH) + 1

        fun parseYm(raw: String): Pair<Int, Int>? {
            val parsed = DateTenorUtils.parseYearMonthDay(raw) ?: return null
            return parsed.first to parsed.second
        }

        val dailyYm = if (summaryDaily.debtors > 0) parseYm(periodDateDaily) else null
        val akhirYm = if (summaryAkhirBulan.debtors > 0) parseYm(periodDateAkhirBulan) else null
        val blnLaluYm = if (summaryBulanLalu.debtors > 0) parseYm(periodDateBulanLalu) else null

        val (endYear, endMonth) = dailyYm ?: akhirYm ?: blnLaluYm ?: (fallbackY to fallbackM)
        val targetCleanName = cleanMantriNameOnly(displayName)

        fun findMantriRealisasi(map: Map<String, RealisasiNetMetrics>): RealisasiNetMetrics? {
            if (loggedInPN.isBlank() || map.isEmpty()) return null
            return map.entries.firstOrNull { entry ->
                val keyClean = cleanMantriNameOnly(entry.key)
                keyClean.equals(targetCleanName, ignoreCase = true) ||
                    entry.key.contains(displayName, ignoreCase = true) ||
                    (cleanPnDigits.isNotBlank() && entry.key.contains(cleanPnDigits))
            }?.value
        }

        fun findMantriRealisasiCustomers(map: Map<String, List<CustomerEntity>>): List<CustomerEntity> {
            if (loggedInPN.isBlank() || map.isEmpty()) return emptyList()
            return map.entries.firstOrNull { entry ->
                val keyClean = cleanMantriNameOnly(entry.key)
                keyClean.equals(targetCleanName, ignoreCase = true) ||
                    entry.key.contains(displayName, ignoreCase = true) ||
                    (cleanPnDigits.isNotBlank() && entry.key.contains(cleanPnDigits))
            }?.value ?: emptyList()
        }

        val targetMonths: List<Pair<Int, Int>> = if (chartRangeMode == BerandaChartRangeMode.LAST_12_MONTHS) {
            (-11..0).map { offset ->
                val totalMonths = endYear * 12 + (endMonth - 1) + offset
                totalMonths.floorDiv(12) to ((totalMonths % 12 + 12) % 12 + 1)
            }
        } else {
            (1..12).map { mo -> endYear to mo }
        }

        targetMonths.map { (yr, mo) ->
            val snapshot = dashboardMonthlyRealisasi[yr * 100 + mo]

            val metrics = if (effectiveScope == BerandaScope.KELOLAAN) {
                snapshot?.byMantri?.let { findMantriRealisasi(it) } ?: RealisasiNetMetrics()
            } else {
                snapshot?.unit ?: RealisasiNetMetrics()
            }

            val monthCustomers = if (effectiveScope == BerandaScope.KELOLAAN) {
                snapshot?.byMantriCustomers?.let { findMantriRealisasiCustomers(it) }.orEmpty()
            } else {
                snapshot?.unitCustomers.orEmpty()
            }

            MonthlyRealisasiPoint(
                monthNumber = mo,
                yearNumber = yr,
                shortLabel = shortMonthNames[mo - 1],
                fullLabel = "${fullMonthNames[mo - 1]} $yr",
                realisasi = metrics.realisasi,
                netDisburs = metrics.netDisburs,
                debtors = metrics.debtors,
                hasData = metrics.debtors > 0 || metrics.realisasi > 0.0,
                customers = monthCustomers
            )
        }
    }

    // Build Tahun Laporan (default) or 12-month rolling historical SML & NPL trend timeline
    val kolekTrendPoints = remember(
        effectiveScope,
        chartRangeMode,
        dashboardMonthlySummary,
        dashboardMonthlyKolekSummary,
        dashboardMonthlyMantriSummary,
        summaryDaily,
        summaryAkhirBulan,
        summaryBulanLalu,
        kolekSummaryDaily,
        kolekSummaryAkhirBulan,
        kolekSummaryBulanLalu,
        mantriSummaryDaily,
        mantriSummaryAkhirBulan,
        mantriSummaryBulanLalu,
        periodDateDaily,
        periodDateAkhirBulan,
        periodDateBulanLalu,
        displayName,
        cleanPnDigits,
        loggedInPN
    ) {
        val shortMonthNames = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
        val fullMonthNames = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )

        val cal = Calendar.getInstance()
        val fallbackY = cal.get(Calendar.YEAR)
        val fallbackM = cal.get(Calendar.MONTH) + 1

        fun parseYm(raw: String): Pair<Int, Int>? {
            val parsed = DateTenorUtils.parseYearMonthDay(raw) ?: return null
            return parsed.first to parsed.second
        }

        val dailyYm = if (summaryDaily.debtors > 0) parseYm(periodDateDaily) else null
        val akhirYm = if (summaryAkhirBulan.debtors > 0) parseYm(periodDateAkhirBulan) else null
        val blnLaluYm = if (summaryBulanLalu.debtors > 0) parseYm(periodDateBulanLalu) else null

        val (endYear, endMonth) = dailyYm ?: akhirYm ?: blnLaluYm ?: (fallbackY to fallbackM)

        val targetMonths: List<Pair<Int, Int>> = if (chartRangeMode == BerandaChartRangeMode.LAST_12_MONTHS) {
            (-11..0).map { offset ->
                val totalMonths = endYear * 12 + (endMonth - 1) + offset
                totalMonths.floorDiv(12) to ((totalMonths % 12 + 12) % 12 + 1)
            }
        } else {
            (1..12).map { mo -> endYear to mo }
        }

        val hasExtendedKeys = dashboardMonthlySummary.keys.any { it > 12 } ||
            dashboardMonthlyKolekSummary.keys.any { it > 12 } ||
            dashboardMonthlyMantriSummary.keys.any { it > 12 }

        targetMonths.map { (yr, mo) ->
            val ym = yr to mo
            val isFuture = yr > endYear || (yr == endYear && mo > endMonth)
            val preferredKey = if (yr % 2 == 0) mo + 12 else mo
            val lookupKey: Int? = when {
                dashboardMonthlySummary.containsKey(preferredKey) ||
                    dashboardMonthlyKolekSummary.containsKey(preferredKey) ||
                    dashboardMonthlyMantriSummary.containsKey(preferredKey) -> preferredKey
                !hasExtendedKeys && yr == endYear -> mo
                else -> null
            }

            val (totalOs, smlData, nplData) = if (isFuture) {
                Triple(0.0, UnitSummaryData(), UnitSummaryData())
            } else if (effectiveScope == BerandaScope.KELOLAAN) {
                val mantriDetail = when {
                    dailyYm == ym -> findMantriDetail(mantriSummaryDaily)
                        ?: lookupKey?.let { dashboardMonthlyMantriSummary[it] }?.let { findMantriDetail(it) }
                    akhirYm == ym -> findMantriDetail(mantriSummaryAkhirBulan)
                        ?: lookupKey?.let { dashboardMonthlyMantriSummary[it] }?.let { findMantriDetail(it) }
                    blnLaluYm == ym -> findMantriDetail(mantriSummaryBulanLalu)
                        ?: lookupKey?.let { dashboardMonthlyMantriSummary[it] }?.let { findMantriDetail(it) }
                    else -> lookupKey?.let { dashboardMonthlyMantriSummary[it] }?.let { findMantriDetail(it) }
                }
                if (mantriDetail != null) {
                    val tOs = mantriDetail.total.os.takeIf { it > 0.0 }
                        ?: (mantriDetail.lancar.os + mantriDetail.sml.os + mantriDetail.npl.os)
                    Triple(tOs, mantriDetail.sml, mantriDetail.npl)
                } else {
                    Triple(0.0, UnitSummaryData(), UnitSummaryData())
                }
            } else {
                val (uSum, kSum) = when {
                    dailyYm == ym && summaryDaily.debtors > 0 -> summaryDaily to kolekSummaryDaily
                    akhirYm == ym && summaryAkhirBulan.debtors > 0 -> summaryAkhirBulan to kolekSummaryAkhirBulan
                    blnLaluYm == ym && summaryBulanLalu.debtors > 0 -> summaryBulanLalu to kolekSummaryBulanLalu
                    else -> (lookupKey?.let { dashboardMonthlySummary[it] } ?: UnitSummaryData()) to
                        (lookupKey?.let { dashboardMonthlyKolekSummary[it] } ?: KolekSummaryData())
                }
                val tOs = uSum.os.takeIf { it > 0.0 }
                    ?: (kSum.lancar.os + kSum.sml.os + kSum.npl.os)
                Triple(tOs, kSum.sml, kSum.npl)
            }

            val smlPct = if (totalOs > 0.0) (smlData.os / totalOs) * 100.0 else 0.0
            val nplPct = if (totalOs > 0.0) (nplData.os / totalOs) * 100.0 else 0.0
            val hasData = totalOs > 0.0 || smlData.debtors > 0 || nplData.debtors > 0

            MonthlyKolekTrendPoint(
                monthNumber = mo,
                yearNumber = yr,
                shortLabel = shortMonthNames[mo - 1],
                fullLabel = "${fullMonthNames[mo - 1]} $yr",
                totalOs = totalOs,
                smlOs = smlData.os,
                smlDeb = smlData.debtors,
                smlPct = smlPct,
                nplOs = nplData.os,
                nplDeb = nplData.debtors,
                nplPct = nplPct,
                hasData = hasData
            )
        }
    }

    // Notifications summary (real app state + customer notifications)
    val hasUpdateAvailable = appUpdateState is AppUpdateState.UpdateAvailable ||
        appUpdateState is AppUpdateState.ReadyToInstall ||
        appUpdateState is AppUpdateState.NeedsInstallPermission

    val updateVersionTag = when (val st = appUpdateState) {
        is AppUpdateState.UpdateAvailable -> st.release.tagName
        is AppUpdateState.ReadyToInstall -> st.release.tagName
        is AppUpdateState.NeedsInstallPermission -> st.release.tagName
        else -> ""
    }

    val totalOs = activeScopeSummary.os.takeIf { it > 0.0 }
        ?: (activeScopeKolek.lancar.os + activeScopeKolek.sml.os + activeScopeKolek.npl.os)

    val lancarOs = activeScopeKolek.lancar.os
    val lancarDeb = activeScopeKolek.lancar.debtors
    val lancarOsPct = if (totalOs > 0.0) (lancarOs / totalOs) * 100.0 else 0.0

    val smlOs = activeScopeKolek.sml.os
    val smlDeb = activeScopeKolek.sml.debtors
    val smlOsPct = if (totalOs > 0.0) (smlOs / totalOs) * 100.0 else 0.0

    val nplOs = activeScopeKolek.npl.os
    val nplDeb = activeScopeKolek.npl.debtors
    val nplOsPct = if (totalOs > 0.0) (nplOs / totalOs) * 100.0 else 0.0

    // 1. Core portfolio computation (Segmen, Tusim, Tucil <100 rb, Tunggakan <6 bln, New SML, New NPL, Notifications)
    //    Completely decoupled from 24-month history streams so monthly emissions never cancel or delay these cards!
    val matchedCorePortfolioCache = remember(
        monitoringCustomers,
        dailyCustomers,
        akhirBulanCustomers,
        bulanLaluCustomers,
        kelolaanCustomers,
        dailyDataMap,
        priorMonthLw321KolekMap,
        periodDateDaily,
        periodDateAkhirBulan,
        periodDateBulanLalu,
        di319Rows,
        collectionReportMap,
        loggedInPN,
        cleanPnDigits,
        displayName,
        effectiveScope
    ) {
        val cached = cachedCorePortfolioEntry
        if (cached != null &&
            cached.monitoring === monitoringCustomers &&
            cached.daily === dailyCustomers &&
            cached.akhir === akhirBulanCustomers &&
            cached.bulanLalu === bulanLaluCustomers &&
            cached.kelolaanCustomers === kelolaanCustomers &&
            cached.dailyDataMap === dailyDataMap &&
            cached.priorMonthLw321KolekMap === priorMonthLw321KolekMap &&
            cached.periodDateDaily == periodDateDaily &&
            cached.periodDateAkhirBulan == periodDateAkhirBulan &&
            cached.periodDateBulanLalu == periodDateBulanLalu &&
            cached.di319Rows === di319Rows &&
            cached.collectionReportMap === collectionReportMap &&
            cached.loggedInPN == loggedInPN &&
            cached.cleanPnDigits == cleanPnDigits &&
            cached.displayName == displayName &&
            cached.effectiveScope == effectiveScope
        ) {
            cached.result
        } else {
            null
        }
    }

    val corePortfolioDerived by produceState(
        initialValue = matchedCorePortfolioCache ?: cachedCorePortfolioEntry?.result ?: BerandaCorePortfolioDerived(),
        monitoringCustomers,
        dailyCustomers,
        akhirBulanCustomers,
        bulanLaluCustomers,
        kelolaanCustomers,
        dailyDataMap,
        priorMonthLw321KolekMap,
        periodDateDaily,
        periodDateAkhirBulan,
        periodDateBulanLalu,
        di319Rows,
        collectionReportMap,
        loggedInPN,
        cleanPnDigits,
        displayName,
        effectiveScope
    ) {
        if (matchedCorePortfolioCache != null) {
            value = matchedCorePortfolioCache
            return@produceState
        }
        val computed = withContext(Dispatchers.Default) {
            val mainByRek = HashMap<String, CustomerEntity>(monitoringCustomers.size * 2)
            val mainByCif = HashMap<String, CustomerEntity>(monitoringCustomers.size)
            for (m in monitoringCustomers) {
                val rawRek = m.noRekening.trim()
                val cleanRek = rawRek.replace("-", "").replace(".", "").trim()
                if (rawRek.isNotBlank()) mainByRek[rawRek] = m
                if (cleanRek.isNotBlank()) mainByRek[cleanRek] = m
                val cifKey = m.cif.trim().uppercase()
                if (cifKey.isNotBlank()) mainByCif[cifKey] = m
            }

            val targetCleanName = cleanMantriNameOnly(displayName)
            fun matchMantri(list: List<CustomerEntity>): List<CustomerEntity> {
                if (loggedInPN.isBlank()) return emptyList()
                val trimmedLoginPn = loggedInPN.trim()
                return list.filter { cust ->
                    val rawRek = cust.noRekening.trim()
                    val cleanRek = rawRek.replace("-", "").replace(".", "").trim()
                    val mainCust = mainByRek[rawRek]
                        ?: mainByRek[cleanRek]
                        ?: (if (cust.cif.isNotBlank()) mainByCif[cust.cif.trim().uppercase()] else null)

                    val custPnDigits = cust.pnMantri.filter { it.isDigit() }.trimStart('0')
                    val mainPnDigits = mainCust?.pnMantri?.filter { it.isDigit() }?.trimStart('0') ?: ""
                    val custMantriClean = cleanMantriNameOnly(cust.namaMantri)
                    val mainMantriClean = mainCust?.let { cleanMantriNameOnly(it.namaMantri) } ?: ""

                    (cleanPnDigits.isNotBlank() && (custPnDigits == cleanPnDigits || mainPnDigits == cleanPnDigits)) ||
                        cust.pnMantri.trim().equals(trimmedLoginPn, ignoreCase = true) ||
                        (mainCust != null && mainCust.pnMantri.trim().equals(trimmedLoginPn, ignoreCase = true)) ||
                        cust.namaMantri.contains(trimmedLoginPn, ignoreCase = true) ||
                        cust.namaMantri.contains(displayName, ignoreCase = true) ||
                        (targetCleanName.isNotBlank() && (
                            custMantriClean.equals(targetCleanName, ignoreCase = true) ||
                                mainMantriClean.equals(targetCleanName, ignoreCase = true)
                            ))
                }
            }

            val segmenSource = if (effectiveScope == BerandaScope.KELOLAAN && loggedInPN.isNotBlank()) {
                matchMantri(dailyCustomers)
                    .ifEmpty { matchMantri(akhirBulanCustomers) }
                    .ifEmpty { kelolaanCustomers }
            } else {
                dailyCustomers
                    .ifEmpty { akhirBulanCustomers }
                    .ifEmpty { monitoringCustomers }
            }

            val blnLaluKolekByKey = HashMap<String, String>(bulanLaluCustomers.size * 3)
            for (b in bulanLaluCustomers) {
                val bk = b.kolek.trim()
                if (bk.isBlank()) continue
                val rawRek = b.noRekening.trim()
                val cleanRek = rawRek.filter { it.isDigit() }
                val noZeroRek = cleanRek.trimStart('0')
                val fmt15 = com.example.data.network.SpreadsheetService.formatRekening15(rawRek)
                val rawCif = b.cif.trim().uppercase()
                val normCif = normalizeBerandaCif(b.cif)
                if (rawRek.isNotBlank()) blnLaluKolekByKey.putIfAbsent(rawRek, bk)
                if (cleanRek.isNotBlank()) blnLaluKolekByKey.putIfAbsent(cleanRek, bk)
                if (noZeroRek.isNotBlank()) blnLaluKolekByKey.putIfAbsent(noZeroRek, bk)
                if (fmt15.isNotBlank()) blnLaluKolekByKey.putIfAbsent(fmt15, bk)
                if (rawCif.isNotBlank()) blnLaluKolekByKey.putIfAbsent(rawCif, bk)
                if (normCif.isNotBlank()) {
                    blnLaluKolekByKey.putIfAbsent(normCif, bk)
                    blnLaluKolekByKey.putIfAbsent("CIF-$normCif", bk)
                }
            }

            val akhirBulanKolekByKey = HashMap<String, String>(akhirBulanCustomers.size * 4)
            for (a in akhirBulanCustomers) {
                val ak = a.kolek.trim()
                if (ak.isBlank()) continue
                val rawRek = a.noRekening.trim()
                val cleanRek = rawRek.filter { it.isDigit() }
                val noZeroRek = cleanRek.trimStart('0')
                val fmt15 = com.example.data.network.SpreadsheetService.formatRekening15(rawRek)
                val last15 = if (cleanRek.length >= 15) cleanRek.takeLast(15) else ""
                val rawCif = a.cif.trim().uppercase()
                val normCif = normalizeBerandaCif(a.cif)
                if (rawRek.isNotBlank()) akhirBulanKolekByKey.putIfAbsent(rawRek, ak)
                if (cleanRek.isNotBlank()) akhirBulanKolekByKey.putIfAbsent(cleanRek, ak)
                if (noZeroRek.isNotBlank()) akhirBulanKolekByKey.putIfAbsent(noZeroRek, ak)
                if (fmt15.isNotBlank()) akhirBulanKolekByKey.putIfAbsent(fmt15, ak)
                if (last15.isNotBlank()) akhirBulanKolekByKey.putIfAbsent(last15, ak)
                if (rawCif.isNotBlank()) akhirBulanKolekByKey.putIfAbsent(rawCif, ak)
                if (normCif.isNotBlank()) {
                    akhirBulanKolekByKey.putIfAbsent(normCif, ak)
                    akhirBulanKolekByKey.putIfAbsent("CIF-$normCif", ak)
                }
            }

            val hasDailySnapshot = dailyCustomers.isNotEmpty() || dailyDataMap.isNotEmpty()
            val hasAkhirBulanSnapshot = akhirBulanCustomers.isNotEmpty()

            val savingsMaxByNormCif = HashMap<String, Double>(di319Rows.size)
            for (row in di319Rows) {
                val norm = normalizeBerandaCif(row.cif)
                if (norm.isNotEmpty()) {
                    val prev = savingsMaxByNormCif[norm] ?: 0.0
                    if (row.saldo > prev) savingsMaxByNormCif[norm] = row.saldo
                }
            }

            val nowDate = LocalDate.now()
            val todayDayOfMonth = nowDate.dayOfMonth
            val refYmParsed = DateTenorUtils.parseYearMonthDay(periodDateDaily)
                ?: DateTenorUtils.parseYearMonthDay(periodDateAkhirBulan)
                ?: DateTenorUtils.parseYearMonthDay(periodDateBulanLalu)
            val refYear = refYmParsed?.first ?: nowDate.year
            val refMonth = refYmParsed?.second ?: nowDate.monthValue

            val resolvedCustomers = ArrayList<CustomerEntity>(segmenSource.size)
            val segmenBuckets = HashMap<String, Pair<Double, Int>>()

            var tusimOs = 0.0
            var tusimCount = 0
            val tusimList = mutableListOf<BerandaAlertCustomerItem>()

            var tucilOs = 0.0
            var tucilCount = 0
            val tucilList = mutableListOf<BerandaAlertCustomerItem>()

            var tg6Os = 0.0
            var tg6Count = 0
            val tg6List = mutableListOf<BerandaAlertCustomerItem>()

            var newSmlOs = 0.0
            var newSmlCount = 0
            val newSmlList = mutableListOf<BerandaAlertCustomerItem>()

            var newNplOs = 0.0
            var newNplCount = 0
            val newNplList = mutableListOf<BerandaAlertCustomerItem>()

            val activeLoanKeys = HashSet<String>(segmenSource.size * 6)
            val savingsSaldoByKey = HashMap<String, Double>(segmenSource.size * 4)
            val kolekTransitionByKey = HashMap<String, String>(64)
            val pipelineActiveCandidates = mutableListOf<BerandaPipelineCandidate>()

            fun registerActiveLoanKeys(c: CustomerEntity) {
                if (c.osPinjaman <= 0.0 || c.flag.trim().equals("LUNAS", ignoreCase = true)) return
                val rawR = c.noRekening.trim()
                val digR = rawR.filter { it.isDigit() }
                val noZ = digR.trimStart('0')
                val f15 = com.example.data.network.SpreadsheetService.formatRekening15(rawR)
                val l15 = if (digR.length >= 15) digR.takeLast(15) else ""
                if (rawR.isNotBlank()) activeLoanKeys.add(rawR)
                if (digR.isNotBlank()) activeLoanKeys.add(digR)
                if (noZ.isNotBlank()) activeLoanKeys.add(noZ)
                if (f15.isNotBlank()) activeLoanKeys.add(f15)
                if (l15.isNotBlank()) activeLoanKeys.add(l15)
                val rCif = c.cif.trim().uppercase()
                val nCif = normalizeBerandaCif(c.cif)
                if (rCif.isNotBlank() && rCif != "CIF-382910" && nCif.length >= 4) {
                    activeLoanKeys.add(rCif)
                    activeLoanKeys.add(nCif)
                    activeLoanKeys.add("CIF-$nCif")
                }
            }

            val livePortfolioBase = when {
                dailyCustomers.isNotEmpty() -> dailyCustomers
                akhirBulanCustomers.isNotEmpty() -> akhirBulanCustomers
                else -> monitoringCustomers
            }
            for (liveCust in livePortfolioBase) {
                registerActiveLoanKeys(liveCust)
            }

            val seenNotifKeys = HashSet<String>()
            val notifResult = mutableListOf<BerandaNotificationCustomerItem>()

            for (cust in segmenSource) {
                val rawRek = cust.noRekening.trim()
                val cleanRek = rawRek.replace("-", "").replace(".", "").trim()
                val mainCust = mainByRek[rawRek]
                    ?: mainByRek[cleanRek]
                    ?: (if (cust.cif.isNotBlank()) mainByCif[cust.cif.trim().uppercase()] else null)

                val dailyCust = resolveBerandaDailyCustomer(cust, dailyDataMap)
                val baseCust = if (dailyCust != null) {
                    cust.copy(
                        cif = cust.cif.ifBlank { dailyCust.cif },
                        kolek = dailyCust.kolek.ifBlank { cust.kolek },
                        osPinjaman = dailyCust.osPinjaman,
                        totalTunggakan = dailyCust.totalTunggakan,
                        tunggakanPokok = dailyCust.tunggakanPokok,
                        tunggakanBunga = dailyCust.tunggakanBunga,
                        pinalty = dailyCust.pinalty,
                        plafond = cust.plafond.takeIf { it > 0.0 } ?: dailyCust.plafond,
                        rate = cust.rate.takeIf { it > 0.0 } ?: dailyCust.rate,
                        tenor = cust.tenor.takeIf { it in 1..240 } ?: dailyCust.tenor,
                        flag = if ((cust.flag.isBlank() || cust.flag.equals("AKTIF", ignoreCase = true)) && dailyCust.flag.isNotBlank()) {
                            dailyCust.flag.trim()
                        } else {
                            cust.flag
                        },
                        umurTgk = dailyCust.umurTgk
                    )
                } else {
                    cust
                }
                val resolvedCust = if (mainCust != null) {
                    baseCust.copy(
                        cif = baseCust.cif.ifBlank { mainCust.cif },
                        pnMantri = baseCust.pnMantri.ifBlank { mainCust.pnMantri },
                        menuType = baseCust.menuType.ifBlank { mainCust.menuType },
                        alamat = baseCust.alamat.ifBlank { mainCust.alamat },
                        kolekBlnLalu = baseCust.kolekBlnLalu.ifBlank { mainCust.kolekBlnLalu },
                        tglReal = baseCust.tglReal.ifBlank { mainCust.tglReal },
                        tglLunas = baseCust.tglLunas.ifBlank { mainCust.tglLunas },
                        plafond = baseCust.plafond.takeIf { it > 0.0 } ?: mainCust.plafond,
                        rate = baseCust.rate.takeIf { it > 0.0 } ?: mainCust.rate,
                        tenor = baseCust.tenor.takeIf { it in 1..240 } ?: mainCust.tenor,
                        flag = baseCust.flag.ifBlank { mainCust.flag },
                        segmen = baseCust.segmen.ifBlank { mainCust.segmen },
                        extraColumns = baseCust.extraColumns.ifBlank { mainCust.extraColumns }
                    )
                } else {
                    baseCust
                }
                resolvedCustomers.add(resolvedCust)

                val segKey = resolvedCust.segmen.trim().uppercase().ifBlank { "LAINNYA" }
                val prevSeg = segmenBuckets[segKey]
                segmenBuckets[segKey] = if (prevSeg == null) {
                    resolvedCust.osPinjaman to 1
                } else {
                    (prevSeg.first + resolvedCust.osPinjaman) to (prevSeg.second + 1)
                }

                val currentTunggakan = resolvedCust.totalTunggakan
                val currentUmurTgk = resolvedCust.umurTgk
                val currentKolek = resolvedCust.kolek
                val currentOs = resolvedCust.osPinjaman
                val normCif = normalizeBerandaCif(resolvedCust.cif)
                val savingsSaldo = if (normCif.isNotBlank()) savingsMaxByNormCif[normCif] ?: 0.0 else 0.0
                val mantriLabel = cleanMantriNameOnly(resolvedCust.namaMantri).ifBlank { resolvedCust.namaMantri.trim() }

                val digitsRek = rawRek.filter { it.isDigit() }
                val noZeroRek = digitsRek.trimStart('0')
                val fmt15Rek = com.example.data.network.SpreadsheetService.formatRekening15(rawRek)
                val last15Rek = if (digitsRek.length >= 15) digitsRek.takeLast(15) else ""
                val rawCifUpper = resolvedCust.cif.trim().uppercase()

                fun putByCustomerKeys(targetMap: HashMap<String, String>, value: String) {
                    if (rawRek.isNotBlank()) targetMap[rawRek] = value
                    if (digitsRek.isNotBlank()) targetMap[digitsRek] = value
                    if (noZeroRek.isNotBlank()) targetMap[noZeroRek] = value
                    if (resolvedCust.cif.isNotBlank()) targetMap[resolvedCust.cif.trim()] = value
                    if (normCif.isNotBlank()) targetMap[normCif] = value
                    if (resolvedCust.namaNasabah.isNotBlank()) targetMap[resolvedCust.namaNasabah.trim()] = value
                }

                if (savingsSaldo > 0.0) {
                    if (rawRek.isNotBlank()) savingsSaldoByKey[rawRek] = savingsSaldo
                    if (digitsRek.isNotBlank()) savingsSaldoByKey[digitsRek] = savingsSaldo
                    if (noZeroRek.isNotBlank()) savingsSaldoByKey[noZeroRek] = savingsSaldo
                    if (resolvedCust.cif.isNotBlank()) savingsSaldoByKey[resolvedCust.cif.trim()] = savingsSaldo
                    if (normCif.isNotBlank()) savingsSaldoByKey[normCif] = savingsSaldo
                    if (resolvedCust.namaNasabah.isNotBlank()) savingsSaldoByKey[resolvedCust.namaNasabah.trim()] = savingsSaldo
                }

                val rawBlnLaluKolek = (blnLaluKolekByKey[rawRek]
                    ?: (if (digitsRek.isNotBlank()) blnLaluKolekByKey[digitsRek] else null)
                    ?: (if (noZeroRek.isNotBlank()) blnLaluKolekByKey[noZeroRek] else null)
                    ?: (if (fmt15Rek.isNotBlank()) blnLaluKolekByKey[fmt15Rek] else null)
                    ?: (if (rawCifUpper.isNotBlank()) blnLaluKolekByKey[rawCifUpper] else null)
                    ?: (if (normCif.isNotBlank()) blnLaluKolekByKey[normCif] ?: blnLaluKolekByKey["CIF-$normCif"] else null)
                    ?: resolvedCust.kolekBlnLalu.takeIf { it.isNotBlank() }
                    ?: mainCust?.kolekBlnLalu?.takeIf { it.isNotBlank() }
                    ?: priorMonthLw321KolekMap[rawRek]
                    ?: (if (digitsRek.isNotBlank()) priorMonthLw321KolekMap[digitsRek] else null)
                    ?: (if (noZeroRek.isNotBlank()) priorMonthLw321KolekMap[noZeroRek] else null)
                    ?: (if (fmt15Rek.isNotBlank()) priorMonthLw321KolekMap[fmt15Rek] else null)
                    ?: (if (rawCifUpper.isNotBlank()) priorMonthLw321KolekMap[rawCifUpper] else null)
                    ?: (if (normCif.isNotBlank()) priorMonthLw321KolekMap[normCif] ?: priorMonthLw321KolekMap["CIF-$normCif"] else null)
                    ?: "").trim()

                val rawAkhirBulanKolek = (akhirBulanKolekByKey[rawRek]
                    ?: (if (digitsRek.isNotBlank()) akhirBulanKolekByKey[digitsRek] else null)
                    ?: (if (noZeroRek.isNotBlank()) akhirBulanKolekByKey[noZeroRek] else null)
                    ?: (if (fmt15Rek.isNotBlank()) akhirBulanKolekByKey[fmt15Rek] else null)
                    ?: (if (last15Rek.isNotBlank()) akhirBulanKolekByKey[last15Rek] else null)
                    ?: (if (rawCifUpper.isNotBlank()) akhirBulanKolekByKey[rawCifUpper] else null)
                    ?: (if (normCif.isNotBlank()) akhirBulanKolekByKey[normCif] ?: akhirBulanKolekByKey["CIF-$normCif"] else null)
                    ?: "").trim()

                val dailyKolekForCompare = when {
                    dailyCust != null && dailyCust.kolek.isNotBlank() -> dailyCust.kolek.trim()
                    hasDailySnapshot -> currentKolek.trim()
                    else -> ""
                }

                val rawTglReal = resolvedCust.tglReal.ifBlank {
                    extractBerandaExtraField(resolvedCust.extraColumns, "Tgl Real::", "Tgl Realisasi::", "TGL_REAL::")
                }
                val rawTglLunas = resolvedCust.tglLunas.ifBlank {
                    extractBerandaExtraField(resolvedCust.extraColumns, "Tgl Lunas::", "Jatuh Tempo::", "Tgl JT::", "TGL_LUNAS::")
                }
                val elapsedMonths = DateTenorUtils.monthsElapsedSince(rawTglReal, nowDate)

                val collInfo = com.example.data.network.SpreadsheetService.findCollectionReportForCustomer(
                    collectionReportMap,
                    resolvedCust.noRekening
                )
                val rawActivityToday = collInfo?.activityToday.orEmpty()
                val hasActivityToday = com.example.data.network.SpreadsheetService.isMeaningfulActivityToday(rawActivityToday)
                val activityAmount = if (hasActivityToday) {
                    com.example.data.network.SpreadsheetService.parseNumericActivityToday(rawActivityToday)?.takeIf { it > 0.0 } ?: 0.0
                } else {
                    0.0
                }
                val isClosedByActivityToday = isTunggakanClosedByActivityToday(resolvedCust, activityAmount)
                val isNplClosed = isNplClosedByActivityToday(resolvedCust, activityAmount)

                fun buildAlertItem(): BerandaAlertCustomerItem = BerandaAlertCustomerItem(
                    namaNasabah = resolvedCust.namaNasabah.trim().ifBlank { "Tanpa Nama" },
                    noRekening = resolvedCust.noRekening.trim(),
                    kolek = currentKolek.trim().ifBlank { "-" },
                    kolekBulanLalu = rawBlnLaluKolek,
                    kolekAkhirBulan = rawAkhirBulanKolek,
                    osPinjaman = currentOs,
                    totalTunggakan = currentTunggakan,
                    saldoTabungan = savingsSaldo,
                    umurTunggakanHari = currentUmurTgk,
                    lamaPinjamanBulan = elapsedMonths,
                    namaMantri = mantriLabel,
                    segmen = resolvedCust.segmen.trim(),
                    customer = resolvedCust,
                    activityTodayAmount = activityAmount
                )

                if (currentTunggakan > 0.0) {
                    if (normCif.isNotBlank() && savingsSaldo > 25_001.0) {
                        tusimOs += currentOs
                        tusimCount++
                        tusimList.add(buildAlertItem())
                    }
                    if (currentTunggakan < 100_000.0 && !isClosedByActivityToday) {
                        tucilOs += currentOs
                        tucilCount++
                        tucilList.add(buildAlertItem())
                    }
                }

                val hasArrears = currentTunggakan > 0.0 ||
                    currentUmurTgk > 0 ||
                    isNonLancarBerandaKolek(currentKolek)
                if (hasArrears && elapsedMonths != null && elapsedMonths < 6 && !isClosedByActivityToday) {
                    tg6Os += currentOs
                    tg6Count++
                    tg6List.add(buildAlertItem())
                }

                val akhirKolekGroup = classifyBerandaKolekGroup(rawAkhirBulanKolek)
                val dailyKolekGroup = classifyBerandaKolekGroup(dailyKolekForCompare)
                if (akhirKolekGroup == "LANCAR" && dailyKolekGroup == "SML" && !isClosedByActivityToday) {
                    newSmlOs += currentOs
                    newSmlCount++
                    val transitionText = "${formatReadableBerandaKolek(rawAkhirBulanKolek, "Lancar")} --> ${formatReadableBerandaKolek(dailyKolekForCompare, "SML")}"
                    putByCustomerKeys(kolekTransitionByKey, transitionText)
                    newSmlList.add(
                        buildAlertItem().copy(
                            kolek = dailyKolekForCompare.ifBlank { currentKolek.trim().ifBlank { "SML" } }
                        )
                    )
                } else if (akhirKolekGroup == "SML" && dailyKolekGroup == "NPL" && !isNplClosed) {
                    newNplOs += currentOs
                    newNplCount++
                    val transitionText = "${formatReadableBerandaKolek(rawAkhirBulanKolek, "SML")} --> ${formatReadableBerandaKolek(dailyKolekForCompare, "Kurang Lancar")}"
                    putByCustomerKeys(kolekTransitionByKey, transitionText)
                    newNplList.add(
                        buildAlertItem().copy(
                            kolek = dailyKolekForCompare.ifBlank { currentKolek.trim().ifBlank { "NPL" } }
                        )
                    )
                }

                registerActiveLoanKeys(resolvedCust)

                // Collect already-eligible active pipeline candidates so 24-month history filtering stays tiny & fast
                val pipelineKolekStr = if (hasAkhirBulanSnapshot) rawAkhirBulanKolek else currentKolek
                if (currentOs > 0.0 && classifyBerandaKolekGroup(pipelineKolekStr) == "LANCAR") {
                    val isPumkSeg = segKey.contains("PUMK")
                    if (!isPumkSeg) {
                        val isKurSeg = segKey.contains("KUR") && !segKey.contains("KUPRA")
                        val effectiveTenor = DateTenorUtils.effectiveTenor(resolvedCust.tenor, rawTglReal, rawTglLunas)
                        val lunasParsed = DateTenorUtils.parseYearMonthDay(rawTglLunas)
                        val signedRemainingMonths = when {
                            lunasParsed != null -> (lunasParsed.first - nowDate.year) * 12 + (lunasParsed.second - nowDate.monthValue)
                            elapsedMonths != null && effectiveTenor != null -> effectiveTenor - elapsedMonths
                            else -> null
                        }
                        val willPayOffUnder6 = signedRemainingMonths != null && signedRemainingMonths in 0..5
                        val hasHalfTenor = elapsedMonths != null && effectiveTenor != null &&
                            effectiveTenor > 0 && (elapsedMonths * 2 >= effectiveTenor)
                        if (isEligiblePipelineActiveLoan(
                                isKurSeg = isKurSeg,
                                willPayOffUnder6 = willPayOffUnder6,
                                hasHalfTenor = hasHalfTenor,
                                signedRemainingMonths = signedRemainingMonths
                            )
                        ) {
                            pipelineActiveCandidates.add(
                                BerandaPipelineCandidate(
                                    customer = resolvedCust,
                                    rawRek = rawRek,
                                    digitsRek = digitsRek,
                                    noZeroRek = noZeroRek,
                                    fmt15Rek = fmt15Rek,
                                    last15Rek = last15Rek,
                                    rawCifUpper = rawCifUpper,
                                    normCif = normCif,
                                    rawBlnLaluKolek = rawBlnLaluKolek,
                                    rawAkhirBulanKolek = rawAkhirBulanKolek,
                                    rawTglReal = rawTglReal,
                                    rawTglLunas = rawTglLunas,
                                    isKurSeg = isKurSeg,
                                    pipelineKolekStr = pipelineKolekStr
                                )
                            )
                        }
                    }
                }

                // Notification evaluation (Jatuh Tempo & Activity Today only)
                val custKey = resolvedCust.noRekening.trim()
                    .ifBlank { resolvedCust.cif.trim().ifBlank { resolvedCust.namaNasabah.trim() } }
                if (seenNotifKeys.add(custKey)) {
                    val npdDay = resolvedCust.npd.trim().toIntOrNull()
                        ?: resolvedCust.tglLunas.trim().split('/', '-', '.').firstOrNull()?.toIntOrNull()
                    val isDueToday = npdDay == todayDayOfMonth

                    if (isDueToday || hasActivityToday) {
                        notifResult.add(
                            BerandaNotificationCustomerItem(
                                namaNasabah = resolvedCust.namaNasabah.trim().ifBlank { "Tanpa Nama" },
                                noRekening = resolvedCust.noRekening.trim(),
                                kolek = currentKolek.trim().ifBlank { "-" },
                                osPinjaman = currentOs,
                                totalTunggakan = currentTunggakan,
                                npd = resolvedCust.npd.trim().ifBlank { npdDay?.toString() ?: "" },
                                namaMantri = mantriLabel,
                                segmen = resolvedCust.segmen.trim(),
                                isJatuhTempo = isDueToday,
                                isActivityToday = hasActivityToday,
                                activityTodayAmount = activityAmount,
                                activityTodayRaw = rawActivityToday,
                                customer = resolvedCust
                            )
                        )
                    }
                }
            }

            val itemComparator = compareByDescending<BerandaAlertCustomerItem> { it.totalTunggakan }
                .thenByDescending { it.osPinjaman }
                .thenBy { it.namaNasabah.lowercase() }

            val sortedSegmen = segmenBuckets.entries
                .map { (name, pair) -> Triple(name, pair.first, pair.second) }
                .sortedByDescending { it.second }

            val sortedNotifications = notifResult.sortedWith(
                compareByDescending<BerandaNotificationCustomerItem> { it.isActivityToday && it.isJatuhTempo }
                    .thenByDescending { it.isActivityToday }
                    .thenByDescending { it.activityTodayAmount }
                    .thenByDescending { it.totalTunggakan }
                    .thenByDescending { it.osPinjaman }
                    .thenBy { it.namaNasabah.lowercase() }
            )

            BerandaCorePortfolioDerived(
                kelolaanSegmenSource = segmenSource,
                resolvedBerandaCustomers = resolvedCustomers,
                segmenKelolaanGroups = sortedSegmen,
                tusimData = BerandaAlertCategoryData(
                    summary = UnitSummaryData(os = tusimOs, debtors = tusimCount),
                    customers = tusimList.sortedWith(
                        compareByDescending<BerandaAlertCustomerItem> { it.saldoTabungan }
                            .thenByDescending { it.totalTunggakan }
                            .thenByDescending { it.osPinjaman }
                            .thenBy { it.namaNasabah.lowercase() }
                    )
                ),
                tucilData = BerandaAlertCategoryData(
                    summary = UnitSummaryData(os = tucilOs, debtors = tucilCount),
                    customers = tucilList.sortedWith(itemComparator)
                ),
                tunggakanUnder6Data = BerandaAlertCategoryData(
                    summary = UnitSummaryData(os = tg6Os, debtors = tg6Count),
                    customers = tg6List.sortedWith(itemComparator)
                ),
                newSmlData = BerandaAlertCategoryData(
                    summary = UnitSummaryData(os = newSmlOs, debtors = newSmlCount),
                    customers = newSmlList.sortedWith(itemComparator)
                ),
                newNplData = BerandaAlertCategoryData(
                    summary = UnitSummaryData(os = newNplOs, debtors = newNplCount),
                    customers = newNplList.sortedWith(itemComparator)
                ),
                savingsSaldoByKey = savingsSaldoByKey,
                kolekTransitionByKey = kolekTransitionByKey,
                notificationCustomers = sortedNotifications,
                mainByRek = mainByRek,
                mainByCif = mainByCif,
                activeLoanKeys = activeLoanKeys,
                pipelineActiveCandidates = pipelineActiveCandidates,
                refYear = refYear,
                refMonth = refMonth,
                nowDate = nowDate
            )
        }

        cachedCorePortfolioEntry = BerandaCorePortfolioCacheEntry(
            monitoring = monitoringCustomers,
            daily = dailyCustomers,
            akhir = akhirBulanCustomers,
            bulanLalu = bulanLaluCustomers,
            kelolaanCustomers = kelolaanCustomers,
            dailyDataMap = dailyDataMap,
            priorMonthLw321KolekMap = priorMonthLw321KolekMap,
            periodDateDaily = periodDateDaily,
            periodDateAkhirBulan = periodDateAkhirBulan,
            periodDateBulanLalu = periodDateBulanLalu,
            di319Rows = di319Rows,
            collectionReportMap = collectionReportMap,
            loggedInPN = loggedInPN,
            cleanPnDigits = cleanPnDigits,
            displayName = displayName,
            effectiveScope = effectiveScope,
            result = computed
        )
        value = computed
    }

    // 2. Pipeline Pinjaman computation (depends on corePortfolioDerived + 24-month history)
    val matchedPipelineCache = remember(
        corePortfolioDerived,
        monthlyKolekHistoryByMonth,
        monthlyCustomersByMonth,
        dailyCustomers,
        akhirBulanCustomers,
        bulanLaluCustomers,
        periodDateBulanLalu,
        loggedInPN,
        cleanPnDigits,
        displayName,
        effectiveScope
    ) {
        val cached = cachedPipelineEntry
        if (cached != null &&
            cached.coreResult === corePortfolioDerived &&
            cached.monthlyKolekHistoryByMonth === monthlyKolekHistoryByMonth &&
            cached.monthlyCustomersByMonth === monthlyCustomersByMonth &&
            cached.daily === dailyCustomers &&
            cached.akhir === akhirBulanCustomers &&
            cached.bulanLalu === bulanLaluCustomers &&
            cached.periodDateBulanLalu == periodDateBulanLalu &&
            cached.loggedInPN == loggedInPN &&
            cached.cleanPnDigits == cleanPnDigits &&
            cached.displayName == displayName &&
            cached.effectiveScope == effectiveScope
        ) {
            cached.result
        } else {
            null
        }
    }

    val pipelineDerived by produceState(
        initialValue = matchedPipelineCache ?: cachedPipelineEntry?.result ?: BerandaPipelineDerived(),
        corePortfolioDerived,
        monthlyKolekHistoryByMonth,
        monthlyCustomersByMonth,
        dailyCustomers,
        akhirBulanCustomers,
        bulanLaluCustomers,
        periodDateBulanLalu,
        loggedInPN,
        cleanPnDigits,
        displayName,
        effectiveScope
    ) {
        if (matchedPipelineCache != null) {
            value = matchedPipelineCache
            return@produceState
        }
        val computed = withContext(Dispatchers.Default) {
            val resolvedCustomers = corePortfolioDerived.resolvedBerandaCustomers
            val mainByRek = corePortfolioDerived.mainByRek
            val mainByCif = corePortfolioDerived.mainByCif
            val activeLoanKeys = corePortfolioDerived.activeLoanKeys
            val nowDate = corePortfolioDerived.nowDate
            val refYear = corePortfolioDerived.refYear.takeIf { it > 0 } ?: nowDate.year
            val refMonth = corePortfolioDerived.refMonth.takeIf { it > 0 } ?: nowDate.monthValue
            val refKey = if (refYear % 2 == 0) refMonth + 12 else refMonth
            val hasRefMonthSnapshot = !monthlyKolekHistoryByMonth[refKey].isNullOrEmpty() || !monthlyKolekHistoryByMonth[refMonth].isNullOrEmpty()

            var pipelineOs = 0.0
            var pipelineKurCount = 0
            var pipelineKupedesCount = 0
            var pipelineKupedesKuningCount = 0
            var pipelineLupusCount = 0
            val pipelineList = mutableListOf<CustomerEntity>()
            val pipelineLupusList = mutableListOf<CustomerEntity>()
            val pipelineKupedesKuningKeys = HashSet<String>()
            val pipelineLupusKeys = HashSet<String>()
            val pipelineLupusPaidLabelByKey = HashMap<String, String>()

            val offsetsRange12 = if (hasRefMonthSnapshot) -11..0 else -12..-1
            val offsetsRange6 = if (hasRefMonthSnapshot) -5..0 else -6..-1

            for (cand in corePortfolioDerived.pipelineActiveCandidates) {
                val resolvedCust = cand.customer
                val rawRek = cand.rawRek
                val digitsRek = cand.digitsRek
                val noZeroRek = cand.noZeroRek
                val fmt15Rek = cand.fmt15Rek
                val last15Rek = cand.last15Rek
                val rawCifUpper = cand.rawCifUpper
                val normCif = cand.normCif
                val prevKolekGroup = classifyBerandaKolekGroup(cand.rawBlnLaluKolek)
                val akhirKolekGroup = classifyBerandaKolekGroup(cand.rawAkhirBulanKolek)
                val realParsed = DateTenorUtils.parseYearMonthDay(cand.rawTglReal)
                val realTotalMonths = realParsed?.let { it.first * 12 + (it.second - 1) }

                fun lookupMonthKolek(offset: Int): String? {
                    val targetTotalMonths = refYear * 12 + (refMonth - 1) + offset
                    if (realTotalMonths != null && targetTotalMonths < realTotalMonths) {
                        return null
                    }
                    val targetYr = targetTotalMonths.floorDiv(12)
                    val targetMo = (targetTotalMonths % 12 + 12) % 12 + 1
                    val targetKey = if (targetYr % 2 == 0) targetMo + 12 else targetMo
                    val monthMap = monthlyKolekHistoryByMonth[targetKey]
                        ?: monthlyKolekHistoryByMonth[targetMo]
                        ?: return null
                    return monthMap[rawRek]
                        ?: (if (digitsRek.isNotBlank()) monthMap[digitsRek] else null)
                        ?: (if (noZeroRek.isNotBlank()) monthMap[noZeroRek] else null)
                        ?: (if (fmt15Rek.isNotBlank()) monthMap[fmt15Rek] else null)
                        ?: (if (last15Rek.isNotBlank()) monthMap[last15Rek] else null)
                        ?: (if (rawCifUpper.isNotBlank()) monthMap[rawCifUpper] else null)
                        ?: (if (normCif.isNotBlank()) monthMap[normCif] ?: monthMap["CIF-$normCif"] else null)
                }

                val pipelineCustItem = resolvedCust.copy(
                    kolek = cand.pipelineKolekStr.ifBlank { resolvedCust.kolek }
                )

                if (cand.isKurSeg) {
                    var historyAllLancar = prevKolekGroup.isBlank() || prevKolekGroup == "LANCAR"
                    if (historyAllLancar) {
                        for (offset in offsetsRange12) {
                            val foundHistKolek = lookupMonthKolek(offset)
                            if (!foundHistKolek.isNullOrBlank() && foundHistKolek.trim() != "-") {
                                if (classifyBerandaKolekGroup(foundHistKolek) != "LANCAR") {
                                    historyAllLancar = false
                                    break
                                }
                            }
                        }
                    }
                    if (historyAllLancar) {
                        pipelineOs += resolvedCust.osPinjaman
                        pipelineList.add(pipelineCustItem)
                        pipelineKurCount++
                    }
                } else {
                    var last6AllLancar = prevKolekGroup.isBlank() || prevKolekGroup == "LANCAR"
                    for (offset in offsetsRange6) {
                        val foundHistKolek = lookupMonthKolek(offset)
                        if (!foundHistKolek.isNullOrBlank() && foundHistKolek.trim() != "-") {
                            if (classifyBerandaKolekGroup(foundHistKolek) != "LANCAR") {
                                last6AllLancar = false
                                break
                            }
                        }
                    }
                    var everSmlIn12Months = prevKolekGroup == "SML" || akhirKolekGroup == "SML"
                    if (!everSmlIn12Months) {
                        for (offset in offsetsRange12) {
                            val foundHistKolek = lookupMonthKolek(offset)
                            if (!foundHistKolek.isNullOrBlank() && foundHistKolek.trim() != "-") {
                                if (classifyBerandaKolekGroup(foundHistKolek) == "SML") {
                                    everSmlIn12Months = true
                                    break
                                }
                            }
                        }
                    }

                    if (everSmlIn12Months) {
                        pipelineOs += resolvedCust.osPinjaman
                        pipelineList.add(pipelineCustItem)
                        pipelineKupedesKuningCount++
                        if (rawRek.isNotBlank()) pipelineKupedesKuningKeys.add(rawRek)
                        if (digitsRek.isNotBlank()) pipelineKupedesKuningKeys.add(digitsRek)
                        if (noZeroRek.isNotBlank()) pipelineKupedesKuningKeys.add(noZeroRek)
                        if (resolvedCust.cif.isNotBlank()) pipelineKupedesKuningKeys.add(resolvedCust.cif.trim())
                        if (normCif.isNotBlank()) pipelineKupedesKuningKeys.add(normCif)
                        if (resolvedCust.namaNasabah.isNotBlank()) pipelineKupedesKuningKeys.add(resolvedCust.namaNasabah.trim())
                    } else if (last6AllLancar) {
                        pipelineOs += resolvedCust.osPinjaman
                        pipelineList.add(pipelineCustItem)
                        pipelineKupedesCount++
                    }
                }
            }

            // Evaluate Lupus: nasabah sudah lunas dalam 6 bulan terakhir dengan posisi kolek Lancar
            val shortMonthLabelsLupus = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
            val refTotalMonthsIndex = refYear * 12 + (refMonth - 1)
            val seenLupusAcctKeys = HashSet<String>(256)
            val targetCleanName = cleanMantriNameOnly(displayName)

            fun matchMantriLocal(list: List<CustomerEntity>): List<CustomerEntity> {
                if (loggedInPN.isBlank()) return emptyList()
                val trimmedLoginPn = loggedInPN.trim()
                return list.filter { cust ->
                    val rawRek = cust.noRekening.trim()
                    val cleanRek = rawRek.replace("-", "").replace(".", "").trim()
                    val mainCust = mainByRek[rawRek]
                        ?: mainByRek[cleanRek]
                        ?: (if (cust.cif.isNotBlank()) mainByCif[cust.cif.trim().uppercase()] else null)

                    val custPnDigits = cust.pnMantri.filter { it.isDigit() }.trimStart('0')
                    val mainPnDigits = mainCust?.pnMantri?.filter { it.isDigit() }?.trimStart('0') ?: ""
                    val custMantriClean = cleanMantriNameOnly(cust.namaMantri)
                    val mainMantriClean = mainCust?.let { cleanMantriNameOnly(it.namaMantri) } ?: ""

                    (cleanPnDigits.isNotBlank() && (custPnDigits == cleanPnDigits || mainPnDigits == cleanPnDigits)) ||
                        cust.pnMantri.trim().equals(trimmedLoginPn, ignoreCase = true) ||
                        (mainCust != null && mainCust.pnMantri.trim().equals(trimmedLoginPn, ignoreCase = true)) ||
                        cust.namaMantri.contains(trimmedLoginPn, ignoreCase = true) ||
                        cust.namaMantri.contains(displayName, ignoreCase = true) ||
                        (targetCleanName.isNotBlank() && (
                            custMantriClean.equals(targetCleanName, ignoreCase = true) ||
                                mainMantriClean.equals(targetCleanName, ignoreCase = true)
                            ))
                }
            }

            fun shiftRefYm(deltaMonths: Int): Pair<Int, Int> {
                val tm = refTotalMonthsIndex + deltaMonths
                val y = tm.floorDiv(12)
                val m = (tm % 12 + 12) % 12 + 1
                return y to m
            }

            fun evaluateLupusSnapshot(
                rawSnapshot: List<CustomerEntity>,
                snapshotOffset: Int?,
                paidYrMoOverride: Pair<Int, Int>? = null
            ) {
                if (rawSnapshot.isEmpty()) return
                val scopedList = if (effectiveScope == BerandaScope.KELOLAAN && loggedInPN.isNotBlank()) {
                    matchMantriLocal(rawSnapshot)
                } else {
                    rawSnapshot
                }
                for (rawCand in scopedList) {
                    val cRek = rawCand.noRekening.trim()
                    val cDigits = cRek.filter { it.isDigit() }
                    val cNoZero = cDigits.trimStart('0')
                    val cFmt15 = com.example.data.network.SpreadsheetService.formatRekening15(cRek)
                    val cLast15 = if (cDigits.length >= 15) cDigits.takeLast(15) else ""
                    val cRawCifUpper = rawCand.cif.trim().uppercase()
                    val cNormCif = normalizeBerandaCif(rawCand.cif)
                    val hasValidCif = cRawCifUpper.isNotBlank() && cRawCifUpper != "CIF-382910" && cNormCif.length >= 4

                    val dedupId = cDigits.ifBlank {
                        cRek.ifBlank {
                            if (hasValidCif) cNormCif else rawCand.namaNasabah.trim().uppercase()
                        }
                    }
                    if (dedupId.isBlank() || !seenLupusAcctKeys.add(dedupId)) continue

                    val isStillActive = (cRek.isNotBlank() && cRek in activeLoanKeys) ||
                        (cDigits.isNotBlank() && cDigits in activeLoanKeys) ||
                        (cNoZero.isNotBlank() && cNoZero in activeLoanKeys) ||
                        (cFmt15.isNotBlank() && cFmt15 in activeLoanKeys) ||
                        (cLast15.isNotBlank() && cLast15 in activeLoanKeys) ||
                        (hasValidCif && (cRawCifUpper in activeLoanKeys || cNormCif in activeLoanKeys || "CIF-$cNormCif" in activeLoanKeys))
                    if (isStillActive) continue

                    val candSegUpper = rawCand.segmen.trim().uppercase()
                    if (candSegUpper.contains("PUMK") || rawCand.menuType.equals("EKSTRAKOMP", ignoreCase = true)) {
                        continue
                    }

                    val candKeyForHist = snapshotOffset?.let { off ->
                        val (sYr, sMo) = shiftRefYm(off)
                        if (sYr % 2 == 0) sMo + 12 else sMo
                    }
                    val histKolek = candKeyForHist?.let { key ->
                        val hMap = monthlyKolekHistoryByMonth[key]
                        if (hMap != null) {
                            hMap[cRek]
                                ?: (if (cDigits.isNotBlank()) hMap[cDigits] else null)
                                ?: (if (cNoZero.isNotBlank()) hMap[cNoZero] else null)
                                ?: (if (cFmt15.isNotBlank()) hMap[cFmt15] else null)
                                ?: (if (hasValidCif) hMap[cRawCifUpper] ?: hMap[cNormCif] ?: hMap["CIF-$cNormCif"] else null)
                        } else null
                    }
                    val effectiveLastKolek = rawCand.kolek.trim().ifBlank { histKolek.orEmpty().trim() }
                    if (classifyBerandaKolekGroup(effectiveLastKolek) != "LANCAR") continue

                    val (paidYr, paidMo) = when {
                        paidYrMoOverride != null -> paidYrMoOverride
                        snapshotOffset != null -> shiftRefYm(snapshotOffset + 1)
                        else -> refYear to refMonth
                    }
                    val paidTotalIdx = paidYr * 12 + (paidMo - 1)
                    if (paidTotalIdx < refTotalMonthsIndex - 6 || paidTotalIdx > refTotalMonthsIndex) continue

                    val mainMatch = mainByRek[cRek]
                        ?: (if (cDigits.isNotBlank()) mainByRek[cDigits] else null)
                        ?: (if (hasValidCif) mainByCif[cRawCifUpper] else null)

                    val mergedCust = (if (mainMatch != null) {
                        rawCand.copy(
                            cif = rawCand.cif.ifBlank { mainMatch.cif },
                            pnMantri = rawCand.pnMantri.ifBlank { mainMatch.pnMantri },
                            alamat = rawCand.alamat.ifBlank { mainMatch.alamat },
                            tglReal = rawCand.tglReal.ifBlank { mainMatch.tglReal },
                            tglLunas = rawCand.tglLunas.ifBlank { mainMatch.tglLunas },
                            tenor = rawCand.tenor.takeIf { it > 0 } ?: mainMatch.tenor,
                            segmen = rawCand.segmen.ifBlank { mainMatch.segmen },
                            extraColumns = rawCand.extraColumns.ifBlank { mainMatch.extraColumns }
                        )
                    } else {
                        rawCand
                    }).copy(
                        osPinjaman = 0.0,
                        tunggakanPokok = 0.0,
                        tunggakanBunga = 0.0,
                        totalTunggakan = 0.0,
                        umurTgk = 0,
                        flag = "LUNAS",
                        kolek = effectiveLastKolek.ifBlank { "Lancar" }
                    )

                    val paidLabel = if (paidYr == refYear && paidMo == refMonth) {
                        "Lunas Bln Ini"
                    } else {
                        "Lunas ${shortMonthLabelsLupus[(paidMo - 1).coerceIn(0, 11)]} $paidYr"
                    }

                    pipelineLupusList.add(mergedCust)
                    pipelineLupusCount++
                    if (cRek.isNotBlank()) {
                        pipelineLupusKeys.add(cRek)
                        pipelineLupusPaidLabelByKey[cRek] = paidLabel
                    }
                    if (cDigits.isNotBlank()) {
                        pipelineLupusKeys.add(cDigits)
                        pipelineLupusPaidLabelByKey[cDigits] = paidLabel
                    }
                    if (cNoZero.isNotBlank()) {
                        pipelineLupusKeys.add(cNoZero)
                        pipelineLupusPaidLabelByKey[cNoZero] = paidLabel
                    }
                    if (cFmt15.isNotBlank()) {
                        pipelineLupusKeys.add(cFmt15)
                        pipelineLupusPaidLabelByKey[cFmt15] = paidLabel
                    }
                    if (hasValidCif) {
                        pipelineLupusKeys.add(cRawCifUpper)
                        pipelineLupusKeys.add(cNormCif)
                        pipelineLupusPaidLabelByKey[cRawCifUpper] = paidLabel
                        pipelineLupusPaidLabelByKey[cNormCif] = paidLabel
                    } else if (cRek.isBlank() && mergedCust.namaNasabah.isNotBlank()) {
                        val nm = mergedCust.namaNasabah.trim()
                        pipelineLupusKeys.add(nm)
                        pipelineLupusPaidLabelByKey[nm] = paidLabel
                    }
                }
            }

            // 1. Explicit paid-off rows in current source with tglLunas within last 6 months & Kolek Lancar
            val explicitPaidScopeList = resolvedCustomers.filter { rc ->
                val isMarkedPaid = rc.flag.trim().equals("LUNAS", ignoreCase = true) || rc.osPinjaman <= 0.0
                if (!isMarkedPaid) return@filter false
                val jtParsed = DateTenorUtils.parseYearMonthDay(rc.tglLunas) ?: return@filter false
                val jtMonthsIdx = jtParsed.first * 12 + (jtParsed.second - 1)
                jtMonthsIdx in (refTotalMonthsIndex - 6)..refTotalMonthsIndex
            }
            for (paidRow in explicitPaidScopeList) {
                val jtParsed = DateTenorUtils.parseYearMonthDay(paidRow.tglLunas)
                val yrMo = jtParsed?.let { it.first to it.second } ?: (refYear to refMonth)
                evaluateLupusSnapshot(listOf(paidRow), snapshotOffset = null, paidYrMoOverride = yrMo)
            }

            // 2. Borrowers present in Akhir Bulan who paid off by Daily
            if (dailyCustomers.isNotEmpty() && akhirBulanCustomers.isNotEmpty()) {
                evaluateLupusSnapshot(akhirBulanCustomers, snapshotOffset = 0, paidYrMoOverride = refYear to refMonth)
            }

            // 3. Borrowers present in Bulan Lalu who paid off afterward
            if (bulanLaluCustomers.isNotEmpty()) {
                val blnParsed = DateTenorUtils.parseYearMonthDay(periodDateBulanLalu)
                val paidAfterBln = if (blnParsed != null) {
                    val tm = blnParsed.first * 12 + (blnParsed.second - 1) + 1
                    tm.floorDiv(12) to ((tm % 12 + 12) % 12 + 1)
                } else {
                    refYear to refMonth
                }
                evaluateLupusSnapshot(bulanLaluCustomers, snapshotOffset = -1, paidYrMoOverride = paidAfterBln)
            }

            // 4. Borrowers across the last 6 months of LW321 All (24-month year-aware lookup)
            val hasEvenYearCustomerKeys = monthlyCustomersByMonth.keys.any { it > 12 }
            for (offset in -1 downTo -7) {
                val (snapYr, snapMo) = shiftRefYm(offset)
                val targetKey = if (snapYr % 2 == 0) snapMo + 12 else snapMo
                val snapList = monthlyCustomersByMonth[targetKey]
                    ?: (if (targetKey > 12 && !hasEvenYearCustomerKeys) monthlyCustomersByMonth[snapMo] else null)
                if (!snapList.isNullOrEmpty()) {
                    evaluateLupusSnapshot(snapList, snapshotOffset = offset)
                }
            }

            val sortedActivePipeline = pipelineList.sortedWith(
                compareBy<CustomerEntity> {
                    DateTenorUtils.monthsRemainingUntil(it.tglLunas, nowDate) ?: Int.MAX_VALUE
                }.thenByDescending { it.osPinjaman }
            )
            val sortedLupusPipeline = pipelineLupusList.sortedWith(
                compareByDescending<CustomerEntity> { it.plafond }
                    .thenBy { it.namaNasabah.trim().lowercase() }
            )
            val combinedPipelineList = sortedActivePipeline + sortedLupusPipeline

            BerandaPipelineDerived(
                pipelineCustomers = combinedPipelineList,
                pipelineSummary = UnitSummaryData(os = pipelineOs, debtors = combinedPipelineList.size),
                pipelineKurCount = pipelineKurCount,
                pipelineKupedesCount = pipelineKupedesCount,
                pipelineKupedesKuningCount = pipelineKupedesKuningCount,
                pipelineLupusCount = pipelineLupusCount,
                pipelineKupedesKuningKeys = pipelineKupedesKuningKeys,
                pipelineLupusKeys = pipelineLupusKeys,
                pipelineLupusPaidLabelByKey = pipelineLupusPaidLabelByKey
            )
        }

        cachedPipelineEntry = BerandaPipelineCacheEntry(
            coreResult = corePortfolioDerived,
            monthlyKolekHistoryByMonth = monthlyKolekHistoryByMonth,
            monthlyCustomersByMonth = monthlyCustomersByMonth,
            daily = dailyCustomers,
            akhir = akhirBulanCustomers,
            bulanLalu = bulanLaluCustomers,
            periodDateBulanLalu = periodDateBulanLalu,
            loggedInPN = loggedInPN,
            cleanPnDigits = cleanPnDigits,
            displayName = displayName,
            effectiveScope = effectiveScope,
            result = computed
        )
        value = computed
    }

    val scopeCacheKey = if (effectiveScope == BerandaScope.KELOLAAN && cleanPnDigits.isNotBlank()) {
        "KELOLAAN_$cleanPnDigits"
    } else {
        "UNIT"
    }
    val quickFallback = berandaQuickSnapshots[scopeCacheKey]
    val hasCorePortfolio = corePortfolioDerived.resolvedBerandaCustomers.isNotEmpty()
    val hasPipelinePortfolio = hasCorePortfolio || pipelineDerived.pipelineCustomers.isNotEmpty()

    val resolvedBerandaCustomers = corePortfolioDerived.resolvedBerandaCustomers
    val segmenKelolaanGroups = if (hasCorePortfolio || quickFallback == null) {
        corePortfolioDerived.segmenKelolaanGroups
    } else {
        quickFallback.segmenGroups
    }
    val tusimData = corePortfolioDerived.tusimData
    val tucilData = corePortfolioDerived.tucilData
    val tunggakanUnder6Data = corePortfolioDerived.tunggakanUnder6Data
    val newSmlData = corePortfolioDerived.newSmlData
    val newNplData = corePortfolioDerived.newNplData
    val pipelineCustomers = pipelineDerived.pipelineCustomers
    val pipelineSummary = if (hasPipelinePortfolio || quickFallback == null) {
        pipelineDerived.pipelineSummary
    } else {
        quickFallback.pipelineSummary
    }
    val pipelineKurCount = if (hasPipelinePortfolio || quickFallback == null) pipelineDerived.pipelineKurCount else quickFallback.pipelineKurCount
    val pipelineKupedesCount = if (hasPipelinePortfolio || quickFallback == null) pipelineDerived.pipelineKupedesCount else quickFallback.pipelineKupedesCount
    val pipelineKupedesKuningCount = if (hasPipelinePortfolio || quickFallback == null) pipelineDerived.pipelineKupedesKuningCount else quickFallback.pipelineKupedesKuningCount
    val pipelineLupusCount = if (hasPipelinePortfolio || quickFallback == null) pipelineDerived.pipelineLupusCount else quickFallback.pipelineLupusCount
    val pipelineKupedesKuningKeys = pipelineDerived.pipelineKupedesKuningKeys
    val pipelineLupusKeys = pipelineDerived.pipelineLupusKeys
    val pipelineLupusPaidLabelByKey = pipelineDerived.pipelineLupusPaidLabelByKey
    val savingsSaldoByKey = corePortfolioDerived.savingsSaldoByKey
    val kolekTransitionByKey = corePortfolioDerived.kolekTransitionByKey
    val tusimSummary = if (hasCorePortfolio || quickFallback == null) tusimData.summary else quickFallback.tusimSummary
    val tucilSummary = if (hasCorePortfolio || quickFallback == null) tucilData.summary else quickFallback.tucilSummary
    val tunggakanUnder6Summary = if (hasCorePortfolio || quickFallback == null) tunggakanUnder6Data.summary else quickFallback.tunggakanUnder6Summary
    val newSmlSummary = if (hasCorePortfolio || quickFallback == null) newSmlData.summary else quickFallback.newSmlSummary
    val newNplSummary = if (hasCorePortfolio || quickFallback == null) newNplData.summary else quickFallback.newNplSummary
    val notificationCustomers = corePortfolioDerived.notificationCustomers

    val baseNotifCount = if (hasCorePortfolio || quickFallback == null) {
        notificationCustomers.size
    } else {
        quickFallback.notificationCount
    }
    val bellBadgeCount = baseNotifCount +
        (if (hasUpdateAvailable) 1 else 0) +
        (if (isShowingCachedOfflineData) 1 else 0)

    LaunchedEffect(
        scopeCacheKey,
        corePortfolioDerived,
        pipelineDerived
    ) {
        if (corePortfolioDerived.resolvedBerandaCustomers.isNotEmpty()) {
            viewModel.saveBerandaQuickSnapshot(
                LocalSummaryCache.BerandaQuickSnapshot(
                    scopeKey = scopeCacheKey,
                    segmenGroups = corePortfolioDerived.segmenKelolaanGroups,
                    tusimSummary = corePortfolioDerived.tusimData.summary,
                    tucilSummary = corePortfolioDerived.tucilData.summary,
                    tunggakanUnder6Summary = corePortfolioDerived.tunggakanUnder6Data.summary,
                    newSmlSummary = corePortfolioDerived.newSmlData.summary,
                    newNplSummary = corePortfolioDerived.newNplData.summary,
                    pipelineSummary = pipelineDerived.pipelineSummary,
                    pipelineKurCount = pipelineDerived.pipelineKurCount,
                    pipelineKupedesCount = pipelineDerived.pipelineKupedesCount,
                    pipelineKupedesKuningCount = pipelineDerived.pipelineKupedesKuningCount,
                    pipelineLupusCount = pipelineDerived.pipelineLupusCount,
                    notificationCount = corePortfolioDerived.notificationCustomers.size
                )
            )
        }
    }

    val bgBitmap by produceState<ImageBitmap?>(initialValue = cachedBerandaBgBitmap, context) {
        if (value != null) return@produceState
        val loaded = withContext(Dispatchers.IO) {
            val resId = context.resources.getIdentifier("bg_beranda", "drawable", context.packageName)
            if (resId != 0) {
                runCatching {
                    BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
                }.getOrNull()
            } else {
                null
            }
        }
        if (loaded != null) {
            cachedBerandaBgBitmap = loaded
            value = loaded
        }
    }

    val isHeroScrolled by remember { derivedStateOf { scrollState.value > 4 } }
    val chartPagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    LaunchedEffect(chartPagerState.currentPage) {
        activeChartTab = if (chartPagerState.currentPage == 0) {
            BerandaChartTab.REALISASI
        } else {
            BerandaChartTab.TREND_HEALTH
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Upper dark-blue backing matching Pipeline popup gradient so overscroll never flashes white
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarTopPadding + 100.dp)
                .background(Color(0xFF003B73))
        )

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Pinned Compact Blue Gradient Header (matching Pipeline popup colors)
            Surface(
                color = Color.Transparent,
                shadowElevation = if (isHeroScrolled) 4.dp else 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF003B73), Color(0xFF004788))
                            )
                        )
                        .padding(top = statusBarTopPadding + 6.dp, bottom = 6.dp)
                        .padding(start = 18.dp, end = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = loggedInPN.isBlank(), onClick = onOpenLogin),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Selamat Datang,",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.88f),
                                lineHeight = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displayName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 22.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                IconButton(
                                    onClick = { showNotificationsDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("beranda_notification_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Notifications,
                                        contentDescription = "Notifikasi",
                                        tint = Color.White,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                                if (bellBadgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp, end = 6.dp)
                                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                            .background(Color(0xFFEF4444), CircleShape)
                                            .border(1.5.dp, Color(0xFF005FAF), CircleShape)
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (bellBadgeCount > 99) "99+" else bellBadgeCount.toString(),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onOpenGlobalSearch,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("beranda_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Cari Nasabah",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Sync progress indicator pinned right below the header
            if (isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = Color(0xFF38BDF8),
                    trackColor = Color(0xFF004788)
                )
            }

            // 2. Pinned Rounded-bottom vertical blue gradient Chart Section (matching Pipeline popup header)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF004788), Color(0xFF005FAF))
                            ),
                            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                        )
                        .testTag(
                            if (chartPagerState.currentPage == 0) "beranda_portfolio_chart_card"
                            else "beranda_health_line_chart_card"
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 0.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Compact Chart Title Row with swipe dots, Kelolaan/Unit toggle & Detail action
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                val isRealisasiPage = chartPagerState.currentPage == 0
                                Icon(
                                    imageVector = if (isRealisasiPage) {
                                        Icons.Default.BarChart
                                    } else {
                                        Icons.AutoMirrored.Filled.ShowChart
                                    },
                                    contentDescription = null,
                                    tint = if (isRealisasiPage) Color(0xFFBAE6FD) else Color(0xFFFDE68A),
                                    modifier = Modifier.size(15.dp)
                                )
                                AnimatedContent(
                                    targetState = isRealisasiPage,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                                    },
                                    label = "hero_chart_title"
                                ) { showReal ->
                                    Text(
                                        text = if (showReal) "Realisasi & Netdisburse" else "Rasio SML & NPL",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Compact inline swipe dots
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .testTag("chart_pager_dots"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(2) { dotIndex ->
                                    val isSelected = chartPagerState.currentPage == dotIndex
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (isSelected) 14.dp else 5.dp,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "chart_pager_dot_width"
                                    )
                                    if (dotIndex > 0) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .height(5.dp)
                                            .width(dotWidth)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (isSelected) Color.White else Color.White.copy(alpha = 0.36f)
                                            )
                                    )
                                }
                            }

                            if (loggedInPN.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.20f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            berandaScope = if (berandaScope == BerandaScope.KELOLAAN) {
                                                BerandaScope.UNIT
                                            } else {
                                                BerandaScope.KELOLAAN
                                            }
                                            selectedChartMonthIndex = -1
                                            selectedTrendMonthIndex = -1
                                        }
                                        .testTag("beranda_scope_toggle")
                                ) {
                                    Text(
                                        text = effectiveScope.label,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Box {
                                val reportYearShort = (reportChartYear % 100).toString().padStart(2, '0')
                                val rangeLabel = if (chartRangeMode == BerandaChartRangeMode.REPORT_YEAR) {
                                    "Thn '$reportYearShort"
                                } else {
                                    "12 Bln"
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.20f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { showChartRangeMenu = true }
                                        .testTag("beranda_chart_range_selector")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(start = 7.dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
                                    ) {
                                        Text(
                                            text = rangeLabel,
                                            fontSize = 9.2.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Pilih rentang waktu grafik",
                                            tint = Color.White.copy(alpha = 0.90f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showChartRangeMenu,
                                    onDismissRequest = { showChartRangeMenu = false },
                                    containerColor = Color.White
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Tahun Laporan $reportChartYear",
                                                fontSize = 12.5.sp,
                                                fontWeight = if (chartRangeMode == BerandaChartRangeMode.REPORT_YEAR) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = if (chartRangeMode == BerandaChartRangeMode.REPORT_YEAR) {
                                                    Color(0xFF005FAF)
                                                } else {
                                                    Color(0xFF1E293B)
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (chartRangeMode == BerandaChartRangeMode.REPORT_YEAR) {
                                                    Color(0xFF005FAF)
                                                } else {
                                                    Color.Transparent
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        onClick = {
                                            chartRangeMode = BerandaChartRangeMode.REPORT_YEAR
                                            selectedChartMonthIndex = -1
                                            selectedTrendMonthIndex = -1
                                            showChartRangeMenu = false
                                        },
                                        modifier = Modifier.testTag("chart_range_report_year")
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "12 Bulan Terakhir",
                                                fontSize = 12.5.sp,
                                                fontWeight = if (chartRangeMode == BerandaChartRangeMode.LAST_12_MONTHS) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = if (chartRangeMode == BerandaChartRangeMode.LAST_12_MONTHS) {
                                                    Color(0xFF005FAF)
                                                } else {
                                                    Color(0xFF1E293B)
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (chartRangeMode == BerandaChartRangeMode.LAST_12_MONTHS) {
                                                    Color(0xFF005FAF)
                                                } else {
                                                    Color.Transparent
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        onClick = {
                                            chartRangeMode = BerandaChartRangeMode.LAST_12_MONTHS
                                            selectedChartMonthIndex = -1
                                            selectedTrendMonthIndex = -1
                                            showChartRangeMenu = false
                                        },
                                        modifier = Modifier.testTag("chart_range_last_12_months")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (chartPagerState.currentPage == 0) {
                                            val activeDateRaw = periodDateDaily
                                                .ifBlank { periodDateAkhirBulan.ifBlank { periodDateBulanLalu } }
                                            val parsedReportYm = DateTenorUtils.parseYearMonthDay(activeDateRaw)
                                            val initialYm = when {
                                                selectedChartMonthIndex in realisasiPoints.indices -> {
                                                    val pt = realisasiPoints[selectedChartMonthIndex]
                                                    pt.yearNumber * 100 + pt.monthNumber
                                                }
                                                parsedReportYm != null && dashboardMonthlyRealisasi.containsKey(parsedReportYm.first * 100 + parsedReportYm.second) -> {
                                                    parsedReportYm.first * 100 + parsedReportYm.second
                                                }
                                                else -> {
                                                    val lastPt = realisasiPoints.lastOrNull { it.hasData }
                                                    if (lastPt != null) lastPt.yearNumber * 100 + lastPt.monthNumber
                                                    else dashboardMonthlyRealisasi.keys.maxOrNull() ?: 0
                                                }
                                            }
                                            onOpenRealisasiDetail(
                                                BerandaRealisasiDetailRequest(
                                                    initialYearMonth = initialYm,
                                                    dashboardMonthlyRealisasi = dashboardMonthlyRealisasi,
                                                    mantriSummaryAkhirBulan = mantriSummaryAkhirBulan,
                                                    mantriSummaryDaily = mantriSummaryDaily,
                                                    summaryAkhirBulan = summaryAkhirBulan,
                                                    summaryDaily = summaryDaily,
                                                    kolekSummaryAkhirBulan = kolekSummaryAkhirBulan,
                                                    kolekSummaryDaily = kolekSummaryDaily,
                                                    periodDateAkhirBulan = periodDateAkhirBulan,
                                                    periodDateDaily = periodDateDaily
                                                )
                                            )
                                        } else {
                                            onOpenDashboard()
                                        }
                                    }
                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                                    .testTag("beranda_lihat_detail"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Detail",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Lihat Detail Dashboard",
                                    tint = Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        // Swipeable 2-page 12-month Chart Pager (shifted closer to left edge)
                        HorizontalPager(
                            state = chartPagerState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(start = 2.dp, end = 12.dp),
                            pageSpacing = 12.dp
                        ) { page ->
                            if (page == 0) {
                                RealisasiBarChartContent(
                                    points = realisasiPoints,
                                    selectedPeriodMonths = 12,
                                    selectedMonthIndex = selectedChartMonthIndex,
                                    onSelectMonthIndex = { idx ->
                                        selectedChartMonthIndex = if (selectedChartMonthIndex == idx) -1 else idx
                                    },
                                    onOpenMonthCustomers = { pt ->
                                        onOpenCustomerListPage(
                                            BerandaCustomerListPageRequest(
                                                filterType = BerandaListFilterType.REALISASI,
                                                filterValue = pt.fullLabel,
                                                scopeLabel = effectiveScope.label,
                                                customers = pt.customers
                                            )
                                        )
                                    },
                                    scopeLabel = effectiveScope.label,
                                    formatter = formatter,
                                    showSummaryTotals = false,
                                    compactMode = true
                                )
                            } else {
                                CompactHealthTrendHeroChart(
                                    points = kolekTrendPoints,
                                    selectedMonthIndex = selectedTrendMonthIndex,
                                    onSelectMonthIndex = { idx ->
                                        selectedTrendMonthIndex = if (selectedTrendMonthIndex == idx) -1 else idx
                                    },
                                    scopeLabel = effectiveScope.label,
                                    formatter = formatter
                                )
                            }
                        }

                        // Report-month info strip below chart (1 row per chart page)
                        val reportMonthPoint = remember(
                            realisasiPoints,
                            periodDateDaily,
                            periodDateAkhirBulan,
                            periodDateBulanLalu
                        ) {
                            val activeDateRaw = periodDateDaily
                                .ifBlank { periodDateAkhirBulan.ifBlank { periodDateBulanLalu } }
                            val parsedYm = DateTenorUtils.parseYearMonthDay(activeDateRaw)
                            val matched = if (parsedYm != null) {
                                realisasiPoints.firstOrNull {
                                    it.yearNumber == parsedYm.first && it.monthNumber == parsedYm.second
                                }
                            } else {
                                null
                            }
                            matched ?: realisasiPoints.lastOrNull { it.hasData }
                        }

                        val reportTrendPoint = remember(
                            kolekTrendPoints,
                            periodDateDaily,
                            periodDateAkhirBulan,
                            periodDateBulanLalu
                        ) {
                            val activeDateRaw = periodDateDaily
                                .ifBlank { periodDateAkhirBulan.ifBlank { periodDateBulanLalu } }
                            val parsedYm = DateTenorUtils.parseYearMonthDay(activeDateRaw)
                            val matched = if (parsedYm != null) {
                                kolekTrendPoints.firstOrNull {
                                    it.yearNumber == parsedYm.first && it.monthNumber == parsedYm.second
                                }
                            } else {
                                null
                            }
                            matched ?: kolekTrendPoints.lastOrNull { it.hasData }
                        }

                        val displayedRealisasiPoint = if (selectedChartMonthIndex in realisasiPoints.indices) {
                            realisasiPoints[selectedChartMonthIndex]
                        } else {
                            reportMonthPoint
                        }
                        val isRealisasiCustomSelected = selectedChartMonthIndex in realisasiPoints.indices &&
                            (reportMonthPoint == null ||
                                displayedRealisasiPoint?.yearNumber != reportMonthPoint.yearNumber ||
                                displayedRealisasiPoint.monthNumber != reportMonthPoint.monthNumber)

                        val displayedTrendPoint = if (selectedTrendMonthIndex in kolekTrendPoints.indices) {
                            kolekTrendPoints[selectedTrendMonthIndex]
                        } else {
                            reportTrendPoint
                        }
                        val isTrendCustomSelected = selectedTrendMonthIndex in kolekTrendPoints.indices &&
                            (reportTrendPoint == null ||
                                displayedTrendPoint?.yearNumber != reportTrendPoint.yearNumber ||
                                displayedTrendPoint.monthNumber != reportTrendPoint.monthNumber)

                        AnimatedContent(
                            targetState = chartPagerState.currentPage == 0,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                            },
                            label = "beranda_report_month_strip"
                        ) { showRealisasiInfo ->
                            if (showRealisasiInfo) {
                                displayedRealisasiPoint?.let { rpt ->
                                    val isNetNeg = rpt.netDisburs < -0.5
                                    val realText = formatFullIdr(rpt.realisasi, formatter)
                                    val netText = formatSignedFullIdr(rpt.netDisburs, formatter)
                                    val yrShort = (rpt.yearNumber % 100).toString().padStart(2, '0')
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = if (isRealisasiCustomSelected) 0.18f else 0.12f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            Color.White.copy(alpha = if (isRealisasiCustomSelected) 0.36f else 0.18f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, top = 6.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .then(
                                                if (rpt.hasData) {
                                                    Modifier.clickable {
                                                        onOpenCustomerListPage(
                                                            BerandaCustomerListPageRequest(
                                                                filterType = BerandaListFilterType.REALISASI,
                                                                filterValue = rpt.fullLabel,
                                                                scopeLabel = effectiveScope.label,
                                                                customers = rpt.customers
                                                            )
                                                        )
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .testTag("beranda_report_month_info")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${rpt.shortLabel} '$yrShort",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFE0F2FE),
                                                maxLines = 1
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(12.dp)
                                                    .background(Color.White.copy(alpha = 0.22f))
                                            )
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 5.dp, height = 7.dp)
                                                        .background(
                                                            Brush.verticalGradient(
                                                                listOf(Color(0xFFE0F2FE), Color(0xFF60A5FA))
                                                            ),
                                                            RoundedCornerShape(topStart = 1.5.dp, topEnd = 1.5.dp)
                                                        )
                                                )
                                                Text(
                                                    text = "Real",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color(0xFFBAE6FD),
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = realText,
                                                    fontSize = adaptiveOsFontSize(realText, maxSp = 10f, minSp = 7.6f),
                                                    letterSpacing = (-0.25).sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(12.dp)
                                                    .background(Color.White.copy(alpha = 0.22f))
                                            )
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .background(
                                                            if (isNetNeg) Color(0xFFFB7185) else Color(0xFF34D399),
                                                            CircleShape
                                                        )
                                                )
                                                Text(
                                                    text = "Net",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isNetNeg) Color(0xFFFECDD3) else Color(0xFFA7F3D0),
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = netText,
                                                    fontSize = adaptiveOsFontSize(netText, maxSp = 10f, minSp = 7.6f),
                                                    letterSpacing = (-0.25).sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isNetNeg) Color(0xFFFECDD3) else Color(0xFFA7F3D0),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                displayedTrendPoint?.let { tpt ->
                                    val smlPctText = "${String.format(Locale.US, "%.2f", tpt.smlPct)}%"
                                    val nplPctText = "${String.format(Locale.US, "%.2f", tpt.nplPct)}%"
                                    val smlOsText = formatFullIdr(tpt.smlOs, formatter)
                                    val nplOsText = formatFullIdr(tpt.nplOs, formatter)
                                    val yrShort = (tpt.yearNumber % 100).toString().padStart(2, '0')
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = if (isTrendCustomSelected) 0.18f else 0.12f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            Color.White.copy(alpha = if (isTrendCustomSelected) 0.36f else 0.18f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, top = 6.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(onClick = onOpenDashboard)
                                            .testTag("beranda_report_month_sml_npl_info")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${tpt.shortLabel} '$yrShort",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFE0F2FE),
                                                maxLines = 1
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(22.dp)
                                                    .background(Color.White.copy(alpha = 0.22f))
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(Color(0xFFFCD34D), CircleShape)
                                                    )
                                                    Text(
                                                        text = "SML",
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = Color(0xFFFDE68A),
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = if (tpt.hasData) smlPctText else "-",
                                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        maxLines = 1
                                                    )
                                                    if (tpt.hasData) {
                                                        Text(
                                                            text = "(${formatter.format(tpt.smlDeb)})",
                                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (tpt.hasData) {
                                                    Text(
                                                        text = smlOsText,
                                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                                        fontSize = adaptiveOsFontSize(smlOsText, maxSp = 9.2f, minSp = 7.4f),
                                                        letterSpacing = (-0.2).sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFFDE68A),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(start = 9.dp)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(22.dp)
                                                    .background(Color.White.copy(alpha = 0.22f))
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(Color(0xFFFB7185), CircleShape)
                                                    )
                                                    Text(
                                                        text = "NPL",
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = Color(0xFFFECDD3),
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = if (tpt.hasData) nplPctText else "-",
                                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        maxLines = 1
                                                    )
                                                    if (tpt.hasData) {
                                                        Text(
                                                            text = "(${formatter.format(tpt.nplDeb)})",
                                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (tpt.hasData) {
                                                    Text(
                                                        text = nplOsText,
                                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                                        fontSize = adaptiveOsFontSize(nplOsText, maxSp = 9.2f, minSp = 7.4f),
                                                        letterSpacing = (-0.2).sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFFECDD3),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(start = 9.dp)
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

            // 3. Scrollable Area below the pinned chart section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.background)
                    .clipToBounds()
                    .verticalScroll(scrollState)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Offline mini notice banner when applicable
                AnimatedVisibility(
                    visible = isShowingCachedOfflineData,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    ),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    Surface(
                        color = Color(0xFFEFF6FF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.refreshSpreadsheetData(force = true) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = "Offline",
                                tint = Color(0xFF1D4ED8),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mode offline • Menampilkan cache lokal Room",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1E3A8A),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Sinkron",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF005FAF)
                            )
                        }
                    }
                }

                // Main White Dashboard Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
            // ==================== ZONA 1: AKSI HARIAN (2 Kolom) ====================
            val hasKunjungan = loggedInPN.isNotBlank() && kunjunganKeys.isNotEmpty()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Aksi Harian",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF475569),
                    letterSpacing = 0.2.sp,
                    modifier = Modifier.padding(start = 2.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Rencana Kunjungan
                    val kunjAccent = if (hasKunjungan) Color(0xFFEA580C) else Color(0xFF64748B)
                    val kunjBg = if (hasKunjungan) Color(0xFFFFFBF7) else Color(0xFFF8FAFC)
                    val kunjBorder = if (hasKunjungan) Color(0xFFFED7AA) else Color(0xFFE2E8F0)
                    val kunjIconBg = if (hasKunjungan) Color(0xFFFFEDD5) else Color(0xFFF1F5F9)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 68.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .testTag("beranda_kunjungan_button")
                            .clickable(onClick = onOpenKunjungan),
                        shape = RoundedCornerShape(14.dp),
                        color = kunjBg,
                        shadowElevation = if (hasKunjungan) 1.5.dp else 0.dp,
                        border = BorderStroke(1.dp, kunjBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(kunjIconBg, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EventNote,
                                        contentDescription = "Rencana Kunjungan",
                                        tint = kunjAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Rencana Kunjungan",
                                    fontSize = 11.2.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasKunjungan) Color(0xFF7C2D12) else Color(0xFF334155),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (loggedInPN.isNotBlank()) {
                                    BerandaDebtorCountBadge(
                                        countText = formatter.format(kunjunganKeys.size),
                                        accentColor = if (hasKunjungan) Color(0xFFEA580C) else Color(0xFF94A3B8),
                                        contentDescription = "Total Nasabah Kunjungan",
                                        showCheckWhenZero = true,
                                        isZero = !hasKunjungan
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (loggedInPN.isBlank()) "Login PN dulu" else "Tgl $activeVisitDateStr",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasKunjungan) Color(0xFF9A3412) else Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Buka Rencana Kunjungan",
                                    tint = kunjAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Kelolaan Nasabah
                    val hasKelolaan = loggedInPN.isNotBlank() && kelolaanActiveSummary.debtors > 0
                    val kelAccent = if (hasKelolaan || loggedInPN.isBlank()) Color(0xFF005FAF) else Color(0xFF64748B)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 68.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .testTag("beranda_kelolaan_card")
                            .clickable(onClick = onOpenKelolaan),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 1.5.dp,
                        border = BorderStroke(1.dp, Color(0xFFDBEAFE))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = "Kelolaan Nasabah",
                                        tint = kelAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Kelolaan Nasabah",
                                    fontSize = 11.2.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (loggedInPN.isNotBlank()) {
                                    BerandaDebtorCountBadge(
                                        countText = formatter.format(kelolaanActiveSummary.debtors),
                                        accentColor = if (hasKelolaan) Color(0xFF005FAF) else Color(0xFF94A3B8),
                                        contentDescription = "Total Nasabah Kelolaan",
                                        showCheckWhenZero = true,
                                        isZero = !hasKelolaan
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val kelSub = if (loggedInPN.isBlank()) {
                                    "Login PN Mantri"
                                } else {
                                    formatFullIdr(kelolaanActiveSummary.os, formatter)
                                }
                                Text(
                                    text = kelSub,
                                    fontSize = if (loggedInPN.isBlank()) 10.sp else adaptiveOsFontSize(kelSub, maxSp = 10.8f, minSp = 8.8f),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (loggedInPN.isBlank()) Color(0xFF64748B) else Color(0xFF005FAF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Buka Kelolaan",
                                    tint = kelAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ==================== ZONA 2: PORTOFOLIO ====================
            val kualitasTotalDeb = (lancarDeb + smlDeb + nplDeb).takeIf { it > 0 } ?: activeScopeSummary.debtors
            val segmenTotalCount = segmenKelolaanGroups.size
            val segmenTotalDeb = remember(segmenKelolaanGroups) { segmenKelolaanGroups.sumOf { it.third } }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Portofolio",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF475569),
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        text = effectiveScope.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }

                // 2 Side-by-Side: Kualitas (with 3-color progress bar) & Segmen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 68.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showKualitasSheet = true }
                            .testTag("beranda_btn_kualitas"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 1.5.dp,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VerifiedUser,
                                            contentDescription = "Kualitas Kredit",
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = "Kualitas",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BerandaDebtorCountBadge(
                                    countText = formatter.format(kualitasTotalDeb),
                                    accentColor = if (kualitasTotalDeb > 0) Color(0xFF005FAF) else Color(0xFF94A3B8),
                                    contentDescription = "Total Data Kualitas",
                                    modifier = Modifier.testTag("beranda_badge_kualitas")
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Proportional 3-color health bar: Lancar / SML / NPL
                            val barTotal = (lancarOsPct + smlOsPct + nplOsPct).coerceAtLeast(0.0)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFE2E8F0)),
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                if (barTotal > 0.0) {
                                    if (lancarOsPct > 0.0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(lancarOsPct.toFloat().coerceAtLeast(0.01f))
                                                .fillMaxHeight()
                                                .background(Color(0xFF16A34A))
                                        )
                                    }
                                    if (smlOsPct > 0.0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(smlOsPct.toFloat().coerceAtLeast(0.01f))
                                                .fillMaxHeight()
                                                .background(Color(0xFFF59E0B))
                                        )
                                    }
                                    if (nplOsPct > 0.0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(nplOsPct.toFloat().coerceAtLeast(0.01f))
                                                .fillMaxHeight()
                                                .background(Color(0xFFDC2626))
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SML ${String.format(Locale.US, "%.1f", smlOsPct)}% • NPL ${String.format(Locale.US, "%.1f", nplOsPct)}%",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Lihat Kualitas",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 68.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showSegmenSheet = true }
                            .testTag("beranda_btn_segmen"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 1.5.dp,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Category,
                                            contentDescription = "Segmen Kelolaan",
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = "Segmen",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BerandaDebtorCountBadge(
                                    countText = formatter.format(segmenTotalDeb),
                                    accentColor = if (segmenTotalDeb > 0) Color(0xFF005FAF) else Color(0xFF94A3B8),
                                    contentDescription = "Total Data Segmen",
                                    modifier = Modifier.testTag("beranda_badge_segmen")
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Clean visual proportion hint for top 3 segments
                            val topSegSum = remember(segmenKelolaanGroups) {
                                segmenKelolaanGroups.sumOf { it.second }.coerceAtLeast(0.0)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFE2E8F0)),
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                if (topSegSum > 0.0) {
                                    val barPalette = listOf(Color(0xFF005FAF), Color(0xFF38BDF8), Color(0xFF93C5FD), Color(0xFFCBD5E1))
                                    segmenKelolaanGroups.take(4).forEachIndexed { idx, seg ->
                                        if (seg.second > 0.0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight((seg.second / topSegSum).toFloat().coerceAtLeast(0.02f))
                                                    .fillMaxHeight()
                                                    .background(barPalette.getOrElse(idx) { Color(0xFFCBD5E1) })
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatter.format(segmenTotalCount)} Segmen aktif",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Lihat Segmen",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // Pipeline Pinjaman (Compact growth accent + 4 mini-chips)
                val hasPipeline = pipelineSummary.debtors > 0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(13.dp))
                        .clickable {
                            onOpenCustomerListPage(
                                BerandaCustomerListPageRequest(
                                    filterType = BerandaListFilterType.PIPELINE,
                                    filterValue = "Pipeline Pinjaman",
                                    scopeLabel = effectiveScope.label,
                                    customers = pipelineCustomers,
                                    savingsSaldoByKey = savingsSaldoByKey,
                                    pipelineKupedesKuningKeys = pipelineKupedesKuningKeys,
                                    pipelineLupusKeys = pipelineLupusKeys,
                                    pipelineLupusPaidLabelByKey = pipelineLupusPaidLabelByKey
                                )
                            )
                        }
                        .testTag("beranda_btn_pipeline_pinjaman"),
                    shape = RoundedCornerShape(13.dp),
                    color = if (hasPipeline) Color(0xFFF3FBF7) else Color(0xFFF8FAFC),
                    shadowElevation = if (hasPipeline) 1.dp else 0.dp,
                    border = BorderStroke(1.dp, if (hasPipeline) Color(0xFFA7F3D0) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(if (hasPipeline) Color(0xFFD1FAE5) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = "Pipeline Pinjaman",
                                    tint = if (hasPipeline) Color(0xFF047857) else Color(0xFF64748B),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Pipeline Pinjaman",
                                    fontSize = 11.8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasPipeline) Color(0xFF0F172A) else Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatFullIdr(pipelineSummary.os, formatter),
                                    fontSize = 10.2.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (hasPipeline) Color(0xFF047857) else Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            BerandaDebtorCountBadge(
                                countText = formatter.format(pipelineSummary.debtors),
                                accentColor = if (hasPipeline) Color(0xFF047857) else Color(0xFF94A3B8),
                                contentDescription = "Total Debitur Pipeline Pinjaman",
                                iconSize = 9.dp,
                                fontSize = 9.5.sp,
                                horizontalPadding = 5.dp,
                                verticalPadding = 1.5.dp,
                                showCheckWhenZero = true,
                                isZero = !hasPipeline,
                                modifier = Modifier.testTag("beranda_badge_pipeline_pinjaman")
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Buka Pipeline Pinjaman",
                                tint = if (hasPipeline) Color(0xFF047857) else Color(0xFF94A3B8),
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            BerandaPipelineMiniChip(
                                label = "KUR",
                                countText = formatter.format(pipelineKurCount),
                                hasValue = pipelineKurCount > 0,
                                accentColor = Color(0xFF047857),
                                containerColor = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            BerandaPipelineMiniChip(
                                label = "Kupedes",
                                countText = formatter.format(pipelineKupedesCount),
                                hasValue = pipelineKupedesCount > 0,
                                accentColor = Color(0xFF047857),
                                containerColor = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            BerandaPipelineMiniChip(
                                label = "Kuning",
                                countText = formatter.format(pipelineKupedesKuningCount),
                                hasValue = pipelineKupedesKuningCount > 0,
                                accentColor = Color(0xFFB45309),
                                containerColor = if (pipelineKupedesKuningCount > 0) Color(0xFFFFFBEB) else Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            BerandaPipelineMiniChip(
                                label = "Lupus",
                                countText = formatter.format(pipelineLupusCount),
                                hasValue = pipelineLupusCount > 0,
                                accentColor = Color(0xFF005FAF),
                                containerColor = if (pipelineLupusCount > 0) Color(0xFFEFF6FF) else Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // ==================== ZONA 3: PANTAUAN TUNGGAKAN (Option A: 2 Prioritas + 2 + 1) ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("beranda_pantauan_khusus_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFBE123C),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Pantauan Tunggakan",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }
                    Text(
                        text = effectiveScope.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }

                // Baris 1: 2 Kartu Prioritas Utama — New NPL & New SML (lebih besar & menonjol)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BerandaPriorityAlertCard(
                        title = "New NPL",
                        osText = formatFullIdr(newNplSummary.os, formatter),
                        debText = formatter.format(newNplSummary.debtors),
                        hasDebtors = newNplSummary.debtors > 0,
                        accentColor = Color(0xFFBE123C),
                        containerColor = Color(0xFFFFF5F6),
                        borderColor = Color(0xFFFECDD3),
                        onClick = {
                            onOpenCustomerListPage(
                                BerandaCustomerListPageRequest(
                                    filterType = BerandaListFilterType.NEW_NPL,
                                    filterValue = "New NPL",
                                    scopeLabel = effectiveScope.label,
                                    customers = newNplData.customers.map { it.customer },
                                    savingsSaldoByKey = savingsSaldoByKey,
                                    kolekTransitionByKey = kolekTransitionByKey,
                                    collectionReportMap = collectionReportMap
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("beranda_card_new_npl")
                    )
                    BerandaPriorityAlertCard(
                        title = "New SML",
                        osText = formatFullIdr(newSmlSummary.os, formatter),
                        debText = formatter.format(newSmlSummary.debtors),
                        hasDebtors = newSmlSummary.debtors > 0,
                        accentColor = Color(0xFFD97706),
                        containerColor = Color(0xFFFFFBF0),
                        borderColor = Color(0xFFFDE68A),
                        onClick = {
                            onOpenCustomerListPage(
                                BerandaCustomerListPageRequest(
                                    filterType = BerandaListFilterType.NEW_SML,
                                    filterValue = "New SML",
                                    scopeLabel = effectiveScope.label,
                                    customers = newSmlData.customers.map { it.customer },
                                    savingsSaldoByKey = savingsSaldoByKey,
                                    kolekTransitionByKey = kolekTransitionByKey,
                                    collectionReportMap = collectionReportMap
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("beranda_card_new_sml")
                    )
                }

                // Baris 2: 2 Kartu Sekunder Lega — Tunggakan <6 bln & Tusim
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BerandaAlertMiniCard(
                        title = "Tunggakan <6 bln",
                        osText = formatFullIdr(tunggakanUnder6Summary.os, formatter),
                        debText = formatter.format(tunggakanUnder6Summary.debtors),
                        hasDebtors = tunggakanUnder6Summary.debtors > 0,
                        accentColor = Color(0xFFBE123C),
                        containerColor = Color.White,
                        borderColor = Color(0xFFFECDD3),
                        onClick = {
                            onOpenCustomerListPage(
                                BerandaCustomerListPageRequest(
                                    filterType = BerandaListFilterType.TUNGGAKAN_UNDER_6,
                                    filterValue = "Tunggakan <6 bln",
                                    scopeLabel = effectiveScope.label,
                                    customers = tunggakanUnder6Data.customers.map { it.customer },
                                    savingsSaldoByKey = savingsSaldoByKey,
                                    collectionReportMap = collectionReportMap
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("beranda_card_tunggakan_under_6")
                    )
                    BerandaAlertMiniCard(
                        title = "Tusim",
                        osText = formatFullIdr(tusimSummary.os, formatter),
                        debText = formatter.format(tusimSummary.debtors),
                        hasDebtors = tusimSummary.debtors > 0,
                        accentColor = Color(0xFF005FAF),
                        containerColor = Color.White,
                        borderColor = Color(0xFFBFDBFE),
                        onClick = {
                            onOpenCustomerListPage(
                                BerandaCustomerListPageRequest(
                                    filterType = BerandaListFilterType.TUSIM,
                                    filterValue = "Tusim",
                                    scopeLabel = effectiveScope.label,
                                    customers = tusimData.customers.map { it.customer },
                                    savingsSaldoByKey = savingsSaldoByKey
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("beranda_card_tusim")
                    )
                }

                // Baris 3: 1 Kartu Lebar Ringkas — Tucil <100 rb
                BerandaWideAlertCard(
                    title = "Tucil <100 rb",
                    subtitle = if (tucilSummary.debtors > 0) "Nominal tunggakan di bawah Rp 100.000" else "Tidak ada tunggakan kecil",
                    osText = formatFullIdr(tucilSummary.os, formatter),
                    debText = formatter.format(tucilSummary.debtors),
                    hasDebtors = tucilSummary.debtors > 0,
                    accentColor = Color(0xFFEA580C),
                    containerColor = Color.White,
                    borderColor = Color(0xFFFED7AA),
                    onClick = {
                        onOpenCustomerListPage(
                            BerandaCustomerListPageRequest(
                                filterType = BerandaListFilterType.TUCIL,
                                filterValue = "Tucil <100 rb",
                                scopeLabel = effectiveScope.label,
                                customers = tucilData.customers.map { it.customer },
                                savingsSaldoByKey = savingsSaldoByKey,
                                collectionReportMap = collectionReportMap
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("beranda_card_tucil")
                )
            }

        }
            }
        }
    }

    if (showNotificationsDialog) {
        NotifikasiNasabahBottomSheet(
            customers = notificationCustomers,
            scopeLabel = effectiveScope.label,
            hasUpdateAvailable = hasUpdateAvailable,
            updateVersionTag = updateVersionTag,
            isOfflineMode = isShowingCachedOfflineData,
            formatter = formatter,
            onOpenUpdateDialog = {
                showNotificationsDialog = false
                onOpenUpdateDialog()
            },
            onRetrySync = {
                showNotificationsDialog = false
                viewModel.refreshSpreadsheetData(force = true)
            },
            onSelectCustomer = { customer ->
                showNotificationsDialog = false
                onOpenCustomerDetail(customer)
            },
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showKualitasSheet) {
        KualitasPopupBottomSheet(
            totalOs = totalOs,
            lancarOs = lancarOs,
            lancarDeb = lancarDeb,
            lancarPct = lancarOsPct,
            smlOs = smlOs,
            smlDeb = smlDeb,
            smlPct = smlOsPct,
            nplOs = nplOs,
            nplDeb = nplDeb,
            nplPct = nplOsPct,
            scopeLabel = effectiveScope.label,
            formatter = formatter,
            onSelectKolek = { targetKolek ->
                showKualitasSheet = false
                onOpenCustomerListPage(
                    BerandaCustomerListPageRequest(
                        filterType = BerandaListFilterType.KUALITAS,
                        filterValue = targetKolek,
                        scopeLabel = effectiveScope.label,
                        customers = resolvedBerandaCustomers,
                        collectionReportMap = collectionReportMap
                    )
                )
            },
            onDismiss = { showKualitasSheet = false }
        )
    }

    if (showSegmenSheet) {
        SegmenPopupBottomSheet(
            segmenGroups = segmenKelolaanGroups,
            totalOs = totalOs,
            scopeLabel = effectiveScope.label,
            isLoggedIn = loggedInPN.isNotBlank(),
            formatter = formatter,
            onSelectSegmen = { segName ->
                showSegmenSheet = false
                onOpenCustomerListPage(
                    BerandaCustomerListPageRequest(
                        filterType = BerandaListFilterType.SEGMEN,
                        filterValue = segName,
                        scopeLabel = effectiveScope.label,
                        customers = resolvedBerandaCustomers
                    )
                )
            },
            onDismiss = { showSegmenSheet = false }
        )
    }
}

@Composable
private fun UnifiedPortfolioChartCard(
    activeTab: BerandaChartTab,
    onSelectTab: (BerandaChartTab) -> Unit,
    selectedPeriodMonths: Int,
    onSelectPeriodMonths: (Int) -> Unit,
    realisasiPoints: List<MonthlyRealisasiPoint>,
    selectedChartMonthIndex: Int,
    onSelectChartMonthIndex: (Int) -> Unit,
    onOpenMonthCustomers: (MonthlyRealisasiPoint) -> Unit,
    trendPoints: List<MonthlyKolekTrendPoint>,
    selectedTrendMonthIndex: Int,
    onSelectTrendMonthIndex: (Int) -> Unit,
    activeFocus: KolekTrendFocus,
    onSelectFocus: (KolekTrendFocus) -> Unit,
    scopeLabel: String,
    formatter: NumberFormat
) {
    val isRealisasiTab = activeTab == BerandaChartTab.REALISASI
    val periodOptions = listOf(3, 6, 9, 12)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isRealisasiTab) "beranda_portfolio_chart_card" else "beranda_health_line_chart_card"),
        shape = RoundedCornerShape(18.dp),
        color = if (isRealisasiTab) Color(0xFF0058BE) else Color.White,
        border = if (isRealisasiTab) null else BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = if (isRealisasiTab) 4.dp else 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isRealisasiTab) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0B6DE0),
                                    Color(0xFF0051B0),
                                    Color(0xFF003B85)
                                )
                            )
                        )
                    } else {
                        Modifier.background(Color.White)
                    }
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Shared Top Bar: Tab Switcher (Realisasi | SML & NPL) + Period Selector (3B/6B/9B/12B)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isRealisasiTab) Color.White.copy(alpha = 0.14f) else Color(0xFFF1F5F9)
                    ) {
                        Row(
                            modifier = Modifier.padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BerandaChartTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val pillBg = when {
                                    selected && isRealisasiTab -> Color.White
                                    selected && !isRealisasiTab -> Color(0xFF005FAF)
                                    else -> Color.Transparent
                                }
                                val pillContentColor = when {
                                    selected && isRealisasiTab -> Color(0xFF0051B0)
                                    selected && !isRealisasiTab -> Color.White
                                    !selected && isRealisasiTab -> Color.White.copy(alpha = 0.88f)
                                    else -> Color(0xFF475569)
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = pillBg,
                                    modifier = Modifier
                                        .heightIn(min = 28.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onSelectTab(tab) }
                                        .testTag(
                                            if (tab == BerandaChartTab.REALISASI) "chart_tab_realisasi"
                                            else "chart_tab_health"
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (tab == BerandaChartTab.REALISASI) {
                                                Icons.Default.BarChart
                                            } else {
                                                Icons.AutoMirrored.Filled.ShowChart
                                            },
                                            contentDescription = null,
                                            tint = pillContentColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = tab.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = pillContentColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isRealisasiTab) Color.White.copy(alpha = 0.14f) else Color(0xFFF1F5F9)
                    ) {
                        Row(
                            modifier = Modifier.padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            periodOptions.forEach { months ->
                                val isSelected = selectedPeriodMonths == months
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        isSelected && isRealisasiTab -> Color.White
                                        isSelected && !isRealisasiTab -> Color(0xFF005FAF)
                                        else -> Color.Transparent
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 28.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onSelectPeriodMonths(months) }
                                        .testTag("chart_period_${months}m")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${months}B",
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = when {
                                                isSelected && isRealisasiTab -> Color(0xFF0051B0)
                                                isSelected && !isRealisasiTab -> Color.White
                                                !isSelected && isRealisasiTab -> Color.White.copy(alpha = 0.90f)
                                                else -> Color(0xFF475569)
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(150))
                    },
                    label = "unified_portfolio_chart_tab"
                ) { tab ->
                    when (tab) {
                        BerandaChartTab.REALISASI -> {
                            RealisasiBarChartContent(
                                points = realisasiPoints,
                                selectedPeriodMonths = selectedPeriodMonths,
                                selectedMonthIndex = selectedChartMonthIndex,
                                onSelectMonthIndex = onSelectChartMonthIndex,
                                onOpenMonthCustomers = onOpenMonthCustomers,
                                scopeLabel = scopeLabel,
                                formatter = formatter
                            )
                        }

                        BerandaChartTab.TREND_HEALTH -> {
                            PortfolioHealthLineChartContent(
                                points = trendPoints,
                                selectedPeriodMonths = selectedPeriodMonths,
                                selectedMonthIndex = selectedTrendMonthIndex,
                                onSelectMonthIndex = onSelectTrendMonthIndex,
                                activeFocus = activeFocus,
                                onSelectFocus = onSelectFocus,
                                scopeLabel = scopeLabel,
                                formatter = formatter
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealisasiBarChartContent(
    points: List<MonthlyRealisasiPoint>,
    selectedPeriodMonths: Int,
    selectedMonthIndex: Int,
    onSelectMonthIndex: (Int) -> Unit,
    onOpenMonthCustomers: (MonthlyRealisasiPoint) -> Unit,
    scopeLabel: String,
    formatter: NumberFormat,
    showSummaryTotals: Boolean = true,
    compactMode: Boolean = false
) {
    val totalRealisasi = remember(points) { points.sumOf { it.realisasi } }
    val totalNetDisburs = remember(points) { points.sumOf { it.netDisburs } }
    val totalDeb = remember(points) { points.sumOf { it.debtors } }
    val netRatioPct = remember(totalRealisasi, totalNetDisburs) {
        if (totalRealisasi > 0.0) (totalNetDisburs / totalRealisasi) * 100.0 else 0.0
    }

    val validPoints = remember(points) { points.filter { it.hasData || it.realisasi > 0.0 } }
    val avgRealisasi = remember(points) {
        val nonZero = points.filter { it.realisasi > 0.0 }
        if (nonZero.isNotEmpty()) nonZero.sumOf { it.realisasi } / nonZero.size.toDouble() else 0.0
    }

    // Active month for highlight & MoM comparison (explicitly tapped or latest valid month)
    val activeIdx = remember(points, selectedMonthIndex) {
        if (selectedMonthIndex in points.indices) {
            selectedMonthIndex
        } else {
            points.indexOfLast { it.hasData || it.realisasi > 0.0 }
        }
    }
    val momPct = remember(points, activeIdx) {
        if (activeIdx <= 0) null
        else {
            val curr = points.getOrNull(activeIdx)
            val prev = (activeIdx - 1 downTo 0).firstNotNullOfOrNull { idx ->
                points[idx].takeIf { it.realisasi > 0.0 }
            }
            if (curr != null && prev != null && prev.realisasi > 0.0) {
                ((curr.realisasi - prev.realisasi) / prev.realisasi) * 100.0
            } else null
        }
    }

    val positiveMaxRaw = remember(points, avgRealisasi) {
        maxOf(
            points.maxOfOrNull { it.realisasi.coerceAtLeast(0.0) } ?: 0.0,
            points.maxOfOrNull { it.netDisburs.coerceAtLeast(0.0) } ?: 0.0,
            avgRealisasi
        )
    }
    val negativeMinRaw = remember(points) {
        points.minOfOrNull { it.netDisburs }?.takeIf { it < -1.0 } ?: 0.0
    }
    val hasNegativeNet = negativeMinRaw < -1.0
    val hasAnyNegativeMonth = remember(points) { points.any { it.netDisburs < -1.0 } }

    val yMax = remember(positiveMaxRaw) {
        if (positiveMaxRaw <= 0.0) 1.0 else niceChartCeiling(positiveMaxRaw * 1.18)
    }
    val yMin = remember(negativeMinRaw, hasNegativeNet) {
        if (!hasNegativeNet) 0.0 else -niceChartCeiling(abs(negativeMinRaw) * 1.18)
    }
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)

    val textMeasurer = rememberTextMeasurer()

    var chartAnimationKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedPeriodMonths, scopeLabel, points.size) {
        chartAnimationKey++
    }
    val chartProgress by animateFloatAsState(
        targetValue = if (chartAnimationKey >= 0) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "realisasi_combo_growth"
    )

    val barTopColor = Color(0xFFE0F2FE)
    val barBottomColor = Color(0xFF60A5FA)
    val curveEmerald = Color(0xFF34D399)
    val curveEmeraldLight = Color(0xFFA7F3D0)
    val negativeCoral = Color(0xFFFB7185)
    val negativeCoralLight = Color(0xFFFECDD3)
    val avgGoldColor = Color(0xFFFDE68A)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compactMode) 4.dp else 8.dp)
    ) {
        if (showSummaryTotals) {
        // Top Metrics: Realisasi (kiri) + Netdisburse (kanan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .testTag("chart_metric_realisasi"),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Mini vertical bar icon matching Combo Bar
                    Box(
                        modifier = Modifier
                            .size(width = 8.dp, height = 10.dp)
                            .background(
                                Brush.verticalGradient(listOf(barTopColor, barBottomColor)),
                                RoundedCornerShape(topStart = 2.5.dp, topEnd = 2.5.dp, bottomStart = 1.dp, bottomEnd = 1.dp)
                            )
                    )
                    Text(
                        text = "Realisasi",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                    if (momPct != null) {
                        val isUp = momPct >= 0.0
                        val sign = if (isUp) "+" else ""
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isUp) Color(0xFF10B981).copy(alpha = 0.24f) else Color(0xFFFB7185).copy(alpha = 0.26f)
                        ) {
                            Text(
                                text = "$sign${String.format(Locale.US, "%.1f", momPct)}%",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isUp) curveEmeraldLight else negativeCoralLight,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val realText = formatFullIdr(totalRealisasi, formatter)
                    Text(
                        text = realText,
                        fontSize = adaptiveOsFontSize(realText, maxSp = 11.4f),
                        letterSpacing = (-0.3).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Debitur",
                                tint = Color(0xFFBAE6FD),
                                modifier = Modifier.size(9.dp)
                            )
                            Text(
                                text = "${formatter.format(totalDeb)} Deb",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE0F2FE),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .testTag("chart_metric_netdisburs"),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Mini curve-node icon matching Combo Line
                    val netColor = if (totalNetDisburs < -0.5) negativeCoral else curveEmerald
                    Canvas(modifier = Modifier.size(width = 13.dp, height = 9.dp)) {
                        val cy = size.height * 0.5f
                        drawLine(
                            color = netColor,
                            start = Offset(0f, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = netColor,
                            radius = 2.8.dp.toPx(),
                            center = Offset(size.width * 0.5f, cy)
                        )
                        drawCircle(
                            color = Color(0xFF0051B0),
                            radius = 1.2.dp.toPx(),
                            center = Offset(size.width * 0.5f, cy)
                        )
                    }
                    Text(
                        text = "Netdisburse",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isTotalNeg = totalNetDisburs < -0.5
                    val netText = formatSignedFullIdr(totalNetDisburs, formatter)
                    Text(
                        text = netText,
                        fontSize = adaptiveOsFontSize(netText, maxSp = 11.4f),
                        letterSpacing = (-0.3).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isTotalNeg) negativeCoralLight else curveEmeraldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isTotalNeg) negativeCoral.copy(alpha = 0.25f) else Color(0xFF10B981).copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", netRatioPct)}%",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTotalNeg) negativeCoralLight else curveEmeraldLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                        )
                    }
                }
            }
        }
        }

        // Selected Month Inspection Tooltip (on tap, non-compact chart only; compact hero chart updates bottom strip)
        if (!compactMode) {
        val inspectedPoint = points.getOrNull(selectedMonthIndex)
        AnimatedVisibility(
            visible = inspectedPoint != null,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            inspectedPoint?.let { pt ->
                val isPtNeg = pt.netDisburs < -0.5
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.24f),
                    border = BorderStroke(
                        0.8.dp,
                        if (isPtNeg) negativeCoral.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (pt.hasData) {
                                Modifier
                                    .clickable { onOpenMonthCustomers(pt) }
                                    .testTag("chart_popup_view_debtors_btn")
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (pt.hasData) {
                                "${pt.fullLabel} (${formatter.format(pt.debtors)} Deb): Realisasi ${formatFullIdr(pt.realisasi, formatter)} • Netdisburse ${formatSignedFullIdr(pt.netDisburs, formatter)}"
                            } else {
                                "${pt.fullLabel}: Belum ada realisasi tercatat"
                            },
                            fontSize = 9.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            textAlign = if (pt.hasData) TextAlign.Start else TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (pt.hasData) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Lihat daftar debitur",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
        }

        if (validPoints.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactMode) 80.dp else 126.dp)
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada data realisasi tercatat untuk periode ini.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            val yAxisWidth = if (compactMode) 32.dp else 38.dp
            val yAxisGap = if (compactMode) 2.dp else 4.dp

            // Combo Bar (Realisasi) + Smooth Curve Line (Netdisburse) with Y-Axis Scale & Dashed Avg Line
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactMode) 80.dp else 132.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Y-Axis Scale Canvas (aligned pixel-for-pixel with horizontal gridlines & zero baseline)
                Canvas(
                    modifier = Modifier
                        .width(yAxisWidth)
                        .fillMaxHeight()
                ) {
                    val topPad = if (compactMode) 14.dp.toPx() else 18.dp.toPx()
                    val bottomPad = if (compactMode) 6.dp.toPx() else 8.dp.toPx()
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(16f)

                    fun yAt(v: Double): Float {
                        val ratio = ((yMax - v) / ySpan).toFloat().coerceIn(0f, 1f)
                        return topPad + ratio * chartH
                    }

                    val tickStyle = TextStyle(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    val zeroStyle = TextStyle(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.90f)
                    )

                    val ticks = if (hasNegativeNet) {
                        listOf(yMax to false, 0.0 to true, yMin to false)
                    } else {
                        listOf(yMax to false, yMax * 0.5 to false, 0.0 to true)
                    }

                    ticks.forEach { (tickVal, isZero) ->
                        val label = if (isZero) "0" else formatCompactIdr(tickVal)
                        val measured = textMeasurer.measure(
                            text = label,
                            style = if (isZero) zeroStyle else tickStyle
                        )
                        val ty = (yAt(tickVal) - measured.size.height * 0.5f)
                            .coerceIn(0f, (size.height - measured.size.height).coerceAtLeast(0f))
                        val tx = (size.width - measured.size.width - if (compactMode) 1.dp.toPx() else 2.dp.toPx()).coerceAtLeast(0f)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(tx, ty)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(yAxisGap))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("beranda_realisasi_bar_chart")
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty() && size.width > 0) {
                                    val padPx = if (compactMode) 2.dp.toPx() else 4.dp.toPx()
                                    val plotW = (size.width.toFloat() - padPx * 2f).coerceAtLeast(1f)
                                    val slotW = plotW / points.size.toFloat()
                                    val idx = ((offset.x - padPx) / slotW).toInt().coerceIn(0, points.lastIndex)
                                    onSelectMonthIndex(idx)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val topPad = if (compactMode) 14.dp.toPx() else 18.dp.toPx()
                        val bottomPad = if (compactMode) 6.dp.toPx() else 8.dp.toPx()
                        val leftPad = if (compactMode) 2.dp.toPx() else 4.dp.toPx()
                        val rightPad = 4.dp.toPx()
                        val chartH = (h - topPad - bottomPad).coerceAtLeast(16f)
                        val plotW = (w - leftPad - rightPad).coerceAtLeast(16f)
                        val count = points.size.coerceAtLeast(1)
                        val slotW = plotW / count.toFloat()

                        fun yAt(v: Double): Float {
                            val ratio = ((yMax - v) / ySpan).toFloat().coerceIn(0f, 1f)
                            return topPad + ratio * chartH
                        }

                        val baselineY = yAt(0.0)
                        val dashGrid = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        val dashAvg = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)

                        // Horizontal subtle gridlines
                        val gridValues = if (hasNegativeNet) listOf(yMax, yMin) else listOf(yMax, yMax * 0.5)
                        gridValues.forEach { gv ->
                            val gy = yAt(gv)
                            drawLine(
                                color = Color.White.copy(alpha = 0.13f),
                                start = Offset(leftPad, gy),
                                end = Offset(w - rightPad, gy),
                                strokeWidth = 0.9.dp.toPx(),
                                pathEffect = dashGrid
                            )
                        }

                        // Zero Baseline
                        drawLine(
                            color = Color.White.copy(alpha = if (hasNegativeNet) 0.42f else 0.28f),
                            start = Offset(leftPad, baselineY),
                            end = Offset(w - rightPad, baselineY),
                            strokeWidth = 1.dp.toPx()
                        )

                        // Average Realisasi dashed line
                        if (avgRealisasi > 0.0) {
                            val avgY = yAt(avgRealisasi)
                            drawLine(
                                color = avgGoldColor.copy(alpha = 0.65f),
                                start = Offset(leftPad, avgY),
                                end = Offset(w - rightPad, avgY),
                                strokeWidth = 1.1.dp.toPx(),
                                pathEffect = dashAvg
                            )
                        }

                        val barW = (slotW * 0.44f).coerceIn(8.dp.toPx(), 24.dp.toPx())
                        val barCorner = (barW * 0.28f).coerceIn(3.dp.toPx(), 6.dp.toPx())

                        // Active column spotlight + crosshair
                        if (selectedMonthIndex in points.indices) {
                            val selCx = leftPad + slotW * selectedMonthIndex + slotW * 0.5f
                            val spotW = (slotW * 0.80f).coerceAtLeast(barW + 8.dp.toPx())
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.11f),
                                topLeft = Offset(selCx - spotW * 0.5f, topPad * 0.4f),
                                size = Size(spotW, chartH + topPad * 0.6f + 2.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }

                        // 1. Vertical Bars: Realisasi (proportional from baselineY upward)
                        val barTopByIdx = HashMap<Int, Float>(points.size)
                        points.forEachIndexed { idx, pt ->
                            val cx = leftPad + slotW * idx + slotW * 0.5f
                            val isSelectedBar = idx == selectedMonthIndex
                            val dimAlpha = if (selectedMonthIndex == -1 || isSelectedBar) 1f else 0.46f
                            val realVal = pt.realisasi.coerceAtLeast(0.0)

                            if (realVal <= 0.0) {
                                val emptyH = 2.5.dp.toPx()
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.18f * dimAlpha),
                                    topLeft = Offset(cx - barW * 0.42f, baselineY - emptyH),
                                    size = Size(barW * 0.84f, emptyH),
                                    cornerRadius = CornerRadius(emptyH * 0.5f, emptyH * 0.5f)
                                )
                                barTopByIdx[idx] = baselineY
                            } else {
                                val targetTopY = yAt(realVal)
                                val rawBarH = (baselineY - targetTopY).coerceAtLeast(0f)
                                val animatedH = (rawBarH * chartProgress).coerceAtLeast(3.dp.toPx())
                                val barTop = (baselineY - animatedH).coerceAtLeast(topPad)
                                val barLeft = cx - barW * 0.5f
                                barTopByIdx[idx] = barTop

                                val topRadius = CornerRadius(barCorner, barCorner)
                                val barPath = Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            left = barLeft,
                                            top = barTop,
                                            right = barLeft + barW,
                                            bottom = baselineY,
                                            topLeftCornerRadius = topRadius,
                                            topRightCornerRadius = topRadius,
                                            bottomLeftCornerRadius = CornerRadius.Zero,
                                            bottomRightCornerRadius = CornerRadius.Zero
                                        )
                                    )
                                }

                                drawPath(
                                    path = barPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            barTopColor.copy(alpha = (if (isSelectedBar) 0.90f else 0.72f) * dimAlpha),
                                            barBottomColor.copy(alpha = (if (isSelectedBar) 0.55f else 0.34f) * dimAlpha)
                                        ),
                                        startY = barTop,
                                        endY = baselineY
                                    )
                                )
                                drawPath(
                                    path = barPath,
                                    color = Color.White.copy(alpha = (if (isSelectedBar) 0.82f else 0.36f) * dimAlpha),
                                    style = Stroke(width = 0.9.dp.toPx())
                                )
                            }
                        }

                        // 2. Smooth Curve Line + Gradient Fill + Nodes: Netdisburse
                        data class NetNodeCoord(
                            val idx: Int,
                            val offset: Offset,
                            val netVal: Double
                        )

                        val netCoords = points.mapIndexedNotNull { idx, pt ->
                            val hasPoint = pt.hasData || pt.realisasi > 0.0 || abs(pt.netDisburs) > 0.5
                            if (!hasPoint) return@mapIndexedNotNull null
                            val cx = leftPad + slotW * idx + slotW * 0.5f
                            val targetY = yAt(pt.netDisburs)
                            val animY = baselineY + (targetY - baselineY) * chartProgress
                            NetNodeCoord(idx = idx, offset = Offset(cx, animY), netVal = pt.netDisburs)
                        }

                        if (netCoords.size >= 2) {
                            val linePath = Path()
                            val fillPath = Path()
                            linePath.moveTo(netCoords[0].offset.x, netCoords[0].offset.y)
                            fillPath.moveTo(netCoords[0].offset.x, baselineY)
                            fillPath.lineTo(netCoords[0].offset.x, netCoords[0].offset.y)

                            for (i in 0 until netCoords.lastIndex) {
                                val p1 = netCoords[i].offset
                                val p2 = netCoords[i + 1].offset
                                val midX = (p1.x + p2.x) * 0.5f
                                linePath.cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                                fillPath.cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                            }
                            fillPath.lineTo(netCoords.last().offset.x, baselineY)
                            fillPath.close()

                            val areaTop = netCoords.minOf { it.offset.y }.coerceAtMost(baselineY)
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        curveEmerald.copy(alpha = 0.24f),
                                        curveEmerald.copy(alpha = 0.02f)
                                    ),
                                    startY = areaTop,
                                    endY = baselineY.coerceAtLeast(areaTop + 1f)
                                )
                            )

                            // Crisp backdrop halo so the emerald curve pops cleanly over bright bars
                            drawPath(
                                path = linePath,
                                color = Color(0xFF003B85).copy(alpha = 0.55f),
                                style = Stroke(
                                    width = 4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = curveEmerald,
                                style = Stroke(
                                    width = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        val defaultDotR = if (points.size <= 6) 3.8.dp.toPx() else 3.dp.toPx()
                        val nodeYByIdx = HashMap<Int, Float>(netCoords.size)
                        netCoords.forEach { node ->
                            nodeYByIdx[node.idx] = node.offset.y
                            val isNodeSelected = node.idx == activeIdx
                            val isNegative = node.netVal < -0.5
                            val nodeColor = if (isNegative) negativeCoral else curveEmerald
                            val outerR = if (isNodeSelected) defaultDotR + 1.8.dp.toPx() else defaultDotR

                            if (isNodeSelected || isNegative) {
                                drawCircle(
                                    color = nodeColor.copy(alpha = if (isNodeSelected) 0.28f else 0.22f),
                                    radius = outerR + 3.5.dp.toPx(),
                                    center = node.offset
                                )
                            }
                            drawCircle(
                                color = Color(0xFF003B85),
                                radius = outerR + 1.dp.toPx(),
                                center = node.offset
                            )
                            drawCircle(
                                color = nodeColor,
                                radius = outerR,
                                center = node.offset
                            )
                            drawCircle(
                                color = Color.White,
                                radius = (outerR * 0.42f).coerceAtLeast(1.3.dp.toPx()),
                                center = node.offset
                            )
                        }

                        // 3. Compact Value Labels above bars (all non-zero bars for <= 6 months; active + peak for 9/12 months)
                        val peakIdx = points.indices.maxByOrNull { points[it].realisasi } ?: -1
                        val indicesToLabel = if (points.size <= 6) {
                            points.indices.filter { points[it].realisasi > 0.0 }
                        } else {
                            buildList {
                                if (activeIdx in points.indices && points[activeIdx].realisasi > 0.0) {
                                    add(activeIdx)
                                }
                                if (peakIdx in points.indices &&
                                    points[peakIdx].realisasi > 0.0 &&
                                    peakIdx != activeIdx &&
                                    abs(peakIdx - activeIdx) >= 2
                                ) {
                                    add(peakIdx)
                                }
                            }
                        }

                        indicesToLabel.forEach { idx ->
                            val pt = points[idx]
                            val cx = leftPad + slotW * idx + slotW * 0.5f
                            val isAct = idx == activeIdx
                            val barTopY = barTopByIdx[idx] ?: baselineY
                            val nodeY = nodeYByIdx[idx] ?: barTopY
                            val anchorTopY = minOf(barTopY, nodeY)
                            val labelText = formatCompactIdr(pt.realisasi)
                            val measured = textMeasurer.measure(
                                text = labelText,
                                style = TextStyle(
                                    fontSize = if (points.size <= 6) 8.5.sp else 8.sp,
                                    fontWeight = if (isAct) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isAct) Color.White else Color(0xFFE0F2FE).copy(alpha = 0.90f)
                                )
                            )
                            val tx = (cx - measured.size.width * 0.5f)
                                .coerceIn(0f, (w - measured.size.width).coerceAtLeast(0f))
                            val ty = (anchorTopY - measured.size.height - 4.dp.toPx())
                                .coerceAtLeast(0f)
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(tx, ty)
                            )
                        }
                    }
                }
            }

            // Month X-Axis Labels aligned directly below the plot area
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(yAxisWidth + yAxisGap))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEachIndexed { idx, pt ->
                        val isActive = idx == activeIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isActive && selectedMonthIndex != -1) {
                                        Color.White.copy(alpha = 0.18f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { onSelectMonthIndex(idx) }
                                .testTag("beranda_realisasi_month_label_$idx")
                        ) {
                            Text(
                                text = pt.shortLabel,
                                fontSize = if (points.size <= 6) 9.5.sp else if (compactMode) 7.5.sp else 8.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                color = when {
                                    isActive -> Color.White
                                    pt.hasData -> Color.White.copy(alpha = 0.82f)
                                    else -> Color.White.copy(alpha = 0.46f)
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Compact Legend & Average Info Strip (shown only in full non-compact chart)
            if (!compactMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 6.dp, height = 8.dp)
                                .background(
                                    Brush.verticalGradient(listOf(barTopColor, barBottomColor)),
                                    RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
                                )
                        )
                        Text(
                            text = "Realisasi",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(curveEmerald, CircleShape)
                        )
                        Text(
                            text = "Netdisburse",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = curveEmeraldLight.copy(alpha = 0.90f),
                            maxLines = 1
                        )
                    }

                    if (avgRealisasi > 0.0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(1.5.dp)
                                    .background(avgGoldColor.copy(alpha = 0.80f))
                            )
                            Text(
                                text = "Rata² ${formatCompactIdr(avgRealisasi)}",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = avgGoldColor.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hasAnyNegativeMonth) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(negativeCoral, CircleShape)
                            )
                            Text(
                                text = "<0",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = negativeCoralLight,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = if (selectedMonthIndex == -1) "Tap bulan" else "Tap info ↑",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1
                )
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnimatedBerandaBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable (requestDismiss: (afterDismiss: (() -> Unit)?) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val initialSlidePx = remember(density) { with(density) { 44.dp.toPx() } }
    val exitSlidePx = remember(density) { with(density) { 56.dp.toPx() } }

    val contentAlpha = remember { Animatable(0f) }
    val contentOffsetY = remember { Animatable(initialSlidePx) }
    var isDismissing by remember { mutableStateOf(false) }
    var hasBeenVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
        launch {
            contentOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    LaunchedEffect(sheetState.currentValue, sheetState.targetValue) {
        if (sheetState.currentValue != SheetValue.Hidden) {
            hasBeenVisible = true
        } else if (hasBeenVisible && sheetState.targetValue == SheetValue.Hidden && !isDismissing) {
            launch {
                contentAlpha.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
            }
            launch {
                contentOffsetY.animateTo(exitSlidePx, tween(durationMillis = 200, easing = FastOutSlowInEasing))
            }
        }
    }

    val requestDismiss: (afterDismiss: (() -> Unit)?) -> Unit = { afterDismiss ->
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                val fadeJob = launch {
                    contentAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
                    )
                }
                val slideJob = launch {
                    contentOffsetY.animateTo(
                        targetValue = exitSlidePx,
                        animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                    )
                }
                try {
                    sheetState.hide()
                    fadeJob.join()
                    slideJob.join()
                    onDismiss()
                    afterDismiss?.invoke()
                } catch (_: CancellationException) {
                    // Sheet disposed externally
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isDismissing) {
                isDismissing = true
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = contentAlpha.value
                    translationY = contentOffsetY.value
                }
        ) {
            content(requestDismiss)
        }
    }
}

@Composable
private fun KualitasPopupBottomSheet(
    totalOs: Double,
    lancarOs: Double,
    lancarDeb: Int,
    lancarPct: Double,
    smlOs: Double,
    smlDeb: Int,
    smlPct: Double,
    nplOs: Double,
    nplDeb: Int,
    nplPct: Double,
    scopeLabel: String,
    formatter: NumberFormat,
    onSelectKolek: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val totalDeb = lancarDeb + smlDeb + nplDeb
    val safeSumOs = (lancarOs + smlOs + nplOs).coerceAtLeast(1.0)

    AnimatedBerandaBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("beranda_kualitas_bottom_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kualitas Kredit",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFEBF4FF)
                        ) {
                            Text(
                                text = scopeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF005FAF),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Total Debitur",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = formatter.format(totalDeb),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF475569)
                            )
                        }
                        Text(
                            text = "• ${formatFullIdr(totalOs, formatter)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { requestDismiss(null) },
                    modifier = Modifier.testTag("beranda_kualitas_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup rincian kualitas",
                        tint = Color(0xFF475569)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Simple stacked proportion bar (Lancar, SML, NPL)
            val lWeight = (lancarOs / safeSumOs).toFloat().coerceAtLeast(0.01f)
            val sWeight = (smlOs / safeSumOs).toFloat().coerceAtLeast(0f)
            val nWeight = (nplOs / safeSumOs).toFloat().coerceAtLeast(0f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFF1F5F9)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (lancarOs > 0.0 || (smlOs == 0.0 && nplOs == 0.0)) {
                    Box(
                        modifier = Modifier
                            .weight(lWeight)
                            .fillMaxHeight()
                            .background(Color(0xFF16A34A))
                    )
                }
                if (sWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(sWeight)
                            .fillMaxHeight()
                            .background(Color(0xFFD97706))
                    )
                }
                if (nWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(nWeight)
                            .fillMaxHeight()
                            .background(Color(0xFFDC2626))
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KualitasPopupItemCard(
                    title = "Lancar",
                    subtitle = "Kolektibilitas 1 (Lancar)",
                    osText = formatFullIdr(lancarOs, formatter),
                    debText = formatter.format(lancarDeb),
                    percentage = lancarPct,
                    accentColor = Color(0xFF16A34A),
                    containerColor = Color(0xFFF0FDF4),
                    borderColor = Color(0xFFBBF7D0),
                    onClick = { requestDismiss { onSelectKolek("Lancar") } },
                    modifier = Modifier.testTag("beranda_popup_kualitas_lancar")
                )
                KualitasPopupItemCard(
                    title = "SML",
                    subtitle = "Dalam Perhatian Khusus (DPK)",
                    osText = formatFullIdr(smlOs, formatter),
                    debText = formatter.format(smlDeb),
                    percentage = smlPct,
                    accentColor = Color(0xFFD97706),
                    containerColor = Color(0xFFFFFBEB),
                    borderColor = Color(0xFFFDE68A),
                    onClick = { requestDismiss { onSelectKolek("SML") } },
                    modifier = Modifier.testTag("beranda_popup_kualitas_sml")
                )
                KualitasPopupItemCard(
                    title = "NPL",
                    subtitle = "Kurang Lancar, Diragukan & Macet",
                    osText = formatFullIdr(nplOs, formatter),
                    debText = formatter.format(nplDeb),
                    percentage = nplPct,
                    accentColor = Color(0xFFDC2626),
                    containerColor = Color(0xFFFEF2F2),
                    borderColor = Color(0xFFFECACA),
                    onClick = { requestDismiss { onSelectKolek("NPL") } },
                    modifier = Modifier.testTag("beranda_popup_kualitas_npl")
                )
            }
        }
    }
}

@Composable
private fun KualitasPopupItemCard(
    title: String,
    subtitle: String,
    osText: String,
    debText: String,
    percentage: Double,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pctText = if (percentage >= 99.95) {
        "100%"
    } else {
        "${String.format(Locale.US, "%.1f", percentage)}%"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(Color.White, CircleShape)
                    .border(2.dp, accentColor.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pctText,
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
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF475569),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Jumlah Debitur",
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = debText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155),
                        maxLines = 1
                    )
                }
                Text(
                    text = osText,
                    fontSize = adaptiveOsFontSize(osText, maxSp = 12.5f),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A),
                    maxLines = 1
                )
            }
        }
    }
}

private data class SegmenColorTheme(
    val accent: Color,
    val container: Color,
    val border: Color
)

private val SEGMEN_COLOR_PALETTE = listOf(
    SegmenColorTheme(Color(0xFF005FAF), Color(0xFFEFF6FF), Color(0xFFBFDBFE)), // Blue
    SegmenColorTheme(Color(0xFF16A34A), Color(0xFFF0FDF4), Color(0xFFBBF7D0)), // Green
    SegmenColorTheme(Color(0xFFD97706), Color(0xFFFFFBEB), Color(0xFFFDE68A)), // Amber
    SegmenColorTheme(Color(0xFF7C3AED), Color(0xFFF5F3FF), Color(0xFFDDD6FE)), // Violet
    SegmenColorTheme(Color(0xFFDC2626), Color(0xFFFEF2F2), Color(0xFFFECACA)), // Red
    SegmenColorTheme(Color(0xFF0891B2), Color(0xFFECFEFF), Color(0xFFA5F3FC)), // Cyan
    SegmenColorTheme(Color(0xFFDB2777), Color(0xFFFDF2F8), Color(0xFFFBCFE8)), // Pink
    SegmenColorTheme(Color(0xFF0F766E), Color(0xFFF0FDFA), Color(0xFF99F6E4)), // Teal
    SegmenColorTheme(Color(0xFFEA580C), Color(0xFFFFF7ED), Color(0xFFFED7AA)), // Orange
    SegmenColorTheme(Color(0xFF4F46E5), Color(0xFFEEF2FF), Color(0xFFC7D2FE)), // Indigo
    SegmenColorTheme(Color(0xFF65A30D), Color(0xFFF7FEE7), Color(0xFFD9F99D)), // Lime
    SegmenColorTheme(Color(0xFF9333EA), Color(0xFFFAF5FF), Color(0xFFE9D5FF))  // Purple
)

private fun segmenColorAt(index: Int): SegmenColorTheme =
    SEGMEN_COLOR_PALETTE[index % SEGMEN_COLOR_PALETTE.size]

@Composable
private fun SegmenPopupBottomSheet(
    segmenGroups: List<Triple<String, Double, Int>>,
    totalOs: Double,
    scopeLabel: String,
    isLoggedIn: Boolean,
    formatter: NumberFormat,
    onSelectSegmen: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val segmenTotalOs = remember(segmenGroups, totalOs) {
        segmenGroups.sumOf { it.second }.takeIf { it > 0.0 } ?: totalOs
    }
    val safeSumOs = remember(segmenTotalOs) { segmenTotalOs.coerceAtLeast(1.0) }
    val totalDeb = remember(segmenGroups) { segmenGroups.sumOf { it.third } }

    AnimatedBerandaBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("beranda_segmen_bottom_sheet")
        ) {
            // Header mirrors KualitasPopupBottomSheet (scope + deb + total OS inline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Segmen Kelolaan",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFEBF4FF)
                        ) {
                            Text(
                                text = scopeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF005FAF),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Total Debitur",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = formatter.format(totalDeb),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF475569),
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Text(
                            text = "• ${formatFullIdr(segmenTotalOs, formatter)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                IconButton(
                    onClick = { requestDismiss(null) },
                    modifier = Modifier.testTag("beranda_segmen_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup rincian segmen",
                        tint = Color(0xFF475569)
                    )
                }
            }

            if (segmenGroups.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))

                // Stacked proportion bar colored distinctly per segment (matches Kualitas popup)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF1F5F9)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    segmenGroups.forEachIndexed { idx, (_, segOs, _) ->
                        if (segOs > 0.0) {
                            val weightVal = (segOs / safeSumOs).toFloat().coerceAtLeast(0.015f)
                            Box(
                                modifier = Modifier
                                    .weight(weightVal)
                                    .fillMaxHeight()
                                    .background(segmenColorAt(idx).accent)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (segmenGroups.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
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
                                .size(48.dp)
                                .background(Color(0xFFEFF6FF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = Color(0xFF005FAF),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (isLoggedIn) "Data Segmen Belum Tersedia" else "Belum Login PN Mantri",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = if (isLoggedIn) {
                                "Data rincian segmen pinjaman belum dimuat untuk cakupan $scopeLabel."
                            } else {
                                "Login PN Mantri untuk melihat rincian segmen kelolaan pribadi."
                            },
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val segmenListState = rememberLazyListState()
                val pagedSegmenGroups = rememberLazyPagedItems(
                    items = segmenGroups,
                    listState = segmenListState,
                    pageSize = 20,
                    prefetchDistance = 5,
                    resetKey = scopeLabel
                )
                LazyColumn(
                    state = segmenListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .testTag("beranda_segmen_sheet_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    itemsIndexed(
                        items = pagedSegmenGroups.visibleItems,
                        key = { idx, item -> "${item.first}_$idx" }
                    ) { idx, (segName, segOs, segDeb) ->
                        val colorTheme = segmenColorAt(idx)
                        val sharePct = if (segmenTotalOs > 0.0) (segOs / segmenTotalOs) * 100.0 else 0.0
                        val pctText = if (sharePct >= 99.95) {
                            "100%"
                        } else {
                            "${String.format(Locale.US, "%.1f", sharePct)}%"
                        }
                        val progressRatio = (sharePct / 100.0).toFloat().coerceIn(0f, 1f)
                        val segOsText = formatFullIdr(segOs, formatter)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { requestDismiss { onSelectSegmen(segName) } }
                                .testTag("beranda_segmen_${segName.lowercase().replace(" ", "_")}"),
                            shape = RoundedCornerShape(16.dp),
                            color = colorTheme.container,
                            border = BorderStroke(1.dp, colorTheme.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Percentage circle matching KualitasPopupItemCard
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .background(Color.White, CircleShape)
                                        .border(2.dp, colorTheme.accent.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pctText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorTheme.accent,
                                        maxLines = 1,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = segName,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorTheme.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Inline row: OS nominal & jumlah debitur sejajar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = segOsText,
                                            fontSize = adaptiveOsFontSize(segOsText, maxSp = 12.2f, minSp = 9.8f),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp),
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = "Jumlah Debitur",
                                                tint = colorTheme.accent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = formatter.format(segDeb),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF334155),
                                                maxLines = 1,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                    }

                                    // Colored bar below OS & debtor row matching segment color
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color.White.copy(alpha = 0.85f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction = progressRatio.coerceAtLeast(0.02f))
                                                .fillMaxHeight()
                                                .background(colorTheme.accent, RoundedCornerShape(999.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (pagedSegmenGroups.hasMore) {
                        item(key = "segmen_sheet_lazy_footer") {
                            LazyLoadingFooterRow(
                                visibleCount = pagedSegmenGroups.visibleItems.size,
                                totalCount = pagedSegmenGroups.totalCount,
                                accentColor = Color(0xFF005FAF)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PantauanNasabahBottomSheet(
    category: PantauanCategory,
    data: BerandaAlertCategoryData,
    scopeLabel: String,
    formatter: NumberFormat,
    onCustomerClick: (CustomerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember(category, scopeLabel) { mutableStateOf("") }

    val filteredCustomers by remember(data.customers, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isEmpty()) {
                data.customers
            } else {
                data.customers.filter { item ->
                    item.namaNasabah.contains(q, ignoreCase = true) ||
                        item.noRekening.contains(q, ignoreCase = true) ||
                        item.namaMantri.contains(q, ignoreCase = true) ||
                        item.segmen.contains(q, ignoreCase = true)
                }
            }
        }
    }

    val totalTunggakan = remember(data.customers) {
        data.customers.sumOf { it.totalTunggakan }
    }

    AnimatedBerandaBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .testTag("beranda_pantauan_bottom_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = category.containerColor,
                            border = BorderStroke(1.dp, category.borderColor)
                        ) {
                            Text(
                                text = scopeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = category.accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Jumlah Debitur",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${formatter.format(data.summary.debtors)} Debitur",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { requestDismiss(null) },
                    modifier = Modifier.testTag("beranda_pantauan_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup daftar nasabah",
                        tint = Color(0xFF475569)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = category.subtitle,
                fontSize = 11.5.sp,
                color = Color(0xFF64748B)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = category.containerColor,
                    border = BorderStroke(1.dp, category.borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Total OS",
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = category.accentColor
                        )
                        val totalOsText = formatFullIdr(data.summary.os, formatter)
                        Text(
                            text = totalOsText,
                            fontSize = adaptiveOsFontSize(totalOsText, maxSp = 11.5f),
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Total Tunggakan",
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569)
                        )
                        val totalTgkText = formatFullIdr(totalTunggakan, formatter)
                        Text(
                            text = totalTgkText,
                            fontSize = adaptiveOsFontSize(totalTgkText, maxSp = 11.5f),
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFBE123C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (data.customers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))

                CompactBerandaSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari nama nasabah, rekening, atau mantri...",
                    accentColor = category.accentColor,
                    testTag = "beranda_pantauan_sheet_search"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "Daftar Nasabah (${filteredCustomers.size})"
                        } else {
                            "Hasil Pencarian (${filteredCustomers.size} dari ${data.customers.size})"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                    Text(
                        text = "Tunggakan & OS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (data.customers.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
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
                                .size(48.dp)
                                .background(category.containerColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = category.accentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "Tidak Ada Nasabah ${category.title}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Saat ini tidak ada nasabah yang masuk kategori ${category.title} pada cakupan $scopeLabel.",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (filteredCustomers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ditemukan nasabah yang cocok dengan \"$searchQuery\".",
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val pantauanListState = rememberLazyListState()
                val trimmedPantauanQuery = searchQuery.trim()
                LaunchedEffect(trimmedPantauanQuery) {
                    if (pantauanListState.firstVisibleItemIndex > 0) {
                        pantauanListState.scrollToItem(0)
                    }
                }
                val pagedPantauan = rememberLazyPagedItems(
                    items = filteredCustomers,
                    listState = pantauanListState,
                    pageSize = 30,
                    prefetchDistance = 6,
                    resetKey = category to trimmedPantauanQuery
                )
                LazyColumn(
                    state = pantauanListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .testTag("beranda_pantauan_sheet_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(
                        items = pagedPantauan.visibleItems,
                        key = { idx, item -> "${item.noRekening}_${item.namaNasabah}_$idx" }
                    ) { idx, item ->
                        PantauanCustomerCard(
                            index = idx + 1,
                            category = category,
                            item = item,
                            showMantriName = scopeLabel.equals("Unit", ignoreCase = true),
                            formatter = formatter,
                            onClick = { onCustomerClick(item.customer) },
                            modifier = Modifier
                                .animateItem()
                                .testTag("beranda_pantauan_sheet_item_$idx")
                        )
                    }

                    if (pagedPantauan.hasMore) {
                        item(key = "pantauan_sheet_lazy_footer") {
                            LazyLoadingFooterRow(
                                visibleCount = pagedPantauan.visibleItems.size,
                                totalCount = pagedPantauan.totalCount,
                                accentColor = category.accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PantauanCustomerCard(
    index: Int,
    category: PantauanCategory,
    item: BerandaAlertCustomerItem,
    showMantriName: Boolean,
    formatter: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metaParts = buildList {
        if (item.noRekening.isNotBlank()) add(item.noRekening)
        if (item.kolek.isNotBlank() && item.kolek != "-") add(item.kolek)
        if (item.segmen.isNotBlank()) add(item.segmen)
        if (showMantriName && item.namaMantri.isNotBlank() && item.namaMantri != "Blank PN") {
            add(item.namaMantri)
        }
    }

    val isNewSmlOrNpl = category == PantauanCategory.NEW_SML || category == PantauanCategory.NEW_NPL
    val highlightTag = when (category) {
        PantauanCategory.TUSIM -> "Saldo Tabungan: ${formatFullIdr(item.saldoTabungan, formatter)}"
        PantauanCategory.TUCIL -> if (item.umurTunggakanHari > 0) "Umur Tgk: ${item.umurTunggakanHari} hari" else "Tunggakan ringan"
        PantauanCategory.TUNGGAKAN_UNDER_6 -> {
            val ageText = item.lamaPinjamanBulan?.let { "$it bln" } ?: "<6 bln"
            if (item.umurTunggakanHari > 0) "Usia Pinjaman: $ageText • Tgk ${item.umurTunggakanHari} hr" else "Usia Pinjaman: $ageText"
        }
        PantauanCategory.NEW_SML,
        PantauanCategory.NEW_NPL -> ""
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(category.containerColor, CircleShape)
                    .border(1.dp, category.borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$index",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = category.accentColor,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.namaNasabah,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isNewSmlOrNpl) {
                    val orderedTags = buildList {
                        if (item.umurTunggakanHari > 0) add("Tgk ${item.umurTunggakanHari} hr")
                        add("Saldo ${formatFullIdr(item.saldoTabungan, formatter)}")
                        if (item.activityTodayAmount > 0.0) {
                            add("Activity Today ${formatFullIdr(item.activityTodayAmount, formatter)}")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (item.activityTodayAmount > 0.0) Color(0xFFF0FDF4) else category.containerColor,
                        border = BorderStroke(0.8.dp, if (item.activityTodayAmount > 0.0) Color(0xFF86EFAC) else category.borderColor)
                    ) {
                        Text(
                            text = orderedTags.joinToString(" • "),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (item.activityTodayAmount > 0.0) Color(0xFF15803D) else category.accentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = category.containerColor,
                        border = BorderStroke(0.8.dp, category.borderColor)
                    ) {
                        Text(
                            text = highlightTag,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = category.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val tgkText = formatFullIdr(item.totalTunggakan, formatter)
                Text(
                    text = tgkText,
                    fontSize = adaptiveOsFontSize(tgkText, maxSp = 12f),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFBE123C),
                    maxLines = 1
                )
                val osText = formatFullIdr(item.osPinjaman, formatter)
                Text(
                    text = "OS $osText",
                    fontSize = adaptiveOsFontSize(osText, maxSp = 10f),
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569),
                    maxLines = 1
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Lihat detail debitur",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun NotifikasiNasabahBottomSheet(
    customers: List<BerandaNotificationCustomerItem>,
    scopeLabel: String,
    hasUpdateAvailable: Boolean,
    updateVersionTag: String,
    isOfflineMode: Boolean,
    formatter: NumberFormat,
    onOpenUpdateDialog: () -> Unit,
    onRetrySync: () -> Unit,
    onSelectCustomer: (CustomerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember(scopeLabel) { mutableStateOf("") }
    var activeTab by remember(scopeLabel) { mutableStateOf(NotifFilterTab.SEMUA) }

    val dueTodayList = remember(customers) { customers.filter { it.isJatuhTempo } }
    val activityTodayList = remember(customers) { customers.filter { it.isActivityToday } }
    val dueTodayOs = remember(dueTodayList) { dueTodayList.sumOf { it.osPinjaman } }
    val activityTodayMasuk = remember(activityTodayList) { activityTodayList.sumOf { it.activityTodayAmount } }

    val filteredCustomers by remember(customers, activeTab, searchQuery) {
        derivedStateOf {
            val tabFiltered = when (activeTab) {
                NotifFilterTab.SEMUA -> customers
                NotifFilterTab.JATUH_TEMPO -> customers.filter { it.isJatuhTempo }
                NotifFilterTab.ACTIVITY_TODAY -> customers.filter { it.isActivityToday }
            }
            val q = searchQuery.trim()
            if (q.isEmpty()) {
                tabFiltered
            } else {
                tabFiltered.filter { item ->
                    item.namaNasabah.contains(q, ignoreCase = true) ||
                        item.noRekening.contains(q, ignoreCase = true) ||
                        item.namaMantri.contains(q, ignoreCase = true) ||
                        item.segmen.contains(q, ignoreCase = true)
                }
            }
        }
    }

    AnimatedBerandaBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .testTag("beranda_notif_bottom_sheet")
        ) {
            // Header (mirrors RealisasiDetailBottomSheet)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notifikasi Nasabah",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFEBF4FF)
                        ) {
                            Text(
                                text = scopeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF005FAF),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Jumlah Debitur",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${formatter.format(customers.size)} Debitur",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { requestDismiss(null) },
                    modifier = Modifier.testTag("beranda_notif_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup notifikasi nasabah",
                        tint = Color(0xFF475569)
                    )
                }
            }

            if (hasUpdateAvailable || isOfflineMode) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hasUpdateAvailable) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { requestDismiss(onOpenUpdateDialog) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color(0xFF005FAF),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Pembaruan versi ${updateVersionTag.ifBlank { "baru" }} siap diinstal",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1E3A8A),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFF005FAF),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (isOfflineMode) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { requestDismiss(onRetrySync) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mode offline aktif • Ketuk untuk sinkron ulang",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2 Summary Stat Cards (Jatuh Tempo Hari Ini & Rencana Kunjungan)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isJtSelected = activeTab == NotifFilterTab.JATUH_TEMPO
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            activeTab = if (isJtSelected) NotifFilterTab.SEMUA else NotifFilterTab.JATUH_TEMPO
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(
                        width = if (isJtSelected) 1.6.dp else 1.dp,
                        color = if (isJtSelected) Color(0xFF005FAF) else Color(0xFFBFDBFE)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jatuh Tempo",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1D4ED8)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Debitur Jatuh Tempo",
                                    tint = Color(0xFF1D4ED8),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = formatter.format(dueTodayList.size),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1D4ED8)
                                )
                            }
                        }
                        val jtOsText = formatFullIdr(dueTodayOs, formatter)
                        Text(
                            text = jtOsText,
                            fontSize = adaptiveOsFontSize(jtOsText, maxSp = 12.5f),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val isActivitySelected = activeTab == NotifFilterTab.ACTIVITY_TODAY
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            activeTab = if (isActivitySelected) NotifFilterTab.SEMUA else NotifFilterTab.ACTIVITY_TODAY
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFE0F2F1),
                    border = BorderStroke(
                        width = if (isActivitySelected) 1.6.dp else 1.dp,
                        color = if (isActivitySelected) Color(0xFF00796B) else Color(0xFF99F6E4)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Activity Today",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF00796B)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Debitur Activity Today",
                                    tint = Color(0xFF00796B),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = formatter.format(activityTodayList.size),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00796B)
                                )
                            }
                        }
                        val actMasukText = formatFullIdr(activityTodayMasuk, formatter)
                        Text(
                            text = actMasukText,
                            fontSize = adaptiveOsFontSize(actMasukText, maxSp = 12.5f),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (customers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))

                // Single Filter Dropdown Button (always 1 row regardless of filter count)
                var notifFilterExpanded by remember(scopeLabel) { mutableStateOf(false) }
                val activeFilterCount = when (activeTab) {
                    NotifFilterTab.SEMUA -> customers.size
                    NotifFilterTab.JATUH_TEMPO -> dueTodayList.size
                    NotifFilterTab.ACTIVITY_TODAY -> activityTodayList.size
                }
                val isNotifFilterActive = activeTab != NotifFilterTab.SEMUA
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { notifFilterExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beranda_notif_filter_dropdown"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isNotifFilterActive) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                        border = BorderStroke(
                            width = if (notifFilterExpanded || isNotifFilterActive) 1.2.dp else 1.dp,
                            color = if (notifFilterExpanded || isNotifFilterActive) Color(0xFF005FAF) else Color(0xFFCBD5E1)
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
                                contentDescription = "Filter notifikasi",
                                tint = Color(0xFF005FAF),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Filter: ${activeTab.label} ($activeFilterCount)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isNotifFilterActive) Color(0xFF005FAF) else Color(0xFF1E293B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (notifFilterExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = if (isNotifFilterActive) Color(0xFF005FAF) else Color(0xFF64748B),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Anchor DropdownMenu to bottom-right so popup list opens on the right side
                    Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                        DropdownMenu(
                            expanded = notifFilterExpanded,
                            onDismissRequest = { notifFilterExpanded = false },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.widthIn(min = 210.dp)
                        ) {
                        NotifFilterTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val count = when (tab) {
                                NotifFilterTab.SEMUA -> customers.size
                                NotifFilterTab.JATUH_TEMPO -> dueTodayList.size
                                NotifFilterTab.ACTIVITY_TODAY -> activityTodayList.size
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${tab.label} ($count)",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color(0xFF005FAF) else Color(0xFF1E293B)
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Terpilih",
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    activeTab = tab
                                    notifFilterExpanded = false
                                }
                            )
                        }
                    }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                CompactBerandaSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari nama nasabah, rekening, atau mantri...",
                    accentColor = Color(0xFF005FAF),
                    testTag = "beranda_notif_sheet_search"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "Daftar Nasabah (${filteredCustomers.size})"
                        } else {
                            "Hasil Pencarian (${filteredCustomers.size} dari ${customers.size})"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                    Text(
                        text = "OS & Tunggakan",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }

            AnimatedContent(
                targetState = Triple(customers.isEmpty(), filteredCustomers.isEmpty(), activeTab),
                transitionSpec = {
                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 12 })
                        .togetherWith(
                            fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { -it / 16 }
                        )
                },
                label = "notif_list_tab_transition"
            ) { (allEmpty, filteredEmpty, currentTab) ->
                if (allEmpty) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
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
                                    .size(48.dp)
                                    .background(Color(0xFFEBF4FF), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = null,
                                    tint = Color(0xFF005FAF),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Tidak Ada Notifikasi Nasabah",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Belum ada nasabah jatuh tempo hari ini atau Activity Today.",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (filteredEmpty) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "Tidak ditemukan nasabah yang cocok dengan \"$searchQuery\"."
                            } else {
                                "Tidak ada nasabah pada kategori ${currentTab.label}."
                            },
                            fontSize = 12.5.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val notifListState = rememberLazyListState()
                    val notifResetKey = activeTab to searchQuery.trim()
                    LaunchedEffect(notifResetKey) {
                        if (notifListState.firstVisibleItemIndex > 0) {
                            notifListState.scrollToItem(0)
                        }
                    }
                    val pagedNotifs = rememberLazyPagedItems(
                        items = filteredCustomers,
                        listState = notifListState,
                        pageSize = 30,
                        prefetchDistance = 6,
                        resetKey = notifResetKey
                    )
                    LazyColumn(
                        state = notifListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .testTag("beranda_notif_sheet_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(
                            items = pagedNotifs.visibleItems,
                            key = { idx, item -> "${item.noRekening}_${item.namaNasabah}_$idx" }
                        ) { idx, item ->
                            NotifikasiCustomerCard(
                                index = idx + 1,
                                item = item,
                                showMantriName = scopeLabel.equals("Unit", ignoreCase = true),
                                formatter = formatter,
                                onClick = { requestDismiss { onSelectCustomer(item.customer) } },
                                modifier = Modifier
                                    .animateItem()
                                    .testTag("beranda_notif_sheet_item_$idx")
                            )
                        }

                        if (pagedNotifs.hasMore) {
                            item(key = "notif_sheet_lazy_footer") {
                                LazyLoadingFooterRow(
                                    visibleCount = pagedNotifs.visibleItems.size,
                                    totalCount = pagedNotifs.totalCount
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotifikasiCustomerCard(
    index: Int,
    item: BerandaNotificationCustomerItem,
    showMantriName: Boolean,
    formatter: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metaParts = buildList {
        if (item.noRekening.isNotBlank()) add(item.noRekening)
        if (item.kolek.isNotBlank() && item.kolek != "-") add(item.kolek)
        if (item.segmen.isNotBlank()) add(item.segmen)
        if (showMantriName && item.namaMantri.isNotBlank() && item.namaMantri != "Blank PN") {
            add(item.namaMantri)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(Color(0xFFDBEAFE), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$index",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF005FAF),
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.namaNasabah,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" • "),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF64748B),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val osText = formatFullIdr(item.osPinjaman, formatter)
                        Text(
                            text = osText,
                            fontSize = adaptiveOsFontSize(osText, maxSp = 12f),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0051B0),
                            maxLines = 1
                        )
                        if (item.totalTunggakan > 0.0) {
                            val tgkText = formatFullIdr(item.totalTunggakan, formatter)
                            Text(
                                text = "Tgk: $tgkText",
                                fontSize = adaptiveOsFontSize(tgkText, maxSp = 10f),
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFBE123C),
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = "Lancar",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF059669),
                                maxLines = 1
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (item.isJatuhTempo) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(0.8.dp, Color(0xFFBFDBFE))
                        ) {
                            Text(
                                text = if (item.npd.isNotBlank()) "Jatuh Tempo Tgl ${item.npd}" else "Jatuh Tempo",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (item.isActivityToday) {
                        val masukText = if (item.activityTodayAmount > 0.0) {
                            formatFullIdr(item.activityTodayAmount, formatter)
                        } else {
                            item.activityTodayRaw.ifBlank { "-" }
                        }
                        val selisih = item.totalTunggakan - item.activityTodayAmount
                        val (statusLabel, statusBg, statusBorder, statusTextColor) = when {
                            item.totalTunggakan <= 0.0 -> Quadruple(
                                "Tanpa Tgk",
                                Color(0xFFECFDF5),
                                Color(0xFFA7F3D0),
                                Color(0xFF047857)
                            )
                            selisih > 0.0 -> Quadruple(
                                "Kurang ${formatFullIdr(selisih, formatter)}",
                                Color(0xFFFFF1F2),
                                Color(0xFFFECDD3),
                                Color(0xFFBE123C)
                            )
                            selisih < 0.0 -> Quadruple(
                                "Tutup Tgk (+${formatFullIdr(-selisih, formatter)})",
                                Color(0xFFECFDF5),
                                Color(0xFFA7F3D0),
                                Color(0xFF047857)
                            )
                            else -> Quadruple(
                                "Tutup Tgk",
                                Color(0xFFECFDF5),
                                Color(0xFFA7F3D0),
                                Color(0xFF047857)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE0F2F1),
                            border = BorderStroke(0.8.dp, Color(0xFF99F6E4))
                        ) {
                            Text(
                                text = "Activity Today",
                                fontSize = 9.2.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00796B),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFDCFCE7),
                            border = BorderStroke(0.8.dp, Color(0xFF86EFAC))
                        ) {
                            Text(
                                text = masukText,
                                fontSize = 9.2.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusBg,
                            border = BorderStroke(0.8.dp, statusBorder)
                        ) {
                            Text(
                                text = statusLabel,
                                fontSize = 9.2.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusTextColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun CompactHealthTrendHeroChart(
    points: List<MonthlyKolekTrendPoint>,
    selectedMonthIndex: Int,
    onSelectMonthIndex: (Int) -> Unit,
    scopeLabel: String,
    formatter: NumberFormat
) {
    val smlColor = Color(0xFFFCD34D)
    val nplColor = Color(0xFFFB7185)

    val validPoints = remember(points) { points.filter { it.hasData } }
    val activeIdx = if (selectedMonthIndex in points.indices && points[selectedMonthIndex].hasData) {
        selectedMonthIndex
    } else {
        points.indexOfLast { it.hasData }
    }

    var lineAnimKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(scopeLabel, validPoints.size) {
        lineAnimKey++
    }
    val lineProgress by animateFloatAsState(
        targetValue = if (lineAnimKey >= 0) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "compact_hero_health_progress"
    )

    val rawMaxPct = remember(validPoints) {
        validPoints.maxOfOrNull { maxOf(it.smlPct, it.nplPct) } ?: 0.0
    }
    val yMaxPct = remember(rawMaxPct) {
        val scaled = (rawMaxPct * 1.22).coerceAtLeast(1.0)
        when {
            scaled <= 2.0 -> 2.0
            scaled <= 5.0 -> kotlin.math.ceil(scaled)
            else -> kotlin.math.ceil(scaled / 2.0) * 2.0
        }
    }

    val yAxisWidth = 32.dp
    val yAxisGap = 2.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (validPoints.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .padding(start = 12.dp)
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada data historis SML & NPL untuk periode ini.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(yAxisWidth)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", yMaxPct)}%",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", yMaxPct * 0.5)}%",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                    Text(
                        text = "0%",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(yAxisGap))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("beranda_health_line_chart_canvas")
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty() && size.width > 0) {
                                    val padPx = 6.dp.toPx()
                                    val plotW = (size.width.toFloat() - padPx * 2f).coerceAtLeast(1f)
                                    val idx = if (points.size == 1) {
                                        0
                                    } else {
                                        val step = plotW / (points.size - 1).toFloat()
                                        kotlin.math.round((offset.x - padPx) / step).toInt()
                                            .coerceIn(0, points.lastIndex)
                                    }
                                    onSelectMonthIndex(idx)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val topPad = 10.dp.toPx()
                        val bottomPad = 6.dp.toPx()
                        val leftPad = 6.dp.toPx()
                        val rightPad = 6.dp.toPx()
                        val chartH = (h - topPad - bottomPad).coerceAtLeast(12f)
                        val plotW = (w - leftPad - rightPad).coerceAtLeast(12f)
                        val bottomY = topPad + chartH

                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (g in 0..2) {
                            val gy = topPad + (chartH / 2f) * g
                            drawLine(
                                color = Color.White.copy(alpha = if (g == 2) 0.30f else 0.14f),
                                start = Offset(leftPad, gy),
                                end = Offset(w - rightPad, gy),
                                strokeWidth = 0.9.dp.toPx(),
                                pathEffect = if (g < 2) dashEffect else null
                            )
                        }

                        fun xAt(index: Int): Float {
                            return if (points.size <= 1) {
                                leftPad + plotW * 0.5f
                            } else {
                                leftPad + (index.toFloat() / (points.size - 1).toFloat()) * plotW
                            }
                        }

                        fun yAt(pct: Double): Float {
                            val ratio = (pct / yMaxPct).toFloat().coerceIn(0f, 1f)
                            return bottomY - (ratio * chartH * lineProgress)
                        }

                        if (selectedMonthIndex in points.indices) {
                            val selX = xAt(selectedMonthIndex)
                            drawLine(
                                color = Color.White.copy(alpha = 0.45f),
                                start = Offset(selX, topPad),
                                end = Offset(selX, bottomY),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        fun drawSeries(
                            color: Color,
                            selector: (MonthlyKolekTrendPoint) -> Double
                        ) {
                            val coords = points.mapIndexedNotNull { idx, pt ->
                                if (!pt.hasData) null else idx to Offset(xAt(idx), yAt(selector(pt)))
                            }
                            if (coords.isEmpty()) return

                            if (coords.size >= 2) {
                                val linePath = Path()
                                val fillPath = Path()
                                linePath.moveTo(coords[0].second.x, coords[0].second.y)
                                fillPath.moveTo(coords[0].second.x, bottomY)
                                fillPath.lineTo(coords[0].second.x, coords[0].second.y)
                                for (i in 0 until coords.lastIndex) {
                                    val p1 = coords[i].second
                                    val p2 = coords[i + 1].second
                                    val midX = (p1.x + p2.x) * 0.5f
                                    linePath.cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                                    fillPath.cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                                }
                                fillPath.lineTo(coords.last().second.x, bottomY)
                                fillPath.close()

                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0.02f)),
                                        startY = topPad,
                                        endY = bottomY
                                    )
                                )
                                drawPath(
                                    path = linePath,
                                    color = Color(0xFF003B73).copy(alpha = 0.50f),
                                    style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = linePath,
                                    color = color,
                                    style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }

                            val dotR = 2.8.dp.toPx()
                            coords.forEach { (idx, ptOffset) ->
                                val isNodeActive = idx == activeIdx
                                val outerR = if (isNodeActive) dotR + 1.8.dp.toPx() else dotR
                                if (isNodeActive) {
                                    drawCircle(
                                        color = color.copy(alpha = 0.26f),
                                        radius = outerR + 3.dp.toPx(),
                                        center = ptOffset
                                    )
                                }
                                drawCircle(color = Color(0xFF003B73), radius = outerR + 0.8.dp.toPx(), center = ptOffset)
                                drawCircle(color = color, radius = outerR, center = ptOffset)
                                drawCircle(color = Color.White, radius = (outerR * 0.42f).coerceAtLeast(1.2.dp.toPx()), center = ptOffset)
                            }
                        }

                        drawSeries(color = smlColor) { it.smlPct }
                        drawSeries(color = nplColor) { it.nplPct }
                    }
                }
            }

            // Month X-Axis Labels (Jan - Des) aligned flush with plot area
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(yAxisWidth + yAxisGap))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEachIndexed { idx, pt ->
                        val isActive = idx == activeIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isActive && selectedMonthIndex != -1) Color.White.copy(alpha = 0.18f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectMonthIndex(idx) }
                                .testTag("beranda_health_month_label_$idx")
                        ) {
                            Text(
                                text = pt.shortLabel,
                                fontSize = 7.5.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                color = when {
                                    isActive -> Color.White
                                    pt.hasData -> Color.White.copy(alpha = 0.82f)
                                    else -> Color.White.copy(alpha = 0.46f)
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun PortfolioHealthLineChartContent(
    points: List<MonthlyKolekTrendPoint>,
    selectedPeriodMonths: Int,
    selectedMonthIndex: Int,
    onSelectMonthIndex: (Int) -> Unit,
    activeFocus: KolekTrendFocus,
    onSelectFocus: (KolekTrendFocus) -> Unit,
    scopeLabel: String,
    formatter: NumberFormat
) {
    val smlColor = Color(0xFFD97706)
    val nplColor = Color(0xFFE11D48)

    val validPoints = remember(points) { points.filter { it.hasData } }
    val activeIdx = if (selectedMonthIndex in points.indices && points[selectedMonthIndex].hasData) {
        selectedMonthIndex
    } else {
        points.indexOfLast { it.hasData }
    }
    val currentPoint = points.getOrNull(activeIdx)
    val prevPoint = remember(points, activeIdx) {
        if (activeIdx > 0) {
            (activeIdx - 1 downTo 0).firstNotNullOfOrNull { i ->
                points[i].takeIf { it.hasData }
            }
        } else null
    }

    val smlDelta = if (currentPoint != null && prevPoint != null) currentPoint.smlPct - prevPoint.smlPct else null
    val nplDelta = if (currentPoint != null && prevPoint != null) currentPoint.nplPct - prevPoint.nplPct else null
    val smlOsDelta = if (currentPoint != null && prevPoint != null) currentPoint.smlOs - prevPoint.smlOs else null
    val nplOsDelta = if (currentPoint != null && prevPoint != null) currentPoint.nplOs - prevPoint.nplOs else null

    var lineAnimKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedPeriodMonths, scopeLabel, validPoints.size) {
        lineAnimKey++
    }
    val lineProgress by animateFloatAsState(
        targetValue = if (lineAnimKey >= 0) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "portfolio_health_line_progress"
    )

    val rawMaxPct = remember(validPoints, activeFocus) {
        validPoints.maxOfOrNull { pt ->
            when (activeFocus) {
                KolekTrendFocus.SML -> pt.smlPct
                KolekTrendFocus.NPL -> pt.nplPct
                KolekTrendFocus.ALL -> maxOf(pt.smlPct, pt.nplPct)
            }
        } ?: 0.0
    }
    val yMaxPct = remember(rawMaxPct) {
        val scaled = (rawMaxPct * 1.22).coerceAtLeast(1.0)
        when {
            scaled <= 2.0 -> 2.0
            scaled <= 5.0 -> kotlin.math.ceil(scaled)
            else -> kotlin.math.ceil(scaled / 2.0) * 2.0
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = if (currentPoint != null) {
                "Rasio vs OS • ${currentPoint.fullLabel} • $scopeLabel"
            } else {
                "Rasio SML & NPL ($selectedPeriodMonths Bln) • $scopeLabel"
            },
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF64748B),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Interactive SML & NPL Metric Headers (tap to highlight/isolate a line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HealthMetricSummaryHeader(
                label = "SML",
                pctText = "${String.format(Locale.US, "%.2f", currentPoint?.smlPct ?: 0.0)}%",
                osText = formatFullIdr(currentPoint?.smlOs ?: 0.0, formatter),
                debCount = currentPoint?.smlDeb ?: 0,
                deltaPct = smlDelta,
                deltaOs = smlOsDelta,
                accentColor = smlColor,
                isFocused = activeFocus == KolekTrendFocus.ALL || activeFocus == KolekTrendFocus.SML,
                isExplicitlySelected = activeFocus == KolekTrendFocus.SML,
                formatter = formatter,
                onClick = { onSelectFocus(KolekTrendFocus.SML) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("health_metric_sml")
            )

            HealthMetricSummaryHeader(
                label = "NPL",
                pctText = "${String.format(Locale.US, "%.2f", currentPoint?.nplPct ?: 0.0)}%",
                osText = formatFullIdr(currentPoint?.nplOs ?: 0.0, formatter),
                debCount = currentPoint?.nplDeb ?: 0,
                deltaPct = nplDelta,
                deltaOs = nplOsDelta,
                accentColor = nplColor,
                isFocused = activeFocus == KolekTrendFocus.ALL || activeFocus == KolekTrendFocus.NPL,
                isExplicitlySelected = activeFocus == KolekTrendFocus.NPL,
                formatter = formatter,
                onClick = { onSelectFocus(KolekTrendFocus.NPL) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("health_metric_npl")
            )
        }

        // Selected Month Inline Detail Banner (when user taps a specific month)
        val tappedPoint = points.getOrNull(selectedMonthIndex)
        AnimatedVisibility(
            visible = tappedPoint != null,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            tappedPoint?.let { pt ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pt.hasData) {
                            "${pt.fullLabel}: SML ${String.format(Locale.US, "%.2f", pt.smlPct)}% (${formatFullIdr(pt.smlOs, formatter)}) • NPL ${String.format(Locale.US, "%.2f", pt.nplPct)}% (${formatFullIdr(pt.nplOs, formatter)})"
                        } else {
                            "${pt.fullLabel}: Belum ada data posisi OS tercatat"
                        },
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF334155),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (validPoints.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada data historis SML & NPL untuk periode ini.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            // Dual Line Chart Canvas with Y-Axis % Labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                    Column(
                        modifier = Modifier
                            .width(34.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", yMaxPct)}%",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8)
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", yMaxPct * 0.5)}%",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8)
                        )
                        Text(
                            text = "0%",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("beranda_health_line_chart_canvas")
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    if (points.isNotEmpty() && size.width > 0) {
                                        val padPx = 8.dp.toPx()
                                        val plotW = (size.width.toFloat() - padPx * 2f).coerceAtLeast(1f)
                                        val idx = if (points.size == 1) {
                                            0
                                        } else {
                                            val step = plotW / (points.size - 1).toFloat()
                                            kotlin.math.round((offset.x - padPx) / step).toInt()
                                                .coerceIn(0, points.lastIndex)
                                        }
                                        onSelectMonthIndex(idx)
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val topPad = 10.dp.toPx()
                            val bottomPad = 10.dp.toPx()
                            val leftPad = 8.dp.toPx()
                            val rightPad = 8.dp.toPx()
                            val chartH = (h - topPad - bottomPad).coerceAtLeast(12f)
                            val plotW = (w - leftPad - rightPad).coerceAtLeast(12f)
                            val bottomY = topPad + chartH

                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            for (g in 0..2) {
                                val gy = topPad + (chartH / 2f) * g
                                drawLine(
                                    color = Color(0xFFE2E8F0),
                                    start = Offset(leftPad, gy),
                                    end = Offset(w - rightPad, gy),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = if (g < 2) dashEffect else null
                                )
                            }

                            fun xAt(index: Int): Float {
                                return if (points.size <= 1) {
                                    leftPad + plotW * 0.5f
                                } else {
                                    leftPad + (index.toFloat() / (points.size - 1).toFloat()) * plotW
                                }
                            }

                            fun yAt(pct: Double): Float {
                                val ratio = (pct / yMaxPct).toFloat().coerceIn(0f, 1f)
                                return bottomY - (ratio * chartH * lineProgress)
                            }

                            if (selectedMonthIndex in points.indices) {
                                val selX = xAt(selectedMonthIndex)
                                drawLine(
                                    color = Color(0xFF94A3B8).copy(alpha = 0.5f),
                                    start = Offset(selX, topPad),
                                    end = Offset(selX, bottomY),
                                    strokeWidth = 1.2.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }

                            fun drawSeries(
                                color: Color,
                                isHighlighted: Boolean,
                                selector: (MonthlyKolekTrendPoint) -> Double
                            ) {
                                val seriesAlpha = if (isHighlighted) 1f else 0.22f
                                val strokePx = if (isHighlighted) 2.6.dp.toPx() else 1.8.dp.toPx()

                                val coords = points.mapIndexedNotNull { idx, pt ->
                                    if (!pt.hasData) null else idx to Offset(xAt(idx), yAt(selector(pt)))
                                }
                                if (coords.isEmpty()) return

                                if (coords.size >= 2) {
                                    val linePath = Path()
                                    val fillPath = Path()
                                    linePath.moveTo(coords[0].second.x, coords[0].second.y)
                                    fillPath.moveTo(coords[0].second.x, bottomY)
                                    fillPath.lineTo(coords[0].second.x, coords[0].second.y)

                                    for (i in 0 until coords.lastIndex) {
                                        val p1 = coords[i].second
                                        val p2 = coords[i + 1].second
                                        val midX = (p1.x + p2.x) * 0.5f
                                        linePath.cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                                        fillPath.cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                                    }

                                    fillPath.lineTo(coords.last().second.x, bottomY)
                                    fillPath.close()

                                    if (isHighlighted) {
                                        drawPath(
                                            path = fillPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    color.copy(alpha = 0.16f),
                                                    color.copy(alpha = 0.01f)
                                                ),
                                                startY = topPad,
                                                endY = bottomY
                                            )
                                        )
                                    }

                                    drawPath(
                                        path = linePath,
                                        color = color.copy(alpha = seriesAlpha),
                                        style = Stroke(
                                            width = strokePx,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }

                                val defaultDotR = if (points.size <= 6) 3.8.dp.toPx() else 3.dp.toPx()
                                coords.forEach { (idx, ptOffset) ->
                                    val isNodeActive = idx == activeIdx
                                    val outerR = if (isNodeActive && isHighlighted) defaultDotR + 2.dp.toPx() else defaultDotR
                                    if (isNodeActive && isHighlighted) {
                                        drawCircle(
                                            color = color.copy(alpha = 0.20f),
                                            radius = outerR + 4.dp.toPx(),
                                            center = ptOffset
                                        )
                                    }
                                    drawCircle(
                                        color = color.copy(alpha = seriesAlpha),
                                        radius = outerR,
                                        center = ptOffset
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = seriesAlpha),
                                        radius = (outerR * 0.45f).coerceAtLeast(1.4.dp.toPx()),
                                        center = ptOffset
                                    )
                                }
                            }

                            // Draw SML first, then NPL in front
                            drawSeries(
                                color = smlColor,
                                isHighlighted = activeFocus == KolekTrendFocus.ALL || activeFocus == KolekTrendFocus.SML
                            ) { it.smlPct }

                            drawSeries(
                                color = nplColor,
                                isHighlighted = activeFocus == KolekTrendFocus.ALL || activeFocus == KolekTrendFocus.NPL
                            ) { it.nplPct }
                        }
                    }
                }

                // Month X-Axis Labels aligned with canvas plot area
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEachIndexed { idx, pt ->
                        val isActive = idx == activeIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectMonthIndex(idx) }
                                .testTag("beranda_health_month_label_$idx")
                        ) {
                            Text(
                                text = pt.shortLabel,
                                fontSize = if (points.size <= 6) 10.sp else 8.5.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isActive) Color(0xFF0F172A) else if (pt.hasData) Color(0xFF64748B) else Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun HealthMetricSummaryHeader(
    label: String,
    pctText: String,
    osText: String,
    debCount: Int,
    deltaPct: Double?,
    deltaOs: Double?,
    accentColor: Color,
    isFocused: Boolean,
    isExplicitlySelected: Boolean,
    formatter: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isExplicitlySelected) accentColor.copy(alpha = 0.08f) else Color(0xFFF8FAFC),
        border = BorderStroke(
            width = if (isExplicitlySelected) 1.5.dp else 1.dp,
            color = if (isExplicitlySelected) accentColor.copy(alpha = 0.65f) else Color(0xFFE2E8F0)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = accentColor.copy(alpha = if (isFocused) 1f else 0.35f),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFocused) Color(0xFF0F172A) else Color(0xFF94A3B8)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Debitur",
                        tint = accentColor.copy(alpha = if (isFocused) 0.9f else 0.4f),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = formatter.format(debCount),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155),
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pctText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor.copy(alpha = if (isFocused) 1f else 0.45f),
                    maxLines = 1
                )

                if (deltaPct != null && abs(deltaPct) >= 0.05) {
                    val isDown = deltaPct < 0.0
                    val deltaColor = if (isDown) Color(0xFF059669) else Color(0xFFE11D48)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = deltaColor.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (isDown) {
                                    Icons.AutoMirrored.Filled.TrendingDown
                                } else {
                                    Icons.AutoMirrored.Filled.TrendingUp
                                },
                                contentDescription = if (isDown) "Turun" else "Naik",
                                tint = deltaColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", abs(deltaPct))}%",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = deltaColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = osText,
                    fontSize = adaptiveOsFontSize(osText, maxSp = 9.8f, minSp = 7.4f),
                    letterSpacing = (-0.25).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF334155),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (deltaOs != null && abs(deltaOs) >= 1.0) {
                    val isOsDown = deltaOs < 0.0
                    val deltaOsColor = if (isOsDown) Color(0xFF059669) else Color(0xFFE11D48)
                    val deltaOsText = "Rp ${formatDoubleClean(abs(deltaOs), formatter)}"
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        modifier = Modifier.testTag("health_metric_delta_os_${label.lowercase(Locale.US)}"),
                        shape = RoundedCornerShape(999.dp),
                        color = deltaOsColor.copy(alpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (isOsDown) {
                                    Icons.Default.ArrowDownward
                                } else {
                                    Icons.Default.ArrowUpward
                                },
                                contentDescription = if (isOsDown) "Selisih turun" else "Selisih naik",
                                tint = deltaOsColor,
                                modifier = Modifier.size(9.5.dp)
                            )
                            Text(
                                text = deltaOsText,
                                fontSize = adaptiveOsFontSize(deltaOsText, maxSp = 8.8f, minSp = 7.0f),
                                letterSpacing = (-0.25).sp,
                                fontWeight = FontWeight.Bold,
                                color = deltaOsColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BerandaDebtorCountBadge(
    countText: String,
    accentColor: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 10.dp,
    fontSize: TextUnit = 10.sp,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 2.dp,
    showCheckWhenZero: Boolean = false,
    isZero: Boolean = false
) {
    val badgeBg = if (showCheckWhenZero && isZero) Color(0xFFDCFCE7) else accentColor
    val badgeFg = if (showCheckWhenZero && isZero) Color(0xFF15803D) else Color.White
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = badgeBg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = if (showCheckWhenZero && isZero) Icons.Default.Check else Icons.Default.Person,
                contentDescription = contentDescription,
                tint = badgeFg,
                modifier = Modifier.size(iconSize)
            )
            Text(
                text = countText,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = badgeFg,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun CompactBerandaSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(
            width = if (isFocused) 1.3.dp else 1.dp,
            color = if (isFocused) accentColor else Color(0xFFE2E8F0)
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
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 11.5.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    interactionSource = interactionSource,
                    cursorBrush = SolidColor(accentColor),
                    textStyle = TextStyle(
                        fontSize = 12.sp,
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") },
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
}

@Composable
private fun BerandaPipelineMiniChip(
    label: String,
    countText: String,
    hasValue: Boolean,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (hasValue) containerColor else Color(0xFFF1F5F9),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (hasValue) accentColor.copy(alpha = 0.25f) else Color(0xFFE2E8F0)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (hasValue) Color(0xFF475569) else Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(2.5.dp))
            Text(
                text = countText,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (hasValue) accentColor else Color(0xFF94A3B8),
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun BerandaPriorityAlertCard(
    title: String,
    osText: String,
    debText: String,
    hasDebtors: Boolean,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBg = if (hasDebtors) containerColor else Color(0xFFF8FAFC)
    val activeBorder = if (hasDebtors) borderColor else Color(0xFFE2E8F0)
    val barColor = if (hasDebtors) accentColor else Color(0xFFCBD5E1)
    val titleColor = if (hasDebtors) accentColor else Color(0xFF64748B)
    val osColor = if (hasDebtors) Color(0xFF0F172A) else Color(0xFF94A3B8)

    Surface(
        modifier = modifier
            .heightIn(min = 58.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = activeBg,
        shadowElevation = if (hasDebtors) 1.5.dp else 0.dp,
        border = BorderStroke(1.dp, activeBorder)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(barColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    BerandaDebtorCountBadge(
                        countText = debText,
                        accentColor = if (hasDebtors) accentColor else Color(0xFF94A3B8),
                        contentDescription = "Debitur $title",
                        iconSize = 9.dp,
                        fontSize = 9.5.sp,
                        horizontalPadding = 5.5.dp,
                        verticalPadding = 2.dp,
                        showCheckWhenZero = true,
                        isZero = !hasDebtors
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = osText,
                        fontSize = adaptiveOsFontSize(osText, maxSp = 13f, minSp = 10.2f),
                        lineHeight = 15.sp,
                        letterSpacing = (-0.2).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = osColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Lihat $title",
                        tint = if (hasDebtors) accentColor else Color(0xFF94A3B8),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BerandaAlertMiniCard(
    title: String,
    osText: String,
    debText: String,
    hasDebtors: Boolean,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBg = if (hasDebtors) containerColor else Color(0xFFF8FAFC)
    val activeBorder = if (hasDebtors) borderColor else Color(0xFFE2E8F0)
    val titleColor = if (hasDebtors) accentColor else Color(0xFF64748B)
    val osColor = if (hasDebtors) Color(0xFF0F172A) else Color(0xFF94A3B8)

    Surface(
        modifier = modifier
            .heightIn(min = 60.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = activeBg,
        shadowElevation = if (hasDebtors) 1.dp else 0.dp,
        border = BorderStroke(1.dp, activeBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                )
                BerandaDebtorCountBadge(
                    countText = debText,
                    accentColor = if (hasDebtors) accentColor else Color(0xFF94A3B8),
                    contentDescription = "Debitur $title",
                    iconSize = 8.5.dp,
                    fontSize = 9.sp,
                    horizontalPadding = 5.dp,
                    verticalPadding = 1.5.dp,
                    showCheckWhenZero = true,
                    isZero = !hasDebtors
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = osText,
                    fontSize = adaptiveOsFontSize(osText, maxSp = 12f, minSp = 9.5f),
                    lineHeight = 14.sp,
                    letterSpacing = (-0.2).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = osColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Lihat $title",
                    tint = if (hasDebtors) accentColor else Color(0xFF94A3B8),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun BerandaWideAlertCard(
    title: String,
    subtitle: String,
    osText: String,
    debText: String,
    hasDebtors: Boolean,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBg = if (hasDebtors) containerColor else Color(0xFFF8FAFC)
    val activeBorder = if (hasDebtors) borderColor else Color(0xFFE2E8F0)
    val titleColor = if (hasDebtors) accentColor else Color(0xFF64748B)
    val osColor = if (hasDebtors) Color(0xFF0F172A) else Color(0xFF94A3B8)

    Surface(
        modifier = modifier
            .heightIn(min = 54.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = activeBg,
        shadowElevation = if (hasDebtors) 1.dp else 0.dp,
        border = BorderStroke(1.dp, activeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (hasDebtors) Color(0xFF64748B) else Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = osText,
                    fontSize = adaptiveOsFontSize(osText, maxSp = 12.2f, minSp = 9.8f),
                    fontWeight = FontWeight.ExtraBold,
                    color = osColor,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                BerandaDebtorCountBadge(
                    countText = debText,
                    accentColor = if (hasDebtors) accentColor else Color(0xFF94A3B8),
                    contentDescription = "Debitur $title",
                    iconSize = 8.5.dp,
                    fontSize = 9.sp,
                    horizontalPadding = 5.dp,
                    verticalPadding = 1.5.dp,
                    showCheckWhenZero = true,
                    isZero = !hasDebtors
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Lihat $title",
                tint = if (hasDebtors) accentColor else Color(0xFF94A3B8),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun normalizeBerandaCif(rawCif: String): String {
    var str = rawCif.trim().uppercase()
    if (str.startsWith("CIF")) str = str.substring(3).trim()
    if (str.startsWith("-")) str = str.substring(1).trim()
    return str.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
}

private fun resolveBerandaDailyCustomer(
    cust: CustomerEntity,
    dailyMap: Map<String, CustomerEntity>
): CustomerEntity? {
    if (dailyMap.isEmpty()) return null
    val rawRek = cust.noRekening.trim()
    val cleanRek = rawRek.filter { it.isDigit() }
    val noZeroRek = cleanRek.trimStart('0')
    val formatted15 = com.example.data.network.SpreadsheetService.formatRekening15(rawRek)
    return dailyMap[rawRek]
        ?: (if (cleanRek.isNotBlank()) dailyMap[cleanRek] else null)
        ?: (if (noZeroRek.isNotBlank()) dailyMap[noZeroRek] else null)
        ?: (if (formatted15.isNotBlank()) dailyMap[formatted15] else null)
}

private fun classifyBerandaKolekGroup(kolek: String): String {
    val k = kolek.trim().uppercase()
    if (k.isBlank()) return ""
    return when {
        k == "KL" || k.contains("KURANG") || k == "D" || k.contains("DIRAGUKAN") ||
            k == "M" || k.contains("MACET") || k == "3" || k == "4" || k == "5" || k == "NPL" -> "NPL"
        k.startsWith("SML") || k.contains("DPK") || k == "2" -> "SML"
        k == "L" || k == "LANCAR" || k == "1" || (k.contains("LANCAR") && !k.contains("KURANG")) -> "LANCAR"
        else -> ""
    }
}

private fun formatReadableBerandaKolek(raw: String, fallback: String): String {
    val clean = raw.trim()
    if (clean.isBlank() || clean == "-") return fallback
    val k = clean.uppercase()
    return when {
        k == "L" || k == "LANCAR" || k == "1" || (k.contains("LANCAR") && !k.contains("KURANG")) -> "Lancar"
        k == "SML1" || k == "SML 1" || k == "SML-1" || k == "2.1" || k.contains("DPK1") || k.contains("DPK 1") || k.contains("1-30") -> "SML1"
        k == "SML2" || k == "SML 2" || k == "SML-2" || k == "2.2" || k.contains("DPK2") || k.contains("DPK 2") || k.contains("31-60") -> "SML2"
        k == "SML3" || k == "SML 3" || k == "SML-3" || k == "2.3" || k.contains("DPK3") || k.contains("DPK 3") || k.contains("61-90") -> "SML3"
        k == "SML" || k == "DPK" || k == "2" -> "SML"
        k == "KL" || k == "3" || k.contains("KURANG") -> "Kurang Lancar"
        k == "D" || k == "4" || k.contains("DIRAGUKAN") || k.contains("DIRAGKAN") -> "Diragukan"
        k == "M" || k == "5" || k.contains("MACET") -> "Macet"
        k == "NPL" -> "NPL"
        else -> clean
    }
}

private fun isNonLancarBerandaKolek(kolek: String): Boolean {
    val k = kolek.trim().uppercase()
    return k.startsWith("SML") || k.contains("DPK") || k == "2" ||
        k == "KL" || k.contains("KURANG") || k == "D" || k.contains("DIRAGUKAN") ||
        k == "M" || k.contains("MACET") || k == "3" || k == "4" || k == "5" || k == "NPL"
}

private fun formatFullIdr(value: Double, formatter: NumberFormat): String {
    if (value <= 0.0) return "Rp 0"
    return "Rp ${formatDoubleClean(value, formatter)}"
}

private fun formatSignedFullIdr(value: Double, formatter: NumberFormat): String {
    if (abs(value) < 0.5) return "Rp 0"
    val formatted = formatDoubleClean(abs(value), formatter)
    return if (value < 0.0) "-Rp $formatted" else "Rp $formatted"
}

private fun formatCompactIdr(value: Double): String {
    val absVal = abs(value)
    if (absVal < 0.5) return "0"
    val sign = if (value < -0.5) "-" else ""
    return when {
        absVal >= 1_000_000_000.0 -> {
            val v = absVal / 1_000_000_000.0
            val rounded = kotlin.math.round(v * 10.0) / 10.0
            if (abs(rounded - rounded.toInt()) < 0.05) {
                "$sign${rounded.toInt()}M"
            } else {
                "$sign${String.format(Locale.US, "%.1f", rounded).replace('.', ',')}M"
            }
        }
        absVal >= 1_000_000.0 -> {
            val v = absVal / 1_000_000.0
            val rounded = kotlin.math.round(v * 10.0) / 10.0
            if (rounded >= 100.0 || abs(rounded - rounded.toInt()) < 0.05) {
                "$sign${kotlin.math.round(rounded).toInt()}jt"
            } else {
                "$sign${String.format(Locale.US, "%.1f", rounded).replace('.', ',')}jt"
            }
        }
        absVal >= 1_000.0 -> "$sign${kotlin.math.round(absVal / 1_000.0).toInt()}rb"
        else -> "$sign${absVal.toInt()}"
    }
}

private fun niceChartCeiling(value: Double): Double {
    if (value <= 0.0) return 1.0
    val exp = kotlin.math.floor(kotlin.math.log10(value))
    val base = Math.pow(10.0, exp)
    val frac = value / base
    val niceFrac = when {
        frac <= 1.0 -> 1.0
        frac <= 1.5 -> 1.5
        frac <= 2.0 -> 2.0
        frac <= 2.5 -> 2.5
        frac <= 3.0 -> 3.0
        frac <= 4.0 -> 4.0
        frac <= 5.0 -> 5.0
        frac <= 6.0 -> 6.0
        frac <= 8.0 -> 8.0
        else -> 10.0
    }
    return niceFrac * base
}

private fun adaptiveOsFontSize(text: String, maxSp: Float = 10f, minSp: Float = 8.2f): TextUnit {
    return when {
        text.length >= 18 -> (maxSp - 2.0f).coerceAtLeast(minSp).sp
        text.length >= 15 -> (maxSp - 1.3f).coerceAtLeast(minSp).sp
        text.length >= 12 -> (maxSp - 0.6f).coerceAtLeast(minSp).sp
        else -> maxSp.sp
    }
}

private fun formatShortDisplayDate(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return ""
    val parts = clean.split("/", "-", ".").filter { it.isNotBlank() }
    if (parts.size >= 3) {
        val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
        val day = if (parts[0].length == 4) parts[2].toIntOrNull() else parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        if (day != null && month != null && month in 1..12) {
            return "$day ${monthNames[month - 1]}"
        }
    }
    return clean
}

private fun calculateKolekSummaryFromList(customers: List<com.example.data.model.CustomerEntity>): KolekSummaryData {
    var lOs = 0.0; var lDeb = 0
    var sOs = 0.0; var sDeb = 0
    var nOs = 0.0; var nDeb = 0
    var oOs = 0.0; var oDeb = 0

    for (cust in customers) {
        val k = cust.kolek.trim().uppercase()
        when {
            k == "KL" || k.contains("KURANG") || k == "D" || k.contains("DIRAGUKAN") ||
                k == "M" || k.contains("MACET") || k == "3" || k == "4" || k == "5" || k == "NPL" -> {
                nOs += cust.osPinjaman
                nDeb++
            }
            k.startsWith("SML") || k.contains("DPK") || k == "2" -> {
                sOs += cust.osPinjaman
                sDeb++
            }
            k == "L" || k == "LANCAR" || k == "1" || (k.contains("LANCAR") && !k.contains("KURANG")) -> {
                lOs += cust.osPinjaman
                lDeb++
            }
            else -> {
                oOs += cust.osPinjaman
                oDeb++
            }
        }
    }
    return KolekSummaryData(
        lancar = UnitSummaryData(lOs, lDeb),
        sml = UnitSummaryData(sOs, sDeb),
        npl = UnitSummaryData(nOs, nDeb),
        lainnya = UnitSummaryData(oOs, oDeb)
    )
}

internal fun isEligiblePipelineActiveLoan(
    isKurSeg: Boolean,
    willPayOffUnder6: Boolean,
    hasHalfTenor: Boolean,
    signedRemainingMonths: Int?
): Boolean {
    return if (isKurSeg) {
        willPayOffUnder6 && hasHalfTenor
    } else {
        val isActiveUnexpired = signedRemainingMonths == null || signedRemainingMonths >= 0
        (willPayOffUnder6 && hasHalfTenor) || (hasHalfTenor && isActiveUnexpired)
    }
}
