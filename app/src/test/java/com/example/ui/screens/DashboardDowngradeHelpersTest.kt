package com.example.ui.screens

import com.example.data.network.SpreadsheetService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class DashboardDowngradeHelpersTest {

    @Test
    fun isNplKolek_matchesAllNplCategoriesOnly() {
        assertTrue(isNplKolek("KL"))
        assertTrue(isNplKolek("Kurang Lancar"))
        assertTrue(isNplKolek("3"))
        assertTrue(isNplKolek("D"))
        assertTrue(isNplKolek("Diragukan"))
        assertTrue(isNplKolek("4"))
        assertTrue(isNplKolek("M"))
        assertTrue(isNplKolek("Macet"))
        assertTrue(isNplKolek("5"))
        assertTrue(isNplKolek("NPL"))

        assertFalse(isNplKolek("L"))
        assertFalse(isNplKolek("Lancar"))
        assertFalse(isNplKolek("1"))
        assertFalse(isNplKolek("SML1"))
        assertFalse(isNplKolek("SML2"))
        assertFalse(isNplKolek("SML3"))
        assertFalse(isNplKolek("DPK"))
        assertFalse(isNplKolek(""))
    }

    @Test
    fun isDateInYearMonth_handlesMultipleDateFormats() {
        val target = YearMonth.of(2026, 11)

        assertTrue(isDateInYearMonth("24/11/2026", target))
        assertTrue(isDateInYearMonth("2026-11-05", target))
        assertTrue(isDateInYearMonth("11/24/2026", target))
        assertTrue(isDateInYearMonth("05-Nov-2026", target))
        assertTrue(isDateInYearMonth("12 Nopember 2026", target))
        assertTrue(isDateInYearMonth("15/11/26", target))
        assertTrue(isDateInYearMonth("11/2026", target))
        assertTrue(isDateInYearMonth("2026-11", target))

        assertFalse(isDateInYearMonth("24/10/2026", target))
        assertFalse(isDateInYearMonth("24/11/2025", target))
        assertFalse(isDateInYearMonth("", target))
        assertFalse(isDateInYearMonth("-", target))
    }

    @Test
    fun fetchLw325DailyCustomers_extractsTglPhAndFiltersByCurrentMonth() = runBlocking {
        val headers = MutableList(39) { "COL_$it" }
        headers[2] = "CIF"
        headers[3] = "NO REKENING"
        headers[7] = "NAMA DEBITUR"
        headers[11] = "DESKRIPSI SEGMEN"
        headers[13] = "TGL PH"
        headers[17] = "SISA AWAL PH BUNGA"
        headers[18] = "BESAR REALISASI"
        headers[27] = "SISA AKHIR PH POKOK"
        headers[29] = "ALIH TAGIH"
        headers[38] = "MANTRI"

        val rowCurrentMonth = MutableList(39) { "" }.apply {
            this[2] = "CIF001"
            this[3] = "123401000001501"
            this[7] = "BUDI SANTOSO"
            this[11] = "KUR"
            this[13] = "15/11/2026"
            this[17] = "500000"
            this[18] = "25000000"
            this[27] = "12000000"
            this[29] = "0"
            this[38] = "207803 - Nurul Mubin"
        }

        val rowPreviousMonth = MutableList(39) { "" }.apply {
            this[2] = "CIF002"
            this[3] = "123401000002501"
            this[7] = "SITI AMINAH"
            this[11] = "KUPEDES"
            this[13] = "15/10/2026"
            this[17] = "300000"
            this[18] = "15000000"
            this[27] = "8000000"
            this[29] = "0"
            this[38] = "207803 - Nurul Mubin"
        }

        val csv = listOf(headers, rowCurrentMonth, rowPreviousMonth)
            .joinToString("\n") { it.joinToString(",") }

        val customers = SpreadsheetService.fetchLw325DailyCustomers(
            url = null,
            offlineContent = csv
        )
        assertEquals(2, customers.size)

        val targetMonth = YearMonth.of(2026, 11)
        val dhNew = customers.filter {
            isDateInYearMonth(extractTglPhFromExtraColumns(it.extraColumns), targetMonth)
        }
        assertEquals(1, dhNew.size)
        assertEquals("BUDI SANTOSO", dhNew.first().namaNasabah)
        assertEquals(12000000.0, dhNew.first().osPinjaman, 0.01)
        assertEquals("15/11/2026", extractTglPhFromExtraColumns(dhNew.first().extraColumns))
    }

    @Test
    fun fetchCollectionReport_matchesAccountNumberColBAndColCAndExtractsActivityAndLastTransaction() = runBlocking {
        // 1. Merged-cell Billing Report layout: title row + Col B (index 1) ACCOUNT NO, Col L (11) ACT TODAY, Col O (14) LAST TRANSACTION DATE
        val titleRow = MutableList(21) { "" }.apply { this[1] = "Realtime Collection Billing Report" }
        val mergedHeader = MutableList(21) { "" }.apply {
            this[1] = "ACCOUNT NO"
            this[4] = "NAME"
            this[11] = "ACT TODAY"
            this[14] = "LAST TRANSACTION DATE"
        }
        val mergedRow1 = MutableList(21) { "" }.apply {
            this[1] = "328901023778106"
            this[4] = "NASABAH A"
            this[11] = "983500"
            this[14] = "01/12/2026 04:33:42"
        }
        val mergedRow2 = MutableList(21) { "" }.apply {
            this[1] = "77401023336104"
            this[4] = "NASABAH B"
            this[11] = "0"
            this[14] = ""
        }
        val mergedCsv = listOf(titleRow, mergedHeader, mergedRow1, mergedRow2).joinToString("\n") { it.joinToString(",") }

        val mergedRows = SpreadsheetService.fetchCollectionReport(url = null, offlineContent = mergedCsv)
        assertEquals(2, mergedRows.size)
        val mergedMap = SpreadsheetService.buildCollectionReportLookupMap(mergedRows)
        val foundB1 = SpreadsheetService.findCollectionReportForCustomer(mergedMap, "328901023778106")
        assertEquals("983500", foundB1?.activityToday)
        assertEquals("01/12/2026 04:33:42", foundB1?.lastTransaction)
        assertTrue(SpreadsheetService.isMeaningfulActivityToday(foundB1?.activityToday.orEmpty()))

        val foundB2 = SpreadsheetService.findCollectionReportForCustomer(mergedMap, "077401023336104")
        assertEquals("0", foundB2?.activityToday)
        assertFalse(SpreadsheetService.isMeaningfulActivityToday(foundB2?.activityToday.orEmpty()))

        // 2. Column C layout
        val header = MutableList(16) { "COL_$it" }.apply {
            this[2] = "NO REKENING"
            this[11] = "ACTIVITY TODAY"
            this[14] = "LAST TRANSACTION"
        }
        val row1 = MutableList(16) { "" }.apply {
            this[2] = "'0328901017617100"
            this[11] = "1,250,000"
            this[14] = "01/12/2026 09:15"
        }
        val row2 = MutableList(16) { "" }.apply {
            this[2] = "=\"76801011527102\""
            this[11] = "0"
            this[14] = "28/11/2026"
        }

        val csv = listOf(header, row1, row2).joinToString("\n") { row ->
            row.joinToString(",") { cell ->
                if (cell.contains(",") || cell.contains("\"")) "\"${cell.replace("\"", "\"\"")}\"" else cell
            }
        }

        val rows = SpreadsheetService.fetchCollectionReport(url = null, offlineContent = csv)
        assertEquals(2, rows.size)

        val map = SpreadsheetService.buildCollectionReportLookupMap(rows)
        val matched1 = SpreadsheetService.findCollectionReportForCustomer(map, "328901017617100")
        assertEquals("1,250,000", matched1?.activityToday)
        assertEquals("01/12/2026 09:15", matched1?.lastTransaction)
        assertTrue(SpreadsheetService.isMeaningfulActivityToday(matched1?.activityToday.orEmpty()))

        val matched2 = SpreadsheetService.findCollectionReportForCustomer(map, "0076801011527102")
        assertEquals("0", matched2?.activityToday)
        assertEquals("28/11/2026", matched2?.lastTransaction)
        assertFalse(SpreadsheetService.isMeaningfulActivityToday(matched2?.activityToday.orEmpty()))
    }
}
