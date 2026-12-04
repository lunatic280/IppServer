#!/usr/bin/env bash
# Pre-commit / Pre-PR / Pre-Issue security scanner for safe-github-pr skill.
# Exit codes:
#   0 = Clean (no blocks, no warnings)
#   1 = BLOCK findings detected (must fix/exclude before committing or publishing)
#   2 = WARN findings only (manual review required)

set -uo pipefail

MODE=""
TARGET_FILE=""

usage() {
  cat <<'EOF'
Usage:
  security_scan.sh --staged        Scan staged files and staged diff (git diff --cached)
  security_scan.sh --worktree      Scan modified and untracked non-ignored files before staging
  security_scan.sh --body <file>   Scan a PR or GitHub Issue markdown body file
EOF
  exit 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --staged)
      MODE="staged"
      shift
      ;;
    --worktree)
      MODE="worktree"
      shift
      ;;
    --body)
      MODE="body"
      TARGET_FILE="${2:-}"
      [[ -z "$TARGET_FILE" ]] && usage
      shift 2
      ;;
    -h|--help)
      usage
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage
      ;;
  esac
done

[[ -z "$MODE" ]] && usage

BLOCKS=0
WARNS=0

report_block() {
  echo "[BLOCK] $1"
  BLOCKS=$((BLOCKS + 1))
}

report_warn() {
  echo "[WARN]  $1"
  WARNS=$((WARNS + 1))
}

