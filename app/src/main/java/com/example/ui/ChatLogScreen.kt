package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.liquidGlassStyle
import com.example.ui.locale.Translations

@Composable
fun ChatLogScreen(
    viewModel: MainViewModel,
    langCode: String,
    hasPermission: Boolean,
    onGrantClicked: () -> Unit
) {
    val chatLogs by viewModel.chatLogs.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val listState = rememberLazyListState()

    var simulatorInput by remember { mutableStateOf("") }

    // Auto-scroll to bottom on new logs
    LaunchedEffect(chatLogs.size) {
        if (chatLogs.isNotEmpty()) {
            listState.animateScrollToItem(chatLogs.size - 1)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Microphone permission banner if missing
        if (!hasPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassStyle(cornerRadius = 16f, glowingGlintAlpha = 0.4f, backgroundAlpha = 0.25f)
                    .background(Color(0xFFFFF2E2).copy(alpha = 0.15f))
                    .padding(14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = "Mic permission alert",
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Microphone access is required to receive direct voice commands hands-free.",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                    Button(
                        onClick = onGrantClicked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFB74D).copy(alpha = 0.4f),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Grant Permission", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Active Listening or Thinking indicator bar
        AnimatedVisibility(
            visible = isListening || isThinking,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassStyle(cornerRadius = 12f)
                    .background(
                        if (isListening) Color(0xFFE8F5E9).copy(alpha = 0.12f)
                        else Color(0xFFFFFDE7).copy(alpha = 0.12f)
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.RecordVoiceOver else Icons.Rounded.HourglassBottom,
                    contentDescription = "Status icon",
                    tint = if (isListening) Color(0xFF81C784) else Color(0xFFFFD54F),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isListening) Translations.get("listening", langCode) else Translations.get("thinking", langCode),
                    color = if (isListening) Color(0xFF81C784) else Color(0xFFFFD54F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Chat Log Scroll Area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(chatLogs) { log ->
                val isKan = log.sender == "kan"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isKan) Arrangement.Start else Arrangement.End
                ) {
                    if (isKan) {
                        Box(
                             modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF81C784).copy(alpha = 0.25f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "KI AI",
                                tint = Color(0xFFA5D6A7),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Box(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .liquidGlassStyle(
                                cornerRadius = 14f,
                                glowingGlintAlpha = if (isKan) 0.18f else 0.35f,
                                backgroundAlpha = if (isKan) 0.14f else 0.28f
                            )
                            .background(
                                if (isKan) Color.White.copy(alpha = 0.05f)
                                else Color(0xFFE8F5E9).copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = log.text,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        // Voice Simulator / Keyboard fallback entry
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassStyle(cornerRadius = 16f, backgroundAlpha = 0.18f)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = simulatorInput,
                    onValueChange = { simulatorInput = java.text.Normalizer.normalize(it, java.text.Normalizer.Form.NFC) },
                    placeholder = {
                        Text(
                            text = Translations.get("say_something", langCode),
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("simulator_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.sp)
                )

                IconButton(
                    onClick = {
                        if (simulatorInput.isNotBlank()) {
                            viewModel.processVoiceInput(simulatorInput)
                            simulatorInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFA5D6A7).copy(alpha = 0.25f))
                        .testTag("simulator_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send text",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Guide Panel displaying voice guidelines beautifully
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassStyle(cornerRadius = 16f, backgroundAlpha = 0.1f)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = Translations.get("voice_commands_head", langCode),
                    color = Color(0xFFA5D6A7),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CommandTipBadge(cmd = Translations.get("cmd_add", langCode))
                        CommandTipBadge(cmd = Translations.get("cmd_delete", langCode))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CommandTipBadge(cmd = Translations.get("cmd_complete", langCode))
                        CommandTipBadge(cmd = Translations.get("cmd_clear", langCode))
                    }
                }
            }
        }
    }
}

@Composable
fun CommandTipBadge(cmd: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = cmd,
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
