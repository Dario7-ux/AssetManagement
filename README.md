# AssetManagement

Sistema empresarial de gestión del inventario y ciclo de vida de activos fijos y tecnológicos, construido con Java 25, Spring Boot 4 (WebFlux y R2DBC), Spring Security/JWT, PostgreSQL y Arquitectura Hexagonal.

## Funcionalidades

- Inventario de activos con código, serie, costo, moneda, garantía y estado.
- Clasificación por categorías y asignación organizacional por departamentos y empleados.
- Asignaciones permanentes o préstamos temporales, con historial y devolución.
- Reporte y seguimiento de mantenimientos.
- Autenticación JWT y autorización por roles.
- Perfil propio, conversión multidivisa y notificaciones.
- Auditoría mediante AOP y documentación OpenAPI/Swagger.

## Arquitectura

El proyecto sigue el patrón Ports & Adapters:

```text
src/main/java/org/example/assets/
├── domain/models       # Entidades y reglas del dominio
├── domain/exception    # Excepciones de negocio
├── application/ports   # Puertos de entrada y salida
├── application/services# Casos de uso
└── infraestructure
    ├── controllers     # API REST y DTO
    ├── entities        # Entidades R2DBC (tablas)
    ├── repository      # Repositorios ReactiveCrudRepository
    ├── mappers         # Conversión dominio-entidad-dto
    ├── securite        # JWT y filtros reactivos
    ├── adapters        # Implementan los puertos de salida
    ├── aspects         # Logging con AspectJ
    └── config          # Configuración de Spring y datos iniciales
```

### Programación reactiva

Todo el recorrido usa Mono (cero o un resultado) y Flux (varios resultados), sin bloquear hilos:

```text
Controller → puerto in → Service → puerto out → Adapter → ReactiveCrudRepository → PostgreSQL (R2DBC)
```

- El dominio no depende de Reactor ni de Spring: solo contiene las reglas.
- R2DBC no carga relaciones; los adapters buscan los registros relacionados por sus ids.
- `@Transactional` funciona sobre los `Mono`: si una operación falla, se revierte completa.

## Modelo de dominio

| Modelo            | Campos principales / responsabilidad                                                             |
| ----------------- | ------------------------------------------------------------------------------------------------ |
| `Activo`        | Código de inventario, nombre, marca, modelo, serie, costo, moneda, fechas, categoría y estado. |
| `Categoria`     | Código, nombre, descripción, vida útil, tasa de depreciación y stock mínimo.                |
| `Departamento`  | Código, nombre, edificio, piso, presupuesto máximo y valor acumulado de activos.               |
| `Empleado`      | Cédula, nombres, apellidos, cargo, departamento y estado activo.                                |
| `Usuario`       | Username, email, contraseña cifrada, rol, estado activo y empleado vinculado.                   |
| `Asignacion`    | Activo, empleado, gestor, fechas, préstamo, límite de devolución, estado y observaciones.     |
| `Mantenimiento` | Activo, reportante, usuario que atiende, tipo, descripción, estado y fechas.                    |

Estados disponibles:

- Activo: `DISPONIBLE`, `ASIGNADO`, `EN_MANTENIMIENTO`, `DE_BAJA`.
- Asignación: `ACTIVA`, `DEVUELTO`.
- Mantenimiento: `ABIERTO`, `EN_PROCESO`, `RESUELTO`.
- Tipo de mantenimiento: `FALLA_REPORTADA`, `PREVENTIVO`, `CORRECTIVO`.
- Roles: `ADMIN`, `GESTOR`, `EMPLEADO`.

## Reglas de negocio

Las reglas viven en las clases del **dominio** (`domain/models`). Los servicios de aplicación (`application/services`) solo consultan los puertos de salida (repositorios) para obtener los datos que la regla necesita y luego invocan al método del dominio. Cada regla lanza su propia excepción con un mensaje en español:

- `ReglaNegocioException` → la operación viola una regla del negocio.
- `DatoInvalidoException` → faltan datos obligatorios o tienen un formato inválido.
- `ActivoNoDisponibleException` → el activo no está disponible para asignarse.

El `GlobalExceptionHandler` las convierte en una respuesta HTTP `400` con el mensaje, y el frontend en Angular lo muestra al usuario.

### Activo — `Activo.java`

