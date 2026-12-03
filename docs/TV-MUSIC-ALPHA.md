> **Superseded by 3.2.5 (versionCode 27).** The TV implementation is now distributed as
> [v3.2.5](https://github.com/Cooreo/LauncherAPP/releases/tag/v3.2.5).
> The missing auto-update was a publishing issue, not an alpha-version parsing bug:
> 3.3a existed only on the working branch, outside both updater sources.
> CI now supports explicit `workflow_dispatch` with `publish_release=true` to publish
> the verified 3.2.5 APK to GitHub Releases. Tests, build, signature verification and
> publication all passed. GitHub's `/releases/latest` endpoint returns v3.2.5 and its APK.
> Existing 3.2.4 users can update normally without alpha opt-in. Users who manually
> installed 3.3a must manually install 3.2.5 once: numeric version ordering remains
> correct, while the higher Android versionCode allows an in-place install.
>
> Historical alpha implementation notes follow.

# Bedroom TV music alpha — 3.3a (versionCode 26)

## Scope

- Play music: bedroom TV screen powers on and displays decorative ambient bars.
- Pause: bars stop moving and screen dims. Resume powers the screen back up.
- Tap TV: existing assigned-app folder, unchanged.
- Hold TV: camera zooms into the same TV screen for title, artist, playback controls, seeking and lyrics.
- Close or Android Back returns to the bedroom. Hold empty room space to enter furniture edit mode.
- Quick animations skips the zoom transition, but still zooms to make controls usable.
- Existing music-visualizer setting controls this feature. Other rooms keep the existing music pill.
- No audio-capture permission added. Bars are decorative, not beat detection. LRCLIB lyrics remain line-timed, not word-timed.

## Distribution

Uses the existing alpha mechanism: `3.3a` and `RoomLauncher-v3.3a.apk` are recognized as prerelease versions; users who do not opt into alpha updates must not receive them. The opt-in default is unchanged. Signing key and application ID are unchanged for in-place upgrades.

The existing build workflow runs unit tests, creates a signed APK, uploads an Actions artifact and commits the APK back to the triggering branch. A branch artifact alone is not discoverable by the in-app updater: the existing updater reads GitHub releases and the `main/releases` folder. To offer this build through the updater, publish the verified APK as a GitHub **prerelease** or merge the alpha APK into the existing releases-folder distribution. Do not label it stable. No release is automatically published by this implementation.

## Device acceptance checklist

1. Install over 3.2.4 without clearing data; verify TV folder assignments persist.
2. Enable notification access and play music from an external player. Verify the TV lights up; pause/resume and switch tracks.
3. Tap TV: assigned apps appear. Back: bedroom returns.
4. Hold TV: TV itself zooms in; test previous, pause/play, next and seeking.
5. Open Lyrics: test synced, plain, unavailable and offline states; tap a synced line to seek.
6. Close and Android Back: zoom back out without opening the app folder.
7. Hold empty bedroom space: enter edit mode and move/resize TV; repeat music test.
8. Repeat with quick animations, different room styles, small screens and large font settings.
9. Turn off music visualizer: ordinary TV folder behavior remains. Other rooms retain existing music UI.
10. Check updates with alpha disabled/enabled; stable users must not see 3.3a.

## Verification

Local `./gradlew testDebugUnitTest` cannot start in the agent sandbox because Java/Android SDK are absent. CI and device validation are required before calling this alpha verified. Added version-convention regression coverage; updated changelog assertions for 3.3a.
