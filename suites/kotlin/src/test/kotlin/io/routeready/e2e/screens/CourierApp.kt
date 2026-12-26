package io.routeready.e2e.screens

import io.appium.java_client.AppiumDriver
import io.appium.java_client.AppiumFluentWait
import io.routeready.e2e.platform.Launch
import io.routeready.e2e.platform.Platform
import java.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.openqa.selenium.By
import org.openqa.selenium.ScreenOrientation
import org.openqa.selenium.StaleElementReferenceException
import org.openqa.selenium.TimeoutException
import org.openqa.selenium.interactions.Pause
import org.openqa.selenium.interactions.PointerInput
import org.openqa.selenium.interactions.Sequence

private val PATIENCE = 60.seconds
private val REACTION = 3.seconds
private const val MOST_SWIPES = 12
private const val MOST_TRIES = 3

/**
 * What a courier can do in the app and see on the screen.
 *
 * Every element is found by an identifier that all platforms share, so this class is the same for each of them.
 */
class CourierApp(private val platform: Platform) {
    /** Null until the scenario has opened the app. */
    var openDriver: AppiumDriver? = null
        private set
    private val driver get() = checkNotNull(openDriver) { "The scenario has not opened the app yet" }
    private var previous: Screen? = null

    private val primaryAction = platform.byIdentifier("onboarding.primaryAction")
    private val secondaryAction = platform.byIdentifier("onboarding.secondaryAction")
    private val estimate = platform.byIdentifier("onboarding.capacityEstimate")

    // What a courier does.

    fun open(launch: Launch = Launch()) {
        openDriver = platform.open(launch)
        expect(Screen.WELCOME)
    }

    fun startPlanning() {
        expect(Screen.WELCOME)
        tapPrimaryAction()
    }

    fun chooseTransport(index: Int) {
        expect(Screen.TRANSPORT_MODE)
        tapOption(index)
        tapPrimaryAction()
    }

    fun confirmEquipment(items: Int) {
        expect(Screen.EQUIPMENT_READINESS)
        repeat(items, ::tapOption)
        tapPrimaryAction()
    }

    fun changeTransport() {
        expect(Screen.EQUIPMENT_READINESS)
        driver.findElement(secondaryAction).click()
    }

    fun chooseServiceArea(index: Int) {
        expect(Screen.SERVICE_AREA)
        tapOption(index)
        tapPrimaryAction()
    }

    /** Replaces what the field already holds, and continues. */
    fun enterWeeklyHours(hours: String) {
        typeWeeklyHours(hours)
        tapPrimaryAction()
    }

    fun typeWeeklyHours(hours: String) {
        expect(Screen.WEEKLY_HOURS)
        for (attempt in 1..MOST_TRIES) {
            with(driver.findElement(platform.textField)) {
                click()
                clear()
                sendKeys(hours)
            }
            if (happens("the field holds $hours") { enteredHours() == hours }) return platform.finishTyping(driver)
            // Text typed right after the field was cleared was seen to join the old one, so it is typed again, and the run says so.
            System.err.println("Attempt $attempt to type $hours left ${enteredHours()} in the field")
        }
        throw AssertionError("The field does not take $hours")
    }

    fun continueToNextStep() = tapPrimaryAction()

    fun finishSetup() {
        expect(Screen.CAPACITY_SUMMARY)
        tapPrimaryAction()
    }

    fun startOver() {
        expect(Screen.CAPACITY_SUMMARY)
        driver.findElement(secondaryAction).click()
    }

    fun planAnotherWeek() {
        expect(Screen.SETUP_COMPLETE)
        tapPrimaryAction()
    }

    /** The Back button of the navigation bar on iOS, the system Back on Android, and Back of the browser on the web. */
    fun goBack() = driver.navigate().back()

    /** An iPhone keeps the app upright, while an Android phone and a browser rearrange the screen. */
    fun turnTheDevice(orientation: ScreenOrientation) = platform.turn(driver, orientation)

    /** Selects or confirms one option without leaving the step. */
    fun tapOption(index: Int) {
        val option = option(index)
        assertTrue(scrollToOption(index), "Option $index of $previous cannot be scrolled into view")
        for (tap in 1..MOST_TRIES) {
            driver.findElement(option).click()
            if (happens("the option is chosen") { platform.isChosen(driver.findElement(option)) }) return
            // A tap right after a screen opened was seen to get lost, so it is repeated, and the run says so.
            System.err.println("Tap $tap on option $index of $previous chose nothing")
        }
        throw AssertionError("Option $index of $previous cannot be chosen")
    }

    // What a courier should see.

