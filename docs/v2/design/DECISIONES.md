# StackFlowServer v2: registro de decisiones de arquitectura

Cada decisión se registra solo cuando el usuario la confirma con **ROGER**. Las decisiones de este registro prevalecen sobre cualquier otro documento de diseño.

| ID | Fecha | Decisión | Estado |
|---|---|---|---|
| DA-001 | 15.10.2026 | Estilo del núcleo: **Opción C (mixta)**: EJB para los servicios, Java puro para el motor de cálculo | **Sustituida por DA-006** (la parte de Java puro sigue) |
| DA-002 | 15.10.2026 | **Reglas R1–R8** de código que mantienen barato un futuro host Spring | Aprobada (ROGER); se mantiene con DA-006, redactada sin EJB en la Revisión 3 |
| DA-003 | 15.10.2026 | **Cada ROGER cierra el paso del todo, incluido el push de `v2`**; sin pendientes entre pasos | Indicada por el usuario |
| DA-004 | 16.10.2026 | WildFly con **`standalone-microprofile.xml`**, HTTP 8090 | **Obsoleta por DA-006** |
| DA-005 | 05.12.2026 | **Mismos nombres de tipo de job** en el dominio (`JobType`) y en el REST (`JobTypes`), sin mapper | Aprobada ("haz esto") |
| DA-006 | 07.12.2026 | **Quarkus 3.40 LTS + CDI, sin EJB, Java 21**; MerLab como infraestructura de IA para aplicaciones enterprise; una sola API REST en tres capas | Aprobada (ROGER B) |
| DA-007 | 11.12.2026 | **MerLabCore entra completo**, con todas sus dependencias (JavaFX, XChart, waffle-jna, driver MariaDB, JUnit): sin `<exclusions>` | Indicada por el usuario |
| DA-008 | 11.12.2026 | **El REST existe para MerLabCore:** el grupo E es el principal y la conecta entera; nunca se quita ni se bloquea nada de MerLabCore ni de Pegasus | Indicada por el usuario |
| DA-009 | 11.12.2026 | **Números siempre, gráfico si se pide:** el servidor describe el gráfico Plotly y el navegador lo dibuja | **Sustituida** por DA-010 |
| DA-010 | 11.12.2026 | **El REST da números; el frontend dibuja.** Las demos que abren ventana quedan fuera de la lista del REST | Indicada por el usuario |
| DA-011 | 11.12.2026 | **Cómo se acomoda MerLabCore:** sin romper su API pública, con un registro nuevo solo de cálculo, y Maven después de E4 | Aprobada por el usuario |
| DA-012 | 11.12.2026 | **Cómo se usa un algoritmo por REST:** `params`, `actions`, curva de error, archivos en una carpeta y fórmulas en RPN | Aprobada por el usuario |
| DA-013 | 11.12.2026 | **Qué puede alcanzar un algoritmo:** una carpeta, una lista de servidores HTTP y tablas `ml_…` | Aplicada en E7 |
| DA-015 | 15.12.2026 | **Flujo de trabajo (grupo GSM):** proyecto con un solo pipeline, workspace, escenario y use case, antes del grupo G | Aprobada por el usuario |

---

## DA-001 · Opción C: EJB para servicios, Java puro para el motor

**Contexto.** Había tres opciones: (A) EJB en todas las clases, como en v1; (B) núcleo en Java puro con un EJB delgado por servicio y una clase de "cableado" CDI; (C) mixta. Las notas de Obsidian piden un núcleo independiente del framework para un posible host Spring futuro. Al mismo tiempo, el usuario domina EJB y nunca ha trabajado con Spring.

**Decisión.**

| Tipo de clase | Estilo | Ejemplos |
|---|---|---|
| Servicios de aplicación (tocan BD, seguridad, transacciones, hilos, timers o mensajes) | **EJB**, convención v1: `XServiceLocal` (`@Local`) + `XServiceBean` (`@Stateless`, `@Singleton`…) | `UserServiceBean`, `OrchestratorServiceBean`, `WorkerServiceBean`, `PipelineExecutorBean`, `ScenarioManagerBean`, `ArchivingServiceBean`, `MonitorServiceBean` |
| Acceso a datos | **EJB**: `XDaoLocal` + `XDaoBean` con `EntityManager` | `UserDaoBean`, `JobQueueDaoBean`, `SignalDaoBean` |
| Entrada (REST, WebSocket, JMS) | Jakarta: `XResource`, `XSocketEndpoint`, `XMDB`, `ExceptionMapper` | `UserResource`, `SignalProcessorMDB` |
| Motor de cálculo y dominio (solo calculan) | **Java puro, sin anotaciones** | `RPNStack`, `StackElement`, `Operation`, ejecución de pasos de pipeline, comparación de escenarios, ventanas de streaming, chunks; en el futuro, parser e intérprete de Merlynix |
| Ports hacia motores externos | **Interfaces Java puras** | `MerLabCorePort`, `PegasusRagPort`, `ModelForgePort`, `MerlynixPort` |

**Regla para agentes:**
> Si la clase toca base de datos, seguridad, transacciones, hilos, timers o mensajes → EJB. Si solo calcula → Java puro.

Los EJB crean los objetos del motor con `new`. **No hay** una clase central de "cableado". Si la lógica de un servicio se vuelve compleja, se extrae a una clase Java pura que el EJB usa (caso por caso, no como regla general).

**Comprobación automática (ArchUnit):** los paquetes de dominio, motor (`rpn`, `engine`) y ports no pueden importar `jakarta.*`, salvo `jakarta.validation` en los DTOs.

**Tests:**
- motor y dominio: JUnit puro;
- EJB: JUnit + Mockito (`@Mock` para los `XDaoLocal`/ports, `@InjectMocks` para el bean), sin servidor;
- transacciones, seguridad y despliegue: Arquillian sobre WildFly.

**Consecuencias.**
- ✅ Forma de trabajo conocida (NetBeans + WildFly + EJB); tests rápidos del motor; pocas clases; sin errores de cableado CDI.
- ❌ Un host Spring futuro tendría que reescribir los beans (el motor, los ports, los DTOs y las entidades sí se reutilizan). Ver [FUTURO_SPRING.md](FUTURO_SPRING.md).

**Aplicado** en la Revisión 2 del diseño y del roadmap (paso 0.5.4): nombres, módulos y estilo. Los documentos anteriores se leen con la tabla de traducción de DISENO_REVISION_2 §11.

---

## DA-002 · Reglas de código R1–R8

