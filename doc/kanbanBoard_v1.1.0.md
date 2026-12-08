# Documentación Funcional — Kanban Board (`kanbanBoard`)

## Control de Versiones del Documento

| Versión | Fecha | Commit | Autor | Tipo SemVer | Descripción de Cambios |
|---|---|---|---|---|---|
| `v1.0.0` | `2026-11-27` | `5254a48` | `Frontuari, C.A.` | `Inicial` | Emisión inicial de la documentación funcional del plugin Kanban Board (`kanbanBoard` `12.0.0.qualifier`) para iDempiere v12, basada en auditoría de código fuente y los 21 paquetes `2Pack` (`1.0.0` a `11.0.1`). |
| `v1.0.1` | `2026-11-29` | `ea30f93` | `Frontuari, C.A.` | `Patch` | Remediación técnica: propiedad `<revision>` en `pom.xml`, declaración explícita de `Service-Component` en `MANIFEST.MF`, corrección de defectos SQL/regex/JDBC/NPE/estado en `KanbanSQLUtils`, modelos `MKanban*`, controladores y formularios ZK (`WKanbanBoard`, `WKanbanStatus`). |
| `v1.1.0` | `2026-12-08` | `6d86835` | `Jorge Colmenarez` | `Minor` | Modernización integral UI/UX en ZK: nueva hoja de estilos aislada `kanbanboard.css` con soporte nativo de Modo Claro y Modo Oscuro (`theme-frontuari`), tarjetas redondeadas con efecto *cursor hover expands*, barra superior de `%` de cumplimiento con animación de recarga y brillo (`MKanbanCard`), menú contextual moderno de clic derecho con iconos semánticos y acción rápida *Zoom*, y selectores estilizados basados en `Combobox`. |

---

## 1. Alcance Funcional y Casos de Uso

El módulo **`kanbanBoard`** añade a iDempiere v12 tableros visuales interactivos basados en metodología **Kanban** completamente configurables desde el Diccionario de Aplicación, con una interfaz de tablero de control moderna compatible con Modo Claro y Modo Oscuro.

### Casos de Uso Principales
1. **Seguimiento Visual de Flujos Operativos y CRM:** Monitoreo en tiempo real de Oportunidades (`C_Opportunity`), Clientes Potenciales (`FTU_Lead`), Solicitudes (`R_Request`), Actividades (`C_ContactActivity`), Órdenes (`C_Order`), Órdenes de Manufactura (`PP_Order`), Facturas (`C_Invoice`) o cualquier entidad personalizada de iDempiere.
2. **Indicador Visual de Cumplimiento por Tarjeta (`v1.1.0`):** Barra de progreso animada en la parte superior de cada tarjeta que refleja el `%` de avance o probabilidad con 5 niveles cromáticos semánticos (`0%`, inicial, en desarrollo, avanzado y `100%`).
3. **Transición de Estados mediante *Drag & Drop*:** Arrastrar una tarjeta entre columnas actualiza automáticamente la columna de estado de la tabla o dispara las acciones documentales (`DocAction`: Preparar, Completar, Cerrar, Anular) con control transaccional y recarga visual animada.
4. **Control de Límites WIP y Prioridades Visuales:** Resalta con borde lateral de color las tarjetas según reglas de prioridad (`KDB_KanbanPriority`) y alerta visualmente en el encabezado cuando una columna supera su límite máximo WIP (`isExceed()`).
5. **Agrupación por Carriles Horizontales (*Swimlanes*):** Segmenta el tablero por una dimensión adicional (ej. Responsable, Organización, Categoría, Prioridad o Cliente) mediante `KDB_KanbanSwimlanes`.
6. **Filtros Dinámicos y Procesos Contextuales:** Permite filtrar tarjetas en vivo (`KDB_Parameter`) con contador de filtros activos, abrir el registro fuente mediante doble clic o menú contextual (*Zoom*) y ejecutar procesos ERP (`KDB_KanbanProcess`) a nivel de tablero, columna o tarjeta individual.
7. **Pantallas de Monitoreo con Auto-Refresco y Modo Oscuro:** Actualización automática configurable en milisegundos mediante `KDB_KanbanBoard_RefreshInterval` y adaptación automática a `html[data-ftu-theme="dark"]` (`theme-frontuari`) u otros temas oscuros estándar.

---

## 2. Cambios Incorporados en `v1.1.0`

