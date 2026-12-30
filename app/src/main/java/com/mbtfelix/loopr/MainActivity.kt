/*
 * Loopr - Offline Vertical Gallery
 * Copyright (C) 2026 Mohammad Bayzed (github.com/mbtfelix)
 * Licensed under GNU GPLv3 (Dual-license available). See LICENSE for details.
 */
package com.mbtfelix.loopr

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppTab {
    FEED, REELS, SAVED, SETTINGS
}

private enum class ColorProfile(
    val displayName: String,
    val primary: Color,
    val accent: Color,
    val surface: Color,
    val gradientColors: List<Color> = emptyList()
) {
    MONOCHROME(
        displayName = "Monochrome",
        primary = Color(0xFFDDDDDD),
        accent = Color.Gray,
        surface = Color(0xFF121212)
    ),
    SUNSET(
        displayName = "Sunset",
        primary = Color(0xFFFF6941),
        accent = Color(0xFFFF7B00),
        surface = Color(0xFF16101E),
        gradientColors = listOf(Color(0xFFFF3366), Color(0xFFFF7B00), Color(0xFF7B2CBF))
    ),
    CYBERPUNK(
        displayName = "Cyberpunk",
        primary = Color(0xFFC74EE5),
        accent = Color(0xFFFF007F),
        surface = Color(0xFF0D0814)
    ),
    FOREST(
        displayName = "Forest",
        primary = Color(0xFF82AD59),
        accent = Color(0xFF2F4F3A),
        surface = Color(0xFF0F1711)
    ),
    OCEANIC(
        displayName = "Oceanic",
        primary = Color(0xFF00A9D6),
        accent = Color(0xFF0077B6),
        surface = Color(0xFF0A1128)
    )
}

private const val PREFS_NAME = "loopr_prefs"
private const val KEY_SAVED_ITEMS = "saved_items"
private const val KEY_SHOW_SHORT_VIDEOS = "show_short_videos"
private const val KEY_SHOW_MOVIE_HIGHLIGHTS = "show_movie_highlights"
private const val KEY_SHOW_PHOTO_REELS = "show_photo_reels"
private const val KEY_ENABLE_REEL_MUSIC = "enable_reel_music"
private const val KEY_COLOR_PROFILE = "color_profile"
private const val KEY_AMOLED_MODE = "amoled_mode"
private const val KEY_EXCLUDE_SCREENSHOTS = "exclude_screenshots"
private const val KEY_MUSIC_VIBE = "music_vibe"
private const val KEY_ALLOWED_AUDIO_FORMATS = "allowed_audio_formats"
private val LOVE_RED = Color(0xFFFF2D55)

private fun feedItemKey(item: FeedItem): String = when (item) {
    is FeedItem.VideoClip -> "vid_${item.uri}"
    is FeedItem.MovieHighlight -> "hl_${item.uri}_${item.startTimeMs}"
    is FeedItem.PhotoReel -> "reel_${item.uris.firstOrNull()}"
}

private fun shareFeedItem(context: Context, item: FeedItem) {
    val (uri, mimeType) = when (item) {
        is FeedItem.VideoClip -> item.uri to "video/*"
        is FeedItem.MovieHighlight -> item.uri to "video/*"
        is FeedItem.PhotoReel -> (item.uris.firstOrNull() ?: return) to "image/*"
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share via"))
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.black)
        setContent {
            LooprApp()
        }
    }
}

