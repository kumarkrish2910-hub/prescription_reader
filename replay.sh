#!/usr/bin/env bash
# replay.sh — rebuild out/ from fixtures/ with no API key and no network.
#
# Usage:
#   ./replay.sh                       # use catalog/field_catalog.json (default)
#   ./replay.sh path/to/other.json    # use a modified catalog (generality test)
#
# What it does:
#   1. Builds the Spring Boot jar once (skipping tests).
#   2. Starts the app with mode=replay, runs the pipeline over every document,
#      writes out/*.json, then exits.
#   3. No HTTP server is started. No API key is read. No network calls happen.

set -euo pipefail

CATALOG="${1:-catalog/field_catalog.json}"
REPO_ROOT="$(cd "$(dirname "$0")" && pwd)"
BACKEND="$REPO_ROOT/backend"
JAR="$BACKEND/target/case-intake-backend.jar"

if [[ ! -d "$REPO_ROOT/fixtures" ]]; then
  echo "fatal: no fixtures/ directory at $REPO_ROOT" >&2
  exit 1
fi
if [[ ! -f "$REPO_ROOT/$CATALOG" ]]; then
  echo "fatal: catalog not found: $REPO_ROOT/$CATALOG" >&2
  exit 1
fi

if [[ -n "${JAVA_HOME:-}" ]]; then
  : # respect caller's JAVA_HOME
elif [[ -x /opt/homebrew/opt/openjdk@21/bin/java ]]; then
  export JAVA_HOME=/opt/homebrew/opt/openjdk@21
  export PATH="$JAVA_HOME/bin:$PATH"
fi

if [[ ! -f "$JAR" ]]; then
  echo "building backend jar…"
  (cd "$BACKEND" && ./mvnw -q -DskipTests package 2>/dev/null \
    || mvn -q -DskipTests package)
fi

echo "replaying pipeline with catalog: $CATALOG"
cd "$REPO_ROOT"
java -jar "$JAR" \
  --intake.llm.mode=replay \
  --intake.catalog.path="$CATALOG" \
  --intake.documents.path=documents \
  --intake.fixtures.path=fixtures \
  --intake.out.path=out \
  --intake.pipeline.exit-after=true \
  --spring.main.web-application-type=none \
  --spring.main.banner-mode=off \
  --logging.level.root=WARN \
  --logging.level.com.intake=INFO

echo "✓ wrote out/*.json"
ls -1 out/
