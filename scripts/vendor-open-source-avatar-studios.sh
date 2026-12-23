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
/models/sophia_formal.glb
/models/emma_casual.glb
/models/daniel_formal.glb
/models/arjun_smart.glb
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

cp "$TMP/avatar-studio/index.html" "$ASSETS/avatarstudio/index.html"
cp -a "$TMP/avatar-studio/css" "$TMP/avatar-studio/js" "$TMP/avatar-studio/assets" "$TMP/avatar-studio/models" "$ASSETS/avatarstudio/"
cp -a "$TMP/charactercreator/web/." "$ASSETS/charactercreator/"
cp -a "$TMP/charactercreator/output/." "$ASSETS/charactercreator/"

# Four real, rigged Rocketbox people are included to keep the mobile install practical.
python3 - "$ASSETS/avatarstudio/js/catalog.js" <<'PY'
from pathlib import Path
import re, sys
p = Path(sys.argv[1])
s = p.read_text()
people = """export const PEOPLE = [
  { id: 'sophia', name: 'Sophia', about: 'Realistic rigged Rocketbox character', outfits: ['formal'] },
  { id: 'emma', name: 'Emma', about: 'Realistic rigged Rocketbox character', outfits: ['casual'] },
  { id: 'daniel', name: 'Daniel', about: 'Realistic rigged Rocketbox character', outfits: ['formal'] },
  { id: 'arjun', name: 'Arjun', about: 'Realistic rigged Rocketbox character', outfits: ['smart'] },
];"""
s2, n = re.subn(r"export const PEOPLE = \[.*?\];", people, s, count=1, flags=re.S)
if n != 1:
    raise SystemExit("Could not safely patch the upstream PEOPLE catalog")
p.write_text(s2)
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

echo "Imported source engines, four real Rocketbox GLB models, MakeHuman base/hair/clothing assets, and local Three.js."
