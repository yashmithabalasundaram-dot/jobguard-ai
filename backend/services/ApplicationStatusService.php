<?php
// =====================================================================
// JobGuard AI - Application Status Lifecycle Service
// Records genuine status transitions, logs history, creates in-app
// notifications, and triggers EmailNotificationService.
// =====================================================================

require_once dirname(__DIR__) . '/services/EmailNotificationService.php';

class ApplicationStatusService {

    public const ALLOWED_STATUSES = [
        'Submitted',
        'Portal Visited',
        'Under Review',
        'Interview Scheduled',
        'Interview Selected',
        'Selected',
        'Offer Received',
        'Accepted',
        'Rejected',
        'Additional Information Required'
    ];

    public static function transition(
        PDO $db,
        array $user,
        string $appId,
        string $newStatus,
        string $interviewDate = '',
        string $statusNotes = '',
        ?callable $transportFn = null
    ): array {
        if (!in_array($newStatus, self::ALLOWED_STATUSES, true)) {
            return ['success' => false, 'http_code' => 422, 'message' => 'Invalid status value.'];
        }

        $chk = $db->prepare("
            SELECT a.*, j.title AS job_title, j.company_name, j.company_id, j.company_website, j.external_url, j.source_name, j.description
            FROM job_applications a
            JOIN jobs j ON a.job_id = j.id
            WHERE a.id = :aid AND a.user_id = :uid
            LIMIT 1
        ");
        $chk->execute([':aid' => $appId, ':uid' => $user['id']]);
        $existing = $chk->fetch(PDO::FETCH_ASSOC);

        if (!$existing) {
            return ['success' => false, 'http_code' => 404, 'message' => 'Application not found or access denied'];
        }

        $prevStatus = (string)$existing['status'];
        $upd = $db->prepare("
            UPDATE job_applications
            SET status = :st, interview_date = :idate, status_notes = :notes, updated_at = NOW()
            WHERE id = :aid AND user_id = :uid
        ");
        $upd->execute([
            ':st'    => $newStatus,
            ':idate' => $interviewDate !== '' ? $interviewDate : null,
            ':notes' => $statusNotes !== '' ? $statusNotes : null,
            ':aid'   => $appId,
            ':uid'   => $user['id']
        ]);

        // Log in-app notification on genuine status change
        $emailResult = null;
        if (strcasecmp($prevStatus, $newStatus) !== 0) {
            try {
                $db->prepare("
                    INSERT INTO notifications (id, user_id, title, message, type, is_read, created_at)
                    VALUES (:id, :uid, :title, :msg, 'application_update', 0, NOW())
                ")->execute([
                    ':id'    => 'notif_' . bin2hex(random_bytes(8)),
                    ':uid'   => $user['id'],
                    ':title' => "Application Update: {$newStatus}",
                    ':msg'   => "{$existing['job_title']} at {$existing['company_name']} changed from {$prevStatus} to {$newStatus}."
                ]);
            } catch (\Throwable $ignore) { }

            $nextSteps = $statusNotes !== '' ? $statusNotes : ($interviewDate !== '' ? "Scheduled date: {$interviewDate}" : '');
            $jobPayload = [
                'id'              => $existing['job_id'],
                'title'           => $existing['job_title'],
                'company_id'      => $existing['company_id'],
                'company_name'    => $existing['company_name'],
                'company_website' => $existing['company_website'],
                'external_url'    => $existing['external_url'],
                'source_name'     => $existing['source_name'],
                'description'     => $existing['description']
            ];
            $emailResult = EmailNotificationService::sendStatusChangeAlert(
                $db,
                $user,
                $jobPayload,
                $existing,
                $prevStatus,
                $newStatus,
                $nextSteps,
                $transportFn
            );
        }

        return [
            'success'         => true,
            'http_code'       => 200,
            'previous_status' => $prevStatus,
            'new_status'      => $newStatus,
            'email_result'    => $emailResult
        ];
    }
}
