package uk.gov.onelogin.criorchestrator.testwrapper.logging

import com.google.firebase.crashlytics.FirebaseCrashlytics
import org.jetbrains.annotations.VisibleForTesting
import uk.gov.logging.api.v3.Logger
import uk.gov.logging.impl.v3.CrashlyticsLogger
import uk.gov.logging.impl.v3.LogcatLogger
import uk.gov.logging.impl.v3.MultiLogger

object LoggerFactory {
    @VisibleForTesting
    internal var testLogger: Logger? = null

    fun createLogger(): Logger = testLogger ?: MultiLogger(
        LogcatLogger(),
        CrashlyticsLogger(FirebaseCrashlytics.getInstance()),
    )
}
