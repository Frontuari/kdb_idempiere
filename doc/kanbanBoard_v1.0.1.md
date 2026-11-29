# Documentación Funcional y Técnica — Kanban Board (`kanbanBoard`) v1.0.1

## 1. Control de Versiones del Documento

| Versión | Fecha | Autor | Descripción de Cambios |
|---|---|---|---|
| `v1.0.0` | `2026-11-27` | Frontuari, C.A. | Emisión inicial de la documentación funcional del plugin Kanban Board (`kanbanBoard` `12.0.0.qualifier`) para iDempiere v12. |
| `v1.0.1` | `2026-11-29` | Frontuari, C.A. | Remediación técnica (Fase 44): definición local de `<revision>12.0.0-SNAPSHOT</revision>` en `pom.xml`, declaración explícita de `Service-Component` en `MANIFEST.MF`, corrección de defectos SQL/regex/JDBC/NPE/estado en `KanbanSQLUtils`, modelos `MKanban*`, controladores y formularios ZK (`WKanbanBoard`, `WKanbanStatus`). |

---

## 2. Resumen de Correcciones y Mejoras (`v1.0.1`)

### 2.1 Build Maven/Tycho y Metadatos OSGi
- **`pom.xml`:** Añadida propiedad local `<properties><revision>12.0.0-SNAPSHOT</revision></properties>`, permitiendo compilar el plugin de forma independiente (`mvn clean verify`) sin pasar `-Drevision=12.0.0-SNAPSHOT`.
- **`META-INF/MANIFEST.MF`:** Reemplazado comodín `Service-Component: OSGI-INF/*.xml` por la lista explícita de los 3 componentes Declarative Services (`OSGI-INF/KBFormFactory.xml`, `OSGI-INF/KBModelFactory.xml`, `OSGI-INF/KBProcessFactory.xml`), habilitando validación estática completa en Tycho sin advertencias.

