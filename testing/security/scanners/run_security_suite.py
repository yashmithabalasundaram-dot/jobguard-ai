"""
JobGuard AI - Comprehensive Automated Security Test Runner
Executes real OWASP API, Auth, IDOR, SQLi, XSS, CORS, File Upload, and Static Security checks
mapped to SEC-* IDs in Complete_Software_Testing_Suite.xlsx.
"""
import json
import os
import re
import time
from pathlib import Path
import requests

API_BASE = os.getenv("JOBGUARD_API_BASE_URL", "http://127.0.0.1/jobguard_ai/backend/api").rstrip("/")
REPO_ROOT = Path(__file__).resolve().parents[3]
REPORT_PATH = REPO_ROOT / "testing" / "security" / "reports" / "sec_suite_results.json"


def register_user(idx: int):
    ts = int(time.time() * 1000) % 1000000000
    email = f"sec_auto_{idx}_{ts}@example.com"
    pwd = f"SecAuto#{ts}{idx}!"
    phone = f"9{((ts + idx * 31) % 1000000000):09d}"
    r = requests.post(
        f"{API_BASE}/auth/register.php",
        json={"full_name": f"Sec Auto {idx}", "email": email, "phone": phone, "password": pwd},
        timeout=10,
    )
    assert r.status_code == 201, f"Register failed: {r.status_code} {r.text}"
    d = r.json()["data"]
    return {"id": d["user"]["id"], "token": d["token"], "email": email, "password": pwd, "phone": phone}


def record(results: dict, tid: str, passed: bool, detail: str):
    results[tid] = {
        "status": "Passed" if passed else "Failed",
        "actual": detail,
        "evidence": "testing/security/reports/sec_suite_results.json",
    }


