package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanAnnuityCalculatorTest {

    @Test
    fun `annuity calculation returns expected monthly installment for Kupedes 15 percent 24 months`() {
        val result = calculateAnnuityInstallment(
            plafon = 50_000_000.0,
            annualRatePercent = 15.0,
            tenorMonths = 24
        )
        assertTrue(result.isValid)
        // P=50,000,000, r=0.15/12=0.0125, n=24 -> ~2,424,332.35
        assertEquals(2_424_332.35, result.monthlyInstallment, 1.0)
        assertTrue(result.totalInterest > 0.0)
        assertEquals(result.monthlyInstallment * 24.0, result.totalPayment, 0.01)
    }

    @Test
    fun `annuity calculation returns expected monthly installment for KUR 6 percent 12 months`() {
        val result = calculateAnnuityInstallment(
            plafon = 10_000_000.0,
            annualRatePercent = 6.0,
            tenorMonths = 12
        )
        assertTrue(result.isValid)
        // P=10,000,000, r=0.06/12=0.005, n=12 -> ~860,664.30
        assertEquals(860_664.30, result.monthlyInstallment, 1.0)
    }

    @Test
    fun `annuity calculation handles zero percent interest`() {
        val result = calculateAnnuityInstallment(
            plafon = 12_000_000.0,
            annualRatePercent = 0.0,
            tenorMonths = 12
        )
        assertTrue(result.isValid)
        assertEquals(1_000_000.0, result.monthlyInstallment, 0.01)
        assertEquals(0.0, result.totalInterest, 0.01)
    }

    @Test
    fun `annuity calculation rejects invalid plafon or tenor`() {
        assertFalse(calculateAnnuityInstallment(0.0, 15.0, 24).isValid)
        assertFalse(calculateAnnuityInstallment(50_000_000.0, 15.0, 0).isValid)
        assertFalse(calculateAnnuityInstallment(50_000_000.0, -1.0, 12).isValid)
    }

    @Test
    fun `roundUpToNearestHundred rounds up correctly and keeps exact multiples`() {
        assertEquals(1_250_700.0, roundUpToNearestHundred(1_250_680.0), 0.001)
        assertEquals(1_250_700.0, roundUpToNearestHundred(1_250_600.01), 0.001)
        assertEquals(1_250_700.0, roundUpToNearestHundred(1_250_700.0), 0.001)
        assertEquals(0.0, roundUpToNearestHundred(0.0), 0.001)
    }

    @Test
    fun `loan products have no leading numbers and Restruk skips round up`() {
        val labels = LoanProductOption.entries.map { it.label }
        assertEquals(
            listOf(
                "Kupedes",
                "KUR",
                "Kupra",
                "Briguna Purna",
                "Briguna Karya",
                "Cash Collateral",
                "Restruk"
            ),
            labels
        )
        LoanProductOption.entries.forEach { product ->
            if (product == LoanProductOption.RESTRUK) {
                assertFalse(product.roundUpInstallmentToHundred)
            } else {
                assertTrue(product.roundUpInstallmentToHundred)
            }
        }
    }

    @Test
    fun `kupedes auto rate follows all plafond and tenor tiers`() {
        // <= 50 jt
        assertEquals(26.0, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 50_000_000.0, 24), 0.001)
        assertEquals(26.25, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 50_000_000.0, 30), 0.001)
        assertEquals(26.5, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 50_000_000.0, 72), 0.001)
        // > 50 jt - 100 jt
        assertEquals(22.0, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 75_000_000.0, 12), 0.001)
        assertEquals(22.25, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 100_000_000.0, 60), 0.001)
        assertEquals(22.5, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 80_000_000.0, 84), 0.001)
        // > 100 jt - 500 jt
        assertEquals(19.5, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 150_000_000.0, 24), 0.001)
        assertEquals(19.75, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 500_000_000.0, 36), 0.001)
        assertEquals(20.0, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 200_000_000.0, 96), 0.001)
        // > 500 jt
        assertEquals(18.0, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 600_000_000.0, 12), 0.001)
        assertEquals(18.0, calculateAutoAnnualRate(LoanProductOption.KUPEDES, 600_000_000.0, 120), 0.001)
    }

    @Test
    fun `kur kupra briguna and cash collateral auto rates match formulas`() {
        assertEquals(6.0, calculateAutoAnnualRate(LoanProductOption.KUR, 100_000_000.0, 36), 0.001)
        assertEquals(21.5, calculateAutoAnnualRate(LoanProductOption.KUPRA, 100_000_000.0, 36), 0.001)

        assertEquals(11.5, calculateAutoAnnualRate(LoanProductOption.BRIGUNA_PURNA, 100_000_000.0, 60), 0.001)
        assertEquals(12.0, calculateAutoAnnualRate(LoanProductOption.BRIGUNA_PURNA, 100_000_000.0, 120), 0.001)
        assertEquals(12.5, calculateAutoAnnualRate(LoanProductOption.BRIGUNA_PURNA, 100_000_000.0, 180), 0.001)

        assertEquals(12.0, calculateAutoAnnualRate(LoanProductOption.BRIGUNA_KARYA, 100_000_000.0, 240), 0.001)

        // ((4.0 + 0.20) / (1 - 5.81/100)) + 1.90 = 4.45907... + 1.90 = 6.36
        assertEquals(
            6.36,
            calculateAutoAnnualRate(LoanProductOption.CASH_COLLATERAL, 100_000_000.0, 24, depositRatePercent = 4.0),
            0.001
        )
    }

    @Test
    fun `amortization schedule rounds up regular installments for Kupedes and ends at zero balance`() {
        val schedule = generateAmortizationSchedule(
            plafon = 50_000_000.0,
            annualRatePercent = 15.0,
            tenorMonths = 24,
            roundUpToHundred = true
        )
        assertTrue(schedule.isValid)
        assertEquals(24, schedule.rows.size)
        // Exact annuity ~2,424,332.35 -> rounded up to 2,424,400
        assertEquals(2_424_400L, schedule.monthlyInstallment)
        assertEquals(2_424_400L, schedule.rows.first().installment)
        assertEquals(0L, schedule.rows.last().remainingBalance)
        assertEquals(50_000_000L, schedule.totalPrincipal)
        assertEquals(schedule.rows.sumOf { it.installment }, schedule.totalPayment)
        assertEquals(schedule.rows.sumOf { it.interest }, schedule.totalInterest)
        assertEquals(schedule.totalPrincipal + schedule.totalInterest, schedule.totalPayment)
    }

    @Test
    fun `amortization schedule does not round up to hundred for Restruk`() {
        val schedule = generateAmortizationSchedule(
            plafon = 50_000_000.0,
            annualRatePercent = 15.0,
            tenorMonths = 24,
            roundUpToHundred = false
        )
        assertTrue(schedule.isValid)
        assertEquals(24, schedule.rows.size)
        // Exact annuity ~2,424,332.35 -> rounded to nearest rupiah 2,424,332 (not 2,424,400)
        assertEquals(2_424_332L, schedule.monthlyInstallment)
        assertEquals(0L, schedule.rows.last().remainingBalance)
        assertEquals(50_000_000L, schedule.totalPrincipal)
        assertEquals(schedule.totalPrincipal + schedule.totalInterest, schedule.totalPayment)
    }

    @Test
    fun `computeInstallmentDateMillis advances month accurately across year boundary and month end`() {
        val dec12 = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, java.util.Calendar.DECEMBER, 12)
        }.timeInMillis
        val m1 = computeInstallmentDateMillis(dec12, 1)
        val m2 = computeInstallmentDateMillis(dec12, 2)
        assertEquals("12 Jan 2027", formatInstallmentDateFull(m1))
        assertEquals("12 Jan 27", formatInstallmentDateShort(m1))
        assertEquals("12 Feb 2027", formatInstallmentDateFull(m2))

        val jan31 = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, java.util.Calendar.JANUARY, 31)
        }.timeInMillis
        assertEquals("28 Feb 2026", formatInstallmentDateFull(computeInstallmentDateMillis(jan31, 1)))
        assertEquals("31 Mar 2026", formatInstallmentDateFull(computeInstallmentDateMillis(jan31, 2)))
    }
}
