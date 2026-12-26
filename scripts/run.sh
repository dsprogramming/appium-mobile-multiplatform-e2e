#!/bin/bash
# Starts Appium, runs the same scenarios in one language or in all of them, on one platform or on all of them, and stops Appium.
#
# Usage: scripts/run.sh ios|android|web|all [--lang LANGUAGE] [--parallel] [--build] [--only NAME]
#
# --lang is one of the languages below, java when it is left out, or all, which runs them one after another.
# --only runs the scenarios whose name matches, in the form the test runner of the language takes.
# --parallel runs the platforms at the same time instead of one after the other.
# --build builds the app from its project first; without it the last build is tested, even an old one.
# The paths and the devices are in shared/config/e2e.properties, and shared/config/local.properties overrides them for one computer.

set -uo pipefail
cd "$(dirname "$0")/.." || exit 1

every_language=(java kotlin python ruby typescript csharp)

usage() {
	echo "Usage: scripts/run.sh ios|android|web|all [--lang $(IFS="|"; echo "${every_language[*]}")|all] [--parallel] [--build] [--only NAME]" >&2
	exit 64
}

case "${1:-}" in
	ios | android | web) platforms=("$1") ;;
	all) platforms=(android ios web) ;;
	*) usage ;;
esac
shift
languages=(java)
build=0
parallel=0
only=
while [ $# -gt 0 ]; do
	case "$1" in
		--build) build=1 ;;
		--parallel) parallel=1 ;;
		--only) [ $# -gt 1 ] || usage; only="$2"; shift ;;
		--lang)
			case " ${every_language[*]} all " in *" ${2:-?} "*) ;; *) usage ;; esac
			if [ "$2" = all ]; then languages=("${every_language[@]}"); else languages=("$2"); fi
			shift
			;;
		*) usage ;;
	esac
	shift
done

# The same rule as in shared/server/settings.mjs: an environment variable wins over local.properties, which wins over e2e.properties.
setting() {
	local variable
	variable="E2E_$(printf '%s' "$1" | tr 'a-z.' 'A-Z_')"
	if [ -n "${!variable:-}" ]; then printf '%s' "${!variable}"; return; fi
	cat shared/config/e2e.properties shared/config/local.properties 2>/dev/null | sed -n "s/^$1=//p" | tail -1
}

if [ "${#languages[@]}" -gt 1 ]; then node scripts/check-scenarios.mjs || exit 1; fi

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export APPIUM_HOME="$PWD/shared/server"
mkdir -p build

# The Java that Gradle needs for the Java and Kotlin suites; the Android project chooses its own.
# A JAVA_HOME that is Java 25 already is kept, which is how CI names it and the only way on Linux.
use_java() {
	if grep -qs '^JAVA_VERSION="25' "${JAVA_HOME:-}/release"; then return; fi
	if ! JAVA_HOME="$(/usr/libexec/java_home -F -v 25 2>/dev/null)"; then
		echo "Java 25 is missing: install it from https://adoptium.net/temurin/releases/?version=25" >&2
		return 1
	fi
	export JAVA_HOME
}

build_ios() {
	xcodebuild build -quiet -project "$(setting ios.project)/RouteReady.xcodeproj" -scheme RouteReady -configuration Debug \
		-destination 'generic/platform=iOS Simulator' -derivedDataPath "$PWD/build/ios" ONLY_ACTIVE_ARCH=YES ARCHS="$(uname -m)"
}

build_android() { (cd "$(setting android.project)" && ./gradlew --console=plain -q :app:assembleDebug); }

build_web() { (cd "$(setting web.project)" && npm ci --no-fund --no-audit && npm run build -- --logLevel warn); }

if [ "$build" -eq 1 ]; then
	for platform in "${platforms[@]}"; do
		echo "Building the $platform app"
		"build_$platform" || exit 1
	done
fi

# npm writes this list after an installation, so an older one misses what has been added since.
if [ ! shared/server/node_modules/.package-lock.json -nt shared/server/package-lock.json ]; then
	echo "Installing Appium and its drivers into shared/server/"
	(cd shared/server && npm ci --no-fund --no-audit) || exit 1
fi

for platform in "${platforms[@]}"; do node shared/server/session.mjs "$platform" || exit 1; done

url="$(setting appium.url)"
if curl -s -o /dev/null "$url/status"; then
	echo "Something already answers at $url: stop it, or set another appium.url." >&2
	exit 1
fi
servers=()
trap 'for server in ${servers[@]+"${servers[@]}"}; do kill "$server" 2>/dev/null; wait "$server" 2>/dev/null; done' EXIT

if [[ " ${platforms[*]} " == *" web "* ]]; then
	site="$(setting web.url)"
	if curl -s -o /dev/null "$site"; then
		echo "Something already answers at $site: stop it, or set another web.url." >&2
		exit 1
	fi
	node shared/server/site.mjs >build/site.log 2>&1 &
	servers+=($!)
