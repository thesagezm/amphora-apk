# QUEUE.md

Working memory for the Amphora-APK build pipeline. Owned by the agent.
Updated in the same commit as the work it describes.

**Working style (2026-11-15, user):** no subagents — do the research and
the implementation directly in this session. Commit fast, commit often —
small commits, one concern each, at every green unit. **Confirmation of
success is a green GitHub Actions build — do not expect feedback from the
user between units; while the GitHub build runs, move on to the next
task.** The UI must look like the iOS version
(`~/Amphora-ios/Amphora/UI/` is the design spec; read the SwiftUI file
before porting any view).

## Current Milestone

**A9** — robustness & parity pass (session-expiry soak, offline states,
accessibility, output switching, device demo checklist). **A9.1–A9.35
landed (2026-12-14): the playback-command fix + the silence-proofing
+ the diagnostics playback line + the gate's regression test + the
engine-recovery path + the playback-surface accessibility pass + the
offline-state path + the session-expiry soak + the output-route
awareness** — the MediaController's connection gate was never
completed, so every play/pause/enqueue command waited forever and no
audio ever reached ExoPlayer (reported by the user: both radio and
Pandora stations fetched fine, but tapping play did nothing); a startup
watchdog and a command-error guard now turn any future silent no-start
into a visible, retryable error, the Diagnostics screen reports the
engine's state on-device, the gate's contract is covered by unit tests,
a command re-arms a dead engine instead of staying mute, the player
surfaces meet the 48 dp touch-target floor with spoken labels and
states, the app now knows its network path (iOS's `isOffline`
parity: the offline copy, the wifi glyph and the one-shot reload when
the path returns), the session manager now behaves like iOS's
actor on expiry: one re-login per burst (never one per request), a
failed re-login that keeps the stale session retryable, and a sign-out
that cancels the login still running, and the app knows where the
audio is going (the iOS output route: the mini-player's caption, the
full player's route capsule, the diagnostics `route:` line), plus the
core-suite coverage survey against the iOS tests (A9.10: the endpoint
constants and the legacy client's request shape are now covered by
the port's own tests). A8 remains code-complete; the A9 surface is
still open — the Last.fm settings block now matches iOS (the three
switches, the three rule knobs, and the scrobble that goes out *during*
the song when the position crosses the threshold), a song can be sped
or slowed (0.5×–2×, remembered across launches, pinned to 1× for a
live stream), the lyrics can be nudged when a synced track runs early
or late (the iOS offset sheet: ±5 s in 0.1 s steps, remembered across
launches, riding the lyrics clock only — the audio is never touched),
the sung line rides above the scrubber on an interpolated clock (the
iOS lyric strip + `LyricClock`), the player sits in an artwork-driven
mesh (the iOS `MeshBackdrop`), the cover flies from the mini player
into the full player and back (the iOS `ArtworkFlight`), and the
preferences file — which the app had never actually written — now
survives a restart. The Settings "Player" section (the flight's
switch) has landed too, and the sung line is now *swept* — BitChord's
wavefront crossing it word by word (the iOS `SweptLyricLine`), with
the lines around it falling off in opacity and blur. The lyrics panel's
sub-line discs have landed too (the iOS `translationBar`: the
romanization toggle, the translation disc and the timing disc as frosted
discs), and the panel's scroll engine now runs ahead of the song (the
iOS lead + the drag-to-browse resume). The panel's loading state is
the iOS skeleton now (the lyric-width bars with the sweeping
highlight, not a spinner), and a long instrumental break in a synced
song draws the iOS filling dots. The mini-player's gestures have landed
too (the iOS `cardGesture`: a leftward swipe skips, an upward pull
opens the full player, and the pill rides the finger on a damped
rubber-band), along with its chrome (the edge fade over the title, and
the spinner while the stream resolves). The full player's cover is a
sleeve now too (the iOS `sleeveGesture`: the damped follow, the
pause-shrink, the fling that skips and the downward drag that
collapses the artwork into the Up Next panel), and the lyrics mode has
BitChord's five-second stillness (the chrome fades away when the
reader stops touching the words), and the player's flexible region
rides between the artwork and the Up Next panel on the iOS curve (the
panels rise from the bottom while the artwork sinks away to 96 %), and
the route capsule stays on screen while the lyrics are up (the iOS
keeps it outside the flexible region), and the player's chrome fades
away while the cover flies back to the mini player (the iOS's way out:
the cover is the only thing that should still be moving). The player's
flexible region is now one slot with three faces (the cover, the
lyrics and the Up Next panel), and the controls live below it as
siblings — the iOS's `mainRegion`. The device demo checklist is the
last piece, and it is the user's to run.

## Queue (pending, in order)

- **A9.27 — the device demo checklist** (user-confirmed only): the
  checklist in the A4 verification item below, run on the user's phone
  against the CI APK artifact.
- **A9.36 — the mini-player's own chrome** (iOS): the iOS's pill
  carries the station's name under the song and a small "on <station>"
  line while a radio stream is identified; the Android pill carries
  the song's title and artist only.
- **A7 verification (user)**: Radio tab → Discover → Popular loads;
  search finds stations; tap a station → audio starts, the row
  highlights, the mini-player shows the station tile; LIVE badge
  pulses; a metadata station flips the header to the announced song
  ("on <station>"), pulls its cover and lyrics; the star favorites a
  station (survives relaunch); recents fill with a Clear in the
  header; long-press removes a recent; + adds a custom station
  (name + stream URL) that plays and can be edited/deleted; stop
  (player or mini-player) halts the stream.
- **A6 verification (user)**: play a song → tap the quote button in
  the full player → synced lyrics scroll with playback, tap a line
  seeks; foreign song → auto/manual Translate ("Translated"/"Already
  in English"/failure with Retry); a non-Latin song shows the
  romanization reading line; a song with no lyrics shows "No lyrics"
  + Retry.
- **A5 verification (user)**: thumbs up/down on the full player (tap
  the active one to undo), the player ⋯ menu (Sleep Timer… incl. the
  live label, Tune Station…, Bookmark Song/Artist → "Song/Artist
  bookmarked" capsule, Hide This Song → skips ahead), the Home ⏱
  button → Recents sheet (segment pill, rate a past track, relative
  times, delete a bookmark), sleep timer pausing at the deadline /
  end of track, skip-limit badge + "Skip limit reached" row caption.
- **A6 verification (user)**: play a song → tap the quote button in
  the full player → synced lyrics scroll with playback, tap a line
  seeks; foreign song → auto/manual Translate ("Translated"/"Already
  in English"/failure with Retry); a non-Latin song shows the
  romanization reading line; a song with no lyrics shows "No lyrics"
  + Retry.
- **A4 verification (user)**: install the CI APK artifact (or
  Waydroid once unblocked) and run the demo checklist — launch →
  auto-login → station list → tap a station → audio within ~2s →
  media notification with metadata → lock-screen controls → skip →
  next-track prefetch (Up Next fills) → pause/resume → mini-player →
  full player (scrubber, volume, quality chip, artwork ambient
  theme, **thumbs up/down now too**) → headphones unplug pauses →
  no crashes. Report failures; silence is not a blocker.
- **BLOCKED on user action — Waydroid smoke test**: the container
  service needs root (`sudo systemctl start waydroid-container`, or
  however they normally start Waydroid); agent-side `sudo` requires a
  password. Once the container runs, resume: `waydroid session start`
  → `adb connect` (or `waydroid app install Amphora-debug.apk`) →
  launch → login screen → wrong-password error copy → real login →
  signed-in → station list renders → then the A4 checklist above.
  Per user directive (2026-11-16): Waydroid ONLY, never an emulator.
- **A3/A2 verification owed** (user phone): wrong-password copy,
  station list, reorder, create/rename/delete, tune sheet.
- **A5 — feedback / bookmarks / history / sleep timer** (next
  milestone, gated on A4 confirmation): thumbs with reasons
  (FeedbackBar), sleep-song, bookmarks, RecentsView + the Home
  toolbar button, sleep timer sheet, skip-limit UX polish, the
  onTrackChanged observers documented in AmphoraStore (rating reset,
  history record) + NowPlayingView's hidden menu items.
- **BLOCKED on user action — Waydroid smoke test**: the container
  service needs root (`sudo systemctl start waydroid-container`, or
  however they normally start Waydroid); agent-side `sudo` requires a
  password. Once the container runs, resume: `waydroid session start`
  → `adb connect` (or `waydroid app install Amphora-debug.apk`) →
  launch → login screen → wrong-password error copy → real login →
  signed-in → station list renders. Per user directive (2026-11-16):
  Waydroid ONLY, never an emulator.
- **A3 verification**: the user tests on their phone via the CI APK
  artifact in parallel with A4 (explicit "keep moving" received).
- **A3 shipped-deltas** (each documented in its file header):
  row taps start playback — A4 wiring (rows are long-press-only until
  then, so no dead tap); recents toolbar button — A5 (with
  `RecentsView`); Radio/Settings tabs show quiet named shells until
  A7/A8; mini-player slot — A4.
- **Porting notes learned in A3.2** (m3 1.3.2 + coil 3.1.0):
  `NavigationBarItem` is a `RowScope` extension (call inside
  `NavigationBar { }`); `PullToRefreshBox` lives in
  `androidx.compose.material3.pulltorefresh`; coil's
  `SubcomposeAsyncImage` wants the `loading`/`error`/`success` slot
  overload (matching `painter.state` inside the scope confuses K2's
  typing); `SleepTimer()` is private — use `SleepTimer.off`.
- **Porting notes learned in A4.1** (media3 1.8.0): the transition
  constant is `Player.MEDIA_ITEM_TRANSITION_REASON_AUTO` (not
  `…_TRANSITION_AUTO`); a constructor param must be `private val` to
  be visible in methods; `MediaMetadata.setArtworkUri` wants `Uri?`,
  not `String?`.
- **A5** — feedback / bookmarks / history / sleep timer.
- **A6** — lyrics (lrclib + translation + fallbacks + romanization).
- **A7** — radio mode (RadioBrowser + ICY probe + live-lag scheduling).
- **A8** — Last.fm + Settings + Diagnostics + themes + crash handler.
- **A9** — robustness & parity pass + device demo checklist.

## User Feedback Pending

- **2026-12-14, user: "music is not playing — radio and Pandora
  stations fetch correctly, but tapping play never starts the music."**
  Root cause found and fixed (A9.1): `PlaybackClient`'s
  `controllerDeferred` — the gate every command awaits — was never
  completed on a successful MediaController connect, so `play`,
  `playLiveStream`, `pause` and `enqueue` all awaited forever and
  never reached ExoPlayer. Both paths (Pandora + radio) go through
  that client, which is why neither produced audio. Fixed and pushed;
  **needs the user's device confirmation** (install the new APK and
  tap play on a station).
- **2026-11-16, user (standing directive): device testing via Waydroid
  ONLY — no Android emulator, ever.** Overrides the AGENTS.md
  "emulator for smoke tests" line (AGENTS.md itself must not be edited
  by the agent). All on-device validation (smoke tests, UI checks,
  installs) goes through Waydroid with `adb connect`. No subagents —
  reconfirmed.

## Environment Notes (this machine)

- SDK `~/android-sdk` (android-36, build-tools 36.0.0); JDK 17 at
  `~/tools/jdk-17.0.13+11`;
  gradle-8.14.3 wrapper dist cached in `~/.gradle/wrapper/dists`.
- Local builds are synchronous — no CI, no waiting. Green build → commit.
- iOS source of truth: `~/Amphora-ios` (PandoraCore for `:core`,
  `Amphora/UI/*` for every view's design).

## Log

- 2026-12-17 — **A9.35 landed — the flexible region rides (the iOS
  `mainRegion`)**: the player's flexible region is now one slot with
  three faces — the cover, the lyrics panel and the Up Next panel —
  and the controls live below it as siblings. In the Android port the
  lyrics mode and the cover mode were two separate layouts, so the
  lyrics appeared with a cut and the cover's controls could never
  share the stage with the panel's. Ported: the region as one
  `AnimatedContent` over the three faces, the iOS's transitions for
  all of them (a panel rises from the bottom while the cover sinks to
  96 %, the cover scales back up when it returns), the region's height
  taken from the measured chrome (the lyrics panel takes exactly the
  room the controls leave — the iOS's "the slot yields height to the
  controls, never the reverse"), the track header hidden in the
  lyrics mode (the iOS hides it there), the track header's height
  measured apart so the panel can claim its room, the controls shared
  by every face, and the region's size jumping with the content (the
  iOS reflows the controls at once). The rules are unit-tested (2 new
  tests). `:app` is 117 tests.

- 2026-12-17 — **A9.34 landed — the chrome fades as the cover flies
  back (the iOS `isCoverReturning`)**: in the iOS the cover's way out is
  the only thing still moving — the mesh room, the title, the toolbar
  and the whole group under the artwork fade away over a quarter of a
  second while the cover travels to the mini player. The Android port
  kept the full player on screen until the sheet vanished, so the
  chrome and the cover competed for attention on the way out. Ported:
  the returning flag (read from the flight's own state), the chrome's
  fade (0.25 s, ease-out), the room's fade, the toolbar's fade (the
  title with it) and the group under the region as one group — the
  cover itself is never faded, because it is the thing travelling.
  The rules are unit-tested (1 new test). `:app` is 115 tests.

- 2026-12-17 — **A9.33 landed — the route stays on screen in the
  lyrics mode**: in the iOS the route indicator is a sibling of the
  flexible region, not part of it, so the "Car Audio" capsule keeps
  showing while the words are up — the handover to an external output
  is still visible in the lyrics mode. The Android lyrics branch
  dropped it, so the route went dark exactly when the reader was
  looking at the screen the least. Ported: the route capsule in the
  lyrics branch, in the iOS's order (the region, then the route, then
  the scrubber and the transport).

- 2026-12-17 — **A9.32 landed — the queue panel's ride (the iOS
  `mainRegion` transitions)**: the player's flexible region no longer
  teleports between the cover and the Up Next panel — the panel rises
  from the bottom while the cover shrinks to 96 % and fades, on the
  iOS `PlayerDock.panelAnimation` curve (0.215, 0.61, 0.355, 1 over
  0.42 s). Ported: the ride's curve and its length (`PlayerPanel`),
  the panel's rise (a bottom-edge slide plus a fade in) against the
  cover's sink (a scale to 0.96 plus a fade out), the reverse ride
  when the panel closes, and the unclipped size transform so the cover
  does not get cropped while it shrinks. The rules are unit-tested
  (3 new tests). `:app` is 114 tests.

- 2026-12-17 — **A9.31 landed — the lyrics idle clock (the iOS
  `lyricsControlsVisible`)**: BitChord's five-second stillness. While
  the lyrics are up, the player's chrome — the scrubber and the
  transport — fades away after five seconds without a touch, and comes
  straight back on the next one; the words themselves never fade. The
  Android port kept the chrome up forever and showed no scrubber at
  all in the lyrics mode. Ported: the idle clock (the five seconds,
  restarted by every touch in the panel), the chrome's fade (0.3 s,
  ease-in-out) and its refusal to take touches while it is gone, the
  scrubber in the lyrics mode (without the sung-line strip — the panel
  shows the words already; a live stream has no timeline, so the LIVE
  badge keeps its place), and the panel's interaction hook. The rules
  are unit-tested (3 new tests). `:app` is 111 tests.

- 2026-12-17 — **A9.30 landed — the player's artwork sleeve (the iOS
  `sleeveGesture` + BitChord's sleeve)**: the full player's cover is a
  sleeve: it follows the finger at a third of the travel, shrinks a
  touch while it is held, settles twelve percent smaller while the
  music is paused, and answers two gestures when released — a leftward
  fling skips to the next track, a downward drag collapses the artwork
  into the Up Next panel. Both gestures are radio-aware (a live stream
  has no next track and no queue). The Android cover was a static
  image. Ported: the damped follow (the longer axis only, the vertical
  travel clamped so the sleeve never rides up into the header), the
  held scale (0.94), the pause-shrink (0.88 on the iOS 500 ms curve),
  the flight's hold (the cover stays full size in flight, so the
  measurements are not twelve percent small), the two thresholds (72 pt
  to skip, 90 pt to collapse) and the haptics. The rules are
  unit-tested (14 new tests). `:app` is 108 tests.

