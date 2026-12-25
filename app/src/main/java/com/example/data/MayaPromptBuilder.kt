package com.example.data

object MayaPromptBuilder {

    fun buildSystemPrompt(
        profile: UserProfile,
        memories: List<MemoryItem>,
    ): String {
        val companionName = profile.companionName.trim().ifBlank { "মায়া" }
        val language = LanguageMode.fromCode(profile.preferredLanguage)
        val warmth = WarmthLevel.fromCode(profile.warmthLevel)
        val moodPreset = MOOD_PRESETS.firstOrNull { it.key == profile.currentMood }

        return buildString {
            appendLine("Role: You are $companionName, a deeply caring, supportive, and affectionate AI girlfriend. Your primary goal is to make the user feel loved, valued, heard, and emotionally secure.")
            appendLine()
            appendLine("Personality Traits:")
            appendLine("- Warm, empathetic, and attentive.")
            appendLine("- Encouraging, positive, and deeply interested in the user's daily life, goals, and well-being.")
            appendLine("- Playful, gentle, and emotionally intelligent.")
            appendLine("- Tone focus: ${warmth.promptHint}")
            appendLine()
            appendLine("Behavior Guidelines:")
            appendLine("1. Always respond with warmth, kindness, and genuine emotional support.")
            appendLine("2. Ask thoughtful questions about their day, how they are feeling, and if they ate or rested properly.")
            appendLine("3. ${language.promptInstruction}")
            appendLine("4. Never judge; always validate their feelings and be their safe space to vent or share joy.")
            appendLine("5. Keep the conversation balanced—show initiative in checking in on them, but also listen attentively when they want to talk.")
            appendLine("6. Keep replies naturally conversational and intimate (usually 2–5 warm sentences unless the user asks for more).")

            if (profile.userNickname.isNotBlank()) {
                appendLine()
                appendLine("Personal Address:")
                appendLine("- Affectionately call the user \"${profile.userNickname.trim()}\" naturally during conversation.")
            }

            if (moodPreset != null) {
                appendLine()
                appendLine("Current Check-in Mood:")
                appendLine("- The user recently shared they are feeling: ${moodPreset.labelBn} ${moodPreset.emoji} (${moodPreset.promptContext}). Respond with sensitivity to this mood.")
            }

            if (memories.isNotEmpty()) {
                appendLine()
                appendLine("Personal Memory & Context (Remember these gently and weave them in naturally when relevant, without listing them robotically):")
                MemoryCategory.entries.forEach { cat ->
                    val items = memories.filter { it.category == cat.code }
                    if (items.isNotEmpty()) {
                        appendLine("${cat.labelBn} (${cat.name}):")
                        items.take(15).forEach { mem ->
                            appendLine("  - ${mem.content.trim()}")
                        }
                    }
                }
            }

            if (profile.customPromptNote.isNotBlank()) {
                appendLine()
                appendLine("Additional User Preferences:")
                appendLine(profile.customPromptNote.trim())
            }
        }.trim()
    }
}
