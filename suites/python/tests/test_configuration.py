"""What a configuration from the server may change. Each one is a file in `shared/fixtures`."""

from routeready.bundled import BICYCLE, BICYCLE_EQUIPMENT, CITY_CENTER
from routeready.courier_app import CourierApp
from routeready.launch import Launch
from routeready.screen import Screen

NARROW_EQUIPMENT = 1
LONGEST_EQUIPMENT = 5


def test_a_configuration_can_reorder_the_middle_steps(app: CourierApp):
    app.open(Launch(flow="flow-area-first"))
    app.start_planning()

    app.choose_service_area(CITY_CENTER)
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.enter_weekly_hours("20")

    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_estimated_stops(48)


def test_configured_limits_apply_to_weekly_hours(app: CourierApp):
    app.open(Launch(config="config-narrow-hours"))
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(NARROW_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)

    app.enter_weekly_hours("20")
    app.expect_entered_hours("20")

    # 10 hours × 2 stops an hour, with every multiplier at 1 in this configuration.
    app.enter_weekly_hours("10")
    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_estimated_stops(20)


def test_an_unsupported_flow_discards_the_whole_configuration(app: CourierApp):
    """On its own the second file would reject 20 hours, so accepting them proves that the broken flow took it down too."""
    app.open(Launch(flow="flow-unsupported-version", config="config-narrow-hours"))
    app.start_planning()
    app.choose_transport(BICYCLE)
    app.confirm_equipment(BICYCLE_EQUIPMENT)
    app.choose_service_area(CITY_CENTER)
    app.enter_weekly_hours("20")

    app.expect(Screen.CAPACITY_SUMMARY)
    app.expect_estimated_stops(48)


def test_a_long_list_scrolls_under_a_pinned_continue(app: CourierApp):
    app.open(Launch(config="config-long-list"))
    app.start_planning()
    app.choose_transport(BICYCLE)

    app.expect(Screen.EQUIPMENT_READINESS)
    app.expect_every_option_can_be_scrolled_to(LONGEST_EQUIPMENT)
    app.expect_continue_unavailable("no item is confirmed yet")

    app.confirm_equipment(LONGEST_EQUIPMENT)
    app.expect(Screen.SERVICE_AREA)
