package uk.gov.documentchecking.logging

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import uk.gov.logging.api.v3.Logger
import uk.gov.logging.api.v3.MemorisedLogger

@InstallIn(SingletonComponent::class)
@Module
class LoggerModule {
    @Provides
    @Singleton
    fun providesLogger(): Logger = MemorisedLogger()
}
