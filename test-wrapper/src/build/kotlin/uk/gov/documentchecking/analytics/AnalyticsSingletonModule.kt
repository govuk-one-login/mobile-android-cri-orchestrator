package uk.gov.documentchecking.analytics

import dagger.Module
import dagger.Provides
import android.content.Context
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import uk.gov.logging.api.analytics.logging.AnalyticsLogger
import uk.gov.logging.api.analytics.logging.MemorisedAnalyticsLogger
import uk.gov.logging.testdouble.analytics.ToastingAnalyticsLogger
import uk.gov.logging.api.analytics.logging.v3.AnalyticsLogger as AnalyticsLoggerV3
import uk.gov.logging.analytics.ToastingAnalyticsLogger as ToastingAnalyticsLoggerV3

@InstallIn(SingletonComponent::class)
@Module
object AnalyticsSingletonModule {
    @Provides
    @Singleton
    fun providesAnalyticsLogger(analyticsLogger: ToastingAnalyticsLogger): AnalyticsLogger =
        MemorisedAnalyticsLogger(analyticsLogger)

    @Provides
    @Singleton
    fun providesAnalyticsLoggerV3(@ApplicationContext context: Context): AnalyticsLoggerV3 =
        ToastingAnalyticsLoggerV3(context)
}
