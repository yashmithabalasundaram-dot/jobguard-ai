<?php
require_once __DIR__ . '/../services/NotificationService.php';

$db = getDatabaseConnection();
$u = $db->query("SELECT id, email, phone FROM users LIMIT 1")->fetch();
if (!$u) { echo "No users\n"; exit(0); }

echo "--- 1. Non-job event (must NOT send Email/WhatsApp) ---\n";
$r1 = NotificationService::dispatch($u['id'], 'Promo Test', 'Should skip email/wa', 'general', ['in_app', 'email', 'whatsapp']);
echo json_encode($r1, JSON_PRETTY_PRINT) . "\n";

echo "--- 2. Job Lifecycle event (application_update) ---\n";
$r2 = NotificationService::dispatch($u['id'], 'Application Update: Interview Selected', 'Selected for interview at Canonical!', 'application_update', ['in_app', 'email', 'whatsapp']);
echo json_encode($r2, JSON_PRETTY_PRINT) . "\n";

$lastLog = $db->query("SELECT channel, status, LEFT(subject, 20) AS subj_prefix FROM notification_delivery_logs ORDER BY sent_at DESC LIMIT 1")->fetch();
echo "--- 3. Latest encrypted DB log ---\n" . json_encode($lastLog) . "\n";
