<?php
// =====================================================================
// JobGuard AI - Dynamic Application Requirements & Field Mapping API
// Endpoint: GET /api/applications/requirements.php?job_id=...
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';
require_once dirname(__DIR__, 2) . '/services/ApplicationFieldMapper.php';
require_once dirname(__DIR__, 2) . '/services/ApplicationSubmissionService.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();
$jobId = trim($_GET['job_id'] ?? '');

if ($jobId === '') {
    jsonError('job_id is required', 422);
}

$jStmt = $db->prepare("SELECT * FROM jobs WHERE id = :jid LIMIT 1");
$jStmt->execute([':jid' => $jobId]);
$job = $jStmt->fetch(PDO::FETCH_ASSOC);

if (!$job) {
    jsonError('Job vacancy not found', 404);
}

$userCtx = ApplicationFieldMapper::loadUserContext($db, $currentUser['id']);
$integration = ApplicationSubmissionService::detectIntegration($job);

// Base structured requirements (never invented — derived from standard ATS + job metadata)
$rawReqs = [
    ['key' => 'full_name',         'label' => 'Full Name',           'type' => 'text',     'required' => true,  'reason' => 'Required by employer to identify your application.'],
    ['key' => 'email',             'label' => 'Email Address',       'type' => 'email',    'required' => true,  'reason' => 'Used by the hiring team for interview invitations and updates.'],
    ['key' => 'phone_number',      'label' => 'Phone Number',        'type' => 'phone',    'required' => true,  'reason' => 'Required for recruiter screening calls.'],
    ['key' => 'address',           'label' => 'Current City / Address', 'type' => 'text',  'required' => stripos((string)($job['work_mode'] ?? ''), 'Remote') === false, 'reason' => 'Employer verifies location / hybrid commute eligibility.'],
    ['key' => 'education',         'label' => 'Education',           'type' => 'text',     'required' => true,  'reason' => 'Verifies academic qualification for this role.'],
    ['key' => 'technical_skills',  'label' => 'Technical Skills',    'type' => 'text',     'required' => true,  'reason' => 'Matched against the job\'s technical prerequisites.'],
    ['key' => 'work_experience',   'label' => 'Work Experience',     'type' => 'textarea', 'required' => false, 'reason' => 'Summarizes your relevant projects or prior roles.'],
    ['key' => 'resume_attachment', 'label' => 'Resume (PDF / DOCX)', 'type' => 'file',     'required' => true,  'reason' => 'Primary document reviewed by ATS and hiring managers.'],
];

// Include employer-specific questions from Greenhouse public Job Board API if this is a Greenhouse listing
$employerQuestions = [];
$extUrl = trim((string)($job['external_url'] ?? ''));
if ($integration['type'] === 'greenhouse_ats' && preg_match('#greenhouse\.io/([^/]+)/jobs/(\d+)#i', $extUrl, $m)) {
    $board = $m[1];
    $ghJobId = $m[2];
    $ch = curl_init("https://boards-api.greenhouse.io/v1/boards/{$board}/jobs/{$ghJobId}?questions=true");
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_TIMEOUT, 3);
    $ghResp = curl_exec($ch);
    $ghCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    if ($ghCode === 200 && $ghResp) {
        $ghJson = json_decode($ghResp, true);
        if (!empty($ghJson['questions']) && is_array($ghJson['questions'])) {
            foreach ($ghJson['questions'] as $q) {
                $qLabel = trim((string)($q['label'] ?? ''));
                if ($qLabel === '') continue;
                $qKey = 'gh_' . preg_replace('/[^a-z0-9_]/', '_', strtolower(substr($qLabel, 0, 32)));
                // Skip duplicates already covered by core fields
                if (preg_match('/^(first|last|full)\s*name|email|phone|resume|cv$/i', $qLabel)) continue;
                $employerQuestions[] = [
                    'key'      => $qKey,
                    'label'    => $qLabel,
                    'type'     => 'text',
                    'required' => !empty($q['required']),
                    'reason'   => 'Requested directly on ' . ($job['company_name'] ?: 'the employer') . '\'s official ATS form.'
                ];
            }
        }
    }
}

$allFields = array_merge($rawReqs, $employerQuestions);
$mappedFields = [];
foreach ($allFields as $f) {
    $resolved = ApplicationFieldMapper::resolveField($f['key'], $userCtx);
    $mappedFields[] = [
        'key'           => $f['key'],
        'canonical_key' => $resolved['canonical_key'],
        'label'         => $f['label'],
        'type'          => $f['type'],
        'required'      => (bool)$f['required'],
        'reason'        => $f['reason'],
        'value'         => $resolved['value'],
        'source'        => $resolved['source'],
        'is_missing'    => ($resolved['value'] === '' && !empty($f['required'])),
        'is_custom'     => strpos($f['key'], 'gh_') === 0
    ];
}

// Check existing application status for duplicate prevention
$appStmt = $db->prepare("SELECT id, status, applied_date, external_reference_id FROM job_applications WHERE user_id = :uid AND job_id = :jid LIMIT 1");
$appStmt->execute([':uid' => $currentUser['id'], ':jid' => $jobId]);
$existingApp = $appStmt->fetch(PDO::FETCH_ASSOC);

$resumesOut = array_map(function ($r) {
    return [
        'id'            => $r['id'],
        'file_name'     => $r['file_name'],
        'file_size'     => $r['file_size'] ?: 'PDF',
        'file_type'     => $r['file_type'] ?: 'pdf',
        'upload_date'   => $r['upload_date'] ?: '',
        'overall_score' => intval($r['overall_score'] ?? 0),
        'parsed_text'   => substr((string)($r['parsed_text'] ?? ''), 0, 800)
    ];
}, $userCtx['resumes']);

jsonSuccess([
    'job' => [
        'id'           => $job['id'],
        'title'        => $job['title'],
        'company_name' => $job['company_name'],
        'location'     => $job['location'],
        'work_mode'    => $job['work_mode'] ?: 'Remote',
        'external_url' => $job['external_url'] ?: '',
        'source_name'  => $job['source_name'] ?: 'Verified Partner',
    ],
    'integration' => $integration,
    'fields'      => $mappedFields,
    'resumes'     => $resumesOut,
    'existing_application' => $existingApp ?: null
], 'Application requirements retrieved');
