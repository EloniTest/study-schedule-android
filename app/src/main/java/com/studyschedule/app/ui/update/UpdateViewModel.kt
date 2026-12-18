package com.studyschedule.app.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyschedule.app.data.repository.UpdateRepository
import com.studyschedule.app.domain.model.AvailableUpdate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UpdateUiState(
    val update: AvailableUpdate? = null,
)

class UpdateViewModel(
    private val updateRepository: UpdateRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()
    private var shownThisLaunch = false

    init {
        viewModelScope.launch {
            updateRepository.pendingUpdate.collect { update ->
                if (update != null && !shownThisLaunch) {
                    shownThisLaunch = true
                    _state.value = UpdateUiState(update = update)
                }
            }
        }
        viewModelScope.launch {
            runCatching { updateRepository.checkIfDue() }
        }
    }

    fun dismiss() {
        _state.value = UpdateUiState()
    }
}
