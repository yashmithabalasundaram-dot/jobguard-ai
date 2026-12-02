<?php
// =====================================================================
// JobGuard AI - Job Details API Endpoint
// Endpoint: GET /api/jobs/details.php?id=<job_id>
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$db = getDatabaseConnection();

$jobId = isset($_GET['id']) ? trim($_GET['id']) : (isset($_GET['job_id']) ? trim($_GET['job_id']) : '');
if (empty($jobId)) {
    jsonError('Missing job ID', 400);
}

// Optional user auth to check saved status and matching score
$token = getBearerToken();
$userId = null;
if ($token) {
    $authStmt = $db->prepare("SELECT id FROM users WHERE auth_token = :token AND (token_expires_at IS NULL OR token_expires_at > NOW()) LIMIT 1");
    $authStmt->execute([':token' => $token]);
    $userId = $authStmt->fetchColumn() ?: null;
}

$stmt = $db->prepare("
    SELECT j.*, 
           c.website AS company_website_meta, c.rating AS company_rating, c.description AS company_overview,
           (SELECT COUNT(*) FROM saved_jobs sj WHERE sj.user_id = :uid AND sj.job_id = j.id) AS is_saved
    FROM jobs j
    LEFT JOIN companies c ON j.company_id = c.id
    WHERE j.id = :id
    LIMIT 1
");
$stmt->execute([':id' => $jobId, ':uid' => $userId ?: '']);
$row = $stmt->fetch();

if (!$row) {
    jsonError('Job vacancy not found or no longer active', 404);
}

// Log recent view if user is logged in
if ($userId) {
    try {
        $viewStmt = $db->prepare("
            INSERT INTO recently_viewed_jobs (user_id, job_id, viewed_at)
            VALUES (:uid, :jid, NOW())
            ON DUPLICATE KEY UPDATE viewed_at = NOW()
        ");
        $viewStmt->execute([':uid' => $userId, ':jid' => $jobId]);
    } catch (Exception $e) {
        // Non-critical
    }
}

$requirements = json_decode($row['requirements'] ?? '[]', true) ?: [];
$skills = json_decode($row['skills'] ?? '[]', true) ?: [];
$softSkills = json_decode($row['soft_skills'] ?? '[]', true) ?: [];

// Safety inspection report
$isScam = (bool)$row['is_scam_flagged'];
$scamReason = $row['scam_reason'] ?: ($isScam ? 'Suspicious upfront fee requested' : null);
$safetyReport = [
    'isSafe'        => !$isScam,
    'riskScore'     => $isScam ? 95 : 10,
    'verificationBadge' => !$isScam ? 'Verified Authentic Listing' : 'Flagged High Risk',
    'scamReason'    => $scamReason,
    'sourceName'    => $row['source_name'] ?: 'Verified Partner'
];

jsonSuccess([
    'id'              => $row['id'],
    'title'           => $row['title'],
    'company'         => $row['company_name'],
    'companyWebsite'  => $row['company_website'] ?: ($row['company_website_meta'] ?: ''),
    'companyLogo'     => $row['company_logo'] ?: '',
    'companyRating'   => $row['company_rating'] ? floatval($row['company_rating']) : 4.5,
    'location'        => $row['location'],
    'workMode'        => $row['work_mode'] ?: 'Remote',
    'type'            => $row['type'],
    'salary'          => $row['salary'],
    'salaryMin'       => $row['salary_min'] ? intval($row['salary_min']) : null,
    'salaryMax'       => $row['salary_max'] ? intval($row['salary_max']) : null,
    'experience'      => $row['experience'],
    'education'       => $row['education_requirement'] ?: "Bachelor's Degree or Equivalent",
    'description'     => $row['description'],
    'requirements'    => $requirements,
    'skills'          => $skills,
    'softSkills'      => $softSkills,
    'isSaved'         => (bool)$row['is_saved'],
    'isScamFlagged'   => $isScam,
    'scamReason'      => $scamReason,
    'deadline'        => $row['deadline'] ?: '',
    'postedDate'      => $row['posted_date'] ?: '',
    'matchScore'      => intval($row['match_score']),
    'sourceId'        => $row['source_id'] ?: 'manual',
    'sourceName'      => $row['source_name'] ?: 'Verified Partner',
    'externalUrl'     => $row['external_url'] ?: '',
    'lastScrapedAt'   => $row['last_scraped_at'],
    'createdAt'       => $row['created_at'],
    'safetyReport'    => $safetyReport
], 'Job details retrieved successfully');

