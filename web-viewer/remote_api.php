<?php
// https://cronya.pe.kr/silver/remote_api.php
// 효도폰 가족 원격지원 프레임 + 원격 터치 명령 중계 API (PHP 7.4+ / 8.x 호환)

header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');
header('Access-Control-Expose-Headers: X-Control-Enabled');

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
$metaFile = $storageDir . '/' . $code . '.meta.json';
$cmdsFile = $storageDir . '/' . $code . '.cmds.json';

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

    $ctrlEnabled = (($_GET['ctrl'] ?? '0') === '1');
    file_put_contents(
        $metaFile,
        json_encode(['ctrl' => $ctrlEnabled, 'updatedAt' => $now]),
        LOCK_EX
    );

    http_response_code(200);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(['ok' => true, 'bytes' => strlen($raw), 'ctrl' => $ctrlEnabled]);
    exit;
}

if ($action === 'stop' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    foreach ([$frameFile, $metaFile, $cmdsFile] as $f) {
        if (file_exists($f)) {
            @unlink($f);
        }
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
    $ctrlEnabled = false;
    if (file_exists($metaFile)) {
        $metaRaw = @file_get_contents($metaFile);
        $meta = $metaRaw ? json_decode($metaRaw, true) : null;
        if (is_array($meta) && !empty($meta['ctrl'])) {
            $ctrlEnabled = true;
        }
    }
    header('X-Control-Enabled: ' . ($ctrlEnabled ? '1' : '0'));
    header('Content-Type: image/jpeg');
    header('Content-Length: ' . filesize($frameFile));
    readfile($frameFile);
    exit;
}

if ($action === 'command' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    header('Content-Type: application/json; charset=utf-8');
    if (file_exists($stoppedFile)) {
        http_response_code(410);
        echo json_encode(['error' => 'session_stopped']);
        exit;
    }
    $raw = file_get_contents('php://input');
    if ($raw === false || strlen($raw) === 0 || strlen($raw) > 2048) {
        http_response_code(400);
        echo json_encode(['error' => 'invalid_payload']);
        exit;
    }
    $data = json_decode($raw, true);
    if (!is_array($data)) {
        http_response_code(400);
        echo json_encode(['error' => 'invalid_json']);
        exit;
    }

    $type = $data['type'] ?? '';
    $validated = null;
    if ($type === 'tap') {
        if (isset($data['x'], $data['y']) && is_numeric($data['x']) && is_numeric($data['y'])) {
            $x = (float)$data['x'];
            $y = (float)$data['y'];
            if ($x >= 0.0 && $x <= 1.0 && $y >= 0.0 && $y <= 1.0) {
                $validated = ['type' => 'tap', 'x' => round($x, 4), 'y' => round($y, 4)];
            }
        }
    } elseif ($type === 'swipe') {
        if (
            isset($data['x1'], $data['y1'], $data['x2'], $data['y2']) &&
            is_numeric($data['x1']) && is_numeric($data['y1']) &&
            is_numeric($data['x2']) && is_numeric($data['y2'])
        ) {
            $x1 = (float)$data['x1'];
            $y1 = (float)$data['y1'];
            $x2 = (float)$data['x2'];
            $y2 = (float)$data['y2'];
            if (
                $x1 >= 0.0 && $x1 <= 1.0 && $y1 >= 0.0 && $y1 <= 1.0 &&
                $x2 >= 0.0 && $x2 <= 1.0 && $y2 >= 0.0 && $y2 <= 1.0
            ) {
                $validated = [
                    'type' => 'swipe',
                    'x1' => round($x1, 4),
                    'y1' => round($y1, 4),
                    'x2' => round($x2, 4),
                    'y2' => round($y2, 4)
                ];
            }
        }
    } elseif ($type === 'back' || $type === 'home' || $type === 'recents') {
        $validated = ['type' => $type];
    }

    if ($validated === null) {
        http_response_code(400);
        echo json_encode(['error' => 'invalid_command']);
        exit;
    }

    $fp = @fopen($cmdsFile, 'c+');
    if (!$fp) {
        http_response_code(500);
        echo json_encode(['error' => 'queue_open_failed']);
        exit;
    }
    flock($fp, LOCK_EX);
    $contents = stream_get_contents($fp);
    $queue = $contents ? json_decode($contents, true) : [];
    if (!is_array($queue)) {
        $queue = [];
    }
    $queue[] = $validated;
    if (count($queue) > 15) {
        $queue = array_slice($queue, -15);
    }
    ftruncate($fp, 0);
    rewind($fp);
    fwrite($fp, json_encode(array_values($queue)));
    fflush($fp);
    flock($fp, LOCK_UN);
    fclose($fp);

    http_response_code(200);
    echo json_encode(['ok' => true, 'queued' => count($queue)]);
    exit;
}

if ($action === 'poll_commands' && $_SERVER['REQUEST_METHOD'] === 'GET') {
    header('Content-Type: application/json; charset=utf-8');
    if (file_exists($stoppedFile)) {
        echo json_encode(['commands' => []]);
        exit;
    }
    if (!file_exists($cmdsFile)) {
        echo json_encode(['commands' => []]);
        exit;
    }
    $fp = @fopen($cmdsFile, 'c+');
    if (!$fp) {
        echo json_encode(['commands' => []]);
        exit;
    }
    flock($fp, LOCK_EX);
    $contents = stream_get_contents($fp);
    $queue = $contents ? json_decode($contents, true) : [];
    if (!is_array($queue)) {
        $queue = [];
    }
    ftruncate($fp, 0);
    rewind($fp);
    fwrite($fp, '[]');
    fflush($fp);
    flock($fp, LOCK_UN);
    fclose($fp);

    echo json_encode(['commands' => array_values($queue)]);
    exit;
}

http_response_code(400);
header('Content-Type: application/json; charset=utf-8');
echo json_encode(['error' => 'unsupported_action']);
