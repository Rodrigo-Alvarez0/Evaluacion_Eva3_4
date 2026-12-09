# API MySQL para EC2

`phpMyAdmin` administra la base de datos; la aplicación Android no se conecta directamente a MySQL. Android llama a `api.php` y PHP usa MySQLi en la instancia EC2.

## Publicación

1. En phpMyAdmin, importar `schema.sql`.
2. Crear un usuario MySQL para la API y darle permisos solo sobre `evaluacion_penka`:

```sql
CREATE USER 'evaluacion_api'@'localhost' IDENTIFIED BY 'UNA_PASSWORD_LARGA';
GRANT SELECT, INSERT, UPDATE ON evaluacion_penka.* TO 'evaluacion_api'@'localhost';
FLUSH PRIVILEGES;
```

3. Copiar `api.php` al directorio público de Apache, por ejemplo `/var/www/html/api.php`.
4. Reemplazar `CAMBIAR_PASSWORD` en `api.php` por la contraseña creada.
5. Probar desde el navegador o Postman que Apache responda y revisar los errores en `/var/log/httpd/error_log`.
6. En `ApiConfig.kt`, cambiar `TU_IP_ELASTICA_EC2` por la IP elástica real:

```kotlin
const val BASE_URL = "http://54.000.000.000/api.php"
```

Para producción, usar HTTPS y quitar `android:usesCleartextTraffic="true"` del manifest.