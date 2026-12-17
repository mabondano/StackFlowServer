# StackFlowServer v2: roadmap de implementación

Versión 3 (revisión 3 del diseño, DA-006) · 07.12.2026 · Rama `v2` · NetBeans + Quarkus 3.40 + Java 21 + MariaDB

Este roadmap describe la implementación completa de StackFlowServer v2, desde cero y separada del código v1. Está escrito para que un agente (Codex o Claude) implemente **un micropaso cada vez** y espere `ROGER` antes de seguir (ver [README.md](README.md)).

- **Estado:** [TRACKING.md](TRACKING.md)
- **Registro de lo hecho:** [UMSETZUNGSPLAN.md](UMSETZUNGSPLAN.md)
- **Diseño (en este orden de precedencia):**
  1. [design/DECISIONES.md](design/DECISIONES.md)
  2. [design/DISENO_REVISION_3.md](design/DISENO_REVISION_3.md): la Revisión 2 completa, traducida a Quarkus (la Revisión 2 queda como historial)
  3. [design/DISENO_REST_UNIFICADO.md](design/DISENO_REST_UNIFICADO.md) y [design/DISENO_CLASES_REST.md](design/DISENO_CLASES_REST.md) (traducir nombres con Revisión 3 §11)

---

## 1. Convenciones (válidas para todos los pasos)

### 1.1 Entorno

| Elemento | Valor |
|---|---|
| Carpeta de trabajo | `C:\merLab\projects\StackFlowServer\stackflow` (rama `v2`) |
| Código v1 | rama `master` + tag `v1-legacy`. **No se toca ni se mezcla.** Se puede **leer** como referencia. |
| IDE | NetBeans (proyecto Maven multi-módulo) |
| Java / plataforma | Java 21 · Quarkus 3.40 LTS (BOM `io.quarkus.platform:quarkus-bom`) · APIs Jakarta y MicroProfile |
| Servidor | Quarkus (`stackflow-host-quarkus`), HTTP 8090; desarrollo con `quarkus:dev` |
| URL base | `http://localhost:8090/stackflow/api/v1` |
| Base de datos | MariaDB `localhost:3307`, `stackflowdb` (DataSource por defecto de Quarkus); tests: `stackflowdb_test` (perfil `%test`) |
| Archivos | carpeta `stackflow.storage.dir` (configurable), metadatos en `stored_files` |
| Recursos externos | LLM y ModelForge en los **Mac mini**, por HTTP (URLs en la configuración). El PC **no** entrena ni ejecuta LLMs. |
| Librerías propias | `merlab-core` (obligatoria); `merlab-rag` = PegasusRAG (perfil `pegasus`, opcional). **Nunca se modifican.** |
| Tests | JUnit 5 + Mockito (`*Test`), `@QuarkusTest`, ITs HTTP de caja negra contra la app en marcha (`*IT`, perfil `it`, R5), ArchUnit |

### 1.2 Estilo de código (DA-006, Revisión 3 §4.1)

- **Beans CDI** para todo lo que toca BD, seguridad, transacciones, hilos, timers o mensajes: `XService` + `XServiceBean`, `XDao` + `XDaoBean` (`@ApplicationScoped`, `@Transactional` en los métodos que escriben). Sin EJB.
- **Java puro** para lo que solo calcula: dominio, `StackSession`, `StackElement`, `PipelineRunner`, importadores, comparadores, ventanas. Los beans lo crean con `new`.
- Nombres según Revisión 3 §4 (`*DTO`, `*ServiceBean`, `*DaoBean`, `*Resource`, `*Mapper`, `*Port`, `*Adapter`, `Unavailable*`).
- Los módulos de Revisión 3 §2 se crean **en el primer paso que los necesita**.
- Motores opcionales (Pegasus, ModelForge): port + adaptador con perfil Maven + bean `Unavailable*` por defecto → 503 `ENGINE_NOT_INSTALLED`.
- **Reglas R1–R8 (DA-002)** obligatorias en cada micropaso (redactadas sin EJB en Revisión 3 §13).

### 1.3 Reglas

1. **Un micropaso = un cambio pequeño y verificable.**
2. **Verificación mínima:** `mvn -q -P!pegasus,!modelforge clean verify` en verde. Desde J2, también `-Ppegasus`; desde H3, también `-Pmodelforge`. Los pasos con IT: `mvn -Pit verify` con la app en marcha (`quarkus:dev`).
3. Cada clase con lógica lleva su test en el mismo paso: Java puro → JUnit; beans CDI → JUnit + Mockito (`@Mock` DAOs/ports, `@InjectMocks` bean); transacciones y seguridad → `@QuarkusTest`.
4. **Prohibido:** modificar MerLabCore o PegasusRAG (ni sus miniservers); reimplementar algoritmos que ya existen en MerLabCore; tocar `master` o `v1-legacy`; copiar código de `genai-java-rest-api`; secretos en git; push sin aprobación.
5. Si el roadmap y el diseño no coinciden, manda el diseño (en el orden de precedencia). Lo que falte se anota como "Decisión" y se pregunta.
6. 👤 = requiere al usuario (el agente prepara todo y espera). **Spike** = solo nota de decisión, sin código de producción.

### 1.4 Orden de los grupos

| Orden | Grupo | Tema | Módulos principales |
|---|---|---|---|
| 1 | **0** | Fundamentos | parent, host-wildfly (sustituido en B0), guardarraíles |
| 2 | **A** | Contrato de la API (DTOs) | api-contract |
| 2b | **Q** | Prueba de concepto Quarkus frente a WildFly | `poc/quarkus` (fuera del build) |
| 3 | **B** | Base Quarkus (B0) e infraestructura web | host-quarkus, adapter-jakarta, runtime |
| 4 | **C** | Storage, seguridad y administración | storage, security, application |
| 5 | **D** | Jobs: Orchestrator y Worker | jobs, runtime |
| 6 | **E** | **MerLabCore completa: el grupo principal** (DA-008); los demás son complementos | ports, adapter-merlabcore, rpn, registry |
| 7 | **F** | Archivos y datos (WAV, imágenes, CSV, OHLCV…) | storage |
| 7b | **GSM** | Flujo de trabajo (DA-015): pipeline del proyecto, workspaces, escenarios y use cases | pipeline, scenario |
| 8 | **G** | Datos grandes por partes (G3) y archivo (G5); G1, G2 y G4 pasan a GSM | pipeline |
| 9 | **U** | Primeras aplicaciones: audio y trading | (usa todo lo anterior) |
| 10 | **I** | Streaming y alertas (trading en tiempo real) | pipeline, adapter-jakarta |
| 11 | **H** | Modelos: inferencia local y ModelForge remoto | application, adapter-modelforge |
| 12 | **J** | PegasusRAG (opcional y separado) | application, adapter-pegasus |
| 13 | **K** | Observabilidad y operación | runtime |
| 14 | **L** | Plugins (PluginManager) | registry |
| 15 | **M** | Cierre y release 2.0 | — |
| 15b | **UC** | Primer use case real: trading con el adaptador `merlab-trading` | (usa todo el REST) |
| 16 | **N** | Merlynix (después de 2.0) | adapter-merlynix |

Formato de cada milestone: **Objetivo**, **Depende de**, **Diseño**, tabla de micropasos (**ID · Micropaso · Clases / archivos · Verificación**) y **DoD**. En la columna Diseño, "R2" y "R3" son DISENO_REVISION_3 (tiene la misma numeración de secciones que la Revisión 2), "RU" es DISENO_REST_UNIFICADO y "CL" es DISENO_CLASES_REST.

---

## Grupo 0 · Fundamentos

### 0.1 · Rama v2 y retirada del código v1
**Objetivo:** trabajar limpio sin perder el v1. **Depende de:** —. **Diseño:** —

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| 0.1.1 | 👤 Crear el tag `v1-legacy` sobre el último commit de `master` (`53ef018`). Push del tag solo con aprobación. | git | `git tag -l v1-legacy` |
| 0.1.2 | Crear la rama `v2` desde `master` y cambiar a ella en la carpeta `stackflow`. | git | `git branch --show-current` → `v2` |
| 0.1.3 | En `v2`: mover la documentación v1 a `docs/v1/` (`API.md`, `DATABASE_SCHEMA.md`, `SETUP_GUIDE.md`, `Setup Guide.docx`, `sqlscript_stackflowdb.sql`, `postman/`). Borrar `src/`, `class_list.txt` y el `pom.xml` v1. | `docs/v1/` | no queda `src/` en la raíz |
| 0.1.4 | `.gitignore` (`target/`, `nbproject/private/`, `*.class`, `*.log`) y `git rm -r --cached target`. | `.gitignore` | `git ls-files target` vacío |
| 0.1.5 | README v2 provisional (qué es, cómo compilar, enlace a `docs/v2/`). | `README.md` | — |

**DoD:** `v2` sin código v1; v1 recuperable.

### 0.2 · Proyecto Maven multi-módulo
**Objetivo:** esqueleto que compila y despliega. **Depende de:** 0.1. **Diseño:** R2 §2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| 0.2.1 | POM padre `com.merlab:stackflow-parent:2.0.0-SNAPSHOT`: Java 17, UTF-8, Jakarta 10, `dependencyManagement` (jakartaee-api, junit-bom, mockito, archunit), `pluginManagement` (compiler, surefire, failsafe, war, enforcer). | `pom.xml` | `mvn -q validate` |
| 0.2.2 | Módulos iniciales: `stackflow-domain`, `stackflow-ports` (Java puro) y `stackflow-api-contract`. | 3 POMs + `package-info.java` | compila |
| 0.2.3 | Módulo `stackflow-adapter-jakarta` (jar, `META-INF/beans.xml`). | POM | compila |
| 0.2.4 | Módulo `stackflow-host-wildfly` (war, `finalName` `stackflow`, `jboss-web.xml` con context root `/stackflow`, `WEB-INF/beans.xml`, `index.html`). | POM + `WEB-INF` | `target/stackflow.war` |
| 0.2.5 | Perfiles `pegasus` y `modelforge` declarados en el padre (vacíos de momento). `pegasus` se activa por fichero si existe el JAR de merlab-rag en `~/.m2`. | `pom.xml` | `mvn -P!pegasus,!modelforge verify` |
| 0.2.6 | Regla documentada en el POM padre: los demás módulos (rpn, registry, runtime, jobs, pipeline, storage, security, application, adapters) se añaden en su primer paso. | comentario en `pom.xml` | — |

**DoD:** padre + 5 módulos compilan.

### 0.3 · NetBeans y WildFly
**Objetivo:** abrir, desplegar y ver la app. **Depende de:** 0.2. **Diseño:** R2 §3

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| 0.3.1 | 👤 Abrir `stackflow` (rama `v2`) en NetBeans como proyecto padre; `nb-configuration.xml` en `host-wildfly` con el hint de WildFly. En NetBeans, *Tools → Options → Java → Maven*: **Maven Home** `C:\apache-maven-3.9.16`. Los certificados ya están resueltos con la variable de usuario `MAVEN_OPTS` (ver AGENTS.md). | `nb-configuration.xml` | NetBeans muestra los módulos y descarga dependencias |
| 0.3.2 | 👤 Decidir la configuración del servidor (decidido: `standalone-microprofile.xml`, DA-004) y dejarla en HTTP 8090 con un script CLI versionado. | `scripts/wildfly/http-port-8090.cli` | WildFly arranca con microprofile en 8090 |
| 0.3.3 | 👤 DataSources `StackflowDS` y `StackflowTestDS` con un script CLI versionado. | `scripts/wildfly/datasources.cli` | `test-connection-in-pool` OK |
| 0.3.4 | 👤 Registrar WildFly 36 en NetBeans (*Services → Servers → Add Server → WildFly*, ruta `C:\merLab\projects\StackFlowServer\wildfly-36.0.1.Final`, configuración `standalone-microprofile.xml`) y desplegar el WAR vacío desde NetBeans. El WAR nuevo sustituye al `stackflow.war` v1 que sigue en `deployments/`. | NetBeans | `GET /stackflow/` → 200 |
| 0.3.5 | Scripts `scripts/build.ps1` (build de todos los módulos) y `scripts/deploy.ps1` (build + despliegue). El despliegue usa el **mismo mecanismo que NetBeans** (WAR descomprimido en `deployments/` + marcador `.dodeploy`), no `wildfly-maven-plugin`, para no crear dos despliegues con el mismo nombre y la misma ruta. | `scripts/` | `scripts\deploy.ps1` → `DEPLOY OK … 200` |

**DoD:** despliegue desde NetBeans y desde Maven.

### 0.4 · Guardarraíles
**Objetivo:** que la arquitectura y DA-001 no se rompan. **Depende de:** 0.2. **Diseño:** DECISIONES DA-001; R2 §2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| 0.4.1 | Módulo de test `stackflow-architecture-tests` con ArchUnit: `domain`/`ports` sin `jakarta.*` (R1); solo `adapter-merlabcore` importa `com.merlab.signals..`; solo `adapter-pegasus` importa `pegasus..`; nadie depende de `adapter-jakarta` salvo `host-wildfly`; adaptadores de motores sin `jakarta.ejb` (R3); solo `*DaoBean` usa `EntityManager` (R4); código puro sin JBoss Logging (R7). | `ArchitectureTest` | verde |
| 0.4.2 | Convención `*Test` (surefire) / `*IT` (failsafe, perfil `it`). | POMs | — |
| 0.4.3 | Base de ITs HTTP de caja negra (R5), **sin Arquillian**: `AbstractStackflowIT` (cliente HTTP del JDK, URL base `-Dstackflow.baseUrl`, falla claro si la app no responde) + `IndexIT`. Los ITs llaman a la app ya desplegada (NetBeans o `deploy.ps1`). | `host-wildfly/src/test` | `mvn -Pit verify` |
| 0.4.4 | `.editorconfig` y cabecera de licencia Apache 2.0. | raíz | — |

**DoD:** reglas activas y un IT de humo.

### 0.5 · Documentación de trabajo
**Objetivo:** que cualquier agente sepa qué hacer. **Depende de:** —. **Diseño:** —

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| 0.5.1 | `docs/v2/` con README, ROADMAP, TRACKING, UMSETZUNGSPLAN y `design/`. | `docs/v2/` | existen |
| 0.5.2 | `AGENTS.md` y `CLAUDE.md` en la raíz, con el protocolo ROGER. | raíz | existen |
| 0.5.3 | 👤 Primer commit de la documentación. | git | `git log` |
| 0.5.4 | Registro de decisiones (DA-001), notas para Spring y Revisión 2 del diseño y del roadmap. | `design/DECISIONES.md`, `FUTURO_SPRING.md`, `DISENO_REVISION_2.md`, `ROADMAP.md` | commit |

**DoD:** documentación v2 versionada y alineada con las notas de Obsidian.

---

## Grupo A · Contrato de la API (DTOs)

Todos los DTOs son `record`s `<Nombre>DTO` en `stackflow-api-contract`, con Bean Validation y sin lógica. Las fechas viajan como `String` ISO-8601 y los enums como `String`. Cada milestone incluye tests de ida y vuelta JSON y de validación.

### A0 · Soporte de pruebas
**Objetivo:** probar DTOs sin servidor. **Depende de:** 0.2. **Diseño:** CL §3.2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A0.1 | Dependencias de test: jackson-databind (+ records), hibernate-validator + expressly. | POM | compila |
| A0.2 | `JsonTestSupport` y `ValidationTestSupport`. | `src/test/.../support` | test de ejemplo |

**DoD:** un DTO se prueba en una línea.

### A1 · Comunes
**Objetivo:** errores, salud, info, paginación y rutas. **Depende de:** A0. **Diseño:** CL §3.8; RU §6; R2 §8

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A1.1 | `ErrorDTO(code, status, message, correlationId, details)` y `ErrorDetailDTO`. | `contract.common` | round-trip |
| A1.2 | `HealthDTO(status, components)` y `ComponentHealthDTO` (estados UP, DEGRADED, DOWN, NOT_INSTALLED). | `contract.common` | round-trip |
| A1.3 | `InfoDTO(version, buildTime, engines, counts)`. | `contract.common` | round-trip |
| A1.4 | `PageDTO<T>(items, total, offset, limit)` + límites (1–500). | `contract.common` | validación |
| A1.5 | `ApiPaths`: todas las rutas (RU §5, Anexo A.3, R2 §12). | `contract.common` | compila |