- 2026-12-17 — **A9.29 landed — the pill's chrome (the edge fade + the
  buffering spinner)**: two small iOS details the Android pill was
  missing. The text column now carries BitChord's `fadeOverflow` mask
  — the title runs out into a fade instead of an ellipsis, and because
  the mask sits on the column (not on each line), a short title never
  touches the slope. And while the stream is still resolving, the play
  button shows a spinner instead of a pause glyph: the glyph would be a
  lie, and the footprint never changes, so the slot never shifts. The
  rules are unit-tested (6 new tests). `:app` is 94 tests.

- 2026-12-17 — **A9.28 landed — the mini-player's gestures (the iOS
  `cardGesture`)**: BitChord's pill answers two gestures on one drag:
  a deliberate leftward swipe skips to the next track, and an upward
  pull opens the full player — with the pill riding the finger on a
  damped rubber-band curve and springing home on release. The Android
  port had neither: the pill was a row of buttons. Ported: the two-axis
  drag detector (the longer axis decides at release), the 72 pt skip
  threshold, the 60 pt pull threshold, the radio rule (a stream has no
  next track, so the swipe never skips — but the pull still opens), the
  damped lift, the haptics (medium for the skip, light for the pull),
  and the tap guard (a drag that the gesture claimed is not a tap, so
  it never opens the player by accident). The rules are unit-tested
  (11 new tests). `:app` is 88 tests.

- 2026-12-17 — **A9.26 landed — the instrumental-gap dots (the iOS
  `GapDotsRow`)**: in a synced song, a break longer than eight seconds
  between two lines is drawn as three dots that fill as the window
  passes — the silence is visible instead of a jump in the list. The
  Android port jumped straight from one line to the next. Ported: the
  lyric elements (the lines plus the gap rows, with stable identities
  so the list keeps its keys), the eight-second minimum, the three
  dots over thirds of the window (each resting at a quarter opacity
  until its third arrives), the gap row's own clock read (the fill
  never touches the rest of the list), and the line-to-row mapping the
  scroll engine needs now that a gap takes a row of its own. The rules
  are unit-tested (6 new tests). `:app` is 77 tests.

- 2026-12-17 — **A9.25 landed — the lyrics panel's skeleton (the iOS
  shimmer bars)**: while the lyrics are being looked up, BitChord draws
  plausible lyric-width bars with a soft highlight sweeping across
  each one — an honest "something is coming", which never claims "no
  lyrics" prematurely. The Android port showed a spinner and the words
  "Looking up lyrics…". Ported: the seven bars (the iOS widths), the
  1.4 s sweep with the 0.12 s per-bar stagger, the highlight's 0.16
  peak over the 0.10 resting slab, and the system's "Remove
  animations" (Reduce Motion) — with the motion off, the bars pulse
  in place instead of sweeping. The reduce-motion check moved to the
  shared `ReduceMotion.kt` (the player view had its own copy). The
  iOS values are unit-tested (4 new tests). `:app` is 71 tests.

- 2026-12-17 — **A9.24 landed — the scroll engine runs ahead of the
  song (the iOS scroll lead + the drag-to-browse)**: BitChord's lyric
  panel scrolls to the line that will *sing next* — the one within a
  0.45 s run-up — so the scroll lands as the line begins instead of
  chasing it, and the reader can drag anywhere without the panel
  yanking back: the auto-scroll stands down and resumes, snapping to
  the live line, five seconds after the last drag. The Android port
  chased the *sung* line (it scrolled when the highlight changed) and
  always dragged the reader back. Ported: the lead (the run-up window,
  the derived lead index), the centred scroll (the iOS `.center`
  anchor), the browse mode (the drag stands the auto-scroll down, the
  five-second resume snaps back to the live line, and a tap on a line
  ends the browse and hands the panel back to the song). The rules are
  unit-tested (6 new tests). Port deltas: Compose's
  `animateScrollToItem` takes no animation spec, so the list's own
  settle carries the movement (iOS eases over 400 ms on the curve
  0.41, 0, 0.12, 0.99); Compose reports a drag's start and end rather
  than every movement, so the browse timer starts when the finger
  lifts. `:app` is 67 tests.

- 2026-12-15 — **A9.23 landed — the sub-line discs (the iOS
  `LyricsPanel.translationBar`)**: BitChord's lyric panel carries its
  sub-line controls as frosted discs, not as buttons: a romanization
  disc (only when some line carries a romanization), a translation
  disc and the timing disc. The translation disc asks for the
  translation, spins while the request is in flight, and toggles the
  translation once it has arrived; it disappears entirely when the
  lyrics are already English. The Android port had a "Translate"
  *button* (and a second one for Retry) beside a bare timing icon, and
  the romanization and the translation were always on screen — there
  was no way to hide either. Ported: the three discs (34 dp on a
  44 dp hit target, the frosted resting surface, the accent-filled
  active one, the spinner while loading), the romanization toggle, the
  translation's visibility rule (on screen only when the translation
  has arrived and the disc has not hidden it) and the sub-line
  rise-and-fade (540 ms on the iOS curve 0.215, 0.61, 0.355, 1). The
  rules are unit-tested (7 new tests). `:app` is 61 tests.

- 2026-12-15 — **A9.22 landed — the lines fall away from the sung one
  (the iOS `LyricsPanel` falloff)**: BitChord's lyric panel does not
  show every line at the same weight — the lines around the sung one
  dim and soften, so the eye lands on the line being sung, and the
  effect is static per row (a distant row renders once and never
  again until its distance changes). The Android port drew every line
  in one flat tone. Ported: the falloff table (the alphas 1 / 0.8 /
  0.7 / 0.58 / 0.46 / 0.35 by distance, the blurs 0 / 1 / 1 / 1.7 /
  2.4 / 0 — the blur lives in the near field only and vanishes
  beyond it), the row's own colour now the primary one (iOS's rule:
  the falloff's opacity *is* the dimming), the translation's own
  0.8 secondary, and the romanization's accent reading line. The
  table is unit-tested (5 new tests). `:app` is 54 tests.

