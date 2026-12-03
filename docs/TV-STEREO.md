# TV Stereo — v3.2.6 / versionCode 28

## Interaction and layout

The bedroom TV remains an app folder on tap and opens music on hold. The existing camera first zooms to the illustrated TV. Its enlarged face then expands into a portrait, inset-safe TV bezel, rather than scaling a 360dp virtual layout down into the original landscape screen. This deliberate adaptation is what permits real native-DPI controls, album art and a lyric list on a portrait phone. All music content remains inside that enlarged TV face. Normal room rendering, furniture coordinates, app assignments, other-room music UI and the activity's Back/Home dispatch are unchanged.

The 56dp transport targets remain above 48dp even during their press-scale animation. Play is 84dp (at least 75.6dp during its press animation). The seek zone is 56dp tall and commits once on pointer release, not on every movement. It supports taps, drags, a time bubble and accessibility set-progress actions. Previous/next immediately show a switching state and an impulse; metadata stays truthful until the media session reports the next track. Play/pause is optimistic with a 1.5-second timeout and reconciles with session updates.

Only the header recognizes swipe-down dismissal. Lyrics keep vertical scrolling and seeking owns its pointer sequence. The full-screen modal intercepts room touches, disables the underlying pinch handler and blocks input through the camera's return transition. Outside taps, the close button and Android Back dismiss. System gesture and safe-drawing insets keep controls clear of edge gestures. Quick animations skips entrance delays and the CRT transition without suppressing the camera's final zoom destination.

## Renderer architecture

- `TvSpectrum.kt`: Android-independent, deterministic seeded rhythm and persistent arrays. 30ms attack, 250ms release, neighbour smoothing, bass taper, peak hold and gravity, seek/track impulses, pause decay and power envelope. Live FFT takes precedence when supplied; invalid FFT values are sanitized.
- `TvScene.kt`: a single `withFrameNanos` loop shared by the small and expanded TV. It runs only for the visible bedroom TV while the activity lifecycle is RESUMED, not behind Settings, All Apps, app folders or edit mode. Media and FFT values are sampled without per-frame flow collection/recomposition. Text position updates are throttled to 10Hz; the seek fill draws from interpolated playback position every frame.
- `TvMusicScreen.kt`: all three styles use the same envelopes. Persistent Paths/Stroke and cached gradients; frame invalidation is observed only in draw/graphics layers. Scanlines, vignette, reflection, additive glow and a separate un-clipped room-spill layer use album-derived colors. CRT line expansion and OLED luminance fade preserve the power-on concept.
- `TvMusicPanel.kt`: native-DPI TV bezel, artwork, transport, accessible seeking, style chips, page transitions and delayed/staggered content entrance. Blur uses RenderEffect on API 31+, with a filtered 12x12 artwork fallback on older Android. Dominant and vibrant artwork colors are sampled off the main thread; hardware bitmaps are copied to software before sampling. Room palette colors remain the fallback and bezel theme.
- `TvLyrics.kt`: LRCLIB states remain intact. Synced lines use tall tap targets, centered scrolling, focus/dimming and an estimated line-duration sweep. Plain, instrumental, missing/error and retry states reuse the existing renderer.

No `RECORD_AUDIO` permission has been added. `AudioVisualizerEngine` remains privacy-first and currently emits no real FFT. The renderer preserves its existing flow interface and automatically prefers live data if a permitted implementation supplies it in the future. The procedural fallback is explicitly labeled ambient, not audio capture. The compact pill and legacy non-TV overlay are deliberately unchanged.

## Honest limits

LRCLIB's existing source provides line timestamps, not reliable word timestamps. Highlighting is an **estimated line sweep**, not word-accurate karaoke. External player apps control whether transport actions succeed and when metadata arrives; no next-track title is invented.

The integrator allocates no arrays/objects per step and the custom renderer retains paths/brushes/strokes. Compose/framework/GPU internals may allocate; zero total runtime allocations and sustained 60fps cannot be certified without profiling on devices. No emulator, JDK or Android SDK is installed in this agent sandbox. The exact requested local command fails before compilation for missing Java; Android CI runs the unit-test and assembleRelease tasks with JDK 17 and SDK 35. Device performance, blur quality and system predictive-back animation require real-device verification. No performance guarantee is inferred from a successful build.

## Validation

Build: `./gradlew testDebugUnitTest assembleRelease`.

Unit tests cover stable version eligibility, changelog alignment, deterministic/different track seeds, FFT precedence, pause decay, peak bounds, finite handling of invalid FFT, impulse decay and persistent array identity.

Device checks before publishing:

1. Install over 3.2.5; confirm TV app assignments and settings survive.
2. Play/pause/resume, change tracks, seek from an external player; watch power, decay, impulses and title reconciliation. Background the launcher and inspect CPU/frame activity; resume without a time jump.
3. Switch all three styles, then open/close the TV repeatedly with regular and quick animations. Confirm no taps leak into room objects while closing.
4. Tap/drag the full seek zone, release outside, cancel with system navigation and seek with accessibility actions. Confirm the thumb does not snap back while scrubbing and the action commits once.
5. Test lyric loading, synced/plain/instrumental/missing/offline/retry, tap to seek, manual scrolling, long and duplicate lines, and track changes. Verify the active line recenters without interrupting a live drag.
6. Try every palette/room style, with/without album art and transparent/hardware art, on API 26 and 31+. Check the illustrated and voxel TV insets and room light spill.
7. Test compact phones, large font/display scaling, gesture navigation and three-button navigation. Check target sizes with Layout Inspector and TalkBack. The header owns swipe-down; lyric scrolling and scrubbing must not close the TV.
8. Test Back/predictive-back cancel/commit, Home, Settings and All Apps, then swipe between all rooms. No changes were made to activity navigation dispatch.
9. Profile a release build with frame timing and allocation tools on representative low-end hardware for each style, blur state and lyric transition. 60fps/zero-GC are validation goals, not a claimed measurement.

## Complete source delivery

Changed files are supplied in full in the repository and in the source archive delivered alongside the APK. No placeholder code or truncated file replacements are used. The CI workflow defaults to building only; publishing a stable update remains an explicit `workflow_dispatch` operation with `publish_release=true` after device acceptance.
