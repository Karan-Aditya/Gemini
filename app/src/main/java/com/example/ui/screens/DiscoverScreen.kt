package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UiState
import com.example.domain.RankedCandidate
import com.example.ui.DiscoveryFeedState
import com.example.ui.components.CompatibilityBreakdownSheet
import com.example.ui.components.ProfilePhotoView
import com.example.ui.components.ReportUserDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    state: UiState<DiscoveryFeedState>,
    onDecision: (RankedCandidate, Boolean) -> Unit,
    onImpression: (RankedCandidate) -> Unit,
    onResumeDiscovery: () -> Unit,
    onResetPasses: () -> Unit,
    onToggleWalkthrough: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onReportUser: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var breakdownTarget by remember { mutableStateOf<RankedCandidate?>(null) }
    var reportTarget by remember { mutableStateOf<RankedCandidate?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        when (state) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            is UiState.Success -> {
                val feed = state.data
                Column(
                    modifier = Modifier
                        .widthIn(max = 580.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DailyEngagementCard(
                        points = feed.dailyPoints,
                        target = feed.dailyTarget
                    )

                    if (feed.isPaused) {
                        PausedDiscoveryEmptyCard(onResume = onResumeDiscovery)
                    } else if (feed.candidates.isEmpty()) {
                        EmptyDiscoveryCard(
                            showingWalkthrough = feed.showingWalkthroughPreview,
                            onResetPasses = onResetPasses,
                            onOpenSettings = onOpenSettings,
                            onEnableWalkthrough = { onToggleWalkthrough(true) }
                        )
                    } else {
                        val candidate = feed.candidates.first()
                        LaunchedEffect(candidate.profile.userId, candidate.isPreviewSample) {
                            onImpression(candidate)
                        }

                        if (candidate.isPreviewSample) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Walkthrough Preview • Sample profile (no fake likes/matches)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onToggleWalkthrough(false) }) {
                                        Text("Exit")
                                    }
                                }
                            }
                        }

                        DiscoveryCandidateCard(
                            candidate = candidate,
                            onOpenBreakdown = { breakdownTarget = candidate },
                            onReport = { reportTarget = candidate },
                            onPass = { onDecision(candidate, false) },
                            onLike = { onDecision(candidate, true) }
                        )
                    }
                }
            }
        }
    }

    breakdownTarget?.let { target ->
        CompatibilityBreakdownSheet(
            candidateName = target.profile.publicDisplayName(),
            breakdown = target.compatibility,
            onDismiss = { breakdownTarget = null }
        )
    }

    reportTarget?.let { target ->
        ReportUserDialog(
            targetName = target.profile.publicDisplayName(),
            onSubmit = { reason, details ->
                onReportUser(target.profile.userId, reason, details)
                reportTarget = null
            },
            onDismiss = { reportTarget = null }
        )
    }
}

