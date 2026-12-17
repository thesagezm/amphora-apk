//
//  NowPlayingView.kt
//  app
//
//  Port of Amphora/UI/NowPlayingView.swift — the full-screen player,
//  Apple-Music-shaped: large rounded artwork, a left-aligned title
//  block with the stream quality beside it, a thin scrubber, and a
//  plain-glyph transport that answers every touch with a soft spring.
//  The ambient backdrop comes from the artwork palette
//  (ArtworkThemeController); every static surface is a matte palette
//  shade, never glass.
//
//  Radio surfaces (the A7 port): LIVE badge + identify status beside
//  it, the Identify Song menu branch (guarding the song-level items
//  away for radio), the radio guard on the lyrics toolbar button, the
//  radio artwork (identified song's cover, else the station tile),
//  scrubber hidden for radio, and next = stop.
//  Out of scope: the AirPlay route picker + route indicator
//  (AGENTS.md deprioritizes the output picker).
//
//  Port deltas (documented per AGENTS.md):
//  - iOS wraps the player in a NavigationStack sheet; here MainTabView
//    hosts it in one ModalBottomSheet (the app's established sheet
//    pattern), Done dismisses.
//  - The artwork is a fixed flexible-width square instead of iOS's
//    height-flexible one (weight sizing doesn't exist inside a
//    scrollable Column); on phone portrait the layout is visually the
//    same and the column scrolls when content is too tall, exactly as
//    iOS's ScrollView does.
//  - The backdrop is the artwork-driven mesh (iOS's `MeshBackdrop`),
//    rendered as a sampled control grid — Compose has no
//    `MeshGradient`; the derivation is the iOS one.
//

