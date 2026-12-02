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

    // 2.5 Fetch Recent Conversation History & Real Live Vacancies Context
    $histStmt = $db->prepare("
        SELECT sender, message FROM ai_messages
        WHERE conversation_id = :cid
        ORDER BY created_at DESC LIMIT 8
    ");
    $histStmt->execute([':cid' => $conv['id']]);
    $recentHistory = array_reverse($histStmt->fetchAll(PDO::FETCH_ASSOC));

    $appsStmt = $db->prepare("
        SELECT j.title, j.company_name, a.status, a.applied_date
        FROM job_applications a
        JOIN jobs j ON a.job_id = j.id
        WHERE a.user_id = :uid
        ORDER BY a.updated_at DESC LIMIT 5
    ");
    $appsStmt->execute([':uid' => $userId]);
    $recentApps = $appsStmt->fetchAll(PDO::FETCH_ASSOC);

    $liveJobsStmt = $db->query("
        SELECT title, company_name, location, work_mode, salary, source_name, external_url, skills
        FROM jobs
        WHERE is_active = 1 AND is_scam_flagged = 0 AND external_url LIKE 'https://%'
        ORDER BY created_at DESC LIMIT 5
    ");
    $topLiveJobs = $liveJobsStmt->fetchAll(PDO::FETCH_ASSOC);
    $totalActiveJobs = (int)$db->query("SELECT COUNT(*) FROM jobs WHERE is_active = 1 AND is_scam_flagged = 0 AND external_url LIKE 'https://%'")->fetchColumn();

    // Build rich grounded system prompt in Claude's helpful, structured reasoning style
    $skillsSummary = empty($userSkills) ? 'Not specified yet' : implode(', ', $userSkills);
    $appsSummary = empty($recentApps)
        ? 'None yet'
        : implode('; ', array_map(fn($a) => "{$a['title']} at {$a['company_name']} ({$a['status']})", $recentApps));
    $jobsSummary = implode('; ', array_map(fn($j) => "{$j['title']} at {$j['company_name']} [{$j['work_mode']}, {$j['salary']}]", $topLiveJobs));

    $systemPrompt = "You are JobGuard AI, an expert, empathetic, and deeply analytical career advisor modeled after Claude AI. " .
                    "Respond with clear structure, nuanced reasoning, concrete examples, and zero fluff. " .
                    "Candidate: {$currentUser['full_name']} | Skills: {$skillsSummary} | " .
                    ($atsScore ? "Resume ATS Score: {$atsScore}/100" : "Resume: Not uploaded yet") . " | " .
                    "Saved Jobs: {$savedCount} | Applications ({$appCount}): {$appsSummary} | " .
                    "Live Verified Official Vacancies in DB: {$totalActiveJobs} (Recent: {$jobsSummary}). " .
                    "Rules: Never fabricate companies, salaries, or statuses. Ground recommendations in real data above. Be actionable, warm, and thorough.";

    // 3. Generate AI Response — Priority: 1) Anthropic Claude API, 2) Gemini API, 3) OpenAI API, 4) Claude-Style Grounded Reasoning Engine
    $claudeApiKey = $env['ANTHROPIC_API_KEY'] ?? ($env['CLAUDE_API_KEY'] ?? '');
    $geminiApiKey = $env['GEMINI_API_KEY'] ?? '';
    $openaiApiKey = $env['OPENAI_API_KEY'] ?? '';
    $aiResponse = '';

    if (!empty($claudeApiKey)) {
        $claudeMessages = [];
        foreach ($recentHistory as $h) {
            $role = $h['sender'] === 'user' ? 'user' : 'assistant';
            if (empty($claudeMessages) && $role !== 'user') continue;
            if (!empty($claudeMessages) && end($claudeMessages)['role'] === $role) {
                $claudeMessages[count($claudeMessages) - 1]['content'] .= "\n" . $h['message'];
            } else {
                $claudeMessages[] = ['role' => $role, 'content' => $h['message']];
            }
        }
        if (empty($claudeMessages) || end($claudeMessages)['role'] !== 'user') {
            $claudeMessages[] = ['role' => 'user', 'content' => $userMsg];
        }

        $ch = curl_init("https://api.anthropic.com/v1/messages");
        curl_setopt_array($ch, [
            CURLOPT_HTTPHEADER => [
                'Content-Type: application/json',
                'x-api-key: ' . $claudeApiKey,
                'anthropic-version: 2023-06-01'
            ],
            CURLOPT_POST => true,
            CURLOPT_POSTFIELDS => json_encode([
                'model' => 'claude-3-5-sonnet-latest',
                'max_tokens' => 800,
                'system' => $systemPrompt,
                'messages' => $claudeMessages
            ]),
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => 18
        ]);
        $result = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($httpCode === 200 && $result) {
            $jsonRes = json_decode($result, true);
            $aiResponse = $jsonRes['content'][0]['text'] ?? '';
        }
    }

    if (empty($aiResponse) && !empty($geminiApiKey)) {
        $postData = [
            'contents' => [[
                'role' => 'user',
                'parts' => [['text' => $systemPrompt . "\n\nUser Query: " . $userMsg]]
            ]]
        ];
        $ch = curl_init("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" . $geminiApiKey);
        curl_setopt_array($ch, [
            CURLOPT_HTTPHEADER => ['Content-Type: application/json'],
            CURLOPT_POST => true,
            CURLOPT_POSTFIELDS => json_encode($postData),
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => 12
        ]);
        $result = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);
        if ($httpCode === 200 && $result) {
            $jsonRes = json_decode($result, true);
            $aiResponse = $jsonRes['candidates'][0]['content']['parts'][0]['text'] ?? '';
        }
    }

    if (empty($aiResponse) && !empty($openaiApiKey)) {
        $ch = curl_init("https://api.openai.com/v1/chat/completions");
        curl_setopt_array($ch, [
            CURLOPT_HTTPHEADER => [
                'Content-Type: application/json',
                'Authorization: Bearer ' . $openaiApiKey
            ],
            CURLOPT_POST => true,
            CURLOPT_POSTFIELDS => json_encode([
                'model' => 'gpt-4o-mini',
                'messages' => [
                    ['role' => 'system', 'content' => $systemPrompt],
                    ['role' => 'user', 'content' => $userMsg]
                ],
                'max_tokens' => 700
            ]),
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => 12
        ]);
        $result = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);
        if ($httpCode === 200 && $result) {
            $jsonRes = json_decode($result, true);
            $aiResponse = $jsonRes['choices'][0]['message']['content'] ?? '';
        }
    }

    // 4. Claude-Style Grounded Local Reasoning Engine (Zero-API-Key Live MySQL Intelligence)
    if (empty($aiResponse)) {
        $q = strtolower($userMsg);
        $name = $currentUser['full_name'] ?: 'there';
        $skillsStr = !empty($userSkills) ? implode(', ', array_slice($userSkills, 0, 6)) : 'your target domain';

        // Check if the user is searching or asking about specific jobs/roles
        if (preg_match('/\b(find|search|recommend|job|jobs|vacancy|vacancies|opening|openings|role|roles|remote|python|android|java|react|engineer|developer|manager|data)\b/i', $q)) {
            $keywords = array_values(array_filter(
                preg_split('/[\s,?.!]+/', $q),
                fn($w) => strlen($w) >= 3 && !in_array($w, ['find','search','jobs','job','for','the','with','and','show','give','best','any','are','there','openings','vacancies','roles','role','can','you','recommend'])
            ));
            $matchedLive = [];
            if (!empty($keywords)) {
                $kw = '%' . $keywords[0] . '%';
                $mStmt = $db->prepare("
                    SELECT title, company_name, location, work_mode, salary, source_name
                    FROM jobs
                    WHERE is_active = 1 AND is_scam_flagged = 0 AND external_url LIKE 'https://%'
                      AND (title LIKE :kw1 OR skills LIKE :kw2 OR description LIKE :kw3 OR work_mode LIKE :kw4)
                    ORDER BY created_at DESC LIMIT 4
                ");
                $mStmt->execute([':kw1' => $kw, ':kw2' => $kw, ':kw3' => $kw, ':kw4' => $kw]);
                $matchedLive = $mStmt->fetchAll(PDO::FETCH_ASSOC);
            }
            if (empty($matchedLive)) {
                $matchedLive = array_slice($topLiveJobs, 0, 4);
            }
            $listLines = [];
            foreach ($matchedLive as $idx => $j) {
                $num = $idx + 1;
                $listLines[] = "{$num}. **{$j['title']}** — {$j['company_name']} ({$j['work_mode']} • {$j['location']} • {$j['salary']})";
            }
            $aiResponse = "Hi {$name}, I scanned **{$totalActiveJobs} verified, authorized official vacancies** currently synced in JobGuard AI. Here are strong live openings matching your request:\n\n" .
                          implode("\n", $listLines) . "\n\n" .
                          "**Next Steps I Recommend:**\n" .
                          "• Open **Search Job Roles** to inspect full offer details, official websites, and contact options.\n" .
                          "• Use **Tailor Resume (AI)** on any role to align your skills ({$skillsStr}) before submitting.";
        } elseif (preg_match('/\b(cover letter|draft|write|pitch|email)\b/i', $q)) {
            $targetJob = !empty($topLiveJobs) ? $topLiveJobs[0] : ['title' => 'Software Engineer', 'company_name' => 'the hiring team'];
            $aiResponse = "Here is a concise, tailored cover letter draft grounded in your profile ({$skillsStr}):\n\n" .
                          "---\n" .
                          "Dear {$targetJob['company_name']} Hiring Team,\n\n" .
                          "I am writing to express my strong interest in the **{$targetJob['title']}** position. With hands-on experience in {$skillsStr}, I focus on building reliable, maintainable systems and delivering measurable product impact.\n\n" .
                          "I would welcome the opportunity to discuss how my background can contribute to your team's goals. My resume is attached for your review.\n\n" .
                          "Best regards,\n{$name}\n{$currentUser['email']}\n" .
                          "---\n\n" .
                          "Tell me a specific job title or company and I will customize every paragraph for that exact role.";
        } elseif (preg_match('/\b(resume|ats|cv|score|improve|optimize)\b/i', $q)) {
            $scoreLine = $atsScore
                ? "Your current primary resume scores **{$atsScore}/100** on ATS readiness."
                : "You haven't uploaded a primary resume yet — head to **Profile → My Resume & ATS Score** to upload a PDF/DOCX for live extraction.";
            $aiResponse = "Here is my structured ATS & Resume analysis for you, {$name}:\n\n" .
                          "**1. Current Status**\n• {$scoreLine}\n• Profile skills on file: {$skillsStr}\n\n" .
                          "**2. High-Impact Improvements**\n" .
                          "• **Quantify outcomes**: Rewrite duties as `Action Verb + Metric + Tech` (e.g., *'Reduced API latency by 42% using caching and indexed SQL queries'*).\n" .
                          "• **Mirror official JD keywords**: Match the exact phrasing from the company's authorized job posting.\n" .
                          "• **Clean parsing structure**: Stick to single-column layouts and standard headings (*Summary, Experience, Projects, Skills, Education*).\n\n" .
                          "Want me to rewrite one of your project or experience bullet points? Paste it here!";
        } elseif (preg_match('/\b(interview|prep|question|questions|star|mock|technical)\b/i', $q)) {
            $aiResponse = "Let's prepare strategically for your upcoming interviews using your core stack (**{$skillsStr}**):\n\n" .
                          "**1. Technical Deep-Dive Questions to Practice**\n" .
                          "• Walk through a challenging production bug you diagnosed end-to-end and what root-cause fix you shipped.\n" .
                          "• How do you design clean architecture, state management, and error handling under flaky network conditions?\n\n" .
                          "**2. Behavioral Framework (STAR)**\n" .
                          "• **Situation & Task**: Set context in 2 sentences.\n" .
                          "• **Action**: Highlight *your* specific engineering decisions and trade-offs.\n" .
                          "• **Result**: End with a concrete metric or user impact.\n\n" .
                          "**3. Questions to Ask the Interviewer**\n" .
                          "• *'What does success look like in the first 90 days for this role?'*\n\n" .
                          "Reply with a specific role name and I'll run a live mock interview question with feedback!";
        } elseif (preg_match('/\b(salary|negotiate|offer|compensation|ctc|package)\b/i', $q)) {
            $aiResponse = "Here is a structured framework for handling **Salary & Offer Negotiation**:\n\n" .
                          "1. **Anchor on market data**: Check the verified salary bands across JobGuard AI's {$totalActiveJobs} live listings before naming a number.\n" .
                          "2. **Defer early anchoring politely**: *'I'd love to learn more about the scope and expectations first; could you share the budgeted compensation range for this level?'*\n" .
                          "3. **Evaluate total compensation**: Weigh base salary, remote flexibility, bonus/equity, and learning growth together.\n\n" .
                          "Share the role and offer details if you want me to draft a polite counter-offer message.";
        } elseif (preg_match('/\b(application|apply|track|status|rejected|selected)\b/i', $q)) {
            $aiResponse = "Here is your live **Application Tracker** summary:\n\n" .
                          "• **Total Active Applications**: {$appCount}\n" .
                          "• **Saved Vacancies**: {$savedCount}\n" .
                          "• **Recent History**: {$appsSummary}\n\n" .
                          "Open the **Tracker** tab at the bottom to see your visual progress stepper, check whether you are **Selected for Interview** or **Rejected**, and update interview dates or recruiter notes anytime.";
        } elseif (preg_match('/\b(scam|fake|safe|authorized|official|verify)\b/i', $q)) {
            $aiResponse = "**How JobGuard AI Protects You from Fake Jobs:**\n\n" .
                          "• **Authorized Sources Only**: Every active job in Search Job Roles is verified to have an official `https://` company portal or permitted career feed (Canonical Greenhouse, Arbeitnow, RemoteOK, Jobicy, We Work Remotely).\n" .
                          "• **Zero Fee Rule**: Legitimate employers never ask for upfront registration, training, or equipment fees.\n" .
                          "• **Direct Company Reach**: When you apply, your application links directly to the company's official portal or published HR email/contact.";
        } else {
            $aiResponse = "Hi {$name}! I'm your **JobGuard AI Career Advisor** (powered by live MySQL context across **{$totalActiveJobs} verified official vacancies**).\n\n" .
                          "Here is how I can help you right now:\n" .
                          "• **Find Real Jobs**: Ask *'Find remote Python or Android jobs'* to search live authorized listings.\n" .
                          "• **Resume & ATS Review**: Paste a bullet point or ask how to improve your ATS score.\n" .
                          "• **Cover Letters**: Ask me to draft a tailored application pitch for any role.\n" .
                          "• **Interview Prep**: Ask for mock technical & behavioral questions for {$skillsStr}.\n" .
                          "• **Application Status**: Ask about your {$appCount} tracked application(s) or negotiation tips.\n\n" .
                          "What would you like to work on together?";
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
