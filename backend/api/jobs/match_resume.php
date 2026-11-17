<?php
// =====================================================================
// JobGuard AI - Real Job Matching API
// Endpoint: GET / POST /api/jobs/match_resume.php
// Compares extracted resume skills with verified job listings in MySQL.
// Calculates transparent match scores, matched/missing skills, and explanations.
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

// 1. Get user's latest resume analysis & skills
$resStmt = $db->prepare("
    SELECT ra.*, r.file_name, r.upload_date
    FROM resume_analysis ra
    JOIN resumes r ON ra.resume_id = r.id
    WHERE ra.user_id = :uid
    ORDER BY ra.analyzed_at DESC
    LIMIT 1
");
$resStmt->execute([':uid' => $currentUser['id']]);
$resumeAnalysis = $resStmt->fetch();

// Also retrieve registered user skills
$skillsStmt = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
$skillsStmt->execute([':uid' => $currentUser['id']]);
$userSkills = $skillsStmt->fetchAll(PDO::FETCH_COLUMN);

$extractedSkills = [];
if ($resumeAnalysis && !empty($resumeAnalysis['extracted_skills'])) {
    $decoded = json_decode($resumeAnalysis['extracted_skills'], true);
    if (is_array($decoded)) {
        $extractedSkills = $decoded;
    }
}

// Merge user skills and resume extracted skills
$allUserSkills = array_values(array_unique(array_merge($userSkills, $extractedSkills)));
$lowerUserSkills = array_map('strtolower', $allUserSkills);

// 2. Fetch verified active jobs
$jobsStmt = $db->prepare("
    SELECT j.*,
           (SELECT COUNT(*) FROM saved_jobs sj WHERE sj.user_id = :uid AND sj.job_id = j.id) AS is_saved
    FROM jobs j
    WHERE j.is_active = 1
    ORDER BY j.created_at DESC
");
$jobsStmt->execute([':uid' => $currentUser['id']]);
$allJobs = $jobsStmt->fetchAll();

$matchedResults = [];

// Clean previous match cache for this user
$db->prepare("DELETE FROM ai_match_results WHERE user_id = :uid")->execute([':uid' => $currentUser['id']]);
$insertMatchStmt = $db->prepare("
    INSERT INTO ai_match_results (user_id, job_id, match_score, matching_skills, missing_skills, explanation)
    VALUES (:uid, :jid, :score, :matching, :missing, :expl)
");

foreach ($allJobs as $job) {
    $jobSkills = json_decode($job['skills'] ?? '[]', true) ?: [];
    $jobReqs = json_decode($job['requirements'] ?? '[]', true) ?: [];

    $matchingSkills = [];
    $missingSkills = [];

    foreach ($jobSkills as $skill) {
        if (in_array(strtolower($skill), $lowerUserSkills)) {
            $matchingSkills[] = $skill;
        } else {
            $missingSkills[] = $skill;
        }
    }

    $totalSkills = count($jobSkills);
    if ($totalSkills > 0) {
        $overlapFraction = count($matchingSkills) / $totalSkills;
        $calculatedScore = intval($overlapFraction * 80) + 15; // 15 base + up to 80
    } else {
        $calculatedScore = intval($job['match_score'] ?: 70);
    }
    $calculatedScore = min(98, max(30, $calculatedScore));

    // Transparent reason for recommendation
    if (count($matchingSkills) >= 3) {
        $explanation = "Strong match! Your profile includes " . count($matchingSkills) . " core requirements (" . implode(', ', array_slice($matchingSkills, 0, 3)) . ").";
    } elseif (count($matchingSkills) > 0) {
        $explanation = "Moderate match with your background in " . implode(', ', $matchingSkills) . ". Upskilling in " . implode(', ', array_slice($missingSkills, 0, 2)) . " is recommended.";
    } else {
        $explanation = "Potential growth opportunity. Requires learning " . implode(', ', array_slice($missingSkills, 0, 3)) . ".";
    }

    // Persist to ai_match_results
    $insertMatchStmt->execute([
        ':uid'      => $currentUser['id'],
        ':jid'      => $job['id'],
        ':score'    => $calculatedScore,
        ':matching' => json_encode($matchingSkills, JSON_UNESCAPED_UNICODE),
        ':missing'  => json_encode($missingSkills, JSON_UNESCAPED_UNICODE),
        ':expl'     => $explanation
    ]);

    $matchedResults[] = [
        'id'                    => $job['id'],
        'title'                 => $job['title'],
        'company'               => $job['company_name'],
        'companyLogo'           => $job['company_logo'] ?: '',
        'location'              => $job['location'],
        'type'                  => $job['type'],
        'salary'                => $job['salary'],
        'experience'            => $job['experience'],
        'description'           => $job['description'],
        'requirements'          => $jobReqs,
        'skills'                => $jobSkills,
        'matchedSkills'         => $matchingSkills,
        'missingSkills'         => $missingSkills,
        'matchScore'            => $calculatedScore,
        'explanation'           => $explanation,
        'isSaved'               => (bool)$job['is_saved'],
        'isScamFlagged'         => (bool)$job['is_scam_flagged'],
        'scamReason'            => $job['scam_reason'],
        'deadline'              => $job['deadline'] ?: '',
        'externalUrl'           => $job['external_url'] ?: '',
        'lastVerifiedDate'      => date('d M Y', strtotime($job['updated_at'] ?: $job['created_at']))
    ];
}

// Sort by highest match score descending
usort($matchedResults, function($a, $b) {
    return $b['matchScore'] - $a['matchScore'];
});

jsonSuccess([
    'totalMatched'      => count($matchedResults),
    'userSkills'        => $allUserSkills,
    'resumeOverallScore'=> $resumeAnalysis ? intval($resumeAnalysis['overall_score']) : null,
    'recommendations'   => $matchedResults
], 'Resume matched against real available jobs successfully');

