# frozen_string_literal: true

require "appium_lib_core"
require "json"
require_relative "launch"

# Everything that differs between the two platforms; screens and scenarios know nothing about it.
module Platform
  # The first session on a simulator builds WebDriverAgent, which takes minutes.
  LONGEST_REQUEST = 600

  # The platform of this run, which +scripts/run.sh+ passes in the environment.
  def self.current = ENV["E2E_PLATFORM"] == "android" ? Android.new : Ios.new

  # What both platforms do in the same way.
  class Base
    # Installs the app on the device and opens it with no earlier answers.
    def open(launch)
      file = File.join(ROOT, "build", "session-#{name}.json")
      raise "No #{file}: start the suite with ./e2e" unless File.exist?(file)

      session = JSON.parse(File.read(file))
      client = Selenium::WebDriver::Remote::Http::Default.new(open_timeout: 60, read_timeout: LONGEST_REQUEST)
      Appium::Core.for(capabilities: session["capabilities"].merge(launch_capabilities(launch)))
                  .start_driver(server_url: session["url"], http_client_ops: { http_client: client })
    end

    # Leaves the device as it was before +open+.
    def close(driver) = driver.quit

    def turn(driver, orientation)
      driver.rotation = orientation
    end
  end

  # Drives the app through XCUITest.
  class Ios < Base
    def name = "ios"

    # The only text field of the app has no identifier on either platform, so its type finds it.
    def text_field = { class: "XCUIElementTypeTextField" }

    def chosen?(option) = option.selected?

    # An iPhone keeps the app upright and reports that as an error, while an iPad turns it.
    def turn(driver, orientation)
      super
    rescue Selenium::WebDriver::Error::WebDriverError => e
      raise unless e.message.include?("Unable To Rotate Device")
    end

    # The action stays above the keyboard, so there is nothing to hide.
    def finish_typing(_driver) = nil

    private

    # A debug build reads the configuration and the animation switch from its environment.
    def launch_capabilities(launch)
      environment = {
        ROUTEREADY_ANIMATIONS: "off",
        ROUTEREADY_RESOURCE_FLOW: launch.flow_json,
        ROUTEREADY_RESOURCE_CONFIG: launch.config_json
      }.compact
      text_size = %w[-UIPreferredContentSizeCategoryName UICTContentSizeCategoryAccessibilityXL]
      { "appium:processArguments" => { args: launch.large_text ? text_size : [], env: environment } }
    end
  end

  # Drives the app through UiAutomator2.
  class Android < Base
    def name = "android"

    def text_field = { class: "android.widget.EditText" }

    def open(launch)
      driver = super
      # The size belongs to the device and not to the app, so it is put back in close.
      if launch.large_text
        @earlier_font_scale = settings(driver, "get", "system", "font_scale")
        settings(driver, "put", "system", "font_scale", "2.0")
      end
      driver
    end

    def close(driver)
      # A device on which nobody has changed the size has no value yet.
      settings(driver, "put", "system", "font_scale", @earlier_font_scale.sub("null", "1.0")) if @earlier_font_scale
      super
    end

    # One of several is a radio button, which is selected; one of many is a checkbox, which is checked.
    def chosen?(option) = %w[selected checked].any? { |state| option.attribute(state).to_s == "true" }

    def finish_typing(driver) = driver.hide_keyboard

    private

    def settings(driver, *arguments)
      driver.execute_script("mobile: shell", { command: "settings", args: arguments }).strip
    end

    # A debug build reads the configuration from the extras of its intent, in Base64.
    def launch_capabilities(launch)
      extras = { "routeready.flow" => launch.flow_json, "routeready.config" => launch.config_json }.compact
      { "appium:optionalIntentArguments" => extras.map { |name, text| "--es #{name} #{[text].pack("m0")}" }.join(" ") }
    end
  end
end
