import urllib.request
import ssl
import re

ctx = ssl.create_default_context()
ctx.check_hostname = False
ctx.verify_mode = ssl.CERT_NONE

url = 'https://job-boards.greenhouse.io/canonical/jobs/4086684'
headers = {
    'User-Agent': 'Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36'
}

req = urllib.request.Request(url, headers=headers)
with urllib.request.urlopen(req, timeout=10, context=ctx) as resp:
    html = resp.read().decode('utf-8', errors='ignore')

print('Length:', len(html))
title_match = re.search(r'<title>(.*?)</title>', html, re.I)
if title_match:
    print('Title:', title_match.group(1))

body_match = re.search(r'<body[^>]*>(.*?)</body>', html, re.DOTALL | re.I)
if body_match:
    body = body_match.group(1).strip()
    print('Body length:', len(body))
    print('Body excerpt:', body[:400])
