# Reglas de negocio de AssetManagement

Este documento explica las reglas con las que empezó el proyecto, los arreglos que se hicieron después y todas las reglas que se cumplen hoy.

## 1. Cómo funcionan las reglas

Las reglas están en las clases del dominio (`domain/models`). El recorrido de una petición es este:

1. El **controlador** recibe la petición y revisa que los datos obligatorios estén completos.
2. El **servicio** busca en la base de datos lo que la regla necesita, por medio de los puertos de salida.
3. El **dominio** aplica la regla. Si no se cumple, lanza una excepción.
4. `GlobalExceptionHandler` convierte la excepción en una respuesta con un mensaje claro para la web.

| Excepción | Cuándo se usa | HTTP |
|---|---|:---:|
| `DatoInvalidoException` y sus hijas | Falta un dato o no es válido. | 400 |
| `ReglaNegocioException` y sus hijas, una por regla | La operación rompe una regla. | 400 |
| `ActivoNoDisponibleException` | El activo no está disponible para asignarse. | 400 |
| `RecursoNoEncontradoException` y sus hijas, una por modelo: `ActivoNoEncontradoException`, `AsignacionNoEncontradaException`, `CategoriaNoEncontradaException`, `DepartamentoNoEncontradoException`, `EmpleadoNoEncontradoException`, `MantenimientoNoEncontradoException` y `UsuarioNoEncontradoException` | El registro no existe. | 404 |

El dominio no usa Mono ni Flux. Los servicios llaman a la regla dentro del flujo reactivo y, si falla, el `Mono` termina en error y no se guarda nada.

### Una excepción por cada regla

Están en `domain/exception/reglas` (`ActivoNoDisponibleException` está en `domain/exception`). Heredan de `ReglaNegocioException` o de `DatoInvalidoException`, por eso `GlobalExceptionHandler` las atrapa sin un método para cada una. El nombre de la excepción aparece en el log.

| Modelo | Excepción | Regla |
|---|---|---|
| Activo | `CostoInvalidoException` | El costo del activo debe ser mayor a cero. |
| Activo | `FechaCompraInvalidaException` | La compra no puede ser futura ni posterior a la entrega del activo. |
| Activo | `GarantiaInvalidaException` | La garantía debe terminar después de la compra. |
| Activo | `ActivoNoDisponibleException` | Solo se asigna un activo en estado `DISPONIBLE`. |
| Activo | `ActivoNoEstaEnMantenimientoException` | Solo un activo en mantenimiento puede retomar su asignación. |
| Activo | `ReactivacionNoPermitidaException` | Un activo dado de baja no puede reactivarse. |
| Activo | `ActivoDadoDeBajaException` | Un activo dado de baja no puede ir a mantenimiento. |
| Activo | `AsignacionRequeridaException` | Un activo solo queda asignado por medio de una asignación. |
| Activo | `ActivoConAsignacionActivaException` | Con una asignación activa, el activo no puede liberarse ni darse de baja. |
| Activo | `ActivoConMantenimientoPendienteException` | Con un mantenimiento pendiente, el activo no puede habilitarse. |
| Activo | `BajaConReportePendienteException` | Con un reporte pendiente, el activo no puede darse de baja. |
| Activo | `ActivoConHistorialException` | Un activo con historial no se elimina. |
| Asignación | `EmpleadoInactivoException` | Solo se asigna a un empleado activo. |
| Asignación | `GestorInactivoException` | Quien asigna debe tener la cuenta activa. |
| Asignación | `PrestamoSinFechaLimiteException` | Un préstamo necesita fecha límite. |
| Asignación | `FechaLimiteSinPrestamoException` | Solo los préstamos tienen fecha límite. |
| Asignación | `FechaAsignacionInvalidaException` | La asignación no puede ser futura ni anterior a la compra. |
| Asignación | `FechaLimiteInvalidaException` | La fecha límite no puede ser anterior a la asignación ni haber pasado. |
| Asignación | `FechaDevolucionInvalidaException` | La devolución va entre la fecha de asignación y hoy. |
| Asignación | `AsignacionFinalizadaException` | Una asignación devuelta no se devuelve otra vez. |
| Asignación | `ActivoYaAsignadoException` | Un activo solo tiene una asignación activa. |
| Asignación | `RolNoPuedeAsignarException` | Solo ADMIN o GESTOR pueden asignar activos. |
| Asignación | `AsignacionConMantenimientoPendienteException` | No se asigna un activo con mantenimiento pendiente. |
| Departamento | `PresupuestoInsuficienteException` | El costo del activo no puede superar el presupuesto disponible. |
| Departamento | `PresupuestoMenorAlConsumoException` | El presupuesto no puede bajar de lo ya invertido en activos. |
| Departamento | `DepartamentoConEmpleadosException` | Un departamento con empleados no se elimina. |
| Categoría | `VidaUtilInvalidaException` | La vida útil va de 1 a 50 años. |
| Categoría | `TasaDepreciacionInvalidaException` | La tasa debe ser mayor a 0 % y no pasar de 100 %. |
| Categoría | `StockMinimoInvalidoException` | El stock mínimo no puede ser negativo. |
| Categoría | `CategoriaConActivosException` | Una categoría con activos no se elimina. |
| Empleado | `CedulaInvalidaException` | La cédula debe ser ecuatoriana y válida. |
| Empleado | `EmpleadoConActivosAsignadosException` | Un empleado con activos asignados no puede desactivarse. |
| Empleado | `CambioDepartamentoNoPermitidoException` | Un empleado con activos asignados no cambia de departamento. |
| Empleado | `EmpleadoConCuentaException` | Un empleado con cuenta de usuario no se elimina. |
| Empleado | `EmpleadoConHistorialException` | Un empleado con historial no se elimina. |
| Usuario | `ContrasenaInvalidaException` | La contraseña tiene entre 6 y 72 caracteres. |
| Usuario | `CuentaSinEmpleadoException` | Una cuenta con rol EMPLEADO debe estar vinculada a un empleado. |
| Usuario | `UltimoAdministradorException` | Siempre debe quedar un administrador activo. |
| Usuario | `UsuarioConHistorialException` | Un usuario con historial no se elimina. |
| Usuario | `VinculoConEmpleadoInactivoException` | Una cuenta no se vincula a un empleado desactivado. |
| Usuario | `EmpleadoYaTieneCuentaException` | Cada empleado tiene una sola cuenta. |
| Mantenimiento | `ReportanteInactivoException` | Solo un empleado activo puede reportar. |
| Mantenimiento | `MantenimientoResueltoException` | Un mantenimiento resuelto no se reabre. |
| Mantenimiento | `CambioEstadoInvalidoException` | El mantenimiento avanza ABIERTO, EN_PROCESO, RESUELTO, sin saltos. |
| Mantenimiento | `ReportanteNoAutorizadoException` | Solo reporta el empleado que tiene el activo. |
| Mantenimiento | `ActivoConReporteAbiertoException` | Un activo solo tiene un reporte sin resolver a la vez. |
| Varios modelos | `DatoDuplicadoException` | Los códigos, nombres, series, cédulas, usuarios y correos no se repiten. |

