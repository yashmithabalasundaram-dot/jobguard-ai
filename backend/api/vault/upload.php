<?php
// =====================================================================
// JobGuard AI - Upload & Encrypt Office Document (AES-256-GCM)
// Endpoint: POST /api/vault/upload.php (multipart/form-data)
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

$file = $_FILES['document'] ?? $_FILES['file'] ?? null;
if (!$file || ($file['error'] ?? UPLOAD_ERR_NO_FILE) !== UPLOAD_ERR_OK) {
    sendJsonResponse(400, false, "Please select a valid document file to upload.");
}
$maxBytes = 15 * 1024 * 1024; // 15 MB
if ($file['size'] <= 0 || $file['size'] > $maxBytes) {
    sendJsonResponse(422, false, "File size must be between 1 byte and 15 MB.");
}

$origName = basename($file['name']);
$ext = strtolower(pathinfo($origName, PATHINFO_EXTENSION));
$allowedExts = ['pdf', 'doc', 'docx', 'png', 'jpg', 'jpeg', 'txt', 'xls', 'xlsx', 'csv'];
if (!in_array($ext, $allowedExts, true)) {
    sendJsonResponse(422, false, "Unsupported file type. Allowed: PDF, DOC/DOCX, PNG, JPG, TXT, XLS/XLSX.");
}

$title    = trim($_POST['title'] ?? '');
$category = trim($_POST['category'] ?? 'Other');
$notes    = trim($_POST['notes'] ?? '');

if ($title === '') {
    $title = pathinfo($origName, PATHINFO_FILENAME);
}

$allowedCategories = ['Offer Letter', 'Payslip', 'Experience Letter', 'Other Documents', 'ID / KYC', 'Certificate', 'Tax / PF', 'Other'];
if (!in_array($category, $allowedCategories, true)) {
    $category = 'Other Documents';
}

$plainBytes = file_get_contents($file['tmp_name']);
if ($plainBytes === false) {
    sendJsonResponse(500, false, "Failed to read uploaded file.");
}

$sha256 = hash('sha256', $plainBytes);
$encryptedBlob = VaultService::encryptBytes($plainBytes, $currentUser['id']);

$docId = 'doc_' . bin2hex(random_bytes(10));
$userDir = dirname(__DIR__, 2) . '/uploads/vault/' . preg_replace('/[^a-zA-Z0-9_-]/', '', $currentUser['id']);
if (!is_dir($userDir)) {
    mkdir($userDir, 0755, true);
}

$relativePath = 'uploads/vault/' . basename($userDir) . '/' . $docId . '.enc';
$absPath = dirname(__DIR__, 2) . '/' . $relativePath;

if (file_put_contents($absPath, $encryptedBlob) === false) {
    sendJsonResponse(500, false, "Failed to store encrypted document safely.");
}

$mimeType = $file['type'] ?: 'application/octet-stream';

$ins = $db->prepare("
    INSERT INTO office_documents
        (id, user_id, title, category, original_filename, mime_type, file_size, sha256_hash, stored_path, is_encrypted, notes, created_at)
    VALUES
        (:id, :uid, :title, :cat, :fname, :mime, :fsize, :sha, :spath, 1, :notes, NOW())
");
$ins->execute([
    ':id'    => $docId,
    ':uid'   => $currentUser['id'],
    ':title' => $title,
    ':cat'   => $category,
    ':fname' => $origName,
    ':mime'  => $mimeType,
    ':fsize' => (int)$file['size'],
    ':sha'   => $sha256,
    ':spath' => $relativePath,
    ':notes' => $notes !== '' ? $notes : null
]);

sendJsonResponse(201, true, "Document encrypted (AES-256-GCM) and saved to your Office Vault!", [
    'id'                => $docId,
    'user_id'           => $currentUser['id'],
    'title'             => $title,
    'category'          => $category,
    'original_filename' => $origName,
    'original_name'     => $origName,
    'mime_type'         => $mimeType,
    'file_size'         => (int)$file['size'],
    'sha256_hash'       => $sha256,
    'is_encrypted'      => true,
    'notes'             => $notes,
    'created_at'        => date('Y-m-d H:i:s')
]);
