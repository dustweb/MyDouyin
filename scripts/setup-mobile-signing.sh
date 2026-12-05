#!/usr/bin/env bash
# Optional CLI alternative to pasting the single signing bundle into GitHub's web UI.
# Do not generate a replacement key; the workflow pins the original certificate.
set -euo pipefail
repo=dustweb/MyDouyin
branch=mobile
bundle="${1:-}"
if [[ -z "$bundle" || ! -f "$bundle" ]]; then
  echo "Usage: $0 /secure/path/MyDouyin_Mobile_Signing_Secret.txt" >&2
  exit 1
fi
gh auth status >/dev/null
gh secret set MOBILE_SIGNING_BUNDLE --repo "$repo" < "$bundle"
marker=".github/mobile-build-trigger"
payload="$(date -u +%Y-%m-%dT%H:%M:%SZ | base64 | tr -d '\r\n')"
sha="$(gh api "repos/$repo/contents/$marker?ref=$branch" --jq .sha 2>/dev/null || true)"
args=(-f "branch=$branch" -f "message=ci: trigger signed mobile build" -f "content=$payload")
[[ -z "$sha" ]] || args+=(-f "sha=$sha")
gh api --method PUT "repos/$repo/contents/$marker" "${args[@]}" --silent
echo "Signing bundle uploaded. Build triggered: https://github.com/$repo/actions"
