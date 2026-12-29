# Arabic Path v0.5.6

Safe design fixes from the App Design Playbook audit (Bishal approved 29 Dec 2026). No identity change, no features removed.

## Fixes
- Keyboard: Talk typed line, Words search and the API-key field now stay visible above the keyboard (adjustResize + scroll-to-focus). Bottom nav hides while typing so it cannot cover the input. No double padding.
- Readability: sand-coloured small text ("13 words", streak, Save/Saved, Due today, coins, game best/lock lines) now uses a darker sand ink that passes contrast (5.27:1). Captions have a 12sp floor, nav labels included.
- Arabic text direction: pure-Arabic words/letters are explicitly right-to-left even inside left-to-right rows.
- Touch targets: chips, back button and nav items are now 48dp hit areas.
- Disabled states are real: "Review now" with 0 due words, and Talk Send/Hint/suggested replies while the AI is thinking, are visibly disabled and not tappable. Duplicate Talk sends are blocked at the handler too.
- Icons: a missing icon can no longer ship invisible (visible sand fallback); decorative icons beside labels no longer repeat the label to screen readers.
- Empty states: Words search (with Clear search), Saved (with Browse words) and Smart review share one clear empty-state card.

## Unchanged
- Prototype identity, cards, 3D clay icons, colours and all features unchanged. Card flattening/spacing migration deliberately not done (mockup-first).
- Updater still reads the real installed version from Android; v0.5.5 updater-loop fix, spinner hang guard and one-step Back kept.
- Same signing key — installs over v0.5.5 keeping progress.

Static-verified only (clean build, signing certificate match, APK badging/zipalign checked). Phone test pending: Talk + Words keyboard first.
