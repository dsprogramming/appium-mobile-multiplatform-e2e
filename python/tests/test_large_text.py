from routeready.bundled import AREAS, BICYCLE, BICYCLE_EQUIPMENT, CITY_CENTER, TRANSPORTS
from routeready.courier_app import CourierApp
from routeready.launch import Launch
from routeready.screen import Screen


def test_every_step_stays_usable_with_large_text(app: CourierApp):
    app.open(Launch(large_text=True))
    app.expect_continue_within_reach()
    app.start_planning()

    app.expect(Screen.TRANSPORT_MODE)
    app.expect_every_option_can_be_scrolled_to(TRANSPORTS)
    app.choose_transport(BICYCLE)

    app.expect(Screen.EQUIPMENT_READINESS)
    app.expect_every_option_can_be_scrolled_to(BICYCLE_EQUIPMENT)
    app.confirm_equipment(BICYCLE_EQUIPMENT)

    app.expect(Screen.SERVICE_AREA)
    app.expect_every_option_can_be_scrolled_to(AREAS)
    app.choose_service_area(CITY_CENTER)

    app.expect(Screen.WEEKLY_HOURS)
    app.expect_continue_within_reach()
    app.enter_weekly_hours("20")

    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_continue_within_reach()
    app.finish_setup()

    app.expect(Screen.SETUP_COMPLETE)
    app.expect_continue_within_reach()
