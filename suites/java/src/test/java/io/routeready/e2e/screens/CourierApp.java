package io.routeready.e2e.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.AppiumFluentWait;
import io.routeready.e2e.platform.Launch;
import io.routeready.e2e.platform.Platform;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.ScreenOrientation;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Pause;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;

/**
 * What a courier can do in the app and see on the screen.
 *
 * <p>Every element is found by an identifier that iOS and Android share, so this class is the same for both.
 */
public final class CourierApp {
    private static final By PRIMARY_ACTION = AppiumBy.id("onboarding.primaryAction");
    private static final By SECONDARY_ACTION = AppiumBy.id("onboarding.secondaryAction");
    private static final By ESTIMATE = AppiumBy.id("onboarding.capacityEstimate");
    private static final Duration PATIENCE = Duration.ofSeconds(60);
    private static final Duration REACTION = Duration.ofSeconds(3);
    private static final int MOST_SWIPES = 12;
    private static final int MOST_TAPS = 3;

    private final Platform platform;
    private final Function<Launch, AppiumDriver> opener;
    private AppiumDriver driver;
    private Screen previous;

    public CourierApp(Platform platform, Function<Launch, AppiumDriver> opener) {
        this.platform = platform;
        this.opener = opener;
    }

    // What a courier does.

    public void open() {
        open(Launch.STANDARD);
    }

    public void open(Launch launch) {
        driver = opener.apply(launch);
        expect(Screen.WELCOME);
    }

    public void startPlanning() {
        expect(Screen.WELCOME);
        tapPrimaryAction();
    }

    public void chooseTransport(int index) {
        expect(Screen.TRANSPORT_MODE);
        tapOption(index);
        tapPrimaryAction();
    }

    public void confirmEquipment(int items) {
        expect(Screen.EQUIPMENT_READINESS);
        for (int index = 0; index < items; index++) {
            tapOption(index);
        }
        tapPrimaryAction();
    }

    public void changeTransport() {
        expect(Screen.EQUIPMENT_READINESS);
        driver.findElement(SECONDARY_ACTION).click();
    }

    public void chooseServiceArea(int index) {
        expect(Screen.SERVICE_AREA);
        tapOption(index);
        tapPrimaryAction();
    }

    /** Replaces what the field already holds, and continues. */
    public void enterWeeklyHours(String hours) {
        typeWeeklyHours(hours);
        tapPrimaryAction();
    }

    public void typeWeeklyHours(String hours) {
        expect(Screen.WEEKLY_HOURS);
        WebElement field = driver.findElement(platform.textField());
        field.click();
        field.clear();
        field.sendKeys(hours);
        platform.finishTyping(driver);
    }

    public void continueToNextStep() {
        tapPrimaryAction();
    }

    public void finishSetup() {
        expect(Screen.CAPACITY_SUMMARY);
        tapPrimaryAction();
    }

    public void startOver() {
        expect(Screen.CAPACITY_SUMMARY);
        driver.findElement(SECONDARY_ACTION).click();
    }

    public void planAnotherWeek() {
        expect(Screen.SETUP_COMPLETE);
        tapPrimaryAction();
    }

    /** The Back button of the navigation bar on iOS, and the system Back on Android. */
    public void goBack() {
        driver.navigate().back();
    }

    /** An iPhone keeps the app upright, while an Android phone rearranges the screen. */
    public void turnTheDevice(ScreenOrientation orientation) {
        platform.turn(driver, orientation);
    }

    /** Selects or confirms one option without leaving the step. */
    public void tapOption(int index) {
        By option = option(index);
        assertTrue(scrollToOption(index), "Option " + index + " of " + previous + " cannot be scrolled into view");
        for (int tap = 1; tap <= MOST_TAPS; tap++) {
            driver.findElement(option).click();
            if (becomesChosen(option)) return;
            // A tap right after a screen opened was seen to get lost, so it is repeated, and the run says so.
            System.err.println("Tap " + tap + " on option " + index + " of " + previous + " chose nothing");
        }
        throw new AssertionError("Option " + index + " of " + previous + " cannot be chosen");
    }

    // What a courier should see.

    /**
     * Waits until this screen is the only one, because two screens share identifiers while one replaces the other.
     *
     * <p>A screen that is already open is not looked for again: its title may have been scrolled away.
     */
    public void expect(Screen screen) {
        if (screen == previous) return;
        waitUntil("the " + screen + " screen is open", () -> isVisible(title(screen)));
        if (previous != null) {
            Screen left = previous;
            waitUntil("the " + left + " screen is gone", () -> !isVisible(title(left)));
        }
        previous = screen;
    }