### A2 · Seguridad y administración
**Objetivo:** contrato del grupo C. **Depende de:** A1. **Diseño:** RU Anexo A.3, A.5

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A2.1 | `LoginDTO`, `TokenDTO(token, expiresAt, roles)`, `MeDTO`. | `contract.auth` | validación |
| A2.2 | `ApiKeyDTO`, `ApiKeyCreateDTO`, `ApiKeyCreatedDTO(+secret)`. | `contract.auth` | round-trip |
| A2.3 | `UserDTO` (sin contraseña), `UserCreateDTO` (contraseña ≥ 10), `UserUpdateDTO`, `RoleAssignmentDTO`. | `contract.user` | validación |
| A2.4 | `UserSettingDTO`. | `contract.user` | round-trip |
| A2.5 | `ProjectDTO`, `ProjectMemberDTO`. | `contract.project` | validación |
| A2.6 | `ConfigEntryDTO`, `HistoryDTO`. | `contract.admin` | round-trip |

### A3 · Jobs
**Objetivo:** contrato del grupo D. **Depende de:** A1. **Diseño:** CL §3.2; R2 §7

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A3.1 | `CreateJobDTO(type, payload)` con validación del tipo. | `contract.job` | validación |
| A3.2 | `JobDTO` y `PageDTO<JobDTO>`. | `contract.job` | round-trip |
| A3.3 | `JobEventsDTO(jobId, status, nextSequence, events)` y `JobEventDTO`. | `contract.job` | round-trip |
| A3.4 | `JobResultDTO(jobId, status, result, completedAt)` (result polimórfico). | `contract.job` | round-trip |
| A3.5 | `ScheduleDTO(name, cron, jobType, payload, enabled, nextFireAt)`. | `contract.job` | validación |
| A3.6 | `PostProcessTaskDTO(jobType, payload, onStatus)`. | `contract.job` | round-trip |

### A4 · Operaciones, stack RPN y ML
**Objetivo:** contrato del grupo E. **Depende de:** A1. **Diseño:** R2 §5, §12

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A4.1 | `OperationDTO(token, name, category, arity, description, example, source)`. | `contract.operation` | round-trip |
| A4.2 | `OperationExecuteDTO(inputs[StackElementDTO], params)` y `OperationResultDTO(outputs)`. | `contract.operation` | validación |
| A4.3 | `StackElementDTO(type, ref, value, meta)` (`ref` tipo `signal:12`; `value` en línea para escalares y vectores pequeños). | `contract.stack` | validación (ref xor value) |
| A4.4 | `RpnEvaluateDTO(expression, inputs)` y `RpnResultDTO(stack)`. | `contract.stack` | round-trip |
| A4.5 | `StackSessionDTO(id, depth, top, expiresAt)`, `StackPushDTO`, `StackApplyDTO(token, params)`, `StackSnapshotDTO`. | `contract.stack` | validación |
| A4.6 | `AlgorithmDTO` (campos de `AlgorithmDescriptor`), `AlgorithmRunDTO(params, mode)` y `AlgorithmResultDTO(success, consoleOutput, chartHtml, metrics)`. | `contract.ml` | round-trip |

### A5 · Archivos y datos
**Objetivo:** contrato del grupo F. **Depende de:** A1. **Diseño:** R2 §6, §12

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A5.1 | `StoredFileDTO(id, fileName, mediaType, sizeBytes, sha256, createdAt, origin)`. | `contract.file` | round-trip |
| A5.2 | `ImportDTO(fileId, format, options)` con formatos WAV, CSV, OHLCV_CSV, JSON, HDF5 e IMAGE. | `contract.data` | validación |
| A5.3 | `SignalDTO(id, name, projectId, unit, sampleRate, length, meta)` y `SignalDataPageDTO`. | `contract.data` | round-trip |
| A5.4 | `SignalGroupDTO`, `DatasetDTO(id, name, columns, rows, format, origin)`. | `contract.data` | round-trip |
| A5.5 | `DbConnectionDTO` (password solo de escritura), `DbConnectionTestDTO`, `DataImportQueryDTO`. | `contract.data` | `password` nunca en la respuesta |

### A6 · Pipelines, escenarios y archivo
**Objetivo:** contrato del grupo G. **Depende de:** A4. **Diseño:** R2 §5; RU Anexo A.3

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A6.1 | `PipelineStepDTO(kind: LOAD\|RPN\|ALGORITHM\|SAVE, operation, params)` y `PipelineDTO(id, name, projectId, steps, version)`. | `contract.pipeline` | validación (≥ 1 paso, LOAD primero) |
| A6.2 | `PipelineVersionDTO`, `CurrentVersionDTO`, `BatchConfigDTO(chunkSize, parallelism)`. | `contract.pipeline` | round-trip |
| A6.3 | `ScenarioDTO(…, stackSnapshot, parameters, golden)`, `ScenarioEntityDTO`, `ScenarioRunDTO`. | `contract.scenario` | round-trip |
| A6.4 | `ScenarioCompareDTO(runA, runB, equal, differences, tolerance)`. | `contract.scenario` | round-trip |
| A6.5 | `ArchiveDTO`, `RollbackDTO`. | `contract.archive` | round-trip |

### A7 · Streaming y alertas
**Objetivo:** contrato del grupo I. **Depende de:** A1. **Diseño:** RU Anexo A.3

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A7.1 | `WindowSpecDTO(type, unit, size, slide)`. | `contract.stream` | validación |
| A7.2 | `StreamDTO(name, sourceType, window, pipelineId, retention, state)`. | `contract.stream` | validación |
| A7.3 | `StreamEventBatchDTO(points[{timestamp, values}])` y `StreamResultDTO`. | `contract.stream` | límite de lote |
| A7.4 | `AlertRuleDTO`, `AlertDTO`. | `contract.alert` | round-trip |

### A8 · Modelos y ModelForge
**Objetivo:** contrato del grupo H. **Depende de:** A1. **Diseño:** R2 §8

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A8.1 | `ModelDTO(id, name, origin: MERLABCORE\|MODELFORGE, algorithm, status, metrics)` y `ModelFileDTO`. | `contract.model` | round-trip |
| A8.2 | `TrainRequestDTO(datasetRef, algorithm, params)`. | `contract.model` | validación |
| A8.3 | `PredictRequestDTO(inputs)` y `PredictResultDTO(outputs, modelVersion, latencyMs)`. | `contract.model` | round-trip |
| A8.4 | `ModelForgeStatusDTO(installed, reachable, version, queue)`. | `contract.model` | round-trip |

### A9 · PegasusRAG
**Objetivo:** contrato del grupo J (forma de referencia de la empresa, código propio). **Depende de:** A1. **Diseño:** CL §3.2, §3.9; R2 §9

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A9.1 | `RagRequestDTO(useCaseId, sessionId, userInput, orchestrationMode)`. | `contract.rag` | validación |
| A9.2 | `RagResponseDTO` + `RagArtifactDTO`, `RagErrorDTO`, `RagTraceDTO`, `RagTraceEventDTO`, `RagAuditDTO`. | `contract.rag` | round-trip |
| A9.3 | `UseCaseDTO`, `FlowListDTO`. | `contract.rag` | round-trip |
| A9.4 | `ConversationDTO`, `ConversationMessageDTO` (lista y mensajes). | `contract.rag` | round-trip |
| A9.5 | `RunLogDTO`, `RunLogEntryDTO`, `RunLogAnalysisDTO`. | `contract.rag` | round-trip |
| A9.6 | `RagIndexingDTO`, `RagExportDTO(format: JSON\|CSV, target)`. | `contract.rag` | validación |

### A10 · Administración y plugins
**Objetivo:** contrato de los grupos K y L. **Depende de:** A1. **Diseño:** RU Anexo A.3

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| A10.1 | `ComponentDTO` (lista de componentes) y `MetricsDTO`. | `contract.admin` | round-trip |
| A10.2 | `PluginDTO`, `PluginRegisterDTO`. | `contract.plugin` | validación |

**DoD del grupo A:** `stackflow-api-contract` completo (salvo Merlynix, grupo N).

---

## Grupo Q · Prueba de concepto Quarkus

Aprobado por la usuaria el 05.12.2026: comparar WildFly y Quarkus **con datos** antes de construir el grupo B, que es el primero que depende del servidor. El grupo A (DTOs) es independiente del servidor y no se ve afectado. Se hace **después** de que el trading T1 funcione (proyecto `merlab-trading`).

### Q0 · PoC Quarkus frente a WildFly
**Objetivo:** decidir el servidor con una prueba real y corta (1–2 días). **Depende de:** A1, A4 y el trading T1. **Diseño:** FUTURO_SPRING.md (equivalencias, aplicables también a Quarkus); DISENO_REVISION_2 §2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| Q0.1 | **Spike:** elegir una versión LTS de Quarkus compatible con Java 17, sus extensiones (REST + Jackson, Hibernate ORM, JDBC MariaDB, SmallRye OpenAPI y Health) y el IDE para la prueba (VS Code o IntelliJ con soporte Quarkus). | Umsetzungsplan | decisión escrita |
| Q0.2 | Proyecto de prueba **fuera del build principal** (carpeta `poc/quarkus`, o rama `poc/quarkus`), con un módulo `host-quarkus` que reutiliza `stackflow-domain` y `stackflow-api-contract`. | `poc/quarkus/` | `mvn quarkus:dev` arranca |
| Q0.3 | Endpoints `/info` y una operación de MerLabCore (por ejemplo `fft` sobre un vector en línea) con un port y un adaptador mínimos. Requiere merlab-core en `~/.m2` (como E1.1). | `poc/quarkus/` | respuesta JSON correcta |
| Q0.4 | DataSource MariaDB (`stackflowdb`, puerto 3307) en `application.properties` + health de BD. | `application.properties` | `/q/health/ready` UP |
| Q0.5 | Tests: un `@QuarkusTest` del endpoint y el mismo `IndexIT` de caja negra (R5) lanzado contra Quarkus con `-Dstackflow.baseUrl`. | tests | verdes |
| Q0.6 | Informe comparativo medido WildFly frente a Quarkus: arranque, memoria, ciclo de cambio (dev mode frente a redeploy), esfuerzo de configuración y experiencia en el IDE. | `design/POC_QUARKUS.md` | informe escrito |
| Q0.7 | 👤 Decisión **DA-006**: WildFly o Quarkus (solo con ROGER). Si es Quarkus: Revisión 3 del diseño y del roadmap desde el grupo B (host, servicios sin EJB, configuración). | `design/DECISIONES.md` | decisión registrada |
| Q0.8 | **Revisión 3** (DA-006, solo documentación): diseño y roadmap desde el grupo B para Quarkus 3.40 + CDI + Java 21 (host desde `poc/quarkus`, servicios y DAOs CDI, `application.properties`, R1–R8 y ArchUnit sin EJB, destino de `stackflow-host-wildfly`, seguridad por tokens OIDC/API key, tres capas), más README y AGENTS. | `design/DISENO_REVISION_3.md`, `ROADMAP.md`, `TRACKING.md` | revisión escrita; la usuaria la aprueba con ROGER |

**DoD:** decisión DA-006 tomada con datos; el resto del roadmap, ajustado si hace falta.

---
## Grupo B · Infraestructura web

### B0 · Base Quarkus
**Objetivo:** pasar el proyecto a Quarkus 3.40 + Java 21 sin añadir funciones (DA-006). **Depende de:** Q0.8. **Diseño:** R3 §0, §2, §13, §15, §16

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| B0.1 | Java 21 (`maven.compiler.release` 21) e importación del BOM de Quarkus 3.40.2 en el parent; Jackson y Hibernate Validator salen del BOM. | parent `pom.xml` | `clean verify` verde; tests del contrato verdes |
| B0.2 | Crear `stackflow-host-quarkus` a partir de `poc/quarkus`: `application.properties`, puerto 8090, `root-path` `/stackflow`, DataSource, health, `index.html`. | `stackflow-host-quarkus` | `quarkus:dev` arranca; `IndexIT` verde contra 8090 |
| B0.3 | 👤 Quitar `stackflow-host-wildfly`, `poc/quarkus`, `scripts/deploy.ps1` y `scripts/wildfly/*.cli`; mover la base de ITs al host nuevo y el fichero local de credenciales a `config/stackflow.local.properties` (lo mueve la usuaria). | POMs, `scripts/`, `config/` | build verde; la app arranca con el fichero nuevo |
| B0.4 | `jandex-maven-plugin` en `adapter-jakarta`; reglas ArchUnit de R3 §13 (nadie usa `jakarta.ejb`, host Quarkus). | `stackflow-architecture-tests` | ArchUnit verde |
| B0.5 | 👤 NetBeans: acción «Quarkus Dev» (`nbactions.xml`, git-ignored) y Run/Debug con el puerto 5005. | `nbactions.xml` | la usuaria lo confirma |

### B1 · Aplicación JAX-RS
**Objetivo:** arrancar el REST. **Depende de:** A1, B0. **Diseño:** CL §3.1

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| B1.1 | `StackflowApplication` (`@ApplicationPath("api/v1")`, una sola) en `host-quarkus`. | `host.StackflowApplication` | arranca |
| B1.2 | JSON con `quarkus.jackson.*` en `application.properties` (records, `NON_NULL`, campo desconocido → 400, locale `en`) + test de serialización. | `application.properties`, `adapter-jakarta` | `@QuarkusTest` |

### B2 · Modelo de errores
**Objetivo:** todo error sale como `ErrorDTO`. **Depende de:** B1. **Diseño:** CL §3.8, §7.2; R2 §8

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| B2.1 | `ErrorCode` (con estado HTTP; incluye `ENGINE_NOT_INSTALLED`, `CAPABILITY_NOT_SUPPORTED`, `ALGORITHM_NOT_EXECUTABLE`, `OPERATION_NOT_ALLOWED`). | `stackflow-domain` | unit test |
| B2.2 | Excepciones `StackflowException` y subclases (NotFound, Conflict, Validation, JobNotFinished, EngineNotInstalled, EngineUnavailable, UpstreamTimeout, UnprocessableResult). | `stackflow-domain` | unit tests |
| B2.3 | `ErrorDTOFactory` (Java puro, política de detalle dev/prod). | `adapter-jakarta` | unit test |
| B2.4 | `StackflowExceptionMapper`, `ConstraintViolationExceptionMapper`, `WebApplicationExceptionMapper`. | `adapter-jakarta` | unit tests |

### B3 · Filtros
**Objetivo:** correlación, logging y CORS. **Depende de:** B2. **Diseño:** CL §4.5

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| B3.1 | `CorrelationIdFilter` (header, MDC, respuesta). | `adapter-jakarta` | unit test |
| B3.2 | `RequestLoggingFilter` (sin cuerpos ni secretos). | `adapter-jakarta` | log |
| B3.3 | `CorsFilter` (FlowScope dev `http://localhost:5173` por defecto). | `adapter-jakarta` | OPTIONS → 204 |

### B4 · Health, info y OpenAPI
**Objetivo:** endpoints comunes. **Depende de:** B2. **Diseño:** CL §5.5; R2 §11 (`MonitorServiceBean`)

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| B4.1 | Crear `stackflow-runtime`: `EngineHealth`, `HealthState` (en domain) y `MonitorService`/`MonitorServiceBean.health()` (agregación; NOT_INSTALLED no es fallo). | `runtime` | unit tests |
| B4.2 | `HealthResource` (`/health/live`, `/health/ready`) e `InfoResource` (`/info`). | `adapter-jakarta` | `curl` 200 |
| B4.3 | OpenAPI con `quarkus-smallrye-openapi` + Swagger UI en `/stackflow/q/swagger-ui` (R3 §15). | `host-quarkus` | `/stackflow/q/openapi` visible |
| B4.4 | Anotaciones OpenAPI con **ejemplos reales** (`@ExampleObject`) en los resources existentes. | `adapter-jakarta`, `api-contract` | los ejemplos funcionan en Swagger |

### B5 · ITs base
**Objetivo:** proteger lo común. **Depende de:** B4, 0.4.3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| B5.1 | `HealthIT`. | `*IT` | verde |
| B5.2 | `ErrorFormatIT` (404 y JSON inválido → `ErrorDTO` con `correlationId`). El JSON inválido se prueba en C3.2 (primer endpoint con cuerpo). | `*IT` | verde |

