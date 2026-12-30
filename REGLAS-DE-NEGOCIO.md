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
| `DatoInvalidoException` | Falta un dato o no es válido. | 400 |
| `ReglaNegocioException` | La operación rompe una regla. | 400 |
| `ActivoNoDisponibleException` | El activo no está disponible para asignarse. | 400 |
| `RecursoNoEncontradoException`, `CategoriaNoEncontradaException` | El registro no existe. | 404 |

El dominio no usa Mono ni Flux. Los servicios llaman a la regla dentro del flujo reactivo y, si falla, el `Mono` termina en error y no se guarda nada.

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

## 4. Reglas actuales por entidad

### Activo

| Regla | Dónde está |
|---|---|
| El costo debe ser mayor a cero. | `Activo.nuevo` |
| El fin de garantía debe ser posterior a la compra. La garantía es opcional. | `Activo.nuevo` |
| Solo se asigna si está `DISPONIBLE`. | `validarDisponibleParaAsignacion` |
| Dado de baja, no puede reactivarse. | `liberarDeAsignacion` |
| Dado de baja, no puede ir a mantenimiento. | `pasarAMantenimiento` |
| El código de inventario y el número de serie son únicos. | `ActivoService` |
| Solo pasa a `ASIGNADO` por medio de una asignación. | `ActivoService` |
| Con una asignación activa, no puede liberarse ni darse de baja. | `ActivoService` |
| Con un mantenimiento pendiente, no puede habilitarse. | `ActivoService` |
| Con historial de asignaciones o mantenimientos, no se elimina. | `ActivoService` |

### Asignación

| Regla | Dónde está |
|---|---|
| El empleado y el gestor deben estar activos. | `Asignacion.nueva` |
| Un préstamo necesita fecha límite, y solo los préstamos la tienen. | `Asignacion.nueva` |
| La fecha límite no puede ser anterior a la asignación. | `Asignacion.nueva` |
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
| La cédula es única. | `EmpleadoService` |

### Categoría

| Regla | Dónde está |
|---|---|
| La vida útil va de 1 a 50 años. | `validarVidaUtil` |
| La tasa de depreciación no puede ser negativa ni pasar del 100 %. | `validarTasaDepreciacion` |
| El stock mínimo no puede ser negativo. | `validarStockMinimo` |
| Con activos asociados, no se elimina. | `validarEliminacion` |
| El código y el nombre son únicos. | `CategoriaService` |

### Usuario

| Regla | Dónde está |
|---|---|
| La contraseña tiene al menos 6 caracteres. | `validarContrasena` |
| Una cuenta `EMPLEADO` debe estar vinculada a un empleado. | `validarRolEmpleado` |
| El último administrador activo no puede desactivarse ni cambiar de rol. | `validarCambioDeRolOEstado` |
| No se elimina al último administrador activo ni a un usuario con historial. | `validarEliminacion` |
| El username y el email son únicos, y cada empleado tiene una sola cuenta. | `UsuarioService` |

### Mantenimiento

| Regla | Dónde está |
|---|---|
| Solo un empleado activo puede reportar. | `Mantenimiento.reportar` |
| No se reporta un activo dado de baja. | `Mantenimiento.reportar` |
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

## 5. Quién puede hacer qué

| Acción | ADMIN | GESTOR | EMPLEADO |
|---|:---:|:---:|:---:|
| Administrar usuarios y empleados | Sí | No | No |
| Crear, editar o eliminar departamentos y categorías | Sí | No | No |
| Administrar activos y asignaciones | Sí | Sí | No |
| Reportar mantenimiento | Sí | Sí | Solo de sus activos |
| Cambiar el estado de un mantenimiento | Sí | Sí | No |
| Ver activos, asignaciones y mantenimientos | Todos | Todos | Solo los suyos |

## 6. Lo que falta

- **Avisos por correo:** las constancias solo se escriben en el log; no se envían correos.
- **Constancia de mantenimiento:** la regla inicial 4 la pide y todavía no se genera.
- **Garantía vencida:** el aviso está programado, pero nada lo ejecuta.
- **Stock mínimo:** se guarda, pero no avisa cuando quedan pocos activos disponibles.
- **Costo de un activo ya asignado:** si se edita, no se vuelve a revisar el presupuesto. Lo consumido se actualiza en la siguiente asignación o devolución del departamento.

## 7. Cómo comprobarlas

```powershell
.\mvnw.cmd test
```

| Pruebas | Qué revisan |
|---|---|
| `ReglasNegocioDomainTest` | Categoría, departamento, empleado, usuario y mantenimiento |
| `ActivoDomainTest` | Activo |
| `DepreciacionDomainTest` | Depreciación |
| `AsignacionServiceTest` | Asignación, devolución y presupuesto |
| `ServiciosReactivosTest` | Conversión a dólares y flujos con Mono y Flux |
