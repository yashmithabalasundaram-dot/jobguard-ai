<?php
// Test AI Resume Matching, Skill Gap, and Roadmap APIs
require_once __DIR__ . '/config/database.php';

$db = getDatabaseConnection();

// 1. Get an existing test user or token
$uStmt = $db->query("SELECT id, auth_token, email FROM users WHERE auth_token IS NOT NULL LIMIT 1");
$user = $uStmt->fetch();

if (!$user) {
    echo "No authenticated user found.\n";
    exit(1);
}

$token = $user['auth_token'];
echo "Testing with user: {$user['email']} (token: " . substr($token, 0, 10) . "...)\n";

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

// 1. Test Match Resume API
echo "\n--- 1. Testing Job Match with Resume API --- \n";
$matchRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/jobs/match_resume.php', 'GET', null, $token);
echo "HTTP Code: {$matchRes['code']}\n";
if ($matchRes['code'] === 200 && $matchRes['body']['success']) {
    $data = $matchRes['body']['data'];
    echo "Matched jobs count: " . $data['totalMatched'] . "\n";
    if (!empty($data['recommendations'])) {
        $topJob = $data['recommendations'][0];
        echo "Top Match: {$topJob['title']} at {$topJob['company']} (Score: {$topJob['matchScore']}%)\n";
        echo "Explanation: {$topJob['explanation']}\n";
        echo "Link: {$topJob['externalUrl']}\n";
    }
} else {
    echo "Error: " . $matchRes['raw'] . "\n";
}

// 2. Test Skill Gap Analysis API
echo "\n--- 2. Testing Skill Gap Analysis API --- \n";
$gapRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/skill_gap.php?target_role=Senior+Android+Developer', 'GET', null, $token);
echo "HTTP Code: {$gapRes['code']}\n";
if ($gapRes['code'] === 200 && $gapRes['body']['success']) {
    $data = $gapRes['body']['data'];
    echo "Target Role: {$data['targetRole']}\n";
    echo "Readiness: {$data['readinessPercentage']}%\n";
    echo "Matched Skills: " . implode(', ', $data['matchedSkills']) . "\n";
    echo "Missing Skills: " . implode(', ', $data['missingSkills']) . "\n";
    echo "User Choices Count: " . count($data['userChoices']) . "\n";
    foreach ($data['userChoices'] as $choice) {
        echo " - Choice: {$choice['title']} [{$choice['badge']}]\n";
    }
} else {
    echo "Error: " . $gapRes['raw'] . "\n";
}

// 3. Test Generate Roadmap (Improve While Working)
echo "\n--- 3. Testing Generate Roadmap: While Working --- \n";
$genRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/roadmap.php?action=generate', 'POST', [
    'roadmap_type' => 'while_working',
    'target_role'  => 'Senior Android Developer',
    'weekly_hours' => 6
], $token);
echo "HTTP Code: {$genRes['code']}\n";
if ($genRes['code'] === 200 && $genRes['body']['success']) {
    $rm = $genRes['body']['data']['roadmap'];
    $tasks = $genRes['body']['data']['tasks'];
    echo "Generated Roadmap ID: {$rm['id']} | Type: {$rm['roadmapType']} | Weekly Hours: {$rm['weeklyHours']}\n";
    echo "Tasks generated: " . count($tasks) . "\n";
    foreach ($tasks as $task) {
        echo " - Week {$task['weekNumber']}: {$task['title']} ({$task['estimatedHours']} hrs) [Status: {$task['status']}]\n";
        echo "   Objective: {$task['learningObjective']}\n";
        echo "   Project: {$task['practiceProject']}\n";
        echo "   Resource: {$task['resourceTitle']} -> {$task['resourceUrl']}\n";
    }

    // 4. Test Task Update
    echo "\n--- 4. Testing Task Status Update --- \n";
    $firstTask = $tasks[0];
    $updRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/roadmap.php?action=update_task', 'POST', [
        'task_id' => $firstTask['id'],
        'status'  => 'completed'
    ], $token);
    echo "Update Code: {$updRes['code']} | Status: " . json_encode($updRes['body']) . "\n";

    // 5. Test Current Roadmap retrieval
    echo "\n--- 5. Testing Get Current Roadmap --- \n";
    $curRes = callApi('http://127.0.0.1/jobguard_ai/backend/api/ai/roadmap.php?action=current&type=while_working', 'GET', null, $token);
    echo "Current Code: {$curRes['code']}\n";
    echo "Completion Pct: {$curRes['body']['data']['roadmap']['completionPct']}%\n";
    echo "Completed Tasks: {$curRes['body']['data']['roadmap']['completedTasks']}/{$curRes['body']['data']['roadmap']['totalTasks']}\n";
} else {
    echo "Error: " . $genRes['raw'] . "\n";
}

echo "\nAll backend AI tests complete!\n";

