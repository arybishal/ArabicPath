# Arabic Path fix ledger — hold release until Bishal lifts (28 Dec 2026)
Bishal: "aru ni error dinxu ani ekai choti update garnu" — collect all, one update.
From Audio class screenshot 28 Dec:
1. Pause button text wraps "Pa/us"
2. Up next duplicates current word
3. Choose class section clipped by bottom nav
4. Hands-free toggle clipped at right edge
5. Confusing counts Arabic 1 of 2 vs Word 3 of 5
6. Speed chips unequal widths
7. Progress bar edge-to-edge, margin mismatch
8. Waveform decorative, no progress relation
9. Prev/Next small, no labels
10. Top headphone icon unclear affordance
Bonus: Nepali meaning text small/low contrast
Words screenshot 28 Dec:
11. Arabic word overlapped/clipped by Play button
12. Heart pale/invisible, saved state unclear
13. Number tile basic blue square, off-palette
14. Huge Search button (should be live search); Saved heart emoji inconsistent
15. All dropdown plain, tiny arrow, no affordance
16. 500 shown but list starts Numbers only / ordering
17. Roman+Nepali small grey low contrast; Numbers repeated every row
18. Cards too tall/empty, only 6 visible
19. Top book icon clipped, odd crescent
20. Play buttons oversized; Arabic baseline alignment inconsistent
Basics screenshot 28 Dec:
21. Letter grid LTR order, Arabic reading should be RTL
22. Last row 8 tiles stretched wider, unequal
23. Stray scrollbar line inside teal card
24. 0/28 learned, tiles no learned-state distinction
25. Top book icon clipped/odd crescent (same as Words)
26. Section badges inconsistent Start/Daily/Write/0-28
27. Descriptions English-heavy, small grey, beginner-unfriendly
28. Vowel Nepali equivalents list mismatched/confusing
29. Cards empty right space, no chevron affordance
30. Number circle 1 teal, others sand, inconsistent
Today screenshot 28 Dec:
31. Daily goal graph Mo bar scale huge vs dots
32. Streak flame emoji flat
33. Continue Lesson 1 + All lessons dropdown duplicate + Open button, 3 steps
34. Smart review 0 words but Review now enabled, weak sounds shown
35. Weak sound tile order vs text order mismatch
36. Today's word no diacritics, Listen small
37. Gear icon clipped
38. Monday Dubai no date
39. Week graph order Tu..Mo confusing
40. Reading progress/practice below fold not visible
Games screenshot 28 Dec (16 asked):
41. Letter Catch + Word Builder same book icon, wrong for both
42. Write It card cut by bottom nav, title invisible
43. Lock emoji flat; grammar "Finish 1 lessons"
44. Coins 0 tiny, no coin icon
45. Controller icon duplicated top + daily card, top clipped
46. Cards empty bottom space, unequal
47. Play > tiny text, not a button
48. Locked cards look unlocked, no dim/overlay
49. Memory Match heart icon unrelated
50. Listen & Tap headphone = Audio tab icon reused
51. Conversation Choice chat icon = Words tab reused
52. Number Rush calendar icon wrong/unrelated
53. Streak flame emoji vs 3D icons
54. Daily challenge button oversized white, small text
55. No level/best score/progress per game
56. Word Builder locked but daily challenge tells to play it — contradiction
Talk redesign plan (research 28 Dec, Bishal asked plan): voice-first not chat-first; scenario roleplay cards (Boss, Salesman customer, Shop, Hospital, Taxi, Salary) with goal tasks; AI speaks Arabic first, Nepali meaning toggle; hint button (3 reply choices), repeat/slow; gentle correction inside reply + end-of-session feedback (tasks done, mistakes, new words to smart review); suggested reply chips for beginner; session 2-3 min, transcript saved; API settings moved to gear, model name hidden; big mic button center, states ready/listening/thinking/speaking; empty screen filled with scenario picker + recent sessions. Mockup first, approval, then build in same one-update batch if approved.

v0.5.3 (28 Dec): play/pause icon stuck on play in lesson quiz (Bishal report) — static icon3 play never registered; fixed app-wide registry refreshPlayControls, waveform animation/progress, Replay pill, Save/Saved heart label. Static-verified, phone test pending.
