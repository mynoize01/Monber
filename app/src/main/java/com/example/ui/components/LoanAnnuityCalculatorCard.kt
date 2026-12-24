package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomerEntity
import com.example.ui.util.LoanCalculatorPdfExporter
import com.example.ui.util.LoanSimulationPdfRequest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private const val COL_WEIGHT_NO = 0.075f
private const val COL_WEIGHT_BULAN = 0.195f
private const val COL_WEIGHT_ANGSURAN = 0.185f
private const val COL_WEIGHT_POKOK = 0.180f
private const val COL_WEIGHT_BUNGA = 0.165f
private const val COL_WEIGHT_SISA = 0.200f

private data class RestrukCustomerCandidate(
    val customer: CustomerEntity,
    val sisaOs: Double,
    val rate: Double
)

private fun buildRestrukCandidates(
    customers: List<CustomerEntity>,
    dailyDataMap: Map<String, CustomerEntity>
): List<RestrukCustomerCandidate> {
    if (customers.isEmpty()) return emptyList()
    val intra = customers.filter { it.menuType.equals("INTRAKOMP", ignoreCase = true) }
    val source = if (intra.isNotEmpty()) intra else customers
    val seen = HashSet<String>(source.size)
    val result = ArrayList<RestrukCustomerCandidate>(source.size)

    for (cust in source) {
        if (cust.namaNasabah.isBlank()) continue
        val cleanRek = cust.noRekening.filter { it.isDigit() }
        val daily = dailyDataMap[cust.noRekening]
            ?: (if (cleanRek.isNotBlank()) dailyDataMap[cleanRek] else null)
        val sisaOs = (daily?.osPinjaman?.takeIf { it > 0.0 } ?: cust.osPinjaman).coerceAtLeast(0.0)
        if (sisaOs <= 0.0) continue
        val rate = daily?.rate?.takeIf { it > 0.0 } ?: cust.rate
        val key = cust.noRekening.trim().ifBlank { "${cust.namaNasabah.trim().uppercase()}_${sisaOs.roundToLong()}" }
        if (seen.add(key)) {
            result.add(RestrukCustomerCandidate(customer = cust, sisaOs = sisaOs, rate = rate))
        }
    }
    result.sortBy { it.customer.namaNasabah.uppercase() }
    return result
}

private fun sanitizePlafonInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(13)
    if (digits.isEmpty()) return "0"
    return digits.trimStart('0').ifEmpty { "0" }
}

private fun sanitizeDecimalRateInput(raw: String): String {
    return buildString {
        var hasDot = false
        for (ch in raw) {
            if (ch.isDigit()) {
                append(ch)
            } else if ((ch == '.' || ch == ',') && !hasDot) {
                append('.')
                hasDot = true
            }
        }
    }.take(6)
}

