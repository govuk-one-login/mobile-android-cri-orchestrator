package uk.gov.onelogin.criorchestrator.testwrapper.logging

import android.content.Context
import com.google.firebase.analytics.FirebaseAnalytics
import org.jetbrains.annotations.VisibleForTesting
import uk.gov.logging.api.analytics.logging.v3.AnalyticsLogger
import uk.gov.logging.impl.analytics.v3.FirebaseAnalyticsLogger
import uk.gov.logging.impl.v3.LogcatLogger

object AnalyticsLoggerFactory {

    @VisibleForTesting
    internal var testAnalyticsLogger: AnalyticsLogger? = null

    fun createAnalyticsLogger(context: Context): AnalyticsLogger = testAnalyticsLogger ?: FirebaseAnalyticsLogger(
        analytics = FirebaseAnalytics.getInstance(context),
        logcatLogger = LogcatLogger(),
    )
}
