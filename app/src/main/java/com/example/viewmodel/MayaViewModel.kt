package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.ChatStreamState
import com.example.data.DataUiState
import com.example.data.LanguageMode
import com.example.data.MayaAiService
import com.example.data.MayaPromptBuilder
import com.example.data.MayaRepository
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.data.UserProfile
import com.example.data.WarmthLevel
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MayaViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

class MayaViewModel(
    private val repository: MayaRepository,
    private val aiService: MayaAiService,
    private val currentUserId: String,
) : ViewModel() {

    val profileState: StateFlow<DataUiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, DataUiState<UserProfile>> { profile ->
            DataUiState.Success(profile ?: UserProfile(userId = currentUserId))
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(DataUiState.Error(rootError.message ?: "প্রোফাইল লোড করা যায়নি।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading,
        )

    val memoriesState: StateFlow<DataUiState<List<MemoryItem>>> = repository.observeMemories(currentUserId)
        .map<List<MemoryItem>, DataUiState<List<MemoryItem>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing memories", rootError)
            emit(DataUiState.Error(rootError.message ?: "স্মৃতি তালিকা লোড করা যায়নি।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading,
        )

    val messagesState: StateFlow<DataUiState<List<ChatMessage>>> = repository.observeMessages(currentUserId)
        .map<List<ChatMessage>, DataUiState<List<ChatMessage>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing messages", rootError)
            emit(DataUiState.Error(rootError.message ?: "কথোপকথন লোড করা যায়নি।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading,
        )

    private val _chatStreamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val chatStreamState: StateFlow<ChatStreamState> = _chatStreamState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var lastFailedUserPrompt: String? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile(currentUserId).onFailure { e ->
                Log.w(TAG, "Could not ensure default profile yet", e)
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun dismissChatError() {
        if (_chatStreamState.value is ChatStreamState.Error) {
            _chatStreamState.value = ChatStreamState.Idle
        }
    }

    fun sendMessage(rawText: String, moodTag: String? = null) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        if (_chatStreamState.value is ChatStreamState.WaitingForFirstToken ||
            _chatStreamState.value is ChatStreamState.Streaming
        ) {
            return
        }

        val currentProfile = (profileState.value as? DataUiState.Success)?.data
            ?: UserProfile(userId = currentUserId)
        val currentMemories = (memoriesState.value as? DataUiState.Success)?.data.orEmpty()
        val priorMessages = (messagesState.value as? DataUiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _chatStreamState.value = ChatStreamState.WaitingForFirstToken

            val saveUserResult = repository.addMessage(
                userId = currentUserId,
                role = "user",
                text = text,
                moodTag = moodTag ?: currentProfile.currentMood.takeIf { it.isNotBlank() },
            )
            if (saveUserResult.isFailure) {
                val msg = saveUserResult.exceptionOrNull()?.localizedMessage
                    ?: "মেসেজ সেভ করা যায়নি।"
                _chatStreamState.value = ChatStreamState.Error(msg)
                return@launch
            }

            generateAndSaveReply(
                profile = currentProfile,
                memories = currentMemories,
                priorMessages = priorMessages,
                userMessage = text,
            )
        }
    }

    fun retryLastReply() {
        val prompt = lastFailedUserPrompt ?: return
        val currentProfile = (profileState.value as? DataUiState.Success)?.data
            ?: UserProfile(userId = currentUserId)
        val currentMemories = (memoriesState.value as? DataUiState.Success)?.data.orEmpty()
        val allMessages = (messagesState.value as? DataUiState.Success)?.data.orEmpty()
        val priorWithoutLastUser = if (allMessages.lastOrNull()?.role == "user") {
            allMessages.dropLast(1)
        } else {
            allMessages
        }

        viewModelScope.launch {
            _chatStreamState.value = ChatStreamState.WaitingForFirstToken
            generateAndSaveReply(
                profile = currentProfile,
                memories = currentMemories,
                priorMessages = priorWithoutLastUser,
                userMessage = prompt,
            )
        }
    }

    private suspend fun generateAndSaveReply(
        profile: UserProfile,
        memories: List<MemoryItem>,
        priorMessages: List<ChatMessage>,
        userMessage: String,
    ) {
        try {
            val systemPrompt = MayaPromptBuilder.buildSystemPrompt(profile, memories)
            val reply = aiService.streamReply(
                systemPrompt = systemPrompt,
                priorMessages = priorMessages,
                userMessage = userMessage,
                onChunk = { accumulated ->
                    _chatStreamState.value = ChatStreamState.Streaming(accumulated)
                },
            )
            if (reply.isNotBlank()) {
                lastFailedUserPrompt = null
                repository.addMessage(
                    userId = currentUserId,
                    role = "model",
                    text = reply,
                ).onFailure { err ->
                    Log.e(TAG, "Failed saving Maya reply", err)
                    _snackbarMessage.value = "উত্তরটি সংরক্ষণ করা যায়নি: ${err.localizedMessage ?: "অজানা ত্রুটি"}"
                }
                _chatStreamState.value = ChatStreamState.Idle
            } else {
                lastFailedUserPrompt = userMessage
                _chatStreamState.value = ChatStreamState.Error(
                    "মায়া এই মুহূর্তে কোনো উত্তর পাঠাতে পারেনি। আবার চেষ্টা করুন।"
                )
            }
        } catch (e: TimeoutCancellationException) {
            lastFailedUserPrompt = userMessage
            Log.e(TAG, "AI reply timed out after fallback", e)
            _chatStreamState.value = ChatStreamState.Error(
                "উত্তর আসতে বেশি সময় লাগছে। নেটওয়ার্ক দেখে আবার চেষ্টা করুন।"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastFailedUserPrompt = userMessage
            Log.e(TAG, "AI reply generation failed", e)
            _chatStreamState.value = ChatStreamState.Error(
                e.localizedMessage ?: "মায়ার সাথে সংযোগ করা যায়নি। আবার চেষ্টা করুন।"
            )
        }
    }

    fun startNewChat() {
        viewModelScope.launch {
            _isSaving.value = true
            repository.clearAllMessages(currentUserId)
                .onSuccess {
                    lastFailedUserPrompt = null
                    _chatStreamState.value = ChatStreamState.Idle
                    _snackbarMessage.value = "নতুন কথোপকথন শুরু হয়েছে ✨"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "চ্যাট পরিষ্কার করা যায়নি।"
                }
            _isSaving.value = false
        }
    }

    fun updateMood(moodKey: String) {
        viewModelScope.launch {
            val currentMood = (profileState.value as? DataUiState.Success)?.data?.currentMood.orEmpty()
            val targetMood = if (currentMood == moodKey) "" else moodKey
            repository.updateMood(currentUserId, targetMood)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "মুড আপডেট করা যায়নি।"
                }
        }
    }

    fun saveMemory(editingId: String?, category: MemoryCategory, content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            _snackbarMessage.value = "দয়া করে কিছু লিখুন।"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (editingId.isNullOrBlank()) {
                repository.addMemory(currentUserId, category, trimmed)
            } else {
                repository.updateMemory(currentUserId, editingId, category, trimmed)
            }
            result
                .onSuccess {
                    _snackbarMessage.value = if (editingId.isNullOrBlank()) {
                        "মায়া এই স্মৃতিটি মনে রাখবে ❤️"
                    } else {
                        "স্মৃতি আপডেট হয়েছে ✨"
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "স্মৃতি সেভ করা যায়নি।"
                }
            _isSaving.value = false
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(currentUserId, memoryId)
                .onSuccess { _snackbarMessage.value = "স্মৃতিটি মুছে ফেলা হয়েছে।" }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "স্মৃতি মুছতে সমস্যা হয়েছে।"
                }
        }
    }

    fun saveProfile(
        companionName: String,
        userNickname: String,
        languageMode: LanguageMode,
        warmthLevel: WarmthLevel,
        customPromptNote: String,
    ) {
        val existingMood = (profileState.value as? DataUiState.Success)?.data?.currentMood.orEmpty()
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveProfile(
                userId = currentUserId,
                companionName = companionName,
                userNickname = userNickname,
                preferredLanguage = languageMode,
                warmthLevel = warmthLevel,
                customPromptNote = customPromptNote,
                currentMood = existingMood,
            )
                .onSuccess { _snackbarMessage.value = "মায়ার সেটিংস সেভ হয়েছে ✨" }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "সেটিংস সেভ করা যায়নি।"
                }
            _isSaving.value = false
        }
    }
}
