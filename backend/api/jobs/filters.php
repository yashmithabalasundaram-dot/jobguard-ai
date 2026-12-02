<?php
// =====================================================================
// JobGuard AI - Job Search Filters Metadata Endpoint
// Endpoint: GET /api/jobs/filters.php
// Returns dynamic locations, work modes, roles, and skills from active vacancies
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';

$db = getDatabaseConnection();

// Distinct locations
$locStmt = $db->query("
    SELECT location, COUNT(*) as cnt 
    FROM jobs 
    WHERE is_active = 1 AND location != ''
    GROUP BY location 
    ORDER BY cnt DESC 
    LIMIT 20
");
$locations = $locStmt->fetchAll(PDO::FETCH_ASSOC);

// Distinct work modes
$wmStmt = $db->query("
    SELECT DISTINCT work_mode 
    FROM jobs 
    WHERE is_active = 1 AND work_mode IS NOT NULL AND work_mode != ''
    ORDER BY work_mode ASC
");
$workModes = $wmStmt->fetchAll(PDO::FETCH_COLUMN);

// Distinct job types
$typesStmt = $db->query("
    SELECT DISTINCT type 
    FROM jobs 
    WHERE is_active = 1 AND type != ''
    ORDER BY type ASC
");
$jobTypes = $typesStmt->fetchAll(PDO::FETCH_COLUMN);

// Active sources
$srcStmt = $db->query("
    SELECT id, source_name, source_type, total_collected 
    FROM job_sources 
    WHERE enabled = 1
    ORDER BY source_name ASC
");
$sources = $srcStmt->fetchAll(PDO::FETCH_ASSOC);

// Popular top skills from active vacancies
$skillsStmt = $db->query("
    SELECT skills 
    FROM jobs 
    WHERE is_active = 1 AND skills IS NOT NULL 
    LIMIT 100
");
$skillCounts = [];
while ($row = $skillsStmt->fetch(PDO::FETCH_ASSOC)) {
    $decoded = json_decode($row['skills'], true);
    if (is_array($decoded)) {
        foreach ($decoded as $sk) {
            $sk = trim($sk);
            if ($sk !== '') {
                $skillCounts[$sk] = ($skillCounts[$sk] ?? 0) + 1;
            }
        }
    }
}
arsort($skillCounts);
$topSkills = array_slice(array_keys($skillCounts), 0, 25);

jsonSuccess([
    'locations'  => array_column($locations, 'location'),
    'workModes'  => !empty($workModes) ? $workModes : ['Remote', 'Hybrid', 'Onsite'],
    'jobTypes'   => !empty($jobTypes) ? $jobTypes : ['Full-Time', 'Part-Time', 'Contract', 'Internship'],
    'topSkills'  => $topSkills,
    'sources'    => $sources,
    'salaryRanges' => [
        ['label' => 'Any Salary', 'min' => 0],
        ['label' => '$50k+ / year', 'min' => 50000],
        ['label' => '$80k+ / year', 'min' => 80000],
        ['label' => '$100k+ / year', 'min' => 100000],
        ['label' => '$125k+ / year', 'min' => 125000],
        ['label' => '$150k+ / year', 'min' => 150000],
    ]
], 'Filter options retrieved successfully');

