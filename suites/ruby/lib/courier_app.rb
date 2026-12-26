# frozen_string_literal: true

require_relative "launch"

# What a courier can do in the app and see on the screen.
#
# Every element is found by an identifier that all platforms share, so this class is the same for each of them.
class CourierApp
  # The screens of the app, each with the identifier its title carries on every platform.
  SCREENS = {
    welcome: "onboarding.screen.welcome",
    transport_mode: "onboarding.screen.transportMode",
    equipment_readiness: "onboarding.screen.equipmentReadiness",
    service_area: "onboarding.screen.serviceArea",
    weekly_hours: "onboarding.screen.weeklyHours",
    capacity_summary: "onboarding.screen.capacitySummary",
    setup_complete: "onboarding.screen.setupComplete"
  }.freeze

  PATIENCE = 60
  REACTION = 3
  MOST_SWIPES = 12
  MOST_TRIES = 3

  # An expectation of a scenario that the app has not met.
  class Unmet < StandardError; end

  attr_reader :driver

  def initialize(platform)
    @platform = platform
  end

  # What a courier does.

  def open(**launch)
    @driver = @platform.open(Launch.new(**launch))
    expect(:welcome)
  end

  def close
    @platform.close(driver) if driver
  end

  def start_planning
    expect(:welcome)
    tap_primary_action
  end

  def choose_transport(index)
    expect(:transport_mode)
    tap_option(index)
    tap_primary_action
  end

  def confirm_equipment(items)
    expect(:equipment_readiness)
    items.times { |index| tap_option(index) }
    tap_primary_action
  end

  def change_transport
    expect(:equipment_readiness)
    driver.find_element(secondary_action).click
  end

  def choose_service_area(index)
    expect(:service_area)
    tap_option(index)
    tap_primary_action
  end

  # Replaces what the field already holds, and continues.
  def enter_weekly_hours(hours)
    type_weekly_hours(hours)
    tap_primary_action
  end

  def type_weekly_hours(hours)
    expect(:weekly_hours)
    1.upto(MOST_TRIES) do |attempt|
      field = driver.find_element(@platform.text_field)
      field.click
      field.clear
      field.send_keys(hours)
      return @platform.finish_typing(driver) if happens?(REACTION) { entered_hours == hours }

      # Text typed right after the field was cleared was seen to join the old one, so it is typed again, and the run says so.
      warn "Attempt #{attempt} to type #{hours} left #{entered_hours} in the field"
    end
    raise Unmet, "The field does not take #{hours}"
  end

  def continue_to_next_step = tap_primary_action

  def finish_setup
    expect(:capacity_summary)
    tap_primary_action
  end

  def start_over
    expect(:capacity_summary)
    driver.find_element(secondary_action).click
  end

  def plan_another_week
    expect(:setup_complete)
    tap_primary_action
  end

  # The Back button of the navigation bar on iOS, the system Back on Android, and Back of the browser on the web.
  def go_back = driver.back

  # An iPhone keeps the app upright, while an Android phone and a browser rearrange the screen.
  def turn_the_device(orientation) = @platform.turn(driver, orientation)

  # Selects or confirms one option without leaving the step.
  def tap_option(index)
    scroll_to_option(index)
    1.upto(MOST_TRIES) do |tap|
      driver.find_element(option(index)).click
      return if happens?(REACTION) { @platform.chosen?(driver.find_element(option(index))) }

      # A tap right after a screen opened was seen to get lost, so it is repeated, and the run says so.
      warn "Tap #{tap} on option #{index} of #{@previous} chose nothing"
    end
    raise Unmet, "Option #{index} of #{@previous} cannot be chosen"
  end

  # What a courier should see.

  # Waits until this screen is the only one, because two screens share identifiers while one replaces the other.
  #
  # A screen that is already open is not looked for again: its title may have been scrolled away.
  def expect(screen)
    return if screen == @previous

    wait_until("the #{screen} screen is open") { visible?(title(screen)) }
    wait_until("the #{@previous} screen is gone") { !visible?(title(@previous)) } if @previous
    @previous = screen
  end

  def expect_continue_available
    wait_until("Continue is available on #{@previous}") { can_continue? }
  end

  def expect_continue_unavailable(reason)
    check(!can_continue?, "Continue should not be available: #{reason}")
  end

  # The summary and the completion screen both show an estimate, for example "48 stops", so it is read only when one is left.
  def expect_estimated_stops(stops)
    wait_until("there is one estimate") { driver.find_elements(estimate).size == 1 }
    shown = driver.find_element(estimate).text
    check(shown.to_i == stops, "The estimate on #{@previous} is #{shown} and not #{stops}")
  end

  def expect_entered_hours(hours)
    expect(:weekly_hours)
    wait_until("the field holds #{hours}") { entered_hours == hours }
  end

  # Goes through the whole list and back, so neither end can be out of reach, with Continue staying where it is.
  def expect_every_option_can_be_scrolled_to(options)
    [*0...options, 0].each do |index|
      scroll_to_option(index)
      expect_continue_within_reach
    end
  end

  def expect_continue_within_reach
    check(visible?(primary_action), "Continue is out of reach on #{@previous}")
  end

  # Going back from the finished plan leaves it finished on iOS and the web and leaves the app on Android, and never reopens the flow.
  def expect_no_way_back_to_the_plan
    go_back
    reopened = happens?(REACTION) { visible?(title(:capacity_summary)) }
    check(!reopened, "Back reopened the plan after it was finished")
  end

  private

  def primary_action = @platform.by_identifier("onboarding.primaryAction")

  def secondary_action = @platform.by_identifier("onboarding.secondaryAction")

  def estimate = @platform.by_identifier("onboarding.capacityEstimate")

  def title(screen) = @platform.by_identifier(SCREENS.fetch(screen))

  def option(index) = @platform.by_identifier("onboarding.option.#{index}")

  def entered_hours = @platform.entered_text(driver.find_element(@platform.text_field))

  def can_continue? = driver.find_element(primary_action).enabled?

  def visible?(locator) = driver.find_elements(locator).any?(&:displayed?)

  def tap_primary_action
    expect_continue_available
    driver.find_element(primary_action).click
  end

  # Swipes towards the option until its middle is above the action, which stays at the bottom while the list scrolls.
  def scroll_to_option(index)
    (0..MOST_SWIPES).each do
      return if within_reach?(option(index))

      above = index.zero? || within_reach?(option(index + 1))
      above ? swipe(0.4, 0.6) : swipe(0.6, 0.4)
    end
    raise Unmet, "Option #{index} of #{@previous} cannot be scrolled into view"
  end

  def within_reach?(option)
    bottom = driver.find_element(primary_action).rect.y
    driver.find_elements(option).select(&:displayed?).map(&:rect).any? { |frame| frame.y + frame.height / 2 < bottom }
  end

  # Drags one finger between two heights, given as shares of the window, and holds it at the end so the list does not glide on.
  def swipe(from, to)
    window = driver.window_size
    x = window.width / 2
    finger = Selenium::WebDriver::Interactions.pointer(:touch, name: "finger")
    finger.create_pointer_move(duration: 0, x: x, y: (window.height * from).to_i)
    finger.create_pointer_down(:left)
    finger.create_pointer_move(duration: 0.4, x: x, y: (window.height * to).to_i)
    finger.create_pause(0.2)
    finger.create_pointer_up(:left)
    driver.perform_actions([finger])
  end

  def check(met, message)
    raise Unmet, message unless met
  end

  def wait_until(what, &)
    check(happens?(PATIENCE, &), "Waited #{PATIENCE} s until #{what}")
  end

  def happens?(timeout)
    deadline = now + timeout
    loop do
      begin
        return true if yield
      rescue Selenium::WebDriver::Error::StaleElementReferenceError
        # The screen was redrawn between finding an element and asking about it.
      end
      return false if now > deadline

      sleep 0.2
    end
  end

  def now = Process.clock_gettime(Process::CLOCK_MONOTONIC)
end
