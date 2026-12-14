<?php
// =====================================================================
// JobGuard AI - Update Office Document Metadata
// Endpoint: POST /api/vault/update.php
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

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    sendJsonResponse(405, false, "Method not allowed. Use POST.");
}

$input = json_decode(file_get_contents('php://input'), true) ?: [];
$docId = trim((string)($input['id'] ?? ''));
if ($docId === '') {
    sendJsonResponse(400, false, "Document ID is required");
}

$chk = $db->prepare("SELECT * FROM office_documents WHERE id = :id AND user_id = :uid LIMIT 1");
$chk->execute([':id' => $docId, ':uid' => $currentUser['id']]);
$existing = $chk->fetch(PDO::FETCH_ASSOC);

if (!$existing) {
    sendJsonResponse(404, false, "Document not found or access denied");
}

$title    = trim((string)($input['title'] ?? $existing['title']));
$category = trim((string)($input['category'] ?? $existing['category']));
$notes    = array_key_exists('notes', $input) ? trim((string)$input['notes']) : $existing['notes'];

if ($title === '') {
    sendJsonResponse(422, false, "Document title cannot be empty");
}

$allowedCategories = ['Offer Letter', 'Payslip', 'Experience Letter', 'Other Documents', 'ID / KYC', 'Certificate', 'Tax / PF', 'Other'];
if (!in_array($category, $allowedCategories, true)) {
    $category = 'Other Documents';
}

$upd = $db->prepare("
    UPDATE office_documents
    SET title = :title, category = :cat, notes = :notes
    WHERE id = :id AND user_id = :uid
");
$upd->execute([
    ':title' => $title,
    ':cat'   => $category,
    ':notes' => $notes !== '' ? $notes : null,
    ':id'    => $docId,
    ':uid'   => $currentUser['id']
]);

$existing['title']         = $title;
$existing['category']      = $category;
$existing['notes']         = $notes;
$existing['file_size']     = (int)$existing['file_size'];
$existing['is_encrypted']  = (bool)$existing['is_encrypted'];
$existing['original_name'] = $existing['original_filename'];

sendJsonResponse(200, true, "Document metadata updated", $existing);
