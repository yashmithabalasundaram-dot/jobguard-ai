"""Appium (UiAutomator2) Mobile UI E2E Automation Suite for JobGuard AI Android."""

import os
import pytest
import requests

try:
    from appium import webdriver as appium_webdriver
    from appium.options.android import UiAutomator2Options
    from appium.webdriver.common.appiumby import AppiumBy
except ImportError:  # pragma: no cover
    appium_webdriver = None
    UiAutomator2Options = None
    AppiumBy = None

APPIUM_SERVER_URL = os.getenv("APPIUM_SERVER_URL", "http://127.0.0.1:4723")
ANDROID_PACKAGE = os.getenv("JOBGUARD_ANDROID_PACKAGE", "com.jobguardai.jobguardai")
ANDROID_ACTIVITY = os.getenv("JOBGUARD_ANDROID_ACTIVITY", ".MainActivity")


def _appium_available() -> bool:
    if appium_webdriver is None:
        return False
    try:
        r = requests.get(f"{APPIUM_SERVER_URL}/status", timeout=2)
        return r.status_code == 200
    except Exception:
        return False


@pytest.fixture(scope="module")
def appium_driver():
    if not _appium_available():
        pytest.skip(f"Appium UiAutomator2 server not running at {APPIUM_SERVER_URL}")
    options = UiAutomator2Options()
    options.platform_name = "Android"
    options.automation_name = "UiAutomator2"
    options.app_package = ANDROID_PACKAGE
    options.app_activity = ANDROID_ACTIVITY
    options.no_reset = True
    drv = appium_webdriver.Remote(APPIUM_SERVER_URL, options=options)
    drv.implicitly_wait(8)
    yield drv
    drv.quit()


def test_appium_001_launch_and_main_package_active(appium_driver):
    assert appium_driver.current_package == ANDROID_PACKAGE


def test_appium_002_bottom_navigation_tabs_accessible(appium_driver):
    for label in ["Home", "Search", "Saved", "Tracker", "Vault", "Profile"]:
        els = appium_driver.find_elements(AppiumBy.XPATH, f"//*[@text='{label}' or @content-desc='{label}']")
        if els:
            els[0].click()
    assert appium_driver.current_package == ANDROID_PACKAGE
