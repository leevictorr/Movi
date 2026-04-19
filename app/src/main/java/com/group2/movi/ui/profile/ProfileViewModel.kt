package com.group2.movi.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.group2.movi.data.repository.AuthRepository
import com.group2.movi.data.repository.ReviewRepository
import com.group2.movi.data.repository.TaskRepository
import com.group2.movi.data.repository.UserRepository
import com.group2.movi.domain.model.CommuteEntry
import com.group2.movi.domain.model.Review
import com.group2.movi.domain.model.Task
import com.group2.movi.domain.model.TaskStatus
import com.group2.movi.domain.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val taskRepo: TaskRepository,
    private val reviewRepo: ReviewRepository,
    private val authRepo: AuthRepository
) : ViewModel() {

    val currentUid: String? get() = userRepo.currentUid

    val user: StateFlow<User?> = run {
        val uid = currentUid
        if (uid == null) MutableStateFlow<User?>(null).asStateFlow()
        else userRepo.observeUser(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    val myCarrierTasks: StateFlow<List<Task>> = run {
        val uid = currentUid
        if (uid == null) MutableStateFlow<List<Task>>(emptyList()).asStateFlow()
        else taskRepo.observeTasksAsCarrier(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val reviews: StateFlow<List<Review>> = run {
        val uid = currentUid
        if (uid == null) MutableStateFlow<List<Review>>(emptyList()).asStateFlow()
        else reviewRepo.observeReviewsForUser(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    private val _photoUploading = MutableStateFlow(false)
    val photoUploading: StateFlow<Boolean> = _photoUploading.asStateFlow()

    fun updateDisplayName(name: String, onDone: () -> Unit) {
        val uid = currentUid ?: return
        viewModelScope.launch {
            userRepo.updateDisplayName(uid, name.trim())
            onDone()
        }
    }

    fun uploadPhoto(uri: Uri) {
        val uid = currentUid ?: return
        _photoUploading.value = true
        viewModelScope.launch {
            userRepo.uploadProfilePhoto(uid, uri)
            _photoUploading.value = false
        }
    }

    fun addSchedule(entry: CommuteEntry) {
        val uid = currentUid ?: return
        viewModelScope.launch { userRepo.addCommuteEntry(uid, entry) }
    }

    fun removeSchedule(entry: CommuteEntry) {
        val uid = currentUid ?: return
        viewModelScope.launch { userRepo.removeCommuteEntry(uid, entry) }
    }

    fun logout() = authRepo.logout()

    /** Sum earnings from confirmed/delivered tasks where user was the carrier. */
    fun earnings(list: List<Task>): Triple<Double, Double, Double> {
        val now = System.currentTimeMillis()
        val weekMs = 7L * 24 * 60 * 60 * 1000
        val monthMs = 30L * 24 * 60 * 60 * 1000
        val completed = list.filter {
            it.status == TaskStatus.DELIVERED || it.status == TaskStatus.CONFIRMED
        }
        val all = completed.sumOf { it.finalPrice ?: it.offeredPrice }
        val month = completed.filter { (it.deliveredAt?.toDate()?.time ?: 0) > now - monthMs }
            .sumOf { it.finalPrice ?: it.offeredPrice }
        val week = completed.filter { (it.deliveredAt?.toDate()?.time ?: 0) > now - weekMs }
            .sumOf { it.finalPrice ?: it.offeredPrice }
        return Triple(week, month, all)
    }
}
