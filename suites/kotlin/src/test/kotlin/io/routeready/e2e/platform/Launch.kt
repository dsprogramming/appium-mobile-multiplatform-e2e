package io.routeready.e2e.platform

import java.io.File

/**
 * How the app is opened.
 *
 * @param flow a file in `shared/fixtures` with the steps to use in place of the bundled ones, as the server would send them
 * @param config a file in `shared/fixtures` with the limits, equipment and coefficients to use in place of the bundled ones
 * @param largeText whether the courier has set the text of the device to an accessibility size
 */
data class Launch(val flow: String? = null, val config: String? = null, val largeText: Boolean = false) {
    val flowJson get() = flow?.let(::fixture)
    val configJson get() = config?.let(::fixture)

    private fun fixture(name: String) = File("shared/fixtures/$name.json").readText()
}
