package uk.gov.onelogin.criorchestrator.testwrapper.unit.logging

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.jupiter.api.assertInstanceOf
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import uk.gov.logging.api.analytics.logging.v3.AnalyticsLogger
import uk.gov.logging.impl.analytics.v3.FirebaseAnalyticsLogger
import uk.gov.onelogin.criorchestrator.testwrapper.logging.AnalyticsLoggerFactory

@RunWith(AndroidJUnit4::class)
class AnalyticsLoggerFactoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    @After
    fun resetTestAnalyticsLogger() {
        AnalyticsLoggerFactory.testAnalyticsLogger = null
    }

    @Test
    fun `given no test analytics logger then it returns a Firebase analytics logger`() {
        assertInstanceOf<FirebaseAnalyticsLogger>(AnalyticsLoggerFactory.createAnalyticsLogger(context))
    }

    @Test
    fun `given a test analytics logger then it returns the test analytics logger`() {
        val testAnalyticsLogger = mock<AnalyticsLogger>()
        AnalyticsLoggerFactory.testAnalyticsLogger = testAnalyticsLogger

        assertEquals(testAnalyticsLogger, AnalyticsLoggerFactory.createAnalyticsLogger(context))
    }
}
