import { BICYCLE, BICYCLE_EQUIPMENT, CITY_CENTER } from "../src/bundled.ts";
import { scenario } from "../src/scenario.ts";
import { Screen } from "../src/screen.ts";

// What a configuration from the server may change.
// Each one is a file in `shared/fixtures`.

const NARROW_EQUIPMENT = 1;
const LONGEST_EQUIPMENT = 5;

scenario("a configuration can reorder the middle steps", async (app) => {
	await app.open({ flow: "flow-area-first" });
	await app.startPlanning();

	await app.chooseServiceArea(CITY_CENTER);
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);
	await app.enterWeeklyHours("20");

	await app.expect(Screen.capacitySummary);
	await app.expectEstimatedStops(48);
});

scenario("configured limits apply to weekly hours", async (app) => {
	await app.open({ config: "config-narrow-hours" });
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(NARROW_EQUIPMENT);
	await app.chooseServiceArea(CITY_CENTER);

	await app.enterWeeklyHours("20");
	await app.expectEnteredHours("20");

	// 10 hours × 2 stops an hour, with every multiplier at 1 in this configuration.
	await app.enterWeeklyHours("10");
	await app.expect(Screen.capacitySummary);
	await app.expectEstimatedStops(20);
});

// On its own the second file would reject 20 hours, so accepting them proves that the broken flow took it down too.
scenario("an unsupported flow discards the whole configuration", async (app) => {
	await app.open({ flow: "flow-unsupported-version", config: "config-narrow-hours" });
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);
	await app.chooseServiceArea(CITY_CENTER);
	await app.enterWeeklyHours("20");

	await app.expect(Screen.capacitySummary);
	await app.expectEstimatedStops(48);
});

scenario("a long list scrolls under a pinned continue", async (app) => {
	await app.open({ config: "config-long-list" });
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);

	await app.expect(Screen.equipmentReadiness);
	await app.expectEveryOptionCanBeScrolledTo(LONGEST_EQUIPMENT);
	await app.expectContinueUnavailable("no item is confirmed yet");

	await app.confirmEquipment(LONGEST_EQUIPMENT);
	await app.expect(Screen.serviceArea);
});
