<?php
// =====================================================================
// JobGuard AI - Responsive Branded HTML Email Templates
// Builds Application Confirmation & Status Update HTML + AltBody emails.
// =====================================================================

class ApplicationEmailTemplate {

    private static function h(?string $s): string {
        return htmlspecialchars((string)$s, ENT_QUOTES, 'UTF-8');
    }

    public static function renderConfirmationEmail(array $d): array {
        $userName    = self::h($d['user_name'] ?? 'Job Seeker');
        $companyNameRaw = (string)($d['company_name'] ?? 'Employer');
        $companyName = self::h($companyNameRaw);
        $jobTitleRaw = (string)($d['job_title'] ?? 'Job Role');
        $jobTitle    = self::h($jobTitleRaw);
        $jobDesc     = self::h(mb_substr(trim((string)($d['job_description'] ?? 'See the original job listing for full role details.')), 0, 320));
        $appDate     = self::h($d['application_date'] ?? date('d M Y'));
        $refId       = trim((string)($d['reference_id'] ?? ''));
        $status      = self::h($d['status'] ?? 'Submitted');
        $companyUrl  = trim((string)($d['company_website'] ?? ''));
        $sourceUrl   = trim((string)($d['original_job_url'] ?? ''));
        $sourceName  = self::h($d['source_name'] ?? 'Original Listing');
        $trackerUrl  = trim((string)($d['tracker_url'] ?? 'http://localhost:5173/tracker'));
        $prefsUrl    = trim((string)($d['preferences_url'] ?? 'http://localhost:5173/settings'));

        $compBg       = self::h($d['company_background'] ?? 'Not specified in verified records.');
        $compIndustry = self::h($d['company_industry'] ?? 'Not specified in verified records');
        $compFounded  = self::h($d['company_founded'] ?? 'Not specified in verified records');
        $compHq       = self::h($d['company_hq'] ?? 'Not specified in verified records');
        $compServices = self::h($d['company_services'] ?? 'Not specified in verified records');

        $subject = "JobGuard AI – Application Confirmation for {$jobTitleRaw} at {$companyNameRaw}";
        $refHtml = $refId !== '' ? "<tr><td style=\"padding:6px 0;color:#64748b;font-size:13px;\">Reference ID</td><td style=\"padding:6px 0;font-weight:700;color:#0f172a;font-size:13px;\">" . self::h($refId) . "</td></tr>" : '';
        $companyLinkHtml = $companyUrl !== '' ? "<a href=\"" . self::h($companyUrl) . "\" style=\"display:inline-block;margin:4px 8px 4px 0;padding:10px 14px;background:#eef2ff;color:#3730a3;text-decoration:none;border-radius:8px;font-size:12px;font-weight:700;\">Company Official Website ↗</a>" : '';
        $sourceLinkHtml  = $sourceUrl !== ''  ? "<a href=\"" . self::h($sourceUrl)  . "\" style=\"display:inline-block;margin:4px 8px 4px 0;padding:10px 14px;background:#ecfdf5;color:#065f46;text-decoration:none;border-radius:8px;font-size:12px;font-weight:700;\">Original Job Listing ({$sourceName}) ↗</a>" : '';

        $html = <<<HTML
<!DOCTYPE html>
<html>
<body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#0f172a;">
  <table width="100%" cellpadding="0" cellspacing="0" style="padding:24px 12px;">
    <tr><td align="center">
      <table width="100%" style="max-width:600px;background:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #e2e8f0;">
        <tr>
          <td style="background:linear-gradient(135deg,#0B122E,#312E81);padding:24px;color:#ffffff;">
            <div style="font-size:20px;font-weight:800;letter-spacing:-0.3px;">JobGuard AI</div>
            <div style="font-size:12px;opacity:0.85;margin-top:4px;">Application Confirmation &amp; Verified Employer Brief</div>
          </td>
        </tr>
        <tr>
          <td style="padding:24px;">
            <p style="margin:0 0 14px;font-size:15px;">Hi <strong>{$userName}</strong>,</p>
            <p style="margin:0 0 18px;font-size:14px;line-height:1.5;color:#334155;">
              Your application for <strong>{$jobTitle}</strong> at <strong>{$companyName}</strong> has been processed.
            </p>

            <div style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:12px;padding:16px;margin-bottom:18px;">
              <div style="font-size:12px;font-weight:700;text-transform:uppercase;color:#4f46e5;margin-bottom:8px;">Job &amp; Application Summary</div>
              <table width="100%" cellpadding="0" cellspacing="0">
                <tr><td style="padding:6px 0;color:#64748b;font-size:13px;">Company</td><td style="padding:6px 0;font-weight:700;font-size:13px;">{$companyName}</td></tr>
                <tr><td style="padding:6px 0;color:#64748b;font-size:13px;">Role</td><td style="padding:6px 0;font-weight:700;font-size:13px;">{$jobTitle}</td></tr>
                <tr><td style="padding:6px 0;color:#64748b;font-size:13px;">Applied Date</td><td style="padding:6px 0;font-size:13px;">{$appDate}</td></tr>
                {$refHtml}
                <tr><td style="padding:6px 0;color:#64748b;font-size:13px;">Current Status</td><td style="padding:6px 0;"><span style="background:#dcfce7;color:#166534;padding:3px 10px;border-radius:999px;font-size:12px;font-weight:700;">{$status}</span></td></tr>
              </table>
              <p style="margin:12px 0 0;font-size:13px;line-height:1.5;color:#475569;">{$jobDesc}</p>
            </div>

            <div style="background:#eef2ff;border:1px solid #c7d2fe;border-radius:12px;padding:16px;margin-bottom:18px;">
              <div style="font-size:12px;font-weight:700;text-transform:uppercase;color:#3730a3;margin-bottom:8px;">Verified Company Background &amp; History</div>
              <p style="margin:0 0 10px;font-size:13px;line-height:1.5;color:#1e293b;">{$compBg}</p>
              <table width="100%" cellpadding="0" cellspacing="0" style="font-size:12px;color:#334155;">
                <tr><td style="padding:3px 0;"><strong>Industry:</strong> {$compIndustry}</td></tr>
                <tr><td style="padding:3px 0;"><strong>Founded:</strong> {$compFounded}</td></tr>
                <tr><td style="padding:3px 0;"><strong>Headquarters:</strong> {$compHq}</td></tr>
                <tr><td style="padding:3px 0;"><strong>Services / Products:</strong> {$compServices}</td></tr>
              </table>
            </div>

            <div style="margin-bottom:20px;">
              {$companyLinkHtml}
              {$sourceLinkHtml}
              <a href="{$trackerUrl}" style="display:inline-block;margin:4px 0;padding:10px 16px;background:#4f46e5;color:#ffffff;text-decoration:none;border-radius:8px;font-size:12px;font-weight:700;">Open JobGuard AI Tracker →</a>
            </div>

            <hr style="border:none;border-top:1px solid #e2e8f0;margin:18px 0;">
            <p style="margin:0;font-size:11px;color:#64748b;">
              Sent by JobGuard AI. Manage alert settings anytime in <a href="{$prefsUrl}" style="color:#4f46e5;">Notification Preferences</a>.
            </p>
          </td>
        </tr>
      </table>
    </td></tr>
  </table>
</body>
</html>
HTML;

        $text = "Hi {$d['user_name']},\n\n"
              . "Your application for {$jobTitleRaw} at {$d['company_name']} has been processed.\n"
              . "Status: {$d['status']} | Date: {$d['application_date']}" . ($refId !== '' ? " | Ref: {$refId}" : "") . "\n\n"
              . "Company Background: {$d['company_background']}\n"
              . ($companyUrl !== '' ? "Official Website: {$companyUrl}\n" : '')
              . ($sourceUrl !== ''  ? "Original Job Listing: {$sourceUrl}\n" : '')
              . "Tracker: {$trackerUrl}\n";

        return ['subject' => $subject, 'html' => $html, 'text' => $text];
    }

