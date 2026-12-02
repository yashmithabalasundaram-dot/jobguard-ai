<?php
require_once dirname(__DIR__) . '/config/database.php';
$db = getDatabaseConnection();
$stmt = $db->query("SELECT id, title, company_name, external_url FROM jobs WHERE external_url LIKE '%greenhouse%'");
while ($r = $stmt->fetch(PDO::FETCH_ASSOC)) {
    echo "ID: " . $r['id'] . "\n";
    echo "Company: " . $r['company_name'] . "\n";
    echo "Title: " . $r['title'] . "\n";
    echo "URL: " . $r['external_url'] . "\n";
    echo "----------------------------------------\n";
}
