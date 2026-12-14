---
name: awesome-design-md
description: >-
  Design-system references (DESIGN.md) from VoltAgent/awesome-design-md for restyling this project's
  UI (cutover/src/main/resources/static/index.html). Use when changing colors, type, spacing, components
  or the overall look of the board, scenario, defect, batch or admin screens.
---

# awesome-design-md (vendored subset, MIT — see LICENSE)

Source: github.com/VoltAgent/awesome-design-md. Each `design-md/<site>/DESIGN.md` describes one
product's visual system as tokens (colors, typography, rounded, spacing, components) plus do/don't
rules. Only the three closest to an operations dashboard are included here:

| File | Character | Used for |
|---|---|---|
| `design-md/linear.app/DESIGN.md` | near-black canvas, surface ladder, hairlines, one lavender accent | **current UI theme** |
| `design-md/sentry/DESIGN.md` | dark monitoring/issue tracker | alternative for alert-heavy views |
| `design-md/vercel/DESIGN.md` | monochrome, high contrast, light/dark | alternative if a light theme is needed |

## How to apply in this project

1. All colors live as CSS variables in `:root` at the top of `index.html` (`--canvas`, `--s1..--s4`,
   `--line*`, `--ink*`, `--accent`, status `--blue/--green/--amber/--red/--gray`). Never add a raw hex
   in markup or JS strings — use `var(--…)`.
2. Map the DESIGN.md tokens onto those variables; keep the variable names so the JS keeps working.
3. Status colors (진행/완료/지연/이슈/대기) are semantic and always carry a text label or tag —
   never color alone. If you change them, re-check separation on the dark surface
   (dataviz validator: `validate_palette.js "<run,done,late,issue>" --mode dark --surface <--s1>`).
4. Follow the chosen DESIGN.md's Do/Don't: one accent only for primary buttons, selection and focus;
   depth by surface steps + 1px hairlines, not shadows; 8px radius on controls, 12px on panels.
5. Fonts: Korean text needs a Hangul face — keep `Pretendard`/`Malgun Gothic` first in the stack.
