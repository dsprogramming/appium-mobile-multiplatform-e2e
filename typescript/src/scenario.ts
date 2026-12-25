import { mkdirSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import { CourierApp } from "./courierApp.ts";
import { root } from "./launch.ts";
import { currentPlatform } from "./platform.ts";

/** Gives a scenario the app, which it opens when it has said how, and closes the app afterwards. */
export function scenario(name: string, steps: (app: CourierApp) => Promise<void>): void {
	test(name, async () => {
		const platform = currentPlatform();
		const app = new CourierApp(platform);
		try {
			await steps(app);
		} catch (error) {
			if (app.isOpen) await keepLastScreen(app, `typescript-${platform.name}-${name.replaceAll(" ", "-")}`);
			throw error;
		} finally {
			await app.close();
		}
	});
}

/** A failed scenario leaves the last screen and its element tree in `build/failures`. */
async function keepLastScreen(app: CourierApp, name: string): Promise<void> {
	const folder = join(root, "build", "failures");
	mkdirSync(folder, { recursive: true });
	writeFileSync(join(folder, `${name}.png`), Buffer.from(await app.driver.takeScreenshot(), "base64"));
	writeFileSync(join(folder, `${name}.xml`), await app.driver.getPageSource());
}
