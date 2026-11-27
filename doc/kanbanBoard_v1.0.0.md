# Documentación Funcional — Kanban Board (`kanbanBoard`)

## 1. Control de Versiones del Documento

| Versión | Fecha | Autor | Descripción de Cambios |
|---|---|---|---|
| `v1.0.0` | `2026-11-27` | Frontuari, C.A. | Emisión inicial de la documentación funcional del plugin Kanban Board (`kanbanBoard` `12.0.0.qualifier`) para iDempiere v12, basada en auditoría de código fuente y los 21 paquetes `2Pack` (`1.0.0` a `11.0.1`). |

---

## 2. Alcance Funcional y Casos de Uso

El módulo **`kanbanBoard`** añade a iDempiere v12 tableros visuales interactivos basados en metodología **Kanban** completamente configurables desde el Diccionario de Aplicación.

### Casos de Uso Principales
1. **Seguimiento Visual de Flujos Operativos:** Monitoreo en tiempo real de Solicitudes de Soporte (`R_Request`), Órdenes de Venta/Compra (`C_Order`), Órdenes de Manufactura (`PP_Order`), Facturas (`C_Invoice`), Tickets de Despacho o cualquier entidad personalizada de iDempiere.
2. **Transición de Estados mediante *Drag & Drop*:** Arrastrar una tarjeta entre columnas actualiza automáticamente la columna de estado de la tabla o dispara las acciones documentales (`DocAction`: Preparar, Completar, Cerrar, Anular) con control transaccional.
3. **Control de Límites WIP y Prioridades Visuales:** Resalta con colores las tarjetas según reglas de prioridad (`KDB_KanbanPriority`) y alerta cuando una columna alcanza su límite máximo de tarjetas en proceso (*Work In Progress*).
4. **Agrupación por Carriles Horizontales (*Swimlanes*):** Segmenta el tablero por una dimensión adicional (ej. Responsable, Organización, Categoría, Prioridad o Cliente) mediante `KDB_KanbanSwimlanes`.
5. **Filtros Dinámicos y Procesos Contextuales:** Permite filtrar tarjetas en vivo (`KDB_Parameter`), abrir el registro fuente con un clic (Zoom) y ejecutar procesos ERP (`KDB_KanbanProcess`) directamente desde el tablero, una columna o una tarjeta.
6. **Pantallas de Monitoreo con Auto-Refresco:** Actualización automática configurable en milisegundos mediante `KDB_KanbanBoard_RefreshInterval`.

---

## 3. Prerrequisitos y Parametrización Inicial en iDempiere

### 3.1 Diccionario de Aplicación (Ventana, Pestañas y Formularios)

Al activarse el bundle y aplicarse los 21 `2Pack`, quedan disponibles:
- **Ventana:** **Kanban Board Configuration** con las pestañas:
  1. `Kanban Board` (`KDB_KanbanBoard`) — Tabla origen (`AD_Table_ID`), columna de agrupación/estado (`KDB_ColumnTable_ID`), cláusula `WHERE`, ordenamiento (`OrderByClause`), plantilla/campos de la tarjeta y resumen.
  2. `Kanban Status` (`KDB_KanbanStatus`) — Columnas del tablero, secuencia, máximo de tarjetas (WIP), estilo/color e indicador de estado impreso/visible.
  3. `Kanban Priority` (`KDB_KanbanPriority`) — Reglas de prioridad con color y valores mínimo/máximo.
  4. `Kanban Process` (`KDB_KanbanProcess`) — Procesos (`AD_Process_ID`) ejecutables a nivel de tablero, columna o tarjeta.
  5. `Kanban Parameter` (`KDB_Parameter`) — Parámetros de filtro dinámico visibles en la barra superior del tablero.
  6. `Kanban Swimlanes` (`KDB_KanbanSwimlanes`) — Configuración de carriles horizontales.
  7. `Kanban Control Access` (`KDB_KanbanControlAccess`) — Roles autorizados a visualizar/operar el tablero.
- **Formularios ZK (2):**
  1. **Kanban Board** (`org.kanbanboard.webui.apps.form.WKanbanBoard`) — Tablero visual operativo para usuarios finales.
  2. **Kanban Status Configuration** (`org.kanbanboard.webui.apps.form.WKanbanStatus`) — Editor visual rápido de estados/columnas del tablero.

### 3.2 Configuración de Variables `MSysConfig`

| Variable | Defecto | Nivel | Uso Funcional |
|---|---|---|---|
| `KDB_KanbanBoard_RefreshInterval` | `0` *(desactivado)* | Compañía / Org | Intervalo de auto-refresco automático del tablero en **milisegundos** (ej. `30000` para refrescar cada 30 segundos). |
| `KDB_GROUP_PARAMETERS` | `Y` (`true`) | Compañía | Si es `Y` y el tablero tiene más de 1 parámetro, agrupa los filtros en un botón emergente *Quick Filter*; si es `N`, muestra todos los campos en línea. |

### 3.3 Permisos y Roles Requeridos
Tras ejecutar **Role Access Update**:
- **Administradores / Consultores:** Acceso a *Kanban Board Configuration*, proceso *Create Statuses in Kanban Board* y formulario *Kanban Status Configuration*.
- **Usuarios Finales:** Acceso al formulario **Kanban Board**, permiso de lectura/escritura sobre la tabla origen y registro de su rol en la pestaña **Kanban Control Access** del tablero correspondiente.

