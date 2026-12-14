<?php
// =====================================================================
// JobGuard AI - Lightweight SMTP Email Utility (Zero Dependencies)
// Supports Gmail / SMTP STARTTLS when configured in backend/.env
// =====================================================================

function loadBackendEnv(): array {
    $envPath = dirname(__DIR__) . '/.env';
    $vars = [];
    if (file_exists($envPath)) {
        $lines = file($envPath, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES);
        foreach ($lines as $line) {
            $trimmed = trim($line);
            if ($trimmed === '' || str_starts_with($trimmed, '#') || !str_contains($trimmed, '=')) {
                continue;
            }
            [$k, $v] = explode('=', $trimmed, 2);
            $vars[trim($k)] = trim($v, " \t\n\r\0\x0B\"'");
        }
    }
    return $vars;
}

function sendOtpEmail(string $toEmail, string $otpCode, string $fullName = ''): array {
    $env = loadBackendEnv();
    $host = $env['SMTP_HOST'] ?? '';
    $port = intval($env['SMTP_PORT'] ?? 587);
    $user = $env['SMTP_USER'] ?? '';
    $pass = $env['SMTP_PASS'] ?? '';
    $from = $env['SMTP_FROM'] ?? $user;

    if (empty($host) || empty($user) || empty($pass)) {
        return [
            'sent'   => false,
            'reason' => 'SMTP not configured in backend/.env (showing OTP in-app for local verification)'
        ];
    }

    $greeting = $fullName ? "Hi {$fullName}," : "Hi,";
    $subject = "JobGuard AI - Your Verification Code: {$otpCode}";
    $body = "{$greeting}\r\n\r\n"
          . "Your 4-digit JobGuard AI verification code is: {$otpCode}\r\n\r\n"
          . "This code is valid for 24 hours. If you did not request this code, you can ignore this email.\r\n\r\n"
          . "— JobGuard AI Security Team";

    try {
        $fp = @stream_socket_client("tcp://{$host}:{$port}", $errno, $errstr, 8);
        if (!$fp) {
            return ['sent' => false, 'reason' => "SMTP connect failed: {$errstr}"];
        }
        stream_set_timeout($fp, 8);

        $read = function() use ($fp) {
            $resp = '';
            while ($line = fgets($fp, 515)) {
                $resp .= $line;
                if (isset($line[3]) && $line[3] === ' ') break;
            }
            return $resp;
        };
        $cmd = function(string $c) use ($fp, $read) {
            fwrite($fp, $c . "\r\n");
            return $read();
        };

        $read(); // banner
        $cmd("EHLO jobguardai.local");
        if ($port === 587) {
            $tlsResp = $cmd("STARTTLS");
            if (str_starts_with($tlsResp, '220')) {
                @stream_socket_enable_crypto($fp, true, STREAM_CRYPTO_METHOD_TLS_CLIENT);
                $cmd("EHLO jobguardai.local");
            }
        }
        $cmd("AUTH LOGIN");
        $cmd(base64_encode($user));
        $authResp = $cmd(base64_encode($pass));
        if (!str_starts_with($authResp, '235')) {
            fclose($fp);
            return ['sent' => false, 'reason' => 'SMTP authentication failed'];
        }

        $cmd("MAIL FROM:<{$from}>");
        $cmd("RCPT TO:<{$toEmail}>");
        $cmd("DATA");

        $headers = "From: JobGuard AI <{$from}>\r\n"
                 . "To: <{$toEmail}>\r\n"
                 . "Subject: {$subject}\r\n"
                 . "MIME-Version: 1.0\r\n"
                 . "Content-Type: text/plain; charset=UTF-8\r\n\r\n";

        fwrite($fp, $headers . $body . "\r\n.\r\n");
        $dataResp = $read();
        $cmd("QUIT");
        fclose($fp);

        if (str_starts_with($dataResp, '250')) {
            return ['sent' => true, 'reason' => 'Delivered via SMTP'];
        }
        return ['sent' => false, 'reason' => "SMTP send rejected: {$dataResp}"];
    } catch (Throwable $e) {
        return ['sent' => false, 'reason' => $e->getMessage()];
    }
}

function normalizePhone(string $phone): string {
    $cleaned = preg_replace('/[^\d+]/', '', trim($phone));
    return $cleaned ?: '';
}

