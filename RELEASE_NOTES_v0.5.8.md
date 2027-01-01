# Arabic Path v0.5.8

Phase 2 safe fixes from the Emil skills implementation (Bishal approved 1 Jan 2027). No identity change, no features removed. Grid/content-cap/basics-strip mockup items deliberately not included.

## Fixes
- Audio controls are weighted (Prev / Play / Next share width), so nothing clips on 320/360dp screens; repeat chips and row Play buttons shrink to fit.
- Rotation and font-scale changes rebuild the same screen in place; screen, lesson/letter/quiz/audio/whiteboard/game/Talk indices and Back history survive process death via saved state.
- Update card: fixed-height feature area with internal scroll, whole card scrollable and height-capped in landscape so Download/Later/Skip stay reachable. Swipe still tracks the finger.
- Bottom nav wraps to its content (minimum 68dp), content bottom padding derived from it (108dp), keyboard reduces padding and fades the nav out/in.
- Scroll: same-screen rebuilds and Back restore position without jump; forward screens start at top; Talk scrolls to the newest turn. Long AI messages clamp to 6 lines, tap to expand.
- Words search renders detached and swaps in one step, capped at 30 rows with Show more; rows shrink (smaller Play/heart) and Arabic/Roman wrap to 2 lines instead of clipping.
- Whiteboard result area reserves its height (no layout jump); the +3 coin/goal award is once per target, repeated Check taps cannot farm coins.
- Content buttons wrap to 2 lines; plurals correct (1 word / 2 words); coin/score numbers grouped with tabular figures in HUD.
- Meaning-voice note and Up next reserve their heights, so the Audio card does not jump as playback advances.
- Talk errors are plain language (offline pre-check, key not accepted, model not found, rate limit, server problem, timeout); search/API-key/Talk fields have proper keyboard actions (Search/Done/Send, Send key sends the line).

## Unchanged
- Prototype identity, cards, 3D clay icons, colours, v0.5.7 motion, keyboard handling, spinner guard, one-step Back, updater reading the real installed version.
- Same signing key — installs over v0.5.7 keeping progress.

Static-verified only (clean build, signing certificate match, APK badging/zipalign checked). Phone test pending: rotate on Audio/Talk, 320dp-width Audio controls, Talk offline error, Words Show more.
