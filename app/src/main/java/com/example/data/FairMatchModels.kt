package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val birthYear: Long = 1998L,
    val adultVerified: Boolean = true,
    val dailyPoints: Long = 0L,
    val dailyInteractionDate: String = "",
    val dailyInteractedIds: List<String> = emptyList(),
    val discoveryPaused: Boolean = false,
    val incognitoMode: Boolean = false,
    val hideName: Boolean = false,
    val autoBestPhoto: Boolean = true,
    val showExactCity: Boolean = true,
    val showLifestyleDetails: Boolean = true,
    val travelCity: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val preferredAgeMin: Long = 21L,
    val preferredAgeMax: Long = 35L,
    val preferredDistanceKm: Long = 50L,
    val preferredGenders: List<String> = listOf("Woman", "Man", "Non-binary"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiscoveryProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 25L,
    val gender: String = "Woman",
    val city: String = "Bengaluru, IN",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val bio: String = "",
    val photoKey: String = "initials",
    val photoDataUri: String? = null,
    val photos: List<String> = emptyList(),
    val intention: String = "Long-term relationship",
    val interests: List<String> = emptyList(),
    val causes: List<String> = emptyList(),
    val valuedQualities: List<String> = emptyList(),
    val prompts: List<String> = emptyList(),
    val lifestyle: String = "Balanced & Mindful",
    val personality: String = "Warm & Empathetic",
    val communication: String = "Thoughtful daily check-ins",
    val work: String = "",
    val education: String = "",
    val hometown: String = "",
    val heightCm: Long = 0L,
    val exercise: String = "",
    val starSign: String = "",
    val educationLevel: String = "",
    val drinking: String = "",
    val smoking: String = "",
    val kids: String = "",
    val haveKids: String = "",
    val religion: String = "",
    val politics: String = "",
    val pronouns: String = "",
    val languages: List<String> = emptyList(),
    val discoveryStatus: String = "active",
    val incognitoMode: Boolean = false,
    val hideName: Boolean = false,
    val bestPhotoEnabled: Boolean = true,
    val exposureCount: Long = 0L,
    val showCity: Boolean = true,
    val showLifestyle: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePhotos(): List<String> {
        if (photos.isNotEmpty()) return photos
        val fallback = photoDataUri?.takeIf { it.isNotBlank() } ?: photoKey
        return listOf(fallback)
    }

    fun publicDisplayName(): String {
        val clean = displayName.trim()
        if (clean.isEmpty()) return "F."
        return if (hideName) "${clean.first().uppercaseChar()}." else clean
    }

    fun profileStrengthItems(): List<ProfileStrengthItem> {
        val photoCount = effectivePhotos().size
        return listOf(
            ProfileStrengthItem(
                id = "core",
                title = "Basic identity & location",
                points = 15,
                tip = "Name, age verification, gender, and city",
                completed = displayName.trim().length >= 2 && city.isNotBlank()
            ),
            ProfileStrengthItem(
                id = "photos_min",
                title = "Minimum 2 photos added",
                points = 15,
                tip = "Add at least 2 photos (${photoCount}/2)",
                completed = photoCount >= 2
            ),
            ProfileStrengthItem(
                id = "photos_strong",
                title = "4+ photos for better matches",
                points = 10,
                tip = "Add ${(4 - photoCount).coerceAtLeast(1)} more photo(s) to reach 4/6",
                completed = photoCount >= 4
            ),
            ProfileStrengthItem(
                id = "bio",
                title = "Short bio written",
                points = 10,
                tip = "Write a short, punchy bio about yourself",
                completed = bio.isNotBlank()
            ),
            ProfileStrengthItem(
                id = "interests",
                title = "At least 3 interests selected",
                points = 10,
                tip = "Pick ${(3 - interests.size).coerceAtLeast(1)} more interest(s) (${interests.size}/3)",
                completed = interests.size >= 3
            ),
            ProfileStrengthItem(
                id = "prompts",
                title = "At least 1 prompt answered",
                points = 10,
                tip = "Answer a prompt so matches have an easy conversation starter",
                completed = prompts.isNotEmpty()
            ),
            ProfileStrengthItem(
                id = "causes_qualities",
                title = "Causes or valued qualities",
                points = 10,
                tip = "Add a cause you care about or qualities you value",
                completed = causes.isNotEmpty() || valuedQualities.isNotEmpty()
            ),
            ProfileStrengthItem(
                id = "work_edu",
                title = "Work or education added",
                points = 5,
                tip = "Add your job/work or college/education",
                completed = work.isNotBlank() || education.isNotBlank()
            ),
            ProfileStrengthItem(
                id = "lifestyle_basics",
                title = "Height & everyday habits",
                points = 5,
                tip = "Add height, exercise, drinking, or smoking preferences",
                completed = heightCm > 0 || exercise.isNotBlank() || drinking.isNotBlank() || smoking.isNotBlank()
            ),
            ProfileStrengthItem(
                id = "languages_roots",
                title = "Languages, pronouns, or hometown",
                points = 5,
                tip = "Add languages you speak, pronouns, or your hometown",
                completed = languages.isNotEmpty() || pronouns.isNotBlank() || hometown.isNotBlank()
            ),
            ProfileStrengthItem(
                id = "values_more",
                title = "Star sign, family plans, or beliefs",
                points = 5,
                tip = "Fill in kids, religion, politics, or star sign",
                completed = religion.isNotBlank() || kids.isNotBlank() || politics.isNotBlank() || starSign.isNotBlank()
            )
        )
    }

    fun profileStrengthPercent(): Int {
        return profileStrengthItems()
            .filter { it.completed }
            .sumOf { it.points }
            .coerceIn(0, 100)
    }
}

