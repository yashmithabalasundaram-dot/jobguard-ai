<?php
// =====================================================================
// JobGuard AI - Notification Dispatch API
// Endpoint: POST /api/notifications/dispatch.php
// Triggers multi-channel notification (Email, WhatsApp, In-App)
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';
require_once dirname(__DIR__, 2) . '/services/NotificationService.php';

$currentUser = requireAuth();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    sendJsonResponse(405, false, "Method not allowed. Use POST.");
}

$rawInput = file_get_contents('php://input');
$data = json_decode($rawInput, true);

if (!is_array($data)) {
    sendJsonResponse(400, false, "Invalid JSON payload provided");
}

$title = trim($data['title'] ?? '');
$message = trim($data['message'] ?? '');
$type = trim($data['type'] ?? 'general');
$channels = isset($data['channels']) && is_array($data['channels']) ? $data['channels'] : ['in_app', 'email', 'whatsapp'];

if (empty($title) || empty($message)) {
    sendJsonResponse(400, false, "Notification title and message are required");
}

$res = NotificationService::dispatch($currentUser['id'], $title, $message, $type, $channels);

sendJsonResponse(200, true, "Notification dispatched successfully", $res);
