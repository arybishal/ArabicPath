# Arabic Path — redesign mockup notes (28 Dec 2026, for Bishal's approval)

Mockup board: `arabic-path-redesign-mockup.png` (3516×1422, 6 phone screens).
Render script: `render_mockup.py` (Python PIL + libraqm Arabic shaping).
**Mockup only — no app code changed, no APK, no GitHub.** Build starts only after Bishal approves.

## Why redesign
Bishal (28 Dec voice call): current UI is a Duolingo copy (winding node path, mascot
bubble, bright gamified green) and does not look good. Arabic Path needs its **own**
identity. He also cannot read Arabic script at all, so reading must be taught from
zero — letters first, like कखग / अआइ in Nepali — before any word reading is expected.

## Identity: "Gulf morning / desert paper"
Calm, typography-led, adult. The artwork is the Arabic letterforms themselves —
huge glyphs on warm paper — not a mascot. Flat solid colours only, no gradients,
smaller/lighter UI, hairline warm borders, generous whitespace, one strong accent.

Anti-patterns (explicitly removed): winding lesson-node path, owl/mascot speech
bubble, Duolingo bright green, hearts/XP gamification chrome, emoji UI icons,
oversized bold type, black pill nav bar.

### Colour tokens
| Token | Hex | Use |
|---|---|---|
| paper | `#FAF6EF` | app background (warm off-white) |
| surface | `#FFFDF8` | cards |
| ink | `#1E2A26` | primary text |
| muted | `#6B7A72` | secondary text |
| teal (primary) | `#0E5F56` | deep date-palm teal — buttons, hero cards, active nav |
| teal-dark | `#0A4740` | hero glyphs, pressed states |
| teal-soft | `#DCECE7` | selected fills, nav active pill |
| sand | `#C9964A` | sparing accent: badges, weak-word highlights, review card |
| sand-soft | `#F3E5CC` | badge/review fills |
| clay | `#C4573B` | record button, weak sounds only |
| border | `#E7DECF` | hairline card borders |

Contrast: ink on paper and white on teal both pass WCAG AA for normal text;
muted is used only for secondary text ≥14sp.

### Type scale (sp, plain Views TextView sizes)
- Arabic hero glyph: 64–96 (letter detail up to ~120), Noto Naskh Arabic
- Screen title 24 bold · card title 17–18 bold · body 14–15 · caption 12–13 muted
- Nepali: Noto Sans Devanagari; Latin/Roman: system sans (Roboto) — matches the
  mockup's Noto Sans closely enough for approval purposes
- Every Arabic word always shows Roman + Nepali beside it until the learner
  graduates from that letter/word (reading support fades, never assumed)

