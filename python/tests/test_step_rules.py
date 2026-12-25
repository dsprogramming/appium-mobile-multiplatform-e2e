"""What each step asks for before it lets the courier continue."""

from routeready.bundled import BICYCLE, BICYCLE_EQUIPMENT, CAR, CITY_CENTER
from routeready.courier_app import CourierApp
from routeready.screen import Screen


def test_transport_withholds_continue_until_something_is_selected(app: CourierApp):
    app.open()
    app.start_planning()

    app.expect(Screen.TRANSPORT_MODE)
    app.expect_continue_unavailable("no transport is selected yet")

    app.tap_option(BICYCLE)
    app.expect_continue_available()


def test_service_area_withholds_continue_until_something_is_selected(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)

    app.expect(Screen.SERVICE_AREA)
    app.expect_continue_unavailable("no area is selected yet")

    app.tap_option(CITY_CENTER)
    app.expect_continue_available()


def test_equipment_withholds_continue_until_every_item_is_confirmed(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)

    app.expect(Screen.EQUIPMENT_READINESS)
    for item in range(BICYCLE_EQUIPMENT):
        app.expect_continue_unavailable(f"{item} of {BICYCLE_EQUIPMENT} items are confirmed")
        app.tap_option(item)
    app.expect_continue_available()


def test_changing_transport_clears_equipment_readiness(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.expect(Screen.EQUIPMENT_READINESS)
    for item in range(BICYCLE_EQUIPMENT):
        app.tap_option(item)
    app.expect_continue_available()

    app.change_transport()
    app.choose_transport(CAR)

    app.expect(Screen.EQUIPMENT_READINESS)
    app.expect_continue_unavailable("another transport needs its own equipment confirmed")


def test_hours_below_the_minimum_keep_the_courier_on_the_step(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)

    app.enter_weekly_hours("2")
    app.expect_entered_hours("2")

    # An accepted value proves that the step refused the first one and not every one.
    app.enter_weekly_hours("20")
    app.expect(Screen.CAPACITY_SUMMARY)


def test_hours_above_the_maximum_are_rejected_and_fractions_accepted(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)

    app.enter_weekly_hours("61")
    app.expect_entered_hours("61")

    # 12.5 hours × 2.4 × 0.85 × 1.2 = 30.6, rounded down once.
    app.enter_weekly_hours("12.5")
    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_estimated_stops(30)
