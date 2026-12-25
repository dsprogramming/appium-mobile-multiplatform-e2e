package io.routeready.e2e.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Settings from {@code config/e2e.properties}.
 *
 * <p>A line in {@code config/local.properties}, which stays out of Git, wins over that file, and an environment variable wins over both.
 */
final class Config {
    private static final Properties FILES = new Properties();

    static {
        load(Path.of("config/e2e.properties"));
        Path local = Path.of("config/local.properties");
        if (Files.exists(local)) load(local);
    }

    private Config() {}

    static String get(String key) {
        String value = optional(key);
        if (value.isEmpty()) {
            throw new IllegalStateException("Set " + key + " in config/e2e.properties, or " + variable(key) + " in the environment");
        }
        return value;
    }

    /** The value, or an empty string when nobody set it. */
    static String optional(String key) {
        return System.getenv().getOrDefault(variable(key), FILES.getProperty(key, "")).strip();
    }

    /** The absolute path of a built app, because Appium does not know the folder the tests run in. */
    static String app(String key) {
        Path app = Path.of(get(key)).toAbsolutePath().normalize();
        if (!Files.exists(app)) {
            throw new IllegalStateException("No app at " + app + ": run ./run.sh with --build, or change " + key);
        }
        return app.toString();
    }

    private static String variable(String key) {
        return "E2E_" + key.toUpperCase(Locale.ROOT).replace('.', '_');
    }

    private static void load(Path path) {
        try (var reader = Files.newBufferedReader(path)) {
            FILES.load(reader);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
