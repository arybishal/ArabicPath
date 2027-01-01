# Arabic Path v0.7.0

Option B full Apple colour palette + typography, approved by Bishal from the
specimen (1 Jan 2027). Latest order supersedes the old teal/blue-ban identity
for this app; layout and features unchanged.

## New
- **Apple semantic colours, light + dark:** systemBlue primary, gray grouped
  backgrounds, label/secondaryLabel text, separator hairlines, systemOrange
  and red accents. Follows your phone's night mode automatically — switch
  dark mode and the app rebuilds in place, same screen, same place.
- **Readable accents:** blue/orange/red are fills and icons; small text uses
  darker AA variants (link blue, orange-ink, accessible red). Contrast
  computed, table in DESIGN_NOTES.md.
- **Apple typography:** type scale mapped to sp (caption floor 12sp kept),
  size-specific tracking and leading for Latin, Arabic never letter-spaced
  with 1.3 leading for diacritics, Nepali Devanagari 1.4 leading.
- Glass nav, bottom sheets and whiteboard follow the palette in both modes.

## Unchanged
- All features: Basics reading, lessons, smart review ladder, streak freeze,
  study plan, onboarding, Talk, Conversation Audio, games, whiteboard,
  sheet pickers, join drag, haptics, one-step Back, updater.
- Same signing key — installs over v0.6.2 keeping progress.

Static-verified only (clean build, signing certificate match, APK
badging/zipalign checked). Phone test pending: light + dark mode switch
mid-screen, button/text readability both modes.
