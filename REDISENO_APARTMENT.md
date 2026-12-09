# Rediseño visual Apartment

Referencia: `app/src/main/res/drawable/logo.jpg` (original conservado). Colores dominantes medidos: oliva #A1A417 y grafito #4D4D4D. El tema utiliza oliva oscuro #62670D para acciones con texto blanco y superficies claras. Se mantienen colores semánticos de éxito, alerta y error.

- Formularios desplazables, campos con etiquetas y botones nativos; navegación y créditos actualizados.
- Logotipo recortado proporcionalmente y optimizado para la interfaz; iconos de inicio por densidad y pantalla splash actualizados.
- Control ESP32/RFID, sensores y registros con paneles claros y estados legibles. Acciones de sensores distribuidas en dos filas.
- Se conserva el modo claro incluso cuando el dispositivo está en modo oscuro para mantener coherencia de contraste.
- Se mantiene el identificador de aplicación, API, servidor PHP, firmware y lógica de permisos. Los únicos archivos Kotlin modificados son MenuPrincipal (tipo de vista de los tres botones, conservando sus callbacks) y datossensores (colores de estado).
- La actividad Menu estaba vacía y sigue sin funcionalidad nueva; se aplica el fondo corporativo.

## Verificación
Se comprobaron los XML, referencias a identificadores desde Kotlin y recursos de marca. No se compiló ni se ejecutó en emulador: el entorno no cuenta con Android SDK. Abrir el proyecto en Android Studio, sincronizar Gradle y ejecutar `gradlew.bat assembleDebug` (Windows) o `./gradlew assembleDebug` (Linux/macOS). Verificar inicio, registro, recuperación, navegación, listado y modificación, acciones de barrera y roles con el servidor y ESP32 originales.

El ZIP omite cachés, compilaciones previas, configuración local del SDK y archivos de sesión del IDE. No incluye un APK actualizado. La configuración Gradle original se conserva (incluido compileSdk 37).
