package io.routeready.e2e.platform;

import com.google.gson.GsonBuilder;
import com.google.gson.ToNumberPolicy;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * The Appium server and the device of this run, which {@code shared/server/session.mjs} has written for every language.
 *
 * @param page where the web app is served, or null on a platform that installs its app
 */
record Session(URL url, Map<String, Object> capabilities, String page) {
    static Session read(String platform) {
        Path file = Path.of("build", "session-" + platform + ".json");
        if (!Files.exists(file)) throw new IllegalStateException("No " + file + ": start the suite with ./e2e");
        try {
            // Without it every number would become a fraction.
            var json = new GsonBuilder().setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE).create();
            return json.fromJson(Files.readString(file), Session.class);
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read " + file, error);
        }
    }
}
