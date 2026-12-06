<?php
// https://cronya.pe.kr/silver/remote_api.php
// 효도폰 가족 원격지원 프레임 중계 API (PHP 7.4+ / 8.x 호환)

header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

$action = $_GET['action'] ?? '';
$code = $_GET['code'] ?? '';

// 보안: 정확히 6자리 숫자 코드만 허용 (경로 탐색 방지)
if (!preg_match('/^\d{6}$/', $code)) {
    http_response_code(400);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(['error' => 'invalid_code']);
    exit;
}

$storageDir = sys_get_temp_dir() . '/hyodophone_remote';
if (!is_dir($storageDir)) {
    @mkdir($storageDir, 0755, true);
}

// 오래된 세션 자동 정리 (5분 경과 시 삭제)
$now = time();
foreach (glob($storageDir . '/*') ?: [] as $oldFile) {
    if (is_file($oldFile) && ($now - filemtime($oldFile)) > 300) {
        @unlink($oldFile);
    }
}

$frameFile = $storageDir . '/' . $code . '.jpg';
$stoppedFile = $storageDir . '/' . $code . '.stopped';

if ($action === 'upload' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    $raw = file_get_contents('php://input');
    if ($raw === false || strlen($raw) < 100 || strlen($raw) > 1048576) {
        http_response_code(400);
        exit;
    }
    if (file_exists($stoppedFile)) {
        @unlink($stoppedFile);
    }
    file_put_contents($frameFile, $raw, LOCK_EX);
    http_response_code(200);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(['ok' => true, 'bytes' => strlen($raw)]);
    exit;
}

if ($action === 'stop' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    if (file_exists($frameFile)) {
        @unlink($frameFile);
    }
    file_put_contents($stoppedFile, (string)$now, LOCK_EX);
    http_response_code(200);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(['stopped' => true]);
    exit;
}

if ($action === 'frame' && $_SERVER['REQUEST_METHOD'] === 'GET') {
    if (file_exists($stoppedFile)) {
        http_response_code(410);
        exit;
    }
    if (!file_exists($frameFile)) {
        http_response_code(404);
        exit;
    }
    header('Content-Type: image/jpeg');
    header('Content-Length: ' . filesize($frameFile));
    readfile($frameFile);
    exit;
}

http_response_code(400);
header('Content-Type: application/json; charset=utf-8');
echo json_encode(['error' => 'unsupported_action']);
