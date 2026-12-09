<?php
// =====================================================================
// JobGuard AI - User Login API
// Endpoint: POST /api/auth/login.php
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonError('Method Not Allowed. Use POST.', 405);
}

$input = getJsonInput();
$missing = requireFields($input, ['email', 'password']);
if (!empty($missing)) {
    jsonError('Missing required fields: ' . implode(', ', $missing), 422);
}

$identifier = strtolower(trim($input['email']));
$password   = trim($input['password']);
if (str_contains($identifier, '@')) {
    if (!filter_var($identifier, FILTER_VALIDATE_EMAIL)) {
        jsonError('Please enter a valid email address', 422);
    }
    $domain = strtolower(substr(strrchr($identifier, '@'), 1) ?: '');
    if ($domain === '' || (!checkdnsrr($domain, 'MX') && !checkdnsrr($domain, 'A'))) {
        jsonError('This email domain does not exist. Please enter a valid email address.', 422);
    }
}
$phoneNorm  = preg_replace('/[^\d+]/', '', $identifier);
$phoneDigits = preg_replace('/\D/', '', $phoneNorm);
$last10 = strlen($phoneDigits) >= 10 ? substr($phoneDigits, -10) : '';

$db = getDatabaseConnection();

if ($last10 !== '' && !str_contains($identifier, '@')) {
    $stmt = $db->prepare("
        SELECT u.id, u.full_name, u.email, u.phone, u.password_hash, u.is_verified,
               u.auth_token, u.token_expires_at,
               p.headline, p.bio, p.location, p.profile_completion_pct
        FROM users u
        LEFT JOIN user_profiles p ON u.id = p.user_id
        WHERE RIGHT(REGEXP_REPLACE(COALESCE(u.phone, ''), '[^0-9]', ''), 10) = :last10
        LIMIT 1
    ");
    $stmt->execute([':last10' => $last10]);
} else {
    $stmt = $db->prepare("
        SELECT u.id, u.full_name, u.email, u.phone, u.password_hash, u.is_verified,
               u.auth_token, u.token_expires_at,
               p.headline, p.bio, p.location, p.profile_completion_pct
        FROM users u
        LEFT JOIN user_profiles p ON u.id = p.user_id
        WHERE LOWER(u.email) = :email
        LIMIT 1
    ");
    $stmt->execute([':email' => $identifier]);
}
$user = $stmt->fetch();

if (!$user || !password_verify($password, $user['password_hash'])) {
    jsonError('Invalid email/phone or password', 401);
}

// Reuse active non-expired token so logging in on Web/another device doesn't log out mobile
$existingToken = $user['auth_token'] ?? '';
$expiresAt = $user['token_expires_at'] ?? null;
$hasValidToken = !empty($existingToken) && (empty($expiresAt) || strtotime($expiresAt) > time());
$newToken = $hasValidToken ? $existingToken : bin2hex(random_bytes(32));

$updateStmt = $db->prepare("
    UPDATE users 
    SET auth_token = :token, token_expires_at = DATE_ADD(NOW(), INTERVAL 30 DAY) 
    WHERE id = :id
");
$updateStmt->execute([
    ':token' => $newToken,
    ':id'    => $user['id']
]);

// Strip password hash from response
unset($user['password_hash']);

jsonSuccess([
    'token' => $newToken,
    'user'  => $user
], 'Login successful');
