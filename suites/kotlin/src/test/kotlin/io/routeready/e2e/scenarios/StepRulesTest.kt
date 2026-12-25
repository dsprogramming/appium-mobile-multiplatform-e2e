package io.routeready.e2e.scenarios

import io.routeready.e2e.platform.AppSession
import io.routeready.e2e.screens.CourierApp
import io.routeready.e2e.screens.Screen
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

/** What each step asks for before it lets the courier continue. */
@ExtendWith(AppSession::class)
class StepRulesTest {
    @Test
    fun `transport withholds continue until something is selected`(app: CourierApp) {
        app.open()
        app.startPlanning()

        app.expect(Screen.TRANSPORT_MODE)
        app.expectContinueUnavailable("no transport is selected yet")

        app.tapOption(BICYCLE)
        app.expectContinueAvailable()
    }

    @Test
    fun `service area withholds continue until something is selected`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(BICYCLE_EQUIPMENT)

        app.expect(Screen.SERVICE_AREA)
        app.expectContinueUnavailable("no area is selected yet")

        app.tapOption(CITY_CENTER)
        app.expectContinueAvailable()
    }

    @Test
    fun `equipment withholds continue until every item is confirmed`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(BICYCLE)

        app.expect(Screen.EQUIPMENT_READINESS)
        for (item in 0 until BICYCLE_EQUIPMENT) {
            app.expectContinueUnavailable("$item of $BICYCLE_EQUIPMENT items are confirmed")
            app.tapOption(item)
        }
        app.expectContinueAvailable()
    }

    @Test
    fun `changing transport clears equipment readiness`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.expect(Screen.EQUIPMENT_READINESS)
        for (item in 0 until BICYCLE_EQUIPMENT) {
            app.tapOption(item)
        }
        app.expectContinueAvailable()

        app.changeTransport()
        app.chooseTransport(CAR)

        app.expect(Screen.EQUIPMENT_READINESS)
        app.expectContinueUnavailable("another transport needs its own equipment confirmed")
    }

    @Test
    fun `hours below the minimum keep the courier on the step`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(BICYCLE_EQUIPMENT)
        app.chooseServiceArea(CITY_CENTER)

        app.enterWeeklyHours("2")
        app.expectEnteredHours("2")

        // An accepted value proves that the step refused the first one and not every one.
        app.enterWeeklyHours("20")
        app.expect(Screen.CAPACITY_SUMMARY)
    }

    @Test
    fun `hours above the maximum are rejected and fractions accepted`(app: CourierApp) {
        app.open()
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(BICYCLE_EQUIPMENT)
        app.chooseServiceArea(CITY_CENTER)

        app.enterWeeklyHours("61")
        app.expectEnteredHours("61")

        // 12.5 hours × 2.4 × 0.85 × 1.2 = 30.6, rounded down once.
        app.enterWeeklyHours("12.5")
        app.expect(Screen.CAPACITY_SUMMARY)
        app.expectEstimatedStops(30)
    }
}