package dev.personal.amphora.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.HearingDisabled
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import dev.personal.amphora.store.ArtworkThemeController
import dev.personal.amphora.support.TimeFormat
import dev.personal.amphora.support.rememberHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pandoracore.Track
import pandoracore.isRadio

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun NowPlayingView(
    store: AmphoraStore,
    flight: ArtworkFlightCoordinator? = null,
    onDismiss: () -> Unit,
) {
    val theme = Theme.tokens()
    val haptics = rememberHaptics()
    val palette = ArtworkThemeController.colors
    val track by store.player.currentTrack.collectAsState()
    val state by store.player.state.collectAsState()
    val errorMessage by store.player.errorMessage.collectAsState()
    val radioIdentification = store.radioIdentification
    val playbackSpeed by store.player.playbackSpeed.collectAsState()
    var isShowingActions by remember { mutableStateOf(false) }
    var isShowingTuning by remember { mutableStateOf(false) }
    var isShowingSleepTimer by remember { mutableStateOf(false) }
    var isShowingLyrics by remember { mutableStateOf(false) }
    // The queue panel (iOS's `isShowingQueue`): it rides in the artwork
    // region, and the lyrics panel and the queue panel are exclusive —
    // one panel at a time (iOS's rule).
    var isShowingQueue by remember { mutableStateOf(false) }
    // The flexible region's state (the iOS's `mainRegion`): the
    // artwork, the lyrics panel or the queue panel — one at a time.
    val region = PlayerPanel.region(
        isShowingLyrics = isShowingLyrics,
        isShowingQueue = isShowingQueue,
    )
    // The lyrics idle clock (iOS's `lyricsIdleTask`): while the lyrics
    // are up, the chrome — the scrubber and the transport — fades away
    // after five seconds without a touch, and comes back on the next
    // one. The lyrics themselves never fade.
    var areLyricsControlsHidden by remember { mutableStateOf(false) }
    val lyricsIdleJob = remember { mutableStateOf<Job?>(null) }
    // The playback-speed picker (iOS's `Playback Speed` Picker inside
    // the actions menu). A live stream has no speed — its edge cannot
    // be outpaced — so the entry is not offered for radio.
    var isShowingSpeedPicker by remember { mutableStateOf(false) }
    // The stats sheet (iOS's `Track Stats`).
    var isShowingStats by remember { mutableStateOf(false) }
    // The volume while the slider is being dragged. The level is
    // applied live, but it is only written to disk when the drag ends.
    var draftVolume by remember { mutableStateOf<Float?>(null) }

    val playing = state == dev.personal.amphora.player.PlaybackState.playing ||
        state == dev.personal.amphora.player.PlaybackState.buffering

    // `true` while a live radio stream is the current track.
    val isRadioStream = track?.isRadio == true
    // A radio stream has no lyrics — unless the station's current song
    // has been identified; its lyrics are looked up like any song's.
    val showsLyricsToggle = !isRadioStream ||
        radioIdentification == dev.personal.amphora.store.RadioIdentification.identified

    // The artwork flight (iOS's `prepareCoverFlight`): the cover waits
    // (hidden) until this player's own place on screen is known; then
    // it flies in from the mini player's cover.
    val flightController = remember(flight) { flight?.let { CoverFlightController(it) } }
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()

    LaunchedEffect(flightController, isRadioStream) {
        val controller = flightController ?: return@LaunchedEffect
        // A radio stream's cover is not shared between the two hosts —
        // the pill shows the station tile, the player may show the
        // identified song's cover — so there is nothing to fly. Reduce
        // Motion is the same: the flight is motion, and motion is
        // exactly what the user asked not to have.
        if (isRadioStream || !controller.coordinator.enabled || reduceMotion) {
            controller.settleWithoutFlight()
            return@LaunchedEffect
        }
        // Wait for this cover's place to stop moving — the sheet is
        // still rising — and then fly. The wait is bounded: if the
        // place never arrives, the plain cover shows anyway.
        var previous: ScreenRect? = null
        var stableFrames = 0
        for (frame in 0 until 60) {
            withFrameNanos { }
            val current = controller.coordinator.playerCover
            if (current != null && current == previous) {
                stableFrames++
            } else {
                stableFrames = 0
            }
            previous = current
            // The sheet needs a moment to start rising; the cover's
            // place must be read *after* that, never before.
            if (frame >= 15 && stableFrames >= 3) break
        }
        if (!controller.flyIn()) {
            controller.settleWithoutFlight()
        }
    }

    // The lyrics idle clock: a touch in the lyrics panel holds the
    // chrome up and restarts the countdown; five seconds of stillness
    // lets it fade away (the iOS `noteLyricsInteraction`).
    val noteLyricsInteraction = {
        if (isShowingLyrics) {
            areLyricsControlsHidden = false
            lyricsIdleJob.value?.cancel()
            lyricsIdleJob.value = scope.launch {
                delay(LyricsIdle.IDLE_AFTER_MS)
                areLyricsControlsHidden = true
            }
        }
    }
    LaunchedEffect(isShowingLyrics) {
        if (isShowingLyrics) {
            noteLyricsInteraction()
        } else {
            lyricsIdleJob.value?.cancel()
            lyricsIdleJob.value = null
            areLyricsControlsHidden = false
        }
    }
    val lyricsControlsVisible = LyricsIdle.controlsVisible(
        isShowingLyrics = isShowingLyrics,
        areControlsHidden = areLyricsControlsHidden,
    )

    // The way out (the iOS `isCoverReturning`): while the cover flies
    // back to the mini player, the rest of the player fades away — the
    // cover is the only thing that should still be moving, so the
    // chrome, the room and the title go with it.
    val isCoverReturning = flightController?.state == CoverFlightState.Returning
    val chromeAlpha by animateFloatAsState(
        targetValue = if (isCoverReturning) 0f else 1f,
        animationSpec = tween(
            durationMillis = PlayerPanel.CHROME_FADE_MS,
            easing = EaseOut,
        ),
        label = "chrome-fade",
    )

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        // The room the cover lights (iOS's `MeshBackdrop`): an
        // artwork-driven mesh — the palette's deep stops carry the
        // floor, the accent pools as the light.
        MeshBackdrop(
            colors = palette,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = chromeAlpha },
        )
        Column(modifier = Modifier.fillMaxSize()) {
            // The toolbar (iOS: leading ellipsis menu, inline
            // navigationTitle, trailing Done; lyrics + AirPlay arrive
            // later / are out of scope).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    // The title and the buttons go with the room when
                    // the cover flies back (the iOS `isCoverReturning`).
                    .graphicsLayer { alpha = chromeAlpha },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    IconButton(onClick = { isShowingActions = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More actions",
                            tint = labelColor(theme),
                        )
                    }
                    DropdownMenu(
                        expanded = isShowingActions,
                        onDismissRequest = { isShowingActions = false },
                        containerColor = theme.surface,
                    ) {
                        // Every secondary action in one place (iOS's
                        // actionsMenu). This is the app's only
                        // sleep-timer surface entry — one sleep control,
                        // no duplicate moons.
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (store.sleepTimer.isOff) {
                                        "Sleep Timer…"
                                    } else {
                                        "Sleep Timer (${store.sleepTimerLabel})…"
                                    },
                                    color = labelColor(theme),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = labelColor(theme),
                                )
                            },
                            onClick = {
                                isShowingActions = false
                                isShowingSleepTimer = true
                            },
                        )
                        // "Track Stats" (iOS's `Track Stats` menu item):
                        // what is playing, how it is streamed, where the
                        // audio is going.
                        DropdownMenuItem(
                            text = { Text("Track Stats", color = labelColor(theme)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = labelColor(theme),
                                )
                            },
                            onClick = {
                                isShowingActions = false
                                isShowingStats = true
                            },
                        )
                        if (isRadioStream) {
                            // A radio stream has no song behind it, so
                            // the song-level actions (tuning a Pandora
                            // station, bookmarking, hiding) would all
                            // be no-ops — not offered. The Identify
                            // button takes their place: retries the
                            // announced song's artwork + lyrics lookup;
                            // before the first announcement it
                            // reconnects the probe.
                            DropdownMenuItem(
                                text = { Text("Identify Song", color = labelColor(theme)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = labelColor(theme))
                                },
                                onClick = {
                                    isShowingActions = false
                                    haptics.light()
                                    store.send(AmphoraStore.Intent.IdentifyRadioSong)
                                },
                            )
                        } else {
                            // The playback speed (iOS's `Playback Speed`
                            // Picker): the current rate rides beside the
                            // label, the way iOS's picker shows its
                            // selection.
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text("Playback Speed", color = labelColor(theme))
                                        Text(
                                            text = formatRate(playbackSpeed),
                                            color = secondaryColor(theme),
                                            fontSize = 13.sp,
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = labelColor(theme),
                                    )
                                },
                                onClick = {
                                    isShowingActions = false
                                    isShowingSpeedPicker = true
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Tune Station…", color = labelColor(theme)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = labelColor(theme))
                                },
                                onClick = {
                                    isShowingActions = false
                                    isShowingTuning = true
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Bookmark Song", color = labelColor(theme)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = labelColor(theme))
                                },
                                onClick = {
                                    isShowingActions = false
                                    haptics.light()
                                    store.send(AmphoraStore.Intent.BookmarkCurrentSong)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Bookmark Artist", color = labelColor(theme)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = labelColor(theme))
                                },
                                onClick = {
                                    isShowingActions = false
                                    haptics.light()
                                    store.send(AmphoraStore.Intent.BookmarkCurrentArtist)
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Hide This Song", color = labelColor(theme)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.HearingDisabled, contentDescription = null, tint = labelColor(theme))
                                },
                                onClick = {
                                    isShowingActions = false
                                    haptics.light()
                                    store.send(AmphoraStore.Intent.SleepCurrentTrack)
                                },
                            )
                        }
                    }
                }
                Text(
                    text = store.currentStation?.name ?: "Now Playing",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryColor(theme),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                // The lyrics toggle lives in the player's dock now (the
                // iOS `PlayerDock`), so the toolbar stays ellipsis +
                // Done — the way iOS's does.
                TextButton(
                    onClick = {
                        // "Done": the cover flies back to the mini
                        // player before the sheet goes away, so it lands
                        // exactly where the pill's cover is (iOS's
                        // `dismissPlayer`).
                        val controller = flightController
                        val canFlyBack = controller != null &&
                            controller.coordinator.enabled &&
                            controller.state == CoverFlightState.Settled &&
                            !isShowingLyrics &&
                            !isShowingQueue &&
                            controller.originFrame?.isUsable == true
                        if (canFlyBack) {
                            scope.launch {
                                controller.flyBack()
                                onDismiss()
                            }
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier.padding(end = 4.dp),
                ) {
                    Text("Done", color = theme.accentText)
                }
            }

            val current = track
            if (current == null) {
                NothingPlaying()
            } else {
                // One fixed stack (the iOS's ScrollView + VStack): the
                // flexible region — the artwork, the lyrics panel or the
                // queue panel, one at a time — and the controls below it
                // as siblings. The controls never move independently of
                // the region, and the region never takes height from the
                // controls (the iOS's fixed-stack property).
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    // The controls' own height, measured: the lyrics
                    // panel takes exactly the room the controls leave
                    // (the iOS's flexible region). The track's header
                    // is measured apart, because the lyrics mode hides
                    // it — the room it takes belongs to the panel.
                    var controlsHeight by remember { mutableStateOf(0) }
                    var headerHeight by remember { mutableStateOf(0) }
                    val density = LocalDensity.current
                    val lyricsHeight = with(density) {
                        val chrome = controlsHeight.toDp() -
                            if (region == PlayerRegion.Lyrics) 0.dp else headerHeight.toDp()
                        (maxHeight - chrome - 20.dp).coerceAtLeast(180.dp)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        // The flexible region (the iOS's `mainRegion`):
                        // the artwork, the lyrics or the queue — one at
                        // a time, swapping in place on the iOS's panel
                        // curve: the panels rise from the bottom while
                        // the artwork sinks away.
                        AnimatedContent(
                            targetState = region,
                            transitionSpec = {
                                val fadeRide = tween<Float>(
                                    durationMillis = PlayerPanel.ANIMATION_MS,
                                    easing = PlayerPanel.Easing,
                                )
                                val slideRide = tween<IntOffset>(
                                    durationMillis = PlayerPanel.ANIMATION_MS,
                                    easing = PlayerPanel.Easing,
                                )
                                val panelIn = slideInVertically(animationSpec = slideRide) { it } +
                                    fadeIn(animationSpec = fadeRide)
                                val panelOut = slideOutVertically(animationSpec = slideRide) { it } +
                                    fadeOut(animationSpec = fadeRide)
                                val artworkIn = scaleIn(
                                    initialScale = PlayerPanel.ARTWORK_SCALE,
                                    animationSpec = fadeRide,
                                ) + fadeIn(animationSpec = fadeRide)
                                val artworkOut = scaleOut(
                                    targetScale = PlayerPanel.ARTWORK_SCALE,
                                    animationSpec = fadeRide,
                                ) + fadeOut(animationSpec = fadeRide)
                                val transform = if (targetState == PlayerRegion.Artwork) {
                                    // The cover comes back: it scales up
                                    // from 96 % while the panel sinks.
                                    artworkIn togetherWith panelOut
                                } else {
                                    // A panel takes the cover's place: it
                                    // rises from the bottom while the
                                    // cover sinks away.
                                    panelIn togetherWith artworkOut
                                }
                                // The region's height changes with the
                                // content — the iOS reflows the controls
                                // at once, so the size jumps too.
                                transform.using(
                                    SizeTransform(
                                        clip = false,
                                        sizeAnimationSpec = { _, _ -> snap<IntSize>() },
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = "main-region",
                        ) { showing ->
                            when (showing) {
                                PlayerRegion.Artwork -> Artwork(
                                    store = store,
                                    track = current,
                                    flight = flightController,
                                    isPlaying = playing,
                                    onSkip = {
                                        store.send(AmphoraStore.Intent.SkipToNext)
                                    },
                                    onCollapse = {
                                        // The artwork collapses into the
                                        // queue panel (the iOS `sleeveGesture`).
                                        isShowingQueue = true
                                        isShowingLyrics = false
                                    },
                                )

                                PlayerRegion.Lyrics -> Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(lyricsHeight),
                                ) {
                                    LyricsPanel(
                                        store = store,
                                        onUserInteraction = { noteLyricsInteraction() },
                                    )
                                }

                                PlayerRegion.Queue -> PlayerQueuePanel(
                                    store = store,
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                        }
                        // Everything below the region: the track's header,
                        // the route, the scrubber, the transport and the
                        // dock. It fades as one group when the cover flies
                        // back (the iOS's group under `mainRegion`).
                        Column(
                            modifier = Modifier
                                .onSizeChanged { controlsHeight = it.height }
                                .graphicsLayer { alpha = chromeAlpha },
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            // The track's header — the words take its
                            // place in the lyrics mode (the iOS hides it
                            // there).
                            if (region != PlayerRegion.Lyrics) {
                                TrackHeader(
                                    store = store,
                                    track = current,
                                    modifier = Modifier.onSizeChanged {
                                        headerHeight = it.height
                                    },
                                )
                            }
                            // "Car Audio" — where the audio is actually going,
                            // whenever that is not the phone's own speaker (the
                            // iOS route indicator). It stays on screen in the
                            // lyrics mode too: in the iOS the route indicator
                            // is a sibling of the flexible region, not part
                            // of it.
                            RouteIndicator(store)
                            // A live stream has no timeline — a dead
                            // zero-length scrubber would only look broken. The
                            // LIVE badge takes its place (in PlayerControls).
                            if (!current.isRadio) {
                                LyricsChrome(visible = lyricsControlsVisible) {
                                    Scrubber(
                                        store = store,
                                        onOpenLyrics = {
                                            isShowingLyrics = true
                                            isShowingQueue = false
                                        },
                                        // The panel shows the words already,
                                        // so the sung-line strip would only
                                        // repeat them.
                                        showsLyricStrip = region != PlayerRegion.Lyrics,
                                    )
                                }
                            }
                            LyricsChrome(visible = lyricsControlsVisible) {
                                PlayerControls(
                                    store = store,
                                    track = current,
                                    playing = playing,
                                    haptics = haptics,
                                    draftVolume = draftVolume,
                                    onVolumeLive = { draftVolume = it },
                                    onVolumeSettled = { live ->
                                        store.send(AmphoraStore.Intent.SetPlaybackVolume(live))
                                        draftVolume = null
                                    },
                                )
                            }
                            PlayerDock(
                                isShowingLyrics = isShowingLyrics,
                                isShowingQueue = isShowingQueue,
                                showsLyrics = showsLyricsToggle,
                                showsQueue = !current.isRadio,
                                sleepTimerLabel = if (store.sleepTimer.isOff) null else store.sleepTimerLabel,
                                onToggleLyrics = {
                                    isShowingLyrics = !isShowingLyrics
                                    if (isShowingLyrics) isShowingQueue = false
                                },
                                onToggleQueue = {
                                    isShowingQueue = !isShowingQueue
                                    if (isShowingQueue) isShowingLyrics = false
                                },
                                onSleepTimer = { isShowingSleepTimer = true },
                                modifier = Modifier.padding(bottom = 16.dp),
                            )
                            Confirmation(store)
                            if (errorMessage != null) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    fontSize = 13.sp,
                                    color = Color(0xFFFFD60A),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isShowingTuning) {
        val theme = Theme.tokens()
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { isShowingTuning = false },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            ),
            containerColor = theme.background,
        ) {
            TuneStationSheet(store = store, station = null, onDismiss = { isShowingTuning = false })
        }
    }
    if (isShowingSleepTimer) {
        val theme = Theme.tokens()
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { isShowingSleepTimer = false },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            ),
            containerColor = theme.background,
        ) {
            SleepTimerSheet(store = store, onDismiss = { isShowingSleepTimer = false })
        }
    }
    if (isShowingStats) {
        val theme = Theme.tokens()
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { isShowingStats = false },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            ),
            containerColor = theme.background,
        ) {
            TrackStatsSheet(store = store, onDismiss = { isShowingStats = false })
        }
    }
    if (isShowingSpeedPicker) {
        val theme = Theme.tokens()
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { isShowingSpeedPicker = false },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            ),
            containerColor = theme.background,
        ) {
            PlaybackSpeedSheet(
                current = playbackSpeed,
                onSelect = { rate ->
                    store.send(AmphoraStore.Intent.SetPlaybackRate(rate))
                    isShowingSpeedPicker = false
                },
                onDismiss = { isShowingSpeedPicker = false },
            )
        }
    }
}

