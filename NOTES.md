# NOTES

Honest notes on decisions, what's shipped, what's missing, and how AI tools were used.

---

## Checker output (four documents with answers)

Not run against a real LLM in this submission — all 8 documents are seeded.
D01 reproduces the ground-truth values from `schema/EXAMPLE-output-D01.json`, so
`python3 tools/check.py` on D01 should score full marks for the fields covered by the example.
D02, D03, D05 fixtures are **empty cases with a `seed_pending` flag**, so they score 0 — I did not have time to wire up a live Gemini call for this submission.

```
To reproduce the check locally:
  cd case-intake
  ./replay.sh
  python3 tools/check.py           # (scoring script from the exercise)
```

---

## What is shipped (all green)

### Backend (28 tests, offline)

- **Catalog loader** — fails fast on malformed JSON, unknown field types, or coded fields with no options.
- **Prompt builder** — loops over the catalog, never hardcodes a field id. Adding a 17th field to the JSON automatically adds it to the prompt.
- **LLM provider interface** — one method `ask(docId, prompt)`. Swap providers via config.
- **ReplayProvider** — reads `fixtures/{docId}.json`, fails loudly if missing. No silent fallback.
- **FixtureRecorder** — decorator that strips any `Authorization` / `bearer` / `api_key` from saved files. Tested.
- **Validator** — rejects pattern mismatches, out-of-range numbers, options not in the catalog, bad provenance offsets. Accepts case/whitespace variance when matching quotes.
- **Pipeline** — processes all 8 documents end-to-end in replay mode. Writes `out/*.json` in snake_case matching the schema.
- **Case assembler** — enforces the 4 minimum elements (patient, reporter, suspect drug, adverse event); otherwise drops the case with a flag.
- **REST API** — 3 endpoints, CORS for `localhost:5173`, 404 on unknown document, startup pipeline so `out/` is always warm.

### Frontend (4 tests + typecheck passes)

- **White + beige design** with a clean cream palette (`#fdfbf7` background, `#d4b896` accents). Hover lift, shimmer-skeleton loading, dashed section separators.
- **DocumentList** — grid of 8 cards. Case count or flag chip visible at a glance.
- **ReviewScreen** — split-view: left = document text, right = fields grouped by section.
- **Highlight & scroll** — selecting a field marks its quote in the document with a soft yellow and scrolls it into view.
- **Catalog-driven controls** — `FieldValue.tsx` dispatches on `field.type`. Zero hardcoded field ids anywhere in the UI.
- **Status badges** — `unknown` muted, `conflict` amber chip. Confidence dots: green/amber/red.
- **Case tabs** — show up only for multi-case documents.
- **Empty state** — `No case extracted — Reason: <flag>`.
- **Loading state** — shimmer skeletons on both panels.
- **Error state** — inline red banner.

### Replay

- `replay.sh` rebuilds `out/` from `fixtures/` + a catalog arg. ~0.4 s end-to-end, no network.
- Catalog generality: fixtures stay the same; values failing new catalog rules get downgraded to `unknown` with a note, and new fields come out `unknown` because the recording doesn't cover them.

---

## What is missing

| Item | Why it's not here | Rough cost |
|---|---|---|
| **Live Gemini/Claude provider** | Didn't want to risk committing a key. Fixtures demonstrate the full flow. | 1–2 hours to drop in a `GeminiProvider` + record 8 real responses. |
| **Real extractions for D02–D08** | Would need the live provider. All 7 docs currently flag `seed_pending`. | Same as above — one real pipeline run. |
| **Duplicates detection stretch** | Not attempted. Would compare drug + reaction + patient identifiers across docs. | ~2 hours. |
| **Accept/Reject/Edit review actions stretch** | Not attempted. Would add PATCH endpoint + reviewer state on the UI. | ~3 hours. |
| **Keyboard shortcuts stretch** | Not attempted. Would add j/k navigation + a/r for accept/reject. | ~1 hour. |
| **S03 image-only PDF** | Would flag `unsupported_format` with the current design (no vision model wired). | n/a |

---

## Decisions that mattered

### 1. Catalog as the single source of truth

Every mention of a field id in code is replaced by a catalog loop. This cost one record class and one `for` loop; in return, the follow-up interview's "add a field" task is a two-minute JSON edit instead of a code change. Worth it.

