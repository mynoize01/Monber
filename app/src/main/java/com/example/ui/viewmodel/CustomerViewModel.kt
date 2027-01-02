package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.CustomerEntity
import com.example.data.model.desa
import com.example.data.model.mapEkstrakompSegmen
import com.example.data.model.SavingsAccount
import com.example.data.model.SimpananRow
import com.example.data.repository.CustomerRepository
import com.example.data.repository.SheetsSyncResource
import com.example.data.util.DateTenorUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import com.example.data.network.SpreadsheetService
import com.example.data.local.LocalSummaryCache
import com.example.update.AppUpdateInstallReceiver
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateState
import com.example.update.GitHubReleaseInfo
import com.example.update.PackageInstallEvent

enum class SortColumn {
    NAMA_NASABAH, PLAFOND, OS_PINJAMAN, UPDATE_POKOK, SETOR_POKOK, SEGMEN, KOLEK, UMUR_TGK, KOL_BY_LW, NAMA_MANTRI, NPD, ALAMAT, DESA, ALIH_TAGIH, SISA_BUNGA, TOTAL_DH
}

enum class SortDirection {
    ASC, DESC
}

data class UnitSummaryData(
    val os: Double = 0.0,
    val debtors: Int = 0
)

data class KolekSummaryData(
    val lancar: UnitSummaryData = UnitSummaryData(),
    val sml: UnitSummaryData = UnitSummaryData(),
    val npl: UnitSummaryData = UnitSummaryData(),
    val lainnya: UnitSummaryData = UnitSummaryData()
)

data class MantriDetailData(
    val name: String = "",
    val total: UnitSummaryData = UnitSummaryData(),
    val lancar: UnitSummaryData = UnitSummaryData(),
    val sml: UnitSummaryData = UnitSummaryData(),
    val npl: UnitSummaryData = UnitSummaryData()
)

data class RealisasiNetMetrics(
    val realisasi: Double = 0.0,
    val netDisburs: Double = 0.0,
    val debtors: Int = 0
)

data class MonthlyRealisasiSnapshot(
    val unit: RealisasiNetMetrics = RealisasiNetMetrics(),
    val byMantri: Map<String, RealisasiNetMetrics> = emptyMap(),
    val unitCustomers: List<com.example.data.model.CustomerEntity> = emptyList(),
    val byMantriCustomers: Map<String, List<com.example.data.model.CustomerEntity>> = emptyMap(),
    val hasData: Boolean = false
)

data class ToggleFilters(
    val sp: Boolean,
    val tus: Boolean,
    val tuc: Boolean,
    val tg6: Boolean,
    val jt: Boolean,
    val jtH: Int = 0
)

data class MantriLoginOption(
    val pn: String,
    val name: String
)

data class CustomerListMetadata(
    val loggedInPN: String,
    val selectedMenu: String,
    val kunjunganKeys: Set<String>,
    val activeVisitDate: String
)

data class FilterParams(
    val search: String,
    val kolek: String,
    val mantri: String,
    val bulan: String,
    val tahun: String,
    val osVal: String,
    val plVal: String,
    val tnVal: String,
    val segmen: String = "SEMUA",
    val kolekUpdate: String = "SEMUA",
    val kolekBlnLalu: String = "SEMUA",
    val npd: String = "SEMUA",
    val alamat: String = "",
    val setorPokok: Boolean = false,
    val tusim: Boolean = false,
    val tucil: Boolean = false,
    val tunggakanKurang6Bln: Boolean = false,
    val jatuhTempoOnly: Boolean = false,
    val jatuhTempoH: Int = 0,
    val desa: String = "SEMUA"
)

const val DEFAULT_WA_DETAIL_TEMPLATE = """Selamat siang Bapak/Ibu *{nama},*
 
Terima kasih atas kepercayaan dan loyalitas Bapak/Ibu telah menggunakan produk BRI. 

Bapak/Ibu, kami ingin mengingatkan kembali bahwa kewajiban pembayaran pinjaman di BRI saat ini telah mengalami keterlambatan {keterlambatan} bulan. 
*Total Tunggakan:* *Rp.* *{total_tunggakan}* 
*Jatuh Tempo      :* *{jatuh_tempo}* 

Kami mohon Bapak/Ibu dapat segera melakukan pembayaran atau berkenan menghubungi kami untuk membahas penyelesaian kewajiban tersebut. Perlu kami sampaikan bahwa apabila kewajiban tersebut belum dapat diselesaikan, maka penyelesaian dapat ditempuh melalui jalur hukum sesuai dengan ketentuan yang berlaku. 

Untuk memberikan kemudahan bagi Bapak/Ibu, pembayaran angsuran pinjaman dapat dilakukan melalui BRImo, mesin ATM/CRM atau Agen BRILink terdekat. 

Apabila terdapat kendala, kami dengan senang hati siap membantu Bapak/Ibu untuk mencari solusi terbaik. 

_Terima kasih Bapak/Ibu atas perhatian dan kerjasamanya. Semoga Bapak/Ibu senantiasa diberikan kesehatan dan kesuksesan dalam mengembangkan usahanya._ 

*{unit}*
_*Mantri - {mantri}*_"""

private const val LEGACY_DEFAULT_WA_RENCANA_TEMPLATE = """{judul} mantri {mantri}
Tgl {tanggal}

SML3
{daftar_sml3}

NPL
{daftar_npl}"""

const val DEFAULT_WA_RENCANA_TEMPLATE = """{judul} mantri {mantri}
Tgl {tanggal}

{daftar_kolek}"""

const val DEFAULT_COLLECTION_REPORT_URL = "https://docs.google.com/spreadsheets/d/18zR4oepaGYDB3JwHMnADk7Hp6UaZpqUZ/edit?gid=876709050#gid=876709050"
const val DEFAULT_MASTER_LINK_URL = "https://docs.google.com/spreadsheets/d/1L6PP0qW-juAXIAIR4nghwjcwoEdeqE7_OMKZWwZyhKw/edit?usp=drive_link"

class CustomerViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private val REGEX_PN_DIGITS = Regex("""\d{4,9}""")
        private val REGEX_MANTRI_PREFIX = Regex("^(?i)(pn|ao|petugas|pic)\\s*[-/:]*\\s*")
        private val REGEX_LEADING_DIGITS_SEP = Regex("^[0-9\\s-/.]+\\s*")
        private val REGEX_PARENS_DIGITS = Regex("\\([0-9\\s-]+\\)")
        private val REGEX_BRACKETS_DIGITS = Regex("\\[[0-9\\s-]+\\]")
        private val REGEX_LEADING_NON_ALPHA = Regex("^[^a-zA-Z]+")
        private val REGEX_MANTRI_DIGITS = Regex("[0-9]")
        private val REGEX_LEADING_DASH_DOT_SPACE = Regex("^[- .]+")
        private val REGEX_LEADING_UNDERSCORE_WS = Regex("^[-_\\s]+")
        private val REGEX_MULTI_WS = Regex("\\s+")
        private val INVALID_MANTRI_DETAIL_WORDS = setOf(
            "MIKRO", "UNIT", "KREDIT", "KUR", "KUPEDES", "BRITAMA", "AO",
            "MANTRI", "PETUGAS", "PENGELOLA", "SINGLEPN", "STATUS",
            "AKTIF", "PASIF", "TIDAK TERIDENTIFIKASI"
        )

        fun extractExtraFieldFast(extraColumns: String, vararg prefixes: String): String {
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
    }

    private val mantriNameCache = java.util.concurrent.ConcurrentHashMap<String, String>(512)
    val berandaQuickSnapshots = MutableStateFlow<Map<String, LocalSummaryCache.BerandaQuickSnapshot>>(emptyMap())
    val isInitialLocalCacheLoaded = MutableStateFlow(false)
    var hasShownStartupSplash: Boolean = false

    private val database = AppDatabase.getDatabase(application)
    private val repository = CustomerRepository(
        database.customerDao(),
        database.di319Dao(),
        database.syncMetadataDao(),
        database.cachedSummaryDao(),
        database.monthlyHistoryDao()
    )

    private val sharedPrefs = application.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    val customSpreadsheetUrl = MutableStateFlow(sharedPrefs.getString("custom_spreadsheet_url", "") ?: "")
    
    private fun sanitizeSavedPeriodDate(prefKey: String): String {
        val raw = sharedPrefs.getString(prefKey, "") ?: ""
        return if (raw.equals("PERIODE", ignoreCase = true)) {
            sharedPrefs.edit().remove(prefKey).apply()
            ""
        } else {
            raw
        }
    }

    val selectedPeriodSource = MutableStateFlow("AKHIR_BULAN") // "BULAN_LALU", "AKHIR_BULAN", "DAILY"
    val periodDateBulanLalu = MutableStateFlow(sanitizeSavedPeriodDate("period_date_bulan_lalu"))
    val periodDateAkhirBulan = MutableStateFlow(sanitizeSavedPeriodDate("period_date_akhir_bulan"))
    val periodDateDaily = MutableStateFlow(sanitizeSavedPeriodDate("period_date_daily"))
    val periodDateLw325 = MutableStateFlow(sanitizeSavedPeriodDate("period_date_lw325"))
    
    // Intrakomp category URLs
    val url1 = MutableStateFlow(sharedPrefs.getString("url_1", "") ?: "")
    val url2 = MutableStateFlow(sharedPrefs.getString("url_2", "") ?: "")
    val url3 = MutableStateFlow(sharedPrefs.getString("url_3", "") ?: "")
    val url4 = MutableStateFlow(sharedPrefs.getString("url_4", "") ?: "")
    val urlLw321BlnLalu = MutableStateFlow(sharedPrefs.getString("url_lw321_bln_lalu", "") ?: "")
    val urlLw325 = MutableStateFlow(sharedPrefs.getString("url_lw325", "") ?: "")
    
    // Ekstracomp category URLs
    val eUrl1 = MutableStateFlow(sharedPrefs.getString("e_url_1", "") ?: "")
    val eUrl2 = MutableStateFlow(sharedPrefs.getString("e_url_2", "") ?: "")
    
    // Kelolaan category URLs
    val kUrl1 = MutableStateFlow(sharedPrefs.getString("k_url_1", "") ?: "")
    val di319Url = MutableStateFlow(sharedPrefs.getString("di319_url", "") ?: "")
    val lw325DailyUrl = MutableStateFlow(sharedPrefs.getString("lw325_daily_url", "") ?: "")
    val collectionReportUrl = MutableStateFlow(sharedPrefs.getString("collection_report_url", "") ?: "")
    val linkDatabaseUrl = MutableStateFlow(sharedPrefs.getString("link_database_url", sharedPrefs.getString("url_4", "") ?: "") ?: "")

    // LW321 All 24 Months URLs (1..24)
    val lw321AllUrls: Map<Int, MutableStateFlow<String>> = (1..24).associateWith { month ->
        MutableStateFlow(sharedPrefs.getString("lw321_all_$month", "") ?: "")
    }

    // Master Link (1-Link 3-column config sheet)
    val masterLinkUrl = MutableStateFlow(
        sharedPrefs.getString("master_link_url", "")
            ?.ifBlank { DEFAULT_MASTER_LINK_URL }
            ?: DEFAULT_MASTER_LINK_URL
    )
    val isApplyingMasterLink = MutableStateFlow(false)
    val masterLinkStatusMessage = MutableStateFlow<Pair<Boolean, String>?>(null)

    // 5 Bottom Nav Menus: "BERANDA", "KELOLAAN", "MONITORING", "DASHBOARD", "SETTING" (plus "RENCANA" sub-route from Beranda)
    val selectedBottomNav = MutableStateFlow(
        sharedPrefs.getString("last_selected_bottom_nav", "BERANDA")?.let {
            if (it == "RENCANA") "BERANDA" else it
        } ?: "BERANDA"
    )
    
    val isOfflineModeEnabled = MutableStateFlow(sharedPrefs.getBoolean("is_offline_mode_enabled", false))
    val githubUpdateRepo = MutableStateFlow(
        sharedPrefs.getString("github_update_repo", "")
            ?.ifBlank { "https://github.com/mynoize01/Monber.git" }
            ?: "https://github.com/mynoize01/Monber.git"
    )
    val appUpdateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val showUpdateDialog = MutableStateFlow(false)
    private var updateJob: kotlinx.coroutines.Job? = null
    private var lastAutoUpdateCheckMs: Long = 0L
    private var lastAutoUpdateCheckSucceeded: Boolean = false
    private var isAutoUpdateCheckRunning: Boolean = false
    private var dismissedUpdateVersionTag: String? = null
    private val autoUpdateCheckSuccessCooldownMs: Long = 15 * 60 * 1000L
    private val autoUpdateCheckFailureRetryMs: Long = 10_000L
    val offlineNameUrl1 = MutableStateFlow(sharedPrefs.getString("offline_name_url_1", "") ?: "")
    val offlineNameUrl2 = MutableStateFlow(sharedPrefs.getString("offline_name_url_2", "") ?: "")
    val offlineNameUrl3 = MutableStateFlow(sharedPrefs.getString("offline_name_url_3", "") ?: "")
    val offlineNameUrl4 = MutableStateFlow(sharedPrefs.getString("offline_name_url_4", "") ?: "")
    val offlineNameEUrl1 = MutableStateFlow(sharedPrefs.getString("offline_name_e_url_1", "") ?: "")
    val offlineNameEUrl2 = MutableStateFlow(sharedPrefs.getString("offline_name_e_url_2", "") ?: "")
    val offlineNameKUrl1 = MutableStateFlow(sharedPrefs.getString("offline_name_k_url_1", "") ?: "")
    val offlineNameDi319Url = MutableStateFlow(sharedPrefs.getString("offline_name_di319_url", "") ?: "")
    val offlineNameLw325Daily = MutableStateFlow(sharedPrefs.getString("offline_name_lw325_daily", "") ?: "")
    val offlineNameCollectionReport = MutableStateFlow(sharedPrefs.getString("offline_name_collection_report_url", "") ?: "")
    
    val templateWaDetailDebitur = MutableStateFlow(
        sharedPrefs.getString("template_wa_detail_debitur", DEFAULT_WA_DETAIL_TEMPLATE) ?: DEFAULT_WA_DETAIL_TEMPLATE
    )
    val templateWaRencana = MutableStateFlow(
        run {
            val saved = sharedPrefs.getString("template_wa_rencana", DEFAULT_WA_RENCANA_TEMPLATE) ?: DEFAULT_WA_RENCANA_TEMPLATE
            val isLegacySml3NplOnly = saved.contains("{daftar_sml3}") &&
                saved.contains("{daftar_npl}") &&
                !saved.contains("{daftar_kolek}") &&
                !saved.contains("{daftar_sml2}") &&
                !saved.contains("{daftar_semua}")
            if (saved.trim() == LEGACY_DEFAULT_WA_RENCANA_TEMPLATE.trim() || isLegacySml3NplOnly) {
                sharedPrefs.edit().putString("template_wa_rencana", DEFAULT_WA_RENCANA_TEMPLATE).apply()
                DEFAULT_WA_RENCANA_TEMPLATE
            } else {
                saved
            }
        }
    )

    fun saveTemplateWaDetail(template: String) {
        val finalVal = template.ifBlank { DEFAULT_WA_DETAIL_TEMPLATE }
        templateWaDetailDebitur.value = finalVal
        sharedPrefs.edit().putString("template_wa_detail_debitur", finalVal).apply()
    }

    fun saveTemplateWaRencana(template: String) {
        val finalVal = template.ifBlank { DEFAULT_WA_RENCANA_TEMPLATE }
        templateWaRencana.value = finalVal
        sharedPrefs.edit().putString("template_wa_rencana", finalVal).apply()
    }

    fun resetTemplateWaDetail() {
        saveTemplateWaDetail(DEFAULT_WA_DETAIL_TEMPLATE)
    }

    fun resetTemplateWaRencana() {
        saveTemplateWaRencana(DEFAULT_WA_RENCANA_TEMPLATE)
    }

    val includeOsInRencanaWa = MutableStateFlow(
        sharedPrefs.getBoolean("include_os_in_rencana_wa_v2", sharedPrefs.getBoolean("include_os_in_rencana_wa", true))
    )

    fun setIncludeOsInRencanaWa(include: Boolean) {
        includeOsInRencanaWa.value = include
        sharedPrefs.edit()
            .putBoolean("include_os_in_rencana_wa", include)
            .putBoolean("include_os_in_rencana_wa_v2", include)
            .apply()
    }

    private val intraCustomersState: StateFlow<List<CustomerEntity>> =
        repository.getCustomersFlow("INTRAKOMP")
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val ekstraCustomersState: StateFlow<List<CustomerEntity>> =
        repository.getCustomersFlow("EKSTRAKOMP")
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allIntraAndEkstraCustomers: StateFlow<List<com.example.data.model.CustomerEntity>> = repository.getAllIntraAndEkstraCustomers()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monitoringCustomers: StateFlow<List<com.example.data.model.CustomerEntity>> = intraCustomersState
    
    val dailyDataMap = MutableStateFlow<Map<String, com.example.data.model.CustomerEntity>>(emptyMap())
    val summaryBulanLalu = MutableStateFlow(UnitSummaryData())
    val summaryAkhirBulan = MutableStateFlow(UnitSummaryData())
    val summaryDaily = MutableStateFlow(UnitSummaryData())
    val kolekSummaryBulanLalu = MutableStateFlow(KolekSummaryData())
    val kolekSummaryAkhirBulan = MutableStateFlow(KolekSummaryData())
    val kolekSummaryDaily = MutableStateFlow(KolekSummaryData())
    val mantriSummaryBulanLalu = MutableStateFlow<Map<String, MantriDetailData>>(emptyMap())
    val mantriSummaryAkhirBulan = MutableStateFlow<Map<String, MantriDetailData>>(emptyMap())
    val mantriSummaryDaily = MutableStateFlow<Map<String, MantriDetailData>>(emptyMap())
    val di319Rows = MutableStateFlow<List<com.example.data.model.Di319Row>>(emptyList())
    val collectionReportRows = MutableStateFlow<List<com.example.data.network.CollectionReportInfo>>(emptyList())
    val collectionReportMap: StateFlow<Map<String, com.example.data.network.CollectionReportInfo>> =
        collectionReportRows
            .map { rows -> SpreadsheetService.buildCollectionReportLookupMap(rows) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val bulanLaluCustomers = MutableStateFlow<List<com.example.data.model.CustomerEntity>>(emptyList())
    val akhirBulanCustomers = MutableStateFlow<List<com.example.data.model.CustomerEntity>>(emptyList())
    val dailyCustomers = MutableStateFlow<List<com.example.data.model.CustomerEntity>>(emptyList())
    val lw325DailyCustomers = MutableStateFlow<List<com.example.data.model.CustomerEntity>>(emptyList())

    val lastSyncMetadata: StateFlow<com.example.data.model.SyncMetadataEntity?> =
        repository.observeLastSyncMetadata()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val isNetworkConnected: StateFlow<Boolean> =
        repository.observeNetworkConnectivity(application)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = repository.isNetworkAvailable(application)
            )
    val isShowingCachedOfflineData = MutableStateFlow(false)
    val isRefreshing = MutableStateFlow(false)
    val errorMessage = MutableStateFlow<String?>(null)
    private var syncJob: kotlinx.coroutines.Job? = null
    
    // Dashboard Period and Summaries (Decoupled from Monitoring and Kelolaan)
    val dashboardPeriodSource = MutableStateFlow("DAILY")
    val dashboardMonthlySummary = MutableStateFlow<Map<Int, UnitSummaryData>>(emptyMap())
    val dashboardMonthlyKolekSummary = MutableStateFlow<Map<Int, KolekSummaryData>>(emptyMap())
    val dashboardMonthlyMantriSummary = MutableStateFlow<Map<Int, Map<String, MantriDetailData>>>(emptyMap())
    val dashboardMonthlyRealisasi = MutableStateFlow<Map<Int, MonthlyRealisasiSnapshot>>(emptyMap())

    // Independent Filter Mantri per Menu
    val filterMantriDashboard = MutableStateFlow("SEMUA")

    // 12-Month Kolek, Tunggakan & OS (Bakidebet) History for Customer Detail Dialog & Pipeline Pinjaman (from LW321 All Links)
    private val monthlyLw321KolekCache = java.util.concurrent.ConcurrentHashMap<Int, Map<String, String>>()
    private val monthlyLw321TunggakanCache = java.util.concurrent.ConcurrentHashMap<Int, Map<String, Double>>()
    private val monthlyLw321OsCache = java.util.concurrent.ConcurrentHashMap<Int, Map<String, Double>>()
    private val sessionSyncedHistoryMonths = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    val monthlyKolekHistoryByMonth = MutableStateFlow<Map<Int, Map<String, String>>>(emptyMap())
    val monthlyCustomersByMonth = MutableStateFlow<Map<Int, List<com.example.data.model.CustomerEntity>>>(emptyMap())
    val monthlyKolekHistory = MutableStateFlow<Map<Int, String>>(emptyMap())
    val monthlyTunggakanHistory = MutableStateFlow<Map<Int, Double?>>(emptyMap())
    val monthlyOsHistory = MutableStateFlow<Map<Int, Double?>>(emptyMap())
    val isMonthlyKolekLoading = MutableStateFlow(false)
    private val isPrefetchingMonthlyHistory = MutableStateFlow(false)
    private var prefetchMonthlyHistoryJob: kotlinx.coroutines.Job? = null
    private var loadLocalCacheJob: kotlinx.coroutines.Job? = null
    private var loadCustomerMonthlyHistoryJob: kotlinx.coroutines.Job? = null
    @Volatile
    private var activeMonthlySyncDeferred: kotlinx.coroutines.CompletableDeferred<Unit>? = null
    private val monthlyHistorySyncMutex = kotlinx.coroutines.sync.Mutex()
    @Volatile
    private var lastMonthlyHistoryCustomerKey: String = ""
    private val lastMonthlyHistoryLookupKeys = java.util.concurrent.CopyOnWriteArrayList<String>()

    private fun isMonthHistoryDirty(month: Int, currentUrl: String): Boolean {
        if (sharedPrefs.getBoolean("lw321_all_dirty_$month", false)) return true
        val trimmed = currentUrl.trim()
        val syncedUrl = sharedPrefs.getString("lw321_all_synced_url_$month", "") ?: ""
        return syncedUrl.isNotBlank() && trimmed.isNotBlank() && syncedUrl != trimmed
    }

    private fun markMonthHistorySynced(month: Int, url: String) {
        sharedPrefs.edit()
            .remove("lw321_all_dirty_$month")
            .putString("lw321_all_synced_url_$month", url.trim())
            .apply()
    }

    private fun computeRecentHistoryMonthKeys(monthWindow: Int = 12): Set<Int> {
        val cal = java.util.Calendar.getInstance()
        val fallbackY = cal.get(java.util.Calendar.YEAR)
        val fallbackM = cal.get(java.util.Calendar.MONTH) + 1
        val refParsed = DateTenorUtils.parseYearMonthDay(periodDateDaily.value)
            ?: DateTenorUtils.parseYearMonthDay(periodDateAkhirBulan.value)
            ?: DateTenorUtils.parseYearMonthDay(periodDateBulanLalu.value)
        val refYear = refParsed?.first ?: fallbackY
        val refMonth = refParsed?.second ?: fallbackM
        val result = LinkedHashSet<Int>(monthWindow)
        for (offset in -(monthWindow - 1)..0) {
            val totalMonths = refYear * 12 + (refMonth - 1) + offset
            val yr = totalMonths.floorDiv(12)
            val mo = (totalMonths % 12 + 12) % 12 + 1
            val key = if (yr % 2 == 0) mo + 12 else mo
            result.add(key)
        }
        return result
    }

    private suspend fun cacheMonthlyCustomerSnapshotIfRecent(
        month: Int,
        url: String?,
        offlineContent: String?,
        recentEntityKeys: Set<Int>
    ): Boolean {
        if (month !in recentEntityKeys) return false
        if (url.isNullOrBlank() && offlineContent.isNullOrBlank()) return false
        return try {
            val monthMap = repository.getDailyInfo(url, offlineContent)
            val uniqueMonth = withContext(Dispatchers.Default) { getDistinctCustomers(monthMap) }
            if (uniqueMonth.isNotEmpty()) {
                repository.savePeriodCustomers("PERIOD_LW321_ALL_$month", uniqueMonth)
                monthlyCustomersByMonth.value = monthlyCustomersByMonth.value + (month to uniqueMonth)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            android.util.Log.w("CustomerViewModel", "Failed caching recent month $month customer snapshot", e)
            false
        }
    }

    private fun publishMonthlyKolekHistory() {
        monthlyKolekHistoryByMonth.value = monthlyLw321KolekCache.entries.associate { it.key to it.value }
        val activeKeys = lastMonthlyHistoryLookupKeys.toList()
        if (lastMonthlyHistoryCustomerKey.isNotBlank() && activeKeys.isNotEmpty()) {
            val updatedKolek = monthlyKolekHistory.value.toMutableMap()
            val updatedTgk = monthlyTunggakanHistory.value.toMutableMap()
            val updatedOs = monthlyOsHistory.value.toMutableMap()
            var changed = false
            for (m in 1..24) {
                val kMap = monthlyLw321KolekCache[m]
                val tMap = monthlyLw321TunggakanCache[m]
                val oMap = monthlyLw321OsCache[m]
                if (kMap != null) {
                    val kVal = activeKeys.firstNotNullOfOrNull { k -> kMap[k] } ?: "-"
                    if (updatedKolek[m] != kVal) {
                        updatedKolek[m] = kVal
                        changed = true
                    }
                }
                if (tMap != null) {
                    val tVal = activeKeys.firstNotNullOfOrNull { k -> tMap[k] }
                    if (updatedTgk[m] != tVal || !updatedTgk.containsKey(m)) {
                        updatedTgk[m] = tVal
                        changed = true
                    }
                }
                if (oMap != null) {
                    val oVal = activeKeys.firstNotNullOfOrNull { k -> oMap[k] }
                    if (updatedOs[m] != oVal || !updatedOs.containsKey(m)) {
                        updatedOs[m] = oVal
                        changed = true
                    }
                }
            }
            if (changed) {
                monthlyKolekHistory.value = updatedKolek
                monthlyTunggakanHistory.value = updatedTgk
                monthlyOsHistory.value = updatedOs
            }
        }
    }

    private fun buildHistoryMapsFromEntities(
        list: List<com.example.data.model.CustomerEntity>
    ): SpreadsheetService.MonthlyLw321Maps {
        val kolekMap = HashMap<String, String>(list.size * 4)
        val tgkMap = HashMap<String, Double>(list.size * 4)
        val osMap = HashMap<String, Double>(list.size * 4)
        for (item in list) {
            val k = item.kolek.trim()
            val t = item.totalTunggakan
            val o = item.osPinjaman
            val keys = ArrayList<String>(7)
            val rawRek = item.noRekening.trim()
            if (rawRek.isNotBlank()) {
                keys.add(rawRek)
                val cleanRek = rawRek.filter { it.isDigit() }
                if (cleanRek.isNotBlank()) {
                    keys.add(cleanRek)
                    val noZeroRek = cleanRek.trimStart('0')
                    if (noZeroRek.isNotBlank()) keys.add(noZeroRek)
                    if (cleanRek.length >= 15) keys.add(cleanRek.takeLast(15))
                }
                val fmt15 = SpreadsheetService.formatRekening15(rawRek)
                if (fmt15.isNotBlank()) keys.add(fmt15)
            }
            val rawCif = item.cif.trim()
            if (rawCif.isNotBlank()) {
                val cleanCif = rawCif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                if (cleanCif.isNotBlank()) {
                    keys.add(cleanCif)
                    keys.add("CIF-$cleanCif")
                }
            }
            for (key in keys) {
                if (k.isNotBlank()) kolekMap.putIfAbsent(key, k)
                tgkMap.putIfAbsent(key, t)
                osMap.putIfAbsent(key, o)
            }
        }
        return SpreadsheetService.MonthlyLw321Maps(kolekMap, tgkMap, osMap)
    }

    // Prior Month Kolek Map for Dashboard Kolek Downgrade & Upgrade (from LW321 All)
    val priorMonthLw321KolekMap = MutableStateFlow<Map<String, String>>(emptyMap())
    
    val loggedInPN = MutableStateFlow(sharedPrefs.getString("logged_in_pn", "") ?: "")
    val loggedInMantriDetails: StateFlow<String> = combine(loggedInPN, intraCustomersState) { pn, customers ->
        if (pn.isBlank()) ""
        else {
            val cleanPn = pn.trim()
            val rawDigits = REGEX_PN_DIGITS.find(cleanPn)?.value ?: cleanPn
            val digits = rawDigits.trimStart('0').ifEmpty { rawDigits }

            fun cleanName(n: String): String {
                val c = n.replace(REGEX_MANTRI_DIGITS, "").replace(REGEX_LEADING_UNDERSCORE_WS, "").trim()
                if (c.isBlank()) return ""
                val up = c.uppercase()
                if (INVALID_MANTRI_DETAIL_WORDS.contains(up) || INVALID_MANTRI_DETAIL_WORDS.any { up.startsWith("$it ") || up.endsWith(" $it") }) return ""
                return c.split(" ").filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
            }

            val match = customers.find { cust ->
                val custPn = cust.pnMantri.trim()
                val custDigits = custPn.filter { it.isDigit() }.trimStart('0')
                (custDigits.isNotBlank() && custDigits == digits) ||
                    (cust.namaMantri.isNotBlank() && cleanName(cust.namaMantri).isNotBlank() && cust.namaMantri.contains(cleanPn, ignoreCase = true))
            }

            val foundName = when {
                match != null && cleanName(match.namaMantri).isNotBlank() ->
                    cleanName(match.namaMantri)
                digits == "207803" || cleanPn.contains("207803") ->
                    "Nurul Mubin"
                cleanPn.contains(" - ") && cleanName(cleanPn.substringAfter(" - ")).isNotBlank() ->
                    cleanName(cleanPn.substringAfter(" - "))
                !cleanPn.any { it.isDigit() } && cleanName(cleanPn).isNotBlank() ->
                    cleanName(cleanPn)
                else -> ""
            }

            when {
                !digits.any { it.isDigit() } -> foundName.ifBlank { cleanPn }
                foundName.isNotBlank() -> "$digits - $foundName"
                else -> digits
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun saveLogin(pn: String) {
        val trimmed = pn.trim()
        sharedPrefs.edit().putString("logged_in_pn", trimmed).apply()
        loggedInPN.value = trimmed
        com.example.widget.KelolaanWidgetProvider.notifyDataChanged(getApplication())
        viewModelScope.launch(Dispatchers.IO) {
            if (repository.getTotalCustomersCount() == 0 &&
                (isOfflineModeEnabled.value || repository.isNetworkAvailable(getApplication()))
            ) {
                refreshSpreadsheetData(force = true)
            }
        }
    }

    fun logoff() {
        sharedPrefs.edit().remove("logged_in_pn").apply()
        loggedInPN.value = ""
        com.example.widget.KelolaanWidgetProvider.notifyDataChanged(getApplication())
    }

    fun saveLink(key: String, url: String) {
        val trimmed = url.trim()
        sharedPrefs.edit().putString(key, trimmed).apply()
        when(key) {
            "url_1" -> {
                val prev = url1.value
                url1.value = trimmed
                urlLw321BlnLalu.value = trimmed
                sharedPrefs.edit().putString("url_lw321_bln_lalu", trimmed).apply()
                if (prev != trimmed) {
                    periodDateBulanLalu.value = ""
                    sharedPrefs.edit().remove("period_date_bulan_lalu").apply()
                    bulanLaluCustomers.value = emptyList()
                    summaryBulanLalu.value = UnitSummaryData()
                    kolekSummaryBulanLalu.value = KolekSummaryData()
                    mantriSummaryBulanLalu.value = emptyMap()
                    viewModelScope.launch(Dispatchers.IO) { repository.clearPeriodCustomers("PERIOD_BULAN_LALU") }
                }
            }
            "url_2" -> {
                val prev = url2.value
                url2.value = trimmed
                if (prev != trimmed) {
                    periodDateAkhirBulan.value = ""
                    sharedPrefs.edit().remove("period_date_akhir_bulan").apply()
                    akhirBulanCustomers.value = emptyList()
                    summaryAkhirBulan.value = UnitSummaryData()
                    kolekSummaryAkhirBulan.value = KolekSummaryData()
                    mantriSummaryAkhirBulan.value = emptyMap()
                    viewModelScope.launch(Dispatchers.IO) { repository.clearPeriodCustomers("PERIOD_AKHIR_BULAN") }
                }
            }
            "url_3" -> {
                val prev = url3.value
                url3.value = trimmed
                if (prev != trimmed) {
                    periodDateDaily.value = ""
                    sharedPrefs.edit().remove("period_date_daily").apply()
                    dailyDataMap.value = emptyMap()
                    dailyCustomers.value = emptyList()
                    summaryDaily.value = UnitSummaryData()
                    kolekSummaryDaily.value = KolekSummaryData()
                    mantriSummaryDaily.value = emptyMap()
                    viewModelScope.launch(Dispatchers.IO) { repository.clearPeriodCustomers("PERIOD_DAILY") }
                }
            }
            "url_4" -> url4.value = trimmed
            "url_lw321_bln_lalu" -> {
                val prev = urlLw321BlnLalu.value
                urlLw321BlnLalu.value = trimmed
                url1.value = trimmed
                sharedPrefs.edit().putString("url_1", trimmed).apply()
                if (prev != trimmed) {
                    periodDateBulanLalu.value = ""
                    sharedPrefs.edit().remove("period_date_bulan_lalu").apply()
                    bulanLaluCustomers.value = emptyList()
                    summaryBulanLalu.value = UnitSummaryData()
                    kolekSummaryBulanLalu.value = KolekSummaryData()
                    mantriSummaryBulanLalu.value = emptyMap()
                    viewModelScope.launch(Dispatchers.IO) { repository.clearPeriodCustomers("PERIOD_BULAN_LALU") }
                }
            }
            "url_lw325" -> {
                urlLw325.value = trimmed
                eUrl1.value = trimmed
                sharedPrefs.edit().putString("e_url_1", trimmed).apply()
            }
            "e_url_1" -> {
                eUrl1.value = trimmed
                urlLw325.value = trimmed
                sharedPrefs.edit().putString("url_lw325", trimmed).apply()
            }
            "e_url_2" -> eUrl2.value = trimmed
            "k_url_1" -> kUrl1.value = trimmed
            "di319_url" -> di319Url.value = trimmed
            "lw325_daily_url" -> lw325DailyUrl.value = trimmed
            "collection_report_url" -> collectionReportUrl.value = trimmed
            "link_database_url" -> {
                linkDatabaseUrl.value = trimmed
                if (url4.value.isBlank()) {
                    url4.value = trimmed
                    sharedPrefs.edit().putString("url_4", trimmed).apply()
                }
            }
        }
    }

    fun saveLw321AllLink(month: Int, url: String) {
        val trimmed = url.trim()
        val prevUrl = lw321AllUrls[month]?.value ?: ""
        sharedPrefs.edit().putString("lw321_all_$month", trimmed).apply()
        lw321AllUrls[month]?.value = trimmed
        if (prevUrl != trimmed) {
            sharedPrefs.edit().putBoolean("lw321_all_dirty_$month", true).apply()
            sessionSyncedHistoryMonths.remove(month)
            monthlyLw321KolekCache.remove(month)
            monthlyLw321TunggakanCache.remove(month)
            monthlyLw321OsCache.remove(month)
            monthlyCustomersByMonth.value = monthlyCustomersByMonth.value - month
            dashboardMonthlySummary.value = dashboardMonthlySummary.value - month
            dashboardMonthlyKolekSummary.value = dashboardMonthlyKolekSummary.value - month
            dashboardMonthlyMantriSummary.value = dashboardMonthlyMantriSummary.value - month
            publishMonthlyKolekHistory()
            viewModelScope.launch(Dispatchers.IO) {
                repository.clearMonthlyHistory(month)
            }
        }
    }

    fun saveMasterLinkUrl(url: String) {
        val trimmed = url.trim()
        masterLinkUrl.value = trimmed
        sharedPrefs.edit().putString("master_link_url", trimmed).apply()
    }

    fun clearMasterLinkStatus() {
        masterLinkStatusMessage.value = null
    }

    private fun getCurrentLinkValue(normalizedKey: String): String {
        if (normalizedKey.startsWith("lw321_all_")) {
            val month = normalizedKey.removePrefix("lw321_all_").toIntOrNull()
            return if (month != null) lw321AllUrls[month]?.value.orEmpty() else ""
        }
        return when (normalizedKey) {
            "url_1" -> url1.value
            "url_2" -> url2.value
            "url_3" -> url3.value
            "url_4" -> url4.value
            "e_url_1" -> eUrl1.value
            "e_url_2" -> eUrl2.value
            "k_url_1" -> kUrl1.value
            "di319_url" -> di319Url.value
            "lw325_daily_url" -> lw325DailyUrl.value
            "collection_report_url" -> collectionReportUrl.value
            else -> ""
        }
    }

    fun applyMasterLinksFromUrl(
        rawUrl: String,
        overwriteExisting: Boolean = true,
        syncAfterApply: Boolean = false
    ) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            masterLinkStatusMessage.value = false to "Harap masukkan link Master Spreadsheet terlebih dahulu."
            return
        }
        saveMasterLinkUrl(trimmed)

        viewModelScope.launch(Dispatchers.IO) {
            isApplyingMasterLink.value = true
            masterLinkStatusMessage.value = null
            try {
                val csv = SpreadsheetService.downloadSpreadsheetCsv(trimmed)
                if (csv.isBlank()) {
                    masterLinkStatusMessage.value = false to "Gagal mengunduh Master Sheet. Pastikan link Google Sheets valid dan aksesnya 'Siapa saja yang memiliki link (Viewer)'."
                    return@launch
                }

                val entries = SpreadsheetService.parseMasterLinksCsv(csv)
                if (entries.isEmpty()) {
                    masterLinkStatusMessage.value = false to "Format 3 kolom (key, nama, url) tidak terbaca atau belum ada URL valid di Master Sheet."
                    return@launch
                }

                var updatedCount = 0
                var skippedExistingCount = 0

                entries.forEach { entry ->
                    val current = getCurrentLinkValue(entry.key)
                    if (!overwriteExisting && current.isNotBlank()) {
                        skippedExistingCount++
                        return@forEach
                    }
                    if (entry.key.startsWith("lw321_all_")) {
                        val month = entry.key.removePrefix("lw321_all_").toIntOrNull()
                        if (month != null && month in 1..24) {
                            saveLw321AllLink(month, entry.url)
                            updatedCount++
                        }
                    } else {
                        saveLink(entry.key, entry.url)
                        updatedCount++
                    }
                }

                val msg = buildString {
                    append("$updatedCount kolom link berhasil diisi dari Master Sheet")
                    if (skippedExistingCount > 0) {
                        append(" ($skippedExistingCount kolom yang sudah terisi dipertahankan)")
                    }
                    append(".")
                }
                masterLinkStatusMessage.value = true to msg

                if (syncAfterApply && updatedCount > 0 && !isOfflineModeEnabled.value) {
                    refreshSpreadsheetData(force = true)
                }
            } catch (e: Exception) {
                masterLinkStatusMessage.value = false to "Terjadi kesalahan saat membaca Master Link: ${e.message ?: "Unknown error"}"
            } finally {
                isApplyingMasterLink.value = false
            }
        }
    }

    fun setBottomNav(menu: String) {
        selectedBottomNav.value = menu
        sharedPrefs.edit().putString("last_selected_bottom_nav", menu).apply()
        when (menu) {
            "BERANDA" -> {
                loadAllMonthlyChartData()
                if (summaryDaily.value.debtors == 0) {
                    loadSummaryForPeriod("DAILY")
                }
                if (summaryAkhirBulan.value.debtors == 0) {
                    loadSummaryForPeriod("AKHIR_BULAN")
                }
            }
            "MONITORING" -> {
                val current = selectedMenu.value
                if (current !in listOf("INTRAKOMP", "EKSTRAKOMP", "SIMPANAN")) {
                    selectMenu("INTRAKOMP")
                }
            }
            "KELOLAAN" -> {
                selectMenu("KELOLAAN")
            }
            "RENCANA" -> selectMenu("KUNJUNGAN")
            "DASHBOARD" -> {
                if (dashboardPeriodSource.value != "DAILY") {
                    selectDashboardPeriodSource("DAILY")
                } else if (summaryDaily.value.debtors == 0) {
                    loadSummaryForPeriod("DAILY")
                }
            }
        }
    }

    /**
     * Period source handler exclusively for Dashboard menu (Bulan Lalu, Akhir Bulan, Daily, 01 Jan - 12 Des).
     * Does NOT affect Monitoring or Kelolaan menus.
     */
    fun selectDashboardPeriodSource(source: String) {
        dashboardPeriodSource.value = source
        loadSummaryForPeriod(source)
    }

    fun loadSummaryForPeriod(source: String, forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val isOffline = isOfflineModeEnabled.value
            val hasNetwork = isOffline || repository.isNetworkAvailable(getApplication())
            when {
                source.startsWith("BULAN_") -> {
                    val m = source.removePrefix("BULAN_").toIntOrNull()
                    if (m != null && m in 1..12) {
                        loadDashboardMonthlyData(m)
                    }
                }
                source == "BULAN_LALU" -> {
                    try {
                        if (!forceRefresh) {
                            if (bulanLaluCustomers.value.isNotEmpty() && summaryBulanLalu.value.debtors > 0) {
                                return@launch
                            }
                            val cachedPeriod = repository.getCachedPeriodCustomers("PERIOD_BULAN_LALU")
                            if (cachedPeriod.isNotEmpty()) {
                                val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                    Triple(
                                        UnitSummaryData(os = cachedPeriod.sumOf { it.osPinjaman }, debtors = cachedPeriod.size),
                                        calculateKolekSummary(cachedPeriod),
                                        calculateMantriSummaries(cachedPeriod)
                                    )
                                }
                                bulanLaluCustomers.value = cachedPeriod
                                summaryBulanLalu.value = sumData
                                kolekSummaryBulanLalu.value = kolekData
                                mantriSummaryBulanLalu.value = mantriData
                                persistCurrentSummaries()
                                return@launch
                            }
                        }

                        val content = if (isOffline) getOfflineFileContent("url_1") else null
                        val url = if (!isOffline) (url1.value.ifBlank { urlLw321BlnLalu.value }) else null
                        val canFetch = (!content.isNullOrBlank()) || (!url.isNullOrBlank() && hasNetwork)
                        val map = if (canFetch) repository.getDailyInfo(url, content) else emptyMap()
                        val unique = withContext(Dispatchers.Default) { getDistinctCustomers(map) }
                        if (unique.isNotEmpty()) {
                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                Triple(
                                    UnitSummaryData(os = unique.sumOf { it.osPinjaman }, debtors = unique.size),
                                    calculateKolekSummary(unique),
                                    calculateMantriSummaries(unique)
                                )
                            }
                            repository.savePeriodCustomers("PERIOD_BULAN_LALU", unique)
                            bulanLaluCustomers.value = unique
                            summaryBulanLalu.value = sumData
                            kolekSummaryBulanLalu.value = kolekData
                            mantriSummaryBulanLalu.value = mantriData
                        } else {
                            val cachedPeriod = repository.getCachedPeriodCustomers("PERIOD_BULAN_LALU")
                            val fallbackList = if (cachedPeriod.isNotEmpty()) {
                                cachedPeriod
                            } else {
                                val current = repository.getCustomersFlow("INTRAKOMP").first().ifEmpty {
                                    customersList.value.filter { it.menuType == "INTRAKOMP" }.ifEmpty { customersList.value }
                                }
                                withContext(Dispatchers.Default) {
                                    current.map { cust ->
                                        val bLalu = cust.kolekBlnLalu.ifBlank { cust.kolek }
                                        cust.copy(kolek = bLalu)
                                    }
                                }
                            }
                            if (fallbackList.isNotEmpty()) {
                                val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                    Triple(
                                        UnitSummaryData(os = fallbackList.sumOf { it.osPinjaman }, debtors = fallbackList.size),
                                        calculateKolekSummary(fallbackList),
                                        calculateMantriSummaries(fallbackList)
                                    )
                                }
                                bulanLaluCustomers.value = fallbackList
                                summaryBulanLalu.value = sumData
                                kolekSummaryBulanLalu.value = kolekData
                                mantriSummaryBulanLalu.value = mantriData
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        android.util.Log.e("CustomerViewModel", "Failed to load bln lalu summary", e)
                        val cachedPeriod = repository.getCachedPeriodCustomers("PERIOD_BULAN_LALU")
                        val fallbackList = if (cachedPeriod.isNotEmpty()) {
                            cachedPeriod
                        } else {
                            val current = customersList.value.filter { it.menuType == "INTRAKOMP" }.ifEmpty { customersList.value }
                            current.map { cust ->
                                val bLalu = cust.kolekBlnLalu.ifBlank { cust.kolek }
                                cust.copy(kolek = bLalu)
                            }
                        }
                        if (fallbackList.isNotEmpty()) {
                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                Triple(
                                    UnitSummaryData(os = fallbackList.sumOf { it.osPinjaman }, debtors = fallbackList.size),
                                    calculateKolekSummary(fallbackList),
                                    calculateMantriSummaries(fallbackList)
                                )
                            }
                            bulanLaluCustomers.value = fallbackList
                            summaryBulanLalu.value = sumData
                            kolekSummaryBulanLalu.value = kolekData
                            mantriSummaryBulanLalu.value = mantriData
                        }
                    }
                }
                source == "AKHIR_BULAN" -> {
                    try {
                        if (!forceRefresh) {
                            if (bulanLaluCustomers.value.isEmpty()) {
                                val cachedBlnLalu = repository.getCachedPeriodCustomers("PERIOD_BULAN_LALU")
                                if (cachedBlnLalu.isNotEmpty()) {
                                    val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                        Triple(
                                            UnitSummaryData(os = cachedBlnLalu.sumOf { it.osPinjaman }, debtors = cachedBlnLalu.size),
                                            calculateKolekSummary(cachedBlnLalu),
                                            calculateMantriSummaries(cachedBlnLalu)
                                        )
                                    }
                                    bulanLaluCustomers.value = cachedBlnLalu
                                    summaryBulanLalu.value = sumData
                                    kolekSummaryBulanLalu.value = kolekData
                                    mantriSummaryBulanLalu.value = mantriData
                                }
                            }
                            if (akhirBulanCustomers.value.isNotEmpty() && summaryAkhirBulan.value.debtors > 0) {
                                return@launch
                            }
                            val cachedPeriod = repository.getCachedPeriodCustomers("PERIOD_AKHIR_BULAN")
                            if (cachedPeriod.isNotEmpty()) {
                                val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                    Triple(
                                        UnitSummaryData(os = cachedPeriod.sumOf { it.osPinjaman }, debtors = cachedPeriod.size),
                                        calculateKolekSummary(cachedPeriod),
                                        calculateMantriSummaries(cachedPeriod)
                                    )
                                }
                                akhirBulanCustomers.value = cachedPeriod
                                summaryAkhirBulan.value = sumData
                                kolekSummaryAkhirBulan.value = kolekData
                                mantriSummaryAkhirBulan.value = mantriData
                                persistCurrentSummaries()
                                return@launch
                            }
                        } else if (bulanLaluCustomers.value.isEmpty()) {
                            loadSummaryForPeriod("BULAN_LALU", forceRefresh = false)
                        }

                        val content = if (isOffline) getOfflineFileContent("url_2") else null
                        val url = if (!isOffline) url2.value else null
                        val canFetch = (!content.isNullOrBlank()) || (!url.isNullOrBlank() && hasNetwork)
                        val map = if (canFetch) repository.getDailyInfo(url, content) else emptyMap()
                        val unique = withContext(Dispatchers.Default) { getDistinctCustomers(map) }
                        if (unique.isNotEmpty()) {
                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                Triple(
                                    UnitSummaryData(os = unique.sumOf { it.osPinjaman }, debtors = unique.size),
                                    calculateKolekSummary(unique),
                                    calculateMantriSummaries(unique)
                                )
                            }
                            repository.savePeriodCustomers("PERIOD_AKHIR_BULAN", unique)
                            akhirBulanCustomers.value = unique
                            summaryAkhirBulan.value = sumData
                            kolekSummaryAkhirBulan.value = kolekData
                            mantriSummaryAkhirBulan.value = mantriData
                        } else {
                            val cachedPeriod = repository.getCachedPeriodCustomers("PERIOD_AKHIR_BULAN")
                            val current = if (cachedPeriod.isNotEmpty()) {
                                cachedPeriod
                            } else {
                                repository.getCustomersFlow("INTRAKOMP").first().ifEmpty {
                                    customersList.value.filter { it.menuType == "INTRAKOMP" }.ifEmpty { customersList.value }
                                }
                            }
                            if (current.isNotEmpty()) {
                                val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                    Triple(
                                        UnitSummaryData(os = current.sumOf { it.osPinjaman }, debtors = current.size),
                                        calculateKolekSummary(current),
                                        calculateMantriSummaries(current)
                                    )
                                }
                                akhirBulanCustomers.value = current
                                summaryAkhirBulan.value = sumData
                                kolekSummaryAkhirBulan.value = kolekData
                                mantriSummaryAkhirBulan.value = mantriData
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        android.util.Log.e("CustomerViewModel", "Failed to load akhir bln summary", e)
                        val cachedPeriod = repository.getCachedPeriodCustomers("PERIOD_AKHIR_BULAN")
                        if (cachedPeriod.isNotEmpty()) {
                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                Triple(
                                    UnitSummaryData(os = cachedPeriod.sumOf { it.osPinjaman }, debtors = cachedPeriod.size),
                                    calculateKolekSummary(cachedPeriod),
                                    calculateMantriSummaries(cachedPeriod)
                                )
                            }
                            akhirBulanCustomers.value = cachedPeriod
                            summaryAkhirBulan.value = sumData
                            kolekSummaryAkhirBulan.value = kolekData
                            mantriSummaryAkhirBulan.value = mantriData
                        }
                    }
                }
                source == "DAILY" -> {
                    try {
                        if (!forceRefresh) {
                            if (akhirBulanCustomers.value.isEmpty()) {
                                val cachedAkhir = repository.getCachedPeriodCustomers("PERIOD_AKHIR_BULAN")
                                if (cachedAkhir.isNotEmpty()) {
                                    val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                        Triple(
                                            UnitSummaryData(os = cachedAkhir.sumOf { it.osPinjaman }, debtors = cachedAkhir.size),
                                            calculateKolekSummary(cachedAkhir),
                                            calculateMantriSummaries(cachedAkhir)
                                        )
                                    }
                                    akhirBulanCustomers.value = cachedAkhir
                                    summaryAkhirBulan.value = sumData
                                    kolekSummaryAkhirBulan.value = kolekData
                                    mantriSummaryAkhirBulan.value = mantriData
                                }
                            }
                            if (dailyCustomers.value.isNotEmpty() && dailyDataMap.value.isNotEmpty() && summaryDaily.value.debtors > 0) {
                                return@launch
                            }
                            val cachedDaily = repository.getCachedPeriodCustomers("PERIOD_DAILY")
                            if (cachedDaily.isNotEmpty()) {
                                val lookupMap = if (dailyDataMap.value.isEmpty()) {
                                    withContext(Dispatchers.Default) { buildLookupMapFromEntities(cachedDaily) }
                                } else null
                                val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                    Triple(
                                        UnitSummaryData(os = cachedDaily.sumOf { it.osPinjaman }, debtors = cachedDaily.size),
                                        calculateKolekSummary(cachedDaily),
                                        calculateMantriSummaries(cachedDaily)
                                    )
                                }
                                dailyCustomers.value = cachedDaily
                                if (lookupMap != null) dailyDataMap.value = lookupMap
                                summaryDaily.value = sumData
                                kolekSummaryDaily.value = kolekData
                                mantriSummaryDaily.value = mantriData
                                persistCurrentSummaries()
                                return@launch
                            }
                        } else if (akhirBulanCustomers.value.isEmpty()) {
                            loadSummaryForPeriod("AKHIR_BULAN", forceRefresh = false)
                        }

                        val content = if (isOffline) getOfflineFileContent("url_3") else null
                        val url = if (!isOffline) url3.value else null
                        val canFetch = (!content.isNullOrBlank()) || (!url.isNullOrBlank() && hasNetwork)
                        val map = if (canFetch) repository.getDailyInfo(url, content) else emptyMap()
                        val unique = withContext(Dispatchers.Default) { getDistinctCustomers(map) }
                        if (map.isNotEmpty() && unique.isNotEmpty()) {
                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                Triple(
                                    UnitSummaryData(os = unique.sumOf { it.osPinjaman }, debtors = unique.size),
                                    calculateKolekSummary(unique),
                                    calculateMantriSummaries(unique)
                                )
                            }
                            dailyDataMap.value = map
                            repository.savePeriodCustomers("PERIOD_DAILY", unique)
                            dailyCustomers.value = unique
                            summaryDaily.value = sumData
                            kolekSummaryDaily.value = kolekData
                            mantriSummaryDaily.value = mantriData
                        } else if (dailyCustomers.value.isEmpty() || dailyDataMap.value.isEmpty()) {
                            val cachedDaily = repository.getCachedPeriodCustomers("PERIOD_DAILY")
                            if (cachedDaily.isNotEmpty()) {
                                val lookupMap = if (dailyDataMap.value.isEmpty()) {
                                    withContext(Dispatchers.Default) { buildLookupMapFromEntities(cachedDaily) }
                                } else null
                                val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                    Triple(
                                        UnitSummaryData(os = cachedDaily.sumOf { it.osPinjaman }, debtors = cachedDaily.size),
                                        calculateKolekSummary(cachedDaily),
                                        calculateMantriSummaries(cachedDaily)
                                    )
                                }
                                dailyCustomers.value = cachedDaily
                                if (lookupMap != null) dailyDataMap.value = lookupMap
                                summaryDaily.value = sumData
                                kolekSummaryDaily.value = kolekData
                                mantriSummaryDaily.value = mantriData
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        android.util.Log.e("CustomerViewModel", "Failed to load daily summary", e)
                        val cachedDaily = repository.getCachedPeriodCustomers("PERIOD_DAILY")
                        if (cachedDaily.isNotEmpty() && dailyCustomers.value.isEmpty()) {
                            val lookupMap = if (dailyDataMap.value.isEmpty()) {
                                withContext(Dispatchers.Default) { buildLookupMapFromEntities(cachedDaily) }
                            } else null
                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                Triple(
                                    UnitSummaryData(os = cachedDaily.sumOf { it.osPinjaman }, debtors = cachedDaily.size),
                                    calculateKolekSummary(cachedDaily),
                                    calculateMantriSummaries(cachedDaily)
                                )
                            }
                            dailyCustomers.value = cachedDaily
                            if (lookupMap != null) dailyDataMap.value = lookupMap
                            summaryDaily.value = sumData
                            kolekSummaryDaily.value = kolekData
                            mantriSummaryDaily.value = mantriData
                        }
                    }
                }
            }
            persistCurrentSummaries()
        }
    }

    fun loadLw325DailyCustomers(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            fetchAndCacheLw325DailyCustomers(forceRefresh = forceRefresh)
        }
    }

    private suspend fun fetchAndCacheLw325DailyCustomers(forceRefresh: Boolean = false) {
        try {
            if (!forceRefresh) {
                if (lw325DailyCustomers.value.isNotEmpty()) return
                val cached = repository.getCachedPeriodCustomers("PERIOD_LW325_DAILY")
                if (cached.isNotEmpty()) {
                    lw325DailyCustomers.value = cached.map { it.copy(menuType = "EKSTRAKOMP") }
                    return
                }
            }

            val isOffline = isOfflineModeEnabled.value
            val offlineContent = if (isOffline) getOfflineFileContent("lw325_daily_url") else null
            val url = if (!isOffline) lw325DailyUrl.value else null
            if (!isOffline && !url.isNullOrBlank() && !repository.isNetworkAvailable(getApplication())) {
                return
            }
            val offlineLw321 = if (isOffline) getOfflineFileContent("e_url_2") else null
            val lw321Url = if (!isOffline) eUrl2.value.ifBlank { null } else null

            if (!offlineContent.isNullOrBlank() || !url.isNullOrBlank()) {
                val rawList = repository.getLw325DailyCustomers(
                    url = url,
                    offlineContent = offlineContent,
                    lw321DatabaseUrl = lw321Url,
                    offlineLw321Content = offlineLw321
                )
                val unique = rawList.distinctBy {
                    when {
                        it.noRekening.isNotBlank() -> it.noRekening.filter { c -> c.isDigit() }.ifBlank { it.noRekening }
                        it.cif.isNotBlank() -> it.cif.filter { c -> c.isLetterOrDigit() }.ifBlank { it.cif }
                        else -> "${it.namaNasabah}_${it.plafond}"
                    }
                }
                if (unique.isNotEmpty()) {
                    repository.savePeriodCustomers("PERIOD_LW325_DAILY", unique)
                    lw325DailyCustomers.value = unique
                    return
                }
            }

            if (lw325DailyCustomers.value.isEmpty()) {
                val cached = repository.getCachedPeriodCustomers("PERIOD_LW325_DAILY")
                if (cached.isNotEmpty()) {
                    lw325DailyCustomers.value = cached.map { it.copy(menuType = "EKSTRAKOMP") }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("CustomerViewModel", "Failed to load LW325 Daily customers", e)
            if (lw325DailyCustomers.value.isEmpty()) {
                val cached = repository.getCachedPeriodCustomers("PERIOD_LW325_DAILY")
                if (cached.isNotEmpty()) {
                    lw325DailyCustomers.value = cached.map { it.copy(menuType = "EKSTRAKOMP") }
                }
            }
        }
    }

    fun loadDashboardMonthlyData(m: Int) {
        if (dashboardMonthlySummary.value.containsKey(m)) return
        viewModelScope.launch(Dispatchers.IO) {
            val cachedRoomMonth = repository.getCachedPeriodCustomers("PERIOD_LW321_ALL_$m")
            if (cachedRoomMonth.isNotEmpty()) {
                val sumData = UnitSummaryData(
                    os = cachedRoomMonth.sumOf { it.osPinjaman },
                    debtors = cachedRoomMonth.size
                )
                val kolekData = calculateKolekSummary(cachedRoomMonth)
                val mantriData = calculateMantriSummaries(cachedRoomMonth)

                dashboardMonthlySummary.value = dashboardMonthlySummary.value + (m to sumData)
                dashboardMonthlyKolekSummary.value = dashboardMonthlyKolekSummary.value + (m to kolekData)
                dashboardMonthlyMantriSummary.value = dashboardMonthlyMantriSummary.value + (m to mantriData)
                persistCurrentSummaries()
                return@launch
            }

            val isOffline = isOfflineModeEnabled.value
            if (!isOffline && !repository.isNetworkAvailable(getApplication())) {
                isShowingCachedOfflineData.value = true
                return@launch
            }
            val url = lw321AllUrls[m]?.value ?: ""
            val offlineContent = if (isOffline) {
                getOfflineFileContent("lw321_all_$m") ?: getOfflineFileContent("url_2")
            } else null

            if (url.isNotBlank() || !offlineContent.isNullOrBlank()) {
                val monthMap = repository.getDailyInfo(if (isOffline) null else url, offlineContent)
                val uniqueMonth = getDistinctCustomers(monthMap)
                if (uniqueMonth.isNotEmpty()) {
                    repository.savePeriodCustomers("PERIOD_LW321_ALL_$m", uniqueMonth)
                    val sumData = UnitSummaryData(
                        os = uniqueMonth.sumOf { it.osPinjaman },
                        debtors = uniqueMonth.size
                    )
                    val kolekData = calculateKolekSummary(uniqueMonth)
                    val mantriData = calculateMantriSummaries(uniqueMonth)

                    dashboardMonthlySummary.value = dashboardMonthlySummary.value + (m to sumData)
                    dashboardMonthlyKolekSummary.value = dashboardMonthlyKolekSummary.value + (m to kolekData)
                    dashboardMonthlyMantriSummary.value = dashboardMonthlyMantriSummary.value + (m to mantriData)
                    persistCurrentSummaries()
                }
            }
        }
    }

    private val isLoadingMonthlyChart = MutableStateFlow(false)
    @Volatile private var lastRealisasiComputeSignature: String? = null

    fun loadAllMonthlyChartData(forceRefresh: Boolean = false) {
        if (isLoadingMonthlyChart.value && !forceRefresh) return
        if (!forceRefresh &&
            dashboardMonthlySummary.value.size >= 12 &&
            dashboardMonthlyKolekSummary.value.size >= 12 &&
            dashboardMonthlyRealisasi.value.isNotEmpty()
        ) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            isLoadingMonthlyChart.value = true
            try {
                val isOffline = isOfflineModeEnabled.value
                val hasNetwork = isOffline || repository.isNetworkAvailable(getApplication())
                val updatedSummary = dashboardMonthlySummary.value.toMutableMap()
                val updatedKolek = dashboardMonthlyKolekSummary.value.toMutableMap()
                val updatedMantri = dashboardMonthlyMantriSummary.value.toMutableMap()
                var changed = false
                val missingMonths = mutableListOf<Int>()

                val hydratedCustomers = monthlyCustomersByMonth.value.toMutableMap()
                val monthsNeedingRoom = (1..24).filter { m ->
                    val url = lw321AllUrls[m]?.value ?: ""
                    val isDirty = isMonthHistoryDirty(m, url)
                    !forceRefresh && !isDirty && (!updatedSummary.containsKey(m) || !updatedKolek.containsKey(m))
                }

                // 1. Hydrate all Room-cached months concurrently
                if (monthsNeedingRoom.isNotEmpty()) {
                    val roomMonthLists = coroutineScope {
                        monthsNeedingRoom.map { m ->
                            async(Dispatchers.IO) { m to repository.getCachedPeriodCustomers("PERIOD_LW321_ALL_$m") }
                        }.awaitAll()
                    }
                    for ((m, cachedRoomMonth) in roomMonthLists) {
                        if (cachedRoomMonth.isNotEmpty()) {
                            hydratedCustomers[m] = cachedRoomMonth
                            val computed = withContext(Dispatchers.Default) {
                                val sumData = UnitSummaryData(
                                    os = cachedRoomMonth.sumOf { it.osPinjaman },
                                    debtors = cachedRoomMonth.size
                                )
                                val kolekData = calculateKolekSummary(cachedRoomMonth)
                                val mantriData = calculateMantriSummaries(cachedRoomMonth)
                                val historyPair = if (m !in sessionSyncedHistoryMonths && monthlyLw321KolekCache[m].isNullOrEmpty()) {
                                    buildHistoryMapsFromEntities(cachedRoomMonth)
                                } else null
                                Triple(sumData, kolekData, mantriData) to historyPair
                            }
                            updatedSummary[m] = computed.first.first
                            updatedKolek[m] = computed.first.second
                            updatedMantri[m] = computed.first.third
                            computed.second?.let { derived ->
                                if (derived.kolekMap.isNotEmpty()) monthlyLw321KolekCache.putIfAbsent(m, derived.kolekMap)
                                if (derived.tunggakanMap.isNotEmpty()) monthlyLw321TunggakanCache.putIfAbsent(m, derived.tunggakanMap)
                                if (derived.osMap.isNotEmpty()) monthlyLw321OsCache.putIfAbsent(m, derived.osMap)
                            }
                            changed = true
                        } else if (hasNetwork) {
                            missingMonths.add(m)
                        }
                    }
                }
                if (forceRefresh && hasNetwork) {
                    for (m in 1..24) {
                        val url = lw321AllUrls[m]?.value ?: ""
                        if (url.isNotBlank() && m !in missingMonths) missingMonths.add(m)
                    }
                } else if (hasNetwork) {
                    for (m in 1..24) {
                        val url = lw321AllUrls[m]?.value ?: ""
                        if (url.isNotBlank() && isMonthHistoryDirty(m, url) && m !in missingMonths) {
                            missingMonths.add(m)
                        }
                    }
                }

                if (hydratedCustomers.size != monthlyCustomersByMonth.value.size || changed) {
                    monthlyCustomersByMonth.value = hydratedCustomers.toMap()
                }
                if (changed) {
                    dashboardMonthlySummary.value = updatedSummary.toMap()
                    dashboardMonthlyKolekSummary.value = updatedKolek.toMap()
                    dashboardMonthlyMantriSummary.value = updatedMantri.toMap()
                    publishMonthlyKolekHistory()
                }

                // 2. Fetch uncached months concurrently via Flow + Semaphore-bounded Deferred execution (batched UI emissions)
                if (missingMonths.isNotEmpty() && hasNetwork) {
                    val semaphore = Semaphore(4)
                    val monthlyStream = channelFlow {
                        for (m in missingMonths) {
                            val url = lw321AllUrls[m]?.value ?: ""
                            val offlineContent = if (isOffline) {
                                getOfflineFileContent("lw321_all_$m")
                            } else null
                            if (url.isNotBlank() || !offlineContent.isNullOrBlank()) {
                                launch {
                                    semaphore.withPermit {
                                        val monthMap = repository.getDailyInfo(if (isOffline) null else url, offlineContent)
                                        val result = withContext(Dispatchers.Default) {
                                            val uniqueMonth = getDistinctCustomers(monthMap)
                                            if (uniqueMonth.isEmpty()) {
                                                null
                                            } else {
                                                val sumData = UnitSummaryData(
                                                    os = uniqueMonth.sumOf { it.osPinjaman },
                                                    debtors = uniqueMonth.size
                                                )
                                                val kolekData = calculateKolekSummary(uniqueMonth)
                                                val mantriData = calculateMantriSummaries(uniqueMonth)
                                                val historyMaps = buildHistoryMapsFromEntities(uniqueMonth)
                                                Triple(uniqueMonth, sumData, kolekData) to (mantriData to historyMaps)
                                            }
                                        }
                                        if (result != null) {
                                            val (uniqueMonth, sumData, kolekData) = result.first
                                            val (mantriData, historyMaps) = result.second
                                            repository.savePeriodCustomers("PERIOD_LW321_ALL_$m", uniqueMonth)
                                            if (historyMaps.kolekMap.isNotEmpty() || historyMaps.tunggakanMap.isNotEmpty() || historyMaps.osMap.isNotEmpty()) {
                                                repository.saveMonthlyHistory(m, historyMaps.kolekMap, historyMaps.tunggakanMap, historyMaps.osMap)
                                                markMonthHistorySynced(m, url)
                                                sessionSyncedHistoryMonths.add(m)
                                            }
                                            send(m to Pair(uniqueMonth, Triple(sumData, kolekData, mantriData to historyMaps)))
                                        }
                                    }
                                }
                            }
                        }
                    }.flowOn(Dispatchers.IO)

                    var pendingFlushCount = 0
                    var lastEmitMs = android.os.SystemClock.elapsedRealtime()
                    monthlyStream.collect { (m, wrapper) ->
                        val (uniqueMonth, payload) = wrapper
                        val (sumData, kolekData, rest) = payload
                        val (mantriData, historyMaps) = rest
                        hydratedCustomers[m] = uniqueMonth
                        updatedSummary[m] = sumData
                        updatedKolek[m] = kolekData
                        updatedMantri[m] = mantriData
                        if (historyMaps.kolekMap.isNotEmpty()) monthlyLw321KolekCache[m] = historyMaps.kolekMap
                        if (historyMaps.tunggakanMap.isNotEmpty()) monthlyLw321TunggakanCache[m] = historyMaps.tunggakanMap
                        if (historyMaps.osMap.isNotEmpty()) monthlyLw321OsCache[m] = historyMaps.osMap
                        changed = true
                        pendingFlushCount++

                        val nowMs = android.os.SystemClock.elapsedRealtime()
                        if (pendingFlushCount >= 4 || nowMs - lastEmitMs >= 550L) {
                            monthlyCustomersByMonth.value = hydratedCustomers.toMap()
                            dashboardMonthlySummary.value = updatedSummary.toMap()
                            dashboardMonthlyKolekSummary.value = updatedKolek.toMap()
                            dashboardMonthlyMantriSummary.value = updatedMantri.toMap()
                            publishMonthlyKolekHistory()
                            pendingFlushCount = 0
                            lastEmitMs = nowMs
                        }
                    }
                    if (pendingFlushCount > 0) {
                        monthlyCustomersByMonth.value = hydratedCustomers.toMap()
                        dashboardMonthlySummary.value = updatedSummary.toMap()
                        dashboardMonthlyKolekSummary.value = updatedKolek.toMap()
                        dashboardMonthlyMantriSummary.value = updatedMantri.toMap()
                        publishMonthlyKolekHistory()
                    }
                }

                if (changed) {
                    persistCurrentSummaries()
                }
                recomputeMonthlyRealisasiChartInternal(
                    force = forceRefresh || changed,
                    preloadedMonthlyCustomers = hydratedCustomers
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                android.util.Log.e("CustomerViewModel", "Failed to batch load 12-month chart data", e)
            } finally {
                isLoadingMonthlyChart.value = false
            }
        }
    }

    fun refreshMonthlyRealisasiChart(force: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            recomputeMonthlyRealisasiChartInternal(force = force)
        }
    }

    private suspend fun recomputeMonthlyRealisasiChartInternal(
        force: Boolean = false,
        preloadedMonthlyCustomers: Map<Int, List<CustomerEntity>>? = null
    ) {
        try {
            val dailyList = dailyCustomers.value
            val akhirList = akhirBulanCustomers.value
            val blnLaluList = bulanLaluCustomers.value
            val signature = "${dailyList.size}|${akhirList.size}|${blnLaluList.size}|${periodDateDaily.value}|${periodDateAkhirBulan.value}|${periodDateBulanLalu.value}|${dashboardMonthlySummary.value.size}"
            if (!force && signature == lastRealisasiComputeSignature && dashboardMonthlyRealisasi.value.isNotEmpty()) {
                return
            }
            val basePreloaded = preloadedMonthlyCustomers ?: monthlyCustomersByMonth.value
            val (intraList, cachedAllByMonth) = withContext(Dispatchers.IO) {
                val intra = intraCustomersState.value.ifEmpty { repository.getCustomersFlow("INTRAKOMP").first() }
                val missingMonthKeys = (1..24).filter { it !in basePreloaded }
                val byMonth = HashMap<Int, List<CustomerEntity>>(24)
                byMonth.putAll(basePreloaded)
                if (missingMonthKeys.isNotEmpty()) {
                    val monthDeferreds = missingMonthKeys.map { m ->
                        async { m to repository.getCachedPeriodCustomers("PERIOD_LW321_ALL_$m") }
                    }
                    monthDeferreds.awaitAll().forEach { (m, list) ->
                        if (list.isNotEmpty()) byMonth[m] = list
                    }
                }
                intra to byMonth
            }
            val resultMap = withContext(Dispatchers.Default) {
                val activePool = dailyList.ifEmpty { akhirList }.ifEmpty { intraList }

            fun parseYm(dateStr: String): Pair<Int, Int>? {
                val parsed = DateTenorUtils.parseYearMonthDay(dateStr) ?: return null
                return parsed.first to parsed.second
            }

            fun extractTglRealRaw(cust: CustomerEntity): String {
                return cust.tglReal.ifBlank {
                    extractExtraFieldFast(cust.extraColumns, "Tgl Real::", "Tgl Realisasi::", "TGL_REAL::")
                }
            }

            fun extractTglRealYm(cust: CustomerEntity): Pair<Int, Int>? {
                return parseYm(extractTglRealRaw(cust))
            }

            val cal = java.util.Calendar.getInstance()
            val fallbackY = cal.get(java.util.Calendar.YEAR)
            val fallbackM = cal.get(java.util.Calendar.MONTH) + 1

            val dailyYm = if (dailyList.isNotEmpty()) parseYm(periodDateDaily.value) else null
            val akhirYm = if (akhirList.isNotEmpty()) parseYm(periodDateAkhirBulan.value) else null
            val blnLaluYm = if (blnLaluList.isNotEmpty()) parseYm(periodDateBulanLalu.value) else null

            val (endY, endM) = dailyYm ?: akhirYm ?: blnLaluYm ?: (fallbackY to fallbackM)

            fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
                val totalMonths = year * 12 + (month - 1) + delta
                val y = totalMonths.floorDiv(12)
                val m = (totalMonths % 12 + 12) % 12 + 1
                return y to m
            }

            val resultMap = mutableMapOf<Int, MonthlyRealisasiSnapshot>()

            for (offset in -11..0) {
                val (yr, mo) = shiftMonth(endY, endM, offset)
                val (prevYr, prevMo) = shiftMonth(yr, mo, -1)

                val currSnap = when {
                    dailyYm == (yr to mo) && dailyList.isNotEmpty() -> dailyList
                    akhirYm == (yr to mo) && akhirList.isNotEmpty() -> akhirList
                    blnLaluYm == (yr to mo) && blnLaluList.isNotEmpty() -> blnLaluList
                    else -> {
                        val preferredKey = if (yr % 2 == 0) mo + 12 else mo
                        val monthCache = cachedAllByMonth[preferredKey] ?: cachedAllByMonth[mo]
                        if (monthCache != null && monthCache.any { extractTglRealYm(it) == (yr to mo) }) {
                            monthCache
                        } else {
                            activePool
                        }
                    }
                }

                val realizedInMonth = currSnap.filter { extractTglRealYm(it) == (yr to mo) }
                if (realizedInMonth.isEmpty()) {
                    resultMap[yr * 100 + mo] = MonthlyRealisasiSnapshot(hasData = false)
                    continue
                }

                val prevBaseline: List<CustomerEntity> = when {
                    akhirYm == (prevYr to prevMo) && akhirList.isNotEmpty() -> akhirList
                    blnLaluYm == (prevYr to prevMo) && blnLaluList.isNotEmpty() -> blnLaluList
                    dailyYm == (yr to mo) && akhirList.isNotEmpty() && akhirYm != (yr to mo) -> akhirList
                    akhirYm == (yr to mo) && blnLaluList.isNotEmpty() && blnLaluYm != (yr to mo) -> blnLaluList
                    else -> {
                        val preferredPrevKey = if (prevYr % 2 == 0) prevMo + 12 else prevMo
                        val prevCache = cachedAllByMonth[preferredPrevKey] ?: cachedAllByMonth[prevMo]
                        if (prevCache != null && prevCache !== currSnap) prevCache else emptyList()
                    }
                }

                val blnLookup = mutableMapOf<String, CustomerEntity>()
                val blnNameMap = mutableMapOf<String, CustomerEntity>()
                val blnNameCount = mutableMapOf<String, Int>()

                if (prevBaseline.isNotEmpty()) {
                    for (bCust in prevBaseline) {
                        val rawRek = bCust.noRekening.trim()
                        if (rawRek.isNotBlank()) blnLookup[rawRek] = bCust
                        val cr = rawRek.filter { it.isDigit() }
                        if (cr.isNotBlank()) {
                            blnLookup[cr] = bCust
                            val noZero = cr.trimStart('0')
                            if (noZero.isNotBlank()) blnLookup[noZero] = bCust
                            if (cr.length >= 15) blnLookup[cr.takeLast(15)] = bCust
                        }
                        val formattedRek = SpreadsheetService.formatRekening15(bCust.noRekening)
                        if (formattedRek.isNotBlank()) blnLookup[formattedRek] = bCust
                        val rawCif = bCust.cif.trim()
                        if (rawCif.isNotBlank()) blnLookup[rawCif] = bCust
                        val cc = rawCif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                        if (cc.isNotBlank()) {
                            blnLookup[cc] = bCust
                            blnLookup["CIF-$cc"] = bCust
                        }
                        val cleanName = bCust.namaNasabah.trim().lowercase()
                        val cleanMantri = cleanMantriNameOnly(bCust.namaMantri).lowercase()
                        if (cleanName.isNotBlank() && cleanMantri.isNotBlank()) {
                            blnLookup["$cleanName|$cleanMantri"] = bCust
                        }
                        if (cleanName.isNotBlank()) {
                            blnNameMap[cleanName] = bCust
                            blnNameCount[cleanName] = (blnNameCount[cleanName] ?: 0) + 1
                        }
                    }
                }

                fun findPrevCust(cust: CustomerEntity): CustomerEntity? {
                    if (prevBaseline.isEmpty()) return null
                    val rawRek = cust.noRekening.trim()
                    val cr = rawRek.filter { it.isDigit() }
                    val noZero = cr.trimStart('0')
                    val formattedRek = SpreadsheetService.formatRekening15(cust.noRekening)
                    val rawCif = cust.cif.trim()
                    val cc = rawCif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                    val cleanName = cust.namaNasabah.trim().lowercase()
                    val cleanMantri = cleanMantriNameOnly(cust.namaMantri).lowercase()

                    val match = blnLookup[rawRek]
                        ?: (if (cr.isNotBlank()) blnLookup[cr] else null)
                        ?: (if (noZero.isNotBlank()) blnLookup[noZero] else null)
                        ?: (if (cr.length >= 15) blnLookup[cr.takeLast(15)] else null)
                        ?: (if (formattedRek.isNotBlank()) blnLookup[formattedRek] else null)
                        ?: (if (rawCif.isNotBlank()) blnLookup[rawCif] else null)
                        ?: (if (cc.isNotBlank()) blnLookup[cc] ?: blnLookup["CIF-$cc"] else null)
                        ?: (if (cleanName.isNotBlank() && cleanMantri.isNotBlank()) blnLookup["$cleanName|$cleanMantri"] else null)
                        ?: (if (cleanName.isNotBlank() && blnNameCount[cleanName] == 1) blnNameMap[cleanName] else null)

                    if (match != null && match.noRekening.isNotBlank() && match.noRekening == cust.noRekening && match.tglReal == cust.tglReal) {
                        return null
                    }
                    return match
                }

                var unitReal = 0.0
                var unitNet = 0.0
                var unitDeb = 0
                val mantriAcc = mutableMapOf<String, Triple<Double, Double, Int>>()
                val mantriCustAcc = mutableMapOf<String, MutableList<CustomerEntity>>()

                for (cust in realizedInMonth) {
                    val realAmt = cust.plafond
                    val prev = findPrevCust(cust)
                    val netAmt = if (prev == null) realAmt else (realAmt - prev.osPinjaman)

                    unitReal += realAmt
                    unitNet += netAmt
                    unitDeb++

                    val pName = cleanMantriNameOnly(cust.namaMantriPrakarsa)
                    val targetName = if (pName.isNotBlank() && pName != "Blank PN" && pName != "TANPA NAMA") {
                        pName
                    } else {
                        "Blank PN"
                    }

                    val old = mantriAcc[targetName]
                    mantriAcc[targetName] = if (old == null) {
                        Triple(realAmt, netAmt, 1)
                    } else {
                        Triple(old.first + realAmt, old.second + netAmt, old.third + 1)
                    }
                    mantriCustAcc.getOrPut(targetName) { mutableListOf() }.add(cust)
                }

                resultMap[yr * 100 + mo] = MonthlyRealisasiSnapshot(
                    unit = RealisasiNetMetrics(
                        realisasi = unitReal,
                        netDisburs = unitNet,
                        debtors = unitDeb
                    ),
                    byMantri = mantriAcc.mapValues { (_, t) ->
                        RealisasiNetMetrics(
                            realisasi = t.first,
                            netDisburs = t.second,
                            debtors = t.third
                        )
                    },
                    unitCustomers = realizedInMonth,
                    byMantriCustomers = mantriCustAcc.mapValues { it.value.toList() },
                    hasData = unitDeb > 0
                )
            }
            resultMap
            }

            dashboardMonthlyRealisasi.value = resultMap
            lastRealisasiComputeSignature = signature
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            android.util.Log.e("CustomerViewModel", "Failed to recompute monthly realisasi chart", e)
        }
    }

    /**
     * Load cached summaries, period datasets, DI319 savings, and 12-month history from Room in 3 parallel tiers on app open.
     * Transparently migrates any pre-existing legacy file caches into Room on first run.
     */
    fun loadLocalCachedData() {
        loadLocalCacheJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                // TIER 1: Parallel fetch of lightweight precomputed summary JSON + Beranda quick snapshot (~15-30ms)
                val (roomSummaryJson, quickSnapshotJson) = coroutineScope {
                    val sumDef = async { repository.getSummaryJsonOnce("DASHBOARD_SUMMARIES") }
                    val quickDef = async { repository.getSummaryJsonOnce("BERANDA_QUICK_SNAPSHOT") }
                    sumDef.await() to quickDef.await()
                }

                if (!quickSnapshotJson.isNullOrBlank()) {
                    val quickMap = withContext(Dispatchers.Default) {
                        LocalSummaryCache.deserializeBerandaQuickSnapshots(quickSnapshotJson)
                    }
                    if (quickMap.isNotEmpty() && berandaQuickSnapshots.value.isEmpty()) {
                        berandaQuickSnapshots.value = quickMap
                    }
                }

                val cached = if (!roomSummaryJson.isNullOrBlank()) {
                    withContext(Dispatchers.Default) { LocalSummaryCache.deserializeSummaries(roomSummaryJson) }
                } else {
                    LocalSummaryCache.loadSummaries(getApplication())?.also { legacy ->
                        val payload = LocalSummaryCache.serializeSummaries(
                            summaryBulanLalu = legacy.summaryBulanLalu,
                            summaryAkhirBulan = legacy.summaryAkhirBulan,
                            summaryDaily = legacy.summaryDaily,
                            kolekSummaryBulanLalu = legacy.kolekSummaryBulanLalu,
                            kolekSummaryAkhirBulan = legacy.kolekSummaryAkhirBulan,
                            kolekSummaryDaily = legacy.kolekSummaryDaily,
                            mantriSummaryBulanLalu = legacy.mantriSummaryBulanLalu,
                            mantriSummaryAkhirBulan = legacy.mantriSummaryAkhirBulan,
                            mantriSummaryDaily = legacy.mantriSummaryDaily,
                            dashboardMonthlySummary = legacy.dashboardMonthlySummary,
                            dashboardMonthlyKolekSummary = legacy.dashboardMonthlyKolekSummary,
                            dashboardMonthlyMantriSummary = legacy.dashboardMonthlyMantriSummary
                        )
                        repository.saveSummaryJson("DASHBOARD_SUMMARIES", payload)
                    }
                }
                if (cached != null) {
                    if (cached.summaryBulanLalu.debtors > 0) summaryBulanLalu.value = cached.summaryBulanLalu
                    if (cached.summaryAkhirBulan.debtors > 0) summaryAkhirBulan.value = cached.summaryAkhirBulan
                    if (cached.summaryDaily.debtors > 0) summaryDaily.value = cached.summaryDaily

                    if (cached.kolekSummaryBulanLalu.lancar.debtors > 0 || cached.kolekSummaryBulanLalu.npl.debtors > 0) {
                        kolekSummaryBulanLalu.value = cached.kolekSummaryBulanLalu
                    }
                    if (cached.kolekSummaryAkhirBulan.lancar.debtors > 0 || cached.kolekSummaryAkhirBulan.npl.debtors > 0) {
                        kolekSummaryAkhirBulan.value = cached.kolekSummaryAkhirBulan
                    }
                    if (cached.kolekSummaryDaily.lancar.debtors > 0 || cached.kolekSummaryDaily.npl.debtors > 0) {
                        kolekSummaryDaily.value = cached.kolekSummaryDaily
                    }

                    if (cached.mantriSummaryBulanLalu.isNotEmpty()) mantriSummaryBulanLalu.value = cached.mantriSummaryBulanLalu
                    if (cached.mantriSummaryAkhirBulan.isNotEmpty()) mantriSummaryAkhirBulan.value = cached.mantriSummaryAkhirBulan
                    if (cached.mantriSummaryDaily.isNotEmpty()) mantriSummaryDaily.value = cached.mantriSummaryDaily

                    if (cached.dashboardMonthlySummary.isNotEmpty()) dashboardMonthlySummary.value = cached.dashboardMonthlySummary
                    if (cached.dashboardMonthlyKolekSummary.isNotEmpty()) dashboardMonthlyKolekSummary.value = cached.dashboardMonthlyKolekSummary
                    if (cached.dashboardMonthlyMantriSummary.isNotEmpty()) dashboardMonthlyMantriSummary.value = cached.dashboardMonthlyMantriSummary
                }

                // TIER 2: Parallel hydration of primary Room-backed period datasets + DI319 + Collection Report
                val (cachedDi319, cachedCollectionReport, cachedDaily, cachedBlnLalu, cachedAkhirBln, cachedLw325Daily) = coroutineScope {
                    val d1 = async { repository.getCachedDi319RowsOnce() }
                    val d2 = async { repository.getCachedCollectionReportRowsOnce() }
                    val d3 = async { repository.getCachedPeriodCustomers("PERIOD_DAILY") }
                    val d4 = async { repository.getCachedPeriodCustomers("PERIOD_BULAN_LALU") }
                    val d5 = async { repository.getCachedPeriodCustomers("PERIOD_AKHIR_BULAN") }
                    val d6 = async { repository.getCachedPeriodCustomers("PERIOD_LW325_DAILY") }
                    Tier2CachedDatasets(d1.await(), d2.await(), d3.await(), d4.await(), d5.await(), d6.await())
                }

                if (cachedDi319.isNotEmpty() && di319Rows.value.isEmpty()) {
                    di319Rows.value = cachedDi319
                }
                if (cachedCollectionReport.isNotEmpty() && collectionReportRows.value.isEmpty()) {
                    collectionReportRows.value = cachedCollectionReport
                }

                // Compute daily lookup & any missing period summaries concurrently on Default dispatcher
                val tier2Computed = withContext(Dispatchers.Default) {
                    val dailyLookupDef = if (cachedDaily.isNotEmpty() && dailyDataMap.value.isEmpty()) {
                        async { buildLookupMapFromEntities(cachedDaily) }
                    } else null
                    val dailySumDef = if (cachedDaily.isNotEmpty() && summaryDaily.value.debtors == 0) {
                        async {
                            Triple(
                                UnitSummaryData(os = cachedDaily.sumOf { it.osPinjaman }, debtors = cachedDaily.size),
                                calculateKolekSummary(cachedDaily),
                                calculateMantriSummaries(cachedDaily)
                            )
                        }
                    } else null
                    val blnSumDef = if (cachedBlnLalu.isNotEmpty() && summaryBulanLalu.value.debtors == 0) {
                        async {
                            Triple(
                                UnitSummaryData(os = cachedBlnLalu.sumOf { it.osPinjaman }, debtors = cachedBlnLalu.size),
                                calculateKolekSummary(cachedBlnLalu),
                                calculateMantriSummaries(cachedBlnLalu)
                            )
                        }
                    } else null
                    val akhirSumDef = if (cachedAkhirBln.isNotEmpty() && summaryAkhirBulan.value.debtors == 0) {
                        async {
                            Triple(
                                UnitSummaryData(os = cachedAkhirBln.sumOf { it.osPinjaman }, debtors = cachedAkhirBln.size),
                                calculateKolekSummary(cachedAkhirBln),
                                calculateMantriSummaries(cachedAkhirBln)
                            )
                        }
                    } else null
                    val lw325Mapped = if (cachedLw325Daily.isNotEmpty() && lw325DailyCustomers.value.isEmpty()) {
                        cachedLw325Daily.map { it.copy(menuType = "EKSTRAKOMP") }
                    } else null
                    Tier2ComputedData(
                        dailyLookup = dailyLookupDef?.await(),
                        dailyMetrics = dailySumDef?.await(),
                        blnMetrics = blnSumDef?.await(),
                        akhirMetrics = akhirSumDef?.await(),
                        lw325Mapped = lw325Mapped
                    )
                }

                if (cachedDaily.isNotEmpty()) {
                    if (dailyCustomers.value.isEmpty()) dailyCustomers.value = cachedDaily
                    tier2Computed.dailyLookup?.let { if (dailyDataMap.value.isEmpty()) dailyDataMap.value = it }
                    tier2Computed.dailyMetrics?.let { (s, k, m) ->
                        if (summaryDaily.value.debtors == 0) {
                            summaryDaily.value = s
                            kolekSummaryDaily.value = k
                            mantriSummaryDaily.value = m
                        }
                    }
                }
                if (cachedBlnLalu.isNotEmpty()) {
                    if (bulanLaluCustomers.value.isEmpty()) bulanLaluCustomers.value = cachedBlnLalu
                    tier2Computed.blnMetrics?.let { (s, k, m) ->
                        if (summaryBulanLalu.value.debtors == 0) {
                            summaryBulanLalu.value = s
                            kolekSummaryBulanLalu.value = k
                            mantriSummaryBulanLalu.value = m
                        }
                    }
                }
                if (cachedAkhirBln.isNotEmpty()) {
                    if (akhirBulanCustomers.value.isEmpty()) akhirBulanCustomers.value = cachedAkhirBln
                    tier2Computed.akhirMetrics?.let { (s, k, m) ->
                        if (summaryAkhirBulan.value.debtors == 0) {
                            summaryAkhirBulan.value = s
                            kolekSummaryAkhirBulan.value = k
                            mantriSummaryAkhirBulan.value = m
                        }
                    }
                }
                tier2Computed.lw325Mapped?.let {
                    if (lw325DailyCustomers.value.isEmpty()) lw325DailyCustomers.value = it
                }

                // TIER 3: Parallel hydration of 24-month history & recent monthly snapshots with single batched emission
                val updatedSummary = dashboardMonthlySummary.value.toMutableMap()
                val updatedKolek = dashboardMonthlyKolekSummary.value.toMutableMap()
                val updatedMantri = dashboardMonthlyMantriSummary.value.toMutableMap()
                val hydratedMonthlyCustomers = monthlyCustomersByMonth.value.toMutableMap()
                val recentEntityKeys = computeRecentHistoryMonthKeys()

                val (cachedHistoryMonths, cachedHistoryMonthsWithOs) = coroutineScope {
                    val h1 = async { repository.getCachedHistoryMonthsOnce() }
                    val h2 = async { repository.getCachedHistoryMonthsWithOsOnce() }
                    h1.await() to h2.await()
                }

                val preloadedEntities = HashMap<Int, List<CustomerEntity>>(24)
                val historyMapsByMonth = HashMap<Int, SpreadsheetService.MonthlyLw321Maps>(24)

                coroutineScope {
                    val monthPeriodNeeded = (1..24).filter { m ->
                        val urlForM = lw321AllUrls[m]?.value?.trim() ?: ""
                        if (isMonthHistoryDirty(m, urlForM)) return@filter false
                        val needSummary = !updatedSummary.containsKey(m) || !updatedKolek.containsKey(m)
                        val needCustomerSnap = m in recentEntityKeys && !hydratedMonthlyCustomers.containsKey(m)
                        val needOsFallback = (m in cachedHistoryMonths && m !in cachedHistoryMonthsWithOs) || m !in cachedHistoryMonths
                        needSummary || needCustomerSnap || needOsFallback
                    }
                    val periodDefs = monthPeriodNeeded.map { m ->
                        async { m to repository.getCachedPeriodCustomers("PERIOD_LW321_ALL_$m") }
                    }
                    val historyDefs = cachedHistoryMonths.filter { m ->
                        val configuredUrl = lw321AllUrls[m]?.value?.trim() ?: ""
                        !isMonthHistoryDirty(m, configuredUrl) && m !in sessionSyncedHistoryMonths
                    }.map { m ->
                        async { m to repository.getMonthlyHistoryMapsOnce(m) }
                    }
                    periodDefs.awaitAll().forEach { (m, list) ->
                        if (list.isNotEmpty()) preloadedEntities[m] = list
                    }
                    historyDefs.awaitAll().forEach { (m, maps) ->
                        historyMapsByMonth[m] = maps
                    }
                }

                var monthlyChanged = false
                for (m in 1..24) {
                    val urlForM = lw321AllUrls[m]?.value?.trim() ?: ""
                    if (isMonthHistoryDirty(m, urlForM)) continue
                    val needSummary = !updatedSummary.containsKey(m) || !updatedKolek.containsKey(m)
                    val needCustomerSnap = m in recentEntityKeys && !hydratedMonthlyCustomers.containsKey(m)
                    if (needSummary || needCustomerSnap) {
                        val cachedMonth = preloadedEntities[m].orEmpty()
                        if (cachedMonth.isNotEmpty()) {
                            if (needCustomerSnap) {
                                hydratedMonthlyCustomers[m] = cachedMonth
                            }
                            if (needSummary) {
                                val computedSummary = withContext(Dispatchers.Default) {
                                    Triple(
                                        UnitSummaryData(os = cachedMonth.sumOf { it.osPinjaman }, debtors = cachedMonth.size),
                                        calculateKolekSummary(cachedMonth),
                                        calculateMantriSummaries(cachedMonth)
                                    )
                                }
                                updatedSummary[m] = computedSummary.first
                                updatedKolek[m] = computedSummary.second
                                updatedMantri[m] = computedSummary.third
                                monthlyChanged = true
                            }
                        }
                    }
                }

                for (m in 1..24) {
                    val configuredUrl = lw321AllUrls[m]?.value?.trim() ?: ""
                    if (isMonthHistoryDirty(m, configuredUrl) || m in sessionSyncedHistoryMonths) {
                        continue
                    }
                    val maps = historyMapsByMonth[m]
                    if (maps != null) {
                        if (maps.kolekMap.isNotEmpty()) monthlyLw321KolekCache.putIfAbsent(m, maps.kolekMap)
                        if (maps.tunggakanMap.isNotEmpty()) monthlyLw321TunggakanCache.putIfAbsent(m, maps.tunggakanMap)
                        if (maps.osMap.isNotEmpty()) {
                            monthlyLw321OsCache.putIfAbsent(m, maps.osMap)
                        } else if (m !in cachedHistoryMonthsWithOs) {
                            val cachedPeriodMonth = preloadedEntities[m].orEmpty()
                            if (cachedPeriodMonth.isNotEmpty()) {
                                val derived = withContext(Dispatchers.Default) { buildHistoryMapsFromEntities(cachedPeriodMonth) }
                                if (derived.osMap.isNotEmpty()) {
                                    monthlyLw321OsCache.putIfAbsent(m, derived.osMap)
                                    repository.saveMonthlyHistory(m, maps.kolekMap.ifEmpty { derived.kolekMap }, maps.tunggakanMap.ifEmpty { derived.tunggakanMap }, derived.osMap)
                                }
                            }
                        }
                    } else {
                        val legacyKolek = LocalSummaryCache.loadMonthlyKolekMap(getApplication(), m).orEmpty()
                        val legacyTgk = LocalSummaryCache.loadMonthlyTunggakanMap(getApplication(), m).orEmpty()
                        val legacyOs = LocalSummaryCache.loadMonthlyOsMap(getApplication(), m).orEmpty()
                        if (legacyKolek.isNotEmpty() || legacyTgk.isNotEmpty()) {
                            if (legacyKolek.isNotEmpty()) monthlyLw321KolekCache.putIfAbsent(m, legacyKolek)
                            if (legacyTgk.isNotEmpty()) monthlyLw321TunggakanCache.putIfAbsent(m, legacyTgk)
                            if (legacyOs.isNotEmpty()) monthlyLw321OsCache.putIfAbsent(m, legacyOs)
                            repository.saveMonthlyHistory(m, legacyKolek, legacyTgk, legacyOs)
                        } else {
                            val cachedPeriodMonth = preloadedEntities[m].orEmpty()
                            if (cachedPeriodMonth.isNotEmpty()) {
                                val derived = withContext(Dispatchers.Default) { buildHistoryMapsFromEntities(cachedPeriodMonth) }
                                if (derived.kolekMap.isNotEmpty()) monthlyLw321KolekCache.putIfAbsent(m, derived.kolekMap)
                                if (derived.tunggakanMap.isNotEmpty()) monthlyLw321TunggakanCache.putIfAbsent(m, derived.tunggakanMap)
                                if (derived.osMap.isNotEmpty()) monthlyLw321OsCache.putIfAbsent(m, derived.osMap)
                                if (derived.kolekMap.isNotEmpty() || derived.tunggakanMap.isNotEmpty() || derived.osMap.isNotEmpty()) {
                                    repository.saveMonthlyHistory(m, derived.kolekMap, derived.tunggakanMap, derived.osMap)
                                }
                            }
                        }
                    }
                }

                // Single batched emission for all monthly caches so UI recomputes at most once
                if (hydratedMonthlyCustomers.size != monthlyCustomersByMonth.value.size) {
                    monthlyCustomersByMonth.value = hydratedMonthlyCustomers.toMap()
                }
                if (monthlyChanged) {
                    dashboardMonthlySummary.value = updatedSummary
                    dashboardMonthlyKolekSummary.value = updatedKolek
                    dashboardMonthlyMantriSummary.value = updatedMantri
                }
                publishMonthlyKolekHistory()
                recomputeMonthlyRealisasiChartInternal(preloadedMonthlyCustomers = preloadedEntities)
            } catch (e: Exception) {
                android.util.Log.e("CustomerViewModel", "Error loading Room cached datasets", e)
            } finally {
                isInitialLocalCacheLoaded.value = true
            }
        }
    }

    private data class Tier2CachedDatasets(
        val di319: List<com.example.data.model.Di319Row>,
        val collectionReport: List<com.example.data.network.CollectionReportInfo>,
        val daily: List<CustomerEntity>,
        val bulanLalu: List<CustomerEntity>,
        val akhirBulan: List<CustomerEntity>,
        val lw325Daily: List<CustomerEntity>
    )

    private data class Tier2ComputedData(
        val dailyLookup: Map<String, CustomerEntity>?,
        val dailyMetrics: Triple<UnitSummaryData, KolekSummaryData, Map<String, MantriDetailData>>?,
        val blnMetrics: Triple<UnitSummaryData, KolekSummaryData, Map<String, MantriDetailData>>?,
        val akhirMetrics: Triple<UnitSummaryData, KolekSummaryData, Map<String, MantriDetailData>>?,
        val lw325Mapped: List<CustomerEntity>?
    )

    private fun buildLookupMapFromEntities(
        list: List<com.example.data.model.CustomerEntity>
    ): Map<String, com.example.data.model.CustomerEntity> {
        val resultMap = mutableMapOf<String, com.example.data.model.CustomerEntity>()
        list.forEach { item ->
            val rek = item.noRekening.trim()
            if (rek.isNotBlank()) {
                resultMap[rek] = item
                val formatted15 = SpreadsheetService.formatRekening15(rek)
                resultMap[formatted15] = item
                val cleanRek = rek.filter { it.isDigit() }
                if (cleanRek.isNotBlank()) {
                    resultMap[cleanRek] = item
                    val noZeroRek = cleanRek.trimStart('0')
                    if (noZeroRek.isNotBlank()) {
                        resultMap[noZeroRek] = item
                    }
                    if (cleanRek.length >= 15) {
                        resultMap[cleanRek.takeLast(15)] = item
                    }
                }
            }
            val cif = item.cif.trim()
            if (cif.isNotBlank()) {
                resultMap[cif] = item
                resultMap["CIF-$cif"] = item
                val cleanCif = cif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                if (cleanCif.isNotBlank()) {
                    resultMap[cleanCif] = item
                    resultMap["CIF-$cleanCif"] = item
                }
            }
        }
        return resultMap
    }

    private fun formatSyncTimestamp(millis: Long): String {
        if (millis <= 0L) return ""
        return try {
            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale("id", "ID"))
            sdf.format(java.util.Date(millis))
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Persist current calculated summary metrics to Room (CachedSummaryEntity) so they appear instantly on next open.
     */
    fun persistCurrentSummaries() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val payload = LocalSummaryCache.serializeSummaries(
                    summaryBulanLalu = summaryBulanLalu.value,
                    summaryAkhirBulan = summaryAkhirBulan.value,
                    summaryDaily = summaryDaily.value,
                    kolekSummaryBulanLalu = kolekSummaryBulanLalu.value,
                    kolekSummaryAkhirBulan = kolekSummaryAkhirBulan.value,
                    kolekSummaryDaily = kolekSummaryDaily.value,
                    mantriSummaryBulanLalu = mantriSummaryBulanLalu.value,
                    mantriSummaryAkhirBulan = mantriSummaryAkhirBulan.value,
                    mantriSummaryDaily = mantriSummaryDaily.value,
                    dashboardMonthlySummary = dashboardMonthlySummary.value,
                    dashboardMonthlyKolekSummary = dashboardMonthlyKolekSummary.value,
                    dashboardMonthlyMantriSummary = dashboardMonthlyMantriSummary.value
                )
                repository.saveSummaryJson("DASHBOARD_SUMMARIES", payload)
            } catch (e: Exception) {
                android.util.Log.e("CustomerViewModel", "Error persisting summaries to Room", e)
            }
        }
    }

    fun saveBerandaQuickSnapshot(snapshot: LocalSummaryCache.BerandaQuickSnapshot) {
        val currentMap = berandaQuickSnapshots.value
        if (currentMap[snapshot.scopeKey] == snapshot) return
        val updated = currentMap.toMutableMap()
        updated[snapshot.scopeKey] = snapshot
        val immutable = updated.toMap()
        berandaQuickSnapshots.value = immutable
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val payload = withContext(Dispatchers.Default) {
                    LocalSummaryCache.serializeBerandaQuickSnapshots(immutable)
                }
                repository.saveSummaryJson("BERANDA_QUICK_SNAPSHOT", payload)
            } catch (e: Exception) {
                android.util.Log.e("CustomerViewModel", "Error saving Beranda quick snapshot", e)
            }
        }
    }

    /**
     * Prefetch all 24 months for LW321 and save to Room MonthlyHistoryEntity.
     * Hydrates Room/file caches first for zero-latency display, then syncs dirty, missing,
     * or un-synced-in-session months with automatic retry pass for transient network/rate-limit drops.
     */
    suspend fun prefetchAllMonthlyKolek(
        forceRefresh: Boolean = false,
        refreshUnSyncedInSession: Boolean = true
    ) {
        if (forceRefresh) {
            sessionSyncedHistoryMonths.clear()
        }
        monthlyHistorySyncMutex.withLock {
            val myDeferred = kotlinx.coroutines.CompletableDeferred<Unit>()
            activeMonthlySyncDeferred = myDeferred
            isPrefetchingMonthlyHistory.value = true
            try {
                loadLocalCacheJob?.join()
                val isOffline = isOfflineModeEnabled.value
                val hasNetwork = isOffline || repository.isNetworkAvailable(getApplication())
                val sourcesToFetch = linkedMapOf<Int, Pair<String?, String?>>()

                val recentEntityKeys = computeRecentHistoryMonthKeys()
                val pendingCustomerSnaps = monthlyCustomersByMonth.value.toMutableMap()
                for (m in 1..24) {
                    try {
                        val url = lw321AllUrls[m]?.value?.trim() ?: ""
                        val dirty = isMonthHistoryDirty(m, url)
                        var existingKolek = if (forceRefresh || dirty) null else monthlyLw321KolekCache[m]
                        var existingTgk = if (forceRefresh || dirty) null else monthlyLw321TunggakanCache[m]
                        var existingOs = if (forceRefresh || dirty) null else monthlyLw321OsCache[m]

                        if (!forceRefresh && !dirty && (existingKolek == null || existingTgk == null || existingOs == null)) {
                            val roomMaps = repository.getMonthlyHistoryMapsOnce(m)
                            if (existingKolek == null && roomMaps.kolekMap.isNotEmpty()) {
                                existingKolek = roomMaps.kolekMap
                                monthlyLw321KolekCache[m] = roomMaps.kolekMap
                            }
                            if (existingTgk == null && roomMaps.tunggakanMap.isNotEmpty()) {
                                existingTgk = roomMaps.tunggakanMap
                                monthlyLw321TunggakanCache[m] = roomMaps.tunggakanMap
                            }
                            if (existingOs == null && roomMaps.osMap.isNotEmpty()) {
                                existingOs = roomMaps.osMap
                                monthlyLw321OsCache[m] = roomMaps.osMap
                            }
                        }
                        if (!forceRefresh && !dirty && existingKolek == null) {
                            existingKolek = LocalSummaryCache.loadMonthlyKolekMap(getApplication(), m)
                            if (!existingKolek.isNullOrEmpty()) {
                                monthlyLw321KolekCache[m] = existingKolek
                            }
                        }
                        if (!forceRefresh && !dirty && existingTgk == null) {
                            existingTgk = LocalSummaryCache.loadMonthlyTunggakanMap(getApplication(), m)
                            if (!existingTgk.isNullOrEmpty()) {
                                monthlyLw321TunggakanCache[m] = existingTgk
                            }
                        }
                        if (!forceRefresh && !dirty && existingOs == null) {
                            existingOs = LocalSummaryCache.loadMonthlyOsMap(getApplication(), m)
                            if (!existingOs.isNullOrEmpty()) {
                                monthlyLw321OsCache[m] = existingOs
                            }
                        }

                        var hasCustomerSnapshot = !forceRefresh && !dirty && pendingCustomerSnaps.containsKey(m)
                        if (m in recentEntityKeys && !hasCustomerSnapshot && !forceRefresh && !dirty) {
                            val cachedEntityMonth = repository.getCachedPeriodCustomers("PERIOD_LW321_ALL_$m")
                            if (cachedEntityMonth.isNotEmpty()) {
                                pendingCustomerSnaps[m] = cachedEntityMonth
                                hasCustomerSnapshot = true
                            }
                        }

                        val needsCache = forceRefresh ||
                            dirty ||
                            existingKolek.isNullOrEmpty() ||
                            existingOs.isNullOrEmpty() ||
                            (m in recentEntityKeys && !hasCustomerSnapshot)
                        val needsSessionRefresh = refreshUnSyncedInSession &&
                            !isOffline &&
                            hasNetwork &&
                            url.isNotBlank() &&
                            (m !in sessionSyncedHistoryMonths)

                        if (!needsCache && !needsSessionRefresh) {
                            continue
                        }
                        if (!hasNetwork) continue

                        val offlineContent = if (isOffline) {
                            if (m in 1..12) {
                                getOfflineFileContent("lw321_all_$m") ?: getOfflineFileContent("url_2")
                            } else {
                                getOfflineFileContent("lw321_all_$m")
                            }
                        } else null

                        if (url.isNotBlank() || !offlineContent.isNullOrBlank()) {
                            sourcesToFetch[m] = (if (isOffline) null else url) to offlineContent
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        android.util.Log.e("CustomerViewModel", "Prefetch cache check failed for month $m", e)
                    }
                }

                if (pendingCustomerSnaps.size != monthlyCustomersByMonth.value.size) {
                    monthlyCustomersByMonth.value = pendingCustomerSnaps.toMap()
                }
                // Publish hydrated cached months right away before starting remote sync
                publishMonthlyKolekHistory()

                if (sourcesToFetch.isNotEmpty()) {
                    var snapshotsUpdated = false
                    SpreadsheetService.withSyncCsvCache {
                        val succeededMonths = mutableSetOf<Int>()
                        suspend fun collectStream(
                            sources: Map<Int, Pair<String?, String?>>,
                            concurrency: Int
                        ) {
                            var pendingPublishCount = 0
                            var lastPublishMs = android.os.SystemClock.elapsedRealtime()
                            repository.fetchMonthlyKolekStream(sources, concurrency = concurrency).collect { (m, maps) ->
                                if (maps.kolekMap.isNotEmpty() || maps.tunggakanMap.isNotEmpty() || maps.osMap.isNotEmpty()) {
                                    if (maps.kolekMap.isNotEmpty()) monthlyLw321KolekCache[m] = maps.kolekMap
                                    monthlyLw321TunggakanCache[m] = maps.tunggakanMap
                                    if (maps.osMap.isNotEmpty()) monthlyLw321OsCache[m] = maps.osMap
                                    repository.saveMonthlyHistory(m, maps.kolekMap, maps.tunggakanMap, maps.osMap)
                                    val srcPair = sources[m]
                                    if (cacheMonthlyCustomerSnapshotIfRecent(m, srcPair?.first, srcPair?.second, recentEntityKeys)) {
                                        snapshotsUpdated = true
                                    }
                                    markMonthHistorySynced(m, lw321AllUrls[m]?.value ?: "")
                                    sessionSyncedHistoryMonths.add(m)
                                    succeededMonths.add(m)
                                    pendingPublishCount++
                                    val nowMs = android.os.SystemClock.elapsedRealtime()
                                    if (pendingPublishCount >= 4 || nowMs - lastPublishMs >= 600L) {
                                        publishMonthlyKolekHistory()
                                        pendingPublishCount = 0
                                        lastPublishMs = nowMs
                                    }
                                }
                            }
                            if (pendingPublishCount > 0) {
                                publishMonthlyKolekHistory()
                            }
                        }

                        try {
                            collectStream(sourcesToFetch, concurrency = 3)
                            val failedMonths = sourcesToFetch.filterKeys { it !in succeededMonths }
                            if (failedMonths.isNotEmpty() && !isOffline && repository.isNetworkAvailable(getApplication())) {
                                kotlinx.coroutines.delay(750)
                                collectStream(failedMonths, concurrency = 2)
                            }
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            android.util.Log.e("CustomerViewModel", "Prefetch monthly stream failed", e)
                        }
                    }
                    if (snapshotsUpdated) {
                        recomputeMonthlyRealisasiChartInternal(force = true)
                    }
                }
                publishMonthlyKolekHistory()
            } finally {
                isPrefetchingMonthlyHistory.value = false
                myDeferred.complete(Unit)
                if (activeMonthlySyncDeferred === myDeferred) {
                    activeMonthlySyncDeferred = null
                }
            }
        }
    }

    fun ensureMonthlyKolekHistoryLoaded(forceRefresh: Boolean = false) {
        if (prefetchMonthlyHistoryJob?.isActive == true) {
            if (!forceRefresh) return
            prefetchMonthlyHistoryJob?.cancel()
        }
        val isOffline = isOfflineModeEnabled.value
        val hasNetwork = isOffline || repository.isNetworkAvailable(getApplication())
        val configuredMonths = lw321AllUrls.filterValues { it.value.isNotBlank() }.keys
        if (!forceRefresh &&
            !isOffline &&
            configuredMonths.isNotEmpty() &&
            configuredMonths.all { m ->
                val url = lw321AllUrls[m]?.value ?: ""
                !isMonthHistoryDirty(m, url) &&
                    monthlyLw321KolekCache.containsKey(m) &&
                    monthlyLw321OsCache.containsKey(m) &&
                    (!hasNetwork || m in sessionSyncedHistoryMonths)
            }
        ) {
            publishMonthlyKolekHistory()
            return
        }
        prefetchMonthlyHistoryJob = viewModelScope.launch(Dispatchers.IO) {
            loadLocalCacheJob?.join()
            prefetchAllMonthlyKolek(forceRefresh = forceRefresh, refreshUnSyncedInSession = true)
        }
    }

    /**
     * Load Kolek, Tunggakan and OS across all 24 months for a specific customer.
     * Immediately displays cached Room/RAM data, awaits any ongoing background prefetch,
     * and automatically fetches any dirty, missing, or un-synced-in-session months without manual refresh.
     */
    fun loadMonthlyKolekForCustomer(noRekening: String, cif: String, forceRefresh: Boolean = false) {
        val currentKey = "${noRekening.trim()}|${cif.trim()}"
        if (currentKey != lastMonthlyHistoryCustomerKey) {
            lastMonthlyHistoryCustomerKey = currentKey
            monthlyKolekHistory.value = emptyMap()
            monthlyTunggakanHistory.value = emptyMap()
            monthlyOsHistory.value = emptyMap()
        }
        if (forceRefresh) {
            sessionSyncedHistoryMonths.clear()
        }
        loadCustomerMonthlyHistoryJob?.cancel()
        loadCustomerMonthlyHistoryJob = viewModelScope.launch(Dispatchers.IO) {
            isMonthlyKolekLoading.value = true
            try {
                loadLocalCacheJob?.join()
                val cleanRek = noRekening.filter { it.isDigit() }
                val noZeroRek = cleanRek.trimStart('0')
                val cleanCif = cif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                val formattedRek = SpreadsheetService.formatRekening15(noRekening)
                val lookupKeys = listOfNotNull(
                    cleanRek.takeIf { it.isNotBlank() },
                    formattedRek.takeIf { it.isNotBlank() },
                    noZeroRek.takeIf { it.isNotBlank() },
                    cleanRek.takeIf { it.length >= 15 }?.takeLast(15),
                    cleanCif.takeIf { it.isNotBlank() },
                    cleanCif.takeIf { it.isNotBlank() }?.let { "CIF-$it" }
                ).distinct()
                lastMonthlyHistoryLookupKeys.clear()
                lastMonthlyHistoryLookupKeys.addAll(lookupKeys)

                val isOffline = isOfflineModeEnabled.value
                val hasNetwork = isOffline || repository.isNetworkAvailable(getApplication())

                // If a background 24-month prefetch (from init, Beranda, or Refresh) is running,
                // publish cached Room values immediately and await the active sync so we get fresh data cleanly.
                if (!forceRefresh) {
                    val runningDeferred = activeMonthlySyncDeferred
                    val activeJob = prefetchMonthlyHistoryJob
                    if (runningDeferred != null || activeJob?.isActive == true) {
                        val quickRoom = repository.getCustomerMonthlyHistoryOnce(lookupKeys)
                        if (quickRoom.kolek.isNotEmpty() || quickRoom.os.isNotEmpty()) {
                            monthlyKolekHistory.value = (1..24).associateWith { m -> quickRoom.kolek[m] ?: "-" }
                            monthlyTunggakanHistory.value = (1..24).associateWith { m -> quickRoom.tunggakan[m] }
                            monthlyOsHistory.value = (1..24).associateWith { m -> quickRoom.os[m] }
                        }
                        runningDeferred?.await()
                        if (activeJob?.isActive == true) {
                            activeJob.join()
                        }
                    }
                }

                // Fast indexed SQLite lookup from Room first
                val roomCustHistory = if (!forceRefresh) {
                    repository.getCustomerMonthlyHistoryOnce(lookupKeys)
                } else com.example.data.repository.CustomerRepository.CustomerMonthlyHistoryResult()
                val cachedMonthsInRoom = if (!forceRefresh) {
                    repository.getCachedHistoryMonthsOnce()
                } else emptySet()
                val cachedMonthsWithOsInRoom = if (!forceRefresh) {
                    repository.getCachedHistoryMonthsWithOsOnce()
                } else emptySet()

                val resultMap = mutableMapOf<Int, String>()
                val tunggakanResultMap = mutableMapOf<Int, Double?>()
                val osResultMap = mutableMapOf<Int, Double?>()
                val monthsNeedingFetch = mutableListOf<Int>()

                for (m in 1..24) {
                    val url = lw321AllUrls[m]?.value?.trim() ?: ""
                    val isDirty = isMonthHistoryDirty(m, url)
                    val needsSessionSync = !isOffline && hasNetwork && url.isNotBlank() && (m !in sessionSyncedHistoryMonths)

                    if (!forceRefresh && !isDirty && !needsSessionSync && m in cachedMonthsInRoom && m in cachedMonthsWithOsInRoom) {
                        resultMap[m] = roomCustHistory.kolek[m] ?: "-"
                        tunggakanResultMap[m] = roomCustHistory.tunggakan[m]
                        osResultMap[m] = roomCustHistory.os[m]
                        continue
                    }

                    var monthMap = if (forceRefresh || isDirty) null else monthlyLw321KolekCache[m]
                    var tgkMap = if (forceRefresh || isDirty) null else monthlyLw321TunggakanCache[m]
                    var osMap = if (forceRefresh || isDirty) null else monthlyLw321OsCache[m]

                    if (!forceRefresh && !isDirty && (monthMap == null || tgkMap == null || osMap == null)) {
                        val roomMaps = repository.getMonthlyHistoryMapsOnce(m)
                        if (monthMap == null && roomMaps.kolekMap.isNotEmpty()) {
                            monthMap = roomMaps.kolekMap
                            monthlyLw321KolekCache[m] = roomMaps.kolekMap
                        }
                        if (tgkMap == null && roomMaps.tunggakanMap.isNotEmpty()) {
                            tgkMap = roomMaps.tunggakanMap
                            monthlyLw321TunggakanCache[m] = roomMaps.tunggakanMap
                        }
                        if (osMap == null && roomMaps.osMap.isNotEmpty()) {
                            osMap = roomMaps.osMap
                            monthlyLw321OsCache[m] = roomMaps.osMap
                        }
                    }

                    if (monthMap == null && !forceRefresh && !isDirty) {
                        monthMap = LocalSummaryCache.loadMonthlyKolekMap(getApplication(), m)
                        if (!monthMap.isNullOrEmpty()) monthlyLw321KolekCache[m] = monthMap
                    }
                    if (tgkMap == null && !forceRefresh && !isDirty) {
                        tgkMap = LocalSummaryCache.loadMonthlyTunggakanMap(getApplication(), m)
                        if (!tgkMap.isNullOrEmpty()) monthlyLw321TunggakanCache[m] = tgkMap
                    }
                    if (osMap == null && !forceRefresh && !isDirty) {
                        osMap = LocalSummaryCache.loadMonthlyOsMap(getApplication(), m)
                        if (!osMap.isNullOrEmpty()) monthlyLw321OsCache[m] = osMap
                    }
                    if ((monthMap == null || tgkMap == null || osMap == null) && !forceRefresh && !isDirty) {
                        val cachedPeriodMonth = repository.getCachedPeriodCustomers("PERIOD_LW321_ALL_$m")
                        if (cachedPeriodMonth.isNotEmpty()) {
                            val derived = buildHistoryMapsFromEntities(cachedPeriodMonth)
                            if (monthMap == null && derived.kolekMap.isNotEmpty()) {
                                monthMap = derived.kolekMap
                                monthlyLw321KolekCache[m] = derived.kolekMap
                            }
                            if (tgkMap == null && derived.tunggakanMap.isNotEmpty()) {
                                tgkMap = derived.tunggakanMap
                                monthlyLw321TunggakanCache[m] = derived.tunggakanMap
                            }
                            if (osMap == null && derived.osMap.isNotEmpty()) {
                                osMap = derived.osMap
                                monthlyLw321OsCache[m] = derived.osMap
                            }
                            if (derived.osMap.isNotEmpty()) {
                                repository.saveMonthlyHistory(
                                    m,
                                    monthMap.orEmpty(),
                                    tgkMap.orEmpty(),
                                    osMap.orEmpty()
                                )
                            }
                        }
                    }

                    // Show whatever cached values we have right away while queuing stale/missing months for remote fetch
                    resultMap[m] = monthMap?.let { map -> lookupKeys.firstNotNullOfOrNull { k -> map[k] } } ?: roomCustHistory.kolek[m] ?: "-"
                    tunggakanResultMap[m] = tgkMap?.let { map -> lookupKeys.firstNotNullOfOrNull { k -> map[k] } } ?: roomCustHistory.tunggakan[m]
                    osResultMap[m] = osMap?.let { map -> lookupKeys.firstNotNullOfOrNull { k -> map[k] } } ?: roomCustHistory.os[m]

                    val hasMissingData = monthMap.isNullOrEmpty() || osMap.isNullOrEmpty()
                    if ((hasMissingData || forceRefresh || isDirty || needsSessionSync) && hasNetwork && (url.isNotBlank() || isOffline)) {
                        monthsNeedingFetch.add(m)
                    }
                }

                // Publish cached months immediately before fetching any missing/stale remote months
                if (resultMap.isNotEmpty()) {
                    monthlyKolekHistory.value = resultMap.toMap()
                    monthlyTunggakanHistory.value = tunggakanResultMap.toMap()
                    monthlyOsHistory.value = osResultMap.toMap()
                }

                if (monthsNeedingFetch.isNotEmpty() && hasNetwork) {
                    val fetchSources = linkedMapOf<Int, Pair<String?, String?>>()
                    monthsNeedingFetch.forEach { m ->
                        val url = lw321AllUrls[m]?.value ?: ""
                        val offlineContent = if (isOffline) {
                            if (m in 1..12) {
                                getOfflineFileContent("lw321_all_$m") ?: getOfflineFileContent("url_2")
                            } else {
                                getOfflineFileContent("lw321_all_$m")
                            }
                        } else null
                        if (url.isNotBlank() || !offlineContent.isNullOrBlank()) {
                            fetchSources[m] = (if (isOffline) null else url) to offlineContent
                        } else {
                            resultMap[m] = "-"
                            tunggakanResultMap[m] = null
                            osResultMap[m] = null
                        }
                    }

                    if (fetchSources.isNotEmpty()) {
                        SpreadsheetService.withSyncCsvCache {
                            val succeededMonths = mutableSetOf<Int>()
                            suspend fun collectCustomerStream(
                                sources: Map<Int, Pair<String?, String?>>,
                                concurrency: Int
                            ) {
                                repository.fetchMonthlyKolekStream(sources, concurrency = concurrency).collect { (m, maps) ->
                                    val hasRemoteData = maps.kolekMap.isNotEmpty() || maps.tunggakanMap.isNotEmpty() || maps.osMap.isNotEmpty()
                                    val activeKolekMap = if (maps.kolekMap.isNotEmpty()) {
                                        monthlyLw321KolekCache[m] = maps.kolekMap
                                        maps.kolekMap
                                    } else {
                                        monthlyLw321KolekCache[m]
                                    }
                                    val activeTgkMap = if (hasRemoteData) {
                                        monthlyLw321TunggakanCache[m] = maps.tunggakanMap
                                        maps.tunggakanMap
                                    } else {
                                        monthlyLw321TunggakanCache[m]
                                    }
                                    val activeOsMap = if (maps.osMap.isNotEmpty()) {
                                        monthlyLw321OsCache[m] = maps.osMap
                                        maps.osMap
                                    } else {
                                        monthlyLw321OsCache[m]
                                    }
                                    if (hasRemoteData) {
                                        repository.saveMonthlyHistory(m, maps.kolekMap, maps.tunggakanMap, maps.osMap)
                                        val srcPair = sources[m]
                                        cacheMonthlyCustomerSnapshotIfRecent(
                                            m,
                                            srcPair?.first,
                                            srcPair?.second,
                                            computeRecentHistoryMonthKeys()
                                        )
                                        markMonthHistorySynced(m, lw321AllUrls[m]?.value ?: "")
                                        sessionSyncedHistoryMonths.add(m)
                                        succeededMonths.add(m)
                                    }
                                    resultMap[m] = activeKolekMap?.let { map -> lookupKeys.firstNotNullOfOrNull { k -> map[k] } } ?: "-"
                                    tunggakanResultMap[m] = activeTgkMap?.let { map -> lookupKeys.firstNotNullOfOrNull { k -> map[k] } }
                                    osResultMap[m] = activeOsMap?.let { map -> lookupKeys.firstNotNullOfOrNull { k -> map[k] } }
                                    monthlyKolekHistory.value = resultMap.toMap()
                                    monthlyTunggakanHistory.value = tunggakanResultMap.toMap()
                                    monthlyOsHistory.value = osResultMap.toMap()
                                }
                            }

                            collectCustomerStream(fetchSources, concurrency = 3)
                            val failedCustomerMonths = fetchSources.filterKeys { it !in succeededMonths }
                            if (failedCustomerMonths.isNotEmpty() && !isOffline && repository.isNetworkAvailable(getApplication())) {
                                kotlinx.coroutines.delay(650)
                                collectCustomerStream(failedCustomerMonths, concurrency = 2)
                            }
                        }
                    }
                }

                monthlyKolekHistory.value = resultMap.toMap()
                monthlyTunggakanHistory.value = tunggakanResultMap.toMap()
                monthlyOsHistory.value = osResultMap.toMap()
                publishMonthlyKolekHistory()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                android.util.Log.e("CustomerViewModel", "Failed to load monthly customer history", e)
            } finally {
                isMonthlyKolekLoading.value = false
            }
        }
    }

    /**
     * Load prior month's Kolek map from LW321 All (e.g. if report month is 8 -> load month 7).
     * Cached in memory and Room MonthlyHistoryDao for instant offline access.
     */
    fun loadPriorMonthLw321KolekMap(month: Int) {
        if (month !in 1..12) return
        val inMemory = monthlyLw321KolekCache[month]
        if (!inMemory.isNullOrEmpty()) {
            priorMonthLw321KolekMap.value = inMemory
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val roomMaps = repository.getMonthlyHistoryMapsOnce(month)
            if (roomMaps.kolekMap.isNotEmpty()) {
                monthlyLw321KolekCache[month] = roomMaps.kolekMap
                if (roomMaps.tunggakanMap.isNotEmpty()) monthlyLw321TunggakanCache[month] = roomMaps.tunggakanMap
                if (roomMaps.osMap.isNotEmpty()) monthlyLw321OsCache[month] = roomMaps.osMap
                priorMonthLw321KolekMap.value = roomMaps.kolekMap
                publishMonthlyKolekHistory()
                return@launch
            }

            val legacyCached = LocalSummaryCache.loadMonthlyKolekMap(getApplication(), month)
            if (!legacyCached.isNullOrEmpty()) {
                monthlyLw321KolekCache[month] = legacyCached
                priorMonthLw321KolekMap.value = legacyCached
                publishMonthlyKolekHistory()
                repository.saveMonthlyHistory(
                    month,
                    legacyCached,
                    LocalSummaryCache.loadMonthlyTunggakanMap(getApplication(), month).orEmpty(),
                    LocalSummaryCache.loadMonthlyOsMap(getApplication(), month).orEmpty()
                )
                return@launch
            }

            val isOffline = isOfflineModeEnabled.value
            if (!isOffline && !repository.isNetworkAvailable(getApplication())) {
                return@launch
            }
            val url = lw321AllUrls[month]?.value ?: ""
            val offlineContent = if (isOffline) {
                getOfflineFileContent("lw321_all_$month") ?: getOfflineFileContent("url_2")
            } else null

            if (url.isNotBlank() || !offlineContent.isNullOrBlank()) {
                val fetchedMaps = SpreadsheetService.fetchLw321MonthlyKolekAndTunggakanMaps(
                    if (isOffline) null else url,
                    offlineContent
                )
                if (fetchedMaps.kolekMap.isNotEmpty()) {
                    monthlyLw321KolekCache[month] = fetchedMaps.kolekMap
                    if (fetchedMaps.tunggakanMap.isNotEmpty()) monthlyLw321TunggakanCache[month] = fetchedMaps.tunggakanMap
                    if (fetchedMaps.osMap.isNotEmpty()) monthlyLw321OsCache[month] = fetchedMaps.osMap
                    priorMonthLw321KolekMap.value = fetchedMaps.kolekMap
                    publishMonthlyKolekHistory()
                    repository.saveMonthlyHistory(month, fetchedMaps.kolekMap, fetchedMaps.tunggakanMap, fetchedMaps.osMap)
                }
            }
        }
    }

    fun selectPeriodSource(source: String) {
        selectedPeriodSource.value = source
        viewModelScope.launch(Dispatchers.IO) {
            val periodKey = when {
                source == "BULAN_LALU" -> "PERIOD_BULAN_LALU"
                source == "AKHIR_BULAN" -> "PERIOD_AKHIR_BULAN"
                source == "DAILY" -> "PERIOD_DAILY"
                source.startsWith("BULAN_") -> {
                    val m = source.removePrefix("BULAN_").toIntOrNull()
                    if (m != null && m in 1..12) "PERIOD_LW321_ALL_$m" else ""
                }
                else -> ""
            }
            if (periodKey.isNotBlank() && repository.copyPeriodToMenu(periodKey, "INTRAKOMP")) {
                return@launch
            }
            refreshSpreadsheetData(force = false)
        }
    }

    fun setFilterBulanLunas(bulan: String) {
        filterBulanLunas.value = bulan
    }

    fun extractDateFromCsvContent(csvContent: String): String {
        return SpreadsheetService.extractPeriodeDateFromCsv(csvContent)
    }

    fun fetchPeriodDates() {
        viewModelScope.launch(Dispatchers.IO) {
            if (isOfflineModeEnabled.value) {
                val offlineTargets = listOf(
                    Triple("period_date_daily", periodDateDaily, "url_3"),
                    Triple("period_date_bulan_lalu", periodDateBulanLalu, "url_1"),
                    Triple("period_date_akhir_bulan", periodDateAkhirBulan, "url_2"),
                    Triple("period_date_lw325", periodDateLw325, "e_url_1")
                )
                coroutineScope {
                    offlineTargets.map { (prefKey, stateFlow, fileKey) ->
                        async(Dispatchers.IO) {
                            val content = getOfflineFileContent(fileKey)
                            if (!content.isNullOrBlank()) {
                                val d = withContext(Dispatchers.Default) { extractDateFromCsvContent(content) }
                                if (d.isNotBlank()) {
                                    sharedPrefs.edit().putString(prefKey, d).apply()
                                    stateFlow.value = d
                                }
                            }
                        }
                    }.awaitAll()
                }
                return@launch
            }

            SpreadsheetService.withSyncCsvCache {
                coroutineScope {
                    val onlineTargets = listOf(
                        Triple("period_date_bulan_lalu", periodDateBulanLalu, url1.value),
                        Triple("period_date_akhir_bulan", periodDateAkhirBulan, url2.value),
                        Triple("period_date_daily", periodDateDaily, url3.value),
                        Triple("period_date_lw325", periodDateLw325, eUrl1.value)
                    )
                    onlineTargets.map { (prefKey, stateFlow, url) ->
                        async(Dispatchers.IO) {
                            if (url.isNotBlank()) {
                                val date = extractB5DateFromUrlOrCache(url)
                                if (date.isNotBlank()) {
                                    sharedPrefs.edit().putString(prefKey, date).apply()
                                    stateFlow.value = date
                                }
                            }
                        }
                    }.awaitAll()
                }
            }
        }
    }

    private suspend fun extractB5DateFromUrlOrCache(rawUrl: String): String {
        if (rawUrl.isBlank()) return ""
        return try {
            val csvContent = SpreadsheetService.getCachedCsvDuringSync(rawUrl)
                ?: SpreadsheetService.downloadSpreadsheetCsv(rawUrl)
            if (csvContent.isNotBlank()) {
                withContext(Dispatchers.Default) { extractDateFromCsvContent(csvContent) }
            } else ""
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            android.util.Log.e("CustomerViewModel", "Failed to extract B5 from $rawUrl", e)
            ""
        }
    }

    fun saveCustomUrl(url: String) {
        val trimmed = url.trim()
        sharedPrefs.edit().putString("custom_spreadsheet_url", trimmed).apply()
        customSpreadsheetUrl.value = trimmed
    }

    fun toggleOfflineMode(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("is_offline_mode_enabled", enabled).apply()
        isOfflineModeEnabled.value = enabled
        viewModelScope.launch(Dispatchers.IO) {
            if (enabled || repository.getTotalCustomersCount() == 0) {
                refreshSpreadsheetData(force = false)
            }
        }
    }

    fun getOfflineFileContent(key: String): String? {
        return try {
            val file = java.io.File(getApplication<Application>().filesDir, "offline_$key.csv")
            if (file.exists()) {
                file.readText()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    fun deleteOfflineFile(key: String) {
        try {
            val file = java.io.File(getApplication<Application>().filesDir, "offline_$key.csv")
            if (file.exists()) {
                file.delete()
            }
            sharedPrefs.edit().remove("offline_name_$key").apply()
            when (key) {
                "url_1" -> offlineNameUrl1.value = ""
                "url_2" -> offlineNameUrl2.value = ""
                "url_3" -> offlineNameUrl3.value = ""
                "url_4" -> offlineNameUrl4.value = ""
                "e_url_1" -> offlineNameEUrl1.value = ""
                "e_url_2" -> offlineNameEUrl2.value = ""
                "k_url_1" -> offlineNameKUrl1.value = ""
                "di319_url" -> offlineNameDi319Url.value = ""
                "lw325_daily_url" -> offlineNameLw325Daily.value = ""
                "collection_report_url" -> offlineNameCollectionReport.value = ""
            }
            if (isOfflineModeEnabled.value) {
                refreshSpreadsheetData()
            }
        } catch (e: Exception) {
            android.util.Log.e("CustomerViewModel", "Failed to delete offline file $key", e)
        }
    }

    fun saveOfflineFile(key: String, content: String, displayName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val file = java.io.File(getApplication<Application>().filesDir, "offline_$key.csv")
                file.writeText(content)
                sharedPrefs.edit().putString("offline_name_$key", displayName).apply()
                
                viewModelScope.launch(Dispatchers.Main) {
                    when (key) {
                        "url_1" -> offlineNameUrl1.value = displayName
                        "url_2" -> offlineNameUrl2.value = displayName
                        "url_3" -> offlineNameUrl3.value = displayName
                        "url_4" -> offlineNameUrl4.value = displayName
                        "e_url_1" -> offlineNameEUrl1.value = displayName
                        "e_url_2" -> offlineNameEUrl2.value = displayName
                        "k_url_1" -> offlineNameKUrl1.value = displayName
                        "di319_url" -> offlineNameDi319Url.value = displayName
                        "lw325_daily_url" -> offlineNameLw325Daily.value = displayName
                        "collection_report_url" -> offlineNameCollectionReport.value = displayName
                    }
                }
                
                val date = extractB5FromCsvContent(content)
                if (date.isNotBlank()) {
                    sharedPrefs.edit().putString("period_date_${getPeriodKey(key)}", date).apply()
                    viewModelScope.launch(Dispatchers.Main) {
                        when (key) {
                            "url_1" -> periodDateBulanLalu.value = date
                            "url_2" -> periodDateAkhirBulan.value = date
                            "url_3" -> periodDateDaily.value = date
                            "e_url_1" -> periodDateLw325.value = date
                        }
                    }
                }
                
                if (isOfflineModeEnabled.value) {
                    refreshSpreadsheetData()
                }
            } catch (e: Exception) {
                android.util.Log.e("CustomerViewModel", "Failed to save offline file $key", e)
            }
        }
    }

    private fun getPeriodKey(key: String): String {
        return when (key) {
            "url_1" -> "bulan_lalu"
            "url_2" -> "akhir_bulan"
            "url_3" -> "daily"
            "e_url_1" -> "lw325"
            else -> ""
        }
    }

    private fun extractB5FromCsvContent(csvContent: String): String {
        return SpreadsheetService.extractPeriodeDateFromCsv(csvContent)
    }

    fun deleteCustomUrl() {
        sharedPrefs.edit().remove("custom_spreadsheet_url").apply()
        customSpreadsheetUrl.value = ""
    }

    fun isPastDate(dateStr: String): Boolean {
        return try {
            val formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
            val parsedDate = java.time.LocalDate.parse(dateStr, formatter)
            val today = java.time.LocalDate.now()
            parsedDate.isBefore(today)
        } catch (e: Exception) {
            false
        }
    }

    fun getActiveVisitDate(): String {
        val dateVal = filterBulanLunas.value
        return if (dateVal == "SEMUA" || dateVal.isBlank() || dateVal.length != 10) {
            java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("id", "ID")).format(java.util.Date())
        } else {
            dateVal
        }
    }

    fun kunjunganCustomerKey(customer: CustomerEntity): String =
        customer.noRekening.trim().ifBlank {
            customer.cif.trim().ifBlank { customer.namaNasabah.trim() }
        }

    private fun rawKunjunganCustomerKey(customer: CustomerEntity): String =
        if (customer.noRekening.isNotBlank()) customer.noRekening
        else if (customer.cif.isNotBlank()) customer.cif
        else customer.namaNasabah

    private fun computeKunjunganKeysForDate(date: String): Set<String> {
        if (sharedPrefs.getBoolean("kunjungan_manually_cleared_$date", false)) {
            val added = (sharedPrefs.getStringSet("kunjungan_added_$date", emptySet()) ?: emptySet())
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            if (added.isEmpty()) return emptySet()
        }
        return if (isPastDate(date)) {
            (sharedPrefs.getStringSet("kunjungan_history_$date", emptySet()) ?: emptySet())
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        } else {
            val added = (sharedPrefs.getStringSet("kunjungan_added_$date", emptySet()) ?: emptySet())
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            val deleted = (sharedPrefs.getStringSet("kunjungan_deleted_$date", emptySet()) ?: emptySet())
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            added - deleted
        }
    }

    fun toggleKunjungan(customer: CustomerEntity) {
        val key = kunjunganCustomerKey(customer)
        val rawKey = rawKunjunganCustomerKey(customer)
        if (key.isBlank()) return
        val D = getActiveVisitDate()
        if (isPastDate(D)) return

        val deleted = (sharedPrefs.getStringSet("kunjungan_deleted_$D", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        val added = (sharedPrefs.getStringSet("kunjungan_added_$D", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()

        val isChecked = added.contains(key) && !deleted.contains(key)
        val editor = sharedPrefs.edit()

        if (isChecked) {
            added.remove(key)
            added.remove(rawKey)
            deleted.add(key)

            editor.remove("tindak_lanjut_$key")
                .remove("tindak_lanjut_date_$key")
                .remove("tindak_lanjut_kunjungan_$key")
                .remove("tindak_lanjut_date_kunjungan_$key")
            if (rawKey != key) {
                editor.remove("tindak_lanjut_$rawKey")
                    .remove("tindak_lanjut_date_$rawKey")
                    .remove("tindak_lanjut_kunjungan_$rawKey")
                    .remove("tindak_lanjut_date_kunjungan_$rawKey")
            }
            val currentMap = tindakLanjutMap.value.toMutableMap()
            currentMap.remove(key)
            currentMap.remove("kunjungan_$key")
            currentMap.remove(rawKey)
            currentMap.remove("kunjungan_$rawKey")
            tindakLanjutMap.value = currentMap

            if ((added - deleted).isEmpty()) {
                editor.putBoolean("kunjungan_manually_cleared_$D", true)
            }
        } else {
            added.add(key)
            deleted.remove(key)
            deleted.remove(rawKey)

            val history = (sharedPrefs.getStringSet("kunjungan_history_$D", emptySet()) ?: emptySet())
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            history.add(key)
            editor.putStringSet("kunjungan_history_$D", history)
            editor.remove("kunjungan_manually_cleared_$D")
        }

        editor.putStringSet("kunjungan_deleted_$D", deleted)
        editor.putStringSet("kunjungan_added_$D", added)
        editor.apply()

        kunjunganUpdateTrigger.value = kunjunganUpdateTrigger.value + 1L
    }

    fun addKunjungan(customer: CustomerEntity) {
        val key = kunjunganCustomerKey(customer)
        val rawKey = rawKunjunganCustomerKey(customer)
        if (key.isBlank()) return
        val D = getActiveVisitDate()
        if (isPastDate(D)) return

        val deleted = (sharedPrefs.getStringSet("kunjungan_deleted_$D", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        val added = (sharedPrefs.getStringSet("kunjungan_added_$D", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        val history = (sharedPrefs.getStringSet("kunjungan_history_$D", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()

        deleted.remove(key)
        deleted.remove(rawKey)
        added.add(key)
        history.add(key)

        sharedPrefs.edit()
            .putStringSet("kunjungan_deleted_$D", deleted)
            .putStringSet("kunjungan_added_$D", added)
            .putStringSet("kunjungan_history_$D", history)
            .remove("kunjungan_manually_cleared_$D")
            .apply()

        kunjunganUpdateTrigger.value = kunjunganUpdateTrigger.value + 1L
    }

    val tindakLanjutMap = MutableStateFlow<Map<String, String>>(emptyMap())

    private fun loadTindakLanjutMap() {
        val all = sharedPrefs.all
        val map = mutableMapOf<String, String>()
        for ((k, v) in all) {
            if (k.startsWith("tindak_lanjut_") && !k.startsWith("tindak_lanjut_date_") && v is String) {
                map[k.removePrefix("tindak_lanjut_")] = v
            }
        }
        tindakLanjutMap.value = map
    }

    fun saveTindakLanjut(customer: CustomerEntity, option: String, isKunjungan: Boolean = false) {
        val key = if (customer.noRekening.isNotBlank()) customer.noRekening else if (customer.cif.isNotBlank()) customer.cif else customer.namaNasabah
        val prefKey = if (isKunjungan) "tindak_lanjut_kunjungan_$key" else "tindak_lanjut_$key"
        val datePrefKey = if (isKunjungan) "tindak_lanjut_date_kunjungan_$key" else "tindak_lanjut_date_$key"
        sharedPrefs.edit().putString(prefKey, option).apply()
        
        // Save today's date
        val todayStr = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(java.time.LocalDate.now())
        sharedPrefs.edit().putString(datePrefKey, todayStr).apply()
        
        val mapKey = if (isKunjungan) "kunjungan_$key" else key
        val current = tindakLanjutMap.value.toMutableMap()
        current[mapKey] = option
        tindakLanjutMap.value = current
    }

    fun deleteTindakLanjut(customer: CustomerEntity, isKunjungan: Boolean = false) {
        val rawKey = if (customer.noRekening.isNotBlank()) customer.noRekening else if (customer.cif.isNotBlank()) customer.cif else customer.namaNasabah
        val trimmedKey = rawKey.trim()
        val editor = sharedPrefs.edit()
        val current = tindakLanjutMap.value.toMutableMap()
        for (k in setOf(rawKey, trimmedKey).filter { it.isNotBlank() }) {
            val prefKey = if (isKunjungan) "tindak_lanjut_kunjungan_$k" else "tindak_lanjut_$k"
            val datePrefKey = if (isKunjungan) "tindak_lanjut_date_kunjungan_$k" else "tindak_lanjut_date_$k"
            editor.remove(prefKey).remove(datePrefKey)
            val mapKey = if (isKunjungan) "kunjungan_$k" else k
            current.remove(mapKey)
        }
        editor.apply()
        tindakLanjutMap.value = current
    }

    fun resetBayarFullTindakLanjut(): Int {
        val editor = sharedPrefs.edit()
        val all = sharedPrefs.all
        val current = tindakLanjutMap.value.toMutableMap()
        var count = 0

        for ((k, v) in all) {
            if (k.startsWith("tindak_lanjut_") && !k.startsWith("tindak_lanjut_date_") && v is String) {
                if (v.equals("Bayar", ignoreCase = true) || v.equals("Bayar Full", ignoreCase = true) || v.equals("Bayar Lunas", ignoreCase = true)) {
                    val mapKey = k.removePrefix("tindak_lanjut_")
                    editor.remove(k)
                    editor.remove("tindak_lanjut_date_$mapKey")
                    current.remove(mapKey)
                    count++
                }
            }
        }
        editor.apply()
        tindakLanjutMap.value = current
        return count
    }

    fun clearAllKunjungan() {
        val activeDates = linkedSetOf(getActiveVisitDate(), activeVisitDateStr.value).apply {
            val bulanFilter = filterBulanLunas.value.trim()
            if (bulanFilter != "SEMUA" && bulanFilter.length == 10) add(bulanFilter)
        }

        val allPrefKeys = sharedPrefs.all.keys.toList()
        val editor = sharedPrefs.edit()

        for (prefKey in allPrefKeys) {
            if (prefKey.startsWith("tindak_lanjut_kunjungan_") || prefKey.startsWith("tindak_lanjut_date_kunjungan_")) {
                editor.remove(prefKey)
            }
        }

        val keysToClear = kunjunganKeys.value
        for (d in activeDates) {
            val addedSet = sharedPrefs.getStringSet("kunjungan_added_$d", emptySet()) ?: emptySet()
            val historySet = sharedPrefs.getStringSet("kunjungan_history_$d", emptySet()) ?: emptySet()
            val deletedSet = sharedPrefs.getStringSet("kunjungan_deleted_$d", emptySet()) ?: emptySet()
            val allKeysForDate = HashSet<String>().apply {
                addAll(keysToClear)
                addAll(addedSet)
                addAll(historySet)
                addAll(deletedSet)
            }
            editor.remove("kunjungan_added_$d")
            editor.remove("kunjungan_history_$d")
            editor.putStringSet("kunjungan_deleted_$d", allKeysForDate)
            editor.putBoolean("kunjungan_manually_cleared_$d", true)
        }
        editor.commit()

        tindakLanjutMap.value = tindakLanjutMap.value.filterKeys { !it.startsWith("kunjungan_") }

        if (selectedMenu.value == "KUNJUNGAN") {
            batchFilterSwitching.value = true
            try {
                if (filterKolek.value != "SEMUA") filterKolek.value = "SEMUA"
                if (filterTahunLunas.value != "SEMUA") filterTahunLunas.value = "SEMUA"
            } finally {
                batchFilterSwitching.value = false
            }
        }

        kunjunganUpdateTrigger.value = kunjunganUpdateTrigger.value + 1L
    }

    fun selectVisitDate(dateStr: String) {
        filterBulanLunas.value = dateStr
        sharedPrefs.edit().remove("kunjungan_manually_cleared_$dateStr").apply()
        viewModelScope.launch {
            generateKunjunganIfEmpty(dateStr)
        }
    }

    suspend fun generateKunjunganIfEmpty(dateStr: String) {
        if (dateStr == "SEMUA" || dateStr.isBlank() || isPastDate(dateStr)) return
        val D = dateStr
        if (sharedPrefs.getBoolean("kunjungan_manually_cleared_$D", false)) return

        val added = (sharedPrefs.getStringSet("kunjungan_added_$D", emptySet()) ?: emptySet()).toMutableSet()
        val deleted = (sharedPrefs.getStringSet("kunjungan_deleted_$D", emptySet()) ?: emptySet()).toMutableSet()

        if ((added - deleted).isNotEmpty()) {
            return
        }

        // Retrieve INTRAKOMP customers
        val intraList = repository.getCustomersFlow("INTRAKOMP").first()
        val pn = loggedInPN.value.trim()
        val targetDigits = Regex("""\d{4,9}""").find(pn)?.value ?: ""
        val pool = if (pn.isNotBlank()) {
            val filtered = intraList.filter { cust ->
                val custPn = cust.pnMantri.trim()
                val custDigits = custPn.filter { it.isDigit() }
                val matchPn = when {
                    custPn.isBlank() && targetDigits.isBlank() -> false
                    custPn.equals(pn, ignoreCase = true) -> true
                    targetDigits.isNotBlank() && (
                        custPn == targetDigits ||
                        custDigits == targetDigits ||
                        custDigits.trimStart('0') == targetDigits.trimStart('0') ||
                        (targetDigits.length >= 5 && custDigits.endsWith(targetDigits)) ||
                        (custDigits.length >= 5 && targetDigits.endsWith(custDigits))
                    ) -> true
                    else -> false
                }
                val matchName = cust.namaMantri.isNotBlank() && (
                    cust.namaMantri.contains(pn, ignoreCase = true) ||
                    (pn.contains(" - ") && cust.namaMantri.contains(pn.substringAfter(" - ").trim(), ignoreCase = true))
                )
                matchPn || matchName
            }
            if (filtered.isNotEmpty()) filtered else intraList
        } else {
            if (filterMantri.value != "SEMUA") {
                val targetClean = cleanMantriNameOnly(filterMantri.value)
                val filtered = intraList.filter { cust ->
                    val itemClean = cleanMantriNameOnly(cust.namaMantri)
                    if (targetClean == "Blank PN") {
                        cust.namaMantri.isBlank() || cust.namaMantri.equals("Blank PN", ignoreCase = true) || itemClean == "Blank PN"
                    } else {
                        itemClean.equals(targetClean, ignoreCase = true) || cust.namaMantri.equals(filterMantri.value, ignoreCase = true)
                    }
                }
                if (filtered.isNotEmpty()) filtered else intraList
            } else {
                intraList
            }
        }

        if (pool.isEmpty()) return

        // Group candidates by Desa (uppercase)
        val nonBlankDesaGroups = pool.filter { it.desa.isNotBlank() }.groupBy { it.desa.trim().uppercase() }
        val blankDesaList = pool.filter { it.desa.isBlank() }
        val preferredDesa = filterTahunLunas.value.trim().uppercase()

        // Prioritize preferred desa if selected, otherwise the desa with the most customers
        val sortedDesaEntries = nonBlankDesaGroups.entries.sortedWith(
            compareByDescending<Map.Entry<String, List<CustomerEntity>>> { 
                preferredDesa != "SEMUA" && it.key == preferredDesa 
            }.thenByDescending { 
                it.value.size 
            }
        )

        val chosenKeys = mutableSetOf<String>()
        // 1. Take up to 15 from prioritized desa(s)
        for (entry in sortedDesaEntries) {
            for (cust in entry.value) {
                val key = kunjunganCustomerKey(cust)
                if (key.isNotBlank()) {
                    chosenKeys.add(key)
                    if (chosenKeys.size >= 15) break
                }
            }
            if (chosenKeys.size >= 15) break
        }

        // 2. If still < 15, fallback to blank desa customers if any
        if (chosenKeys.size < 15) {
            for (cust in blankDesaList) {
                val key = kunjunganCustomerKey(cust)
                if (key.isNotBlank()) {
                    chosenKeys.add(key)
                    if (chosenKeys.size >= 15) break
                }
            }
        }

        if (chosenKeys.isNotEmpty()) {
            val editor = sharedPrefs.edit()
            editor.putStringSet("kunjungan_added_$D", chosenKeys)
            editor.putStringSet("kunjungan_history_$D", chosenKeys)
            editor.putStringSet("kunjungan_deleted_$D", emptySet())
            editor.apply()
            kunjunganUpdateTrigger.value = kunjunganUpdateTrigger.value + 1L
        }
    }

    private fun saveMenuFiltersToPrefs(menu: String, filters: FilterParams) {
        sharedPrefs.edit()
            .putString("filter_${menu}_search", filters.search)
            .putString("filter_${menu}_kolek", filters.kolek)
            .putString("filter_${menu}_mantri", filters.mantri)
            .putString("filter_${menu}_bulan", filters.bulan)
            .putString("filter_${menu}_tahun", filters.tahun)
            .putString("filter_${menu}_os", filters.osVal)
            .putString("filter_${menu}_plafond", filters.plVal)
            .putString("filter_${menu}_tenor", filters.tnVal)
            .putString("filter_${menu}_segmen", filters.segmen)
            .putString("filter_${menu}_kolek_update", filters.kolekUpdate)
            .putString("filter_${menu}_kolek_bln_lalu", filters.kolekBlnLalu)
            .putString("filter_${menu}_npd", filters.npd)
            .putString("filter_${menu}_alamat", filters.alamat)
            .putBoolean("filter_${menu}_setor_pokok", filters.setorPokok)
            .putBoolean("filter_${menu}_tusim", filters.tusim)
            .putBoolean("filter_${menu}_tucil", filters.tucil)
            .putBoolean("filter_${menu}_tg_kurang_6_bln", filters.tunggakanKurang6Bln)
            .putBoolean("filter_${menu}_jt_only", filters.jatuhTempoOnly)
            .putInt("filter_${menu}_jt_h", filters.jatuhTempoH)
            .putString("filter_${menu}_desa", filters.desa)
            .apply()
    }

    private fun loadMenuFiltersFromPrefs(menu: String): FilterParams {
        return FilterParams(
            search = sharedPrefs.getString("filter_${menu}_search", "") ?: "",
            kolek = sharedPrefs.getString("filter_${menu}_kolek", "SEMUA") ?: "SEMUA",
            mantri = sharedPrefs.getString("filter_${menu}_mantri", "SEMUA") ?: "SEMUA",
            bulan = sharedPrefs.getString("filter_${menu}_bulan", "SEMUA") ?: "SEMUA",
            tahun = sharedPrefs.getString("filter_${menu}_tahun", "SEMUA") ?: "SEMUA",
            osVal = sharedPrefs.getString("filter_${menu}_os", "SEMUA") ?: "SEMUA",
            plVal = sharedPrefs.getString("filter_${menu}_plafond", "SEMUA") ?: "SEMUA",
            tnVal = sharedPrefs.getString("filter_${menu}_tenor", "SEMUA") ?: "SEMUA",
            segmen = sharedPrefs.getString("filter_${menu}_segmen", "SEMUA") ?: "SEMUA",
            kolekUpdate = sharedPrefs.getString("filter_${menu}_kolek_update", "SEMUA") ?: "SEMUA",
            kolekBlnLalu = sharedPrefs.getString("filter_${menu}_kolek_bln_lalu", "SEMUA") ?: "SEMUA",
            npd = sharedPrefs.getString("filter_${menu}_npd", "SEMUA") ?: "SEMUA",
            alamat = sharedPrefs.getString("filter_${menu}_alamat", "") ?: "",
            setorPokok = sharedPrefs.getBoolean("filter_${menu}_setor_pokok", false),
            tusim = sharedPrefs.getBoolean("filter_${menu}_tusim", false),
            tucil = sharedPrefs.getBoolean("filter_${menu}_tucil", false),
            tunggakanKurang6Bln = sharedPrefs.getBoolean("filter_${menu}_tg_kurang_6_bln", false),
            jatuhTempoOnly = sharedPrefs.getBoolean("filter_${menu}_jt_only", false),
            jatuhTempoH = sharedPrefs.getInt("filter_${menu}_jt_h", 0),
            desa = sharedPrefs.getString("filter_${menu}_desa", "SEMUA") ?: "SEMUA"
        )
    }

    private val initialMenu = sharedPrefs.getString("last_selected_menu", "INTRAKOMP") ?: "INTRAKOMP"
    private val initialFilters = loadMenuFiltersFromPrefs(initialMenu)

    // UI state parameters
    val selectedMenu = MutableStateFlow(initialMenu)
    private val menuFilterCache = mutableMapOf<String, FilterParams>()
    private var isSwitchingMenu = false
    private val batchFilterSwitching = MutableStateFlow(false)
    val searchQuery = MutableStateFlow(initialFilters.search)
    val filterKolek = MutableStateFlow(initialFilters.kolek)
    val filterMantri = MutableStateFlow(initialFilters.mantri)
    val filterBulanLunas = MutableStateFlow(initialFilters.bulan)
    val filterTahunLunas = MutableStateFlow(initialFilters.tahun)
    val filterOS = MutableStateFlow(initialFilters.osVal)
    val filterPlafondRange = MutableStateFlow(initialFilters.plVal)
    val filterTenorRange = MutableStateFlow(initialFilters.tnVal)
    val filterSegmen = MutableStateFlow(initialFilters.segmen)
    val filterKolekUpdate = MutableStateFlow(initialFilters.kolekUpdate)
    val filterKolekBlnLalu = MutableStateFlow(initialFilters.kolekBlnLalu)
    val filterNpd = MutableStateFlow(initialFilters.npd)
    val filterAlamat = MutableStateFlow(initialFilters.alamat)
    val filterSetorPokok = MutableStateFlow(initialFilters.setorPokok)
    val filterTusim = MutableStateFlow(initialFilters.tusim)
    val filterTucil = MutableStateFlow(initialFilters.tucil)
    val filterTunggakanKurang6Bln = MutableStateFlow(initialFilters.tunggakanKurang6Bln)
    val filterJatuhTempoOnly = MutableStateFlow(initialFilters.jatuhTempoOnly)
    val selectedJatuhTempoH = MutableStateFlow(initialFilters.jatuhTempoH)
    val filterDesa = MutableStateFlow(initialFilters.desa)

    val sortColumn = MutableStateFlow(
        try {
            val savedCol = sharedPrefs.getString("last_sort_column", null)
            if (savedCol != null) SortColumn.valueOf(savedCol) else SortColumn.NAMA_NASABAH
        } catch (e: Exception) {
            SortColumn.NAMA_NASABAH
        }
    )
    val sortDirection = MutableStateFlow(
        try {
            val savedDir = sharedPrefs.getString("last_sort_direction", null)
            if (savedDir != null) SortDirection.valueOf(savedDir) else SortDirection.ASC
        } catch (e: Exception) {
            SortDirection.ASC
        }
    )

    val kunjunganUpdateTrigger = MutableStateFlow(0L)

    val activeVisitDateStr: StateFlow<String> = combine(filterBulanLunas, kunjunganUpdateTrigger) { dateVal, _ ->
        if (dateVal == "SEMUA" || dateVal.isBlank() || dateVal.length != 10) {
            java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("id", "ID")).format(java.util.Date())
        } else {
            dateVal
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("id", "ID")).format(java.util.Date()))

    val kunjunganHistorySet: StateFlow<Set<String>> = combine(activeVisitDateStr, kunjunganUpdateTrigger) { date, _ ->
        (sharedPrefs.getStringSet("kunjungan_history_$date", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val kunjunganDeletedSet: StateFlow<Set<String>> = combine(activeVisitDateStr, kunjunganUpdateTrigger) { date, _ ->
        (sharedPrefs.getStringSet("kunjungan_deleted_$date", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val kunjunganAddedSet: StateFlow<Set<String>> = combine(activeVisitDateStr, kunjunganUpdateTrigger) { date, _ ->
        (sharedPrefs.getStringSet("kunjungan_added_$date", emptySet()) ?: emptySet())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val kunjunganKeys: StateFlow<Set<String>> = combine(
        activeVisitDateStr,
        kunjunganUpdateTrigger
    ) { date, _ ->
        computeKunjunganKeysForDate(date)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        computeKunjunganKeysForDate(activeVisitDateStr.value)
    )

    // Intermediate helper state to compile additional filter params type-safely and avoid overflow
    private val filtersFlow = combine(
        combine(searchQuery, filterKolek, filterMantri) { s, k, m -> Triple(s, k, m) },
        combine(filterBulanLunas, filterTahunLunas, filterOS) { b, t, o -> Triple(b, t, o) },
        combine(filterPlafondRange, filterTenorRange, filterSegmen) { p, t, seg -> Triple(p, t, seg) },
        combine(filterKolekUpdate, filterNpd, filterAlamat, filterKolekBlnLalu, filterDesa) { ku, npd, al, kbl, des -> listOf(ku, npd, al, kbl, des) },
        combine(
            combine(filterSetorPokok, filterTusim, filterTucil, filterTunggakanKurang6Bln) { sp, tus, tuc, tg6 ->
                listOf(sp, tus, tuc, tg6)
            },
            combine(filterJatuhTempoOnly, selectedJatuhTempoH, batchFilterSwitching) { jt, jh, switching ->
                Triple(jt, jh, switching)
            }
        ) { toggles, jtTriple ->
            ToggleFilters(
                sp = toggles[0],
                tus = toggles[1],
                tuc = toggles[2],
                tg6 = toggles[3],
                jt = jtTriple.first,
                jtH = jtTriple.second
            ) to jtTriple.third
        }
    ) { group1, group2, group3, group4, togglePair ->
        val (group5, switching) = togglePair
        FilterParams(
            search = group1.first,
            kolek = group1.second,
            mantri = group1.third,
            bulan = group2.first,
            tahun = group2.second,
            osVal = group2.third,
            plVal = group3.first,
            tnVal = group3.second,
            segmen = group3.third,
            kolekUpdate = group4[0],
            npd = group4[1],
            alamat = group4[2],
            kolekBlnLalu = group4[3],
            setorPokok = group5.sp,
            tusim = group5.tus,
            tucil = group5.tuc,
            tunggakanKurang6Bln = group5.tg6,
            jatuhTempoOnly = group5.jt,
            jatuhTempoH = group5.jtH,
            desa = group4[4]
        ) to switching
    }
        .filter { !it.second }
        .map { it.first }
        .distinctUntilChanged()

    // Initialized in consolidated init block below after all properties are ready

    fun cleanMantriNameOnly(raw: String): String {
        if (raw.isBlank() || raw.equals("SEMUA", ignoreCase = true)) return raw
        mantriNameCache[raw]?.let { return it }
        var name = raw.trim()
        val result = if (name.equals("Blank PN", ignoreCase = true) || name.equals("TANPA NAMA", ignoreCase = true)) {
            "Blank PN"
        } else {
            name = name.replace(REGEX_MANTRI_PREFIX, "")
            if (name.contains("-")) {
                val parts = name.split("-")
                var firstText: String? = null
                var lastText: String? = null
                for (rawPart in parts) {
                    val part = rawPart.trim()
                    var hasLetter = false
                    var onlyDigitOrWs = true
                    for (ch in part) {
                        if (ch.isLetter()) hasLetter = true
                        if (!ch.isDigit() && !ch.isWhitespace()) onlyDigitOrWs = false
                    }
                    if (hasLetter) {
                        lastText = part
                        if (firstText == null && !onlyDigitOrWs) firstText = part
                    }
                }
                val textPart = firstText ?: lastText
                if (!textPart.isNullOrBlank()) {
                    name = textPart
                }
            }
            name = name.replace(REGEX_LEADING_DIGITS_SEP, "")
            name = name.replace(REGEX_PARENS_DIGITS, "")
            name = name.replace(REGEX_BRACKETS_DIGITS, "")
            name = name.replace(REGEX_LEADING_NON_ALPHA, "").trim()
            if (name.isBlank() || name.equals("TIDAK TERIDENTIFIKASI", ignoreCase = true) || name.equals("MIKRO", ignoreCase = true) || name.equals("BLANK PN", ignoreCase = true)) {
                "Blank PN"
            } else {
                name.uppercase()
            }
        }
        if (mantriNameCache.size > 2000) mantriNameCache.clear()
        mantriNameCache.putIfAbsent(raw, result)
        return result
    }

    // Dynamic list of unique Mantris based on active menu and dashboard data (tanpa No PN)
    val availableMantris: StateFlow<List<String>> = combine(
        selectedMenu,
        intraCustomersState,
        ekstraCustomersState,
        mantriSummaryBulanLalu,
        mantriSummaryAkhirBulan
    ) { menu, intra, ekstra, bln, akhir ->
        val customers = when (menu) {
            "KELOLAAN", "DASHBOARD", "INTRAKOMP" -> intra
            "EKSTRAKOMP" -> ekstra
            "KUNJUNGAN" -> intra + ekstra
            else -> emptyList()
        }
        val fromCust = customers.map { cleanMantriNameOnly(it.namaMantri) }.filter { it.isNotBlank() }
        val fromSummaries = (bln.keys + akhir.keys + mantriSummaryDaily.value.keys).map { cleanMantriNameOnly(it) }.filter { it.isNotBlank() }
        val allDistinct = (fromCust + fromSummaries).distinct()
        val nonBlank = allDistinct.filter { it != "Blank PN" }.sorted()
        val hasBlank = allDistinct.any { it == "Blank PN" }
        listWithAll(if (hasBlank) nonBlank + listOf("Blank PN") else nonBlank)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA"))

    val availableLoginMantris: StateFlow<List<MantriLoginOption>> = combine(
        intraCustomersState,
        mantriSummaryBulanLalu,
        mantriSummaryAkhirBulan,
        mantriSummaryDaily
    ) { customers, bln, akhir, daily ->
        fun toDisplayTitleCase(upperName: String): String =
            upperName.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }

        val nameToPn = linkedMapOf<String, String>()
        for (cust in customers) {
            val rawClean = cleanMantriNameOnly(cust.namaMantri)
            val cleanPn = cust.pnMantri.trim().filter { it.isDigit() }.trimStart('0')
                .ifEmpty { cust.pnMantri.trim().filter { it.isDigit() } }
            val resolvedUpperName = when {
                rawClean.isNotBlank() && rawClean != "Blank PN" -> rawClean
                cleanPn == "207803" -> "NURUL MUBIN"
                else -> ""
            }
            if (resolvedUpperName.isNotBlank()) {
                val existingPn = nameToPn[resolvedUpperName].orEmpty()
                if (existingPn.isBlank()) {
                    nameToPn[resolvedUpperName] = cleanPn
                }
            }
        }
        val summaryKeys = (bln.keys + akhir.keys + daily.keys)
        for (rawKey in summaryKeys) {
            val cleanName = cleanMantriNameOnly(rawKey)
            if (cleanName.isNotBlank() && cleanName != "Blank PN" && !nameToPn.containsKey(cleanName)) {
                val digitsFromKey = Regex("""\d{4,9}""").find(rawKey)?.value?.trimStart('0').orEmpty()
                nameToPn[cleanName] = digitsFromKey
            }
        }
        nameToPn.entries
            .map { (upperName, pn) ->
                MantriLoginOption(
                    pn = pn,
                    name = toDisplayTitleCase(upperName)
                )
            }
            .sortedBy { it.name.lowercase() }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun extractMonthFromDate(dateStr: String): String? = DateTenorUtils.extractMonthFromDate(dateStr)

    fun extractYearFromDate(dateStr: String): String? = DateTenorUtils.extractYearFromDate(dateStr)

    // Dynamic list of unique NPDs based on active menu's customers
    val availableNpds: StateFlow<List<String>> = combine(
        selectedMenu,
        intraCustomersState,
        ekstraCustomersState
    ) { menu, intra, ekstra ->
        val customers = when (menu) {
            "KELOLAAN", "KUNJUNGAN", "INTRAKOMP" -> intra
            "EKSTRAKOMP" -> ekstra
            else -> emptyList()
        }
        listWithAll(customers.map { it.npd.trim() }.filter { it.isNotBlank() }.distinct().sortedWith(compareBy { it.toIntOrNull() ?: Int.MAX_VALUE }))
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA"))

    val availableYearsPh: StateFlow<List<String>> = ekstraCustomersState.map { customers ->
        val years = customers.mapNotNull {
            val tglPh = it.extraColumns.split("||")
                .firstOrNull { it.startsWith("Tgl PH::") }
                ?.substringAfter("Tgl PH::") ?: ""
            extractYearFromDate(tglPh)
        }.filter { it.length == 4 && it.all { char -> char.isDigit() } }.distinct().sorted()
        listWithAll(years)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA"))

    val availableYearsRealisasi: StateFlow<List<String>> = ekstraCustomersState.map { customers ->
        val years = customers.mapNotNull {
            extractYearFromDate(it.tglReal)
        }.filter { it.length == 4 && it.all { char -> char.isDigit() } }.distinct().sorted()
        listWithAll(years)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA"))

    val availableSegmensEkstrakomp: StateFlow<List<String>> = ekstraCustomersState.map { customers ->
        val segmens = customers.map { mapEkstrakompSegmen(it.segmen) }.filter { it.isNotBlank() }.distinct().sorted()
        listWithAll(segmens)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA"))

    private fun matchesLoggedInPn(cust: CustomerEntity, pn: String): Boolean {
        if (pn.isBlank()) return true
        val rawPn = pn.trim()
        val targetDigits = Regex("""\d{4,9}""").find(rawPn)?.value ?: ""
        val custPn = cust.pnMantri.trim()
        val custDigits = custPn.filter { it.isDigit() }
        val matchPn = when {
            custPn.isBlank() && targetDigits.isBlank() -> false
            custPn.equals(rawPn, ignoreCase = true) -> true
            targetDigits.isNotBlank() && (
                custPn == targetDigits ||
                custDigits == targetDigits ||
                custDigits.trimStart('0') == targetDigits.trimStart('0') ||
                (targetDigits.length >= 5 && custDigits.endsWith(targetDigits)) ||
                (custDigits.length >= 5 && targetDigits.endsWith(custDigits))
            ) -> true
            else -> false
        }
        val matchName = cust.namaMantri.isNotBlank() && (
            cust.namaMantri.contains(rawPn, ignoreCase = true) ||
            (rawPn.contains(" - ") && cust.namaMantri.contains(rawPn.substringAfter(" - ").trim(), ignoreCase = true))
        )
        return matchPn || matchName
    }

    private fun extractCustomerDesa(customer: CustomerEntity): String =
        customer.desa.trim().uppercase().ifBlank {
            customer.extraColumns.split("||")
                .firstOrNull { it.startsWith("Desa::") }
                ?.substringAfter("Desa::")?.trim()?.uppercase() ?: ""
        }

    private fun canonicalKunjunganKolek(rawKolek: String): String {
        val s = rawKolek.trim()
        val u = s.uppercase()
        return when {
            u == "L" || u == "LANCAR" -> "Lancar"
            u == "SML1" || u == "SML 1" || u == "SML-1" || u == "DPK1" || u == "DPK 1" -> "SML1"
            u == "SML2" || u == "SML 2" || u == "SML-2" || u == "DPK2" || u == "DPK 2" -> "SML2"
            u == "SML3" || u == "SML 3" || u == "SML-3" || u == "DPK3" || u == "DPK 3" -> "SML3"
            u == "KL" || u.contains("KURANG") -> "Kurang Lancar"
            u == "D" || u.contains("DIRAGUKAN") -> "Diragukan"
            u == "M" || u.contains("MACET") -> "Macet"
            else -> s
        }
    }

    private fun filterPoolByKunjunganKolek(pool: List<CustomerEntity>, kolek: String): List<CustomerEntity> {
        return when (kolek) {
            "SEMUA_KELOLAAN" -> pool
            "SML" -> pool.filter { canonicalKunjunganKolek(it.kolek) in listOf("SML1", "SML2", "SML3") }
            "NPL" -> pool.filter { canonicalKunjunganKolek(it.kolek) in listOf("Kurang Lancar", "Diragukan", "Macet") }
            "Lancar" -> pool.filter { canonicalKunjunganKolek(it.kolek) == "Lancar" }
            "SML1" -> pool.filter { canonicalKunjunganKolek(it.kolek) == "SML1" }
            "SML2" -> pool.filter { canonicalKunjunganKolek(it.kolek) == "SML2" }
            "SML3" -> pool.filter { canonicalKunjunganKolek(it.kolek) == "SML3" }
            "Kurang Lancar" -> pool.filter { canonicalKunjunganKolek(it.kolek) == "Kurang Lancar" }
            "Diragukan" -> pool.filter { canonicalKunjunganKolek(it.kolek) == "Diragukan" }
            "Macet" -> pool.filter { canonicalKunjunganKolek(it.kolek) == "Macet" }
            else -> pool.filter { it.kolek.equals(kolek, ignoreCase = true) || canonicalKunjunganKolek(it.kolek).equals(kolek, ignoreCase = true) }
        }
    }

    val availableDesas: StateFlow<List<String>> = combine(
        selectedMenu,
        intraCustomersState,
        ekstraCustomersState,
        combine(loggedInPN, filterKolek, kunjunganKeys) { pn, kolek, keys -> Triple(pn, kolek, keys) }
    ) { menu, intra, ekstra, meta ->
        val (pn, kolek, keys) = meta
        val all = intra + ekstra
        val targetList = when (menu) {
            "KUNJUNGAN" -> {
                if (kolek != "SEMUA") {
                    val kelolaanPool = intra.filter { matchesLoggedInPn(it, pn) }
                    filterPoolByKunjunganKolek(kelolaanPool, kolek)
                } else {
                    all.filter { item ->
                        val key = kunjunganCustomerKey(item)
                        val rawKey = rawKunjunganCustomerKey(item)
                        keys.contains(key) || keys.contains(rawKey)
                    }.distinctBy { kunjunganCustomerKey(it) }
                }
            }
            "KELOLAAN" -> {
                if (pn.isNotBlank()) intra.filter { matchesLoggedInPn(it, pn) } else emptyList()
            }
            "EKSTRAKOMP" -> ekstra
            "INTRAKOMP" -> intra
            else -> all
        }
        val desas = targetList.mapNotNull { customer ->
            extractCustomerDesa(customer).takeIf { it.isNotBlank() }
        }.distinct().sorted()
        listWithAll(desas)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA"))

    val availableKoleksKunjungan: StateFlow<List<Pair<String, String>>> = combine(
        intraCustomersState,
        ekstraCustomersState,
        loggedInPN,
        filterTahunLunas,
        kunjunganKeys
    ) { intra, ekstra, pn, selectedDesa, keys ->
        val kelolaanPool = intra.filter { matchesLoggedInPn(it, pn) }
        val desaFilteredPool = if (selectedDesa != "SEMUA" && selectedDesa.isNotBlank()) {
            val targetDesa = selectedDesa.trim().uppercase()
            val byDesa = kelolaanPool.filter { extractCustomerDesa(it) == targetDesa }
            if (byDesa.isNotEmpty()) byDesa else kelolaanPool
        } else {
            kelolaanPool
        }

        val options = mutableListOf(
            "SEMUA" to "Daftar Rencana (Default)"
        )
        if (desaFilteredPool.isNotEmpty()) {
            options.add("SEMUA_KELOLAAN" to "Semua Kolek (Kelolaan)")
        }

        val sourcePoolForKoleks = if (desaFilteredPool.isNotEmpty()) {
            desaFilteredPool
        } else {
            (intra + ekstra).filter { item ->
                val key = kunjunganCustomerKey(item)
                val rawKey = rawKunjunganCustomerKey(item)
                keys.contains(key) || keys.contains(rawKey)
            }.distinctBy { kunjunganCustomerKey(it) }
        }

        val canonicalOrder = listOf("Lancar", "SML1", "SML2", "SML3", "Kurang Lancar", "Diragukan", "Macet")
        val presentKoleks = sourcePoolForKoleks
            .map { canonicalKunjunganKolek(it.kolek) }
            .filter { it.isNotBlank() }
            .toSet()

        canonicalOrder.forEach { k ->
            if (k in presentKoleks) {
                options.add(k to k)
            }
        }
        presentKoleks
            .filter { it !in canonicalOrder }
            .sorted()
            .forEach { k ->
                options.add(k to k)
            }

        options
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA" to "Daftar Rencana (Default)"))

    // Intermediate filtered list before Tahun Lunas & Sorting, used by both availableYears and customersList
    private val customersFilteredBeforeTahun: StateFlow<List<CustomerEntity>> = combine(
        combine(selectedMenu, intraCustomersState, ekstraCustomersState) { menu, intra, ekstra ->
            when (menu) {
                "KUNJUNGAN" -> intra + ekstra
                "EKSTRAKOMP" -> ekstra
                "KELOLAAN", "INTRAKOMP" -> intra
                else -> emptyList()
            }
        },
        filtersFlow,
        combine(loggedInPN, selectedMenu, kunjunganKeys, activeVisitDateStr, batchFilterSwitching) { pn, menu, keys, date, switching ->
            CustomerListMetadata(pn, menu, keys, date) to switching
        }.filter { !it.second }.map { it.first },
        combine(dailyDataMap, di319Rows, tindakLanjutMap) { dMap, di319, tlMap -> Triple(dMap, di319, tlMap) }
    ) { rawList, filterParams, details, extraData ->
        val loggedInPN = details.loggedInPN
        val selectedMenu = details.selectedMenu
        val keys = details.kunjunganKeys
        val activeDate = details.activeVisitDate
        val (dMap, di319List, tlMap) = extraData
        val search = filterParams.search
        val kolek = filterParams.kolek
        val mantri = filterParams.mantri
        val bulan = filterParams.bulan
        val tahun = filterParams.tahun
        val osVal = filterParams.osVal
        val plVal = filterParams.plVal
        val tnVal = filterParams.tnVal
        val kolekUpdate = filterParams.kolekUpdate
        val npd = filterParams.npd
        val alamat = filterParams.alamat
        val setorPokok = filterParams.setorPokok
        val tusim = filterParams.tusim
        val tucil = filterParams.tucil
        val tunggakanKurang6Bln = filterParams.tunggakanKurang6Bln
        
        var filteredList = rawList
        
        // Filter by loggedInPN if set AND on KELOLAAN menu
        if (selectedMenu == "KELOLAAN") {
            if (loggedInPN.isNotBlank()) {
                val rawPn = loggedInPN.trim()
                val targetDigits = Regex("""\d{4,9}""").find(rawPn)?.value ?: ""
                filteredList = filteredList.filter { cust ->
                    val custPn = cust.pnMantri.trim()
                    val custDigits = custPn.filter { it.isDigit() }
                    val matchPn = when {
                        custPn.isBlank() && targetDigits.isBlank() -> false
                        custPn.equals(rawPn, ignoreCase = true) -> true
                        targetDigits.isNotBlank() && (
                            custPn == targetDigits ||
                            custDigits == targetDigits ||
                            custDigits.trimStart('0') == targetDigits.trimStart('0') ||
                            (targetDigits.length >= 5 && custDigits.endsWith(targetDigits)) ||
                            (custDigits.length >= 5 && targetDigits.endsWith(custDigits))
                        ) -> true
                        else -> false
                    }
                    val matchName = cust.namaMantri.isNotBlank() && (
                        cust.namaMantri.contains(rawPn, ignoreCase = true) ||
                        (rawPn.contains(" - ") && cust.namaMantri.contains(rawPn.substringAfter(" - ").trim(), ignoreCase = true))
                    )
                    matchPn || matchName
                }
            } else {
                filteredList = emptyList()
            }
        }

        // If KUNJUNGAN menu:
        // Normally show visit plan (keys.contains(key))
        // When kolek filter is chosen (kolek != "SEMUA"), replace visit list with debtors from kelolaan (INTRAKOMP matching loggedInPN)
        if (selectedMenu == "KUNJUNGAN") {
            val isKolekFilterActive = kolek != "SEMUA"
            if (isKolekFilterActive) {
                val kelolaanPool = rawList.filter { cust ->
                    cust.menuType == "INTRAKOMP" && matchesLoggedInPn(cust, loggedInPN)
                }
                filteredList = filterPoolByKunjunganKolek(kelolaanPool, kolek)
            } else {
                filteredList = filteredList
                    .filter { item ->
                        val key = kunjunganCustomerKey(item)
                        val rawKey = rawKunjunganCustomerKey(item)
                        keys.contains(key) || keys.contains(rawKey)
                    }
                    .distinctBy { kunjunganCustomerKey(it) }
            }
        }

        // 1. Search filter (Nama Nasabah, Nama Mantri, CIF, or Alamat)
        // Skip filtering visits table on KUNJUNGAN since the search bar is used as a popup selector to add customers
        if (search.isNotBlank() && selectedMenu != "KUNJUNGAN") {
            val q = search.trim().lowercase()
            filteredList = filteredList.filter {
                it.namaNasabah.lowercase().contains(q) || 
                it.namaMantri.lowercase().contains(q) ||
                it.cif.lowercase().contains(q) ||
                it.alamat.lowercase().contains(q)
            }
        }

        // 1b. NPD filter (specifically for KELOLAAN / INTRAKOMP menu; skip on KUNJUNGAN so checked customers aren't hidden)
        if (npd != "SEMUA" && npd.isNotBlank() && selectedMenu != "KUNJUNGAN") {
            if (npd.startsWith("MULTI:")) {
                val selectedDates = npd.substringAfter("MULTI:").split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
                filteredList = filteredList.filter { selectedDates.contains(it.npd.trim().lowercase()) }
            } else {
                val qNpd = npd.trim().lowercase()
                filteredList = filteredList.filter { it.npd.trim().lowercase() == qNpd }
            }
        }

        // 1c. Alamat explicit filter input (skip on KUNJUNGAN)
        if (alamat.isNotBlank() && selectedMenu != "KUNJUNGAN") {
            val qAlamat = alamat.trim().lowercase()
            filteredList = filteredList.filter { it.alamat.lowercase().contains(qAlamat) }
        }

        // 1d. Setor Pokok filter (Filters customer whose principal loan has decreased)
        if (setorPokok && selectedMenu != "KUNJUNGAN") {
            filteredList = filteredList.filter { cust ->
                val dailyCust = dMap[cust.noRekening]
                dailyCust != null && dailyCust.osPinjaman < cust.osPinjaman
            }
        }

        fun resolveDailyForCust(cust: com.example.data.model.CustomerEntity): com.example.data.model.CustomerEntity? {
            if (dMap.isEmpty()) return null
            val rawRek = cust.noRekening.trim()
            val cleanRek = rawRek.filter { it.isDigit() }
            val noZeroRek = cleanRek.trimStart('0')
            val formatted15 = com.example.data.network.SpreadsheetService.formatRekening15(rawRek)
            return dMap[rawRek]
                ?: (if (cleanRek.isNotBlank()) dMap[cleanRek] else null)
                ?: (if (noZeroRek.isNotBlank()) dMap[noZeroRek] else null)
                ?: (if (formatted15.isNotBlank()) dMap[formatted15] else null)
        }

        // 1e. Tusim, Tucil <100 rb, & Tunggakan <6 bln filters (skip on KUNJUNGAN)
        if (tusim && selectedMenu != "KUNJUNGAN") {
            val normalizeCifLocal = { rawCif: String ->
                var str = rawCif.trim().uppercase()
                if (str.startsWith("CIF")) str = str.substring(3).trim()
                if (str.startsWith("-")) str = str.substring(1).trim()
                str.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
            }
            val maxSaldoByNormCif = mutableMapOf<String, Double>()
            for (row in di319List) {
                val norm = normalizeCifLocal(row.cif)
                if (norm.isNotEmpty()) {
                    val prev = maxSaldoByNormCif[norm] ?: 0.0
                    if (row.saldo > prev) maxSaldoByNormCif[norm] = row.saldo
                }
            }
            filteredList = filteredList.filter { cust ->
                val dailyCust = resolveDailyForCust(cust)
                val currentTunggakan = dailyCust?.totalTunggakan ?: cust.totalTunggakan
                if (currentTunggakan <= 0.0) {
                    false
                } else {
                    val custNormCif = normalizeCifLocal(cust.cif)
                    custNormCif.isNotBlank() && (maxSaldoByNormCif[custNormCif] ?: 0.0) > 25001.0
                }
            }
        }
        if (tucil && selectedMenu != "KUNJUNGAN") {
            filteredList = filteredList.filter { cust ->
                val dailyCust = resolveDailyForCust(cust)
                val currentTunggakan = dailyCust?.totalTunggakan ?: cust.totalTunggakan
                currentTunggakan > 0.0 && currentTunggakan < 100000.0
            }
        }
        if (tunggakanKurang6Bln && selectedMenu != "KUNJUNGAN") {
            val nowDate = java.time.LocalDate.now()
            filteredList = filteredList.filter { cust ->
                val dailyCust = resolveDailyForCust(cust)
                val currentTunggakan = dailyCust?.totalTunggakan ?: cust.totalTunggakan
                val currentUmurTgk = dailyCust?.umurTgk ?: cust.umurTgk
                val currentKolek = (dailyCust?.kolek?.ifBlank { cust.kolek } ?: cust.kolek).trim().uppercase()
                val isNonLancar = currentKolek.startsWith("SML") ||
                    currentKolek.contains("DPK") ||
                    currentKolek == "2" ||
                    currentKolek == "KL" ||
                    currentKolek.contains("KURANG") ||
                    currentKolek == "D" ||
                    currentKolek.contains("DIRAGUKAN") ||
                    currentKolek == "M" ||
                    currentKolek.contains("MACET") ||
                    currentKolek == "3" ||
                    currentKolek == "4" ||
                    currentKolek == "5" ||
                    currentKolek == "NPL"
                val hasArrears = currentTunggakan > 0.0 || currentUmurTgk > 0 || isNonLancar
                if (!hasArrears) {
                    false
                } else {
                    val rawTglReal = cust.tglReal.ifBlank {
                        cust.extraColumns.split("||")
                            .firstOrNull { part ->
                                part.startsWith("Tgl Real::", ignoreCase = true) ||
                                    part.startsWith("Tgl Realisasi::", ignoreCase = true) ||
                                    part.startsWith("TGL_REAL::", ignoreCase = true)
                            }
                            ?.substringAfter("::")
                            ?.trim()
                            ?: ""
                    }
                    val elapsed = DateTenorUtils.monthsElapsedSince(rawTglReal, nowDate)
                    elapsed != null && elapsed < 6
                }
            }
        }

        // 1f. Jatuh Tempo Only filter based on active visit date and H-x (0..7)
        if (filterParams.jatuhTempoOnly && selectedMenu != "KUNJUNGAN") {
            val targetDay = getTargetNpdDay(activeDate, filterParams.jatuhTempoH)
            filteredList = filteredList.filter { cust ->
                val d = cust.npd.trim().toIntOrNull() ?: cust.tglLunas.trim().split('/', '-', '.').firstOrNull()?.toIntOrNull()
                d == targetDay
            }
        }

        // 2. Kolek filter (skip KUNJUNGAN as it was already handled with kelolaan replacement)
        if (kolek != "SEMUA" && selectedMenu != "KUNJUNGAN") {
            filteredList = when (kolek) {
                "SML" -> filteredList.filter { it.kolek == "SML1" || it.kolek == "SML2" || it.kolek == "SML3" }
                "NPL" -> filteredList.filter { it.kolek == "Kurang Lancar" || it.kolek == "Diragukan" || it.kolek == "Macet" }
                else -> filteredList.filter { it.kolek == kolek }
            }
        }

        // 2a. Kolek Update filter (skip on KUNJUNGAN)
        if (kolekUpdate != "SEMUA" && selectedMenu != "KUNJUNGAN") {
            fun parseKolekCodeAndRank(k: String): Pair<String, Int> {
                val s = k.trim().uppercase()
                return when {
                    s == "L" || s == "LANCAR" -> "L" to 1
                    s == "SML1" || s == "SML 1" || s == "SML-1" -> "SML1" to 2
                    s == "SML2" || s == "SML 2" || s == "SML-2" -> "SML2" to 3
                    s == "SML3" || s == "SML 3" || s == "SML-3" -> "SML3" to 4
                    s == "KL" || s == "KURANG LANCAR" -> "KL" to 5
                    s == "D" || s == "DIRAGUKAN" -> "D" to 6
                    s == "M" || s == "MACET" -> "M" to 7
                    else -> "" to 99
                }
            }

            filteredList = filteredList.filter { cust ->
                val rawRek = cust.noRekening.trim()
                val cr = rawRek.filter { it.isDigit() }
                val noZero = cr.trimStart('0')
                val formattedRek = com.example.data.network.SpreadsheetService.formatRekening15(cust.noRekening)
                val rawCif = cust.cif.trim()
                val cc = rawCif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }

                val dailyCust = dMap[rawRek]
                    ?: (if (cr.isNotBlank()) dMap[cr] else null)
                    ?: (if (noZero.isNotBlank()) dMap[noZero] else null)
                    ?: (if (cr.length >= 15) dMap[cr.takeLast(15)] else null)
                    ?: (if (formattedRek.isNotBlank()) dMap[formattedRek] else null)
                    ?: (if (rawCif.isNotBlank()) dMap[rawCif] else null)
                    ?: (if (cc.isNotBlank()) dMap[cc] ?: dMap["CIF-$cc"] else null)

                val hasNoDaily = dailyCust == null || dailyCust.kolek.isBlank() || dailyCust.osPinjaman <= 0.0

                val normalizedKolekUpdate = kolekUpdate.trim().uppercase()
                val custKey = if (cust.noRekening.isNotBlank()) cust.noRekening else if (cust.cif.isNotBlank()) cust.cif else cust.namaNasabah
                val tlGen = tlMap[custKey]?.trim() ?: ""
                val tlKunj = tlMap["kunjungan_$custKey"]?.trim() ?: ""

                when (normalizedKolekUpdate) {
                    "TETAP SML" -> tlGen.equals("Tetap SML", ignoreCase = true) || tlKunj.equals("Tetap SML", ignoreCase = true)
                    "BERGESER NPL" -> tlGen.equals("Bergeser NPL", ignoreCase = true) || tlKunj.equals("Bergeser NPL", ignoreCase = true)
                    "LUNAS" -> {
                        val (_, oldRank) = parseKolekCodeAndRank(cust.kolek)
                        hasNoDaily && oldRank in 1..6
                    }
                    "DH" -> {
                        val (_, oldRank) = parseKolekCodeAndRank(cust.kolek)
                        hasNoDaily && oldRank == 7
                    }
                    else -> {
                        val parts = when {
                            normalizedKolekUpdate.contains("➔") -> normalizedKolekUpdate.split("➔")
                            normalizedKolekUpdate.contains("->") -> normalizedKolekUpdate.split("->")
                            normalizedKolekUpdate.contains("-") && !normalizedKolekUpdate.startsWith("SML") -> normalizedKolekUpdate.split("-")
                            else -> null
                        }
                        if (parts != null && parts.size == 2) {
                            val reqOld = parts[0].trim()
                            val reqNew = parts[1].trim()
                            val (custOldCode, _) = if (dailyCust != null) {
                                parseKolekCodeAndRank(cust.kolek)
                            } else {
                                parseKolekCodeAndRank(cust.kolekBlnLalu.ifBlank { cust.kolek })
                            }
                            val (custNewCode, _) = if (dailyCust != null) {
                                parseKolekCodeAndRank(dailyCust.kolek)
                            } else {
                                parseKolekCodeAndRank(cust.kolek)
                            }
                            custOldCode.equals(reqOld, ignoreCase = true) && custNewCode.equals(reqNew, ignoreCase = true)
                        } else {
                            true
                        }
                    }
                }
            }
        }

        // 2a-2. Kolek Bulan Lalu filter (skip on KUNJUNGAN)
        val kolekBlnLaluFilter = filterParams.kolekBlnLalu
        if (kolekBlnLaluFilter != "SEMUA" && selectedMenu != "KUNJUNGAN") {
            val isKolekL = { k: String ->
                val s = k.trim().uppercase()
                s == "L" || s == "LANCAR"
            }
            val isKolekSml1 = { k: String ->
                val s = k.trim().uppercase()
                s == "SML1" || s == "SML 1" || s == "SML-1"
            }
            val isKolekSml2 = { k: String ->
                val s = k.trim().uppercase()
                s == "SML2" || s == "SML 2" || s == "SML-2"
            }
            val isKolekSml3 = { k: String ->
                val s = k.trim().uppercase()
                s == "SML3" || s == "SML 3" || s == "SML-3"
            }
            val isKolekKl = { k: String ->
                val s = k.trim().uppercase()
                s == "KL" || s == "KURANG LANCAR"
            }
            val isKolekD = { k: String ->
                val s = k.trim().uppercase()
                s == "D" || s == "DIRAGUKAN"
            }
            val isKolekM = { k: String ->
                val s = k.trim().uppercase()
                s == "M" || s == "MACET"
            }

            filteredList = filteredList.filter { cust ->
                val oldK = cust.kolekBlnLalu
                val newK = cust.kolek
                when (kolekBlnLaluFilter) {
                    "L ➔ SML1" -> isKolekL(oldK) && isKolekSml1(newK)
                    "SML1 ➔ SML2" -> isKolekSml1(oldK) && isKolekSml2(newK)
                    "SML2 ➔ SML3" -> isKolekSml2(oldK) && isKolekSml3(newK)
                    "SML3 ➔ KL" -> isKolekSml3(oldK) && isKolekKl(newK)
                    "KL ➔ D" -> isKolekKl(oldK) && isKolekD(newK)
                    "D ➔ M" -> isKolekD(oldK) && isKolekM(newK)
                    else -> true
                }
            }
        }

        // 2b. Segmen filter (skip on KUNJUNGAN)
        val seg = filterParams.segmen
        if (seg != "SEMUA" && selectedMenu != "KUNJUNGAN") {
            filteredList = filteredList.filter { 
                val currentSeg = if (selectedMenu == "EKSTRAKOMP" || it.menuType == "EKSTRAKOMP") mapEkstrakompSegmen(it.segmen) else it.segmen
                currentSeg.trim().uppercase() == seg.trim().uppercase()
            }
        }

        // 3. Mantri filter
        if (selectedMenu != "KELOLAAN" && selectedMenu != "KUNJUNGAN" && mantri != "SEMUA") {
            val targetClean = cleanMantriNameOnly(mantri)
            filteredList = filteredList.filter { item ->
                val itemClean = cleanMantriNameOnly(item.namaMantri)
                if (targetClean == "Blank PN") {
                    item.namaMantri.isBlank() ||
                    item.namaMantri.equals("Blank PN", ignoreCase = true) ||
                    item.namaMantri.equals("TIDAK TERIDENTIFIKASI", ignoreCase = true) ||
                    item.namaMantri.equals("TANPA NAMA", ignoreCase = true) ||
                    itemClean == "Blank PN"
                } else {
                    itemClean.equals(targetClean, ignoreCase = true) ||
                    item.namaMantri.equals(mantri, ignoreCase = true)
                }
            }
        }

        // 4. Bulan Lunas filter
        if (bulan != "SEMUA") {
            filteredList = if (selectedMenu == "KUNJUNGAN") {
                filteredList
            } else if (selectedMenu == "EKSTRAKOMP") {
                filteredList.filter {
                    val tglPh = it.extraColumns.split("||")
                        .firstOrNull { part -> part.startsWith("Tgl PH::") }
                        ?.substringAfter("Tgl PH::") ?: ""
                    extractYearFromDate(tglPh) == bulan
                }
            } else {
                filteredList.filter {
                    extractMonthFromDate(it.tglLunas) == bulan
                }
            }
        }

        // 5b. Desa filter (KUNJUNGAN uses filterTahunLunas as its Desa dropdown)
        val desa = filterParams.desa
        if (desa != "SEMUA" && desa.isNotBlank() && selectedMenu != "KUNJUNGAN") {
            filteredList = filteredList.filter { item ->
                val itemDesa = item.extraColumns.split("||")
                    .firstOrNull { it.startsWith("Desa::") }
                    ?.substringAfter("Desa::")?.trim()?.uppercase() ?: ""
                itemDesa == desa.uppercase()
            }
        }

        // 6. OS Percentage filter (<25%, <50%, <75%)
        if (osVal != "SEMUA" && selectedMenu != "KUNJUNGAN") {
            filteredList = if (selectedMenu == "EKSTRAKOMP") {
                filteredList.filter {
                    val sum = it.osPinjaman + it.pinalty
                    when (osVal) {
                        "< 1 Juta" -> sum < 1_000_000.0
                        "< 5 Juta (1-5 jt)" -> sum >= 1_000_000.0 && sum <= 5_000_000.0
                        "< 10 Juta (>5-10 jt)" -> sum > 5_000_000.0 && sum <= 10_000_000.0
                        "< 25 Juta (>10-25 jt)" -> sum > 10_000_000.0 && sum <= 25_000_000.0
                        "< 50 Juta (>25-50 Jt)" -> sum > 25_000_000.0 && sum <= 50_000_000.0
                        "< 100 Juta (>50-100 jt)" -> sum > 50_000_000.0 && sum <= 100_000_000.0
                        "> 100 Juta" -> sum > 100_000_000.0
                        else -> true
                    }
                }
            } else {
                filteredList.filter {
                    val ratio = if (it.plafond > 0.0) (it.osPinjaman / it.plafond) else 0.0
                    when (osVal) {
                        "<25%" -> ratio < 0.25
                        "<50%" -> ratio < 0.50
                        "<75%" -> ratio < 0.75
                        else -> true
                    }
                }
            }
        }

        // 7. Plafond Range filter (s.d 25 Juta, >25 - 50 Juta, >50 - 100 Juta, >100 Juta)
        if (plVal != "SEMUA" && selectedMenu != "KUNJUNGAN") {
            filteredList = filteredList.filter {
                val amt = it.plafond
                when (plVal) {
                    "s.d 25 Juta" -> amt <= 25_000_000.0
                    ">25 - 50 Juta" -> amt > 25_000_000.0 && amt <= 50_000_000.0
                    ">50 - 100 Juta" -> amt > 50_000_000.0 && amt <= 100_000_000.0
                    ">100 Juta" -> amt > 100_000_000.0
                    else -> true
                }
            }
        }

        // 8. Tenor Range filter (<6 Bulan, <12 Bulan, > 12 Bulan, 1/2 Jalan)
        if (tnVal != "SEMUA" && selectedMenu != "KUNJUNGAN") {
            val now = java.time.LocalDate.now()
            filteredList = filteredList.filter { cust ->
                val elapsed = DateTenorUtils.monthsElapsedSince(cust.tglReal, now)
                val totalTenor = DateTenorUtils.effectiveTenor(cust.tenor, cust.tglReal, cust.tglLunas)
                val remainingFromLunas = DateTenorUtils.monthsRemainingUntil(cust.tglLunas, now)
                val remaining = remainingFromLunas ?: if (elapsed != null && totalTenor != null) {
                    (totalTenor - elapsed).coerceAtLeast(0)
                } else {
                    null
                }
                when (tnVal) {
                    "<6 Bulan" -> remaining != null && remaining < 6
                    "<12 Bulan" -> remaining != null && remaining < 12
                    "> 12 Bulan" -> elapsed != null && elapsed > 12
                    "1/2 Jalan" -> {
                        val halfTenorReached = elapsed != null && totalTenor != null && totalTenor > 0 && elapsed >= (totalTenor * 0.5f)
                        val halfOsReached = cust.plafond > 0.0 && cust.osPinjaman <= (cust.plafond * 0.5)
                        halfTenorReached || halfOsReached
                    }
                    else -> true
                }
            }
        }

        filteredList
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dynamic list of unique Years strictly reflecting the active filtered dataset's tglLunas
    val availableYears: StateFlow<List<String>> = combine(
        customersFilteredBeforeTahun,
        selectedMenu
    ) { customers, menu ->
        if (menu == "KUNJUNGAN" || menu == "EKSTRAKOMP") {
            listOf("SEMUA")
        } else {
            val years = customers.mapNotNull {
                extractYearFromDate(it.tglLunas)
            }.distinct().sorted()
            listWithAll(years)
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("SEMUA"))

    // Filtered, searched, and sorted customers list
    val customersList: StateFlow<List<CustomerEntity>> = combine(
        customersFilteredBeforeTahun,
        filterTahunLunas,
        selectedMenu,
        combine(sortColumn, sortDirection) { col, dir -> col to dir },
        lw325DailyCustomers
    ) { baseList, tahun, selectedMenu, sortParams, lw325DailyList ->
        val (sortCol, sortDir) = sortParams
        var filteredList = baseList

        if (selectedMenu == "EKSTRAKOMP" && lw325DailyList.isNotEmpty()) {
            val lw325Map = HashMap<String, Double>(lw325DailyList.size * 6)
            for (d in lw325DailyList) {
                val dailyVal = d.osPinjaman + d.pinalty
                val rawRek = d.noRekening.trim()
                if (rawRek.isNotBlank()) {
                    lw325Map[rawRek] = dailyVal
                    val fmt15 = SpreadsheetService.formatRekening15(rawRek)
                    if (fmt15.isNotBlank()) lw325Map[fmt15] = dailyVal
                    val cleanRek = rawRek.filter { it.isDigit() }
                    if (cleanRek.isNotBlank()) {
                        lw325Map[cleanRek] = dailyVal
                        val noZero = cleanRek.trimStart('0')
                        if (noZero.isNotBlank()) lw325Map[noZero] = dailyVal
                        if (cleanRek.length >= 15) lw325Map[cleanRek.takeLast(15)] = dailyVal
                    }
                }
                val rawCif = d.cif.trim()
                if (rawCif.isNotBlank() && !rawCif.equals("CIF-382910", ignoreCase = true)) {
                    lw325Map[rawCif] = dailyVal
                    lw325Map["CIF-$rawCif"] = dailyVal
                    val cleanCif = rawCif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                    if (cleanCif.isNotBlank()) lw325Map[cleanCif] = dailyVal
                }
                if (d.namaNasabah.isNotBlank()) {
                    val normName = d.namaNasabah.trim().lowercase().replace(Regex("\\s+"), " ")
                    lw325Map["NAME_${d.namaNasabah.trim().lowercase()}"] = dailyVal
                    lw325Map["NAME_$normName"] = dailyVal
                }
            }
            filteredList = filteredList.map { cust ->
                val rawRek = cust.noRekening.trim()
                val cleanRek = rawRek.filter { it.isDigit() }
                val fmt15 = SpreadsheetService.formatRekening15(rawRek)
                val rawCif = cust.cif.trim()
                val hasRealCif = rawCif.isNotBlank() && !rawCif.equals("CIF-382910", ignoreCase = true)
                val cleanCif = rawCif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                val byRek = lw325Map[rawRek]
                    ?: (if (fmt15.isNotBlank()) lw325Map[fmt15] else null)
                    ?: (if (cleanRek.isNotBlank()) lw325Map[cleanRek] ?: lw325Map[cleanRek.trimStart('0')] else null)
                    ?: (if (cleanRek.length >= 15) lw325Map[cleanRek.takeLast(15)] else null)
                val byCif = if (byRek == null && hasRealCif) {
                    lw325Map[rawCif] ?: lw325Map["CIF-$rawCif"] ?: (if (cleanCif.isNotBlank()) lw325Map[cleanCif] else null)
                } else null
                val byName = if (byRek == null && byCif == null && cust.namaNasabah.isNotBlank()) {
                    val normName = cust.namaNasabah.trim().lowercase().replace(Regex("\\s+"), " ")
                    lw325Map["NAME_${cust.namaNasabah.trim().lowercase()}"] ?: lw325Map["NAME_$normName"]
                } else null

                val resolvedUpdatePokok = (byRek ?: byCif ?: byName) ?: 0.0
                val resolvedSetorPokok = ((cust.osPinjaman + cust.pinalty) - resolvedUpdatePokok).coerceAtLeast(0.0)
                if (cust.updatePokok != resolvedUpdatePokok || cust.setorPokok != resolvedSetorPokok) {
                    cust.copy(updatePokok = resolvedUpdatePokok, setorPokok = resolvedSetorPokok)
                } else {
                    cust
                }
            }
        }

        // 5. Tahun Lunas filter
        if (tahun != "SEMUA") {
            filteredList = if (selectedMenu == "KUNJUNGAN") {
                filteredList.filter { item ->
                    val itemDesa = item.desa.trim().uppercase().ifBlank {
                        item.extraColumns.split("||")
                            .firstOrNull { it.startsWith("Desa::") }
                            ?.substringAfter("Desa::")?.trim()?.uppercase() ?: ""
                    }
                    itemDesa == tahun.uppercase()
                }
            } else if (selectedMenu == "EKSTRAKOMP") {
                filteredList.filter {
                    extractYearFromDate(it.tglReal) == tahun
                }
            } else {
                filteredList.filter {
                    extractYearFromDate(it.tglLunas) == tahun
                }
            }
        }

        // 9. Sort Columns
        filteredList = when (sortCol) {
            SortColumn.NAMA_NASABAH -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.namaNasabah }
                else filteredList.sortedByDescending { it.namaNasabah }
            }
            SortColumn.PLAFOND -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.plafond }
                else filteredList.sortedByDescending { it.plafond }
            }
            SortColumn.OS_PINJAMAN -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.osPinjaman }
                else filteredList.sortedByDescending { it.osPinjaman }
            }
            SortColumn.UPDATE_POKOK -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.updatePokok }
                else filteredList.sortedByDescending { it.updatePokok }
            }
            SortColumn.SETOR_POKOK -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.setorPokok }
                else filteredList.sortedByDescending { it.setorPokok }
            }
            SortColumn.SEGMEN -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.segmen }
                else filteredList.sortedByDescending { it.segmen }
            }
            SortColumn.KOLEK -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.kolek }
                else filteredList.sortedByDescending { it.kolek }
            }
            SortColumn.UMUR_TGK -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.umurTgk }
                else filteredList.sortedByDescending { it.umurTgk }
            }
            SortColumn.KOL_BY_LW -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.kolByLw }
                else filteredList.sortedByDescending { it.kolByLw }
            }
            SortColumn.NAMA_MANTRI -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.namaMantri }
                else filteredList.sortedByDescending { it.namaMantri }
            }
            SortColumn.NPD -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.npd.toIntOrNull() ?: Int.MAX_VALUE }
                else filteredList.sortedByDescending { it.npd.toIntOrNull() ?: Int.MIN_VALUE }
            }
            SortColumn.ALAMAT -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.alamat }
                else filteredList.sortedByDescending { it.alamat }
            }
            SortColumn.DESA -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.desa.uppercase() }
                else filteredList.sortedByDescending { it.desa.uppercase() }
            }
            SortColumn.ALIH_TAGIH -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.pinalty }
                else filteredList.sortedByDescending { it.pinalty }
            }
            SortColumn.SISA_BUNGA -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.tunggakanBunga }
                else filteredList.sortedByDescending { it.tunggakanBunga }
            }
            SortColumn.TOTAL_DH -> {
                if (sortDir == SortDirection.ASC) filteredList.sortedBy { it.totalTunggakan }
                else filteredList.sortedByDescending { it.totalTunggakan }
            }
        }

        filteredList
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getTargetNpdDay(activeDateStr: String, hOffset: Int): Int {
        val cal = java.util.Calendar.getInstance()
        try {
            val parts = activeDateStr.split("/")
            if (parts.size >= 3) {
                val d = parts[0].toInt()
                val m = parts[1].toInt() - 1
                val y = parts[2].toInt()
                cal.set(y, m, d)
            }
        } catch (e: Exception) {}
        cal.add(java.util.Calendar.DAY_OF_MONTH, hOffset)
        return cal.get(java.util.Calendar.DAY_OF_MONTH)
    }

    val dueHCounts: StateFlow<Map<Int, Int>> = combine(
        combine(selectedMenu, intraCustomersState, ekstraCustomersState) { menu, intra, ekstra ->
            when (menu) {
                "KUNJUNGAN" -> intra + ekstra
                "EKSTRAKOMP" -> ekstra
                "KELOLAAN", "INTRAKOMP" -> intra
                else -> emptyList()
            }
        },
        filtersFlow,
        combine(loggedInPN, selectedMenu, kunjunganKeys, activeVisitDateStr, batchFilterSwitching) { pn, menu, keys, date, switching ->
            CustomerListMetadata(pn, menu, keys, date) to switching
        }.filter { !it.second }.map { it.first }
    ) { rawList, filterParams, details ->
        val activeDate = details.activeVisitDate
        val selectedMenu = details.selectedMenu
        val loggedInPN = details.loggedInPN
        val keys = details.kunjunganKeys

        var baseList = if (selectedMenu == "KELOLAAN" && loggedInPN.isNotBlank()) {
            val targetDigits = Regex("""\d{4,9}""").find(loggedInPN.trim())?.value ?: ""
            rawList.filter { item ->
                val custPn = item.pnMantri.trim()
                val custDigits = custPn.filter { it.isDigit() }
                when {
                    custPn.isBlank() && targetDigits.isBlank() -> false
                    custPn.equals(loggedInPN, ignoreCase = true) -> true
                    targetDigits.isNotBlank() && (
                        custPn == targetDigits ||
                        custDigits == targetDigits ||
                        custDigits.trimStart('0') == targetDigits.trimStart('0') ||
                        (targetDigits.length >= 5 && custDigits.endsWith(targetDigits)) ||
                        (custDigits.length >= 5 && targetDigits.endsWith(custDigits))
                    ) -> true
                    else -> item.namaMantri.contains(loggedInPN, ignoreCase = true)
                }
            }
        } else if (selectedMenu == "KUNJUNGAN") {
            val isKolekFilterActive = filterParams.kolek != "SEMUA"
            if (isKolekFilterActive) {
                val kelolaanPool = rawList.filter { cust ->
                    cust.menuType == "INTRAKOMP" && matchesLoggedInPn(cust, loggedInPN)
                }
                filterPoolByKunjunganKolek(kelolaanPool, filterParams.kolek)
            } else {
                rawList.filter { item ->
                    val key = kunjunganCustomerKey(item)
                    val rawKey = rawKunjunganCustomerKey(item)
                    keys.contains(key) || keys.contains(rawKey)
                }.distinctBy { kunjunganCustomerKey(it) }
            }
        } else {
            rawList
        }

        if (filterParams.search.isNotBlank() && selectedMenu != "KUNJUNGAN") {
            val q = filterParams.search.trim().lowercase()
            baseList = baseList.filter {
                it.namaNasabah.lowercase().contains(q) ||
                it.namaMantri.lowercase().contains(q) ||
                it.cif.lowercase().contains(q) ||
                it.alamat.lowercase().contains(q) ||
                it.noRekening.lowercase().contains(q)
            }
        }

        if (selectedMenu != "KELOLAAN" && selectedMenu != "KUNJUNGAN" && filterParams.mantri != "SEMUA") {
            val targetClean = cleanMantriNameOnly(filterParams.mantri)
            baseList = baseList.filter { item ->
                val itemClean = cleanMantriNameOnly(item.namaMantri)
                if (targetClean == "Blank PN") {
                    item.namaMantri.isBlank() ||
                    item.namaMantri.equals("TANPA NAMA", ignoreCase = true) ||
                    item.namaMantri.equals("BLANK PN", ignoreCase = true) ||
                    item.pnMantri.isBlank() ||
                    itemClean == "Blank PN"
                } else {
                    itemClean.equals(targetClean, ignoreCase = true)
                }
            }
        }

        (0..7).associateWith { h ->
            val targetDay = getTargetNpdDay(activeDate, h)
            baseList.count { cust ->
                val d = cust.npd.trim().toIntOrNull() ?: cust.tglLunas.trim().split('/', '-', '.').firstOrNull()?.toIntOrNull()
                d == targetDay
            }
        }
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), (0..7).associateWith { 0 })

    val dueTodayCount: StateFlow<Int> = dueHCounts.map { it[0] ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Summary statistics block
    val summaryStats = customersList.combine(selectedMenu) { list, _ ->
        val count = list.size
        val totalPlafond = list.sumOf { it.plafond }
        val totalOs = list.sumOf { it.osPinjaman }
        
        val isKl = { k: String -> val c = k.trim().uppercase(); c == "KL" || c == "KURANG LANCAR" || c.contains("KURANG") || c == "3" }
        val isD = { k: String -> val c = k.trim().uppercase(); c == "DIRAGUKAN" || c == "D" || c.contains("DIRAGUKAN") || c == "4" }
        val isM = { k: String -> val c = k.trim().uppercase(); c == "MACET" || c == "M" || c.contains("MACET") || c == "5" }
        val klCount = list.count { isKl(it.kolek) }
        val dCount = list.count { isD(it.kolek) }
        val mCount = list.count { isM(it.kolek) }
        val nplCount = klCount + dCount + mCount
        
        val isLancar = { k: String -> val c = k.trim().uppercase(); c == "LANCAR" || c == "L" || c == "1" || (c.contains("LANCAR") && !c.contains("KURANG")) }
        val lancarCount = list.count { isLancar(it.kolek) }
        val sml1Count = list.count { val c = it.kolek.trim().uppercase(); c == "SML1" || c == "SML 1" || c == "SML-1" }
        val sml2Count = list.count { val c = it.kolek.trim().uppercase(); c == "SML2" || c == "SML 2" || c == "SML-2" }
        val sml3Count = list.count { val c = it.kolek.trim().uppercase(); c == "SML3" || c == "SML 3" || c == "SML-3" }
        val smlTotalCount = sml1Count + sml2Count + sml3Count

        val osLancar = list.filter { isLancar(it.kolek) }.sumOf { it.osPinjaman }
        val osSml1 = list.filter { val c = it.kolek.trim().uppercase(); c == "SML1" || c == "SML 1" || c == "SML-1" }.sumOf { it.osPinjaman }
        val osSml2 = list.filter { val c = it.kolek.trim().uppercase(); c == "SML2" || c == "SML 2" || c == "SML-2" }.sumOf { it.osPinjaman }
        val osSml3 = list.filter { val c = it.kolek.trim().uppercase(); c == "SML3" || c == "SML 3" || c == "SML-3" }.sumOf { it.osPinjaman }
        val osSmlTotal = osSml1 + osSml2 + osSml3

        val osKl = list.filter { isKl(it.kolek) }.sumOf { it.osPinjaman }
        val osD = list.filter { isD(it.kolek) }.sumOf { it.osPinjaman }
        val osM = list.filter { isM(it.kolek) }.sumOf { it.osPinjaman }
        val osNplTotal = osKl + osD + osM

        // Segment grouping across all active customers
        val segmentGroups = list.groupBy { it.segmen.trim().uppercase().ifBlank { "LAINNYA" } }
            .map { (name, group) ->
                name to (group.sumOf { it.osPinjaman } to group.size)
            }
            .sortedByDescending { it.second.first }

        val seg1Name = segmentGroups.getOrNull(0)?.first ?: "KUPEDES"
        val seg1Os = segmentGroups.getOrNull(0)?.second?.first ?: 0.0
        val seg1Count = segmentGroups.getOrNull(0)?.second?.second ?: 0
        
        val seg2Name = segmentGroups.getOrNull(1)?.first ?: "KUR"
        val seg2Os = segmentGroups.getOrNull(1)?.second?.first ?: 0.0
        val seg2Count = segmentGroups.getOrNull(1)?.second?.second ?: 0

        val seg3Name = segmentGroups.getOrNull(2)?.first ?: "BRIGUNA"
        val seg3Os = segmentGroups.getOrNull(2)?.second?.first ?: 0.0
        val seg3Count = segmentGroups.getOrNull(2)?.second?.second ?: 0

        val allSegmentsList = list.groupBy { it.segmen.trim().uppercase().ifBlank { "LAINNYA" } }
            .map { (name, group) ->
                Triple(name, group.sumOf { it.osPinjaman }, group.size)
            }
            .sortedByDescending { it.second }

        Summary(
            totalCount = count,
            totalPlafond = totalPlafond,
            totalOs = totalOs,
            nplCount = nplCount,
            lancarCount = lancarCount,
            sml1Count = sml1Count,
            sml2Count = sml2Count,
            sml3Count = sml3Count,
            osLancar = osLancar,
            osSmlTotal = osSmlTotal,
            smlTotalCount = smlTotalCount,
            osSml1 = osSml1,
            osSml2 = osSml2,
            osSml3 = osSml3,
            osNplTotal = osNplTotal,
            osKl = osKl,
            klCount = klCount,
            osD = osD,
            dCount = dCount,
            osM = osM,
            mCount = mCount,
            seg1Name = seg1Name,
            seg1Os = seg1Os,
            seg1Count = seg1Count,
            seg2Name = seg2Name,
            seg2Os = seg2Os,
            seg2Count = seg2Count,
            seg3Name = seg3Name,
            seg3Os = seg3Os,
            seg3Count = seg3Count,
            allSegments = allSegmentsList
        )
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Summary(0, 0.0, 0.0, 0, 0, 0, 0, 0))

    // Helper flow that aggregates both types of database customers
    val allCustomersList: StateFlow<List<CustomerEntity>> = combine(
        intraCustomersState,
        ekstraCustomersState
    ) { intra, ekstra ->
        intra + ekstra
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val simpananSortColumn = MutableStateFlow<String>(
        sharedPrefs.getString("last_simpanan_sort_column", "NONE") ?: "NONE"
    )
    val simpananSortDirection = MutableStateFlow<SortDirection>(
        try {
            val saved = sharedPrefs.getString("last_simpanan_sort_direction", null)
            if (saved != null) SortDirection.valueOf(saved) else SortDirection.ASC
        } catch (e: Exception) {
            SortDirection.ASC
        }
    )

    fun toggleSimpananSort(column: String) {
        if (simpananSortColumn.value == column) {
            simpananSortDirection.value = if (simpananSortDirection.value == SortDirection.ASC) {
                SortDirection.DESC
            } else {
                SortDirection.ASC
            }
        } else {
            simpananSortColumn.value = column
            simpananSortDirection.value = SortDirection.DESC
        }
        sharedPrefs.edit()
            .putString("last_simpanan_sort_column", simpananSortColumn.value)
            .putString("last_simpanan_sort_direction", simpananSortDirection.value.name)
            .apply()
    }

    // Simpanan tab data flow
    val simpananList: StateFlow<List<SimpananRow>> = combine(
        di319Rows,
        allCustomersList,
        searchQuery,
        simpananSortColumn,
        simpananSortDirection
    ) { di319List, allCustomers, search, sortCol, sortDir ->
        // Helper to normalize a CIF to unique matchable key
        val getNormalizedCif = { raw: String ->
            var str = raw.trim().uppercase()
            if (str.startsWith("CIF")) {
                str = str.substring(3).trim()
            }
            if (str.startsWith("-")) {
                str = str.substring(1).trim()
            }
            str = str.filter { it.isLetterOrDigit() }
            str = str.dropWhile { it == '0' }
            str
        }

        // Map all customers in LW321 (INTRAKOMP) and LW325 (EKSTRAKOMP) to their normalized keys separately
        val intraCustomers = allCustomers.filter { it.menuType == "INTRAKOMP" }
        val ekstraCustomers = allCustomers.filter { it.menuType == "EKSTRAKOMP" }

        val intraCifsSet = intraCustomers.map { getNormalizedCif(it.cif) }.filter { it.isNotEmpty() }.toSet()
        val ekstraCifsSet = ekstraCustomers.map { getNormalizedCif(it.cif) }.filter { it.isNotEmpty() }.toSet()

        val rows = di319List.map { item ->
            val itemNorm = getNormalizedCif(item.cif)
            
            // Perform robust lookup:
            // 1. Check if the CIF from the savings row exists in the LW321 INTRAKOMP customer database
            var hasLoan = itemNorm.isNotEmpty() && itemNorm in intraCifsSet
            
            // 2. If not matched (does not display "1"), search for matched CIF in LW325 Akhir Bulan (EKSTRAKOMP)
            if (!hasLoan) {
                hasLoan = itemNorm.isNotEmpty() && itemNorm in ekstraCifsSet
            }
            
            val kode1 = if (hasLoan) "1" else ""

            SimpananRow(
                cif = item.cif,
                namaNasabah = item.namaNasabah,
                noTabungan = item.noRekening,
                balance = item.saldo,
                pinjaman = 0.0,
                kode1 = kode1,
                shortBalance = "",
                shortCif = "",
                shortNama = "",
                shortNoTabungan = "",
                kode2 = "",
                rumus1 = "",
                rumus2 = 0.0,
                rumus3 = "",
                rumus4 = ""
            )
        }
        
        val filtered = if (search.isNotBlank()) {
            val terms = search.trim().lowercase().split("\\s+".toRegex())
            rows.filter { row ->
                terms.all { term ->
                    row.cif.lowercase().contains(term) ||
                    row.namaNasabah.lowercase().contains(term) ||
                    row.noTabungan.lowercase().contains(term)
                }
            }
        } else {
            rows
        }

        if (sortCol != "NONE") {
            when (sortCol) {
                "SALDO" -> {
                    if (sortDir == SortDirection.ASC) filtered.sortedBy { it.balance }
                    else filtered.sortedByDescending { it.balance }
                }
                "KODE1" -> {
                    if (sortDir == SortDirection.ASC) filtered.sortedBy { it.kode1 }
                    else filtered.sortedByDescending { it.kode1 }
                }
                else -> filtered
            }
        } else {
            filtered
        }
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Set default URLs if empty before triggering data refresh/load
        if (url1.value.isBlank() || url1.value.contains("1aGEOYQv1bLzzlYVd")) {
            saveLink("url_1", "https://docs.google.com/spreadsheets/d/1Uil_mrHwe-Yz7e1cHBthZNrkl99AyLsu/edit?usp=drive_link&ouid=112982864281396524406&rtpof=true&sd=true")
        }
        if (url2.value.isBlank()) {
            saveLink("url_2", "https://docs.google.com/spreadsheets/d/19xhMkUKSMTGshsZlXbO1v5vhHZrpBQxr/edit?usp=drive_link&ouid=112982864281396524406&rtpof=true&sd=true")
        }
        if (url3.value.isBlank()) {
            saveLink("url_3", "https://docs.google.com/spreadsheets/d/127cIESu-HL0pVbb7jCJ10wP5FLS_idg0/edit?usp=drive_link&ouid=112982864281396524406&rtpof=true&sd=true")
        }
        if (eUrl1.value.isBlank() && urlLw325.value.isBlank()) {
            saveLink("e_url_1", "https://docs.google.com/spreadsheets/d/1y8pz6qoZO2EJ3hMlwZwkjss8DZ0E2p6Q/edit?usp=drive_link&ouid=112982864281396524406&rtpof=true&sd=true")
        }

        // Set requested database links
        if (url4.value.isBlank()) {
            saveLink("url_4", "https://docs.google.com/spreadsheets/d/1NTDVayg_hXbx_qdd1aSm0Q7SY6o_o1NY/edit?usp=drive_link&ouid=112982864281396524406&rtpof=true&sd=true")
        }
        if (eUrl2.value.isBlank()) {
            saveLink("e_url_2", "https://docs.google.com/spreadsheets/d/1SWTIr_S9fAI7UKHsw26KovJnXXZzxEAE/edit?usp=drive_link&ouid=112982864281396524406&rtpof=true&sd=true")
        }
        if (di319Url.value.isBlank()) {
            saveLink("di319_url", "https://docs.google.com/spreadsheets/d/1MjEhFYv6SZc-8lY0q5ODNiSqmwtzZD3b/edit?usp=drive_link&ouid=112982864281396524406&rtpof=true&sd=true")
        }
        if (collectionReportUrl.value.isBlank()) {
            saveLink("collection_report_url", DEFAULT_COLLECTION_REPORT_URL)
        }
        if (masterLinkUrl.value.isBlank()) {
            saveMasterLinkUrl(DEFAULT_MASTER_LINK_URL)
        }

        loadTindakLanjutMap()
        loadLocalCachedData()
        viewModelScope.launch {
            repository.getDi319Flow().collect { cachedRows ->
                if (cachedRows.isNotEmpty()) {
                    di319Rows.value = cachedRows
                }
            }
        }
        viewModelScope.launch {
            var startedOfflineOrLostNetwork = !repository.isNetworkAvailable(getApplication())
            isNetworkConnected.collect { connected ->
                if (isOfflineModeEnabled.value) return@collect
                if (!connected) {
                    startedOfflineOrLostNetwork = true
                    isShowingCachedOfflineData.value = true
                } else {
                    if (startedOfflineOrLostNetwork) {
                        startedOfflineOrLostNetwork = false
                        val totalCustomers = repository.getTotalCustomersCount()
                        if (totalCustomers == 0) {
                            refreshSpreadsheetData(force = false)
                        } else {
                            isShowingCachedOfflineData.value = false
                            if (errorMessage.value?.contains("Koneksi", ignoreCase = true) == true) {
                                errorMessage.value = null
                            }
                            if (dashboardMonthlySummary.value.isEmpty()) {
                                loadAllMonthlyChartData()
                            }
                        }
                    } else {
                        isShowingCachedOfflineData.value = false
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            loadLocalCacheJob?.join()
            val totalCustomers = repository.getTotalCustomersCount()
            val networkOk = repository.isNetworkAvailable(getApplication())
            if (totalCustomers == 0) {
                if (networkOk) {
                    refreshSpreadsheetData(force = true)
                } else {
                    isShowingCachedOfflineData.value = true
                    errorMessage.value = "Tidak ada koneksi internet dan belum ada data tersimpan."
                }
            } else if (!networkOk && !isOfflineModeEnabled.value) {
                isShowingCachedOfflineData.value = true
            } else if (networkOk && !isOfflineModeEnabled.value) {
                // Background refresh 12-month chart & all 24-month LW321 All links once per app session
                loadAllMonthlyChartData(forceRefresh = false)
                ensureMonthlyKolekHistoryLoaded(forceRefresh = false)
                val targetCollUrl = collectionReportUrl.value.ifBlank { null }
                if (targetCollUrl != null) {
                    try {
                        repository.fetchCollectionReportFlow(targetCollUrl, null).collect { resource ->
                            if (resource is SheetsSyncResource.Success && resource.data.isNotEmpty()) {
                                collectionReportRows.value = resource.data
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(activeVisitDateStr, kunjunganKeys) { date, keys -> date to keys }
                .collect { (date, keys) ->
                    if (!isPastDate(date) && keys.isNotEmpty()) {
                        val history = (sharedPrefs.getStringSet("kunjungan_history_$date", emptySet()) ?: emptySet()).toMutableSet()
                        if (history.addAll(keys)) {
                            sharedPrefs.edit().putStringSet("kunjungan_history_$date", history).apply()
                        }
                    }
                }
        }
        viewModelScope.launch {
            combine(filterBulanLunas, selectedMenu, repository.getCustomersFlow("INTRAKOMP")) { date, menu, intra ->
                Triple(date, menu, intra)
            }.collect { (date, menu, intra) ->
                if (menu == "KUNJUNGAN" && date != "SEMUA" && date.isNotBlank() && intra.isNotEmpty()) {
                    generateKunjunganIfEmpty(date)
                }
            }
        }
        viewModelScope.launch {
            combine(filtersFlow, selectedMenu) { filters, menu -> filters to menu }
                .collect { (filters, menu) ->
                    if (!isSwitchingMenu) {
                        menuFilterCache[menu] = filters
                        saveMenuFiltersToPrefs(menu, filters)
                    }
                }
        }

        viewModelScope.launch {
            filterMantri.collect { m ->
                if (!isSwitchingMenu) {
                    val menu = selectedMenu.value
                    val cur = menuFilterCache[menu] ?: loadMenuFiltersFromPrefs(menu)
                    if (cur.mantri != m) {
                        val updated = cur.copy(mantri = m)
                        menuFilterCache[menu] = updated
                        saveMenuFiltersToPrefs(menu, updated)
                    }
                }
            }
        }
        viewModelScope.launch {
            filterKolekUpdate.collect { ku ->
                if (ku != "SEMUA" && dailyDataMap.value.isEmpty()) {
                    loadDailyDataForFilter(forceRefresh = false)
                }
            }
        }
        viewModelScope.launch {
            combine(availableYears, customersFilteredBeforeTahun, selectedMenu) { years, customers, menu ->
                Triple(years, customers, menu)
            }.collect { (years, customers, menu) ->
                val curTahun = filterTahunLunas.value
                if ((menu == "INTRAKOMP" || menu == "KELOLAAN") &&
                    customers.isNotEmpty() &&
                    curTahun != "SEMUA" &&
                    curTahun !in years
                ) {
                    filterTahunLunas.value = "SEMUA"
                }
            }
        }
        viewModelScope.launch {
            AppUpdateInstallReceiver.events.collect { event ->
                when (event) {
                    is PackageInstallEvent.PromptLaunched -> {
                        showUpdateDialog.value = false
                        val current = appUpdateState.value
                        if (current is AppUpdateState.Installing) {
                            appUpdateState.value = AppUpdateState.ReadyToInstall(current.release, current.apkFile)
                        }
                    }
                    is PackageInstallEvent.Succeeded -> {
                        val currentVer = AppUpdateManager.getCurrentVersionName(getApplication())
                        appUpdateState.value = AppUpdateState.UpToDate(currentVer)
                        showUpdateDialog.value = false
                    }
                    is PackageInstallEvent.Failed -> {
                        appUpdateState.value = AppUpdateState.Error(event.message)
                        showUpdateDialog.value = true
                    }
                }
            }
        }
        if (githubUpdateRepo.value.isBlank()) {
            saveGithubUpdateRepo("https://github.com/mynoize01/Monber.git")
        }
        checkForUpdatesOnAppStart()
    }

    fun loadDailyDataForFilter(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!forceRefresh && dailyDataMap.value.isNotEmpty()) {
                    return@launch
                }
                val cachedDaily = repository.getCachedPeriodCustomers("PERIOD_DAILY")
                if (cachedDaily.isNotEmpty()) {
                    if (dailyCustomers.value.isEmpty()) {
                        dailyCustomers.value = cachedDaily
                    }
                    if (dailyDataMap.value.isEmpty()) {
                        dailyDataMap.value = buildLookupMapFromEntities(cachedDaily)
                    }
                    if (!forceRefresh) {
                        return@launch
                    }
                }
                if (!forceRefresh) return@launch

                val isOffline = isOfflineModeEnabled.value
                val content = if (isOffline) getOfflineFileContent("url_3") else null
                val url = if (!isOffline) url3.value else null
                val canFetch = !content.isNullOrBlank() || (!url.isNullOrBlank() && repository.isNetworkAvailable(getApplication()))
                if (canFetch) {
                    val map = repository.getDailyInfo(url, content)
                    if (map.isNotEmpty()) {
                        dailyDataMap.value = map
                        val unique = getDistinctCustomers(map)
                        if (unique.isNotEmpty()) {
                            dailyCustomers.value = unique
                            repository.savePeriodCustomers("PERIOD_DAILY", unique)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun selectMenu(menu: String) {
        val oldMenu = selectedMenu.value
        if (oldMenu == menu) return

        // Save old menu's filters
        val currentFilters = FilterParams(
            search = searchQuery.value,
            kolek = filterKolek.value,
            mantri = filterMantri.value,
            bulan = filterBulanLunas.value,
            tahun = filterTahunLunas.value,
            osVal = filterOS.value,
            plVal = filterPlafondRange.value,
            tnVal = filterTenorRange.value,
            segmen = filterSegmen.value,
            kolekUpdate = filterKolekUpdate.value,
            kolekBlnLalu = filterKolekBlnLalu.value,
            npd = filterNpd.value,
            alamat = filterAlamat.value,
            setorPokok = filterSetorPokok.value,
            tusim = filterTusim.value,
            tucil = filterTucil.value,
            tunggakanKurang6Bln = filterTunggakanKurang6Bln.value,
            jatuhTempoOnly = filterJatuhTempoOnly.value,
            jatuhTempoH = selectedJatuhTempoH.value,
            desa = filterDesa.value
        )
        menuFilterCache[oldMenu] = currentFilters
        saveMenuFiltersToPrefs(oldMenu, currentFilters)

        isSwitchingMenu = true
        batchFilterSwitching.value = true
        try {
            // Load new menu's filters or use default
            val loadedFilters = menuFilterCache[menu] ?: loadMenuFiltersFromPrefs(menu)
            val newFilters = if (menu == "KUNJUNGAN") {
                val safeBulan = if (loadedFilters.bulan != "SEMUA" && isPastDate(loadedFilters.bulan)) "SEMUA" else loadedFilters.bulan
                loadedFilters.copy(
                    bulan = safeBulan,
                    osVal = "SEMUA",
                    plVal = "SEMUA",
                    tnVal = "SEMUA",
                    segmen = "SEMUA",
                    kolekUpdate = "SEMUA",
                    kolekBlnLalu = "SEMUA",
                    npd = "SEMUA",
                    alamat = "",
                    setorPokok = false,
                    tusim = false,
                    tucil = false,
                    tunggakanKurang6Bln = false,
                    jatuhTempoOnly = false,
                    desa = "SEMUA"
                )
            } else {
                loadedFilters
            }

            searchQuery.value = newFilters.search
            filterKolek.value = newFilters.kolek
            filterMantri.value = newFilters.mantri
            filterBulanLunas.value = newFilters.bulan
            filterTahunLunas.value = newFilters.tahun
            filterOS.value = newFilters.osVal
            filterPlafondRange.value = newFilters.plVal
            filterTenorRange.value = newFilters.tnVal
            filterSegmen.value = newFilters.segmen
            filterKolekUpdate.value = newFilters.kolekUpdate
            filterKolekBlnLalu.value = newFilters.kolekBlnLalu
            filterNpd.value = newFilters.npd
            filterAlamat.value = newFilters.alamat
            filterSetorPokok.value = newFilters.setorPokok
            filterTusim.value = newFilters.tusim
            filterTucil.value = newFilters.tucil
            filterTunggakanKurang6Bln.value = newFilters.tunggakanKurang6Bln
            filterJatuhTempoOnly.value = newFilters.jatuhTempoOnly
            selectedJatuhTempoH.value = newFilters.jatuhTempoH
            filterDesa.value = newFilters.desa

            selectedMenu.value = menu
            menuFilterCache[menu] = newFilters
            if (newFilters != loadedFilters) {
                saveMenuFiltersToPrefs(menu, newFilters)
            }
        } finally {
            batchFilterSwitching.value = false
            isSwitchingMenu = false
        }

        sharedPrefs.edit().putString("last_selected_menu", menu).apply()
        checkAndRefreshIfEmpty(menu)
    }

    fun resetActiveFiltersForQuickJump() {
        batchFilterSwitching.value = true
        try {
            searchQuery.value = ""
            filterKolek.value = "SEMUA"
            filterKolekUpdate.value = "SEMUA"
            filterKolekBlnLalu.value = "SEMUA"
            filterMantri.value = "SEMUA"
            setFilterBulanLunas("SEMUA")
            filterTahunLunas.value = "SEMUA"
            filterOS.value = "SEMUA"
            filterPlafondRange.value = "SEMUA"
            filterTenorRange.value = "SEMUA"
            filterSegmen.value = "SEMUA"
            filterNpd.value = "SEMUA"
            filterDesa.value = "SEMUA"
            filterAlamat.value = ""
            filterSetorPokok.value = false
            filterTusim.value = false
            filterTucil.value = false
            filterTunggakanKurang6Bln.value = false
            filterJatuhTempoOnly.value = false
        } finally {
            batchFilterSwitching.value = false
        }
    }

    fun checkAndRefreshIfEmpty(menu: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isOffline = isOfflineModeEnabled.value
            val hasNetwork = repository.isNetworkAvailable(getApplication())
            val actualMenu = if (menu == "KELOLAAN" || menu == "KUNJUNGAN") "INTRAKOMP" else menu
            if (actualMenu == "SIMPANAN") {
                if (di319Rows.value.isEmpty()) {
                    val cached = repository.getCachedDi319RowsOnce()
                    if (cached.isNotEmpty()) {
                        di319Rows.value = cached
                        if (!isOffline && !hasNetwork) {
                            isShowingCachedOfflineData.value = true
                        }
                    } else if (isOffline || hasNetwork) {
                        refreshSpreadsheetData()
                    } else {
                        isShowingCachedOfflineData.value = true
                        errorMessage.value = "Koneksi internet terputus dan belum ada cache Simpanan DI319."
                    }
                } else if (!isOffline && !hasNetwork) {
                    isShowingCachedOfflineData.value = true
                }
                return@launch
            }
            val count = repository.getCustomersCount(actualMenu)
            if (count == 0) {
                if (isOffline || hasNetwork) {
                    refreshSpreadsheetData()
                } else {
                    isShowingCachedOfflineData.value = true
                }
            } else if (!isOffline && !hasNetwork) {
                isShowingCachedOfflineData.value = true
            }
        }
    }

    // syncJob declared at top of class before init

    /**
     * Trigger fresh data download from Google Sheets using parallel Deferred execution and Flow streams.
     * Network I/O stays on Dispatchers.IO, CSV parsing/aggregations run on Dispatchers.Default, keeping UI responsive.
     */
    fun refreshSpreadsheetData(force: Boolean = false) {
        if (!force && syncJob?.isActive == true) {
            return
        }
        if (force && syncJob?.isActive == true) {
            syncJob?.cancel()
        }
        if (force && prefetchMonthlyHistoryJob?.isActive == true) {
            prefetchMonthlyHistoryJob?.cancel()
        }
        if (force) {
            sessionSyncedHistoryMonths.clear()
        }
        syncJob = viewModelScope.launch(Dispatchers.IO) {
            isRefreshing.value = true
            errorMessage.value = null

            val activeMenu = selectedMenu.value
            val isOffline = isOfflineModeEnabled.value

            if (!isOffline && !repository.isNetworkAvailable(getApplication())) {
                loadLocalCachedData()
                val cachedDi319 = repository.getCachedDi319RowsOnce()
                if (cachedDi319.isNotEmpty() && di319Rows.value.isEmpty()) {
                    di319Rows.value = cachedDi319
                }
                val cachedDaily = repository.getCachedPeriodCustomers("PERIOD_DAILY")
                if (cachedDaily.isNotEmpty() && dailyDataMap.value.isEmpty()) {
                    val lookup = withContext(Dispatchers.Default) { buildLookupMapFromEntities(cachedDaily) }
                    dailyCustomers.value = cachedDaily
                    dailyDataMap.value = lookup
                }
                val lastMeta = repository.getLastSyncMetadata()
                val timeSuffix = lastMeta?.let { formatSyncTimestamp(it.lastSyncedAt) }?.takeIf { it.isNotBlank() }
                isShowingCachedOfflineData.value = true
                errorMessage.value = if (timeSuffix != null) {
                    "Koneksi internet terputus. Menampilkan data cache Room terakhir ($timeSuffix)."
                } else {
                    "Koneksi internet terputus. Menampilkan data cache Room terakhir yang tersimpan."
                }
                isRefreshing.value = false
                return@launch
            }

            try {
                SpreadsheetService.withSyncCsvCache {
                    if (activeMenu == "SIMPANAN" && !force) {
                        val offContent = if (isOffline) getOfflineFileContent("di319_url") else null
                        val targetUrl = if (!isOffline) di319Url.value.ifBlank { null } else null
                        repository.fetchDi319DataFlow(targetUrl, offContent).collect { resource ->
                            when (resource) {
                                is SheetsSyncResource.Loading -> Unit
                                is SheetsSyncResource.Success -> {
                                    di319Rows.value = resource.data
                                    isShowingCachedOfflineData.value = resource.fromCache
                                    if (resource.fromCache) {
                                        val lastMeta = repository.getLastSyncMetadata()
                                        val timeStr = lastMeta?.let { formatSyncTimestamp(it.lastSyncedAt) }?.takeIf { it.isNotBlank() }
                                        errorMessage.value = if (timeStr != null) {
                                            "Gagal menyegarkan Simpanan DI319. Menampilkan cache Room terakhir ($timeStr)."
                                        } else {
                                            "Gagal menyegarkan Simpanan DI319. Menampilkan cache Room terakhir."
                                        }
                                    }
                                }
                                is SheetsSyncResource.Error -> {
                                    errorMessage.value = resource.throwable.message ?: "Gagal memuat data Simpanan DI319."
                                }
                            }
                        }
                        return@withSyncCsvCache
                    }

                    val fetchMenu = if (activeMenu == "KELOLAAN" || activeMenu == "KUNJUNGAN" || activeMenu == "SIMPANAN") "INTRAKOMP" else activeMenu
                    val syncIntra = force || fetchMenu == "INTRAKOMP"
                    val syncEkstra = force || fetchMenu == "EKSTRAKOMP"

                    val offlineTargetContent = if (isOffline && (syncIntra || (fetchMenu != "INTRAKOMP" && fetchMenu != "EKSTRAKOMP"))) {
                        when (fetchMenu) {
                            "INTRAKOMP" -> {
                                if (selectedBottomNav.value == "MONITORING" || selectedBottomNav.value == "KELOLAAN") {
                                    getOfflineFileContent("url_2")
                                } else {
                                    when {
                                        selectedPeriodSource.value.startsWith("BULAN_") -> {
                                            val m = selectedPeriodSource.value.removePrefix("BULAN_").toIntOrNull() ?: 1
                                            getOfflineFileContent("lw321_all_$m") ?: getOfflineFileContent("url_2")
                                        }
                                        selectedPeriodSource.value == "BULAN_LALU" -> getOfflineFileContent("url_1")
                                        selectedPeriodSource.value == "DAILY" -> getOfflineFileContent("url_3")
                                        else -> getOfflineFileContent("url_2")
                                    }
                                }
                            }
                            else -> getOfflineFileContent("url_4")
                        }
                    } else null

                    val targetUrl = if (!isOffline && (syncIntra || (fetchMenu != "INTRAKOMP" && fetchMenu != "EKSTRAKOMP"))) {
                        when (fetchMenu) {
                            "INTRAKOMP" -> {
                                if (selectedBottomNav.value == "MONITORING" || selectedBottomNav.value == "KELOLAAN") {
                                    url2.value
                                } else {
                                    when {
                                        selectedPeriodSource.value.startsWith("BULAN_") -> {
                                            val m = selectedPeriodSource.value.removePrefix("BULAN_").toIntOrNull() ?: 1
                                            val monthUrl = lw321AllUrls[m]?.value ?: ""
                                            if (monthUrl.isNotBlank()) monthUrl else url2.value
                                        }
                                        selectedPeriodSource.value == "BULAN_LALU" -> url1.value
                                        selectedPeriodSource.value == "DAILY" -> url3.value
                                        else -> url2.value
                                    }
                                }
                            }
                            else -> customSpreadsheetUrl.value
                        }
                    } else null

                    val hasIntraInput = if (isOffline) !offlineTargetContent.isNullOrBlank() else !targetUrl.isNullOrBlank()
                    if ((syncIntra || (fetchMenu != "INTRAKOMP" && fetchMenu != "EKSTRAKOMP")) && !hasIntraInput && isOffline && !force) {
                        errorMessage.value = "Mode Offline Aktif: Harap pilih/upload file CSV terlebih dahulu di menu popup Offline."
                        return@withSyncCsvCache
                    }

                    var anySyncResult: Result<Unit>? = null

                    coroutineScope {
                        // 1. Concurrent Deferred: INTRAKOMP (or custom menu) via Flow
                        val intraDeferred: Deferred<Result<Unit>?> = async(Dispatchers.IO) {
                            if ((syncIntra || (fetchMenu != "INTRAKOMP" && fetchMenu != "EKSTRAKOMP")) && hasIntraInput) {
                                val offlinePreviousMonthContent = if (isOffline && fetchMenu == "INTRAKOMP") getOfflineFileContent("url_1") else null
                                val offlineLw321Content = if (isOffline && fetchMenu == "INTRAKOMP") getOfflineFileContent("url_4") else null
                                val previousMonthUrl = if (!isOffline && fetchMenu == "INTRAKOMP") {
                                    if (selectedBottomNav.value == "MONITORING" || selectedBottomNav.value == "KELOLAAN") {
                                        urlLw321BlnLalu.value
                                    } else if (selectedPeriodSource.value.startsWith("BULAN_")) {
                                        val m = selectedPeriodSource.value.removePrefix("BULAN_").toIntOrNull() ?: 1
                                        if (m > 1) lw321AllUrls[m - 1]?.value?.takeIf { it.isNotBlank() } ?: urlLw321BlnLalu.value else urlLw321BlnLalu.value
                                    } else {
                                        urlLw321BlnLalu.value
                                    }
                                } else null
                                val lw321Url = if (!isOffline && fetchMenu == "INTRAKOMP") url4.value else null

                                var intraRes: Result<Unit>? = null
                                repository.refreshDataFlow(
                                    menuType = fetchMenu,
                                    customUrl = targetUrl,
                                    previousMonthUrl = previousMonthUrl,
                                    lw321DatabaseUrl = lw321Url,
                                    kelolaanDatabaseUrl = null,
                                    lw325DailyUrl = null,
                                    offlineTargetContent = offlineTargetContent,
                                    offlinePreviousMonthContent = offlinePreviousMonthContent,
                                    offlineLw321Content = offlineLw321Content,
                                    offlineKelolaanContent = null,
                                    offlineLw325DailyContent = null
                                ).collect { resource ->
                                    when (resource) {
                                        is SheetsSyncResource.Loading -> Unit
                                        is SheetsSyncResource.Success -> intraRes = Result.success(Unit)
                                        is SheetsSyncResource.Error -> intraRes = Result.failure(resource.throwable)
                                    }
                                }
                                if (intraRes?.isSuccess == true && fetchMenu == "INTRAKOMP" && selectedPeriodSource.value.startsWith("BULAN_")) {
                                    val m = selectedPeriodSource.value.removePrefix("BULAN_").toIntOrNull()
                                    if (m != null && m in 1..12) {
                                        val freshIntra = repository.getCustomersFlow("INTRAKOMP").first()
                                        if (freshIntra.isNotEmpty()) {
                                            repository.savePeriodCustomers("PERIOD_LW321_ALL_$m", freshIntra)
                                        }
                                    }
                                }
                                intraRes
                            } else null
                        }

                        // 2. Concurrent Deferred: EKSTRAKOMP via Flow
                        val ekstraDeferred: Deferred<Result<Unit>?> = async(Dispatchers.IO) {
                            if (syncEkstra) {
                                val extraTargetUrl = if (!isOffline) {
                                    if (eUrl1.value.isNotBlank()) eUrl1.value else urlLw325.value
                                } else null
                                val extraDbUrl = if (!isOffline) eUrl2.value else null
                                val extraDailyUrl = if (!isOffline) lw325DailyUrl.value else null
                                val offExtraTarget = if (isOffline) (getOfflineFileContent("e_url_1") ?: getOfflineFileContent("url_lw325")) else null
                                val offExtraDb = if (isOffline) getOfflineFileContent("e_url_2") else null
                                val offExtraDaily = if (isOffline) getOfflineFileContent("lw325_daily_url") else null

                                val hasExtraInput = if (isOffline) !offExtraTarget.isNullOrBlank() else !extraTargetUrl.isNullOrBlank()
                                if (hasExtraInput) {
                                    var ekstraRes: Result<Unit>? = null
                                    repository.refreshDataFlow(
                                        menuType = "EKSTRAKOMP",
                                        customUrl = extraTargetUrl,
                                        previousMonthUrl = null,
                                        lw321DatabaseUrl = extraDbUrl,
                                        kelolaanDatabaseUrl = null,
                                        lw325DailyUrl = extraDailyUrl,
                                        offlineTargetContent = offExtraTarget,
                                        offlinePreviousMonthContent = null,
                                        offlineLw321Content = offExtraDb,
                                        offlineKelolaanContent = null,
                                        offlineLw325DailyContent = offExtraDaily
                                    ).collect { resource ->
                                        when (resource) {
                                            is SheetsSyncResource.Loading -> Unit
                                            is SheetsSyncResource.Success -> ekstraRes = Result.success(Unit)
                                            is SheetsSyncResource.Error -> ekstraRes = Result.failure(resource.throwable)
                                        }
                                    }
                                    ekstraRes
                                } else null
                            } else null
                        }

                        // 3. Concurrent Deferred: Daily snapshot & metrics via Flow
                        val dailyDeferred = async(Dispatchers.IO) {
                            try {
                                val dailyOfflineContent = if (isOffline) getOfflineFileContent("url_3") else null
                                val dailyUrl = if (!isOffline) url3.value.ifBlank { null } else null
                                if (dailyOfflineContent.isNullOrBlank() && dailyUrl.isNullOrBlank()) return@async

                                repository.fetchDailyInfoFlow(dailyUrl, dailyOfflineContent).collect { dMap ->
                                    if (dMap.isNotEmpty()) {
                                        dailyDataMap.value = dMap
                                    }
                                    val cachedCsv = if (isOffline) dailyOfflineContent else dailyUrl?.let { SpreadsheetService.getCachedCsvDuringSync(it) }
                                    if (!cachedCsv.isNullOrBlank()) {
                                        val extracted = SpreadsheetService.extractPeriodeDateFromCsv(cachedCsv)
                                        if (extracted.isNotBlank()) {
                                            sharedPrefs.edit().putString("period_date_daily", extracted).apply()
                                            periodDateDaily.value = extracted
                                        }
                                    }
                                    val uniqueDaily = withContext(Dispatchers.Default) { getDistinctCustomers(dMap) }
                                    if (uniqueDaily.isNotEmpty()) {
                                        val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                            Triple(
                                                UnitSummaryData(os = uniqueDaily.sumOf { it.osPinjaman }, debtors = uniqueDaily.size),
                                                calculateKolekSummary(uniqueDaily),
                                                calculateMantriSummaries(uniqueDaily)
                                            )
                                        }
                                        // Publish StateFlows immediately before persisting to Room
                                        dailyCustomers.value = uniqueDaily
                                        summaryDaily.value = sumData
                                        kolekSummaryDaily.value = kolekData
                                        mantriSummaryDaily.value = mantriData
                                        viewModelScope.launch(Dispatchers.IO) {
                                            repository.savePeriodCustomers("PERIOD_DAILY", uniqueDaily)
                                        }
                                    } else if (dailyCustomers.value.isEmpty()) {
                                        val cachedDaily = repository.getCachedPeriodCustomers("PERIOD_DAILY")
                                        if (cachedDaily.isNotEmpty()) {
                                            val lookupMap = if (dailyDataMap.value.isEmpty()) {
                                                withContext(Dispatchers.Default) { buildLookupMapFromEntities(cachedDaily) }
                                            } else null
                                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                                Triple(
                                                    UnitSummaryData(os = cachedDaily.sumOf { it.osPinjaman }, debtors = cachedDaily.size),
                                                    calculateKolekSummary(cachedDaily),
                                                    calculateMantriSummaries(cachedDaily)
                                                )
                                            }
                                            dailyCustomers.value = cachedDaily
                                            if (lookupMap != null) dailyDataMap.value = lookupMap
                                            summaryDaily.value = sumData
                                            kolekSummaryDaily.value = kolekData
                                            mantriSummaryDaily.value = mantriData
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                android.util.Log.e("CustomerViewModel", "Failed to load daily summary", e)
                            }
                        }

                        // 4. Concurrent Deferred: Bulan Lalu snapshot & metrics via Flow
                        val blnLaluDeferred = async(Dispatchers.IO) {
                            try {
                                val blnOffline = if (isOffline) getOfflineFileContent("url_1") else null
                                val blnUrl = if (!isOffline) url1.value.ifBlank { null } else null
                                repository.fetchDailyInfoFlow(blnUrl, blnOffline).collect { blnLaluMap ->
                                    val cachedCsv = if (isOffline) blnOffline else blnUrl?.let { SpreadsheetService.getCachedCsvDuringSync(it) }
                                    if (!cachedCsv.isNullOrBlank()) {
                                        val extracted = SpreadsheetService.extractPeriodeDateFromCsv(cachedCsv)
                                        if (extracted.isNotBlank()) {
                                            sharedPrefs.edit().putString("period_date_bulan_lalu", extracted).apply()
                                            periodDateBulanLalu.value = extracted
                                        }
                                    }
                                    val uniqueBlnLalu = withContext(Dispatchers.Default) { getDistinctCustomers(blnLaluMap) }
                                    if (uniqueBlnLalu.isNotEmpty()) {
                                        val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                            Triple(
                                                UnitSummaryData(os = uniqueBlnLalu.sumOf { it.osPinjaman }, debtors = uniqueBlnLalu.size),
                                                calculateKolekSummary(uniqueBlnLalu),
                                                calculateMantriSummaries(uniqueBlnLalu)
                                            )
                                        }
                                        bulanLaluCustomers.value = uniqueBlnLalu
                                        summaryBulanLalu.value = sumData
                                        kolekSummaryBulanLalu.value = kolekData
                                        mantriSummaryBulanLalu.value = mantriData
                                        viewModelScope.launch(Dispatchers.IO) {
                                            repository.savePeriodCustomers("PERIOD_BULAN_LALU", uniqueBlnLalu)
                                        }
                                    } else if (bulanLaluCustomers.value.isEmpty()) {
                                        val cachedBlnLalu = repository.getCachedPeriodCustomers("PERIOD_BULAN_LALU")
                                        val fallbackList = if (cachedBlnLalu.isNotEmpty()) {
                                            cachedBlnLalu
                                        } else {
                                            val current = intraCustomersState.value.ifEmpty {
                                                customersList.value.filter { it.menuType == "INTRAKOMP" }.ifEmpty { customersList.value }
                                            }
                                            withContext(Dispatchers.Default) {
                                                current.map { cust ->
                                                    val bLalu = cust.kolekBlnLalu.ifBlank { cust.kolek }
                                                    cust.copy(kolek = bLalu)
                                                }
                                            }
                                        }
                                        if (fallbackList.isNotEmpty()) {
                                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                                Triple(
                                                    UnitSummaryData(os = fallbackList.sumOf { it.osPinjaman }, debtors = fallbackList.size),
                                                    calculateKolekSummary(fallbackList),
                                                    calculateMantriSummaries(fallbackList)
                                                )
                                            }
                                            bulanLaluCustomers.value = fallbackList
                                            summaryBulanLalu.value = sumData
                                            kolekSummaryBulanLalu.value = kolekData
                                            mantriSummaryBulanLalu.value = mantriData
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                android.util.Log.e("CustomerViewModel", "Failed to load bln lalu summary", e)
                            }
                        }

                        // 5. Concurrent Deferred: Akhir Bulan snapshot & metrics via Flow
                        val akhirBlnDeferred = async(Dispatchers.IO) {
                            try {
                                val akhirOffline = if (isOffline) getOfflineFileContent("url_2") else null
                                val akhirUrl = if (!isOffline) url2.value.ifBlank { null } else null
                                repository.fetchDailyInfoFlow(akhirUrl, akhirOffline).collect { akhirBlnMap ->
                                    val cachedCsv = if (isOffline) akhirOffline else akhirUrl?.let { SpreadsheetService.getCachedCsvDuringSync(it) }
                                    if (!cachedCsv.isNullOrBlank()) {
                                        val extracted = SpreadsheetService.extractPeriodeDateFromCsv(cachedCsv)
                                        if (extracted.isNotBlank()) {
                                            sharedPrefs.edit().putString("period_date_akhir_bulan", extracted).apply()
                                            periodDateAkhirBulan.value = extracted
                                        }
                                    }
                                    val uniqueAkhirBln = withContext(Dispatchers.Default) { getDistinctCustomers(akhirBlnMap) }
                                    if (uniqueAkhirBln.isNotEmpty()) {
                                        val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                            Triple(
                                                UnitSummaryData(os = uniqueAkhirBln.sumOf { it.osPinjaman }, debtors = uniqueAkhirBln.size),
                                                calculateKolekSummary(uniqueAkhirBln),
                                                calculateMantriSummaries(uniqueAkhirBln)
                                            )
                                        }
                                        akhirBulanCustomers.value = uniqueAkhirBln
                                        summaryAkhirBulan.value = sumData
                                        kolekSummaryAkhirBulan.value = kolekData
                                        mantriSummaryAkhirBulan.value = mantriData
                                        viewModelScope.launch(Dispatchers.IO) {
                                            repository.savePeriodCustomers("PERIOD_AKHIR_BULAN", uniqueAkhirBln)
                                        }
                                    } else if (akhirBulanCustomers.value.isEmpty()) {
                                        val cachedAkhirBln = repository.getCachedPeriodCustomers("PERIOD_AKHIR_BULAN")
                                        val current = if (cachedAkhirBln.isNotEmpty()) {
                                            cachedAkhirBln
                                        } else {
                                            intraCustomersState.value.ifEmpty {
                                                customersList.value.filter { it.menuType == "INTRAKOMP" }.ifEmpty { customersList.value }
                                            }
                                        }
                                        if (current.isNotEmpty()) {
                                            val (sumData, kolekData, mantriData) = withContext(Dispatchers.Default) {
                                                Triple(
                                                    UnitSummaryData(os = current.sumOf { it.osPinjaman }, debtors = current.size),
                                                    calculateKolekSummary(current),
                                                    calculateMantriSummaries(current)
                                                )
                                            }
                                            akhirBulanCustomers.value = current
                                            summaryAkhirBulan.value = sumData
                                            kolekSummaryAkhirBulan.value = kolekData
                                            mantriSummaryAkhirBulan.value = mantriData
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                android.util.Log.e("CustomerViewModel", "Failed to load akhir bln summary", e)
                            }
                        }

                        // 6. Concurrent Deferred: LW325 Daily customers
                        val lw325DailyDeferred = async(Dispatchers.IO) {
                            fetchAndCacheLw325DailyCustomers(forceRefresh = true)
                        }

                        // 7. Concurrent Deferred: DI319 savings via Flow
                        val di319Deferred = async(Dispatchers.IO) {
                            try {
                                val di319OfflineContent = if (isOffline) getOfflineFileContent("di319_url") else null
                                val di319TargetUrl = if (!isOffline) di319Url.value.ifBlank { null } else null
                                repository.fetchDi319DataFlow(di319TargetUrl, di319OfflineContent).collect { resource ->
                                    if (resource is SheetsSyncResource.Success && resource.data.isNotEmpty()) {
                                        di319Rows.value = resource.data
                                    } else if (resource is SheetsSyncResource.Error && di319Rows.value.isEmpty()) {
                                        val cachedDi319 = repository.getCachedDi319RowsOnce()
                                        if (cachedDi319.isNotEmpty()) {
                                            di319Rows.value = cachedDi319
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                android.util.Log.e("CustomerViewModel", "Failed to load di319 mapping", e)
                            }
                        }

                        // 7b. Concurrent Deferred: Collection Report (Activity Today & Last Transaction) via Flow
                        val collectionReportDeferred = async(Dispatchers.IO) {
                            try {
                                val collOfflineContent = if (isOffline) getOfflineFileContent("collection_report_url") else null
                                val collTargetUrl = if (!isOffline) collectionReportUrl.value.ifBlank { null } else null
                                if (collOfflineContent.isNullOrBlank() && collTargetUrl.isNullOrBlank()) {
                                    if (!isOffline) {
                                        collectionReportRows.value = emptyList()
                                    }
                                    return@async
                                }
                                repository.fetchCollectionReportFlow(collTargetUrl, collOfflineContent).collect { resource ->
                                    if (resource is SheetsSyncResource.Success && resource.data.isNotEmpty()) {
                                        collectionReportRows.value = resource.data
                                    } else if (resource is SheetsSyncResource.Error && collectionReportRows.value.isEmpty()) {
                                        val cachedRows = repository.getCachedCollectionReportRowsOnce()
                                        if (cachedRows.isNotEmpty()) {
                                            collectionReportRows.value = cachedRows
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                android.util.Log.e("CustomerViewModel", "Failed to load collection report", e)
                            }
                        }

                        val intraResult = intraDeferred.await()
                        val ekstraResult = ekstraDeferred.await()
                        anySyncResult = when {
                            fetchMenu == "EKSTRAKOMP" -> ekstraResult ?: intraResult
                            else -> intraResult ?: ekstraResult
                        }

                        // Extract periodDateLw325 immediately from cached CSV as soon as ekstra finishes
                        val lw325Src = if (isOffline) getOfflineFileContent("e_url_1") else eUrl1.value
                        if (!lw325Src.isNullOrBlank()) {
                            val extractedLw325 = if (isOffline) {
                                extractDateFromCsvContent(lw325Src)
                            } else {
                                extractB5DateFromUrlOrCache(lw325Src)
                            }
                            if (extractedLw325.isNotBlank()) {
                                sharedPrefs.edit().putString("period_date_lw325", extractedLw325).apply()
                                periodDateLw325.value = extractedLw325
                            }
                        }

                        awaitAll(dailyDeferred, blnLaluDeferred, akhirBlnDeferred, lw325DailyDeferred, di319Deferred, collectionReportDeferred)

                        // Fill any remaining period dates if not already extracted inside individual deferreds
                        val remainingPeriodSources = buildList {
                            if (periodDateBulanLalu.value.isBlank()) add(Triple("period_date_bulan_lalu", periodDateBulanLalu, if (isOffline) getOfflineFileContent("url_1") else url1.value))
                            if (periodDateAkhirBulan.value.isBlank()) add(Triple("period_date_akhir_bulan", periodDateAkhirBulan, if (isOffline) getOfflineFileContent("url_2") else url2.value))
                            if (periodDateDaily.value.isBlank()) add(Triple("period_date_daily", periodDateDaily, if (isOffline) getOfflineFileContent("url_3") else url3.value))
                        }
                        if (remainingPeriodSources.isNotEmpty()) {
                            remainingPeriodSources.map { (prefKey, stateFlow, src) ->
                                async(Dispatchers.Default) {
                                    if (!src.isNullOrBlank()) {
                                        val extracted = if (isOffline) {
                                            extractDateFromCsvContent(src)
                                        } else {
                                            extractB5DateFromUrlOrCache(src)
                                        }
                                        if (extracted.isNotBlank()) {
                                            sharedPrefs.edit().putString(prefKey, extracted).apply()
                                            stateFlow.value = extracted
                                        }
                                    }
                                }
                            }.awaitAll()
                        }
                    }

                    persistCurrentSummaries()
                    recomputeMonthlyRealisasiChartInternal(force = force)

                    if (anySyncResult?.isFailure == true) {
                        isShowingCachedOfflineData.value = true
                        val lastMeta = repository.getLastSyncMetadata()
                        val timeStr = lastMeta?.let { formatSyncTimestamp(it.lastSyncedAt) }?.takeIf { it.isNotBlank() }
                        errorMessage.value = if (isOffline) {
                            "Gagal memuat data offline: " + (anySyncResult?.exceptionOrNull()?.message ?: "Format CSV salah")
                        } else if (timeStr != null) {
                            "Koneksi terputus — menampilkan data cache Room terakhir ($timeStr)."
                        } else {
                            "Koneksi terputus — menampilkan data cache Room terakhir."
                        }
                    } else {
                        isShowingCachedOfflineData.value = false
                        val totalCached = repository.getTotalCustomersCount()
                        if (totalCached > 0) {
                            repository.updateGlobalSyncMetadata(totalCached, "ALL")
                        }
                    }

                    // Run 24-month history prefetch asynchronously in background so primary sync completes & updates UI immediately
                    if (force || fetchMenu == "INTRAKOMP" || lw321AllUrls.values.any { it.value.isNotBlank() }) {
                        prefetchMonthlyHistoryJob = viewModelScope.launch(Dispatchers.IO) {
                            prefetchAllMonthlyKolek(forceRefresh = force, refreshUnSyncedInSession = true)
                        }
                    }
                }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun toggleSort(column: SortColumn) {
        if (sortColumn.value == column) {
            // Flip direction
            sortDirection.value = if (sortDirection.value == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
        } else {
            sortColumn.value = column
            sortDirection.value = SortDirection.DESC // Default to DESC (often largest Plafond/OS is first)
        }
        sharedPrefs.edit()
            .putString("last_sort_column", sortColumn.value.name)
            .putString("last_sort_direction", sortDirection.value.name)
            .apply()
    }

    fun selectSortColumn(column: SortColumn) {
        if (sortColumn.value == column) {
            sortDirection.value = if (sortDirection.value == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
        } else {
            sortColumn.value = column
            sortDirection.value = when (column) {
                SortColumn.NAMA_NASABAH,
                SortColumn.DESA,
                SortColumn.KOLEK,
                SortColumn.NPD,
                SortColumn.SEGMEN,
                SortColumn.ALAMAT,
                SortColumn.NAMA_MANTRI -> SortDirection.ASC
                else -> SortDirection.DESC
            }
        }
        sharedPrefs.edit()
            .putString("last_sort_column", sortColumn.value.name)
            .putString("last_sort_direction", sortDirection.value.name)
            .apply()
    }

    private fun listWithAll(origin: List<String>): List<String> {
        val result = mutableListOf("SEMUA")
        result.addAll(origin)
        return result
    }

    fun getMonthsElapsedSince(tglReal: String): Int {
        return DateTenorUtils.monthsElapsedSince(tglReal) ?: 0
    }

    fun getDistinctCustomers(map: Map<String, com.example.data.model.CustomerEntity>): List<com.example.data.model.CustomerEntity> {
        return map.values.distinctBy {
            when {
                it.noRekening.isNotBlank() -> it.noRekening.filter { c -> c.isDigit() }.ifBlank { it.noRekening }
                it.cif.isNotBlank() -> it.cif.filter { c -> c.isLetterOrDigit() }.ifBlank { it.cif }
                else -> "${it.namaNasabah}_${it.plafond}"
            }
        }
    }

    fun calculateKolekSummary(customers: Collection<com.example.data.model.CustomerEntity>): KolekSummaryData {
        var lancarOs = 0.0
        var lancarDeb = 0
        var smlOs = 0.0
        var smlDeb = 0
        var nplOs = 0.0
        var nplDeb = 0
        var lainnyaOs = 0.0
        var lainnyaDeb = 0

        customers.forEach { customer ->
            val clean = customer.kolek.trim().uppercase()
            val group = when {
                clean == "KL" || clean.contains("KURANG") || clean == "D" || clean.contains("DIRAGUKAN") || clean == "M" || clean.contains("MACET") || clean == "3" || clean == "4" || clean == "5" || clean == "NPL" -> "NPL"
                clean.startsWith("SML") || clean.contains("DPK") || clean == "2" -> "SML"
                clean == "L" || clean == "LANCAR" || clean == "1" || (clean.contains("LANCAR") && !clean.contains("KURANG")) -> "LANCAR"
                else -> "LAINNYA"
            }
            val os = customer.osPinjaman
            when (group) {
                "LANCAR" -> {
                    lancarOs += os
                    lancarDeb++
                }
                "SML" -> {
                    smlOs += os
                    smlDeb++
                }
                "NPL" -> {
                    nplOs += os
                    nplDeb++
                }
                else -> {
                    lainnyaOs += os
                    lainnyaDeb++
                }
            }
        }
        return KolekSummaryData(
            lancar = UnitSummaryData(os = lancarOs, debtors = lancarDeb),
            sml = UnitSummaryData(os = smlOs, debtors = smlDeb),
            npl = UnitSummaryData(os = nplOs, debtors = nplDeb),
            lainnya = UnitSummaryData(os = lainnyaOs, debtors = lainnyaDeb)
        )
    }

    fun calculateKolekSummary(customerMap: Map<String, com.example.data.model.CustomerEntity>): KolekSummaryData =
        calculateKolekSummary(getDistinctCustomers(customerMap))

    fun calculateMantriSummaries(customers: Collection<com.example.data.model.CustomerEntity>): Map<String, MantriDetailData> {
        val result = mutableMapOf<String, MantriDetailData>()
        val mainList = intraCustomersState.value.ifEmpty {
            customersList.value.filter { it.menuType == "INTRAKOMP" }.ifEmpty { customersList.value }
        }
        val mainByRek = HashMap<String, com.example.data.model.CustomerEntity>(mainList.size * 2)
        val mainByCif = HashMap<String, com.example.data.model.CustomerEntity>(mainList.size)
        val mainByPn = HashMap<String, com.example.data.model.CustomerEntity>(mainList.size)

        mainList.forEach { cust ->
            val rawRek = cust.noRekening.trim()
            val cleanRek = rawRek.replace("-", "").replace(".", "").trim()
            if (rawRek.isNotBlank()) mainByRek[rawRek] = cust
            if (cleanRek.isNotBlank()) mainByRek[cleanRek] = cust
            if (cust.cif.isNotBlank()) mainByCif[cust.cif.trim().uppercase()] = cust
            if (cust.pnMantri.isNotBlank()) mainByPn[cust.pnMantri.trim()] = cust
        }

        val listToProcess = if (customers.isNotEmpty()) customers else mainList

        listToProcess.forEach { customer ->
            val rawRek = customer.noRekening.trim()
            val cleanRek = rawRek.replace("-", "").replace(".", "").trim()
            val mainCust = mainByRek[rawRek]
                ?: mainByRek[cleanRek]
                ?: (if (customer.cif.isNotBlank()) mainByCif[customer.cif.trim().uppercase()] else null)

            val mantriNameFromCustomer = customer.namaMantri.trim()
            val mantriNameFromMain = mainCust?.namaMantri?.trim() ?: ""
            val pnMantriFromCustomer = customer.pnMantri.trim()
            val mantriNameFromPn = if (pnMantriFromCustomer.isNotBlank()) mainByPn[pnMantriFromCustomer]?.namaMantri?.trim() else null

            var rawName = when {
                mantriNameFromCustomer.isNotBlank() &&
                    !mantriNameFromCustomer.equals("TIDAK TERIDENTIFIKASI", ignoreCase = true) &&
                    !mantriNameFromCustomer.equals("TANPA NAMA", ignoreCase = true) &&
                    !mantriNameFromCustomer.equals("Blank PN", ignoreCase = true) &&
                    mantriNameFromCustomer.any { it.isLetter() } -> mantriNameFromCustomer

                mantriNameFromMain.isNotBlank() &&
                    !mantriNameFromMain.equals("TIDAK TERIDENTIFIKASI", ignoreCase = true) &&
                    !mantriNameFromMain.equals("TANPA NAMA", ignoreCase = true) &&
                    !mantriNameFromMain.equals("Blank PN", ignoreCase = true) -> mantriNameFromMain

                !mantriNameFromPn.isNullOrBlank() &&
                    !mantriNameFromPn.equals("Blank PN", ignoreCase = true) -> mantriNameFromPn

                else -> "Blank PN"
            }

            if (rawName.contains("-")) {
                val parts = rawName.split("-")
                val textPart = parts.lastOrNull { p -> p.trim().any { it.isLetter() } }?.trim()
                if (!textPart.isNullOrBlank()) {
                    rawName = textPart
                }
            }
            rawName = rawName.replace(REGEX_MANTRI_DIGITS, "").replace(REGEX_LEADING_DASH_DOT_SPACE, "").trim().uppercase()
            val name = if (rawName.isBlank() || rawName.equals("BLANK PN", ignoreCase = true) || rawName == "TIDAK TERIDENTIFIKASI" || rawName == "TANPA NAMA") "Blank PN" else rawName

            val cleanKolek = customer.kolek.trim().uppercase()
            val group = when {
                cleanKolek == "KL" || cleanKolek.contains("KURANG") || cleanKolek == "D" || cleanKolek.contains("DIRAGUKAN") || cleanKolek == "M" || cleanKolek.contains("MACET") || cleanKolek == "3" || cleanKolek == "4" || cleanKolek == "5" || cleanKolek == "NPL" -> "NPL"
                cleanKolek.startsWith("SML") || cleanKolek.contains("DPK") || cleanKolek == "2" -> "SML"
                cleanKolek == "L" || cleanKolek == "LANCAR" || cleanKolek == "1" || (cleanKolek.contains("LANCAR") && !cleanKolek.contains("KURANG")) -> "LANCAR"
                else -> "LANCAR"
            }

            val current = result[name] ?: MantriDetailData(name = name)

            val os = customer.osPinjaman
            val updatedTotal = current.total.copy(os = current.total.os + os, debtors = current.total.debtors + 1)
            val updatedLancar = if (group == "LANCAR") current.lancar.copy(os = current.lancar.os + os, debtors = current.lancar.debtors + 1) else current.lancar
            val updatedSml = if (group == "SML") current.sml.copy(os = current.sml.os + os, debtors = current.sml.debtors + 1) else current.sml
            val updatedNpl = if (group == "NPL") current.npl.copy(os = current.npl.os + os, debtors = current.npl.debtors + 1) else current.npl

            result[name] = current.copy(
                total = updatedTotal,
                lancar = updatedLancar,
                sml = updatedSml,
                npl = updatedNpl
            )
        }
        return result
    }

    fun calculateMantriSummaries(customerMap: Map<String, com.example.data.model.CustomerEntity>): Map<String, MantriDetailData> =
        calculateMantriSummaries(getDistinctCustomers(customerMap))

    data class Summary(
        val totalCount: Int,
        val totalPlafond: Double,
        val totalOs: Double,
        val nplCount: Int,
        val lancarCount: Int,
        val sml1Count: Int,
        val sml2Count: Int,
        val sml3Count: Int,
        val osLancar: Double = 0.0,
        val osSmlTotal: Double = 0.0,
        val smlTotalCount: Int = 0,
        val osSml1: Double = 0.0,
        val osSml2: Double = 0.0,
        val osSml3: Double = 0.0,
        val osNplTotal: Double = 0.0,
        val osKl: Double = 0.0,
        val klCount: Int = 0,
        val osD: Double = 0.0,
        val dCount: Int = 0,
        val osM: Double = 0.0,
        val mCount: Int = 0,
        val seg1Name: String = "KUPEDES",
        val seg1Os: Double = 0.0,
        val seg1Count: Int = 0,
        val seg2Name: String = "KUR",
        val seg2Os: Double = 0.0,
        val seg2Count: Int = 0,
        val seg3Name: String = "BRIGUNA",
        val seg3Os: Double = 0.0,
        val seg3Count: Int = 0,
        val allSegments: List<Triple<String, Double, Int>> = emptyList()
    )

    fun saveGithubUpdateRepo(repo: String) {
        val cleaned = repo.trim()
        githubUpdateRepo.value = cleaned
        sharedPrefs.edit().putString("github_update_repo", cleaned).apply()
    }

    fun openUpdateDialog() {
        dismissedUpdateVersionTag = null
        showUpdateDialog.value = true
    }

    fun dismissUpdateDialog() {
        val current = appUpdateState.value
        if (current is AppUpdateState.UpdateAvailable) {
            dismissedUpdateVersionTag = current.release.tagName.ifBlank { current.release.versionName }
        }
        showUpdateDialog.value = false
    }

    fun clearUpdateStatus() {
        val current = appUpdateState.value
        if (current !is AppUpdateState.Checking &&
            current !is AppUpdateState.Downloading &&
            current !is AppUpdateState.Installing
        ) {
            appUpdateState.value = AppUpdateState.Idle
        }
    }

    fun checkForUpdatesOnAppStart() {
        val curState = appUpdateState.value
        if (curState is AppUpdateState.Checking ||
            curState is AppUpdateState.Downloading ||
            curState is AppUpdateState.Installing ||
            curState is AppUpdateState.ReadyToInstall ||
            curState is AppUpdateState.NeedsInstallPermission ||
            isAutoUpdateCheckRunning
        ) {
            return
        }

        val now = System.currentTimeMillis()
        val elapsed = now - lastAutoUpdateCheckMs

        if (curState is AppUpdateState.UpdateAvailable) {
            val releaseKey = curState.release.tagName.ifBlank { curState.release.versionName }
            if (dismissedUpdateVersionTag != releaseKey) {
                showUpdateDialog.value = true
            }
            if (lastAutoUpdateCheckSucceeded && elapsed < autoUpdateCheckSuccessCooldownMs) {
                return
            }
        } else {
            val minInterval = if (lastAutoUpdateCheckSucceeded) {
                autoUpdateCheckSuccessCooldownMs
            } else {
                autoUpdateCheckFailureRetryMs
            }
            if (lastAutoUpdateCheckMs > 0L && elapsed < minInterval) {
                return
            }
        }

        checkForUpdates(autoInstallOnFind = false, isAutoBackgroundCheck = true)
    }

    fun checkForUpdates(
        autoInstallOnFind: Boolean = false,
        isAutoBackgroundCheck: Boolean = false
    ) {
        val repo = githubUpdateRepo.value.trim().ifBlank { "https://github.com/mynoize01/Monber.git" }
        if (githubUpdateRepo.value.isBlank()) {
            saveGithubUpdateRepo(repo)
        }

        val curState = appUpdateState.value
        if (curState is AppUpdateState.Checking ||
            curState is AppUpdateState.Downloading ||
            curState is AppUpdateState.Installing
        ) {
            return
        }
        if (isAutoBackgroundCheck && isAutoUpdateCheckRunning) {
            return
        }

        updateJob?.cancel()
        if (isAutoBackgroundCheck) {
            isAutoUpdateCheckRunning = true
            lastAutoUpdateCheckMs = System.currentTimeMillis()
        } else {
            isAutoUpdateCheckRunning = false
            dismissedUpdateVersionTag = null
        }

        updateJob = viewModelScope.launch {
            try {
                if (!isAutoBackgroundCheck) {
                    appUpdateState.value = AppUpdateState.Checking
                }
                val result = AppUpdateManager.fetchLatestRelease(repo)
                result.onSuccess { release ->
                    lastAutoUpdateCheckSucceeded = true
                    lastAutoUpdateCheckMs = System.currentTimeMillis()
                    val appContext = getApplication<Application>()
                    val currentVersion = AppUpdateManager.getCurrentVersionName(appContext)
                    val currentVersionCode = AppUpdateManager.getCurrentVersionCode(appContext)
                    if (AppUpdateManager.isNewerUpdate(release, currentVersion, currentVersionCode)) {
                        val releaseKey = release.tagName.ifBlank { release.versionName }
                        if (isAutoBackgroundCheck) {
                            AppUpdateManager.showUpdateNotification(appContext, release)
                        }
                        if (!isAutoBackgroundCheck || dismissedUpdateVersionTag != releaseKey) {
                            showUpdateDialog.value = true
                        }
                        if (autoInstallOnFind && !release.apkDownloadUrl.isNullOrBlank()) {
                            startDownloadAndInstallInternal(release)
                        } else {
                            appUpdateState.value = AppUpdateState.UpdateAvailable(release)
                        }
                    } else {
                        appUpdateState.value = if (isAutoBackgroundCheck) {
                            AppUpdateState.Idle
                        } else {
                            AppUpdateState.UpToDate(currentVersion)
                        }
                    }
                }.onFailure { error ->
                    lastAutoUpdateCheckSucceeded = false
                    if (isAutoBackgroundCheck) {
                        if (appUpdateState.value !is AppUpdateState.UpdateAvailable) {
                            appUpdateState.value = AppUpdateState.Idle
                        }
                    } else {
                        appUpdateState.value = AppUpdateState.Error(
                            error.message ?: "Gagal memeriksa pembaruan dari GitHub."
                        )
                    }
                }
            } finally {
                if (isAutoBackgroundCheck) {
                    isAutoUpdateCheckRunning = false
                }
            }
        }
    }

    fun downloadAndInstallUpdate(release: GitHubReleaseInfo) {
        val cur = appUpdateState.value
        if (cur is AppUpdateState.Downloading || cur is AppUpdateState.Installing) return
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            startDownloadAndInstallInternal(release)
        }
    }

    private suspend fun startDownloadAndInstallInternal(release: GitHubReleaseInfo) {
        val appContext = getApplication<Application>()
        val totalMbEstimate = if (release.apkSizeBytes > 0) release.apkSizeBytes / (1024f * 1024f) else 0f
        appUpdateState.value = AppUpdateState.Downloading(
            release = release,
            progressPercent = 0,
            downloadedMb = 0f,
            totalMb = totalMbEstimate
        )

        val downloadResult = AppUpdateManager.downloadApk(
            context = appContext,
            release = release,
            onProgress = { percent, downloadedMb, totalMb ->
                appUpdateState.value = AppUpdateState.Downloading(
                    release = release,
                    progressPercent = percent,
                    downloadedMb = downloadedMb,
                    totalMb = totalMb
                )
            }
        )

        downloadResult.onSuccess { apkFile ->
            if (AppUpdateManager.canRequestPackageInstalls(appContext)) {
                appUpdateState.value = AppUpdateState.Installing(release, apkFile)
                val installResult = AppUpdateManager.installApkResult(appContext, apkFile)
                installResult.onFailure { error ->
                    appUpdateState.value = AppUpdateState.Error(error.message ?: "Gagal membuka penginstal aplikasi.")
                    showUpdateDialog.value = true
                }
            } else {
                appUpdateState.value = AppUpdateState.NeedsInstallPermission(release, apkFile)
                showUpdateDialog.value = true
            }
        }.onFailure { error ->
            appUpdateState.value = AppUpdateState.Error(error.message ?: "Gagal mengunduh file APK pembaruan.")
            showUpdateDialog.value = true
        }
    }

    fun retryInstallAfterPermissionGranted() {
        val appContext = getApplication<Application>()
        when (val state = appUpdateState.value) {
            is AppUpdateState.NeedsInstallPermission -> {
                if (AppUpdateManager.canRequestPackageInstalls(appContext)) {
                    viewModelScope.launch {
                        appUpdateState.value = AppUpdateState.Installing(state.release, state.apkFile)
                        AppUpdateManager.installApkResult(appContext, state.apkFile).onFailure { error ->
                            appUpdateState.value = AppUpdateState.Error(error.message ?: "Gagal membuka penginstal aplikasi.")
                            showUpdateDialog.value = true
                        }
                    }
                }
            }
            is AppUpdateState.ReadyToInstall -> {
                if (AppUpdateManager.canRequestPackageInstalls(appContext)) {
                    viewModelScope.launch {
                        appUpdateState.value = AppUpdateState.Installing(state.release, state.apkFile)
                        AppUpdateManager.installApkResult(appContext, state.apkFile).onFailure { error ->
                            appUpdateState.value = AppUpdateState.Error(error.message ?: "Gagal membuka penginstal aplikasi.")
                            showUpdateDialog.value = true
                        }
                    }
                } else {
                    appUpdateState.value = AppUpdateState.NeedsInstallPermission(state.release, state.apkFile)
                    showUpdateDialog.value = true
                }
            }
            else -> Unit
        }
    }
}
