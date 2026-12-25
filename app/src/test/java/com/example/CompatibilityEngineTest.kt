package com.example

import com.example.data.DiscoveryProfile
import com.example.data.FairMatchConstants
import com.example.domain.CompatibilityAndFairnessEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityEngineTest {

    private val viewer = DiscoveryProfile(
        userId = "viewer_1",
        displayName = "Aarav",
        age = 27L,
        gender = "Man",
        city = "Bengaluru, IN",
        latitude = 12.9716,
        longitude = 77.5946,
        photos = listOf("avatar_arjun", "avatar_meera"),
        intention = "Long-term relationship",
        interests = listOf("Travelling", "Coffee", "Hiking & Treks"),
        lifestyle = "Balanced & Mindful",
        personality = "Warm & Empathetic",
        communication = "Thoughtful daily check-ins",
        exposureCount = 5L
    )

    @Test
    fun `identical compatibility factors score 100`() {
        val breakdown = CompatibilityAndFairnessEngine.evaluate(viewer, viewer.copy(userId = "cand_1"))
        assertEquals(25, breakdown.intentionsScore)
        assertEquals(20, breakdown.interestsScore)
        assertEquals(20, breakdown.personalityScore)
        assertEquals(15, breakdown.lifestyleScore)
        assertEquals(10, breakdown.communicationScore)
        assertEquals(10, breakdown.distanceScore)
        assertEquals(100, breakdown.totalScore)
    }

    @Test
    fun `fair exposure elevates less-exposed comparable candidate`() {
        val highExposure = viewer.copy(
            userId = "user_a",
            displayName = "HighExposure",
            exposureCount = 60L
        )
        val lowExposure = viewer.copy(
            userId = "user_b",
            displayName = "LowExposure",
            communication = "Deep evening chats",
            exposureCount = 0L
        )

        val ranked = CompatibilityAndFairnessEngine.rankCandidates(
            viewer = viewer,
            candidates = listOf(highExposure, lowExposure)
        )
        assertEquals("user_b", ranked.first().profile.userId)
        assertTrue(ranked.first().compatibility.fairnessRankScore > ranked.last().compatibility.fairnessRankScore)
    }

    @Test
    fun `hide name masks to first initial and radius bounds stay 10 to 200`() {
        assertEquals("Aarav", viewer.publicDisplayName())
        assertEquals("A.", viewer.copy(hideName = true).publicDisplayName())
        assertEquals(2, FairMatchConstants.MIN_PHOTOS)
        assertEquals(6, FairMatchConstants.MAX_PHOTOS)
        assertEquals(10, FairMatchConstants.MIN_DISTANCE_KM)
        assertEquals(200, FairMatchConstants.MAX_DISTANCE_KM)
    }

    @Test
    fun `gps coordinates compute realistic distance between Pune and Mumbai under 200km`() {
        val km = CompatibilityAndFairnessEngine.distanceKm(
            latA = 19.0760,
            lonA = 72.8777,
            cityA = "Mumbai, IN",
            latB = 18.5204,
            lonB = 73.8567,
            cityB = "Pune, IN"
        )
        assertTrue("Expected distance ~118 km, got $km", km in 100..150)
    }

    @Test
    fun `profile strength sums cleanly to 100 and surfaces lagging items when incomplete`() {
        val items = viewer.profileStrengthItems()
        assertEquals(100, items.sumOf { it.points })
        assertTrue(viewer.profileStrengthPercent() < 100)
        assertTrue(items.any { !it.completed && it.id == "bio" })

        val fullProfile = viewer.copy(
            photos = listOf("a", "b", "c", "d"),
            bio = "Love coffee, long trails, and indie music.",
            causes = listOf("Mental health"),
            prompts = listOf("Together, we could :: Road trip across Coorg"),
            work = "Product Designer",
            heightCm = 175L,
            languages = listOf("English", "Hindi", "Kannada"),
            religion = "Spiritual"
        )
        assertEquals(100, fullProfile.profileStrengthPercent())
        assertTrue(fullProfile.profileStrengthItems().all { it.completed })
    }

    @Test
    fun `expanded prompts and languages libraries are populated`() {
        assertTrue(FairMatchConstants.PROMPT_QUESTIONS.size >= 30)
        assertTrue(FairMatchConstants.LANGUAGES.size >= 50)
    }
}