| Categoría | Elemento / Archivo | Cambio Aplicado (Evidencia en Diff `ea30f93..6d86835`) | Impacto Operativo |
|---|---|---|---|
| **Estilos ZK / CSS** | `src/org/kanbanboard/webui/css/kanbanboard.css` *(nuevo, 1411L)* | Creación de hoja de estilos encapsulada (`.kdb-board-root`, `.kdb-menupopup`, `.kdb-filter-popup`, `.z-combobox-popup:has(.kdb-comboitem)`): barra de control moderna, tarjetas redondeadas (`12px`) con efecto *cursor hover expands* (`translateY(-4px) scale(1.032)`), animación de entrada escalonada (`kdbCardFadeSlide` con `fill-mode: backwards`), barra de progreso superior animada (`kdbProgressReload` + *shimmer* `kdbProgressShimmer`), soporte nativo de Modo Oscuro (`html[data-ftu-theme="dark"]` + adaptación de colores inline de plantillas HTML), menú contextual SaaS, corrección de visibilidad del icono *Refresh* sobre `theme-frontuari`, y soporte `@media (prefers-reduced-motion: reduce)`. | Interfaz de tablero ejecutivo limpia, legible y coherente tanto en Modo Claro como en Modo Oscuro, sin afectar el estilo de otras ventanas de iDempiere. |
| **Modelo** | `src/org/kanbanboard/model/MKanbanCard.java` | Limpieza de `parseHTML(String)` eliminando envolturas `<html><body>` inválidas dentro de ZK y usando `<div class="kdb-card-html help-content">`. Adición de métodos públicos retrocompatibles `getCompletionPercentage()`, `getCompletionPercentage(String)` y `resolveProgressTierClass(int)` para calcular el `%` (`0..100`) y su nivel cromático (`kdb-prog-zero/low/mid/high/done`) sin consultas SQL adicionales. | Muestra automáticamente el avance real en la barra superior de cada tarjeta: primero desde columnas del PO (`Probability`, `CompletionPct`, `PercentComplete`, `Progress`, `KDB_Progress`), luego atributo HTML opcional `data-kdb-progress="NN"`, y como respaldo por progresión de etapas del embudo. |
| **Forma ZK** | `src/org/kanbanboard/webui/apps/form/WKanbanBoard.java` | Inyección de `kanbanboard.css` desde classpath mediante `org.zkoss.zul.Style` con caché `volatile` (`attachKanbanStylesheet` / `loadKanbanStylesheet`). Reemplazo de `Listbox` nativos por `Combobox` estilizados (`configureModernDropdown`, `setAutocomplete(true)`, `setAutodrop(false)`, `setInstantSelect(false)` — compatibles con `ValidateReadonlyComponent`). Renderizado de cabecera de columna con píldora contadora (`appendColumnHeaderContent`), barra de progreso superior (`buildProgressBar`), contador de filtros activos (`countActiveParameters`), corrección del estado `isExceed()`, iconos/colores semánticos en procesos del menú contextual (`resolveProcessIconSclass`, `resolveProcessItemSclass`), acción rápida *Zoom* con clic derecho, ocultamiento de opciones *Move* cuando el tablero no tiene columna de prioridad, e IDs únicos por `windowNo` para evitar colisiones entre pestañas. | Navegación y selección de tableros/carriles más elegante y rápida, menús contextuales claros por tipo de acción, refresco visual consistente y operación segura con múltiples pestañas abiertas. |

---

## 3. Prerrequisitos, `MSysConfig` y `[PENDIENTE AD / 2Pack]`

### 3.1 Dependencias OSGi / Módulos Previos
- **Bundles requeridos (`Require-Bundle`):** `org.adempiere.base` (`>= 12.0.0`), `org.adempiere.plugin.utils` (`>= 12.0.0`), `org.adempiere.ui.zk` (`>= 12.0.0`) y librerías ZK (`zcommon`, `zel`, `zhtml`, `zk`, `zkbind`, `zkplus`, `zul`, `zweb`).
- **Paquetes importados (`Import-Package`):** `org.compiere.apps`.
- **Integración opcional de tema:** Detecta automáticamente los tokens y el modo oscuro (`html[data-ftu-theme="dark"]`) de `theme-frontuari`, manteniendo estilos propios completos en cualquier otro tema de iDempiere v12.

### 3.2 Variables del Sistema (`MSysConfig`)

| Nombre de la Variable | Tipo / Valor por Defecto | Nivel (`Client` / `Org` / `System`) | Clase / Origen en Código | Propósito y Comportamiento |
|---|---|---|---|---|
| `KDB_KanbanBoard_RefreshInterval` | `Integer` / `0` *(desactivado)* | `Client` / `Org` | `WKanbanBoard.java:263` | Intervalo de auto-refresco automático del tablero en **milisegundos** mediante un `org.zkoss.zul.Timer` repetitivo (ej. `30000` = 30 segundos). Si es `<= 0`, el refresco automático permanece desactivado. |
| `KDB_GROUP_PARAMETERS` | `Boolean` / `true` | `Client` | `WKanbanBoard.java:388` | Cuando el tablero posee más de 1 parámetro (`KDB_Parameter`) y es `true`, agrupa los filtros en el botón emergente *Quick Filter* (`KDB_QuickFilter`, con contador de filtros activos); si es `false`, los despliega en línea en la barra superior. |

