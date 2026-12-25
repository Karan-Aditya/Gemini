package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.DecisionOutcome
import com.example.data.DiscoveryDecision
import com.example.data.DiscoveryProfile
import com.example.data.FairMatchConstants
import com.example.data.FairMatchRepository
import com.example.data.IncomingLike
import com.example.data.MutualMatch
import com.example.data.PreferencesUpdateInput
import com.example.data.PrivateUser
import com.example.data.ProfileUpdateInput
import com.example.data.UiState
import com.example.data.UserBlock
import com.example.domain.CompatibilityAndFairnessEngine
import com.example.domain.RankedCandidate
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserSessionData(
    val privateUser: PrivateUser?,
    val profile: DiscoveryProfile?
) {
    val isOnboardingComplete: Boolean
        get() = privateUser != null && profile != null
}

data class DiscoveryFeedState(
    val isPaused: Boolean = false,
    val dailyPoints: Int = 0,
    val dailyTarget: Int = FairMatchConstants.DAILY_TARGET_POINTS,
    val candidates: List<RankedCandidate> = emptyList(),
    val showingWalkthroughPreview: Boolean = false,
    val hasLiveCommunityProfiles: Boolean = false
)

data class IncomingLikesInboxState(
    val activeInbox: List<IncomingLike> = emptyList(),
    val waitingQueueCount: Int = 0,
    val maxActiveSlots: Int = FairMatchConstants.MAX_ACTIVE_INBOX
)

