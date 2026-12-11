#!/usr/bin/env bash
# Idempotent toolchain setup for Claude Code cloud sessions (Ubuntu 24.04, root).
# Installs: JDK 17, Android cmdline-tools + platform 36/37.2 + build-tools, .NET 10 SDK, Node 22 + pnpm.
# Safe to run repeatedly: every step checks before it installs.
set -euo pipefail

ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
CMDLINE_TOOLS_ZIP="commandlinetools-linux-13114758_latest.zip"
ANDROID_PACKAGES=("platform-tools" "platforms;android-36" "platforms;android-37.2" "build-tools;37.0.0")

log() { printf '\033[1;36m[cloud-setup]\033[0m %s\n' "$*"; }
SUDO=""; [ "$(id -u)" -ne 0 ] && SUDO="sudo"

apt_updated=0
apt_install() {
  local missing=()
  for p in "$@"; do dpkg -s "$p" >/dev/null 2>&1 || missing+=("$p"); done
  [ ${#missing[@]} -eq 0 ] && return 0
  if [ $apt_updated -eq 0 ]; then $SUDO apt-get update -qq; apt_updated=1; fi
  log "apt install ${missing[*]}"
  DEBIAN_FRONTEND=noninteractive $SUDO apt-get install -y -qq "${missing[@]}"
}

# 1. JDK 17 (Gradle/AGP), unzip, curl
apt_install openjdk-17-jdk-headless unzip curl ca-certificates
JAVA_HOME_17="/usr/lib/jvm/java-17-openjdk-amd64"

# 2. Android SDK
if [ ! -x "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]; then
  log "Android cmdline-tools → $ANDROID_HOME"
  tmp=$(mktemp -d)
  curl -sSfL -o "$tmp/clt.zip" "https://dl.google.com/android/repository/$CMDLINE_TOOLS_ZIP"
  $SUDO mkdir -p "$ANDROID_HOME/cmdline-tools"
  unzip -q "$tmp/clt.zip" -d "$tmp"
  $SUDO rm -rf "$ANDROID_HOME/cmdline-tools/latest"
  $SUDO mv "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  rm -rf "$tmp"
fi
sdkmanager() { JAVA_HOME="$JAVA_HOME_17" "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "$@"; }
need=()
for p in "${ANDROID_PACKAGES[@]}"; do
  dir="$ANDROID_HOME/${p//;//}"
  [ -d "$dir" ] || need+=("$p")
done
if [ ${#need[@]} -gt 0 ]; then
  log "sdkmanager ${need[*]}"
  yes | sdkmanager --licenses >/dev/null 2>&1 || true
  sdkmanager "${need[@]}" >/dev/null
fi

# 3. .NET 10 SDK (Ubuntu archive ships it for 24.04)
if ! command -v dotnet >/dev/null 2>&1 || ! dotnet --list-sdks | grep -q '^10\.'; then
  apt_install dotnet-sdk-10.0
fi

# 4. Node 22 + pnpm (corepack)
if ! command -v node >/dev/null 2>&1 || [ "$(node -p 'process.versions.node.split(".")[0]')" -lt 22 ]; then
  log "Node 22 is required; install it from nodejs.org or the image's nvm."
  exit 1
fi
if ! command -v pnpm >/dev/null 2>&1; then
  log "enable pnpm via corepack"
  corepack enable pnpm
fi

# 5. Environment for later shells
profile=/etc/profile.d/scydebox.sh
want=$(cat <<ENV
export ANDROID_HOME="$ANDROID_HOME"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export JAVA_HOME="$JAVA_HOME_17"
export DOTNET_CLI_TELEMETRY_OPTOUT=1
export TESTINGPLATFORM_TELEMETRY_OPTOUT=1
ENV
)
if [ ! -f "$profile" ] || [ "$(cat "$profile")" != "$want" ]; then
  echo "$want" | $SUDO tee "$profile" >/dev/null
fi
repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[ -f "$repo_root/android/local.properties" ] || echo "sdk.dir=$ANDROID_HOME" > "$repo_root/android/local.properties"

log "java   $("$JAVA_HOME_17/bin/java" -version 2>&1 | grep -v "Picked up" | head -1)"
log "dotnet $(dotnet --version)"
log "node   $(node --version) · pnpm $(pnpm --version)"
log "android $(ls "$ANDROID_HOME/platforms" | tr '\n' ' ')"
log "done. Open a new shell or: source $profile"
