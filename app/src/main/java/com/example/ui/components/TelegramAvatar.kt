package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ChatType
import com.example.data.MediaStorageHelper
import com.example.data.buildInitials
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TelegramBlue

@Composable
fun TelegramAvatar(
    title: String,
    colorHex: Long,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    initials: String = "",
    photoUrl: String = "",
    chatType: ChatType? = null,
    showOnlineDot: Boolean = false,
) {
    val baseColor = Color(colorHex)
    val extras = LocalTelegramColors.current
    val resolvedInitials = initials.ifBlank { buildInitials(title) }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            baseColor.copy(alpha = 0.92f),
                            baseColor,
                        )
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                chatType == ChatType.SAVED -> Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = "Saved Messages",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.48f),
                )
                photoUrl.isNotBlank() -> AsyncImage(
                    model = MediaStorageHelper.toCoilModel(photoUrl),
                    contentDescription = "$title avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                chatType == ChatType.GROUP && resolvedInitials.isBlank() -> Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = "Group avatar",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f),
                )
                chatType == ChatType.CHANNEL && resolvedInitials.isBlank() -> Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = "Channel avatar",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f),
                )
                else -> Text(
                    text = resolvedInitials,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (size.value * 0.34f).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        if (showOnlineDot) {
            val dotSize = (size * 0.27f).coerceIn(11.dp, 15.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-1).dp, y = (-1).dp)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(extras.onlineDot)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = "Verified",
        tint = TelegramBlue,
        modifier = modifier.size(size),
    )
}