fi

# Only this computer may connect, because the Android scenarios need shell commands to change the text size.
shared/server/node_modules/.bin/appium --address 127.0.0.1 --port "${url##*:}" --allow-insecure uiautomator2:adb_shell --log-no-colors >build/appium.log 2>&1 &
server=$!
servers+=("$server")

for _ in $(seq 1 60); do
	curl -s -o /dev/null "$url/status" && break
	if ! kill -0 "$server" 2>/dev/null; then tail -20 build/appium.log >&2; exit 1; fi
	sleep 0.5
done
if [ -n "${site:-}" ] && ! curl -s -o /dev/null "$site"; then tail -20 build/site.log >&2; exit 1; fi

# One Gradle build runs every platform: with the configuration cache at the same time, and without it one by one.
run_gradle() {
	local language="$1" platform mode tasks=()
	use_java || return 1
	if [ "$parallel" -eq 1 ]; then mode=(--configuration-cache --parallel --max-workers=4); else mode=(--no-configuration-cache --no-parallel); fi
	for platform in "${platforms[@]}"; do tasks+=(":$language:${platform}Test" --tests "${only:-*}"); done
	suites/gradlew -p suites --console=plain -q --continue "${mode[@]}" "${tasks[@]}"
}

# Every other language runs as one process for each platform.
run_processes() {
	local language="$1" platform process processes=() failed=0
	"prepare_$language" || return 1
	for platform in "${platforms[@]}"; do
		if [ "$parallel" -eq 1 ]; then
			"test_$language" "$platform" 2>&1 | sed "s/^/[$platform] /" &
			processes+=($!)
		else
			"test_$language" "$platform" || failed=1
		fi
	done
	for process in ${processes[@]+"${processes[@]}"}; do wait "$process" || failed=1; done
	return "$failed"
}

prepare_python() {
	[ -x suites/python/.venv/bin/pytest ] && return
	echo "Installing the Python packages into suites/python/.venv/"
	python3 -m venv suites/python/.venv && suites/python/.venv/bin/pip install -q --disable-pip-version-check -r suites/python/requirements.txt
}

test_python() {
	(cd suites/python && E2E_PLATFORM="$1" .venv/bin/pytest -q --junitxml="$results/python/$1.xml" ${only:+-k "$only"})
}

prepare_typescript() {
	[ -d suites/typescript/node_modules ] && return
	echo "Installing the TypeScript packages into suites/typescript/node_modules/"
	(cd suites/typescript && npm ci --no-fund --no-audit --ignore-scripts)
}

test_typescript() {
	mkdir -p "$results/typescript"
	(cd suites/typescript && E2E_PLATFORM="$1" node --test --test-concurrency=1 ${only:+--test-name-pattern="$only"} \
		--test-reporter=spec --test-reporter-destination=stdout --test-reporter=junit --test-reporter-destination="$results/typescript/$1.xml" "test/*.test.ts")
}

prepare_ruby() {
	export BUNDLE_GEMFILE="$PWD/suites/ruby/Gemfile" BUNDLE_PATH="$PWD/suites/ruby/vendor/bundle" BUNDLE_FROZEN=true
	bundle check >/dev/null 2>&1 && return
	echo "Installing the Ruby gems into suites/ruby/vendor/bundle/"
	bundle install --quiet
}

test_ruby() {
	(cd suites/ruby && E2E_PLATFORM="$1" bundle exec rspec --format progress --format RspecJunitFormatter --out "$results/ruby/$1.xml" ${only:+--example-matches "$only"})
}

# The build comes first, because several platforms at the same time would build into one folder.
prepare_csharp() {
	export DOTNET_CLI_TELEMETRY_OPTOUT=1 DOTNET_NOLOGO=1
	if [[ $'\n'"$(dotnet --list-sdks 2>/dev/null)" != *$'\n10.'* ]]; then
		echo ".NET 10 is missing: install the SDK from https://dotnet.microsoft.com/download/dotnet/10.0" >&2
		return 1
	fi
	dotnet build suites/csharp --verbosity quiet -p:RestoreLockedMode=true
}

test_csharp() {
	E2E_PLATFORM="$1" dotnet test suites/csharp --no-build --logger "console;verbosity=normal" --logger "trx;LogFileName=$results/csharp/$1.trx" ${only:+--filter "FullyQualifiedName~$only"}
}

results="$PWD/build/test-results"
status=0
for language in "${languages[@]}"; do
	echo "Running $language on ${platforms[*]}"
	case "$language" in
		java | kotlin) run_gradle "$language" ;;
		*) run_processes "$language" ;;
	esac || { echo "Failed: $language" >&2; status=1; }
done
[ "$status" -eq 0 ] || echo "Something failed: see build/test-results, build/failures and build/appium.log" >&2
exit "$status"
