# PanalSuite Mobile

Aplicación Android para gestionar **tickets de soporte interno** de una empresa ficticia de retail y farmacias. Los **solicitantes** reportan problemas de sus sucursales, los **resolutores** los toman y resuelven, y el **supervisor** monitorea la operación. La app se conecta a dos **microservicios propios en Spring Boot** con **MySQL**, consume una **API externa** de feriados y usa **notificaciones** del sistema.

Proyecto académico de **DSY1105 · Desarrollo de Aplicaciones Móviles** (Duoc UC) — Evaluación Parcial 3. Todos los datos son ficticios.

## Integrantes

| Integrante | Aportes principales |
|---|---|
| **Ignacio Gonzalez** | Experiencia 2: estructura base, entidades y DAO de Room, datos de ejemplo. Parcial 3: `ticket-service` (estructura, CRUD, reglas de negocio), integración de la app con Retrofit y Room como caché, edición y eliminación desde la app, corrección de `user-service` y del build de `develop`, notificaciones con permisos y sus pruebas, APK firmado, README |
| **Victor Gutierrez** | Experiencia 2: tema, login, sesión con DataStore, navegación por rol, lista, detalle, formulario de tickets y resumen. Parcial 3: `user-service` (usuarios y login con BCrypt), API externa de feriados, pruebas unitarias con MockK y JaCoCo, login de la app contra `user-service` |

---

## 1. Contexto y funcionalidades

En cadenas con muchas sucursales, los problemas (cajas que no encienden, falta de red, equipos de frío con falla) se reportan por teléfono o chat y se pierden. **PanalSuite** centraliza esos reportes como tickets con estado, prioridad, responsable, comentarios e historial.

| Rol | Pestañas | Qué puede hacer |
|---|---|---|
| Solicitante | Mis tickets · Nuevo · Feriados · Perfil | Crear tickets con formulario validado, editarlos, eliminarlos mientras estén abiertos, comentar y seguir su estado |
| Resolutor | Bandeja · Feriados · Perfil | Ver los tickets de su equipo, tomarlos y cambiar su estado |
| Supervisor | Resumen · Tickets · Feriados · Perfil | Ver cifras y carga del equipo, revisar todos los tickets, editarlos y cambiar su estado |

**Funcionalidades de la app**

- Inicio de sesión validado por `user-service` (BCrypt) y sesión guardada con **DataStore**.
- CRUD completo de tickets contra `ticket-service`: crear, listar, ver detalle, **editar**, cambiar estado, asignar y **eliminar**; comentarios (agregar y eliminar) e historial.
- **Room** como caché local: si el servidor no responde se ven los últimos datos y un aviso con «Reintentar».
- Flujo de estados: Abierto → En curso → En espera / Resuelto → Cerrado (el backend rechaza transiciones inválidas con 409).
- **API externa**: próximos feriados de Chile (los plazos de atención no corren esos días).
- **Recurso nativo**: notificaciones del sistema al crear un ticket o cambiar su estado, con el permiso `POST_NOTIFICATIONS` (concedido, denegado y denegado permanentemente).
- Material 3, formularios con validación por campo, navegación por rol y animaciones (transiciones, barra inferior, tarjetas, gráficos del resumen).

### Reglas de validación (expresiones regulares)

Se aplican en la app (`Validators.kt`) y otra vez en el backend (`@Pattern` en los DTO), porque el servidor no debe confiar en la app.

| Campo | Regla |
|---|---|
| Título y descripción | Solo letras (con tildes y ñ), números y signos comunes `. , ; : ¡ ! ¿ ? ( ) - _ / # ' " % & ° + @ $ *`, y **al menos 3 letras**. Rechaza `.-.-.-.-`, `12345` o `<script>` |
| Sucursal | Letras, números, espacios y `. , ' # ° / -`, con al menos 3 letras |
| Comentario | Signos comunes y al menos 2 letras |
| Correo | `usuario@dominio.ext` (extensión de 2 o más letras) |
| Contraseña (crear usuario) | 8 a 64 caracteres sin espacios, con al menos una letra y un número |
| Nombre / Equipo | Palabras de letras (y números en Equipo) separadas por espacio, guion o apóstrofo |

### Cuentas de prueba

Contraseña de todas: **`Demo1234`** (la pantalla de login tiene accesos rápidos).

