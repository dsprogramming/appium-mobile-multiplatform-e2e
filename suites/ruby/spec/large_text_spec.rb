RSpec.describe "Large text" do
  it "every step stays usable with large text" do
    app.open(large_text: true)
    app.expect_continue_within_reach
    app.start_planning

    app.expect(:transport_mode)
    app.expect_every_option_can_be_scrolled_to(Bundled::TRANSPORTS)
    app.choose_transport(Bundled::BICYCLE)

    app.expect(:equipment_readiness)
    app.expect_every_option_can_be_scrolled_to(Bundled::BICYCLE_EQUIPMENT)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)

    app.expect(:service_area)
    app.expect_every_option_can_be_scrolled_to(Bundled::AREAS)
    app.choose_service_area(Bundled::CITY_CENTER)

    app.expect(:weekly_hours)
    app.expect_continue_within_reach
    app.enter_weekly_hours("20")

    app.expect(:capacity_summary)
    app.expect_continue_within_reach
    app.finish_setup

    app.expect(:setup_complete)
    app.expect_continue_within_reach
  end
end
