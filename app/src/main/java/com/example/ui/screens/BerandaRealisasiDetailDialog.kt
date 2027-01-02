package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomerEntity
import com.example.data.util.DateTenorUtils
import com.example.ui.viewmodel.KolekSummaryData
import com.example.ui.viewmodel.MantriDetailData
import com.example.ui.viewmodel.MonthlyRealisasiSnapshot
import com.example.ui.viewmodel.UnitSummaryData
import java.text.NumberFormat
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

private enum class RealisasiDetailTab(val label: String) {
    REALISASI_NET("Realisasi & Net"),
    SML_NPL("SML & NPL")
}

private enum class RealisasiDonutMetric(val label: String) {
    REALISASI("Realisasi"),
    NET_DISBURS("Netdisburse")
}

private enum class QualityCompareMetric(val label: String, val accent: Color) {
    SML("SML", Color(0xFFD97706)),
    NPL("NPL", Color(0xFFDC2626))
}

private data class DonutSliceData(
    val key: String,
    val label: String,
    val value: Double,
    val color: Color
)

private data class MantriRealisasiRow(
    val key: String,
    val name: String,
    val realisasi: Double,
    val netDisburs: Double,
    val debtors: Int,
    val customers: List<CustomerEntity>,
    val color: Color
)

private data class MantriQualityCompareRow(
    val key: String,
    val name: String,
    val akhirTotalOs: Double,
    val dailyTotalOs: Double,
    val akhirSml: UnitSummaryData,
    val dailySml: UnitSummaryData,
    val akhirNpl: UnitSummaryData,
    val dailyNpl: UnitSummaryData,
    val color: Color
)

private data class YtdRealisasiSummary(
    val year: Int,
    val endMonth: Int,
    val totalRealisasi: Double,
    val totalNetDisburs: Double,
    val totalDebtors: Int,
    val monthsWithData: Int
)

private val MANTRI_CHART_PALETTE = listOf(
    Color(0xFF005FAF), // Deep BRI Blue
    Color(0xFF0EA5E9), // Sky Blue
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber
    Color(0xFF8B5CF6), // Violet
    Color(0xFFEC4899), // Pink
    Color(0xFF14B8A6), // Teal
    Color(0xFFF97316), // Orange
    Color(0xFF6366F1), // Indigo
    Color(0xFFEF4444), // Red
    Color(0xFF84CC16), // Lime
    Color(0xFF06B6D4), // Cyan
    Color(0xFFA855F7), // Purple
    Color(0xFF64748B)  // Slate
)

data class BerandaRealisasiDetailRequest(
    val initialYearMonth: Int,
    val dashboardMonthlyRealisasi: Map<Int, MonthlyRealisasiSnapshot>,
    val mantriSummaryAkhirBulan: Map<String, MantriDetailData>,
    val mantriSummaryDaily: Map<String, MantriDetailData>,
    val summaryAkhirBulan: UnitSummaryData,
    val summaryDaily: UnitSummaryData,
    val kolekSummaryAkhirBulan: KolekSummaryData,
    val kolekSummaryDaily: KolekSummaryData,
    val periodDateAkhirBulan: String,
    val periodDateDaily: String
)