@Composable
private fun DailyEngagementCard(points: Int, target: Int) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Meaningful Engagement",
                    style = MaterialTheme.typography.titleSmall
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (points >= target) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$points / $target pts",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (points >= target) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (points.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                text = if (points >= target) {
                    "Daily thoughtful goal reached (5 unique evaluations). Take a break anytime without penalty."
                } else {
                    "2 pts per thoughtful Like or Pass • Both positive and negative decisions count equally."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoveryCandidateCard(
    candidate: RankedCandidate,
    onOpenBreakdown: () -> Unit,
    onReport: () -> Unit,
    onPass: () -> Unit,
    onLike: () -> Unit
) {
    val profile = candidate.profile
    val compat = candidate.compatibility
    val photos = remember(profile.userId, profile.photos, profile.photoKey, profile.photoDataUri) {
        profile.effectivePhotos()
    }
    var photoIndex by remember(profile.userId) { mutableIntStateOf(0) }
    val activePhoto = photos.getOrElse(photoIndex) { profile.photoKey }
    val visibleName = profile.publicDisplayName()

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Multi-Photo Portrait Hero (tap left/right halves to cycle through 2..6 photos)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
            ) {
                ProfilePhotoView(
                    photoKey = activePhoto,
                    photoDataUri = if (photoIndex == 0) profile.photoDataUri else null,
                    displayName = visibleName,
                    cornerRadius = 0.dp,
                    modifier = Modifier.fillMaxSize()
                )

                // Tap targets for previous / next photo
                if (photos.size > 1) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    photoIndex = if (photoIndex > 0) photoIndex - 1 else photos.lastIndex
                                }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    photoIndex = (photoIndex + 1) % photos.size
                                }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                // Segmented photo indicator bars + Top row (Fair Exposure + Report)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (photos.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            photos.indices.forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (idx == photoIndex) Color.White
                                            else Color.White.copy(alpha = 0.42f)
                                        )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Balance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = compat.exposureBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (!candidate.isPreviewSample) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                            ) {
                                IconButton(onClick = onReport) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = "Report profile",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Overlay: Name/Initial, Age, City, Pronouns, Compatibility Score Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$visibleName, ${profile.age}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        val locationText = if (profile.showCity) {
                            "${profile.city} • ${if (compat.distanceKm <= 2) "Nearby" else "${compat.distanceKm} km away"}"
                        } else {
                            "Location hidden by user"
                        }
                        val genderLabel = listOfNotNull(
                            profile.gender,
                            profile.pronouns.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        Text(
                            text = "$genderLabel • $locationText",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        val headlineWorkEdu = listOfNotNull(
                            profile.work.takeIf { it.isNotBlank() },
                            profile.education.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (headlineWorkEdu.isNotBlank()) {
                            Text(
                                text = headlineWorkEdu,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clickable(onClick = onOpenBreakdown)
                            .testTag("compatibility_score_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${compat.totalScore}% Match",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "View compatibility breakdown",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Profile Body
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBreakdown)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Why you might connect",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "See 6-factor score",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        compat.reasons.forEach { reason ->
                            Text(
                                text = "• $reason",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (profile.bio.isNotBlank()) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Prompts
                profile.prompts.forEach { entry ->
                    val parts = entry.split("::", limit = 2)
                    if (parts.size == 2 && parts[1].isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = parts[0],
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = parts[1],
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = onOpenBreakdown, label = { Text(profile.intention) })
                    if (profile.showLifestyle) {
                        AssistChip(onClick = onOpenBreakdown, label = { Text(profile.lifestyle) })
                        AssistChip(onClick = onOpenBreakdown, label = { Text(profile.communication) })
                    }
                }

                // About & More About Basics Chips
                val basics = buildList {
                    if (profile.heightCm > 0) add("${profile.heightCm} cm")
                    if (profile.exercise.isNotBlank()) add("Exercise: ${profile.exercise}")
                    if (profile.drinking.isNotBlank()) add("Drinking: ${profile.drinking}")
                    if (profile.smoking.isNotBlank()) add("Smoking: ${profile.smoking}")
                    if (profile.educationLevel.isNotBlank()) add(profile.educationLevel)
                    if (profile.starSign.isNotBlank()) add(profile.starSign)
                    if (profile.kids.isNotBlank()) add(profile.kids)
                    if (profile.religion.isNotBlank()) add(profile.religion)
                    if (profile.hometown.isNotBlank()) add("From ${profile.hometown}")
                }
                if (basics.isNotEmpty()) {
                    TagSection(title = "About", tags = basics)
                }

                if (profile.interests.isNotEmpty()) {
                    TagSection(title = "Interests", tags = profile.interests)
                }
                if (profile.causes.isNotEmpty()) {
                    TagSection(title = "Causes & communities", tags = profile.causes)
                }
                if (profile.valuedQualities.isNotEmpty()) {
                    TagSection(title = "Qualities valued", tags = profile.valuedQualities)
                }
                if (profile.languages.isNotEmpty()) {
                    TagSection(title = "Languages", tags = profile.languages)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onPass,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("discover_pass_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pass")
                    }
                    Button(
                        onClick = onLike,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("discover_like_button")
                    ) {
                        Icon(Icons.Outlined.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Like")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagSection(title: String, tags: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tags.forEach { tag ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PausedDiscoveryEmptyCard(onResume: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PauseCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "You're taking a mindful break",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Your profile is hidden from new discovery without any penalty or lost matches. Resume whenever you feel ready.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onResume) {
                Text("Resume Discovery")
            }
        }
    }
}

@Composable
private fun EmptyDiscoveryCard(
    showingWalkthrough: Boolean,
    onResetPasses: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnableWalkthrough: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Visibility,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (showingWalkthrough) "End of walkthrough preview" else "No new profiles in this filter",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "FairMatch never fabricates fake profiles or fake likes. Try adjusting your 10–200 km radius, revisiting passed profiles, or previewing how our 6-factor compatibility engine works.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenSettings) {
                    Text("Adjust Filters")
                }
                OutlinedButton(onClick = onResetPasses) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Revisit Passes")
                }
            }
            Button(
                onClick = onEnableWalkthrough,
                modifier = Modifier.testTag("walkthrough_preview_button")
            ) {
                Text("Preview Compatibility Engine")
            }
        }
    }
}
