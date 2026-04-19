package com.group2.movi.data.repository

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.group2.movi.domain.model.Task
import com.group2.movi.domain.model.TaskStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) {
    private fun tasks() = firestore.collection("tasks")

    /** Observes open tasks, optionally filtered by category. */
    fun observeOpenTasks(category: String? = null): Flow<List<Task>> = callbackFlow {
        var query: Query = tasks().whereEqualTo("status", TaskStatus.OPEN)
        if (category != null) query = query.whereEqualTo("category", category)
        query = query.orderBy("createdAt", Query.Direction.DESCENDING).limit(50)

        val reg = query.addSnapshotListener { snap, _ ->
            val list = snap?.documents?.mapNotNull { it.toObject(Task::class.java) } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    /** Tasks the user posted as a requester. */
    fun observeTasksAsRequester(uid: String): Flow<List<Task>> = callbackFlow {
        val reg = tasks()
            .whereEqualTo("requesterId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { it.toObject(Task::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    /** Tasks the user accepted as a carrier. */
    fun observeTasksAsCarrier(uid: String): Flow<List<Task>> = callbackFlow {
        val reg = tasks()
            .whereEqualTo("carrierId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { it.toObject(Task::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeTask(taskId: String): Flow<Task?> = callbackFlow {
        val reg = tasks().document(taskId).addSnapshotListener { snap, _ ->
            trySend(snap?.toObject(Task::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun uploadItemPhoto(uri: Uri): Result<String> = runCatching {
        val ref = storage.reference.child("task_photos/${UUID.randomUUID()}.jpg")
        ref.putFile(uri).await()
        ref.downloadUrl.await().toString()
    }

    suspend fun postTask(task: Task): Result<String> = runCatching {
        val toWrite = task.copy(
            status = TaskStatus.OPEN,
            createdAt = Timestamp.now()
        )
        val ref = tasks().add(toWrite).await()
        ref.id
    }

    suspend fun acceptTask(taskId: String, carrierId: String, carrierName: String): Result<Unit> =
        runCatching {
            tasks().document(taskId).update(
                mapOf(
                    "carrierId" to carrierId,
                    "carrierName" to carrierName,
                    "status" to TaskStatus.ACCEPTED,
                    "acceptedAt" to Timestamp.now()
                )
            ).await()
            Unit
        }

    suspend fun markPickedUp(taskId: String): Result<Unit> = runCatching {
        tasks().document(taskId).update(
            mapOf(
                "status" to TaskStatus.PICKED_UP,
                "pickedUpAt" to Timestamp.now()
            )
        ).await()
        Unit
    }

    suspend fun markDelivered(taskId: String): Result<Unit> = runCatching {
        tasks().document(taskId).update(
            mapOf(
                "status" to TaskStatus.DELIVERED,
                "deliveredAt" to Timestamp.now()
            )
        ).await()
        Unit
    }

    suspend fun confirmReceipt(taskId: String): Result<Unit> = runCatching {
        tasks().document(taskId).update("status", TaskStatus.CONFIRMED).await()
        Unit
    }

    suspend fun cancelTask(taskId: String): Result<Unit> = runCatching {
        tasks().document(taskId).update("status", TaskStatus.CANCELLED).await()
        Unit
    }

    suspend fun raiseDispute(taskId: String): Result<Unit> = runCatching {
        tasks().document(taskId).update("status", TaskStatus.DISPUTED).await()
        Unit
    }
}