    /**
     * Waits until this screen is the only one, because two screens share identifiers while one replaces the other.
     *
     * A screen that is already open is not looked for again: its title may have been scrolled away.
     */
    fun expect(screen: Screen) {
        if (screen == previous) return
        waitUntil("the $screen screen is open") { isVisible(title(screen)) }
        previous?.let { left -> waitUntil("the $left screen is gone") { !isVisible(title(left)) } }
        previous = screen
    }

    fun expectContinueAvailable() = waitUntil("Continue is available on $previous") { driver.findElement(primaryAction).isEnabled }

    fun expectContinueUnavailable(reason: String) =
        assertFalse(driver.findElement(primaryAction).isEnabled, "Continue should not be available: $reason")

    /** The summary and the completion screen both show an estimate, for example "48 stops", so it is read only when one is left. */
    fun expectEstimatedStops(stops: Int) {
        waitUntil("there is one estimate") { driver.findElements(estimate).size == 1 }
        val shown = driver.findElement(estimate).text
        assertEquals(stops, shown.substringBefore(' ').toInt(), "The estimate on $previous")
    }

    fun expectEnteredHours(hours: String) {
        expect(Screen.WEEKLY_HOURS)
        waitUntil("the field holds $hours") { enteredHours() == hours }
    }

    /** Goes through the whole list and back, so neither end can be out of reach, with Continue staying where it is. */
    fun expectEveryOptionCanBeScrolledTo(options: Int) {
        for (index in (0 until options) + 0) {
            assertTrue(scrollToOption(index), "Option $index of $previous cannot be scrolled into view")
            expectContinueWithinReach()
        }
    }

    fun expectContinueWithinReach() = assertTrue(isVisible(primaryAction), "Continue is out of reach on $previous")

    /** Going back from the finished plan leaves it finished on iOS and the web and leaves the app on Android, and never reopens the flow. */
    fun expectNoWayBackToThePlan() {
        goBack()
        val reopened = happens("the plan is open again") { isVisible(title(Screen.CAPACITY_SUMMARY)) }
        assertFalse(reopened, "Back reopened the plan after it was finished")
    }

    // How it is done.

    private fun tapPrimaryAction() {
        expectContinueAvailable()
        driver.findElement(primaryAction).click()
    }

    /** Swipes towards the option until its middle is above the action, which stays at the bottom while the list scrolls. */
    private fun scrollToOption(index: Int): Boolean {
        repeat(MOST_SWIPES + 1) {
            if (isWithinReach(option(index))) return true
            val isAbove = index == 0 || isWithinReach(option(index + 1))
            if (isAbove) swipe(0.4, 0.6) else swipe(0.6, 0.4)
        }
        return false
    }

    private fun isWithinReach(option: By): Boolean {
        val bottom = driver.findElement(primaryAction).rect.y
        return driver.findElements(option).filter { it.isDisplayed }.map { it.rect }.any { it.y + it.height / 2 < bottom }
    }

    /** Drags one finger between two heights, given as shares of the window, and holds it at the end so the list does not glide on. */
    private fun swipe(from: Double, to: Double) {
        val window = driver.manage().window().size
        val x = window.width / 2
        val finger = PointerInput(PointerInput.Kind.TOUCH, "finger")
        val viewport = PointerInput.Origin.viewport()
        val left = PointerInput.MouseButton.LEFT.asArg()
        driver.perform(
            listOf(
                Sequence(finger, 0)
                    .addAction(finger.createPointerMove(Duration.ZERO, viewport, x, (window.height * from).toInt()))
                    .addAction(finger.createPointerDown(left))
                    .addAction(finger.createPointerMove(Duration.ofMillis(400), viewport, x, (window.height * to).toInt()))
                    .addAction(Pause(finger, Duration.ofMillis(200)))
                    .addAction(finger.createPointerUp(left)),
            ),
        )
    }

    private fun enteredHours() = platform.enteredText(driver.findElement(platform.textField))

    private fun title(screen: Screen) = platform.byIdentifier(screen.identifier)

    private fun option(index: Int) = platform.byIdentifier("onboarding.option.$index")

    private fun isVisible(locator: By) = driver.findElements(locator).any { it.isDisplayed }

    private fun happens(what: String, condition: () -> Boolean) =
        try {
            waitUntil(what, REACTION, condition)
            true
        } catch (_: TimeoutException) {
            false
        }

    private fun waitUntil(what: String, timeout: kotlin.time.Duration = PATIENCE, condition: () -> Boolean) {
        AppiumFluentWait(driver)
            .withTimeout(timeout.toJavaDuration())
            .pollingEvery(200.milliseconds.toJavaDuration())
            .withMessage { "Waited until $what" }
            .ignoring(StaleElementReferenceException::class.java)
            .until { condition() }
    }
}
