# Kanban Board for iDempiere (`kanbanBoard`)

## 1. Identificación del Bundle

| Atributo | Valor |
|---|---|
| **Nombre Comercial** | Kanban Board — Tableros Visuales Kanban Configurables para iDempiere |
| **Nombre Técnico (`Bundle-SymbolicName`)** | `kanbanBoard;singleton:=true` |
| **Versión Actual** | `12.0.0.qualifier` (`MANIFEST.MF`) / `12.0.0-SNAPSHOT` (`pom.xml`) |
| **Proveedor (`Bundle-Vendor`)** | Frontuari, C.A. (<https://frontuari.net>) *(basado en el plugin open-source original de Diego Ruiz)* |
| **Activador (`Bundle-Activator`)** | `org.adempiere.plugin.utils.Incremental2PackActivator` (`Bundle-ActivationPolicy: lazy`) |
| **Compatibilidad Verificada** | iDempiere v12 (`org.idempiere.parent`), Java 17 (`JavaSE-17`), Apache Felix / Equinox OSGi, ZK Web UI |
| **Paquetes Exportados (`Export-Package`)** | `org.kanbanboard.apps.form`, `org.kanbanboard.model`, `org.kanbanboard.process`, `org.kanbanboard.webui.apps.form`, `org.kanbanboard.webui.factory` |
| **Licencia** | GNU General Public License v2 (GPL-2.0) |

**Propósito Ejecutivo:**  
`kanbanBoard` incorpora a iDempiere v12 un motor completo de **tableros visuales Kanban arrastrables (*drag & drop*)** configurables desde el Diccionario de Aplicación sin necesidad de programación. Permite representar cualquier tabla o documento del ERP (Solicitudes `R_Request`, Órdenes, Facturas, Órdenes de Manufactura, Tickets, etc.) como tarjetas organizadas por columnas de estado (`KDB_KanbanStatus`), carriles horizontales o *swimlanes* (`KDB_KanbanSwimlanes`), reglas de prioridad con códigos de color (`KDB_KanbanPriority`), filtros dinámicos (`KDB_Parameter`), límites WIP, actualización automática por temporizador y ejecución directa de procesos (`KDB_KanbanProcess`) o acciones documentales (`DocAction`) al arrastrar tarjetas.

---

## 2. Valor Funcional sobre iDempiere ERP

### Problemas de Negocio que Resuelve
- **Gestión visual de flujos de trabajo, avance y cuellos de botella (WIP):** Convierte listas tabulares de iDempiere en tableros interactivos por estado con barra superior de `%` de cumplimiento animada, tarjetas con efecto *cursor hover expands*, conteo de tarjetas, límites máximos por columna (*Work-In-Progress*), agrupación opcional por carriles horizontales (*Swimlanes*) y soporte nativo de Modo Claro / Modo Oscuro (`theme-frontuari`).
- **Transición de estados y acciones documentales vía *Drag & Drop*:** Al mover una tarjeta de una columna a otra, `DocumentStatusController` actualiza la columna de estado configurada o ejecuta automáticamente el flujo `DocAction` del documento (ej. *Preparar*, *Completar*, *Cerrar*, *Anular*) respetando validaciones del ERP.
- **Acciones contextuales e indicadores de prioridad:** Permite asociar procesos de iDempiere a nivel de tarjeta, columna o tablero (`KDB_KanbanProcess`) con menú contextual estilizado e iconos semánticos, aplicar reglas SQL/valores de prioridad con borde lateral de color (`KDB_KanbanPriority`) y filtrar tarjetas en vivo mediante parámetros configurables (`KDB_Parameter`) agrupados en un botón de filtro rápido (`KDB_GROUP_PARAMETERS`).
- **Control de acceso por rol y auto-refresco:** Restringe el acceso a cada tablero mediante `KDB_KanbanControlAccess` y soporta recarga periódica automática en pantallas de monitoreo mediante `KDB_KanbanBoard_RefreshInterval`.

### Flujos Operativos Estándar Modificados o Extendidos
1. **Cualquier Tabla o Documento `DocAction` de iDempiere:** Opera dinámicamente sobre cualquier tabla configurada en `AD_Table` mediante `KDB_KanbanBoard`, permitiendo abrir el registro fuente (zoom), ejecutar procesos asociados o transicionar su columna de estado / `DocStatus`.
2. **Menú y Formularios ZK:** Añade la ventana de configuración *Kanban Board Configuration* y dos formularios ZK (*Kanban Board* y *Kanban Status Configuration*).

---

## 3. Arquitectura y Estructura del Plugin

### Estructura Real de Directorios y Paquetes (33 clases Java + hoja de estilos CSS)

```text
kanbanboard/
├── README.md                                       # Documentación técnica del plugin
├── doc/                                            # Documentación funcional versionada
│   ├── kanbanBoard_v1.0.0.md
│   ├── kanbanBoard_v1.0.1.md
│   └── kanbanBoard_v1.1.0.md
├── META-INF/
│   ├── MANIFEST.MF                                 # Metadatos OSGi, Export-Package y Require-Bundle
│   └── 2Pack_1.0.0..11.0.1.zip                     # 21 paquetes 2Pack incrementales
├── OSGI-INF/                                       # 3 componentes Declarative Services (DS)
│   ├── KBFormFactory.xml
│   ├── KBModelFactory.xml
│   └── KBProcessFactory.xml
├── packout/
│   └── KDBpackout_definition.zip                   # Definición histórica de exportación 2Pack
├── build.properties
├── pom.xml                                         # Build Maven/Tycho (eclipse-plugin)
└── src/org/kanbanboard/
    ├── apps/form/          (5 clases)              # KanbanBoard, KanbanStatus, KanbanBoardPriorityController, KanbanBoardProcessController, ProcessUIElement
    ├── model/              (22 clases)             # KDB_ModelFactory, DocumentStatusController, KanbanSwimlane, MKanbanCard (674L) y 6 tríadas I_*/X_*/M*
    ├── process/            (1 clase)               # CreateStatusProcess
    ├── utils/              (1 clase)               # KanbanSQLUtils
    └── webui/
        ├── apps/form/      (2 clases)              # WKanbanBoard (1707L), WKanbanStatus (483L)
        ├── css/            (1 hoja de estilos)     # kanbanboard.css (1411L — Light/Dark Mode, hover expands, barra de progreso y popups)
        └── factory/        (2 clases)              # KBFormFactory, KBProcessFactory
```

### Componentes OSGi Registrados (`OSGI-INF/*.xml` y `MANIFEST.MF`)

| Archivo / Origen | Clase Java | Servicio / Punto de Extensión | Ranking | Detalle de Registro |
|---|---|---|---|---|
| `MANIFEST.MF` | `org.adempiere.plugin.utils.Incremental2PackActivator` | `Bundle-Activator` | N/A | Aplica incrementalmente los 21 archivos `META-INF/2Pack_*.zip` al activar el bundle. |
| `OSGI-INF/KBModelFactory.xml` | `org.kanbanboard.model.KDB_ModelFactory` | `org.adempiere.base.IModelFactory` | `100` | Registra 6 modelos: `MKanbanBoard` (`KDB_KanbanBoard`), `MKanbanStatus` (`KDB_KanbanStatus`), `MKanbanPriority` (`KDB_KanbanPriority`), `MKanbanProcess` (`KDB_KanbanProcess`), `MKanbanParameter` (`KDB_Parameter`) y `MKanbanSwimlaneConfiguration` (`KDB_KanbanSwimlanes`). |
| `OSGI-INF/KBFormFactory.xml` | `org.kanbanboard.webui.factory.KBFormFactory` | `org.adempiere.webui.factory.IFormFactory` | `100` | Registra los 2 formularios ZK: `WKanbanBoard` y `WKanbanStatus`. |
| `OSGI-INF/KBProcessFactory.xml` | `org.kanbanboard.webui.factory.KBProcessFactory` | `org.adempiere.base.IProcessFactory` | `100` | Registra el proceso `CreateStatusProcess` (*Create Statuses in Kanban Board*). |

### Tablas Nuevas (8 tablas propias — sin alteraciones a tablas estándar)

- **`KDB_KanbanBoard`** (+ **`KDB_KanbanBoard_Trl`**): Definición de cada tablero Kanban (tabla origen, columna de estado, plantilla HTML/campos de tarjeta, cláusula `WHERE`, ordenamiento, resumen).
- **`KDB_KanbanStatus`**: Columnas/estados del tablero, secuencia, límites WIP, visibilidad y colores.
- **`KDB_KanbanPriority`**: Reglas de prioridad con rangos y colores visuales para las tarjetas.
- **`KDB_KanbanProcess`**: Procesos de iDempiere invocables desde el tablero, estado o tarjeta (`AD_Process_ID`).
- **`KDB_Parameter`**: Parámetros de filtro dinámico configurables para el tablero.
- **`KDB_KanbanSwimlanes`**: Configuración de carriles horizontales (*swimlanes*) para agrupar tarjetas por un criterio adicional.
- **`KDB_KanbanControlAccess`**: Control de acceso de roles por tablero Kanban *(operado mediante `GenericPO`)*.

#### Observaciones de Auditoría Técnica (Evidencia en Código)
1. **`[RESUELTO v1.0.1]` Propiedad `${revision}` en `pom.xml` y Declarative Services:** Se añadió `<properties><revision>12.0.0-SNAPSHOT</revision></properties>` en `pom.xml` para compilación independiente directa (`mvn clean verify`) y se declararon explícitamente los 3 descriptores `OSGI-INF/KB*.xml` en `Service-Component` de `META-INF/MANIFEST.MF` (eliminando la advertencia de comodín en Tycho).
2. **`[RESUELTO v1.0.1]` Utilidades SQL, portabilidad y parametrización:**
   - En `KanbanSQLUtils`: se corrigió `parseContextVariables` (antes `void`, no actualizaba `summarySQL`), se cambió `replaceTokenWithValue` de `replaceAll` (regex vulnerable a `$`/`\`) a reemplazo literal seguro (`replace`), y se cerró el `PreparedStatement` en caso de `SQLException` reemplazando `printStackTrace()` por `CLogger`.
   - En `MKanbanParameter`: se parametrizó `AD_Language = ?` en la consulta `AD_Field_vt`.
   - En `MKanbanBoard`, `MKanbanStatus`, `MKanbanSwimlaneConfiguration` y `KanbanSwimlane`: se corrigió `getInValues()` para consultar el método `isRefList()` (antes leía un campo booleano muerto siempre `true`), se usó `DB.TO_STRING(...)` y listas numéricas sin comillas para IDs, se evitó ejecutar `IN ()` vacío y se agregó `COALESCE(MAX(SeqNo), 0)` en `CreateStatusProcess`.
3. **`[RESUELTO v1.0.1]` Estabilidad, nulabilidad y estado en modelos y formularios ZK:**
   - En `MKanbanBoard`: guardias contra NPE en `getParamWhere()` (`parameters == null`), `getKanbanCards()` (`statuses` vacío / `status == null`), `getBackgroundColor()`, `setActiveSwimlaneRecord()`, `getSwimlane()`, `getTable()` y búsqueda insensible a mayúsculas en `addWhereClauseValidation()`.
   - En `MKanbanCard`: se sustituyó `inStr.substring(0, 4).equals("SQL=")` por `inStr.startsWith("SQL=")` (evita `StringIndexOutOfBoundsException` con tags cortos como `@ID@`), `Pattern.quote(...)` en `getValueFromSanitizedSQL`, guardias `null` en `parseVariable`, `getPriorityColor`, `changeStatus` (`instanceof DocAction`) y `Base64` (`getTextByQuery`), reemplazando `printStackTrace()` por `CLogger`.
   - En `MKanbanStatus`: limpieza de `swimlaneCards` y `queuedSwimlaneCards` en `clearCards()` (evita duplicación al refrescar), copia defensiva en `getAllSwimlaneCards()` (evita mutar la lista interna de tarjetas no encoladas), y ordenamiento seguro con `BigDecimal.compareTo`.
   - En `KanbanBoard`, `KanbanBoardProcessController`, `KanbanStatus`, `DocumentStatusController`, `WKanbanBoard` y `WKanbanStatus`: evaluación determinística de `IsReadWrite = 'Y'` ante múltiples roles incluidos, decremento de `totalCards` en `completeAllCardsInStatus`, corrección del `hflex` de `editorAlias` en `WKanbanStatus`, eliminación de llamadas duplicadas a `appendChild(column)`, registro de excepciones con `CLogger`, y guardias `null` en eventos Drag & Drop, menús contextuales y swimlanes.
4. **`[RESUELTO v1.1.0]` Modernización UI/UX ZK, Modo Oscuro, Barra de Progreso y Compatibilidad `ValidateReadonlyComponent`:**
   - Se incorporó `src/org/kanbanboard/webui/css/kanbanboard.css` (inyectado desde classpath vía `org.zkoss.zul.Style` con caché estático `volatile` en `WKanbanBoard`), aislado bajo `.kdb-board-root` y selectores dedicados para popups portaleados, con soporte nativo para Modo Claro y Modo Oscuro (`html[data-ftu-theme="dark"]` de `theme-frontuari` + fallbacks estándar).
   - Se añadieron en `MKanbanCard` los métodos retrocompatibles `getCompletionPercentage()`, `getCompletionPercentage(String)` y `resolveProgressTierClass(int)` (sin consultas SQL adicionales) y se limpió `parseHTML(String)` para emitir `<div class="kdb-card-html help-content">`.
   - En `WKanbanBoard`: tarjetas redondeadas con efecto *cursor hover expands* (`fill-mode: backwards` en animación de entrada para no bloquear `:hover`), barra de progreso animada con efecto de recarga y brillo en la parte superior de cada tarjeta, menú contextual estilizado con iconos semánticos y acción rápida *Zoom*, corrección del icono *Refresh* sobre `theme-frontuari`, corrección de colisiones de IDs ZK entre pestañas (`windowNo`) y selectores `Combobox` estilizados (`setAutocomplete(true)`, `setAutodrop(false)`, `setInstantSelect(false)`) compatibles con `ValidateReadonlyComponent`.
5. **`[INFORMATIVO]` Directiva `;singleton:=true` y artefactos en `target/`:** Se conserva `;singleton:=true` en `Bundle-SymbolicName` por compatibilidad OSGi de los registros de formularios y activación 2Pack. Históricamente `.gitignore` no excluye `target/`, por lo que conviene mantener limpios los binarios compilados al preparar commits o releases (`target/kanbanBoard-12.0.0-SNAPSHOT.jar`).

---

## 4. Variables del Sistema (`MSysConfig`)

Se detectaron **2 variables personalizadas** en `WKanbanBoard.java`:

| Nombre de la Variable | Tipo / Valor por Defecto | Nivel (`Client` / `Org` / `System`) | Clase / Origen en Código | Propósito y Comportamiento |
|---|---|---|---|---|
| `KDB_KanbanBoard_RefreshInterval` | `Integer` / `0` *(desactivado)* | `Client` / `Org` | `WKanbanBoard.java:263` | Define el intervalo de auto-refresco del tablero en **milisegundos** mediante un `org.zkoss.zul.Timer` repetitivo (ej. `60000` = 1 minuto). Si es `<= 0`, el refresco automático permanece desactivado. |
| `KDB_GROUP_PARAMETERS` | `Boolean` / `true` | `Client` | `WKanbanBoard.java:388` | Cuando el tablero tiene más de 1 parámetro (`KDB_Parameter`) y esta variable es `true`, agrupa los filtros dentro del botón emergente *Quick Filter* (`KDB_QuickFilter`, con contador de filtros activos); si es `false`, despliega los filtros en línea en la barra superior. |

---

## 5. Compilación y Empaquetado (Build)

El plugin se compila con **Maven + Tycho** (`<packaging>eclipse-plugin</packaging>`), heredando de `org.idempiere:org.idempiere.parent` (`../../../idempiere-release12/org.idempiere.parent/pom.xml`).

### Comandos de Compilación

```bash
cd /opt/Development/frontuari-plugins/iD12/kanbanboard
mvn clean verify
```

### Artefactos Generados
- **Bundle OSGi principal:** `target/kanbanBoard-12.0.0-SNAPSHOT.jar` (o `target/kanbanBoard;singleton:=true-12.0.0.<YYYYMMDDHHMM>.jar`).
- **Fuentes empaquetadas:** `target/kanbanBoard-12.0.0-SNAPSHOT-sources.jar`.

### Artefactos `2Pack` Embebidos (`META-INF/` — 21 paquetes)

Aplicados automáticamente en orden semántico por `Incremental2PackActivator`:
- `2Pack_1.0.0.zip`, `2Pack_2.0.0.zip`, `2Pack_2.1.0.zip`, `2Pack_2.1.1.zip` — Ventana *Kanban Board Configuration*, tablas base (`KDB_KanbanBoard`, `KDB_KanbanStatus`, `KDB_KanbanPriority`, `KDB_KanbanControlAccess`, `_Trl`), formularios y proceso inicial.
- `2Pack_3.1.0.zip`, `2Pack_3.1.1.zip`, `2Pack_5.1.0.zip` — Tabla `KDB_KanbanProcess`, pestaña de procesos y mejoras de campos.
- `2Pack_6.1.0.zip` a `2Pack_6.1.3.zip` — Migración de nombres de clase hacia `org.kanbanboard.*` (`WKanbanBoard`, `WKanbanStatus`, `CreateStatusProcess`), tabla `KDB_Parameter` y mensajes.
- `2Pack_7.1.0.zip`, `2Pack_8.1.0.zip`, `2Pack_8.2.0.zip` a `2Pack_8.2.2.zip` — Reglas de validación y soporte de carriles horizontales (`KDB_KanbanSwimlanes`).
- `2Pack_9.0.0.zip` a `2Pack_9.0.3.zip`, `2Pack_11.0.1.zip` — Mensajes, validaciones y campos adicionales de presentación para versiones recientes de iDempiere.

---

## 6. Guía de Instalación y Despliegue en iDempiere v12

### Dependencias Previas
- **Bundles core / ZK (`Require-Bundle`):** `org.adempiere.base` (`>= 12.0.0`), `org.adempiere.plugin.utils` (`>= 12.0.0`), `org.adempiere.ui.zk` (`>= 12.0.0`) y bundles ZK (`zcommon`, `zel`, `zhtml`, `zk`, `zkbind`, `zkplus`, `zul`, `zweb`).
- **Paquetes importados (`Import-Package`):** `org.compiere.apps`.
- No depende de otros plugins de Frontuari.

### Método A: Consola Web Apache Felix (`/osgi/system/console/bundles`)
1. Acceder a `https://<servidor>:<puerto>/osgi/system/console/bundles`.
2. Hacer clic en **Install/Update...**, cargar `target/kanbanBoard-12.0.0-SNAPSHOT.jar`, marcar **Start Bundle** (y **Refresh Packages** en actualizaciones) y confirmar.
3. Buscar `kanbanBoard` y verificar que su estado sea **`Active`**.
4. Confirmar en `idempiere.log` / `AD_Package_Imp` la aplicación secuencial de los 21 paquetes `2Pack` (`1.0.0` hasta `11.0.1`).
5. Ejecutar **Role Access Update** y **Cache Reset**.

### Método B: Línea de Comandos (OSGi Telnet Console — `telnet localhost 12612`)

```bash
# 1. Conectar a la consola OSGi
telnet localhost 12612

# 2. Instalar el bundle compilado
install file:///opt/Development/frontuari-plugins/iD12/kanbanboard/target/kanbanBoard-12.0.0-SNAPSHOT.jar

# 3. Consultar ID asignado
ss kanbanBoard

# 4. Iniciar el bundle (dispara Incremental2PackActivator y aplica los 21 2Packs en orden)
start <bundle_id>

# 5. En actualizaciones, refrescar cableado de paquetes
refresh <bundle_id>

# 6. Verificar estado y servicios DS (KBModelFactory, KBFormFactory, KBProcessFactory)
diag <bundle_id>
scr:list | grep kanbanboard
```

**Orden de aplicación de paquetes `2Pack`:**  
Al ejecutar `start <bundle_id>`, `Incremental2PackActivator` importa automáticamente los 21 archivos `META-INF/2Pack_*.zip` en orden ascendente de versión (`1.0.0` → `11.0.1`), asegurando que las definiciones iniciales con paquetes legados (`org.idempiere.*` en `1.0.0`) sean actualizadas automáticamente a `org.kanbanboard.*` en `6.1.0` y completadas hasta `11.0.1`.
