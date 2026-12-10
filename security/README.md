# Hardened Conductor — operator guide

**Release gate: BLOCKED.** Candidate for isolated evaluation only, not a production deployment.

The branch is based on the audited upstream commit `d837cfe39ca5163fca6d432f8e9f84ec59c60d75`. It deliberately changes existing behavior. Do not merge automatically or deploy over a running instance.

## Configuration and compatibility

- Authentication is API-only: use an existing trusted issuer, audience and RSA public verification key (PEM SubjectPublicKeyInfo, at least 2048 bits). Configure `CONDUCTOR_HARDENED_ISSUER`, `CONDUCTOR_HARDENED_AUDIENCE` and `CONDUCTOR_HARDENED_PUBLIC_KEY`. A token must contain the operator scope `conductor.operator`, issuer, audience, expiry and subject. This is a single-trust-domain boundary, not tenant isolation or fine-grained RBAC. Browser SSO is not implemented. Do not share the instance across untrusted users or workers.
- HTTP tasks are default-deny. `CONDUCTOR_HTTP_DESTINATIONS` accepts semicolon-separated exact DNS names and administrator-verified public IPv4 pins, e.g. `api.example.com=<approved-public-IPv4>`. The value is not a general integration egress policy; HTTPS port 443 only, no redirects.
- Python evaluation, unrestricted Java host access, script context reuse and gRPC are prohibited. AI is disabled by default; do not enable until dispatch authorization, egress and approvals are verified.
- Remote templates and analytics are removed from the identified active paths. The local template catalog is intentionally empty. Build-time and remaining integration egress are not certified.
- `docker/docker-compose.yaml` is an isolated SQLite test profile. Keep the public key readable by UID 10001, mount it read-only and use separate fresh data volumes. Preserve backups; no data migration or deletion is intended. An internal Docker bridge is not a substitute for verified firewall/DNS policy and a reviewed TLS ingress.
- No private keys, live credentials or production data belong in the repository.

## Offline validation

The following checks are narrow and must not be interpreted as a complete release gate.

```sh
python3 security/check_hardened_source.py
python3 security/test_release_verifier.py
classes=$(mktemp -d)
javac -d "$classes" http-task/src/main/java/com/netflix/conductor/tasks/http/HttpDestinationPolicy.java http-task/src/main/java/com/netflix/conductor/tasks/http/BoundedResponseStream.java security/HttpDestinationPolicyTest.java
java -cp "$classes" HttpDestinationPolicyTest
```

Use the pinned project's JDK 25, Gradle wrapper and pnpm for actual integration builds. Format source and fix failures before deployment. See [validation gates](HARDENING_VALIDATION.md), [findings](HARDENING_FINDINGS.md) and [egress inventory](EGRESS-INVENTORY.md).

## Offline release launcher

The shell launcher requires a locally supplied artifact, signed single-line manifest and independently trusted release public-key DER SHA-256 fingerprint. It does not retrieve a JAR, execute a mutable latest release or generate signing keys. Use `--verify-only` until the actual release and authentication configuration are independently validated.

```sh
./conductor_server.sh --version 3.34.10 \
  --jar /trusted/releases/conductor-server-3.34.10.jar \
  --manifest /trusted/releases/release.sha256 \
  --signature /trusted/releases/release.sig \
  --public-key /trusted/keys/release-public.pem \
  --key-sha256 "$TRUSTED_RELEASE_KEY_SHA256" --verify-only
```

The release signing key is distinct from the JWT trust key. Verify the launcher itself via a trusted distribution channel. No signed Conductor build is supplied.

## Rollback

Keep the original branch, existing data and deployment unchanged. Abandon the isolated evaluation worktree/instance to roll back. Never remove live volumes or loosen authentication to work around failing tests.
