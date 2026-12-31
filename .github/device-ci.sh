#!/usr/bin/env bash
set -euo pipefail
metrics=$(mktemp)
adb logcat -s GalleryTiming LookTiming FortnoxBench > "$metrics" &
logger=$!
finish() {
  kill "$logger" 2>/dev/null || true
  cat "$metrics"
  rm -f "$metrics"
  adb logcat -d -s FortnoxGlRenderer ShaderBinaryCache FortnoxGlTextureView EGL_emulation GLESv2_enc AndroidRuntime | tail -100
}
trap finish EXIT
bash .github/gradle-ci.sh --no-build-cache connectedDebugAndroidTest
