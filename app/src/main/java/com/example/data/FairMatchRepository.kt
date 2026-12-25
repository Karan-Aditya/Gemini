package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.CompatibilityAndFairnessEngine
import com.example.domain.CompatibilityBreakdown
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface DecisionOutcome {
    data object Passed : DecisionOutcome
    data object Liked : DecisionOutcome
    data class Matched(val matchId: String, val partnerName: String) : DecisionOutcome
}

data class ProfileUpdateInput(
    val displayName: String,
    val gender: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val bio: String,
    val photos: List<String>,
    val bestPhotoEnabled: Boolean,
    val intention: String,
    val interests: List<String>,
    val causes: List<String>,
    val valuedQualities: List<String>,
    val prompts: List<String>,
    val lifestyle: String,
    val personality: String,
    val communication: String,
    val work: String,
    val education: String,
    val hometown: String,
    val heightCm: Int,
    val exercise: String,
    val starSign: String,
    val educationLevel: String,
    val drinking: String,
    val smoking: String,
    val kids: String,
    val haveKids: String,
    val religion: String,
    val politics: String,
    val pronouns: String,
    val languages: List<String>
)

data class PreferencesUpdateInput(
    val discoveryPaused: Boolean,
    val incognitoMode: Boolean,
    val hideName: Boolean,
    val autoBestPhoto: Boolean,
    val showExactCity: Boolean,
    val showLifestyleDetails: Boolean,
    val travelCity: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val preferredAgeMin: Int,
    val preferredAgeMax: Int,
    val preferredDistanceKm: Int,
    val preferredGenders: List<String>
)

class FairMatchRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> safeSnapshotFlow(
        uid: String,
        opType: OperationType,
        path: String,
        upstream: Flow<T>
    ): Flow<T> = flow {
        emitAll(
            upstream.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, opType, path)
                }
                throw error
            }
        )
    }

    fun observePrivateUser(uid: String): Flow<PrivateUser?> {
        if (uid.isBlank()) return flow { emit(null) }
        val path = "users/$uid"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.GET,
            path = path,
            upstream = db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
        )
    }

    fun observeMyProfile(uid: String): Flow<DiscoveryProfile?> {
        if (uid.isBlank()) return flow { emit(null) }
        val path = "profiles/$uid"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.GET,
            path = path,
            upstream = db.collection("profiles").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(DiscoveryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
        )
    }

    fun observeActiveDiscoveryProfiles(uid: String): Flow<List<DiscoveryProfile>> {
        if (uid.isBlank()) return flow { emit(emptyList()) }
        val path = "profiles"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.LIST,
            path = path,
            upstream = db.collection("profiles")
                .whereEqualTo("discoveryStatus", "active")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiscoveryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    fun observeDecisions(uid: String): Flow<List<DiscoveryDecision>> {
        if (uid.isBlank()) return flow { emit(emptyList()) }
        val path = "users/$uid/decisions"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.LIST,
            path = path,
            upstream = db.collection("users").document(uid).collection("decisions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiscoveryDecision::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    fun observeBlocks(uid: String): Flow<List<UserBlock>> {
        if (uid.isBlank()) return flow { emit(emptyList()) }
        val path = "users/$uid/blocks"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.LIST,
            path = path,
            upstream = db.collection("users").document(uid).collection("blocks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    fun observeLikes(uid: String): Flow<List<IncomingLike>> {
        if (uid.isBlank()) return flow { emit(emptyList()) }
        val path = "likes"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.LIST,
            path = path,
            upstream = db.collection("likes")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(IncomingLike::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    fun observeMatches(uid: String): Flow<List<MutualMatch>> {
        if (uid.isBlank()) return flow { emit(emptyList()) }
        val path = "matches"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.LIST,
            path = path,
            upstream = db.collection("matches")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MutualMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "active" }
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
        )
    }

    fun observeMessages(matchId: String, uid: String): Flow<List<ChatMessage>> {
        if (uid.isBlank() || matchId.isBlank()) return flow { emit(emptyList()) }
        val path = "matches/$matchId/messages"
        return safeSnapshotFlow(
            uid = uid,
            opType = OperationType.LIST,
            path = path,
            upstream = db.collection("matches").document(matchId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
        )
    }

    suspend fun createInitialProfile(
        email: String,
        birthYear: Int,
        displayName: String,
        gender: String,
        city: String,
        latitude: Double,
        longitude: Double,
        bio: String,
        photos: List<String>,
        intention: String,
        interests: List<String>,
        lifestyle: String,
        personality: String,
        communication: String,
        preferredAgeMin: Int,
        preferredAgeMax: Int,
        preferredDistanceKm: Int,
        preferredGenders: List<String>
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            require(birthYear in FairMatchConstants.MIN_ADULT_BIRTH_YEAR..FairMatchConstants.MAX_ADULT_BIRTH_YEAR) {
                "You must be 18 or older to join FairMatch."
            }
            val cleanName = displayName.trim().take(40)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters." }
            val cleanPhotos = sanitizePhotos(photos)
            require(cleanPhotos.size in FairMatchConstants.MIN_PHOTOS..FairMatchConstants.MAX_PHOTOS) {
                "Please add at least ${FairMatchConstants.MIN_PHOTOS} photos (max ${FairMatchConstants.MAX_PHOTOS})."
            }
            require(interests.isNotEmpty()) { "Select at least 1 interest." }

            val resolvedCoords = resolveLatLon(city, latitude, longitude)
            val currentYear = 2026
            val age = (currentYear - birthYear).coerceIn(18, 99)
            val today = todayIsoDate()
            val primaryPhoto = cleanPhotos.first()
            val primaryKey = if (primaryPhoto.startsWith("data:image")) "local_photo" else primaryPhoto.take(120)
            val safeDistance = preferredDistanceKm.coerceIn(
                FairMatchConstants.MIN_DISTANCE_KM,
                FairMatchConstants.MAX_DISTANCE_KM
            )

            val userRef = db.collection("users").document(uid)
            val profileRef = db.collection("profiles").document(uid)

            val privatePayload = mapOf(
                "userId" to uid,
                "email" to email.trim().take(160),
                "birthYear" to birthYear.toLong(),
                "adultVerified" to true,
                "dailyPoints" to 0L,
                "dailyInteractionDate" to today,
                "dailyInteractedIds" to emptyList<String>(),
                "discoveryPaused" to false,
                "incognitoMode" to false,
                "hideName" to false,
                "autoBestPhoto" to true,
                "showExactCity" to true,
                "showLifestyleDetails" to true,
                "travelCity" to "",
                "latitude" to resolvedCoords.first,
                "longitude" to resolvedCoords.second,
                "preferredAgeMin" to preferredAgeMin.coerceIn(18, 99).toLong(),
                "preferredAgeMax" to preferredAgeMax.coerceIn(preferredAgeMin.coerceAtLeast(18), 99).toLong(),
                "preferredDistanceKm" to safeDistance.toLong(),
                "preferredGenders" to preferredGenders.ifEmpty { FairMatchConstants.GENDERS }.take(5),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val profilePayload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", cleanName)
                put("age", age.toLong())
                put("gender", gender.take(30))
                put("city", city.trim().take(60))
                put("latitude", resolvedCoords.first)
                put("longitude", resolvedCoords.second)
                put("bio", bio.trim().take(400))
                put("photoKey", primaryKey)
                if (primaryPhoto.startsWith("data:image")) {
                    put("photoDataUri", primaryPhoto)
                }
                put("photos", cleanPhotos)
                put("intention", intention.take(50))
                put("interests", interests.take(10))
                put("causes", emptyList<String>())
                put("valuedQualities", emptyList<String>())
                put("prompts", emptyList<String>())
                put("lifestyle", lifestyle.take(60))
                put("personality", personality.take(60))
                put("communication", communication.take(60))
                put("work", "")
                put("education", "")
                put("hometown", "")
                put("heightCm", 0L)
                put("exercise", "")
                put("starSign", "")
                put("educationLevel", "")
                put("drinking", "")
                put("smoking", "")
                put("kids", "")
                put("haveKids", "")
                put("religion", "")
                put("politics", "")
                put("pronouns", "")
                put("languages", emptyList<String>())
                put("discoveryStatus", "active")
                put("incognitoMode", false)
                put("hideName", false)
                put("bestPhotoEnabled", true)
                put("exposureCount", 0L)
                put("showCity", true)
                put("showLifestyle", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(userRef, privatePayload)
            batch.set(profileRef, profilePayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(input: ProfileUpdateInput): Result<Unit> {
        var docPath = "profiles/unknown"
        return try {
            val uid = requireUserId()
            docPath = "profiles/$uid"
            val cleanName = input.displayName.trim().take(40)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters." }
            val cleanPhotos = sanitizePhotos(input.photos)
            require(cleanPhotos.size in FairMatchConstants.MIN_PHOTOS..FairMatchConstants.MAX_PHOTOS) {
                "Keep between ${FairMatchConstants.MIN_PHOTOS} and ${FairMatchConstants.MAX_PHOTOS} photos."
            }
            require(input.interests.isNotEmpty()) { "Select at least 1 interest." }

            val resolvedCoords = resolveLatLon(input.city, input.latitude, input.longitude)
            val primaryPhoto = cleanPhotos.first()
            val primaryKey = if (primaryPhoto.startsWith("data:image")) "local_photo" else primaryPhoto.take(120)
            val safeHeight = if (input.heightCm in 120..230) input.heightCm.toLong() else 0L

            val profileUpdates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "gender" to input.gender.take(30),
                "city" to input.city.trim().take(60),
                "latitude" to resolvedCoords.first,
                "longitude" to resolvedCoords.second,
                "bio" to input.bio.trim().take(400),
                "photoKey" to primaryKey,
                "photos" to cleanPhotos,
                "bestPhotoEnabled" to input.bestPhotoEnabled,
                "intention" to input.intention.take(50),
                "interests" to input.interests.take(10),
                "causes" to input.causes.take(3),
                "valuedQualities" to input.valuedQualities.take(3),
                "prompts" to input.prompts.take(3),
                "lifestyle" to input.lifestyle.take(60),
                "personality" to input.personality.take(60),
                "communication" to input.communication.take(60),
                "work" to input.work.trim().take(80),
                "education" to input.education.trim().take(80),
                "hometown" to input.hometown.trim().take(60),
                "heightCm" to safeHeight,
                "exercise" to input.exercise.take(40),
                "starSign" to input.starSign.take(30),
                "educationLevel" to input.educationLevel.take(50),
                "drinking" to input.drinking.take(40),
                "smoking" to input.smoking.take(40),
                "kids" to input.kids.take(40),
                "haveKids" to input.haveKids.take(40),
                "religion" to input.religion.take(40),
                "politics" to input.politics.take(40),
                "pronouns" to input.pronouns.take(30),
                "languages" to input.languages.take(8),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (primaryPhoto.startsWith("data:image")) {
                profileUpdates["photoDataUri"] = primaryPhoto
            }

            val batch = db.batch()
            batch.update(db.collection("profiles").document(uid), profileUpdates)
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "autoBestPhoto" to input.bestPhotoEnabled,
                    "latitude" to resolvedCoords.first,
                    "longitude" to resolvedCoords.second,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferencesAndPrivacy(input: PreferencesUpdateInput): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val safeMin = input.preferredAgeMin.coerceIn(18, 99)
            val safeMax = input.preferredAgeMax.coerceIn(safeMin, 99)
            val safeDist = input.preferredDistanceKm.coerceIn(
                FairMatchConstants.MIN_DISTANCE_KM,
                FairMatchConstants.MAX_DISTANCE_KM
            )
            val safeGenders = input.preferredGenders.ifEmpty { FairMatchConstants.GENDERS }.take(5)
            val effectiveCity = input.travelCity.ifBlank { input.city }.trim().take(60)
            val resolvedCoords = resolveLatLon(effectiveCity, input.latitude, input.longitude)

            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "discoveryPaused" to input.discoveryPaused,
                    "incognitoMode" to input.incognitoMode,
                    "hideName" to input.hideName,
                    "autoBestPhoto" to input.autoBestPhoto,
                    "showExactCity" to input.showExactCity,
                    "showLifestyleDetails" to input.showLifestyleDetails,
                    "travelCity" to input.travelCity.trim().take(60),
                    "latitude" to resolvedCoords.first,
                    "longitude" to resolvedCoords.second,
                    "preferredAgeMin" to safeMin.toLong(),
                    "preferredAgeMax" to safeMax.toLong(),
                    "preferredDistanceKm" to safeDist.toLong(),
                    "preferredGenders" to safeGenders,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("profiles").document(uid),
                mapOf(
                    "city" to effectiveCity,
                    "latitude" to resolvedCoords.first,
                    "longitude" to resolvedCoords.second,
                    "discoveryStatus" to if (input.discoveryPaused) "paused" else "active",
                    "incognitoMode" to input.incognitoMode,
                    "hideName" to input.hideName,
                    "bestPhotoEnabled" to input.autoBestPhoto,
                    "showCity" to input.showExactCity,
                    "showLifestyle" to input.showLifestyleDetails,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val decisions = db.collection("users").document(uid).collection("decisions").get().await()
            val blocks = db.collection("users").document(uid).collection("blocks").get().await()
            val batch = db.batch()
            decisions.documents.forEach { batch.delete(it.reference) }
            blocks.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("profiles").document(uid))
            batch.delete(db.collection("users").document(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordImpression(targetUserId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (targetUserId.isBlank() || targetUserId == uid) return
        val path = "profiles/$targetUserId"
        try {
            db.collection("profiles").document(targetUserId)
                .update(
                    mapOf(
                        "exposureCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun submitDecision(
        myUser: PrivateUser,
        myProfile: DiscoveryProfile,
        candidate: DiscoveryProfile,
        decision: String,
        breakdown: CompatibilityBreakdown,
        existingIncomingLikeFromCandidate: IncomingLike?
    ): Result<DecisionOutcome> {
        var docPath = "users/unknown/decisions"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/decisions/${candidate.userId}"

            val today = todayIsoDate()
            val currentInteracted = if (myUser.dailyInteractionDate == today) {
                myUser.dailyInteractedIds
            } else {
                emptyList()
            }
            val updatedInteracted = if (candidate.userId in currentInteracted || currentInteracted.size >= 50) {
                currentInteracted
            } else {
                currentInteracted + candidate.userId
            }
            val newDailyPoints = (updatedInteracted.size * FairMatchConstants.POINTS_PER_INTERACTION)
                .coerceAtMost(FairMatchConstants.DAILY_TARGET_POINTS)
                .toLong()

            val myPublicName = myProfile.publicDisplayName()
            val candidatePublicName = candidate.publicDisplayName()

            val batch = db.batch()
            val decisionRef = db.collection("users").document(uid)
                .collection("decisions").document(candidate.userId)
            batch.set(
                decisionRef,
                mapOf(
                    "targetUserId" to candidate.userId,
                    "decision" to decision,
                    "compatibilityScore" to breakdown.totalScore.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "dailyPoints" to newDailyPoints,
                    "dailyInteractionDate" to today,
                    "dailyInteractedIds" to updatedInteracted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val outcome: DecisionOutcome = if (decision == "like") {
                if (existingIncomingLikeFromCandidate != null && existingIncomingLikeFromCandidate.status == "pending") {
                    val matchId = deterministicPairId(uid, candidate.userId)
                    val sortedUids = listOf(uid, candidate.userId).sorted()
                    val (u1Name, u1Photo, u2Name, u2Photo) = if (sortedUids[0] == uid) {
                        Quad(myPublicName, myProfile.photoKey, candidatePublicName, candidate.photoKey)
                    } else {
                        Quad(candidatePublicName, candidate.photoKey, myPublicName, myProfile.photoKey)
                    }

                    batch.update(
                        db.collection("likes").document(existingIncomingLikeFromCandidate.id),
                        mapOf(
                            "status" to "accepted",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        db.collection("matches").document(matchId),
                        mapOf(
                            "userOneId" to sortedUids[0],
                            "userOneName" to u1Name,
                            "userOnePhotoKey" to u1Photo,
                            "userTwoId" to sortedUids[1],
                            "userTwoName" to u2Name,
                            "userTwoPhotoKey" to u2Photo,
                            "participantUids" to sortedUids,
                            "compatibilityScore" to breakdown.totalScore.toLong(),
                            "compatibilitySummary" to breakdown.reasons.firstOrNull().orEmpty().take(200),
                            "status" to "active",
                            "lastMessageText" to "",
                            "lastMessageSenderId" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    DecisionOutcome.Matched(matchId, candidatePublicName)
                } else {
                    val likeId = "${uid}_${candidate.userId}"
                    val expiresAt = System.currentTimeMillis() + FairMatchConstants.LIKE_EXPIRY_MILLIS
                    batch.set(
                        db.collection("likes").document(likeId),
                        mapOf(
                            "senderId" to uid,
                            "receiverId" to candidate.userId,
                            "participantUids" to listOf(uid, candidate.userId),
                            "senderName" to myPublicName,
                            "senderAge" to myProfile.age,
                            "senderCity" to myProfile.city,
                            "senderBio" to myProfile.bio,
                            "senderPhotoKey" to myProfile.photoKey,
                            "senderIntention" to myProfile.intention,
                            "senderInterests" to myProfile.interests.take(10),
                            "compatibilityScore" to breakdown.totalScore.toLong(),
                            "compatibilityReasons" to breakdown.reasons.take(6),
                            "status" to "pending",
                            "expiresAtEpochMs" to expiresAt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    DecisionOutcome.Liked
                }
            } else {
                DecisionOutcome.Passed
            }

            batch.commit().await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToIncomingLike(
        like: IncomingLike,
        myProfile: DiscoveryProfile,
        accept: Boolean
    ): Result<DecisionOutcome> {
        var docPath = "likes/${like.id}"
        return try {
            val uid = requireUserId()
            require(like.receiverId == uid) { "Only the recipient can respond to an incoming like." }
            require(like.id.isNotBlank()) { "Incoming like ID missing." }

            val myPublicName = myProfile.publicDisplayName()
            val batch = db.batch()
            batch.update(
                db.collection("likes").document(like.id),
                mapOf(
                    "status" to if (accept) "accepted" else "rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val outcome: DecisionOutcome = if (accept) {
                val matchId = deterministicPairId(uid, like.senderId)
                val sortedUids = listOf(uid, like.senderId).sorted()
                val (u1Name, u1Photo, u2Name, u2Photo) = if (sortedUids[0] == uid) {
                    Quad(myPublicName, myProfile.photoKey, like.senderName, like.senderPhotoKey)
                } else {
                    Quad(like.senderName, like.senderPhotoKey, myPublicName, myProfile.photoKey)
                }

                batch.set(
                    db.collection("matches").document(matchId),
                    mapOf(
                        "userOneId" to sortedUids[0],
                        "userOneName" to u1Name,
                        "userOnePhotoKey" to u1Photo,
                        "userTwoId" to sortedUids[1],
                        "userTwoName" to u2Name,
                        "userTwoPhotoKey" to u2Photo,
                        "participantUids" to sortedUids,
                        "compatibilityScore" to like.compatibilityScore,
                        "compatibilitySummary" to like.compatibilityReasons.firstOrNull().orEmpty().take(200),
                        "status" to "active",
                        "lastMessageText" to "",
                        "lastMessageSenderId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                DecisionOutcome.Matched(matchId, like.senderName)
            } else {
                DecisionOutcome.Passed
            }

            batch.commit().await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun expireOverdueLikes(overdueLikes: List<IncomingLike>) {
        val uid = auth.currentUser?.uid ?: return
        if (overdueLikes.isEmpty()) return
        try {
            val batch = db.batch()
            overdueLikes.take(20).forEach { like ->
                if (like.id.isNotBlank() && like.receiverId == uid && like.status == "pending") {
                    batch.update(
                        db.collection("likes").document(like.id),
                        mapOf(
                            "status" to "expired",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "likes")
        }
    }

    suspend fun sendMessage(match: MutualMatch, text: String): Result<Unit> {
        var docPath = "matches/${match.id}/messages"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 1000) { "Message must be between 1 and 1000 characters." }
            require(match.id.isNotBlank()) { "Match ID is required." }

            val msgRef = db.collection("matches").document(match.id).collection("messages").document()
            docPath = msgRef.path

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "matchId" to match.id,
                    "senderId" to uid,
                    "participantUids" to match.participantUids,
                    "text" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("matches").document(match.id),
                mapOf(
                    "lastMessageText" to trimmed.take(500),
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unmatch(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            require(matchId.isNotBlank()) { "Match ID required." }
            db.collection("matches").document(matchId)
                .update(
                    mapOf(
                        "status" to "unmatched",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUserId: String, reason: String, activeMatchId: String?): Result<Unit> {
        var path = "users/unknown/blocks/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid user to block." }
            path = "users/$uid/blocks/$targetUserId"

            val batch = db.batch()
            batch.set(
                db.collection("users").document(uid).collection("blocks").document(targetUserId),
                mapOf(
                    "blockedUserId" to targetUserId,
                    "reason" to reason.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (!activeMatchId.isNullOrBlank()) {
                batch.update(
                    db.collection("matches").document(activeMatchId),
                    mapOf(
                        "status" to "unmatched",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reportUser(targetUserId: String, reason: String, details: String): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid reported user." }
            require(reason.trim().length >= 2) { "Please select a reason." }
            val reportRef = db.collection("reports").document()
            path = reportRef.path
            reportRef.set(
                mapOf(
                    "reporterId" to uid,
                    "reportedUserId" to targetUserId,
                    "reason" to reason.trim().take(80),
                    "details" to details.trim().take(500),
                    "status" to "submitted",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun resetPasses(): Result<Unit> {
        var path = "users/unknown/decisions"
        return try {
            val uid = requireUserId()
            path = "users/$uid/decisions"
            val passes = db.collection("users").document(uid).collection("decisions")
                .whereEqualTo("decision", "pass")
                .get()
                .await()
            if (!passes.isEmpty) {
                val batch = db.batch()
                passes.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizePhotos(photos: List<String>): List<String> {
        return photos
            .map { it.trim() }
            .filter { it.isNotBlank() && it.length <= 45_000 }
            .take(FairMatchConstants.MAX_PHOTOS)
    }

    private fun resolveLatLon(city: String, lat: Double, lon: Double): Pair<Double, Double> {
        if (lat != 0.0 || lon != 0.0) return lat.coerceIn(-90.0, 90.0) to lon.coerceIn(-180.0, 180.0)
        return CompatibilityAndFairnessEngine.coordsForCity(city)
    }

    private fun deterministicPairId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "${sorted[0]}_${sorted[1]}"
    }

    private fun todayIsoDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
