"""Everything that differs between the two platforms; screens and scenarios know nothing about it."""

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
    # The only text field of the app has no identifier on either platform, so its type finds it.
    text_field: Locator

    def open(self, launch: Launch) -> WebDriver:
        """Installs the app on the device and opens it with no earlier answers."""
        file = ROOT / "build" / f"session-{self.name}.json"
        if not file.exists():
            raise RuntimeError(f"No {file}: start the suite with ./e2e")
        session = json.loads(file.read_text(encoding="utf-8"))
        options = AppiumOptions().load_capabilities({**session["capabilities"], **self.launch_capabilities(launch)})
        return webdriver.Remote(options=options, client_config=AppiumClientConfig(session["url"], timeout=LONGEST_REQUEST))

    def close(self, driver: WebDriver) -> None:
        """Leaves the device as it was before `open`."""
        driver.quit()

    def turn(self, driver: WebDriver, orientation: str) -> None:
        driver.orientation = orientation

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


def current_platform() -> Platform:
    """The platform of this run, which `scripts/run.sh` passes in the environment."""
    return {"ios": Ios, "android": Android}[os.environ.get("E2E_PLATFORM", "ios")]()
