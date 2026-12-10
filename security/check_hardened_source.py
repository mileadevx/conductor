#!/usr/bin/env python3
"""Fail closed on known regressions in selected active source paths; not a full SAST or SCA scan."""
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[1]
checks = {
    'ui-next/src/components/App.tsx': ['googletagmanager', 'hs-scripts.com', 'GTAG_LABEL'],
    'ui-next/src/utils/gtag.ts': ['window.gtag', 'G-6DLM7JND12'],
    'ui-next/src/utils/tracker.tsx': ['heapanalytics.com', 'heap.load'],
    'ui-next/src/growthbook/growthbookInstance.ts': ['new GrowthBook', 'cdn.growthbook.io'],
    'ui-next/src/index.css': ['fonts.googleapis.com'],
    'ui-next/index.html': ['tpsHAxwU5x0csoIuLNs2vg', 'document.createElement =', 'MutationObserver'],
    'ui-next/src/utils/cloudTemplates.ts': ['raw.githubusercontent.com', 'fetch(CLOUD_URL)', 'CLOUD_TEMPLATES_SOURCE'],
    'docker/server/nginx/nginx.conf': ['unsafe-eval', 'googletagmanager', 'pendo.io', 'assets.orkes.io', 'cdn.jsdelivr.net'],
    'core/src/main/java/com/netflix/conductor/core/events/ScriptEvaluator.java': ['HostAccess.ALL', 'DEFAULT_RESTRICTED_HOST_ACCESS = false'],
    'core/src/main/java/com/netflix/conductor/core/execution/evaluators/PythonEvaluator.java': ['context.eval', 'Context.newBuilder'],
    'ai/src/main/java/org/conductoross/conductor/ai/LLMHelper.java': ['orElse(TASK_TYPE_SIMPLE)', 'log.info("tool: {}"'],
    'conductor_server.sh': ['curl ', 'wget ', 'latest.jar'],
}
failures = []
for name, patterns in checks.items():
    p = root / name
    if not p.is_file():
        failures.append(f'missing expected file: {name}')
        continue
    text = p.read_text()
    for pattern in patterns:
        if pattern in text:
            failures.append(f'known regression: {name}: {pattern}')
if (root/'.github/workflows/debug-docker-credentials.yml').exists():
    failures.append('debug credentials workflow present')
for f in failures: print(f, file=sys.stderr)
print(f'Known-source regression gate: {len(failures)} failures; {len(checks)} files checked.')
raise SystemExit(bool(failures))
