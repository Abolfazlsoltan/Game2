#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/app/src/main/assets/models"
BASE="https://raw.githubusercontent.com/Abolfazlsoltan/Stickman-Archer/main/models/variants"

mkdir -p "$DEST"

for variant in Blue Red Gold Green Violet; do
  file="$DEST/StickmanArcher_${variant}.glb"
  echo "Downloading StickmanArcher_${variant}.glb"
  curl --fail --location --silent --show-error "$BASE/StickmanArcher_${variant}.glb" --output "$file"
  size="$(wc -c < "$file")"
  if [ "$size" -lt 100000 ]; then
    echo "Downloaded model is incomplete: $file ($size bytes)" >&2
    exit 1
  fi
done

echo "All five Stick War archer models are ready in app/src/main/assets/models."
