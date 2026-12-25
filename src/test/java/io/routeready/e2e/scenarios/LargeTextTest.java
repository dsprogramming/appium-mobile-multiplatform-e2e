package io.routeready.e2e.scenarios;

import static io.routeready.e2e.scenarios.Bundled.*;

import io.routeready.e2e.platform.AppSession;
import io.routeready.e2e.platform.Launch;
import io.routeready.e2e.screens.CourierApp;
import io.routeready.e2e.screens.Screen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(AppSession.class)
class LargeTextTest {
    @Test
    void everyStepStaysUsableWithLargeText(CourierApp app) {
        app.open(Launch.WITH_LARGE_TEXT);
        app.expectContinueWithinReach();
        app.startPlanning();

        app.expect(Screen.TRANSPORT_MODE);
        app.expectEveryOptionCanBeScrolledTo(TRANSPORTS);
        app.chooseTransport(BICYCLE);

        app.expect(Screen.EQUIPMENT_READINESS);
        app.expectEveryOptionCanBeScrolledTo(BICYCLE_EQUIPMENT);
        app.confirmEquipment(BICYCLE_EQUIPMENT);

        app.expect(Screen.SERVICE_AREA);
        app.expectEveryOptionCanBeScrolledTo(AREAS);
        app.chooseServiceArea(CITY_CENTER);

        app.expect(Screen.WEEKLY_HOURS);
        app.expectContinueWithinReach();
        app.enterWeeklyHours("20");

        app.expect(Screen.CAPACITY_SUMMARY);
        app.expectContinueWithinReach();
        app.finishSetup();

        app.expect(Screen.SETUP_COMPLETE);
        app.expectContinueWithinReach();
    }
}
