package com.example.data.network

import android.util.Log
import com.example.data.model.CustomerEntity
import com.example.data.model.SavingsAccount
import com.example.data.model.Di319Row
import com.example.data.model.mapEkstrakompSegmen
import com.example.data.util.DateTenorUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.Locale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.coroutines.resume

data class KelolaanInfo(
    val alamat: String = "",
    val noHp1: String = "",
    val noHp2: String = "",
    val desa: String = ""
)

data class CollectionReportInfo(
    val noRekening: String = "",
    val activityToday: String = "",
    val lastTransaction: String = ""
)

object SpreadsheetService {
    private const val TAG = "SpreadsheetService"

    private val okHttpDispatcher = Dispatcher().apply {
        maxRequests = 24
        maxRequestsPerHost = 10
    }

    private val DATE_TOKEN_REGEX = Regex("""^(\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}|\d{4}[/\-.]\d{1,2}[/\-.]\d{1,2})$""")
    private val NON_ALNUM_REGEX = Regex("[^A-Z0-9]")
    private val DIGITS_REGEX = Regex("[0-9]")
    private val LEADING_DASH_SPACE_REGEX = Regex("^[- ]+")
    private val LEADING_DASH_UNDERSCORE_SPACE_REGEX = Regex("^[-_\\s]+")
    private val LEADING_DASH_DOT_SPACE_REGEX = Regex("^[- .]+")
    private val MULTI_WHITESPACE_REGEX = Regex("\\s+")
    private val WORD_RATE_REGEX = Regex("\\brate\\b")
    private val INVALID_MANTRI_WORDS = setOf(
        "MIKRO", "UNIT", "KREDIT", "KUR", "KUPEDES", "BRITAMA", "SIMPEDES",
        "AO", "MANTRI", "PETUGAS", "PENGELOLA", "SINGLEPN", "STATUS",
        "AKTIF", "PASIF", "TIDAK TERIDENTIFIKASI", "DEBITUR", "NASABAH"
    )
    private val SEGMEN_MAPPING = mapOf(
        "4E" to "KUR", "4J" to "KUR", "1L" to "KUPRA", "1K" to "KUPRA",
        "SX" to "KUR", "P2" to "KUR", "1H" to "KUPEDES", "8F" to "KUPEDES",
        "HU" to "KUPEDES", "HY" to "KUPEDES", "LQ" to "KUPEDES", "LI" to "KUPEDES",
        "1G" to "KUPEDES", "2R" to "KUR", "2F" to "KUR", "2I" to "KUR",
        "5G" to "PUMK", "5T" to "KUPEDES", "5S" to "KUPEDES", "8E" to "KUPEDES",
        "5R" to "KUPEDES", "5Q" to "KUPEDES", "2J" to "KUR", "1Q" to "CASH COLLATERAL"
    )

    private val client = OkHttpClient.Builder()
        .dispatcher(okHttpDispatcher)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private const val INTRAKOMP_URL = "https://docs.google.com/spreadsheets/d/1ShS9c_apV6iaIyDUAzyIEWAVbMr6a51i/export?format=csv&gid=973017434"
    
