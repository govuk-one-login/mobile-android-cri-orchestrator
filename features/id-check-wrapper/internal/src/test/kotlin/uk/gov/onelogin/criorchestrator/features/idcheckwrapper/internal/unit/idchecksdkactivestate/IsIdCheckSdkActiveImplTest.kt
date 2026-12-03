package uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.unit.idchecksdkactivestate

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uk.gov.logging.api.v3.MemorisedLogger
import uk.gov.logging.testdouble.SystemLogger
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.idchecksdkactivestate.InMemoryIdCheckSdkActiveStateStore
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.idchecksdkactivestate.IsIdCheckSdkActiveImpl

class IsIdCheckSdkActiveImplTest {
    private val logger = MemorisedLogger()
    private val idCheckSdkActiveStateStore = InMemoryIdCheckSdkActiveStateStore(logger)
    private val isIdCheckSdkActiveImpl = IsIdCheckSdkActiveImpl(idCheckSdkActiveStateStore)

    @Test
    fun `given ID Check SDK is inactive, then isIdCheckSdkActiveImpl returns false`() {
        idCheckSdkActiveStateStore.setInactive()
        assertFalse(isIdCheckSdkActiveImpl())
    }

    @Test
    fun `given ID Check SDK is active, then isIdCheckSdkActiveImpl returns true`() {
        idCheckSdkActiveStateStore.setActive()
        assertTrue(isIdCheckSdkActiveImpl())
    }
}
