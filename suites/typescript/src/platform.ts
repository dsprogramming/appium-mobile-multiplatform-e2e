// Everything that differs between the platforms; screens and scenarios know nothing about it.

import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { type Browser, remote } from "webdriverio";
import { fixture, type Launch, root } from "./launch.ts";

export type Orientation = "LANDSCAPE" | "PORTRAIT";

type Capabilities = Record<string, unknown>;

/** The Appium server and the device of this run, which `shared/server/session.mjs` has written for every language. */
interface Session {
	url: string;
	capabilities: Capabilities;
	/** Where the web app is served; a platform that installs its app has none. */
	page?: string;
}

/** The first session on a simulator builds WebDriverAgent, which takes minutes. */
const LONGEST_REQUEST = 600_000;

export abstract class Platform {
	abstract readonly name: string;
	/** The only text field of the app has no identifier on any platform, so its type finds it. */
	abstract readonly textField: string;

	/** Opens a fresh app with no earlier answers. */
	async open(launch: Launch): Promise<Browser> {
		const session = this.session();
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

	protected session(): Session {
		const file = join(root, "build", `session-${this.name}.json`);
		if (!existsSync(file)) throw new Error(`No ${file}: start the suite with ./e2e`);
		return JSON.parse(readFileSync(file, "utf8")) as Session;
	}

	/** Leaves the device as it was before `open`. */
	async close(driver: Browser): Promise<void> {
		await driver.deleteSession();
	}

	async turn(driver: Browser, orientation: Orientation): Promise<void> {
		await driver.setOrientation(orientation);
	}

	/** Every platform has the same identifiers, and its own place for them. */
	byIdentifier(identifier: string): string {
		return `id:${identifier}`;
	}

	async enteredText(field: WebdriverIO.Element): Promise<string> {
		return field.getText();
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

class Web extends Platform {
	readonly name = "web";
	readonly textField = "input[type=text]";

	/** The server of the page sends the configuration that its address names, as `shared/server/site.mjs` says. */
	override async open(launch: Launch): Promise<Browser> {
		const driver = await super.open(launch);
		await driver.url(`${this.session().page}/${launch.flow ?? "bundled"}/${launch.config ?? "bundled"}/`);
		return driver;
	}

	/** The size of the text is a setting of the browser, which is 16 pixels until a person changes it. */
	protected launchCapabilities(launch: Launch): Capabilities {
		const chrome = this.session().capabilities["goog:chromeOptions"] as Capabilities;
		return { "goog:chromeOptions": { ...chrome, prefs: { "webkit.webprefs.default_font_size": launch.largeText ? 32 : 16 } } };
	}

	override byIdentifier(identifier: string): string {
		return `[data-testid="${identifier}"]`;
	}

	override async enteredText(field: WebdriverIO.Element): Promise<string> {
		return field.getValue();
	}

	/** An option is a label around the radio button or the checkbox that holds the state. */
	async isChosen(option: WebdriverIO.Element): Promise<boolean> {
		return option.$("input").isSelected();
	}

	/** A window has no orientation, so its width and height change places. */
	override async turn(driver: Browser, orientation: Orientation): Promise<void> {
		const { width, height } = await driver.getWindowSize();
		const [short, long] = [Math.min(width, height), Math.max(width, height)];
		await (orientation === "LANDSCAPE" ? driver.setWindowSize(long, short) : driver.setWindowSize(short, long));
	}

	/** A computer has no keyboard on the screen, so there is nothing to hide. */
	async finishTyping(): Promise<void> {}
}

/** The platform of this run, which `scripts/run.sh` passes in the environment. */
export function currentPlatform(): Platform {
	switch (process.env.E2E_PLATFORM) {
		case "android":
			return new Android();
		case "web":
			return new Web();
		default:
			return new Ios();
	}
}
