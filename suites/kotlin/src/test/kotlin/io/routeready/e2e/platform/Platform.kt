package io.routeready.e2e.platform

import com.google.gson.Gson
import com.google.gson.JsonObject
import io.appium.java_client.AppiumBy
import io.appium.java_client.AppiumDriver
import io.appium.java_client.android.AndroidDriver
import io.appium.java_client.android.options.UiAutomator2Options
import io.appium.java_client.ios.IOSDriver
import io.appium.java_client.ios.options.XCUITestOptions
import io.appium.java_client.ios.options.wda.ProcessArguments
import io.appium.java_client.remote.SupportsRotation
import java.io.File
import java.net.URI
import java.net.URL
import java.util.Base64
import org.openqa.selenium.By
import org.openqa.selenium.ScreenOrientation
import org.openqa.selenium.WebDriverException
import org.openqa.selenium.WebElement

/** Everything that differs between the two platforms; screens and scenarios know nothing about it. */
sealed class Platform(val name: String) {
    /** The only text field of the app has no identifier on either platform, so its type finds it. */
    abstract val textField: By

    /** Installs the app on the device and opens it with no earlier answers. */
    open fun open(launch: Launch): AppiumDriver {
        val session = Session.read(name)
        return connect(session.server, session.capabilities, launch)
    }

    /** Leaves the device as it was before [open]. */
    open fun close(driver: AppiumDriver) = driver.quit()

    open fun turn(driver: AppiumDriver, orientation: ScreenOrientation) = (driver as SupportsRotation).rotate(orientation)

    protected abstract fun connect(server: URL, capabilities: Map<String, Any>, launch: Launch): AppiumDriver

    abstract fun isChosen(option: WebElement): Boolean

    abstract fun finishTyping(driver: AppiumDriver)

    companion object {
        /** The platform of this run, which `scripts/run.sh` passes through Gradle. */
        fun current(): Platform = if (System.getProperty("platform") == "android") Android() else Ios()
    }
}

private class Ios : Platform("ios") {
    override val textField: By = AppiumBy.className("XCUIElementTypeTextField")

    /** A debug build reads the configuration and the animation switch from its environment. */
    override fun connect(server: URL, capabilities: Map<String, Any>, launch: Launch): AppiumDriver {
        val environment = buildMap<String, Any> {
            put("ROUTEREADY_ANIMATIONS", "off")
            launch.flowJson?.let { put("ROUTEREADY_RESOURCE_FLOW", it) }
            launch.configJson?.let { put("ROUTEREADY_RESOURCE_CONFIG", it) }
        }
        val textSize = listOf("-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXL")
        val arguments = ProcessArguments(if (launch.largeText) textSize else emptyList(), environment)
        return IOSDriver(server, XCUITestOptions(capabilities).setProcessArguments(arguments))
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
    override fun connect(server: URL, capabilities: Map<String, Any>, launch: Launch): AppiumDriver {
        val extras = listOfNotNull(
            launch.flowJson?.let { "--es routeready.flow ${base64(it)}" },
            launch.configJson?.let { "--es routeready.config ${base64(it)}" },
        )
        return AndroidDriver(server, UiAutomator2Options(capabilities).setOptionalIntentArguments(extras.joinToString(" ")))
    }

    private fun base64(text: String) = Base64.getEncoder().encodeToString(text.toByteArray())

    /** One of several is a radio button, which is selected; one of many is a checkbox, which is checked. */
    override fun isChosen(option: WebElement) = listOf("selected", "checked").any { option.getAttribute(it) == "true" }

    override fun finishTyping(driver: AppiumDriver) = (driver as AndroidDriver).hideKeyboard()
}

/** The Appium server and the device of this run, which `shared/server/session.mjs` has written for every language. */
private class Session(val server: URL, val capabilities: Map<String, Any>) {
    companion object {
        fun read(platform: String): Session {
            val file = File("build/session-$platform.json")
            check(file.exists()) { "No $file: start the suite with ./e2e" }
            val session = Gson().fromJson(file.readText(), JsonObject::class.java)
            val capabilities = session.getAsJsonObject("capabilities").asMap().mapValues { (_, value) ->
                val primitive = value.asJsonPrimitive
                when {
                    primitive.isBoolean -> primitive.asBoolean
                    primitive.isNumber -> primitive.asInt
                    else -> primitive.asString
                }
            }
            return Session(URI(session["url"].asString).toURL(), capabilities)
        }
    }
}
