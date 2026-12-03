package uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.unit.screen

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import java.util.stream.Stream
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertInstanceOf
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.spy
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import uk.gov.idcheck.repositories.api.vendor.BiometricToken
import uk.gov.idcheck.sdk.IdCheckSdkExitState
import uk.gov.logging.api.v3.MemorisedLogger
import uk.gov.onelogin.criorchestrator.features.config.internalapi.ConfigStore
import uk.gov.onelogin.criorchestrator.features.config.internalapi.FakeConfigStore
import uk.gov.onelogin.criorchestrator.features.config.publicapi.Config
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.R
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.activity.IdCheckSdkActivityResultContractParameters
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.analytics.IdCheckWrapperAnalytics
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.analytics.IdCheckWrapperScreenId
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.biometrictoken.BiometricTokenResult
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.biometrictoken.StubBiometricTokenReader
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.biometrictoken.createTestToken
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.config.createTestInstance
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.data.LauncherDataReader
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.idchecksdkactivestate.InMemoryIdCheckSdkActiveStateStore
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.model.ExitStateOption
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.model.LauncherData
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.model.createTestInstance
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.screen.ManualLauncher
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.screen.SyncIdCheckAction
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.screen.SyncIdCheckState
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internal.screen.SyncIdCheckViewModel
import uk.gov.onelogin.criorchestrator.features.idcheckwrapper.internalapi.DocumentVariety
import uk.gov.onelogin.criorchestrator.features.session.internalapi.domain.FakeSessionStore
import uk.gov.onelogin.criorchestrator.features.session.internalapi.domain.REDIRECT_URI
import uk.gov.onelogin.criorchestrator.features.session.internalapi.domain.Session
import uk.gov.onelogin.criorchestrator.features.session.internalapi.domain.createDesktopAppDesktopInstance
import uk.gov.onelogin.criorchestrator.features.session.internalapi.domain.createMobileAppMobileInstance
import uk.gov.onelogin.criorchestrator.features.session.internalapi.domain.createTestInstance
import uk.gov.onelogin.criorchestrator.libraries.kotlinutils.CoroutineDispatchers
import uk.gov.onelogin.criorchestrator.libraries.testing.MainDispatcherExtension

@ExtendWith(MainDispatcherExtension::class)
class SyncIdCheckViewModelTest {
    private val logger = MemorisedLogger()
    private val documentVariety = DocumentVariety.NFC_PASSPORT
    private var bypassIdCheckAsyncBackend = false
    private var enableManualLauncher = false
    private var session = Session.createTestInstance()
    private val biometricToken = BiometricToken.createTestToken()
    private var biometricTokenResult: BiometricTokenResult = BiometricTokenResult.Success(biometricToken)
    private val analytics = mock<IdCheckWrapperAnalytics>()
    private val sessionStore by lazy {
        FakeSessionStore(session)
    }
    private val configStore: ConfigStore by lazy {
        FakeConfigStore(
            initialConfig =
                Config.createTestInstance(
                    enableManualLauncher = enableManualLauncher,
                    bypassIdCheckAsyncBackend = bypassIdCheckAsyncBackend,
                ),
        )
    }
    private val idCheckSdkActiveStateStore = InMemoryIdCheckSdkActiveStateStore(logger)
    private val launcherData by lazy {
        LauncherData.createTestInstance(
            session = session.copyUpdateState { advanceAtLeastDocumentSelected() },
        )
    }
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers =
        CoroutineDispatchers.defaultUnlessTest(
            testDispatcher = testDispatcher,
        )
    private val launcherDataReader by lazy {
        spy(
            LauncherDataReader(
                sessionStore = FakeSessionStore(session = session),
                biometricTokenReader = StubBiometricTokenReader(biometricTokenResult),
                configStore = configStore,
            ),
        )
    }

    private val viewModel by lazy {
        SyncIdCheckViewModel(
            configStore = configStore,
            logger = logger,
            launcherDataReader = launcherDataReader,
            analytics = analytics,
            sessionStore = sessionStore,
            idCheckSdkActiveStateStore = idCheckSdkActiveStateStore,
            savedStateHandle =
                SavedStateHandle(
                    mapOf(SyncIdCheckViewModel.SDK_HAS_DISPLAYED to false),
                ),
            dispatchers = dispatchers,
        )
    }

