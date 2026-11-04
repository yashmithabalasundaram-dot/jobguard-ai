<?php
// =====================================================================
// JobGuard AI - Notification Preferences API
// Endpoint: GET / POST /api/notifications/preferences.php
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
    $stmt = $db->prepare("SELECT * FROM notification_preferences WHERE user_id = :uid LIMIT 1");
    $stmt->execute([':uid' => $userId]);
    $prefs = $stmt->fetch();

    if (!$prefs) {
        // Fetch user's registered phone
        $uStmt = $db->prepare("SELECT phone FROM users WHERE id = :uid LIMIT 1");
        $uStmt->execute([':uid' => $userId]);
        $u = $uStmt->fetch();
        $defaultPhone = $u ? ($u['phone'] ?? '') : '';

        // Create default preference record
        $ins = $db->prepare("
            INSERT INTO notification_preferences 
                (user_id, email_alerts_enabled, whatsapp_alerts_enabled, in_app_alerts_enabled, preferred_roles, preferred_locations, min_salary, whatsapp_number, consent_given_at)
            VALUES 
                (:uid, 1, 0, 1, '', '', '', :phone, NULL)
        ");
        $ins->execute([
            ':uid' => $userId,
            ':phone' => $defaultPhone
        ]);

        $stmt->execute([':uid' => $userId]);
        $prefs = $stmt->fetch();
    }

    sendJsonResponse(200, true, "Notification preferences retrieved", [
        'user_id' => $prefs['user_id'],
        'email_alerts_enabled' => (bool)$prefs['email_alerts_enabled'],
        'whatsapp_alerts_enabled' => (bool)$prefs['whatsapp_alerts_enabled'],
        'in_app_alerts_enabled' => (bool)$prefs['in_app_alerts_enabled'],
        'preferred_roles' => $prefs['preferred_roles'] ?? '',
        'preferred_locations' => $prefs['preferred_locations'] ?? '',
        'min_salary' => $prefs['min_salary'] ?? '',
        'whatsapp_number' => $prefs['whatsapp_number'] ?? '',
        'whatsapp_verified' => (bool)$prefs['whatsapp_verified'],
        'consent_given_at' => $prefs['consent_given_at']
    ]);
}

if ($method === 'POST' || $method === 'PUT') {
    $rawInput = file_get_contents('php://input');
    $data = json_decode($rawInput, true);

    if (!is_array($data)) {
        sendJsonResponse(400, false, "Invalid JSON payload provided");
    }

    // Existing preferences
    $check = $db->prepare("SELECT * FROM notification_preferences WHERE user_id = :uid LIMIT 1");
    $check->execute([':uid' => $userId]);
    $existing = $check->fetch();

    $emailEnabled = isset($data['email_alerts_enabled']) ? ($data['email_alerts_enabled'] ? 1 : 0) : ($existing ? $existing['email_alerts_enabled'] : 1);
    $whatsappEnabled = isset($data['whatsapp_alerts_enabled']) ? ($data['whatsapp_alerts_enabled'] ? 1 : 0) : ($existing ? $existing['whatsapp_alerts_enabled'] : 0);
    $inAppEnabled = isset($data['in_app_alerts_enabled']) ? ($data['in_app_alerts_enabled'] ? 1 : 0) : ($existing ? $existing['in_app_alerts_enabled'] : 1);
    $preferredRoles = isset($data['preferred_roles']) ? trim($data['preferred_roles']) : ($existing['preferred_roles'] ?? '');
    $preferredLocations = isset($data['preferred_locations']) ? trim($data['preferred_locations']) : ($existing['preferred_locations'] ?? '');
    $minSalary = isset($data['min_salary']) ? trim($data['min_salary']) : ($existing['min_salary'] ?? '');
    $whatsappNumber = isset($data['whatsapp_number']) ? trim($data['whatsapp_number']) : ($existing['whatsapp_number'] ?? '');
    
    // Consent tracking
    $consentAt = ($whatsappEnabled == 1) ? date('Y-m-d H:i:s') : ($existing['consent_given_at'] ?? null);

    $upsert = $db->prepare("
        INSERT INTO notification_preferences 
            (user_id, email_alerts_enabled, whatsapp_alerts_enabled, in_app_alerts_enabled, preferred_roles, preferred_locations, min_salary, whatsapp_number, consent_given_at)
        VALUES 
            (:uid, :email, :wa, :in_app, :roles, :locs, :salary, :wanum, :consent)
        ON DUPLICATE KEY UPDATE 
            email_alerts_enabled = VALUES(email_alerts_enabled),
            whatsapp_alerts_enabled = VALUES(whatsapp_alerts_enabled),
            in_app_alerts_enabled = VALUES(in_app_alerts_enabled),
            preferred_roles = VALUES(preferred_roles),
            preferred_locations = VALUES(preferred_locations),
            min_salary = VALUES(min_salary),
            whatsapp_number = VALUES(whatsapp_number),
            consent_given_at = VALUES(consent_given_at),
            updated_at = NOW()
    ");

    $upsert->execute([
        ':uid' => $userId,
        ':email' => $emailEnabled,
        ':wa' => $whatsappEnabled,
        ':in_app' => $inAppEnabled,
        ':roles' => $preferredRoles,
        ':locs' => $preferredLocations,
        ':salary' => $minSalary,
        ':wanum' => $whatsappNumber,
        ':consent' => $consentAt
    ]);

    // Log activity
    $actId = 'act_' . bin2hex(random_bytes(10));
    $actStmt = $db->prepare("
        INSERT INTO user_activity_logs (id, user_id, activity_type, description, metadata)
        VALUES (:id, :uid, 'notification_settings_updated', 'Updated notification alerts and preferences', :meta)
    ");
    $actStmt->execute([
        ':id' => $actId,
        ':uid' => $userId,
        ':meta' => json_encode(['email' => $emailEnabled, 'whatsapp' => $whatsappEnabled, 'in_app' => $inAppEnabled])
    ]);

    sendJsonResponse(200, true, "Notification preferences updated successfully", [
        'user_id' => $userId,
        'email_alerts_enabled' => (bool)$emailEnabled,
        'whatsapp_alerts_enabled' => (bool)$whatsappEnabled,
        'in_app_alerts_enabled' => (bool)$inAppEnabled,
        'preferred_roles' => $preferredRoles,
        'preferred_locations' => $preferredLocations,
        'min_salary' => $minSalary,
        'whatsapp_number' => $whatsappNumber,
        'consent_given_at' => $consentAt
    ]);
}

sendJsonResponse(405, false, "Method not allowed");
