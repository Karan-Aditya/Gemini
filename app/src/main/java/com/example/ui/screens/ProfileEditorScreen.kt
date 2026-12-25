package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SmokeFree
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.WineBar
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.ProfileStrengthItem
import com.example.data.ProfileUpdateInput
import com.example.ui.components.CityLocationDialog
import com.example.ui.components.PhotoGridEditor

private enum class EditorDialog {
    NONE, STRENGTH_CHECKLIST, INTERESTS, CAUSES, QUALITIES, PROMPT, WORK, EDUCATION, GENDER,
    LOCATION, HOMETOWN, HEIGHT, EXERCISE, STAR_SIGN, EDU_LEVEL, DRINKING, SMOKING,
    LOOKING_FOR, KIDS, HAVE_KIDS, RELIGION, POLITICS, PRONOUNS, LANGUAGES,
    LIFESTYLE, PERSONALITY, COMMUNICATION
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileEditorScreen(
    profile: DiscoveryProfile,
    isSaving: Boolean,
    onSave: (ProfileUpdateInput) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var displayName by remember { mutableStateOf(profile.displayName) }
    var gender by remember { mutableStateOf(profile.gender) }
    var city by remember { mutableStateOf(profile.city) }
    var lat by remember { mutableDoubleStateOf(profile.latitude) }
    var lon by remember { mutableDoubleStateOf(profile.longitude) }
    var bio by remember { mutableStateOf(profile.bio) }
    var photos by remember { mutableStateOf(profile.effectivePhotos()) }
    var bestPhotoEnabled by remember { mutableStateOf(profile.bestPhotoEnabled) }
    var intention by remember { mutableStateOf(profile.intention) }
    var interests by remember { mutableStateOf(profile.interests.ifEmpty { listOf("Coffee") }) }
    var causes by remember { mutableStateOf(profile.causes) }
    var valuedQualities by remember { mutableStateOf(profile.valuedQualities) }
    var prompts by remember { mutableStateOf(profile.prompts) }
    var lifestyle by remember { mutableStateOf(profile.lifestyle) }
    var personality by remember { mutableStateOf(profile.personality) }
    var communication by remember { mutableStateOf(profile.communication) }
    var work by remember { mutableStateOf(profile.work) }
    var education by remember { mutableStateOf(profile.education) }
    var hometown by remember { mutableStateOf(profile.hometown) }
    var heightCm by remember { mutableIntStateOf(profile.heightCm.toInt()) }
    var exercise by remember { mutableStateOf(profile.exercise) }
    var starSign by remember { mutableStateOf(profile.starSign) }
    var educationLevel by remember { mutableStateOf(profile.educationLevel) }
    var drinking by remember { mutableStateOf(profile.drinking) }
    var smoking by remember { mutableStateOf(profile.smoking) }
    var kids by remember { mutableStateOf(profile.kids) }
    var haveKids by remember { mutableStateOf(profile.haveKids) }
    var religion by remember { mutableStateOf(profile.religion) }
    var politics by remember { mutableStateOf(profile.politics) }
    var pronouns by remember { mutableStateOf(profile.pronouns) }
    var languages by remember { mutableStateOf(profile.languages) }

    var activeDialog by remember { mutableStateOf(EditorDialog.NONE) }
    var editingPromptIndex by remember { mutableStateOf<Int?>(null) }

    val strengthItems = remember(
        displayName, city, photos, bio, interests, prompts, causes, valuedQualities,
        work, education, heightCm, exercise, drinking, smoking,
        languages, pronouns, hometown, religion, kids, politics, starSign
    ) {
        profile.copy(
            displayName = displayName,
            city = city,
            photos = photos,
            bio = bio,
            interests = interests,
            prompts = prompts,
            causes = causes,
            valuedQualities = valuedQualities,
            work = work,
            education = education,
            heightCm = heightCm.toLong(),
            exercise = exercise,
            drinking = drinking,
            smoking = smoking,
            languages = languages,
            pronouns = pronouns,
            hometown = hometown,
            religion = religion,
            kids = kids,
            politics = politics,
            starSign = starSign
        ).profileStrengthItems()
    }
    val draftStrength = remember(strengthItems) {
        strengthItems.filter { it.completed }.sumOf { it.points }.coerceIn(0, 100)
    }
    val lagItems = remember(strengthItems) { strengthItems.filter { !it.completed } }

    fun openFixForItem(item: ProfileStrengthItem) {
        activeDialog = when (item.id) {
            "interests" -> EditorDialog.INTERESTS
            "prompts" -> { editingPromptIndex = null; EditorDialog.PROMPT }
            "causes_qualities" -> EditorDialog.CAUSES
            "work_edu" -> EditorDialog.WORK
            "lifestyle_basics" -> EditorDialog.HEIGHT
            "languages_roots" -> EditorDialog.LANGUAGES
            "values_more" -> EditorDialog.STAR_SIGN
            else -> EditorDialog.NONE
        }
    }

    val canSave = !isSaving &&
        displayName.trim().length >= 2 &&
        photos.size in FairMatchConstants.MIN_PHOTOS..FairMatchConstants.MAX_PHOTOS &&
        interests.isNotEmpty()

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
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to profile")
                }
                Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = {
                        onSave(
                            ProfileUpdateInput(
                                displayName = displayName.trim(),
                                gender = gender,
                                city = city,
                                latitude = lat,
                                longitude = lon,
                                bio = bio.trim(),
                                photos = photos,
                                bestPhotoEnabled = bestPhotoEnabled,
                                intention = intention,
                                interests = interests,
                                causes = causes,
                                valuedQualities = valuedQualities,
                                prompts = prompts,
                                lifestyle = lifestyle,
                                personality = personality,
                                communication = communication,
                                work = work.trim(),
                                education = education.trim(),
                                hometown = hometown.trim(),
                                heightCm = heightCm,
                                exercise = exercise,
                                starSign = starSign,
                                educationLevel = educationLevel,
                                drinking = drinking,
                                smoking = smoking,
                                kids = kids,
                                haveKids = haveKids,
                                religion = religion,
                                politics = politics,
                                pronouns = pronouns,
                                languages = languages
                            )
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("Save")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Profile Strength + Actionable Lag Guide to 100%
                SectionHeader(title = "Profile strength", subtitle = null)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$draftStrength% complete",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (draftStrength >= 100) "100% Full strength!" else "${100 - draftStrength}% away from 100%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (draftStrength >= 100) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { draftStrength / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = if (draftStrength >= 100) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        if (lagItems.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Everything is filled out! Your profile is at 100%.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else {
                            Text(
                                text = "Where your profile lags (tap to reach 100%):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            lagItems.take(3).forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openFixForItem(item) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AddCircleOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                text = item.tip,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "+${item.points}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            TextButton(
                                onClick = { activeDialog = EditorDialog.STRENGTH_CHECKLIST },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("view_profile_strength_checklist")
                            ) {
                                Text("See full 100% checklist (${lagItems.size} left)")
                            }
                        }
                    }
                }

                // Photos (2-6 compulsory)
                SectionHeader(
                    title = "Photos",
                    subtitle = "Pick 2 to 6 photos that show the true you."
                )
                PhotoGridEditor(
                    photos = photos,
                    displayName = displayName,
                    onPhotosChanged = { photos = it }
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Best Photo", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Highlight your strongest photo first when enabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = bestPhotoEnabled, onCheckedChange = { bestPhotoEnabled = it })
                    }
                }

                // Interests
                SectionHeader(title = "Interests", subtitle = "Get specific about the things you love.")
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeDialog = EditorDialog.INTERESTS }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Edit your interests (${interests.size}/6)", style = MaterialTheme.typography.titleSmall)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            interests.forEach { PillChip(text = it) }
                        }
                    }
                }

                // My causes and communities (max 3)
                SectionHeader(title = "My causes and communities", subtitle = "Add up to 3 causes close to your heart.")
                ChipPickerCard(
                    emptyText = "Add your causes and communities",
                    countLabel = "Causes (${causes.size}/3)",
                    items = causes,
                    onClick = { activeDialog = EditorDialog.CAUSES }
                )

                // Qualities I value (max 3)
                SectionHeader(title = "Qualities I value", subtitle = "Choose up to 3 qualities you value in a person.")
                ChipPickerCard(
                    emptyText = "Add qualities you value",
                    countLabel = "Qualities (${valuedQualities.size}/3)",
                    items = valuedQualities,
                    onClick = { activeDialog = EditorDialog.QUALITIES }
                )

                // Prompts (max 3, 36 prompts available)
                SectionHeader(
                    title = "Prompts",
                    subtitle = "Choose from ${FairMatchConstants.PROMPT_QUESTIONS.size} prompts to spark conversations."
                )
                prompts.forEachIndexed { idx, entry ->
                    val parts = entry.split("::", limit = 2)
                    val q = parts.getOrNull(0).orEmpty()
                    val a = parts.getOrNull(1).orEmpty()
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingPromptIndex = idx
                                activeDialog = EditorDialog.PROMPT
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(a, style = MaterialTheme.typography.bodyLarge)
                            }
                            IconButton(onClick = {
                                prompts = prompts.toMutableList().also { it.removeAt(idx) }
                            }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete prompt")
                            }
                        }
                    }
                }
                if (prompts.size < 3) {
                    OutlinedButton(
                        onClick = {
                            editingPromptIndex = null
                            activeDialog = EditorDialog.PROMPT
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_prompt_button")
                    ) {
                        Text("Add a prompt (${prompts.size}/3)")
                    }
                }

                // Bio & Display Name
                SectionHeader(title = "Bio", subtitle = "Write a fun and punchy intro.")
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(40) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(400) },
                    label = { Text("A little bit about you...") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = { Text("${bio.length}/400") },
                    modifier = Modifier.fillMaxWidth()
                )

                // About you
                SectionHeader(title = "About you", subtitle = null)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileAttributeRow(Icons.Outlined.Cake, "Age", "${profile.age}", enabled = false, onClick = {})
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.WorkOutline, "Work", work.ifBlank { "Add" }) { activeDialog = EditorDialog.WORK }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.School, "Education", education.ifBlank { "Add" }) { activeDialog = EditorDialog.EDUCATION }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.PersonOutline, "Gender", gender) { activeDialog = EditorDialog.GENDER }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.LocationOn, "Location", city) { activeDialog = EditorDialog.LOCATION }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.Home, "Hometown", hometown.ifBlank { "Add" }) { activeDialog = EditorDialog.HOMETOWN }
                    }
                }

                // More about you
                SectionHeader(title = "More about you", subtitle = "Cover the things most people are curious about.")
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileAttributeRow(Icons.Outlined.Straighten, "Height", if (heightCm > 0) "$heightCm cm" else "Add") { activeDialog = EditorDialog.HEIGHT }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.FitnessCenter, "Exercise", exercise.ifBlank { "Add" }) { activeDialog = EditorDialog.EXERCISE }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.AutoAwesome, "Star sign", starSign.ifBlank { "Add" }) { activeDialog = EditorDialog.STAR_SIGN }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.School, "Education level", educationLevel.ifBlank { "Add" }) { activeDialog = EditorDialog.EDU_LEVEL }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.WineBar, "Drinking", drinking.ifBlank { "Add" }) { activeDialog = EditorDialog.DRINKING }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.SmokeFree, "Smoking", smoking.ifBlank { "Add" }) { activeDialog = EditorDialog.SMOKING }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.Search, "Looking for", intention) { activeDialog = EditorDialog.LOOKING_FOR }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.ChildCare, "Kids", kids.ifBlank { "Add" }) { activeDialog = EditorDialog.KIDS }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.ChildCare, "Have kids", haveKids.ifBlank { "Add" }) { activeDialog = EditorDialog.HAVE_KIDS }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.SelfImprovement, "Religion", religion.ifBlank { "Add" }) { activeDialog = EditorDialog.RELIGION }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.Public, "Politics", politics.ifBlank { "Add" }) { activeDialog = EditorDialog.POLITICS }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.Psychology, "Lifestyle", lifestyle) { activeDialog = EditorDialog.LIFESTYLE }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.Psychology, "Personality", personality) { activeDialog = EditorDialog.PERSONALITY }
                        HorizontalDivider()
                        ProfileAttributeRow(Icons.Outlined.ChatBubbleOutline, "Communication", communication) { activeDialog = EditorDialog.COMMUNICATION }
                    }
                }

                // Pronouns
                SectionHeader(title = "Pronouns", subtitle = "Pick your pronouns.")
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeDialog = EditorDialog.PRONOUNS }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pronouns.ifBlank { "Add your pronouns" }, style = MaterialTheme.typography.titleSmall)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    }
                }

                // Languages (60+ Indian & global languages, searchable)
                SectionHeader(
                    title = "Languages",
                    subtitle = "Choose from ${FairMatchConstants.LANGUAGES.size} Indian & world languages."
                )
                ChipPickerCard(
                    emptyText = "Add your languages",
                    countLabel = "Languages (${languages.size}/8)",
                    items = languages,
                    onClick = { activeDialog = EditorDialog.LANGUAGES }
                )
            }
        }
    }

    when (activeDialog) {
        EditorDialog.NONE -> Unit
        EditorDialog.STRENGTH_CHECKLIST -> ProfileStrengthChecklistDialog(
            strengthPercent = draftStrength,
            items = strengthItems,
            onFixItem = { item -> openFixForItem(item) },
            onDismiss = { activeDialog = EditorDialog.NONE }
        )
        EditorDialog.INTERESTS -> MultiSelectDialog(
            title = "Interests (1–6)",
            options = FairMatchConstants.INTERESTS,
            selected = interests,
            minSelect = 1,
            maxSelect = 6,
            onConfirm = { interests = it; activeDialog = EditorDialog.NONE },
            onDismiss = { activeDialog = EditorDialog.NONE }
        )
        EditorDialog.CAUSES -> MultiSelectDialog(
            title = "My causes & communities (up to 3)",
            options = FairMatchConstants.CAUSES,
            selected = causes,
            minSelect = 0,
            maxSelect = 3,
            onConfirm = { causes = it; activeDialog = EditorDialog.NONE },
            onDismiss = { activeDialog = EditorDialog.NONE }
        )
        EditorDialog.QUALITIES -> MultiSelectDialog(
            title = "Qualities I value (up to 3)",
            options = FairMatchConstants.VALUED_QUALITIES,
            selected = valuedQualities,
            minSelect = 0,
            maxSelect = 3,
            onConfirm = { valuedQualities = it; activeDialog = EditorDialog.NONE },
            onDismiss = { activeDialog = EditorDialog.NONE }
        )
        EditorDialog.LANGUAGES -> MultiSelectDialog(
            title = "Languages you know (up to 8)",
            options = FairMatchConstants.LANGUAGES,
            selected = languages,
            minSelect = 0,
            maxSelect = 8,
            searchable = true,
            onConfirm = { languages = it; activeDialog = EditorDialog.NONE },
            onDismiss = { activeDialog = EditorDialog.NONE }
        )
        EditorDialog.PROMPT -> {
            val editIdx = editingPromptIndex
            val existingParts = editIdx?.let { prompts.getOrNull(it)?.split("::", limit = 2) }
            AddOrEditPromptDialog(
                initialQuestion = existingParts?.getOrNull(0) ?: FairMatchConstants.PROMPT_QUESTIONS.first(),
                initialAnswer = existingParts?.getOrNull(1).orEmpty(),
                isEditing = editIdx != null,
                onConfirm = { q, a ->
                    prompts = if (editIdx != null && editIdx in prompts.indices) {
                        prompts.toMutableList().also { it[editIdx] = "$q::$a" }
                    } else if (prompts.size < 3) {
                        prompts + "$q::$a"
                    } else prompts
                    editingPromptIndex = null
                    activeDialog = EditorDialog.NONE
                },
                onDismiss = {
                    editingPromptIndex = null
                    activeDialog = EditorDialog.NONE
                }
            )
        }
        EditorDialog.WORK -> TextEditDialog("Work", "Job title or company", work, 80, { work = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.EDUCATION -> TextEditDialog("Education", "College or university", education, 80, { education = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.HOMETOWN -> TextEditDialog("Hometown", "City or town you grew up in", hometown, 60, { hometown = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.LOCATION -> CityLocationDialog(
            title = "Your Location",
            subtitle = "Detect your city with GPS or select a city.",
            initialCity = city,
            initialLat = lat,
            initialLon = lon,
            showGpsButton = true,
            onConfirm = { c, newLat, newLon ->
                city = c; lat = newLat; lon = newLon
                activeDialog = EditorDialog.NONE
            },
            onDismiss = { activeDialog = EditorDialog.NONE }
        )
        EditorDialog.HEIGHT -> HeightPickerDialog(
            initialCm = if (heightCm in 120..230) heightCm else 168,
            onConfirm = { heightCm = it; activeDialog = EditorDialog.NONE },
            onClear = { heightCm = 0; activeDialog = EditorDialog.NONE },
            onDismiss = { activeDialog = EditorDialog.NONE }
        )
        EditorDialog.GENDER -> SingleSelectDialog("Gender", FairMatchConstants.GENDERS, gender, false, { gender = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.EXERCISE -> SingleSelectDialog("Exercise", FairMatchConstants.EXERCISE_OPTIONS, exercise, true, { exercise = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.STAR_SIGN -> SingleSelectDialog("Star sign", FairMatchConstants.STAR_SIGNS, starSign, true, { starSign = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.EDU_LEVEL -> SingleSelectDialog("Education level", FairMatchConstants.EDUCATION_LEVELS, educationLevel, true, { educationLevel = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.DRINKING -> SingleSelectDialog("Drinking", FairMatchConstants.DRINKING_OPTIONS, drinking, true, { drinking = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.SMOKING -> SingleSelectDialog("Smoking", FairMatchConstants.SMOKING_OPTIONS, smoking, true, { smoking = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.LOOKING_FOR -> SingleSelectDialog("Looking for", FairMatchConstants.INTENTIONS, intention, false, { intention = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.KIDS -> SingleSelectDialog("Kids", FairMatchConstants.KIDS_OPTIONS, kids, true, { kids = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.HAVE_KIDS -> SingleSelectDialog("Have kids", FairMatchConstants.HAVE_KIDS_OPTIONS, haveKids, true, { haveKids = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.RELIGION -> SingleSelectDialog("Religion", FairMatchConstants.RELIGIONS, religion, true, { religion = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.POLITICS -> SingleSelectDialog("Politics", FairMatchConstants.POLITICS_OPTIONS, politics, true, { politics = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.PRONOUNS -> SingleSelectDialog("Pronouns", FairMatchConstants.PRONOUNS_OPTIONS, pronouns, true, { pronouns = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.LIFESTYLE -> SingleSelectDialog("Lifestyle", FairMatchConstants.LIFESTYLES, lifestyle, false, { lifestyle = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.PERSONALITY -> SingleSelectDialog("Personality", FairMatchConstants.PERSONALITIES, personality, false, { personality = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
        EditorDialog.COMMUNICATION -> SingleSelectDialog("Communication", FairMatchConstants.COMMUNICATIONS, communication, false, { communication = it; activeDialog = EditorDialog.NONE }) { activeDialog = EditorDialog.NONE }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (!subtitle.isNullOrBlank()) {
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipPickerCard(emptyText: String, countLabel: String, items: List<String>, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = if (items.isEmpty()) emptyText else countLabel, style = MaterialTheme.typography.titleSmall)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
            if (items.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.forEach { PillChip(text = it) }
                }
            }
        }
    }
}

@Composable
private fun PillChip(text: String) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
private fun ProfileAttributeRow(
    icon: ImageVector,
    label: String,
    value: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (value == "Add") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
        if (enabled) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
