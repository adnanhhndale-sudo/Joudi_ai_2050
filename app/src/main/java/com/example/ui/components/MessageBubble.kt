package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiMode
import com.example.data.ChatMessage
import com.example.data.MessageRole
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberGreenContainerSoft
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderActive
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OfflineAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun MessageItem(
    message: ChatMessage,
    isLastAssistantMessage: Boolean,
    isSpeaking: Boolean,
    isGenerating: Boolean,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onRegenerate: (ChatMessage) -> Unit,
    onReadAloud: (ChatMessage) -> Unit,
    onSwitchToOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (message.role == MessageRole.USER) {
        UserMessageBubble(
            content = message.content,
            modifier = modifier
        )
    } else {
        AssistantMessageBlock(
            message = message,
            isLastAssistantMessage = isLastAssistantMessage,
            isSpeaking = isSpeaking,
            isGenerating = isGenerating,
            onCopy = onCopy,
            onShare = onShare,
            onRegenerate = onRegenerate,
            onReadAloud = onReadAloud,
            onSwitchToOffline = onSwitchToOffline,
            modifier = modifier
        )
    }
}

@Composable
private fun UserMessageBubble(
    content: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Start // Start in RTL aligns to the right edge
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = CyberGreenContainerSoft,
            border = BorderStroke(1.dp, ObsidianBorderActive.copy(alpha = 0.7f)),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun AssistantMessageBlock(
    message: ChatMessage,
    isLastAssistantMessage: Boolean,
    isSpeaking: Boolean,
    isGenerating: Boolean,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onRegenerate: (ChatMessage) -> Unit,
    onReadAloud: (ChatMessage) -> Unit,
    onSwitchToOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOfflineReply = message.modeUsed == AiMode.OFFLINE
    val badgeColor = when {
        message.isError -> ErrorCoral
        isOfflineReply -> OfflineAmber
        else -> CyberGreen
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (message.isError) ErrorCoralContainer else CyberGreenContainer,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            message.isError -> Icons.Rounded.ErrorOutline
                            isOfflineReply -> Icons.Rounded.OfflineBolt
                            else -> Icons.Rounded.AutoAwesome
                        },
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = "JOUD AI 2050",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            )

            val label = message.modelTag ?: if (isOfflineReply) {
                stringResource(R.string.mode_offline)
            } else {
                "Gemini"
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(color = badgeColor),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (message.isError) {
            ErrorMessageCard(
                message = message,
                onRetry = { onRegenerate(message) },
                onSwitchToOffline = onSwitchToOffline
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 36.dp)
            ) {
                MarkdownText(
                    markdown = message.content,
                    isStreaming = message.isStreaming,
                    onCopyCode = onCopy
                )
            }

            if (!message.isStreaming && message.content.isNotBlank()) {
                Row(
                    modifier = Modifier.padding(start = 26.dp, top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onCopy(message.content) },
                        modifier = Modifier.testTag("copy_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.copy_message),
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = { onReadAloud(message) },
                        modifier = Modifier.testTag("read_aloud_button")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                            contentDescription = stringResource(
                                if (isSpeaking) R.string.stop_reading else R.string.read_aloud
                            ),
                            tint = if (isSpeaking) CyberGreen else TextTertiary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = { onShare(message.content) },
                        modifier = Modifier.testTag("share_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.share_message),
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isLastAssistantMessage && !isGenerating) {
                        IconButton(
                            onClick = { onRegenerate(message) },
                            modifier = Modifier.testTag("regenerate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.regenerate_message),
                                tint = TextTertiary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorMessageCard(
    message: ChatMessage,
    onRetry: () -> Unit,
    onSwitchToOffline: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ErrorCoralContainer,
        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 36.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
            )
            if (!message.errorDetail.isNullOrBlank()) {
                Text(
                    text = message.errorDetail,
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, CyberGreen.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGreen),
                    modifier = Modifier.testTag("error_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.retry),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (message.modeUsed == AiMode.ONLINE) {
                    OutlinedButton(
                        onClick = onSwitchToOffline,
                        border = BorderStroke(1.dp, OfflineAmber.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OfflineAmber),
                        modifier = Modifier.testTag("error_switch_offline_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(OfflineAmber, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.switch_to_offline),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
