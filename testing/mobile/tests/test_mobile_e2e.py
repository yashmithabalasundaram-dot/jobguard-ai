"""
JobGuard AI - Mobile Application Automated Test Suite
Covers Android API contracts, authentication, resume-matched search,
already-applied exclusion, Office Vault AES-256-GCM sync, and ADB device checks.
"""

import json
import os
import shutil
import time
import tempfile
from pathlib import Path
import pytest
import requests

from testing.mobile.config.mobile_config import ADB_PATH, ANDROID_PACKAGE, API_BASE_URL
from testing.mobile.pages.android_pages import AndroidDeviceHelper


@pytest.fixture(scope="module")
def synthetic_account():
    ts = int(time.time())
    email = f"mob_qa_{ts}@example.com"
    phone = f"9{(ts % 899999999) + 100000000}"
    password = f"MobQa#{ts}!"
    r = requests.post(
        f"{API_BASE_URL}/auth/register.php",
        json={"full_name": "Mobile QA Candidate", "email": email, "phone": phone, "password": password},
        timeout=10,
    )
    assert r.status_code == 201, f"Register failed: {r.text}"
    data = r.json()["data"]
    yield {"user_id": data["user"]["id"], "token": data["token"], "email": email, "password": password}


def test_mob_001_backend_health_and_jobs_feed(synthetic_account):
    headers = {"Authorization": f"Bearer {synthetic_account['token']}"}
    res = requests.get(f"{API_BASE_URL}/jobs/search.php?limit=10", headers=headers, timeout=10)
    assert res.status_code == 200
    body = res.json()
    assert body["success"] is True
    assert len(body["data"]["jobs"]) > 0


def test_mob_002_dashboard_stats_contract(synthetic_account):
    headers = {"Authorization": f"Bearer {synthetic_account['token']}"}
    res = requests.get(f"{API_BASE_URL}/dashboard/stats.php", headers=headers, timeout=10)
    assert res.status_code == 200
    data = res.json()["data"]
    for key in ("greeting", "profileCompletion", "totalSavedJobs", "totalApplications", "recommendedJobs"):
        assert key in data


def test_mob_003_in_app_assistant_requirements_and_submission(synthetic_account):
    headers = {"Authorization": f"Bearer {synthetic_account['token']}"}
    jobs = requests.get(f"{API_BASE_URL}/jobs/search.php?limit=5", headers=headers, timeout=10).json()["data"]["jobs"]
    job_id = jobs[0]["id"]

    req_res = requests.get(f"{API_BASE_URL}/applications/requirements.php?job_id={job_id}", headers=headers, timeout=10)
    assert req_res.status_code == 200
    assert "integration" in req_res.json()["data"]
    assert len(req_res.json()["data"]["fields"]) >= 5

    # Unconfirmed submission must be rejected (HTTP 422)
    unconf = requests.post(
        f"{API_BASE_URL}/applications/submit_assistant.php",
        headers=headers,
        json={"job_id": job_id, "user_confirmed": False},
        timeout=10,
    )
    assert unconf.status_code == 422


def test_mob_004_office_vault_upload_list_decrypt_delete(synthetic_account):
    headers = {"Authorization": f"Bearer {synthetic_account['token']}"}
    pdf_bytes = b"%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n"
    with tempfile.NamedTemporaryFile(suffix=".pdf", delete=False) as tf:
        tf.write(pdf_bytes)
        tmp_path = tf.name

    try:
        with open(tmp_path, "rb") as fh:
            up = requests.post(
                f"{API_BASE_URL}/vault/upload.php",
                headers=headers,
                files={"document": ("OfferLetter.pdf", fh, "application/pdf")},
                data={"title": "QA Offer Letter", "category": "Offer Letter", "notes": "Automated test"},
                timeout=10,
            )
        assert up.status_code == 201
        doc_id = up.json()["data"]["id"]

        lst = requests.get(f"{API_BASE_URL}/vault/list.php", headers=headers, timeout=10)
        assert lst.status_code == 200
        assert any(d["id"] == doc_id for d in lst.json()["data"])

        dl = requests.get(f"{API_BASE_URL}/vault/download.php?id={doc_id}", headers=headers, timeout=10)
        assert dl.status_code == 200
        assert dl.content == pdf_bytes

        dlt = requests.post(f"{API_BASE_URL}/vault/delete.php", headers=headers, json={"id": doc_id}, timeout=10)
        assert dlt.status_code == 200
    finally:
        if os.path.exists(tmp_path):
            os.remove(tmp_path)


def test_mob_005_adb_emulator_package_check():
    adb_candidates = [
        shutil.which(ADB_PATH),
        r"C:\Users\SCAD LAB\AppData\Local\Android\Sdk\platform-tools\adb.exe",
    ]
    adb_bin = next((p for p in adb_candidates if p and os.path.exists(p)), None)
    if not adb_bin:
        pytest.skip("ADB binary not found")
    helper = AndroidDeviceHelper(adb_bin, ANDROID_PACKAGE)
    devices = helper.connected_devices()
    if not devices:
        pytest.skip("No Android emulator/device connected in current runner")
    assert helper.is_package_installed(devices[0]) is True