    private val activityResultContractParameters =
        IdCheckSdkActivityResultContractParameters(
            stubExitState = ExitStateOption.None,
            logger = logger,
        )

    private val manualLauncher = ManualLauncher()

    private fun manualLauncherState(
        manualLauncher: ManualLauncher = this.manualLauncher,
        launcherData: LauncherData = this.launcherData,
        activityResultContractParameters: IdCheckSdkActivityResultContractParameters =
            this.activityResultContractParameters,
    ) = SyncIdCheckState.Display(
        manualLauncher = manualLauncher,
        launcherData = launcherData,
        activityResultContractParameters = activityResultContractParameters,
    )

    private fun automaticLauncherState(
        launcherData: LauncherData = this.launcherData,
        activityResultContractParameters: IdCheckSdkActivityResultContractParameters =
            this.activityResultContractParameters,
    ) = SyncIdCheckState.Display(
        manualLauncher = null,
        launcherData = launcherData,
        activityResultContractParameters = activityResultContractParameters,
    )

    companion object {
        private val mamSession =
            Session.createTestInstance(
                redirectUri = REDIRECT_URI,
            )

        @JvmStatic
        @Suppress("LongMethod")
        fun provideSdkResultActionParams(): Stream<Arguments> {
            val unhappyPaths =
                ExitStateOption.entries
                    .filter {
                        it.exitState !is IdCheckSdkExitState.HappyPath &&
                            it.exitState !is IdCheckSdkExitState.FaceScanLimitReached &&
                            it.exitState !is IdCheckSdkExitState.NoValidSessionError
                    }.mapNotNull {
                        it.exitState
                    }.stream()
                    .flatMap { sdkResult ->
                        listOf(
                            Arguments.of(
                                sdkResult,
                                Session.createDesktopAppDesktopInstance(),
                                SyncIdCheckAction.NavigateToAbortedReturnToDesktopWeb,
                            ),
                            Arguments.of(
                                sdkResult,
                                mamSession,
                                SyncIdCheckAction.NavigateToAbortedRedirectToMobileWebHolder(
                                    redirectUri = REDIRECT_URI,
                                ),
                            ),
                        ).stream()
                    }

            val limitReachedPaths =
                ExitStateOption.entries
                    .filter { it.exitState is IdCheckSdkExitState.FaceScanLimitReached }
                    .mapNotNull {
                        it.exitState
                    }.stream()
                    .flatMap { sdkResult ->
                        listOf(
                            Arguments.of(
                                sdkResult,
                                Session.createDesktopAppDesktopInstance(),
                                SyncIdCheckAction.NavigateToLimitReachedReturnToDesktopWeb,
                            ),
                            Arguments.of(
                                sdkResult,
                                mamSession,
                                SyncIdCheckAction.NavigateToLimitReachedReturnToMobileWeb(
                                    redirectUri = REDIRECT_URI,
                                ),
                            ),
                        ).stream()
                    }

            val happyPaths =
                ExitStateOption.entries
                    .filter {
                        it.exitState is IdCheckSdkExitState.HappyPath
                    }.mapNotNull {
                        it.exitState
                    }.stream()
                    .flatMap { sdkResult ->
                        listOf(
                            Arguments.of(
                                sdkResult,
                                Session.createDesktopAppDesktopInstance(),
                                SyncIdCheckAction.NavigateToReturnToDesktopWeb,
                            ),
                            Arguments.of(
                                sdkResult,
                                Session.createMobileAppMobileInstance(),
                                SyncIdCheckAction.NavigateToReturnToMobileWeb(
                                    REDIRECT_URI,
                                ),
                            ),
                        ).stream()
                    }

            val noValidSessionErrorPaths =
                ExitStateOption.entries
                    .filter {
                        it.exitState is IdCheckSdkExitState.NoValidSessionError
                    }.mapNotNull {
                        it.exitState
                    }.stream()
                    .flatMap { sdkResult ->
                        listOf(
                            Arguments.of(
                                sdkResult,
                                Session.createDesktopAppDesktopInstance(),
                                SyncIdCheckAction.NavigateToNoValidSessionError,
                            ),
                            Arguments.of(
                                sdkResult,
                                Session.createMobileAppMobileInstance(),
                                SyncIdCheckAction.NavigateToNoValidSessionError,
                            ),
                        ).stream()
                    }

            return Stream
                .of(
                    happyPaths,
                    unhappyPaths,
                    limitReachedPaths,
                    noValidSessionErrorPaths,
                ).flatMap { it }
        }
    }

