<?php
// =====================================================================
// JobGuard AI - Permanent Account & User Data Deletion API
// Endpoint: POST /api/auth/delete_account.php (also accepts DELETE)
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';
if ($method !== 'POST' && $method !== 'DELETE') {
    jsonError('Method Not Allowed. Use POST or DELETE.', 405);
}

$currentUser = requireAuth();
$userId = $currentUser['id'];
$userEmail = $currentUser['email'] ?? '';

$db = getDatabaseConnection();

// Collect uploaded file paths before deleting DB rows
$filesToDelete = [];
try {
    $rStmt = $db->prepare("SELECT file_path FROM resumes WHERE user_id = :uid");
    $rStmt->execute([':uid' => $userId]);
    foreach ($rStmt->fetchAll(PDO::FETCH_COLUMN) as $path) {
        if ($path) $filesToDelete[] = $path;
    }
} catch (Throwable $e) {}

try {
    $vStmt = $db->prepare("SELECT file_path FROM office_documents WHERE user_id = :uid");
    $vStmt->execute([':uid' => $userId]);
    foreach ($vStmt->fetchAll(PDO::FETCH_COLUMN) as $path) {
        if ($path) $filesToDelete[] = $path;
    }
} catch (Throwable $e) {}

try {
    $db->beginTransaction();

    // Clean dependent child records first
    $subDeletes = [
        "DELETE m FROM ai_messages m INNER JOIN ai_conversations c ON m.conversation_id = c.id WHERE c.user_id = :uid",
        "DELETE h FROM application_status_history h INNER JOIN job_applications a ON h.application_id = a.id WHERE a.user_id = :uid",
        "DELETE t FROM user_roadmap_tasks t INNER JOIN user_roadmaps r ON t.roadmap_id = r.id WHERE r.user_id = :uid"
    ];
    foreach ($subDeletes as $sql) {
        try {
            $db->prepare($sql)->execute([':uid' => $userId]);
        } catch (Throwable $e) {}
    }

    $userTables = [
        'ai_conversations',
        'ai_match_results',
        'application_assistant_submissions',
        'cover_letters',
        'customized_resumes',
        'education_details',
        'email_notification_history',
        'job_alert_logs',
        'job_applications',
        'notification_delivery_logs',
        'notification_preferences',
        'notifications',
        'office_documents',
        'recently_viewed_jobs',
        'resume_analysis',
        'resumes',
        'saved_jobs',
        'search_history',
        'user_activity_logs',
        'user_assessment_attempts',
        'user_job_matches',
        'user_preferences',
        'user_profiles',
        'user_roadmaps',
        'user_skills'
    ];
    foreach ($userTables as $table) {
        try {
            $db->prepare("DELETE FROM `{$table}` WHERE user_id = :uid")->execute([':uid' => $userId]);
        } catch (Throwable $e) {}
    }

    if ($userEmail !== '') {
        try {
            $db->prepare("DELETE FROM password_reset_tokens WHERE email = :email")->execute([':email' => $userEmail]);
        } catch (Throwable $e) {}
    }

    $delUser = $db->prepare("DELETE FROM users WHERE id = :uid");
    $delUser->execute([':uid' => $userId]);

    $db->commit();
} catch (Throwable $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Failed to delete account. Please try again.', 500);
}

// Remove physical resume and encrypted Vault files from disk
foreach ($filesToDelete as $filePath) {
    if (is_string($filePath) && $filePath !== '' && file_exists($filePath) && is_file($filePath)) {
        @unlink($filePath);
    }
}

jsonSuccess(null, 'Your account and all associated data have been permanently deleted.');
