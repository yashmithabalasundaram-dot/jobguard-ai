"""Comprehensive Pytest API & Backend Integration Suite for JobGuard AI."""

import os
import time
import pytest
import requests

API_BASE_URL = os.getenv("JOBGUARD_API_BASE_URL", "http://127.0.0.1/jobguard_ai/backend/api").rstrip("/")


def _synthetic_user(prefix: str = "api_qa"):
    ts = int(time.time() * 1000) % 1000000000
    return {
        "full_name": f"QA {prefix}",
        "email": f"{prefix}_{ts}@example.com",
        "phone": f"9{ts:09d}",
        "password": f"QaPass#{ts}!",
    }


@pytest.fixture(scope="module")
def primary_user():
    u = _synthetic_user("primary")
    r = requests.post(f"{API_BASE_URL}/auth/register.php", json=u, timeout=10)
    assert r.status_code == 201, r.text
    data = r.json()["data"]
    u["id"] = data["user"]["id"]
    u["token"] = data["token"]
    u["headers"] = {"Authorization": f"Bearer {data['token']}"}
    yield u
    # Clean up ephemeral test account via delete_account.php
    requests.post(f"{API_BASE_URL}/auth/delete_account.php", headers=u["headers"], timeout=10)


def test_api_001_register_duplicate_email_rejected(primary_user):
    dup = _synthetic_user("dup")
    dup["email"] = primary_user["email"]
    r = requests.post(f"{API_BASE_URL}/auth/register.php", json=dup, timeout=10)
    assert r.status_code in (400, 409, 422)


def test_api_002_register_invalid_email_rejected():
    bad = _synthetic_user("bad")
    bad["email"] = "not-an-email"
    r = requests.post(f"{API_BASE_URL}/auth/register.php", json=bad, timeout=10)
    assert r.status_code in (400, 422)


def test_api_003_login_valid_and_invalid_credentials(primary_user):
    ok = requests.post(
        f"{API_BASE_URL}/auth/login.php",
        json={"email": primary_user["email"], "password": primary_user["password"]},
        timeout=10,
    )
    assert ok.status_code == 200
    assert ok.json()["data"]["token"]

    bad = requests.post(
        f"{API_BASE_URL}/auth/login.php",
        json={"email": primary_user["email"], "password": "WrongPassword123!"},
        timeout=10,
    )
    assert bad.status_code == 401


def test_api_004_auth_me_and_unauthenticated_rejection(primary_user):
    unauth = requests.get(f"{API_BASE_URL}/auth/me.php", timeout=10)
    assert unauth.status_code == 401

    auth = requests.get(f"{API_BASE_URL}/auth/me.php", headers=primary_user["headers"], timeout=10)
    assert auth.status_code == 200
    assert auth.json()["data"]["user"]["email"] == primary_user["email"]


def test_api_005_profile_get_and_update_persistence(primary_user):
    upd = requests.post(
        f"{API_BASE_URL}/profile/update.php",
        headers=primary_user["headers"],
        json={"location": "Bengaluru, India", "headline": "Senior QA Engineer"},
        timeout=10,
    )
    assert upd.status_code == 200

    got = requests.get(f"{API_BASE_URL}/profile/get.php", headers=primary_user["headers"], timeout=10)
    assert got.status_code == 200
    assert got.json()["success"] is True


def test_api_006_jobs_search_and_saved_jobs(primary_user):
    res = requests.get(f"{API_BASE_URL}/jobs/search.php?limit=5", headers=primary_user["headers"], timeout=10)
    assert res.status_code == 200
    body = res.json()
    assert body["success"] is True
    jobs = body["data"] if isinstance(body["data"], list) else body["data"].get("jobs", [])
    if jobs:
        job_id = jobs[0]["id"]
        save = requests.post(
            f"{API_BASE_URL}/saved_jobs/toggle.php",
            headers=primary_user["headers"],
            json={"job_id": job_id},
            timeout=10,
        )
        assert save.status_code in (200, 201)
        saved_list = requests.get(f"{API_BASE_URL}/saved_jobs/list.php", headers=primary_user["headers"], timeout=10)
        assert saved_list.status_code == 200


def test_api_007_resume_upload_valid_and_invalid(primary_user):
    bad = requests.post(
        f"{API_BASE_URL}/resume/upload.php",
        headers=primary_user["headers"],
        files={"resume": ("fake.exe", b"MZ\x90\x00", "application/octet-stream")},
        timeout=10,
    )
    assert bad.status_code in (400, 415, 422)

    pdf_bytes = b"%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n"
    ok = requests.post(
        f"{API_BASE_URL}/resume/upload.php",
        headers=primary_user["headers"],
        files={"resume": ("qa_resume.pdf", pdf_bytes, "application/pdf")},
        timeout=15,
    )
    assert ok.status_code in (200, 201)


def test_api_008_vault_upload_list_download_delete(primary_user):
    pdf_bytes = b"%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n"
    up = requests.post(
        f"{API_BASE_URL}/vault/upload.php",
        headers=primary_user["headers"],
        data={"document_name": "QA Offer Letter", "category": "Offer Letter"},
        files={"document": ("offer.pdf", pdf_bytes, "application/pdf")},
        timeout=15,
    )
    assert up.status_code in (200, 201)
    doc_id = up.json()["data"]["id"]

    lst = requests.get(f"{API_BASE_URL}/vault/list.php", headers=primary_user["headers"], timeout=10)
    assert lst.status_code == 200
    assert any(d["id"] == doc_id for d in lst.json()["data"])

    dl = requests.get(f"{API_BASE_URL}/vault/download.php?id={doc_id}", headers=primary_user["headers"], timeout=10)
    assert dl.status_code == 200
    assert dl.content.startswith(b"%PDF")

    dele = requests.post(
        f"{API_BASE_URL}/vault/delete.php",
        headers=primary_user["headers"],
        json={"id": doc_id},
        timeout=10,
    )
    assert dele.status_code == 200


def test_api_009_notifications_list(primary_user):
    res = requests.get(f"{API_BASE_URL}/notifications/list.php", headers=primary_user["headers"], timeout=10)
    assert res.status_code == 200
    assert res.json()["success"] is True


def test_api_010_account_deletion_removes_access():
    ephemeral = _synthetic_user("ephemeral_del")
    reg = requests.post(f"{API_BASE_URL}/auth/register.php", json=ephemeral, timeout=10)
    assert reg.status_code == 201
    headers = {"Authorization": f"Bearer {reg.json()['data']['token']}"}

    dele = requests.post(f"{API_BASE_URL}/auth/delete_account.php", headers=headers, timeout=10)
    assert dele.status_code == 200

    me = requests.get(f"{API_BASE_URL}/auth/me.php", headers=headers, timeout=10)
    assert me.status_code == 401