# Check whether a filename/path is considered sensitive and must never be committed.
check_sensitive_filename() {
  local filepath="$1"
  local base
  base="$(basename "$filepath")"

  # Allow known safe templates/examples
  case "$base" in
    *.example|*.sample|*.template)
      return 0
      ;;
  esac

  # Sensitive file patterns
  if [[ "$base" == ".env" || "$base" == .env.* ]]; then
    report_block "Sensitive environment file: $filepath"
    return
  fi

  case "$base" in
    application.yaml|application.yml|application-*.yaml|application-*.yml)
      report_block "Spring runtime config file (may contain secrets): $filepath"
      return
      ;;
    cookies.txt|*.cookie|.netrc)
      report_block "Session/cookie artifact file: $filepath"
      return
      ;;
    *.pem|*.key|*.p12|*.pfx|*.jks|*.keystore|*.truststore|*.crt|*.cer|*.der|id_rsa|id_rsa.*|id_ed25519|id_ed25519.*)
      report_block "Certificate or private key file: $filepath"
      return
      ;;
    *.hprof|*.jfr|*.dump)
      report_block "JVM/memory diagnostic dump (may retain secrets/PII): $filepath"
      return
      ;;
    *.secret|*.secrets|*credentials*.json|*service-account*.json)
      report_block "Credential/secret file: $filepath"
      return
      ;;
    *.log)
      report_warn "Log file staged/untracked (check for sensitive data): $filepath"
      return
      ;;
  esac

  if [[ "$filepath" == certs/* || "$filepath" == */certs/* ]]; then
    report_block "File inside certs/ directory: $filepath"
  fi
}

# Scan text content stream (stdin) for high-confidence secrets [BLOCK] and sensitive leaks [WARN].
scan_text_stream() {
  local source_label="$1"
  local is_body="${2:-false}"

  # Read all lines into a temp file so we can run multiple fast grep passes cleanly.
  local tmp
  tmp="$(mktemp)"
  cat > "$tmp"

  # --- High-confidence BLOCK patterns ---
  local -a block_names=(
    "Private key block"
    "GitHub token"
    "AWS Access Key ID"
    "OpenAI/Anthropic/Stripe-style secret key"
    "Google API key"
    "Slack token"
    "JWT token"
    "Bearer token literal"
    "Hardcoded JSESSIONID cookie value"
    "Database URL with embedded credentials"
    "Hardcoded password/secret assignment"
  )
  local -a block_regexes=(
    '-----BEGIN ([A-Z0-9 ]+ )?PRIVATE KEY-----'
    '(^|[^A-Za-z0-9_])(ghp_[A-Za-z0-9]{20,}|gho_[A-Za-z0-9]{20,}|ghs_[A-Za-z0-9]{20,}|ghu_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,})([^A-Za-z0-9_]|$)'
    '(^|[^A-Za-z0-9_])(AKIA|ASIA)[0-9A-Z]{16}([^A-Za-z0-9_]|$)'
    '(^|[^A-Za-z0-9_])(sk-[A-Za-z0-9_-]{20,}|sk-ant-[A-Za-z0-9_-]{20,}|sk_live_[A-Za-z0-9]{16,})([^A-Za-z0-9_]|$)'
    '(^|[^A-Za-z0-9_])AIza[0-9A-Za-z_-]{35}([^A-Za-z0-9_]|$)'
    '(^|[^A-Za-z0-9_])xox[baprs]-[0-9A-Za-z-]{10,}([^A-Za-z0-9_]|$)'
    '(^|[^A-Za-z0-9_])eyJ[A-Za-z0-9_-]{10,}\.eyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}([^A-Za-z0-9_]|$)'
    'Authorization:[[:space:]]*Bearer[[:space:]]+[A-Za-z0-9._-]{20,}'
    'JSESSIONID=[A-Fa-f0-9]{16,}'
    '(jdbc:)?(postgres|postgresql|mysql|mariadb|mongodb|redis)://[^[:space:]/$:<]+:[^[:space:]@$<]+@'
    '(password|passwd|api[_-]?key|secret[_-]?key|client[_-]?secret|access[_-]?token)[[:space:]]*[:=][[:space:]]*["'\'']?[A-Za-z0-9!@#%^&*()_+=.~/-]{8,}["'\'']?'
  )

  local i
  for i in "${!block_regexes[@]}"; do
    local matches
    matches="$(grep -Ein -e "${block_regexes[$i]}" -- "$tmp" || true)"
    if [[ -n "$matches" ]]; then
      # Filter out obvious placeholders/redacted tokens/env substitutions/test examples
      local filtered
      filtered="$(printf '%s\n' "$matches" | grep -Eiv -e '\$\{|<REDACTED|<[^>]+>|your_[a-z_]+|dummy|placeholder|example|changeme|password1234|test_password|testpassword|test-secret|secret123|mock' || true)"
      # For hardcoded password assignment, also ignore Kotlin/Java code references like `request.password` or types (`password: String`)
      if [[ "${block_names[$i]}" == "Hardcoded password/secret assignment" ]]; then
        filtered="$(printf '%s\n' "$filtered" | grep -Eiv -e ':[[:space:]]*(String|CharArray|PasswordEncoder|Boolean|Int|Long)([^A-Za-z0-9_]|$)|=[[:space:]]*(request|user|dto|it|this|command)\.|=[[:space:]]*passwordEncoder\.|=[[:space:]]*null([^A-Za-z0-9_]|$)' || true)"
      fi
      if [[ -n "$filtered" ]]; then
        while IFS= read -r line; do
          [[ -z "$line" ]] && continue
          # Redact actual matched value preview to avoid echoing secrets in logs
          local lineno
          lineno="${line%%:*}"
          report_block "${block_names[$i]} detected in ${source_label} (line ${lineno})"
        done <<< "$filtered"
      fi
    fi
  done

  # --- Medium-confidence WARN patterns (review required) ---
  # 1. Local absolute user home paths
  local path_matches
  path_matches="$(grep -En -e '(/Users/[A-Za-z0-9._-]+/|/home/[A-Za-z0-9._-]+/|C:\\Users\\[A-Za-z0-9._-]+\\)' -- "$tmp" || true)"
  if [[ -n "$path_matches" ]]; then
    while IFS= read -r line; do
      [[ -z "$line" ]] && continue
      report_warn "Local absolute user path in ${source_label}: ${line}"
    done <<< "$path_matches"
  fi

  # 2. Private/internal IPv4 addresses (excluding 127.0.0.1 and 0.0.0.0)
  local ip_matches
  ip_matches="$(grep -En -e '(^|[^0-9])(10\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}|192\.168\.[0-9]{1,3}\.[0-9]{1,3}|172\.(1[6-9]|2[0-9]|3[0-1])\.[0-9]{1,3}\.[0-9]{1,3})([^0-9]|$)' -- "$tmp" || true)"
  if [[ -n "$ip_matches" ]]; then
    while IFS= read -r line; do
      [[ -z "$line" ]] && continue
      report_warn "Private/internal IP address in ${source_label}: ${line}"
    done <<< "$ip_matches"
  fi

  # 3. Non-example email addresses (only warn in PR/Issue bodies to avoid noise in git authors)
  if [[ "$is_body" == "true" ]]; then
    local email_matches
    email_matches="$(grep -Eon -e '[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}' -- "$tmp" | grep -Eiv -e '@(example|test|localhost)\.' || true)"
    if [[ -n "$email_matches" ]]; then
      while IFS= read -r line; do
        [[ -z "$line" ]] && continue
        report_warn "Potential real email address in ${source_label}: ${line}"
      done <<< "$email_matches"
    fi
  fi

  rm -f "$tmp"
}

case "$MODE" in
  staged)
    echo "==> Scanning staged files and diff..."
    staged_files="$(git diff --cached --name-only --diff-filter=ACMR)"
    if [[ -z "$staged_files" ]]; then
      echo "No staged files to scan."
      exit 0
    fi

    while IFS= read -r f; do
      [[ -z "$f" ]] && continue
      check_sensitive_filename "$f"
      # Skip scanning this scanner script itself (contains detection regexes)
      if [[ "$f" == ".agents/skills/safe-github-pr/scripts/security_scan.sh" ]]; then
        continue
      fi
      # Extract only added lines from staged diff for this file
      added="$(git diff --cached --unified=0 -- "$f" | grep -E '^\+[^+]' | sed 's/^+//' || true)"
      if [[ -n "$added" ]]; then
        printf '%s\n' "$added" | scan_text_stream "staged:$f" "false"
      fi
    done <<< "$staged_files"
    ;;

  worktree)
    echo "==> Scanning working tree (modified + untracked non-ignored files)..."
    files="$(
      {
        git diff --name-only
        git diff --cached --name-only
        git ls-files --others --exclude-standard
      } | sort -u
    )"
    if [[ -z "$files" ]]; then
      echo "Working tree is clean."
      exit 0
    fi

    while IFS= read -r f; do
      [[ -z "$f" ]] && continue
      [[ ! -f "$f" ]] && continue
      check_sensitive_filename "$f"
      if [[ "$f" == ".agents/skills/safe-github-pr/scripts/security_scan.sh" ]]; then
        continue
      fi
      # Skip binary files
      if grep -Iq . "$f" 2>/dev/null; then
        scan_text_stream "file:$f" "false" < "$f"
      fi
    done <<< "$files"
    ;;

  body)
    if [[ ! -f "$TARGET_FILE" ]]; then
      echo "Error: body file not found: $TARGET_FILE" >&2
      exit 1
    fi
    echo "==> Scanning PR/Issue body: $TARGET_FILE"
    scan_text_stream "body:$(basename "$TARGET_FILE")" "true" < "$TARGET_FILE"
    ;;
esac

echo ""
echo "Summary: ${BLOCKS} BLOCK(s), ${WARNS} WARN(s)"
if [[ "$BLOCKS" -gt 0 ]]; then
  echo "RESULT: FAILED — Resolve all [BLOCK] findings before committing, pushing, or publishing."
  exit 1
elif [[ "$WARNS" -gt 0 ]]; then
  echo "RESULT: WARNING — Review all [WARN] findings before proceeding."
  exit 2
else
  echo "RESULT: PASS — No security issues detected."
  exit 0
fi
