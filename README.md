# Gestor de Tareas Inteligente

API REST para organizar tareas por usuario, clasificarlas, registrar recordatorios y priorizar el trabajo pendiente. Cada cuenta gestiona sus propias tareas y recordatorios. Las categorías se comparten entre cuentas autenticadas.

## Funcionalidades

- Registro e inicio de sesión con correo y contraseña. Consulta del perfil propio.
- Creación, consulta, edición y finalización de tareas.
- Recomendaciones de tareas pendientes, ordenadas por prioridad descendente y luego por fecha de entrega ascendente.
- Creación y consulta de categorías compartidas.
- Creación y consulta de recordatorios relacionados con tareas propias.
- Documentación interactiva y autorización Bearer en Swagger UI.

## Tecnologías y arquitectura

Java 21, Spring Boot 4.1.2, Spring Security, JWT, Spring Data JPA, Hibernate, PostgreSQL, Gradle Wrapper 9.9.1, springdoc OpenAPI 3.2.1 y Swagger UI.

El paquete base es `cp.campus.gestor_tarea_inteligente`.

| Paquete | Responsabilidad |
|---|---|
| `config` | Configuración de Spring Security, firma y validación JWT, CORS y esquema Bearer de OpenAPI. |
| `controller` | Recibe peticiones HTTP, valida DTO y devuelve respuestas y códigos HTTP. |
| `service` | Aplica reglas de negocio, comprueba la propiedad y coordina la persistencia. |
| `repository` | Ejecuta las consultas JPA, incluidas las que filtran por propietario. |
| `entity` | Representa los datos y sus relaciones en PostgreSQL. |
| `dto` | Define las entradas y respuestas públicas de la API. |

Una petición pasa por el **Controller → Service → Repository → Entity**. Para una ruta protegida, Spring Security valida el token antes de que el controlador reciba la identidad.

## Modelo de datos

| Entidad | Datos principales | Relaciones |
|---|---|---|
| `Usuario` | ID, nombre, correo único, teléfono y hash de contraseña. | Un usuario puede tener muchas tareas. |
| `Tarea` | Título, descripción opcional, fecha, prioridad y estado de finalización. | Cada tarea tiene un usuario y una categoría obligatorios mediante `usuario_id` y `categoria_id`. |
| `Categoria` | ID y nombre único. | Una categoría puede agrupar muchas tareas. |
| `Recordatorio` | Fecha y hora, estado de envío e ID de tarea. | Una tarea puede tener varios recordatorios. Cada recordatorio pertenece a una tarea mediante `tarea_id`. |

## Instalación en Windows

Requiere Git, JDK 21 y un servidor PostgreSQL accesible. Gradle se ejecuta mediante el wrapper del repositorio.

