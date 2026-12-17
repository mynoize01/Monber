package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PipelineHalfTenorEligibilityTest {

    @Test
    fun kurRequiresUnder6MonthsAndHalfTenor() {
        assertTrue(
            isEligiblePipelineActiveLoan(
                isKurSeg = true,
                willPayOffUnder6 = true,
                hasHalfTenor = true,
                signedRemainingMonths = 3
            )
        )
        assertFalse(
            isEligiblePipelineActiveLoan(
                isKurSeg = true,
                willPayOffUnder6 = false,
                hasHalfTenor = true,
                signedRemainingMonths = 12
            )
        )
    }

    @Test
    fun kupedesAndKupedesKuningIncludeHalfTenorEvenBeyondSixMonths() {
        assertTrue(
            isEligiblePipelineActiveLoan(
                isKurSeg = false,
                willPayOffUnder6 = false,
                hasHalfTenor = true,
                signedRemainingMonths = 18
            )
        )
        assertTrue(
            isEligiblePipelineActiveLoan(
                isKurSeg = false,
                willPayOffUnder6 = true,
                hasHalfTenor = true,
                signedRemainingMonths = 4
            )
        )
        assertFalse(
            isEligiblePipelineActiveLoan(
                isKurSeg = false,
                willPayOffUnder6 = false,
                hasHalfTenor = false,
                signedRemainingMonths = 20
            )
        )
        assertFalse(
            isEligiblePipelineActiveLoan(
                isKurSeg = false,
                willPayOffUnder6 = false,
                hasHalfTenor = true,
                signedRemainingMonths = -1
            )
        )
    }
}
