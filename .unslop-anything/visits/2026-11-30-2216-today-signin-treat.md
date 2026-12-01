Treatment: Sign-in and Today (follows 2026-11-30-2141-today-signin.md)
Case: light. The brand already existed in FikaWeb (DESIGN.md, layout.css, favicon.svg), so no new direction was written; the app was brought onto it.
Score: 14 -> 20/24 Outpatient  Task path 3 -> 4, Truth 2 -> 3, Native fit 3 -> 3, States 2 -> 3, Access 2 -> 3, Specificity 2 -> 4
Performance: Not profiled.

Changed
- Tokens (theme/Color.kt): the Tailwind greys and whim ember were replaced with the web palette: road-dust ground #eceee9/#101311, ink, murram-red rider accent #b93d14/#ff7a4d (white on it is 5.61:1, up from 4.53), amber for money, green for paid. Every role pair was checked at AA or better.
- theme/FikaMark.kt: the web favicon mark, themed so it reads on both grounds.
- FieldBox (shared with Collect): OutlinedTextField with a real label and a 3:1 outline. The Collect callers now pass their labels.
- Sign-in: mark + "Fika Rider" in place of the plane tile and "Rider" pill; Next/Next/Done IME actions (Done submits); outlined PIN cells with a localized TalkBack label; no +254 prefix (placeholder 0712 345 678); shop logo shown after lookup (downloaded from `logos`, failure is ignored); live-region errors; help sheet emphasis swapped (Call shop filled, Close text); no blank line under the shop code when idle.
- Today: the shop name replaces the greeting (the greeting and its code were deleted); offline banner reads "Couldn't load your deliveries." with Try again; call button hidden without a phone; landmark then place name on the active card; Open delivery uses primary, not the money colour; shop icon for "at shop"; skeleton radii come from segmentedShapes; rows sit a step lighter than the ground; "No deliveries yet" only when today's history actually loaded (new `closedKnown`, tested).
- CLAUDE.md UI conventions: Allo, the shared palette and its meanings, the mark, FieldBox.

Self-check
1. Cover the logo: the murram accent on road-dust grey and the f-road mark tie it to Fika's web; the shop name tells you which shop.
2. Neighbor test: a generic delivery app would get blue/white cards; this keeps the web's accent-means-rider rule.
3. Containers: fewer (icon tile and pill gone; fields now outlined instead of filled grey boxes).
4. Colours: red = rider/action, amber = money, green = paid/found, error red = failure. Nothing decorative.
5. Dots: the PIN dot is an entry state (waived); the mark's dot is the brand.
6. Task: Sign in and Open delivery are where they were.
7. Detector: 0 findings on changed files.
8. Fresh look: no sub-agent was run.
9. Not checked below.

Verified
- Build, :shared:testAndroidHostTest (Today tests 10/10 including the new one).
- Pixel 10 emulator: sign-in light; Today light, dark, font scale 2.0. Row and ground colours sampled from screenshots.

Not checked
- Sign-in in dark mode and at 2.0 (the session was live; I did not sign out), the help sheet, the shop logo rendering, the active delivery card (no on_the_way order in the data), the offline banner.
- TalkBack pass, a real phone in sunlight, performance.

Left as suggestions
- The active card's "Open delivery" button duplicates the card tap; make it the next real step (Navigate) or drop it.
- Launcher icon is still the Android default; port FikaMark to an adaptive icon.
- Avatar initials clip at font scale 2.0 in the bottom nav.
- Debug builds point at 127.0.0.1:54321; the emulator needs `adb reverse tcp:54321 tcp:54321` or lookups show "No connection".

Follow-up (same session)
- Rows almost matched the ground (1.05:1) because surfaceContainer became #e6e9e2 on the new #eceee9 ground. surfaceContainer is now the raised card colour, #fafbf8 light (1.13:1) and #1e231f dark (1.17:1). Today, History and Account rows (and Account's sign-out card) all use it now; Account had been on surfaceContainerHigh. Verified on the emulator.
- Then swapped for light mode at the user's prompt: page #fafbf8, rows surfaceContainer #eceee9 (1.12:1), Lowest #ffffff for fields, so the container ladder runs darker tier by tier as M3 components expect. The previous fix had broken that order (Container lighter than the page, High/Highest darker). Dark unchanged. Verified on History.
