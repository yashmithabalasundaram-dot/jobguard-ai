<?php
// =====================================================================
// JobGuard AI - Decrypt & Download Office Document
// Endpoint: GET /api/vault/download.php?id=...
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
    SELECT * FROM office_documents
    WHERE id = :id AND user_id = :uid
    LIMIT 1
");
$stmt->execute([':id' => $docId, ':uid' => $currentUser['id']]);
$doc = $stmt->fetch();

if (!$doc) {
    sendJsonResponse(404, false, "Document not found or access denied");
}

$absPath = dirname(__DIR__, 2) . '/' . ltrim($doc['stored_path'], '/');
if (!file_exists($absPath)) {
    sendJsonResponse(404, false, "Encrypted file missing on storage");
}

$encryptedBlob = file_get_contents($absPath);
if ($encryptedBlob === false) {
    sendJsonResponse(500, false, "Failed to read encrypted document");
}

try {
    $plainBytes = VaultService::decryptBytes($encryptedBlob, $currentUser['id']);
} catch (Throwable $e) {
    sendJsonResponse(500, false, "Document decryption failed: " . $e->getMessage());
}

$safeFilename = preg_replace('/[^a-zA-Z0-9._-]/', '_', $doc['original_filename']);
header('Content-Type: ' . ($doc['mime_type'] ?: 'application/octet-stream'));
header('Content-Disposition: attachment; filename="' . $safeFilename . '"');
header('Content-Length: ' . strlen($plainBytes));
header('Cache-Control: no-store, no-cache, must-revalidate');
echo $plainBytes;
exit;
