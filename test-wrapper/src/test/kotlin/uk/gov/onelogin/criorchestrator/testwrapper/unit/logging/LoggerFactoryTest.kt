package uk.gov.onelogin.criorchestrator.testwrapper.unit.logging

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlin.test.assertEquals
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import uk.gov.logging.api.v3.Logger
import uk.gov.logging.impl.v3.MultiLogger
import uk.gov.onelogin.criorchestrator.testwrapper.logging.LoggerFactory

@RunWith(AndroidJUnit4::class)
class LoggerFactoryTest {
    @Before
    fun setUp() {
        LoggerFactory.testLogger = null
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions
                    .Builder()
                    .setApplicationId("1:0123456789:android:abcdefg")
                    .build(),
            )
        }
    }

    @After
    fun resetTestLogger() {
        LoggerFactory.testLogger = null
    }

    @Test
    fun `given a test logger then it returns the test logger`() {
        val testLogger = mock<Logger>()
        LoggerFactory.testLogger = testLogger

        assertEquals(testLogger, LoggerFactory.createLogger())
    }

    @Test
    fun `given no test logger then it returns a logger that delegates to multiple loggers`() {
        assertTrue(LoggerFactory.createLogger() is MultiLogger)
    }
}
