# Arabic Path — Basic to Advanced Course Plan + Future Language Plan

Date: 2026-12-25. Audience: Nepali beginners in UAE/Gulf. Goal: daily-life spoken Arabic first, then formal Arabic. Every item: Arabic + Roman pronunciation + Nepali meaning + offline audio + favourite.

## Where we are now (honest)

- Level 1 start only: 10 lessons x 5 phrases, 110 vocabulary words (structure for 5,000), numbers 0-100 audio, 7 conversation scenes, Conversation AI, hands-free Audio Class, speaking practice, favourites, Settings tab.
- Not yet: full basic course, intermediate, advanced, grammar path, reading/writing Arabic script path.

## Course structure: 4 levels, 12 units each

Each unit = 5 lessons. Each lesson = 5 phrases + 10 words + 1 conversation + quiz + speaking + audio class. Unit test at end. Review after 1, 3, 7 days.

### Level 1 — Basic Survival (A1)
1. Greetings & Basics 2. Yes/No/Help 3. Numbers & Money 4. At the Shop 5. Food & Drink 6. Taxi & Directions 7. Work & Boss 8. Time & Days 9. Health & Hospital 10. Phone & Room 11. Family & People 12. Weather & Daily Routine
Exit skill: survive daily life, 500 words, simple present sentences.

### Level 2 — Elementary (A2)
1. Past tense (yesterday) 2. Future (tomorrow) 3. Salary, Leave & Overtime 4. Bank & Remittance 5. Government Office & Documents 6. Rent, Room & Utilities 7. Shopping Bargain & Sizes 8. Travel & Airport 9. Body & Doctor Detail 10. Feelings & Opinions 11. Male/Female forms 12. Questions deep (why, when, how much, which)
Exit skill: explain problems, 1,500 words, past/future talk.

### Level 3 — Intermediate (B1)
1. Verb patterns 2. Boss meeting & work report 3. Hospital full conversation 4. Police, accident & emergency 5. Contract & rights words 6. News listening easy 7. Story telling (my day, my village) 8. Formal vs Gulf dialect 9. Reading Arabic signs 10. Writing simple messages 11. Phone call professional 12. Interview practice
Exit skill: long conversation, 3,000 words, read signs/messages.

### Level 4 — Advanced (B2)
1. Formal Arabic (MSA) 2. News & TV listening 3. Negotiation 4. Debate & opinion 5. Business Arabic 6. Religious/cultural vocabulary respectful 7. Idioms Gulf 8. Writing formal letter/email 9. Presentation speaking 10. Exam style test 11. Fluency roleplay long 12. Final certificate test in app
Exit skill: fluent daily + formal, 5,000 words.

## Build order (each step shipped + tested)

1. Finish Level 1: 12 units, 500 words with images, audio for all.
2. Vocabulary stages: 500 -> 1,500 -> 3,000 -> 5,000 verified words.
3. Level 2 units + grammar tips in Nepali simple language.
4. Reading path: Arabic letters -> joining -> signs.
5. Level 3, then Level 4.
6. Content packs downloadable offline so app stays small; progress saved separate from content.

## Future: adding a new language

Do not hardcode Arabic. Refactor to language packs:

```
assets/languages/
  ar/  course.json vocab.json roleplay.json numbers.json audio/ manifest.json
  ko/  (Korean) same files
  ja/  (Japanese)
  en/  (English for Nepali)
```

Language pack manifest:
```json
{
  "code": "ar", "name": "Arabic", "nativeName": "العربية",
  "direction": "rtl", "ttsLocale": "ar-AE", "sttLocale": "ar-AE",
  "levels": 4, "unitsPerLevel": 12, "mascot": "camel",
  "color": "#22B573", "version": 1
}
```

Rules for new language:
1. Same engine: Learn path, Words, Audio, Talk AI, Saved, Settings — no new screens.
2. Only content changes: lessons, vocab, roleplay, numbers, audio files, TTS/STT locale, RTL/LTR, font.
3. Conversation AI prompt uses selected language name automatically.
4. Progress stored per language: `progress_ar`, `progress_ko` — switching language keeps both.
5. Favourites tagged with language code.
6. New language = new folder + manifest entry + audio generation + Nepali meanings review. No code rewrite.
7. Downloadable pack from GitHub release assets, so base app stays small; Arabic bundled first.
8. Candidate order by Nepali worker demand: Arabic (now), Korean, Japanese, English, Hebrew, Malay.

## Quality rules

- Nepali meaning checked simple, class-4 easy.
- Gulf spoken form first, formal note where different.
- Audio slow tutorial speed, repeat pause.
- Honest counts in app: show real words/lessons present, never target as done.
- Designer confirms UI before Boss; Boss phone screenshot confirms real rendering.
