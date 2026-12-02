<?php
// =====================================================================
// JobGuard AI - User Registration API
// Endpoint: POST /api/auth/register.php
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/utils/mailer.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonError('Method Not Allowed. Use POST.', 405);
}

$input = getJsonInput();
$missing = requireFields($input, ['full_name', 'email', 'phone', 'password']);
if (!empty($missing)) {
    jsonError('Missing required fields: ' . implode(', ', $missing), 422);
}

$fullName = sanitizeString($input['full_name']);
$email    = strtolower(trim($input['email']));
$phone    = normalizePhone(sanitizeString($input['phone'] ?? ''));
$password = trim($input['password']);

if (!validateEmail($email)) {
    jsonError('Please enter a valid existing email address', 422);
}

$phoneDigits = preg_replace('/\D/', '', $phone);
if (strlen($phoneDigits) < 10) {
    jsonError('Please enter a valid 10-digit mobile phone number for OTP verification', 422);
}

if (strlen($password) < 6) {
    jsonError('Password must be at least 6 characters long', 422);
}

$db = getDatabaseConnection();

// Enforce strictly unique email AND unique mobile phone number (no duplicates allowed)
$checkEmailStmt = $db->prepare("SELECT id FROM users WHERE LOWER(email) = :email LIMIT 1");
$checkEmailStmt->execute([':email' => $email]);
if ($checkEmailStmt->fetch()) {
    jsonError('This email address is already registered. Please log in or use a different email.', 409);
}

$last10 = substr($phoneDigits, -10);
$checkPhoneStmt = $db->prepare("
    SELECT id FROM users
    WHERE phone IS NOT NULL AND phone != ''
      AND (
          REPLACE(REPLACE(REPLACE(REPLACE(phone, ' ', ''), '-', ''), '(', ''), ')', '') = :phone
          OR RIGHT(REGEXP_REPLACE(phone, '[^0-9]', ''), 10) = :last10
      )
    LIMIT 1
");
$checkPhoneStmt->execute([':phone' => $phone, ':last10' => $last10]);
if ($checkPhoneStmt->fetch()) {
    jsonError('This mobile number is already registered. Please log in or use a different number.', 409);
}

$userId = 'usr_' . bin2hex(random_bytes(10));
$passwordHash = password_hash($password, PASSWORD_BCRYPT);
$authToken = bin2hex(random_bytes(32));
$otpCode = str_pad((string)random_int(1000, 9999), 4, '0', STR_PAD_LEFT);

try {
    $db->beginTransaction();

    // 1. Insert User as pre-verified directly (OTP phase removed as requested)
    $userStmt = $db->prepare("
        INSERT INTO users (id, full_name, email, phone, password_hash, is_verified, verification_otp, otp_expires_at, auth_token, token_expires_at)
        VALUES (:id, :name, :email, :phone, :hash, 1, :otp, DATE_ADD(NOW(), INTERVAL 24 HOUR), :token, DATE_ADD(NOW(), INTERVAL 30 DAY))
    ");
    $userStmt->execute([
        ':id'    => $userId,
        ':name'  => $fullName,
        ':email' => $email,
        ':phone' => $phone,
        ':hash'  => $passwordHash,
        ':otp'   => $otpCode,
        ':token' => $authToken
    ]);

    // 2. Insert Initial User Profile
    $profileStmt = $db->prepare("
        INSERT INTO user_profiles (user_id, headline, bio, location, profile_completion_pct)
        VALUES (:user_id, '', '', '', 20)
    ");
    $profileStmt->execute([':user_id' => $userId]);

    // 3. Insert Initial Preferences
    $prefStmt = $db->prepare("
        INSERT INTO user_preferences (user_id, preferred_roles, preferred_locations, preferred_types, consent_shared_with_companies, notifications_enabled)
        VALUES (:user_id, '', '', '', 1, 1)
    ");
    $prefStmt->execute([':user_id' => $userId]);

    // 4. Create Initial Welcome Notification
    $notifStmt = $db->prepare("
        INSERT INTO notifications (id, user_id, title, message, type, is_read)
        VALUES (:id, :user_id, 'Welcome to JobGuard AI! 🛡️', 'Your secure account has been created. Complete your profile and upload your resume to get AI-matched jobs.', 'System', 0)
    ");
    $notifStmt->execute([
        ':id'      => 'notif_' . bin2hex(random_bytes(8)),
        ':user_id' => $userId
    ]);

    $db->commit();

    $smsRes  = sendOtpSms($phone, $otpCode, $fullName);
    $mailRes = sendOtpEmail($email, $otpCode, $fullName);

    jsonSuccess([
        'token'       => $authToken,
        'user'        => [
            'id'          => $userId,
            'full_name'   => $fullName,
            'email'       => $email,
            'phone'       => $phone,
            'is_verified' => true
        ],
        'otp_code'    => $otpCode,
        'sms_sent'    => $smsRes['sent'],
        'email_sent'  => $mailRes['sent'],
        'message'     => 'Registration successful. Account verified and logged in.'
    ], 'Account created successfully', 201);

} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Registration failed: ' . $e->getMessage(), 500);
}
