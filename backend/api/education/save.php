<?php
// =====================================================================
// JobGuard AI - Save (Create / Update) Education API
// Endpoint: POST /api/education/save.php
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

$degree       = sanitizeString($input['degree'] ?? '');
$institution  = sanitizeString($input['institution'] ?? $input['college'] ?? '');

if (empty($degree) || empty($institution)) {
    jsonError('Missing required fields: degree and institution (or college)', 422);
}

$fieldOfStudy = sanitizeString($input['field_of_study'] ?? $input['fieldOfStudy'] ?? 'Computer Science');
$startYear    = sanitizeString($input['start_year'] ?? $input['startYear'] ?? '');
$endYear      = sanitizeString($input['end_year'] ?? $input['graduation_year'] ?? $input['endYear'] ?? '');
$grade        = sanitizeString($input['grade'] ?? '');

$db = getDatabaseConnection();

try {
    $db->beginTransaction();

    $eduId = !empty($input['id']) ? trim($input['id']) : null;

    if ($eduId) {
        $chkStmt = $db->prepare("SELECT user_id FROM education_details WHERE id = :id");
        $chkStmt->execute([':id' => $eduId]);
        $existingOwner = $chkStmt->fetchColumn();
        if ($existingOwner && $existingOwner !== $currentUser['id']) {
            jsonError('Unauthorized to update this education record', 403);
        }
    } else {
        // If no ID passed, check if user already has an existing education row
        $existingEduStmt = $db->prepare("SELECT id FROM education_details WHERE user_id = :uid ORDER BY created_at DESC LIMIT 1");
        $existingEduStmt->execute([':uid' => $currentUser['id']]);
        $existingId = $existingEduStmt->fetchColumn();
        $eduId = $existingId ? $existingId : ('edu_' . bin2hex(random_bytes(8)));
    }

    $stmt = $db->prepare("
        INSERT INTO education_details (id, user_id, degree, institution, field_of_study, start_year, end_year, grade)
        VALUES (:id, :user_id, :degree, :institution, :field, :start_yr, :end_yr, :grade)
        ON DUPLICATE KEY UPDATE
            degree = VALUES(degree),
            institution = VALUES(institution),
            field_of_study = VALUES(field_of_study),
            start_year = VALUES(start_year),
            end_year = VALUES(end_year),
            grade = VALUES(grade)
    ");
    $stmt->execute([
        ':id'          => $eduId,
        ':user_id'     => $currentUser['id'],
        ':degree'      => $degree,
        ':institution' => $institution,
        ':field'       => $fieldOfStudy,
        ':start_yr'    => $startYear,
        ':end_yr'      => $endYear,
        ':grade'       => $grade
    ]);

    // Recalculate profile completion
    $completion = 20;
    $pCheck = $db->prepare("SELECT headline, bio, location FROM user_profiles WHERE user_id = :uid");
    $pCheck->execute([':uid' => $currentUser['id']]);
    $prof = $pCheck->fetch(PDO::FETCH_ASSOC) ?: [];
    if (!empty($prof['headline'])) $completion += 15;
    if (!empty($prof['location'])) $completion += 15;
    if (!empty($prof['bio'])) $completion += 10;
    $completion += 15; // Just saved education

    $skCount = $db->prepare("SELECT COUNT(*) FROM user_skills WHERE user_id = :uid");
    $skCount->execute([':uid' => $currentUser['id']]);
    if ($skCount->fetchColumn() > 0) $completion += 15;

    $resCount = $db->prepare("SELECT COUNT(*) FROM resumes WHERE user_id = :uid");
    $resCount->execute([':uid' => $currentUser['id']]);
    if ($resCount->fetchColumn() > 0) $completion += 10;

    $completion = min(100, $completion);

    $upComp = $db->prepare("UPDATE user_profiles SET profile_completion_pct = :pct WHERE user_id = :uid");
    $upComp->execute([':pct' => $completion, ':uid' => $currentUser['id']]);

    $db->commit();

    jsonSuccess([
        'id'             => $eduId,
        'user_id'        => $currentUser['id'],
        'degree'         => $degree,
        'institution'    => $institution,
        'field_of_study' => $fieldOfStudy,
        'fieldOfStudy'   => $fieldOfStudy,
        'start_year'     => $startYear,
        'startYear'      => $startYear,
        'end_year'       => $endYear,
        'endYear'        => $endYear,
        'grade'          => $grade
    ], 'Education qualification saved successfully');

} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Failed to save education: ' . $e->getMessage(), 500);
}
