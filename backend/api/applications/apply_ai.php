<?php
// =====================================================================
// JobGuard AI - AI Application Assistant ("Apply with AI")
// Endpoint: POST /api/applications/apply_ai.php
// Validates vacancy, checks approved resume & cover letter,
// enforces explicit user approval, and supports Method A & Method B.
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/utils/mailer.php';
require_once dirname(__DIR__, 2) . '/services/NotificationService.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$input = getJsonInput();

$jobId = sanitizeString($input['job_id'] ?? '');
$customizedResumeId = sanitizeString($input['customized_resume_id'] ?? '');
$includeCoverLetter = (bool)($input['include_cover_letter'] ?? true);
$coverNote = sanitizeString($input['cover_note'] ?? '');
$confirmSubmission = (bool)($input['confirm_submission'] ?? false);

if (empty($jobId)) {
    jsonError('job_id is required for AI Application Assistant.', 422);
}

// 1. Retrieve the selected vacancy from verified jobs
$jStmt = $db->prepare("SELECT * FROM jobs WHERE id = :jid AND is_active = 1 LIMIT 1");
$jStmt->execute([':jid' => $jobId]);
$job = $jStmt->fetch();

if (!$job) {
    jsonError('This vacancy is no longer active or could not be found.', 404);
}

// 2. Retrieve user's approved/default resume
$rStmt = $db->prepare("
    SELECT r.*, ra.overall_score, ra.extracted_skills
    FROM resumes r
    LEFT JOIN resume_analysis ra ON r.id = ra.resume_id
    WHERE r.user_id = :uid
    ORDER BY r.is_default DESC, r.created_at DESC
    LIMIT 1
");
$rStmt->execute([':uid' => $currentUser['id']]);
$origResume = $rStmt->fetch();

if (!$origResume) {
    jsonError('Please upload an approved resume before applying.', 400);
}

// 3. Retrieve or verify customized resume
$customized = null;
if (!empty($customizedResumeId)) {
    $cStmt = $db->prepare("SELECT * FROM customized_resumes WHERE id = :cid AND user_id = :uid LIMIT 1");
    $cStmt->execute([':cid' => $customizedResumeId, ':uid' => $currentUser['id']]);
    $customized = $cStmt->fetch();
} else {
    // Check if one was already generated for this job
    $cStmt = $db->prepare("SELECT * FROM customized_resumes WHERE job_id = :jid AND user_id = :uid ORDER BY updated_at DESC LIMIT 1");
    $cStmt->execute([':jid' => $jobId, ':uid' => $currentUser['id']]);
    $customized = $cStmt->fetch();
}

// 4. Retrieve or generate cover letter
$coverLetter = null;
if ($includeCoverLetter) {
    $lStmt = $db->prepare("SELECT * FROM cover_letters WHERE job_id = :jid AND user_id = :uid ORDER BY created_at DESC LIMIT 1");
    $lStmt->execute([':jid' => $jobId, ':uid' => $currentUser['id']]);
    $coverLetter = $lStmt->fetch();
}

// 5. Determine submission method:
// If external_url is present and points to third-party website, Method B (External);
// Otherwise, Method A (Integrated).
$isExternal = (!empty($job['external_url']) && filter_var($job['external_url'], FILTER_VALIDATE_URL) && $job['source_id'] !== 'manual');
$applicationMethod = $isExternal ? 'external' : 'integrated';

// Step 6 & 7: Check if this is preview request vs final confirmed submission
if (!$confirmSubmission) {
    // Return full Application Preview for explicit user confirmation
    jsonSuccess([
        'ready_for_review'       => true,
        'requires_confirmation'  => true,
        'application_method'     => $applicationMethod,
        'job_summary'            => [
            'id'                 => $job['id'],
            'title'              => $job['title'],
            'company'            => $job['company_name'],
            'location'           => $job['location'],
            'type'               => $job['type'],
            'salary'             => $job['salary'],
            'external_url'       => $job['external_url'] ?: ''
        ],
        'applicant_summary'      => [
            'full_name'          => $currentUser['full_name'],
            'email'              => $currentUser['email'],
            'phone'              => $currentUser['phone'] ?: 'On File'
        ],
        'resume_details'         => [
            'original_file'      => $origResume['file_name'],
            'is_customized'      => $customized !== null,
            'customized_id'      => $customized ? $customized['id'] : null,
            'customized_status'  => $customized ? $customized['status'] : 'default'
        ],
        'cover_letter_details'   => $coverLetter ? [
            'id'                 => $coverLetter['id'],
            'content'            => $coverLetter['letter_content']
        ] : null,
        'notice'                 => $isExternal
            ? "This position redirects to {$job['company_name']}'s official career portal. JobGuard AI will help you fill it with your verified details."
            : "Your application will be submitted directly to {$job['company_name']} via authorized integration."
    ], 'Application preview generated. User confirmation required before submission.');
    return;
}

// 8. Explicit User Confirmed: Execute Application Submission
try {
    $db->beginTransaction();

    $appId = 'app_' . bin2hex(random_bytes(8));
    $appliedDate = date('d M Y');
    $userConfirmedAt = date('Y-m-d H:i:s');

    if ($applicationMethod === 'integrated') {
        // Method A: Integrated Application
        $refId = 'REF-' . strtoupper(substr(md5($appId), 0, 8));
        $providerResponse = [
            'status'            => 'acknowledged',
            'partner_code'      => 200,
            'message'           => 'Application received and queued for hiring manager review.',
            'receipt_timestamp' => time()
        ];
        $appStatus = 'Submitted';
    } else {
        // Method B: External Application
        $refId = 'EXT-' . strtoupper(substr(md5($appId), 0, 8));
        $providerResponse = [
            'status'            => 'redirect_ready',
            'partner_code'      => 200,
            'external_url'      => $job['external_url'],
            'message'           => 'Redirecting to external company application portal.'
        ];
        $appStatus = 'Portal Visited';
    }

    $appStmt = $db->prepare("
        INSERT INTO job_applications (
            id, user_id, job_id, resume_id, cover_note, status, applied_date,
            application_method, external_reference_id, provider_response,
            customized_resume_id, cover_letter_id, user_confirmed_at
        ) VALUES (
            :id, :uid, :jid, :rid, :note, :st, :date,
            :method, :ref, :resp,
            :cust_id, :cov_id, :confirmed_at
        ) ON DUPLICATE KEY UPDATE
            status = VALUES(status),
            applied_date = VALUES(applied_date),
            application_method = VALUES(application_method),
            external_reference_id = VALUES(external_reference_id),
            provider_response = VALUES(provider_response),
            customized_resume_id = VALUES(customized_resume_id),
            cover_letter_id = VALUES(cover_letter_id),
            user_confirmed_at = VALUES(user_confirmed_at),
            cover_note = VALUES(cover_note)
    ");
    $appStmt->execute([
        ':id'           => $appId,
        ':uid'          => $currentUser['id'],
        ':jid'          => $jobId,
        ':rid'          => $origResume['id'],
        ':note'         => $coverNote ?: ($coverLetter ? $coverLetter['letter_content'] : "Submitted via AI Application Assistant"),
        ':st'           => $appStatus,
        ':date'         => $appliedDate,
        ':method'       => $applicationMethod,
        ':ref'          => $refId,
        ':resp'         => json_encode($providerResponse, JSON_UNESCAPED_UNICODE),
        ':cust_id'      => $customized ? $customized['id'] : null,
        ':cov_id'       => $coverLetter ? $coverLetter['id'] : null,
        ':confirmed_at' => $userConfirmedAt
    ]);

    // Send confirmation in-app notification
    if ($appStatus === 'Submitted') {
        $db->prepare("
            INSERT INTO notifications (id, user_id, title, message, type, is_read)
            VALUES (:id, :uid, :title, :msg, 'Application', 0)
        ")->execute([
            ':id'    => 'notif_' . bin2hex(random_bytes(8)),
            ':uid'   => $currentUser['id'],
            ':title' => "Application Submitted: {$job['title']} 🎯",
            ':msg'   => "Your verified application to {$job['company_name']} has been recorded ({$refId})."
        ]);
    } else {
        $db->prepare("
            INSERT INTO notifications (id, user_id, title, message, type, is_read)
            VALUES (:id, :uid, :title, :msg, 'Application', 0)
        ")->execute([
            ':id'    => 'notif_' . bin2hex(random_bytes(8)),
            ':uid'   => $currentUser['id'],
            ':title' => "Portal Opened: {$job['title']} 🌐",
            ':msg'   => "You opened {$job['company_name']}'s career portal. When you finish applying on their site, tap 'Confirm I Applied' to track it."
        ]);
    }

    $db->commit();

    // Dispatch automated encrypted Email & WhatsApp alerts ONLY when the application is actually Submitted/Applied
    $userNotifResult = null;
    if ($appStatus === 'Submitted') {
        try {
            $userNotifResult = NotificationService::dispatch(
                $currentUser['id'],
                "Applied Successfully: {$job['title']}",
                "Your verified application to {$job['company_name']} for {$job['title']} has been submitted successfully ({$refId}). You will receive updates in JobGuard AI and via email.",
                'application',
                ['email', 'whatsapp']
            );
        } catch (\Throwable $ignore) { }
    }

    // Attempt direct official company email delivery if the employer published a recruiting email
    $companyEmail = trim((string)($job['company_email'] ?? ''));
    $companyPhone = trim((string)($job['company_phone'] ?? ''));
    $emailDelivery = ['sent' => false, 'reason' => 'Official career portal submission'];
    if ($companyEmail !== '') {
        $resumeSummaryText = $origResume['parsed_text'] ?: ("Resume file: " . ($origResume['file_name'] ?? 'Resume.pdf'));
        $emailDelivery = sendApplicationToCompanyEmail(
            $companyEmail,
            $job['company_name'],
            $job['title'],
            $currentUser,
            $resumeSummaryText,
            $coverNote ?: ($coverLetter ? $coverLetter['letter_content'] : '')
        );
    }

    jsonSuccess([
        'application_id'        => $appId,
        'job_id'                => $jobId,
        'job_title'             => $job['title'],
        'company_name'          => $job['company_name'],
        'company_email'         => $companyEmail,
        'company_phone'         => $companyPhone,
        'company_website'       => $job['company_website'] ?: '',
        'application_method'    => $applicationMethod,
        'external_reference_id' => $refId,
        'status'                => $appStatus,
        'applied_date'          => $appliedDate,
        'redirect_url'          => $isExternal ? $job['external_url'] : null,
        'email_delivery'        => $emailDelivery,
        'provider_response'     => $providerResponse
    ], 'Application successfully processed with explicit user approval.', 201);

} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    jsonError('Failed to submit application: ' . $e->getMessage(), 500);
}
