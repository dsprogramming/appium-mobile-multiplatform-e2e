package io.routeready.e2e.platform;

import io.appium.java_client.AppiumDriver;
import io.routeready.e2e.screens.CourierApp;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.openqa.selenium.OutputType;

/** Gives a scenario its {@link CourierApp}, opens it when the scenario says how, and closes it afterwards. */
public final class AppSession implements AfterTestExecutionCallback, AfterEachCallback, ParameterResolver {
    private final Platform platform = Platform.current();
    private AppiumDriver driver;

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == CourierApp.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        return new CourierApp(platform, this::open);
    }

    private AppiumDriver open(Launch launch) {
        driver = platform.open(launch);
        return driver;
    }

    /** A failed scenario leaves the last screen and its element tree in {@code build/failures}. */
    @Override
    public void afterTestExecution(ExtensionContext context) throws IOException {
        if (context.getExecutionException().isEmpty() || driver == null) return;
        Path folder = Files.createDirectories(Path.of("build/failures"));
        String name = "java-" + platform.name().toLowerCase(Locale.ROOT) + "-" + context.getRequiredTestMethod().getName();
        Files.write(folder.resolve(name + ".png"), driver.getScreenshotAs(OutputType.BYTES));
        Files.writeString(folder.resolve(name + ".xml"), driver.getPageSource());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        if (driver != null) platform.close(driver);
    }
}