| # | Regla                                                                       | Método                             |
| - | --------------------------------------------------------------------------- | ----------------------------------- |
| 1 | El costo de adquisición debe ser mayor a cero.                             | `Activo.nuevo`                    |
| 2 | La fecha de fin de garantía debe ser posterior a la fecha de adquisición. | `Activo.nuevo`                    |
| 3 | Solo se puede asignar un activo en estado `DISPONIBLE`.                   | `validarDisponibleParaAsignacion` |
| 4 | Un activo dado de baja no puede reactivarse.                                | `liberarDeAsignacion`             |
| 5 | Un activo dado de baja no puede enviarse a mantenimiento.                   | `pasarAMantenimiento`             |

Complementan en `ActivoService`: código de inventario y número de serie únicos; un activo con asignaciones o mantenimientos históricos no puede eliminarse.

### Asignación — `Asignacion.java`

| # | Regla                                                             | Método                 |
| - | ----------------------------------------------------------------- | ----------------------- |
| 1 | Un préstamo requiere fecha límite de devolución.               | `Asignacion.nueva`    |
| 2 | Solo los préstamos pueden tener fecha límite.                   | `Asignacion.nueva`    |
| 3 | La fecha límite no puede ser anterior a la fecha de asignación. | `Asignacion.nueva`    |
| 4 | Una asignación ya devuelta no puede devolverse otra vez.         | `registrarDevolucion` |

Complementan en `AsignacionService`: un activo no puede tener dos asignaciones activas; solo `ADMIN` o `GESTOR` asignan; no se asigna un activo con mantenimiento pendiente; se valida el presupuesto del departamento del empleado.

### Departamento — `Departamento.java`

| # | Regla                                                                                                                                                                                                                                           | Método                          |
| - | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------- |
| 1 | No se puede asignar un activo a un empleado si su costo supera el **presupuesto disponible** del departamento (presupuesto máximo − costo de los activos ya asignados a sus empleados). Aplica a asignaciones permanentes y préstamos. | `validarPresupuestoDisponible` |
| 2 | El presupuesto máximo no puede quedar por debajo de lo ya invertido en activos.                                                                                                                                                                | `validarNuevoPresupuesto`      |
| 3 | Un departamento con empleados no puede eliminarse.                                                                                                                                                                                              | `validarEliminacion`           |

El valor actual en activos (`valorActualActivos`) se recalcula con las asignaciones activas cada vez que se asigna o se devuelve un activo. Código y nombre del departamento deben ser únicos (`DepartamentoService`).

### Empleado — `Empleado.java`

| # | Regla                                                                                                                                                                                                                             | Método                                |
| - | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------- |
| 1 | La cédula debe ser una **cédula ecuatoriana válida**: 10 dígitos, provincia `01`–`24` (o `30` para ecuatorianos en el exterior), tercer dígito menor a 6 y dígito verificador correcto (algoritmo módulo 10). | `validarCedula` / `esCedulaValida` |
| 2 | Un empleado con activos asignados no puede desactivarse ni cambiarse de departamento (sus activos cuentan en el presupuesto de su departamento).                                                                                  | `validarCambios`                     |
| 3 | Un empleado con cuenta de usuario o con historial de asignaciones o mantenimientos no puede eliminarse.                                                                                                                           | `validarEliminacion`                 |

La cédula además debe ser única (`EmpleadoService`).

### Categoría — `Categoria.java`

| # | Regla                                                        | Método                     |
| - | ------------------------------------------------------------ | --------------------------- |
| 1 | La vida útil debe estar entre 1 y 50 años.                 | `validarVidaUtil`         |
| 2 | La tasa de depreciación anual debe estar entre 0 % y 100 %. | `validarTasaDepreciacion` |
| 3 | El stock mínimo no puede ser negativo.                      | `validarStockMinimo`      |
| 4 | Una categoría con activos asociados no puede eliminarse.    | `validarEliminacion`      |

Código y nombre de la categoría deben ser únicos (`CategoriaService`).

### Usuario — `Usuario.java`

| # | Regla                                                                                                                          | Método                       |
| - | ------------------------------------------------------------------------------------------------------------------------------ | ----------------------------- |
| 1 | La contraseña debe tener al menos 6 caracteres.                                                                               | `validarContrasena`         |
| 2 | Una cuenta con rol `EMPLEADO` debe estar vinculada a un empleado.                                                            | `validarRolEmpleado`        |
| 3 | El último administrador activo no puede desactivarse ni perder su rol.                                                        | `validarCambioDeRolOEstado` |
| 4 | No se puede eliminar al último administrador activo ni a un usuario con historial como gestor o responsable de mantenimiento. | `validarEliminacion`        |

Username y email deben ser únicos, y un empleado solo puede tener una cuenta (`UsuarioService`).

### Mantenimiento — `Mantenimiento.java`

