package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.example.data.RoastRepository
import com.example.data.RoastRoomDatabase
import com.example.ui.RoasterScreen
import com.example.ui.RoasterViewModel
import com.example.ui.RoasterViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.VoiceTTSHelper

class MainActivity : ComponentActivity() {

    private lateinit var ttsHelper: VoiceTTSHelper
    private lateinit var roasterViewModel: RoasterViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room DB safely
        val db = Room.databaseBuilder(
            applicationContext,
            RoastRoomDatabase::class.java,
            "roast_database"
        )
        .fallbackToDestructiveMigration(true)
        .build()

        val repository = RoastRepository(db.roastHistoryDao())

        // 2. Initialize ViewModel using Factory
        val factory = RoasterViewModelFactory(repository)
        roasterViewModel = ViewModelProvider(this, factory)[RoasterViewModel::class.java]

        // 3. Initialize local TextToSpeech voice translation engine
        ttsHelper = VoiceTTSHelper(
            context = this,
            onSpeakingStarted = {
                val activeRoast = roasterViewModel.roastResult.value
                roasterViewModel.setSpeakingState(true, activeRoast)
            },
            onSpeakingFinished = {
                roasterViewModel.setSpeakingState(false)
            }
        )

        setContent {
            MyApplicationTheme {
                RoasterScreen(
                    viewModel = roasterViewModel,
                    onSpeakRequested = { text, voiceName ->
                        roasterViewModel.setSpeakingState(true, text)
                        ttsHelper.speak(text, voiceName)
                    },
                    onStopSpeakRequested = {
                        ttsHelper.stop()
                        roasterViewModel.setSpeakingState(false)
                    },
                    onCapturePhotoInit = {
                        getTmpPhotoFileUri()
                    }
                )
            }
        }
    }

    // Creates a safe local File URI registered in our FileProvider for Camera saving
    private fun getTmpPhotoFileUri(): Uri {
        val tmpFile = java.io.File(cacheDir, "camera_capture_temp.jpg").apply {
            if (exists()) delete()
            createNewFile()
            deleteOnExit()
        }
        return androidx.core.content.FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            tmpFile
        )
    }

    override fun onStop() {
        super.onStop()
        // Stop speech immediately when user leaves app
        ttsHelper.stop()
        roasterViewModel.setSpeakingState(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up TTS allocation
        ttsHelper.shutdown()
    }
}
