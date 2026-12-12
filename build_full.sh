#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export RESOURCE_PACK="$root/inputs/resource-pack.zip"
unset BETA_PROFILE BETA_PROFILE_SHA256

exec bash "$root/build_android.sh" "${1:-$root/out-full}"
