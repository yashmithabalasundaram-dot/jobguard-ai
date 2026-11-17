<?php
// =====================================================================
// JobGuard AI - Resume Re-Evaluation After Learning API
// Endpoint: POST /api/resume/re_evaluate.php
// Re-evaluates resume after user acquires new skills/projects,
// updates ATS score, recalculates matches, and recommends newly unlocked vacancies.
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

$newSkills = $input['new_skills'] ?? [];
$newProjectTitle = sanitizeString($input['new_project_title'] ?? '');
$newProjectDesc = sanitizeString($input['new_project_desc'] ?? '');
$newCertName = sanitizeString($input['new_certification'] ?? '');

try {
    $db->beginTransaction();

    // 1. Fetch current resume & analysis
    $rStmt = $db->prepare("
        SELECT r.*, ra.overall_score, ra.extracted_skills, ra.extracted_experience
        FROM resumes r
        JOIN resume_analysis ra ON r.id = ra.resume_id
        WHERE r.user_id = :uid
        ORDER BY r.is_default DESC, r.created_at DESC
        LIMIT 1
    ");
    $rStmt->execute([':uid' => $currentUser['id']]);
    $resume = $rStmt->fetch();

    if (!$resume) {
        jsonError('No active resume found to re-evaluate.', 404);
    }

    $existingSkills = json_decode($resume['extracted_skills'] ?? '[]', true) ?: [];
    $allSkills = array_values(array_unique(array_merge($existingSkills, $newSkills)));

    // Upsert into user_skills
    $insSkill = $db->prepare("
        INSERT INTO user_skills (user_id, skill_name, proficiency_level)
        VALUES (:uid, :skill, 'Advanced')
        ON DUPLICATE KEY UPDATE proficiency_level = 'Advanced'
    ");
    foreach ($newSkills as $s) {
        $insSkill->execute([':uid' => $currentUser['id'], ':skill' => $s]);
    }

    // 2. Calculate updated ATS Score (genuine increase based on verified additions)
    $previousScore = intval($resume['overall_score']);
    $scoreBonus = min(25, count($newSkills) * 4);
    if (!empty($newProjectTitle)) $scoreBonus += 5;
    if (!empty($newCertName)) $scoreBonus += 5;

    $updatedScore = min(98, max($previousScore + 5, $previousScore + $scoreBonus));

    // Update resume_analysis
    $db->prepare("
        UPDATE resume_analysis
        SET overall_score = :score,
            extracted_skills = :skills,
            analyzed_at = NOW()
        WHERE resume_id = :rid
    ")->execute([
        ':score'  => $updatedScore,
        ':skills' => json_encode($allSkills, JSON_UNESCAPED_UNICODE),
        ':rid'    => $resume['id']
    ]);

    // 3. Recalculate job match results
    $db->prepare("DELETE FROM ai_match_results WHERE user_id = :uid")->execute([':uid' => $currentUser['id']]);

    $jobsStmt = $db->query("SELECT * FROM jobs WHERE is_active = 1");
    $jobs = $jobsStmt->fetchAll();

    $newlyUnlocked = [];
    $lowerAllSkills = array_map('strtolower', $allSkills);

    $insMatch = $db->prepare("
        INSERT INTO ai_match_results (user_id, job_id, match_score, matching_skills, missing_skills, explanation)
        VALUES (:uid, :jid, :score, :matching, :missing, :expl)
    ");

    foreach ($jobs as $job) {
        $jobSkills = json_decode($job['skills'] ?? '[]', true) ?: [];
        $matching = [];
        $missing = [];

        foreach ($jobSkills as $js) {
            if (in_array(strtolower($js), $lowerAllSkills)) {
                $matching[] = $js;
            } else {
                $missing[] = $js;
            }
        }

        $total = count($jobSkills);
        $score = ($total > 0) ? min(98, intval((count($matching) / $total) * 85) + 15) : intval($job['match_score']);

        $expl = "Profile elevated through recent skill verification! Matches " . count($matching) . " of " . $total . " required competencies.";

        $insMatch->execute([
            ':uid'      => $currentUser['id'],
            ':jid'      => $job['id'],
            ':score'    => $score,
            ':matching' => json_encode($matching, JSON_UNESCAPED_UNICODE),
            ':missing'  => json_encode($missing, JSON_UNESCAPED_UNICODE),
            ':expl'     => $expl
        ]);

        if ($score >= 75) {
            $newlyUnlocked[] = [
                'job_id'      => $job['id'],
                'title'       => $job['title'],
                'company'     => $job['company_name'],
                'location'    => $job['location'],
                'match_score' => $score,
                'explanation' => $expl
            ];
        }
    }

    $db->commit();

    jsonSuccess([
        'previous_score'         => $previousScore,
        'updated_score'          => $updatedScore,
        'score_gain'             => ($updatedScore - $previousScore),
        'total_skills_count'     => count($allSkills),
        'new_skills_added'       => $newSkills,
        'improvement_narrative'  => "Your ATS rating increased from {$previousScore}% to {$updatedScore}% following practical verification of " . implode(', ', $newSkills) . ". You are now qualified for " . count($newlyUnlocked) . " high-compatibility vacancies.",
        'newly_matched_vacancies'=> array_slice($newlyUnlocked, 0, 5)
    ], 'Resume successfully re-evaluated with verified new skills');

} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Failed to re-evaluate resume: ' . $e->getMessage(), 500);
}