### 2.2 Utilidades SQL y Portabilidad (PostgreSQL + Oracle)
- **`KanbanSQLUtils`:**
  - `parseContextVariables(String)` ahora retorna el `String` resuelto y `getSummary(...)` asigna su resultado (anteriormente era `void` y descartaba el resultado, dejando variables `@...@` sin sustituir en consultas de resumen).
  - `replaceTokenWithValue(...)` ahora usa reemplazo literal (`String.replace`) en lugar de `replaceAll` (evitando fallos de regex cuando los valores contienen `$` o `\`).
  - `setParameters(...)` cierra el `PreparedStatement` mediante `DB.close(pstmt)` ante `SQLException` y registra con `CLogger` en lugar de `e.printStackTrace()`.
- **`MKanbanBoard`:**
  - `getInValues()` consulta el método `isRefList()` en lugar del campo muerto `isRefList` (siempre `true`), evitando envolver IDs numéricos entre comillas en tableros por tabla/FK y escapando valores de lista mediante `DB.TO_STRING(...)`.
  - `addWhereClauseValidation(...)` busca `WHERE` / `GROUP BY` de forma insensible a mayúsculas y resuelve `keyColumn` de forma perezosa si aún no se ha inicializado.
- **`MKanbanParameter`:** Parametrizado `AD_Language = ?` en la consulta a `AD_Field_vt`.
- **`MKanbanStatus`, `MKanbanSwimlaneConfiguration` y `KanbanSwimlane`:** Escapado seguro de valores de estado/carril con `DB.TO_STRING(...)`, listas numéricas sin comillas para `@RECORDS_ID@`, y retorno temprano cuando no existen registros para evitar ejecutar `IN ()`.
- **`CreateStatusProcess`:** Uso explícito de `COALESCE(MAX(SeqNo), 0)` y guardia contra `reference == null` en `statusExistsAlready`.

### 2.3 Estabilidad, Concurrencia y Formularios ZK
- **`MKanbanCard`:**
  - Sustituido `inStr.substring(0, 4).equals("SQL=")` por `inStr.startsWith("SQL=")` para evitar `StringIndexOutOfBoundsException` con marcadores cortos (p. ej. `@ID@`).
  - Uso de `Pattern.quote("@" + token + "@")` en `getValueFromSanitizedSQL` para evitar interpretación regex de puntos en tokens como `@C_BPartner.Name@`.
  - Guardias contra `null` en `parseVariable` (`column`, `table`, `subPo`, `col`), `getPriorityColor` (`priorityValue`, `MPrintColor`), `changeStatus` (`instanceof DocAction`) y `getTextByQuery` (`rs.getBytes(1)`), reemplazando `printStackTrace()` por `CLogger`.
- **`MKanbanStatus`:**
  - `clearCards()` limpia ahora `swimlaneCards` y `queuedSwimlaneCards`, evitando acumulación duplicada de tarjetas por carril en cada refresco.
  - `getAllSwimlaneCards(KanbanSwimlane)` opera sobre una copia defensiva `new ArrayList<>(...)` sin mutar la lista interna de tarjetas no encoladas.
  - `orderCards()` compara prioridades con `BigDecimal.compareTo` seguro ante `null` (sin truncamiento a `int` ni riesgo de desbordamiento).
- **`MKanbanBoard`:** Guardias contra `null` en `getParamWhere()` (`parameters == null`), `getKanbanCards()` (`statuses` vacío o `status == null`), `getBackgroundColor()`, `setActiveSwimlaneRecord()`, `getSwimlane()` y `getTable()`.
- **`KanbanBoard`, `KanbanBoardProcessController`, `KanbanStatus` y `DocumentStatusController`:**
  - `isReadWrite()` otorga escritura de forma determinística si cualquiera de los roles incluidos activos tiene `IsReadWrite = 'Y'`.
  - `completeAllCardsInStatus(...)` actualiza `totalCards` al retirar cada tarjeta completada.
  - `DocumentStatusController` usa `CLogger` en lugar de `e.printStackTrace()`.
  - Guardias de ordenamiento (`Integer.compare`) y `null` en `KanbanBoardProcessController` y `KanbanStatus`.
- **`WKanbanBoard` y `WKanbanStatus`:**
  - Registro con `CLogger` en `WKanbanBoard.initForm()`, parseo seguro de la preferencia `P|KDB_KanbanBoard_ID`, omisión de estilos CSS `"color:null"`, eliminación de llamadas duplicadas `columns.appendChild(column)`, y guardias `null` en `DropEvent`, `runMenuItemProcess`, `collapseSwimlane` y etiquetas de cola.
  - En `WKanbanStatus`: corregido el bug de copiar/pegar que aplicaba `setHflex("1")` a `editorName` en lugar de `editorAlias`, eliminada la llamada duplicada `columns.appendChild(column)`, y añadidos guardias `null` en `DropEvent`.

---

## 3. Verificación y Compilación

| Verificación | Resultado | Detalle |
|---|---|---|
| Validación Maven independiente (`mvn validate -o` sin `-Drevision`) | **PASS** | Resuelve `org.idempiere:kanbanBoard:12.0.0-SNAPSHOT` directamente |
| Compilación OSGi (`kanbanBoard`) | **PASS** | **33** clases compiladas con Maven/Tycho (ECJ, `JavaSE-17`, offline `-o`): **0 errores, 0 advertencias de compilación, 0 advertencias DS** |
| Pruebas unitarias automatizadas | **No aplica** | El repositorio no incluye fragmento `.test` |
| Pruebas E2E en servidor ZK / Base de Datos viva | **No ejecutado** | Requiere instancia iDempiere v12 activa con los 21 `2Pack` aplicados |

---

## 4. Elementos `[PENDIENTE AD / 2Pack]`

Ninguno. Todos los 21 paquetes `META-INF/2Pack_*.zip` existentes permanecen intactos sin modificaciones.