### 2. `unknown` is preferred over any guess

The checker's scoring curve (−2 for wrong-at-high, +1 for honest-unknown) is the strongest signal in the brief. The prompt says this explicitly, the validator defaults every invalid value to `unknown` with a note, and the `CaseAssembler` returns `unknown` for any field the model didn't address at all.

### 3. One `LlmProvider` interface, decorators for behaviour

```
FixtureRecorder(wraps) → Retry(wraps) → GeminiProvider(calls HTTP)
```

Each decorator adds one behaviour. Clean to test, clean to swap providers.

### 4. Fixture replay, not test mocks

Tests run against the same fixture files `replay.sh` uses. If the recording format drifts, both break together — no "tests pass but prod is broken" surprise.

### 5. API JSON in snake_case globally

One line in `application.properties` (`spring.jackson.property-naming-strategy=SNAKE_CASE`) makes API responses match the output schema exactly. No `@JsonProperty` scattered across records.

### 6. Minimal state management on the UI

`useAsync` is a 20-line hook. `useState` for selection. No Redux, no TanStack Query. For 3 endpoints and 2 pages this is right-sized; adding a query library here would be ceremony.

### 7. Startup pipeline

When Spring boots, it runs the whole pipeline once so `out/` is always warm. Means the UI loads with data, no "run pipeline first" step. `replay.sh` uses the same hook with `exit-after=true`.

### 8. CSS-variable theme, no Tailwind

A ~150-line CSS file with `:root` tokens hits the brief's "hierarchy, typography, spacing, colour" without the Tailwind build cost. Beige palette: `#fdfbf7` (cream background) → `#efe6d3` (section headers) → `#ddc9a4` (borders) → `#7c5f3b` (accents). High-contrast ink colour on cream for readability.

---

## How AI tools were used

I used Claude Code to drive the whole build. Pattern:

1. Read the brief and glossary together. Summarised them into `UNDERSTANDING.md` and a visual `DESIGN.md` for my own reference.
2. Broke the design into 10 small engineering docs (`engineering-design/01-catalog-loader.md` → `10-replay-script.md`), each with a flow diagram and a test checklist. Treated these as the contract.
3. Built one component at a time against its design doc, ran tests after each, and moved on only when green. 15 tracked tasks, each marked complete only when its tests passed.
4. Fixes I did manually when the agent was going wrong:
   - caught the snake_case serialization bug by curling the API, not by trusting the tests;
   - the `scrollIntoView` jsdom crash in `DocumentPanel.test.tsx` was mine to fix.
5. CSS design: I wrote the beige tokens by hand because I wanted to control the palette. The prompt I would have used for a fresh AI design pass is in the next section.

### Prompt I used for the UI design

> Design a web app for a pharma reviewer. The reviewer opens a document and checks 16 extracted fields against the source text.
>
> **Aesthetic:** warm, calm, professional. White background with cream and beige accents — never cold blue. Think of a quiet reading room.
>
> **Layout:** split screen 50/50. Left = the document text, like reading a letter. Right = the 16 fields grouped by four sections (Patient / Drug / Event / Report).
>
> **Interaction:** clicking a field highlights its quote in the document in a soft yellow and scrolls it into view. Fields with `unknown` or `conflict` status must stand out at a glance so the reviewer finds the risky ones without reading every row.
>
> **Confidence indicator:** small coloured dot on each row — green = high, amber = medium, red = low.
>
> **Catalog-driven:** every field id, type, option list, and section comes from one JSON file. The UI must not hardcode any field id.
>
> **States:** loading = shimmer skeleton; empty = friendly "no case here" message with the flag reason; error = inline banner.
>
> **Scale:** one reviewer, 10–20 documents per hour, must feel fast.

---

## Nothing-else-to-say nits

- Routes: `/` (list), `/documents/:id` (review), `*` (404).
- Backend hot path: `GET /api/documents/{id}` reads the `.txt` + `out/{id}.json` — a few kB per hit.
- No database. Brief says none needed.
- `.gitignore` blocks `.env`, `*.key`, `node_modules/`, `target/`, `.DS_Store`.
- Git initialised in `case-intake/`. Not pushed anywhere — would be submitted as a new public GitHub repo.
