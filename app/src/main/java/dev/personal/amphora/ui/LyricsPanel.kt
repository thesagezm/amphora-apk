//
//  LyricsPanel.kt
//  app
//
//  Port of Amphora/UI/LyricsPanel.swift — lyrics in the full player.
//  Synchronised lines scroll with playback and seek on tap; the sung
//  line is BitChord's swept line (the wavefront crossing word by
//  word) and the lines around it fall off in opacity and blur; plain
//  lyrics scroll freely; the unavailable case offers a retry. All
//  state comes from `AmphoraStore` — the view holds no fetching or
//  business logic.
//
//  Port deltas (documented per AGENTS.md):
//  - SF Symbols mapping: globe → Public, character.bubble → Translate,
//    clock → Schedule, text.quote → FormatQuote.
//  - `.bordered` + `.tint(accent)` becomes a rounded Button with a
//    matte accent wash (the app's button language).
//  - `ScrollViewReader.scrollTo(_, anchor: .center)` becomes
//    `animateScrollToItem` on the active line (the LazyColumn centers
//    approximately; the highlight itself is exact).
//  - The iOS scroll settles over 400 ms on the curve 0.41, 0, 0.12,
//    0.99; Compose's `animateScrollToItem` takes no animation spec, so
//    the list's own settle carries the movement.
//  - The iOS drag gesture reports every movement; Compose reports the
//    drag's start and end, so the browse timer starts when the finger
//    lifts (five seconds after the last movement, as in iOS).
//  - The iOS `.ultraThinMaterial` disc becomes the player's own frosted
//    surface (`Theme.tokens().playerSurface`).
//

package dev.personal.amphora.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.amphora.store.AmphoraStore
import dev.personal.amphora.store.ArtworkThemeController
import dev.personal.amphora.support.rememberHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pandoracore.Lyrics
import pandoracore.LyricLine
import kotlin.math.abs

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun LyricsPanel(
    store: AmphoraStore,
    onUserInteraction: () -> Unit = {},
) {
    val lyrics = store.lyrics
    val palette = ArtworkThemeController.colors
    var isShowingOffset by remember { mutableStateOf(false) }
    // BitChord's sub-line toggles: the romanization and the English
    // translation are readable on demand and hideable again — the
    // discs above the panel carry both states.
    var isRomanizationVisible by remember { mutableStateOf(true) }
    var isTranslationVisible by remember { mutableStateOf(true) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Any touch in the panel counts as the reader being here
            // (the iOS `onUserInteraction`): it holds the player's
            // chrome up and restarts the idle clock.
            .pointerInput(onUserInteraction) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onUserInteraction()
                }
            },
    ) {
        when {
            lyrics != null && !lyrics.isEmpty -> {
                Column {
                    SubLineBar(
                        store = store,
                        lyrics = lyrics,
                        accent = palette.accent.asColor(),
                        isRomanizationVisible = isRomanizationVisible,
                        onToggleRomanization = { isRomanizationVisible = !isRomanizationVisible },
                        isTranslationVisible = isTranslationVisible,
                        onToggleTranslation = { isTranslationVisible = !isTranslationVisible },
                        onShowOffset = { isShowingOffset = true },
                    )
                    PanelContent(
                        store = store,
                        lyrics = lyrics,
                        accent = palette.accent.asColor(),
                        isRomanizationVisible = isRomanizationVisible,
                        isTranslationVisible = isTranslationVisible,
                    )
                }
            }
            store.isLoadingLyrics -> Loading()
            else -> Unavailable(store)
        }
    }
    if (isShowingOffset) {
        val theme = Theme.tokens()
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { isShowingOffset = false },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            ),
            containerColor = theme.background,
        ) {
            LyricsOffsetSheet(store = store, onDismiss = { isShowingOffset = false })
        }
    }
}

