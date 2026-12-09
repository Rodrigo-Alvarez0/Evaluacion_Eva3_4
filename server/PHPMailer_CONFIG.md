# Configuración de PHPMailer

1. En EC2 instala o clona PHPMailer dentro de la carpeta pública:

```bash
cd /var/www/html
git clone https://github.com/PHPMailer/PHPMailer.git
```

2. En `api.php`, reemplaza `TU_CORREO_GMAIL` por la cuenta remitente y `TU_CLAVE_DE_APLICACION` por una contraseña de aplicación de Google. Nunca uses la contraseña normal de Gmail.
3. Revisa que PHP tenga habilitada la extensión `mysqli` y que el puerto saliente `587` no esté bloqueado.