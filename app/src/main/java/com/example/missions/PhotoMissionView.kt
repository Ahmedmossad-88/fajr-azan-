package com.example.missions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.sqrt

/**
 * Fast, fully on-device perceptual photo similarity matcher for Alarmy-style Photo Wake-Up Missions.
 * Combines 3D quantized RGB color histogram cosine similarity (55%) and normalized luminance
 * structural correlation (45%) so dawn lighting shifts still pass while wrong rooms/pillows fail.
 */
object PhotoSimilarityMatcher {
    private const val TAG = "PhotoSimilarityMatcher"
    const val MATCH_THRESHOLD = 0.60f

    fun missionPhotoDir(context: Context): File =
        File(context.applicationContext.filesDir, "mission_photos").apply { mkdirs() }

    fun createNewRefPhotoFile(context: Context): File =
        File(missionPhotoDir(context), "ref_${System.currentTimeMillis()}.jpg")

    fun copyUriToRefPhoto(context: Context, uri: Uri): String? {
        return try {
            val dest = createNewRefPhotoFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bmp = BitmapFactory.decodeStream(input) ?: return null
                val scaled = scaleDownKeepingAspect(bmp, 640)
                FileOutputStream(dest).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                if (scaled !== bmp) scaled.recycle()
                bmp.recycle()
            }
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy picked photo", e)
            null
        }
    }

    fun compressRefPhotoInPlace(file: File) {
        try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return
            val scaled = scaleDownKeepingAspect(bmp, 640)
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
        } catch (e: Exception) {
            Log.w(TAG, "Could not downscale reference photo", e)
        }
    }

    /**
     * Returns similarity in [0f, 1f].
     */
    fun computeSimilarity(referencePath: String, capturedFile: File): Float {
        val refBmp = decodeSmall(referencePath, 64) ?: return 0f
        val capBmp = decodeSmall(capturedFile.absolutePath, 64) ?: run {
            refBmp.recycle()
            return 0f
        }
        return try {
            val ref48 = Bitmap.createScaledBitmap(refBmp, 48, 48, true)
            val cap48 = Bitmap.createScaledBitmap(capBmp, 48, 48, true)
            val colorSim = colorHistogramCosine(ref48, cap48)

            val ref16 = Bitmap.createScaledBitmap(ref48, 16, 16, true)
            val cap16 = Bitmap.createScaledBitmap(cap48, 16, 16, true)
            val lumaSim = luminanceCorrelation(ref16, cap16)

            ref48.recycle()
            cap48.recycle()
            ref16.recycle()
            cap16.recycle()

            (0.58f * colorSim + 0.42f * lumaSim).coerceIn(0f, 1f)
        } catch (e: Exception) {
            Log.e(TAG, "Similarity calculation failed", e)
            0f
        } finally {
            refBmp.recycle()
            capBmp.recycle()
        }
    }

    /**
     * Fallback check when user enabled Photo Mission without registering a target photo:
     * requires a real well-lit photo (average brightness > 0.24) so user must get up and turn on lights.
     */
    fun computeBrightnessScore(capturedFile: File): Float {
        val bmp = decodeSmall(capturedFile.absolutePath, 48) ?: return 0f
        return try {
            val w = bmp.width
            val h = bmp.height
            var sum = 0.0
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            for (p in pixels) {
                val r = AndroidColor.red(p)
                val g = AndroidColor.green(p)
                val b = AndroidColor.blue(p)
                sum += (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            }
            (sum / pixels.size.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
        } finally {
            bmp.recycle()
        }
    }

    private fun colorHistogramCosine(a: Bitmap, b: Bitmap): Float {
        val histA = FloatArray(64)
        val histB = FloatArray(64)
        fillHistogram(a, histA)
        fillHistogram(b, histB)
        var dot = 0.0
        var magA = 0.0
        var magB = 0.0
        for (i in 0 until 64) {
            dot += histA[i] * histB[i]
            magA += histA[i] * histA[i]
            magB += histB[i] * histB[i]
        }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom > 1e-6) (dot / denom).toFloat().coerceIn(0f, 1f) else 0f
    }

    private fun fillHistogram(bmp: Bitmap, hist: FloatArray) {
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        for (p in pixels) {
            val rBin = (AndroidColor.red(p) shr 6) and 0x3
            val gBin = (AndroidColor.green(p) shr 6) and 0x3
            val bBin = (AndroidColor.blue(p) shr 6) and 0x3
            hist[(rBin shl 4) or (gBin shl 2) or bBin] += 1f
        }
    }

    private fun luminanceCorrelation(a: Bitmap, b: Bitmap): Float {
        val n = a.width * a.height
        val pixA = IntArray(n)
        val pixB = IntArray(n)
        a.getPixels(pixA, 0, a.width, 0, 0, a.width, a.height)
        b.getPixels(pixB, 0, b.width, 0, 0, b.width, b.height)
        val lumA = DoubleArray(n)
        val lumB = DoubleArray(n)
        var meanA = 0.0
        var meanB = 0.0
        for (i in 0 until n) {
            val la = 0.299 * AndroidColor.red(pixA[i]) + 0.587 * AndroidColor.green(pixA[i]) + 0.114 * AndroidColor.blue(pixA[i])
            val lb = 0.299 * AndroidColor.red(pixB[i]) + 0.587 * AndroidColor.green(pixB[i]) + 0.114 * AndroidColor.blue(pixB[i])
            lumA[i] = la
            lumB[i] = lb
            meanA += la
            meanB += lb
        }
        meanA /= n
        meanB /= n
        var cov = 0.0
        var varA = 0.0
        var varB = 0.0
        for (i in 0 until n) {
            val da = lumA[i] - meanA
            val db = lumB[i] - meanB
            cov += da * db
            varA += da * da
            varB += db * db
        }
        val denom = sqrt(varA) * sqrt(varB)
        if (denom < 1e-6) return 0.5f
        val corr = (cov / denom).toFloat() // -1..1
        return ((corr + 1f) * 0.5f).coerceIn(0f, 1f)
    }

    private fun decodeSmall(path: String, reqSize: Int): Bitmap? {
        val f = File(path)
        if (!f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > reqSize * 2 && bounds.outHeight / sample > reqSize * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun scaleDownKeepingAspect(bmp: Bitmap, maxDim: Int): Bitmap {
        val w = bmp.width
        val h = bmp.height
        if (w <= maxDim && h <= maxDim) return bmp
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(bmp, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }
}

@Composable
fun PhotoMissionView(
    referencePhotoPath: String,
    isPreview: Boolean = false,
    onMatched: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isCapturing by remember { mutableStateOf(false) }
    var lastScore by remember { mutableFloatStateOf(-1f) }
    var matched by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    val imageCaptureRef = remember { mutableStateOf<ImageCapture?>(null) }

    val hasReference = remember(referencePhotoPath) {
        referencePhotoPath.isNotBlank() && File(referencePhotoPath).exists()
    }
    val referenceBitmap by produceState<ImageBitmap?>(initialValue = null, referencePhotoPath) {
        value = withContext(Dispatchers.IO) {
            if (referencePhotoPath.isNotBlank() && File(referencePhotoPath).exists()) {
                BitmapFactory.decodeFile(referencePhotoPath)?.asImageBitmap()
            } else null
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPerm = granted }
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Default.PhotoCamera,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = if (hasReference) {
                stringResource(R.string.mission_photo_match_instruction)
            } else {
                stringResource(R.string.mission_photo_any_instruction)
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )

        if (!hasCameraPerm) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(40.dp))
                    Text(
                        text = stringResource(R.string.perm_camera_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.height(48.dp).testTag("photo_grant_camera_btn")
                    ) {
                        Text(stringResource(R.string.action_grant))
                    }
                }
            }
        } else {
            val captureExecutor = remember { Executors.newSingleThreadExecutor() }
            DisposableEffect(Unit) {
                onDispose { captureExecutor.shutdown() }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            try {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                imageCaptureRef.value = capture
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                            } catch (e: Exception) {
                                Log.e("PhotoMission", "Failed to bind CameraX photo capture", e)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Target photo Picture-in-Picture reference badge
                val refBmp = referenceBitmap
                if (refBmp != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(86.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = refBmp,
                                contentDescription = stringResource(R.string.mission_photo_target_label),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.mission_photo_target_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            if (lastScore >= 0f) {
                val pct = (lastScore * 100).toInt().coerceIn(0, 100)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { lastScore.coerceIn(0f, 1f) },
                        color = if (matched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = feedbackMessage ?: "$pct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (matched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            val notMatchedText = stringResource(R.string.mission_photo_try_again)
            val matchedText = stringResource(R.string.mission_photo_verified)
            val tooDarkText = stringResource(R.string.mission_photo_too_dark)

            Button(
                onClick = {
                    val capture = imageCaptureRef.value ?: return@Button
                    if (isCapturing || matched) return@Button
                    isCapturing = true
                    val tempFile = File(context.cacheDir, "mission_snap_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                    capture.takePicture(
                        outputOptions,
                        captureExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                scope.launch {
                                    val (passed, score) = withContext(Dispatchers.Default) {
                                        if (hasReference) {
                                            val sim = PhotoSimilarityMatcher.computeSimilarity(referencePhotoPath, tempFile)
                                            (sim >= PhotoSimilarityMatcher.MATCH_THRESHOLD) to sim
                                        } else {
                                            val bright = PhotoSimilarityMatcher.computeBrightnessScore(tempFile)
                                            (bright >= 0.24f) to (bright / 0.24f).coerceIn(0f, 1f)
                                        }
                                    }
                                    try { tempFile.delete() } catch (_: Exception) {}
                                    lastScore = score
                                    isCapturing = false
                                    if (passed) {
                                        matched = true
                                        feedbackMessage = matchedText
                                        onMatched()
                                    } else {
                                        feedbackMessage = if (hasReference) {
                                            "$notMatchedText (${(score * 100).toInt()}%)"
                                        } else {
                                            tooDarkText
                                        }
                                    }
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                scope.launch {
                                    isCapturing = false
                                    feedbackMessage = exception.localizedMessage
                                }
                            }
                        }
                    )
                },
                enabled = !isCapturing && !matched,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("photo_mission_capture_btn")
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.mission_photo_capture_action),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        if (isPreview) {
            TextButton(
                onClick = onMatched,
                modifier = Modifier.testTag("photo_preview_simulate_btn")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("  Simulate Match (Preview Only)")
            }
        }
    }
}

/**
 * Full-screen CameraX dialog used inside AlarmEditorSheet to capture a target photo
 * (e.g., bathroom sink, prayer mat, coffee maker) for the Photo-Match wake-up mission.
 */
@Composable
fun PhotoReferenceCaptureDialog(
    onCaptured: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isSaving by remember { mutableStateOf(false) }
    val imageCaptureRef = remember { mutableStateOf<ImageCapture?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPerm = granted }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.mission_photo_register_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }
                Text(
                    text = stringResource(R.string.mission_photo_register_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!hasCameraPerm) {
                    Button(
                        onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.action_grant))
                    }
                } else {
                    val executor = remember { Executors.newSingleThreadExecutor() }
                    DisposableEffect(Unit) {
                        onDispose { executor.shutdown() }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val future = ProcessCameraProvider.getInstance(ctx)
                                future.addListener({
                                    try {
                                        val provider = future.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        val capture = ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        imageCaptureRef.value = capture
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            capture
                                        )
                                    } catch (e: Exception) {
                                        Log.e("PhotoRefCapture", "Camera bind failed", e)
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Button(
                        onClick = {
                            val capture = imageCaptureRef.value ?: return@Button
                            if (isSaving) return@Button
                            isSaving = true
                            val outFile = PhotoSimilarityMatcher.createNewRefPhotoFile(context)
                            val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                            capture.takePicture(
                                opts,
                                executor,
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                PhotoSimilarityMatcher.compressRefPhotoInPlace(outFile)
                                            }
                                            isSaving = false
                                            onCaptured(outFile.absolutePath)
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        scope.launch { isSaving = false }
                                    }
                                }
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("photo_ref_capture_confirm_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.mission_photo_take_target))
                        }
                    }
                }
            }
        }
    }
}
