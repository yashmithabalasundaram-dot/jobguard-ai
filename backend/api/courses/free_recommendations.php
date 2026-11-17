<?php
// =====================================================================
// JobGuard AI - Real Free Courses Recommendation API
// Endpoint: GET /api/courses/free_recommendations.php
// Recommends genuine free courses from freeCodeCamp, Coursera, edX,
// Microsoft Learn, Google Skillshop, Kaggle, The Odin Project, etc.
// Transparently distinguishes Completely Free vs Free Audit.
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$skillsParam = isset($_GET['skills']) ? trim($_GET['skills']) : '';
$levelParam = isset($_GET['level']) ? trim($_GET['level']) : '';

$filterSkills = [];
if (!empty($skillsParam)) {
    $filterSkills = array_filter(array_map('trim', explode(',', $skillsParam)));
} else {
    // If no skills passed, check user's missing skills from latest roadmap/resume
    $uSkillsStmt = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
    $uSkillsStmt->execute([':uid' => $currentUser['id']]);
    $userSkills = $uSkillsStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];
    $lowerUser = array_map('strtolower', $userSkills);

    $standardTarget = ['Hilt DI', 'StateFlow', 'Unit Testing', 'CI/CD', 'Room', 'Kotlin', 'Jetpack Compose'];
    foreach ($standardTarget as $st) {
        if (!in_array(strtolower($st), $lowerUser)) {
            $filterSkills[] = $st;
        }
    }
}

// Query verified courses
$query = "SELECT * FROM courses WHERE is_active = 1";
$params = [];

if (!empty($levelParam)) {
    $query .= " AND level = :lvl";
    $params[':lvl'] = $levelParam;
}

$query .= " ORDER BY FIELD(content_pricing_type, 'completely_free', 'free_with_paid_certificate', 'free_audit', 'paid') ASC, created_at DESC LIMIT 20";

$stmt = $db->prepare($query);
$stmt->execute($params);
$rows = $stmt->fetchAll();

$formattedCourses = [];

foreach ($rows as $cr) {
    $skillsCovered = json_decode($cr['skills_covered'] ?? '[]', true) ?: [$cr['skill_category']];
    $modules = json_decode($cr['modules'] ?? '[]', true) ?: [];

    // Calculate relevance score against user's missing skills
    $overlapCount = 0;
    foreach ($filterSkills as $fs) {
        if (strcasecmp($fs, $cr['skill_category']) === 0 || in_array(strtolower($fs), array_map('strtolower', $skillsCovered))) {
            $overlapCount++;
        }
    }

    $pricingLabel = match($cr['content_pricing_type']) {
        'completely_free'             => '100% Free Course',
        'free_with_paid_certificate'  => 'Free Learning (Optional Certificate)',
        'free_audit'                  => 'Free Audit Access',
        default                       => 'Verified Course'
    };

    $formattedCourses[] = [
        'id'                   => $cr['id'],
        'title'                => $cr['title'],
        'platformName'         => $cr['platform_name'] ?: 'Official Platform',
        'provider'             => $cr['provider'],
        'duration'             => $cr['duration'],
        'level'                => $cr['level'],
        'skillCategory'        => $cr['skill_category'],
        'contentPricingType'   => $cr['content_pricing_type'],
        'pricingBadge'         => $pricingLabel,
        'certificateIncluded'  => (bool)$cr['certificate_included'],
        'description'          => $cr['description'],
        'url'                  => $cr['url'],
        'modules'              => $modules,
        'skillsCovered'        => $skillsCovered,
        'relevanceScore'       => $overlapCount
    ];
}

// Sort by highest relevance first
usort($formattedCourses, function($a, $b) {
    if ($a['relevanceScore'] === $b['relevanceScore']) {
        // Completely free first
        return ($a['contentPricingType'] === 'completely_free') ? -1 : 1;
    }
    return $b['relevanceScore'] - $a['relevanceScore'];
});

jsonSuccess([
    'total_recommended' => count($formattedCourses),
    'target_gaps'       => $filterSkills,
    'courses'           => $formattedCourses
], 'Verified free course recommendations retrieved successfully');

