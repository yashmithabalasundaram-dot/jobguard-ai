<?php
// =====================================================================
// JobGuard AI - Update Personal Profile API
// Endpoint: POST /api/profile/update.php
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

$currentUser = requireAuth();
$input = getJsonInput();

$db = getDatabaseConnection();

try {
    $db->beginTransaction();

    // 1. Fetch current profile from database so we never wipe existing values
    $existingProfileStmt = $db->prepare("
        SELECT headline, bio, location, profile_image_url, profile_completion_pct 
        FROM user_profiles 
        WHERE user_id = :id
    ");
    $existingProfileStmt->execute([':id' => $currentUser['id']]);
    $existingProfile = $existingProfileStmt->fetch(PDO::FETCH_ASSOC) ?: [];

    // 2. Resolve full_name & phone
    $fullName = (isset($input['full_name']) && trim($input['full_name']) !== '') 
        ? sanitizeString($input['full_name']) 
        : $currentUser['full_name'];

    $phone = array_key_exists('phone', $input) && $input['phone'] !== null && trim($input['phone']) !== ''
        ? preg_replace('/[^\d+]/', '', sanitizeString($input['phone']))
        : ($currentUser['phone'] ?? '');

    // Enforce unique phone across users (cannot claim another user's registered phone number)
    $phoneDigits = preg_replace('/\D/', '', $phone);
    if (strlen($phoneDigits) >= 10) {
        $last10 = substr($phoneDigits, -10);
        $dupPhone = $db->prepare("
            SELECT id FROM users
            WHERE id != :uid AND phone IS NOT NULL AND phone != ''
              AND RIGHT(REGEXP_REPLACE(phone, '[^0-9]', ''), 10) = :last10
            LIMIT 1
        ");
        $dupPhone->execute([':uid' => $currentUser['id'], ':last10' => $last10]);
        if ($dupPhone->fetch()) {
            $db->rollBack();
            jsonError('This mobile number is already registered to another account.', 409);
        }
    }

    // 3. Resolve headline, bio, location
    $headline = array_key_exists('headline', $input) && $input['headline'] !== null
        ? sanitizeString($input['headline']) 
        : ($existingProfile['headline'] ?? '');

    $bio = array_key_exists('bio', $input) && $input['bio'] !== null
        ? sanitizeString($input['bio']) 
        : ($existingProfile['bio'] ?? '');

    $location = array_key_exists('location', $input) && $input['location'] !== null
        ? sanitizeString($input['location']) 
        : ($existingProfile['location'] ?? '');

    // 4. Update users table
    $uStmt = $db->prepare("UPDATE users SET full_name = :name, phone = :phone, updated_at = NOW() WHERE id = :id");
    $uStmt->execute([
        ':name'  => $fullName,
        ':phone' => $phone,
        ':id'    => $currentUser['id']
    ]);

    // 5. Upsert user_profiles table
    $pStmt = $db->prepare("
        INSERT INTO user_profiles (user_id, headline, bio, location)
        VALUES (:id, :headline, :bio, :location)
        ON DUPLICATE KEY UPDATE 
            headline = VALUES(headline),
            bio = VALUES(bio),
            location = VALUES(location),
            updated_at = NOW()
    ");
    $pStmt->execute([
        ':id'       => $currentUser['id'],
        ':headline' => $headline,
        ':bio'      => $bio,
        ':location' => $location
    ]);

    // 6. Recalculate profile completion percentage dynamically
    $completion = 20; // baseline for created account
    if (!empty($headline)) $completion += 15;
    if (!empty($location)) $completion += 15;
    if (!empty($bio)) $completion += 10;

    $eduCheck = $db->prepare("SELECT COUNT(*) FROM education_details WHERE user_id = :id");
    $eduCheck->execute([':id' => $currentUser['id']]);
    if ($eduCheck->fetchColumn() > 0) $completion += 15;

    $skCheck = $db->prepare("SELECT COUNT(*) FROM user_skills WHERE user_id = :id");
    $skCheck->execute([':id' => $currentUser['id']]);
    if ($skCheck->fetchColumn() > 0) $completion += 15;

    $resCheck = $db->prepare("SELECT COUNT(*) FROM resumes WHERE user_id = :id");
    $resCheck->execute([':id' => $currentUser['id']]);
    if ($resCheck->fetchColumn() > 0) $completion += 10;

    $completion = min(100, $completion);

    $upComp = $db->prepare("UPDATE user_profiles SET profile_completion_pct = :pct WHERE user_id = :id");
    $upComp->execute([':pct' => $completion, ':id' => $currentUser['id']]);

    $db->commit();

    jsonSuccess([
        'user' => [
            'id'                     => $currentUser['id'],
            'full_name'              => $fullName,
            'email'                  => $currentUser['email'],
            'phone'                  => $phone,
            'is_verified'            => (bool)$currentUser['is_verified'],
            'headline'               => $headline,
            'bio'                    => $bio,
            'location'               => $location,
            'profile_completion_pct' => $completion
        ],
        'profile' => [
            'headline'               => $headline,
            'bio'                    => $bio,
            'location'               => $location,
            'profile_completion_pct' => $completion
        ],
        'full_name'              => $fullName,
        'phone'                  => $phone,
        'headline'               => $headline,
        'bio'                    => $bio,
        'location'               => $location,
        'profile_completion_pct' => $completion
    ], 'Personal profile updated successfully');

} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Failed to update profile: ' . $e->getMessage(), 500);
}
