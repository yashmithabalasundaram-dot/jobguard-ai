<?php
// =====================================================================
// JobGuard AI - Skill Gap Analysis & User Choices API
// Endpoint: GET /api/ai/skill_gap.php?target_role={role}
// Identifies matching skills, missing skills, readiness score,
// and presents the 4 user choices without auto-enrolling.
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

// Check user preferences for preferred role if target_role not explicitly passed
$prefStmt = $db->prepare("SELECT preferred_roles FROM user_preferences WHERE user_id = :uid");
$prefStmt->execute([':uid' => $currentUser['id']]);
$userPrefRoles = $prefStmt->fetchColumn() ?: '';

$targetRole = isset($_GET['target_role']) && !empty(trim($_GET['target_role']))
    ? trim($_GET['target_role'])
    : ($userPrefRoles ? explode(',', $userPrefRoles)[0] : 'Senior Android Developer');

// Fetch user's registered skills and latest resume skills
$uSkillsStmt = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
$uSkillsStmt->execute([':uid' => $currentUser['id']]);
$userSkills = $uSkillsStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];

// Also check resume_analysis
$raStmt = $db->prepare("SELECT extracted_skills FROM resume_analysis WHERE user_id = :uid ORDER BY analyzed_at DESC LIMIT 1");
$raStmt->execute([':uid' => $currentUser['id']]);
$raSkillsJson = $raStmt->fetchColumn();
if ($raSkillsJson) {
    $raSkills = json_decode($raSkillsJson, true) ?: [];
    $userSkills = array_values(array_unique(array_merge($userSkills, $raSkills)));
}

// Target role benchmarks based on verified industry requirements
$benchmarkMap = [
    'Senior Android Developer' => [
        'Kotlin', 'Jetpack Compose', 'Coroutines', 'MVVM',
        'StateFlow', 'Room', 'Hilt DI', 'Retrofit', 'Unit Testing', 'CI/CD'
    ],
    'Android Developer' => [
        'Kotlin', 'Jetpack Compose', 'Coroutines', 'MVVM',
        'Room', 'Retrofit', 'Git', 'REST API'
    ],
    'Mobile UI/UX Engineer' => [
        'Jetpack Compose', 'Figma', 'UI/UX', 'Material 3',
        'Kotlin', 'Design Systems', 'Animations'
    ],
    'Software Engineer' => [
        'Kotlin', 'Java', 'Git', 'REST API',
        'SQL', 'Unit Testing', 'CI/CD', 'Docker'
    ]
];

$roleKey = 'Senior Android Developer';
foreach ($benchmarkMap as $key => $skills) {
    if (stripos($targetRole, $key) !== false || stripos($key, $targetRole) !== false) {
        $roleKey = $key;
        break;
    }
}
$standardBenchmark = $benchmarkMap[$roleKey];

$matchedSkills = [];
$missingSkills = [];
$lowerUser = array_map('strtolower', $userSkills);

foreach ($standardBenchmark as $skill) {
    if (in_array(strtolower($skill), $lowerUser)) {
        $matchedSkills[] = $skill;
    } else {
        $missingSkills[] = $skill;
    }
}

$totalBenchmark = count($standardBenchmark);
$readiness = intval((count($matchedSkills) / max(1, $totalBenchmark)) * 100);
$readiness = min(100, max(20, $readiness));

// Fetch recommended courses for missing skills from verified courses table
$courses = [];
if (!empty($missingSkills)) {
    $placeholders = implode(',', array_fill(0, count($missingSkills), '?'));
    $cStmt = $db->prepare("SELECT * FROM courses WHERE is_active = 1 AND skill_category IN ($placeholders) LIMIT 6");
    $cStmt->execute($missingSkills);
    $courseRows = $cStmt->fetchAll();

    foreach ($courseRows as $cr) {
        $modules = json_decode($cr['modules'] ?? '[]', true) ?: [];
        $courses[] = [
            'id'             => $cr['id'],
            'title'          => $cr['title'],
            'provider'       => $cr['provider'],
            'duration'       => $cr['duration'],
            'level'          => $cr['level'],
            'skillCategory'  => $cr['skill_category'],
            'progressPercent'=> 0,
            'url'            => $cr['url'] ?: '',
            'description'    => $cr['description'],
            'modules'        => $modules,
            'isCompleted'    => false
        ];
    }
}

// Fallback to active courses if not enough specific ones
if (count($courses) < 3) {
    $genStmt = $db->query("SELECT * FROM courses WHERE is_active = 1 LIMIT 4");
    while ($cr = $genStmt->fetch()) {
        $alreadyIn = false;
        foreach ($courses as $c) {
            if ($c['id'] === $cr['id']) {
                $alreadyIn = true;
                break;
            }
        }
        if (!$alreadyIn) {
            $modules = json_decode($cr['modules'] ?? '[]', true) ?: [];
            $courses[] = [
                'id'             => $cr['id'],
                'title'          => $cr['title'],
                'provider'       => $cr['provider'],
                'duration'       => $cr['duration'],
                'level'          => $cr['level'],
                'skillCategory'  => $cr['skill_category'],
                'progressPercent'=> 0,
                'url'            => $cr['url'] ?: '',
                'description'    => $cr['description'],
                'modules'        => $modules,
                'isCompleted'    => false
            ];
        }
    }
}

// The 4 user choices specified in requirements
$userChoices = [
    [
        'id'          => 'improve_before_applying',
        'title'       => 'Improve my skills before applying',
        'description' => 'Follow an intensive, structured learning roadmap to close critical skill gaps before submitting job applications.',
        'badge'       => 'Recommended for maximum interview success',
        'targetRoute' => 'ai_learning_roadmap?type=before_applying'
    ],
    [
        'id'          => 'apply_with_current_skills',
        'title'       => 'Find jobs I can apply for with my current skills',
        'description' => 'Explore live positions where your existing skills match right now with minimal gaps.',
        'badge'       => 'Direct Match',
        'targetRoute' => 'search_jobs'
    ],
    [
        'id'          => 'improve_while_working',
        'title'       => 'Improve my skills while working',
        'description' => 'A flexible weekly schedule (e.g. 5-8 hrs/week) designed for working professionals to upskill alongside their current job.',
        'badge'       => 'Flexible Pace',
        'targetRoute' => 'ai_learning_roadmap?type=while_working'
    ],
    [
        'id'          => 'review_resume_recommendations',
        'title'       => 'Review my resume and recommendations',
        'description' => 'Review ATS scoring details, suggested bullet point revisions, and evidence-based improvements.',
        'badge'       => 'Resume Focus',
        'targetRoute' => 'resume_analysis_results'
    ]
];

jsonSuccess([
    'targetRole'          => $targetRole,
    'userSkills'          => $userSkills,
    'matchedSkills'       => $matchedSkills,
    'missingSkills'       => $missingSkills,
    'readinessPercentage' => $readiness,
    'recommendedCourses'  => $courses,
    'userChoices'         => $userChoices
], 'Skill gap analysis generated successfully');
