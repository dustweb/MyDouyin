#!/usr/bin/env bash
# Run once on a trusted local machine, not in a public GitHub Actions runner.
# Keeps the signing key and password outside the repository; uploads only encrypted GitHub Secrets.
set -euo pipefail
umask 077
repo=dustweb/MyDouyin
branch=mobile
alias=mydouyin-mobile
base="${XDG_CONFIG_HOME:-$HOME/.config}/mydouyin-mobile"
dir="$base/dustweb"
for command in gh keytool openssl base64 tr; do
  command -v "$command" >/dev/null || { echo "Missing $command; install it first." >&2; exit 1; }
done
gh auth status >/dev/null
names="$(gh secret list --repo "$repo" --json name --jq '.[].name')"
has_secret() { grep -Fxq "$1" <<< "$names"; }
required=(MOBILE_KEYSTORE_BASE64 MOBILE_KEYSTORE_PASSWORD MOBILE_KEY_ALIAS MOBILE_KEY_PASSWORD)
missing=()
for name in "${required[@]}"; do
  has_secret "$name" || missing+=("$name")
done
if (( ${#missing[@]} > 0 )); then
  if [[ ! -f "$dir/release.p12" || ! -f "$dir/password" ]]; then
    if (( ${#missing[@]} != ${#required[@]} )); then
      echo "Some remote secrets already exist but the local key backup is missing. Stop to avoid changing the signing identity." >&2
      exit 1
    fi
    if [[ -e "$dir" ]]; then
      echo "Incomplete local key backup at $dir. Inspect it before continuing." >&2
      exit 1
    fi
    mkdir -p "$base"
    chmod 700 "$base"
    tmp="$(mktemp -d "$base/.signing.XXXXXX")"
    trap 'rm -rf "$tmp"' EXIT
    openssl rand -hex 24 > "$tmp/password"
    keytool -genkeypair -alias "$alias" -keyalg RSA -keysize 3072 -validity 10000 \
      -dname "CN=MyDouyin Mobile" -storetype PKCS12 -keystore "$tmp/release.p12" \
      -storepass:file "$tmp/password" -keypass:file "$tmp/password"
    mv "$tmp" "$dir"
    trap - EXIT
  fi
  # Validate before uploading. Never display passwords or key bytes.
  keytool -list -alias "$alias" -keystore "$dir/release.p12" -storepass:file "$dir/password" >/dev/null
  for name in "${missing[@]}"; do
    case "$name" in
      MOBILE_KEYSTORE_BASE64) base64 < "$dir/release.p12" | tr -d '\r\n' | gh secret set "$name" --repo "$repo" ;;
      MOBILE_KEYSTORE_PASSWORD|MOBILE_KEY_PASSWORD) tr -d '\r\n' < "$dir/password" | gh secret set "$name" --repo "$repo" ;;
      MOBILE_KEY_ALIAS) printf '%s' "$alias" | gh secret set "$name" --repo "$repo" ;;
    esac
  done
  echo "Signing secrets configured. Keep a secure backup of $dir outside GitHub."
else
  echo "All four signing secrets already exist; no key will be replaced."
fi
# The workflow is on the mobile branch, not main. A harmless marker commit triggers it
# without relying on workflow_dispatch being enabled on the default branch.
marker=".github/mobile-build-trigger"
payload="$(date -u +%Y-%m-%dT%H:%M:%SZ | base64 | tr -d '\r\n')"
sha="$(gh api "repos/$repo/contents/$marker?ref=$branch" --jq .sha 2>/dev/null || true)"
args=(-f "branch=$branch" -f "message=ci: trigger signed mobile build" -f "content=$payload")
[[ -z "$sha" ]] || args+=(-f "sha=$sha")
gh api --method PUT "repos/$repo/contents/$marker" "${args[@]}" --silent
echo "Build triggered: https://github.com/$repo/actions"
echo "Signed releases: https://github.com/$repo/releases/latest"