---

## 4. Manual Operativo Paso a Paso

### Paso 1: Configurar un Nuevo Tablero Kanban
1. Abrir **Kanban Board Configuration** y crear un registro en la pestaña **Kanban Board**:
   - Seleccionar la **Tabla (`AD_Table_ID`)** (ej. `R_Request` o `C_Order`) y la **Columna de Estado (`KDB_ColumnTable_ID`)** (ej. `R_Status_ID` o `DocStatus`).
   - Definir opcionalmente `WhereClause` (para filtrar registros activos/pendientes), `OrderByClause` y los campos/texto HTML a renderizar en cada tarjeta.
2. Ejecutar el botón **Create Statuses in Kanban Board** (`CreateStatusProcess`) para generar automáticamente las columnas en **Kanban Status** a partir de la referencia/lista de la columna seleccionada.
3. Ajustar el orden, visibilidad, colores y límite máximo de tarjetas en **Kanban Status** (o mediante el formulario interactivo **Kanban Status Configuration**).
4. *(Opcional)* Configurar reglas de color en **Kanban Priority**, procesos en **Kanban Process**, filtros dinámicos en **Kanban Parameter** y carriles horizontales en **Kanban Swimlanes**.
5. Asignar los roles permitidos en **Kanban Control Access**.

### Paso 2: Operación Diaria en el Formulario `Kanban Board`
1. Abrir el formulario **Kanban Board** (`WKanbanBoard`) desde el menú y elegir el tablero deseado en el selector superior.
2. Si existen parámetros configurados (`KDB_Parameter`), aplicar filtros mediante el botón **Quick Filter** (o directamente en la barra superior si `KDB_GROUP_PARAMETERS = N`) y pulsar **Refresh** cuando se desee recargar manualmente.
3. Si hay carriles (*Swimlanes*) configurados, seleccionarlos para agrupar las tarjetas horizontalmente.
4. **Mover tarjetas (*Drag & Drop*):** Arrastrar una tarjeta de una columna a otra:
   - Para tablas estándar, actualiza y guarda la columna de estado correspondiente.
   - Para documentos `DocAction` (columna `DocStatus`), `DocumentStatusController` dispara automáticamente la transición documental correspondiente; si la transición no es válida o falla una validación del documento, muestra el mensaje de error y revierte la tarjeta a su columna original.
5. **Zoom y Procesos Contextuales:** Hacer clic en el enlace de la tarjeta para abrir el registro en su ventana estándar de iDempiere, o invocar los procesos configurados en `KDB_KanbanProcess` (a nivel de tablero, estado o tarjeta individual).

### Validaciones y Mensajes de Error Comunes (Evidencia en Código)

| Mensaje / Excepción | Origen | Causa y Solución |
|---|---|---|
| `KDB_NoStatuses` | `WKanbanBoard.java` | El tablero no tiene estados/columnas activos configurados. Ejecute *Create Statuses in Kanban Board*. |
| `KDB_MissingComplete` | `KanbanBoard.java` | Configuración incompleta en el tablero seleccionado antes de cargar tarjetas. |
| `ActionNotAllowedHere` | `MKanbanBoard.java` | La transición o acción solicitada no está permitida en la columna destino. |
| `KDB_InvalidPriority` / `KDB_SaveErrorStatuses` | `MKanbanBoard.java` | Error de configuración en reglas de prioridad o al guardar los estados del tablero. |
| `AccessCannotDelete` | `WKanbanStatus.java` | El rol actual no posee permisos para eliminar un estado desde *Kanban Status Configuration*. |
| *Mensaje de `DocAction.getProcessMsg()`* | `DocumentStatusController.java` | Error devuelto por el motor documental de iDempiere al intentar completar/anular/cerrar el documento arrastrado (ej. período contable cerrado o falta de stock). |

---

## 5. Glosario de Procesos, Reportes y Formatos (JasperReports)

### 5.1 Procesos Java Registrados (1 clase)

| Clase Java | Código / Nombre (`AD_Process`) | Descripción Funcional |
|---|---|---|
| `org.kanbanboard.process.CreateStatusProcess` | `KDB_CreateStatusProcess` (*Create Statuses in Kanban Board*) | Genera automáticamente los registros de `KDB_KanbanStatus` para un tablero leyendo los valores válidos de la columna de estado configurada (`AD_Column` / `AD_Reference`). |

### 5.2 Formularios ZK Registrados (2 clases)
- **`org.kanbanboard.webui.apps.form.WKanbanBoard`** — *Kanban Board* (tablero visual interactivo con drag & drop, filtros, swimlanes, procesos y auto-refresco).
- **`org.kanbanboard.webui.apps.form.WKanbanStatus`** — *Kanban Status Configuration* (editor visual de columnas/estados del tablero).

### 5.3 Reportes y Formatos JasperReports (`.jrxml` / `.jasper`)
- Este plugin **no define ni embebe archivos `.jrxml` ni `.jasper`**; no obstante, cualquier reporte o proceso Jasper existente en iDempiere puede vincularse como acción invocable desde un tablero mediante la pestaña **Kanban Process (`KDB_KanbanProcess`)**.
