<?php
require 'config.php';

$pdo = conexion();
$datos = entrada();

if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $usuario = usuarioActivo($pdo, $datos['id_usuario'] ?? 0);
    $st = $pdo->prepare(
        "SELECT u.id_usuario, u.nombre, u.email, u.estado,
                IF(a.id_usuario IS NULL, 'OPERADOR', 'ADMINISTRADOR') AS rol,
                (SELECT COUNT(*) FROM sensores s WHERE s.id_usuario = u.id_usuario) AS sensores
         FROM usuarios u
         LEFT JOIN administradores a ON a.id_usuario = u.id_usuario
         WHERE u.id_departamento = ?
         ORDER BY rol, u.nombre"
    );
    $st->execute([$usuario['id_departamento']]);
    responder(['ok' => true, 'usuarios' => $st->fetchAll()]);
}

$admin = adminActivo($pdo, $datos['id_admin'] ?? 0);
$idDepto = (int)$admin['id_departamento'];
$accion = $datos['accion'] ?? '';

function usuarioDelDepartamento($pdo, $idUsuario, $idDepto)
{
    $st = $pdo->prepare('SELECT * FROM usuarios WHERE id_usuario = ? AND id_departamento = ?');
    $st->execute([(int)$idUsuario, $idDepto]);
    $usuario = $st->fetch();
    if (!$usuario) {
        error('El usuario no pertenece a su departamento', 404);
    }
    return $usuario;
}

function validarDatos($nombre, $email)
{
    if ($nombre === '' || !filter_var($email, FILTER_VALIDATE_EMAIL)) {
        error('Nombre o email no válido');
    }
}

if ($accion === 'crear') {
    $nombre = trim($datos['nombre'] ?? '');
    $email = trim($datos['email'] ?? '');
    $password = $datos['password'] ?? '';
    validarDatos($nombre, $email);
    if (strlen($password) < 6) {
        error('La contraseña debe tener al menos 6 caracteres');
    }
    try {
        $st = $pdo->prepare(
            "INSERT INTO usuarios (id_departamento, nombre, email, password_hash, estado) VALUES (?, ?, ?, ?, 'ACTIVO')"
        );
        $st->execute([$idDepto, $nombre, $email, password_hash($password, PASSWORD_BCRYPT)]);
    } catch (PDOException $e) {
        error('Ese email ya está registrado');
    }
    responder(['ok' => true, 'mensaje' => 'Usuario creado', 'id_usuario' => (int)$pdo->lastInsertId()]);
}

if ($accion === 'modificar') {
    $objetivo = usuarioDelDepartamento($pdo, $datos['id_usuario'] ?? 0, $idDepto);
    $nombre = trim($datos['nombre'] ?? $objetivo['nombre']);
    $email = trim($datos['email'] ?? $objetivo['email']);
    $estado = strtoupper($datos['estado'] ?? $objetivo['estado']);
    $password = $datos['password'] ?? '';
    validarDatos($nombre, $email);
    if (!in_array($estado, ['ACTIVO', 'INACTIVO', 'BLOQUEADO'], true)) {
        error('Estado no válido');
    }
    if ($objetivo['id_usuario'] == $admin['id_usuario'] && $estado !== 'ACTIVO') {
        error('El administrador no puede desactivarse a sí mismo');
    }
    if ($password !== '' && strlen($password) < 6) {
        error('La contraseña debe tener al menos 6 caracteres');
    }
    try {
        $st = $pdo->prepare('UPDATE usuarios SET nombre = ?, email = ?, estado = ? WHERE id_usuario = ?');
        $st->execute([$nombre, $email, $estado, $objetivo['id_usuario']]);
        if ($password !== '') {
            $st = $pdo->prepare('UPDATE usuarios SET password_hash = ? WHERE id_usuario = ?');
            $st->execute([password_hash($password, PASSWORD_BCRYPT), $objetivo['id_usuario']]);
        }
    } catch (PDOException $e) {
        error('Ese email ya está registrado');
    }
    responder(['ok' => true, 'mensaje' => 'Usuario modificado']);
}

if ($accion === 'eliminar') {
    $objetivo = usuarioDelDepartamento($pdo, $datos['id_usuario'] ?? 0, $idDepto);
    if ($objetivo['id_usuario'] == $admin['id_usuario']) {
        error('El administrador no puede eliminarse a sí mismo');
    }
    $pdo->beginTransaction();
    $pdo->prepare('DELETE FROM sensores WHERE id_usuario = ?')->execute([$objetivo['id_usuario']]);
    $pdo->prepare('DELETE FROM usuarios WHERE id_usuario = ?')->execute([$objetivo['id_usuario']]);
    $pdo->commit();
    responder(['ok' => true, 'mensaje' => 'Usuario y sus sensores eliminados']);
}

error('Acción no válida');
