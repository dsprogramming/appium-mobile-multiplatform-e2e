package io.routeready.e2e.platform;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An Android device for this run.
 *
 * @param name the name of the emulator, or the serial number of a phone
 * @param serial empty while the emulator is not running, and then Appium starts it by its name
 */
record AndroidDevice(String name, String serial) {
    /** The device the settings name, or else an emulator that is running, or else any emulator. A phone is used only when it is named. */
    static AndroidDevice choose(String wanted) {
        Map<String, String> connected = connected();
        if (!wanted.isEmpty()) {
            for (var device : connected.entrySet()) {
                if (wanted.equals(device.getKey()) || wanted.equals(device.getValue())) {
                    return new AndroidDevice(device.getValue(), device.getKey());
                }
            }
        }
        List<String> emulators = Command.lines(tool("emulator/emulator"), "-list-avds");
        if (!wanted.isEmpty()) {
            if (emulators.contains(wanted)) return new AndroidDevice(wanted, "");
            throw new IllegalStateException("There is no \"" + wanted + "\" device. Set android.device to one of these, or leave it empty: "
                    + "emulators " + emulators + ", connected " + connected.keySet());
        }
        for (var device : connected.entrySet()) {
            if (isEmulator(device.getKey())) return new AndroidDevice(device.getValue(), device.getKey());
        }
        if (emulators.isEmpty()) {
            throw new IllegalStateException("This computer has no Android emulator. Create one in Android Studio > Device Manager.");
        }
        return new AndroidDevice(emulators.getFirst(), "");
    }

    @Override
    public String toString() {
        return name;
    }

    /** Sets the text size of the whole device and returns the earlier value, which has to be put back. */
    static String setFontScale(String serial, String scale) {
        String adb = tool("platform-tools/adb");
        String earlier = Command.run(adb, "-s", serial, "shell", "settings", "get", "system", "font_scale").strip();
        Command.run(adb, "-s", serial, "shell", "settings", "put", "system", "font_scale", scale);
        // A device on which nobody has changed the size has no value yet.
        return earlier.equals("null") ? "1.0" : earlier;
    }

    /** The devices that are ready, by serial number, with the name of each emulator. */
    private static Map<String, String> connected() {
        Map<String, String> devices = new LinkedHashMap<>();
        for (String line : Command.lines(tool("platform-tools/adb"), "devices")) {
            String[] columns = line.split("\t");
            if (columns.length != 2 || !columns[1].equals("device")) continue;
            String serial = columns[0];
            String name = isEmulator(serial)
                    ? Command.run(tool("platform-tools/adb"), "-s", serial, "shell", "getprop", "ro.boot.qemu.avd_name").strip()
                    : serial;
            devices.put(serial, name);
        }
        return devices;
    }

    private static boolean isEmulator(String serial) {
        return serial.startsWith("emulator-");
    }

    private static String tool(String path) {
        String sdk = System.getenv("ANDROID_HOME");
        if (sdk == null) throw new IllegalStateException("Set ANDROID_HOME to the Android SDK, or start the suite with ./run.sh");
        return Path.of(sdk, path).toString();
    }
}
