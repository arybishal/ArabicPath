# Arabic Path v0.5.4

New app icon, chosen by Bishal (Option 3): split deep-teal / sand design with the Arabic letter and Nepali अ joined as one path, with "अरबी बाटो" below.

- Icon only: all mipmap densities (mdpi–xxxhdpi), adaptive icon with safe-zone padding so the letters and Nepali text are not cropped by circle/squircle launcher masks, and round icon.
- No code or feature changes. Package, launchable activity and signing key unchanged — installs over v0.5.3 keeping progress.
- App-opening safety checked statically: resources compile, aapt2 badging shows the icon and launchable MainActivity, icon files present at every density, zipalign and signing certificate verified.

Static-verified only. Phone test pending: install over v0.5.3, check the new icon on the home screen, open the app and confirm progress is still there.
