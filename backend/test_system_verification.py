import requests
import json

base = 'http://127.0.0.1/jobguard_ai/backend'

status_res = requests.get(f'{base}/api/admin/scraping_status.php').json()
overview = status_res['data']['overview']
sources = status_res['data']['sources']
logs = status_res['data']['recent_logs']

print("=== JOBGUARD AI SYSTEM VERIFICATION SUMMARY ===")
print(f"System Status: {overview['system_status']}")
print(f"Total Vacancies in MySQL: {overview['total_vacancies']}")
print(f"Active Vacancies: {overview['active_vacancies']}")
print(f"Total Duplicates Resolved: {overview['total_duplicates_resolved']}")
print(f"Configured Sources Count: {len(sources)}")
print("-----------------------------------------------")
for s in sources:
    print(f" * {s['source_name']} ({s['source_type']}) - Status: {s['scraping_status']} | Collected: {s['total_collected']}")
print("-----------------------------------------------")
print(f"Recent Logs Count: {len(logs)}")
if logs:
    latest = logs[0]
    print(f"Latest Crawl: {latest.get('source_name', latest['source_id'])} at {latest['started_at']} -> Status: {latest['status']}")
print("===============================================")

