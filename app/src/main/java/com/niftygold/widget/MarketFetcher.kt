package com.niftygold.widget

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class MarketSnapshot(
    val niftyPrice: Double,
    val niftyChange: Double,
    val niftyChangePct: Double,
    val goldInr10g: Double,
    val goldChangePct: Double,
    val updatedAtIst: String,
    val marketOpen: Boolean,
    val fromCache: Boolean = false
)

object MarketFetcher {
    private const val PREFS = "nifty_gold_prefs"
    private const val GRAMS_PER_TROY_OZ = 31.1034768

    /**
     * Adjust this multiplier if you want to approximate Indian import duty + 3% GST
     * on top of international spot parity (e.g. 1.09 for ~9% duty+GST markup).
     * Keep at 1.0 for pure international spot USD->INR parity.
     */
    private const val INDIA_PREMIUM_FACTOR = 1.0

    private data class Quote(val price: Double, val prevClose: Double) {
        val diff: Double get() = price - prevClose
        val pct: Double get() = if (prevClose != 0.0) (diff / prevClose) * 100.0 else 0.0
    }

    fun fetchAndCache(context: Context): MarketSnapshot {
        return try {
            val nifty = fetchYahooQuote("%5ENSEI")
            val goldUsd = fetchYahooQuote("GC=F")
            val usdInr = fetchYahooQuote("INR=X")

            val goldNow10g = (goldUsd.price / GRAMS_PER_TROY_OZ) * 10.0 * usdInr.price * INDIA_PREMIUM_FACTOR
            val goldPrev10g = (goldUsd.prevClose / GRAMS_PER_TROY_OZ) * 10.0 * usdInr.prevClose * INDIA_PREMIUM_FACTOR
            val goldPct = if (goldPrev10g != 0.0) ((goldNow10g - goldPrev10g) / goldPrev10g) * 100.0 else 0.0

            val snapshot = MarketSnapshot(
                niftyPrice = nifty.price,
                niftyChange = nifty.diff,
                niftyChangePct = nifty.pct,
                goldInr10g = goldNow10g,
                goldChangePct = goldPct,
                updatedAtIst = currentIstTime(),
                marketOpen = isNseOpenNow(),
                fromCache = false
            )
            saveCache(context, snapshot)
            snapshot
        } catch (_: Exception) {
            loadCache(context)
        }
    }

    private fun fetchYahooQuote(symbol: String): Quote {
        val url = URL("https://query1.finance.yahoo.com/v8/finance/chart/$symbol?interval=1d&range=2d")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val meta = json.getJSONObject("chart")
                .getJSONArray("result")
                .getJSONObject(0)
                .getJSONObject("meta")
            val price = meta.getDouble("regularMarketPrice")
            val prevClose = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", price))
            return Quote(price, prevClose)
        } finally {
            conn.disconnect()
        }
    }

    private fun saveCache(context: Context, s: MarketSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("niftyPrice", s.niftyPrice.toString())
            .putString("niftyChange", s.niftyChange.toString())
            .putString("niftyChangePct", s.niftyChangePct.toString())
            .putString("goldInr10g", s.goldInr10g.toString())
            .putString("goldChangePct", s.goldChangePct.toString())
            .putString("updatedAtIst", s.updatedAtIst)
            .apply()
    }

    fun loadCache(context: Context): MarketSnapshot {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return MarketSnapshot(
            niftyPrice = sp.getString("niftyPrice", null)?.toDoubleOrNull() ?: 25390.65,
            niftyChange = sp.getString("niftyChange", null)?.toDoubleOrNull() ?: 110.25,
            niftyChangePct = sp.getString("niftyChangePct", null)?.toDoubleOrNull() ?: 0.44,
            goldInr10g = sp.getString("goldInr10g", null)?.toDoubleOrNull() ?: 125940.0,
            goldChangePct = sp.getString("goldChangePct", null)?.toDoubleOrNull() ?: -0.01,
            updatedAtIst = sp.getString("updatedAtIst", null) ?: "Cached",
            marketOpen = isNseOpenNow(),
            fromCache = true
        )
    }

    fun formatInr(amount: Double, decimals: Int = 0): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
        nf.minimumFractionDigits = decimals
        nf.maximumFractionDigits = decimals
        return nf.format(amount)
    }

    private fun currentIstTime(): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return "${sdf.format(Date())} IST"
    }

    private fun isNseOpenNow(): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        val day = cal.get(Calendar.DAY_OF_WEEK)
        if (day == Calendar.SATURDAY || day == Calendar.SUNDAY) return false
        val mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return mins in 555..930 // 09:15 to 15:30 IST
    }
}
