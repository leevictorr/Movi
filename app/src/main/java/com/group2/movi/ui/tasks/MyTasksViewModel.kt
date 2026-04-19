package com.group2.movi.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.group2.movi.data.repository.TaskRepository
import com.group2.movi.data.repository.UserRepository
import com.group2.movi.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MyTasksUiState(
    val asRequester: List<Task> = emptyList(),
    val asCarrier: List<Task> = emptyList(),
    val loading: Boolean = true
)

@HiltViewModel
class MyTasksViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val userRepo: UserRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MyTasksUiState(loading = true))
    val state: StateFlow<MyTasksUiState> = _state.asStateFlow()

    init {
        val uid = userRepo.currentUid
        if (uid != null) {
            viewModelScope.launch {
                taskRepo.observeTasksAsRequester(uid).collect { list ->
                    _state.value = _state.value.copy(asRequester = list, loading = false)
                }
            }
            viewModelScope.launch {
                taskRepo.observeTasksAsCarrier(uid).collect { list ->
                    _state.value = _state.value.copy(asCarrier = list, loading = false)
                }
            }
        } else {
            _state.value = MyTasksUiState(loading = false)
        }
    }
}