## 2. Reglas iniciales

Son las cuatro reglas clave de `especificaciones_de_la_arquitectura_assetmanagement.md`.

| # | Regla pedida | Cómo está hoy | Estado |
|:---:|---|---|---|
| 1 | Solo se asigna un activo en estado `DISPONIBLE`. | `Activo.validarDisponibleParaAsignacion` rechaza los demás estados. | Cumplida |
| 2 | Controlar el presupuesto máximo del departamento y avisar si se supera. | La asignación se **rechaza** si el costo supera lo disponible. No se envía un aviso aparte. | Cumplida con un cambio |
| 3 | Convertir a dólares los activos comprados en otra moneda. | Se consulta una API de tipo de cambio al registrar y al editar. | Cumplida |
| 4 | Generar constancias al asignar, devolver o enviar a mantenimiento. | Se generan al asignar y al devolver, pero solo se escriben en el log. | Parcial |

## 3. Arreglos realizados

| Fecha | Antes | Ahora | Commit |
|---|---|---|---|
| 08/12/2026 | Se podía guardar una garantía que terminaba antes de la compra. | El fin de garantía debe ser posterior a la compra. | `7c33b09` |
| 08/12/2026 | El presupuesto se revisaba al registrar el activo y luego dejó de revisarse. | Se valida al asignar, con el departamento del empleado, y lo consumido se actualiza al asignar y al devolver. | `baa7a3a` |
| 08/12/2026 | Muchas reglas estaban en los servicios. | Cada entidad tiene sus propias reglas en el dominio. | `171a60e` |
| 08/12/2026 | La cédula solo debía ser única. | Debe ser una cédula ecuatoriana válida, con dígito verificador. | `171a60e` |
| 29/12/2026 | No se calculaba la depreciación. | Se calcula año por año, desde la compra hasta hoy. | `6f48842` |
| 29/12/2026 | El costo se convertía a dólares, pero quedaba con la moneda original. Al editar no se convertía. | Costo y moneda se guardan siempre en USD, al registrar y al editar. | `6f48842` |
| 29/12/2026 | El backend era bloqueante (JPA y Spring MVC). | Todo el recorrido usa Mono y Flux (R2DBC y WebFlux). Las reglas no cambiaron. | `11645c7` |
| 29/12/2026 | Una cuenta desactivada recibía "Error interno del servidor". | Recibe "Tu cuenta está desactivada". | `695e0f0` |
| 30/12/2026 | Se aceptaban fechas imposibles, reportes repetidos y dos asignaciones a la vez que pasaban el presupuesto. | Cada caso se rechaza con un mensaje claro. | Sin commit |
| 30/12/2026 | Cambiar el propio username cerraba el acceso, y un empleado desactivado podía entrar. | El token usa el id de la cuenta, y desactivar al empleado también cierra su acceso. | Sin commit |

