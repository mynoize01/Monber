package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.example.ui.theme.BentoOnSurface
import com.example.ui.theme.BentoOutlineVariant
import com.example.ui.theme.BentoPrimary
import com.example.ui.theme.BentoSurface
import com.example.ui.viewmodel.MantriLoginOption

@Composable
fun PnLoginPopupDialog(
    initialPn: String,
    mantriOptions: List<MantriLoginOption> = emptyList(),
    onDismiss: () -> Unit,
    onLogin: (String) -> Unit,
    onLogoffClick: (() -> Unit)? = null
) {
    val initialDigits = remember(initialPn) {
        initialPn.trim().filter { it.isDigit() }.trimStart('0')
    }
    val initialOption = remember(initialPn, mantriOptions) {
        if (initialPn.isBlank()) {
            null
        } else {
            mantriOptions.firstOrNull { opt ->
                (opt.pn.isNotBlank() && initialDigits.isNotBlank() && opt.pn.trimStart('0') == initialDigits) ||
                    opt.pn.equals(initialPn.trim(), ignoreCase = true) ||
                    opt.name.equals(initialPn.trim(), ignoreCase = true)
            }
        }
    }
    var selectedOption by remember(initialOption) { mutableStateOf(initialOption) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var promptFontSize by remember { mutableStateOf(10.5.sp) }
    var dropdownWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val abovePositionProvider = remember(density) {
        val gapPx = with(density) { 12.dp.roundToPx() }
        val topMarginPx = with(density) { 8.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val x = anchorBounds.left.coerceIn(
                    0,
                    (windowSize.width - popupContentSize.width).coerceAtLeast(0)
                )
                val y = (anchorBounds.top - popupContentSize.height - gapPx)
                    .coerceAtLeast(topMarginPx)
                return IntOffset(x, y)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 600.dp)
                .padding(6.dp),
            shape = RoundedCornerShape(18.dp),
            color = BentoSurface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 10.dp)
            ) {
                // Header text + White pill droplist + Left overlapping orange profile badge
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        Text(
                            text = "Pilih nama mantri untuk masuk menu kelolaan Anda",
                            color = BentoPrimary,
                            fontSize = promptFontSize,
                            lineHeight = (promptFontSize.value + 2.5f).sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                if (result.hasVisualOverflow && promptFontSize.value > 7.5f) {
                                    promptFontSize = (promptFontSize.value - 0.4f).sp
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 64.dp, end = 2.dp, bottom = 5.dp)
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .onGloballyPositioned { coords ->
                                        if (coords.size.width > 0) {
                                            dropdownWidthPx = coords.size.width
                                        }
                                    }
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .border(
                                        width = 1.4.dp,
                                        color = BentoPrimary,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable { dropdownExpanded = !dropdownExpanded }
                                    .padding(start = 72.dp, end = 14.dp)
                                    .testTag("pn_login_dropdown"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val displayText = selectedOption?.name
                                        ?: if (mantriOptions.isEmpty() && initialPn.isNotBlank()) initialPn
                                        else ""
                                    if (displayText.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = displayText,
                                                color = BentoOnSurface,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            val pnBadge = selectedOption?.pn.orEmpty()
                                            if (pnBadge.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color(0xFFEBF5FF)
                                                ) {
                                                    Text(
                                                        text = pnBadge,
                                                        color = BentoPrimary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = if (mantriOptions.isEmpty()) "Data mantri belum tersedia" else "Pilih Nama Mantri",
                                            color = Color(0xFF7D8590),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp)
                                        )
                                    }

                                    Icon(
                                        imageVector = if (dropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = "Pilih Nama Mantri",
                                        tint = BentoPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            if (dropdownExpanded) {
                                Popup(
                                    popupPositionProvider = abovePositionProvider,
                                    onDismissRequest = { dropdownExpanded = false },
                                    properties = PopupProperties(focusable = true)
                                ) {
                                    val popupWidthModifier = if (dropdownWidthPx > 0) {
                                        Modifier.width(with(density) { dropdownWidthPx.toDp() })
                                    } else {
                                        Modifier.fillMaxWidth()
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFD6E0EA)),
                                        shadowElevation = 10.dp,
                                        modifier = popupWidthModifier
                                            .heightIn(max = 260.dp)
                                            .testTag("pn_login_dropdown_menu")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            if (mantriOptions.isEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { dropdownExpanded = false }
                                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                                ) {
                                                    Text(
                                                        text = "Data mantri belum tersedia. Sinkronkan data terlebih dahulu.",
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF64748B)
                                                    )
                                                }
                                            } else {
                                                mantriOptions.forEachIndexed { idx, option ->
                                                    val isSelected = selectedOption == option
                                                    if (idx > 0) {
                                                        HorizontalDivider(
                                                            color = Color(0xFFF1F5F9),
                                                            thickness = 0.7.dp
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .background(if (isSelected) Color(0xFFEBF5FF) else Color.White)
                                                            .clickable {
                                                                selectedOption = option
                                                                dropdownExpanded = false
                                                            }
                                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                                            .testTag("pn_login_option_$idx"),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .padding(end = 8.dp)
                                                        ) {
                                                            Text(
                                                                text = option.name,
                                                                fontSize = 13.5.sp,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSelected) BentoPrimary else BentoOnSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (option.pn.isNotBlank()) {
                                                                Text(
                                                                    text = "PN ${option.pn}",
                                                                    fontSize = 10.5.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = Color(0xFF64748B),
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Terpilih",
                                                                tint = BentoPrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Overlapping orange circle avatar badge on the left end of the pill droplist
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(y = 3.dp)
                            .size(58.dp)
                            .zIndex(2f)
                            .shadow(
                                elevation = 4.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = 0.16f),
                                spotColor = Color.Black.copy(alpha = 0.16f)
                            )
                            .clip(CircleShape)
                            .background(BentoOutlineVariant)
                            .semantics { contentDescription = "Ikon Login PN" },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(32.dp)) {
                            val strokeWidth = 2.1.dp.toPx()
                            val strokeStyle = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            val w = size.width
                            val h = size.height

                            // Head circle
                            drawCircle(
                                color = Color.White,
                                radius = w * 0.19f,
                                center = Offset(w * 0.5f, h * 0.31f),
                                style = strokeStyle
                            )

                            // Shoulder arch with flat baseline
                            val shoulderRect = Rect(
                                left = w * 0.16f,
                                top = h * 0.56f,
                                right = w * 0.84f,
                                bottom = h * 1.14f
                            )
                            val shoulderPath = Path().apply {
                                arcTo(
                                    rect = shoulderRect,
                                    startAngleDegrees = 180f,
                                    sweepAngleDegrees = 180f,
                                    forceMoveTo = true
                                )
                                close()
                            }
                            drawPath(
                                path = shoulderPath,
                                color = Color.White,
                                style = strokeStyle
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val loginValue = selectedOption?.let { it.pn.ifBlank { it.name } }.orEmpty()

                // Full-width corporate blue LOGIN pill button
                Button(
                    onClick = {
                        if (loginValue.isNotBlank()) {
                            onLogin(loginValue)
                        }
                    },
                    enabled = loginValue.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = BentoPrimary.copy(alpha = 0.45f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pn_login_submit_button")
                ) {
                    Text(
                        text = "LOGIN",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Bottom action row: Batal on the left (and Logoff on the right if already logged in)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pn_login_cancel_button")
                    ) {
                        Text(
                            text = "Batal",
                            color = BentoPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (onLogoffClick != null && initialPn.isNotBlank()) {
                        TextButton(
                            onClick = onLogoffClick,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pn_login_logoff_button")
                        ) {
                            Text(
                                text = "Logoff",
                                color = Color(0xFFD32F2F),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
