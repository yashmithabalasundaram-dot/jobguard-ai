import os

API_BASE_URL = os.getenv("JOBGUARD_API_BASE_URL", "http://127.0.0.1/jobguard_ai/backend/api")
ANDROID_PACKAGE = os.getenv("JOBGUARD_ANDROID_PACKAGE", "com.jobguardai.jobguardai")
ANDROID_ACTIVITY = os.getenv("JOBGUARD_ANDROID_ACTIVITY", ".MainActivity")
ADB_PATH = os.getenv("ADB_PATH", "adb")

APPIUM_CAPABILITIES = {
    "platformName": "Android",
    "automationName": "UiAutomator2",
    "appPackage": ANDROID_PACKAGE,
    "appActivity": ANDROID_ACTIVITY,
    "noReset": False,
    "newCommandTimeout": 120,
}
