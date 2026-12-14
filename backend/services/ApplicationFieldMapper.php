<?php
// =====================================================================
// JobGuard AI - Intelligent Application Field Mapper
// Maps employer application requirements to verified user profile,
// education, skills, work experience, and resume records.
// Never invents qualifications, employment history, or answers.
// =====================================================================

class ApplicationFieldMapper {

    /**
     * Fetches verified structured user data from MySQL.
     */
    public static function loadUserContext(PDO $db, string $userId): array {
        $uStmt = $db->prepare("
            SELECT u.id, u.full_name, u.email, u.phone,
                   p.headline, p.bio, p.location
            FROM users u
            LEFT JOIN user_profiles p ON u.id = p.user_id
            WHERE u.id = :uid
            LIMIT 1
        ");
        $uStmt->execute([':uid' => $userId]);
        $user = $uStmt->fetch(PDO::FETCH_ASSOC) ?: [];

        $eduStmt = $db->prepare("
            SELECT degree, institution, field_of_study, start_year, end_year, grade
            FROM education_details
            WHERE user_id = :uid
            ORDER BY id DESC
        ");
        $eduStmt->execute([':uid' => $userId]);
        $eduRows = $eduStmt->fetchAll(PDO::FETCH_ASSOC) ?: [];
        $educationSummary = array_map(function ($e) {
            $parts = array_filter([
                $e['degree'] ?? '',
                $e['field_of_study'] ?? '',
                !empty($e['institution']) ? "at {$e['institution']}" : '',
                !empty($e['end_year']) ? "({$e['end_year']})" : ''
            ]);
            return trim(implode(' ', $parts));
        }, $eduRows);

        $skStmt = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
        $skStmt->execute([':uid' => $userId]);
        $manualSkills = $skStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];

        $resStmt = $db->prepare("
            SELECT r.id, r.file_name, r.file_path, r.file_size, r.file_type, r.parsed_text, r.upload_date,
                   ra.overall_score, ra.extracted_skills, ra.extracted_education, ra.extracted_experience
            FROM resumes r
            LEFT JOIN resume_analysis ra ON r.id = ra.resume_id
            WHERE r.user_id = :uid
            ORDER BY r.is_default DESC, r.created_at DESC
        ");
        $resStmt->execute([':uid' => $userId]);
        $resumes = $resStmt->fetchAll(PDO::FETCH_ASSOC) ?: [];

        $defaultResume = $resumes[0] ?? null;
        $resumeSkills = $defaultResume ? (json_decode((string)($defaultResume['extracted_skills'] ?? '[]'), true) ?: []) : [];
        $resumeExp = $defaultResume ? (json_decode((string)($defaultResume['extracted_experience'] ?? '[]'), true) ?: []) : [];
        $allSkills = array_values(array_unique(array_filter(array_merge($manualSkills, $resumeSkills))));

        $fullName = trim((string)($user['full_name'] ?? ''));
        $nameParts = preg_split('/\s+/', $fullName, 2);

        return [
            'user_id'           => $userId,
            'full_name'         => $fullName,
            'first_name'        => $nameParts[0] ?? '',
            'last_name'         => $nameParts[1] ?? '',
            'email'             => trim((string)($user['email'] ?? '')),
            'phone'             => trim((string)($user['phone'] ?? '')),
            'address'           => trim((string)($user['location'] ?? '')),
            'headline'          => trim((string)($user['headline'] ?? '')),
            'education'         => implode('; ', array_filter($educationSummary)),
            'technical_skills'  => implode(', ', $allSkills),
            'skills_list'       => $allSkills,
            'work_experience'   => implode('; ', array_filter($resumeExp)),
            'resumes'           => $resumes,
            'default_resume'    => $defaultResume
        ];
    }

    /**
     * Maps canonical or employer-specific field keys to verified user context.
     * Returns ['mapped_key' => ..., 'value' => ..., 'source' => ...].
     */
    public static function resolveField(string $employerFieldKey, array $userCtx): array {
        $norm = strtolower(preg_replace('/[^a-z0-9_]/', '_', trim($employerFieldKey)));

        $aliasMap = [
            'applicant_name'    => 'full_name',
            'full_name'         => 'full_name',
            'name'              => 'full_name',
            'first_name'        => 'first_name',
            'last_name'         => 'last_name',
            'applicant_email'   => 'email',
            'email'             => 'email',
            'email_address'     => 'email',
            'mobile_number'     => 'phone',
            'phone_number'      => 'phone',
            'phone'             => 'phone',
            'date_of_birth'     => 'date_of_birth',
            'dob'               => 'date_of_birth',
            'address'           => 'address',
            'location'          => 'address',
            'city'              => 'address',
            'education'         => 'education',
            'technical_skills'  => 'technical_skills',
            'skills'            => 'technical_skills',
            'work_experience'   => 'work_experience',
            'experience'        => 'work_experience',
            'resume'            => 'resume_attachment',
            'resume_attachment' => 'resume_attachment',
            'cv'                => 'resume_attachment',
        ];

        $canonical = $aliasMap[$norm] ?? $norm;

        if ($canonical === 'resume_attachment') {
            $res = $userCtx['default_resume'] ?? null;
            return [
                'canonical_key' => 'resume_attachment',
                'value'         => $res ? ($res['file_name'] ?? '') : '',
                'source'        => $res ? 'resumes' : 'none',
            ];
        }

        $value = trim((string)($userCtx[$canonical] ?? ''));
        $source = $value !== '' ? "profile.$canonical" : 'missing';

        return [
            'canonical_key' => $canonical,
            'value'         => $value,
            'source'        => $source,
        ];
    }
}
