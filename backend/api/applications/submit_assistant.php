<?php
// =====================================================================
// JobGuard AI - Authorised Application Assistant Submission API
// Endpoint: POST /api/applications/submit_assistant.php
// Accepts JSON or multipart/form-data (with actual PDF resume file).
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';
require_once dirname(__DIR__, 2) . '/services/ApplicationSubmissionService.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonError('Method Not Allowed. Use POST.', 405);
}

$currentUser = requireAuth();
$db = getDatabaseConnection();

// Support both multipart/form-data (actual PDF file) and application/json
$contentType = $_SERVER['CONTENT_TYPE'] ?? '';
if (stripos($contentType, 'multipart/form-data') !== false) {
    $jobId = trim((string)($_POST['job_id'] ?? ''));
    $resumeId = trim((string)($_POST['resume_id'] ?? ''));
    $answers = json_decode((string)($_POST['answers_json'] ?? '{}'), true) ?: [];
    $fieldMappings = json_decode((string)($_POST['field_mappings_json'] ?? '{}'), true) ?: [];
    $userConfirmed = filter_var($_POST['user_confirmed'] ?? false, FILTER_VALIDATE_BOOLEAN);
    $saveToProfile = filter_var($_POST['save_to_profile'] ?? false, FILTER_VALIDATE_BOOLEAN);
} else {
    $input = json_decode(file_get_contents('php://input'), true) ?: [];
    $jobId = trim((string)($input['job_id'] ?? ''));
    $resumeId = trim((string)($input['resume_id'] ?? ''));
    $answers = is_array($input['answers'] ?? null) ? $input['answers'] : [];
    $fieldMappings = is_array($input['field_mappings'] ?? null) ? $input['field_mappings'] : [];
    $userConfirmed = !empty($input['user_confirmed']);
    $saveToProfile = !empty($input['save_to_profile']);
}

if ($jobId === '') {
    jsonError('job_id is required', 422);
}

$jStmt = $db->prepare("SELECT * FROM jobs WHERE id = :jid LIMIT 1");
$jStmt->execute([':jid' => $jobId]);
$job = $jStmt->fetch(PDO::FETCH_ASSOC);
if (!$job) {
    jsonError('Job vacancy not found', 404);
}

// Validate & store uploaded PDF resume if attached via multipart
$resumeFileName = '';
$resumeFilePath = '';
if (!empty($_FILES['resume_file']) && $_FILES['resume_file']['error'] === UPLOAD_ERR_OK) {
    $tmpPath = $_FILES['resume_file']['tmp_name'];
    $origName = basename($_FILES['resume_file']['name']);
    $sizeBytes = intval($_FILES['resume_file']['size']);
    $ext = strtolower(pathinfo($origName, PATHINFO_EXTENSION));
    $magic = file_get_contents($tmpPath, false, null, 0, 4);

    if (!in_array($ext, ['pdf', 'doc', 'docx'], true) || ($ext === 'pdf' && $magic !== '%PDF')) {
        jsonError('Invalid resume file. Please attach a valid PDF or Word document.', 422);
    }
    if ($sizeBytes > 5 * 1024 * 1024) {
        jsonError('Resume file exceeds the 5MB maximum size.', 422);
    }

    $uploadDir = dirname(__DIR__, 2) . '/uploads/resumes';
    if (!is_dir($uploadDir)) {
        mkdir($uploadDir, 0755, true);
    }
    $safeFile = $currentUser['id'] . '_' . time() . '_' . preg_replace('/[^a-zA-Z0-9._-]/', '_', $origName);
    $dest = $uploadDir . '/' . $safeFile;
    if (move_uploaded_file($tmpPath, $dest)) {
        $resumeFileName = $origName;
        $resumeFilePath = $dest;
    }
} elseif ($resumeId !== '') {
    $rStmt = $db->prepare("SELECT file_name, file_path FROM resumes WHERE id = :rid AND user_id = :uid LIMIT 1");
    $rStmt->execute([':rid' => $resumeId, ':uid' => $currentUser['id']]);
    $rRow = $rStmt->fetch(PDO::FETCH_ASSOC);
    if ($rRow) {
        $resumeFileName = (string)$rRow['file_name'];
        $resumeFilePath = (string)$rRow['file_path'];
    }
}

// Save reusable missing details to user profile ONLY if user explicitly permitted
if ($saveToProfile) {
    if (!empty($answers['phone_number'])) {
        $db->prepare("UPDATE users SET phone = :p WHERE id = :uid")->execute([':p' => trim($answers['phone_number']), ':uid' => $currentUser['id']]);
    }
    if (!empty($answers['address'])) {
        $db->prepare("UPDATE user_profiles SET location = :loc WHERE user_id = :uid")->execute([':loc' => trim($answers['address']), ':uid' => $currentUser['id']]);
    }
}

$result = ApplicationSubmissionService::submit($db, $currentUser, $job, [
    'answers'          => $answers,
    'field_mappings'   => $fieldMappings,
    'resume_id'        => $resumeId,
    'resume_file_name' => $resumeFileName,
    'resume_file_path' => $resumeFilePath,
    'user_confirmed'   => $userConfirmed
]);

if (empty($result['success'])) {
    jsonError($result['message'] ?? 'Submission failed', $result['http_code'] ?? 400, $result);
}

jsonSuccess($result, $result['message']);