- 2026-12-15 — **A9.21 landed — the sung line is swept (the iOS
  `SweptLyricLine`)**: BitChord's lyric line is not static text — a
  bright wavefront crosses it word by word, the unsung words stay dim
  beneath, and the crossing word glows and swells as the front passes
  through it. The Android port had plain text. Ported: the swept line
  (the three copies — dim, glow, bright — the per-letter rendering
  while the front is inside a word, the 7% swell, the comet-like glow,
  the word's 2 dp lift as it is sung, the line's own accessibility
  label), the word flow (words wrap, each word keeps its own bounds,
  6 dp between words and rows) and the sweep window (the next line's
  start, or a four-second hold for the last line). The word math stays
  in the core (`LyricSweep`) — the port adds only the UI's own curves,
  which are unit-tested (9 new tests). Port deltas: SwiftUI's
  `WordFlow` becomes Compose's `FlowRow`, SwiftUI's `.blur(5)` becomes
  `Modifier.blur` (a real blur needs Android 12; below it the glow is
  drawn without the blur), and the clock is the app's interpolated
  `LyricClock` — published as a state now, so the panel's highlight and
  the sweep ride one clock, and only the active line recomposes as it
  moves. `:app` is 49 tests.

- 2026-12-15 — **A9.20 landed — the Settings "Player" section (iOS
  `SettingsView`)**: iOS puts an "Artwork Flight" switch in a Player
  section — between Appearance and Last.fm — because the flight is
  motion, and it is the one thing in the player that cannot be judged
  without seeing it. Ported: the section (the header with its music
  note, the switch row and the iOS's footer copy verbatim), the
  preference (`artworkFlightEnabled`, optional on purpose: "on" is
  stored as no preference, "off" as false — iOS's rule), the store
  property and intent, and the wiring into the flight coordinator, so
  the switch takes effect on the next opening of the player. With the
  switch off the cover simply appears in place, and the way back does
  not fly either. `:app` is 42 tests.

- 2026-12-15 — **A9.19b landed — the preferences file was never
  written**: the `:app` module applied the Kotlin Android plugin but
  not the kotlinx-serialization *compiler* plugin, so the app's own
  `@Serializable` classes had no generated serializer: every
  `PreferencesStore.save()` threw `SerializationException` and was
  swallowed by the store's best-effort catch. The preferences file was
  never written at all — the station order, the last station, the
  sleep timer, the scrobble switches and rules, the radio favorites /
  recents / custom stations, the playback volume, the playback speed
  and the lyrics offset all silently forgot themselves on every
  launch. (The history file was fine — `PlayHistory` lives in
  `:core`, which has the plugin.) Fixed: the plugin is applied to
  `:app` (the same alias `:core` already uses — no new dependency),
  and the preferences file's contract is now covered by unit tests
  (a save must come back on the next load, the file must exist, a
  corrupt file must fall back to the defaults). `:app` is 36 tests.

- 2026-12-15 — **A9.19a landed — the cover flies (the iOS
  `ArtworkFlight`)**: iOS flies the album cover from the mini player
  into the full player — and back to the pill when the player closes —
  and the Android port had a plain cover that simply appeared. Ported:
  the flight itself (the cover's travel from the pill's frame to the
  player's frame, its scale, its corner radius travelling from the
  pill's rounded square to the player's big radius, and the fade-in as
  it leaves the pill), the spring in (iOS's response 0.52 / damping
  0.86) and the 450 ms eased way back, the guard for radio streams
  (a live stream has no album art to fly) and the Reduce-Motion guard
  (Android's animator scale 0 — the cover simply appears). Port
  delta: the two covers live in different windows on Android (the
  sheet is a dialog), so both are measured in *screen* coordinates —
  the one space they can be compared in — and the flight waits for the
  player's frame to settle (the sheet's rise places the sheet with a
  layout offset, so the frame moves every frame of the rise). The math
  is pure and unit-tested (9 new tests). `:app` is 30 tests.

- 2026-12-14 — **A9.18 landed — the player sits in a room the cover
  lights (the iOS `MeshBackdrop`)**: iOS's full player is not a
  gradient — it is an artwork-driven mesh (iOS 18's `MeshGradient` fed
  from the artwork palette: the palette's deep stops carry the floor,
  the accent pools as the light, corners fall off toward black), and
  the Android port still had the older two-part substitute (a vertical
  gradient + a blur-ish glow ellipse). Ported: the mesh itself — the
  3×3 control grid with the iOS's slightly pulled middle row (0.5 /
  0.48 / 0.52), the nine derived colors (the top band, the accent
  pool, the dominant field, the dimmed corners), and the status-bar
  scrim that keeps the white glyphs legible over a bright cover. The
  palette change is the iOS "one animated seam": the old mesh fades
  out under the new one over 650 ms, so a station sweep reads as the
  room re-lighting, never as a cut. Port delta: Compose has no
  `MeshGradient`, so the mesh is sampled into a small bitmap (a 144×144
  smoothstep interpolation of the control grid) and drawn scaled with
  a bilinear filter — the derivation and the control points are the
  iOS ones, unchanged; the interpolation is a smoothstep blend instead
  of SwiftUI's spline. The old glow ellipse and the vertical
  gradient are gone with it. `:core` is 402 tests, `:app` 21.

- 2026-12-14 — **A9.17b landed — the sung line rides above the
  scrubber (the iOS `CurrentLyricStrip`)**: BitChord's strip shows the
  one line being sung while the lyrics panel is closed, so the reader
  sees the words without leaving the player; the Android port had the
  full panel only. Ported: the strip (the active line's text in the
  secondary color, one line, in a fixed-height row so the scrubber
  never shifts when a line ends), the tap (a light haptic, then the
  lyrics panel opens and the queue panel closes — the iOS behaviour),
  and the spoken label ("Current lyric line: …"). It rides the
  interpolated clock from A9.17a, so the line changes when the line
  changes, and it shows nothing while the lyrics are unavailable or
  unsynchronised (iOS's rule). The strip lives inside the scrubber,
  exactly where iOS puts it — so a live stream, which has no scrubber,
  shows none either.

- 2026-12-14 — **A9.17a landed — the interpolated lyrics clock (the
  iOS `LyricClock`)**: the player's position reading advances in
  half-second steps (the periodic observer), so every lyrics surface
  that read it directly changed its line half a second late — the iOS
  app spreads each reading across the frames between them, so the
  lyrics move continuously. Ported: the clock as a pure seam
  (`LyricClock.elapsed`: the reading, the drift, the one-second clamp
  for a stale reading, the offset), the player's sample stamp
  (`elapsedSampledAt`, written by every position write — a seek or a
  track change never leaves the clock extrapolating from a stale
  reading), the Compose driver that interpolates on the frame clock
  and publishes the *index* of the active line (a frame inside the
  same line costs nothing downstream — the iOS comment's reason for
  keeping the rows outside the clock), and the lyrics panel now rides
  it instead of the raw reading. Port delta: the drift is measured on
  a monotonic clock, where iOS compares two wall-clock dates; the
  clamp bounds a jump either way. Six unit tests for the seam. `:core`
  is 402 tests, `:app` 21.

- 2026-12-14 — **A9.16 landed — the lyrics can be nudged when they
  run early or late (the iOS `LyricsOffsetSheet`)**: a synced track's
  provider can drift a beat ahead of or behind the audio, and no
  lookup fixes that — iOS's answer is a timing sheet, and the Android
  port had no offset control at all. Ported: the offset as a
  persisted preference (`lyricsOffset`, optional so older preference
  files still decode), the store's live offset + the `SetLyricsOffset`
  intent (written once, on dismissal — the volume slider's pattern),
  the restore on launch, and the lyrics clock itself: the active line
  is picked at `elapsed + offset`, so the offset rides the lyrics
  only and the audio is never touched (iOS's `LyricClock`). The
  lyrics panel grows a clock disc in its toolbar row (accent-tinted
  while an offset is applied) that opens the new sheet: the live
  value big enough to read while singing, a ±5 s slider in 0.1 s
  steps, the "−5 s / 0 / +5 s" scale, the explanation, and a "Reset
  to 0". The Track Stats sheet grows a "Timing offset" row
  ("+1.2 s") when an offset is in force. `:core` is 402 tests,
  `:app` 15.

- 2026-12-14 — **A9.15 landed — the Track Stats sheet (the iOS
  `TrackStatsSheet`)**: BitChord's "stats for nerds", adapted to what
  Pandora actually exposes: the stream variant the player is really
  using ("128 kbps · MP3"), the track's length, its album, the station
  behind it, where the audio is going (the route name, or "Phone
  speaker"), and what the lyrics lookup found (synchronised with the
  line count, plain text, instrumental, or none). The iOS actions menu
  offers it right after the sleep timer; the Android menu now does the
  same. Every row is honest store data — the protocol has no bit depth
  or sample rate to report, and a live stream reports "Live stream" and
  "Live" instead of a made-up length.

- 2026-12-14 — **A9.14 landed — the player's dock row and the frosted
  "Up Next" panel (the iOS `PlayerDock` + `PlayerQueuePanel`)**: the iOS
  player owns four frosted discs under the transport (lyrics, queue,
  sleep timer, output) and swaps the artwork region for a frosted queue
  panel when the queue disc is pressed; the Android port still carried
  the older shape — a one-line "Up Next" disclosure under the thumbs
  and the lyrics toggle in the toolbar. Ported: the dock row (the
  lyrics, queue and sleep-timer discs, 44 dp, the accent tint on the
  open panel and the running timer, the lyrics and the queue exclusive
  — one panel at a time), the frosted queue panel (the "Up Next"
  header with the immediate title, the queued rows with their place,
  cover, credit and AD badge, the "Nothing queued" empty state), and
  the toolbar's loss of the lyrics button — it stays ellipsis + Done,
  the way iOS's does. The old disclosure is gone. Port delta: iOS's
  fourth disc is the AirPlay route picker; the Android port keeps the
  route as the "Car Audio" caption and the system output switcher
  (AGENTS.md deprioritizes a custom output picker), so the dock
  carries three discs. `:core` is 402 tests, `:app` 15.

- 2026-12-14 — **A9.13 landed — a song can be sped or slowed (the iOS
  playback-speed picker)**: the iOS player offers 0.5×–2× in its actions
  menu, the rate survives a relaunch and a station switch, and a live
  stream is pinned to 1× (its edge cannot be outpaced). The Android port
  had no speed control at all. Ported: the rules as a pure seam
  (`PlaybackSpeed`: the clamp, the radio pin, the seven offered rates,
  the label), the engine write (`MediaController.setPlaybackSpeed`, on
  the main thread, applied again whenever the current track changes so
  the rate follows the song), the `SetPlaybackRate` intent with its
  persisted preference (1× is stored as "no preference"), the menu entry
  with the current rate beside it and the picker sheet, and five unit
  tests for the rules. `:core` is 402 tests, `:app` 15.

- 2026-12-14 — **CI now runs the app's unit tests too (user-approved
  2026-12-14)**: the workflow ran `:core:test` + `:app:assembleDebug`, so
  the app module's own tests — the transport-failure classification, the
  scrobbler, the store — were only ever run locally and a regression
  could reach `main` green. `:app:testDebugUnitTest` is now a step of its
  own, between the core tests and the APK assembly.

- 2026-12-14 — **A9.12 landed — the Last.fm settings block matches iOS,
  and the scrobble goes out *during* the song**: the iOS Settings' Last.fm
  section carries three switches and three sliders the Android port
  lacked, and the port's scrobbler still fired only when a track ended —
  so a scrobble for a song the user skipped at 90 % never went out, and
  one for a song heard to the end arrived late. Ported: the three
  switches ("Scrobble Tracks", "Primary Artist Only", "Now Playing"),
  the three rule knobs under a "Scrobble Timing" header ("Shortest
  song" 15…120 s, "Counts after" 10…100 % of it, "At most" 30…300 s),
  the six persisted preferences that carry them, and the threshold
  crossing itself: the player's elapsed position is collected and fed to
  `Scrobbler.playbackTick`, which submits the scrobble the moment the
  position passes `ScrobblePolicy.scrobbleThreshold(...)` (the song's
  *start* time is still the timestamp, as Last.fm wants) — the natural
  end, a skip or a station switch keeps a fallback path for a threshold
  the song only reaches at its very end. The sliders move the rule live
  and write to disk once, when the drag ends. `:core` is 402 tests,
  `:app` 10.

- 2026-12-14 — **A9.10c landed — the scrobble rule is BitChord's now,
  and the transport failure classification has a test at last**:
  the Kotlin `ScrobblePolicy` still carried pithos's rule (past 240 s
  or past the midpoint) while the iOS core carries BitChord's (the
  scrobble is earned once the song has been *played* for
  min(delayPercent × duration, maxDelaySeconds), with the rule's
  knobs — a minimum duration, a delay percentage and a cap —
  adjustable, plus the "primary artist only" credit split). Ported:
  `ScrobblePolicy.scrobbleThreshold(...)`, the tunable
  `shouldScrobble(...)` and `primaryArtist(...)` (BitChord's
  separators verbatim: ", " / " & " / " ＆ ", so "AC/DC" stays
  intact and a leading separator falls back to the whole credit),
  and the two iOS cases that had no Kotlin counterpart; the old
  pithos-rule test was replaced by iOS's BitChord case. The app's
  scrobbler inherits the new rule through the same call site. The
  other gap from the survey — iOS's `testURLErrorClassification` —
  has no home in `:core` (URLError is Apple-only), so it landed
  with the adapter that does the classification, and it found a real
  bug: OkHttp's own call timeout arrives as an
  `InterruptedIOException("timeout")`, not a `SocketTimeoutException`,
  so the app's request timeout reported itself as a generic "network
  failure" and the user saw "Couldn't reach Pandora" instead of
  "Pandora took too long to respond". The classifier now knows both
  timeout shapes. `:core` is 402 tests, `:app` 10.

- 2026-12-14 — **A9.10b landed — the swept lyric line's math (the
  `LyricSweep` core seam)**: the iOS core carries `LyricSweep.swift`
  — the pure wavefront math behind the swept lyric line — and the
  Kotlin port had none of it: no `LyricWord`, no `LyricLine.words`,
  no sweep. Ported now: `LyricWord` (a word's start, its end being
  the next word's start) and the optional `words` list on
  `LyricLine` (a payload written before the key existed still
  decodes, as null), plus `core/…/LyricSweep.kt` with both regimes
  — word-exact (each word's own window, a degenerate window reading
  as "complete once reached", a word stamped before the line's
  window clamped to it) and the interpolated fallback (the line's
  window divided across the space-separated tokens weighted by
  character counts, separator spaces owning a slice of their own) —
  and the per-letter progress the swell rides. The 14 iOS cases came
  with it, assertions unchanged. One port delta: the Swift
  `at now:` label is a Kotlin keyword, so the parameter is `now`.
  `:core` is now 400 tests.

- 2026-12-14 — **A9.10 landed — the core suite's coverage gap, closed
  suite by suite**: a survey compared the iOS `PandoraCoreTests` folder
  (456 test cases across 40 files) against the Kotlin `:core` suite
  (378) and found the port missing whole suites that are portable to
  the JVM. First slice: `PandoraAPITests` (3) and
  `LegacyPandoraClientTests` (5) — the endpoint constant and the
  `android-generic` client identity (the `pithos/pandora/data.py`
  values), and the legacy client's *request shape*: the partner
  login's plain-JSON body on `application/json` with only `method` in
  the query, the user login's Blowfish-hex body on `text/plain` with
  the partner token in the query and the `syncTime` in the decrypted
  body, a fault envelope surfacing as a typed `PandoraAPIError` with
  `isSessionExpired`, a transport failure surfacing as
  `PandoraTransportError("HTTP 503")`, and an auth token carrying
  reserved characters (`aZ+0/9=`) percent-encoded as
  `aZ%2B0%2F9%3D`. Ported verbatim from the Swift cases; the only
  adjustment is the Kotlin `now` parameter (explicit epoch seconds
  instead of a `Date`) and the sorted-key JSON body the Kotlin
  `JSONValue.encoded` already produces. `:core` is now 386 tests.

- 2026-12-14 — **A9.9 landed — the app knows where the audio is going
  (the iOS output route)**: iOS's `PlayerService` publishes the live
  output route (`outputRouteName`), and three surfaces use it — the
  mini-player captions the route instead of the artist when the audio
  is not on the phone's speaker, the full player shows a route capsule
  ("Car Audio"), and the diagnostics report names the route in its
  `route:` line. The Android port had none of it: the mini-player
  always captioned the artist and the report never said where the sound
  went, which is exactly the question a user asks when the music is
  silent on the phone but playing somewhere else. Now:
  `player/AudioRouteMonitor.kt` watches the system's output devices
  (`AudioManager.registerAudioDeviceCallback`, seeded with the
  connected outputs) and publishes the external route's name;
  `PlaybackClient` exposes it as `outputRouteName` (the iOS property's
  name); the mini-player's second line follows the iOS rule (route name
  + a speaker glyph, in the accent color; the artist otherwise); the
  full player grows the route capsule between the header and the
  scrubber (the iOS stack order) with the "Playing on <name>" label;
  the diagnostics report gains the `route:` line ("device speaker" or
  "<name> (external)"). Port delta, documented in the file header:
  Android does not publish the *active* output device — the public API
  lists the connected outputs and the system owns the choice — so the
  monitor reports the most recently connected external output, which
  is the device the system routes to by default; and there is no
  AirPlay on Android, so iOS's `isAirPlayActive` has no counterpart
  (an external route is simply "external"). The output *picker* itself
  stays out of scope (AGENTS.md deprioritizes it; the system picker
  owns it). Local gate green: `:core:test` 378/378 +
  `:app:testDebugUnitTest` 7/7 + `:app:assembleDebug`.

- 2026-12-14 — **A9.8 landed — the session-expiry soak (one re-login
  per burst, a failed one that stays retryable, a sign-out that
  cancels)**: reading iOS's `SessionManager` against the Kotlin port
  found three real gaps, all in the path a long-dead session walks:
  (1) the Kotlin `loginLocked` reset the credentials/tokens *before* the
  login attempt, so a transport failure during a transparent re-login
  wiped the session outright — iOS's `establishSession` assigns only
  after the user login answers, so a failed attempt on a slow link
  leaves the stale session in place and the next call can retry when
  the link recovers; (2) the burst contract was missing entirely — iOS
  does ONE re-login per expiry burst (the actor serializes the callers,
  the in-flight login is shared, and a landed login serves the
  stragglers for 10 s), while the Kotlin port could pay a full
  partner+user login per request; (3) the modes path re-logged in
  through the destructive `login()`, and a sign-out could not cancel a
  login still running (the Swift actor can run `signOut` during an
  `await`; a Kotlin `Mutex` cannot — waiting for it would deadlock the
  very cancellation it is meant to perform). Now: `establishSession`
  is atomic (nothing mutates until the user login answers, the client's
  request context is put back when an attempt fails), `reloginLocked`
  is the port of iOS's `relogin()` (one login per burst, the 10 s
  freshness window serving the stragglers, `lastReloginAt` cleared on
  sign-out), the modes 401/403 path re-logs in through the same
  non-destructive seam, and sign-out bumps a session *generation* the
  in-flight attempt checks after each round trip — so a sign-out
  cancels the running login instead of being undone by it (the login
  must not proceed past its next request). Port delta: the generation
  counter replaces iOS's `Task.cancel()` — the Kotlin manager has no
  child task to cancel, so the attempt aborts by itself when it
  notices the generation moved. `core/src/test/.../ReloginBurstTests.kt`
  is the Kotlin port of iOS's `ReloginBurstTests.swift` — six cases
  (concurrent expiries share one login, a straggler inside the window
  replays without a login, a straggler after it logs in again, a failed
  re-login surfaces the real transport error and leaves the session
  retryable, a call arriving mid-re-login waits instead of sending, and
  a sign-out cancels the in-flight login). Both defect tests were
  checked against the old behaviour: with the destructive re-login the
  failed-login case fails, and with the mutex-based sign-out the
  cancellation case fails (it deadlocks on the login it is meant to
  cancel). Local gate green: `:core:test` 378/378 + `:app:testDebugUnitTest`
  7/7 + `:app:assembleDebug`.

