package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ChatStreamState
import com.example.data.DataUiState
import com.example.data.MOOD_PRESETS
import com.example.data.MoodPreset
import com.example.data.QUICK_STARTERS_BN
import com.example.data.UserProfile
import com.example.data.formatTimestampShort
import com.example.ui.components.MayaAvatar
import com.example.ui.components.MayaBodyCutout
import com.example.ui.components.MoodCheckInRow
import com.example.ui.components.TypingDots

@Composable
fun ChatScreen(
    profile: UserProfile,
    memoryCount: Int,
    messagesState: DataUiState<List<ChatMessage>>,
    streamState: ChatStreamState,
    onSendMessage: (String, String?) -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onClearChat: () -> Unit,
    onSelectMood: (MoodPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val companionName = profile.companionName.ifBlank { stringResource(R.string.maya_bengali_name) }
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var fullBodyPeek by remember { mutableStateOf(false) }
    var useSidePose by remember { mutableStateOf(false) }

    val messages = (messagesState as? DataUiState.Success)?.data.orEmpty()
    val isBusy = streamState is ChatStreamState.WaitingForFirstToken ||
        streamState is ChatStreamState.Streaming
    val isEmptyChat = messagesState is DataUiState.Success && messages.isEmpty() && !isBusy

    val bodyAlpha by animateFloatAsState(
        targetValue = when {
            fullBodyPeek -> 1f
            isEmptyChat -> 0.96f
            else -> 0.28f
        },
        label = "body_alpha",
    )

    val streamKey = when (streamState) {
        is ChatStreamState.Streaming -> streamState.partialText.length
        ChatStreamState.WaitingForFirstToken -> -1
        else -> 0
    }
    LaunchedEffect(messages.size, streamKey) {
        val total = messages.size + (if (isBusy) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("নতুন চ্যাট শুরু করবেন?") },
            text = {
                Text("বর্তমান কথোপকথনটি মুছে যাবে, তবে আপনার সংরক্ষিত স্মৃতিগুলো সুরক্ষিত থাকবে।")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearChat()
                    },
                    modifier = Modifier.testTag("confirm_clear_chat_button"),
                ) {
                    Text("হ্যাঁ, নতুন শুরু করুন", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("থাক, বাতিল")
                }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        // Persistent Full-Body Maya Transparent PNG Stage
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF28121D),
                            Color(0xFF3A1A28),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                        )
                    )
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            MayaBodyCutout(
                drawableRes = if (useSidePose) R.drawable.img_maya_side else R.drawable.img_maya_body,
                contentScale = ContentScale.Fit,
                alpha = bodyAlpha,
                showAuraGlow = isEmptyChat || fullBodyPeek,
                modifier = Modifier
                    .fillMaxHeight(if (isEmptyChat || fullBodyPeek) 0.88f else 0.82f)
                    .fillMaxWidth(0.95f)
                    .padding(bottom = if (isEmptyChat) 76.dp else 64.dp),
            )
            // Soft bottom scrim so bubbles and starter pills read effortlessly
            if (!fullBodyPeek) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(if (isEmptyChat) 0.44f else 1f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = if (isEmptyChat) {
                                    listOf(
                                        Color.Transparent,
                                        Color(0xBB1F0F18),
                                        Color(0xEE1A0D14),
                                    )
                                } else {
                                    listOf(
                                        Color(0x551F0F18),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.90f),
                                    )
                                }
                            )
                        ),
                )
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Frosted Top Companion Header
            Surface(
                color = Color(0x88210F19),
                border = BorderStroke(0.5.dp, Color(0x33F6D8BE)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MayaAvatar(
                            size = 44.dp,
                            showOnlineDot = true,
                            modifier = Modifier.clickable { fullBodyPeek = !fullBodyPeek },
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = companionName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFFFF4EA),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (isBusy) {
                                        "$companionName লিখছে..."
                                    } else {
                                        stringResource(R.string.chat_status_online)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isBusy) {
                                        Color(0xFFF6C6A5)
                                    } else {
                                        Color(0xFFE5CDD3)
                                    },
                                )
                                if (memoryCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0x40F4D4BA),
                                    ) {
                                        Text(
                                            text = "$memoryCount স্মৃতি",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFFF1E4),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Toggle full-body peek mode
                        IconButton(
                            onClick = { fullBodyPeek = !fullBodyPeek },
                            modifier = Modifier.testTag("toggle_body_peek_button"),
                        ) {
                            Icon(
                                imageVector = if (fullBodyPeek) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = "মায়ার সম্পূর্ণ ছবি দেখুন",
                                tint = Color(0xFFF6D9BF),
                            )
                        }

                        if (messages.isNotEmpty() && !fullBodyPeek) {
                            IconButton(
                                onClick = { showClearConfirm = true },
                                modifier = Modifier.testTag("clear_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.chat_clear_cd),
                                    tint = Color(0xFFE5CDD3),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = !fullBodyPeek) {
                        MoodCheckInRow(
                            selectedMoodKey = profile.currentMood,
                            onSelectMood = onSelectMood,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
            }

            // Messages or Welcome Full-Body Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = fullBodyPeek,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(false to "সামনের পোজ", true to "পাশের পোজ").forEach { (isSide, label) ->
                            val selected = useSidePose == isSide
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) Color(0xFFF4D4BA) else Color(0xAA211019),
                                border = BorderStroke(1.dp, Color(0x77F4D4BA)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { useSidePose = isSide }
                                    .testTag(if (isSide) "pose_side_chip" else "pose_front_chip"),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color(0xFF2B121D) else Color(0xFFFFF4EA),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = !fullBodyPeek,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    when (messagesState) {
                        DataUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = Color(0xFFF4D4BA))
                            }
                        }
                        is DataUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                ) {
                                    Text(
                                        text = messagesState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(16.dp),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        is DataUiState.Success -> {
                            if (messages.isEmpty() && !isBusy) {
                                WelcomeFullBodyOverlay(
                                    companionName = companionName,
                                    userNickname = profile.userNickname,
                                    onQuickStart = { starter ->
                                        onSendMessage(starter, null)
                                    },
                                )
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 720.dp)
                                        .align(Alignment.TopCenter),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(
                                        messages,
                                        key = { it.id.ifBlank { "${it.role}_${it.hashCode()}" } },
                                    ) { msg ->
                                        MessageBubble(
                                            message = msg,
                                            companionName = companionName,
                                        )
                                    }

                                    if (streamState is ChatStreamState.WaitingForFirstToken) {
                                        item(key = "typing_indicator") {
                                            MayaTypingBubble(companionName = companionName)
                                        }
                                    } else if (streamState is ChatStreamState.Streaming) {
                                        item(key = "streaming_bubble") {
                                            MessageBubble(
                                                message = ChatMessage(
                                                    id = "streaming",
                                                    role = "model",
                                                    text = streamState.partialText,
                                                ),
                                                companionName = companionName,
                                                isStreaming = true,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Inline AI error banner with retry
            AnimatedVisibility(
                visible = streamState is ChatStreamState.Error && !fullBodyPeek,
                enter = fadeIn() + slideInVertically { it / 2 },
            ) {
                val errMsg = (streamState as? ChatStreamState.Error)?.message.orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("retry_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_retry),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            // Floating Frosted Bottom Composer Bar
            Surface(
                color = Color(0xCC211019),
                border = BorderStroke(0.5.dp, Color(0x38F4D4BA)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { if (it.length <= 8000) inputText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chat_input_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD5B7BE),
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(26.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank() && !isBusy) {
                                    val toSend = inputText
                                    inputText = ""
                                    fullBodyPeek = false
                                    onSendMessage(toSend, null)
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0x66160B11),
                            unfocusedContainerColor = Color(0x55160B11),
                            focusedTextColor = Color(0xFFFFF5EE),
                            unfocusedTextColor = Color(0xFFFFF5EE),
                            cursorColor = Color(0xFFF4D4BA),
                            focusedBorderColor = Color(0xFFF4D4BA),
                            unfocusedBorderColor = Color(0x55F4D4BA),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field"),
                    )

                    FilledIconButton(
                        onClick = {
                            val toSend = inputText
                            inputText = ""
                            fullBodyPeek = false
                            onSendMessage(toSend, null)
                        },
                        enabled = inputText.isNotBlank() && !isBusy,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFFF4D4BA),
                            contentColor = Color(0xFF2B121D),
                            disabledContainerColor = Color(0x44F4D4BA),
                            disabledContentColor = Color(0xAAFFF4EA),
                        ),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("send_message_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF2B121D),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.chat_send_cd),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeFullBodyOverlay(
    companionName: String,
    userNickname: String,
    onQuickStart: (String) -> Unit,
) {
    val greeting = if (userNickname.isNotBlank()) {
        "হাই $userNickname! কেমন কাটছে আজকের দিন?"
    } else {
        stringResource(R.string.chat_empty_title)
    }

    // Leave top space open so Maya's smiling face & ivory saree stand in full view!
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xBB25121C),
                border = BorderStroke(1.dp, Color(0x55F4D4BA)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFF6D5B6),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFFFF4EA),
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.chat_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEBD2D7),
                    )
                }
            }

            // Show 2 compact quick-start pills right over the lower edge so Maya stays visible
            QUICK_STARTERS_BN.take(2).forEach { starter ->
                val adjusted = if (companionName != "মায়া") {
                    starter.replace("মায়া", companionName)
                } else {
                    starter
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xAA1F0E17),
                    border = BorderStroke(1.dp, Color(0x55F4D4BA)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onQuickStart(adjusted) }
                        .testTag("starter_chip"),
                ) {
                    Text(
                        text = adjusted,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFFF2E6),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    companionName: String,
    isStreaming: Boolean = false,
) {
    val isUser = message.role == "user"
    val moodEmoji = remember(message.moodTag) {
        MOOD_PRESETS.firstOrNull { it.key == message.moodTag }?.emoji
    }
    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isUser) {
            MayaAvatar(size = 32.dp, borderWidth = 1.5.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Surface(
                shape = bubbleShape,
                color = if (isUser) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.94f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
                },
                border = if (isUser) null else BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                ),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    if (isStreaming) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TypingDots()
                    }
                }
            }

            val timeText = formatTimestampShort(message.createdAt)
            if (timeText.isNotEmpty() || moodEmoji != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    if (!isUser) {
                        Text(
                            text = companionName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (moodEmoji != null && isUser) {
                        Text(text = moodEmoji, style = MaterialTheme.typography.labelSmall)
                    }
                    if (timeText.isNotEmpty()) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MayaTypingBubble(companionName: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        MayaAvatar(size = 32.dp, borderWidth = 1.5.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TypingDots()
                Text(
                    text = "$companionName ভাবছে...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
