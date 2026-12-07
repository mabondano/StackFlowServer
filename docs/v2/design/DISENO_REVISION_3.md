# StackFlowServer v2: diseño, revisión 3 (Quarkus)

Versión 3 · 07.12.2026 · Aplica **DA-006** (ROGER B). Escrita en el paso Q0.8.

**Precedencia:**
1. [DECISIONES.md](DECISIONES.md) (DA-xxx)
2. **este documento**
3. [DISENO_REVISION_2.md](DISENO_REVISION_2.md)
4. [DISENO_REST_UNIFICADO.md](DISENO_REST_UNIFICADO.md) y [DISENO_CLASES_REST.md](DISENO_CLASES_REST.md)

La Revisión 2 sigue valiendo en todo lo que este documento no cambia: el alcance S1–S8 y S11, el motor RPN, los archivos, los jobs, los motores opcionales, el RAG separado (S5) y las aplicaciones de audio y trading. **Solo cambian el servidor, el estilo de los servicios, la seguridad y la configuración.** Donde la Revisión 2 o los documentos anteriores digan EJB, WildFly, WAR o Java 17, se leen con la tabla de la sección 9.

---

## 1. Qué cambia y qué no

| Cambia | No cambia |
|---|---|
| Servidor: **Quarkus 3.40 LTS** en lugar de WildFly 36 | El contrato (`stackflow-api-contract`, grupo A) |
| **Java 21** en lugar de 17 | El dominio, los ports y el motor RPN, en Java puro |
| Servicios y DAOs: **CDI** en lugar de EJB | Los nombres de las clases (`*ServiceBean`, `*DaoBean`, `*Resource`…) |
| Configuración en `application.properties`, dentro del repo | Los ITs HTTP de caja negra (R5) |
| Seguridad: **tokens del cliente** (MicroProfile JWT) y API keys, **sin login propio** | MerLabCore y PegasusRAG como JAR, sin modificarlos |
| Host: `stackflow-host-quarkus` en lugar de `stackflow-host-wildfly` | Una sola API REST, `/stackflow/api/v1`, en el puerto **8090** |
| JMS/MDB, `TimerService`, `@Asynchronous` → equivalentes de Quarkus (sección 4) | Los grupos, los milestones y el orden del roadmap |

---

## 2. Arquitectura en tres capas (DA-006, punto 7)

```mermaid
flowchart TB
    subgraph L3["Layer 3 · AI applications (client processes)"]
        APP["Diagnostics app"]
        AGENT["Agents"]
        MCP["MCP server"]
        STUDIO["MerLab Studio / FlowScope"]
        TRADE["Trading (merlab-trading)"]
    end
    GW["API gateway (later: Traefik / NGINX, config only)"]
    subgraph L2["Layer 2 · StackFlowServer (Quarkus, one JVM, port 8090)"]
        REST["/stackflow/api/v1<br/>operations · stack · pipelines · scenarios · streams/ingest · ml · models · rag"]
    end
    subgraph L1["Layer 1 · Engines and services"]
        CORE["merlab-core.jar"]
        PEG["merlab-rag.jar (profile pegasus)"]
        MF["ModelForge + LLMs (Mac mini, HTTP)"]
        DB[("MariaDB stackflowdb")]
        EXT["Ollama · Qdrant · Redis · Neo4j"]
    end
    L3 -->|"REST + Bearer token / API key"| GW --> REST
    REST --> CORE
    REST --> PEG
    REST -->|HTTP| MF
    REST --> DB
    PEG --> EXT
```

- **Capa 2 es una sola aplicación** con todos los módulos de la sección 3. Cada módulo pone sus endpoints bajo el mismo prefijo.
- **Las aplicaciones de IA, los agentes y el MCP server no viven dentro de StackFlowServer.** Son procesos cliente que combinan los módulos que necesitan.
- **El gateway** se añade cuando haya dos o más servicios públicos. Hasta entonces, los clientes llaman a StackFlowServer directamente.

---

## 3. Módulos