private class ThousandSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val sb = StringBuilder()
        val originalToTransformed = IntArray(digits.length + 1)
        var transformedIdx = 0

        for (i in digits.indices) {
            originalToTransformed[i] = transformedIdx
            sb.append(digits[i])
            transformedIdx++
            val remaining = digits.length - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                sb.append('.')
                transformedIdx++
            }
        }
        originalToTransformed[digits.length] = transformedIdx

        val formatted = sb.toString()
        val transformedToOriginal = IntArray(formatted.length + 1)
        var origPos = 0
        for (j in formatted.indices) {
            transformedToOriginal[j] = origPos
            if (formatted[j] != '.') {
                origPos++
            }
        }
        transformedToOriginal[formatted.length] = digits.length

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return originalToTransformed[offset.coerceIn(0, digits.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transformedToOriginal[offset.coerceIn(0, formatted.length)]
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
private fun CompactLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    placeholder: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> Color(0xFFDC2626)
        isFocused -> Color(0xFF005FAF)
        else -> Color(0xFFCBD5E1)
    }
    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isError) Color(0xFFDC2626) else Color(0xFF475569),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (leadingIcon != null) 4.dp else 10.dp,
                        end = if (trailingIcon != null) 0.dp else 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    Box(
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        leadingIcon()
                    }
                }
                if (prefix != null) {
                    Text(
                        text = prefix,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF334155)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        readOnly = readOnly,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF0F172A),
                            fontFeatureSettings = "tnum"
                        ),
                        keyboardOptions = keyboardOptions,
                        visualTransformation = visualTransformation,
                        cursorBrush = SolidColor(Color(0xFF005FAF)),
                        decorationBox = { innerTextField ->
                            if (value.isEmpty() && placeholder != null) {
                                Text(
                                    text = placeholder,
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        },
                        modifier = fieldModifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                    )
                }
                if (suffix != null) {
                    Text(
                        text = suffix,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                if (trailingIcon != null) {
                    trailingIcon()
                }
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                fontSize = 9.5.sp,
                color = Color(0xFFDC2626),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanCalculatorPage(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    customers: List<CustomerEntity> = emptyList(),
    dailyDataMap: Map<String, CustomerEntity> = emptyMap()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedProduct by remember { mutableStateOf(LoanProductOption.KUPEDES) }
    var plafonInput by remember { mutableStateOf("0") }
    var depositRateInput by remember { mutableStateOf("0") }
    var tenorInput by remember { mutableStateOf("24") }
    var customerSearchQuery by remember { mutableStateOf("") }
    var selectedRestrukCandidate by remember { mutableStateOf<RestrukCustomerCandidate?>(null) }
    var isExportingPdf by remember { mutableStateOf(false) }

    var realisasiDateMillis by remember { mutableLongStateOf(todayUtcMidnightMillis()) }
    var showRealisasiDatePicker by remember { mutableStateOf(false) }

    var bungaInput by remember {
        mutableStateOf(
            formatRateForInput(
                calculateAutoAnnualRate(
                    product = LoanProductOption.KUPEDES,
                    plafon = 0.0,
                    tenorMonths = 24,
                    depositRatePercent = 0.0
                )
            )
        )
    }
    var lastAutoRate by remember { mutableStateOf(bungaInput) }

    val indonesiaLocale = remember { Locale.forLanguageTag("id-ID") }
    val rupiahFormatter = remember(indonesiaLocale) {
        NumberFormat.getNumberInstance(indonesiaLocale).apply {
            maximumFractionDigits = 0
        }
    }

    val restrukCandidates = remember(customers, dailyDataMap) {
        buildRestrukCandidates(customers, dailyDataMap)
    }

    val plafonValue = plafonInput.toDoubleOrNull() ?: 0.0
    val depositRateValue = depositRateInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val tenorValue = tenorInput.toIntOrNull() ?: 0
    val isTenorOverMax = tenorValue > selectedProduct.maxTenor
    val effectiveTenor = if (tenorValue in 1..selectedProduct.maxTenor) tenorValue else 0

    LaunchedEffect(selectedProduct, plafonValue, tenorValue, depositRateValue, selectedRestrukCandidate) {
        if (selectedProduct == LoanProductOption.RESTRUK && selectedRestrukCandidate != null) {
            return@LaunchedEffect
        }
        val computedAuto = formatRateForInput(
            calculateAutoAnnualRate(
                product = selectedProduct,
                plafon = plafonValue,
                tenorMonths = tenorValue.coerceAtLeast(1),
                depositRatePercent = depositRateValue
            )
        )
        if (computedAuto != lastAutoRate) {
            lastAutoRate = computedAuto
            bungaInput = computedAuto
        }
    }

    val bungaValue = bungaInput.replace(',', '.').toDoubleOrNull() ?: 0.0

    val schedule = remember(plafonValue, bungaValue, effectiveTenor, selectedProduct) {
        generateAmortizationSchedule(
            plafon = plafonValue,
            annualRatePercent = bungaValue,
            tenorMonths = effectiveTenor,
            roundUpToHundred = selectedProduct.roundUpInstallmentToHundred
        )
    }

    if (showRealisasiDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = realisasiDateMillis)
        DatePickerDialog(
            onDismissRequest = { showRealisasiDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosen ->
                            realisasiDateMillis = chosen
                        }
                        showRealisasiDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Pilih", fontWeight = FontWeight.Bold, color = Color(0xFF005FAF))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRealisasiDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Batal", color = Color(0xFF475569))
                }
            },
            colors = DatePickerDefaults.colors(containerColor = Color.White)
        ) {
            DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = "Pilih Tanggal Realisasi",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF003B73),
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                colors = DatePickerDefaults.colors(
                    containerColor = Color.White,
                    selectedDayContainerColor = Color(0xFF005FAF),
                    todayDateBorderColor = Color(0xFF005FAF),
                    todayContentColor = Color(0xFF005FAF)
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("loan_calculator_page"),
        color = Color(0xFFF3F6FB)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Gradient Header with Back Navigation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF003B73), Color(0xFF005FAF))
                        ),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("loan_calc_page_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Setting",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Kalkulator Pinjaman",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Simulasi angsuran anuitas & tabel pembayaran",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                val contentMaxWidth = maxWidth.coerceAtMost(680.dp)
                val availableTableWidth = (contentMaxWidth - 32.dp).coerceAtLeast(0.dp)
                val headerFontSize = when {
                    availableTableWidth >= 420.dp -> 9.5.sp
                    availableTableWidth >= 355.dp -> 8.8.sp
                    else -> 8.sp
                }
                val bodyFontSize = when {
                    availableTableWidth >= 420.dp -> 9.5.sp
                    availableTableWidth >= 355.dp -> 8.6.sp
                    else -> 7.8.sp
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Input Parameters Card (Compact)
                    item(key = "input_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LoanAnnuityCalculatorBody(
                                    selectedProduct = selectedProduct,
                                    onSelectProduct = { product ->
                                        selectedProduct = product
                                        if (product != LoanProductOption.RESTRUK) {
                                            selectedRestrukCandidate = null
                                            customerSearchQuery = ""
                                        }
                                        val nextTenor = tenorValue.coerceIn(1, product.maxTenor)
                                        if (tenorValue > product.maxTenor) {
                                            tenorInput = nextTenor.toString()
                                        }
                                        val auto = formatRateForInput(
                                            calculateAutoAnnualRate(
                                                product = product,
                                                plafon = plafonValue,
                                                tenorMonths = nextTenor,
                                                depositRatePercent = depositRateValue
                                            )
                                        )
                                        lastAutoRate = auto
                                        bungaInput = auto
                                    },
                                    restrukCandidates = restrukCandidates,
                                    customerSearchQuery = customerSearchQuery,
                                    onCustomerSearchQueryChange = { query ->
                                        customerSearchQuery = query
                                        if (selectedRestrukCandidate != null &&
                                            !query.equals(selectedRestrukCandidate?.customer?.namaNasabah, ignoreCase = true)
                                        ) {
                                            selectedRestrukCandidate = null
                                        }
                                    },
                                    selectedRestrukCandidate = selectedRestrukCandidate,
                                    onSelectRestrukCandidate = { candidate ->
                                        selectedRestrukCandidate = candidate
                                        customerSearchQuery = candidate.customer.namaNasabah
                                        plafonInput = candidate.sisaOs.roundToLong().toString()
                                        if (candidate.rate > 0.0) {
                                            val formattedRate = formatRateForInput(candidate.rate)
                                            lastAutoRate = formattedRate
                                            bungaInput = formattedRate
                                        }
                                    },
                                    onClearRestrukCandidate = {
                                        selectedRestrukCandidate = null
                                        customerSearchQuery = ""
                                    },
                                    plafonInput = plafonInput,
                                    onPlafonChange = { plafonInput = it },
                                    depositRateInput = depositRateInput,
                                    onDepositRateChange = { depositRateInput = it },
                                    bungaInput = bungaInput,
                                    onBungaChange = { bungaInput = it },
                                    tenorInput = tenorInput,
                                    onTenorChange = { tenorInput = it },
                                    isTenorOverMax = isTenorOverMax,
                                    schedule = schedule,
                                    rupiahFormatter = rupiahFormatter,
                                    showResultCard = false
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Highlighted Simulation Result Card
                    item(key = "result_card") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("loan_installment_result"),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF005FAF),
                            shadowElevation = 3.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF0B6DE0), Color(0xFF004B9C))
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Jumlah Angsuran",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = selectedProduct.label,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (schedule.isValid) {
                                        "Rp ${rupiahFormatter.format(schedule.monthlyInstallment)} / bln"
                                    } else {
                                        "Rp 0 / bln"
                                    },
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )

                                HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Total Angsuran",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = rupiahFormatter.format(schedule.totalPayment),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.testTag("loan_total_installment_value")
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Total Bunga",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = rupiahFormatter.format(schedule.totalInterest),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.testTag("loan_total_interest_value")
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Amortization Table Card Header
                    item(key = "table_header") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("loan_amortization_table"),
                            shape = if (schedule.isValid) {
                                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                            } else {
                                RoundedCornerShape(16.dp)
                            },
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.TableChart,
                                            contentDescription = "Tabel Angsuran",
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Tabel Angsuran",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF003B73)
                                            )
                                            Text(
                                                text = "Realisasi: ${formatInstallmentDateFull(realisasiDateMillis)}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF64748B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showRealisasiDatePicker = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("loan_realisasi_date_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = "Pilih Tanggal Realisasi",
                                            tint = Color(0xFF005FAF),
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }

                                if (schedule.isValid) {
                                    AmortizationTableHeaderRow(headerFontSize = headerFontSize)
                                } else {
                                    HorizontalDivider(color = Color(0xFFE2E8F0))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = null,
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = if (isTenorOverMax) {
                                                "Tenor maksimal untuk ${selectedProduct.label} adalah ${selectedProduct.maxTenor} bulan."
                                            } else {
                                                "Isi plafon pengajuan, bunga, dan tenor untuk menampilkan tabel angsuran."
                                            },
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF64748B),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (schedule.isValid) {
                        itemsIndexed(
                            items = schedule.rows,
                            key = { _, row -> "amort_row_${row.month}" }
                        ) { index, row ->
                            val monthDateLabel = remember(realisasiDateMillis, row.month) {
                                formatInstallmentDateShort(
                                    computeInstallmentDateMillis(realisasiDateMillis, row.month)
                                )
                            }
                            AmortizationTableDataRow(
                                row = row,
                                monthDateLabel = monthDateLabel,
                                isEven = index % 2 == 1,
                                rupiahFormatter = rupiahFormatter,
                                bodyFontSize = bodyFontSize
                            )
                        }

                        item(key = "table_footer") {
                            AmortizationTableTotalRow(
                                totalInstallment = schedule.totalPayment,
                                totalPrincipal = schedule.totalPrincipal,
                                totalInterest = schedule.totalInterest,
                                rupiahFormatter = rupiahFormatter,
                                bodyFontSize = bodyFontSize
                            )
                        }

                        item(key = "export_pdf_button") {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    if (isExportingPdf) return@Button
                                    isExportingPdf = true
                                    coroutineScope.launch {
                                        val req = LoanSimulationPdfRequest(
                                            product = selectedProduct,
                                            customerName = selectedRestrukCandidate?.customer?.namaNasabah,
                                            accountNumber = selectedRestrukCandidate?.customer?.noRekening,
                                            plafon = plafonValue.roundToLong(),
                                            annualRateDisplay = formatRateForInput(bungaValue),
                                            tenorMonths = effectiveTenor,
                                            realisasiDateMillis = realisasiDateMillis,
                                            schedule = schedule
                                        )
                                        val res = LoanCalculatorPdfExporter.generatePdf(context, req)
                                        isExportingPdf = false
                                        res.onSuccess { pdfFile ->
                                            val shared = LoanCalculatorPdfExporter.sharePdf(
                                                context = context,
                                                pdfFile = pdfFile,
                                                title = "Simulasi ${selectedProduct.label}"
                                            )
                                            if (!shared) {
                                                Toast.makeText(
                                                    context,
                                                    "Tidak ada aplikasi untuk membuka atau membagikan PDF.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                "Gagal membuat PDF: ${err.message ?: "Terjadi kesalahan"}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                enabled = !isExportingPdf,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF005FAF),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("loan_export_pdf_button")
                            ) {
                                if (isExportingPdf) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Membuat PDF...",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = "Export PDF",
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Export PDF",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AmortizationTableHeaderRow(
    headerFontSize: TextUnit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF005FAF))
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableHeaderCell("No", Modifier.weight(COL_WEIGHT_NO), TextAlign.Center, headerFontSize)
        TableHeaderCell("Bulan", Modifier.weight(COL_WEIGHT_BULAN), TextAlign.Center, headerFontSize)
        TableHeaderCell("Angsuran", Modifier.weight(COL_WEIGHT_ANGSURAN), TextAlign.End, headerFontSize)
        TableHeaderCell("Pokok", Modifier.weight(COL_WEIGHT_POKOK), TextAlign.End, headerFontSize)
        TableHeaderCell("Bunga", Modifier.weight(COL_WEIGHT_BUNGA), TextAlign.End, headerFontSize)
        TableHeaderCell("Sisa Pokok", Modifier.weight(COL_WEIGHT_SISA), TextAlign.End, headerFontSize)
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign,
    fontSize: TextUnit
) {
    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = modifier.padding(horizontal = 1.5.dp)
    )
}

@Composable
private fun AmortizationTableDataRow(
    row: AmortizationRow,
    monthDateLabel: String,
    isEven: Boolean,
    rupiahFormatter: NumberFormat,
    bodyFontSize: TextUnit
) {
    val bgColor = if (isEven) Color(0xFFF8FAFC) else Color.White
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val strokeWidth = 1.dp.toPx()
                val borderColor = Color(0xFFE2E8F0)
                drawLine(
                    color = borderColor,
                    start = Offset(strokeWidth / 2f, 0f),
                    end = Offset(strokeWidth / 2f, size.height),
                    strokeWidth = strokeWidth
                )
                drawLine(
                    color = borderColor,
                    start = Offset(size.width - strokeWidth / 2f, 0f),
                    end = Offset(size.width - strokeWidth / 2f, size.height),
                    strokeWidth = strokeWidth
                )
            },
        color = bgColor
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableBodyCell(
                    text = row.month.toString(),
                    modifier = Modifier.weight(COL_WEIGHT_NO),
                    textAlign = TextAlign.Center,
                    color = Color(0xFF003B73),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = bodyFontSize
                )
                TableBodyCell(
                    text = monthDateLabel,
                    modifier = Modifier.weight(COL_WEIGHT_BULAN),
                    textAlign = TextAlign.Center,
                    color = Color(0xFF334155),
                    fontWeight = FontWeight.Medium,
                    fontSize = bodyFontSize
                )
                TableBodyCell(
                    text = rupiahFormatter.format(row.installment),
                    modifier = Modifier.weight(COL_WEIGHT_ANGSURAN),
                    textAlign = TextAlign.End,
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = bodyFontSize
                )
                TableBodyCell(
                    text = rupiahFormatter.format(row.principal),
                    modifier = Modifier.weight(COL_WEIGHT_POKOK),
                    textAlign = TextAlign.End,
                    color = Color(0xFF334155),
                    fontWeight = FontWeight.Normal,
                    fontSize = bodyFontSize
                )
                TableBodyCell(
                    text = rupiahFormatter.format(row.interest),
                    modifier = Modifier.weight(COL_WEIGHT_BUNGA),
                    textAlign = TextAlign.End,
                    color = Color(0xFF475569),
                    fontWeight = FontWeight.Normal,
                    fontSize = bodyFontSize
                )
                TableBodyCell(
                    text = rupiahFormatter.format(row.remainingBalance),
                    modifier = Modifier.weight(COL_WEIGHT_SISA),
                    textAlign = TextAlign.End,
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Medium,
                    fontSize = bodyFontSize
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = Color(0xFFE2E8F0))
        }
    }
}

