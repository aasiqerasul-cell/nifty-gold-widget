package com.niftygold.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import java.util.Locale

class NiftyGoldWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MarketUpdateWorker.schedulePeriodic(context)
        MarketUpdateWorker.refreshNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        MarketUpdateWorker.schedulePeriodic(context)
        val cached = MarketFetcher.loadCache(context)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildRemoteViews(context, cached))
        }
        MarketUpdateWorker.refreshNow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            MarketUpdateWorker.refreshNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.niftygold.widget.ACTION_REFRESH"

        fun updateAllWidgets(context: Context, snapshot: MarketSnapshot) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NiftyGoldWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context, snapshot)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildRemoteViews(context: Context, s: MarketSnapshot): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_nifty_gold)

            val status = when {
                s.fromCache -> "CACHED · ${if (s.marketOpen) "NSE OPEN" else "NSE CLOSED"}"
                s.marketOpen -> "● NSE OPEN"
                else -> "NSE CLOSED"
            }
            views.setTextViewText(R.id.tv_market_status, status)
            views.setTextColor(
                R.id.tv_market_status,
                Color.parseColor(if (s.marketOpen && !s.fromCache) "#34D399" else "#9AA8BA")
            )
            views.setTextViewText(R.id.tv_updated_at, s.updatedAtIst)

            // Nifty 50
            views.setTextViewText(R.id.tv_nifty_price, MarketFetcher.formatInr(s.niftyPrice, 2))
            val nSign = if (s.niftyChange >= 0) "+" else ""
            val nArrow = if (s.niftyChange >= 0) "▲" else "▼"
            views.setTextViewText(
                R.id.tv_nifty_change,
                String.format(Locale.US, "%s %s%.2f (%s%.2f%%)", nArrow, nSign, s.niftyChange, nSign, s.niftyChangePct)
            )
            views.setTextColor(
                R.id.tv_nifty_change,
                Color.parseColor(if (s.niftyChange >= 0) "#34D399" else "#F87171")
            )

            // Gold 24K / 10g
            views.setTextViewText(R.id.tv_gold_price, "₹${MarketFetcher.formatInr(s.goldInr10g, 0)}")
            val gSign = if (s.goldChangePct >= 0) "+" else ""
            val gArrow = if (s.goldChangePct >= 0) "▲" else "▼"
            views.setTextViewText(
                R.id.tv_gold_change,
                String.format(Locale.US, "%s %s%.2f%% (spot)", gArrow, gSign, s.goldChangePct)
            )
            views.setTextColor(
                R.id.tv_gold_change,
                Color.parseColor(if (s.goldChangePct >= 0) "#34D399" else "#F87171")
            )

            // Tap refresh icon to force an immediate background refresh
            val refreshIntent = Intent(context, NiftyGoldWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                0,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh, refreshPending)

            // Tap card to open MainActivity status screen
            val appIntent = Intent(context, MainActivity::class.java)
            val appPending = PendingIntent.getActivity(
                context,
                1,
                appIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, appPending)

            return views
        }
    }
}
