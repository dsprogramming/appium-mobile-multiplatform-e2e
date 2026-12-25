import { readFileSync } from "node:fs";
import { join, resolve } from "node:path";

export const root = resolve(import.meta.dirname, "../../..");

/** How the app is opened. */
export interface Launch {
	/** A file in `shared/fixtures` with the steps to use in place of the bundled ones, as the server would send them. */
	flow?: string;
	/** A file in `shared/fixtures` with the limits, equipment and coefficients to use in place of the bundled ones. */
	config?: string;
	/** Whether the courier has set the text of the device to an accessibility size. */
	largeText?: boolean;
}

export function fixture(name: string): string {
	return readFileSync(join(root, "shared", "fixtures", `${name}.json`), "utf8");
}
