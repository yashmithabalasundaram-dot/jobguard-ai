<?php
// =====================================================================
// JobGuard AI - AI Career & Help Assistant API
// Endpoint: GET / POST /api/ai/chat.php
// Explains how to use JobGuard AI, troubleshoots common issues,
// provides ATS guidance, application advice, and settings help.
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();
$userId = $currentUser['id'];
$env = loadEnv();

// Helper: Get or create active conversation
function getOrCreateConversation(PDO $db, string $userId, string $userName = 'there'): array {
    $stmt = $db->prepare("SELECT * FROM ai_conversations WHERE user_id = :uid ORDER BY updated_at DESC LIMIT 1");
    $stmt->execute([':uid' => $userId]);
    $conv = $stmt->fetch();

    if (!$conv) {
        $convId = 'conv_' . bin2hex(random_bytes(10));
        $ins = $db->prepare("INSERT INTO ai_conversations (id, user_id, title) VALUES (:id, :uid, 'JobGuard Help & Career Chat')");
        $ins->execute([':id' => $convId, ':uid' => $userId]);

        // Add welcome message
        $msgId = 'msg_' . bin2hex(random_bytes(10));
        $wIns = $db->prepare("
            INSERT INTO ai_messages (id, conversation_id, user_id, sender, message, created_at)
            VALUES (:id, :cid, :uid, 'ai', :msg, NOW())
        ");
        $wIns->execute([
            ':id' => $msgId,
            ':cid' => $convId,
            ':uid' => $userId,
            ':msg' => "Hello {$userName}! I am your JobGuard AI Help & Career Assistant. I can help you use the app, troubleshoot common issues, optimize your resume for ATS, search verified jobs, track applications, and configure notifications and settings. How can I assist you today?"
        ]);

        return ['id' => $convId, 'title' => 'JobGuard Help & Career Chat'];
    }

    return $conv;
}

$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'GET') {
    $conv = getOrCreateConversation($db, $userId, $currentUser['full_name'] ?? 'there');

    $mStmt = $db->prepare("
        SELECT id, sender, message, created_at 
        FROM ai_messages 
        WHERE conversation_id = :cid 
        ORDER BY created_at ASC
    ");
    $mStmt->execute([':cid' => $conv['id']]);
    $messages = $mStmt->fetchAll();

    sendJsonResponse(200, true, "Chat conversation retrieved", [
        'conversation_id' => $conv['id'],
        'title' => $conv['title'],
        'messages' => $messages
    ]);
}

if ($method === 'POST') {
    $rawInput = file_get_contents('php://input');
    $data = json_decode($rawInput, true) ?: [];
    $action = $_GET['action'] ?? ($data['action'] ?? 'send');

    $conv = getOrCreateConversation($db, $userId, $currentUser['full_name'] ?? 'there');

    if ($action === 'clear') {
        $del = $db->prepare("DELETE FROM ai_messages WHERE conversation_id = :cid");
        $del->execute([':cid' => $conv['id']]);

        // Re-insert initial welcome message
        $msgId = 'msg_' . bin2hex(random_bytes(10));
        $wIns = $db->prepare("
            INSERT INTO ai_messages (id, conversation_id, user_id, sender, message, created_at)
            VALUES (:id, :cid, :uid, 'ai', :msg, NOW())
        ");
        $welcomeMsg = "Chat history cleared. How can I assist with your JobGuard AI experience today?";
        $wIns->execute([
            ':id' => $msgId,
            ':cid' => $conv['id'],
            ':uid' => $userId,
            ':msg' => $welcomeMsg
        ]);

        sendJsonResponse(200, true, "Conversation cleared successfully", [
            'conversation_id' => $conv['id'],
            'messages' => [[
                'id' => $msgId,
                'sender' => 'ai',
                'message' => $welcomeMsg,
                'created_at' => date('Y-m-d H:i:s')
            ]]
        ]);
    }

    $userMsg = trim($data['message'] ?? '');
    if (empty($userMsg)) {
        sendJsonResponse(400, false, "Message cannot be empty");
    }

    // 1. Insert user message
    $userMsgId = 'msg_' . bin2hex(random_bytes(10));
    $uStmt = $db->prepare("
        INSERT INTO ai_messages (id, conversation_id, user_id, sender, message, created_at)
        VALUES (:id, :cid, :uid, 'user', :msg, NOW())
    ");
    $uStmt->execute([
        ':id' => $userMsgId,
        ':cid' => $conv['id'],
        ':uid' => $userId,
        ':msg' => $userMsg
    ]);

    // 2. Fetch User Profile Context for AI personalization
    $skillsStmt = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
    $skillsStmt->execute([':uid' => $userId]);
    $userSkills = $skillsStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];

    $resStmt = $db->prepare("
        SELECT r.file_name, ra.overall_score as ats_score 
        FROM resumes r 
        LEFT JOIN resume_analysis ra ON r.id = ra.resume_id 
        WHERE r.user_id = :uid AND r.is_default = 1 
        ORDER BY r.created_at DESC LIMIT 1
    ");
    $resStmt->execute([':uid' => $userId]);
    $resumeInfo = $resStmt->fetch();
    $atsScore = $resumeInfo ? $resumeInfo['ats_score'] : null;

    // Fetch user counts for grounded truthful response
    $savedCountStmt = $db->prepare("SELECT COUNT(*) FROM saved_jobs WHERE user_id = :uid");
    $savedCountStmt->execute([':uid' => $userId]);
    $savedCount = (int)$savedCountStmt->fetchColumn();

    $appCountStmt = $db->prepare("SELECT COUNT(*) FROM job_applications WHERE user_id = :uid");
    $appCountStmt->execute([':uid' => $userId]);
    $appCount = (int)$appCountStmt->fetchColumn();

    // 3. Generate AI Guidance Response
    $geminiApiKey = $env['GEMINI_API_KEY'] ?? '';
    $aiResponse = '';

    if (!empty($geminiApiKey)) {
        // Call Gemini API
        $systemPrompt = "You are the official JobGuard AI Help & Career Assistant for candidate {$currentUser['full_name']}. " .
                        "Their skills are: " . (empty($userSkills) ? 'Not specified yet' : implode(', ', $userSkills)) . ". " .
                        ($atsScore ? "Their resume ATS score is {$atsScore}/100. " : "They have not uploaded a resume yet. ") .
                        "They have {$savedCount} saved jobs and {$appCount} active applications in MySQL. " .
                        "Instructions: " .
                        "1. Explain how to use JobGuard AI features (Dashboard, Upload Resume, Job Search, Scam Detection, Placements, Application Tracker, Skill Gap Analysis, Settings). " .
                        "2. Help troubleshoot issues with login, reset password, email verification, or saving profile data. " .
                        "3. Do NOT invent fake job vacancies, fake interview statuses, or imaginary private account details. " .
                        "4. Keep responses concise, supportive, and clear (under 150 words).";

        $postData = [
            'contents' => [
                [
                    'role' => 'user',
                    'parts' => [
                        ['text' => $systemPrompt . "\nUser Query: " . $userMsg]
                    ]
                ]
            ]
        ];

        $ch = curl_init("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" . $geminiApiKey);
        curl_setopt($ch, CURLOPT_HTTPHEADER, ['Content-Type: application/json']);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($postData));
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_TIMEOUT, 10);
        $result = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($httpCode === 200 && $result) {
            $jsonRes = json_decode($result, true);
            $aiResponse = $jsonRes['candidates'][0]['content']['parts'][0]['text'] ?? '';
        }
    }

    // Fallback: Truthful Domain Knowledge & Troubleshooting Engine
    if (empty($aiResponse)) {
        $q = strtolower($userMsg);
        $skillsStr = !empty($userSkills) ? implode(', ', array_slice($userSkills, 0, 4)) : 'software development';

        if (strpos($q, 'how to use') !== false || strpos($q, 'what is') !== false || strpos($q, 'features') !== false || strpos($q, 'help') !== false && strlen($q) < 15) {
            $aiResponse = "Welcome to JobGuard AI! Here is how to make the most of the app:\n" .
                          "1. Dashboard: View your real-time application count ({$appCount}), saved jobs ({$savedCount}), and profile progress.\n" .
                          "2. Job Search: Find verified engineering jobs with automated AI scam detection and bookmark target roles.\n" .
                          "3. Resume Upload: Upload your PDF to calculate your ATS match score.\n" .
                          "4. Application Tracker: Review the actual status of each submission.\n" .
                          "5. Settings: Configure email/WhatsApp alerts and manage security.";
        } elseif (strpos($q, 'troubleshoot') !== false || strpos($q, 'issue') !== false || strpos($q, 'error') !== false || strpos($q, 'not working') !== false) {
            $aiResponse = "Troubleshooting guide for common issues:\n" .
                          "• Connection Failed: Ensure the backend is reachable at the host IP.\n" .
                          "• Save Not Persisting: Complete required fields on the Personal Details and Education screens before tapping Save & Next.\n" .
                          "• Password Reset: Use the 'Forgot Password' link on the login screen to receive a secure reset token.\n" .
                          "• Resume Upload: Ensure your file is standard PDF or DOCX under 5MB.";
        } elseif (strpos($q, 'resume') !== false || strpos($q, 'ats') !== false || strpos($q, 'score') !== false) {
            $scoreNote = $atsScore ? "Your primary resume ATS score is {$atsScore}/100." : "You haven't analyzed a primary resume yet. Go to 'Upload Resume' to get an instant analysis.";
            $aiResponse = "ATS Resume Optimization Tips:\n1. {$scoreNote}\n2. Emphasize quantifiable achievements (e.g., 'Reduced app latency by 35%').\n3. Include core tech keywords: {$skillsStr}.\n4. Use a clean single-column layout without tables or graphics for maximum readability.";
        } elseif (strpos($q, 'search') !== false || strpos($q, 'filter') !== false || strpos($q, 'job') !== false) {
            $aiResponse = "Job Search in JobGuard AI:\n" .
                          "• Use the Search Jobs screen to search real listings stored in MySQL by title, company, or skill.\n" .
                          "• Every listing is screened by our AI scam detection engine to flag high-risk or upfront fee requests.\n" .
                          "• Tap the bookmark icon on any job to add it to your Saved Jobs tab.";
        } elseif (strpos($q, 'application') !== false || strpos($q, 'apply') !== false || strpos($q, 'track') !== false) {
            $aiResponse = "Application Tracking:\n" .
                          "• You currently have {$appCount} active application(s) recorded in your account.\n" .
                          "• When you submit an application, it is immediately registered in MySQL with date and status.\n" .
                          "• Open 'Application Tracker' from the dashboard to inspect each status change.";
        } elseif (strpos($q, 'notification') !== false || strpos($q, 'alert') !== false || strpos($q, 'whatsapp') !== false || strpos($q, 'email') !== false) {
            $aiResponse = "Notification Preferences:\n" .
                          "• Go to Settings & Privacy > Notification Preferences.\n" .
                          "• You can independently toggle Email alerts, WhatsApp notifications, and In-App alerts.\n" .
                          "• WhatsApp alerts require a verified phone number and active WhatsApp Cloud API configuration on the backend.";
        } elseif (strpos($q, 'settings') !== false || strpos($q, 'password') !== false || strpos($q, 'security') !== false || strpos($q, 'logout') !== false) {
            $aiResponse = "Settings & Security:\n" .
                          "• Change Password: Enter your current password and a new secure password (8+ characters) in Settings & Privacy.\n" .
                          "• Privacy Controls: Manage profile visibility and data storage consent.\n" .
                          "• Log Out: Tapping Log Out prompts a confirmation dialog ('Are you sure?') and clears your local session securely.";
        } elseif (strpos($q, 'interview') !== false || strpos($q, 'prep') !== false) {
            $aiResponse = "Targeted Interview Preparation for {$skillsStr}:\n" .
                          "1. Architecture: Be prepared to walk through MVVM, Coroutines state flows, and Room caching.\n" .
                          "2. Behavioral: Structure your answers using the STAR format (Situation, Task, Action, Result).\n" .
                          "3. System Design: Review offline-first data sync and token refresh mechanisms.";
        } else {
            $aiResponse = "I am here to help you navigate JobGuard AI and succeed in your job hunt. You can ask me how to upload your resume, search verified jobs, troubleshoot any errors, or prepare for technical interviews. What would you like to explore next?";
        }
    }

    // 4. Save AI Response
    $aiMsgId = 'msg_' . bin2hex(random_bytes(10));
    $aiStmt = $db->prepare("
        INSERT INTO ai_messages (id, conversation_id, user_id, sender, message, created_at)
        VALUES (:id, :cid, :uid, 'ai', :msg, NOW())
    ");
    $aiStmt->execute([
        ':id' => $aiMsgId,
        ':cid' => $conv['id'],
        ':uid' => $userId,
        ':msg' => $aiResponse
    ]);

    // Update conversation timestamp
    $upConv = $db->prepare("UPDATE ai_conversations SET updated_at = NOW() WHERE id = :cid");
    $upConv->execute([':cid' => $conv['id']]);

    // Return all messages
    $mStmt = $db->prepare("
        SELECT id, sender, message, created_at 
        FROM ai_messages 
        WHERE conversation_id = :cid 
        ORDER BY created_at ASC
    ");
    $mStmt->execute([':cid' => $conv['id']]);
    $messages = $mStmt->fetchAll();

    sendJsonResponse(200, true, "Message processed", [
        'conversation_id' => $conv['id'],
        'messages' => $messages,
        'latest_response' => $aiResponse
    ]);
}

sendJsonResponse(405, false, "Method not allowed");
