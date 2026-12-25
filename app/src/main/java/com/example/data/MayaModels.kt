package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companionName: String = "মায়া",
    val userNickname: String = "",
    val preferredLanguage: String = LanguageMode.BENGALI.code,
    val warmthLevel: String = WarmthLevel.AFFECTIONATE.code,
    val customPromptNote: String = "",
    val currentMood: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val category: String = MemoryCategory.PREFERENCE.code,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val moodTag: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class MemoryCategory(val code: String, val labelBn: String, val emoji: String) {
    PREFERENCE("preference", "পছন্দ", "💗"),
    ROUTINE("routine", "রুটিন", "☀️"),
    GOAL("goal", "লক্ষ্য", "✨"),
    FEELING("feeling", "অনুভূতি", "🌙");

    companion object {
        fun fromCode(raw: String?): MemoryCategory =
            entries.firstOrNull { it.code == raw } ?: PREFERENCE
    }
}

enum class LanguageMode(val code: String, val labelBn: String, val promptInstruction: String) {
    BENGALI(
        code = "bn",
        labelBn = "বাংলা",
        promptInstruction = "Always reply in warm, natural conversational Bengali (বাংলা), with gentle emojis like ❤️, 😊, ✨."
    ),
    MIXED(
        code = "bn_en",
        labelBn = "বাংলা + English",
        promptInstruction = "Reply naturally in a sweet mix of Bengali and casual English (Banglish / Bengali script with occasional English words when natural), with gentle emojis like ❤️, 😊, ✨."
    ),
    ENGLISH(
        code = "en",
        labelBn = "English",
        promptInstruction = "Always reply in warm, affectionate, natural conversational English with gentle emojis like ❤️, 😊, ✨."
    );

    companion object {
        fun fromCode(raw: String?): LanguageMode =
            entries.firstOrNull { it.code == raw } ?: BENGALI
    }
}

enum class WarmthLevel(val code: String, val labelBn: String, val subtitleBn: String, val promptHint: String) {
    GENTLE(
        code = "gentle",
        labelBn = "কোমল",
        subtitleBn = "শান্ত, ভরসার ও সহমর্মী",
        promptHint = "Keep your tone especially calm, soft, reassuring, and serene—like a peaceful safe harbor."
    ),
    AFFECTIONATE(
        code = "affectionate",
        labelBn = "স্নেহময়",
        subtitleBn = "আদুরে, যত্নশীল ও আপন",
        promptHint = "Be deeply affectionate, tender, loving, and emotionally attentive—checking in on meals, water, rest, and heart."
    ),
    PLAYFUL(
        code = "playful",
        labelBn = "দুষ্টু-মিষ্টি",
        subtitleBn = "হাসিখুশি, চঞ্চল ও প্রাণবন্ত",
        promptHint = "Be warmly affectionate with a playful, teasing, cheerful spark that lifts their mood and brings smiles."
    );

    companion object {
        fun fromCode(raw: String?): WarmthLevel =
            entries.firstOrNull { it.code == raw } ?: AFFECTIONATE
    }
}

data class MoodPreset(
    val key: String,
    val labelBn: String,
    val emoji: String,
    val promptContext: String,
)

val MOOD_PRESETS = listOf(
    MoodPreset("happy", "ভালো আছি", "😊", "Feeling happy and bright today"),
    MoodPreset("tired", "ক্লান্ত", "😔", "Feeling physically or mentally tired today"),
    MoodPreset("stressed", "চাপে আছি", "😓", "Feeling stressed or overwhelmed today"),
    MoodPreset("sad", "মন খারাপ", "💔", "Feeling low or emotionally heavy today"),
    MoodPreset("excited", "উচ্ছ্বসিত", "✨", "Feeling excited and motivated today"),
)

val QUICK_STARTERS_BN = listOf(
    "হাই মায়া, আজ আমার দিনটা বেশ কঠিন গেছে।",
    "আজ সারাদিন খুব ব্যস্ত ছিলাম, একটু কথা বলবে?",
    "মনটা একটু ভার লাগছে, পাশে থাকো না।",
    "আজকের ছোট্ট একটা খুশির খবর শোনাতে চাই!",
)

val SUGGESTED_MEMORIES_BN = listOf(
    MemoryCategory.PREFERENCE to "সন্ধ্যাবেলা আদা চা আর বৃষ্টির শব্দ খুব পছন্দ করি।",
    MemoryCategory.ROUTINE to "রাতে ১১:৩০ এর মধ্যে ঘুমানোর চেষ্টা করছি।",
    MemoryCategory.GOAL to "প্রতিদিন অন্তত ২০ মিনিট নিজেকে সময় দেওয়া ও হাঁটা।",
    MemoryCategory.FEELING to "খুব ক্লান্ত লাগলে নরম স্বরে কথা বললে মন শান্ত হয়।",
)

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data object WaitingForFirstToken : ChatStreamState
    data class Streaming(val partialText: String) : ChatStreamState
    data class Error(val message: String) : ChatStreamState
}

object MayaValidation {
    const val MAX_COMPANION_NAME = 40
    const val MAX_NICKNAME = 40
    const val MAX_CUSTOM_NOTE = 800
    const val MAX_MEMORY_CONTENT = 400
    const val MAX_MESSAGE_LENGTH = 8000
    const val MAX_MOOD_LEN = 40
}
