package io.routeready.e2e.platform

import com.google.gson.GsonBuilder
import com.google.gson.ToNumberPolicy
import io.appium.java_client.AppiumBy
import io.appium.java_client.AppiumDriver
import io.appium.java_client.android.AndroidDriver
import io.appium.java_client.android.options.UiAutomator2Options
import io.appium.java_client.chromium.ChromiumDriver
import io.appium.java_client.chromium.options.ChromiumOptions
import io.appium.java_client.ios.IOSDriver
import io.appium.java_client.ios.options.XCUITestOptions
import io.appium.java_client.ios.options.wda.ProcessArguments
import io.appium.java_client.remote.SupportsRotation
import java.io.File
import java.net.URL
import java.util.Base64
import org.openqa.selenium.By
import org.openqa.selenium.Dimension
import org.openqa.selenium.ScreenOrientation
import org.openqa.selenium.WebDriverException
import org.openqa.selenium.WebElement

/** Everything that differs between the platforms; screens and scenarios know nothing about it. */
sealed class Platform(val name: String) {
    /** The only text field of the app has no identifier on any platform, so its type finds it. */
    abstract val textField: By

    /** Opens a fresh app with no earlier answers. */
    open fun open(launch: Launch): AppiumDriver = connect(Session.read(name), launch)

    /** Leaves the device as it was before [open]. */
    open fun close(driver: AppiumDriver) = driver.quit()

    open fun turn(driver: AppiumDriver, orientation: ScreenOrientation) = (driver as SupportsRotation).rotate(orientation)

    internal abstract fun connect(session: Session, launch: Launch): AppiumDriver

    /** Every platform has the same identifiers, and its own place for them. */
    open fun byIdentifier(identifier: String): By = AppiumBy.id(identifier)

    open fun enteredText(field: WebElement): String = field.text

    abstract fun isChosen(option: WebElement): Boolean

    abstract fun finishTyping(driver: AppiumDriver)

    companion object {
        /** The platform of this run, which `scripts/run.sh` passes through Gradle. */
        fun current(): Platform = when (System.getProperty("platform")) {
            "android" -> Android()
            "web" -> Web()
            else -> Ios()
        }
    }
}

private class Ios : Platform("ios") {
    override val textField: By = AppiumBy.className("XCUIElementTypeTextField")

    /** A debug build reads the configuration and the animation switch from its environment. */
    override fun connect(session: Session, launch: Launch): AppiumDriver {
        val environment = buildMap<String, Any> {
            put("ROUTEREADY_ANIMATIONS", "off")
            launch.flowJson?.let { put("ROUTEREADY_RESOURCE_FLOW", it) }
            launch.configJson?.let { put("ROUTEREADY_RESOURCE_CONFIG", it) }
        }
        val textSize = listOf("-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXL")
        val arguments = ProcessArguments(if (launch.largeText) textSize else emptyList(), environment)
        return IOSDriver(session.url, XCUITestOptions(session.capabilities).setProcessArguments(arguments))
    }

    override fun isChosen(option: WebElement) = option.isSelected

    /** An iPhone keeps the app upright and reports that as an error, while an iPad turns it. */
    override fun turn(driver: AppiumDriver, orientation: ScreenOrientation) {
        try {
            super.turn(driver, orientation)
        } catch (error: WebDriverException) {
            if ("Unable To Rotate Device" !in error.message.orEmpty()) throw error
        }
    }

    /** The action stays above the keyboard, so there is nothing to hide. */
    override fun finishTyping(driver: AppiumDriver) = Unit
}

private class Android : Platform("android") {
    override val textField: By = AppiumBy.className("android.widget.EditText")
    private var earlierFontScale: String? = null

    override fun open(launch: Launch): AppiumDriver {
        val driver = super.open(launch)
        // The size belongs to the device and not to the app, so it is put back in close.
        if (launch.largeText) {
            earlierFontScale = driver.settings("get", "system", "font_scale")
            driver.settings("put", "system", "font_scale", "2.0")
        }
        return driver
    }

    override fun close(driver: AppiumDriver) {
        // A device on which nobody has changed the size has no value yet.
        earlierFontScale?.let { driver.settings("put", "system", "font_scale", if (it == "null") "1.0" else it) }
        super.close(driver)
    }

    private fun AppiumDriver.settings(vararg arguments: String) =
        executeScript("mobile: shell", mapOf("command" to "settings", "args" to arguments.toList())).toString().trim()

    /** A debug build reads the configuration from the extras of its intent, in Base64. */
    override fun connect(session: Session, launch: Launch): AppiumDriver {
        val extras = listOfNotNull(
            launch.flowJson?.let { "--es routeready.flow ${base64(it)}" },
            launch.configJson?.let { "--es routeready.config ${base64(it)}" },
        )
        return AndroidDriver(session.url, UiAutomator2Options(session.capabilities).setOptionalIntentArguments(extras.joinToString(" ")))
    }

    private fun base64(text: String) = Base64.getEncoder().encodeToString(text.toByteArray())

    /** One of several is a radio button, which is selected; one of many is a checkbox, which is checked. */
    override fun isChosen(option: WebElement) = listOf("selected", "checked").any { option.getAttribute(it) == "true" }

    override fun finishTyping(driver: AppiumDriver) = (driver as AndroidDriver).hideKeyboard()
}

private class Web : Platform("web") {
    override val textField: By = By.cssSelector("input[type=text]")

    /** The server of the page sends the configuration that its address names, as `shared/server/site.mjs` says. */
    override fun connect(session: Session, launch: Launch): AppiumDriver {
        val driver = ChromiumDriver(session.url, ChromiumOptions(session.capabilities + textSize(session, launch)))
        driver.get("${session.page}/${launch.flow ?: "bundled"}/${launch.config ?: "bundled"}/")
        return driver
    }

    /** The size of the text is a setting of the browser, which is 16 pixels until a person changes it. */
    private fun textSize(session: Session, launch: Launch): Pair<String, Any> {
        val chrome = session.capabilities.getValue("goog:chromeOptions") as Map<*, *>
        return "goog:chromeOptions" to chrome + ("prefs" to mapOf("webkit.webprefs.default_font_size" to if (launch.largeText) 32 else 16))
    }

    override fun byIdentifier(identifier: String): By = By.cssSelector("[data-testid=\"$identifier\"]")

    override fun enteredText(field: WebElement) = field.getDomProperty("value").orEmpty()

    /** An option is a label around the radio button or the checkbox that holds the state. */
    override fun isChosen(option: WebElement) = option.findElement(By.tagName("input")).isSelected

    /** A window has no orientation, so its width and height change places. */
    override fun turn(driver: AppiumDriver, orientation: ScreenOrientation) {
        val window = driver.manage().window()
        val (short, long) = with(window.size) { listOf(width, height).sorted() }
        window.size = if (orientation == ScreenOrientation.LANDSCAPE) Dimension(long, short) else Dimension(short, long)
    }

    /** A computer has no keyboard on the screen, so there is nothing to hide. */
    override fun finishTyping(driver: AppiumDriver) = Unit
}

/**
 * The Appium server and the device of this run, which `shared/server/session.mjs` has written for every language.
 *
 * @param page where the web app is served, or null on a platform that installs its app
 */
internal class Session(val url: URL, val capabilities: Map<String, Any>, val page: String?) {
    companion object {
        fun read(platform: String): Session {
            val file = File("build/session-$platform.json")
            check(file.exists()) { "No $file: start the suite with ./e2e" }
            // Without it every number would become a fraction.
            val json = GsonBuilder().setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE).create()
            return json.fromJson(file.readText(), Session::class.java)
        }
    }
}
