#!/bin/bash
# Starts Appium, runs the same scenario on one platform or on both in turn, and stops Appium.
#
# Usage: ./run.sh ios|android|all [--build]
#
# --build builds the app from its project first; without it the last build is tested, even an old one.
# The paths and the devices are in config/e2e.properties, and config/local.properties overrides them for one computer.

set -uo pipefail
cd "$(dirname "$0")" || exit 1

usage() { echo "Usage: ./run.sh ios|android|all [--build]" >&2; exit 64; }

case "${1:-}" in
	ios | android) platforms=("$1") ;;
	all) platforms=(android ios) ;;
	*) usage ;;
esac
case "${2:-}" in
	--build) build=1 ;;
	"") build=0 ;;
	*) usage ;;
esac

# The same rule as in Config.java: an environment variable wins over local.properties, which wins over e2e.properties.
setting() {
	local variable
	variable="E2E_$(printf '%s' "$1" | tr 'a-z.' 'A-Z_')"
	if [ -n "${!variable:-}" ]; then printf '%s' "${!variable}"; return; fi
	cat config/e2e.properties config/local.properties 2>/dev/null | sed -n "s/^$1=//p" | tail -1
}

if ! JAVA_HOME="$(/usr/libexec/java_home -F -v 25 2>/dev/null)"; then
	echo "Java 25 is missing: install it from https://adoptium.net/temurin/releases/?version=25" >&2
	exit 1
fi
export JAVA_HOME
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export APPIUM_HOME="$PWD/server"
mkdir -p build

build_ios() {
	xcodebuild build -quiet -project "$(setting ios.project)/RouteReady.xcodeproj" -scheme RouteReady -configuration Debug \
		-destination 'generic/platform=iOS Simulator' -derivedDataPath "$PWD/build/ios" ONLY_ACTIVE_ARCH=YES ARCHS="$(uname -m)"
}

build_android() { (cd "$(setting android.project)" && ./gradlew --console=plain -q :app:assembleDebug); }

if [ "$build" -eq 1 ]; then
	for platform in "${platforms[@]}"; do
		echo "Building the $platform app"
		"build_$platform" || exit 1
	done
fi

if [ ! -x server/node_modules/.bin/appium ]; then
	echo "Installing Appium and its drivers into server/"
	(cd server && npm ci --no-fund --no-audit) || exit 1
fi

url="$(setting appium.url)"
if curl -s -o /dev/null "$url/status"; then
	echo "Something already answers at $url: stop it, or set another appium.url." >&2
	exit 1
fi
server/node_modules/.bin/appium --port "${url##*:}" --log-no-colors >build/appium.log 2>&1 &
server=$!
trap 'kill "$server" 2>/dev/null; wait "$server" 2>/dev/null' EXIT

for _ in $(seq 1 60); do
	curl -s -o /dev/null "$url/status" && break
	if ! kill -0 "$server" 2>/dev/null; then tail -20 build/appium.log >&2; exit 1; fi
	sleep 0.5
done

status=0
for platform in "${platforms[@]}"; do
	echo "Running on $platform"
	if ./gradlew --console=plain -q test "-Pplatform=$platform"; then
		echo "Passed on $platform"
	else
		echo "Failed on $platform: see build/reports/$platform/index.html, build/failures and build/appium.log" >&2
		status=1
	fi
done
exit "$status"
