package io.routeready.e2e.screens;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.AppiumFluentWait;
import io.routeready.e2e.platform.Platform;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;

/**
 * What a courier can do in the app and see on the screen.
 *
 * <p>Every element is found by an identifier that iOS and Android share, so this class is the same for both.
 */
public final class CourierApp {
    private static final By PRIMARY_ACTION = AppiumBy.id("onboarding.primaryAction");
    private static final By ESTIMATE = AppiumBy.id("onboarding.capacityEstimate");
    private static final Duration PATIENCE = Duration.ofSeconds(20);
    private static final Duration REACTION = Duration.ofSeconds(3);
    private static final int MOST_SWIPES = 5;
    private static final int MOST_TAPS = 3;

    private final AppiumDriver driver;
    private final Platform platform;
    private Screen previous;

    public CourierApp(AppiumDriver driver, Platform platform) {
        this.driver = driver;
        this.platform = platform;
    }

    /** Waits until this screen is the only one, because two screens share identifiers while one replaces the other. */
    public void expect(Screen screen) {
        waitUntil("the " + screen + " screen is open", () -> isVisible(title(screen)));
        if (previous != null && previous != screen) {
            Screen left = previous;
            waitUntil("the " + left + " screen is gone", () -> !isVisible(title(left)));
        }
        previous = screen;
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

    public void chooseServiceArea(int index) {
        expect(Screen.SERVICE_AREA);
        tapOption(index);
        tapPrimaryAction();
    }

    public void enterWeeklyHours(String hours) {
        expect(Screen.WEEKLY_HOURS);
        WebElement field = driver.findElement(platform.textField());
        field.click();
        field.sendKeys(hours);
        platform.finishTyping(driver);
        tapPrimaryAction();
    }

    public void finishSetup() {
        expect(Screen.CAPACITY_SUMMARY);
        tapPrimaryAction();
    }

    /**
     * The number at the start of the estimate, for example 48 in "48 stops".
     *
     * <p>The summary and the completion screen both show one, so it is read only when a single estimate is left.
     */
    public int estimatedStops() {
        waitUntil("there is one estimate", () -> driver.findElements(ESTIMATE).size() == 1);
        return Integer.parseInt(driver.findElement(ESTIMATE).getText().split("\\s")[0]);
    }

    private void tapPrimaryAction() {
        waitUntil("the primary action is available", () -> driver.findElement(PRIMARY_ACTION).isEnabled());
        driver.findElement(PRIMARY_ACTION).click();
    }

    /**
     * Taps an option and makes sure it is chosen.
     *
     * <p>On a low screen the last options start below the visible part.
     * A tap right after a screen opened was seen to get lost, so an option that stays unchosen is tapped again, and the run says so.
     */
    private void tapOption(int index) {
        By option = AppiumBy.id("onboarding.option." + index);
        for (int swipe = 0; swipe < MOST_SWIPES && !isVisible(option); swipe++) {
            swipeUp();
        }
        for (int tap = 1; tap <= MOST_TAPS; tap++) {
            driver.findElement(option).click();
            if (becomesChosen(option)) return;
            System.err.println("Tap " + tap + " on option " + index + " of " + previous + " chose nothing");
        }
        throw new AssertionError("Option " + index + " of " + previous + " cannot be chosen");
    }

    private boolean becomesChosen(By option) {
        try {
            waitUntil("the option is chosen", REACTION, () -> platform.isChosen(driver.findElement(option)));
            return true;
        } catch (TimeoutException error) {
            return false;
        }
    }

    private void swipeUp() {
        Dimension window = driver.manage().window().getSize();
        int x = window.width / 2;
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        driver.perform(List.of(new Sequence(finger, 0)
                .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), x, window.height * 6 / 10))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerMove(Duration.ofMillis(400), PointerInput.Origin.viewport(), x, window.height * 4 / 10))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()))));
    }

    private static By title(Screen screen) {
        return AppiumBy.id(screen.identifier);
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
                .until(ignored -> condition.getAsBoolean());
    }
}
