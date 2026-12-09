<?php
/**
 * API del módulo ESP32 para el control de acceso RFID.
 * Subir este archivo a la raíz web de la instancia EC2, junto a api.php.
 * La app lo llama en ApiConfig.ESP32_URL y el sketch usa la misma URL.
 *
 * MariaDB. Si CREATE DATABASE falla, DB_NAME es la base que ya usa api.php.
 * DB_USER y DB_PASS son los mismos de esa base.
 */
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

function normalizarCodigo(string $codigo): string {
    return strtoupper(preg_replace('/[^A-Fa-f0-9]/', '', $codigo) ?? '');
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
    fail('No se pudo conectar a MySQL. Revisa DB_NAME, DB_USER y DB_PASS en acceso.php. ' . $e->getMessage());
}

$accion = $_POST['accion'] ?? '';

try {
    switch ($accion) {
        case 'panel_acceso':
            panel($pdo);
            break;
        case 'registrar_sensor':
            registrarSensor($pdo);
            break;
        case 'cambiar_estado_sensor':
            cambiarEstado($pdo);
            break;
        case 'comando_esp32':
            comandoApp($pdo);
            break;
        case 'validar_rfid':
            validarRfid($pdo);
            break;
        case 'comando_pendiente':
            comandoPendiente($pdo);
            break;
        case 'reportar_estado':
            reportarEstado($pdo);
            break;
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
    $pdo->exec("CREATE TABLE IF NOT EXISTS sensores (
        id_sensor INT AUTO_INCREMENT PRIMARY KEY,
        codigo_sensor VARCHAR(64) NOT NULL UNIQUE,
        estado ENUM('ACTIVO','INACTIVO','PERDIDO','BLOQUEADO') NOT NULL,
        id_usuario INT NULL,
        id_departamento INT NULL,
        tipo ENUM('Llavero','Tarjeta') NOT NULL,
        fecha_alta DATETIME NOT NULL,
        fecha_baja DATETIME NULL
    )");
    $pdo->exec("CREATE TABLE IF NOT EXISTS eventos_acceso (
        id_evento INT AUTO_INCREMENT PRIMARY KEY,
        id_sensor INT NULL,
        id_usuario INT NULL,
        codigo_sensor VARCHAR(64) NULL,
        nombre VARCHAR(160) NULL,
        tipo_evento VARCHAR(40) NOT NULL,
        fecha_hora DATETIME NOT NULL,
        resultado VARCHAR(20) NOT NULL
    )");
    $pdo->exec("CREATE TABLE IF NOT EXISTS comandos_esp32 (
        id_comando INT AUTO_INCREMENT PRIMARY KEY,
        comando VARCHAR(20) NOT NULL,
        id_evento INT NULL,
        id_usuario INT NULL,
        estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
        fecha_hora DATETIME NOT NULL
    )");
    $pdo->exec("CREATE TABLE IF NOT EXISTS estado_barrera (
        id INT PRIMARY KEY,
        estado VARCHAR(20) NOT NULL,
        actualizado DATETIME NOT NULL
    )");
    $pdo->exec("INSERT INTO estado_barrera (id, estado, actualizado)
        VALUES (1, 'CERRADA', NOW())
        ON DUPLICATE KEY UPDATE id = id");
    prepararUsuarios($pdo);
}

function esOperador(PDO $pdo, int $idUsuario): bool {
    if ($idUsuario <= 0) {
        return false;
    }
    try {
        $st = $pdo->prepare('SELECT rol FROM usuarios WHERE id = ?');
        $st->execute([$idUsuario]);
        return strtoupper(trim((string) $st->fetchColumn())) === 'OPERADOR';
    } catch (Throwable $e) {
        return false;
    }
}

function nombreDe(PDO $pdo, $idUsuario): string {
    $id = (int) $idUsuario;
    if ($id <= 0) {
        return 'Desconocido';
    }
    try {
        $st = $pdo->prepare("SELECT TRIM(CONCAT(COALESCE(nombre,''), ' ', COALESCE(apellidos,'')))
            FROM usuarios WHERE id = ?");
        $st->execute([$id]);
        $nombre = trim((string) $st->fetchColumn());
        return $nombre !== '' ? $nombre : 'Usuario ' . $id;
    } catch (Throwable $e) {
        return 'Usuario ' . $id;
    }
}

function insertarEvento(
    PDO $pdo,
    $idSensor,
    $idUsuario,
    ?string $codigo,
    string $nombre,
    string $tipo,
    string $resultado
): int {
    $st = $pdo->prepare('INSERT INTO eventos_acceso
        (id_sensor, id_usuario, codigo_sensor, nombre, tipo_evento, fecha_hora, resultado)
        VALUES (?, ?, ?, ?, ?, NOW(), ?)');
    $st->execute([
        $idSensor !== null ? (int) $idSensor : null,
        $idUsuario !== null ? (int) $idUsuario : null,
        $codigo,
        $nombre,
        $tipo,
        $resultado
    ]);
    return (int) $pdo->lastInsertId();
}

function actualizarBarrera(PDO $pdo, string $estado): void {
    $st = $pdo->prepare('UPDATE estado_barrera SET estado = ?, actualizado = NOW() WHERE id = 1');
    $st->execute([$estado]);
}

function encolar(PDO $pdo, string $comando, ?int $idEvento, int $idUsuario): void {
    $st = $pdo->prepare('INSERT INTO comandos_esp32 (comando, id_evento, id_usuario, estado, fecha_hora)
        VALUES (?, ?, ?, \'PENDIENTE\', NOW())');
    $st->execute([$comando, $idEvento ?: null, $idUsuario > 0 ? $idUsuario : null]);
}

function enterosEvento(array $fila): array {
    $fila['id_evento'] = (int) $fila['id_evento'];
    $fila['id_sensor'] = $fila['id_sensor'] !== null ? (int) $fila['id_sensor'] : null;
    $fila['id_usuario'] = $fila['id_usuario'] !== null ? (int) $fila['id_usuario'] : null;
    return $fila;
}

function panel(PDO $pdo): void {
    $eventos = $pdo->query('SELECT id_evento, id_sensor, id_usuario, codigo_sensor, nombre, tipo_evento, fecha_hora, resultado
        FROM eventos_acceso ORDER BY id_evento DESC LIMIT 15')->fetchAll(PDO::FETCH_ASSOC);
    $eventos = array_map('enterosEvento', $eventos);

    $sensores = $pdo->query('SELECT id_sensor, codigo_sensor, estado, tipo, id_usuario, id_departamento, fecha_alta, fecha_baja
        FROM sensores ORDER BY id_sensor DESC')->fetchAll(PDO::FETCH_ASSOC);
    foreach ($sensores as &$sensor) {
        $sensor['id_sensor'] = (int) $sensor['id_sensor'];
        $sensor['id_usuario'] = $sensor['id_usuario'] !== null ? (int) $sensor['id_usuario'] : null;
        $sensor['id_departamento'] = $sensor['id_departamento'] !== null ? (int) $sensor['id_departamento'] : null;
    }
    unset($sensor);

    $barrera = $pdo->query('SELECT estado FROM estado_barrera WHERE id = 1')->fetchColumn() ?: 'CERRADA';
    responder([
        'barrera' => $barrera,
        'evento_actual' => $eventos[0] ?? null,
        'eventos' => $eventos,
        'sensores' => $sensores
    ]);
}

function registrarSensor(PDO $pdo): void {
    $idUsuario = (int) ($_POST['id_usuario'] ?? 0);
    if (esOperador($pdo, $idUsuario)) {
        fail('Solo el administrador del departamento puede registrar sensores.');
    }
    $codigo = normalizarCodigo($_POST['codigo'] ?? '');
    if (strlen($codigo) < 4) {
        fail('El código del sensor es demasiado corto.');
    }
    $tipo = (($_POST['tipo'] ?? '') === 'Tarjeta') ? 'Tarjeta' : 'Llavero';
    $estado = strtoupper($_POST['estado'] ?? 'ACTIVO');
    if (!in_array($estado, ['ACTIVO', 'INACTIVO', 'PERDIDO', 'BLOQUEADO'], true)) {
        fail('Estado inicial no válido.');
    }
    $depto = (int) ($_POST['id_departamento'] ?? 0);
    $fechaBaja = $estado === 'ACTIVO' ? null : date('Y-m-d H:i:s');
    try {
        $st = $pdo->prepare('INSERT INTO sensores
            (codigo_sensor, estado, id_usuario, id_departamento, tipo, fecha_alta, fecha_baja)
            VALUES (?, ?, ?, ?, ?, NOW(), ?)');
        $st->execute([
            $codigo,
            $estado,
            $idUsuario > 0 ? $idUsuario : null,
            $depto > 0 ? $depto : null,
            $tipo,
            $fechaBaja
        ]);
    } catch (PDOException $e) {
        if ((int) $e->errorInfo[1] === 1062) {
            fail('Ese sensor ya está registrado.');
        }
        throw $e;
    }
    responder(['mensaje' => 'Sensor registrado.']);
}

function cambiarEstado(PDO $pdo): void {
    $idUsuario = (int) ($_POST['id_usuario'] ?? 0);
    if (esOperador($pdo, $idUsuario)) {
        fail('Solo el administrador puede activar o desactivar sensores.');
    }
    $id = (int) ($_POST['id_sensor'] ?? 0);
    $estado = strtoupper($_POST['estado'] ?? '');
    if (!in_array($estado, ['ACTIVO', 'INACTIVO', 'PERDIDO', 'BLOQUEADO'], true)) {
        fail('Estado no válido.');
    }
    $st = $pdo->prepare('UPDATE sensores
        SET estado = ?, fecha_baja = CASE WHEN ? = \'ACTIVO\' THEN NULL ELSE NOW() END
        WHERE id_sensor = ?');
    $st->execute([$estado, $estado, $id]);
    if ($st->rowCount() === 0) {
        $existe = $pdo->prepare('SELECT 1 FROM sensores WHERE id_sensor = ?');
        $existe->execute([$id]);
        if (!$existe->fetchColumn()) {
            fail('No se encontró el sensor.');
        }
    }
    responder(['mensaje' => 'Estado actualizado. El ESP32 usará este estado en la próxima lectura.']);
}

function comandoApp(PDO $pdo): void {
    $comando = strtoupper(trim($_POST['comando'] ?? ''));
    $idUsuario = (int) ($_POST['id_usuario'] ?? 0);
    $idEvento = (int) ($_POST['id_evento'] ?? 0);
    $mapa = [
        'ABRIR' => ['APERTURA_MANUAL', 'PERMITIDO', 'ABIERTA'],
        'CERRAR' => ['CIERRE_MANUAL', 'PERMITIDO', 'CERRADA'],
        'PERMITIR' => ['PERMITIR_APP', 'PERMITIDO', 'ABIERTA'],
        'DENEGAR' => ['DENEGAR_APP', 'DENEGADO', null]
    ];
    if (!isset($mapa[$comando])) {
        fail('Comando no reconocido.');
    }
    [$tipo, $resultado, $barrera] = $mapa[$comando];

    $codigo = null;
    $nombre = nombreDe($pdo, $idUsuario);
    $idSensor = null;
    $dueno = $idUsuario;
    if ($idEvento > 0) {
        $st = $pdo->prepare('SELECT * FROM eventos_acceso WHERE id_evento = ?');
        $st->execute([$idEvento]);
        $previo = $st->fetch(PDO::FETCH_ASSOC);
        if ($previo) {
            $codigo = $previo['codigo_sensor'];
            $nombre = $previo['nombre'] ?: $nombre;
            $idSensor = $previo['id_sensor'];
            if ($dueno <= 0 && $previo['id_usuario']) {
                $dueno = (int) $previo['id_usuario'];
            }
        }
    }

    $nuevo = insertarEvento($pdo, $idSensor, $dueno > 0 ? $dueno : null, $codigo, $nombre, $tipo, $resultado);
    encolar($pdo, $comando, $nuevo, $idUsuario);
    if ($barrera !== null) {
        actualizarBarrera($pdo, $barrera);
    }
    responder(['mensaje' => 'Orden enviada al ESP32.', 'id_evento' => $nuevo]);
}

function duenoVigente(PDO $pdo, $idUsuario): bool {
    if ($idUsuario === null || (int) $idUsuario <= 0) {
        return true;
    }
    try {
        $st = $pdo->prepare('SELECT id FROM usuarios WHERE id = ?');
        $st->execute([(int) $idUsuario]);
        return (bool) $st->fetchColumn();
    } catch (Throwable $e) {
        return true;
    }
}

function validarRfid(PDO $pdo): void {
    $codigo = normalizarCodigo($_POST['codigo'] ?? '');
    if ($codigo === '') {
        fail('Código RFID vacío.');
    }
    $st = $pdo->prepare('SELECT * FROM sensores WHERE codigo_sensor = ?');
    $st->execute([$codigo]);
    $sensor = $st->fetch(PDO::FETCH_ASSOC);

    $permitido = $sensor && $sensor['estado'] === 'ACTIVO' && duenoVigente($pdo, $sensor['id_usuario'] ?? null);
    $nombre = $sensor ? nombreDe($pdo, $sensor['id_usuario']) : 'Desconocido';
    $idSensor = $sensor['id_sensor'] ?? null;
    $idUsuario = $sensor['id_usuario'] ?? null;
    $tipoSensor = $sensor['tipo'] ?? '';

    if ($permitido) {
        insertarEvento($pdo, $idSensor, $idUsuario, $codigo, $nombre, 'ACCESO_VALIDO', 'PERMITIDO');
        actualizarBarrera($pdo, 'ABIERTA');
        responder([
            'resultado' => 'PERMITIDO',
            'nombre' => $nombre,
            'tipo' => $tipoSensor,
            'mensaje' => 'Acceso permitido'
        ]);
    }

    insertarEvento($pdo, $idSensor, $idUsuario, $codigo, $nombre, 'ACCESO_RECHAZADO', 'DENEGADO');
    responder([
        'resultado' => 'DENEGADO',
        'nombre' => $nombre,
        'tipo' => $tipoSensor,
        'mensaje' => 'Acceso denegado'
    ]);
}

function comandoPendiente(PDO $pdo): void {
    $st = $pdo->query("SELECT id_comando, comando, id_evento FROM comandos_esp32
        WHERE estado = 'PENDIENTE' ORDER BY id_comando ASC LIMIT 1");
    $cmd = $st->fetch(PDO::FETCH_ASSOC);
    if (!$cmd) {
        responder(['comando' => '']);
    }
    $upd = $pdo->prepare("UPDATE comandos_esp32 SET estado = 'EJECUTADO' WHERE id_comando = ?");
    $upd->execute([(int) $cmd['id_comando']]);
    responder([
        'comando' => $cmd['comando'],
        'id_comando' => (int) $cmd['id_comando'],
        'id_evento' => $cmd['id_evento'] !== null ? (int) $cmd['id_evento'] : null
    ]);
}

function reportarEstado(PDO $pdo): void {
    $estado = strtoupper(trim($_POST['estado'] ?? ''));
    if (!in_array($estado, ['ABIERTA', 'CERRADA'], true)) {
        fail('Estado de barrera no válido.');
    }
    actualizarBarrera($pdo, $estado);
    responder(['mensaje' => 'Estado de la barrera actualizado.']);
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

function prepararUsuarios(PDO $pdo): void {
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
