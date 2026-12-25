package com.example.domain

import com.example.data.DiscoveryProfile
import com.example.data.FairMatchConstants
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class CompatibilityBreakdown(
    val totalScore: Int,
    val intentionsScore: Int,      // max 25
    val interestsScore: Int,       // max 20
    val personalityScore: Int,     // max 20
    val lifestyleScore: Int,       // max 15
    val communicationScore: Int,   // max 10
    val distanceScore: Int,        // max 10
    val distanceKm: Int,
    val reasons: List<String>,
    val fairnessRankScore: Double,
    val exposureBadge: String
)

data class RankedCandidate(
    val profile: DiscoveryProfile,
    val compatibility: CompatibilityBreakdown,
    val isPreviewSample: Boolean = false
)

object CompatibilityAndFairnessEngine {

    fun evaluate(
        viewer: DiscoveryProfile,
        candidate: DiscoveryProfile
    ): CompatibilityBreakdown {
        val reasons = mutableListOf<String>()

        // 1. Relationship Intentions (25%)
        val intentionsScore = when {
            viewer.intention == candidate.intention -> {
                reasons += "Both looking for: ${candidate.intention.lowercase()}"
                25
            }
            (viewer.intention in listOf("Long-term relationship", "Life partner") &&
                candidate.intention in listOf("Long-term relationship", "Life partner")) ||
                (viewer.intention in listOf("Meaningful dating", "Long-term relationship") &&
                    candidate.intention in listOf("Meaningful dating", "Long-term relationship")) -> {
                reasons += "Compatible relationship intentions"
                19
            }
            else -> 9
        }

        // 2. Shared Interests (20%)
        val viewerInterests = viewer.interests.map { it.lowercase() }.toSet()
        val sharedInterests = candidate.interests.filter { it.lowercase() in viewerInterests }
        val unionSize = (viewer.interests + candidate.interests).map { it.lowercase() }.toSet().size.coerceAtLeast(1)
        val interestsScore = when {
            sharedInterests.size >= 3 -> 20
            sharedInterests.size == 2 -> 16
            sharedInterests.size == 1 -> 11
            else -> ((sharedInterests.size.toDouble() / unionSize) * 20.0).roundToInt().coerceAtLeast(4)
        }
        if (sharedInterests.isNotEmpty()) {
            val preview = sharedInterests.take(2).joinToString(" & ")
            reasons += "Shared interests: $preview"
        }

        // 3. Personality Preferences (20%)
        val personalityScore = when {
            viewer.personality == candidate.personality -> {
                reasons += "Aligned ${candidate.personality.lowercase()} outlook"
                20
            }
            isComplementaryPersonality(viewer.personality, candidate.personality) -> {
                reasons += "Complementary personalities"
                16
            }
            else -> 10
        }

        // 4. Lifestyle (15%)
        val lifestyleScore = when {
            viewer.lifestyle == candidate.lifestyle -> {
                reasons += "Similar ${candidate.lifestyle.lowercase()} pace"
                15
            }
            isCompatibleLifestyle(viewer.lifestyle, candidate.lifestyle) -> 11
            else -> 6
        }

        // 5. Communication Preferences (10%)
        val communicationScore = when {
            viewer.communication == candidate.communication -> {
                reasons += "Matching communication rhythm"
                10
            }
            else -> 6
        }

        // 6. Geographic Proximity (10%)
        val distanceKm = distanceKm(
            latA = viewer.latitude,
            lonA = viewer.longitude,
            cityA = viewer.city,
            latB = candidate.latitude,
            lonB = candidate.longitude,
            cityB = candidate.city
        )
        val distanceScore = when {
            distanceKm <= 10 -> {
                reasons += "Near ${candidate.city}"
                10
            }
            distanceKm <= 50 -> 9
            distanceKm <= 120 -> 7
            distanceKm <= 200 -> 5
            else -> 3
        }

        val totalScore = (
            intentionsScore +
                interestsScore +
                personalityScore +
                lifestyleScore +
                communicationScore +
                distanceScore
            ).coerceIn(0, 100)

        // Fair Exposure Boost: profiles with fewer impressions get prioritized among comparable compatibility scores
        val fairnessBonus = 10.0 / (1.0 + ln(1.0 + candidate.exposureCount.coerceAtLeast(0L).toDouble()))
        val fairnessRankScore = totalScore.toDouble() + fairnessBonus

        val exposureBadge = when {
            candidate.exposureCount <= 3 -> "Fair Exposure • Freshly surfaced"
            fairnessBonus >= 4.0 -> "Balanced Visibility"
            else -> "High Compatibility"
        }

        if (reasons.isEmpty()) {
            reasons += "Balanced compatibility across profile factors"
        }

        return CompatibilityBreakdown(
            totalScore = totalScore,
            intentionsScore = intentionsScore,
            interestsScore = interestsScore,
            personalityScore = personalityScore,
            lifestyleScore = lifestyleScore,
            communicationScore = communicationScore,
            distanceScore = distanceScore,
            distanceKm = distanceKm,
            reasons = reasons.take(4),
            fairnessRankScore = fairnessRankScore,
            exposureBadge = exposureBadge
        )
    }

