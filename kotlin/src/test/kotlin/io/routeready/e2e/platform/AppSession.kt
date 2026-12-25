package io.routeready.e2e.platform

import io.routeready.e2e.screens.CourierApp
import java.io.File
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.AfterTestExecutionCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.api.extension.ParameterContext
import org.junit.jupiter.api.extension.ParameterResolver
import org.openqa.selenium.OutputType

/** Gives a scenario its [CourierApp], which it opens when it has said how, and closes the app afterwards. */
class AppSession : AfterTestExecutionCallback, AfterEachCallback, ParameterResolver {
    private val platform = Platform.current()
    private var app: CourierApp? = null

    override fun supportsParameter(parameter: ParameterContext, context: ExtensionContext) =
        parameter.parameter.type == CourierApp::class.java

    override fun resolveParameter(parameter: ParameterContext, context: ExtensionContext) = CourierApp(platform).also { app = it }

    /** A failed scenario leaves the last screen and its element tree in `build/failures`. */
    override fun afterTestExecution(context: ExtensionContext) {
        val driver = app?.openDriver
        if (context.executionException.isEmpty || driver == null) return
        val folder = File("build/failures").apply { mkdirs() }
        val name = "kotlin-${platform.name}-${context.requiredTestMethod.name.replace(' ', '-')}"
        folder.resolve("$name.png").writeBytes(driver.getScreenshotAs(OutputType.BYTES))
        folder.resolve("$name.xml").writeText(driver.pageSource.orEmpty())
    }

    override fun afterEach(context: ExtensionContext) {
        app?.openDriver?.let(platform::close)
    }
}
