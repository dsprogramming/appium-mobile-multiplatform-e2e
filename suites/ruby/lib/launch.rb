# frozen_string_literal: true

ROOT = File.expand_path("../../..", __dir__)

# How the app is opened.
#
# +flow+ and +config+ name files in +shared/fixtures+, which replace the bundled configuration as if the server had sent them.
# +large_text+ tells whether the courier has set the text of the device to an accessibility size.
Launch = Data.define(:flow, :config, :large_text) do
  def initialize(flow: nil, config: nil, large_text: false) = super

  def flow_json = fixture(flow)

  def config_json = fixture(config)

  private

  def fixture(name) = name && File.read(File.join(ROOT, "shared", "fixtures", "#{name}.json"), encoding: "UTF-8")
end
