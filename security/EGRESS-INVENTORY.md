# Egress inventory (source-observed, not packet capture)

| Path | Destination/trigger at baseline | Candidate control | Status |
|---|---|---|---|
| `ui-next/src/components/App.tsx`, `utils/gtag.ts` | GTM, GA, HubSpot when PLAYGROUND enabled; analytics event/user identifiers | Remove script injection, inert tracking hook | Source transformation |
| `utils/tracker.tsx`, `growthbook/*` | Heap/GrowthBook conditional tracking and feature config | Inert hooks; remove initialization | Source transformation |
| `utils/logrocket.ts` | OSS no-op | Preserve no-op | Source reviewed |
| `src/index.css`, docs font imports | Google Fonts stylesheet/browser requests | Remove identified imports/preconnect | Source transformation |
| `utils/cloudTemplates.ts` | Mutable GitHub template feed, arbitrary V1 sub-resource links | Empty local catalog; reject remote V1; clear legacy cache | Source transformation |
| `mkdocs.yml` | Documentation Google Analytics | Remove analytics config | Source transformation |
| `docker/server/nginx/nginx.conf` | Permits third-party scripts and lacks strict connect policy | Same-origin CSP | Source transformation |
| HTTP_TASK | Workflow-specified URL/headers/body | Explicit HTTPS hostname-to-public-IPv4 pins and immutable resolver; no redirects; default empty | Standalone policy tested; framework untested |
| Installer | S3 JAR fetch, mutable latest | Offline signature/digest verification | Standalone tests passed |
| Metrics and traces | Configurable remote exporters | Defaults off, retain local metrics | Effective config unverified |
| Model APIs, media/document loaders, MCP, A2A, JDBC, queues, cloud stores, notifications | Operator/workflow-intended data transfer; all actual destinations not inventoried | AI disabled by default; restrictive deployment profile | BLOCKED for full integration-specific policy |
| Gradle, pnpm, apt/apk, base images, CI | Build-time packages and tooling | Existing mechanisms; pinned action for new regression job only | BLOCKED for complete dependency provenance |

Distinguish source presence, reachability, attempted traffic and successful traffic. No packet capture was performed. CSP is only a browser control and is not server-side egress filtering. The test profile is not proof of no external DNS or traffic.
