#!/usr/bin/env bash
# Rebuilds the Word file and the PDF from the Markdown parts in ../source.
# Reuses the layout and the contents-page script from docs/complete-guide/build.
# Needs pandoc, LibreOffice (soffice) and python3 with LibreOffice's "uno" module.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
shared="$here/../../complete-guide/build"
out="$here/.."
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

for f in "$here"/../source/*.md; do cat "$f"; printf '\n\n'; done > "$work/all.md"

pandoc "$work/all.md" -o "$work/guide.docx" \
  --reference-doc="$shared/ref-custom.docx" \
  --toc --toc-depth=2 --highlight-style=tango -M toc-title="Contents"

python3 "$shared/updtoc.py" "$work/guide.docx" \
  "$out/Senior-SDET-Interview-Guide.docx" \
  "$out/Senior-SDET-Interview-Guide.pdf"
echo "Built $out/Senior-SDET-Interview-Guide.docx and .pdf"
