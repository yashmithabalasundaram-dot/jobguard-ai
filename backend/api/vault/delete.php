<?php
// =====================================================================
// JobGuard AI - Delete Office Document from Vault
// Endpoint: POST /api/vault/delete.php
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

$input = json_decode(file_get_contents('php://input'), true);
$docId = trim($input['id'] ?? '');
if ($docId === '') {
    sendJsonResponse(400, false, "Document ID is required");
}

$stmt = $db->prepare("SELECT id, stored_path FROM office_documents WHERE id = :id AND user_id = :uid LIMIT 1");
$stmt->execute([':id' => $docId, ':uid' => $currentUser['id']]);
$doc = $stmt->fetch();

if (!$doc) {
    sendJsonResponse(404, false, "Document not found or access denied");
}

$absPath = dirname(__DIR__, 2) . '/' . ltrim($doc['stored_path'], '/');
if (file_exists($absPath)) {
    @unlink($absPath);
}

$del = $db->prepare("DELETE FROM office_documents WHERE id = :id AND user_id = :uid");
$del->execute([':id' => $docId, ':uid' => $currentUser['id']]);

sendJsonResponse(200, true, "Document permanently removed from Office Vault");
