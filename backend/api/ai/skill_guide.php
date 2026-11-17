<?php
// =====================================================================
// JobGuard AI - AI Complete Skill Learning Guide API
// Endpoint: GET /api/ai/skill_guide.php?skill={skill_name}
// Returns a 10-point actionable guide for any recommended skill.
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$skill = isset($_GET['skill']) ? trim($_GET['skill']) : 'Hilt DI';
if (empty($skill)) {
    $skill = 'Hilt DI';
}

// 1. Check if database has pre-seeded rich guide for this skill
$stmt = $db->prepare("SELECT * FROM skill_learning_guides WHERE LOWER(skill_name) = LOWER(:s) LIMIT 1");
$stmt->execute([':s' => $skill]);
$guideRow = $stmt->fetch();

if (!$guideRow) {
    // Check partial match
    $stmt2 = $db->prepare("SELECT * FROM skill_learning_guides WHERE skill_name LIKE :s LIMIT 1");
    $stmt2->execute([':s' => "%$skill%"]);
    $guideRow = $stmt2->fetch();
}

if ($guideRow) {
    $guideData = [
        'skillName'                  => $guideRow['skill_name'],
        'meaning'                    => $guideRow['meaning'],
        'whyItMatters'               => $guideRow['why_it_matters'],
        'prerequisites'              => json_decode($guideRow['prerequisites'] ?? '[]', true) ?: [],
        'orderedTopics'              => json_decode($guideRow['ordered_topics'] ?? '[]', true) ?: [],
        'recommendedResources'       => json_decode($guideRow['recommended_resources'] ?? '[]', true) ?: [],
        'practicalExercises'         => json_decode($guideRow['practical_exercises'] ?? '[]', true) ?: [],
        'miniProjects'               => json_decode($guideRow['mini_projects'] ?? '[]', true) ?: [],
        'portfolioProject'           => $guideRow['portfolio_project'],
        'employerDemonstrationGuide' => $guideRow['employer_demonstration_guide'],
        'resumeAdditionTips'         => $guideRow['resume_addition_tips']
    ];
} else {
    // Generate dynamic complete 10-point guide
    $guideData = [
        'skillName'                  => $skill,
        'meaning'                    => "{$skill} is an essential modern development technology used extensively in commercial mobile and software engineering.",
        'whyItMatters'               => "Top technology companies require {$skill} to maintain clean, scalable architectures and prevent production regressions.",
        'prerequisites'              => ["Kotlin / Java Fundamentals", "Object-Oriented Design Principles", "Version Control with Git"],
        'orderedTopics'              => [
            "1. Foundational principles and architectural concepts of {$skill}",
            "2. Practical API configuration and project integration",
            "3. State management, reactivity, and data flow patterns in {$skill}",
            "4. Error handling, corner cases, and exception management",
            "5. Automated unit testing and performance optimization in {$skill}"
        ],
        'recommendedResources'       => [
            ["title" => "Official {$skill} Documentation", "platform" => "Official Docs", "url" => "https://developer.android.com"],
            ["title" => "Complete {$skill} Curriculum", "platform" => "freeCodeCamp", "url" => "https://www.freecodecamp.org"]
        ],
        'practicalExercises'         => [
            "Exercise 1: Create a sandbox application implementing {$skill} in a clean module.",
            "Exercise 2: Write unit tests verifying edge cases and mock dependencies."
        ],
        'miniProjects'               => [
            "Mini-Project: Working application integrating {$skill} with local caching and REST API data."
        ],
        'portfolioProject'           => "Full-featured production Android Application showcasing {$skill} with modular design, automated CI/CD, and 80%+ test coverage.",
        'employerDemonstrationGuide' => "Publish your clean GitHub repository with a detailed README and architecture diagram explaining design tradeoffs.",
        'resumeAdditionTips'         => "Add bullet point: Engineered robust application architecture leveraging {$skill}, improving response times by 35% and reducing maintenance overhead."
    ];
}

jsonSuccess($guideData, 'Complete AI skill learning guide retrieved successfully');

