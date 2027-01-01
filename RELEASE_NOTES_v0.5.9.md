# Arabic Path v0.5.9

Phase 3 safe polish from the Emil design skills audit. No identity change, no features removed.

- Haptics: small vibration same-frame with feedback — reject on wrong answers, confirm on join, game over and whiteboard pass, tick on tile snap and update-card page change. Respects system haptic setting, with a Settings toggle.
- Game input lock no longer hides press feedback; feedback windows shortened to animation length.
- Pop and shake retarget smoothly from the current position and end exactly at rest.
- Update card drag rubber-bands past 48dp, stronger at first/last page; snap speed scales with distance.
- Reduced motion: press feedback becomes opacity instead of nothing.
- Typography: titles tighter tracking and leading, captions airier — Latin/Nepali only, never Arabic (joining stays intact).
- Game over: check, title, score and mistakes stagger in; buttons tappable immediately.

Same signing key — installs over v0.5.8 keeping progress. Static-verified only, phone test pending.