**Contexto.** Con DA-001 (opción C), un host Spring futuro reutiliza el motor, los ports, los DTOs y las entidades. Las reglas de [FUTURO_SPRING.md](FUTURO_SPRING.md) §4 hacen que esa reutilización sea real y barata. No añaden funcionalidad: dicen **cómo** escribir el código del roadmap.

**Decisión.** Las reglas son obligatorias en todos los micropasos:

| # | Regla | Comprobación |
|---|---|---|
| R1 | Dominio, motor RPN y ports sin `jakarta.*` (salvo `jakarta.validation` en DTOs). | ArchUnit |
| R2 | Los beans EJB son delgados: coordinan y delegan. La lógica larga o con varios caminos va a una clase Java pura que el bean usa con `new`. | revisión en cada micropaso |
| R3 | Los adaptadores de motores (MerLabCore, Pegasus, ModelForge) son clases Java normales, expuestas por un producer CDI pequeño; sin `@Stateless` ni lógica de contenedor. | ArchUnit (sin `jakarta.ejb` en esos módulos) |
| R4 | Los servicios acceden a datos siempre por `XDaoLocal`; solo los `*DaoBean` usan `EntityManager`. | ArchUnit |
| R5 | Los tests de integración de la API son HTTP de caja negra, con la URL base como parámetro (`-Dstackflow.baseUrl`). | convención de los `*IT` |
| R6 | La configuración se lee solo con `ConfigProvider` y claves de `ConfigKeys`. | revisión |
| R7 | El código Java puro (motor, adaptadores de motores) usa `java.util.logging` o SLF4J, no JBoss Logging. | ArchUnit |
| R8 | La lógica de cada `ExceptionMapper` y filtro vive en una clase Java pura (p. ej. `ErrorDTOFactory`). | revisión |

**Consecuencias.** ✅ Un posible host Spring reescribiría solo los beans y la configuración (con Jersey, ni siquiera los resources). ❌ Unas pocas clases auxiliares más (factorías, producers de adaptadores).

---

## DA-003 · Sin pendientes: cada ROGER cierra el paso, incluido el push

**Contexto.** Al terminar 0.1.1 quedó "push del tag pendiente de aprobación", y el usuario no sabía qué cubría el siguiente ROGER. Los milestones existen precisamente para que el estado sea claro.

**Decisión.** Cada micropaso termina **cerrado del todo**: implementación, verificación, TRACKING, UMSETZUNGSPLAN, commit y **push de la rama `v2`**. No se deja nada "pendiente de aprobación" entre un ROGER y el siguiente. Si algo no se puede terminar, el paso queda **Bloqueado**, con el motivo dicho explícitamente.

**Detalles técnicos.**
- Push: `git push origin v2`. En este PC, Git con OpenSSL fallaba con "SSL certificate problem"; desde el 15.10.2026 git usa schannel (almacén de Windows) de forma global, y Maven usa `MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` (variable de usuario).
- Solo fast-forward: nunca `--force`, nunca reescribir historia publicada.
- `master` y los tags existentes no se tocan.

---

## DA-004 · Configuración de WildFly: standalone-microprofile.xml

**Contexto.** `standalone.xml` ya tenía HTTP 8090 (v1) pero no trae MicroProfile. `standalone-microprofile.xml` trae OpenAPI, métricas y health (útiles para B4 y el grupo K) sin añadir librerías al WAR, pero usaba 8080.

**Decisión.** `standalone-microprofile.xml`, con HTTP en **8090** mediante `scripts/wildfly/http-port-8090.cli` (offline, idempotente). Copia previa del archivo: `standalone-microprofile.xml.before-stackflow-v2`.

**Verificado (16.10.2026).** WildFly 36 arranca con esta configuración: Undertow escucha en `127.0.0.1:8090` y `/metrics` (gestión, 9990) responde 200. El único error es el despliegue antiguo `stackflow.war` (v1) en `deployments/`, que necesita `StackflowDS` (paso 0.3.3) y será sustituido por el WAR nuevo en 0.3.4.

## DA-005 · Mismos nombres de tipo de job en el dominio y en el REST

**Contexto.** El contrato (`contract.job.JobTypes`, A3.1) usa los nombres del diseño REST (RU §5.5 y Anexo A.4: `ML_ALGORITHM`, `RAG_QUERY`…). El roadmap D1.1 proponía otros para el enum del dominio (`ALGORITHM`, `PEGASUS_QUERY`…), lo que habría obligado a un mapper de traducción.

**Decisión.** El enum `JobType` del dominio usa **exactamente los mismos nombres** que `JobTypes`; no hay traducción. Para el entrenamiento vale DISENO_REVISION_2 §11, que prevalece sobre RU: `MODELFORGE_TRAIN` (remoto) en lugar de `ML_TRAIN`.

**Lista (13).** `ML_ALGORITHM`, `ML_EXAMPLE`, `ML_PIPELINE`, `ML_SCENARIO`, `MODELFORGE_TRAIN`, `ML_PREDICT`, `RAG_QUERY`, `RAG_SCENARIO`, `RAG_INDEXING`, `DATA_IMPORT`, `SCENARIO_REGRESSION`, `POST_PROCESS`, `TEST_ECHO`. `SCRIPT` llega con Merlynix (grupo N).

**Consecuencias.** Corregidos `JobTypes` (`ML_TRAIN` → `MODELFORGE_TRAIN`) y sus tests, ROADMAP/TRACKING D1.1 y J4.4 (`RAG_INDEXING`) y el diagrama de secuencia de DISENO_REVISION_2 (`ML_PIPELINE`). D1.1 añadirá un test que compruebe que `JobType.values()` y `JobTypes.ALL` coinciden.

---

## DA-006 · Servidor: Quarkus + CDI, sin EJB, con Java 21

**Contexto.** El PoC del grupo Q (Q0.1–Q0.6, [POC_QUARKUS.md](POC_QUARKUS.md)) midió Quarkus 3.40.2 frente a WildFly 36 en este PC, con la misma app, BD y JDK:
- Quarkus arranca en ≈ 3,7 s frente a 6–8 s;
- usa ≈ 200 MB de memoria frente a ≈ 335 MB;
- muestra un cambio de código en ≈ 2 s frente a ≈ 20 s.

Contrato, dominio, MerLabCore y los IT de caja negra funcionaron sin cambios. Codex y ChatGPT revisaron el informe. La pregunta que decidió no fue técnica, fue de producto:
- **(A) plataforma de aplicación empresarial**, con login propio, usuarios y muchos módulos en un servidor;
- **(B) infraestructura de IA para las aplicaciones de otros:** el cliente gestiona sus usuarios y su login, y MerLab conecta sus motores de IA con esas aplicaciones.

