package io.routeready.e2e.scenarios;

import static io.routeready.e2e.scenarios.Bundled.*;

import io.routeready.e2e.platform.AppSession;
import io.routeready.e2e.screens.CourierApp;
import io.routeready.e2e.screens.Screen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(AppSession.class)
class CompletePlanTest {
    @Test
    void aCourierCompletesAPlanFromWelcomeToTheEnd(CourierApp app) {
        app.open();
        app.startPlanning();
        app.chooseTransport(BICYCLE);
        app.confirmEquipment(BICYCLE_EQUIPMENT);
        app.chooseServiceArea(CITY_CENTER);
        app.enterWeeklyHours("20");

        // 20 hours × 2.4 stops an hour × 0.85 for a bicycle × 1.2 in the city center = 48.96, rounded down once.
        app.expect(Screen.CAPACITY_SUMMARY);
        app.expectEstimatedStops(48);

        app.finishSetup();
        app.expect(Screen.SETUP_COMPLETE);
        app.expectEstimatedStops(48);
        app.expectNoWayBackToThePlan();
    }

    @Test
    void planningAnotherWeekStartsWithNoAnswers(CourierApp app) {
        app.open();
        app.startPlanning();
        app.chooseTransport(CAR);
        app.confirmEquipment(CAR_EQUIPMENT);
        app.chooseServiceArea(RESIDENTIAL);
        app.enterWeeklyHours("20");
        app.finishSetup();

        app.planAnotherWeek();
        app.startPlanning();

        app.expect(Screen.TRANSPORT_MODE);
        app.expectContinueUnavailable("a new plan must not inherit the previous transport");
    }
}
