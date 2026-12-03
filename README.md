# Aprendo IA Jugando en Santiago

Aplicación móvil nativa Android desarrollada en **Kotlin** y **Jetpack Compose (Material 3)** integrada con arquitectura de **microservicios Spring Cloud (Eureka Server + API Gateway + 2 microservicios con BD independiente)** y consumo de API externa vía Retrofit. Proyecto oficial para el **Examen Final Transversal (DSY1105 · Desarrollo de Aplicaciones Móviles, Sección 006D · Duoc UC Sede Padre Alonso de Ovalle)**.

Caso de estudio: **Triskeledu SpA**

---

## Integrantes del Equipo
- **Maximiliano Dinamarca** ([@kottaJS](https://github.com/kottaJS))
- **Matías Carrasco** ([@matiascarrasco-gif](https://github.com/matiascarrasco-gif))
- **Constanza Arellano** ([@coniarellano04](https://github.com/coniarellano04))
- **Tablero Trello del Equipo (Público):** https://trello.com/b/D9Kg6ruR/aprendo-ia-jugando-en-santiago-dsy1105-006d

---

## Funcionalidades Principales
- **Conexión obligatoria al Backend (API Gateway):** Bloqueo preventivo con pantalla de reintento cuando el servidor no responde, evitando operar con datos desactualizados.
- **Autenticación y gestión de cuentas:** Inicio de sesión, registro de jugadores, **recuperación de contraseña** y edición de perfil sincronizados vía API REST.
- **4 Roles con privilegios diferenciados (POO con herencia y polimorfismo en `PerfilRol`):**
  1. `Admin` (`admin@duocuc.cl` / clave `123`): Control total (crear, editar y eliminar puntos, editar cápsulas, eliminar usuarios, ranking global).
  2. `GenCont` (`gencont@duocuc.cl` / clave `123`): Creación de nuevos hitos GPS y cápsulas educativas de IA + categorización y publicación de cápsulas desde `Misiones`.
  3. `Supervisor` (`supervisor@duocuc.cl` / clave `123`): Acceso exclusivo al **Ranking General de Participantes** y supervisión de avance.
  4. `Cliente` / Estudiante (`estudiante@duocuc.cl` / clave `123`): Exploración en mapa, escaneo QR, selfies turísticas, videos educativos y puntaje personal.
- **CRUD Completo:** Creación (`POST`), lectura (`GET`), actualización (`PUT`), completitud (`PATCH`) y eliminación (`DELETE`) de puntos de interés desde la interfaz móvil.
- **Recursos Nativos del Dispositivo:**
  - Cámara y captura de selfies turísticas (`CAMERA`).
  - Geolocalización GPS en tiempo real (`ACCESS_FINE_LOCATION` / `LocationManager`).
  - Lector de códigos QR (`GmsBarcodeScanning`) y mapa interactivo (`osmdroid`).
- **API Externa (Retrofit):** Consulta en vivo del clima actual de Santiago integrada en la pantalla de Inicio (`HomeScreen`).
- **Persistencia Híbrida:** Bases de datos H2 independientes por microservicio (`usuarios_db` y `puntos_db`) + caché/espejo local con SQLite (`AprendoIADbHelper`).
- **Animaciones funcionales:** Latido, balanceo, rotación, rebote y destello integrados al estado y navegación.

---

## Arquitectura Móvil y Microservicios Spring Cloud

```text
App Android (Retrofit :8080) ──▶ API Gateway (api-gateway :8080)
                                       ├── lb://USUARIOS-SERVICE ──▶ usuarios-service (:8081, H2 usuarios_db)
                                       └── lb://PUNTOS-SERVICE   ──▶ puntos-service   (:8082, H2 puntos_db)
                                                      ▲
                                       Eureka Server (:8761)
```

- **App Móvil (`cl.duoc.aprendoia` - MVVM):**
  - `model/`: Modelos de dominio y jerarquía POO (`PerfilRol`, `RolAdministrador`, `RolGeneradorContenido`, `RolSupervisor`, `RolEstudiante`, `PuntoInteres`, `Usuario`).
  - `network/`: Cliente Retrofit (`RetrofitClient.kt`) y DTOs (`NetworkDtos.kt`).
  - `data/`: Repositorio central (`AprendoIARepository.kt`) y persistencia SQLite (`AprendoIADbHelper.kt`).
  - `util/`: Validadores desacoplados (`Validadores.kt`), cámara (`CameraHelper.kt`) y lector QR (`QRScannerHelper.kt`).
  - `viewmodel/`: ViewModels desacoplados por pantalla.
  - `ui/screens/`, `ui/components/`, `ui/theme/`: Vistas declarativas Compose + Material 3.
- **Microservicios Backend:** Repositorio hermano [AprendoIA-Backend](https://github.com/kottaJS/AprendoIA-Backend) (`eureka-server`, `api-gateway`, `usuarios-service`, `puntos-service`).

---

## Endpoints Utilizados (vía API Gateway `:8080`)

### 1. `usuarios-service` (`lb://USUARIOS-SERVICE` → `/api/usuarios/**`)
- `GET /api/usuarios` — Listar usuarios
- `GET /api/usuarios/ranking` — Ranking ordenado por puntaje
- `POST /api/usuarios/login` — Autenticación de usuarios
- `POST /api/usuarios` — Registro de nuevo jugador
- `PUT /api/usuarios/{id}/perfil` — Modificación de perfil
- `PUT /api/usuarios/recuperar-password` — Recuperación/cambio de contraseña
- `PUT /api/usuarios/{id}/puntaje` — Actualización de puntaje y QRs
- `DELETE /api/usuarios/{id}` — Eliminación de usuario

### 2. `puntos-service` (`lb://PUNTOS-SERVICE` → `/api/puntos/**`)
- `GET /api/puntos` — Listar puntos de interés
- `GET /api/puntos/{id}` — Obtener punto por ID
- `GET /api/puntos/qr/{codigoQr}` — Validar código QR
- `POST /api/puntos` — Crear nuevo punto en terreno
- `PUT /api/puntos/{id}` — Editar punto o cápsula educativa IA
- `DELETE /api/puntos/{id}` — Eliminar punto
- `PATCH /api/puntos/{id}/completar` — Marcar QR/Selfie completados

### 3. API Externa Pública (Open-Meteo)
- `GET https://api.open-meteo.com/v1/forecast?latitude=-33.4489&longitude=-70.6693&current_weather=true` — Clima en tiempo real de Santiago visible en `HomeScreen`.

---

## APK Firmado y Proceso Completo de Firma Digital (`.jks`)

La generación y firma criptográfica del ejecutable Android Release se realizó mediante los siguientes 4 pasos reproducibles:

### Paso 1: Creación del Keystore (`.jks`)
* **Archivo generado:** [`app/aprendoia-release-key.jks`](./app/aprendoia-release-key.jks) (tipo `PKCS12`, algoritmo `RSA 2048 bits`, alias `aprendoia`).
* **En Android Studio:** `Build` ➔ `Generate Signed App Bundle / APK...` ➔ `APK` ➔ `Create new...`, completando los datos del certificado (`First and Last Name`: **Maximiliano Dinamarca**, `Organizational Unit`: **DuocUC**, `Organization`: **Triskeledu**, `City`: **Santiago**, `State`: **RM**, `Country`: **CL**).
* **Equivalente en consola (`keytool`):**
  ```bash
  keytool -genkeypair -v -keystore app/aprendoia-release-key.jks -storetype PKCS12 -alias aprendoia -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Maximiliano Dinamarca, OU=DuocUC, O=Triskeledu, L=Santiago, ST=RM, C=CL"
  ```
> *Nota del equipo:* El estándar X.509 de `.jks` admite un titular (`CN`) único para la llave de compilación (`CN=Maximiliano Dinamarca`), representando oficialmente al equipo completo (**Maximiliano Dinamarca**, **Matías Carrasco** y **Constanza Arellano**).

### Paso 2: Configuración de Firma en Gradle ([`app/build.gradle.kts`](./app/build.gradle.kts#L20-L38))
```kotlin
signingConfigs {
    create("release") {
        storeFile = file("aprendoia-release-key.jks")
        storePassword = "duoc1234"
        keyAlias = "aprendoia"
        keyPassword = "duoc1234"
    }
}
buildTypes {
    release {
        isMinifyEnabled = false
        signingConfig = signingConfigs.getByName("release")
    }
}
```

### Paso 3: Generación del APK Release Firmado
* **En Android Studio:** `Build` ➔ `Generate Signed App Bundle / APK...` ➔ variante `release`.
* **Por terminal Gradle:**
  ```powershell
  .\gradlew.bat assembleRelease
  ```
* **Archivo APK final entregado:** [`release/AprendoIA_Firmado_Release.apk`](./release/AprendoIA_Firmado_Release.apk) (copia verificada de `app/build/outputs/apk/release/app-release.apk`).

### Paso 4: Verificación del Keystore y la Firma Digital
```powershell
keytool -list -v -keystore app\aprendoia-release-key.jks
apksigner verify --verbose --print-certs release\AprendoIA_Firmado_Release.apk
```
Resultado verificado: **`Verifies`**, **`Verified using v2 scheme (APK Signature Scheme v2): true`** y **`Owner / Signer #1 certificate DN: CN=Maximiliano Dinamarca, OU=DuocUC, O=Triskeledu, L=Santiago, ST=RM, C=CL`**.

![Proceso Completo y Evidencia APK Firmado y Keystore JKS](./docs/evidencia_firma_apk.png)

---

## Pruebas Unitarias y Cobertura (>= 80% Lógica)
- **App Android (34 pruebas con JUnit 4 + MockK + JaCoCo `85.2%` cobertura de líneas en lógica):**
  - `BackendApiNetworkTest` (8), `DbHelperTest` (3), `PuntoInteresTest` (4), `ValidacionesYLogicaTest` (10), `ViewModelYRepositoryTest` (9).
  - En Android Studio: clic derecho sobre `app/src/test/java/cl/duoc/aprendoia` ➔ `Run 'Tests in 'cl.duoc.aprendoia''`, o en terminal:
    `.\gradlew.bat testDebugUnitTest jacocoTestReport`
- **Backend Microservicios (21 pruebas con JUnit 5 + Mockito):**
  - En `AprendoIA-Backend`: `.\mvnw.cmd test`

---

## Instrucciones de Ejecución
1. **Levantar Eureka + API Gateway + Microservicios:**
   Clonar [AprendoIA-Backend](https://github.com/kottaJS/AprendoIA-Backend) y ejecutar `INICIAR_BACKEND.bat` (levanta `eureka-server:8761`, `usuarios-service:8081`, `puntos-service:8082` y `api-gateway:8080`).
2. **Conectar App Móvil:**
   - **En Emulador:** Abrir este proyecto en Android Studio y presionar **Run 'app'** (`http://10.0.2.2:8080/`).
   - **En Celular Físico por USB:** Activar Depuración USB, ejecutar `CONECTAR_CELU_USB.bat` (`adb reverse tcp:8080 tcp:8080`) y dar Play en Android Studio o instalar `release/AprendoIA_Firmado_Release.apk`.

---

## Trabajo Colaborativo, GitHub y Tablero Trello
- **App Móvil (Android Kotlin):** https://github.com/kottaJS/AprendoIA
- **Microservicios (Spring Cloud):** https://github.com/kottaJS/AprendoIA-Backend
- **Tablero Trello Oficial:** https://trello.com/b/D9Kg6ruR/aprendo-ia-jugando-en-santiago-dsy1105-006d

| Lista en Trello | Tarjetas y Distribución de Responsabilidades | Estado |
| :--- | :--- | :---: |
| **📋 Planificación & Pre-Defensa** | `[Equipo] Definición Contexto Triskeledu SpA y 4 Roles` · `[Equipo] Entrega Final en AVA y Revisión Pauta` | Activo / Done |
| **⚙️ En Validación / Defensa** | `[Equipo] Ensayo Defensa Técnica 10 Minutos (Eureka, Gateway, Retrofit, Tests)` | En curso |
| **✅ Hecho — App Móvil (MVVM + Compose)** | `[Constanza] Arquitectura MVVM, Jerarquía POO PerfilRol y UI Compose` · `[Matías] Validaciones Desacopladas, SQLite Local y Recursos Nativos` · `[Maximiliano] Cliente Retrofit, API Externa Open-Meteo, Repository y ViewModels CRUD` | Completado |
| **✅ Hecho — Microservicios, Tests & Entrega** | `[Maximiliano] Microservicios Spring Cloud: Eureka Server (:8761) + API Gateway (:8080)` · `[Constanza] Microservicio usuarios-service (:8081) + BD H2 usuarios_db` · `[Matías] Microservicio puntos-service (:8082) + BD H2 puntos_db` · `[Equipo] Pruebas Unitarias (>= 80% Lógica), APK Firmado (.jks) y READMEs` | Completado |
