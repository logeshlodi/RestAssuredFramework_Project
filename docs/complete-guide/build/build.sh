#!/usr/bin/env bash
# Rebuilds the Word file and the PDF from the Markdown parts in ../source.
# Needs pandoc and LibreOffice (soffice) on the PATH, plus python3 with the
# LibreOffice "uno" module (it ships with LibreOffice).
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
out="$here/.."
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

# Join the parts with blank lines so every heading starts on its own line.
for f in "$here"/../source/*.md; do cat "$f"; printf '\n\n'; done > "$work/all.md"

pandoc "$work/all.md" -o "$work/guide.docx" \
  --reference-doc="$here/ref-custom.docx" \
  --toc --toc-depth=2 --highlight-style=tango -M toc-title="Contents"

# LibreOffice fills in the contents page and exports both files.
python3 "$here/updtoc.py" "$work/guide.docx" \
  "$out/rest-assured-complete-learning-guide.docx" \
  "$out/rest-assured-complete-learning-guide.pdf"
echo "Built $out/rest-assured-complete-learning-guide.docx and .pdf"