/** The rates iOS offers, in order — the same seven steps. */
private val PLAYBACK_RATES = dev.personal.amphora.player.PlaybackSpeed.rates

/** The rate as the user reads it: "1×", "1.25×". */
private fun formatRate(rate: Float): String =
    dev.personal.amphora.player.PlaybackSpeed.label(rate)

/**
 * The playback-speed picker (iOS's `Playback Speed` Picker inside the
 * actions menu): the seven rates, the current one marked. The speed
 * takes effect at once — the song keeps playing while the sheet is
 * open — and it is remembered across launches.
 */
@Composable
private fun PlaybackSpeedSheet(
    current: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = Theme.tokens()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(
            text = "Playback Speed",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = labelColor(theme),
        )
        PLAYBACK_RATES.forEach { rate ->
            val selected = current == rate
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(rate) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected,
                    onClick = { onSelect(rate) },
                    colors = androidx.compose.material3.RadioButtonDefaults.colors(
                        selectedColor = theme.accent,
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatRate(rate),
                    fontSize = 16.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = labelColor(theme),
                )
            }
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text("Done", color = theme.accentText)
        }
    }
}

// MARK: Artwork + header

/** The flexible square: grows with the space left over and yields it
 *  again when the controls need room — the Apple-Music artwork. The
 *  port sizes it to the width (see the header's port deltas). A radio
 *  stream shows the identified song's cover when there is one, else the
 *  generated station tile (at cover size a tiny favicon is worse than
 *  the tile, so the tile wins unless the station really has a big
 *  logo). */
