<?php
// =====================================================================
// JobGuard AI - Verify Email API
// Endpoint: POST /api/auth/verify_email.php
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonError('Method Not Allowed. Use POST.', 405);
}

$input = getJsonInput();
$missing = requireFields($input, ['otp_code']);
if (!empty($missing)) {
    jsonError('Missing required field: otp_code', 422);
}

$otpCode = trim($input['otp_code']);
$email = !empty($input['email']) ? strtolower(trim($input['email'])) : null;

$db = getDatabaseConnection();

// Check if authenticated via Bearer token OR email provided (with MySQL-native expiry check)
$user = null;
$token = getBearerToken();
if ($token) {
    $stmt = $db->prepare("
        SELECT id, email, is_verified, verification_otp,
               CASE WHEN otp_expires_at IS NOT NULL AND otp_expires_at < NOW() THEN 1 ELSE 0 END AS is_expired
        FROM users WHERE auth_token = :token LIMIT 1
    ");
    $stmt->execute([':token' => $token]);
    $user = $stmt->fetch();
}
if (!$user && $email) {
    $stmt = $db->prepare("
        SELECT id, email, is_verified, verification_otp,
               CASE WHEN otp_expires_at IS NOT NULL AND otp_expires_at < NOW() THEN 1 ELSE 0 END AS is_expired
        FROM users WHERE email = :email LIMIT 1
    ");
    $stmt->execute([':email' => $email]);
    $user = $stmt->fetch();
}

if (!$user) {
    jsonError('User account not found or session expired. Please log in again.', 404);
}

// If already verified and no pending OTP exists, treat as verified cleanly
if ((int)$user['is_verified'] === 1 && empty($user['verification_otp'])) {
    jsonSuccess([
        'verified'         => true,
        'already_verified' => true,
        'user_id'          => $user['id']
    ], 'Your email is already verified!');
}

// Check OTP match (cast both to string and trim)
if (trim((string)$user['verification_otp']) !== $otpCode) {
    jsonError('Invalid verification code. Please check the 4-digit code or tap Resend Code.', 400);
}

if ((int)$user['is_expired'] === 1) {
    jsonError('Verification code has expired. Please tap Resend Code to get a new one.', 400);
}

// Mark verified
$updateStmt = $db->prepare("
    UPDATE users 
    SET is_verified = 1, verification_otp = NULL, otp_expires_at = NULL 
    WHERE id = :id
");
$updateStmt->execute([':id' => $user['id']]);

jsonSuccess([
    'verified' => true,
    'user_id'  => $user['id']
], 'Email successfully verified! Welcome aboard.');