## 4. Reglas actuales por entidad

### Activo

| Regla | Dónde está |
|---|---|
| El costo debe ser mayor a cero. | `Activo.nuevo` |
| La fecha de compra no puede ser futura ni, si está asignado, posterior a la entrega. | `Activo.nuevo`, `Asignacion.validarFechaDeCompra` |
| El fin de garantía debe ser posterior a la compra. La garantía es opcional. | `Activo.nuevo` |
| Solo se asigna si está `DISPONIBLE`. | `validarDisponibleParaAsignacion` |
| Dado de baja, no puede reactivarse. | `liberarDeAsignacion` |
| Dado de baja, no puede ir a mantenimiento. | `pasarAMantenimiento` |
| El código de inventario y el número de serie son únicos. | `ActivoService` |
| Solo pasa a `ASIGNADO` por medio de una asignación. | `ActivoService` |
| Con una asignación activa, no puede liberarse ni darse de baja. | `ActivoService` |
| Con un mantenimiento pendiente, no puede habilitarse. | `ActivoService` |
| Con un reporte pendiente, no puede darse de baja. | `ActivoService` |
| Al terminar el mantenimiento, vuelve a quien lo tenía asignado. | `retomarAsignacion` |
| Si está asignado y sube su costo, se revisa otra vez el presupuesto. | `ActivoService` |
| Con historial de asignaciones o mantenimientos, no se elimina. | `ActivoService` |

### Asignación

| Regla | Dónde está |
|---|---|
| El empleado y el gestor deben estar activos. | `Asignacion.nueva` |
| Un préstamo necesita fecha límite, y solo los préstamos la tienen. | `Asignacion.nueva` |
| La fecha límite no puede ser anterior a la asignación. | `Asignacion.nueva` |
| La fecha límite de un préstamo nuevo no puede haber pasado. | `Asignacion.nueva` |
| La asignación no puede ser futura ni anterior a la compra. | `Asignacion.nueva` |
| La devolución va entre la asignación y hoy. | `registrarDevolucion` |
| Si el equipo estaba en mantenimiento, sigue en mantenimiento al devolverlo. | `registrarDevolucion` |
| Una asignación devuelta no se devuelve otra vez. | `registrarDevolucion` |
| Un activo solo tiene una asignación activa. | `AsignacionService` |
| Solo `ADMIN` o `GESTOR` pueden asignar. | `AsignacionService` |
| No se asigna un activo con mantenimiento pendiente. | `AsignacionService` |

Asignar y devolver son transacciones: si un paso falla, no se guarda ninguno.

### Departamento

| Regla | Dónde está |
|---|---|
| El costo del activo no puede superar el presupuesto disponible. | `validarPresupuestoDisponible` |
| El presupuesto no puede bajar de lo ya invertido en activos. | `validarNuevoPresupuesto` |
| Con empleados, no se elimina. | `validarEliminacion` |
| El código y el nombre son únicos. | `DepartamentoService` |

**Ejemplo:** un departamento tiene un presupuesto de 3000 USD y ya usó 1000 USD, así que le quedan 2000 USD. Un activo de 2500 USD se rechaza y uno de 2000 USD se acepta.

### Empleado

| Regla | Dónde está |
|---|---|
| La cédula debe ser ecuatoriana y válida: 10 dígitos, provincia 01 a 24 (o 30), tercer dígito menor a 6 y dígito verificador correcto. | `validarCedula` |
| Con activos asignados, no puede desactivarse ni cambiar de departamento. | `validarCambios` |
| Con cuenta de usuario o historial, no se elimina. | `validarEliminacion` |
| El empleado del último administrador no puede desactivarse. | `validarDesactivacion` |
| La cédula es única. | `EmpleadoService` |

### Categoría

