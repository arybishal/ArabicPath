# Arabic Path v0.5.2

Big fix update from Bishal's screenshot review (56 errors) plus a full Talk redesign.

## Talk · Conversation AI — redesigned voice-first
- Scenario roleplay cards: Boss at work, Salesman & customer, At the shop, Hospital / clinic, Taxi / street, Salary / leave — each with goal tasks
- AI speaks Arabic first (Roman + Nepali meaning, can hide meaning to test yourself)
- Big mic button with ready / listening / thinking / speaking states; speak Arabic, AI replies by voice
- Hint button gives 3 reply choices; suggested reply chips for beginners
- Repeat + Slow on every AI line; gentle correction inside the AI reply
- End-of-session report: tasks done, corrections, new words added to Smart review (1/3/7 days)
- Recent sessions saved; API settings behind the gear, no model name on the main screen
- Honest no-key state: your own API key required, no fake replies

## Audio class fixes
- Pause button no longer wraps; wider Play/Pause buttons everywhere
- "Up next" never shows the phrase now playing; it updates as playback advances
- Bottom nav no longer covers Choose class; hands-free toggle fully visible
- Clear counts: "Listening: Arabic (repeat 1 of 2)" vs "Phrase 3 of 5 in this chunk"
- Equal-size speed chips; progress bar margins match the card
- Waveform now shows playback progress (played bars turn sand)
- Labelled Prev / Next buttons; headphone icon plays/pauses
- Nepali meaning text bigger and darker

## Words fixes
- Arabic word never hidden behind the Play button; saved heart clearly visible
- Number emoji tile replaced with Arabic letter tile in app colours
- Live search as you type (no Search button); Saved row with heart icon
- Category dropdown has a clear bordered affordance
- "All" list mixes categories instead of starting with Numbers only
- Roman/Nepali text bigger/darker; category shown once; denser cards, more words visible

## Basics fixes
- Letter grid reads right-to-left like Arabic; last row tiles equal size
- Learned letters clearly marked (sand tile + ✓); progress bar colours fixed
- Consistent section badges and number circles; chevron on every section card
- Descriptions Nepali-first; vowel mapping corrected (ब ba · बि bi · बु bu · बा baa)

## Today fixes
- Daily goal graph: Monday–Sunday week, capped scale, minute labels, future days grey
- Date shown (e.g. Monday 28 Dec · Dubai); gear icon in a clear circle
- Continue lesson is one tap; "All lessons" opens a clean lesson list
- Smart review honest when 0 due (button disabled, no weak sounds shown)
- Weak-sound tiles and text in the same order; Today's word with vowel marks, bigger Listen
- Reading progress visible higher; practice quizzes in a 2×2 grid

## Games fixes
- New generated 3D clay icons: Letter Catch, Word Builder, Listen & Tap, Memory Match, Conversation Choice, Number Rush, Write It, coins
- Write It card no longer cut by bottom nav; equal-height cards
- Real Play buttons; locked games dimmed with lock icon and correct grammar ("Finish 1 lesson")
- Coins and streak shown with 3D icons; daily challenge button sized properly
- Best score and plays shown per game; daily challenge only picks unlocked games

## General
- Darker secondary text app-wide; header icons padded so nothing clips
- v0.5.1 hang/glitch fix kept (spinner initial-callback guard)
- No features removed. Same signing key — installs over v0.5.1 keeping progress.

Static-verified only (clean build, signing certificate match, APK contents checked: 671 bundled audio, 18 3D icons). Phone test pending.
