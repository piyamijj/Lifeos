package com.lifeos.app.feature.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class LocationUiState(
    val city: String = "",
    val country: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val isLoading: Boolean = false,
    val isOffline: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LocationViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val _uiState = MutableStateFlow(LocationUiState())
    val uiState: StateFlow<LocationUiState> = _uiState

    @SuppressLint("MissingPermission")
    fun fetchLocation() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            viewModelScope.launch {
                                reverseGeocode(location.latitude, location.longitude)
                            }
                        } else {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                isOffline = true
                            )
                        }
                    }
                    .addOnFailureListener { e ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = e.message
                        )
                    }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    private fun reverseGeocode(lat: Double, lon: Double) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    val addr = addresses.firstOrNull()
                    _uiState.value = LocationUiState(
                        city = addr?.locality ?: addr?.subAdminArea ?: "",
                        country = addr?.countryName ?: "",
                        address = addr?.getAddressLine(0) ?: "",
                        lat = lat,
                        lon = lon,
                        isLoading = false
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                val addr = addresses?.firstOrNull()
                _uiState.value = LocationUiState(
                    city = addr?.locality ?: addr?.subAdminArea ?: "",
                    country = addr?.countryName ?: "",
                    address = addr?.getAddressLine(0) ?: "",
                    lat = lat,
                    lon = lon,
                    isLoading = false
                )
            }
        } catch (_: Exception) {
            _uiState.value = _uiState.value.copy(
                lat = lat,
                lon = lon,
                isLoading = false,
                isOffline = true
            )
        }
    }
}
