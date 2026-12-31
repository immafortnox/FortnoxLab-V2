#!/usr/bin/env bash
set -euo pipefail

command -v sdkmanager
sdkmanager --version
packages=('platform-tools' 'platforms;android-36.1' 'build-tools;36.0.0')
sdkmanager "${packages[@]}"
# Match the installed section only. Available downloads are not evidence of installation.
installed=$(sdkmanager --list | awk -F '|' '
  /^Installed packages:/ { active=1; next }
  /^Available / { active=0 }
  active && NF >= 3 { gsub(/[[:space:]]/, "", $1); print $1 }
')
for package in "${packages[@]}"; do
  if ! grep -Fx -- "$package" <<< "$installed"; then
    echo "::error::Android SDK package missing after installation: $package"
    exit 1
  fi
done
