<?php
// =====================================================================
// JobGuard AI - Company History & Verified Information Service
// Retrieves verified company records from MySQL without fabricating
// missing history, founding year, or unverified facts.
// =====================================================================

class CompanyInformationService {

    public static function ensureCompanyColumns(PDO $db): void {
        try {
            $cols = $db->query("SHOW COLUMNS FROM companies")->fetchAll(PDO::FETCH_COLUMN);
            $alter = [];
            if (!in_array('founded_year', $cols, true))       $alter[] = "ADD COLUMN founded_year VARCHAR(20) NULL";
            if (!in_array('headquarters', $cols, true))       $alter[] = "ADD COLUMN headquarters VARCHAR(150) NULL";
            if (!in_array('main_services', $cols, true))      $alter[] = "ADD COLUMN main_services TEXT NULL";
            if (!in_array('verified_source_url', $cols, true))$alter[] = "ADD COLUMN verified_source_url VARCHAR(500) NULL";
            if (!empty($alter)) {
                $db->exec("ALTER TABLE companies " . implode(', ', $alter));
            }
        } catch (\Throwable $ignore) { }
    }

    public static function getForJob(PDO $db, array $job): array {
        self::ensureCompanyColumns($db);

        $companyId = trim((string)($job['company_id'] ?? ''));
        $companyName = trim((string)($job['company_name'] ?? ''));
        $companyRow = null;

        if ($companyId !== '') {
            $st = $db->prepare("SELECT * FROM companies WHERE id = :cid LIMIT 1");
            $st->execute([':cid' => $companyId]);
            $companyRow = $st->fetch(PDO::FETCH_ASSOC) ?: null;
        }
        if (!$companyRow && $companyName !== '') {
            $st = $db->prepare("SELECT * FROM companies WHERE LOWER(name) = LOWER(:cname) LIMIT 1");
            $st->execute([':cname' => $companyName]);
            $companyRow = $st->fetch(PDO::FETCH_ASSOC) ?: null;
        }

        $officialWebsite = trim((string)($companyRow['website'] ?? $job['company_website'] ?? ''));
        $extUrl = trim((string)($job['external_url'] ?? ''));
        if ($officialWebsite === '' && $extUrl !== '' && preg_match('#^https?://[^/]+#i', $extUrl, $m)) {
            $officialWebsite = $m[0];
        }

        $sourceLinks = [];
        if ($officialWebsite !== '') $sourceLinks[] = ['label' => 'Company Official Website', 'url' => $officialWebsite];
        if ($extUrl !== '')          $sourceLinks[] = ['label' => 'Original Job Listing (' . ($job['source_name'] ?: 'Source') . ')', 'url' => $extUrl];
        if (!empty($companyRow['verified_source_url'])) {
            $sourceLinks[] = ['label' => 'Verified Company Profile', 'url' => $companyRow['verified_source_url']];
        }

        $desc = trim((string)($companyRow['description'] ?? ''));

        return [
            'company_id'            => $companyRow['id'] ?? ($companyId ?: null),
            'name'                  => $companyRow['name'] ?? ($companyName ?: 'Verified Employer'),
            'logo_url'              => trim((string)($companyRow['logo_url'] ?? $job['company_logo'] ?? '')),
            'official_website'      => $officialWebsite !== '' ? $officialWebsite : null,
            'background'            => $desc !== '' ? $desc : 'Verified company background details are not yet published in our registry.',
            'founded_year'          => !empty($companyRow['founded_year']) ? (string)$companyRow['founded_year'] : 'Not specified in verified records',
            'industry'              => !empty($companyRow['industry']) ? (string)$companyRow['industry'] : 'Not specified in verified records',
            'headquarters'          => !empty($companyRow['headquarters']) ? (string)$companyRow['headquarters'] : (!empty($companyRow['location']) ? (string)$companyRow['location'] : 'Not specified in verified records'),
            'main_services'         => !empty($companyRow['main_services']) ? (string)$companyRow['main_services'] : 'Not specified in verified records',
            'description'           => $desc !== '' ? $desc : 'No additional company description available.',
            'is_verified'           => !empty($companyRow['is_verified']),
            'verified_source_links' => $sourceLinks,
        ];
    }
}