Los mismos de la Revisión 2 §2, con estos cambios. Cada módulo se sigue creando en el primer paso que lo necesita.

| Módulo | Tipo | Estilo (Revisión 3) |
|---|---|---|
| `stackflow-domain`, `stackflow-ports` | jar | **Java puro** (sin cambios) |
| `stackflow-api-contract` | jar | records + `jakarta.validation` (sin cambios) |
| `stackflow-rpn` | jar | Java puro + 1 bean CDI (`RPNStackServiceBean`) |
| `stackflow-registry`, `stackflow-runtime`, `stackflow-jobs`, `stackflow-pipeline`, `stackflow-storage`, `stackflow-security`, `stackflow-application` | jar | **CDI** (antes EJB) |
| `stackflow-adapter-merlabcore`, `-pegasus` (perfil), `-modelforge` (perfil) | jar | Java puro + producer CDI (sin cambios) |
| `stackflow-adapter-jakarta` | jar | Jakarta REST, Jakarta WebSocket, `ExceptionMapper`, filtros, mappers (sin cambios de nombre) |
| **`stackflow-host-quarkus`** | **app Quarkus** (`quarkus-maven-plugin`) | `StackflowApplication`, `application.properties`, `META-INF/resources/index.html`; **sustituye a `stackflow-host-wildfly`** |

**Índice de beans.** Quarkus descubre los beans y los resources **en tiempo de build**. Cada módulo con beans CDI, resources, entidades o validadores propios lleva el **`jandex-maven-plugin`**. El PoC usó `quarkus.index-dependency` para el contrato; con Jandex no hace falta.

---

## 4. Estilo de código (sustituye a DA-001 / Revisión 2 §4)

| Tipo de clase | Revisión 2 (EJB) | **Revisión 3 (CDI)** |
|---|---|---|
| Servicio de aplicación | `XServiceLocal` (`@Local`) + `XServiceBean` (`@Stateless`) | **`XService`** (interfaz) + **`XServiceBean`** (`@ApplicationScoped`) |
| Transacción | implícita (`REQUIRED`) | **`@Transactional`** explícito en los métodos que escriben |
| DAO | `XDaoLocal` + `XDaoBean` | **`XDao`** + **`XDaoBean`** (`@ApplicationScoped`, `EntityManager` inyectado) |
| Singleton con estado | `@Singleton` (+ `@Lock`) | `@ApplicationScoped` + `java.util.concurrent` (locks, `ConcurrentHashMap`) |
| Arranque | `@Singleton @Startup` | `@ApplicationScoped` + `@Observes StartupEvent` (o `@Startup`) |
| Asíncrono | `@Asynchronous` | **`ManagedExecutor`** (MicroProfile Context Propagation) |
| Timers | `TimerService` persistente | **`quarkus-scheduler`**, programático; los timers se reconstruyen desde la tabla `schedules` al arrancar |
| Mensajes | JMS + MDB | **Quarkus Messaging** (`@Incoming`); canal en memoria por defecto, broker solo si hace falta (I4.4) |
| Eventos internos | eventos CDI `@Observes` | igual (`@Observes(during = AFTER_SUCCESS)` donde importe la transacción) |
| Motor y dominio | Java puro, sin anotaciones | **igual** |

**Regla para agentes:**
> Si la clase toca base de datos, seguridad, transacciones, hilos, timers o mensajes → bean CDI (`XServiceBean`/`XDaoBean`). Si solo calcula → Java puro.

- **Se mantienen los nombres v1** (`UserServiceBean`, `OrchestratorServiceBean`, `PipelineExecutorBean`…). En CDI también son *beans*. Solo desaparece el sufijo `Local` de las interfaces.
- **Tests:** Java puro → JUnit; beans CDI → JUnit + Mockito (`@Mock` para los `XDao`/ports, `@InjectMocks` para el bean), sin servidor; transacciones y seguridad → `@QuarkusTest`; la API → ITs de caja negra (R5). **No hay Arquillian.**

---

## 5. Reglas R1–R8 (DA-002) redactadas para Quarkus