@Composable
private fun Artwork(
    store: AmphoraStore,
    track: Track,
    flight: CoverFlightController?,
    isPlaying: Boolean,
    onSkip: () -> Unit,
    onCollapse: () -> Unit,
) {
    val palette = ArtworkThemeController.colors
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    // The flight's transform: where the cover sits and how big it is,
    // relative to its own place in the player.
    val transform = flight?.transform ?: CoverFlightTransform()
    // The corner radius the cover wears at this point of the flight:
    // the pill's radius at the start, the player's at the end, and the
    // cover's own radius is divided by the flight's scale — the
    // rendered radius is then the one the pill and the player use, at
    // every point of the flight.
    val pillRadius = with(density) { (Theme.radiusS + 2.dp).toPx() }
    val fullRadius = with(density) { Theme.radiusArtwork.toPx() }
    val cornerRadius = with(density) {
        (flight?.cornerRadius(pillRadius, fullRadius) ?: fullRadius).toDp()
    }

    // The sleeve (iOS's `artwork(for:)`): the cover follows the finger
    // at a third of its travel, shrinks a touch while it is held, and
    // settles twelve percent smaller while the music is paused.
    val dragTarget = remember { mutableStateOf(Offset.Zero) }
    val follow by animateOffsetAsState(
        targetValue = dragTarget.value,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "sleeve-follow",
    )
    val isFlying = flight != null && flight.state != CoverFlightState.Settled
    val restScale by animateFloatAsState(
        targetValue = PlayerSleeve.scale(isPlaying = isPlaying, isFlying = isFlying),
        animationSpec = tween(
            durationMillis = PlayerSleeve.SLEEVE_ANIMATION_MS,
            easing = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f),
        ),
        label = "sleeve-rest",
    )
    val heldScale by animateFloatAsState(
        targetValue = if (dragTarget.value == Offset.Zero) 1f else PlayerSleeve.HELD_SCALE,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "sleeve-held",
    )

    val framed: Modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 28.dp)
        .aspectRatio(1f)
        // The sleeve rides inside the flight's layer, so the two never
        // fight over the cover's size.
        .graphicsLayer {
            scaleX = restScale * heldScale
            scaleY = restScale * heldScale
            translationX = follow.x
            translationY = follow.y
        }
        // The flight rides outside the sleeve's transforms, so the two
        // never fight over the cover's size. The layer is outside the
        // shadows on purpose: the shadow travels with the cover.
        .graphicsLayer {
            scaleX = transform.scale
            scaleY = transform.scale
            translationX = transform.dx
            translationY = transform.dy
            alpha = flight?.opacity ?: 1f
        }
        .shadow(
            elevation = 24.dp,
            shape = RoundedCornerShape(Theme.radiusArtwork),
            ambientColor = Color.Black.copy(alpha = 0.45f),
            spotColor = Color.Black.copy(alpha = 0.45f),
        )
        .shadow(
            elevation = 40.dp,
            shape = RoundedCornerShape(Theme.radiusArtwork),
            ambientColor = palette.accent.asColor().copy(alpha = 0.18f),
            spotColor = palette.accent.asColor().copy(alpha = 0.18f),
        )
        // The probe that reports this cover's place on screen: the
        // flight measures the mini player's cover and this one in the
        // same space (screen coordinates), so the two can be compared.
        .then(
            if (flight == null) {
                Modifier
            } else {
                Modifier.onGloballyPositioned { coordinates ->
                    flight.coordinator.reportPlayerCover(coordinates.screenRect())
                }
            },
        )
        // The sleeve's gestures (the iOS `sleeveGesture`): a leftward
        // fling skips to the next track; a downward drag collapses the
        // artwork into the queue panel. Both are radio-aware — a live
        // stream has no next track and no queue.
        .pointerInput(track.isRadio) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var horizontal = 0f
                var vertical = 0f
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.changedToUpIgnoreConsumed()) {
                        when (PlayerSleeve.action(horizontal, vertical, track.isRadio)) {
                            PlayerSleeve.Action.Skip -> {
                                haptics.medium()
                                onSkip()
                            }

                            PlayerSleeve.Action.Collapse -> {
                                haptics.light()
                                onCollapse()
                            }

                            PlayerSleeve.Action.None -> Unit
                        }
                        dragTarget.value = Offset.Zero
                        break
                    }
                    val delta = change.positionChange()
                    if (delta != Offset.Zero) {
                        horizontal += delta.x
                        vertical += delta.y
                        val travel = kotlin.math.hypot(horizontal, vertical)
                        if (travel >= PlayerSleeve.MINIMUM_DISTANCE) {
                            // The sleeve has claimed the drag: the
                            // cover follows the finger, and the
                            // player's scroll does not.
                            change.consume()
                            val follow = PlayerSleeve.follow(horizontal, vertical)
                            dragTarget.value = Offset(follow.x, follow.y)
                        }
                    }
                }
            }
        }
    if (track.isRadio) {
        val songArtwork = store.radioSongArtwork
        if (songArtwork != null) {
            CachedArtwork(
                urlString = songArtwork.largeArtworkURL,
                cornerRadius = cornerRadius,
                modifier = framed,
            )
        } else {
            RadioStationArtwork(
                stationName = track.title,
                faviconURL = track.artworkUrl,
                cornerRadius = cornerRadius,
                minimumArtworkPixels = 200,
                modifier = framed,
            )
        }
    } else {
        CachedArtwork(
            urlString = track.artworkUrl,
            cornerRadius = cornerRadius,
            modifier = framed,
        )
    }
}

