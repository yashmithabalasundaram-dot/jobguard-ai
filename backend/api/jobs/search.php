<?php
// =====================================================================
// JobGuard AI - Search Jobs API with Filtering & Pagination
// Endpoint: GET /api/jobs/search.php
// Supports filtering by query, type, location, experience, work_mode, source
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/utils/job_matcher.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$db = getDatabaseConnection();

// Optional authentication to identify user's bookmarked jobs
$token = getBearerToken();
$userId = null;
if ($token) {
    $authStmt = $db->prepare("SELECT id FROM users WHERE auth_token = :token AND (token_expires_at IS NULL OR token_expires_at > NOW()) LIMIT 1");
    $authStmt->execute([':token' => $token]);
    $userId = $authStmt->fetchColumn() ?: null;
}

// Request parameters
$q          = isset($_GET['q']) ? trim($_GET['q']) : (isset($_GET['query']) ? trim($_GET['query']) : '');
$type       = isset($_GET['type']) ? trim($_GET['type']) : '';
$location   = isset($_GET['location']) ? trim($_GET['location']) : '';
$experience = isset($_GET['experience']) ? trim($_GET['experience']) : '';
$workMode   = isset($_GET['work_mode']) ? trim($_GET['work_mode']) : '';
$sourceId   = isset($_GET['source_id']) ? trim($_GET['source_id']) : '';
$minSalary  = isset($_GET['min_salary']) ? intval($_GET['min_salary']) : 0;
$page       = max(1, isset($_GET['page']) ? intval($_GET['page']) : 1);
$limit      = max(1, min(50, isset($_GET['limit']) ? intval($_GET['limit']) : 15));
$offset     = ($page - 1) * $limit;

// Build dynamic WHERE clause — ONLY authorized, verified HTTPS official vacancies with upcoming/active deadlines
$upcomingCond = getUpcomingDeadlineSqlCondition('j');
$where = [
    "j.is_active = 1",
    "j.is_scam_flagged = 0",
    "j.external_url IS NOT NULL",
    "j.external_url LIKE 'https://%'",
    "j.external_url NOT LIKE '%example.com%'",
    $upcomingCond
];
$params = [];

if ($userId) {
    $where[] = "NOT EXISTS (
        SELECT 1 FROM job_applications ja
        WHERE ja.user_id = :exclude_uid
          AND ja.job_id = j.id
          AND ja.status IN (
              'Submitted',
              'Employer submission confirmed',
              'Applied',
              'Under Review',
              'Interview Selected',
              'Interview Scheduled',
              'Offer Received',
              'Accepted'
          )
    )";
    $params[':exclude_uid'] = $userId;
}

if ($q !== '') {
    $where[] = "(j.title LIKE :q1 OR j.company_name LIKE :q2 OR j.description LIKE :q3 OR j.skills LIKE :q4)";
    $qVal = '%' . $q . '%';
    $params[':q1'] = $qVal;
    $params[':q2'] = $qVal;
    $params[':q3'] = $qVal;
    $params[':q4'] = $qVal;
}

if ($type !== '' && strtolower($type) !== 'all') {
    $where[] = "j.type LIKE :type";
    $params[':type'] = '%' . $type . '%';
}

if ($location !== '' && strtolower($location) !== 'all') {
    $where[] = "j.location LIKE :loc";
    $params[':loc'] = '%' . $location . '%';
}

if ($experience !== '' && strtolower($experience) !== 'all') {
    $where[] = "j.experience LIKE :exp";
    $params[':exp'] = '%' . $experience . '%';
}

if ($workMode !== '' && strtolower($workMode) !== 'all') {
    $where[] = "j.work_mode LIKE :wm";
    $params[':wm'] = '%' . $workMode . '%';
}

if ($sourceId !== '' && strtolower($sourceId) !== 'all') {
    $where[] = "j.source_id = :sid";
    $params[':sid'] = $sourceId;
}

