# Nugget Snooker – Android app

The club scoreboard (`snooker/standalone/index.html`) packaged as an offline Android app
for Samsung phones and tablets. Package name `hr.nugget.snooker`, Android 7.0 or newer.

What the app adds over the web page:
- Works fully offline (fonts are bundled, no internet needed).
- Its own icon on the home screen, opens full screen, screen stays on during a match.
- Voice input uses Android's speech recognition (asks for the microphone the first time 🎤 is tapped).
- Tablets: the layout scales to the screen size (up to Galaxy Tab Ultra); in landscape the scoreboard is on the left and the points pad on the right.
- Samsung's system font size setting does not distort the layout.

Scores are stored on each device, like the web version. Scores already typed into the
browser version do not move into the app.

## Install on a Samsung phone or tablet

1. On the Samsung device, sign in to GitHub in Chrome and open https://github.com/Phistaa/nugget-snooker-android/releases/tag/latest, then tap `NuggetSnooker.apk` to download it. (Or copy the APK over with Quick Share, a USB cable or Google Drive.)
2. Open **My Files** → **Downloads** (or wherever it landed) and tap `NuggetSnooker.apk`.
3. If asked, allow **Install unknown apps** for the app you opened it from (My Files or Chrome), then go back and tap **Install**.
4. If Samsung says the install is blocked by **Auto Blocker**: Settings → Security and privacy → Auto Blocker → turn it off, install, then turn it back on.
5. If Google Play Protect warns that the app is unknown: tap **More details** → **Install anyway**.
6. Open **Nugget Snooker** from the home screen.

To update later, install the newer APK the same way. Scores are kept, because every version is signed with the same key (`app/release.jks`). Do not lose that file.

## Rebuild after the web app changes

```
python3 tools/prepare_assets.py ../standalone/index.html   # copies the web app in, offline
```
Then build with either:
- **Android Studio**: open this folder, Build → Generate App Bundles or APKs → Build APK(s), choose `release`.
- **GitHub** (set up in Phistaa/nugget-snooker-android): every push to `main` builds `NuggetSnooker.apk` and publishes it as the `latest` release.
- **Command line** with the Android SDK installed: `gradle :app:assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.

Files:
- `app/src/main/java/hr/nugget/snooker/MainActivity.java` – WebView host and the speech bridge.
- `tools/speech-shim.js` – makes the page's Web Speech code talk to Android's recognizer.
- `tools/tablet.css`, `tools/tablet.js` – the tablet layout and screen-size scaling.
