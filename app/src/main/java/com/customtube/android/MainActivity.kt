package com.customtube.android

import android.content.Context
import android.net.Uri
import android.app.Activity
import android.view.View
import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.media3.ui.AspectRatioFrameLayout
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF101010)
private val CardBg = Color(0xFF202020)
private val Muted = Color(0xFFAAAAAA)
private val Accent = Color(0xFFFF4545)
private val Green = Color(0xFF53C78A)

data class DemoVideo(
    val id: String, val title: String, val channel: String, val description: String,
    val views: String, val age: String, val duration: String, val category: String, val color: Color,
    val videoId: String = "", val thumbnailUrl: String = ""
)

private val demoVideos = listOf(
    DemoVideo("1", "Build a Beautiful Android App with Kotlin", "Code Studio", "A practical introduction to modern Android development with Kotlin and Compose.", "128K views", "2 days ago", "18:42", "Technology", Color(0xFF315C83)),
    DemoVideo("2", "The Ultimate Budget Phone Buying Guide", "Tech Everyday", "Comparing the best budget phone options and what to look for before buying.", "84K views", "1 day ago", "12:08", "Technology", Color(0xFF795548)),
    DemoVideo("3", "I Built a Gaming PC from Scratch", "Pixel Workshop", "A complete desktop PC build, setup, and performance walkthrough.", "216K views", "1 week ago", "24:16", "Gaming", Color(0xFF5B4389)),
    DemoVideo("4", "Lo-fi Beats for a Productive Coding Session", "Quiet Frequency", "Relaxing instrumental music for studying, programming, and focus.", "1.2M views", "3 weeks ago", "1:02:14", "Music", Color(0xFF376B61)),
    DemoVideo("5", "Understanding Cybersecurity for Beginners", "Secure Bytes", "Learn the fundamentals of online security, networks, and safe computing.", "52K views", "5 days ago", "16:31", "Education", Color(0xFF3C6970)),
    DemoVideo("6", "A Day in the Life of a Game Developer", "Indie Dev Log", "Behind the scenes of building a small independent video game.", "42K views", "4 days ago", "09:55", "Gaming", Color(0xFF8B5A3C)),
    DemoVideo("7", "iPhone Camera Test: Night Photography", "Lens Lab", "A sample camera comparison covering low-light photos and video.", "305K views", "6 days ago", "14:20", "Technology", Color(0xFF674C55)),
    DemoVideo("8", "How the Internet Actually Works", "Learn With Alex", "A visual introduction to DNS, HTTP, servers, and the internet.", "93K views", "1 week ago", "21:07", "Education", Color(0xFF455A75))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("customtube_settings", Context.MODE_PRIVATE)
        setContent {
            var darkTheme by remember { mutableStateOf(prefs.getString("theme_mode", "dark") != "light") }
            CustomTubeTheme(darkTheme) {
                CustomTubeApp(
                    prefs.getStringSet("blocked_keywords", setOf("phone", "smartphone", "iphone"))?.toList()?.sorted()
                        ?: listOf("phone", "smartphone", "iphone"),
                    prefs.getBoolean("filter_title", true),
                    prefs.getBoolean("filter_channel", true),
                    prefs.getBoolean("filter_description", true),
                    prefs.getBoolean("partial_matching", false),
                    prefs.getStringSet("smart_blocked_topics", emptySet())?.toSet() ?: emptySet(),
                    prefs.getString("politics_region", "PH") ?: "PH",
                    prefs.getString("youtube_api_key", "").orEmpty(),
                    prefs,
                    darkTheme,
                    onThemeChange = { enabled ->
                        darkTheme = enabled
                        prefs.edit().putString("theme_mode", if (enabled) "dark" else "light").apply()
                    }
                ) { words, title, channel, description, partial, smartTopics, politicsRegion ->
                    prefs.edit()
                        .putStringSet("blocked_keywords", words.toSet())
                        .putBoolean("filter_title", title)
                        .putBoolean("filter_channel", channel)
                        .putBoolean("filter_description", description)
                        .putBoolean("partial_matching", partial)
                        .putStringSet("smart_blocked_topics", smartTopics)
                        .putString("politics_region", politicsRegion)
                        .apply()
                }
            }
        }
    }
}

