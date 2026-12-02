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

    $ctx['preferred_roles'] = $prefRoles;
    $rawRoleText = strtolower(trim($prefRoles . ' ' . $headline));

    // Synonym & common-typo expansion for targeted roles
    $expansions = [
        'analysist' => ['analyst', 'analytics', 'data'],
        'analyst'   => ['analyst', 'analytics', 'bi', 'reporting'],
        'ml'        => ['machine learning', 'ml', 'ai', 'deep learning', 'python'],
        'ai'        => ['ai', 'artificial intelligence', 'machine learning', 'llm', 'nlp', 'python'],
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

function rankAndFilterUpcomingJobs(array $rows, array $ctx, int $limit = 50): array {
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
        $haystack = $titleLow . ' ' . $skillsRaw . ' ' . $descLow;

        $roleHitsTitle = 0;
        $roleHitsBody  = 0;
        foreach ($roleTokens as $rt) {
            if (strpos($titleLow, $rt) !== false) {
                $roleHitsTitle++;
            } elseif (strpos($haystack, $rt) !== false) {
                $roleHitsBody++;
            }
        }

        $skillHits = 0;
        foreach ($skillTokens as $sk) {
            if (strpos($haystack, $sk) !== false) {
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
        $row['_deadline_ts'] = $deadlineTs;
        $scored[] = $row;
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