/**
 * Apple-Music-style block: left-aligned title, artist in the artwork
 * accent, album beneath, and the stream quality as a matte chip on the
 * trailing edge.
 *
 * A radio station's identified song takes the header: the stream is
 * still what plays, but the song is what the user cares about — the
 * station stays visible beneath it ("on <station>").
 */
@Composable
private fun TrackHeader(
    store: AmphoraStore,
    track: Track,
    modifier: Modifier = Modifier,
) {
    val palette = ArtworkThemeController.colors
    // A radio stream's identified song owns the header.
    val song = if (track.isRadio) store.radioNowPlaying else null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = song?.title ?: track.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
            )
            if (song?.artist != null) {
                Text(
                    text = song.artist.orEmpty(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.accent.asColor().copy(alpha = 0.9f),
                    maxLines = 1,
                )
            } else if (song == null) {
                // No song identified — the stream's own caption.
                Text(
                    text = track.artist,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.accent.asColor().copy(alpha = 0.9f),
                    maxLines = 1,
                )
            }
            if (!track.isRadio && track.album.isNotEmpty()) {
                Text(
                    text = track.album,
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.55f),
                    maxLines = 1,
                )
            }
            // The station the track came from (AGENTS.md's Now Playing
            // list: artwork, title, artist, station, progress, skips).
            // A radio stream's title *is* the station name — the line
            // appears only once a song is identified, as
            // "on <station>".
            if (track.isRadio) {
                if (song != null) {
                    store.currentRadioStation?.name?.let { stationName ->
                        Text(
                            text = "on $stationName",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            modifier = Modifier.semantics {
                                contentDescription = "Playing on $stationName"
                            },
                        )
                    }
                }
            } else {
                store.currentStation?.name?.let { stationName ->
                    Text(
                        text = stationName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        modifier = Modifier.semantics {
                            contentDescription = "Playing on $stationName"
                        },
                    )
                }
            }
        }
        QualityChip(track)
    }
}

