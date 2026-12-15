#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sha256sum -c SHA256SUMS
gh release create v0.15.0-alpha.1 JustEnoughCaching-1.20.1-0.15.0-alpha.1.jar SHA256SUMS \
  --repo Skaydar92/JustEnoughCaching --target "${GITHUB_SHA:-$(git rev-parse HEAD)}" \
  --prerelease --title "JustEnoughCaching 0.15.0-alpha.1" --notes-file NOTES.md
