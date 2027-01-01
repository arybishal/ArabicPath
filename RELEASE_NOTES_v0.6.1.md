# Arabic Path v0.6.1

Phase 5 safe adopt (Emil skills / ui-research). No hearts, no leagues, no study-plan/onboarding yet (mockup later).

## New
- Smart review ladder extended: 1 / 3 / 7 / 14 / 30 / 60 days. Wrong answer returns tomorrow; correct answers keep climbing; word graduates after the 60-day review. Existing due dates and stages migrate safely, nothing resets.
- Review modes rotate by stage: Listen -> Read -> Speak. Speak mode uses speech recognition with score (60%+ counts correct), with a cannot-speak fallback.
- Next-review label on review cards and word rows ("Review due today" / "Next review in N days").
- Streak counts real activity (lesson, review, game, audio), not app opens. 2 free auto-freezes per week protect missed days; freeze left shown on Today. Existing streaks carry over.

## Unchanged
- A-E Phase 4 (spatial slide, sheet pickers, join drag, large title, glass nav), identity, features, updater, one-step Back.
- Same signing key — installs over v0.6.0 keeping progress.

Static-verified only. Phone test pending: review mode rotation, speak score, streak freeze.