| # | Regla | Comprobación |
|---|---|---|
| R1 | Dominio, motor RPN y ports sin `jakarta.*` (salvo `jakarta.validation` en DTOs) **ni `io.quarkus.*`**. | ArchUnit |
| R2 | Los beans de servicio son delgados: coordinan y delegan. La lógica larga va a una clase Java pura que el bean usa con `new`. | revisión |
| R3 | Los adaptadores de motores son clases Java normales, expuestas por un producer CDI pequeño, sin anotaciones de contenedor. | ArchUnit (sin `jakarta.ejb`, `jakarta.transaction` ni `io.quarkus` en esos módulos) |
| R4 | Los servicios acceden a datos siempre por `XDao`; solo los `*DaoBean` usan `EntityManager`. | ArchUnit |
| R5 | Los tests de integración de la API son HTTP de caja negra, con la URL base como parámetro (`-Dstackflow.baseUrl`). | convención de los `*IT` |
| R6 | La configuración propia se lee solo con `ConfigProvider` (v1, `com.merlab…`) y claves de `ConfigKeys`. | revisión |
| R7 | El código Java puro usa `java.util.logging` o SLF4J, no JBoss Logging. | ArchUnit |
| R8 | La lógica de cada `ExceptionMapper`, filtro y mecanismo de autenticación vive en una clase Java pura (`ErrorDTOFactory`, `ApiKeyVerifier`…). | revisión |
| **R9** (nueva) | **APIs propias de Quarkus (`io.quarkus.*`) solo en el host y en clases señaladas**: el mecanismo de API key (C3.3), el planificador (D6.3) y el arranque (`StartupEvent`). Todo lo demás usa APIs estándar: Jakarta, MicroProfile (JWT, Config, Health, OpenAPI, Context Propagation) y SLF4J. Así, un cambio de servidor sigue siendo barato. | ArchUnit con lista de excepciones |

**ArchUnit (paso B0.4):**
- se quita la regla «solo el host WildFly usa adapter-jakarta», que pasa a referirse al host Quarkus;
- se añade «nadie usa `jakarta.ejb`»;
- se añade R9.

---

## 6. Seguridad sin login propio (DA-006, punto 1)

MerLab **no** guarda contraseñas ni ofrece `POST /auth/login`. El cliente se autentica en **su** proveedor de identidad (Keycloak, Entra ID…) y llama a la API con su token.

| Mecanismo | Para quién | Cómo |
|---|---|---|
| **Bearer JWT** | usuarios de las aplicaciones del cliente y MerLab Studio | **MicroProfile JWT** (`quarkus-smallrye-jwt`): se valida la firma con la clave pública o el JWKS del IdP, el `iss` y la caducidad. Todo por configuración. Es un estándar, así que vale también en otro servidor. |
| **API key** (`X-API-Key`) | máquinas: agentes, MCP server, trading, scripts | tabla `api_keys` (hash SHA-256) con roles; `ApiKeyAuthenticationMechanism` delgado + `ApiKeyVerifier` (Java puro) |
| **Roles** | `ADMIN`, `ANALYST`, `VIEWER`, `AUDITOR` | del claim `groups` del token (mapeo configurable) o de la API key; `@RolesAllowed` en los resources |

- **Usuarios.** La tabla `users` deja de tener contraseña. Guarda el **sujeto del token** (`issuer` + `subject`), el nombre y el email. Se rellena sola la primera vez que un usuario llama a la API. Sirve para lo que sí es de StackFlow: proyectos, ajustes, historial, propiedad de jobs y archivos.
- **En desarrollo y en tests no hace falta un IdP.** Se usa un par de claves local y un generador de tokens de prueba (`TestTokens`). Las claves privadas de prueba **no** van a git.
- **Primer acceso de administración:** una API key ADMIN creada al arrancar desde `STACKFLOW_BOOTSTRAP_API_KEY` (variable de entorno). Solo se guarda su hash.
- **DTOs del grupo A que dejan de usarse:** `LoginDTO`, `TokenDTO`, `UserCreateDTO` (con contraseña) y `UserUpdateDTO`. Se borran con sus tests en C3.2 y C2.3. `MeDTO`, `Roles`, `UserDTO`, `RoleAssignmentDTO` y los DTOs de API keys siguen.