class FairMatchViewModel(
    private val repository: FairMatchRepository,
    val currentUserId: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _matchCelebration = MutableStateFlow<DecisionOutcome.Matched?>(null)
    val matchCelebration: StateFlow<DecisionOutcome.Matched?> = _matchCelebration.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _walkthroughEnabled = MutableStateFlow(false)
    private val _walkthroughDismissedIds = MutableStateFlow<Set<String>>(emptySet())
    private val recordedImpressions = mutableSetOf<String>()

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val privateUserFlow = repository.observePrivateUser(currentUserId)
    private val myProfileFlow = repository.observeMyProfile(currentUserId)
    private val activeProfilesFlow = repository.observeActiveDiscoveryProfiles(currentUserId)
    private val decisionsFlow = repository.observeDecisions(currentUserId)
    private val blocksFlow = repository.observeBlocks(currentUserId)
    private val allLikesFlow = repository.observeLikes(currentUserId)
    private val matchesFlow = repository.observeMatches(currentUserId)

    val sessionState: StateFlow<UiState<UserSessionData>> = combine(
        privateUserFlow,
        myProfileFlow
    ) { user, profile ->
        UserSessionData(privateUser = user, profile = profile)
    }.toUiStateFlow("user profile")

    val discoveryState: StateFlow<UiState<DiscoveryFeedState>> = combine(
        privateUserFlow,
        myProfileFlow,
        activeProfilesFlow,
        decisionsFlow,
        blocksFlow,
        allLikesFlow,
        _walkthroughEnabled,
        _walkthroughDismissedIds
    ) { values ->
        val user = values[0] as PrivateUser?
        val myProfile = values[1] as DiscoveryProfile?
        @Suppress("UNCHECKED_CAST")
        val allProfiles = values[2] as List<DiscoveryProfile>
        @Suppress("UNCHECKED_CAST")
        val decisions = values[3] as List<DiscoveryDecision>
        @Suppress("UNCHECKED_CAST")
        val blocks = values[4] as List<UserBlock>
        @Suppress("UNCHECKED_CAST")
        val likes = values[5] as List<IncomingLike>
        val walkthrough = values[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val dismissedSampleIds = values[7] as Set<String>

        if (user == null || myProfile == null) {
            return@combine DiscoveryFeedState()
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val currentPoints = if (user.dailyInteractionDate == today) {
            user.dailyPoints.toInt().coerceIn(0, FairMatchConstants.DAILY_TARGET_POINTS)
        } else 0

        if (user.discoveryPaused) {
            return@combine DiscoveryFeedState(
                isPaused = true,
                dailyPoints = currentPoints
            )
        }

        val decidedIds = decisions.map { it.targetUserId }.toSet()
        val blockedIds = blocks.map { it.blockedUserId }.toSet()
        val likedMeIds = likes
            .filter { it.receiverId == currentUserId }
            .map { it.senderId }
            .toSet()

        val maxDistKm = user.preferredDistanceKm.coerceIn(
            FairMatchConstants.MIN_DISTANCE_KM.toLong(),
            FairMatchConstants.MAX_DISTANCE_KM.toLong()
        )
        val viewerLat = if (user.latitude != 0.0) user.latitude else myProfile.latitude
        val viewerLon = if (user.longitude != 0.0) user.longitude else myProfile.longitude
        val viewerCity = user.travelCity.ifBlank { myProfile.city }

        val eligibleLive = allProfiles.filter { candidate ->
            val distanceKm = CompatibilityAndFairnessEngine.distanceKm(
                latA = viewerLat,
                lonA = viewerLon,
                cityA = viewerCity,
                latB = candidate.latitude,
                lonB = candidate.longitude,
                cityB = candidate.city
            )
            val incognitoVisible = !candidate.incognitoMode || candidate.userId in likedMeIds
            candidate.userId != currentUserId &&
                candidate.userId !in decidedIds &&
                candidate.userId !in blockedIds &&
                incognitoVisible &&
                candidate.age in user.preferredAgeMin..user.preferredAgeMax &&
                (user.preferredGenders.isEmpty() || candidate.gender in user.preferredGenders) &&
                distanceKm <= maxDistKm
        }

        val rankedLive = CompatibilityAndFairnessEngine.rankCandidates(
            viewer = myProfile.copy(city = viewerCity, latitude = viewerLat, longitude = viewerLon),
            candidates = eligibleLive,
            isPreviewSample = false
        )

        if (rankedLive.isNotEmpty() || !walkthrough) {
            DiscoveryFeedState(
                isPaused = false,
                dailyPoints = currentPoints,
                candidates = rankedLive,
                showingWalkthroughPreview = false,
                hasLiveCommunityProfiles = allProfiles.any { it.userId != currentUserId }
            )
        } else {
            val remainingSamples = CompatibilityAndFairnessEngine.walkthroughSamples
                .filter { it.userId !in dismissedSampleIds }
            val rankedSamples = CompatibilityAndFairnessEngine.rankCandidates(
                viewer = myProfile.copy(city = viewerCity, latitude = viewerLat, longitude = viewerLon),
                candidates = remainingSamples,
                isPreviewSample = true
            )
            DiscoveryFeedState(
                isPaused = false,
                dailyPoints = currentPoints,
                candidates = rankedSamples,
                showingWalkthroughPreview = true,
                hasLiveCommunityProfiles = false
            )
        }
    }.toUiStateFlow("discovery feed")

    val incomingLikesState: StateFlow<UiState<IncomingLikesInboxState>> = combine(
        allLikesFlow,
        blocksFlow
    ) { likes, blocks ->
        val blockedIds = blocks.map { it.blockedUserId }.toSet()
        val now = System.currentTimeMillis()

        val incomingPending = likes.filter {
            it.receiverId == currentUserId &&
                it.status == "pending" &&
                it.senderId !in blockedIds
        }

        val overdue = incomingPending.filter { it.expiresAtEpochMs in 1..now }
        if (overdue.isNotEmpty()) {
            viewModelScope.launch { repository.expireOverdueLikes(overdue) }
        }

        val activeValid = incomingPending
            .filter { it.expiresAtEpochMs == 0L || it.expiresAtEpochMs > now }
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }

        val activeInbox = activeValid.take(FairMatchConstants.MAX_ACTIVE_INBOX)
        val waitingQueueCount = (activeValid.size - activeInbox.size).coerceAtLeast(0)

        IncomingLikesInboxState(
            activeInbox = activeInbox,
            waitingQueueCount = waitingQueueCount
        )
    }.toUiStateFlow("incoming likes")

    val matchesState: StateFlow<UiState<List<MutualMatch>>> = combine(
        matchesFlow,
        blocksFlow
    ) { matches, blocks ->
        val blockedIds = blocks.map { it.blockedUserId }.toSet()
        matches.filter { it.partnerId(currentUserId) !in blockedIds }
    }.toUiStateFlow("matches")

    private val rawLikesState: StateFlow<List<IncomingLike>> = allLikesFlow
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    fun observeChatMessages(matchId: String): Flow<UiState<List<ChatMessage>>> {
        return repository.observeMessages(matchId, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing chat messages", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load messages"))
            }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun dismissMatchCelebration() {
        _matchCelebration.value = null
    }

    fun toggleWalkthroughPreview(enabled: Boolean) {
        _walkthroughEnabled.value = enabled
        if (enabled) {
            _walkthroughDismissedIds.value = emptySet()
        }
    }

    fun recordCandidateImpression(candidate: RankedCandidate) {
        if (candidate.isPreviewSample) return
        val targetId = candidate.profile.userId
        if (recordedImpressions.add(targetId)) {
            viewModelScope.launch {
                repository.recordImpression(targetId)
            }
        }
    }

    fun completeOnboarding(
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
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createInitialProfile(
                email = email,
                birthYear = birthYear,
                displayName = displayName,
                gender = gender,
                city = city,
                latitude = latitude,
                longitude = longitude,
                bio = bio,
                photos = photos,
                intention = intention,
                interests = interests,
                lifestyle = lifestyle,
                personality = personality,
                communication = communication,
                preferredAgeMin = preferredAgeMin,
                preferredAgeMax = preferredAgeMax,
                preferredDistanceKm = preferredDistanceKm,
                preferredGenders = preferredGenders
            )
            _isSaving.value = false
            result.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun updateMyProfile(input: ProfileUpdateInput, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateProfile(input)
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.value = "Profile updated"
                onSaved()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to update profile"
            }
        }
    }

    fun updatePreferencesAndPrivacy(input: PreferencesUpdateInput, feedbackMessage: String? = null) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updatePreferencesAndPrivacy(input)
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.value = feedbackMessage ?: if (input.discoveryPaused) {
                    "Snooze mode enabled — discovery paused without penalty."
                } else {
                    "Settings & preferences saved"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to save settings"
            }
        }
    }

    fun deleteAccountAndSignOut(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteAccountData()
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.value = "Account data deleted"
                onDeleted()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to delete account data"
            }
        }
    }

    fun onDiscoverDecision(candidate: RankedCandidate, like: Boolean) {
        if (candidate.isPreviewSample) {
            _walkthroughDismissedIds.value = _walkthroughDismissedIds.value + candidate.profile.userId
            _actionMessage.value = if (like) {
                "Walkthrough preview: In live discovery, this sends a fair-queued like."
            } else {
                "Walkthrough preview: Thoughtful pass recorded (+2 pts in live discovery)."
            }
            return
        }

        val session = (sessionState.value as? UiState.Success)?.data ?: return
        val myUser = session.privateUser ?: return
        val myProfile = session.profile ?: return
        val incomingFromCandidate = rawLikesState.value.firstOrNull {
            it.senderId == candidate.profile.userId &&
                it.receiverId == currentUserId &&
                it.status == "pending"
        }

        viewModelScope.launch {
            val result = repository.submitDecision(
                myUser = myUser,
                myProfile = myProfile,
                candidate = candidate.profile,
                decision = if (like) "like" else "pass",
                breakdown = candidate.compatibility,
                existingIncomingLikeFromCandidate = incomingFromCandidate
            )
            result.onSuccess { outcome ->
                when (outcome) {
                    is DecisionOutcome.Matched -> _matchCelebration.value = outcome
                    DecisionOutcome.Liked -> _actionMessage.value = "Interest sent thoughtfully (+2 daily pts)"
                    DecisionOutcome.Passed -> _actionMessage.value = "Passed respectfully (+2 daily pts)"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not record decision"
            }
        }
    }

    fun respondToIncomingLike(like: IncomingLike, accept: Boolean) {
        val myProfile = (sessionState.value as? UiState.Success)?.data?.profile ?: return
        viewModelScope.launch {
            val result = repository.respondToIncomingLike(like, myProfile, accept)
            result.onSuccess { outcome ->
                if (outcome is DecisionOutcome.Matched) {
                    _matchCelebration.value = outcome
                } else {
                    _actionMessage.value = "Passed — inbox slot freed for the queue"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to update incoming like"
            }
        }
    }

    fun sendMessage(match: MutualMatch, text: String, onSent: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.sendMessage(match, text)
            result.onSuccess { onSent() }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to send message" }
        }
    }

    fun unmatch(matchId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.unmatch(matchId)
            result.onSuccess {
                _actionMessage.value = "Unmatched cleanly"
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to unmatch"
            }
        }
    }

    fun blockUser(targetUserId: String, reason: String, activeMatchId: String?, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.blockUser(targetUserId, reason, activeMatchId)
            result.onSuccess {
                _actionMessage.value = "User blocked and hidden from your experience"
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to block user"
            }
        }
    }

    fun reportUser(targetUserId: String, reason: String, details: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.reportUser(targetUserId, reason, details)
            result.onSuccess {
                _actionMessage.value = "Report submitted for safety review"
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to submit report"
            }
        }
    }

    fun resetPasses() {
        viewModelScope.launch {
            val result = repository.resetPasses()
            result.onSuccess {
                _actionMessage.value = "Passed profiles refreshed for discovery"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to refresh passes"
            }
        }
    }

    private companion object {
        const val TAG = "FairMatchVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