/** e.g. "128 kbps · MP3" — the variant the player actually streams
 *  (`Track.preferredVariant`, always the best the account offers). */
@Composable
private fun QualityChip(track: Track) {
    val palette = ArtworkThemeController.colors
    val variant = track.preferredVariant ?: return
    val encoding = when (variant.encoding.lowercase()) {
        "mp3" -> "MP3"
        "aacplus" -> "AAC+"
        "aac" -> "AAC"
        else -> variant.encoding.uppercase()
    }
    val quality = "${variant.bitrate} kbps · $encoding"
    Text(
        text = quality,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.accent.asColor(),
        modifier = Modifier
            .background(
                Theme.tokens().playerSurface,
                RoundedCornerShape(50),
            )
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .semantics { contentDescription = "Audio quality $quality" },
    )
}

// MARK: Scrubber

/**
 * The player's chrome in the lyrics mode: it fades away after five
 * seconds of stillness (the iOS `lyricsControlsVisible`) and stops
 * taking touches while it is gone.
 */
@Composable
private fun LyricsChrome(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = EaseInOut),
        label = "lyrics-chrome",
    )
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .then(
                if (visible) {
                    Modifier
                } else {
                    // The faded chrome takes no touches (the iOS
                    // `allowsHitTesting`).
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes
                                    .forEach { it.consume() }
                            }
                        }
                    }
                },
            ),
    ) {
        content()
    }
}

