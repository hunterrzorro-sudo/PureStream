package com.purestream.app

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

data class StreamItem(
    val title: String,
    val url: String,
    val userAgent: String = "",
    val referer: String = "",
    val cookie: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF090A0F),
                    surface = Color(0xFF12151E),
                    primary = Color(0xFF00E5FF),
                    onPrimary = Color(0xFF001F24),
                    onBackground = Color(0xFFF2F5F9),
                    onSurface = Color(0xFFF2F5F9)
                )
            ) {
                PureStreamApp()
            }
        }
    }
}

@Composable
fun PureStreamApp() {
    var activeStream by remember { mutableStateOf<StreamItem?>(null) }
    val savedStreams = remember {
        mutableStateListOf(
            StreamItem("Big Buck Bunny (1080p HLS)", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"),
            StreamItem("Sintel 4K Test Stream", "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090A0F))
    ) {
        // Unique Fluid Scale + Fade + Blur-Feel Transition between Hub and Player
        AnimatedContent(
            targetState = activeStream,
            transitionSpec = {
                if (targetState != null) {
                    (scaleIn(
                        initialScale = 0.88f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow)
                    ) + fadeIn(tween(350))) togetherWith
                    (scaleOut(
                        targetScale = 1.08f,
                        animationSpec = tween(300)
                    ) + fadeOut(tween(250)))
                } else {
                    (scaleIn(
                        initialScale = 1.08f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)
                    ) + fadeIn(tween(320))) togetherWith
                    (scaleOut(
                        targetScale = 0.88f,
                        animationSpec = tween(260)
                    ) + fadeOut(tween(220)))
                }
            },
            label = "ScreenMorphTransition"
        ) { stream ->
            if (stream == null) {
                StreamHubScreen(
                    savedStreams = savedStreams,
                    onPlayStream = { activeStream = it },
                    onSaveStream = { savedStreams.add(0, it) }
                )
            } else {
                PlayerScreen(
                    stream = stream,
                    onBack = { activeStream = null }
                )
            }
        }
    }
}

@Composable
fun StreamHubScreen(
    savedStreams: List<StreamItem>,
    onPlayStream: (StreamItem) -> Unit,
    onSaveStream: (StreamItem) -> Unit
) {
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var showHeaders by remember { mutableStateOf(false) }
    var userAgent by remember { mutableStateOf("") }
    var referer by remember { mutableStateOf("") }
    var cookie by remember { mutableStateOf("") }

    val localPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            onPlayStream(StreamItem(title = "Local Video", url = it.toString()))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Minimalist Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "PURESTREAM",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    color = Color(0xFF00E5FF)
                )
                Text(
                    text = "Zero-clutter network engine",
                    fontSize = 12.sp,
                    color = Color(0xFF8A94A6)
                )
            }

            // Optional Local File Pill Button
            Surface(
                onClick = { localPicker.launch(arrayOf("video/*")) },
                shape = CircleShape,
                color = Color(0xFF161B26),
                modifier = Modifier.border(1.dp, Color(0xFF252D3D), CircleShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = "Local",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Local", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Glassmorphic Stream Launcher Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF161B28), Color(0xFF10131C))
                    )
                )
                .border(1.dp, Color(0xFF252E42), RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = { Text("Paste .m3u8, .mpd, .mp4, or .mkv link...", fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF283145)
                )
            )

            // Expandable Headers & Name Drawer (Spring Animated)
            AnimatedVisibility(
                visible = showHeaders,
                enter = expandVertically(spring(dampingRatio = 0.8f)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        placeholder = { Text("Stream Name (optional)", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = userAgent,
                        onValueChange = { userAgent = it },
                        placeholder = { Text("User-Agent (optional)", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = referer,
                            onValueChange = { referer = it },
                            placeholder = { Text("Referer", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cookie,
                            onValueChange = { cookie = it },
                            placeholder = { Text("Cookie", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showHeaders = !showHeaders }) {
                    Icon(
                        if (showHeaders) Icons.Rounded.ExpandLess else Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = Color(0xFF8A94A6),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (showHeaders) "Hide Headers" else "HTTP Headers",
                        color = Color(0xFF8A94A6),
                        fontSize = 13.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (urlInput.isNotBlank()) {
                        IconButton(
                            onClick = {
                                onSaveStream(
                                    StreamItem(
                                        title = titleInput.ifBlank { "Custom Stream" },
                                        url = urlInput.trim(),
                                        userAgent = userAgent.trim(),
                                        referer = referer.trim(),
                                        cookie = cookie.trim()
                                    )
                                )
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF1F2636))
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save", tint = Color(0xFF00E5FF))
                        }
                    }

                    Button(
                        onClick = {
                            if (urlInput.isNotBlank()) {
                                onPlayStream(
                                    StreamItem(
                                        title = titleInput.ifBlank { "Network Stream" },
                                        url = urlInput.trim(),
                                        userAgent = userAgent.trim(),
                                        referer = referer.trim(),
                                        cookie = cookie.trim()
                                    )
                                )
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF001F24))
                        Spacer(Modifier.width(4.dp))
                        Text("Stream", color = Color(0xFF001F24), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "QUICK LAUNCH",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = Color(0xFF647087)
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(savedStreams) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF121621))
                        .border(1.dp, Color(0xFF1E2536), RoundedCornerShape(18.dp))
                        .clickable { onPlayStream(item) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00E5FF).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF00E5FF))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.url, fontSize = 12.sp, color = Color(0xFF7B869C), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(stream: StreamItem, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var showHud by remember { mutableStateOf(true) }
    var gestureIndicator by remember { mutableStateOf<String?>(null) }

    // Auto-hide minimal HUD after 3 seconds
    LaunchedEffect(showHud) {
        if (showHud) {
            delay(3000)
            showHud = false
        }
    }

    // Hide indicator pill quickly
    LaunchedEffect(gestureIndicator) {
        if (gestureIndicator != null) {
            delay(900)
            gestureIndicator = null
        }
    }

    // Immersive Landscape Fullscreen Lifecycle
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val window = activity?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler { onBack() }

    // Build ExoPlayer with Custom HTTP Headers
    val exoPlayer = remember(stream) {
        val headers = mutableMapOf<String, String>()
        if (stream.userAgent.isNotBlank()) headers["User-Agent"] = stream.userAgent
        if (stream.referer.isNotBlank()) headers["Referer"] = stream.referer
        if (stream.cookie.isNotBlank()) headers["Cookie"] = stream.cookie

        val okHttpClient = OkHttpClient.Builder().build()
        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setDefaultRequestProperties(headers)
            .apply {
                if (stream.userAgent.isNotBlank()) setUserAgent(stream.userAgent)
            }

        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(stream.url))
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { showHud = !showHud },
                    onDoubleTap = { offset ->
                        val width = size.width
                        if (offset.x < width / 2f) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000).coerceAtLeast(0))
                            gestureIndicator = "-10s"
                        } else {
                            exoPlayer.seekTo(exoPlayer.currentPosition + 10_000)
                            gestureIndicator = "+10s"
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    val isLeftSide = change.position.x < size.width / 2f
                    val delta = -dragAmount / size.height

                    if (isLeftSide) {
                        // Brightness Gesture
                        val lp = activity?.window?.attributes
                        val current = if ((lp?.screenBrightness ?: -1f) < 0f) 0.5f else lp!!.screenBrightness
                        val next = (current + delta * 1.5f).coerceIn(0.05f, 1.0f)
                        lp?.screenBrightness = next
                        activity?.window?.attributes = lp
                        gestureIndicator = "Brightness ${(next * 100).toInt()}%"
                    } else {
                        // Volume Gesture
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        val step = if (delta > 0) 1 else -1
                        if (kotlin.math.abs(dragAmount) > 12f) {
                            val nextVol = (curVol + step).coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                            gestureIndicator = "Volume ${(nextVol * 100 / maxVol)}%"
                        }
                    }
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    this.resizeMode = resizeMode
                }
            },
            update = { view ->
                view.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Tactile Center Gesture Pill
        AnimatedVisibility(
            visible = gestureIndicator != null,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = gestureIndicator ?: "",
                    color = Color(0xFF00E5FF),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }

        // Minimalist Glassmorphic Floating HUD (Zero Clutter)
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(250)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(20.dp)
            ) {
                // Top Floating Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(CircleShape)
                        .background(Color(0xFF10131C).copy(alpha = 0.82f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stream.title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }

                // Bottom Floating Control Pill (Play/Pause + Aspect Ratio ONLY)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .clip(CircleShape)
                        .background(Color(0xFF10131C).copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    var isPlaying by remember { mutableStateOf(true) }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                isPlaying = false
                            } else {
                                exoPlayer.play()
                                isPlaying = true
                            }
                        }
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Aspect Ratio Cycle Pill
                    TextButton(
                        onClick = {
                            resizeMode = when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT -> {
                                    gestureIndicator = "Fill"
                                    AspectRatioFrameLayout.RESIZE_MODE_FILL
                                }
                                AspectRatioFrameLayout.RESIZE_MODE_FILL -> {
                                    gestureIndicator = "Zoom"
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                }
                                else -> {
                                    gestureIndicator = "Fit"
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Fill"
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
                                else -> "Fit"
                            },
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