@Composable
fun BerandaRealisasiDetailDialog(
    initialYearMonth: Int,
    dashboardMonthlyRealisasi: Map<Int, MonthlyRealisasiSnapshot>,
    mantriSummaryAkhirBulan: Map<String, MantriDetailData>,
    mantriSummaryDaily: Map<String, MantriDetailData>,
    summaryAkhirBulan: UnitSummaryData,
    summaryDaily: UnitSummaryData,
    kolekSummaryAkhirBulan: KolekSummaryData,
    kolekSummaryDaily: KolekSummaryData,
    periodDateAkhirBulan: String,
    periodDateDaily: String,
    formatter: NumberFormat,
    onOpenMantriRealisasiCustomers: (monthLabel: String, mantriName: String, customers: List<CustomerEntity>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(RealisasiDetailTab.REALISASI_NET) }
    var activeDonutMetric by remember { mutableStateOf(RealisasiDonutMetric.REALISASI) }
    var activeQualityMetric by remember { mutableStateOf(QualityCompareMetric.SML) }
    var selectedMantriKeyRealisasi by remember { mutableStateOf<String?>(null) }
    var selectedMantriKeyQuality by remember { mutableStateOf<String?>(null) }

    val availableYearMonths = remember(dashboardMonthlyRealisasi, initialYearMonth) {
        val withData = dashboardMonthlyRealisasi.entries
            .filter { (_, snap) ->
                snap.hasData || snap.unit.realisasi > 0.0 || snap.byMantri.isNotEmpty()
            }
            .map { it.key }
            .sorted()
        when {
            withData.contains(initialYearMonth) -> withData
            initialYearMonth > 0 -> (withData + initialYearMonth).distinct().sorted()
            else -> withData
        }
    }

    var selectedYearMonth by remember(initialYearMonth, availableYearMonths) {
        mutableIntStateOf(
            when {
                availableYearMonths.contains(initialYearMonth) -> initialYearMonth
                availableYearMonths.isNotEmpty() -> availableYearMonths.last()
                else -> initialYearMonth
            }
        )
    }

    val formattedAkhirDate = remember(periodDateAkhirBulan) { formatDateToDmy(periodDateAkhirBulan) }
    val formattedDailyDate = remember(periodDateDaily) { formatDateToDmy(periodDateDaily) }

    val parsedReportDate = remember(periodDateDaily, periodDateAkhirBulan) {
        DateTenorUtils.parseYearMonthDay(periodDateDaily.ifBlank { periodDateAkhirBulan })
    }
    val reportYearMonth = remember(parsedReportDate, availableYearMonths, initialYearMonth) {
        when {
            parsedReportDate != null -> parsedReportDate.first * 100 + parsedReportDate.second
            availableYearMonths.isNotEmpty() -> availableYearMonths.last()
            else -> initialYearMonth
        }
    }
    val ytdSummary = remember(dashboardMonthlyRealisasi, reportYearMonth, availableYearMonths) {
        val fallbackYm = availableYearMonths.lastOrNull() ?: reportYearMonth
        val targetYm = if (reportYearMonth > 0 && dashboardMonthlyRealisasi.keys.any { it / 100 == reportYearMonth / 100 }) {
            reportYearMonth
        } else {
            fallbackYm
        }
        val targetYear = targetYm / 100
        val targetMonth = (targetYm % 100).coerceIn(1, 12)
        val matching = dashboardMonthlyRealisasi.entries
            .filter { (ym, _) -> ym / 100 == targetYear && ym % 100 in 1..targetMonth }
            .sortedBy { it.key }
        var totalReal = 0.0
        var totalNet = 0.0
        var totalDeb = 0
        var monthsWithData = 0
        matching.forEach { (_, snap) ->
            val mantriRealSum = snap.byMantri.values.sumOf { it.realisasi }
            val monthReal = if (mantriRealSum > 0.0) mantriRealSum else snap.unit.realisasi
            val monthNet = if (snap.byMantri.isNotEmpty()) snap.byMantri.values.sumOf { it.netDisburs } else snap.unit.netDisburs
            val mantriDebSum = snap.byMantri.values.sumOf { it.debtors }
            val monthDeb = if (mantriDebSum > 0) mantriDebSum else snap.unit.debtors
            if (snap.hasData || monthReal > 0.0 || snap.byMantri.isNotEmpty()) {
                monthsWithData++
            }
            totalReal += monthReal
            totalNet += monthNet
            totalDeb += monthDeb
        }
        YtdRealisasiSummary(
            year = targetYear,
            endMonth = targetMonth,
            totalRealisasi = totalReal,
            totalNetDisburs = totalNet,
            totalDebtors = totalDeb,
            monthsWithData = monthsWithData
        )
    }

    val activeSnapshot = dashboardMonthlyRealisasi[selectedYearMonth]

    val mantriRealisasiRows = remember(activeSnapshot, activeDonutMetric) {
        val byMantri = activeSnapshot?.byMantri.orEmpty()
        val byCustomers = activeSnapshot?.byMantriCustomers.orEmpty()

        val mergedMetrics = linkedMapOf<String, Triple<Double, Double, Int>>()
        val mergedDisplayNames = linkedMapOf<String, String>()
        val mergedCustomers = linkedMapOf<String, MutableList<CustomerEntity>>()

        byMantri.forEach { (rawKey, metrics) ->
            val clean = cleanMantriNameOnly(rawKey).ifBlank { "Blank PN" }
            val normKey = clean.lowercase()
            mergedDisplayNames.putIfAbsent(normKey, clean)
            val prev = mergedMetrics[normKey]
            mergedMetrics[normKey] = Triple(
                (prev?.first ?: 0.0) + metrics.realisasi,
                (prev?.second ?: 0.0) + metrics.netDisburs,
                (prev?.third ?: 0) + metrics.debtors
            )
        }

        byCustomers.forEach { (rawKey, list) ->
            val clean = cleanMantriNameOnly(rawKey).ifBlank { "Blank PN" }
            val normKey = clean.lowercase()
            mergedDisplayNames.putIfAbsent(normKey, clean)
            val bucket = mergedCustomers.getOrPut(normKey) { mutableListOf() }
            bucket.addAll(list)
        }

        val sortedKeys = mergedMetrics.keys.sortedByDescending { key ->
            val triple = mergedMetrics[key] ?: Triple(0.0, 0.0, 0)
            if (activeDonutMetric == RealisasiDonutMetric.REALISASI) triple.first else triple.second
        }

        sortedKeys.mapIndexed { idx, normKey ->
            val triple = mergedMetrics[normKey] ?: Triple(0.0, 0.0, 0)
            MantriRealisasiRow(
                key = normKey,
                name = mergedDisplayNames[normKey] ?: normKey,
                realisasi = triple.first,
                netDisburs = triple.second,
                debtors = triple.third,
                customers = mergedCustomers[normKey].orEmpty(),
                color = MANTRI_CHART_PALETTE[idx % MANTRI_CHART_PALETTE.size]
            )
        }
    }

    // Reset selection when switching month or metric so stale highlight never lingers
    LaunchedEffect(selectedYearMonth, activeDonutMetric) {
        selectedMantriKeyRealisasi = null
    }
    LaunchedEffect(activeQualityMetric) {
        selectedMantriKeyQuality = null
    }

    val mantriQualityRows = remember(mantriSummaryAkhirBulan, mantriSummaryDaily, activeQualityMetric) {
        val akhirMerged = linkedMapOf<String, MantriDetailData>()
        val dailyMerged = linkedMapOf<String, MantriDetailData>()
        val displayNames = linkedMapOf<String, String>()

        fun mergeDetail(existing: MantriDetailData?, incoming: MantriDetailData): MantriDetailData {
            if (existing == null) return incoming
            return MantriDetailData(
                name = existing.name,
                total = UnitSummaryData(existing.total.os + incoming.total.os, existing.total.debtors + incoming.total.debtors),
                lancar = UnitSummaryData(existing.lancar.os + incoming.lancar.os, existing.lancar.debtors + incoming.lancar.debtors),
                sml = UnitSummaryData(existing.sml.os + incoming.sml.os, existing.sml.debtors + incoming.sml.debtors),
                npl = UnitSummaryData(existing.npl.os + incoming.npl.os, existing.npl.debtors + incoming.npl.debtors)
            )
        }

        mantriSummaryAkhirBulan.forEach { (rawKey, detail) ->
            val clean = cleanMantriNameOnly(rawKey).ifBlank { "Blank PN" }
            val normKey = clean.lowercase()
            displayNames.putIfAbsent(normKey, clean)
            akhirMerged[normKey] = mergeDetail(akhirMerged[normKey], detail)
        }

        mantriSummaryDaily.forEach { (rawKey, detail) ->
            val clean = cleanMantriNameOnly(rawKey).ifBlank { "Blank PN" }
            val normKey = clean.lowercase()
            displayNames.putIfAbsent(normKey, clean)
            dailyMerged[normKey] = mergeDetail(dailyMerged[normKey], detail)
        }

        val allKeys = (akhirMerged.keys + dailyMerged.keys).distinct()
        val sortedKeys = allKeys.sortedByDescending { key ->
            val d = dailyMerged[key]
            val a = akhirMerged[key]
            if (activeQualityMetric == QualityCompareMetric.SML) {
                (d?.sml?.os ?: 0.0).takeIf { it > 0.0 } ?: (a?.sml?.os ?: 0.0)
            } else {
                (d?.npl?.os ?: 0.0).takeIf { it > 0.0 } ?: (a?.npl?.os ?: 0.0)
            }
        }

        sortedKeys.mapIndexed { idx, normKey ->
            val a = akhirMerged[normKey]
            val d = dailyMerged[normKey]
            MantriQualityCompareRow(
                key = normKey,
                name = displayNames[normKey] ?: normKey,
                akhirTotalOs = a?.total?.os ?: 0.0,
                dailyTotalOs = d?.total?.os ?: 0.0,
                akhirSml = a?.sml ?: UnitSummaryData(),
                dailySml = d?.sml ?: UnitSummaryData(),
                akhirNpl = a?.npl ?: UnitSummaryData(),
                dailyNpl = d?.npl ?: UnitSummaryData(),
                color = MANTRI_CHART_PALETTE[idx % MANTRI_CHART_PALETTE.size]
            )
        }
    }

    val totalRealisasi = remember(mantriRealisasiRows, activeSnapshot) {
        val rowSum = mantriRealisasiRows.sumOf { it.realisasi }
        if (rowSum > 0.0) rowSum else (activeSnapshot?.unit?.realisasi ?: 0.0)
    }
    val totalNetDisburs = remember(mantriRealisasiRows, activeSnapshot) {
        if (mantriRealisasiRows.isNotEmpty()) mantriRealisasiRows.sumOf { it.netDisburs }
        else (activeSnapshot?.unit?.netDisburs ?: 0.0)
    }
    val totalRealisasiDebtors = remember(mantriRealisasiRows, activeSnapshot) {
        val rowDeb = mantriRealisasiRows.sumOf { it.debtors }
        if (rowDeb > 0) rowDeb else (activeSnapshot?.unit?.debtors ?: 0)
    }

    val activeMonthLabel = remember(selectedYearMonth) {
        formatYearMonthLabel(selectedYearMonth, short = false)
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("beranda_realisasi_detail_dialog"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Compact rounded-bottom blue gradient header matching Beranda & Dashboard
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF003B73), Color(0xFF004788), Color(0xFF005FAF))
                        ),
                        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                    )
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(start = 4.dp, end = 12.dp, top = 2.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("realisasi_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali ke Beranda",
                                tint = Color.White
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = if (activeTab == RealisasiDetailTab.REALISASI_NET) {
                                    "Realisasi & Netdisburse Mantri"
                                } else {
                                    "Posisi SML & NPL Mantri"
                                },
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activeTab == RealisasiDetailTab.REALISASI_NET) {
                                    "$activeMonthLabel • ${mantriRealisasiRows.size} Mantri"
                                } else {
                                    "$formattedAkhirDate vs $formattedDailyDate"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2-Tab Segmented Switcher inside blue gradient header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RealisasiDetailTab.entries.forEach { tab ->
                            val isSelected = activeTab == tab
                            val tag = if (tab == RealisasiDetailTab.REALISASI_NET) {
                                "realisasi_detail_tab_realisasi"
                            } else {
                                "realisasi_detail_tab_sml_npl"
                            }
                            Surface(
                                onClick = { activeTab = tab },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color.White else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag(tag)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (tab == RealisasiDetailTab.REALISASI_NET) {
                                            Icons.Default.DonutLarge
                                        } else {
                                            Icons.Default.BarChart
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) Color(0xFF004788) else Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tab.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFF004788) else Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Animated Tab Content
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(120, easing = FastOutSlowInEasing))
                    },
                    label = "realisasi_detail_tab_content",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { tab ->
                    if (tab == RealisasiDetailTab.REALISASI_NET) {
                        RealisasiNetTabContent(
                            availableYearMonths = availableYearMonths,
                            selectedYearMonth = selectedYearMonth,
                            onSelectYearMonth = { selectedYearMonth = it },
                            activeMonthLabel = activeMonthLabel,
                            ytdSummary = ytdSummary,
                            activeDonutMetric = activeDonutMetric,
                            onSelectDonutMetric = { activeDonutMetric = it },
                            rows = mantriRealisasiRows,
                            totalRealisasi = totalRealisasi,
                            totalNetDisburs = totalNetDisburs,
                            totalDebtors = totalRealisasiDebtors,
                            selectedMantriKey = selectedMantriKeyRealisasi,
                            onSelectMantriKey = { key ->
                                selectedMantriKeyRealisasi = if (selectedMantriKeyRealisasi == key) null else key
                            },
                            formatter = formatter,
                            onOpenMantriCustomers = { row ->
                                onOpenMantriRealisasiCustomers(activeMonthLabel, row.name, row.customers)
                            }
                        )
                    } else {
                        SmlNplComparisonTabContent(
                            activeMetric = activeQualityMetric,
                            onSelectMetric = { activeQualityMetric = it },
                            rows = mantriQualityRows,
                            akhirTotal = summaryAkhirBulan,
                            dailyTotal = summaryDaily,
                            akhirKolek = kolekSummaryAkhirBulan,
                            dailyKolek = kolekSummaryDaily,
                            periodDateAkhirBulan = periodDateAkhirBulan,
                            periodDateDaily = periodDateDaily,
                            selectedMantriKey = selectedMantriKeyQuality,
                            onSelectMantriKey = { key ->
                                selectedMantriKeyQuality = if (selectedMantriKeyQuality == key) null else key
                            },
                            formatter = formatter
                        )
                    }
                }
            }
        }
}

