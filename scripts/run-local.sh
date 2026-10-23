#!/usr/bin/env bash
set -euo pipefail
project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_root"
if [ -f .env ]; then
  set -a
  source .env
  set +a
fi
mkdir -p data logs
exec "${JAVA_HOME:+$JAVA_HOME/bin/}java" -jar target/ckbot.jar "$@"
