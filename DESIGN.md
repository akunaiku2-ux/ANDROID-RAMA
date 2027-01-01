# Unimal One — Design System (Quiet Swiss Campus Utility)

A calm, high-craft native Android design language modeled on flagship human-crafted utilities (**Things 3 · Apple Reminders · Linear Mobile · Readwise Reader**), engineered explicitly to eliminate generic AI-generated UI tropes.

## Core Design Principles
1. **Pure Neutral Canvas, Zero Tinted Soup:**
   - Light mode: Pure porcelain white (`#FFFFFF`) background with quiet neutral wells (`#F4F4F5`) and whisper-thin hairlines (`#EAEAEF`).
   - Dark mode: True deep carbon (`#09090B`) background with subtle surface elevation (`#141417`) and crisp dark hairlines (`#232329`).
   - AMOLED mode: Pure `#000000` canvas.
2. **Ink Primary + One Accent Signal (8 curated palettes):**
   - Neutral chrome stays **Carbon Ink** (`#111113` light / `#FAFAFA` dark) in every palette — calm, timeless, authoritative.
   - The single accent hue is user-selectable among 8 token-complete palettes (`ColorPalette`: EMERALD default, OCEAN, INDIGO, CRIMSON, AMBER, SAGE, PLUM, SLATE), each generating a full Material 3 `ColorScheme` for light, dark, and AMOLED. The accent is reserved for purposeful signals: PDF dots, timeline rails, sync progress, GPA bar, active checkmarks, and key links.
   - An optional **high-contrast** mode (`AppSettings.highContrastEnabled`) deepens foreground/background pairs on top of any palette; all palette × mode combinations are contrast-gated by unit tests.
3. **Human Typography (Zero Robotic ALL-CAPS Mono Spam):**
   - **Plus Jakarta Sans** everywhere for clean, crisp, approachable UI hierarchy (`Bold` tight-tracked headings, `Medium` controls, `Regular` body).
   - **Lora** reserved strictly for thesis/paper titles inside `RamaDetailScreen` (authentic academic reading moment).
   - **Tabular figures (`tnum`)** strictly on numbers (GPA, SKS, dates, clock times).
   - Adaptive responsive type scale across `< 360.dp`, standard phones (`360–599.dp`), and tablets (`>= 600.dp`) with safe OS `fontScale` clamping (`0.85f..1.30f`).
4. **Anti-Slop Bans:**
   - NO colored hero KPI banner slabs with floating decorative shapes.
   - NO `OVERLINE  ·  DOT  ·  CAPS` metadata spam across every section.
   - NO stacked warning boxes on every screen (honest disclosures sit calmly as quiet inline footnotes or single compact rows).
   - NO card-in-card nesting, heavy drop shadows, or harsh `OutlinedTextField` boxes — prefer borderless `#F4F4F5` tonal surfaces and `0.5.dp` hairlines.
   - NO clunky M3 pill capsules inside bottom navigation or dated underline `ScrollableTabRow`s — use flat edge-to-edge bottom navigation and tactile segmented controls.
5. **Ergonomics & Accessibility:**
   - Minimum `48.dp` touch target on all interactive controls.
   - Single-line truncation protection (`maxLines = 1`, `TextOverflow.Ellipsis`) on controls and navigation labels.
   - Comfortable reading measure (`widthIn(max = 680.dp)`) centered on tablets and foldables.

## Implemented tokens (source of truth: `design/UnimalTheme.kt`)

- **Shapes (`UnimalShapes` via `MaterialTheme.shapes`):** extraSmall 6.dp · small 8.dp · medium 10.dp · large 12.dp · extraLarge 20.dp. **Extended radii (`UnimalRadii`):** dense 14.dp · card 16.dp · dialog 24.dp. Official radius scale: 6/8/10/12/14/16/20/24dp — UI must use tokens, not literals. Sole deliberate literal: 2.dp chart-bar top geometry in `PublicationCharts` (data-viz, not chrome).
- **Motion (`UnimalMotion`):** enter 190 ms · exit 150 ms tweens; spatial springs (damping 0.96 fast / 1.0 default, stiffness 650 fast / 500 default). When the system animator-duration-scale is 0, `LocalReducedMotion` disables NavHost transitions and in-screen animations (durations collapse to snap/None) — see R-10#5.
- **Splash:** branded splash screen (`Theme.UnimalOne.Splash`, launcher icon on the light surface) hands off to `Theme.UnimalOne`; `reportFullyDrawn()` fires after the first frame in `MainActivity`.