@Composable
private fun AmortizationTableTotalRow(
    totalInstallment: Long,
    totalPrincipal: Long,
    totalInterest: Long,
    rupiahFormatter: NumberFormat,
    bodyFontSize: TextUnit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
        color = Color(0xFFEFF6FF),
        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableBodyCell(
                text = "Total",
                modifier = Modifier.weight(COL_WEIGHT_NO + COL_WEIGHT_BULAN),
                textAlign = TextAlign.Center,
                color = Color(0xFF003B73),
                fontWeight = FontWeight.ExtraBold,
                fontSize = bodyFontSize
            )
            TableBodyCell(
                text = rupiahFormatter.format(totalInstallment),
                modifier = Modifier.weight(COL_WEIGHT_ANGSURAN),
                textAlign = TextAlign.End,
                color = Color(0xFF003B73),
                fontWeight = FontWeight.ExtraBold,
                fontSize = bodyFontSize
            )
            TableBodyCell(
                text = rupiahFormatter.format(totalPrincipal),
                modifier = Modifier.weight(COL_WEIGHT_POKOK),
                textAlign = TextAlign.End,
                color = Color(0xFF003B73),
                fontWeight = FontWeight.Bold,
                fontSize = bodyFontSize
            )
            TableBodyCell(
                text = rupiahFormatter.format(totalInterest),
                modifier = Modifier.weight(COL_WEIGHT_BUNGA),
                textAlign = TextAlign.End,
                color = Color(0xFF003B73),
                fontWeight = FontWeight.Bold,
                fontSize = bodyFontSize
            )
            TableBodyCell(
                text = "0",
                modifier = Modifier.weight(COL_WEIGHT_SISA),
                textAlign = TextAlign.End,
                color = Color(0xFF003B73),
                fontWeight = FontWeight.Bold,
                fontSize = bodyFontSize
            )
        }
    }
}

