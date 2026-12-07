# Reference files

Inputs for the design spec in `docs/superpowers/specs/2026-12-04-yawta-design.md`. Everything here is synthetic: no real plan, schedule, or place.

| File | What it is |
|---|---|
| `plan.schema.json` | JSON Schema (2020-12) for plan file format v1. The semantic rules V-01 to V-09 in the spec apply on top of it. |
| `sample.plan.json` | A valid sample plan. The app bundles this exact file as its first-run plan. |
| `plan-viewer.html` | The single-page web reference the app replaces, rendered from `sample.plan.json`. Open it in a browser to see the intended look and behaviour: today card, week strip, set circles, check buttons, timers, notes. |

Notes:

- `plan-viewer.html` is a static rendering. If `sample.plan.json` changes, the page does not update itself; regenerate or hand-edit it in the same commit, or delete it once the app has replaced it.
- The page stores progress in the browser and keeps only the current week. The app keeps history. Where the page and the spec disagree, the spec wins.
- The page was rendered before tracked values were added to the plan format (`track` on items, F-20 and F-21 in the spec). It ignores them: no weight, speed, incline, or heart rate inputs and no log.
- Real plans are private files that are imported on the device. Do not add one here.
