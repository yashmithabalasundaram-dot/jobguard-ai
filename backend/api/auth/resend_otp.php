<?php
// =====================================================================
// JobGuard AI - Resend Verification Code API
// Endpoint: POST /api/auth/resend_otp.php
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/utils/mailer.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonError('Method Not Allowed. Use POST.', 405);
}

$input = getJsonInput();
$email = !empty($input['email']) ? strtolower(trim($input['email'])) : null;
$token = getBearerToken();

$db = getDatabaseConnection();
$user = null;

if ($token) {
    $stmt = $db->prepare("SELECT id, full_name, email, phone FROM users WHERE auth_token = :token LIMIT 1");
    $stmt->execute([':token' => $token]);
    $user = $stmt->fetch();
}
if (!$user && $email) {
    $stmt = $db->prepare("SELECT id, full_name, email, phone FROM users WHERE LOWER(email) = :email LIMIT 1");
    $stmt->execute([':email' => $email]);
    $user = $stmt->fetch();
}

if (!$user) {
    jsonError('User account not found. Please register or log in again.', 404);
}

$newOtp = str_pad((string)random_int(1000, 9999), 4, '0', STR_PAD_LEFT);

$updateStmt = $db->prepare("
    UPDATE users 
    SET verification_otp = :otp, otp_expires_at = DATE_ADD(NOW(), INTERVAL 24 HOUR) 
    WHERE id = :id
");
$updateStmt->execute([
    ':otp' => $newOtp,
    ':id'  => $user['id']
]);

$smsRes  = sendOtpSms($user['phone'] ?? '', $newOtp, $user['full_name'] ?? '');
$mailRes = sendOtpEmail($user['email'], $newOtp, $user['full_name'] ?? '');

$targetPhone = $user['phone'] ?: $user['email'];
jsonSuccess([
    'otp_code'   => $newOtp,
    'email'      => $user['email'],
    'phone'      => $user['phone'] ?: '',
    'sms_sent'   => $smsRes['sent'] ? 'true' : 'false',
    'email_sent' => $mailRes['sent'] ? 'true' : 'false'
], $smsRes['sent']
    ? "A new 4-digit OTP has been sent via SMS to {$targetPhone}"
    : "New 4-digit OTP for {$targetPhone}: {$newOtp}");
