package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.data.local.CachedSummaryDao
import com.example.data.local.CustomerDao
import com.example.data.local.Di319Dao
import com.example.data.local.MonthlyHistoryDao
import com.example.data.local.SyncMetadataDao
import com.example.data.model.CachedSummaryEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.Di319Row
import com.example.data.model.MonthlyHistoryEntity
import com.example.data.model.SyncMetadataEntity
import com.example.data.model.toEntity
import com.example.data.network.CollectionReportInfo
import com.example.data.network.SpreadsheetService
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface SheetsSyncResource<out T> {
    data object Loading : SheetsSyncResource<Nothing>
    data class Success<T>(val data: T, val fromCache: Boolean = false) : SheetsSyncResource<T>
    data class Error(val throwable: Throwable, val cachedAvailable: Boolean = false) : SheetsSyncResource<Nothing>
}

class CustomerRepository(
    private val customerDao: CustomerDao,
    private val di319Dao: Di319Dao? = null,
    private val syncMetadataDao: SyncMetadataDao? = null,
    private val cachedSummaryDao: CachedSummaryDao? = null,
    private val monthlyHistoryDao: MonthlyHistoryDao? = null
) {

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun observeNetworkConnectivity(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(isNetworkAvailable(context))
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                trySend(hasInternet)
            }
        }

        trySend(isNetworkAvailable(context))
        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()

    /**
     * Reactive Room Flow of customer entities for a given menu.
     */
    fun getCustomersFlow(menuType: String): Flow<List<CustomerEntity>> {
        return customerDao.getCustomersByMenu(menuType)
    }

    fun getAllIntraAndEkstraCustomers(): Flow<List<CustomerEntity>> {
        return customerDao.getAllIntraAndEkstraCustomers()
    }

    fun getDi319Flow(): Flow<List<Di319Row>> {
        return di319Dao?.getAllDi319Rows()?.map { entities ->
            entities.map { it.toDi319Row() }
        } ?: emptyFlow()
    }

    fun observeLastSyncMetadata(): Flow<SyncMetadataEntity?> {
        return syncMetadataDao?.observeMetadata("GLOBAL_SYNC") ?: emptyFlow()
    }

    suspend fun getLastSyncMetadata(): SyncMetadataEntity? = withContext(Dispatchers.IO) {
        syncMetadataDao?.getMetadata("GLOBAL_SYNC")
    }

    suspend fun getSyncMetadataForKey(cacheKey: String): SyncMetadataEntity? = withContext(Dispatchers.IO) {
        syncMetadataDao?.getMetadata(cacheKey)
    }

    suspend fun saveSummaryJson(cacheKey: String, payloadJson: String) = withContext(Dispatchers.IO) {
        val dao = cachedSummaryDao ?: return@withContext
        if (payloadJson.isBlank()) return@withContext
        dao.upsert(
            CachedSummaryEntity(
                cacheKey = cacheKey,
                payloadJson = payloadJson,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getSummaryJsonOnce(cacheKey: String): String? = withContext(Dispatchers.IO) {
        cachedSummaryDao?.getSummaryOnce(cacheKey)?.payloadJson
    }

    fun observeSummaryJson(cacheKey: String): Flow<String?> {
        return cachedSummaryDao?.observeSummary(cacheKey)?.map { it?.payloadJson } ?: emptyFlow()
    }

    data class CustomerMonthlyHistoryResult(
        val kolek: Map<Int, String> = emptyMap(),
        val tunggakan: Map<Int, Double?> = emptyMap(),
        val os: Map<Int, Double?> = emptyMap()
    )

    suspend fun saveMonthlyHistory(
        month: Int,
        kolekMap: Map<String, String>,
        tunggakanMap: Map<String, Double>,
        osMap: Map<String, Double> = emptyMap()
    ) {
        val dao = monthlyHistoryDao ?: return
        if (month !in 1..24 || (kolekMap.isEmpty() && tunggakanMap.isEmpty() && osMap.isEmpty())) return

        val entities = withContext(Dispatchers.Default) {
            val allKeys = LinkedHashSet<String>(kolekMap.size + tunggakanMap.size + osMap.size)
            allKeys.addAll(kolekMap.keys)
            allKeys.addAll(tunggakanMap.keys)
            allKeys.addAll(osMap.keys)

            allKeys.mapNotNull { key ->
                if (key.isBlank()) return@mapNotNull null
                MonthlyHistoryEntity(
                    month = month,
                    accountKey = key,
                    kolek = kolekMap[key].orEmpty(),
                    tunggakan = tunggakanMap[key],
                    osPinjaman = osMap[key]
                )
            }
        }
        if (entities.isEmpty()) return

        withContext(Dispatchers.IO) {
            dao.replaceMonth(month, entities)
            syncMetadataDao?.upsert(
                SyncMetadataEntity(
                    cacheKey = "MONTHLY_HISTORY_$month",
                    lastSyncedAt = System.currentTimeMillis(),
                    rowCount = entities.size,
                    label = "LW321_M_$month"
                )
            )
        }
    }

    suspend fun getMonthlyHistoryMapsOnce(month: Int): SpreadsheetService.MonthlyLw321Maps =
        withContext(Dispatchers.IO) {
            val dao = monthlyHistoryDao ?: return@withContext SpreadsheetService.MonthlyLw321Maps()
            if (month !in 1..24) return@withContext SpreadsheetService.MonthlyLw321Maps()
            val rows = dao.getHistoryByMonthOnce(month)
            if (rows.isEmpty()) return@withContext SpreadsheetService.MonthlyLw321Maps()
            val kolekMap = HashMap<String, String>(rows.size)
            val tgkMap = HashMap<String, Double>(rows.size)
            val osMap = HashMap<String, Double>(rows.size)
            rows.forEach { row ->
                if (row.kolek.isNotBlank()) {
                    kolekMap[row.accountKey] = row.kolek
                }
                if (row.tunggakan != null) {
                    tgkMap[row.accountKey] = row.tunggakan
                }
                if (row.osPinjaman != null) {
                    osMap[row.accountKey] = row.osPinjaman
                }
            }
            SpreadsheetService.MonthlyLw321Maps(kolekMap, tgkMap, osMap)
        }

    suspend fun getCustomerMonthlyHistoryOnce(
        keys: List<String>
    ): CustomerMonthlyHistoryResult = withContext(Dispatchers.IO) {
        val dao = monthlyHistoryDao ?: return@withContext CustomerMonthlyHistoryResult()
        val cleanedKeys = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanedKeys.isEmpty()) return@withContext CustomerMonthlyHistoryResult()

        val rows = dao.getHistoryForAccountKeysOnce(cleanedKeys)
        if (rows.isEmpty()) return@withContext CustomerMonthlyHistoryResult()

        val byMonth = rows.groupBy { it.month }
        val kolekResult = HashMap<Int, String>()
        val tgkResult = HashMap<Int, Double?>()
        val osResult = HashMap<Int, Double?>()

        byMonth.forEach { (month, monthRows) ->
            for (k in cleanedKeys) {
                val match = monthRows.firstOrNull { it.accountKey == k }
                if (match != null) {
                    if (match.kolek.isNotBlank() && !kolekResult.containsKey(month)) {
                        kolekResult[month] = match.kolek
                    }
                    if (match.tunggakan != null && !tgkResult.containsKey(month)) {
                        tgkResult[month] = match.tunggakan
                    }
                    if (match.osPinjaman != null && !osResult.containsKey(month)) {
                        osResult[month] = match.osPinjaman
                    }
                }
            }
        }
        CustomerMonthlyHistoryResult(kolekResult, tgkResult, osResult)
    }

    suspend fun getCachedHistoryMonthsOnce(): Set<Int> = withContext(Dispatchers.IO) {
        monthlyHistoryDao?.getCachedMonthsOnce()?.toSet() ?: emptySet()
    }

    suspend fun getCachedHistoryMonthsWithOsOnce(): Set<Int> = withContext(Dispatchers.IO) {
        monthlyHistoryDao?.getCachedMonthsWithOsOnce()?.toSet() ?: emptySet()
    }

    suspend fun getMonthlyHistorySyncTimestamps(): Map<Int, Long> = withContext(Dispatchers.IO) {
        val result = HashMap<Int, Long>(24)
        for (m in 1..24) {
            val meta = syncMetadataDao?.getMetadata("MONTHLY_HISTORY_$m")
            if (meta != null && meta.lastSyncedAt > 0L) {
                result[m] = meta.lastSyncedAt
            }
        }
        result
    }

    suspend fun clearMonthlyHistory(month: Int) = withContext(Dispatchers.IO) {
        if (month !in 1..24) return@withContext
        monthlyHistoryDao?.deleteMonth(month)
        customerDao.deleteAllByMenu("PERIOD_LW321_ALL_$month")
        syncMetadataDao?.upsert(
            SyncMetadataEntity(
                cacheKey = "MONTHLY_HISTORY_$month",
                lastSyncedAt = 0L,
                rowCount = 0,
                label = "LW321_M_$month"
            )
        )
    }

    suspend fun getCustomersCount(menuType: String): Int = withContext(Dispatchers.IO) {
        customerDao.getCustomersCount(menuType)
    }

    suspend fun getTotalCustomersCount(): Int = withContext(Dispatchers.IO) {
        customerDao.getCustomersCount("INTRAKOMP") + customerDao.getCustomersCount("EKSTRAKOMP")
    }

    suspend fun getCachedPeriodCustomers(periodMenuType: String): List<CustomerEntity> =
        withContext(Dispatchers.IO) {
            customerDao.getCustomersByMenuOnce(periodMenuType)
        }

    suspend fun savePeriodCustomers(
        periodMenuType: String,
        customers: List<CustomerEntity>
    ) {
        if (customers.isEmpty()) return
        val tagged = withContext(Dispatchers.Default) {
            customers.map { it.copy(id = 0, menuType = periodMenuType) }
        }
        withContext(Dispatchers.IO) {
            customerDao.refreshCustomers(periodMenuType, tagged)
            syncMetadataDao?.upsert(
                SyncMetadataEntity(
                    cacheKey = periodMenuType,
                    lastSyncedAt = System.currentTimeMillis(),
                    rowCount = tagged.size,
                    label = periodMenuType
                )
            )
        }
    }

    suspend fun clearPeriodCustomers(periodMenuType: String) = withContext(Dispatchers.IO) {
        customerDao.deleteAllByMenu(periodMenuType)
    }

    suspend fun copyPeriodToMenu(
        periodMenuType: String,
        targetMenuType: String = "INTRAKOMP"
    ): Boolean {
        val (cachedPeriod, existingTarget) = withContext(Dispatchers.IO) {
            customerDao.getCustomersByMenuOnce(periodMenuType) to customerDao.getCustomersByMenuOnce(targetMenuType)
        }
        if (cachedPeriod.isEmpty()) return false

        val normalized = withContext(Dispatchers.Default) {
            val byRek = HashMap<String, CustomerEntity>(existingTarget.size)
            val byCif = HashMap<String, CustomerEntity>(existingTarget.size)
            existingTarget.forEach { item ->
                val rekKey = item.noRekening.filter { it.isDigit() }.ifBlank { item.noRekening.trim() }
                if (rekKey.isNotBlank()) byRek[rekKey] = item
                val cifKey = item.cif.trim().uppercase()
                if (cifKey.isNotBlank()) byCif[cifKey] = item
            }

            cachedPeriod.map { item ->
                val rekKey = item.noRekening.filter { it.isDigit() }.ifBlank { item.noRekening.trim() }
                val cifKey = item.cif.trim().uppercase()
                val match = byRek[rekKey] ?: byCif[cifKey]
                item.copy(
                    id = 0,
                    menuType = targetMenuType,
                    alamat = item.alamat.ifBlank { match?.alamat ?: "" },
                    kolekBlnLalu = item.kolekBlnLalu.ifBlank { match?.kolekBlnLalu ?: "" },
                    extraColumns = if (item.extraColumns.contains("Desa::") || item.extraColumns.contains("No HP")) {
                        item.extraColumns
                    } else {
                        match?.extraColumns?.takeIf { it.isNotBlank() } ?: item.extraColumns
                    }
                )
            }
        }
        withContext(Dispatchers.IO) {
            customerDao.refreshCustomers(targetMenuType, normalized)
        }
        return true
    }

    suspend fun saveDi319Rows(rows: List<Di319Row>) = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext
        val dao = di319Dao ?: return@withContext
        dao.replaceAll(rows.map { it.toEntity() })
        val now = System.currentTimeMillis()
        syncMetadataDao?.upsert(
            SyncMetadataEntity(
                cacheKey = "SIMPANAN",
                lastSyncedAt = now,
                rowCount = rows.size,
                label = "DI319"
            )
        )
        syncMetadataDao?.upsert(
            SyncMetadataEntity(
                cacheKey = "GLOBAL_SYNC",
                lastSyncedAt = now,
                rowCount = rows.size,
                label = "DI319"
            )
        )
    }

    suspend fun getCachedDi319RowsOnce(): List<Di319Row> = withContext(Dispatchers.IO) {
        di319Dao?.getAllDi319RowsOnce()?.map { it.toDi319Row() } ?: emptyList()
    }

    suspend fun updateGlobalSyncMetadata(rowCount: Int, label: String) = withContext(Dispatchers.IO) {
        syncMetadataDao?.upsert(
            SyncMetadataEntity(
                cacheKey = "GLOBAL_SYNC",
                lastSyncedAt = System.currentTimeMillis(),
                rowCount = rowCount,
                label = label
            )
        )
    }

    /**
     * Clear all data for a menuType.
     */
    suspend fun clearData(menuType: String) = withContext(Dispatchers.IO) {
        customerDao.refreshCustomers(menuType, emptyList())
    }

    /**
     * Refresh data from Google Sheets CSV, saving non-empty results into Room cache.
     * Downloads run concurrently via Deferred in SpreadsheetService, CPU parsing/normalization on Dispatchers.Default,
     * and Room persistence on Dispatchers.IO.
     */
    suspend fun refreshData(
        menuType: String,
        customUrl: String? = null,
        previousMonthUrl: String? = null,
        lw321DatabaseUrl: String? = null,
        kelolaanDatabaseUrl: String? = null,
        lw325DailyUrl: String? = null,
        offlineTargetContent: String? = null,
        offlinePreviousMonthContent: String? = null,
        offlineLw321Content: String? = null,
        offlineKelolaanContent: String? = null,
        offlineLw325DailyContent: String? = null
    ): Result<Unit> {
        return try {
            val list = SpreadsheetService.fetchCustomers(
                menuType,
                customUrl,
                previousMonthUrl,
                lw321DatabaseUrl,
                kelolaanDatabaseUrl,
                lw325DailyUrl,
                offlineTargetContent,
                offlinePreviousMonthContent,
                offlineLw321Content,
                offlineKelolaanContent,
                offlineLw325DailyContent
            )
            if (list.isNotEmpty()) {
                val normalizedList = withContext(Dispatchers.Default) {
                    list.map { it.copy(id = 0, menuType = menuType) }
                }
                withContext(Dispatchers.IO) {
                    customerDao.refreshCustomers(menuType, normalizedList)
                    val now = System.currentTimeMillis()
                    syncMetadataDao?.upsert(
                        SyncMetadataEntity(
                            cacheKey = menuType,
                            lastSyncedAt = now,
                            rowCount = normalizedList.size,
                            label = menuType
                        )
                    )
                    syncMetadataDao?.upsert(
                        SyncMetadataEntity(
                            cacheKey = "GLOBAL_SYNC",
                            lastSyncedAt = now,
                            rowCount = normalizedList.size,
                            label = menuType
                        )
                    )
                }
                Result.success(Unit)
            } else {
                val cachedCount = withContext(Dispatchers.IO) { customerDao.getCustomersCount(menuType) }
                if (cachedCount > 0) {
                    Result.failure(
                        IllegalStateException("Koneksi internet terputus atau data kosong. Menampilkan $cachedCount data tersimpan.")
                    )
                } else {
                    Result.failure(
                        IllegalStateException("Tidak dapat memuat data dari server dan belum ada data cache tersimpan.")
                    )
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val cachedCount = withContext(Dispatchers.IO) { customerDao.getCustomersCount(menuType) }
            if (cachedCount > 0) {
                Result.failure(
                    IllegalStateException("Koneksi terputus (${e.localizedMessage ?: "offline"}). Menampilkan $cachedCount data cache terakhir.")
                )
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Reactive Flow wrapper around refreshData for progressive UI sync states.
     */
    fun refreshDataFlow(
        menuType: String,
        customUrl: String? = null,
        previousMonthUrl: String? = null,
        lw321DatabaseUrl: String? = null,
        kelolaanDatabaseUrl: String? = null,
        lw325DailyUrl: String? = null,
        offlineTargetContent: String? = null,
        offlinePreviousMonthContent: String? = null,
        offlineLw321Content: String? = null,
        offlineKelolaanContent: String? = null,
        offlineLw325DailyContent: String? = null
    ): Flow<SheetsSyncResource<Unit>> = flow {
        emit(SheetsSyncResource.Loading)
        val result = refreshData(
            menuType = menuType,
            customUrl = customUrl,
            previousMonthUrl = previousMonthUrl,
            lw321DatabaseUrl = lw321DatabaseUrl,
            kelolaanDatabaseUrl = kelolaanDatabaseUrl,
            lw325DailyUrl = lw325DailyUrl,
            offlineTargetContent = offlineTargetContent,
            offlinePreviousMonthContent = offlinePreviousMonthContent,
            offlineLw321Content = offlineLw321Content,
            offlineKelolaanContent = offlineKelolaanContent,
            offlineLw325DailyContent = offlineLw325DailyContent
        )
        result.fold(
            onSuccess = { emit(SheetsSyncResource.Success(Unit)) },
            onFailure = { err ->
                val hasCached = withContext(Dispatchers.IO) { customerDao.getCustomersCount(menuType) > 0 }
                emit(SheetsSyncResource.Error(err, cachedAvailable = hasCached))
            }
        )
    }.flowOn(Dispatchers.IO)

    /**
     * Check if initial seeding is needed.
     */
    suspend fun seedMockIfEmpty(menuType: String) = withContext(Dispatchers.IO) {
        val current = customerDao.getCustomersByMenu(menuType).first()
        if (current.isEmpty()) {
            val mock = SpreadsheetService.getRealisticMockData(menuType)
            customerDao.refreshCustomers(menuType, mock)
        }
    }

    /**
     * Get Daily information mapping.
     */
    suspend fun getDailyInfo(
        url: String?,
        offlineContent: String? = null
    ): Map<String, CustomerEntity> {
        return try {
            SpreadsheetService.fetchDailyInfo(url, offlineContent)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyMap()
        }
    }

    /**
     * Flow-based Daily information stream running off the main thread.
     */
    fun fetchDailyInfoFlow(
        url: String?,
        offlineContent: String? = null
    ): Flow<Map<String, CustomerEntity>> = flow {
        emit(getDailyInfo(url, offlineContent))
    }.flowOn(Dispatchers.IO)

    /**
     * Fetch DI319 savings accounts asynchronously.
     */
    suspend fun getDi319Data(
        url: String?,
        offlineContent: String? = null
    ): List<Di319Row> {
        return try {
            SpreadsheetService.fetchDi319Data(url, offlineContent)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyList()
        }
    }

    /**
     * Flow-based DI319 savings stream, automatically falling back to Room cache when offline/empty.
     */
    fun fetchDi319DataFlow(
        url: String?,
        offlineContent: String? = null
    ): Flow<SheetsSyncResource<List<Di319Row>>> = flow {
        emit(SheetsSyncResource.Loading)
        val rows = getDi319Data(url, offlineContent)
        if (rows.isNotEmpty()) {
            saveDi319Rows(rows)
            emit(SheetsSyncResource.Success(rows, fromCache = false))
        } else {
            val cached = getCachedDi319RowsOnce()
            if (cached.isNotEmpty()) {
                emit(SheetsSyncResource.Success(cached, fromCache = true))
            } else {
                emit(SheetsSyncResource.Error(IllegalStateException("Gagal memuat data Simpanan DI319."), cachedAvailable = false))
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Get LW325 Daily information mapping for Update Pokok.
     */
    suspend fun getLw325DailyInfo(
        url: String?,
        offlineContent: String? = null
    ): Map<String, Double> {
        return try {
            SpreadsheetService.fetchLw325DailyInfo(url, offlineContent)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyMap()
        }
    }

    /**
     * Get LW325 Daily parsed customers list (for Dashboard Nasabah DH New).
     */
    suspend fun getLw325DailyCustomers(
        url: String?,
        offlineContent: String? = null,
        lw321DatabaseUrl: String? = null,
        offlineLw321Content: String? = null
    ): List<CustomerEntity> {
        return try {
            SpreadsheetService.fetchLw325DailyCustomers(
                url = url,
                offlineContent = offlineContent,
                lw321DatabaseUrl = lw321DatabaseUrl,
                offlineLw321Content = offlineLw321Content
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyList()
        }
    }

    fun fetchLw325DailyCustomersFlow(
        url: String?,
        offlineContent: String? = null,
        lw321DatabaseUrl: String? = null,
        offlineLw321Content: String? = null
    ): Flow<List<CustomerEntity>> = flow {
        emit(
            getLw325DailyCustomers(
                url = url,
                offlineContent = offlineContent,
                lw321DatabaseUrl = lw321DatabaseUrl,
                offlineLw321Content = offlineLw321Content
            )
        )
    }.flowOn(Dispatchers.IO)

    suspend fun getLw321MonthlyKolekAndTunggakanMaps(
        url: String?,
        offlineContent: String? = null
    ): SpreadsheetService.MonthlyLw321Maps {
        return try {
            SpreadsheetService.fetchLw321MonthlyKolekAndTunggakanMaps(url, offlineContent)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            SpreadsheetService.MonthlyLw321Maps()
        }
    }

    fun fetchMonthlyKolekStream(
        monthSources: Map<Int, Pair<String?, String?>>,
        concurrency: Int = 4
    ): Flow<Pair<Int, SpreadsheetService.MonthlyLw321Maps>> {
        return SpreadsheetService.fetchMonthlyKolekStream(monthSources, concurrency)
    }

    suspend fun getCollectionReport(
        url: String?,
        offlineContent: String? = null
    ): List<CollectionReportInfo> {
        return try {
            SpreadsheetService.fetchCollectionReport(url, offlineContent)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyList()
        }
    }

    suspend fun saveCollectionReportRows(rows: List<CollectionReportInfo>) = withContext(Dispatchers.Default) {
        if (rows.isEmpty()) return@withContext
        val arr = JSONArray()
        for (row in rows) {
            val obj = JSONObject()
            obj.put("r", row.noRekening)
            obj.put("a", row.activityToday)
            obj.put("l", row.lastTransaction)
            arr.put(obj)
        }
        saveSummaryJson("COLLECTION_REPORT_CACHE", arr.toString())
    }

    suspend fun getCachedCollectionReportRowsOnce(): List<CollectionReportInfo> = withContext(Dispatchers.Default) {
        val raw = getSummaryJsonOnce("COLLECTION_REPORT_CACHE") ?: return@withContext emptyList()
        if (raw.isBlank()) return@withContext emptyList()
        try {
            val arr = JSONArray(raw)
            val result = ArrayList<CollectionReportInfo>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val rek = obj.optString("r", "")
                if (rek.isNotBlank()) {
                    result.add(
                        CollectionReportInfo(
                            noRekening = rek,
                            activityToday = obj.optString("a", ""),
                            lastTransaction = obj.optString("l", "")
                        )
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun fetchCollectionReportFlow(
        url: String?,
        offlineContent: String? = null
    ): Flow<SheetsSyncResource<List<CollectionReportInfo>>> = flow {
        emit(SheetsSyncResource.Loading)
        val rows = getCollectionReport(url, offlineContent)
        if (rows.isNotEmpty()) {
            saveCollectionReportRows(rows)
            emit(SheetsSyncResource.Success(rows, fromCache = false))
        } else {
            val cached = getCachedCollectionReportRowsOnce()
            if (cached.isNotEmpty()) {
                emit(SheetsSyncResource.Success(cached, fromCache = true))
            } else {
                emit(SheetsSyncResource.Error(IllegalStateException("Data Collection Report kosong."), cachedAvailable = false))
            }
        }
    }.flowOn(Dispatchers.IO)
}
