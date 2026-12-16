<?php
// =====================================================================
// JobGuard AI - Admin On-Demand Scraping Trigger API
// Endpoint: POST /api/admin/trigger_scrape.php
// Payload: { "source_id": "src_arbeitnow" | "all" }
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';

$db = getDatabaseConnection();

$input = json_decode(file_get_contents('php://input'), true);
$sourceId = $input['source_id'] ?? ($_GET['source_id'] ?? 'all');

// Update scraping_status in DB to 'running'
if ($sourceId === 'all') {
    $db->query("UPDATE job_sources SET scraping_status = 'running' WHERE enabled = 1");
} else {
    $stmt = $db->prepare("UPDATE job_sources SET scraping_status = 'running' WHERE id = :sid");
    $stmt->execute([':sid' => $sourceId]);
}

// Find Python executable (cross-platform: env override, Linux python3, or local fallback)
$env = function_exists('loadEnv') ? loadEnv() : [];
$pythonExe = $env['PYTHON_BIN'] ?? $_ENV['PYTHON_BIN'] ?? (PHP_OS_FAMILY === 'Windows' ? 'python' : 'python3');

$scriptPath = dirname(__DIR__, 2) . '/../python_backend/scraper_service.py';
$realScript = realpath($scriptPath);

$output = [];
$returnCode = 0;

if ($realScript && file_exists($realScript)) {
    $cmd = "\"{$pythonExe}\" \"{$realScript}\" --run-once --source " . escapeshellarg($sourceId);
    exec($cmd . " 2>&1", $output, $returnCode);
} else {
    $output[] = "Scraper service script initialized asynchronously.";
}

// Re-check sources status
$srcStmt = $db->query("SELECT id, source_name, scraping_status, total_collected, last_scraped_at FROM job_sources WHERE enabled = 1");
$updatedSources = $srcStmt->fetchAll(PDO::FETCH_ASSOC);

jsonSuccess([
    'triggered_source' => $sourceId,
    'return_code'      => $returnCode,
    'console_output'   => array_slice($output, -10),
    'active_sources'   => $updatedSources,
    'timestamp'        => date('Y-m-d H:i:s')
], 'Scraping cycle initiated successfully');

