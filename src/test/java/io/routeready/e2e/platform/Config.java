package io.routeready.e2e.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/** Settings from {@code config/e2e.properties}, where an environment variable wins over the file. */
final class Config {
    private static final Properties FILE = load(Path.of("config/e2e.properties"));

    private Config() {}

    static String get(String key) {
        String variable = "E2E_" + key.toUpperCase(Locale.ROOT).replace('.', '_');
        String value = System.getenv().getOrDefault(variable, FILE.getProperty(key, ""));
        if (value.isBlank()) {
            throw new IllegalStateException("Set " + key + " in config/e2e.properties, or " + variable + " in the environment");
        }
        return value;
    }

    /** The absolute path of a built app, because Appium does not know the folder the tests run in. */
    static String app(String key) {
        Path app = Path.of(get(key)).toAbsolutePath().normalize();
        if (!Files.exists(app)) {
            throw new IllegalStateException("No app at " + app + ": run ./run.sh with --build, or change " + key);
        }
        return app.toString();
    }

    private static Properties load(Path path) {
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        return properties;
    }
}
