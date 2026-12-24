package com.example.ui.components

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToLong

private val ID_SHORT_MONTHS = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
)

fun todayUtcMidnightMillis(): Long {
    val localCal = Calendar.getInstance()
    val year = localCal.get(Calendar.YEAR)
    val month = localCal.get(Calendar.MONTH)
    val day = localCal.get(Calendar.DAY_OF_MONTH)
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, day)
    }.timeInMillis
}

fun computeInstallmentDateMillis(realisasiDateMillis: Long, monthsToAdd: Int): Long {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = realisasiDateMillis
    }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val day = cal.get(Calendar.DAY_OF_MONTH)

    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month + monthsToAdd)
        val maxDayInMonth = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, minOf(day, maxDayInMonth))
    }.timeInMillis
}

fun formatInstallmentDateShort(dateMillis: Long): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = dateMillis
    }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = ID_SHORT_MONTHS[cal.get(Calendar.MONTH).coerceIn(0, 11)]
    val yearShort = cal.get(Calendar.YEAR) % 100
    return String.format(Locale.US, "%d %s %02d", day, month, yearShort)
}

fun formatInstallmentDateFull(dateMillis: Long): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = dateMillis
    }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = ID_SHORT_MONTHS[cal.get(Calendar.MONTH).coerceIn(0, 11)]
    val year = cal.get(Calendar.YEAR)
    return String.format(Locale.US, "%d %s %d", day, month, year)
}

const val CASH_COLLATERAL_DEFAULT_RR_PERCENT = 5.81
const val CASH_COLLATERAL_DEFAULT_PREMI_LPS_PERCENT = 0.20
const val CASH_COLLATERAL_DEFAULT_SPREAD_PERCENT = 1.90

private val KUPEDES_FAMILY_TENOR_PRESETS = listOf(
    3, 4, 6, 9, 12, 18, 24, 30, 36, 48, 60, 72, 84, 96, 108, 120
)

private val BRIGUNA_TENOR_PRESETS = listOf(
    12, 24, 36, 48, 60, 72, 84, 96, 120, 144, 180, 240
)

private val CASH_COLLATERAL_TENOR_PRESETS = listOf(
    3, 6, 12, 24, 36, 48, 60, 72, 84, 96, 108, 120
)

enum class LoanProductOption(
    val label: String,
    val defaultAnnualRate: String,
    val roundUpInstallmentToHundred: Boolean,
    val maxTenor: Int,
    val tenorPresets: List<Int>
) {
    KUPEDES(
        label = "Kupedes",
        defaultAnnualRate = "26",
        roundUpInstallmentToHundred = true,
        maxTenor = 120,
        tenorPresets = KUPEDES_FAMILY_TENOR_PRESETS
    ),
    KUR(
        label = "KUR",
        defaultAnnualRate = "6",
        roundUpInstallmentToHundred = true,
        maxTenor = 120,
        tenorPresets = KUPEDES_FAMILY_TENOR_PRESETS
    ),
    KUPRA(
        label = "Kupra",
        defaultAnnualRate = "21.5",
        roundUpInstallmentToHundred = true,
        maxTenor = 120,
        tenorPresets = KUPEDES_FAMILY_TENOR_PRESETS
    ),
    BRIGUNA_PURNA(
        label = "Briguna Purna",
        defaultAnnualRate = "11.5",
        roundUpInstallmentToHundred = true,
        maxTenor = 240,
        tenorPresets = BRIGUNA_TENOR_PRESETS
    ),
    BRIGUNA_KARYA(
        label = "Briguna Karya",
        defaultAnnualRate = "12",
        roundUpInstallmentToHundred = true,
        maxTenor = 240,
        tenorPresets = BRIGUNA_TENOR_PRESETS
    ),
    CASH_COLLATERAL(
        label = "Cash Collateral",
        defaultAnnualRate = "2.11",
        roundUpInstallmentToHundred = true,
        maxTenor = 120,
        tenorPresets = CASH_COLLATERAL_TENOR_PRESETS
    ),
    RESTRUK(
        label = "Restruk",
        defaultAnnualRate = "12",
        roundUpInstallmentToHundred = false,
        maxTenor = 240,
        tenorPresets = KUPEDES_FAMILY_TENOR_PRESETS
    )
}

fun calculateCashCollateralAnnualRate(
    depositRatePercent: Double,
    premiLpsPercent: Double = CASH_COLLATERAL_DEFAULT_PREMI_LPS_PERCENT,
    rrPercent: Double = CASH_COLLATERAL_DEFAULT_RR_PERCENT,
    spreadPercent: Double = CASH_COLLATERAL_DEFAULT_SPREAD_PERCENT
): Double {
    val denominator = 1.0 - (rrPercent / 100.0)
    if (denominator <= 0.0) return spreadPercent
    val raw = ((depositRatePercent + premiLpsPercent) / denominator) + spreadPercent
    return round(raw * 100.0) / 100.0
}

fun calculateAutoAnnualRate(
    product: LoanProductOption,
    plafon: Double,
    tenorMonths: Int,
    depositRatePercent: Double = 0.0
): Double {
    return when (product) {
        LoanProductOption.KUPEDES -> {
            when {
                plafon <= 50_000_000.0 -> when {
                    tenorMonths <= 24 -> 26.0
                    tenorMonths <= 60 -> 26.25
                    else -> 26.5
                }
                plafon <= 100_000_000.0 -> when {
                    tenorMonths <= 24 -> 22.0
                    tenorMonths <= 60 -> 22.25
                    else -> 22.5
                }
                plafon <= 500_000_000.0 -> when {
                    tenorMonths <= 24 -> 19.5
                    tenorMonths <= 60 -> 19.75
                    else -> 20.0
                }
                else -> 18.0
            }
        }
        LoanProductOption.KUR -> 6.0
        LoanProductOption.KUPRA -> 21.5
        LoanProductOption.BRIGUNA_PURNA -> when {
            tenorMonths <= 60 -> 11.5
            tenorMonths <= 120 -> 12.0
            else -> 12.5
        }
        LoanProductOption.BRIGUNA_KARYA -> 12.0
        LoanProductOption.CASH_COLLATERAL -> calculateCashCollateralAnnualRate(depositRatePercent)
        LoanProductOption.RESTRUK -> 12.0
    }
}

