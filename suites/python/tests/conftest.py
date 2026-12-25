import pytest

from routeready.courier_app import CourierApp
from routeready.launch import ROOT
from routeready.platform import current_platform


@pytest.hookimpl(wrapper=True)
def pytest_runtest_makereport(item, call):
    report = yield
    if report.when == "call":
        item.failed = report.failed
    return report


@pytest.fixture
def app(request):
    """The app, which a scenario opens when it has said how, and which is closed afterwards."""
    platform = current_platform()
    app = CourierApp(platform)
    yield app
    try:
        if getattr(request.node, "failed", False) and app.driver:
            _keep_last_screen(app, f"python-{platform.name}-{request.node.name}")
    finally:
        app.close()


def _keep_last_screen(app: CourierApp, name: str) -> None:
    """A failed scenario leaves the last screen and its element tree in `build/failures`."""
    folder = ROOT / "build" / "failures"
    folder.mkdir(parents=True, exist_ok=True)
    (folder / f"{name}.png").write_bytes(app.driver.get_screenshot_as_png())
    (folder / f"{name}.xml").write_text(app.driver.page_source, encoding="utf-8")
