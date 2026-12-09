<?php
const DB_HOST = '127.0.0.1';
const DB_NAME = 'penka';
const DB_USER = 'acceso';
const DB_PASS = 'clave123';

header('Content-Type: application/json; charset=utf-8');
date_default_timezone_set('America/Santiago');

function fail(string $mensaje): void {
    echo json_encode(['ok' => false, 'mensaje' => $mensaje], JSON_UNESCAPED_UNICODE);
    exit;
}

function responder(array $datos): void {
    $datos['ok'] = true;
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

function campo(string $nombre): string {
    return trim((string) ($_POST[$nombre] ?? ''));
}

function emailValido(string $email): bool {
    return (bool) filter_var($email, FILTER_VALIDATE_EMAIL);
}

function claveRobusta(string $clave): bool {
    return strlen($clave) >= 8
        && preg_match('/[a-z]/', $clave)
        && preg_match('/[A-Z]/', $clave)
        && preg_match('/[0-9]/', $clave)
        && preg_match('/[^A-Za-z0-9]/', $clave);
}

try {
    $pdo = new PDO(
        'mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4',
        DB_USER,
        DB_PASS,
        [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]
    );
    prepararTablas($pdo);
} catch (Throwable $e) {
    fail('No se pudo conectar a la base penka. ' . $e->getMessage());
}

$accion = campo('accion');

try {
    switch ($accion) {
        case 'register':
            registrar($pdo);
            break;
        case 'login':
            login($pdo);
            break;
        case 'list':
            listar($pdo);
            break;
        case 'update':
            actualizar($pdo);
            break;
        case 'delete':
            eliminar($pdo);
            break;
        case 'recover_request':
            pedirCodigo($pdo);
            break;
        case 'recover_verify':
            verificarCodigo($pdo);
            break;
        case 'recover_reset':
            nuevaClave($pdo);
            break;
        default:
            fail('Acción no reconocida.');
    }
} catch (Throwable $e) {
    fail('Error al procesar la solicitud: ' . $e->getMessage());
}

function prepararTablas(PDO $pdo): void {
    $pdo->exec("CREATE TABLE IF NOT EXISTS usuarios (
        id INT AUTO_INCREMENT PRIMARY KEY,
        nombre VARCHAR(80) NOT NULL,
        apellidos VARCHAR(80) NOT NULL,
        email VARCHAR(160) NOT NULL UNIQUE,
        clave VARCHAR(255) NOT NULL,
        rol VARCHAR(20) NOT NULL DEFAULT 'ADMIN',
        id_departamento INT NULL,
        creado DATETIME NOT NULL
    )");
    $pdo->exec("CREATE TABLE IF NOT EXISTS recuperaciones (
        id INT AUTO_INCREMENT PRIMARY KEY,
        email VARCHAR(160) NOT NULL,
        codigo CHAR(5) NOT NULL,
        expira DATETIME NOT NULL,
        verificado TINYINT NOT NULL DEFAULT 0,
        usado TINYINT NOT NULL DEFAULT 0
    )");
    foreach ([
        'nombre' => 'VARCHAR(80) NOT NULL',
        'apellidos' => 'VARCHAR(80) NOT NULL',
        'email' => 'VARCHAR(160) NULL',
        'clave' => 'VARCHAR(255) NOT NULL',
        'rol' => "VARCHAR(20) NOT NULL DEFAULT 'ADMIN'",
        'id_departamento' => 'INT NULL',
        'creado' => 'DATETIME NULL',
    ] as $columna => $definicion) {
        asegurarColumna($pdo, 'usuarios', $columna, $definicion);
    }
}

function asegurarColumna(PDO $pdo, string $tabla, string $columna, string $definicion): void {
    $st = $pdo->prepare('SELECT COUNT(*) FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?');
    $st->execute([$tabla, $columna]);
    if ((int) $st->fetchColumn() === 0) {
        $pdo->exec("ALTER TABLE `$tabla` ADD COLUMN `$columna` $definicion");
    }
}

function filaUsuario(array $fila): array {
    return [
        'id' => (int) $fila['id'],
        'id_usuario' => (int) $fila['id'],
        'nombre' => $fila['nombre'],
        'apellidos' => $fila['apellidos'],
        'email' => $fila['email'],
        'rol' => $fila['rol'] ?: 'ADMIN',
        'id_departamento' => $fila['id_departamento'] !== null ? (int) $fila['id_departamento'] : 0,
    ];
}

function buscarPorEmail(PDO $pdo, string $email): ?array {
    $st = $pdo->prepare('SELECT id, nombre, apellidos, email, clave, rol, id_departamento
        FROM usuarios WHERE email = ?');
    $st->execute([$email]);
    $fila = $st->fetch(PDO::FETCH_ASSOC);
    return $fila ?: null;
}

function registrar(PDO $pdo): void {
    $nombre = campo('nombre');
    $apellidos = campo('apellidos');
    $email = strtolower(campo('email'));
    $clave = (string) ($_POST['clave'] ?? '');
    if ($nombre === '' || $apellidos === '' || $email === '' || $clave === '') {
        fail('Todos los campos son obligatorios.');
    }
    if (!emailValido($email)) {
        fail('Ingresa un correo electrónico con un formato válido.');
    }
    if (!claveRobusta($clave)) {
        fail('La contraseña debe tener mínimo 8 caracteres e incluir mayúscula, minúscula, número y carácter especial.');
    }
    if (buscarPorEmail($pdo, $email)) {
        fail('Ese correo ya está registrado.');
    }
    $cuantos = (int) $pdo->query('SELECT COUNT(*) FROM usuarios')->fetchColumn();
    $rol = $cuantos === 0 ? 'ADMIN' : 'OPERADOR';
    $st = $pdo->prepare('INSERT INTO usuarios (nombre, apellidos, email, clave, rol, creado)
        VALUES (?, ?, ?, ?, ?, NOW())');
    $st->execute([$nombre, $apellidos, $email, password_hash($clave, PASSWORD_DEFAULT), $rol]);
    responder(['mensaje' => 'Usuario registrado correctamente.', 'rol' => $rol]);
}

function login(PDO $pdo): void {
    $email = strtolower(campo('email'));
    $clave = (string) ($_POST['clave'] ?? '');
    $fila = buscarPorEmail($pdo, $email);
    if (!$fila || !password_verify($clave, (string) $fila['clave'])) {
        fail('Correo o contraseña incorrectos.');
    }
    responder(['usuario' => filaUsuario($fila)]);
}

function listar(PDO $pdo): void {
    $filas = $pdo->query('SELECT id, nombre, apellidos, email, rol, id_departamento
        FROM usuarios ORDER BY apellidos, nombre')->fetchAll(PDO::FETCH_ASSOC);
    $usuarios = [];
    foreach ($filas as $fila) {
        $usuarios[] = filaUsuario($fila);
    }
    responder(['usuarios' => $usuarios]);
}

function actualizar(PDO $pdo): void {
    $id = (int) campo('id');
    $nombre = campo('nombre');
    $apellidos = campo('apellidos');
    $email = strtolower(campo('email'));
    if ($id <= 0 || $nombre === '' || $apellidos === '' || $email === '') {
        fail('Nombres, apellidos y email son obligatorios.');
    }
    if (!emailValido($email)) {
        fail('Ingresa un correo electrónico con un formato válido.');
    }
    $otro = $pdo->prepare('SELECT id FROM usuarios WHERE email = ? AND id <> ?');
    $otro->execute([$email, $id]);
    if ($otro->fetch()) {
        fail('Ese correo ya está registrado.');
    }
    $st = $pdo->prepare('UPDATE usuarios SET nombre = ?, apellidos = ?, email = ? WHERE id = ?');
    $st->execute([$nombre, $apellidos, $email, $id]);
    if ($st->rowCount() === 0) {
        $existe = $pdo->prepare('SELECT id FROM usuarios WHERE id = ?');
        $existe->execute([$id]);
        if (!$existe->fetch()) {
            fail('No se encontró el usuario seleccionado.');
        }
    }
    responder(['mensaje' => 'Usuario modificado correctamente.']);
}

function eliminar(PDO $pdo): void {
    $id = (int) campo('id');
    if ($id <= 0) {
        fail('No se encontró el usuario seleccionado.');
    }
    try {
        $pdo->prepare("UPDATE sensores SET estado = 'BLOQUEADO' WHERE id_usuario = ? AND estado = 'ACTIVO'")->execute([$id]);
    } catch (Throwable $e) {
    }
    $st = $pdo->prepare('DELETE FROM usuarios WHERE id = ?');
    $st->execute([$id]);
    if ($st->rowCount() === 0) {
        fail('No se encontró el usuario seleccionado.');
    }
    responder(['mensaje' => 'Usuario eliminado correctamente.']);
}

function pedirCodigo(PDO $pdo): void {
    $email = strtolower(campo('email'));
    if (!emailValido($email) || !buscarPorEmail($pdo, $email)) {
        fail('No hay una cuenta registrada con ese correo.');
    }
    $codigo = str_pad((string) random_int(0, 99999), 5, '0', STR_PAD_LEFT);
    $pdo->prepare('UPDATE recuperaciones SET usado = 1 WHERE email = ? AND usado = 0')->execute([$email]);
    $st = $pdo->prepare('INSERT INTO recuperaciones (email, codigo, expira, verificado, usado)
        VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 90 SECOND), 0, 0)');
    $st->execute([$email, $codigo]);
    responder([
        'mensaje' => 'Tu código es ' . $codigo . '.',
        'codigo' => $codigo,
    ]);
}

function verificarCodigo(PDO $pdo): void {
    $email = strtolower(campo('email'));
    $codigo = campo('codigo');
    $st = $pdo->prepare('SELECT id FROM recuperaciones
        WHERE email = ? AND codigo = ? AND usado = 0 AND expira >= NOW()
        ORDER BY id DESC LIMIT 1');
    $st->execute([$email, $codigo]);
    $id = $st->fetchColumn();
    if (!$id) {
        fail('Código incorrecto o vencido.');
    }
    $pdo->prepare('UPDATE recuperaciones
        SET verificado = 1, expira = DATE_ADD(NOW(), INTERVAL 10 MINUTE)
        WHERE id = ?')->execute([(int) $id]);
    responder(['mensaje' => 'Código correcto.']);
}

function nuevaClave(PDO $pdo): void {
    $email = strtolower(campo('email'));
    $clave = (string) ($_POST['clave'] ?? '');
    if (!claveRobusta($clave)) {
        fail('La contraseña debe tener mínimo 8 caracteres e incluir mayúscula, minúscula, número y carácter especial.');
    }
    $st = $pdo->prepare('SELECT id FROM recuperaciones
        WHERE email = ? AND verificado = 1 AND usado = 0 AND expira >= NOW()
        ORDER BY id DESC LIMIT 1');
    $st->execute([$email]);
    $id = $st->fetchColumn();
    if (!$id) {
        fail('Primero verifica el código de recuperación.');
    }
    $upd = $pdo->prepare('UPDATE usuarios SET clave = ? WHERE email = ?');
    $upd->execute([password_hash($clave, PASSWORD_DEFAULT), $email]);
    if ($upd->rowCount() === 0 && !buscarPorEmail($pdo, $email)) {
        fail('No hay una cuenta registrada con ese correo.');
    }
    $pdo->prepare('UPDATE recuperaciones SET usado = 1 WHERE id = ?')->execute([(int) $id]);
    responder(['mensaje' => 'Tu contraseña fue actualizada correctamente.']);
}
