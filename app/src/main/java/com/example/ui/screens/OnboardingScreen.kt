package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FairMatchConstants
import com.example.domain.CompatibilityAndFairnessEngine
import com.example.ui.components.GpsDetectCityButton
import com.example.ui.components.PhotoGridEditor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    email: String,
    initialDisplayName: String,
    isSaving: Boolean,
    onSignOut: () -> Unit,
    onComplete: (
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
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by rememberSaveable { mutableIntStateOf(0) }

    var displayName by rememberSaveable { mutableStateOf(initialDisplayName.take(40)) }
    var birthYearInput by rememberSaveable { mutableStateOf("1998") }
    var selectedGender by rememberSaveable { mutableStateOf(FairMatchConstants.GENDERS.first()) }
    var selectedCity by rememberSaveable { mutableStateOf(FairMatchConstants.CITIES.first().name) }
    var selectedLat by rememberSaveable { mutableDoubleStateOf(FairMatchConstants.CITIES.first().lat) }
    var selectedLon by rememberSaveable { mutableDoubleStateOf(FairMatchConstants.CITIES.first().lon) }
    var customCityInput by rememberSaveable { mutableStateOf("") }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    var bio by rememberSaveable { mutableStateOf("") }
    var selectedPhotos by remember { mutableStateOf<List<String>>(emptyList()) }

    var selectedIntention by rememberSaveable { mutableStateOf(FairMatchConstants.INTENTIONS.first()) }
    var selectedInterests by rememberSaveable { mutableStateOf(listOf("Travelling", "Coffee")) }
    var selectedLifestyle by rememberSaveable { mutableStateOf(FairMatchConstants.LIFESTYLES[1]) }
    var selectedPersonality by rememberSaveable { mutableStateOf(FairMatchConstants.PERSONALITIES[0]) }
    var selectedCommunication by rememberSaveable { mutableStateOf(FairMatchConstants.COMMUNICATIONS[0]) }

    var ageRangeStart by rememberSaveable { mutableFloatStateOf(22f) }
    var ageRangeEnd by rememberSaveable { mutableFloatStateOf(34f) }
    var distanceKm by rememberSaveable { mutableFloatStateOf(50f) }
    var preferredGenders by rememberSaveable { mutableStateOf(FairMatchConstants.GENDERS) }
    var validationError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = step > 0) {
        step -= 1
        validationError = null
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    IconButton(onClick = { step -= 1; validationError = null }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous step"
                        )
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
                Text(
                    text = "Step ${step + 1} of 3",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onSignOut) {
                    Text("Sign out")
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (step) {
                    0 -> {
                        Text(
                            text = "Tell us who you are",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "FairMatch is strictly for adults aged 18+. Your birth year stays private.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(40); validationError = null },
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )

                        OutlinedTextField(
                            value = birthYearInput,
                            onValueChange = {
                                birthYearInput = it.filter { ch -> ch.isDigit() }.take(4)
                                validationError = null
                            },
                            label = { Text("Birth year (e.g. 1998 — must be 18+)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_birth_year_input")
                        )

                        Text("Identity", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FairMatchConstants.GENDERS.forEach { gender ->
                                FilterChip(
                                    selected = selectedGender == gender,
                                    onClick = { selectedGender = gender },
                                    label = { Text(gender) }
                                )
                            }
                        }

                        Text("Discovery City (GPS or Manual)", style = MaterialTheme.typography.titleSmall)
                        GpsDetectCityButton(
                            onLocationDetected = { cityLabel, lat, lon ->
                                selectedCity = cityLabel
                                selectedLat = lat
                                selectedLon = lon
                                customCityInput = ""
                                gpsStatus = "Detected via GPS: $cityLabel"
                            },
                            onError = { err -> gpsStatus = err }
                        )
                        if (gpsStatus != null) {
                            Text(
                                text = gpsStatus.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Text(
                            text = "Selected city: $selectedCity",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FairMatchConstants.CITIES.forEach { city ->
                                FilterChip(
                                    selected = selectedCity.equals(city.name, ignoreCase = true),
                                    onClick = {
                                        selectedCity = city.name
                                        selectedLat = city.lat
                                        selectedLon = city.lon
                                        customCityInput = ""
                                    },
                                    label = { Text(city.name) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = customCityInput,
                            onValueChange = {
                                customCityInput = it.take(50)
                                if (customCityInput.trim().length >= 2) {
                                    selectedCity = customCityInput.trim()
                                    val coords = CompatibilityAndFairnessEngine.coordsForCity(selectedCity)
                                    selectedLat = coords.first
                                    selectedLon = coords.second
                                }
                            },
                            label = { Text("Or type your city") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    1 -> {
                        Text(
                            text = "Your photos & intro",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Add between ${FairMatchConstants.MIN_PHOTOS} and ${FairMatchConstants.MAX_PHOTOS} photos so matches get a genuine sense of you.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        PhotoGridEditor(
                            photos = selectedPhotos,
                            displayName = displayName,
                            onPhotosChanged = { updated ->
                                selectedPhotos = updated
                                validationError = null
                            }
                        )

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it.take(400) },
                            label = { Text("Short bio (what makes a great Sunday?)") },
                            minLines = 3,
                            maxLines = 5,
                            supportingText = { Text("${bio.length}/400") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_bio_input")
                        )
                    }

                    2 -> {
                        Text(
                            text = "Compatibility & radius",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "We weigh intentions (25%), interests (20%), personality (20%), lifestyle (15%), communication (10%), and distance (10%).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text("Relationship Intention (25% weight)", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FairMatchConstants.INTENTIONS.forEach { intention ->
                                FilterChip(
                                    selected = selectedIntention == intention,
                                    onClick = { selectedIntention = intention },
                                    label = { Text(intention) }
                                )
                            }
                        }

                        Text("Interests (Pick 1–6)", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FairMatchConstants.INTERESTS.forEach { interest ->
                                val isSelected = interest in selectedInterests
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedInterests = if (isSelected && selectedInterests.size > 1) {
                                            selectedInterests - interest
                                        } else if (!isSelected && selectedInterests.size < 6) {
                                            selectedInterests + interest
                                        } else {
                                            selectedInterests
                                        }
                                    },
                                    label = { Text(interest) },
                                    leadingIcon = if (isSelected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }

                        Text("Lifestyle (15% weight)", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FairMatchConstants.LIFESTYLES.forEach { item ->
                                FilterChip(
                                    selected = selectedLifestyle == item,
                                    onClick = { selectedLifestyle = item },
                                    label = { Text(item) }
                                )
                            }
                        }

                        Text("Personality Style (20% weight)", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FairMatchConstants.PERSONALITIES.forEach { item ->
                                FilterChip(
                                    selected = selectedPersonality == item,
                                    onClick = { selectedPersonality = item },
                                    label = { Text(item) }
                                )
                            }
                        }

                        Text("Communication Rhythm (10% weight)", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FairMatchConstants.COMMUNICATIONS.forEach { item ->
                                FilterChip(
                                    selected = selectedCommunication == item,
                                    onClick = { selectedCommunication = item },
                                    label = { Text(item) }
                                )
                            }
                        }

                        Text(
                            "Preferred Match Age: ${ageRangeStart.roundToInt()} – ${ageRangeEnd.roundToInt()}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        RangeSlider(
                            value = ageRangeStart..ageRangeEnd,
                            onValueChange = { range ->
                                ageRangeStart = range.start
                                ageRangeEnd = range.endInclusive
                            },
                            valueRange = 18f..60f
                        )

                        Text(
                            "Discovery Radius: ${distanceKm.roundToInt()} km (10–200 km)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = distanceKm,
                            onValueChange = { distanceKm = it },
                            valueRange = FairMatchConstants.MIN_DISTANCE_KM.toFloat()..FairMatchConstants.MAX_DISTANCE_KM.toFloat()
                        )

                        Text("Interested in meeting", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FairMatchConstants.GENDERS.forEach { g ->
                                val active = g in preferredGenders
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        preferredGenders = if (active && preferredGenders.size > 1) {
                                            preferredGenders - g
                                        } else if (!active) {
                                            preferredGenders + g
                                        } else preferredGenders
                                    },
                                    label = { Text(g) }
                                )
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    when (step) {
                        0 -> {
                            val year = birthYearInput.toIntOrNull()
                            if (displayName.trim().length < 2) {
                                validationError = "Please enter a display name (at least 2 characters)."
                            } else if (year == null || year !in FairMatchConstants.MIN_ADULT_BIRTH_YEAR..FairMatchConstants.MAX_ADULT_BIRTH_YEAR) {
                                validationError = "FairMatch is strictly for adults 18+ (birth year ${FairMatchConstants.MIN_ADULT_BIRTH_YEAR}–${FairMatchConstants.MAX_ADULT_BIRTH_YEAR})."
                            } else if (selectedCity.trim().length < 2) {
                                validationError = "Please choose or detect your city."
                            } else {
                                validationError = null
                                step = 1
                            }
                        }
                        1 -> {
                            if (selectedPhotos.size < FairMatchConstants.MIN_PHOTOS) {
                                validationError = "At least ${FairMatchConstants.MIN_PHOTOS} photos are compulsory before continuing."
                            } else {
                                validationError = null
                                step = 2
                            }
                        }
                        else -> {
                            val year = birthYearInput.toIntOrNull() ?: 1998
                            onComplete(
                                year,
                                displayName.trim(),
                                selectedGender,
                                selectedCity.trim(),
                                selectedLat,
                                selectedLon,
                                bio.trim(),
                                selectedPhotos,
                                selectedIntention,
                                selectedInterests,
                                selectedLifestyle,
                                selectedPersonality,
                                selectedCommunication,
                                ageRangeStart.roundToInt(),
                                ageRangeEnd.roundToInt(),
                                distanceKm.roundToInt().coerceIn(FairMatchConstants.MIN_DISTANCE_KM, FairMatchConstants.MAX_DISTANCE_KM),
                                preferredGenders
                            )
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_continue_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(if (step < 2) "Continue" else "Enter FairMatch")
                }
            }
        }
    }
}
