package cn.yzdoit.vortex.mock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MockLocationState(
    val isRunning: Boolean = false,
    val activeCoordinate: GeoCoordinate? = null,
    val activeProviders: List<String> = emptyList(),
    val injectedCount: Long = 0L,
    val lastInjectedAtMillis: Long? = null,
    val errorMessage: String? = null
)

object MockLocationRepository {
    private val _state = MutableStateFlow(MockLocationState())
    val state: StateFlow<MockLocationState> = _state.asStateFlow()

    fun markRunning(
        coordinate: GeoCoordinate,
        providers: List<String>,
        injectedCount: Long,
        timestampMillis: Long
    ) {
        _state.update {
            MockLocationState(
                isRunning = true,
                activeCoordinate = coordinate,
                activeProviders = providers,
                injectedCount = injectedCount,
                lastInjectedAtMillis = timestampMillis,
                errorMessage = null
            )
        }
    }

    fun markStopped(errorMessage: String? = null) {
        _state.update {
            MockLocationState(
                isRunning = false,
                activeCoordinate = null,
                activeProviders = emptyList(),
                injectedCount = it.injectedCount,
                lastInjectedAtMillis = it.lastInjectedAtMillis,
                errorMessage = errorMessage
            )
        }
    }

    fun setError(message: String) {
        _state.update { it.copy(errorMessage = message) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }
}
