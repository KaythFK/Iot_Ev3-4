<?php
require 'config.php';

$datos = entrada();
validarDispositivo($datos);

$codigo = strtoupper(preg_replace('/[^0-9A-Fa-f]/', '', $datos['uid'] ?? ''));
if ($codigo === '') {
    error('UID vacío');
}

$pdo = conexion();
$st = $pdo->prepare(
    'SELECT s.id_sensor, s.estado, s.id_usuario, u.nombre, u.estado AS estado_usuario
     FROM sensores s
     JOIN usuarios u ON u.id_usuario = s.id_usuario
     WHERE s.codigo_sensor = ?'
);
$st->execute([$codigo]);
$sensor = $st->fetch();

if (!$sensor) {
    $motivo = 'Sensor no registrado';
} elseif ($sensor['estado'] !== 'ACTIVO') {
    $motivo = 'Sensor ' . strtolower($sensor['estado']);
} elseif ($sensor['estado_usuario'] !== 'ACTIVO') {
    $motivo = 'Usuario ' . strtolower($sensor['estado_usuario']);
} else {
    $motivo = '';
}
$permitido = $motivo === '';

$idEvento = registrarEvento(
    $pdo,
    $sensor['id_sensor'] ?? null,
    $sensor['id_usuario'] ?? null,
    $codigo,
    $permitido ? 'ACCESO_VALIDO' : 'ACCESO_RECHAZADO',
    $permitido ? 'PERMITIDO' : 'DENEGADO'
);

if ($permitido) {
    $pdo->exec("UPDATE barrera SET estado = 'ABIERTA', comando = 'NINGUNO' WHERE id_barrera = 1");
}

responder([
    'ok' => true,
    'acceso' => $permitido,
    'id_evento' => $idEvento,
    'nombre' => $sensor['nombre'] ?? 'Desconocido',
    'motivo' => $permitido ? 'Acceso permitido' : $motivo,
]);
