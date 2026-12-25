package io.routeready.e2e.scenarios;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.routeready.e2e.platform.AppSession;
import io.routeready.e2e.screens.CourierApp;
import io.routeready.e2e.screens.Screen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(AppSession.class)
class CompletePlanTest {
    private static final int BICYCLE = 0;
    private static final int BICYCLE_EQUIPMENT = 4;
    private static final int CITY_CENTER = 0;

    @Test
    void aCourierCompletesAPlanFromWelcomeToTheEnd(CourierApp app) {
        app.startPlanning();
        app.chooseTransport(BICYCLE);
        app.confirmEquipment(BICYCLE_EQUIPMENT);
        app.chooseServiceArea(CITY_CENTER);
        app.enterWeeklyHours("20");

        // 20 hours × 2.4 stops an hour × 0.85 for a bicycle × 1.2 in the city center = 48.96, rounded down once.
        app.expect(Screen.CAPACITY_SUMMARY);
        assertEquals(48, app.estimatedStops());

        app.finishSetup();
        app.expect(Screen.SETUP_COMPLETE);
        assertEquals(48, app.estimatedStops());
    }
}
