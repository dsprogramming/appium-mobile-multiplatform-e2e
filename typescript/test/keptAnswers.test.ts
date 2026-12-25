import { BICYCLE, BICYCLE_EQUIPMENT, CITY_CENTER, SCOOTER } from "../src/bundled.ts";
import { scenario } from "../src/scenario.ts";
import { Screen } from "../src/screen.ts";

// What survives when a courier goes back, starts over or turns the device.

scenario("going back keeps an earlier answer", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(SCOOTER);
	await app.expect(Screen.equipmentReadiness);

	await app.goBack();

	await app.expect(Screen.transportMode);
	await app.expectContinueAvailable();
});

scenario("starting over keeps earlier answers for review", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);
	await app.chooseServiceArea(CITY_CENTER);
	await app.enterWeeklyHours("20");

	// Unlike planning another week, which discards the plan, starting over revisits it from the top.
	await app.startOver();
	await app.startPlanning();

	await app.expect(Screen.transportMode);
	await app.expectContinueAvailable();
});

scenario("turning the device keeps the step and its answer", async (app) => {
	await app.open();
	await app.startPlanning();
	await app.chooseTransport(BICYCLE);
	await app.confirmEquipment(BICYCLE_EQUIPMENT);
	await app.chooseServiceArea(CITY_CENTER);
	await app.typeWeeklyHours("20");

	await app.turnTheDevice("LANDSCAPE");
	await app.expectEnteredHours("20");
	await app.turnTheDevice("PORTRAIT");
	await app.expectEnteredHours("20");

	await app.continueToNextStep();
	await app.expect(Screen.capacitySummary);
	await app.expectEstimatedStops(48);
});