**DoD del grupo B:** base web probada.

---

## Grupo C · Storage, seguridad y administración

### C1 · Base de datos y migraciones
**Objetivo:** esquema versionado. **Depende de:** 0.3.3, B4. **Diseño:** RU Anexo A.2; CL §6

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| C1.1 | Crear `stackflow-storage`; Flyway con `quarkus-flyway` (`migrate-at-start`). | `storage`, `application.properties` | arranca |
| C1.2 | `V001__baseline.sql` desde `docs/v1/sqlscript_stackflowdb.sql` (InnoDB, utf8mb4, FKs, índices). `baselineOnMigrate` (baseline = versión 1) ya se activó en C1.1, porque `stackflowdb` tiene el esquema v1. | `db/migration` | 27 tablas |
| C1.3 | `V002__jobs.sql` (`job_queue` ampliada + `job_events`). | migración | `DESCRIBE job_events` |
| C1.4 | `V003__security.sql` (`api_keys` + roles ADMIN, ANALYST, VIEWER, AUDITOR). | migración | roles |
| C1.5 | `V004__files.sql` (`stored_files`). | migración | tabla |
| C1.6 | Hibernate ORM en `application.properties` (entidades de `storage` indexadas con Jandex) + health de la BD agregado en `MonitorServiceBean`. | `storage` | `/health/ready` muestra la BD |
| C1.7 | 👤 Admin inicial desde `STACKFLOW_ADMIN_PASSWORD` (`AdminBootstrapBean`). | `storage` | login tras C3 |

### C2 · Usuarios y roles
**Objetivo:** CRUD de usuarios. **Depende de:** C1, A2. **Diseño:** RU Anexo A.3, A.5

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| C2.1 | Entidades `Users`, `Roles`, `UserRoles`; `UserDao`/`UserDaoBean`, `RoleDao`/`RoleDaoBean`. | `storage` | IT de DAO |
| C2.2 | Crear `stackflow-security`; `UserService`/`UserServiceBean` (BCrypt; 409 por duplicados). Se puede leer `UserServiceBean` v1 como referencia. | `security` | JUnit + Mockito |
| C2.3 | `UserMapper` + `UserResource` (`/users` CRUD, `/users/{id}/roles`). | `adapter-jakarta` | IT |

### C3 · Autenticación
**Objetivo:** JWT + API key. **Depende de:** C2. **Diseño:** CL §4.5; RU Anexo A.3

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| C3.1 | `JwtServiceBean` (HS256, secreto y caducidad de la config). | `security` | unit tests |
| C3.2 | `AuthResource` (`POST /auth/login`, `GET /auth/me`). Añadir a `ErrorFormatIT` el caso de JSON inválido contra `POST /auth/login` (pendiente de B5.2: antes no había endpoint con cuerpo). | `adapter-jakarta`, `ErrorFormatIT` | IT; JSON inválido → 400 `ErrorDTO` con `correlationId` |
| C3.3 | `AuthFilter` (Bearer o `X-API-Key` → `SecurityContext`); rutas públicas: health, login, openapi. | `adapter-jakarta` | 401 |
| C3.4 | `@RolesAllowed` activo y aplicado a los resources existentes. | resources | 403 |
| C3.5 | API keys: entidad `ApiKeys`, DAO, `ApiKeyServiceBean` (hash SHA-256) y `ApiKeyResource`. | `storage`, `security`, `adapter-jakarta` | IT |

### C4 · Ajustes y proyectos
**Objetivo:** `user_settings`, `projects`, `project_users`. **Depende de:** C3. **Diseño:** RU Anexo A.3

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| C4.1 | Ajustes: entidad, DAO, `UserSettingServiceBean`, `/users/me/settings`. | varios | IT |
| C4.2 | Crear `stackflow-application`; proyectos: entidad, DAO, `ProjectServiceBean`, `ProjectResource`. | varios | IT |
| C4.3 | Miembros `/projects/{id}/members`. | `ProjectResource` | IT |
| C4.4 | `ProjectAccessPolicy` (Java puro) reutilizada por F, G y H. | `application` | unit tests |

### C5 · Configuración e historial
**Objetivo:** `ConfigProvider` (v1) y `history`. **Depende de:** C3. **Diseño:** RU §6

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| C5.1 | `ConfigProvider` (MicroProfile Config: entorno, sistema y `application.properties` > tabla `config` > defaults) + `ConfigKeys` + `ConfigServiceBean` con caché y reload. | `application` | unit tests |
| C5.2 | `ConfigResource` (`/admin/config`, claves secretas ocultas). | `adapter-jakarta` | IT |
| C5.3 | Historial: evento CDI `EntityChangedEvent` → `HistoryServiceBean` (`@Observes`) → tabla `history`. | `application` | unit test |
| C5.4 | `HistoryResource` (`/history`, AUDITOR). | `adapter-jakarta` | IT |

**DoD del grupo C:** BD, usuarios, seguridad, proyectos, config e historial.

---

## Grupo D · Jobs: Orchestrator y Worker

### D1 · Dominio de jobs
**Objetivo:** modelo y estados. **Depende de:** B2. **Diseño:** CL §4.1; R2 §7

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| D1.1 | `JobId`, `JobType` con los mismos nombres que `contract.job.JobTypes` (DA-005: ML_ALGORITHM, ML_EXAMPLE, ML_PIPELINE, ML_SCENARIO, MODELFORGE_TRAIN, ML_PREDICT, RAG_QUERY, RAG_SCENARIO, RAG_INDEXING, DATA_IMPORT, SCENARIO_REGRESSION, POST_PROCESS, TEST_ECHO) y `JobStatus.canTransitionTo` (tabla CL §4.1). | `domain` | unit test de toda la tabla |
| D1.2 | `Job`, `JobEvent`, `JobResult`, `JobQuery`, `JobContext` (interfaz). | `domain` | unit tests |

### D2 · Persistencia
**Objetivo:** `job_queue` + `job_events`. **Depende de:** D1, C1.3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| D2.1 | Entidades `JobQueue` (`@Version`, `event_seq`) y `JobEvents`. | `storage` | compila |
| D2.2 | `JobQueueDao`/`JobQueueDaoBean` (transiciones válidas, `appendEvent` atómico, `findByStatus`). | `storage` | IT |

### D3 · Ejecución
**Objetivo:** Orchestrator + Worker. **Depende de:** D2. **Diseño:** R2 §7; CL §5.2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| D3.1 | Crear `stackflow-jobs`; `JobHandler` + `DefaultJobContext` (Java puro). | `jobs` | unit test |
| D3.2 | `WorkerServiceBean.execute` (con `ManagedExecutor`): elige el handler, gestiona los estados y los eventos. | `jobs` | JUnit + Mockito; `@QuarkusTest` de la transacción en el hilo del job |
| D3.3 | `SerialExecutionBean` (`@ApplicationScoped`, ejecutor de un solo hilo) para el trabajo no paralelizable. | `jobs` | unit test |
| D3.4 | `OrchestratorServiceBean`: `scheduleJob`, `cancel` (CANCELLING). `triggerEvent` pasa a I3.3. | `jobs` | unit tests |
| D3.5 | Timeouts y reintentos por tipo (config). | `jobs` | unit tests |
| D3.6 | `JobRecoveryBean` (`@Observes StartupEvent`): huérfanos → FAILED `SERVER_RESTART`. | `jobs` | IT |
| D3.7 | `TestEchoJobHandler` (solo con `stackflow.jobs.testEcho=true`). | `jobs` | unit test |

### D4 · REST de jobs
**Objetivo:** `/jobs…`. **Depende de:** D3, A3, C3. **Diseño:** RU §5.5

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| D4.1 | `JobQueueServiceBean` (get, list, events, result 409) con control de acceso. | `jobs` | unit tests |
| D4.2 | `JobMapper` + `JobResource` (POST 202, GET, events, result, DELETE). | `adapter-jakarta` | IT con TEST_ECHO |

### D5 · Eventos en tiempo real
**Objetivo:** `/ws/jobs/{id}`. **Depende de:** D4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| D5.1 | `JobEventBus` (Java puro, suscriptores) + `JobSocketEndpoint` (token en el handshake). | `jobs`, `adapter-jakarta` | IT WS |

### D6 · Post-proceso y schedules
**Objetivo:** `post_process_tasks` y `schedules` (scheduleJob v1). **Depende de:** D4, A3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| D6.1 | Post-proceso: entidad, DAO, `PostProcessServiceBean` (`@Observes JobFinishedEvent`) y `/jobs/{id}/post-process-tasks`. | varios | IT |
| D6.2 | Schedules: entidad, DAO y validación de cron (`cron-utils`). | `storage`, `jobs` | unit test |
| D6.3 | `ScheduleServiceBean` con `quarkus-scheduler` (programático; timers reconstruidos desde `schedules` al arrancar; `SKIP` si se solapan). | `jobs` | IT |
| D6.4 | `ScheduleResource` (CRUD, pause, resume). | `adapter-jakarta` | IT |

**DoD del grupo D:** jobs completos, programables y observables.

---

## Grupo E · MerLabCore: el grupo principal

> ### ⚠️ MEGANOTA · Cómo se reparten MerLabCore, el REST y el frontend (11.12.2026, DA-010)
>
> 1. **MerLabCore calcula. El REST devuelve NÚMEROS. El frontend DIBUJA** (Plotly.js en FlowScope). En el servidor no hay gráficos.
> 2. **Algoritmos reales:** la respuesta trae todos los números que necesita su gráfico, no solo el resultado final.
> 3. **Demos:** solo sirven para ver que la librería funciona. Las que crean una página Plotly la devuelven en la respuesta. Las que abren una ventana (XChart) o el navegador en el servidor **quedan fuera de la lista del REST**; siguen en MerLabCore y se ejecutan en el IDE. Es una excepción a DA-008 decidida por el usuario.
> 4. **XChart se queda como librería del servidor**, sin abrir ventanas: hoy `RPNParser` no carga sin ella. Eso es un defecto de diseño de MerLabCore, no una necesidad.
> 5. **MerLabCore se acomodará después**, en su propio proyecto y solo cuando el usuario lo pida. Todo lo encontrado, con su arreglo y su orden: **[design/ACOMODO_MERLABCORE.md](design/ACOMODO_MERLABCORE.md)**. No frena ningún paso: mientras tanto, lo resuelve el adaptador.
> 6. **Si encuentras otro defecto en MerLabCore**, no lo arregles desde aquí: añádelo a ese documento.

**El REST existe para MerLabCore** (DA-008). Este grupo la conecta **entera**: 436 clases públicas (955 con las internas), 41 operaciones RPN y 296 demos. No se quita ni se bloquea nada. El reparto de cada clase y cada demo está en [MERLABCORE_COBERTURA.md](MERLABCORE_COBERTURA.md).

**32 milestones y 284 micropasos.** E1–E4 ponen la base; desde E5, cada paso conecta una pieza o una pareja de piezas afines, siempre con la misma forma:

1. **Se ejecuta** por el endpoint común de E4.9, con los datos de la petición: construir, entrenar si tiene entrenador, predecir o generar, y leer el resultado. La conexión es automática (E4.7); si la clase necesita algo especial, se escribe en este paso.
2. **Ejemplo en Swagger** con datos que funcionan al pulsar *Execute*, y un ejemplo `main()`. Si el resultado se puede dibujar, trae todos los números de su gráfico (DA-010).
3. **Sus demos** del catálogo se ejecutan desde el servidor.
4. **Verificación común:** el resultado por REST es igual al de la llamada directa en Java con los mismos datos y la misma semilla; unos datos mal formados dan un error claro; el log queda limpio.

Los entrenamientos de estos pasos son los pequeños de MerLabCore (tablas de ejemplo, en Java). El entrenamiento grande sigue siendo de ModelForge (grupo H). StackFlow no reimplementa nada: siempre ejecuta la clase de MerLabCore.

| Milestone | Tema | Pasos | Qué te aporta |
|---|---|---|---|
| **E1** | Integración de MerLabCore | 7 | Tu librería entera dentro del servidor, sin cambiarla y sin quitarle nada. Al terminar, el servidor arranca con ella y lo comprueba en cada arranque. |
| **E2** | Motor RPN y sesiones | 5 | Escribir una expresión como en tu consola (`señal norm fft`) y recibir el resultado por REST, o ir paso a paso con un stack que se conserva entre llamadas. |
| **E3** | Registry de operaciones | 4 | Un catálogo buscable de todo lo que el servidor sabe hacer, con descripción y ejemplo de cada cosa. |
| **E4** | Catálogo, demos y forma común de ejecutar algoritmos | 11 | Las 738 entradas de tu catálogo visibles por REST, las demos ejecutables, y la pieza común con la que después se conecta cada algoritmo con tus propios datos. El resultado son siempre números, con todo lo que el frontend necesita para dibujarlos (DA-010). |
| **E5** | Operaciones RPN, una por una | 15 | Cada operación de tu motor probada por REST contra la llamada directa en Java, con su ejemplo en Swagger. |
| **E6** | Señales: generar, procesar y medir | 7 | Crear señales de prueba y aplicar todo el procesamiento de señal y la estadística de MerLabCore, también lo que no tiene operación RPN. |
| **E7** | Gráficos, carga de datos y persistencia | 8 | Los datos de los gráficos de MerLabCore salen en números por REST, y sus cargadores leen CSV, JSON, HDF5, HTTP y bases de datos. |
| **E8** | Redes neuronales básicas | 14 | Perceptrón, regresión y redes multicapa: entrenar con una tabla pequeña y predecir. |
| **E9** | Clasificación clásica | 12 | Aprender de ejemplos etiquetados y clasificar casos nuevos. |
| **E10** | Agrupar y reducir dimensiones | 6 | Descubrir grupos en datos sin etiquetas y dibujar en 2D datos de muchas columnas. |
| **E11** | Asociación, recomendación, optimización y refuerzo | 7 | Reglas de compra conjunta, recomendaciones, búsqueda de óptimos y aprendizaje por recompensa. |
| **E12** | Series temporales | 4 | Predecir los siguientes valores de una serie; es la base de trading. |
| **E13** | Redes recurrentes | 8 | Aprender de secuencias: precios, audio, sensores. |
| **E14** | Modelos de espacio de estados | 9 | Secuencias largas con un coste bajo. |
| **E15** | Redes con memoria y redes de energía | 6 | Redes que guardan y recuperan información, y máquinas de Boltzmann. |
| **E16** | Texto y modelos de lenguaje | 8 | Del recuento de palabras a un GPT pequeño escrito en Java. |
| **E17** | Atención y Transformers | 13 | La familia Transformer completa, pieza a pieza. |
| **E18** | Imagen: redes convolucionales | 12 | Clasificar imágenes con las arquitecturas conocidas. |
| **E19** | Imagen: segmentar, detectar y Vision Transformers | 9 | Localizar objetos, separar zonas de una imagen y clasificar por atención. |
| **E20** | Autoencoders | 8 | Comprimir datos, quitar ruido y generar variantes. |
| **E21** | GAN | 9 | Dos redes que compiten para generar datos nuevos. |
| **E22** | Difusión y otros modelos generativos | 13 | Generar muestras quitando ruido paso a paso o valor a valor. |
| **E23** | Grafos: capas y operaciones | 6 | Datos con relaciones: redes sociales, moléculas, mercados conectados. |
| **E24** | Grafos: redes completas | 13 | Entrenar redes de grafos y predecir con ellas. |
| **E25** | Geometría y nubes de puntos | 7 | Trabajar con puntos 3D y mallas. |
| **E26** | Ciencia y física | 9 | Redes que aprenden ecuaciones y sistemas dinámicos. |
| **E27** | Redes neuromórficas | 6 | Neuronas que se comunican por impulsos, como en el cerebro. |
| **E28** | Comparar, componer y aprender a aprender | 9 | Medir parecidos con pocos ejemplos y construir redes a partir de otras. |
| **E29** | Multimodal | 12 | Combinar texto, imagen, audio y vídeo. |
| **E30** | Modelos fundacionales y modelos del mundo | 8 | Modelos grandes, modelos que imaginan el siguiente estado y acciones. |
| **E31** | Frontera | 13 | Las arquitecturas más nuevas de tu librería. |
| **E32** | Demos completas y cierre | 6 | Todas las demos comprobadas desde el servidor y la prueba final de que no falta nada. |

