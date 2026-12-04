package uk.gov.documentchecking.analytics

import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import uk.gov.logging.api.analytics.logging.v3.AnalyticsLogger
import uk.gov.logging.impl.analytics.v3.FirebaseAnalyticsLogger
import uk.gov.logging.impl.v3.LogcatLogger

@InstallIn(SingletonComponent::class)
@Module
object AnalyticsSingletonModule {
    @Provides
    @Singleton
    fun providesAnalyticsLogger(analytics: FirebaseAnalytics): AnalyticsLogger = FirebaseAnalyticsLogger(
        analytics = analytics,
        logcatLogger = LogcatLogger(),
    )
}

@InstallIn(SingletonComponent::class)
@Module
class FirebaseSingletonModule {
    @Provides
    @Singleton
    fun providesFirebaseAnalytics(): FirebaseAnalytics = Firebase.analytics
}
