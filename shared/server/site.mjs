// Serves the built web app to the browser of a run, together with the configuration a scenario asks for.
//
// Usage: node shared/server/site.mjs
//
// The page is opened at /<flow>/<config>/, where each is a file in shared/fixtures or "bundled", the one the app was built with.
// The app loads flow.json and config.json from beside its page, so it gets them the way a real server would send them.

import { existsSync, readFileSync, statSync } from "node:fs";
import { createServer } from "node:http";
import { extname, join, resolve, sep } from "node:path";
import { root, setting } from "./settings.mjs";

const app = resolve(root, setting("web.app"));
const fixtures = join(root, "shared", "fixtures");
const url = new URL(setting("web.url"));

const types = {
	".css": "text/css",
	".html": "text/html",
	".js": "text/javascript",
	".json": "application/json",
	".png": "image/png",
	".svg": "image/svg+xml",
	".woff2": "font/woff2",
};

// The page names its scripts and styles with the path it was built for, for example /name-of-the-site/assets/index.js.
const base = /(?:src|href)="(\/[^"]*?)assets\//.exec(readFileSync(join(app, "index.html"), "utf8"))?.[1] ?? "/";

function fileFor(path) {
	if (path.startsWith(base) && base !== "/") return join(app, path.slice(base.length));
	const page = /^\/([\w-]+)\/([\w-]+)\/(flow\.json|config\.json)?$/.exec(path);
	if (!page) return join(app, path);
	const [, flow, config, file] = page;
	if (!file) return join(app, "index.html");
	const fixture = file === "flow.json" ? flow : config;
	return fixture === "bundled" ? join(app, file) : join(fixtures, `${fixture}.json`);
}

createServer((request, response) => {
	const file = fileFor(decodeURIComponent(new URL(request.url, url).pathname));
	const isKnown = [app, fixtures].some((folder) => file.startsWith(folder + sep)) && existsSync(file) && statSync(file).isFile();
	if (!isKnown) {
		response.writeHead(404).end();
		return;
	}
	response.writeHead(200, { "content-type": types[extname(file)] ?? "application/octet-stream", "cache-control": "no-store" });
	response.end(readFileSync(file));
}).listen(Number(url.port), url.hostname);
