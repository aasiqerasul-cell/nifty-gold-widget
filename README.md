# Nifty 50 & Gold — Android Home Screen Widget

Auto-refreshing native Android home screen widget (Kotlin + `AppWidgetProvider` + `WorkManager`).
Updates **every 15 minutes** automatically in the background (Android's minimum periodic interval) and supports instant **tap-to-refresh (`↻`)** without opening any app!

## Build & Install (Android Studio)
1. Open the `nifty-gold-widget/` folder in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. Connect your Android phone (USB Debugging ON) or choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Install `app-debug.apk` on your phone.
5. On your phone home screen: **Long-press → Widgets → Nifty 50 & Gold** → drag to home screen.
6. Set Battery usage for the app to **Unrestricted** so Android doesn't pause 15-min background refreshes.

## Notes
- **NIFTY 50** fetches `^NSEI` from Yahoo Finance chart JSON.
- **Gold 24K / 10g (INR)** converts international gold (`GC=F` USD/oz) using live `INR=X` (`(gold / 31.1034768) * 10 * usdinr`). To approximate Indian import duty + 3% GST retail markup, change `INDIA_PREMIUM_FACTOR` in `MarketFetcher.kt`.
- Caches last fetched values in `SharedPreferences` so the widget never goes blank offline.
