# App Design Playbook — 10 prompts (Bishal supplied 29 Dec 2026)
Shared: inspect repo/screens/tokens first; preserve logic/data/features/brand; focused reusable changes; no unnecessary deps/deploy/spend/prod data; run checks; report changed files/decisions/tests/limits; never claim unrun tests.
1 Intentional text alignment — leading edge, RTL logical start/end, centered only empty/dialog/hero.
2 Consistent color palette — semantic tokens, brand-derived, WCAG AA contrast, status not color-alone.
3 Short meaningful headings — concise action copy, clear hierarchy, no filler, test truncation.
4 Consistent spacing — 4/8/12/16/24/32 scale, safe areas, 48dp touch targets, no clipping.
5 Remove unnecessary rounded cards — flat sections/dividers where wrapper adds nothing; radius/elevation tokens.
6 Consistent icon family — one family, optical size/stroke/state, labels for icon-only, touch targets.
7 Realistic names/images/data — coherent fixtures, mock separate from prod, empty/loading/error states, no fake metrics.
8 Consistent image treatment — ratio by role, cover/contain intentional, no stretch, reserved space, a11y text.
9 Keyboard-aware layouts — insets, scroll-to-focus, actions reachable, no double insets, test small/landscape.
10 Meaningful interaction feedback — pressed/selected/disabled/loading/success-after-completion/actionable errors, no duplicate submit, 100-250ms transitions, reduced motion.
Bonus: apply all ten as one coherent refinement pass, tokens first, test small/large, a11y text, keyboard, loading/error/success, reduced motion.
