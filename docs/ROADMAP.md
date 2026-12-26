# Roadmap

What comes next for this suite, in this order.
A finished item leaves the list.

## 1. Prove CI in every language

- [ ] Java passes on Android, iOS and the web on GitHub.
- [ ] Kotlin, Python, Ruby, TypeScript and C# pass there too, each started with `./e2e ci`.
- [ ] The weekly run of every language passes twice in a row.

## 2. Test two versions of the flow side by side

Every app moves to version 2 at its own time, so one run may test version 1 on Android and the web and version 2 on iOS.

- [ ] One file names each app under test: its platform, its release, and the version of its flow; CI and `./e2e` read it.
- [ ] `session.mjs` writes the version of the flow into the session, so no language has to find it out.
- [ ] The names of the screens and the fixtures exist for each version, and a scenario that both versions share is written once.
- [ ] A scenario of one version says so, and `check-scenarios.mjs` compares that between the languages too.
- [ ] iOS `v0.0.3` and iOS `v0.1.0` both pass.
- [ ] Version 1 is deleted here once the last app has left it.

## 3. Add macOS

The macOS app starts with version 2 of the flow, so it needs the step before.

- [ ] The app has its first screens and a release with a debug build.
- [ ] The Mac2 driver is pinned in `shared/server/`, and one scenario passes on this computer and on GitHub.
- [ ] The scenarios of version 2 pass in every language.

## 4. Add Windows and Linux

Neither app exists yet, so nothing starts here before their first releases.
The drivers are chosen, both official and made for Appium 4:

- **Windows: [WinCore](https://github.com/appium/appium-wincore-driver).** It reads the app through Microsoft UI Automation and is the official replacement for the Windows driver, which does not work with Appium 4.
- **Linux: [Linux Driver](https://github.com/appium/appium-linux-driver).** It reads the app through AT-SPI2, the accessibility interface of Linux, so it works with GTK and Qt on GNOME and KDE.
  Its first release is from December 2026, so it is tried on one scenario before the rest are written.

- [ ] Each app has a release that a test can start with its own configuration.
- [ ] The drivers are pinned in `shared/server/`, and one scenario passes with each of them on GitHub.
- [ ] The scenarios of version 2 pass on both systems in every language.

## 5. Move the choice of language into the Mobile Team Handbook

`./e2e` is tried here first, because this is the project with the most to choose from.
Its useful part is general: it reads the `choice` inputs of a workflow and offers them as lists, so it fits any project.

- [ ] `./e2e ci` has been used for every language, and what was awkward is fixed here.
- [ ] `hb ci --start` in the [handbook](https://github.com/dsprogramming/mobile-team-handbook) offers the `choice` inputs of the workflow itself, with a self-test and both languages of its guide.
- [ ] This project takes that release with `scripts/handbook/hb update`, and `./e2e` keeps only what is specific to it: the runs on this computer.