### Shape / spacing
8dp rhythm, 20dp screen padding, cards radius 20–24dp, chips pill, buttons
48–56dp tall pill, bottom nav = plain bar with hairline top border, 5 tabs:
**Today · Basics · Words · Audio · Talk** (Settings = gear on Today, minimalist
settings screen; update card = fixed-size translucent glass-style card per
Bishal's standing updater rule, swipeable feature list).

## Reading is a main pillar
Reading sits beside listening and speaking as an equal track, not an extra:
**letters → vowel marks → joining → words → sentences**, with reading progress
(letters learned, next letter) on Home next to the daily goal. Like Nepali
reading practice (कलम, खरायो, गमला): split the word into letters, join letter
tiles in order (right-to-left), watch shapes change when joined, then read the
whole word aloud. Example on the board: قَ + لَ + م → قلم (qa + la + m = qalam, कलम).

## Basics section (own prominent tab — fundamentals first)
1. **Letters · अक्षरहरू** — Arabic "ABCD": all 28 letters, each with sound in
   Nepali + Roman (ب Baa · बा · "b" जस्तै बाबु), the 4 forms
   (alone / start / middle / final), listen button, letter-recognition quiz,
   similar-letter groups taught together (ب ت ث, ج ح خ, د ذ …).
2. **Vowel sounds · स्वर** — अ आ इ उ ए ओ equivalents: fatha (बَ ba), kasra
   (بِ bi), damma (بُ bu), sukun (بْ b्), shadda (double), tanwin (-an/-in/-un),
   each with examples on letters already learned.
3. **Joining & reading · जोड्ने नियम** — right-to-left direction, the 6 letters
   that don't join forward (ا د ذ ر ز و), how shapes change when joined,
   word breakdown letter-by-letter with the target letter highlighted.
4. **Grammar basics · व्याकरण** — pronouns (म/तिमी/ऊ = ana/anta/huwa), al-
   (the), masculine/feminine, simple verb forms, question words
   (के/कहाँ/कहिले/कति = ma/ayna/mata/kam), basic sentence order — all explained
   in simple Nepali with examples.
5. **Reading practice · पढाइ** — daily join-the-tiles word building, read-aloud
   with record-compare, short sign/menu/price reading (real Gulf daily life).

## Screens on the board → plain-Views implementation
All screens are buildable in the current native Kotlin + plain Views stack
(LinearLayout/FrameLayout/ScrollView, GradientDrawable backgrounds, custom
View only for waveform bars). No Compose, no blur dependency; "glass" update
card = translucent solid fill + hairline border, as already shipped style-wise.

1. **Home / Today** — Today's word hero (teal card, giant glyph), daily 5-min
   goal + streak, Continue Level 2 (A2) lesson, Smart review due card
   (1/3/7-day, weak sounds غ خ ع), Reading/Basics progress card (9/28, next
   letter). Words/Favourites/Conversation AI reachable via nav + Speak screen
   quick links; settings gear top-right.
2. **Basics hub** — letter-progress strip (learned letters filled), the 5
   sub-sections above as numbered cards with progress badges.
3. **Letter detail (ب Baa)** — huge glyph, Nepali/Roman sound, listen, 4 forms,
   vowel-sound row (ba/bi/bu/b), **join-the-letters word builder**
   (قَ+لَ+م → قلم qalam), Letter quiz + Next letter buttons.
4. **Lesson quiz — listening type** — play/slow-replay player card, Nepali
   meaning options, correct state, feedback with word breakdown link.
   Other quiz types in the same shell: meaning, match pairs, sentence build,
   letter recognition, type-the-Roman.
5. **Audio hands-free** — conversation now-playing, Arabic 2-of-3 → Nepali
   translation sequence dots, pause/prev/next, repeat 2×/3× selector,
   hands-free auto-next toggle, up-next queue. (Existing v0.4.1 audio engine
   already does this sequence; this is its new skin.)
6. **Speaking record-compare** — phrase card (favourite heart), original vs
   your-recording waveforms with play buttons, words-matched score + one tip,
   record button, Words/Saved/Talk-AI quick links.

## Improvement features folded in (from 28 Dec discussion)
Level 2 (A2, vocab 500→1,500) · smart review 1/3/7-day with weak words ·
speaking record-compare · quiz variety incl. listening-only · daily 5-minute
goal/progress · hands-free audio Arabic 2–3× then Nepali · vocabulary ·
favourites · Conversation AI · settings/update. Reading/Basics is new and
first-class; the rest keep their existing engines, new skin only.

## Rendering limitations of this mockup
- PIL + libraqm shapes Arabic correctly (joined forms, vowel marks verified
  visually); on-device Android text shaping will differ slightly in glyph
  metrics but not in letterforms.
- Waveforms, icons and the gear are drawn approximations; the build will use
  Google Material Symbols icons per Bishal's standing rule.
- Numbers/progress values on the board are illustrative sample data.
- Dark mode not mocked; tokens above map to a dark paper variant if Bishal asks.

## Approval gate
Bishal approves / changes: identity colours, Basics structure, nav tabs, and
screen layouts from this board first. Only then: plan → build v0.5.0
(redesign + Basics letters/vowels/joining + smart review) → phone test →
GitHub push + Release per standing app rules.

## v2 (28 Dec 2026) — 3D icons, research, clickable prototype
Bishal's v2 order: no basic flat icons, no primitive shape-drawn art (his example:
a mouse from a circle + two triangles), generate proper 3D icons, animated icons,
light 3D-style animations, professional world-class finish. Then: "think as a
UI UX designer and do a proper research and only give me the prototype."

