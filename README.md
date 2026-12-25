# RouteReady Mobile E2E

One Java and Appium test suite that runs the same user journey on two native apps: [RouteReady for iOS](https://github.com/dsprogramming/swiftui-uikit-server-driven-onboarding-claude-code) in SwiftUI and UIKit, and [RouteReady for Android](https://github.com/dsprogramming/kotlin-compose-server-driven-onboarding-maestro) in Jetpack Compose.

The suite has one scenario so far: a courier goes from the welcome screen to a completed plan of 48 weekly stops.

## Run it

```bash
./run.sh ios --build
./run.sh android --build
./run.sh all
```

`--build` builds the app from its project first; without it the last build is tested, even an old one.
The script starts Appium, runs the scenario, and stops Appium.
The Android emulator starts by itself and stays open afterwards.

## What it needs

| Tool | Version |
|---|---|
| macOS with Xcode and an iOS simulator | iPhone 17 Pro with iOS 26.5 by default |
| Android SDK with an emulator | `Medium_Phone_API_36.1` by default |
| Java | 17 |
| Node.js | 22.22.2 or later, 24.15 or later, or 26 |

Appium 4.1.0 and its two drivers are pinned in `server/` and are installed there on the first run, not globally.

Both app projects are expected next to this folder.
Other paths and devices are set in [`config/e2e.properties`](config/e2e.properties) or in the environment, for example `E2E_IOS_DEVICE="iPhone Air" E2E_IOS_VERSION=27.2 ./run.sh ios`.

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
