package io.routeready.e2e.scenarios

import io.routeready.e2e.platform.AppSession
import io.routeready.e2e.screens.CourierApp
import io.routeready.e2e.screens.Screen
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.openqa.selenium.ScreenOrientation

/** What survives when a courier goes back, starts over or turns the device. */
@ExtendWith(AppSession::class)
class KeptAnswersTest {
    @Test
    fun `going back keeps an earlier answer`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(SCOOTER)
        app.expect(Screen.EQUIPMENT_READINESS)

        app.goBack()

        app.expect(Screen.TRANSPORT_MODE)
        app.expectContinueAvailable()
    }

    @Test
    fun `starting over keeps earlier answers for review`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(BICYCLE_EQUIPMENT)
        app.chooseServiceArea(CITY_CENTER)
        app.enterWeeklyHours("20")

        // Unlike planning another week, which discards the plan, starting over revisits it from the top.
        app.startOver()
        app.startPlanning()

        app.expect(Screen.TRANSPORT_MODE)
        app.expectContinueAvailable()
    }

    @Test
    fun `turning the device keeps the step and its answer`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(BICYCLE_EQUIPMENT)
        app.chooseServiceArea(CITY_CENTER)
        app.typeWeeklyHours("20")

        app.turnTheDevice(ScreenOrientation.LANDSCAPE)
        app.expectEnteredHours("20")
        app.turnTheDevice(ScreenOrientation.PORTRAIT)
        app.expectEnteredHours("20")

        app.continueToNextStep()
        app.expect(Screen.CAPACITY_SUMMARY)
        app.expectEstimatedStops(48)
    }
}