@Composable
private fun PanelContent(
    store: AmphoraStore,
    lyrics: Lyrics,
    accent: Color,
    isRomanizationVisible: Boolean,
    isTranslationVisible: Boolean,
) {
    val showsTranslation = SubLineDiscs.isTranslationShown(
        store.lyricsTranslationState,
        isTranslationVisible,
    )
    when {
        lyrics.isSynced -> SyncedLyrics(
            store = store,
            lyrics = lyrics,
            accent = accent,
            isRomanizationVisible = isRomanizationVisible,
            isTranslationVisible = showsTranslation,
        )
        !lyrics.plainText.isNullOrEmpty() ->
            PlainLyrics(
                plain = lyrics.plainText!!,
                translation = lyrics.plainTranslation,
                isTranslationVisible = showsTranslation,
            )
        lyrics.instrumental -> Instrumental()
        else -> Unavailable(store)
    }
}

/**
 * Un-synchronised lyrics: the original words, with the English
 * translation underneath once it has been fetched — toggleable like
 * the synced sub-lines.
 */
@Composable
private fun PlainLyrics(
    plain: String,
    translation: String?,
    isTranslationVisible: Boolean,
) {
    val theme = Theme.tokens()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = plain,
            fontSize = 20.sp,
            color = secondaryColor(theme),
            lineHeight = 26.sp,
        )
        AnimatedVisibility(
            visible = isTranslationVisible && !translation.isNullOrEmpty(),
            enter = subLineEnter(),
            exit = subLineExit(),
        ) {
            androidx.compose.material3.HorizontalDivider(
                color = secondaryColor(theme).copy(alpha = 0.3f),
                modifier = Modifier.padding(vertical = 2.dp),
            )
            Text(
                text = translation.orEmpty(),
                fontSize = 20.sp,
                color = labelColor(theme),
                lineHeight = 26.sp,
            )
        }
    }
}

/**
 * Synchronised lines: the active line is highlighted and kept
 * centred; tapping a line seeks to its start.
 *
 * The scroll is BitChord's engine: it runs *ahead* of the song (to
 * the line that will sing within the lead window, so the scroll lands
 * as the line begins), and a drag stands it down — the reader can
 * browse anywhere, and the panel resumes to the live line five
 * seconds after the last drag.
 */