    fun rankCandidates(
        viewer: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        isPreviewSample: Boolean = false
    ): List<RankedCandidate> {
        return candidates
            .map { candidate ->
                RankedCandidate(
                    profile = candidate,
                    compatibility = evaluate(viewer, candidate),
                    isPreviewSample = isPreviewSample
                )
            }
            .sortedByDescending { it.compatibility.fairnessRankScore }
    }

    fun coordsForCity(city: String): Pair<Double, Double> {
        val clean = city.trim()
        val match = FairMatchConstants.CITIES.firstOrNull {
            it.name.equals(clean, ignoreCase = true) ||
                it.name.substringBefore(",").equals(clean.substringBefore(","), ignoreCase = true)
        }
        return if (match != null) match.lat to match.lon else 0.0 to 0.0
    }

    fun distanceKm(
        latA: Double,
        lonA: Double,
        cityA: String,
        latB: Double,
        lonB: Double,
        cityB: String
    ): Int {
        val resolvedA = if (latA != 0.0 || lonA != 0.0) latA to lonA else coordsForCity(cityA)
        val resolvedB = if (latB != 0.0 || lonB != 0.0) latB to lonB else coordsForCity(cityB)

        if (resolvedA.first == 0.0 && resolvedA.second == 0.0 &&
            resolvedB.first == 0.0 && resolvedB.second == 0.0
        ) {
            return distanceBetweenCitiesKm(cityA, cityB)
        }

        if (resolvedA.first == 0.0 || resolvedB.first == 0.0) {
            return distanceBetweenCitiesKm(cityA, cityB)
        }

        return haversineKm(resolvedA.first, resolvedA.second, resolvedB.first, resolvedB.second)
    }

    fun distanceBetweenCitiesKm(cityA: String, cityB: String): Int {
        val normA = cityA.substringBefore(",").trim()
        val normB = cityB.substringBefore(",").trim()
        if (normA.equals(normB, ignoreCase = true)) return 0
        val a = coordsForCity(cityA)
        val b = coordsForCity(cityB)
        if (a.first == 0.0 || b.first == 0.0) return 150
        return haversineKm(a.first, a.second, b.first, b.second)
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val sinLat = sin(dLat / 2.0)
        val sinLon = sin(dLon / 2.0)
        val h = sinLat * sinLat +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sinLon * sinLon
        val c = 2.0 * atan2(sqrt(h), sqrt(1.0 - h))
        return (earthRadiusKm * c).roundToInt()
    }

    private fun isComplementaryPersonality(a: String, b: String): Boolean {
        val pair = setOf(a, b)
        return pair == setOf("Warm & Empathetic", "Calm & Grounded") ||
            pair == setOf("Curious & Analytical", "Playful & Spontaneous") ||
            pair == setOf("Warm & Empathetic", "Playful & Spontaneous")
    }

    private fun isCompatibleLifestyle(a: String, b: String): Boolean {
        val pair = setOf(a, b)
        return pair == setOf("Active & Outdoors", "Balanced & Mindful") ||
            pair == setOf("Balanced & Mindful", "Social & Cultural") ||
            pair == setOf("Social & Cultural", "Homebody & Creative")
    }