data class ProfileStrengthItem(
    val id: String,
    val title: String,
    val points: Int,
    val tip: String,
    val completed: Boolean
)

@Keep
@IgnoreExtraProperties
data class DiscoveryDecision(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val decision: String = "pass",
    val compatibilityScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IncomingLike(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderName: String = "",
    val senderAge: Long = 25L,
    val senderCity: String = "Bengaluru, IN",
    val senderBio: String = "",
    val senderPhotoKey: String = "initials",
    val senderIntention: String = "Long-term relationship",
    val senderInterests: List<String> = emptyList(),
    val compatibilityScore: Long = 0L,
    val compatibilityReasons: List<String> = emptyList(),
    val status: String = "pending",
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MutualMatch(
    @DocumentId val id: String = "",
    val userOneId: String = "",
    val userOneName: String = "",
    val userOnePhotoKey: String = "initials",
    val userTwoId: String = "",
    val userTwoName: String = "",
    val userTwoPhotoKey: String = "initials",
    val participantUids: List<String> = emptyList(),
    val compatibilityScore: Long = 0L,
    val compatibilitySummary: String = "",
    val status: String = "active",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun partnerId(myUid: String): String = if (userOneId == myUid) userTwoId else userOneId
    fun partnerName(myUid: String): String = if (userOneId == myUid) userTwoName else userOneName
    fun partnerPhotoKey(myUid: String): String = if (userOneId == myUid) userTwoPhotoKey else userOnePhotoKey
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBlock(
    @DocumentId val id: String = "",
    val blockedUserId: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reportedUserId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "submitted",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CityCoord(val name: String, val lat: Double, val lon: Double)

object FairMatchConstants {
    const val MAX_ACTIVE_INBOX = 20
    const val LIKE_EXPIRY_HOURS = 48L
    const val LIKE_EXPIRY_MILLIS = LIKE_EXPIRY_HOURS * 3600L * 1000L
    const val DAILY_TARGET_POINTS = 10
    const val POINTS_PER_INTERACTION = 2
    const val MIN_ADULT_BIRTH_YEAR = 1920
    const val MAX_ADULT_BIRTH_YEAR = 2008 // 18+ as of 2026
    const val MIN_PHOTOS = 2
    const val MAX_PHOTOS = 6
    const val MIN_DISTANCE_KM = 10
    const val MAX_DISTANCE_KM = 200

    val CITIES = listOf(
        CityCoord("Bengaluru, IN", 12.9716, 77.5946),
        CityCoord("Mumbai, IN", 19.0760, 72.8777),
        CityCoord("Delhi NCR, IN", 28.6139, 77.2090),
        CityCoord("Pune, IN", 18.5204, 73.8567),
        CityCoord("Hyderabad, IN", 17.3850, 78.4867),
        CityCoord("Chennai, IN", 13.0827, 80.2707),
        CityCoord("Kolkata, IN", 22.5726, 88.3639),
        CityCoord("Jaipur, IN", 26.9124, 75.7873),
        CityCoord("Bhandara, IN", 21.1667, 79.6500),
        CityCoord("Nagpur, IN", 21.1458, 79.0882),
        CityCoord("Ahmedabad, IN", 23.0225, 72.5714),
        CityCoord("Kochi, IN", 9.9312, 76.2673)
    )

    val GENDERS = listOf("Woman", "Man", "Non-binary")

    val INTENTIONS = listOf(
        "Long-term relationship",
        "Meaningful dating",
        "Life partner",
        "Open to seeing where things go"
    )

    val INTERESTS = listOf(
        "Baking", "Coffee", "Foodie", "Wine", "Exploring new cities",
        "Travelling", "Hiking & Treks", "Books & Indie Lit", "Cooking",
        "Fitness & Yoga", "Live Music", "Cinema & Art", "Photography",
        "Board Games", "Running", "Tech & Design", "Volunteering", "Pets"
    )

    val CAUSES = listOf(
        "Mental health awareness", "Sustainability", "Animal welfare",
        "Education access", "Climate action", "Arts & culture",
        "Community volunteering", "Equality & inclusion"
    )

    val VALUED_QUALITIES = listOf(
        "Emotional maturity", "Kindness", "Curiosity", "Honesty",
        "Sense of humour", "Ambition", "Consistency", "Empathy", "Calmness"
    )

    val PROMPT_QUESTIONS = listOf(
        "Together, we could...",
        "A Sunday with me looks like...",
        "The way to win me over is...",
        "Two truths and a lie...",
        "Something I value deeply is...",
        "We'll get along if...",
        "My most controversial food opinion is...",
        "A non-negotiable for me is...",
        "The quickest way to make me laugh is...",
        "A place in India everyone should visit once...",
        "I'm weirdly good at...",
        "My ideal first date looks like...",
        "Ask me about the time I...",
        "Green flags I always notice...",
        "Currently obsessed with...",
        "Chai, filter coffee, or cold brew — and why?",
        "What I'm looking for in my next chapter...",
        "Unpopular opinion I'll defend forever...",
        "A book, film, or album that changed my perspective...",
        "You should message me if...",
        "My friends would describe me as...",
        "Best travel memory so far...",
        "What makes me feel most at home...",
        "One skill I'm trying to learn this year...",
        "Late-night conversation topic I love...",
        "My go-to comfort meal after a long week...",
        "I feel most energized when...",
        "A small daily ritual I never skip...",
        "Something on my bucket list...",
        "Tell me your best...",
        "If we were on a road trip, I'd be in charge of...",
        "Biggest lesson dating has taught me...",
        "What honesty in a relationship means to me...",
        "If you want to impress my inner nerd...",
        "Rainy evening plan: stay in or go out?",
        "A cause or community that matters to me..."
    )

    val LIFESTYLES = listOf(
        "Active & Outdoors",
        "Balanced & Mindful",
        "Social & Cultural",
        "Homebody & Creative"
    )

    val PERSONALITIES = listOf(
        "Warm & Empathetic",
        "Curious & Analytical",
        "Calm & Grounded",
        "Playful & Spontaneous"
    )

    val COMMUNICATIONS = listOf(
        "Thoughtful daily check-ins",
        "Deep evening chats",
        "Voice/text & quick meetups",
        "Slow & intentional"
    )

    val EXERCISE_OPTIONS = listOf("Active", "Sometimes", "Almost never")
    val STAR_SIGNS = listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
    val EDUCATION_LEVELS = listOf("Undergraduate", "Graduate", "Postgraduate", "Doctorate", "Trade / Diploma")
    val DRINKING_OPTIONS = listOf("I'm sober", "Socially", "Rarely", "Frequently")
    val SMOKING_OPTIONS = listOf("No, I don't smoke", "Socially", "Trying to quit", "Yes")
    val KIDS_OPTIONS = listOf("Want someday", "Don't want", "Not sure", "Open to kids")
    val HAVE_KIDS_OPTIONS = listOf("Don't have kids", "Have kids")
    val RELIGIONS = listOf("Hindu", "Muslim", "Christian", "Sikh", "Buddhist", "Jain", "Spiritual", "Agnostic", "Atheist", "Prefer not to say")
    val POLITICS_OPTIONS = listOf("Moderate", "Liberal", "Conservative", "Apolitical", "Prefer not to say")
    val PRONOUNS_OPTIONS = listOf("she/her", "he/him", "they/them", "she/they", "he/they")
    val LANGUAGES = listOf(
        // Major Indian & Regional Languages
        "English", "Hindi", "Marathi", "Bengali", "Telugu", "Tamil",
        "Gujarati", "Urdu", "Kannada", "Malayalam", "Odia", "Punjabi",
        "Assamese", "Maithili", "Konkani", "Sindhi", "Kashmiri", "Nepali",
        "Manipuri (Meitei)", "Santali", "Dogri", "Bodo", "Sanskrit",
        "Bhojpuri", "Rajasthani", "Marwari", "Haryanvi", "Tulu", "Kodava",
        "Garhwali", "Kumaoni", "Chhattisgarhi", "Pahari", "Mizo", "Khasi",
        // Global & International Languages
        "Spanish", "French", "German", "Italian", "Portuguese",
        "Mandarin Chinese", "Cantonese", "Japanese", "Korean",
        "Arabic", "Persian (Farsi)", "Turkish", "Russian", "Ukrainian",
        "Dutch", "Swedish", "Norwegian", "Danish", "Polish", "Greek",
        "Hebrew", "Thai", "Vietnamese", "Indonesian", "Malay",
        "Filipino (Tagalog)", "Sinhala", "Swahili", "Sign Language (ISL/ASL)"
    )

    val REPORT_REASONS = listOf(
        "Inappropriate behaviour",
        "Harassment or disrespect",
        "Suspected spam or fake profile",
        "Underage concern",
        "Off-platform solicitation"
    )

    val PRESET_AVATARS = listOf(
        "avatar_meera" to "Sunlit Cafe",
        "avatar_arjun" to "Coastal Walk",
        "avatar_kavya" to "Art Gallery"
    )
}
