<?php
// =====================================================================
// JobGuard AI - Personalized Role & Upcoming Date Ranking Helper
// Filters out expired deadlines and ranks jobs by user's target role,
// skills, and upcoming application deadlines.
// =====================================================================

function getUpcomingDeadlineSqlCondition(string $alias = 'j'): string {
    return "(
        {$alias}.deadline IS NULL
        OR TRIM({$alias}.deadline) = ''
        OR LOWER(TRIM({$alias}.deadline)) = 'rolling basis'
        OR STR_TO_DATE(TRIM({$alias}.deadline), '%d %b %Y') >= CURDATE()
        OR STR_TO_DATE(TRIM({$alias}.deadline), '%Y-%m-%d') >= CURDATE()
    )";
}

function getUserTargetingContext(PDO $db, ?string $userId): array {
    $ctx = [
        'role_tokens' => [],
        'skill_tokens' => [],
        'preferred_roles' => ''
    ];
    if (!$userId) {
        return $ctx;
    }

    $pStmt = $db->prepare("SELECT preferred_roles FROM user_preferences WHERE user_id = :uid LIMIT 1");
    $pStmt->execute([':uid' => $userId]);
    $prefRoles = trim((string)($pStmt->fetchColumn() ?: ''));

    $hStmt = $db->prepare("SELECT headline FROM user_profiles WHERE user_id = :uid LIMIT 1");
    $hStmt->execute([':uid' => $userId]);
    $headline = trim((string)($hStmt->fetchColumn() ?: ''));

    $sStmt = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
    $sStmt->execute([':uid' => $userId]);
    $skills = $sStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];

    // Also incorporate the user's latest/default uploaded resume skills & parsed text
    $resumeTargetRole = '';
    try {
        $resStmt = $db->prepare("
            SELECT ra.extracted_skills, r.parsed_text, r.file_name
            FROM resumes r
            LEFT JOIN resume_analysis ra ON r.id = ra.resume_id
            WHERE r.user_id = :uid
            ORDER BY r.is_default DESC, r.created_at DESC
            LIMIT 1
        ");
        $resStmt->execute([':uid' => $userId]);
        $resumeRow = $resStmt->fetch(PDO::FETCH_ASSOC);
        if ($resumeRow) {
            $extSkills = json_decode((string)($resumeRow['extracted_skills'] ?? '[]'), true);
            if (is_array($extSkills)) {
                $skills = array_merge($skills, $extSkills);
            }
            $parsedLow = strtolower((string)($resumeRow['parsed_text'] ?? '') . ' ' . (string)($resumeRow['file_name'] ?? ''));
            if (empty($skills) && $parsedLow !== '') {
                $commonTech = [
                    'kotlin', 'java', 'android', 'jetpack compose', 'python', 'javascript', 'typescript',
                    'react', 'node.js', 'php', 'sql', 'mysql', 'aws', 'docker', 'kubernetes', 'git',
                    'machine learning', 'data analysis', 'flutter', 'swift', 'html', 'css', 'c++'
                ];
                foreach ($commonTech as $kw) {
                    if (strpos($parsedLow, $kw) !== false) {
                        $skills[] = $kw;
                    }
                }
            }
            // Infer role hints from resume skills/text when preferred_roles is empty
            $skillsLow = strtolower(implode(' ', $skills) . ' ' . $parsedLow);
            if (strpos($skillsLow, 'android') !== false || strpos($skillsLow, 'kotlin') !== false || strpos($skillsLow, 'jetpack') !== false) {
                $resumeTargetRole .= ' android developer';
            }
            if (strpos($skillsLow, 'python') !== false || strpos($skillsLow, 'machine learning') !== false || strpos($skillsLow, 'data') !== false) {
                $resumeTargetRole .= ' python software data';
            }
            if (strpos($skillsLow, 'react') !== false || strpos($skillsLow, 'javascript') !== false || strpos($skillsLow, 'typescript') !== false) {
                $resumeTargetRole .= ' frontend web developer';
            }
        }
    } catch (\Throwable $e) {
        // Keep targeting context resilient if resume tables are unavailable
    }

    $ctx['preferred_roles'] = $prefRoles !== '' ? $prefRoles : $resumeTargetRole;
    $rawRoleText = strtolower(trim($prefRoles . ' ' . $headline . ' ' . $resumeTargetRole));

    // Synonym & common-typo expansion for targeted roles
    $expansions = [
        'aiml'      => ['ai/ml', 'machine learning', 'deep learning', 'artificial intelligence', 'python', 'llm', 'nlp', 'data science', 'pytorch', 'tensorflow'],
        'analysist' => ['analyst', 'analytics', 'data'],
        'analyst'   => ['analyst', 'analytics', 'bi', 'reporting', 'data'],
        'ml'        => ['machine learning', 'ai/ml', 'deep learning', 'python', 'pytorch', 'tensorflow', 'data science'],
        'ai'        => ['artificial intelligence', 'ai/ml', 'machine learning', 'llm', 'nlp', 'deep learning', 'python'],
        'android'   => ['android', 'kotlin', 'java', 'mobile', 'jetpack'],
        'frontend'  => ['frontend', 'react', 'angular', 'vue', 'typescript', 'ui'],
        'backend'   => ['backend', 'api', 'node', 'python', 'java', 'php', 'sql'],
        'fullstack' => ['full stack', 'fullstack', 'react', 'node', 'api'],
        'devops'    => ['devops', 'cloud', 'aws', 'kubernetes', 'docker', 'ci/cd'],
    ];

    $tokens = preg_split('/[\s,\/|&-]+/', $rawRoleText, -1, PREG_SPLIT_NO_EMPTY);
    $roleTokens = [];
    foreach ($tokens as $tok) {
        if (strlen($tok) < 2) continue;
        $roleTokens[$tok] = true;
        if (isset($expansions[$tok])) {
            foreach ($expansions[$tok] as $exp) {
                $roleTokens[$exp] = true;
            }
        }
    }

    $skillTokens = [];
    foreach ($skills as $sk) {
        $skLow = strtolower(trim((string)$sk));
        if ($skLow !== '') {
            $skillTokens[$skLow] = true;
        }
    }

    $ctx['role_tokens'] = array_keys($roleTokens);
    $ctx['skill_tokens'] = array_keys($skillTokens);
    return $ctx;
}

