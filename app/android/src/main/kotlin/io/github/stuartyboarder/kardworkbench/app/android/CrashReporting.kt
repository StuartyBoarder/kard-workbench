package io.github.stuartyboarder.kardworkbench.app.android

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

/** Opt-in crash reporting, with usage data for breadcrumbs. Does nothing in builds without a Firebase config. */
internal object CrashReporting {
    private const val PREFS = "crash_reporting"
    private const val KEY_ENABLED = "enabled"

    fun isAvailable(context: Context): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    /** True until the user has made a choice, here or in Settings. */
    fun shouldAsk(context: Context): Boolean = isAvailable(context) && !prefs(context).contains(KEY_ENABLED)

    fun init(context: Context) {
        if (!isAvailable(context)) return
        // Crashes from before the user opted in must never be sent.
        if (!isEnabled(context)) FirebaseCrashlytics.getInstance().deleteUnsentReports()
    }

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        if (!isAvailable(context)) return
        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.deleteUnsentReports()
        crashlytics.isCrashlyticsCollectionEnabled = enabled
        val analytics = FirebaseAnalytics.getInstance(context)
        analytics.setAnalyticsCollectionEnabled(enabled)
        if (!enabled) analytics.resetAnalyticsData()
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
