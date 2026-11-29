#!/usr/bin/env python3
"""
Seed fixtures/ so the pipeline runs end-to-end without an API key.

D01 — full extraction from schema/EXAMPLE-output-D01.json (reviewer-quality data).
D02..D08 — empty-case placeholders with flag 'seed_pending'.
  In a real run these are produced live by the LLM. For the demo, seeding them
  as empty showcases the UI's "no case here" state.

Fixture shape (matches ReplayProvider):
{
  "doc_id":   "D01",
  "model":    "seed-example-v1",
  "response": "<the LLM's JSON reply as a string>",
  "recorded_at": "..."
}
"""
import json
import pathlib
from datetime import datetime, timezone

ROOT = pathlib.Path(__file__).resolve().parent.parent
FIX = ROOT / "fixtures"
DOCS = ROOT / "documents"
FIX.mkdir(exist_ok=True)


def now():
    return datetime.now(timezone.utc).isoformat()


def write_fixture(doc_id: str, model: str, inner: dict):
    fixture = {
        "doc_id": doc_id,
        "model": model,
        "prompt_hash": "sha256:seed",
        "response": json.dumps(inner),
        "recorded_at": now(),
    }
    (FIX / f"{doc_id}.json").write_text(json.dumps(fixture, indent=2))
    print(f"wrote fixtures/{doc_id}.json")


def seed_d01_from_example():
    data = json.loads((ROOT / "schema" / "EXAMPLE-output-D01.json").read_text())
    inner = {"flags": data.get("flags", []), "cases": data.get("cases", [])}
    write_fixture("D01", "seed-example-v1", inner)


def seed_empty(doc_id: str):
    inner = {
        "flags": ["seed_pending"],
        "cases": [],
    }
    write_fixture(doc_id, "seed-placeholder-v1", inner)


if __name__ == "__main__":
    seed_d01_from_example()
    for p in sorted(DOCS.glob("D*.txt")):
        doc_id = p.stem
        if doc_id == "D01":
            continue
        seed_empty(doc_id)
