# Validation and release gate

## Observed in the authoring environment

- `git ls-remote https://github.com/conductor-oss/conductor.git refs/heads/main` failed: could not resolve host. Archive retrieval also failed. No full repository materialized.
- JDK 21 was available, not the baseline's JDK 25. Docker and pnpm were not available. No complete build or deployment was possible.
- GitHub read-only retrieval confirmed selected source blob IDs and exact anchors for `HttpTask`, `DefaultRestTemplateProvider`, `ScriptEvaluator`, `LLMHelper`, and `cloudTemplates`.
- The standalone Java policy and bounded stream were compiled and exercised without connecting to any external service. **58 assertions passed**.
- The offline release verifier was tested with ephemeral synthetic RSA keys and non-executable test artifacts. **10 tests passed**. No actual Conductor release was signed or launched.

- **7 patch-engine tests passed**, including a synthetic Git apply/reverse roundtrip, anchor guards and a reconstructed pinned source file whose SHA-1 Git blob matches upstream.

## Remote candidate verification (2026-12-10)

- Compared the candidate tree to the exact audited commit: 33 existing paths changed (including one deletion), 12 new paths before the final operator documentation update. The 14 directly transferred payloads matched their original Git blob IDs before updating these status documents.
- Re-ran the 7 patch-engine tests, 10 offline release-verifier tests and 58 standalone Java assertions; all passed. The runtime environment still has JDK 21, not JDK 25; Docker and pnpm are unavailable.
- Read back the candidate's 12 selected source blobs and applied the same forbidden-pattern checks as the regression script. No listed pattern remained. The credential-debug workflow was absent from the candidate tree. This was a targeted source check, not execution of the full application or a complete telemetry audit.
- The fork's main branch has advanced since the audit; no merge or release is authorized by these results.

## Required on a trusted full checkout

1. Inspect the complete candidate diff against the audited baseline. The original applicator is retained separately as a historical reproduction method; the remote branch already contains its changes. Reconcile upstream changes without silently undoing security controls. Any preimage mismatch is a blocker.
2. Reformat with checked-in project formatting tasks; compile all server modules and build UI with repository-supported JDK 25/Gradle wrapper and pnpm. Repair any compilation or formatting errors rather than suppress them. Regenerate dependency locks after removing unused analytics packages. Run unit/integration suites; some upstream tests expect deliberately removed behavior and must be replaced with security regression tests, not skipped.
3. Run `python3 security/check_hardened_source.py`, `python3 security/test_release_verifier.py`, and compile/run `security/HttpDestinationPolicyTest.java` with both source classes. These are narrow regression checks, not full SAST/SCA.
4. Test offline JWT boundary: missing/malformed/expired/wrong issuer/audience/key/scope tokens denied; valid scoped token succeeds. Confirm no alternate servlet or gRPC path bypasses it. Verify `/health` is the only intentionally anonymous backend route. Verify actual TLS policy before allowing remote access. No shared trust domain across untrusted tenants.
5. Test HTTP integration with isolated fixtures: approved destination and pinned DNS, no redirect, rejection before connection for denied destinations, malformed headers, timeout and chunked response size. Verify TLS hostname checks, proxy route restrictions, connection pooling behavior, and error-log canaries. Actual private-network routing must be constrained independently.
6. Test evaluator restrictions and pool rejection, timeout/cancellation, Python rejection. Verify no runtime Java/OS access, bounded memory and concurrency; isolate untrusted scripts before enabling multi-user workflows.
7. Verify strict LLM schema validation rejects unknown/ambiguous tools, duplicate keys, malformed schemas, extra arguments, remote refs; verify the dispatcher rechecks authorization at execution. Do not enable AI until approval/capability controls are complete.
8. Build and run the restricted SQLite Compose profile. Check container UID, capability set, read-only root, volume ownership, shutdown, health, backup and restore, default-deny egress. Isolated Docker bridge alone is not a DNS/firewall assurance. Do not replace existing DB volumes.
9. Inspect UI bundle, server JAR, image layers and docs for telemetry and credentials; instrument DNS, TCP, HTTP and browser egress with synthetic workflows and idle activity. Capture metadata only. Scan resolved dependencies, built images, Git history and CI with verified scanner versions/current DB. Produce signed SBOM, artifact and provenance. Require all high/critical reachable findings resolved.
10. Complete role/object/tenant/worker authorization, browser SSO, external egress policy across all integrations, local template catalog/import, retention, audit logs, dependency/action/image pinning and release procedure before production.

Gate remains **BLOCKED** until these tests and remaining controls are implemented and independently validated. A local policy unit test cannot establish framework integration, runtime egress or end-to-end authorization.
