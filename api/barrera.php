<?php
require 'config.php';

$pdo = conexion();
$datos = entrada();

function estadoBarrera($pdo)
{
    return $pdo->query('SELECT estado, comando, actualizado FROM barrera WHERE id_barrera = 1')->fetch();
}

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    responder(['ok' => true] + estadoBarrera($pdo));
}

$accion = $datos['accion'] ?? '';

if ($accion === 'reportar') {
    validarDispositivo($datos);
    $estado = $datos['estado'] ?? '';
    if (!in_array($estado, ['ABIERTA', 'CERRADA'], true)) {
        error('Estado no válido');
    }
    $st = $pdo->prepare("UPDATE barrera SET estado = ?, comando = 'NINGUNO' WHERE id_barrera = 1");
    $st->execute([$estado]);
    responder(['ok' => true] + estadoBarrera($pdo));
}

$usuario = usuarioActivo($pdo, $datos['id_usuario'] ?? 0);

$acciones = [
    'abrir' => ['ABRIR', 'APERTURA_APP', 'PERMITIDO'],
    'cerrar' => ['CERRAR', 'CIERRE_APP', 'PERMITIDO'],
    'permitir' => ['PERMITIR', 'APERTURA_APP', 'PERMITIDO'],
];

if ($accion === 'denegar') {
    $pdo->exec("UPDATE barrera SET comando = 'DENEGAR' WHERE id_barrera = 1");
    responder(['ok' => true, 'mensaje' => 'Acceso denegado: el aro se mantiene en rojo y la barrera no se mueve'] + estadoBarrera($pdo));
}
if (!isset($acciones[$accion])) {
    error('Acción no válida');
}

[$comando, $tipoEvento, $resultado] = $acciones[$accion];
$st = $pdo->prepare('UPDATE barrera SET comando = ? WHERE id_barrera = 1');
$st->execute([$comando]);

$idSensor = null;
$codigo = null;
if ($accion === 'permitir' && !empty($datos['id_evento'])) {
    $st = $pdo->prepare('SELECT id_sensor, codigo_leido FROM eventos_acceso WHERE id_evento = ?');
    $st->execute([(int)$datos['id_evento']]);
    if ($origen = $st->fetch()) {
        $idSensor = $origen['id_sensor'];
        $codigo = $origen['codigo_leido'];
    }
}

registrarEvento($pdo, $idSensor, (int)$usuario['id_usuario'], $codigo, $tipoEvento, $resultado);

responder(['ok' => true, 'mensaje' => 'Orden enviada a la barrera'] + estadoBarrera($pdo));