@Composable
private fun RealisasiNetTabContent(
    availableYearMonths: List<Int>,
    selectedYearMonth: Int,
    onSelectYearMonth: (Int) -> Unit,
    activeMonthLabel: String,
    ytdSummary: YtdRealisasiSummary,
    activeDonutMetric: RealisasiDonutMetric,
    onSelectDonutMetric: (RealisasiDonutMetric) -> Unit,
    rows: List<MantriRealisasiRow>,
    totalRealisasi: Double,
    totalNetDisburs: Double,
    totalDebtors: Int,
    selectedMantriKey: String?,
    onSelectMantriKey: (String) -> Unit,
    formatter: NumberFormat,
    onOpenMantriCustomers: (MantriRealisasiRow) -> Unit
) {
    var monthDropdownExpanded by remember { mutableStateOf(false) }

    val donutSlices = remember(rows, activeDonutMetric) {
        rows.mapNotNull { row ->
            val v = if (activeDonutMetric == RealisasiDonutMetric.REALISASI) row.realisasi else row.netDisburs
            if (v > 0.0) DonutSliceData(row.key, row.name, v, row.color) else null
        }
    }
    val positiveSum = remember(donutSlices) { donutSlices.sumOf { it.value } }
    val negativeCount = remember(rows, activeDonutMetric) {
        if (activeDonutMetric == RealisasiDonutMetric.NET_DISBURS) {
            rows.count { it.netDisburs < -0.5 }
        } else 0
    }
    val selectedRow = remember(rows, selectedMantriKey) {
        selectedMantriKey?.let { key -> rows.firstOrNull { it.key == key } }
    }

    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 10.dp,
            bottom = navBottomPadding + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Unified Compact Summary Card: YTD (Jan - Bulan Laporan) + Bulan Terpilih (Realisasi & Net)
        item(key = "unified_realisasi_summary") {
            val endMonthName = formatMonthShortName(ytdSummary.endMonth)
            val ytdRangeLabel = if (ytdSummary.endMonth <= 1) {
                "Jan ${ytdSummary.year}"
            } else {
                "Jan–$endMonthName ${ytdSummary.year}"
            }
            val isYtdNetNeg = ytdSummary.totalNetDisburs < -0.5
            val isMonthNetNeg = totalNetDisburs < -0.5

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("realisasi_detail_ytd_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(0.8.dp, Color(0xFFBFDBFE)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top compact section: YTD Jan s/d bulan laporan with Deb at top-right & side-by-side full Realisasi/Netdisburse
                    if (ytdSummary.year > 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFEFF6FF), Color(0xFFDBEAFE))
                                    )
                                )
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                    Text(
                                        text = "YTD $ytdRangeLabel",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E3A8A),
                                        maxLines = 1
                                    )
                                    if (ytdSummary.monthsWithData > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xFF005FAF)
                                        ) {
                                            Text(
                                                text = "${ytdSummary.monthsWithData} Bln",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.85f),
                                    border = BorderStroke(0.6.dp, Color(0xFF93C5FD))
                                ) {
                                    Text(
                                        text = "${formatter.format(ytdSummary.totalDebtors)} Deb",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF003B73),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "Total Realisasi",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF334155)
                                    )
                                    Text(
                                        text = "Rp ${formatIdrFull(ytdSummary.totalRealisasi, formatter)}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF003B73),
                                        letterSpacing = (-0.2).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                VerticalDivider(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    color = Color(0xFF93C5FD),
                                    thickness = 0.8.dp
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Netdisburse",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isYtdNetNeg) Color(0xFF991B1B) else Color(0xFF166534)
                                        )
                                        Icon(
                                            imageVector = if (isYtdNetNeg) {
                                                Icons.AutoMirrored.Filled.TrendingDown
                                            } else {
                                                Icons.AutoMirrored.Filled.TrendingUp
                                            },
                                            contentDescription = null,
                                            tint = if (isYtdNetNeg) Color(0xFFDC2626) else Color(0xFF166534),
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                    Text(
                                        text = formatSignedIdrFull(ytdSummary.totalNetDisburs, formatter),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isYtdNetNeg) Color(0xFFDC2626) else Color(0xFF166534),
                                        letterSpacing = (-0.2).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Color(0xFFBFDBFE), thickness = 0.8.dp)
                    }

                    // Bottom compact 2-column row: Selected month Realisasi & Netdisburse
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Realisasi",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF64748B)
                                )
                                Text(
                                    text = "${formatter.format(totalDebtors)} Deb",
                                    fontSize = 9.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(
                                text = "Rp ${formatIdrFull(totalRealisasi, formatter)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF005FAF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        VerticalDivider(color = Color(0xFFE2E8F0), thickness = 0.8.dp)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Netdisburse",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF64748B)
                                )
                                Icon(
                                    imageVector = if (isMonthNetNeg) {
                                        Icons.AutoMirrored.Filled.TrendingDown
                                    } else {
                                        Icons.AutoMirrored.Filled.TrendingUp
                                    },
                                    contentDescription = null,
                                    tint = if (isMonthNetNeg) Color(0xFFDC2626) else Color(0xFF166534),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = formatSignedIdrFull(totalNetDisburs, formatter),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isMonthNetNeg) Color(0xFFDC2626) else Color(0xFF166534),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Compact Interactive Donut Chart Card with inline Month Dropdown + Real/Net Toggle
        item(key = "donut_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Compact inline month dropdown
                        if (availableYearMonths.isNotEmpty()) {
                            Box {
                                Surface(
                                    onClick = { monthDropdownExpanded = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF1F5F9),
                                    border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("realisasi_detail_month_dropdown")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = formatYearMonthLabel(selectedYearMonth, short = true),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Pilih bulan",
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = monthDropdownExpanded,
                                    onDismissRequest = { monthDropdownExpanded = false },
                                    modifier = Modifier
                                        .widthIn(min = 175.dp)
                                        .background(Color.White)
                                ) {
                                    availableYearMonths.asReversed().forEach { ym ->
                                        val isSelected = ym == selectedYearMonth
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = formatYearMonthLabel(ym, short = false),
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) Color(0xFF005FAF) else Color(0xFF0F172A)
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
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
                                                onSelectYearMonth(ym)
                                                monthDropdownExpanded = false
                                            },
                                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Distribusi per Mantri",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }

                        // Compact metric toggle pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF1F5F9))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            RealisasiDonutMetric.entries.forEach { metric ->
                                val active = activeDonutMetric == metric
                                Surface(
                                    onClick = { onSelectDonutMetric(metric) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) Color(0xFF005FAF) else Color.Transparent,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = if (metric == RealisasiDonutMetric.REALISASI) "Realisasi" else "Net",
                                        fontSize = 10.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) Color.White else Color(0xFF475569),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (donutSlices.isEmpty()) {
                        EmptyChartPlaceholder(
                            message = if (activeDonutMetric == RealisasiDonutMetric.NET_DISBURS && rows.isNotEmpty()) {
                                "Tidak ada mantri dengan Netdisburse positif pada bulan ini"
                            } else {
                                "Belum ada data realisasi mantri pada $activeMonthLabel"
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val centerTitle: String
                            val centerValue: String
                            val centerSub: String
                            val centerValueColor: Color

                            if (selectedRow != null) {
                                val metricVal = if (activeDonutMetric == RealisasiDonutMetric.REALISASI) {
                                    selectedRow.realisasi
                                } else {
                                    selectedRow.netDisburs
                                }
                                val pct = if (positiveSum > 0.0 && metricVal > 0.0) {
                                    (metricVal / positiveSum) * 100.0
                                } else 0.0
                                centerTitle = selectedRow.name
                                centerValue = if (metricVal < -0.5) "Minus" else formatPct(pct)
                                centerSub = "${selectedRow.debtors} Deb"
                                centerValueColor = when {
                                    activeDonutMetric == RealisasiDonutMetric.NET_DISBURS && metricVal < -0.5 -> Color(0xFFDC2626)
                                    activeDonutMetric == RealisasiDonutMetric.NET_DISBURS -> Color(0xFF166534)
                                    else -> selectedRow.color
                                }
                            } else {
                                val displayedTotal = if (activeDonutMetric == RealisasiDonutMetric.REALISASI) {
                                    totalRealisasi
                                } else {
                                    totalNetDisburs
                                }
                                centerTitle = if (activeDonutMetric == RealisasiDonutMetric.REALISASI) {
                                    "Realisasi"
                                } else {
                                    "Netdisburse"
                                }
                                centerValue = if (activeDonutMetric == RealisasiDonutMetric.REALISASI) {
                                    formatIdrCompact(displayedTotal)
                                } else {
                                    formatSignedIdrCompact(displayedTotal)
                                }
                                centerSub = "${donutSlices.size} Mantri"
                                centerValueColor = when {
                                    activeDonutMetric == RealisasiDonutMetric.NET_DISBURS && displayedTotal < -0.5 -> Color(0xFFDC2626)
                                    activeDonutMetric == RealisasiDonutMetric.NET_DISBURS -> Color(0xFF166534)
                                    else -> Color(0xFF003B73)
                                }
                            }

                            InteractiveDonutChart(
                                slices = donutSlices,
                                selectedKey = selectedMantriKey,
                                onSelectSlice = onSelectMantriKey,
                                centerTitle = centerTitle,
                                centerValue = centerValue,
                                centerSub = centerSub,
                                centerValueColor = centerValueColor,
                                modifier = Modifier.size(138.dp)
                            )

                            // Right panel matching SML & NPL format: selected mantri detail OR top-5 mantri names + amounts
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (selectedRow != null) {
                                    val isSelNetNeg = selectedRow.netDisburs < -0.5
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(selectedRow.color, CircleShape)
                                        )
                                        Text(
                                            text = selectedRow.name,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFF8FAFC))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Realisasi",
                                            fontSize = 8.5.sp,
                                            color = Color(0xFF64748B)
                                        )
                                        Text(
                                            text = "Rp ${formatIdrFull(selectedRow.realisasi, formatter)}",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF003B73),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Netdisburse",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelNetNeg) Color(0xFF991B1B) else Color(0xFF166534)
                                        )
                                        Text(
                                            text = formatSignedIdrFull(selectedRow.netDisburs, formatter),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelNetNeg) Color(0xFFDC2626) else Color(0xFF166534),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${formatter.format(selectedRow.debtors)} Deb",
                                            fontSize = 8.8.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF475569)
                                        )
                                        if (selectedRow.customers.isNotEmpty()) {
                                            Surface(
                                                onClick = { onOpenMantriCustomers(selectedRow) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFFEFF6FF),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "Nasabah",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF005FAF)
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.ChevronRight,
                                                        contentDescription = "Lihat nasabah realisasi",
                                                        tint = Color(0xFF005FAF),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Ketuk ulang irisan untuk semua mantri",
                                        fontSize = 8.sp,
                                        color = Color(0xFF94A3B8),
                                        maxLines = 1
                                    )
                                } else {
                                    Text(
                                        text = "Terbesar (ketuk untuk fokus):",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF64748B)
                                    )
                                    donutSlices.take(5).forEach { slice ->
                                        val share = if (positiveSum > 0.0) (slice.value / positiveSum) * 100.0 else 0.0
                                        val amountText = if (activeDonutMetric == RealisasiDonutMetric.REALISASI) {
                                            "Rp ${formatIdrFull(slice.value, formatter)}"
                                        } else {
                                            formatSignedIdrFull(slice.value, formatter)
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onSelectMantriKey(slice.key) }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .background(slice.color, CircleShape)
                                                )
                                                Text(
                                                    text = slice.label,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF1E293B),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", share)}%",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = slice.color
                                                )
                                            }
                                            Text(
                                                text = amountText,
                                                fontSize = 8.8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (activeDonutMetric == RealisasiDonutMetric.NET_DISBURS) {
                                                    Color(0xFF166534)
                                                } else {
                                                    Color(0xFF003B73)
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 12.dp)
                                            )
                                        }
                                    }
                                    if (donutSlices.size > 5) {
                                        Text(
                                            text = "+${donutSlices.size - 5} mantri lain di bawah",
                                            fontSize = 8.5.sp,
                                            color = Color(0xFF94A3B8),
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (negativeCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFEF2F2))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$negativeCount mantri bernilai minus ditampilkan lengkap pada daftar di bawah.",
                                    fontSize = 10.sp,
                                    color = Color(0xFF991B1B),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Header for All Mantri List
        item(key = "mantri_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Semua Mantri (${rows.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Urut: ${activeDonutMetric.label}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B)
                )
            }
        }

        if (rows.isEmpty()) {
            item(key = "mantri_empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    EmptyChartPlaceholder("Belum ada data mantri untuk bulan $activeMonthLabel")
                }
            }
        } else {
            itemsIndexed(rows, key = { _, row -> row.key }) { index, row ->
                val isSelected = selectedMantriKey == row.key
                val primaryMetricVal = if (activeDonutMetric == RealisasiDonutMetric.REALISASI) {
                    row.realisasi
                } else {
                    row.netDisburs
                }
                val sharePct = if (positiveSum > 0.0 && primaryMetricVal > 0.0) {
                    (primaryMetricVal / positiveSum) * 100.0
                } else 0.0
                val barFraction = if (positiveSum > 0.0 && primaryMetricVal > 0.0) {
                    (primaryMetricVal / positiveSum).toFloat().coerceIn(0f, 1f)
                } else 0f

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectMantriKey(row.key) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color(0xFFF0F9FF) else Color.White
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.8.dp,
                        color = if (isSelected) row.color else Color(0xFFE2E8F0)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 0.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                    .background(row.color.copy(alpha = 0.16f), CircleShape)
                                    .border(1.5.dp, row.color, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = row.color
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatter.format(row.debtors)} Debitur",
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (primaryMetricVal < -0.5) Color(0xFFFEE2E2) else row.color.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (primaryMetricVal < -0.5) {
                                        "Minus"
                                    } else {
                                        "${String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", sharePct)}%"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (primaryMetricVal < -0.5) Color(0xFFDC2626) else row.color,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Realisasi & Netdisburse 2-column metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Realisasi",
                                    fontSize = 9.5.sp,
                                    color = Color(0xFF64748B),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Rp ${formatIdrFull(row.realisasi, formatter)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF003B73),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val isRowNetNeg = row.netDisburs < -0.5
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isRowNetNeg) Color(0xFFFEF2F2) else Color(0xFFF0FDF4))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Netdisburse",
                                    fontSize = 9.5.sp,
                                    color = if (isRowNetNeg) Color(0xFF991B1B) else Color(0xFF166534),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = formatSignedIdrFull(row.netDisburs, formatter),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRowNetNeg) Color(0xFFDC2626) else Color(0xFF15803D),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Slim proportional bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFE2E8F0))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(barFraction)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (primaryMetricVal < -0.5) Color(0xFFDC2626) else row.color)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmlNplComparisonTabContent(
    activeMetric: QualityCompareMetric,
    onSelectMetric: (QualityCompareMetric) -> Unit,
    rows: List<MantriQualityCompareRow>,
    akhirTotal: UnitSummaryData,
    dailyTotal: UnitSummaryData,
    akhirKolek: KolekSummaryData,
    dailyKolek: KolekSummaryData,
    periodDateAkhirBulan: String,
    periodDateDaily: String,
    selectedMantriKey: String?,
    onSelectMantriKey: (String) -> Unit,
    formatter: NumberFormat
) {
    val akhirLabel = remember(periodDateAkhirBulan) { formatDateToDmy(periodDateAkhirBulan) }
    val dailyLabel = remember(periodDateDaily) { formatDateToDmy(periodDateDaily) }

    val donutSlices = remember(rows, activeMetric) {
        rows.mapNotNull { row ->
            val v = if (activeMetric == QualityCompareMetric.SML) row.dailySml.os else row.dailyNpl.os
            if (v > 0.0) DonutSliceData(row.key, row.name, v, row.color) else null
        }
    }
    val dailyDonutTotal = remember(donutSlices) { donutSlices.sumOf { it.value } }
    val selectedRow = remember(rows, selectedMantriKey) {
        selectedMantriKey?.let { key -> rows.firstOrNull { it.key == key } }
    }

    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 10.dp,
            bottom = navBottomPadding + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Unified full-width compact SML & NPL comparison card (zero wasted whitespace, full exact delta)
        item(key = "unit_sml_npl_cards") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(0.8.dp, Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    UnitQualityCompactRow(
                        title = "SML",
                        accentColor = QualityCompareMetric.SML.accent,
                        akhirSummary = akhirKolek.sml,
                        dailySummary = dailyKolek.sml,
                        akhirTotalOs = akhirTotal.os,
                        dailyTotalOs = dailyTotal.os,
                        akhirDate = akhirLabel,
                        dailyDate = dailyLabel,
                        formatter = formatter,
                        isHighlighted = activeMetric == QualityCompareMetric.SML,
                        onClick = { onSelectMetric(QualityCompareMetric.SML) }
                    )
                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.8.dp)
                    UnitQualityCompactRow(
                        title = "NPL",
                        accentColor = QualityCompareMetric.NPL.accent,
                        akhirSummary = akhirKolek.npl,
                        dailySummary = dailyKolek.npl,
                        akhirTotalOs = akhirTotal.os,
                        dailyTotalOs = dailyTotal.os,
                        akhirDate = akhirLabel,
                        dailyDate = dailyLabel,
                        formatter = formatter,
                        isHighlighted = activeMetric == QualityCompareMetric.NPL,
                        onClick = { onSelectMetric(QualityCompareMetric.NPL) }
                    )
                }
            }
        }

        // Dense side-by-side Interactive Donut + Legend/Detail Panel (eliminates left/right empty space)
        item(key = "quality_donut_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(0.8.dp, Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header row: title + SML/NPL toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Porsi ${activeMetric.label} ($dailyLabel)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF1F5F9))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            QualityCompareMetric.entries.forEach { m ->
                                val active = activeMetric == m
                                Surface(
                                    onClick = { onSelectMetric(m) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) m.accent else Color.Transparent,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = m.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) Color.White else Color(0xFF475569),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (donutSlices.isEmpty()) {
                        EmptyChartPlaceholder("Tidak ada saldo ${activeMetric.label} ($dailyLabel)")
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val centerTitle: String
                            val centerValue: String
                            val centerSub: String
                            val centerColor: Color

                            if (selectedRow != null) {
                                val dSum = if (activeMetric == QualityCompareMetric.SML) selectedRow.dailySml else selectedRow.dailyNpl
                                val pct = if (dailyDonutTotal > 0.0) (dSum.os / dailyDonutTotal) * 100.0 else 0.0
                                centerTitle = selectedRow.name
                                centerValue = formatPct(pct)
                                centerSub = "${dSum.debtors} Deb"
                                centerColor = selectedRow.color
                            } else {
                                centerTitle = activeMetric.label
                                centerValue = formatIdrCompact(dailyDonutTotal)
                                centerSub = "${donutSlices.size} Mantri"
                                centerColor = activeMetric.accent
                            }

                            InteractiveDonutChart(
                                slices = donutSlices,
                                selectedKey = selectedMantriKey,
                                onSelectSlice = onSelectMantriKey,
                                centerTitle = centerTitle,
                                centerValue = centerValue,
                                centerSub = centerSub,
                                centerValueColor = centerColor,
                                modifier = Modifier.size(138.dp)
                            )

                            // Right panel: selected mantri full details OR top-4 mantri legend
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (selectedRow != null) {
                                    val dSum = if (activeMetric == QualityCompareMetric.SML) selectedRow.dailySml else selectedRow.dailyNpl
                                    val aSum = if (activeMetric == QualityCompareMetric.SML) selectedRow.akhirSml else selectedRow.akhirNpl
                                    val delta = dSum.os - aSum.os
                                    val deltaDeb = dSum.debtors - aSum.debtors
                                    val deltaClr = when {
                                        delta < -0.5 -> Color(0xFF166534)
                                        delta > 0.5 -> Color(0xFFDC2626)
                                        else -> Color(0xFF475569)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(selectedRow.color, CircleShape)
                                        )
                                        Text(
                                            text = selectedRow.name,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFF8FAFC))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = akhirLabel,
                                            fontSize = 8.5.sp,
                                            color = Color(0xFF64748B)
                                        )
                                        Text(
                                            text = "Rp ${formatIdrFull(aSum.os, formatter)} (${aSum.debtors})",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF334155),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = dailyLabel,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = activeMetric.accent
                                        )
                                        Text(
                                            text = "Rp ${formatIdrFull(dSum.os, formatter)} (${dSum.debtors})",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeMetric.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = deltaClr.copy(alpha = 0.11f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Selisih: ${formatSignedIdrFull(delta, formatter)} (${formatSignedInt(deltaDeb)})",
                                            fontSize = 8.8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = deltaClr,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "Ketuk ulang irisan untuk semua mantri",
                                        fontSize = 8.sp,
                                        color = Color(0xFF94A3B8),
                                        maxLines = 1
                                    )
                                } else {
                                    Text(
                                        text = "Terbesar (ketuk untuk fokus):",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF64748B)
                                    )
                                    donutSlices.take(5).forEach { slice ->
                                        val share = if (dailyDonutTotal > 0.0) (slice.value / dailyDonutTotal) * 100.0 else 0.0
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onSelectMantriKey(slice.key) }
                                                .padding(horizontal = 4.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(slice.color, CircleShape)
                                            )
                                            Text(
                                                text = slice.label,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF1E293B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", share)}%",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = slice.color
                                            )
                                        }
                                    }
                                    if (donutSlices.size > 5) {
                                        Text(
                                            text = "+${donutSlices.size - 5} mantri lain di bawah",
                                            fontSize = 8.5.sp,
                                            color = Color(0xFF94A3B8),
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Header
        item(key = "quality_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Perbandingan ${activeMetric.label} Mantri (${rows.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "$akhirLabel vs $dailyLabel",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B)
                )
            }
        }

        if (rows.isEmpty()) {
            item(key = "quality_empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    EmptyChartPlaceholder("Data perbandingan mantri belum tersedia")
                }
            }
        } else {
            itemsIndexed(rows, key = { _, row -> "q_${row.key}" }) { _, row ->
                val isSelected = selectedMantriKey == row.key
                val akhirItem = if (activeMetric == QualityCompareMetric.SML) row.akhirSml else row.akhirNpl
                val dailyItem = if (activeMetric == QualityCompareMetric.SML) row.dailySml else row.dailyNpl
                val deltaOs = dailyItem.os - akhirItem.os
                val deltaDeb = dailyItem.debtors - akhirItem.debtors
                val akhirPct = if (row.akhirTotalOs > 0.0) (akhirItem.os / row.akhirTotalOs) * 100.0 else 0.0
                val dailyPct = if (row.dailyTotalOs > 0.0) (dailyItem.os / row.dailyTotalOs) * 100.0 else 0.0
                val maxBar = maxOf(akhirItem.os, dailyItem.os, 1.0)
                val akhirFrac = (akhirItem.os / maxBar).toFloat().coerceIn(0f, 1f)
                val dailyFrac = (dailyItem.os / maxBar).toFloat().coerceIn(0f, 1f)

                val isImproved = deltaOs < -0.5
                val isWorse = deltaOs > 0.5
                val deltaBg = when {
                    isImproved -> Color(0xFFDCFCE7)
                    isWorse -> Color(0xFFFEE2E2)
                    else -> Color(0xFFF1F5F9)
                }
                val deltaFg = when {
                    isImproved -> Color(0xFF166534)
                    isWorse -> Color(0xFFDC2626)
                    else -> Color(0xFF475569)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMantriKey(row.key) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color(0xFFF0F9FF) else Color.White
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.8.dp,
                        color = if (isSelected) row.color else Color(0xFFE2E8F0)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(row.color, CircleShape)
                                )
                                Text(
                                    text = row.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = deltaBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isImproved -> Icons.AutoMirrored.Filled.TrendingDown
                                            isWorse -> Icons.AutoMirrored.Filled.TrendingUp
                                            else -> Icons.Default.Remove
                                        },
                                        contentDescription = null,
                                        tint = deltaFg,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = when {
                                            abs(deltaOs) <= 0.5 -> "Rp 0"
                                            else -> formatSignedIdrFull(deltaOs, formatter)
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = deltaFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // First date bar + value
                        ComparisonBarLine(
                            label = akhirLabel,
                            amountText = "Rp ${formatIdrFull(akhirItem.os, formatter)}",
                            metaText = "${akhirItem.debtors} Deb • ${formatPct(akhirPct)}",
                            fraction = akhirFrac,
                            barColor = Color(0xFF94A3B8),
                            valueColor = Color(0xFF334155)
                        )

                        // Second date bar + value
                        ComparisonBarLine(
                            label = dailyLabel,
                            amountText = "Rp ${formatIdrFull(dailyItem.os, formatter)}",
                            metaText = "${dailyItem.debtors} Deb (${formatSignedInt(deltaDeb)}) • ${formatPct(dailyPct)}",
                            fraction = dailyFrac,
                            barColor = activeMetric.accent,
                            valueColor = activeMetric.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitQualityCompactRow(
    title: String,
    accentColor: Color,
    akhirSummary: UnitSummaryData,
    dailySummary: UnitSummaryData,
    akhirTotalOs: Double,
    dailyTotalOs: Double,
    akhirDate: String,
    dailyDate: String,
    formatter: NumberFormat,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val deltaOs = dailySummary.os - akhirSummary.os
    val deltaDeb = dailySummary.debtors - akhirSummary.debtors
    val isImproved = deltaOs < -0.5
    val isWorse = deltaOs > 0.5
    val deltaColor = when {
        isImproved -> Color(0xFF166534)
        isWorse -> Color(0xFFDC2626)
        else -> Color(0xFF475569)
    }
    val akhirPct = if (akhirTotalOs > 0.0) (akhirSummary.os / akhirTotalOs) * 100.0 else 0.0
    val dailyPct = if (dailyTotalOs > 0.0) (dailySummary.os / dailyTotalOs) * 100.0 else 0.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isHighlighted) accentColor.copy(alpha = 0.06f) else Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Row 1: Metric badge + FULL exact Rupiah delta & debtor delta
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isHighlighted) accentColor else accentColor.copy(alpha = 0.45f))
                )
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = deltaColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isImproved -> Icons.AutoMirrored.Filled.TrendingDown
                            isWorse -> Icons.AutoMirrored.Filled.TrendingUp
                            else -> Icons.Default.Remove
                        },
                        contentDescription = null,
                        tint = deltaColor,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = if (abs(deltaOs) <= 0.5) {
                            "Rp 0 (${formatSignedInt(deltaDeb)} Deb)"
                        } else {
                            "${formatSignedIdrFull(deltaOs, formatter)} (${formatSignedInt(deltaDeb)} Deb)"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = deltaColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Row 2: Horizontal side-by-side Akhir Bulan & Daily separated by a VerticalDivider (matching Realisasi & Net)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = akhirDate,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${akhirSummary.debtors} Deb • ${formatPct(akhirPct)}",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B),
                        maxLines = 1
                    )
                }
                Text(
                    text = "Rp ${formatIdrFull(akhirSummary.os, formatter)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF334155),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            VerticalDivider(
                modifier = Modifier.padding(horizontal = 8.dp),
                color = Color(0xFFE2E8F0),
                thickness = 0.8.dp
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dailyDate,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${dailySummary.debtors} Deb • ${formatPct(dailyPct)}",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155),
                        maxLines = 1
                    )
                }
                Text(
                    text = "Rp ${formatIdrFull(dailySummary.os, formatter)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ComparisonBarLine(
    label: String,
    amountText: String,
    metaText: String,
    fraction: Float,
    barColor: Color,
    valueColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF64748B)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = metaText,
                    fontSize = 9.2.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1
                )
                Text(
                    text = amountText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF1F5F9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun InteractiveDonutChart(
    slices: List<DonutSliceData>,
    selectedKey: String?,
    onSelectSlice: (String) -> Unit,
    centerTitle: String,
    centerValue: String,
    centerSub: String,
    centerValueColor: Color,
    modifier: Modifier = Modifier
) {
    val total = remember(slices) { slices.sumOf { it.value.coerceAtLeast(0.0) } }
    val sweepAngles = remember(slices, total) {
        if (total <= 0.0) emptyList()
        else slices.map { ((it.value / total) * 360.0).toFloat() }
    }
    val animationProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "donut_sweep_progress"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slices, sweepAngles) {
                    detectTapGestures { offset ->
                        if (total <= 0.0 || slices.isEmpty()) return@detectTapGestures
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = sqrt(dx * dx + dy * dy)
                        val outerR = minOf(size.width, size.height) / 2f
                        val innerR = outerR * 0.48f
                        if (dist < innerR || dist > outerR) return@detectTapGestures

                        var angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                        angleDeg = (angleDeg + 90f + 360f) % 360f

                        var running = 0f
                        for (i in slices.indices) {
                            val sweep = sweepAngles.getOrElse(i) { 0f }
                            if (angleDeg >= running && angleDeg <= running + sweep) {
                                onSelectSlice(slices[i].key)
                                break
                            }
                            running += sweep
                        }
                    }
                }
        ) {
            val baseStrokePx = size.minDimension * 0.145f
            val selectedExtraPx = size.minDimension * 0.032f
            val gapDegrees = if (slices.size > 1) 1.6f else 0f
            val outerMargin = selectedExtraPx + baseStrokePx / 2f + 2f
            val arcDiameter = (size.minDimension - outerMargin * 2f).coerceAtLeast(1f)
            val topLeft = Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
            val arcSize = Size(arcDiameter, arcDiameter)

            // Soft ring track behind chart
            drawArc(
                color = Color(0xFFF1F5F9),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStrokePx)
            )

            var startAngle = -90f
            slices.forEachIndexed { idx, slice ->
                val rawSweep = sweepAngles.getOrElse(idx) { 0f } * animationProgress
                val effectiveSweep = (rawSweep - gapDegrees).coerceAtLeast(0.4f)
                val isSelected = selectedKey == slice.key
                val isDimmed = selectedKey != null && !isSelected
                val strokeWidth = if (isSelected) baseStrokePx + selectedExtraPx else baseStrokePx
                val drawColor = if (isDimmed) slice.color.copy(alpha = 0.25f) else slice.color

                drawArc(
                    color = drawColor,
                    startAngle = startAngle + (gapDegrees / 2f),
                    sweepAngle = effectiveSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                startAngle += rawSweep
            }
        }

        // Dynamic center readout
        Column(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = centerTitle,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 12.sp
            )
            Text(
                text = centerValue,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = centerValueColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = centerSub,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF475569),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyChartPlaceholder(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.PieChart,
            contentDescription = null,
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = message,
            fontSize = 11.5.sp,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center
        )
    }
}

