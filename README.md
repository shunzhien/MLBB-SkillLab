# MLBB SkillLab

Android practice companion for Mobile Legends mechanics, initially focused on Fanny, Ling, Lancelot, and Hayabusa.

## Version 0.14 — F2 Native Touch Delegation
- Native Android app using Kotlin and Jetpack Compose
- Dark premium blue/violet dashboard
- Hero selector for four supported heroes
- Swipe test pad measuring touch-drag distance and duration
- Hero-specific drill checklist with manually recorded clean repetitions
- 10-target tap challenge measuring touch response time
- Latency Lab: 30-tap touch-down-to-next-app-frame estimate with average, P95, and maximum results
- Joystick drag diagnostic: up to 120 movement-event-to-next-frame samples with average and P95 summaries
- Rapid touch re-entry diagnostic: 30 tap-release-tap gestures with app-observed touch-down counts, re-touch gaps, and touch-to-next-frame timing
- Real Game Optimizer: live read-only display refresh rate, supported display modes, Android power-saver state, battery level, and thermal status
- Safe settings shortcuts for Android Display settings, Samsung Gaming Hub, and MLBB app info
- Per-hero control profiles for Fanny, Ling, Lancelot, and Hayabusa to record manually applied Camera Sensitivity, Skill Wheel Size, and Skill Slide Protection values
- Hero-specific repeatable Training Camp test instructions for comparing control settings
- Local practice totals and rule-based offline coaching suggestions
- User-approved screen capture using Android MediaProjection
- Draggable floating assistant with expandable quick menu, open-app shortcut, collapse and stop controls
- F2 is a visual marker aligned over the native MLBB Skill 2 hit area; it is non-touchable during play so the underlying game remains the touch target
- On Android 13+, the AccessibilityService TouchInteractionController receives the original touch interaction and calls requestDelegating() to pass the same physical gesture to the app underneath; no synthetic event or replay is used
- The marker briefly changes appearance when the original touch begins inside its area, then returns to normal when the interaction ends
- F2 position, size (44–84 dp), visibility, and reposition mode are controlled from the SL companion panel
- Android's touch-exploration accessibility capability must be enabled manually; the service delegates every touch interaction immediately so normal screen controls continue receiving input
- Floating assistant runs as a user-enabled special-use foreground service with an ongoing notification so it can remain visible when MLBB is opened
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

## Version 0.14 F2 native touch-delegation setup
1. Install and open SkillLab. Enable the floating assistant and grant Android's Appear on top permission.
2. Open SL → OPEN ACCESSIBILITY SETTINGS.
3. In Android Accessibility settings, open Installed apps / Downloaded apps → SkillLab F2 Gesture Bridge and turn it ON. Approve the touch-exploration capability if Android asks.
4. Return to MLBB Training Camp. Tap SL → MOVE F2 POSITION and align the F2 marker directly over the center of the native Skill 2 button. Release to lock the marker.
5. Touch the F2 marker and drag. Android's TouchInteractionController delegates the original physical touch stream to the game underneath; the marker gives a brief pressed indication. There is no record-then-replay step.
6. The SL panel should show GESTURE BRIDGE • READY. If not, re-enable SkillLab F2 Gesture Bridge in Android Accessibility settings.
7. Because Android touch delegation is a system accessibility feature, it briefly mediates all screen touch interactions and immediately delegates them to the app under the finger. If touch exploration conflicts with another accessibility service, disable one of the services.
8. Test in Practice / Custom mode first. F2 does not read game memory, inspect screen content, select targets, or run autonomous combos.

## Version 0.7 optimization workflow
1. Open Real Game Optimizer and note the current display refresh rate, thermal status, battery, and power-saver state.
2. Open Android Display settings and set Motion smoothness to Adaptive if appropriate for battery and heat conditions. This does not force MLBB to render at 120 FPS.
3. If a screen protector is installed, inspect the Samsung Touch sensitivity option; enable it only if needed for the protector.
4. Open Samsung Gaming Hub → Game Booster → Game optimization and compare Performance with Standard. Monitor heat and battery after each test.
5. Keep SkillLab screen capture OFF and close the floating panel during ranked matches unless actively needed.
6. In each Hero Control Profile, record the values manually applied inside MLBB. Change only one in-game control setting at a time and compare repeated Training Camp trials.
7. Use Samsung Game Booster's available per-game customization / performance monitor or MLBB's own display for actual in-game FPS. SkillLab's display refresh reading is not game FPS.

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
- F2 live touch forwarding does not inject synthetic input or use AccessibilityService. It displays a marker while Android routes the user's original touch events to the MLBB control underneath. The marker must be aligned with the native Skill 2 hit area.
- Real Game Optimizer reads public Android display, battery, power-saver, and thermal status APIs. It does not change CPU/GPU clocks, touchscreen firmware, game frame rate, or thermal throttling policy.
- Hero Control Profiles are local records of values that the user manually enters after changing MLBB settings. They do not remotely apply or inject settings into the game.
- Actual MLBB FPS must be checked using a game-side or Samsung-supported in-game monitor; the app's current display refresh rate is not a substitute.
- Practice totals are stored locally using Android SharedPreferences.
- Avoid capturing private messages, payment screens, or other sensitive content.

## Next development steps
1. Test v0.7 device status readings on the S23 Ultra against Samsung settings and Game Booster.
2. Compare per-hero in-game control settings in Training Camp with one variable changed per trial.
3. Validate whether overlays and screen capture affect frame pacing; keep both disabled during baseline gameplay.
4. Only add optional local screen-frame analysis after explicit consent and device-performance testing.
