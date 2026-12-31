package com.example.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.desa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

private data class KelolaanWidgetRow(
    val nama: String,
    val osText: String,
    val desa: String,
    val alamat: String
)

class KelolaanWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return KelolaanRemoteViewsFactory(applicationContext)
    }
}

private class KelolaanRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var rows: List<KelolaanWidgetRow> = emptyList()
    private val idLocale = Locale.forLanguageTag("id-ID")

    override fun onCreate() {
        // Data loaded in onDataSetChanged()
    }

    override fun onDataSetChanged() {
        rows = try {
            val prefs = context.getSharedPreferences(
                KelolaanWidgetProvider.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val loggedInPn = prefs.getString(KelolaanWidgetProvider.KEY_LOGGED_IN_PN, "").orEmpty().trim()
            if (loggedInPn.isBlank()) {
                emptyList()
            } else {
                runBlocking(Dispatchers.IO) {
                    val intra = AppDatabase.getDatabase(context)
                        .customerDao()
                        .getCustomersByMenuOnce("INTRAKOMP")
                    intra
                        .filter { KelolaanWidgetProvider.matchesLoggedInPn(it, loggedInPn) }
                        .sortedWith(
                            compareByDescending<com.example.data.model.CustomerEntity> { it.osPinjaman }
                                .thenBy { it.namaNasabah.lowercase() }
                        )
                        .map { cust ->
                            KelolaanWidgetRow(
                                nama = cust.namaNasabah.trim().ifBlank { "-" },
                                osText = formatOsCompact(cust.osPinjaman),
                                desa = cust.desa.trim().ifBlank { "-" },
                                alamat = cust.alamat.trim().ifBlank { "-" }
                            )
                        }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews? {
        if (position < 0 || position >= rows.size) return null
        val row = rows[position]
        val views = RemoteViews(context.packageName, R.layout.widget_kelolaan_row)

        val bgColor = if (position % 2 == 0) Color.WHITE else Color.rgb(248, 250, 252)
        views.setInt(R.id.widget_row_root, "setBackgroundColor", bgColor)

        views.setTextViewText(R.id.tv_widget_nama, row.nama)
        views.setTextViewText(R.id.tv_widget_os, row.osText)
        views.setTextViewText(R.id.tv_widget_desa, row.desa)
        views.setTextViewText(R.id.tv_widget_alamat, row.alamat)

        val fillInIntent = Intent().apply {
            putExtra(KelolaanWidgetProvider.EXTRA_OPEN_MENU, "KELOLAAN")
        }
        views.setOnClickFillInIntent(R.id.widget_row_root, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = false

    private fun formatOsCompact(value: Double): String {
        val absVal = abs(value)
        val sign = if (value < -0.5) "-" else ""
        return when {
            absVal >= 1_000_000_000.0 -> "${sign}${String.format(idLocale, "%.2f", absVal / 1_000_000_000.0)} M"
            absVal >= 1_000_000.0 -> "${sign}${String.format(idLocale, "%.1f", absVal / 1_000_000.0)} Jt"
            absVal >= 1_000.0 -> "${sign}${String.format(idLocale, "%.0f", absVal / 1_000.0)} Rb"
            else -> "${sign}${round(absVal).toLong()}"
        }
    }
}