| # | Regla                                                                                                                                  | Método                    |
| - | -------------------------------------------------------------------------------------------------------------------------------------- | -------------------------- |
| 1 | Solo un empleado activo puede reportar un mantenimiento.                                                                               | `Mantenimiento.reportar` |
| 2 | No se puede reportar mantenimiento de un activo dado de baja.                                                                          | `Mantenimiento.reportar` |
| 3 | El estado sigue el flujo `ABIERTO` → `EN_PROCESO` → `RESUELTO`; no se saltan estados y un mantenimiento resuelto no se reabre. | `cambiarEstado`          |
| 4 | Solo el empleado que tiene asignado el activo puede reportar su mantenimiento.                                                         | `validarReportante`      |

Al resolver el último mantenimiento pendiente, el activo vuelve a `DISPONIBLE` o `ASIGNADO` según tenga una asignación activa (`MantenimientoService`).

### Otras reglas

- Los empleados solo ven sus activos, asignaciones y mantenimientos, y son los únicos que reportan fallas.
- Las monedas distintas de USD se convierten automáticamente a USD mediante el adaptador de tipo de cambio.

## Autorización

| Operación                                                                  | ADMIN | GESTOR |         EMPLEADO         |
| --------------------------------------------------------------------------- | :---: | :----: | :-----------------------: |
| Gestión de usuarios, empleados y eliminación de departamentos/categorías |  Sí  |   No   |            No            |
| CRUD de activos, asignaciones y mantenimiento                               |  Sí  |  Sí  |    Solo lectura propia    |
| Reportar mantenimiento                                                      |  No   |   No   | Sí, solo activo asignado |
| Consultar perfil                                                            |  Sí  |  Sí  |            Sí            |
| Consultar datos de otros empleados                                          |  Sí  |  Sí  |            No            |

## Base de datos

La base configurada por defecto es `asset_management_db` y el script oficial es [`database.sql`](./database.sql), que crea las tablas y carga datos de prueba en una base vacía. No borra nada: si las tablas ya existen, da error y no cambia la base.

Al arrancar, la aplicación ejecuta `schema.sql`, que solo crea las tablas que falten y no borra datos.

Tablas principales: `usuarios`, `empleados`, `departamentos`, `categorias`, `activos`, `asignaciones` y `mantenimientos`.

## Configuración

Requisitos:

- JDK 25 (compatible con Java 21+).
- PostgreSQL 14 o superior.
- Maven Wrapper incluido.

Variables principales:

```text
DB_HOST
DB_PORT
DB_NAME
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
JWT_SECRET
JWT_EXPIRATION
TIPO_CAMBIO_API_URL
NOTIFICACIONES_EMAIL
ADMIN_USERNAME
ADMIN_PASSWORD
SERVER_PORT
```

Ejemplo para PostgreSQL:

```yaml
spring:
  r2dbc:
    url: r2dbc:postgresql://localhost:5432/asset_management_db
    username: postgres
    password: admin
```

Si PostgreSQL usa otro puerto (por ejemplo 5433), defina `DB_PORT` antes de ejecutar: `$env:DB_PORT="5433"` en PowerShell.

Ejecutar en Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Ejecutar en Linux/macOS:

```bash
./mvnw spring-boot:run
```

La aplicación inicia en `http://localhost:8080`. Swagger estará disponible en `http://localhost:8080/swagger-ui.html`.

## API REST

### Autenticación y perfil

| Método  | Endpoint               | Acceso      |
| -------- | ---------------------- | ----------- |
| `POST` | `/api/v1/auth/login` | Público    |
| `GET`  | `/api/v1/perfil`     | Autenticado |
| `PUT`  | `/api/v1/perfil`     | Autenticado |

### Usuarios

| Método    | Endpoint                  | Acceso |
| ---------- | ------------------------- | ------ |
| `GET`    | `/api/v1/usuarios`      | ADMIN  |
| `POST`   | `/api/v1/usuarios`      | ADMIN  |
| `GET`    | `/api/v1/usuarios/{id}` | ADMIN  |
| `PUT`    | `/api/v1/usuarios/{id}` | ADMIN  |
| `DELETE` | `/api/v1/usuarios/{id}` | ADMIN  |

### Empleados

| Método    | Endpoint                         | Acceso        |
| ---------- | -------------------------------- | ------------- |
| `GET`    | `/api/v1/empleados`            | ADMIN         |
| `POST`   | `/api/v1/empleados`            | ADMIN         |
| `GET`    | `/api/v1/empleados/directorio` | ADMIN, GESTOR |
| `GET`    | `/api/v1/empleados/{id}`       | ADMIN, GESTOR |
| `PUT`    | `/api/v1/empleados/{id}`       | ADMIN         |
| `DELETE` | `/api/v1/empleados/{id}`       | ADMIN         |

