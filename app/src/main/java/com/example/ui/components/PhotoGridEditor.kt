package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.FairMatchConstants
import com.example.data.ImageCompressHelper
import kotlinx.coroutines.launch

@Composable
fun PhotoGridEditor(
    photos: List<String>,
    displayName: String,
    onPhotosChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickerError by remember { mutableStateOf<String?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(FairMatchConstants.MAX_PHOTOS),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                scope.launch {
                    val remaining = (FairMatchConstants.MAX_PHOTOS - photos.size).coerceAtLeast(0)
                    val newEncoded = mutableListOf<String>()
                    for (uri in uris.take(remaining)) {
                        val compressed = ImageCompressHelper.compressUriToDataUri(context, uri)
                        if (compressed != null) {
                            newEncoded += compressed
                        }
                    }
                    if (newEncoded.isEmpty()) {
                        pickerError = "Could not compress selected image(s). Please try another photo."
                    } else {
                        pickerError = null
                        onPhotosChanged((photos + newEncoded).take(FairMatchConstants.MAX_PHOTOS))
                    }
                }
            }
        }
    )

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    val compressed = ImageCompressHelper.compressUriToDataUri(context, uri)
                    if (compressed != null) {
                        pickerError = null
                        onPhotosChanged((photos + compressed).take(FairMatchConstants.MAX_PHOTOS))
                    } else {
                        pickerError = "Could not process selected photo. Try another image."
                    }
                }
            }
        }
    )

    fun launchPicker() {
        val remaining = FairMatchConstants.MAX_PHOTOS - photos.size
        if (remaining <= 0) return
        if (remaining == 1) {
            singlePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 3 columns x 2 rows = 6 slots (2 minimum compulsory, 6 maximum)
        for (rowIdx in 0 until 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (colIdx in 0 until 3) {
                    val slotIndex = rowIdx * 3 + colIdx
                    val photoItem = photos.getOrNull(slotIndex)
                    PhotoGridSlot(
                        slotIndex = slotIndex,
                        photoItem = photoItem,
                        displayName = displayName,
                        onAddClick = { launchPicker() },
                        onMakeMain = {
                            if (slotIndex > 0 && slotIndex < photos.size) {
                                val mutable = photos.toMutableList()
                                val picked = mutable.removeAt(slotIndex)
                                mutable.add(0, picked)
                                onPhotosChanged(mutable)
                            }
                        },
                        onRemoveClick = {
                            if (slotIndex < photos.size) {
                                val mutable = photos.toMutableList()
                                mutable.removeAt(slotIndex)
                                onPhotosChanged(mutable)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.82f)
                    )
                }
            }
        }

        Text(
            text = "Tap any secondary photo to set it as Main • Minimum ${FairMatchConstants.MIN_PHOTOS}, maximum ${FairMatchConstants.MAX_PHOTOS} photos",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Helpful status/guidance tip card like reference screenshot
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (photos.size < FairMatchConstants.MIN_PHOTOS) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = if (photos.size < FairMatchConstants.MIN_PHOTOS) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        photos.size < FairMatchConstants.MIN_PHOTOS ->
                            "Add at least ${FairMatchConstants.MIN_PHOTOS} photos to continue (${photos.size}/${FairMatchConstants.MAX_PHOTOS} added)."
                        photos.size < 4 ->
                            "Complete your profile with 4+ photos (${photos.size}/${FairMatchConstants.MAX_PHOTOS} added) — more photos lead to better matches."
                        else ->
                            "Strong photo lineup (${photos.size}/${FairMatchConstants.MAX_PHOTOS} added)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (photos.size < FairMatchConstants.MIN_PHOTOS) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        if (pickerError != null) {
            Text(
                text = pickerError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun PhotoGridSlot(
    slotIndex: Int,
    photoItem: String?,
    displayName: String,
    onAddClick: () -> Unit,
    onMakeMain: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (photoItem == null) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onAddClick)
                .testTag("photo_slot_add_$slotIndex")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add photo slot ${slotIndex + 1}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = slotIndex > 0, onClick = onMakeMain)
                .testTag("photo_slot_filled_$slotIndex")
        ) {
            ProfilePhotoView(
                photoKey = photoItem,
                displayName = displayName.ifBlank { "F" },
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxSize()
            )

            // Main / slot number pill at bottom-left
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = if (slotIndex == 0) "Main" else "${slotIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // 48.dp touch target IconButton with compact 24.dp circular visual
            IconButton(
                onClick = onRemoveClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("photo_slot_remove_$slotIndex")
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove photo ${slotIndex + 1}",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
