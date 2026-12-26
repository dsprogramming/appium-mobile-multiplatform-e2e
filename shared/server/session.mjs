// Chooses the device of a run and writes the session every language opens: build/session-<platform>.json.
//
// Usage: node shared/server/session.mjs ios|android
//
// A setting comes from the environment, or else from shared/config/local.properties, or else from shared/config/e2e.properties.

import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = dirname(dirname(dirname(fileURLToPath(import.meta.url))));

class SetupError extends Error {}

function readProperties(name) {
	const path = join(root, "shared", "config", name);
	if (!existsSync(path)) return {};
	const lines = readFileSync(path, "utf8").split("\n").filter((line) => line.includes("=") && !line.startsWith("#"));
	return Object.fromEntries(lines.map((line) => [line.slice(0, line.indexOf("=")).trim(), line.slice(line.indexOf("=") + 1).trim()]));
}

const properties = { ...readProperties("e2e.properties"), ...readProperties("local.properties") };

function setting(key) {
	return process.env[`E2E_${key.toUpperCase().replaceAll(".", "_")}`] ?? properties[key] ?? "";
}

function builtApp(key) {
	const path = resolve(root, setting(key));
	if (!existsSync(path)) throw new SetupError(`No app at ${path}: run ./e2e local with --build, or change ${key}`);
	return path;
}

function run(command, ...args) {
	return execFileSync(command, args, { encoding: "utf8", stdio: ["ignore", "pipe", "ignore"] });
}

// The simulator the settings name, or else an iPhone that is running, or else the last used one.
function chooseSimulator() {
	const name = setting("ios.device");
	const version = setting("ios.version");
	const all = Object.entries(JSON.parse(run("xcrun", "simctl", "list", "devices", "available", "--json")).devices).flatMap(([runtime, devices]) => {
		const match = /\.iOS-(\d+)-(\d+)/.exec(runtime);
		return match ? devices.map((device) => ({ ...device, version: `${match[1]}.${match[2]}` })) : [];
	});
	const rank = (device) => `${device.state === "Booted" ? 1 : 0} ${device.lastUsedAt ?? ""}`;
	const [best] = all
		.filter((device) => (name ? device.name === name || device.udid === name : device.name.startsWith("iPhone")))
		.filter((device) => !version || device.version === version)
		.sort((a, b) => rank(b).localeCompare(rank(a)) || Number(b.version) - Number(a.version));
	if (best) return best;
	if (all.length === 0) throw new SetupError("This Mac has no iOS simulator. Install one in Xcode > Settings > Components.");
	const wanted = `${name ? `simulator "${name}"` : "iPhone simulator"}${version ? ` with iOS ${version}` : ""}`;
	const known = all.map((device) => `${device.name}, iOS ${device.version}`).join("; ");
	throw new SetupError(`This Mac has no ${wanted}. Set ios.device and ios.version to one of these, or leave them empty: ${known}`);
}

// The device the settings name, or else an emulator that is running, or else any emulator. A phone is used only when it is named.
function chooseAndroid() {
	const wanted = setting("android.device");
	const sdk = process.env.ANDROID_HOME ?? join(process.env.HOME, "Library/Android/sdk");
	const adb = join(sdk, "platform-tools/adb");
	const connected = run(adb, "devices")
		.split("\n")
		.filter((line) => line.endsWith("\tdevice"))
		.map((line) => line.split("\t")[0])
		.map((serial) => {
			const isEmulator = serial.startsWith("emulator-");
			return { serial, isEmulator, name: isEmulator ? run(adb, "-s", serial, "shell", "getprop", "ro.boot.qemu.avd_name").trim() : serial };
		});
	const running = connected.find((device) => (wanted ? wanted === device.serial || wanted === device.name : device.isEmulator));
	if (running) return running;
	const emulators = run(join(sdk, "emulator/emulator"), "-list-avds").split("\n").filter(Boolean);
	const [name] = wanted ? emulators.filter((emulator) => emulator === wanted) : emulators;
	if (name) return { name };
	if (!wanted) throw new SetupError("This computer has no Android emulator. Create one in Android Studio > Device Manager.");
	const known = [...emulators, ...connected.map((device) => device.serial)].join(", ");
	throw new SetupError(`There is no "${wanted}" device. Set android.device to one of these, or leave it empty: ${known}`);
}

const platforms = {
	ios() {
		const device = chooseSimulator();
		return {
			device: `${device.name}, iOS ${device.version}`,
			capabilities: {
				platformName: "iOS",
				"appium:automationName": "XCUITest",
				"appium:app": builtApp("ios.app"),
				// Appium starts this simulator when it is not running yet.
				"appium:udid": device.udid,
				"appium:deviceName": device.name,
				"appium:platformVersion": device.version,
				// The first session builds WebDriverAgent, which takes minutes rather than seconds.
				"appium:wdaLaunchTimeout": 300_000,
				// Without the first, Appium restarts a simulator that runs without a window; without the second, it builds WebDriverAgent again.
				...(setting("ios.prepared") === "true" && { "appium:isHeadless": true, "appium:usePrebuiltWDA": true }),
			},
		};
	},
	android() {
		const device = chooseAndroid();
		return {
			device: device.name,
			capabilities: {
				platformName: "Android",
				"appium:automationName": "UiAutomator2",
				"appium:app": builtApp("android.app"),
				// Without it the driver keeps an installed app of the same version, even when it is another build.
				"appium:enforceAppInstall": true,
				"appium:disableWindowAnimation": true,
				// Compose publishes a test tag as it is written, while the driver would look for "<package>:id/<tag>".
				"appium:settings[disableIdLocatorAutocompletion]": true,
				// Appium starts an emulator that is not running by its name.
				...(device.serial
					? { "appium:udid": device.serial }
					: { "appium:avd": device.name, "appium:avdLaunchTimeout": 180_000, "appium:avdReadyTimeout": 180_000 }),
			},
		};
	},
};

const platform = process.argv[2];
try {
	const { device, capabilities } = platforms[platform]();
	mkdirSync(join(root, "build"), { recursive: true });
	writeFileSync(join(root, "build", `session-${platform}.json`), JSON.stringify({ platform, url: setting("appium.url"), capabilities }, null, "\t"));
	console.log(`${platform}: ${device}`);
} catch (error) {
	if (!(error instanceof SetupError)) throw error;
	console.error(error.message);
	process.exit(1);
}
