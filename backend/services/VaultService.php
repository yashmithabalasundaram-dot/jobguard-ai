<?php
// =====================================================================
// JobGuard AI - Secure Office Document Vault Service (AES-256-GCM)
// Encrypts uploaded office documents at rest so users never lose
// critical files (Offer Letters, Payslips, IDs, Experience Letters).
// =====================================================================

require_once dirname(__DIR__) . '/config/database.php';

class VaultService {

    public static function ensureSchema(PDO $db): void {
        $db->exec("
            CREATE TABLE IF NOT EXISTS office_documents (
                id VARCHAR(64) PRIMARY KEY,
                user_id VARCHAR(64) NOT NULL,
                title VARCHAR(180) NOT NULL,
                category VARCHAR(60) NOT NULL DEFAULT 'Other',
                original_filename VARCHAR(255) NOT NULL,
                mime_type VARCHAR(120) NOT NULL DEFAULT 'application/octet-stream',
                file_size BIGINT NOT NULL DEFAULT 0,
                sha256_hash VARCHAR(64) NOT NULL DEFAULT '',
                stored_path VARCHAR(500) NOT NULL,
                is_encrypted TINYINT(1) NOT NULL DEFAULT 1,
                notes TEXT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_vault_user (user_id),
                INDEX idx_vault_cat (category)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
        ");
    }

    private static function getVaultKey(string $userId): string {
        $env = loadEnv();
        $secret = $env['APP_ENC_KEY'] ?? $env['JWT_SECRET'] ?? 'jobguard_ai_vault_master_key_2026';
        return hash('sha256', $secret . '|' . $userId, true);
    }

    public static function encryptBytes(string $plainBytes, string $userId): string {
        $key = self::getVaultKey($userId);
        $iv = random_bytes(12);
        $tag = '';
        $ciphertext = openssl_encrypt($plainBytes, 'aes-256-gcm', $key, OPENSSL_RAW_DATA, $iv, $tag);
        if ($ciphertext === false) {
            throw new RuntimeException('AES-256-GCM encryption failed');
        }
        return 'JGV1' . $iv . $tag . $ciphertext;
    }

    public static function decryptBytes(string $encryptedBlob, string $userId): string {
        if (strlen($encryptedBlob) < 32 || substr($encryptedBlob, 0, 4) !== 'JGV1') {
            throw new RuntimeException('Invalid encrypted vault payload');
        }
        $iv         = substr($encryptedBlob, 4, 12);
        $tag        = substr($encryptedBlob, 16, 16);
        $ciphertext = substr($encryptedBlob, 32);
        $key        = self::getVaultKey($userId);

        $plain = openssl_decrypt($ciphertext, 'aes-256-gcm', $key, OPENSSL_RAW_DATA, $iv, $tag);
        if ($plain === false) {
            throw new RuntimeException('Decryption failed or integrity check mismatch');
        }
        return $plain;
    }
}
