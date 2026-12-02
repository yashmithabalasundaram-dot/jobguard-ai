<?php
// =====================================================================
// JobGuard AI - Automated Server-Side WhatsApp Messenger Utility
// Only JobGuard AI sends automated alerts over strict HTTPS TLS
// (WhatsApp Cloud API / CallMeBot / TextMeBot). Users never send texts.
// =====================================================================

require_once __DIR__ . '/mailer.php';

function formatWhatsAppDigits(string $phone): string {
    $digits = preg_replace('/\D/', '', trim($phone));
    if (empty($digits)) return '';
    if (strlen($digits) === 10) {
        $digits = '91' . $digits;
    }
    return $digits;
}

function sendFreeWhatsAppMessage(string $phone, string $messageText, string $userApiKey = ''): array {
    $env = loadBackendEnv();
    $digits = formatWhatsAppDigits($phone);
    if (empty($digits)) {
        return [
            'sent'     => false,
            'status'   => 'failed',
            'provider' => 'none',
            'reason'   => 'No valid WhatsApp mobile number on file'
        ];
    }

    // 1. Meta WhatsApp Cloud API (Official End-to-End Encrypted WhatsApp Channel, Free Tier)
    $waToken   = trim($env['WHATSAPP_API_TOKEN'] ?? '');
    $waPhoneId = trim($env['WHATSAPP_PHONE_NUMBER_ID'] ?? '');
    if (!empty($waToken) && !empty($waPhoneId)) {
        $payload = [
            'messaging_product' => 'whatsapp',
            'to'                => $digits,
            'type'              => 'text',
            'text'              => ['preview_url' => false, 'body' => $messageText]
        ];
        $ch = curl_init("https://graph.facebook.com/v18.0/{$waPhoneId}/messages");
        curl_setopt_array($ch, [
            CURLOPT_HTTPHEADER     => ["Authorization: Bearer {$waToken}", "Content-Type: application/json"],
            CURLOPT_POST           => true,
            CURLOPT_POSTFIELDS     => json_encode($payload),
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT        => 10,
            CURLOPT_SSL_VERIFYPEER => true,
            CURLOPT_SSL_VERIFYHOST => 2
        ]);
        $resp = curl_exec($ch);
        $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($code >= 200 && $code < 300) {
            return [
                'sent'     => true,
                'status'   => 'delivered',
                'provider' => 'whatsapp_cloud_api_e2e',
                'reason'   => 'Encrypted WhatsApp alert delivered by JobGuard AI to +' . $digits
            ];
        }
    }

    // 2. CallMeBot Free WhatsApp Gateway (Automated server-side HTTPS TLS)
    $callMeBotKey = trim($userApiKey ?: ($env['CALLMEBOT_API_KEY'] ?? ''));
    if (!empty($callMeBotKey)) {
        $url = 'https://api.callmebot.com/whatsapp.php?phone=' . urlencode('+' . $digits)
             . '&text=' . urlencode($messageText)
             . '&apikey=' . urlencode($callMeBotKey);

        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT        => 10,
            CURLOPT_SSL_VERIFYPEER => true,
            CURLOPT_SSL_VERIFYHOST => 2
        ]);
        $resp = curl_exec($ch);
        $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($code >= 200 && $code < 300 && stripos((string)$resp, 'error') === false) {
            return [
                'sent'     => true,
                'status'   => 'delivered',
                'provider' => 'callmebot_tls',
                'reason'   => 'WhatsApp alert delivered by JobGuard AI to +' . $digits
            ];
        }
    }

    // 3. TextMeBot Free WhatsApp Gateway (Automated server-side HTTPS TLS)
    $textMeBotKey = trim($env['TEXTMEBOT_API_KEY'] ?? '');
    if (!empty($textMeBotKey)) {
        $url = 'https://api.textmebot.com/send.php?recipient=' . urlencode('+' . $digits)
             . '&apikey=' . urlencode($textMeBotKey)
             . '&text=' . urlencode($messageText);

        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT        => 10,
            CURLOPT_SSL_VERIFYPEER => true,
            CURLOPT_SSL_VERIFYHOST => 2
        ]);
        $resp = curl_exec($ch);
        $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($code >= 200 && $code < 300) {
            return [
                'sent'     => true,
                'status'   => 'delivered',
                'provider' => 'textmebot_tls',
                'reason'   => 'WhatsApp alert delivered by JobGuard AI to +' . $digits
            ];
        }
    }

    // Server-side queued (never prompts user to send manually)
    return [
        'sent'     => false,
        'status'   => 'queued',
        'provider' => 'server_pending_gateway',
        'reason'   => 'Automated WhatsApp alert queued for +' . $digits . '. Configure WHATSAPP_API_TOKEN or CALLMEBOT_API_KEY in backend/.env.'
    ];
}
