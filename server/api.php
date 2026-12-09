<?php
declare(strict_types=1);

header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

function respuesta(bool $ok, string $mensaje = '', array $extra = []): never {
    echo json_encode(array_merge(['ok' => $ok, 'mensaje' => $mensaje], $extra), JSON_UNESCAPED_UNICODE);
    exit;
}

// Mantener estas credenciales solo en el servidor EC2, nunca en la APK.
$db = new mysqli('127.0.0.1', 'evaluacion_api', 'FARENHEITH2021', 'evaluacion_penka');
if ($db->connect_errno) respuesta(false, 'No fue posible conectar con MySQL.');
$db->set_charset('utf8mb4');

$accion = $_POST['accion'] ?? $_GET['accion'] ?? '';

if ($accion === 'recover_request') {
    $email = trim($_POST['email'] ?? '');
    $stmt = $db->prepare('SELECT id FROM usuarios WHERE email = ? LIMIT 1');
    $stmt->bind_param('s', $email);
    $stmt->execute();
    $usuario = $stmt->get_result()->fetch_assoc();
    if (!$usuario) respuesta(false, 'No existe una cuenta con ese correo.');

    $codigo = (string)random_int(10000, 99999);
    $stmt = $db->prepare('UPDATE usuarios SET estado = 0, codigo_recuperacion = ?, recuperacion_expira = DATE_ADD(NOW(), INTERVAL 1 MINUTE), recuperacion_verificada = 0 WHERE id = ?');
    $id = (int)$usuario['id'];
    $stmt->bind_param('si', $codigo, $id);
    if (!$stmt->execute()) respuesta(false, 'No se pudo iniciar la recuperación.');

    $autoload = __DIR__ . '/PHPMailer/src/PHPMailer.php';
    if (!is_file($autoload)) {
        $db->query("UPDATE usuarios SET estado = 1, codigo_recuperacion = NULL, recuperacion_expira = NULL WHERE id = $id");
        respuesta(false, 'PHPMailer no está instalado en el servidor.');
    }
    require_once __DIR__ . '/PHPMailer/src/Exception.php';
    require_once __DIR__ . '/PHPMailer/src/PHPMailer.php';
    require_once __DIR__ . '/PHPMailer/src/SMTP.php';
    $mail = new PHPMailer\PHPMailer\PHPMailer(true);
    try {
        $mail->isSMTP();
        $mail->Host = 'smtp.gmail.com';
        $mail->SMTPAuth = true;
        $mail->Username = 'jvvntc@gmail.com';
        $mail->Password = 'vikx rkda sfmc snvj';
        $mail->SMTPSecure = PHPMailer\PHPMailer\PHPMailer::ENCRYPTION_STARTTLS;
        $mail->Port = 587;
        $mail->setFrom('jvvntc@gmail.com', 'Evaluacion Penka');
        $mail->addAddress($email);
        $mail->isHTML(true);
        $mail->CharSet = 'UTF-8';
        $mail->Subject = 'Código de recuperación';
        $mail->Body = '<h2>Código de recuperación</h2><p>Tu código es:</p><h1>' . $codigo . '</h1><p>Vence en un minuto.</p>';
        $mail->send();
    } catch (Exception $error) {
        $db->query("UPDATE usuarios SET estado = 1, codigo_recuperacion = NULL, recuperacion_expira = NULL WHERE id = $id");
        respuesta(false, 'No se pudo enviar el correo de recuperación.');
    }
    respuesta(true, 'Código enviado.');
}

if ($accion === 'recover_verify') {
    $email = trim($_POST['email'] ?? '');
    $codigo = trim($_POST['codigo'] ?? '');
    $stmt = $db->prepare('SELECT id FROM usuarios WHERE email = ? AND codigo_recuperacion = ? AND recuperacion_expira > NOW() LIMIT 1');
    $stmt->bind_param('ss', $email, $codigo);
    $stmt->execute();
    $usuario = $stmt->get_result()->fetch_assoc();
    if (!$usuario) respuesta(false, 'El código es incorrecto o ya venció.');
    $id = (int)$usuario['id'];
    $stmt = $db->prepare('UPDATE usuarios SET recuperacion_verificada = 1 WHERE id = ?');
    $stmt->bind_param('i', $id);
    $stmt->execute();
    respuesta(true, 'Código verificado.');
}

