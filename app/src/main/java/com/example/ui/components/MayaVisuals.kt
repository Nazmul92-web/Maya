package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MOOD_PRESETS
import com.example.data.MoodPreset

@Composable
fun MayaAtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val champagneGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
    val plumGlow = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        bg,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        bg,
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(champagneGlow, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.28f),
                        radius = size.width * 0.85f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.1f),
                        radius = size.width * 0.72f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(plumGlow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.78f),
                        radius = size.width * 0.82f,
                    ),
                )
            },
    ) {
        content()
    }
}

@Composable
fun MayaAvatar(
    size: Dp,
    modifier: Modifier = Modifier,
    showOnlineDot: Boolean = false,
    borderWidth: Dp = 2.dp,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_maya_portrait)
    } else {
        null
    }
    val ringBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
        )
    )

    Box(modifier = modifier.size(size)) {
        AsyncImage(
            model = R.drawable.img_maya_portrait,
            contentDescription = stringResource(R.string.cd_maya_avatar),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(borderWidth, ringBrush, CircleShape),
        )
        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.28f).coerceAtLeast(10.dp).coerceAtMost(18.dp))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF7D)),
            )
        }
    }
}

/**
 * Displays Maya's clean transparent full-body PNG cutout with optional soft champagne aura halo behind her.
 */
@Composable
fun MayaBodyCutout(
    modifier: Modifier = Modifier,
    drawableRes: Int = R.drawable.img_maya_body,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    showAuraGlow: Boolean = true,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(drawableRes)
    } else {
        null
    }
    val glowPrimary = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    val glowSecondary = MaterialTheme.colorScheme.secondary.copy(alpha = 0.26f)

    Box(
        modifier = modifier
            .then(
                if (showAuraGlow) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowSecondary, glowPrimary, Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.34f),
                                radius = maxOf(size.width, size.height) * 0.46f,
                            ),
                        )
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AsyncImage(
            model = drawableRes,
            contentDescription = stringResource(R.string.cd_maya_avatar),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = contentScale,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha),
        )
    }
}

@Composable
fun TypingDots(
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "typing")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "d1",
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 160, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "d2",
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 320, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "d3",
    )

    Row(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(dot1, dot2, dot3).forEach { alphaVal ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(alphaVal)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
fun MoodCheckInRow(
    selectedMoodKey: String,
    onSelectMood: (MoodPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(MOOD_PRESETS, key = { it.key }) { preset ->
            val selected = preset.key == selectedMoodKey
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                    },
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectMood(preset) }
                    .testTag("mood_chip_${preset.key}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(text = preset.emoji, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = preset.labelBn,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun MayaEmptyCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}
