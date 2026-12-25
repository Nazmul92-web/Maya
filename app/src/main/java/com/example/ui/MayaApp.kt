package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.DataUiState
import com.example.data.MayaAiService
import com.example.data.MayaRepository
import com.example.data.UserProfile
import com.example.firebase.signOut
import com.example.ui.components.MayaAtmosphericBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.PersonaSetupScreen
import com.example.viewmodel.MayaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MayaTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    CHAT(
        labelRes = R.string.nav_chat,
        selectedIcon = Icons.Rounded.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
        testTag = "nav_tab_chat",
    ),
    MEMORIES(
        labelRes = R.string.nav_memories,
        selectedIcon = Icons.Rounded.Psychology,
        unselectedIcon = Icons.Outlined.Psychology,
        testTag = "nav_tab_memories",
    ),
    PERSONA(
        labelRes = R.string.nav_persona,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_persona",
    ),
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedMayaShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
            )
        }
    }
}

@Composable
private fun AuthenticatedMayaShell(
    currentUserId: String,
    userEmail: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MayaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MayaViewModel(
                    repository = MayaRepository(db),
                    aiService = MayaAiService(),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val chatStreamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTabName by rememberSaveable { mutableStateOf(MayaTab.CHAT.name) }
    val currentTab = MayaTab.entries.firstOrNull { it.name == currentTabName } ?: MayaTab.CHAT

    // Handle back navigation on secondary tabs cleanly
    BackHandler(enabled = currentTab != MayaTab.CHAT) {
        currentTabName = MayaTab.CHAT.name
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val profile = (profileState as? DataUiState.Success)?.data ?: UserProfile(userId = currentUserId)
    val memories = (memoriesState as? DataUiState.Success)?.data.orEmpty()
    val messageCount = (messagesState as? DataUiState.Success)?.data?.size ?: 0
    val companionName = profile.companionName.ifBlank { stringResource(R.string.maya_bengali_name) }

    MayaAtmosphericBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            if (useNavRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    NavigationRail(
                        containerColor = Color(0xFF1F1018),
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        MayaTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTabName = tab.name },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color(0xFF2B121D),
                                    selectedTextColor = Color(0xFFF6D5B6),
                                    indicatorColor = Color(0xFFF4D4BA),
                                    unselectedIconColor = Color(0xFFCBB1B8),
                                    unselectedTextColor = Color(0xFFCBB1B8),
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        modifier = Modifier.weight(1f),
                    ) { innerPadding ->
                        MayaTabContent(
                            currentTab = currentTab,
                            profile = profile,
                            companionName = companionName,
                            memories = memories,
                            memoriesState = memoriesState,
                            messagesState = messagesState,
                            messageCount = messageCount,
                            chatStreamState = chatStreamState,
                            isSaving = isSaving,
                            userEmail = userEmail,
                            viewModel = viewModel,
                            onCopiedPrompt = {
                                viewModel.showMessage("সিস্টেম প্রম্পট কপি হয়েছে ✨")
                            },
                            onSignOut = { signOut(credentialManager, scope) },
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = Color(0xF21D0E16),
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            MayaTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTabName = tab.name },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF2B121D),
                                        selectedTextColor = Color(0xFFF6D5B6),
                                        indicatorColor = Color(0xFFF4D4BA),
                                        unselectedIconColor = Color(0xFFCBB1B8),
                                        unselectedTextColor = Color(0xFFCBB1B8),
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    MayaTabContent(
                        currentTab = currentTab,
                        profile = profile,
                        companionName = companionName,
                        memories = memories,
                        memoriesState = memoriesState,
                        messagesState = messagesState,
                        messageCount = messageCount,
                        chatStreamState = chatStreamState,
                        isSaving = isSaving,
                        userEmail = userEmail,
                        viewModel = viewModel,
                        onCopiedPrompt = {
                            viewModel.showMessage("সিস্টেম প্রম্পট কপি হয়েছে ✨")
                        },
                        onSignOut = { signOut(credentialManager, scope) },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun MayaTabContent(
    currentTab: MayaTab,
    profile: UserProfile,
    companionName: String,
    memories: List<com.example.data.MemoryItem>,
    memoriesState: DataUiState<List<com.example.data.MemoryItem>>,
    messagesState: DataUiState<List<com.example.data.ChatMessage>>,
    messageCount: Int,
    chatStreamState: com.example.data.ChatStreamState,
    isSaving: Boolean,
    userEmail: String,
    viewModel: MayaViewModel,
    onCopiedPrompt: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (currentTab) {
            MayaTab.CHAT -> ChatScreen(
                profile = profile,
                memoryCount = memories.size,
                messagesState = messagesState,
                streamState = chatStreamState,
                onSendMessage = { text, mood -> viewModel.sendMessage(text, mood) },
                onRetry = { viewModel.retryLastReply() },
                onDismissError = { viewModel.dismissChatError() },
                onClearChat = { viewModel.startNewChat() },
                onSelectMood = { preset -> viewModel.updateMood(preset.key) },
            )
            MayaTab.MEMORIES -> MemoriesScreen(
                companionName = companionName,
                memoriesState = memoriesState,
                isSaving = isSaving,
                onSaveMemory = { id, cat, content -> viewModel.saveMemory(id, cat, content) },
                onDeleteMemory = { id -> viewModel.deleteMemory(id) },
            )
            MayaTab.PERSONA -> PersonaSetupScreen(
                profile = profile,
                memories = memories,
                messageCount = messageCount,
                userEmail = userEmail,
                isSaving = isSaving,
                onSaveProfile = { name, nick, lang, warmth, note ->
                    viewModel.saveProfile(name, nick, lang, warmth, note)
                },
                onCopiedPrompt = onCopiedPrompt,
                onSignOut = onSignOut,
            )
        }
    }
}