La usuaria eligió **B**. Con B, las razones a favor de EJB y WildFly (login propio, transacciones, un servidor para todo) dejan de pesar: las transacciones usan el mismo gestor (Narayana) en los dos servidores, y el login interno sencillo del diseño funciona igual en Quarkus. El grupo B todavía no se ha escrito, así que no se pierde código de servidor.

**Decisión.**
1. **Producto:** MerLab es infraestructura de IA para aplicaciones enterprise. **Se mantiene el login interno sencillo del diseño** (grupo C: usuarios, `POST /auth/login` con JWT propio, API keys y roles); no se construye un sistema empresarial de identidad. *(Corregido el 07.12.2026 por la usuaria: «deja lo que teníamos, es solo usar Quarkus ahora». La primera redacción quitaba el login.)*
2. **Servidor:** StackFlowServer corre sobre **Quarkus 3.40 LTS** (soporte hasta 09.2027) con **CDI**. El salto a Quarkus 4 se decide más adelante.
3. **Java 21** para todo el proyecto. MerLabCore y Pegasus, compilados para 17, se usan sin cambios.
4. **Sustituye a DA-001:**
   - los servicios y DAOs pasan a ser interfaz + `@ApplicationScoped` con `@Transactional`;
   - `@Schedule` pasa a `@Scheduled`, `@Asynchronous` a `ManagedExecutor` y JMS/MDB a Quarkus Messaging;
   - **sigue igual:** el motor RPN, el dominio, los ports y Merlynix, en Java puro.
5. **DA-004 queda obsoleta:** la configuración vive en `application.properties`, dentro del repo. Las credenciales siguen fuera de git (`*.local.properties`).
6. **DA-002 (R1–R8) se mantiene**, redactada sin EJB, para que cambiar de servidor siga siendo barato (también a WildFly, si algún cliente lo exige). `poc/quarkus` es la base del host nuevo.
7. **Una sola API REST** (`/stackflow/api/v1`) para todos los módulos de StackFlowServer: MerLabCore, PegasusRAG (perfil `pegasus`, en el mismo proceso; S5 de la Revisión 2), escenarios, ingesta y ML. ModelForge y los LLM siguen en remoto, en los Mac mini. **Tres capas:**
   - **capa 1, motores:** MerLabCore, Pegasus, ModelForge, BD;
   - **capa 2, StackFlowServer:** la API REST única;
   - **capa 3, aplicaciones de IA:** agentes, MCP server, MerLab Studio y trading, como **procesos cliente** que combinan los módulos que necesitan.

   El **API gateway** (Traefik o NGINX: configuración, no código) se añade cuando haya dos o más servicios públicos.

**Consecuencias.**
- ✅ Ciclo de cambio de ≈ 2 s, menos memoria, configuración en el repo y despliegue simple en los Mac mini (JDK + una carpeta). Encaja con LangChain4j y MCP.
- ❌ **Revisión 3** del diseño y del roadmap desde el grupo B (paso Q0.8), antes de escribir código de servidor:
  - host, servicios CDI y configuración;
  - reglas ArchUnit que nombran `jakarta.ejb`;
  - qué pasa con `stackflow-host-wildfly`;
  - README y AGENTS.
- ❌ Sin integración de servidor en NetBeans: se trabaja con Maven (`quarkus:dev`).
- ⚠️ Riesgo abierto: Pegasus dentro de Quarkus no se ha probado (posibles choques de LangChain4j). Se comprueba en el grupo J, sin tocar MerLabRAG.
- **Punto de retorno a WildFly:** la rama **`v2-wildfly`** (creada el 08.12.2026 a petición de la usuaria) apunta a `f91724b` [Q0.6], el último estado con la Revisión 2, DA-001 (EJB) y el informe del PoC. Es un punto de retorno, no una segunda implementación en paralelo.
- **Aplicada** en la Revisión 3 ([DISENO_REVISION_3.md](DISENO_REVISION_3.md), paso Q0.8) y en el roadmap (milestone nuevo B0). Donde un documento anterior diga EJB, WildFly, WAR o Java 17, se traduce con su §11.1.

## DA-007 · MerLabCore completo, sin exclusiones

**Fecha:** 11.12.2026 · **Estado:** indicada por el usuario («si se dejan fuera no corren las clases»)

**Contexto.** RU §8.2 y el paso E1.2 excluían JavaFX, XChart, waffle-jna y el driver MariaDB. Comprobado en el jar (`01bc0fa`, 745 clases sin contar las internas): **36 clases necesitan XChart**, directamente (21) o a través de otras. Entre ellas, `RPNParser`, `RPNOperationProfiles`, `RPNSignalFacade`, `SignalManager` y `SignalPipelineFacade`, que son la base del grupo E, y 21 ejemplos de redes neuronales.

**Decisión.** `stackflow-adapter-merlabcore` depende de `merlab-core` sin `<exclusions>`. MerLabCore no cambia.

**Consecuencias.**
- ✅ Todas las clases de MerLabCore encuentran sus librerías.
- ⚠️ Las versiones que también usa Quarkus (driver MariaDB, `slf4j-api`, Caffeine, JUnit) las fija el BOM: una sola versión de cada una, que puede no ser la del POM de MerLabCore. Se comprueba en E1.2.
- ⚠️ Si al arrancar choca alguna librería, se pregunta al usuario antes de quitar nada.
- ⚠️ Que una clase cargue no significa que pueda abrir una ventana en un servidor: cómo se tratan los gráficos (`plot`) se ve en E1.3 y E2.3.
- `slf4j-simple` de MerLabRAG tampoco se excluye: ver DA-008.

## DA-008 · El REST existe para MerLabCore; nunca se quita nada

**Fecha:** 11.12.2026 · **Estado:** indicada por el usuario («todo el REST es para MerLabCore», «nunca se quita nada de MerLabCore o del RAG Pegasus»)

**Contexto.** El grupo E tenía 4 milestones y 18 pasos para una librería con 436 clases públicas, 41 operaciones RPN y 297 demos (737 entradas en su catálogo). Solo preveía ejecutar las demos, no cada algoritmo con datos propios. Además, varios documentos excluían o bloqueaban partes.

