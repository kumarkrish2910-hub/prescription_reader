# Case Intake Exercise

A take-home for the Lemnisk full-stack role.

**What it does:** reads adverse-drug-reaction letters, asks a language model to extract 16 structured fields with quotes + positions, exposes the results over REST, and shows them side-by-side with the source document in a React reviewer screen.

**Provider and model used for the committed `out/`:** `seed-example-v1` — a placeholder derived from the provided `schema/EXAMPLE-output-D01.json` (D01) and empty-case stubs (D02–D08). The pipeline is wired for any live provider via the `LlmProvider` interface; a Gemini / Claude implementation plugs in behind one method. See `NOTES.md`.

---

## Quick start (no API key needed)

```bash
# 1. Backend  — Spring Boot on :8080
cd backend
mvn spring-boot:run          # processes all docs from fixtures/ on boot, then serves

# 2. Frontend — Vite on :5173
cd ../frontend
npm install                  # first time only
npm run dev
```

Open http://localhost:5173.

> On macOS with Homebrew's unlinked JDK 21:
> `export JAVA_HOME=/opt/homebrew/opt/openjdk@21 && export PATH="$JAVA_HOME/bin:$PATH"` before `mvn`.

## Rebuild `out/` offline

```bash
./replay.sh                            # uses catalog/field_catalog.json
./replay.sh path/to/modified.json      # uses a modified catalog (generality test)
```

Processes every document from `fixtures/` (recorded LLM responses) against the given catalog, writes `out/*.json`, exits. **No network, no key.**

## Run the pipeline live (with an API key)

Not wired in this submission — all 8 fixtures are seeded, and live provider implementation lands behind `LlmProvider`. To enable:

1. Add a `GeminiProvider implements LlmProvider` class under `backend/src/main/java/com/intake/llm/`.
2. Teach `LlmConfig` to pick it when `intake.llm.mode=gemini`.
3. Export `LLM_API_KEY` in the environment (never commit it).
4. Run:
   ```bash
   cd backend
   mvn spring-boot:run \
     -Dspring-boot.run.arguments="--intake.llm.mode=gemini --intake.llm.model=gemini-2.0-flash"
   ```

Every call is wrapped by `FixtureRecorder`, which saves the response to `fixtures/{docId}.json` with the `Authorization` header stripped.

## Tests

```bash
cd backend  && mvn test       # 28 tests
cd frontend && npm test       # 4 tests + npm run typecheck
```

Both run **offline** — backend tests use seeded fixtures, frontend tests mock `fetch`.

---

## Architecture (3 parts + 1 catalog)

```
documents/*.txt ─┐
                 │
catalog/         │      ┌─ LLM Provider (interface)
field_catalog.   │      │   ├── ReplayProvider  (reads fixtures/, no key)
json  ───────────┼──▶  Pipeline ──▶ Validator ──▶ out/*.json
                 │      │              └── catalog-driven rules
                 │      └── FixtureRecorder (decorator — strips key, saves calls)
                 │
                 ▼
             REST API ◀──── React Review UI (:5173)
             (:8080)        split-screen, quote highlighting,
                            catalog-driven field rendering
```

### Catalog is the single source of truth

`catalog/field_catalog.json` defines every field id, type, allowed options, and validation rule. Prompts, parsing, validation, and UI rendering all read from it. **No code hardcodes a field id.** Adding a field to the JSON flows through the whole stack with zero code changes.

Supported field types: `string`, `integer`, `number`, `date`, `coded`, `coded_multi`, `string_list`.
Supported validation keys: `pattern`, `min`, `max`.

### Why `unknown` is encouraged

The scoring rewards honesty: wrong value at `high` confidence is −2, at `low` is −0.5, while `unknown` where the document actually is silent scores **+1**. The prompt bakes this in and tells the model to prefer `unknown` over any guess.

---

## Project layout

```
case-intake/
├── backend/                    Java 21 + Spring Boot 3
│   └── src/main/java/com/intake/
│       ├── catalog/            CatalogLoader + Catalog record
│       ├── llm/                LlmProvider + Replay + FixtureRecorder
│       ├── output/             FieldOutput, CaseOutput, DocumentOutput
│       ├── pipeline/           PromptBuilder, Validator, ResponseParser,
│       │                       CaseAssembler, Pipeline, OutputWriter
│       └── api/                CatalogController, DocumentsController,
│                               CorsConfig, StartupPipelineRunner
├── frontend/                   Vite + React 19 + TypeScript
│   └── src/
│       ├── api/                types + fetch client
│       ├── components/         AppHeader, DocumentPanel, FieldsPanel,
│       │                       FieldRow, FieldValue
│       ├── hooks/              useAsync
│       ├── pages/              DocumentList, ReviewScreen
│       └── styles/             base.css + pages.css + review.css (white + beige)
├── catalog/                    field_catalog.json  (given)
├── documents/                  D01.txt … D08.txt   (given)
├── schema/                     JSON schemas        (given)
├── answers/                    reference answers   (given)
├── tools/
│   ├── check.py                scoring script      (given)
│   └── seed_fixtures.py        creates fixtures/*.json for replay
├── fixtures/                   recorded LLM calls (committed, no keys)
├── out/                        committed pipeline output
├── replay.sh                   offline rebuild of out/
├── NOTES.md                    decisions + AI usage + prompt
└── README.md                   this file
```

## Known limitations / what's missing

See `NOTES.md` — honest list of what's shipped vs. what would need the next session's work.
