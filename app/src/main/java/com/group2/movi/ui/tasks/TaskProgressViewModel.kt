package com.group2.movi.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.group2.movi.data.repository.TaskRepository
import com.group2.movi.data.repository.UserRepository
import com.group2.movi.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProgressUiState(
    val task: Task? = null,
    val loading: Boolean = true,
    val acting: Boolean = false
)

@HiltViewModel
class TaskProgressViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val taskRepo: TaskRepository,
    private val userRepo: UserRepository
) : ViewModel() {

    private val taskId: String = checkNotNull(savedState.get<String>("taskId"))
    private val _state = MutableStateFlow(ProgressUiState(loading = true))
    val state: StateFlow<ProgressUiState> = _state.asStateFlow()

    val currentUid: String? get() = userRepo.currentUid

    init {
        viewModelScope.launch {
            taskRepo.observeTask(taskId).collect { t ->
                _state.value = _state.value.copy(task = t, loading = false)
            }
        }
    }

    fun markPickedUp() = run("pickup") { taskRepo.markPickedUp(taskId) }
    fun markDelivered() = run("delivered") { taskRepo.markDelivered(taskId) }
    fun cancelTask() = run("cancel") { taskRepo.cancelTask(taskId) }

    private fun run(label: String, block: suspend () -> Result<Unit>) {
        _state.value = _state.value.copy(acting = true)
        viewModelScope.launch {
            block()
            _state.value = _state.value.copy(acting = false)
        }
    }
}
