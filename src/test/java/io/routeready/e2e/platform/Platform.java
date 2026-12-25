package io.routeready.e2e.platform;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import io.appium.java_client.ios.options.wda.ProcessArguments;
import io.appium.java_client.remote.SupportsRotation;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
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
        private IosDevice device;

        @Override
        AppiumDriver open(URL server, Launch launch) {
            if (device == null) {
                device = IosDevice.choose(Config.optional("ios.device"), Config.optional("ios.version"));
                System.err.println("iOS device: " + device);
            }
            return new IOSDriver(server, new XCUITestOptions()
                    .setApp(Config.app("ios.app"))
                    // Appium starts this simulator when it is not running yet.
                    .setUdid(device.udid())
                    .setDeviceName(device.name())
                    .setPlatformVersion(device.version())
                    .setProcessArguments(arguments(launch))
                    // The first session builds WebDriverAgent, which takes minutes rather than seconds.
                    .setWdaLaunchTimeout(Duration.ofMinutes(5)));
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
        private AndroidDevice device;
        private String earlierFontScale;

        @Override
        AppiumDriver open(URL server, Launch launch) {
            boolean isFirst = device == null;
            if (isFirst) {
                device = AndroidDevice.choose(Config.optional("android.device"));
                System.err.println("Android device: " + device);
            }
            UiAutomator2Options options = new UiAutomator2Options()
                    .setApp(Config.app("android.app"))
                    // The driver keeps an installed app of the same version, even when it is another build, so each run replaces it once.
                    .setEnforceAppInstall(isFirst)
                    .setDisableWindowAnimation(true)
                    .setOptionalIntentArguments(arguments(launch));
            if (device.serial().isEmpty()) {
                // Appium starts the emulator, or finds it by this name when an earlier scenario has started it.
                options.setAvd(device.name())
                        .setAvdLaunchTimeout(Duration.ofMinutes(3))
                        .setAvdReadyTimeout(Duration.ofMinutes(3));
            } else {
                options.setUdid(device.serial());
            }
            AndroidDriver driver = new AndroidDriver(server, options);
            // Compose publishes a test tag as it is written, while the driver would look for "<package>:id/<tag>".
            driver.setSetting("disableIdLocatorAutocompletion", true);
            // The size belongs to the device and not to the app, so it is put back in close.
            if (launch.largeText()) earlierFontScale = AndroidDevice.setFontScale(serial(driver), LARGEST_FONT_SCALE);
            return driver;
        }

        @Override
        void close(AppiumDriver driver) {
            if (earlierFontScale != null) AndroidDevice.setFontScale(serial(driver), earlierFontScale);
            earlierFontScale = null;
            super.close(driver);
        }

        private static String serial(AppiumDriver driver) {
            return driver.getCapabilities().getCapability("appium:deviceUDID").toString();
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

    private static final String LARGEST_FONT_SCALE = "2.0";

    /** The platform of this run, which {@code run.sh} passes through Gradle. */
    public static Platform current() {
        return valueOf(System.getProperty("platform", "ios").toUpperCase(Locale.ROOT));
    }

    /** Installs the app on the device and opens it with no earlier answers. */
    AppiumDriver open(Launch launch) {
        try {
            return open(URI.create(Config.get("appium.url")).toURL(), launch);
        } catch (java.net.MalformedURLException error) {
            throw new IllegalStateException("appium.url is not a URL", error);
        }
    }

    abstract AppiumDriver open(URL server, Launch launch);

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
