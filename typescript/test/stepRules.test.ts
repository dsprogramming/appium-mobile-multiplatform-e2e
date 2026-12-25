import { BICYCLE, BICYCLE_EQUIPMENT, CAR, CITY_CENTER } from "../src/bundled.ts";
import { scenario } from "../src/scenario.ts";
import { Screen } from "../src/screen.ts";

// What each step asks for before it lets the courier continue.

scenario("transport withholds continue until something is selected", async (app) => {
	await app.open();
	await app.startPlanning();

	await app.expect(Screen.transportMode);
	await app.expectContinueUnavailable("no transport is selected yet");

	await app.tapOption(BICYCLE);
	await app.expectContinueAvailable();
});

scenario("service area withholds continue until something is selected", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);

	await app.expect(Screen.serviceArea);
	await app.expectContinueUnavailable("no area is selected yet");

	await app.tapOption(CITY_CENTER);
	await app.expectContinueAvailable();
});

scenario("equipment withholds continue until every item is confirmed", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);

	await app.expect(Screen.equipmentReadiness);
	for (let item = 0; item < BICYCLE_EQUIPMENT; item++) {
		await app.expectContinueUnavailable(`${item} of ${BICYCLE_EQUIPMENT} items are confirmed`);
		await app.tapOption(item);
	}
	await app.expectContinueAvailable();
});

scenario("changing transport clears equipment readiness", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.expect(Screen.equipmentReadiness);
	for (let item = 0; item < BICYCLE_EQUIPMENT; item++) {
		await app.tapOption(item);
	}
	await app.expectContinueAvailable();

	await app.changeTransport();
	await app.chooseTransport(CAR);

	await app.expect(Screen.equipmentReadiness);
	await app.expectContinueUnavailable("another transport needs its own equipment confirmed");
});

scenario("hours below the minimum keep the courier on the step", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);
	await app.chooseServiceArea(CITY_CENTER);

	await app.enterWeeklyHours("2");
	await app.expectEnteredHours("2");

	// An accepted value proves that the step refused the first one and not every one.
	await app.enterWeeklyHours("20");
	await app.expect(Screen.capacitySummary);
});

scenario("hours above the maximum are rejected and fractions accepted", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);
	await app.chooseServiceArea(CITY_CENTER);

	await app.enterWeeklyHours("61");
	await app.expectEnteredHours("61");

	// 12.5 hours × 2.4 × 0.85 × 1.2 = 30.6, rounded down once.
	await app.enterWeeklyHours("12.5");
	await app.expect(Screen.capacitySummary);
	await app.expectEstimatedStops(30);
});
