#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
# Offline verified launcher. No download, no mutable latest, no remote script execution.
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
exec python3 "$ROOT/security/verify_release.py" "$@"