function rankAndFilterUpcomingJobs(array $rows, array $ctx, int $limit = 50, bool $preferMatchedOnly = false): array {
    $todayTs = strtotime(date('Y-m-d'));
    $roleTokens = $ctx['role_tokens'] ?? [];
    $skillTokens = $ctx['skill_tokens'] ?? [];

    $scored = [];
    foreach ($rows as $row) {
        $deadlineStr = trim((string)($row['deadline'] ?? ''));
        $isExplicitUpcoming = false;
        $deadlineTs = PHP_INT_MAX;

        if ($deadlineStr !== '' && strcasecmp($deadlineStr, 'Rolling Basis') !== 0) {
            $parsed = strtotime($deadlineStr);
            if ($parsed !== false) {
                if ($parsed < $todayTs) {
                    continue; // Skip expired / old dates
                }
                $isExplicitUpcoming = true;
                $deadlineTs = $parsed;
            }
        }

        $titleLow = strtolower((string)($row['title'] ?? ''));
        $descLow  = strtolower((string)($row['description'] ?? ''));
        $skillsRaw = strtolower((string)($row['skills'] ?? ''));
        $reqsRaw  = strtolower((string)($row['requirements'] ?? ''));
        $haystack = $titleLow . ' ' . $skillsRaw . ' ' . $reqsRaw . ' ' . $descLow;

        $roleHitsTitle = 0;
        $roleHitsBody  = 0;
        foreach ($roleTokens as $rt) {
            // Skip overly generic words on their own so "engineering" doesn't match unrelated roles
            if (in_array($rt, ['engineering', 'engineer', 'developer', 'senior', 'junior'], true)) {
                continue;
            }
            $matchedTitle = strlen($rt) <= 3
                ? (bool)preg_match('/\b' . preg_quote($rt, '/') . '\b/i', $titleLow)
                : (strpos($titleLow, $rt) !== false);
            $matchedBody = !$matchedTitle && (
                strlen($rt) <= 3
                    ? (bool)preg_match('/\b' . preg_quote($rt, '/') . '\b/i', $haystack)
                    : (strpos($haystack, $rt) !== false)
            );
            if ($matchedTitle) {
                $roleHitsTitle++;
            } elseif ($matchedBody) {
                $roleHitsBody++;
            }
        }

        $skillHits = 0;
        foreach ($skillTokens as $sk) {
            $matchedSkill = strlen($sk) <= 3
                ? (bool)preg_match('/\b' . preg_quote($sk, '/') . '\b/i', $haystack)
                : (strpos($haystack, $sk) !== false);
            if ($matchedSkill) {
                $skillHits++;
            }
        }

        $score = 0;
        $score += $roleHitsTitle * 60;
        $score += $roleHitsBody * 20;
        $score += $skillHits * 12;
        if ($isExplicitUpcoming) {
            $score += 25;
        }

        // Compute personalized match_score for display
        $baseMatch = intval($row['match_score'] ?? 75);
        if (!empty($roleTokens) || !empty($skillTokens)) {
            if ($roleHitsTitle > 0 || $roleHitsBody > 0 || $skillHits > 0) {
                $computed = min(98, max(62, 58 + ($roleHitsTitle * 14) + ($roleHitsBody * 6) + ($skillHits * 5)));
                $row['match_score'] = $computed;
            } else {
                $row['match_score'] = min($baseMatch, 58);
            }
        }

        $row['_rank_score'] = $score;
        $row['_has_resume_match'] = ($roleHitsTitle > 0 || $roleHitsBody > 0 || $skillHits > 0);
        $row['_deadline_ts'] = $deadlineTs;
        $scored[] = $row;
    }

    if ($preferMatchedOnly && (!empty($roleTokens) || !empty($skillTokens))) {
        $onlyMatched = array_values(array_filter($scored, function ($r) {
            return !empty($r['_has_resume_match']);
        }));
        if (!empty($onlyMatched)) {
            $scored = $onlyMatched;
        }
    }

    usort($scored, function ($a, $b) {
        if ($a['_rank_score'] !== $b['_rank_score']) {
            return $b['_rank_score'] <=> $a['_rank_score'];
        }
        if ($a['_deadline_ts'] !== $b['_deadline_ts']) {
            return $a['_deadline_ts'] <=> $b['_deadline_ts'];
        }
        return strcmp((string)($b['created_at'] ?? ''), (string)($a['created_at'] ?? ''));
    });

    return array_slice($scored, 0, $limit);
}
