<?php
// =====================================================================
// JobGuard AI - Career Preferences API
// Endpoint: GET /api/profile/preferences.php
//           POST /api/profile/preferences.php
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $stmt = $db->prepare("
        SELECT preferred_roles, preferred_locations, preferred_types, expected_salary, 
               consent_shared_with_companies, notifications_enabled 
        FROM user_preferences 
        WHERE user_id = :id
    ");
    $stmt->execute([':id' => $currentUser['id']]);
    $raw = $stmt->fetch(PDO::FETCH_ASSOC);
    $prefs = [
        'preferred_roles' => $raw['preferred_roles'] ?? '',
        'preferred_locations' => $raw['preferred_locations'] ?? '',
        'preferred_types' => $raw['preferred_types'] ?? '',
        'expected_salary' => $raw['expected_salary'] ?? '',
        'consent_shared_with_companies' => !empty($raw) ? (bool)$raw['consent_shared_with_companies'] : true,
        'notifications_enabled' => !empty($raw) ? (bool)$raw['notifications_enabled'] : true
    ];
    jsonSuccess($prefs, 'Preferences retrieved');
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $input = getJsonInput();

    // 1. Fetch existing preferences to prevent wiping out unsupplied fields
    $pStmt = $db->prepare("SELECT * FROM user_preferences WHERE user_id = :id");
    $pStmt->execute([':id' => $currentUser['id']]);
    $existing = $pStmt->fetch(PDO::FETCH_ASSOC) ?: [];

    // 2. Safely resolve inputs
    $roles = array_key_exists('preferred_roles', $input) && $input['preferred_roles'] !== null
        ? sanitizeString(is_array($input['preferred_roles']) ? implode(', ', $input['preferred_roles']) : $input['preferred_roles']) 
        : ($existing['preferred_roles'] ?? '');

    $locations = array_key_exists('preferred_locations', $input) && $input['preferred_locations'] !== null
        ? sanitizeString(is_array($input['preferred_locations']) ? implode(', ', $input['preferred_locations']) : $input['preferred_locations']) 
        : ($existing['preferred_locations'] ?? '');

    $types = array_key_exists('preferred_types', $input) && $input['preferred_types'] !== null
        ? sanitizeString($input['preferred_types']) 
        : ($existing['preferred_types'] ?? '');

    $salary = array_key_exists('expected_salary', $input) && $input['expected_salary'] !== null
        ? sanitizeString($input['expected_salary']) 
        : ($existing['expected_salary'] ?? '');

    $consent = array_key_exists('consent_shared_with_companies', $input) && $input['consent_shared_with_companies'] !== null
        ? ($input['consent_shared_with_companies'] ? 1 : 0) 
        : (isset($existing['consent_shared_with_companies']) ? (int)$existing['consent_shared_with_companies'] : 1);

    $notifEnabled = array_key_exists('notifications_enabled', $input) && $input['notifications_enabled'] !== null
        ? ($input['notifications_enabled'] ? 1 : 0) 
        : (isset($existing['notifications_enabled']) ? (int)$existing['notifications_enabled'] : 1);

    $stmt = $db->prepare("
        INSERT INTO user_preferences (user_id, preferred_roles, preferred_locations, preferred_types, expected_salary, consent_shared_with_companies, notifications_enabled)
        VALUES (:id, :roles, :locations, :types, :salary, :consent, :notif)
        ON DUPLICATE KEY UPDATE
            preferred_roles = VALUES(preferred_roles),
            preferred_locations = VALUES(preferred_locations),
            preferred_types = VALUES(preferred_types),
            expected_salary = VALUES(expected_salary),
            consent_shared_with_companies = VALUES(consent_shared_with_companies),
            notifications_enabled = VALUES(notifications_enabled),
            updated_at = NOW()
    ");
    $stmt->execute([
        ':id'        => $currentUser['id'],
        ':roles'     => $roles,
        ':locations' => $locations,
        ':types'     => $types,
        ':salary'    => $salary,
        ':consent'   => $consent,
        ':notif'     => $notifEnabled
    ]);

    jsonSuccess([
        'preferred_roles' => $roles,
        'preferred_locations' => $locations,
        'preferred_types' => $types,
        'expected_salary' => $salary,
        'consent_shared_with_companies' => (bool)$consent,
        'notifications_enabled' => (bool)$notifEnabled
    ], 'Preferences saved successfully');
}

jsonError('Method Not Allowed', 405);
