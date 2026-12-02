<?php
// =====================================================================
// JobGuard AI - Admin Scraping Status & System Monitor API
// Endpoint: GET /api/admin/scraping_status.php
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';

$db = getDatabaseConnection();

// Aggregate vacancy statistics
$totalJobs = intval($db->query("SELECT COUNT(*) FROM jobs")->fetchColumn());
$activeJobs = intval($db->query("SELECT COUNT(*) FROM jobs WHERE is_active = 1")->fetchColumn());
$expiredJobs = intval($db->query("SELECT COUNT(*) FROM jobs WHERE is_active = 0")->fetchColumn());
$scamFlagged = intval($db->query("SELECT COUNT(*) FROM jobs WHERE is_scam_flagged = 1")->fetchColumn());

// Query supported sources
$srcStmt = $db->query("
    SELECT id, source_name, source_type, base_url, enabled, 
           scraping_status, last_scraped_at, total_collected, scrape_interval_minutes, error_message
    FROM job_sources
    ORDER BY total_collected DESC
");
$sources = $srcStmt->fetchAll(PDO::FETCH_ASSOC);

// Query recent scraping logs
$logStmt = $db->query("
    SELECT l.*, s.source_name 
    FROM scraping_logs l
    LEFT JOIN job_sources s ON l.source_id = s.id
    ORDER BY l.started_at DESC
    LIMIT 20
");
$logs = $logStmt->fetchAll(PDO::FETCH_ASSOC);

// Deduplication metrics
$totalDuplicatesBlocked = intval($db->query("SELECT COALESCE(SUM(duplicate_count), 0) FROM scraping_logs")->fetchColumn());

jsonSuccess([
    'overview' => [
        'total_vacancies'          => $totalJobs,
        'active_vacancies'         => $activeJobs,
        'expired_vacancies'        => $expiredJobs,
        'flagged_suspicious'       => $scamFlagged,
        'supported_sources_count'  => count($sources),
        'total_duplicates_resolved'=> $totalDuplicatesBlocked,
        'system_status'            => 'Operational',
        'last_updated'             => date('Y-m-d H:i:s')
    ],
    'sources' => $sources,
    'recent_logs' => $logs
], 'Admin scraping status retrieved successfully');

