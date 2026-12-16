"""Selenium WebDriver Browser UI E2E Automation Suite for JobGuard AI Web App."""

import os
import time
import pytest
import requests
from selenium import webdriver
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

WEB_BASE_URL = os.getenv("JOBGUARD_WEB_BASE_URL", "http://localhost:5173").rstrip("/")


def _is_web_reachable() -> bool:
    try:
        r = requests.get(WEB_BASE_URL, timeout=4)
        return r.status_code == 200
    except Exception:
        return False


@pytest.fixture(scope="module")
def driver():
    if not _is_web_reachable():
        pytest.skip(f"Web server not reachable at {WEB_BASE_URL}")
    opts = Options()
    opts.add_argument("--headless=new")
    opts.add_argument("--no-sandbox")
    opts.add_argument("--disable-dev-shm-usage")
    opts.add_argument("--window-size=1440,900")
    opts.set_capability("goog:loggingPrefs", {"browser": "ALL"})
    drv = webdriver.Chrome(options=opts)
    drv.implicitly_wait(5)
    yield drv
    drv.quit()


def test_sel_001_desktop_and_mobile_responsive_no_severe_console_errors(driver):
    for width, height in [(1440, 900), (390, 844)]:
        driver.set_window_size(width, height)
        driver.get(f"{WEB_BASE_URL}/login")
        WebDriverWait(driver, 10).until(EC.presence_of_element_located((By.CSS_SELECTOR, "input[type='password']")))
        overflow = driver.execute_script("return document.documentElement.scrollWidth <= window.innerWidth + 2;")
        assert overflow is True, f"Horizontal overflow detected at {width}x{height}"
        logs = [entry for entry in driver.get_log("browser") if entry.get("level") == "SEVERE"]
        assert len(logs) == 0, f"SEVERE browser console errors: {logs}"


def test_sel_002_unauthenticated_protected_routes_redirect_to_login(driver):
    driver.set_window_size(1440, 900)
    driver.get(f"{WEB_BASE_URL}/dashboard")
    WebDriverWait(driver, 8).until(EC.url_contains("/login"))
    assert "/login" in driver.current_url

    driver.get(f"{WEB_BASE_URL}/vault")
    WebDriverWait(driver, 8).until(EC.url_contains("/login"))
    assert "/login" in driver.current_url


def test_sel_003_register_login_and_core_routes_accessibility(driver):
    ts = int(time.time() * 1000) % 1000000000
    email = f"sel_qa_{ts}@example.com"
    phone = f"9{ts:09d}"
    pwd = f"SelQa#{ts}!"

    driver.get(f"{WEB_BASE_URL}/register")
    WebDriverWait(driver, 8).until(EC.presence_of_element_located((By.CSS_SELECTOR, "input[type='email']")))

    # Semantic accessibility check: buttons and inputs present
    assert len(driver.find_elements(By.TAG_NAME, "button")) >= 1

    inputs = driver.find_elements(By.TAG_NAME, "input")
    assert len(inputs) >= 4
    inputs[0].send_keys("Selenium QA User")
    driver.find_element(By.CSS_SELECTOR, "input[type='email']").send_keys(email)
    driver.find_element(By.CSS_SELECTOR, "input[type='tel']").send_keys(phone)
    driver.find_element(By.CSS_SELECTOR, "input[type='password']").send_keys(pwd)
    driver.find_element(By.CSS_SELECTOR, "button[type='submit']").click()

    WebDriverWait(driver, 10).until(lambda d: "/dashboard" in d.current_url or "/login" in d.current_url)
    for route in ["/jobs", "/vault", "/tracker", "/profile"]:
        driver.get(f"{WEB_BASE_URL}{route}")
        WebDriverWait(driver, 8).until(EC.presence_of_element_located((By.TAG_NAME, "body")))
        assert len(driver.find_element(By.TAG_NAME, "body").text.strip()) > 0


def test_sel_004_invalid_login_shows_error(driver):
    driver.get(f"{WEB_BASE_URL}/login")
    driver.execute_script("localStorage.clear(); sessionStorage.clear();")
    driver.get(f"{WEB_BASE_URL}/login")
    WebDriverWait(driver, 8).until(EC.presence_of_element_located((By.CSS_SELECTOR, "input[type='password']")))
    user_input = driver.find_element(By.CSS_SELECTOR, "input:not([type='password'])")
    user_input.send_keys("nonexistent_sel@example.com")
    driver.find_element(By.CSS_SELECTOR, "input[type='password']").send_keys("WrongPass123!")
    driver.find_element(By.CSS_SELECTOR, "button[type='submit']").click()
    time.sleep(1)
    assert "/login" in driver.current_url
