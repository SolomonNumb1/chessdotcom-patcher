#!/usr/bin/env bash
# Compatibility entry point; all builds now use the same pinned inputs.
set -euo pipefail
root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec python3 "$root/build_full.py" "${1:-$root/out}"
