# Security Checklist & PR/Issue Templates

## 1. Blocked Files (Never Commit or Push)

| Category | File Patterns |
|---|---|
| Environment & Secrets | `.env`, `.env.*` (except `.env.example`), `*.secret`, `*.secrets`, `*credentials*.json`, `*service-account*.json`, `*token*` |
| Spring / App Configs with Secrets | `application.yaml`, `application.yml`, `application-*.yaml`, `application-*.yml` (except `*.example`) |
| TLS Certificates & Private Keys | `certs/`, `*.pem`, `*.key`, `*.p12`, `*.pfx`, `*.jks`, `*.keystore`, `*.truststore`, `id_rsa*`, `id_ed25519*` |
| Auth / Session Artifacts | `cookies.txt`, `*.cookie`, `.netrc`, `.npmrc` (with auth tokens) |
| Diagnostic Dumps & Logs | `*.hprof`, `*.jfr`, `*.dump`, `*.log` (Heap/JFR dumps can retain passwords, session cookies, and user PII in memory) |
| Local Notes | `pdf-performance-analysis.md` or other explicitly gitignored local reports |

## 2. Redaction Rules for Code, PRs, and Issues

| Sensitive Item | Safe Replacement |
|---|---|
| API Keys / OAuth / GitHub / OpenAI / AWS / Slack tokens | `<REDACTED_TOKEN>` or `${ENV_VAR}` |
| Private keys (`-----BEGIN ... PRIVATE KEY-----`) | Remove entirely |
| DB connection strings with password (`postgresql://<user>:<pass>@<host>`) | `postgresql://${DB_USERNAME}:${DB_PASSWORD}@<host>:<port>/<db>` |
| Session cookies (`JSESSIONID=<value>`, `Authorization: Bearer <token>`) | `JSESSIONID=<REDACTED>`, `Bearer <REDACTED>` |
| Local absolute filesystem paths (`/Users/<username>/.../src/...`) | Repo-relative path (`src/...`) |
| Internal/Private IP addresses (`10.x.x.x`, `172.16-31.x.x`, `192.168.x.x`) | `<INTERNAL_HOST>` (keep `localhost` / `127.0.0.1` only for local dev docs) |
| Real personal emails / phone numbers / user IDs | `user@example.com`, `<USER_ID>` |
| Security bugs in public repos | Describe root cause, affected component, and fix criteria; omit real credentials, live URLs, and weaponized exploit inputs |

## 3. PR Template

```markdown
## Summary
- **<핵심 변경 영역 1>**: <변경 내용 및 의도>
- **<핵심 변경 영역 2>**: <변경 내용 및 의도>

## Security Check
- [x] `security_scan.sh --staged` 통과 (시크릿·환경설정·인증서·민감 파일 제외 확인)
- [x] PR 본문 `security_scan.sh --body` 통과 (로컬 경로·토큰·내부정보 제거 확인)

## Test plan
- [x] <실제 실행한 빌드/테스트 또는 수동 검증 항목>

## Related Issues
- Related: #<issue-number> (후속 이슈)
- Closes #<issue-number> (이번 PR이 직접 해결하는 경우에만 사용)
```

## 4. Issue Templates

### Bug / Security Hardening Issue (`--label bug`)
```markdown
## 개요
<발생 배경 및 관련 PR(#N)>

## 문제 상세
### 1. <문제 제목> (`<relative/path/File.kt>`)
- **원인**: <코드/설정상 원인 (민감 값 제외)>
- **영향**: <동시성·안정성·보안 영향>
- **개선 방향**: <권장 해결 방안>

## 완료 조건 (Acceptance Criteria)
- [ ] <구체적 수정 항목 1>
- [ ] <검증 테스트 추가>

## 관련 PR
- PR #<N>
```

### Performance Analysis / Enhancement Issue (`--label enhancement`)
```markdown
## 개요
<분석 대상 및 목표>

## 현재 실측 요약
- 환경: <CPU/RAM/JVM 버전 — 개인 경로·내부 호스트 제외>
- 주요 지표: <응답 시간, CPU%, Heap/GC, 스레드>

## 식별된 병목 후보
1. <병목 1>
2. <병목 2>

## 검증 및 개선 계획
- [ ] <벤치마크/프로파일링 실험 항목>
- [ ] <아키텍처 개선 항목>

## 관련 PR
- PR #<N>
```
