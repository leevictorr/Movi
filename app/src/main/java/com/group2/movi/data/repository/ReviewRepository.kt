package com.group2.movi.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.group2.movi.domain.model.Review
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReviewRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private fun reviews() = firestore.collection("reviews")
    private fun users() = firestore.collection("users")

    suspend fun postReview(review: Review): Result<Unit> = runCatching {
        val toWrite = review.copy(createdAt = Timestamp.now())
        reviews().add(toWrite).await()

        // Update user rating aggregate (simple running avg — good enough for MVP)
        val userRef = users().document(review.revieweeId)
        firestore.runTransaction { tx ->
            val snap = tx.get(userRef)
            val currentRating = snap.getDouble("rating") ?: 0.0
            val currentCount = snap.getLong("totalReviews") ?: 0L
            val newCount = currentCount + 1
            val newAvg = (currentRating * currentCount + review.rating) / newCount
            tx.update(userRef, mapOf(
                "rating" to newAvg,
                "totalReviews" to newCount
            ))
        }.await()
        Unit
    }

    fun observeReviewsForUser(uid: String): Flow<List<Review>> = callbackFlow {
        val reg = reviews()
            .whereEqualTo("revieweeId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { it.toObject(Review::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }
}