@Composable
private fun SyncedLyrics(
    store: AmphoraStore,
    lyrics: Lyrics,
    accent: Color,
    isRomanizationVisible: Boolean,
    isTranslationVisible: Boolean,
) {
    val theme = Theme.tokens()
    val haptics = rememberHaptics()
    // The lyrics clock: the interpolated playhead plus the user's
    // timing offset. The offset rides the lyrics only — the audio is
    // never touched (iOS's `LyricClock`).
    val clock = rememberLyricClock(store)
    val activeIndexState = rememberActiveLyricLine(clock, lyrics)
    val activeIndex by activeIndexState
    // The run-up: the line the panel scrolls to.
    val leadIndexState = rememberLeadLyricLine(clock, lyrics)
    val leadIndex by leadIndexState
    val listState = rememberLazyListState()
    // The rows: the lines of words, with the long instrumental gaps
    // between them drawn as their own rows (iOS's `lyricElements`).
    val elements = remember(lyrics) { LyricElements.elements(lyrics) }
    // The list's rows are not the song's lines — a gap takes a row of
    // its own — so the scroll needs the mapping between them.
    val rowOfLine = remember(elements) {
        elements.mapIndexedNotNull { row, element ->
            (element as? LyricElement.Line)?.let { it.index to row }
        }.toMap()
    }
    val scope = rememberCoroutineScope()
    // Drag-to-browse: the auto-scroll stands down while the reader is
    // in control.
    var isBrowsing by remember { mutableStateOf(false) }
    // The owned resume job — cancelled and replaced on every drag.
    val browseResume = remember { mutableStateOf<Job?>(null) }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()

    // The run-up scroll: the panel moves to the line that will sing
    // within the lead window — unless the reader is browsing.
    LaunchedEffect(leadIndex) {
        if (isBrowsing) return@LaunchedEffect
        val index = leadIndex ?: return@LaunchedEffect
        val row = rowOfLine[index] ?: return@LaunchedEffect
        listState.animateScrollToCentered(row)
    }
    // Drag-to-browse: the auto-scroll pauses while the reader is in
    // control and resumes — snapping back to the live line — five
    // seconds after the last drag.
    LaunchedEffect(isDragged) {
        if (isDragged) {
            isBrowsing = true
            browseResume.value?.cancel()
            browseResume.value = null
        } else if (isBrowsing) {
            browseResume.value?.cancel()
            browseResume.value = scope.launch {
                delay(LyricScroll.RESUME_AFTER_MS)
                isBrowsing = false
                val live = activeIndexState.value
                val row = live?.let { rowOfLine[it] }
                if (row != null) {
                    listState.animateScrollToCentered(row)
                }
            }
        }
    }
    LaunchedEffect(lyrics) {
        // Arriving mid-track: land on the current line. A short delay
        // lets the list lay out first.
        delay(150)
        val index = activeIndexState.value
        val row = index?.let { rowOfLine[it] }
        if (row != null) {
            listState.scrollToItem(row)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 100.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        itemsIndexed(elements, key = { _, element -> element.id }) { _, element ->
            when (element) {
                is LyricElement.Gap -> {
                    // The instrumental break: three dots that fill as
                    // the window passes.
                    GapDotsRow(
                        start = element.start,
                        end = element.end,
                        clock = clock,
                        accent = accent,
                    )
                }
                is LyricElement.Line -> {
                    val index = element.index
                    val line = lyrics.lines[index]
                    val isActive = index == activeIndex
                    // BitChord's falloff from the sung line — static per
                    // row, so a distant line renders once and never
                    // again until the distance changes. Alphas and blurs
                    // from the iOS table.
                    val distance = activeIndex?.let { abs(it - index) }
                    val falloffAlpha = LyricFalloff.alpha(distance, isActive)
                    val falloffBlur = LyricFalloff.blur(distance, isActive)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = falloffAlpha }
                            .then(
                                if (falloffBlur > 0f) {
                                    Modifier.blur(falloffBlur.dp)
                                } else {
                                    Modifier
                                },
                            )
                            .clickable {
                                haptics.light()
                                // A seek ends the browse: the panel
                                // takes the song back and follows it
                                // from here.
                                browseResume.value?.cancel()
                                browseResume.value = null
                                isBrowsing = false
                                store.player.seek(to = line.timestamp)
                            }
                            .semantics {
                                contentDescription = "Double-tap to jump here"
                            },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // The original line: the swept line while it is
                        // sung, static text otherwise.
                        LineText(
                            isActive = isActive,
                            clock = clock,
                            line = line,
                            end = nextLineStart(lyrics, index),
                        )
                        if (!line.romanization.isNullOrEmpty()) {
                            // Non-Latin-script lyrics: the original
                            // script stays as a reference line, the
                            // romanization is the reading line the user
                            // sings along with (accent-tinted), and the
                            // English translation sits beneath both.
                            // The disc above the panel hides it again.
                            AnimatedVisibility(
                                visible = isRomanizationVisible,
                                enter = subLineEnter(),
                                exit = subLineExit(),
                            ) {
                                Text(
                                    text = line.romanization.orEmpty(),
                                    fontSize = 20.sp,
                                    fontWeight = if (isActive) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = if (isActive) {
                                        accent
                                    } else {
                                        accent.copy(alpha = 0.7f)
                                    },
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = isTranslationVisible &&
                                !line.translation.isNullOrEmpty(),
                            enter = subLineEnter(),
                            exit = subLineExit(),
                        ) {
                            Text(
                                text = line.translation.orEmpty(),
                                fontSize = 15.sp,
                                color = secondaryColor(theme).copy(alpha = 0.8f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * BitChord's instrumental-gap dots: three dots over thirds of the
 * window, each resting at a quarter opacity until its third arrives.
 *
 * The row reads the clock itself, so the per-frame fill never touches
 * anything else in the list.
 */
@Composable
private fun GapDotsRow(
    start: Double,
    end: Double,
    clock: State<Double>,
    accent: Color,
) {
    val progress = LyricElements.gapProgress(
        now = clock.value,
        start = start,
        end = end,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .semantics { contentDescription = "Instrumental break" },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until LyricElements.DOT_COUNT) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .graphicsLayer {
                        alpha = LyricElements.dotOpacity(progress, index)
                    },
            )
        }
    }
}

/**
 * Scrolls a line into the middle of the list — the iOS scroll view's
 * `.center` anchor.
 *
 * A line that has not been laid out yet is centred by its top edge;
 * the list cannot know a line's height before it draws it.
 *
 * Port delta: iOS eases the run-up over 400 ms on the curve 0.41, 0,
 * 0.12, 0.99; Compose's `animateScrollToItem` does not take an
 * animation spec, so the list's own settle carries the movement.
 */
private suspend fun LazyListState.animateScrollToCentered(index: Int) {
    val viewport = layoutInfo.viewportSize.height
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    val offset = if (item == null) {
        -(viewport / 2)
    } else {
        -(viewport / 2 - item.size / 2)
    }
    animateScrollToItem(index = index, scrollOffset = offset)
}

/**
 * BitChord's falloff from the sung line: the lines around it dim and
 * soften, so the eye lands on the line being sung.
 *
 * Pure, so it is testable without a device.
 */
object LyricFalloff {

    /** The row's opacity at its distance from the sung line. */
    fun alpha(distance: Int?, isActive: Boolean): Float = when {
        isActive -> 1f
        distance == 1 -> 0.8f
        distance == 2 -> 0.7f
        distance == 3 -> 0.58f
        distance == 4 -> 0.46f
        // Far away (or no sung line at all): the plain resting dim.
        else -> 0.35f
    }

    /** The row's blur radius at its distance from the sung line. */
    fun blur(distance: Int?, isActive: Boolean): Float = when {
        isActive -> 0f
        distance == 1 || distance == 2 -> 1f
        distance == 3 -> 1.7f
        distance == 4 -> 2.4f
        // Far away: sharp again — the blur only lives in the near field.
        else -> 0f
    }
}

/**
 * One lyric line. The sung line is BitChord's swept line — the bright
 * wavefront crossing word by word, unsung text dim beneath; every
 * other line is static text.
 */
@Composable
private fun LineText(
    isActive: Boolean,
    clock: State<Double>,
    line: LyricLine,
    end: Double,
) {
    val theme = Theme.tokens()
    if (isActive) {
        SweptLyricLine(
            clock = clock,
            text = line.text,
            words = line.words,
            start = line.timestamp,
            end = end,
            style = TextStyle(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = labelColor(theme),
            ),
            color = labelColor(theme),
        )
    } else {
        Text(
            text = line.text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Normal,
            color = labelColor(theme),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The sweep window's end: the next line's start, or a short hold for a
 * last line or a repeated timestamp (iOS's rule).
 */
internal fun nextLineStart(lyrics: Lyrics, after: Int): Double {
    val next = after + 1
    if (next < lyrics.lines.size &&
        lyrics.lines[next].timestamp > lyrics.lines[after].timestamp
    ) {
        return lyrics.lines[next].timestamp
    }
    return lyrics.lines[after].timestamp + 4
}

@Composable
private fun Loading() {
    // BitChord's skeleton: plausible lyric-width bars with a sweeping
    // highlight — honest "something is coming", and it never claims
    // "no lyrics" prematurely.
    LyricsSkeleton()
}

@Composable
private fun Instrumental() {
    val theme = Theme.tokens()
    UnavailableFrame(
        icon = {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = secondaryColor(theme))
        },
        title = "Instrumental",
        description = "This track has no words.",
        action = null,
    )
}

@Composable
private fun Unavailable(store: AmphoraStore) {
    val theme = Theme.tokens()
    UnavailableFrame(
        icon = {
            Icon(
                Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = secondaryColor(theme),
            )
        },
        title = "No lyrics",
        description = "Couldn't find lyrics for this track.",
        action = {
            Button(
                onClick = { store.send(AmphoraStore.Intent.RefreshLyrics) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Theme.tokens().surface,
                    contentColor = labelColor(theme),
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text("Retry", fontSize = 14.sp)
            }
        },
    )
}

@Composable
private fun UnavailableFrame(
    icon: @Composable () -> Unit,
    title: String,
    description: String,
    action: (@Composable () -> Unit)?,
) {
    val theme = Theme.tokens()
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        icon()
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor(theme),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            fontSize = 13.sp,
            color = secondaryColor(theme),
            textAlign = TextAlign.Center,
        )
        action?.let {
            Spacer(modifier = Modifier.height(16.dp))
            it()
        }
    }
}
