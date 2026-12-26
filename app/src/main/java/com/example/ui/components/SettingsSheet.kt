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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiMode
import com.example.data.DeviceReadinessInfo
import com.example.data.VoiceLanguage
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralContainer
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OfflineAmber
import com.example.ui.theme.OfflineAmberContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    selectedMode: AiMode,
    isNetworkOnline: Boolean,
    voiceLanguage: VoiceLanguage,
    deviceReadiness: DeviceReadinessInfo?,
    onSelectMode: (AiMode) -> Unit,
    onSelectVoiceLanguage: (VoiceLanguage) -> Unit,
    onImportLocalModel: () -> Unit,
    onClearLocalModel: () -> Unit,
    onRequestClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = TextSecondary
                    )
                }
            }

            // Network status row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_network_label),
                        style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val color = if (isNetworkOnline) CyberGreen else ErrorCoral
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(color, CircleShape)
                        )
                        Text(
                            text = stringResource(
                                if (isNetworkOnline) R.string.status_connected else R.string.status_disconnected
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(color = color)
                        )
                    }
                }
            }

            // AI Mode Selection
            Text(
                text = stringResource(R.string.settings_engine_section),
                style = MaterialTheme.typography.titleSmall.copy(color = CyberGreen)
            )

            ModeSelectionCard(
                title = stringResource(R.string.mode_online_full),
                description = stringResource(R.string.settings_online_desc),
                icon = Icons.Rounded.AutoAwesome,
                accentColor = CyberGreen,
                selectedContainer = CyberGreenContainer,
                isSelected = selectedMode == AiMode.ONLINE,
                onClick = { onSelectMode(AiMode.ONLINE) },
                testTag = "settings_mode_online"
            )

            ModeSelectionCard(
                title = stringResource(R.string.mode_offline_full),
                description = stringResource(R.string.settings_offline_desc),
                icon = Icons.Rounded.OfflineBolt,
                accentColor = OfflineAmber,
                selectedContainer = OfflineAmberContainer,
                isSelected = selectedMode == AiMode.OFFLINE,
                onClick = { onSelectMode(AiMode.OFFLINE) },
                testTag = "settings_mode_offline"
            )

            // Device readiness section
            if (deviceReadiness != null) {
                Text(
                    text = stringResource(R.string.settings_device_section),
                    style = MaterialTheme.typography.titleSmall.copy(color = CyberGreen)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = CyberGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "RAM: ${String.format(Locale.US, "%.1f", deviceReadiness.availableRamGb)} / " +
                                    "${String.format(Locale.US, "%.1f", deviceReadiness.totalRamGb)} GB  •  " +
                                    "تخزين متاح: ${String.format(Locale.US, "%.1f", deviceReadiness.freeStorageGb)} GB",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                            )
                        }

                        Text(
                            text = "المعمارية: ${deviceReadiness.primaryAbi}  •  SDK ${deviceReadiness.androidSdk}",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                        )

                        val modelRef = deviceReadiness.localModelRef
                        if (modelRef != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CyberGreenContainer,
                                border = BorderStroke(1.dp, CyberGreen.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.model_reference_saved),
                                            style = MaterialTheme.typography.labelMedium.copy(color = CyberGreen)
                                        )
                                        Text(
                                            text = modelRef.displayName,
                                            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(onClick = onClearLocalModel) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.settings_clear_model),
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.model_not_installed),
                                style = MaterialTheme.typography.bodySmall.copy(color = OfflineAmber)
                            )
                        }

                        OutlinedButton(
                            onClick = onImportLocalModel,
                            border = BorderStroke(1.dp, CyberGreen.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_local_model_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_import_model),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Voice language picker
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = CyberGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.settings_voice_section),
                    style = MaterialTheme.typography.titleSmall.copy(color = CyberGreen)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VoiceLanguage.entries.forEachIndexed { index, lang ->
                        Surface(
                            onClick = { onSelectVoiceLanguage(lang) },
                            color = if (lang == voiceLanguage) ObsidianSurfaceHigh else Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = lang == voiceLanguage,
                                    onClick = { onSelectVoiceLanguage(lang) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = CyberGreen,
                                        unselectedColor = TextTertiary
                                    )
                                )
                                Text(
                                    text = lang.labelAr,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                                )
                            }
                        }
                        if (index != VoiceLanguage.entries.lastIndex) {
                            HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))
                        }
                    }
                }
            }

            // Security disclosure
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberGreenContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, CyberGreen.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = CyberGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_privacy_note),
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
            }

            // Clear all data button
            OutlinedButton(
                onClick = onRequestClearAll,
                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ErrorCoralContainer.copy(alpha = 0.4f),
                    contentColor = ErrorCoral
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_all_chats_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.clear_all_chats),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ModeSelectionCard(
    title: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    selectedContainer: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) selectedContainer else ObsidianSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accentColor else ObsidianBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        }
    }
}
