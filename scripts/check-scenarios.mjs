// Checks that every language has the same scenarios, so a new one cannot be forgotten in one of them.
//
// Usage: node scripts/check-scenarios.mjs
//
// Each language writes a name in its own style, so names are compared without case, spaces and punctuation.

import { existsSync, readdirSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(dirname(fileURLToPath(import.meta.url))), "suites");

const languages = {
	java: { folder: "java/src/test/java/io/routeready/e2e/scenarios", name: /void (\w+)\(CourierApp/g },
	kotlin: { folder: "kotlin/src/test/kotlin/io/routeready/e2e/scenarios", name: /fun `(.+?)`\(/g },
	python: { folder: "python/tests", name: /def test_(\w+)\(/g },
	ruby: { folder: "ruby/spec", name: /\bit "(.+?)"/g },
	typescript: { folder: "typescript/test", name: /scenario\("(.+?)"/g },
	csharp: { folder: "csharp/Scenarios", name: /\[Test\]\s+public void (\w+)\(/g },
};

function scenarios({ folder, name }) {
	const files = readdirSync(join(root, folder)).map((file) => readFileSync(join(root, folder, file), "utf8"));
	return files.flatMap((text) => [...text.matchAll(name)].map((match) => match[1].replace(/[^a-z0-9]/gi, "").toLowerCase()));
}

const found = Object.entries(languages)
	.filter(([, { folder }]) => existsSync(join(root, folder)))
	.map(([language, source]) => ({ language, names: scenarios(source) }));
const every = new Set(found.flatMap(({ names }) => names));
const problems = found.flatMap(({ language, names }) => [
	...[...every].filter((name) => !names.includes(name)).map((name) => `${language} has no scenario ${name}`),
	...names.filter((name, index) => names.indexOf(name) !== index).map((name) => `${language} has two scenarios ${name}`),
]);

if (every.size === 0) problems.push("No scenarios were found");
if (problems.length > 0) {
	console.error(problems.join("\n"));
	process.exit(1);
}
console.log(`${every.size} scenarios in ${found.map(({ language }) => language).join(", ")}`);