private fun formatMonthShortName(month: Int): String {
    if (month !in 1..12) return "-"
    val shortNames = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
    return shortNames[month - 1]
}

private fun formatDateToDmy(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return "-"
    val parsed = DateTenorUtils.parseYearMonthDay(trimmed)
    return if (parsed != null) {
        val (year, month, day) = parsed
        "${day.toString().padStart(2, '0')}/${month.toString().padStart(2, '0')}/$year"
    } else {
        trimmed
    }
}

private fun formatYearMonthLabel(ym: Int, short: Boolean): String {
    val year = ym / 100
    val month = ym % 100
    if (month !in 1..12 || year <= 0) return "-"
    val shortNames = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
    val fullNames = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    return if (short) {
        "${shortNames[month - 1]} '${(year % 100).toString().padStart(2, '0')}"
    } else {
        "${fullNames[month - 1]} $year"
    }
}

private fun formatIdrFull(value: Double, formatter: NumberFormat): String {
    return try {
        formatter.format(kotlin.math.round(value).toLong())
    } catch (_: Exception) {
        value.toLong().toString()
    }
}

private fun formatSignedIdrFull(value: Double, formatter: NumberFormat): String {
    val sign = when {
        value > 0.5 -> "+"
        value < -0.5 -> "-"
        else -> ""
    }
    return "${sign}Rp ${formatIdrFull(abs(value), formatter)}"
}

private fun formatIdrCompact(value: Double): String {
    val absVal = abs(value)
    val idLocale = java.util.Locale.forLanguageTag("id-ID")
    return when {
        absVal >= 1_000_000_000.0 -> "Rp ${String.format(idLocale, "%.2f", absVal / 1_000_000_000.0)} M"
        absVal >= 1_000_000.0 -> "Rp ${String.format(idLocale, "%.1f", absVal / 1_000_000.0)} Jt"
        absVal >= 1_000.0 -> "Rp ${String.format(idLocale, "%.0f", absVal / 1_000.0)} Rb"
        else -> "Rp ${kotlin.math.round(absVal).toLong()}"
    }
}

private fun formatSignedIdrCompact(value: Double): String {
    val sign = when {
        value > 0.5 -> "+"
        value < -0.5 -> "-"
        else -> ""
    }
    return "$sign${formatIdrCompact(abs(value))}"
}

private fun formatPct(pct: Double): String {
    return "${String.format(java.util.Locale.forLanguageTag("id-ID"), "%.2f", pct)}%"
}

private fun formatSignedInt(value: Int): String {
    return when {
        value > 0 -> "+$value"
        else -> value.toString()
    }
}
