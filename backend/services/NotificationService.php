<?php
// =====================================================================
// JobGuard AI - Multi-Channel Notification Service (Email, WhatsApp, In-App)
// Handles preferences check, channel dispatch, logging, duplicate prevention,
// and delivery tracking.
// =====================================================================

require_once dirname(__DIR__) . '/config/database.php';

class NotificationService {

    public static function dispatch(string $userId, string $title, string $message, string $type = 'general', array $allowedChannels = ['in_app', 'email', 'whatsapp']): array {
        $db = getDatabaseConnection();
        $env = loadEnv();

        // 1. Fetch user details
        $uStmt = $db->prepare("SELECT id, full_name, email, phone FROM users WHERE id = :uid LIMIT 1");
        $uStmt->execute([':uid' => $userId]);
        $user = $uStmt->fetch();

        if (!$user) {
            return ['success' => false, 'error' => 'User not found'];
        }

        // 2. Fetch notification preferences
        $pStmt = $db->prepare("SELECT * FROM notification_preferences WHERE user_id = :uid LIMIT 1");
        $pStmt->execute([':uid' => $userId]);
        $prefs = $pStmt->fetch();

        $emailEnabled = $prefs ? (bool)$prefs['email_alerts_enabled'] : false;
        $waEnabled = $prefs ? (bool)$prefs['whatsapp_alerts_enabled'] : false;
        $inAppEnabled = $prefs ? (bool)$prefs['in_app_alerts_enabled'] : true;
        $waNumber = $prefs['whatsapp_number'] ?? $user['phone'] ?? '';

        $results = [
            'in_app' => null,
            'email' => null,
            'whatsapp' => null
        ];

        // 3. Dispatch In-App Notification (with duplicate prevention in last 10 minutes)
        if ($inAppEnabled && in_array('in_app', $allowedChannels)) {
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
                    ':id' => $notifId,
                    ':uid' => $userId,
                    ':title' => $title,
                    ':msg' => $message,
                    ':type' => $type
                ]);
                $results['in_app'] = ['status' => 'delivered', 'id' => $notifId];
            } else {
                $results['in_app'] = ['status' => 'skipped_duplicate', 'id' => $existing['id']];
            }
        }

        // 4. Dispatch Email
        if ($emailEnabled && in_array('email', $allowedChannels) && !empty($user['email'])) {
            $smtpUser = $env['SMTP_USER'] ?? '';
            $smtpPass = $env['SMTP_PASS'] ?? '';
            $smtpHost = $env['SMTP_HOST'] ?? '';
            $smtpFrom = $env['SMTP_FROM'] ?? '';

            $deliveryId = 'log_' . bin2hex(random_bytes(10));
            $isConfigured = !empty($smtpUser) && !empty($smtpPass) && !empty($smtpHost);

            if ($isConfigured) {
                $headers = "From: " . ($smtpFrom ?: $smtpUser) . "\r\n" .
                           "Reply-To: " . ($smtpFrom ?: $smtpUser) . "\r\n" .
                           "X-Mailer: PHP/" . phpversion() . "\r\n" .
                           "Content-Type: text/plain; charset=utf-8";
                $sent = @mail($user['email'], $title, $message, $headers);
                $status = $sent ? 'delivered' : 'failed';
                $err = $sent ? null : 'Mail transport error';
            } else {
                $status = 'missing_configuration';
                $err = 'Email provider credentials not configured in backend .env (SMTP_USER, SMTP_PASS, SMTP_HOST)';
            }

            $logStmt = $db->prepare("
                INSERT INTO notification_delivery_logs (id, user_id, channel, recipient, subject, message_body, status, error_message, sent_at)
                VALUES (:id, :uid, 'email', :recip, :sub, :body, :status, :err, NOW())
            ");
            $logStmt->execute([
                ':id' => $deliveryId,
                ':uid' => $userId,
                ':recip' => $user['email'],
                ':sub' => $title,
                ':body' => $message,
                ':status' => $status,
                ':err' => $err
            ]);

            $results['email'] = [
                'status' => $status,
                'recipient' => $user['email'],
                'configured' => $isConfigured,
                'error' => $err
            ];
        }

        // 5. Dispatch WhatsApp Notification
        if ($waEnabled && in_array('whatsapp', $allowedChannels) && !empty($waNumber)) {
            $waToken = $env['WHATSAPP_API_TOKEN'] ?? '';
            $waPhoneId = $env['WHATSAPP_PHONE_NUMBER_ID'] ?? '';
            $waDeliveryId = 'log_' . bin2hex(random_bytes(10));
            $isWaConfigured = !empty($waToken) && !empty($waPhoneId);

            if ($isWaConfigured) {
                $payload = [
                    'messaging_product' => 'whatsapp',
                    'to' => preg_replace('/[^0-9]/', '', $waNumber),
                    'type' => 'text',
                    'text' => [
                        'preview_url' => false,
                        'body' => "*" . $title . "*\n\n" . $message . "\n\n_JobGuard AI Notification_"
                    ]
                ];

                $ch = curl_init("https://graph.facebook.com/v18.0/{$waPhoneId}/messages");
                curl_setopt($ch, CURLOPT_HTTPHEADER, [
                    "Authorization: Bearer {$waToken}",
                    "Content-Type: application/json"
                ]);
                curl_setopt($ch, CURLOPT_POST, true);
                curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($payload));
                curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
                curl_setopt($ch, CURLOPT_TIMEOUT, 10);
                $resp = curl_exec($ch);
                $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
                curl_close($ch);

                $sent = ($httpCode >= 200 && $httpCode < 300);
                $status = $sent ? 'delivered' : 'failed';
                $err = $sent ? null : "WhatsApp API error (HTTP {$httpCode}): " . substr($resp, 0, 200);
            } else {
                $status = 'missing_configuration';
                $err = 'WhatsApp Business Platform credentials not configured in backend .env (WHATSAPP_API_TOKEN, WHATSAPP_PHONE_NUMBER_ID)';
            }

            $waLogStmt = $db->prepare("
                INSERT INTO notification_delivery_logs (id, user_id, channel, recipient, subject, message_body, status, error_message, sent_at)
                VALUES (:id, :uid, 'whatsapp', :recip, :sub, :body, :status, :err, NOW())
            ");
            $waLogStmt->execute([
                ':id' => $waDeliveryId,
                ':uid' => $userId,
                ':recip' => $waNumber,
                ':sub' => $title,
                ':body' => $message,
                ':status' => $status,
                ':err' => $err
            ]);

            $results['whatsapp'] = [
                'status' => $status,
                'recipient' => $waNumber,
                'configured' => $isWaConfigured,
                'error' => $err
            ];
        }

        return [
            'success' => true,
            'channels' => $results
        ];
    }
}
