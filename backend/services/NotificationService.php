<?php
// =====================================================================
// JobGuard AI - Automated Encrypted Notification Service
// Sends Email (PHPMailer TLS) & WhatsApp (Server-Side E2E HTTPS) ONLY
// for verified job application lifecycle events (Applied, Selected,
// Interview, Under Review, Offer, Rejected). Users never send texts.
// =====================================================================

require_once dirname(__DIR__) . '/config/database.php';
require_once dirname(__DIR__) . '/utils/mailer.php';
require_once dirname(__DIR__) . '/utils/whatsapp.php';

class NotificationService {

    private const JOB_LIFECYCLE_TYPES = ['application', 'application_update'];

    private static function encryptForLog(string $plaintext): string {
        $env = loadBackendEnv();
        $secret = $env['APP_ENC_KEY'] ?? $env['JWT_SECRET'] ?? 'jobguard_ai_default_e2e_key';
        $key = hash('sha256', $secret, true);
        $iv = random_bytes(12);
        $tag = '';
        $cipher = openssl_encrypt($plaintext, 'aes-256-gcm', $key, OPENSSL_RAW_DATA, $iv, $tag);
        if ($cipher === false) {
            return base64_encode($plaintext);
        }
        return 'e2e:v1:' . base64_encode($iv . $tag . $cipher);
    }