### Departamentos

| Método    | Endpoint                       | Acceso                    |
| ---------- | ------------------------------ | ------------------------- |
| `GET`    | `/api/v1/departamentos`      | ADMIN, GESTOR             |
| `POST`   | `/api/v1/departamentos`      | ADMIN                     |
| `GET`    | `/api/v1/departamentos/{id}` | ADMIN, GESTOR            |
| `PUT`    | `/api/v1/departamentos/{id}` | ADMIN                     |
| `DELETE` | `/api/v1/departamentos/{id}` | ADMIN                     |

### Categorías

| Método    | Endpoint                    | Acceso                  |
| ---------- | --------------------------- | ----------------------- |
| `GET`    | `/api/v1/categorias`      | ADMIN, GESTOR           |
| `POST`   | `/api/v1/categorias`      | ADMIN                   |
| `GET`    | `/api/v1/categorias/{id}` | ADMIN, GESTOR           |
| `PUT`    | `/api/v1/categorias/{id}` | ADMIN                   |
| `DELETE` | `/api/v1/categorias/{id}` | ADMIN                   |

### Activos

| Método    | Endpoint                            | Acceso                          |
| ---------- | ----------------------------------- | ------------------------------- |
| `POST`   | `/api/v1/activos`                 | ADMIN, GESTOR                   |
| `GET`    | `/api/v1/activos?estado={estado}` | ADMIN, GESTOR                   |
| `GET`    | `/api/v1/activos/{id}`            | Según asignación del empleado |
| `PUT`    | `/api/v1/activos/{id}`            | ADMIN, GESTOR                   |
| `PUT`    | `/api/v1/activos/{id}/estado`     | ADMIN, GESTOR                   |
| `DELETE` | `/api/v1/activos/{id}`            | ADMIN, GESTOR                   |

### Asignaciones

| Método  | Endpoint                                       | Acceso                         |
| -------- | ---------------------------------------------- | ------------------------------ |
| `POST` | `/api/v1/asignaciones`                       | ADMIN, GESTOR                  |
| `PUT`  | `/api/v1/asignaciones/{id}/devolver`         | ADMIN, GESTOR                  |
| `GET`  | `/api/v1/asignaciones`                       | ADMIN, GESTOR                  |
| `GET`  | `/api/v1/asignaciones/activo/{activoId}`     | ADMIN, GESTOR                  |
| `GET`  | `/api/v1/asignaciones/empleado/{empleadoId}` | ADMIN, GESTOR                  |
| `GET`  | `/api/v1/asignaciones/mis`                   | EMPLEADO                       |

### Mantenimientos

| Método  | Endpoint                               | Acceso                       |
| -------- | -------------------------------------- | ---------------------------- |
| `POST` | `/api/v1/mantenimientos`             | EMPLEADO                     |
| `GET`  | `/api/v1/mantenimientos`             | ADMIN, GESTOR, EMPLEADO      |
| `GET`  | `/api/v1/mantenimientos/{id}`        | Según propiedad del reporte |
| `PUT`  | `/api/v1/mantenimientos/{id}/estado` | ADMIN, GESTOR                |

## Uso de autenticación

Después de iniciar sesión, enviar el token en las solicitudes protegidas:

```http
Authorization: Bearer <token>
```

## Datos iniciales

La aplicación puede crear el usuario administrador configurado mediante `assetmanagement.security.default-admin`. Las credenciales por defecto son:

- Usuario: `admin`
- Contraseña: `admin123`

Cambiar estas credenciales en producción mediante variables de entorno.

## Pruebas

Ejecutar el conjunto de pruebas:

```powershell
.\mvnw.cmd test
```

Pruebas incluidas:

- `domain/ActivoDomainTest`: reglas del activo (costo, garantía, estados).
- `domain/ReglasNegocioDomainTest`: reglas de categoría, departamento (presupuesto), empleado (cédula ecuatoriana), usuario y mantenimiento.
- `application/AsignacionServiceTest`: asignación, rol del gestor y validación del presupuesto del departamento.

También se incluye una colección Postman: [`AssetManagement.postman_collection.json`](./AssetManagement.postman_collection.json) y una guía: [`GUIA-PRUEBAS-POSTMAN.md`](./GUIA-PRUEBAS-POSTMAN.md).