**Decisión.**
1. **El grupo E es el principal.** Tiene ahora 32 milestones y 284 micropasos, por familias. Login, permisos y lo demás son complementos.
2. **Cobertura total:** cada clase pública y cada demo tiene su paso en [MERLABCORE_COBERTURA.md](../MERLABCORE_COBERTURA.md). Una prueba del build falla si falta alguna.
3. **No se quita, excluye ni bloquea nada** de MerLabCore ni de MerLabRAG/Pegasus: ni dependencias, ni clases, ni operaciones, ni demos (única excepción: DA-010, punto 4). Un conflicto se resuelve haciendo que funcione.
4. **Un solo endpoint para todos los algoritmos, con conexión automática** (confirmado por el usuario, 11.12.2026): el servidor busca la clase en el catálogo, lee sus parámetros y métodos y la ejecuta. Los datos llegan en JSON, de la base de datos o en tiempo real; las demos van **separadas** (indicado por el usuario, 11.12.2026): `/ml/algorithms` ofrece solo algoritmos reales para usar con datos, y `/ml/examples` solo demos, que sirven para ver que la librería funciona. Se escribe código propio solo para las clases que necesiten algo especial. Los pasos por familia (E5–E31) comprueban cada algoritmo y le ponen su ejemplo. El formato se acuerda en E4.6.

**Qué corrige.**
- `plot` y `save` **sí** se ofrecen por REST (antes: «no se exponen»). `plot` devuelve los valores de la señal (DA-010).
- `LlamaCppLoader` y sus DLL **sí** entran (antes: «no se usa en el servidor»). Como el PC no ejecuta LLM, dónde corre el modelo se acuerda en E16.8.
- `slf4j-simple` de MerLabRAG **no** se excluye (antes: `<exclusions>`). En J2.2 se fija qué logging usa el servidor sin quitar la librería.
- La frase de POC_QUARKUS §6 sobre excluir dependencias de escritorio queda sin efecto.

**Consecuencia.** MerLabCore y MerLabRAG siguen sin modificarse: lo que haga falta se escribe en los adaptadores de StackFlow.

## DA-009 · Números siempre, gráfico si se pide