Deliverables: `arabic-path-redesign-mockup-v2.png` (board, v1 kept),
`prototype.html` (clickable, single self-contained file ~1 MB, 3D icons embedded
base64; tap nav Today/Basics/Words/Audio/Talk, Basics → Letter detail, working
letter-joining animation, listening quiz with feedback, audio play/pause +
progress, speak record state + score, word search), `icons3d/` (generated icon
sheet + 9 cropped transparent PNGs), `render_mockup_v2.py`.
Prototype verified: JS syntax checked (node --check), HTML parsed, all screens/
controls/handlers present. No headless browser on this machine, so no screenshot
verification — Bishal opens prototype.html to judge it live.

### Research adopted (28 Dec 2026)
- **Script sequence** — letters → joined shapes → short vowels → sukun/shadda →
  long vowels/tanwin → words → sentences; learn letters in shape families
  (ب ت ث / ج ح خ …) by dots, all 4 forms from day one, vowel marks with the
  letters (ba/bi/bu), read aloud daily from fully-vowelled text; 5–7 new items
  per session. Adopted: Basics order + similar-letter groups + vowelled examples
  everywhere. Sources: dar-ahlullah.com/blog/arabic-alphabet-for-beginners ·
  katateeb.online/en/blog/how-to-read-arabic ·
  alhamdacademy.net/blog/how-to-read-arabic ·
  arabiclearningcentre.com/blog/how-write-read-arabic-for-beginners
- **Beyond Duolingo** — research/learner discourse: Duolingo Arabic is decent for
  alphabet + habit but weak at positional letterforms without explicit form
  instruction and production practice, and has no speaking. Adopted: explicit
  4-form teaching, joining/production exercises (build the word, read aloud,
  record-compare), Gulf daily-life spoken phrases beside written Arabic.
  Avoided: winding path, hearts/XP chrome, tile-tapping-only lessons.
  Sources: so20.tci-thaijo.org/index.php/ijssbr/article/view/791 ·
  tfaddalu.com/guides/duolingo-arabic-review
- **Language-app UX** — one clear next step on Home, short single-goal lessons
  (~5 min), review due today with the reason shown, spaced repetition on a
  growing schedule, mistakes corrected at lesson end (end on a fix, not a
  score), big obvious audio replay + slow playback, instant kind feedback.
  Adopted: Today screen order, 5-min goal, smart-review card, quiz feedback
  with letter breakdown. Sources:
  appthetics.com/blog/babbel-language-learning-app-ui-design-patterns ·
  vp0.com/blogs/language-learning-app-ui-template-free ·
  koder.ai/blog/build-mobile-app-language-learning-practice
- **Arabic typography / accessibility** — Arabic 1–2px larger than Latin, line
  height 1.6–1.8, never letter-space/italicize/justify Arabic (breaks joins),
  regular-or-heavier weights at small sizes, watch dot/diacritic clipping,
  ≥48dp touch targets, not colour alone for right/wrong. Adopted: big glyph
  sizes, generous line-height, no tracking on Arabic, labelled nav (icon +
  word), quiz feedback in words + colour. Sources:
  barmg3.com/blog/arabic-typography-for-ui ·
  mawaqi.ai/en/blog/arabic-typography-on-the-web-sizes-that-stay-readable ·
  fanann.com/en/blog/accessibility-arabic-apps

### 3D icon system (build-phase asset plan)
Generated one consistent soft-clay 3D set (deep teal / sand / cream / clay,
studio light) as a 3×3 sheet, cropped to transparent PNGs in `icons3d/`:
headphones, book-with-ب, mic, chat, heart, calendar, play orb, flame, gear
(512×512 masters). Build phase: ship as WebP/PNG at 96/144/192px densities
(nav ~28dp display, accents 40–64dp, hero/record up to ~96dp), one style only —
new icons (words tiles, trophy, check, download) generated in the same sheet
style/palette via the professional prompt builder, never mixed with flat glyphs
except tiny utility marks (back chevron, toggle). Restraint rule: 3D icons are
accents; Arabic typography still leads. Background removal: flood-keyed from
white; faint soft shadow remains under some icons by design (reads as shadow on
paper), book's right page tip is very slightly clipped in the crop.

