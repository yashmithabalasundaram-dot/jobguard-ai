<?php
// =====================================================================
// JobGuard AI - List Encrypted Office Documents
// Endpoint: GET /api/vault/list.php?category=...
// =====================================================================

require_once dirname(__DIR__, 2) . '/config/cors.php';
handleCors();

require_once dirname(__DIR__, 2) . '/config/database.php';
require_once dirname(__DIR__, 2) . '/utils/response.php';
require_once dirname(__DIR__, 2) . '/middleware/auth_middleware.php';
require_once dirname(__DIR__, 2) . '/services/VaultService.php';

$currentUser = requireAuth();
$db = getDatabaseConnection();
VaultService::ensureSchema($db);

$category = trim($_GET['category'] ?? '');

if ($category !== '' && strcasecmp($category, 'All') !== 0) {
    if (strcasecmp($category, 'Other') === 0 || strcasecmp($category, 'Other Documents') === 0) {
        $stmt = $db->prepare("
            SELECT id, user_id, title, category, original_filename, mime_type, file_size, sha256_hash, is_encrypted, notes, created_at
            FROM office_documents
            WHERE user_id = :uid AND category IN ('Other', 'Other Documents')
            ORDER BY created_at DESC
        ");
        $stmt->execute([':uid' => $currentUser['id']]);
    } else {
        $stmt = $db->prepare("
            SELECT id, user_id, title, category, original_filename, mime_type, file_size, sha256_hash, is_encrypted, notes, created_at
            FROM office_documents
            WHERE user_id = :uid AND category = :cat
            ORDER BY created_at DESC
        ");
        $stmt->execute([':uid' => $currentUser['id'], ':cat' => $category]);
    }
} else {
    $stmt = $db->prepare("
        SELECT id, user_id, title, category, original_filename, mime_type, file_size, sha256_hash, is_encrypted, notes, created_at
        FROM office_documents
        WHERE user_id = :uid
        ORDER BY created_at DESC
    ");
    $stmt->execute([':uid' => $currentUser['id']]);
}

$docs = $stmt->fetchAll();
foreach ($docs as &$doc) {
    $doc['file_size']     = (int)$doc['file_size'];
    $doc['is_encrypted']  = (bool)$doc['is_encrypted'];
    $doc['original_name'] = $doc['original_filename'];
}

sendJsonResponse(200, true, "Office vault documents retrieved", $docs);