if ($accion === 'recover_reset') {
    $email = trim($_POST['email'] ?? '');
    $hash = password_hash($_POST['clave'] ?? '', PASSWORD_DEFAULT);
    $stmt = $db->prepare('UPDATE usuarios SET clave = ?, estado = 1, codigo_recuperacion = NULL, recuperacion_expira = NULL, recuperacion_verificada = 0 WHERE email = ? AND recuperacion_verificada = 1');
    $stmt->bind_param('ss', $hash, $email);
    if (!$stmt->execute() || $stmt->affected_rows !== 1) respuesta(false, 'Debes verificar primero el código.');
    respuesta(true, 'Contraseña actualizada.');
}

if ($accion === 'login') {
    $stmt = $db->prepare('SELECT id, clave, estado FROM usuarios WHERE email = ? LIMIT 1');
    $stmt->bind_param('s', $_POST['email']);
    $stmt->execute();
    $usuario = $stmt->get_result()->fetch_assoc();
    if (!$usuario || (int)$usuario['estado'] !== 1 || !password_verify($_POST['clave'], $usuario['clave'])) {
        respuesta(false, 'Correo, contraseña o estado de cuenta no válido.');
    }
    respuesta(true, 'Inicio de sesión correcto.', ['id' => (int)$usuario['id']]);
}

if ($accion === 'register') {
    $stmt = $db->prepare('SELECT id FROM usuarios WHERE email = ? LIMIT 1');
    $stmt->bind_param('s', $_POST['email']);
    $stmt->execute();
    if ($stmt->get_result()->num_rows > 0) respuesta(false, 'El correo ya está registrado.');
    $hash = password_hash($_POST['clave'], PASSWORD_DEFAULT);
    $stmt = $db->prepare('INSERT INTO usuarios (nombre, apellidos, email, clave) VALUES (?, ?, ?, ?)');
    $stmt->bind_param('ssss', $_POST['nombre'], $_POST['apellidos'], $_POST['email'], $hash);
    if (!$stmt->execute()) respuesta(false, 'No se pudo registrar el usuario.');
    respuesta(true, 'Usuario registrado correctamente.');
}

if ($accion === 'list') {
    $resultado = $db->query('SELECT id, nombre, apellidos, email FROM usuarios WHERE estado = 1 ORDER BY apellidos, nombre');
    $usuarios = [];
    while ($fila = $resultado->fetch_assoc()) {
        $usuarios[] = ['id' => (int)$fila['id'], 'nombre' => $fila['nombre'], 'apellidos' => $fila['apellidos'], 'email' => $fila['email']];
    }
    respuesta(true, '', ['usuarios' => $usuarios]);
}

if ($accion === 'update') {
    $stmt = $db->prepare('UPDATE usuarios SET nombre = ?, apellidos = ?, email = ? WHERE id = ?');
    $id = (int)$_POST['id'];
    $stmt->bind_param('sssi', $_POST['nombre'], $_POST['apellidos'], $_POST['email'], $id);
    if (!$stmt->execute()) respuesta(false, 'El correo puede estar asociado a otro usuario.');
    respuesta(true, 'Usuario actualizado correctamente.');
}

if ($accion === 'delete') {
    $stmt = $db->prepare('UPDATE usuarios SET estado = 0 WHERE id = ?');
    $id = (int)$_POST['id'];
    $stmt->bind_param('i', $id);
    if (!$stmt->execute()) respuesta(false, 'No se pudo eliminar el usuario.');
    respuesta(true, 'Usuario eliminado correctamente.');
}

respuesta(false, 'Acción no válida.');