---

## 7. Configuración y entorno

| Tema | Revisión 3 |
|---|---|
| Archivo | `stackflow-host-quarkus/src/main/resources/application.properties` (en git, sin secretos) |
| Secretos locales | `config/stackflow.local.properties` (git-ignored; la plantilla es `stackflow.local.properties.example`), cargado con `quarkus.config.locations`. Sustituye a `scripts/wildfly/datasources.local.properties` (paso B0.3, 👤). |
| Perfiles | `%dev`, `%test` (BD `stackflowdb_test`) y `%prod` de Quarkus |
| Rutas | `quarkus.http.root-path=/stackflow`, `@ApplicationPath("api/v1")`, puerto **8090**. Herramientas de Quarkus en `/stackflow/q/…` (health, OpenAPI, Swagger UI). |
| JSON | `non-null`, `fail-on-unknown-properties=true`, locale `en` (lecciones del PoC) |
| BD | DataSource por defecto de Quarkus (Agroal, pool 2–20), **Flyway** con `quarkus-flyway` (`migrate-at-start`), Hibernate ORM sin `persistence.xml` |
| OpenAPI | `quarkus-smallrye-openapi` + Swagger UI, **con ejemplos reales** (`@ExampleObject`) en cada endpoint |
| Métricas | `quarkus-micrometer-registry-prometheus` |
| Logs | `quarkus-logging-json` (en `%prod`) + MDC con `correlationId`/`jobId` |
| WebSocket | **Jakarta WebSocket** (`quarkus-websockets`): estándar, en `adapter-jakarta` |
| Arranque en desarrollo | `mvn -pl stackflow-host-quarkus -am quarkus:dev` (desde NetBeans: acción Maven personalizada, paso B0.5) |
| Despliegue | `mvn package` → carpeta `stackflow-host-quarkus/target/quarkus-app`, que se arranca con `java -jar quarkus-run.jar` |

**Ya no se usan:**
- WildFly (`C:\merLab\projects\StackFlowServer\wildfly-36.0.1.Final`): se queda instalado, pero el proyecto no lo usa;
- los scripts CLI (`scripts/wildfly/*.cli`) y `scripts/deploy.ps1`;
- `web.xml`, `jboss-web.xml` y `jboss-deployment-structure.xml`.

---

## 8. Milestone nuevo B0 · Base Quarkus

Va **antes de B1**. Convierte el proyecto sin añadir funciones: al terminarlo, el build está en verde con Java 21 y la página índice y el `IndexIT` funcionan sobre Quarkus.

| ID | Micropaso | Verificación |
|---|---|---|
| B0.1 | Java 21 (`maven.compiler.release` 21) e importación del BOM de Quarkus 3.40.2 en el parent. Las versiones de Jackson y Hibernate Validator salen del BOM. | `clean verify` en verde; los tests del contrato pasan |
| B0.2 | Crear `stackflow-host-quarkus` a partir de `poc/quarkus`: `application.properties`, puerto 8090, `root-path` `/stackflow`, DataSource, health, `index.html`. | `quarkus:dev` arranca; `IndexIT` en verde contra 8090 |
| B0.3 | 👤 Quitar `stackflow-host-wildfly`, `poc/quarkus`, `scripts/deploy.ps1` y `scripts/wildfly/*.cli`; mover la base de ITs (`AbstractStackflowIT`, `IndexIT`) al host nuevo y el fichero local de credenciales a `config/`. La usuaria mueve su fichero local. | build verde; `git status` limpio; la app arranca con el fichero nuevo |
| B0.4 | `jandex-maven-plugin` en `adapter-jakarta`; ArchUnit con las reglas de la sección 5 (sin EJB, R9, host Quarkus). | `stackflow-architecture-tests` en verde |
| B0.5 | 👤 NetBeans: acción «Quarkus Dev» (`nbactions.xml`, git-ignored) y comprobar Run/Debug con el puerto de depuración 5005. | la usuaria lo confirma |

