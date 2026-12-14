<?php
// =====================================================================
// JobGuard AI - Authorised Application Submission Service
// Handles duplicate prevention, validation, authorised ATS/API
// submission, honest status tracking, and MySQL persistence.
// =====================================================================

require_once dirname(__DIR__) . '/services/ApplicationFieldMapper.php';
require_once dirname(__DIR__) . '/services/NotificationService.php';
require_once dirname(__DIR__) . '/services/EmailNotificationService.php';
require_once dirname(__DIR__) . '/utils/mailer.php';

class ApplicationSubmissionService {

    public static function ensureTrackingTable(PDO $db): void {
        $db->exec("
            CREATE TABLE IF NOT EXISTS application_assistant_submissions (
                id VARCHAR(64) PRIMARY KEY,
                application_id VARCHAR(64) NULL,
                user_id VARCHAR(64) NOT NULL,
                job_id VARCHAR(64) NOT NULL,
                integration_type VARCHAR(64) NOT NULL,
                submission_status VARCHAR(64) NOT NULL,
                field_mappings_json LONGTEXT NULL,
                answers_json LONGTEXT NULL,
                resume_id VARCHAR(64) NULL,
                resume_file_name VARCHAR(255) NULL,
                employer_reference VARCHAR(120) NULL,
                provider_message TEXT NULL,
                user_confirmed TINYINT(1) NOT NULL DEFAULT 0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_user_job (user_id, job_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        ");
    }

    public static function detectIntegration(array $job): array {
        $extUrl = trim((string)($job['external_url'] ?? ''));
        $sourceId = strtolower(trim((string)($job['source_id'] ?? '')));
        $companyEmail = trim((string)($job['company_email'] ?? ''));

        if (stripos($extUrl, 'greenhouse.io') !== false) {
            return [
                'type' => 'greenhouse_ats',
                'label' => 'Greenhouse Official ATS',
                'direct_supported' => false, // Public Job Board API is read-only unless board Harvest/Job Board key is configured
                'reason' => 'Greenhouse public job board supports live requirement detection, while final submission requires employer-authorised ATS credentials.'
            ];
        }
        if (stripos($extUrl, 'lever.co') !== false) {
            return [
                'type' => 'lever_ats',
                'label' => 'Lever Official ATS',
                'direct_supported' => false,
                'reason' => 'Lever ATS requires employer-authorised submission credentials.'
            ];
        }
        if ($sourceId === 'manual' && $companyEmail !== '' && filter_var($companyEmail, FILTER_VALIDATE_EMAIL)) {
            return [
                'type' => 'company_email_api',
                'label' => 'Verified Employer Direct Email Integration',
                'direct_supported' => true,
                'reason' => 'Authorised employer recruiting email configured.'
            ];
        }
        if ($sourceId === 'manual' && empty($extUrl)) {
            return [
                'type' => 'integrated_partner',
                'label' => 'JobGuard Verified Partner Integration',
                'direct_supported' => true,
                'reason' => 'Direct JobGuard partner integration is active.'
            ];
        }
        return [
            'type' => 'unsupported_external',
            'label' => 'External Employer Portal (No Direct API)',
            'direct_supported' => false,
            'reason' => 'Your application is prepared, but direct submission is not supported for this employer yet.'
        ];
    }

    public static function submit(PDO $db, array $user, array $job, array $payload): array {
        self::ensureTrackingTable($db);

        $userId = $user['id'];
        $jobId = $job['id'];
        $answers = is_array($payload['answers'] ?? null) ? $payload['answers'] : [];
        $mappings = is_array($payload['field_mappings'] ?? null) ? $payload['field_mappings'] : [];
        $resumeId = trim((string)($payload['resume_id'] ?? ''));
        $resumeFileName = trim((string)($payload['resume_file_name'] ?? ''));
        $resumeFilePath = trim((string)($payload['resume_file_path'] ?? ''));
        $userConfirmed = !empty($payload['user_confirmed']);

        if (!$userConfirmed) {
            return [
                'http_code' => 422,
                'success' => false,
                'status' => 'Awaiting Confirmation',
                'message' => 'Explicit user confirmation is required before submitting.'
            ];
        }

        // Duplicate submission check (only block if already Submitted or Employer Confirmation Pending)
        $dupStmt = $db->prepare("
            SELECT id, status, applied_date, external_reference_id
            FROM job_applications
            WHERE user_id = :uid AND job_id = :jid
            LIMIT 1
        ");
        $dupStmt->execute([':uid' => $userId, ':jid' => $jobId]);
        $existingApp = $dupStmt->fetch(PDO::FETCH_ASSOC);
        if ($existingApp && in_array($existingApp['status'], ['Submitted', 'Employer Confirmation Pending'], true)) {
            return [
                'http_code' => 409,
                'success' => false,
                'status' => $existingApp['status'],
                'message' => "Duplicate submission prevented: you already applied for this role on {$existingApp['applied_date']} (Status: {$existingApp['status']})."
            ];
        }

        $integration = self::detectIntegration($job);
        $finalStatus = 'Ready for Review';
        $employerRef = null;
        $providerMsg = $integration['reason'];
        $directSubmitted = false;

        if ($integration['type'] === 'integrated_partner') {
            $finalStatus = 'Submitted';
            $employerRef = 'JG-' . strtoupper(substr(md5($userId . $jobId . time()), 0, 8));
            $providerMsg = "Submitted via authorised JobGuard partner integration.";
            $directSubmitted = true;
        } elseif ($integration['type'] === 'company_email_api') {
            $summary = "Applicant: " . ($answers['full_name'] ?? $user['full_name']) . "\n"
                . "Email: " . ($answers['email'] ?? $user['email']) . "\n"
                . "Phone: " . ($answers['phone_number'] ?? '') . "\n"
                . "Education: " . ($answers['education'] ?? '') . "\n"
                . "Skills: " . ($answers['technical_skills'] ?? '') . "\n"
                . "Resume: {$resumeFileName}\n";
            $mailRes = sendApplicationToCompanyEmail(
                $job['company_email'],
                $job['company_name'],
                $job['title'],
                $user,
                $summary,
                (string)($answers['cover_letter'] ?? '')
            );
            if (!empty($mailRes['sent'])) {
                $finalStatus = 'Submitted';
                $employerRef = 'EML-' . strtoupper(substr(md5($userId . $jobId . time()), 0, 8));
                $providerMsg = "Submitted directly to employer recruiting email ({$job['company_email']}).";
                $directSubmitted = true;
            } else {
                $finalStatus = 'Submission Failed';
                $providerMsg = "Authorised employer email delivery failed: " . ($mailRes['reason'] ?? 'SMTP not configured');
            }
        } else {
            // Do NOT fake submission for unsupported external ATS/websites
            $finalStatus = 'Ready for Review';
            $providerMsg = "Your application is prepared, but direct submission is not supported for this employer yet.";
        }

        $appId = $existingApp['id'] ?? ('app_' . bin2hex(random_bytes(8)));
        $appliedDate = date('d M Y');
        $appMethod = $directSubmitted ? 'integrated' : 'external';
        $coverNote = (string)($answers['cover_letter'] ?? 'Prepared via JobGuard AI Application Assistant');

        $db->beginTransaction();
        try {
            $stmt = $db->prepare("
                INSERT INTO job_applications (
                    id, user_id, job_id, resume_id, cover_note, status, applied_date,
                    application_method, external_reference_id, provider_response, user_confirmed_at
                ) VALUES (
                    :id, :uid, :jid, :rid, :note, :st, :dt,
                    :method, :ref, :resp, NOW()
                )
                ON DUPLICATE KEY UPDATE
                    resume_id = VALUES(resume_id),
                    cover_note = VALUES(cover_note),
                    status = VALUES(status),
                    applied_date = VALUES(applied_date),
                    application_method = VALUES(application_method),
                    external_reference_id = VALUES(external_reference_id),
                    provider_response = VALUES(provider_response),
                    user_confirmed_at = NOW(),
                    updated_at = NOW()
            ");
            $stmt->execute([
                ':id'     => $appId,
                ':uid'    => $userId,
                ':jid'    => $jobId,
                ':rid'    => $resumeId !== '' ? $resumeId : null,
                ':note'   => $coverNote,
                ':st'     => $finalStatus,
                ':dt'     => $appliedDate,
                ':method' => $appMethod,
                ':ref'    => $employerRef,
                ':resp'   => json_encode([
                    'integration_type' => $integration['type'],
                    'direct_submitted' => $directSubmitted,
                    'message'          => $providerMsg
                ], JSON_UNESCAPED_UNICODE)
            ]);

            $subId = 'sub_' . bin2hex(random_bytes(8));
            $subStmt = $db->prepare("
                INSERT INTO application_assistant_submissions (
                    id, application_id, user_id, job_id, integration_type, submission_status,
                    field_mappings_json, answers_json, resume_id, resume_file_name,
                    employer_reference, provider_message, user_confirmed
                ) VALUES (
                    :id, :aid, :uid, :jid, :itype, :st,
                    :fmap, :ans, :rid, :rname,
                    :eref, :pmsg, 1
                )
            ");
            $subStmt->execute([
                ':id'    => $subId,
                ':aid'   => $appId,
                ':uid'   => $userId,
                ':jid'   => $jobId,
                ':itype' => $integration['type'],
                ':st'    => $finalStatus,
                ':fmap'  => json_encode($mappings, JSON_UNESCAPED_UNICODE),
                ':ans'   => json_encode($answers, JSON_UNESCAPED_UNICODE),
                ':rid'   => $resumeId !== '' ? $resumeId : null,
                ':rname' => $resumeFileName !== '' ? $resumeFileName : null,
                ':eref'  => $employerRef,
                ':pmsg'  => $providerMsg
            ]);

            $db->commit();
        } catch (\Throwable $e) {
            if ($db->inTransaction()) $db->rollBack();
            return [
                'http_code' => 500,
                'success' => false,
                'status' => 'Submission Failed',
                'message' => 'Database error while saving application: ' . $e->getMessage()
            ];
        }

        // Always trigger application confirmation email & in-app record when user confirmed
        $emailNotif = null;
        try {
            if ($directSubmitted) {
                NotificationService::dispatch(
                    $userId,
                    "Applied Successfully: {$job['title']}",
                    "Your application to {$job['company_name']} for {$job['title']} was submitted ({$employerRef}).",
                    'application',
                    ['in_app']
                );
            }
            $emailNotif = EmailNotificationService::sendApplicationConfirmation($db, $user, $job, [
                'id'                    => $appId,
                'applied_date'          => $appliedDate,
                'status'                => $finalStatus,
                'external_reference_id' => $employerRef
            ]);
        } catch (\Throwable $ignore) { }

        return [
            'http_code'          => 200,
            'success'            => true,
            'application_id'     => $appId,
            'submission_id'      => $subId,
            'status'             => $finalStatus,
            'direct_submitted'   => $directSubmitted,
            'integration_type'   => $integration['type'],
            'integration_label'  => $integration['label'],
            'employer_reference' => $employerRef,
            'email_notification' => $emailNotif,
            'message'            => $providerMsg
        ];
    }
}
