package com.example.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpreadsheetServiceMasterLinkTest {

    @Test
    fun parseMasterLinksCsv_threeColumnCommaDelimited_skipsEmptyUrls() {
        val csv = """
            key,nama,url
            url_3,LW321 Daily,https://docs.google.com/spreadsheets/d/daily123/edit?gid=1#gid=1
            url_1,LW321 Bulan Lalu,
            url_2,LW321 Akhir Bulan,https://docs.google.com/spreadsheets/d/akhir456/edit?gid=2#gid=2
            e_url_1,LW325 Akhir Bulan,https://docs.google.com/spreadsheets/d/ekstra789/edit#gid=3
            url_4,Database LW321,https://docs.google.com/spreadsheets/d/db321/edit#gid=4
            e_url_2,Database LW325,https://docs.google.com/spreadsheets/d/db325/edit#gid=5
            di319_url,DI319,https://docs.google.com/spreadsheets/d/di319/edit#gid=6
            lw325_daily_url,LW325 Daily,https://docs.google.com/spreadsheets/d/lw325d/edit#gid=7
            collection_report_url,Collection Report,https://docs.google.com/spreadsheets/d/coll/edit#gid=8
            lw321_all_1,LW321 All - 01. Januari,https://docs.google.com/spreadsheets/d/all01/edit#gid=9
            lw321_all_24,LW321 All - 24. Desember,https://docs.google.com/spreadsheets/d/all24/edit#gid=10
        """.trimIndent()

        val entries = SpreadsheetService.parseMasterLinksCsv(csv)
        val byKey = entries.associateBy { it.key }

        assertEquals(10, entries.size)
        assertNull(byKey["url_1"]) // Empty URL must be skipped so existing manual link is preserved
        assertEquals("https://docs.google.com/spreadsheets/d/daily123/edit?gid=1#gid=1", byKey["url_3"]?.url)
        assertEquals("LW321 Akhir Bulan", byKey["url_2"]?.nama)
        assertEquals("https://docs.google.com/spreadsheets/d/all01/edit#gid=9", byKey["lw321_all_1"]?.url)
        assertEquals("https://docs.google.com/spreadsheets/d/all24/edit#gid=10", byKey["lw321_all_24"]?.url)
    }

    @Test
    fun parseMasterLinksCsv_reorderedSemicolonAndFriendlyFallback_works() {
        val csv = """
            nama;key;url
            LW321 Daily;lw321_daily;https://docs.google.com/spreadsheets/d/d1/edit
            LW321 All - 05 Mei;lw321_all_05;https://docs.google.com/spreadsheets/d/m5/edit
            DI319;;https://docs.google.com/spreadsheets/d/di/edit
            Invalid Row;unknown_key;not_a_url
        """.trimIndent()

        val entries = SpreadsheetService.parseMasterLinksCsv(csv)
        val byKey = entries.associateBy { it.key }

        assertEquals(3, entries.size)
        assertEquals("https://docs.google.com/spreadsheets/d/d1/edit", byKey["url_3"]?.url)
        assertEquals("https://docs.google.com/spreadsheets/d/m5/edit", byKey["lw321_all_5"]?.url)
        assertEquals("https://docs.google.com/spreadsheets/d/di/edit", byKey["di319_url"]?.url)
        assertTrue(!byKey.containsKey("unknown_key"))
    }
}
