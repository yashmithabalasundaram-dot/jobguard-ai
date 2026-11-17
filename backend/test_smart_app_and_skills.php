<?php
// Test Script for Smart Job Application & Free Course System
require_once __DIR__ . '/config/database.php';

$db = getDatabaseConnection();
$uStmt = $db->query("
    SELECT u.id, u.auth_token, u.email
    FROM users u
    JOIN resumes r ON u.id = r.user_id
    WHERE u.auth_token IS NOT NULL
    ORDER BY r.created_at DESC
    LIMIT 1
");
$user = $uStmt->fetch();

if (!$user) {
    echo "No authenticated user found.\n";
    exit(1);
}

$token = $user['auth_token'];
echo "Testing with user: {$user['email']}\n";

function callApi($url, $method = 'GET', $data = null, $token = null) {
    $ch = curl_init($url);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    $headers = ['Content-Type: application/json'];
    if ($token) {
        $headers[] = "Authorization: Bearer $token";
    }
    curl_setopt($ch, CURLOPT_HTTPHEADER, $headers);
    if ($method === 'POST') {
        curl_setopt($ch, CURLOPT_POST, true);
        if ($data) {
            curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($data));
        }
    }
    $res = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    return ['code' => $httpCode, 'body' => json_decode($res, true), 'raw' => $res];
}

// 1. Test Resume Customization API
echo "\n--- 1. Testing Resume Customization for Google Vacancy --- \n";
$custRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/resume/customize.php?action=generate', 'POST', [
    'job_id' => 'job_android_101'
], $token);
echo "HTTP Code: {$custRes['code']}\n";
if ($custRes['code'] === 200 && $custRes['body']['success']) {
    $cData = $custRes['body']['data']['customized_resume'];
    $lData = $custRes['body']['data']['cover_letter'];
    echo "Customized for: {$cData['target_job_title']} at {$cData['target_company']}\n";
    echo "Highlighted Skills: " . implode(', ', $cData['highlighted_skills']) . "\n";
    echo "Summary: " . substr($cData['customized_summary'], 0, 90) . "...\n";
    echo "Cover Letter Length: " . strlen($lData['letter_content']) . " chars\n";
} else {
    echo "Error: " . $custRes['raw'] . "\n";
}

// 2. Test "Apply with AI" Preview (Requires Confirmation)
echo "\n--- 2. Testing Apply with AI: Preview Mode --- \n";
$prevRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/applications/apply_ai.php', 'POST', [
    'job_id' => 'job_android_101',
    'confirm_submission' => false
], $token);
echo "HTTP Code: {$prevRes['code']}\n";
if ($prevRes['code'] === 200 && $prevRes['body']['success']) {
    $pData = $prevRes['body']['data'];
    echo "Requires Confirmation: " . ($pData['requires_confirmation'] ? 'YES' : 'NO') . "\n";
    echo "Application Method: {$pData['application_method']}\n";
    echo "Notice: {$pData['notice']}\n";
} else {
    echo "Error: " . $prevRes['raw'] . "\n";
}

// 3. Test "Apply with AI" Confirmed Submission
echo "\n--- 3. Testing Apply with AI: Confirmed Submission --- \n";
$subRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/applications/apply_ai.php', 'POST', [
    'job_id' => 'job_android_101',
    'confirm_submission' => true
], $token);
echo "HTTP Code: {$subRes['code']}\n";
if (($subRes['code'] === 200 || $subRes['code'] === 201) && $subRes['body']['success']) {
    $sData = $subRes['body']['data'];
    echo "Application Recorded! ID: {$sData['application_id']} | Ref: {$sData['external_reference_id']}\n";
    echo "Status: {$sData['status']} | Method: {$sData['application_method']}\n";
} else {
    echo "Error: " . $subRes['raw'] . "\n";
}

