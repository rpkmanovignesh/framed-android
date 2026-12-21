# Framed

**Become a better photographer.**

Framed is a camera-first photography app for Android. It pairs a full viewfinder with a live frame assist, a library of pose guides, and a film-inspired darkroom so you can plan a stronger frame, take it, and finish it without leaving the app.

Everything runs on your phone: no account, no cloud sync, no ads and no network permission.

## Download

Grab the signed APK from the [Releases](../../releases) page. Android 8.0 (API 26) or newer is required. The app is portrait, works offline, and stores your library on the device.

## What You Can Do

### Camera & frame assist
- Live CameraX preview with front and back camera switching, tap-to-focus and metering, 1× / 2× / 3× zoom, flash modes, 3 or 10 second self-timer, and four crop ratios (3:4, 4:5, 1:1, 9:16).
- **Scan / Auto frame:** scans luminance, color and edges on-device, finds the main subject and suggests a balanced frame anchored to a rule-of-thirds or golden-ratio point.
- **Your frame:** drag the viewfinder to draw your own frame. **Adjust frame:** drag to move it or use the corner handles to resize it before shooting. The marked frame is the exact crop saved to the photo.
- **Live tracking & guidance:** the subject box follows motion with temporal smoothing while the guidance card shows composition score, move/tilt directions, zoom or move-closer advice, level warnings and actionable exposure suggestions.
- **Grids & level:** rule-of-thirds or golden-ratio grid, plus a spirit level for straight horizons.
- **Shutter lock:** the shutter ring glows teal and gives a haptic when the marked frame is lined up and level.
- **Pose overlay:** choose one of 30 original pose silhouettes and ghost it over the live preview while you direct your subject.

### Guides
- **8 composition lessons:** Rule of Thirds, Leading Lines, Frame Within a Frame, Negative Space, Symmetry & Balance, Spiral Flow, Layers & Depth and Chasing Light. Each lesson has a custom diagram, a short explanation, a field drill and a three-point check. Mark lessons as practiced and track progress.
- **30 poses across 5 categories:** Portrait, Standing, Sitting, Street and Selfie, each with an original silhouette drawing, posing cue and practical tip. Send any pose straight to the camera as an overlay.

### Film darkroom
- **10 film looks:** Natural, Warm 400, Golden Hour, Faded, Coast, Night Bloom, Silver Mono, Cinema, Instant and Editorial.
- **Manual adjustments:** exposure, contrast, saturation, temperature, tint, fade, grain, halation and vignette.
- **Frames:** none, white, black, paper with caption strip, or spec sheet with camera metadata. Optional amber date stamp.
- **Re-editable library:** every edit is saved with the original photo, so you can come back and change it later. Tap Compare to see the unedited frame.
- **Export to Photos:** save a rendered JPEG to `Pictures/Framed` at high (2560 px) or standard (1920 px) long edge, with the frame and effects baked in.

### Library
- Thumbnail grid with look and frame labels, favorite toggle, delete with confirmation, and chronological ordering.
- Import an existing photo from your device through the Android photo picker and edit it in the same darkroom.
- Everything is stored locally in app-private storage; uninstalling removes the library.

## Tech Stack

- Kotlin 2.1 with Jetpack Compose (Material 3, Foundation, Animation, Navigation Compose 2.8.5)
- CameraX 1.4.1 for preview, capture and Y-plane analysis
- Single-activity architecture with `AndroidViewModel`, `StateFlow` and immutable UI state
- Compose `Canvas` artwork for lesson diagrams, pose silhouettes and viewfinder overlays
- Bitmap rendering pipeline for color matrices, grain, halation, vignette, frames and captions
- Preferences DataStore for settings, onboarding and lesson progress
- File-based local library with JSON metadata and JPEG originals/thumbnails
- Gradle 8.11.1, Android Gradle Plugin 8.7.3, JDK 17
- `compileSdk` / `targetSdk` 35, `minSdk` 26

## Project Layout

