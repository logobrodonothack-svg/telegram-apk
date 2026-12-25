package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.UserProfile
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TelegramBlue

private data class StrikeTierInfo(
    val level: Int,
    val ratioLabel: String,
    val title: String,
    val description: String,
    val color: Color,
    val icon: ImageVector,
)

private val StrikeTiers = listOf(
    StrikeTierInfo(
        level = 0,
        ratioLabel = "0/3 Copyright Strike",
        title = "No Copyright Strike",
        description = "Your account is active and in good standing with zero violations.",
        color = Color(0xFF2EA043),
        icon = Icons.Rounded.VerifiedUser,
    ),
    StrikeTierInfo(
        level = 1,
        ratioLabel = "1/3 Copyright Strike",
        title = "1 Copyright Strike",
        description = "First warning issued for copyrighted media. Remove flagged content to stay safe.",
        color = Color(0xFFD99A00),
        icon = Icons.Rounded.WarningAmber,
    ),
    StrikeTierInfo(
        level = 2,
        ratioLabel = "2/3 Copyright Strike",
        title = "2 Copyright Strike",
        description = "Final warning. Receiving one more copyright strike will discontinue this account.",
        color = Color(0xFFEF6C00),
        icon = Icons.Rounded.ReportProblem,
    ),
    StrikeTierInfo(
        level = 3,
        ratioLabel = "3/3 Copyright Strike",
        title = "3 Copyright Strike",
        description = "Telegram account discontinued due to reaching 3 copyright strikes.",
        color = Color(0xFFD93838),
        icon = Icons.Rounded.GppBad,
    ),
)

@Composable
fun AccountStatusScreen(
    profile: UserProfile?,
    isGuestMode: Boolean,
    onBack: () -> Unit,
    onSetStrikes: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val extras = LocalTelegramColors.current
    val pageBg = if (extras.isDark) Color(0xFF0E1621) else Color(0xFFEFF3F6)
    val cardColor = if (extras.isDark) Color(0xFF17212B) else Color.White

    val currentStrikes = profile?.strikeCount ?: 0
    val currentTier = StrikeTiers.firstOrNull { it.level == currentStrikes } ?: StrikeTiers.first()
    val isDiscontinued = currentStrikes >= 3

    var showAppealDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 32.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = cardColor,
                shadowElevation = 2.dp,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("account_status_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Account Status",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Prominent Discontinued Banner when 3/3 strikes reached
        if (isDiscontinued) {
            Surface(
                color = ErrorRed,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_discontinued_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Telegram account discontinued",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "3/3 Copyright Strike limit reached.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Hero Current Status Card
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(currentTier.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = currentTier.icon,
                        contentDescription = currentTier.title,
                        tint = currentTier.color,
                        modifier = Modifier.size(40.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = currentTier.color.copy(alpha = 0.14f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = currentTier.ratioLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = currentTier.color,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("account_status_ratio_label"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isDiscontinued) "Telegram account discontinued" else currentTier.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDiscontinued) ErrorRed else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = currentTier.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 3-Segment Strike Progress Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (slot in 1..3) {
                        val active = currentStrikes >= slot
                        val segColor = when {
                            !active -> MaterialTheme.colorScheme.surfaceVariant
                            slot == 1 -> Color(0xFFD99A00)
                            slot == 2 -> Color(0xFFEF6C00)
                            else -> ErrorRed
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(segColor),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("0/3", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("1/3", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("2/3", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("3/3", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ErrorRed)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isGuestMode) "Guest Account · Local Status" else "Account: ${profile?.displayName.orEmpty().ifBlank { "Telegram User" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Copyright Strike Levels",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TelegramBlue,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )

        // All 4 Strike Policy Tiers (tappable to preview/select status)
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                StrikeTiers.forEachIndexed { index, tier ->
                    val isCurrent = tier.level == currentStrikes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetStrikes(tier.level) }
                            .background(if (isCurrent) tier.color.copy(alpha = 0.08f) else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("strike_tier_${tier.level}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(tier.color.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tier.icon,
                                contentDescription = tier.title,
                                tint = tier.color,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = tier.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 15.sp,
                                    ),
                                    color = if (tier.level == 3) ErrorRed else MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    color = tier.color.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "${tier.level}/3",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = tier.color,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tier.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isCurrent) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Current status",
                                tint = tier.color,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    if (index < StrikeTiers.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 72.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Strike Action Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { onSetStrikes((currentStrikes + 1).coerceAtMost(3)) },
                enabled = currentStrikes < 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (currentStrikes >= 2) ErrorRed else Color(0xFFEF6C00),
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("add_copyright_strike_button"),
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Strike")
            }

            OutlinedButton(
                onClick = { showAppealDialog = true },
                enabled = currentStrikes > 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .border(
                        width = 0.dp,
                        color = Color.Transparent,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .testTag("appeal_reset_strikes_button"),
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset to 0/3")
            }
        }
    }

    if (showAppealDialog) {
        AlertDialog(
            onDismissRequest = { showAppealDialog = false },
            title = { Text("Reset Copyright Strikes?") },
            text = {
                Text("Restore this account back to 0/3 Copyright Strike (No Copyright Strike) and active status?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAppealDialog = false
                        onSetStrikes(0)
                    }
                ) { Text("Restore to 0/3") }
            },
            dismissButton = {
                TextButton(onClick = { showAppealDialog = false }) { Text("Cancel") }
            },
        )
    }
}
