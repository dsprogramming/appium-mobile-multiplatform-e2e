# What survives when a courier goes back, starts over or turns the device.
RSpec.describe "Kept answers" do
  it "going back keeps an earlier answer" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::SCOOTER)
    app.expect(:equipment_readiness)

    app.go_back

    app.expect(:transport_mode)
    app.expect_continue_available
  end

  it "starting over keeps earlier answers for review" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)
    app.choose_service_area(Bundled::CITY_CENTER)
    app.enter_weekly_hours("20")

    # Unlike planning another week, which discards the plan, starting over revisits it from the top.
    app.start_over
    app.start_planning

    app.expect(:transport_mode)
    app.expect_continue_available
  end

  it "turning the device keeps the step and its answer" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)
    app.choose_service_area(Bundled::CITY_CENTER)
    app.type_weekly_hours("20")

    app.turn_the_device(:landscape)
    app.expect_entered_hours("20")
    app.turn_the_device(:portrait)
    app.expect_entered_hours("20")

    app.continue_to_next_step
    app.expect(:capacity_summary)
    app.expect_estimated_stops(48)
  end
end
