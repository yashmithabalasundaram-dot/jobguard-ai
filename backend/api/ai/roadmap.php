<?php
// =====================================================================
// JobGuard AI - AI Learning Roadmap API
// Supports:
// 1. "Improve Before Applying" (Intensive, project-driven, prioritized)
// 2. "Improve While Working" (Flexible, weekly hours budget, checkpoints, pause/resume)
//
// Endpoints:
// - POST /api/ai/roadmap.php?action=generate
// - GET  /api/ai/roadmap.php?action=current
// - POST /api/ai/roadmap.php?action=update_task
// - POST /api/ai/roadmap.php?action=toggle_status
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/validation.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();

$action = $_GET['action'] ?? 'current';

switch ($action) {
    case 'current':
        handleGetCurrentRoadmap($db, $currentUser);
        break;

    case 'generate':
        handleGenerateRoadmap($db, $currentUser);
        break;

    case 'update_task':
        handleUpdateTask($db, $currentUser);
        break;

    case 'toggle_status':
        handleToggleStatus($db, $currentUser);
        break;

    default:
        jsonError("Unknown action '$action'", 400);
}

/**
 * Retrieves user's latest active roadmap and associated tasks
 */
function handleGetCurrentRoadmap($db, $currentUser) {
    $requestedType = $_GET['type'] ?? null;

    $query = "SELECT * FROM user_roadmaps WHERE user_id = :uid";
    $params = [':uid' => $currentUser['id']];

    if ($requestedType && in_array($requestedType, ['before_applying', 'while_working'])) {
        $query .= " AND roadmap_type = :type";
        $params[':type'] = $requestedType;
    }

    $query .= " ORDER BY created_at DESC LIMIT 1";

    $stmt = $db->prepare($query);
    $stmt->execute($params);
    $roadmap = $stmt->fetch();

    if (!$roadmap) {
        // Return empty structure prompting generation
        jsonSuccess([
            'hasRoadmap' => false,
            'roadmap'    => null,
            'tasks'      => []
        ], 'No active roadmap found for user');
        return;
    }

    // Fetch tasks
    $tStmt = $db->prepare("
        SELECT * FROM user_roadmap_tasks
        WHERE roadmap_id = :rid
        ORDER BY week_number ASC, priority_order ASC
    ");
    $tStmt->execute([':rid' => $roadmap['id']]);
    $tasks = $tStmt->fetchAll();

    $completedCount = 0;
    $totalHours = 0;
    $completedHours = 0;

    $formattedTasks = [];
    foreach ($tasks as $t) {
        if ($t['status'] === 'completed') {
            $completedCount++;
            $completedHours += intval($t['estimated_hours']);
        }
        $totalHours += intval($t['estimated_hours']);

        $formattedTasks[] = [
            'id'                  => $t['id'],
            'roadmapId'           => $t['roadmap_id'],
            'weekNumber'          => intval($t['week_number']),
            'priorityOrder'       => intval($t['priority_order']),
            'skillName'           => $t['skill_name'],
            'title'               => $t['title'],
            'learningObjective'   => $t['learning_objective'],
            'beginnerExplanation' => $t['beginner_explanation'],
            'practiceProject'     => $t['practice_project'],
            'estimatedHours'      => intval($t['estimated_hours']),
            'resourceTitle'       => $t['resource_title'] ?: '',
            'resourceUrl'         => $t['resource_url'] ?: '',
            'isCheckpoint'        => (bool)$t['is_checkpoint'],
            'status'              => $t['status'],
            'completedAt'         => $t['completed_at']
        ];
    }

    $totalTasks = count($tasks);
    $completionPct = $totalTasks > 0 ? intval(($completedCount / $totalTasks) * 100) : 0;

    jsonSuccess([
        'hasRoadmap'          => true,
        'roadmap'             => [
            'id'              => $roadmap['id'],
            'targetRole'      => $roadmap['target_role'],
            'roadmapType'     => $roadmap['roadmap_type'],
            'weeklyHours'     => intval($roadmap['weekly_hours']),
            'status'          => $roadmap['status'],
            'readinessScore'  => intval($roadmap['readiness_score']),
            'completionPct'   => $completionPct,
            'completedTasks'  => $completedCount,
            'totalTasks'      => $totalTasks,
            'completedHours'  => $completedHours,
            'totalHours'      => $totalHours,
            'createdAt'       => $roadmap['created_at'],
            'updatedAt'       => $roadmap['updated_at']
        ],
        'tasks'               => $formattedTasks
    ], 'Current roadmap retrieved');
}

/**
 * Generates and saves a personalized roadmap
 */
function handleGenerateRoadmap($db, $currentUser) {
    $input = getJsonInput();

    $roadmapType = $input['roadmap_type'] ?? 'before_applying';
    if (!in_array($roadmapType, ['before_applying', 'while_working'])) {
        $roadmapType = 'before_applying';
    }

    $targetRole = sanitizeString($input['target_role'] ?? 'Senior Android Developer');
    $weeklyHours = intval($input['weekly_hours'] ?? ($roadmapType === 'while_working' ? 6 : 12));
    if ($weeklyHours <= 0) {
        $weeklyHours = ($roadmapType === 'while_working' ? 6 : 12);
    }

    // 1. Gather user's existing skills from database
    $sStmt = $db->prepare("SELECT skill_name FROM user_skills WHERE user_id = :uid");
    $sStmt->execute([':uid' => $currentUser['id']]);
    $userSkills = $sStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];

    // Also check resume_analysis
    $raStmt = $db->prepare("SELECT extracted_skills FROM resume_analysis WHERE user_id = :uid ORDER BY analyzed_at DESC LIMIT 1");
    $raStmt->execute([':uid' => $currentUser['id']]);
    $raJson = $raStmt->fetchColumn();
    if ($raJson) {
        $raSkills = json_decode($raJson, true) ?: [];
        $userSkills = array_values(array_unique(array_merge($userSkills, $raSkills)));
    }

    $lowerUser = array_map('strtolower', $userSkills);

    // 2. Identify skills needed for target role
    $standardAndroidSkills = [
        [
            'skill'       => 'Hilt DI',
            'title'       => 'Master Dependency Injection with Hilt',
            'objective'   => 'Learn to decouple architecture components and inject ViewModels and Repositories cleanly.',
            'explanation' => 'Dependency Injection allows classes to receive dependencies rather than creating them, making apps testable and modular.',
            'project'     => 'Refactor a single-screen app to use @HiltAndroidApp, @Inject, and @ViewModelScoped dependencies.',
            'hours'       => 4,
            'res_title'   => 'Android Developers Official: Hilt DI Guide',
            'res_url'     => 'https://developer.android.com/training/dependency-injection/hilt-android'
        ],
        [
            'skill'       => 'StateFlow',
            'title'       => 'Reactive State Management with StateFlow',
            'objective'   => 'Understand hot data streams and state observation in Jetpack Compose.',
            'explanation' => 'StateFlow is a state-holder observable flow that emits the current and new state updates to its collectors.',
            'project'     => 'Build a search screen with debounce query emitting UI states (Loading, Success, Error) via StateFlow.',
            'hours'       => 4,
            'res_title'   => 'Official Guide to StateFlow & SharedFlow',
            'res_url'     => 'https://developer.android.com/kotlin/flow/stateflow-and-sharedflow'
        ],
        [
            'skill'       => 'Unit Testing',
            'title'       => 'Automated Unit & ViewModel Testing',
            'objective'   => 'Write maintainable tests using JUnit4/5, Mockk, and Coroutine Test Dispatchers.',
            'explanation' => 'Unit tests verify that individual functions and ViewModels behave correctly under different simulated conditions.',
            'project'     => 'Write 10 unit test cases for ViewModel state transitions and mock API repository responses.',
            'hours'       => 5,
            'res_title'   => 'Google Developers: Testing in Android',
            'res_url'     => 'https://developer.android.com/training/testing'
        ],
        [
            'skill'       => 'CI/CD',
            'title'       => 'Continuous Integration with GitHub Actions',
            'objective'   => 'Automate Gradle builds, lint checks, and test suites on every pull request.',
            'explanation' => 'CI/CD ensures code changes are automatically compiled, tested, and validated before merging to production.',
            'project'     => 'Configure a .github/workflows/android.yml file that runs ./gradlew test and builds a debug APK.',
            'hours'       => 4,
            'res_title'   => 'GitHub Actions Documentation for Android',
            'res_url'     => 'https://docs.github.com/en/actions'
        ],
        [
            'skill'       => 'Room',
            'title'       => 'Offline Caching & Persistence with Room',
            'objective'   => 'Design local SQLite schemas, DAOs, and reactive queries with Kotlin Flow.',
            'explanation' => 'Room provides an abstraction layer over SQLite to allow fluent database access while leveraging SQLite power.',
            'project'     => 'Implement an offline-first caching repository that displays cached data when offline.',
            'hours'       => 4,
            'res_title'   => 'Android Developers: Save Data in Local Database with Room',
            'res_url'     => 'https://developer.android.com/training/data-storage/room'
        ],
        [
            'skill'       => 'Jetpack Compose',
            'title'       => 'Advanced Compose Layouts & Recomposition Tuning',
            'objective'   => 'Optimize UI performance, avoid unnecessary recompositions, and implement custom layouts.',
            'explanation' => 'Jetpack Compose is Android modern toolkit for building native UI using declarative Kotlin functions.',
            'project'     => 'Build a responsive dashboard with LazyVerticalGrid, custom animated progress bars, and state hoisting.',
            'hours'       => 5,
            'res_title'   => 'Jetpack Compose Official Documentation',
            'res_url'     => 'https://developer.android.com/jetpack/compose'
        ]
    ];

    // Filter to missing skills first, followed by reinforcement skills
    $missingItems = [];
    $reinforcementItems = [];

    foreach ($standardAndroidSkills as $item) {
        if (!in_array(strtolower($item['skill']), $lowerUser)) {
            $missingItems[] = $item;
        } else {
            $reinforcementItems[] = $item;
        }
    }

    $plannedSkills = array_merge($missingItems, $reinforcementItems);
    if (empty($plannedSkills)) {
        $plannedSkills = $standardAndroidSkills;
    }

    // Limit to top 5-6 tasks
    $selectedTasks = array_slice($plannedSkills, 0, 5);

    $roadmapId = 'rm_' . bin2hex(random_bytes(8));

    try {
        $db->beginTransaction();

        // 3. Insert user_roadmap
        $rmStmt = $db->prepare("
            INSERT INTO user_roadmaps (id, user_id, target_role, roadmap_type, weekly_hours, status, readiness_score)
            VALUES (:id, :uid, :role, :type, :hours, 'active', :readiness)
        ");
        $initialReadiness = max(35, min(90, 40 + (count($userSkills) * 8)));
        $rmStmt->execute([
            ':id'        => $roadmapId,
            ':uid'       => $currentUser['id'],
            ':role'      => $targetRole,
            ':type'      => $roadmapType,
            ':hours'     => $weeklyHours,
            ':readiness' => $initialReadiness
        ]);

        // 4. Insert tasks
        $tInsertStmt = $db->prepare("
            INSERT INTO user_roadmap_tasks (
                id, roadmap_id, user_id, week_number, priority_order,
                skill_name, title, learning_objective, beginner_explanation,
                practice_project, estimated_hours, resource_title, resource_url,
                is_checkpoint, status
            ) VALUES (
                :id, :rid, :uid, :week, :prio,
                :skill, :title, :obj, :expl,
                :proj, :hours, :res_title, :res_url,
                :chk, 'not_started'
            )
        ");

        $weekCounter = 1;
        $accumulatedWeekHours = 0;
        $order = 1;

        foreach ($selectedTasks as $idx => $t) {
            $taskId = 'task_' . bin2hex(random_bytes(8));

            if ($roadmapType === 'while_working') {
                // Break into weekly schedule based on weeklyHours
                if ($accumulatedWeekHours + $t['hours'] > $weeklyHours && $accumulatedWeekHours > 0) {
                    $weekCounter++;
                    $accumulatedWeekHours = 0;
                }
                $accumulatedWeekHours += $t['hours'];
                $assignedWeek = $weekCounter;
            } else {
                // For before applying, organize by milestone weeks
                $assignedWeek = intval(floor($idx / 2)) + 1;
            }

            $tInsertStmt->execute([
                ':id'        => $taskId,
                ':rid'       => $roadmapId,
                ':uid'       => $currentUser['id'],
                ':week'      => $assignedWeek,
                ':prio'      => $order++,
                ':skill'     => $t['skill'],
                ':title'     => $t['title'],
                ':obj'       => $t['objective'],
                ':expl'      => $t['explanation'],
                ':proj'      => $t['project'],
                ':hours'     => $t['hours'],
                ':res_title' => $t['res_title'],
                ':res_url'   => $t['res_url'],
                ':chk'       => 0
            ]);
        }

        // Add a progress checkpoint review task for while_working
        if ($roadmapType === 'while_working') {
            $chkId = 'task_' . bin2hex(random_bytes(8));
            $tInsertStmt->execute([
                ':id'        => $chkId,
                ':rid'       => $roadmapId,
                ':uid'       => $currentUser['id'],
                ':week'      => $weekCounter + 1,
                ':prio'      => $order++,
                ':skill'     => 'Checkpoint',
                ':title'     => 'Progress Review & Portfolio Consolidation',
                ':obj'       => 'Consolidate completed weekly projects into your public GitHub portfolio and update resume.',
                ':expl'      => 'Periodic checkpoints ensure newly acquired skills are retained and demonstrable to hiring managers.',
                ':proj'      => 'Deploy all mini-projects into a single showcase repository with comprehensive README documentation.',
                ':hours'     => 3,
                ':res_title' => 'JobGuard AI Portfolio Review Checklist',
                ':res_url'   => 'https://developer.android.com/topic/architecture',
                ':chk'       => 1
            ]);
        }

        $db->commit();

        // Fetch back and return
        handleGetCurrentRoadmap($db, $currentUser);

    } catch (Exception $e) {
        if ($db->inTransaction()) {
            $db->rollBack();
        }
        jsonError('Failed to generate roadmap: ' . $e->getMessage(), 500);
    }
}

/**
 * Updates status of a single roadmap task (not_started, in_progress, completed)
 */
function handleUpdateTask($db, $currentUser) {
    $input = getJsonInput();
    $taskId = sanitizeString($input['task_id'] ?? '');
    $status = sanitizeString($input['status'] ?? 'completed');

    if (!in_array($status, ['not_started', 'in_progress', 'completed'])) {
        jsonError('Invalid status. Use not_started, in_progress, or completed.', 422);
    }

    if (empty($taskId)) {
        jsonError('task_id is required.', 422);
    }

    $completedAt = ($status === 'completed') ? date('Y-m-d H:i:s') : null;

    $stmt = $db->prepare("
        UPDATE user_roadmap_tasks
        SET status = :status, completed_at = :cat
        WHERE id = :tid AND user_id = :uid
    ");
    $stmt->execute([
        ':status' => $status,
        ':cat'    => $completedAt,
        ':tid'    => $taskId,
        ':uid'    => $currentUser['id']
    ]);

    if ($stmt->rowCount() === 0) {
        jsonError('Task not found or access denied.', 404);
    }

    // Recalculate roadmap readiness score
    $tStmt = $db->prepare("SELECT roadmap_id, skill_name FROM user_roadmap_tasks WHERE id = :tid");
    $tStmt->execute([':tid' => $taskId]);
    $tRow = $tStmt->fetch();

    if ($tRow) {
        $rid = $tRow['roadmap_id'];

        // If completed, ensure skill is in user_skills
        if ($status === 'completed' && !empty($tRow['skill_name']) && $tRow['skill_name'] !== 'Checkpoint') {
            $sInsert = $db->prepare("
                INSERT INTO user_skills (user_id, skill_name, proficiency_level)
                VALUES (:uid, :skill, 'Intermediate')
                ON DUPLICATE KEY UPDATE proficiency_level = 'Advanced'
            ");
            $sInsert->execute([':uid' => $currentUser['id'], ':skill' => $tRow['skill_name']]);
        }

        $cntStmt = $db->prepare("
            SELECT COUNT(*) AS total,
                   SUM(CASE WHEN status = 'completed' THEN 1 ELSE 0 END) AS completed
            FROM user_roadmap_tasks
            WHERE roadmap_id = :rid
        ");
        $cntStmt->execute([':rid' => $rid]);
        $stats = $cntStmt->fetch();

        $newReadiness = 50;
        if ($stats && $stats['total'] > 0) {
            $newReadiness = min(100, 50 + intval(($stats['completed'] / $stats['total']) * 45));
        }

        $db->prepare("UPDATE user_roadmaps SET readiness_score = :r WHERE id = :rid")
           ->execute([':r' => $newReadiness, ':rid' => $rid]);
    }

    jsonSuccess([
        'taskId' => $taskId,
        'status' => $status
    ], "Task status updated to '$status'");
}

/**
 * Toggles roadmap active <-> paused
 */
function handleToggleStatus($db, $currentUser) {
    $input = getJsonInput();
    $roadmapId = sanitizeString($input['roadmap_id'] ?? '');

    $stmt = $db->prepare("SELECT status FROM user_roadmaps WHERE id = :rid AND user_id = :uid");
    $stmt->execute([':rid' => $roadmapId, ':uid' => $currentUser['id']]);
    $currentStatus = $stmt->fetchColumn();

    if (!$currentStatus) {
        jsonError('Roadmap not found', 404);
    }

    $newStatus = ($currentStatus === 'active') ? 'paused' : 'active';

    $uStmt = $db->prepare("UPDATE user_roadmaps SET status = :status WHERE id = :rid AND user_id = :uid");
    $uStmt->execute([':status' => $newStatus, ':rid' => $roadmapId, ':uid' => $currentUser['id']]);

    jsonSuccess([
        'roadmapId' => $roadmapId,
        'status'    => $newStatus
    ], "Roadmap is now $newStatus");
}
