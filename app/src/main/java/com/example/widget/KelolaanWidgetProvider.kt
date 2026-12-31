package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.CustomerEntity
import com.example.data.util.DateTenorUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class KelolaanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds, triggerDataReload = true)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, KelolaanWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isNotEmpty()) {
                updateWidgets(context, appWidgetManager, appWidgetIds, triggerDataReload = true)
            }
        }
    }

    private fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        triggerDataReload: Boolean
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loggedInPn = prefs.getString(KEY_LOGGED_IN_PN, "").orEmpty().trim()
        val rawDate = prefs.getString(KEY_PERIOD_DAILY, "").orEmpty()
            .ifBlank { prefs.getString(KEY_PERIOD_AKHIR, "").orEmpty() }
        val dateText = formatDateDmy(rawDate)

        // Immediately paint widgets with cached count so launchers render fast
        val cachedCount = prefs.getInt(KEY_WIDGET_CACHED_COUNT, 0)
        appWidgetIds.forEach { widgetId ->
            val views = buildBaseRemoteViews(
                context = context,
                widgetId = widgetId,
                count = cachedCount,
                dateText = dateText,
                loggedInPn = loggedInPn
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
        if (triggerDataReload && appWidgetIds.isNotEmpty()) {
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_kelolaan_list)
        }

        // Refresh header debtor count asynchronously from Room
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val count = if (loggedInPn.isBlank()) {
                    0
                } else {
                    val intra = AppDatabase.getDatabase(context).customerDao()
                        .getCustomersByMenuOnce("INTRAKOMP")
                    intra.count { matchesLoggedInPn(it, loggedInPn) }
                }
                prefs.edit().putInt(KEY_WIDGET_CACHED_COUNT, count).apply()
                appWidgetIds.forEach { widgetId ->
                    val views = buildBaseRemoteViews(
                        context = context,
                        widgetId = widgetId,
                        count = count,
                        dateText = dateText,
                        loggedInPn = loggedInPn
                    )
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
                // Keep cached count if database read fails temporarily
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildBaseRemoteViews(
        context: Context,
        widgetId: Int,
        count: Int,
        dateText: String,
        loggedInPn: String
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_kelolaan)

        views.setTextViewText(R.id.tv_widget_count_badge, "$count Deb")
        views.setTextViewText(
            R.id.tv_widget_date,
            if (loggedInPn.isBlank()) "Belum login PN" else dateText
        )
        views.setTextViewText(
            R.id.widget_kelolaan_empty,
            if (loggedInPn.isBlank()) {
                "Silakan login PN di aplikasi\nuntuk menampilkan data Kelolaan."
            } else {
                "Belum ada data Kelolaan.\nKetuk untuk membuka aplikasi."
            }
        )

        // Attach RemoteViewsService adapter for scrollable Kelolaan table
        val serviceIntent = Intent(context, KelolaanWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        @Suppress("DEPRECATION")
        views.setRemoteAdapter(R.id.widget_kelolaan_list, serviceIntent)
        views.setEmptyView(R.id.widget_kelolaan_list, R.id.widget_kelolaan_empty)

        // Header & empty view click -> open Kelolaan screen in app
        val openKelolaanIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_MENU, "KELOLAAN")
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            100 + widgetId,
            openKelolaanIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_header_title_area, openPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_kelolaan_empty, openPendingIntent)

        // Refresh icon click -> reload widget data from Room
        val refreshIntent = Intent(context, KelolaanWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            200 + widgetId,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_widget_refresh, refreshPendingIntent)

        // Row click template -> must be MUTABLE on API 31+ so fillInIntent extras pass through
        val rowTemplateIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_MENU, "KELOLAAN")
        }
        val templateFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val rowTemplatePendingIntent = PendingIntent.getActivity(
            context,
            300 + widgetId,
            rowTemplateIntent,
            templateFlags
        )
        views.setPendingIntentTemplate(R.id.widget_kelolaan_list, rowTemplatePendingIntent)

        return views
    }

    companion object {
        const val ACTION_REFRESH = "com.example.widget.ACTION_KELOLAAN_WIDGET_REFRESH"
        const val EXTRA_OPEN_MENU = "open_menu"
        const val PREFS_NAME = "app_settings"
        const val KEY_LOGGED_IN_PN = "logged_in_pn"
        const val KEY_PERIOD_DAILY = "period_date_daily"
        const val KEY_PERIOD_AKHIR = "period_date_akhir_bulan"
        private const val KEY_WIDGET_CACHED_COUNT = "kelolaan_widget_cached_count"

        fun notifyDataChanged(context: Context) {
            try {
                val appContext = context.applicationContext
                val appWidgetManager = AppWidgetManager.getInstance(appContext)
                val componentName = ComponentName(appContext, KelolaanWidgetProvider::class.java)
                val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
                if (appWidgetIds.isNotEmpty()) {
                    val intent = Intent(appContext, KelolaanWidgetProvider::class.java).apply {
                        action = ACTION_REFRESH
                    }
                    appContext.sendBroadcast(intent)
                }
            } catch (_: Exception) {
                // Ignore if launcher widget manager is unavailable
            }
        }

        fun matchesLoggedInPn(cust: CustomerEntity, pn: String): Boolean {
            if (pn.isBlank()) return false
            val rawPn = pn.trim()
            val targetDigits = Regex("""\d{4,9}""").find(rawPn)?.value ?: ""
            val custPn = cust.pnMantri.trim()
            val custDigits = custPn.filter { it.isDigit() }
            val matchPn = when {
                custPn.isBlank() && targetDigits.isBlank() -> false
                custPn.equals(rawPn, ignoreCase = true) -> true
                targetDigits.isNotBlank() && (
                    custPn == targetDigits ||
                        custDigits == targetDigits ||
                        custDigits.trimStart('0') == targetDigits.trimStart('0') ||
                        (targetDigits.length >= 5 && custDigits.endsWith(targetDigits)) ||
                        (custDigits.length >= 5 && targetDigits.endsWith(custDigits))
                    ) -> true
                else -> false
            }
            val matchName = cust.namaMantri.isNotBlank() && (
                cust.namaMantri.contains(rawPn, ignoreCase = true) ||
                    (rawPn.contains(" - ") && cust.namaMantri.contains(rawPn.substringAfter(" - ").trim(), ignoreCase = true))
                )
            return matchPn || matchName
        }

        private fun formatDateDmy(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            val parsed = DateTenorUtils.parseYearMonthDay(trimmed)
            return if (parsed != null) {
                val (year, month, day) = parsed
                "${day.toString().padStart(2, '0')}/${month.toString().padStart(2, '0')}/$year"
            } else {
                trimmed
            }
        }
    }
}
