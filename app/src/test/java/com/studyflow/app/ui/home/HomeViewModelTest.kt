package com.studyflow.app.ui.home

import com.studyflow.app.domain.model.AppInfo
import com.studyflow.app.domain.repository.AppInfoRepository
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val info = AppInfo(versionName = "1.2.3", versionCode = 42L, isDebugBuild = true)

    @Before
    fun setUp() {
        kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        kotlinx.coroutines.Dispatchers.resetMain()
    }

    @Test
    fun startsInLoadingStateBeforeRepositoryEmits() = runTest {
        val source = MutableSharedFlow<AppInfo>()
        val viewModel = HomeViewModel(FakeAppInfoRepository { source })
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        assertEquals(HomeUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun showsReadyStateWhenRepositoryEmitsAppInfo() = runTest {
        val source = MutableSharedFlow<AppInfo>()
        val viewModel = HomeViewModel(FakeAppInfoRepository { source })
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        source.emit(info)

        assertEquals(HomeUiState.Ready(info), viewModel.uiState.value)
    }

    @Test
    fun showsFailedStateWhenRepositoryThrows() = runTest {
        val viewModel = HomeViewModel(FakeAppInfoRepository { flow { throw IOException("boom") } })
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        assertEquals(HomeUiState.Failed, viewModel.uiState.value)
    }

    @Test
    fun retryEventLoadsAgainAndRecoversFromFailure() = runTest {
        var calls = 0
        val repository = FakeAppInfoRepository {
            flow {
                if (calls++ == 0) throw IOException("first attempt fails")
                emit(info)
            }
        }
        val viewModel = HomeViewModel(repository)
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        assertEquals(HomeUiState.Failed, viewModel.uiState.value)

        viewModel.onEvent(HomeEvent.RetryClicked)

        assertEquals(HomeUiState.Ready(info), viewModel.uiState.value)
        assertEquals(2, calls)
    }

    private class FakeAppInfoRepository(
        private val source: () -> Flow<AppInfo>,
    ) : AppInfoRepository {
        override fun observeAppInfo(): Flow<AppInfo> = source()
    }
}
