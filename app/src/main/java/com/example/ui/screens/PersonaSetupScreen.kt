package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LanguageMode
import com.example.data.MayaPromptBuilder
import com.example.data.MayaValidation
import com.example.data.MemoryItem
import com.example.data.UserProfile
import com.example.data.WarmthLevel
import com.example.ui.components.MayaAvatar

@Composable
fun PersonaSetupScreen(
    profile: UserProfile,
    memories: List<MemoryItem>,
    messageCount: Int,
    userEmail: String,
    isSaving: Boolean,
    onSaveProfile: (
        companionName: String,
        userNickname: String,
        languageMode: LanguageMode,
        warmthLevel: WarmthLevel,
        customPromptNote: String,
    ) -> Unit,
    onCopiedPrompt: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var companionName by remember(profile.companionName) { mutableStateOf(profile.companionName) }
    var userNickname by remember(profile.userNickname) { mutableStateOf(profile.userNickname) }
    var languageMode by remember(profile.preferredLanguage) {
        mutableStateOf(LanguageMode.fromCode(profile.preferredLanguage))
    }
    var warmthLevel by remember(profile.warmthLevel) {
        mutableStateOf(WarmthLevel.fromCode(profile.warmthLevel))
    }
    var customNote by remember(profile.customPromptNote) {
        mutableStateOf(profile.customPromptNote)
    }
    var showPromptPreview by remember { mutableStateOf(false) }

    val draftProfile = remember(companionName, userNickname, languageMode, warmthLevel, customNote, profile.currentMood) {
        profile.copy(
            companionName = companionName.ifBlank { "মায়া" },
            userNickname = userNickname,
            preferredLanguage = languageMode.code,
            warmthLevel = warmthLevel.code,
            customPromptNote = customNote,
        )
    }
    val livePrompt = remember(draftProfile, memories) {
        MayaPromptBuilder.buildSystemPrompt(draftProfile, memories)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Identity Showcase Card with Maya's Full-Body PNG Cutout
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color(0x55F4D4BA)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF2D1522),
                                        Color(0xFF472031),
                                    )
                                )
                            )
                            .padding(start = 18.dp, end = 12.dp, top = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0x33F4D4BA),
                                ) {
                                    Text(
                                        text = "${warmthLevel.labelBn} • ${languageMode.labelBn}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFF1E4),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Text(
                                    text = companionName.ifBlank { stringResource(R.string.maya_bengali_name) },
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Color(0xFFFFF4EA),
                                )
                                Text(
                                    text = stringResource(R.string.persona_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE7CDD3),
                                )
                            }
                            com.example.ui.components.MayaBodyCutout(
                                drawableRes = R.drawable.img_maya_side,
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                showAuraGlow = true,
                                modifier = Modifier
                                    .width(104.dp)
                                    .height(175.dp),
                            )
                        }
                    }
                }
            }

            // Setup Progress Checklist (inspired by the user's 4-step guide)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "সেটআপ গাইড অগ্রগতি",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SetupStepRow(
                            done = true,
                            label = "ধাপ ১: এআই সঙ্গী ইঞ্জিন প্রস্তুত (Gemini)",
                        )
                        SetupStepRow(
                            done = companionName.isNotBlank(),
                            label = "ধাপ ২: নাম ও পরিচয় নির্ধারণ (${companionName.ifBlank { "মায়া" }})",
                        )
                        SetupStepRow(
                            done = memories.isNotEmpty(),
                            label = "ধাপ ৩: মেমোরি ও পার্সোনালাইজেশন (${memories.size}টি স্মৃতি)",
                        )
                        SetupStepRow(
                            done = messageCount > 0,
                            label = "ধাপ ৪: প্রথম চ্যাট পরীক্ষা সম্পন্ন",
                        )
                    }
                }
            }

            // Editable Identity Form
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "পরিচয় ও কথার ধরন",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        OutlinedTextField(
                            value = companionName,
                            onValueChange = {
                                if (it.length <= MayaValidation.MAX_COMPANION_NAME) companionName = it
                            },
                            label = { Text("সঙ্গীর নাম") },
                            placeholder = { Text("মায়া") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("companion_name_input"),
                        )

                        OutlinedTextField(
                            value = userNickname,
                            onValueChange = {
                                if (it.length <= MayaValidation.MAX_NICKNAME) userNickname = it
                            },
                            label = { Text("মায়া আপনাকে কী নামে ডাকবে? (ঐচ্ছিক)") },
                            placeholder = { Text("যেমন: সোনা, বন্ধু, অথবা আপনার নাম") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_nickname_input"),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ভাষা",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(LanguageMode.entries) { mode ->
                                    FilterChip(
                                        selected = languageMode == mode,
                                        onClick = { languageMode = mode },
                                        label = { Text(mode.labelBn) },
                                        modifier = Modifier.testTag("lang_chip_${mode.code}"),
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "কথার উষ্ণতা ও স্বভাব",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                WarmthLevel.entries.forEach { level ->
                                    val selected = warmthLevel == level
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { warmthLevel = level }
                                            .testTag("warmth_${level.code}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = level.labelBn,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                                Text(
                                                    text = level.subtitleBn,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                )
                                            }
                                            Icon(
                                                imageVector = if (selected) {
                                                    Icons.Rounded.CheckCircle
                                                } else {
                                                    Icons.Rounded.RadioButtonUnchecked
                                                },
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customNote,
                            onValueChange = {
                                if (it.length <= MayaValidation.MAX_CUSTOM_NOTE) customNote = it
                            },
                            label = { Text("অতিরিক্ত নির্দেশনা (ঐচ্ছিক)") },
                            placeholder = { Text("যেমন: সবসময় নরম ও শান্ত স্বরে কথা বলো, আমাকে পানি খেতে মনে করিয়ে দাও...") },
                            minLines = 3,
                            maxLines = 5,
                            supportingText = {
                                Text("${customNote.length}/${MayaValidation.MAX_CUSTOM_NOTE}")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_note_input"),
                        )

                        Button(
                            onClick = {
                                onSaveProfile(
                                    companionName,
                                    userNickname,
                                    languageMode,
                                    warmthLevel,
                                    customNote,
                                )
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_profile_button"),
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.persona_save))
                        }
                    }
                }
            }

            // Live System Prompt Preview Card (with Copy!)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showPromptPreview = !showPromptPreview },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "সিস্টেম প্রম্পট প্রিভিউ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "আপনার স্মৃতিসহ মায়ার বর্তমান সিস্টেম নির্দেশনা দেখুন বা কপি করুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Maya System Prompt", livePrompt))
                                    onCopiedPrompt()
                                },
                                modifier = Modifier.testTag("copy_prompt_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_prompt),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Icon(
                                imageVector = if (showPromptPreview) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        AnimatedVisibility(visible = showPromptPreview) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = livePrompt,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Account & Sign Out Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "সংযুক্ত অ্যাকাউন্ট",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = userEmail.ifBlank { "Google Account" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.persona_sign_out))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupStepRow(done: Boolean, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
