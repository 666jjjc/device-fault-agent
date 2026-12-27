#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
mvn -q -DskipTests compile exec:java -Dexec.mainClass=com.dms.faultagent.eval.EvaluationMain -Dexec.classpathScope=compile
