<?php
date_default_timezone_set('America/Santiago');
header('Content-Type: application/json; charset=utf-8');

if (!file_exists(__DIR__ . '/credenciales.php')) {
    http_response_code(500);
    echo json_encode(['ok' => false, 'mensaje' => 'Falta api/credenciales.php (copiar desde credenciales.ejemplo.php)']);
    exit;
}
require __DIR__ . '/credenciales.php';

function responder($datos, $codigo = 200)
{
    http_response_code($codigo);
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

function error($mensaje, $codigo = 400)
{
    responder(['ok' => false, 'mensaje' => $mensaje], $codigo);
}

function entrada()
{
    $json = json_decode(file_get_contents('php://input'), true);
    return array_merge($_GET, $_POST, is_array($json) ? $json : []);
}

function conexion()
{
    try {
        return new PDO(
            'mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4',
            DB_USER,
            DB_PASS,
            [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]
        );
    } catch (PDOException $e) {
        error('No se pudo conectar a la base de datos', 500);
    }
}

function ahora()
{
    return date('Y-m-d H:i:s');
}

function usuarioActivo($pdo, $idUsuario)
{
    $st = $pdo->prepare(
        "SELECT u.*, (a.id_usuario IS NOT NULL) AS es_admin
         FROM usuarios u
         LEFT JOIN administradores a ON a.id_usuario = u.id_usuario
         WHERE u.id_usuario = ? AND u.estado = 'ACTIVO'"
    );
    $st->execute([(int)$idUsuario]);
    $usuario = $st->fetch();
    if (!$usuario) {
        error('Usuario no válido o inactivo', 403);
    }
    return $usuario;
}

function adminActivo($pdo, $idAdmin)
{
    $usuario = usuarioActivo($pdo, $idAdmin);
    if (!$usuario['es_admin']) {
        error('Solo el administrador del departamento puede hacer esto', 403);
    }
    return $usuario;
}

function validarDispositivo($datos)
{
    if (($datos['clave'] ?? '') !== CLAVE_DISPOSITIVO) {
        error('Dispositivo no autorizado', 401);
    }
}

function registrarEvento($pdo, $idSensor, $idUsuario, $codigo, $tipo, $resultado)
{
    $st = $pdo->prepare(
        'INSERT INTO eventos_acceso (id_sensor, id_usuario, codigo_leido, tipo_evento, fecha_hora, resultado)
         VALUES (?, ?, ?, ?, ?, ?)'
    );
    $st->execute([$idSensor, $idUsuario, $codigo, $tipo, ahora(), $resultado]);
    return (int)$pdo->lastInsertId();
}
