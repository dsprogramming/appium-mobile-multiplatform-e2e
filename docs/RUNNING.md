# Running the suite

- [What it needs](#what-it-needs)
- [On this computer](#on-this-computer)
- [Which device it uses](#which-device-it-uses)
- [On GitHub](#on-github)
- [When a run fails](#when-a-run-fails)

## What it needs

| Tool | Version |
|---|---|
| macOS with Xcode | Any iPhone simulator |
| Android SDK | Any emulator |
| Google Chrome, for the web | Any current version; Appium downloads the ChromeDriver that fits it |
| Node.js | 22.23.4 or later, 24.22.1 or later, or 26.12.1 or later |
| Java, for Java and Kotlin | 25, for example [Eclipse Temurin](https://adoptium.net/temurin/releases/?version=25) |
| Python, for Python | 3.10 or later |
| Ruby, for Ruby | 3.3 or later, for example from Homebrew; the one in macOS is older |
| .NET, for C# | [SDK 10](https://dotnet.microsoft.com/download/dotnet/10.0) |

Only the platform and the language you run are needed.
Appium 4.1.0 and its three drivers are pinned in `shared/server/` and are installed there on the first run and after an update, not globally.
The packages of each language are pinned as well, and stay in its folder or in the cache of its build tool.

The suite tests the releases of the apps named at the top of [`e2e.yml`](../.github/workflows/e2e.yml), so check out those tags before a run with `--build`.
The app projects are expected next to this folder; other paths are set in [`shared/config/e2e.properties`](../shared/config/e2e.properties).

## On this computer

`./e2e` asks for everything, and takes the same answers in one line:

```bash
./e2e local python ios
```

What is left out takes its default: Java, and every platform.
It starts [`scripts/run.sh`](../scripts/run.sh), and passes these options on to it:

| Option | What it does |
|---|---|
| `--build` | Builds the app from its project first; without it the last build is tested, even an old one |
| `--parallel` | Runs the platforms at the same time; without it Android goes first, iOS second, and the web last |
| `--only NAME` | Runs the scenarios whose name matches |

```bash
./e2e local java ios --build
./e2e local java all --parallel
./e2e local java ios --only StepRulesTest
```

`--only` takes a name in the form the test runner of the language takes:

| Language | Example |
|---|---|
| Java | `StepRulesTest` or `"*goingBack*"` |
| Kotlin | `"*going back*"` |
| Python | `going_back` |
| C# | `GoingBack` |
| Ruby and TypeScript | `"going back"` |

The script starts Appium, runs the scenarios, and stops Appium.
The Android emulator starts by itself and stays open afterwards.
All platforms at once take about three minutes in one language, and the web alone takes about half a minute.

## Which device it uses

The suite takes the first of these that exists, and prints its name:

1. the device named in the settings;
2. an iPhone simulator or an Android emulator that is already running;
3. any other one on this computer, which Appium starts.

A connected Android phone is used only when it is named by its serial number.

The web runs in the Chrome of this computer, in a window of its own that is not shown and shares nothing with yours.
Set `web.headless=false` to watch it.

Name a device for one run in the environment:

```bash
E2E_IOS_DEVICE="iPhone Air" E2E_IOS_VERSION=26.5 ./e2e local java ios
```

Name it for every run on this computer in `shared/config/local.properties`, which Git ignores:

```properties
ios.device=iPhone 17 Pro
ios.version=26.5
android.device=Medium_Phone_API_36.1
```

## On GitHub

The short command shows what it is going to start, starts it after one `y`, waits, and explains a failure:

```bash
./e2e ci python
./e2e ci ruby android
./e2e ci all
```

It works through the scripts of the [Mobile Team Handbook](https://github.com/dsprogramming/mobile-team-handbook) in `scripts/handbook`, which are updated with `scripts/handbook/hb update` and not edited here.
`scripts/handbook/hb ci --list` shows the last runs, and `scripts/handbook/hb ci --report` explains the last failure.

The same without a terminal: open [Actions > E2E](https://github.com/dsprogramming/appium-multiplatform-e2e/actions/workflows/e2e.yml), press **Run workflow**, and choose the language and the platform.

Runs started by hand do not cancel each other, so several languages can be started in a row.
Each language and platform is a job of its own, and keeps its results, screenshots, and the Appium log for 14 days.

iOS and Android are not built there: they are the debug builds from the releases named at the top of [`e2e.yml`](../.github/workflows/e2e.yml).
The web is built from the tag named beside them, because its releases have no files.
A new release of an app is tested once its version is changed in that file.

## When a run fails

| Where | What |
|---|---|
| `build/failures/` | A screenshot and the element tree of the last screen; on the web the tree is the HTML of the page |
| `build/reports/<language>/<platform>/index.html` | The test report of a JVM language |
| `build/test-results/<language>/` | The results as JUnit XML, or as TRX for C# |
| `build/appium.log` | Everything Appium did |
