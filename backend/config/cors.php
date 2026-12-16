<?php
// =====================================================================
// JobGuard AI - CORS and Security Headers Configuration
// =====================================================================

function handleCors() {
    $origin = $_SERVER['HTTP_ORIGIN'] ?? '';
    $allowedRaw = $_ENV['CORS_ALLOWED_ORIGINS'] ?? getenv('CORS_ALLOWED_ORIGINS') ?: '';
    $allowedList = array_filter(array_map('trim', explode(',', $allowedRaw)));

    if ($origin !== '') {
        if (empty($allowedList) || in_array($origin, $allowedList, true) || in_array('*', $allowedList, true)) {
            header("Access-Control-Allow-Origin: $origin");
            header("Access-Control-Allow-Credentials: true");
        }
    } else {
        header("Access-Control-Allow-Origin: *");
    }

    header("Access-Control-Allow-Methods: GET, POST, PUT, DELETE, PATCH, OPTIONS");
    header("Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With, Accept, Origin");
    header("Access-Control-Max-Age: 86400");
    header("X-Content-Type-Options: nosniff");
    header("X-Frame-Options: DENY");
    header("Referrer-Policy: strict-origin-when-cross-origin");

    // Handle preflight OPTIONS request
    if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
        http_response_code(200);
        exit;
    }
}

