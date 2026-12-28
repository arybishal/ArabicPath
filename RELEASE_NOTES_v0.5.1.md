# Arabic Path v0.5.1

Fix release for the screen glitch + app hang reported on v0.5.0 (switching screens, especially going to Audio, showed overlapping screens and the app hung until closed).

- Root cause found and fixed: Android fires a spinner's selection callback once when it first appears. On the Audio screen, each class picker (Conversation / Numbers / Lessons) acted on that first callback, flipped the selection and rebuilt the Audio screen — forever. That rebuild loop was the overlapping-screen glitch and the hang. Pickers now ignore the initial/duplicate callback and only react to a real change.
- Clean screen switching: the new screen is built first and swapped in one step, old-screen animations are cancelled, so no overlapping ghost on tab switches or Back.
- Audio safety: leaving the Audio tab stops playback and its timers; only one playback session at a time; bundled audio now prepares asynchronously (no blocking prepare on the UI thread); duplicate next-step timers are ignored.
- Faster screens: Conversation/Numbers/Words data is parsed once and cached instead of re-reading JSON on every screen build and audio step.
- No features removed. Same signing key as v0.4.1/v0.5.0 — installs over the old version keeping progress.

Static-verified only (clean build, signing certificate match, APK contents checked). Phone test pending: open Audio, play Conversation Audio, switch tabs mid-play, press Back — screens should switch cleanly with no overlap and no hang.
