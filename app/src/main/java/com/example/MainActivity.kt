package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.TaskEntity
import com.example.data.TaskRepository
import com.example.speech.SpeechHelper
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.ChatMessage
import com.example.ui.locale.Translations
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var speechHelper: SpeechHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Setup local Room database persistence
        val database = AppDatabase.getDatabase(this)
        val repository = TaskRepository(database.taskDao())
        val factory = MainViewModelFactory(repository)

        setContent {
            MaterialTheme {
                val viewModel: MainViewModel = viewModel(factory = factory)
                val currentLang by viewModel.language.collectAsStateWithLifecycle()
                val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
                val tasks by viewModel.tasks.collectAsStateWithLifecycle()
                val chatLogs by viewModel.chatLogs.collectAsStateWithLifecycle()
                val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
                val isListening by viewModel.isListening.collectAsStateWithLifecycle()
                val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

                var isUnlocked by remember { mutableStateOf(false) }

                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val haptic = LocalHapticFeedback.current

                // Check and request microphone permission
                var hasSpeechPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    hasSpeechPermission = isGranted
                    if (isGranted) {
                        Toast.makeText(context, "Microphone access granted!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Voice simulation activated.", Toast.LENGTH_LONG).show()
                    }
                }

                // Initial setup for Speech Helper & Text-To-Speech
                DisposableEffect(Unit) {
                    speechHelper = SpeechHelper(
                        context = context,
                        onSpeechResult = { text ->
                            // Custom "hey kan" hotword check: if spoken trigger keyword, play didi beep!
                            val isTriggerWord = text.lowercase().contains("hey kan") ||
                                                text.contains("안녕 키") ||
                                                text.contains("헤이 키") ||
                                                text.contains("嘿 坎") ||
                                                text.contains("ヘイカン")
                            if (isTriggerWord) {
                                speechHelper?.playDiDiSound()
                            }
                            viewModel.processVoiceInput(text)
                        },
                        onPartialResult = { _ -> },
                        onListeningStateChanged = { active ->
                            viewModel.setListening(active)
                        },
                        onError = { error ->
                            android.util.Log.w("KanAssistant", "Speech error: $error")
                        }
                    )

                    onDispose {
                        speechHelper?.release()
                    }
                }

                // Update speech language helper configuration
                LaunchedEffect(currentLang) {
                    speechHelper?.setLanguage(currentLang)
                }

                // Listen to main speak events from viewModel to guide the user aloud
                LaunchedEffect(Unit) {
                    viewModel.speakEvent.collectLatest { reply ->
                        speechHelper?.speak(reply)
                    }
                }

                // Listen to sound play triggers
                LaunchedEffect(Unit) {
                    viewModel.soundEvent.collectLatest {
                        speechHelper?.playDiDiSound()
                    }
                }

                // Display brief status toast notification
                LaunchedEffect(statusMsg) {
                    if (statusMsg.isNotBlank()) {
                        Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                        viewModel.clearStatus()
                    }
                }

                // Main Layout with Cover-Bleed Natural Backdrop and liquid glass components
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1A16)) // Organic forest deep-green base color
                ) {
                    // Fullscreen natural background image with organic misty forest vibes
                    Image(
                        painter = painterResource(id = R.drawable.img_natural_bg),
                        contentDescription = "Serene Forest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Slow floating organic shimmer effects
                    NaturalAmbientEffects()

                    // Subtle ambient overlay to enrich glass contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x11000000),
                                        Color(0x4407120D),
                                        Color(0x88030806)
                                    )
                                )
                            )
                    )

                    // Dynamic LockScreen or Main Scaffold content
                    AnimatedContent(
                        targetState = isUnlocked,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                        },
                        label = "LockScreenTransition"
                    ) { unlocked ->
                        if (!unlocked) {
                            LiquidGlassLockScreen(
                                currentLang = currentLang,
                                onLanguageSelected = { lang ->
                                    triggerSystemHaptic(context, haptic)
                                    viewModel.setLanguage(lang)
                                },
                                onUnlock = {
                                    triggerSystemHaptic(context, haptic)
                                    isUnlocked = true
                                }
                            )
                        } else {
                            Scaffold(
                                containerColor = Color.Transparent,
                                topBar = {
                                    FrostedGlassHeader(
                                        currentLang = currentLang,
                                        currentScreen = currentScreen,
                                        onLanguageChange = { lang ->
                                            triggerSystemHaptic(context, haptic)
                                            viewModel.setLanguage(lang)
                                        }
                                    )
                                },
                                bottomBar = {
                                    FrostedGlassBottomNavBar(
                                        currentScreen = currentScreen,
                                        currentLang = currentLang,
                                        onScreenChange = { screen ->
                                            triggerSystemHaptic(context, haptic)
                                            viewModel.setScreen(screen)
                                        }
                                    )
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    // Smooth Horizontal Slide Transition between main view screens
                                    AnimatedContent(
                                        targetState = currentScreen,
                                        transitionSpec = {
                                            (slideInHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            ) { width -> width }) + fadeIn() togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            ) { width -> -width }) + fadeOut()
                                        },
                                        label = "ScreenTransition"
                                    ) { targetScreen ->
                                        when (targetScreen) {
                                            "dashboard" -> DashboardScreen(
                                                tasks = tasks,
                                                currentLang = currentLang,
                                                onTaskToggle = { task ->
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.toggleTask(task)
                                                },
                                                onMicrophoneTap = {
                                                    triggerSystemHaptic(context, haptic)
                                                    if (!hasSpeechPermission) {
                                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    } else {
                                                        if (isListening) {
                                                            speechHelper?.stopListening()
                                                        } else {
                                                            speechHelper?.startListening()
                                                        }
                                                    }
                                                },
                                                onNavigate = { screen ->
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.setScreen(screen)
                                                }
                                            )

                                            "tasks" -> TasksScreen(
                                                tasks = tasks,
                                                currentLang = currentLang,
                                                onAddTask = { title, category ->
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.addNewTask(title, category)
                                                },
                                                onToggleCompletion = { task ->
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.toggleTask(task)
                                                },
                                                onDeleteTask = { id ->
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.deleteTask(id)
                                                },
                                                onClearCompleted = {
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.deleteCompleted()
                                                }
                                            )

                                            "assistant" -> AssistantScreen(
                                                chatLogs = chatLogs,
                                                isThinking = isThinking,
                                                isListening = isListening,
                                                currentLang = currentLang,
                                                onMicTap = {
                                                    triggerSystemHaptic(context, haptic)
                                                    if (!hasSpeechPermission) {
                                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    } else {
                                                        if (isListening) {
                                                            speechHelper?.stopListening()
                                                        } else {
                                                            speechHelper?.startListening()
                                                        }
                                                    }
                                                },
                                                onSimulateInput = { simulatedInput ->
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.processVoiceInput(simulatedInput)
                                                }
                                            )

                                            "settings" -> SettingsScreen(
                                                currentLang = currentLang,
                                                onLanguageChange = { lang ->
                                                    triggerSystemHaptic(context, haptic)
                                                    viewModel.setLanguage(lang)
                                                },
                                                onPlaySound = {
                                                    triggerSystemHaptic(context, haptic)
                                                    speechHelper?.playDiDiSound()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun triggerSystemHaptic(context: Context, haptic: androidx.compose.ui.hapticfeedback.HapticFeedback) {
        try {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(40)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

// Reusable Liquid Glass Styling modifier with highly striking refractive glass reflections
fun Modifier.glassmorphic(
    cornerRadius: Dp = 24.dp,
    borderWidth: Dp = 1.dp,
    alpha: Float = 0.10f,
    borderColor: Color = Color.White,
    tintColor: Color = Color.White
): Modifier = this
    .border(
        width = borderWidth,
        brush = Brush.linearGradient(
            colors = listOf(
                borderColor.copy(alpha = 0.35f),
                borderColor.copy(alpha = 0.03f),
                Color.Transparent,
                borderColor.copy(alpha = 0.15f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )
    .background(
        brush = Brush.linearGradient(
            colors = listOf(
                tintColor.copy(alpha = alpha + 0.07f),
                tintColor.copy(alpha = alpha),
                tintColor.copy(alpha = alpha * 0.4f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )
    .clip(RoundedCornerShape(cornerRadius))

// Reusable Legacy Liquid Glass modifier for compatibility across files
fun Modifier.liquidGlassStyle(
    cornerRadius: Float = 20f,
    glowingGlintAlpha: Float = 0.35f,
    backgroundAlpha: Float = 0.12f,
    borderColor: Color = Color.White,
    tintColor: Color = Color.White
): Modifier = this
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                borderColor.copy(alpha = glowingGlintAlpha),
                borderColor.copy(alpha = 0.02f),
                Color.Transparent,
                borderColor.copy(alpha = glowingGlintAlpha * 0.4f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius.dp)
    )
    .background(
        brush = Brush.linearGradient(
            colors = listOf(
                tintColor.copy(alpha = backgroundAlpha + 0.08f),
                tintColor.copy(alpha = backgroundAlpha),
                tintColor.copy(alpha = backgroundAlpha * 0.5f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius.dp)
    )
    .clip(RoundedCornerShape(cornerRadius.dp))

// High fidelity customizable Liquid Glass Button component
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glowingColor: Color = Color(0xFF00FF77), // Emerald green highlight
    content: @Composable RowScope.() -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .liquidGlassStyle(
                cornerRadius = 14f,
                glowingGlintAlpha = 0.50f,
                backgroundAlpha = 0.18f,
                borderColor = glowingColor,
                tintColor = glowingColor
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

// Breathtaking organic particle and morning-light shimmer backdrop
@Composable
fun NaturalAmbientEffects() {
    val infiniteTransition = rememberInfiniteTransition(label = "NaturalAmbientTransition")

    // Slow shimmering sunbeam alpha
    val sunbeamAlpha by infiniteTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SunbeamAlpha"
    )

    // Environmental floating spore coordinate & alpha animations
    val floatY1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -150f,
        animationSpec = infiniteRepeatable(
            animation = tween(8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "FloatY1"
    )
    val floatX1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 70f,
        animationSpec = infiniteRepeatable(
            animation = tween(8500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FloatX1"
    )

    val floatY2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -110f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "FloatY2"
    )
    val floatX2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -90f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FloatX2"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // 1. Warm golden morning sunbeam filter from top-right corner
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFDE7).copy(alpha = sunbeamAlpha),
                    Color(0xFFCCFF00).copy(alpha = sunbeamAlpha * 0.42f),
                    Color.Transparent
                ),
                center = androidx.compose.ui.geometry.Offset(width * 0.88f, height * 0.05f),
                radius = width * 0.70f
            )
        )

        // 2. Bioluminescent floating fireflies/ambient dust particles
        // Spore 1 (Emerald light glow)
        val p1X = width * 0.15f + floatX1.dp.toPx()
        val p1Y = height * 0.75f + floatY1.dp.toPx()
        drawCircle(
            color = Color(0xFF00FF77).copy(alpha = 0.55f),
            radius = 5.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(p1X, p1Y)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF00FF77).copy(alpha = 0.25f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(p1X, p1Y),
                radius = 20.dp.toPx()
            )
        )

        // Spore 2 (Warm forest gold glow)
        val p2X = width * 0.80f + floatX2.dp.toPx()
        val p2Y = height * 0.55f + floatY2.dp.toPx()
        drawCircle(
            color = Color(0xFFFFD54F).copy(alpha = 0.50f),
            radius = 7.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(p2X, p2Y)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFD54F).copy(alpha = 0.20f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(p2X, p2Y),
                radius = 26.dp.toPx()
            )
        )
    }
}

// APP TOP HEADER CONTROLLER
@Composable
fun FrostedGlassHeader(
    currentLang: String,
    currentScreen: String,
    onLanguageChange: (String) -> Unit
) {
    var expandedLangMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .glassmorphic(cornerRadius = 20.dp, alpha = 0.10f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Logo and Title Block
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF2E7D32), Color(0xFF00ACC1))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Voice Logo",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = Translations.get("app_title", currentLang),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Translations.get("app_subtitle", currentLang),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Quick Language Selector Button
            Box {
                val currentLItem = Translations.languages.firstOrNull { it.code == currentLang }
                TextButton(
                    onClick = { expandedLangMenu = true },
                    modifier = Modifier
                        .testTag("language_selector_btn")
                        .glassmorphic(cornerRadius = 14.dp, alpha = 0.08f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = currentLItem?.flag ?: "🇺🇸", fontSize = 16.sp)
                        Text(
                            text = currentLItem?.name ?: "En",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Lang drop",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = expandedLangMenu,
                    onDismissRequest = { expandedLangMenu = false },
                    modifier = Modifier
                        .background(Color(0xE60D1E16))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                ) {
                    Translations.languages.forEach { language ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = language.flag, fontSize = 20.sp)
                                    Text(text = language.name, color = Color.White, fontSize = 14.sp)
                                }
                            },
                            onClick = {
                                onLanguageChange(language.code)
                                expandedLangMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

// BOTTOM SYSTEM NAVIGATION NAVIGATION BAR
@Composable
fun FrostedGlassBottomNavBar(
    currentScreen: String,
    currentLang: String,
    onScreenChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
            .glassmorphic(cornerRadius = 24.dp, alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavBarItem(
                title = Translations.get("dashboard", currentLang),
                icon = Icons.Default.Dashboard,
                isSelected = currentScreen == "dashboard",
                testTag = "nav_dashboard_btn",
                onClick = { onScreenChange("dashboard") }
            )

            NavBarItem(
                title = Translations.get("tasks", currentLang),
                icon = Icons.Default.ListAlt,
                isSelected = currentScreen == "tasks",
                testTag = "nav_tasks_btn",
                onClick = { onScreenChange("tasks") }
            )

            NavBarItem(
                title = Translations.get("assistant", currentLang),
                icon = Icons.Default.RecordVoiceOver,
                isSelected = currentScreen == "assistant",
                testTag = "nav_assistant_btn",
                onClick = { onScreenChange("assistant") }
            )

            NavBarItem(
                title = Translations.get("settings", currentLang),
                icon = Icons.Default.Tune,
                isSelected = currentScreen == "settings",
                testTag = "nav_settings_btn",
                onClick = { onScreenChange("settings") }
            )
        }
    }
}

@Composable
fun RowScope.NavBarItem(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val selectionScale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "NavTabScale"
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .scale(selectionScale),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) Color.White.copy(alpha = 0.22f) else Color.Transparent
                )
                .border(
                    width = if (isSelected) 1.dp else 0.dp,
                    color = if (isSelected) Color.White.copy(alpha = 0.35f) else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) Color(0xFF00FF77) else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = title,
            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.5f),
            fontSize = 9.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// SCREEN 1: THE INSIGHT DASHBOARD SCREEN
@Composable
fun DashboardScreen(
    tasks: List<TaskEntity>,
    currentLang: String,
    onTaskToggle: (TaskEntity) -> Unit,
    onMicrophoneTap: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val completedCount = tasks.count { it.isCompleted }
    val remainingCount = tasks.count { !it.isCompleted }
    val totalCount = tasks.size
    val completionRatio = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Welcome and Status indicator glass block
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphic(
                        cornerRadius = 24.dp,
                        alpha = 0.12f,
                        borderColor = Color(0xFF00FF77),
                        tintColor = Color(0xFF06150F)
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Translations.get("status_connected", currentLang),
                            color = Color(0xFF00FF77),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00FF77))
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = Translations.get("voice_trigger_note", currentLang),
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Circular Glass progress ring block
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphic(
                        cornerRadius = 24.dp,
                        alpha = 0.10f,
                        borderColor = Color(0xFF00E5FF),
                        tintColor = Color(0xFF021014)
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Drawing modern glowing arcs for progress tracker
                        val stroke = Stroke(width = 12f, cap = StrokeCap.Round)
                        Canvas(modifier = Modifier.size(120.dp)) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.15f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFF00FF77),
                                        Color(0xFF00E5FF),
                                        Color(0xFF00FF77)
                                    )
                                ),
                                startAngle = -90f,
                                sweepAngle = completionRatio * 360f,
                                useCenter = false,
                                style = stroke
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(completionRatio * 100).toInt()}%",
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "$completedCount / $totalCount",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = Translations.get("task_completed", currentLang),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Action Quick Access Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Main "Speak to Kan" bubble launcher
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlassStyle(
                            cornerRadius = 22f,
                            glowingGlintAlpha = 0.45f,
                            backgroundAlpha = 0.14f,
                            borderColor = Color(0xFF00E5FF),
                            tintColor = Color(0xFF00E5FF)
                        )
                        .clickable { onNavigate("assistant") }
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Mic",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = Translations.get("tap_to_speak", currentLang),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Shortcuts list view launcher
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlassStyle(
                            cornerRadius = 22f,
                            glowingGlintAlpha = 0.45f,
                            backgroundAlpha = 0.14f,
                            borderColor = Color(0xFFFFD54F),
                            tintColor = Color(0xFFFFD54F)
                        )
                        .clickable { onNavigate("tasks") }
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = "Manage",
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = Translations.get("tasks", currentLang),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Quick active tasks peek
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = Translations.get("task_uncompleted", currentLang),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                if (tasks.none { !it.isCompleted }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassmorphic(cornerRadius = 20.dp, alpha = 0.08f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = Translations.get("no_tasks", currentLang),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val activeList = tasks.filter { !it.isCompleted }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeList.take(3).forEach { task ->
                            DashboardTaskBubble(task = task, onCheck = { onTaskToggle(task) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardTaskBubble(
    task: TaskEntity,
    onCheck: () -> Unit
) {
    val catColor = when (task.category) {
        "Work" -> Color(0xFFFFB300)
        "Shopping" -> Color(0xFFFF4081)
        "Ideas" -> Color(0xFFB046FF)
        else -> Color(0xFF00E5FF)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassmorphic(
                cornerRadius = 18.dp,
                alpha = 0.10f,
                borderColor = catColor.copy(alpha = 0.45f),
                tintColor = Color(0xFF030D09)
            )
            .clickable { onCheck() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Unchecked",
                    tint = catColor.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = task.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .glassmorphic(cornerRadius = 10.dp, alpha = 0.08f, borderColor = catColor.copy(alpha = 0.3f))
                    .background(catColor.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = task.category,
                    color = catColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// SCREEN 2: TASKS MANAGER SCREEN
@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    currentLang: String,
    onAddTask: (String, String) -> Unit,
    onToggleCompletion: (TaskEntity) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onClearCompleted: () -> Unit
) {
    var newTaskTitle by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Personal") }

    val categories = listOf("Personal", "Work", "Shopping", "Ideas")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Quick task insert drawer card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphic(
                        cornerRadius = 24.dp,
                        alpha = 0.12f,
                        borderColor = Color(0xFF00FF77),
                        tintColor = Color(0xFF061510)
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Create New Task",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = newTaskTitle,
                        onValueChange = { newTaskTitle = java.text.Normalizer.normalize(it, java.text.Normalizer.Form.NFC) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_task_input"),
                        placeholder = { Text("What is on your mind?...", color = Color.White.copy(alpha = 0.5f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF00FF77),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        singleLine = true
                    )

                    // Category Pill Row inside task adder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { category ->
                            val isSelected = selectedCategory == category
                            val displayLabel = Translations.get("category_${category.lowercase()}", currentLang)
                            val catColor = when (category) {
                                "Work" -> Color(0xFFFFB300)
                                "Shopping" -> Color(0xFFFF4081)
                                "Ideas" -> Color(0xFFB046FF)
                                else -> Color(0xFF00E5FF)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .liquidGlassStyle(
                                        cornerRadius = 12f,
                                        glowingGlintAlpha = if (isSelected) 0.6f else 0.2f,
                                        backgroundAlpha = if (isSelected) 0.22f else 0.08f,
                                        borderColor = if (isSelected) catColor else Color.White.copy(alpha = 0.15f),
                                        tintColor = if (isSelected) catColor else Color.White
                                    )
                                    .clickable { selectedCategory = category }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayLabel,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                               )
                            }
                        }
                    }

                    // Confirm submit button redesigned with majestic LiquidGlassButton!
                    LiquidGlassButton(
                        onClick = {
                            if (newTaskTitle.isNotBlank()) {
                                onAddTask(newTaskTitle, selectedCategory)
                                newTaskTitle = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_task_add_btn"),
                        glowingColor = Color(0xFF00FF77)
                    ) {
                        Text("Add Task Manually", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        // List Operations header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${Translations.get("tasks", currentLang)} (${tasks.size})",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                TextButton(
                    onClick = { onClearCompleted() },
                    modifier = Modifier.testTag("clear_completed_btn")
                ) {
                    Text(
                        text = Translations.get("cmd_clear", currentLang),
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Entire dynamic scroll list of tasks representing liquid glass bubble cells
        if (tasks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassmorphic(cornerRadius = 24.dp, alpha = 0.07f)
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Translations.get("no_tasks", currentLang),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            itemsIndexed(tasks, key = { _, item -> item.id }) { index, task ->
                TaskManagerCell(
                    index = index + 1,
                    task = task,
                    onToggle = { onToggleCompletion(task) },
                    onDelete = { onDeleteTask(task.id) }
                )
            }
        }
    }
}

@Composable
fun TaskManagerCell(
    index: Int,
    task: TaskEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val catColor = when (task.category) {
        "Work" -> Color(0xFFFFB300)
        "Shopping" -> Color(0xFFFF4081)
        "Ideas" -> Color(0xFFB046FF)
        else -> Color(0xFF00E5FF)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .glassmorphic(
                cornerRadius = 18.dp,
                alpha = 0.10f,
                borderColor = if (task.isCompleted) Color.White.copy(alpha = 0.15f) else catColor.copy(alpha = 0.45f),
                tintColor = Color(0xFF030D09)
            )
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Task index circular cell
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.18f))
                        .border(1.dp, catColor.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "$index", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }

                // Checkbox
                IconButton(onClick = onToggle, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Toggle",
                        tint = if (task.isCompleted) Color(0xFF00FF77) else catColor.copy(alpha = 0.7f)
                    )
                }

                Text(
                    text = task.title,
                    color = if (task.isCompleted) Color.White.copy(alpha = 0.45f) else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Category tag & delete button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .glassmorphic(cornerRadius = 8.dp, alpha = 0.08f, borderColor = catColor.copy(alpha = 0.25f))
                        .background(catColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = task.category,
                        color = catColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete task",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// SCREEN 3: ASK KAN / SPECIAL AI SPEECH INTERACTION BOARD
@Composable
fun AssistantScreen(
    chatLogs: List<ChatMessage>,
    isThinking: Boolean,
    isListening: Boolean,
    currentLang: String,
    onMicTap: () -> Unit,
    onSimulateInput: (String) -> Unit
) {
    var simulatorText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // High Thinking glowing fluid orb block with state-dependent border neon
        val stateColor = if (isListening) Color(0xFFFF1744) else if (isThinking) Color(0xFFA020F0) else Color(0xFF00FF77)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassmorphic(
                    cornerRadius = 24.dp,
                    alpha = 0.08f,
                    borderColor = stateColor.copy(alpha = 0.45f),
                    tintColor = Color(0xFF04100B)
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VoiceWaveVisualizer(isThinking = isThinking, isListening = isListening)

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isThinking) {
                        Translations.get("thinking", currentLang)
                    } else if (isListening) {
                        Translations.get("listening", currentLang)
                    } else {
                        Translations.get("say_something", currentLang)
                    },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Logs Scroll Panel (Frosted glass blocks)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
                .glassmorphic(
                    cornerRadius = 24.dp,
                    alpha = 0.12f,
                    borderColor = Color.White.copy(alpha = 0.18f),
                    tintColor = Color(0xFF020A07)
                )
                .padding(12.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                reverseLayout = true
            ) {
                // Show latest messages first
                val reversedLogs = chatLogs.reversed()
                itemsIndexed(reversedLogs) { _, message ->
                    ChatBubbleCell(message = message)
                }
            }
        }

        // Voice Command Simulator & Handsless MIC activator
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Simulator direct typing field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphic(
                        cornerRadius = 20.dp,
                        alpha = 0.14f,
                        borderColor = Color(0xFF00E5FF).copy(alpha = 0.35f),
                        tintColor = Color(0xFF030D09)
                    )
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = simulatorText,
                        onValueChange = { simulatorText = java.text.Normalizer.normalize(it, java.text.Normalizer.Form.NFC) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_simulator_input"),
                        placeholder = { Text("Simulate spoken voice command...", color = Color.White.copy(alpha = 0.5f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true
                    )

                    IconButton(
                        onClick = {
                            if (simulatorText.isNotBlank()) {
                                onSimulateInput(simulatorText)
                                simulatorText = ""
                            }
                        },
                        modifier = Modifier
                            .testTag("voice_simulator_submit_btn")
                            .liquidGlassStyle(
                                cornerRadius = 18f,
                                glowingGlintAlpha = 0.6f,
                                backgroundAlpha = 0.25f,
                                borderColor = Color(0xFF00E5FF),
                                tintColor = Color(0xFF00E5FF)
                            )
                            .size(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }

            // Large tactile record mic button
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val micScale by animateFloatAsState(
                    targetValue = if (isListening) 1.25f else 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(800, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "MicScale"
                )

                val micColor = if (isListening) Color(0xFFFF1744) else Color(0xFF00FF77)
                Box(
                    modifier = Modifier
                        .scale(if (isListening) micScale else 1.0f)
                        .size(72.dp)
                        .liquidGlassStyle(
                            cornerRadius = 36f,
                            glowingGlintAlpha = 0.7f,
                            backgroundAlpha = 0.45f,
                            borderColor = micColor,
                            tintColor = micColor
                        )
                        .clickable { onMicTap() }
                        .testTag("microphone_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Speak mic",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
    }
}

// Beautiful Futuristic Voice/Chat Wave Equalizer Visualizer
@Composable
fun VoiceWaveVisualizer(isThinking: Boolean, isListening: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "WaveVisualizerTransition")

    val barCount = 5
    val animations = (0 until barCount).map { index ->
        val duration = when (index) {
            0 -> 600
            1 -> 450
            2 -> 700
            3 -> 520
            else -> 630
        }
        val maxVal = if (isThinking) 1.0f else if (isListening) 0.85f else 0.35f
        val minVal = if (isThinking) 0.25f else if (isListening) 0.3f else 0.12f

        infiniteTransition.animateFloat(
            initialValue = minVal,
            targetValue = maxVal,
            animationSpec = infiniteRepeatable(
                animation = tween(duration, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "WaveBarHeight_$index"
        )
    }

    Row(
        modifier = Modifier
            .height(96.dp)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val baseColors = if (isListening) {
            listOf(Color(0xFFFF1744), Color(0xFFFF5252))
        } else if (isThinking) {
            listOf(Color(0xFFA020F0), Color(0xFF18FFFF), Color(0xFF00FF77))
        } else {
            listOf(Color(0xFF00FF77), Color(0xFF00E5FF))
        }

        animations.forEachIndexed { i, scaleState ->
            val barHeight = 60.dp * scaleState.value
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            colors = baseColors
                        )
                    )
            )
        }
    }
}

// Chat log frosted item bubble
@Composable
fun ChatBubbleCell(message: ChatMessage) {
    val isUser = message.sender == "user"
    val bubbleColor = if (isUser) Color(0xFF00E5FF) else Color(0xFF00FF77)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .liquidGlassStyle(
                    cornerRadius = 16f,
                    glowingGlintAlpha = 0.45f,
                    backgroundAlpha = 0.16f,
                    borderColor = bubbleColor.copy(alpha = 0.5f),
                    tintColor = bubbleColor
                )
                .padding(12.dp)
        ) {
            Column {
                Text(
                    text = if (isUser) "You" else "Kan",
                    color = bubbleColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.text,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// SCREEN 4: SYSTEM SETTINGS OVERVIEW
@Composable
fun SettingsScreen(
    currentLang: String,
    onLanguageChange: (String) -> Unit,
    onPlaySound: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // System Speak Language Selection Block
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphic(
                        cornerRadius = 24.dp,
                        alpha = 0.12f,
                        borderColor = Color(0xFF00FF77).copy(alpha = 0.35f),
                        tintColor = Color(0xFF061510)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = Translations.get("language_setting", currentLang),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Translations.languages.forEach { language ->
                        val isSelected = currentLang == language.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lang_row_${language.code}")
                                .liquidGlassStyle(
                                    cornerRadius = 14f,
                                    glowingGlintAlpha = if (isSelected) 0.6f else 0.15f,
                                    backgroundAlpha = if (isSelected) 0.22f else 0.05f,
                                    borderColor = if (isSelected) Color(0xFF00FF77) else Color.White.copy(alpha = 0.15f),
                                    tintColor = if (isSelected) Color(0xFF00FF77) else Color.White
                                )
                                .clickable { onLanguageChange(language.code) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = language.flag, fontSize = 22.sp)
                                Text(
                                    text = language.name,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = Color(0xFF00FF77)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tactile Haptics Tester panel using custom LiquidGlassButton!
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphic(
                        cornerRadius = 24.dp,
                        alpha = 0.10f,
                        borderColor = Color(0xFF00E5FF).copy(alpha = 0.35f),
                        tintColor = Color(0xFF02100E)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Vibration & Audio",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    LiquidGlassButton(
                        onClick = { onPlaySound() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_sound_btn"),
                        glowingColor = Color(0xFF00E5FF)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Sound Test", tint = Color.White)
                            Text(text = "Play Di-Di Test Sound", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Voice instruction guide helper box
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphic(
                        cornerRadius = 24.dp,
                        alpha = 0.10f,
                        borderColor = Color(0xFFFFD54F).copy(alpha = 0.35f),
                        tintColor = Color(0xFF0C0E06)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = Translations.get("voice_commands_head", currentLang),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceGuideItem(
                            actionIcon = Icons.Default.AddCircle,
                            actionLabel = "Create Task",
                            cmdExample = Translations.get("cmd_add", currentLang)
                        )
                        VoiceGuideItem(
                            actionIcon = Icons.Default.Delete,
                            actionLabel = "Delete Task",
                            cmdExample = Translations.get("cmd_delete", currentLang)
                        )
                        VoiceGuideItem(
                            actionIcon = Icons.Default.Check,
                            actionLabel = "Complete Task",
                            cmdExample = Translations.get("cmd_complete", currentLang)
                        )
                        VoiceGuideItem(
                            actionIcon = Icons.Default.CleaningServices,
                            actionLabel = "Clear Completed",
                            cmdExample = Translations.get("cmd_clear", currentLang)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceGuideItem(
    actionIcon: ImageVector,
    actionLabel: String,
    cmdExample: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassmorphic(
                cornerRadius = 14.dp,
                alpha = 0.05f,
                borderColor = Color.White.copy(alpha = 0.12f),
                tintColor = Color.White
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = actionIcon, contentDescription = actionLabel, tint = Color(0xFF00FFCC), modifier = Modifier.size(16.dp))
        }

        Column {
            Text(text = actionLabel, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(text = cmdExample, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun LiquidGlassLockScreen(
    currentLang: String,
    onLanguageSelected: (String) -> Unit,
    onUnlock: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(36.dp)
        ) {
            // Glowing visual orb at the top
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .liquidGlassStyle(
                        cornerRadius = 48f,
                        glowingGlintAlpha = 0.6f,
                        backgroundAlpha = 0.2f,
                        borderColor = Color(0xFF00FF77),
                        tintColor = Color(0xFF00FF77)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Forum,
                    contentDescription = "KI Chatbot Logo",
                    tint = Color(0xFF00FF77),
                    modifier = Modifier.size(40.dp)
                )
            }
            
            // Welcome phrase header
            val welcomeText = when (currentLang) {
                "en" -> "Welcome.\nMeet KI Chatbot"
                "zh" -> "您好。\n我是 KI 智能机器人"
                "ja" -> "はじめまして。\nKIチャットボットです"
                else -> "반갑습니다.\nKI 챗봇입니다."
            }
            
            Text(
                text = welcomeText,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 36.sp,
                modifier = Modifier.testTag("lock_welcome_text")
            )
            
            // Language selector bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (currentLang) {
                        "en" -> "Select Language"
                        "zh" -> "选择语言"
                        "ja" -> "言語を選択"
                        else -> "언어 선택"
                    },
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val customLanguages = listOf(
                        Triple("ko", "한국어", "🇰🇷"),
                        Triple("en", "English", "🇺🇸"),
                        Triple("ja", "日本語", "🇯🇵"),
                        Triple("zh", "中文", "🇨🇳")
                    )
                    
                    customLanguages.forEach { (code, name, flag) ->
                        val isSelected = currentLang == code
                        Box(
                            modifier = Modifier
                                .liquidGlassStyle(
                                    cornerRadius = 14f,
                                    glowingGlintAlpha = if (isSelected) 0.6f else 0.15f,
                                    backgroundAlpha = if (isSelected) 0.25f else 0.05f,
                                    borderColor = if (isSelected) Color(0xFF00FF77) else Color.White.copy(alpha = 0.15f),
                                    tintColor = if (isSelected) Color(0xFF00FF77) else Color.White
                                )
                                .clickable { onLanguageSelected(code) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = flag, fontSize = 16.sp)
                                Text(
                                    text = name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Swipe to unlock bar
            val swipeText = when (currentLang) {
                "en" -> "Swipe to unlock"
                "zh" -> "滑动解锁"
                "ja" -> "スライドして解除"
                else -> "밀어서 잠금해제"
            }
            SwipeToUnlockButton(
                onUnlock = onUnlock,
                text = swipeText,
                modifier = Modifier.testTag("lock_swipe_button")
            )
        }
    }
}

@Composable
fun SwipeToUnlockButton(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "밀어서 잠금해제"
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    
    val trackWidth = 280.dp
    val handleSize = 48.dp
    val maxSlidePx = with(density) { (trackWidth - handleSize - 8.dp).toPx() }
    
    val slideOffset = remember { Animatable(0f) }
    
    Box(
        modifier = modifier
            .width(trackWidth)
            .height(56.dp)
            .glassmorphic(
                cornerRadius = 28.dp,
                alpha = 0.12f,
                borderColor = Color.White.copy(alpha = 0.3f),
                tintColor = Color.White
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(slideOffset.value.toInt(), 0) }
                .size(handleSize)
                .liquidGlassStyle(
                    cornerRadius = 24f,
                    glowingGlintAlpha = 0.7f,
                    backgroundAlpha = 0.4f,
                    borderColor = Color(0xFF00FF77),
                    tintColor = Color(0xFF00FF77)
                )
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            // Apply 1.8x sensitivity multiplier for ultra responsive, fluid sliding
                            val sensitiveDelta = delta * 1.8f
                            slideOffset.snapTo((slideOffset.value + sensitiveDelta).coerceIn(0f, maxSlidePx))
                        }
                    },
                    onDragStopped = {
                        coroutineScope.launch {
                            // Trigger unlock easily if slid slightly (35% threshold) for very high sensitivity
                            if (slideOffset.value > maxSlidePx * 0.35f) {
                                slideOffset.animateTo(maxSlidePx, spring(stiffness = Spring.StiffnessHigh))
                                onUnlock()
                            } else {
                                slideOffset.animateTo(0f, spring(stiffness = Spring.StiffnessHigh))
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ArrowForwardIos,
                contentDescription = "Swipe arrow",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
