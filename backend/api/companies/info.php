<?php
// =====================================================================
// JobGuard AI - Company Information Retrieval API
// Endpoint: GET /api/companies/info.php?job_id=... | ?company_id=...
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';
require_once dirname(__DIR__, 2) . '/services/CompanyInformationService.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$jobId = trim($_GET['job_id'] ?? '');
$companyId = trim($_GET['company_id'] ?? '');
$job = [];

if ($jobId !== '') {
    $st = $db->prepare("SELECT * FROM jobs WHERE id = :jid LIMIT 1");
    $st->execute([':jid' => $jobId]);
    $job = $st->fetch(PDO::FETCH_ASSOC) ?: [];
    if (empty($job)) jsonError('Job not found', 404);
} elseif ($companyId !== '') {
    $job = ['company_id' => $companyId];
} else {
    jsonError('job_id or company_id is required', 422);
}

$info = CompanyInformationService::getForJob($db, $job);
jsonSuccess($info, 'Company information retrieved');
