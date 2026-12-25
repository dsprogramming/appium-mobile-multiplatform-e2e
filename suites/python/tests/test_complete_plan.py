from routeready.bundled import BICYCLE, BICYCLE_EQUIPMENT, CAR, CAR_EQUIPMENT, CITY_CENTER, RESIDENTIAL
from routeready.courier_app import CourierApp
from routeready.screen import Screen


def test_a_courier_completes_a_plan_from_welcome_to_the_end(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)
    app.enter_weekly_hours("20")

    # 20 hours × 2.4 stops an hour × 0.85 for a bicycle × 1.2 in the city center = 48.96, rounded down once.
    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_estimated_stops(48)

    app.finish_setup()
    app.expect(Screen.SETUP_COMPLETE)
    app.expect_estimated_stops(48)
    app.expect_no_way_back_to_the_plan()


def test_planning_another_week_starts_with_no_answers(app: CourierApp):
    app.open()
    app.start_planning()
    app.choose_transport(CAR)
    app.confirm_equipment(CAR_EQUIPMENT)
    app.choose_service_area(RESIDENTIAL)
    app.enter_weekly_hours("20")
    app.finish_setup()

    app.plan_another_week()
    app.start_planning()

    app.expect(Screen.TRANSPORT_MODE)
    app.expect_continue_unavailable("a new plan must not inherit the previous transport")
