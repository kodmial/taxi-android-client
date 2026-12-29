#!/usr/bin/env bash
# Prepare JDK 17 and Android SDK (platform 35 + build-tools) for CI builds.
# Intended to be sourced from a Continuum validation hook:
#   source scripts/ci-prepare.sh
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

java_major() {
  local java_bin="$1"
  "$java_bin" -version 2>&1 | awk -F'"' '/version/ {split($2, v, "."); if (v[1] == "1") print v[2]; else print v[1]; exit}'
}

# --- JDK 17 ---
JDK17_HOME=""
for candidate in "${JAVA_HOME_17_X64:-}" "${JAVA_HOME_17_ARM64:-}" "${JAVA_HOME:-}"; do
  if [[ -n "$candidate" && -x "$candidate/bin/java" && "$(java_major "$candidate/bin/java")" == "17" ]]; then
    JDK17_HOME="$candidate"
    break
  fi
done

if [[ -z "$JDK17_HOME" ]] && command -v java >/dev/null 2>&1 && [[ "$(java_major "$(command -v java)")" == "17" ]]; then
  JDK17_HOME="$(cd "$(dirname "$(readlink -f "$(command -v java)")")/.." && pwd)"
fi

if [[ -z "$JDK17_HOME" ]]; then
  if command -v apt-get >/dev/null 2>&1; then
    sudo apt-get update -qq
    sudo apt-get install -y -qq openjdk-17-jdk-headless unzip
    JDK17_HOME="$(ls -d /usr/lib/jvm/java-17-openjdk-* /usr/lib/jvm/temurin-17-* 2>/dev/null | head -n 1 || true)"
  fi
fi

if [[ -z "$JDK17_HOME" || ! -x "$JDK17_HOME/bin/java" ]]; then
  echo "scripts/ci-prepare.sh: JDK 17 could not be located or installed" >&2
  exit 1
fi

export JAVA_HOME="$JDK17_HOME"
export PATH="$JAVA_HOME/bin:$PATH"
java -version 2>&1 | head -n 1

# --- Android SDK ---
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_USER_HOME="${ANDROID_USER_HOME:-$HOME/.android}"
mkdir -p "$ANDROID_HOME"

SDKMANAGER=""
for candidate in \
  "$(command -v sdkmanager 2>/dev/null || true)" \
  "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" \
  "$ANDROID_HOME/cmdline-tools/bin/sdkmanager" \
  "$ANDROID_HOME/tools/bin/sdkmanager"; do
  if [[ -n "$candidate" && -x "$candidate" ]]; then
    SDKMANAGER="$candidate"
    break
  fi
done

if [[ -z "$SDKMANAGER" ]]; then
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  if [[ ! -f /tmp/commandlinetools.zip ]]; then
    curl -fsSL -o /tmp/commandlinetools.zip \
      "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
  fi
  rm -rf "$ANDROID_HOME/cmdline-tools/latest" "$ANDROID_HOME/cmdline-tools/cmdline-tools"
  unzip -q /tmp/commandlinetools.zip -d "$ANDROID_HOME/cmdline-tools"
  mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  SDKMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
  chmod +x "$SDKMANAGER"
fi

export PATH="$(dirname "$SDKMANAGER"):$PATH"

MISSING_PACKAGES=()
[[ -x "$ANDROID_HOME/platform-tools/adb" ]] || MISSING_PACKAGES+=("platform-tools")
[[ -d "$ANDROID_HOME/platforms/android-35" ]] || MISSING_PACKAGES+=("platforms;android-35")
[[ -d "$ANDROID_HOME/build-tools/35.0.0" ]] || MISSING_PACKAGES+=("build-tools;35.0.0")

if [[ ${#MISSING_PACKAGES[@]} -gt 0 || ! -d "$ANDROID_HOME/licenses" ]]; then
  yes | "$SDKMANAGER" --sdk_root="$ANDROID_HOME" --licenses >/dev/null 2>&1 || true
  if [[ ${#MISSING_PACKAGES[@]} -gt 0 ]]; then
    "$SDKMANAGER" --sdk_root="$ANDROID_HOME" "${MISSING_PACKAGES[@]}"
  fi
fi

printf 'sdk.dir=%s\n' "$ANDROID_HOME" > "$REPO_ROOT/local.properties"
echo "JDK: $JAVA_HOME"
echo "Android SDK: $ANDROID_HOME"

if [[ -n "${GITHUB_ENV:-}" ]]; then
  {
    echo "JAVA_HOME=$JAVA_HOME"
    echo "ANDROID_HOME=$ANDROID_HOME"
    echo "ANDROID_SDK_ROOT=$ANDROID_SDK_ROOT"
  } >> "$GITHUB_ENV"
fi
if [[ -n "${GITHUB_PATH:-}" ]]; then
  {
    echo "$JAVA_HOME/bin"
    echo "$(dirname "$SDKMANAGER")"
  } >> "$GITHUB_PATH"
fi