@Composable
private fun LooprApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    var hasPermission by remember {
        mutableStateOf(
            requiredPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermission = results.values.all { it }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val mainPagerState = rememberPagerState(pageCount = { AppTab.entries.size })
    var allFeedItems by remember { mutableStateOf<List<FeedItem>>(emptyList()) }
    var feedList by remember { mutableStateOf<List<FeedItem>>(emptyList()) }
    var reelsList by remember { mutableStateOf<List<FeedItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var autoScrollEnabled by remember { mutableStateOf(false) }

    // Shared state & persisted preferences
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var savedItems by remember {
        mutableStateOf(prefs.getStringSet(KEY_SAVED_ITEMS, emptySet())?.toSet() ?: emptySet())
    }
    var showShortVideos by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_SHORT_VIDEOS, true))
    }
    var showMovieHighlights by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_MOVIE_HIGHLIGHTS, true))
    }
    var showPhotoReels by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_PHOTO_REELS, true))
    }
    var enableReelMusic by remember {
        mutableStateOf(prefs.getBoolean(KEY_ENABLE_REEL_MUSIC, true))
    }
    var selectedProfile by remember {
        val savedName = prefs.getString(KEY_COLOR_PROFILE, ColorProfile.MONOCHROME.name)
        val initial = ColorProfile.entries.find { it.name == savedName } ?: ColorProfile.MONOCHROME
        mutableStateOf(initial)
    }
    var amoledMode by remember {
        mutableStateOf(prefs.getBoolean(KEY_AMOLED_MODE, false))
    }
    var excludeScreenshots by remember {
        mutableStateOf(prefs.getBoolean(KEY_EXCLUDE_SCREENSHOTS, true))
    }
    var musicVibe by remember {
        val savedVibe = prefs.getString(KEY_MUSIC_VIBE, MusicVibe.CALM_ONLY.name)
        val initial = MusicVibe.entries.find { it.name == savedVibe } ?: MusicVibe.CALM_ONLY
        mutableStateOf(initial)
    }
    var allowedAudioFormats by remember {
        mutableStateOf(
            prefs.getStringSet(KEY_ALLOWED_AUDIO_FORMATS, setOf("mp3"))?.toSet() ?: setOf("mp3")
        )
    }
    var fullScreenItem by remember { mutableStateOf<FeedItem?>(null) }

    val appBackground = if (amoledMode) Color.Black else selectedProfile.surface

    LaunchedEffect(hasPermission, excludeScreenshots, musicVibe, allowedAudioFormats) {
        if (hasPermission) {
            isLoading = true
            val loaded = MediaRepository.loadFeedItems(
                context = context,
                excludeScreenshots = excludeScreenshots,
                musicVibe = musicVibe,
                allowedFormats = allowedAudioFormats
            )
            allFeedItems = loaded
            feedList = loaded.shuffled(kotlin.random.Random(System.nanoTime()))
            val videos = loaded.filter { it is FeedItem.VideoClip || it is FeedItem.MovieHighlight }
            val photos = loaded.filterIsInstance<FeedItem.PhotoReel>().shuffled(kotlin.random.Random(System.nanoTime() + 1L))
            val maxPhotos = if (videos.isNotEmpty()) (videos.size / 3).coerceAtLeast(1) else photos.size
            reelsList = (videos + photos.take(maxPhotos)).shuffled(kotlin.random.Random(System.nanoTime() + 2L))
            isLoading = false
        }
    }

    // Scan uncached MP3s in the background only after the feed is already visible.
    LaunchedEffect(allFeedItems.isNotEmpty(), allowedAudioFormats) {
        if (allFeedItems.isNotEmpty() && allowedAudioFormats.isNotEmpty()) {
            val allTracks = MediaRepository.queryAllMp3Tracks(context, allowedAudioFormats)
            AudioMoodClassifier.scanUncachedTracksInBackground(context, allTracks)
        }
    }

    val filteredFeedItems = remember(
        feedList,
        showShortVideos,
        showMovieHighlights,
        showPhotoReels
    ) {
        feedList.filter { item ->
            when (item) {
                is FeedItem.VideoClip -> showShortVideos
                is FeedItem.MovieHighlight -> showMovieHighlights
                is FeedItem.PhotoReel -> showPhotoReels
            }
        }
    }

    val filteredReelsItems = remember(
        reelsList,
        showShortVideos,
        showMovieHighlights,
        showPhotoReels
    ) {
        reelsList.filter { item ->
            when (item) {
                is FeedItem.VideoClip -> showShortVideos
                is FeedItem.MovieHighlight -> showMovieHighlights
                is FeedItem.PhotoReel -> showPhotoReels
            }
        }
    }

    val toggleFavorite: (FeedItem) -> Unit = { item ->
        val key = feedItemKey(item)
        favorites = if (favorites.contains(key)) favorites - key else favorites + key
    }

    val toggleSave: (FeedItem) -> Unit = { item ->
        val key = feedItemKey(item)
        val updated = if (savedItems.contains(key)) savedItems - key else savedItems + key
        savedItems = updated
        prefs.edit().putStringSet(KEY_SAVED_ITEMS, updated).apply()
    }

    var lastFullScreenItem by remember { mutableStateOf<FeedItem?>(null) }
    LaunchedEffect(fullScreenItem) {
        if (fullScreenItem != null) {
            lastFullScreenItem = fullScreenItem
        }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = selectedProfile.primary,
        animationSpec = tween(durationMillis = 300),
        label = "theme_primary"
    )
    val animatedBackground by animateColorAsState(
        targetValue = appBackground,
        animationSpec = tween(durationMillis = 300),
        label = "theme_background"
    )

    val colorScheme = remember(animatedPrimary, animatedBackground) {
        darkColorScheme(
            primary = animatedPrimary,
            onPrimary = Color.Black,
            background = animatedBackground,
            onBackground = Color.White,
            surface = animatedBackground,
            onSurface = Color.White
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(animatedBackground),
            contentAlignment = Alignment.Center
        ) {
        when {
            !hasPermission -> {
                Button(onClick = { permissionLauncher.launch(requiredPermissions) }) {
                    Text("Grant Media Permission")
                }
            }
            isLoading -> {
                CircularProgressIndicator(color = selectedProfile.primary)
            }
            allFeedItems.isEmpty() -> {
                Text("No media found on device", color = Color.White)
            }
            else -> {
                HorizontalPager(
                    state = mainPagerState,
                    userScrollEnabled = true,
                    flingBehavior = PagerDefaults.flingBehavior(state = mainPagerState),
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                ) { tabIndex ->
                    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                        when (AppTab.entries[tabIndex]) {
                            AppTab.FEED -> FeedTabScreen(
                                items = filteredFeedItems,
                                favorites = favorites,
                                savedItems = savedItems,
                                isMuted = isMuted,
                                isTabActive = mainPagerState.currentPage == AppTab.FEED.ordinal,
                                enableReelMusic = enableReelMusic,
                                profile = selectedProfile,
                                onLike = { item -> favorites = favorites + feedItemKey(item) },
                                onToggleFavorite = toggleFavorite,
                                onShare = { shareFeedItem(context, it) },
                                onToggleSave = toggleSave
                            )
                        AppTab.REELS -> ReelsTabScreen(
                            items = filteredReelsItems,
                            favorites = favorites,
                            savedItems = savedItems,
                            isMuted = isMuted,
                            isTabActive = mainPagerState.currentPage == AppTab.REELS.ordinal,
                            autoScrollEnabled = autoScrollEnabled,
                            enableReelMusic = enableReelMusic,
                            profile = selectedProfile,
                            amoledMode = amoledMode,
                            onToggleMute = { isMuted = !isMuted },
                            onToggleAutoScroll = { autoScrollEnabled = it },
                            onToggleFavorite = toggleFavorite,
                            onLike = { item -> favorites = favorites + feedItemKey(item) },
                            onShare = { shareFeedItem(context, it) },
                            onToggleSave = toggleSave,
                            onShuffle = { reelsList = reelsList.shuffled() },
                            onHighlightRefined = { uri, peakStart ->
                                reelsList = reelsList.map { item ->
                                    if (item is FeedItem.MovieHighlight && item.uri == uri) {
                                        item.copy(startTimeMs = peakStart)
                                    } else {
                                        item
                                    }
                                }
                            }
                        )
                        AppTab.SAVED -> SavedTabScreen(
                            allItems = allFeedItems,
                            savedKeys = savedItems,
                            likedKeys = favorites,
                            profile = selectedProfile,
                            onItemClick = { fullScreenItem = it },
                            onBrowseReels = {
                                coroutineScope.launch {
                                    mainPagerState.animateScrollToPage(AppTab.REELS.ordinal)
                                }
                            }
                        )
                        AppTab.SETTINGS -> SettingsTabScreen(
                            selectedProfile = selectedProfile,
                            amoledMode = amoledMode,
                            showShortVideos = showShortVideos,
                            showMovieHighlights = showMovieHighlights,
                            showPhotoReels = showPhotoReels,
                            enableReelMusic = enableReelMusic,
                            excludeScreenshots = excludeScreenshots,
                            musicVibe = musicVibe,
                            allowedAudioFormats = allowedAudioFormats,
                            onSelectProfile = { profile ->
                                selectedProfile = profile
                                prefs.edit().putString(KEY_COLOR_PROFILE, profile.name).apply()
                            },
                            onToggleAmoledMode = { enabled ->
                                amoledMode = enabled
                                prefs.edit().putBoolean(KEY_AMOLED_MODE, enabled).apply()
                            },
                            onToggleShortVideos = {
                                showShortVideos = it
                                prefs.edit().putBoolean(KEY_SHOW_SHORT_VIDEOS, it).apply()
                            },
                            onToggleMovieHighlights = {
                                showMovieHighlights = it
                                prefs.edit().putBoolean(KEY_SHOW_MOVIE_HIGHLIGHTS, it).apply()
                            },
                            onTogglePhotoReels = {
                                showPhotoReels = it
                                prefs.edit().putBoolean(KEY_SHOW_PHOTO_REELS, it).apply()
                            },
                            onToggleReelMusic = {
                                enableReelMusic = it
                                prefs.edit().putBoolean(KEY_ENABLE_REEL_MUSIC, it).apply()
                            },
                            onToggleExcludeScreenshots = {
                                excludeScreenshots = it
                                prefs.edit().putBoolean(KEY_EXCLUDE_SCREENSHOTS, it).apply()
                            },
                            onSelectMusicVibe = { vibe ->
                                musicVibe = vibe
                                prefs.edit().putString(KEY_MUSIC_VIBE, vibe.name).apply()
                            },
                            onToggleAudioFormat = { format ->
                                val updated = if (allowedAudioFormats.contains(format)) {
                                    allowedAudioFormats - format
                                } else {
                                    allowedAudioFormats + format
                                }
                                allowedAudioFormats = updated
                                prefs.edit().putStringSet(KEY_ALLOWED_AUDIO_FORMATS, updated).apply()
                            }
                        )
                    }
                    }
                }

                FloatingBottomPillBar(
                    currentTab = AppTab.entries[mainPagerState.currentPage],
                    profile = selectedProfile,
                    amoledMode = amoledMode,
                    onSelectTab = { tab ->
                        coroutineScope.launch { mainPagerState.animateScrollToPage(tab.ordinal) }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                )

                AnimatedVisibility(
                    visible = fullScreenItem != null,
                    enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
                ) {
                    val overlayItem = fullScreenItem ?: lastFullScreenItem
                    overlayItem?.let { item ->
                        FullScreenItemOverlay(
                            item = item,
                            isMuted = isMuted,
                            onClose = { fullScreenItem = null }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun FloatingBottomPillBar(
    currentTab: AppTab,
    profile: ColorProfile,
    amoledMode: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        AppTab.FEED,
        AppTab.REELS,
        AppTab.SAVED,
        AppTab.SETTINGS
    )

    val containerColor = if (amoledMode) Color.Black else profile.surface.copy(alpha = 0.92f)
    val baseModifier = modifier
        .height(62.dp)
        .clip(RoundedCornerShape(36.dp))
        .background(containerColor)
    val styledModifier = if (amoledMode) {
        baseModifier.border(1.dp, Color(0xFF2A2A2A), RoundedCornerShape(36.dp))
    } else {
        baseModifier
    }

    Row(
        modifier = styledModifier
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (tab in tabs) {
            val isSelected = currentTab == tab
            val label = when (tab) {
                AppTab.FEED -> "Home"
                AppTab.REELS -> "Reels"
                AppTab.SAVED -> "Saved"
                AppTab.SETTINGS -> "Settings"
            }
            val outlinedIcon = when (tab) {
                AppTab.FEED -> Icons.Outlined.Home
                AppTab.REELS -> Icons.Outlined.PlayCircleOutline
                AppTab.SAVED -> Icons.Outlined.BookmarkBorder
                AppTab.SETTINGS -> Icons.Outlined.Settings
            }
            val pillColor by animateColorAsState(
                targetValue = if (isSelected) profile.primary.copy(alpha = 0.22f) else Color.Transparent,
                animationSpec = tween(durationMillis = 220),
                label = "nav_pill_bg"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(pillColor)
                    .clickable { onSelectTab(tab) }
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.8f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .padding(horizontal = if (isSelected) 22.dp else 14.dp)
            ) {
                AnimatedContent(
                    targetState = isSelected,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180))) togetherWith
                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.88f, animationSpec = tween(120)))
                    },
                    contentAlignment = Alignment.Center,
                    label = "nav_tab_content"
                ) { selected ->
                    if (selected) {
                        Text(
                            text = label,
                            color = profile.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = outlinedIcon,
                            contentDescription = label,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedTabScreen(
    items: List<FeedItem>,
    favorites: Set<String>,
    savedItems: Set<String>,
    isMuted: Boolean,
    isTabActive: Boolean,
    enableReelMusic: Boolean,
    profile: ColorProfile,
    onLike: (FeedItem) -> Unit,
    onToggleFavorite: (FeedItem) -> Unit,
    onShare: (FeedItem) -> Unit,
    onToggleSave: (FeedItem) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No items match your Settings filters", color = Color.White.copy(alpha = 0.7f))
        }
        return
    }

    var selectedFolder by remember { mutableStateOf<String?>(null) }
    val folderGroups = remember(items) {
        items.groupBy { it.folderName.ifBlank { "Gallery" } }
    }
    val visibleItems = remember(items, selectedFolder) {
        if (selectedFolder == null) {
            items
        } else {
            items.filter { it.folderName.ifBlank { "Gallery" } == selectedFolder }
        }
    }

    val feedListState = rememberLazyListState()
    val feedAudioPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    var currentFeedAudioUri by remember { mutableStateOf<Uri?>(null) }

    DisposableEffect(Unit) {
        onDispose { feedAudioPlayer.release() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                feedAudioPlayer.pause()
                feedAudioPlayer.playWhenReady = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeFeedIndex by remember(visibleItems) {
        derivedStateOf {
            val layoutInfo = feedListState.layoutInfo
            val viewportStart = layoutInfo.viewportStartOffset
            val viewportEnd = layoutInfo.viewportEndOffset
            val bestInfo = layoutInfo.visibleItemsInfo
                .filter { it.index > 0 }
                .maxByOrNull { info ->
                    (minOf(info.offset + info.size, viewportEnd) - maxOf(info.offset, viewportStart))
                        .coerceAtLeast(0)
                }
            (bestInfo?.index ?: -1) - 1
        }
    }

    val mostVisibleItem = visibleItems.getOrNull(activeFeedIndex)

    LaunchedEffect(isTabActive, enableReelMusic, isMuted, mostVisibleItem) {
        val targetUri = if (isTabActive && enableReelMusic && mostVisibleItem is FeedItem.PhotoReel) {
            (mostVisibleItem as FeedItem.PhotoReel).musicUri
        } else {
            null
        }

        if (targetUri != null) {
            if (currentFeedAudioUri != targetUri) {
                currentFeedAudioUri = targetUri
                feedAudioPlayer.setMediaItem(MediaItem.fromUri(targetUri))
                feedAudioPlayer.prepare()
            }
            feedAudioPlayer.volume = if (isMuted) 0f else 0.7f
            feedAudioPlayer.playWhenReady = true
        } else {
            feedAudioPlayer.pause()
            feedAudioPlayer.playWhenReady = false
        }
    }
    val ringBrush = remember(profile) {
        if (profile.gradientColors.isNotEmpty()) {
            Brush.linearGradient(profile.gradientColors)
        } else {
            Brush.linearGradient(listOf(profile.primary, profile.accent))
        }
    }

    LazyColumn(
        state = feedListState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "feed_header_and_stories") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Loopr",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(profile.primary)
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(folderGroups.keys.toList()) { folder ->
                        val isSelected = selectedFolder == folder
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                selectedFolder = if (isSelected) null else folder
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 3.dp else 2.dp,
                                        brush = ringBrush,
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1A1A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = folder.firstOrNull()?.uppercase() ?: "G",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = folder,
                                color = if (isSelected) profile.primary else Color.White.copy(alpha = 0.75f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        items(visibleItems.size, key = { idx -> feedItemKey(visibleItems[idx]) }) { index ->
            val item = visibleItems[index]
            val isCardActive = isTabActive && index == activeFeedIndex
            val key = feedItemKey(item)
            val isLoved = favorites.contains(key)
            val isSaved = savedItems.contains(key)
            var showHeartPopup by remember(key) { mutableStateOf(false) }
            val folderLabel = item.folderName.ifBlank { "Gallery" }
            val carouselState = if (item is FeedItem.PhotoReel) {
                rememberPagerState(pageCount = { item.uris.size })
            } else {
                null
            }

            LaunchedEffect(showHeartPopup) {
                if (showHeartPopup) {
                    delay(650L)
                    showHeartPopup = false
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Post Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .border(2.dp, ringBrush, CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1C1C1C)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = folderLabel.firstOrNull()?.uppercase() ?: "G",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.size(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folderLabel,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = item.title.takeIf { it.isNotBlank() }
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { onShare(item) }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More",
                            tint = Color.White
                        )
                    }
                }

                // Rounded media card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .aspectRatio(4f / 5f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .pointerInput(key) {
                            detectTapGestures(
                                onDoubleTap = {
                                    onLike(item)
                                    showHeartPopup = true
                                }
                            )
                        }
                ) {
                    when (item) {
                        is FeedItem.VideoClip -> InlineVideoCard(
                            uri = item.uri,
                            startTimeMs = 0L,
                            clipDurationMs = null,
                            isActive = isCardActive,
                            isMuted = isMuted
                        )
                        is FeedItem.MovieHighlight -> InlineVideoCard(
                            uri = item.uri,
                            startTimeMs = item.startTimeMs,
                            clipDurationMs = item.clipDurationMs,
                            isActive = isCardActive,
                            isMuted = isMuted
                        )
                        is FeedItem.PhotoReel -> {
                            InlinePhotoCarousel(
                                uris = item.uris,
                                pagerState = carouselState!!
                            )
                            if (item.uris.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${carouselState.currentPage + 1}/${item.uris.size}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    val popupScale by animateFloatAsState(
                        targetValue = if (showHeartPopup) 1.15f else 0.6f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "feed_heart_popup"
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showHeartPopup,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = LOVE_RED,
                            modifier = Modifier
                                .size(84.dp)
                                .graphicsLayer(scaleX = popupScale, scaleY = popupScale)
                        )
                    }
                }

                // Action Row with centered carousel dots
                var heartBounce by remember(key) { mutableStateOf(false) }
                LaunchedEffect(isLoved) {
                    if (isLoved) {
                        heartBounce = true
                        delay(160L)
                        heartBounce = false
                    }
                }
                val heartScale by animateFloatAsState(
                    targetValue = if (heartBounce) 1.35f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "feed_heart_btn"
                )
                var saveBounce by remember(key) { mutableStateOf(false) }
                LaunchedEffect(isSaved) {
                    if (isSaved) {
                        saveBounce = true
                        delay(160L)
                        saveBounce = false
                    }
                }
                val saveScale by animateFloatAsState(
                    targetValue = if (saveBounce) 1.3f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "feed_save_btn"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleFavorite(item) }) {
                            Icon(
                                imageVector = if (isLoved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Love",
                                tint = if (isLoved) LOVE_RED else Color.White,
                                modifier = Modifier.graphicsLayer(scaleX = heartScale, scaleY = heartScale)
                            )
                        }
                        IconButton(onClick = { onShare(item) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = Color.White
                            )
                        }
                    }

                    if (item is FeedItem.PhotoReel && item.uris.size > 1 && carouselState != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            for (i in item.uris.indices) {
                                Box(
                                    modifier = Modifier
                                        .size(if (i == carouselState.currentPage) 7.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (i == carouselState.currentPage) {
                                                profile.primary
                                            } else {
                                                Color.Gray.copy(alpha = 0.5f)
                                            }
                                        )
                                )
                            }
                        }
                    }

                    IconButton(onClick = { onToggleSave(item) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save",
                            tint = if (isSaved) profile.primary else Color.White,
                            modifier = Modifier.graphicsLayer(scaleX = saveScale, scaleY = saveScale)
                        )
                    }
                }

                // Grounded Caption Block
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (item is FeedItem.PhotoReel && !item.musicTitle.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = profile.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.musicTitle,
                                color = profile.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    val captionText = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                            append(folderLabel)
                        }
                        append("  ")
                        withStyle(SpanStyle(color = Color.White.copy(alpha = 0.9f))) {
                            append(CaptionGenerator.generateCaption(item))
                        }
                    }
                    Text(
                        text = captionText,
                        fontSize = 13.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (item.dateTakenMs > 0L) "FROM YOUR ARCHIVE" else "LOCAL GALLERY",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineVideoCard(
    uri: Uri,
    startTimeMs: Long,
    clipDurationMs: Long?,
    isActive: Boolean = true,
    isMuted: Boolean
) {
    val context = LocalContext.current
    var watchFull by remember(uri) { mutableStateOf(clipDurationMs == null) }

    val exoPlayer = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            if (startTimeMs > 0L) seekTo(startTimeMs)
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = isActive
        }
    }

    LaunchedEffect(exoPlayer, isActive, isMuted) {
        exoPlayer.volume = if (isActive && !isMuted) 1f else 0f
        exoPlayer.playWhenReady = isActive
    }

    LaunchedEffect(exoPlayer, watchFull) {
        if (!watchFull && clipDurationMs != null) {
            val endMs = startTimeMs + clipDurationMs
            while (true) {
                if (exoPlayer.currentPosition >= endMs) {
                    exoPlayer.seekTo(startTimeMs)
                }
                delay(250L)
            }
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        MinimalVideoScrubBar(
            exoPlayer = exoPlayer,
            isActive = isActive,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (!watchFull) {
            Button(
                onClick = { watchFull = true },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 28.dp)
            ) {
                Text("Watch Full", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun InlinePhotoCarousel(
    uris: List<Uri>,
    pagerState: androidx.compose.foundation.pager.PagerState = rememberPagerState(pageCount = { uris.size })
) {
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            val photoUri = uris[index]
            var bitmap by remember(photoUri) { mutableStateOf<Bitmap?>(null) }

            LaunchedEffect(photoUri) {
                bitmap = decodeSampledBitmap(context, photoUri)
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReelsTabScreen(
    items: List<FeedItem>,
    favorites: Set<String>,
    savedItems: Set<String>,
    isMuted: Boolean,
    isTabActive: Boolean,
    autoScrollEnabled: Boolean,
    enableReelMusic: Boolean,
    profile: ColorProfile,
    amoledMode: Boolean,
    onToggleMute: () -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onToggleFavorite: (FeedItem) -> Unit,
    onLike: (FeedItem) -> Unit,
    onShare: (FeedItem) -> Unit,
    onToggleSave: (FeedItem) -> Unit,
    onShuffle: () -> Unit,
    onHighlightRefined: (Uri, Long) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No items match your Settings filters", color = Color.White.copy(alpha = 0.7f))
        }
        return
    }

    var showAutoScrollSheet by remember { mutableStateOf(false) }
    var isFastForward by remember { mutableStateOf(false) }
    var showHeartPopup by remember { mutableStateOf(false) }
    var scannedHighlights by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var watchFullUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var reelsPhotoPage by remember { mutableStateOf(0) }

    val playerPool = remember { mutableStateMapOf<String, ExoPlayer>() }
    val bitmapCache = remember { mutableStateMapOf<Uri, Bitmap>() }

    DisposableEffect(Unit) {
        onDispose {
            playerPool.values.forEach { it.release() }
            playerPool.clear()
            bitmapCache.clear()
        }
    }

    LaunchedEffect(showHeartPopup) {
        if (showHeartPopup) {
            delay(650L)
            showHeartPopup = false
        }
    }

    val pagerState = rememberPagerState(pageCount = { items.size })
    val lifecycleOwner = LocalLifecycleOwner.current

    // Pause all pooled players when switching away from Reels tab.
    LaunchedEffect(isTabActive) {
        if (!isTabActive) {
            for (player in playerPool.values) {
                player.pause()
                player.playWhenReady = false
            }
        }
    }

    // Pause all pooled players when app goes to background; resume only active page on return.
    DisposableEffect(lifecycleOwner, pagerState, isTabActive) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    for (player in playerPool.values) {
                        player.pause()
                        player.playWhenReady = false
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (isTabActive) {
                        val activeItem = items.getOrNull(pagerState.settledPage)
                        if (activeItem != null) {
                            playerPool[feedItemKey(activeItem)]?.playWhenReady = true
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pagerState.currentPage, items, enableReelMusic) {
        val start = pagerState.currentPage.coerceIn(0, items.lastIndex)
        val end = (start + 3).coerceAtMost(items.lastIndex)
        val windowItems = items.subList(start, end + 1)

        val activeKeys = windowItems.map { feedItemKey(it) }.toSet()
        val activePhotoUris = windowItems
            .filterIsInstance<FeedItem.PhotoReel>()
            .mapNotNull { it.uris.firstOrNull() }
            .toSet()

        val stalePlayerKeys = playerPool.keys.filter { it !in activeKeys }
        for (key in stalePlayerKeys) {
            playerPool.remove(key)?.release()
        }

        val staleUris = bitmapCache.keys.filter { it !in activePhotoUris }
        for (uri in staleUris) {
            bitmapCache.remove(uri)
        }

        for (item in windowItems) {
            val key = feedItemKey(item)
            when (item) {
                is FeedItem.VideoClip -> {
                    if (!playerPool.containsKey(key)) {
                        playerPool[key] = ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(item.uri))
                            playWhenReady = false
                            prepare()
                        }
                    }
                }
                is FeedItem.MovieHighlight -> {
                    if (!playerPool.containsKey(key)) {
                        playerPool[key] = ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(item.uri))
                            seekTo(item.startTimeMs)
                            playWhenReady = false
                            prepare()
                        }
                    }
                }
                is FeedItem.PhotoReel -> {
                    if (enableReelMusic && item.musicUri != null && !playerPool.containsKey(key)) {
                        playerPool[key] = ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(item.musicUri))
                            repeatMode = Player.REPEAT_MODE_ONE
                            playWhenReady = false
                            prepare()
                        }
                    }
                    val firstUri = item.uris.firstOrNull()
                    if (firstUri != null && !bitmapCache.containsKey(firstUri)) {
                        decodeSampledBitmap(context, firstUri)?.let { bmp ->
                            bitmapCache[firstUri] = bmp
                        }
                    }
                }
            }
        }
    }

    val settledItem = items.getOrNull(pagerState.settledPage)
    LaunchedEffect(settledItem) {
        if (settledItem is FeedItem.MovieHighlight && !scannedHighlights.contains(settledItem.uri)) {
            scannedHighlights = scannedHighlights + settledItem.uri
            val peaks = withContext(Dispatchers.IO) {
                HitSceneDetector.findHitScenes(context, settledItem.uri)
            }
            peaks.firstOrNull()?.let { peakStart ->
                onHighlightRefined(settledItem.uri, peakStart)
            }
        }
    }

    val onAutoAdvance: () -> Unit = {
        val nextPage = pagerState.currentPage + 1
        if (nextPage < items.size) {
            coroutineScope.launch { pagerState.animateScrollToPage(nextPage) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val isActive = isTabActive && pagerState.settledPage == page
            val pageItem = items[page]
            val pooledPlayer = playerPool[feedItemKey(pageItem)]

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pageItem) {
                        detectTapGestures(
                            onDoubleTap = {
                                onLike(pageItem)
                                showHeartPopup = true
                            },
                            onLongPress = { offset ->
                                if (offset.x > size.width / 2f) {
                                    isFastForward = true
                                } else {
                                    showAutoScrollSheet = true
                                }
                            },
                            onPress = {
                                tryAwaitRelease()
                                isFastForward = false
                            }
                        )
                    }
            ) {
                when (pageItem) {
                    is FeedItem.VideoClip -> VideoClipPage(
                        exoPlayer = pooledPlayer,
                        isActive = isActive,
                        isMuted = isMuted,
                        isFastForward = isFastForward,
                        autoScrollEnabled = autoScrollEnabled,
                        onAutoAdvance = onAutoAdvance
                    )
                    is FeedItem.MovieHighlight -> MovieHighlightPage(
                        item = pageItem,
                        exoPlayer = pooledPlayer,
                        isActive = isActive,
                        isMuted = isMuted,
                        isFastForward = isFastForward,
                        watchFull = watchFullUris.contains(pageItem.uri),
                        autoScrollEnabled = autoScrollEnabled,
                        onAutoAdvance = onAutoAdvance
                    )
                    is FeedItem.PhotoReel -> PhotoReelPage(
                        item = pageItem,
                        audioPlayer = if (enableReelMusic) pooledPlayer else null,
                        bitmapCache = bitmapCache,
                        isActive = isActive,
                        isMuted = isMuted,
                        isFastForward = isFastForward,
                        autoScrollEnabled = autoScrollEnabled,
                        onPageChanged = { if (isActive) reelsPhotoPage = it },
                        onAutoAdvance = onAutoAdvance
                    )
                }
            }
        }

        val reelsPopupScale by animateFloatAsState(
            targetValue = if (showHeartPopup) 1.15f else 0.6f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "reels_heart_popup"
        )

        AnimatedVisibility(
            visible = showHeartPopup,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = LOVE_RED,
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer(scaleX = reelsPopupScale, scaleY = reelsPopupScale)
            )
        }

        AnimatedVisibility(
            visible = isFastForward,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.9f, animationSpec = tween(150)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.9f, animationSpec = tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "2x >>",
                    color = profile.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Top & Bottom readability gradient scrims
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.58f),
                            Color.Black.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Minimal floating top bar inside Reels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Reels",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.6f),
                        offset = Offset(1f, 1f),
                        blurRadius = 4f
                    )
                )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = autoScrollEnabled,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180)),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f, animationSpec = tween(150))
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(profile.primary.copy(alpha = 0.22f))
                            .border(1.dp, profile.primary, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Auto",
                            color = profile.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(onClick = { showAutoScrollSheet = true }) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Auto-scroll settings",
                        tint = Color.White
                    )
                }
            }
        }

        val currentItem = items.getOrNull(pagerState.currentPage)
        val currentKey = currentItem?.let { feedItemKey(it) }
        val isLoved = currentKey != null && favorites.contains(currentKey)
        val isSaved = currentKey != null && savedItems.contains(currentKey)

        if (currentItem != null) {
            val textShadow = Shadow(
                color = Color.Black.copy(alpha = 0.75f),
                offset = Offset(1f, 1f),
                blurRadius = 4f
            )
            val folderLabel = currentItem.folderName.ifBlank { "Gallery" }
            val typeLabel = when (currentItem) {
                is FeedItem.MovieHighlight -> "Highlight"
                is FeedItem.PhotoReel -> "Reel"
                is FeedItem.VideoClip -> "Clip"
            }
            val ringBrush = if (profile.gradientColors.isNotEmpty()) {
                Brush.linearGradient(profile.gradientColors)
            } else {
                Brush.linearGradient(listOf(profile.primary, profile.accent))
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 72.dp, bottom = 108.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .border(2.dp, ringBrush, CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1C1C1C)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = folderLabel.firstOrNull()?.uppercase() ?: "G",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = folderLabel,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = textShadow),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, profile.primary.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (currentItem is FeedItem.PhotoReel && currentItem.uris.size > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${(reelsPhotoPage + 1).coerceIn(1, currentItem.uris.size)}/${currentItem.uris.size}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (currentItem is FeedItem.MovieHighlight && !watchFullUris.contains(currentItem.uri)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(profile.primary.copy(alpha = 0.2f))
                                .border(1.dp, profile.primary, RoundedCornerShape(16.dp))
                                .clickable { watchFullUris = watchFullUris + currentItem.uri }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Watch Full",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Watch Full",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (currentItem.title.isNotBlank()) {
                    Text(
                        text = currentItem.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = textShadow)
                    )
                }
                Text(
                    text = CaptionGenerator.generateCaption(currentItem),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = textShadow)
                )
                if (currentItem is FeedItem.PhotoReel && !currentItem.musicTitle.isNullOrBlank()) {
                    Text(
                        text = "♪ ${currentItem.musicTitle}",
                        color = profile.primary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = textShadow)
                    )
                }
            }
        }

        var reelsHeartBounce by remember(currentKey) { mutableStateOf(false) }
        LaunchedEffect(isLoved) {
            if (isLoved) {
                reelsHeartBounce = true
                delay(160L)
                reelsHeartBounce = false
            }
        }
        val reelsHeartScale by animateFloatAsState(
            targetValue = if (reelsHeartBounce) 1.35f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "reels_heart_btn"
        )
        var reelsSaveBounce by remember(currentKey) { mutableStateOf(false) }
        LaunchedEffect(isSaved) {
            if (isSaved) {
                reelsSaveBounce = true
                delay(160L)
                reelsSaveBounce = false
            }
        }
        val reelsSaveScale by animateFloatAsState(
            targetValue = if (reelsSaveBounce) 1.3f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "reels_save_btn"
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 12.dp, bottom = 108.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val actionBackdrop = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
            IconButton(
                onClick = { currentItem?.let(onToggleFavorite) },
                modifier = actionBackdrop
            ) {
                Icon(
                    imageVector = if (isLoved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Love",
                    tint = if (isLoved) LOVE_RED else Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer(scaleX = reelsHeartScale, scaleY = reelsHeartScale)
                )
            }
            IconButton(
                onClick = { currentItem?.let(onShare) },
                modifier = actionBackdrop
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = { currentItem?.let(onToggleSave) },
                modifier = actionBackdrop
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (isSaved) profile.primary else Color.White,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer(scaleX = reelsSaveScale, scaleY = reelsSaveScale)
                )
            }
            IconButton(
                onClick = onToggleMute,
                modifier = actionBackdrop
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = {
                    onShuffle()
                    coroutineScope.launch { pagerState.scrollToPage(0) }
                },
                modifier = actionBackdrop
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (showAutoScrollSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAutoScrollSheet = false },
                containerColor = if (amoledMode) Color.Black else profile.surface,
                contentColor = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-scroll",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Switch(
                        checked = autoScrollEnabled,
                        onCheckedChange = onToggleAutoScroll,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = profile.primary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedTabScreen(
    allItems: List<FeedItem>,
    savedKeys: Set<String>,
    likedKeys: Set<String>,
    profile: ColorProfile,
    onItemClick: (FeedItem) -> Unit,
    onBrowseReels: () -> Unit
) {
    var showLiked by remember { mutableStateOf(false) }

    val savedBg by animateColorAsState(
        targetValue = if (!showLiked) profile.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "saved_tab_bg"
    )
    val likedBg by animateColorAsState(
        targetValue = if (showLiked) profile.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "liked_tab_bg"
    )
    val savedText by animateColorAsState(
        targetValue = if (!showLiked) Color.Black else Color.White.copy(alpha = 0.6f),
        animationSpec = tween(durationMillis = 180),
        label = "saved_tab_text"
    )
    val likedText by animateColorAsState(
        targetValue = if (showLiked) Color.Black else Color.White.copy(alpha = 0.6f),
        animationSpec = tween(durationMillis = 180),
        label = "liked_tab_text"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(savedBg)
                        .clickable { showLiked = false }
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Saved",
                        color = savedText,
                        fontWeight = if (!showLiked) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(likedBg)
                        .clickable { showLiked = true }
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Liked",
                        color = likedText,
                        fontWeight = if (showLiked) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }
        }

        AnimatedContent(
            targetState = showLiked,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = tween(200))) togetherWith
                    (fadeOut(tween(150)) + scaleOut(targetScale = 0.98f, animationSpec = tween(150)))
            },
            label = "saved_liked_switch"
        ) { showingLiked ->
            val targetKeys = if (showingLiked) likedKeys else savedKeys
            val displayItems = remember(allItems, targetKeys) {
                allItems.filter { feedItemKey(it) in targetKeys }
            }

            if (displayItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showingLiked) Icons.Default.FavoriteBorder else Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = profile.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = if (showingLiked) "No liked items yet" else "No saved reels yet",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (showingLiked) {
                                "Double-tap a clip or reel to like it."
                            } else {
                                "Bookmark a reel to find it later."
                            },
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onBrowseReels,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = profile.primary,
                                contentColor = Color.Black
                            )
                        ) {
                            Text(
                                text = "Browse reels",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 2.dp, end = 2.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(displayItems, key = { feedItemKey(it) }) { item ->
                        SavedThumbnailCell(
                            item = item,
                            onClick = { onItemClick(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedThumbnailCell(item: FeedItem, onClick: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(item) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item) {
        if (item is FeedItem.PhotoReel) {
            item.uris.firstOrNull()?.let { uri ->
                bitmap = decodeSampledBitmap(context, uri)
            }
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1A1A1A))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PlayCircle,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun SettingsTabScreen(
    selectedProfile: ColorProfile,
    amoledMode: Boolean,
    showShortVideos: Boolean,
    showMovieHighlights: Boolean,
    showPhotoReels: Boolean,
    enableReelMusic: Boolean,
    excludeScreenshots: Boolean,
    musicVibe: MusicVibe,
    allowedAudioFormats: Set<String>,
    onSelectProfile: (ColorProfile) -> Unit,
    onToggleAmoledMode: (Boolean) -> Unit,
    onToggleShortVideos: (Boolean) -> Unit,
    onToggleMovieHighlights: (Boolean) -> Unit,
    onTogglePhotoReels: (Boolean) -> Unit,
    onToggleReelMusic: (Boolean) -> Unit,
    onToggleExcludeScreenshots: (Boolean) -> Unit,
    onSelectMusicVibe: (MusicVibe) -> Unit,
    onToggleAudioFormat: (String) -> Unit
) {
    val cardColor = if (amoledMode) Color(0xFF0A0A0A) else selectedProfile.surface.copy(alpha = 0.75f)
    val cardShape = RoundedCornerShape(16.dp)
    val cardBorderModifier = if (amoledMode) {
        Modifier.border(1.dp, Color(0xFF2A2A2A), cardShape)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Settings",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "APPEARANCE",
            color = selectedProfile.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ColorProfile.entries) { profile ->
                val isSelected = profile == selectedProfile
                val swatchBrush = if (profile.gradientColors.isNotEmpty()) {
                    Brush.linearGradient(profile.gradientColors)
                } else {
                    Brush.linearGradient(listOf(profile.primary, profile.accent))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onSelectProfile(profile) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(swatchBrush)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.5.dp, Color.White, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = profile.displayName,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        SettingsSwitchRow(
            label = "Pure black background",
            subtitle = "True black for deeper contrast",
            checked = amoledMode,
            cardColor = cardColor,
            amoledMode = amoledMode,
            accentColor = selectedProfile.primary,
            onCheckedChange = onToggleAmoledMode
        )

        Text(
            text = "REEL SOURCES",
            color = selectedProfile.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        SettingsSwitchRow(
            label = "Short videos",
            subtitle = "Clips shorter than 10 minutes",
            checked = showShortVideos,
            cardColor = cardColor,
            amoledMode = amoledMode,
            accentColor = selectedProfile.primary,
            onCheckedChange = onToggleShortVideos
        )
        SettingsSwitchRow(
            label = "Movie highlights",
            subtitle = "Key moments from longer videos",
            checked = showMovieHighlights,
            cardColor = cardColor,
            amoledMode = amoledMode,
            accentColor = selectedProfile.primary,
            onCheckedChange = onToggleMovieHighlights
        )
        SettingsSwitchRow(
            label = "Photo reels",
            subtitle = "Grouped slideshows from your photos",
            checked = showPhotoReels,
            cardColor = cardColor,
            amoledMode = amoledMode,
            accentColor = selectedProfile.primary,
            onCheckedChange = onTogglePhotoReels
        )
        SettingsSwitchRow(
            label = "Exclude screenshots",
            subtitle = "Hide screenshots from your feed and reels",
            checked = excludeScreenshots,
            cardColor = cardColor,
            amoledMode = amoledMode,
            accentColor = selectedProfile.primary,
            onCheckedChange = onToggleExcludeScreenshots
        )

        Text(
            text = "PHOTO REELS",
            color = selectedProfile.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        SettingsSwitchRow(
            label = "Background music",
            subtitle = "Play local audio with photos",
            checked = enableReelMusic,
            cardColor = cardColor,
            amoledMode = amoledMode,
            accentColor = selectedProfile.primary,
            onCheckedChange = onToggleReelMusic
        )

        AnimatedVisibility(
            visible = enableReelMusic,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Music mood",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (vibe in MusicVibe.entries) {
                        val isSelected = vibe == musicVibe
                        val pillShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .background(if (isSelected) selectedProfile.primary else cardColor)
                                .then(
                                    if (!isSelected && amoledMode) {
                                        Modifier.border(1.dp, Color(0xFF2A2A2A), pillShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectMusicVibe(vibe) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = vibe.label,
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Text(
                    text = "Audio formats",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val formats = listOf("mp3", "m4a", "flac", "wav", "ogg")
                    items(formats) { format ->
                        val isSelected = allowedAudioFormats.contains(format)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleAudioFormat(format) },
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    text = format.uppercase(),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (amoledMode) Color(0xFF2A2A2A) else Color.White.copy(alpha = 0.14f),
                                selectedBorderColor = selectedProfile.primary
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = selectedProfile.primary,
                                selectedLabelColor = Color.Black,
                                containerColor = cardColor,
                                labelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        Text(
            text = "ABOUT",
            color = selectedProfile.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(top = 10.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(cardColor)
                .then(cardBorderModifier)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Loopr v1.0",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Copyright (C) 2026 Mohammad Bayzed",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp
            )
            Text(
                text = "Licensed under GNU GPLv3 (Dual-license available)",
                color = selectedProfile.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Free & open-source under GPLv3. Commercial/private licensing available from the copyright holder.",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp
            )
            Text(
                text = "github.com/mbtfelix",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    cardColor: Color,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    amoledMode: Boolean = false
) {
    val cardShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardColor)
            .then(
                if (amoledMode) {
                    Modifier.border(1.dp, Color(0xFF2A2A2A), cardShape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = accentColor
            )
        )
    }
}

@Composable
private fun FullScreenItemOverlay(
    item: FeedItem,
    isMuted: Boolean,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            when (item) {
                is FeedItem.VideoClip -> InlineVideoCard(
                    uri = item.uri,
                    startTimeMs = 0L,
                    clipDurationMs = null,
                    isMuted = isMuted
                )
                is FeedItem.MovieHighlight -> InlineVideoCard(
                    uri = item.uri,
                    startTimeMs = item.startTimeMs,
                    clipDurationMs = item.clipDurationMs,
                    isMuted = isMuted
                )
                is FeedItem.PhotoReel -> InlinePhotoCarousel(uris = item.uris)
            }
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f))
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun VideoClipPage(
    exoPlayer: ExoPlayer?,
    isActive: Boolean,
    isMuted: Boolean,
    isFastForward: Boolean,
    autoScrollEnabled: Boolean,
    onAutoAdvance: () -> Unit
) {
    if (exoPlayer == null) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        return
    }

    LaunchedEffect(exoPlayer, isActive, isMuted) {
        exoPlayer.volume = if (isActive && !isMuted) 1f else 0f
        exoPlayer.playWhenReady = isActive
    }

    LaunchedEffect(exoPlayer, isFastForward) {
        exoPlayer.setPlaybackSpeed(if (isFastForward) 2.0f else 1.0f)
    }

    LaunchedEffect(exoPlayer, autoScrollEnabled) {
        exoPlayer.repeatMode = if (autoScrollEnabled) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
    }

    DisposableEffect(exoPlayer, isActive, autoScrollEnabled) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (isActive && playbackState == Player.STATE_ENDED && autoScrollEnabled) {
                    onAutoAdvance()
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            update = { view -> view.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        MinimalVideoScrubBar(
            exoPlayer = exoPlayer,
            isActive = isActive,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        )
    }
}

@Composable
private fun MovieHighlightPage(
    item: FeedItem.MovieHighlight,
    exoPlayer: ExoPlayer?,
    isActive: Boolean,
    isMuted: Boolean,
    isFastForward: Boolean,
    watchFull: Boolean,
    autoScrollEnabled: Boolean,
    onAutoAdvance: () -> Unit
) {
    if (exoPlayer == null) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        return
    }

    LaunchedEffect(exoPlayer, isActive, isMuted) {
        exoPlayer.volume = if (isActive && !isMuted) 1f else 0f
        exoPlayer.playWhenReady = isActive
    }

    LaunchedEffect(exoPlayer, isFastForward) {
        exoPlayer.setPlaybackSpeed(if (isFastForward) 2.0f else 1.0f)
    }

    LaunchedEffect(exoPlayer, isActive, watchFull, autoScrollEnabled) {
        if (isActive && !watchFull) {
            val endMs = item.startTimeMs + item.clipDurationMs
            while (true) {
                if (exoPlayer.currentPosition >= endMs) {
                    if (autoScrollEnabled) {
                        onAutoAdvance()
                        break
                    } else {
                        exoPlayer.seekTo(item.startTimeMs)
                    }
                }
                delay(250L)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            update = { view -> view.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        MinimalVideoScrubBar(
            exoPlayer = exoPlayer,
            isActive = isActive,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        )
    }
}

@Composable
private fun MinimalVideoScrubBar(
    exoPlayer: ExoPlayer,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var progress by remember(exoPlayer) { mutableStateOf(0f) }

    LaunchedEffect(exoPlayer, isActive) {
        while (isActive) {
            val duration = exoPlayer.duration
            if (duration > 0L) {
                progress = (exoPlayer.currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            }
            delay(100L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
            .pointerInput(exoPlayer) {
                detectTapGestures { offset ->
                    val duration = exoPlayer.duration
                    if (duration > 0L && size.width > 0) {
                        val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        exoPlayer.seekTo((fraction * duration).toLong())
                        progress = fraction
                    }
                }
            }
            .pointerInput(exoPlayer) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val duration = exoPlayer.duration
                    if (duration > 0L && size.width > 0) {
                        val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        exoPlayer.seekTo((fraction * duration).toLong())
                        progress = fraction
                    }
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(3.dp)
                    .background(accentColor.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
private fun PhotoReelPage(
    item: FeedItem.PhotoReel,
    audioPlayer: ExoPlayer?,
    bitmapCache: Map<Uri, Bitmap>,
    isActive: Boolean,
    isMuted: Boolean,
    isFastForward: Boolean,
    autoScrollEnabled: Boolean,
    onPageChanged: (Int) -> Unit = {},
    onAutoAdvance: () -> Unit
) {
    val context = LocalContext.current
    val horizontalPagerState = rememberPagerState(pageCount = { item.uris.size })

    LaunchedEffect(isActive, horizontalPagerState.currentPage) {
        if (isActive) {
            onPageChanged(horizontalPagerState.currentPage)
        }
    }

    LaunchedEffect(audioPlayer, isActive, isMuted) {
        if (audioPlayer != null) {
            audioPlayer.volume = if (isActive && !isMuted) 1f else 0f
            audioPlayer.playWhenReady = isActive
        }
    }

    LaunchedEffect(audioPlayer, isFastForward) {
        audioPlayer?.setPlaybackSpeed(if (isFastForward) 2.0f else 1.0f)
    }

    LaunchedEffect(
        isActive,
        horizontalPagerState.currentPage,
        isFastForward,
        horizontalPagerState.isScrollInProgress,
        autoScrollEnabled
    ) {
        if (!isActive || item.uris.isEmpty() || horizontalPagerState.isScrollInProgress) {
            return@LaunchedEffect
        }
        val delayMs = if (isFastForward) item.slideDurationMs / 2L else item.slideDurationMs
        delay(delayMs)

        if (horizontalPagerState.currentPage >= item.uris.lastIndex) {
            if (autoScrollEnabled) {
                onAutoAdvance()
            } else if (item.uris.size > 1) {
                horizontalPagerState.animateScrollToPage(0)
            }
        } else {
            horizontalPagerState.animateScrollToPage(horizontalPagerState.currentPage + 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        HorizontalPager(
            state = horizontalPagerState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 56.dp, bottom = 112.dp)
        ) { photoIndex ->
            val photoUri = item.uris[photoIndex]
            var bitmap by remember(photoUri) { mutableStateOf(bitmapCache[photoUri]) }

            LaunchedEffect(photoUri) {
                if (bitmap == null) {
                    bitmap = bitmapCache[photoUri] ?: decodeSampledBitmap(context, photoUri)
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

private suspend fun decodeSampledBitmap(context: Context, uri: Uri): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            // Downsample large photos to avoid OutOfMemoryError.
            val maxDim = 1080
            var sampleSize = 1
            while (boundsOptions.outWidth / sampleSize > maxDim ||
                boundsOptions.outHeight / sampleSize > maxDim
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (_: Exception) {
            null
        }
    }