### E1 · Integración de MerLabCore
**Objetivo:** Tu librería entera dentro del servidor, sin cambiarla y sin quitarle nada. Al terminar, el servidor arranca con ella y lo comprueba en cada arranque. **Depende de:** B4, D3. **Diseño:** R2 §5; RU §8.2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E1.1 | 👤 `mvn install` de MerLabCore (sin cambios) y anotar la versión. | — | jar en `~/.m2` |
| E1.2 | Crear `stackflow-adapter-merlabcore` con la dependencia **completa** (DA-007, DA-008) y prueba de arranque. | POM | arranca |
| E1.3 | **Spike:** inventario del motor RPN: los 41 tokens, cuántos argumentos toma cada uno y qué tipos admite el stack (Signal, Complex[], DataSet, Double…); cómo deben funcionar `plot` y `save` en un servidor. | Umsetzungsplan | tabla |
| E1.4 | `StackElement`, `ElementType`, `OperationDescriptor`, `OperationSource` (domain) y `MerLabCorePort` (ports). | `domain`, `ports` | compila |
| E1.5 | `MerLabCoreAdapter` (Java puro) + producer CDI + `health()`; integrar en `MonitorServiceBean`. | `adapter-merlabcore` | `/health/ready` muestra merlabcore |
| E1.6 | Prueba de carga: las 955 clases del jar cargan dentro del servidor, una por una, con sus librerías. Si falla una sola, el build falla. | — | test de carga |
| E1.7 | Prueba de cobertura: lee [MERLABCORE_COBERTURA.md](MERLABCORE_COBERTURA.md) y falla si MerLabCore tiene una clase pública o una demo que no está en la lista (también las que añadas tú más adelante). | — | test de cobertura |

### E2 · Motor RPN y sesiones
**Objetivo:** Escribir una expresión como en tu consola (`señal norm fft`) y recibir el resultado por REST, o ir paso a paso con un stack que se conserva entre llamadas. **Depende de:** E1. **Diseño:** R2 §5

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E2.1 | Crear `stackflow-rpn`; `StackElementCodec`: convierte JSON en objetos de MerLabCore y al revés, sin perder datos, con prueba de ida y vuelta por tipo. | `rpn`, `adapter-merlabcore` | unit tests |
| E2.2 | `StackSession` (Java puro): push, pop, peek, snapshot, profundidad máxima. | `rpn` | unit tests |
| E2.3 | `MerLabCoreAdapter.applyRpn` con `RPNEngine`: **las 41 operaciones, también `plot` y `save`**. `plot` devuelve el título y los valores de la señal, sin dibujar (DA-010). | `adapter-merlabcore` | unit tests con ops reales |
| E2.4 | `RPNStackServiceBean`: sesiones en memoria con TTL y límite por usuario; `evaluate(expression)` con `RPNParser`. | `rpn` | JUnit + Mockito |
| E2.5 | `StackResource`: `/stack/evaluate` y `/stack/sessions…` (crear, push, pop, apply, snapshot, borrar). | `adapter-jakarta` | IT |

### E3 · Registry de operaciones
**Objetivo:** Un catálogo buscable de todo lo que el servidor sabe hacer, con descripción y ejemplo de cada cosa. **Depende de:** E2. **Diseño:** R2 §5, §12

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E3.1 | Crear `stackflow-registry`; `OperationRegistryBean`: carga al arrancar las operaciones RPN y los algoritmos; búsqueda por texto, categoría y fuente. | `registry` | unit tests |
| E3.2 | `OperationResource`: `GET /operations`, `GET /operations/{token}`. | `adapter-jakarta` | IT |
| E3.3 | `POST /operations/{token}/execute` (entradas en línea o refs; respuesta con salidas). | `adapter-jakarta`, `rpn` | IT con `fft` |
| E3.4 | Recuentos en `/info` (operaciones RPN, algoritmos). | `adapter-jakarta` | IT |

### E4 · Catálogo, demos y forma común de ejecutar algoritmos
**Objetivo:** Las 738 entradas de tu catálogo visibles por REST, las demos ejecutables, y la pieza común con la que después se conecta cada algoritmo con tus propios datos. **Depende de:** E3, D4. **Diseño:** CL §3.5, §5.3

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E4.1 | `MerLabCoreAdapter.listAlgorithms` / `runAlgorithm` (lectura de `AlgorithmCatalog`; demos con `ExampleRunner` en `SerialExecutionBean`). | `adapter-merlabcore` | unit tests |
| E4.2 | `MLCoreServiceBean` y `ExampleJobHandler` (`AlgorithmJobHandler` pasa a E4.9): una demo se ejecuta como job, con su texto de salida guardado. | `application`, `jobs` | JUnit + Mockito |
| E4.3 | `AlgorithmResource` (`/ml/algorithms…`, `/ml/examples…`, runs 202 o `mode=sync`). **Dos listas separadas:** `/ml/algorithms` tiene solo algoritmos para usar con datos; `/ml/examples`, solo demos. | `adapter-jakarta` | IT (p. ej. KMeans) |
| E4.4 | IT de paridad: todo lo que hace tu miniserver se puede hacer por REST (cada fila MerLabCore de RU §5.6). | `MerLabCoreParityIT` | verde |
| E4.5 | Gráficos Plotly de las demos: la página que crea la demo llega en la respuesta. Las demos que abren una ventana o el navegador en el servidor quedan fuera de la lista (DA-010); la lista definitiva sale de ejecutarlas una por una. | `PlotlyCapture` | IT con una demo con gráfico |
| E4.6 | **Diseño de la conversión automática** (DA-008): el servidor lee de cada clase del catálogo sus parámetros, sus métodos (`fit`, `train`, `predict`, `detect`…) y sus resultados, y la llama. Se fija el formato de la petición (`params`, `data`, acción) y el de los números del resultado (DA-010). Solo lo especial (una clase que recibe otra red o una función) se conecta a mano. 👤 Se acuerda contigo antes de programar. | — | diseño aprobado |
| E4.7 | `AlgorithmEngine`: conexión **automática** a partir de la propia clase (Java puro), con el formato de DA-012; primer algoritmo real: K-Means. Al final, lista de qué clases funcionan solas y cuáles no. | `KMeansProcessor2` | IT de K-Means |
| E4.8 | Conversión de datos para algoritmos: señales, tablas, matrices, listas de textos, lotes de secuencias. También archivos, solo dentro de `stackflow.ml.filesDir` (DA-012). | — | unit tests por tipo |
| E4.9 | `POST /ml/algorithms/{id}/runs`: **un solo endpoint** para todo el catálogo, con los datos en JSON, directo o como job. Los datos guardados en la base se añaden con el grupo F y el tiempo real con el grupo I, en el mismo endpoint o con la misma pieza. Las demos no pasan por aquí: tienen su propio endpoint, `/ml/examples`. | — | IT |
| E4.10 | Ejemplos de Swagger por algoritmo: al elegir uno, sus datos de ejemplo aparecen listos para *Execute*. | — | Swagger UI |
| E4.11 | **Números completos para dibujar** (DA-010): cada resultado trae todo lo que el frontend necesita para su gráfico (por ejemplo, el error de cada época y no solo el último). Formato por tipo en [ACOMODO_MERLABCORE §7](design/ACOMODO_MERLABCORE.md). | — | IT de K-Means y de un entrenamiento |

### E5 · Operaciones RPN, una por una
**Objetivo:** Cada operación de tu motor probada por REST contra la llamada directa en Java, con su ejemplo en Swagger. **Depende de:** E3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E5.1 | Sumar, restar, multiplicar y dividir señales (`+ - * /`). | `AddOp`, `SubtractOp`, `MultiplyOp`, `DivideOp` | común |
| E5.2 | Señales de distinta longitud: rellenar con ceros y políticas de alineación (`+pwz`), con sus variantes alternativas. | `AddPadWithZerosOp`, `BinaryLengthModeOp`, `RPNAlignmentPolicy`, `AlignmentPolicy`, `AddOpSimpleAlternative`, `AddPadWithZerosManualAlternative`, `MultiplyOpSignalOnlyAlternative`, `PadOpAlternative` | común |
| E5.3 | Ajustar valores: normalizar, escalar, recortar y mezclar (`norm scale clamp blend`). | `NormalizeOp`, `ScaleOp`, `ClampOp`, `BlendOp` | común |
| E5.4 | Cambiar la resolución: reducir e interpolar muestras (`dec ip`). | `DecimateOp`, `InterpolateOp` | común |
| E5.5 | Derivada e integral (`deriv intg`). | `DerivativeOp`, `IntegrateOp` | común |
| E5.6 | Convoluciones: normal, invertida y con paso (`conv convR convRS`). | `ConvolveOp`, `ConvolveReversedOp`, `ConvolveReversedWithStrideOp` | común |
| E5.7 | Filtros paso bajo, paso alto y paso banda (`lpf hpf bpf`). | `LowPassFilterOp`, `HighPassFilterOp`, `BandPassFilterOp` | común |
| E5.8 | Espectro y autocorrelación (`fft acor`). | `FFTOp`, `AutocorrelationOp` | común |
| E5.9 | Suavizado: media móvil, media ponderada y gaussiano (`movavg wma gsmooth`). | `MovingAverageOp`, `WeightedMovingAverageOp`, `GaussianSmoothingOp` | común |
| E5.10 | Medidas básicas: media, mediana, mínimo, máximo y rango (`mean median min max range`). | `MeanOp`, `MedianOp`, `MinOp`, `MaxOp`, `RangeOp` | común |
| E5.11 | Dispersión y forma: varianza, desviación, asimetría y curtosis (`var std skew kurt`). | `VarianceOp`, `StdDevOp`, `SkewnessOp`, `KurtosisOp` | común |
| E5.12 | Cruces por cero y LQR (`zcr lqr`). | `ZeroCrossingRateOp`, `LQROp` | común |
| E5.13 | Generar señales dentro de una expresión (`gsin gsinall gnorm gnormall`). | `GenerateSineOp`, `GenerateSineAllOp`, `GenerateNormalOp`, `GenerateNormalConfiguredOp` | común |
| E5.14 | `plot` por REST: el título y los valores llegan en la respuesta (DA-010) y la señal sigue en el stack, igual que hoy. | `PlotOp` | común |
| E5.15 | `save` por REST: guarda la señal en la base de datos y la deja en el stack, igual que hoy. | `SaveOp` | común |

### E6 · Señales: generar, procesar y medir
**Objetivo:** Crear señales de prueba y aplicar todo el procesamiento de señal y la estadística de MerLabCore, también lo que no tiene operación RPN. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E6.1 | Generador de señales: senos, ruido y demás formas. | `SignalGenerator`, `AbstractSignalGenerator`, `SignalProvider` | común |
| E6.2 | Generador a medida y distribuciones estadísticas. | `CustomSignalGenerator`, `DistributionGenerator` | común |
| E6.3 | `SignalProcessor`, primera parte: aritmética, filtros y convoluciones. | `SignalProcessor` | común |
| E6.4 | `SignalProcessor`, segunda parte: espectro, remuestreo, suavizado y el resto de sus métodos. | — | común |
| E6.5 | `StatisticalProcessor`: todas sus medidas. | `StatisticalProcessor` | común |
| E6.6 | Extracción de características y escalado estándar. | `FeatureExtractor`, `StandardScaler` | común |
| E6.7 | `SignalManager` y `SignalPipelineFacade`: encadenar pasos con la fachada de MerLabCore. | `SignalManager`, `SignalPipelineFacade` | común |

### E7 · Gráficos, carga de datos y persistencia
**Objetivo:** Los datos de los gráficos de MerLabCore salen en números por REST, y sus cargadores leen CSV, JSON, HDF5, HTTP y bases de datos. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E7.1 | Clases de gráficos XChart: cargan en el servidor, pero no abren ventanas ni se ofrecen por REST (DA-010). Los valores de la señal salen en números y los dibuja el frontend. | `SignalPlotter`, `SignalPlotter`, `ChartType`, `ChartType` | común |
| E7.2 | `PlotlyBrowserViewer`: entrega la página de las demos (E4.5). Las aplicaciones de prueba que abren una ventana o el navegador cargan, pero no se ofrecen por REST (DA-010). | `PlotlyBrowserViewer`, `PlotlyTestApp`, `PlotlyTestApp2` | común |
| E7.3 | Conjuntos de datos: construir, guardar y leer. | `DataSetBuilder`, `DataSetIO` | común |
| E7.4 | Datos sintéticos de círculos. | `SyntheticCirclesDataset`, `SyntheticCirclesLoader` | común |
| E7.5 | Cargar CSV y JSON. | `DataLoader`, `DataLoaderConfig`, `DataLoaderFactory`, `CSVDataLoader`, `JSONDataLoader`, `SimpleCSVDataLoader` | común |
| E7.6 | Cargar por HTTP: CSV y JSON. | `HTTPCSVDataLoader`, `HTTPJSONDataLoader` | común |
| E7.7 | Cargar HDF5. | `HDF5DataLoader` | común |
| E7.8 | Señales y datos desde la base de datos. | `DatabaseConfig`, `DatabaseManager`, `SignalDatabaseLoader`, `SignalPersistenceFacade`, `DataSetDatabaseLoader`, `SimpleDataSetDatabaseLoader` | común |

### E8 · Redes neuronales básicas
**Objetivo:** Perceptrón, regresión y redes multicapa: entrenar con una tabla pequeña y predecir. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E8.1 | Funciones de activación por número. | `ActivationFunction`, `ActivationFunctions`, `ELUActivation`, `LeakyReLUActivation`, `PReLUActivation` | común |
| E8.2 | Funciones de activación por vector, medidas de distancia y modos. | `VectorActivationFunction`, `VectorActivationFunctions`, `DistanceMetrics`, `Mode` | común |
| E8.3 | Capas: densa, BatchNorm y Dropout. | `Layer`, `BatchNormLayer`, `DropoutLayer` | común |
| E8.4 | Interfaces comunes de red y de entrenador; gestor de redes. | `NeuralNetworkProcessor`, `DefaultNeuralNetworkProcessor`, `NeuralNetworkManager`, `ModelTrainer`, `Trainer`, `Trainer2`, `TrainerFactory`, `TrainerFactory2` | común |
| E8.5 | Perceptrón con entrenamiento. | `ConfigPerceptronProcessor`, `PerceptronTrainer` | común |
| E8.6 | Modelo lineal y regresión lineal con entrenamiento. | `LinearProcessor`, `RegressionModel`, `RegressionTrainer`, `LinearRegressionTrainer` | común |
| E8.7 | Regresión logística. | `LogisticRegressionProcessor`, `LogisticTrainer`, `BackpropLogisticTrainer`, `BackpropLogisticTrainer2`, `LegacyLogisticTrainerAdapter` | común |
| E8.8 | Regresión logística por capas. | `LayerLogisticRegressionProcessor`, `LayerLogisticTrainer`, `LayerBackpropLogisticTrainer` | común |
| E8.9 | Red multicapa (MLP) y retropropagación. | `MultiLayerPerceptronProcessor`, `MLPTrainer`, `BackpropMLPTrainer`, `LegacyMLPTrainerAdapter` | común |
| E8.10 | Todas las demos de regresión con MLP y del precio de casas, con sus gráficos. | — | común |
| E8.11 | Todas las demos de clasificación con MLP, con sus gráficos. | — | común |
| E8.12 | Informe de un modelo: tamaño y parámetros. | `ModelInfo`, `ModelReporter` | común |
| E8.13 | Variantes experimentales de capas y activaciones. | `BasicIdentityActivationAlternative`, `BasicLayerLogisticRegressionAlternative`, `BasicLinearProcessorAlternative`, `BasicPerceptronProcessorAlternative`, `BasicReLUActivationAlternative`, `BasicSigmoidActivationAlternative`, `BasicTanhActivationAlternative` | común |
| E8.14 | Variantes experimentales de regresión y sus entrenadores. | `LinearRegressionModel`, `SimpleRegressionModel`, `LogisticRegressionTrainer`, `ModelTrainer4`, `SimpleLinearRegressionTrainer`, `SimpleLinearRegressionTrainer2`, `SimpleLinearRegressionTrainer3`, `SimpleLinearRegressionTrainer4`, `SimpleModelTrainer`, `SimpleRegressionTrainer` | común |