### Light animation spec (plain Android Views, low-end safe)
- Letter joining: tiles slide together (350–500ms, ease-out), joined word
  fades/scales in, shapes morph via crossfade of isolated→joined glyphs.
- Icon press bounce (scale 0.94→1, 150ms), active nav icon lift.
- Hero letter gentle float (±4dp, 3s loop, pauses off-screen).
- Success check draw-in (stroke path, 300ms) + feedback card slide-up.
- Waveform bars animate while audio plays; progress fills animate on change.
- Record button pulse ring while recording; score count-up.
All transform/alpha only (no layout thrash, no blur), 60fps on cheap phones,
respect system reduced-motion / animator duration scale = 0.

## v0.5.6 token update (29 Dec 2026, App Design Playbook safe fixes)
- Tokens as shipped in code: PAPER #FAF6EF, SURFACE #FFFDF8, INK #1E2A26,
  MUTED #4E5D54 (darkened from #6B7A72 — old value failed AA), GREEN #0E5F56,
  GREENSOFT #DCECE7, SAND #C9964A (fills/badges only, 2.45:1 as text),
  SANDINK #8A5E1F (sand-coloured text, 5.27:1 on PAPER), SANDSOFT #F3E5CC,
  CLAY #C4573B (large/bold only), BORDER #E7DECF. Flat solid, no gradients.
- Caption floor 12sp everywhere (nav labels included). Pure-Arabic text is
  explicitly RTL even inside LTR rows; mixed lines keep bidi shaping.
- Touch targets: chips, back chevron and nav items are 48dp hit areas.
- Disabled buttons: GREENSOFT fill, MUTED text, not clickable (no alpha-only
  fake-disabled). Talk send/hint/choices disable while AI is thinking.
- Keyboard: adjustResize + scroll-to-focus on Talk/Words/API-key fields;
  bottom nav hides while typing; no double IME padding.
- Icon two-tier rule: generated 3D clay = identity/nav/games/hero; Material
  glyphs = tiny state marks only (play/pause/lock/check). Decorative icons
  beside a text label carry empty contentDescription; a missing icon drawable
  shows a visible sand fallback circle, never blank.
- Empty states share one component (icon + title + line + optional action):
  Words search, Saved, Smart review.
- NOT changed: card-heavy prototype identity, spacing/radius values, light
  theme only. Flattening wrappers needs a mockup Bishal approves first.

## v0.5.7 motion update (1 Jan 2027, Emil design-eng audit, safe fixes)
- Motion tokens in code (`Motion` object): EASE_OUT PathInterpolator(0.23,1,0.32,1)
  for entrances/press/pop, EASE_IN_OUT (0.77,0,0.175,1) for morphs/pulse only;
  PRESS 120ms, POP 200ms, SHAKE 180ms, DIALOG in 200 / out 160, SLIDE 200.
  UI motion under 300ms; Letter Catch gravity fall is the game mechanic, exempt.
- Press feedback on ACTION_DOWN: scale 0.97, 120ms ease-out, on buttons, cards,
  rows, tiles, nav, icons (clickable views only). Click-time bounce removed —
  the screen swap cancelled it before it rendered.
- Game feedback renders before rebuild: Memory flip ~300ms, shake/pop ~200ms,
  double-tap guarded while feedback plays.
- Pop starts 0.92, no overshoot; overshoot only on game-over check (delight).
- Hero letter float loop removed (high-frequency screen, frequency gate).
- Waveform: Choreographer frame callback, reused Paint, static under reduced motion.
- Mic pulse repeats at scale 1.06 while recording/listening, stops with the state.
- Toasts LENGTH_SHORT; duplicate game toasts dropped where shake/text already says it.
- Update-card swipe: 1:1 tracking, velocity-aware, dp threshold, 200ms slide.
- Dialogs enter scale 0.96 + fade 200ms, exit 160ms.
- Whiteboard: ACTION_CANCEL discards stroke, second finger ignored, demo loop
  race-guarded, Paint reused. Stroke tracking unchanged (1:1, smoothing).
- NOT changed: screen-transition direction and game-over stagger (mockup-first),
  identity, cards, features.