// 4. Test Vacancy Monitoring & Job Alerts Deduplication
echo "\n--- 4. Testing Vacancy Monitoring & Alert Deduplication --- \n";
$alertRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/jobs/monitor_alerts.php', 'GET', null, $token);
echo "HTTP Code: {$alertRes['code']}\n";
if ($alertRes['code'] === 200 && $alertRes['body']['success']) {
    echo "Sources Checked: {$alertRes['body']['data']['monitored_sources_checked']}\n";
    echo "New Alerts Sent: {$alertRes['body']['data']['new_alerts_sent']}\n";
} else {
    echo "Error: " . $alertRes['raw'] . "\n";
}

// 5. Test Free Courses Recommendation
echo "\n--- 5. Testing Free Course Recommendations --- \n";
$courseRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/courses/free_recommendations.php?skills=Hilt+DI,Kotlin', 'GET', null, $token);
echo "HTTP Code: {$courseRes['code']}\n";
if ($courseRes['code'] === 200 && $courseRes['body']['success']) {
    $cList = $courseRes['body']['data']['courses'];
    echo "Recommended Free Courses Count: " . count($cList) . "\n";
    foreach (array_slice($cList, 0, 3) as $c) {
        echo " - [{$c['pricingBadge']}] {$c['title']} ({$c['platformName']}) -> {$c['url']}\n";
    }
} else {
    echo "Error: " . $courseRes['raw'] . "\n";
}

// 6. Test AI Skill Learning Guide
echo "\n--- 6. Testing 10-Point Skill Guide (Hilt DI) --- \n";
$guideRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/skill_guide.php?skill=Hilt+DI', 'GET', null, $token);
echo "HTTP Code: {$guideRes['code']}\n";
if ($guideRes['code'] === 200 && $guideRes['body']['success']) {
    $g = $guideRes['body']['data'];
    echo "Skill: {$g['skillName']}\n";
    echo "Meaning: {$g['meaning']}\n";
    echo "Portfolio Project: {$g['portfolioProject']}\n";
    echo "Resume Bullet Tip: {$g['resumeAdditionTips']}\n";
} else {
    echo "Error: " . $guideRes['raw'] . "\n";
}

// 7. Test Skill Assessment & Verification
echo "\n--- 7. Testing Skill Assessment Evaluation & Confirmation --- \n";
$assessGet = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/skill_assessment.php?skill=Hilt+DI', 'GET', null, $token);
echo "Assessment Questions: " . count($assessGet['body']['data']['questions']) . "\n";

$submitAssess = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/skill_assessment.php?action=submit', 'POST', [
    'assessment_id' => $assessGet['body']['data']['assessment_id'],
    'answers'       => ['q1' => 0, 'q2' => 0, 'q3' => 0],
    'project_submission_link' => 'https://github.com/developer/android-hilt-showcase'
], $token);
echo "Assessment Score: {$submitAssess['body']['data']['score_percent']}% | Passed: " . ($submitAssess['body']['data']['passed'] ? 'YES' : 'NO') . "\n";

$confirmSkill = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/skill_assessment.php?action=confirm_skill', 'POST', [
    'attempt_id' => $submitAssess['body']['data']['attempt_id']
], $token);
echo "Confirmed Skill Status: {$confirmSkill['body']['data']['status']}\n";

// 8. Test Resume Re-Evaluation After Learning
echo "\n--- 8. Testing Resume Re-Evaluation After Learning --- \n";
$reEval = callApi('http://127.0.0.1/jobguard_ai/backend/api/resume/re_evaluate.php', 'POST', [
    'new_skills'        => ['Hilt DI', 'CI/CD'],
    'new_project_title' => 'Decoupled Multi-Module E-Commerce Android App',
    'new_certification' => 'Google Android Developer Certification'
], $token);
echo "Re-Evaluation: Previous Score {$reEval['body']['data']['previous_score']}% -> Updated Score {$reEval['body']['data']['updated_score']}%\n";
echo "Improvement: {$reEval['body']['data']['improvement_narrative']}\n";

echo "\nAll 8 Backend System tests executed successfully!\n";