function sendOtpSms(string $phone, string $otpCode, string $fullName = ''): array {
    $env = loadBackendEnv();
    $normalized = normalizePhone($phone);
    if (empty($normalized)) {
        return ['sent' => false, 'reason' => 'No mobile number provided'];
    }

    // 1. Optional Twilio SMS Gateway
    $twilioSid   = $env['TWILIO_ACCOUNT_SID'] ?? '';
    $twilioToken = $env['TWILIO_AUTH_TOKEN'] ?? '';
    $twilioFrom  = $env['TWILIO_FROM_NUMBER'] ?? '';

    if (!empty($twilioSid) && !empty($twilioToken) && !empty($twilioFrom)) {
        $toNumber = str_starts_with($normalized, '+') ? $normalized : ('+91' . $normalized);
        $msg = "JobGuard AI: Your 4-digit OTP code is {$otpCode}. Do not share this code.";
        $ch = curl_init("https://api.twilio.com/2010-04-01/Accounts/{$twilioSid}/Messages.json");
        curl_setopt_array($ch, [
            CURLOPT_POST           => true,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT        => 8,
            CURLOPT_USERPWD        => "{$twilioSid}:{$twilioToken}",
            CURLOPT_POSTFIELDS     => http_build_query([
                'From' => $twilioFrom,
                'To'   => $toNumber,
                'Body' => $msg
            ])
        ]);
        $resp = curl_exec($ch);
        $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);
        if ($code >= 200 && $code < 300) {
            return ['sent' => true, 'channel' => 'twilio_sms', 'reason' => 'OTP sent via SMS to ' . $toNumber];
        }
    }

    // 2. Optional Fast2SMS Gateway (India)
    $fast2smsKey = $env['FAST2SMS_API_KEY'] ?? '';
    if (!empty($fast2smsKey)) {
        $digitsOnly = preg_replace('/\D/', '', $normalized);
        if (strlen($digitsOnly) > 10) {
            $digitsOnly = substr($digitsOnly, -10);
        }
        $ch = curl_init('https://www.fast2sms.com/dev/bulkV2');
        curl_setopt_array($ch, [
            CURLOPT_POST           => true,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT        => 8,
            CURLOPT_HTTPHEADER     => ["authorization: {$fast2smsKey}", "content-type: application/json"],
            CURLOPT_POSTFIELDS     => json_encode([
                'route'            => 'otp',
                'variables_values' => $otpCode,
                'numbers'          => $digitsOnly
            ])
        ]);
        $resp = curl_exec($ch);
        $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);
        if ($code >= 200 && $code < 300) {
            return ['sent' => true, 'channel' => 'fast2sms', 'reason' => 'OTP sent via SMS to ' . $digitsOnly];
        }
    }

    return [
        'sent'    => false,
        'channel' => 'local_autofill',
        'reason'  => 'SMS gateway not configured in backend/.env — OTP auto-delivered securely inside app.'
    ];
}

