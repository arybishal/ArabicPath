# Arabic Path v0.5.7

Safe motion fixes from the Emil Kowalski design-engineering audit (Bishal approved 1 Jan 2027). No identity change, no features removed.

## Fixes
- Press feedback now lands when your finger touches (scale 0.97, 120ms) on buttons, cards, tiles, rows, nav and icons. Before, the bounce started on release and the screen change cancelled it, so taps felt dead.
- Game feedback is visible: Memory card flip, wrong-answer shake and correct-tile pop now finish before the screen rebuilds. Double-taps are guarded while feedback plays.
- One motion system: strong ease-out curve and duration tokens (press 120ms, pop 200ms, shake 180ms, dialog 200/160ms) instead of Android's default slow-start curve everywhere.
- Pop starts at 0.92 with no overshoot on frequent taps; overshoot kept only for the game-over check.
- Hero letter no longer floats in an endless loop.
- Waveform animates per frame (was ~11fps), reuses its paint, and stays static under reduced motion.
- Mic pulse repeats gently (1.06) while recording/listening and stops when the state ends.
- Toasts are short; duplicate game toasts removed where the shake already says it.
- Update card swipe follows your finger 1:1, understands flick velocity, and slides 200ms.
- Dialogs fade/scale in (200ms) and out (160ms).
- Whiteboard: interrupted strokes are discarded instead of committed, a second finger is ignored, rapid "Show me" taps no longer race, paint reused.

## Unchanged
- Prototype identity, cards, 3D clay icons, colours and all features unchanged. Screen-transition direction and game-over stagger deliberately not done (mockup-first).
- Letter Catch gravity, whiteboard 1:1 stroke tracking, atomic screen swap, spinner hang guard, one-step Back, keyboard fixes and updater version reading kept.
- Same signing key — installs over v0.5.6 keeping progress.

Static-verified only (clean build, signing certificate match, APK badging/zipalign checked). Phone test pending: press feel, Memory flip, Talk mic pulse first.
