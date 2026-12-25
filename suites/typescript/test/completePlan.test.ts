import { BICYCLE, BICYCLE_EQUIPMENT, CAR, CAR_EQUIPMENT, CITY_CENTER, RESIDENTIAL } from "../src/bundled.ts";
import { scenario } from "../src/scenario.ts";
import { Screen } from "../src/screen.ts";

scenario("a courier completes a plan from welcome to the end", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);
	await app.chooseServiceArea(CITY_CENTER);
	await app.enterWeeklyHours("20");

	// 20 hours × 2.4 stops an hour × 0.85 for a bicycle × 1.2 in the city center = 48.96, rounded down once.
	await app.expect(Screen.capacitySummary);
	await app.expectEstimatedStops(48);

	await app.finishSetup();
	await app.expect(Screen.setupComplete);
	await app.expectEstimatedStops(48);
	await app.expectNoWayBackToThePlan();
});

scenario("planning another week starts with no answers", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(CAR);
	await app.confirmEquipment(CAR_EQUIPMENT);
	await app.chooseServiceArea(RESIDENTIAL);
	await app.enterWeeklyHours("20");
	await app.finishSetup();

	await app.planAnotherWeek();
	await app.startPlanning();

	await app.expect(Screen.transportMode);
	await app.expectContinueUnavailable("a new plan must not inherit the previous transport");
});