### E9 · Clasificación clásica
**Objetivo:** Aprender de ejemplos etiquetados y clasificar casos nuevos. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E9.1 | Vecinos más próximos (KNN). | `KNearestProcessor2`, `KNearestTrainer`, `KNearestTrainer2`, `KNearestTrainer`, `BasicKNearestProcessorAlternative` | común |
| E9.2 | Naive Bayes gaussiano (números). | `GaussianNaiveBayesProcessor`, `GaussianNaiveBayesTrainer` | común |
| E9.3 | Naive Bayes multinomial (conteos, textos). | `MultinomialNaiveBayesProcessor`, `MultinomialNaiveBayesTrainer` | común |
| E9.4 | Árbol de decisión. | `DecisionTreeProcessor`, `DecisionTreeTrainer` | común |
| E9.5 | Árbol condicional. | `ConditionalDecisionTreeProcessor`, `ConditionalDecisionTreeTrainer` | común |
| E9.6 | Random Forest. | `RandomForestProcessor`, `RandomForestTrainer` | común |
| E9.7 | AdaBoost. | `AdaBoostProcessor`, `AdaBoostTrainer` | común |
| E9.8 | Gradient Boosting. | `GradientBoostingProcessor` | común |
| E9.9 | SVM lineal. | `LinearSVMProcessor` | común |
| E9.10 | SVM polinómica y SVM RBF. | `PolynomialSVMProcessor`, `RBFSVMProcessor` | común |
| E9.11 | Learning Vector Quantization (LVQ). | `LearningVectorQuantizationProcessor` | común |
| E9.12 | Red bayesiana. | `BayesianNetworkProcessor` | común |

### E10 · Agrupar y reducir dimensiones
**Objetivo:** Descubrir grupos en datos sin etiquetas y dibujar en 2D datos de muchas columnas. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E10.1 | K-Medians. | `KMediansProcessor2` | común |
| E10.2 | Agrupamiento jerárquico. | `HierarchicalClusteringProcessor` | común |
| E10.3 | Mapa autoorganizado (SOM). | `SOMProcessor2` | común |
| E10.4 | Teoría de resonancia adaptativa (ART). | `AdaptiveResonanceTheoryProcessor` | común |
| E10.5 | PCA y PCA en 2D. | `PcaTransformer`, `Pca2DTransformer` | común |
| E10.6 | t-SNE. | `TsneTransformer`, `Fixed2DTsneAlternative` | común |

### E11 · Asociación, recomendación, optimización y refuerzo
**Objetivo:** Reglas de compra conjunta, recomendaciones, búsqueda de óptimos y aprendizaje por recompensa. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E11.1 | Apriori: conjuntos frecuentes y reglas. | `AprioriProcessor` | común |
| E11.2 | Eclat. | `EclatProcessor` | común |
| E11.3 | Recomendación por usuarios y por artículos. | `UserBasedCollaborativeFilteringProcessor`, `ItemBasedCollaborativeFilteringProcessor` | común |
| E11.4 | Algoritmo genético. Recibe la función a optimizar como fórmula RPN (DA-012). | `GeneticAlgorithmProcessor` | común |
| E11.5 | Recocido simulado. Recibe la función a optimizar como fórmula RPN (DA-012). | `SimulatedAnnealingProcessor` | común |
| E11.6 | Q-Learning con tabla. | `TabularQLearningProcessor` | común |
| E11.7 | Deep Q-Network (DQN). | `DQNProcessor` | común |

### E12 · Series temporales
**Objetivo:** Predecir los siguientes valores de una serie; es la base de trading. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E12.1 | ARIMA(1,1,0). | `Arima110Processor` | común |
| E12.2 | Predicción al estilo Prophet. | `ProphetStyleProcessor` | común |
| E12.3 | Red convolucional temporal (TCN). | `TemporalConvolutionalNetworkProcessor` | común |
| E12.4 | Convolución 1D. | `Conv1DProcessor` | común |

### E13 · Redes recurrentes
**Objetivo:** Aprender de secuencias: precios, audio, sensores. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E13.1 | RNN de Elman. | `ElmanRNNProcessor`, `ElmanRNNTrainer` | común |
| E13.2 | LSTM. | `LSTMProcessor`, `LSTMTrainer` | común |
| E13.3 | GRU. | `GRUProcessor`, `GRUTrainer` | común |
| E13.4 | RNN bidireccional. | `BidirectionalRNNProcessor`, `BidirectionalRNNTrainer` | común |
| E13.5 | LSTM bidireccional. | `BidirectionalLSTMProcessor`, `BidirectionalLSTMTrainer` | común |
| E13.6 | Clockwork RNN. | `ClockworkRNNProcessor`, `ClockworkRNNTrainer` | común |
| E13.7 | Computación de reservorio (ESN). | `ReservoirComputingProcessor` | común |
| E13.8 | Extreme Learning Machine y red RBF. | `ExtremeLearningMachineProcessor`, `RBFNetworkProcessor` | común |

### E14 · Modelos de espacio de estados
**Objetivo:** Secuencias largas con un coste bajo. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E14.1 | Modelo de espacio de estados con entrenamiento. | `StateSpaceSequenceProcessor`, `StateSpaceSequenceTrainer` | común |
| E14.2 | S4. | `S4Processor` | común |
| E14.3 | S5. | `S5Processor` | común |
| E14.4 | Mamba para secuencias, con entrenamiento. | `MambaSequenceProcessor`, `MambaSequenceTrainer` | común |
| E14.5 | Mamba y Mamba 2. | `MambaProcessor`, `Mamba2Processor` | común |
| E14.6 | Espacio de estados con puertas (GSS). | `GatedStateSpaceProcessor` | común |
| E14.7 | Hyena. | `HyenaProcessor` | común |
| E14.8 | RetNet y RWKV. | `RetNetProcessor`, `RWKVProcessor` | común |
| E14.9 | Híbrido Transformer + SSM. | `TransformerSSMHybridProcessor` | común |

### E15 · Redes con memoria y redes de energía
**Objetivo:** Redes que guardan y recuperan información, y máquinas de Boltzmann. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E15.1 | Hopfield. | `HopfieldProcessor` | común |
| E15.2 | Máquina de Boltzmann y RBM. | `BoltzmannMachineProcessor`, `RestrictedBoltzmannMachineProcessor` | común |
| E15.3 | Red de creencia profunda y Boltzmann profunda. | `DeepBeliefNetworkProcessor`, `DeepBoltzmannMachineProcessor` | común |
| E15.4 | Red de memoria y red de memoria de extremo a extremo. | `MemoryNetworkProcessor`, `EndToEndMemoryNetworkProcessor` | común |
| E15.5 | Máquina de Turing neuronal. | `NeuralTuringMachineProcessor`, `NeuralTuringMachineTrainer` | común |
| E15.6 | Computador diferenciable (DNC). | `DifferentiableComputerProcessor`, `DifferentiableComputerTrainer` | común |

### E16 · Texto y modelos de lenguaje
**Objetivo:** Del recuento de palabras a un GPT pequeño escrito en Java. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E16.1 | Vocabulario y bolsa de palabras. | `TokenVocabulary`, `BagOfWordsProcessor` | común |
| E16.2 | Word2Vec. | `Word2VecProcessor` | común |
| E16.3 | MiniGPT. | `MiniGPTProcessor` | común |
| E16.4 | GPT-2 (arquitectura). | `GPT2Processor` | común |
| E16.5 | BERT. | `BERTProcessor` | común |
| E16.6 | T5. | `T5Processor` | común |
| E16.7 | Gestor de LLM y MiniLLM: peticiones y respuestas. | `LLMConfig`, `LLMManager`, `LLMModelLoader`, `MiniLLMLoader`, `LLMRequest`, `LLMRequestSimple`, `LLMResponse` | común |
| E16.8 | `LlamaCppLoader` con sus DLL nativas. 👤 Antes: dónde se ejecuta el modelo, porque acordamos que el PC no ejecuta LLM. | `LlamaCppLoader` | común |

### E17 · Atención y Transformers
**Objetivo:** La familia Transformer completa, pieza a pieza. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E17.1 | Autoatención. | `SelfAttentionProcessor` | común |
| E17.2 | Red de atención. | `AttentionNetworkProcessor` | común |
| E17.3 | Bloque Transformer. | `TransformerProcessor` | común |
| E17.4 | Transformer codificador. | `EncoderTransformerProcessor` | común |
| E17.5 | Transformer decodificador. | `DecoderTransformerProcessor` | común |
| E17.6 | Transformer codificador-decodificador. | `EncoderDecoderTransformerProcessor` | común |
| E17.7 | Longformer. | `LongformerProcessor` | común |
| E17.8 | Reformer. | `ReformerProcessor` | común |
| E17.9 | Performer. | `PerformerProcessor` | común |
| E17.10 | Perceiver. | `PerceiverProcessor` | común |
| E17.11 | Perceiver IO. | `PerceiverIOProcessor` | común |
| E17.12 | Mixture of Experts, fija y entrenable. Recibe los expertos como fórmula RPN (DA-012). | `MixtureOfExpertsProcessor`, `TrainableMixtureOfExpertsProcessor`, `TrainableMixtureOfExpertsTrainer` | común |
| E17.13 | Transformer MoE. Recibe los expertos como fórmula RPN (DA-012). | `MoETransformerProcessor` | común |

### E18 · Imagen: redes convolucionales
**Objetivo:** Clasificar imágenes con las arquitecturas conocidas. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E18.1 | Red convolucional base. | `ConvolutionalNeuralNetworkProcessor` | común |
| E18.2 | LeNet. | `LeNetProcessor` | común |
| E18.3 | AlexNet. | `AlexNetProcessor` | común |
| E18.4 | VGG. | `VGGProcessor` | común |
| E18.5 | Inception. | `InceptionProcessor` | común |
| E18.6 | ResNet. | `ResNetProcessor` | común |
| E18.7 | DenseNet. | `DenseNetProcessor` | común |
| E18.8 | Xception. | `XceptionProcessor` | común |
| E18.9 | MobileNet. | `MobileNetProcessor` | común |
| E18.10 | ShuffleNet. | `ShuffleNetProcessor` | común |
| E18.11 | EfficientNet. | `EfficientNetProcessor` | común |
| E18.12 | ConvNeXt. | `ConvNeXtProcessor` | común |

### E19 · Imagen: segmentar, detectar y Vision Transformers
**Objetivo:** Localizar objetos, separar zonas de una imagen y clasificar por atención. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E19.1 | U-Net. | `UNetProcessor` | común |
| E19.2 | Red totalmente convolucional (FCN). | `FullyConvolutionalNetworkProcessor` | común |
| E19.3 | R-CNN. | `RCNNProcessor` | común |
| E19.4 | Fast R-CNN. | `FastRCNNProcessor` | común |
| E19.5 | Faster R-CNN. | `FasterRCNNProcessor` | común |
| E19.6 | Mask R-CNN. | `MaskRCNNProcessor` | común |
| E19.7 | Vision Transformer (ViT). | `VisionTransformerProcessor` | común |
| E19.8 | Swin. | `SwinTransformerProcessor` | común |
| E19.9 | DeiT. | `DeiTProcessor` | común |

### E20 · Autoencoders
**Objetivo:** Comprimir datos, quitar ruido y generar variantes. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E20.1 | Autoencoder disperso. | `SparseAutoencoderProcessor` | común |
| E20.2 | Autoencoder que quita ruido. | `DenoisingAutoencoderProcessor` | común |
| E20.3 | Autoencoder contractivo. | `ContractiveAutoencoderProcessor` | común |
| E20.4 | Autoencoder convolucional. | `ConvolutionalAutoencoderProcessor` | común |
| E20.5 | Autoencoder variacional (VAE). | `VariationalAutoencoderProcessor` | común |
| E20.6 | Beta-VAE. | `BetaVariationalAutoencoderProcessor` | común |
| E20.7 | VQ-VAE. | `VectorQuantizedVAEProcessor` | común |
| E20.8 | Autoencoder enmascarado (MAE). | `MaskedAutoencoderProcessor` | común |

### E21 · GAN
**Objetivo:** Dos redes que compiten para generar datos nuevos. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E21.1 | Generador y discriminador base, con entrenamiento. | `GANGenerator`, `GANDiscriminator`, `LinearGANGenerator`, `LinearGANDiscriminator`, `VectorGANTrainer` | común |
| E21.2 | GAN condicional. | `ConditionalGANTrainer` | común |
| E21.3 | DCGAN. | `DeepConvolutionalGANProcessor` | común |
| E21.4 | WGAN. | `WassersteinGANProcessor` | común |
| E21.5 | Pix2Pix. | `Pix2PixProcessor` | común |
| E21.6 | CycleGAN. | `CycleGANProcessor` | común |
| E21.7 | GAN progresiva. | `ProgressiveGANProcessor` | común |
| E21.8 | StyleGAN. | `StyleGANProcessor` | común |
| E21.9 | BigGAN. | `BigGANProcessor` | común |

### E22 · Difusión y otros modelos generativos
**Objetivo:** Generar muestras quitando ruido paso a paso o valor a valor. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E22.1 | Eliminación de ruido por difusión, con entrenamiento. | `DiffusionDenoisingProcessor`, `DiffusionDenoiserModel`, `DiffusionDenoiserTrainer` | común |
| E22.2 | DDPM. | `DDPMProcessor` | común |
| E22.3 | DDIM. | `DDIMProcessor` | común |
| E22.4 | Modelos por puntuación (score) y SDE. | `ScoreBasedModelProcessor`, `ScoreBasedSDEProcessor` | común |
| E22.5 | Difusión latente. | `LatentDiffusionProcessor` | común |
| E22.6 | Difusión condicional. | `ConditionalDiffusionProcessor` | común |
| E22.7 | Transformer de difusión. | `DiffusionTransformerProcessor` | común |
| E22.8 | Modelo de consistencia. | `ConsistencyModelProcessor` | común |
| E22.9 | Rectified Flow. | `RectifiedFlowProcessor` | común |
| E22.10 | Puente de Schrödinger. | `SchrodingerBridgeProcessor` | común |
| E22.11 | Normalizing Flow y NADE. | `NormalizingFlowProcessor`, `NADEProcessor` | común |
| E22.12 | PixelCNN. | `PixelCNNProcessor`, `PixelCNNTrainer` | común |
| E22.13 | PixelRNN. | `PixelRNNProcessor`, `PixelRNNTrainer` | común |

### E23 · Grafos: capas y operaciones
**Objetivo:** Datos con relaciones: redes sociales, moléculas, mercados conectados. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E23.1 | Datos de grafo. | `GraphDataSet` | común |
| E23.2 | Paso de mensajes y GNN básica. | `MessagePassingProcessor`, `GraphNeuralNetworkProcessor` | común |
| E23.3 | Capa de convolución y capa GraphSAGE. | `GraphConvolutionProcessor`, `GraphSAGEProcessor` | común |
| E23.4 | Capa de atención y capa de isomorfismo (GIN). | `GraphAttentionProcessor`, `GraphIsomorphismProcessor` | común |
| E23.5 | Agregación de un grafo completo. | `GraphMeanPoolingProcessor`, `GraphPoolingProcessor` | común |
| E23.6 | Puntuar y filtrar conexiones. | `GraphEdgeScoreProcessor`, `GraphEdgeThresholdProcessor` | común |

### E24 · Grafos: redes completas
**Objetivo:** Entrenar redes de grafos y predecir con ellas. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E24.1 | GCN. | `GraphConvolutionalNetworkProcessor`, `GraphConvolutionalNetworkTrainer` | común |
| E24.2 | Red GraphSAGE. | `GraphSAGENetworkProcessor`, `GraphSAGENetworkTrainer` | común |
| E24.3 | Red de atención (GAT). | `GraphAttentionNetworkProcessor`, `GraphAttentionNetworkTrainer` | común |
| E24.4 | Red de isomorfismo (GIN). | `GraphIsomorphismNetworkProcessor`, `GraphIsomorphismNetworkTrainer` | común |
| E24.5 | Autoencoder de grafos. | `GraphFeatureAutoencoderProcessor`, `GraphFeatureAutoencoderTrainer` | común |
| E24.6 | Autoencoder variacional de grafos. | `GraphVariationalAutoencoderProcessor`, `GraphVariationalAutoencoderTrainer` | común |
| E24.7 | Transformer de grafos. | `GraphTransformerProcessor`, `GraphTransformerTrainer` | común |
| E24.8 | Modelo fundacional de grafos. | `GraphFoundationProcessor`, `GraphFoundationTrainer` | común |
| E24.9 | GNN con puertas (GGNN). | `GatedGraphNeuralNetworkProcessor` | común |
| E24.10 | Grafos con tipos: RGCN y heterogénea. | `RelationalGraphConvolutionProcessor`, `HeterogeneousGraphNeuralNetworkProcessor` | común |
| E24.11 | Grafos en el tiempo. | `TemporalGraphNeuralNetworkProcessor` | común |
| E24.12 | EDO neuronal de grafos. | `GraphNeuralODEProcessor`, `GraphNeuralODETrainer` | común |
| E24.13 | GNN multimodal. | `MultimodalGraphNeuralNetworkProcessor` | común |

