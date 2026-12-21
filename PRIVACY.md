# Privacy

Framed is built to work entirely on your device.

- **No data is collected.** The app has no analytics, crash reporting, advertising or telemetry libraries.
- **No account is required.** There is no sign-in, cloud sync or social feature.
- **No network access is requested.** The manifest does not ask for the `INTERNET` permission, so photos and settings never leave your phone through the app.
- **Camera use stays on-device.** The viewfinder is processed locally in memory to track the subject, suggest framing and guide movement, zoom, level and exposure. Photos taken through a marked assist frame are cropped to that frame when saved; analysis frames are not stored or uploaded.
- **Photos and edits stay in app-private storage.** Captured and imported photos, thumbnails and edit metadata are stored inside the app's private files directory. Uninstalling the app removes them, unless Android device backup is enabled for the app.
- **Photos export only when you ask.** Tapping Export renders the edited image and writes a JPEG to your device's Photos collection under `Pictures/Framed` using Android's MediaStore.
- **Preferences stay local.** Settings, onboarding state and practiced-lesson progress are stored locally in Android DataStore.
- **No third-party services receive information from the app.**

The app requests these permissions:

- `CAMERA` to show the live viewfinder and take photos. You can use the rest of the app without it, including importing photos from your library.
- `VIBRATE` for optional haptic feedback, which can be turned off in Settings.
- `WRITE_EXTERNAL_STORAGE` only on Android 9 and older, to save exported photos to `Pictures/Framed`.

Questions about this policy can be raised in the repository's issue tracker.
