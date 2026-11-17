<?php
// =====================================================================
// JobGuard AI - Skill Assessment & Verification API
// Endpoint: /api/ai/skill_assessment.php
// Evaluates quizzes & practical submissions, stores progress in MySQL,
// and updates user skill profile ONLY after verified confirmation.
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$action = $_GET['action'] ?? ($_SERVER['REQUEST_METHOD'] === 'POST' ? 'submit' : 'get');

switch ($action) {
    case 'get':
        handleGetAssessment($db, $currentUser);
        break;

    case 'submit':
        handleSubmitAssessment($db, $currentUser);
        break;

    case 'confirm_skill':
        handleConfirmSkill($db, $currentUser);
        break;

    default:
        jsonError("Unknown action '$action'", 400);
}

/**
 * Retrieves assessment questions and practical task for a skill
 */
function handleGetAssessment($db, $currentUser) {
    $skill = isset($_GET['skill']) ? trim($_GET['skill']) : 'Hilt DI';

    $stmt = $db->prepare("SELECT * FROM skill_assessments WHERE LOWER(skill_name) = LOWER(:s) LIMIT 1");
    $stmt->execute([':s' => $skill]);
    $row = $stmt->fetch();

    if (!$row) {
        $stmt2 = $db->prepare("SELECT * FROM skill_assessments WHERE skill_name LIKE :s LIMIT 1");
        $stmt2->execute([':s' => "%$skill%"]);
        $row = $stmt2->fetch();
    }

    if (!$row) {
        // Fallback default assessment
        $stmtDef = $db->query("SELECT * FROM skill_assessments LIMIT 1");
        $row = $stmtDef->fetch();
    }

    $questions = json_decode($row['questions'] ?? '[]', true) ?: [];

    // Strip answers from questions payload so client cannot cheat
    $clientQuestions = [];
    foreach ($questions as $q) {
        $clientQuestions[] = [
            'id'       => $q['id'],
            'question' => $q['question'],
            'options'  => $q['options']
        ];
    }

    // Check user's previous attempt
    $aStmt = $db->prepare("
        SELECT * FROM user_assessment_attempts
        WHERE user_id = :uid AND assessment_id = :aid
        ORDER BY created_at DESC LIMIT 1
    ");
    $aStmt->execute([':uid' => $currentUser['id'], ':aid' => $row['id']]);
    $prevAttempt = $aStmt->fetch();

    jsonSuccess([
        'assessment_id'     => $row['id'],
        'skill_name'        => $row['skill_name'],
        'title'             => $row['title'],
        'difficulty_level'  => $row['difficulty_level'],
        'passing_score'     => intval($row['passing_score']),
        'questions'         => $clientQuestions,
        'practical_task'    => $row['practical_task'],
        'previous_attempt'  => $prevAttempt ? [
            'score_percent'  => intval($prevAttempt['score_percent']),
            'passed'         => (bool)$prevAttempt['passed'],
            'skill_verified' => (bool)$prevAttempt['skill_verified'],
            'feedback'       => $prevAttempt['feedback']
        ] : null
    ], 'Skill assessment retrieved successfully');
}

/**
 * Evaluates quiz answers and practical project submissions
 */
function handleSubmitAssessment($db, $currentUser) {
    $input = getJsonInput();

    $assessmentId = sanitizeString($input['assessment_id'] ?? '');
    $userAnswers = $input['answers'] ?? []; // Map of question_id => selected_option_index
    $projectLink = sanitizeString($input['project_submission_link'] ?? '');
    $projectDescription = sanitizeString($input['project_description'] ?? '');

    $stmt = $db->prepare("SELECT * FROM skill_assessments WHERE id = :id LIMIT 1");
    $stmt->execute([':id' => $assessmentId]);
    $assessment = $stmt->fetch();

    if (!$assessment) {
        jsonError('Assessment not found.', 404);
    }

    $questions = json_decode($assessment['questions'] ?? '[]', true) ?: [];
    $totalQuestions = count($questions);
    $correctCount = 0;
    $breakdown = [];

    foreach ($questions as $q) {
        $qid = $q['id'];
        $correctIdx = intval($q['correct']);
        $userChoice = isset($userAnswers[$qid]) ? intval($userAnswers[$qid]) : -1;
        $isCorrect = ($userChoice === $correctIdx);

        if ($isCorrect) {
            $correctCount++;
        }

        $breakdown[] = [
            'question_id' => $qid,
            'is_correct'  => $isCorrect,
            'explanation' => $q['explanation'] ?? ''
        ];
    }

    // Base score from quiz
    $quizScore = $totalQuestions > 0 ? intval(($correctCount / $totalQuestions) * 100) : 100;

    // Bonus for submitting verified project link (GitHub/Play Store)
    $projectBonus = 0;
    if (!empty($projectLink) && filter_var($projectLink, FILTER_VALIDATE_URL)) {
        $projectBonus = 10;
    }

    $finalScore = min(100, $quizScore + $projectBonus);
    $passed = ($finalScore >= intval($assessment['passing_score']));

    if ($passed) {
        $feedback = "Outstanding job! You demonstrated solid theoretical grasp and practical understanding of {$assessment['skill_name']}. Ready to be added to your verified profile.";
    } else {
        $feedback = "You scored {$finalScore}%. Review the recommended official learning modules and retake the assessment to solidify your understanding.";
    }

    $attemptId = 'att_' . bin2hex(random_bytes(8));

    $insStmt = $db->prepare("
        INSERT INTO user_assessment_attempts (
            id, user_id, assessment_id, skill_name, score_percent,
            passed, project_submission_link, project_description, feedback,
            skill_verified
        ) VALUES (
            :id, :uid, :aid, :skill, :score,
            :passed, :link, :desc, :fb, 0
        )
    ");
    $insStmt->execute([
        ':id'     => $attemptId,
        ':uid'    => $currentUser['id'],
        ':aid'    => $assessment['id'],
        ':skill'  => $assessment['skill_name'],
        ':score'  => $finalScore,
        ':passed' => $passed ? 1 : 0,
        ':link'   => $projectLink,
        ':desc'   => $projectDescription,
        ':fb'     => $feedback
    ]);

    jsonSuccess([
        'attempt_id'        => $attemptId,
        'skill_name'        => $assessment['skill_name'],
        'score_percent'     => $finalScore,
        'passed'            => $passed,
        'feedback'          => $feedback,
        'can_confirm_skill' => $passed,
        'breakdown'         => $breakdown
    ], 'Assessment evaluated successfully');
}

/**
 * User explicitly confirms adding verified skill to their profile
 */
function handleConfirmSkill($db, $currentUser) {
    $input = getJsonInput();
    $attemptId = sanitizeString($input['attempt_id'] ?? '');

    $stmt = $db->prepare("SELECT * FROM user_assessment_attempts WHERE id = :id AND user_id = :uid LIMIT 1");
    $stmt->execute([':id' => $attemptId, ':uid' => $currentUser['id']]);
    $attempt = $stmt->fetch();

    if (!$attempt) {
        jsonError('Assessment attempt not found.', 404);
    }

    if (!$attempt['passed']) {
        jsonError('Cannot verify skill because passing score was not attained.', 400);
    }

    $skill = $attempt['skill_name'];

    // Update user_skills
    $sStmt = $db->prepare("
        INSERT INTO user_skills (user_id, skill_name, proficiency_level)
        VALUES (:uid, :skill, 'Advanced')
        ON DUPLICATE KEY UPDATE proficiency_level = 'Advanced'
    ");
    $sStmt->execute([':uid' => $currentUser['id'], ':skill' => $skill]);

    // Mark attempt verified
    $db->prepare("UPDATE user_assessment_attempts SET skill_verified = 1, verified_at = NOW() WHERE id = :id")
       ->execute([':id' => $attemptId]);

    // Send achievement notification
    $db->prepare("
        INSERT INTO notifications (id, user_id, title, message, type, is_read)
        VALUES (:id, :uid, :title, :msg, 'Achievement', 0)
    ")->execute([
        ':id'    => 'notif_' . bin2hex(random_bytes(8)),
        ':uid'   => $currentUser['id'],
        ':title' => "Skill Verified: {$skill} 🏆",
        ':msg'   => "Congratulations! {$skill} has been verified with a score of {$attempt['score_percent']}% and added to your profile."
    ]);

    jsonSuccess([
        'skill_name' => $skill,
        'status'     => 'Verified & Added to Profile'
    ], "Skill '{$skill}' has been verified and added to your career profile.");
}

