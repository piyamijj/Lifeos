package com.lifeos.app.feature.heartrate

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.lifeos.app.R
import com.lifeos.app.core.theme.CyberGreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.sqrt

// ─── ViewModel ───────────────────────────────────────────────────────────────

data class HeartRateUiState(
    val bpm: Int = 0,
    val isMeasuring: Boolean = false,
    val signal: List<Float> = emptyList(),
    val signalQuality: Float = 0f,
    val hasFlash: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class HeartRateViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(HeartRateUiState())
    val uiState: StateFlow<HeartRateUiState> = _uiState

    private val redValues = mutableListOf<Float>()
    private val timestamps = mutableListOf<Long>()
    private companion object { const val MAX_SAMPLES = 900 } // ~30 s at 30 fps
    private var measureJob: Job? = null
    private val executor = Executors.newSingleThreadExecutor()

    // This will be set by the composable when CameraX is ready
    var onStartCamera: (() -> Unit)? = null
    var onStopCamera: (() -> Unit)? = null

    fun checkFlash() {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val hasFlash = cm.cameraIdList.any { id ->
            cm.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        _uiState.value = _uiState.value.copy(hasFlash = hasFlash)
    }

    fun startMeasurement() {
        synchronized(redValues) { redValues.clear(); timestamps.clear() }
        _uiState.value = _uiState.value.copy(isMeasuring = true, bpm = 0, signal = emptyList())
        onStartCamera?.invoke()

        measureJob = viewModelScope.launch {
            delay(30_000) // Auto-stop after 30s
            stopMeasurement()
        }
    }

    fun stopMeasurement() {
        measureJob?.cancel()
        onStopCamera?.invoke()
        val bpm = calculateBpm()
        _uiState.value = _uiState.value.copy(isMeasuring = false, bpm = bpm)
    }

    /** Called from the camera analyzer thread for each frame. */
    fun onFrameData(avgRed: Float, timestampMs: Long = System.currentTimeMillis()) {
        if (!_uiState.value.isMeasuring) return
        synchronized(redValues) {
            redValues.add(avgRed)
            timestamps.add(timestampMs)
            if (redValues.size > MAX_SAMPLES) {
                redValues.removeAt(0)
                timestamps.removeAt(0)
            }
            val view = PpgProcessor.zNormalize(
                PpgProcessor.smooth(PpgProcessor.detrend(redValues.toList(), 45), 3)
            )
            _uiState.value = _uiState.value.copy(
                signal = view.takeLast(100),
                signalQuality = PpgProcessor.quality(view)
            )
        }
    }

    private fun calculateBpm(): Int = synchronized(redValues) {
        PpgProcessor.estimateBpm(timestamps.toList(), redValues.toList())
    }
}

// ─── Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HeartRateScreen(
    navController: androidx.navigation.NavController,
    viewModel: HeartRateViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraPermission = rememberPermissionState(android.Manifest.permission.CAMERA)

    LaunchedEffect(Unit) { viewModel.checkFlash() }

    // CameraX: bind ImageAnalysis (+ torch) while measuring; feed average red to the ViewModel.
    val analysisExecutor = remember { java.util.concurrent.Executors.newSingleThreadExecutor() }
    DisposableEffect(cameraPermission.status.isGranted) {
        var provider: ProcessCameraProvider? = null
        var camera: Camera? = null
        if (cameraPermission.status.isGranted) {
            val future = ProcessCameraProvider.getInstance(context)
            viewModel.onStartCamera = {
                future.addListener({
                    val p = future.get()
                    provider = p
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { image ->
                        try {
                            viewModel.onFrameData(PpgFrame.averageRed(image))
                        } finally {
                            image.close()
                        }
                    }
                    p.unbindAll()
                    camera = p.bindToLifecycle(
                        lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, analysis
                    )
                    camera?.cameraControl?.enableTorch(true)
                }, androidx.core.content.ContextCompat.getMainExecutor(context))
            }
            viewModel.onStopCamera = {
                camera?.cameraControl?.enableTorch(false)
                provider?.unbindAll()
            }
        }
        onDispose {
            camera?.cameraControl?.enableTorch(false)
            provider?.unbindAll()
            viewModel.onStartCamera = null
            viewModel.onStopCamera = null
        }
    }
    DisposableEffect(Unit) { onDispose { analysisExecutor.shutdown() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.heart_rate_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Medical disclaimer
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.heart_rate_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            if (!state.hasFlash) {
                Text(
                    stringResource(R.string.heart_rate_no_flash),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (!cameraPermission.status.isGranted) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.permission_camera_rationale))
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { cameraPermission.launchPermissionRequest() }) {
                        Text(stringResource(R.string.permission_grant))
                    }
                }
            } else {
                // BPM display
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color(0xFFFF4C6E)
                        )
                        Spacer(Modifier.height(8.dp))
                        if (state.isMeasuring) {
                            Text(
                                stringResource(R.string.heart_rate_measuring),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            CircularProgressIndicator(Modifier.size(32.dp))
                        } else {
                            Text(
                                text = if (state.bpm > 0) stringResource(R.string.heart_rate_result, state.bpm) else "— BPM",
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF4C6E)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.signalQuality > 0.3f) stringResource(R.string.heart_rate_signal_good)
                            else stringResource(R.string.heart_rate_signal_weak),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.signalQuality > 0.3f) CyberGreen else MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Waveform canvas
                if (state.signal.isNotEmpty()) {
                    WaveformCanvas(signal = state.signal)
                }

                // Instructions
                Text(
                    stringResource(R.string.heart_rate_instruction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )

                // Control button
                Button(
                    onClick = {
                        if (state.isMeasuring) viewModel.stopMeasurement()
                        else viewModel.startMeasurement()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isMeasuring) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        if (state.isMeasuring) stringResource(R.string.heart_rate_stop)
                        else stringResource(R.string.heart_rate_start)
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveformCanvas(signal: List<Float>) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        if (signal.size < 2) return@Canvas
        val path = Path()
        val step = size.width / (signal.size - 1)
        val midY = size.height / 2
        val scale = size.height / 4f

        signal.forEachIndexed { i, v ->
            val x = i * step
            val y = midY - (v * scale).coerceIn(-midY, midY)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(path, color = Color(0xFFFF4C6E), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}
