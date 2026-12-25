package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.FairMatchConstants
import com.example.data.LocationHelper
import com.example.domain.CompatibilityAndFairnessEngine
import kotlinx.coroutines.launch

@Composable
fun GpsDetectCityButton(
    onLocationDetected: (cityLabel: String, latitude: Double, longitude: Double) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
    buttonLabel: String = "Use Current GPS Location"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detecting by remember { mutableStateOf(false) }

    fun runDetection() {
        scope.launch {
            detecting = true
            val res = LocationHelper.detectCurrentCity(context)
            detecting = false
            res.onSuccess { detected ->
                onLocationDetected(detected.cityLabel, detected.latitude, detected.longitude)
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Unable to read GPS location. Select a city below.")
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                runDetection()
            } else {
                onError("Location permission denied. You can choose your city manually below.")
            }
        }
    )

    OutlinedButton(
        onClick = {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                runDetection()
            } else {
                permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        },
        enabled = !detecting,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("gps_detect_city_button")
    ) {
        if (detecting) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Detecting city...")
        } else {
            Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(buttonLabel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityLocationDialog(
    title: String,
    subtitle: String,
    initialCity: String,
    initialLat: Double,
    initialLon: Double,
    showGpsButton: Boolean,
    allowClearTravel: Boolean = false,
    onConfirm: (city: String, lat: Double, lon: Double) -> Unit,
    onClearTravel: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var selectedCity by remember { mutableStateOf(initialCity) }
    var lat by remember { mutableDoubleStateOf(initialLat) }
    var lon by remember { mutableDoubleStateOf(initialLon) }
    var customCityInput by remember { mutableStateOf("") }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (showGpsButton) {
                    GpsDetectCityButton(
                        onLocationDetected = { cityLabel, detectedLat, detectedLon ->
                            selectedCity = cityLabel
                            lat = detectedLat
                            lon = detectedLon
                            gpsStatus = "Detected via GPS: $cityLabel"
                        },
                        onError = { msg -> gpsStatus = msg }
                    )
                }

                if (gpsStatus != null) {
                    Text(
                        text = gpsStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Text(
                    text = "Selected: $selectedCity",
                    style = MaterialTheme.typography.titleSmall,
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
                                lat = city.lat
                                lon = city.lon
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
                            lat = coords.first
                            lon = coords.second
                        }
                    },
                    label = { Text("Or enter another city") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (allowClearTravel && onClearTravel != null) {
                    TextButton(onClick = onClearTravel) {
                        Text("Exit Travel Mode (Use Home City)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalCity = selectedCity.trim().ifBlank { FairMatchConstants.CITIES.first().name }
                    val resolved = if (lat != 0.0 || lon != 0.0) lat to lon
                    else CompatibilityAndFairnessEngine.coordsForCity(finalCity)
                    onConfirm(finalCity, resolved.first, resolved.second)
                },
                enabled = selectedCity.trim().length >= 2
            ) {
                Text("Apply Location")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