    // Clearly badged walkthrough sample profiles used ONLY when a solo tester has 0 other live profiles in Firestore.
    // Zero fake likes or fake matches are ever generated.
    val walkthroughSamples: List<DiscoveryProfile> = listOf(
        DiscoveryProfile(
            userId = "sample_meera",
            displayName = "Meera",
            age = 26L,
            gender = "Woman",
            city = "Bengaluru, IN",
            latitude = 12.9716,
            longitude = 77.5946,
            bio = "Product researcher who prefers slow Sunday filter coffee, Indie bookshops in Indiranagar, and Western Ghats treks over noisy clubs.",
            photoKey = "avatar_meera",
            photos = listOf("avatar_meera", "avatar_kavya"),
            intention = "Long-term relationship",
            interests = listOf("Coffee", "Hiking & Treks", "Books & Indie Lit", "Travelling"),
            causes = listOf("Sustainability", "Mental health awareness"),
            valuedQualities = listOf("Emotional maturity", "Kindness", "Curiosity"),
            prompts = listOf("Together, we could...::Try every filter coffee spot in Indiranagar and debate our favorite books."),
            lifestyle = "Balanced & Mindful",
            personality = "Warm & Empathetic",
            communication = "Thoughtful daily check-ins",
            work = "Product Researcher",
            education = "NID Bengaluru",
            hometown = "Pune, IN",
            heightCm = 163L,
            exercise = "Active",
            starSign = "Libra",
            educationLevel = "Postgraduate",
            drinking = "Socially",
            smoking = "No, I don't smoke",
            kids = "Not sure",
            haveKids = "Don't have kids",
            religion = "Hindu",
            pronouns = "she/her",
            languages = listOf("English", "Hindi", "Marathi"),
            discoveryStatus = "active",
            exposureCount = 1L,
            showCity = true,
            showLifestyle = true
        ),
        DiscoveryProfile(
            userId = "sample_arjun",
            displayName = "Arjun",
            age = 28L,
            gender = "Man",
            city = "Mumbai, IN",
            latitude = 19.0760,
            longitude = 72.8777,
            bio = "Architect exploring coastal trails, weekend running clubs along Worli Sea Face, and experimental South Indian cooking.",
            photoKey = "avatar_arjun",
            photos = listOf("avatar_arjun", "avatar_meera"),
            intention = "Meaningful dating",
            interests = listOf("Running", "Cooking", "Photography", "Travelling"),
            causes = listOf("Climate action", "Arts & culture"),
            valuedQualities = listOf("Honesty", "Sense of humour", "Consistency"),
            prompts = listOf("A Sunday with me looks like...::Early coastal run, homemade dosa, and an evening architecture walk."),
            lifestyle = "Active & Outdoors",
            personality = "Calm & Grounded",
            communication = "Voice/text & quick meetups",
            work = "Architect",
            education = "SPA Delhi",
            hometown = "Kochi, IN",
            heightCm = 178L,
            exercise = "Active",
            starSign = "Taurus",
            educationLevel = "Graduate",
            drinking = "Rarely",
            smoking = "No, I don't smoke",
            kids = "Want someday",
            haveKids = "Don't have kids",
            pronouns = "he/him",
            languages = listOf("English", "Hindi", "Malayalam"),
            discoveryStatus = "active",
            exposureCount = 18L,
            showCity = true,
            showLifestyle = true
        ),
        DiscoveryProfile(
            userId = "sample_kavya",
            displayName = "Kavya",
            age = 25L,
            gender = "Woman",
            city = "Delhi NCR, IN",
            latitude = 28.6139,
            longitude = 77.2090,
            bio = "Curating independent photo exhibitions, collecting old vinyl, and always up for a quiet conversation over masala chai.",
            photoKey = "avatar_kavya",
            photos = listOf("avatar_kavya", "avatar_meera"),
            intention = "Long-term relationship",
            interests = listOf("Photography", "Cinema & Art", "Live Music", "Coffee"),
            causes = listOf("Arts & culture", "Education access"),
            valuedQualities = listOf("Empathy", "Curiosity", "Calmness"),
            prompts = listOf("The way to win me over is...::Bring a thoughtful playlist and genuine curiosity."),
            lifestyle = "Social & Cultural",
            personality = "Curious & Analytical",
            communication = "Deep evening chats",
            work = "Curator",
            education = "Delhi University",
            hometown = "Jaipur, IN",
            heightCm = 166L,
            exercise = "Sometimes",
            starSign = "Aquarius",
            educationLevel = "Postgraduate",
            drinking = "Socially",
            smoking = "No, I don't smoke",
            pronouns = "she/her",
            languages = listOf("English", "Hindi"),
            discoveryStatus = "active",
            exposureCount = 0L,
            showCity = true,
            showLifestyle = true
        )
    )
}
