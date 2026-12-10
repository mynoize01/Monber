package com.example.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SpreadsheetServiceLw321Test {

    private fun resolveSampleFile(): File? {
        val candidates = listOf(
            File("public/assets/aistudio/LW321_09_Des_26_89df94ef.csv"),
            File("../public/assets/aistudio/LW321_09_Des_26_89df94ef.csv")
        )
        return candidates.firstOrNull { it.exists() }
    }

    @Test
    fun isValidCsvContent_rejectsBinaryAndHtml_acceptsValidCsv() {
        assertFalse(SpreadsheetService.isValidCsvContent("PK\u0003\u0004binaryxlsx"))
        assertFalse(SpreadsheetService.isValidCsvContent("\u00D0\u00CF\u0011\u00E0binaryxls"))
        assertFalse(SpreadsheetService.isValidCsvContent("<!DOCTYPE html><html><body>Sign in</body></html>"))
        assertFalse(SpreadsheetService.isValidCsvContent(")]}'\n{\"error\":true}"))
        assertTrue(SpreadsheetService.isValidCsvContent(";PERIODE;NAMA_DEBITUR;PLAFON\n;09/12/2026;BUDI;1000000"))
    }

    @Test
    fun parseLw321Dec2026Csv_parsesAllColumnsAndPeriodeCorrectly() {
        val sampleFile = resolveSampleFile()
        assertNotNull("Sample LW321 CSV file should exist in workspace", sampleFile)
        val csv = sampleFile!!.readText()

        assertTrue(SpreadsheetService.isValidCsvContent(csv))
        assertEquals("09/12/2026", SpreadsheetService.extractPeriodeDateFromCsv(csv))

        val customers = SpreadsheetService.parseSpreadsheetCsv(csv, "INTRAKOMP", emptyMap())
        assertTrue("Expected > 2500 parsed debtors, got ${customers.size}", customers.size > 2500)

        val dadang = customers.firstOrNull { it.noRekening == "075401014633107" }
        assertNotNull("DADANG RUHYANA should be parsed", dadang)
        assertEquals("DADANG RUHYANA", dadang!!.namaNasabah)
        assertEquals("DAV9440", dadang.cif)
        assertEquals(30000000.0, dadang.plafond, 0.01)
        assertEquals(2743323.0, dadang.osPinjaman, 0.01)
        assertEquals("Macet", dadang.kolek)
        assertEquals("207803", dadang.pnMantri)
        assertEquals("207803 - Nurul Mubin", dadang.namaMantri)
        assertEquals("Ferdiansyah", dadang.namaMantriPrakarsa)
        assertEquals(36, dadang.tenor)
        assertEquals("25", dadang.npd)
        assertEquals("KUPRA", dadang.segmen)

        val iis = customers.firstOrNull { it.noRekening == "075601014194101" }
        assertNotNull("IIS AISAH should be parsed", iis)
        assertEquals("Lancar", iis!!.kolek)
        assertEquals("391938", iis.pnMantri)
        assertEquals("391938 - Mega Kartika Setiawan", iis.namaMantri)
        assertEquals("11", iis.npd)

        val asep = customers.firstOrNull { it.noRekening == "328901017481101" }
        assertNotNull("ASEP SODIKIN should be parsed", asep)
        assertEquals(11.4, asep!!.rate, 0.001)
        assertEquals("Diragukan", asep.kolek)
    }

    @Test
    fun parseGoogleSheetsWrappedSemicolonCsv_unwrapsAndParsesCleanly() {
        val sampleFile = resolveSampleFile()
        assertNotNull(sampleFile)
        val originalRecords = SpreadsheetService.splitCsvRecords(sampleFile!!.readText()).take(45)

        // Simulate Google Sheets importing a ';'-CSV into Column A and exporting as comma-CSV with trailing empty columns
        val wrappedCsv = originalRecords.joinToString("\n") { record ->
            val escaped = record.replace("\"", "\"\"")
            "\"$escaped\",,,,,,,"
        }

        assertEquals("09/12/2026", SpreadsheetService.extractPeriodeDateFromCsv(wrappedCsv))
        val customers = SpreadsheetService.parseSpreadsheetCsv(wrappedCsv, "INTRAKOMP", emptyMap())
        assertTrue("Expected wrapped Google Sheets CSV rows to parse, got ${customers.size}", customers.size >= 30)

        val asep = customers.firstOrNull { it.noRekening == "328901017481101" }
        assertNotNull("ASEP SODIKIN should parse from Google-Sheets-wrapped semicolon export", asep)
        assertEquals(11.4, asep!!.rate, 0.001)
        assertEquals("207803 - Nurul Mubin", asep.namaMantri)
    }
}
