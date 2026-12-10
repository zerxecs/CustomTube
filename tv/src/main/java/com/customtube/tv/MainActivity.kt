package com.customtube.tv

import android.content.Context
import android.os.Bundle
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

private val TvRed = Color(0xFFFF4545)
private data class TvPalette(val bg: Color, val surface: Color, val text: Color, val muted: Color)
private val TvDark = TvPalette(Color(0xFF101010), Color(0xFF202020), Color.White, Color(0xFFAAAAAA))
private val TvLight = TvPalette(Color(0xFFF4F5F7), Color.White, Color(0xFF181818), Color(0xFF62666D))
private val LocalTvPalette = androidx.compose.runtime.staticCompositionLocalOf { TvDark }
private val TvBg: Color @Composable get() = LocalTvPalette.current.bg
private val TvSurface: Color @Composable get() = LocalTvPalette.current.surface
private val TvText: Color @Composable get() = LocalTvPalette.current.text
private val TvMuted: Color @Composable get() = LocalTvPalette.current.muted

data class DemoVideo(
    val id: String,
    val title: String,
    val channel: String,
    val description: String,
    val views: String,
    val age: String,
    val duration: String,
    val category: String,
    val color: Color,
    val videoId: String = "",
    val thumbnailUrl: String = ""
)

