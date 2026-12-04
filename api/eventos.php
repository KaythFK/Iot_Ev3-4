<?php
require 'config.php';

$pdo = conexion();
$datos = entrada();
$usuario = usuarioActivo($pdo, $datos['id_usuario'] ?? 0);
$desde = (int)($datos['desde_id'] ?? 0);
$limite = max(1, min(200, (int)($datos['limite'] ?? 50)));

$st = $pdo->prepare(
    "SELECT e.id_evento, e.tipo_evento, e.resultado, e.fecha_hora,
            COALESCE(s.codigo_sensor, e.codigo_leido) AS codigo,
            s.tipo AS tipo_sensor,
            COALESCE(u.nombre, 'Desconocido') AS nombre_usuario
     FROM eventos_acceso e
     LEFT JOIN sensores s ON s.id_sensor = e.id_sensor
     LEFT JOIN usuarios u ON u.id_usuario = e.id_usuario
     WHERE e.id_evento > ?
       AND (u.id_departamento = ? OR e.id_usuario IS NULL)
     ORDER BY e.id_evento DESC
     LIMIT $limite"
);
$st->execute([$desde, $usuario['id_departamento']]);

responder(['ok' => true, 'eventos' => $st->fetchAll()]);
