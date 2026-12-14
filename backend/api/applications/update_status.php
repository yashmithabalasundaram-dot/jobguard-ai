<?php
// =====================================================================
// JobGuard AI - Update Job Application Status API
// Endpoint: POST /api/applications/update_status.php
// Payload: { "application_id": "...", "status": "Interview Selected", "interview_date": "...", "status_notes": "..." }
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';
require_once dirname(__DIR__, 2) . '/services/ApplicationStatusService.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$input = json_decode(file_get_contents('php://input'), true);
$appId = trim($input['application_id'] ?? '');
$status = trim($input['status'] ?? '');
$interviewDate = trim($input['interview_date'] ?? '');
$statusNotes = trim($input['status_notes'] ?? '');

$allowedStatuses = ApplicationStatusService::ALLOWED_STATUSES;

if (empty($appId) || empty($status)) {
    jsonError('Missing required fields: application_id and status', 422);
}

if (!in_array($status, $allowedStatuses, true)) {
    jsonError('Invalid status value. Allowed: ' . implode(', ', $allowedStatuses), 422);
}

$tr = ApplicationStatusService::transition($db, $currentUser, $appId, $status, $interviewDate, $statusNotes);
if (empty($tr['success'])) {
    jsonError($tr['message'] ?? 'Status update failed', $tr['http_code'] ?? 400);
}

// Fetch and return updated row
$retStmt = $db->prepare("
    SELECT a.id, a.job_id, a.resume_id, a.cover_note, a.status, a.interview_date, a.status_notes,
           a.applied_date, a.application_method, a.updated_at,
           j.title AS job_title, j.company_name, j.company_logo,
           j.location, j.work_mode, j.salary, j.external_url
    FROM job_applications a
    JOIN jobs j ON a.job_id = j.id
    WHERE a.id = :aid
    LIMIT 1
");
$retStmt->execute([':aid' => $appId]);
$row = $retStmt->fetch();

jsonSuccess([
    'id'                => $row['id'],
    'jobId'             => $row['job_id'],
    'jobTitle'          => $row['job_title'],
    'companyName'       => $row['company_name'],
    'companyLogo'       => $row['company_logo'] ?: '',
    'location'          => $row['location'] ?: 'Remote',
    'workMode'          => $row['work_mode'] ?: 'Remote',
    'salary'            => $row['salary'] ?: 'Competitive',
    'externalUrl'       => $row['external_url'] ?: '',
    'appliedDate'       => $row['applied_date'],
    'status'            => $row['status'],
    'interviewDate'     => $row['interview_date'] ?: '',
    'statusNotes'       => $row['status_notes'] ?: '',
    'applicationMethod' => $row['application_method'] ?: 'integrated',
    'updatedAt'         => $row['updated_at'] ?: '',
    'resumeId'          => $row['resume_id'] ?: '',
    'coverNote'         => $row['cover_note'] ?: '',
    'isDemo'            => false
], 'Application status updated successfully');
