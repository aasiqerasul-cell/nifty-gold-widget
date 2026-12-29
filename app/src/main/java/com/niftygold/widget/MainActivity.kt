package com.niftygold.widget

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MarketUpdateWorker.schedulePeriodic(this)

        val statusView = TextView(this).apply {
            text = "Home screen par long-press karke 'Nifty 50 & Gold' widget add karo.\nHar 15 min mein background mein auto-refresh hoga."
            setTextColor(Color.parseColor("#E5E7EB"))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(40, 24, 40, 32)
        }

        val refreshBtn = Button(this).apply {
            text = "Refresh Widget Now"
            setOnClickListener {
                text = "Updating..."
                isEnabled = false
                lifecycleScope.launch {
                    val snap = withContext(Dispatchers.IO) {
                        MarketFetcher.fetchAndCache(this@MainActivity)
                    }
                    NiftyGoldWidgetProvider.updateAllWidgets(this@MainActivity, snap)
                    statusView.text =
                        "Updated: ${snap.updatedAtIst}\n" +
                        "NIFTY 50: ${MarketFetcher.formatInr(snap.niftyPrice, 2)}\n" +
                        "Gold 24K/10g (spot): ₹${MarketFetcher.formatInr(snap.goldInr10g, 0)}"
                    text = "Refresh Widget Now"
                    isEnabled = true
                }
            }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B111C"))
            setPadding(48, 48, 48, 48)
            addView(TextView(this@MainActivity).apply {
                text = "Nifty 50 & Gold Widget"
                setTextColor(Color.WHITE)
                textSize = 22f
                gravity = Gravity.CENTER
            })
            addView(statusView)
            addView(refreshBtn)
        }

        setContentView(root)
    }
}
