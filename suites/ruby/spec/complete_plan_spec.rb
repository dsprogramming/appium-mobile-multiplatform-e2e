RSpec.describe "Complete plan" do
  it "a courier completes a plan from welcome to the end" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::BICYCLE)
    app.confirm_equipment(Bundled::BICYCLE_EQUIPMENT)
    app.choose_service_area(Bundled::CITY_CENTER)
    app.enter_weekly_hours("20")

    # 20 hours × 2.4 stops an hour × 0.85 for a bicycle × 1.2 in the city center = 48.96, rounded down once.
    app.expect(:capacity_summary)
    app.expect_estimated_stops(48)

    app.finish_setup
    app.expect(:setup_complete)
    app.expect_estimated_stops(48)
    app.expect_no_way_back_to_the_plan
  end

  it "planning another week starts with no answers" do
    app.open
    app.start_planning
    app.choose_transport(Bundled::CAR)
    app.confirm_equipment(Bundled::CAR_EQUIPMENT)
    app.choose_service_area(Bundled::RESIDENTIAL)
    app.enter_weekly_hours("20")
    app.finish_setup

    app.plan_another_week
    app.start_planning

    app.expect(:transport_mode)
    app.expect_continue_unavailable("a new plan must not inherit the previous transport")
  end
end