function sendApplicationToCompanyEmail(
    string $companyEmail,
    string $companyName,
    string $jobTitle,
    array $applicant,
    string $resumeText,
    string $coverNote
): array {
    $env = loadBackendEnv();
    $host = $env['SMTP_HOST'] ?? '';
    $port = intval($env['SMTP_PORT'] ?? 587);
    $user = $env['SMTP_USER'] ?? '';
    $pass = $env['SMTP_PASS'] ?? '';
    $from = $env['SMTP_FROM'] ?? $user;

    if (empty($companyEmail) || !filter_var($companyEmail, FILTER_VALIDATE_EMAIL)) {
        return ['sent' => false, 'reason' => 'Company did not publish a direct HR email'];
    }
    if (empty($host) || empty($user) || empty($pass)) {
        return ['sent' => false, 'reason' => 'Direct email ready via device mail client (SMTP not configured on local server)'];
    }

    $name = $applicant['full_name'] ?? 'Candidate';
    $email = $applicant['email'] ?? '';
    $phone = $applicant['phone'] ?? '';
    $subject = "Job Application: {$jobTitle} - {$name}";
    $body = "Dear {$companyName} Hiring Team,\r\n\r\n"
          . "Please find below an application submitted via JobGuard AI for the role of {$jobTitle}.\r\n\r\n"
          . "Candidate Name: {$name}\r\n"
          . "Email: {$email}\r\n"
          . "Phone: {$phone}\r\n\r\n"
          . ($coverNote ? "Cover Note:\r\n{$coverNote}\r\n\r\n" : "")
          . "Resume Summary:\r\n" . substr($resumeText, 0, 2500) . "\r\n\r\n"
          . "Sent via JobGuard AI Verified Career Platform.";

    try {
        $fp = @stream_socket_client("tcp://{$host}:{$port}", $errno, $errstr, 8);
        if (!$fp) return ['sent' => false, 'reason' => "SMTP connect failed: {$errstr}"];
        stream_set_timeout($fp, 8);
        $read = function() use ($fp) {
            $resp = '';
            while ($line = fgets($fp, 515)) {
                $resp .= $line;
                if (isset($line[3]) && $line[3] === ' ') break;
            }
            return $resp;
        };
        $cmd = function(string $c) use ($fp, $read) { fwrite($fp, $c . "\r\n"); return $read(); };
        $read();
        $cmd("EHLO jobguardai.local");
        if ($port === 587) {
            $tlsResp = $cmd("STARTTLS");
            if (str_starts_with($tlsResp, '220')) {
                @stream_socket_enable_crypto($fp, true, STREAM_CRYPTO_METHOD_TLS_CLIENT);
                $cmd("EHLO jobguardai.local");
            }
        }
        $cmd("AUTH LOGIN");
        $cmd(base64_encode($user));
        $authResp = $cmd(base64_encode($pass));
        if (!str_starts_with($authResp, '235')) { fclose($fp); return ['sent' => false, 'reason' => 'SMTP auth failed']; }
        $cmd("MAIL FROM:<{$from}>");
        $cmd("RCPT TO:<{$companyEmail}>");
        $cmd("DATA");
        $headers = "From: {$name} via JobGuard AI <{$from}>\r\n"
                 . "Reply-To: {$email}\r\n"
                 . "To: <{$companyEmail}>\r\n"
                 . "Subject: {$subject}\r\n"
                 . "MIME-Version: 1.0\r\n"
                 . "Content-Type: text/plain; charset=UTF-8\r\n\r\n";
        fwrite($fp, $headers . $body . "\r\n.\r\n");
        $dataResp = $read();
        $cmd("QUIT");
        fclose($fp);
        return str_starts_with($dataResp, '250')
            ? ['sent' => true, 'reason' => "Delivered directly to {$companyEmail}"]
            : ['sent' => false, 'reason' => "SMTP rejected delivery"];
    } catch (Throwable $e) {
        return ['sent' => false, 'reason' => $e->getMessage()];
    }
}

/**
 * Send branded HTML + plain-text alert email using official PHPMailer.
 */