### E25 · Geometría y nubes de puntos
**Objetivo:** Trabajar con puntos 3D y mallas. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E25.1 | PointNet. | `PointNetProcessor` | común |
| E25.2 | PointNet++. | `PointNetPlusPlusProcessor` | común |
| E25.3 | Aprendizaje geométrico y red equivariante. | `GeometricDeepLearningProcessor`, `EquivariantNeuralNetworkProcessor` | común |
| E25.4 | EGNN. | `EGNNProcessor` | común |
| E25.5 | Transformer SE(3). | `SE3TransformerProcessor` | común |
| E25.6 | Tensor Field Network. | `TensorFieldNetworkProcessor` | común |
| E25.7 | Redes sobre mallas. | `MeshDataSet`, `MeshNeuralNetworkProcessor` | común |

### E26 · Ciencia y física
**Objetivo:** Redes que aprenden ecuaciones y sistemas dinámicos. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E26.1 | EDO neuronal. | `NeuralODEProcessor`, `NeuralODETrainer` | común |
| E26.2 | CDE neuronal. | `NeuralCDEProcessor` | común |
| E26.3 | Red hamiltoniana. | `HamiltonianNeuralNetworkProcessor` | común |
| E26.4 | Red lagrangiana. | `LagrangianNeuralNetworkProcessor` | común |
| E26.5 | Red simpléctica. | `SymplecticNeuralNetworkProcessor` | común |
| E26.6 | DeepONet. | `DeepONetProcessor` | común |
| E26.7 | Operador neuronal de Fourier (FNO). | `FourierNeuralOperatorProcessor` | común |
| E26.8 | Redes informadas por la física (PINN). Recibe la ecuación como fórmula RPN (DA-012). | `PhysicsResidualProcessor` | común |
| E26.9 | Operador por puntos y operador informado por la física. Recibe la ecuación como fórmula RPN (DA-012). | `PointwiseFunctionOperatorProcessor`, `PhysicsInformedOperatorProcessor` | común |

### E27 · Redes neuromórficas
**Objetivo:** Neuronas que se comunican por impulsos, como en el cerebro. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E27.1 | Neurona LIF. | `LIFNeuronProcessor` | común |
| E27.2 | Red de impulsos (SNN). | `SpikingNeuralNetworkProcessor` | común |
| E27.3 | Red de Izhikevich. | `IzhikevichNetworkProcessor` | común |
| E27.4 | Aprendizaje STDP. | `STDPProcessor` | común |
| E27.5 | Gradiente sustituto. | `SurrogateGradientProcessor` | común |
| E27.6 | Máquina de estado líquido. | `LiquidStateMachineProcessor` | común |

### E28 · Comparar, componer y aprender a aprender
**Objetivo:** Medir parecidos con pocos ejemplos y construir redes a partir de otras. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E28.1 | Red siamesa. | `SiameseNetworkProcessor` | común |
| E28.2 | Red de tripletas. | `TripletNetworkProcessor` | común |
| E28.3 | Red de relaciones. | `RelationNetworkProcessor` | común |
| E28.4 | Red de cápsulas. | `CapsuleNetworkProcessor` | común |
| E28.5 | Red modular. | `NeuralModuleNetworkProcessor` | común |
| E28.6 | Hiperred. | `HypernetworkProcessor` | común |
| E28.7 | Metaaprendizaje. | `MetaLearningNetworkProcessor` | común |
| E28.8 | Arquitectura generada (NAS). | `NASGeneratedNetworkProcessor` | común |
| E28.9 | Red de funciones KAN. | `KANFunctionLayerProcessor`, `KANFunctionLayerTrainer` | común |

### E29 · Multimodal
**Objetivo:** Combinar texto, imagen, audio y vídeo. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E29.1 | Fusión multimodal. | `MultimodalProcessor` | común |
| E29.2 | Transformer multimodal. | `MultimodalTransformerProcessor` | común |
| E29.3 | Visión y lenguaje. | `VisionLanguageProcessor` | común |
| E29.4 | Transformer de visión y lenguaje. | `VisionLanguageTransformerProcessor` | común |
| E29.5 | Contraste visión-lenguaje. | `ContrastiveVisionLanguageProcessor` | común |
| E29.6 | Estilo CLIP. | `ClipStyleProcessor` | común |
| E29.7 | Codificador-decodificador de imagen a texto. | `ImageTextEncoderDecoderProcessor` | común |
| E29.8 | Audio y lenguaje. | `AudioLanguageProcessor` | común |
| E29.9 | Voz y lenguaje. | `SpeechLanguageProcessor` | común |
| E29.10 | Vídeo y lenguaje. | `VideoLanguageProcessor` | común |
| E29.11 | Frontera de LLM multimodal. | `MultimodalLLMBoundaryProcessor` | común |
| E29.12 | MoE multimodal. | `MultimodalMixtureOfExpertsProcessor` | común |

### E30 · Modelos fundacionales y modelos del mundo
**Objetivo:** Modelos grandes, modelos que imaginan el siguiente estado y acciones. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E30.1 | Modelo fundacional. | `FoundationModelProcessor` | común |
| E30.2 | Generación con recuperación (RAG) de MerLabCore. | `RetrievalAugmentedProcessor` | común |
| E30.3 | Gran modelo multimodal. | `LargeMultimodalModelProcessor` | común |
| E30.4 | Visión, lenguaje y acción. | `VisionLanguageActionProcessor` | común |
| E30.5 | Arquitectura neuronal con cuerpo. | `EmbodiedNeuralArchitectureProcessor` | común |
| E30.6 | Modelo del mundo. | `WorldModelProcessor` | común |
| E30.7 | Modelo neuronal del mundo. | `NeuralWorldModelProcessor` | común |
| E30.8 | Modelo multimodal del mundo. | `MultimodalWorldModelProcessor` | común |

### E31 · Frontera
**Objetivo:** Las arquitecturas más nuevas de tu librería. **Depende de:** E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E31.1 | Autómatas celulares neuronales. | `NeuralCellularAutomataProcessor` | común |
| E31.2 | Representación implícita. | `ImplicitNeuralRepresentationProcessor` | común |
| E31.3 | NeRF. | `NeuralRadianceFieldProcessor` | común |
| E31.4 | Representación gaussiana. | `GaussianNeuralRepresentationProcessor` | común |
| E31.5 | Campo neuronal. | `NeuralFieldProcessor` | común |
| E31.6 | Red líquida. | `LiquidNeuralNetworkProcessor` | común |
| E31.7 | Red líquida de constante de tiempo (LTC). | `LiquidTimeConstantNetworkProcessor` | común |
| E31.8 | EDO neuronal líquida. | `LiquidNeuralODEProcessor` | común |
| E31.9 | Razonamiento algorítmico. | `NeuralAlgorithmicReasoningProcessor` | común |
| E31.10 | Red neurosimbólica. | `NeuroSymbolicNetworkProcessor` | común |
| E31.11 | Razonamiento neuronal simbólico. | `NeuralSymbolicReasoningProcessor` | común |
| E31.12 | Programa diferenciable. | `DifferentiableProgramProcessor` | común |
| E31.13 | Modelo de equilibrio profundo. Recibe la función de equilibrio como fórmula RPN (DA-012). | `DeepEquilibriumProcessor` | común |

### E32 · Demos completas y cierre
**Objetivo:** Todas las demos comprobadas desde el servidor y la prueba final de que no falta nada. **Depende de:** todos los anteriores del grupo.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| E32.1 | Demos que no pertenecen a un solo algoritmo y las que tu catálogo no lista. | — | común |
| E32.2 | Todas las demos del catálogo, ejecutadas una tras otra como jobs: informe con las que terminan, las que necesitan un archivo, una base de datos o una red, y lo que hace falta para cada una. | — | informe |
| E32.3 | Dar a las demos anteriores lo que les falte, hasta que todas terminen. 👤 Si alguna necesita un dato tuyo. | — | común |
| E32.4 | Ejecución a la vez: qué algoritmos aguantan varias peticiones simultáneas y cuáles van en fila. | — | IT con varios hilos |
| E32.5 | Ejemplos `main()` por familia, para *Run As* / *Run File*, sin argumentos. | — | se ejecutan |
| E32.6 | Cobertura final: 436 clases públicas, 41 operaciones y 296 demos, todas en verde. | — | test de cobertura verde |

**DoD del grupo E:** toda MerLabCore utilizable por REST, sin nada fuera: cada clase pública, operación y demo de la lista de cobertura, en verde.

---

## Grupo F · Archivos y datos

### F1 · Archivos
**Objetivo:** subir y descargar cualquier archivo (S3). **Depende de:** C4. **Diseño:** R2 §6

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| F1.1 | `StoredFiles` (entidad) + `StoredFileDaoBean`. | `storage` | IT |
| F1.2 | `FileStorageServiceBean`: disco (`stackflow.storage.dir`), SHA-256, límites de tamaño, sin rutas peligrosas. | `storage` | unit tests |
| F1.3 | `FileResource`: `POST /files` (multipart), `GET /files`, `/files/{id}`, `/files/{id}/content`, `DELETE`. | `adapter-jakarta` | IT con un WAV y un PNG |

### F2 · Señales y datasets
**Objetivo:** `signals`, `signal_data`, `signal_groups`, `datasets`. **Depende de:** F1. **Diseño:** RU Anexo A.2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| F2.1 | Entidades y DAOs de señales y datos de señal. | `storage` | IT |
| F2.2 | Entidades y DAOs de grupos y datasets. | `storage` | IT |
| F2.3 | `DataManagerServiceBean.load/save` (refs `signal:`, `dataset:`, `file:`) con lectura por chunks (keyset) y `ResourceManagerBean` (límite de memoria). | `storage`, `runtime` | unit + IT |
| F2.4 | `SignalResource`, `SignalGroupResource`, `DatasetResource` (CRUD + datos paginados). | `adapter-jakarta` | IT |

### F3 · Importadores
**Objetivo:** WAV, CSV, OHLCV, JSON, HDF5 e imagen → señal/dataset. **Depende de:** F2. **Diseño:** R2 §6

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| F3.1 | `FileImporter` + `WavImporter` (`javax.sound.sampled`; mono/estéreo, `sampleRate` en meta). | `storage` | unit test con un WAV de prueba |
| F3.2 | `CsvImporter` y `JsonImporter` (con los loaders de MerLabCore vía `MerLabCorePort` si aplica). | `storage`, `adapter-merlabcore` | unit tests |
| F3.3 | `OhlcvImporter` (timestamp, open, high, low, close, volume → dataset + una señal por columna). | `storage` | unit test |
| F3.4 | **Spike:** HDF5 (`HDF5DataLoader` de MerLabCore) e imágenes (qué operaciones de imagen ofrece MerLabCore). | Umsetzungsplan | decisión |
| F3.5 | `ImageImporter` y HDF5 según el spike. | `storage` | unit tests |
| F3.6 | `POST /signals/import`, `POST /datasets/import` (job `DATA_IMPORT` si es grande) y `GET /datasets/{id}/export`. | `adapter-jakarta`, `jobs` | IT |

### F4 · BD externas (DBAdapter v1)
**Objetivo:** `db_connections` e importación. **Depende de:** F3, C5.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| F4.1 | `SecretCipher` (Java puro, AES-GCM, clave de la config). | `security` | unit test |
| F4.2 | `DbConnections`: entidad, DAO, `DbConnectionServiceBean`, `DbConnectionResource` (sin devolver la contraseña). | varios | IT |
| F4.3 | `POST /db-connections/{id}/test` (MariaDB, PostgreSQL). | `storage` | IT |
| F4.4 | Importación por consulta (`SELECT` solamente, por chunks) como job `DATA_IMPORT`. | `storage`, `jobs` | IT |

**DoD del grupo F:** cualquier dato entra al sistema y se puede cargar al stack.

---

## Grupo GSM · Flujo de trabajo: proyecto, workspace, escenario y use case

Sustituye a G1, G2 y G4 (DA-015). Base: los documentos `FlowScope_M00_Design_Discussion_*` de FlowScope y el prototipo M00 V004.

### GSM1 · Formatos y base
**Objetivo:** dejar claro qué se guarda de cada cosa antes de programar los endpoints. **Depende de:** F2, A6. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM1.1 | 👤 Nota de diseño con los campos exactos y un ejemplo JSON de pipeline, workspace, escenario (datos, configuración, proyecto opcional), ejecución y use case. Aclara también qué pasa al borrar un proyecto o unos datos que un escenario usa. El usuario la confirma. | `design/DISENO_GSM.md` | confirmación del usuario |
| GSM1.2 | Corregir el contrato del pipeline: va dentro del proyecto, puede estar vacío y no exige empezar por `LOAD` (los datos los pone el escenario). `LOAD` y `SAVE` siguen siendo pasos posibles. Rutas `/projects/{id}/pipeline`. | `contract.pipeline`, `ApiPaths` | round-trip |
| GSM1.3 | Corregir el contrato del escenario (proyecto opcional, datos por referencia, configuración, versión del pipeline; la copia del stack prevista en A6 queda como entrada opcional) y añadir `WorkspaceDTO` y el use case de MerLabCore, con otro nombre de clase que el `UseCaseDTO` de Pegasus. | `contract.scenario`, `contract.workspace`, `contract.usecase` | round-trip |
| GSM1.4 | Crear `stackflow-pipeline` (motor) y `stackflow-scenario` (escenarios, workspaces, use cases), con sus reglas ArchUnit. | 2 POMs, `stackflow-architecture-tests` | build verde |
| GSM1.5 | Migración: un pipeline por proyecto, versiones, escenarios con proyecto opcional, `workspaces` y `use_cases`. | `V015__workflow.sql` | migración sobre base vacía y con datos de v1 (las entidades se validan en su paso: GSM2.2, GSM4.1, GSM5.1 y GSM8.1) |

### GSM2 · Pipeline dentro del proyecto
**Objetivo:** cada proyecto tiene un solo pipeline, con versiones. **Depende de:** GSM1, E3. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM2.1 | `PipelineDefinition`, `PipelineStep`, `StepKind` (domain) + `PipelineValidator` (Java puro: operaciones y algoritmos existentes). | `domain`, `pipeline` | unit tests |
| GSM2.2 | Entidades y DAOs `Pipelines` (con la versión en uso), `PipelineVersions` y `PipelineSteps`. | `storage` | IT |
| GSM2.3 | `PipelineServiceBean`: leer, guardar como versión nueva, listar versiones, volver a una anterior. Lo cambia el dueño o un ADMIN; un miembro lo ve. Borrar un proyecto: según `DISENO_GSM` §9 (`ProjectServiceBean`). | `pipeline` | JUnit + Mockito |
| GSM2.4 | Endpoints `/projects/{id}/pipeline`, `…/versions`, `…/current-version`. | `adapter-jakarta` | IT |

### GSM3 · Ejecución del pipeline
**Objetivo:** motor único para ejecutar desde el workspace o desde un escenario (núcleo S1). **Depende de:** GSM2, D4. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM3.1 | `PipelineRunner` (Java puro): ejecuta los pasos sobre una `StackSession` con `MerLabCorePort`, emitiendo eventos a un `StepListener`. | `pipeline` | unit tests con port falso |
| GSM3.2 | `PipelineExecutorBean` (datos de entrada, `LOAD` y `SAVE` con `DataManagerService`) + handler de `ML_PIPELINE`. | `pipeline`, `jobs` | JUnit + Mockito |
| GSM3.3 | `POST /projects/{id}/pipeline/runs` → 202 + eventos por WebSocket. | `adapter-jakarta` | IT con MerLabCore real |

