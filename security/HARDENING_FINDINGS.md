# Conductor hardening implementation status

Baseline: `d837cfe39ca5163fca6d432f8e9f84ec59c60d75` (2026-12-07). The supplied patch kit was authored against targeted GitHub connector source retrieval. No complete checkout or dependency resolution was available in the authoring environment. The applicator rejects a different baseline, changed source blobs and dirty trees. Source changes are applied in this candidate Git tree against the audited baseline; **full compilation and runtime validation remain pending**. They are not certified fixes in any deployed artifact.

| Finding | Implemented source change in candidate | Remaining gate |
|---|---|---|
| TEL-01 | Remove conditional GTM/GA/HubSpot/Heap and GrowthBook initialization; inert compatibility hooks; disable remote fonts in identified UI/docs files. | Audit other plugin entrypoints, delete unused packages and regenerate pnpm lockfile; inspect compiled assets; browser tests. |
| TEL-02 | Remove fixed nonce propagation; restrictive CSP at nginx and API. | Actual nginx, Spring-served UI and editor browser tests; inline CSS retained for compatibility. |
| TEL-03 | Disable listed metrics exports, tracing/log exports by default, protect actuator routes, reduce health detail. | Effective configuration/SDK audit, real startup egress and metrics labels. |
| TEL-04 | Remove identified documentation analytics and font references. | Generated docs inspection; other assets and Material theme font configuration not exhaustively audited. |
| TEL-05 | Remove mutable template feed and legacy remote V1 fetch paths; clear only old template cache keys. | Reviewed local V2 catalog and secure external import not provided. Empty catalog is intentional. |
| SEC-01 | Standard Spring Security offline RSA JWT resource-server boundary, mandatory issuer/audience/expiry/subject, operator scope, reject forwarded identity, gRPC refuses startup if enabled. | API-only, single-trust-domain. No browser SSO, tenant/object/worker lease/RBAC implementation. Other ingress/event and alternate interfaces unreviewed. |
| SEC-02 | Restricted GraalJS only, reject unsafe host access and context pooling, restrict timeout, deny polyglot access. | Full GraalVM 25 tests, statement/memory/concurrency quotas and isolated evaluator process still needed. |
| SEC-03 | Disable Python evaluator entirely. | Isolated Python worker design and migration. No claim of Python sandbox implementation. |
| SEC-04 | Default-deny HTTP task, HTTPS/443 only, exact administrator-supplied public IPv4 pins, pinned DNS resolver, no redirects, retries, cookies or decompression; bounded response and request size, header controls. | Apache/Spring integration tests; other HTTP/MCP/A2A/document/SDK paths and internal destination support not covered. No total wall-clock guarantee. |
| SEC-05 | Reject unknown/ambiguous tools, malformed/duplicate JSON, missing or open schema; strict inline schema method rejects invalid documents instead of legacy fail-open behavior; no external refs or unbounded regex schemas. | Execution-side authorization, approvals, cost/step limits, prompt provenance and SQL controls not complete; AI off by default. |
| SEC-06 | Remove selected HTTP/AI payload and URL/error logging, known sensitive response headers and JVM options. | All persistence, search, data retention and secret paths need comprehensive review; actual audit log sink not implemented. |
| SEC-07 | Non-root Dockerfile changes, isolated SQLite Compose profile with read-only root, dropped capabilities, resource limits, loopback and no published backend. | Docker runtime tests, other deployment profiles, TLS/storage ACLs/backup, DNS/egress enforcement. |
| SEC-08 | Offline signed JAR verification, explicit version and pinned trust-key fingerprint, private file snapshots; no automatic download. | Trusted signing key/release process, actual release signing and provenance; launcher must be distributed separately through trusted channel. |
| SEC-09 | Remove Docker Hub credential-debug workflow. | Historical log review and any operator-approved credential rotation. |
| SEC-10 | Add pinned-checkout CI regression tests for known source findings and standalone controls. | Full SAST/SCA/secret/history/container/IaC/license/SBOM scanning, all action/image pins and dependency verification still blocked. |

## Decisions and blast radius

The profile deliberately rejects legacy unsecured execution paths. Existing Python tasks, scripts needing host APIs, arbitrary HTTP destinations, V1/cloud templates, anonymous clients and browser-only UI authentication no longer work as before. The original default Compose deployment is replaced by a single-node SQLite test profile; no existing data is migrated or deleted. Keep a separate instance/volume and backup before testing. Do not deploy this patch over a running production system.

## Additional finding

`SchemaService.validate()` at the baseline intentionally returns without validation for malformed JSON schema documents and unresolved references. Agent argument dispatch must not rely on that behavior. The kit adds a separate strict method rather than changing semantics of all existing workflow schemas. See the commit-pinned source at `core/src/main/java/org/conductoross/conductor/service/SchemaService.java` and `common/src/main/java/org/conductoross/conductor/common/JsonSchemaValidator.java`.

## Release decision

**BLOCKED.** Source remediation candidate only. No full Conductor build, artifact scan, packet capture, authorization integration tests, deployment or release signing was performed. No evidence establishing malicious intent. No assurance of zero telemetry.
