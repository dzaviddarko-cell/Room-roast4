package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.RoastHistory
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoasterScreen(
    viewModel: RoasterViewModel,
    onSpeakRequested: (String, String) -> Unit,
    onStopSpeakRequested: () -> Unit,
    onCapturePhotoInit: () -> Uri?
) {
    val context = LocalContext.current

    // Observe flow states reactively
    val selectedRoom by viewModel.selectedRoomType.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedRoastLevel.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val imageUri by viewModel.selectedImageUri.collectAsStateWithLifecycle()
    val imagePath by viewModel.selectedImagePath.collectAsStateWithLifecycle()

    val isRoasting by viewModel.isRoasting.collectAsStateWithLifecycle()
    val roastResult by viewModel.roastResult.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val currentSpeakingText by viewModel.currentSpeakingText.collectAsStateWithLifecycle()

    val history by viewModel.roastHistory.collectAsStateWithLifecycle()

    // Activity result launcher for picking image
    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setImage(uri, null)
        }
    }

    // Temporary photo URI holding state
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoUri != null) {
            viewModel.setImage(tempPhotoUri, null)
        }
    }

    // Colors config: Epic Immersive UI Slate, Pink & Purple Theme
    val bgDark = Color(0xFF0A0A0C)
    val cardDark = Color(0xFF131316)
    val accentGreen = Color(0xFF10B981)   // Emerald green accent
    val accentPurple = Color(0xFFA78BFA)  // Immersive purple-400
    val accentPink = Color(0xFFEC4899)    // Immersive pink-500
    val accentYellow = Color(0xFFFBBF24)  // Golden amber alert
    val textWhite = Color(0xFFECEFF4)
    val textGray = Color(0xFF9FABBF)

    // Animated scan line translation for immersive targeting
    val infiniteTransition = rememberInfiniteTransition(label = "scanning")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanner"
    )

    // Glowing scan sound bars
    val audioBarsNum = 8
    val speechPulseList = List(audioBarsNum) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 300 + (index * 80),
                    easing = LinearOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar_$index"
        )
    }

    // Scrollable content layout
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("scaffold"),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = bgDark
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // -- App Immersive Title Block --
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI ENGINE V2.4 / LEVEL: SAVAGE",
                            color = accentPurple,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                fontFamily = FontFamily.Monospace,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            ),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ROASTMASTER",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = textWhite,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.testTag("app_title")
                            )
                            Text(
                                text = ".AI",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = accentPurple,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.drawBehind {
                                    val strokeWidthPx = 2.dp.toPx()
                                    val y = size.height - strokeWidthPx / 2
                                    drawLine(
                                        color = accentPurple,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokeWidthPx
                                    )
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White.copy(alpha = 0.05f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                            .clickable { /* system info dialog */ },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "System Status Settings",
                            tint = textWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // -- Camera / File Loading Target --
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.5f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(32.dp)
                        )
                        .testTag("photo_frame")
                ) {
                    if (imageUri != null) {
                        // Display visual photo feed
                        AsyncImage(
                            model = imageUri,
                            contentDescription = "Target Room Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // Immersive Empty Camera State Viewfinder Placeholder
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable {
                                    pickMediaLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                                    .border(1.dp, accentPurple.copy(alpha = 0.3f), RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Target icon",
                                    tint = accentPurple,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "UPLOAD TARGET VISUALS",
                                color = textWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Align room features for deep analysis",
                                color = textGray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row {
                                Button(
                                    onClick = {
                                        pickMediaLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("gallery_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Library", tint = textWhite)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Gallery", color = textWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Button(
                                    onClick = {
                                        try {
                                            val createdTmp = onCapturePhotoInit()
                                            if (createdTmp != null) {
                                                tempPhotoUri = createdTmp
                                                cameraLauncher.launch(createdTmp)
                                            }
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("camera_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Camera", tint = textWhite)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Snap Camera", color = textWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    // Absolute overlay indicators drawn on top in all states for high sci-fi presence
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val sizeX = size.width
                                val sizeY = size.height

                                val cornerLength = 40f
                                val strokeWidth = 5f
                                val strokeColor = if (isRoasting) accentPink else accentPurple

                                // Top Left Corner
                                drawLine(strokeColor, Offset(16f, 16f), Offset(16f + cornerLength, 16f), strokeWidth)
                                drawLine(strokeColor, Offset(16f, 16f), Offset(16f, 16f + cornerLength), strokeWidth)

                                // Top Right Corner
                                drawLine(strokeColor, Offset(sizeX - 16f, 16f), Offset(sizeX - 16f - cornerLength, 16f), strokeWidth)
                                drawLine(strokeColor, Offset(sizeX - 16f, 16f), Offset(sizeX - 16f, 16f + cornerLength), strokeWidth)

                                // Bottom Left Corner
                                drawLine(strokeColor, Offset(16f, sizeY - 16f), Offset(16f + cornerLength, sizeY - 16f), strokeWidth)
                                drawLine(strokeColor, Offset(16f, sizeY - 16f), Offset(16f, sizeY - 16f - cornerLength), strokeWidth)

                                // Bottom Right Corner
                                drawLine(strokeColor, Offset(sizeX - 16f, sizeY - 16f), Offset(sizeX - 16f - cornerLength, sizeY - 16f), strokeWidth)
                                drawLine(strokeColor, Offset(sizeX - 16f, sizeY - 16f), Offset(sizeX - 16f, sizeY - 16f - cornerLength), strokeWidth)

                                // Center Targeting HUD Reticle
                                drawCircle(
                                    color = strokeColor.copy(alpha = 0.15f),
                                    radius = 70f,
                                    center = Offset(sizeX / 2f, sizeY / 2f),
                                    style = Stroke(width = 2f)
                                )
                                drawCircle(
                                    color = strokeColor.copy(alpha = 0.5f),
                                    radius = 8f,
                                    center = Offset(sizeX / 2f, sizeY / 2f)
                                )
                            }
                    )

                    // Moving scanning laser lines when analyzing
                    if (isRoasting) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.02f)
                                .offset(y = (300 * scanProgress).dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            accentPink,
                                            accentPink.copy(alpha = 0.5f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }

                    // Close / Reset photo button (visible only when image is present)
                    if (imageUri != null) {
                        IconButton(
                            onClick = { viewModel.setImage(null, null) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                .testTag("clear_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Selected Photo",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // -- Parameter Config Segment Cards --
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(24.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 1. Room Type Selection
                    Column {
                        Text(
                            text = "1. TARGET ZONE (ROOM ENVIRONMENT)",
                            color = accentPurple,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        val rooms = listOf("Bedroom", "Living Room", "Kitchen", "Office", "Bathroom", "Disaster Zone")
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rooms.forEach { room ->
                                val selected = selectedRoom == room
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (selected) accentPurple.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.04f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) accentPurple else Color.White.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.selectedRoomType.value = room }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("room_type_$room")
                                ) {
                                    Text(
                                        text = room.uppercase(),
                                        color = if (selected) accentPurple else textWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                    // 2. Roast Severity Level
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "2. THERMAL MASS (ROAST LEVEL)",
                                color = accentPurple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = selectedLevel.uppercase(),
                                color = when (selectedLevel) {
                                    "Gentle Ribbing" -> accentGreen
                                    "Sarcastic Burn" -> accentYellow
                                    else -> accentPink
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val levels = listOf("Gentle Ribbing", "Sarcastic Burn", "Nuclear Destruction")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .padding(4.dp)
                        ) {
                            levels.forEach { level ->
                                val selected = selectedLevel == level
                                val activeColor = when (level) {
                                    "Gentle Ribbing" -> accentGreen
                                    "Sarcastic Burn" -> accentYellow
                                    else -> accentPink
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            if (selected) activeColor.copy(alpha = 0.15f) else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            width = if (selected) 1.dp else 0.dp,
                                            color = if (selected) activeColor else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.selectedRoastLevel.value = level }
                                        .padding(vertical = 12.dp)
                                        .testTag("roast_level_$level"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = level.split(" ")[0].uppercase(),
                                        color = if (selected) activeColor else textGray,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                    // 3. Critizing Voice Selection
                    Column {
                        Text(
                            text = "3. CRITIC TRANSLATOR (VOICE SPEECH)",
                            color = accentPurple,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        val voices = listOf(
                            "Sassy Assistant" to "✨ Sassy Bestie",
                            "British Butler" to "☕ Conde. Butler",
                            "Grizzled Cowboy" to "🤠 Old Cowboy",
                            "Valley Girl" to "🏼 Valley Girl",
                            "Angry Chef" to "🍳 Screaming Chef",
                            "Shakespearean Actor" to "🎭 Drama Stage"
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            voices.forEach { (voiceId, label) ->
                                val selected = selectedVoice == voiceId
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (selected) accentPink.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.04f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) accentPink else Color.White.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.selectedVoice.value = voiceId }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("voice_$voiceId")
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) accentPink else textWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // -- Action Action / Trigger button --
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (isRoasting) {
                        Button(
                            onClick = { },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("roasting_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = cardDark),
                            shape = RoundedCornerShape(16.dp),
                            enabled = false
                        ) {
                            CircularProgressIndicator(
                                color = accentPink,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "CALCULATING BURN MATRIX...",
                                color = accentPink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                onStopSpeakRequested()
                                viewModel.performRoast(context, onSpeakRequested)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .background(
                                    brush = Brush.linearGradient(listOf(accentPurple, accentPink)),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("initiate_roast_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Fire Icon",
                                    tint = textWhite
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "INITIATE ROOM ROAST",
                                    color = textWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // -- Loading funny Terminal outputs / Logs while calculating --
            if (isRoasting) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF2C3247), RoundedCornerShape(12.dp))
                            .padding(top = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(accentPink, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "AI ROASTER LOGS",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = ">> [!] Initializing visual neural targeting feed...",
                                color = textGray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = ">> [+] Selected Roast level: $selectedLevel",
                                color = textGray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = ">> [+] Target compartment: $selectedRoom",
                                color = textGray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = ">> [!] Disabling empathy circuits... [COMPLETED]",
                                color = accentPink,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = ">> [!] Commencing sarcasm compiling flow...",
                                color = textGray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // -- Display of Roasting Error or Warnings / missing key warnings --
            if (errorMessage != null) {
                item {
                    val isMissingKey = errorMessage!!.contains("API KEY")
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMissingKey) Color(0xFF332014) else Color(0xFF33141F)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (isMissingKey) accentYellow else accentPink,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .testTag("error_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Critical Warning",
                                tint = if (isMissingKey) accentYellow else accentPink,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isMissingKey) "CONFIGURATION WARNING" else "SYSTEM CRITICAL CRASH",
                                    color = if (isMissingKey) accentYellow else accentPink,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = errorMessage!!,
                                    color = textWhite,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            // -- Active Roast result output --
            if (roastResult != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardDark),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(accentPurple, accentPink)),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .shadow(16.dp, shape = RoundedCornerShape(24.dp), spotColor = accentPink)
                            .testTag("result_card")
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(accentPink.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                        .border(1.dp, accentPink, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "$selectedVoice Mode".uppercase(),
                                        color = accentPink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Row {
                                    IconButton(
                                        onClick = {
                                            val shareText = "My $selectedRoom room just got absolutely destroyed on $selectedLevel difficulty by $selectedVoice:\n\n\"${roastResult}\"\n\nPlay yourself with AI Room Roaster app!"
                                            val shareIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Roast"))
                                        },
                                        modifier = Modifier.testTag("share_target")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Share text",
                                            tint = textWhite
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    IconButton(
                                        onClick = { onSpeakRequested(roastResult!!, selectedVoice) },
                                        modifier = Modifier.testTag("replay_sound_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Speak roast out loud",
                                            tint = if (isSpeaking) accentPink else textWhite
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "“${roastResult}”",
                                color = textWhite,
                                fontSize = 17.sp,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 24.sp
                            )

                            // Animated audio sound bars drawing when speakingactive
                            if (isSpeaking) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "TRANSCEIVING BIO-AUDIO...",
                                        color = accentPink,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        speechPulseList.forEach { floatAnim ->
                                            Box(
                                                modifier = Modifier
                                                    .width(6.dp)
                                                    .height((16f + (floatAnim.value * 40f)).dp)
                                                    .background(accentPink, RoundedCornerShape(3.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // -- HISTORIC LOGS HEADER --
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.List,
                                            contentDescription = "History Log icon",
                                            tint = textWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HISTORY LOGS [${history.size}]",
                            color = textWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                onStopSpeakRequested()
                                viewModel.clearAllHistory()
                            },
                            modifier = Modifier.testTag("clear_all_button")
                        ) {
                            Text(
                                text = "WIPE DATABASE",
                                color = accentPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // -- Empty historic logs state placeholder --
            if (history.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF2C3247).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Information icon placeholder",
                                tint = textGray.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "HISTORY FILE EMPTY",
                                color = textWhite.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Perform a visual room roast to save a record of your burns",
                                color = textGray,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            // -- History items feed --
            items(history, key = { it.id }) { item ->
                HistoryItemRow(
                    item = item,
                    context = context,
                    isCurrentlySpeaking = isSpeaking && currentSpeakingText == item.roastText,
                    onPlayTts = { onSpeakRequested(item.roastText, item.voiceName) },
                    onDelete = { viewModel.deleteHistoryItem(item) },
                    accentGreen = accentGreen,
                    accentPink = accentPink,
                    accentYellow = accentYellow,
                    cardDark = cardDark,
                    textWhite = textWhite,
                    textGray = textGray
                )
            }
        }
    }
}

@Composable
fun HistoryItemRow(
    item: RoastHistory,
    context: Context,
    isCurrentlySpeaking: Boolean,
    onPlayTts: () -> Unit,
    onDelete: () -> Unit,
    accentGreen: Color,
    accentPink: Color,
    accentYellow: Color,
    cardDark: Color,
    textWhite: Color,
    textGray: Color
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isCurrentlySpeaking) accentPink else Color(0xFF2C3247).copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { expanded = !expanded }
            .testTag("history_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Display Thumbnail photo copy if file holds true
                if (item.imagePath != null && File(item.imagePath).exists()) {
                    AsyncImage(
                        model = File(item.imagePath),
                        contentDescription = "Thumbnail photo of room",
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF202636)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Null thumbnail camera",
                            tint = textGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.roomType.uppercase(),
                            color = textWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    when (item.roastLevel) {
                                        "Gentle Ribbing" -> accentGreen.copy(alpha = 0.15f)
                                        "Sarcastic Burn" -> accentYellow.copy(alpha = 0.15f)
                                        else -> accentPink.copy(alpha = 0.15f)
                                    },
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = item.roastLevel.split(" ")[0].uppercase(),
                                color = when (item.roastLevel) {
                                    "Gentle Ribbing" -> accentGreen
                                    "Sarcastic Burn" -> accentYellow
                                    else -> accentPink
                                },
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Voice: ${item.voiceName}",
                        color = textGray,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Human timestamp string formatter
                    val formattedDate = remember(item.timestamp) {
                        try {
                            val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                            sdf.format(Date(item.timestamp))
                        } catch (e: Exception) {
                            "Historical Log"
                        }
                    }
                    Text(
                        text = formattedDate,
                        color = textGray.copy(alpha = 0.6f),
                        fontSize = 9.sp
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_button_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete item",
                        tint = textGray.copy(alpha = 0.7f)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded || isCurrentlySpeaking,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = Color(0xFF2C3247).copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“${item.roastText}”",
                        color = textWhite,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = {
                                val shareText = "Roast for my ${item.roomType} (${item.roastLevel}):\n\n\"${item.roastText}\"\n\nDestroyed and played out loud by the ${item.voiceName} in the AI Room Roaster app!"
                                val intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Roast"))
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = textWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        IconButton(
                            onClick = onPlayTts,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play voice audio",
                                tint = if (isCurrentlySpeaking) accentPink else accentGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
