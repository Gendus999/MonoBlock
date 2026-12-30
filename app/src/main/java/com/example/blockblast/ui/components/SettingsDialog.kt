package com.example.blockblast.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.blockblast.model.AssistantMode
import com.example.blockblast.update.AppUpdateInfo
import com.example.blockblast.update.UpdateUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SettingsDialog(
    isOpen: Boolean,
    coins: Int,
    currentAssistantMode: AssistantMode,
    highScoresByMode: Map<AssistantMode, Int>,
    isGameInProgress: Boolean = false,
    onSelectAssistantMode: (AssistantMode) -> Unit,
    isHapticsEnabled: Boolean,
    onToggleHaptics: () -> Unit,
    isExtraordinaryEnabled: Boolean,
    onToggleExtraordinary: () -> Unit,
    isWhiteBorderEnabled: Boolean,
    onToggleWhiteBorder: () -> Unit,
    gridBorderOpacity: Int,
    onGridBorderOpacityChange: (Int) -> Unit,
    isPuzzleBorderEnabled: Boolean,
    onTogglePuzzleBorder: () -> Unit,
    showBestScore: Boolean = true,
    onToggleShowBestScore: () -> Unit = {},
    updateState: UpdateUiState = UpdateUiState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (AppUpdateInfo) -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onOpenInstallPermissionSettings: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    onRestartGame: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)
    var pendingModeSwitch by remember { mutableStateOf<AssistantMode?>(null) }

    LaunchedEffect(isOpen) {
        if (!isOpen) {
            pendingModeSwitch = null
        }
    }

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.94f),
        exit = fadeOut(tween(150)) + scaleOut(tween(150)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.92f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF07070A))
                    .border(1.dp, Color(0xFF232330), RoundedCornerShape(26.dp))
                    .testTag("settings_dialog")
            ) {
                // Sticky Top Bar (Settings title | Coin Pill | Close X)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0B0B11))
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SETTINGS",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CoinPill(
                            coins = coins,
                            coinSize = 16.dp,
                            fontSize = 13.sp,
                            modifier = Modifier.testTag("settings_coin_pill")
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_settings_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF171722))
                                    .border(1.dp, Color(0xFF292938), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF1E1E2B), thickness = 1.dp)

                // Scrollable Settings Body
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. SCORE BOARD (also acts as the difficulty / assistant selector!)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0E0E15))
                            .border(1.dp, Color(0xFF232332), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "SCORE BOARD",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.1.sp
                                )
                            }

                            Text(
                                text = "TAP TO SELECT",
                                color = Color(0xFF7B7B90),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        // Order: 1. Lot, 2. Medium, 3. Low, 4. Off
                        val scoreRows = listOf(
                            Triple("1. Lot", AssistantMode.LOT, Color(0xFFFF6E9C)),
                            Triple("2. Medium", AssistantMode.MEDIUM, Color(0xFFFFB300)),
                            Triple("3. Low", AssistantMode.LOW, Color(0xFF4CAF50)),
                            Triple("4. Off", AssistantMode.OFF, Color(0xFFB4B4C4))
                        )

                        scoreRows.forEach { (label, mode, accentColor) ->
                            val score = highScoresByMode[mode] ?: 0
                            val isActive = mode == currentAssistantMode

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) Color(0xFF1A1A26) else Color(0xFF0A0A10))
                                    .border(
                                        width = if (isActive) 1.4.dp else 1.dp,
                                        color = if (isActive) accentColor.copy(alpha = 0.85f) else Color(0xFF191924),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        if (mode != currentAssistantMode) {
                                            if (isGameInProgress) {
                                                pendingModeSwitch = mode
                                            } else {
                                                onSelectAssistantMode(mode)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("score_board_mode_${mode.name.lowercase()}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                    Text(
                                        text = label,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = if (isActive) FontWeight.Black else FontWeight.Medium
                                    )
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(accentColor.copy(alpha = 0.18f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                color = accentColor,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.6.sp
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = formatter.format(score),
                                    color = if (score > 0 || isActive) Color.White else Color(0xFF6B6B78),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        // Active mode helper description
                        Text(
                            text = currentAssistantMode.description,
                            color = Color(0xFF9393A6),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                        )
                    }

                    // 2. PLAY BOARD CUSTOMIZATION
                    SectionHeader(title = "PLAY BOARD")

                    // Borders & Display Controls
                    SettingToggleRow(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "Show Best Score",
                        subtitle = if (showBestScore) "Always shown above your score" else "Hidden during gameplay",
                        isChecked = showBestScore,
                        onToggle = onToggleShowBestScore,
                        testTag = "show_best_score_switch"
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.CropSquare,
                        title = "Outer Board Border",
                        subtitle = if (isWhiteBorderEnabled) "Crisp white frame around the board" else "Subtle dark frame",
                        isChecked = isWhiteBorderEnabled,
                        onToggle = onToggleWhiteBorder,
                        testTag = "white_border_switch"
                    )

                    GridOutlineSliderCard(
                        opacity = gridBorderOpacity,
                        onOpacityChange = onGridBorderOpacityChange
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.Extension,
                        title = "Piece Tray Borders",
                        subtitle = if (isPuzzleBorderEnabled) "Highlighted borders on piece slots" else "Subtle dark tray slots",
                        isChecked = isPuzzleBorderEnabled,
                        onToggle = onTogglePuzzleBorder,
                        testTag = "puzzle_border_switch"
                    )

                    // 3. CONTROLS & GAMEPLAY
                    SectionHeader(title = "CONTROLS & GAMEPLAY")

                    SettingToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Haptic Feedback",
                        subtitle = if (isHapticsEnabled) "On" else "Off",
                        isChecked = isHapticsEnabled,
                        onToggle = onToggleHaptics,
                        testTag = "vibration_switch"
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Extraordinary Blocks",
                        subtitle = if (isExtraordinaryEnabled) "Special shapes enabled (C, U, cross, frame)" else "Classic shapes only",
                        isChecked = isExtraordinaryEnabled,
                        onToggle = onToggleExtraordinary,
                        testTag = "extraordinary_blocks_switch"
                    )

                    // 4. ACTIONS
                    SectionHeader(title = "ACTIONS")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0E0E15))
                            .border(1.dp, Color(0xFF232332), RoundedCornerShape(16.dp))
                            .clickable {
                                onRestartGame()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("restart_game_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Restart Game",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Reset score and clear the board",
                                    color = Color(0xFF7A7A88),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Restart game",
                                tint = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // 5. APP UPDATES
                    SectionHeader(title = "APP UPDATES")

                    AppUpdateSection(
                        updateState = updateState,
                        onCheckForUpdates = onCheckForUpdates,
                        onDownloadUpdate = onDownloadUpdate,
                        onCancelDownload = onCancelDownload,
                        onOpenPermissionSettings = onOpenInstallPermissionSettings,
                        onInstallUpdate = onInstallUpdate
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Mid-game difficulty switch confirmation popup
            val targetMode = pendingModeSwitch
            if (targetMode != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .clickable { pendingModeSwitch = null }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF0E0E15))
                            .border(1.2.dp, Color(0xFF2B2B3C), RoundedCornerShape(24.dp))
                            .clickable(enabled = false) {}
                            .padding(22.dp)
                            .testTag("mode_switch_confirm_dialog"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF191926))
                                .border(1.dp, Color(0xFF323246), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = "SWITCH TO ${targetMode.title.uppercase()}?",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "You have a game in progress on ${currentAssistantMode.title}. To switch to ${targetMode.title}, your current board and score will be reset. Your coins and high scores will be kept.",
                            color = Color(0xFFA0A0B4),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    pendingModeSwitch = null
                                    onSelectAssistantMode(targetMode)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("confirm_mode_switch_button")
                            ) {
                                Text(
                                    text = "RESET & SWITCH",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp
                                )
                            }

                            OutlinedButton(
                                onClick = { pendingModeSwitch = null },
                                border = BorderStroke(1.dp, Color(0xFF323246)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cancel_mode_switch_button")
                            ) {
                                Text(
                                    text = "CANCEL",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color(0xFF7A7A8E),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isChecked) Color(0xFF13131B) else Color(0xFF0E0E15))
            .border(
                width = 1.dp,
                color = if (isChecked) Color(0xFF282838) else Color(0xFF1E1E2A),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isChecked) Color.White else Color(0xFF7A7A88),
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = if (isChecked) Color(0xFFA0A0B0) else Color(0xFF6B6B78),
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
            checked = isChecked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color.White,
                checkedBorderColor = Color.White,
                uncheckedThumbColor = Color(0xFFA8A8B8),
                uncheckedTrackColor = Color(0xFF262634),
                uncheckedBorderColor = Color(0xFF3E3E50)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
