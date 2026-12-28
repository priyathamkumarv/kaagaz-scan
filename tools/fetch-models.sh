#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
dst=app/src/main/assets/tessdata
mkdir -p "$dst"
base=https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/87416418657359cb625c412a48b6e1d6d41c29bd
curl -fL --retry 2 "$base/eng.traineddata" -o "$dst/eng.traineddata"
curl -fL --retry 2 "$base/tel.traineddata" -o "$dst/tel.traineddata"
(cd "$dst"; printf '%s\n' '7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2  eng.traineddata' 'd10691fddd5b67802e1c12800ebb321d3b8bcd8d24a2ac3ff206f93188c04ab5  tel.traineddata' | sha256sum -c -)
