---
name: safe-github-pr
description: >-
  Safely creates GitHub Pull Requests and GitHub Issues (bugs, performance analyses,
  enhancements, follow-ups) after scanning staged changes, working tree files, and
  PR/Issue bodies to exclude or redact secrets, credentials, environment configs,
  certificates, personal paths, and sensitive internal data. Use when the user asks
  to create a PR, open/update GitHub issues, push changes for review, or publish
  bug/performance reports safely.
---

# Safe GitHub PR & Issue Workflow

Use this skill whenever creating a Pull Request, filing GitHub Issues, or pushing a branch for review so that **no secrets, credentials, local configs, certificates, memory dumps, or sensitive internal information** leak into Git history, PR descriptions, or Issue bodies.

For detailed redaction rules and PR/Issue templates, read [references/security-checklist.md](./references/security-checklist.md).

---

## Supported Modes

1. **PR Only**: Branch → Security Scan → Atomic Commits → Push → PR creation
2. **Issue(s) Only**: Draft sanitized Issue(s) → Body Security Scan → `gh issue create`
3. **PR + Follow-up Issues**: Create PR first → Create related Issues referencing `PR #<N>` → Cross-link in PR under `## Related Issues`

---

## Workflow Steps

### 1. Inspect Repository State & Conventions
1. Check current branch, status, recent commits, and existing PR/label conventions:
   - `git status --short`
   - `git log -n 5 --oneline`
   - `gh label list` (when creating issues)
2. **Never commit directly to `main` (or `master`)**. Create a descriptive branch (`feat/...`, `fix/...`, `perf/...`, `refactor/...`, `chore/...`, `docs/...`) if currently on the default branch.
3. Exclude unrelated edits (e.g., accidental whitespace diffs, untracked local scratch folders) from staging.

### 2. Run Pre-Commit Security Scan (Mandatory Gate)
Before staging or committing, run the bundled scanner script:

```bash
bash .agents/skills/safe-github-pr/scripts/security_scan.sh --worktree
```

After staging intended files (`git add <files>`), always scan the exact staged snapshot:

```bash
bash .agents/skills/safe-github-pr/scripts/security_scan.sh --staged
```

**Handling findings:**
- **`[BLOCK]` (exit code `1`) — MUST NOT proceed**:
  - Sensitive file staged (`.env`, `application.yaml`, `*.pem`, `*.key`, `cookies.txt`, `*.hprof`, `*.jfr`, credentials JSON, etc.): immediately run `git restore --staged <file>` and ensure it is covered by `.gitignore`.
  - Hardcoded secret/token/private key/password/session cookie in diff: remove or externalize to environment variables (`${VAR}`) before re-scanning.
  - Re-run `--staged` until exit code is `0` (or only reviewed non-sensitive warnings remain).
- **`[WARN]` (exit code `2`) — Review before proceeding**:
  - Local absolute paths (`/Users/...`), internal IPs, raw email addresses, or test credentials.
  - Confirm whether each warning is an intentional example/test fixture (e.g., `test@example.com` in `*Test.kt` or `*.example`). Redact or replace anything real.

### 3. Commit & Verify Changes
1. Group changes into clean, atomic Conventional Commits (`feat:`, `fix:`, `perf:`, `refactor:`, `chore:`, `docs:`).
2. When code changed, run relevant build/test verification (e.g., `./gradlew test`) if environment permits, and record only **actually executed** checks in the PR Test Plan. Never claim unrun tests passed.
3. Push the feature branch (`git push -u origin <branch>`).

### 4. Draft & Security-Scan PR / Issue Bodies (Mandatory Gate)
Always write PR and Issue descriptions to temporary/scratch markdown files and scan them **before** calling `gh`:

```bash
bash .agents/skills/safe-github-pr/scripts/security_scan.sh --body /path/to/body.md
```

**Sanitization rules for PR & Issue bodies** (see [security-checklist.md](./references/security-checklist.md)):
- Strip absolute local paths (`/Users/<name>/...` → repo-relative path `src/main/...`).
- Redact tokens, cookies (`JSESSIONID=...`), passwords, DB usernames, real hostnames/internal IPs, and real user emails.
- Never paste raw `.env`, `application.yaml`, certificate contents, or unfiltered stack traces containing credentials/PII.
- For security/bug issues in public repositories, describe the vulnerability mechanism, impact, and remediation **without** posting live credentials, internal endpoints, or ready-to-abuse exploit payloads.

### 5. Create PR and/or GitHub Issues
1. **Create PR**:
   ```bash
   gh pr create --base main --head <branch> --title "<type>: <summary>" --body-file /path/to/pr_body.md
   ```
2. **Create Issue(s)** (choose appropriate repository labels such as `bug`, `enhancement`, `documentation`):
   ```bash
   gh issue create --title "<type>: <summary>" --label <label> --body-file /path/to/issue_body.md
   ```
3. **Cross-link safely**:
   - Reference `PR #<N>` inside follow-up issues.
   - Link issues in the PR body under `## Related Issues`:
     - Use `Related: #<M>` for follow-up/open issues **not** fixed by this PR.
     - Use `Closes #<M>` / `Fixes #<M>` **only** when merging this PR actually resolves that issue.

### 6. Final Verification
1. Verify no sensitive files entered the pushed commits:
   ```bash
   git diff --name-only origin/main..HEAD
   ```
2. Report the created PR URL, Issue URLs, committed files, and any security findings that were excluded or redacted.
