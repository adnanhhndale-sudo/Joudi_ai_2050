package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiMode
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderActive
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OfflineAmber
import com.example.ui.theme.OnCyberGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.voice.VoiceUiState

@Composable
fun ChatComposer(
    inputText: String,
    selectedMode: AiMode,
    isGenerating: Boolean,
    voiceState: VoiceUiState,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    onStopGeneration: () -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canSend = inputText.trim().isNotEmpty()
    val accent = if (selectedMode == AiMode.ONLINE) CyberGreen else OfflineAmber
    val borderColor = if (voiceState.isListening || canSend) {
        accent.copy(alpha = 0.7f)
    } else {
        ObsidianBorder
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid.copy(alpha = 0.96f))
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = voiceState.isListening,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            VoiceListeningBar(
                rmsLevel = voiceState.rmsLevel,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .padding(bottom = 8.dp)
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            shape = RoundedCornerShape(26.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Voice input button (48dp touch target preserved)
                IconButton(
                    onClick = {
                        if (voiceState.isListening) onStopVoice() else onStartVoice()
                    },
                    modifier = Modifier.testTag("voice_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (voiceState.isListening) CyberGreen else ObsidianSurfaceHigh,
                        border = BorderStroke(
                            1.dp,
                            if (voiceState.isListening) CyberGreen else ObsidianBorder
                        ),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(
                                    if (voiceState.isListening) R.string.voice_stop else R.string.voice_input
                                ),
                                tint = if (voiceState.isListening) OnCyberGreen else CyberGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Expanding Arabic text field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = stringResource(
                                if (selectedMode == AiMode.ONLINE) {
                                    R.string.input_placeholder_online
                                } else {
                                    R.string.input_placeholder_offline
                                }
                            ),
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextTertiary),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_input"),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                        cursorBrush = SolidColor(CyberGreen),
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (canSend && !isGenerating) onSend()
                            }
                        )
                    )
                }

                // Send / Stop button (48dp touch target preserved)
                IconButton(
                    onClick = {
                        when {
                            isGenerating -> onStopGeneration()
                            canSend -> onSend()
                        }
                    },
                    enabled = isGenerating || canSend,
                    modifier = Modifier.testTag(if (isGenerating) "stop_button" else "send_button")
                ) {
                    val containerColor = when {
                        isGenerating -> CyberGreen
                        canSend -> CyberGreen
                        else -> ObsidianSurfaceHigh
                    }
                    val contentColor = when {
                        isGenerating || canSend -> OnCyberGreen
                        else -> TextTertiary
                    }
                    Surface(
                        shape = CircleShape,
                        color = containerColor,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isGenerating) {
                                    Icons.Rounded.Stop
                                } else {
                                    Icons.AutoMirrored.Rounded.Send
                                },
                                contentDescription = stringResource(
                                    if (isGenerating) R.string.stop_generation else R.string.send_message
                                ),
                                tint = contentColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = stringResource(R.string.disclaimer_footer),
            style = MaterialTheme.typography.bodySmall.copy(color = TextTertiary),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun VoiceListeningBar(
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val barMultipliers = listOf(0.45f, 0.85f, 1f, 0.72f, 0.55f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CyberGreenContainer,
        border = BorderStroke(1.dp, ObsidianBorderActive)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(CyberGreen, CircleShape)
                )
                Text(
                    text = stringResource(R.string.voice_listening),
                    style = MaterialTheme.typography.labelLarge.copy(color = CyberGreen)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                barMultipliers.forEach { mult ->
                    val targetHeight = (8f + (rmsLevel * 18f * mult)).coerceIn(6f, 26f)
                    val animatedHeight by animateFloatAsState(
                        targetValue = targetHeight,
                        animationSpec = spring(stiffness = 400f),
                        label = "voice_bar"
                    )
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(animatedHeight.dp)
                            .background(CyberGreen, RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
