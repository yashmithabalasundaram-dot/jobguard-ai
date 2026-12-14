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
require_once dirname(__DIR__, 2) . '/services/NotificationService.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$input = json_decode(file_get_contents('php://input'), true);
$appId = trim($input['application_id'] ?? '');
$status = trim($input['status'] ?? '');
$interviewDate = trim($input['interview_date'] ?? '');
$statusNotes = trim($input['status_notes'] ?? '');

$allowedStatuses = [
    'Submitted',
    'Portal Visited',
    'Under Review',
    'Interview Selected',
    'Interview Scheduled',
    'Offer Received',
    'Accepted',
    'Rejected'
];

if (empty($appId) || empty($status)) {
    jsonError('Missing required fields: application_id and status', 422);
}

if (!in_array($status, $allowedStatuses, true)) {
    jsonError('Invalid status value. Allowed: ' . implode(', ', $allowedStatuses), 422);
}

// Verify ownership & fetch job details
$chkStmt = $db->prepare("
    SELECT a.id, a.job_id, j.title AS job_title, j.company_name
    FROM job_applications a
    JOIN jobs j ON a.job_id = j.id
    WHERE a.id = :aid AND a.user_id = :uid
    LIMIT 1
");
$chkStmt->execute([':aid' => $appId, ':uid' => $currentUser['id']]);
$existing = $chkStmt->fetch();

if (!$existing) {
    jsonError('Application not found or access denied', 404);
}

$updStmt = $db->prepare("
    UPDATE job_applications
    SET status = :status,
        interview_date = :idate,
        status_notes = :notes,
        updated_at = NOW()
    WHERE id = :aid AND user_id = :uid
");
$updStmt->execute([
    ':status' => $status,
    ':idate'  => $interviewDate !== '' ? $interviewDate : null,
    ':notes'  => $statusNotes !== '' ? $statusNotes : null,
    ':aid'    => $appId,
    ':uid'    => $currentUser['id']
]);

// Dispatch multi-channel alerts (In-App + PHPMailer Email + Free WhatsApp) on status updates
if (in_array($status, ['Submitted', 'Under Review', 'Interview Selected', 'Interview Scheduled', 'Offer Received', 'Accepted', 'Rejected'], true)) {
    try {
        $jobTitle = $existing['job_title'];
        $company = $existing['company_name'];
        $notifTitle = "Application Update: $status";
        $notifMsg = match ($status) {
            'Submitted' => "Your application for $jobTitle at $company is confirmed as Submitted.",
            'Under Review' => "Your resume for $jobTitle at $company is now Under Review by the hiring team.",
            'Interview Selected', 'Interview Scheduled' => "Congratulations! You were selected for an interview for $jobTitle at $company" . ($interviewDate ? " ($interviewDate)." : "."),
            'Offer Received', 'Accepted' => "Great news! Your application for $jobTitle at $company reached: $status.",
            'Rejected' => "Your application for $jobTitle at $company was marked as Rejected." . ($statusNotes ? " Note: $statusNotes" : " Keep applying—JobGuard AI has more verified matches for you."),
            default => "Status updated to $status for $jobTitle at $company."
        };
        NotificationService::dispatch(
            $currentUser['id'],
            $notifTitle,
            $notifMsg,
            'application_update',
            ['in_app', 'email', 'whatsapp']
        );
    } catch (Exception $e) {
        // Non-critical notification failure
    }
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
