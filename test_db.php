<?php
try {
    $pdo = new PDO('mysql:host=127.0.0.1;port=3307;dbname=jobguard_ai', 'root', '');
    $tables = $pdo->query("SHOW TABLES")->fetchAll(PDO::FETCH_COLUMN);
    echo "Tables in jobguard_ai:\n";
    foreach ($tables as $t) {
        echo " - " . $t . "\n";
    }
} catch (Exception $e) {
    echo "Error: " . $e->getMessage() . "\n";
}
