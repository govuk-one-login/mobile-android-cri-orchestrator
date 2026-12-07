package uk.gov.documentchecking.analytics

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import uk.gov.logging.analytics.ToastingAnalyticsLogger
import uk.gov.logging.api.analytics.logging.v3.AnalyticsLogger

@InstallIn(SingletonComponent::class)
@Module
object AnalyticsSingletonModule {
    @Provides
    @Singleton
    fun providesAnalyticsLogger(@ApplicationContext context: Context): AnalyticsLogger =
        ToastingAnalyticsLogger(context)
}