**Fecha:** 11.12.2026 · **Estado:** sustituida el mismo día por [DA-010](#da-010--el-rest-da-números-el-frontend-dibuja). Se conserva como historial.

**Contexto.** En MerLabCore los algoritmos dan números; los gráficos Plotly los construyen los ejemplos, que escriben una página HTML y la abren en el navegador. `plot` y algunas clases dibujan con XChart en una ventana. Las demos van separadas de los algoritmos reales (DA-008), así que faltaba decir quién hace el gráfico de un algoritmo real.

**Decisión.**
1. MerLabCore calcula y el resultado llega **siempre en números** (JSON).
2. **Si la petición lo pide**, el servidor añade el gráfico Plotly: en **JSON** (datos y diseño), para que lo dibuje la aplicación cliente, o como **página HTML** lista para abrir. El servidor describe el gráfico; lo dibuja el navegador.
3. Pocos **tipos de gráfico comunes**, no uno por algoritmo: señal, espectro, puntos por grupos, real contra predicho, curva de error, matriz de confusión y mapa de calor. Cada paso por familia (E5–E31) indica qué tipos usa su algoritmo.
4. `plot` devuelve un gráfico Plotly de la señal (antes se había anotado una imagen de XChart).
5. Las **demos no cambian**: siguen en `/ml/examples`, con su gráfico original (E4.5). Las clases de XChart siguen teniendo su paso (E7.1).

**Pasos.** E2.3 (`plot`), E4.6 (cómo se pide), E4.11–E4.14 (gráficos comunes).

## DA-010 · El REST da números; el frontend dibuja

**Fecha:** 11.12.2026 · **Estado:** indicada por el usuario («la respuesta debe ser numérica»; las demos con XChart «las sacaríamos de la lista»). Sustituye a DA-009.

**Contexto.** DA-009 dejaba que el servidor preparase gráficos Plotly si se le pedían. Mezclaba dos trabajos: con un frontend que dibuja, el servidor no necesita hacerlo.

**Decisión.**
1. MerLabCore calcula y el REST devuelve **solo números** para los algoritmos reales y las operaciones RPN.
2. El **frontend** (FlowScope) dibuja con Plotly.js. El servidor no tiene código de gráficos.
3. El resultado trae **todos los números** necesarios para dibujar (E4.11).
4. **Demos:** las que crean una página Plotly la devuelven en la respuesta. Las que abren una ventana o el navegador en el servidor **no salen en `/ml/examples`**. Siguen en MerLabCore y se ejecutan en el IDE. Es la única excepción a DA-008, decidida por el usuario; sus algoritmos sí se ofrecen como algoritmos reales.
5. `plot` sigue siendo una operación del REST: devuelve el título y los valores de la señal.
6. XChart se queda como dependencia del servidor, sin abrir ventanas, porque hoy `RPNParser` no carga sin ella.
7. Ese acoplamiento y los demás puntos encontrados en MerLabCore se recogen en [ACOMODO_MERLABCORE.md](ACOMODO_MERLABCORE.md). Se arreglarán en MerLabCore más adelante, cuando el usuario lo pida.

**Pasos.** E2.3 y E5.14 (`plot`), E4.3 y E4.5 (demos), E4.6 (formato), E4.11 (números completos), E7.1 y E7.2. Los pasos E4.12–E4.14 de DA-009 desaparecen.

## DA-011 · Cómo se acomoda MerLabCore

**Fecha:** 11.12.2026 · **Estado:** aprobada por el usuario («de acuerdo a los 3 puntos»). **El trabajo no está empezado:** empieza cuando el usuario lo pida.

**Contexto.** Codex y Claude analizaron MerLabCore por separado y acordaron el mismo camino: [análisis de Codex](ACOMODO_MERLABCORE_CODEX_E3_E4_ANALYSIS.md) y [respuesta de Claude](ACOMODO_MERLABCORE_RESPUESTA_CLAUDE.md).

**Decisión.**
1. **Se conserva toda la API pública.** Lo viejo se marca `@Deprecated`; todavía no se mueve ningún paquete.
2. **Se añade un perfil solo de cálculo** (por ejemplo, `registerCalculation`). `registerGeneral` no cambia: sigue con las 41 operaciones, también `plot` y `save`.
3. **Primero los cambios compatibles.** Los módulos de Maven (`merlab-plot`, `merlab-examples`) se separan después de E4.

**Sigue pendiente de decidir.** Que `save` deje de esconder los errores cambia su comportamiento: se pregunta antes de la rama 2.

**Consecuencias.**
- StackFlowServer sigue con la `0.1.0-SNAPSHOT` y con E4, sin esperar. La rama de MerLabCore usa la `0.2.0-SNAPSHOT`, para no reemplazar ese jar.
- **11.12.2026, después de E4:** StackFlowServer pasa a la `0.2.0-SNAPSHOT` (`544904d`). La `0.1.0-SNAPSHOT` se conserva en `~/.m2` para poder volver.
- **11.12.2026, al cerrar E5:** pasa a la `0.3.0-SNAPSHOT` (`8ce33f3`). La `0.2.0-SNAPSHOT` también se conserva.
- **11.12.2026, al cerrar E6:** pasa a la `0.4.0-SNAPSHOT` (`a759000`). Las anteriores se conservan.
- **11.12.2026, entre E7 y E8:** pasa a la `0.5.0-SNAPSHOT` (`d279cda`).
- `new RPNParser()` seguirá registrando `plot` y `save`. Para calcular sin dibujo ni base de datos se usa el perfil nuevo con `new RPNParser(engine)`.
- `SignalView` y `SignalStore` van en la rama 2, no en la primera.

## DA-012 · Cómo se usa un algoritmo por REST

**Fecha:** 11.12.2026 · **Estado:** aprobada por el usuario («ROGER, los 4»).

**Contexto.** Faltaba fijar cómo se pide un algoritmo del catálogo y cómo vuelven los números (DA-008 punto 4, DA-010). El detalle, con ejemplos reales, está en [DISENO_ALGORITMOS](DISENO_ALGORITMOS.md).

**Decisión.**
1. **Formato:** `params` para crear el algoritmo y una lista `actions` con lo que debe hacer. La respuesta trae `results` y `state`. El campo `metrics` se retira.
2. **Curva de error:** con `errorEvery`, el servidor entrena por tramos y mide el error. Solo con los entrenadores en los que el resultado no cambia.
3. **Archivos:** los algoritmos solo leen y escriben en una carpeta, `stackflow.ml.filesDir`.
4. **Fórmulas:** las 7 clases que en Java reciben una función la recibirán escrita en RPN. Cada una se conecta en el paso de su familia.

**Pasos.** E4.7–E4.11; las fórmulas, en E5–E31.

## DA-013 · Qué puede alcanzar un algoritmo fuera de sus números

**Fecha:** 11.12.2026 · **Estado:** aplicada en E7 con los valores más seguros; se cambia en la configuración.

**Contexto.** Los cargadores de MerLabCore leen archivos, direcciones web y bases de datos. Por REST, eso lo pediría cualquiera con el rol ANALYST, desde dentro del servidor.

**Decisión.**
1. **Archivos:** solo en `stackflow.ml.filesDir` (ya estaba en DA-012).
2. **HTTP:** solo los servidores de `stackflow.ml.httpHosts`, separados por comas. De fábrica, el propio servidor.
3. **Base de datos:** la petición nunca da una dirección ni una contraseña; las pone el servidor. De fábrica usa la base de StackFlow, pero **solo tablas que empiezan por `ml_`**, para que nadie lea ni cambie las de StackFlow. Con `stackflow.ml.db.url`, `.user` y `.password` se usa otra base, con cualquier tabla.
4. **Señales:** `saveSignal` guarda en la base de StackFlow, a nombre de quien lanza el trabajo, igual que en E6.7.
5. **Modelos de lenguaje** (E16.7, 12.12.2026, aprobado por el usuario: «ROGER propuesta»): `loadModel` de `MiniLLMLoader` y de `LLMManager` aprende de un texto escrito en la petición, que empieza por `memory:`, o de un archivo de `stackflow.ml.filesDir`; cualquier otra ruta da error. `LlamaCppLoader` se rechaza hasta E16.8, donde se decide en qué máquina corre su modelo, porque el PC no ejecuta LLM.

6. **llama.cpp en el servidor** (E16.8, 12.12.2026, decidido por el usuario: «apagado»): `LlamaCppLoader` se conecta, pero solo funciona con `stackflow.ml.nativeModels=true`; de fábrica es `false`. Su modelo `.gguf` también tiene que estar en `stackflow.ml.filesDir`. Sus librerías nativas de MerLabCore existen solo para Windows, y en Windows no se ejecutan modelos. Para el usuario fue un primer ejemplo, anterior al RAG y al ajuste fino.
7. **Idea del usuario para más adelante** (12.12.2026, sin pasos todavía): los modelos se ejecutan en un Mac mini o en un PC Linux con NVIDIA. Si la REST corre en un Mac, puede tener modelos; si corre en Windows, se conecta a un Mac mini donde corren. ModelForge no ha empezado y su papel está por decidir.
8. **Modelo fundacional dentro de otro** (E30.2, 14.12.2026, decidido por el usuario: «Cargar al crear»): un `FoundationModelProcessor` escrito dentro de `params` (por ejemplo el `generator` de `RetrievalAugmentedProcessor`) acepta el campo `load`, y el motor llama a `load` al crearlo. `load`, como acción o como campo, sigue la regla del punto 5: `memory:` o un archivo de `stackflow.ml.filesDir`. Con `MiniLLMLoader` no se ejecuta ningún LLM real.

**Pasos.** E7.5–E7.8; el punto 5, E16.7; el punto 6, E16.8.

## DA-014 · Importar HDF5 e imágenes (spike F3.4)

Aprobado por el usuario («ROGER propuesta», 14.12.2026).

1. **HDF5** se lee con `HDF5DataLoader` de MerLabCore, sin reescribirlo, a través de `MerLabCorePort.loadHdf5`. Opciones
   `inputs` y `targets` (rutas dentro del archivo, por defecto `/inputs` y `/targets`). Como señal: una columna de
   `inputs`, opción `column` (0 por defecto). MerLabCore solo entiende tablas de `double`: otro tipo da 422.
2. **Imágenes**: MerLabCore no trae lector de imágenes, así que se leen en Java puro con `javax.imageio` (PNG, JPEG, BMP,
   GIF). Resultan una señal con los grises de 0 a 1, fila a fila; `width` y `height` en meta. Opción `channel`
   (`gray` por defecto, `red`, `green`, `blue`).

## DA-015 · Flujo de trabajo: proyecto, workspace, escenario y use case

**Fecha:** 15.12.2026 · **Estado:** aprobada por el usuario («si correcto escribe»).

**Contexto.** El diseño de FlowScope (M00 V004) define qué es cada cosa. El REST tenía previstos pipelines y escenarios sueltos, pero no workspaces ni use cases de MerLabCore.

**Qué es cada cosa**

| Concepto | Qué guarda | Puede estar incompleto |
|---|---|---|
| Project | el programa: el `/projects` que ya existe, con **un solo pipeline** dentro | sí, sin pipeline o con él vacío |
| Workspace | qué objeto está abierto y cómo se ve la pantalla | sí, sin datos |
| Scenario | datos, configuración y, si se quiere, el proyecto que se ejecuta | sí, sin proyecto |
| Use Case | el problema que se resuelve: referencias a proyectos y escenarios, y operaciones propias | sí |

Workspace, Scenario y Use Case **apuntan** a otros objetos; no son sus dueños.

**Decisiones del usuario**
1. Un proyecto tiene **un solo pipeline**, con versiones.
2. El escenario guarda sus datos como **referencia**, no como copia. Cada ejecución guarda una huella de los datos, para avisar si cambiaron.
3. El escenario guarda una **versión fija** del pipeline; al ejecutarlo se puede elegir «la última».
4. Un miembro del proyecto puede **ver y ejecutar**: ve el pipeline y los escenarios, los ejecuta, crea escenarios propios y usa, sin cambiarlos, los datos de los escenarios del proyecto. El pipeline solo lo cambian el dueño y un ADMIN.
5. Los use cases al principio **solo se guardan**. Su ejecución, empezando por el orden de sus partes, se diseña en GSM9.

**Consecuencias**
- Módulos nuevos: `stackflow-pipeline` (motor) y `stackflow-scenario` (escenarios, workspaces y use cases). Entidades y DAOs siguen en `stackflow-storage`; los endpoints, en `stackflow-adapter-jakarta`.
- GSM sustituye a G1, G2 y G4. Las rutas `/pipelines`, previstas y nunca hechas, pasan a `/projects/{id}/pipeline`.
- `/usecases` es de MerLabCore; `/rag/usecases` sigue siendo de Pegasus.
- Agent y MCP Server son tipos para el futuro.

## DA-016 · Cómo se ejecuta un use case

**Fecha:** 15.12.2026 · **Estado:** las cuatro reglas, decididas por el usuario en GSM9. Completa el punto 5 de DA-015.

**Decisiones del usuario**
1. **Orden:** las partes se ejecutan **una tras otra**, en una sola lista. Un grafo se puede añadir más adelante sin romper lo guardado.
2. **Resultados:** un proyecto o una operación puede usar el resultado de una parte anterior, por su nombre. Un **escenario no**: usa siempre sus propios datos, para que se pueda repetir igual.
3. **Operaciones propias:** lo que el servidor ya sabe hacer: RPN, algoritmos de MerLabCore, guardar y comparar. Un texto libre se guarda como idea, pero no se ejecuta.
4. **Si una parte falla, se para.** Lo calculado se conserva, las siguientes quedan omitidas y se ve cuál falló y por qué.

**Detalle:** `DISENO_GSM.md` §7.

## DA-017 · Datos largos por partes

**Fecha:** 15.12.2026 · **Estado:** decidido por el usuario en G3.

1. **Si una parte falla, se para todo.** El job dice qué parte fue, y no se guarda nada.
2. **`overlap`:** un campo opcional dice cuántos valores se repiten entre partes; al unir no salen dos veces.
3. **Lo que se sabe que necesita la señal entera se rechaza** (400, con el paso), por ejemplo `norm` y `fft`. El resto se puede usar y la documentación avisa.
4. **`SAVE` solo va al final** y guarda una vez el resultado unido.

**Detalle:** `DISENO_GSM.md` §6. `runBatch` de los diseños anteriores es el job `ML_PIPELINE` con `batch`.

## DA-018 · Archivo de versiones

**Fecha:** 15.12.2026 · **Estado:** decidido por el usuario en G5. Cambia el plan anterior a GSM (pipelines, escenarios y resultados).

1. **Qué se archiva:** escenarios y use cases. Un pipeline ya tiene versiones propias, y los resultados ya quedan en las ejecuciones y los jobs; no se guardan dos veces.
2. **Cuándo:** antes de cada cambio que cambia algo. Volver atrás también guarda el estado anterior.
3. **Cuánto:** las últimas **50** versiones de cada objeto, sin fecha límite (`stackflow.archive.maxVersions`).
4. **Al borrar** un escenario o un use case se borran también sus versiones.

En `ArchiveDTO` y `RollbackDTO` desaparecen `expiresAt`, `restorable` y `newVersion`, que ya no hacen falta.

## DA-019 · Streams

**Fecha:** 16.12.2026 · **Estado:** decidido por el usuario en I1. Adapta el diseño de streams (A7) a los proyectos (DA-015) y a Quarkus (DA-006).

1. **Qué ejecuta:** el pipeline de un proyecto. El stream guarda `projectId`, `pipelineVersion` (sin ella, la que está en uso al guardarlo) y su propia `config`. Sustituyen a `pipelineId`.
2. **Memoria llena:** se quitan los puntos más viejos y el stream cuenta cuántos se perdieron (`droppedPoints`).
3. **Al reiniciar el servidor:** los streams en marcha siguen solos, con una ventana vacía. Los puntos que esperaban en memoria se pierden.
4. **Varios números por punto:** cada uno forma su propia señal en el stack, en el mismo orden; la última queda arriba.

Además, como traducción: la fuente `JMS` se llama `MESSAGING`; los resultados de las ventanas están en `stream_results`; un stream se borra con su proyecto. Un fallo en una ventana no para el stream (A7).

**Fuente en vivo:** I4.2 ya prevé JForex; al llegar allí se une con UC1.

## DA-020 · Alertas

**Fecha:** 16.12.2026 · **Estado:** decidido por el usuario en I3.

1. **Qué vigila una regla:** una métrica del resultado de un stream, o `output`: el último número de lo que queda arriba en la pila (una media, el último precio previsto).
2. **Qué hace además de avisar**, todo opcional y combinable:
   - dar una señal: `BUY`, `SELL` o `REVIEW`. Es solo un aviso; **el servidor nunca envía una orden**;
   - ejecutar un escenario guardado;
   - ejecutar un caso de uso guardado.
3. El escenario y el caso de uso se ejecutan con los datos que ya tienen, no con la ventana, y con los permisos de quien creó la regla.

Como traducción: las reglas sobre valores del servidor (sin `streamId`) llegan con el grupo K; hasta entonces dan 400.

## DA-021 · Fuentes en vivo

**Fecha:** 16.12.2026 · **Estado:** decidido por el usuario en I4.2.

| `sourceType` | Qué da | Cuenta |
|---|---|---|
| `FILE` | un CSV guardado en `/files`, enviado como si fuera en vivo; sirve con el mercado cerrado | no |
| `KRAKEN` | precios de compra y venta de Kraken: EUR/USD, otras divisas y criptomonedas | no |
| `BINANCE` | precios de compra y venta de Binance: criptomonedas y EUR/USDT | no |

1. El servidor solo lee precios públicos. No envía datos del usuario ni órdenes.
2. Solo se conecta a internet si hay un stream en marcha con esa fuente.
3. El precio de Kraken o Binance es el de ese mercado; no es exactamente el de Dukascopy.
4. El SDK de Dukascopy no entra en el servidor. Los precios de `merlab-trading` llegan por `POST /streams/{id}/events` con una API key (UC1.1): uno por minuto, no hace falta una conexión abierta.
5. Kafka y RabbitMQ no se necesitan ahora.

## DA-022 · Modelos entrenados de MerLabCore

**Fecha:** 16.12.2026 · **Estado:** decidido por el usuario en H2.1.

MerLabCore no puede guardar ni leer un modelo entrenado. Pero si se repite el entrenamiento con los mismos datos, el resultado es igual.

1. **Se guarda la receta**, no lo aprendido: un archivo JSON con el algoritmo, sus opciones, las acciones de entrenamiento con sus datos, y cómo se predice. Es un archivo del modelo (`format` = `recipe`), uno por versión.
2. **El modelo entrenado queda en memoria**, con un límite (`stackflow.ml.modelCacheBytes`). Si no está, por ejemplo después de reiniciar, se entrena otra vez con la receta.
3. **`POST /models/{id}/train` también entrena los modelos `MERLABCORE` en este servidor.** Es solo para modelos pequeños; los grandes van a ModelForge, en el Mac mini.
4. **ONNX queda para más adelante:** MerLabCore debe aprender a guardar y leer modelos en ese formato (`ACOMODO_MERLABCORE.md` §13). Entonces se añade, sin quitar la receta.

Dentro de la receta se escribe como en un paso `ALGORITHM` de un pipeline: `"$stack"` son los datos de entrenamiento, o la entrada al predecir; `"$stack.inputs"` y `"$stack.targets"` son las dos tablas de un dataset.

## DA-023 · ModelForge empieza con una lista de modelos

**Fecha:** 16.12.2026 · **Estado:** decidido por el usuario en H3.2. Detalle en [MODELFORGE_API.md](MODELFORGE_API.md).

1. **ModelForge es el taller en Python del Mac mini.** Todavía no existe un programa que junte los modelos.
2. **Al principio solo informa:** una ficha por modelo, y una API que las muestra. No entrena ni ejecuta nada por HTTP.
3. **El servidor añade `GET /modelforge/models`**, que no estaba en el diseño, junto a `GET /modelforge/status`.
4. **Entrenar por API no se quita.** Pasa a H4 y espera hasta que el Mac mini tenga un entrenamiento que se repita solo.
5. MerLabCore no depende de ModelForge. Los LLM los usa el RAG.
6. **La lista incluye los modelos de Ollama** (usuario, 17.12.2026, H3.5). El programa corre en Archi, y el módulo del servidor se compila siempre: sin dirección, ModelForge cuenta como no instalado.

---

## DA-024 · Un solo REST con Pegasus dentro, y UseCase Factory en dos tandas

**Fecha:** 16.12.2026 · **Estado:** decidido por el usuario antes de J1 («el plan inicial es el que quiero», «empieza todo lo que puedas»).

1. **Un solo REST.** Pegasus sigue entrando como JAR en este servidor. No hay un segundo REST, y Pegasus no se reescribe ni se cambia: aquí solo se hacen los endpoints.
2. El documento `PegasusRAG_Standalone_API_Implementation_Handoff` (Obsidian) sirve como lista de funciones, no como plan.
3. **Dos tandas.** J1–J6 como estaban: preguntas, casos de uso, logs, indexado y el puente a MerLabCore. Nuevos J7–J11: documentos, publicar y borrar, recetas, scripts, herramientas, imagen y audio.
4. **UserFactory no se puede llamar desde fuera de su paquete**, pero `MiniServerRunner` y `DevAppRuntimeFactory` son públicos. Se arrancan dentro de este proceso, en un puerto interno de `localhost`, y el adaptador los llama. **Comprobado en J2: funciona**, con las 70 y pico use cases de la librería. Por eso `PegasusEngine` sustituye a las clases `PegasusRuntimeProducer`, `FlowUseCaseExecutor` y `RagUseCaseDispatcher` del diseño: el reparto por caso de uso ya lo hace Pegasus.
5. Los modelos corren en el Mac mini, y también Qdrant, PostgreSQL, Neo4j y MinIO (Docker). El servidor no valida ni repara respuestas: las entrega.
6. Pegasus no tiene memoria de conversación en los casos normales. Los endpoints de conversaciones se quedan y lo dicen (`memoryConfigured=false`). Brain queda fuera de este plan.
7. **Configuración (J2.3).** `stackflow.pegasus.host` es el ordenador con los modelos y las bases de datos; sin él, Pegasus cuenta como no instalado. El servidor copia el perfil `local-ollama` de la librería con ese nombre en la carpeta `stackflow.pegasus.dir` (`data/pegasus`), que Pegasus lee primero con su propio mecanismo (`merlabrag.resourceRoot`). Las contraseñas van en `config/local-secrets.properties` de esa carpeta, fuera de git y sin que nuestro código las lea.
8. **Una pregunta cada vez**, como el MiniServer. Las listas y los logs no esperan.
9. **`orchestrationMode` (O1):** el MiniServer no lo recibe; el modo lo decide cada caso de uso. Si el cliente lo manda, 409 `CAPABILITY_NOT_SUPPORTED`.
10. **Indexar archivos (J4.4, decisión del usuario del 16.12.2026):** `POST /rag/indexing` hace de una vez lo que hace UserFactory: analizar, guardar en MinIO, indexar y publicar. `collection` es el id del caso de uso nuevo. J7 y J8 darán los mismos pasos por separado. No se escribe un indexador propio.
11. **Exportar (J5):** un dataset de este servidor solo tiene números. `JSON` necesita que la respuesta sea una tabla de números y `CSV` guarda los `score`; sin números, 422. Un archivo admite cualquier respuesta.
12. **Borradores (J7):** `POST /rag/factory/drafts` contesta directamente, sin job: analizar no usa modelos. Solo ADMIN, como indexar. `UseCaseFactoryPort` es un puerto aparte y usa el mismo motor que `PegasusRagPort`. Pegasus no lista ni borra borradores, así que el REST tampoco lo ofrece.
13. **Publicar (J8):** `POST /rag/factory/publications` es un job `RAG_INDEXING` con `draftId` en vez de `fileIds`; no hay un tipo de job nuevo. Borrar son tres pasos, como en Pegasus: ver qué se borra, desactivar con la `revision` vista y limpiar. El REST no los junta. Solo ADMIN.
14. **Recetas (J9):** las comprueba la propia librería (`DocumentComposeTemplate.validateAndEncode`), no el REST. Comprobar una receta que no vale es una respuesta normal (200, `valid=false`); publicarla es un 400.
15. **Scripts (J10):** corren en Docker en el ordenador del servidor, con las imágenes de Pegasus. El REST no ejecuta ni cambia scripts; solo ADMIN puede enviarlos.
16. **Archivos (J11):** Pegasus solo dice la ruta de un archivo en el texto de su respuesta. El servidor copia a `/files` únicamente los que están dentro de `target`, la carpeta donde escribe Pegasus; otra ruta que aparezca en una respuesta no se abre. En la respuesta queda solo el nombre del archivo.
17. **Imagen y sonido (J11.3):** `file:<id>` como pregunta. El archivo se presta a Pegasus mientras contesta y después se borra la copia. Solo valen archivos de quien pregunta, y una ruta del ordenador se rechaza.

---

## DA-025 · El monitor

**Fecha:** 17.12.2026 · **Estado:** detalles de K1 y K2, elegidos por el agente dentro del roadmap. El usuario puede cambiarlos.

1. **Cada parte cuenta lo suyo** (`MetricSource`, `ComponentSource`) y `MonitorServiceBean` lo junta. Si una parte falla, los números de las otras siguen saliendo.
2. **`/stackflow/q/metrics` pide el rol ADMIN**, con token o `X-API-Key`, como `GET /admin/metrics`. Quarkus lo dejaría abierto a toda la red.
3. **Una regla de alerta sin `streamId` vigila el servidor.** Solo ADMIN, y `metric` tiene que ser un nombre de `GET /admin/metrics`. El servidor mira cada 15 s (`stackflow.monitor.alertEvery`). No hay reglas puestas de fábrica: los tres ejemplos de Swagger son memoria, fallos y cola.
4. **Los logs en JSON** solo salen en producción (`%prod`). Al programar se sigue viendo texto.
5. La guía de eventos es `docs/v2/guides/EVENTS.md`, no `docs/v2/FLOWSCOPE.md`: describe lo que manda este servidor. Los documentos de FlowScope no entran en el repositorio.

---

## DA-026 · Plugins

**Fecha:** 17.12.2026 · **Estado:** detalles de L1, elegidos por el agente dentro del roadmap. El usuario puede cambiarlos.

1. **Registrar es aprobar.** Un ADMIN sube el jar con `POST /files` y lo registra con su SHA-256. El servidor guarda una copia y comprueba el SHA-256 en cada carga: otro archivo no se carga nunca.
2. **El aislamiento evita choques, no ataques.** Un plugin ve el JDK, `stackflow-plugin-api`, `stackflow-domain` y su propio jar; no ve las librerías del servidor. Pero su código tiene los mismos permisos que el servidor: solo se registra lo que es de confianza.
3. **Un plugin solo añade.** No puede cambiar una operación de MerLabCore ni un formato que ya existe.
4. **Si falla, lo dice y el servidor sigue:** estado `FAILED` con el motivo. En el siguiente arranque se intenta otra vez.
5. **Sus operaciones valen en todas partes donde vale una de MerLabCore:** stack, pipelines, escenarios y use cases. Cada vez se pregunta la lista, así que aparecen y desaparecen sin reiniciar.
6. **Los formatos de importación ya no son una lista cerrada en el contrato:** el servidor responde 400 con los que hay en ese momento.

---

## DA-027 · Operaciones del stack para los indicadores

**Fecha:** 17.12.2026 · **Estado:** decidido por el usuario en UC1.1.

1. **Mueven elementos:** `dup`, `swap`, `over`, `drop` y `rot`. Hacen falta en un stream, donde los precios no tienen nombre y se usan más de una vez.
2. **Calculan:** `abs`, `sqrt`, `shift` y `last`. MerLabCore no las tiene. Están en el REST (`StackWords`) hasta que existan allí (`ACOMODO_MERLABCORE.md` §14).
3. **`+ - * /` aceptan también un número** con una señal, o dos números. Sigue calculando MerLabCore: el número se repite como señal.
4. `shift` solo mira hacia atrás: con un precio del futuro, cualquier indicador parecería mejor de lo que es. La señal conserva su longitud; los primeros lugares repiten el primer valor.
5. `sqrt` de un número negativo es un error, salvo un resto diminuto de redondeo (hasta -1e-12), que cuenta como 0.
6. Valen donde vale una operación de MerLabCore: stack, pipelines, streams, escenarios y use cases. En `GET /operations` tienen `source` = `STACK`. Sus nombres ya no sirven para un valor de la configuración.

## DA-028 · Alertas en el momento del cruce

**Fecha:** 17.12.2026 · **Estado:** decidido por el usuario en UC1.4.

1. Dos condiciones nuevas: `CROSS_UP` avisa cuando el valor anterior no pasaba del límite y el nuevo sí; `CROSS_DOWN`, al revés. `GT`, `LT` y `RATE` siguen igual.
2. Un aviso por cruce, hacia arriba y hacia abajo: son dos reglas. Se leen en `GET /alerts`.
3. La primera ventana no tiene otra antes: no avisa. Si una ventana falla, tampoco hay con qué comparar.
4. Para el caso de uso sigue siendo un precio por minuto.

## DA-029 · Merlynix, primera versión

**Fecha:** 17.12.2026 · **Estado:** decidido por el usuario en N1.1. La gramática, aprobada en N1.2, con `for`, `while` y `break` (como mucho 10 000 vueltas).

El lenguaje se llama **Merlynix**, con archivos `.mlnx`. Sigue el estilo de la gramática de 2025 (`pipeline … end`) y da nombre a los resultados. La primera versión tiene funciones propias, condiciones, avisos, y modelos y algoritmos. Detalle: [MERLYNIX.md](MERLYNIX.md).
