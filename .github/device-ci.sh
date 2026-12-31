#!/usr/bin/env bash
set -euo pipefail
trap 'adb logcat -d -s GalleryTiming LookTiming FortnoxGlRenderer ShaderBinaryCache FortnoxGlTextureView EGL_emulation GLESv2_enc AndroidRuntime | tail -100' EXIT
bash .github/gradle-ci.sh --no-build-cache connectedDebugAndroidTest
