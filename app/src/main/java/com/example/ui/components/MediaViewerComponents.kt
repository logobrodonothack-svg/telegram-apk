package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.MediaStorageHelper
import java.io.File

@Composable
fun MediaThumbnailBox(
    mediaUrl: String,
    mediaType: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    playIconSize: Dp = 36.dp,
    showVideoLabel: Boolean = false,
) {
    val isVideo = mediaType.equals("VIDEO", ignoreCase = true)
    var thumbUri by remember(mediaUrl, mediaType) {
        mutableStateOf(
            if (isVideo) MediaStorageHelper.existingThumbnailUriFor(mediaUrl, mediaType)
            else mediaUrl
        )
    }

    LaunchedEffect(mediaUrl, isVideo) {
        if (isVideo && thumbUri == null) {
            thumbUri = MediaStorageHelper.ensureVideoThumbnail(mediaUrl)
        }
    }

    val coilModel = remember(thumbUri) {
        thumbUri?.let { MediaStorageHelper.toCoilModel(it) }
    }

    Box(
        modifier = modifier.background(Color(0xFF1A222C)),
        contentAlignment = Alignment.Center,
    ) {
        if (coilModel != null) {
            AsyncImage(
                model = coilModel,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (isVideo) {
            Box(
                modifier = Modifier
                    .size(playIconSize)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(playIconSize * 0.62f),
                )
            }
            if (showVideoLabel) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun InlineVideoPreview(
    mediaUrl: String,
    modifier: Modifier = Modifier,
) {
    val resolvedUri = remember(mediaUrl) {
        if (mediaUrl.startsWith("/")) Uri.fromFile(File(mediaUrl)) else Uri.parse(mediaUrl)
    }
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(resolvedUri)
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    start()
                }
                setOnErrorListener { _, _, _ -> true }
            }
        },
        update = { view ->
            val currentTag = view.tag as? String
            if (currentTag != mediaUrl) {
                view.tag = mediaUrl
                view.setVideoURI(resolvedUri)
                view.start()
            }
        },
        modifier = modifier,
    )
}

@Composable
fun FullScreenMediaDialog(
    mediaUrl: String,
    mediaType: String,
    title: String = "",
    caption: String = "",
    onDismiss: () -> Unit,
) {
    val isVideo = mediaType.equals("VIDEO", ignoreCase = true)
    val coilModel = remember(mediaUrl) { MediaStorageHelper.toCoilModel(mediaUrl) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .clickable(enabled = !isVideo) { onDismiss() },
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close viewer",
                    tint = Color.White,
                )
            }

            if (title.isNotBlank()) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 20.dp, top = 26.dp, end = 64.dp),
                )
            }

            if (isVideo) {
                InlineVideoPreview(
                    mediaUrl = mediaUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .align(Alignment.Center),
                )
            } else {
                AsyncImage(
                    model = coilModel,
                    contentDescription = caption.ifBlank { title.ifBlank { "Shared photo" } },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(horizontal = 8.dp),
                )
            }

            if (caption.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Text(
                        text = caption,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}
