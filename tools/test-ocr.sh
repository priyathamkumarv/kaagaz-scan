#!/usr/bin/env bash
# Host-side smoke test of the same bundled language data. This is not an Android runtime test.
set -euo pipefail
cd "$(dirname "$0")/.."
dst=app/src/main/assets/tessdata
if [[ ! -s "$dst/eng.traineddata" || ! -s "$dst/tel.traineddata" ]]; then bash tools/fetch-models.sh; fi
out=build/ocr-test; mkdir -p "$out"
python3 - <<'PY'
from PIL import Image, ImageDraw, ImageFont
import os
im=Image.new('RGB',(1400,850),'white'); d=ImageDraw.Draw(im)
en=ImageFont.truetype(os.environ.get('KAAGAZ_EN_FONT','/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'),55)
te=ImageFont.truetype(os.environ.get('KAAGAZ_TE_FONT','/usr/share/fonts/truetype/noto/NotoSansTelugu-Regular.ttf'),65)
d.text((80,60),'Kaagaz Scan - Offline OCR',font=en,fill='black')
d.text((80,180),'Invoice number 12345',font=en,fill='black')
d.text((80,310),'తెలుగు పత్రం',font=te,fill='black',language='te')
d.text((80,450),'నమస్కారం. ఇది ఒక పరీక్ష.',font=te,fill='black',language='te')
d.text((80,620),'This document stays on your device.',font=en,fill='black')
im.save('build/ocr-test/mixed.png')
PY
tesseract "$out/mixed.png" "$out/result" --tessdata-dir "$dst" -l eng+tel --psm 6
cat "$out/result.txt"
python3 - <<'PY'
from pathlib import Path
s=Path('build/ocr-test/result.txt').read_text()
assert 'Kaagaz Scan' in s
assert any('\u0c00' <= c <= '\u0c7f' for c in s)
print('PASS: English text and Telugu characters recognized.')
PY
