package com.example.ui.components

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.localization.UiStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintGlow
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.PlayerMedia
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerDialog(
    media: PlayerMedia,
    strings: UiStrings,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var sliderFraction by remember { mutableFloatStateOf(0f) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var audioPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    // Audio-only playback via MediaPlayer
    if (media.isAudio) {
        DisposableEffect(media.mediaUrl) {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                try {
                    val uri = Uri.parse(media.mediaUrl)
                    if (uri.scheme == "content" || uri.scheme == "file") {
                        setDataSource(context, uri)
                    } else {
                        setDataSource(media.mediaUrl)
                    }
                    setOnPreparedListener { mp ->
                        isBuffering = false
                        durationMs = mp.duration.coerceAtLeast(1)
                        mp.start()
                        isPlaying = true
                    }
                    setOnCompletionListener {
                        isPlaying = false
                    }
                    setOnErrorListener { _, _, _ ->
                        isBuffering = false
                        errorMessage = strings.playerErrorMsg
                        true
                    }
                    prepareAsync()
                } catch (e: Exception) {
                    isBuffering = false
                    errorMessage = e.localizedMessage ?: strings.playerErrorMsg
                }
            }
            audioPlayerRef = player

            onDispose {
                try {
                    player.stop()
                } catch (_: Exception) {
                }
                player.release()
                audioPlayerRef = null
            }
        }
    }

    // Periodic position ticker
    LaunchedEffect(isPlaying, isBuffering, media.mediaUrl) {
        while (true) {
            delay(350L)
            if (media.isAudio) {
                audioPlayerRef?.let { mp ->
                    try {
                        if (mp.isPlaying) {
                            positionMs = mp.currentPosition
                            durationMs = mp.duration.coerceAtLeast(1)
                            sliderFraction = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                        }
                    } catch (_: Exception) {
                    }
                }
            } else {
                videoViewRef?.let { vv ->
                    try {
                        if (vv.isPlaying) {
                            positionMs = vv.currentPosition
                            if (vv.duration > 0) durationMs = vv.duration
                            if (durationMs > 0) {
                                sliderFraction = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0D171B),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = media.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MintGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeButton,
                            tint = Color.White
                        )
                    }
                }

                // Media Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (media.isAudio) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (!media.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = media.thumbnailUrl,
                                    contentDescription = media.title,
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.35f,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_sample_thumb_1796047761311),
                                    contentDescription = media.title,
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.35f,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = TealPrimary.copy(alpha = 0.25f),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = strings.playerAudioMode,
                                            tint = MintGlow,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = strings.playerAudioMode,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(Uri.parse(media.mediaUrl))
                                    setOnPreparedListener { mp ->
                                        mediaPlayerRef = mp
                                        isBuffering = false
                                        durationMs = mp.duration.coerceAtLeast(1)
                                        mp.isLooping = true
                                        start()
                                        isPlaying = true
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        isBuffering = false
                                        errorMessage = strings.playerErrorMsg
                                        true
                                    }
                                    videoViewRef = this
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (isBuffering && errorMessage == null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = MintGlow)
                            Text(
                                text = strings.playerBuffering,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // Controls + Seek Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Slider(
                        value = sliderFraction,
                        onValueChange = { fraction ->
                            sliderFraction = fraction
                            val seekTarget = (fraction * durationMs).toInt()
                            positionMs = seekTarget
                            if (media.isAudio) {
                                audioPlayerRef?.seekTo(seekTarget)
                            } else {
                                videoViewRef?.seekTo(seekTarget)
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = MintGlow,
                            activeTrackColor = TealPrimary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatMillis(positionMs)} / ${formatMillis(durationMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = Color.White.copy(alpha = 0.8f)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    val vol = if (isMuted) 0f else 1f
                                    mediaPlayerRef?.setVolume(vol, vol)
                                    audioPlayerRef?.setVolume(vol, vol)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = Color.White
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = TealPrimary
                            ) {
                                IconButton(
                                    onClick = {
                                        if (media.isAudio) {
                                            audioPlayerRef?.let { mp ->
                                                if (mp.isPlaying) {
                                                    mp.pause()
                                                    isPlaying = false
                                                } else {
                                                    mp.start()
                                                    isPlaying = true
                                                }
                                            }
                                        } else {
                                            videoViewRef?.let { vv ->
                                                if (vv.isPlaying) {
                                                    vv.pause()
                                                    isPlaying = false
                                                } else {
                                                    vv.start()
                                                    isPlaying = true
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("player_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMillis(ms: Int): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%02d:%02d".format(mins, secs)
}
