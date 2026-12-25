// Everything that differs between the two platforms; screens and scenarios know nothing about it.

import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { type Browser, remote } from "webdriverio";
import { fixture, type Launch, root } from "./launch.ts";

export type Orientation = "LANDSCAPE" | "PORTRAIT";

type Capabilities = Record<string, unknown>;

/** The first session on a simulator builds WebDriverAgent, which takes minutes. */
const LONGEST_REQUEST = 600_000;

export abstract class Platform {
	abstract readonly name: string;
	/** The only text field of the app has no identifier on either platform, so its type finds it. */
	abstract readonly textField: string;

	/** Installs the app on the device and opens it with no earlier answers. */
	async open(launch: Launch): Promise<Browser> {
		const file = join(root, "build", `session-${this.name}.json`);
		if (!existsSync(file)) throw new Error(`No ${file}: start the suite with ./e2e`);
		const session = JSON.parse(readFileSync(file, "utf8")) as { url: string; capabilities: Capabilities };
		const url = new URL(session.url);
		return remote({
			hostname: url.hostname,
			port: Number(url.port),
			path: url.pathname,
			// An error is thrown as well, and the one from an iPhone that cannot be turned is expected.
			logLevel: "silent",
			connectionRetryTimeout: LONGEST_REQUEST,
			connectionRetryCount: 0,
			capabilities: { ...session.capabilities, ...this.launchCapabilities(launch) },
		});
	}

	/** Leaves the device as it was before `open`. */
	async close(driver: Browser): Promise<void> {
		await driver.deleteSession();
	}

	async turn(driver: Browser, orientation: Orientation): Promise<void> {
		await driver.setOrientation(orientation);
	}

	protected abstract launchCapabilities(launch: Launch): Capabilities;

	abstract isChosen(option: WebdriverIO.Element): Promise<boolean>;

	abstract finishTyping(driver: Browser): Promise<void>;
}

class Ios extends Platform {
	readonly name = "ios";
	readonly textField = "class name:XCUIElementTypeTextField";

	/** A debug build reads the configuration and the animation switch from its environment. */
	protected launchCapabilities(launch: Launch): Capabilities {
		const env = {
			ROUTEREADY_ANIMATIONS: "off",
			...(launch.flow && { ROUTEREADY_RESOURCE_FLOW: fixture(launch.flow) }),
			...(launch.config && { ROUTEREADY_RESOURCE_CONFIG: fixture(launch.config) }),
		};
		const textSize = ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXL"];
		return { "appium:processArguments": { args: launch.largeText ? textSize : [], env } };
	}

	async isChosen(option: WebdriverIO.Element): Promise<boolean> {
		return option.isSelected();
	}

	/** An iPhone keeps the app upright and reports that as an error, while an iPad turns it. */
	override async turn(driver: Browser, orientation: Orientation): Promise<void> {
		try {
			await super.turn(driver, orientation);
		} catch (error) {
			if (!String(error).includes("Unable To Rotate Device")) throw error;
		}
	}

	/** The action stays above the keyboard, so there is nothing to hide. */
	async finishTyping(): Promise<void> {}
}

class Android extends Platform {
	readonly name = "android";
	readonly textField = "class name:android.widget.EditText";
	private earlierFontScale?: string;

	override async open(launch: Launch): Promise<Browser> {
		const driver = await super.open(launch);
		// The size belongs to the device and not to the app, so it is put back in close.
		if (launch.largeText) {
			this.earlierFontScale = await this.settings(driver, "get", "system", "font_scale");
			await this.settings(driver, "put", "system", "font_scale", "2.0");
		}
		return driver;
	}

	override async close(driver: Browser): Promise<void> {
		if (this.earlierFontScale !== undefined) {
			// A device on which nobody has changed the size has no value yet.
			await this.settings(driver, "put", "system", "font_scale", this.earlierFontScale === "null" ? "1.0" : this.earlierFontScale);
		}
		await super.close(driver);
	}

	private async settings(driver: Browser, ...args: string[]): Promise<string> {
		return String(await driver.execute("mobile: shell", { command: "settings", args })).trim();
	}

	/** A debug build reads the configuration from the extras of its intent, in Base64. */
	protected launchCapabilities(launch: Launch): Capabilities {
		const extra = (name: string, file?: string) => (file ? [`--es ${name} ${Buffer.from(fixture(file)).toString("base64")}`] : []);
		return { "appium:optionalIntentArguments": [...extra("routeready.flow", launch.flow), ...extra("routeready.config", launch.config)].join(" ") };
	}

	/** One of several is a radio button, which is selected; one of many is a checkbox, which is checked. */
	async isChosen(option: WebdriverIO.Element): Promise<boolean> {
		return (await option.getAttribute("selected")) === "true" || (await option.getAttribute("checked")) === "true";
	}

	async finishTyping(driver: Browser): Promise<void> {
		await driver.hideKeyboard();
	}
}

/** The platform of this run, which `scripts/run.sh` passes in the environment. */
export function currentPlatform(): Platform {
	return process.env.E2E_PLATFORM === "android" ? new Android() : new Ios();
}
