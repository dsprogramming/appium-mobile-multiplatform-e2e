<div align="center">

# 📱 Appium Multiplatform E2E

### One cross-platform test architecture, six language implementations

The same 16 user journeys run on iOS, Android, and the web.<br/>
Same scenarios, same names, same locators, in the style of each language.

**[Quick start](#-quick-start)** ·
**[Languages](#-six-languages)** ·
**[What it proves](#-what-it-proves)** ·
**[Architecture](#-architecture)** ·
**[CI](#-ci-on-github)** ·
**[Roadmap](docs/ROADMAP.md)**

[![E2E](https://github.com/dsprogramming/appium-multiplatform-e2e/actions/workflows/e2e.yml/badge.svg?branch=main)](https://github.com/dsprogramming/appium-multiplatform-e2e/actions/workflows/e2e.yml)
[![Appium](https://img.shields.io/badge/Appium-4.1.0-662D91?logo=appium&logoColor=white)](shared/server/package.json)
[![iOS](https://img.shields.io/badge/iOS-XCUITest-lightgrey?logo=apple&logoColor=white)](https://github.com/dsprogramming/swiftui-uikit-server-driven-onboarding-claude-code)
[![Android](https://img.shields.io/badge/Android-UiAutomator2-34A853?logo=android&logoColor=white)](https://github.com/dsprogramming/kotlin-compose-server-driven-onboarding-maestro)
[![Web](https://img.shields.io/badge/Web-Chromium-4285F4?logo=googlechrome&logoColor=white)](https://github.com/dsprogramming/typescript-server-driven-onboarding-playwright)
[![Scenarios](https://img.shields.io/badge/scenarios-16%20in%20every%20language-2EA44F)](#-what-it-proves)

[![Java](https://img.shields.io/badge/Java-25%20%C2%B7%20JUnit%206-E76F00?logo=openjdk&logoColor=white)](suites/java)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5%20%C2%B7%20JUnit%206-7F52FF?logo=kotlin&logoColor=white)](suites/kotlin)
[![Python](https://img.shields.io/badge/Python-3.10%2B%20%C2%B7%20pytest%209-3776AB?logo=python&logoColor=white)](suites/python)
[![TypeScript](https://img.shields.io/badge/TypeScript-7%20%C2%B7%20WebdriverIO-3178C6?logo=typescript&logoColor=white)](suites/typescript)
[![Ruby](https://img.shields.io/badge/Ruby-3.3%2B%20%C2%B7%20RSpec%203-CC342D?logo=ruby&logoColor=white)](suites/ruby)
[![C#](https://img.shields.io/badge/C%23-14%20%C2%B7%20NUnit%205-512BD4?logo=dotnet&logoColor=white)](suites/csharp)

</div>

| iOS: SwiftUI and UIKit | Android: Jetpack Compose | Web: TypeScript |
|:---:|:---:|:---:|
| <img src="docs/images/transport-ios.png" width="240" alt="The transport step on an iPhone, with Car selected"> | <img src="docs/images/transport-android.png" width="240" alt="The transport step on an Android phone, with Bicycle selected"> | <img src="docs/images/transport-web.png" width="240" alt="The transport step in a browser, with Scooter selected"> |
| **macOS: AppKit and C++** | **Linux** | **Windows** |
| <img src="docs/images/window-macos.svg" width="240" alt="A drawing of a macOS window: in progress"> | <img src="docs/images/window-linux.svg" width="240" alt="A drawing of a Linux window: planned"> | <img src="docs/images/window-windows.svg" width="240" alt="A drawing of a Windows window: planned"> |

## 📱 Platforms

| Platform | Driver | App under test | Flow | Status |
|---|---|---|---|---|
| [iOS](https://github.com/dsprogramming/swiftui-uikit-server-driven-onboarding-claude-code) | XCUITest | `v0.0.3` | Version 1 | ✅ Ready |
| [Android](https://github.com/dsprogramming/kotlin-compose-server-driven-onboarding-maestro) | UiAutomator2 | `v0.0.3` | Version 1 | ✅ Ready |
| [Web](https://github.com/dsprogramming/typescript-server-driven-onboarding-playwright) | Chromium, in Chrome | `v0.1.0` | Version 1 | ✅ Ready |
| [macOS](https://github.com/dsprogramming/macos-cpp-appkit-server-driven-onboarding) | Mac2 | | Version 2 | 🚧 In progress |
| Windows | [WinCore](https://github.com/appium/appium-wincore-driver) | | Version 2 | 📋 Planned |
| Linux | [Linux Driver](https://github.com/appium/appium-linux-driver) | | Version 2 | 📋 Planned |

iOS, Android, and the web run here today; the [roadmap](docs/ROADMAP.md) says what each of the others needs.
Every driver in the table is an official one of the Appium project, so one server and one protocol serve all six platforms.
The flow is the list of steps an app shows, and its version belongs to the [contract](https://github.com/dsprogramming/server-driven-app-contracts), not to the release of an app.

## 📑 Contents

- [📱 Platforms](#-platforms)
- [✨ At a glance](#-at-a-glance)
- [🚀 Quick start](#-quick-start)
- [🌍 Six languages](#-six-languages)
- [🎯 What it proves](#-what-it-proves)
- [🧱 Architecture](#-architecture)
- [🤖 CI on GitHub](#-ci-on-github)
- [📁 Repository structure](#-repository-structure)
- [📚 Documentation](#-documentation)
- [🔗 Related projects](#-related-projects)
- [📄 License](#-license)

## ✨ At a glance

- **Three apps, one suite.** All of them give their elements the same identifiers, so one name finds an element on every platform.
- **Six languages, one set of scenarios.** Each language has its own implementation, nothing is generated, and [a script](scripts/check-scenarios.mjs) proves that no language misses a scenario or adds one of its own.
- **Results, not appearances.** A scenario checks the exact number of weekly stops, with the arithmetic in a comment beside it.
- **A server's configuration is part of the test.** Scenarios replace the configuration of the app, including with a broken one.
- **One command for every run.** `./e2e` starts any language on any platform, on this computer or on GitHub.
- **Everything is pinned.** Appium, its drivers, and the packages of every language have exact versions, and nothing is installed globally.

This is what a scenario looks like, here in Python:

```python
def test_a_courier_completes_a_plan_from_welcome_to_the_end(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)
    app.enter_weekly_hours("20")

    # 20 hours × 2.4 stops an hour × 0.85 for a bicycle × 1.2 in the city center = 48.96, rounded down once.
    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_estimated_stops(48)
```

## 🚀 Quick start

It needs Node.js, the tools of the language you choose, and those of the platform: Xcode, an Android emulator, or Chrome; [RUNNING.md](docs/RUNNING.md#what-it-needs) has the versions.
The app projects are expected next to this folder, at the release named in [`e2e.yml`](.github/workflows/e2e.yml); the newer iOS code already has the next version of the flow, which this suite does not test yet.

```bash
./e2e
```

It asks where to run, in which language, and on which platform.
The first run needs the apps, so build them with `--build`:

```bash
./e2e local java ios --build
```

The same in one line for other languages and platforms:

| Command | What it runs |
|---|---|
| `./e2e local python ios` | Python on iOS, on this computer |
| `./e2e local java web` | Java on the web, on this computer |
| `./e2e local java all --parallel` | Java on every platform at the same time |
| `./e2e ci ruby android` | Ruby on Android, on GitHub |
| `./e2e ci all` | Every language on every platform, on GitHub |

[RUNNING.md](docs/RUNNING.md) has every option, the choice of a device, and where to look when a run fails.

## 🌍 Six languages

| Language | Appium client | Test runner |
|---|---|---|
| [Java](suites/java/) 25 | [java-client](https://github.com/appium/java-client) 11.1.0 | JUnit 6 |
| [Kotlin](suites/kotlin/) 2.5 | [java-client](https://github.com/appium/java-client) 11.1.0 | JUnit 6 |
| [Python](suites/python/) 3.10 or later | [Appium-Python-Client](https://github.com/appium/python-client) 6.7.12 | pytest 9 |
| [TypeScript](suites/typescript/) 7 | [WebdriverIO](https://webdriver.io) 10.2.0 | The one in Node.js |
| [Ruby](suites/ruby/) 3.3 or later | [appium_lib_core](https://github.com/appium/ruby_lib_core) 14.5.1 | RSpec 3 |
| [C#](suites/csharp/) 14 | [Appium.WebDriver](https://github.com/appium/dotnet-client) 9.1.0 | NUnit 5 |

## 🎯 What it proves

| Scenarios | What they prove |
|---|---|
| Complete plan | A courier reaches a completed plan of 48 weekly stops, cannot go back into it, and can plan another week from scratch |
| Step rules | Each step withholds Continue until its answer is complete and within the limits |
| Kept answers | Going back, starting over and turning the device keep the answers |
| Configuration | A configuration from the server reorders steps, changes limits and lists, and is discarded whole when it is broken |
| Large text | Every step stays usable with accessibility text sizes |

## 🧱 Architecture

```mermaid
flowchart LR
    subgraph language["Each language in suites/"]
        S["Scenarios"] --> C["CourierApp"] --> P["Platform"]
    end
    D["session.mjs<br/>chooses the device"] --> P
    P --> A["Appium"]
    A -->|XCUITest| I["iOS app"]
    A -->|UiAutomator2| R["Android app"]
    A -->|Chromium| W["Web app in Chrome"]
```

| Layer | What it holds |
|---|---|
| Scenarios | What a courier does and should see |
| `CourierApp` | How that is done on a screen, the same for every platform |
| `Platform` | Everything that differs between the platforms |

- **One choice of a device.** [`session.mjs`](shared/server/session.mjs) chooses it once and writes the session to `build/session-<platform>.json`, so no language has to do it again.
- **The same identifiers.** `onboarding.primaryAction` is the main button on every platform: an accessibility identifier on iOS, a test tag on Android, and a `data-testid` on the web.
- **Debug builds on phones.** A debug build lets a test replace the configuration: iOS reads it from the launch environment and Android from the extras of the intent, and `Platform` hides the difference. A release build ignores both.
- **The web app as it is released.** It asks its server for the configuration, so [`site.mjs`](shared/server/site.mjs) serves the built site and sends the file a scenario names.
- **One known difference.** An iPhone keeps the app upright, so turning the device proves only that nothing is lost there; an Android phone and a browser window rearrange the screen.

## 🤖 CI on GitHub

| When | What runs |
|---|---|
| A push to `main` or a pull request, unless it changes only Markdown | Java on every platform |
| Every Monday | Every language on every platform |
| By hand, with `./e2e ci` or [Run workflow](https://github.com/dsprogramming/appium-multiplatform-e2e/actions/workflows/e2e.yml) | Any language, or all of them, on one platform or on all of them |

The releases under test are named in [`e2e.yml`](.github/workflows/e2e.yml): iOS and Android are tested as the debug builds attached to them, and the web is built from its tag.
Each job keeps its results, screenshots, and the Appium log for 14 days.

## 📁 Repository structure

| Path | Contents |
|---|---|
| [`e2e`](e2e) | The one command for every run |
| [`suites/`](suites) | The suite in each language, and the Gradle build of the two JVM languages |
| [`shared/server/`](shared/server) | Appium and its drivers, pinned, the choice of a device, and the server of the web app |
| [`shared/config/`](shared/config) | Which app to test and which device to use |
| [`shared/fixtures/`](shared/fixtures) | Configurations a server could send, copied from the iOS project |
| [`scripts/`](scripts) | The run on this computer, the check of the scenarios, and the [handbook](https://github.com/dsprogramming/mobile-team-handbook) scripts for CI |
| [`docs/`](docs) | How to run the suite, and what comes next |

## 📚 Documentation

| Document | What it answers |
|---|---|
| [docs/RUNNING.md](docs/RUNNING.md) | What do I install, how do I run one scenario or one device, and what do I do when a run fails? |
| [docs/ROADMAP.md](docs/ROADMAP.md) | What comes next? |

## 🔗 Related projects

| Project | What it is |
|---|---|
| [RouteReady for iOS](https://github.com/dsprogramming/swiftui-uikit-server-driven-onboarding-claude-code) | The app under test in SwiftUI and UIKit |
| [RouteReady for Android](https://github.com/dsprogramming/kotlin-compose-server-driven-onboarding-maestro) | The app under test in Kotlin and Jetpack Compose |
| [RouteReady for the web](https://github.com/dsprogramming/typescript-server-driven-onboarding-playwright) | The app under test in TypeScript, which also has its own Playwright tests |
| [Server-Driven App Contracts](https://github.com/dsprogramming/server-driven-app-contracts) | The next version of the flow, shared by every app and the server; this suite still tests the first one |
| [Mobile Team Handbook](https://github.com/dsprogramming/mobile-team-handbook) | The approach behind all of them, and the CI scripts used here |

## 📄 License

No license has been chosen yet, so all rights are reserved by default.
