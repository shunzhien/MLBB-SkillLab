# MLBB SkillLab

Android practice companion for Mobile Legends mechanics, initially focused on Fanny, Ling, Lancelot, and Hayabusa.

## Version 0.6 foundation
- Native Android app using Kotlin and Jetpack Compose
- Dark premium blue/violet dashboard
- Hero selector for four supported heroes
- Swipe test pad measuring touch-drag distance and duration
- Hero-specific drill checklist with manually recorded clean repetitions
- 10-target tap challenge measuring touch response time
- Latency Lab: 30-tap touch-down-to-next-app-frame estimate with average, P95, and maximum results
- Joystick drag diagnostic: up to 120 movement-event-to-next-frame samples with average and P95 summaries
- Rapid touch re-entry diagnostic: 30 tap-release-tap gestures with app-observed touch-down counts, re-touch gaps, and touch-to-next-frame timing
- Local practice totals and rule-based offline coaching suggestions
- User-approved screen capture using Android MediaProjection
- Draggable floating assistant with expandable quick menu, open-app shortcut, collapse and stop controls
- Screen-capture notification with a one-tap stop action
- GitHub Actions debug APK build

## Build and install
1. Open the **Actions** tab.
2. Select the latest **Android Debug APK** workflow run.
3. Download the `MLBB-SkillLab-debug-apk` artifact.
4. Extract the ZIP and install `app-debug.apk` on the Android phone.

## Samsung S23 Ultra setup
1. Install and open the app.
2. Tap **Enable floating assistant** and grant *Appear on top*.
3. Tap **Start screen capture** and approve Android's system prompt.
4. Open Mobile Legends and check the overlay remains visible.
5. Stop screen capture from SkillLab when finished.

## Important measurement limits
- Swipe speed is calculated from drag distance and duration inside SkillLab's test pad. It is not a direct reading of MLBB's internal sensitivity.
- The practice multiplier is an in-app reference only; it does not change MLBB settings.
- Hero drill repetitions are self-reported. The app does not yet detect whether a cable, dash, wall jump, shadow or combo was executed correctly in the game.
- The 10-target challenge measures taps within SkillLab, not in-game aiming accuracy.
- Latency Lab measures app-level touch-down-to-next-frame estimates for taps, joystick-like drags, and rapid re-touch gestures. It is not a direct reading of MLBB latency, the touch controller, network ping, or server response.
- Rapid touch re-entry counts separate touch-down gestures received by SkillLab. It cannot observe touches missed inside MLBB or prove the cause of a missed game input.
- Screen capture creates a virtual display and consumes resources even though frames are immediately discarded. Stop capture when it is not needed, especially while diagnosing game performance.
- Coach Insights are simple offline rules based on recorded practice totals, not a connected generative AI model.

## Privacy and game integrity
- Screen capture begins only after explicit Android system consent.
- The current capture service acquires and immediately discards frames locally; it does not save or upload screenshots.
- The overlay does not inject into MLBB, automate taps, read game memory, or change in-game settings.
- Practice totals are stored locally using Android SharedPreferences.
- Avoid capturing private messages, payment screens, or other sensitive content.

## Next development steps
1. Compare tap and joystick drag diagnostic results with screen capture off and on, under identical phone conditions.
2. Test the v0.6 rapid touch re-entry diagnostic on the S23 Ultra and compare repeated runs.
3. Improve floating assistant interaction and lifecycle handling.
4. Validate repeatable hero-specific drills with real gameplay samples.
5. Add optional local screen-frame analysis only after explicit user consent and device performance testing.
6. Build a sensitivity comparison workflow that recommends controlled in-game A/B tests rather than pretending to set game sensitivity automatically.
