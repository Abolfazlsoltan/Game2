#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

AVATAR_REPO="https://github.com/memoriesrohit/avatar-studio.git"
AVATAR_SHA="2fd9ec82fbe1613d40ae38aadcca3f410725f740"
CREATOR_REPO="https://github.com/kblood/CharacterCreator.git"
CREATOR_SHA="e41b9b4368fe923ea2d83e4e635b898ce233d815"
THREE_VERSION="0.170.0"

echo "Fetching pinned Avatar Studio source..."
git clone --filter=blob:none --no-checkout "$AVATAR_REPO" "$TMP/avatar-studio"
git -C "$TMP/avatar-studio" sparse-checkout init --no-cone
cat > "$TMP/avatar-studio/.git/info/sparse-checkout" <<'PATTERNS'
/*
!/models/*
/models/*.glb
/models/thumbs/
PATTERNS
git -C "$TMP/avatar-studio" checkout "$AVATAR_SHA"

echo "Fetching pinned MakeHuman CharacterCreator source..."
git clone --filter=blob:none --no-checkout "$CREATOR_REPO" "$TMP/charactercreator"
git -C "$TMP/charactercreator" sparse-checkout init --cone
git -C "$TMP/charactercreator" sparse-checkout set web output docs README.md LICENSE LICENSE-NOTES.md
git -C "$TMP/charactercreator" checkout "$CREATOR_SHA"

# Keep a reviewable copy of the upstream runtime code and its license notices.
mkdir -p "$ROOT/vendor/avatar-studio" "$ROOT/vendor/charactercreator"
cp "$TMP/avatar-studio/index.html" "$TMP/avatar-studio/README.md" "$TMP/avatar-studio/LICENSE" "$TMP/avatar-studio/THIRD_PARTY_NOTICES.md" "$ROOT/vendor/avatar-studio/"
cp -a "$TMP/avatar-studio/css" "$TMP/avatar-studio/js" "$TMP/avatar-studio/assets" "$TMP/avatar-studio/models" "$ROOT/vendor/avatar-studio/"
cp -a "$TMP/charactercreator/web" "$TMP/charactercreator/output" "$TMP/charactercreator/docs" "$ROOT/vendor/charactercreator/"
cp "$TMP/charactercreator/README.md" "$TMP/charactercreator/LICENSE" "$TMP/charactercreator/LICENSE-NOTES.md" "$ROOT/vendor/charactercreator/"

ASSETS="$ROOT/app/src/main/assets"
mkdir -p "$ASSETS/avatarstudio" "$ASSETS/charactercreator" "$ASSETS/shared/three"

mkdir -p "$ASSETS/avatarstudio/js" "$ASSETS/avatarstudio/css" "$ASSETS/avatarstudio/models"
# Keep the purpose-built Persian mobile UI (index.html, css/style.css and js/main.js).
# Take the model catalog, scene engine, exporters, lighting, all 20 humans and thumbnails from upstream.
cp "$TMP/avatar-studio/js/catalog.js" "$TMP/avatar-studio/js/scene.js" "$TMP/avatar-studio/js/export.js" "$ASSETS/avatarstudio/js/"
cp -a "$TMP/avatar-studio/models/." "$ASSETS/avatarstudio/models/"
cp -a "$TMP/avatar-studio/assets/." "$ASSETS/avatarstudio/assets/"
cp -a "$TMP/charactercreator/web/." "$ASSETS/charactercreator/"
cp -a "$TMP/charactercreator/output/." "$ASSETS/charactercreator/"

# Keep the complete upstream character catalog (20 real, rigged human models).
python3 - "$ASSETS/avatarstudio/js/catalog.js" <<'PY'
from pathlib import Path
import sys
p = Path(sys.argv[1])
s = p.read_text()
required = ['sophia','mia','priya','emma','aisha','olivia','mei','hannah',
            'daniel','marcus','arjun','ryan','james','kenji','leo','ethan',
            'noah','luca','carlos','andre']
missing = [name for name in required if f"id: '{name}'" not in s]
if missing:
    raise SystemExit("Upstream human catalog is incomplete: " + ", ".join(missing))
print("Verified all 20 upstream human presets.")
PY

# Use local Three.js matching both upstream projects' import maps.
npm pack "three@$THREE_VERSION" --pack-destination "$TMP" >/dev/null
mkdir -p "$TMP/three-package"
tar -xzf "$TMP"/three-"$THREE_VERSION".tgz -C "$TMP/three-package"
cp -a "$TMP/three-package/package/build" "$TMP/three-package/package/examples" "$ASSETS/shared/three/"

python3 - "$ASSETS/avatarstudio/index.html" "$ASSETS/charactercreator/index.html" <<'PY'
from pathlib import Path
import sys
replacements = {
  "https://cdn.jsdelivr.net/npm/three@0.170.0/build/three.module.js": "/assets/shared/three/build/three.module.js",
  "https://cdn.jsdelivr.net/npm/three@0.170.0/examples/jsm/": "/assets/shared/three/examples/jsm/",
}
for name in sys.argv[1:]:
    p = Path(name)
    s = p.read_text()
    for old, new in replacements.items():
        s = s.replace(old, new)
    if "cdn.jsdelivr.net/npm/three@0.170.0" in s:
        raise SystemExit(f"External Three.js CDN reference remains in {p}")
    p.write_text(s)
PY

mkdir -p "$ROOT/LICENSES"
cp "$TMP/charactercreator/LICENSE" "$ROOT/LICENSE"
cp "$ROOT/vendor/avatar-studio/LICENSE" "$ROOT/LICENSES/AVATAR-STUDIO-MIT.txt"
cp "$ROOT/vendor/avatar-studio/THIRD_PARTY_NOTICES.md" "$ROOT/LICENSES/ROCKETBOX-AND-AVATAR-STUDIO-NOTICES.md"
cat > "$ROOT/LICENSES/README.md" <<'EOF'
# Third-party licensing

- The integrated MakeHuman CharacterCreator runtime code is GPL-3.0-or-later. Its generated MakeHuman-based GLB assets are identified as CC0 in vendor/charactercreator/LICENSE-NOTES.md.
- The Avatar Studio runtime code is MIT. Its Rocketbox character models and animations are derived from Microsoft's Rocketbox Avatar Library under MIT; the required attribution is in ROCKETBOX-AND-AVATAR-STUDIO-NOTICES.md.
- Three.js is MIT. Its source is bundled under app/src/main/assets/shared/three/.
- The Android wrapper and combined distributable include GPL-3.0-or-later components. Keep all upstream notices and the complete source when redistributing.
EOF

echo "Imported the full 20-person Rocketbox human catalog, MakeHuman source assets, and local Three.js."
