package io.routeready.e2e.platform;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import java.net.URI;
import java.net.URL;
import java.time.Duration;
import java.util.Locale;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/** Everything that differs between the two platforms; screens and scenarios know nothing about it. */
public enum Platform {
    IOS {
        private IosDevice device;

        @Override
        AppiumDriver open(URL server) {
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
                    // The first session builds WebDriverAgent, which takes minutes rather than seconds.
                    .setWdaLaunchTimeout(Duration.ofMinutes(5)));
        }

        @Override
        public By textField() {
            return AppiumBy.className("XCUIElementTypeTextField");
        }

        @Override
        public boolean isChosen(WebElement option) {
            return option.isSelected();
        }

        /** The action stays above the keyboard, so there is nothing to hide. */
        @Override
        public void finishTyping(AppiumDriver driver) {}
    },

    ANDROID {
        private AndroidDevice device;

        @Override
        AppiumDriver open(URL server) {
            if (device == null) {
                device = AndroidDevice.choose(Config.optional("android.device"));
                System.err.println("Android device: " + device);
            }
            UiAutomator2Options options = new UiAutomator2Options().setApp(Config.app("android.app"));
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
            return driver;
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

    /** The platform of this run, which {@code run.sh} passes through Gradle. */
    public static Platform current() {
        return valueOf(System.getProperty("platform", "ios").toUpperCase(Locale.ROOT));
    }

    /** Installs the app on the device and opens it with no earlier answers. */
    AppiumDriver open() {
        try {
            return open(URI.create(Config.get("appium.url")).toURL());
        } catch (java.net.MalformedURLException error) {
            throw new IllegalStateException("appium.url is not a URL", error);
        }
    }

    abstract AppiumDriver open(URL server);

    /** The only text field of the app has no identifier on either platform, so its type finds it. */
    public abstract By textField();

    public abstract boolean isChosen(WebElement option);

    public abstract void finishTyping(AppiumDriver driver);
}
