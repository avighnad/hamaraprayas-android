package com.hamaraprayas.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import com.hamaraprayas.data.BloodBank
import com.hamaraprayas.data.BloodBankRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.*

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun BloodBanksScreen() {
    val context = LocalContext.current
    val repo = remember { BloodBankRepository() }

    val permissionState = rememberPermissionState(permission = Manifest.permission.ACCESS_FINE_LOCATION)

    val queryText = remember { mutableStateOf("") }

    val loading = remember { mutableStateOf(false) }
    val error = remember { mutableStateOf<String?>(null) }
    val items = remember { mutableStateOf<List<BloodBank>>(emptyList()) }

    LaunchedEffect(permissionState.hasPermission) {
        if (!permissionState.hasPermission) {
            permissionState.launchPermissionRequest()
        } else {
            fetchNearby(context, repo, items, loading, error)
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = queryText.value,
                    onValueChange = { queryText.value = it },
                    placeholder = { Text("Search blood banks...") },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { /* info */ }) { Icon(Icons.Default.Info, contentDescription = "Info") }
                IconButton(onClick = { /* filter */ }) { Icon(Icons.Default.FilterList, contentDescription = "Filter") }
            }

            Spacer(Modifier.height(12.dp))

            when {
                loading.value -> Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
                error.value != null -> {
                    val scope = rememberCoroutineScope()
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Error: ${error.value}")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { scope.launch { fetchNearby(context, repo, items, loading, error) } }) { Text("Retry") }
                    }
                }
                items.value.isEmpty() -> EmptyBloodBanks()
                else -> LazyColumn {
                    items(items.value.filter { it.name.contains(queryText.value, ignoreCase = true) || queryText.value.isBlank() }) { bank ->
                        BloodBankCard(bank = bank, userLocation = null)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyBloodBanks() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
        Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(12.dp))
        Text("No Blood Banks Nearby", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("We couldn't find any blood banks in your area. Please check your location settings.")
    }
}

@SuppressLint("MissingPermission")
suspend fun getLastLocation(context: Context): Location? = withContext(Dispatchers.Main) {
    suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { loc -> cont.resume(loc) }
        client.lastLocation.addOnFailureListener { cont.resume(null) }
    }
}

suspend fun fetchNearby(
    context: Context,
    repo: BloodBankRepository,
    itemsState: androidx.compose.runtime.MutableState<List<BloodBank>>,
    loadingState: androidx.compose.runtime.MutableState<Boolean>,
    errorState: androidx.compose.runtime.MutableState<String?>
) {
    loadingState.value = true
    errorState.value = null
    try {
        val loc = getLastLocation(context)
        if (loc == null) {
            errorState.value = "Unable to get location"
            itemsState.value = emptyList()
            loadingState.value = false
            return
        }

        val res = repo.fetchNearby(loc.latitude, loc.longitude)
        if (res.isSuccess) {
            itemsState.value = res.getOrNull() ?: emptyList()
        } else {
            errorState.value = res.exceptionOrNull()?.localizedMessage ?: "Unknown error"
        }
    } catch (e: Exception) {
        errorState.value = e.localizedMessage ?: "Error"
    } finally {
        loadingState.value = false
    }
}

@Composable
fun BloodBankCard(bank: BloodBank, userLocation: Location?) {
    val distanceText = userLocation?.let { "${distanceKm(it.latitude, it.longitude, bank.lat, bank.lon)} km" } ?: ""

    Column(modifier = Modifier
        .fillMaxWidth()
        .clickable { /* details */ }
        .padding(12.dp)) {
        Text(bank.name, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(bank.address ?: "Address not available")
        Spacer(Modifier.height(4.dp))
        Text("Distance: $distanceText")
        Spacer(Modifier.height(4.dp))
        if (!bank.phone.isNullOrBlank()) Text("Phone: ${bank.phone}")
    }
}

fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): String {
    val R = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    val d = R * c
    return String.format("%.1f", d)
}
