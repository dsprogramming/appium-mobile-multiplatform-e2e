package io.routeready.e2e.platform;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** An iOS simulator of this Mac. */
record IosDevice(String name, String version, String udid, boolean isBooted, String lastUsed) {
    /** For example "com.apple.CoreSimulator.SimRuntime.iOS-26-5". */
    private static final Pattern RUNTIME = Pattern.compile("\\.iOS-(\\d+)-(\\d+)");

    /** A running simulator is ready at once, and the last used one most likely already has the helper app of Appium. */
    private static final Comparator<IosDevice> BEST_LAST = Comparator.comparing(IosDevice::isBooted)
            .thenComparing(IosDevice::lastUsed)
            .thenComparing(device -> Double.parseDouble(device.version));

    /**
     * The simulator for this run: the one the settings name, or else an iPhone that is running, or else any iPhone.
     *
     * @param wanted a name or a UDID; empty for any iPhone
     * @param version an iOS version such as 26.5; empty for any version
     */
    static IosDevice choose(String wanted, String version) {
        List<IosDevice> all = available();
        return all.stream()
                .filter(device -> wanted.isEmpty()
                        ? device.name.startsWith("iPhone")
                        : device.name.equals(wanted) || device.udid.equals(wanted))
                .filter(device -> version.isEmpty() || device.version.equals(version))
                .max(BEST_LAST)
                .orElseThrow(() -> new IllegalStateException(missing(wanted, version, all)));
    }

    @Override
    public String toString() {
        return name + ", iOS " + version;
    }

    private static List<IosDevice> available() {
        String json = Command.run("xcrun", "simctl", "list", "devices", "available", "--json");
        List<IosDevice> devices = new ArrayList<>();
        JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("devices").asMap().forEach((runtime, list) -> {
            Matcher version = RUNTIME.matcher(runtime);
            if (!version.find()) return;
            for (JsonElement item : list.getAsJsonArray()) {
                JsonObject device = item.getAsJsonObject();
                devices.add(new IosDevice(
                        device.get("name").getAsString(),
                        version.group(1) + "." + version.group(2),
                        device.get("udid").getAsString(),
                        device.get("state").getAsString().equals("Booted"),
                        // A simulator that has never run has no such date.
                        device.has("lastUsedAt") ? device.get("lastUsedAt").getAsString() : ""));
            }
        });
        return devices;
    }

    private static String missing(String wanted, String version, List<IosDevice> all) {
        String what = (wanted.isEmpty() ? "iPhone simulator" : "simulator \"" + wanted + "\"") + (version.isEmpty() ? "" : " with iOS " + version);
        if (all.isEmpty()) {
            return "This Mac has no iOS simulator. Install one in Xcode > Settings > Components.";
        }
        return "This Mac has no " + what + ". Set ios.device and ios.version to one of these, or leave them empty: "
                + all.stream().map(IosDevice::toString).collect(Collectors.joining("; "));
    }
}
