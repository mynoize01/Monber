package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.CustomerViewModel

@Composable
fun MasterLinkDialog(
    viewModel: CustomerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val savedMasterUrl by viewModel.masterLinkUrl.collectAsState()
    val isApplying by viewModel.isApplyingMasterLink.collectAsState()
    val statusMessage by viewModel.masterLinkStatusMessage.collectAsState()
    val isOfflineModeEnabled by viewModel.isOfflineModeEnabled.collectAsState()

    val url1 by viewModel.url1.collectAsState()
    val url2 by viewModel.url2.collectAsState()
    val url3 by viewModel.url3.collectAsState()
    val url4 by viewModel.url4.collectAsState()
    val eUrl1 by viewModel.eUrl1.collectAsState()
    val eUrl2 by viewModel.eUrl2.collectAsState()
    val di319Url by viewModel.di319Url.collectAsState()
    val lw325DailyUrl by viewModel.lw325DailyUrl.collectAsState()
    val collectionReportUrl by viewModel.collectionReportUrl.collectAsState()

    val filledMonthlyCount = viewModel.lw321AllUrls.values.count { state ->
        state.collectAsState().value.isNotBlank()
    }
    val filledBaseCount = listOf(
        url1, url2, url3, url4, eUrl1, eUrl2, di319Url, lw325DailyUrl, collectionReportUrl
    ).count { it.isNotBlank() }
    val totalFilledLinks = filledBaseCount + filledMonthlyCount

    var inputUrl by remember(savedMasterUrl) { mutableStateOf(savedMasterUrl) }
    var overwriteExisting by remember { mutableStateOf(true) }
    var syncAfterApply by remember(isOfflineModeEnabled) { mutableStateOf(!isOfflineModeEnabled) }
    var showFormatGuide by remember { mutableStateOf(false) }

    val masterSheetTsvTemplate = remember {
        buildString {
            appendLine("key\tnama\turl")
            appendLine("url_3\tLW321 Daily\t")
            appendLine("di319_url\tDI319\t")
            appendLine("lw325_daily_url\tLW325 Daily\t")
            appendLine("collection_report_url\tCollection Report\t")
            appendLine("url_1\tLW321 Bulan Lalu\t")
            appendLine("url_2\tLW321 Akhir Bulan\t")
            appendLine("e_url_1\tLW325 Akhir Bulan\t")
            appendLine("url_4\tDatabase LW321\t")
            appendLine("e_url_2\tDatabase LW325\t")
            val months = listOf(
                "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                "Juli", "Agustus", "September", "Oktober", "November", "Desember"
            )
            for (m in 1..24) {
                val mName = months[(m - 1) % 12]
                appendLine("lw321_all_$m\tLW321 All - ${String.format("%02d", m)}. $mName\t")
            }
        }.trimEnd()
    }

    AlertDialog(
        onDismissRequest = {
            if (!isApplying) {
                viewModel.clearMasterLinkStatus()
                onDismiss()
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEBF4FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                        contentDescription = "Master Link",
                        tint = Color(0xFF005FAF),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Master Link",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00386B)
                    )
                    Text(
                        text = "Isi semua kolom link dari 1 Master Sheet",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Status pill: existing links count stays intact
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF0F9FF),
                    border = BorderStroke(1.dp, Color(0xFFBAE6FD))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Kolom link terisi saat ini: $totalFilledLinks / 33 kolom (link lama tetap tersimpan).",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0369A1),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Master Link Single Input Box
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Link Master Spreadsheet (3 Kolom: key | nama | url)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BasicTextField(
                            value = inputUrl,
                            onValueChange = {
                                inputUrl = it
                                viewModel.saveMasterLinkUrl(it)
                            },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                color = Color(0xFF1E293B)
                            ),
                            singleLine = true,
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("master_link_url_input"),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                                        .border(
                                            1.dp,
                                            if (inputUrl.isNotBlank()) Color(0xFF005FAF).copy(alpha = 0.6f) else Color(0xFFCBD5E1),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (inputUrl.isBlank()) {
                                        Text(
                                            text = "https://docs.google.com/spreadsheets/...",
                                            fontSize = 10.5.sp,
                                            color = Color.Gray.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )

                        IconButton(
                            onClick = {
                                val clip = clipboardManager.getText()?.text ?: ""
                                if (clip.isNotBlank()) {
                                    inputUrl = clip.trim()
                                    viewModel.saveMasterLinkUrl(clip)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("master_link_paste_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Tempel Link",
                                tint = Color(0xFF005FAF),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (inputUrl.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    inputUrl = ""
                                    viewModel.saveMasterLinkUrl("")
                                    viewModel.clearMasterLinkStatus()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("master_link_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Hapus Master Link",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Options
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { overwriteExisting = !overwriteExisting }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = overwriteExisting,
                            onCheckedChange = { overwriteExisting = it },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF005FAF))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Timpa kolom yang sudah terisi",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1E293B)
                            )
                            Text(
                                text = "Baris URL kosong di Master Sheet tidak menghapus link lama",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isOfflineModeEnabled) { syncAfterApply = !syncAfterApply }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = syncAfterApply && !isOfflineModeEnabled,
                            onCheckedChange = { syncAfterApply = it },
                            enabled = !isOfflineModeEnabled,
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF005FAF))
                        )
                        Text(
                            text = if (isOfflineModeEnabled) {
                                "Sinkronisasi otomatis nonaktif saat Mode Offline"
                            } else {
                                "Langsung sinkronkan data setelah link terisi"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOfflineModeEnabled) Color(0xFF94A3B8) else Color(0xFF334155)
                        )
                    }
                }

                // Collapsible 3-Column Format Guide + Copy Template
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showFormatGuide = !showFormatGuide }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Panduan Format 3 Kolom (key | nama | url)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00386B),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showFormatGuide) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Toggle Panduan",
                                tint = Color(0xFF005FAF),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = showFormatGuide) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Buat 3 kolom di Google Sheets dengan header: key, nama, url. Akses sheet diset 'Siapa saja yang memiliki link (Viewer)'.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                    color = Color(0xFF475569)
                                )
                                Text(
                                    text = "Contoh key: url_3 (LW321 Daily), url_1 (LW321 Bln Lalu), url_2 (LW321 Akhir Bln), url_4 (DB LW321), e_url_1 (LW325 Akhir Bln), e_url_2 (DB LW325), di319_url, lw325_daily_url, collection_report_url, lw321_all_1 s.d. lw321_all_24.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                    color = Color(0xFF64748B)
                                )
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(masterSheetTsvTemplate))
                                        Toast.makeText(
                                            context,
                                            "Template 3 kolom disalin! Tempel langsung di Google Sheets sel A1.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 40.dp)
                                        .testTag("copy_master_template_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = Color(0xFF005FAF)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Salin Template 33 Baris (key | nama | url)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF005FAF)
                                    )
                                }
                            }
                        }
                    }
                }

                // Result feedback card
                statusMessage?.let { (isSuccess, msg) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSuccess) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                        border = BorderStroke(
                            1.dp,
                            if (isSuccess) Color(0xFFA7F3D0) else Color(0xFFFECACA)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (isSuccess) Color(0xFF059669) else Color(0xFFDC2626),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = if (isSuccess) Color(0xFF065F46) else Color(0xFF991B1B),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.applyMasterLinksFromUrl(
                        rawUrl = inputUrl,
                        overwriteExisting = overwriteExisting,
                        syncAfterApply = syncAfterApply && !isOfflineModeEnabled
                    )
                },
                enabled = !isApplying,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF005FAF)),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("master_link_apply_button")
            ) {
                if (isApplying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Memproses...")
                } else {
                    Text("Terapkan Link", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (!isApplying) {
                        viewModel.clearMasterLinkStatus()
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("master_link_close_button")
            ) {
                Text("Tutup", color = Color(0xFF475569))
            }
        }
    )
}