| Nombre | Correo | Rol | Equipo |
|---|---|---|---|
| Camila Rojas | camila.rojas@panalsuite.test | Solicitante | Tiendas |
| Javiera Mora | javiera.mora@panalsuite.test | Solicitante | Farmacia |
| Diego Fuentes | diego.fuentes@panalsuite.test | Resolutor | Soporte TI |
| Valentina Soto | valentina.soto@panalsuite.test | Resolutor | Infraestructura |
| Matías Pizarro | matias.pizarro@panalsuite.test | Supervisor | Operaciones |

---

## 2. Endpoints utilizados

### Microservicio propio `user-service` — `http://localhost:8081` (base `panalsuite_users`)

| Método | Ruta | Propósito | Respuestas |
|---|---|---|---|
| POST | `/api/auth/login` | Validar correo y contraseña (BCrypt) | 200 usuario · 401 · 400 |
| GET | `/api/users` | Listar usuarios (la app los usa para mostrar nombres) | 200 |
| GET | `/api/users/{id}` | Ver un usuario | 200 · 404 |
| POST | `/api/users` | Crear usuario | 201 · 400 · 409 correo repetido |
| PUT | `/api/users/{id}` | Actualizar usuario (contraseña opcional) | 200 · 400 · 404 · 409 |
| DELETE | `/api/users/{id}` | Eliminar usuario | 204 · 404 |

### Microservicio propio `ticket-service` — `http://localhost:8082` (base `panalsuite_tickets`)

| Método | Ruta | Propósito | Respuestas |
|---|---|---|---|
| GET | `/api/tickets?requesterId=&team=` | Listar (filtro por solicitante o equipo) | 200 |
| GET | `/api/tickets/{id}` | Ver un ticket | 200 · 404 |
| POST | `/api/tickets` | Crear ticket (el equipo se asigna según la categoría) | 201 · 400 |
| PUT | `/api/tickets/{id}` | Editar ticket (no si está cerrado) | 200 · 400 · 404 · 409 |
| DELETE | `/api/tickets/{id}` | Eliminar ticket (solo en estado Abierto) | 204 · 404 · 409 |
| PATCH | `/api/tickets/{id}/status` | Cambiar estado según el flujo | 200 · 404 · 409 |
| PATCH | `/api/tickets/{id}/assign` | Asignar responsable (Abierto → En curso) | 200 · 404 · 409 |
| GET | `/api/tickets/{id}/comments` | Listar comentarios | 200 · 404 |
| POST | `/api/tickets/{id}/comments` | Agregar comentario | 201 · 400 · 409 |
| DELETE | `/api/tickets/{id}/comments/{commentId}` | Eliminar comentario | 204 · 404 |
| GET | `/api/tickets/{id}/history` | Historial de cambios | 200 · 404 |

Ambos servicios exponen además `GET /actuator/health` (estado de la conexión a MySQL). Los errores se devuelven como JSON: `{"status": 409, "message": "...", "fieldErrors": {...}}`.

### API externa — Nager.Date (sin clave)

| Método | Ruta | Propósito |
|---|---|---|
| GET | `https://date.nager.at/api/v3/PublicHolidays/{año}/CL` | Feriados de Chile; la app muestra los 8 próximos |

---

## 3. Requisitos previos

- **Android Studio** compatible con Android Gradle Plugin 9.3 (incluye el JDK 25 en `jbr`).
- Emulador o dispositivo con **Android 8.0 (API 26)** o superior.
- **MySQL 8** (probado con Laragon 8.4). Usuario `root` sin contraseña por defecto.
- **Java 21 o superior** para los microservicios (sirve el JDK de Android Studio). No hace falta instalar Maven: cada servicio trae `mvnw`.
- En Windows, antes de clonar: `git config --global core.longpaths true`.

## 4. Configuración de base de datos y variables

Cada microservicio tiene **su propia base de datos** y la crea automáticamente al iniciar (`createDatabaseIfNotExist=true`); las tablas las crea Hibernate (`ddl-auto=update`) y se cargan datos de ejemplo la primera vez.

| Variable | Valor por defecto | Uso |
|---|---|---|
| `DB_HOST` | `localhost` | Servidor MySQL |
| `DB_PORT` | `3306` | Puerto MySQL |
| `DB_NAME` | `panalsuite_users` / `panalsuite_tickets` | Base de cada servicio |
| `DB_USER` | `root` | Usuario MySQL |
| `DB_PASSWORD` | *(vacío)* | Contraseña MySQL |
| `SERVER_PORT` | `8081` / `8082` | Puerto HTTP de cada servicio |

