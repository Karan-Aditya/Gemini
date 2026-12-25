package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DiscoveryProfile
import com.example.data.FairMatchConstants
import com.example.data.PreferencesUpdateInput
import com.example.data.PrivateUser
import com.example.data.ProfileUpdateInput
import com.example.ui.components.CityLocationDialog
import com.example.ui.components.ProfilePhotoView
import kotlin.math.roundToInt

private enum class SettingsInfoModal { NONE, NOTIFICATIONS, LEGAL, HELP, SECURITY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndSettingsScreen(
    privateUser: PrivateUser,
    profile: DiscoveryProfile,
    isSaving: Boolean,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onUpdateProfile: (ProfileUpdateInput, () -> Unit) -> Unit,
    onSavePreferences: (PreferencesUpdateInput, String?) -> Unit,
    onResetPasses: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFullEditor by remember { mutableStateOf(false) }
    var showCurrentLocationDialog by remember { mutableStateOf(false) }
    var showTravelDialog by remember { mutableStateOf(false) }
    var infoModal by remember { mutableStateOf(SettingsInfoModal.NONE) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var paused by remember(privateUser.discoveryPaused) { mutableStateOf(privateUser.discoveryPaused) }
    var incognito by remember(privateUser.incognitoMode) { mutableStateOf(privateUser.incognitoMode) }
    var hideName by remember(privateUser.hideName) { mutableStateOf(privateUser.hideName) }
    var autoBestPhoto by remember(privateUser.autoBestPhoto) { mutableStateOf(privateUser.autoBestPhoto) }
    var showCity by remember(privateUser.showExactCity) { mutableStateOf(privateUser.showExactCity) }
    var showLifestyle by remember(privateUser.showLifestyleDetails) { mutableStateOf(privateUser.showLifestyleDetails) }
    var travelCity by remember(privateUser.travelCity) { mutableStateOf(privateUser.travelCity) }
    var city by remember(profile.city) { mutableStateOf(profile.city) }
    var lat by remember(privateUser.latitude, profile.latitude) {
        mutableDoubleStateOf(if (privateUser.latitude != 0.0) privateUser.latitude else profile.latitude)
    }
    var lon by remember(privateUser.longitude, profile.longitude) {
        mutableDoubleStateOf(if (privateUser.longitude != 0.0) privateUser.longitude else profile.longitude)
    }
    var ageMin by remember(privateUser.preferredAgeMin) { mutableFloatStateOf(privateUser.preferredAgeMin.toFloat()) }
    var ageMax by remember(privateUser.preferredAgeMax) { mutableFloatStateOf(privateUser.preferredAgeMax.toFloat()) }
    var distKm by remember(privateUser.preferredDistanceKm) {
        mutableFloatStateOf(
            privateUser.preferredDistanceKm
                .coerceIn(FairMatchConstants.MIN_DISTANCE_KM.toLong(), FairMatchConstants.MAX_DISTANCE_KM.toLong())
                .toFloat()
        )
    }
    var prefGenders by remember(privateUser.preferredGenders) { mutableStateOf(privateUser.preferredGenders) }

    fun currentPrefsInput(
        newPaused: Boolean = paused,
        newIncognito: Boolean = incognito,
        newHideName: Boolean = hideName,
        newBestPhoto: Boolean = autoBestPhoto,
        newShowCity: Boolean = showCity,
        newShowLifestyle: Boolean = showLifestyle,
        newTravelCity: String = travelCity,
        newCity: String = city,
        newLat: Double = lat,
        newLon: Double = lon
    ) = PreferencesUpdateInput(
        discoveryPaused = newPaused,
        incognitoMode = newIncognito,
        hideName = newHideName,
        autoBestPhoto = newBestPhoto,
        showExactCity = newShowCity,
        showLifestyleDetails = newShowLifestyle,
        travelCity = newTravelCity,
        city = newCity,
        latitude = newLat,
        longitude = newLon,
        preferredAgeMin = ageMin.roundToInt(),
        preferredAgeMax = ageMax.roundToInt(),
        preferredDistanceKm = distKm.roundToInt().coerceIn(FairMatchConstants.MIN_DISTANCE_KM, FairMatchConstants.MAX_DISTANCE_KM),
        preferredGenders = prefGenders
    )

    if (showFullEditor) {
        ProfileEditorScreen(
            profile = profile,
            isSaving = isSaving,
            onSave = { input ->
                onUpdateProfile(input) {
                    showFullEditor = false
                }
            },
            onBack = { showFullEditor = false },
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Overview Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ProfilePhotoView(
                            photoKey = profile.effectivePhotos().firstOrNull() ?: profile.photoKey,
                            photoDataUri = profile.photoDataUri,
                            displayName = profile.displayName,
                            modifier = Modifier.size(72.dp),
                            cornerRadius = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${profile.publicDisplayName()}, ${profile.age}",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${profile.city} • ${profile.profileStrengthPercent()}% complete",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${profile.effectivePhotos().size}/6 photos • Impressions: ${profile.exposureCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    if (profile.bio.isNotBlank()) {
                        Text(text = profile.bio, style = MaterialTheme.typography.bodyMedium)
                    }

                    val nextBoost = remember(profile) {
                        profile.profileStrengthItems().firstOrNull { !it.completed }
                    }
                    if (nextBoost != null) {
                        Text(
                            text = "To reach 100%: ${nextBoost.title} (+${nextBoost.points}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = { showFullEditor = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Edit Profile & Photos (${profile.profileStrengthPercent()}%)")
                    }
                }
            }

            // Settings Privacy & Modes (matching reference screenshot)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Settings", style = MaterialTheme.typography.titleMedium)

                    SwitchRow(
                        title = "Dark mode",
                        subtitle = if (isDarkMode) "Dark theme enabled — tap to switch to Light mode." else "Light theme enabled — tap to switch to Dark mode.",
                        checked = isDarkMode,
                        testTag = "dark_mode_switch",
                        onCheckedChange = onToggleDarkMode
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Snooze mode",
                        subtitle = "Hide your profile temporarily without losing any connections or chats.",
                        checked = paused,
                        testTag = "snooze_mode_switch",
                        onCheckedChange = { v ->
                            paused = v
                            onSavePreferences(
                                currentPrefsInput(newPaused = v),
                                if (v) "Snooze mode enabled" else "Discovery resumed"
                            )
                        }
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Incognito Mode",
                        subtitle = "Only people you've liked already, or like later, will see your profile.",
                        checked = incognito,
                        testTag = "incognito_mode_switch",
                        onCheckedChange = { v ->
                            incognito = v
                            onSavePreferences(
                                currentPrefsInput(newIncognito = v),
                                if (v) "Incognito Mode enabled" else "Incognito Mode disabled"
                            )
                        }
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Hide my name",
                        subtitle = "Enabling this will show only your first initial (${profile.displayName.firstOrNull()?.uppercaseChar() ?: 'F'}.) to other users.",
                        checked = hideName,
                        testTag = "hide_name_switch",
                        onCheckedChange = { v ->
                            hideName = v
                            onSavePreferences(
                                currentPrefsInput(newHideName = v),
                                if (v) "Name hidden (showing initial only)" else "Full display name shown"
                            )
                        }
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Best Photo",
                        subtitle = "Automatically showcase your highest-engagement lead photo.",
                        checked = autoBestPhoto,
                        testTag = "best_photo_switch",
                        onCheckedChange = { v ->
                            autoBestPhoto = v
                            onSavePreferences(currentPrefsInput(newBestPhoto = v), "Best Photo updated")
                        }
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Show city on profile card",
                        subtitle = "Distance weighting still respects your radius privately.",
                        checked = showCity,
                        testTag = "show_city_switch",
                        onCheckedChange = { v ->
                            showCity = v
                            onSavePreferences(currentPrefsInput(newShowCity = v), null)
                        }
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Show lifestyle & communication style",
                        subtitle = "Share your everyday rhythm openly on your card.",
                        checked = showLifestyle,
                        testTag = "show_lifestyle_switch",
                        onCheckedChange = { v ->
                            showLifestyle = v
                            onSavePreferences(currentPrefsInput(newShowLifestyle = v), null)
                        }
                    )
                }
            }

            // Location & Travel (matching reference screenshot)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        text = "Location",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    SettingsActionRow(
                        icon = Icons.Outlined.LocationOn,
                        title = "Current location",
                        trailing = city,
                        testTag = "settings_current_location_row",
                        onClick = { showCurrentLocationDialog = true }
                    )
                    HorizontalDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.FlightTakeoff,
                        title = "Travel",
                        trailing = travelCity.ifBlank { "Off" },
                        testTag = "settings_travel_row",
                        onClick = { showTravelDialog = true }
                    )
                    Text(
                        text = "Change your location to connect with people in other cities.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Discovery Radius (10–200 km) & Preferences
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Discovery Preferences", style = MaterialTheme.typography.titleMedium)
                    Text("Age range: ${ageMin.roundToInt()} – ${ageMax.roundToInt()}", style = MaterialTheme.typography.bodyMedium)
                    RangeSlider(
                        value = ageMin..ageMax,
                        onValueChange = { range ->
                            ageMin = range.start
                            ageMax = range.endInclusive
                        },
                        valueRange = 18f..60f
                    )
                    Text(
                        text = "Discovery radius: ${distKm.roundToInt()} km (10–200 km)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = distKm,
                        onValueChange = { distKm = it },
                        valueRange = FairMatchConstants.MIN_DISTANCE_KM.toFloat()..FairMatchConstants.MAX_DISTANCE_KM.toFloat()
                    )
                    Text("Interested in", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FairMatchConstants.GENDERS.forEach { g ->
                            val selected = g in prefGenders
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    prefGenders = if (selected && prefGenders.size > 1) {
                                        prefGenders - g
                                    } else if (!selected) {
                                        prefGenders + g
                                    } else prefGenders
                                },
                                label = { Text(g) }
                            )
                        }
                    }

                    Button(
                        onClick = { onSavePreferences(currentPrefsInput(), "Discovery preferences saved") },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_preferences_button")
                    ) {
                        Text("Save Discovery Preferences")
                    }
                }
            }

            // Notifications, Legal, Help, Security & Privacy + Revisit Passes + Log out + Delete account
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsActionRow(Icons.Outlined.Notifications, "Notification settings", "", "settings_notifications_row") {
                        infoModal = SettingsInfoModal.NOTIFICATIONS
                    }
                    HorizontalDivider()
                    SettingsActionRow(Icons.Outlined.Policy, "Legal information", "", "settings_legal_row") {
                        infoModal = SettingsInfoModal.LEGAL
                    }
                    HorizontalDivider()
                    SettingsActionRow(Icons.AutoMirrored.Outlined.HelpOutline, "Get help", "", "settings_help_row") {
                        infoModal = SettingsInfoModal.HELP
                    }
                    HorizontalDivider()
                    SettingsActionRow(Icons.Outlined.Security, "Security and Privacy", "", "settings_security_row") {
                        infoModal = SettingsInfoModal.SECURITY
                    }
                }
            }

            OutlinedButton(
                onClick = onResetPasses,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Revisit Previously Passed Profiles")
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Log out (${privateUser.email.ifBlank { "Google Account" }})")
            }

            TextButton(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_account_button")
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete account")
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCurrentLocationDialog) {
        CityLocationDialog(
            title = "Current location",
            subtitle = "Use device GPS or choose your city manually.",
            initialCity = city,
            initialLat = lat,
            initialLon = lon,
            showGpsButton = true,
            onConfirm = { newCity, newLat, newLon ->
                city = newCity
                lat = newLat
                lon = newLon
                travelCity = ""
                showCurrentLocationDialog = false
                onSavePreferences(
                    currentPrefsInput(newTravelCity = "", newCity = newCity, newLat = newLat, newLon = newLon),
                    "Current location updated to $newCity"
                )
            },
            onDismiss = { showCurrentLocationDialog = false }
        )
    }

    if (showTravelDialog) {
        CityLocationDialog(
            title = "Travel mode",
            subtitle = "Temporarily discover people in another city within 10–200 km.",
            initialCity = travelCity.ifBlank { city },
            initialLat = lat,
            initialLon = lon,
            showGpsButton = false,
            allowClearTravel = travelCity.isNotBlank(),
            onConfirm = { newCity, newLat, newLon ->
                travelCity = newCity
                city = newCity
                lat = newLat
                lon = newLon
                showTravelDialog = false
                onSavePreferences(
                    currentPrefsInput(newTravelCity = newCity, newCity = newCity, newLat = newLat, newLon = newLon),
                    "Travel mode set to $newCity"
                )
            },
            onClearTravel = {
                travelCity = ""
                showTravelDialog = false
                onSavePreferences(
                    currentPrefsInput(newTravelCity = "", newCity = city, newLat = lat, newLon = lon),
                    "Returned to home location"
                )
            },
            onDismiss = { showTravelDialog = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete FairMatch account?") },
            text = {
                Text(
                    "This permanently deletes your profile, preferences, and discovery history from FairMatch and signs you out.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    when (infoModal) {
        SettingsInfoModal.NONE -> Unit
        SettingsInfoModal.NOTIFICATIONS -> InfoModalDialog(
            title = "Notification settings",
            bullets = listOf(
                "Incoming likes queue alerts respect the 20-slot calm inbox and 48-hour expiry window.",
                "Mutual matches and new messages appear immediately in your Likes & Matches tabs."
            ),
            onDismiss = { infoModal = SettingsInfoModal.NONE }
        )
        SettingsInfoModal.LEGAL -> InfoModalDialog(
            title = "FairMatch Trust & Legal Charter",
            bullets = listOf(
                "Adults 18+ only. Birth year verification is mandatory and private.",
                "No fake likes, synthetic matches, or paywalled incoming-like reveals.",
                "You can unmatch, block, report, or delete your account anytime."
            ),
            onDismiss = { infoModal = SettingsInfoModal.NONE }
        )
        SettingsInfoModal.HELP -> InfoModalDialog(
            title = "Get help",
            bullets = listOf(
                "Discovery radius spans 10 km to 200 km from your GPS or Travel city.",
                "All profiles require 2 to 6 authentic photos before entering discovery.",
                "Need to step away? Enable Snooze mode to pause discovery with zero penalty."
            ),
            onDismiss = { infoModal = SettingsInfoModal.NONE }
        )
        SettingsInfoModal.SECURITY -> InfoModalDialog(
            title = "Security and Privacy",
            bullets = listOf(
                "In-app screenshot and screen-recording protection (FLAG_SECURE) is active across every screen.",
                "Incognito Mode hides your card from everyone except people you choose to like.",
                "Hide my name shows only your first initial on Discovery cards, Likes, and Matches."
            ),
            onDismiss = { infoModal = SettingsInfoModal.NONE }
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    trailing: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(text = title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        if (trailing.isNotBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InfoModalDialog(
    title: String,
    bullets: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bullets.forEach { bullet ->
                    Text("• $bullet", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
