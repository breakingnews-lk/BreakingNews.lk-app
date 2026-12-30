package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.PostImageGenerator
import com.example.ai.PostImageStyle
import com.example.ai.SavedAiCover
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiStudioViewModel"
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String, val style: PostImageStyle) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

data class AiStudioState(
    val prompt: String = "",
    val selectedStyle: PostImageStyle = PostImageStyle.BREAKING_GRAPHIC,
    val stampLogo: Boolean = true,
    val genState: ImageGenUiState = ImageGenUiState.Idle,
    val history: List<SavedAiCover> = emptyList(),
    val statusMessage: String? = null
)

class AiStudioViewModel(
    private val generator: PostImageGenerator
) : ViewModel() {

    private val _state = MutableStateFlow(AiStudioState())
    val state: StateFlow<AiStudioState> = _state.asStateFlow()

    init {
        refreshHistory()
    }

    fun updatePrompt(newPrompt: String) {
        _state.update { it.copy(prompt = newPrompt) }
    }

    fun selectStyle(style: PostImageStyle) {
        _state.update { it.copy(selectedStyle = style) }
    }

    fun setStampLogo(enabled: Boolean) {
        _state.update { it.copy(stampLogo = enabled) }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun prefillPrompt(headline: String) {
        _state.update { it.copy(prompt = headline.trim()) }
    }

    fun refreshHistory() {
        viewModelScope.launch {
            val saved = generator.loadHistory()
            _state.update { it.copy(history = saved) }
        }
    }

    fun generateCover() {
        val current = _state.value
        val cleanPrompt = current.prompt.trim()
        if (cleanPrompt.isBlank()) {
            _state.update {
                it.copy(
                    genState = ImageGenUiState.Error(
                        "Enter a headline or pick one of your synced breakingnews.lk posts first."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(genState = ImageGenUiState.Loading, statusMessage = null) }
            try {
                val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                    generator.generatePostCover(
                        headlineOrPrompt = cleanPrompt,
                        style = current.selectedStyle,
                        stampOfficialLogo = current.stampLogo
                    )
                }
                if (bitmap != null) {
                    generator.saveToInternalHistory(
                        bitmap = bitmap,
                        prompt = cleanPrompt,
                        styleLabel = current.selectedStyle.label
                    )
                    val updatedHistory = generator.loadHistory()
                    _state.update {
                        it.copy(
                            genState = ImageGenUiState.Success(
                                bitmap = bitmap,
                                prompt = cleanPrompt,
                                style = current.selectedStyle
                            ),
                            history = updatedHistory,
                            statusMessage = "Cover image ready! Save or share it for your post."
                        )
                    }
                } else {
                    _state.update {
                        it.copy(genState = ImageGenUiState.Error("No image was returned by the model."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out after 60s", e)
                _state.update {
                    it.copy(
                        genState = ImageGenUiState.Error(
                            "Image generation timed out after 60 seconds. Please try again."
                        )
                    )
                }
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image generation quota exceeded", e)
                _state.update {
                    it.copy(
                        genState = ImageGenUiState.Error(
                            "Image quota exceeded. Ensure the Firebase project is on the Blaze plan or try again later."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI image generation failed", e)
                _state.update {
                    it.copy(
                        genState = ImageGenUiState.Error(
                            e.localizedMessage ?: "AI image generation failed. Check network and Firebase AI setup."
                        )
                    )
                }
            }
        }
    }

    fun saveCurrentToGallery(bitmap: Bitmap) {
        viewModelScope.launch {
            val result = generator.saveToGallery(bitmap)
            _state.update {
                it.copy(
                    statusMessage = result.getOrElse { err ->
                        "Save failed: ${err.localizedMessage ?: "unknown error"}"
                    }
                )
            }
        }
    }

    fun shareCurrent(bitmap: Bitmap, caption: String) {
        viewModelScope.launch {
            try {
                generator.shareBitmap(bitmap, caption)
            } catch (e: Exception) {
                Log.e(TAG, "Share failed", e)
                _state.update {
                    it.copy(statusMessage = "Could not share image: ${e.localizedMessage}")
                }
            }
        }
    }

    class Factory(private val generator: PostImageGenerator) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiStudioViewModel(generator) as T
        }
    }
}
