# frozen_string_literal: true

require "fileutils"
require_relative "../lib/bundled"
require_relative "../lib/courier_app"
require_relative "../lib/platform"

# A failed scenario leaves the last screen and its element tree in +build/failures+.
def keep_last_screen(driver, name)
  folder = File.join(ROOT, "build", "failures")
  FileUtils.mkdir_p(folder)
  File.binwrite(File.join(folder, "#{name}.png"), driver.screenshot_as(:png))
  File.write(File.join(folder, "#{name}.xml"), driver.page_source)
end

RSpec.configure do |config|
  config.disable_monkey_patching!
  config.include(Module.new { attr_reader :app })

  # A scenario opens the app when it has said how, and the app is closed afterwards.
  config.around do |example|
    platform = Platform.current
    @app = CourierApp.new(platform)
    begin
      example.run
      if example.exception && @app.driver
        keep_last_screen(@app.driver, "ruby-#{platform.name}-#{example.description.tr(" ", "-")}")
      end
    ensure
      @app.close
    end
  end
end
