package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.firebase.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.domain.models.FsAnswer
import com.example.domain.models.FsCommunityPost
import com.example.domain.models.FsDestination
import com.example.domain.models.FsModerationLog
import com.example.domain.models.FsQuestion
import com.example.domain.models.FsReport
import com.example.domain.models.FsReview
import com.example.domain.models.FsSavedSpot
import com.example.domain.models.FsSpotActivity
import com.example.domain.models.FsSubmission
import com.example.domain.models.FsTripPlan
import com.example.domain.models.FsUserCollection
import com.example.domain.models.FsUserNotification
import com.example.domain.models.FsUserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun currentUid(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email == BOOTSTRAPPED_ADMIN_EMAIL && user.isEmailVerified
    }

    private fun requireUid(): String = currentUid()
        ?: throw IllegalStateException("Please sign in with Google to use cloud features.")

    private fun <T> Query.observeTyped(
        clazz: Class<T>,
        path: String,
        expectedUid: String? = null
    ): Flow<List<T>> = flow {
        val activeUid = currentUid()
        if (activeUid == null || (expectedUid != null && activeUid != expectedUid)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            snapshots()
                .map { it.toObjects(clazz, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (currentUid() != null) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- User Profile ---

    fun observeUserProfile(uid: String): Flow<FsUserProfile?> {
        if (uid.isBlank() || currentUid() != uid) return flowOf(null)
        val path = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(FsUserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (currentUid() == uid) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, path)
                }
                emit(null)
            }
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String?,
        photoUrl: String?,
        preferredLanguage: String,
        preferredTheme: String,
        travelInterests: List<String>
    ): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            requireUid()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(60).ifBlank { "Traveler" },
                    "email" to email?.take(120),
                    "bio" to null,
                    "photoUrl" to photoUrl?.take(500),
                    "preferredLanguage" to (if (preferredLanguage == "ml") "ml" else "en"),
                    "preferredTheme" to preferredTheme,
                    "travelInterests" to travelInterests.take(12),
                    "notificationsEnabled" to true,
                    "role" to "USER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        bio: String?,
        preferredLanguage: String,
        preferredTheme: String,
        travelInterests: List<String>,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${currentUid() ?: "unauthenticated"}"
        return try {
            val uid = requireUid()
            docPath = "users/$uid"
            val ref = db.collection("users").document(uid)
            val payload = mutableMapOf<String, Any?>(
                "displayName" to displayName.trim().take(60).ifBlank { "Traveler" },
                "bio" to bio?.trim()?.take(300),
                "preferredLanguage" to (if (preferredLanguage == "ml") "ml" else "en"),
                "preferredTheme" to preferredTheme,
                "travelInterests" to travelInterests.take(12),
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Saved Spots, Collections, Trips, Notifications ---

    fun observeSavedSpots(uid: String): Flow<List<FsSavedSpot>> =
        if (uid.isBlank() || currentUid() != uid) flowOf(emptyList())
        else db.collection("users").document(uid).collection("saved_spots")
            .observeTyped(FsSavedSpot::class.java, "users/$uid/saved_spots", uid)

    suspend fun saveSpot(spotId: String, spotName: String, district: String, category: String, note: String? = null): Result<Unit> {
        var path = "users/${currentUid() ?: "unauthenticated"}/saved_spots/$spotId"
        return try {
            val uid = requireUid()
            path = "users/$uid/saved_spots/$spotId"
            val ref = db.collection("users").document(uid).collection("saved_spots").document(spotId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "spotName" to spotName.take(160),
                        "district" to district.take(60),
                        "category" to category.take(60),
                        "note" to note?.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "spotId" to spotId,
                    "spotName" to spotName.take(160),
                    "district" to district.take(60),
                    "category" to category.take(60),
                    "note" to note?.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeSavedSpot(spotId: String): Result<Unit> {
        var path = "users/${currentUid() ?: "unauthenticated"}/saved_spots/$spotId"
        return try {
            val uid = requireUid()
            path = "users/$uid/saved_spots/$spotId"
            db.collection("users").document(uid).collection("saved_spots").document(spotId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCollections(uid: String): Flow<List<FsUserCollection>> =
        if (uid.isBlank() || currentUid() != uid) flowOf(emptyList())
        else db.collection("users").document(uid).collection("collections")
            .observeTyped(FsUserCollection::class.java, "users/$uid/collections", uid)

    suspend fun upsertCollection(id: String?, title: String, description: String?, spotIds: List<String>, visibility: String): Result<String> {
        var path = "users/${currentUid() ?: "unauthenticated"}/collections"
        return try {
            val uid = requireUid()
            val colRef = db.collection("users").document(uid).collection("collections")
            val docRef = if (id.isNullOrBlank()) colRef.document() else colRef.document(id)
            path = docRef.path
            val exists = if (id.isNullOrBlank()) false else docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "title" to title.trim().take(80),
                        "description" to description?.trim()?.take(300),
                        "spotIds" to spotIds.distinct().take(100),
                        "visibility" to (if (visibility == "PUBLIC") "PUBLIC" else "PRIVATE"),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(80),
                    "description" to description?.trim()?.take(300),
                    "spotIds" to spotIds.distinct().take(100),
                    "visibility" to (if (visibility == "PUBLIC") "PUBLIC" else "PRIVATE"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCollection(id: String): Result<Unit> {
        var path = "users/${currentUid() ?: "unauthenticated"}/collections/$id"
        return try {
            val uid = requireUid()
            path = "users/$uid/collections/$id"
            db.collection("users").document(uid).collection("collections").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeTrips(uid: String): Flow<List<FsTripPlan>> =
        if (uid.isBlank() || currentUid() != uid) flowOf(emptyList())
        else db.collection("users").document(uid).collection("trips")
            .observeTyped(FsTripPlan::class.java, "users/$uid/trips", uid)

    suspend fun upsertTrip(id: String?, title: String, startDate: String?, endDate: String?, notes: String?, spotIds: List<String>): Result<String> {
        var path = "users/${currentUid() ?: "unauthenticated"}/trips"
        return try {
            val uid = requireUid()
            val colRef = db.collection("users").document(uid).collection("trips")
            val docRef = if (id.isNullOrBlank()) colRef.document() else colRef.document(id)
            path = docRef.path
            val exists = if (id.isNullOrBlank()) false else docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "title" to title.trim().take(100),
                        "startDate" to startDate?.trim()?.take(30),
                        "endDate" to endDate?.trim()?.take(30),
                        "notes" to notes?.trim()?.take(500),
                        "spotIds" to spotIds.distinct().take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(100),
                    "startDate" to startDate?.trim()?.take(30),
                    "endDate" to endDate?.trim()?.take(30),
                    "notes" to notes?.trim()?.take(500),
                    "spotIds" to spotIds.distinct().take(30),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrip(id: String): Result<Unit> {
        var path = "users/${currentUid() ?: "unauthenticated"}/trips/$id"
        return try {
            val uid = requireUid()
            path = "users/$uid/trips/$id"
            db.collection("users").document(uid).collection("trips").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<FsUserNotification>> =
        if (uid.isBlank() || currentUid() != uid) flowOf(emptyList())
        else db.collection("users").document(uid).collection("notifications")
            .observeTyped(FsUserNotification::class.java, "users/$uid/notifications", uid)

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/${currentUid() ?: "unauthenticated"}/notifications/$notificationId"
        return try {
            val uid = requireUid()
            path = "users/$uid/notifications/$notificationId"
            db.collection("users").document(uid).collection("notifications")
                .document(notificationId)
                .update("unread", false)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Cloud Destinations (Published) ---

    fun observePublishedCloudDestinations(): Flow<List<FsDestination>> =
        if (currentUid() == null) flowOf(emptyList())
        else db.collection("destinations")
            .whereEqualTo("publicationStatus", "PUBLISHED")
            .observeTyped(FsDestination::class.java, "destinations")

    // --- Community Reviews, Q&A, Posts ---

    fun observeReviewsForSpot(spotId: String): Flow<List<FsReview>> =
        if (currentUid() == null) flowOf(emptyList())
        else db.collection("reviews")
            .whereEqualTo("spotId", spotId)
            .whereEqualTo("moderationStatus", "PUBLISHED")
            .observeTyped(FsReview::class.java, "reviews")

    suspend fun submitReview(spotId: String, spotName: String, rating: Int, reviewText: String, visitDate: String?): Result<Unit> {
        var path = "reviews"
        return try {
            val uid = requireUid()
            val author = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Traveler"
            val docRef = db.collection("reviews").document()
            path = docRef.path
            val payload = mapOf(
                "spotId" to spotId,
                "spotName" to spotName.take(160),
                "userId" to uid,
                "authorName" to author.take(60),
                "rating" to rating.coerceIn(1, 5),
                "reviewText" to reviewText.trim().take(1500),
                "visitDate" to visitDate?.trim()?.take(40),
                "moderationStatus" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeQuestionsForSpot(spotId: String): Flow<List<FsQuestion>> =
        if (currentUid() == null) flowOf(emptyList())
        else db.collection("questions")
            .whereEqualTo("spotId", spotId)
            .whereEqualTo("moderationStatus", "PUBLISHED")
            .observeTyped(FsQuestion::class.java, "questions")

    fun observeAnswersForQuestion(questionId: String): Flow<List<FsAnswer>> =
        if (currentUid() == null) flowOf(emptyList())
        else db.collection("questions").document(questionId).collection("answers")
            .whereEqualTo("moderationStatus", "PUBLISHED")
            .observeTyped(FsAnswer::class.java, "questions/$questionId/answers")

    suspend fun askQuestion(spotId: String, spotName: String, questionText: String): Result<Unit> {
        var path = "questions"
        return try {
            val uid = requireUid()
            val author = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Traveler"
            val docRef = db.collection("questions").document()
            path = docRef.path
            val payload = mapOf(
                "spotId" to spotId,
                "spotName" to spotName.take(160),
                "userId" to uid,
                "authorName" to author.take(60),
                "questionText" to questionText.trim().take(600),
                "answerCount" to 0,
                "moderationStatus" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postAnswer(questionId: String, answerText: String): Result<Unit> {
        var path = "questions/$questionId/answers"
        return try {
            val uid = requireUid()
            val author = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Traveler"
            val qRef = db.collection("questions").document(questionId)
            val ansRef = qRef.collection("answers").document()
            path = ansRef.path
            val cleanText = answerText.trim().take(1000)
            val ansPayload = mapOf(
                "questionId" to questionId,
                "userId" to uid,
                "authorName" to author.take(60),
                "answerText" to cleanText,
                "moderationStatus" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp()
            )
            ansRef.set(ansPayload).await()
            qRef.update(
                mapOf(
                    "answerCount" to FieldValue.increment(1),
                    "latestAnswer" to cleanText.take(800),
                    "latestAnswerAuthor" to author.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCommunityPosts(): Flow<List<FsCommunityPost>> =
        if (currentUid() == null) flowOf(emptyList())
        else db.collection("community_posts")
            .whereEqualTo("moderationStatus", "PUBLISHED")
            .observeTyped(FsCommunityPost::class.java, "community_posts")

    suspend fun createCommunityPost(
        district: String,
        title: String,
        body: String,
        postType: String,
        spotId: String?,
        spotName: String?
    ): Result<Unit> {
        var path = "community_posts"
        return try {
            val uid = requireUid()
            val author = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Traveler"
            val docRef = db.collection("community_posts").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to author.take(60),
                "spotId" to spotId?.takeIf { it.isNotBlank() },
                "spotName" to spotName?.takeIf { it.isNotBlank() }?.take(160),
                "district" to district.take(60),
                "title" to title.trim().take(140),
                "body" to body.trim().take(2500),
                "postType" to postType,
                "moderationStatus" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Submissions & Reports ---

    fun observeMySubmissions(uid: String): Flow<List<FsSubmission>> =
        if (uid.isBlank() || currentUid() != uid) flowOf(emptyList())
        else db.collection("submissions")
            .whereEqualTo("userId", uid)
            .observeTyped(FsSubmission::class.java, "submissions", uid)

    suspend fun submitNewDestination(
        name: String,
        district: String,
        category: String,
        description: String,
        locationLabel: String?,
        latitude: Double,
        longitude: Double,
        sourceLink: String?,
        accessNotes: String?
    ): Result<String> {
        var path = "submissions"
        return try {
            val uid = requireUid()
            val author = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Traveler"
            val docRef = db.collection("submissions").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to author.take(60),
                "name" to name.trim().take(160),
                "district" to district.take(60),
                "category" to category.take(60),
                "description" to description.trim().take(2000),
                "locationLabel" to locationLabel?.trim()?.take(200),
                "latitude" to latitude,
                "longitude" to longitude,
                "sourceLink" to sourceLink?.trim()?.take(500),
                "accessNotes" to accessNotes?.trim()?.take(500),
                "status" to "PENDING_REVIEW",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String?
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUid()
            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "reason" to reason.trim().take(120),
                "details" to details?.trim()?.take(600),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Spot Activity Telemetry ---

    suspend fun logActivity(spotId: String, district: String, eventType: String): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        var path = "spot_activity"
        return try {
            val docRef = db.collection("spot_activity").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "spotId" to spotId,
                "district" to district.take(60),
                "eventType" to eventType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Bootstrapped Admin Moderation Operations ---

    fun observeAdminSubmissions(): Flow<List<FsSubmission>> =
        if (!isBootstrappedAdmin()) flowOf(emptyList())
        else db.collection("submissions").observeTyped(FsSubmission::class.java, "submissions")

    fun observeAdminReports(): Flow<List<FsReport>> =
        if (!isBootstrappedAdmin()) flowOf(emptyList())
        else db.collection("reports").observeTyped(FsReport::class.java, "reports")

    fun observeAdminModerationLogs(): Flow<List<FsModerationLog>> =
        if (!isBootstrappedAdmin()) flowOf(emptyList())
        else db.collection("moderation_logs").observeTyped(FsModerationLog::class.java, "moderation_logs")

    suspend fun adminReviewSubmission(
        submission: FsSubmission,
        newStatus: String,
        feedback: String
    ): Result<Unit> {
        val path = "submissions/${submission.id}"
        return try {
            val uid = requireUid()
            val email = auth.currentUser?.email ?: throw IllegalStateException("Admin email missing")
            require(isBootstrappedAdmin()) { "Only bootstrapped moderator can review submissions." }

            db.collection("submissions").document(submission.id)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "moderatorFeedback" to feedback.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            if (newStatus == "APPROVED") {
                val destId = "sub_${submission.id}"
                val destPayload = mapOf(
                    "name" to submission.name,
                    "district" to submission.district,
                    "state" to "Kerala",
                    "category" to submission.category,
                    "description" to submission.description,
                    "latitude" to submission.latitude,
                    "longitude" to submission.longitude,
                    "publicationStatus" to "PUBLISHED",
                    "verificationStatus" to "Moderator Approved",
                    "genuinenessScore" to 8.2,
                    "hiddenGemScore" to 8.0,
                    "sourceName" to "IDAM Community Submission",
                    "sourceUrl" to submission.sourceLink,
                    "howToReach" to submission.accessNotes,
                    "moods" to listOf("Hidden Gems"),
                    "createdBy" to submission.userId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                db.collection("destinations").document(destId).set(destPayload).await()
            }

            // Notify submitter & write immutable moderation log
            val notifRef = db.collection("users").document(submission.userId)
                .collection("notifications").document()
            notifRef.set(
                mapOf(
                    "userId" to submission.userId,
                    "title" to "Submission $newStatus: ${submission.name}",
                    "body" to feedback.ifBlank { "Your destination submission has been reviewed by IDAM moderation." },
                    "type" to "SUBMISSION_UPDATE",
                    "targetId" to submission.id,
                    "unread" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("moderation_logs").document().set(
                mapOf(
                    "moderatorId" to uid,
                    "moderatorEmail" to email,
                    "targetType" to "SUBMISSION",
                    "targetId" to submission.id,
                    "action" to newStatus,
                    "reason" to feedback.ifBlank { "Moderator decision: $newStatus" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishDestinationToCloud(
        spotId: String,
        name: String,
        district: String,
        category: String,
        description: String,
        latitude: Double?,
        longitude: Double?,
        publicationStatus: String,
        verificationStatus: String,
        sourceName: String?,
        sourceUrl: String?,
        genuinenessScore: Double,
        hiddenGemScore: Double
    ): Result<Unit> {
        val path = "destinations/$spotId"
        return try {
            val uid = requireUid()
            val email = auth.currentUser?.email ?: throw IllegalStateException("Admin email missing")
            require(isBootstrappedAdmin()) { "Admin authorization required." }
            val ref = db.collection("destinations").document(spotId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "name" to name.take(160),
                        "district" to district.take(60),
                        "state" to "Kerala",
                        "category" to category.take(60),
                        "description" to description.take(2000),
                        "latitude" to latitude,
                        "longitude" to longitude,
                        "publicationStatus" to publicationStatus,
                        "verificationStatus" to verificationStatus.take(80),
                        "genuinenessScore" to genuinenessScore,
                        "hiddenGemScore" to hiddenGemScore,
                        "sourceName" to sourceName?.take(120),
                        "sourceUrl" to sourceUrl?.take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "name" to name.take(160),
                    "district" to district.take(60),
                    "state" to "Kerala",
                    "category" to category.take(60),
                    "description" to description.take(2000),
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "publicationStatus" to publicationStatus,
                    "verificationStatus" to verificationStatus.take(80),
                    "genuinenessScore" to genuinenessScore,
                    "hiddenGemScore" to hiddenGemScore,
                    "sourceName" to sourceName?.take(120),
                    "sourceUrl" to sourceUrl?.take(500),
                    "moods" to emptyList<String>(),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }

            db.collection("moderation_logs").document().set(
                mapOf(
                    "moderatorId" to uid,
                    "moderatorEmail" to email,
                    "targetType" to "DESTINATION",
                    "targetId" to spotId,
                    "action" to publicationStatus,
                    "reason" to verificationStatus.ifBlank { "Updated destination status" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, newStatus: String, reason: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val uid = requireUid()
            val email = auth.currentUser?.email ?: throw IllegalStateException("Admin email missing")
            require(isBootstrappedAdmin()) { "Admin authorization required." }
            db.collection("reports").document(reportId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            db.collection("moderation_logs").document().set(
                mapOf(
                    "moderatorId" to uid,
                    "moderatorEmail" to email,
                    "targetType" to "REPORT",
                    "targetId" to reportId,
                    "action" to newStatus,
                    "reason" to reason.ifBlank { "Report marked $newStatus" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