function sendAlertEmailWithPHPMailer(string $toEmail, string $subject, string $plainBody, string $recipientName = ''): array {
    $toEmail = trim($toEmail);
    if (!filter_var($toEmail, FILTER_VALIDATE_EMAIL)) {
        return ['sent' => false, 'status' => 'failed', 'reason' => 'Invalid recipient email address'];
    }

    $env  = loadBackendEnv();
    $host = trim(($env['SMTP_HOST'] ?? '') ?: (getenv('SMTP_HOST') ?: ''));
    $port = intval(($env['SMTP_PORT'] ?? '') ?: (getenv('SMTP_PORT') ?: 587));
    $user = trim(($env['SMTP_USER'] ?? '') ?: (getenv('SMTP_USER') ?: ''));
    $pass = trim(($env['SMTP_PASS'] ?? '') ?: (getenv('SMTP_PASS') ?: ''));
    $from = trim(($env['SMTP_FROM'] ?? '') ?: (getenv('SMTP_FROM') ?: $user));

    $phpmailerDir = dirname(__DIR__) . '/vendor/phpmailer/src';
    if (file_exists($phpmailerDir . '/PHPMailer.php')) {
        require_once $phpmailerDir . '/Exception.php';
        require_once $phpmailerDir . '/PHPMailer.php';
        require_once $phpmailerDir . '/SMTP.php';
    }

    $safeName    = htmlspecialchars($recipientName ?: 'Job Seeker', ENT_QUOTES, 'UTF-8');
    $safeSubject = htmlspecialchars($subject, ENT_QUOTES, 'UTF-8');
    $safeMsgHtml = nl2br(htmlspecialchars($plainBody, ENT_QUOTES, 'UTF-8'));

    $htmlBody = <<<HTML
<!DOCTYPE html>
<html>
<body style="margin:0;padding:0;background:#f4f6ff;font-family:Arial,Helvetica,sans-serif;color:#0f172a;">
  <table width="100%" cellpadding="0" cellspacing="0" style="padding:24px 12px;">
    <tr>
      <td align="center">
        <table width="100%" style="max-width:560px;background:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #e2e8f0;">
          <tr>
            <td style="background:linear-gradient(135deg,#0f172a,#312e81);padding:20px 24px;color:#ffffff;">
              <div style="font-size:18px;font-weight:700;">JobGuard AI Alerts</div>
              <div style="font-size:12px;opacity:0.85;margin-top:4px;">Verified Career & Application Updates</div>
            </td>
          </tr>
          <tr>
            <td style="padding:24px;">
              <p style="margin:0 0 12px;font-size:15px;">Hi <strong>{$safeName}</strong>,</p>
              <div style="background:#eef2ff;border-left:4px solid #4f46e5;padding:14px 16px;border-radius:8px;margin-bottom:16px;">
                <div style="font-size:15px;font-weight:700;color:#1e1b4b;margin-bottom:6px;">{$safeSubject}</div>
                <div style="font-size:14px;line-height:1.5;color:#334155;">{$safeMsgHtml}</div>
              </div>
              <p style="margin:0;font-size:12px;color:#64748b;">Automated encrypted alert sent by JobGuard AI to {$toEmail}. Do not reply.</p>
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>
HTML;

    if (!empty($host) && !empty($user) && !empty($pass) && class_exists('PHPMailer\\PHPMailer\\PHPMailer')) {
        try {
            $mail = new \PHPMailer\PHPMailer\PHPMailer(true);
            $mail->isSMTP();
            $mail->Host       = $host;
            $mail->SMTPAuth   = true;
            $mail->Username   = $user;
            $mail->Password   = $pass;
            $mail->SMTPSecure = ($port === 465)
                ? \PHPMailer\PHPMailer\PHPMailer::ENCRYPTION_SMTPS
                : \PHPMailer\PHPMailer\PHPMailer::ENCRYPTION_STARTTLS;
            $mail->SMTPOptions = [
                'ssl' => [
                    'verify_peer'       => true,
                    'verify_peer_name'  => true,
                    'allow_self_signed' => false
                ]
            ];
            $mail->Port       = $port;
            $mail->Timeout    = 10;

            $mail->setFrom($from ?: $user, 'JobGuard AI Alerts');
            $mail->addAddress($toEmail, $recipientName ?: $toEmail);
            $mail->isHTML(true);
            $mail->Subject = $subject;
            $mail->Body    = $htmlBody;
            $mail->AltBody = "Hi {$recipientName},\n\n{$subject}\n\n{$plainBody}\n\n— JobGuard AI";

            $mail->send();
            return [
                'sent'     => true,
                'status'   => 'delivered',
                'provider' => 'phpmailer_smtp',
                'reason'   => "Email delivered via PHPMailer SMTP to {$toEmail}"
            ];
        } catch (\Throwable $e) {
            return [
                'sent'     => false,
                'status'   => 'failed',
                'provider' => 'phpmailer_smtp',
                'reason'   => 'PHPMailer error: ' . $e->getMessage()
            ];
        }
    }

    // Fallback to PHP mail() if SMTP credentials are not yet populated
    $headers = "From: JobGuard AI <" . ($from ?: 'noreply@jobguardai.local') . ">\r\n"
             . "MIME-Version: 1.0\r\n"
             . "Content-Type: text/html; charset=UTF-8\r\n";
    if (@mail($toEmail, $subject, $htmlBody, $headers)) {
        return [
            'sent'     => true,
            'status'   => 'delivered',
            'provider' => 'php_mail',
            'reason'   => "Email delivered via PHP mail() to {$toEmail}"
        ];
    }

    return [
        'sent'     => false,
        'status'   => 'queued',
        'provider' => 'phpmailer_pending_smtp',
        'reason'   => "Alert queued for {$toEmail}. Add free Gmail SMTP credentials (SMTP_HOST, SMTP_USER, SMTP_PASS) in backend/.env to send live emails."
    ];
}