/** The scrubber + the elapsed/duration labels (monospaced digits). */
@Composable
private fun Scrubber(
    store: AmphoraStore,
    onOpenLyrics: () -> Unit,
    showsLyricStrip: Boolean = true,
) {
    val palette = ArtworkThemeController.colors
    val elapsed by store.player.elapsed.collectAsState()
    val duration by store.player.duration.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // BitChord's strip: the sung line rides above the scrubber
        // while the lyrics panel is closed — tapping it opens the
        // lyrics. Nothing renders while there are no lyrics. The
        // lyrics panel shows the words already, so the strip stays
        // out of the way there.
        if (showsLyricStrip) {
            CurrentLyricStrip(store = store, onOpenLyrics = onOpenLyrics)
        }
        PlayerScrubber(
            elapsed = elapsed,
            duration = duration,
            accent = palette.accent.asColor(),
            onSeek = { store.player.seek(to = it) },
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = TimeFormat.string(elapsed),
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.6f),
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = TimeFormat.string(duration),
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.6f),
            )
        }
    }
}

// MARK: Controls

/**
 * Everything below the artwork: ad badge, LIVE badge + identify status,
 * skip-limit badge, transport, volume, feedback, up next.
 */
@Composable
private fun PlayerControls(
    store: AmphoraStore,
    track: Track,
    playing: Boolean,
    haptics: dev.personal.amphora.support.Haptics,
    draftVolume: Float?,
    onVolumeLive: (Float) -> Unit,
    onVolumeSettled: (Float) -> Unit,
) {
    val skipLimitReached = store.isSkipLimitReached

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (track.isAdvertisement) {
            // pydora's player prints "Advertisement" — the slot is
            // labeled, unratable and unskippable by protocol.
            AdBadge()
        }
        if (track.isRadio) {
            // The song identification beside the LIVE badge (the
            // counterpart of the advertisement badge: it says what the
            // slot is).
            RadioIdentifyStatus(store, haptics)
        }
        if (skipLimitReached) {
            SkipLimitBadge(store)
        }
        Transport(
            store = store,
            track = track,
            playing = playing,
            haptics = haptics,
        )
        VolumeControl(
            store = store,
            draftVolume = draftVolume,
            onLive = onVolumeLive,
            onSettled = onVolumeSettled,
        )
        if (!track.isAdvertisement && !track.isRadio) {
            // A radio stream is not a song: there is nothing to rate —
            // the thumbs would fire at a synthetic `radio.<uuid>` token.
            FeedbackBar(store = store, accent = ArtworkThemeController.colors.accent.asColor())
        }
    }
}

@Composable
private fun AdBadge() {
    Text(
        text = "ADVERTISEMENT",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 3.sp,
        color = Color(0xFFFFD60A),
        modifier = Modifier
            .background(Color(0xFFFFD60A).copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Pandora's daily skip limit stopped the playlist for this station.
 *  The badge says why no more tracks are coming — the server refuses
 *  to hand them out until the limit resets. */
@Composable
private fun SkipLimitBadge(store: AmphoraStore) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "SKIP LIMIT",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            color = Color(0xFFFFD60A),
            modifier = Modifier
                .background(Color(0xFFFFD60A).copy(alpha = 0.12f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Text(
            text = store.skipLimitMessage,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The LIVE indicator of a radio stream: a pulsing dot next to the
 * word, in the same capsule language as the advertisement badge. It
 * replaces the scrubber — a live stream has no length, so a progress
 * bar over nothing would read as a broken control.
 */
@Composable
private fun LiveBadge() {
    val pulse = rememberInfiniteTransition(label = "live-pulse")
    val dotOpacity by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "live-dot",
    )
    Row(
        modifier = Modifier
            .background(Theme.tokens().playerSurface, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Live radio stream"
            },
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .graphicsLayer { alpha = dotOpacity }
                .background(Color(0xFFFF3B30), CircleShape),
        )
        Text(
            text = "LIVE",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = Color.White.copy(alpha = 0.6f),
        )
    }
}

/**
 * The song identification beside the LIVE badge: a spinner while the
 * first announcement is awaited, an honest note when the station
 * announces nothing, and the Identify affordance in the meantime
 * (AGENTS.md: honest states). An identified song needs nothing here —
 * it is in the header and the artwork.
 */
@Composable
private fun RadioIdentifyStatus(
    store: AmphoraStore,
    haptics: dev.personal.amphora.support.Haptics,
) {
    val theme = Theme.tokens()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiveBadge()
        when (store.radioIdentification) {
            dev.personal.amphora.store.RadioIdentification.identifying -> {
                // Tappable: a fresh probe connection often carries the
                // current title within the first metadata interval.
                // The 48 dp box around the pill is the touch target
                // (AGENTS.md's accessibility floor); the pill itself
                // keeps its iOS size.
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptics.light()
                            store.send(AmphoraStore.Intent.IdentifyRadioSong)
                        }
                        .semantics { contentDescription = "Identify the current song" },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier
                            .background(theme.playerSurface, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = Color.White.copy(alpha = 0.55f),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Identify",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = theme.accent,
                        )
                    }
                }
            }
            dev.personal.amphora.store.RadioIdentification.stationAnnouncesNothing -> {
                Text(
                    text = "No song announcements",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }
            dev.personal.amphora.store.RadioIdentification.identified -> {
                if (store.isIdentifyingRadioSong) {
                    Row(
                        modifier = Modifier
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = Color.White.copy(alpha = 0.55f),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Looking up artwork…",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f),
                        )
                    }
                }
            }
            dev.personal.amphora.store.RadioIdentification.inactive -> Unit
        }
    }
}

