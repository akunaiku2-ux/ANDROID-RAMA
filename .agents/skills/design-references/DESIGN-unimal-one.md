# Unimal One — Design System (Quiet Swiss Campus Utility)

A calm, high-craft native Android design language modeled on flagship human-crafted utilities (**Things 3 · Apple Reminders · Linear Mobile · Readwise Reader**), engineered explicitly to eliminate generic AI-generated UI tropes.

## Core Design Principles
1. **Pure Neutral Canvas, Zero Tinted Soup:**
   - Light mode: Pure porcelain white (`#FFFFFF`) background with quiet neutral wells (`#F4F4F5`) and whisper-thin hairlines (`#EAEAEF`).
   - Dark mode: True deep carbon (`#09090B`) background with subtle surface elevation (`#141417`) and crisp dark hairlines (`#232329`).
   - AMOLED mode: Pure `#000000` canvas.
2. **Ink Primary + Surgical Emerald Signal:**
   - Primary buttons, active navigation items, and headlines use pure high-contrast **Carbon Ink** (`#111113` light / `#FAFAFA` dark) — calm, timeless, authoritative.
   - **Unimal Emerald** (`#0B6E4F` light / `#34D399` dark) is reserved strictly for purposeful signals: Full PDF dots, timeline rails, sync progress, GPA progress bar, active checkmarks, and key links.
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
