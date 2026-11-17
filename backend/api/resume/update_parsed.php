<?php
// =====================================================================
// JobGuard AI - Resume Correction API
// Endpoint: POST /api/resume/update_parsed.php
// Allows users to correct extracted resume fields if parsing made errors
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$input = getJsonInput();

$resumeId = sanitizeString($input['resume_id'] ?? '');
$extractedSkills = $input['extracted_skills'] ?? [];
$extractedEducation = $input['extracted_education'] ?? [];
$extractedExperience = $input['extracted_experience'] ?? [];
$targetRole = sanitizeString($input['target_role'] ?? 'Senior Android Developer');

if (empty($resumeId)) {
    // Look up user's default resume if not specified
    $rStmt = $db->prepare("SELECT id FROM resumes WHERE user_id = :uid ORDER BY is_default DESC, created_at DESC LIMIT 1");
    $rStmt->execute([':uid' => $currentUser['id']]);
    $resumeId = $rStmt->fetchColumn();
}

if (!$resumeId) {
    jsonError('No resume found to update.', 404);
}

try {
    $db->beginTransaction();

    // 1. Update resume_analysis
    $stmt = $db->prepare("
        UPDATE resume_analysis
        SET extracted_skills = :skills,
            extracted_education = :edu,
            extracted_experience = :exp
        WHERE resume_id = :rid AND user_id = :uid
    ");
    $stmt->execute([
        ':skills' => json_encode(array_values(array_unique($extractedSkills)), JSON_UNESCAPED_UNICODE),
        ':edu'    => json_encode($extractedEducation, JSON_UNESCAPED_UNICODE),
        ':exp'    => json_encode($extractedExperience, JSON_UNESCAPED_UNICODE),
        ':rid'    => $resumeId,
        ':uid'    => $currentUser['id']
    ]);

    // 2. Synchronize user_skills table
    $delStmt = $db->prepare("DELETE FROM user_skills WHERE user_id = :uid");
    $delStmt->execute([':uid' => $currentUser['id']]);

    $insSkill = $db->prepare("
        INSERT INTO user_skills (user_id, skill_name, proficiency_level)
        VALUES (:uid, :skill, 'Intermediate')
        ON DUPLICATE KEY UPDATE proficiency_level = 'Intermediate'
    ");
    foreach ($extractedSkills as $skill) {
        if (!empty(trim($skill))) {
            $insSkill->execute([':uid' => $currentUser['id'], ':skill' => trim($skill)]);
        }
    }

    // 3. Update target role preference if provided
    if (!empty($targetRole)) {
        $prefStmt = $db->prepare("
            INSERT INTO user_preferences (user_id, preferred_roles)
            VALUES (:uid, :role)
            ON DUPLICATE KEY UPDATE preferred_roles = :role
        ");
        $prefStmt->execute([':uid' => $currentUser['id'], ':role' => $targetRole]);
    }

    $db->commit();

    jsonSuccess([
        'resume_id'            => $resumeId,
        'extracted_skills'     => $extractedSkills,
        'extracted_education'  => $extractedEducation,
        'extracted_experience' => $extractedExperience,
        'target_role'          => $targetRole
    ], 'Parsed resume information updated successfully');

} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Failed to update resume: ' . $e->getMessage(), 500);
}

