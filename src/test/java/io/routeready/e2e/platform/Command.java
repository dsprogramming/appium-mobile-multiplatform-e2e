package io.routeready.e2e.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** Runs a short command of the Xcode or Android tools and returns what it printed. */
final class Command {
    private Command() {}

    static String run(String... command) {
        String line = String.join(" ", command);
        try {
            Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String output = new String(process.getInputStream().readAllBytes());
            if (process.waitFor() != 0) throw new IllegalStateException("Failed: " + line);
            return output;
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot run: " + line, error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted: " + line, error);
        }
    }

    static List<String> lines(String... command) {
        return run(command).lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
    }
}