### 3.3 Permisos y Roles Requeridos
Tras ejecutar **Role Access Update**:
- **Administradores / Consultores:** Acceso a *Kanban Board Configuration*, proceso *Create Statuses in Kanban Board* y formulario *Kanban Status Configuration*.
- **Usuarios Finales:** Acceso al formulario **Kanban Board**, permiso de lectura/escritura sobre la tabla origen y registro de su rol en la pestaña **Kanban Control Access** del tablero correspondiente.

### 3.4 `[PENDIENTE AD / 2Pack]`
- **Ninguno.** La versión `v1.1.0` es una mejora 100% autocontenida en código Java y CSS dentro del bundle OSGi; no requiere nuevos campos en el Diccionario de Aplicación ni modificaciones sobre los 21 paquetes `META-INF/2Pack_*.zip` existentes.

---

## 4. Manual Operativo Paso a Paso

### Paso 1: Configurar un Nuevo Tablero Kanban
1. Abrir **Kanban Board Configuration** y crear un registro en la pestaña **Kanban Board**:
   - Seleccionar la **Tabla (`AD_Table_ID`)** (ej. `C_Opportunity`, `FTU_Lead`, `R_Request` o `C_Order`) y la **Columna de Estado (`KDB_ColumnTable_ID`)** (ej. `C_SalesStage_ID`, `R_Status_ID` o `DocStatus`).
   - Definir opcionalmente `WhereClause`, `OrderByClause`, `KDB_SummarySQL` y la plantilla HTML/texto de la tarjeta.
   - *(Opcional `v1.1.0`)* Si la tabla no posee una columna estándar de porcentaje (`Probability`, `CompletionPct`, `PercentComplete`, `Progress`, `KDB_Progress`) y se desea controlar un `%` personalizado desde la plantilla HTML de la tarjeta, puede incluirse el atributo `data-kdb-progress="NN"` (ej. `<div data-kdb-progress="75">...</div>`); de lo contrario, el tablero calcula automáticamente el `%` según el orden de etapas del embudo.
2. Ejecutar **Create Statuses in Kanban Board** (`CreateStatusProcess`) para generar las columnas en **Kanban Status**.
3. Ajustar secuencia, visibilidad, límite WIP (`MaxNumberCards`) y alias en **Kanban Status** (o mediante el formulario **Kanban Status Configuration**).
4. *(Opcional)* Configurar reglas de color en **Kanban Priority** (se muestran como borde lateral izquierdo de `4px` en cada tarjeta), procesos en **Kanban Process**, filtros en **Kanban Parameter** y carriles horizontales en **Kanban Swimlanes**.
5. Asignar los roles autorizados en **Kanban Control Access**.

### Paso 2: Operación Diaria en el Formulario `Kanban Board`
1. Abrir **Kanban Board** (`WKanbanBoard`) desde el menú y elegir el tablero en el selector estilizado **Proceso** (permite abrir con clic o escribir para filtrar la lista).
2. Si existen filtros (`KDB_Parameter`), hacer clic en **Quick Filter** (muestra el contador de filtros activos cuando hay criterios aplicados) y usar el botón **Refrescar** para recargar manualmente.
3. Si el tablero utiliza carriles horizontales (*Swimlanes*), elegir el criterio en el selector **Agrupado por**; hacer clic en el encabezado de un carril lo colapsa o expande.
4. **Inspección y *Hover Expands*:** Pasar el cursor sobre una tarjeta la eleva y amplía suavemente para facilitar la lectura, activando el brillo de su barra superior de `%` de cumplimiento.
5. **Mover tarjetas (*Drag & Drop*):** Arrastrar una tarjeta hacia otra columna o carril actualiza el estado/carril (o ejecuta el flujo `DocAction`) y vuelve a renderizar las tarjetas con la animación actualizada de progreso.
6. **Menú Contextual (Clic Derecho) y *Zoom*:**
   - Hacer **doble clic** sobre una tarjeta abre el registro fuente en su ventana de iDempiere.
   - Hacer **clic derecho** sobre una tarjeta despliega el menú contextual estilizado con los procesos anclados (`KDB_ProcessScope = 'C'`) identificados con iconos/colores semánticos (verde para cierre/orden/aprobación, rojo para pérdida/descarte/anulación, azul para cotización/oportunidad/tercero), más la acción directa **Zoom**.
   - Hacer clic en la flecha del encabezado de columna (o en el encabezado cuando existen procesos de estado) abre el menú estilizado para ejecutar procesos de columna y mostrar/ocultar columnas.