---

## 9. Traducción de nombres y piezas (Revisión 2 → Revisión 3)

| Revisión 2 / roadmap anterior | Revisión 3 |
|---|---|
| `XServiceLocal` / `XDaoLocal` | `XService` / `XDao` |
| `XServiceBean` (`@Stateless`) | `XServiceBean` (`@ApplicationScoped` + `@Transactional`) |
| `stackflow-host-wildfly` (WAR) | `stackflow-host-quarkus` |
| «despliega» (verificación) | «arranca» (`quarkus:dev` o `java -jar`) |
| `MigrationStartupBean` (`@Singleton @Startup`) | `quarkus-flyway` (`migrate-at-start`) |
| `persistence.xml` (`StackflowPU`) | `quarkus.hibernate-orm.*` en `application.properties` |
| `java:/jdbc/StackflowDS`, `StackflowTestDS` | DataSource por defecto; `%test` apunta a `stackflowdb_test` |
| `DatabaseHealthBean` | health de DataSource de Quarkus, agregado en `MonitorServiceBean` |
| `AdminBootstrapBean` (contraseña) | `AdminBootstrapBean` (API key ADMIN desde `STACKFLOW_BOOTSTRAP_API_KEY`) |
| `UserServiceBean` (BCrypt, CRUD) | `UserServiceBean` (alta automática desde el token, roles del claim) |
| `JwtServiceBean` (HS256, emite tokens) | **desaparece**: MicroProfile JWT valida tokens ajenos |
| `AuthResource` (`POST /auth/login`, `GET /auth/me`) | `AuthResource` (`GET /auth/me`) |
| `AuthFilter` | MicroProfile JWT + `ApiKeyAuthenticationMechanism` |
| `@RolesAllowed` + `web.xml` | `@RolesAllowed` (sin `web.xml`) |
| `JacksonConfig` (`ContextResolver`) | `application.properties` (`quarkus.jackson.*`) |
| `WorkerServiceBean` `@Asynchronous` | `WorkerServiceBean` con `ManagedExecutor` |
| `SerialExecutionBean` (`@Singleton @Lock(WRITE)`) | `SerialExecutionBean` (`@ApplicationScoped`, un ejecutor de un solo hilo) |
| `JobRecoveryBean` / `OperationRegistryBean` (`@Startup`) | iguales, con `@Observes StartupEvent` |
| `ScheduleServiceBean` con `TimerService` | `ScheduleServiceBean` con `quarkus-scheduler` (programático, `SKIP` si se solapa) |
| Cola JMS en WildFly + `SignalProcessorMDB` | Quarkus Messaging: `SignalProcessorConsumer` (`@Incoming`), canal en memoria |
| `jboss-deployment-structure.xml` (Pegasus) | exclusiones Maven y comprobación de versiones frente al BOM de Quarkus |
| métricas de WildFly (spike K1.1) | `quarkus-micrometer-registry-prometheus` |
| `scripts/wildfly/logging.cli` | `quarkus-logging-json` |
| OpenAPI: spike WildFly frente a swagger-core (B4.3) | `quarkus-smallrye-openapi` + Swagger UI |
| Arquillian | `@QuarkusTest` |

---

## 10. Riesgos abiertos

| Riesgo | Dónde se comprueba |
|---|---|
| Pegasus (LangChain4j propio) dentro de Quarkus: choques de versiones con el BOM | J2.2, sin tocar MerLabRAG |
| `ManagedExecutor` y transacciones en los hilos de jobs (contexto propagado) | D3.2, con un `@QuarkusTest` |
| Tamaño de los datos en memoria (chunks, sesiones de stack) con un heap más pequeño | M1.3 (fijar `-Xmx` en el despliegue) |
| NetBeans sin integración de servidor | B0.5 (acción Maven) |
