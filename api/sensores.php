<?php
require 'config.php';

$pdo = conexion();
$datos = entrada();
$estados = ['ACTIVO', 'INACTIVO', 'PERDIDO', 'BLOQUEADO'];

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $usuario = usuarioActivo($pdo, $datos['id_usuario'] ?? 0);
    $st = $pdo->prepare(
        'SELECT s.id_sensor, s.codigo_sensor, s.tipo, s.estado, s.id_usuario, u.nombre AS nombre_usuario,
                s.fecha_alta, s.fecha_baja
         FROM sensores s
         JOIN usuarios u ON u.id_usuario = s.id_usuario
         WHERE s.id_departamento = ?
         ORDER BY s.fecha_alta DESC'
    );
    $st->execute([$usuario['id_departamento']]);
    responder(['ok' => true, 'sensores' => $st->fetchAll()]);
}

$admin = adminActivo($pdo, $datos['id_admin'] ?? 0);
$idDepto = (int)$admin['id_departamento'];
$accion = $datos['accion'] ?? '';

function sensorDelDepartamento($pdo, $idSensor, $idDepto)
{
    $st = $pdo->prepare('SELECT id_sensor FROM sensores WHERE id_sensor = ? AND id_departamento = ?');
    $st->execute([(int)$idSensor, $idDepto]);
    if (!$st->fetch()) {
        error('El sensor no pertenece a su departamento', 404);
    }
}

if ($accion === 'crear') {
    $codigo = strtoupper(preg_replace('/[^0-9A-Fa-f]/', '', $datos['codigo_sensor'] ?? ''));
    $tipo = strtoupper($datos['tipo'] ?? '');
    $estado = strtoupper($datos['estado'] ?? 'ACTIVO');
    $idDueno = (int)($datos['id_usuario'] ?? $admin['id_usuario']);

    if ($codigo === '') {
        error('Debe ingresar el código (UID) del sensor');
    }
    if (!in_array($tipo, ['LLAVERO', 'TARJETA'], true) || !in_array($estado, $estados, true)) {
        error('Tipo o estado no válido');
    }
    $st = $pdo->prepare('SELECT id_usuario FROM usuarios WHERE id_usuario = ? AND id_departamento = ?');
    $st->execute([$idDueno, $idDepto]);
    if (!$st->fetch()) {
        error('El usuario no pertenece a su departamento');
    }

    try {
        $st = $pdo->prepare(
            'INSERT INTO sensores (codigo_sensor, tipo, estado, id_departamento, id_usuario, fecha_alta, fecha_baja)
             VALUES (?, ?, ?, ?, ?, ?, ?)'
        );
        $st->execute([$codigo, $tipo, $estado, $idDepto, $idDueno, ahora(), $estado === 'ACTIVO' ? null : ahora()]);
    } catch (PDOException $e) {
        error('Ese código de sensor ya está registrado');
    }
    responder(['ok' => true, 'mensaje' => 'Sensor registrado', 'id_sensor' => (int)$pdo->lastInsertId()]);
}

if ($accion === 'estado') {
    $estado = strtoupper($datos['estado'] ?? '');
    if (!in_array($estado, $estados, true)) {
        error('Estado no válido');
    }
    sensorDelDepartamento($pdo, $datos['id_sensor'] ?? 0, $idDepto);
    $st = $pdo->prepare('UPDATE sensores SET estado = ?, fecha_baja = ? WHERE id_sensor = ?');
    $st->execute([$estado, $estado === 'ACTIVO' ? null : ahora(), (int)$datos['id_sensor']]);
    responder(['ok' => true, 'mensaje' => 'Sensor ahora ' . strtolower($estado)]);
}

if ($accion === 'eliminar') {
    sensorDelDepartamento($pdo, $datos['id_sensor'] ?? 0, $idDepto);
    $st = $pdo->prepare('DELETE FROM sensores WHERE id_sensor = ?');
    $st->execute([(int)$datos['id_sensor']]);
    responder(['ok' => true, 'mensaje' => 'Sensor eliminado']);
}

error('Acción no válida');