private data class AppPalette(
    val background: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val border: Color
)

private val DarkPalette = AppPalette(
    Color(0xFF101010), Color(0xFF202020), TextPrimary, Color(0xFFAAAAAA), Color(0xFF444444)
)
private val LightPalette = AppPalette(
    Color(0xFFF5F5F5), TextPrimary, Color(0xFF171717), Color(0xFF666666), Color(0xFFCCCCCC)
)
private val LocalAppPalette = androidx.compose.runtime.staticCompositionLocalOf { DarkPalette }
private val Bg: Color @Composable get() = LocalAppPalette.current.background
private val CardBg: Color @Composable get() = LocalAppPalette.current.surface
private val TextPrimary: Color @Composable get() = LocalAppPalette.current.text
private val Muted: Color @Composable get() = LocalAppPalette.current.muted
private val BorderColor: Color @Composable get() = LocalAppPalette.current.border
private val Accent = Color(0xFFFF4545)
private val Green = Color(0xFF53C78A)

@Composable
private fun CustomTubeTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val scheme = if (darkTheme) {
        darkColorScheme(primary = Accent, secondary = Green, background = palette.background, surface = palette.surface,
            onPrimary = TextPrimary, onBackground = palette.text, onSurface = palette.text)
    } else {
        lightColorScheme(primary = Accent, secondary = Color(0xFF168653), background = palette.background, surface = palette.surface,
            onPrimary = TextPrimary, onBackground = palette.text, onSurface = palette.text)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
private fun CustomTubeApp(
    initialKeywords: List<String>,
    initialTitle: Boolean,
    initialChannel: Boolean,
    initialDescription: Boolean,
    initialPartial: Boolean,
    initialSmartTopics: Set<String>,
    initialPoliticsRegion: String,
    initialApiKey: String,
    ownerPrefs: android.content.SharedPreferences,
    initialDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onSave: (List<String>, Boolean, Boolean, Boolean, Boolean, Set<String>, String) -> Unit
) {
    val keywords = remember { mutableStateListOf<String>().apply { addAll(initialKeywords) } }
    var titleEnabled by remember { mutableStateOf(initialTitle) }
    var channelEnabled by remember { mutableStateOf(initialChannel) }
    var descriptionEnabled by remember { mutableStateOf(initialDescription) }
    var partial by remember { mutableStateOf(initialPartial) }
    var smartTopics by remember { mutableStateOf(initialSmartTopics) }
    var politicsRegion by remember { mutableStateOf(initialPoliticsRegion) }
    var tab by remember { mutableStateOf("Home") }
    var refreshCounter by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var apiKey by remember { mutableStateOf(initialApiKey) }
    var remoteVideos by remember { mutableStateOf<List<DemoVideo>>(emptyList()) }
    var apiLoading by remember { mutableStateOf(false) }
    var apiError by remember { mutableStateOf("") }
    var selectedVideo by remember { mutableStateOf<DemoVideo?>(null) }
    var showOwnerGate by remember { mutableStateOf(false) }
    var ownerPin by remember { mutableStateOf("") }
    var confirmOwnerPin by remember { mutableStateOf("") }
    var ownerError by remember { mutableStateOf("") }
    var ownerRoom by remember { mutableStateOf(false) }
    var termsTapCount by remember { mutableIntStateOf(0) }

    val rules = FilterRules(keywords.toList(), titleEnabled, channelEnabled, descriptionEnabled, partial, smartTopics, politicsRegion)
    LaunchedEffect(apiKey, tab, query, category, refreshCounter) {
        if (apiKey.isBlank() || tab !in listOf("Home", "Search")) {
            apiLoading = false
            if (apiKey.isBlank()) remoteVideos = emptyList()
            return@LaunchedEffect
        }
        if (tab == "Search" && query.isNotBlank()) delay(400)
        apiLoading = true
        apiError = ""
        try {
            remoteVideos = YouTubeDataApi.load(apiKey, if (tab == "Search") query.trim() else "", category)
        } catch (error: Exception) {
            apiError = error.message ?: "Unable to load YouTube videos."
            remoteVideos = emptyList()
        } finally {
            apiLoading = false
        }
    }
    val sourceVideos = if (apiKey.isBlank()) demoVideos else remoteVideos
    val queryBlocked = query.trim().split(Regex("\\s+")).filter { it.length >= 2 }.any { token ->
        rules.blockedKeywords.any { blocked ->
            val word = blocked.trim().lowercase()
            word.isNotBlank() && (word.startsWith(token.lowercase()) || token.lowercase().startsWith(word))
        }
    } || FilterEngine.isQueryBlocked(query, rules)
    // Cache derived feed data between unrelated Compose recompositions.
    val filtered = remember(sourceVideos, queryBlocked, rules, query, apiKey, category) {
        if (queryBlocked) emptyList() else sourceVideos.filter { video ->
            FilterEngine.evaluate(video, rules).allowed &&
                (query.isBlank() || (video.title + " " + video.channel + " " + video.description).contains(query, true)) &&
                (apiKey.isNotBlank() || category == "All" || video.category == category)
        }
    }
    val blockedCount = remember(sourceVideos, rules) {
        sourceVideos.count { !FilterEngine.evaluate(it, rules).allowed }
    }

    LaunchedEffect(keywords.toList(), titleEnabled, channelEnabled, descriptionEnabled, partial, smartTopics, politicsRegion) {
        onSave(keywords.toList(), titleEnabled, channelEnabled, descriptionEnabled, partial, smartTopics, politicsRegion)
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            if (selectedVideo == null) Column(Modifier.background(Bg)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Accent), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.PlayArrow, null, tint = TextPrimary)
                    }
                    Spacer(Modifier.width(9.dp))
                    Text("CustomTube", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("BETA", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        if (tab != "Home" && tab != "Search") tab = "Home"
                        selectedVideo = null
                        refreshCounter++
                    }) {
                        Icon(Icons.Default.Refresh, "Refresh videos", tint = TextPrimary)
                    }
                }
                if (tab == "Home" || tab == "Search") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it; tab = "Search" },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(55.dp),
                        placeholder = { Text("Search YouTube", color = Muted, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, "Clear search")
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BorderColor, unfocusedBorderColor = BorderColor,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = Accent
                        )
                    )
                    Row(Modifier.fillMaxWidth().padding(start = 10.dp, top = 7.dp, bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("All", "Technology", "Gaming", "Music", "Education").forEach { item ->
                            FilterChip(
                                selected = category == item,
                                onClick = { category = item },
                                label = { Text(item, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TextPrimary,
                                    selectedLabelColor = Bg,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (selectedVideo == null) NavigationBar(containerColor = Color(0xFF181818)) {
                val entries = listOf(
                    "Home" to Icons.Default.Home,
                    "Shorts" to Icons.Default.Bolt,
                    "Subscriptions" to Icons.Default.Subscriptions,
                    "You" to Icons.Default.AccountCircle
                )
                entries.forEach { (name, icon) ->
                    NavigationBarItem(
                        selected = tab == name || (name == "You" && tab == "Settings"),
                        onClick = { tab = name; selectedVideo = null },
                        icon = { Icon(icon, contentDescription = name) },
                        label = { Text(name, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TextPrimary, selectedTextColor = TextPrimary,
                            indicatorColor = Color(0xFF383838), unselectedIconColor = Muted, unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                ownerRoom -> OwnerControlRoom(
                    keywords, titleEnabled, channelEnabled, descriptionEnabled, partial, blockedCount, smartTopics, politicsRegion,
                    apiKey = apiKey,
                    onSaveApiKey = { apiKey = it; ownerPrefs.edit().putString("youtube_api_key", it).apply() },
                    onRemove = { keywords.remove(it) },
                    onAdd = { word ->
                        val clean = word.trim().lowercase()
                        if (clean.isNotEmpty() && clean.length <= 60 && clean !in keywords) keywords.add(clean)
                    },
                    onTitle = { titleEnabled = it },
                    onChannel = { channelEnabled = it },
                    onDescription = { descriptionEnabled = it },
                    onPartial = { partial = it },
                    onSmartTopic = { topic, enabled ->
                        smartTopics = if (enabled) smartTopics + topic else smartTopics - topic
                    },
                    onPoliticsRegion = { region ->
                        politicsRegion = region
                        if (smartTopics.any { it.startsWith("politics:") }) {
                            smartTopics = smartTopics.filterNot { it.startsWith("politics:") }.toSet() + "politics:$region"
                        }
                    },
                    onExit = { ownerRoom = false }
                )
                selectedVideo != null -> VideoDetails(selectedVideo!!, apiKey) { selectedVideo = null }
                tab == "Settings" || tab == "You" -> SettingsScreen(
                    darkTheme = initialDarkTheme,
                    onThemeChange = onThemeChange,
                    onOpenOwnerGate = {
                        termsTapCount++
                        if (termsTapCount >= 7) {
                            termsTapCount = 0
                            showOwnerGate = true
                            ownerPin = ""
                            confirmOwnerPin = ""
                            ownerError = ""
                        }
                    }
                )
                tab == "Shorts" -> ShortsScreen(filtered) { selectedVideo = it }
                tab == "Subscriptions" -> VideoFeed(
                    "Subscriptions", "Subscriptions require Google sign-in and are not enabled yet.",
                    emptyList(), blockedCount
                ) { selectedVideo = it }
                else -> VideoFeed(
                    if (tab == "Search") "Search results" else "Recommended",
                    when {
                        apiKey.isBlank() -> "Demo feed · connect YouTube in your Owner Control Room for live videos."
                        apiLoading -> "Loading live YouTube videos…"
                        apiError.isNotBlank() -> apiError
                        else -> "Live YouTube results · ${filtered.size} videos passed your restrictions"
                    },
                    filtered, blockedCount
                ) { selectedVideo = it }
            }
        }
    }


    if (showOwnerGate) {
        val pinExists = OwnerPinStore.hasPin(ownerPrefs)
        AlertDialog(
            onDismissRequest = { showOwnerGate = false; ownerPin = ""; confirmOwnerPin = "" },
            title = { Text(if (pinExists) "Owner access" else "Create owner PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (pinExists) "Enter your private PIN to open the control room." else "Create a PIN (4–12 digits). You will need it to access the owner control room.", color = Muted, fontSize = 13.sp)
                    OutlinedTextField(
                        value = ownerPin,
                        onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) ownerPin = it },
                        label = { Text(if (pinExists) "Owner PIN" else "Create PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (!pinExists) {
                        OutlinedTextField(
                            value = confirmOwnerPin,
                            onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) confirmOwnerPin = it },
                            label = { Text("Confirm PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                    }
                    if (ownerError.isNotBlank()) Text(ownerError, color = Accent, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pinExists) {
                        if (OwnerPinStore.verify(ownerPrefs, ownerPin)) {
                            showOwnerGate = false
                            ownerRoom = true
                            ownerPin = ""
                            ownerError = ""
                        } else ownerError = "Incorrect PIN. Try again."
                    } else if (ownerPin.length !in 4..12) {
                        ownerError = "Use a PIN between 4 and 12 digits."
                    } else if (ownerPin != confirmOwnerPin) {
                        ownerError = "The PINs do not match."
                    } else {
                        OwnerPinStore.create(ownerPrefs, ownerPin)
                        showOwnerGate = false
                        ownerRoom = true
                        ownerPin = ""
                        confirmOwnerPin = ""
                        ownerError = ""
                    }
                }) { Text(if (pinExists) "Unlock" else "Create PIN") }
            },
            dismissButton = { TextButton(onClick = { showOwnerGate = false }) { Text("Cancel") } },
            containerColor = CardBg
        )
    }

}

@Composable
private fun VideoFeed(
    title: String, subtitle: String, videos: List<DemoVideo>, blockedCount: Int, onClick: (DemoVideo) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(15.dp)) {
                Text(title, color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, fontSize = 12.sp)

            }
        }
        if (videos.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(35.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FilterAltOff, null, tint = Muted, modifier = Modifier.size(42.dp))
                    Text("No videos passed your filters", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Try changing your search or restriction rules.", color = Muted, fontSize = 12.sp)
                }
            }
        }
        items(videos, key = { it.id }) { video -> VideoCard(video) { onClick(video) } }
    }
}

@Composable
private fun VideoCard(video: DemoVideo, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(bottom = 17.dp)) {
        Box(Modifier.fillMaxWidth().height(204.dp).background(Brush.linearGradient(listOf(video.color, video.color.copy(alpha = 0.55f))))) {
            if (video.thumbnailUrl.isNotBlank()) {
                AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.align(Alignment.Center).size(58.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, null, tint = TextPrimary, modifier = Modifier.size(42.dp))
            }
            Text(video.category.uppercase(), Modifier.align(Alignment.TopStart).padding(12.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.5f)).padding(7.dp), color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(video.duration, Modifier.align(Alignment.BottomEnd).padding(9.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.8f)).padding(6.dp), color = TextPrimary, fontSize = 11.sp)
            if (video.thumbnailUrl.isBlank()) Text("DEMO THUMBNAIL", Modifier.align(Alignment.Center).padding(top = 78.dp), color = TextPrimary.copy(alpha = 0.65f), fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(video.color), contentAlignment = Alignment.Center) {
                Text(video.channel.take(1), color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(video.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(video.channel + " · " + video.views + " · " + video.age, color = Muted, fontSize = 11.sp, maxLines = 1)
            }
            Icon(Icons.Default.MoreVert, null, tint = Muted)
        }
    }
}

@Composable
private fun VideoDetails(video: DemoVideo, apiKey: String, onBack: () -> Unit) {
    var comments by remember(video.videoId) { mutableStateOf<List<VideoComment>>(emptyList()) }
    var commentsLoading by remember(video.videoId) { mutableStateOf(false) }
    var commentsError by remember(video.videoId) { mutableStateOf("") }
    var playbackLoading by remember(video.videoId) { mutableStateOf(video.videoId.isNotBlank()) }
    var playbackError by remember(video.videoId) { mutableStateOf("") }
    var playbackQuality by remember(video.videoId) { mutableStateOf("") }
    var subtitleLabels by remember(video.videoId) { mutableStateOf<List<String>>(emptyList()) }
    var isFullscreen by remember(video.videoId) { mutableStateOf(false) }

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val player = remember(video.videoId) {
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(NewPipeStreamResolver.USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(mapOf("Referer" to "https://www.youtube.com/"))
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) playbackLoading = false
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackLoading = false
                playbackError = error.localizedMessage?.take(240)
                    ?: "The video stream could not be played."
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(video.videoId, player) {
        if (video.videoId.isBlank()) {
            playbackLoading = false
            return@LaunchedEffect
        }
        playbackLoading = true
        playbackError = ""
        try {
            val stream = NewPipeStreamResolver.resolve(video.videoId)
            val mediaItemBuilder = MediaItem.Builder().setUri(stream.url)
            stream.mimeType?.let { mediaItemBuilder.setMimeType(it) }
            val subtitleConfigurations = stream.subtitles.map { subtitle ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.url))
                    .setMimeType(subtitle.mimeType)
                    .setLanguage(subtitle.languageTag)
                    .setLabel(subtitle.label)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
            }
            mediaItemBuilder.setSubtitleConfigurations(subtitleConfigurations)
            subtitleLabels = stream.subtitles.map { it.label }
            player.setMediaItem(mediaItemBuilder.build())
            player.prepare()
            player.playWhenReady = true
            playbackQuality = stream.qualityLabel
        } catch (error: Exception) {
            playbackLoading = false
            playbackError = error.message?.take(240)
                ?: "Unable to resolve a playable stream for this video."
        }
    }

    LaunchedEffect(video.videoId, apiKey) {
        if (apiKey.isBlank() || video.videoId.isBlank()) return@LaunchedEffect
        commentsLoading = true
        commentsError = ""
        try {
            comments = YouTubeDataApi.loadComments(apiKey, video.videoId)
        } catch (error: Exception) {
            commentsError = error.message ?: "Comments are unavailable."
        } finally {
            commentsLoading = false
        }
    }

    DisposableEffect(isFullscreen) {
        val activity = context as? Activity
        val decor = activity?.window?.decorView
        val previousUi = decor?.systemUiVisibility ?: 0
        if (isFullscreen) {
            decor?.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
        } else {
            decor?.systemUiVisibility = previousUi and
                View.SYSTEM_UI_FLAG_FULLSCREEN.inv() and
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION.inv() and
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY.inv()
        }
        onDispose { decor?.systemUiVisibility = previousUi }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (!isFullscreen) Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
            }
            Text("Now playing", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (playbackQuality.isNotBlank()) {
                Text(playbackQuality, color = Muted, fontSize = 11.sp)
            }
        }

        if (video.videoId.isNotBlank()) {
            val exoPlayer = player
            Box(
                Modifier.fillMaxWidth()
                    .then(if (isFullscreen) Modifier.height(configuration.screenHeightDp.dp) else Modifier.aspectRatio(16f / 9f))
                    .background(Color.Black)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            this.player = exoPlayer
                            useController = true
                            controllerShowTimeoutMs = 3500
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            keepScreenOn = true
                        }
                    },
                    update = { playerView ->
                        if (playerView.player !== exoPlayer) playerView.player = exoPlayer
                    }
                )
                if (playbackLoading) {
                    LinearProgressIndicator(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        color = Accent,
                        trackColor = BorderColor
                    )
                }
                IconButton(
                    onClick = { isFullscreen = !isFullscreen },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .background(Color(0x99000000), CircleShape)
                ) {
                    Icon(
                        if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen",
                        tint = TextPrimary
                    )
                }
                if (playbackError.isNotBlank()) {
                    Surface(
                        Modifier.align(Alignment.Center).padding(22.dp),
                        color = Color(0xEE202020),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Unable to play this video", color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(playbackError, color = Color(0xFFFFC4C4), fontSize = 12.sp)
                            Text(
                                "Some videos may be unavailable to the extractor because of age, region, sign-in, or YouTube stream changes.",
                                color = Muted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                Modifier.fillMaxWidth().height(225.dp).background(video.color),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PlayCircle, null, tint = TextPrimary, modifier = Modifier.size(64.dp))
                    Text("DEMO VIDEO", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Connect YouTube to play live videos.", color = TextPrimary.copy(alpha = 0.75f), fontSize = 11.sp)
                }
            }
        }

        if (!isFullscreen) Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(video.title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(video.channel + " · " + video.views + " · " + video.age, color = Muted, fontSize = 12.sp)
            if (subtitleLabels.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Subtitles available: " + subtitleLabels.distinct().joinToString(", "), color = Muted, fontSize = 11.sp)
                Text("Choose captions from the player controls.", color = Muted, fontSize = 10.sp)
            } else if (video.videoId.isNotBlank() && !playbackLoading && playbackError.isBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("No subtitle tracks were provided for this video.", color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = CardBg) {
                    Text(video.channel.take(1).uppercase(), Modifier.padding(12.dp), color = TextPrimary, fontWeight = FontWeight.Bold)
                }
                Text(video.channel, color = TextPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("Sign-in required", color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(CardBg).padding(12.dp)
            ) {
                Text(video.views + " · " + video.age, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text("Description", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    video.description.ifBlank { "No description provided by this creator." },
                    color = Color(0xFFE0E0E0),
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(20.dp))
            Text("Comments", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            when {
                apiKey.isBlank() -> Text("Connect your YouTube API key to load public comments.", color = Muted, fontSize = 12.sp)
                commentsLoading -> Text("Loading comments…", color = Muted, fontSize = 12.sp)
                commentsError.isNotBlank() -> Text(commentsError, color = Muted, fontSize = 12.sp)
                comments.isEmpty() -> Text("No public comments available for this video.", color = Muted, fontSize = 12.sp)
                else -> comments.forEach { comment ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF454545)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(comment.author.take(1).uppercase(), color = TextPrimary, fontSize = 12.sp)
                            }
                            Spacer(Modifier.width(9.dp))
                            Text(comment.author, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(comment.publishedAt, color = Muted, fontSize = 10.sp)
                        }
                        Text(comment.text, Modifier.padding(start = 39.dp, top = 5.dp), color = Color(0xFFE0E0E0), fontSize = 13.sp)
                        Text("♥ ${comment.likes}", Modifier.padding(start = 39.dp, top = 5.dp), color = Muted, fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
@Composable
private fun ShortsScreen(videos: List<DemoVideo>, onClick: (DemoVideo) -> Unit) {
    if (videos.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No demo Shorts passed your filters.", color = Muted) }
    } else {
        LazyColumn {
            items(videos.take(5), key = { it.id }) { video ->
                Box(
                    Modifier.fillMaxWidth().height(520.dp).padding(horizontal = 12.dp, vertical = 7.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(video.color, Bg, video.color.copy(alpha = 0.65f))))
                        .clickable { onClick(video) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Default.PlayCircle, null, tint = TextPrimary, modifier = Modifier.size(60.dp))
                        Spacer(Modifier.height(18.dp))
                        Text(video.title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("@" + video.channel.replace(" ", ""), color = TextPrimary.copy(alpha = 0.75f), fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("DEMO SHORT · Tap to preview", color = TextPrimary.copy(alpha = 0.7f), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(darkTheme: Boolean, onThemeChange: (Boolean) -> Unit, onOpenOwnerGate: () -> Unit) {
    var infoDialog by remember { mutableStateOf("") }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("You", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Your account and app preferences", color = Muted, fontSize = 13.sp)
        }
        item {
            SettingsCard("General", "Customize your CustomTube experience.") {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (darkTheme) Icons.Default.DarkMode else Icons.Default.LightMode, null, tint = TextPrimary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Appearance", color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text(if (darkTheme) "Dark theme" else "Light theme", color = Muted, fontSize = 11.sp)
                    }
                    Switch(checked = darkTheme, onCheckedChange = onThemeChange)
                }
                Text("Theme preference is saved on this device.", color = Muted, fontSize = 11.sp)
            }
        }
        item {
            SettingsCard("About", "CustomTube · Version 0.10.1") {
                Text("A familiar video browsing experience with your own preferences.", color = Muted, fontSize = 12.sp)
                TextButton(onClick = { infoDialog = "About" }) { Text("Learn more", color = Accent) }
            }
        }
        item {
            SettingsCard("Terms & policies", "Legal information and privacy.") {
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Description, null, tint = Muted)
                    Spacer(Modifier.width(12.dp))
                    Text("Terms of Service", Modifier.clickable { infoDialog = "Terms of Service" }, color = TextPrimary, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null, tint = Muted)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PrivacyTip, null, tint = Muted)
                    Spacer(Modifier.width(12.dp))
                    Text("Privacy Policy", Modifier.clickable { infoDialog = "Privacy Policy" }, color = TextPrimary, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null, tint = Muted)
                }
                Text("CustomTube  ·  0.9.2", Modifier.fillMaxWidth().clickable { onOpenOwnerGate() }.padding(top = 12.dp, bottom = 3.dp), color = Color(0xFF666666), fontSize = 10.sp)
            }
        }
    }
    if (infoDialog.isNotBlank()) {
        val message = when (infoDialog) {
            "Notifications" -> "Push notifications are not implemented yet, so this section explains the current limitation."
            "Privacy Policy" -> "Your API key is stored locally on this device. Video metadata is requested directly from YouTube Data API v3. CustomTube does not operate an account or upload your viewing data to its own server."
            "Terms of Service" -> "CustomTube is an independent third-party client. YouTube content and playback remain subject to YouTube terms and policies."
            else -> "CustomTube is an independent video browsing app that uses YouTube Data API v3 for public video metadata. It is not affiliated with or endorsed by Google or YouTube."
        }
        AlertDialog(onDismissRequest = { infoDialog = "" }, title = { Text(infoDialog) }, text = { Text(message, color = Muted) }, confirmButton = { TextButton(onClick = { infoDialog = "" }) { Text("OK") } }, containerColor = CardBg)
    }
}

@Composable
private fun OwnerControlRoom(
    keywords: List<String>, titleEnabled: Boolean, channelEnabled: Boolean, descriptionEnabled: Boolean,
    partial: Boolean, blockedCount: Int, smartTopics: Set<String>, politicsRegion: String,
    apiKey: String, onSaveApiKey: (String) -> Unit,
    onRemove: (String) -> Unit, onAdd: (String) -> Unit,
    onTitle: (Boolean) -> Unit, onChannel: (Boolean) -> Unit, onDescription: (Boolean) -> Unit,
    onPartial: (Boolean) -> Unit, onSmartTopic: (String, Boolean) -> Unit,
    onPoliticsRegion: (String) -> Unit, onExit: () -> Unit
) {
    var newWord by remember { mutableStateOf("") }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Owner control room", color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("Private content restriction settings", color = Muted, fontSize = 12.sp)
                }
                IconButton(onClick = onExit) { Icon(Icons.Default.Lock, "Lock control room", tint = TextPrimary) }
            }
        }
        item {
            var keyDraft by remember(apiKey) { mutableStateOf(apiKey) }
            SettingsCard("YouTube connection", if (apiKey.isBlank()) "Not connected · API key stays local to this app." else "YouTube Data API key is saved on this device.") {
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it.trim() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("YouTube Data API key") },
                    placeholder = { Text("Paste API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                Button(onClick = { onSaveApiKey(keyDraft) }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                    Text(if (apiKey.isBlank()) "Connect YouTube" else "Save API key")
                }
                Text("Enable YouTube Data API v3 in Google Cloud Console. Restrict this key to YouTube Data API v3 and the app signing certificate. The key is stored locally; it is not uploaded to a CustomTube server.", color = Muted, fontSize = 11.sp)
            }
        }
        item {
            SettingsCard("Protection status", "$blockedCount sample videos currently hidden") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, null, tint = Green, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Owner restrictions are active on this device.", color = Color(0xFFBDE8D0), fontSize = 12.sp)
                }
            }
        }
        item {
            SettingsCard("Blocked keywords and phrases", "Matching terms are checked against selected metadata fields.") {
                keywords.forEach { word ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Color(0xFF452626), shape = RoundedCornerShape(20.dp)) {
                            Text(word, Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Color(0xFFFFB7B7), fontSize = 13.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { onRemove(word) }) { Icon(Icons.Default.DeleteOutline, "Remove " + word, tint = Muted) }
                    }
                }
                OutlinedTextField(value = newWord, onValueChange = { newWord = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Add a word or phrase") }, singleLine = true)
                Button(onClick = { onAdd(newWord); newWord = "" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add restriction")
                }
            }
        }
        item {
            SettingsCard("Smart topic filters", "Block connected topics and related concepts, not only exact words.") {
                SettingSwitch("Phone ecosystem (phones, smartphones, tablets, iPads)", "phone" in smartTopics) { onSmartTopic("phone", it) }
                SettingSwitch("AI & machine learning (generative AI, chatbots, LLMs, neural networks)", "ai" in smartTopics) { onSmartTopic("ai", it) }
                SettingSwitch("Politics", smartTopics.any { it.startsWith("politics:") }) { enabled ->
                    onSmartTopic("politics:$politicsRegion", enabled)
                }
                if (smartTopics.any { it.startsWith("politics:") }) {
                    Text("Politics region", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = politicsRegion == "PH", onClick = { onPoliticsRegion("PH") }, label = { Text("Philippines") })
                        FilterChip(selected = politicsRegion == "GLOBAL", onClick = { onPoliticsRegion("GLOBAL") }, label = { Text("Global") })
                    }
                }
                Text("Topic matching checks video titles, channel names and descriptions. It does not inspect video frames or audio.", color = Muted, fontSize = 11.sp)
            }
        }
        item {
            SettingsCard("Metadata filters", "Choose where restrictions are applied.") {
                SettingSwitch("Video titles", titleEnabled, onTitle)
                SettingSwitch("Channel names", channelEnabled, onChannel)
                SettingSwitch("Descriptions", descriptionEnabled, onDescription)
            }
        }
        item {
            SettingsCard("Matching behavior", "Whole-word matching avoids accidental partial matches.") {
                SettingSwitch("Partial matching", partial, onPartial)
            }
        }
        item {
            SettingsCard("Owner access", "This room is protected by your local owner PIN.") {
                Text("The PIN gate deters casual access. It is not a substitute for Android device security or protection against a rooted device.", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(CardBg).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Text(subtitle, color = Muted, fontSize = 11.sp)
        content()
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
