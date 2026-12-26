package io.routeready.e2e.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * How the app is opened.
 *
 * @param flow a file in {@code shared/fixtures} with the steps to use in place of the bundled ones, as the server would send them, or null
 * @param config a file in {@code shared/fixtures} with the limits, equipment and coefficients to use in place of the bundled ones, or null
 * @param largeText whether the courier has set the text of the device to an accessibility size
 */
public record Launch(String flow, String config, boolean largeText) {
    public static final Launch STANDARD = new Launch(null, null, false);
    public static final Launch WITH_LARGE_TEXT = new Launch(null, null, true);

    public static Launch withFlow(String fixture) {
        return new Launch(fixture, null, false);
    }

    public static Launch withConfig(String fixture) {
        return new Launch(null, fixture, false);
    }

    public static Launch withFlowAndConfig(String flow, String config) {
        return new Launch(flow, config, false);
    }

    String flowJson() {
        return fixture(flow);
    }

    String configJson() {
        return fixture(config);
    }

    private static String fixture(String name) {
        try {
            return Files.readString(Path.of("shared/fixtures", name + ".json"));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
