<?php
// =====================================================================
// JobGuard AI - Automated Email Notification Service
// Sends branded HTML confirmation & status emails via PHPMailer,
// prevents duplicate events, logs history, and retries SMTP safely.
// =====================================================================

require_once dirname(__DIR__) . '/utils/mailer.php';
require_once dirname(__DIR__) . '/services/CompanyInformationService.php';
require_once dirname(__DIR__) . '/services/ApplicationEmailTemplate.php';

class EmailNotificationService {

    public static function ensureHistoryTable(PDO $db): void {
        $db->exec("
            CREATE TABLE IF NOT EXISTS email_notification_history (
                id VARCHAR(64) PRIMARY KEY,
                user_id VARCHAR(64) NOT NULL,
                application_id VARCHAR(64) NULL,
                email_recipient VARCHAR(180) NOT NULL,
                email_subject VARCHAR(255) NOT NULL,
                notification_type VARCHAR(64) NOT NULL,
                event_key VARCHAR(120) NOT NULL,
                sending_status VARCHAR(40) NOT NULL DEFAULT 'Pending',
                retry_count INT NOT NULL DEFAULT 0,
                smtp_response TEXT NULL,
                sent_at DATETIME NULL,
                failure_reason TEXT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE KEY uniq_user_event (user_id, event_key),
                INDEX idx_hist_user (user_id),
                INDEX idx_hist_app (application_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        ");
        try {
            $cols = $db->query("SHOW COLUMNS FROM email_notification_history")->fetchAll(PDO::FETCH_COLUMN);
            if (!in_array('smtp_response', $cols, true)) {
                $db->exec("ALTER TABLE email_notification_history ADD COLUMN smtp_response TEXT NULL");
            }
        } catch (\Throwable $ignore) { }
    }

    private static function isEmailEnabled(PDO $db, string $userId): bool {
        $st = $db->prepare("SELECT email_alerts_enabled FROM notification_preferences WHERE user_id = :uid LIMIT 1");
        $st->execute([':uid' => $userId]);
        $val = $st->fetchColumn();
        return $val === false ? true : (bool)$val;
    }

    private static function dispatchAndLog(
        PDO $db,
        string $userId,
        ?string $appId,
        string $toEmail,
        string $userName,
        string $subject,
        string $html,
        string $text,
        string $type,
        string $eventKey,
        ?callable $transportFn = null
    ): array {
        self::ensureHistoryTable($db);

        if (!self::isEmailEnabled($db, $userId)) {
            return ['sent' => false, 'status' => 'skipped_preference', 'reason' => 'Email notifications disabled by user preference'];
        }
        if (!filter_var($toEmail, FILTER_VALIDATE_EMAIL)) {
            return ['sent' => false, 'status' => 'failed', 'reason' => 'Invalid recipient email address'];
        }

        // Duplicate event check
        $dup = $db->prepare("SELECT id, sending_status FROM email_notification_history WHERE user_id = :uid AND event_key = :ek LIMIT 1");
        $dup->execute([':uid' => $userId, ':ek' => $eventKey]);
        $existing = $dup->fetch(PDO::FETCH_ASSOC);
        if ($existing && in_array($existing['sending_status'], ['Sent to SMTP server', 'Delivery confirmed', 'sent'], true)) {
            return ['sent' => false, 'status' => 'skipped_duplicate', 'id' => $existing['id'], 'reason' => 'Duplicate event ignored'];
        }

        $histId = $existing['id'] ?? ('enh_' . bin2hex(random_bytes(8)));
        // Record Pending -> Processing immediately
        $db->prepare("
            INSERT INTO email_notification_history (
                id, user_id, application_id, email_recipient, email_subject, notification_type,
                event_key, sending_status, retry_count
            ) VALUES (
                :id, :uid, :aid, :recip, :subj, :ntype,
                :ek, 'Processing', 0
            )
            ON DUPLICATE KEY UPDATE sending_status = 'Processing'
        ")->execute([
            ':id'    => $histId,
            ':uid'   => $userId,
            ':aid'   => $appId,
            ':recip' => $toEmail,
            ':subj'  => $subject,
            ':ntype' => $type,
            ':ek'    => $eventKey
        ]);

        $sendFn = $transportFn ?? 'sendTemplatedEmailWithPHPMailer';
        $attempts = 0;
        $res = ['sent' => false, 'status' => 'Failed', 'reason' => 'Not attempted'];
        while ($attempts < 2) {
            $attempts++;
            $res = $sendFn($toEmail, $subject, $html, $text, $userName);
            if (!empty($res['sent'])) break;
        }

        // Honest SMTP status: only 'Sent to SMTP server' when PHPMailer confirms acceptance (never fake 'Delivered')
        $status = !empty($res['sent']) ? 'Sent to SMTP server' : 'Failed';
        $smtpResp = (string)($res['reason'] ?? '');
        $reason = !empty($res['sent']) ? null : ($smtpResp ?: 'SMTP delivery failed');

        $ins = $db->prepare("
            UPDATE email_notification_history
            SET sending_status = :st,
                retry_count = retry_count + :rc,
                smtp_response = :sresp,
                sent_at = :sat,
                failure_reason = :fail
            WHERE id = :id
        ");
        $ins->execute([
            ':st'    => $status,
            ':rc'    => $attempts - 1,
            ':sresp' => $smtpResp,
            ':sat'   => !empty($res['sent']) ? date('Y-m-d H:i:s') : null,
            ':fail'  => $reason,
            ':id'    => $histId
        ]);

        return [
            'id'            => $histId,
            'sent'          => !empty($res['sent']),
            'status'        => $status,
            'retries'       => $attempts - 1,
            'smtp_response' => $smtpResp,
            'reason'        => $reason ?: $smtpResp
        ];
    }

    public static function sendApplicationConfirmation(
        PDO $db,
        array $user,
        array $job,
        array $appRecord,
        ?callable $transportFn = null
    ): array {
        $company = CompanyInformationService::getForJob($db, $job);
        $rendered = ApplicationEmailTemplate::renderConfirmationEmail([
            'user_name'          => $user['full_name'] ?? 'Job Seeker',
            'company_name'       => $company['name'],
            'job_title'          => $job['title'] ?? 'Position',
            'job_description'    => $job['description'] ?? '',
            'application_date'   => $appRecord['applied_date'] ?? date('d M Y'),
            'reference_id'       => $appRecord['external_reference_id'] ?? '',
            'status'             => $appRecord['status'] ?? 'Submitted',
            'company_website'    => $company['official_website'] ?? '',
            'original_job_url'   => $job['external_url'] ?? '',
            'source_name'        => $job['source_name'] ?? 'Official Listing',
            'company_background' => $company['background'],
            'company_industry'   => $company['industry'],
            'company_founded'    => $company['founded_year'],
            'company_hq'         => $company['headquarters'],
            'company_services'   => $company['main_services'],
        ]);

        $appId = $appRecord['id'] ?? ($job['id'] ?? 'app');
        $eventKey = "confirm_{$appId}_" . strtolower((string)($appRecord['status'] ?? 'submitted'));

        return self::dispatchAndLog(
            $db,
            $user['id'],
            $appRecord['id'] ?? null,
            (string)($user['email'] ?? ''),
            (string)($user['full_name'] ?? ''),
            $rendered['subject'],
            $rendered['html'],
            $rendered['text'],
            'application_confirmation',
            $eventKey,
            $transportFn
        );
    }

    public static function sendStatusChangeAlert(
        PDO $db,
        array $user,
        array $job,
        array $appRecord,
        string $previousStatus,
        string $newStatus,
        string $nextSteps = '',
        ?callable $transportFn = null
    ): array {
        if (strcasecmp(trim($previousStatus), trim($newStatus)) === 0) {
            return ['sent' => false, 'status' => 'skipped_unchanged', 'reason' => 'Status did not change'];
        }

        $rendered = ApplicationEmailTemplate::renderStatusUpdateEmail([
            'user_name'       => $user['full_name'] ?? 'Job Seeker',
            'company_name'    => $job['company_name'] ?? 'Employer',
            'job_title'       => $job['title'] ?? 'Position',
            'previous_status' => $previousStatus,
            'new_status'      => $newStatus,
            'update_date'     => date('d M Y, H:i'),
            'next_steps'      => $nextSteps,
        ]);

        $appId = $appRecord['id'] ?? 'app';
        $eventKey = "status_{$appId}_" . preg_replace('/[^a-z0-9_]/', '_', strtolower($newStatus));

        return self::dispatchAndLog(
            $db,
            $user['id'],
            $appRecord['id'] ?? null,
            (string)($user['email'] ?? ''),
            (string)($user['full_name'] ?? ''),
            $rendered['subject'],
            $rendered['html'],
            $rendered['text'],
            'status_update',
            $eventKey,
            $transportFn
        );
    }
}