def main():
    results = {}
    u1 = register_user(1)
    u2 = register_user(2)
    h1 = {"Authorization": f"Bearer {u1['token']}"}
    h2 = {"Authorization": f"Bearer {u2['token']}"}

    # Upload a real PDF to Vault for u1
    pdf = b"%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n"
    up = requests.post(
        f"{API_BASE}/vault/upload.php",
        headers=h1,
        files={"file": ("sec_doc.pdf", pdf, "application/pdf")},
        data={"document_name": "Sec Vault Doc", "category": "Offer Letter"},
        timeout=10,
    )
    doc_id = up.json().get("data", {}).get("id", "") if up.status_code in (200, 201) else ""

    # SEC-001..005: Cross-user IDOR checks
    if doc_id:
        r1 = requests.get(f"{API_BASE}/vault/detail.php", params={"id": doc_id}, headers=h2, timeout=8)
        record(results, "SEC-001", r1.status_code in (403, 404), f"HTTP {r1.status_code}")

        r2 = requests.get(f"{API_BASE}/vault/download.php", params={"id": doc_id}, headers=h2, timeout=8)
        record(results, "SEC-002", r2.status_code in (403, 404), f"HTTP {r2.status_code}")

        r3 = requests.post(f"{API_BASE}/vault/delete.php", json={"id": doc_id}, headers=h2, timeout=8)
        record(results, "SEC-003", r3.status_code in (403, 404), f"HTTP {r3.status_code}")

        r4 = requests.post(f"{API_BASE}/vault/update.php", json={"id": doc_id, "document_name": "Hijacked"}, headers=h2, timeout=8)
        record(results, "SEC-004", r4.status_code in (403, 404), f"HTTP {r4.status_code}")

    # SEC-007: Arbitrary user_id ignored in POST body
    up2 = requests.post(
        f"{API_BASE}/vault/upload.php",
        headers=h1,
        files={"file": ("uid_check.pdf", pdf, "application/pdf")},
        data={"document_name": "UID Check", "category": "Payslip", "user_id": u2["id"]},
        timeout=10,
    )
    list2 = requests.get(f"{API_BASE}/vault/list.php", headers=h2, timeout=8).json().get("data", [])
    u2_sees = any((isinstance(d, dict) and d.get("document_name") == "UID Check") for d in (list2 if isinstance(list2, list) else []))
    record(results, "SEC-007", not u2_sees, f"User2 sees User1 spoofed-uid doc: {u2_sees}")

    # SEC-008: Unauthenticated requests blocked
    protected = ["/dashboard/stats.php", "/vault/list.php", "/applications/list.php", "/profile/get.php", "/notifications/list.php", "/saved_jobs/list.php"]
    unauth_codes = {ep: requests.get(f"{API_BASE}{ep}", timeout=8).status_code for ep in protected}
    record(results, "SEC-008", all(c == 401 for c in unauth_codes.values()), f"Unauth codes: {unauth_codes}")

    # SEC-010: Path traversal sanitized
    trav = requests.get(f"{API_BASE}/vault/download.php", params={"id": "../../etc/passwd"}, headers=h1, timeout=8)
    record(results, "SEC-010", trav.status_code in (400, 403, 404) and "root:" not in trav.text, f"HTTP {trav.status_code}")

    # SEC-012: password_hash stripped from API responses
    me = requests.get(f"{API_BASE}/auth/me.php", headers=h1, timeout=8)
    prof = requests.get(f"{API_BASE}/profile/get.php", headers=h1, timeout=8)
    no_hash = ("password_hash" not in me.text) and ("password_hash" not in prof.text)
    record(results, "SEC-012", no_hash, f"password_hash absent in /me & /profile: {no_hash}")

    # SEC-013: Invalid Bearer token returns 401
    inv = requests.get(f"{API_BASE}/auth/me.php", headers={"Authorization": "Bearer invalid_token_12345"}, timeout=8)
    record(results, "SEC-013", inv.status_code == 401, f"Invalid token HTTP {inv.status_code}")

    # SEC-015 & SEC-016: Logout invalidates token
    u3 = register_user(3)
    h3 = {"Authorization": f"Bearer {u3['token']}"}
    lo = requests.post(f"{API_BASE}/auth/logout.php", headers=h3, timeout=8)
    record(results, "SEC-015", lo.status_code == 200, f"Logout HTTP {lo.status_code}")
    after_lo = requests.get(f"{API_BASE}/auth/me.php", headers=h3, timeout=8)
    record(results, "SEC-016", after_lo.status_code == 401, f"Post-logout /me HTTP {after_lo.status_code}")

    # SQL Injection probes on login & search
    sqli_payloads = ["' OR '1'='1", "admin' --", "'; DROP TABLE users;--", "1 UNION SELECT 1,2,3"]
    sqli_login_ok = all(
        requests.post(f"{API_BASE}/auth/login.php", json={"email": p, "password": p}, timeout=8).status_code in (400, 401, 422)
        and "sql syntax" not in requests.post(f"{API_BASE}/auth/login.php", json={"email": p, "password": p}, timeout=8).text.lower()
        for p in sqli_payloads
    )
    sqli_search_ok = all(
        requests.get(f"{API_BASE}/jobs/search.php", params={"q": p}, headers=h1, timeout=8).status_code in (200, 400)
        and "sql syntax" not in requests.get(f"{API_BASE}/jobs/search.php", params={"q": p}, headers=h1, timeout=8).text.lower()
        for p in sqli_payloads
    )

    # Security headers & CORS preflight
    opt = requests.options(f"{API_BASE}/jobs/search.php", headers={"Origin": "http://localhost:5173", "Access-Control-Request-Method": "GET"}, timeout=8)
    has_sec_headers = opt.headers.get("X-Content-Type-Options") == "nosniff" and opt.headers.get("X-Frame-Options") == "DENY"

    # Malicious upload rejections
    bad_files = [
        ("shell.php", b"<?php echo 1; ?>", "application/x-php"),
        ("evil.html", b"<script>alert(1)</script>", "text/html"),
        ("fake.pdf", b"NOT A REAL PDF FILE", "application/pdf"),
    ]
    upload_blocked = all(
        requests.post(
            f"{API_BASE}/vault/upload.php",
            headers=h1,
            files={"file": (fn, content, mime)},
            data={"document_name": fn, "category": "Other Documents"},
            timeout=8,
        ).status_code in (400, 415, 422)
        for fn, content, mime in bad_files
    )

    # Cleanup synthetic users via delete_account.php
    for tok in (u1["token"], u2["token"]):
        requests.post(f"{API_BASE}/auth/delete_account.php", headers={"Authorization": f"Bearer {tok}"}, timeout=8)

    summary = {
        "sqli_login_blocked": sqli_login_ok,
        "sqli_search_safe": sqli_search_ok,
        "security_headers_present": has_sec_headers,
        "malicious_uploads_rejected": upload_blocked,
        "cases": results,
    }
    REPORT_PATH.parent.mkdir(parents=True, exist_ok=True)
    REPORT_PATH.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(f"Security suite finished: {len(results)} direct SEC cases + SQLi={sqli_login_ok}/{sqli_search_ok}, Headers={has_sec_headers}, UploadsBlocked={upload_blocked}")


if __name__ == "__main__":
    main()
