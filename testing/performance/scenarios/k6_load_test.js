import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '15s', target: 5 },
    { duration: '30s', target: 15 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<600'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.JOBGUARD_API_BASE_URL || 'http://127.0.0.1/jobguard_ai/backend/api';

export default function () {
  const res = http.get(`${BASE_URL}/jobs/search.php?limit=20`);
  check(res, {
    'status is 200': (r) => r.status === 200,
    'has jobs array': (r) => r.json('success') === true,
  });
  sleep(1);
}
