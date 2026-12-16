"""
JobGuard AI - Website Integration & Availability Test Suite
Verifies Vite frontend server, SPA routing entry, and shared API sync endpoints used by web-app.
"""

import os
import time
import tempfile
import pytest
import requests

WEB_BASE_URL = os.getenv("WEB_BASE_URL", "http://localhost:5173")
API_BASE_URL = os.getenv("JOBGUARD_API_BASE_URL", "http://127.0.0.1/jobguard_ai/backend/api")


def test_web_001_vite_frontend_serves_html():
    try:
        res = requests.get(WEB_BASE_URL, timeout=5)
    except requests.RequestException:
        pytest.skip("Website dev server is not running on WEB_BASE_URL")
    assert res.status_code == 200
    assert "<!doctype html>" in res.text.lower() or "<div id=\"root\">" in res.text


def test_web_002_register_login_and_vault_sync():
    ts = int(time.time())
    email = f"web_qa_{ts}@example.com"
    password = f"WebQa#{ts}!"
    phone = f"9{((ts + 99) % 1000000000):09d}"
    reg = requests.post(
        f"{API_BASE_URL}/auth/register.php",
        json={"full_name": "Web QA User", "email": email, "phone": phone, "password": password},
        timeout=10,
    )
    assert reg.status_code == 201

    login = requests.post(
        f"{API_BASE_URL}/auth/login.php",
        json={"email": email, "password": password},
        timeout=10,
    )
    assert login.status_code == 200
    token = login.json()["data"]["token"]
    headers = {"Authorization": f"Bearer {token}"}

    pdf_bytes = b"%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n"
    with tempfile.NamedTemporaryFile(suffix=".pdf", delete=False) as tf:
        tf.write(pdf_bytes)
        tmp_path = tf.name
    try:
        with open(tmp_path, "rb") as fh:
            up = requests.post(
                f"{API_BASE_URL}/vault/upload.php",
                headers=headers,
                files={"file": ("WebPayslip.pdf", fh, "application/pdf")},
                data={"title": "Web Payslip", "category": "Payslip"},
                timeout=10,
            )
        assert up.status_code == 201
        doc_id = up.json()["data"]["id"]

        lst = requests.get(f"{API_BASE_URL}/vault/list.php", headers=headers, timeout=10)
        assert lst.status_code == 200
        assert any(d["id"] == doc_id for d in lst.json()["data"])

        dlt = requests.post(f"{API_BASE_URL}/vault/delete.php", headers=headers, json={"id": doc_id}, timeout=10)
        assert dlt.status_code == 200
    finally:
        if os.path.exists(tmp_path):
            os.remove(tmp_path)