| Regla | Dónde está |
|---|---|
| La vida útil va de 1 a 50 años. | `validarVidaUtil` |
| La tasa de depreciación debe ser mayor a 0 % y no pasar del 100 %. | `validarTasaDepreciacion` |
| El stock mínimo no puede ser negativo. | `validarStockMinimo` |
| Con activos asociados, no se elimina. | `validarEliminacion` |
| El código y el nombre son únicos. | `CategoriaService` |

### Usuario

| Regla | Dónde está |
|---|---|
| La contraseña tiene entre 6 y 72 caracteres. | `validarContrasena` |
| Una cuenta `EMPLEADO` debe estar vinculada a un empleado. | `validarRolEmpleado` |
| El último administrador activo no puede desactivarse ni cambiar de rol. | `validarCambioDeRolOEstado` |
| No se elimina al último administrador activo ni a un usuario con historial. | `validarEliminacion` |
| El username y el email son únicos sin distinguir mayúsculas, y cada empleado tiene una sola cuenta. | `UsuarioService` |
| Si el empleado vinculado está desactivado, la cuenta no puede entrar. | `UsuarioDetailsService` |

### Mantenimiento

| Regla | Dónde está |
|---|---|
| Solo un empleado activo puede reportar. | `Mantenimiento.reportar` |
| No se reporta un activo dado de baja. | `Mantenimiento.reportar` |
| Un activo solo tiene un reporte sin resolver a la vez. | `validarSinReporteAbierto` |
| Si el activo está asignado, el reporte debe ser del empleado que lo tiene. | `validarReportante` |
| El estado avanza `ABIERTO` → `EN_PROCESO` → `RESUELTO`, sin saltos ni retrocesos. | `cambiarEstado` |
| Al resolver el último pendiente, el activo vuelve a `ASIGNADO` o `DISPONIBLE`. | `MantenimientoService` |

### Depreciación

| Regla | Dónde está |
|---|---|
| Se usa línea recta: cada año se descuenta el mismo porcentaje del costo. | `Depreciacion.calcular` |
| La tasa y la vida útil salen de la categoría del activo. | `Depreciacion.calcular` |
| Los años incompletos se calculan por días. | `Depreciacion.calcular` |
| El valor del activo nunca baja de cero. | `Depreciacion.calcular` |

**Ejemplo:** un vehículo de 20 000 USD comprado el 01/01/2025, con una tasa del 20 %:

| Al cierre de | Se deprecia en el año | Valor del activo |
|:---:|---:|---:|
| 2025 | 4 000 USD | 16 000 USD |
| 2026 | 4 000 USD | 12 000 USD |

**Tasas de referencia.** Son los máximos deducibles en Ecuador según el Reglamento a la Ley de Régimen Tributario Interno, art. 28, numeral 6 ([texto](https://derechoecuador.com/depreciaciones-de-activos-fijos/)):

| Tipo de bien | Máximo anual | Vida útil |
|---|:---:|:---:|
| Equipos de cómputo y software | 33 % | 3 años |
| Vehículos y equipos de transporte | 20 % | 5 años |
| Instalaciones, maquinarias, equipos y muebles | 10 % | 10 años |
| Inmuebles, excepto terrenos | 5 % | 20 años |

## 5. Quién puede hacer qué

| Acción | ADMIN | GESTOR | EMPLEADO |
|---|:---:|:---:|:---:|
| Administrar usuarios y empleados | Sí | No | No |
| Crear, editar o eliminar departamentos y categorías | Sí | No | No |
| Administrar activos y asignaciones | Sí | Sí | No |
| Reportar mantenimiento | No | No | Solo de sus activos |
| Cambiar el estado de un mantenimiento | Sí | Sí | No |
| Ver activos, asignaciones y mantenimientos | Todos | Todos | Solo los suyos |
| Ver departamentos y categorías | Sí | Sí | No |

## 6. Lo que falta

- **Avisos por correo:** las constancias solo se escriben en el log; no se envían correos.
- **Constancia de mantenimiento:** la regla inicial 4 la pide y todavía no se genera.
- **Garantía vencida:** el aviso está programado, pero nada lo ejecuta.
- **Stock mínimo:** se guarda, pero no avisa cuando quedan pocos activos disponibles.

## 7. Cómo comprobarlas

```powershell
.\mvnw.cmd test
```

| Pruebas | Qué revisan |
|---|---|
| `ReglasNegocioDomainTest` | Categoría, departamento, empleado, usuario y mantenimiento |
| `ActivoDomainTest` | Activo |
| `ExcepcionPorReglaTest` | Que cada regla lance su propia excepción |
| `DepreciacionDomainTest` | Depreciación |
| `AsignacionServiceTest` | Asignación, devolución y presupuesto |
| `ServiciosReactivosTest` | Conversión a dólares y flujos con Mono y Flux |
