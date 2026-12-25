"""What survives when a courier goes back, starts over or turns the device."""

from routeready.bundled import BICYCLE, BICYCLE_EQUIPMENT, CITY_CENTER, SCOOTER
from routeready.courier_app import CourierApp
from routeready.screen import Screen


def test_going_back_keeps_an_earlier_answer(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(SCOOTER)
    app.expect(Screen.EQUIPMENT_READINESS)

    app.go_back()

    app.expect(Screen.TRANSPORT_MODE)
    app.expect_continue_available()


def test_starting_over_keeps_earlier_answers_for_review(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)
    app.enter_weekly_hours("20")

    # Unlike planning another week, which discards the plan, starting over revisits it from the top.
    app.start_over()
    app.start_planning()

    app.expect(Screen.TRANSPORT_MODE)
    app.expect_continue_available()


def test_turning_the_device_keeps_the_step_and_its_answer(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)
    app.type_weekly_hours("20")

    app.turn_the_device("LANDSCAPE")
    app.expect_entered_hours("20")
    app.turn_the_device("PORTRAIT")
    app.expect_entered_hours("20")

    app.continue_to_next_step()
    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_estimated_stops(48)
