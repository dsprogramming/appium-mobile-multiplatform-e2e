import sys
from collections.abc import Callable

from appium.webdriver.webdriver import WebDriver
from selenium.common.exceptions import StaleElementReferenceException, TimeoutException
from selenium.webdriver.common.action_chains import ActionChains
from selenium.webdriver.common.actions.action_builder import ActionBuilder
from selenium.webdriver.common.actions.interaction import POINTER_TOUCH
from selenium.webdriver.common.actions.pointer_input import PointerInput
from selenium.webdriver.support.ui import WebDriverWait

from routeready.launch import Launch
from routeready.platform import Locator, Platform
from routeready.screen import Screen

PATIENCE = 60
REACTION = 3
MOST_SWIPES = 12
MOST_TRIES = 3


class CourierApp:
    """What a courier can do in the app and see on the screen.

    Every element is found by an identifier that all platforms share, so this class is the same for each of them.
    """

    def __init__(self, platform: Platform) -> None:
        self._platform = platform
        self._previous: Screen | None = None
        self._primary_action = platform.by_identifier("onboarding.primaryAction")
        self._secondary_action = platform.by_identifier("onboarding.secondaryAction")
        self._estimate = platform.by_identifier("onboarding.capacityEstimate")
        self.driver: WebDriver | None = None

    # What a courier does.

    def open(self, launch: Launch = Launch()) -> None:
        self.driver = self._platform.open(launch)
        self.expect(Screen.WELCOME)

    def close(self) -> None:
        if self.driver:
            self._platform.close(self.driver)

    def start_planning(self) -> None:
        self.expect(Screen.WELCOME)
        self._tap_primary_action()

    def choose_transport(self, index: int) -> None:
        self.expect(Screen.TRANSPORT_MODE)
        self.tap_option(index)
        self._tap_primary_action()

    def confirm_equipment(self, items: int) -> None:
        self.expect(Screen.EQUIPMENT_READINESS)
        for index in range(items):
            self.tap_option(index)
        self._tap_primary_action()

    def change_transport(self) -> None:
        self.expect(Screen.EQUIPMENT_READINESS)
        self.driver.find_element(*self._secondary_action).click()

    def choose_service_area(self, index: int) -> None:
        self.expect(Screen.SERVICE_AREA)
        self.tap_option(index)
        self._tap_primary_action()

    def enter_weekly_hours(self, hours: str) -> None:
        """Replaces what the field already holds, and continues."""
        self.type_weekly_hours(hours)
        self._tap_primary_action()

    def type_weekly_hours(self, hours: str) -> None:
        self.expect(Screen.WEEKLY_HOURS)
        for attempt in range(1, MOST_TRIES + 1):
            field = self.driver.find_element(*self._platform.text_field)
            field.click()
            field.clear()
            field.send_keys(hours)
            if self._happens(f"the field holds {hours}", lambda: self._entered_hours() == hours):
                self._platform.finish_typing(self.driver)
                return
            # Text typed right after the field was cleared was seen to join the old one, so it is typed again, and the run says so.
            print(f"Attempt {attempt} to type {hours} left {self._entered_hours()} in the field", file=sys.__stderr__)
        raise AssertionError(f"The field does not take {hours}")

    def continue_to_next_step(self) -> None:
        self._tap_primary_action()

    def finish_setup(self) -> None:
        self.expect(Screen.CAPACITY_SUMMARY)
        self._tap_primary_action()

    def start_over(self) -> None:
        self.expect(Screen.CAPACITY_SUMMARY)
        self.driver.find_element(*self._secondary_action).click()

    def plan_another_week(self) -> None:
        self.expect(Screen.SETUP_COMPLETE)
        self._tap_primary_action()

    def go_back(self) -> None:
        """The Back button of the navigation bar on iOS, the system Back on Android, and Back of the browser on the web."""
        self.driver.back()

    def turn_the_device(self, orientation: str) -> None:
        """An iPhone keeps the app upright, while an Android phone and a browser rearrange the screen."""
        self._platform.turn(self.driver, orientation)

    def tap_option(self, index: int) -> None:
        """Selects or confirms one option without leaving the step."""
        option = self._option(index)
        assert self._scroll_to_option(index), f"Option {index} of {self._previous} cannot be scrolled into view"
        for tap in range(1, MOST_TRIES + 1):
            self.driver.find_element(*option).click()
            if self._becomes_chosen(option):
                return
            # A tap right after a screen opened was seen to get lost, so it is repeated, and the run says so.
            print(f"Tap {tap} on option {index} of {self._previous} chose nothing", file=sys.__stderr__)
        raise AssertionError(f"Option {index} of {self._previous} cannot be chosen")

    # What a courier should see.

    def expect(self, screen: Screen) -> None:
        """Waits until this screen is the only one, because two screens share identifiers while one replaces the other.

        A screen that is already open is not looked for again: its title may have been scrolled away.
        """
        left = self._previous
        if screen is left:
            return
        self._wait_until(f"the {screen} screen is open", lambda: self._is_visible(self._title(screen)))
        if left:
            self._wait_until(f"the {left} screen is gone", lambda: not self._is_visible(self._title(left)))
        self._previous = screen

    def expect_continue_available(self) -> None:
        self._wait_until(f"Continue is available on {self._previous}", self._can_continue)

    def expect_continue_unavailable(self, reason: str) -> None:
        assert not self._can_continue(), f"Continue should not be available: {reason}"

    def expect_estimated_stops(self, stops: int) -> None:
        """The summary and the completion screen both show an estimate, for example "48 stops", so it is read only when one is left."""
        self._wait_until("there is one estimate", lambda: len(self.driver.find_elements(*self._estimate)) == 1)
        estimate = self.driver.find_element(*self._estimate).text
        assert int(estimate.split()[0]) == stops, f"The estimate on {self._previous}"

    def expect_entered_hours(self, hours: str) -> None:
        self.expect(Screen.WEEKLY_HOURS)
        self._wait_until(f"the field holds {hours}", lambda: self._entered_hours() == hours)

    def expect_every_option_can_be_scrolled_to(self, options: int) -> None:
        """Goes through the whole list and back, so neither end can be out of reach, with Continue staying where it is."""
        for index in [*range(options), 0]:
            assert self._scroll_to_option(index), f"Option {index} of {self._previous} cannot be scrolled into view"
            self.expect_continue_within_reach()

    def expect_continue_within_reach(self) -> None:
        assert self._is_visible(self._primary_action), f"Continue is out of reach on {self._previous}"

    def expect_no_way_back_to_the_plan(self) -> None:
        """Going back from the finished plan leaves it finished on iOS and the web and leaves the app on Android, and never reopens the flow."""
        self.go_back()
        reopened = self._happens("the plan is open again", lambda: self._is_visible(self._title(Screen.CAPACITY_SUMMARY)))
        assert not reopened, "Back reopened the plan after it was finished"

    # How it is done.

    def _can_continue(self) -> bool:
        return self.driver.find_element(*self._primary_action).is_enabled()

    def _tap_primary_action(self) -> None:
        self.expect_continue_available()
        self.driver.find_element(*self._primary_action).click()

    def _becomes_chosen(self, option: Locator) -> bool:
        return self._happens("the option is chosen", lambda: self._platform.is_chosen(self.driver.find_element(*option)))

    def _scroll_to_option(self, index: int) -> bool:
        """Swipes towards the option until its middle is above the action, which stays at the bottom while the list scrolls."""
        for _ in range(MOST_SWIPES + 1):
            if self._is_within_reach(self._option(index)):
                return True
            is_above = index == 0 or self._is_within_reach(self._option(index + 1))
            self._swipe(*((0.4, 0.6) if is_above else (0.6, 0.4)))
        return False

    def _is_within_reach(self, option: Locator) -> bool:
        bottom = self.driver.find_element(*self._primary_action).rect["y"]
        frames = [element.rect for element in self.driver.find_elements(*option) if element.is_displayed()]
        return any(frame["y"] + frame["height"] / 2 < bottom for frame in frames)

    def _swipe(self, start: float, end: float) -> None:
        """Drags one finger between two heights, given as shares of the window, and holds it at the end so the list does not glide on."""
        window = self.driver.get_window_size()
        x = window["width"] // 2
        gesture = ActionChains(self.driver)
        gesture.w3c_actions = ActionBuilder(self.driver, mouse=PointerInput(POINTER_TOUCH, "finger"), duration=400)
        finger = gesture.w3c_actions.pointer_action
        finger.move_to_location(x, int(window["height"] * start))
        finger.pointer_down()
        finger.move_to_location(x, int(window["height"] * end))
        finger.pause(0.2)
        finger.pointer_up()
        gesture.perform()

    def _is_visible(self, locator: Locator) -> bool:
        return any(element.is_displayed() for element in self.driver.find_elements(*locator))

    def _happens(self, what: str, condition: Callable[[], bool]) -> bool:
        try:
            self._wait_until(what, condition, REACTION)
            return True
        except TimeoutException:
            return False

    def _wait_until(self, what: str, condition: Callable[[], bool], timeout: float = PATIENCE) -> None:
        wait = WebDriverWait(self.driver, timeout, poll_frequency=0.2, ignored_exceptions=[StaleElementReferenceException])
        wait.until(lambda _: condition(), f"Waited until {what}")

    def _entered_hours(self) -> str:
        return self._platform.entered_text(self.driver.find_element(*self._platform.text_field))

    def _title(self, screen: Screen) -> Locator:
        return self._platform.by_identifier(screen.identifier)

    def _option(self, index: int) -> Locator:
        return self._platform.by_identifier(f"onboarding.option.{index}")