```
app/src/main/java/com/rpkmanov/framed/
├── FramedApplication.kt        Application wiring for repositories and fonts
├── MainActivity.kt             Edge-to-edge host and splash screen
├── assist/
│   ├── AssistModels.kt         Normalized frames, readings, goals, hints and guide state
│   ├── SceneAnalyzer.kt        Luma/chroma saliency, subject box and lighting metrics
│   ├── SceneTracker.kt         Temporal smoothing, tracking and brief lost-subject hold
│   ├── AutoFrameFinder.kt      Anchored auto-frame candidate scoring
│   └── AssistGuide.kt          Live movement, zoom, level and exposure guidance
├── camera/
│   ├── CameraController.kt     CameraX binding, capture, zoom, exposure and YUV analysis
│   └── PreviewGeometry.kt      Rotation, mirror and aspect mapping for preview samples
├── data/
│   ├── Models.kt               Library, settings, look, lesson and pose models
│   ├── FilmLooks.kt            Ten film look presets
│   ├── LearnContent.kt         Eight lessons and thirty poses
│   ├── SettingsRepository.kt   DataStore-backed preferences and progress
│   └── LibraryRepository.kt    Local photo library with JSON metadata
├── media/
│   ├── CropMath.kt             Capture aspect crop calculations
│   ├── ImageMath.kt            Color matrix builder for adjustments
│   └── ImageRenderer.kt        Decode, render, thumbnail and Photos export pipeline
└── ui/
    ├── AppViewModel.kt         Settings, library, import and favorites
    ├── CameraViewModel.kt      Camera state and capture saving
    ├── EditorViewModel.kt      Edit state, save and export
    ├── FramedApp.kt            Navigation, bottom bar and onboarding gate
    ├── art/                    Lesson diagrams and pose silhouettes
    ├── components/             Shared buttons, chips, sliders, dialogs and thumbnails
    ├── screens/                Camera, Library, Guides, Editor, lesson, pose, onboarding, settings
    └── theme/                  Palette, typography and Material theme
```

## Building

Requirements: JDK 17 and Android SDK Platform 35 with Build-Tools 34/35.

```bash
./gradlew testDebugUnitTest     # JVM unit tests
./gradlew lintDebug             # Android lint
./gradlew assembleDebug         # debug APK -> app/build/outputs/apk/debug/
./gradlew assembleRelease       # minified release APK -> app/build/outputs/apk/release/
```

The debug build uses the `com.rpkmanov.framed.debug` application id so it can sit beside a release install.

### Release signing

The release build reads four environment variables at configuration time:

| Variable | Purpose |
| --- | --- |
| `KEYSTORE_FILE` | Path to the release keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

When all four are present the release APK is signed with that key. Without them, a local release build falls back to debug signing so it can still be installed for testing.

## Continuous Integration and Releases

`.github/workflows/android.yml` runs on every push and pull request to `main`:

1. unit tests (`testDebugUnitTest`)
2. Android lint (`lintDebug`)
3. debug APK build, uploaded as the `framed-debug-apk` artifact along with test and lint reports

Pushing a version tag such as `v1.1.0` also runs the release job. It decodes the keystore from repository secrets, builds the minified signed APK, verifies the signature with `apksigner`, generates `SHA256SUMS.txt`, uploads the release artifact and publishes a GitHub Release with the APK and checksum attached.

Repository secrets required for a signed release:

- `KEYSTORE_BASE64` — base64 of the keystore file
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

## Testing

The JVM unit suite covers the pure logic behind the app:

- color matrix behavior for neutral, saturated, exposure, temperature, fade and clamping cases
- frame assist: saliency and subject extraction, chroma cues, temporal tracking, lost-subject hold, auto-frame scoring, guidance, exposure/zoom/level suggestions and coordinate helpers
- preview geometry: rotation, front-camera mirroring and aspect center-crop mapping
- centered and normalized crop calculations for landscape, portrait and arbitrary aspect ratios
- film look catalog integrity and fallback behavior
- lesson and pose content completeness, unique ids, category coverage and lookups
- adjustment clamping and model invariants

## Assets and Licences

- Source code, interface, lesson diagrams and pose illustrations: original work for this project, released under the [MIT License](LICENSE).
- Typefaces: **Bebas Neue** (Dharma Type), **Barlow** and **Barlow Condensed** (The Barlow Project Authors), and **Space Mono** (The Space Mono Project Authors), all under the SIL Open Font License 1.1. Full licence texts are in [`licenses/fonts`](licenses/fonts).

## Privacy

Framed makes no network requests and collects nothing. See [PRIVACY.md](PRIVACY.md).
