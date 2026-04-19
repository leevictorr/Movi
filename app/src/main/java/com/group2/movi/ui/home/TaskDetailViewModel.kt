package com.group2.movi.ui.home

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

data class TaskDetailUiState(
    val task: Task? = null,
    val loading: Boolean = true,
    val accepting: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val taskRepo: TaskRepository,
    private val userRepo: UserRepository
) : ViewModel() {

    private val taskId: String = checkNotNull(savedState.get<String>("taskId"))

    private val _state = MutableStateFlow(TaskDetailUiState(loading = true))
    val state: StateFlow<TaskDetailUiState> = _state.asStateFlow()

    val currentUid: String? get() = userRepo.currentUid
    val isRequester: Boolean get() = _state.value.task?.requesterId == currentUid

    init {
        viewModelScope.launch {
            taskRepo.observeTask(taskId).collect { t ->
                _state.value = _state.value.copy(task = t, loading = false)
            }
        }
    }

    fun accept(onAccepted: () -> Unit) {
        val uid = currentUid ?: return
        _state.value = _state.value.copy(accepting = true)
        viewModelScope.launch {
            val me = userRepo.getUser(uid)
            val res = taskRepo.acceptTask(taskId, uid, me?.displayName ?: "User")
            _state.value = _state.value.copy(
                accepting = false,
                error = res.exceptionOrNull()?.message
            )
            if (res.isSuccess) onAccepted()
        }
    }
}
