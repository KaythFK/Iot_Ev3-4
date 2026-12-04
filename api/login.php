<?php
require 'config.php';

$datos = entrada();
$email = trim($datos['email'] ?? '');
$password = $datos['password'] ?? '';

if ($email === '' || $password === '') {
    error('Debe ingresar email y contraseña');
}

$pdo = conexion();
$st = $pdo->prepare(
    "SELECT u.id_usuario, u.nombre, u.email, u.password_hash, u.estado, u.id_departamento,
            d.torre, d.numero, (a.id_usuario IS NOT NULL) AS es_admin
     FROM usuarios u
     JOIN departamentos d ON d.id_departamento = u.id_departamento
     LEFT JOIN administradores a ON a.id_usuario = u.id_usuario
     WHERE u.email = ?"
);
$st->execute([$email]);
$usuario = $st->fetch();

if (!$usuario || !password_verify($password, $usuario['password_hash'])) {
    error('Credenciales incorrectas', 401);
}
if ($usuario['estado'] !== 'ACTIVO') {
    error('Usuario ' . strtolower($usuario['estado']), 403);
}

responder([
    'ok' => true,
    'usuario' => [
        'id_usuario' => (int)$usuario['id_usuario'],
        'nombre' => $usuario['nombre'],
        'email' => $usuario['email'],
        'id_departamento' => (int)$usuario['id_departamento'],
        'departamento' => 'Torre ' . $usuario['torre'] . ' - ' . $usuario['numero'],
        'rol' => $usuario['es_admin'] ? 'ADMINISTRADOR' : 'OPERADOR',
    ],
]);