### GSM4 · Workspaces
**Objetivo:** guardar qué objeto está abierto y cómo se ve la pantalla, sin datos de ejecución. **Depende de:** GSM1. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM4.1 | Entidad y DAO `Workspaces`: usuario, tipo y referencia del objeto, estado de la pantalla en JSON. | `storage` | IT |
| GSM4.2 | `WorkspaceServiceBean` (CRUD; varios workspaces pueden abrir el mismo objeto; tipos `AGENT` y `MCP_SERVER` reservados para el futuro). | `scenario` | JUnit + Mockito |
| GSM4.3 | Endpoints `/workspaces`. | `adapter-jakarta` | IT |

### GSM5 · Escenarios
**Objetivo:** preparar una situación reproducible, también antes de tener el programa. **Depende de:** GSM2, F2. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM5.1 | Entidades y DAOs `Scenarios`, `ScenarioEntities`, `ScenarioRuns`. | `storage` | IT |
| GSM5.2 | `ScenarioManagerBean`: CRUD, asignar el proyecto después, versión fija del pipeline, estado «en preparación» o «listo» calculado. Borrar proyecto, datos o usuario: según `DISENO_GSM` §9 (`ProjectServiceBean`, `UserServiceBean`). | `scenario` | JUnit + Mockito |
| GSM5.3 | Permisos: un miembro ve, crea escenarios propios en el proyecto y puede usar, sin cambiarlos, los datos de los escenarios del proyecto. El resto de datos sigue siendo privado. El préstamo dura mientras el dueño mantiene el dato en el proyecto (`DISENO_GSM` §8). | `application`, `scenario` | `@QuarkusTest` con dueño, miembro y ajeno |
| GSM5.4 | Endpoints `/scenarios` y `/scenarios/{id}/entities`. | `adapter-jakarta` | IT |

### GSM6 · Ejecutar escenarios
**Objetivo:** uno o muchos, con historial. **Depende de:** GSM3, GSM5. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM6.1 | `ScenarioJobHandler` (`ML_SCENARIO`): versión fija o la última; cada ejecución guarda la versión usada, la configuración y una huella de los datos. El permiso se comprueba al ejecutar, con los roles del usuario leídos de la base, nunca del `payload`: `/jobs` y `/schedules` aceptan cualquiera. Cuando el job termina por un reinicio, una cancelación o su tiempo, sus ejecuciones en `RUNNING` reciben ese estado final (`JobFinishedEvent`). (`SerialCheckHandler`, de las pruebas, usa hoy ese tipo: cambiarlo.) | `scenario`, `jobs` | JUnit + Mockito |
| GSM6.2 | Ejecutar muchos escenarios con una petición: los que no están listos se omiten y se dice cuáles; un fallo no detiene los demás. | `scenario` | IT |
| GSM6.3 | `POST /scenarios/{id}/runs`, `POST /scenarios/runs` y el historial de ejecuciones. | `adapter-jakarta` | IT |

### GSM7 · Comparar, regresión y horarios
**Objetivo:** saber si un cambio mejora o estropea los resultados. **Depende de:** GSM6, D6. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM7.1 | `ScenarioComparator` (Java puro, tolerancia): diferencias de resultados y aviso si cambió el programa, la configuración o los datos. | `scenario` | unit tests |
| GSM7.2 | Resultado de referencia (golden) + job `SCENARIO_REGRESSION`. | `scenario`, `jobs` | IT |
| GSM7.3 | Horario que lanza uno o varios escenarios, con los `/schedules` de D6. | `scenario`, `jobs` | IT |
| GSM7.4 | Endpoints `…/runs/{a}/compare/{b}`, `…/golden` y `/scenarios/golden/runs`. | `adapter-jakarta` | IT |

### GSM8 · Use cases: guardar y componer
**Objetivo:** catálogo de aplicaciones que unen proyectos, escenarios y operaciones propias. Sin ejecución. Separado de `/rag/usecases` (Pegasus). **Depende de:** GSM5. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM8.1 | Entidades y DAOs de use cases y sus referencias. | `storage` | IT |
| GSM8.2 | `UseCaseServiceBean`: CRUD, referencias a proyectos y escenarios visibles para el usuario, operaciones propias guardadas como JSON, sin orden obligatorio. | `scenario` | JUnit + Mockito |
| GSM8.3 | Endpoints `/usecases`. | `adapter-jakarta` | IT |

### GSM9 · Volver al diseño: escenarios y use cases
**Objetivo:** con el motor ya funcionando, revisar si falta algo y decidir cómo se ejecuta un use case. Solo diseño, sin código. **Depende de:** GSM7, GSM8. **Diseño:** DA-015

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM9.1 | 👤 Revisar los escenarios y los use cases con ejemplos reales (audio y trading) y con la última versión de FlowScope: qué falta o sobra en lo guardado y en los endpoints. | `design/DISENO_GSM.md` | confirmación del usuario |
| GSM9.2 | 👤 Decidir la ejecución de un use case: **orden** de las partes (una tras otra, a la vez o según un grafo), si el resultado de una entra en la siguiente, qué pueden hacer las operaciones propias y qué pasa si una falla. | `design/DECISIONES.md` | confirmación del usuario |
| GSM9.3 | Escribir los milestones y endpoints que salgan (por ejemplo `POST /usecases/{id}/runs`) en el roadmap. | ROADMAP, TRACKING | aprobación del usuario |

### GSM10 · Use cases: guardar los pasos
**Objetivo:** un use case dice qué se ejecuta, en qué orden, y si está listo. **Depende de:** GSM9. **Diseño:** DA-016, `DISENO_GSM.md` §7

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM10.1 | Migración: pasos, `config` y `output` del use case; entidad y DAO. Los use cases guardados no cambian. | `V016__use_case_steps.sql`, `storage` | IT |
| GSM10.2 | `UseCaseServiceBean`: comprueba los pasos (nombres, `input` solo de pasos anteriores, nada en `SCENARIO`, dos en `COMPARE`) y calcula `status` y `missing`. | `scenario` | JUnit + Mockito |
| GSM10.3 | DTOs y ejemplos de `/usecases` con `steps`. | `api-contract`, `adapter-jakarta` | IT |

### GSM11 · Use cases: ejecutar
**Objetivo:** ejecutar un use case y ver el resultado de cada paso. **Depende de:** GSM10. **Diseño:** DA-016, `DISENO_GSM.md` §7

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| GSM11.1 | Ejecuciones de use cases: tabla, entidad y DAO, con un resultado por paso. | `V017__use_case_runs.sql`, `storage` | IT |
| GSM11.2 | `UseCaseRunner` (Java puro): un paso tras otro, `input` al stack, `COMPARE`, y parar si uno falla. | `scenario` | unit tests |
| GSM11.3 | Job `ML_USE_CASE`: crear la ejecución, cancelar, límite de tiempo y reinicio del servidor. | `domain`, `scenario`, `jobs` | IT |
| GSM11.4 | `POST` y `GET /usecases/{id}/runs`, `GET …/runs/{runId}`, con los ejemplos de audio y trading probados. | `adapter-jakarta` | IT |

**DoD del grupo GSM:** un proyecto con su pipeline se guarda y se ejecuta; un escenario se prepara, se ejecuta, se compara y se repite; y los use cases se guardan y se ejecutan.

---

## Grupo G · Datos grandes y archivo

G1 (pipelines) y G2 (su ejecución) se hacen en **GSM2** y **GSM3**; G4 (escenarios), en **GSM5 a GSM7** (DA-015). Los números G1, G2 y G4 no se vuelven a usar.

### G3 · Batch (BatchProcessor + Worker v1)
**Objetivo:** datos grandes por chunks. **Depende de:** GSM3, F2.3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| G3.1 | `ChunkPlanner` (Java puro: tamaño, solapamiento para filtros). | `pipeline` | unit tests |
| G3.2 | `BatchProcessorServiceBean`: reparte chunks a `WorkerServiceBean` (`ManagedExecutor`), une resultados y aplica la política de fallo parcial; progreso por eventos. | `pipeline` | IT con 1 M de muestras |
| G3.3 | `OrchestratorServiceBean.runBatch` + `BatchConfigDTO` en `/projects/{id}/pipeline/runs`. | `jobs`, `adapter-jakarta` | IT |

### G5 · Archivo (Archiving v1)
**Objetivo:** versiones y rollback. **Depende de:** GSM7.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| G5.1 | `V0xx__archives.sql`, entidad `Archives`, DAO. | `storage` | IT |
| G5.2 | `ArchivingServiceBean` (versiones de escenarios y use cases, las últimas 50; DA-018). | `scenario` | JUnit + Mockito |
| G5.3 | `ArchiveResource` (list, get, rollback). | `adapter-jakarta` | IT |

**DoD del grupo G:** pipelines de MerLabCore también con datos grandes, y resultados archivados con versiones.

---

## Grupo U · Primeras aplicaciones: audio y trading

### U1 · Audio
**Objetivo:** el ejemplo de las notas: `voice.wav → normalize → lowpass → FFT → picos → guardar`. **Depende de:** GSM3, F3. **Diseño:** R2 §10.1

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| U1.1 | **Spike:** qué operaciones de audio ofrece MerLabCore hoy (normalize, filtros, FFT, ventanas, detección de picos…) y cuáles faltan. 👤 Lo que falte lo decide y añade el usuario en MerLabCore. | Umsetzungsplan | tabla |
| U1.2 | Pipeline de ejemplo versionado (`docs/v2/examples/audio-spectrum.json`) y WAV de prueba pequeño. | `docs/v2/examples/` | — |
| U1.3 | IT extremo a extremo: subir WAV → importar → ejecutar → descargar el espectro. | `AudioPipelineIT` | verde |
| U1.4 | Guía corta "audio con StackFlow" (curl/Postman). | `docs/v2/guides/AUDIO.md` | — |

### U2 · Trading
**Objetivo:** velas OHLCV → indicadores → algoritmo ML → señal de salida. **Depende de:** GSM3, F3, E4. **Diseño:** R2 §10.2

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| U2.1 | **Spike:** indicadores disponibles en MerLabCore (`ma`, `wma`, `deriv`, `stddev`…) y algoritmos ML útiles; lista de los que faltan (RSI, MACD…). 👤 El usuario decide cuáles añade a MerLabCore. | Umsetzungsplan | tabla |
| U2.2 | Pipeline de ejemplo (`docs/v2/examples/trading-ma-ml.json`) y CSV OHLCV de prueba (datos sintéticos o públicos). | `docs/v2/examples/` | — |
| U2.3 | IT extremo a extremo: importar OHLCV → ejecutar → señal de predicción. | `TradingPipelineIT` | verde |
| U2.4 | Escenario golden del pipeline de trading (regresión). | escenario | job SCENARIO_REGRESSION verde |
| U2.5 | Guía corta "trading con StackFlow". | `docs/v2/guides/TRADING.md` | — |

**DoD del grupo U:** dos aplicaciones reales funcionando de punta a punta.

---

## Grupo I · Streaming y alertas

### I1 · Streams
**Objetivo:** StreamProcessor + Buffer v1. **Depende de:** GSM3, A7.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| I1.1 | `V0xx__streams_alerts.sql`; entidades y DAOs `Streams`, `AlertRules`, `AlertEvents`. | `storage` | IT |
| I1.2 | `Buffer` (Java puro, acotado, política de descarte) y `WindowAssembler` (tumbling/sliding, por cantidad o tiempo). | `pipeline` | unit tests |
| I1.3 | `StreamProcessorServiceBean`: ejecuta el pipeline por ventana (`ManagedExecutor`); estados CREATED, RUNNING, STOPPED y FAILED (añadir su diagrama de estado al diseño). | `pipeline`, `design/` | IT |
| I1.4 | `StreamResource` (CRUD, start, stop). | `adapter-jakarta` | IT |

### I2 · Ingesta
**Objetivo:** EventListener v1. **Depende de:** I1.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| I2.1 | `POST /streams/{id}/events` (lotes; API key permitida). | `adapter-jakarta` | IT |
| I2.2 | `StreamSocketEndpoint` (`/ws/streams/{id}/ingest` y `/results`). | `adapter-jakarta` | IT |
| I2.3 | `SignalProcessorConsumer` (Quarkus Messaging, `@Incoming`, canal en memoria; nombre v1 `SignalProcessorMDB`). | `adapter-jakarta` | IT |

### I3 · Alertas
**Objetivo:** Alerting v1. **Depende de:** I2.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| I3.1 | `AlertRuleEvaluator` (Java puro: GT, LT, RATE). | `pipeline` | unit tests |
| I3.2 | `AlertServiceBean` + `AlertResource` + `AlertSocketEndpoint` (`/ws/alerts`, ack). | varios | IT |
| I3.3 | `OrchestratorServiceBean.triggerEvent`: una alerta, además de avisar, lanza algo: volver a calcular con otro modelo, revisar una decisión o dar la señal «comprar» / «vender» (solo la señal, nunca una orden). **Antes de programar:** decidir con la usuaria qué acciones puede tener una regla. | `jobs`, `pipeline` | IT |

### I4 · Fuentes externas (opcional)
**Objetivo:** datos de mercado en vivo. **Depende de:** I2.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| I4.1 | `StreamSourcePort` (ports). | `ports` | compila |
| I4.2 | **Spike:** fuente de trading en vivo (JForex SDK, proxy REST/WS u otra); decidir. | Umsetzungsplan | decisión |
| I4.3 | Adaptador elegido en un módulo con perfil propio. | nuevo módulo | IT |
| I4.4 | Kafka / RabbitMQ (perfiles `kafka` / `rabbit`), si se necesitan. | nuevos módulos | IT |

**DoD del grupo I:** trading en tiempo real con ventanas y alertas.

---

## Grupo H · Modelos: inferencia local y ModelForge remoto

### H1 · Modelos y archivos
**Objetivo:** `models`, `model_files`. **Depende de:** F1, A8.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| H1.1 | Entidades y DAOs `Models`, `ModelFiles` (archivos en `FileStorageServiceBean`). | `storage` | IT |
| H1.2 | `ModelServiceBean` + `ModelResource` (CRUD, archivos). | `application`, `adapter-jakarta` | IT |

### H2 · Inferencia local (MerLabCore)
**Objetivo:** predecir con algoritmos clásicos en el PC. **Depende de:** H1, E4.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| H2.1 | **Spike:** qué algoritmos de MerLabCore permiten guardar/cargar un modelo entrenado y predecir. | Umsetzungsplan | tabla |
| H2.2 | Entrenar y predecir en este servidor con la receta (DA-022) + caché LRU con límite de memoria. | `ports`, `adapter-merlabcore`, `application`, `pipeline` | unit tests |
| H2.3 | `POST /models/{id}/train` para `MERLABCORE` (job `ML_ALGORITHM`) y `POST /models/{id}/predict` (sync o job `ML_PREDICT`). | `adapter-jakarta` | IT |

### H3 · ModelForge remoto (Mac mini)
**Objetivo:** ver desde el REST los modelos del Mac mini (DA-023). **Depende de:** H1. **Diseño:** `design/MODELFORGE_API.md`

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| H3.1 | `ModelForgePort` (ports) + `UnavailableModelForge` (por defecto, 503 `ENGINE_NOT_INSTALLED`). | `ports`, `application` | unit test |
| H3.2 | 👤 **Spike:** contrato de la API de ModelForge con el usuario; se documenta en `design/MODELFORGE_API.md`. | `design/` | documento aprobado |
| H3.3 | Crear `stackflow-adapter-modelforge` (perfil `modelforge`): `ModelForgeRemoteAdapter` (cliente HTTP con timeouts, URL y clave de la config) lee el estado y la lista de modelos. | nuevo módulo | unit tests con servidor simulado |
| H3.4 | `GET /modelforge/status` + `GET /modelforge/models`. | `api-contract`, `adapter-jakarta` | tests y prueba con servidor simulado |
| H3.5 | 👤 Programa pequeño del Mac mini y prueba real contra él. | fuera del repositorio | lista real de modelos |

