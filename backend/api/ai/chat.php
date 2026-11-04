<?php
// =====================================================================
// JobGuard AI - AI Career Help Assistant API
// Endpoint: GET / POST /api/ai/chat.php
// Provides persistent conversational career guidance, ATS tips, and interview prep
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
        $ins = $db->prepare("INSERT INTO ai_conversations (id, user_id, title) VALUES (:id, :uid, 'Career Assistant Chat')");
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
            ':msg' => "Hello {$userName}! I'm your JobGuard AI Career Coach. Ask me about optimizing your resume for ATS, preparing for technical interviews, finding target jobs, or closing skill gaps."
        ]);

        return ['id' => $convId, 'title' => 'Career Assistant Chat'];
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
        $wIns->execute([
            ':id' => $msgId,
            ':cid' => $conv['id'],
            ':uid' => $userId,
            ':msg' => "Chat history cleared. How can I assist your career journey today?"
        ]);

        sendJsonResponse(200, true, "Conversation cleared successfully", [
            'conversation_id' => $conv['id'],
            'messages' => [[
                'id' => $msgId,
                'sender' => 'ai',
                'message' => "Chat history cleared. How can I assist your career journey today?",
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
    $userSkills = $skillsStmt->fetchAll(PDO::FETCH_COLUMN) ?: ['Software Engineering', 'Kotlin', 'Android'];

    $resStmt = $db->prepare("
        SELECT ra.ats_score, ra.match_category 
        FROM resumes r 
        LEFT JOIN resume_analysis ra ON r.id = ra.resume_id 
        WHERE r.user_id = :uid AND r.is_primary = 1 
        ORDER BY r.uploaded_at DESC LIMIT 1
    ");
    $resStmt->execute([':uid' => $userId]);
    $resumeInfo = $resStmt->fetch();
    $atsScore = $resumeInfo ? $resumeInfo['ats_score'] : null;

    // 3. Generate AI Guidance Response
    $geminiApiKey = $env['GEMINI_API_KEY'] ?? '';
    $aiResponse = '';

    if (!empty($geminiApiKey)) {
        // Call Gemini API
        $systemPrompt = "You are JobGuard AI Career Coach. You are assisting candidate {$currentUser['name']}. " .
                        "Their skills are: " . implode(', ', $userSkills) . ". " .
                        ($atsScore ? "Their resume ATS score is {$atsScore}/100. " : "") .
                        "Provide concise, actionable, and encouraging career, resume, and interview advice. Keep responses under 150 words.";

        $postData = [
            'contents' => [
                [
                    'role' => 'user',
                    'parts' => [
                        ['text' => $systemPrompt . "\nUser Question: " . $userMsg]
                    ]
                ]
            ]
        ];

        $ch = curl_init("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" . $geminiApiKey);
        curl_setopt($ch, CURLOPT_HTTPHEADER, ['Content-Type: application/json']);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($postData));
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_TIMEOUT, 12);
        $result = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($httpCode === 200 && $result) {
            $jsonRes = json_decode($result, true);
            $aiResponse = $jsonRes['candidates'][0]['content']['parts'][0]['text'] ?? '';
        }
    }

    // Fallback: Intelligent Career Rule Engine if Gemini key not set or network down
    if (empty($aiResponse)) {
        $q = strtolower($userMsg);
        $skillsStr = implode(', ', array_slice($userSkills, 0, 4));

        if (strpos($q, 'resume') !== false || strpos($q, 'ats') !== false || strpos($q, 'score') !== false) {
            $scoreNote = $atsScore ? "Your current ATS score is {$atsScore}%." : "Make sure you upload your latest PDF resume in the Resume tab.";
            $aiResponse = "To maximize your resume for ATS screening:\n1. {$scoreNote}\n2. Emphasize impact using quantifiable metrics (e.g., 'Reduced startup latency by 35%').\n3. Align keywords from your skills ({$skillsStr}) directly with job requirements.\n4. Avoid multi-column layouts, graphics, or nested tables that trip up automated parsers.";
        } elseif (strpos($q, 'interview') !== false || strpos($q, 'prep') !== false || strpos($q, 'question') !== false) {
            $aiResponse = "Here is a targeted 3-step preparation strategy for your background in {$skillsStr}:\n1. Technical Core: Review DSA patterns and Jetpack Compose state lifecycles.\n2. STAR Technique: Structure behavioral answers (Situation, Task, Action, Result) focusing on challenges you solved.\n3. Mock Sessions: Practice explaining your architecture decisions out loud.";
        } elseif (strpos($q, 'skill') !== false || strpos($q, 'learn') !== false || strpos($q, 'gap') !== false) {
            $aiResponse = "Based on current market demands for your profile, high-value skills to master next are: Kotlin Coroutines & Flow, Modern Room/Offline Sync, CI/CD with GitHub Actions, and Jetpack Compose Navigation 2.8+. Check the 'Learning Roadmap' tab for curated modules.";
        } elseif (strpos($q, 'salary') !== false || strpos($q, 'offer') !== false || strpos($q, 'negotiat') !== false) {
            $aiResponse = "When discussing compensation:\n1. Research median benchmarks for your experience level and region.\n2. Highlight your specialized expertise in {$skillsStr}.\n3. Always negotiate total compensation (base, bonus, equity, and remote allowances).";
        } elseif (strpos($q, 'job') !== false || strpos($q, 'apply') !== false || strpos($q, 'search') !== false) {
            $aiResponse = "To streamline your job hunt:\n1. Browse the live vacancies under Job Search.\n2. Tailor your resume summary to each target role.\n3. Track every submission stage inside your Application Tracker for timely follow-ups.";
        } else {
            $aiResponse = "Great question! As your JobGuard AI career coach, I recommend focusing on building verifiable projects in {$skillsStr}, refining your ATS resume keywords, and applying early to newly posted vacancies. How can I help you dive deeper into this?";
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