private val tvSamples = listOf(
    DemoVideo("demo1", "Welcome to CustomTube TV", "CustomTube", "Connect a YouTube Data API key in the Owner Control Room to load live videos.", "Sample", "Demo", "00:30", "Featured", Color(0xFF315C83)),
    DemoVideo("demo2", "Explore technology and science", "CustomTube", "Browse topics using the TV remote.", "Sample", "Demo", "00:30", "Technology", Color(0xFF795548)),
    DemoVideo("demo3", "Gaming and entertainment", "CustomTube", "Your restrictions remain local to this TV app.", "Sample", "Demo", "00:30", "Gaming", Color(0xFF5B4389))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("customtube_tv_settings", Context.MODE_PRIVATE)
        setContent {
            var dark by remember { mutableStateOf(prefs.getString("theme_mode", "dark") != "light") }
            TvTheme(dark) {
                CustomTubeTvApp(
                    prefs = prefs,
                    darkTheme = dark,
                    onThemeChange = {
                        dark = it
                        prefs.edit().putString("theme_mode", if (it) "dark" else "light").apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun TvTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) TvDark else TvLight
    val colors = if (dark) darkColorScheme(
        primary = TvRed, background = palette.bg, surface = palette.surface,
        onBackground = palette.text, onSurface = palette.text
    ) else lightColorScheme(
        primary = TvRed, background = palette.bg, surface = palette.surface,
        onBackground = palette.text, onSurface = palette.text
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalTvPalette provides palette) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}

@Composable
private fun CustomTubeTvApp(
    prefs: android.content.SharedPreferences,
    darkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit
) {
    var apiKey by remember { mutableStateOf(prefs.getString("youtube_api_key", "").orEmpty()) }
    val keywords = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("blocked_keywords", setOf("phone", "smartphone", "iphone"))?.toList().orEmpty())
        }
    }
    var filterTitle by remember { mutableStateOf(prefs.getBoolean("filter_title", true)) }
    var filterChannel by remember { mutableStateOf(prefs.getBoolean("filter_channel", true)) }
    var filterDescription by remember { mutableStateOf(prefs.getBoolean("filter_description", true)) }
    var partial by remember { mutableStateOf(prefs.getBoolean("partial_matching", false)) }
    var smartTopics by remember { mutableStateOf(prefs.getStringSet("smart_blocked_topics", emptySet())?.toSet() ?: emptySet()) }
    var politicsRegion by remember { mutableStateOf(prefs.getString("politics_region", "PH") ?: "PH") }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var tab by remember { mutableStateOf("Home") }
    var videos by remember { mutableStateOf<List<DemoVideo>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<DemoVideo?>(null) }
    var ownerRoom by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var versionTaps by remember { mutableIntStateOf(0) }

    val rules = remember(keywords.toList(), filterTitle, filterChannel, filterDescription, partial, smartTopics, politicsRegion) {
        FilterRules(keywords.toList(), filterTitle, filterChannel, filterDescription, partial, smartTopics, politicsRegion)
    }

    LaunchedEffect(apiKey, query, category, tab) {
        if (apiKey.isBlank() || tab !in listOf("Home", "Search")) {
            videos = emptyList()
            loading = false
            return@LaunchedEffect
        }
        if (query.isNotBlank()) delay(350)
        loading = true
        error = ""
        try {
            videos = YouTubeDataApi.load(apiKey, if (tab == "Search") query else "", category)
        } catch (e: Exception) {
            error = e.message ?: "Unable to load videos."
            videos = emptyList()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(keywords.toList(), filterTitle, filterChannel, filterDescription, partial, smartTopics, politicsRegion) {
        prefs.edit()
            .putStringSet("blocked_keywords", keywords.toSet())
            .putBoolean("filter_title", filterTitle)
            .putBoolean("filter_channel", filterChannel)
            .putBoolean("filter_description", filterDescription)
            .putBoolean("partial_matching", partial)
            .putStringSet("smart_blocked_topics", smartTopics)
            .putString("politics_region", politicsRegion)
            .apply()
    }

    val source = if (apiKey.isBlank()) tvSamples else videos
    val blockedQuery = FilterEngine.isQueryBlocked(query, rules)
    val filtered = remember(source, rules, query, blockedQuery) {
        if (blockedQuery) emptyList() else source.filter {
            FilterEngine.evaluate(it, rules).allowed &&
                (query.isBlank() || (it.title + " " + it.channel + " " + it.description).contains(query, true))
        }
    }

    Column(Modifier.fillMaxSize().background(TvBg).padding(horizontal = 42.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("CustomTube", color = TvText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(36.dp))
            listOf("Home", "Search", "You").forEach { item ->
                TvNavButton(item, tab == item, Modifier.padding(end = 10.dp)) {
                    tab = item
                    selected = null
                    ownerRoom = false
                }
            }
            Spacer(Modifier.weight(1f))
            Text(if (darkTheme) "DARK" else "LIGHT", color = TvMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(20.dp))

        when {
            ownerRoom -> TvOwnerControlRoom(
                apiKey, { apiKey = it; prefs.edit().putString("youtube_api_key", it).apply() },
                keywords, { keywords.remove(it) }, { word ->
                    val clean = word.trim().lowercase()
                    if (clean.isNotBlank() && clean !in keywords) keywords.add(clean)
                },
                filterTitle, { filterTitle = it }, filterChannel, { filterChannel = it },
                filterDescription, { filterDescription = it }, partial, { partial = it },
                smartTopics, { topic, enabled -> smartTopics = if (enabled) smartTopics + topic else smartTopics - topic },
                politicsRegion, { region ->
                    politicsRegion = region
                    if (smartTopics.any { it.startsWith("politics:") }) {
                        smartTopics = smartTopics.filterNot { it.startsWith("politics:") }.toSet() + "politics:" + region
                    }
                },
                onExit = { ownerRoom = false }
            )
            selected != null -> TvVideoDetails(selected!!, apiKey) { selected = null }
            tab == "You" -> TvSettings(darkTheme, onThemeChange, onVersionTap = {
                versionTaps++
                if (versionTaps >= 7) {
                    versionTaps = 0
                    pin = ""
                    confirmPin = ""
                    pinError = ""
                    showPin = true
                }
            })
            else -> {
                if (tab == "Search") {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(0.7f),
                        label = { Text("Search videos") }, singleLine = true
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("All", "Technology", "Gaming", "Music", "Education").forEach {
                        TvNavButton(it, category == it) { category = it }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(if (tab == "Search") "Search results" else "Recommended", color = TvText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        apiKey.isBlank() -> "Demo feed · connect YouTube in Owner Control Room for live videos."
                        loading -> "Loading YouTube videos…"
                        error.isNotBlank() -> error
                        else -> filtered.size.toString() + " videos passed your restrictions"
                    },
                    color = TvMuted, fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
                if (filtered.isEmpty() && !loading) {
                    Text("No videos to show. Check your connection, API key, or restrictions.", color = TvMuted, fontSize = 16.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        item {
                            TvVideoRow("Featured", filtered.take(12)) { selected = it }
                        }
                        item {
                            TvVideoRow("More to explore", filtered.drop(12).ifEmpty { filtered.take(8) }) { selected = it }
                        }
                    }
                }
            }
        }
    }

    if (showPin) {
        val exists = OwnerPinStore.hasPin(prefs)
        AlertDialog(
            onDismissRequest = { showPin = false },
            title = { Text(if (exists) "Owner access" else "Create owner PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (exists) "Enter the private PIN for this TV app." else "Create a 4–12 digit PIN for this TV app.")
                    OutlinedTextField(
                        value = pin, onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) pin = it },
                        label = { Text(if (exists) "PIN" else "Create PIN") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (!exists) OutlinedTextField(
                        value = confirmPin, onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm PIN") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (pinError.isNotBlank()) Text(pinError, color = TvRed)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (exists) {
                        if (OwnerPinStore.verify(prefs, pin)) { ownerRoom = true; showPin = false }
                        else pinError = "Incorrect PIN."
                    } else if (pin.length !in 4..12) pinError = "PIN must be 4–12 digits."
                    else if (pin != confirmPin) pinError = "PINs do not match."
                    else {
                        OwnerPinStore.create(prefs, pin)
                        ownerRoom = true
                        showPin = false
                    }
                }) { Text(if (exists) "Unlock" else "Create PIN") }
            },
            dismissButton = { TextButton(onClick = { showPin = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TvNavButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "tvFocusScale")
    Surface(
        modifier = modifier.onFocusChanged { focused = it.isFocused }.graphicsLayer { scaleX = scale; scaleY = scale }.focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) TvRed else TvSurface,
        border = if (focused) BorderStroke(2.dp, TvText) else null
    ) {
        Text(label, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            color = if (selected) Color.White else TvText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TvVideoRow(title: String, videos: List<DemoVideo>, onSelect: (DemoVideo) -> Unit) {
    Column {
        Text(title, color = TvText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(videos, key = { it.id }) { video -> TvVideoCard(video) { onSelect(video) } }
        }
    }
}

@Composable
private fun TvVideoCard(video: DemoVideo, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "cardFocusScale")
    Column(
        Modifier.width(260.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            border = if (focused) BorderStroke(3.dp, TvRed) else null,
            color = video.color
        ) {
            Box(Modifier.fillMaxWidth().height(146.dp)) {
                if (video.thumbnailUrl.isNotBlank()) {
                    AsyncImage(video.thumbnailUrl, contentDescription = video.title, modifier = Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(video.color), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.PlayCircle, null, tint = Color.White, modifier = Modifier.size(54.dp))
                    }
                }
                Surface(Modifier.align(Alignment.BottomEnd).padding(7.dp), color = Color(0xCC000000), shape = RoundedCornerShape(4.dp)) {
                    Text(video.duration, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), color = Color.White, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(video.title, color = TvText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(video.channel + " · " + video.views, color = TvMuted, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun TvSettings(dark: Boolean, onTheme: (Boolean) -> Unit, onVersionTap: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("You", color = TvText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("App preferences", color = TvMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Appearance", color = TvText, fontSize = 19.sp)
                Text(if (dark) "Dark mode" else "Light mode", color = TvMuted, fontSize = 13.sp)
            }
            Switch(checked = dark, onCheckedChange = onTheme)
        }
        Text("Terms & policies", color = TvText, fontSize = 18.sp)
        Text("CustomTube TV · Version 1.0.0", color = TvMuted, modifier = Modifier.clickable(onClick = onVersionTap).padding(vertical = 10.dp))
        Text("The YouTube API key and content restrictions are managed in the private Owner Control Room.", color = TvMuted, fontSize = 13.sp)
    }
}

@Composable
private fun TvOwnerControlRoom(
    apiKey: String, onSaveApiKey: (String) -> Unit,
    keywords: List<String>, onRemove: (String) -> Unit, onAdd: (String) -> Unit,
    filterTitle: Boolean, onTitle: (Boolean) -> Unit,
    filterChannel: Boolean, onChannel: (Boolean) -> Unit,
    filterDescription: Boolean, onDescription: (Boolean) -> Unit,
    partial: Boolean, onPartial: (Boolean) -> Unit,
    smartTopics: Set<String>, onSmartTopic: (String, Boolean) -> Unit,
    politicsRegion: String, onRegion: (String) -> Unit,
    onExit: () -> Unit
) {
    var keyDraft by remember(apiKey) { mutableStateOf(apiKey) }
    var newWord by remember { mutableStateOf("") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Owner Control Room", color = TvText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Private settings stored only on this TV app.", color = TvMuted)
                }
                Button(onClick = onExit) { Text("Lock room") }
            }
        }
        item {
            TvPanel("YouTube connection", if (apiKey.isBlank()) "Not connected" else "API key saved locally") {
                OutlinedTextField(keyDraft, { keyDraft = it.trim() }, modifier = Modifier.fillMaxWidth(0.7f),
                    label = { Text("YouTube Data API v3 key") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation())
                Button(onClick = { onSaveApiKey(keyDraft) }) { Text(if (apiKey.isBlank()) "Connect YouTube" else "Save API key") }
                Text("Restrict the key to YouTube Data API v3 and this TV app's signing certificate. The key is stored in this app's private preferences.", color = TvMuted, fontSize = 12.sp)
            }
        }
        item {
            TvPanel("Blocked keywords", "Hide videos whose title, channel, or description matches these terms.") {
                keywords.forEach { word ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(word, color = TvText, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onRemove(word) }) { Text("Remove") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newWord, { newWord = it }, modifier = Modifier.weight(1f), label = { Text("New keyword") }, singleLine = true)
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = { onAdd(newWord); newWord = "" }) { Text("Add") }
                }
            }
        }
        item {
            TvPanel("Smart topic filters", "Related concepts are checked against video metadata.") {
                TvSwitch("Phone ecosystem (phones and tablets)", "phone" in smartTopics) { onSmartTopic("phone", it) }
                TvSwitch("AI and machine learning", "ai" in smartTopics) { onSmartTopic("ai", it) }
                TvSwitch("Politics", smartTopics.any { it.startsWith("politics:") }) { onSmartTopic("politics:" + politicsRegion, it) }
                if (smartTopics.any { it.startsWith("politics:") }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvNavButton("Philippines", politicsRegion == "PH") { onRegion("PH") }
                        TvNavButton("Global", politicsRegion == "GLOBAL") { onRegion("GLOBAL") }
                    }
                }
                Text("Metadata-only: titles, channel names, and descriptions. It does not inspect video or audio content.", color = TvMuted, fontSize = 12.sp)
            }
        }
        item {
            TvPanel("Metadata fields", "Choose which fields are checked.") {
                TvSwitch("Video titles", filterTitle, onTitle)
                TvSwitch("Channel names", filterChannel, onChannel)
                TvSwitch("Descriptions", filterDescription, onDescription)
                TvSwitch("Partial matching", partial, onPartial)
            }
        }
    }
}

@Composable
private fun TvPanel(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TvSurface).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = TvText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = TvMuted, fontSize = 12.sp)
        content()
    }
}

@Composable
private fun TvSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TvText, modifier = Modifier.weight(1f), fontSize = 15.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun TvVideoDetails(video: DemoVideo, apiKey: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val player = remember(video.videoId) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(
                DefaultHttpDataSource.Factory().setUserAgent(NewPipeStreamResolver.USER_AGENT).setAllowCrossProtocolRedirects(true)
            ))
            .build()
    }
    var playbackError by remember(video.videoId) { mutableStateOf("") }
    var loading by remember(video.videoId) { mutableStateOf(true) }
    var fullscreen by remember(video.videoId) { mutableStateOf(false) }
    var comments by remember(video.videoId) { mutableStateOf<List<VideoComment>>(emptyList()) }
    var commentsError by remember(video.videoId) { mutableStateOf("") }

    LaunchedEffect(video.videoId) {
        try {
            val stream = NewPipeStreamResolver.resolve(video.videoId)
            val subtitleTracks = stream.subtitles.map { subtitle ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.url))
                    .setMimeType(subtitle.mimeType)
                    .setLanguage(subtitle.languageTag)
                    .setLabel(subtitle.label)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
            }
            val item = MediaItem.Builder().setUri(stream.url).setSubtitleConfigurations(subtitleTracks).build()
            player.setMediaItem(item)
            player.prepare()
            player.playWhenReady = true
            loading = false
        } catch (e: Exception) {
            playbackError = e.message ?: "Unable to play this video."
            loading = false
        }
    }
    LaunchedEffect(video.videoId, apiKey) {
        if (apiKey.isBlank() || video.videoId.isBlank()) return@LaunchedEffect
        try { comments = YouTubeDataApi.loadComments(apiKey, video.videoId) }
        catch (e: Exception) { commentsError = e.message ?: "Comments unavailable." }
    }
    DisposableEffect(player) { onDispose { player.release() } }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(6.dp)); Text("Back") }
            Spacer(Modifier.width(18.dp))
            Text(video.title, color = TvText, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        if (fullscreen) {
            Box(Modifier.fillMaxWidth().weight(1f)) { PlayerSurface(player, loading, playbackError, Modifier.fillMaxSize()) }
        } else {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1.5f)) {
                    PlayerSurface(player, loading, playbackError, Modifier.fillMaxWidth().height(350.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { fullscreen = true }) { Text("Fullscreen") }
                        Spacer(Modifier.width(10.dp))
                        Text("Use the remote's playback controls for play, pause, and captions.", color = TvMuted, fontSize = 12.sp)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(video.title, color = TvText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(video.channel + " · " + video.views, color = TvMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Description", color = TvText, fontWeight = FontWeight.Bold)
                    Text(video.description, color = TvMuted, fontSize = 13.sp, maxLines = 8, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(14.dp))
                    Text("Comments", color = TvText, fontWeight = FontWeight.Bold)
                    when {
                        apiKey.isBlank() -> Text("Connect YouTube in Owner Control Room to load comments.", color = TvMuted, fontSize = 12.sp)
                        commentsError.isNotBlank() -> Text(commentsError, color = TvMuted, fontSize = 12.sp)
                        comments.isEmpty() -> Text("No public comments available.", color = TvMuted, fontSize = 12.sp)
                        else -> comments.take(5).forEach { Text(it.author + ": " + it.text, color = TvMuted, fontSize = 12.sp, maxLines = 3) }
                    }
                }
            }
        }
        if (fullscreen) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = { fullscreen = false }) { Text("Exit fullscreen") }
            }
        }
    }
}

@Composable
private fun PlayerSurface(player: ExoPlayer, loading: Boolean, error: String, modifier: Modifier) {
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize()
        )
        if (loading) CircularProgressIndicator(color = TvRed)
        if (error.isNotBlank()) Text(error, color = Color.White, modifier = Modifier.padding(24.dp))
    }
}