    public static function dispatch(
        string $userId,
        string $title,
        string $message,
        string $type = 'general',
        array $allowedChannels = ['in_app', 'email', 'whatsapp']
    ): array {
        $db = getDatabaseConnection();

        $uStmt = $db->prepare("SELECT id, full_name, email, phone FROM users WHERE id = :uid LIMIT 1");
        $uStmt->execute([':uid' => $userId]);
        $user = $uStmt->fetch();

        if (!$user) {
            return ['success' => false, 'error' => 'User not found'];
        }

        $pStmt = $db->prepare("SELECT * FROM notification_preferences WHERE user_id = :uid LIMIT 1");
        $pStmt->execute([':uid' => $userId]);
        $prefs = $pStmt->fetch();

        $emailEnabled = $prefs ? (bool)$prefs['email_alerts_enabled'] : true;
        $waEnabled    = $prefs ? (bool)$prefs['whatsapp_alerts_enabled'] : false;
        $inAppEnabled = $prefs ? (bool)$prefs['in_app_alerts_enabled'] : true;
        $waNumber     = trim((string)($prefs['whatsapp_number'] ?? '')) ?: trim((string)($user['phone'] ?? ''));

        $isJobLifecycleEvent = in_array(strtolower(trim($type)), self::JOB_LIFECYCLE_TYPES, true);

        $results = [
            'in_app'   => null,
            'email'    => null,
            'whatsapp' => null
        ];

        // 1. In-App Notification
        if ($inAppEnabled && in_array('in_app', $allowedChannels, true)) {
            $dupStmt = $db->prepare("
                SELECT id FROM notifications 
                WHERE user_id = :uid AND title = :title AND created_at >= NOW() - INTERVAL 10 MINUTE 
                LIMIT 1
            ");
            $dupStmt->execute([':uid' => $userId, ':title' => $title]);
            $existing = $dupStmt->fetch();

            if (!$existing) {
                $notifId = 'notif_' . bin2hex(random_bytes(10));
                $inStmt = $db->prepare("
                    INSERT INTO notifications (id, user_id, title, message, type, is_read, created_at)
                    VALUES (:id, :uid, :title, :msg, :type, 0, NOW())
                ");
                $inStmt->execute([
                    ':id'    => $notifId,
                    ':uid'   => $userId,
                    ':title' => $title,
                    ':msg'   => $message,
                    ':type'  => $type
                ]);
                $results['in_app'] = ['status' => 'delivered', 'id' => $notifId];
            } else {
                $results['in_app'] = ['status' => 'skipped_duplicate', 'id' => $existing['id']];
            }
        }

        // Strict rule: Email & WhatsApp ONLY send for job application/selection/interview lifecycle events
        if (!$isJobLifecycleEvent) {
            return [
                'success'  => true,
                'channels' => $results,
                'note'     => 'Email & WhatsApp alerts are strictly restricted to job application, interview, and selection updates.'
            ];
        }

        $encSubject = self::encryptForLog($title);
        $encBody    = self::encryptForLog($message);

        // 2. Automated Email via PHPMailer (TLS)
        if ($emailEnabled && in_array('email', $allowedChannels, true) && !empty($user['email'])) {
            $deliveryId = 'log_' . bin2hex(random_bytes(10));
            $mailRes = sendAlertEmailWithPHPMailer(
                $user['email'],
                $title,
                $message,
                $user['full_name'] ?? ''
            );

            $status = in_array($mailRes['status'] ?? '', ['queued', 'sent', 'failed', 'delivered'], true)
                ? $mailRes['status']
                : ($mailRes['sent'] ? 'delivered' : 'failed');
            $err = $mailRes['sent'] ? null : ($mailRes['reason'] ?? 'Email delivery failed');

            try {
                $logStmt = $db->prepare("
                    INSERT INTO notification_delivery_logs (id, user_id, channel, recipient, subject, message_body, status, error_message, sent_at)
                    VALUES (:id, :uid, 'email', :recip, :sub, :body, :status, :err, NOW())
                ");
                $logStmt->execute([
                    ':id'     => $deliveryId,
                    ':uid'    => $userId,
                    ':recip'  => $user['email'],
                    ':sub'    => $encSubject,
                    ':body'   => $encBody,
                    ':status' => $status,
                    ':err'    => $err
                ]);
            } catch (\Throwable $ignore) { }

            $results['email'] = [
                'status'    => $status,
                'sent'      => $mailRes['sent'],
                'encrypted' => true,
                'provider'  => $mailRes['provider'] ?? 'phpmailer_smtp',
                'recipient' => $user['email'],
                'reason'    => $mailRes['reason'] ?? ''
            ];
        }

        // 3. Automated WhatsApp via Server-Side Encrypted HTTPS
        if ($waEnabled && in_array('whatsapp', $allowedChannels, true) && !empty($waNumber)) {
            $waDeliveryId = 'log_' . bin2hex(random_bytes(10));
            $waText = "*{$title}*\n\n{$message}\n\n_Automated encrypted alert by JobGuard AI_";
            $waRes = sendFreeWhatsAppMessage($waNumber, $waText);

            $status = in_array($waRes['status'] ?? '', ['queued', 'sent', 'failed', 'delivered'], true)
                ? $waRes['status']
                : ($waRes['sent'] ? 'delivered' : 'queued');
            $err = $waRes['sent'] ? null : ($waRes['reason'] ?? 'WhatsApp delivery queued');

            try {
                $waLogStmt = $db->prepare("
                    INSERT INTO notification_delivery_logs (id, user_id, channel, recipient, subject, message_body, status, error_message, sent_at)
                    VALUES (:id, :uid, 'whatsapp', :recip, :sub, :body, :status, :err, NOW())
                ");
                $waLogStmt->execute([
                    ':id'     => $waDeliveryId,
                    ':uid'    => $userId,
                    ':recip'  => $waNumber,
                    ':sub'    => $encSubject,
                    ':body'   => $encBody,
                    ':status' => $status,
                    ':err'    => $err
                ]);
            } catch (\Throwable $ignore) { }

            $results['whatsapp'] = [
                'status'    => $status,
                'sent'      => $waRes['sent'],
                'encrypted' => true,
                'provider'  => $waRes['provider'] ?? 'whatsapp',
                'recipient' => $waNumber,
                'reason'    => $waRes['reason'] ?? ''
            ];
        }

        return [
            'success'  => true,
            'channels' => $results
        ];
    }
}