@Composable
private fun TableBodyCell(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign,
    color: Color,
    fontWeight: FontWeight,
    fontSize: TextUnit
) {
    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(fontFeatureSettings = "tnum"),
        modifier = modifier.padding(horizontal = 1.5.dp)
    )
}

@Composable
fun LoanAnnuityCalculatorCard(
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        LoanAnnuityCalculatorSection(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@Composable
fun LoanAnnuityCalculatorSection(
    modifier: Modifier = Modifier,
    usePopupRowStyle: Boolean = false,
    customers: List<CustomerEntity> = emptyList(),
    dailyDataMap: Map<String, CustomerEntity> = emptyMap()
) {
    var isExpanded by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf(LoanProductOption.KUPEDES) }
    var plafonInput by remember { mutableStateOf("0") }
    var depositRateInput by remember { mutableStateOf("0") }
    var tenorInput by remember { mutableStateOf("24") }
    var customerSearchQuery by remember { mutableStateOf("") }
    var selectedRestrukCandidate by remember { mutableStateOf<RestrukCustomerCandidate?>(null) }

    var bungaInput by remember {
        mutableStateOf(
            formatRateForInput(
                calculateAutoAnnualRate(
                    product = LoanProductOption.KUPEDES,
                    plafon = 0.0,
                    tenorMonths = 24,
                    depositRatePercent = 0.0
                )
            )
        )
    }
    var lastAutoRate by remember { mutableStateOf(bungaInput) }

    val indonesiaLocale = remember { Locale.forLanguageTag("id-ID") }
    val rupiahFormatter = remember(indonesiaLocale) {
        NumberFormat.getNumberInstance(indonesiaLocale).apply {
            maximumFractionDigits = 0
        }
    }

    val restrukCandidates = remember(customers, dailyDataMap) {
        buildRestrukCandidates(customers, dailyDataMap)
    }

    val plafonValue = plafonInput.toDoubleOrNull() ?: 0.0
    val depositRateValue = depositRateInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val tenorValue = tenorInput.toIntOrNull() ?: 0
    val isTenorOverMax = tenorValue > selectedProduct.maxTenor
    val effectiveTenor = if (tenorValue in 1..selectedProduct.maxTenor) tenorValue else 0

    LaunchedEffect(selectedProduct, plafonValue, tenorValue, depositRateValue, selectedRestrukCandidate) {
        if (selectedProduct == LoanProductOption.RESTRUK && selectedRestrukCandidate != null) {
            return@LaunchedEffect
        }
        val computedAuto = formatRateForInput(
            calculateAutoAnnualRate(
                product = selectedProduct,
                plafon = plafonValue,
                tenorMonths = tenorValue.coerceAtLeast(1),
                depositRatePercent = depositRateValue
            )
        )
        if (computedAuto != lastAutoRate) {
            lastAutoRate = computedAuto
            bungaInput = computedAuto
        }
    }

    val bungaValue = bungaInput.replace(',', '.').toDoubleOrNull() ?: 0.0

    val schedule = remember(plafonValue, bungaValue, effectiveTenor, selectedProduct) {
        generateAmortizationSchedule(
            plafon = plafonValue,
            annualRatePercent = bungaValue,
            tenorMonths = effectiveTenor,
            roundUpToHundred = selectedProduct.roundUpInstallmentToHundred
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val headerShape = if (usePopupRowStyle) RoundedCornerShape(16.dp) else RoundedCornerShape(10.dp)
        val headerBgColor = if (usePopupRowStyle) {
            if (isExpanded) Color(0xFFEBF4FF) else Color.Transparent
        } else {
            if (isExpanded) Color(0xFF005FAF) else Color(0xFFF1F5F9)
        }
        val headerBorder = if (usePopupRowStyle) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                color = if (isExpanded) Color(0xFF00386B) else Color(0xFFCBD5E1)
            )
        }
        val headerIconTint = if (usePopupRowStyle) {
            Color(0xFF005FAF)
        } else {
            if (isExpanded) Color.White else Color(0xFF005FAF)
        }
        val headerTitleColor = if (usePopupRowStyle) {
            if (isExpanded) Color(0xFF005FAF) else Color(0xFF1E293B)
        } else {
            if (isExpanded) Color.White else Color(0xFF00386B)
        }
        val headerSubtitleColor = if (usePopupRowStyle) {
            Color(0xFF64748B)
        } else {
            if (isExpanded) Color.White.copy(alpha = 0.85f) else Color(0xFF64748B)
        }
        val headerChevronTint = if (usePopupRowStyle) {
            if (isExpanded) Color(0xFF005FAF) else Color(0xFF64748B)
        } else {
            if (isExpanded) Color.White else Color(0xFF64748B)
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(headerShape)
                .testTag("loan_calc_toggle")
                .clickable { isExpanded = !isExpanded },
            shape = headerShape,
            color = headerBgColor,
            border = headerBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (usePopupRowStyle) 14.dp else 12.dp,
                        vertical = if (usePopupRowStyle) 12.dp else 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (usePopupRowStyle) 14.dp else 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = "Kalkulator Pinjaman",
                        tint = headerIconTint,
                        modifier = Modifier.size(if (usePopupRowStyle) 22.dp else 18.dp)
                    )
                    Column {
                        Text(
                            text = "Kalkulator Pinjaman",
                            fontSize = if (usePopupRowStyle) 14.5.sp else 14.sp,
                            fontWeight = if (usePopupRowStyle && !isExpanded) FontWeight.SemiBold else FontWeight.Bold,
                            color = headerTitleColor
                        )
                        Text(
                            text = if (isExpanded) {
                                "Ketuk untuk menyembunyikan kalkulator"
                            } else {
                                "Simulasi angsuran & jadwal pembayaran"
                            },
                            fontSize = 11.sp,
                            color = headerSubtitleColor
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Tutup Kalkulator" else "Buka Kalkulator",
                    tint = headerChevronTint
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoanAnnuityCalculatorBody(
                    selectedProduct = selectedProduct,
                    onSelectProduct = { product ->
                        selectedProduct = product
                        if (product != LoanProductOption.RESTRUK) {
                            selectedRestrukCandidate = null
                            customerSearchQuery = ""
                        }
                        val nextTenor = tenorValue.coerceIn(1, product.maxTenor)
                        if (tenorValue > product.maxTenor) {
                            tenorInput = nextTenor.toString()
                        }
                        val auto = formatRateForInput(
                            calculateAutoAnnualRate(
                                product = product,
                                plafon = plafonValue,
                                tenorMonths = nextTenor,
                                depositRatePercent = depositRateValue
                            )
                        )
                        lastAutoRate = auto
                        bungaInput = auto
                    },
                    restrukCandidates = restrukCandidates,
                    customerSearchQuery = customerSearchQuery,
                    onCustomerSearchQueryChange = { query ->
                        customerSearchQuery = query
                        if (selectedRestrukCandidate != null &&
                            !query.equals(selectedRestrukCandidate?.customer?.namaNasabah, ignoreCase = true)
                        ) {
                            selectedRestrukCandidate = null
                        }
                    },
                    selectedRestrukCandidate = selectedRestrukCandidate,
                    onSelectRestrukCandidate = { candidate ->
                        selectedRestrukCandidate = candidate
                        customerSearchQuery = candidate.customer.namaNasabah
                        plafonInput = candidate.sisaOs.roundToLong().toString()
                        if (candidate.rate > 0.0) {
                            val formattedRate = formatRateForInput(candidate.rate)
                            lastAutoRate = formattedRate
                            bungaInput = formattedRate
                        }
                    },
                    onClearRestrukCandidate = {
                        selectedRestrukCandidate = null
                        customerSearchQuery = ""
                    },
                    plafonInput = plafonInput,
                    onPlafonChange = { plafonInput = it },
                    depositRateInput = depositRateInput,
                    onDepositRateChange = { depositRateInput = it },
                    bungaInput = bungaInput,
                    onBungaChange = { bungaInput = it },
                    tenorInput = tenorInput,
                    onTenorChange = { tenorInput = it },
                    isTenorOverMax = isTenorOverMax,
                    schedule = schedule,
                    rupiahFormatter = rupiahFormatter,
                    showResultCard = true
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoanAnnuityCalculatorBody(
    selectedProduct: LoanProductOption,
    onSelectProduct: (LoanProductOption) -> Unit,
    restrukCandidates: List<RestrukCustomerCandidate>,
    customerSearchQuery: String,
    onCustomerSearchQueryChange: (String) -> Unit,
    selectedRestrukCandidate: RestrukCustomerCandidate?,
    onSelectRestrukCandidate: (RestrukCustomerCandidate) -> Unit,
    onClearRestrukCandidate: () -> Unit,
    plafonInput: String,
    onPlafonChange: (String) -> Unit,
    depositRateInput: String,
    onDepositRateChange: (String) -> Unit,
    bungaInput: String,
    onBungaChange: (String) -> Unit,
    tenorInput: String,
    onTenorChange: (String) -> Unit,
    isTenorOverMax: Boolean,
    schedule: AmortizationScheduleResult,
    rupiahFormatter: NumberFormat,
    showResultCard: Boolean
) {
    var productDropdownExpanded by remember { mutableStateOf(false) }
    var tenorDropdownExpanded by remember { mutableStateOf(false) }
    var showRestrukSuggestions by remember { mutableStateOf(false) }

    val matchingCandidates = remember(restrukCandidates, customerSearchQuery) {
        val q = customerSearchQuery.trim()
        if (q.isEmpty()) {
            restrukCandidates.take(15)
        } else {
            restrukCandidates.filter { cand ->
                cand.customer.namaNasabah.contains(q, ignoreCase = true) ||
                    cand.customer.noRekening.contains(q, ignoreCase = true) ||
                    cand.customer.cif.contains(q, ignoreCase = true)
            }.take(20)
        }
    }

    // 1. Produk Pinjaman (Compact Droplist tanpa angka 1-6)
    ExposedDropdownMenuBox(
        expanded = productDropdownExpanded,
        onExpandedChange = { productDropdownExpanded = !productDropdownExpanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        CompactLabeledField(
            label = "Produk Pinjaman",
            value = selectedProduct.label,
            onValueChange = {},
            readOnly = true,
            trailingIcon = {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = productDropdownExpanded)
                }
            },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
            fieldModifier = Modifier.testTag("loan_product_dropdown")
        )

        ExposedDropdownMenu(
            expanded = productDropdownExpanded,
            onDismissRequest = { productDropdownExpanded = false },
            containerColor = Color.White
        ) {
            LoanProductOption.entries.forEach { product ->
                val isSelected = selectedProduct == product
                DropdownMenuItem(
                    text = {
                        Text(
                            text = product.label,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color(0xFF005FAF) else Color(0xFF0F172A)
                        )
                    },
                    onClick = {
                        onSelectProduct(product)
                        productDropdownExpanded = false
                        showRestrukSuggestions = false
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .background(if (isSelected) Color(0xFFEFF6FF) else Color.Transparent)
                        .testTag("loan_product_option_${product.name.lowercase()}")
                )
            }
        }
    }

    // 1b. Pencarian Nama Nasabah (khusus produk Restruk)
    AnimatedVisibility(visible = selectedProduct == LoanProductOption.RESTRUK) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CompactLabeledField(
                label = "Nama Nasabah",
                value = customerSearchQuery,
                onValueChange = { raw ->
                    onCustomerSearchQueryChange(raw)
                    showRestrukSuggestions = true
                },
                placeholder = "Cari nama atau no. rekening...",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Cari Nasabah",
                        tint = Color(0xFF005FAF),
                        modifier = Modifier.size(17.dp)
                    )
                },
                trailingIcon = if (customerSearchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                onClearRestrukCandidate()
                                showRestrukSuggestions = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("loan_restruk_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Hapus pencarian",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                fieldModifier = Modifier.testTag("loan_restruk_customer_input")
            )

            selectedRestrukCandidate?.let { picked ->
                val rekText = picked.customer.noRekening.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                Text(
                    text = "Sisa OS: Rp ${rupiahFormatter.format(picked.sisaOs.roundToLong())} • Bunga: ${formatRateForInput(picked.rate)}%$rekText",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF005FAF),
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }

            if (showRestrukSuggestions && selectedRestrukCandidate == null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp)
                        .testTag("loan_restruk_suggestions"),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    shadowElevation = 3.dp
                ) {
                    if (matchingCandidates.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (restrukCandidates.isEmpty()) {
                                    "Data nasabah belum tersedia. Lakukan sinkron data terlebih dahulu."
                                } else {
                                    "Nasabah tidak ditemukan."
                                },
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            matchingCandidates.forEachIndexed { idx, candidate ->
                                val cust = candidate.customer
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            onSelectRestrukCandidate(candidate)
                                            showRestrukSuggestions = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("loan_restruk_item_$idx"),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = cust.namaNasabah,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subParts = buildList {
                                        if (cust.noRekening.isNotBlank()) add(cust.noRekening)
                                        add("OS: Rp ${rupiahFormatter.format(candidate.sisaOs.roundToLong())}")
                                        if (candidate.rate > 0.0) {
                                            add("Bunga: ${formatRateForInput(candidate.rate)}%")
                                        }
                                    }
                                    Text(
                                        text = subParts.joinToString(" • "),
                                        fontSize = 10.sp,
                                        color = Color(0xFF475569),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (idx < matchingCandidates.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = Color(0xFFE2E8F0))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 2. Plafon Pengajuan
    CompactLabeledField(
        label = "Plafon Pengajuan",
        value = plafonInput,
        onValueChange = { raw ->
            onPlafonChange(sanitizePlafonInput(raw))
        },
        prefix = "Rp ",
        visualTransformation = ThousandSeparatorVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        fieldModifier = Modifier.testTag("loan_plafon_input")
    )

    // 2b. Bunga Deposito (khusus Cash Collateral)
    AnimatedVisibility(visible = selectedProduct == LoanProductOption.CASH_COLLATERAL) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            CompactLabeledField(
                label = "Bunga Deposito (% / thn)",
                value = depositRateInput,
                onValueChange = { raw ->
                    onDepositRateChange(sanitizeDecimalRateInput(raw))
                },
                suffix = "%",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                fieldModifier = Modifier.testTag("loan_deposit_rate_input")
            )
            Text(
                text = "Rumus otomatis: ((Deposito + 0,20%) / (1 - 5,81%)) + 1,90%",
                fontSize = 10.sp,
                color = Color(0xFF64748B),
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }

    // 3. Bunga & Tenor (compact side-by-side)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        CompactLabeledField(
            label = "Bunga (% / thn)",
            value = bungaInput,
            onValueChange = { raw ->
                onBungaChange(sanitizeDecimalRateInput(raw))
            },
            suffix = "%",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
            fieldModifier = Modifier.testTag("loan_bunga_input")
        )

        ExposedDropdownMenuBox(
            expanded = tenorDropdownExpanded,
            onExpandedChange = { /* Controlled via chevron so manual typing stays smooth */ },
            modifier = Modifier.weight(1f)
        ) {
            CompactLabeledField(
                label = "Tenor (Bln)",
                value = tenorInput,
                onValueChange = { raw ->
                    onTenorChange(raw.filter { it.isDigit() }.take(3))
                },
                isError = isTenorOverMax,
                errorText = if (isTenorOverMax) "Maks. ${selectedProduct.maxTenor} bln" else null,
                trailingIcon = {
                    IconButton(
                        onClick = { tenorDropdownExpanded = !tenorDropdownExpanded },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("loan_tenor_dropdown_button")
                    ) {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = tenorDropdownExpanded)
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                    .fillMaxWidth(),
                fieldModifier = Modifier.testTag("loan_tenor_input")
            )

            ExposedDropdownMenu(
                expanded = tenorDropdownExpanded,
                onDismissRequest = { tenorDropdownExpanded = false },
                containerColor = Color.White,
                modifier = Modifier.heightIn(max = 280.dp)
            ) {
                selectedProduct.tenorPresets.forEach { preset ->
                    val isSelected = tenorInput == preset.toString()
                    val isMusimanOnly = (selectedProduct == LoanProductOption.KUPEDES ||
                        selectedProduct == LoanProductOption.KUR ||
                        selectedProduct == LoanProductOption.KUPRA) &&
                        (preset == 3 || preset == 4)
                    val presetLabel = if (isMusimanOnly) {
                        "$preset Bln (Musiman)"
                    } else {
                        "$preset Bln"
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = presetLabel,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFF005FAF) else Color(0xFF0F172A)
                            )
                        },
                        onClick = {
                            onTenorChange(preset.toString())
                            tenorDropdownExpanded = false
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .background(if (isSelected) Color(0xFFEFF6FF) else Color.Transparent)
                            .testTag("loan_tenor_option_$preset")
                    )
                }
            }
        }
    }

    if (showResultCard) {
        // 4. Jumlah Angsuran
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("loan_installment_result"),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFEBF5FF),
            border = BorderStroke(1.dp, Color(0xFF93C5FD))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Jumlah Angsuran (${selectedProduct.label})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E40AF)
                    )
                    Text(
                        text = if (schedule.isValid) {
                            "Rp ${rupiahFormatter.format(schedule.monthlyInstallment)} / bln"
                        } else {
                            "Rp 0 / bln"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF005FAF),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                HorizontalDivider(color = Color(0xFFBFDBFE))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Total Angsuran",
                            fontSize = 10.sp,
                            color = Color(0xFF475569)
                        )
                        Text(
                            text = rupiahFormatter.format(schedule.totalPayment),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF003B73),
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Total Bunga",
                            fontSize = 10.sp,
                            color = Color(0xFF475569)
                        )
                        Text(
                            text = rupiahFormatter.format(schedule.totalInterest),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF003B73),
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}