    public void expectContinueAvailable() {
        waitUntil("Continue is available on " + previous, () -> driver.findElement(PRIMARY_ACTION).isEnabled());
    }

    public void expectContinueUnavailable(String reason) {
        assertFalse(driver.findElement(PRIMARY_ACTION).isEnabled(), "Continue should not be available: " + reason);
    }

    /** The summary and the completion screen both show an estimate, for example "48 stops", so it is read only when one is left. */
    public void expectEstimatedStops(int stops) {
        waitUntil("there is one estimate", () -> driver.findElements(ESTIMATE).size() == 1);
        String estimate = driver.findElement(ESTIMATE).getText();
        assertEquals(stops, Integer.parseInt(estimate.split("\\s")[0]), "The estimate on " + previous);
    }

    public void expectEnteredHours(String hours) {
        expect(Screen.WEEKLY_HOURS);
        waitUntil("the field holds " + hours, () -> driver.findElement(platform.textField()).getText().equals(hours));
    }

    /** Goes through the whole list and back, so neither end can be out of reach, with Continue staying where it is. */
    public void expectEveryOptionCanBeScrolledTo(int options) {
        for (int step = 0; step <= options; step++) {
            int index = step % options;
            assertTrue(scrollToOption(index), "Option " + index + " of " + previous + " cannot be scrolled into view");
            expectContinueWithinReach();
        }
    }

    public void expectContinueWithinReach() {
        assertTrue(isVisible(PRIMARY_ACTION), "Continue is out of reach on " + previous);
    }

    /** Going back from the finished plan leaves it finished on iOS and leaves the app on Android, and never reopens the flow. */
    public void expectNoWayBackToThePlan() {
        goBack();
        try {
            waitUntil("the plan is open again", REACTION, () -> isVisible(title(Screen.CAPACITY_SUMMARY)));
        } catch (TimeoutException _) {
            return;
        }
        throw new AssertionError("Back reopened the plan after it was finished");
    }

    // How it is done.

    private void tapPrimaryAction() {
        expectContinueAvailable();
        driver.findElement(PRIMARY_ACTION).click();
    }

    private boolean becomesChosen(By option) {
        try {
            waitUntil("the option is chosen", REACTION, () -> platform.isChosen(driver.findElement(option)));
            return true;
        } catch (TimeoutException _) {
            return false;
        }
    }

    /** Swipes towards the option until its middle is above the action, which stays at the bottom while the list scrolls. */
    private boolean scrollToOption(int index) {
        for (int swipe = 0; swipe <= MOST_SWIPES; swipe++) {
            if (isWithinReach(option(index))) return true;
            boolean isAbove = index == 0 || isWithinReach(option(index + 1));
            swipe(isAbove ? 0.4 : 0.6, isAbove ? 0.6 : 0.4);
        }
        return false;
    }

    private boolean isWithinReach(By option) {
        int bottom = driver.findElement(PRIMARY_ACTION).getRect().y;
        return driver.findElements(option).stream().filter(WebElement::isDisplayed).anyMatch(element -> {
            Rectangle frame = element.getRect();
            return frame.y + frame.height / 2 < bottom;
        });
    }

    /** Drags one finger between two heights, given as shares of the window, and holds it at the end so the list does not glide on. */
    private void swipe(double from, double to) {
        Dimension window = driver.manage().window().getSize();
        int x = window.width / 2;
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        driver.perform(List.of(new Sequence(finger, 0)
                .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), x, (int) (window.height * from)))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerMove(Duration.ofMillis(400), PointerInput.Origin.viewport(), x, (int) (window.height * to)))
                .addAction(new Pause(finger, Duration.ofMillis(200)))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()))));
    }

    private static By title(Screen screen) {
        return AppiumBy.id(screen.identifier);
    }

    private static By option(int index) {
        return AppiumBy.id("onboarding.option." + index);
    }

    private boolean isVisible(By locator) {
        return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
    }

    private void waitUntil(String what, BooleanSupplier condition) {
        waitUntil(what, PATIENCE, condition);
    }

    private void waitUntil(String what, Duration timeout, BooleanSupplier condition) {
        new AppiumFluentWait<>(driver)
                .withTimeout(timeout)
                .pollingEvery(Duration.ofMillis(200))
                .withMessage(() -> "Waited until " + what)
                .ignoring(StaleElementReferenceException.class)
                .until(_ -> condition.getAsBoolean());
    }
}
