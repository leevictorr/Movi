package com.group2.movi.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.group2.movi.data.repository.ChatRepository
import com.group2.movi.data.repository.UserRepository
import com.group2.movi.domain.model.Message
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val chatRepo: ChatRepository,
    private val userRepo: UserRepository
) : ViewModel() {

    private val taskId: String = checkNotNull(savedState.get<String>("taskId"))
    val currentUid: String? get() = userRepo.currentUid

    val messages: StateFlow<List<Message>> = chatRepo.observeMessages(taskId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _draft = MutableStateFlow("")
    val draft: StateFlow<String> = _draft.asStateFlow()

    fun setDraft(v: String) { _draft.value = v }

    fun send() {
        val text = _draft.value.trim()
        val uid = currentUid ?: return
        if (text.isEmpty()) return
        _draft.value = ""
        viewModelScope.launch {
            val me = userRepo.getUser(uid)
            chatRepo.sendMessage(taskId, uid, me?.displayName ?: "User", text)
        }
    }
}
