# What each step asks for before it lets the courier continue.
RSpec.describe "Step rules" do
  it "transport withholds continue until something is selected" do
    app.open
    app.start_planning

    app.expect(:transport_mode)
    app.expect_continue_unavailable("no transport is selected yet")

    app.tap_option(Bundled::BICYCLE)
    app.expect_continue_available
  end

  it "service area withholds continue until something is selected" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)

    app.expect(:service_area)
    app.expect_continue_unavailable("no area is selected yet")

    app.tap_option(Bundled::CITY_CENTER)
    app.expect_continue_available
  end

  it "equipment withholds continue until every item is confirmed" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)

    app.expect(:equipment_readiness)
    Bundled::BICYCLE_EQUIPMENT.times do |item|
      app.expect_continue_unavailable("#{item} of #{Bundled::BICYCLE_EQUIPMENT} items are confirmed")
      app.tap_option(item)
    end
    app.expect_continue_available
  end

  it "changing transport clears equipment readiness" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.expect(:equipment_readiness)
    Bundled::BICYCLE_EQUIPMENT.times do |item|
      app.tap_option(item)
    end
    app.expect_continue_available

    app.change_transport
    app.choose_transport(Bundled::CAR)

    app.expect(:equipment_readiness)
    app.expect_continue_unavailable("another transport needs its own equipment confirmed")
  end

  it "hours below the minimum keep the courier on the step" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)
    app.choose_service_area(Bundled::CITY_CENTER)

    app.enter_weekly_hours("2")
    app.expect_entered_hours("2")

    # An accepted value proves that the step refused the first one and not every one.
    app.enter_weekly_hours("20")
    app.expect(:capacity_summary)
  end

  it "hours above the maximum are rejected and fractions accepted" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)
    app.choose_service_area(Bundled::CITY_CENTER)

    app.enter_weekly_hours("61")
    app.expect_entered_hours("61")

    # 12.5 hours × 2.4 × 0.85 × 1.2 = 30.6, rounded down once.
    app.enter_weekly_hours("12.5")
    app.expect(:capacity_summary)
    app.expect_estimated_stops(30)
  end
end
