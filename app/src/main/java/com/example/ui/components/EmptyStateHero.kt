package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AiMode
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OfflineAmber
import com.example.ui.theme.OfflineAmberContainer
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class QuickPromptItem(
    val titleRes: Int,
    val textRes: Int,
    val icon: ImageVector,
    val tag: String
)

private val QUICK_PROMPTS = listOf(
    QuickPromptItem(
        titleRes = R.string.prompt_chip_1_title,
        textRes = R.string.prompt_chip_1_text,
        icon = Icons.Rounded.AutoAwesome,
        tag = "quick_prompt_plan"
    ),
    QuickPromptItem(
        titleRes = R.string.prompt_chip_2_title,
        textRes = R.string.prompt_chip_2_text,
        icon = Icons.Rounded.Code,
        tag = "quick_prompt_code"
    ),
    QuickPromptItem(
        titleRes = R.string.prompt_chip_3_title,
        textRes = R.string.prompt_chip_3_text,
        icon = Icons.Rounded.Bolt,
        tag = "quick_prompt_future"
    ),
    QuickPromptItem(
        titleRes = R.string.prompt_chip_4_title,
        textRes = R.string.prompt_chip_4_text,
        icon = Icons.Rounded.Memory,
        tag = "quick_prompt_offline_check"
    )
)

@Composable
fun EmptyStateHero(
    selectedMode: AiMode,
    isNetworkOnline: Boolean,
    onQuickPromptClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "core_pulse")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_joud_core_1798299634178)
    } else {
        null
    }

    val accentColor = if (selectedMode == AiMode.ONLINE) CyberGreen else OfflineAmber
    val badgeBg = if (selectedMode == AiMode.ONLINE) CyberGreenContainer else OfflineAmberContainer

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(164.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(156.dp)
                    .scale(glowScale)
                    .alpha(glowAlpha)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.55f), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )
            AsyncImage(
                model = R.drawable.img_joud_core_1798299634178,
                contentDescription = stringResource(R.string.cd_joud_core),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(128.dp)
                    .clip(CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "JOUD AI 2050",
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = SpaceGrotesk,
                color = TextPrimary,
                letterSpacing = 2.sp
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = badgeBg,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(accentColor, CircleShape)
                )
                Icon(
                    imageVector = if (selectedMode == AiMode.ONLINE) Icons.Rounded.AutoAwesome else Icons.Rounded.OfflineBolt,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (selectedMode == AiMode.ONLINE) {
                        if (isNetworkOnline) {
                            stringResource(R.string.mode_online_full)
                        } else {
                            stringResource(R.string.status_disconnected)
                        }
                    } else {
                        stringResource(R.string.mode_offline_full)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(color = accentColor)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (selectedMode == AiMode.ONLINE) {
                stringResource(R.string.welcome_subtitle_online)
            } else {
                stringResource(R.string.welcome_subtitle_offline)
            },
            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QUICK_PROMPTS.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        val promptText = stringResource(item.textRes)
                        Surface(
                            onClick = { onQuickPromptClick(promptText) },
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(item.tag)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ObsidianVoid,
                                    border = BorderStroke(1.dp, CyberGreen.copy(alpha = 0.25f)),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = CyberGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(item.titleRes),
                                    style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(1.dp))
    }
}