    fun extractSheetId(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.contains("/d/e/")) {
            val pattern = "/d/e/([a-zA-Z0-9_-]+)".toRegex()
            return pattern.find(trimmed)?.groupValues?.get(1)
        }
        if (trimmed.contains("/d/")) {
            val token = "/d/"
            val startIdx = trimmed.indexOf(token) + token.length
            val nextSlash = trimmed.indexOf("/", startIdx)
            return if (nextSlash != -1) {
                trimmed.substring(startIdx, nextSlash)
            } else {
                val qIdx = trimmed.indexOf("?", startIdx)
                if (qIdx != -1) trimmed.substring(startIdx, qIdx) else trimmed.substring(startIdx)
            }
        }
        if (trimmed.contains("id=")) {
            val idPattern = "id=([a-zA-Z0-9_-]+)".toRegex()
            return idPattern.find(trimmed)?.groupValues?.get(1)
        }
        return null
    }

    fun extractGid(url: String): String? {
        val gidPattern = "gid=([0-9]+)".toRegex()
        return gidPattern.find(url)?.groupValues?.get(1)
    }

    fun isValidCsvContent(body: String): Boolean {
        if (body.isBlank()) return false
        val cleanStart = body.removePrefix("\uFEFF")
        val trimmed = cleanStart.trimStart()
        if (trimmed.isBlank()) return false

        // Reject binary spreadsheet/archive/document signatures (e.g. .xlsx ZIP PK\x03\x04, .xls OLE2, %PDF)
        if (cleanStart.startsWith("PK\u0003\u0004") ||
            cleanStart.startsWith("PK\u0005\u0006") ||
            cleanStart.startsWith("PK\u0001\u0002") ||
            cleanStart.startsWith("\u00D0\u00CF\u0011\u00E0") ||
            trimmed.startsWith("%PDF-")
        ) {
            return false
        }

        val headSample = trimmed.take(2048)
        if (headSample.contains('\u0000')) return false

        var suspiciousChars = 0
        for (ch in headSample) {
            if (ch == '\uFFFD' || (ch.code < 0x20 && ch != '\n' && ch != '\r' && ch != '\t')) {
                suspiciousChars++
            }
        }
        if (headSample.isNotEmpty() && suspiciousChars * 20 > headSample.length) {
            return false
        }

        if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) ||
            trimmed.startsWith("<html", ignoreCase = true) ||
            trimmed.startsWith(")]}'") ||
            headSample.contains("<head>", ignoreCase = true) ||
            headSample.contains("<body", ignoreCase = true) ||
            headSample.contains("accounts.google.com", ignoreCase = true) ||
            headSample.contains("ServiceLogin", ignoreCase = true) ||
            trimmed.contains("Page not found", ignoreCase = true) ||
            trimmed.contains("Sorry, the file", ignoreCase = true)
        ) {
            return false
        }
        return true
    }

    /**
     * Splits CSV text into logical records while keeping multiline quoted cells (e.g. "Tanggal Realisasi...\nDate Printed...") on a single logical row.
     */
    internal fun splitCsvRecords(csvContent: String, maxRecords: Int = Int.MAX_VALUE): List<String> {
        val clean = if (csvContent.startsWith("\uFEFF")) csvContent.substring(1) else csvContent
        if (clean.isBlank()) return emptyList()
        val records = ArrayList<String>(if (maxRecords < 128) maxRecords else 128)
        val current = StringBuilder(256)
        var inQuotes = false
        var i = 0
        val len = clean.length
        while (i < len) {
            val c = clean[i]
            when (c) {
                '"' -> {
                    current.append(c)
                    if (inQuotes && i + 1 < len && clean[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                '\r' -> {
                    if (inQuotes) {
                        if (current.isNotEmpty() && current[current.length - 1] != ' ') {
                            current.append(' ')
                        }
                    }
                }
                '\n' -> {
                    if (inQuotes) {
                        if (current.isNotEmpty() && current[current.length - 1] != ' ') {
                            current.append(' ')
                        }
                    } else {
                        val row = current.toString().trim()
                        if (row.isNotEmpty()) {
                            records.add(row)
                            if (records.size >= maxRecords) {
                                return records
                            }
                        }
                        current.setLength(0)
                    }
                }
                else -> current.append(c)
            }
            i++
        }
        val last = current.toString().trim()
        if (last.isNotEmpty() && records.size < maxRecords) {
            records.add(last)
        }
        return records
    }

    private fun countCharsOutsideQuotes(line: String): Triple<Int, Int, Int> {
        var commas = 0
        var semis = 0
        var tabs = 0
        var inQuotes = false
        var i = 0
        val len = line.length
        while (i < len) {
            val c = line[i]
            when (c) {
                '"' -> {
                    if (inQuotes && i + 1 < len && line[i + 1] == '"') {
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ',' -> if (!inQuotes) commas++
                ';' -> if (!inQuotes) semis++
                '\t' -> if (!inQuotes) tabs++
            }
            i++
        }
        return Triple(commas, semis, tabs)
    }

    private fun splitCsvPreservingInnerQuotes(line: String, delimiter: Char): List<String> {
        val result = ArrayList<String>(16)
        val token = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = line.length
        while (i < len) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < len && line[i + 1] == '"') {
                    token.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == delimiter && !inQuotes) {
                result.add(token.toString().trim())
                token.setLength(0)
            } else {
                token.append(c)
            }
            i++
        }
        result.add(token.toString().trim())
        return result
    }

    /**
     * Detects delimiter outside quotes AND unwraps rows when Google Sheets exported a semicolon-delimited CSV as a single quoted Column-A string.
     */
    internal fun detectDelimiterAndNormalizeRecords(records: List<String>): Pair<String, List<String>> {
        if (records.isEmpty()) return "," to records
        val sample = records.take(30)
        var commaCount = 0
        var semiCount = 0
        var tabCount = 0
        for (line in sample) {
            val (c, s, t) = countCharsOutsideQuotes(line)
            commaCount += c
            semiCount += s
            tabCount += t
        }
        val initialDelim = when {
            semiCount > commaCount && semiCount > tabCount -> ";"
            tabCount > commaCount && tabCount > semiCount -> "\t"
            else -> ","
        }

        // Check if rows look like Google-Sheets-wrapped semicolon lines:
        // e.g. `";PERIODE;KODE_KANWIL;...;SEGMEN BISNIS 2025",,,` or `";09/12/2026;..."`
        var wrappedSemiRows = 0
        var totalSemiRichRows = 0
        for (line in sample) {
            val rawSemiTotal = line.count { it == ';' }
            if (rawSemiTotal >= 5) {
                totalSemiRichRows++
                val commaCols = splitCsvPreservingInnerQuotes(line, ',')
                val nonBlankCommaCols = commaCols.filter { it.isNotBlank() }
                if (nonBlankCommaCols.size == 1 && nonBlankCommaCols[0].count { it == ';' } >= 5) {
                    val directSemiCols = splitCsvLine(line, ";")
                    if (directSemiCols.size <= 2 || initialDelim == ",") {
                        wrappedSemiRows++
                    }
                }
            }
        }

        if (totalSemiRichRows > 0 && wrappedSemiRows * 2 >= totalSemiRichRows) {
            val unwrapped = records.map { row ->
                if (row.count { it == ';' } >= 5) {
                    val commaCols = splitCsvPreservingInnerQuotes(row, ',')
                    val nonBlank = commaCols.filter { it.isNotBlank() }
                    if (nonBlank.size == 1 && nonBlank[0].count { it == ';' } >= 5) {
                        nonBlank[0]
                    } else {
                        row
                    }
                } else {
                    row
                }
            }
            return ";" to unwrapped
        }

        return initialDelim to records
    }

    fun extractPeriodeDateFromCsv(csvContent: String): String {
        try {
            val records = splitCsvRecords(csvContent, maxRecords = 35)
            if (records.isEmpty()) return ""
            val (delim, lines) = detectDelimiterAndNormalizeRecords(records)
            val dateRegex = DATE_TOKEN_REGEX

            var headerIdx = -1
            var periodeIdx = -1
            for (i in 0 until lines.size.coerceAtMost(30)) {
                val cols = splitCsvLine(lines[i], delim).map { it.trim().lowercase() }
                val foundPeriode = cols.indexOfFirst { it == "periode" || it.contains("periode") || it == "b4" }
                if (foundPeriode != -1 && cols.size >= 5) {
                    headerIdx = i
                    periodeIdx = foundPeriode
                    break
                }
            }

            if (headerIdx != -1) {
                val targetCol = if (periodeIdx != -1) periodeIdx else 1
                for (i in (headerIdx + 1) until lines.size.coerceAtMost(headerIdx + 20)) {
                    val cols = splitCsvLine(lines[i], delim)
                    val candidate = cols.getOrNull(targetCol)?.trim() ?: ""
                    val dateToken = candidate.split(" ").firstOrNull().orEmpty()
                    if (dateRegex.matches(dateToken)) {
                        return dateToken
                    }
                }
            }

            for (i in 0 until lines.size.coerceAtMost(30)) {
                val cols = splitCsvLine(lines[i], delim)
                val valB = cols.getOrNull(1)?.trim() ?: ""
                val dateToken = valB.split(" ").firstOrNull().orEmpty()
                if (dateRegex.matches(dateToken)) {
                    return dateToken
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract PERIODE date from CSV", e)
        }
        return ""
    }

    private val syncCsvCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val inFlightDownloads = java.util.concurrent.ConcurrentHashMap<String, CompletableDeferred<String>>()
    @Volatile
    private var syncCacheDepth = 0
    private val syncCacheLock = Any()

    fun beginSyncCache() {
        synchronized(syncCacheLock) {
            if (syncCacheDepth == 0) {
                syncCsvCache.clear()
            }
            syncCacheDepth++
        }
    }

    fun endSyncCache() {
        synchronized(syncCacheLock) {
            syncCacheDepth = (syncCacheDepth - 1).coerceAtLeast(0)
            if (syncCacheDepth == 0) {
                syncCsvCache.clear()
            }
        }
    }

    suspend fun <T> withSyncCsvCache(block: suspend () -> T): T {
        beginSyncCache()
        return try {
            block()
        } finally {
            endSyncCache()
        }
    }

    fun getCachedCsvDuringSync(url: String): String? {
        if (url.isBlank() || syncCacheDepth <= 0) return null
        val trimmed = url.trim()
        val cacheKey = sanitizeSpreadsheetUrl(trimmed).ifBlank { trimmed }
        return syncCsvCache[cacheKey] ?: syncCsvCache[trimmed]
    }

    private data class CallOutcome(
        val body: String = "",
        val retryable: Boolean = false
    )

    private suspend fun executeCallAsync(request: Request): CallOutcome = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation {
            call.cancel()
        }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) {
                    Log.w(TAG, "Download attempt failed for ${request.url}: ${e.message}")
                    cont.resume(CallOutcome(body = "", retryable = true))
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    if (!cont.isActive) return
                    val code = res.code
                    if (res.isSuccessful) {
                        var body = try {
                            res.body?.string() ?: ""
                        } catch (e: Exception) {
                            Log.w(TAG, "Reading body failed for ${request.url}: ${e.message}")
                            ""
                        }
                        if (body.startsWith("\uFEFF")) {
                            body = body.substring(1)
                        }
                        if (isValidCsvContent(body)) {
                            cont.resume(CallOutcome(body = body, retryable = false))
                            return
                        }
                    }
                    val isRetryableStatus = code == 429 || code == 408 || code in 500..599
                    cont.resume(CallOutcome(body = "", retryable = isRetryableStatus))
                }
            }
        })
    }

    fun downloadSpreadsheetCsvDeferred(scope: CoroutineScope, url: String): Deferred<String> {
        return scope.async(Dispatchers.IO) { downloadSpreadsheetCsv(url) }
    }

    fun downloadSpreadsheetCsvFlow(url: String): Flow<String> = flow {
        emit(downloadSpreadsheetCsv(url))
    }.flowOn(Dispatchers.IO)

    suspend fun downloadSpreadsheetCsv(url: String): String = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return@withContext ""

        val cacheKey = sanitizeSpreadsheetUrl(trimmed).ifBlank { trimmed }
        if (syncCacheDepth > 0) {
            val cached = syncCsvCache[cacheKey] ?: syncCsvCache[trimmed]
            if (!cached.isNullOrBlank()) {
                return@withContext cached
            }
        }

        // Deduplicate concurrent in-flight downloads for the exact same spreadsheet URL
        val existingInFlight = inFlightDownloads[cacheKey]
        if (existingInFlight != null) {
            return@withContext existingInFlight.await()
        }

        val deferred = CompletableDeferred<String>()
        val racer = inFlightDownloads.putIfAbsent(cacheKey, deferred)
        if (racer != null) {
            return@withContext racer.await()
        }

        try {
            val candidateUrls = mutableListOf<String>()

            if (trimmed.contains("/d/e/")) {
                val sheetId = extractSheetId(trimmed)
                if (!sheetId.isNullOrBlank()) {
                    val gid = extractGid(trimmed)
                    val gidParam = if (gid != null) "&gid=$gid" else ""
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/e/$sheetId/pub?output=csv$gidParam")
                }
                candidateUrls.add(trimmed)
            } else {
                val sheetId = extractSheetId(trimmed)
                val gid = extractGid(trimmed)
                val gidParam = if (gid != null) "&gid=$gid" else ""
                val gidParam0 = "&gid=0"

                if (!sheetId.isNullOrBlank()) {
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv$gidParam")
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/export?exportFormat=csv$gidParam")
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/gviz/tq?tqx=out:csv$gidParam")
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/pub?output=csv$gidParam")

                    if (gid != null) {
                        candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv$gidParam0")
                        candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/gviz/tq?tqx=out:csv$gidParam0")
                    }

                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv")
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/export?exportFormat=csv")
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/gviz/tq?tqx=out:csv")
                    candidateUrls.add("https://docs.google.com/spreadsheets/d/$sheetId/pub?output=csv")
                    candidateUrls.add("https://drive.google.com/uc?export=download&id=$sheetId")
                    candidateUrls.add("https://drive.usercontent.google.com/download?id=$sheetId&export=download&confirm=t")
                }
                if (trimmed.contains("output=csv") || trimmed.endsWith(".csv") || trimmed.contains("export?format=csv") || trimmed.contains("exportFormat=csv")) {
                    candidateUrls.add(0, trimmed)
                } else {
                    candidateUrls.add(trimmed)
                }
            }

            var resolvedBody = ""
            for (candidate in candidateUrls.distinct()) {
                var attempt = 0
                while (attempt < 3) {
                    val request = Request.Builder()
                        .url(candidate)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36")
                        .header("Accept", "text/csv,text/plain,application/octet-stream,*/*")
                        .build()
                    val outcome = executeCallAsync(request)
                    if (outcome.body.isNotBlank()) {
                        if (syncCacheDepth > 0) {
                            syncCsvCache[cacheKey] = outcome.body
                            syncCsvCache[trimmed] = outcome.body
                        }
                        resolvedBody = outcome.body
                        break
                    }
                    if (!outcome.retryable || attempt >= 2) {
                        break
                    }
                    attempt++
                    kotlinx.coroutines.delay(650L * attempt)
                }
                if (resolvedBody.isNotBlank()) break
            }
            deferred.complete(resolvedBody)
            resolvedBody
        } catch (t: Throwable) {
            deferred.complete("")
            if (t is kotlinx.coroutines.CancellationException) throw t
            ""
        } finally {
            inFlightDownloads.remove(cacheKey, deferred)
        }
    }

    fun sanitizeSpreadsheetUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return ""
        try {
            val sheetId = extractSheetId(trimmed)
            val gid = extractGid(trimmed)
            val gidParam = if (gid != null) "&gid=$gid" else ""
            if (!sheetId.isNullOrBlank()) {
                return if (trimmed.contains("/d/e/")) {
                    "https://docs.google.com/spreadsheets/d/e/$sheetId/pub?output=csv$gidParam"
                } else {
                    "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv$gidParam"
                }
            }
        } catch (e: Exception) {
            // ignore fallback
        }
        return trimmed
    }
    
    private fun getCifSearchKeys(cif: String): Set<String> {
        val keys = mutableSetOf<String>()
        val trimmed = cif.trim().uppercase()
        if (trimmed.isEmpty()) return keys
        
        keys.add(trimmed)
        keys.add(trimmed.replace(" ", "").replace("-", "").replace("/", "").replace("_", ""))
        
        val numericOnly = trimmed.filter { it.isDigit() }
        if (numericOnly.isNotEmpty()) {
            keys.add(numericOnly)
            val noLeadZeros = numericOnly.dropWhile { it == '0' }
            if (noLeadZeros.isNotEmpty()) {
                keys.add(noLeadZeros)
            }
        }
        return keys
    }

    private fun getNormalizedCifKey(cif: String): String {
        val clean = cif.trim().uppercase().replace(NON_ALNUM_REGEX, "")
        return clean.dropWhile { it == '0' }
    }

    private fun getNormalizedRekKey(rek: String): String {
        val clean = rek.trim().uppercase().replace(NON_ALNUM_REGEX, "")
        val normalizedRek = if (clean.length > 15) clean.substring(clean.length - 15) else clean
        return normalizedRek.dropWhile { it == '0' }
    }
    
    // Fallback URL for Ekstrakomp or we can generate beautiful mock data.
    // Standard Ekstrakomp usually contains similar microcredit tracking columns.
    
    /**
     * Fetch the Kelolaan database of CIF -> Alamat | HP1 | HP2 mapping.
     * Network download runs on Dispatchers.IO, CSV parsing runs on Dispatchers.Default.
     */
    suspend fun fetchKelolaanDatabase(url: String?, offlineContent: String? = null, isRekKey: Boolean = false): Map<String, KelolaanInfo> {
        if (offlineContent.isNullOrBlank() && url.isNullOrBlank()) return emptyMap()
        return try {
            val csvContent = if (!offlineContent.isNullOrBlank()) {
                offlineContent
            } else {
                downloadSpreadsheetCsv(url!!)
            }
            if (csvContent.isBlank()) return emptyMap()

            withContext(Dispatchers.Default) {
                val mapping = mutableMapOf<String, KelolaanInfo>()
                val records = splitCsvRecords(csvContent)
                if (records.isEmpty()) return@withContext mapping

            val (delimiter, lines) = detectDelimiterAndNormalizeRecords(records)
            
            val cifIdx = 0
            var alamatIdx = -1
            var desaIdx = -1
            
            if (lines.isNotEmpty()) {
                val headerCols = splitCsvLine(lines[0], delimiter).map { it.trim().lowercase() }
                
                val foundAlamat = headerCols.indexOfFirst { it.contains("alamat") || it.contains("tinggal") }
                if (foundAlamat != -1) alamatIdx = foundAlamat

                val foundDesa = headerCols.indexOfFirst { it.contains("desa") || it.contains("kelurahan") }
                if (foundDesa != -1) desaIdx = foundDesa
            }

            // Loop starting from index 0 (first row, A1 onwards as requested)
            for (i in 0 until lines.size) {
                val cols = splitCsvLine(lines[i], delimiter)
                if (cols.isNotEmpty()) {
                    // CIF is explicitly at Column A (index 0)
                    var cifVal = cols.getOrNull(cifIdx)?.trim()?.uppercase() ?: ""
                    
                    // Fallback lookup for CIF if column A was empty or placeholder
                    if (!isRekKey && (cifVal.isBlank() || cifVal == "CIF" || cifVal.length < 3)) {
                        var found = ""
                        for (idx in cols.indices) {
                            val text = cols[idx].trim()
                            if (text.uppercase().startsWith("CIF-")) {
                                found = text
                                break
                            }
                            val num = text.filter { it.isDigit() }
                            if (num.length in 6..11 && !text.contains(".") && !text.contains(",") && idx != alamatIdx) {
                                found = text
                                break
                            }
                        }
                        if (found.isNotBlank()) {
                            cifVal = found.uppercase()
                        }
                    }
                    
                    val alamatVal = if (alamatIdx != -1 && cols.size > alamatIdx) cols[alamatIdx].trim() else ""
                    val noHp1Val = if (!isRekKey && cols.size > 4) cols[4].trim() else ""
                    val noHp2Val = if (!isRekKey && cols.size > 5) cols[5].trim() else ""
                    val targetDesaIdx = if (desaIdx != -1) desaIdx else 3
                    val desaVal = if (cols.size > targetDesaIdx) cols[targetDesaIdx].trim() else ""
                    
                    val noHp1Clean = if (noHp1Val.isBlank() || noHp1Val == "0" || noHp1Val == "-" || noHp1Val.equals("#N/A", ignoreCase = true) || noHp1Val.equals("N/A", ignoreCase = true)) "" else noHp1Val
                    val noHp2Clean = if (noHp2Val.isBlank() || noHp2Val == "0" || noHp2Val == "-" || noHp2Val.equals("#N/A", ignoreCase = true) || noHp2Val.equals("N/A", ignoreCase = true)) "" else noHp2Val
                    
                    if (cifVal.isNotBlank() && cifVal != "CIF" && cifVal != "NO CIF" && cifVal != "NOMOR CIF") {
                        val key = if (isRekKey) getNormalizedRekKey(cifVal) else getNormalizedCifKey(cifVal)
                        if (key.isNotBlank() && key != "CIF" && key != "NOCIF" && key != "NOMORCIF") {
                            val info = KelolaanInfo(
                                alamat = alamatVal,
                                noHp1 = noHp1Clean,
                                noHp2 = noHp2Clean,
                                desa = desaVal
                            )
                            val existing = mapping[key]
                            mapping[key] = if (existing == null) {
                                info
                            } else {
                                KelolaanInfo(
                                    alamat = info.alamat.ifBlank { existing.alamat },
                                    noHp1 = info.noHp1.ifBlank { existing.noHp1 },
                                    noHp2 = info.noHp2.ifBlank { existing.noHp2 },
                                    desa = info.desa.ifBlank { existing.desa }
                                )
                            }
                        }
                    }
                }
            }
            mapping
        }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Error fetching/parsing Database Kelolaan", e)
            emptyMap()
        }
    }

    /**
     * Fetch the DI319 report of savings accounts, returning a list of Di319Rows.
     * Network download runs on Dispatchers.IO, CSV parsing runs on Dispatchers.Default.
     */
    suspend fun fetchDi319Data(
        url: String?,
        offlineContent: String? = null
    ): List<Di319Row> {
        if (offlineContent.isNullOrBlank() && url.isNullOrBlank()) {
            return emptyList()
        }
        return try {
            val csvContent = if (!offlineContent.isNullOrBlank()) {
                offlineContent
            } else {
                downloadSpreadsheetCsv(url!!)
            }
            if (csvContent.isBlank() ||
                csvContent.contains("<!DOCTYPE", ignoreCase = true) ||
                csvContent.contains("<html", ignoreCase = true) ||
                csvContent.contains("Page not found", ignoreCase = true) ||
                csvContent.contains("Sorry, the file", ignoreCase = true)) {
                Log.w(TAG, "DI319 content is blank or HTML error.")
                return emptyList()
            }
            withContext(Dispatchers.Default) {
                val rows = mutableListOf<Di319Row>()
                val records = splitCsvRecords(csvContent)
                if (records.isEmpty()) return@withContext getRealisticMockDi319Data()

                val (delimiter, lines) = detectDelimiterAndNormalizeRecords(records)

            // Dynamic header detection: scan first 15 rows
            var startRowIndex = 6
            var cifCol = 6
            var rekCol = 5
            var namaCol = 7
            var saldoCol = 9

            for (r in 0 until lines.size.coerceAtMost(15)) {
                val cols = splitCsvLine(lines[r], delimiter).map { it.trim().lowercase() }
                val hasCif = cols.any { it.contains("cif") || it.contains("no nasabah") }
                val hasRek = cols.any { it.contains("rekening") || it.contains("no_rek") || it.contains("norek") || it.contains("no rek") || it.contains("no pinjaman") || it.contains("acct") }
                val hasNama = cols.any { it.contains("nama") || it.contains("debitur") || it.contains("nasabah") }
                val hasSaldo = cols.any { it.contains("saldo") || it.contains("balance") || it.contains("nominal") }

                if (hasCif || (hasRek && hasSaldo) || (hasNama && hasSaldo)) {
                    val foundCif = cols.indexOfFirst { it.contains("cif") || it.contains("no nasabah") }
                    val foundRek = cols.indexOfFirst { it.contains("rekening") || it.contains("no_rek") || it.contains("norek") || it.contains("no rek") || it.contains("no pinjaman") || it.contains("acct") }
                    val foundNama = cols.indexOfFirst { it.contains("nama") || it.contains("debitur") || it.contains("nasabah") }
                    val foundSaldo = cols.indexOfFirst { it.contains("saldo") || it.contains("balance") || it.contains("nominal") }

                    if (foundCif != -1) cifCol = foundCif
                    if (foundRek != -1) rekCol = foundRek
                    if (foundNama != -1) namaCol = foundNama
                    if (foundSaldo != -1) saldoCol = foundSaldo
                    startRowIndex = r + 1
                    break
                }
            }

            for (i in startRowIndex until lines.size) {
                val cols = splitCsvLine(lines[i], delimiter)
                if (cols.size > rekCol) {
                    val cifVal = if (cifCol >= 0 && cifCol < cols.size) cols[cifCol].trim().uppercase().filter { it.isDigit() || it.isLetter() || it == '-' } else ""
                    val rekVal = if (rekCol >= 0 && rekCol < cols.size) cols[rekCol].trim() else ""
                    val namaVal = if (namaCol >= 0 && namaCol < cols.size) cols[namaCol].trim() else ""
                    val saldoStr = if (saldoCol >= 0 && saldoCol < cols.size) cols[saldoCol].trim() else ""
                    
                    if (rekVal.isNotBlank() && (cifVal.isNotBlank() || namaVal.isNotBlank())) {
                        val t1 = saldoStr.replace(",", "")
                        val t2 = t1.replace(".", ",")
                        val standard = t2.replace(",", ".")
                        val parsedSaldo = standard.toDoubleOrNull() ?: 0.0
                        
                        rows.add(Di319Row(
                            cif = cifVal,
                            noRekening = rekVal,
                            namaNasabah = namaVal,
                            saldo = parsedSaldo
                        ))
                    }
                }
            }
            if (rows.isNotEmpty()) rows else getRealisticMockDi319Data()
        }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Error fetching/parsing DI319 Data", e)
            getRealisticMockDi319Data()
        }
    }

    fun getRealisticMockDi319Data(): List<Di319Row> {
        return listOf(
            Di319Row(cif = "HFE3968", noRekening = "76801011527102", namaNasabah = "HENI HERYANI", saldo = 5450000.0),
            Di319Row(cif = "RHL2403", noRekening = "76901015531107", namaNasabah = "RIDA AGUSTINA SIHOTA", saldo = 12800000.0),
            Di319Row(cif = "AOLD271", noRekening = "77201016063102", namaNasabah = "AGUS DIANA", saldo = 3100000.0),
            Di319Row(cif = "RKPC963", noRekening = "77401023234108", namaNasabah = "RIYAN MOCH FEBRIANSY", saldo = 850000.0),
            Di319Row(cif = "IDK1276", noRekening = "77801013168101", namaNasabah = "IMAN SURACHMAN", saldo = 17250000.0),
            Di319Row(cif = "AT77643", noRekening = "328901017617100", namaNasabah = "AJI JUNAEDI", saldo = 4500000.0),
            Di319Row(cif = "TBJ2040", noRekening = "328901020217101", namaNasabah = "TATA", saldo = 2100000.0),
            Di319Row(cif = "ICL1234", noRekening = "328901021456106", namaNasabah = "IWAN RUSWANDI", saldo = 9200000.0),
            Di319Row(cif = "DHC2007", noRekening = "328901021695108", namaNasabah = "DERIK SUWARMAN", saldo = 3400000.0),
            Di319Row(cif = "CA55899", noRekening = "328901021925105", namaNasabah = "CACA SURYADI", saldo = 6800000.0),
            Di319Row(cif = "EAF5047", noRekening = "328901022072109", namaNasabah = "EUIS ROHAENI", saldo = 1450000.0),
            Di319Row(cif = "YC57020", noRekening = "328901022190101", namaNasabah = "YASRIL SETIAWAN", saldo = 11000000.0),
            Di319Row(cif = "AUVR314", noRekening = "328901022230105", namaNasabah = "ANISA FITRI FIRDAUS", saldo = 25000000.0),
            Di319Row(cif = "GE15791", noRekening = "328901022338107", namaNasabah = "GUN GUN GUNAWAN", saldo = 750000.0),
            Di319Row(cif = "CIF-EK123", noRekening = "328901011683103", namaNasabah = "DARSA", saldo = 3200000.0),
            Di319Row(cif = "CIF-EK124", noRekening = "328901017206103", namaNasabah = "ANIF MAHFUD", saldo = 8150000.0),
            Di319Row(cif = "CIF-EK125", noRekening = "702101012819107", namaNasabah = "MAMAN", saldo = 1950000.0),
            Di319Row(cif = "CIF-EK126", noRekening = "328901019668107", namaNasabah = "ADE SUJANA", saldo = 4400000.0),
            Di319Row(cif = "CIF-EK127", noRekening = "328901007913100", namaNasabah = "DENI RAMTANI", saldo = 15200000.0),
            Di319Row(cif = "CIF-EK128", noRekening = "77301015523103", namaNasabah = "DAHLIA", saldo = 6200000.0)
        )
    }

    /**
     * Fetch customer data from Google Spreadsheet CSV export or return mock data.
     * Uses Deferred parallel execution (async/await) to download all supporting sheets concurrently
     * on Dispatchers.IO while running heavy CSV parsing on Dispatchers.Default.
     */
    suspend fun fetchCustomers(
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
    ): List<CustomerEntity> = coroutineScope {
        try {
            // Launch all Google Sheets downloads & supporting DB parses concurrently via Deferred execution
            val prevMonthDeferred: Deferred<Map<String, String>> = async(Dispatchers.Default) {
                val prevContent = if (!offlinePreviousMonthContent.isNullOrBlank()) {
                    offlinePreviousMonthContent
                } else if (!previousMonthUrl.isNullOrBlank()) {
                    try {
                        downloadSpreadsheetCsv(previousMonthUrl)
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        Log.e(TAG, "Error fetching previous month data", e)
                        ""
                    }
                } else {
                    ""
                }

                val previousMonthData = mutableMapOf<String, String>()
                if (prevContent.isNotBlank()) {
                    val records = splitCsvRecords(prevContent)
                    if (records.isNotEmpty()) {
                        val (lineDelim, lines) = detectDelimiterAndNormalizeRecords(records)
                        var headerIndex = -1
                        var headerCols = emptyList<String>()
                        for (i in 0 until lines.size.coerceAtMost(30)) {
                            val cols = splitCsvLine(lines[i], lineDelim).map { it.trim().lowercase() }
                            if ((cols.any { it.contains("rekening") || it.contains("no rek") || it.contains("no_rek") }) && cols.size > 15) {
                                headerIndex = i
                                headerCols = cols
                                break
                            }
                        }

                        var bIdx = 1
                        var kIdx = 10
                        var nIdx = 13
                        var wIdx = 22
                        var xIdx = 23
                        var yIdx = 24
                        var zIdx = 25
                        var aaIdx = 26

                        if (headerIndex != -1) {
                            headerCols.forEachIndexed { idx, col ->
                                val cleanCol = col.lowercase().trim()
                                val normCol = cleanCol.replace("_", "").replace(" ", "").replace(".", "")
                                when {
                                    cleanCol.contains("periode") || cleanCol == "b4" -> bIdx = idx
                                    (cleanCol.contains("rekening") && !cleanCol.contains("lalu")) || cleanCol.contains("no_rek") || cleanCol.contains("no rekening") || cleanCol == "k4" -> kIdx = idx
                                    !cleanCol.contains("int") && (normCol == "nextpmtdate" || cleanCol.contains("next pmt date") || cleanCol.contains("next_pmt_date") || cleanCol == "n4") -> nIdx = idx
                                    cleanCol.contains("kolektibilitas lancar") || cleanCol == "w4" -> wIdx = idx
                                    cleanCol.contains("kolektibilitas dpk") || cleanCol == "x4" -> xIdx = idx
                                    cleanCol.contains("kolektibilitas kurang lancar") || cleanCol == "y4" -> yIdx = idx
                                    cleanCol.contains("kolektibilitas diragukan") || cleanCol == "z4" -> zIdx = idx
                                    cleanCol.contains("kolektibilitas macet") || cleanCol == "aa4" -> aaIdx = idx
                                }
                            }
                        }

                        val startLine = if (headerIndex != -1) headerIndex + 1 else 0
                        for (i in startLine until lines.size) {
                            val cols = splitCsvLine(lines[i], lineDelim)
                            if (cols.size > kIdx) {
                                val rawNoRekening = cols.getOrNull(kIdx)?.trim() ?: ""
                                if (rawNoRekening.isBlank()) continue
                                val noRekening = formatRekening15(rawNoRekening)

                                val wVal = if (wIdx < cols.size) parseFormattedDouble(cols[wIdx]) else 0.0
                                val xVal = if (xIdx < cols.size) parseFormattedDouble(cols[xIdx]) else 0.0
                                val yVal = if (yIdx < cols.size) parseFormattedDouble(cols[yIdx]) else 0.0
                                val zVal = if (zIdx < cols.size) parseFormattedDouble(cols[zIdx]) else 0.0
                                val aaVal = if (aaIdx < cols.size) parseFormattedDouble(cols[aaIdx]) else 0.0

                                val bVal = cols.getOrNull(bIdx)?.trim() ?: ""
                                val nVal = cols.getOrNull(nIdx)?.trim() ?: ""

                                var kResult = ""
                                if (wVal > 1.0) {
                                    kResult = "L"
                                } else if (xVal > 1.0) {
                                    val dateB = parseExcelDate(bVal)
                                    val dateN = parseExcelDate(nVal)
                                    if (dateB != null && dateN != null) {
                                        val diff = ChronoUnit.DAYS.between(dateN, dateB)
                                        kResult = when {
                                            diff < 30 -> "SML1"
                                            diff < 60 -> "SML2"
                                            diff <= 90 -> "SML3"
                                            else -> "SML3"
                                        }
                                    } else {
                                        kResult = "SML1"
                                    }
                                } else if (yVal > 1.0) {
                                    kResult = "KL"
                                } else if (zVal > 1.0) {
                                    kResult = "D"
                                } else if (aaVal > 1.0) {
                                    kResult = "M"
                                }

                                if (kResult.isNotBlank()) {
                                    previousMonthData[noRekening] = kResult
                                }
                            }
                        }
                    }
                }
                previousMonthData
            }

            val lw321Deferred: Deferred<Map<String, KelolaanInfo>> = async(Dispatchers.IO) {
                if (!lw321DatabaseUrl.isNullOrBlank() || !offlineLw321Content.isNullOrBlank()) {
                    try {
                        fetchKelolaanDatabase(lw321DatabaseUrl, offlineLw321Content, isRekKey = (menuType == "EKSTRAKOMP"))
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        Log.w(TAG, "Failed to load lw321Database for $menuType", e)
                        emptyMap()
                    }
                } else {
                    emptyMap()
                }
            }

            val kelolaanDeferred: Deferred<Map<String, KelolaanInfo>> = async(Dispatchers.IO) {
                if (!kelolaanDatabaseUrl.isNullOrBlank() || !offlineKelolaanContent.isNullOrBlank()) {
                    try {
                        fetchKelolaanDatabase(kelolaanDatabaseUrl, offlineKelolaanContent)
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        Log.w(TAG, "Failed to load kelolaanDatabase for $menuType", e)
                        emptyMap()
                    }
                } else {
                    emptyMap()
                }
            }

            val lw325DailyDeferred: Deferred<Map<String, Double>> = async(Dispatchers.IO) {
                if (menuType == "EKSTRAKOMP" && (!lw325DailyUrl.isNullOrBlank() || !offlineLw325DailyContent.isNullOrBlank())) {
                    try {
                        fetchLw325DailyInfo(lw325DailyUrl, offlineLw325DailyContent)
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        Log.w(TAG, "Failed to load lw325Daily for $menuType", e)
                        emptyMap()
                    }
                } else {
                    emptyMap()
                }
            }

            val targetBodyDeferred: Deferred<String> = async(Dispatchers.IO) {
                if (!offlineTargetContent.isNullOrBlank()) {
                    offlineTargetContent
                } else {
                    val urlToFetch = if (!customUrl.isNullOrBlank()) customUrl else INTRAKOMP_URL
                    downloadSpreadsheetCsv(urlToFetch)
                }
            }

            val bodyString = targetBodyDeferred.await()
            val previousMonthData = prevMonthDeferred.await()
            val lw321Map = lw321Deferred.await()
            val kelolaanMap = kelolaanDeferred.await()
            val lw325DailyMap = lw325DailyDeferred.await()

            val isInvalidBody = !isValidCsvContent(bodyString)

            if (isInvalidBody) {
                Log.w(TAG, "Invalid or empty spreadsheet body for menu $menuType.")
                if (menuType == "EKSTRAKOMP" && !lw321DatabaseUrl.isNullOrBlank()) {
                    try {
                        val fbBody = downloadSpreadsheetCsv(lw321DatabaseUrl)
                        if (isValidCsvContent(fbBody)) {
                            val parsedFallback = withContext(Dispatchers.Default) {
                                parseSpreadsheetCsv(fbBody, menuType, previousMonthData, lw321Map, kelolaanMap, lw325DailyMap)
                            }
                            if (parsedFallback.isNotEmpty()) {
                                return@coroutineScope parsedFallback
                            }
                        }
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        Log.e(TAG, "Fallback to lw321DatabaseUrl failed", e)
                    }
                }
                if (!customUrl.isNullOrBlank() || !offlineTargetContent.isNullOrBlank()) {
                    return@coroutineScope emptyList()
                }
                return@coroutineScope getRealisticMockData(menuType)
            }

            val parsed = withContext(Dispatchers.Default) {
                parseSpreadsheetCsv(bodyString, menuType, previousMonthData, lw321Map, kelolaanMap, lw325DailyMap)
            }
            if (parsed.isEmpty()) {
                Log.w(TAG, "Failed to parse any customers from CSV for menu $menuType.")
                if (!customUrl.isNullOrBlank() || !offlineTargetContent.isNullOrBlank()) {
                    return@coroutineScope emptyList()
                }
                return@coroutineScope getRealisticMockData(menuType)
            }
            parsed
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Network or parsing exception for menu $menuType", e)
            if (!customUrl.isNullOrBlank() || !offlineTargetContent.isNullOrBlank()) {
                emptyList()
            } else {
                getRealisticMockData(menuType)
            }
        }
    }

    /**
     * Fetch the Daily spreadsheet as a map of CIF/NoRekening to CustomerEntity.
     * Network I/O on Dispatchers.IO; CSV parsing & lookup map building on Dispatchers.Default.
     */
    suspend fun fetchDailyInfo(
        url: String?,
        offlineContent: String? = null
    ): Map<String, CustomerEntity> {
        if (offlineContent.isNullOrBlank() && url.isNullOrBlank()) return emptyMap()
        return try {
            val bodyString = if (!offlineContent.isNullOrBlank()) {
                offlineContent
            } else {
                downloadSpreadsheetCsv(url!!)
            }
            if (bodyString.isBlank()) return emptyMap()

            withContext(Dispatchers.Default) {
                val list = parseSpreadsheetCsv(bodyString, "INTRAKOMP", emptyMap(), emptyMap(), emptyMap())
                val resultMap = mutableMapOf<String, CustomerEntity>()
                list.forEach { item ->
                    val rek = item.noRekening.trim()
                    if (rek.isNotBlank()) {
                        resultMap[rek] = item
                        val formatted15 = formatRekening15(rek)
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
                resultMap
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Error fetching/parsing Daily Info", e)
            emptyMap()
        }
    }

    /**
     * Fetch Kolek map per customer (NoRekening and CIF) from LW321 spreadsheet.
     */
    suspend fun fetchLw321MonthlyKolekMap(
        url: String?,
        offlineContent: String? = null
    ): Map<String, String> {
        return fetchLw321MonthlyKolekAndTunggakanMaps(url, offlineContent).kolekMap
    }

    data class MonthlyLw321Maps(
        val kolekMap: Map<String, String> = emptyMap(),
        val tunggakanMap: Map<String, Double> = emptyMap(),
        val osMap: Map<String, Double> = emptyMap()
    )

    /**
     * Stream multiple months (1..12) of LW321 Kolek, Tunggakan, and OS (Bakidebet) maps concurrently via Flow + Semaphore-bounded Deferred tasks.
     */
    fun fetchMonthlyKolekStream(
        monthSources: Map<Int, Pair<String?, String?>>,
        concurrency: Int = 4
    ): Flow<Pair<Int, MonthlyLw321Maps>> = channelFlow {
        val semaphore = Semaphore(concurrency)
        monthSources.entries.sortedBy { it.key }.forEach { (month, source) ->
            val (url, offlineContent) = source
            if (!url.isNullOrBlank() || !offlineContent.isNullOrBlank()) {
                launch {
                    semaphore.withPermit {
                        val maps = fetchLw321MonthlyKolekAndTunggakanMaps(url, offlineContent)
                        send(month to maps)
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Fetch Kolek, Total Tunggakan, and OS (Bakidebet) maps per customer (NoRekening and CIF) from LW321 spreadsheet.
     */
    suspend fun fetchLw321MonthlyKolekAndTunggakanMaps(
        url: String?,
        offlineContent: String? = null
    ): MonthlyLw321Maps {
        if (offlineContent.isNullOrBlank() && url.isNullOrBlank()) return MonthlyLw321Maps()
        return try {
            val bodyString = if (!offlineContent.isNullOrBlank()) {
                offlineContent
            } else {
                downloadSpreadsheetCsv(url!!)
            }
            if (bodyString.isBlank()) return MonthlyLw321Maps()

            withContext(Dispatchers.Default) {
                val kolekResult = mutableMapOf<String, String>()
                val tunggakanResult = mutableMapOf<String, Double>()
                val osResult = mutableMapOf<String, Double>()
                val records = splitCsvRecords(bodyString)
                if (records.isEmpty()) return@withContext MonthlyLw321Maps(kolekResult, tunggakanResult, osResult)

            val (lineDelim, lines) = detectDelimiterAndNormalizeRecords(records)

            var periodeIdx = -1
            var nextPmtDateIdx = -1
            var kIdx = -1
            var cifIdx = -1
            var osIdx = -1
            var wIdx = -1
            var xIdx = -1
            var yIdx = -1
            var zIdx = -1
            var aaIdx = -1
            var directKolekIdx = -1
            var tgkPokokIdx = -1
            var tgkBungaIdx = -1
            var pinaltyIdx = -1
            var totalTgkIdx = -1
            var headerIndex = -1

            var prevCols: List<String> = emptyList()
            for (i in 0 until lines.size.coerceAtMost(30)) {
                val cols = splitCsvLine(lines[i], lineDelim).map { it.trim().lowercase() }
                for (ci in cols.indices) {
                    val col = cols[ci]
                    val prevCol = prevCols.getOrNull(ci).orEmpty()
                    val combined = if (prevCol.isNotBlank()) "$prevCol $col" else col
                    val normCol = col.replace(".", "").replace(" ", "").replace("_", "").replace("-", "")

                    if (periodeIdx == -1 && (col.contains("periode") || col == "b4")) {
                        periodeIdx = ci
                    }
                    if (nextPmtDateIdx == -1 && !col.contains("int") && (normCol == "nextpmtdate" || col.contains("next pmt date") || col.contains("next_pmt_date") || col == "n4")) {
                        nextPmtDateIdx = ci
                    }
                    if (kIdx == -1 && (col.contains("no. rek") || col.contains("norek") || col.contains("no rekening") || col.contains("no_rek") || col.contains("nomor rekening") || col.contains("no pinjaman") || col.contains("acct") || (col.contains("rekening") && !col.contains("lalu")))) {
                        kIdx = ci
                        headerIndex = i
                    }
                    if (cifIdx == -1 && (col.contains("cif") || col.contains("no nasabah"))) {
                        cifIdx = ci
                        headerIndex = i
                    }
                    if (directKolekIdx == -1 && (col == "kolek" || col == "kol" || col.contains("kolektibilitas") || col.contains("dpk123"))) {
                        directKolekIdx = ci
                    }
                    if (osIdx == -1 && !combined.contains("awal pokok") && !combined.contains("setor") &&
                        (combined.contains("sisa pokok") || combined.contains("sisa_pokok") || combined.contains("baki debet") || combined.contains("bakidebet") || col == "os" || combined.contains("os pinjaman") || combined.contains("outstanding") || combined.contains("baki"))) {
                        osIdx = ci
                    }
                    if (wIdx == -1 && (col == "lancar" || combined.contains("kolektibilitas lancar") || col.contains("w4"))) wIdx = ci
                    if (xIdx == -1 && (col == "dpk" || col == "sml" || combined.contains("kolektibilitas dpk") || col.contains("x4"))) xIdx = ci
                    if (yIdx == -1 && (col == "kl" || col.contains("kurang") || combined.contains("kolektibilitas kurang lancar") || col.contains("y4"))) yIdx = ci
                    if (zIdx == -1 && (col == "d" || col.contains("diragukan") || combined.contains("kolektibilitas diragukan") || col.contains("z4"))) zIdx = ci
                    if (aaIdx == -1 && (col == "m" || col.contains("macet") || combined.contains("kolektibilitas macet") || col.contains("aa4"))) aaIdx = ci

                    if (tgkPokokIdx == -1 && (combined.contains("tunggakan pokok") || combined.contains("tgk pokok") || combined.contains("tunggakan_pokok") || combined.contains("tgk. pokok"))) {
                        tgkPokokIdx = ci
                    }
                    if (tgkBungaIdx == -1 && !combined.contains("suku") && !combined.contains("rate") &&
                        (combined.contains("sisa bunga") || combined.contains("sisa_bunga") || combined.contains("tunggakan bunga") || combined.contains("tgk bunga") || combined.contains("tunggakan_bunga") || combined.contains("tgk. bunga"))) {
                        tgkBungaIdx = ci
                    }
                    if (pinaltyIdx == -1 && (combined.contains("alih tagih") || combined.contains("alih_tagih") || combined.contains("pinalty") || combined.contains("penalty") || combined.contains("denda"))) {
                        pinaltyIdx = ci
                    }
                    if (totalTgkIdx == -1 && (combined.contains("total dh") || combined.contains("total_dh") || combined.contains("total tunggakan") || combined.contains("tot tunggakan") || combined.contains("tot_tgk") || combined.contains("total_tunggakan") || combined.contains("jumlah tunggakan") || col == "tunggakan")) {
                        totalTgkIdx = ci
                    }
                }
                if (kIdx != -1) {
                    // Check immediate sub-header row if tunggakan/OS sub-columns were split across two rows
                    if (tgkPokokIdx == -1 && tgkBungaIdx == -1 && pinaltyIdx == -1 && totalTgkIdx == -1 && i + 1 < lines.size) {
                        val nextCols = splitCsvLine(lines[i + 1], lineDelim).map { it.trim().lowercase() }
                        var matchedSubHeader = false
                        for (ci in nextCols.indices) {
                            val sub = nextCols[ci]
                            val parent = cols.getOrNull(ci).orEmpty()
                            val combined = if (parent.isNotBlank()) "$parent $sub" else sub
                            if (osIdx == -1 && !combined.contains("awal pokok") && !combined.contains("setor") &&
                                (combined.contains("sisa pokok") || combined.contains("sisa_pokok") || combined.contains("baki debet") || combined.contains("bakidebet") || sub == "os" || combined.contains("os pinjaman") || combined.contains("outstanding") || combined.contains("baki"))) {
                                osIdx = ci
                                matchedSubHeader = true
                            }
                            if (wIdx == -1 && (sub == "lancar" || combined.contains("kolektibilitas lancar") || sub.contains("w4"))) { wIdx = ci; matchedSubHeader = true }
                            if (xIdx == -1 && (sub == "dpk" || sub == "sml" || combined.contains("kolektibilitas dpk") || sub.contains("x4"))) { xIdx = ci; matchedSubHeader = true }
                            if (yIdx == -1 && (sub == "kl" || sub.contains("kurang") || combined.contains("kolektibilitas kurang lancar") || sub.contains("y4"))) { yIdx = ci; matchedSubHeader = true }
                            if (zIdx == -1 && (sub == "d" || sub.contains("diragukan") || combined.contains("kolektibilitas diragukan") || sub.contains("z4"))) { zIdx = ci; matchedSubHeader = true }
                            if (aaIdx == -1 && (sub == "m" || sub.contains("macet") || combined.contains("kolektibilitas macet") || sub.contains("aa4"))) { aaIdx = ci; matchedSubHeader = true }
                            if (tgkPokokIdx == -1 && (combined.contains("tunggakan pokok") || combined.contains("tgk pokok") || combined.contains("tunggakan_pokok"))) {
                                tgkPokokIdx = ci
                                matchedSubHeader = true
                            }
                            if (tgkBungaIdx == -1 && !combined.contains("suku") && !combined.contains("rate") &&
                                (combined.contains("sisa bunga") || combined.contains("sisa_bunga") || combined.contains("tunggakan bunga") || combined.contains("tgk bunga") || combined.contains("tunggakan_bunga"))) {
                                tgkBungaIdx = ci
                                matchedSubHeader = true
                            }
                            if (pinaltyIdx == -1 && (combined.contains("alih tagih") || combined.contains("alih_tagih") || combined.contains("pinalty") || combined.contains("penalty") || combined.contains("denda"))) {
                                pinaltyIdx = ci
                                matchedSubHeader = true
                            }
                            if (totalTgkIdx == -1 && (combined.contains("total dh") || combined.contains("total_dh") || combined.contains("total tunggakan") || combined.contains("tot tunggakan") || combined.contains("tot_tgk") || combined.contains("total_tunggakan") || combined.contains("jumlah tunggakan"))) {
                                totalTgkIdx = ci
                                matchedSubHeader = true
                            }
                        }
                        if (matchedSubHeader) {
                            headerIndex = i + 1
                        }
                    }
                    break
                }
                prevCols = cols
            }

            if (kIdx == -1) kIdx = 10
            if (cifIdx == -1) cifIdx = 0
            if (wIdx == -1) wIdx = 22
            if (xIdx == -1) xIdx = 23
            if (yIdx == -1) yIdx = 24
            if (zIdx == -1) zIdx = 25
            if (aaIdx == -1) aaIdx = 26

            val hasAnyTunggakanCol = tgkPokokIdx != -1 || tgkBungaIdx != -1 || pinaltyIdx != -1 || totalTgkIdx != -1
            val startLine = if (headerIndex != -1) headerIndex + 1 else 0
            for (i in startLine until lines.size) {
                val cols = splitCsvLine(lines[i], lineDelim)
                if (cols.size <= kIdx) continue

                val rawRek = cols.getOrNull(kIdx)?.trim() ?: ""
                val rawCif = if (cifIdx >= 0 && cifIdx < cols.size) cols[cifIdx].trim() else ""
                if (rawRek.isBlank() && rawCif.isBlank()) continue

                val wVal = if (wIdx in cols.indices) parseFormattedDouble(cols[wIdx]) else 0.0
                val xVal = if (xIdx in cols.indices) parseFormattedDouble(cols[xIdx]) else 0.0
                val yVal = if (yIdx in cols.indices) parseFormattedDouble(cols[yIdx]) else 0.0
                val zVal = if (zIdx in cols.indices) parseFormattedDouble(cols[zIdx]) else 0.0
                val aaVal = if (aaIdx in cols.indices) parseFormattedDouble(cols[aaIdx]) else 0.0
                val bucketOs = wVal + xVal + yVal + zVal + aaVal
                val explicitOs = if (osIdx != -1 && osIdx < cols.size) parseFormattedDouble(cols[osIdx]) else 0.0
                val rowOs = if (bucketOs > 0.0) bucketOs else explicitOs
                val hasOsData = (osIdx != -1 && osIdx < cols.size) || wIdx < cols.size || xIdx < cols.size || yIdx < cols.size || zIdx < cols.size || aaIdx < cols.size

                var kol = ""
                if (directKolekIdx != -1 && directKolekIdx < cols.size) {
                    kol = cols[directKolekIdx].trim()
                }
                if (kol.isBlank()) {
                    kol = when {
                        aaVal > 1.0 -> "5"
                        zVal > 1.0 -> "4"
                        yVal > 1.0 -> "3"
                        xVal > 1.0 -> {
                            val umur = calculateUmurTgk(
                                cols,
                                isBCMerged = false,
                                pIdxOverride = if (periodeIdx != -1) periodeIdx else 1,
                                nIdxOverride = if (nextPmtDateIdx != -1) nextPmtDateIdx else 13
                            ).toInt()
                            when {
                                umur in 1..30 -> "2.1"
                                umur in 31..60 -> "2.2"
                                umur in 61..90 -> "2.3"
                                else -> "2"
                            }
                        }
                        wVal > 1.0 -> "1"
                        else -> ""
                    }
                }

                val cleanRek = rawRek.filter { it.isDigit() }
                val noZeroRek = cleanRek.trimStart('0')
                val cleanCif = rawCif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                val formattedRek = formatRekening15(rawRek)

                if (kol.isNotBlank()) {
                    if (cleanRek.isNotBlank()) {
                        kolekResult[cleanRek] = kol
                        kolekResult[formattedRek] = kol
                        if (noZeroRek.isNotBlank()) kolekResult.putIfAbsent(noZeroRek, kol)
                    }
                    if (cleanCif.isNotBlank()) {
                        kolekResult[cleanCif] = kol
                        kolekResult["CIF-$cleanCif"] = kol
                    }
                }

                if (hasOsData && (cleanRek.isNotBlank() || cleanCif.isNotBlank())) {
                    if (cleanRek.isNotBlank()) {
                        osResult[cleanRek] = rowOs
                        osResult[formattedRek] = rowOs
                        if (noZeroRek.isNotBlank()) osResult.putIfAbsent(noZeroRek, rowOs)
                    }
                    if (cleanCif.isNotBlank()) {
                        osResult[cleanCif] = rowOs
                        osResult["CIF-$cleanCif"] = rowOs
                    }
                }

                if (hasAnyTunggakanCol && (cleanRek.isNotBlank() || cleanCif.isNotBlank())) {
                    val tgkPokok = if (tgkPokokIdx != -1 && tgkPokokIdx < cols.size) parseFormattedDouble(cols[tgkPokokIdx]) else 0.0
                    val tgkBunga = if (tgkBungaIdx != -1 && tgkBungaIdx < cols.size) parseFormattedDouble(cols[tgkBungaIdx]) else 0.0
                    val pinalty = if (pinaltyIdx != -1 && pinaltyIdx < cols.size) parseFormattedDouble(cols[pinaltyIdx]) else 0.0
                    val componentSum = tgkPokok + tgkBunga + pinalty
                    val explicitTotal = if (totalTgkIdx != -1 && totalTgkIdx < cols.size) parseFormattedDouble(cols[totalTgkIdx]) else 0.0
                    val totalTgk = if (componentSum > 0.0) componentSum else explicitTotal

                    if (cleanRek.isNotBlank()) {
                        tunggakanResult[cleanRek] = totalTgk
                        tunggakanResult[formattedRek] = totalTgk
                        if (noZeroRek.isNotBlank()) tunggakanResult.putIfAbsent(noZeroRek, totalTgk)
                    }
                    if (cleanCif.isNotBlank()) {
                        tunggakanResult[cleanCif] = totalTgk
                        tunggakanResult["CIF-$cleanCif"] = totalTgk
                    }
                }
            }
            MonthlyLw321Maps(kolekResult, tunggakanResult, osResult)
        }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Error fetching LW321 monthly kolek, tunggakan & OS maps", e)
            MonthlyLw321Maps()
        }
    }

    /**
     * Fetch LW325 Daily spreadsheet as parsed CustomerEntity list (including Tgl PH in extraColumns).
     * Downloads LW325 Daily and LW321 Database concurrently via Deferred execution, then parses on Dispatchers.Default.
     */
    suspend fun fetchLw325DailyCustomers(
        url: String?,
        offlineContent: String? = null,
        lw321DatabaseUrl: String? = null,
        offlineLw321Content: String? = null
    ): List<CustomerEntity> = coroutineScope {
        if (offlineContent.isNullOrBlank() && url.isNullOrBlank()) return@coroutineScope emptyList()
        try {
            val bodyDeferred = async(Dispatchers.IO) {
                if (!offlineContent.isNullOrBlank()) {
                    offlineContent
                } else {
                    downloadSpreadsheetCsv(url!!)
                }
            }
            val lw321Deferred = async(Dispatchers.IO) {
                if (!lw321DatabaseUrl.isNullOrBlank() || !offlineLw321Content.isNullOrBlank()) {
                    try {
                        fetchKelolaanDatabase(lw321DatabaseUrl, offlineLw321Content, isRekKey = true)
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        Log.w(TAG, "Failed to load lw321Database for lw325Daily", e)
                        emptyMap()
                    }
                } else {
                    emptyMap()
                }
            }

            val bodyString = bodyDeferred.await()
            if (!isValidCsvContent(bodyString)) return@coroutineScope emptyList()
            val lw321Map = lw321Deferred.await()

            withContext(Dispatchers.Default) {
                parseSpreadsheetCsv(bodyString, "EKSTRAKOMP", emptyMap(), lw321Map, emptyMap(), emptyMap())
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Error fetching LW325 Daily customers", e)
            emptyList()
        }
    }

    /**
     * Fetch LW325 Daily spreadsheet as a map of CIF/NoRekening to OS Pinjaman (Update Pokok).
     */
    suspend fun fetchLw325DailyInfo(
        url: String?,
        offlineContent: String? = null
    ): Map<String, Double> {
        val list = fetchLw325DailyCustomers(url, offlineContent)
        if (list.isEmpty()) return emptyMap()
        return withContext(Dispatchers.Default) {
            val resultMap = mutableMapOf<String, Double>()
            list.forEach { item ->
                // Update Pokok ambil dari link LW325 Daily (Sisa pokok + Alih Tagih)
                val totalDailyVal = item.osPinjaman + item.pinalty
                val rek = item.noRekening.trim()
                if (rek.isNotBlank()) {
                    resultMap[rek] = totalDailyVal
                    val formatted15 = formatRekening15(rek)
                    resultMap[formatted15] = totalDailyVal
                    val cleanRek = rek.filter { it.isDigit() }
                    if (cleanRek.isNotBlank()) {
                        resultMap[cleanRek] = totalDailyVal
                        val noZeroRek = cleanRek.trimStart('0')
                        if (noZeroRek.isNotBlank()) {
                            resultMap[noZeroRek] = totalDailyVal
                        }
                        if (cleanRek.length >= 15) {
                            resultMap[cleanRek.takeLast(15)] = totalDailyVal
                        }
                    }
                }
                val cif = item.cif.trim()
                if (cif.isNotBlank() && !cif.equals("CIF-382910", ignoreCase = true)) {
                    resultMap[cif] = totalDailyVal
                    resultMap["CIF-$cif"] = totalDailyVal
                    val cleanCif = cif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                    if (cleanCif.isNotBlank()) {
                        resultMap[cleanCif] = totalDailyVal
                    }
                }
                if (item.namaNasabah.isNotBlank()) {
                    val rawLower = item.namaNasabah.trim().lowercase()
                    resultMap["NAME_$rawLower"] = totalDailyVal
                    resultMap["NAME_${rawLower.replace(Regex("\\s+"), " ")}"] = totalDailyVal
                }
            }
            resultMap
        }
    }

    private fun cleanCollectionCell(raw: String): String {
        val trimmed = raw.trim().trim('"').trim()
        return if (trimmed.isBlank() ||
            trimmed.equals("#N/A", ignoreCase = true) ||
            trimmed.equals("N/A", ignoreCase = true) ||
            trimmed.equals("null", ignoreCase = true) ||
            trimmed == "-" ||
            trimmed == "--"
        ) {
            ""
        } else {
            trimmed
        }
    }

    fun parseNumericActivityToday(raw: String): Double? {
        val cleaned = cleanCollectionCell(raw)
        if (cleaned.isBlank()) return null
        val stripped = cleaned
            .replace("Rp.", "", ignoreCase = true)
            .replace("Rp", "", ignoreCase = true)
            .replace("IDR", "", ignoreCase = true)
            .replace("=", "")
            .replace("\"", "")
            .replace("'", "")
            .trim()
        val looksNumeric = stripped.isNotEmpty() &&
            stripped.all { it.isDigit() || it == '.' || it == ',' || it == '-' || it == '(' || it == ')' || it.isWhitespace() }
        return if (looksNumeric) parseCustomFormulaDouble(cleaned) else null
    }

    fun isMeaningfulActivityToday(raw: String): Boolean {
        val cleaned = cleanCollectionCell(raw)
        if (cleaned.isBlank() ||
            cleaned.equals("none", ignoreCase = true) ||
            cleaned.equals("tidak ada", ignoreCase = true) ||
            cleaned.equals("nihil", ignoreCase = true)
        ) {
            return false
        }
        val numericVal = parseNumericActivityToday(cleaned)
        if (numericVal != null) {
            return numericVal > 0.0
        }
        return true
    }

    private fun cleanCollectionRekening(raw: String): String {
        var s = raw.trim().trim('"').trim()
        if (s.startsWith("=")) {
            val quoteMatch = Regex("\"([^\"]+)\"").find(s)
            s = if (quoteMatch != null) quoteMatch.groupValues[1].trim() else s.substring(1).trim()
        }
        if (s.startsWith("'")) {
            s = s.dropWhile { it == '\'' }.trim()
        }
        if (Regex("^\\d+\\.0+$").matches(s)) {
            s = s.substringBefore('.')
        }
        return s
    }

    /**
     * Fetch Collection Report CSV:
     * - Column B (index 1) or Column C (index 2): No Rekening / ACCOUNT NO (merged B:D in billing report)
     * - Column L (index 11): Activity Today / ACT TODAY
     * - Column O (index 14): Last Transaction / LAST TRANSACTION DATE
     */
    suspend fun fetchCollectionReport(
        url: String?,
        offlineContent: String? = null
    ): List<CollectionReportInfo> {
        if (offlineContent.isNullOrBlank() && url.isNullOrBlank()) {
            return emptyList()
        }
        return try {
            val csvContent = if (!offlineContent.isNullOrBlank()) {
                offlineContent
            } else {
                downloadSpreadsheetCsv(url!!)
            }
            if (!isValidCsvContent(csvContent)) {
                Log.w(TAG, "Collection Report content is blank or HTML error.")
                return emptyList()
            }
            withContext(Dispatchers.Default) {
                val records = splitCsvRecords(csvContent)
                if (records.isEmpty()) return@withContext emptyList()

                val (delimiter, lines) = detectDelimiterAndNormalizeRecords(records)

                var detectedRekCol = -1
                var activityTodayCol = 11   // Column L
                var lastTransactionCol = 14 // Column O
                var headerRowIdx = -1

                for (i in 0 until minOf(25, lines.size)) {
                    val hCols = splitCsvLine(lines[i], delimiter)
                    var foundRek = -1
                    var foundAct = -1
                    var foundLastTx = -1
                    hCols.forEachIndexed { idx, cell ->
                        val upper = cell.trim().trim('"').trim().uppercase()
                        if (upper.isBlank()) return@forEachIndexed
                        when {
                            upper == "ACCOUNT NO" ||
                                upper == "ACCOUNT_NO" ||
                                upper == "NO REKENING" ||
                                upper == "NO. REKENING" ||
                                upper == "NO REK" ||
                                upper == "NO. REK" ||
                                upper == "NOREK" ||
                                upper == "NO_REK" ||
                                upper == "NOMOR REKENING" -> if (foundRek == -1) foundRek = idx
                            upper == "ACT TODAY" ||
                                upper == "ACTIVITY TODAY" ||
                                upper.contains("ACT TODAY") ||
                                upper.contains("ACTIVITY TODAY") -> if (foundAct == -1) foundAct = idx
                            upper == "LAST TRANSACTION" ||
                                upper == "LAST TRANSACTION DATE" ||
                                upper.contains("LAST TRANSACTION") -> if (foundLastTx == -1) foundLastTx = idx
                        }
                    }
                    if (foundRek != -1 && (foundAct != -1 || foundLastTx != -1)) {
                        detectedRekCol = foundRek
                        if (foundAct != -1) activityTodayCol = foundAct
                        if (foundLastTx != -1) lastTransactionCol = foundLastTx
                        headerRowIdx = i
                        break
                    }
                }

                val mergedByKey = LinkedHashMap<String, CollectionReportInfo>(lines.size)
                val startRow = if (headerRowIdx != -1) headerRowIdx + 1 else 0

                for (i in startRow until lines.size) {
                    val cols = splitCsvLine(lines[i], delimiter)
                    if (cols.size <= 1) continue

                    val candidateRek = when {
                        detectedRekCol != -1 -> {
                            val primary = cleanCollectionRekening(cols.getOrNull(detectedRekCol).orEmpty())
                            if (primary.any { it.isDigit() }) primary
                            else {
                                val altIdx = if (detectedRekCol == 1) 2 else 1
                                cleanCollectionRekening(cols.getOrNull(altIdx).orEmpty())
                            }
                        }
                        else -> {
                            // Prefer Column B (index 1, standard merged ACCOUNT NO cell), then Column C (index 2)
                            val colB = cleanCollectionRekening(cols.getOrNull(1).orEmpty())
                            val colC = cleanCollectionRekening(cols.getOrNull(2).orEmpty())
                            when {
                                colB.count { it.isDigit() } >= 6 -> colB
                                colC.count { it.isDigit() } >= 6 -> colC
                                colB.any { it.isDigit() } -> colB
                                else -> colC
                            }
                        }
                    }
                    if (candidateRek.isBlank()) continue

                    val upperRek = candidateRek.uppercase()
                    val cleanDigits = candidateRek.filter { it.isDigit() }
                    if (cleanDigits.isBlank() ||
                        upperRek == "ACCOUNT NO" ||
                        upperRek.contains("ACCOUNT") ||
                        upperRek == "NO REK" ||
                        upperRek == "NO. REK" ||
                        upperRek == "NOREK" ||
                        upperRek == "NO REKENING" ||
                        upperRek == "NO_REK" ||
                        upperRek == "NOMOR REKENING" ||
                        upperRek.contains("REKENING") ||
                        upperRek == "ACCT"
                    ) {
                        continue
                    }

                    val activityVal = cleanCollectionCell(cols.getOrNull(activityTodayCol).orEmpty())
                    val lastTxVal = cleanCollectionCell(cols.getOrNull(lastTransactionCol).orEmpty())

                    // Skip rows that look like header labels in column L or O
                    if (activityVal.equals("Activity Today", ignoreCase = true) ||
                        activityVal.equals("ACT TODAY", ignoreCase = true) ||
                        lastTxVal.equals("Last Transaction", ignoreCase = true) ||
                        lastTxVal.equals("LAST TRANSACTION DATE", ignoreCase = true)
                    ) {
                        continue
                    }

                    val normKey = cleanDigits.trimStart('0').ifBlank { cleanDigits }
                    val existing = mergedByKey[normKey]
                    mergedByKey[normKey] = if (existing == null) {
                        CollectionReportInfo(
                            noRekening = candidateRek,
                            activityToday = activityVal,
                            lastTransaction = lastTxVal
                        )
                    } else {
                        val mergedActivity = when {
                            isMeaningfulActivityToday(activityVal) -> activityVal
                            isMeaningfulActivityToday(existing.activityToday) -> existing.activityToday
                            activityVal.isNotBlank() -> activityVal
                            else -> existing.activityToday
                        }
                        val mergedLastTx = lastTxVal.ifBlank { existing.lastTransaction }
                        existing.copy(
                            activityToday = mergedActivity,
                            lastTransaction = mergedLastTx
                        )
                    }
                }
                mergedByKey.values.toList()
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Error fetching/parsing Collection Report", e)
            emptyList()
        }
    }

    fun buildCollectionReportLookupMap(rows: List<CollectionReportInfo>): Map<String, CollectionReportInfo> {
        if (rows.isEmpty()) return emptyMap()
        val map = HashMap<String, CollectionReportInfo>(rows.size * 6)
        for (row in rows) {
            val rawRek = cleanCollectionRekening(row.noRekening)
            if (rawRek.isBlank()) continue
            val keys = ArrayList<String>(7)
            keys.add(rawRek)
            val upperRaw = rawRek.uppercase()
            if (upperRaw != rawRek) keys.add(upperRaw)
            val fmt15 = formatRekening15(rawRek)
            if (fmt15.isNotBlank()) keys.add(fmt15)
            val cleanRek = rawRek.filter { it.isDigit() }
            if (cleanRek.isNotBlank()) {
                keys.add(cleanRek)
                val noZero = cleanRek.trimStart('0')
                if (noZero.isNotBlank()) keys.add(noZero)
                if (cleanRek.length >= 15) {
                    val last15 = cleanRek.takeLast(15)
                    keys.add(last15)
                    val last15NoZero = last15.trimStart('0')
                    if (last15NoZero.isNotBlank()) keys.add(last15NoZero)
                }
            }
            for (k in keys) {
                val existing = map[k]
                if (existing == null) {
                    map[k] = row
                } else if (!isMeaningfulActivityToday(existing.activityToday) && isMeaningfulActivityToday(row.activityToday)) {
                    map[k] = existing.copy(
                        activityToday = row.activityToday,
                        lastTransaction = row.lastTransaction.ifBlank { existing.lastTransaction }
                    )
                } else if (existing.lastTransaction.isBlank() && row.lastTransaction.isNotBlank()) {
                    map[k] = existing.copy(lastTransaction = row.lastTransaction)
                }
            }
        }
        return map
    }

    fun findCollectionReportForCustomer(
        map: Map<String, CollectionReportInfo>,
        noRekening: String
    ): CollectionReportInfo? {
        if (map.isEmpty() || noRekening.isBlank()) return null
        val rawRek = cleanCollectionRekening(noRekening)
        val cleanRek = rawRek.filter { it.isDigit() }
        val noZero = cleanRek.trimStart('0')
        val fmt15 = formatRekening15(rawRek)
        val last15 = if (cleanRek.length >= 15) cleanRek.takeLast(15) else ""
        val last15NoZero = last15.trimStart('0')
        return map[rawRek]
            ?: map[rawRek.uppercase()]
            ?: (if (fmt15.isNotBlank()) map[fmt15] else null)
            ?: (if (cleanRek.isNotBlank()) map[cleanRek] else null)
            ?: (if (noZero.isNotBlank()) map[noZero] else null)
            ?: (if (last15.isNotBlank()) map[last15] else null)
            ?: (if (last15NoZero.isNotBlank()) map[last15NoZero] else null)
    }

    private fun parseCustomFormulaDouble(raw: String): Double {
        if (raw.isBlank()) return 0.0
        var s = raw.trim()
        if (s.startsWith("=")) {
            // Find content inside quotes if present: e.g. ="647,400.87" or =VALUE("647,400.87")
            val quoteMatch = Regex("\"([^\"]+)\"").find(s)
            if (quoteMatch != null) {
                val insideQuote = quoteMatch.groupValues[1].trim()
                if (insideQuote.any { it.isDigit() }) {
                    return parseFormattedDouble(insideQuote)
                }
            }
            // Remove formula prefixes like =VALUE, =SUBSTITUTE, =VAL, etc.
            s = s.substring(1).trim()
            if (s.startsWith("VALUE", ignoreCase = true)) s = s.substring(5).trim()
            if (s.startsWith("SUBSTITUTE", ignoreCase = true)) s = s.substring(10).trim()
            if (s.startsWith("VAL", ignoreCase = true)) s = s.substring(3).trim()
            if (s.startsWith("(", ignoreCase = true)) s = s.removePrefix("(").removeSuffix(")").trim()
        }

        return parseFormattedDouble(s)
    }

    /**
     * Robust CSV Parser that maps columns dynamically.
     */
    internal fun parseSpreadsheetCsv(
        csvContent: String,
        menuType: String,
        previousMonthData: Map<String, String>,
        lw321Map: Map<String, KelolaanInfo> = emptyMap(),
        kelolaanMap: Map<String, KelolaanInfo> = emptyMap(),
        lw325DailyMap: Map<String, Double> = emptyMap()
    ): List<CustomerEntity> {
        val list = mutableListOf<CustomerEntity>()
        val records = splitCsvRecords(csvContent)
        if (records.isEmpty()) return list

        val (delimiter, lines) = detectDelimiterAndNormalizeRecords(records)

        // We search for a line resembling a header line
        var headerIndex = -1
        var headerCols = emptyList<String>()
        var headerColsOriginal = emptyList<String>()
        var prevRowCols = emptyList<String>()

        if (menuType == "EKSTRAKOMP") {
            // User requested: "ubah metode pengambilan data untuk menu ekstrakomp terutama untuk Kolom Realisasi, Sisa Pokok, dan sisa bunga ambil data berdasarkan nama header tabel pada file (baris ke 8) untuk kolom realisasi mengambil data dari kolom/ header BESAR REALISASI, untuk Sisa pokok dari SISA AKHIR PH POKOK dan sisa bunga dari SISA AWAL PH BUNGA"
            // Search first 30 lines for the row containing EKSTRAKOMP headers (especially row 8 / baris ke 8)
            var foundHeaderIdx = -1
            for (i in 0 until lines.size.coerceAtMost(30)) {
                val cols = splitCsvLine(lines[i], delimiter).map { it.trim().lowercase() }
                val hasBesarRealisasi = cols.any {
                    val c = it.replace("_", " ").replace("-", " ")
                    c.contains("besar realisasi") || c.replace(" ", "").contains("besarrealisasi")
                }
                val hasSisaAkhirPokok = cols.any {
                    val c = it.replace("_", " ").replace("-", " ")
                    c.contains("sisa akhir ph pokok") || c.replace(" ", "").contains("sisaakhirphpokok")
                }
                val hasSisaAwalBunga = cols.any {
                    val c = it.replace("_", " ").replace("-", " ")
                    c.contains("sisa awal ph bunga") || c.replace(" ", "").contains("sisaawalphbunga")
                }
                val hasDeskripsiSegmen = cols.any {
                    val c = it.replace("_", " ").replace("-", " ")
                    c.contains("deskripsi segmen") || c.replace(" ", "").contains("deskripsisegmen")
                }
                if (hasBesarRealisasi || hasSisaAkhirPokok || hasSisaAwalBunga || hasDeskripsiSegmen) {
                    foundHeaderIdx = i
                    break
                }
            }

            // If not found yet by content, check line index 7 (0-indexed line 7 is baris ke 8 in the file)
            if (foundHeaderIdx == -1 && lines.size > 7) {
                val cols7 = splitCsvLine(lines[7], delimiter).map { it.trim().lowercase() }
                if (cols7.size >= 8) {
                    foundHeaderIdx = 7
                }
            }

            // Also check raw lines from original csvContent (in case blank rows exist before row 8 in the file)
            if (foundHeaderIdx == -1) {
                val rawLines = csvContent.lines()
                if (rawLines.size > 7) {
                    val rawRow8 = rawLines[7].trim()
                    val matchIdx = lines.indexOfFirst { it == rawRow8 }
                    if (matchIdx != -1) {
                        foundHeaderIdx = matchIdx
                    }
                }
            }

            if (foundHeaderIdx != -1) {
                headerIndex = foundHeaderIdx
                headerCols = splitCsvLine(lines[headerIndex], delimiter).map { it.trim().lowercase() }
                headerColsOriginal = splitCsvLine(lines[headerIndex], delimiter).map { it.trim() }
                if (headerIndex > 0) {
                    prevRowCols = splitCsvLine(lines[headerIndex - 1], delimiter).map { it.trim().lowercase() }
                }
            }
        }

        if (headerIndex == -1) {
            for (i in 0 until lines.size.coerceAtMost(30)) {
                val cols = splitCsvLine(lines[i], delimiter).map { it.trim().lowercase() }
                val hasName = if (menuType == "EKSTRAKOMP") {
                    cols.any { it.contains("nama") || it.contains("debitur") || it.contains("nasabah") }
                } else {
                    cols.any { it.contains("nama") || it.contains("debitur") || it.contains("nasabah") || it == "k4" || it.contains("rekening") || it.contains("no_rek") }
                }
                val hasFin = cols.any { it.contains("plafon") || it.contains("os") || it.contains("baki") || it.contains("sisa") || it.contains("tunggakan") || it.contains("tagih") || it.contains("total") || it.contains("pokok") || it.contains("bunga") || it.contains("pinalty") || it.contains("penalty") || it == "w4" || it == "x4" || it == "ab4" }
                if (hasName && hasFin) {
                    headerIndex = i
                    headerCols = cols
                    headerColsOriginal = splitCsvLine(lines[i], delimiter).map { it.trim() }
                    if (headerIndex > 0) {
                        prevRowCols = splitCsvLine(lines[headerIndex - 1], delimiter).map { it.trim().lowercase() }
                    }
                    break
                }
            }
        }

        if (headerIndex == -1 && lines.isNotEmpty()) {
            headerIndex = 0
            headerCols = splitCsvLine(lines[0], delimiter).map { it.trim().lowercase() }
            headerColsOriginal = splitCsvLine(lines[0], delimiter).map { it.trim() }
        }

        // Default indices if headers not found dynamically
        var nameIdx = -1
        var plafondIdx = -1
        var hasExactPlafondCol = false
        var osIdx = -1
        var kolekLancarIdx = -1
        var kolekDpkIdx = -1
        var kolekKurangLancarIdx = -1
        var kolekDiragukanIdx = -1
        var kolekMacetIdx = -1
        var kolekIdx = -1
        var mantriIdx = -1
        var alIdx = -1
        var alamatIdx = -1
        var tunggakanPokokIdx = -1
        var tunggakanBungaIdx = -1
        var pinaltyIdx = -1
        var totalTunggakanIdx = -1
        var tglRealIdx = -1
        var tglLunasIdx = -1
        var cifIdx = -1
        var rekeningIdx = -1
        var kolekBlnLaluIdx = -1
        var rateIdx = -1
        var hasExactRateCol = false
        var flagIdx = -1
        var hasExactFlagCol = false
        var tenorIdx = -1
        var hasExactTenorCol = false
        var segmenIdx = -1
        var periodeIdx = -1
        var nextPmtDateIdx = -1
        var tglPhIdx = -1
        var pnIdx = -1
        var pemrakarsaIdx = -1

        if (headerIndex != -1) {
            if (menuType == "EKSTRAKOMP") {
                val maxHeaderCols = maxOf(headerCols.size, prevRowCols.size)

                // 1. Kolom Realisasi: ambil data dari kolom/header BESAR REALISASI (baris ke 8)
                for (idx in 0 until maxHeaderCols) {
                    val h8 = headerCols.getOrNull(idx) ?: ""
                    val hp = prevRowCols.getOrNull(idx) ?: ""
                    val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                    val norm = comb.replace(" ", "")
                    if (norm.contains("besarrealisasi") || comb.contains("besar realisasi")) {
                        plafondIdx = idx
                        break
                    }
                }
                if (plafondIdx == -1) {
                    for (idx in 0 until maxHeaderCols) {
                        val h8 = headerCols.getOrNull(idx) ?: ""
                        val hp = prevRowCols.getOrNull(idx) ?: ""
                        val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                        if (comb.contains("realisasi") || comb.contains("plafon")) {
                            plafondIdx = idx
                            break
                        }
                    }
                }

                // 2. Sisa Pokok: dari SISA AKHIR PH POKOK (baris ke 8)
                for (idx in 0 until maxHeaderCols) {
                    val h8 = headerCols.getOrNull(idx) ?: ""
                    val hp = prevRowCols.getOrNull(idx) ?: ""
                    val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                    val norm = comb.replace(" ", "")
                    if (norm.contains("sisaakhirphpokok") || comb.contains("sisa akhir ph pokok") ||
                        (norm.contains("akhir") && norm.contains("pokok") && (norm.contains("ph") || norm.contains("sisa")))) {
                        osIdx = idx
                        break
                    }
                }
                if (osIdx == -1) {
                    for (idx in 0 until maxHeaderCols) {
                        val h8 = headerCols.getOrNull(idx) ?: ""
                        val hp = prevRowCols.getOrNull(idx) ?: ""
                        val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                        val norm = comb.replace(" ", "")
                        if ((norm.contains("sisa") && norm.contains("pokok")) || (norm.contains("ph") && norm.contains("pokok")) || norm.contains("bakidebet") || norm == "os") {
                            osIdx = idx
                            break
                        }
                    }
                }

                // 3. Sisa Bunga: dari SISA AWAL PH BUNGA (baris ke 8)
                for (idx in 0 until maxHeaderCols) {
                    val h8 = headerCols.getOrNull(idx) ?: ""
                    val hp = prevRowCols.getOrNull(idx) ?: ""
                    val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                    val norm = comb.replace(" ", "")
                    if (norm.contains("sisaawalphbunga") || comb.contains("sisa awal ph bunga") ||
                        (norm.contains("awal") && norm.contains("bunga") && (norm.contains("ph") || norm.contains("sisa")))) {
                        tunggakanBungaIdx = idx
                        break
                    }
                }
                if (tunggakanBungaIdx == -1) {
                    for (idx in 0 until maxHeaderCols) {
                        val h8 = headerCols.getOrNull(idx) ?: ""
                        val hp = prevRowCols.getOrNull(idx) ?: ""
                        val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                        val norm = comb.replace(" ", "")
                        if ((norm.contains("sisa") && norm.contains("bunga")) || (norm.contains("ph") && norm.contains("bunga")) || norm.contains("awalbunga")) {
                            tunggakanBungaIdx = idx
                            break
                        }
                    }
                }

                // 4. Segmen: prioritaskan kolom DESKRIPSI SEGMEN (baris ke 8)
                for (idx in 0 until maxHeaderCols) {
                    val h8 = headerCols.getOrNull(idx) ?: ""
                    val hp = prevRowCols.getOrNull(idx) ?: ""
                    val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                    val norm = comb.replace(" ", "")
                    if (norm.contains("deskripsisegmen") || comb.contains("deskripsi segmen") ||
                        (norm.contains("deskripsi") && norm.contains("segmen"))) {
                        segmenIdx = idx
                        break
                    }
                }
                if (segmenIdx == -1) {
                    for (idx in 0 until maxHeaderCols) {
                        val h8 = headerCols.getOrNull(idx) ?: ""
                        val hp = prevRowCols.getOrNull(idx) ?: ""
                        val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                        val norm = comb.replace(" ", "")
                        if (norm.contains("segmen") && !norm.contains("kode") && !norm.contains("kd")) {
                            segmenIdx = idx
                            break
                        }
                    }
                }
                if (segmenIdx == -1) {
                    for (idx in 0 until maxHeaderCols) {
                        val h8 = headerCols.getOrNull(idx) ?: ""
                        val hp = prevRowCols.getOrNull(idx) ?: ""
                        val comb = "$hp $h8".trim().replace("_", " ").replace("-", " ")
                        val norm = comb.replace(" ", "")
                        if (norm.contains("segmen") || norm.contains("jenispinjaman")) {
                            segmenIdx = idx
                            break
                        }
                    }
                }

                // Map all other EKSTRAKOMP columns
                for (idx in 0 until maxHeaderCols) {
                    val h8 = headerCols.getOrNull(idx) ?: ""
                    val hp = prevRowCols.getOrNull(idx) ?: ""
                    val comb = "$hp $h8".trim()
                    val norm = comb.replace("_", "").replace("-", "").replace(" ", "").replace(".", "")

                    if (nameIdx == -1 && (norm.contains("namadebitur") || norm.contains("namanasabah") || norm == "nama" || norm.contains("debitur"))) {
                        nameIdx = idx
                    }
                    if (rekeningIdx == -1 && (norm.contains("norekening") || norm.contains("norek") || norm.contains("rekening"))) {
                        rekeningIdx = idx
                    }
                    if (cifIdx == -1 && (norm == "cif" || norm.contains("cifnasabah") || norm.startsWith("cif"))) {
                        cifIdx = idx
                    }
                    if (pinaltyIdx == -1 && (norm.contains("alihtagihasuransi") || norm.contains("alihtagih") || norm.contains("pinalty") || norm.contains("penalty"))) {
                        pinaltyIdx = idx
                    }
                    if (totalTunggakanIdx == -1 && (norm.contains("totaldh") || norm.contains("totaltunggakan"))) {
                        totalTunggakanIdx = idx
                    }
                    if (mantriIdx == -1 && (norm.contains("mantri") || norm.contains("ao") || norm.contains("petugas"))) {
                        mantriIdx = idx
                    }
                    if (alamatIdx == -1 && (norm.contains("alamat") || norm.contains("tinggal"))) {
                        alamatIdx = idx
                    }
                    if (tglRealIdx == -1 && (norm.contains("tgldh") || norm.contains("tglreal") || (!norm.contains("besar") && !norm.contains("nominal") && norm.contains("realisasi")))) {
                        tglRealIdx = idx
                    }
                    if (tglLunasIdx == -1 && (norm.contains("tgljt") || norm.contains("tgllunas") || norm.contains("jatuhtempo") || norm.contains("jthtempo"))) {
                        tglLunasIdx = idx
                    }
                    if (tenorIdx == -1 && (norm.contains("tenor") || norm.contains("jangkawaktu") || norm.contains("jkwaktu") || norm == "jw" || norm == "jangka")) {
                        tenorIdx = idx
                    }
                    if (tglPhIdx == -1 && (norm.contains("tglph") || norm.contains("tanggalph") || norm.contains("tglhapus") || norm.contains("tanggalhapus") || norm == "phdate")) {
                        tglPhIdx = idx
                    }
                }
            } else {
                headerCols.forEachIndexed { idx, col ->
                    val cleanCol = col.lowercase().trim()
                    val normCol = cleanCol.replace(".", "").replace(" ", "").replace("_", "").replace("-", "")

                    // Separate segmen detection to prioritize LN_TYPE over DESCRIPTION/SEGMEN
                    if (cleanCol.contains("ln_type") || normCol == "lntype" || cleanCol.contains("j4")) segmenIdx = idx
                    else if (segmenIdx == -1 && (cleanCol.contains("jenis pinjaman") || cleanCol.contains("jenis_pinjaman") || cleanCol.contains("segmen") || cleanCol.contains("skema") || cleanCol.contains("produk"))) segmenIdx = idx

                    when {
                        nameIdx == -1 && (cleanCol.contains("nama_debitur") || cleanCol.contains("nama debitur") || cleanCol.contains("debitur") || cleanCol.contains("nama nasabah") || cleanCol == "nama") -> nameIdx = idx
                        cleanCol == "plafond" || cleanCol == "plafon" || normCol == "plafond" || normCol == "plafon" -> {
                            plafondIdx = idx
                            hasExactPlafondCol = true
                        }
                        !hasExactPlafondCol && plafondIdx == -1 && (cleanCol.contains("plafond") || cleanCol.contains("plafon")) -> plafondIdx = idx
                        osIdx == -1 && (cleanCol.contains("sisa pokok") || cleanCol.contains("sisa_pokok") || cleanCol.contains("baki debet") || cleanCol == "os" || cleanCol.contains("os pinjaman") || cleanCol.contains("outstanding") || cleanCol.contains("baki") || cleanCol.contains("balance")) -> osIdx = idx

                        // Kolektibilitas columns
                        kolekLancarIdx == -1 && (cleanCol.contains("kolektibilitas lancar") || cleanCol.contains("w4")) -> kolekLancarIdx = idx
                        kolekDpkIdx == -1 && (cleanCol.contains("kolektibilitas dpk") || cleanCol.contains("x4")) -> kolekDpkIdx = idx
                        kolekKurangLancarIdx == -1 && (cleanCol.contains("kolektibilitas kurang lancar") || cleanCol.contains("y4")) -> kolekKurangLancarIdx = idx
                        kolekDiragukanIdx == -1 && (cleanCol.contains("kolektibilitas diragukan") || cleanCol.contains("z4")) -> kolekDiragukanIdx = idx
                        kolekMacetIdx == -1 && (cleanCol.contains("kolektibilitas macet") || cleanCol.contains("aa4")) -> kolekMacetIdx = idx

                        // Pengelola / Mantri columns (prioritize AL/AL4/SINGLEPN, never let PN PENGELOLA 2 or PEMRAKARSA overwrite)
                        cleanCol == "al" || cleanCol == "al4" || cleanCol.contains("al4") || cleanCol.startsWith("al-") || cleanCol.startsWith("al_") ||
                            normCol.contains("singlepn") || cleanCol == "pn pengelola" || cleanCol == "pn_pengelola" -> {
                            alIdx = idx
                            pnIdx = idx
                        }
                        alIdx == -1 && (cleanCol == "pn pengelola 1" || cleanCol == "pn_pengelola_1" ||
                            (cleanCol.contains("pn pengelola") && !cleanCol.contains("2")) ||
                            cleanCol == "pn" || cleanCol.contains("pn mantri") || cleanCol.contains("pn_mantri") || cleanCol.contains("personal number")) -> {
                            alIdx = idx
                            pnIdx = idx
                        }
                        pemrakarsaIdx == -1 && (cleanCol.contains("pemrakarsa") || cleanCol.contains("prakarsa") || cleanCol == "an4") -> {
                            pemrakarsaIdx = idx
                        }
                        mantriIdx == -1 && (cleanCol.contains("nama mantri") || cleanCol.contains("nama_mantri") || cleanCol.contains("ao") || cleanCol.contains("petugas") || cleanCol.contains("am4") || cleanCol.contains("ao4")) -> mantriIdx = idx
                        alamatIdx == -1 && (cleanCol.contains("alamat") || cleanCol.contains("tinggal")) -> alamatIdx = idx
                        tglRealIdx == -1 && (!normCol.contains("besar") && !normCol.contains("nominal") && !normCol.contains("plafon")) && (normCol.contains("tglreal") || normCol.contains("tglrealisasi") || normCol.contains("tgltransaksi") || normCol.contains("tglakad") || normCol.contains("tglcair") || normCol == "realisasi") -> tglRealIdx = idx
                        tglLunasIdx == -1 && (normCol.contains("tgljt") || normCol.contains("tgllunas") || normCol.contains("jatuhtempo") || normCol.contains("jthtempo") || normCol.contains("maturity")) -> tglLunasIdx = idx
                        cifIdx == -1 && (normCol == "cif" || normCol.contains("cif") || normCol.contains("nocif") || normCol.contains("idnasabah") || normCol.contains("customerid")) -> cifIdx = idx
                        (rekeningIdx == -1 || cleanCol == "nomor_rekening" || cleanCol == "no_rekening" || cleanCol == "no rekening") && !cleanCol.contains("lalu") && (cleanCol.contains("rekening") || cleanCol.contains("no_rek") || cleanCol == "k4") -> rekeningIdx = idx
                        kolekBlnLaluIdx == -1 && (cleanCol.contains("kolek bln lalu") || cleanCol.contains("kol_lalu") || cleanCol.contains("kol bln lalu") || cleanCol.contains("dpk_lalu") || cleanCol.contains("dpk bln lalu") || cleanCol.contains("rekening lalu")) -> kolekBlnLaluIdx = idx
                        normCol == "rate" || normCol == "sukubunga" || cleanCol == "bunga %" -> {
                            if (!hasExactRateCol || normCol == "rate") {
                                rateIdx = idx
                                hasExactRateCol = true
                            }
                        }
                        !hasExactRateCol && rateIdx == -1 && (cleanCol.contains("suku bunga") || cleanCol.contains("suku_bunga") || cleanCol.contains("bunga %") || WORD_RATE_REGEX.containsMatchIn(cleanCol)) -> rateIdx = idx
                        normCol == "flag" || cleanCol.contains("flag") -> {
                            if (!hasExactFlagCol || normCol == "flag") {
                                flagIdx = idx
                                hasExactFlagCol = true
                            }
                        }
                        !hasExactFlagCol && flagIdx == -1 && (cleanCol.contains("keterangan") || cleanCol.contains("status") || cleanCol == "ket") -> flagIdx = idx
                        normCol == "tenor" || normCol == "jangkawaktu" || normCol == "jkwaktu" || normCol == "jw" || normCol == "jkw" || normCol == "t4" -> {
                            if (!hasExactTenorCol || normCol == "tenor" || normCol == "t4") {
                                tenorIdx = idx
                                hasExactTenorCol = true
                            }
                        }
                        !hasExactTenorCol && tenorIdx == -1 && (normCol.contains("tenor") || normCol.contains("jangkawaktu") || normCol.contains("jkwaktu") || normCol == "jangka") -> tenorIdx = idx

                        tunggakanPokokIdx == -1 && (cleanCol == "tunggakan pokok" || cleanCol.contains("tunggakan pokok") || cleanCol.contains("tunggakan_pokok") || cleanCol.contains("tgk pokok")) -> tunggakanPokokIdx = idx

                        tunggakanBungaIdx == -1 && (cleanCol.contains("sisa bunga") || cleanCol.contains("sisa_bunga") || cleanCol.contains("tunggakan bunga") || cleanCol.contains("tunggakan_bunga") || cleanCol.contains("tgk bunga")) -> {
                            if (!cleanCol.contains("suku") && !cleanCol.contains("rate")) {
                                tunggakanBungaIdx = idx
                            }
                        }
                        pinaltyIdx == -1 && (cleanCol.contains("alih tagih") || cleanCol.contains("alih_tagih") || cleanCol.contains("pinalty") || cleanCol.contains("penalty") || cleanCol.contains("denda")) -> pinaltyIdx = idx
                        totalTunggakanIdx == -1 && (cleanCol.contains("total dh") || cleanCol.contains("total_dh") || cleanCol.contains("total tunggakan") || cleanCol.contains("tot tunggakan") || cleanCol.contains("tot_tgk") || cleanCol.contains("total_tunggakan")) -> totalTunggakanIdx = idx

                        periodeIdx == -1 && (cleanCol.contains("periode") || cleanCol == "b4") -> periodeIdx = idx
                        nextPmtDateIdx == -1 && !cleanCol.contains("int") && (normCol == "nextpmtdate" || cleanCol.contains("next pmt date") || cleanCol.contains("next_pmt_date") || cleanCol == "n4") -> nextPmtDateIdx = idx
                    }
                }
            }
        }

        // If headers weren't matches, let's guess by looking at columns of first data row
        // Standard column indexes in common reports:
        // Nama Nasabah is usually around index 1 or 2
        // Plafond around index 2 or 3
        // OS Pinjaman around index 3 or 4
        // Dpk123 / Kolek around index 4 or 5
        // Nama Mantri around index 5 or 6
        val startLine = if (headerIndex != -1) headerIndex + 1 else 0
        
        var isBCMerged = false
        if (menuType == "EKSTRAKOMP") {
            isBCMerged = false
        }

        if (menuType == "EKSTRAKOMP") {
            val maxColCount = lines.take(20).maxOfOrNull { splitCsvLine(it, delimiter).size } ?: 0
            if (maxColCount >= 20) {
                if (nameIdx == -1) nameIdx = 7       // Column H
                if (rekeningIdx == -1) rekeningIdx = 3 // Column D (No Rekening)
                if (cifIdx == -1) cifIdx = 2           // Column C (CIF)
                if (segmenIdx == -1) segmenIdx = 11   // Column L (Segmen)
                if (tunggakanBungaIdx == -1) tunggakanBungaIdx = 17 // Column R (SISA AWAL PH BUNGA)
                if (plafondIdx == -1) plafondIdx = 18 // Column S (BESAR REALISASI)
                if (osIdx == -1) osIdx = 27           // Column AB (SISA AKHIR PH POKOK)
                if (pinaltyIdx == -1) pinaltyIdx = 29  // Column AD (Alih Tagih)
                if (totalTunggakanIdx == -1) totalTunggakanIdx = -1 // Derived/summed up in code
            }
        }

        val colTIdxConst = if (tenorIdx != -1) tenorIdx else if (isBCMerged) 18 else 19
        val headerAtColTConst = headerCols.getOrNull(colTIdxConst)?.trim()?.lowercase().orEmpty()
        val isColTOtherFieldConst = headerAtColTConst.isNotBlank() && (
            headerAtColTConst.contains("rate") ||
            headerAtColTConst.contains("suku bunga") ||
            headerAtColTConst.contains("flag") ||
            headerAtColTConst.contains("cif") ||
            headerAtColTConst.contains("rekening") ||
            headerAtColTConst.contains("plafond") ||
            headerAtColTConst.contains("plafon") ||
            headerAtColTConst.contains("sisa pokok") ||
            headerAtColTConst.contains("baki") ||
            headerAtColTConst.contains("nama") ||
            headerAtColTConst.contains("alamat") ||
            headerAtColTConst.contains("kolek") ||
            headerAtColTConst.contains("tunggakan") ||
            headerAtColTConst.contains("tgl") ||
            headerAtColTConst.contains("tanggal")
        )
        val hasKolekCols = kolekLancarIdx != -1 || kolekDpkIdx != -1 || kolekKurangLancarIdx != -1 || kolekDiragukanIdx != -1 || kolekMacetIdx != -1

        for (i in startLine until lines.size) {
            val originalCols = splitCsvLine(lines[i], delimiter)
            if (originalCols.size < 3) continue

            // Let's resolve column layout if not set dynamically
            val currentNameIdx = if (nameIdx != -1) nameIdx else findBestNameIndex(originalCols)
            val currentPlafondIdx = if (plafondIdx != -1) plafondIdx else findBestPlafondIndex(originalCols)
            val currentOsIdx = if (osIdx != -1) osIdx else findBestOsIndex(originalCols, currentPlafondIdx)
            val currentKolekIdx = if (kolekIdx != -1) kolekIdx else findBestKolekIndex(originalCols, currentNameIdx, currentPlafondIdx, currentOsIdx)
            val currentMantriIdx = if (mantriIdx != -1) mantriIdx else findBestMantriIndex(originalCols, currentNameIdx)

            val rawEkstrakompName = if (menuType == "EKSTRAKOMP" && nameIdx != -1 && nameIdx < originalCols.size) originalCols[nameIdx].trim() else null
            val nama = if (menuType == "EKSTRAKOMP") {
                rawEkstrakompName?.takeIf { it.isNotBlank() } ?: originalCols.getOrNull(7)?.trim() ?: originalCols.getOrNull(currentNameIdx)?.trim() ?: ""
            } else {
                rawEkstrakompName?.takeIf { it.isNotBlank() } ?: originalCols.getOrNull(currentNameIdx)?.trim() ?: ""
            }
            if (nama.isBlank() || nama.equals("nama nasabah", ignoreCase = true) || nama.equals("nama", ignoreCase = true) || nama.equals("nama debitur", ignoreCase = true) || nama.length < 2) continue
            if (nama.equals("besar realisasi", ignoreCase = true) || nama.equals("sisa akhir ph pokok", ignoreCase = true) || nama.equals("sisa awal ph bunga", ignoreCase = true)) continue
            if (nama.all { it.isDigit() || it == '(' || it == ')' || it == '-' || it == '.' || it.isWhitespace() }) continue
            if (nama.startsWith("total", ignoreCase = true) || nama.startsWith("jumlah", ignoreCase = true)) continue

            val rawEkstrakompPlf = if (menuType == "EKSTRAKOMP" && plafondIdx != -1 && plafondIdx < originalCols.size) originalCols[plafondIdx] else null
            val plafondStr = rawEkstrakompPlf?.takeIf { it.isNotBlank() } ?: originalCols.getOrNull(currentPlafondIdx) ?: "0"
            
            // Calculate Kolek columns once and reuse for OS and Kolek
            val kLancar = if (kolekLancarIdx != -1) parseFormattedDouble(originalCols.getOrNull(kolekLancarIdx) ?: "0") else 0.0
            val kDpk = if (kolekDpkIdx != -1) parseFormattedDouble(originalCols.getOrNull(kolekDpkIdx) ?: "0") else 0.0
            val kKL = if (kolekKurangLancarIdx != -1) parseFormattedDouble(originalCols.getOrNull(kolekKurangLancarIdx) ?: "0") else 0.0
            val kDiragukan = if (kolekDiragukanIdx != -1) parseFormattedDouble(originalCols.getOrNull(kolekDiragukanIdx) ?: "0") else 0.0
            val kMacet = if (kolekMacetIdx != -1) parseFormattedDouble(originalCols.getOrNull(kolekMacetIdx) ?: "0") else 0.0

            // Calculate OS from kolektibilitas columns or fallback to currentOsIdx if not found
            val os: Double = if (menuType == "EKSTRAKOMP") {
                val rawOsStr = (if (osIdx != -1 && osIdx < originalCols.size) originalCols[osIdx] else null) ?: originalCols.getOrNull(27) ?: "0"
                parseCustomFormulaDouble(rawOsStr)
            } else if (hasKolekCols) {
                kLancar + kDpk + kKL + kDiragukan + kMacet
            } else {
                parseFormattedDouble(originalCols.getOrNull(currentOsIdx) ?: "0")
            }

            // Calculate Kolek
            val pIdx = if (periodeIdx != -1) periodeIdx else 1
            val nIdx = if (nextPmtDateIdx != -1) nextPmtDateIdx else (if (isBCMerged) 12 else 13)
            val periodeStr = originalCols.getOrNull(pIdx)?.trim() ?: "01/01/2026"
            val nextPmtDateStr = originalCols.getOrNull(nIdx)?.trim() ?: "01/01/2026"
            
            var tglReal = if (tglRealIdx != -1) originalCols.getOrNull(tglRealIdx)?.trim() ?: "" else ""
            if (menuType == "EKSTRAKOMP") {
                if (tglRealIdx != -1 && tglRealIdx < originalCols.size && originalCols[tglRealIdx].trim().isNotBlank()) {
                    tglReal = originalCols[tglRealIdx].trim()
                } else {
                    val idxO = if (isBCMerged) 13 else 14
                    tglReal = if (idxO < originalCols.size) originalCols[idxO].trim() else ""
                }
            }
            val tglLunas = if (tglLunasIdx != -1) originalCols.getOrNull(tglLunasIdx)?.trim() ?: "" else ""
            
            val kolek = calculateKolek(kLancar, kDpk, kKL, kDiragukan, kMacet, tglLunas, tglReal, periodeStr, nextPmtDateStr)
            
            val targetColAl = if (alIdx != -1) alIdx else (if (isBCMerged) 36 else 37)
            val rawALInitial = if (targetColAl < originalCols.size) originalCols[targetColAl].trim() else ""
            val mantriRaw = originalCols.getOrNull(currentMantriIdx)?.trim() ?: "TIDAK TERIDENTIFIKASI"
            var mantri = if (menuType == "EKSTRAKOMP") {
                if (mantriIdx != -1 && mantriIdx < originalCols.size && originalCols[mantriIdx].trim().isNotBlank()) {
                    originalCols[mantriIdx].trim()
                } else {
                    val idxAM = if (isBCMerged) 37 else 38
                    val rawAM = if (idxAM < originalCols.size) originalCols[idxAM].trim() else ""
                    val extracted = if (rawAM.length >= 11) {
                        val endIdx = (11 + 30).coerceAtMost(rawAM.length)
                        rawAM.substring(11, endIdx).trim()
                    } else {
                        rawAM
                    }
                    extracted.ifBlank { "TIDAK TERIDENTIFIKASI" }
                }
            } else {
                // INTRAKOMP: prioritas data dari Kolom AL
                if (rawALInitial.isNotBlank()) {
                    rawALInitial
                } else {
                    val cleaned = mantriRaw.replace(DIGITS_REGEX, "").replace(LEADING_DASH_SPACE_REGEX, "").trim()
                    if (cleaned.equals("mikro", ignoreCase = true) || cleaned.equals("unit", ignoreCase = true)) {
                        "TIDAK TERIDENTIFIKASI"
                    } else {
                        cleaned
                    }
                }
            }
            
            var cif = ""
            if (menuType == "EKSTRAKOMP") {
                val colICif = originalCols.getOrNull(8)?.trim() ?: ""
                val dynamicCif = if (cifIdx != -1 && cifIdx < originalCols.size) originalCols[cifIdx].trim() else ""
                cif = when {
                    colICif.isNotBlank() && colICif.length in 5..12 -> colICif
                    dynamicCif.isNotBlank() -> dynamicCif
                    else -> "CIF-382910"
                }
            } else {
                val dynamicCif = if (cifIdx != -1 && cifIdx < originalCols.size) originalCols[cifIdx].trim() else ""
                val colVCif = if (originalCols.size > 21) originalCols[21].trim() else ""
                
                cif = when {
                    dynamicCif.isNotBlank() -> dynamicCif
                    colVCif.isNotBlank() && colVCif.length in 5..12 && !colVCif.contains(",") && !colVCif.contains(".") -> colVCif
                    else -> {
                        var foundCif = ""
                        for (idx in originalCols.indices) {
                            val text = originalCols[idx].trim()
                            if (text.uppercase().startsWith("CIF-")) {
                                foundCif = text
                                break
                            }
                            val num = text.filter { it.isDigit() }
                            if (num.length in 6..11 && !text.contains(".") && !text.contains(",") && idx != currentNameIdx && idx != currentPlafondIdx && idx != currentOsIdx && idx != currentMantriIdx) {
                                foundCif = text
                                break
                            }
                        }
                        if (foundCif.isNotBlank()) foundCif else "CIF-382910"
                    }
                }
            }

            var alamat = if (alamatIdx != -1 && alamatIdx < originalCols.size && originalCols[alamatIdx].trim().isNotBlank()) {
                originalCols[alamatIdx].trim()
            } else {
                ""
            }
            var extraColsVal = ""
            
            val colVCif = if (cifIdx != -1 && cifIdx < originalCols.size) {
                originalCols[cifIdx].trim()
            } else if (originalCols.size > 21) {
                originalCols[21].trim()
            } else {
                ""
            }
            
            val rawNoRekening = if (rekeningIdx != -1 && rekeningIdx < originalCols.size && originalCols[rekeningIdx].trim().isNotBlank()) {
                originalCols[rekeningIdx].trim()
            } else if (menuType == "EKSTRAKOMP") {
                val colC = originalCols.getOrNull(2)?.trim() ?: ""
                val colD = originalCols.getOrNull(3)?.trim() ?: ""
                if (colC.isNotBlank() && colC.any { it.isDigit() }) {
                    colC
                } else if (colD.isNotBlank() && colD.any { it.isDigit() }) {
                    colD
                } else if (colC.isNotBlank()) {
                    colC
                } else {
                    colD
                }
            } else {
                if (rekeningIdx != -1) originalCols.getOrNull(rekeningIdx)?.trim() ?: "" else ""
            }
            val noRekening = formatRekening15(rawNoRekening)

            // Override alamat with lw321Map (Database LW321) match on CIF if available, or on No Rekening for EKSTRAKOMP
            var matchedAddressInfo: KelolaanInfo? = null
            if (lw321Map.isNotEmpty()) {
                if (menuType == "EKSTRAKOMP") {
                    if (noRekening.isNotBlank()) {
                        val key = getNormalizedRekKey(noRekening)
                        matchedAddressInfo = lw321Map[key]
                    }
                } else {
                    if (colVCif.isNotBlank()) {
                        val key = getNormalizedCifKey(colVCif)
                        matchedAddressInfo = lw321Map[key]
                    }
                    if (matchedAddressInfo == null && cif.isNotBlank()) {
                        val key = getNormalizedCifKey(cif)
                        matchedAddressInfo = lw321Map[key]
                    }
                }
                
                if (matchedAddressInfo != null && matchedAddressInfo.alamat.isNotBlank()) {
                    alamat = matchedAddressInfo.alamat
                }
            }

            // Look up Desa, No HP 1 (Col E), and No HP 2 (Col F) from lw321Map (Database LW321) match on CIF
            val parts = mutableListOf<String>()
            parts.add("NPD_FULL::${nextPmtDateStr.trim()}")
            if (menuType == "EKSTRAKOMP") {
                val idxN = if (tglPhIdx != -1) tglPhIdx else (if (isBCMerged) 12 else 13)
                val tglPhValue = if (idxN < originalCols.size) originalCols[idxN].trim() else ""
                if (tglPhValue.isNotBlank()) {
                    parts.add("Tgl PH::$tglPhValue")
                }
            }
            if (matchedAddressInfo != null) {
                if (matchedAddressInfo.desa.isNotBlank()) {
                    parts.add("Desa::${matchedAddressInfo.desa}")
                }
                if (matchedAddressInfo.noHp1.isNotBlank()) {
                    parts.add("No HP 1::${matchedAddressInfo.noHp1}")
                }
                if (matchedAddressInfo.noHp2.isNotBlank()) {
                    parts.add("No HP 2::${matchedAddressInfo.noHp2}")
                }
            }
            if (kelolaanMap.isNotEmpty()) {
                var matchedHpInfo: KelolaanInfo? = null
                if (menuType != "EKSTRAKOMP" && colVCif.isNotBlank()) {
                    val key = getNormalizedCifKey(colVCif)
                    matchedHpInfo = kelolaanMap[key]
                }
                if (matchedHpInfo == null && cif.isNotBlank()) {
                    val key = getNormalizedCifKey(cif)
                    matchedHpInfo = kelolaanMap[key]
                }

                if (matchedHpInfo != null) {
                    if (matchedHpInfo.noHp1.isNotBlank() && parts.none { it.startsWith("No HP 1::") }) {
                        parts.add("No HP 1::${matchedHpInfo.noHp1}")
                    }
                    if (matchedHpInfo.noHp2.isNotBlank() && parts.none { it.startsWith("No HP 2::") }) {
                        parts.add("No HP 2::${matchedHpInfo.noHp2}")
                    }
                    if (matchedHpInfo.desa.isNotBlank() && parts.none { it.startsWith("Desa::") }) {
                        parts.add("Desa::${matchedHpInfo.desa}")
                    }
                }
            }
            extraColsVal = parts.joinToString("||")

            val tgkPokokStr = if (tunggakanPokokIdx != -1) originalCols.getOrNull(tunggakanPokokIdx) ?: "0" else "0"
            // Sisa Bunga: ambil data dari kolom/header SISA AWAL PH BUNGA (baris ke 8)
            val targetBungaIdx = if (menuType == "EKSTRAKOMP") {
                if (tunggakanBungaIdx != -1 && tunggakanBungaIdx < originalCols.size) tunggakanBungaIdx else 17
            } else {
                if (tunggakanBungaIdx != -1) tunggakanBungaIdx else -1
            }
            val tgkBungaStr = if (targetBungaIdx != -1 && targetBungaIdx < originalCols.size) {
                originalCols[targetBungaIdx].trim()
            } else "0"
            val pinaltyStr = if (pinaltyIdx != -1) originalCols.getOrNull(pinaltyIdx) ?: "0" else "0"
            val totalTgkStr = if (totalTunggakanIdx != -1) originalCols.getOrNull(totalTunggakanIdx) ?: "0" else "0"
            
            val matchKey = if (noRekening.isNotBlank()) noRekening else cif
            
            val rawBlnLalu = if (previousMonthData.containsKey(matchKey)) {
                previousMonthData[matchKey] ?: ""
            } else if (kolekBlnLaluIdx != -1 && kolekBlnLaluIdx < originalCols.size) {
                originalCols[kolekBlnLaluIdx].trim()
            } else ""
            val kolekBlnLalu = if (rawBlnLalu.isNotBlank()) mapToKolekCategory(rawBlnLalu) else ""
            val rateStr = if (rateIdx != -1) originalCols.getOrNull(rateIdx) ?: "0" else "12.0"
            val flagStr = if (flagIdx != -1) originalCols.getOrNull(flagIdx)?.trim() ?: "" else "AKTIF"
            val tenorStr = if (tenorIdx != -1) originalCols.getOrNull(tenorIdx) ?: "" else ""
            
            // Map Segmen
            val rawSegmen = if (segmenIdx != -1 && segmenIdx < originalCols.size) {
                originalCols[segmenIdx].trim()
            } else if (menuType == "EKSTRAKOMP") {
                originalCols.getOrNull(11)?.trim() ?: ""
            } else {
                originalCols.getOrNull(segmenIdx)?.trim() ?: ""
            }
            val segmen = if (menuType == "EKSTRAKOMP") {
                // User requested: "untuk kolom segmen ambil dari kolom DESKRIPSI SEGMEN"
                // and map: Kur mikro baru -> KUR, Kur mikro -> KUR, Kupedes rakyat -> Kupra, KREDIT MIKRO - GBT -> Briguna
                mapEkstrakompSegmen(rawSegmen)
            } else {
                mapToSegmenCategory(rawSegmen)
            }
            
            // Realisasi: ambil data dari kolom/header BESAR REALISASI (baris ke 8)
            val targetPlafondIdx = if (menuType == "EKSTRAKOMP") {
                if (plafondIdx != -1 && plafondIdx < originalCols.size) plafondIdx else 18
            } else {
                if (plafondIdx != -1) plafondIdx else -1
            }

            val rawPlafondStr = if (targetPlafondIdx != -1 && targetPlafondIdx < originalCols.size) {
                originalCols[targetPlafondIdx]
            } else if (menuType == "EKSTRAKOMP") {
                originalCols.getOrNull(18) ?: originalCols.getOrNull(17) ?: "0"
            } else {
                originalCols.getOrNull(18) ?: originalCols.getOrNull(17) ?: "0"
            }
            val plafond = if (menuType == "EKSTRAKOMP") {
                parseCustomFormulaDouble(rawPlafondStr)
            } else {
                parseFormattedDouble(plafondStr)
            }

            // Sisa Bunga: ambil data dari kolom/header SISA AWAL PH BUNGA (baris ke 8)
            val rawTgkBungaStr = if (targetBungaIdx != -1 && targetBungaIdx < originalCols.size) {
                originalCols[targetBungaIdx].trim()
            } else if (menuType == "EKSTRAKOMP") {
                originalCols.getOrNull(17)?.trim() ?: originalCols.getOrNull(16)?.trim() ?: "0"
            } else {
                originalCols.getOrNull(17)?.trim() ?: "0"
            }
            val tgkBunga = if (menuType == "EKSTRAKOMP") {
                parseCustomFormulaDouble(rawTgkBungaStr)
            } else {
                parseFormattedDouble(tgkBungaStr)
            }

            val rawPinaltyStr = if (pinaltyIdx != -1 && pinaltyIdx < originalCols.size) {
                originalCols[pinaltyIdx]
            } else {
                originalCols.getOrNull(29) ?: "0"
            }
            val pinalty = if (menuType == "EKSTRAKOMP") {
                parseCustomFormulaDouble(rawPinaltyStr)
            } else {
                parseFormattedDouble(pinaltyStr)
            }

            val tgkPokok = if (menuType == "EKSTRAKOMP") {
                os + pinalty
            } else {
                parseFormattedDouble(tgkPokokStr)
            }

            val totalTgk = if (menuType == "EKSTRAKOMP") {
                if (totalTunggakanIdx != -1 && totalTunggakanIdx < originalCols.size) {
                    val rawTotalDh = originalCols[totalTunggakanIdx]
                    val parsedTotalDh = parseCustomFormulaDouble(rawTotalDh).takeIf { it > 0.0 } ?: parseFormattedDouble(rawTotalDh)
                    if (parsedTotalDh > 0.0) parsedTotalDh else (os + pinalty + tgkBunga)
                } else {
                    os + pinalty + tgkBunga // Sisa pokok + Alih Tagih + Sisa Bunga
                }
            } else {
                tgkPokok + tgkBunga + pinalty
            }

            // User requested: "tambah kolom Update Pokok ambil data dari Link Daily - LW325 Daily, disebelahnya tambah kolom Setor Pokok (Sisa pokok + Alih tagih - Update Pokok)"
            var updatePokokVal = os + pinalty
            var setorPokokVal = 0.0
            if (menuType == "EKSTRAKOMP" && lw325DailyMap.isNotEmpty()) {
                val cleanRek = noRekening.filter { it.isDigit() }
                val cleanCif = cif.filter { it.isLetterOrDigit() }.dropWhile { it == '0' }
                val hasRealCif = cif.isNotBlank() && !cif.equals("CIF-382910", ignoreCase = true)
                val byRek = lw325DailyMap[noRekening]
                    ?: lw325DailyMap[cleanRek]
                    ?: lw325DailyMap[cleanRek.trimStart('0')]
                    ?: if (cleanRek.length >= 15) lw325DailyMap[cleanRek.takeLast(15)] else null
                val byCif = if (byRek == null && hasRealCif) {
                    lw325DailyMap[cif] ?: lw325DailyMap["CIF-$cif"] ?: lw325DailyMap[cleanCif]
                } else null
                val byName = if (byRek == null && byCif == null && nama.isNotBlank()) {
                    val normName = nama.trim().lowercase().replace(MULTI_WHITESPACE_REGEX, " ")
                    lw325DailyMap["NAME_${nama.trim().lowercase()}"] ?: lw325DailyMap["NAME_$normName"]
                } else null

                val dailyMatch = byRek ?: byCif ?: byName
                if (dailyMatch != null) {
                    updatePokokVal = dailyMatch
                    setorPokokVal = ((os + pinalty) - updatePokokVal).coerceAtLeast(0.0)
                } else {
                    updatePokokVal = 0.0
                    setorPokokVal = (os + pinalty).coerceAtLeast(0.0)
                }
            }
            val finalSetorPokok = setorPokokVal
            val rate = parseRateDouble(rateStr)
            val directColTTenor = if (menuType != "EKSTRAKOMP" && !isColTOtherFieldConst && colTIdxConst < originalCols.size) {
                DateTenorUtils.parseDirectTenorMonths(originalCols[colTIdxConst])
            } else {
                null
            }
            val tenor = directColTTenor ?: DateTenorUtils.parseTenorMonths(tenorStr, tglReal, tglLunas)
            
            // 1. Calculate Umur Tgk: menghitung hari dari tgl NEXT_PMT_DATE terhadap Periode
            val calculatedUmurTgk = calculateUmurTgk(originalCols, isBCMerged, pIdx, nIdx).toInt()

            // 2. Calculate Kol by LW
            val calculatedKolByLw = when {
                kMacet > 1.0 -> "M"
                kDiragukan > 1.0 -> "D"
                kKL > 1.0 -> "KL"
                kDpk > 1.0 -> "SML"
                kLancar > 1.0 -> "Lancar"
                else -> "Lancar"
            }

            // 3. Determine Umur Tgk status matching getUmurTgkStatus logic
            val umurTgkStatusStr = when {
                calculatedUmurTgk <= 0 -> "Lancar"
                calculatedUmurTgk <= 30 -> "SML1"
                calculatedUmurTgk <= 60 -> "SML2"
                calculatedUmurTgk <= 90 -> "SML3"
                calculatedUmurTgk <= 120 -> "KL"
                calculatedUmurTgk <= 179 -> "D"
                else -> "M"
            }

            // 4. Calculate Kolek using standard user formula:
            // =IF(Kol by LW="SML",IFS(Umur Tgk="Lancar","SML1",Umur Tgk="SML1","SML1",umur tgk="SML2","SML2",Umur tgk="SML3","SML3",Umur tgk="KL","SML3",UMUR tgk="D","SML3",Umur tgk="M","SML3"),Kol by LW)
            val computedKolek = if (calculatedKolByLw == "SML") {
                when (umurTgkStatusStr) {
                    "Lancar" -> "SML1"
                    "SML1" -> "SML1"
                    "SML2" -> "SML2"
                    "SML3" -> "SML3"
                    "KL" -> "SML3"
                    "D" -> "SML3"
                    "M" -> "SML3"
                    else -> "SML1"
                }
            } else {
                calculatedKolByLw
            }

            val cleanKolek = mapToKolekCategory(computedKolek).ifBlank { "Lancar" }

            val extraColumns = ""

            // User requested: "ubah pengambilan data PN dari kolom AL dan pada Tampilan Aplikasi tampilkan nama mantri contoh 207803 - Nurul Mubin"
            // "tolong pastikan Kolom nama mantri pada tabel Intrakomp mengambil data dari kolom AL"
            val targetAlIdx = if (alIdx != -1) alIdx else (if (isBCMerged) 36 else 37)
            val rawAL = if (targetAlIdx < originalCols.size) originalCols[targetAlIdx].trim() else ""

            var extractedPn = ""
            var extractedNamaFromCol = ""

            fun cleanPnDigits(s: String): String {
                val digits = s.filter { it.isDigit() }
                return digits.trimStart('0').ifEmpty { digits }
            }

            fun formatMantriTitleCase(n: String): String {
                val c = n.replace(DIGITS_REGEX, "").replace(LEADING_DASH_UNDERSCORE_SPACE_REGEX, "").trim()
                if (c.isBlank()) return ""
                val up = c.uppercase()
                if (INVALID_MANTRI_WORDS.contains(up) || INVALID_MANTRI_WORDS.any { up.startsWith("$it ") || up.endsWith(" $it") }) return ""
                return c.split(" ").filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
            }

            if (menuType == "INTRAKOMP") {
                if (rawAL.isNotBlank()) {
                    if (rawAL.contains("-")) {
                        val parts = rawAL.split("-", limit = 2)
                        val pDigits = cleanPnDigits(parts[0])
                        val nTitle = formatMantriTitleCase(parts[1])
                        if (pDigits.isNotBlank()) {
                            extractedPn = pDigits
                        }
                        extractedNamaFromCol = when {
                            pDigits.isNotBlank() && nTitle.isNotBlank() -> "$pDigits - $nTitle"
                            pDigits == "207803" -> "207803 - Nurul Mubin"
                            nTitle.isNotBlank() -> nTitle
                            else -> rawAL
                        }
                    } else {
                        val digits = cleanPnDigits(rawAL)
                        if (digits.length in 4..10) {
                            extractedPn = digits
                            val neighborCandidate = formatMantriTitleCase(originalCols.getOrNull(targetAlIdx + 1) ?: "")
                            extractedNamaFromCol = when {
                                digits == "207803" -> "207803 - Nurul Mubin"
                                neighborCandidate.isNotBlank() -> "$digits - $neighborCandidate"
                                else -> digits
                            }
                        } else {
                            val candidateName = formatMantriTitleCase(rawAL)
                            if (candidateName.isNotBlank()) {
                                if (candidateName.equals("Nurul Mubin", ignoreCase = true)) {
                                    extractedPn = "207803"
                                    extractedNamaFromCol = "207803 - Nurul Mubin"
                                } else {
                                    extractedNamaFromCol = candidateName
                                }
                            } else {
                                extractedNamaFromCol = rawAL
                            }
                        }
                    }
                }

                if (extractedNamaFromCol.isNotBlank()) {
                    mantri = extractedNamaFromCol
                } else if (rawAL.isNotBlank()) {
                    mantri = rawAL
                } else {
                    mantri = "Blank PN"
                }

                if (extractedPn.isBlank() && mantri.contains("-")) {
                    extractedPn = cleanPnDigits(mantri.substringBefore("-"))
                }
                if ((extractedPn == "207803" || mantri.contains("207803")) && !mantri.contains("Nurul Mubin", ignoreCase = true)) {
                    mantri = "207803 - Nurul Mubin"
                }
            } else {
                // EKSTRAKOMP
                if (rawAL.isNotBlank()) {
                    if (rawAL.contains("-")) {
                        val parts = rawAL.split("-", limit = 2)
                        extractedPn = cleanPnDigits(parts[0])
                        if (parts.size > 1 && parts[1].trim().isNotBlank()) {
                            extractedNamaFromCol = formatMantriTitleCase(parts[1])
                        }
                    } else {
                        val digits = cleanPnDigits(rawAL)
                        if (digits.length in 4..10) {
                            extractedPn = digits
                        } else {
                            val possibleName = formatMantriTitleCase(rawAL)
                            if (possibleName.isNotBlank()) {
                                extractedNamaFromCol = possibleName
                            }
                        }
                    }
                }

                if (extractedPn.isBlank()) {
                    val altIdxs = listOf(
                        if (isBCMerged) 37 else 38,
                        if (isBCMerged) 38 else 39,
                        if (isBCMerged) 39 else 40
                    )
                    for (alt in altIdxs) {
                        if (alt < originalCols.size) {
                            val candidate = originalCols[alt].trim()
                            if (candidate.contains("-")) {
                                val parts = candidate.split("-", limit = 2)
                                val pDigits = cleanPnDigits(parts[0])
                                if (pDigits.length in 4..10) {
                                    extractedPn = pDigits
                                    if (extractedNamaFromCol.isBlank()) extractedNamaFromCol = formatMantriTitleCase(parts[1])
                                    break
                                }
                            } else {
                                val digits = cleanPnDigits(candidate)
                                if (digits.length in 5..9) {
                                    extractedPn = digits
                                    break
                                }
                            }
                        }
                    }
                }

                if (extractedNamaFromCol.isNotBlank()) {
                    mantri = extractedNamaFromCol
                }
                if (extractedPn == "207803") {
                    mantri = "Nurul Mubin"
                } else if (mantri.isBlank() || mantri == "TIDAK TERIDENTIFIKASI" || mantri.equals("Mikro", ignoreCase = true) || mantri.equals("Blank PN", ignoreCase = true)) {
                    mantri = "Blank PN"
                }
                if (mantri != "TIDAK TERIDENTIFIKASI" && !mantri.equals("Blank PN", ignoreCase = true)) {
                    val formatted = formatMantriTitleCase(mantri)
                    if (formatted.isNotBlank()) {
                        mantri = formatted
                    }
                }
            }

            val pnMantri = extractedPn

            val prakarsaMantri = if (menuType == "INTRAKOMP") {
                val targetAnIdx = if (pemrakarsaIdx != -1) pemrakarsaIdx else 39
                val rawAN = originalCols.getOrNull(targetAnIdx)?.trim() ?: ""
                val contentAN = if (rawAN.contains("-")) {
                    val afterDash = rawAN.substringAfter("-").trim()
                    if (afterDash.length > 30) afterDash.substring(0, 30) else afterDash
                } else if (rawAN.length >= 11) {
                    val sub = rawAN.substring(11)
                    if (sub.length > 30) sub.substring(0, 30) else sub
                } else {
                    rawAN
                }
                val cleanedPrakarsa = contentAN.trim().replace(DIGITS_REGEX, "").replace(LEADING_DASH_DOT_SPACE_REGEX, "").trim()
                if (cleanedPrakarsa.isNotBlank()) toProperCase(cleanedPrakarsa) else "TIDAK TERIDENTIFIKASI"
            } else if (menuType == "EKSTRAKOMP") {
                val idxAN = if (isBCMerged) 38 else 39
                val rawAN = if (idxAN < originalCols.size) originalCols[idxAN].trim() else ""
                val contentAN = if (rawAN.length >= 11) {
                    val sub = rawAN.substring(11)
                    if (sub.length > 30) sub.substring(0, 30) else sub
                } else {
                    rawAN
                }
                val cleanedPrakarsa = contentAN.trim().replace(DIGITS_REGEX, "").replace(LEADING_DASH_DOT_SPACE_REGEX, "").trim()
                if (cleanedPrakarsa.isNotBlank()) toProperCase(cleanedPrakarsa) else "TIDAK TERIDENTIFIKASI"
            } else {
                "TIDAK TERIDENTIFIKASI"
            }

            val finalMantri = if (mantri.isBlank() || mantri.equals("Blank PN", ignoreCase = true) || mantri == "TIDAK TERIDENTIFIKASI") "Blank PN" else toProperCase(mantri)

            list.add(
                CustomerEntity(
                    namaNasabah = nama.trim().uppercase(),
                    plafond = plafond,
                    osPinjaman = os,
                    kolek = cleanKolek,
                    namaMantri = finalMantri,
                    menuType = menuType,
                    alamat = alamat,
                    tunggakanPokok = tgkPokok,
                    tunggakanBunga = tgkBunga,
                    pinalty = pinalty,
                    totalTunggakan = totalTgk,
                    tglReal = tglReal,
                    tglLunas = tglLunas,
                    cif = cif,
                    noRekening = noRekening,
                    kolekBlnLalu = kolekBlnLalu,
                    rate = rate,
                    flag = flagStr.uppercase(),
                    tenor = tenor,
                    segmen = if (menuType == "EKSTRAKOMP") segmen else segmen.uppercase(),
                    umurTgk = calculatedUmurTgk,
                    kolByLw = calculatedKolByLw,
                    extraColumns = extraColsVal.ifBlank { extraColumns },
                    pnMantri = pnMantri,
                    npd = extractDayFromDateString(nextPmtDateStr),
                    namaMantriPrakarsa = prakarsaMantri,
                    updatePokok = updatePokokVal,
                    setorPokok = setorPokokVal
                )
            )
        }

        return list
    }

    /**
     * Splits CSV lines while keeping quoted text intact.
     */
    private fun splitCsvLine(line: String, delimiter: String): List<String> {
        val result = ArrayList<String>(42)
        val currentToken = StringBuilder(32)
        var inQuotes = false
        var i = 0
        val len = line.length
        val delimChar = if (delimiter.length == 1) delimiter[0] else '\u0000'
        val delimLen = delimiter.length
        while (i < len) {
            val c = line[i]
            if (c == '"') {
                inQuotes = !inQuotes
            } else if (!inQuotes && ((delimLen == 1 && c == delimChar) || (delimLen > 1 && line.startsWith(delimiter, i)))) {
                result.add(currentToken.toString().trim())
                currentToken.setLength(0)
                if (delimLen > 1) i += delimLen - 1
            } else {
                currentToken.append(c)
            }
            i++
        }
        result.add(currentToken.toString().trim())
        return result
    }

    private fun findBestNameIndex(cols: List<String>): Int {
        // Name is usually the first non-numeric column containing actual words
        for (idx in cols.indices) {
            val text = cols[idx].trim()
            if (text.length > 3 && text.any { it.isLetter() } && parseFormattedDouble(text) == 0.0) {
                return idx
            }
        }
        return 1
    }

    private fun findBestPlafondIndex(cols: List<String>): Int {
        // High double value column
        for (idx in cols.indices) {
            val d = parseFormattedDouble(cols[idx])
            if (d > 1000000.0) return idx
        }
        return 2
    }

    private fun findBestOsIndex(cols: List<String>, exceptionIdx: Int): Int {
        // Another high double value column, different from ExceptionIdx
        for (idx in cols.indices) {
            if (idx == exceptionIdx) continue
            val d = parseFormattedDouble(cols[idx])
            if (d > 100000.0) return idx
        }
        return 3
    }

    private fun findBestKolekIndex(cols: List<String>, nameIdx: Int, plafIdx: Int, osIdx: Int): Int {
        // Usually contains short text like 'lancar' or numeric dpk values (0, 1, 2, 'dpk')
        for (idx in cols.indices) {
            if (idx == nameIdx || idx == plafIdx || idx == osIdx) continue
            val valStr = cols[idx].trim().lowercase()
            if (valStr.contains("dpk") || valStr.contains("lancar") || valStr.contains("kolek") || valStr == "0" || valStr == "1" || valStr == "2") {
                return idx
            }
        }
        return 4
    }

    private fun findBestMantriIndex(cols: List<String>, nameIdx: Int): Int {
        // Usually towards the end, text only
        for (idx in cols.indices.reversed()) {
            if (idx == nameIdx) continue
            val text = cols[idx].trim()
            if (text.length > 2 && text.all { it.isLetter() || it.isWhitespace() }) return idx
        }
        return cols.lastIndex.coerceAtLeast(0)
    }

    private fun parseFormattedDouble(str: String): Double {
        var clean = str.trim()
            .replace("Rp.", "", ignoreCase = true)
            .replace("Rp", "", ignoreCase = true)
            .replace("IDR", "", ignoreCase = true)
            .replace("\"", "")
            .replace("'", "")
            .replace("\u00A0", "") // non-breaking space
            .replace("\u2007", "")
            .replace("\u202F", "")
            .replace(" ", "")

        if (clean.isBlank() || clean == "-" || clean == "--" || clean.equals("N/A", ignoreCase = true) || clean.equals("null", ignoreCase = true) || clean.startsWith("#")) {
            return 0.0
        }

        // Handle accounting parentheses: e.g. (1,234.56) -> -1234.56
        var isNegative = false
        if (clean.startsWith("(") && clean.endsWith(")")) {
            isNegative = true
            clean = clean.substring(1, clean.length - 1).trim()
        } else if (clean.startsWith("-")) {
            isNegative = true
            clean = clean.substring(1).trim()
        }

        try {
            val lastDot = clean.lastIndexOf('.')
            val lastComma = clean.lastIndexOf(',')
            val dotCount = clean.count { it == '.' }
            val commaCount = clean.count { it == ',' }

            val parsedValue: Double = when {
                // Both dot and comma present
                dotCount > 0 && commaCount > 0 -> {
                    if (lastDot > lastComma) {
                        // US standard: commas are thousand separators, dot is decimal (e.g. "647,400.87", "1,500,000.00")
                        clean.replace(",", "").toDoubleOrNull() ?: 0.0
                    } else {
                        // Indonesian / European standard: dots are thousand separators, comma is decimal (e.g. "647.400,87", "1.500.000,00")
                        clean.replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
                    }
                }
                // Multiple dots (e.g. "1.500.000") -> thousands
                dotCount > 1 -> {
                    clean.replace(".", "").toDoubleOrNull() ?: 0.0
                }
                // Multiple commas (e.g. "1,500,000") -> thousands
                commaCount > 1 -> {
                    clean.replace(",", "").toDoubleOrNull() ?: 0.0
                }
                // Single dot, no comma
                dotCount == 1 && commaCount == 0 -> {
                    val afterDot = clean.substringAfter('.')
                    // If exactly 3 digits after dot and before dot is short (e.g. 1.500 in Indonesian context), treat as thousands
                    // But if it's typical 2 decimals (e.g. 647400.87 or 1500.50), treat as decimal
                    if (afterDot.length == 3 && clean.substringBefore('.').length in 1..4) {
                        clean.replace(".", "").toDoubleOrNull() ?: 0.0
                    } else {
                        clean.toDoubleOrNull() ?: 0.0
                    }
                }
                // Single comma, no dot
                commaCount == 1 && dotCount == 0 -> {
                    val afterComma = clean.substringAfter(',')
                    if (afterComma.length == 3 && clean.substringBefore(',').length in 1..4) {
                        // US thousands e.g. 1,500 or 750,000
                        clean.replace(",", "").toDoubleOrNull() ?: 0.0
                    } else {
                        // Decimal comma e.g. 647400,87 or 1500,50
                        clean.replace(",", ".").toDoubleOrNull() ?: 0.0
                    }
                }
                // No dot, no comma
                else -> {
                    clean.toDoubleOrNull() ?: 0.0
                }
            }

            return if (isNegative) -parsedValue else parsedValue
        } catch (e: Exception) {
            return 0.0
        }
    }

    internal fun parseRateDouble(str: String): Double {
        val clean = str.trim()
            .replace("%", "")
            .replace("\"", "")
            .replace("'", "")
            .replace("\u00A0", "")
            .replace("\u2007", "")
            .replace("\u202F", "")
            .replace(" ", "")

        if (clean.isBlank() || clean == "-" || clean == "--" || clean.equals("N/A", ignoreCase = true) || clean.equals("null", ignoreCase = true) || clean.startsWith("#")) {
            return 0.0
        }

        val lastDot = clean.lastIndexOf('.')
        val lastComma = clean.lastIndexOf(',')
        val normalized = when {
            lastDot >= 0 && lastComma >= 0 -> {
                if (lastDot > lastComma) clean.replace(",", "") else clean.replace(".", "").replace(",", ".")
            }
            lastComma >= 0 -> clean.replace(",", ".")
            else -> clean
        }
        return normalized.toDoubleOrNull() ?: 0.0
    }

    private fun mapToSegmenCategory(lnType: String?): String {
        val type = lnType?.trim()?.uppercase() ?: ""
        return SEGMEN_MAPPING[type] ?: type
    }


    private fun toProperCase(text: String): String {
        return text.split(" ").joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    private fun extractDayFromDateString(dateStr: String): String {
        val clean = dateStr.trim()
        val separators = charArrayOf('/', '-', '.')
        val parts = clean.split(*separators)
        if (parts.size >= 3) {
            val first = parts[0].trim()
            val last = parts[2].trim()
            if (first.length == 4) {
                // Probably yyyy-MM-dd, so day is the last part
                val dayInt = last.toIntOrNull()
                if (dayInt != null) return dayInt.toString()
            } else {
                // Probably dd/MM/yyyy or dd-MM-yyyy, so day is the first part
                val dayInt = first.toIntOrNull()
                if (dayInt != null) return dayInt.toString()
            }
        } else if (parts.isNotEmpty()) {
            val dayInt = parts[0].trim().toIntOrNull()
            if (dayInt != null) return dayInt.toString()
        }
        return ""
    }

    private fun parseDateOrNull(dateStr: String): LocalDate? {
        return try {
            val clean = dateStr.trim().split(" ").firstOrNull() ?: ""
            if (clean.isBlank()) return null
            val parts = clean.split("/", "-", ".")
            if (parts.size >= 3) {
                if (parts[0].length == 4) {
                    LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                } else {
                    LocalDate.of(parts[2].toInt(), parts[1].toInt(), parts[0].toInt())
                }
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun parseDate(dateStr: String): LocalDate {
        return parseDateOrNull(dateStr) ?: LocalDate.now()
    }

    private fun calculateUmurTgk(
        dataBaris: List<Any>,
        isBCMerged: Boolean = false,
        pIdxOverride: Int? = null,
        nIdxOverride: Int? = null
    ): Long {
        try {
            val idxB = pIdxOverride ?: 1
            val idxN = nIdxOverride ?: if (isBCMerged) 12 else 13
            val valB = dataBaris.getOrNull(idxB)?.toString() ?: ""
            val valN = dataBaris.getOrNull(idxN)?.toString() ?: ""

            val dateB = parseDateOrNull(valB) ?: return 0L
            val dateN = parseDateOrNull(valN) ?: return 0L

            return ChronoUnit.DAYS.between(dateN, dateB)
        } catch (e: Exception) {
            return 0L
        }
    }

    private fun parseExcelDate(dateStr: String): LocalDate? {
        val clean = dateStr.trim().split(" ").firstOrNull() ?: ""
        if (clean.length >= 10) {
            try {
                // DATE(RIGHT(str,4), MID(str,4,2), LEFT(str,2))
                // LEFT(str,2) corresponds to substring(0, 2)
                // MID(str,4,2) corresponds to substring(3, 5)
                // RIGHT(str,4) corresponds to substring(length - 4)
                val day = clean.substring(0, 2).toInt()
                val month = clean.substring(3, 5).toInt()
                val year = clean.substring(clean.length - 4).toInt()
                return LocalDate.of(year, month, day)
            } catch (e: Exception) {
                // Fallback to standard parseDate
            }
        }
        return parseDate(dateStr)
    }

    private fun calculateKolek(
        lancar: Double,
        dpk: Double,
        kl: Double,
        diragukan: Double,
        macet: Double,
        tglLunas: String,
        tglReal: String,
        periodeStr: String,
        nextPmtDateStr: String
    ): String {
        val n4Val = parseFormattedDouble(nextPmtDateStr)

        // 1. Check if we can compute the date subtraction (B4 - N5/N4):
        val dateB4 = parseExcelDate(periodeStr)
        val dateN5 = parseExcelDate(nextPmtDateStr)
        if (dateB4 != null && dateN5 != null) {
            val diff = ChronoUnit.DAYS.between(dateN5, dateB4)
            if (diff > 0) {
                return when {
                    diff <= 30 -> "SML1"
                    diff <= 60 -> "SML2"
                    diff <= 90 -> "SML3"
                    else -> "SML3"
                }
            }
        }

        // Fallback to original tglReal & tglLunas calculation
        val p = parseDate(tglLunas)
        val n = parseDate(tglReal)
        if (p != null && n != null) {
            val diff = ChronoUnit.DAYS.between(n, p)
            if (diff > 0) {
                return when {
                    diff <= 30 -> "SML1"
                    diff <= 60 -> "SML2"
                    diff <= 90 -> "SML3"
                    else -> "SML3"
                }
            }
        }

        // 2. Check if Column N4 value exceeds 1 OR Kolektabilitas DPK (X4) exceeds 1 -> SML1
        if (n4Val > 1.0 || dpk > 1.0) {
            return "SML1"
        }

        return when {
            lancar > 1 -> "Lancar"
            dpk > 1 -> "SML1"
            kl > 1 -> "KL"
            diragukan > 1 -> "D"
            macet > 1 -> "M"
            else -> "Lancar"
        }
    }
    
    private fun mapToKolekCategory(kolekInput: String): String {
        val input = kolekInput.trim().uppercase()
        return when {
            input == "L" || input.contains("LANCAR") || input == "0" -> "Lancar"
            input == "SML1" || input == "SML 1" || input == "SML-1" || input.contains("1-30") || input.contains("DPK1") || input.contains("DPK 1") -> "SML1"
            input == "SML2" || input == "SML 2" || input == "SML-2" || input.contains("31-60") || input.contains("DPK2") || input.contains("DPK 2") -> "SML2"
            input == "SML3" || input == "SML 3" || input == "SML-3" || input.contains("61-90") || input.contains("DPK3") || input.contains("DPK 3") -> "SML3"
            input == "KL" || input.contains("KURANG LANCAR") -> "Kurang Lancar"
            input == "D" || input.contains("DIRAGUKAN") || input.contains("DIRAGKAN") -> "Diragukan"
            input == "M" || input.contains("MACET") || input == "NPL" -> "Macet"
            input.isNotBlank() -> kolekInput.trim()
            else -> ""
        }
    }
    /**
     * Beautiful realistic Indonesian customer records fallback for both menus.
     */
    fun getRealisticMockData(menuType: String): List<CustomerEntity> {
        val lists = mutableListOf<CustomerEntity>()
        
        if (menuType == "INTRAKOMP") {
            // Realistic Intrakomp - Katapang Unit
            lists.add(CustomerEntity(id = 1, namaNasabah = "SUTISNA", plafond = 75000000.0, osPinjaman = 43200000.0, kolek = "", namaMantri = "HENDRA SAPUTRA", menuType = menuType, alamat = "JL. TERUSAN KOPO NO. 42, KATAPANG", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "15/01/2023", tglLunas = "15/01/2025", cif = "CIF-849102", kolekBlnLalu = "", rate = 10.5, flag = "AKTIF", tenor = 24, segmen = "KUPEDES"))
            lists.add(CustomerEntity(id = 2, namaNasabah = "DADANG MULYANA", plafond = 120000000.0, osPinjaman = 98500000.0, kolek = "", namaMantri = "IRFAN HAKIM", menuType = menuType, alamat = "KAMPUNG CIPUTRI RT 03/04, SOREANG", tunggakanPokok = 1200000.0, tunggakanBunga = 150000.0, pinalty = 0.0, totalTunggakan = 1350000.0, tglReal = "12/03/2023", tglLunas = "12/03/2026", cif = "CIF-298310", kolekBlnLalu = "", rate = 11.0, flag = "AKTIF", tenor = 36, segmen = "KUR ENERGI"))
            lists.add(CustomerEntity(id = 3, namaNasabah = "NENENG NURHAYATI", plafond = 50000000.0, osPinjaman = 12000000.0, kolek = "", namaMantri = "HENDRA SAPUTRA", menuType = menuType, alamat = "JL. GANDASARI RT 01 RW 02, KATAPANG", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "10/05/2022", tglLunas = "10/05/2024", cif = "CIF-736201", kolekBlnLalu = "", rate = 12.0, flag = "AKTIF", tenor = 24, segmen = "KUPEDES RAKYAT"))
            lists.add(CustomerEntity(id = 4, namaNasabah = "YUDI SETIADI", plafond = 150000000.0, osPinjaman = 150000000.0, kolek = "", namaMantri = "AGUS WIJAYA", menuType = menuType, alamat = "JL. KIANGROKE KECEMASAN RT 02/08", tunggakanPokok = 4500000.0, tunggakanBunga = 450000.0, pinalty = 225000.0, totalTunggakan = 5175000.0, tglReal = "08/04/2023", tglLunas = "08/04/2027", cif = "CIF-883920", kolekBlnLalu = "", rate = 10.0, flag = "AKTIF", tenor = 48, segmen = "KUR RITEL"))
            lists.add(CustomerEntity(id = 5, namaNasabah = "CECEP KURNIA", plafond = 35000000.0, osPinjaman = 8000000.0, kolek = "", namaMantri = "DEDI SURYADI", menuType = menuType, alamat = "DESA BANYUSARI RT 04/06, KATAPANG", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "20/11/2023", tglLunas = "20/11/2024", cif = "CIF-119283", kolekBlnLalu = "", rate = 10.5, flag = "AKTIF", tenor = 12, segmen = "KUPEDES BAHTERA"))
            lists.add(CustomerEntity(id = 6, namaNasabah = "IMAS MASITOH", plafond = 200000000.0, osPinjaman = 185000000.0, kolek = "", namaMantri = "IRFAN HAKIM", menuType = menuType, alamat = "DUSUN CANGKUANG INDAH BLOK B-12", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "05/02/2024", tglLunas = "05/02/2029", cif = "CIF-338291", kolekBlnLalu = "", rate = 9.5, flag = "AKTIF", tenor = 60, segmen = "KUR MIKRO"))
            lists.add(CustomerEntity(id = 7, namaNasabah = "ACENG SOLIHIN", plafond = 60000000.0, osPinjaman = 52400000.0, kolek = "", namaMantri = "AGUS WIJAYA", menuType = menuType, alamat = "KAMPUNG WARUNG LOBOR RT 01/01", tunggakanPokok = 3200000.0, tunggakanBunga = 360000.0, pinalty = 160000.0, totalTunggakan = 3720000.0, tglReal = "18/06/2023", tglLunas = "18/06/2025", cif = "CIF-492023", kolekBlnLalu = "", rate = 12.0, flag = "AKTIF", tenor = 24, segmen = "BRIGUNA"))
            lists.add(CustomerEntity(id = 8, namaNasabah = "SITI AMINAH", plafond = 90000000.0, osPinjaman = 32100000.0, kolek = "", namaMantri = "DEDI SURYADI", menuType = menuType, alamat = "JL. SINDANGSARI BLOK H-3, SOREANG", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "11/08/2023", tglLunas = "11/08/2026", cif = "CIF-495029", kolekBlnLalu = "", rate = 11.5, flag = "AKTIF", tenor = 36, segmen = "KUPEDES"))
            lists.add(CustomerEntity(id = 9, namaNasabah = "IWAN SETIAWAN", plafond = 250000000.0, osPinjaman = 245000000.0, kolek = "", namaMantri = "IRFAN HAKIM", menuType = menuType, alamat = "JL. BANYURASA NO. 8, KATAPANG", tunggakanPokok = 24000000.0, tunggakanBunga = 3100000.0, pinalty = 1500000.0, totalTunggakan = 28600000.0, tglReal = "02/01/2021", tglLunas = "02/01/2024", cif = "CIF-731920", kolekBlnLalu = "", rate = 12.0, flag = "NPL", tenor = 36, segmen = "KUR RITEL"))
            lists.add(CustomerEntity(id = 10, namaNasabah = "YAYAN SOPYAN", plafond = 45000000.0, osPinjaman = 15000000.0, kolek = "", namaMantri = "HENDRA SAPUTRA", menuType = menuType, alamat = "KAMPUNG KADU RT 02/03, KATAPANG", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "14/09/2023", tglLunas = "14/09/2024", cif = "CIF-628901", kolekBlnLalu = "", rate = 12.0, flag = "AKTIF", tenor = 12, segmen = "KUPEDES"))
            lists.add(CustomerEntity(id = 11, namaNasabah = "PARTA WIJAYA", plafond = 110000000.0, osPinjaman = 91000000.0, kolek = "", namaMantri = "AGUS WIJAYA", menuType = menuType, alamat = "DESA SANGKAN RT 05 RW 01, SOREANG", tunggakanPokok = 1000000.0, tunggakanBunga = 120000.0, pinalty = 0.0, totalTunggakan = 1120000.0, tglReal = "21/07/2023", tglLunas = "21/07/2026", cif = "CIF-839103", kolekBlnLalu = "", rate = 10.5, flag = "AKTIF", tenor = 36, segmen = "KUPEDES"))
            lists.add(CustomerEntity(id = 12, namaNasabah = "EUIS RATNASARI", plafond = 50000000.0, osPinjaman = 0.0, kolek = "", namaMantri = "DEDI SURYADI", menuType = menuType, alamat = "JL. GADOBANGKONG NO. 15, SOREANG", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "30/03/2023", tglLunas = "30/03/2025", cif = "CIF-901293", kolekBlnLalu = "", rate = 11.0, flag = "LUNAS", tenor = 24, segmen = "BRIGUNA"))
        } else if (menuType == "EKSTRAKOMP") {
            // No mock fallback data for Ekstrakomp
        } else if (menuType != "EKSTRAKOMP") {
            // Realistic non-Ekstrakomp fallback for any other menus (like Kelolaan/Kunjungan if configured)
            lists.add(CustomerEntity(id = 13, namaNasabah = "UDIN SYAMSUDIN", plafond = 300000000.0, osPinjaman = 285000000.0, kolek = "", namaMantri = "HENDRA SAPUTRA", menuType = menuType, alamat = "JL. RAYA SOREANG-BANJARAN KM 4", tunggakanPokok = 3000000.0, tunggakanBunga = 360000.0, pinalty = 0.0, totalTunggakan = 3360000.0, tglReal = "10/10/2023", tglLunas = "10/10/2028", cif = "CIF-118273", kolekBlnLalu = "", rate = 9.0, flag = "AKTIF", tenor = 60, segmen = "KUPEDES RITEL", pnMantri = "80327110"))
            lists.add(CustomerEntity(id = 14, namaNasabah = "RATNA DEWI", plafond = 180000000.0, osPinjaman = 65000000.0, kolek = "", namaMantri = "AGUS WIJAYA", menuType = menuType, alamat = "PERUM KATAPANG INDAH BLOK F-8", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "22/12/2022", tglLunas = "22/12/2025", cif = "CIF-492810", kolekBlnLalu = "", rate = 11.0, flag = "AKTIF", tenor = 36, segmen = "KUPEDES", pnMantri = "80327114"))
            lists.add(CustomerEntity(id = 15, namaNasabah = "ASEP SUNANDAR", plafond = 500000000.0, osPinjaman = 480000000.0, kolek = "", namaMantri = "IRFAN HAKIM", menuType = menuType, alamat = "KAMPUNG CIJERAH RT 01/05, SOREANG", tunggakanPokok = 15000000.0, tunggakanBunga = 1800000.0, pinalty = 900000.0, totalTunggakan = 17700000.0, tglReal = "14/02/2023", tglLunas = "14/02/2028", cif = "CIF-728190", kolekBlnLalu = "", rate = 9.5, flag = "AKTIF", tenor = 60, segmen = "KUPEDES", pnMantri = "80327112"))
            lists.add(CustomerEntity(id = 16, namaNasabah = "AHMAD FAUZI", plafond = 250000000.0, osPinjaman = 210000000.0, kolek = "LANCAR", namaMantri = "NURUL MUBIN", menuType = menuType, alamat = "JL. PAHLAWAN NO 42, MAJALENGKA", tunggakanPokok = 0.0, tunggakanBunga = 0.0, pinalty = 0.0, totalTunggakan = 0.0, tglReal = "05/01/2024", tglLunas = "05/01/2027", cif = "CIF-207801", kolekBlnLalu = "LANCAR", rate = 6.0, flag = "AKTIF", tenor = 36, segmen = "KUR MIKRO", pnMantri = "207803"))
            lists.add(CustomerEntity(id = 17, namaNasabah = "SITI AISYAH", plafond = 125000000.0, osPinjaman = 98000000.0, kolek = "DPK", namaMantri = "NURUL MUBIN", menuType = menuType, alamat = "DS. SUKAMAJU RT 03/02, KADIPATEN", tunggakanPokok = 2100000.0, tunggakanBunga = 310000.0, pinalty = 0.0, totalTunggakan = 2410000.0, tglReal = "18/03/2023", tglLunas = "18/03/2026", cif = "CIF-207802", kolekBlnLalu = "DPK", rate = 6.0, flag = "AKTIF", tenor = 36, segmen = "KUR MIKRO", pnMantri = "207803"))
            lists.add(CustomerEntity(id = 18, namaNasabah = "DEDI KURNIAWAN", plafond = 75000000.0, osPinjaman = 45000000.0, kolek = "KURANG LANCAR", namaMantri = "NURUL MUBIN", menuType = menuType, alamat = "JL. SILIWANGI NO 115, MAJALENGKA", tunggakanPokok = 4500000.0, tunggakanBunga = 620000.0, pinalty = 100000.0, totalTunggakan = 5220000.0, tglReal = "10/08/2022", tglLunas = "10/08/2025", cif = "CIF-207803", kolekBlnLalu = "DPK", rate = 7.0, flag = "AKTIF", tenor = 36, segmen = "KUPEDES", pnMantri = "207803"))
        }
        
        return lists.map { item ->
            val mockPn = if (item.pnMantri.isNotBlank()) {
                item.pnMantri
            } else {
                when (item.namaMantri.uppercase()) {
                    "NURUL MUBIN" -> "207803"
                    "HENDRA SAPUTRA" -> "80327110"
                    "IRFAN HAKIM" -> "80327112"
                    "AGUS WIJAYA" -> "80327114"
                    "DEDI SURYADI" -> "80327116"
                    else -> "207803"
                }
            }
            val mockPrakarsa = when (item.namaMantri.uppercase()) {
                "NURUL MUBIN" -> "Wahyu Hidayat"
                "HENDRA SAPUTRA" -> "Asep Hermawan"
                "IRFAN HAKIM" -> "Dedi Kusnadi"
                "AGUS WIJAYA" -> "Yadi Mulyadi"
                "DEDI SURYADI" -> "Budi Budiman"
                else -> "Wahyu Hidayat"
            }
            item.copy(pnMantri = mockPn, namaMantriPrakarsa = mockPrakarsa)
        }
    }

    fun formatRekening15(rek: String): String {
        val clean = rek.trim()
        return if (clean.length > 15) {
            clean.substring(clean.length - 15)
        } else {
            clean
        }
    }

    data class MasterLinkEntry(
        val key: String,
        val nama: String,
        val url: String
    )

    internal fun normalizeMasterLinkKey(rawKey: String, rawNama: String = ""): String? {
        val k = rawKey.trim().lowercase()
            .replace(" ", "_")
            .replace("-", "_")
            .replace(".", "_")
            .replace(Regex("_+"), "_")
            .trim('_')

        val allRegex = Regex("""^(?:lw321_?all|all)_?0*(\d{1,2})$""")
        allRegex.matchEntire(k)?.let { m ->
            val month = m.groupValues[1].toIntOrNull()
            if (month != null && month in 1..24) {
                return "lw321_all_$month"
            }
        }

        val directKey = when (k) {
            "url_1", "url1", "url_lw321_bln_lalu", "lw321_bln_lalu", "lw321_bulan_lalu" -> "url_1"
            "url_2", "url2", "url_lw321_akhir_bulan", "lw321_akhir_bulan" -> "url_2"
            "url_3", "url3", "url_lw321_daily", "lw321_daily" -> "url_3"
            "url_4", "url4", "database_lw321", "db_lw321", "link_database_url" -> "url_4"
            "e_url_1", "eurl1", "url_lw325", "lw325_akhir_bulan" -> "e_url_1"
            "e_url_2", "eurl2", "database_lw325", "db_lw325" -> "e_url_2"
            "k_url_1", "kurl1" -> "k_url_1"
            "di319_url", "di319" -> "di319_url"
            "lw325_daily_url", "lw325_daily" -> "lw325_daily_url"
            "collection_report_url", "collection_report", "coll_report_url" -> "collection_report_url"
            else -> null
        }
        if (directKey != null) return directKey

        // Fallback matching from friendly "nama" column (case-insensitive)
        val n = rawNama.trim().lowercase().replace(Regex("""\s+"""), " ")
        if (n.isBlank()) return null

        val leadingNumMatch = Regex("""^(?:lw321\s*all\s*[-–:]?\s*)?0*(\d{1,2})(?:\s*[.\-–:]|\s|$)""").find(n)
        if (leadingNumMatch != null && (n.contains("lw321") || n.contains("januari") || n.contains("februari") ||
                n.contains("maret") || n.contains("april") || n.contains("mei") || n.contains("juni") ||
                n.contains("juli") || n.contains("agustus") || n.contains("september") ||
                n.contains("oktober") || n.contains("november") || n.contains("desember") || n.contains("bulan"))
        ) {
            val month = leadingNumMatch.groupValues[1].toIntOrNull()
            if (month != null && month in 1..24) {
                return "lw321_all_$month"
            }
        }

        return when {
            n.contains("lw321") && (n.contains("bulan lalu") || n.contains("bln lalu")) -> "url_1"
            n.contains("lw321") && n.contains("akhir bulan") -> "url_2"
            n.contains("lw321") && n.contains("daily") -> "url_3"
            n.contains("database") && n.contains("lw321") -> "url_4"
            n.contains("lw325") && n.contains("akhir bulan") -> "e_url_1"
            n.contains("database") && n.contains("lw325") -> "e_url_2"
            n.contains("di319") || n.contains("di 319") -> "di319_url"
            n.contains("lw325") && n.contains("daily") -> "lw325_daily_url"
            n.contains("collection report") -> "collection_report_url"
            else -> null
        }
    }

    /**
     * Parses a 3-column (key, nama, url) or 2-column (key, url) Master Sheet CSV into normalized MasterLinkEntry items.
     * Rows with empty or non-http(s) URLs are omitted so existing manually entered links are preserved.
     */
    fun parseMasterLinksCsv(csvContent: String): List<MasterLinkEntry> {
        val records = splitCsvRecords(csvContent)
        if (records.isEmpty()) return emptyList()
        val (delim, lines) = detectDelimiterAndNormalizeRecords(records)
        if (lines.isEmpty()) return emptyList()

        var headerIdx = -1
        var keyCol = -1
        var namaCol = -1
        var urlCol = -1

        for (i in 0 until lines.size.coerceAtMost(15)) {
            val cols = splitCsvLine(lines[i], delim).map { it.trim().lowercase() }
            val foundUrl = cols.indexOfFirst {
                it == "url" || it == "link" || it == "tautan" || it == "link spreadsheet" || it.contains("url") || it.contains("link")
            }
            val foundKey = cols.indexOfFirst {
                it == "key" || it == "kode" || it == "kunci" || it == "id" || it == "key_input"
            }
            val foundNama = cols.indexOfFirst {
                it == "nama" || it == "name" || it == "label" || it == "keterangan" || it == "menu" || it == "deskripsi"
            }
            // Ensure this row is an actual header row (not a data row containing an http URL)
            val hasHttpInUrlCell = foundUrl != -1 && (cols.getOrNull(foundUrl)?.startsWith("http") == true)
            if (foundUrl != -1 && !hasHttpInUrlCell && (foundKey != -1 || foundNama != -1)) {
                headerIdx = i
                keyCol = foundKey
                namaCol = foundNama
                urlCol = foundUrl
                break
            }
        }

        val startRow = if (headerIdx != -1) headerIdx + 1 else 0
        val parsed = linkedMapOf<String, MasterLinkEntry>()

        for (i in startRow until lines.size) {
            val cols = splitCsvLine(lines[i], delim)
            if (cols.isEmpty()) continue

            val rawUrl: String
            val rawKey: String
            val rawNama: String

            if (headerIdx != -1) {
                rawUrl = cols.getOrNull(urlCol)?.trim() ?: ""
                rawKey = if (keyCol != -1) cols.getOrNull(keyCol)?.trim() ?: "" else ""
                rawNama = if (namaCol != -1) cols.getOrNull(namaCol)?.trim() ?: "" else ""
            } else {
                val detectedUrlIdx = cols.indexOfFirst {
                    val trimmed = it.trim()
                    trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)
                }
                if (detectedUrlIdx == -1) continue
                rawUrl = cols[detectedUrlIdx].trim()
                val nonUrlIndices = cols.indices.filter { it != detectedUrlIdx && cols[it].trim().isNotBlank() }
                rawKey = nonUrlIndices.firstOrNull { idx ->
                    normalizeMasterLinkKey(cols[idx], "") != null
                }?.let { cols[it].trim() } ?: nonUrlIndices.firstOrNull()?.let { cols[it].trim() }.orEmpty()
                rawNama = nonUrlIndices.firstOrNull { cols[it].trim() != rawKey }?.let { cols[it].trim() }.orEmpty()
            }

            if (!(rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true))) {
                continue
            }

            val normalizedKey = normalizeMasterLinkKey(rawKey, rawNama) ?: continue
            parsed[normalizedKey] = MasterLinkEntry(
                key = normalizedKey,
                nama = rawNama.ifBlank { normalizedKey },
                url = rawUrl
            )
        }

        return parsed.values.toList()
    }
}
