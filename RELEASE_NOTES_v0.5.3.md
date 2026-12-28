# Arabic Path v0.5.3

Fix release for Bishal's report: in the Lesson listening quiz the play icon stayed a play icon while playing and while paused — the state never changed.

## Play/pause state fixed app-wide
- Root cause: the lesson/quiz player used a static play picture that was never told when audio started, paused or finished. Every play control is now registered with the audio engine and redraws from real state.
- Playing shows a pause icon (and "Pause" label on text buttons); paused shows play/"Resume"; finished or stopped returns to play. Updates on completion, error, starting a new item (previous item resets), and leaving the screen (audio stops, no stuck icon).
- Controls audited and fixed: Lesson listening quiz player, Audio class main button + row buttons + headphone header, Words/Saved rows, Basics letter Listen, joining/reading/grammar Listen buttons, Today's word Listen, Speak original-voice and your-recording rows (recording now pauses/resumes too), Slow buttons, Talk Repeat/Slow, quiz listening, Smart review player, Listen & Tap and Number Rush players, Conversation Choice Listen.
- Slow playback now runs through the same engine (0.75× rate), so its button also shows Pause/Resume correctly.

## Lesson player polish (from the same screenshot)
- Waveform animates while playing and the played bars fill in sand as the phrase progresses; it resets when playback ends.
- "replay" tiny text is now a proper Replay pill button that restarts the phrase.
- The heart at top right is labelled Save/Saved, so its state is clear.

## General
- v0.5.1 hang/glitch spinner guard kept; one-step Back unchanged; no features removed.
- Same signing key as v0.5.2 — installs over keeping progress.

Static-verified only (clean build, signing certificate match, APK contents checked: 671 bundled audio, 18 3D icons). Phone test pending: play a lesson phrase — icon must turn to pause, tap again to pause, finish returns to play.
