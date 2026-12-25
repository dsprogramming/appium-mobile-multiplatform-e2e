package io.routeready.e2e.scenarios

import io.routeready.e2e.platform.AppSession
import io.routeready.e2e.platform.Launch
import io.routeready.e2e.screens.CourierApp
import io.routeready.e2e.screens.Screen
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

private const val NARROW_EQUIPMENT = 1
private const val LONGEST_EQUIPMENT = 5

/** What a configuration from the server may change. Each one is a file in `shared/fixtures`. */
@ExtendWith(AppSession::class)
class ConfigurationTest {
    @Test
    fun `a configuration can reorder the middle steps`(app: CourierApp) {
        app.open(Launch(flow = "flow-area-first"))
        app.startPlanning()

        app.chooseServiceArea(CITY_CENTER)
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(BICYCLE_EQUIPMENT)
        app.enterWeeklyHours("20")

        app.expect(Screen.CAPACITY_SUMMARY)
        app.expectEstimatedStops(48)
    }

    @Test
    fun `configured limits apply to weekly hours`(app: CourierApp) {
        app.open(Launch(config = "config-narrow-hours"))
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(NARROW_EQUIPMENT)
        app.chooseServiceArea(CITY_CENTER)

        app.enterWeeklyHours("20")
        app.expectEnteredHours("20")

        // 10 hours × 2 stops an hour, with every multiplier at 1 in this configuration.
        app.enterWeeklyHours("10")
        app.expect(Screen.CAPACITY_SUMMARY)
        app.expectEstimatedStops(20)
    }

    /** On its own the second file would reject 20 hours, so accepting them proves that the broken flow took it down too. */
    @Test
    fun `an unsupported flow discards the whole configuration`(app: CourierApp) {
        app.open(Launch(flow = "flow-unsupported-version", config = "config-narrow-hours"))
        app.startPlanning()
        app.chooseTransport(BICYCLE)
        app.confirmEquipment(BICYCLE_EQUIPMENT)
        app.chooseServiceArea(CITY_CENTER)
        app.enterWeeklyHours("20")

        app.expect(Screen.CAPACITY_SUMMARY)
        app.expectEstimatedStops(48)
    }

    @Test
    fun `a long list scrolls under a pinned continue`(app: CourierApp) {
        app.open(Launch(config = "config-long-list"))
        app.startPlanning()
        app.chooseTransport(BICYCLE)

        app.expect(Screen.EQUIPMENT_READINESS)
        app.expectEveryOptionCanBeScrolledTo(LONGEST_EQUIPMENT)
        app.expectContinueUnavailable("no item is confirmed yet")

        app.confirmEquipment(LONGEST_EQUIPMENT)
        app.expect(Screen.SERVICE_AREA)
    }
}
