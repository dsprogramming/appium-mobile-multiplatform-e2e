"""Everything that differs between the platforms; screens and scenarios know nothing about it."""

import json
import os
from abc import ABC, abstractmethod
from base64 import b64encode

from appium import webdriver
from appium.options.common import AppiumOptions
from appium.webdriver.client_config import AppiumClientConfig
from appium.webdriver.common.appiumby import AppiumBy
from appium.webdriver.webdriver import WebDriver
from appium.webdriver.webelement import WebElement
from selenium.common.exceptions import WebDriverException

from routeready.launch import ROOT, Launch

Locator = tuple[str, str]

# The first session on a simulator builds WebDriverAgent, which takes minutes.
LONGEST_REQUEST = 600


class Platform(ABC):
    name: str
    # The only text field of the app has no identifier on any platform, so its type finds it.
    text_field: Locator

    def open(self, launch: Launch) -> WebDriver:
        """Opens a fresh app with no earlier answers."""
        return self._connect(self._session(), launch)

    def _session(self) -> dict:
        """The Appium server and the device of this run, which `shared/server/session.mjs` has written for every language."""
        file = ROOT / "build" / f"session-{self.name}.json"
        if not file.exists():
            raise RuntimeError(f"No {file}: start the suite with ./e2e")
        return json.loads(file.read_text(encoding="utf-8"))

    def _connect(self, session: dict, launch: Launch) -> WebDriver:
        options = AppiumOptions().load_capabilities({**session["capabilities"], **self.launch_capabilities(launch)})
        return webdriver.Remote(options=options, client_config=AppiumClientConfig(session["url"], timeout=LONGEST_REQUEST))

    def close(self, driver: WebDriver) -> None:
        """Leaves the device as it was before `open`."""
        driver.quit()

    def turn(self, driver: WebDriver, orientation: str) -> None:
        driver.orientation = orientation

    def by_identifier(self, identifier: str) -> Locator:
        """Every platform has the same identifiers, and its own place for them."""
        return (AppiumBy.ID, identifier)

    def entered_text(self, field: WebElement) -> str:
        return field.text

    @abstractmethod
    def launch_capabilities(self, launch: Launch) -> dict: ...

    @abstractmethod
    def is_chosen(self, option: WebElement) -> bool: ...

    @abstractmethod
    def finish_typing(self, driver: WebDriver) -> None: ...


class Ios(Platform):
    name = "ios"
    text_field = (AppiumBy.CLASS_NAME, "XCUIElementTypeTextField")

    def launch_capabilities(self, launch: Launch) -> dict:
        """A debug build reads the configuration and the animation switch from its environment."""
        environment = {"ROUTEREADY_ANIMATIONS": "off"}
        if launch.flow_json:
            environment["ROUTEREADY_RESOURCE_FLOW"] = launch.flow_json
        if launch.config_json:
            environment["ROUTEREADY_RESOURCE_CONFIG"] = launch.config_json
        text_size = ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXL"]
        return {"appium:processArguments": {"args": text_size if launch.large_text else [], "env": environment}}

    def is_chosen(self, option: WebElement) -> bool:
        return option.is_selected()

    def turn(self, driver: WebDriver, orientation: str) -> None:
        """An iPhone keeps the app upright and reports that as an error, while an iPad turns it."""
        try:
            super().turn(driver, orientation)
        except WebDriverException as error:
            if "Unable To Rotate Device" not in str(error):
                raise

    def finish_typing(self, driver: WebDriver) -> None:
        """The action stays above the keyboard, so there is nothing to hide."""


class Android(Platform):
    name = "android"
    text_field = (AppiumBy.CLASS_NAME, "android.widget.EditText")

    def __init__(self) -> None:
        self._earlier_font_scale: str | None = None

    def open(self, launch: Launch) -> WebDriver:
        driver = super().open(launch)
        # The size belongs to the device and not to the app, so it is put back in close.
        if launch.large_text:
            self._earlier_font_scale = self._settings(driver, "get", "system", "font_scale")
            self._settings(driver, "put", "system", "font_scale", "2.0")
        return driver

    def close(self, driver: WebDriver) -> None:
        if self._earlier_font_scale is not None:
            # A device on which nobody has changed the size has no value yet.
            earlier = "1.0" if self._earlier_font_scale == "null" else self._earlier_font_scale
            self._settings(driver, "put", "system", "font_scale", earlier)
        super().close(driver)

    @staticmethod
    def _settings(driver: WebDriver, *arguments: str) -> str:
        return driver.execute_script("mobile: shell", {"command": "settings", "args": list(arguments)}).strip()

    def launch_capabilities(self, launch: Launch) -> dict:
        """A debug build reads the configuration from the extras of its intent, in Base64."""
        extras = {"routeready.flow": launch.flow_json, "routeready.config": launch.config_json}
        arguments = [f"--es {name} {b64encode(text.encode()).decode()}" for name, text in extras.items() if text]
        return {"appium:optionalIntentArguments": " ".join(arguments)}

    def is_chosen(self, option: WebElement) -> bool:
        """One of several is a radio button, which is selected; one of many is a checkbox, which is checked."""
        return "true" in (option.get_attribute("selected"), option.get_attribute("checked"))

    def finish_typing(self, driver: WebDriver) -> None:
        driver.hide_keyboard()


class Web(Platform):
    name = "web"
    text_field = (AppiumBy.CSS_SELECTOR, "input[type=text]")

    def _connect(self, session: dict, launch: Launch) -> WebDriver:
        """The server of the page sends the configuration that its address names, as `shared/server/site.mjs` says."""
        driver = super()._connect(session, launch)
        driver.get(f"{session['page']}/{launch.flow or 'bundled'}/{launch.config or 'bundled'}/")
        return driver

    def launch_capabilities(self, launch: Launch) -> dict:
        """The size of the text is a setting of the browser, which is 16 pixels until a person changes it."""
        chrome = self._session()["capabilities"]["goog:chromeOptions"]
        return {"goog:chromeOptions": {**chrome, "prefs": {"webkit.webprefs.default_font_size": 32 if launch.large_text else 16}}}

    def by_identifier(self, identifier: str) -> Locator:
        return (AppiumBy.CSS_SELECTOR, f'[data-testid="{identifier}"]')

    def is_chosen(self, option: WebElement) -> bool:
        """An option is a label around the radio button or the checkbox that holds the state."""
        return option.find_element(AppiumBy.TAG_NAME, "input").is_selected()

    def entered_text(self, field: WebElement) -> str:
        return field.get_property("value")

    def turn(self, driver: WebDriver, orientation: str) -> None:
        """A window has no orientation, so its width and height change places."""
        size = driver.get_window_size()
        short, long = sorted((size["width"], size["height"]))
        driver.set_window_size(*((long, short) if orientation == "LANDSCAPE" else (short, long)))

    def finish_typing(self, driver: WebDriver) -> None:
        """A computer has no keyboard on the screen, so there is nothing to hide."""


def current_platform() -> Platform:
    """The platform of this run, which `scripts/run.sh` passes in the environment."""
    return {"ios": Ios, "android": Android, "web": Web}[os.environ.get("E2E_PLATFORM", "ios")]()
