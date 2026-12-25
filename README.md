# RouteReady Mobile E2E

One Java and Appium test suite that runs the same user journey on two native apps: [RouteReady for iOS](https://github.com/dsprogramming/swiftui-uikit-server-driven-onboarding-claude-code) in SwiftUI and UIKit, and [RouteReady for Android](https://github.com/dsprogramming/kotlin-compose-server-driven-onboarding-maestro) in Jetpack Compose.

The suite has one scenario so far: a courier goes from the welcome screen to a completed plan of 48 weekly stops.

## Run it

```bash
./run.sh ios --build
./run.sh android --build
./run.sh all
./run.sh all --parallel
```

`--build` builds the app from its project first; without it the last build is tested, even an old one.
`--parallel` runs both platforms at the same time, which takes about half as long; without it Android goes first and iOS second.
The script starts Appium, runs the scenario, and stops Appium.
The Android emulator starts by itself and stays open afterwards.

## What it needs

| Tool | Version |
|---|---|
| macOS with Xcode | Any iPhone simulator |
| Android SDK | Any emulator |
| Java | 25, for example [Eclipse Temurin](https://adoptium.net/temurin/releases/?version=25) |
| Node.js | 22.22.2 or later, 24.15 or later, or 26 |

Appium 4.1.0 and its two drivers are pinned in `server/` and are installed there on the first run, not globally.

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
server/      Appium and its drivers, pinned
config/      which app to install and which device to use
src/test/java/io/routeready/e2e/
├── scenarios/   what a courier does and should see
├── screens/     how that is done on a screen, the same for both platforms
└── platform/    everything that differs between iOS and Android
run.sh
```

Both apps give their elements the same identifiers, such as `onboarding.primaryAction`, so one locator finds an element on either platform.

## When a run fails

| Where | What |
|---|---|
| `build/failures/` | A screenshot and the element tree of the last screen |
| `build/reports/<platform>/index.html` | The test report |
| `build/test-results/<platform>/` | JUnit XML |
| `build/appium.log` | Everything Appium did |