```powershell
git clone --branch integracion/johan-maria https://github.com/CastroMariaJ/Gestor-De-Tareas-Inteligente-.git
Set-Location 'Gestor-De-Tareas-Inteligente-'
java -version
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Para una instalación nueva, conecta `psql` como administrador de PostgreSQL y crea el usuario y las dos bases. Puedes usar la ruta completa de `psql.exe` si el comando queda fuera del `PATH`.

```powershell
psql -h 127.0.0.1 -p 5432 -U postgres -d postgres
```

Dentro de `psql`, `\password` solicita la contraseña de forma interactiva.

```sql
CREATE ROLE gestor_app LOGIN;
\password gestor_app
CREATE DATABASE gestor_tareas_db OWNER gestor_app;
CREATE DATABASE gestor_tareas_pruebas OWNER gestor_app;
\q
```

Configura `DB_URL`, `DB_USER` y `DB_PASSWORD` en `.env`. Usa el puerto real de tu servidor. Puedes crear `.env.local` para sobrescribir valores de tu equipo. Git excluye ambos archivos. Genera una clave JWT aleatoria sin imprimirla en la terminal.

```powershell
$ruta = (Resolve-Path .env).Path
$config = [IO.File]::ReadAllText($ruta)
if ($config -match '(?m)^JWT_SECRET_BASE64=(?=\r?$)') {
    $bytes = [byte[]]::new(32)
    $generador = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generador.GetBytes($bytes) } finally { $generador.Dispose() }
    $clave = [Convert]::ToBase64String($bytes)
    $config = $config -replace '(?m)^JWT_SECRET_BASE64=(?=\r?$)', "JWT_SECRET_BASE64=$clave"
    [IO.File]::WriteAllText($ruta, $config, [Text.UTF8Encoding]::new($false))
}
```

Para un esquema previo, revisa [el script de migración](scripts/migrar-esquema-previo.sql) antes de arrancar. El script valida las asignaciones y revierte la migración si encuentra datos incompatibles.

## Ejecución y Swagger

```powershell
.\gradlew.bat bootRun '--args=--server.address=127.0.0.1'
```

Abre [Swagger UI](http://127.0.0.1:8080/swagger-ui.html) o consulta [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs). Ejecuta el registro y el login. Copia `accessToken` al diálogo **Authorize** y ejecuta las operaciones protegidas. Spring Security espera `Authorization: Bearer <token>`.

## API REST

| HTTP | Ruta | Autenticación | Operación |
|---|---|---|---|
| POST | `/api/auth/registro` | Pública | Registra una cuenta. |
| POST | `/api/auth/login` | Pública | Devuelve `accessToken`, `tokenType` y `expiresIn`. |
| POST | `/api/usuarios` | Pública | Alias de registro con el mismo cuerpo. |
| GET | `/api/usuarios` | Bearer | Devuelve una lista con el perfil de la cuenta. |
| GET | `/api/usuarios/{id}` | Bearer | Consulta el perfil propio. |
| POST | `/api/tareas` | Bearer | Crea una tarea para la cuenta autenticada. |
| GET | `/api/tareas` | Bearer | Lista tareas propias. |
| GET | `/api/tareas/{id}` | Bearer | Consulta una tarea propia. |
| GET | `/api/tareas/recomendadas` | Bearer | Ordena las tareas propias pendientes por prioridad y fecha. |
| PUT | `/api/tareas/{id}` | Bearer | Edita una tarea propia y conserva su estado de finalización. |
| PATCH | `/api/tareas/{id}/finalizar` | Bearer | Finaliza una tarea propia. |
| POST | `/api/tareas/{id}/completar` | Bearer | Ruta compatible para la misma finalización. |
| POST | `/api/categorias` | Bearer | Crea una categoría compartida. |
| GET | `/api/categorias` | Bearer | Lista el catálogo de categorías. |
| GET | `/api/categorias/{id}` | Bearer | Consulta una categoría. |
| POST | `/api/recordatorios` | Bearer | Crea un recordatorio para una tarea propia. |
| GET | `/api/recordatorios` | Bearer | Lista recordatorios de tareas propias. |

## Ejemplos de uso

**Registro** mediante `POST /api/auth/registro`. Sustituye el marcador por una contraseña local de al menos 12 caracteres y hasta 72 bytes UTF-8.

```json
{"nombre":"Ana Pérez","email":"ana@example.test","telefono":"3001234567","password":"<contraseña-local>"}
```

**Inicio de sesión** mediante `POST /api/auth/login`.

```json
{"email":"ana@example.test","password":"<contraseña-local>"}
```

**Categoría** mediante `POST /api/categorias`.

```json
{"nombre":"Estudio"}
```

**Tarea** mediante `POST /api/tareas` o `PUT /api/tareas/{id}`. Reemplaza `categoriaId` por el ID devuelto al crear la categoría. La prioridad admite `BAJA`, `MEDIA` o `ALTA`.

```json
{"titulo":"Preparar la entrega","descripcion":"Revisar las pruebas","fechaEntrega":"2027-06-15","prioridad":"ALTA","categoriaId":1}
```

**Recordatorio** mediante `POST /api/recordatorios`. Usa una fecha y hora futura según el servidor y el ID de la tarea devuelto por la API.

```json
{"fechaHora":"2027-06-14T17:30:00","tareaId":1}
```

## Pruebas

Usa una base PostgreSQL aislada. El perfil de pruebas lee `DB_TEST_URL` y conserva el usuario y la contraseña configurados por entorno.

```powershell
$env:DB_TEST_URL = 'jdbc:postgresql://127.0.0.1:5432/gestor_tareas_pruebas'
.\gradlew.bat --no-daemon --console=plain compileJava test bootJar
```

Ajusta el puerto al de tu instalación. La ejecución verificada utilizó PostgreSQL 18.6 en el puerto local 55433 y obtuvo **21 pruebas aprobadas, 0 fallidas y 0 omitidas**. Las pruebas cubren registro, login y hash persistido, JWT válido, inválido y vencido, rol y audiencia, aislamiento entre dos cuentas, operaciones y persistencia de tareas, categorías, recordatorios, Swagger y CORS. Gradle genera el informe en `build/reports/tests/test/index.html`.

## Seguridad

Las contraseñas se almacenan con bcrypt. El JWT se firma con HS256, exige emisor, audiencia y vencimiento válidos y contiene el rol `USUARIO`. Su vigencia predeterminada es de 900 segundos y se configura mediante `JWT_TTL_SECONDS`. `JWT_SECRET_BASE64` debe representar al menos 32 bytes aleatorios. La API funciona sin sesión HTTP.

El dueño de la tarea se toma del token. Si un cliente anterior envía `usuarioId`, debe coincidir con el dueño autenticado. Las consultas ajenas devuelven `404` y un intento de asignar a otra cuenta devuelve `403`. Sin token válido, la API protegida devuelve `401`. Los errores de validación y permisos usan Problem Details. Los usuarios anteriores conservan sus datos y requieren activación verificada para poder iniciar sesión.

Con un frontend en otro origen, configura `CORS_ALLOWED_ORIGINS` como lista separada por comas, por ejemplo `http://localhost:5500`. La lista vacía deshabilita el acceso cruzado. `localhost` y `127.0.0.1` cuentan como orígenes distintos.

## Frontend propuesto

El repositorio contiene el backend. La propuesta toma del frontend de referencia el uso de `fetch`, la configuración de URL base y el token en memoria. La interfaz del Gestor tendría una pantalla de registro e inicio de sesión, un tablero con tareas propias y recomendaciones, un formulario para crear y editar, una acción para finalizar y una vista de recordatorios. Ante un `401`, volvería al inicio de sesión.

## Autores y estado

- **Johan Alejandro Serrano Rivera** — configuración del backend, módulos Usuario y Tarea, seguridad, integración y pruebas.
- **María Castro** — módulos Categoría y Recordatorio, relaciones JPA y recomendaciones de tareas.

El backend y la documentación Swagger están implementados. Quedan pendientes el frontend, un procedimiento verificado para activar cuentas anteriores y acordar el tratamiento de recordatorios pendientes cuando se finaliza una tarea.
