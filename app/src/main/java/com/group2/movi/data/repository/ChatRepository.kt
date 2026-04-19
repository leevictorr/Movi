package com.group2.movi.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.group2.movi.domain.model.Message
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private fun messages(taskId: String) =
        firestore.collection("tasks").document(taskId).collection("messages")

    fun observeMessages(taskId: String): Flow<List<Message>> = callbackFlow {
        val reg = messages(taskId)
            .orderBy("sentAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { it.toObject(Message::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendMessage(taskId: String, senderId: String, senderName: String, text: String): Result<Unit> =
        runCatching {
            val msg = Message(
                senderId = senderId,
                senderName = senderName,
                text = text,
                sentAt = Timestamp.now(),
                isRead = false
            )
            messages(taskId).add(msg).await()
            Unit
        }
}
