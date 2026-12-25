package io.routeready.e2e.platform;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** The Appium server and the device of this run, which {@code shared/server/session.mjs} has written for every language. */
record Session(URL server, Map<String, Object> capabilities) {
    static Session read(String platform) {
        Path file = Path.of("build", "session-" + platform + ".json");
        if (!Files.exists(file)) throw new IllegalStateException("No " + file + ": start the suite with ./e2e");
        try {
            JsonObject session = new Gson().fromJson(Files.readString(file), JsonObject.class);
            Map<String, Object> capabilities = new HashMap<>();
            session.getAsJsonObject("capabilities").asMap().forEach((name, value) -> {
                var primitive = value.getAsJsonPrimitive();
                capabilities.put(name, primitive.isBoolean() ? primitive.getAsBoolean() : primitive.isNumber() ? primitive.getAsInt() : primitive.getAsString());
            });
            return new Session(URI.create(session.get("url").getAsString()).toURL(), capabilities);
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read " + file, error);
        }
    }
}
