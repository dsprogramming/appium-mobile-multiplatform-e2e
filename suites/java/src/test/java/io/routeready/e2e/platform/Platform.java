package io.routeready.e2e.platform;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import io.appium.java_client.ios.options.wda.ProcessArguments;
import io.appium.java_client.remote.SupportsRotation;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.ScreenOrientation;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;

/** Everything that differs between the two platforms; screens and scenarios know nothing about it. */
public enum Platform {
    IOS {
        @Override
        AppiumDriver open(Session session, Launch launch) {
            return new IOSDriver(session.server(), new XCUITestOptions(session.capabilities()).setProcessArguments(arguments(launch)));
        }

        /** A debug build reads the configuration and the animation switch from its environment. */
        private static ProcessArguments arguments(Launch launch) {
            Map<String, Object> environment = new HashMap<>();
            environment.put("ROUTEREADY_ANIMATIONS", "off");
            if (launch.flow() != null) environment.put("ROUTEREADY_RESOURCE_FLOW", launch.flow());
            if (launch.config() != null) environment.put("ROUTEREADY_RESOURCE_CONFIG", launch.config());
            List<String> textSize = List.of("-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXL");
            return new ProcessArguments(launch.largeText() ? textSize : List.of(), environment);
        }

        @Override
        public By textField() {
            return AppiumBy.className("XCUIElementTypeTextField");
        }

        @Override
        public boolean isChosen(WebElement option) {
            return option.isSelected();
        }

        /** An iPhone keeps the app upright and reports that as an error, while an iPad turns it. */
        @Override
        public void turn(AppiumDriver driver, ScreenOrientation orientation) {
            try {
                super.turn(driver, orientation);
            } catch (WebDriverException error) {
                if (!error.getMessage().contains("Unable To Rotate Device")) throw error;
            }
        }

        /** The action stays above the keyboard, so there is nothing to hide. */
        @Override
        public void finishTyping(AppiumDriver driver) {}
    },

    ANDROID {
        private String earlierFontScale;

        @Override
        AppiumDriver open(Session session, Launch launch) {
            AppiumDriver driver = new AndroidDriver(
                    session.server(), new UiAutomator2Options(session.capabilities()).setOptionalIntentArguments(arguments(launch)));
            // The size belongs to the device and not to the app, so it is put back in close.
            if (launch.largeText()) {
                earlierFontScale = settings(driver, "get", "system", "font_scale");
                settings(driver, "put", "system", "font_scale", "2.0");
            }
            return driver;
        }

        @Override
        void close(AppiumDriver driver) {
            if (earlierFontScale != null) {
                // A device on which nobody has changed the size has no value yet.
                settings(driver, "put", "system", "font_scale", earlierFontScale.equals("null") ? "1.0" : earlierFontScale);
                earlierFontScale = null;
            }
            super.close(driver);
        }

        private static String settings(AppiumDriver driver, String... arguments) {
            return driver.executeScript("mobile: shell", Map.of("command", "settings", "args", List.of(arguments))).toString().strip();
        }

        /** A debug build reads the configuration from the extras of its intent, in Base64. */
        private static String arguments(Launch launch) {
            StringBuilder extras = new StringBuilder();
            if (launch.flow() != null) extras.append(" --es routeready.flow ").append(base64(launch.flow()));
            if (launch.config() != null) extras.append(" --es routeready.config ").append(base64(launch.config()));
            return extras.toString().strip();
        }

        private static String base64(String text) {
            return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public By textField() {
            return AppiumBy.className("android.widget.EditText");
        }

        /** One of several is a radio button, which is selected; one of many is a checkbox, which is checked. */
        @Override
        public boolean isChosen(WebElement option) {
            return "true".equals(option.getAttribute("selected")) || "true".equals(option.getAttribute("checked"));
        }

        @Override
        public void finishTyping(AppiumDriver driver) {
            ((AndroidDriver) driver).hideKeyboard();
        }
    };

    /** The platform of this run, which {@code scripts/run.sh} passes through Gradle. */
    public static Platform current() {
        return valueOf(System.getProperty("platform", "ios").toUpperCase(Locale.ROOT));
    }

    /** Installs the app on the device and opens it with no earlier answers. */
    AppiumDriver open(Launch launch) {
        return open(Session.read(name().toLowerCase(Locale.ROOT)), launch);
    }

    abstract AppiumDriver open(Session session, Launch launch);

    /** Leaves the device as it was before {@link #open}. */
    void close(AppiumDriver driver) {
        driver.quit();
    }

    /** The only text field of the app has no identifier on either platform, so its type finds it. */
    public abstract By textField();

    public abstract boolean isChosen(WebElement option);

    public abstract void finishTyping(AppiumDriver driver);

    public void turn(AppiumDriver driver, ScreenOrientation orientation) {
        ((SupportsRotation) driver).rotate(orientation);
    }
}
