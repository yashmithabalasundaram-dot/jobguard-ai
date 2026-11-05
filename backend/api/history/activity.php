<?php
// =====================================================================
// JobGuard AI - User Activity & History API
// Endpoint: GET / POST /api/history/activity.php
// Manages search history, recently viewed jobs, and audit timeline
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();
$userId = $currentUser['id'];

$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'GET') {
    $section = $_GET['section'] ?? 'all';

    $response = [];

    // 1. Search History
    if ($section === 'all' || $section === 'searches') {
        $sStmt = $db->prepare("
            SELECT query, MAX(searched_at) as last_searched_at, COUNT(*) as search_count
            FROM search_history
            WHERE user_id = :uid
            GROUP BY query
            ORDER BY last_searched_at DESC
            LIMIT 20
        ");
        $sStmt->execute([':uid' => $userId]);
        $response['searches'] = $sStmt->fetchAll();
    }

    // 2. Recently Viewed Jobs
    if ($section === 'all' || $section === 'viewed_jobs') {
        $vStmt = $db->prepare("
            SELECT rv.job_id, rv.viewed_at, j.title, j.company_name, j.location, j.type as job_type, j.salary as salary_range, j.company_logo
            FROM recently_viewed_jobs rv
            JOIN jobs j ON rv.job_id = j.id
            WHERE rv.user_id = :uid
            ORDER BY rv.viewed_at DESC
            LIMIT 20
        ");
        $vStmt->execute([':uid' => $userId]);
        $response['recently_viewed_jobs'] = $vStmt->fetchAll();
    }

    // 3. Application History
    if ($section === 'all' || $section === 'applications') {
        $aStmt = $db->prepare("
            SELECT ja.id, ja.job_id, ja.status, ja.applied_date, ja.created_at, ja.updated_at,
                   j.title, j.company_name, j.location, j.company_logo
            FROM job_applications ja
            JOIN jobs j ON ja.job_id = j.id
            WHERE ja.user_id = :uid
            ORDER BY ja.created_at DESC
            LIMIT 20
        ");
        $aStmt->execute([':uid' => $userId]);
        $apps = $aStmt->fetchAll();

        // Fetch status history events for each application
        foreach ($apps as &$app) {
            $hStmt = $db->prepare("
                SELECT status, created_at, notes
                FROM application_status_history
                WHERE application_id = :aid
                ORDER BY created_at ASC
            ");
            $hStmt->execute([':aid' => $app['id']]);
            $app['history_timeline'] = $hStmt->fetchAll();
        }
        $response['applications'] = $apps;
    }

    // 4. Resume Upload History
    if ($section === 'all' || $section === 'resumes') {
        $rStmt = $db->prepare("
            SELECT r.id, r.file_name, r.file_size, r.is_default as is_primary, r.created_at as uploaded_at,
                   ra.overall_score as ats_score
            FROM resumes r
            LEFT JOIN resume_analysis ra ON r.id = ra.resume_id
            WHERE r.user_id = :uid
            ORDER BY r.created_at DESC
            LIMIT 10
        ");
        $rStmt->execute([':uid' => $userId]);
        $response['resumes'] = $rStmt->fetchAll();
    }

    // 5. Activity Audit Logs
    if ($section === 'all' || $section === 'logs') {
        $lStmt = $db->prepare("
            SELECT id, activity_type, description, metadata, created_at
            FROM user_activity_logs
            WHERE user_id = :uid
            ORDER BY created_at DESC
            LIMIT 25
        ");
        $lStmt->execute([':uid' => $userId]);
        $response['activity_logs'] = $lStmt->fetchAll();
    }

    // 6. AI Resume & Skill Analysis History
    if ($section === 'all' || $section === 'ai_history') {
        $aiStmt = $db->prepare("
            SELECT ra.id, ra.resume_id, ra.overall_score as ats_score, ra.analyzed_at as created_at,
                   r.file_name
            FROM resume_analysis ra
            JOIN resumes r ON ra.resume_id = r.id
            WHERE r.user_id = :uid
            ORDER BY ra.analyzed_at DESC
            LIMIT 10
        ");
        $aiStmt->execute([':uid' => $userId]);
        $response['ai_analysis_history'] = $aiStmt->fetchAll();
    }

    sendJsonResponse(200, true, "User activity and history retrieved", $response);
}

if ($method === 'POST') {
    $rawInput = file_get_contents('php://input');
    $data = json_decode($rawInput, true) ?: [];
    $action = $_GET['action'] ?? ($data['action'] ?? '');

    // Record a job view
    if ($action === 'record_view') {
        $jobId = trim($data['job_id'] ?? '');
        if (empty($jobId)) {
            sendJsonResponse(400, false, "job_id is required to record view");
        }

        // Verify job exists
        $jCheck = $db->prepare("SELECT id FROM jobs WHERE id = :jid LIMIT 1");
        $jCheck->execute([':jid' => $jobId]);
        if (!$jCheck->fetch()) {
            sendJsonResponse(404, false, "Job does not exist");
        }

        $viewId = 'view_' . bin2hex(random_bytes(10));
        $vStmt = $db->prepare("
            INSERT INTO recently_viewed_jobs (id, user_id, job_id, viewed_at)
            VALUES (:id, :uid, :jid, NOW())
            ON DUPLICATE KEY UPDATE viewed_at = NOW()
        ");
        $vStmt->execute([
            ':id' => $viewId,
            ':uid' => $userId,
            ':jid' => $jobId
        ]);

        sendJsonResponse(200, true, "Job view recorded successfully");
    }

    // Clear search history
    if ($action === 'clear_search_history') {
        $del = $db->prepare("DELETE FROM search_history WHERE user_id = :uid");
        $del->execute([':uid' => $userId]);

        // Log activity
        $actId = 'act_' . bin2hex(random_bytes(10));
        $actStmt = $db->prepare("
            INSERT INTO user_activity_logs (id, user_id, activity_type, description)
            VALUES (:id, :uid, 'search_history_cleared', 'Cleared search keywords history')
        ");
        $actStmt->execute([':id' => $actId, ':uid' => $userId]);

        sendJsonResponse(200, true, "Search history cleared successfully");
    }

    sendJsonResponse(400, false, "Invalid action specified");
}

sendJsonResponse(405, false, "Method not allowed");
