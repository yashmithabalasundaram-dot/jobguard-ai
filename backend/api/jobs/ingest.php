<?php
// =====================================================================
// JobGuard AI - Real-Time Job Ingestion & Deduplication API
// Endpoint: POST /api/jobs/ingest.php
// Receives cleaned, normalized batches from Python Scraper Service
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';

$db = getDatabaseConnection();

$input = json_decode(file_get_contents('php://input'), true);
if (!$input || empty($input['jobs']) || !is_array($input['jobs'])) {
    jsonError('Invalid payload: expected non-empty array of jobs', 400);
}

$sourceId = $input['source_id'] ?? 'src_scraper';
$jobs = $input['jobs'];
$logMeta = $input['logs'] ?? [];

$insertedCount = 0;
$updatedCount = 0;
$duplicateCount = 0;

$stmtInsert = $db->prepare("
    INSERT INTO jobs (
        id, title, company_name, company_website, company_email, company_phone, company_logo, location, work_mode, type,
        salary, salary_min, salary_max, salary_currency, experience, education_requirement,
        description, requirements, skills, soft_skills, deadline, posted_date,
        source_id, source_name, external_url, duplicate_hash, is_active, last_scraped_at
    ) VALUES (
        :id, :title, :company_name, :company_website, :company_email, :company_phone, :company_logo, :location, :work_mode, :type,
        :salary, :salary_min, :salary_max, :salary_currency, :experience, :education,
        :description, :requirements, :skills, :soft_skills, :deadline, :posted_date,
        :source_id, :source_name, :external_url, :duplicate_hash, 1, NOW()
    )
    ON DUPLICATE KEY UPDATE
        title = VALUES(title),
        company_name = VALUES(company_name),
        company_website = IF(VALUES(company_website) != '', VALUES(company_website), company_website),
        company_email = IF(VALUES(company_email) != '', VALUES(company_email), company_email),
        company_phone = IF(VALUES(company_phone) != '', VALUES(company_phone), company_phone),
        location = VALUES(location),
        work_mode = VALUES(work_mode),
        description = IF(LENGTH(VALUES(description)) > LENGTH(description), VALUES(description), description),
        requirements = VALUES(requirements),
        skills = VALUES(skills),
        soft_skills = VALUES(soft_skills),
        salary = IF(VALUES(salary_min) IS NOT NULL, VALUES(salary), salary),
        salary_min = COALESCE(VALUES(salary_min), salary_min),
        salary_max = COALESCE(VALUES(salary_max), salary_max),
        external_url = IF(VALUES(external_url) != '', VALUES(external_url), external_url),
        source_name = VALUES(source_name),
        is_active = 1,
        last_scraped_at = NOW()
");

foreach ($jobs as $job) {
    // Enforce official authorized HTTPS URL only
    $extUrl = trim((string)($job['external_url'] ?? ''));
    if ($extUrl === '' || !str_starts_with(strtolower($extUrl), 'https://') || str_contains(strtolower($extUrl), 'example.com')) {
        continue;
    }

    $jobId = !empty($job['id']) ? $job['id'] : ('job_' . substr(md5($job['duplicate_hash'] ?? uniqid()), 0, 16));
    $dupHash = $job['duplicate_hash'] ?? md5($job['company_name'] . '|' . $job['title'] . '|' . ($job['location'] ?? ''));

    // Check if duplicate exists
    $chkStmt = $db->prepare("SELECT id, external_url FROM jobs WHERE duplicate_hash = :hash OR id = :jid LIMIT 1");
    $chkStmt->execute([':hash' => $dupHash, ':jid' => $jobId]);
    $existing = $chkStmt->fetch();

    if ($existing) {
        $duplicateCount++;
        $jobId = $existing['id']; // preserve ID
        $updatedCount++;
    } else {
        $insertedCount++;
    }

    $reqJson = isset($job['requirements']) && is_array($job['requirements']) ? json_encode($job['requirements']) : (isset($job['requirements']) ? (string)$job['requirements'] : '[]');
    $skillsJson = isset($job['skills']) && is_array($job['skills']) ? json_encode($job['skills']) : (isset($job['skills']) ? (string)$job['skills'] : '[]');
    $softSkillsJson = isset($job['soft_skills']) && is_array($job['soft_skills']) ? json_encode($job['soft_skills']) : (isset($job['soft_skills']) ? (string)$job['soft_skills'] : '[]');

    $stmtInsert->execute([
        ':id'               => $jobId,
        ':title'            => $job['title'] ?? 'Software Engineer',
        ':company_name'     => $job['company_name'] ?? 'Verified Partner',
        ':company_website'  => $job['company_website'] ?? '',
        ':company_email'    => $job['company_email'] ?? '',
        ':company_phone'    => $job['company_phone'] ?? '',
        ':company_logo'     => $job['company_logo'] ?? '',
        ':location'         => $job['location'] ?? 'Remote',
        ':work_mode'        => $job['work_mode'] ?? 'Remote',
        ':type'             => $job['employment_type'] ?? ($job['type'] ?? 'Full-Time'),
        ':salary'           => $job['salary'] ?? 'Competitive',
        ':salary_min'       => $job['salary_min'] ?? null,
        ':salary_max'       => $job['salary_max'] ?? null,
        ':salary_currency'  => $job['salary_currency'] ?? 'USD',
        ':experience'       => $job['experience'] ?? '2+ years',
        ':education'        => $job['education'] ?? "Bachelor's Degree or Equivalent",
        ':description'      => $job['description'] ?? '',
        ':requirements'     => $reqJson,
        ':skills'           => $skillsJson,
        ':soft_skills'      => $softSkillsJson,
        ':deadline'         => $job['deadline'] ?? 'Rolling Basis',
        ':posted_date'      => $job['posted_date'] ?? date('Y-m-d'),
        ':source_id'        => $sourceId,
        ':source_name'      => $job['source_name'] ?? 'Permitted Job Feed',
        ':external_url'     => $job['external_url'] ?? '',
        ':duplicate_hash'   => $dupHash
    ]);
}

// Update job_sources status & statistics
$srcStmt = $db->prepare("
    UPDATE job_sources 
    SET last_synced_at = NOW(),
        last_scraped_at = NOW(),
        scraping_status = 'success',
        error_message = NULL,
        total_collected = total_collected + :new_cnt
    WHERE id = :sid
");
$srcStmt->execute([':new_cnt' => $insertedCount, ':sid' => $sourceId]);

// Insert into scraping_logs
$logId = 'log_' . substr(md5(uniqid('', true)), 0, 16);
$logStmt = $db->prepare("
    INSERT INTO scraping_logs (
        id, source_id, started_at, completed_at, collected_count, updated_count, duplicate_count, status
    ) VALUES (
        :id, :sid, :start, NOW(), :collected, :updated, :dups, 'success'
    )
");
$startTime = !empty($logMeta['started_at']) ? $logMeta['started_at'] : date('Y-m-d H:i:s', strtotime('-1 minute'));
$logStmt->execute([
    ':id'        => $logId,
    ':sid'       => $sourceId,
    ':start'     => $startTime,
    ':collected' => count($jobs),
    ':updated'   => $updatedCount,
    ':dups'      => $duplicateCount
]);

jsonSuccess([
    'source_id'        => $sourceId,
    'total_received'   => count($jobs),
    'new_inserted'     => $insertedCount,
    'updated_existing' => $updatedCount,
    'duplicates_found' => $duplicateCount,
    'log_id'           => $logId
], 'Jobs ingested and synchronized successfully');
