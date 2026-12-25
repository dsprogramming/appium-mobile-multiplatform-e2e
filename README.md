# RouteReady Mobile E2E

[![E2E](https://github.com/dsprogramming/appium-mobile-multiplatform-e2e/actions/workflows/e2e.yml/badge.svg?branch=main)](https://github.com/dsprogramming/appium-mobile-multiplatform-e2e/actions/workflows/e2e.yml)

One Appium test suite, written in several languages, that runs the same user journeys on two native apps: [RouteReady for iOS](https://github.com/dsprogramming/swiftui-uikit-server-driven-onboarding-claude-code) in SwiftUI and UIKit, and [RouteReady for Android](https://github.com/dsprogramming/kotlin-compose-server-driven-onboarding-maestro) in Jetpack Compose.

Sixteen scenarios run on both apps from the same code, about three minutes for both platforms at once.

| Language | Appium client | Test runner |
|---|---|---|
| [Java](java/) 25 | [java-client](https://github.com/appium/java-client) 11.1.0 | JUnit 6 |
| [Python](python/) 3.10 or later | [Appium-Python-Client](https://github.com/appium/python-client) 6.7.12 | pytest 9 |
| [TypeScript](typescript/) 7 | [WebdriverIO](https://webdriver.io) 10.2.0 | The one in Node.js |
| [Ruby](ruby/) 3.3 or later | [appium_lib_core](https://github.com/appium/ruby_lib_core) 14.5.1 | RSpec 3 |
| [Kotlin](kotlin/) 2.5 | [java-client](https://github.com/appium/java-client) 11.1.0 | JUnit 6 |
| [C#](csharp/) 14 | [Appium.WebDriver](https://github.com/appium/dotnet-client) 9.1.0 | NUnit 5 |

Every language has the same scenarios with the same names, in the style of that language, and `check-scenarios.mjs` proves it.

| Scenarios | What it proves |
|---|---|
| Complete plan | A courier reaches a completed plan of 48 weekly stops, cannot go back into it, and can plan another week from scratch |
| Step rules | Each step withholds Continue until its answer is complete and within the limits |
| Kept answers | Going back, starting over and turning the device keep the answers |
| Configuration | A configuration from the server reorders steps, changes limits and lists, and is discarded whole when it is broken |
| Large text | Every step stays usable with accessibility text sizes |

## Run it

The shortest way asks where to run, in which language and on which platform:

```bash
./e2e
```

The same in one line is `./e2e local python ios` for this computer and `./e2e ci python ios` for GitHub.
On this computer it starts `run.sh`, which has more options:

```bash
./run.sh ios --build
./run.sh android --build
./run.sh all
./run.sh all --parallel
./run.sh all --lang python
./run.sh ios --only StepRulesTest
```

`--build` builds the app from its project first; without it the last build is tested, even an old one.
`--parallel` runs both platforms at the same time, which takes about half as long; without it Android goes first and iOS second.
`--lang` chooses the language, which is Java when it is left out; `--lang all` runs every language, one after another.
`--only` runs the scenarios whose name matches, in the form the test runner of the language takes: `StepRulesTest` or `"*goingBack*"` for Java, `"*going back*"` for Kotlin, `going_back` for Python, `GoingBack` for C# and `"going back"` for the languages where a name is a sentence.
The script starts Appium, runs the scenarios, and stops Appium.
The Android emulator starts by itself and stays open afterwards.

## Run it on GitHub

| When | What runs |
|---|---|
| A push to `main` or a pull request, unless it changes only Markdown | Java on both platforms |
| Every Monday | Every language on both platforms |
| By hand | Any language, or all of them, on one platform or on both |

By hand, use the short command, which shows what it is going to start, starts it after one `y`, waits, and explains a failure:

```bash
./e2e ci python
./e2e ci ruby android
./e2e ci all
```

It works through the scripts of the [Mobile Team Handbook](https://github.com/dsprogramming/mobile-team-handbook) in `scripts/handbook`, which are updated with `scripts/handbook/hb update` and not edited here.
`scripts/handbook/hb ci --list` shows the last runs, and `scripts/handbook/hb ci --report` explains the last failure.

The same without a terminal: open [Actions > E2E](https://github.com/dsprogramming/appium-mobile-multiplatform-e2e/actions/workflows/e2e.yml), press **Run workflow**, and choose the language and the platform.

Runs started by hand do not cancel each other, so several languages can be started in a row.
Each language and platform is a job of its own, and keeps its results, screenshots, and the Appium log for 14 days.

The apps are not built there: they are the debug builds from the releases named at the top of [`e2e.yml`](.github/workflows/e2e.yml), so a new release of an app is tested once its version is changed in that file.

## What it needs

| Tool | Version |
|---|---|
| macOS with Xcode | Any iPhone simulator |
| Android SDK | Any emulator |
| Node.js | 22.23.4 or later, 24.22.1 or later, or 26.12.1 or later |
| Java, for Java and Kotlin | 25, for example [Eclipse Temurin](https://adoptium.net/temurin/releases/?version=25) |
| Python, for Python | 3.10 or later |
| Ruby, for Ruby | 3.3 or later, for example from Homebrew; the one in macOS is older |
| .NET, for C# | [SDK 10](https://dotnet.microsoft.com/download/dotnet/10.0) |

Appium 4.1.0 and its two drivers are pinned in `server/` and are installed there on the first run, not globally.
The packages of each language are pinned as well, and stay in its folder or in the cache of its build tool.

Both app projects are expected next to this folder; other paths are set in [`config/e2e.properties`](config/e2e.properties).

## Which device it uses

The suite takes the first of these that exists, and prints its name:

1. the device named in the settings;
2. an iPhone simulator or an Android emulator that is already running;
3. any other one on this computer, which Appium starts.

A connected Android phone is used only when it is named by its serial number.

Name a device for one run in the environment:

```bash
E2E_IOS_DEVICE="iPhone Air" E2E_IOS_VERSION=26.5 ./run.sh ios
```

Name it for every run on this computer in `config/local.properties`, which Git ignores:

```properties
ios.device=iPhone 17 Pro
ios.version=26.5
android.device=Medium_Phone_API_36.1
```

## How it is built

```text
server/      Appium and its drivers, pinned, and session.mjs, which chooses the device
config/      which app to install and which device to use
fixtures/    configurations a server could send, copied from the iOS project
java/        the suite in Java
python/      the suite in Python
typescript/  the suite in TypeScript
ruby/        the suite in Ruby
kotlin/      the suite in Kotlin
csharp/      the suite in C#
scripts/     the handbook scripts for CI
e2e          the short command for every run
run.sh       the run on this computer
```

What comes next is in the [roadmap](ROADMAP.md).

Each language has the same three layers:

| Layer | What it holds |
|---|---|
| Scenarios | What a courier does and should see |
| `CourierApp` | How that is done on a screen, the same for both platforms |
| `Platform` | Everything that differs between iOS and Android |

`server/session.mjs` chooses the device once and writes the session to `build/session-<platform>.json`, so no language has to do it again.

Both apps give their elements the same identifiers, such as `onboarding.primaryAction`, so one locator finds an element on either platform.

A debug build of each app lets a test replace the configuration: iOS reads it from the launch environment and Android from the extras of the intent, and `Platform` hides the difference.
A release build ignores both, so the suite needs debug builds.

An iPhone keeps the app upright, so turning the device proves only that nothing is lost there; an Android phone rearranges the screen.

## When a run fails

| Where | What |
|---|---|
| `build/failures/` | A screenshot and the element tree of the last screen |
| `build/reports/<language>/<platform>/index.html` | The test report of a JVM language |
| `build/test-results/<language>/` | The results as JUnit XML, or as TRX for C# |
| `build/appium.log` | Everything Appium did |
