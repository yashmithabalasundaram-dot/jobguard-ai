<?php
// =====================================================================
// JobGuard AI - Personalized Job Recommendations Engine
// Endpoint: GET /api/jobs/recommended.php
// Compares candidate's real analyzed resume with verified active vacancies
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$db = getDatabaseConnection();
$user = requireAuth();
$userId = $user['id'];

// 1. Retrieve user's verified parsed resume skills
$stmtResume = $db->prepare("
    SELECT r.id as resume_id, r.file_name, ra.extracted_skills, ra.overall_score
    FROM resumes r
    LEFT JOIN resume_analysis ra ON r.id = ra.resume_id
    WHERE r.user_id = :uid
    ORDER BY r.is_default DESC, r.created_at DESC
    LIMIT 1
");
$stmtResume->execute([':uid' => $userId]);
$resumeRow = $stmtResume->fetch();

$userSkills = [];
$targetRole = 'Software Engineer';
$userExperience = '2+ years';

if ($resumeRow && !empty($resumeRow['extracted_skills'])) {
    $userSkills = json_decode($resumeRow['extracted_skills'], true) ?: [];
}

// Also incorporate manual skills from user_skills table
$stmtUserSkills = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
$stmtUserSkills->execute([':uid' => $userId]);
$manualSkills = $stmtUserSkills->fetchAll(PDO::FETCH_COLUMN);
$allCandidateSkills = array_unique(array_merge($userSkills, $manualSkills));

// User preferences
$stmtPref = $db->prepare("SELECT preferred_roles, preferred_locations, preferred_types FROM user_preferences WHERE user_id = :uid LIMIT 1");
$stmtPref->execute([':uid' => $userId]);
$pref = $stmtPref->fetch();
if ($pref && !empty($pref['preferred_roles'])) {
    $roles = json_decode($pref['preferred_roles'], true) ?: [$pref['preferred_roles']];
    $targetRole = is_array($roles) ? reset($roles) : $pref['preferred_roles'];
}

// 2. Fetch active verified job vacancies from MySQL
$jobStmt = $db->prepare("
    SELECT j.*, 
           (SELECT COUNT(*) FROM saved_jobs sj WHERE sj.user_id = :uid AND sj.job_id = j.id) as is_saved
    FROM jobs j
    WHERE j.is_active = 1 AND j.is_scam_flagged = 0
      AND NOT EXISTS (
          SELECT 1 FROM job_applications ja
          WHERE ja.user_id = :exclude_uid
            AND ja.job_id = j.id
            AND ja.status IN ('Submitted', 'Employer submission confirmed', 'Applied', 'Under Review', 'Interview Selected', 'Interview Scheduled', 'Offer Received', 'Accepted')
      )
    ORDER BY j.created_at DESC
    LIMIT 40
");
$jobStmt->execute([':uid' => $userId, ':exclude_uid' => $userId]);
$activeJobs = $jobStmt->fetchAll(PDO::FETCH_ASSOC);

$recommendations = [];
$candidateSkillsLower = array_map('strtolower', $allCandidateSkills);

$matchCacheStmt = $db->prepare("
    INSERT INTO user_job_matches (
        id, user_id, job_id, match_score, matching_skills, missing_skills, compatibility_reasons, calculated_at
    ) VALUES (
        :id, :uid, :jid, :score, :matched, :missing, :reasons, NOW()
    )
    ON DUPLICATE KEY UPDATE
        match_score = VALUES(match_score),
        matching_skills = VALUES(matching_skills),
        missing_skills = VALUES(missing_skills),
        compatibility_reasons = VALUES(compatibility_reasons),
        updated_at = NOW()
");

foreach ($activeJobs as $job) {
    $jobSkills = json_decode($job['skills'] ?? '[]', true) ?: [];
    $jobReqs = json_decode($job['requirements'] ?? '[]', true) ?: [];
    $requiredSet = array_unique(array_merge($jobSkills, $jobReqs));

    $matched = [];
    $missing = [];

    foreach ($requiredSet as $req) {
        $cleanReq = trim($req);
        if ($cleanReq === '') continue;
        if (in_array(strtolower($cleanReq), $candidateSkillsLower)) {
            $matched[] = $cleanReq;
        } else {
            $missing[] = $cleanReq;
        }
    }

    // Weighted scoring
    $skillCount = count($requiredSet);
    $skillScore = $skillCount > 0 ? (count($matched) / $skillCount) * 60 : 40;

    // Title / Role keyword similarity
    $titleScore = 0;
    $roleWords = explode(' ', strtolower($targetRole));
    foreach ($roleWords as $w) {
        if (strlen($w) > 3 && strpos(strtolower($job['title']), $w) !== false) {
            $titleScore += 15;
        }
    }
    $titleScore = min(25, $titleScore);

    // Location / Work mode compatibility
    $modeScore = 15;
    if ($pref && !empty($pref['remote_only']) && $job['work_mode'] === 'Onsite') {
        $modeScore = 5;
    }

    $finalScore = intval(min(98, max(45, round($skillScore + $titleScore + $modeScore))));

    $reasons = [];
    if (count($matched) > 0) {
        $reasons[] = "You match " . count($matched) . " key required technical skills (" . implode(', ', array_slice($matched, 0, 3)) . ").";
    }
    if ($job['work_mode'] === 'Remote') {
        $reasons[] = "100% remote position compatible with your flexible preferences.";
    }
    if (empty($missing)) {
        $reasons[] = "All primary vacancy prerequisites are satisfied by your profile.";
    } else {
        $reasons[] = "Acquiring " . implode(', ', array_slice($missing, 0, 2)) . " will increase interview probability.";
    }

    // Cache in user_job_matches table
    $matchId = 'ujm_' . substr(md5($userId . '_' . $job['id']), 0, 16);
    $matchCacheStmt->execute([
        ':id'      => $matchId,
        ':uid'     => $userId,
        ':jid'     => $job['id'],
        ':score'   => $finalScore,
        ':matched' => json_encode($matched),
        ':missing' => json_encode($missing),
        ':reasons' => json_encode($reasons)
    ]);

    $recommendations[] = [
        'id'              => $job['id'],
        'title'           => $job['title'],
        'company'         => $job['company_name'],
        'companyLogo'     => $job['company_logo'] ?: '',
        'location'        => $job['location'],
        'workMode'        => $job['work_mode'] ?: 'Remote',
        'type'            => $job['type'],
        'salary'          => $job['salary'],
        'salaryMin'       => $job['salary_min'] ? intval($job['salary_min']) : null,
        'salaryMax'       => $job['salary_max'] ? intval($job['salary_max']) : null,
        'experience'      => $job['experience'],
        'description'     => $job['description'],
        'requirements'    => $jobReqs,
        'skills'          => $jobSkills,
        'matchedSkills'   => $matched,
        'missingSkills'   => $missing,
        'matchScore'      => $finalScore,
        'isSaved'         => (bool)$job['is_saved'],
        'reasons'         => $reasons,
        'externalUrl'     => $job['external_url'] ?: '',
        'sourceId'        => $job['source_id'] ?: 'manual',
        'sourceName'      => $job['source_name'] ?: 'Verified Partner',
        'lastVerifiedDate'=> $job['last_scraped_at'] ? date('d M Y', strtotime($job['last_scraped_at'])) : date('d M Y'),
        'postedDate'      => $job['posted_date'] ?: ''
    ];
}

// Sort by highest match score
usort($recommendations, function($a, $b) {
    return $b['matchScore'] <=> $a['matchScore'];
});

jsonSuccess([
    'total'           => count($recommendations),
    'target_role'     => $targetRole,
    'candidate_skills'=> $allCandidateSkills,
    'recommendations' => $recommendations
], 'Personalized job recommendations generated successfully');
