package io.routeready.e2e.scenarios;

import static io.routeready.e2e.scenarios.Bundled.*;

import io.routeready.e2e.platform.AppSession;
import io.routeready.e2e.platform.Launch;
import io.routeready.e2e.screens.CourierApp;
import io.routeready.e2e.screens.Screen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** What a configuration from the server may change. Each one is a file in {@code shared/fixtures}. */
@ExtendWith(AppSession.class)
class ConfigurationTest {
    private static final int NARROW_EQUIPMENT = 1;
    private static final int LONGEST_EQUIPMENT = 5;

    @Test
    void aConfigurationCanReorderTheMiddleSteps(CourierApp app) {
        app.open(Launch.withFlow("flow-area-first"));
        app.startPlanning();

        app.chooseServiceArea(CITY_CENTER);
        app.chooseTransport(BICYCLE);
        app.confirmEquipment(BICYCLE_EQUIPMENT);
        app.enterWeeklyHours("20");

        app.expect(Screen.CAPACITY_SUMMARY);
        app.expectEstimatedStops(48);
    }

    @Test
    void configuredLimitsApplyToWeeklyHours(CourierApp app) {
        app.open(Launch.withConfig("config-narrow-hours"));
        app.startPlanning();
        app.chooseTransport(BICYCLE);
        app.confirmEquipment(NARROW_EQUIPMENT);
        app.chooseServiceArea(CITY_CENTER);

        app.enterWeeklyHours("20");
        app.expectEnteredHours("20");

        // 10 hours × 2 stops an hour, with every multiplier at 1 in this configuration.
        app.enterWeeklyHours("10");
        app.expect(Screen.CAPACITY_SUMMARY);
        app.expectEstimatedStops(20);
    }

    /** On its own the second file would reject 20 hours, so accepting them proves that the broken flow took it down too. */
    @Test
    void anUnsupportedFlowDiscardsTheWholeConfiguration(CourierApp app) {
        app.open(Launch.withFlowAndConfig("flow-unsupported-version", "config-narrow-hours"));
        app.startPlanning();
        app.chooseTransport(BICYCLE);
        app.confirmEquipment(BICYCLE_EQUIPMENT);
        app.chooseServiceArea(CITY_CENTER);
        app.enterWeeklyHours("20");

        app.expect(Screen.CAPACITY_SUMMARY);
        app.expectEstimatedStops(48);
    }

    @Test
    void aLongListScrollsUnderAPinnedContinue(CourierApp app) {
        app.open(Launch.withConfig("config-long-list"));
        app.startPlanning();
        app.chooseTransport(BICYCLE);

        app.expect(Screen.EQUIPMENT_READINESS);
        app.expectEveryOptionCanBeScrolledTo(LONGEST_EQUIPMENT);
        app.expectContinueUnavailable("no item is confirmed yet");

        app.confirmEquipment(LONGEST_EQUIPMENT);
        app.expect(Screen.SERVICE_AREA);
    }
}