if ($minSalary > 0) {
    $where[] = "(j.salary_min >= :min_sal1 OR j.salary_max >= :min_sal2)";
    $params[':min_sal1'] = $minSalary;
    $params[':min_sal2'] = $minSalary;
}

$whereClause = implode(' AND ', $where);

// Count total matching jobs
$countStmt = $db->prepare("SELECT COUNT(*) FROM jobs j WHERE $whereClause");
$countStmt->execute($params);
$totalJobs = intval($countStmt->fetchColumn());

// Query paginated results
$savedSelect = $userId ? "(SELECT COUNT(*) FROM saved_jobs sj WHERE sj.user_id = :uid AND sj.job_id = j.id) AS is_saved" : "0 AS is_saved";

$fetchLimit = ($q === '' && $page === 1) ? 800 : $limit;
$sql = "
    SELECT j.id, j.title, j.company_id, j.company_name, j.company_website, j.company_email, j.company_phone, j.company_logo, j.location, j.type,
           j.work_mode, j.salary, j.salary_min, j.salary_max, j.salary_currency, j.experience,
           j.description, j.requirements, j.skills, j.soft_skills, j.deadline, j.posted_date,
           j.is_scam_flagged, j.scam_reason, j.match_score, j.source_id, j.source_name, j.external_url,
           j.last_scraped_at, j.created_at,
           $savedSelect
    FROM jobs j
    WHERE $whereClause
    ORDER BY j.created_at DESC
    LIMIT $fetchLimit OFFSET $offset
";

$stmt = $db->prepare($sql);
if ($userId) {
    $params[':uid'] = $userId;
}
$stmt->execute($params);
$rows = $stmt->fetchAll();

if ($page === 1) {
    $targetCtx = getUserTargetingContext($db, $userId);
    $rows = rankAndFilterUpcomingJobs($rows, $targetCtx, $limit, $q === '');
}

// Normalize JSON columns & booleans
$jobs = [];
foreach ($rows as $row) {
    $requirements = json_decode($row['requirements'] ?? '[]', true) ?: [];
    $skills = json_decode($row['skills'] ?? '[]', true) ?: [];
    $softSkills = json_decode($row['soft_skills'] ?? '[]', true) ?: [];

    $jobs[] = [
        'id'              => $row['id'],
        'title'           => $row['title'],
        'company'         => $row['company_name'],
        'companyWebsite'  => $row['company_website'] ?: '',
        'companyEmail'    => $row['company_email'] ?: '',
        'companyPhone'    => $row['company_phone'] ?: '',
        'companyLogo'     => $row['company_logo'] ?: '',
        'location'        => $row['location'],
        'workMode'        => $row['work_mode'] ?: 'Remote',
        'type'            => $row['type'],
        'salary'          => $row['salary'],
        'salaryMin'       => $row['salary_min'] ? intval($row['salary_min']) : null,
        'salaryMax'       => $row['salary_max'] ? intval($row['salary_max']) : null,
        'experience'      => $row['experience'],
        'description'     => $row['description'],
        'requirements'    => $requirements,
        'skills'          => $skills,
        'softSkills'      => $softSkills,
        'isSaved'         => (bool)$row['is_saved'],
        'isScamFlagged'   => (bool)$row['is_scam_flagged'],
        'scamReason'      => $row['scam_reason'],
        'deadline'        => $row['deadline'] ?: '',
        'postedDate'      => $row['posted_date'] ?: '',
        'matchScore'      => intval($row['match_score']),
        'sourceId'        => $row['source_id'] ?: 'manual',
        'sourceName'      => $row['source_name'] ?: 'Verified Partner',
        'externalUrl'     => $row['external_url'] ?: '',
        'lastScrapedAt'   => $row['last_scraped_at'],
        'createdAt'       => $row['created_at']
    ];
}

$totalPages = ceil($totalJobs / $limit);

jsonSuccess([
    'total'       => $totalJobs,
    'page'        => $page,
    'pages'       => $totalPages,
    'limit'       => $limit,
    'count'       => count($jobs),
    'jobs'        => $jobs
], 'Jobs retrieved successfully');
