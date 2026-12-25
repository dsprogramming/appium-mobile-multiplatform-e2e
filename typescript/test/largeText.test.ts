import { AREAS, BICYCLE, BICYCLE_EQUIPMENT, CITY_CENTER, TRANSPORTS } from "../src/bundled.ts";
import { scenario } from "../src/scenario.ts";
import { Screen } from "../src/screen.ts";

scenario("every step stays usable with large text", async (app) => {
	await app.open({ largeText: true });
	await app.expectContinueWithinReach();
	await app.startPlanning();

	await app.expect(Screen.transportMode);
	await app.expectEveryOptionCanBeScrolledTo(TRANSPORTS);
	await app.chooseTransport(BICYCLE);

	await app.expect(Screen.equipmentReadiness);
	await app.expectEveryOptionCanBeScrolledTo(BICYCLE_EQUIPMENT);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);

	await app.expect(Screen.serviceArea);
	await app.expectEveryOptionCanBeScrolledTo(AREAS);
	await app.chooseServiceArea(CITY_CENTER);

	await app.expect(Screen.weeklyHours);
	await app.expectContinueWithinReach();
	await app.enterWeeklyHours("20");

	await app.expect(Screen.capacitySummary);
	await app.expectContinueWithinReach();
	await app.finishSetup();

	await app.expect(Screen.setupComplete);
	await app.expectContinueWithinReach();
});
