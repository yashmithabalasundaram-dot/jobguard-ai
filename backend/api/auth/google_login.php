<?php
// =====================================================================
// JobGuard AI - Google Authentication & Sign-In API
// Endpoint: POST /api/auth/google_login.php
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
$email = strtolower(trim($input['email'] ?? ''));

if (empty($email) || !filter_var($email, FILTER_VALIDATE_EMAIL)) {
    jsonError('A valid Google account email address is required', 422);
}

$emailDomain = strtolower(substr(strrchr($email, '@'), 1) ?: '');
if ($emailDomain === '' || (!checkdnsrr($emailDomain, 'MX') && !checkdnsrr($emailDomain, 'A'))) {
    jsonError('This email domain does not exist. Please use a valid email address.', 422);
}

$fullName = sanitizeString($input['full_name'] ?? '');
if (empty($fullName)) {
    // Derive friendly name from email username
    $namePart = explode('@', $email)[0];
    $fullName = ucwords(str_replace(['.', '_', '-'], ' ', $namePart));
}

$googleId = sanitizeString($input['google_id'] ?? ('g_' . md5($email)));

$db = getDatabaseConnection();

try {
    // Check if user already exists with this email
    $stmt = $db->prepare("
        SELECT u.id, u.full_name, u.email, u.phone, u.is_verified,
               u.auth_token, u.token_expires_at,
               p.headline, p.bio, p.location, p.profile_completion_pct
        FROM users u
        LEFT JOIN user_profiles p ON u.id = p.user_id
        WHERE LOWER(u.email) = :email
        LIMIT 1
    ");
    $stmt->execute([':email' => $email]);
    $user = $stmt->fetch();

    $newToken = bin2hex(random_bytes(32));

    if ($user) {
        // Reuse active non-expired token so multi-device login doesn't log out other sessions
        $existingToken = $user['auth_token'] ?? '';
        $expiresAt = $user['token_expires_at'] ?? null;
        $hasValidToken = !empty($existingToken) && (empty($expiresAt) || strtotime($expiresAt) > time());
        $newToken = $hasValidToken ? $existingToken : bin2hex(random_bytes(32));

        // Existing user: mark verified and extend auth token
        $updateStmt = $db->prepare("
            UPDATE users 
            SET auth_token = :token, token_expires_at = DATE_ADD(NOW(), INTERVAL 30 DAY), is_verified = 1 
            WHERE id = :id
        ");
        $updateStmt->execute([
            ':token' => $newToken,
            ':id'    => $user['id']
        ]);

        $userData = [
            'id'                     => $user['id'],
            'full_name'              => $user['full_name'],
            'email'                  => $user['email'],
            'phone'                  => $user['phone'] ?? '',
            'is_verified'            => true,
            'headline'               => $user['headline'] ?? 'Google Verified Professional',
            'bio'                    => $user['bio'] ?? '',
            'location'               => $user['location'] ?? '',
            'profile_completion_pct' => (int)($user['profile_completion_pct'] ?? 25)
        ];

        jsonSuccess([
            'token'   => $newToken,
            'user'    => $userData,
            'message' => 'Signed in with Google successfully'
        ], 'Login with Google successful');
    } else {
        // New user: auto-create user with verified Google status
        $userId = 'usr_g_' . bin2hex(random_bytes(8));
        $dummyPasswordHash = password_hash(bin2hex(random_bytes(16)), PASSWORD_BCRYPT);

        $db->beginTransaction();

        $createStmt = $db->prepare("
            INSERT INTO users (id, full_name, email, phone, password_hash, is_verified, auth_token, token_expires_at)
            VALUES (:id, :name, :email, NULL, :hash, 1, :token, DATE_ADD(NOW(), INTERVAL 30 DAY))
        ");
        $createStmt->execute([
            ':id'    => $userId,
            ':name'  => $fullName,
            ':email' => $email,
            ':hash'  => $dummyPasswordHash,
            ':token' => $newToken
        ]);

        // Insert initial profile
        $profStmt = $db->prepare("
            INSERT INTO user_profiles (user_id, headline, bio, location, profile_completion_pct)
            VALUES (:user_id, 'Google Verified Professional', '', '', 25)
        ");
        $profStmt->execute([':user_id' => $userId]);

        // Insert initial preferences
        $prefStmt = $db->prepare("
            INSERT INTO user_preferences (user_id, preferred_roles, preferred_locations, preferred_types, consent_shared_with_companies, notifications_enabled)
            VALUES (:user_id, '', '', '', 1, 1)
        ");
        $prefStmt->execute([':user_id' => $userId]);

        // Welcome notification
        $notifStmt = $db->prepare("
            INSERT INTO notifications (id, user_id, title, message, type, is_read)
            VALUES (:id, :user_id, 'Welcome via Google! ðŸŽ‰', 'Your Google account is now securely linked to JobGuard AI. Explore real-time verified vacancies!', 'System', 0)
        ");
        $notifStmt->execute([
            ':id'      => 'notif_' . bin2hex(random_bytes(8)),
            ':user_id' => $userId
        ]);

        $db->commit();

        $userData = [
            'id'                     => $userId,
            'full_name'              => $fullName,
            'email'                  => $email,
            'phone'                  => '',
            'is_verified'            => true,
            'headline'               => 'Google Verified Professional',
            'bio'                    => '',
            'location'               => '',
            'profile_completion_pct' => 25
        ];

        jsonSuccess([
            'token'   => $newToken,
            'user'    => $userData,
            'message' => 'Account created and signed in with Google'
        ], 'Google account created and logged in successfully', 201);
    }
} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Google authentication failed: ' . $e->getMessage(), 500);
}