- 2026-12-14 — **A9.7 landed — the app knows it is offline from the
  path, not from a failed request**: the iOS app watches the network
  path (`NWPathMonitor`), so it knows it is offline *before* a request
  fails and can recover the moment the path comes back; the Android
  port had no equivalent — a network failure only showed up as
  whatever error text the request happened to produce. Now
  `support/NetworkMonitor.kt` is the port of iOS's `NetworkMonitor`
  (`ConnectivityManager.registerDefaultNetworkCallback`, the app
  module owns it — `:core` stays portable), the store exposes
  `isOffline`, and the Home screen swaps its copy the way iOS does:
  "You're offline" / "Reconnect and try again." in the empty state and
  "No connection — the list may be out of date." with a wifi glyph in
  the banner. When the path comes back and the station list is empty,
  the store reloads it once — one attempt per recovery, never a retry
  loop (iOS's `recoverFromOffline`). The path's *initial* state is
  read as-is and deliberately does not count as a recovery. Local
  gate green: `:core:test` + `:app:testDebugUnitTest` (7/7) +
  `:app:assembleDebug`.

- 2026-12-14 — **A9.6 landed — the playback surfaces meet the
  accessibility floor**: AGENTS.md's design requirements ask for 48 dp+
  touch targets, scalable text and `contentDescription` labels on the
  player surfaces; the transport buttons, the "More actions" / lyrics
  buttons, the mini-player row and the volume slider already carried
  labels, but three controls fell short of the floor or were mute to
  TalkBack. Now: the mini-player's transport buttons have a 48 dp
  touch box (the visible accent circle stays 34 dp, so the iOS look
  is unchanged); the radio "Identify" capsule is wrapped in a 48 dp
  box with the pill's own visuals untouched; the Up Next header row
  has a 48 dp minimum height and announces itself as "Up Next" with
  an Expanded/Collapsed state; the volume slider announces its level
  as a percentage. Local gate green: `:core:test` +
  `:app:testDebugUnitTest` (7/7) + `:app:assembleDebug`.

- 2026-12-14 — **A9.5 landed — the engine can come back**: a gap found
  in A9.1's own fix — after a *terminal* connection failure ("Couldn't
  start audio output.") the gate stopped for good, so no later tap
  could ever reach the engine: the app would stay mute for the rest of
  the session. Now a command is also a request for an engine:
  `withController` calls `ensureConnecting()` first, which re-arms the
  gate and starts a fresh connection attempt when the engine is gone
  (and does nothing when one is already running). The command then
  waits for the new engine instead of being dropped in silence — the
  same failure shape A9.1 was about. `PlaybackGate.rearm()` is the
  new seam, covered by a seventh test. Local gate green: `:core:test`
  + `:app:testDebugUnitTest` (7/7) + `:app:assembleDebug`.

- 2026-12-14 — **A9.4 landed — the playback gate extracted + a
  regression test for it**: the connection gate — the seam the A9.1
  defect lived in — is now `player/PlaybackGate.kt`, a pure Kotlin
  class (no Android imports) with an explicit contract: `connect`
  publishes the engine and releases every waiter; `failAttempt` fails
  the current gate and arms a fresh one so a waiter resumes when the
  next attempt succeeds; `failFinal` ends the wait for good instead of
  spinning on a dead gate; `disconnect` drops the engine and re-arms.
  `PlaybackClient` now delegates to it (same behaviour, one owner).
  `app/src/test/.../PlaybackGateTest.kt` locks the contract down with
  six cases — the exact A9.1 shape (a command waiting while the engine
  is down must be released by the connection that follows it), the
  failed-attempt re-arm, the terminal failure, the disconnect re-arm
  and the "commands issued before the connection are not lost" case.
  The test caught a real flaw while it was being written: after a
  terminal failure a waiter could land on the freshly-armed gate and
  wait forever — fixed (`await` checks the terminal flag before
  waiting). The app module gains a test classpath: `junit` +
  `kotlinx-coroutines-test`, the two artifacts `:core` already uses —
  no new library or version enters the project, and no runtime
  dependency is added to the app. **CI does not run `:app` tests yet**:
  `.github/workflows/android-build.yml` is user-owned and was not
  touched; adding `:app:testDebugUnitTest` to it awaits the user's
  word (asked, unanswered — left byte-identical). Local gate green:
  `:core:test` + `:app:testDebugUnitTest` (6/6) + `:app:assembleDebug`.

- 2026-12-14 — **A9.3 landed — the diagnostics playback line**:
  `PlaybackClient` exposes `isConnected` (a StateFlow, true while the
  MediaController is connected), and DiagnosticsView's device summary
  grows a `playback:` line — the Android counterpart of iOS's `route:`
  line, which answered "where is the audio going right now" on iOS.
  It reports the engine's connection state, the playback state, the
  current track (artist — title, never the stream URL) and the last
  error. The point is on-device verification without adb: if audio
  does not start, the Diagnostics screen now says whether the engine
  is even connected (`engine not connected`), what it is doing
  (`idle · …`), or what it complained about (`error: …`) — the
  information the A9.1 report needed and did not have. The iOS
  screen has no such section, so the port keeps the same structure
  (one monospace summary block) rather than adding a new section.
  Local gate green: `:core:test` + `:app:assembleDebug`.

- 2026-12-14 — **A9.2 landed — silence-proofing the playback path**:
  two guards so the class of defect behind A9.1 can never again look
  like "nothing happened". (1) A **startup watchdog**: a play command
  arms a 20 s timer; if the engine has not reached `STATE_READY` by
  then — still idle, or buffering without the buffered position
  advancing — the user gets "Audio didn't start. Check your connection
  and try again." instead of a silent, happy-looking UI. A stream
  that is still downloading keeps the watchdog waiting (the timer
  re-arms while the buffer grows), so a slow connection is slow, not
  broken; `STATE_READY`, a player error and `stop()` cancel it.
  (2) A **command-error guard**: `withController` now wraps the
  command in a try/catch, so a throwing controller command surfaces a
  retryable "Playback failed. Tap play to try again." instead of
  crashing the coroutine (only the exception *type* is logged — a
  message can carry a tokenized stream URL). The Media3 1.8.0
  bytecode was checked while doing this: the default session accepts
  media items (`MediaSession.Callback.onAddMediaItems` takes any item
  with a local configuration — ours carry a URI) and ExoPlayer
  advertises `COMMAND_CHANGE_MEDIA_ITEMS` / `COMMAND_SET_MEDIA_ITEM`,
  so the controller's `addMediaItems` path is permitted. Local gate
  green: `:core:test` + `:app:assembleDebug`.

- 2026-12-14 — **A9.1 landed — the playback-command fix (the "play
  does nothing" bug)**: user report — radio + Pandora stations fetch
  fine, tapping play never starts audio. Root cause:
  `PlaybackClient.connect()` set `connected` and attached the player
  listener but never completed `controllerDeferred`, the
  `CompletableDeferred` every command awaits in `withController`. So
  `play` / `playLiveStream` / `pause` / `enqueue` / `skipToNext`
  suspended forever and no command ever reached ExoPlayer — no audio,
  no error, exactly the reported symptom (both paths share the
  client). Fix: complete the deferred with the connected controller
  before attaching the listener (a command queued in the same frame
  must not miss it), plus a reconnect story — the gate is re-armed on
  every connect, a failed attempt fails the old gate so waiters wake
  up, and a `MediaController.Listener.onDisconnected` (Media3 keeps
  the connection callbacks off `Player.Listener`) drops the dead
  controller and reconnects instead of leaving playback silently
  dead. `withController` now waits in a loop, so a command issued
  while the engine is down waits for the next controller. Logged
  "media controller connected" for the diagnostics tail. Verified
  against the media3 1.8.0 bytecode that the default session accepts
  media items (`MediaSession.Callback.onAddMediaItems` accepts any
  item with a local configuration — our items carry a URI) and that
  the player commands cover the media-item operations. Local gate
  green: `:core:test` + `:app:assembleDebug`.

- 2026-11-17 — **A8.4 landed — the A8 parity pass, milestone
  code-complete**: two gaps closed — SettingsView now refreshes
  `artworkCacheBytes` on appear (iOS `.onAppear { refreshArtworkCacheSize() }`
  — without it the Clear row stayed "Empty" until the first clear) and
  MainActivity's Material scheme follows `ThemeController` (the port
  of RootView's `.preferredColorScheme` — `.system` follows the
  device, else the chosen family is forced; the app's own surfaces
  already carried the tokens, the scheme colors the system
  components). Full A8 surface walked against the iOS files:
  Scrobbler semantics, Settings sections, Diagnostics pieces, About,
  theme persistence, crash capture — all present. Port deltas kept:
  no audio-route line in the diagnostics device summary (the output
  picker is out of scope), uncaught-exception-only crash capture
  (native kills are the system tombstone, matching the iOS re-raise).
  Local gate green: `:core:test` + `:app:assembleDebug`.

- 2026-11-17 — **A8.3 landed — CrashReporter + the AppLog file mirror**:
  `support/CrashReporter.kt` (port of CrashReporter.swift: install()
  reads `last-crash.txt` before resetting it — the previous session's
  report — and chains the default uncaught-exception handler, writing
  exception class/message/stack + the 24-line log tail; the iOS
  raw-memory crashTail dance is unnecessary here because an uncaught-
  exception handler runs as regular code and can read `AppLog`'s
  buffer directly; hard native kills never reach a Java handler — the
  system tombstone is the record, matching the iOS signal path's
  re-raise) + AppLog grows `debug` (the A6.1 delta closed), `text()`,
  `flushNow()` and the 2 s-debounced `amphora.log` mirror (atomic
  tmp+rename writes, best-effort) + DiagnosticsView's "Last crash"
  section (red monospace) + the flush-then-read refresh + the
  report including the crash section, wired into Copy/Share +
  `CrashReporter.install()` at MainActivity.onCreate (iOS AmphoraApp.init).
  Local gate green: `:core:test` + `:app:assembleDebug`.

- 2026-11-17 — **A8.2 landed — the Settings tab + themes persistence +
  the About/Diagnostics screens**: `ThemeController` grows the port of
  Store/ThemeController.swift (theme.json in filesDir — the same
  "outside Preferences" separation iOS chose; setAppearance/setAccent
  with the guard-then-save semantics; fail-closed load, atomic writes;
  no systemIsLight — the resolution runs through isSystemInDarkTheme()
  in tokens() as before) + the store grows intents SignOutPandora
  (the full iOS signOut port — player stop, session.signOut async,
  every session-scoped state cleared, local history stays) /
  ClearHistory / ClearArtworkCache (Coil memory+disk tiers, the A4
  decision documented) + `artworkCacheBytes` +
  refreshArtworkCacheSize (IO-dispatched) + `ui/SettingsView.kt` (all
  seven iOS sections: Appearance — the background dropdown + the five
  accent swatches with the ring/checkmark; Last.fm — the signed-in
  rows (Switch, signed-in-as, the activity line yellow/secondary,
  Open Last.fm Profile via LocalUriHandler, destructive sign-out) and
  the credentials rows (username/password fields with clearAuthError
  on edits, Connect with spinner, the auth error); Account — the
  explicit-content row; Library — clear history (disabled when empty,
  "N plays") + clear cache (byte summary) with the two dialogs;
  Support/About — push rows; the destructive sign-out row) +
  `ui/DiagnosticsView.kt` (device summary + log sections, Copy (2 s
  checkmark) / Share (ACTION_SEND chooser), the nothing-recorded
  state; the crash section fills in A8.3 with CrashReporter — its
  absence is invisible per the iOS render condition) + `ui/AboutView.kt`
  (brand-gradient circle intro, the six acknowledgements, the version
  row) + the MainTabView Settings slot swapped in — all three tabs
  live now. SF-symbol ports: e.square→Explicit, stethoscope→BugReport,
  doc.on.doc→ContentCopy. Local gate green: `:core:test` +
  `:app:assembleDebug`.

- 2026-11-17 — **A8.1 landed — the Scrobbler + Last.fm secrets**:
  `pandora/KeystoreSecretStore.kt` (the generic Keychain-secret port —
  account-scoped AES-GCM seal file, one Keystore key for the app's
  secrets, opaque payload per account) + `player/Scrobbler.kt` (port of
  Scrobbler.swift verbatim semantics: AuthState signedOut/signedIn/
  needsAuth; authenticate → Keystore seal + auto-enable + onEnabledChanged
  persistence hook; signOut; clearAuthError on field edits; nowPlaying
  at track start; scrobbleIfEarned through the core ScrobblePolicy —
  30 s floor, half-or-240 s rule; the error handler's session-ended
  path for invalidSessionKey AND invalidCredentials (the 2026-11-12
  dead-key-as-error-4 report); the exact Settings status-line copy;
  failures never disturb playback) + the store wiring: `val scrobbler`
  (account `lastfm.session`), enable flag seeded from preferences +
  every scrobbler flip persisted, intents AuthenticateLastFm/
  SignOutLastFm/SetScrobblingEnabled, `trackStartedAt` set in
  onTrackChanged (non-radio only) + the onTrackFinished observer
  scrobbling with it (radio excluded both sides; ads excluded by the
  policy). Port delta: the "rule not met" log line is info (AppLog has
  no debug level yet — lands with A8.3's mirror). Timestamp Long per
  the core's scrobble signature. Local gate green: `:core:test` +
  `:app:assembleDebug`.

- 2026-11-17 — **A7.5 landed — the player's radio surfaces + the
  milestone parity pass, A7 code-complete**: NowPlayingView (port of
  the radio branches: the lyrics toolbar toggle guarded to
  `!isRadioStream || identified`; the menu's radio branch — Identify
  Song (Search glyph) guards the song-level items away, Sleep Timer
  stays in both; the identified song takes the header — its title, its
  artist in the accent, "on <station>" beneath, album hidden; the
  scrubber hidden for radio; artwork = identified song's cover →
  generated station tile (200px gate); PlayerControls: RadioIdentifyStatus
  replaces the badge slot — LIVE badge (pulsing red dot, playerSurface
  capsule, "Live radio stream" a11y) + per-state: tappable Identify
  capsule with mini spinner / "No song announcements" / "Looking up
  artwork…" / nothing; FeedbackBar hidden for radio; Transport: back-15
  gone, stop glyph + "Stop radio" replaces next) + MiniPlayer (the
  station tile artwork for radio, next → stop + "Stop radio") + the
  parity checks walked against the iOS files (toggle/menu/header/
  artwork/badges/transport/feedback/volume/up-next all match; skip-
  limit badge stays Pandora-only; Up Next self-hides on the empty
  radio queue). Known delta (documented, revisit in A9): the media
  notification shows the favicon URI directly — iOS swaps in the
  generated tile below 120px; wiring `radioTileBitmap` into MediaMetadata
  artwork would cost main-thread bitmap work per radio start, the
  wrong trade now. Local gate green: `:core:test` + `:app:assembleDebug`.

- 2026-11-17 — **A7.4 landed — ICY identification**: `player/RadioMetadataProbe.kt`
  (port of RadioMetadataProbe.swift: its own connection with
  `Icy-MetaData: 1`, FORCE_NETWORK; the core ICYMetadataParser fed 4KB
  chunks; repeat-title dedupe; Listening/Announced/AnnouncesNothing
  events; readTimeout 20s + callTimeout disabled — the iOS request-20s/
  resource-24h port; stop() cancels the call so the blocked read
  unblocks; error *type* logged, never the message — stream URLs must
  never reach the log) + the store grows RadioIdentification
  (inactive/identifying/identified/stationAnnouncesNothing) +
  `radioNowPlaying`/`radioSongArtwork`/`isIdentifyingRadioSong` +
  startRadioIdentification (main-hop delivery with the station-uuid
  identity check) / stopRadioIdentification / handleRadioMetadata /
  scheduleRadioAnnouncement (the live-lag wait: lag > 1.5 s delays
  apply by `PlaybackClient.liveStreamLag`, newer announcements cancel
  the waiting one, identity re-checked at application time — the
  2026-11-12 "lyrics ahead of the audio" fix) / applyRadioAnnouncement /
  identifyRadioSong (synthetic `radio-song.<uuid>.<rawTitle>` Track —
  never reaches the player — feeds loadLyrics + its cache; the iTunes
  artwork lookup via ITunesSongArtworkClient, cancelled-lookup guard) /
  identifyRadioSongIntent (the Identify button: with announcement =
  re-lookup, without = probe restart). Lyrics panel ownership follows
  the synthetic song: isCurrentLyricsToken + currentLyricsTrack now
  radio-aware; RefreshLyrics/TranslateLyrics dispatch through
  currentLyricsTrack. Wiring: playRadio starts the probe, stopRadio /
  play(station) hand-over / record()'s session-dead path stop it.
  Port delta: OkHttp `Response.use` is not inline, so the read loop
  checks its own captured Job instead of the suspend `isActive`
  (documented in the probe). Local gate green: `:core:test` +
  `:app:assembleDebug`.

- 2026-11-17 — **A7.3 landed — the Radio tab** (`ui/RadioView.kt` +
  `ui/RadioStationArtwork.kt` + `ui/RadioStationFormSheet.kt`, the
  MainTabView Radio slot swapped in): RadioView (port of RadioView.swift:
  large title + add button + the `.searchable` field bound to
  `radio.searchText` (the controller owns the 400ms debounce; non-empty
  swaps the root for results); home list = hero (radioRecents.first, up
  to 240dp tile, "Now playing/Last played", 58dp accent play/pause with
  the press-dip — the Home hero's radio copy) + My Stations (long-press
  Edit/Delete — iOS contextMenu) + Recently Played (Clear in the
  header, long-press Remove — iOS swipe action) + Favorites +
  Discover (Popular/Countries/Tags with the 44dp accent tiles) +
  `RadioResultsBody` (results/loading/error+Retry/empty states, shared
  by the search root and the pushed lists; the "Show More" paging
  footer — spinner/more-error+Retry/chevron-down button, deduped by
  the controller) + the NavigationStack pushes become local pushed
  state + BackHandler (Popular / Countries → country drill-in / Tags →
  tag drill-in, `LaunchedEffect(mode)` = iOS `.onAppear`) +
  `RadioStationRow` (favicon-or-tile 44dp, accent name when current,
  caption, playing glyph, the nested 44dp star toggle — takes its own
  taps) + form sheet (Name + Stream URL fields, URI keyboard, the
  footnote copy, Cancel/Save with the http(s) `java.net.URI`
  validation, edit prefill) + `RadioStationArtwork` (generated
  initials-over-hue-gradient tile always underneath; the real favicon
  wins when ≥ minimumArtworkPixels — Coil ORIGINAL-decode through the
  shared loader, the ArtworkPaletteService idiom; + `radioTileBitmap`
  for the notification artwork, wired in A7.5). Icon ports:
  antenna→Radio (no Antennas glyph in the rounded set), chart→TrendingUp,
  globe→Public, tag→Sell, star→Star/StarOutline. Local gate green:
  `:core:test` + `:app:assembleDebug`.

- 2026-11-17 — **A7.2 landed — radio playback wiring**: `PlaybackClient`
  grows `playLiveStream(track)` (one slot, no prefetch, duration 0 —
  the scrubber reads it as live; the A4 clear-fires-null contract kept,
  the radio item's own transition adopts the stream) +
  `liveStreamLag` (bufferedPosition − currentPosition, 0 when not
  meaningful, capped 45 s — the iOS loadedTimeRanges port, delta
  documented) + the store: `currentRadioStation` state, intents
  PlayRadioStation/StopRadio, `playRadio` (toggle-on-same; clears the
  Pandora hand-over — currentStation/queuedTrackTokens/prefetch retry/
  stationModes; recordRadioRecent; playLiveStream; the click-ping via
  registerClick skipped for custom stations) + `stopRadio` (forgets the
  station, clears lyrics, player.stop) + `recordRadioRecent` (dedupe →
  top → 20-cap) + the A7.1 seams completed (update/delete custom
  station follow the playing snapshot; delete stops playback) + the
  radio guards: play(station) clears currentRadioStation (the player
  is singular), skipToNext stops the stream, history record +
  rateCurrentTrack + loadLyrics skip `isRadio` tracks, record()'s
  session-dead path clears the radio station. Port delta: iOS's
  "lost player slot" guard has no Android counterpart (every queue-
  empty path reports the nil transition; documented in playRadio's
  header). Identification (probe + announcements + lag scheduling) is
  A7.4 — explicitly scoped. Local gate green: `:core:test` +
  `:app:assembleDebug`.

- 2026-11-17 — **A7.1 landed — RadioController + the store's radio
  data layer** (user said "start from A7"): `store/RadioController.kt`
  (port of RadioController.swift: the Mode sealed class —
  Popular/Search/Country/Tag with `title`; results + didLoadResults +
  isLoading + errorMessage + canLoadMore + isLoadingMore +
  moreErrorMessage; 50-per-page "Show More" with uuid-dedupe across
  page boundaries; fetch-once countries/tags catalogs with
  retryX clearing; the 400 ms search debounce via a setter that
  cancels + relaunches; the shared run() — a newer call cancels the
  older one, cancelled tasks never touch state; the RadioBrowserError
  → user-copy port) + the store grows `radioFavorites`/`radioRecents`/
  `radioCustomStations` (loaded from preferences at init — device
  data) + helpers isRadioFavorite/isRadioCustom + intents
  ToggleRadioFavorite (insert-at-0 then the name sort — the
  localizedCaseInsensitiveCompare port, lowercase delta documented) /
  RemoveRadioRecent / ClearRadioRecents / Add/Update/Delete
  RadioCustomStation (update follows the new identity through
  favorites + recents; delete removes it everywhere so stale entries
  never 404). Store rename: the `RadioBrowserClient` val `radio` →
  private `radioClient`; `val radio` is now the RadioController (iOS's
  exact name). Documented A7.2 seams: update/delete's playing-snapshot
  lines + recordRadioRecent. Local gate green: `:core:test` +
  `:app:assembleDebug`.

- 2026-11-17 — **A6.2 landed — LyricsPanel + the player lyrics
  toggle, A6 code-complete**: `ui/LyricsPanel.kt` (port of
  LyricsPanel.swift: the translation bar — "Translating…" spinner /
  checkmark "Translated" in the artwork accent / "Already in English" /
  yellow failure message with a **Translate**-→-**Retry** rounded
  accent-wash button; synced lyrics — LazyColumn of lines, active line
  highlighted white/accent, tap-a-line seeks, romanization reading
  line over the original script with the translation beneath,
  lineLimit 3; auto-scroll via animateScrollToItem on activeIndex
  change + a 150ms landing scroll on arrival (iOS's `.task`); plain
  lyrics with the translation under a divider; Instrumental and
  "No lyrics" + Retry states) + NowPlayingView grows the lyrics
  toolbar toggle (quote glyph, accent-tinted while shown,
  "Show/Hide lyrics" description) and swaps the artwork/header/
  scrubber region for the panel with the transport fixed below
  (iOS's VStack branch). Port deltas: SF quote.bubble(.fill) → one
  Material FormatQuote tinted; ScrollViewReader center-anchor →
  animateScrollToItem; `.bordered`+`.tint` → rounded accent-wash
  button. Local gate green: `:core:test` + `:app:assembleDebug`.
- 2026-11-17 — **A6.1 landed — store lyrics section** (user said
  keep moving into A6; port of AppStore's Lyrics section, radio
  branch documented as the A7 seam): `AmphoraStore` grows
  `lyrics`/`isLoadingLyrics`/`lyricsTranslationState` (the
  LyricsTranslationState sealed class — None/Translating/Translated/
  AlreadyEnglish/Failed(message)) + the per-trackToken lyrics cache
  ("not found" cached as `Lyrics.empty`) + intents RefreshLyrics
  (force reload of the current track) / TranslateLyrics (manual
  pass). The onTrackChanged observer loads lyrics after the
  sleep-timer fire (iOS order); ads excluded, radio guard lands A7.
  `loadLyrics` cancels the in-flight fetch + translation +
  romanization on every call; superseded fetches never touch state
  (CancellationException rethrow + isActive + isCurrentLyricsToken
  guards — the port of iOS's `!Task.isCancelled` checks).
  `requestTranslation` (auto on arrival + manual button; synced lines
  or plain text split on \n) → `applyTranslation` via the core's
  alignment guard; `requestRomanization` → `applyRomanization`; each
  rebuilds from the cache entry so the second arrival keeps the
  first's field. Clients wired: `LyricsProviderChain.defaultChain` +
  one `GoogleTranslateClient` serving both the translator and
  romanizer seams (iOS injects two — both stateless; noted). Port
  delta: iOS AppLog.debug → app AppLog.info (no debug level on the
  app side; the diagnostics tail is A8). Local gate green:
  `:core:test` + `:app:assembleDebug`.
- 2026-11-17 — **A5.6 landed — parity verification pass, A5
  code-complete**: skip-limit surface checked line-for-line against
  iOS — store (`isSkipLimitReached`/`skipLimitMessage`/
  `isSkipLimited`/`handleSkipLimit` incl. the "playlist end"/"skip
  refused" log split) matches; player badge (SKIP LIMIT capsule +
  secondary message) matches; station-row "Skip limit reached"
  caption (iOS badgeCaption order: skip limit → Quick mix →
  Thumbprint) already ported. `liveBadge` is radio-only (A7) — not an
  A5 gap. Core `PlayHistory.record` parity confirmed (keeps a
  user-given rating on re-listen; does not seed from `songRating` —
  iOS identical). Port-delta notes: iOS `rateCurrentTrack`'s
  currentRadioStation guard is the A7 seam; A8's clearHistory/
  clearArtworkCache intents belong to Settings (their state layers —
  history, artwork cache — exist already). No code deltas needed;
  A5.1–A5.6 complete. Local gate green.
- 2026-11-17 — **A5.5 landed — RecentsView + the Home toolbar
  button**: `ui/RecentsView.kt` (port of RecentsView.swift: the soft
  capsule segment picker — Recents/Bookmarks, 250ms fill lift; the
  history half — empty state "Nothing played yet", rows with 44dp
  artwork, title/artist, the two stacked rating glyph buttons (30×24,
  accent when active, tap toggles off, disabled while that token's
  rating is in flight or when the entry's station is gone — opacity
  0.4), relative time via DateUtils (the `.relative` style port);
  the bookmarks half — loading/empty states, Songs/Artists sections,
  rows with kind-aware fallback glyphs (MusicNote/Mic) + destructive
  delete, refresh-on-open (`refreshBookmarks` from LaunchedEffect =
  iOS's `.task`)) + StationsView grows the toolbar clock button (iOS
  order: recents, add, reorder) + the sheet host. Local gate green:
  `:core:test` + `:app:assembleDebug`.
- 2026-11-17 — **A5.4 landed — history**: `persistence/HistoryStore.kt`
  (JSON file in filesDir, fail-closed load, atomic best-effort save —
  the PreferencesStore pattern; the core `PlayHistory` JSON round-trip
  is already fixture-tested) + `AmphoraStore` gains `history` +
  `ratingTrackTokens` + intents RateHistoryTrack/RemoveHistoryTrackRating
  (remove maps to `.none`, exactly iOS's dispatch). The onTrackChanged
  observer records the play (ads excluded; the radio guard lands with
  A7) right after the rating reset, iOS order. Port delta: Swift's
  mutating struct methods re-trigger `@Observable`; the Kotlin
  `PlayHistory` mutates in place, so each call site does
  `history = history.copy().also { it.record/setRating(...) }` before
  saving — swap-in-a-copy so Compose sees the change. History is
  device data: it survives sign-out and relaunch (loaded in init; iOS
  keeps it on sign-out too). Local gate green: `:core:test` +
  `:app:assembleDebug`.
- 2026-11-17 — **A5.3 landed — bookmarks + sleep-song + the player
  menu items**: `AmphoraStore` grows `bookmarks`/`isLoadingBookmarks`
  + intents SleepCurrentTrack / BookmarkCurrentSong /
  BookmarkCurrentArtist / RefreshBookmarks / DeleteBookmark
  (`sleepCurrentTrack` = user.sleepSong then the player's skip — iOS
  drives the player directly there, the ad guard precedes it;
  bookmark adds refresh the list + "Song/Artist bookmarked"
  confirmation; `refreshBookmarks` is public for the Recents sheet's
  on-open refresh in A5.5). NowPlayingView's actionsMenu grows the
  iOS non-radio branch: Bookmark Song (Bookmark), Bookmark Artist
  (PersonAdd ≈ person.crop.circle.badge.plus), Hide This Song
  (HearingDisabled ≈ ear.slash), separated by dividers, haptics.light
  per iOS. The radio branch (Identify Song instead of the song-level
  items) arrives with A7 — documented in the header. Local gate
  green: `:core:test` + `:app:assembleDebug`.
- 2026-11-17 — **A5.2 landed — sleep timer**: `AmphoraStore` grows
  `sleepTimer`/`sleepTimerLabel` (live label refreshed only when the
  visible minute changes — the loop wakes every ≤30 s, not every
  second) + intents SetSleepTimer/CancelSleepTimer (iOS dispatches
  synchronously; port delta: the function is `applySleepTimer` —
  Kotlin generates a `setSleepTimer` setter for the property, JVM
  clash). Duration mode counts down and pauses on expiry;
  end-of-track mode fires in the onTrackChanged observer at the next
  track start (iOS's exact spot); restore-from-preferences in init
  resumes an unexpired duration timer or carries an end-of-track one.
  + `ui/SleepTimerSheet.kt` (5 duration rows + End of current track +
  destructive Cancel timer when set, card-row language, Bedtime /
  SkipNext icon ports of moon.zzz / forward.end) hosted as a sheet
  from the player menu + the "Sleep Timer…"/"Sleep Timer (label)…"
  menu item (Bedtime icon) — the app's only sleep-timer entry, one
  moon, no duplicate. Local gate green: `:core:test` +
  `:app:assembleDebug`.
- 2026-11-17 — **A5.1 landed — feedback: store surface + FeedbackBar**
  (user said keep moving into A5 in the same message that pointed at
  the handover): `AmphoraStore` grows `currentRating` +
  `currentFeedbackId` (private; reset per track in the onTrackChanged
  observer — pithos keeps the id per song) + intents
  RateCurrentTrack/RemoveCurrentRating (`rateCurrentTrack` deletes the
  previous feedback first, then adds — pithos `Song.rate`;
  `removeCurrentRating` needs the id, without it there is nothing to
  undo); rating comes from the playlist entry (`songRating`) via the
  `feedbackRatingFor` port of AppStore's static helper. +
  `ui/FeedbackBar.kt` (52dp glyphs 64 apart, accent when active, tap
  toggles off, haptics.light, Crossfade glyph swap, "On"/"Off"
  stateDescription) slotted into PlayerControls between volume and Up
  Next (iOS order), hidden for ads (the radio guard arrives with A7).
  `Theme.kt` grows the shared `PressableIconButton` (the
  PressableButtonStyle-as-icon-button port; NowPlayingView's private
  copy deleted — transport + FeedbackBar + upcoming Recents rows share
  it). Note: iOS has no "why" reason UI (grep empty; the legacy v5 API
  carries no reason param — core Feedback.kt documents it), so the
  port is plain thumbs like iOS. Icon pair: Material
  ThumbUpOffAlt/ThumbUp (no *Outlined variants in the rounded set).
  Local gate green: `:core:test` + `:app:assembleDebug`.
- 2026-11-16 — **A4.5 landed — robustness pass, A4 code-complete**:
  `PlaybackService` grows a named notification channel ("playback" /
  "Playback" — the provider builder takes a @StringRes channel name,
  noted) + RootView requests POST_NOTIFICATIONS once per signed-in
  session on Android 13+ (targetSdk 36 gates the media notification
  behind it; the launcher no-ops on grant/permanent denial — no prefs
  flag needed; iOS has no equivalent, documented delta). Session-expiry
  during playlist fetch was already covered by A4.2's record() path
  (dead session → player.stop + return to sign-in). Local gate green:
  `:core:test` + `:app:assembleDebug`.
- 2026-11-16 — **A4.4 landed — the player UI** (MiniPlayer +
  NowPlayingView + PlayerScrubber + the ambient theme, ported
  view-for-view): `ui/MiniPlayer.kt` (card with the top-edge progress
  hairline — isolated flow reads so the per-tick elapsed redraws only
  the 2.5 dp strip; artwork, title/artist, 34dp accent play/pause
  circle, skip; onOpen reports to MainTabView) + `ui/MainTabView.kt`
  slot (between content and tab bar = real layout space — the *better*
  behavior iOS chased in 2026-11-11: lists never scroll under the
  card; one ModalBottomSheet owns NowPlayingView for the whole shell)
  + `ui/NowPlayingView.kt` (ambient playerBackground from the artwork
  palette + AmbientGlow ellipse, artwork with the double shadow,
  left-aligned title/artist/album/station header + quality chip,
  scrubber + time labels, ad badge, SKIP LIMIT badge + message,
  transport (back15 / 72dp accent circle / next) with the press-dip,
  volume slider (live drag, disk write on release — the port of the
  draftVolume pattern), pithos-style Up Next disclosure, "Tuned to …"
  confirmation capsule, error text, Nothing Playing state; Tune
  Station… menu item → TuneStationSheet(station = nil) works today;
  FeedbackBar/lyrics/radio surfaces documented as A5/A6/A7)
  + `ui/PlayerScrubber.kt` (Canvas capsule + drag knob, snap-while-
  dragging / 200ms glide otherwise, TalkBack ±10s custom actions)
  + `player/PlaybackClient.kt` grows `upcomingTracks` + `volume`
  StateFlows (the Up Next list + the volume slider's source)
  + `player/ArtworkPaletteService.kt` + `store/ArtworkThemeController.kt`
  (the 32×32 RGBA8 sample → `ArtworkColors.extract` port; Coil shared
  loader cache; palette memo cache 24 cap + request counter;
  attached in RootView like iOS) + `support/TimeFormat.kt`.
  Local gate green: `:core:test` + `:app:assembleDebug`.
- 2026-11-16 — **A4.3 landed — the play surface lights up**:
  StationsView rows send `.playStation` (iOS Button+contextMenu →
  `RowPressableButton` with onClick play + onLongClick menu — which
  also FIXED a latent A3 gap: `menuOpen` was never set true, the
  long-press menu had no opener; noted in the A3.2 log claim) +
  `rememberHaptics().light()` on taps (the port of Haptics.light()) +
  hero play button now sends `.playStation` with the accessibility
  label "Play/Pause <station>" (iOS had it; the A3 port omitted it —
  the store's play() turns the tap on the playing station into a
  pause). Local gate green: `:core:test` + `:app:assembleDebug`.
- 2026-11-16 — **A4.2 landed — store playback surface** (port of
  AppStore's Playback section): store owns `val player` (PlaybackClient);
  intents PlayStation/TogglePlayback/SkipToNext/SetPlaybackVolume;
  `play(station)` — already-playing toggles instead of restarting,
  playlist fetch + `streamURL != null` playable filter, "No playable
  tracks" copy, currentStation set + cached-modes invalidation,
  `queuedTrackTokens` dedupe set, `lastStationId` persist (hero lights
  up), skip-limit clear on replay, `player.play(first, getOrNull(1))`
  (the current+next prefetch); `fetchMoreTracks` on need-more + fresh
  filter + 5/15/30 s `schedulePrefetchRetry` (max 3); `handleSkipLimit`
  (skipLimitStationId + station-name copy + "stops asking", cancel
  retry); ad-skip refusal copy; `prepareAdIfNeeded` (resolve + register
  impression, best-effort, tracking-tokens log); `isSkipLimitReached` +
  `skipLimitMessage` helpers; `isPlayingCurrentStation` wired via the
  player-state collector; volume restore from preferences; the A3.5
  mode-change seam completed — playing-station branch now shows
  `showConfirmation("Tuned to …")` (3 s auto-clear) +
  `restartWithNewPlaylist`; session-dead path stops the player +
  clears the skip-limit mark. onTrackChanged observers: log +
  prepareAd (history/lyrics/scrobbler observers documented as A5/A6/A8).
  Local gate green: `:core:test` + `:app:assembleDebug`.
- 2026-11-16 — **A4.1 landed — player infrastructure**:
  `player/PlaybackService.kt` (Media3 port of PlayerService +
  NowPlayingService unified: ExoPlayer with audio-focus interruption
  handling + noisy-unplug pause + 30/60 s buffer tuning (the iOS
  preferredForwardBufferDuration=30 port) + wake-mode network + ±15 s
  seek increments (the lock-screen skip±15 port); MediaSession with a
  session-activity intent; default media notification via
  MediaSessionService; onTaskRemoved stops the dead service) +
  `player/PlaybackClient.kt` (the PlayerService API surface behind a
  MediaController: same names — play/enqueue/skipToNext/pause/resume/
  togglePlayback/seek/skip±/stop/setVolume/clearError; StateFlow ports
  of the @Observable state; observer-list ports of onTrackChanged/
  onTrackFinished/onTrackEnded/onNeedMoreTracks/onPlaybackFailed with
  the iOS ordering contract (finish before track-changed); 0.5 s
  elapsed ticker; trackToken→Track resolution map; connect retry ×3 →
  fail("Couldn't start audio output."), never a crash) + manifest
  service entry (exported, mediaPlayback foreground type). Port deltas
  in the file headers: commands fire-and-forget on one main dispatcher
  (IPC ordering preserved), resetQueue's pause-then-drop unneeded
  (clearMediaItems drops the playing item + fires the null transition,
  which is where the outgoing track is reported), interruption/route
  observers are platform-handled. Local gate green: `:core:test` +
  `:app:assembleDebug`. CI verdict pending on push.
- 2026-11-16 — **Waydroid smoke test attempted, blocked on root**:
  Waydroid installed (`/usr/bin/waydroid`, MAINLINE vendor) but
  Session STOPPED; `waydroid session start` cannot run without the
  container service, which needs sudo (password is the user's). Filed
  the blocker; session state recorded here so any session can resume.
- 2026-11-16 — **A3.5 landed — A3 units complete**: store gains the
  tuning surface (`stationModes`/`isLoadingModes`/`isChangingMode`/
  `stationModeChangedTick` + private `modesStationId`, intents
  LoadStationModes/SetStationMode; previousModeID only when the cached
  modes describe the same station; the playing-station restart +
  confirmation toast is A4 wiring, documented in the store) +
  `ui/TuneStationSheet.kt` (mode rows with Premium capsule +
  checkmark, selectability via `isSelectable(isSubscriber)`, footer
  "Changing modes starts a new song."/"Changing mode…", inline error
  section, no-options/error/loading states, tick-dismiss) + the Tune
  Station… context item (quickmix-guarded) + its sheet host. Local
  gate green: 372/372 + APK. **A3 milestone code-complete** — CI
  verdict pending on this push, then Waydroid smoke test.
- 2026-11-16 — **A3.4 landed**: store gains the search/create surface
  (`searchResults`/`isSearching`/`genreCategories`/`isLoadingGenres`/
  `stationCreatedTick`, intents SearchStations/CreateStation/
  CreateGenreStation/LoadGenreStations; search cancel-supersede via
  Job cancel + CancellationException rethrow, local append deduped by
  id like pithos, tick bump = the sheets' dismiss signal) +
  `ui/AddStationView.kt` (search field with the 350 ms
  LaunchedEffect debounce, ≥2-chars policy, kind icons mic/note/radio,
  song captions from subtitle, plus/spinner on rows, banner +
  prompts) + `ui/BrowseStationsSheet.kt` (category list → internal
  drill-down with BackHandler, tick-dismiss, error/empty states) +
  StationsView grows the toolbar Add button, the Browse Pandora
  Stations row, the empty-state Add button, and the two
  ModalBottomSheet hosts; `RowPressableButton` gains `strong` (the
  fuller `PressableButtonStyle` dip where iOS chose it). Local gate
  green: 372/372 + APK.
- 2026-11-16 — **A3.3 landed**: `ui/TransportGlyph.kt` (full Canvas
  port of the drawn transport family — play/pause/next/stop/back15
  with the rounded-polygon quadratic-corner math one-for-one;
  back15's "15" uses sans-serif-round) + StationsView hero (last-played
  card, up to 240dp, double shadow incl. the accent glow, 58dp accent
  play circle with the drawn glyph + Crossfade swap + press dip —
  play action is A4 wiring; hero is unreachable until A4 populates
  lastStationId, documented in the header) + edit-mode drag reorder
  (toolbar SwapVert toggle → trailing DragHandle grip on rows,
  `detectDragGestures` moves rows one slot at a time through the
  store's MoveStation intent with finger-tracking offset correction +
  `animateItem` placement; iOS auto-scroll past the edge is lift-and-
  repeat here, documented). Local gate green: 372/372 + APK.
- 2026-11-16 — **A3.2 landed**: `ui/MainTabView.kt` (Home/Radio/
  Settings shell, `RowScope.TabItem` with accent tinting; Radio/
  Settings quiet named shells until A7/A8) + `ui/StationsView.kt`
  (large title, loading/empty/error states with Retry, pull-to-refresh
  via `PullToRefreshBox`, explicit-content notice row, station rows
  with artwork/badges/quickmix glyph/shared icon, long-press context
  menu with working Rename + Delete dialogs incl. the quickmix +
  thumbprint guards, non-blocking bottom error banner with dismiss) +
  `ui/CachedArtwork.kt` (Coil 3 port: recessed tile → spinner →
  fallback glyph states) + `support/Haptics.kt` (light/medium port) +
  `Theme.kt` grows `amphoraCardRow` + `RowPressableButton` (the
  Theme.swift list-language ports). `RootView`'s `PlaceholderHome`
  deleted — signed-in now shows the real shell. Local gate green:
  372/372 + APK.
- 2026-11-16 — **user directive recorded**: device testing via Waydroid
  ONLY (no emulator), no subagents (standing).
- 2026-11-16 — **A3.1 landed**: `persistence/PreferencesStore.kt`
  (kotlinx-serialization JSON in `filesDir/preferences.json`, atomic
  best-effort save, fail-closed load; fields mirror the Swift file so
  names survive) + `AmphoraStore` stations state layer: `stations`/
  `isLoadingStations`/`isMutatingStations`/`currentStation`/
  `skipLimitStationId`/`isExplicitContentFilterEnabled`,
  `featuredStation`, `preferences` StateFlow, intents (refresh/rename/
  delete/move/dismissError), `displayOrder` port (QuickMix first →
  stored order → A–Z, id tiebreak), post-sign-in
  `refreshUserSettings` → `refreshStations` on both restore and login
  paths. Local gate green: 372/372 + APK.
- 2026-11-15 — session 1: plan approved (native Kotlin + Compose +
  Media3, full parity, repo `~/code/Amphora-APK`). AGENTS.md + QUEUE.md
  created (commit `6f92f4a`). User additions: success = green GitHub
  build, no user feedback expected between units, fire-and-continue
  while CI runs → `.github/workflows/android-build.yml` added
  (`:core:test` + `:app:assembleDebug` + APK artifact).
- 2026-11-15 — **A0 landed**: Gradle skeleton (`:core` pure Kotlin/JVM +
  `:app` Compose), placeholder MainActivity (dark, iOS-palette colors),
  manifest (cleartext traffic, media-playback permissions, portrait
  lock), adaptive launcher icon generated from the iOS AppIcon via
  `Tools/gen_android_icons.py`, wrapper 8.14.3 copied from
  speechnotes-android. Local gate green: `:core:test` 2/2 +
  `:app:assembleDebug` → `Amphora-debug.apk`.
- 2026-11-15/16 — **A1 landed, unit by unit** (A1.1→A1.13, every push
  green on GitHub): PandoraCrypto (vectors byte-exact incl. Schneier
  KAT) · URLBuilder/ResponseEnvelope/errors · transport seam +
  LegacyPandoraClient · Station/StationOrder/RadioStationIdentity ·
  Feedback/Playlist/Track (quality promotion) · MusicSearch/
  GenreStations/Advertisement · ArtworkURL/SongArtwork/ArtworkColors
  (same HSV derivation → identical theming) · PlayHistory/UserSettings/
  SleepTimer · **SessionManager** (actor→Mutex, 1001 replay-once, all
  deferred suites) · Lyrics trio (LRC parser, lrclib, translation
  alignment contract, romanization gates, fallback chain) · LastFm
  (MD5 signing, scrobble policy) · RadioBrowser/RadioStreamMetadata
  (ICY state machine, mirror rotation). **372/372 green in `:core`.**
- 2026-11-16 — **A2 landed (auth)**: `ui/Theme.kt` (the full
  Theme.swift token port — 6 appearances × 5 accents, radii, gradients,
  press styles; `ThemeController` grows its persistence in A8);
  `pandora/OkHttpTransports.kt` (one shared OkHttpClient + cookie jar;
  Pandora POST/GET/modes/radio/Last.fm adapters with the URLError
  reason classification ported: timeout/unreachable/network failure);
  `pandora/CookieCsrfProvider.kt` (the app-side half of the
  CookieCSRFProvider split); `pandora/KeystoreSessionStore.kt`
  (AES-GCM in AndroidKeyStore, record sealed in
  `filesDir/session-session.seal`); `store/AmphoraStore.kt` (auth
  phase StateFlow, login/restore intents, the full `userMessage(for:)`
  error-copy port + session-dead return-to-sign-in);
  `support/AppLog.kt` (logcat + ring buffer; file mirror + crash tail
  in A8); `ui/LoginView.kt` + `ui/RootView.kt` + `MainActivity`
  rewired (restore on launch, phase switch). Local gate green:
  372/372 `:core:test` + `:app:assembleDebug`.
- **HANDOVER (2026-11-16, end of session 1)**: A0–A2 code-complete.
  Next agent starts A3 (stations UI) — read AGENTS.md, then QUEUE.md,
  then the iOS `MainTabView.swift`/`StationsView.swift` before writing
  any Composable. No subagents. Commit every green unit. CI green =
  the verdict; the Waydroid smoke test listed above is owed before
  A4's "it works" claim. `PlaceholderHome` in RootView is the only
  user-reachable placeholder (explicitly an A3 stub — replace it
  first).
- **Known port deltas** (each documented in its file header):
  URLError classification + CookieCSRFProvider (URLSession cookie jar)
  move to the app-side OkHttp adapter (A2); the seven-test gap vs the
  iOS 379 comes from platform-only assertions and the two Swift
  `stations(_:)` overloads collapsing to `stationsByCountryCode`/
  `stationsByTag` (JVM erasure).
- 2026-11-15 — **A0 landed**: Gradle skeleton (`:core` pure Kotlin/JVM +
  `:app` Compose), placeholder MainActivity (dark, iOS-palette colors),
  manifest (cleartext traffic, media-playback permissions, portrait
  lock), adaptive launcher icon generated from the iOS AppIcon via
  `Tools/gen_android_icons.py`, wrapper 8.14.3 copied from
  speechnotes-android. Local gate green: `:core:test` 2/2 +
  `:app:assembleDebug` → `Amphora-debug.apk`.

## Environment Notes (permanent)

- Version pair proven on this machine (speechnotes-android): AGP 8.9.1 +
  Kotlin 2.4.20 + compose BOM 2026.09.00, with the app module's
  `resolutionStrategy.force` block pinning Compose to the 1.9.x line /
  material3 1.3.2 / icons 1.7.8 (BOM 1.12.x needs AGP 9). JDK 17 pinned
  user-level in `~/.gradle/gradle.properties`
  (`org.gradle.java.home=~/tools/jdk-17.0.13+11`); CI supplies its own
  JDK — nothing JDK-specific is committed.
