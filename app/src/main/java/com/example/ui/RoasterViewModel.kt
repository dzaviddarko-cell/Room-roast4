package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class RoasterViewModel(private val repository: RoastRepository) : ViewModel() {

    // Selected config state
    val selectedRoomType = MutableStateFlow("Bedroom")
    val selectedRoastLevel = MutableStateFlow("Sarcastic Burn")
    val selectedVoice = MutableStateFlow("Sassy Assistant")

    // Input States
    val selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImagePath = MutableStateFlow<String?>(null)

    // Operation States
    val isRoasting = MutableStateFlow(false)
    val roastResult = MutableStateFlow<String?>(null)
    val errorMessage = MutableStateFlow<String?>(null)

    // Audio Speech States
    val isSpeaking = MutableStateFlow(false)
    val currentSpeakingText = MutableStateFlow<String?>(null)

    // History flows reactively from Room
    val roastHistory: StateFlow<List<RoastHistory>> = repository.allRoasts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setImage(uri: Uri?, localPath: String?) {
        selectedImageUri.value = uri
        selectedImagePath.value = localPath
        errorMessage.value = null
    }

    fun setSpeakingState(speaking: Boolean, text: String? = null) {
        isSpeaking.value = speaking
        currentSpeakingText.value = text
    }

    fun clearResult() {
        roastResult.value = null
        errorMessage.value = null
    }

    // Main action
    fun performRoast(context: Context, onTtsStartNeeded: (String, String) -> Unit) {
        val uri = selectedImageUri.value
        if (uri == null) {
            errorMessage.value = "Please choose or take a photo of your room first!"
            return
        }

        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "GEMINI_API_KEY") {
            errorMessage.value = "API KEY MISSING!\nTo activate features, please go to the 'Secrets' panel in AI Studio and configure GEMINI_API_KEY."
            return
        }

        isRoasting.value = true
        errorMessage.value = null
        roastResult.value = null

        val roomType = selectedRoomType.value
        val roastLevel = selectedRoastLevel.value
        val voiceName = selectedVoice.value

        viewModelScope.launch {
            try {
                // Resize and decode bitmap in dispatcher IO
                val base64Image = withContext(Dispatchers.IO) {
                    val inputStreams = context.contentResolver.openInputStream(uri)
                    val rawBitmap = BitmapFactory.decodeStream(inputStreams) ?: return@withContext null
                    val scaledBitmap = scaleBitmapDown(rawBitmap, 800)
                    val outputStream = ByteArrayOutputStream()
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
                    Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
                }

                if (base64Image == null) {
                    errorMessage.value = "Failed to process photo. Please try another image."
                    isRoasting.value = false
                    return@launch
                }

                // Construct prompt
                val voicePrompts = mapOf(
                    "Grizzled Cowboy" to "Activate: Grizzled Cowboy. Speak like an old, word-chewing Southern cowboy drawling about dirty saloons or neglected horse stables. Start with 'Well, partner...'",
                    "Sassy Assistant" to "Activate: Sassy Assistant. Speak like a sassy, highly opinionated, brutally honest best-friend using modern slang. Keep it real. Start with 'Oh honey...' or 'No way...'",
                    "British Butler" to "Activate: British Butler. Speak like a dry, condescending British butler giving elegant, upper-class aristocratic insults. Start with 'My word...' or 'My deepest apologies, sir/madam, but...'",
                    "Valley Girl" to "Activate: Valley Girl. Speak like a highly judgmental Valley Girl saying 'like' and 'literally' in absolute disgust. Start with 'Oh my god, literally...'",
                    "Angry Chef" to "Activate: Angry Chef. Speak like a screaming Michelin-star chef who discovers a massive health and safety hazard. Start with 'Shut it down!...' or 'What is this?!...'",
                    "Shakespearean Actor" to "Activate: Shakespearean Actor. Speak like a highly dramatic Elizabethan stage actor. Start with 'Alas...'"
                )

                val levelPrompts = mapOf(
                    "Gentle Ribbing" to "Ribbing mode: keep it relatively playful and mild, just affectionate bantering.",
                    "Sarcastic Burn" to "Sarcastic mode: make it witty, deeply ironic, and smart.",
                    "Nuclear Destruction" to "Savage mode: absolutely annihilate this room. Tear it to pieces with zero sympathy."
                )

                val voiceDetail = voicePrompts[voiceName] ?: ""
                val levelDetail = levelPrompts[roastLevel] ?: ""

                val prompt = """
                    Write a humorous roast for a room of type: $roomType.
                    ROAST INTENSITY LEVEL: $roastLevel. More guidelines: $levelDetail
                    ADOPT SCRIPT PERSONALITY: $voiceName. More guidelines: $voiceDetail
                    
                    Write 2 to 4 sentences maximum. Make it incredibly funny, snappy, punchy, and highly descriptive of the visible clutter, organization issues, or design disasters in this room photo. Focus on specific visible elements if possible. Return ONLY the roast text itself. No extra formatting tools or introductory boilerplate!
                """.trimIndent()

                val request = GeminiRequest(
                    contents = listOf(
                        Content(
                            parts = listOf(
                                Part(text = prompt),
                                Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                            )
                        )
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(apiKey, request)
                }

                val roastText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (roastText != null) {
                    roastResult.value = roastText

                    // Save permanent copy of the image to internal files dir
                    val savedPath = withContext(Dispatchers.IO) {
                        saveImageToInternalStorage(context, uri)
                    }

                    // Save to Room DB
                    val historyItem = RoastHistory(
                        roomType = roomType,
                        roastLevel = roastLevel,
                        voiceName = voiceName,
                        roastText = roastText,
                        imagePath = savedPath
                    )
                    repository.insert(historyItem)

                    // Auto-speak roast results
                    onTtsStartNeeded(roastText, voiceName)
                } else {
                    errorMessage.value = "Gemini returned empty candidate response. Please check image or prompt configuration."
                }

            } catch (e: Exception) {
                e.printStackTrace()
                errorMessage.value = "Roast calculation error: ${e.localizedMessage ?: e.message}"
            } finally {
                isRoasting.value = false
            }
        }
    }

    // Actions on history items
    fun deleteHistoryItem(item: RoastHistory) {
        viewModelScope.launch {
            // Delete accompanying local file if exists
            item.imagePath?.let { path ->
                try {
                    val file = File(path)
                    if (file.exists()) file.delete()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            repository.deleteById(item.id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            // Clean up files in cache files directory
            roastHistory.value.forEach { item ->
                item.imagePath?.let { path ->
                    try {
                        val file = File(path)
                        if (file.exists()) file.delete()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            repository.clearAll()
        }
    }

    // Helper functions
    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val originalWidth = bitmap.width
        val originalHeight = bitmap.height
        var newWidth = originalWidth
        var newHeight = originalHeight

        if (originalWidth > originalHeight) {
            if (originalWidth > maxDimension) {
                newHeight = (maxDimension * originalHeight) / originalWidth
                newWidth = maxDimension
            }
        } else if (originalHeight > originalWidth) {
            if (originalHeight > maxDimension) {
                newWidth = (maxDimension * originalWidth) / originalHeight
                newHeight = maxDimension
            }
        } else {
            if (originalHeight > maxDimension) {
                newWidth = maxDimension
                newHeight = maxDimension
            }
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun saveImageToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val file = File(context.filesDir, "roast_img_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

class RoasterViewModelFactory(private val repository: RoastRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RoasterViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RoasterViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