### H4 · Entrenar en ModelForge por API
**Objetivo:** entrenar en el Mac mini desde el REST, sin usar el PC. **Depende de:** H3 y un ModelForge que entrene solo (DA-023). **Diseño:** R2 §8

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| H4.1 | 👤 API de entrenamiento con el usuario; `ModelForgeTrainJobHandler` (envía la orden, consulta el estado y descarga el modelo al terminar) + `POST /models/{id}/train` también para `MODELFORGE` (para `MERLABCORE` existe desde H2.3). | `jobs`, `adapter-modelforge`, `adapter-jakarta` | IT con servidor simulado |
| H4.2 | 👤 Prueba real contra ModelForge en el Mac mini. | — | entrenamiento remoto OK |

**DoD del grupo H:** inferencia local y entrenamiento remoto, sin cargar el PC.

---

## Grupo J · PegasusRAG (opcional y separado)

Todo lo de CL §3.6, §3.9, §3.10, §4.2–4.6 y §5.1/§5.6 sigue válido con los nombres de R2 §11. **No se mezcla con MerLabCore** (R2 §9).

### J1 · API Pegasus sin Pegasus
**Objetivo:** los endpoints existen y responden 503 sin la librería. **Depende de:** D4, A9.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J1.1 | `PegasusRagPort` + dominio RAG (`RagQuery`, `RagResult`, `ConversationInfo`…). | `ports`, `domain` | compila |
| J1.2 | `UnavailablePegasusRag` + `PegasusRagServiceBean` + guarda de jobs `PEGASUS_*`. | `application`, `jobs` | JUnit + Mockito |
| J1.3 | `PegasusRagMapper` + todos los resources RAG (query, usecases, flows, conversations ×4, scenarios, run-logs ×4, indexing, export). | `adapter-jakarta` | compila |
| J1.4 | Handlers `PegasusQueryJobHandler`, `PegasusScenarioJobHandler`, `PegasusIndexingJobHandler`. | `jobs` | unit tests |
| J1.5 | IT sin Pegasus: todo `/rag/*` → 503 `ENGINE_NOT_INSTALLED`; `/health/ready` UP. | `NoPegasusIT` | verde |

### J2 · Perfil `pegasus` y arranque
**Objetivo:** Pegasus dentro de la app Quarkus, con los LLM en el Mac mini. **Depende de:** J1. **Diseño:** CL §3.6, §4.3, §5.4

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J2.1 | 👤 `mvn install` de PegasusRAG (sin cambios). | — | jar en `~/.m2` |
| J2.2 | Crear `stackflow-adapter-pegasus` (perfil `pegasus`): **completo, sin exclusiones** (DA-008); elegir el logging de Quarkus sin quitar `slf4j-simple`; revisar las versiones de LangChain4j y Jackson frente al BOM de Quarkus. | POMs | `-Ppegasus` arranca |
| J2.3 | `PegasusServerConfig` (URL de Ollama en el Mac mini, vector store, memoria, perfiles de casos de uso). | `adapter-pegasus` | unit test |
| J2.4 | `PegasusRuntimeProducer` (`RagApplicationBuilder`, adaptadores de la librería, `UseCaseRegistry`) + `RuntimeState` + sonda + `/admin/pegasus/reload`. | `adapter-pegasus` | READY/DEGRADED |
| J2.5 | `PegasusRagAdapter` (`@Alternative @Priority`): health, use cases y flows. | `adapter-pegasus` | `/rag/usecases` con datos |

### J3 · Consultas
**Objetivo:** `POST /rag/query`. **Depende de:** J2.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J3.1 | `PegasusResultMapper` y decisión O1 (alias de `orchestrationMode`). 👤 | `adapter-pegasus` | unit tests |
| J3.2 | `CurrentJobContext`, `StackflowObservabilityBridge`, `StackflowAuditSink`. | `adapter-pegasus` | unit tests |
| J3.3 | `FlowUseCaseExecutor` + `RagUseCaseDispatcher`. | `adapter-pegasus` | unit tests |
| J3.4 | 👤 Query extremo a extremo con el LLM del Mac mini (200, 422, 503, 504). | IT | verde |

### J4 · Casos de uso, memoria, logs e indexado
**Objetivo:** paridad funcional. **Depende de:** J3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J4.1 | **Spike:** inventario `useCaseId` → Runner (lectura del miniserver, sin tocarlo). | Umsetzungsplan | tabla |
| J4.2 | Executors por familia (document, exegesis, music, diagnostics, technical scenarios) + concurrencia. | `adapter-pegasus` | unit + IT |
| J4.3 | Conversaciones (MemoryPort; listado por Redis SCAN, 👤 confirmar prefijo) y run-logs completos. | `adapter-pegasus` | IT |
| J4.4 | **Spike** + implementación del indexado (`RAG_INDEXING`). | `adapter-pegasus` | IT |

### J5 · Exportar resultados al stack (puente S5)
**Objetivo:** resultado de Pegasus → dataset/archivo → `LOAD` en un pipeline. **Depende de:** J3, F2. **Diseño:** R2 §9

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J5.1 | `RagResultExporter` (Java puro: `RagResult` → JSON/CSV tabular). | `application` | unit tests |
| J5.2 | `POST /rag/runs/{jobId}/export` → `DataManagerServiceBean.export` → dataset. | `adapter-jakarta` | IT |
| J5.3 | IT: exportar → pipeline con `LOAD dataset:…`. | `RagExportPipelineIT` | verde |

### J6 · Paridad y regresión
**Objetivo:** base mínima del miniserver de Pegasus. **Depende de:** J4, J5.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J6.1 | IT por cada fila Pegasus de RU §5.6 (`-Ppegasus`). | `PegasusParityIT` | verde |
| J6.2 | `NoPegasusIT` con `-P!pegasus` (sin regresión). | `NoPegasusIT` | verde |

### J7 · Documentos para UseCase Factory
**Objetivo:** subir documentos y ver el análisis antes de publicar. **Depende de:** J6. **Diseño:** DA-024

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J7.1 | `UseCaseFactoryPort` y dominio; catálogo de plantillas y operaciones (`GET /rag/factory/catalog`). | `adapter-pegasus` | tests |
| J7.2 | `POST /rag/factory/drafts`: archivos de `/files` → borrador analizado con su índice. | `adapter-pegasus` | tests |
| J7.3 | 👤 Prueba real con el Mac mini. | `adapter-pegasus` | tests |

### J8 · Publicar y borrar casos de uso
**Objetivo:** un borrador aprobado pasa a ser un caso de uso, y se borra de forma segura. **Depende de:** J7. **Diseño:** DA-024

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J8.1 | 👤 MinIO alcanzable desde este servidor, y las contraseñas que falten. | `adapter-pegasus` | tests |
| J8.2 | Publicar un borrador y listar las publicaciones (Qdrant, Neo4j o los dos). | `adapter-pegasus` | tests |
| J8.3 | Vista previa del borrado, desactivar y limpiar. | `adapter-pegasus` | tests |

### J9 · Recetas (UserCompose)
**Objetivo:** casos de uso hechos de pasos. **Depende de:** J8. **Diseño:** DA-024

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J9.1 | Publicar con una receta, también copiada de Research Report. | `adapter-pegasus` | tests |
| J9.2 | Comprobar una receta antes de publicarla. | `adapter-pegasus` | tests |

### J10 · Scripts en los casos de uso
**Objetivo:** Groovy, JavaScript y Python en los workers aislados de Pegasus. **Depende de:** J9. **Diseño:** DA-024

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J10.1 | 👤 Docker y las imágenes de los tres workers. | `adapter-pegasus` | tests |
| J10.2 | Script de un informe: cambiar y volver al anterior. | `adapter-pegasus` | tests |
| J10.3 | Scripts como pasos de una receta. | `adapter-pegasus` | tests |

### J11 · Herramientas, imagen y audio
**Objetivo:** las MiniTools de Pegasus y sus resultados como archivos. **Depende de:** J8. **Diseño:** DA-024

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| J11.1 | `GET /rag/tools` y ejecutar una herramienta. | `adapter-pegasus` | tests |
| J11.2 | Los archivos que crea Pegasus (MIDI, PNG, WAV, informes) entran en `/files`. | `adapter-pegasus` | tests |
| J11.3 | 👤 Casos de uso con imagen y audio. | `adapter-pegasus` | tests |

**DoD del grupo J:** PegasusRAG opcional, separado y conectado al stack solo mediante datos.

---

## Grupo K · Observabilidad y operación

### K1 · Métricas y Monitor
**Objetivo:** Monitor v1. **Depende de:** D4, G3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| K1.1 | Métricas con Micrometer + Prometheus (`quarkus-micrometer-registry-prometheus`). | `host-quarkus` | `/stackflow/q/metrics` |
| K1.2 | `MonitorServiceBean`: jobs, batch, streams, sesiones de stack, JVM. | `runtime` | unit tests |
| K1.3 | `GET /admin/metrics` + Prometheus. | `adapter-jakarta` | IT |
| K1.4 | Alertas de sistema (memoria, fallos, colas) → `AlertServiceBean`. | `runtime` | unit tests |

### K2 · Administración y logs
**Objetivo:** visión operativa. **Depende de:** K1.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| K2.1 | `GET /admin/components` (MerLabCore, Pegasus, ModelForge, BD, almacenamiento, mensajería). | `adapter-jakarta` | IT |
| K2.2 | Logging JSON (`quarkus-logging-json`, perfil `%prod`) + MDC con `correlationId`/`jobId` en los hilos de jobs. | `application.properties`, `jobs` | log JSON |
| K2.3 | Eventos para FlowScope (estados de la runtime, resultados, métricas) documentados. | `docs/v2/guides/EVENTS.md` | — |

---

## Grupo L · Plugins (PluginManager v1)

### L1 · Plugins
**Objetivo:** extender el registry sin tocar el núcleo. **Depende de:** E3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| L1.1 | Módulo `stackflow-plugin-api`: `StackflowPlugin`, `OperationPlugin`, `ImporterPlugin`, `PluginContext`. | nuevo módulo | compila |
| L1.2 | `V0xx__plugins.sql` + registro (checksum, estado). | `storage` | IT |
| L1.3 | `PluginManagerServiceBean`: carga aislada desde `stackflow.plugins.dir`, enable/disable/unload, solo checksums aprobados. | `registry` | unit tests |
| L1.4 | Las `OperationPlugin` aparecen en `/operations` (`source=PLUGIN`) y los `ImporterPlugin` en los formatos de importación. | `registry`, `storage` | IT |
| L1.5 | `/admin/plugins` + plugin de ejemplo `stackflow-plugin-example`. | `adapter-jakarta`, nuevo módulo | IT |

---

## Grupo M · Cierre y release 2.0

### M1 · Pruebas y rendimiento
| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| M1.1 | Matriz endpoint → IT (desde OpenAPI); cubrir huecos. | `docs/v2/TEST_MATRIX.md` | 100 % |
| M1.2 | Ejecución completa con y sin `pegasus` y `modelforge`. | — | verde |
| M1.3 | Carga: jobs concurrentes, chunks, profundidad del stack, throughput de streams; límites recomendados. | `perf/`, `docs/v2/LIMITS.md` | informe |

### M2 · Documentación y seguridad
| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| M2.1 | Colección Postman v2 + guía de API generada desde OpenAPI. | `docs/v2/postman/`, `docs/v2/API.md` | importable |
| M2.2 | Guía de instalación (NetBeans, Quarkus, MariaDB, perfiles `pegasus`/`modelforge`, Mac mini; arranque con `java -jar`). | `docs/v2/SETUP.md` | reproducible |
| M2.3 | Revisión de seguridad (autenticación en todo, límites de entrada y archivos, secretos fuera de logs). | `docs/v2/SECURITY_REVIEW.md` | sin hallazgos abiertos |

### M3 · Release
| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| M3.1 | Versión `2.0.0`, README y CHANGELOG. | POMs | build |
| M3.2 | 👤 Tag `v2.0.0` y push (con aprobación). | git | tag remoto |
| M3.3 | 👤 Rama por defecto en GitHub. | GitHub | decisión |

### M4 · Ejemplos guardados en la base de datos
**Objetivo:** ejemplos de algunas funciones, no de todas, que se abren con Swagger. **Depende de:** el REST terminado. Va antes de probar el frontend (usuario, 16.12.2026).

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| M4.1 | 👤 Elegir qué funciones llevan ejemplo. Propuesta: un proyecto de trading y uno de audio, escenarios, un caso de uso, un workspace, una regla de alerta y los streams de Kraken, Binance y CSV. | Umsetzungsplan | lista aprobada |
| M4.2 | Crearlos por la API en `stackflowdb`, con nombres claros, probarlos y dejarlos parados. | `stackflowdb` | cada uno da su resultado |
| M4.3 | Abrirlos en Swagger y escribir la lista: qué es cada uno, su id y qué llamada lo muestra. | `docs/v2/EXAMPLES.md` | Swagger |

### M5 · Todo funciona en NetBeans
**Objetivo:** el usuario compila, arranca y lee el proyecto en su NetBeans sin errores. Pedido por el usuario el 17.12.2026. Lo confirma el usuario, no el agente. **Depende de:** M3.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| M5.1 | 👤 Compilar: Clean and Build del proyecto padre. | NetBeans | `BUILD SUCCESS` con todos los módulos |
| M5.2 | 👤 Arrancar: Run en Host Quarkus y entrar en Swagger. | NetBeans | el usuario lo confirma |
| M5.3 | 👤 Ningún módulo marcado en rojo, y los proyectos guardados como Project Group. | NetBeans | el usuario lo confirma |

---

## Grupo UC · Primer use case real

### UC1 · Trading con datos en tiempo real
**Objetivo:** conectar el adaptador `merlab-trading` (Dukascopy, JForex) con el REST terminado y usarlo de verdad por primera vez. Decidido por el usuario el 15.12.2026. **Depende de:** U2, I1–I3, M. **Nunca** hay órdenes reales.

| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| UC1.1 | 👤 **Spike:** cómo entrega `merlab-trading` los precios al REST (ingesta de I2), qué datos, qué algoritmo y qué señal de salida; qué falta en cada lado. | Umsetzungsplan | decisión |
| UC1.2 | Conectar el adaptador: precios de una cuenta demo de Dukascopy → `merlab-trading` → REST. Los cambios del adaptador se hacen en su proyecto. | `merlab-trading`, REST | llegan velas reales |
| UC1.3 | El use case completo: velas en tiempo real → indicadores → algoritmo → señal, solo como aviso, sin órdenes. | use case de trading | de punta a punta |
| UC1.5 | 👤 Operaciones del stack que faltan para los indicadores: `dup`, `swap`, `over`, `drop`, `rot`, `abs`, `sqrt`, `shift`, `last` y números en `+ - * /`. Va antes de UC1.2. | `RpnCalculation`, DA-027 | indicadores contra una cuenta aparte |
| UC1.4 | 👤 Revisar juntos qué hay que acomodar en el REST, en MerLabCore o en el adaptador. | Umsetzungsplan | lista aprobada |

**DoD:** una señal calculada por MerLabCore con precios en tiempo real, y la lista de lo que hay que acomodar.

---

## Grupo N · Merlynix (después de 2.0)

Merlynix es el **lenguaje del stack RPN** (S7). Empieza cuando StackFlow 2.0 esté integrado y en uso; su diseño dependerá de lo aprendido con audio y trading.

### N1 · Diseño del lenguaje
| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| N1.1 | 👤 **Spike:** requisitos de Merlynix a partir de los pipelines reales (U1, U2) y del repo `merlynix`; relación con `RPNParser` de MerLabCore. | `design/MERLYNIX.md` | documento aprobado |
| N1.2 | 👤 Gramática y semántica (pipelines, reglas, variables, control de flujo). | `design/MERLYNIX.md` | aprobado |

### N2 · Integración
| ID | Micropaso | Clases / archivos | Verificación |
|---|---|---|---|
| N2.1 | `MerlynixPort` + `stackflow-adapter-merlynix` (parser/intérprete en Java puro, en su propio proyecto o módulo). | nuevos módulos | unit tests |
| N2.2 | Programas Merlynix como pipelines (traducción a `PipelineDefinition`) y como jobs. | `pipeline`, `jobs` | IT |
| N2.3 | Endpoints `/merlynix/programs` (CRUD) y `/merlynix/run`. | `adapter-jakarta` | IT |
| N2.4 | Operaciones Merlynix en el registry (`source=MERLYNIX`). | `registry` | IT |