Ejemplo (PowerShell) si tu MySQL tiene contraseña: `$env:DB_PASSWORD = "tu_clave"` antes de iniciar el servicio. No se guardan credenciales reales en el repositorio.

## 5. Cómo ejecutar

**1. Microservicios** (cada uno en su propia ventana de PowerShell, con MySQL encendido):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
cd backend\user-service; .\mvnw.cmd spring-boot:run
```

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
cd backend\ticket-service; .\mvnw.cmd spring-boot:run
```

Comprobar: `Invoke-RestMethod http://localhost:8082/actuator/health` debe responder `status: UP`.

**2. App**

1. Abrir la carpeta del repositorio en Android Studio y esperar la sincronización de Gradle.
2. Elegir un emulador y presionar **Run**.
3. La primera vez, permitir «dispositivos cercanos» (Android 17 exige el permiso de red local para llegar a `10.0.2.2`).
4. Entrar con una cuenta de prueba.

La app usa `http://10.0.2.2:8081/` y `http://10.0.2.2:8082/` (`10.0.2.2` es el PC visto desde el emulador). Para un **teléfono físico** en la misma red Wi-Fi: compilar con `-Ppanalsuite.apiHost=IP_DEL_PC` y agregar esa IP a `app/src/main/res/xml/network_security_config.xml`.

## 6. APK firmado

- APK: [`entrega/PanalSuite-v1.0-release.apk`](entrega/PanalSuite-v1.0-release.apk)
- Llave: `keystore/panalsuite-academic.jks` · alias `panalsuite` · datos en `keystore/keystore.properties`
- Configuración: `signingConfigs.release` en `app/build.gradle.kts`

> ⚠️ **Llave exclusivamente académica.** El `.jks` y sus contraseñas se publican porque la pauta lo exige. No debe usarse para publicar aplicaciones reales; en un proyecto real irían fuera del repositorio.

**Generar y verificar**

```powershell
.\gradlew.bat assembleRelease
Copy-Item app\build\outputs\apk\release\app-release.apk entrega\PanalSuite-v1.0-release.apk
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs entrega\PanalSuite-v1.0-release.apk
```

**Evidencia**

| APK firmado (`apksigner verify`) | Llave `.jks` (`keytool -list -v`) |
|---|---|
| ![APK firmado](docs/evidencias/apk-firmado.png) | ![Keystore](docs/evidencias/jks.png) |

La huella SHA-256 del certificado del APK (`cfed6c38…b8c2`) coincide con la del `.jks`.

## 7. Diagrama de flujo (usuario y datos)

Recorrido de una acción del usuario (por ejemplo, crear un ticket) hasta la base de datos y de vuelta a la pantalla.

```mermaid
flowchart TD
    A[Usuario completa el formulario] --> B{¿Datos válidos?}
    B -- No --> C[Muestra errores en el formulario]
    B -- Sí --> D[ViewModel llama al Repositorio]
    D --> E[Retrofit envía la petición HTTP]
    E --> F[Microservicio Spring Boot aplica las reglas]
    F --> G[(MySQL guarda los datos)]
    G --> H[Respuesta JSON a la app]
    H --> I[Room guarda la copia local]
    I --> J[La pantalla se actualiza]
```

## 8. Diagrama de arquitectura

```mermaid
flowchart LR
    subgraph App["App Android (MVVM)"]
        UI[Pantallas Compose] --> VM[ViewModel] --> R[Repositorio]
        R --> Room[(Room / DataStore)]
    end
    R -- Retrofit --> US[user-service]
    R -- Retrofit --> TS[ticket-service]
    R -- Retrofit --> EXT[API externa de feriados]
    US --> DB1[(MySQL usuarios)]
    TS --> DB2[(MySQL tickets)]
```

**Cómo verlos:** GitHub dibuja los bloques `mermaid` automáticamente al abrir este README. Para exportarlos como imagen: copiar el bloque en <https://mermaid.live> y descargar PNG o SVG.

## 9. Tecnologías y su función