    public static function renderStatusUpdateEmail(array $d): array {
        $userName    = self::h($d['user_name'] ?? 'Job Seeker');
        $companyName = self::h($d['company_name'] ?? 'Employer');
        $jobTitleRaw = (string)($d['job_title'] ?? 'Job Role');
        $jobTitle    = self::h($jobTitleRaw);
        $prevStatus  = self::h($d['previous_status'] ?? 'Submitted');
        $newStatus   = self::h($d['new_status'] ?? 'Under Review');
        $updateDate  = self::h($d['update_date'] ?? date('d M Y, H:i'));
        $nextSteps   = trim((string)($d['next_steps'] ?? ''));
        $trackerUrl  = trim((string)($d['tracker_url'] ?? 'http://localhost:5173/tracker'));

        $subject = "JobGuard AI – {$jobTitleRaw} Status Update: " . ($d['new_status'] ?? 'Updated');
        $nextHtml = $nextSteps !== '' ? "<p style=\"margin:12px 0 0;font-size:13px;color:#1e293b;\"><strong>Next Steps:</strong> " . self::h($nextSteps) . "</p>" : '';

        $html = <<<HTML
<!DOCTYPE html>
<html>
<body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#0f172a;">
  <table width="100%" cellpadding="0" cellspacing="0" style="padding:24px 12px;">
    <tr><td align="center">
      <table width="100%" style="max-width:580px;background:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #e2e8f0;">
        <tr>
          <td style="background:linear-gradient(135deg,#0B122E,#312E81);padding:22px 24px;color:#ffffff;">
            <div style="font-size:19px;font-weight:800;">JobGuard AI Status Update</div>
            <div style="font-size:12px;opacity:0.85;margin-top:4px;">{$companyName} • {$jobTitle}</div>
          </td>
        </tr>
        <tr>
          <td style="padding:24px;">
            <p style="margin:0 0 14px;font-size:15px;">Hi <strong>{$userName}</strong>,</p>
            <div style="background:#f8fafc;border-left:4px solid #4f46e5;padding:16px;border-radius:8px;margin-bottom:18px;">
              <div style="font-size:13px;color:#64748b;margin-bottom:6px;">Updated on {$updateDate}</div>
              <div style="font-size:14px;">
                <span style="background:#e2e8f0;color:#475569;padding:3px 9px;border-radius:999px;font-size:12px;">{$prevStatus}</span>
                &nbsp;→&nbsp;
                <span style="background:#dcfce7;color:#166534;padding:3px 10px;border-radius:999px;font-size:12px;font-weight:700;">{$newStatus}</span>
              </div>
              {$nextHtml}
            </div>
            <a href="{$trackerUrl}" style="display:inline-block;padding:10px 16px;background:#4f46e5;color:#ffffff;text-decoration:none;border-radius:8px;font-size:12px;font-weight:700;">View in JobGuard AI Tracker →</a>
          </td>
        </tr>
      </table>
    </td></tr>
  </table>
</body>
</html>
HTML;

        $text = "Hi {$d['user_name']},\n\n"
              . "Your application for {$jobTitleRaw} at {$d['company_name']} updated on {$d['update_date']}.\n"
              . "Status: {$d['previous_status']} -> {$d['new_status']}\n"
              . ($nextSteps !== '' ? "Next Steps: {$nextSteps}\n" : '')
              . "Tracker: {$trackerUrl}\n";

        return ['subject' => $subject, 'html' => $html, 'text' => $text];
    }
}