fun formatRateForInput(rate: Double): String {
    val rounded = round(rate * 100.0) / 100.0
    return if (abs(rounded - round(rounded)) < 1e-6) {
        round(rounded).toLong().toString()
    } else {
        val formatted = String.format(Locale.US, "%.2f", rounded)
        formatted.trimEnd('0').trimEnd('.')
    }
}

data class AnnuityCalculationResult(
    val monthlyInstallment: Double,
    val totalPayment: Double,
    val totalInterest: Double,
    val isValid: Boolean
)

data class AmortizationRow(
    val month: Int,
    val installment: Long,
    val principal: Long,
    val interest: Long,
    val remainingBalance: Long
)

data class AmortizationScheduleResult(
    val monthlyInstallment: Long,
    val totalPayment: Long,
    val totalPrincipal: Long,
    val totalInterest: Long,
    val rows: List<AmortizationRow>,
    val isValid: Boolean
)

fun roundUpToNearestHundred(amount: Double): Double {
    if (amount <= 0.0) return 0.0
    val scaled = amount / 100.0
    val nearest = round(scaled)
    return if (abs(scaled - nearest) < 1e-6) {
        nearest * 100.0
    } else {
        ceil(scaled) * 100.0
    }
}

fun calculateAnnuityInstallment(
    plafon: Double,
    annualRatePercent: Double,
    tenorMonths: Int,
    roundUpToHundred: Boolean = false
): AnnuityCalculationResult {
    if (plafon <= 0.0 || tenorMonths <= 0 || annualRatePercent < 0.0) {
        return AnnuityCalculationResult(0.0, 0.0, 0.0, false)
    }

    val rawMonthly = if (annualRatePercent == 0.0) {
        plafon / tenorMonths.toDouble()
    } else {
        val monthlyRate = (annualRatePercent / 100.0) / 12.0
        val factor = (1.0 + monthlyRate).pow(tenorMonths.toDouble())
        if (factor.isInfinite() || factor <= 1.0) {
            plafon / tenorMonths.toDouble()
        } else {
            plafon * (monthlyRate * factor) / (factor - 1.0)
        }
    }

    val monthly = if (roundUpToHundred) {
        roundUpToNearestHundred(rawMonthly)
    } else {
        rawMonthly
    }

    val totalPayment = monthly * tenorMonths.toDouble()
    val totalInterest = (totalPayment - plafon).coerceAtLeast(0.0)
    return AnnuityCalculationResult(
        monthlyInstallment = monthly,
        totalPayment = totalPayment,
        totalInterest = totalInterest,
        isValid = true
    )
}

fun generateAmortizationSchedule(
    plafon: Double,
    annualRatePercent: Double,
    tenorMonths: Int,
    roundUpToHundred: Boolean
): AmortizationScheduleResult {
    val calc = calculateAnnuityInstallment(
        plafon = plafon,
        annualRatePercent = annualRatePercent,
        tenorMonths = tenorMonths,
        roundUpToHundred = roundUpToHundred
    )
    if (!calc.isValid) {
        return AmortizationScheduleResult(
            monthlyInstallment = 0L,
            totalPayment = 0L,
            totalPrincipal = 0L,
            totalInterest = 0L,
            rows = emptyList(),
            isValid = false
        )
    }

    val scheduledInstallment = calc.monthlyInstallment.roundToLong()
    val monthlyRate = (annualRatePercent / 100.0) / 12.0
    var remaining = plafon.roundToLong()
    val rows = ArrayList<AmortizationRow>(tenorMonths)

    var totalPayment = 0L
    var totalPrincipal = 0L
    var totalInterest = 0L

    for (month in 1..tenorMonths) {
        if (remaining <= 0L) break

        val interest = if (annualRatePercent == 0.0) {
            0L
        } else {
            (remaining.toDouble() * monthlyRate).roundToLong().coerceAtLeast(0L)
        }

        val isLastMonth = month == tenorMonths
        val principal: Long
        val installment: Long
        val endingBalance: Long

        if (isLastMonth) {
            principal = remaining
            installment = principal + interest
            endingBalance = 0L
        } else {
            val candidatePrincipal = (scheduledInstallment - interest).coerceAtLeast(0L)
            if (candidatePrincipal >= remaining) {
                principal = remaining
                installment = principal + interest
                endingBalance = 0L
            } else {
                principal = candidatePrincipal
                installment = scheduledInstallment
                endingBalance = remaining - principal
            }
        }

        remaining = endingBalance
        totalPayment += installment
        totalPrincipal += principal
        totalInterest += interest

        rows.add(
            AmortizationRow(
                month = month,
                installment = installment,
                principal = principal,
                interest = interest,
                remainingBalance = endingBalance
            )
        )
    }

    return AmortizationScheduleResult(
        monthlyInstallment = scheduledInstallment,
        totalPayment = totalPayment,
        totalPrincipal = totalPrincipal,
        totalInterest = totalInterest,
        rows = rows,
        isValid = rows.isNotEmpty()
    )
}