| Tecnología | Función en la solución |
|---|---|
| Kotlin 2.2 | Lenguaje de la app |
| Jetpack Compose + Material 3 | Interfaz declarativa y diseño visual (tema propio, modo claro/oscuro) |
| Navigation Compose | Navegación entre pantallas y barra inferior por rol |
| ViewModel + StateFlow | Gestión de estado de cada pantalla y supervivencia a cambios de configuración |
| Room 2.8 | Base local: caché de tickets, comentarios, historial y usuarios |
| DataStore | Guarda la sesión (id del usuario) |
| Retrofit 3 + OkHttp 4 + Gson | Llamadas REST a los microservicios y a la API externa; tiempos de espera y logs |
| Notificaciones Android | Recurso nativo: avisos de tickets con permiso `POST_NOTIFICATIONS` |
| Spring Boot 4.2 (Web, Data JPA, Validation, Actuator) | Microservicios REST, persistencia, validación y health check |
| Spring Security Crypto (BCrypt) | Cifrado y verificación de contraseñas en `user-service` |
| MySQL 8 | Base de datos de cada microservicio |
| JUnit 4 + MockK + kotlinx-coroutines-test | Pruebas unitarias de ViewModels, repositorios y lógica |
| JaCoCo | Medición de cobertura y verificación del mínimo de 80% |
| Gradle (Kotlin DSL) / Maven Wrapper | Construcción de la app y de los microservicios |
| keytool + apksigner | Creación de la llave `.jks` y verificación de la firma del APK |
| Git + GitHub | Control de versiones, ramas `feature/*`, Pull Requests revisados |

## 10. Estructura del repositorio

```
├── app/                              App Android
│   ├── build.gradle.kts              Dependencias, firma release y tareas JaCoCo
│   └── src/
│       ├── main/java/com/panalsuite/mobile/
│       │   ├── data/local/           Room (entidades, DAO), DataStore (sesión)
│       │   ├── data/remote/          Retrofit: ticket/, user/, holiday/, manejo de errores
│       │   ├── data/repository/      Auth, Ticket y Holiday repositories
│       │   ├── domain/model/         Enums, flujo de estados, Holiday
│       │   ├── notifications/        Notificaciones del sistema
│       │   ├── ui/                   Pantallas, ViewModels, navegación, componentes, tema
│       │   └── util/                 Validadores, formato de fechas, política de permisos
│       └── test/                     Pruebas unitarias
├── backend/
│   ├── user-service/                 Spring Boot · usuarios y login
│   └── ticket-service/               Spring Boot · tickets, comentarios, historial
├── keystore/                         Llave académica y sus datos
├── entrega/                          APK firmado
└── docs/evidencias/                  Capturas del APK firmado y del .jks
```

## 11. Pruebas unitarias

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat jacocoTestReport
start app\build\reports\jacoco\jacocoTestReport\html\index.html
.\gradlew.bat jacocoCoverageVerification
```

- **106 pruebas** (JUnit 4 + MockK) sobre ViewModels, repositorios, capa de red, dominio, utilidades y notificaciones.
- Cobertura de líneas de la lógica: **99,3%**; `jacocoCoverageVerification` falla si baja de 80%.
- **Qué se simula:** `TicketApi`, `UserApi` y `HolidayApi` (sin red), DAO de Room y DataStore (sin dispositivo), repositorios en las pruebas de ViewModel y el notificador.
- **Excluido de la cobertura:** pantallas Compose, tema, navegación y componentes visuales (se prueban con pruebas instrumentadas), Room/DataStore/`MainActivity`/notificador Android (requieren dispositivo) y `RetrofitFactory` (configuración). La regla está en `app/build.gradle.kts`.

## 12. Problemas encontrados y solución

| Problema | Solución |
|---|---|
| El primer commit de `user-service` subió los archivos Java vacíos y sin `pom.xml` | Se detectó al revisar el PR, se regeneró el proyecto y se subió en `fix/user-service-files` |
| `ticket-service` no compilaba: «class DataSeeder is public, should be declared in a file named DataSeeder.java» | El archivo se había guardado como `DataSedder.java`; se renombró |
| La app no se conectaba a `10.0.2.2` en Android 17 (timeout) aunque el servidor respondía | Android 17 exige el permiso en tiempo de ejecución `ACCESS_LOCAL_NETWORK`; se declaró y se pide al abrir la app |
| PowerShell 5.1 enviaba mal las tildes al probar la API (400) | Usar `-ContentType "application/json; charset=utf-8"` |
| `keytool -list -v` fallaba en Windows en español (`MissingFormatArgumentException`) | Ejecutarlo en inglés: `'-J-Duser.language=en'` |
| Rutas demasiado largas al clonar en Windows | `git config --global core.longpaths true` |
| Se unió y luego se revirtió `develop` en `main`; un nuevo merge no habría traído los cambios | Antes del merge final a `main` se revierte la reversión (`git revert`) y luego se une `develop` |
