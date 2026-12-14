<?php
// =====================================================================
// JobGuard AI - Get Office Document Metadata Details
// Endpoint: GET /api/vault/detail.php?id=...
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

$docId = trim($_GET['id'] ?? '');
if ($docId === '') {
    sendJsonResponse(400, false, "Document ID is required");
}

$stmt = $db->prepare("
    SELECT id, user_id, title, category, original_filename, mime_type, file_size, sha256_hash, is_encrypted, notes, created_at
    FROM office_documents
    WHERE id = :id AND user_id = :uid
    LIMIT 1
");
$stmt->execute([':id' => $docId, ':uid' => $currentUser['id']]);
$doc = $stmt->fetch(PDO::FETCH_ASSOC);

if (!$doc) {
    sendJsonResponse(404, false, "Document not found or access denied");
}

$doc['file_size']     = (int)$doc['file_size'];
$doc['is_encrypted']  = (bool)$doc['is_encrypted'];
$doc['original_name'] = $doc['original_filename'];

sendJsonResponse(200, true, "Office document details retrieved", $doc);
