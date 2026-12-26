package io.routeready.e2e.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
 * <p>Every element is found by an identifier that all platforms share, so this class is the same for each of them.
 */
public final class CourierApp {
    private static final Duration PATIENCE = Duration.ofSeconds(60);
    private static final Duration REACTION = Duration.ofSeconds(3);
    private static final int MOST_SWIPES = 12;
    private static final int MOST_TRIES = 3;

    private final Platform platform;
    private final Function<Launch, AppiumDriver> opener;
    private final By primaryAction;
    private final By secondaryAction;
    private final By estimate;
    private AppiumDriver driver;
    private Screen previous;

    public CourierApp(Platform platform, Function<Launch, AppiumDriver> opener) {
        this.platform = platform;
        this.opener = opener;
        primaryAction = platform.byIdentifier("onboarding.primaryAction");
        secondaryAction = platform.byIdentifier("onboarding.secondaryAction");
        estimate = platform.byIdentifier("onboarding.capacityEstimate");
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
        driver.findElement(secondaryAction).click();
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
        for (int attempt = 1; attempt <= MOST_TRIES; attempt++) {
            WebElement field = driver.findElement(platform.textField());
            field.click();
            field.clear();
            field.sendKeys(hours);
            if (happens("the field holds " + hours, () -> enteredHours().equals(hours))) {
                platform.finishTyping(driver);
                return;
            }
            // Text typed right after the field was cleared was seen to join the old one, so it is typed again, and the run says so.
            System.err.println("Attempt " + attempt + " to type " + hours + " left " + enteredHours() + " in the field");
        }
        throw new AssertionError("The field does not take " + hours);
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
        driver.findElement(secondaryAction).click();
    }

    public void planAnotherWeek() {
        expect(Screen.SETUP_COMPLETE);
        tapPrimaryAction();
    }

    /** The Back button of the navigation bar on iOS, the system Back on Android, and Back of the browser on the web. */
    public void goBack() {
        driver.navigate().back();
    }

    /** An iPhone keeps the app upright, while an Android phone and a browser rearrange the screen. */
    public void turnTheDevice(ScreenOrientation orientation) {
        platform.turn(driver, orientation);
    }

    /** Selects or confirms one option without leaving the step. */
    public void tapOption(int index) {
        By option = option(index);
        assertTrue(scrollToOption(index), "Option " + index + " of " + previous + " cannot be scrolled into view");
        for (int tap = 1; tap <= MOST_TRIES; tap++) {
            driver.findElement(option).click();
            if (happens("the option is chosen", () -> platform.isChosen(driver.findElement(option)))) return;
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
        waitUntil("Continue is available on " + previous, () -> driver.findElement(primaryAction).isEnabled());
    }

    public void expectContinueUnavailable(String reason) {
        assertFalse(driver.findElement(primaryAction).isEnabled(), "Continue should not be available: " + reason);
    }

    /** The summary and the completion screen both show an estimate, for example "48 stops", so it is read only when one is left. */
    public void expectEstimatedStops(int stops) {
        waitUntil("there is one estimate", () -> driver.findElements(estimate).size() == 1);
        String shown = driver.findElement(estimate).getText();
        assertEquals(stops, Integer.parseInt(shown.split("\\s")[0]), "The estimate on " + previous);
    }

    public void expectEnteredHours(String hours) {
        expect(Screen.WEEKLY_HOURS);
        waitUntil("the field holds " + hours, () -> enteredHours().equals(hours));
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
        assertTrue(isVisible(primaryAction), "Continue is out of reach on " + previous);
    }

    /** Going back from the finished plan leaves it finished on iOS and the web and leaves the app on Android, and never reopens the flow. */
    public void expectNoWayBackToThePlan() {
        goBack();
        boolean isOpenAgain = happens("the plan is open again", () -> isVisible(title(Screen.CAPACITY_SUMMARY)));
        assertFalse(isOpenAgain, "Back reopened the plan after it was finished");
    }

    // How it is done.

    private void tapPrimaryAction() {
        expectContinueAvailable();
        driver.findElement(primaryAction).click();
    }

    private String enteredHours() {
        return platform.enteredText(driver.findElement(platform.textField()));
    }

    private boolean happens(String what, BooleanSupplier condition) {
        try {
            waitUntil(what, REACTION, condition);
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
        int bottom = driver.findElement(primaryAction).getRect().y;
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

    private By title(Screen screen) {
        return platform.byIdentifier(screen.identifier);
    }

    private By option(int index) {
        return platform.byIdentifier("onboarding.option." + index);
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
