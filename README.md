# Control de acceso Condominio IoT (Evaluaciones 3 y 4)

```
NodeMCU (RFID + aro LED + servo) ──HTTP──► API PHP en EC2 ◄──HTTP── App Android (Kotlin + Volley)
                                              │
                                           MySQL
```

| Carpeta | Contenido |
|---|---|
| `db/` | `01_condominio_iot.sql` (tu base) y `02_barrera_y_datos.sql` (tabla `barrera`, columna `codigo_leido` y datos de prueba) |
| `api/` | Endpoints PHP que responden JSON |
| `arduino/control_acceso/` | Sketch del NodeMCU |
| `android/` | Proyecto Android Studio de la app (Kotlin + Volley) |
| `herramientas/` | Scripts PowerShell que generan las ilustraciones vectoriales de la app |

Las credenciales no se suben al repositorio. Cada una tiene una copia de ejemplo:

| Copiar | Como | Contiene |
|---|---|---|
| `api/credenciales.ejemplo.php` | `api/credenciales.php` | Datos de MySQL y la clave del NodeMCU |
| `arduino/control_acceso/secretos.ejemplo.h` | `arduino/control_acceso/secretos.h` | WiFi, URL de la API y la clave del NodeMCU |

La clave del NodeMCU (`CLAVE_DISPOSITIVO`) debe ser la misma en los dos archivos.

## 1. Base de datos

Importar en orden `01_condominio_iot.sql` y luego `02_barrera_y_datos.sql`.

Usuarios de prueba:

| Email | Clave | Rol |
|---|---|---|
| admin1@condominio.cl | admin123 | Administrador Torre A-101 |
| oper1@condominio.cl | oper123 | Operador Torre A-101 |
| admin2@condominio.cl | admin123 | Administrador Torre B-202 |

Los sensores de prueba (`4094CDA3`, `11223344`) se reemplazan por los UID reales que muestra el Monitor Serie del NodeMCU, o se registran desde la app.

## 2. API en AWS (Amazon Linux 2023)

```bash
sudo dnf install -y git httpd php php-mysqlnd mariadb105-server
sudo systemctl enable --now httpd mariadb
sudo git clone https://github.com/KaythFK/Iot_Ev3-4.git /var/www/condominio
sudo ln -s /var/www/condominio/api /var/www/html/api
sudo mysql -e "CREATE DATABASE condominio_iot; CREATE USER 'iot'@'localhost' IDENTIFIED BY 'CLAVE_SEGURA'; GRANT ALL ON condominio_iot.* TO 'iot'@'localhost';"
sudo mysql condominio_iot < /var/www/condominio/db/01_condominio_iot.sql
sudo mysql condominio_iot < /var/www/condominio/db/02_barrera_y_datos.sql
sudo cp /var/www/condominio/api/credenciales.ejemplo.php /var/www/condominio/api/credenciales.php
sudo nano /var/www/condominio/api/credenciales.php
```

- En `credenciales.php` poner `DB_USER = 'iot'`, la clave de MySQL y una `CLAVE_DISPOSITIVO` propia.
- Cada SQL se importa **una sola vez**. Después revisar que `administradores` tenga 2 filas.
- Grupo de seguridad de la instancia: abrir el puerto 80 (HTTP).
- Probar en el navegador: `http://IP_ELASTICA/api/barrera.php`.
- Para actualizar la API después de un cambio: `cd /var/www/condominio && sudo git pull`.

| Endpoint | Método | Uso |
|---|---|---|
| `login.php` | POST email, password | Login, devuelve rol |
| `validar_acceso.php` | POST clave, uid | NodeMCU valida tarjeta y registra evento |
| `barrera.php` | GET | Estado y orden pendiente (NodeMCU consulta cada 1 s) |
| `barrera.php` | POST accion=abrir/cerrar/permitir/denegar, id_usuario | Control desde la app |
| `barrera.php` | POST accion=reportar, clave, estado | NodeMCU informa ABIERTA/CERRADA |
| `eventos.php` | GET id_usuario, desde_id | Historial del departamento |
| `sensores.php` | GET id_usuario / POST accion=crear/estado/eliminar, id_admin | Gestión de sensores |
| `usuarios.php` | GET id_usuario / POST accion=crear/modificar/eliminar, id_admin | Gestión de usuarios |

## 3. NodeMCU

Librerías (Gestor de librerías): **MFRC522**, **Adafruit NeoPixel**, **ArduinoJson** (v7). Placa: *NodeMCU 1.0 (ESP-12E)* desde el paquete ESP8266.

| Componente | Pin componente | NodeMCU |
|---|---|---|
| RC522 | SDA | D8 |
| | SCK | D5 |
| | MOSI | D7 |
| | MISO | D6 |
| | RST | D3 |
| | 3.3V / GND | 3V3 / G |
| Aro 12 LED | DIN | D2 |
| | VCC / GND | VIN (5V) / G |
| Servo | Señal (naranjo) | D1 |
| | Rojo / Café | VIN (5V) / G |

El RC522 va a **3.3V**, no a 5V. Con el servo y el aro conectados, alimentar el NodeMCU con un cargador USB de al menos 1A.

Copiar `secretos.ejemplo.h` como `secretos.h` y poner el WiFi, la URL de la API (`http://IP_ELASTICA/api`) y la misma `CLAVE_DISPOSITIVO` del servidor.

Comportamiento:

| Situación | Aro LED | Barrera |
|---|---|---|
| Reposo | Azul tenue | Cerrada |
| Validando | Ámbar | — |
| Tarjeta válida o "Permitir" desde la app | Verde | Sube y baja sola a los 10 s |
| Tarjeta inválida, inactiva, perdida o bloqueada | Rojo 10 s | No se mueve |
| "Abrir barrera" desde la app | Verde | Queda abierta hasta "Cerrar barrera" |

## 4. App Android

1. Android Studio → File → Open → `G:\IoT_eval34\android`.
2. En `Api.kt` cambiar `BASE_URL` por `http://IP_ELASTICA/api/`.
3. Ejecutar en el celular (depuración USB activada).

Pantallas:

- **Login**: el rol sale de la tabla `administradores`.
- **Accesos en tiempo real** (todos): se actualiza cada 2 s. Muestra el último acceso válido o fallido. Ante un rechazo, aparece quién intentó entrar con los botones *Permitir acceso* / *Denegar*.
- **Barrera · Llavero digital** (todos): estado Abierta/Cerrada, botones *Abrir* / *Cerrar*.
- **Gestión de Sensores** (solo administrador): registrar UID, tipo, estado inicial y dueño. Al tocar un sensor: activar, desactivar, perdido, bloquear o eliminar.
- **Gestión de Usuarios** (solo administrador): agregar, modificar (nombre, email, clave, estado) y eliminar.

## 5. Guion de demostración (rúbrica)

1. Pasar la tarjeta registrada: aro verde, la barrera sube y baja a los 10 s, y el evento aparece en la app (criterios 1, 2 y 3).
2. Pasar un llavero no registrado: aro rojo y la app muestra el intento. Presionar *Permitir*: aro verde y la barrera sube.
3. Desde *Gestión de Sensores*, registrar ese llavero con el UID mostrado. Pasarlo de nuevo: verde.
4. Bloquear el llavero desde la app y pasarlo: rojo, motivo "Sensor bloqueado".
5. *Abrir barrera* y *Cerrar barrera* desde la app: el estado cambia y quedan en el historial.
6. Crear un operador, entrar con él y mostrar que no ve Sensores ni Usuarios.
7. Modificar y eliminar ese usuario.
