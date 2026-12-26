// The settings of a run, for the scripts beside this file.
//
// A setting comes from the environment, or else from shared/config/local.properties, or else from shared/config/e2e.properties.

import { existsSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

export const root = dirname(dirname(dirname(fileURLToPath(import.meta.url))));

function readProperties(name) {
	const path = join(root, "shared", "config", name);
	if (!existsSync(path)) return {};
	const lines = readFileSync(path, "utf8").split("\n").filter((line) => line.includes("=") && !line.startsWith("#"));
	return Object.fromEntries(lines.map((line) => [line.slice(0, line.indexOf("=")).trim(), line.slice(line.indexOf("=") + 1).trim()]));
}

const properties = { ...readProperties("e2e.properties"), ...readProperties("local.properties") };

export function setting(key) {
	return process.env[`E2E_${key.toUpperCase().replaceAll(".", "_")}`] ?? properties[key] ?? "";
}
