package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FajrAlarmRepository
import com.example.data.PreferencesStore
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.UUID

private const val TAG = "StudioAiViewModel"

enum class WallpaperAspectRatio(val label: String, val ratio: AspectRatio) {
    R_1_1("1:1", AspectRatio.SQUARE_1x1),
    R_2_3("2:3", AspectRatio.PORTRAIT_2x3),
    R_3_2("3:2", AspectRatio.LANDSCAPE_3x2),
    R_3_4("3:4", AspectRatio.PORTRAIT_3x4),
    R_4_3("4:3", AspectRatio.LANDSCAPE_4x3),
    R_9_16("9:16", AspectRatio.PORTRAIT_9x16),
    R_16_9("16:9", AspectRatio.LANDSCAPE_16x9),
    R_21_9("21:9", AspectRatio.LANDSCAPE_21x9)
}

sealed interface WallpaperUiState {
    data object Idle : WallpaperUiState
    data object Loading : WallpaperUiState
    data class Success(val bitmap: Bitmap, val localPath: String, val aspectRatioLabel: String) : WallpaperUiState
    data class Error(val message: String) : WallpaperUiState
}

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val text: String) : CoachUiState
    data class Success(val text: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

class StudioAiViewModel(
    private val appContext: Context,
    private val repository: FajrAlarmRepository
) : ViewModel() {

    companion object {
        const val IMAGE_MODEL_NAME = "gemini-nano-banana-3"
        const val COACH_MODEL_NAME = "gemini-4-carbon"

        fun factory(context: Context, repository: FajrAlarmRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { StudioAiViewModel(context.applicationContext, repository) }
            }
    }

    private val _wallpaperState = MutableStateFlow<WallpaperUiState>(WallpaperUiState.Idle)
    val wallpaperState: StateFlow<WallpaperUiState> = _wallpaperState.asStateFlow()

    private val _coachState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachState: StateFlow<CoachUiState> = _coachState.asStateFlow()

    private val coachModel by lazy {
        // Explicit High Thinking Mode per feature spec; do NOT set maxOutputTokens.
        Firebase.ai.generativeModel(
            modelName = COACH_MODEL_NAME,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            }
        )
    }

    fun generateWallpaper(prompt: String, aspectRatio: WallpaperAspectRatio) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            _wallpaperState.value = WallpaperUiState.Error("Please enter a wallpaper description.")
            return
        }
        viewModelScope.launch {
            val allowed = repository.prefs.tryConsumeWallpaperQuota()
            if (!allowed) {
                _wallpaperState.value = WallpaperUiState.Error(
                    "Daily limit (${PreferencesStore.DAILY_WALLPAPER_QUOTA}/${PreferencesStore.DAILY_WALLPAPER_QUOTA}) reached. Resets tomorrow."
                )
                return@launch
            }
            _wallpaperState.value = WallpaperUiState.Loading
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = IMAGE_MODEL_NAME,
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.IMAGE)
                        imageConfig = ImageConfig.builder()
                            .setAspectRatio(aspectRatio.ratio)
                            .setImageSize(ImageSize.SIZE_1K)
                            .build()
                    }
                )
                val fullPrompt = "Minimal serene Fajr dawn wallpaper aesthetic, calm lighting, clean space for alarm clock text, no text or watermarks: $cleanPrompt"
                val bitmap = withTimeout(60_000L) {
                    val response = model.generateContent(fullPrompt)
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }
                if (bitmap != null) {
                    val savedFile = saveWallpaperLocally(bitmap)
                    repository.saveWallpaperRecord(
                        prompt = cleanPrompt,
                        aspectRatio = aspectRatio.label,
                        localFileName = savedFile.name
                    )
                    _wallpaperState.value = WallpaperUiState.Success(
                        bitmap = bitmap,
                        localPath = savedFile.absolutePath,
                        aspectRatioLabel = aspectRatio.label
                    )
                } else {
                    _wallpaperState.value = WallpaperUiState.Error("No image was returned by the model.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _wallpaperState.value = WallpaperUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image generation quota exceeded", e)
                _wallpaperState.value = WallpaperUiState.Error("Rate limit exceeded. Check Firebase Blaze billing quota.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _wallpaperState.value = WallpaperUiState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun applyWallpaperToAlarms(localPath: String) {
        viewModelScope.launch {
            repository.prefs.setActiveWallpaperPath(localPath)
        }
    }

    fun askFajrCoach(question: String, fajrSummary: String, isArabic: Boolean) {
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) {
            _coachState.value = CoachUiState.Error("Please enter a sleep or Fajr routine question.")
            return
        }
        viewModelScope.launch {
            val allowed = repository.prefs.tryConsumeCoachQuota()
            if (!allowed) {
                _coachState.value = CoachUiState.Error(
                    "Daily limit (${PreferencesStore.DAILY_COACH_QUOTA}/${PreferencesStore.DAILY_COACH_QUOTA}) reached. Resets tomorrow."
                )
                return@launch
            }
            _coachState.value = CoachUiState.Loading
            try {
                val langInstruction = if (isArabic) {
                    "Respond clearly and warmly in Arabic."
                } else {
                    "Respond clearly and concisely in English."
                }
                val prompt = """
                    You are an expert sleep science and Fajr morning routine coach inside the Fajr Alarm app.
                    User's current schedule context: $fajrSummary
                    $langInstruction
                    Give actionable, realistic sleep-cycle math, wake-up mission advice, and anti-snooze habits.
                    
                    User question: $cleanQ
                """.trimIndent()

                val accumulated = StringBuilder()
                withTimeout(90_000L) {
                    coachModel.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _coachState.value = CoachUiState.Streaming(accumulated.toString())
                        }
                    }
                }
                val finalText = accumulated.toString()
                if (finalText.isNotBlank()) {
                    _coachState.value = CoachUiState.Success(finalText)
                } else {
                    _coachState.value = CoachUiState.Error("Model returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach generation timed out", e)
                _coachState.value = CoachUiState.Error("Coach response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach generation failed", e)
                _coachState.value = CoachUiState.Error(e.localizedMessage ?: "Sleep coach request failed.")
            }
        }
    }

    private suspend fun saveWallpaperLocally(bitmap: Bitmap): File = withContext(Dispatchers.IO) {
        val dir = File(appContext.filesDir, "wallpapers").apply { mkdirs() }
        val file = File(dir, "dawn_${UUID.randomUUID().toString().replace("-", "").take(12)}.png")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        file
    }
}
