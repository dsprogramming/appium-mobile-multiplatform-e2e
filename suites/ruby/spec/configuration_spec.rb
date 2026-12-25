# What a configuration from the server may change.
# Each one is a file in `shared/fixtures`.
RSpec.describe "Configuration" do
  narrow_equipment = 1
  longest_equipment = 5

  it "a configuration can reorder the middle steps" do
    app.open(flow: "flow-area-first")
    app.start_planning

    app.choose_service_area(Bundled::CITY_CENTER)
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)
    app.enter_weekly_hours("20")

    app.expect(:capacity_summary)
    app.expect_estimated_stops(48)
  end

  it "configured limits apply to weekly hours" do
    app.open(config: "config-narrow-hours")
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(narrow_equipment)
    app.choose_service_area(Bundled::CITY_CENTER)

    app.enter_weekly_hours("20")
    app.expect_entered_hours("20")

    # 10 hours × 2 stops an hour, with every multiplier at 1 in this configuration.
    app.enter_weekly_hours("10")
    app.expect(:capacity_summary)
    app.expect_estimated_stops(20)
  end

  # On its own the second file would reject 20 hours, so accepting them proves that the broken flow took it down too.
  it "an unsupported flow discards the whole configuration" do
    app.open(flow: "flow-unsupported-version", config: "config-narrow-hours")
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)
    app.choose_service_area(Bundled::CITY_CENTER)
    app.enter_weekly_hours("20")

    app.expect(:capacity_summary)
    app.expect_estimated_stops(48)
  end

  it "a long list scrolls under a pinned continue" do
    app.open(config: "config-long-list")
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)

    app.expect(:equipment_readiness)
    app.expect_every_option_can_be_scrolled_to(longest_equipment)
    app.expect_continue_unavailable("no item is confirmed yet")

    app.confirm_equipment(longest_equipment)
    app.expect(:service_area)
  end
end