    @Test
    fun `before screen is started, starts loading`() = runTest {
        viewModel.state.test {
            assertEquals(SyncIdCheckState.Loading, awaitItem())
            cancel()
        }
    }

    @Test
    fun `given manual launcher enabled, when screen is started, it loads the manual launcher`() = runTest {
        enableManualLauncher = true
        viewModel.state.test {
            skipItems(1) // Loading
            viewModel.onScreenStart(documentVariety = documentVariety)

            assertEquals(
                manualLauncherState(),
                awaitItem(),
            )
        }
    }

    @Test
    fun `given manual launcher isn't enabled, when screen is started, it loads the automatic launcher`() = runTest {
        enableManualLauncher = false
        viewModel.state.test {
            skipItems(1) // Loading
            viewModel.onScreenStart(documentVariety = documentVariety)

            assertEquals(
                automaticLauncherState(),
                awaitItem(),
            )
        }
    }

    @Test
    fun `given manual launcher is enabled, when stub exit state is selected, it updates the state`() = runTest {
        enableManualLauncher = true
        viewModel.state.test {
            skipItems(1) // Loading
            viewModel.onScreenStart(documentVariety = documentVariety)

            assertEquals(
                manualLauncherState(
                    activityResultContractParameters =
                        activityResultContractParameters.copy(
                            stubExitState = ExitStateOption.None,
                        ),
                    manualLauncher =
                        manualLauncher.copy(
                            selectedExitState = 0,
                        ),
                ),
                awaitItem(),
            )

            viewModel.onStubExitStateSelected(1)

            assertEquals(
                manualLauncherState(
                    activityResultContractParameters =
                        activityResultContractParameters.copy(
                            stubExitState = ExitStateOption.HappyPath,
                        ),
                    manualLauncher =
                        manualLauncher.copy(
                            selectedExitState = 1,
                        ),
                ),
                awaitItem(),
            )
        }
    }

    @Test
    fun `given no session in the sessionStore or saved state then it logs the error and rethrows`() {
        val exception =
            assertThrows<NullPointerException> {
                SyncIdCheckViewModel(
                    configStore = configStore,
                    logger = logger,
                    launcherDataReader = launcherDataReader,
                    analytics = analytics,
                    sessionStore = FakeSessionStore(session = null),
                    idCheckSdkActiveStateStore = idCheckSdkActiveStateStore,
                    savedStateHandle = SavedStateHandle(),
                    dispatchers = dispatchers,
                )
            }

        assertTrue(logger.contains("No session found in Session Store nor Saved State Handle"))
        assertTrue(logger.contains(exception))
    }

    @Test
    fun `given manual launcher isn't enabled, when stub exit state is selected, it throws`() = runTest {
        enableManualLauncher = false
        viewModel.state.test {
            skipItems(1) // Loading
            viewModel.onScreenStart(documentVariety = documentVariety)

            skipItems(1) // Automatic launcher

            assertThrows<IllegalArgumentException> {
                viewModel.onStubExitStateSelected(1)
            }
        }
    }

    @Test
    fun `when sdk launch request is received, it emits the launch action and sets ID Check SDK state to active`() =
        runTest {
            viewModel.actions.test {
                viewModel.onScreenStart(documentVariety = documentVariety)
                viewModel.onIdCheckSdkLaunchRequest(launcherData)

                assertEquals(
                    SyncIdCheckAction.LaunchIdCheckSdk(
                        launcherData = launcherData,
                        logger = logger,
                    ),
                    awaitItem(),
                )
                assertTrue(idCheckSdkActiveStateStore.read().value)
            }
        }

