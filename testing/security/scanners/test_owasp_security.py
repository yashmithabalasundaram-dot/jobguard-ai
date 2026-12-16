"""
JobGuard AI - Safe OWASP API & Static Security Verification Suite
Tests only local/staging endpoints owned by the project with synthetic accounts.
"""

import os
import re
import time
import tempfile
from pathlib import Path
import pytest
import requests

API_BASE_URL = os.getenv("JOBGUARD_API_BASE_URL", "http://127.0.0.1/jobguard_ai/backend/api")
REPO_ROOT = Path(__file__).resolve().parents[3]


@pytest.fixture(scope="module")
def two_users():
    ts = int(time.time())
    users = []
    for idx in (1, 2):
        email = f"sec_user{idx}_{ts}@example.com"
        pwd = f"SecTest#{ts}{idx}!"
        phone = f"9{((ts + idx * 17) % 1000000000):09d}"
        r = requests.post(
            f"{API_BASE_URL}/auth/register.php",
            json={"full_name": f"Sec User {idx}", "email": email, "phone": phone, "password": pwd},
            timeout=10,
        )
        assert r.status_code == 201
        d = r.json()["data"]
        users.append({"id": d["user"]["id"], "token": d["token"], "email": email, "password": pwd})
    yield users[0], users[1]


def test_sec_001_unauthenticated_access_blocked():
    protected = [
        ("GET", "/dashboard/stats.php"),
        ("GET", "/vault/list.php"),
        ("GET", "/applications/list.php"),
        ("GET", "/profile/get.php"),
        ("GET", "/notifications/list.php"),
    ]
    for method, ep in protected:
        res = requests.request(method, f"{API_BASE_URL}{ep}", timeout=8)
        assert res.status_code == 401, f"{ep} allowed unauthenticated access: {res.status_code}"


def test_sec_002_idor_vault_and_application_isolation(two_users):
    u1, u2 = two_users
    h1 = {"Authorization": f"Bearer {u1['token']}"}
    h2 = {"Authorization": f"Bearer {u2['token']}"}

    pdf_bytes = b"%PDF-1.4\n%IDORTest\n%%EOF\n"
    with tempfile.NamedTemporaryFile(suffix=".pdf", delete=False) as tf:
        tf.write(pdf_bytes)
        tmp = tf.name
    try:
        with open(tmp, "rb") as fh:
            up = requests.post(
                f"{API_BASE_URL}/vault/upload.php",
                headers=h1,
                files={"document": ("SecretOffer.pdf", fh, "application/pdf")},
                data={"title": "User1 Secret", "category": "Offer Letter"},
                timeout=10,
            )
        assert up.status_code == 201
        doc_id = up.json()["data"]["id"]

        # User 2 cannot read, download, update, or delete User 1's document
        assert requests.get(f"{API_BASE_URL}/vault/detail.php?id={doc_id}", headers=h2, timeout=8).status_code == 404
        assert requests.get(f"{API_BASE_URL}/vault/download.php?id={doc_id}", headers=h2, timeout=8).status_code == 404
        assert requests.post(f"{API_BASE_URL}/vault/update.php", headers=h2, json={"id": doc_id, "title": "Hacked"}, timeout=8).status_code == 404
        assert requests.post(f"{API_BASE_URL}/vault/delete.php", headers=h2, json={"id": doc_id}, timeout=8).status_code == 404

        # Cleanup as User 1
        assert requests.post(f"{API_BASE_URL}/vault/delete.php", headers=h1, json={"id": doc_id}, timeout=8).status_code == 200
    finally:
        if os.path.exists(tmp):
            os.remove(tmp)


def test_sec_003_sqli_login_and_search_parameterized():
    sqli = "' OR 1=1 --"
    res = requests.post(
        f"{API_BASE_URL}/auth/login.php",
        json={"email": sqli, "password": "wrong"},
        timeout=8,
    )
    assert res.status_code == 401
    sres = requests.get(f"{API_BASE_URL}/jobs/search.php", params={"q": sqli}, timeout=8)
    assert sres.status_code == 200
    assert sres.json()["success"] is True


def test_sec_004_malicious_file_upload_rejected(two_users):
    u1, _ = two_users
    h1 = {"Authorization": f"Bearer {u1['token']}"}
    with tempfile.NamedTemporaryFile(suffix=".php", delete=False) as tf:
        tf.write(b"<?php echo 'pwned'; ?>")
        bad_php = tf.name
    try:
        with open(bad_php, "rb") as fh:
            res = requests.post(
                f"{API_BASE_URL}/vault/upload.php",
                headers=h1,
                files={"document": ("shell.php", fh, "application/x-php")},
                data={"title": "Shell", "category": "Other Documents"},
                timeout=8,
            )
        assert res.status_code == 422
    finally:
        if os.path.exists(bad_php):
            os.remove(bad_php)


def test_sec_005_vault_storage_not_publicly_accessible(two_users):
    u1, _ = two_users
    # Direct access to .htaccess-protected vault folder must be denied (403)
    res = requests.get(f"http://127.0.0.1/jobguard_ai/backend/uploads/vault/{u1['id']}/", timeout=8)
    assert res.status_code in (403, 404)


def test_sec_006_no_password_hash_in_api_responses(two_users):
    u1, _ = two_users
    h1 = {"Authorization": f"Bearer {u1['token']}"}
    prof = requests.get(f"{API_BASE_URL}/profile/get.php", headers=h1, timeout=8)
    assert prof.status_code == 200
    assert "password_hash" not in prof.text


def test_sec_007_no_hardcoded_secrets_in_client_code():
    secret_patterns = [
        re.compile(r"SMTP_PASS\s*=\s*['\"][^'\"]{6,}['\"]"),
        re.compile(r"BEGIN RSA PRIVATE KEY"),
        re.compile(r"AIza[0-9A-Za-z\-_]{35}"),
    ]
    for folder in (REPO_ROOT / "app" / "src" / "main", REPO_ROOT / "web-app" / "src"):
        if not folder.exists():
            continue
        for f in folder.rglob("*"):
            if f.is_file() and f.suffix in (".kt", ".ts", ".tsx", ".js", ".xml"):
                txt = f.read_text(encoding="utf-8", errors="ignore")
                for pat in secret_patterns:
                    assert not pat.search(txt), f"Potential hardcoded secret in {f}"
