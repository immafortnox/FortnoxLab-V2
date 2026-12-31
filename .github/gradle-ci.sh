#!/usr/bin/env bash
set -euo pipefail
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for delay in 20 60 0; do
  if gradle "$@" 2>&1 | tee "$log"; then
    exit 0
  fi
  if ((delay == 0)) || ! grep -Eq "Could not (GET|HEAD).*Received status code (429|502|503|504)" "$log" || grep -Eq 'tests completed, [1-9]|lint found .* errors|^e: ' "$log"; then
    exit 1
  fi
  sleep "$delay"
done