/**
 * Send a pre-rendered responsive HTML email via official PHPMailer SMTP.
 * Never simulates success: only returns sent=true when SMTP confirms delivery.
 */
function sendTemplatedEmailWithPHPMailer(
    string $toEmail,
    string $subject,
    string $htmlBody,
    string $altBody,
    string $recipientName = ''
): array {
    $toEmail = trim($toEmail);
    if (!filter_var($toEmail, FILTER_VALIDATE_EMAIL)) {
        return ['sent' => false, 'status' => 'failed', 'provider' => 'phpmailer_smtp', 'reason' => 'Invalid recipient email address'];
    }

    $env  = loadBackendEnv();
    $host = trim(($env['SMTP_HOST'] ?? '') ?: (getenv('SMTP_HOST') ?: ''));
    $port = intval(($env['SMTP_PORT'] ?? '') ?: (getenv('SMTP_PORT') ?: 587));
    $user = trim(($env['SMTP_USER'] ?? '') ?: (getenv('SMTP_USER') ?: ''));
    $pass = trim(($env['SMTP_PASS'] ?? '') ?: (getenv('SMTP_PASS') ?: ''));
    $from = trim(($env['SMTP_FROM'] ?? '') ?: (getenv('SMTP_FROM') ?: $user));

    $phpmailerDir = dirname(__DIR__) . '/vendor/phpmailer/src';
    if (file_exists($phpmailerDir . '/PHPMailer.php')) {
        require_once $phpmailerDir . '/Exception.php';
        require_once $phpmailerDir . '/PHPMailer.php';
        require_once $phpmailerDir . '/SMTP.php';
    }

    if (empty($host) || empty($user) || empty($pass) || !class_exists('PHPMailer\\PHPMailer\\PHPMailer')) {
        $missing = [];
        if (empty($host)) $missing[] = 'SMTP_HOST';
        if (empty($user)) $missing[] = 'SMTP_USER';
        if (empty($pass)) $missing[] = 'SMTP_PASS';
        $reason = 'SMTP credentials not configured in backend/.env' . (!empty($missing) ? ' (missing: ' . implode(', ', $missing) . ')' : '');
        error_log("[JobGuard AI SMTP] {$reason} | port={$port}");
        return [
            'sent'     => false,
            'status'   => 'failed',
            'provider' => 'phpmailer_smtp',
            'reason'   => $reason
        ];
    }

    try {
        $mail = new \PHPMailer\PHPMailer\PHPMailer(true);
        $mail->isSMTP();
        $mail->Host       = $host;
        $mail->SMTPAuth   = true;
        $mail->Username   = $user;
        $mail->Password   = $pass;
        $mail->SMTPSecure = ($port === 465)
            ? \PHPMailer\PHPMailer\PHPMailer::ENCRYPTION_SMTPS
            : \PHPMailer\PHPMailer\PHPMailer::ENCRYPTION_STARTTLS;
        $mail->Port       = $port;
        $mail->Timeout    = 10;

        $mail->setFrom($from ?: $user, 'JobGuard AI');
        $mail->addAddress($toEmail, $recipientName ?: $toEmail);
        $mail->isHTML(true);
        $mail->Subject = $subject;
        $mail->Body    = $htmlBody;
        $mail->AltBody = $altBody;

        $mail->send();
        error_log("[JobGuard AI SMTP] Sent to SMTP server host={$host} port={$port} from={$from} to={$toEmail}");
        return [
            'sent'     => true,
            'status'   => 'sent',
            'provider' => 'phpmailer_smtp',
            'reason'   => "Email confirmed sent via SMTP to {$toEmail}"
        ];
    } catch (\Throwable $e) {
        error_log("[JobGuard AI SMTP] Failed host={$host} port={$port} user={$user} error=" . $e->getMessage());
        return [
            'sent'     => false,
            'status'   => 'failed',
            'provider' => 'phpmailer_smtp',
            'reason'   => 'PHPMailer SMTP error: ' . $e->getMessage()
        ];
    }
}
