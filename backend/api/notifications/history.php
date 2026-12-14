<?php
// =====================================================================
// JobGuard AI - Email Notification History API
// Endpoint: GET /api/notifications/history.php
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';
require_once dirname(__DIR__, 2) . '/services/EmailNotificationService.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();
EmailNotificationService::ensureHistoryTable($db);

$st = $db->prepare("
    SELECT id, application_id, email_recipient, email_subject, notification_type,
           sending_status, retry_count, sent_at, failure_reason, created_at
    FROM email_notification_history
    WHERE user_id = :uid
    ORDER BY created_at DESC
    LIMIT 50
");
$st->execute([':uid' => $currentUser['id']]);
$rows = $st->fetchAll(PDO::FETCH_ASSOC);

jsonSuccess($rows, 'Email notification history retrieved');
