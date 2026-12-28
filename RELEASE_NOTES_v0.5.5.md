# Arabic Path v0.5.5

Fix release for the updater loop reported on v0.5.4: even after updating, the "Arabic Path v0.5.4 — You have v0.5.3" card showed again on every app open.

## Root cause
- The app compared the latest GitHub release against a hardcoded version string inside the code. v0.5.4 was an icon-only release and that string was never bumped — it still said "0.5.3". So the installed v0.5.4 always thought v0.5.4 was newer than itself and re-prompted forever.

## Updater fixes
- The app now reads its real installed version from Android's package info, never a hardcoded string, so this mismatch cannot happen again. The update card is never shown when the installed version is equal to or newer than the latest release.
- "Later" now snoozes that version for 24 hours instead of showing again on the next open. Dismissing the card with Back counts as Later.
- "Skip version" permanently hides that version; only a newer release will be shown.
- After tapping "Download & install", that version is not prompted again automatically.
- Background check on app open stays, silent when up to date, offline, or on API error. Settings → "Check for updates now" still reports "You are on the latest version".
- Duplicate update cards are prevented.

## General
- New Option 3 icon from v0.5.4 unchanged. No features removed; v0.5.1 hang/glitch spinner guard and one-step Back kept.
- Same signing key — installs over v0.5.4 keeping progress.

Static-verified only (clean build, signing certificate match, APK contents and icon files checked, version-compare tests passed). Phone test pending: install v0.5.5, open the app twice — no update card should appear.