    @ParameterizedTest(name = "{index} sdk result {0} with session {1} results in {2}")
    @MethodSource("provideSdkResultActionParams")
    fun `when sdk result is received, it emits the navigation action and sets ID Check SDK state to inactive`(
        stubExitState: IdCheckSdkExitState,
        session: Session,
        expectedNavigationAction: SyncIdCheckAction,
    ) = runTest {
        this@SyncIdCheckViewModelTest.session = session
        viewModel.actions.test {
            viewModel.onScreenStart(documentVariety = documentVariety)
            viewModel.onIdCheckSdkResult(stubExitState)

            assertEquals(
                expectedNavigationAction,
                awaitItem(),
            )
            assertFalse(idCheckSdkActiveStateStore.read().value)
        }
    }

    @Test
    fun `when screen is started, it sends analytics`() {
        viewModel.onScreenStart(documentVariety = documentVariety)

        verify(analytics)
            .trackScreen(
                id = IdCheckWrapperScreenId.SyncIdCheckScreen,
                title = R.string.loading,
            )
    }

    @Test
    fun `when get biometric token fails with unrecoverable error, it navigates to unrecoverable error`() = runTest {
        biometricTokenResult =
            BiometricTokenResult.Error(
                Exception("Error"),
            )

        viewModel.actions.test {
            viewModel.onScreenStart(documentVariety = documentVariety)

            assertEquals(SyncIdCheckAction.NavigateToUnrecoverableError, awaitItem())
        }
    }

    @Test
    fun `when get biometric token fails with 401 status, it navigates to no valid session error`() = runTest {
        biometricTokenResult =
            BiometricTokenResult.Error(
                Exception("Error"),
                statusCode = STATUS_UNAUTHORIZED,
            )

        viewModel.actions.test {
            viewModel.onScreenStart(documentVariety = documentVariety)

            assertEquals(SyncIdCheckAction.NavigateToNoValidSessionError, awaitItem())
        }
    }

    @Test
    fun `when get biometric token fails with unrecoverable error, it navigates to recoverable error`() = runTest {
        biometricTokenResult = BiometricTokenResult.Offline

        viewModel.actions.test {
            viewModel.onScreenStart(documentVariety = documentVariety)

            assertEquals(SyncIdCheckAction.NavigateToRecoverableError, awaitItem())
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `test that launcher is not triggered twice`() = runTest {
        viewModel.actions.test {
            viewModel.onIdCheckSdkLaunchRequest(launcherData)

            assertEquals(
                SyncIdCheckAction.LaunchIdCheckSdk(launcherData, logger),
                awaitItem(),
            )

            viewModel.onIdCheckSdkLaunchRequest(launcherData)

            ensureAllEventsConsumed() // No more launch actions
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `sdk launcher is not triggered when screen start executed again`() = runTest {
        viewModel.actions
            .test {
                viewModel.onScreenStart(documentVariety = documentVariety)

                viewModel.onIdCheckSdkLaunchRequest(launcherData)
                assertInstanceOf<SyncIdCheckAction.LaunchIdCheckSdk>(
                    awaitItem(),
                )

                viewModel.onScreenStart(documentVariety = documentVariety)

                ensureAllEventsConsumed() // No more launch actions
                verify(launcherDataReader, times(1)).read(any())
            }
    }

    @Test
    fun `given id check backend bypass is enabled, when screen is started, it displays the stub bio token screen`() =
        runTest {
            bypassIdCheckAsyncBackend = true
            viewModel.state.test {
                skipItems(1) // Loading
                viewModel.onScreenStart(documentVariety = documentVariety)

                // Skip loading
                testDispatcher.scheduler.advanceTimeBy(3.seconds)

                assertEquals(
                    SyncIdCheckState.DisplayStubBiometricToken,
                    awaitItem(),
                )
            }
        }
}

private const val STATUS_UNAUTHORIZED = 401
