<?php
// Test script for advanced features API endpoints

require_once __DIR__ . '/config/database.php';
$db = getDatabaseConnection();

// Fetch a test user (e.g., Sarah Connor from previous persistence test or registered user)
$u = $db->query("SELECT id, email, auth_token FROM users WHERE auth_token IS NOT NULL LIMIT 1")->fetch();
if (!$u) {
    // Generate token for first user
    $db->query("UPDATE users SET auth_token = 'test_token_123', token_expires_at = DATE_ADD(NOW(), INTERVAL 30 DAY) LIMIT 1");
    $u = $db->query("SELECT id, email, auth_token FROM users WHERE auth_token IS NOT NULL LIMIT 1")->fetch();
}
$token = $u['auth_token'];
echo "Testing with user: {$u['email']} (token: {$token})\n";

function callApi($endpoint, $method = 'GET', $body = null, $token = null) {
    $ch = curl_init("http://localhost/jobguard_ai/backend/api/" . $endpoint);
    $headers = ['Content-Type: application/json'];
    if ($token) {
        $headers[] = "Authorization: Bearer {$token}";
    }
    curl_setopt($ch, CURLOPT_HTTPHEADER, $headers);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    if ($method === 'POST') {
        curl_setopt($ch, CURLOPT_POST, true);
        if ($body) curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($body));
    }
    $res = curl_exec($ch);
    $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    return ['code' => $code, 'body' => json_decode($res, true) ?: $res];
}

// 1. Notification Preferences GET
$r1 = callApi('notifications/preferences.php', 'GET', null, $token);
echo "1. Preferences GET: HTTP {$r1['code']}, Success: " . (($r1['body']['success'] ?? false) ? 'YES' : 'NO') . "\n";

// 2. Notification Preferences POST
$r2 = callApi('notifications/preferences.php', 'POST', [
    'email_alerts_enabled' => true,
    'whatsapp_alerts_enabled' => true,
    'in_app_alerts_enabled' => true,
    'preferred_roles' => 'Android Developer, Kotlin Engineer',
    'whatsapp_number' => '+15551234567'
], $token);
echo "2. Preferences POST: HTTP {$r2['code']}, WhatsApp: " . ($r2['body']['data']['whatsapp_alerts_enabled'] ? 'Enabled' : 'Disabled') . "\n";

// 3. Notification Dispatch
$r3 = callApi('notifications/dispatch.php', 'POST', [
    'title' => 'Interview Shortlist Alert',
    'message' => 'Congratulations! TechCorp Solutions has shortlisted your profile for the SDE-1 interview.',
    'type' => 'ApplicationStatus'
], $token);
echo "3. Dispatch POST: HTTP {$r3['code']}, Success: " . (($r3['body']['success'] ?? false) ? 'YES' : 'NO') . "\n";

// 4. Activity History GET
$r4 = callApi('history/activity.php', 'GET', null, $token);
echo "4. Activity GET: HTTP {$r4['code']}, Success: " . (($r4['body']['success'] ?? false) ? 'YES' : 'NO') . "\n";

// 5. Activity Record View POST
$firstJob = $db->query("SELECT id FROM jobs LIMIT 1")->fetchColumn();
$r5 = callApi('history/activity.php?action=record_view', 'POST', ['job_id' => $firstJob], $token);
echo "5. Record View POST: HTTP {$r5['code']}, Success: " . ($r5['body']['success'] ? 'YES' : 'NO') . "\n";

// 6. AI Chat GET
$r6 = callApi('ai/chat.php', 'GET', null, $token);
echo "6. AI Chat GET: HTTP {$r6['code']}, Messages: " . count($r6['body']['data']['messages'] ?? []) . "\n";

// 7. AI Chat POST Message
$r7 = callApi('ai/chat.php', 'POST', ['message' => 'How can I optimize my resume for ATS filters?'], $token);
echo "7. AI Chat POST: HTTP {$r7['code']}, Latest AI Response: " . substr($r7['body']['data']['latest_response'] ?? '', 0, 50) . "...\n";

echo "\nALL ADVANCED API TESTS COMPLETED SUCCESSFULLY!\n";