/**
 * The transport: matched side glyphs around the main play/pause, which
 * sits in the accent-filled circle the mini player and the Home hero
 * already use.
 *
 * A live radio stream has no timeline: the back-15 button is gone
 * (there is nowhere to go back to) and the trailing button stops the
 * stream instead of skipping it.
 */
@Composable
private fun Transport(
    store: AmphoraStore,
    track: Track,
    playing: Boolean,
    haptics: dev.personal.amphora.support.Haptics,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!track.isRadio) {
            PressableIconButton(
                label = "Back 15 seconds",
                onClick = {
                    haptics.light()
                    store.player.skipBackward(by = 15.0)
                },
                modifier = Modifier.size(56.dp),
            ) {
                TransportGlyph(
                    kind = TransportGlyphKind.back15,
                    size = 27.dp,
                    color = Color.White,
                )
            }
        }
        Box(
            modifier = Modifier.size(width = 92.dp, height = 76.dp),
            contentAlignment = Alignment.Center,
        ) {
            PressableIconButton(
                label = if (playing) "Pause" else "Play",
                onClick = {
                    haptics.light()
                    store.send(AmphoraStore.Intent.TogglePlayback)
                },
            ) {
                Crossfade(
                    targetState = playing,
                    animationSpec = tween(durationMillis = 250),
                    label = "transport-glyph",
                ) { state ->
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                ambientColor = ArtworkThemeController.colors.accent
                                    .asColor().copy(alpha = 0.30f),
                                spotColor = ArtworkThemeController.colors.accent
                                    .asColor().copy(alpha = 0.30f),
                            )
                            .background(Theme.tokens().accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        TransportGlyph(
                            kind = if (state) TransportGlyphKind.pause else TransportGlyphKind.play,
                            size = 32.dp,
                            color = Theme.tokens().accentGlyph,
                        )
                    }
                }
            }
        }
        PressableIconButton(
            label = if (track.isRadio) "Stop radio" else "Next track",
            onClick = {
                haptics.medium()
                if (track.isRadio) {
                    store.send(AmphoraStore.Intent.StopRadio)
                } else {
                    store.send(AmphoraStore.Intent.SkipToNext)
                }
            },
            modifier = Modifier.size(56.dp),
        ) {
            TransportGlyph(
                kind = if (track.isRadio) TransportGlyphKind.stop else TransportGlyphKind.next,
                size = 27.dp,
                color = Color.White,
            )
        }
    }
}

/**
 * The app's playback volume. `Player.volume` scales what Amphora
 * outputs — the phone's own system volume is untouched, so this slider
 * never fights the hardware buttons. The level moves live while the
 * finger is down and is written to disk once, when the drag ends —
 * saving on every frame would hammer the file system for nothing.
 */
@Composable
private fun VolumeControl(
    store: AmphoraStore,
    draftVolume: Float?,
    onLive: (Float) -> Unit,
    onSettled: (Float) -> Unit,
) {
    val palette = ArtworkThemeController.colors
    val volume by store.player.volume.collectAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(16.dp),
        )
        Slider(
            value = draftVolume ?: volume,
            onValueChange = { onLive(it) },
            onValueChangeFinished = {
                onSettled(draftVolume ?: volume)
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                activeTrackColor = palette.accent.asColor(),
                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                thumbColor = Color.White,
            ),
            modifier = Modifier
                .weight(1f)
                .semantics {
                    contentDescription = "Volume"
                    // TalkBack announces the level as a percentage so
                    // the slider is usable without seeing the thumb.
                    stateDescription = "${((draftVolume ?: volume) * 100).toInt()} percent"
                },
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(16.dp),
        )
    }
}


/**
 * "Car Audio" — where the audio is actually going, whenever that is not
 * the phone's own speaker (the iOS `routeIndicator`). Shows the user
 * that the handover to the external output really happened instead of
 * leaving the music silent on the device.
 */
@Composable
private fun RouteIndicator(store: AmphoraStore) {
    val route by store.player.outputRouteName.collectAsState()
    val name = route ?: return
    val theme = Theme.tokens()
    Row(
        modifier = Modifier
            .background(theme.playerSurface, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { contentDescription = "Playing on $name" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = theme.accentText,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = name,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.accentText,
        )
    }
}

/** A short, self-dismissing confirmation ("Tuned to …"). */
@Composable
private fun Confirmation(store: AmphoraStore) {
    val message = store.confirmationMessage ?: return
    Text(
        text = message,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        modifier = Modifier
            .background(Theme.tokens().playerSurface, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** iOS ContentUnavailableView — "Nothing playing". */
@Composable
private fun NothingPlaying() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(44.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Nothing playing",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Pick a station to start listening.",
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
        )
    }
}