## Taste profile — Bishal's rules 1-10 (learn-taste, 1 Jan 2027)
1. Prototype v2 identity is law: warm paper #FAF6EF, deep teal #0E5F56, sand accent, flat solid, no gradients/blue/crimson/pink/yellowish.
2. Generated 3D clay icons for identity; never emoji, never primitive shape-drawn art; Material glyphs only for tiny state marks.
3. Mockup/prototype first for any visible change; approval, then build exactly that. Safe invisible fixes may go direct.
4. Reading is core, equal to listening/speaking: nursery-style letters, four forms, joining, whiteboard writing with honest score.
5. Nepali-first explanations, big Arabic letterforms, Roman + Nepali meaning always reachable; Arabic explicitly RTL, never letter-spaced.
6. One Back = one step, never exit from a sub-screen; crowded options in dropdown/sheet; Settings minimalist.
7. Honest states only: no fake replies/scores/metrics, disabled means disabled, empty states say what to do next.
8. Motion purposeful and fast: press feedback on touch-down, strong ease-out, under 300ms, delight only at rare moments (game-over).
9. Every release: GitHub push + Release with APK named AppName-vX.Y.Z.apk, in-app updater card, same signer, progress kept on install-over.
10. Never invent a feature and call it his order; when corrected, own it, drop it, and visibly do the thing he actually ordered.

## v0.7.0 identity change — Option B full Apple palette (Bishal approved 1 Jan 2027)
Bishal chose Option B from `apple-color-typography.html` specimen over Option A
(teal identity kept). Latest order supersedes taste rule 1's teal/blue ban
**for this app**: prototype v2 layout/identity structure stays, colour system
is now Apple semantic tokens, light + dark following system night mode
(`applyPalette(isNight())`, re-applied on uiMode change, bars follow).
Token names in code kept (PAPER/SURFACE/GREEN/INK/…) as semantic roles:
- Light: PAPER #F2F2F7 grouped bg, SURFACE #FFFFFF, GREEN systemBlue #007AFF,
  GREENDARK #0055B8, GREENSOFT #E3F0FF, INK label #000000, MUTED #6E6E73,
  BORDER separator #C6C6C8, SAND systemOrange #FF9500, SANDSOFT #FFF2E0,
  CLAY #D70015, SANDINK #A85600, LINK #0066D6, REDSOFT #FFE9E8.
- Dark: PAPER #000000, SURFACE #1C1C1E, GREEN #0A84FF, GREENDARK #0066D6,
  GREENSOFT #0A2A4A, INK #FFFFFF, MUTED #98989F, BORDER #38383A,
  SAND #FF9F0A, SANDSOFT #3A2A10, CLAY #FF6961, SANDINK #FFB340,
  LINK #409CFF, REDSOFT #3A1512.
- Accent fills are never small text. Blue/orange/red text uses LINK/SANDINK/CLAY.
- Contrast (WCAG, computed): light INK/PAPER 18.82, MUTED/PAPER 4.54,
  MUTED/SURFACE 5.07, LINK/PAPER 4.86, LINK/GREENSOFT 4.69, SANDINK/PAPER 4.71,
  SANDINK/SANDSOFT 4.76, CLAY/SURFACE 5.38, CLAY/REDSOFT 4.63,
  white/GREENDARK 7.02; white/systemBlue 4.02 (buttons are 14sp bold = large
  text, AA large 3:1; honest limit, Apple primary as approved).
  Dark INK/PAPER 21.0, MUTED/PAPER 7.33, MUTED/SURFACE 5.94, LINK/PAPER 7.42,
  LINK/GREENSOFT 5.14, SANDINK/SURFACE 9.54, CLAY/SURFACE 6.03,
  white/GREENSOFT 14.55.
- Typography Apple scale mapped to sp, caption floor 12sp kept. Tracking:
  ≥28sp −0.02, ≥20sp −0.015, captions +0.02, Latin only. Arabic never
  letter-spaced, leading 1.3. Devanagari leading 1.4 body / 1.3 headline,
  never negative tracking. Latin leading 1.15 large / 1.2 title / 1.3 body.
- Glass nav/sheet translucency now derives from SURFACE rgb (dark-safe);
  whiteboard paints from tokens; scrim neutral black.
- NOT changed: layout, 3D icons, motion, sheets, drag, haptics, features.