7. **Alternar Modo Claro / Modo Oscuro:** Al activar el modo oscuro en iDempiere (`theme-frontuari`), el tablero completo (incluyendo tarjetas, barras de progreso, menús y popups) se adapta automáticamente sin cerrar la pestaña.

### Validaciones y Mensajes de Error Comunes (Evidencia en Código)

| Mensaje / Excepción | Origen | Causa y Solución |
|---|---|---|
| `KDB_NoStatuses` | `WKanbanBoard.java` | El tablero no tiene estados/columnas activos configurados. Ejecute *Create Statuses in Kanban Board*. |
| `KDB_MissingComplete` | `KanbanBoard.java` | Configuración incompleta en el tablero seleccionado antes de cargar tarjetas o completar en lote. |
| `ActionNotAllowedHere` | `MKanbanBoard.java` | La transición o acción solicitada no está permitida en la columna destino. |
| `KDB_InvalidPriority` / `KDB_SaveErrorStatuses` | `MKanbanBoard.java` | Error de configuración en reglas de prioridad o al guardar los estados del tablero. |
| `AccessCannotDelete` | `WKanbanStatus.java` | El rol actual no posee permisos para eliminar un estado desde *Kanban Status Configuration*. |
| *Mensaje de `DocAction.getProcessMsg()`* | `DocumentStatusController.java` | Error devuelto por el motor documental de iDempiere al intentar completar/anular/cerrar el documento arrastrado. |

---

## 5. Glosario de Procesos, Formas ZK, Callouts, Eventos y Reportes Jasper

### 5.1 Procesos Java Registrados (1 clase)

| Clase Java | Código / Nombre (`AD_Process`) | Descripción Funcional |
|---|---|---|
| `org.kanbanboard.process.CreateStatusProcess` | `KDB_CreateStatusProcess` (*Create Statuses in Kanban Board*) | Genera automáticamente los registros de `KDB_KanbanStatus` para un tablero leyendo los valores válidos de la columna de estado configurada (`AD_Column` / `AD_Reference`). |

### 5.2 Formularios ZK Registrados (2 clases)
- **`org.kanbanboard.webui.apps.form.WKanbanBoard`** — *Kanban Board* (tablero visual interactivo moderno con barra de progreso animada, *hover expands*, Modo Claro/Oscuro, *drag & drop*, filtros rápidos, *swimlanes*, menús contextuales y auto-refresco).
- **`org.kanbanboard.webui.apps.form.WKanbanStatus`** — *Kanban Status Configuration* (editor visual de columnas/estados del tablero).

### 5.3 Callouts, Eventos OSGi y Reportes JasperReports
- Este plugin **no registra callouts, manejadores de eventos OSGi ni archivos `.jrxml` / `.jasper` embebidos**; sin embargo, cualquier proceso o reporte Jasper existente en iDempiere puede asociarse a un tablero, estado o tarjeta mediante `KDB_KanbanProcess`.

---

## 6. Verificación de Compilación, Auditoría y Pruebas (`v1.1.0`)

| Verificación | Resultado | Detalle |
|---|---|---|
| Compilación OSGi (`kanbanBoard`) | **PASS** | **33** clases Java 17 compiladas con Maven/Tycho 4.0.8 (ECJ, offline `-o` contra repositorio P2 local de iDempiere v12): **0 errores, 0 advertencias**. |
| Empaquetado de recurso CSS | **PASS** | Verificado con `unzip -l` que `target/kanbanBoard-12.0.0-SNAPSHOT.jar` incluye `org/kanbanboard/webui/css/kanbanboard.css`, `WKanbanBoard.class` y `MKanbanCard.class`. |
| Quality Gate (`frontuari-idempiere-code-guard`) | **APROBADO CON OBSERVACIONES** | **0** hallazgos `CRÍTICO`, `ALTO` o `MEDIO` en las 6 reglas de auditoría; 1 observación `BAJO` de higiene de repositorio (`target/` versionado en Git). |
| Pruebas funcionales en navegador vivo (iDempiere v12 + `theme-frontuari`) | **PASS** *(validadas por el desarrollador)* | Validado en entorno real: renderizado moderno, *hover expands*, Modo Oscuro, icono *Refresh*, menú contextual y selección operativa de `Combobox` sin bloqueo de `ValidateReadonlyComponent`. |
| Pruebas unitarias automatizadas | **No aplica** | El repositorio no incluye fragmento `.test`. |
