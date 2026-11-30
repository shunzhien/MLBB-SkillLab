# MLBB SkillLab

Android companion for mechanical training in Mobile Legends, initially focused on Fanny, Ling, Lancelot, and Hayabusa.

## MVP 0.1
- Native Android app using Kotlin and Jetpack Compose
- Dark premium blue/violet dashboard
- Hero selector for four supported heroes
- User-approved screen capture using Android MediaProjection
- Movable floating assistant overlay
- GitHub Actions debug APK build

## Build
1. Open the **Actions** tab and enable workflows if prompted.
2. Run **Android Debug APK** or push a commit to `main`.
3. Download the `MLBB-SkillLab-debug-apk` artifact from a successful run.
4. Extract it and install `app-debug.apk` on the Android phone.

## Samsung S23 Ultra setup
1. Install and open the app.
2. Tap **Enable floating assistant** and grant *Appear on top*.
3. Tap **Start screen capture** and approve Android's system prompt.
4. Open Mobile Legends. Drag the floating bubble to a convenient position.
5. Stop capture from the app when finished.

## Privacy and game integrity
- Screen capture begins only after explicit Android system consent.
- This MVP acquires and immediately discards frames locally; it does not save or upload screenshots.
- The overlay is informational only. It does not inject into MLBB, automate taps, read game memory, or change in-game settings.
- Avoid capturing private messages, payment screens, or other sensitive content.

## Roadmap
1. Validate the Android foundation on S23 Ultra.
2. Add local computer-vision detection for training-relevant screen events.
3. Implement repeatable sensitivity tests and hero-specific drills.
4. Add opt-in practice history and coach feedback.

Automatic recognition and personalized sensitivity recommendations are not implemented yet. They must be validated using real gameplay samples and controlled tests before being presented as accurate.
