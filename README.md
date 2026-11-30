# Aprendo IA Jugando en Santiago

Aplicación móvil nativa Android desarrollada en Kotlin y Jetpack Compose (Material 3) integrada con microservicios Spring Boot y consumo de API externa vía Retrofit. Proyecto oficial para la **Evaluación Final Transversal (DSY1105 · Desarrollo de Aplicaciones Móviles, Sección 006D · Duoc UC Sede Padre Alonso de Ovalle)**.

Caso de estudio: **Triskeledu SpA**

---

## Integrantes del Equipo
- **Maximiliano Dinamarca** ([@kottaJS](https://github.com/kottaJS))
- **Matías Carrasco** ([@matiascarrasco-gif](https://github.com/matiascarrasco-gif))
- **Constanza Arellano** ([@coniarellano04](https://github.com/coniarellano04))

---

## Funcionalidades Principales
- **Conexión obligatoria al Backend:** Bloqueo preventivo con pantalla de reintento cuando el servidor no responde, evitando operar con datos desactualizados.
- **Autenticación y gestión de cuentas:** Inicio de sesión, registro de jugadores, **recuperación de contraseña** y edición de perfil sincronizados vía API REST.
- **4 Roles con privilegios diferenciados (POO con herencia y polimorfismo en `PerfilRol`):**
  1. `Admin` (`admin@duocuc.cl` / clave `123`): Control total (crear, editar y eliminar puntos, eliminar usuarios, ranking global).
  2. `GenCont` (`gencont@duocuc.cl` / clave `123`): Creación de nuevos hitos GPS y cápsulas educativas de IA.
  3. `Supervisor` (`supervisor@duocuc.cl` / clave `123`): Acceso exclusivo al **Ranking General de Participantes** y supervisión de avance.
  4. `Cliente` / Estudiante (`estudiante@duocuc.cl` / clave `123`): Exploración en mapa, escaneo QR, selfies turísticas, videos educativos y puntaje personal.
- **CRUD Completo:** Creación (`POST`), lectura (`GET`), actualización (`PUT`), completitud (`PATCH`) y eliminación (`DELETE`) de puntos de interés desde la interfaz móvil.
- **Recursos Nativos del Dispositivo:**
  - Cámara y captura de selfies turísticas (`CAMERA`).
  - Geolocalización GPS en tiempo real (`ACCESS_FINE_LOCATION` / `LocationManager`).
  - Lector de códigos QR (`GmsBarcodeScanning`) y mapa interactivo (`osmdroid`).
- **API Externa (Retrofit):** Consulta en vivo del clima actual de Santiago integrada en la pantalla de Inicio (`HomeScreen`).
- **Persistencia Híbrida:** Microservicio Spring Boot + base de datos relacional H2 y almacenamiento espejo local con SQLite (`AprendoIADbHelper`).
- **Animaciones funcionales:** Latido, balanceo, rotación, rebote y destello integrados al estado y navegación.

---

## Arquitectura y Módulos
- **App Móvil (`cl.duoc.aprendoia` - MVVM):**
  - `model/`: Modelos de dominio y jerarquía POO (`PerfilRol`, `RolAdministrador`, `RolGeneradorContenido`, `RolSupervisor`, `RolEstudiante`, `PuntoInteres`, `Usuario`).
  - `network/`: Cliente Retrofit (`RetrofitClient.kt`) y DTOs (`NetworkDtos.kt`).
  - `data/`: Repositorio central (`AprendoIARepository.kt`) y persistencia SQLite (`AprendoIADbHelper.kt`).
  - `util/`: Validadores desacoplados (`Validadores.kt`) y lector QR (`QRScannerHelper.kt`).
  - `viewmodel/`: ViewModels desacoplados por pantalla.
  - `ui/screens/`, `ui/components/`, `ui/theme/`: Vistas declarativas Compose + Material 3.
- **Microservicio Backend:** Repositorio hermano [AprendoIA-Backend](https://github.com/kottaJS/AprendoIA-Backend).

---

## Endpoints Utilizados

### 1. Microservicio Propio (Spring Boot - `http://10.0.2.2:8080/` en emulador / `http://127.0.0.1:8080/` vía USB `adb reverse`)
- `GET /api/puntos` — Listar puntos de interés
- `GET /api/puntos/{id}` — Obtener punto por ID
- `GET /api/puntos/qr/{codigoQr}` — Validar código QR
- `POST /api/puntos` — Crear nuevo punto en terreno
- `PUT /api/puntos/{id}` — Editar punto existente
- `DELETE /api/puntos/{id}` — Eliminar punto
- `PATCH /api/puntos/{id}/completar` — Marcar QR/Selfie completados
- `GET /api/usuarios` — Listar usuarios
- `GET /api/usuarios/ranking` — Ranking ordenado por puntaje
- `POST /api/usuarios/login` — Autenticación de usuarios
- `POST /api/usuarios` — Registro de nuevo jugador
- `PUT /api/usuarios/{id}/perfil` — Modificación de perfil
- `PUT /api/usuarios/recuperar-password` — Recuperación/cambio de contraseña
- `PUT /api/usuarios/{id}/puntaje` — Actualización de puntaje y QRs
- `DELETE /api/usuarios/{id}` — Eliminación de usuario

### 2. API Externa Pública (Open-Meteo)
- `GET https://api.open-meteo.com/v1/forecast?latitude=-33.4489&longitude=-70.6693&current_weather=true` — Clima en tiempo real de Santiago.

---

## APK Firmado y Configuración de Firma Digital
- **Archivo APK Release Firmado:** [`release/AprendoIA_Firmado_Release.apk`](./release/AprendoIA_Firmado_Release.apk) (verificado con APK Signature Scheme v2).
- **Keystore (.jks):** [`app/aprendoia-release-key.jks`](./app/aprendoia-release-key.jks) (alias: `aprendoia`).
- **Configuración Gradle:** Bloque `signingConfigs.release` y `buildTypes.release` en [`app/build.gradle.kts`](./app/build.gradle.kts).

---

## Instrucciones de Ejecución
1. **Levantar el Backend:**
   Clonar [AprendoIA-Backend](https://github.com/kottaJS/AprendoIA-Backend) y ejecutar `INICIAR_BACKEND.bat` (o `./mvnw spring-boot:run`).
2. **Conectar App Móvil:**
   - **En Emulador:** Abrir este proyecto en Android Studio y presionar **Run 'app'**.
   - **En Celular Físico por USB:** Activar Depuración USB, ejecutar `CONECTAR_CELU_USB.bat` (`adb reverse tcp:8080 tcp:8080`) y dar Play en Android Studio o instalar `release/AprendoIA_Firmado_Release.apk`.
3. **Ejecutar Pruebas Unitarias (en Android Studio):**
   Clic derecho sobre el paquete `app/src/test/java/cl/duoc/aprendoia` ➔ `Run 'Tests in 'cl.duoc.aprendoia''` (22 pruebas unitarias con JUnit 4 + MockK).

---

## Repositorios y Trabajo Colaborativo
- **App Móvil (Android Kotlin):** https://github.com/kottaJS/AprendoIA
- **Microservicios (Spring Boot):** https://github.com/kottaJS/AprendoIA-Backend
- Historial de commits y seguimiento colaborativo coordinados en GitHub y Trello.
