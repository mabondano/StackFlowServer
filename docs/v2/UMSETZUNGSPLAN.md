# StackFlowServer v2: Umsetzungsplan

Registro de implementación. **Una entrada por micropaso terminado**, la más reciente al final. Las entradas son cortas: qué se hizo, qué clases intervinieron, cómo se verificó y qué sigue. Cada entrada termina con el siguiente paso y la espera de **ROGER**.

## Plantilla

```markdown
### [<ID>] <título corto> · <dd.mm.aaaa>
- **Agente:** Codex | Claude
- **Qué se hizo:** <1–3 frases>
- **Clases / archivos:** `<Clase1>`, `<Clase2>`, `<archivo>`
- **Verificación:** `<comando>` → OK (<n> tests)
- **Decisiones:** <solo si hubo; si no, "—">
- **Commit:** `<hash corto>`
- **Siguiente:** <ID> <título> → esperando ROGER
```

Para un **Spike**, "Qué se hizo" se sustituye por **Pregunta**, **Opciones** y **Decisión**.

---

## Registro

### [0.1.2] Rama v2 creada · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** rama `v2` creada desde `master` (`79d1e53`). Primero se usó una carpeta aparte; a petición del usuario se cerró el merge pendiente de `master` con un commit normal (`53ef018`), se quitó esa carpeta y `stackflow` cambió a la rama `v2`.
- **Clases / archivos:** carpeta `C:\merLab\projects\StackFlowServer\stackflow`
- **Verificación:** `git branch --show-current` → `v2`; `master` sigue con su merge pendiente.
- **Decisiones:** se trabaja en la misma carpeta `stackflow`; en NetBeans se cambia de rama, no de proyecto.
- **Commit:** — (sin cambios de código)
- **Siguiente:** 0.5.1

### [0.5.1] Documentación de trabajo v2 · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** creados README, ROADMAP (14 grupos, 73 milestones, 275 micropasos), TRACKING (generado desde el roadmap) y este Umsetzungsplan. Copia canónica del diseño en `design/`, con los roles definitivos y el Anexo A (todos los módulos del diseño v1: streaming, plugins, schedules, archivo, modelos, BD externas, scripting…).
- **Clases / archivos:** `docs/v2/README.md`, `ROADMAP.md`, `TRACKING.md`, `UMSETZUNGSPLAN.md`, `design/DISENO_REST_UNIFICADO.md`, `design/DISENO_CLASES_REST.md`
- **Verificación:** IDs del TRACKING generados automáticamente desde el ROADMAP.
- **Decisiones:** roles `VIEWER`, `ANALYST`, `AUDITOR` y `ADMIN`; autenticación JWT + API key; proyecto multi-módulo; MerLabRAG opcional (perfil `rag`).
- **Commit:** — (pendiente, paso 0.5.3)
- **Siguiente:** 0.5.2

### [0.5.2] Instrucciones para agentes · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** `AGENTS.md` (Codex) y `CLAUDE.md` (Claude) en la raíz, con el protocolo ROGER y las reglas.
- **Clases / archivos:** `AGENTS.md`, `CLAUDE.md`
- **Verificación:** —
- **Decisiones:** —
- **Commit:** — (pendiente, paso 0.5.3)
- **Siguiente:** 0.5.3

### [0.5.3] Primer commit de la documentación · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** commit local en `v2` de `docs/v2/`, `AGENTS.md` y `CLAUDE.md`, aprobado por el usuario. Sin push.
- **Clases / archivos:** `docs/v2/**`, `AGENTS.md`, `CLAUDE.md`
- **Verificación:** `git log -1` en `v2`
- **Decisiones:** —
- **Commit:** el commit `[0.5.3]` de la rama `v2`
- **Siguiente:** 0.1.1 Crear el tag `v1-legacy` (👤) → esperando ROGER

### [Decisión DA-001] Estilo del núcleo: Opción C · 15.10.2026
- **Agente:** Claude
- **Pregunta:** ¿EJB en todo (A), núcleo Java puro + cableado CDI (B) o mixta (C)?
- **Opciones:** A (simple y conocida, sin tests rápidos del motor), B (independiente del framework, con el doble de clases), C (EJB en servicios, Java puro en el motor).
- **Decisión:** **C** (ROGER C del usuario). Detalle en `design/DECISIONES.md`. Notas para un posible host Spring futuro en `design/FUTURO_SPRING.md`; sus reglas R2–R8 están pendientes de ROGER.
- **Clases / archivos:** `docs/v2/design/DECISIONES.md`, `docs/v2/design/FUTURO_SPRING.md`
- **Commit:** `[DA-001]` (aprobado con ROGER)
- **Siguiente:** Revisión 2 del diseño y del roadmap (nombres v1/Obsidian, módulos, RAG separado, ModelForge remoto, Merlynix al final) → esperando ROGER

### [0.5.4] Revisión 2 del diseño y del roadmap · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** revisión aprobada con ROGER tras leer las notas de Obsidian. Nuevo `design/DISENO_REVISION_2.md` (alcance S1–S11, módulos de Obsidian, nombres v1, motor RPN de MerLabCore reutilizado, registry, archivos WAV/imagen/CSV/OHLCV, Orchestrator/Worker con EJB, motores opcionales Pegasus y ModelForge remoto, RAG separado con exportación al stack, audio y trading). ROADMAP reescrito: 16 grupos (0, A–G, U, I, H, J, K, L, M, N), 68 milestones y 265 micropasos; TRACKING regenerado. README y AGENTS actualizados (perfiles `pegasus` y `modelforge`, precedencia del diseño, DA-001).
- **Clases / archivos:** `docs/v2/design/DISENO_REVISION_2.md`, `docs/v2/ROADMAP.md`, `docs/v2/TRACKING.md`, `docs/v2/README.md`, `AGENTS.md`
- **Verificación:** tablas validadas; diagramas Mermaid y PlantUML validados.
- **Decisiones:** sin Spring en v2; ModelForge solo remoto; Merlynix en el grupo N (después de 2.0); operaciones que falten en MerLabCore las añade el usuario fuera de este roadmap.
- **Commit:** `[0.5.4]`
- **Siguiente:** 0.1.1 Crear el tag `v1-legacy` (👤) → esperando ROGER

### [Decisión DA-002] Reglas de código R1–R8 · 15.10.2026
- **Agente:** Claude
- **Pregunta:** ¿se adoptan las reglas de FUTURO_SPRING §4 para que un futuro host Spring salga barato?
- **Decisión:** sí (ROGER del usuario). Obligatorias en todos los micropasos. R1, R3, R4 y R7 se comprueban con ArchUnit (paso 0.4.1); R5 con la base de ITs (0.4.3).
- **Clases / archivos:** `design/DECISIONES.md`, `design/FUTURO_SPRING.md`, `ROADMAP.md`, `README.md`, `AGENTS.md`
- **Commit:** `[DA-002]`
- **Siguiente:** 0.1.1 Crear el tag `v1-legacy` (👤) → esperando ROGER


### [0.1.1] Tag v1-legacy · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** tag anotado `v1-legacy` sobre el último commit de `master` (`53ef018`, "Merge origin/main"), que marca el StackFlowServer v1 (3 capas, Jakarta EE) antes de la reescritura. Solo local: el push del tag espera aprobación del usuario.
- **Clases / archivos:** git (`refs/tags/v1-legacy`)
- **Verificación:** `git log --oneline -1 v1-legacy` → `53ef018 Merge origin/main`
- **Decisiones:** —
- **Commit:** `[0.1.1]` (solo documentación; el tag no cambia archivos)
- **Siguiente:** 0.1.3 Retirar el código v1 de la rama v2 → esperando ROGER

### [0.1.1] Nota: tag subido · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** a petición del usuario, `git push origin v1-legacy`. Solo el tag; `master` y `v2` siguen sin push.
- **Decisiones:** Git Bash falla con "SSL certificate problem" usando OpenSSL; el push funcionó con `-c http.sslBackend=schannel` (almacén de certificados de Windows). No se cambió la configuración global de git.

### [0.1.3] Retirar el código v1 de la rama v2 · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** documentación v1 movida a `docs/v1/` (`API.md`, `DATABASE_SCHEMA.md`, `SETUP_GUIDE.md`, `Setup Guide.docx`, `sqlscript_stackflowdb.sql`, `postman/`). Borrados en `v2`: `src/` (todo el código v1), `class_list.txt`, `pom.xml` v1 y `nb-configuration.xml` v1 (en 0.3.1 se crea uno nuevo en `stackflow-host-wildfly`). El v1 sigue intacto en `master` y en el tag `v1-legacy`.
- **Clases / archivos:** `docs/v1/**`; borrados `src/**`, `class_list.txt`, `pom.xml`, `nb-configuration.xml`
- **Verificación:** no queda `src/` en la raíz; `git status` → 181 borrados y 6 movidos. (No hay build hasta 0.2.)
- **Decisiones:** la carpeta `Neuer Ordner` (vacía y fuera de git) se deja como está; `target/` se trata en 0.1.4.
- **Commit:** `[0.1.3]`
- **Siguiente:** 0.1.4 `.gitignore` y sacar `target/` del índice → esperando ROGER

### [Decisión DA-003] Sin pendientes: cada ROGER cierra el paso con push · 15.10.2026
- **Agente:** Claude
- **Pregunta:** el usuario se pierde si un paso termina con "pendiente de aprobación".
- **Decisión:** cada micropaso termina cerrado del todo: commit **y push de `v2`** (`git -c http.sslBackend=schannel push origin v2`, solo fast-forward). Lo que no se pueda terminar queda `Bloqueado`. Actualizados README, AGENTS y DECISIONES.
- **Commit:** `[0.1.4]` (junto con el paso)

### [0.1.4] .gitignore y target/ fuera de git · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** `.gitignore` nuevo (`target/`, NetBeans privado, `*.class`, logs, IDEs, `*.local.properties`, `.env`). `git rm -r --cached target`: estaban versionados 4 archivos de `target/`. La carpeta sigue en disco, ahora ignorada.
- **Clases / archivos:** `.gitignore`
- **Verificación:** `git ls-files target` → 0
- **Decisiones:** también se sube `master` (fast-forward hasta `53ef018`, el merge ya hecho) para que el tag `v1-legacy` apunte a un commit de una rama remota.
- **Commit:** `[0.1.4]`, con push de `v2` y `master`
- **Siguiente:** 0.1.5 README v2 provisional → esperando ROGER

### [0.1.5] README v2 provisional · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** README reescrito para v2 (en inglés, como el código): qué es StackFlowServer (runtime de MerLabCore; audio y trading), motores opcionales (PegasusRAG, ModelForge, Merlynix), estado (v2 en reconstrucción, v1 en `master` + `v1-legacy`), cómo compilar y enlaces a `docs/v2/` y `docs/v1/`. Licencia Apache 2.0 (`LICENSE.txt`).
- **Clases / archivos:** `README.md`
- **Verificación:** enlaces relativos comprobados (existen `docs/v2/README.md`, `docs/v1/`, `LICENSE.txt`).
- **Decisiones:** —
- **Commit:** `[0.1.5]`, con push de `v2`
- **Siguiente:** 0.2.1 POM padre `stackflow-parent` → esperando ROGER (milestone 0.1 terminado)

### [0.2.1] POM padre stackflow-parent · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** `pom.xml` padre `com.merlab:stackflow-parent:2.0.0-SNAPSHOT` (`pom`): Java 17 (`release`), UTF-8; `dependencyManagement` (jakartaee-api 10.0.0 provided, junit-bom 5.11.4, mockito 5.14.2, archunit 1.3.0); `pluginManagement` (compiler 3.13.0, surefire 3.5.3 con `*Test`, failsafe 3.5.3 con `*IT`, war 3.4.0, enforcer 3.5.0); enforcer activo: Java ≥ 17 y Maven ≥ 3.9. Comentario con la regla 0.2.6 (módulos bajo demanda).
- **Clases / archivos:** `pom.xml`
- **Verificación:** `mvn -q validate` → OK (con el almacén de certificados de Windows, ver Decisiones).
- **Decisiones:** Maven, igual que Git, falla en este PC con "PKIX path building failed" (algo intercepta TLS). Solución sin tocar el sistema ni el repo: `MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` en cada comando (documentado en AGENTS.md). Para NetBeans se añade esa opción en el paso 0.3.1. Maven corre con JDK 23 y compila con `--release 17`.
- **Commit:** `[0.2.1]`, con push de `v2`
- **Siguiente:** 0.2.2 Módulos `stackflow-domain`, `stackflow-ports` y `stackflow-api-contract` → esperando ROGER

### [Entorno] Certificados de Git y Maven resueltos de forma permanente · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** con permiso del usuario: variable de usuario `MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` y `git config --global http.sslBackend schannel`. Las dos herramientas usan ahora el almacén de certificados de Windows. Maven de referencia: `C:\apache-maven-3.9.16`.
- **Verificación:** Maven 3.9.16 descarga `mockito-core` y `mvn -q validate` pasa sin opciones extra; `git fetch` funciona sin `-c`.
- **Decisiones:** nada se guarda en el repo (`.mvn/jvm.config` rompería macOS/Linux). En NetBeans solo hay que elegir Maven Home 3.9.16 (paso 0.3.1).
- **Commit:** `[env]`, con push de `v2`
- **Siguiente:** 0.2.2 Módulos `stackflow-domain`, `stackflow-ports` y `stackflow-api-contract` → esperando ROGER


### [0.2.2] Módulos domain, ports y api-contract · 15.10.2026
- **Agente:** Claude
- **Qué se hizo:** tres módulos jar con su `package-info.java` (cabecera Apache 2.0): `stackflow-domain` (`com.merlab.stackflow.domain`, Java puro), `stackflow-ports` (`com.merlab.stackflow.ports`, Java puro, depende de domain) y `stackflow-api-contract` (`com.merlab.stackflow.contract`, solo `jakarta.validation`). El padre declara los módulos y gestiona `jakarta.validation-api` 3.0.2 (`provided`, la de Jakarta EE 10).
- **Clases / archivos:** `pom.xml`, `stackflow-domain/**`, `stackflow-ports/**`, `stackflow-api-contract/**`
- **Verificación:** `mvn clean verify` (Maven 3.9.16) → BUILD SUCCESS, 3 jars.
- **Decisiones:** paquete del contrato `com.merlab.stackflow.contract` (subpaquetes `contract.common`, `contract.job`… según el grupo A). Los perfiles `pegasus`/`modelforge` aún no existen (0.2.5), así que la verificación se hace sin `-P!…`.
- **Commit:** `[0.2.2]`, con push de `v2`
- **Siguiente:** 0.2.3 Módulo `stackflow-adapter-jakarta` → esperando ROGER

### [0.2.3] Módulo stackflow-adapter-jakarta · 16.10.2026
- **Agente:** Claude
- **Qué se hizo:** módulo jar `stackflow-adapter-jakarta` (`com.merlab.stackflow.adapter.jakarta`): depende de `api-contract`, `domain` y `jakarta.jakartaee-api` (provided). `META-INF/beans.xml` (CDI 4.0, `bean-discovery-mode="annotated"`) para que WildFly lo trate como bean archive dentro del WAR.
- **Clases / archivos:** `stackflow-adapter-jakarta/pom.xml`, `META-INF/beans.xml`, `package-info.java`; módulo añadido al padre
- **Verificación:** `mvn clean verify` → BUILD SUCCESS (4 módulos); el jar contiene `META-INF/beans.xml`.
- **Decisiones:** las dependencias de los módulos de aplicación (jobs, pipeline, security…) se añaden cuando existan.
- **Commit:** `[0.2.3]`, con push de `v2`
- **Siguiente:** 0.2.4 Módulo `stackflow-host-wildfly` (WAR) → esperando ROGER

### [0.2.4] Módulo stackflow-host-wildfly (WAR) · 16.10.2026
- **Agente:** Claude
- **Qué se hizo:** módulo `war` `stackflow-host-wildfly` (`com.merlab.stackflow.host`), `finalName` `stackflow`, depende de `adapter-jakarta`. `WEB-INF/jboss-web.xml` (context root `/stackflow`), `WEB-INF/beans.xml` (CDI 4.0, `annotated`), `index.html` mínimo, sin `web.xml` (`failOnMissingWebXml=false`).
- **Clases / archivos:** `stackflow-host-wildfly/pom.xml`, `src/main/webapp/WEB-INF/jboss-web.xml`, `WEB-INF/beans.xml`, `index.html`, `package-info.java`; módulo añadido al padre
- **Verificación:** `mvn clean verify` → BUILD SUCCESS (5 módulos + padre). `stackflow.war` (8 KB) contiene `jboss-web.xml`, `beans.xml`, `index.html` y en `WEB-INF/lib` los jars de adapter-jakarta, api-contract y domain. Las APIs de Jakarta (provided) no van dentro, como debe ser.
- **Decisiones:** `stackflow-ports` todavía no entra en el WAR (nadie lo usa aún); llegará con el primer adaptador (E1).
- **Commit:** `[0.2.4]`, con push de `v2`
- **Siguiente:** 0.2.5 Perfiles Maven `pegasus` y `modelforge` → esperando ROGER

### [0.2.5] Perfiles Maven pegasus y modelforge · 16.10.2026
- **Agente:** Claude
- **Qué se hizo:** perfiles en el POM padre, vacíos de momento (los módulos se añaden en J2.2 y H3.3). `pegasus` se activa solo si existe `~/.m2/repository/com/merlab/rag/merlab-rag/0.1.0-SNAPSHOT/merlab-rag-0.1.0-SNAPSHOT.jar`; `modelforge` nunca se activa por defecto (ModelForge es remoto).
- **Clases / archivos:** `pom.xml`
- **Verificación:** `help:active-profiles` → por defecto ninguno (merlab-rag no está instalado, así que el modo "solo MerLabCore" es el actual); `-Ppegasus` y `-Pmodelforge` los activan. `mvn -P!pegasus,!modelforge clean verify` y `mvn -Ppegasus,modelforge clean verify` → BUILD SUCCESS.
- **Decisiones:** la activación por fichero no admite propiedades del proyecto, así que la versión de merlab-rag va escrita en la ruta; si cambia, se actualiza ahí (está comentado en el POM).
- **Commit:** `[0.2.5]`, con push de `v2`
- **Siguiente:** 0.2.6 Regla de módulos bajo demanda en el POM padre → esperando ROGER

### [0.2.6] Regla de módulos bajo demanda · 16.10.2026
- **Agente:** Claude
- **Qué se hizo:** comentario en la cabecera del POM padre con la regla (un módulo entra en `<modules>` en el paso que lo necesita; nunca módulos vacíos) y una tabla con los 19 módulos de v2: paso de creación y estilo (DA-001). Los pasos se contrastaron con el ROADMAP (14 de 14 coinciden).
- **Clases / archivos:** `pom.xml`
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify` → BUILD SUCCESS. Primer intento fallido: una línea `----` dentro del comentario XML no es válida (`--` está prohibido en comentarios XML); se cambió por `====`.
- **Decisiones:** —
- **Commit:** `[0.2.6]`, con push de `v2`
- **Siguiente:** 0.3.1 👤 Abrir el proyecto en NetBeans → esperando ROGER (milestone 0.2 terminado)

### [0.3.1] Proyecto abierto en NetBeans · 16.10.2026
- **Agente:** Claude + usuario (👤)
- **Qué se hizo:** el usuario abrió `stackflow` (rama `v2`) en NetBeans con Maven 3.9.16: aparecen el padre "StackFlowServer [v2]" y los 5 módulos (Domain, Ports, API Contract, Adapter Jakarta, Host WildFly). *Clean and Build* desde NetBeans → BUILD SUCCESS (6,3 s). Claude añadió `stackflow-host-wildfly/nb-configuration.xml` con el hint de despliegue a WildFly (mismo valor que v1).
- **Clases / archivos:** `stackflow-host-wildfly/nb-configuration.xml`
- **Verificación:** captura del árbol de módulos y Reactor Summary de NetBeans (todo SUCCESS); NetBeans no creó otros archivos en el repo.
- **Decisiones:** el proyecto `test-1.0-SNAPSHOT` que también aparece en NetBeans es independiente (`StackFlowServer/note.txt`, fuera del repo) y no afecta.
- **Commit:** `[0.3.1]`, con push de `v2`
- **Siguiente:** 0.3.2 👤 Registrar WildFly 36 en NetBeans y elegir el perfil del servidor → esperando ROGER

### [0.3.2] Configuración de WildFly: microprofile en 8090 · 16.10.2026
- **Agente:** Claude
- **Qué se hizo:** el usuario aprobó la recomendación (DA-004). Script versionado `scripts/wildfly/http-port-8090.cli` (offline, idempotente) aplicado a `standalone-microprofile.xml` (copia previa en `standalone-microprofile.xml.before-stackflow-v2`). Prueba de arranque y apagado del servidor.
- **Clases / archivos:** `scripts/wildfly/http-port-8090.cli`, `design/DECISIONES.md` (DA-004), `ROADMAP.md`, `TRACKING.md`
- **Verificación:** WildFly 36 arranca con `-c standalone-microprofile.xml`; Undertow escucha en 127.0.0.1:8090; `/metrics` (9990) → 200. Servidor apagado al terminar.
- **Decisiones:** el registro del servidor en NetBeans pasa al paso 0.3.4 (junto con el primer despliegue desde NetBeans), para que 0.3.2 quede cerrado. El `stackflow.war` v1 que sigue en `deployments/` falla al arrancar (falta `StackflowDS`): es esperado y se resuelve en 0.3.3 y 0.3.4.
- **Incidencia:** el primer commit `4bf8974` salió incompleto (un script de edición falló a mitad); este segundo commit lo completa. No se reescribió historia.
- **Commit:** `4bf8974` + `[0.3.2] (completion)`, con push de `v2`
- **Siguiente:** 0.3.3 👤 DataSources `StackflowDS` y `StackflowTestDS` → esperando ROGER

### [0.3.3] DataSources StackflowDS y StackflowTestDS · 05.12.2026
- **Agente:** Claude + usuario (👤)
- **Qué se hizo:** el usuario hizo un dump de la base v1 y, en DBeaver (MariaDB 11.7, puerto 3307, como root), creó `stackflowdb_test` (la `stackflowdb` de v1 ya existía, con 28 tablas, y no se tocó) y el usuario `stackflow` para `localhost`, `127.0.0.1` y `::1` con permisos en las dos bases. Rellenó `scripts/wildfly/datasources.local.properties` (ignorado por git). Claude aplicó `scripts/wildfly/datasources.cli` a `standalone-microprofile.xml` (copia previa `standalone-microprofile.xml.before-0.3.3`): driver `mariadb` (módulo `org.mariadb`, conector 3.3.2) y los DataSources `java:/jdbc/StackflowDS` y `java:/jdbc/StackflowTestDS`.
- **Clases / archivos:** `scripts/wildfly/datasources.cli`, `scripts/db/create-databases.sql`, `scripts/wildfly/datasources.local.properties.example`
- **Verificación:** WildFly arranca (WFLYSRV0025) y enlaza los dos DataSources (WFLYJCA0001); `test-connection-in-pool` → `true` en `StackflowDS` y `StackflowTestDS`. Servidor apagado al terminar.
- **Decisiones:**
  - La contraseña queda en `standalone-microprofile.xml` (configuración local de WildFly, fuera del repo). Para un servidor que no sea de desarrollo, usar un credential store de Elytron (anotado para M2.3, revisión de seguridad).
  - Con el DataSource disponible, el `stackflow.war` **v1** antiguo de `deployments/` ya despliega en `/stackflow`. Lo sustituye el WAR nuevo en 0.3.4.
  - Pendiente de decidir **en C1** (no ahora): evolucionar la `stackflowdb` de v1 o renombrarla y empezar v2 con una base vacía.
- **Commit:** `[0.3.3]`, con push de `v2`
- **Siguiente:** 0.3.4 👤 Registrar WildFly en NetBeans y desplegar el WAR nuevo → esperando ROGER

### [0.3.4] WildFly registrado en NetBeans y primer despliegue v2 · 05.12.2026
- **Agente:** Claude + usuario (👤)
- **Qué se hizo:** Claude movió el `stackflow.war` v1 (carpeta y marcador `.deployed`) de `deployments/` a `C:\merLab\projects\StackFlowServer\wildfly-v1-deployment-backup\` (sin borrar). En NetBeans ya había un servidor registrado en la misma carpeta con `standalone-full.xml`; el usuario lo quitó y lo volvió a añadir con `standalone-microprofile.xml` (puerto 8090, administración 9990). Abrió el módulo Host WildFly como proyecto, comprobó *Properties → Run* (servidor WildFly, Jakarta EE 10 Web, context path `/stackflow`, Deploy on Save) y lo ejecutó con *Run*.
- **Clases / archivos:** ninguno en el repo (NetBeans no modificó archivos versionados)
- **Verificación:** `GET http://localhost:8090/stackflow/` → 200 con el `index.html` v2; `deployment-info` → `stackflow.war` OK; el despliegue contiene los jars `2.0.0-SNAPSHOT` (domain, api-contract, adapter-jakarta). Registro de NetBeans comprobado: `config_file = standalone-microprofile.xml`.
- **Decisiones:** para abrir las *Properties* de un módulo en NetBeans hay que abrirlo antes como proyecto (doble clic en *Modules*).
- **Commit:** `[0.3.4]`, con push de `v2`
- **Siguiente:** 0.3.5 Despliegue por Maven (`wildfly-maven-plugin`) y scripts `build.ps1`/`deploy.ps1` → esperando ROGER

### [0.3.5] Scripts build.ps1 y deploy.ps1 · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `scripts/build.ps1` (Maven 3.9.16 si existe, si no `mvn` del PATH o `STACKFLOW_MVN`; `-P!pegasus,!modelforge` por defecto, `-Profiles`, `-SkipTests`; toma `MAVEN_OPTS` del usuario si la consola es antigua) y `scripts/deploy.ps1` (build + copia espejo del WAR descomprimido a `deployments/stackflow.war` con robocopy + marcador `.dodeploy` + espera + comprobación de `http://localhost:8090/stackflow/`; si WildFly está parado, despliega al arrancar).
- **Clases / archivos:** `scripts/build.ps1`, `scripts/deploy.ps1`, `ROADMAP.md` (texto de 0.3.5)
- **Verificación:** con WildFly arrancado desde NetBeans: `scripts\deploy.ps1` → BUILD SUCCESS + `DEPLOY OK … 200`; el log de WildFly muestra `WFLYSRV0016: Replaced deployment "stackflow.war"`.
- **Decisiones:**
  - **No se usa `wildfly-maven-plugin`** (cambio respecto al texto original del roadmap): NetBeans despliega con el escáner de `deployments/`, y el plugin lo haría por la API de administración, creando un segundo despliegue con el mismo nombre y la misma ruta `/stackflow`. NetBeans y los scripts usan ahora el mismo mecanismo.
  - Primer intento: el script esperaba un `.deployed` con fecha nueva, pero WildFly conserva el marcador al sustituir un despliegue. Ahora espera a que desaparezca `.dodeploy`.
- **Commit:** `[0.3.5]`, con push de `v2`
- **Siguiente:** 0.4.1 Módulo `stackflow-architecture-tests` con las reglas ArchUnit → esperando ROGER (milestone 0.3 terminado)

### [0.4.1] Reglas de arquitectura con ArchUnit · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** módulo `stackflow-architecture-tests` (solo tests; depende en scope test de todos los módulos; el WAR publica sus clases como jar `classes` con `attachClasses`). `ArchitectureTest` con 8 reglas, cada una un `@Test` que llama a `rule.check(...)`:
  1. `domain`/`ports` sin `jakarta.*` ni `javax.*` (R1);
  2. `contract` solo usa `jakarta.validation` (R1);
  3. solo `adapter.merlabcore` usa `com.merlab.signals..`;
  4. solo `adapter.pegasus` usa `pegasus..`;
  5. solo `host` usa `adapter.jakarta`;
  6. adaptadores de motores sin `jakarta.ejb` (R3);
  7. solo `*DaoBean` usa `EntityManager` (R4);
  8. código puro sin JBoss Logging (R7).

  Las reglas sobre paquetes que aún no existen usan `allowEmptyShould(true)` y empiezan a vigilar en cuanto se crea el módulo.
- **Clases / archivos:** `stackflow-architecture-tests/pom.xml`, `ArchitectureTest.java`, `stackflow-host-wildfly/pom.xml` (`attachClasses`), `pom.xml` (módulo + dependencia `archunit`)
- **Verificación:** `mvn clean verify` → 8 tests, 0 fallos. Prueba negativa: una clase temporal con `EntityManager` en `adapter.jakarta` hizo fallar la regla 7 señalando la clase; se borró y el build volvió a verde.
- **Decisiones:**
  - Primer intento con `@AnalyzeClasses`/`@ArchTest`: Surefire no ejecutaba el motor de ArchUnit ("Tests run: 0", un falso verde). Se cambió a tests JUnit normales y a la dependencia `archunit` (núcleo) en lugar de `archunit-junit5`.
  - **Regla para agentes:** cada módulo nuevo se añade también como dependencia de test en `stackflow-architecture-tests` (comentado en su POM).
- **Commit:** `[0.4.1]`, con push de `v2`
- **Siguiente:** 0.4.2 Convención `*Test` / `*IT` → esperando ROGER

### [0.4.2] Convención *Test / *IT · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** perfil Maven `it` en el padre que activa `maven-failsafe-plugin` (`integration-test` + `verify`). Convención: `*Test` = unitarios sin servidor (surefire, siempre); `*IT` = integración con WildFly/MariaDB (failsafe, solo con `-Pit`). Escrita en el POM y en `AGENTS.md`, junto con dos reglas para agentes: añadir cada módulo nuevo a `stackflow-architecture-tests` y desconfiar de "Tests run: 0".
- **Clases / archivos:** `pom.xml` (perfil `it`), `AGENTS.md`
- **Verificación:** con un `ConventionProbeIT` temporal: `mvn -Pit verify` → 8 tests unitarios + 1 IT ejecutado; `mvn verify` → solo los 8 unitarios. Sondeo borrado.
- **Decisiones:** el primer intento en modo offline (`-o`) falló porque failsafe no estaba completo en `~/.m2`; online se descargó y funcionó.
- **Commit:** `[0.4.2]`, con push de `v2`
- **Siguiente:** 0.4.3 Base Arquillian + `AbstractStackflowIT` + `IndexIT` → esperando ROGER

### [0.4.3] Base de tests de integración (HTTP de caja negra) · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `AbstractStackflowIT` (cliente HTTP del JDK; URL base `stackflow.baseUrl`, por defecto `http://localhost:8090/stackflow`; comprueba al empezar que la app responde y, si no, **falla** con un mensaje claro en lugar de saltarse los tests) e `IndexIT` (la página de inicio responde 200 y muestra "StackFlowServer" y `/stackflow/api/v1`). JUnit en `host-wildfly` (test); propiedad `stackflow.baseUrl` en el padre y pasada a failsafe en el perfil `it`.
- **Clases / archivos:** `stackflow-host-wildfly/src/test/.../AbstractStackflowIT.java`, `IndexIT.java`, `stackflow-host-wildfly/pom.xml`, `pom.xml`, `ROADMAP.md` (texto de 0.4.3 y fila "Tests")
- **Verificación:** `mvn verify` → solo los 8 unitarios; `mvn -Pit verify` con WildFly arrancado → `IndexIT` 1/1 OK; `-Dstackflow.baseUrl=http://localhost:8099/nada` → FALLO con "StackFlowServer is not reachable at … deploy it first".
- **Decisiones:** **sin Arquillian** (cambio respecto al texto original del roadmap): Arquillian *managed* arranca su propio WildFly en los mismos puertos (8090/9990) y chocaría con el que se usa desde NetBeans; además R5 (aprobada) ya pide ITs HTTP de caja negra con URL configurable, que sirven igual para un futuro host Spring. Antes de `-Pit` la app debe estar desplegada.
- **Commit:** `[0.4.3]`, con push de `v2`
- **Siguiente:** 0.4.4 `.editorconfig` y cabecera de licencia → esperando ROGER

### [0.4.4] Estilo de código y cabecera de licencia · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `.editorconfig` (UTF-8, LF, 4 espacios, límite 120 en Java/XML; 2 espacios en YAML/JSON; CRLF en scripts de Windows; Markdown sin recortar espacios finales). Propiedades de NetBeans en el POM padre, heredadas por todos los módulos: cabecera de licencia `apache20` para archivos nuevos, 4 espacios, sin tabuladores, límite 120. Plantilla `docs/v2/LICENSE_HEADER.txt` (Apache 2.0, "Copyright 2026 Merly Abondano").
- **Clases / archivos:** `.editorconfig`, `pom.xml`, `docs/v2/LICENSE_HEADER.txt`
- **Verificación:** todos los `.java` versionados llevan la cabecera Apache; `help:evaluate netbeans.hint.license` → `apache20`; `mvn clean verify` en verde.
- **Decisiones:** los ajustes de NetBeans van como propiedades del POM padre (y no en un `nb-configuration.xml` por módulo) para que los hereden todos los módulos, también los futuros.
- **Commit:** `[0.4.4]`, con push de `v2`
- **Siguiente:** A0.1 Dependencias de test del contrato (grupo A, DTOs) → esperando ROGER (milestone 0.4 y **grupo 0** terminados)

### [Q0] Milestone nuevo: PoC Quarkus frente a WildFly · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** a petición de la usuaria, tras revisar el documento "MerLab_Architecture_Decision_Quarkus_JForex_2026-12-05" (ChatGPT): grupo **Q** con el milestone **Q0** (7 micropasos) entre los grupos A y B. Prueba corta y medida de Quarkus frente a WildFly, fuera del build principal, que termina en la decisión **DA-005** (solo con ROGER). Se hará después del trading T1 (`merlab-trading`). El grupo A (DTOs) es independiente del servidor y sigue sin cambios.
- **Clases / archivos:** `ROADMAP.md`, `TRACKING.md`, `README.md` (recuentos: 17 grupos, 69 milestones, 272 micropasos)
- **Decisiones:** de momento sigue WildFly (DA-004). El motor de trading va en un proyecto aparte, `merlab-trading` (repo privado propio, sesión propia), independiente del servidor elegido.
- **Commit:** `[Q0]`, con push de `v2`
- **Siguiente:** A0.1 Dependencias de test del contrato → en curso

### [A0.1] Dependencias de test del contrato · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-api-contract`, dependencias **solo de test** para probar los DTOs sin servidor: JUnit 5, Jackson `jackson-databind` 2.18.2 (la misma familia que usa RESTEasy en WildFly 36; serializa records sin módulo extra), Hibernate Validator 8.0.2.Final (implementación de Bean Validation 3.0, la de Jakarta EE 10) y Expressly 5.0.0 (Expression Language para los mensajes de validación). Versiones centralizadas en el POM padre.
- **Clases / archivos:** `pom.xml` (propiedades y `dependencyManagement`), `stackflow-api-contract/pom.xml`
- **Verificación:** `dependency:tree` → las cuatro en scope `test`; `mvn clean verify` en verde; ninguna aparece en el jar del contrato ni en `WEB-INF/lib` del WAR.
- **Decisiones:** las fechas de los DTOs viajan como `String` ISO-8601 (ROADMAP grupo A), así que no hace falta el módulo JSR-310 de Jackson.
- **Commit:** `[A0.1]`, con push de `v2`
- **Siguiente:** A0.2 Utilidades `JsonTestSupport` y `ValidationTestSupport` → esperando ROGER

### [A0.2] Utilidades de test para DTOs · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-api-contract/src/test/.../contract/support`:
  - `JsonTestSupport`: `toJson`, `fromJson`, `roundTrip` y `mapper()`. Configuración igual a la que tendrá el REST (B1.2): omite `null` y **rechaza propiedades desconocidas**, así que una errata en un DTO se detecta en el test.
  - `ValidationTestSupport`: `violations`, `violatedFields` (rutas ordenadas) y `assertValid` (falla mostrando las violaciones).
  - `SupportExampleTest`, con un `SampleDTO` de prueba: es el **patrón que seguirán todos los tests del grupo A**.
- **Clases / archivos:** `JsonTestSupport.java`, `ValidationTestSupport.java`, `SupportExampleTest.java`
- **Verificación:** `mvn clean verify` → `SupportExampleTest` 5/5 (round-trip, `null` omitido, propiedad desconocida rechazada, DTO válido, campos inválidos detectados) + ArchitectureTest 8/8.
- **Decisiones:** —
- **Commit:** `[A0.2]`, con push de `v2`
- **Siguiente:** A1.1 `ErrorDTO` y `ErrorDetailDTO` → esperando ROGER (milestone A0 terminado)

### [A1.1] ErrorDTO y ErrorDetailDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** primeros DTOs reales, en `com.merlab.stackflow.contract.common`:
  - `ErrorDTO(code, status, message, correlationId, details)`: `code` y `message` obligatorios, `status` entre 400 y 599, `correlationId` y `details` opcionales; los detalles se validan en cascada (`List<@Valid ErrorDetailDTO>`).
  - `ErrorDetailDTO(field, message)`: `field` puede ser `null` en errores que no son de un campo concreto.
- **Clases / archivos:** `ErrorDTO.java`, `ErrorDetailDTO.java`, `ErrorDTOTest.java`
- **Verificación:** `ErrorDTOTest` 7/7 (ida y vuelta, lectura del JSON documentado, opcionales omitidos, DTO completo válido, obligatorios, rango de status, validación en cascada) + SupportExampleTest 5/5 + ArchitectureTest 8/8.
- **Decisiones:** el DTO no normaliza `details` `null` a una lista vacía (los DTOs no llevan lógica): con `null` el campo no aparece en el JSON. Primer intento: el test esperaba la ruta `details[0].<list element>.message`, pero Hibernate Validator da `details[0].message`; se corrigió el test.
- **Commit:** `[A1.1]`, con push de `v2`
- **Siguiente:** A1.2 `HealthDTO` y `ComponentHealthDTO` → esperando ROGER

### [A1.2] HealthDTO y ComponentHealthDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.common`:
  - `HealthDTO(status, components)`: estado global `UP`, `DEGRADED` o `DOWN`; componentes validados en cascada.
  - `ComponentHealthDTO(name, status, detail)`: `name` obligatorio; estado `UP`, `DEGRADED`, `DOWN` o `NOT_INSTALLED`; `detail` opcional.

  `NOT_INSTALLED` solo existe a nivel de componente, porque un motor opcional no instalado no baja el estado global (CL §4.6).
- **Clases / archivos:** `HealthDTO.java`, `ComponentHealthDTO.java`, `HealthDTOTest.java`
- **Verificación:** `HealthDTOTest` 7/7 (ida y vuelta, JSON documentado, readiness sin Pegasus válido, liveness sin componentes, `NOT_INSTALLED` rechazado como global, estados desconocidos o en minúsculas rechazados, componente sin nombre) + ErrorDTOTest, SupportExampleTest y ArchitectureTest en verde.
- **Decisiones:** los estados viajan como `String` validado con `@Pattern` (convención del grupo A: enums como texto), en mayúsculas exactas.
- **Commit:** `[A1.2]`, con push de `v2`
- **Siguiente:** A1.3 `InfoDTO` → esperando ROGER

### [A1.3] InfoDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `InfoDTO(version, buildTime, engines, counts)` en `contract.common`, para `GET /info`:
  - `version` obligatoria;
  - `buildTime` opcional (texto ISO-8601);
  - `engines` es un mapa motor → estado (`UP`, `DEGRADED`, `DOWN`, `NOT_INSTALLED`) que FlowScope usará para ocultar lo que no esté instalado;
  - `counts` es un mapa de contadores no negativos (p. ej. `rpnOperations`, `algorithms`).

  Las claves y los valores de los mapas se validan con anotaciones en los tipos genéricos.
- **Clases / archivos:** `InfoDTO.java`, `InfoDTOTest.java`
- **Verificación:** `InfoDTOTest` 7/7 (ida y vuelta, JSON documentado, `buildTime` opcional, instalación actual válida, versión obligatoria, estado de motor desconocido rechazado, contador negativo rechazado); el resto de tests en verde.
- **Decisiones:** mapas en lugar de campos fijos por motor, para que añadir un motor (por ejemplo Merlynix) no cambie el contrato.
- **Commit:** `[A1.3]`, con push de `v2`
- **Siguiente:** A1.4 `PageDTO<T>` y límites de paginación → esperando ROGER

### [A1.4] PageDTO y PageRequestParams · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.common`:
  - `PageDTO<T>(items, total, offset, limit)`: página genérica de cualquier lista; `items` obligatorio y validado en cascada; `total` y `offset` ≥ 0; `limit` entre 1 y 500.
  - `PageRequestParams(offset, limit)` con las constantes `DEFAULT_OFFSET=0`, `DEFAULT_LIMIT=50` y `MAX_LIMIT=500` (límite de memoria del diseño v1).

  `JsonTestSupport` amplía su soporte con `fromJson`/`roundTrip` para tipos genéricos (`TypeReference`).
- **Clases / archivos:** `PageDTO.java`, `PageRequestParams.java`, `PageDTOTest.java`, `JsonTestSupport.java`
- **Verificación:** `PageDTOTest` 7/7 (ida y vuelta con tipo genérico, JSON documentado, página y página vacía válidas, elementos validados, `items` obligatorio, límites 1…500 y offset ≥ 0, mismo máximo en la respuesta); los 41 tests en verde.
- **Decisiones:** `PageRequestParams` no lleva `@QueryParam` (sería JAX-RS en el contrato, prohibido por R1): los resources leerán `?offset=&limit=`, aplicarán los valores por defecto y validarán.
- **Commit:** `[A1.4]`, con push de `v2`
- **Siguiente:** A1.5 `ApiPaths` (constantes de todas las rutas) → esperando ROGER

### [A1.5] ApiPaths · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `ApiPaths` en `contract.common` reúne todas las rutas del diseño (DISENO_REST_UNIFICADO §5 y Anexo A.3, DISENO_REVISION_2 §12, DISENO_CLASES_REST §3.9):
  - `CONTEXT_ROOT="/stackflow"` y `API_BASE="/api/v1"`;
  - una clase anidada por área (Health, Info, Auth, ApiKeys, Users, Projects, Admin, History, Jobs, Schedules, Operations, Stack, Ml, Files, Signals, SignalGroups, Datasets, DbConnections, Pipelines, Scenarios, Archives, Models, ModelForge, Streams, AlertRules, Alerts, Rag); en cada una, `RESOURCE` es la ruta del resource y las demás constantes son subrutas de sus métodos;
  - `Params` con los nombres de los parámetros de ruta y `WebSockets` (relativos a la raíz de contexto).
- **Clases / archivos:** `ApiPaths.java`, `ApiPathsTest.java`
- **Verificación:** `ApiPathsTest` 5/5 (todas las rutas bien formadas, cada `{param}` declarado en `Params`, ninguna colisión de rutas sin contar nombres de parámetros, bases `/stackflow` y `/api/v1`, rutas clave del diseño presentes); los 46 tests en verde.
- **Decisiones:** `/stack/operations` se sustituye por `/operations` (registro único); las rutas de miniserver y `/scripts` no entran: pasan a Merlynix (grupo N).
- **Commit:** `[A1.5]`, con push de `v2`. Cierra el milestone A1.
- **Siguiente:** A2.1 `LoginDTO`, `TokenDTO`, `MeDTO` → esperando ROGER

### [A2.1] LoginDTO, TokenDTO, MeDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.auth`:
  - `Roles`: constantes `VIEWER`, `ANALYST`, `AUDITOR`, `ADMIN` (Anexo A.5) y `PATTERN` para validar roles como texto;
  - `LoginDTO(username, password)`: obligatorios, máximos 100/200; `toString()` oculta la contraseña;
  - `TokenDTO(token, expiresAt, roles)`: JWT, caducidad ISO-8601 y al menos un rol válido; `toString()` solo muestra el inicio del token;
  - `MeDTO(id, username, email, roles)`: id > 0, email válido (≤ 150, como `users.email` de v1), al menos un rol válido.
- **Clases / archivos:** `Roles.java`, `LoginDTO.java`, `TokenDTO.java`, `MeDTO.java`, `LoginDTOTest.java`, `TokenDTOTest.java`, `MeDTOTest.java`
- **Verificación:** 6/6 en cada test (JSON documentado, ida y vuelta, obligatorios, límites, roles desconocidos o provisionales como `USER` rechazados, secretos fuera de `toString`); los 64 tests en verde.
- **Decisiones:**
  - la regla «contraseña ≥ 10» es de `UserCreateDTO` (A2.3), no del login: una contraseña incorrecta en el login es un 401, no un error de validación;
  - los records con secretos sobrescriben `toString()` para que nunca acaben en un log;
  - `Roles` se reutilizará en `UserDTO` y `RoleAssignmentDTO` (A2.3).
- **Commit:** `[A2.1]`, con push de `v2`
- **Siguiente:** A2.2 `ApiKeyDTO`, `ApiKeyCreateDTO`, `ApiKeyCreatedDTO` → esperando ROGER

### [A2.2] ApiKeyDTO, ApiKeyCreateDTO, ApiKeyCreatedDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.auth`:
  - `ApiKeyCreateDTO(name, expiresAt)`: cuerpo de `POST /api-keys`; nombre obligatorio (≤ 100), caducidad ISO-8601 opcional (sin caducidad si falta);
  - `ApiKeyDTO(id, name, prefix, createdAt, expiresAt, lastUsedAt)`: lo que lista `GET /api-keys`; **sin secreto**; `prefix` (≤ 16) son los primeros caracteres del secreto, para distinguir las claves;
  - `ApiKeyCreatedDTO(key, secret)`: respuesta de `POST /api-keys`, con la clave anidada (validada en cascada) y el secreto, que solo se devuelve esta vez; `toString()` lo oculta.
- **Clases / archivos:** `ApiKeyCreateDTO.java`, `ApiKeyDTO.java`, `ApiKeyCreatedDTO.java` y sus tres tests
- **Verificación:** `ApiKeyCreateDTOTest` 3/3, `ApiKeyDTOTest` 4/4, `ApiKeyCreatedDTOTest` 5/5 (ida y vuelta, JSON documentado, sin campo `secret` en el listado, obligatorios y límites, cascada, secreto fuera de `toString`); los 76 tests en verde.
- **Decisiones:**
  - el servidor guarda solo el hash SHA-256 (C3.5); por eso el secreto aparece una sola vez;
  - `ApiKeyCreatedDTO` anida `ApiKeyDTO` en vez de repetir sus campos;
  - `prefix` y `lastUsedAt` son campos nuevos respecto al diseño: la tabla `api_keys` (C1.4) los tendrá en cuenta.
- **Commit:** `[A2.2]`, con push de `v2`
- **Siguiente:** A2.3 `UserDTO`, `UserCreateDTO`, `UserUpdateDTO`, `RoleAssignmentDTO` → esperando ROGER

### [A2.3] UserDTO, UserCreateDTO, UserUpdateDTO, RoleAssignmentDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.user` (campos y límites de la tabla `users` de v1: `username` ≤ 100, `email` ≤ 150):
  - `UserDTO(id, username, email, roles, createdAt)`: **sin contraseña ni hash**;
  - `UserCreateDTO(username, email, password, roles)`: contraseña de 10 a 200 caracteres (`MIN_PASSWORD_LENGTH = 10`); `roles` opcional (sin roles → `VIEWER`); `toString()` oculta la contraseña;
  - `UserUpdateDTO(email, password)`: cambio parcial (lo que falta no cambia), con las mismas reglas que al crear; `toString()` oculta la contraseña;
  - `RoleAssignmentDTO(roles)`: conjunto completo de roles nuevo para `PUT /users/{id}/roles`; al menos uno, sin duplicados.
- **Clases / archivos:** los cuatro DTOs y `UserDTOTest` (4), `UserCreateDTOTest` (5), `UserUpdateDTOTest` (4), `RoleAssignmentDTOTest` (4)
- **Verificación:** 17 tests nuevos (ida y vuelta, JSON documentado, sin campo de contraseña en `UserDTO`, contraseña ≥ 10, roles desconocidos rechazados, campos parciales, duplicados, secretos fuera de `toString`); los 93 tests en verde.
- **Decisiones:**
  - el nombre de usuario no se puede cambiar; los roles solo cambian por `/users/{id}/roles`;
  - `RoleAssignmentDTO` usa `Set` (sustituye todos los roles), los demás DTOs `List` en orden;
  - el servidor asignará `VIEWER` si `UserCreateDTO.roles` falta (se implementa en C3).
- **Commit:** `[A2.3]`, con push de `v2`
- **Siguiente:** A2.4 `UserSettingDTO` → esperando ROGER

### [A2.4] UserSettingDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `UserSettingDTO(key, value, type, updatedAt)` en `contract.user`, sobre la tabla `user_settings` de v1, para `GET/PUT /users/me/settings`:
  - `key` obligatoria, ≤ 100, solo letras, dígitos, `.`, `_` y `-`;
  - `value` texto libre, puede ser `null`;
  - `type` opcional: `STRING`, `NUMBER`, `BOOLEAN` o `JSON` (sin tipo = `STRING`);
  - `updatedAt` lo pone el servidor; en la petición se ignora.

  `GET` devuelve una lista; `PUT` recibe una lista y crea o sustituye cada clave.
- **Clases / archivos:** `UserSettingDTO.java`, `UserSettingDTOTest.java`
- **Verificación:** `UserSettingDTOTest` 5/5 (ida y vuelta, lista con los cuatro tipos, petición sin tipo ni fecha, clave obligatoria y restringida, tipo desconocido rechazado); los 98 tests en verde.
- **Decisiones:** la columna `type` de v1 era texto libre (50); en v2 se limita a los cuatro tipos para que FlowScope sepa interpretar el valor.
- **Commit:** `[A2.4]`, con push de `v2`
- **Siguiente:** A2.5 `ProjectDTO`, `ProjectMemberDTO` → esperando ROGER

### [A2.5] ProjectDTO, ProjectMemberDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.project`, sobre las tablas `projects` y `project_users` de v1:
  - `ProjectDTO(id, name, description, ownerId, createdAt)`: sirve para petición y respuesta; en la petición solo cuentan `name` (obligatorio, ≤ 150) y `description`; el servidor pone `id`, `ownerId` (usuario actual) y `createdAt`; `ProjectDTO.request(name, description)` crea el cuerpo de una petición;
  - `ProjectMemberDTO(userId, username)`: miembro de un proyecto; en `POST /projects/{id}/members` basta `userId`; `username` lo rellena el servidor en las respuestas.
- **Clases / archivos:** `ProjectDTO.java`, `ProjectMemberDTO.java`, `ProjectDTOTest.java` (5), `ProjectMemberDTOTest.java` (3)
- **Verificación:** 8 tests nuevos (ida y vuelta, JSON documentado, petición mínima, nombre obligatorio y ≤ 150, ids positivos, `userId` obligatorio); los 106 tests en verde.
- **Decisiones:**
  - un solo DTO para petición y respuesta (el roadmap no pide `ProjectCreateDTO`), con ids como `Long` que pueden ser `null` en la petición;
  - los miembros no tienen rol dentro del proyecto (`project_users` de v1 no lo tiene); solo el propietario o un ADMIN cambian los miembros.
- **Commit:** `[A2.5]`, con push de `v2`
- **Siguiente:** A2.6 `ConfigEntryDTO`, `HistoryDTO` → esperando ROGER

### [A2.6] ConfigEntryDTO, HistoryDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - `ValueTypes` en `contract.common`: los tipos `STRING`, `NUMBER`, `BOOLEAN`, `JSON` y su `PATTERN`, compartidos; `UserSettingDTO` (A2.4) pasa a usarlos;
  - paquete nuevo `contract.admin`:
    - `ConfigEntryDTO(key, value, type, updatedAt)` sobre la tabla `config` de v1, para `/admin/config`: clave obligatoria (≤ 150, letras, dígitos, `.`, `_`, `-`); en `PUT /admin/config/{key}` la clave del cuerpo debe ser la de la ruta (si no, 400);
    - `HistoryDTO(id, userId, username, entityType, entityId, action, description, date)` sobre la tabla `history` de v1, solo de respuesta para `GET /history` (normalmente dentro de `PageDTO`); `username` lo añade el servidor para mostrarlo; `entityId` puede faltar (p. ej. `LOGIN`).
- **Clases / archivos:** `ValueTypes.java`, `UserSettingDTO.java` (cambio), `ConfigEntryDTO.java`, `HistoryDTO.java`, `ConfigEntryDTOTest.java` (5), `HistoryDTOTest.java` (5)
- **Verificación:** 10 tests nuevos (ida y vuelta, JSON documentado, petición mínima, clave restringida y acotada, tipos compartidos, entrada sin entidad, obligatorios y límites, historial dentro de una página); los 116 tests en verde.
- **Decisiones:** los secretos (contraseñas, claves) no van en `config`: siguen en WildFly o en `*.local.properties`.
- **Commit:** `[A2.6]`, con push de `v2`. Cierra el milestone A2.
- **Siguiente:** A3.1 `CreateJobDTO(type, payload)` → esperando ROGER

### [A3.1] CreateJobDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.job`:
  - `JobTypes`: los 13 tipos de job que un cliente puede nombrar (RU §5.5 y Anexo A.4): `ML_ALGORITHM`, `ML_EXAMPLE`, `ML_PIPELINE`, `ML_SCENARIO`, `ML_TRAIN`, `ML_PREDICT`, `RAG_QUERY`, `RAG_SCENARIO`, `RAG_INDEXING`, `DATA_IMPORT`, `SCENARIO_REGRESSION`, `POST_PROCESS` y `TEST_ECHO`; como lista (`ALL`) y como expresión (`PATTERN`);
  - `CreateJobDTO(type, payload)`: cuerpo de `POST /jobs`; `type` obligatorio y uno de `JobTypes`; `payload` es un objeto JSON libre y opcional (`payloadOrEmpty()` nunca da `null`).
- **Clases / archivos:** `JobTypes.java`, `CreateJobDTO.java`, `CreateJobDTOTest.java`
- **Verificación:** `CreateJobDTOTest` 7/7 (JSON documentado con payload anidado, listas y números en el payload, JSON solo con `type` y `payload`, payload opcional, todos los tipos aceptados, tipo desconocido, en minúsculas, con espacio o vacío rechazado, `ALL` y `PATTERN` coinciden); los 123 tests en verde.
- **Decisiones:**
  - `SCRIPT` no está: el scripting pasa a Merlynix (grupo N);
  - `TEST_ECHO` sí está en el contrato para que los IT puedan usarlo; el servidor decidirá si lo acepta fuera de los tests;
  - el contrato solo valida el tipo; la forma del `payload` la comprueba el handler de cada tipo al crear el job (400 si no vale, 503 si el motor no está instalado);
  - el enum `JobType` del dominio (grupo D) tendrá que listar los mismos nombres.
- **Commit:** `[A3.1]`, con push de `v2`
- **Siguiente:** A3.2 `JobDTO` y `PageDTO<JobDTO>` → esperando ROGER

### [A3.2] JobDTO y PageDTO<JobDTO> · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.job`:
  - `JobStatuses`: los seis estados del ciclo de vida (CL §4.1) `PENDING`, `RUNNING`, `CANCELLING`, `COMPLETED`, `FAILED`, `CANCELLED`, con `ALL`, `FINAL` (los tres finales), `PATTERN` e `isFinal(status)`;
  - `JobDTO(jobId, type, status, createdAt, startedAt, finishedAt, correlationId)` con los campos de `JobResponse` del diseño, para `GET /jobs/{jobId}` y como elemento de `PageDTO<JobDTO>` en `GET /jobs`; `finished()` dice si está en un estado final.
- **Clases / archivos:** `JobStatuses.java`, `JobDTO.java`, `JobDTOTest.java`
- **Verificación:** `JobDTOTest` 7/7 (JSON documentado en ambos sentidos, ida y vuelta, página de jobs, job `PENDING` mínimo, obligatorios y valores conocidos, `finished()` para los seis estados, `PATTERN`/`ALL`/`FINAL` coinciden); los 130 tests en verde. El test encontró que `isFinal(null)` lanzaba `NullPointerException` (`List.of` no admite `contains(null)`); corregido.
- **Decisiones:** `jobId` como texto (como en el diseño y en la ruta `/jobs/{jobId}`), aunque en la BD sea numérico.
- **Commit:** `[A3.2]`, con push de `v2`
- **Siguiente:** A3.3 `JobEventsDTO` y `JobEventDTO` → esperando ROGER

### [A3.3] JobEventsDTO y JobEventDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.job`, con los campos del diseño (CL §3.2, tabla `job_events`):
  - `JobEventDTO(sequence, timestamp, node, status, message)`: un evento de progreso; `sequence` ≥ 1; `node` opcional (≤ 200); `status` es el estado del nodo que define el motor (≤ 50), no un estado del job;
  - `JobEventsDTO(jobId, status, nextSequence, events)`: respuesta de `GET /jobs/{jobId}/events?after=`; `events` son los eventos con `sequence > after`, en orden y validados en cascada; `nextSequence` es el `after` de la siguiente consulta (la secuencia del último evento devuelto, o el mismo `after` si no hay eventos); `finished()` dice cuándo dejar de consultar.
- **Clases / archivos:** `JobEventDTO.java`, `JobEventsDTO.java`, `JobEventsDTOTest.java`
- **Verificación:** `JobEventsDTOTest` 7/7 (JSON documentado del evento en ambos sentidos, ida y vuelta con orden, consulta vacía, `finished()`, campos del evento, cascada, obligatorios y estado del job); los 137 tests en verde.
- **Decisiones:** el orden de los eventos y la regla de `nextSequence` los garantiza el servidor (mapper del grupo D, con test); el contrato los documenta pero no los valida con anotaciones.
- **Commit:** `[A3.3]`, con push de `v2`
- **Siguiente:** A3.4 `JobResultDTO(jobId, status, result, completedAt)` → esperando ROGER

### [A3.4] JobResultDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `JobResultDTO(jobId, type, status, result, error, completedAt)` en `contract.job`, para `GET /jobs/{jobId}/result` (solo en estados finales; si no, 409 `JOB_NOT_FINISHED`):
  - `status` solo admite `COMPLETED`, `FAILED` o `CANCELLED`;
  - `result` es polimórfico (`Object`): el servidor pone el DTO tipado (p. ej. `MlRunResponse` o `QueryResponse`) y se escribe por su clase real; el cliente lo lee como objeto JSON y lo convierte según `type`;
  - `error` (un `ErrorDTO`, validado en cascada) explica un `FAILED` (`UPSTREAM_TIMEOUT`, `SERVER_RESTART`…);
  - `succeeded()` dice si terminó con `COMPLETED`.
- **Clases / archivos:** `JobResultDTO.java`, `JobResultDTOTest.java`
- **Verificación:** `JobResultDTOTest` 7/7 (JSON documentado en ambos sentidos, resultado tipado escrito por su clase y recuperado por `type`, resultado lista o escalar, job fallido con error validado, job cancelado sin resultado ni error, solo estados finales, obligatorios); los 144 tests en verde.
- **Decisiones:**
  - dos campos más que el diseño: `type` (para saber cómo leer `result`) y `error` (por qué falló);
  - sin anotaciones de Jackson en el contrato (Jackson solo está en los tests): el polimorfismo se resuelve con `type` y no con un id de tipo dentro de `result`.
- **Commit:** `[A3.4]`, con push de `v2`
- **Siguiente:** A3.5 `ScheduleDTO(name, cron, jobType, payload, enabled, nextFireAt)` → esperando ROGER

### [A3.5] ScheduleDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `ScheduleDTO(id, name, cron, jobType, payload, enabled, lastFireAt, nextFireAt)` en `contract.job`, para `/schedules`:
  - sirve para petición y respuesta; en la petición bastan `name` (≤ 150), `cron` y `jobType`; `ScheduleDTO.request(...)` crea ese cuerpo;
  - `cron` con los cinco campos Unix (`minuto hora día-del-mes mes día-de-la-semana`, p. ej. `0 6 * * 1-5`); el contrato comprueba la forma (`CRON_PATTERN`) y el servidor los valores (400 si no valen);
  - `enabled` sin valor = activo (`active()`); pausa y reanudación por `/schedules/{id}/pause` y `/resume`;
  - `lastFireAt` y `nextFireAt` solo en respuestas (`nextFireAt` es `null` en pausa).
- **Clases / archivos:** `ScheduleDTO.java`, `ScheduleDTOTest.java`
- **Verificación:** `ScheduleDTOTest` 6/6 (JSON documentado en ambos sentidos, ida y vuelta de un schedule en pausa, petición mínima activa, expresiones cron habituales aceptadas, formas incorrectas rechazadas —4 o 6 campos, espacios dobles, `;`, `@daily`—, obligatorios y tipo de job); los 150 tests en verde.
- **Decisiones:**
  - cron de 5 campos Unix, no la sintaxis de `ScheduleExpression` de EJB: el servidor la traduce (grupo D);
  - `id` y `lastFireAt` añadidos a los campos del roadmap (`last_run_at` ya existe en v1);
  - las horas son las de la zona del servidor.
- **Commit:** `[A3.5]`, con push de `v2`
- **Siguiente:** A3.6 `PostProcessTaskDTO(jobType, payload, onStatus)` → esperando ROGER

### [A3.6] PostProcessTaskDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** `PostProcessTaskDTO(id, jobType, payload, onStatus, status, startedJobId, createdAt)` en `contract.job`, para `GET/POST /jobs/{jobId}/post-process-tasks` (tabla `post_process_tasks` de v1):
  - cuando el job padre termina en `onStatus` (`COMPLETED`, `FAILED` o `CANCELLED`; sin valor = `COMPLETED`, ver `triggerStatus()`), el servidor lanza un job de `jobType` con `payload`;
  - `status` de la tarea: `WAITING`, `STARTED` (con `startedJobId`) o `SKIPPED`;
  - en la petición bastan `jobType`, `payload` y `onStatus`; `PostProcessTaskDTO.request(...)` crea ese cuerpo.
- **Clases / archivos:** `PostProcessTaskDTO.java`, `PostProcessTaskDTOTest.java`
- **Verificación:** `PostProcessTaskDTOTest` 5/5 (JSON documentado en ambos sentidos, lista de tareas, petición mínima que se dispara en `COMPLETED`, solo estados finales como disparador, valores desconocidos rechazados); los 155 tests en verde.
- **Decisiones:** `status`, `startedJobId` e `id`/`createdAt` añadidos a los campos del roadmap, para que el cliente vea qué pasó con cada tarea.
- **Punto abierto (necesita ROGER):** los nombres de tipo de job del roadmap D1.1 (`PIPELINE`, `ALGORITHM`, `PEGASUS_QUERY`, `MODELFORGE_TRAIN`, `PREDICT`…) no coinciden con los del diseño REST (RU §5.5 y A.4: `ML_PIPELINE`, `ML_ALGORITHM`, `RAG_QUERY`, `ML_TRAIN`, `ML_PREDICT`…), que son los que usa `JobTypes` desde A3.1. Hay que decidir antes de D1.1 si el enum del dominio usa los mismos nombres o si un mapper traduce.
- **Commit:** `[A3.6]`, con push de `v2`. Cierra el milestone A3.
- **Siguiente:** A4.1 `OperationDTO` → esperando ROGER

### [DA-005] Mismos nombres de tipo de job en el dominio y en el REST · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** la usuaria decidió («haz esto») el punto abierto de A3.6: el enum `JobType` del dominio usará los mismos nombres que `contract.job.JobTypes`, sin mapper. Registrado como DA-005 en `design/DECISIONES.md`.
- **Corrección incluida:** DISENO_REVISION_2 §11 (que prevalece) sustituye `ML_TRAIN` por `MODELFORGE_TRAIN` (entrenamiento remoto); A3.1 había usado `ML_TRAIN`. Cambiado en `JobTypes`, en el ejemplo de `ScheduleDTO` y en tres tests.
- **Clases / archivos:** `JobTypes.java`, `ScheduleDTO.java`, `CreateJobDTOTest.java`, `JobResultDTOTest.java`, `ScheduleDTOTest.java`, `ROADMAP.md` (D1.1, J4.4), `TRACKING.md` (D1.1, J4.4), `DISENO_REVISION_2.md` (diagrama `scheduleJob(ML_PIPELINE, …)`), `DECISIONES.md`
- **Verificación:** build completo en verde (155 tests); ya no queda `ML_TRAIN`, `PEGASUS_QUERY` ni `PEGASUS_INDEXING` en el código ni en el roadmap.
- **Commit:** `[DA-005]`, con push de `v2`
- **Siguiente:** A4.1 `OperationDTO` → esperando ROGER (sin cambios)

### [A4.1] OperationDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.operation` con `OperationDTO(token, name, category, arity, description, example, source, sideEffects)`, los campos de `OperationDescriptor` (R2 §5), para `GET /operations` (dentro de `PageDTO`) y `GET /operations/{token}`:
  - `token` sin espacios (≤ 100): acepta símbolos como `+`, `/`, `^`;
  - `arity` ≥ 0 (número de elementos del stack que consume);
  - `source`: `MERLABCORE_RPN`, `MERLABCORE_ALGORITHM`, `PLUGIN` o `MERLYNIX` (`SOURCE_PATTERN`);
  - `sideEffects`: si cambia algo fuera del stack.
- **Clases / archivos:** `OperationDTO.java`, `OperationDTOTest.java`
- **Verificación:** `OperationDTOTest` 5/5 (JSON documentado en ambos sentidos, página del registro, tokens de símbolo y las cuatro fuentes, token con espacios o demasiado largo, obligatorios, aridad y fuente); los 160 tests en verde.
- **Decisiones:** `sideEffects` se incluye aunque la fila del roadmap no lo nombra, porque está en `OperationDescriptor` (R2 prevalece).
- **Nota para el grupo E:** tokens como `/` deben ir codificados en `/operations/{token}` (`%2F`), y WildFly rechaza `%2F` por defecto; habrá que probarlo en E (o usar un alias por nombre).
- **Commit:** `[A4.1]`, con push de `v2`
- **Siguiente:** A4.2 `OperationExecuteDTO` y `OperationResultDTO` → esperando ROGER

### [A4.3] StackElementDTO (adelantado a A4.2) · 05.12.2026
- **Agente:** Claude
- **Orden:** A4.2 (`OperationExecuteDTO`) necesita `StackElementDTO`; por eso A4.3 se hace antes. A4.2 sigue igual y es el siguiente paso.
- **Qué se hizo:** paquete nuevo `contract.stack`:
  - `StackElementDTO(type, ref, value, meta)` (R2 §5): `type` uno de `SCALAR`, `VECTOR`, `COMPLEX_VECTOR`, `SIGNAL`, `DATASET`, `IMAGE`, `TEXT`, `MODEL_REF`; `ref` con forma `signal|dataset|file|model:<id>` (id > 0); `value` en línea (número, lista de números, lista de pares `[re, im]` o texto); `meta` opcional; fábricas `ofRef` y `ofValue`;
  - `RefXorValue`: restricción de Bean Validation a nivel de clase: **exactamente uno** de `ref` y `value`, y como mucho `MAX_INLINE_VALUES = 10 000` elementos en una lista en línea; el error se reporta en `value`.
- **Clases / archivos:** `StackElementDTO.java`, `RefXorValue.java`, `StackElementDTOTest.java`
- **Verificación:** `StackElementDTOTest` 8/8 (ejemplos documentados, JSON sin propiedades extra, valores en línea de todas las formas, los cuatro tipos de ref, ref y valor a la vez o ninguno, refs malformadas —id 0, negativo, texto, mayúsculas, tipo desconocido, `..`, demasiado largo—, límite de 10 000, tipo obligatorio y conocido); los 168 tests en verde.
- **Decisiones:**
  - restricción propia en vez de un método `@AssertTrue`, para que Jackson/JSON-B no vean una propiedad extra en el JSON;
  - límite en línea de 10 000 valores ("vectores pequeños" del roadmap); lo más grande va por `ref`;
  - el contrato no cruza `type` con la clase de `ref` (p. ej. `SIGNAL` con `dataset:3`): lo comprueba el servidor al cargar (grupo F).
- **Commit:** `[A4.3]`, con push de `v2`
- **Siguiente:** A4.2 `OperationExecuteDTO` y `OperationResultDTO` → esperando ROGER

### [A4.2] OperationExecuteDTO y OperationResultDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.operation`, para `POST /operations/{token}/execute` (R2 §12, operación suelta sin sesión):
  - `OperationExecuteDTO(inputs, params)`: `inputs` son `StackElementDTO` (abajo primero; el último es la cima), obligatorios, validados en cascada y como mucho `MAX_INPUTS = 64`; `params` opcionales (p. ej. `order`);
  - `OperationResultDTO(outputs)`: lo que deja la operación en el stack, abajo primero; los resultados grandes vuelven como `ref` (el servidor los guarda), los pequeños en línea.
- **Clases / archivos:** `OperationExecuteDTO.java`, `OperationResultDTO.java`, `OperationExecuteDTOTest.java`
- **Verificación:** `OperationExecuteDTOTest` 6/6 (JSON documentado en ambos sentidos, `params` opcional y lista vacía, `inputs` obligatorio y ≤ 64, cascada con `inputs[1].value` e `inputs[2].ref`, resultado con ref y valor, `outputs` obligatorio y validado); los 174 tests en verde.
- **Decisiones:**
  - máximo de 64 entradas por llamada (ninguna operación RPN conocida necesita más);
  - el número de entradas frente a la `arity` lo comprueba el servidor (400), no el contrato;
  - las operaciones con efectos secundarios no se pueden ejecutar por aquí (R2 §5).
- **Commit:** `[A4.2]`, con push de `v2`
- **Siguiente:** A4.4 `RpnEvaluateDTO` y `RpnResultDTO` → esperando ROGER

### [A4.4] RpnEvaluateDTO y RpnResultDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.stack`, para `POST /stack/evaluate` (expresión RPN completa con el `RPNParser` de MerLabCore, sin sesión):
  - `RpnEvaluateDTO(expression, inputs)`: `expression` obligatoria (≤ 4 000 caracteres); `inputs` es la pila inicial (abajo primero, ≤ 64, validada en cascada) que se apila antes de ejecutar los tokens;
  - `RpnResultDTO(stack)`: la pila final, abajo primero; `top()` devuelve la cima (o `null`).
- **Clases / archivos:** `RpnEvaluateDTO.java`, `RpnResultDTO.java`, `RpnEvaluateDTOTest.java`
- **Verificación:** `RpnEvaluateDTOTest` 6/6 (JSON documentado `norm 8000 lp fft` sobre `signal:12`, aritmética sin entradas, expresión obligatoria y ≤ 4 000, entradas obligatorias, ≤ 64 y validadas, resultado con cima, resultado vacío y `stack` obligatorio); los 180 tests en verde.
- **Decisiones:**
  - `inputs` es una **lista** (pila inicial), no el `Map` del diagrama de R2 (`evaluate(String expression, Map inputs)`): el ejemplo del diseño `norm 8000 lp fft` espera la señal ya en la pila, y así funciona igual que `OperationExecuteDTO`; el método del servicio (grupo E) recibirá la lista;
  - los datos entran por `inputs`; los números de la expresión son literales; errores de sintaxis o tokens desconocidos → 400.
- **Commit:** `[A4.4]`, con push de `v2`
- **Siguiente:** A4.5 `StackSessionDTO`, `StackPushDTO`, `StackApplyDTO`, `StackSnapshotDTO` → esperando ROGER

### [A4.5] StackSessionDTO, StackPushDTO, StackApplyDTO, StackSnapshotDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.stack`, para las sesiones de stack con estado (`/stack/sessions…`, `StackSession` de R2 §5):
  - `StackSessionDTO(id, depth, maxDepth, top, expiresAt)`: estado de la sesión, devuelto al crear, consultar, push, pop y apply; `top` es `null` con la pila vacía; `expiresAt` avanza con cada uso;
  - `StackPushDTO(elements)`: de 1 a 64 elementos, el último queda arriba (409 si se supera `maxDepth`);
  - `StackApplyDTO(token, params)`: aplica una operación del registro a la pila (400 token desconocido, 409 si faltan elementos);
  - `StackSnapshotDTO(sessionId, elements, takenAt)`: la pila completa, abajo primero.
- **Clases / archivos:** los cuatro DTOs y `StackSessionDTOTest.java`
- **Verificación:** `StackSessionDTOTest` 6/6 (JSON documentado de la sesión, sesión vacía sin `top`, campos de la sesión y cascada en `top`, push de 1 a 64 elementos válidos, apply con token sin espacios, snapshot en orden); los 186 tests en verde.
- **Decisiones:** `maxDepth` añadido a la fila del roadmap (está en `StackSession` de R2); el pop no necesita cuerpo y responde con `StackSessionDTO`.
- **Commit:** `[A4.5]`, con push de `v2`
- **Siguiente:** A4.6 `AlgorithmDTO`, `AlgorithmRunDTO`, `AlgorithmResultDTO` → esperando ROGER

### [A4.6] AlgorithmDTO, AlgorithmRunDTO, AlgorithmResultDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.ml`:
  - `AlgorithmDTO(id, aliases, displayName, category, description, status, parameters, executable)`: los campos públicos de `AlgorithmDescriptor` de MerLabCore (leído, sin tocarlo), como `AlgorithmResponse` en CL §3.2; `status` es `IMPLEMENTED`, `INFRASTRUCTURE_ONLY` o `EXPERIMENTAL`; no expone `implementationClass`, `exampleClass` ni `cliRoute`;
  - `AlgorithmRunDTO(params, mode)`: cuerpo de `POST /ml/algorithms/{id}/runs`; `mode` `sync` o `async` (por defecto `async`: 202 + job; `sync`: 200 con el resultado);
  - `AlgorithmResultDTO(success, consoleOutput, chartHtml, metrics)`: el `MlRunResult` del diseño; respuesta síncrona y `result` de los jobs ML.
- **Clases / archivos:** `AlgorithmDTO.java`, `AlgorithmRunDTO.java`, `AlgorithmResultDTO.java`, `AlgorithmDTOTest.java`
- **Verificación:** `AlgorithmDTOTest` 7/7 (JSON documentado del algoritmo sin campos internos, página del catálogo y los tres estados, obligatorios, `async` por defecto y `sync`, modo desconocido rechazado, JSON del resultado, resultado tipado dentro de `JobResultDTO`); los 193 tests en verde.
- **Decisiones:**
  - `mode` en el cuerpo, como dice el roadmap; si llega también `?mode=` (forma del diseño RU, O4), gana el parámetro de la URL;
  - `mode` en minúsculas, igual que el parámetro `?mode=sync`.
- **Commit:** `[A4.6]`, con push de `v2`. Cierra el milestone A4.
- **Siguiente:** A5.1 `StoredFileDTO` → esperando ROGER

### [A5.1] StoredFileDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.file` con `StoredFileDTO(id, fileName, mediaType, sizeBytes, sha256, createdAt, origin)` (`StoredFile` de R2 §6), respuesta de `POST /files` (multipart) y de `GET /files`, `/files/{id}`; los bytes nunca van en el DTO (se descargan de `/files/{id}/content`):
  - `fileName` ≤ 255 y **sin directorios** (ni `/` ni `\`), contra rutas tipo `../etc/passwd`;
  - `mediaType` con forma `tipo/subtipo`;
  - `sha256` de 64 dígitos hexadecimales en minúsculas;
  - `origin`: `UPLOAD`, `EXPORT` o `JOB`.
- **Clases / archivos:** `StoredFileDTO.java`, `StoredFileDTOTest.java`
- **Verificación:** `StoredFileDTOTest` 5/5 (JSON documentado en ambos sentidos, página con WAV, PNG, CSV y un HDF5 de 5 GB, nombre sin directorio, tipo y hash, obligatorios, tamaño y origen); los 198 tests en verde.
- **Decisiones:** `origin` limitado a tres valores (el diseño lo deja como texto libre): `UPLOAD` (lo subió un cliente), `EXPORT` (exportación de dataset o señal) y `JOB` (lo escribió un job, p. ej. exportación RAG o archivo de modelo).
- **Commit:** `[A5.1]`, con push de `v2`
- **Siguiente:** A5.2 `ImportDTO(fileId, format, options)` → esperando ROGER

### [A5.2] ImportDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.data` con `ImportDTO(fileId, format, options)`, cuerpo de `POST /signals/import` y `POST /datasets/import` (R2 §6 y §12):
  - `format`: `WAV`, `CSV`, `OHLCV_CSV`, `JSON`, `HDF5` o `IMAGE` (`FORMAT_PATTERN`);
  - por destino, como en R2 §12: señales `SIGNAL_FORMATS` (WAV, CSV, JSON, HDF5, IMAGE) y datasets `DATASET_FORMATS` (CSV, OHLCV_CSV, JSON, HDF5); `signalFormat()` y `datasetFormat()` lo consultan; si el destino no admite el formato, el servidor responde 400;
  - `options` libres por formato (`name`, `projectId`, `channel`, `delimiter`, `columns`, `timeColumn`, `dataset`…); opciones desconocidas → 400 en el servidor.
- **Clases / archivos:** `ImportDTO.java`, `ImportDTOTest.java`
- **Verificación:** `ImportDTOTest` 5/5 (JSON documentado e ida y vuelta, `options` opcional, los seis formatos, listas por destino coherentes con el patrón y `null` sin excepción, formatos desconocidos o en minúsculas rechazados); los 203 tests en verde.
- **Decisiones:** un solo DTO para los dos destinos (el roadmap pide uno); la compatibilidad formato/destino la decide el resource con `SIGNAL_FORMATS` / `DATASET_FORMATS`.
- **Commit:** `[A5.2]`, con push de `v2`
- **Siguiente:** A5.3 `SignalDTO` y `SignalDataPageDTO` → esperando ROGER

### [A5.3] SignalDTO y SignalDataPageDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.data`:
  - `SignalDTO(id, name, description, projectId, unit, sampleRate, length, meta, createdAt)`: una señal sin muestras (tabla `signals` de v1), para petición y respuesta; en la petición bastan `name` (≤ 150) y lo que se quiera de `projectId`, `unit` (≤ 50), `sampleRate` (> 0) y `meta`; `SignalDTO.request(...)` crea ese cuerpo;
  - `SignalDataPageDTO(signalId, offset, limit, total, values, timestamps)`: una página de muestras de `GET /signals/{id}/data?offset=&limit=`; límites propios: `DEFAULT_LIMIT = 10 000`, `MAX_LIMIT = 100 000`; `timestamps` solo para señales sin `sampleRate` fijo (p. ej. ticks de trading); `hasMore()` dice si quedan muestras.
- **Clases / archivos:** `SignalDTO.java`, `SignalDataPageDTO.java`, `SignalDTOTest.java`
- **Verificación:** `SignalDTOTest` 6/6 (JSON documentado de la señal, petición mínima, campos de la señal, JSON documentado de la página, última página con timestamps, límites de página); los 209 tests en verde.
- **Decisiones:**
  - `description` y `createdAt` añadidos a la fila del roadmap (`description` ya existe en v1);
  - las muestras tienen límites de página propios (no los 500 de `PageRequestParams`, pensados para listas de objetos);
  - `values` son reales; las señales complejas (p. ej. tras `fft`) se tratarán cuando el grupo F defina su almacenamiento.
- **Commit:** `[A5.3]`, con push de `v2`
- **Siguiente:** A5.4 `SignalGroupDTO` y `DatasetDTO` → esperando ROGER

### [A5.4] SignalGroupDTO y DatasetDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.data`:
  - `SignalGroupDTO(id, name, description, signalIds, createdAt)` (tablas `signal_groups` y `signal_group_signals` de v1): en `POST`/`PUT` cuentan `name` (≤ 150) y `description`; los miembros se añaden y quitan con `PUT`/`DELETE /signal-groups/{id}/signals/{signalId}`; `SignalGroupDTO.request(...)` crea el cuerpo;
  - `DatasetDTO(id, name, columns, rows, format, origin, createdAt)`: respuesta de `GET /datasets…`; `format` (`CSV`, `OHLCV_CSV`, `JSON`, `HDF5`) solo si vino de un archivo; `origin` `IMPORT`, `DB` o `JOB`.
- **Clases / archivos:** `SignalGroupDTO.java`, `DatasetDTO.java`, `DatasetDTOTest.java`
- **Verificación:** `DatasetDTOTest` 5/5 (JSON documentado del grupo, petición y comprobaciones del grupo con ids positivos, JSON documentado del dataset OHLCV, página con los tres orígenes, campos del dataset); los 214 tests en verde.
- **Decisiones:**
  - `columns` es una lista de nombres (los tipos de columna, si hacen falta, irán en F);
  - `origin` del dataset con tres valores propios (`IMPORT`, `DB`, `JOB`), paralelos a los de `StoredFileDTO`;
  - `createdAt` añadido (v1 ya lo tiene).
- **Commit:** `[A5.4]`, con push de `v2`
- **Siguiente:** A5.5 `DbConnectionDTO`, `DbConnectionTestDTO`, `DataImportQueryDTO` → esperando ROGER

### [A5.5] DbConnectionDTO, DbConnectionTestDTO, DataImportQueryDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.data`, para las BD externas (`/db-connections`, tabla `db_connections` de v1, DBAdapter):
  - `DbConnectionDTO(id, name, type, host, port, database, user, password, passwordSet, createdAt)`: `type` `MARIADB` o `POSTGRESQL`; puerto 1–65535; **contraseña solo de escritura**: el servidor arma las respuestas con `withoutPassword(stored)`, que la quita y solo dice si hay una guardada (`passwordSet`); en `PUT`, sin contraseña se conserva la guardada; `toString()` la oculta;
  - `DbConnectionTestDTO(success, message, latencyMs, serverVersion)`: respuesta de `POST /db-connections/{id}/test` (un fallo de conexión es 200 con `success=false`);
  - `DataImportQueryDTO(query, datasetName, maxRows)`: cuerpo de `POST /db-connections/{id}/import` (job `DATA_IMPORT`); la consulta debe empezar por `SELECT` o `WITH`; `maxRows` de 1 a 5 000 000 (por defecto 100 000).
- **Clases / archivos:** los tres DTOs y `DbConnectionDTOTest.java`
- **Verificación:** `DbConnectionDTOTest` 9/9 (la petición lleva la contraseña; **la respuesta nunca**, ni siquiera con un mapper que escribe nulos; `toString` la oculta; campos de la conexión; prueba de conexión; consultas de lectura aceptadas; `DELETE`, `DROP`, `UPDATE`, `INSERT`, comentarios delante y límites rechazados; el patrón es solo un primer filtro); los 223 tests en verde.
- **Decisiones:**
  - contraseña de solo escritura sin anotaciones de Jackson (el contrato no depende de Jackson): un único camino de respuesta, `withoutPassword`, comprobado por tests;
  - el filtro `SELECT`/`WITH` no es la protección: `SELECT 1; DELETE …` pasa el patrón; el servidor (F4) ejecutará la consulta en una transacción de solo lectura con timeout;
  - límites de importación: 100 000 filas por defecto y 5 000 000 como máximo.
- **Commit:** `[A5.5]`, con push de `v2`. Cierra el milestone A5.
- **Siguiente:** A6.1 `PipelineStepDTO` y `PipelineDTO` → esperando ROGER

### [A6.1] PipelineStepDTO y PipelineDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.pipeline` (`PipelineDefinition` y `PipelineStep` de DISENO_REVISION_2 §5; tablas `pipelines` y `pipeline_steps` de v1):
  - `PipelineStepDTO(kind, operation, params)`: `kind` `LOAD`, `RPN`, `ALGORITHM` o `SAVE`; `operation` (≤ 100) es una ref en `LOAD`, un token del registro en `RPN`, un id del catálogo en `ALGORITHM` y el destino en `SAVE`; `params` opcional;
  - `PipelineDTO(id, name, projectId, steps, version)`: nombre ≤ 150; de 1 a 200 pasos, validados en cascada; `version` solo en respuestas; `request(name, projectId, steps)` para los clientes;
  - `@LoadFirst`: restricción a nivel de clase (como `@RefXorValue`), informada sobre `steps`: el primer paso debe ser un `LOAD`.
- **Clases / archivos:** `PipelineStepDTO`, `PipelineDTO`, `LoadFirst` y `PipelineDTOTest.java`
- **Verificación:** `PipelineDTOTest` 6/6 (JSON documentado en ambos sentidos; petición con los cuatro tipos de paso; lista vacía o nula → `steps`; primer paso que no es `LOAD` → `steps` con su mensaje; más de 200 pasos; errores de un paso con su índice, `steps[1].kind`; campos del pipeline); los 229 tests en verde.
- **Decisiones:**
  - un único DTO para petición y respuesta; `version` solo la pone el servidor (cada guardado de los pasos crea una versión, A6.2);
  - máximo 200 pasos por pipeline;
  - el contrato comprueba solo la forma; que existan los tokens, ids y refs lo comprueba el servidor al guardar (400).
- **Commit:** `[A6.1]`, con push de `v2`
- **Siguiente:** A6.2 `PipelineVersionDTO`, `CurrentVersionDTO`, `BatchConfigDTO` → esperando ROGER

### [A6.2] PipelineVersionDTO, CurrentVersionDTO, BatchConfigDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.pipeline`:
  - `PipelineVersionDTO(pipelineId, version, steps, current, createdAt)`: una versión guardada de los pasos (`GET /pipelines/{id}/versions`), solo respuesta; los pasos se validan en cascada;
  - `CurrentVersionDTO(pipelineId, version)`: cuerpo y respuesta de `PUT /pipelines/{id}/current-version` (tabla `pipeline_current_version` de v1); en la petición solo se lee `version` (≥ 1); `of(version)` para los clientes;
  - `BatchConfigDTO(chunkSize, parallelism)`: cuerpo opcional de `POST /pipelines/{id}/execute` para `runBatch` (R2 §7); ambos campos opcionales, con `chunkSizeOrDefault()` y `parallelismOrDefault()`.
- **Clases / archivos:** los tres DTOs y `PipelineVersionDTOTest.java`
- **Verificación:** `PipelineVersionDTOTest` 5/5 (JSON documentado de la versión en ambos sentidos; campos de la versión y error de un paso con su índice; petición y respuesta de la versión actual; configuración por lotes con y sin valores, y sus valores por defecto; límites); los 234 tests en verde.
- **Decisiones:**
  - en v2 una versión es una **copia inmutable de los pasos**, creada en cada guardado y numerada desde 1. La tabla `pipeline_versions` de v1 guardaba otra cosa (operación, entradas y salida de una ejecución); G1.2 la adaptará a esto;
  - volver a una versión anterior está permitido y no borra las nuevas; una versión inexistente es 404;
  - `PipelineVersionDTO` lleva `current` para que el cliente no tenga que pedir la versión actual aparte;
  - lotes: 10 000 muestras o filas por chunk por defecto (máximo 10 000 000); paralelismo 1 por defecto y 16 como máximo (el servidor puede usar menos si tiene menos hilos). Sin cuerpo, el pipeline se ejecuta de una sola vez.
- **Commit:** `[A6.2]`, con push de `v2`
- **Siguiente:** A6.3 `ScenarioDTO`, `ScenarioEntityDTO`, `ScenarioRunDTO` → esperando ROGER

### [A6.3] ScenarioDTO, ScenarioEntityDTO, ScenarioRunDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.scenario` (ScenarioManager; tablas `scenarios`, `scenario_entities` y `scenario_runs` de v1):
  - `ScenarioDTO(id, name, description, projectId, stackSnapshot, parameters, golden, goldenRunId, createdAt)`: snapshot del stack (hasta 256 `StackElementDTO`, validados en cascada) y parámetros; `golden` y `goldenRunId` solo en respuestas (los pone `PUT /scenarios/{id}/golden`); `request(...)` para los clientes;
  - `ScenarioEntityDTO(id, entityType, entityId, role)`: lo que usa el escenario; `entityType` `SIGNAL`, `DATASET`, `FILE`, `PIPELINE` o `MODEL`; `role` opcional (≤ 100), p. ej. `main`, `input`, `reference`;
  - `ScenarioRunDTO(id, scenarioId, jobId, status, userId, outputs, metrics, error, startedAt, finishedAt)`: una ejecución (job `ML_SCENARIO` o parte de `SCENARIO_REGRESSION`), solo respuesta; `status` con los estados de job; `finished()`.
- **Clases / archivos:** los tres DTOs y `ScenarioDTOTest.java`
- **Verificación:** `ScenarioDTOTest` 6/6 (JSON documentado del escenario y de la ejecución en ambos sentidos; petición con y sin elementos; campos, límite del snapshot y error de un elemento con su índice; los cinco tipos de entidad; ejecución en curso y fallida con `error`); los 240 tests en verde.
- **Decisiones:**
  - el escenario no tiene `pipelineId`: el pipeline, igual que los datos y los modelos, es una **entidad** (`PIPELINE`, rol `main`), como en v1; G4.2 define cómo la usa la ejecución;
  - golden = el escenario tiene una **ejecución de referencia** (`goldenRunId`); la regresión vuelve a ejecutarlo y compara con esa ejecución;
  - el resultado de una ejecución es el **stack final** (`outputs`) más `metrics` con nombre: es lo que A6.4 compara con tolerancia; un fallo lleva `ErrorDTO`;
  - snapshot de como máximo 256 elementos (la profundidad de stack por defecto).
- **Commit:** `[A6.3]`, con push de `v2`
- **Siguiente:** A6.4 `ScenarioCompareDTO` → esperando ROGER

### [A6.4] ScenarioCompareDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.scenario`:
  - `ScenarioCompareDTO(runA, runB, equal, differenceCount, differences, tolerance)`: respuesta de `GET /scenarios/{id}/runs/{a}/compare/{b}?tolerance=` y lo que guarda la regresión (`SCENARIO_REGRESSION`) por cada escenario golden; `truncated()`;
  - `ScenarioDifferenceDTO(path, a, b, delta)`: un punto donde las ejecuciones difieren (`outputs[0].value[3]`, `outputs[0].type`, `metrics.inertia`, o `outputs` si los stacks tienen distinta profundidad); `delta = |a − b|` solo si ambos son números.
- **Clases / archivos:** los dos DTOs y `ScenarioCompareDTOTest.java`
- **Verificación:** `ScenarioCompareDTOTest` 5/5 (JSON documentado en ambos sentidos; ejecuciones iguales; diferencias de cada clase, también con un lado vacío; lista truncada a 100; campos y error de una diferencia con su índice); los 245 tests en verde.
- **Decisiones:**
  - se comparan `outputs` (elemento a elemento: tipo y valor) y `metrics`; dos números son iguales si `|a − b| ≤ tolerance` (**tolerancia absoluta**, por defecto 1e-9); el resto debe coincidir exactamente. Una tolerancia relativa se puede añadir en G4.3 si hace falta;
  - se listan como máximo 100 diferencias, en orden de ruta; `differenceCount` (campo añadido al roadmap) da el total, para saber si la lista está truncada; `equal` equivale a `differenceCount == 0`.
- **Commit:** `[A6.4]`, con push de `v2`
- **Siguiente:** A6.5 `ArchiveDTO`, `RollbackDTO` → esperando ROGER

### [A6.5] ArchiveDTO, RollbackDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.archive` (Archiving; tabla nueva `archives`, G5):
  - `ArchiveDTO(id, entityType, entityId, version, description, content, sizeBytes, createdBy, createdAt, expiresAt)`: una versión archivada; `entityType` `PIPELINE`, `SCENARIO` o `JOB_RESULT`; `content` es el JSON de la entidad (un `PipelineDTO`, `ScenarioDTO` o `JobResultDTO` según el tipo) y solo va en `GET /archives/{id}`; la lista usa `withoutContent()`; `restorable()`;
  - `RollbackDTO(reason, archiveId, entityType, entityId, backupArchiveId, newVersion, rolledBackAt)`: cuerpo opcional (solo `reason`) y respuesta de `POST /archives/{id}/rollback`.
- **Clases / archivos:** los dos DTOs y `ArchiveDTOTest.java`
- **Verificación:** `ArchiveDTOTest` 6/6 (JSON documentado de la lista; `content` convertido de vuelta a `PipelineDTO`; solo pipelines y escenarios se restauran; campos del archivo; petición y respuesta del rollback; campos del rollback); los 251 tests en verde.
- **Decisiones:**
  - archivar lo hace solo el servidor (antes de cada cambio y tras cada resultado): no hay `POST /archives`;
  - `content` como `Object` con el tipo en `entityType`, igual que `JobResultDTO.result`: sin anotaciones de Jackson;
  - un rollback **nunca borra**: primero archiva el estado actual (`backupArchiveId`, así el rollback se puede deshacer) y después guarda el contenido archivado como estado nuevo (en un pipeline, una versión nueva que pasa a ser la actual); un resultado de job no se restaura (409);
  - la retención borra los archivos antiguos; `expiresAt` dice cuándo (`null` = nunca). El periodo se configura en G5.2.
- **Commit:** `[A6.5]`, con push de `v2`. Cierra el milestone A6.
- **Siguiente:** A7.1 `WindowSpecDTO(type, unit, size, slide)` → esperando ROGER

### [A7.1] WindowSpecDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.stream` (grupo I; StreamProcessor y ventanas):
  - `WindowSpecDTO(type, unit, size, slide)`: `type` `TUMBLING` o `SLIDING`; `unit` `COUNT` (puntos) o `MILLISECONDS` (tiempo según el timestamp de los puntos); fábricas `tumblingCount` y `slidingTime`; `slideOrSize()`;
  - `@ConsistentWindow`: reglas entre campos, a nivel de clase, cada una informada sobre su campo: `size` ≤ 1 000 000 puntos o ≤ 7 días en ms (`size`); `SLIDING` necesita `slide` ≤ `size`, `TUMBLING` no lleva `slide` o lo lleva igual a `size` (`slide`).
- **Clases / archivos:** `WindowSpecDTO`, `ConsistentWindow` y `WindowSpecDTOTest.java`
- **Verificación:** `WindowSpecDTOTest` 5/5 (los dos ejemplos documentados; casos límite permitidos; `slide` según el tipo, con su mensaje; límite de `size` por unidad, con dos errores a la vez; campos sueltos); los 256 tests en verde.
- **Decisiones:**
  - dos unidades bastan: `COUNT` para audio (bloques de muestras) y `MILLISECONDS` para trading (velas, últimas N horas); el tiempo se mide con los timestamps de los puntos, no con el reloj del servidor;
  - una ventana `SLIDING` con `slide = size` es válida (equivale a `TUMBLING`); `slide > size` no se permite, porque dejaría puntos sin ventana;
  - límites: 1 000 000 puntos y 7 días por ventana (el `Buffer` de I1.2 es acotado).
- **Commit:** `[A7.1]`, con push de `v2`
- **Siguiente:** A7.2 `StreamDTO(name, sourceType, window, pipelineId, retention, state)` → esperando ROGER

### [A7.2] StreamDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.stream`:
  - `StreamDTO(id, name, description, sourceType, window, pipelineId, retentionDays, state, createdAt)`: un stream (`/streams`, tabla nueva `streams`); `sourceType` `REST` (`POST /streams/{id}/events`), `WEBSOCKET` (`/ws/streams/{id}/ingest`) o `JMS`; `window` validada en cascada (`@ConsistentWindow` incluida); `pipelineId` obligatorio; `state` `CREATED`, `RUNNING`, `STOPPED` o `FAILED`, solo en respuestas; `request(...)`, `retentionDaysOrDefault()` y `running()`.
- **Clases / archivos:** `StreamDTO` y `StreamDTOTest.java`
- **Verificación:** `StreamDTOTest` 5/5 (JSON documentado en ambos sentidos; petición con cada fuente; los cuatro estados y uno inválido; campos y límites; errores de la ventana con su ruta, `window.slide`); los 261 tests en verde.
- **Decisiones:**
  - `retention` del roadmap pasa a ser **`retentionDays`**: días que se guardan los resultados de las ventanas (1–3650, por defecto 7); los puntos de entrada no se guardan, solo viven en el `Buffer`;
  - fuentes de v1 (REST, WebSocket, JMS); las fuentes de mercado en vivo y Kafka/RabbitMQ se añadirán al patrón en I4;
  - `state` solo cambia con `start`/`stop` o por fallo; un stream en marcha hay que pararlo antes de modificarlo (409);
  - cada ventana ejecuta el pipeline entero; su primer paso `LOAD` carga la ventana (lo concreta I1.3).
- **Commit:** `[A7.2]`, con push de `v2`
- **Siguiente:** A7.3 `StreamEventBatchDTO` y `StreamResultDTO` → esperando ROGER

### [A7.3] StreamEventBatchDTO y StreamResultDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.stream`:
  - `StreamPointDTO(timestamp, values)`: un punto; `timestamp` en epoch ms (opcional en ventanas `COUNT`, obligatorio en `MILLISECONDS`, lo comprueba el servidor); `values` de 1 a 64 canales; fábricas `of` y `untimed`;
  - `StreamEventBatchDTO(points)`: cuerpo de `POST /streams/{id}/events` y mensaje de `/ws/streams/{id}/ingest`; de 1 a 10 000 puntos, validados en cascada;
  - `StreamResultDTO(streamId, windowIndex, windowStart, windowEnd, pointCount, outputs, metrics, error, producedAt)`: resultado de una ventana (`/ws/streams/{id}/results` y `GET /streams/{id}/results`); `succeeded()`.
- **Clases / archivos:** los tres DTOs y `StreamEventBatchDTOTest.java`
- **Verificación:** `StreamEventBatchDTOTest` 6/6 (JSON documentado del lote en ambos sentidos; puntos de audio sin timestamp; **límite de lote**: 10 000 sí, 10 001 no, vacío y nulo no; puntos inválidos con su índice y límite de canales; JSON documentado del resultado; ventana por cantidad y ventana fallida); los 267 tests en verde.
- **Decisiones:**
  - **`timestamp` como epoch ms (número)**, excepción a la regla de fechas ISO del contrato: los puntos llegan a mucha frecuencia y las ventanas calculan con él;
  - un lote se acepta entero o nada (400 si un punto es inválido, 409 si el stream no está `RUNNING`); la respuesta es `202` y las ventanas se procesan después; si el buffer está lleno se aplica su política de descarte (I1.2);
  - `windowStart`/`windowEnd` (exclusivo) en la unidad de la ventana: posición de punto en `COUNT`, epoch ms en `MILLISECONDS`;
  - el resultado de una ventana es como el de un escenario (`outputs` + `metrics`, o `error`); una ventana fallida no para el stream.
- **Commit:** `[A7.3]`, con push de `v2`
- **Siguiente:** A7.4 `AlertRuleDTO`, `AlertDTO` → esperando ROGER

### [A7.4] AlertRuleDTO, AlertDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.alert` (tablas nuevas `alert_rules` y `alert_events`):
  - `AlertRuleDTO(id, name, streamId, metric, condition, threshold, severity, cooldownSeconds, enabled)`: regla de umbral (`/alert-rules`); `condition` `GT`, `LT` o `RATE`; `severity` `INFO`, `WARNING` o `CRITICAL`; `forStream(...)`, `cooldownSecondsOrDefault()` y `active()`;
  - `@NonNegativeRate`: restricción a nivel de clase, informada sobre `threshold`: en `RATE` el umbral no puede ser negativo;
  - `AlertDTO(id, ruleId, ruleName, streamId, windowIndex, metric, condition, threshold, value, severity, message, state, triggeredAt, acknowledgedBy, acknowledgedAt)`: alerta disparada (`GET /alerts`, `/ws/alerts`); `state` `OPEN` o `ACKNOWLEDGED`; `acknowledged()`.
- **Clases / archivos:** `AlertRuleDTO`, `NonNegativeRate`, `AlertDTO` y `AlertDTOTest.java`
- **Verificación:** `AlertDTOTest` 6/6 (JSON documentado de la regla y de la alerta en ambos sentidos; valores por defecto; regla de métrica del servidor sin stream; umbral de `RATE` negativo rechazado con su mensaje, 0 aceptado; campos y límites; alerta reconocida y alerta del servidor); los 273 tests en verde.
- **Decisiones:**
  - la métrica es una de las `metrics` de los resultados de ventana si hay `streamId`, o una métrica del servidor (grupo K, monitor) si no la hay: un solo tipo de regla para los dos usos;
  - `RATE` = cambio absoluto respecto a la lectura anterior, `|v − v_prev| > threshold`;
  - `cooldownSeconds` (añadido al roadmap; por defecto 60, máximo 1 día) evita una alerta por ventana mientras la métrica siga alta;
  - la alerta **copia** los datos de la regla al dispararse, para que cambiar la regla no cambie el historial;
  - `PUT /alerts/{id}/ack` sin cuerpo e idempotente; devuelve la alerta reconocida.
- **Commit:** `[A7.4]`, con push de `v2`. Cierra el milestone A7.
- **Siguiente:** A8.1 `ModelDTO` y `ModelFileDTO` → esperando ROGER

### [A8.1] ModelDTO y ModelFileDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.model` (grupo H; R2 §8; tablas `models` y `model_files` de v1):
  - `ModelDTO(id, name, description, origin, algorithm, status, version, metrics, createdAt)`: `origin` `MERLABCORE` (algoritmo clásico, se entrena y usa aquí) o `MODELFORGE` (se entrena en el Mac mini y se usa por su API remota); `status` `CREATED`, `TRAINING`, `READY` o `FAILED`; `version` = número del último entrenamiento correcto; `request(...)`, `usable()` y `remote()`;
  - `ModelFileDTO(id, modelId, version, format, fileId, sizeBytes, createdAt)`: enlaza un archivo guardado (`/files`) con una versión del modelo; `format` en minúsculas (`json`, `onnx`, `safetensors`, `gguf`…); `attach(fileId, format)`.
- **Clases / archivos:** los dos DTOs y `ModelDTOTest.java`
- **Verificación:** `ModelDTOTest` 6/6 (JSON documentado del modelo en ambos sentidos; petición y modelo remoto en entrenamiento; los cuatro estados; campos y límites; JSON documentado del archivo, `attach` y formatos válidos; campos y formatos inválidos); los 279 tests en verde.
- **Decisiones:**
  - `status` y `version` añadidos al roadmap: `status` es el ciclo de vida y `version` lo que devolverá `PredictResultDTO.modelVersion` (A8.3); un modelo sirve para predecir desde el primer entrenamiento correcto, aunque el siguiente falle;
  - `origin` no se puede cambiar después de crear el modelo (409);
  - **los binarios no van en la BD** (v1 tenía `LONGBLOB`): el archivo es un `StoredFileDTO` en disco y `ModelFileDTO` solo lo enlaza; se descarga con `GET /files/{fileId}/content`. G/H adaptarán la tabla `model_files`.
- **Commit:** `[A8.1]`, con push de `v2`
- **Siguiente:** A8.2 `TrainRequestDTO(datasetRef, algorithm, params)` → esperando ROGER

### [A8.2] TrainRequestDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.model`:
  - `TrainRequestDTO(datasetRef, algorithm, params)`: cuerpo de `POST /models/{id}/train` (respuesta `202` con un job); `datasetRef` `dataset:<id>`, `signal:<id>` o `file:<id>` (mismo formato de id que `StackElementDTO.REF_PATTERN`); `algorithm` opcional (1–100); `params` opcional, como máximo 100 opciones; `of(...)` y `dataKind()`.
- **Clases / archivos:** `TrainRequestDTO` y `TrainRequestDTOTest.java`
- **Verificación:** `TrainRequestDTOTest` 4/4 (JSON documentado; los tres tipos de datos; diez refs inválidas, incluidas `model:2`, id 0, ceros delante, espacios, mayúsculas y 20 cifras; límites de `algorithm` y `params`); los 283 tests en verde.
- **Decisiones:**
  - el job depende del origen del modelo: `ML_ALGORITHM` en este servidor para `MERLABCORE`, `MODELFORGE_TRAIN` para `MODELFORGE` (solo envía la orden al Mac mini y la sigue); un modelo que ya está entrenando da 409;
  - `algorithm` no elige algoritmo (el modelo ya lo tiene): es una **comprobación**; si no coincide con el del modelo, 409. Así un cliente no entrena el modelo equivocado por error;
  - un `file:` como datos de entrenamiento tiene sentido sobre todo para ModelForge (p. ej. un archivo con audios); el servidor rechaza lo que el algoritmo no admita (400).
- **Commit:** `[A8.2]`, con push de `v2`
- **Siguiente:** A8.3 `PredictRequestDTO` y `PredictResultDTO` → esperando ROGER

### [A8.3] PredictRequestDTO y PredictResultDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.model`:
  - `PredictRequestDTO(inputs, version)`: cuerpo de `POST /models/{id}/predict`; de 1 a 64 `StackElementDTO` (valores o refs), validados en cascada; `version` opcional (la última si falta); `of(...)`;
  - `PredictResultDTO(modelId, modelVersion, outputs, latencyMs)`: respuesta inmediata; `top()`.
- **Clases / archivos:** los dos DTOs y `PredictDTOTest.java`
- **Verificación:** `PredictDTOTest` 5/5 (JSON documentado de petición y resultado en ambos sentidos; petición con ref y versión; límites de entradas, versión y ref inválida con su índice; resultado vacío y campos); los 288 tests en verde. Un primer intento falló solo por formato: Jackson escribe `0.0007` como `7.0E-4` (JSON válido); el ejemplo usa ahora `0.012`.
- **Decisiones:**
  - la predicción es **síncrona** (sin job): para datos grandes se pasan refs; `MERLABCORE` predice aquí, `MODELFORGE` por su API remota (503 `ENGINE_NOT_INSTALLED` sin el perfil `modelforge`); un modelo nunca entrenado da 409;
  - `version` opcional en la petición (añadido al roadmap), para repetir una predicción con una versión concreta (escenarios, regresión);
  - `modelId` añadido a la respuesta; `latencyMs` incluye la llamada remota en ModelForge.
- **Commit:** `[A8.3]`, con push de `v2`
- **Siguiente:** A8.4 `ModelForgeStatusDTO(installed, reachable, version, queue)` → esperando ROGER

### [A8.4] ModelForgeStatusDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.model`:
  - `ModelForgeStatusDTO(installed, reachable, version, queue, message, checkedAt)`: respuesta de `GET /modelforge/status`; `notInstalled(checkedAt)` y `usable()`;
  - corrección de texto en `PredictRequestDTO` (A8.3): decía «no job»; H2.3 prevé también una variante con job `ML_PREDICT` (respuesta `202` y el mismo `PredictResultDTO` como resultado del job). El DTO no cambia.
- **Clases / archivos:** `ModelForgeStatusDTO`, `ModelForgeStatusDTOTest.java`; javadoc de `PredictRequestDTO`
- **Verificación:** `ModelForgeStatusDTOTest` 3/3 (JSON documentado en ambos sentidos; sin adaptador y con el Mac mini sin responder; campos y límites); los 291 tests en verde.
- **Decisiones:**
  - `/modelforge/status` responde **siempre 200**, también sin el perfil `modelforge` (`installed=false`), para que un cliente pueda preguntar antes de entrenar; el resto de llamadas a ModelForge sí dan 503 `ENGINE_NOT_INSTALLED`;
  - `version` y `queue` vienen de ModelForge, así que solo se conocen si responde; `queue` = entrenamientos en espera o en curso allí;
  - `message` añadido al roadmap para decir por qué no se puede usar; la dirección de ModelForge nunca se muestra.
- **Commit:** `[A8.4]`, con push de `v2`. Cierra el milestone A8.
- **Siguiente:** A9.1 `RagRequestDTO(useCaseId, sessionId, userInput, orchestrationMode)` → esperando ROGER

### [A9.1] RagRequestDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.rag` (grupo J; misma forma que `QueryRequest` de CL §3.2, código propio):
  - `RagRequestDTO(useCaseId, sessionId, userInput, orchestrationMode)`: cuerpo de `POST /rag/query`; `useCaseId` ≤ 100; `sessionId` sin espacios, ≤ 100, lo elige el cliente; `userInput` ≤ 20 000 caracteres; `orchestrationMode` opcional (sin él, el flujo por defecto del caso de uso); `of(...)`.
- **Clases / archivos:** `RagRequestDTO` y `RagRequestDTOTest.java`
- **Verificación:** `RagRequestDTOTest` 4/4 (JSON documentado en ambos sentidos; modo opcional, seis modos con forma válida y siete con forma inválida; obligatorios y límites; `sessionId` sin espacios); los 295 tests en verde.
- **Decisiones:**
  - **O1 sigue abierta** (se decide en J3.1): el contrato no fija los valores de `orchestrationMode`, solo su forma (`[A-Z][A-Z0-9_]{0,49}`); tanto los modos de Pegasus (`LLM_DIRECT`, `SIMPLE_RAG`, `FULL_RAG`, `DIAGNOSTIC_SMOKE`) como posibles alias (`SIMPLE`, `GRAPH`) pasan; un modo desconocido es un 400 del servidor. Así J3.1 decide sin cambiar el contrato;
  - `sessionId` obligatorio, como en el diseño de referencia; sin espacios para poder usarlo en la ruta `/rag/conversations/{sessionId}`;
  - límite de 20 000 caracteres por pregunta.
- **Commit:** `[A9.1]`, con push de `v2`
- **Siguiente:** A9.2 `RagResponseDTO` + `RagArtifactDTO`, `RagErrorDTO`, `RagTraceDTO`, `RagTraceEventDTO`, `RagAuditDTO` → esperando ROGER

### [A9.2] RagResponseDTO y sus partes · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.rag`, con la misma forma y los mismos nombres JSON que `QueryResponse` de CL §3.2 (código propio):
  - `RagResponseDTO(success, valid, useCaseId, outputFormat, finalOutput, artifacts, errors, trace, auditResponse)`: respuesta de `POST /rag/query` y resultado de un job `RAG_QUERY`; `hasErrors()`;
  - `RagArtifactDTO(type, id, score, text)`, `RagErrorDTO(code, message, severity)`, `RagTraceDTO(traceId, flowName, orchestrationMode, events)` con `totalDurationMs()`, `RagTraceEventDTO(operator, type, durationMs)` y `RagAuditDTO(validation, security, quality)`.
- **Clases / archivos:** los seis DTOs y `RagResponseDTOTest.java`
- **Verificación:** `RagResponseDTOTest` 4/4 (forma de referencia en ambos sentidos, con `auditResponse`; ejecución fallida con errores del motor; como resultado de un job `RAG_QUERY` vía `convertValue`; validación en cascada con rutas `artifacts[0].id`, `trace.events[0].durationMs`…); los 299 tests en verde.
- **Decisiones:**
  - el campo JSON se llama **`auditResponse`**, como en la forma de referencia, aunque la clase sea `RagAuditDTO`: compatibilidad de forma por encima de la coherencia de nombres;
  - los valores que vienen de Pegasus (tipos de artefacto, `severity`, `validation`, `security`, tipos de evento) **no se fijan** en el contrato: el adaptador del grupo J los mapea a texto;
  - `RagErrorDTO` son mensajes del motor dentro de una respuesta 200, no el `ErrorDTO` de la API;
  - las listas `artifacts` y `errors` siempre presentes (vacías si no hay nada), para que el cliente no tenga que distinguir `null`.
- **Commit:** `[A9.2]`, con push de `v2`
- **Siguiente:** A9.3 `UseCaseDTO`, `FlowListDTO` → esperando ROGER

### [A9.3] UseCaseDTO, FlowListDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.rag`:
  - `UseCaseDTO(id, title, description, type, defaultFlow, tags)`: un caso de uso de PegasusRAG, con la forma de `UseCaseItem` de referencia;
  - `UseCaseListDTO(useCases)`: respuesta de `GET /rag/usecases`, envuelta como `UseCaseResponse` de referencia (`{"useCases":[…]}`); `find(id)`;
  - `FlowListDTO(flows)`: respuesta de `GET /rag/flows`, nombres de los flows del motor ordenados; `contains(flow)`.
- **Clases / archivos:** los tres DTOs y `UseCaseDTOTest.java`
- **Verificación:** `UseCaseDTOTest` 4/4 (forma de referencia del caso de uso en ambos sentidos; lista envuelta y `find`; campos y validación en cascada con `useCases[0].tags[0]`; lista de flows y `contains`, también con `null`); los 303 tests en verde.
- **Decisiones:**
  - `UseCaseListDTO` añadido al roadmap: el cliente de referencia espera la lista envuelta en `useCases`; sin paginar, el registro es pequeño;
  - los casos de uso se leen del registro del motor; StackFlow no los crea. `type` y `tags` vienen de Pegasus y no se fijan;
  - `tags` siempre presente (vacía si no hay);
  - `find` y `contains` toleran `null` (un `List.of(...).contains(null)` lanzaría NPE).
- **Commit:** `[A9.3]`, con push de `v2`
- **Siguiente:** A9.4 `ConversationDTO`, `ConversationMessageDTO` → esperando ROGER

### [A9.4] ConversationDTO, ConversationMessageDTO (lista y mensajes) · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.rag`, con las formas de referencia de CL §3.2 y §3.9 (código propio):
  - `ConversationDTO(sessionId, exists, memoryConfigured, messageCount, lastActivityEpochMs, state)`: resumen de una conversación (`GET` y `DELETE /rag/conversations/{sessionId}`); `unknown(sessionId, memoryConfigured)`;
  - `ConversationListDTO(memoryConfigured, total, items)`: `GET /rag/conversations`;
  - `ConversationMessageDTO(index, role, content, createdAtEpochMs)` y `ConversationMessagesDTO(sessionId, total, messages)`: `GET /rag/conversations/{sessionId}/messages?limit=` (por defecto 50, máximo 500); `truncated()`.
- **Clases / archivos:** los cuatro DTOs y `ConversationDTOTest.java`
- **Verificación:** `ConversationDTOTest` 5/5 (forma de referencia de la conversación en ambos sentidos; sesión desconocida o borrada; lista; mensajes en ambos sentidos; mensajes truncados, lista vacía y validación en cascada); los 308 tests en verde.
- **Decisiones:**
  - se mantienen los **tiempos en epoch ms** (`lastActivityEpochMs`, `createdAtEpochMs`) de la forma de referencia, como excepción a la regla de fechas ISO, por compatibilidad;
  - una sesión desconocida **no es un error**: `exists=false`, `messageCount=0`; tras borrar, `exists=false`;
  - listar necesita memoria recorrible (Redis); con memoria en RAM el endpoint responde `409 CAPABILITY_NOT_SUPPORTED` (CL §3.9);
  - `role` y `state` vienen del motor y no se fijan; `content` puede ser vacío pero no nulo;
  - mensajes: los últimos `limit`, del más antiguo al más nuevo; `total` dice cuántos hay.
- **Commit:** `[A9.4]`, con push de `v2`
- **Siguiente:** A9.5 `RunLogDTO`, `RunLogEntryDTO`, `RunLogAnalysisDTO` → esperando ROGER

### [A9.5] RunLogDTO, RunLogEntryDTO, RunLogAnalysisDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.rag` (CL §3.9; análisis según `RunLogSummary` del miniserver de Pegasus, solo leído):
  - `RunLogDTO(id, flowName, useCaseId, status, startedAt, durationMs, entries)`: `GET /rag/run-logs/{id}` con entradas; `withoutEntries()` para la lista;
  - `RunLogEntryDTO(seq, timestamp, level, operator, message)`;
  - `RunLogListDTO(items)`: `GET /rag/run-logs?limit=` (por defecto 20, máximo 200), del más reciente al más antiguo;
  - `RunLogAnalysisDTO(id, runId, timestamp, useCaseId, sessionId, command, status, valid, durationMs, model, guardrailStatus, sources, errors)`: `GET /rag/run-logs/{id}/analysis`; `hasErrors()`.
- **Clases / archivos:** los cuatro DTOs y `RunLogDTOTest.java`
- **Verificación:** `RunLogDTOTest` 6/6 (JSON documentado del log en ambos sentidos; lista sin entradas; `id` nunca es una ruta: `../secret`, `logs/run.md`, `C:\logs\run.md` rechazados; validación en cascada de entradas; JSON documentado del análisis; análisis fallido y campos); los 314 tests en verde.
- **Decisiones:**
  - `RunLogListDTO` añadido al roadmap (forma de referencia `RunLogListResponse`, envuelta en `items`);
  - **`id` es un nombre, nunca una ruta** (sin `/` ni `\`), y el análisis no devuelve la ruta del archivo (el `RunLogSummary` de Pegasus sí la tiene): evita recorrer directorios;
  - el análisis por REST **solo lee**; el miniserver además lo guardaba en un archivo, eso no se hace;
  - los textos del motor (`status`, `level`, `guardrailStatus`, `model`) no se fijan.
- **Nota para el grupo J:** `RunLogAnalyzerService` y `RunLogSummary` son **package-private** en `pegasus.devapp.miniserver`: el adaptador no puede usarlos y necesitará su propio lector de logs (sin modificar MerLabRAG).
- **Commit:** `[A9.5]`, con push de `v2`
- **Siguiente:** A9.6 `RagIndexingDTO`, `RagExportDTO(format: JSON|CSV, target)` → esperando ROGER

### [A9.6] RagIndexingDTO, RagExportDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.rag`:
  - `RagIndexingDTO(collection, fileIds, rebuild, options)`: cuerpo de `POST /rag/indexing` (ADMIN; respuesta `202` con un job `RAG_INDEXING`); `collection` en minúsculas, cifras, `-` y `_` (≤ 100); de 1 a 1000 archivos guardados; `add(...)` y `rebuildOrDefault()`;
  - `RagExportDTO(format, target, name, ref)`: cuerpo y respuesta de `POST /rag/runs/{jobId}/export`; `format` `JSON` o `CSV`; `target` `DATASET` o `FILE`; `ref` (`dataset:<id>` o `file:<id>`) solo en la respuesta; `request(...)` y `created(ref)`.
- **Clases / archivos:** los dos DTOs y `RagIndexingExportDTOTest.java`
- **Verificación:** `RagIndexingExportDTOTest` 4/4 (JSON documentado del indexado y valor por defecto de `rebuild`; seis nombres de colección inválidos, límites de archivos y archivo vacío con su índice; petición y respuesta de la exportación; formato, destino, nombre y refs inválidos); los 318 tests en verde.
- **Decisiones:**
  - indexado: los archivos se suben antes (`/files`) y aquí se nombran por id; `rebuild=true` vacía la colección antes; las `options` van tal cual al motor. **Cómo indexa Pegasus se decide en el spike J4.4**: el contrato solo fija la forma;
  - exportación: es el **único puente** entre PegasusRAG y MerLabCore (R2 §9). Solo jobs `RAG_QUERY` o `RAG_SCENARIO` `COMPLETED` (409 si no); respuesta `201` con `ref` listo para un paso `LOAD`; `JSON` = la `RagResponseDTO` entera, `CSV` = una fila por artefacto (`type`, `id`, `score`, `text`).
- **Commit:** `[A9.6]`, con push de `v2`. Cierra el milestone A9.
- **Siguiente:** A10.1 `ComponentDTO` y `MetricsDTO` → esperando ROGER

### [A10.1] ComponentDTO y MetricsDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `contract.admin` (grupo K; RU Anexo A.3):
  - `ComponentDTO(name, kind, status, version, detail, properties, checkedAt)`: un componente de `GET /admin/components` (ADMIN); `kind` `ENGINE`, `DATABASE`, `STORAGE`, `MESSAGING` o `PLUGIN`; `status` con los mismos valores que `ComponentHealthDTO`; `toHealth()` da la vista pública de `/health/ready`;
  - `MetricsDTO(takenAt, values)`: `GET /admin/metrics` (ADMIN), métricas como números con nombre; nueve nombres estándar (`jvm.heap.used.bytes`, `jvm.heap.max.bytes`, `jvm.threads`, `jvm.uptime.seconds`, `jobs.pending`, `jobs.running`, `jobs.failed.total`, `streams.running`, `stack.sessions`) en `STANDARD`; `value(name)` y `complete()`.
- **Clases / archivos:** los dos DTOs y `ComponentMetricsDTOTest.java`
- **Verificación:** `ComponentMetricsDTOTest` 5/5 (JSON documentado del componente y `toHealth()`; componentes `NOT_INSTALLED` y `DOWN`, campos; JSON documentado de las métricas; métricas extra y métricas que faltan; claves vacías y valores nulos rechazados); los 323 tests en verde.
- **Decisiones:**
  - `ComponentDTO` es la **vista de administración** de `ComponentHealthDTO` (A1): mismo `name` y `status`, más versión y ajustes; `properties` solo lleva ajustes que se pueden mostrar, **nunca contraseñas, claves ni tokens**;
  - métricas como **mapa de nombres con punto**, no como campos fijos: el spike K1.1 decide cómo se recogen y se pueden añadir más sin cambiar el contrato; los nueve estándar siempre están;
  - **los mismos nombres** son los que vigila una regla de alerta sin stream (`AlertRuleDTO.metric`, A7.4), y los que Prometheus lee de `/metrics` de WildFly;
  - todos los valores son `Double` (Jackson escribe `84.0`, no `84`).
- **Commit:** `[A10.1]`, con push de `v2`
- **Siguiente:** A10.2 `PluginDTO`, `PluginRegisterDTO` → esperando ROGER

### [A10.2] PluginDTO, PluginRegisterDTO · 05.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `contract.plugin` (grupo L; PluginManager v1):
  - `PluginRegisterDTO(fileId, sha256, enable)`: cuerpo de `POST /admin/plugins` (ADMIN); el JAR se sube antes (`/files`); `sha256` de 64 hex en minúsculas; `enableOrDefault()`;
  - `PluginDTO(id, name, version, kinds, provides, fileName, sha256, state, message, registeredAt)`: un plugin registrado; `kinds` `OPERATION` y/o `IMPORTER`; `state` `REGISTERED`, `ENABLED`, `DISABLED` o `FAILED`; `active()`.
- **Corrección de documentación:** Q0.7 llamaba **DA-005** a la decisión WildFly/Quarkus, pero DA-005 ya es la de los nombres de job (A3). La decisión futura pasa a ser **DA-006** en ROADMAP (Q0.7 y DoD de Q0) y TRACKING. No se decide nada.
- **Clases / archivos:** los dos DTOs y `PluginDTOTest.java`; `ROADMAP.md` y `TRACKING.md` (id de la decisión)
- **Verificación:** `PluginDTOTest` 5/5 (registro en ambos sentidos y `enable` por defecto; seis checksums inválidos: vacío, mayúsculas, 63 y 65 cifras, letra no hex, prefijo; JSON documentado del plugin; los cuatro estados y los dos tipos, plugin fallido; campos y elementos de lista); los 328 tests en verde.
- **Decisiones:**
  - **registrar es aprobar**: el admin da el SHA-256 que espera y el servidor solo registra el JAR si coincide (409 si no); solo se cargan checksums aprobados (L1.3), así que un JAR cambiado después no se carga;
  - sin `enable`, el plugin queda `REGISTERED` hasta `POST /admin/plugins/{id}/enable`;
  - un plugin añade operaciones (`source=PLUGIN` en `/operations`) o formatos de importación; nunca sustituye a MerLabCore.
- **Commit:** `[A10.2]`, con push de `v2`. **Cierra el milestone A10 y el grupo A** (DoD: `stackflow-api-contract` completo salvo Merlynix, grupo N): 328 tests.
- **Siguiente:** Q0.1 (spike Quarkus). Según el roadmap, el grupo Q va **después de que funcione el trading T1** (proyecto `merlab-trading`, siguiente paso T1.1.1) y **antes** del grupo B → esperando decisión de la usuaria

### [Q0.1] Spike: versión de Quarkus, extensiones e IDE · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** comprobado en las fuentes oficiales (blog de Quarkus y POMs de Maven Central `io.quarkus:quarkus-parent` y `quarkus-bom` 3.40.2), y en este PC. No hay código.
- **Hallazgo principal:** **Quarkus 4.0** (25.11.2026, hoy 4.0.1) **exige Java 21** («Java 17 is not supported anymore»; recomienda Java 25). Para Java 17 la rama es **3.x LTS**:
  | LTS | Soporte hasta | Nota |
  |---|---|---|
  | 3.33 | fin de marzo de 2027 | más antigua |
  | **3.40** (hoy **3.40.2**, 02.12.2026) | **fin de septiembre de 2027** | la última LTS 3.x publicada |
  | 4.x | — | Java 21 mínimo; la primera LTS 4.x se espera hacia marzo de 2027 (sin confirmar) |
- **Versiones dentro de 3.40.2** (leídas del BOM):
  | Pieza | 3.40.2 | WildFly 36 / nuestro build |
  |---|---|---|
  | Bytecode | `maven.compiler.release` 17 | 17 |
  | Jakarta REST | 3.1.0 (RESTEasy 6.2) | 3.1 |
  | Bean Validation | 3.1.1 (Hibernate Validator 9.1) | 3.0.2 (HV 8.0) |
  | CDI | 4.1.0 | 4.0 |
  | Persistence | 3.2.0 (Hibernate ORM 7.4) | 3.1 |
  | Jackson | 2.21 | 2.18 (tests del contrato) |
  | MariaDB JDBC | 3.5.11 | — |

  Los paquetes `jakarta.*` son los mismos y las versiones nuevas son compatibles hacia atrás, así que **`stackflow-api-contract` y `stackflow-domain` se reutilizan sin cambios** (se confirma en Q0.2).
- **Extensiones elegidas** (todas en el BOM 3.40.2):
  - `quarkus-rest` + `quarkus-rest-jackson`: REST con Jackson;
  - `quarkus-hibernate-validator`: valida los DTOs del contrato;
  - `quarkus-hibernate-orm` + `quarkus-jdbc-mariadb`: BD (Q0.4);
  - `quarkus-smallrye-openapi`: OpenAPI y Swagger UI;
  - `quarkus-smallrye-health`: `/q/health/ready`;
  - **opcional**, solo si se aprueba la propuesta de abajo: `quarkus-rest-client-jackson`, el cliente HTTP hacia el proceso de trading.
- **Entorno de este PC:**
  - JDK 17.0.14 (el de siempre); también hay JDK 21.0.2 instalado;
  - Maven 3.9.16;
  - Docker 27.2.

  Como la BD es nuestra MariaDB del puerto 3307, se desactivan los Dev Services (`quarkus.devservices.enabled=false`) para que Quarkus no arranque contenedores por su cuenta.
- **IDE:**
  - las herramientas de Quarkus para Eclipse (JBoss Tools) llegaron a su fin de vida en agosto de 2025;
  - Quarkus no necesita plugin: es un proyecto Maven y el modo dev se lanza con `mvn quarkus:dev` en una consola;
  - por eso la prueba se hace en **NetBeans**, el mismo IDE que WildFly, más una consola cmd. Así la comparación del IDE es justa;
  - VS Code con la extensión Quarkus de Red Hat queda como opción para comparar el autocompletado de `application.properties`, no como requisito. Así se cambia lo que decía el roadmap («VS Code o IntelliJ»).
- **Decisiones (de este spike):**
  - **Quarkus 3.40.2 LTS con Java 17**, que mantiene la base del proyecto;
  - **dato clave para DA-006:** 3.40 tiene soporte solo hasta septiembre de 2027, así que **elegir Quarkus implica pasar a Java 21 (Quarkus 4) dentro de unos 9 meses**;
  - en la prueba, Q0.6 arranca también el PoC con **JDK 21** (solo en ejecución) y lo anota. MerLabCore compila con `release 17` y funciona en un JDK 21.
- **Propuesta ~~pendiente de ROGER~~ RETIRADA el 07.12.2026 (ver Q0.2):** añadir a Q0 un paso **Q0.3b**, basado en el informe de `merlab-trading` (`docs/HANDOVER_REST_POC.md` y DT-P21, aprobada el 07.12.2026):
  - un **simulador** del `GET /status` del proceso de trading (`api: 1`, token Bearer, errores con forma `ErrorDTO`);
  - un cliente REST en Quarkus que lo llama con token y reintentos, y lo muestra como `ComponentDTO` `trading` (UP, DEGRADED o DOWN);
  - lo mismo se mide después en WildFly (Q0.6);
  - el SDK de Dukascopy **no** entra en ningún servidor.
- **Clases / archivos:** `UMSETZUNGSPLAN.md`, `TRACKING.md`
- **Verificación:** decisión escrita; `mvn clean verify` en verde (sin cambios de código).
- **Fuentes:**
  - [Quarkus 3.40 LTS](https://quarkus.io/blog/quarkus-3-40-released/), [3.40.2](https://quarkus.io/blog/quarkus-3-40-2-released/) y [4.0](https://quarkus.io/blog/quarkus-4-0-released/);
  - POMs de Maven Central `io.quarkus:quarkus-parent:3.40.2` y `io.quarkus:quarkus-bom:3.40.2`;
  - [fin de vida de JBoss Tools](https://tools.jboss.org/blog/announcement-jbosstools-reaches-eol.html).
- **Commit:** `[Q0.1]`, con push de `v2`
- **Siguiente:** Q0.2 proyecto `poc/quarkus` con `host-quarkus` → esperando ROGER (y decisión sobre Q0.3b)

### [Q0.2] Proyecto `poc/quarkus` con `host-quarkus` · 07.12.2026
- **Agente:** Claude
- **Antes del paso:** la usuaria eligió la **opción 2**: la prueba se hace sin la parte de trading, y la propuesta **Q0.3b queda retirada**. El motivo es que WildFly (perfil MicroProfile) y Quarkus llaman a otro servicio con la misma herramienta (MicroProfile REST Client), así que esa parte no ayuda a decidir. La conexión con trading se programa una sola vez y de verdad: T5.1.2 en `merlab-trading` y el cliente en el servidor elegido, sin simulador.
- **Qué se hizo:** proyecto Maven **fuera del build principal**. El `pom.xml` raíz no lo lista, así que `mvn clean verify` no lo compila.
  - `poc/quarkus/pom.xml` (`stackflow-poc-quarkus`, packaging `pom`): importa `quarkus-bom` 3.40.2, fija `release 17` y gestiona las versiones de `stackflow-api-contract` y `stackflow-domain` (2.0.0-SNAPSHOT, desde `~/.m2`).
  - `poc/quarkus/host-quarkus/pom.xml` (`stackflow-host-quarkus`), el equivalente de `stackflow-host-wildfly`:
    - el contrato y el dominio, **sin cambios**;
    - `quarkus-rest-jackson`, `quarkus-hibernate-validator` y `quarkus-smallrye-health`;
    - OpenAPI se añade en Q0.3, y ORM con MariaDB en Q0.4.
  - `application.properties`:
    - puerto **8091** (WildFly usa 8090 y el control de trading 8787);
    - `quarkus.devservices.enabled=false`;
    - **`quarkus.index-dependency`** del contrato y del dominio. Sin esto, Quarkus no ve las clases de esos JAR. Es necesario, por ejemplo, para los validadores propios (`@RefXorValue`, `@LoadFirst`…). Se comprueba en Q0.3.
- **Clases / archivos:** `poc/quarkus/pom.xml`, `poc/quarkus/host-quarkus/pom.xml`, `poc/quarkus/host-quarkus/src/main/resources/application.properties`
- **Verificación:**
  - `mvn install` del build principal en verde;
  - `mvn -f poc/quarkus/pom.xml clean package` → BUILD SUCCESS;
  - `mvn -f poc/quarkus/pom.xml quarkus:dev` arranca: «started in 3.8s» con JDK 23 y **«started in 3.5s» con JDK 17.0.14**, con las features `cdi, hibernate-validator, rest, rest-jackson, smallrye-context-propagation, smallrye-health, vertx`;
  - `/q/health/live` y `/q/health/ready` → `{"status":"UP"}`;
  - el modo dev se paró después.
- **Hallazgo para Q0.6:** en este PC, `JAVA_HOME` apunta a **JDK 23** (Oracle 23.0.1), mientras que `java` en el PATH es **JDK 17**. Maven, y por tanto `quarkus:dev`, usa JDK 23 salvo que se indique otro `JAVA_HOME`. Para que la comparación sea justa, Q0.6 arranca **WildFly y Quarkus con el mismo JDK**: 17, que es la base del proyecto, y después 21. No se ha cambiado ninguna variable del sistema.
- **Cómo lo arranca la usuaria** (consola cmd, desde `C:\merLab\projects\StackFlowServer\stackflow`):
  - una vez: `mvn install -P!pegasus,!modelforge`;
  - después: `mvn -f poc\quarkus\pom.xml quarkus:dev`;
  - abrir `http://localhost:8091/q/health`;
  - `q` en la consola para parar.
- **Decisiones:** `poc/quarkus` es una **carpeta dentro de `v2`** (no una rama): queda junto al código que reutiliza y no toca el build principal. Si DA-006 elige WildFly, se borra en un commit.
- **Commit:** `[Q0.2]`, con push de `v2`
- **Siguiente:** Q0.3 endpoints `/info` y una operación de MerLabCore → esperando ROGER

### [Q0.3] Endpoints `/info` y `fft` de MerLabCore en Quarkus · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `poc/quarkus/host-quarkus`, paquete `com.merlab.stackflow.poc.quarkus`:
  - `port.SignalTransformPort` (Java puro): `fft(List<Double>)` → pares `[re, im]`;
  - `adapter.MerLabCoreSignalTransformAdapter` (Java puro, sin CDI ni EJB): llama a `SignalProcessor.fft` de MerLabCore, el mismo código que la operación RPN `fft`. **MerLabCore no se toca ni se reimplementa**;
  - `rest.EngineProducer`: crea el adaptador como bean CDI (`@Produces @ApplicationScoped`). Es lo que en WildFly hacen los EJB con `new`;
  - `rest.InfoResource`: `GET /info` con el `InfoDTO` del contrato;
  - `rest.OperationResource`: `POST /operations/{token}/execute` con `OperationExecuteDTO` y `OperationResultDTO`. Solo `fft` sobre un `VECTOR` en línea; el resultado es un `COMPLEX_VECTOR`;
  - `rest.ErrorMappers` (`@ServerExceptionMapper`): validación → 400 `VALIDATION_FAILED`, argumento inválido → 400 `BAD_REQUEST`, operación desconocida → 404 `NOT_FOUND`, todos con forma de `ErrorDTO`;
  - en el POM: `merlab-core` 0.1.0-SNAPSHOT desde `~/.m2` (JAR instalado el 07.12.2026) y `quarkus-smallrye-openapi`.
- **`application.properties`:**
  - `quarkus.rest.path=/stackflow/api/v1`: **la misma URL base que WildFly**, para que los IT de caja negra (Q0.5) sirvan para los dos;
  - `quarkus.jackson.serialization-inclusion=non-null` y `fail-on-unknown-properties=true`: el mismo JSON que los tests del contrato. **Quarkus por defecto escribe los `null` y acepta campos desconocidos**;
  - `quarkus.default-locale=en`: sin esto, los mensajes de validación salían **en alemán**, el idioma de Windows. A WildFly le pasará lo mismo y lo resolverá el grupo B.
- **Verificación** (modo dev con JDK 17, arranca en 3,9 s):
  - `GET /stackflow/api/v1/info` → `{"version":"2.0.0-SNAPSHOT","engines":{"merlabcore":"UP","pegasus":"NOT_INSTALLED","modelforge":"NOT_INSTALLED"},"counts":{"rpnOperations":1}}`;
  - `fft` de `[1,0,0,0]` → `[[1.0,0.0],[1.0,0.0],[1.0,0.0],[1.0,0.0]]`, correcto (un impulso da un espectro plano);
  - `fft` de `[0,1,0,-1]` → bins `0`, `-2i`, `0`, `+2i`, correcto (±1e-16 de redondeo);
  - `ref` y `value` a la vez → 400 con «exactly one of ref and value must be set». **El validador propio `@RefXorValue` del contrato funciona**, así que `quarkus.index-dependency` (Q0.2) queda confirmado;
  - `type` inválido → 400; longitud 3 → 400 con el mensaje de MerLabCore; `ifft` → 404; campo desconocido → 400;
  - `/q/openapi` → 200 con las dos rutas;
  - los cambios de `application.properties` se aplicaron **sin reiniciar** (live reload). Es un dato para Q0.6;
  - `mvn -f poc/quarkus/pom.xml clean package` y el build principal (`clean verify`) en verde.
- **Hallazgos para Q0.6 y el grupo B:**
  - el POM de MerLabCore declara en compile **JavaFX, XChart, Waffle, jHDF, MariaDB, JSON y commons-math**. El servidor no los necesita para `fft`, así que se excluyen todos (`*:*`). Sin dependencias extra, el paquete de la app ocupa **26 MB**. Esa exclusión hará falta igual en el WAR de WildFly (E1);
  - el `path` del detalle de validación incluye el método (`execute.request.inputs[0].type`). En el grupo B hay que decidir si se recorta a `inputs[0].type`;
  - un JSON mal formado o con campos desconocidos devuelve 400 con el cuerpo propio de Quarkus, no un `ErrorDTO`. Su mapper es trabajo del grupo B, en los dos servidores.
- **Clases / archivos:** los 6 `.java` de arriba, los dos `pom.xml` de `poc/quarkus` y `application.properties`
- **Decisiones:** —
- **Commit:** `[Q0.3]`, con push de `v2`
- **Siguiente:** Q0.4 DataSource MariaDB (`stackflowdb`, 3307) y health de BD → esperando ROGER

### [Q0.3] Ajuste: ejemplos reales en Swagger · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** la usuaria probó `fft` en Swagger UI. El cuerpo que Swagger genera solo (`"ref":"string"`, `"value":{}`) dio un 400, y pidió que **todo lo que sea para probar traiga ejemplos reales**, porque recordar formatos es difícil.
  - `OperationResource` lleva ahora anotaciones OpenAPI (`@Operation`, `@Parameter(example = "fft")` y `@RequestBody` con tres `@ExampleObject`);
  - en Swagger se elige el ejemplo y se pulsa **Execute**:
    - **sine**: un periodo de seno en 8 muestras, con `meta` `unit` y `sampleRate` → la energía sale en los bins 1 y 7 (≈ −4i y +4i);
    - **impulse**: un impulso de 4 muestras → espectro plano;
    - **invalid**: longitud 3 → 400 con el mensaje de MerLabCore.
- **Regla desde ahora (grupo B y siguientes, en el servidor que se elija):** cada endpoint lleva ejemplos listos con datos realistas en OpenAPI. Como mínimo uno válido y uno que muestre un error típico, y los parámetros de ruta con `example`.
- **Verificación:**
  - `/q/openapi` contiene `example: fft` y los ejemplos `sine`, `impulse` e `invalid`;
  - los tres cuerpos dan 200, 200 y 400 con los resultados esperados;
  - el cambio se aplicó con el modo dev de la usuaria **en marcha**, sin reiniciar (live reload).
- **Clases / archivos:** `OperationResource.java`
- **Commit:** `[Q0.3]` (ajuste), con push de `v2`
- **Siguiente:** Q0.4 DataSource MariaDB (`stackflowdb`, 3307) y health de BD → esperando ROGER

### [Q0.4] DataSource MariaDB y health de BD en Quarkus · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - en `host-quarkus/pom.xml` se añadieron `quarkus-hibernate-orm` y `quarkus-jdbc-mariadb`, con el driver MariaDB 3.5.11 que trae el BOM;
  - en `application.properties`:
    - `quarkus.datasource.db-kind=mariadb`, URL `jdbc:mariadb://localhost:${stackflow.db.port:3307}/stackflowdb` y pool 2–20, igual que `java:/jdbc/StackflowDS` de WildFly (`scripts/wildfly/datasources.cli`);
    - `quarkus.datasource.health.enabled=true`;
    - **credenciales sin duplicar y fuera de git**: `quarkus.config.locations=../../../scripts/wildfly/datasources.local.properties`. Es **el mismo fichero local** que usa WildFly, con las mismas claves `stackflow.db.port`, `stackflow.db.user` y `stackflow.db.password`, e ignorado por git (`*.local.properties`). Ni la usuaria ni nadie tiene que copiar la contraseña. Si falta el fichero, Quarkus no arranca y dice qué propiedad falta.
- **Verificación:**
  - MariaDB escucha en el 3307;
  - **el modo dev de la usuaria, que estaba en marcha, se reinició solo al cambiar el `pom.xml`** (20:41) y cargó la BD sin que nadie lo tocara;
  - `/q/health/ready` → 200, `{"status":"UP","checks":[{"name":"Database connections health check","status":"UP","data":{"<default>":"UP"}}]}`;
  - `/info` y `fft` siguen respondiendo.
- **Hallazgos para Q0.6:**
  - **en Quarkus, añadir una extensión o la BD no exige reinstalar ni redesplegar nada**: el modo dev detecta el cambio del POM y se reinicia solo;
  - en WildFly, el DataSource se configura aparte con la CLI (`datasources.cli`), y en Quarkus con 9 líneas de `application.properties` dentro del proyecto;
  - si se arranca un segundo `quarkus:dev` con el puerto ocupado, ese proceso no termina solo y hay que cerrarlo a mano.
- **Clases / archivos:** `host-quarkus/pom.xml`, `application.properties`
- **Decisiones:** —
- **Commit:** `[Q0.4]`, con push de `v2`
- **Siguiente:** Q0.5 tests (`@QuarkusTest` y el mismo `IndexIT` de caja negra) → esperando ROGER

### [Q0.5] Tests: `@QuarkusTest` y el mismo `IndexIT` contra Quarkus · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - `OperationResourceTest` (`@QuarkusTest` + REST Assured), 7 tests:
    - `/info`;
    - `fft` del seno (energía ≈ −4i y +4i en los bins 1 y 7) y del impulso (espectro plano);
    - longitud 3 → 400 `BAD_REQUEST`;
    - `ref` y `value` a la vez → 400 `VALIDATION_FAILED` con el mensaje de `@RefXorValue`;
    - operación desconocida → 404 y campo desconocido → 400;
    - página índice en `/stackflow/`.

    Los cuerpos son **los mismos ejemplos que muestra Swagger** (constantes de `OperationResource`).
  - En el POM: `quarkus-junit` y `rest-assured` en scope test, y `quarkus.http.test-port=0`, así que los tests usan un puerto libre y funcionan aunque `quarkus:dev` esté abierto.
  - **Página índice sin copia:** un `<resource>` del POM sirve el mismo `stackflow-host-wildfly/src/main/webapp/index.html` en `/stackflow/` (`META-INF/resources/stackflow`).
- **Verificación:**
  - `mvn -f poc/quarkus/pom.xml package` con JDK 17 → `OperationResourceTest` **7/7** (Quarkus de test arranca en ~9–10 s, una vez por clase);
  - **el mismo `IndexIT` de caja negra de WildFly (R5), sin cambiar una línea, en verde contra Quarkus**: `mvn -Pit -pl stackflow-host-wildfly verify -Dstackflow.baseUrl=http://localhost:8091/stackflow` → 1/1;
  - build principal `clean verify` en verde.
- **Hallazgos para Q0.6:**
  - REST Assured lee los decimales JSON como `float` por defecto. Se configura `JsonPathConfig.NumberReturnType.DOUBLE`; sin eso, los `closeTo` fallan;
  - con `quarkus:dev` abierto, `mvn clean` no puede borrar `target/*-dev.jar` porque Windows lo tiene bloqueado. Mientras el modo dev está en marcha hay que usar `package` sin `clean`;
  - `@QuarkusTest` arranca la app completa en la JVM de test (~9 s la primera vez). En WildFly, el equivalente es desplegar y lanzar los IT (`-Pit`).
- **Clases / archivos:** `OperationResourceTest.java`, `host-quarkus/pom.xml`, `application.properties`
- **Decisiones:** —
- **Commit:** `[Q0.5]`, con push de `v2`
- **Siguiente:** Q0.6 informe comparativo medido WildFly frente a Quarkus (`design/POC_QUARKUS.md`) → esperando ROGER

### [Q0.6] Informe comparativo medido WildFly frente a Quarkus · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** mediciones reales en este PC, con los dos servidores, la misma BD y los mismos JDK (Temurin 17.0.14 y 21.0.2), 3 repeticiones. El informe completo está en **`design/POC_QUARKUS.md`**, enlazado desde `README.md`.
- **Resultados principales:**
  | Medida | WildFly 36 | Quarkus 3.40.2 |
  |---|---|---|
  | Arranque hasta la 1.ª respuesta, JDK 17 (mediana) | 8,3 s (19,6 s en frío) | 3,7 s (prod) |
  | Arranque, JDK 21 (mediana) | 6,1 s | 3,7 s |
  | Memoria tras 1 petición | ≈ 305–364 MB | ≈ 197–209 MB |
  | Ver un cambio de código | ≈ 20 s (`deploy.ps1`: build + redeploy; solo el redeploy, 6,1 s) | ≈ 2 s (live reload; 5,8 s la primera vez) |
  | Configuración | XML fuera del repo + CLI + driver aparte | 20 líneas de `application.properties` en el repo |
  | Para otra máquina | JDK + WildFly (~250 MB) + CLI + WAR | JDK + `quarkus-app` (48 MB) |

  La app de Quarkus hacía **más** que el WAR actual (REST, ORM, MerLabCore), así que la comparación favorece a WildFly y aun así Quarkus gana en arranque, memoria y ciclo de cambio. **WildFly mejora un 25 % con Java 21.**
- **Coste de elegir Quarkus:** sin EJB, DA-001 pasa a CDI (`@ApplicationScoped` + `@Transactional`, `@Scheduled`, mensajería). Hace falta una Revisión 3 del diseño y del roadmap desde el grupo B, antes de escribir código de servidor. Contrato, dominio, MerLabCore, IT de caja negra y la arquitectura de trading (DT-P21) no cambian.
- **Recomendación del informe:** Quarkus 3.40 LTS con Java 21. **Solo es una recomendación: la decisión es DA-006 (Q0.7), con ROGER.**
- **Limpieza:**
  - los cambios temporales de las medidas (`OperationResource` e `index.html`) se revirtieron; `git status` limpio antes de este commit;
  - WildFly quedó parado y el WAR redesplegado en su versión original;
  - el modo dev de la usuaria siguió en marcha todo el tiempo.
- **Clases / archivos:** `design/POC_QUARKUS.md` (nuevo), `README.md`
- **Verificación:** informe escrito con los datos medidos; `mvn clean verify` en verde (el build principal no cambia).
- **Decisiones:** —
- **Commit:** `[Q0.6]`, con push de `v2`
- **Siguiente:** Q0.7 👤 decisión **DA-006** (WildFly o Quarkus, y la versión de Java) → esperando a la usuaria

### [Q0.7] Decisión DA-006: Quarkus + CDI sin EJB, Java 21 · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** la usuaria decidió con **ROGER B** después de revisar el informe `POC_QUARKUS.md` y el informe DA-006 (Obsidian, fuera de git) con Codex y ChatGPT. La clave fue de producto: MerLab es **infraestructura de IA para aplicaciones enterprise** (el cliente gestiona su login y sus usuarios), no una plataforma de aplicación empresarial. DA-006 se registró en `design/DECISIONES.md`:
  - **Quarkus 3.40 LTS** con CDI y sin EJB, y **Java 21**;
  - **sustituye a DA-001** (el motor, el dominio, los ports y Merlynix siguen en Java puro) y deja **obsoleta DA-004**;
  - **DA-002 (R1–R8) se mantiene**;
  - **una sola API REST** para MerLabCore, Pegasus (perfil, en el mismo proceso), escenarios, ingesta y ML;
  - **tres capas**: motores, StackFlowServer, y aplicaciones de IA, agentes y MCP como procesos cliente. El gateway llega más adelante.
- **Nuevo paso Q0.8:** la Revisión 3 del diseño y del roadmap desde el grupo B (solo documentación), antes de B1.
- **Puente hasta la Revisión 3:** README (regla 7 y tabla de documentos) y AGENTS dicen que DA-006 manda donde los documentos todavía digan EJB, WildFly o Java 17.
- **Clases / archivos:** `design/DECISIONES.md`, `ROADMAP.md` y `TRACKING.md` (Q0.8; 273 micropasos), `README.md`, `AGENTS.md`
- **Verificación:** decisión registrada; `mvn clean verify` en verde (no cambia código).
- **Decisiones:** **DA-006** (ROGER B)
- **Commit:** `[Q0.7]`, con push de `v2`
- **Siguiente:** Q0.8 Revisión 3 del diseño y del roadmap desde el grupo B

### [Q0.8] Revisión 3 del diseño y del roadmap para Quarkus · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** nuevo **`design/DISENO_REVISION_3.md`**, que aplica DA-006 y va por delante de la Revisión 2 en precedencia:
  - qué cambia y qué no;
  - las tres capas;
  - los módulos: `stackflow-host-quarkus` sustituye al host WildFly, y Jandex indexa los módulos con beans;
  - el estilo CDI: `XService` + `XServiceBean`, `XDao` + `XDaoBean`, `@Transactional`, `ManagedExecutor`, `quarkus-scheduler` y Quarkus Messaging; los nombres v1 se mantienen;
  - las reglas R1–R8 redactadas sin EJB, más la **R9 nueva**: `io.quarkus.*` solo en el host y en clases señaladas;
  - la **seguridad sin login propio**: MicroProfile JWT con los tokens del IdP del cliente, API keys, roles del claim `groups` y usuarios sin contraseña dados de alta desde el token;
  - la configuración y el entorno;
  - la tabla de traducción Revisión 2 → Revisión 3;
  - los riesgos abiertos.
- **Roadmap y TRACKING:**
  - cabecera y convenciones (§1) pasan a Quarkus 3.40 + Java 21;
  - **milestone nuevo B0 · Base Quarkus** (5 pasos, antes de B1): Java 21 y BOM; host Quarkus desde `poc/quarkus`; 👤 retirar WildFly y mover las credenciales locales a `config/`; Jandex y ArchUnit; 👤 acción de NetBeans;
  - pasos reescritos: B1.1, B1.2, B4.3, B4.4 (ya no es un spike), C1.1, C1.6, C1.7, C2.1–C2.3, C3.1–C3.5 (sin login propio; se borrarán `LoginDTO`, `TokenDTO`, `UserCreateDTO` y `UserUpdateDTO`), C5.1, D3.2, D3.3, D3.6, D6.3, E1.2, E3.1, I2.3 (sin JMS), J2.2, K1.1 (ya no es un spike), K2.2 y M2.2;
  - el sufijo `Local` desaparece desde el grupo B;
  - recuentos: 70 milestones y 278 micropasos.
- **README, AGENTS y DECISIONES:** la precedencia nueva, las reglas R1–R9, la seguridad, los datos del entorno, y DA-006 marcada como aplicada.
- **Clases / archivos:** `design/DISENO_REVISION_3.md` (nuevo), `design/DECISIONES.md`, `ROADMAP.md`, `TRACKING.md`, `README.md`, `AGENTS.md`
- **Verificación:** revisión escrita; `mvn clean verify` en verde (no cambia código). La usuaria la revisa: los puntos que no comparta se corrigen antes de B0.1.
- **Decisiones:** propuestas dentro de la revisión, que la usuaria confirma con ROGER al seguir:
  - R9;
  - MicroProfile JWT en lugar de un IdP propio;
  - API key de arranque;
  - Jakarta WebSocket;
  - canal de mensajes en memoria;
  - quitar `poc/quarkus` y el host WildFly en B0.3.
- **Commit:** `[Q0.8]`, con push de `v2`
- **Siguiente:** B0.1 Java 21 y el BOM de Quarkus en el parent

### [Q0.8] Ajuste: se mantiene el diseño, solo cambia el servidor · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** la usuaria corrigió la Revisión 3: *«deja lo que teníamos, es solo usar Quarkus ahora»*. La primera versión había quitado el login interno y añadido una regla R9. Las dos cosas se deshicieron:
  - **login interno restaurado:** C1.7 y C2.1–C3.5 vuelven al texto original, solo sin el sufijo `Local`, y C3.4 sin `web.xml`. Los DTOs `LoginDTO`, `TokenDTO`, `UserCreateDTO` y `UserUpdateDTO` **no se borran**;
  - **R9 eliminada:** las reglas son las R1–R8 de DA-002, redactadas sin EJB;
  - **Revisión 3 §6** dice ahora «el login interno, sin cambios». El único detalle de Quarkus es el `@PreMatching` del `AuthFilter`;
  - **DA-006, punto 1:** corregido, con la nota de la usuaria.
- **Se mantiene, porque es la traducción obligada del cambio de servidor:** CDI en lugar de EJB, `ManagedExecutor`, `quarkus-scheduler`, Quarkus Messaging en lugar de JMS, Jakarta WebSocket, `quarkus-flyway` y el milestone B0.
- **Clases / archivos:** `design/DISENO_REVISION_3.md`, `design/DECISIONES.md`, `ROADMAP.md`, `TRACKING.md`, `README.md`, `AGENTS.md`
- **Verificación:** `mvn clean verify` en verde (sin cambios de código).
- **Commit:** `[Q0.8] Ajuste: login interno y R1–R8 como en el diseño`, con push de `v2`
- **Siguiente:** B0.1 Java 21 y el BOM de Quarkus en el parent

### [Q0.8] Ajuste: Revisión 3 completa, con clases y diagramas · 07.12.2026
- **Agente:** Claude
- **Qué se hizo:** la usuaria no veía ninguna clase en la Revisión 3, que solo listaba los cambios. Ahora **`DISENO_REVISION_3.md` es la Revisión 2 completa traducida a Quarkus**, con las mismas clases, módulos, endpoints, login interno y los 16 diagramas:
  - las interfaces `XServiceLocal`/`XDaoLocal` pasan a `XService`/`XDao`;
  - los estereotipos `<<EJB Stateless>>`/`<<@Stateless>>` pasan a `<<CDI ApplicationScoped>>`/`<<@ApplicationScoped>>`;
  - el `TimerService` pasa a `Scheduler`, y `@Asynchronous` a `ManagedExecutor`;
  - `host-wildfly (WAR)` pasa a `host-quarkus`, `WildFly 36` a la app Quarkus (puerto 8090) y `SignalProcessorMDB` a `SignalProcessorConsumer`.
- **Estructura:**
  - **§0** es un resumen de qué cambia;
  - **§1–§12** tienen la misma numeración que la Revisión 2, así que las referencias «R2 §n» del roadmap siguen valiendo;
  - **§3.1** son las tres capas y **§4.1** el estilo CDI;
  - **§11.1** traduce de la Revisión 2 a la 3;
  - **§13–§17** cubren las reglas R1–R8, la seguridad (login interno), la configuración, el milestone B0 y los riesgos.
- **No se añadió nada nuevo.** `DISENO_REVISION_2.md` queda como historial, fuera de la precedencia.
- **Clases / archivos:** `design/DISENO_REVISION_3.md`, `ROADMAP.md`, `TRACKING.md`, `README.md`, `AGENTS.md`, `design/DECISIONES.md`
- **Verificación:** `mvn clean verify` en verde (sin cambios de código). Los únicos términos de WildFly o EJB que quedan están en las tablas que comparan antes y después.
- **Commit:** `[Q0.8] Ajuste: Revisión 3 completa`, con push de `v2`
- **Siguiente:** B0.1 Java 21 y el BOM de Quarkus en el parent

### Rama `v2-wildfly`: punto de retorno a WildFly · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** a petición de la usuaria, se creó la rama **`v2-wildfly`** desde `f91724b` [Q0.6] y se subió a GitHub. Es el último estado con el diseño de WildFly (Revisión 2, DA-001 con EJB, el PoC y su informe), antes de DA-006. `v2` sigue con Quarkus. No se tocaron `master` ni `v1-legacy`.
- **Uso:** solo como punto de retorno. No se desarrollan las dos versiones en paralelo.
- **Clases / archivos:** `design/DECISIONES.md` (nota en DA-006)
- **Commit:** `[Q0.8] Nota: rama v2-wildfly como punto de retorno`, con push de `v2`

### [B0.1] Java 21 y el BOM de Quarkus en el parent · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** primer paso de código con Quarkus (DA-006; la usuaria dijo «vamos con Quarkus, ROGER»).
  - **POM padre:**
    - `maven.compiler.release` pasa a **21** y el enforcer exige Java 21 o superior;
    - se importa **`io.quarkus.platform:quarkus-bom:3.40.2`**, como primer import, para que sus versiones manden;
    - se quitan las versiones propias de Jakarta Validation, JUnit, Mockito, Jackson, Hibernate Validator y Expressly: ahora salen del BOM;
    - `jakartaee-api` 10 se queda solo para el host WildFly, hasta B0.3; ArchUnit sigue con versión propia, porque no está en el BOM;
    - el comentario de la tabla de módulos pasa a CDI (DA-006) y añade `stackflow-host-quarkus` (B0.2).
  - **`stackflow-api-contract`:** declara los scopes él mismo (`provided` para Validation y `test` para Jackson, Hibernate Validator y Expressly), porque el parent ya no los gestiona.
- **Versiones que se resuelven ahora:**

  | Librería | Antes | Ahora (BOM de Quarkus) |
  |---|---|---|
  | Jakarta Validation | 3.0.2 | 3.1.1 |
  | Hibernate Validator | 8.0.2 | 9.1.5 |
  | Expressly | 5.0.0 | 6.0.0 |
  | Jackson | 2.18.2 | 2.21.8 |
  | JUnit Jupiter | 5.11.4 | **6.1.3** |
  | Mockito | 5.14.2 | 5.21.0 |

- **Código:** ningún cambio. Las clases compilan como Java 21 (class file 65).
- **Aviso:** el WAR del host WildFly también se compila ahora para Java 21. Ya no arranca en el WildFly configurado con JDK 17. Es lo esperado: ese host deja de desarrollarse y se retira en B0.3. La rama `v2-wildfly` conserva el estado anterior.
- **Clases / archivos:** `pom.xml`, `stackflow-api-contract/pom.xml`
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, con 320 tests del contrato y 8 de ArchUnit, los mismos 328 que antes, todos verdes. `dependency:list` confirma las versiones del BOM.
- **Commit:** `[B0.1]`, con push de `v2`
- **Siguiente:** B0.2 crear `stackflow-host-quarkus` a partir de `poc/quarkus`

### [B0.2] Módulo `stackflow-host-quarkus` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** el host nuevo de Quarkus, creado a partir de `poc/quarkus`. Solo traduce lo que ya hacía el host WildFly: arranque, página de inicio, DataSource y health. No se añadió ninguna función.
  - **`pom.xml`:** hereda de `stackflow-parent`; depende de `stackflow-adapter-jakarta`, `quarkus-agroal`, `quarkus-jdbc-mariadb` y `quarkus-smallrye-health`; tests con `quarkus-junit` y `rest-assured`; usa el `quarkus-maven-plugin` (versión del BOM, en el `pluginManagement` del parent).
  - **`application.properties`:**
    - puerto **8090** y ruta raíz **`/stackflow`**, como antes;
    - DataSource por defecto de Quarkus contra MariaDB `localhost:3307/stackflowdb` (en tests, `stackflowdb_test`);
    - las credenciales se leen del archivo local que ya existía (`scripts/wildfly/datasources.local.properties`, fuera de git); en B0.3 pasan a `config/stackflow.local.properties`.
  - **`META-INF/resources/index.html`:** la misma página de inicio del host WildFly.
  - **`HostQuarkusTest`** (`@QuarkusTest`): la página de inicio responde 200 y `/q/health/live` dice UP.
  - `stackflow-architecture-tests` depende ahora del módulo nuevo, para que ArchUnit lo vea.
- **Clases / archivos:** `pom.xml`, `stackflow-architecture-tests/pom.xml`, `stackflow-host-quarkus/pom.xml`, `stackflow-host-quarkus/src/main/resources/application.properties`, `stackflow-host-quarkus/src/main/resources/META-INF/resources/index.html`, `stackflow-host-quarkus/src/main/java/com/merlab/stackflow/host/package-info.java`, `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/HostQuarkusTest.java`
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, con 320 tests del contrato, 2 de `HostQuarkusTest` y 8 de ArchUnit, todos verdes;
  - `quarkus:dev` arranca en unos 3 s, escuchando en `http://localhost:8090`;
  - `/stackflow/q/health/ready` responde UP, con la conexión a la base de datos en UP;
  - `IndexIT` (`mvn -Pit -pl stackflow-host-wildfly verify`) en verde contra el servidor Quarkus en 8090.
- **Nota:** mientras `quarkus:dev` está en marcha, `mvn clean` no puede borrar `target` en Windows, porque el archivo está bloqueado. Primero hay que parar el servidor.
- **Aviso pendiente para B0.3:** al compilar desde la raíz del repo aparece `SRCFG01005`. La ruta relativa del archivo de credenciales se resuelve desde la carpeta donde arranca Maven. `quarkus:dev` y los tests arrancan en la carpeta del módulo, así que funcionan. B0.3 mueve las credenciales a `config/stackflow.local.properties` y lo corrige allí.
- **Commit:** `[B0.2]`, con push de `v2`
- **Siguiente:** B0.3 👤 retirar el host WildFly y el PoC, mover los ITs y las credenciales

### [B0.3] 👤 Retirar WildFly y el PoC; ITs y credenciales al host Quarkus · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Quitado:** el módulo `stackflow-host-wildfly`, `poc/quarkus`, `scripts/deploy.ps1`, `scripts/wildfly/datasources.cli` y `scripts/wildfly/http-port-8090.cli`. El estado anterior sigue en la rama `v2-wildfly`.
  - **ITs:** `AbstractStackflowIT` e `IndexIT` pasan a `stackflow-host-quarkus/src/test`. Ahora dicen «arráncala primero (NetBeans Run o `mvn quarkus:dev`)», en lugar de `deploy.ps1`.
  - **Credenciales:**
    - la plantilla pasa a `config/stackflow.local.properties.example`;
    - el archivo local de la usuaria se movió a `config/stackflow.local.properties` (lo movió Claude, con su permiso, sin abrirlo); sigue ignorado por git;
    - `application.properties` lo lee con `quarkus.config.locations=../config/stackflow.local.properties`.
  - **Aviso `SRCFG01005` (pendiente desde B0.2), resuelto:** el `quarkus-maven-plugin` recibe en el build la ruta absoluta `${project.baseUri}../config/stackflow.local.properties`, porque el build arranca donde arranca Maven, a menudo en la raíz del repo. No se guarda ninguna ruta en el resultado del build.
  - **`maven-failsafe-plugin`** en el host recibe el mismo `java.util.logging.manager` que surefire. Así desaparece el mensaje «LogManager accessed before…» en los ITs.
  - **Textos traducidos** a Quarkus, sin cambiar la lógica: el pom padre (tabla de módulos, comentario de `jakartaee-api`, perfil `it`), `stackflow-architecture-tests` (sin la dependencia de WildFly; el motivo de la regla `ONLY_HOST_USES_JAKARTA_ADAPTER` nombra ahora el host Quarkus), `stackflow-adapter-jakarta` (pom y `package-info`), `scripts/build.ps1`, el `README.md` principal (Java 21, Quarkus, cómo arrancar) y `AGENTS.md`.
- **Clases / archivos:** `pom.xml`, `stackflow-host-quarkus/pom.xml`, `stackflow-host-quarkus/src/main/resources/application.properties`, `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/AbstractStackflowIT.java`, `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/IndexIT.java`, `config/stackflow.local.properties.example`, `stackflow-architecture-tests/pom.xml`, `stackflow-architecture-tests/src/test/java/com/merlab/stackflow/architecture/ArchitectureTest.java`, `stackflow-adapter-jakarta/pom.xml`, `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/package-info.java`, `scripts/build.ps1`, `README.md`, `AGENTS.md`
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS (320 + 2 + 8 tests), sin el aviso SRCFG;
  - `quarkus:dev` arranca con el archivo nuevo y `/stackflow/q/health/ready` responde UP, con la base de datos en UP;
  - `mvn -Pit -pl stackflow-host-quarkus verify`: `IndexIT` en verde contra 8090;
  - después se paró el servidor y el puerto 8090 quedó libre.
- **Commit:** `[B0.3]`, con push de `v2`
- **Siguiente:** B0.4 jandex-maven-plugin en `adapter-jakarta` y reglas ArchUnit de la Revisión 3 §13

### [B0.4] Jandex en `adapter-jakarta` y reglas ArchUnit de la Revisión 3 §13 · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Jandex:**
    - el pom padre gestiona `io.smallrye:jandex-maven-plugin` 3.6.0 (la misma versión que la librería Jandex del BOM de Quarkus), con la ejecución `make-index`;
    - `stackflow-adapter-jakarta` lo usa y su jar lleva ahora `META-INF/jandex.idx`, para que Quarkus encuentre en el build sus resources, mappers y filtros (Revisión 3 §4.1).
  - **ArchUnit (Revisión 3 §13):**
    - regla nueva `NO_CLASS_USES_EJB`: ninguna clase de `com.merlab.stackflow` usa `jakarta.ejb` (DA-006);
    - la regla `ONLY_HOST_USES_JAKARTA_ADAPTER` ya nombra el host Quarkus (cambiado en B0.3);
    - textos traducidos: DA-001 → DA-006 y `XDaoLocal` → `XDao`;
    - las reglas R1, R3, R4 y R7 no cambian.
- **Clases / archivos:** `pom.xml`, `stackflow-adapter-jakarta/pom.xml`, `stackflow-architecture-tests/src/test/java/com/merlab/stackflow/architecture/ArchitectureTest.java`
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, con 320 tests del contrato, 2 de `HostQuarkusTest` y **9** de ArchUnit (antes 8);
  - `jandex.idx` está dentro del jar de `adapter-jakarta`;
  - prueba de que la regla funciona: con una clase temporal `@jakarta.ejb.Stateless` en `adapter-jakarta`, `noClassUsesEjb` falla y nombra esa clase. Después se borró la clase y el build volvió a verde.
- **Commit:** `[B0.4]`, con push de `v2`
- **Siguiente:** B0.5 👤 acción «Quarkus Dev» en NetBeans

### [B0.5] 👤 NetBeans: Run, Debug y «Quarkus Dev» · 08.12.2026
- **Agente:** Claude, con la usuaria en NetBeans 25
- **Qué se hizo:**
  - **`stackflow-host-quarkus/nbactions.xml`** (git-ignored, solo en este PC): Run, Debug y la acción personalizada «Quarkus Dev» lanzan `quarkus:dev` con `debug=5005` y `suspend=n`. Para depurar: *Debug → Attach Debugger → Socket Attach, localhost:5005*. Se para con el cuadrado rojo de *Output*.
  - **Módulo `[unloadable]` en NetBeans:** según `messages.log`, el Maven interno de NetBeans 25 no carga el `quarkus-maven-plugin` declarado como extensión (`OutOfScopeException` en `BootstrapSessionListener`). Se quitó `<extensions>true</extensions>`. Quarkus funciona igual; solo aparece un aviso de Maven que recomienda las extensiones.
  - **Java 21 en NetBeans:**
    - NetBeans lanzaba Maven con su JDK 17, y el enforcer lo paraba («needs Java 21», DA-006);
    - la usuaria registró **JDK 21** en *Tools → Java Platforms*, apuntando a Temurin 21;
    - cada proyecto (el raíz y los 6 módulos) lleva un `nb-configuration.xml` con `netbeans.hint.jdkPlatform=JDK_21`, en git como antes el del host WildFly;
    - la misma clave puesta como propiedad del pom padre no la leía NetBeans, así que se quitó de allí.
- **Clases / archivos:** `stackflow-host-quarkus/pom.xml`, `nb-configuration.xml` (raíz y en `stackflow-domain`, `stackflow-ports`, `stackflow-api-contract`, `stackflow-adapter-jakarta`, `stackflow-host-quarkus` y `stackflow-architecture-tests`); `stackflow-host-quarkus/nbactions.xml` es local y no va a git.
- **Verificación:**
  - la usuaria arrancó la aplicación con **Run** en NetBeans y vio `http://localhost:8090/stackflow/` («StackFlowServer … /stackflow/api/v1»);
  - `quarkus:dev` con las mismas propiedades escucha el depurador en el **5005** («Listening for transport dt_socket at address: 5005»), comprobado por Claude;
  - la usuaria no probó todavía *Attach Debugger*;
  - `mvn -P!pegasus,!modelforge clean verify` en verde (320 + 2 + 9 tests).
- **Hito B0 · Base Quarkus completo** (5/5).
- **Commit:** `[B0.5]`, con push de `v2`
- **Siguiente:** B1.1 `StackflowApplication` (`@ApplicationPath("api/v1")`) en `host-quarkus`

### [B1.1] `StackflowApplication` en `host-quarkus` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`StackflowApplication`:** la única aplicación Jakarta REST, con `@ApplicationPath(ApiPaths.API_BASE)`. Usa la constante `/api/v1` que ya existe en el contrato, sin repetirla. La ruta completa queda en `/stackflow/api/v1`: `/stackflow` viene de `quarkus.http.root-path`. La clase está vacía, porque Quarkus encuentra los resources por sí solo (del host y del índice Jandex de `adapter-jakarta`).
  - **`quarkus-rest`** (Jakarta REST de Quarkus) en el pom del host.
  - **`StackflowApplicationTest`** (unitario): comprueba que la ruta es `/api/v1`.
  - **`stackflow-architecture-tests`:** surefire con `java.util.logging.manager=org.jboss.logmanager.LogManager`, como el host. Así desaparece el mensaje «LogManager accessed before…», que salía desde que ArchUnit ve las librerías de Quarkus.
- **Clases / archivos:** `stackflow-host-quarkus/src/main/java/com/merlab/stackflow/host/StackflowApplication.java`, `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/StackflowApplicationTest.java`, `stackflow-host-quarkus/pom.xml`, `stackflow-architecture-tests/pom.xml`
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, con 320 tests del contrato, 3 del host y 9 de ArchUnit, sin mensajes de error;
  - `quarkus:dev` arranca en unos 3 s con «Installed features: […, rest, …]»;
  - `IndexIT` en verde contra 8090;
  - después se paró el servidor.
- **Commit:** `[B1.1]`, con push de `v2`
- **Siguiente:** B1.2 JSON con `quarkus.jackson.*` (records, `NON_NULL`, campo desconocido → 400, locale `en`) y test de serialización

### [B1.2] JSON con `quarkus.jackson.*` y test de serialización · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** sustituye al `JacksonConfig` (`ContextResolver`) de la Revisión 2, según la Revisión 3 §11.1 y §15.
  - **`quarkus-rest-jackson`** en el host: JSON para la REST API.
  - **`application.properties`:**
    - `quarkus.jackson.serialization-inclusion=non_null`: los campos `null` no salen en la respuesta;
    - `quarkus.jackson.fail-on-unknown-properties=true`: un campo que el DTO no conoce da **400** (Quarkus por defecto lo ignora; lección del PoC);
    - `quarkus.default-locale=en` ya estaba desde B0.2;
    - las fechas viajan como `String` ISO-8601 en los DTOs, así que no hace falta configurarlas.
  - **Tests (`@QuarkusTest`):**
    - `JsonCheckResource`: un resource **solo de test** (vive en `src/test`, no llega a la aplicación) en `/api/v1/json-check`; usa `ErrorDTO` y `LoginDTO` del contrato;
    - `JsonSettingsTest`, con 3 tests: un record se escribe sin los campos null (`correlationId`, `details`), un record se lee (`LoginDTO`) y un campo desconocido (`role`) da 400.
  - **No hizo falta tocar `adapter-jakarta`.** El formato del cuerpo de los errores (`ErrorDTO`) llega en B2.
- **Clases / archivos:** `stackflow-host-quarkus/pom.xml`, `stackflow-host-quarkus/src/main/resources/application.properties`, `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/JsonCheckResource.java`, `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/JsonSettingsTest.java`
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, con 320 tests del contrato, 6 del host y 9 de ArchUnit; «Installed features» incluye `rest-jackson`;
  - **prueba de que no es un verde falso:** con `fail-on-unknown-properties=false` y `serialization-inclusion=always` fallan 2 de los 3 tests (aparece `correlationId` y el campo desconocido da 200).
- **Hito B1 · Aplicación JAX-RS completo** (2/2).
- **Commit:** `[B1.2]`, con push de `v2`
- **Siguiente:** B2.1 `ErrorCode` (con estado HTTP) en `stackflow-domain`

### [B2.1] `ErrorCode` con estado HTTP · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** el enum **`ErrorCode`** en `stackflow-domain`, paquete nuevo `com.merlab.stackflow.domain.error`, en Java puro. Cada código lleva su estado HTTP (`httpStatus()`). La lista es la de `DISENO_CLASES_REST` §3.8, con dos ajustes:
  - `RAG_NOT_INSTALLED` pasa a **`ENGINE_NOT_INSTALLED`** (503), un solo código para todos los motores opcionales, como dicen la Revisión 2 §8 y la Revisión 3 §8;
  - **`OPERATION_NOT_ALLOWED` (409)**: el roadmap lo pedía, pero el diseño no daba estado HTTP ni uso. **Lo decidió la usuaria el 08.12.2026: 409**, igual que `ALGORITHM_NOT_EXECUTABLE` y `CAPABILITY_NOT_SUPPORTED`.

  | Código | HTTP |
  |---|---|
  | VALIDATION_FAILED | 400 |
  | UNAUTHORIZED | 401 |
  | FORBIDDEN | 403 |
  | NOT_FOUND | 404 |
  | CONFLICT, JOB_NOT_FINISHED, ALGORITHM_NOT_EXECUTABLE, CAPABILITY_NOT_SUPPORTED, OPERATION_NOT_ALLOWED | 409 |
  | UNPROCESSABLE_RESULT | 422 |
  | INTERNAL_ERROR | 500 |
  | ENGINE_UNAVAILABLE, ENGINE_NOT_INSTALLED | 503 |
  | UPSTREAM_TIMEOUT | 504 |

  - **`stackflow-domain/pom.xml`:** JUnit como dependencia de test (primer test del módulo); el comentario pasa de DA-001 a DA-006.
- **Clases / archivos:** `stackflow-domain/pom.xml`, `stackflow-domain/src/main/java/com/merlab/stackflow/domain/package-info.java`, `stackflow-domain/src/main/java/com/merlab/stackflow/domain/error/ErrorCode.java`, `stackflow-domain/src/main/java/com/merlab/stackflow/domain/error/package-info.java`, `stackflow-domain/src/test/java/com/merlab/stackflow/domain/error/ErrorCodeTest.java`
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS. `ErrorCodeTest` tiene 17 tests (los 14 estados, que la lista está completa, que todos los estados van de 400 a 599 y que ya no existe `RAG_NOT_INSTALLED`). Además, 320 del contrato, 6 del host y 9 de ArchUnit.
- **Commit:** `[B2.1]`, con push de `v2`
- **Siguiente:** B2.2 `StackflowException` y sus subclases

### [B2.2] `StackflowException` y subclases · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** la jerarquía de excepciones de `DISENO_CLASES_REST` §3.8, en `stackflow-domain`, paquete `domain.error`, en Java puro. Cada excepción lleva su `ErrorCode`, y de él sale el estado HTTP.
  - **`StackflowException`** (abstracta, `RuntimeException`): `code()` y `details()`; la lista de detalles nunca es null y no se puede cambiar.
  - **`ErrorDetail(field, message)`:** record del dominio, porque el dominio no puede usar `ErrorDetailDTO` del contrato (R1). El mapper de B2.4 lo convierte.
  - **Subclases:**

    | Excepción | Código | HTTP |
    |---|---|---|
    | `ValidationFailedException` (con detalles por campo) | VALIDATION_FAILED | 400 |
    | `NotFoundException` | NOT_FOUND | 404 |
    | `ConflictException` | CONFLICT | 409 |
    | `JobNotFinishedException` (hereda de Conflict) | JOB_NOT_FINISHED | 409 |
    | `AlgorithmNotExecutableException` (hereda de Conflict) | ALGORITHM_NOT_EXECUTABLE | 409 |
    | `CapabilityNotSupportedException` (hereda de Conflict) | CAPABILITY_NOT_SUPPORTED | 409 |
    | `UnprocessableResultException` (lleva el resultado completo) | UNPROCESSABLE_RESULT | 422 |
    | `EngineUnavailableException` (detalle `engine`) | ENGINE_UNAVAILABLE | 503 |
    | `EngineNotInstalledException` (hereda de EngineUnavailable) | ENGINE_NOT_INSTALLED | 503 |
    | `UpstreamTimeoutException` (`upstream` y la causa) | UPSTREAM_TIMEOUT | 504 |

  - **Traducciones:**
    - `RagNotInstalledException` pasa a **`EngineNotInstalledException`** (Revisión 3 §8, con el detalle `engine=pegasus`);
    - el `RagResult` de `UnprocessableResultException` pasa a `Object`, porque el dominio no conoce los DTOs;
    - `AlgorithmNotExecutable` y `CapabilityNotSupported` no estaban en la lista del roadmap, pero sí en el árbol del diseño §3.8, y sus códigos ya existían desde B2.1. Se incluyen.
  - **`ConflictException(ErrorCode, message)`:** acepta solo códigos 409. Con él se usa `OPERATION_NOT_ALLOWED` (decidido en B2.1) sin crear una clase nueva.
- **Clases / archivos:** carpeta `stackflow-domain/src/main/java/com/merlab/stackflow/domain/error/`: `StackflowException`, `ErrorDetail`, `ValidationFailedException`, `NotFoundException`, `ConflictException`, `JobNotFinishedException`, `AlgorithmNotExecutableException`, `CapabilityNotSupportedException`, `UnprocessableResultException`, `EngineUnavailableException`, `EngineNotInstalledException`, `UpstreamTimeoutException` y `package-info`; el test `stackflow-domain/src/test/java/com/merlab/stackflow/domain/error/StackflowExceptionTest.java`
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `StackflowExceptionTest` tiene 18 tests: código y estado de las 10 excepciones; los detalles se copian, no se pueden cambiar y nunca son null; las subclases de Conflict; un código que no es 409 se rechaza; el motor no instalado aparece en el mensaje y en el detalle; la causa se conserva; el resultado del 422 viaja con la excepción; `ErrorDetail` exige el mensaje.
  - Resto de tests: 35 del dominio, 320 del contrato, 6 del host y 9 de ArchUnit (el dominio sigue sin `jakarta.*`).
- **Commit:** `[B2.2]`, con push de `v2`
- **Siguiente:** B2.3 `ErrorDTOFactory` (Java puro, política de detalle dev/prod) en `adapter-jakarta`

### [B2.3] `ErrorDTOFactory` y política de detalle dev/prod · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `adapter-jakarta`, paquete nuevo `adapter.jakarta.error`, dos clases de Java puro (R8), según `DISENO_CLASES_REST` §3.8.
  - **`ErrorDetailPolicy`:** decide cuánto detalle sale al cliente.
    - `PROD`: se muestra el mensaje de una `StackflowException`, porque está escrito para el cliente. Un error inesperado solo dice «Internal server error. Quote the correlationId…». Sin nombres de clases ni stacktrace.
    - `DEV`: añade como detalles la clase de la excepción y hasta 5 causas.
    - Métodos del diseño: `message(Throwable, ErrorCode)` e `includeDetails()`, más `internalDetails(Throwable)`.
  - **`ErrorDTOFactory`:** construye el `ErrorDTO`.
    - `from(StackflowException, correlationId)`: código, estado, mensaje y detalles de la excepción (`ErrorDetail` → `ErrorDetailDTO`);
    - `internalError(Throwable, correlationId)`: 500 `INTERNAL_ERROR`;
    - `of(ErrorCode, message, details, correlationId)`: para los mappers de Bean Validation y Jakarta REST (B2.4).
  - Quién elige DEV o PROD según el perfil de Quarkus se decide en el mapper (B2.4); aquí todo es Java puro.
  - **`adapter-jakarta/pom.xml`:** JUnit como dependencia de test (primer test del módulo).
- **Clases / archivos:** `stackflow-adapter-jakarta/pom.xml`, `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/error/ErrorDetailPolicy.java`, `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/error/ErrorDTOFactory.java`, `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/error/package-info.java`, `stackflow-adapter-jakarta/src/test/java/com/merlab/stackflow/adapter/jakarta/error/ErrorDTOFactoryTest.java`
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `ErrorDTOFactoryTest` tiene 9 tests: NotFound da 404 con su mensaje; los detalles de validación llegan al cliente; EngineNotInstalled nombra el motor; un error inesperado en PROD no deja ver nada interno (ni el puerto de la BD ni `SQLException`); en DEV aparecen la clase y las causas; en DEV la clase va detrás de los detalles reales; como máximo 5 causas; `of(...)` usa el nombre del código si falta el mensaje; los indicadores de la política.
  - Resto de tests: 35 del dominio, 320 del contrato, 6 del host y 9 de ArchUnit.
- **Commit:** `[B2.3]`, con push de `v2`
- **Siguiente:** B2.4 `StackflowExceptionMapper`, `ConstraintViolationExceptionMapper` y `WebApplicationExceptionMapper`

### [B2.4] Exception mappers: todo error sale como `ErrorDTO` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `adapter-jakarta`, paquete `adapter.jakarta.error`; toda la lógica está en `ErrorDTOFactory` (R8).
  - **`StackflowExceptionMapper`** (`ExceptionMapper<Throwable>`, como en `DISENO_CLASES_REST` §3.8):
    - una `StackflowException` da un `ErrorDTO` con el estado de su código;
    - `UnprocessableResultException` da 422 con el resultado completo como cuerpo;
    - cualquier otra excepción da 500 `INTERNAL_ERROR` y se registra en el log (`java.util.logging`, nivel SEVERE, con el correlationId).
  - **`ConstraintViolationExceptionMapper`:** 400 `VALIDATION_FAILED`, con un detalle por campo (el último nombre de la ruta), ordenados.
  - **`WebApplicationExceptionMapper`:** errores del propio Jakarta REST (ruta desconocida 404, 405, 415…). **Decisión de la usuaria (08.12.2026):** se mantiene el estado real; el código es el del estado si existe, si no `VALIDATION_FAILED` para 4xx e `INTERNAL_ERROR` para 5xx. En un 405 se conserva la cabecera `Allow`.
  - **`JsonMappingExceptionMapper`** (cuarto mapper, **añadido con la aprobación de la usuaria**):
    - Quarkus trae su propio mapper para el `MismatchedInputException` de Jackson (campo desconocido o tipo equivocado), y ese no responde con `ErrorDTO`;
    - este lo sustituye: 400 `VALIDATION_FAILED`, con el campo como detalle (`role` / `unknown field`);
    - el JSON roto ya salía como `ErrorDTO` gracias a `WebApplicationExceptionMapper`.
  - **`ErrorDTOFactory`** gana `validationFailed(...)`, `forStatus(...)`/`codeForStatus(...)` e `invalidJson(...)`. **`ErrorResponses`** (de uso interno del paquete) lee `X-Correlation-Id` y construye la respuesta JSON.
  - **`ErrorHandlingProducer`** (host): produce el `ErrorDTOFactory`, con `DEV` en `quarkus:dev` y `PROD` en todo lo demás (también en los tests, que así ven lo mismo que un cliente). Los mappers lo reciben por inyección en el constructor.
  - **Dependencias de `adapter-jakarta`:**
    - `jakarta.validation-api` con scope normal: la aplicación lo necesita en tiempo de ejecución; sin él, Quarkus no arrancaba;
    - `jackson-databind` como `provided` (lo trae el host);
    - para los tests: `resteasy-reactive` (una implementación de `Response`), `hibernate-validator` y `expressly`.
  - **Tests de host solo de test:** `ErrorCheckResource` lanza los errores y `ErrorMappingTest` (`@QuarkusTest`) los comprueba. `JsonSettingsTest` comprueba ahora también el cuerpo `ErrorDTO` del campo desconocido y del JSON roto.
  - **TRACKING:**
    - un editor alineó con espacios las tablas «Paso actual» y «Resumen por milestone»;
    - por eso, en B2.3 el script no actualizó «Siguiente micropaso» (se quedó en B2.3); se corrige aquí;
    - el script ya acepta tablas alineadas y conserva el formato;
    - el formato alineado de la usuaria se queda.
- **Clases / archivos:**
  - `stackflow-adapter-jakarta/pom.xml`;
  - en `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/error/`: `StackflowExceptionMapper`, `ConstraintViolationExceptionMapper`, `WebApplicationExceptionMapper`, `JsonMappingExceptionMapper`, `ErrorResponses` y `ErrorDTOFactory`;
  - en `stackflow-adapter-jakarta/src/test/java/com/merlab/stackflow/adapter/jakarta/error/`: `ExceptionMappersTest` y `ErrorDTOFactoryTest`;
  - `stackflow-host-quarkus/src/main/java/com/merlab/stackflow/host/ErrorHandlingProducer.java`;
  - en `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/`: `ErrorCheckResource`, `ErrorMappingTest` y `JsonSettingsTest`;
  - `docs/v2/TRACKING.md`.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `adapter-jakarta`: 21 tests (`ExceptionMappersTest` 10, `ErrorDTOFactoryTest` 11).
  - Host: 13 tests. `ErrorMappingTest` comprueba con Quarkus de verdad: 404 con correlationId, 503 con el motor, 422 con el resultado, 500 sin datos internos, ruta desconocida 404 y método equivocado 405, todos como `ErrorDTO`.
  - Además: 35 tests del dominio, 320 del contrato y 9 de ArchUnit.
- **Hito B2 · Modelo de errores completo** (4/4).
- **Commit:** `[B2.4]`, con push de `v2`
- **Siguiente:** B3.1 `CorrelationIdFilter` (cabecera, MDC y respuesta)

### [B3.1] `CorrelationIdFilter`: cabecera, MDC y respuesta · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `adapter-jakarta`, paquete nuevo `adapter.jakarta.filter`, según `DISENO_CLASES_REST` §4.5.
  - **`CorrelationIdFilter`:** es filtro de petición y de respuesta a la vez, y el primero de todos (`@PreMatching`, prioridad antes de la autenticación). Así también corre en rutas que no existen (404).
    - Petición: decide el id, lo vuelve a escribir en la cabecera de la petición (así los mappers lo ponen en el `ErrorDTO`) y lo pone en el MDC con la clave `correlationId` (Revisión 3 §15), usando el MDC de SLF4J, que Quarkus conecta con su log.
    - Respuesta: devuelve `X-Correlation-Id` en toda respuesta, también en los errores, y quita la clave del MDC.
  - **`CorrelationIds`** (Java puro, R8), que decide el id:
    - el del cliente se acepta si es corto e inofensivo (letras, dígitos y `. _ -`, como máximo 64 caracteres);
    - si falta o no cumple, se crea un UUID nuevo;
    - motivo: el id se escribe en el log, así que no pueden colarse saltos de línea ni textos largos.
  - **`ErrorResponses`:** usa ahora `CorrelationIds.HEADER`; ya no tiene una constante propia.
  - **`adapter-jakarta/pom.xml`:** `slf4j-api` como `provided`, porque la aplicación Quarkus lo trae.
- **Clases / archivos:**
  - `stackflow-adapter-jakarta/pom.xml`;
  - en `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/filter/`: `CorrelationIdFilter`, `CorrelationIds` y `package-info`;
  - `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/error/ErrorResponses.java`;
  - `stackflow-adapter-jakarta/src/test/java/com/merlab/stackflow/adapter/jakarta/filter/CorrelationIdsTest.java`;
  - en `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/`: `CorrelationCheckResource` (solo de test) y `CorrelationIdTest`.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `CorrelationIdsTest` (unitario, 11 tests): se conservan los ids válidos; los que faltan, los vacíos y los peligrosos (salto de línea, espacio, `;`, `ü`) se cambian por un UUID; el límite es de 64 caracteres; cada id nuevo es distinto.
  - `CorrelationIdTest` (`@QuarkusTest`, 5 tests): el id del cliente vuelve en la respuesta y está en el MDC; sin id se crea un UUID, el mismo en la cabecera y en el MDC; un id peligroso se reemplaza; en un 404 de ruta desconocida, la cabecera y el `correlationId` del `ErrorDTO` coinciden; un error de la aplicación lleva el id del cliente.
  - Totales: `adapter-jakarta` 32 tests, host 18, dominio 35, contrato 320 y ArchUnit 9.
- **Commit:** `[B3.1]`, con push de `v2`
- **Siguiente:** B3.2 `RequestLoggingFilter` (sin cuerpos ni secretos)

### [B3.2] `RequestLoggingFilter`: una línea por petición, sin cuerpos ni secretos · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `adapter-jakarta`, paquete `filter`.
  - **`RequestLoggingFilter`:**
    - una línea INFO por petición en el logger `com.merlab.stackflow.request` (`java.util.logging`, que Quarkus conecta con su log);
    - formato: `GET /stackflow/api/v1/jobs?status=RUNNING -> 200 (12 ms) [correlationId=…]`;
    - `@PreMatching`, justo después de `CorrelationIdFilter` en la petición y justo antes en la respuesta, así que el correlationId sigue disponible; también registra las rutas que no existen.
  - **`RequestLogLine`** (Java puro, R8): construye la línea.
    - Nunca escribe cuerpos ni cabeceras, que es por donde viajan contraseñas, tokens y API keys.
    - En la query enmascara con `***` el valor de los parámetros con nombre sensible: `password`, `passwd`, `pwd`, `secret`, `token`, `access_token`, `refresh_token`, `apikey`, `api_key`, `api-key`, `key`, `authorization`, `jwt` (sin distinguir mayúsculas).
- **Clases / archivos:**
  - en `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/filter/`: `RequestLoggingFilter` y `RequestLogLine`;
  - `stackflow-adapter-jakarta/src/test/java/com/merlab/stackflow/adapter/jakarta/filter/RequestLogLineTest.java`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/RequestLoggingTest.java`.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `RequestLogLineTest` (unitario, 11 tests): línea completa, línea sin query ni id, enmascarado de 8 casos de query y query vacía.
  - `RequestLoggingTest` (`@QuarkusTest`, 3 tests, capturando el log real): una línea con método, ruta, estado y correlationId. En un POST de login con cuerpo, cabecera `Authorization` y `?apiKey=…`, no aparecen en el log ni la contraseña, ni el token, ni la API key, ni el usuario; la query sale como `apiKey=***&lang=en`. Las rutas desconocidas también se registran.
  - Log real del build: `INFO [com.merlab.stackflow.request] GET /stackflow/api/v1/no-such-endpoint -> 404 (17 ms) [correlationId=a0a5b07e-…]`.
  - Totales: `adapter-jakarta` 43 tests, host 21, dominio 35, contrato 320 y ArchUnit 9.
- **Commit:** `[B3.2]`, con push de `v2`
- **Siguiente:** B3.3 `CorsFilter` (FlowScope dev `http://localhost:5173` por defecto)

### [B3.3] `CorsFilter`: FlowScope dev por defecto · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `adapter-jakarta`, paquete `filter`.
  - **`CorsFilter`** (`@PreMatching`), después de `CorrelationIdFilter` y `RequestLoggingFilter` y antes de la autenticación:
    - un **preflight** (`OPTIONS` con `Access-Control-Request-Method`) se responde aquí con **204**, porque el navegador no envía token en él. Las cabeceras CORS solo van si el origen está permitido; si no, el navegador bloquea la llamada;
    - las demás respuestas a un origen permitido llevan `Access-Control-Allow-Origin`, `Access-Control-Expose-Headers: X-Correlation-Id` y `Vary: Origin` (añadido sin borrar otros valores de `Vary`).
  - **`CorsPolicy`** (Java puro, R8):
    - origen por defecto: solo **`http://localhost:5173`** (FlowScope dev);
    - métodos `GET, POST, PUT, PATCH, DELETE, OPTIONS`;
    - cabeceras `Authorization, Content-Type, X-API-Key, X-Correlation-Id`;
    - `Max-Age` 3600;
    - **sin** `Allow-Credentials`, porque el token va en `Authorization` y no hay cookies.
  - **No añadido:** hacer configurables los orígenes. Le corresponde al `ConfigProvider` de C5.1 (R6). `CorsPolicy` ya acepta cualquier lista de orígenes, así que solo faltará conectarla.
- **Clases / archivos:**
  - en `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/filter/`: `CorsFilter` y `CorsPolicy`;
  - `stackflow-adapter-jakarta/src/test/java/com/merlab/stackflow/adapter/jakarta/filter/CorsPolicyTest.java`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/CorsTest.java`.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `CorsPolicyTest` (unitario, 7 tests).
  - `CorsTest` (`@QuarkusTest`, 4 tests):
    - un preflight desde FlowScope da **`OPTIONS` → 204**, con `Allow-Origin`, métodos, cabeceras, `Max-Age` y `X-Correlation-Id`;
    - un preflight desde otro origen da 204 sin cabeceras CORS;
    - una respuesta normal (404) a FlowScope permite el origen y expone el correlationId;
    - sin `Origin` no hay cabeceras CORS.
  - En el log del build, el preflight aparece con su correlationId: `OPTIONS /stackflow/api/v1/json-check/login -> 204 (0 ms) [correlationId=…]`.
  - Totales: `adapter-jakarta` 50 tests, host 25, dominio 35, contrato 320 y ArchUnit 9.
- **Hito B3 · Filtros completo** (3/3).
- **Commit:** `[B3.3]`, con push de `v2`
- **Siguiente:** B4.1 crear `stackflow-runtime` (`EngineHealth`, `HealthState`, `MonitorService`/`MonitorServiceBean.health()`)

### [B4.1] `stackflow-runtime`: `MonitorService` y modelo de health · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Dominio**, paquete nuevo `domain.health` (Java puro, R1):
    - `HealthState`: `UP`, `DEGRADED`, `DOWN`, `NOT_INSTALLED`;
    - `EngineHealth(engine, state, components)`: el mapa de partes conserva el orden y no se puede modificar; `EngineHealth.of(engine, state)` crea uno sin partes.
  - **Módulo nuevo `stackflow-runtime`** (CDI, DA-006), con Jandex, `nb-configuration.xml` (JDK_21), en `<modules>` del padre y como dependencia de test de `stackflow-architecture-tests`:
    - `MonitorService.health()` devuelve un `EngineHealth` con engine `stackflow`, el estado global y el estado de cada componente;
    - `MonitorServiceBean` (`@ApplicationScoped`) es delgado (R2): reúne el health de cada componente y deja decidir a `HealthAggregator`;
    - `HealthAggregator` (Java puro) aplica las reglas de DISENO_CLASES_REST §5.5:
      - `DOWN` solo si la base de datos está `DOWN`;
      - `DEGRADED` si otro componente está `DOWN` o `DEGRADED`;
      - `NOT_INSTALLED` no es un fallo;
      - si no, `UP`.
  - **Todavía no hay componentes.** La base de datos llega en C1.6, MerLabCore en E1.5, y los motores opcionales con sus adaptadores. Hasta entonces el servidor informa `UP` sin componentes.
- **Clases / archivos:**
  - `stackflow-domain/src/main/java/com/merlab/stackflow/domain/health/`: `HealthState`, `EngineHealth`, `package-info`;
  - `stackflow-domain/src/test/java/com/merlab/stackflow/domain/health/EngineHealthTest.java`;
  - `stackflow-runtime/`: `pom.xml`, `nb-configuration.xml`; en `src/main/java/com/merlab/stackflow/runtime/`: `MonitorService`, `MonitorServiceBean`, `HealthAggregator`, `package-info`;
  - en `stackflow-runtime/src/test/java/com/merlab/stackflow/runtime/`: `HealthAggregatorTest` y `MonitorServiceBeanTest`;
  - `pom.xml`: módulo nuevo; `stackflow-architecture-tests/pom.xml`: dependencia de test.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, 8 módulos.
  - `EngineHealthTest` (3 tests), `HealthAggregatorTest` (6 tests), `MonitorServiceBeanTest` (1 test).
  - Se genera `META-INF/jandex.idx` en `stackflow-runtime`.
  - Totales: dominio 38 tests, `runtime` 7, contrato 320, `adapter-jakarta` 50, host 25 y ArchUnit 9.
- **Commit:** `[B4.1]`, con push de `v2`
- **Siguiente:** B4.2 `HealthResource` (`/health/live`, `/health/ready`) e `InfoResource`

### [B4.2] `HealthResource` e `InfoResource` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `adapter-jakarta`, paquete nuevo `common`, que ahora depende de `stackflow-runtime`.
  - **`HealthResource`**, público:
    - `GET /health/live` → `200 {"status":"UP","components":[]}`, porque solo comprueba que el proceso responde;
    - `GET /health/ready` → `HealthDTO` con el estado de `MonitorService.health()` y un componente por cada parte, en orden. Da **503** solo si el estado global es `DOWN` (base de datos caída); un motor caído da `200 DEGRADED`.
  - **`InfoResource`**: `GET /info` → `InfoDTO` con versión, `buildTime` y `engines` (los componentes sin la base de datos).
    - Los recuentos (`counts`) llegan con E3.4; hasta entonces van vacíos.
    - El diseño pide rol USER; el `@RolesAllowed` se aplica con la seguridad en C3.4.
  - **`HealthMapper`** (Java puro, R8): `live`, `toHealth`, `readyStatus` y `toInfo`.
  - **`BuildInfo`** en `runtime` (Java puro): lee versión y fecha de build de `build.properties`, que Maven rellena por resource filtering (`maven.build.timestamp`, ISO-8601 UTC). Si el archivo no está filtrado (por ejemplo, un IDE que copia recursos sin Maven), la versión es `unknown` y `buildTime` es nulo.
- **Clases / archivos:**
  - en `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/common/`: `HealthResource`, `InfoResource`, `HealthMapper`, `package-info`;
  - en `stackflow-adapter-jakarta/src/test/java/com/merlab/stackflow/adapter/jakarta/common/`: `HealthMapperTest` y `HealthResourceTest`;
  - `stackflow-runtime/src/main/java/com/merlab/stackflow/runtime/BuildInfo.java` y `stackflow-runtime/src/main/resources/com/merlab/stackflow/runtime/build.properties`;
  - `stackflow-runtime/src/test/java/com/merlab/stackflow/runtime/BuildInfoTest.java`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/HealthInfoTest.java`;
  - `stackflow-runtime/pom.xml` (resource filtering y formato de fecha) y `stackflow-adapter-jakarta/pom.xml` (dependencia de `runtime`).
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `HealthMapperTest` (5 tests) y `HealthResourceTest` (2 tests): base de datos caída → 503 `DOWN`; motor caído → 200 `DEGRADED`; `NOT_INSTALLED` se lista sin bajar el estado.
  - `BuildInfoTest` (2 tests).
  - `HealthInfoTest` (`@QuarkusTest`, 3 tests).
  - Con `quarkus:dev` y `curl` en el puerto 8090, todos con `X-Correlation-Id`:
    - `GET /stackflow/api/v1/health/live` → 200 `{"status":"UP","components":[]}`;
    - `GET /stackflow/api/v1/health/ready` → 200 `{"status":"UP","components":[]}`;
    - `GET /stackflow/api/v1/info` → 200 `{"version":"2.0.0-SNAPSHOT","buildTime":"…Z","engines":{},"counts":{}}`.
  - Totales: dominio 38 tests, `runtime` 9, contrato 320, `adapter-jakarta` 57, host 28 y ArchUnit 9.
- **Commit:** `[B4.2]`, con push de `v2`
- **Siguiente:** B4.3 OpenAPI con `quarkus-smallrye-openapi` y Swagger UI en `/stackflow/q/swagger-ui`

### [B4.3] OpenAPI y Swagger UI · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `host-quarkus`.
  - **`quarkus-smallrye-openapi`**:
    - documento OpenAPI 3.1 en **`/stackflow/q/openapi`** (YAML; JSON con `?format=json`);
    - Swagger UI en **`/stackflow/q/swagger-ui`**.
  - `application.properties`:
    - `info`: título "StackFlowServer API", versión = versión de la aplicación, descripción y licencia Apache 2.0;
    - `quarkus.swagger-ui.always-include=true`, para que Swagger UI también esté en la aplicación empaquetada (Quarkus solo lo incluye en dev y test por defecto) y sea la herramienta para probar los ejemplos.
  - Las rutas del documento llevan el root-path (`/stackflow/api/v1/...`), así que "Try it out" en Swagger llama a la URL correcta.
  - README: URLs de Swagger UI y del documento OpenAPI.
  - Los ejemplos reales (`@ExampleObject`) llegan en B4.4.
- **Clases / archivos:**
  - `stackflow-host-quarkus/pom.xml`;
  - `stackflow-host-quarkus/src/main/resources/application.properties`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/OpenApiTest.java`;
  - `README.md`.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `OpenApiTest` (`@QuarkusTest`, 2 tests): título y licencia, las tres rutas de B4.2, y Swagger UI responde 200 `text/html`.
  - Con `quarkus:dev` y `curl` en el puerto 8090:
    - `GET /stackflow/q/openapi` → 200, OpenAPI `3.1.0`, `info.version` `2.0.0-SNAPSHOT`, rutas `/stackflow/api/v1/health/live`, `/stackflow/api/v1/health/ready` y `/stackflow/api/v1/info`;
    - `GET /stackflow/q/swagger-ui/` → 200 `text/html`; sin la barra final redirige (302) a la URL con barra.
  - Totales: dominio 38 tests, `runtime` 9, contrato 320, `adapter-jakarta` 57, host 30 y ArchUnit 9.
- **Commit:** `[B4.3]`, con push de `v2`
- **Siguiente:** B4.4 anotaciones OpenAPI con ejemplos reales (`@ExampleObject`) en los resources existentes

### [B4.4] Ejemplos reales en OpenAPI · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`api-contract`**: `CommonExamples` (paquete `common`) guarda los ejemplos JSON como constantes (bloques de texto de Java, utilizables en anotaciones):
    - `HEALTH_LIVE`;
    - `HEALTH_READY_UP` (motores opcionales `NOT_INSTALLED`);
    - `HEALTH_READY_DEGRADED` (Pegasus caído);
    - `HEALTH_READY_DOWN` (base de datos caída, 503);
    - `INFO` (MerLabCore instalado, 50 operaciones RPN, 737 algoritmos);
    - `ERROR_INTERNAL` (500 tal como lo envía el servidor en PROD).
    
    `CommonExamplesTest` lee cada ejemplo en su DTO y lo valida, así que un ejemplo que no cumpla el contrato rompe el build. El contrato sigue sin dependencias nuevas.
  - **`adapter-jakarta`**: anotaciones MicroProfile OpenAPI (`microprofile-openapi-api`, provided) en los resources:
    - `HealthResource`: tag `Health`, `@Operation` en cada método; `@APIResponse` 200 (`up`, `degraded`), 503 (`down`) y 500 (`internalError`) en `/ready`, y 200 en `/live`;
    - `InfoResource`: tag `Info`, `@Operation`; `@APIResponse` 200 (`withMerLabCore`) y 500 (`internalError`).
  - Son GET sin parámetros: los ejemplos son de respuesta, y "Execute" en Swagger funciona sin rellenar nada.
- **Clases / archivos:**
  - `stackflow-api-contract/src/main/java/com/merlab/stackflow/contract/common/CommonExamples.java`;
  - `stackflow-api-contract/src/test/java/com/merlab/stackflow/contract/common/CommonExamplesTest.java`;
  - en `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/common/`: `HealthResource` e `InfoResource`;
  - `stackflow-adapter-jakarta/pom.xml`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/OpenApiTest.java`.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - `CommonExamplesTest` (3 tests).
  - `OpenApiTest`: test nuevo `endpointsCarryRealExamples`. Los ejemplos están en `/q/openapi` como objetos JSON (por ejemplo, el ejemplo 503 `down` tiene `components[0].status = DOWN` y el de `/info` tiene `counts.algorithms = 737`).
  - Swagger UI con `quarkus:dev` (navegador):
    - aparecen los tags `Health` e `Info` con sus descripciones;
    - en `/health/ready` se pueden elegir los ejemplos "All UP, optional engines not installed", "An engine is down", "Database down" y "Unexpected error";
    - "Try it out" → "Execute" da 200 `{"status":"UP","components":[]}` con `x-correlation-id`.
  - `curl`: `/health/live` y `/info` → 200.
  - Totales: dominio 38 tests, `runtime` 9, contrato 323, `adapter-jakarta` 57, host 31 y ArchUnit 9.
- **Hito B4 · Health, info y OpenAPI completo** (4/4).
- **Commit:** `[B4.4]`, con push de `v2`
- **Siguiente:** B5.1 `HealthIT`

### [B5.1] `HealthIT` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `host-quarkus/src/test`.
  - **`HealthIT`**: test HTTP de caja negra (R5) contra el servidor en marcha. Lee las respuestas en los DTO del contrato con Jackson por defecto, así que un campo de más o de menos hace fallar el test.
    - `/health/live` → 200 JSON, con `X-Correlation-Id`, y `{"status":"UP","components":[]}`;
    - `/health/ready` comprueba las reglas y no un estado fijo, porque depende de la instalación:
      - estado global UP, DEGRADED o DOWN;
      - 503 si y solo si es DOWN;
      - DOWN si y solo si la base de datos está DOWN;
      - cada componente tiene un estado válido;
    - si se envía `X-Correlation-Id: it-health-b51`, la respuesta lo devuelve igual.
  - `AbstractStackflowIT.get(path, headers...)`: GET con cabeceras opcionales. Las llamadas anteriores no cambian.
- **Clases / archivos:**
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/HealthIT.java`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/AbstractStackflowIT.java`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS. Sin `-Pit` no se ejecutan ITs.
  - Con `quarkus:dev` en marcha, `mvn -Pit,!pegasus,!modelforge verify`: BUILD SUCCESS. Failsafe en `host-quarkus`: `HealthIT` 3 tests y `IndexIT` 1.
  - El log del servidor muestra las peticiones del IT, entre ellas `GET /stackflow/api/v1/health/ready -> 200 [correlationId=it-health-b51]`.
- **Commit:** `[B5.1]`, con push de `v2`
- **Siguiente:** B5.2 `ErrorFormatIT` (404 y JSON inválido → `ErrorDTO` con `correlationId`)

### [B5.2] `ErrorFormatIT` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `host-quarkus/src/test`.
  - **`ErrorFormatIT`**: test HTTP de caja negra (R5). Lee el cuerpo en `ErrorDTO` con Jackson por defecto (un campo de más hace fallar el test), comprueba que la respuesta es JSON y que `status` coincide con el código HTTP.
    - ruta desconocida → **404 `NOT_FOUND`**, con mensaje, y el `correlationId` del cuerpo es el de la cabecera `X-Correlation-Id`;
    - con `X-Correlation-Id: it-error-b52` en la petición, ese valor vuelve en el cuerpo y en la cabecera;
    - método incorrecto (`DELETE /info`) → **405 `VALIDATION_FAILED`** (código más cercano, decisión de B2.4), con el `correlationId` de la cabecera.
  - `AbstractStackflowIT.send(method, path, headers...)`: peticiones sin cuerpo con cualquier método. `get` ahora la usa.
  - **JSON inválido:** el servidor todavía no tiene ningún endpoint que reciba un cuerpo (las clases `*CheckResource` solo existen en los `@QuarkusTest`). Decisión del usuario (08.12.2026): este caso se añade a `ErrorFormatIT` en **C3.2**, contra `POST /auth/login`. Queda anotado en el ROADMAP, en B5.2 y C3.2.
  - **Observación:** Quarkus REST no envía la cabecera `Allow` con sus 405. `WebApplicationExceptionMapper` la conservaría si viniera. El diseño no la pide, así que el IT no la comprueba.
- **Clases / archivos:**
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/ErrorFormatIT.java`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/AbstractStackflowIT.java`;
  - `docs/v2/ROADMAP.md` (B5.2 y C3.2).
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - Con `quarkus:dev` en marcha, `mvn -Pit,!pegasus,!modelforge verify`: BUILD SUCCESS. Failsafe en `host-quarkus`: `ErrorFormatIT` 3 tests, `HealthIT` 3 e `IndexIT` 1.
  - En el log del servidor: `GET …/no-such-endpoint -> 404 [correlationId=it-error-b52]` y `DELETE /stackflow/api/v1/info -> 405`.
  - El primer intento falló porque el IT esperaba la cabecera `Allow` (ver la observación).
- **Hito B5 · ITs base completo** (2/2). **Grupo B completo.**
- **Commit:** `[B5.2]`, con push de `v2`
- **Siguiente:** C1.1 crear `stackflow-storage`; Flyway con `quarkus-flyway` (`migrate-at-start`)

### [C1.1] `stackflow-storage` y Flyway · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Módulo nuevo `stackflow-storage`** (CDI + JPA, DA-006):
    - depende de domain, ports y la API de Jakarta EE;
    - Jandex, `nb-configuration.xml` (JDK_21), en `<modules>` del padre y como dependencia de test de `stackflow-architecture-tests`;
    - `package-info` y la carpeta de migraciones `src/main/resources/db/migration`, vacía hasta C1.2;
    - el host depende de él.
  - **Flyway** en el host: `quarkus-flyway` y `flyway-mysql` (soporte de MariaDB), con `quarkus.flyway.migrate-at-start=true`.
  - **`baseline-on-migrate` adelantado de C1.2 a C1.1**, por decisión del usuario (08.12.2026):
    - con Flyway activo, `quarkus:dev` no arrancaba: «Found non-empty schema(s) `stackflowdb` but no schema history table», porque `stackflowdb` ya tiene el esquema v1. Flyway no cambió nada;
    - configuración: `baseline-on-migrate=true`, `baseline-version=1`, `baseline-description=v1 schema (existing database)`;
    - en `stackflowdb`, Flyway solo creó `flyway_schema_history` con la línea de baseline (versión 1). Tablas y datos sin tocar;
    - `V001` (C1.2) se aplicará solo en bases vacías (tests, instalaciones nuevas);
    - ROADMAP C1.2 actualizado.
  - **Arranque desde el módulo:** NetBeans Run o `mvn quarkus:dev` en `stackflow-host-quarkus` resuelven los demás módulos desde `~/.m2`. Un módulo nuevo tiene que instalarse antes con "Clean and Build" en el proyecto padre (`mvn install`). La alternativa sin instalar es `mvn -pl stackflow-host-quarkus -am quarkus:dev` desde la raíz (Revisión 3 §15). README actualizado.
- **Clases / archivos:**
  - `stackflow-storage/`: `pom.xml`, `nb-configuration.xml`, `src/main/java/com/merlab/stackflow/storage/package-info.java`;
  - `pom.xml`, `stackflow-architecture-tests/pom.xml` y `stackflow-host-quarkus/pom.xml`;
  - `stackflow-host-quarkus/src/main/resources/application.properties`;
  - `docs/v2/ROADMAP.md` (C1.2) y `README.md`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, 9 módulos. En los `@QuarkusTest`, Flyway encontró `stackflowdb_test` vacía, creó `flyway_schema_history` y validó 0 migraciones.
  - `quarkus:dev` contra `stackflowdb`:
    - primer arranque: «Successfully baselined schema with version: 1» y «Schema `stackflowdb` is up to date»;
    - segundo arranque: «Current version of schema `stackflowdb`: 1», sin cambios;
    - `/health/ready` → 200.
  - `mvn -Pit,!pegasus,!modelforge verify` con el servidor en marcha: BUILD SUCCESS (`ErrorFormatIT` 3, `HealthIT` 3, `IndexIT` 1).
  - Después de `mvn install -DskipTests`, `quarkus:dev` arranca también desde el módulo.
- **Commit:** `[C1.1]`, con push de `v2`
- **Siguiente:** C1.2 `V001__baseline.sql` desde `docs/v1/sqlscript_stackflowdb.sql` (27 tablas)

### [C1.2] `V001__baseline.sql`: las 27 tablas de v1 · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`stackflow-storage/src/main/resources/db/migration/V001__baseline.sql`**: traducción de `docs/v1/sqlscript_stackflowdb.sql`, con las mismas 27 tablas y columnas:
    - todas `ENGINE=InnoDB`, `utf8mb4`, `utf8mb4_unicode_ci`;
    - PK, `UNIQUE` y las **29** FK de v1; las FK con nombre explícito `fk_<tabla>_<columna>`, para que las migraciones siguientes puedan referirse a ellas;
    - índices: los de v1 (PK y `UNIQUE`); InnoDB indexa cada FK. El diseño no pide más, así que no se añadió ninguno;
    - `finished_at`, `last_run_at` y `next_run_at` como `TIMESTAMP NULL` (opcionales, como en v1);
    - la columna `user` de `db_connections` entre comillas invertidas.
  - En `stackflowdb` (baseline versión 1, C1.1) Flyway **no** ejecuta V001: `001` = `1`. Se aplica solo en bases vacías: `stackflowdb_test` e instalaciones nuevas.
  - Flyway guarda la versión como `001` y el script con su ruta (`db/migration/V001__baseline.sql`).
- **Clases / archivos:**
  - `stackflow-storage/src/main/resources/db/migration/V001__baseline.sql`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/SchemaMigrationTest.java`.
- **Verificación:** `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS.
  - En el build, Flyway sobre `stackflowdb_test`: «Migrating schema to version "001 - baseline"» y «Successfully applied 1 migration».
  - **`SchemaMigrationTest`** (`@QuarkusTest`, 3 tests). Lee los nombres de tablas y FK del propio `V001` (en el jar de `storage`), así que test y migración no pueden separarse:
    - el historial de Flyway tiene `001 | db/migration/V001__baseline.sql | SQL | true`;
    - las **27 tablas** existen en `stackflowdb_test` con InnoDB y `utf8mb4_unicode_ci`;
    - las **29 FK** existen.
  - `quarkus:dev` contra `stackflowdb`: «Successfully validated 2 migrations», «Current version of schema `stackflowdb`: 1», «up to date. No migration necessary». V001 no se ejecutó y `/health/ready` → 200.
  - Totales: dominio 38 tests, `runtime` 9, contrato 323, `adapter-jakarta` 57, host 34 y ArchUnit 9.
- **Commit:** `[C1.2]`, con push de `v2`
- **Siguiente:** C1.3 `V002__jobs.sql` (`job_queue` ampliada + `job_events`)

### [C1.3] `V002__jobs.sql`: `job_queue` (UUID) y `job_events` · 08.12.2026
- **Agente:** Claude
- **Decisión del usuario (08.12.2026):** el diseño no era coherente. El ER (CL §6) y `JobEntity` (CL §3.7) definen `job_queue.id` como `VARCHAR(36)` UUID; RU §7 dice «ampliar» la tabla, y en v1 el id es `BIGINT AUTO_INCREMENT`, con `post_process_tasks.job_id` y `schedules.job_id` apuntándole como `BIGINT`. Se eligió **seguir el ER con UUID**, aceptando borrar las filas antiguas de `job_queue`, `post_process_tasks` y `schedules`.
- **Qué se hizo:** `stackflow-storage/src/main/resources/db/migration/V002__jobs.sql`.
  - Se **recrean** `schedules`, `post_process_tasks` y `job_queue` (DROP + CREATE) en lugar de alterarlas. Así el resultado es el mismo en todas las bases: en `stackflowdb` las FK de v1 tienen nombres generados por MariaDB.
  - **`job_queue`**, según el ER:
    - `id VARCHAR(36)` como PK;
    - `type VARCHAR(32)` y `status VARCHAR(16)`, ambos NOT NULL;
    - `payload_json` y `result_json` (`LONGTEXT`);
    - `error_code`, `error_message`, `engine_run_id` y `correlation_id`;
    - `created_by` (FK a `users`);
    - `created_at`, `started_at` y `finished_at`;
    - `version BIGINT` para el bloqueo optimista.
    
    Las columnas de v1 que el ER no lista se quedan como opcionales: `entity_type`, `entity_id` y `priority`. `user_id` y `payload` pasan a ser `created_by` y `payload_json`. Índices recomendados por el diseño: `(status, type)` y `(created_at)`.
  - **`job_events`** (nueva):
    - `id`, `job_id VARCHAR(36)` (FK), `seq`, `ts`, `node`, `status` y `message`;
    - `UNIQUE (job_id, seq)`.
  - **`post_process_tasks`** y **`schedules`**: iguales que en V001, salvo `job_id VARCHAR(36)`.
- **Clases / archivos:**
  - `stackflow-storage/src/main/resources/db/migration/V002__jobs.sql`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/JobsMigrationTest.java`;
  - `SchemaMigrationTest`: la FK `fk_job_queue_user_id` de V001 ya no se espera, porque ahora es `fk_job_queue_created_by`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS. Flyway en `stackflowdb_test`: «Migrating schema to version "002 - jobs"».
  - **`JobsMigrationTest`** (`@QuarkusTest`, 4 tests):
    - `job_events` tiene exactamente las columnas del ER (tipos incluidos);
    - `job_queue` tiene las columnas del ER y las de v1 que se conservan, y ya no tiene `user_id` ni `payload`;
    - `job_id` es `varchar(36)` en `post_process_tasks` y en `schedules`;
    - un `seq` repetido en el mismo job o un evento sin job dan `SQLIntegrityConstraintViolationException` (dentro de una transacción que se deshace al final).
  - **`stackflowdb`**:
    - `quarkus:dev`: «Migrating schema `stackflowdb` to version "002 - jobs"», «now at version v002», y `/health/ready` → 200;
    - `JobsMigrationTest` ejecutado una vez contra `stackflowdb` (`-D%test.quarkus.datasource.jdbc.url=…/stackflowdb`): 4/4 en verde. Es el equivalente de `DESCRIBE job_events`.
  - Totales: dominio 38 tests, `runtime` 9, contrato 323, `adapter-jakarta` 57, host 38 y ArchUnit 9.
- **Commit:** `[C1.3]`, con push de `v2`
- **Siguiente:** C1.4 `V003__security.sql` (`api_keys` + roles ADMIN, ANALYST, VIEWER, AUDITOR)

### [C1.4] `V003__security.sql`: `api_keys` y los cuatro roles · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** `stackflow-storage/src/main/resources/db/migration/V003__security.sql`.
  - **`api_keys`** (nueva). El diseño no lista sus columnas: salen del contrato (`contract.auth.ApiKeyDTO` y `ApiKeyCreateDTO`) y de la Revisión 3 §13 (hash SHA-256):
    - `id`;
    - `user_id` (FK a `users`);
    - `name VARCHAR(100)` y `prefix VARCHAR(16)`;
    - `key_hash CHAR(64)` (hex del SHA-256, `UNIQUE`). El secreto no se guarda nunca;
    - `created_at`, `expires_at` y `last_used_at`.
  - **Roles** del Anexo A.5 (`VIEWER`, `ANALYST`, `AUDITOR`, `ADMIN`) con su descripción, insertados con `INSERT IGNORE`: si un rol ya existe, no se toca.
  - **Observación:** `stackflowdb` conserva los roles de v1 **`ROLE_NORMAL`** y **`ROLE_SUPERADMIN`**. No se borraron ni se renombraron, porque eso no se decidió. Queda pendiente decidir, con los usuarios (C1.7, C2), si se pasan a los roles nuevos.
- **Clases / archivos:**
  - `stackflow-storage/src/main/resources/db/migration/V003__security.sql`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/SecurityMigrationTest.java`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS. Flyway en `stackflowdb_test`: «Migrating schema to version "003 - security"».
  - **`SecurityMigrationTest`** (`@QuarkusTest`, 3 tests):
    - existen los 4 roles;
    - `api_keys` tiene exactamente las columnas y tipos indicados;
    - un `key_hash` repetido y una clave sin usuario dan `SQLIntegrityConstraintViolationException` (dentro de una transacción que se deshace al final).
  - **`stackflowdb`**:
    - `SecurityMigrationTest` y `JobsMigrationTest` ejecutados contra ella: «Migrating schema `stackflowdb` to version "003 - security"», 7/7 en verde;
    - roles: `[ADMIN, ANALYST, AUDITOR, ROLE_NORMAL, ROLE_SUPERADMIN, VIEWER]`.
  - Totales: dominio 38 tests, `runtime` 9, contrato 323, `adapter-jakarta` 57, host 41 y ArchUnit 9.
- **Commit:** `[C1.4]`, con push de `v2`
- **Siguiente:** C1.5 `V004__files.sql` (`stored_files`)

### [C1.5] `V004__files.sql`: `stored_files` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:** `stackflow-storage/src/main/resources/db/migration/V004__files.sql`.
  - **`stored_files`** (nueva): solo los metadatos. Los bytes van a disco, bajo `stackflow.storage.dir` (Revisión 3 §6: la BD nunca guarda archivos grandes). Columnas:
    - los campos de `StoredFile` (Revisión 3 §6): `id`, `file_name VARCHAR(255)`, `media_type VARCHAR(255)`, `size_bytes`, `sha256 CHAR(64)` y `origin VARCHAR(16)` (`UPLOAD`, `EXPORT` o `JOB`);
    - `created_at`, del contrato `StoredFileDTO`;
    - `owner_id` (FK a `users`, opcional), por el `owner` de `FileStorageServiceBean.store(…, owner)`. Un archivo escrito por un job puede no tener usuario.
  - Índice `idx_stored_files_sha256`: el contrato usa `sha256` para detectar duplicados.
  - TRACKING C1.7: queda anotado decidir con el usuario qué pasa con los roles v1 `ROLE_NORMAL` y `ROLE_SUPERADMIN` (observación de C1.4).
- **Clases / archivos:**
  - `stackflow-storage/src/main/resources/db/migration/V004__files.sql`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/FilesMigrationTest.java`;
  - `docs/v2/TRACKING.md` (nota en C1.7).
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS. Flyway en `stackflowdb_test`: «Migrating schema to version "004 - files"».
  - **`FilesMigrationTest`** (`@QuarkusTest`, 3 tests):
    - `stored_files` tiene exactamente las columnas y tipos indicados;
    - existe el índice sobre `sha256`;
    - un archivo sin `owner_id` se acepta y uno con un `owner_id` inexistente se rechaza (dentro de una transacción que se deshace al final).
  - **`stackflowdb`**: «Migrating schema `stackflowdb` to version "004 - files"», y `FilesMigrationTest`, `JobsMigrationTest` y `SecurityMigrationTest` contra ella: 10/10.
  - Totales: dominio 38 tests, `runtime` 9, contrato 323, `adapter-jakarta` 57, host 44 y ArchUnit 9.
- **Commit:** `[C1.5]`, con push de `v2`
- **Siguiente:** C1.6 Hibernate ORM (entidades de `storage` indexadas con Jandex) + health de la BD en `MonitorServiceBean`

### [C1.6] Hibernate ORM + health de la BD en `MonitorServiceBean` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Hibernate ORM**: `quarkus-hibernate-orm` en el host y `quarkus.hibernate-orm.schema-management.strategy=none`, porque el esquema lo gestiona Flyway. Las entidades de `stackflow-storage` se encuentran por su índice Jandex. Aún no hay entidades: el primer `@Entity` llega en C2, y entonces se confirma que se detecta. Hibernate ORM ya arranca («HHH008540», PU `<default>`) y `hibernate-orm` aparece entre las features instaladas.
  - **Health de la BD** (Revisión 3 §11.1: sustituye a `DatabaseHealthBean`): la nueva clase `DatabaseHealth` (Java puro) lee el health check de readiness del DataSource de Quarkus («Database connections health check»). Lo convierte en el componente `database` con estado `UP` o `DOWN`. Si otro check lanza una excepción, se omite.
  - `MonitorServiceBean` recibe por constructor los checks `@Readiness` (`Instance<HealthCheck>`) y añade ese componente. `HealthAggregator` no cambia: si la BD está `DOWN`, el servidor está `DOWN` y `/health/ready` responde 503.
  - `microprofile-health-api` (provided) en `stackflow-runtime`.
- **Clases / archivos:**
  - `stackflow-runtime/src/main/java/com/merlab/stackflow/runtime/DatabaseHealth.java` (nuevo);
  - `stackflow-runtime/src/main/java/com/merlab/stackflow/runtime/MonitorServiceBean.java`;
  - `stackflow-runtime/pom.xml`, `stackflow-host-quarkus/pom.xml`;
  - `stackflow-host-quarkus/src/main/resources/application.properties`;
  - tests: `MonitorServiceBeanTest` (4 tests, con checks simulados) y `HealthInfoTest.readyShowsTheDatabase`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS. Totales: dominio 38 tests, `runtime` 12, contrato 323, `adapter-jakarta` 57, host 44 y ArchUnit 9.
  - `quarkus:dev` contra `stackflowdb` (esquema 004):
    - `GET /api/v1/health/ready` responde 200 con `{"status":"UP","components":[{"name":"database","status":"UP"}]}`;
    - `/api/v1/info` responde 200;
    - `/q/health/ready` muestra «Database connections health check» UP.
  - `mvn -Pit verify` con el servidor en marcha: `ErrorFormatIT`, `HealthIT` e `IndexIT` 7/7.
- **Commit:** `[C1.6]`, con push de `v2`
- **Siguiente:** C1.7 👤 Admin inicial desde `STACKFLOW_ADMIN_PASSWORD` (`AdminBootstrapBean`)

### [C1.7] 👤 Admin inicial desde `STACKFLOW_ADMIN_PASSWORD` (`AdminBootstrapBean`) · 08.12.2026
- **Agente:** Claude, con el usuario
- **Decisiones del usuario (08.12.2026):**
  - **Usuario `admin`:** se reutiliza. Mientras ningún usuario tenga el rol `ADMIN`, `admin` recibe ese rol y la contraseña de la variable (se crea con `admin@localhost` si no existe). Cuando ya hay un ADMIN, no se toca nada.
  - **Roles v1:** `V005__roles_v1.sql`. `ROLE_NORMAL` pasa a `ANALYST`. `ROLE_SUPERADMIN` desaparece sin sustituto: así el bootstrap encuentra al `admin` de v1 sin ADMIN y la contraseña de los datos de prueba de v1 deja de valer. Después se borran los dos roles.
  - **Tests:** el bootstrap no se ejecuta al arrancar los tests (`%test.stackflow.admin.bootstrap.enabled=false`). Antes, un Clean and Build en NetBeans con la variable puesta creó `admin` en `stackflowdb_test` con la contraseña real. Ese usuario se borró.
  - **Log limpio:** el `SEVERE` que `ErrorMappingTest` provoca a propósito ya no aparece en la salida de los tests, porque ese logger está en `OFF` en `%test`. El error simulado tiene un texto neutro (`X-4711`). El servidor real sigue registrando como `SEVERE` todo error inesperado real.
- **Qué se hizo:**
  - **`stackflow-storage`**, paquete `bootstrap`:
    - `AdminBootstrap` (Java puro, R2) decide la acción: `SKIP_NO_PASSWORD`, `SKIP_ADMIN_EXISTS`, `PROMOTE_EXISTING` o `CREATE`.
    - `AdminAccountDao`/`AdminAccountDaoBean` usan SQL nativo con `EntityManager` (R4). Las entidades llegan en C2.1.
    - `AdminBootstrapBean` (`@Transactional`) guarda la contraseña como hash BCrypt (`jbcrypt` 0.4, como v1) y nunca la escribe en el log.
  - **Host:** `AdminBootstrapStartup` observa `StartupEvent`. El evento estándar `@Initialized(ApplicationScoped.class)` llega antes de que Hibernate esté listo («ActiveResult … not initialized yet»). Así `storage` no depende de Quarkus.
  - **Configuración:**
    - `.gitignore`: `ObjectStore/` (registro de transacciones de Narayana);
    - `README.md`: cómo funciona la variable.
- **Clases / archivos:**
  - `stackflow-storage/src/main/java/com/merlab/stackflow/storage/bootstrap/`: `AdminBootstrap`, `AdminAccountDao`, `AdminAccountDaoBean`, `AdminBootstrapBean`;
  - `stackflow-storage/src/main/resources/db/migration/V005__roles_v1.sql`;
  - `stackflow-host-quarkus/src/main/java/com/merlab/stackflow/host/AdminBootstrapStartup.java`;
  - `pom.xml` (`jbcrypt.version`), `stackflow-storage/pom.xml`, `application.properties`, `README.md`, `.gitignore`;
  - tests:
    - `AdminBootstrapTest` (4) y `AdminBootstrapBeanTest` (4, con DAO en memoria);
    - `AdminBootstrapDbTest` (3);
    - `ErrorCheckResource` y `ErrorMappingTest` (texto neutro).
- **Verificación:**
  - **Paso del usuario (👤):**
    - puso `STACKFLOW_ADMIN_PASSWORD` con `setx` y arrancó con NetBeans Run;
    - el log mostró «Initial administrator: user 'admin' is now ADMIN»;
    - `/health/ready` respondió 200 UP con `database` UP.
  - **`stackflowdb`**: V005 aplicada. Roles por usuario:

    | Usuario | Rol |
    |---|---|
    | `admin` | ADMIN |
    | `buddy` | ANALYST |
    | `milly` | ANALYST |
    | `milo` | ANALYST |
    | `alice` | ninguno |

    Roles existentes: ADMIN, ANALYST, AUDITOR, VIEWER.
  - **`clean verify` con la variable puesta** (valor inventado): BUILD SUCCESS y 0 líneas `SEVERE`. `AdminBootstrapDbTest.theStartOfTheTestsCreatesNoAdministrator` confirma que `stackflowdb_test` no tiene administrador.
  - Totales: dominio 38 tests, `runtime` 12, `storage` 8, contrato 323, `adapter-jakarta` 57, host 47 y ArchUnit 9.
  - El login con `admin` se comprueba en C3.
- **Commit:** `[C1.7]`, con push de `v2`
- **Siguiente:** C2.1 Entidades `Users`, `Roles`, `UserRoles`; `UserDao`/`UserDaoBean`, `RoleDao`/`RoleDaoBean`

### [C2.1] Entidades `Users`, `Roles`; `UserDao`/`UserDaoBean`, `RoleDao`/`RoleDaoBean` · 08.12.2026
- **Agente:** Claude
- **Decisión del usuario (08.12.2026):** `user_roles` se traduce **como en v1**: es la tabla de unión del `@ManyToMany` `Users.rolesList` y no tiene entidad propia, porque no tiene columnas propias. El nombre `UserRoles` del roadmap se refiere a esa tabla.
- **Qué se hizo:** traducción de las entidades y los DAOs de v1 (`persistence.entity`, `persistence.dao`) a `stackflow-storage`.
  - **Entidades** (`com.merlab.stackflow.storage.entity`): `Users` y `Roles`. Mismas columnas, validaciones y named queries que en v1. Cambios respecto a v1:
    - sin anotaciones JAXB, porque el JSON va por DTOs;
    - `createdAt` es un `Instant`, no un `Date` con `@Temporal`, y es `insertable = false`: lo pone la BD (`DEFAULT CURRENT_TIMESTAMP`). En v1, Hibernate insertaba `NULL`;
    - `equals` y `hashCode` por id, con `instanceof` de Java 21.
    Las relaciones de `Users` con proyectos, pipelines, señales, etc. se añaden cuando lleguen esas entidades.
  - **DAOs** (`com.merlab.stackflow.storage.dao`): `UserDao`/`UserDaoBean` y `RoleDao`/`RoleDaoBean`, con los mismos métodos que `UserDaoLocal` y `RoleDaoLocal` de v1. Los `find…` devuelven `null` si no encuentran nada, como en v1. `@Stateless` pasa a `@ApplicationScoped` + `@Transactional` (Revisión 3 §4.1).
  - Hibernate ORM encuentra las entidades por el índice Jandex de `storage`. Esto queda confirmado: es lo que C1.6 dejó pendiente.
- **Clases / archivos:**
  - `stackflow-storage/src/main/java/com/merlab/stackflow/storage/entity/Users.java` y `Roles.java`;
  - `stackflow-storage/src/main/java/com/merlab/stackflow/storage/dao/UserDao.java`, `UserDaoBean.java`, `RoleDao.java` y `RoleDaoBean.java`;
  - `stackflow-host-quarkus/src/test/java/com/merlab/stackflow/host/UserRoleDaoTest.java`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, 0 líneas `SEVERE`.
  - **`UserRoleDaoTest`** (`@QuarkusTest`, 6 tests; los que escriben usan `@TestTransaction` y se deshacen al final):
    - los cuatro roles del Anexo A.5;
    - crear, cambiar y borrar un rol;
    - un usuario guardado tiene id, roles y `createdAt` puesto por la BD;
    - `update` cambia el email y los roles;
    - `delete` borra también sus filas en `user_roles`;
    - un usuario o rol inexistente devuelve `null`.
  - El mismo test contra `stackflowdb`: en verde, y no deja nada.
  - Totales: dominio 38 tests, `runtime` 12, `storage` 8, contrato 323, `adapter-jakarta` 57, host 53 y ArchUnit 9.
- **Commit:** `[C2.1]`, con push de `v2`
- **Siguiente:** C2.2 Crear `stackflow-security`; `UserService`/`UserServiceBean` (BCrypt; 409 por duplicados)

### [C2.2] `stackflow-security`; `UserService`/`UserServiceBean` (BCrypt; 409 por duplicados) · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Módulo nuevo `stackflow-security`** (Revisión 3 §2), con:
    - dependencias: `domain`, `storage`, `jakartaee-api` y `jbcrypt`;
    - Jandex y `nb-configuration.xml`;
    - entrada en los módulos del padre, en `architecture-tests` (test) y en el host.
  - **`UserService`/`UserServiceBean`**: traducción del `UserServiceLocal`/`UserServiceBean` de v1. Mismos métodos y misma lógica (`registerUser`, `getUserById`, `getUserByUsername`, `listUsers`, `updateUser`, `deleteUser`, `authenticate`). Cambios respecto a v1:
    - `@Stateless` + `@EJB` pasan a `@ApplicationScoped` + `@Transactional`, con inyección por constructor;
    - los errores pasan a los códigos de la API (B2):
      - nombre ocupado: de `IllegalArgumentException` a **`ConflictException` (409 `CONFLICT`)**;
      - usuario inexistente en `getUserById` y `updateUser`: de `jakarta.ws.rs.NotFoundException` / `IllegalArgumentException` a **`NotFoundException` (404)**;
    - **«409 por duplicados» incluye el email**. `users.email` es `UNIQUE`; sin esta comprobación, un email repetido daría un error de la BD (500). Para ello `UserDao` gana **`findByEmail`**, que usa la named query `Users.findByEmail` de v1;
    - `authenticate` con contraseña `null` devuelve `null` en lugar de lanzar una excepción;
    - no se traduce `authenticate2`: en v1 no estaba en la interfaz y comparaba la contraseña en texto plano.
  - **Salida limpia**: Mockito se carga como agente Java (`maven-dependency-plugin:properties` + `-javaagent` en surefire). Así no aparecen los avisos «self-attaching» y «A Java agent has been loaded dynamically».
- **Clases / archivos:**
  - `stackflow-security/pom.xml`, `nb-configuration.xml` y `package-info.java`;
  - `stackflow-security/src/main/java/com/merlab/stackflow/security/UserService.java` y `UserServiceBean.java`;
  - `stackflow-security/src/test/java/com/merlab/stackflow/security/UserServiceBeanTest.java`;
  - `stackflow-storage/.../dao/UserDao.java` y `UserDaoBean.java` (`findByEmail`);
  - `pom.xml` (módulo, `maven-dependency-plugin`), `stackflow-architecture-tests/pom.xml`, `stackflow-host-quarkus/pom.xml`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean verify`: BUILD SUCCESS, 0 líneas `SEVERE` y sin avisos de Mockito.
  - **`UserServiceBeanTest`** (JUnit + Mockito, 10 tests):
    - registrar guarda un hash BCrypt;
    - nombre y email ocupados dan 409 y no se guarda nada;
    - un id inexistente da 404;
    - get, list y búsqueda por nombre;
    - `update` mantiene el nombre y el hash si no llega contraseña, y cifra una contraseña nueva;
    - `update` con el email de otro usuario da 409;
    - `delete` de un usuario existente lo borra, y de uno inexistente no hace nada;
    - `authenticate` comprueba el hash.
  - Totales: dominio 38 tests, `runtime` 12, `storage` 8, `security` 10, contrato 323, `adapter-jakarta` 57, host 53 y ArchUnit 9.
- **Commit:** `[C2.2]`, con push de `v2`
- **Siguiente:** C2.3 `UserMapper` + `UserResource` (`/users` CRUD, `/users/{id}/roles`)

### [C2.3] `UserMapper` + `UserResource` (`/users` CRUD, `/users/{id}/roles`) · 08.12.2026
- **Agente:** Claude
- **Decisión del usuario (08.12.2026):** **`V006__users_v1_data.sql`**. Los usuarios de v1 no cumplían el contrato `UserDTO`: todos tenían `created_at = NULL` y `alice` no tenía ningún rol. V006 pone la fecha de la migración donde falta la fecha (la real no se conoce) y da `VIEWER` a quien no tenga rol. El contrato no cambia.
- **Qué se hizo:**
  - **API** (contrato ya existente: `UserCreateDTO`, `UserUpdateDTO`, `RoleAssignmentDTO`, `UserDTO`, `ApiPaths.Users`):

    | Endpoint | Respuesta |
    |---|---|
    | `GET /users` | 200, lista |
    | `GET /users/{id}` | 200 / 404 |
    | `POST /users` | 201 + `Location`; sin roles, el usuario recibe `VIEWER`; 400 / 409 |
    | `PUT /users/{id}` | 200; un campo ausente no cambia; 400 / 404 / 409 |
    | `PUT /users/{id}/roles` | 200; reemplaza todos los roles; 400 / 404 |
    | `DELETE /users/{id}` | 204, también si el usuario no existe (como v1) |

    El rol ADMIN se exige a partir de C3.4.
  - **`UserResource`** (`adapter-jakarta`, recurso delgado) y **`UserMapper`** (Java puro, R8). La respuesta nunca contiene la contraseña ni su hash, y los roles van ordenados.
  - **Ejemplos reales en Swagger**: `UserExamples` en el contrato (peticiones, usuario, lista y errores 400/404/409) y `UserExamplesTest`, que valida cada ejemplo contra su DTO.
  - **`UserService`**:
    - `registerUser(user, roleNames)` y `assignRoles(id, roleNames)`. Un rol desconocido da 400;
    - `updateUser` modifica el usuario guardado en lugar de hacer `merge` del que recibe. Así un campo ausente y los roles se mantienen, como pide `UserUpdateDTO`. En v1, `merge` borraba los roles.
  - **`storage`**:
    - `Users.rolesList` pasa a `EAGER`: cada `UserDTO` y cada login necesitan los roles, y son 4 como máximo;
    - `UserDaoBean.save` hace `flush` + `refresh`, para devolver el `createdAt` que pone la BD.
  - **Host**:
    - `quarkus-hibernate-validator`: `@Valid` en los cuerpos. Un DTO inválido da 400 `VALIDATION_FAILED` con un detalle por campo, en formato `ErrorDTO` (comprobado);
    - **zona horaria**: `sessionVariables=time_zone='+00:00'`. MariaDB funciona en hora local (CET) y Hibernate lee `TIMESTAMP` → `Instant` como UTC, así que `createdAt` salía una hora adelantado. Las columnas `TIMESTAMP` se guardan en UTC y MariaDB las convierte, de modo que los datos guardados siguen siendo correctos. Nota para pasos futuros: las columnas `DATETIME` de v1 con datos (p. ej. señales) guardan hora local y habrá que revisarlas cuando lleguen sus entidades.
  - **IT**: `AbstractStackflowIT.sendJson(method, path, json, headers…)`.
- **Clases / archivos:**
  - `stackflow-adapter-jakarta/src/main/java/com/merlab/stackflow/adapter/jakarta/user/UserResource.java` y `UserMapper.java`;
  - `stackflow-api-contract/src/main/java/com/merlab/stackflow/contract/user/UserExamples.java`;
  - `stackflow-security/.../UserService.java` y `UserServiceBean.java`;
  - `stackflow-storage/.../entity/Users.java`, `dao/UserDao.java`, `dao/UserDaoBean.java` y `db/migration/V006__users_v1_data.sql`;
  - `stackflow-adapter-jakarta/pom.xml` (`security`), `stackflow-host-quarkus/pom.xml` (`quarkus-hibernate-validator`), `application.properties`;
  - tests:
    - `UserExamplesTest` (3), `UserMapperTest` (3) y `UserServiceBeanTest` (13);
    - `UserResourceTest` (5), `UsersDataMigrationTest` (2) y `UserRoleDaoTest` (comprueba que `createdAt` es la hora real);
    - `UsersIT` y `AbstractStackflowIT`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean install`: BUILD SUCCESS, 0 líneas `SEVERE`.
  - `mvn -Pit verify` con el servidor en marcha: `ErrorFormatIT`, `HealthIT`, `IndexIT` y **`UsersIT`** (8/8). `UsersIT` recorre crear, leer, listar, 409, cambiar email, roles, 400, borrar y 404, y no deja nada en la BD.
  - **`stackflowdb`**: «Migrating schema `stackflowdb` to version "006 - users v1 data"». `GET /users` devuelve los 5 usuarios con roles y `createdAt` (`admin`: `2026-12-08T19:04:58Z`, es decir, las 20:04:58 en hora de Alemania). La OpenAPI incluye los ejemplos y Swagger UI responde 200.
  - Totales: dominio 38 tests, `runtime` 12, `storage` 8, `security` 13, contrato 326, `adapter-jakarta` 60, host 60 y ArchUnit 9.
- **Commit:** `[C2.3]`, con push de `v2`
- **Siguiente:** C3.1 `JwtServiceBean` (HS256, secreto y caducidad de la config)

### [C3.1] `JwtServiceBean` (HS256, secreto y caducidad de la config) · 08.12.2026
- **Agente:** Claude
- **Decisión del usuario (08.12.2026):** **toda la configuración secreta va en un archivo**, `config/stackflow.local.properties` (fuera de git, ya cargado por `quarkus.config.locations`), no en variables de entorno, porque son incómodas y obligarían a escribir scripts. Afecta también a C1.7: la contraseña del admin pasa a ser la clave `stackflow.admin.password`. Las variables de entorno con el mismo nombre (`STACKFLOW_ADMIN_PASSWORD`, `STACKFLOW_JWT_SECRET`) siguen funcionando, porque Quarkus las asocia a la misma clave, pero no hacen falta.
- **Qué se hizo:**
  - **`JwtCodec`** (Java puro, R2) usa `jose4j`, la misma librería que SmallRye JWT de Quarkus, con la versión del BOM.
    - **Emite** tokens HS256 con `iss=stackflow`, `sub` (usuario), `roles`, `iat`, `exp` y `jti`.
    - **Solo acepta** tokens HS256 con firma correcta, este emisor, un sujeto y una caducidad futura. Se rechazan `alg: none`, otra clave, un payload cambiado, un token caducado y la basura.
    - El secreto necesita **al menos 32 caracteres** (256 bits para HS256).
  - **`JwtService`/`JwtServiceBean`**: `issue(username, roles)` y `verify(token)`. Leen `stackflow.jwt.secret` y `stackflow.jwt.expiry` (ISO-8601, **por defecto `PT8H`**) con `@ConfigProperty`. Sin un secreto válido, el servidor arranca igual, y cada llamada falla con un mensaje que nombra la clave y el archivo. `IssuedToken` y `TokenClaims` son records; `IssuedToken.toString()` solo muestra el principio del token.
  - **Admin (C1.7)**: `AdminBootstrapStartup` lee `stackflow.admin.password` en lugar de `System.getenv`. `AdminBootstrap.PASSWORD_KEY` es nueva.
  - **Configuración**:
    - `application.properties`: `stackflow.jwt.expiry=PT8H` y `%test.stackflow.jwt.secret` (un secreto solo para tests, que no firma nada real);
    - plantilla `config/stackflow.local.properties.example`: `stackflow.jwt.secret`, `stackflow.jwt.expiry` y `stackflow.admin.password` (comentada);
    - `README.md`.
  - R6 (`ConfigProvider` + `ConfigKeys`) llega en C5.1. Hasta entonces, las claves son constantes de `JwtServiceBean` y `AdminBootstrap`.
- **Clases / archivos:**
  - `stackflow-security/src/main/java/com/merlab/stackflow/security/JwtCodec.java`, `JwtService.java`, `JwtServiceBean.java`, `IssuedToken.java` y `TokenClaims.java`;
  - `stackflow-security/pom.xml` (`jose4j`, `microprofile-config-api`);
  - `stackflow-storage/.../bootstrap/AdminBootstrap.java` y `AdminBootstrapBean.java`;
  - `stackflow-host-quarkus/.../AdminBootstrapStartup.java` y `application.properties`;
  - `config/stackflow.local.properties.example` y `README.md`;
  - tests: `JwtCodecTest` (9), `JwtServiceBeanTest` (2) y `JwtConfigTest` (`@QuarkusTest`).
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean install`: BUILD SUCCESS, 0 líneas `SEVERE`, ningún aviso nuevo.
  - Totales: dominio 38 tests, `runtime` 12, `storage` 8, `security` 24, contrato 326, `adapter-jakarta` 60, host 61 y ArchUnit 9.
- **Pendiente del usuario (antes de C3.2):** añadir `stackflow.jwt.secret` a `config/stackflow.local.properties`.
- **Commit:** `[C3.1]`, con push de `v2`
- **Siguiente:** C3.2 `AuthResource` (`POST /auth/login`, `GET /auth/me`) + caso de JSON inválido en `ErrorFormatIT`

### [C3.2] `AuthResource` (`POST /auth/login`, `GET /auth/me`) + JSON inválido en `ErrorFormatIT` · 08.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`UnauthorizedException`** (dominio): `ErrorCode.UNAUTHORIZED`, es decir 401, como `ErrorDTO`.
  - **`AuthService`/`AuthServiceBean`** (`security`):
    - `login(username, password)` comprueba el hash BCrypt con `UserService.authenticate` y emite el JWT con `JwtService`. Los roles van ordenados.
    - Un usuario desconocido y una contraseña incorrecta dan **el mismo 401** («Invalid user name or password»).
    - El log anota el login fallido con el nombre de usuario solamente (INFO), nunca con la contraseña.
    - `currentUser(token)` devuelve 401 («Missing, invalid or expired token») si falta el token, si es inválido o caducado, o si su usuario ya no existe.
    - `LoginResult` es un record (token + usuario).
  - **`AuthResource`** (`/auth`, tag «Auth»): `POST /login` (`@Valid LoginDTO`, devuelve `TokenDTO`) y `GET /me` (cabecera `Authorization: Bearer …`, devuelve `MeDTO`). Lleva OpenAPI completo, con ejemplos 200, 400 y 401. **`AuthMapper`** (Java puro, R8) convierte a DTO y extrae el token Bearer (sin distinguir mayúsculas; otro esquema da `null`).
  - **`AuthExamples`** (contrato), ejemplos reales para Swagger:
    - el token es un JWT auténtico, generado con `JwtCodec` y una clave de documentación que no firma nada más;
    - el 400 de JSON roto es la respuesta que da el servidor (`VALIDATION_FAILED`, «HTTP 400 Bad Request», vista en `AuthResourceTest`).
  - **`ErrorFormatIT`**: el caso de JSON inválido contra `POST /auth/login` pendiente de B5.2. Comprueba el 400 `ErrorDTO` con el `correlationId` de la cabecera.
  - `GET /auth/me` lee la cabecera él mismo de momento. En C3.3, el `AuthFilter` pasa el usuario por el `SecurityContext`.
- **Clases / archivos:**
  - `stackflow-domain/.../error/UnauthorizedException.java`, más un caso en `StackflowExceptionTest`;
  - `stackflow-security/.../AuthService.java`, `AuthServiceBean.java` y `LoginResult.java`;
  - `stackflow-adapter-jakarta/.../auth/AuthResource.java` y `AuthMapper.java`;
  - `stackflow-api-contract/.../auth/AuthExamples.java`;
  - tests: `AuthServiceBeanTest` (4, Mockito), `AuthMapperTest` (3), `AuthExamplesTest` (2), `AuthResourceTest` (4, `@QuarkusTest`), `AuthIT` (nuevo) y `ErrorFormatIT` (+1).
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean install`: BUILD SUCCESS, 0 líneas `SEVERE`, ningún aviso nuevo.
  - Totales: dominio 39 tests, `runtime` 12, `storage` 8, `security` 28, contrato 328, `adapter-jakarta` 63, host 65 y ArchUnit 9.
  - ITs (`-Pit`, contra `quarkus:dev`): 10 de 10 en verde (`AuthIT`, `ErrorFormatIT` 4, `HealthIT` 3, `IndexIT` y `UsersIT`). Log del servidor limpio.
  - `AuthIT` pasó después de que el usuario añadiera `stackflow.jwt.secret` en `config/stackflow.local.properties`; sin la clave, el login da 500 con un mensaje que nombra la clave y el archivo.
- **Commit:** `[C3.2]`, con push de `v2`
- **Siguiente:** C3.3 `AuthFilter` (Bearer o `X-API-Key`, luego `SecurityContext`)

### [C3.2] Corrección: botón «Authorize» de Swagger (esquema Bearer) · 08.12.2026
- **Agente:** Claude
- **Motivo (lo vio el usuario):** en Swagger UI, `GET /auth/me` decía «No parameters». La norma de OpenAPI hace que una cabecera llamada `Authorization` no se muestre como parámetro, así que no había dónde pegar el token.
- **Qué se hizo:**
  - `AuthResource` declara el *security scheme* `bearerAuth` (HTTP, `bearer`, formato JWT). Con eso, Swagger UI muestra el botón 🔒 «Authorize».
  - `GET /auth/me` lleva `@SecurityRequirement(bearerAuth)`. El parámetro de cabecera queda oculto en el documento (`hidden`).
  - `POST /auth/login` no exige token.
  - El esquema lo usarán los endpoints protegidos de C3.3 y C3.4.
- **Clases / archivos:** `stackflow-adapter-jakarta/.../auth/AuthResource.java`; test: `OpenApiTest.theMeEndpointUsesTheBearerScheme`.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS (host 66 tests).
  - ITs: 10 de 10.
  - En el servidor del usuario (dev mode), `/q/openapi` ya muestra `bearerAuth` y `/auth/me` con `security`.
- **Commit:** `[C3.2] fix …`, con push de `v2`

### [C3.3] `AuthFilter` (Bearer → `SecurityContext`); rutas públicas: health y login · 08.12.2026
- **Agente:** Claude
- **Decisiones del usuario (08.12.2026):**
  - **X-API-Key en C3.5.** En C3.3 solo se aceptan tokens Bearer. La rama `X-API-Key` llega con la tabla y el servicio de API keys.
  - **Cuenta propia para las ITs.** Es el usuario `it-runner` (ADMIN), creado por el usuario con `POST /users`. Sus credenciales van en `config/stackflow.local.properties`, con las claves `stackflow.it.username` y `stackflow.it.password`.
- **Qué se hizo:**
  - **`AuthFilter`** (`@PreMatching`, `Priorities.AUTHENTICATION`, después de los filtros de correlación, log y CORS):
    - con un token válido pone usuario y roles en un **`TokenSecurityContext`**, que `@RolesAllowed` usará en C3.4;
    - sin token válido responde **401 `UNAUTHORIZED`** como `ErrorDTO`, con `WWW-Authenticate: Bearer` y el `correlationId`;
    - usuario y roles salen del token firmado, sin consultar la base de datos.
  - **`AuthRules`** (Java puro, R8): solo `GET /health/live`, `GET /health/ready` y `POST /auth/login` son públicos.
    - Una ruta inexistente sin token también da 401; con token, 404.
    - `/q/…` (OpenAPI y Swagger UI) no forma parte de la API.
  - **`/auth/me`** toma el usuario del `SecurityContext`. `AuthService.currentUser(username)` devuelve 401 si el usuario ya no existe.
  - **OpenAPI**: `/info` y `/users` llevan `@SecurityRequirement(bearerAuth)` y la respuesta 401 con ejemplo; Swagger UI muestra el candado. Health y login no lo llevan.
  - **Tests con login**:
    - `@QuarkusTest`: `TestAuth.given()` añade un token ADMIN firmado con el secreto de test.
    - ITs: `AbstractStackflowIT` inicia sesión una vez con la cuenta de las ITs; `getAnonymous` y `sendJsonAnonymous` sirven para las llamadas sin login. Sin cuenta, el fallo nombra las claves y el archivo.
  - **Mensajes siempre en inglés** (lo vio el usuario): un navegador alemán recibía los mensajes de validación en alemán («Größe muss zwischen …»). Se añadió `quarkus.locales=en`, con un test que envía `Accept-Language: de`.
  - README y plantilla `config/stackflow.local.properties.example`: la cuenta de las ITs.
- **Clases / archivos:**
  - `stackflow-adapter-jakarta/.../auth/AuthFilter.java`, `AuthRules.java` y `TokenSecurityContext.java`;
  - `AuthResource.java`, `InfoResource.java` y `UserResource.java` (OpenAPI);
  - `stackflow-security/.../AuthService.java` y `AuthServiceBean.java`;
  - `application.properties` (`quarkus.locales`), README y la plantilla;
  - tests: `AuthRulesTest`, `TokenSecurityContextTest`, `AuthFilterTest`, `TestAuth`, `OpenApiTest` (+1), `UserResourceTest` (+1), `AuthServiceBeanTest`, `RequestLoggingTest` (token real) y `AuthIT` (+1); `AbstractStackflowIT` con login.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS, 0 líneas `SEVERE`.
  - Totales: dominio 39 tests, `runtime` 12, `storage` 8, `security` 28, contrato 328, `adapter-jakarta` 87, host 73 y ArchUnit 9.
  - ITs (`-Pit`, contra el servidor del usuario en NetBeans, con la cuenta `it-runner`): 11 de 11 en verde.
- **Nota:** la recarga en caliente del modo dev falla si otro build reemplaza los JAR de los módulos mientras corre («AuthFilter class reading failed»). Se arregla reiniciando el servidor.
- **Commit:** `[C3.3]`, con push de `v2`
- **Siguiente:** C3.4 `@RolesAllowed` activo y aplicado a los resources existentes (403)

### [C3.4] `@RolesAllowed` activo y aplicado a los resources existentes · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`quarkus-security`** en el host. Sin esta extensión, Quarkus **ignora `@RolesAllowed` en silencio**. El login sigue siendo el `AuthFilter` propio; no se usa ningún mecanismo de autenticación de Quarkus.
  - **Roles por endpoint** (DISENO_REST_UNIFICADO §5.1 y Anexo A.3):
    - `/users` completo: `ADMIN`;
    - `/info` y `/auth/me`: `VIEWER`;
    - `/health/*` y `/auth/login`: `@PermitAll`.
  - **`RoleHierarchy`** (Java puro, R8), según el Anexo A.5: ANALYST y AUDITOR incluyen VIEWER; ADMIN incluye todos. Así `@RolesAllowed` nombra solo el rol mínimo, como las tablas del diseño. La usa `TokenSecurityContext.isUserInRole`.
  - **`ForbiddenExceptionMapper`** (host, porque la excepción es de Quarkus): 403 `FORBIDDEN` como `ErrorDTO`, con `correlationId` y el mensaje «Your role does not allow this call».
  - **Orden comprobado** (DISENO_CLASES_REST §4.5): sin token 401; rol insuficiente 403, también con un cuerpo inválido o JSON roto; después la validación (400).
  - **OpenAPI**: `/users` documenta el 403 con ejemplo (`AuthExamples.ERROR_FORBIDDEN`).
- **Nota:** los roles salen del token. Si se cambian los roles de un usuario, el cambio vale desde su siguiente login (el token dura 8 horas por defecto).
- **Clases / archivos:**
  - `stackflow-adapter-jakarta/.../auth/RoleHierarchy.java` y `TokenSecurityContext.java`;
  - `UserResource.java`, `InfoResource.java`, `AuthResource.java` y `HealthResource.java`;
  - `stackflow-host-quarkus/.../ForbiddenExceptionMapper.java` y `pom.xml`;
  - `stackflow-api-contract/.../auth/AuthExamples.java`;
  - tests: `RoleHierarchyTest`, `RolesAllowedTest` (`@QuarkusTest`), `TestAuth.givenAs(roles)`, `TokenSecurityContextTest`, `AuthExamplesTest`, `OpenApiTest` y `AuthIT` (un AUDITOR: 200 en `/info`, 403 en `/users`).
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean install`: BUILD SUCCESS, 0 líneas `SEVERE`, ningún aviso nuevo.
  - Totales: dominio 39 tests, `runtime` 12, `storage` 8, `security` 28, contrato 328, `adapter-jakarta` 93, host 83 y ArchUnit 9.
  - ITs (`-Pit`, contra `quarkus:dev`): 11 de 11 en verde. Log del servidor sin avisos ni errores.
- **Commit:** `[C3.4]`, con push de `v2`
- **Siguiente:** C3.5 API keys (`ApiKeys`, DAO, `ApiKeyServiceBean` con SHA-256, `ApiKeyResource`) + rama `X-API-Key` en el `AuthFilter`

### [C3.4] Mejora: login automático en Swagger UI y payloads por defecto · 10.12.2026
- **Agente:** Claude
- **Petición del usuario (10.12.2026):** un recuadro con usuario y contraseña en Swagger, con `admin` por defecto, sin tener que copiar el token a mano; y payloads por defecto correctos.
- **Qué se hizo:**
  - **`swagger-login.js`** (host, recurso estático), cargado con `quarkus.swagger-ui.scripts` y `on-complete`. Pone arriba un recuadro **Username** (`admin`), **Password**, **Log in** y **Log out**, que:
    - llama a `POST /auth/login` y entrega el token a Swagger UI (esquema `bearerAuth`);
    - muestra quién está conectado, sus roles y hasta cuándo, o el mensaje de error;
    - renueva el token 5 minutos antes de que caduque, mientras la página siga abierta.
  - **Seguridad:** la contraseña solo está en la memoria de la página (nunca en `localStorage`, cookies ni URL). El token sí sobrevive a una recarga (`persist-authorization`).
  - **Payloads por defecto:**
    - `POST /auth/login` empieza con `admin` (`AuthExamples.LOGIN_ADMIN`); antes proponía `grace`, que no existe hasta crearla.
    - `GET /users/{id}` empieza con el id 3 (`admin`).
    - **`PUT` y `DELETE` ya no llevan un id de ejemplo:** el 6 que proponían era un usuario real (`milo`), y un solo «Execute» lo habría cambiado o borrado.
- **Clases / archivos:** `stackflow-host-quarkus/src/main/resources/META-INF/resources/swagger-login.js`, `application.properties`, `AuthResource.java`, `UserResource.java`, `AuthExamples.java`, `UserExamples.java`, README; tests: `OpenApiTest` (+1) y `AuthExamplesTest`.
- **Verificación:**
  - En el navegador, contra `stackflowdb_test`: contraseña incorrecta, login, `/auth/me` sin copiar nada, renovación del token, recarga de la página y logout. Usuario de prueba borrado.
  - `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS (host 84 tests). ITs: 11 de 11.
- **Commit:** `[C3.4] Swagger …`, con push de `v2`

### [C3.5] API keys: `ApiKeys`, `ApiKeyServiceBean`, `/api-keys` y `X-API-Key` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Storage:** entidad `ApiKeys` (tabla `api_keys` de V003), `ApiKeyDao` + `ApiKeyDaoBean`.
  - **Security:**
    - `ApiKeySecrets` (Java puro): secreto `sfk_` + 256 bits aleatorios; hash SHA-256 en hexadecimal. Sin sal: un secreto aleatorio así no se puede adivinar, y el hash se busca con una sola consulta.
    - `ApiKeyServiceBean`: crear, listar, borrar y autenticar (actualiza `last_used_at`). `expiresAt` debe ser una fecha ISO-8601 futura (si no, 400 con el campo).
    - `UserServiceBean.deleteUser` borra antes las API keys del usuario (la clave foránea lo impediría).
  - **REST (`ApiKeyResource`, VIEWER):** `GET /api-keys` (las propias, sin secreto), `POST /api-keys` (201; el secreto se muestra solo esta vez), `DELETE /api-keys/{id}` (las propias; ADMIN, todas). Una clave ajena responde 404, sin revelar que existe.
  - **`AuthFilter`:** acepta `X-API-Key`. La máquina actúa como el dueño de la clave, con los roles que tiene **ahora**. Si llega también `Authorization`, cuenta el login.
  - **`ApiKeyLookupFilter` (host):** Quarkus ejecuta los filtros `@PreMatching` en el hilo de red, donde no se puede usar la base de datos (500 en la primera versión, detectado por los tests). El host busca la clave en un hilo de trabajo y pasa el resultado al `AuthFilter`; el adaptador sigue siendo Jakarta puro.
  - **OpenAPI:** esquema `apiKeyAuth`, ejemplos reales (`ApiKeyExamples`) y `DELETE` sin id de ejemplo. `auto-add-security-requirement=false`, porque Quarkus añadía un requisito duplicado.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge clean install`: BUILD SUCCESS (security 36, contract 329, adapter 94, host 92, ArchUnit 9).
  - ITs: 12 de 12, con `ApiKeysIT` nueva (crear, usar como máquina, listar, borrar, 401). Log del servidor sin avisos.
- **Commit:** `[C3.5] API keys …`, con push de `v2`
- **Siguiente:** C4.1 Ajustes (`/users/me/settings`)

### [C3.5] Mejora: editor abierto en todos los endpoints de Swagger UI · 10.12.2026
- **Agente:** Claude
- **Petición del usuario:** editar el JSON directamente en cada endpoint, sin un ejemplo de solo lectura.
- **Qué se hizo:** `quarkus.swagger-ui.try-it-out-enabled=true`. Campos, editor del JSON y **Execute** salen abiertos, sin pulsar «Try it out».
- **Verificación:** en el navegador, los 14 endpoints; `OpenApiTest.swaggerUiIsServed` lo comprueba.
- **Commit:** `[C3.5] Swagger UI: editor …`, con push de `v2`

### [C4.1] Ajustes personales: `/users/me/settings` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Storage:** entidad `UserSettings` (tabla `user_settings` de v1, sin cambios de esquema), `UserSettingDao` + `UserSettingDaoBean`.
  - **Servicio:** `UserSettingService(Bean)` en `stackflow-security`, junto a los usuarios (`stackflow-application` nace en C4.2). Crea o sustituye cada clave recibida; las demás quedan igual. Un valor que no cabe en la columna (65 535 bytes) da 400. Al borrar un usuario se borran sus ajustes.
  - **REST (`UserSettingResource`, VIEWER):** `GET` y `PUT /users/me/settings`, siempre del usuario conectado. Si una entrada es incorrecta, no se guarda ninguna.
  - Ejemplos reales (`UserSettingExamples`), uno de cada tipo.
- **Límites conocidos:** el diseño no tiene `DELETE`, así que una clave guardada se puede cambiar, pero no quitar. La tabla no tiene índice único (usuario, clave): dos `PUT` simultáneos de una clave nueva podrían crear dos filas.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS (security 40, contract 330, adapter 96, host 95, ArchUnit 9).
  - ITs: 13 de 13, con `UserSettingsIT` nueva. Log del servidor sin avisos.
- **Commit:** `[C4.1] User settings …`, con push de `v2`
- **Siguiente:** C4.2 `stackflow-application` y proyectos

### [C4.2] `stackflow-application` y proyectos: `/projects` · 10.12.2026
- **Agente:** Claude
- **Decisión del usuario (10.12.2026):** los proyectos son **privados**. Los ven el dueño, los miembros y un ADMIN; solo el dueño y un ADMIN los cambian o borran.
- **Qué se hizo:**
  - **Módulo `stackflow-application`** (CDI), añadido también a los tests de arquitectura.
  - **Storage:** entidad `Projects` (tabla de v1, sin cambios de esquema; miembros por `project_users`), `ProjectDao` + `ProjectDaoBean`.
  - **Servicio:** `ProjectService(Bean)`. Un proyecto que el usuario no puede ver responde 404, sin revelar que existe; un miembro que intenta cambiarlo, 403 (`ForbiddenException`, nueva en el dominio). Las reglas pasarán a `ProjectAccessPolicy` en C4.4.
  - **REST (`ProjectResource`, ANALYST):** `GET` (lista), `GET /{id}`, `POST`, `PUT /{id}` (sustituye nombre y descripción) y `DELETE /{id}`. Ejemplos reales (`ProjectExamples`); ningún id de ejemplo.
  - **Borrados protegidos:** un proyecto con señales responde 409. Un usuario con proyectos propios también responde 409; al borrar a un miembro se le quita antes de los proyectos.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS (domain 40, security 41, application 8, contract 331, adapter 97, host 101, ArchUnit 9).
  - ITs: 14 de 14, con `ProjectsIT` nueva. Log del servidor sin avisos.
- **Commit:** `[C4.2] Projects …`, con push de `v2`
- **Siguiente:** C4.3 miembros (`/projects/{id}/members`)

### [C4.3] Miembros de un proyecto: `/projects/{id}/members` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - `GET`, `POST` y `DELETE /{userId}` en `ProjectResource`; `members`, `addMember` y `removeMember` en `ProjectService(Bean)`. Solo para el dueño y un ADMIN, como dice el Anexo A.3: un miembro recibe 403 (también al listar) y un extraño, 404.
  - Un usuario que no existe da 400 (campo `userId`); el dueño o alguien que ya es miembro, 409; quitar a quien no es miembro, 404.
  - Ejemplos reales en `ProjectExamples`; el de `POST` es el usuario 4 (`buddy`).
- **Límite conocido:** `POST` pide el `userId`, pero `GET /users` es solo para ADMIN. Un ANALYST no puede buscar el id de otra persona.
- **Verificación:**
  - `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS (application 11, contract 332, adapter 98, host 103, ArchUnit 9).
  - ITs: 15 de 15. Log del servidor sin avisos.
- **Commit:** `[C4.3] Project members …`, con push de `v2`
- **Siguiente:** C4.4 `ProjectAccessPolicy` (Java puro)

### [C4.4] `ProjectAccessPolicy` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** las reglas de acceso a un proyecto salen de `ProjectServiceBean` a `ProjectAccessPolicy`, Java puro (solo ids, sin entidades ni base de datos): `maySee` (dueño, miembros, ADMIN) y `mayManage` (dueño, ADMIN). El comportamiento no cambia. La lista de miembros solo se carga cuando hace falta.
- **Para F, G y H:** usarán esta clase. Queda por decidir con el usuario si un **miembro** puede crear y cambiar contenido (señales, pipelines, modelos) o solo verlo.
- **Verificación:** `ProjectAccessPolicyTest` (7 casos) y `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS (application 18, host 103, ArchUnit 9). Sin ITs nuevas: no cambia ningún endpoint.
- **Commit:** `[C4.4] ProjectAccessPolicy`, con push de `v2`
- **Milestone C4 terminado.** **Siguiente:** C5.1 `ConfigProvider`

### [C5.1] `ConfigProvider`, `ConfigKeys` y `ConfigServiceBean` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`ConfigProvider`** (en `stackflow-application`): `find(key)` y `get(key)`. Gana el primer sitio que tenga la clave: entorno, sistema, `stackflow.local.properties` y `application.properties`; después, la tabla `config`; al final, el valor por defecto de `ConfigKeys`. Un valor vacío cuenta como ausente.
  - **`ConfigServiceBean`**: guarda la tabla en memoria y la vuelve a leer con `reload()`. `ConfigStartup` (host) la carga al arrancar, para que los filtros, que corren en el hilo de red, nunca esperen a la base de datos.
  - **Storage:** entidad `Config` (tabla de v1, sin cambios) y `ConfigDao(Bean)`, solo lectura; los cambios llegan en C5.2.
  - **Primer uso: CORS**, pendiente desde B4. `stackflow.cors.origins` (lista con comas) decide qué páginas web pueden llamar a la API. Por defecto, solo FlowScope en desarrollo, como antes. Un cambio funciona sin reiniciar.
- **Fuera de `ConfigProvider`, a propósito:** los secretos (`stackflow.jwt.secret`, `stackflow.admin.password`), la duración de los tokens y el acceso a la base de datos se leen una vez al arrancar, solo del archivo local o del entorno, nunca de la tabla.
- **Verificación:** `ConfigServiceBeanTest` (4), `CorsPolicyTest` (+1) y `ConfigProviderTest` (2, aplicación en marcha con la tabla real). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. Sin ITs nuevas: ningún endpoint nuevo.
- **Commit:** `[C5.1] ConfigProvider …`, con push de `v2`
- **Siguiente:** C5.2 `ConfigResource` (`/admin/config`)

### [C5.2] `ConfigResource` (`/admin/config`) · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`GET /admin/config`**, **`PUT /admin/config/{key}`** (crea o reemplaza) y **`DELETE /admin/config/{key}`**, solo `ADMIN`. Un cambio funciona al momento, sin reiniciar. Al borrar una entrada vuelve a valer el valor por defecto.
  - **Errores:** 400 si la clave de la ruta y la del cuerpo no coinciden, si el valor no cabe en la columna o si la clave es un secreto; 404 si no existe.
  - **Secretos:** `ConfigKeys.isSecret` los reconoce por el nombre (`password`, `secret`, `token`, `api-key`, `credentials`…). `PUT` los rechaza, como se decidió en A2.6, y `GET` muestra `***` si la tabla de v1 tuviera alguno.
  - **`ConfigService`**: `list`, `save` y `delete`; después de cada cambio se vuelve a leer la tabla.
- **Límite conocido:** un valor del entorno o de un archivo de propiedades gana al de la tabla; en ese caso `PUT` lo guarda, pero no tiene efecto. Está explicado en Swagger.
- **Clases / archivos:** `ConfigResource`, `ConfigMapper`, `ConfigExamples`; cambios en `ConfigKeys`, `ConfigService(Bean)`, `ConfigDao(Bean)` y `Config`; tests `ConfigResourceTest` (4), `ConfigMapperTest` (2), `ConfigExamplesTest` (1), `ConfigServiceBeanTest` (ampliado) y `ConfigIT` (1).
- **Verificación:** `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs contra un servidor en marcha: 16/16, log sin avisos ni errores.
- **Commit:** `[C5.2] ConfigResource …`, con push de `v2`
- **Siguiente:** C5.3 historial (`EntityChangedEvent` → `history`)

### [C5.3] Historial: `EntityChangedEvent` → `HistoryServiceBean` → `history` · 10.12.2026
- **Agente:** Claude
- **Decisión del usuario (10.12.2026):** al borrar a un usuario, su historial **se conserva con su nombre**.
- **Qué se hizo:**
  - **`V007__history_username.sql`**: `history.username` nueva (rellenada en las filas existentes) y `user_id` pasa a `NULL` al borrar al usuario (`ON DELETE SET NULL`). El nombre de la FK se busca, porque en una base que viene de v1 puede ser otro. Aplicada a `stackflowdb_test` y a `stackflowdb`.
  - **`EntityChangedEvent`** (en `stackflow-domain`, Java puro, para que lo usen todos los módulos): usuario, tipo, id, acción y descripción. La descripción nunca lleva contraseñas ni secretos.
  - **`HistoryServiceBean`** (`@Observes`) lo guarda **en la misma transacción** que el cambio: no hay cambio sin historial, ni historial de un cambio rechazado.
  - **Qué se registra:** usuarios (crear, cambiar, roles, borrar), API keys (crear, borrar), proyectos (crear, cambiar, borrar, miembros), configuración (guardar, borrar) y `LOGIN` (previsto en A2.6).
  - **Qué no:** los ajustes personales (`/users/me/settings`), los logins fallidos (siguen en el log) y el administrador inicial que crea el servidor al arrancar.
  - **`UserService` y `ConfigService`** reciben ahora quién hace el cambio (`by`), como ya hacían los proyectos. `ConfigChanges` (nueva) guarda la entrada de configuración y su historial juntos.
  - **`HistoryDTO.userId`** puede faltar (usuario borrado); `username` viene de la tabla.
- **Verificación:** `HistoryServiceBeanTest` (2), `HistoryTest` (2, aplicación en marcha: el historial sobrevive al borrado del usuario, y un cambio rechazado no deja rastro) y tests de los servicios ampliados. `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 16/16, log sin avisos ni errores.
- **Commit:** `[C5.3] History …`, con push de `v2`
- **Siguiente:** C5.4 `HistoryResource` (`/history`, AUDITOR)

### [C5.4] `HistoryResource` (`/history`) · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **`GET /history?entity=&user=&from=&to=&offset=&limit=`**, para `AUDITOR` y `ADMIN`. Lo más nuevo primero, en un `PageDTO<HistoryDTO>` (50 por página, máximo 500). Solo lectura: el historial lo escribe el servidor.
  - **Filtros:** `user` es el **nombre**, para encontrar también a usuarios borrados; `from` (incluido) y `to` (sin incluir) son horas ISO-8601, como en las API keys. Un filtro vacío no filtra. Una hora, `offset` o `limit` inválidos dan 400 con el nombre del parámetro.
  - **`HistoryService`**, `HistoryFilter` y búsqueda en `HistoryDao(Bean)`; los valores van siempre como parámetros de la consulta.
  - **Swagger:** lista desplegable para `entity`; los demás campos, vacíos y editables.
- **Clases / archivos:** `HistoryResource`, `HistoryMapper`, `HistoryExamples`, `HistoryService`, `HistoryFilter`; tests `HistoryResourceTest` (6), `HistoryMapperTest`, `HistoryExamplesTest` y `HistoryIT` (1).
- **Verificación:** `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17, log sin avisos ni errores. Formulario comprobado en Swagger UI.
- **Commit:** `[C5.4] HistoryResource …`, con push de `v2`
- **Grupo C terminado** (BD, usuarios, seguridad, proyectos, configuración e historial). **Siguiente:** D1.1 `JobId`, `JobType` y `JobStatus.canTransitionTo`

### [D1.1] `JobId`, `JobType` y `JobStatus` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** paquete nuevo `domain.job` (Java puro).
  - **`JobStatus`**: los 6 estados y `canTransitionTo`, con la tabla de CL §4.1; `next()` da los estados posibles e `isFinal()` dice si el job ya terminó.
  - **`JobType`**: los 13 tipos de DA-005, con los mismos nombres y el mismo orden que `contract.job.JobTypes`.
  - **`JobId`**: UUID aleatorio, como `job_queue.id` (C1.3). `parse` solo acepta un UUID completo.
- **Verificación:** `JobStatusTest` recorre las 36 combinaciones de la tabla; `JobIdTest`; `JobNamesTest` (en `stackflow-architecture-tests`, el único módulo que ve los dos lados) comprueba que dominio y contrato tienen los mismos nombres. `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. Sin ITs: ningún endpoint cambia.
- **Commit:** `[D1.1] JobId, JobType, JobStatus`, con push de `v2`
- **Siguiente:** D1.2 `Job`, `JobEvent`, `JobResult`, `JobQuery`, `JobContext`

### [D1.2] `Job`, `JobEvent`, `JobResult`, `JobQuery` y `JobContext` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `domain.job` (Java puro), con los campos de CL §3.4.
  - **`Job`**: inmutable. `transitionTo(estado, ahora)` devuelve el job en su nuevo estado y pone `startedAt` o `finishedAt`; un cambio que la tabla no permite lanza `ConflictException` (409). `toString` no muestra el `payload`, para que no llegue al log.
  - **`JobEvent`**: mensaje de progreso; recibe su número (`sequence`) al guardarse.
  - **`JobResult`**: un valor o un error, nunca los dos.
  - **`JobQuery`**: filtros de `GET /jobs` (tipo, estado, usuario) y página.
  - **`JobContext`** (interfaz): lo que ve el trabajo en marcha: su id, el `correlationId`, `emit` y `isCancellationRequested`.
- **Ajustes al diseño, sin cambiar el comportamiento:** `Job` es inmutable en lugar de modificarse (varios hilos lo leen a la vez) y recibe la hora como parámetro, para poder probarlo. El `payload` es un `Map<String, Object>`, como en `CreateJobDTO`; no hace falta una clase `JobPayload`.
- **Para D2.2:** las columnas `node` (128) y `status` (32) de `job_events` son más cortas que los límites de `JobEventDTO` (200 y 50).
- **Verificación:** `JobTest` (4) y `JobRecordsTest` (3). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. Sin ITs: ningún endpoint cambia.
- **Commit:** `[D1.2] Job …`, con push de `v2`
- **Milestone D1 terminado.** **Siguiente:** D2.1 entidades `JobQueue` y `JobEvents`

### [D2.1] Entidades `JobQueue` y `JobEvents` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-storage`.
  - **`JobQueue`** (tabla `job_queue`, `JobEntity` en CL §3.7): id UUID puesto por la aplicación, columnas del sistema de jobs y las tres opcionales de v1 (`entity_type`, `entity_id`, `priority`). `@Version`: si dos hilos cambian el mismo job a la vez, el segundo recibe un error.
  - **`JobEvents`** (tabla `job_events`): mensajes de progreso; solo se añaden.
  - **`V008__job_event_seq.sql`**: columna `job_queue.event_seq`, prevista en el ROADMAP pero ausente en V002. Será el contador de eventos de cada job (D2.2). Aplicada a `stackflowdb_test` y a `stackflowdb`.
- **Pendiente de decidir con el usuario (antes de D4):** `job_queue.created_by` apunta a `users`. ¿Qué pasa con los jobs de un usuario al borrarlo? Hoy la base de datos rechazaría el borrado.
- **Verificación:** `JobEntitiesTest` (2: guardar y leer, hora en UTC, dos cambios a la vez) y `JobsMigrationTest` ampliado. `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17 con la migración aplicada, log sin avisos ni errores.
- **Commit:** `[D2.1] JobQueue and JobEvents …`, con push de `v2`
- **Siguiente:** D2.2 `JobQueueDao`/`JobQueueDaoBean`

### [D2.1] Cierre: los jobs de un usuario borrado se conservan · 10.12.2026
- **Agente:** Claude
- **Decisión del usuario (10.12.2026):** al borrar a un usuario, sus jobs **se conservan** y quedan sin dueño.
- **Qué se hizo:** `V009__job_owner.sql`: `job_queue.created_by` pasa a `NULL` al borrar al usuario (`ON DELETE SET NULL`). Aplicada a `stackflowdb_test` y a `stackflowdb`.
- **Para D4.1:** un job sin dueño solo lo ve un `ADMIN`.
- **Para D6.2:** `schedules.user_id` también apunta a `users`; habrá que decidir lo mismo para las programaciones.
- **Verificación:** `JobEntitiesTest` (+1: se borra el usuario y el job sigue). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17, log sin avisos ni errores.
- **Siguiente:** D2.2 `JobQueueDao`/`JobQueueDaoBean`

### [D2.2] `JobQueueDao` y `JobQueueDaoBean` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-storage`, los métodos de `JobRepository` (CL §3.7) más `count`, necesario para `PageDTO.total`.
  - Habla con las clases de `domain.job`; las entidades no salen de `storage` (`JobEntityMapper`).
  - **`updateStatus`**: bloquea la fila, así dos cambios a la vez van uno detrás de otro. Devuelve `false`, sin cambiar nada, si la tabla de estados no lo permite.
  - **`appendEvent`**: toma el número con un `UPDATE` atómico de `event_seq`, sin huecos ni repetidos con varios hilos. No toca `version`, así que el progreso no choca con un cambio de estado.
  - **Textos largos** (nodo, estado y mensaje de un evento; mensaje de error): se cortan a su columna, para que un mensaje largo no pare el job.
  - **`result`**: solo para `COMPLETED` y `FAILED`. El valor vuelve como datos JSON (mapas, listas, textos y números).
  - `payload` y resultado se guardan como JSON con Jackson, que ya trae el host (`provided`).
- **Para D3.2:** `saveResult` y el cambio al estado final van en la misma transacción. `engineRunId` solo se guarda al crear el job; guardarlo durante la ejecución llegará con el primer motor que lo use.
- **Verificación:** `JobQueueDaoTest` (7, en `stackflowdb_test`): 4 hilos con 100 eventos mientras otro cambia el estado, y 5 cambios finales a la vez de los que solo gana uno. `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs no ejecutadas: ningún endpoint cambia.
- **Commit:** `[D2.2] JobQueueDao …`, con push de `v2`
- **Milestone D2 terminado.** **Siguiente:** D3.1 módulo `stackflow-jobs`, `JobHandler` y `DefaultJobContext`

### [D3.1] Módulo `stackflow-jobs`: `JobHandler` y `DefaultJobContext` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Módulo `stackflow-jobs`** (depende de `domain` y `storage`), incluido en el host y en los tests de arquitectura.
  - **`JobHandler`** (interfaz, R3 §7): `type()` y `execute(payload, context)`. Un tipo de trabajo nuevo es un handler nuevo. El handler solo trabaja; los estados, el resultado y los errores son del worker (D3.2).
  - **`DefaultJobContext`** (Java puro): pasa los eventos a quien lo crea (`Consumer<JobEvent>`) en lugar de conocer el DAO, y avisa al handler de una cancelación pedida desde otro hilo.
- **Para más adelante:** el carril serie (D3.3) y comprobar el `payload` al crear el job (400, según `CreateJobDTO`; D3.4) ampliarán `JobHandler` cuando hagan falta.
- **Verificación:** `DefaultJobContextTest` (2; uno con un handler en otro hilo que se detiene al cancelarlo). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17 con el módulo dentro del servidor, log sin avisos ni errores.
- **Commit:** `[D3.1] Module stackflow-jobs …`, con push de `v2`
- **Siguiente:** D3.2 `WorkerServiceBean.execute`

### [D3.2] `WorkerServiceBean.execute` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-jobs`:
  - **`WorkerService` / `WorkerServiceBean`:** `execute(JobId)` ejecuta un job `PENDING` en un hilo de Quarkus (`ManagedExecutor`) y vuelve enseguida. Elige el handler por tipo; dos handlers para el mismo tipo son un error al crear el worker.
  - **Hilo propio:** no hereda la transacción ni el usuario de la petición. El `correlationId` del job sí va al log (MDC).
  - **`JobLifecycleBean`:** inicio, eventos y final, cada uno en su transacción corta (`REQUIRES_NEW`). El progreso se ve enseguida. Resultado y estado final se guardan juntos.
  - **Errores:** ningún job se queda en `RUNNING` por un fallo del handler. Una `StackflowException` conserva su código; cualquier otro error da `INTERNAL_ERROR` sin detalles internos, que quedan en el log; un tipo sin handler da `CAPABILITY_NOT_SUPPORTED`.
  - **`requestCancel(JobId)`** (`JobExecutor` en CL §5.2): si el handler vio la cancelación, el job acaba `CANCELLED`; si nunca preguntó, vale su resultado (CL §4.1). Una cancelación que llega justo al arrancar no se pierde.
- **Para D3.4:** llamar a `execute` después del commit de `save`, y guardar `CANCELLING` antes de `requestCancel`.
- **Para D3.6:** si la base de datos falla al guardar el final, el job sigue en `RUNNING` hasta que lo recoja `JobRecoveryBean`.
- **Para D3.7:** `JobCheckHandler` (solo tests) ya usa `TEST_ECHO`; el handler real no puede estar activo a la vez en esos tests.
- **Verificación:** `WorkerServiceBeanTest` (13) y `WorkerTest` (2, con hilos de Quarkus y `stackflowdb_test`: hilo y transacciones propias, cancelación en marcha). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17, log del servidor sin avisos ni errores.
- **Commit:** `[D3.2] WorkerServiceBean …`, con push de `v2`
- **Siguiente:** D3.3 `SerialExecutionBean`

### [D3.3] `SerialExecutionBean` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-jobs`:
  - **`SerialExecutionBean`:** un solo hilo (`stackflow-serial`), por orden de llegada. Al parar el servidor, lo que espera ya no empieza y lo que corre no lo retiene.
  - **`ExecutionLane`** (`PARALLEL`, `SERIAL`) y **`JobHandler.lane()`** (CL §3.5), sin valor por defecto: cada handler tiene que declarar su carril.
  - **`WorkerServiceBean`** elige el carril según el handler. Mientras un job espera su turno, sigue en `PENDING`, y se puede cancelar.
- **Regla:** un trabajo del carril serie no puede esperar a otro del mismo carril; no terminaría nunca.
- **Carriles ya decididos en CL §3.5:** `SERIAL` para algoritmos y ejemplos de MerLabCore y para la indexación RAG. El de las consultas RAG sigue abierto hasta probar la concurrencia de Pegasus.
- **Para D3.6:** los jobs que esperaban al parar el servidor quedan en `PENDING` en la base de datos.
- **Verificación:** `SerialExecutionBeanTest` (2), 2 casos nuevos en `WorkerServiceBeanTest` y 1 en `WorkerTest` (3 jobs en serie, nunca dos a la vez). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17, log sin avisos ni errores.
- **Commit:** `[D3.3] SerialExecutionBean …`, con push de `v2`
- **Siguiente:** D3.4 `OrchestratorServiceBean`

### [D3.4] `OrchestratorServiceBean` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-jobs`, la entrada a todo el trabajo en segundo plano:
  - **`scheduleJob(type, payload, correlationId, user)`:** comprueba los datos, guarda el job y lo pasa al worker. Se guarda en su propia transacción, así que sigue aunque quien llama haga rollback.
  - **`JobHandler.validate(payload)`** (opcional): un `payload` incorrecto se rechaza al crear el job y no deja un job fallido, como pide `CreateJobDTO`. Un tipo sin handler da 409 `CAPABILITY_NOT_SUPPORTED`.
  - **`cancel(id)`:** `PENDING` pasa a `CANCELLED` y no empieza nunca; `RUNNING` pasa a `CANCELLING` y el handler recibe el aviso. Repetirlo no cambia nada. Devuelve `false` si el job ya está `COMPLETED` o `FAILED`.
- **PENDIENTE, decisión del usuario — `triggerEvent(JobEvent)`:** no está hecho. Aparece en R3 §7 y en el ROADMAP solo como nombre. En la v1 era un método vacío (`/* TODO */`) y en la v2 nadie lo llama. Además, `JobEvent` no dice a qué job pertenece. El aviso de fin de job (`JobFinishedEvent`) llega en D6.1.
- **Para más adelante:** `runBatch`, `handleStream` y `manageScenario` de R3 §7 llegan con sus grupos. Quién puede crear o cancelar se comprueba en D4.
- **Verificación:** `OrchestratorServiceBeanTest` (5) y `OrchestratorTest` (4, con hilos reales y `stackflowdb_test`). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17, log sin avisos ni errores.
- **Commit:** `[D3.4] OrchestratorServiceBean …`, con push de `v2`
- **Siguiente:** D3.5 timeouts y reintentos por tipo

### [D3.4] Decisión: `triggerEvent` pasa a I3.3 · 10.12.2026
- **Agente:** Claude
- **Decisión de la usuaria**, que cierra el punto pendiente de D3.4: `triggerEvent` significa que **una alerta, además de avisar, lanza algo**. Ejemplo: una señal en tiempo real cuyo cálculo llega a un valor.
- **Qué puede lanzar:** volver a calcular con otro modelo, revisar una decisión, o dar la señal «comprar» o «vender». Es solo la señal: StackFlow no envía órdenes reales.
- **Dónde:** micropaso nuevo **I3.3** en ROADMAP y TRACKING (279 micropasos en total), después de las reglas y alertas (I3.1, I3.2), que necesita.
- **Abierto para I3.3:** qué acciones puede tener una regla y con qué datos. Lo decide la usuaria antes de programar.
- **Verificación:** solo documentación; el código no cambia.
- **Siguiente:** D3.5 timeouts y reintentos por tipo

### [D3.5] Tiempo máximo y reintentos por tipo de job · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:**
  - **Ajustes por tipo** (`ConfigKeys`, leídos por `JobLimitsBean` al empezar cada job, así que un cambio vale para el siguiente): `stackflow.jobs.timeout.<TIPO>` (duración ISO-8601, por ejemplo `PT10M`) y `stackflow.jobs.retries.<TIPO>` (0 a 10). CL §4.1 lo llamaba `job.timeout.<type>`; lleva el prefijo `stackflow.` como los demás ajustes.
  - **Valores por defecto:** sin límite y sin reintentos, porque el diseño no da ninguno. Un valor mal escrito no para los jobs: sale un aviso en el log y vale el valor por defecto.
  - **Tiempo máximo:** cuenta desde que el job empieza, con sus reintentos incluidos. Al pasarse, queda en `FAILED` con `UPSTREAM_TIMEOUT` y el handler recibe la misma señal que en una cancelación.
  - **Reintentos:** solo para `ENGINE_UNAVAILABLE` y `UPSTREAM_TIMEOUT`; los demás fallos se repetirían igual. Pausas de 1, 2, 4… segundos, como máximo un minuto. Cada uno deja un evento `RETRYING`. Una cancelación o el fin del tiempo los corta.
  - **`ConfigProvider` y `ConfigKeys` pasan de `application` a `domain.config`:** R3 §2 dice que `application` usa `jobs`, así que `jobs` no puede depender de `application`. Son Java puro y no cambia nada más que el paquete.
- **Límite conocido:** Java no puede parar un hilo a la fuerza. Un handler que ignora la señal sigue trabajando, aunque su resultado ya no cuenta; en el carril serie, los siguientes esperan a que acabe.
- **Verificación:** `JobLimitsBeanTest` (12), 6 casos nuevos en `WorkerServiceBeanTest` y 1 en `OrchestratorTest` (job sin fin parado al segundo, con base de datos real). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS, 787 tests. ITs 17/17, log sin avisos ni errores. Los ajustes salen descritos en Swagger (`/admin/config`) y en `stackflow.local.properties.example`.
- **Commit:** `[D3.5] Time limit and retries …`, con push de `v2`
- **Siguiente:** D3.6 `JobRecoveryBean`

### [D3.6] `JobRecoveryBean` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** al arrancar, después de Flyway y antes de la primera petición, el servidor revisa los jobs que dejó el último apagado:
  - **`RUNNING` y `CANCELLING` → `FAILED`** con `SERVER_RESTART` (CL §4.1). No se repiten: nadie sabe hasta dónde llegaron.
  - **`PENDING` → se ponen en marcha**, por orden de creación. El diseño no los menciona, pero no habían empezado, no pueden pasar a `FAILED` (tabla de estados) y sin esto esperarían para siempre.
  - Un problema aquí no impide arrancar; queda en el log. Si no había nada pendiente, el log no dice nada.
  - `JobRecoveryBean` está en `stackflow-jobs`; `JobRecoveryStartup` (host) observa el `StartupEvent`, como `ConfigStartup`, para que `jobs` no dependa de Quarkus.
- **REGLA: un solo servidor por base de datos.** Un segundo servidor contra la misma base marcaría como fallidos los jobs en marcha del primero. Vale también para los servidores temporales de las ITs: no arrancarlos contra `stackflowdb` mientras el de la usuaria ejecuta jobs.
- **Verificación:** `JobRecoveryBeanTest` (4) y `JobRecoveryTest` (1, `stackflowdb_test`). Prueba real con el servidor empaquetado contra `stackflowdb_test`: un job a medias acabó en `SERVER_RESTART` y uno en espera se puso en marcha. `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17, log sin avisos ni errores.
- **Commit:** `[D3.6] JobRecoveryBean …`, con push de `v2`
- **Siguiente:** D3.7 `TestEchoJobHandler`

### [D3.7] `TestEchoJobHandler` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** el primer tipo de job que se ejecuta de verdad, para probar el sistema sin ningún motor:
  - **`TEST_ECHO`** devuelve su texto: `{"echo":"hi"}`, como en el contrato.
  - **`payload`**, todo opcional: `text` (hasta 1000 caracteres; por defecto `hello`) y `seconds` (0 a 60; por defecto 0), lo que tarda. Avisa cada segundo y se puede cancelar. Un dato incorrecto o desconocido se rechaza al crear el job, campo por campo.
  - **Solo con `stackflow.jobs.testEcho=true`**, leído al arrancar. Activado en `%dev` (el Run de NetBeans); en lo demás, apagado, y el servidor responde 409 `CAPABILITY_NOT_SUPPORTED`.
  - **`JobHandler.active()`** (por defecto `true`): un handler apagado no existe para el worker. Por eso `JobCheckHandler` puede ocupar su lugar en los tests.
- **Verificación:** `TestEchoJobHandlerTest` (5). Prueba real con el servidor empaquetado contra `stackflowdb_test`: un job en espera acabó en `COMPLETED` con su resultado y sus eventos. `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 17/17, log sin avisos ni errores.
- **Commit:** `[D3.7] TestEchoJobHandler …`, con push de `v2`
- **Milestone D3 terminado.** **Siguiente:** D4.1 `JobQueueServiceBean`

### [D4.1] `JobQueueServiceBean` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** en `stackflow-jobs`, las consultas de R3 §7 (`get`, `list`, `events`, `result`) más `count`, necesario para `PageDTO.total`. Todas reciben el usuario que pregunta:
  - **Acceso:** cada usuario ve solo sus jobs; un `ADMIN` los ve todos, también los que no tienen dueño. El job de otro da el mismo 404 que uno que no existe, como en los proyectos.
  - **Lista:** a quien no es `ADMIN` se le pone siempre su propio nombre en el filtro. Sin nombre, 401: un filtro vacío devolvería los jobs de todos.
  - **`result`:** 409 `JOB_NOT_FINISHED` si el job no ha terminado; vacío si se canceló.
- **Para D4.2:**
  - cancelar: primero `get` (comprueba el acceso) y después `OrchestratorService.cancel`;
  - `/events`: leer primero el estado y luego los eventos, para que no falte ninguno cuando el estado ya es final;
  - roles mínimos según el Anexo A.5: `ANALYST` para crear y cancelar, `VIEWER` para consultar.
- **Verificación:** `JobQueueServiceBeanTest` (10). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs no ejecutadas: no cambia ningún endpoint, ni la base de datos, ni el arranque.
- **Commit:** `[D4.1] JobQueueServiceBean …`, con push de `v2`
- **Siguiente:** D4.2 `JobMapper` + `JobResource`

### [D4.2] `JobMapper` + `JobResource` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** los seis endpoints de `/jobs` (RU §5.5):
  - **`POST /jobs`** → 202 con el job y `Location`. El job lleva el `X-Correlation-Id` de la petición.
  - **`GET /jobs`** con filtros `type` y `status` (desplegables en Swagger) y página; **`GET /jobs/{jobId}`**.
  - **`GET /jobs/{jobId}/events?after=`**: lee primero el estado y después los eventos. Sin novedades, `nextSequence` repite `after`.
  - **`GET /jobs/{jobId}/result`**: 409 `JOB_NOT_FINISHED` si no ha terminado. Si falló, 200 con `error`; si se canceló, 200 sin `result` ni `error`.
  - **`DELETE /jobs/{jobId}`** → 202; 409 si ya había terminado. El job sigue en la lista.
  - **Roles:** `ANALYST` para crear y cancelar, `VIEWER` para consultar. Un id que no es un UUID da el mismo 404 que un job que no existe.
  - **Ejemplos** en `JobExamples`: `TEST_ECHO` inmediato (por defecto) y de 30 segundos, para seguirlo o cancelarlo.
- **Añadido en `OrchestratorServiceBean`:** un usuario borrado cuyo token aún vale ya no puede crear jobs (401). Sin esto, el job se quedaría sin dueño. Un job sin usuario (`null`, interno) se sigue aceptando.
- **`stackflow-adapter-jakarta` depende ahora de `stackflow-jobs`.**
- **Verificación:** `JobExamplesTest` (12), `JobMapperTest` (4), `OrchestratorServiceBeanTest` (+1), `JobResourceTest` (7, con dueño, otro usuario y ADMIN reales). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 19/19, con `JobsIT` (2) nueva, log sin avisos ni errores. En Swagger UI: los seis endpoints editables, sin `jobId` prerrellenado.
- **Nota:** cada pasada de `JobsIT` deja dos jobs del usuario de las ITs en `stackflowdb`, porque el diseño no prevé borrar jobs.
- **Commit:** `[D4.2] /jobs endpoints …`, con push de `v2`
- **Milestone D4 terminado.** **Siguiente:** D5.1 `JobEventBus` + `JobSocketEndpoint`

### [D5.1] `JobEventBus` + `JobSocketEndpoint` · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** `ws://localhost:8090/stackflow/ws/jobs/{jobId}` envía los eventos de un job mientras ocurren:
  - **Mensajes:** siempre un `JobEventsDTO`, igual que en `GET /jobs/{jobId}/events`. El primero llega al conectar, con todo lo anterior (o desde `?after=`). Tras el estado final, el servidor cierra con 1000.
  - **`JobEventBus`** (Java puro, en `jobs`): solo avisa de que hay algo nuevo; quien escucha lo lee de la base de datos. Así no falta ni se repite ningún evento. `JobLifecycleBean` lanza `JobChanged` y el bus avisa después del commit.
  - **`JobEventStream`** (Java puro): un mensaje cada vez. Un cliente lento no frena al job; recibe más eventos en menos mensajes.
  - **Login en el handshake** (`SocketLoginFilter`, host): `Authorization: Bearer`, `X-API-Key` o, desde un navegador, `new WebSocket(url, ['bearer', token])`. Nunca en la URL, porque las direcciones acaban en los logs. Sin login válido: 401 como en la API, sin abrir la conexión.
  - **Permisos:** los mismos que en `/jobs`, con los roles guardados ahora. Job ajeno o inexistente, `after` incorrecto o usuario borrado: cierre 1008 con el motivo.
- **Por qué el login no va en el `Configurator` de Jakarta:** en Quarkus sus `userProperties` son comunes a todas las conexiones; dos clientes simultáneos podrían recibir el usuario del otro. `JobSocketTest` lo vigila con 100 conexiones a la vez. Usar el mismo filtro para `/ws/alerts` y `/ws/streams`.
- **Límites conocidos:**
  - una conexión abierta sigue hasta el final del job aunque el token caduque mientras tanto;
  - `created_at` se guarda en segundos: dos jobs del mismo segundo no tienen orden fijo en `GET /jobs`. Cambiarlo pediría una migración. `JobResourceTest` (D4.2) dependía de ello y está corregido.
- **Swagger** no puede mostrar WebSockets. Para probarlo: `JobSocketExample` (host, tests), con *Run File* en NetBeans.
- **Verificación:** `JobEventBusTest` (4), `JobEventStreamTest` (4), `SocketLoginTest` (2), `JobSocketTest` (7, conexiones reales). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 20/20, con `JobSocketIT` nueva, log sin avisos ni errores, también con un cliente cortado de golpe. No probado en un navegador real: el subprotocolo se comprueba con el cliente del JDK.
- **Commit:** `[D5.1] JobEventBus and WebSocket …`, con push de `v2`
- **Milestone D5 terminado.** **Siguiente:** D6.1

### [D6.1] Tareas después de un job (`post_process_tasks`) · 10.12.2026
- **Agente:** Claude
- **Qué se hizo:** a un job se le cuelgan tareas: «cuando termine en `onStatus`, lanza este otro job».
  - **`POST /jobs/{jobId}/post-process-tasks`** → 201; **`GET`** en la misma dirección → la lista. Rol `ANALYST` (Anexo A.5). Job ajeno o inexistente: 404. El tipo y el `payload` se comprueban al colgarla (400/409).
  - **Estados:** `WAITING` (el job no ha terminado), `STARTED` (con `startedJobId`), `SKIPPED` (terminó en otro estado, o su tipo está apagado ahora).
  - **Job ya terminado:** se decide en el momento, así que da igual lo rápido que sea.
  - **El job nuevo** es del dueño del primero, también si la tarea la cuelga un `ADMIN`, y lleva su `correlationId`.
  - **`JobLifecycleBean`** lanza `JobFinishedEvent` al llegar a un estado final; `PostProcessServiceBean` lo atiende después del commit, en un hilo propio.
  - **Al arrancar** se deciden las tareas que quedaron en espera porque el servidor se paró justo entonces.
- **Migración `V010`:** `on_status` y `started_job_id` en `post_process_tasks`.
- **Diferencia con el diagrama de R3 §7:** `PostProcessServiceBean` no llama a `OrchestratorServiceBean`. `PostProcessStarterBean` guarda el job nuevo y la decisión en una sola transacción, con la tarea bloqueada: nunca hay una decisión sin su job ni un job repetido. Con `scheduleJob`, que abre su propia transacción, MariaDB rechazaba el cambio de la tarea.
- **MariaDB, error 1020 («Record has changed since last read»):** si una transacción lee una fila y otra la cambia, la primera ya no puede escribir nada que dependa de ella, ni siquiera insertar una fila que la señale. Bloquear o escribir primero, leer después.
- **Límite conocido:** una tarea puede colgarse de un job creado por otra tarea, sin límite de longitud; cada eslabón hay que crearlo a mano, así que no hay bucles.
- **Verificación:** `PostProcessServiceBeanTest` (8), `PostProcessTaskResourceTest` (7; uno cuelga 40 tareas mientras terminan sus jobs: todas arrancan, ninguna dos veces), `JobsMigrationTest` (+1), `JobExamplesTest` (+4). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 21/21, con `PostProcessTasksIT` nueva, log sin avisos ni errores. En Swagger UI: los dos formularios editables, sin `jobId` prerrellenado; *Execute* no se pulsó allí.
- **Commit:** `[D6.1] Follow-up jobs …`, con push de `v2`
- **Siguiente:** D6.2 `Schedules`. Por decidir antes: qué pasa con las programaciones de un usuario borrado.

### [D6.2] Schedules: entidad, DAO y validación de cron · 11.12.2026
- **Agente:** Claude
- **Decisión del usuario (11.12.2026):** al borrar a un usuario, sus programaciones **se borran**. Los jobs que ya lanzaron se conservan sin dueño, como se decidió en D2.1.
- **Qué se hizo:** la base para los trabajos programados; todavía no se lanza nada.
  - **Migración `V011`:** en v1 una programación repetía un job ya existente (`job_id`); ahora crea uno nuevo cada vez, como pide `ScheduleDTO`. Columnas nuevas `job_type` y `payload_json`; `job_id` pasa a ser el último job lanzado (`NULL` al principio); `description` guarda el nombre; `status` es `ACTIVE` o `PAUSED`; `user_id` con `ON DELETE CASCADE`.
  - **`Schedule`** (dominio), **`Schedules`** (entidad) y **`ScheduleDao`**: guardar, buscar, listar (de un usuario o todas), cambiar, borrar, las activas (para el arranque) y `fired`, que anota el último job sin tocar lo demás.
  - **`CronTimes`** (Java puro, `jobs`, con `cron-utils` 9.2.1 del BOM de Quarkus): comprueba los cinco campos Unix y calcula la próxima vez en una zona horaria. Un valor incorrecto da 400 en el campo `cron`, con el motivo; también una fecha que no llega nunca (`0 0 30 2 *`, 30 de febrero).
- **Para D6.3:**
  - `job_id` sirve para saltarse una ejecución si el job anterior no ha terminado;
  - `quarkus-scheduler` debe usar el formato Unix (`quarkus.scheduler.cron-type=unix`) y la misma zona horaria que `CronTimes`.
- **Límite conocido:** la noche en que se adelanta el reloj no existen las horas de 02:00 a 02:59, y una programación de esa hora se salta ese día (comportamiento de `cron-utils`). Al atrasarlo se lanza una sola vez.
- **Verificación:** `CronTimesTest` (24), `ScheduleDaoTest` (5), `JobsMigrationTest` (+1). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 21/21 con la migración aplicada a `stackflowdb`, log sin avisos ni errores.
- **Commit:** `[D6.2] Schedules …`, con push de `v2`
- **Siguiente:** D6.3 `ScheduleServiceBean`

### [D6.3] `ScheduleServiceBean` con `quarkus-scheduler` · 11.12.2026
- **Agente:** Claude
- **Qué se hizo:** las programaciones lanzan sus jobs a su hora. Los endpoints llegan en D6.4.
  - **`ScheduleService`:** crear, ver, listar, cambiar, pausar/reanudar y borrar, con el mismo acceso que los jobs (cada uno las suyas, un `ADMIN` todas; la de otro da 404). El cron y el `payload` se comprueban antes de guardar.
  - **`run(id)`**, al dar la hora: lee la tabla, que es la que manda, y lanza el job con `OrchestratorService` a nombre del dueño de la programación (`correlationId` = `schedule-<id>`). Si el último job no ha terminado, también si aún está en espera, se salta esa vez y lo anota en el log (INFO).
  - **Al arrancar** (`JobRecoveryStartup`) se vuelven a poner todos los relojes desde la tabla. Lo que tocaba con el servidor apagado no se recupera.
  - **Usuario borrado:** la base de datos borra la programación; su reloj se quita solo la próxima vez que da la hora.
  - **Un problema** (por ejemplo, un tipo de job apagado) se salta esa vez con un aviso en el log; la siguiente lo intenta de nuevo.
- **`ScheduleTimers`:** interfaz en `jobs`, implementada en el host por `QuarkusScheduleTimers`. El diagrama de R3 §7 pone el `Scheduler` dentro de `ScheduleServiceBean`, pero solo el host depende de Quarkus.
- **Configuración:** `quarkus.scheduler.cron-type=unix` (cinco campos) y `start-mode=forced` (sin ella, Quarkus no arranca el scheduler si no hay ningún `@Scheduled`).
- **Verificación:** `ScheduleServiceBeanTest` (9), `ScheduleServiceTest` (4, con el scheduler y la base de datos reales). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 21/21, log sin avisos ni errores. A mano, con tests temporales ya borrados: una programación de cada minuto lanzó dos jobs, los dos en el segundo 00; otra, guardada antes de un reinicio, lanzó el suyo después de él.
- **Para D6.4:** una IT que cree por la API una programación de cada minuto y espere a su job.
- **Commit:** `[D6.3] ScheduleServiceBean …`, con push de `v2`
- **Siguiente:** D6.4 `ScheduleResource`

### [D6.4] `ScheduleResource` · 11.12.2026
- **Agente:** Claude
- **Qué se hizo:** los endpoints de `/schedules` (Anexo A.5), rol `ANALYST`, en su propio grupo de Swagger:
  - **`GET /schedules`**, **`POST /schedules`** → 201, **`GET`/`PUT`/`DELETE /schedules/{id}`**, **`POST /schedules/{id}/pause`** y **`/resume`** → 200 con la programación.
  - Cada uno ve las suyas y un `ADMIN` todas; la de otro da 404.
  - **`PUT`** sustituye todo; sin `enabled`, queda activa, como dice el contrato. Acepta lo que devuelve `GET`.
  - **Sus jobs** se reconocen en `GET /jobs` por el `correlationId` `schedule-<id>`.
  - **Horas:** el cron va en la hora local del servidor; `lastFireAt` y `nextFireAt`, en UTC, como las demás fechas de la API.
  - **Ejemplos** en `ScheduleExamples`: cada día a las 08:00 (por defecto) y cada minuto, para verlo funcionar.
- **Verificación:** `ScheduleExamplesTest` (9), `ScheduleResourceTest` (4, con dueño, otro usuario y ADMIN reales). `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS. ITs 22/22, con `SchedulesIT` nueva: crea una programación de cada minuto y espera a su job (hasta un minuto); log sin avisos ni errores. En Swagger UI: los siete endpoints editables, sin `id` prerrellenado; *Execute* no se pulsó allí.
- **Nota:** cada pasada de `SchedulesIT` deja uno o dos jobs del usuario de las ITs en `stackflowdb`.
- **Commit:** `[D6.4] /schedules endpoints …`, con push de `v2`
- **Milestone D6 y grupo D terminados.** **Siguiente:** E1.1 `mvn install` de MerLabCore (lo hace el usuario)

### [E1.1] MerLabCore instalado en `~/.m2` · 11.12.2026
- **Agente:** Claude. El paso era del usuario, pero el jar ya estaba instalado desde el 07.12.2026; solo se ha comprobado. MerLabCore no se ha tocado.
- **Versión:** `com.merlab:merlab-core:0.1.0-SNAPSHOT`, Java 17, 956 clases.
  - Código: commit `01bc0fa` (12.10.2026), rama `main`, sin cambios pendientes.
  - SHA-256 del jar: `8fbd714d771378dcc2ca150f5c0f303abd21200be9dd42e8f58fb87378b2ce46`.
- **Cómo se comprobó:** una copia del commit, compilada en una carpeta temporal y comparada con el jar. Las mismas clases, la misma API y las mismas constantes (textos y números). Los bytes no son idénticos, porque otro compilador (probablemente Eclipse) hizo el jar: solo cambian constructores internos de enumerados y tres métodos puente. El `pom.xml` es el mismo.
- **Para E1.2:** dependencias que el POM de MerLabCore arrastra y el servidor no debe recibir:
  - las previstas: JavaFX (`javafx-controls`, `javafx-web`), XChart (con PDFBox 2 y `commons-logging`), `waffle-jna` (con JNA, `jcl-over-slf4j`, `slf4j-api` 1.7 y Caffeine 2.9) y el driver MariaDB 3.2.0;
  - **además, JUnit 5.12** (`junit-jupiter` y `junit-jupiter-params`): está como dependencia normal, sin `<scope>test</scope>`, y acabaría dentro del servidor.
  - Se quedan `commons-math3`, `jhdf` y `json`.
- **Si cambias MerLabCore:** hay que volver a instalarlo (NetBeans o Eclipse: *Run Maven → install*) para que StackFlowServer vea el cambio.
- **Verificación:** la comparación de arriba. No se ejecutó el build de StackFlowServer: no cambia ningún código.
- **Commit:** `[E1.1] MerLabCore version …`, con push de `v2`
- **Siguiente:** E1.2 `stackflow-adapter-merlabcore`

### [E1.1] Corrección: MerLabCore entra completo · 11.12.2026
- **Decisión del usuario (11.12.2026):** no se excluye ninguna dependencia de MerLabCore, porque muchas clases dejarían de funcionar. Registrada como **DA-007**. Sustituye la lista «Para E1.2» de la entrada anterior, incluido JUnit.
- **Comprobado en el jar:** sin XChart fallarían 36 clases, entre ellas `RPNParser`, `RPNOperationProfiles`, `SignalManager` y `SignalPipelineFacade`. JavaFX lo usa una (`PlotlyTestApp`).
- **Cambiado:** `DECISIONES.md`, `DISENO_REST_UNIFICADO.md` (§3.1 y §8.2), `ROADMAP.md` y `TRACKING.md` (E1.2).
- **Siguiente:** E1.2 `stackflow-adapter-merlabcore`

### [Plan] Grupo E rehecho: MerLabCore entera · 11.12.2026
- **Decisión del usuario (11.12.2026):** el REST existe para MerLabCore; nunca se quita nada de ella ni de Pegasus. Registrada como **DA-008**.
- **Antes:** 4 milestones y 18 pasos. **Ahora:** 32 milestones y 283 micropasos. Los ID E1.1–E4.4 no cambian.
- **Cobertura:** `MERLABCORE_COBERTURA.md`, generada a partir del jar y del código: 436 clases públicas y 297 demos, cada una en un solo paso, más 11 demos que el catálogo no lista.
- **Encontrado en MerLabCore** (no se ha tocado): el registro de demos repite dos nombres. `TSNE` apunta las dos veces a la misma demo. `MAMBA` apunta a dos distintas, y solo se llega a la segunda (`MambaExample`); `MambaSequenceExample` queda oculta. El servidor llegará a ella por el nombre de su clase (E14.4).
- **Corregido:** `plot`, `save`, `LlamaCppLoader` y `slf4j-simple` ya no se bloquean ni se excluyen en ningún documento vigente (`DISENO_REVISION_3`, `DISENO_REST_UNIFICADO`, `POC_QUARKUS`, `ROADMAP`, `TRACKING`, `AGENTS.md`).
- **Verificación:** el script que genera el plan se detiene si una clase pública falta o se repite. Solo cambian documentos; no se ejecutó el build.
- **Siguiente:** E1.2 `stackflow-adapter-merlabcore`, con MerLabCore completa

### [E1.2] MerLabCore completa dentro del servidor · 11.12.2026
- **Agente:** Claude. MerLabCore no se ha tocado.
- **Módulo nuevo** `stackflow-adapter-merlabcore`: depende de `merlab-core` sin `<exclusions>` (DA-007, DA-008). El host lo incluye; las 40 librerías de MerLabCore están en `quarkus-app/lib/main`. El módulo aún no tiene código propio: llega en E1.5.
- **Versiones:** las fija el BOM de Quarkus (driver MariaDB 3.5.11, `slf4j-api` 2.0.18, Caffeine 3.2.4, JUnit 6.1.3). **Excepción: JNA**, que el BOM bajaba a 5.8.0; se fija en el POM padre en 5.12.1, la que pide `waffle-jna`.
- **ArchitectureTest:** solo el adaptador puede usar MerLabCore; la regla cubre ahora también `com.merlab.nn` y `com.merlab.llm`.
- **Plan (a petición del usuario):** un solo endpoint y conexión automática con cada algoritmo (DA-008, punto 4; pasos E4.6–E4.9). `AlgorithmRunDTO` recibirá el campo `data` en E4.8.
- **Pruebas:** `MerLabCoreLibraryTest` (25: una clase de cada librería, RPN, K-Means, gráfico XChart a PNG sin ventana, JNA nativa) y `MerLabCoreStartTest` (10, dentro de Quarkus). Ejemplo para *Run File*: `MerLabCoreExample`.
- **Verificación:** `mvn -P!pegasus,!modelforge install`: BUILD SUCCESS (host 182). Servidor empaquetado: arranca, ITs 22/22, log sin avisos ni errores. Que carguen las 956 clases se prueba en E1.6; las ventanas de JavaFX, la entrada de Windows con waffle y HDF5 con un archivo real no se han ejecutado.
- **Encontrado, para E1.3:**
  - `scale` pide un booleano y `RPNParser` solo lee números, variables y operaciones: el ejemplo de la propia clase, `sig1 2.0 scale`, falla. Lo mismo puede pasar con `plot` (pide un título) y `save` (pide un `DatabaseManager`). El adaptador tendrá que ponerlos en el stack.
  - MerLabCore escribe en la consola (`ADD REQUIRE_EQUAL` al sumar). En el servidor ese texto acabaría en el log: decidir en E1.3 cómo se recoge.
- **Avisos de compilación (no del servidor):** Maven avisa del POM de JavaFX 17.0.2, y de que el jar del módulo está vacío (hasta que tenga código).
- **Commit:** `[E1.2] MerLabCore complete …`, con push de `v2`
- **Siguiente:** E1.3, inventario del motor RPN

### [E1.2] Corrección: Java 21 en NetBeans · 11.12.2026
- **Error que vio el usuario:** *Run File* de `MerLabCoreExample` fallaba con «StackFlowServer v2 needs Java 21». NetBeans usaba Java 17 porque al módulo nuevo le faltaba `nb-configuration.xml` (`netbeans.hint.jdkPlatform=JDK_21`).
- **Corregido** en `stackflow-adapter-merlabcore`, y también en `stackflow-jobs` y `stackflow-application`, que tampoco lo tenían. **Cada módulo nuevo debe llevar ese archivo.**
- **Verificación:** el ejemplo, ejecutado con Maven y Java 21 como lo hace NetBeans: BUILD SUCCESS. En NetBeans lo prueba el usuario.

### [E1.3] Inventario del motor RPN · 11.12.2026
- **Agente:** Claude. MerLabCore no se ha tocado. Las 41 operaciones se han ejecutado de verdad, con sus tipos y escritas como texto. `MerLabCoreExample` también funciona en el NetBeans del usuario.
- **Protocolo (pedido por el usuario):** las pruebas manuales las hace el agente; un ROGER cubre el milestone entero, con un commit por paso.
- **Tipos que admite el stack de MerLabCore:** cualquier objeto. Las operaciones usan `Signal` y `Double`; además `Integer` (`acor`), `Boolean` (`scale`), `double[]` (`wma`), `List<Double>` (`lqr`), `String` (`plot`), `DatabaseManager` (`save`) y `List<Complex>` (resultado de `fft`).

| Grupo | Operaciones | Argumentos | Resultado |
|---|---|---|---|
| Aritmética | `+` `+pwz` `-` `*` `/` · `blend` | 2 señales (`*` admite un número) · 2 señales y peso | señal |
| Transformar | `norm` `deriv` `intg` · `dec` `ip` · `conv` `convR` · `convRS` · `clamp` | señal · y factor · y núcleo · núcleo y paso · mínimo y máximo | señal |
| Espectro | `fft` | señal de 2, 4, 8, 16… muestras | lista de complejos |
| Filtros | `lpf` `hpf` · `bpf` · `movavg` · `gsmooth` | señal y alfa (0–1) · 2 alfas · ventana · sigma | señal |
| Medidas | `mean` `var` `std` `median` `min` `max` `range` `zcr` `skew` `kurt` | señal | número |
| Generar | `gsin` `gnorm` · `gsinall` · `gnormall` | nada (valores fijos) · 5 números · 3 números | señal |

- **35 funcionan tal cual** desde un texto. **6 necesitan ayuda del adaptador** (E2.3), que registra en el motor del servidor una envoltura con el mismo nombre; la operación de MerLabCore se sigue ejecutando:

| Operación | Qué pasa | Cómo se resuelve |
|---|---|---|
| `scale` | pide `true`/`false` y el lector de texto no lo entiende; su ejemplo (`sig1 2.0 scale`) falla | aceptar `true` y `false` en la expresión |
| `acor` | pide un `Integer` y recibe `Double`; su ejemplo olvida el desfase | convertir el número |
| `wma` | pide `double[]` | convertir la señal de pesos |
| `lqr` | declara 1 argumento y lee 2: el motor no puede ejecutarla nunca | envoltura de 2 argumentos que llama a `LQROp` |
| `plot` | abre una ventana; **al cerrarla, XChart termina el proceso entero** (`EXIT_ON_CLOSE`), o sea, el servidor | el mismo gráfico de XChart, devuelto como imagen; la señal sigue en el stack |
| `save` | pide un `DatabaseManager`; si la base falla, solo escribe el error en la consola y sigue | el adaptador pone la base de datos; el diseño se cierra en E5.15 |

- **Otros detalles:** `gsmooth` devuelve la señal igual si es más corta que su ventana, y más corta si no; `gsin` dice en su ejemplo que toma 3 números, pero no toma ninguno; `+` y `+pwz` escriben en la consola (`ADD REQUIRE_EQUAL`). Ese texto no debe llegar al log: lo recoge el adaptador en E2.3.
- **Prueba permanente:** `RpnInventoryTest` (44). Si una MerLabCore nueva cambia algo de esto, avisa.
- **Contrato:** los comentarios de `RpnEvaluateDTO` y `OperationExecuteDTO` decían que las operaciones con efectos se rechazan; corregido según DA-008.
- **Commit:** `[E1.3] Inventory of the RPN engine …`, con push de `v2`
- **Siguiente:** E1.4

### [E1.4] Tipos comunes y puerto MerLabCore · 11.12.2026
- **Agente:** Claude.
- **Dominio (Java puro):** `StackElement` (una referencia o un valor, inmutable) y `ElementType`; `OperationDescriptor` y `OperationSource`. Los nombres son los mismos que ya usa el contrato REST.
- **Puerto** `MerLabCorePort`: la única puerta a MerLabCore. Empieza con `listRpnOperations()` y `health()`; ejecutar operaciones llega en E2.3 y el catálogo de algoritmos en E4.1, para no dejar métodos sin hacer.
- **Pruebas:** `StackElementTest`, `OperationDescriptorTest`.
- **Commit:** `[E1.4] …`, con push de `v2`
- **Siguiente:** E1.5

### [E1.5] Adaptador de MerLabCore · 11.12.2026
- **Agente:** Claude.
- `MerLabCoreAdapter` (Java puro) implementa `MerLabCorePort`: las 41 operaciones con su descripción, y `health()`, que hace un cálculo real (la media de 1, 2, 3). `MerLabCoreProducer` lo ofrece como bean CDI, uno para todo el servidor.
- **Corrige solo la descripción** de 4 operaciones cuyo ejemplo está incompleto en MerLabCore (`scale`, `acor`, `lqr`, `gsin`) y la aridad de `lqr` (2). Ejecutarlas llega en E2.3.
- **`/health/ready` e `/info`** muestran `merlabcore`. Si MerLabCore fallara, el servidor queda `DEGRADED`, no `DOWN`.
- **Al arrancar**, `MerLabCoreStartup` lo comprueba y escribe una línea: «MerLabCore works: 41 RPN operations».
- **Pruebas:** `MerLabCoreAdapterTest`, `MonitorServiceBeanTest`, `HealthInfoTest`, `HealthIT`.
- **Commit:** `[E1.5] …`, con push de `v2`
- **Siguiente:** E1.6

### [E1.6] Todas las clases de MerLabCore cargan en el servidor · 11.12.2026
- **Agente:** Claude.
- **Resultado:** las 955 clases cargan dentro del servidor con sus librerías, y 954 además se inicializan. La otra, `TestDLL`, carga su DLL nativa al usarse; la DLL llega en E16.8. Antes se hablaba de 956: se contaba también `module-info`, que no es una clase.
- **Prueba permanente:** `MerLabCoreClassesTest` (en Quarkus). Si una librería falta o cambia de versión, dice qué clases dejan de funcionar.
- **Límite:** que una clase cargue no prueba que calcule bien; eso se comprueba en E5–E31.
- **Commit:** `[E1.6] …`, con push de `v2`
- **Siguiente:** E1.7

### [E1.7] Nada de MerLabCore se olvida · 11.12.2026 · cierra el milestone E1
- **Agente:** Claude.
- `MerLabCoreCoverageTest` compara `MERLABCORE_COBERTURA.md` con la librería: cada clase pública (sin ejemplos ni internas) tiene un paso, y solo uno; cada demo ejecutable del catálogo tiene el suyo. Si una MerLabCore nueva trae una clase o una demo, el build falla hasta que esté en el plan.
- **Comprobado que avisa:** al quitar una fila del documento, la prueba falla; después se restauró.
- **Cierre de E1:** build completo en verde (1013 pruebas); servidor empaquetado con `/health/ready` = `database` y `merlabcore` en `UP`; pruebas de integración 22/22; log sin avisos ni errores.
- **Commit:** `[E1.7] …`, con push de `v2`
- **Siguiente:** E2.1

### [Plan] Gráficos de los algoritmos reales (DA-009) · 11.12.2026
- **Agente:** Claude, a petición del usuario, antes de empezar E2. Solo documentación.
- **Hueco encontrado por el usuario:** el plan devolvía los gráficos de las demos (E4.5), pero no decía quién hace el de un algoritmo real.
- **Decisión:** números siempre; gráfico Plotly (JSON o página HTML) solo si se pide.
- **Plan:** cuatro pasos nuevos, E4.11–E4.14, al final de E4 para no renumerar. Grupo E: 287 pasos; total: 548.
- **Corrige E1.3:** `plot` devolverá un gráfico Plotly, no una imagen de XChart.
- **Siguiente:** E2.1

### [Plan] El REST da números, el frontend dibuja (DA-010) · 11.12.2026
- **Agente:** Claude, a petición del usuario. Solo documentación; MerLabCore no se ha tocado.
- **Documento nuevo:** `design/ACOMODO_MERLABCORE.md`, con 12 puntos que conviene ordenar en MerLabCore, su arreglo, el orden en 6 fases y una lista de control. Meganota al principio del grupo E en ROADMAP y TRACKING.
- **Fallos reales encontrados:** `SignalGenerator` con `FROM_FILE` da siempre `ClassCastException` (comprobado ejecutándolo); `saveSignal` esconde los errores de la base; la demo `MambaSequenceExample` está tapada por otra con la misma clave.
- **Demos fuera de la lista:** 23 abren una ventana y 4 abren el navegador sin poder capturarlo. Sale de leer el código; se confirma ejecutándolas en E4.
- **Plan:** E4.11 cambia de contenido y E4.12–E4.14 desaparecen. Grupo E: 284 pasos; total: 545.
- **Siguiente:** E2.1

### [E2.1] Traductor entre JSON y MerLabCore · 11.12.2026
- **Agente:** Claude.
- **Módulo nuevo** `stackflow-rpn` con `RpnExpression`: separa una expresión en tokens y admite textos entre comillas, también simples (`'Mi título' a plot`), que en JSON son más cómodas.
- `StackElement` deja cada valor en una sola forma (todo número es `Double`) y rechaza lo que no encaja con el tipo, con un mensaje claro.
- `StackElementCodec` (en el adaptador, porque usa clases de MerLabCore): convierte los elementos en `Signal`, `Double`, `List<Complex>`, `DataSet` o texto, y al revés. Lo que una operación no toca vuelve idéntico, también con su `meta`.
- **Pruebas:** ida y vuelta por tipo (`StackElementCodecTest`), `StackElementTest`, `RpnExpressionTest`.
- **Commit:** `[E2.1] …`, con push de `v2`
- **Siguiente:** E2.2

### [E2.2] La pila de una sesión · 11.12.2026
- **Agente:** Claude.
- `StackSession` (Java puro): `push`, `pop`, `peek`, `snapshot` y `replace`. Añadir varios elementos es todo o nada.
- **Dos límites:** número de elementos y número total de valores, para que una sesión no llene la memoria del servidor. Pasarse da un 409 y la pila queda como estaba.
- **Pruebas:** `StackSessionTest`.
- **Commit:** `[E2.2] …`, con push de `v2`
- **Siguiente:** E2.3

### [E2.3] Ejecutar las 41 operaciones · 11.12.2026
- **Agente:** Claude.
- `MerLabCorePort` tiene dos métodos nuevos: `applyRpn(token, stack)` para una operación y `evaluate(tokens, inputs, variables)` para una expresión entera. El cálculo lo hace siempre `RPNParser`/`RPNEngine` de MerLabCore.
- **`ServerOperations`**: las operaciones que no se podían usar desde un texto reciben sus argumentos preparados (`scale`, `acor`, `wma`, `lqr`). `plot` devuelve título y valores, sin ventana (DA-010).
- **`save` todavía no guarda:** responde 409 `CAPABILITY_NOT_SUPPORTED`. Guardar señales necesita las tablas del grupo F y es el paso E5.15. 40 de las 41 operaciones calculan.
- **Ejemplos corregidos también** en `clamp` y `gnormall`: `min`, `max` y `mean` son a la vez operaciones, así que el ejemplo de MerLabCore no se puede escribir tal cual.
- **Memoria:** `gsinall`, `gnormall` e `ip` no crean más de 1 000 000 de valores.
- **Log limpio:** `QuietConsole` calla lo que MerLabCore imprime (`ADD …`) solo en el hilo que calcula.
- **Pruebas:** `RpnCalculationTest`; el ejemplo de cada operación se ejecuta de verdad.
- **Commit:** `[E2.3] …`, con push de `v2`
- **Siguiente:** E2.4

### [E2.4] Sesiones y expresiones · 11.12.2026
- **Agente:** Claude.
- `RPNStackService` / `RPNStackServiceBean`: calcula una expresión entera (`evaluate`, con `inputs` y **variables con nombre**) o trabaja paso a paso sobre una sesión.
- **Sesiones en memoria:** un reinicio del servidor las borra. Cada una es solo de quien la creó; para los demás, también ADMIN, da 404. Si una operación falla, la pila queda como estaba.
- **Tres ajustes nuevos** (se pueden cambiar en marcha con `PUT /admin/config`): `stackflow.stack.sessionTtl` (30 min sin uso), `stackflow.stack.sessionsPerUser` (10), `stackflow.stack.maxDepth` (256). Un valor malo no para nada: aviso en el log y vale el valor por defecto.
- **Protección del servidor:** como mucho 1 000 000 de valores a la vez por cálculo o por sesión. Las convoluciones y las ventanas móviles no pasan de 10⁹ multiplicaciones por operación; más allá, 400 con el motivo.
- **Referencias** (`signal:12`): 409 `CAPABILITY_NOT_SUPPORTED` hasta F2.3, que carga los datos guardados.
- **Pruebas:** `RPNStackServiceBeanTest`, `StackLimitsBeanTest`, límites en `RpnCalculationTest`.
- **Commit:** `[E2.4] …`, con push de `v2`
- **Siguiente:** E2.5

### [E2.5] Endpoints `/stack` · 11.12.2026
- **Agente:** Claude.
- `StackResource` (rol ANALYST): `POST /stack/evaluate` para una expresión entera y, para ir paso a paso, `/stack/sessions` con crear, consultar, `push`, `pop`, `apply`, `snapshot` y borrar.
- **Contrato ampliado:** `RpnEvaluateDTO` acepta `variables` por nombre (`a b + mean`) y `inputs` pasa a ser opcional; `RpnResultDTO` lleva `plots` cuando la expresión usa `plot`. Los ejemplos con `lp`, que no existe, dicen ahora `lpf`.
- `apply` con `params` da 400: las operaciones de MerLabCore toman todo de la pila y un ajuste no se ignora en silencio.
- **Swagger:** cinco expresiones listas para ejecutar (variables, precios, seno, `plot`, `fft`). Las pruebas las envían al servidor.
- **Ejemplo ejecutable:** `RpnExample` (Run File, sin argumentos).
- **Pruebas:** `StackMapperTest`, `StackExamplesTest`, `StackResourceTest`, `StackIT`.
- **Commit:** `[E2.5] …`, con push de `v2`
- **Siguiente:** E3.1

- **Cierre de E2:** 1096 pruebas y 24 ITs contra el servidor empaquetado, en verde; log sin avisos ni errores; Swagger revisado en el navegador. Dos detalles nuevos de MerLabCore, anotados en `ACOMODO_MERLABCORE.md`.

### [E3.1] Lista de operaciones · 11.12.2026
- **Agente:** Claude.
- **Módulo nuevo** `stackflow-registry`: `OperationRegistryBean` carga al arrancar las 41 operaciones RPN y las 442 clases del catálogo de algoritmos de MerLabCore. Busca por texto (todas las palabras), categoría y origen.
- **Las 737 entradas del catálogo** son esas 442 clases más 295 demos. Las demos no son operaciones: tienen su propia lista en E4.3.
- Las 442 son todas las clases del catálogo, sin quitar ninguna; también hay piezas de apoyo (categorías `core`, `data`, `miniserver`…). La separación fina se hace en E4.3.
- **Adelantado de E4.1:** `MerLabCorePort.listAlgorithms`, porque la lista lo necesita. Ejecutarlos sigue en E4.
- **Pruebas:** `OperationRegistryBeanTest`, `MerLabCoreAdapterTest`.
- **Commit:** `[E3.1] …`, con push de `v2`
- **Siguiente:** E3.2

### [E3.2] `GET /operations` · 11.12.2026
- **Agente:** Claude.
- `OperationResource` (rol VIEWER): `GET /operations` busca por texto (`q`), categoría y origen, por páginas; `GET /operations/{token}` da una.
- Todos los tokens funcionan en la dirección, también los signos (`/` se escribe `%2F`; Swagger lo hace solo). La prueba pide los 483 uno por uno.
- **Pruebas:** `OperationMapperTest`, `OperationExamplesTest`, `OperationResourceTest`. Los ejemplos de Swagger se comparan con la respuesta real.
- **Commit:** `[E3.2] …`, con push de `v2`
- **Siguiente:** E3.3

### [E3.3] Ejecutar una operación suelta · 11.12.2026
- **Agente:** Claude.
- `POST /operations/{token}/execute` (rol ANALYST): recibe en `inputs` los valores que la operación toma y devuelve en `outputs` lo que deja. El número de valores debe coincidir con `arity`.
- **Errores:** 400 si los valores no valen para la operación; 404 si no existe; 409 para un algoritmo (se ejecutan desde E4), para `save` (E5.15) y para datos guardados (F2.3).
- **Pruebas:** `RPNStackServiceBeanTest`, `OperationResourceTest`, `OperationsIT` con `fft`.
- **Commit:** `[E3.3] …`, con push de `v2`
- **Siguiente:** E3.4

### [E3.4] Recuentos en `/info` · 11.12.2026
- **Agente:** Claude.
- `GET /info` trae `counts`: 41 operaciones RPN y 442 algoritmos, los mismos que lista `GET /operations`.
- `plot` ya no figura con `sideEffects`: en el servidor no dibuja (DA-010). Solo `save` lo tiene.
- **Pruebas:** `HealthMapperTest`, `HealthInfoTest`, `OperationsIT`.
- **Commit:** `[E3.4] …`, con push de `v2`
- **Siguiente:** E4.1

- **Cierre de E3:** 1122 pruebas y 26 ITs contra el servidor empaquetado, en verde; log sin avisos ni errores; Swagger revisado en el navegador.

### [E4.1] El catálogo completo y las demos en el adaptador · 11.12.2026
- **Agente:** Claude.
- `MerLabCorePort.catalog()`: las 737 entradas en tres listas, cada una en una sola: **307 algoritmos**, **135 clases de apoyo** (datos, interfaces, dibujo, guardado) y **295 demos**.
- **Regla de separación** (`LibraryClasses`): algoritmo es una clase concreta de una categoría que calcula. La lista definitiva de los que funcionan con datos sale de E4.7.
- `/operations` y `/info` cuentan desde ahora los 307 algoritmos; antes contaban las 442 clases. Las otras 135 se verán en `/ml/components`.
- `MerLabCorePort.runExample(key)` ejecuta una demo con `ExampleRunner`, de una en una, y devuelve su texto y su gráfico. Si falla, dice por qué sin enseñar rutas del servidor.
- **Demos de escritorio:** ejecutadas las 295 una por una y sin pantalla, 27 abren una ventana y 4 el navegador. Son 4 más que leyendo el código: `MLPClass10`, `MLPClass10b`, `MLPClass11` y `MLPClass11Log`. Quedan **264** para el REST (DA-010).
- **Cambio de sitio:** `runAlgorithm` y `AlgorithmJobHandler` se hacen en E4.7 y E4.9, cuando esté acordado el formato de los datos (E4.6). Hoy no habría nada que ejecutar.
- **Ejemplo:** `DemoCheckExample` ejecuta todas las demos del REST y dice cuáles funcionan.
- **Pruebas:** `MerLabCoreAdapterTest`, `CatalogQueryTest`.
- **Commit:** `[E4.1] …`, con push de `v2`
- **Siguiente:** E4.2

### [E4.2] Una demo como job · 11.12.2026
- **Agente:** Claude.
- `MLCoreService` (`stackflow-application`): las listas del catálogo y las demos. `ExampleJobHandler` ejecuta el job `ML_EXAMPLE` con `{"key":"KMeans"}`.
- Las demos van en el carril serie, de una en una. El texto y el gráfico quedan guardados en el resultado del job.
- Si una demo falla, el job termina en `FAILED` con el motivo.
- **Pruebas:** `MLCoreServiceBeanTest`, `ExampleJobTest` con MerLabCore real.
- **Commit:** `[E4.2] …`, con push de `v2`
- **Siguiente:** E4.3

### [E4.3] Endpoints del catálogo y de las demos · 11.12.2026
- **Agente:** Claude.
- `AlgorithmResource` (`/ml`), listas separadas y con búsqueda: `GET /ml/algorithms` (307), `/ml/components` (135), `/ml/examples` (264) y `/ml/catalog` (las 737). `GET /ml/algorithms/{id}` da una clase.
- `POST /ml/examples/{key}/runs` (rol ANALYST) ejecuta una demo. Con `mode=sync` responde con el resultado; con `async`, o si tarda más de 30 segundos, con `202` y un job.
- Una demo que abre ventana responde 409. Está en `/ml/catalog` con `executable=false`, para que no se pierda de vista.
- `OrchestratorService.startJob` permite esperar al final de un job. `/info` cuenta también las demos.
- `POST /ml/algorithms/{id}/runs` se hace en E4.9, con el formato de E4.6.
- **Pruebas:** `AlgorithmResourceTest`, `AlgorithmMapperTest`, `MlExamplesTest`, `OrchestratorServiceBeanTest`.
- **Commit:** `[E4.3] …`, con push de `v2`
- **Siguiente:** E4.4

### [E4.4] Todo lo del miniserver, también por REST · 11.12.2026
- **Agente:** Claude.
- `MerLabCoreParityIT` compara cada comando de tu miniserver con el REST en marcha. Lo esperado sale de las mismas clases que usa el miniserver (`AlgorithmCatalog`, `ExampleRegistry`), que no se arranca ni se toca.

| Miniserver | REST |
|---|---|
| `list`, `list algorithms`, `/examples` | `GET /ml/examples`; las 31 demos con ventana, en `GET /ml/catalog` |
| `list components` | `GET /ml/algorithms` + `GET /ml/components` |
| `list all` | `GET /ml/catalog` |
| `search algorithms <texto>` | `GET /ml/catalog?q=<texto>` |
| `describe algorithm <id>` | `GET /ml/algorithms/{id}` |
| `run <key>`, `run algorithm <id>` | `POST /ml/examples/{key}/runs?mode=sync` |
| `version`, `/health` | `GET /info`, `GET /health/live` |

- **Commit:** `[E4.4] …`, con push de `v2`
- **Siguiente:** E4.5

### [E4.5] Las 264 demos, una por una, por REST · 11.12.2026
- **Agente:** Claude.
- Ejecutadas todas contra el servidor empaquetado: **249 funcionan** (17 con su gráfico) y **15 no**. Cada una de las 15 responde con su motivo.
- La lista definitiva y los motivos están en [ACOMODO_MERLABCORE §8](design/ACOMODO_MERLABCORE.md). Los fallos propios de MerLabCore se añadieron a P12 y a la lista de control.
- `DemosIT`: el gráfico de K-Means llega entero. La prueba de todas las demos tarda unos dos minutos y solo se ejecuta si se pide: `-Dit.test=DemosIT -Dstackflow.it.demos=true`.
- Comprobado: no se abre ninguna ventana y el log del servidor sigue limpio y completo mientras corren las demos.
- **Cierre de la parte de demos:** build completo con 1148 pruebas y 33 ITs en verde, más `DemosIT`.
- **Commit:** `[E4.5] …`, con push de `v2`
- **Siguiente:** E4.6, con el usuario: formato de la petición y del resultado de los algoritmos

### [E4.6] Formato de los algoritmos: propuesta · 11.12.2026
- **Agente:** Claude.
- Propuesta en [DISENO_ALGORITMOS](design/DISENO_ALGORITMOS.md): `params` + lista de `actions`; la respuesta trae `results` y `state`.
- Comprobado con un prototipo desechable, fuera del proyecto: 295 de las 307 clases encajan solas. Las otras 12 piden un archivo (5) o una fórmula (7).
- **Aprobado por el usuario** («ROGER, los 4»): DA-012.
- **Siguiente:** E4.7

### [E4.7] El primer algoritmo de verdad: K-Means · 11.12.2026
- **Agente:** Claude.
- `AlgorithmEngine` (paquete `adapter.merlabcore.algorithm`) lee la clase de MerLabCore, la crea, ejecuta las acciones y lee los números. No hay código propio para ningún algoritmo.
- Los nombres de los parámetros salen del `.class` (librería ASM, versión del BOM de Quarkus).
- Si una clase no tiene `train`, se busca su entrenador.
- **Comprobado:** K-Means da lo mismo que la llamada directa en Java con la misma semilla. **300 de los 307 algoritmos** se pueden usar; los otros 7 esperan la fórmula RPN.
- **Pruebas:** `AlgorithmEngineTest`. Ejemplo para el IDE: `AlgorithmExample`.
- **Commit:** `[E4.7] …`, con push de `v2`
- **Siguiente:** E4.8

### [E4.8] Todos los tipos de datos · 11.12.2026
- **Agente:** Claude.
- Señales, tablas, grafos, textos, conjuntos, mapas, opciones fijas, funciones por su nombre y clases dentro de otras.
- **Archivos:** solo dentro de `stackflow.ml.filesDir` (por defecto, `data/ml-files`). Un intento de salir de la carpeta da un error claro.
- Si dos métodos tienen los mismos nombres, decide el tipo de los datos.
- **Pruebas:** `AlgorithmDataTest`. También comprueba que los datos de los 300 algoritmos se pueden escribir en JSON.
- **Commit:** `[E4.8] …`, con push de `v2`
- **Siguiente:** E4.9

### [E4.9] Ejecutar un algoritmo por REST · 11.12.2026
- **Agente:** Claude.
- `POST /ml/algorithms/{id}/runs`: un solo endpoint para todo el catálogo. Con `mode=sync` devuelve los números; si no, o si tarda más de 30 segundos, devuelve un job.
- `AlgorithmJobHandler` (`ML_ALGORITHM`): pueden ejecutarse varios a la vez. Los datos se revisan antes de crear el job.
- `GET /ml/algorithms/{id}` dice ahora qué pide cada uno (`create` y `actions`).
- **Fallo anterior corregido:** Quarkus no aplicaba las reglas de los datos anidados (por ejemplo, un elemento sin `type`), porque el jar `stackflow-api-contract` no tenía índice Jandex. Ahora responde 400 con el campo.
- **Pruebas:** 1174 en verde.
- **Commit:** `[E4.9] …`, con push de `v2`
- **Siguiente:** E4.10

### [E4.10] Ejemplos listos en Swagger · 11.12.2026
- **Agente:** Claude.
- 12 ejemplos en `POST /ml/algorithms/{id}/runs` (`AlgorithmExamples`), uno por cada forma de usar un algoritmo. Cada familia añadirá los suyos en E5–E31.
- Al elegir un ejemplo, `swagger-algorithms.js` pone también su `id`. Así *Execute* funciona sin copiar nada.
- **Pruebas:** `AlgorithmResourceTest` ejecuta los 12. El cambio de `id` se comprobó en un Swagger real.
- **Commit:** `[E4.10] …`, con push de `v2`
- **Siguiente:** E4.11

### [E4.11] Números para dibujar y curva de error · 11.12.2026
- **Agente:** Claude.
- `"errorEvery": 10` en `train` devuelve el error cada 10 épocas (`errors`). Solo con los 14 entrenadores en los que el resultado **no cambia**; con los demás, un 400 lo explica.
- Qué campo da los números de cada gráfico: tabla en ACOMODO_MERLABCORE §7. Allí quedan también dos mejoras para MerLabCore.
- Las 7 clases que esperan una fórmula RPN quedan anotadas en su paso del ROADMAP (E11, E17, E26, E31).
- El mensaje de `/operations` para un algoritmo dice ahora dónde se ejecuta.
- **Pruebas:** `ErrorCurveTest`, `AlgorithmRunIT` (REST = Java directo, con todos los decimales). 1191 pruebas y 36 ITs en verde; log limpio; jar de MerLabCore sin cambios.
- **Commit:** `[E4.11] …`, con push de `v2`
- **Milestone E4 terminado.** **Siguiente:** E5.1

### [E1.1] MerLabCore 0.2.0-SNAPSHOT · 11.12.2026
- **Agente:** Claude. Es el punto R1-M3-P4 del plan de Codex en MerLabCore.
- StackFlow usa ahora `merlab-core` **0.2.0-SNAPSHOT**: commit `544904d`, sha256 `d413ebb6…`. Para volver a la 0.1.0 hay que deshacer este commit; su jar sigue en `~/.m2`.
- **JUnit** llegaba a `stackflow-adapter-merlabcore` a través de MerLabCore. La 0.2.0 ya no lo arrastra, así que el módulo lo declara.
- **RPN:** se quitan los remiendos de `lqr` y `gsin`. De `lqr` queda solo un ejemplo con números. `scale`, `acor` y `wma` conservan sus límites y sus mensajes.
- **Demos:** 269 en la lista (antes 264). Vuelven las 4 que abrían el navegador y aparece `MAMBA_SEQUENCE`. Funcionan 251; las otras 18 explican por qué no (ACOMODO_MERLABCORE §8). El catálogo tiene 738 entradas.
- **Encontrado para MerLabCore:** la demo `HousePriceReg` falla también con su archivo delante (`invalid layer parameters`). Anotado en ACOMODO_MERLABCORE.
- **Pruebas:** 1191 en verde, y 37 ITs contra el servidor empaquetado, con todas las demos; log limpio.
- **Commit:** `[E1.1] …`, con push de `v2`
- **Siguiente:** E5.1

### [E5.1] Sumar, restar, multiplicar y dividir · 11.12.2026
- **Agente:** Claude.
- **Pieza común de E5:** `OperationRequests` guarda un ejemplo por operación para `POST /operations/{token}/execute`. `OperationExamplesFilter` los pone en Swagger y `swagger-examples.js` (antes `swagger-algorithms.js`) escribe también el token al elegir uno.
- **Prueba común:** `OperationParityTest` ejecuta todos los ejemplos por REST y los compara, con todos los decimales, con el motor de MerLabCore llamado directamente (`DirectOperation`). También envía datos mal formados: siempre 400 con un mensaje que nombra la operación.
- `OperationsExample`: ejemplo `main()` con todas las operaciones.
- Antes de empezar se sondearon las 41 operaciones con señales vacías y números raros (0, negativos, enormes): ninguna se cuelga ni da un 500.
- **Commit:** `[E5.1] …`, con push de `v2`
- **Siguiente:** E5.2

### [E5.2] Señales de distinta longitud · 11.12.2026
- **Agente:** Claude.
- `+pwz` y las políticas de alineación de MerLabCore (`AlignmentPolicy`) llegan por REST: `"params": {"alignment": "PAD_WITH_ZEROS"}` en `+ - * /`. Sin `params`, dos longitudes distintas siguen siendo un error.
- Las clases alternativas se eligen con `"params": {"variant": "AddOpSimpleAlternative"}` (también `AddPadWithZerosManualAlternative` en `+pwz` y `MultiplyOpSignalOnlyAlternative` en `*`). `PadOpAlternative` devuelve la señal sin cambios: es lo mismo que la palabra `pad` sola en una expresión.
- `params` vale en `POST /operations/{token}/execute` y en `POST /stack/sessions/{id}/apply`. Una opción que no existe da un 400 que dice cuáles hay.
- **Pruebas:** `OperationOptionsTest`, `OperationParityTest`.
- **Commit:** `[E5.2] …`, con push de `v2`
- **Siguiente:** E5.3

### [E5.3] Ajustar valores: norm, scale, clamp, blend · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para las cuatro. En `scale`, el último valor es `true` (dividir) o `false` (multiplicar).
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.3] …`, con push de `v2`
- **Siguiente:** E5.4

### [E5.4] Cambiar la resolución: dec, ip · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para las dos.
- Con una señal vacía o un tamaño negativo, `ip`, `conv`, `convR`, `convRS`, `gsmooth` y `gsinall` respondían con un texto interno de Java (`Illegal Capacity: -1`). Ahora el mensaje dice qué pasa.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400). `RpnCalculationTest` comprueba los mensajes.
- **Commit:** `[E5.4] …`, con push de `v2`
- **Siguiente:** E5.5

### [E5.5] Derivada e integral: deriv, intg · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para las dos.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.5] …`, con push de `v2`
- **Siguiente:** E5.6

### [E5.6] Convoluciones: conv, convR, convRS · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para las tres.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.6] …`, con push de `v2`
- **Siguiente:** E5.7

### [E5.7] Filtros: lpf, hpf, bpf · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para los tres. El número **no es una frecuencia**: es un factor entre 0 y 1. Fuera de ese rango, MerLabCore lo dice y el REST responde 400.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.7] …`, con push de `v2`
- **Siguiente:** E5.8

### [E5.8] Espectro y autocorrelación: fft, acor · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para los dos. `fft` devuelve pares `[real, imaginario]` y necesita 1, 2, 4, 8, 16… valores; con otro número, un 400 lo explica.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.8] …`, con push de `v2`
- **Siguiente:** E5.9

### [E5.9] Suavizado: movavg, wma, gsmooth · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para los tres. Los pesos de `wma` van como `VECTOR`.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.9] …`, con push de `v2`
- **Siguiente:** E5.10

### [E5.10] Medidas básicas: mean, median, min, max, range · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para las cinco. Una señal vacía da un 400.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.10] …`, con push de `v2`
- **Siguiente:** E5.11

### [E5.11] Dispersión y forma: var, std, skew, kurt · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para las cuatro.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.11] …`, con push de `v2`
- **Siguiente:** E5.12

### [E5.12] Cruces por cero y LQR: zcr, lqr · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para los dos. `lqr` es la parte de los valores que pasa de un límite (*long-tail ratio*), no el regulador de control con las mismas letras.
- **Pruebas:** `OperationParityTest` (REST = Java directo, con todos los decimales; datos mal formados = 400).
- **Commit:** `[E5.12] …`, con push de `v2`
- **Siguiente:** E5.13

### [E5.13] Generar señales: gsin, gsinall, gnorm, gnormall · 11.12.2026
- **Agente:** Claude.
- Ejemplos en Swagger para las cuatro.
- `gsinall` acepta `true` o `false` como último valor, igual que MerLabCore 0.2.0; `0` y `1` siguen valiendo.
- `gnorm` y `gnormall` son aleatorias y MerLabCore no les da semilla: de ellas se comprueba el tamaño. Los números con semilla llegan con `SignalGenerator` en E6.1.
- **Pruebas:** `OperationParityTest`, `RpnCalculationTest`.
- **Commit:** `[E5.13] …`, con push de `v2`
- **Siguiente:** E5.14

### [E5.14] `plot` por REST · 11.12.2026
- **Agente:** Claude.
- `plot` devuelve la señal con su título en `meta.title`, sin abrir ninguna ventana (DA-010). En `/stack/evaluate`, `plots` trae todas las señales que se pidió dibujar, aunque el cálculo siga. El motor ya lo hacía desde E2.3; aquí se añaden el ejemplo en Swagger y su prueba.
- **Pruebas:** `OperationParityTest`, `RpnCalculationTest`.
- **Commit:** `[E5.14] …`, con push de `v2`
- **Siguiente:** E5.15

### [E5.15] `save` por REST · 11.12.2026
- **Agente:** Claude.
- `save` guarda la señal en la base de StackFlow (tablas `signals` y `signal_data`, migración V012) y la deja en el stack. Vale en `/operations/save/execute`, en `/stack/evaluate` y en una sesión.
- **Qué se guarda:** todos los decimales (8 bytes por número, en filas de 65 536 valores), la información de `meta` y el dueño. El nombre sale de `meta.name` o de `meta.title`; con `'Precios' a plot save` la señal se llama «Precios».
- **Referencia:** la respuesta trae `saved: ["signal:12"]`, y la señal lleva `meta.ref`. Leerla por REST llega con F2.3 y F2.4.
- **Todo o nada:** si la expresión falla después de `save`, no queda nada guardado. Un fallo de la base da un 500; MerLabCore lo escondía (ACOMODO P5).
- **Usuario borrado:** sus señales se conservan, sin dueño, igual que sus jobs.
- `Signals`, `SignalData` y `SignalDao` son la parte de F2.1 que `save` necesita.
- **Pruebas:** `SaveSignalTest`, `SignalBytesTest`, `RpnCalculationTest`.
- **Commit:** `[E5.15] …`, con push de `v2`
- **Siguiente:** E6.1

### [E5] MerLabCore 0.3.0-SNAPSHOT e integración completa · 11.12.2026
- **Agente:** Claude.
- StackFlow usa ahora `merlab-core` **0.3.0-SNAPSHOT**: commit `8ce33f3`, sha256 `0c31b5b5…`. Los jars 0.1.0 y 0.2.0 siguen en `~/.m2`.
- **Demos:** 257 de 269 funcionan (antes 251) y 24 traen gráfico (antes 18).
- Los ejemplos de `lqr`, `clamp`, `acor`, `scale` y `gnormall` vienen ya de MerLabCore; se quitó la ayuda que los sustituía en `ServerOperations`.
- **Pruebas nuevas:** cada una de las 41 operaciones tiene su ejemplo (`OperationParityTest`), y todos se ejecutan contra el servidor empaquetado (`OperationsIT`).
- **Integración:** 38 pruebas contra el servidor empaquetado, con las 269 demos; log limpio.
- **E5 terminado.**
- **Commit:** `[E5] …`, con push de `v2`
- **Siguiente:** E6.1

### [E6.1] Generador de señales · 11.12.2026
- **Agente:** Claude.
- `SignalGenerator` por REST con todas sus formas: senos, cuadrada, triangular, diente de sierra, delta, nivel constante, ruido y desde un archivo. Con `seed`, el ruido da siempre los mismos números.
- **Ejemplos de las familias:** cada milestone tiene ahora su propia clase (`SignalExamples`), y `SwaggerExamplesFilter` los pone en Swagger junto con los de las operaciones. Un algoritmo puede tener varios ejemplos.
- **Prueba común desde E6** (`DirectAlgorithms`): cada ejemplo da lo mismo que Java directo, con todos los decimales, y los ejemplos usan **todos** los métodos de la clase.
- `getSignal` es una acción y no aparece en `state`: en un generador aleatorio daría otros números.
- Una señal nueva tiene como mucho 1 000 000 de valores. Si falta un archivo, el error ya no enseña la carpeta del servidor.
- **Ejemplo para el IDE:** `SignalsExample`.
- **Pruebas:** `AlgorithmResourceTest`, `AlgorithmDataTest`.
- **Commit:** `[E6.1] …`, con push de `v2`
- **Siguiente:** E6.2

### [E6.2] Generador a medida y distribuciones · 11.12.2026
- **Agente:** Claude.
- `CustomSignalGenerator` (seno, normal y uniforme) y las **14 distribuciones** de `DistributionGenerator`, cada una con su ejemplo en Swagger. El texto del ejemplo dice qué significan `p1` y `p2`.
- Con `seed`, cada una da siempre los mismos números que en Java. Sin `seed`, `DistributionGenerator` da otros cada vez.
- La demo `Main` abre una ventana y sigue siendo del IDE (DA-010).
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo).
- **Commit:** `[E6.2] …`, con push de `v2`
- **Siguiente:** E6.3

### [E6.3] SignalProcessor: aritmética, filtros y convoluciones · 11.12.2026
- **Agente:** Claude.
- 26 métodos de `SignalProcessor`, en tres ejemplos de Swagger: aritmética, filtros y convoluciones. También los métodos antiguos (`addSignals2`, `convolve_`…).
- Una lista de acciones aplica varios métodos en una sola petición.
- La demo `PlotPersistPipeline` abre una ventana y sigue siendo del IDE (DA-010).
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo).
- **Commit:** `[E6.3] …`, con push de `v2`
- **Siguiente:** E6.4

### [E6.4] SignalProcessor: el resto · 11.12.2026
- **Agente:** Claude.
- Espectro, remuestreo, derivada e integral, escalado, suavizado y medidas: con esto, **todos** los métodos de `SignalProcessor` tienen ejemplo y prueba.
- Un número complejo se escribe `[real, imaginario]`, igual que en el stack.
- `interpolate` tiene el mismo límite de 1 000 000 de valores.
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo).
- **Commit:** `[E6.4] …`, con push de `v2`
- **Siguiente:** E6.5

### [E6.5] StatisticalProcessor: todas sus medidas · 11.12.2026
- **Agente:** Claude.
- Las medidas, correlaciones y medias móviles de `StatisticalProcessor`, en cuatro ejemplos de Swagger. Todos sus métodos tienen prueba.
- `printOperations` solo escribe texto en una consola; el mismo texto llega como datos con `getOperationDescriptions`.
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo).
- **Commit:** `[E6.5] …`, con push de `v2`
- **Siguiente:** E6.6

### [E6.6] Características y escalado estándar · 11.12.2026
- **Agente:** Claude.
- `FeatureExtractor`: las características de una señal. `StandardScaler`: se ajusta con `fit` y después transforma y deshace la transformación, todo en la misma petición.
- `StandardScaler` no enseña la media y la desviación que ha calculado; queda anotado en ACOMODO_MERLABCORE §7.
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo).
- **Commit:** `[E6.6] …`, con push de `v2`
- **Siguiente:** E6.7

### [E6.7] SignalManager y pipeline · 11.12.2026
- **Agente:** Claude.
- `SignalManager` y `SignalPipelineFacade` se usan con tus datos. Ahora hay **309 algoritmos** y 133 clases de apoyo.
- `runPipeline` en MerLabCore abre una ventana por gráfico. En el servidor se ejecutan las mismas etapas de MerLabCore una a una, y los gráficos vuelven como título y valores (ACOMODO_MERLABCORE P2, DA-010).
- **Guardar:** `saveLastSignal` guarda en la base de StackFlow, a nombre de quien lanza el trabajo. La respuesta trae `saved: ["signal:12"]`. Si una acción falla, no se guarda nada.
- El estado final trae `signalStack`; la última señal de la lista es la de arriba.
- **Seguridad:** la petición no puede dar la dirección de una base de datos. `SignalDatabaseLoader` se rechaza con un mensaje claro.
- Las demos `BasicPipeline` y `MinPipeline` abren ventanas y siguen siendo del IDE. `Examples` funciona, pero no escribe nada: en MerLabCore todo su código está comentado.
- **Pruebas:** `AlgorithmResourceTest`, `AlgorithmDataTest.aStackOfSignals`, `SaveSignalTest.withAnAlgorithm`, `MLCoreServiceBeanTest`.
- **Commit:** `[E6.7] …`, con push de `v2`
- **Siguiente:** E7.1

### [E6] MerLabCore 0.4.0-SNAPSHOT e integración completa · 11.12.2026
- **Agente:** Claude.
- StackFlow usa ahora `merlab-core` **0.4.0-SNAPSHOT**: commit `a759000`, sha256 `470ead59…`. Los jars anteriores siguen en `~/.m2`.
- **Demos:** 259 de 269 funcionan (antes 257). Las otras 10 necesitan una base de datos o una DLL.
- El error de `TestDLL` traía la lista de carpetas del servidor; el adaptador la quita.
- `trainWithErrors` de MerLabCore da la misma curva de error que `errorEvery` de StackFlow (`ErrorCurveTest.theSameAsMerLabCore`).
- **Integración:** 39 pruebas contra el servidor empaquetado, con los 50 ejemplos de algoritmos y las 269 demos; log limpio. En Swagger, elegir un ejemplo cambia el algoritmo y los datos.
- **E6 terminado.**
- **Commit:** `[E6] …`, con push de `v2`
- **Siguiente:** E7.1

### [E7.1] Clases de gráficos XChart · 11.12.2026
- **Agente:** Claude.
- Las dos `SignalPlotter` y los dos `ChartType` cargan en el servidor y no abren ninguna ventana (`ChartClassesTest`).
- Pedir que se ejecuten da **409** con el motivo: «draws in a window; the REST gives the values, and the web page draws them». Antes decía que «solo ayudan a los algoritmos».
- Los valores que dibujarían salen en números: `plot` en el RPN (E5.14) y `runPipeline` (E6.7). `MultiStyleChart` sigue siendo del IDE.
- **Commit:** `[E7.1] …`, con push de `v2`
- **Siguiente:** E7.2

### [E7.2] PlotlyBrowserViewer y sus pruebas · 11.12.2026
- **Agente:** Claude.
- `PlotlyBrowserViewer` entrega la página de las demos, en `chartHtml` (E4.5): 24 demos la usan.
- `PlotlyTestApp` y `PlotlyTestApp2` cargan, pero abren una ventana o el navegador: mismo 409 que E7.1.
- **Pruebas:** `ChartClassesTest`, `AlgorithmResourceTest.whatDrawsIsNotOffered`.
- **Commit:** `[E7.2] …`, con push de `v2`
- **Siguiente:** E7.3

### [E7.3] Conjuntos de datos: construir, guardar y leer · 11.12.2026
- **Agente:** Claude.
- `DataSetBuilder` convierte una tabla en entradas y objetivos. `DataSetIO` guarda y lee CSV, y devuelve la tabla como números. Los dos se usan ahora como cualquier algoritmo.
- Los archivos solo se leen y escriben en `stackflow.ml.filesDir`. Si falta uno, el motivo es claro: «the server does not have the file nothing.csv».
- Los métodos de `DataSetIO` que usan la base de datos van en E7.8.
- **Fallo encontrado y arreglado (era anterior):** borrar un usuario mientras terminaba uno de sus trabajos daba un error 500 (MariaDB 1020). Ahora `UserServiceBean.deleteUser` suelta primero sus trabajos y después lee.
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo, `theFilesOfATable`, `theUserLeavesBeforeTheJobsEnd`), `UserServiceBeanTest`.
- **Commit:** `[E7.3] …`, con push de `v2`
- **Siguiente:** E7.4

### [E7.4] Datos sintéticos de círculos · 11.12.2026
- **Agente:** Claude.
- `SyntheticCirclesDataset` da siempre los mismos puntos. `SyntheticCirclesLoader` da otros cada vez, porque en MerLabCore usa la otra clase del mismo nombre, sin semilla (anotado en ACOMODO_MERLABCORE).
- `load` es una acción: solo se ejecuta si se pide. Como mucho 1 000 000 de puntos.
- Ahora hay **313 algoritmos** y 129 clases de apoyo.
- **Pruebas:** `AlgorithmResourceTest.theCircles` comprueba que la etiqueta de cada punto corresponde a su sitio. El código entró en el commit de E7.3.
- **Commit:** `[E7.4] …`, con push de `v2`
- **Siguiente:** E7.5

### [E7.5] Cargar CSV y JSON · 11.12.2026
- **Agente:** Claude.
- `CSVDataLoader`, `JSONDataLoader`, `SimpleCSVDataLoader` y `DataLoaderFactory` con tus archivos. `DataLoaderConfig` se escribe como un objeto con solo los campos que hacen falta.
- **Una tabla desde un archivo para cualquier algoritmo:** donde se pide un `DataSet` vale también `{"class":"CSVDataLoader", …}`.
- **Archivos de muestra:** `samples/house_prices.csv` y `.json` (las tablas de MerLabCore) aparecen solos en la carpeta la primera vez que se piden. Así los ejemplos de Swagger funcionan sin preparar nada.
- Las rutas de `DataLoaderConfig` tampoco salen de `stackflow.ml.filesDir`, y no acepta la dirección ni la contraseña de una base de datos.
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo), `AlgorithmDataTest.aTableFromALoader`.
- **Commit:** `[E7.5] …`, con push de `v2`
- **Siguiente:** E7.6

### [E7.6] Cargar por HTTP: CSV y JSON · 11.12.2026
- **Agente:** Claude.
- `HTTPCSVDataLoader` y `HTTPJSONDataLoader` leen una tabla de otra dirección.
- **Seguridad (DA-013):** el servidor solo lee de los sitios de `stackflow.ml.httpHosts`. Sin esa lista, quien use el REST podría hacer que el servidor pregunte a cualquier máquina de su red. De fábrica solo se permite el propio servidor, que sirve las muestras en `/stackflow/samples/`. Se puede cambiar en marcha con `PUT /admin/config`.
- Ahora hay **319 algoritmos** y 123 clases de apoyo.
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo, por HTTP de verdad), `AlgorithmDataTest.aTableFromALoader` (9 direcciones rechazadas). El código entró en el commit de E7.5.
- **Commit:** `[E7.6] …`, con push de `v2`
- **Siguiente:** E7.7

### [E7.7] Cargar HDF5 · 11.12.2026
- **Agente:** Claude.
- `HDF5DataLoader` lee dos tablas de un archivo HDF5: entradas y objetivos. Tercera muestra: `samples/house_prices.h5`, con las mismas casas que el CSV.
- En MerLabCore solo acepta tablas de `double` de dos dimensiones (anotado en ACOMODO_MERLABCORE).
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo).
- **Commit:** `[E7.7] …`, con push de `v2`
- **Siguiente:** E7.8

### [E7.8] Señales y datos desde la base de datos · 11.12.2026
- **Agente:** Claude.
- `DatabaseManager`, `DataSetDatabaseLoader`, `SimpleDataSetDatabaseLoader`, `SignalDatabaseLoader`, `SignalPersistenceFacade` y los métodos de base de datos de `DataSetIO`.
- **La conexión la pone el servidor (DA-013):** la petición no admite direcciones ni contraseñas, y `GET /ml/algorithms/{id}` tampoco las pide.
- **Tablas:** de fábrica, en la base de StackFlow y solo las que empiezan por `ml_`. Con `stackflow.ml.db.url`, `.user` y `.password` se usa otra base, con cualquier tabla. Los nombres se comprueban antes, porque MerLabCore los junta con el texto SQL.
- **Señales:** `saveSignal` guarda en StackFlow con su dueño y devuelve `saved`, como en E6.7.
- **`SignalDatabaseLoader`** lee la tabla `signals` de MerLabCore, que en la base de StackFlow es otra distinta. Responde con un motivo claro hasta que haya una base propia. Las señales guardadas en StackFlow se leen desde F2.
- `DatabaseConfig` sigue siendo de apoyo: en el servidor hace su papel la configuración.
- Los errores dicen qué tabla o columna falta, sin el nombre de la base.
- Ahora hay **325 algoritmos** y 117 clases de apoyo.
- **Ejemplo con `main()`:** `TablesExample`.
- **Pruebas:** `AlgorithmResourceTest` (REST = Java directo contra MariaDB, `theTablesOfTheDatabase`), `AlgorithmDataTest.theDatabaseBelongsToTheServer` y `aDatabaseOnlyForTheAlgorithms`. 1317 pruebas en verde.
- **Commit:** `[E7.8] …`, con push de `v2`
- **Siguiente:** E8.1

### [E7] Integración y cierre · 11.12.2026
- **Agente:** Claude.
- **Integración:** 39 pruebas contra el servidor empaquetado, con los 67 ejemplos de algoritmos (REST = Java directo) y las 269 demos. Como antes, 259 demos funcionan y 10 no: 9 necesitan la configuración de una base de datos y una, una DLL.
- El lector de HDF5 escribía un aviso inofensivo en el log; se ha silenciado solo esa librería, y sus errores siguen saliendo.
- En Swagger, elegir un ejemplo cambia el algoritmo y los datos. «Execute» no se probó en el navegador: pide la contraseña del administrador.
- Los ejemplos de base de datos crean las tablas `ml_points` y `ml_xor`, y cada ejecución añade filas.
- **E7 terminado.**
- **Commit:** `[E7] …`, con push de `v2`
- **Siguiente:** E8.1

### [E7] MerLabCore 0.5.0-SNAPSHOT · 11.12.2026
- **Agente:** Claude.
- StackFlow usa `merlab-core` **0.5.0-SNAPSHOT**: commit `d279cda`, sha256 `867a3be5…`. Los jars anteriores siguen en `~/.m2`.
- `StandardScaler` ya enseña su media y su desviación: salen solas en `state` (`means`, `stds`).
- `trainWithErrors` también en `LayerBackpropLogisticTrainer` y `PerceptronTrainer`. Sus números se comparan con Java directo en su paso de E8.
- `RealDataHTTP` termina ahora como fallida, con su motivo: funcionan 258 demos de 269.
- **Pruebas:** 1317 en verde y 39 de integración contra el servidor empaquetado, con todas las demos; log limpio.
- **Commit:** `[E7] …`, con push de `v2`
- **Siguiente:** E8.1

### [E8.1] Funciones de activación por número · 11.12.2026
- **Agente:** Claude.
- Las funciones de un enum se crean por su nombre: `"create":"SIGMOID"`. `describe` las ofrece todas.
- `ELUActivation`, `LeakyReLUActivation` y `PReLUActivation` con su `alpha`.
- Los nombres de sus parámetros salen de una clase que las implementa: la interfaz compilada no los lleva.
- Tres clases más utilizables (`ActivationFunctions`, `VectorActivationFunctions`, `NeuralNetworkManager`): **328 algoritmos**, 114 componentes, 369 operaciones.
- Los pasos E8.1 a E8.7 se desarrollaron y probaron juntos; cada uno tiene su commit.
- **Commit:** `[E8.1] …`, con push de `v2`
- **Siguiente:** E8.2

### [E8.2] Activación por vector, distancias y modos · 11.12.2026
- **Agente:** Claude.
- `VectorActivationFunctions` (`SOFTMAX`) y los 14 métodos de `DistanceMetrics`. `Mode` se da por su nombre (`TRAIN`, `INFERENCE`) en las capas.
- **Commit:** `[E8.2] …`, con push de `v2`
- **Siguiente:** E8.3

### [E8.3] Capas: densa, BatchNorm y Dropout · 11.12.2026
- **Agente:** Claude.
- Hacia delante y hacia atrás, con grupos de filas, y el cambio entre entrenar y usar.
- Una capa admite como máximo 1000 neuronas con `size`: MerLabCore crea una tabla de size x size.
- **Commit:** `[E8.3] …`, con push de `v2`
- **Siguiente:** E8.4

### [E8.4] Interfaces de red y de entrenador; gestor de redes · 11.12.2026
- **Agente:** Claude.
- `NeuralNetworkManager` recibe la pila y la red, calcula y guarda el resultado como señal del usuario (`save`).
- `DefaultNeuralNetworkProcessor` con escala, sesgo y activación. Las interfaces y las `TrainerFactory` no se ejecutan solas: son componentes; cada clase enseña ya sus entrenadores.
- **Commit:** `[E8.4] …`, con push de `v2`
- **Siguiente:** E8.5

### [E8.5] Perceptrón con entrenamiento · 11.12.2026
- **Agente:** Claude.
- Aprende AND, con su curva de error. `trainWithErrors` de 0.5.0 da los mismos números que Java directo (parte de filas mal clasificadas).
- El perceptrón de MerLabCore se entrena solo con la activación `BINARY_STEP`; con otra, la REST devuelve su motivo.
- **Commit:** `[E8.5] …`, con push de `v2`
- **Siguiente:** E8.6

### [E8.6] Modelo lineal y regresión lineal · 11.12.2026
- **Agente:** Claude.
- `RegressionModel` encuentra la recta 2x + 1. `LinearRegressionTrainer` guarda además el modelo en un archivo del servidor (`modelOutputPath`).
- **Commit:** `[E8.6] …`, con push de `v2`
- **Siguiente:** E8.7

### [E8.7] Regresión logística · 11.12.2026
- **Agente:** Claude.
- Aprende AND como probabilidad, con su curva de error. Los tres entrenadores dan los mismos números que Java directo.
- Ejemplo para el IDE: `NeuronsExample` (Run File).
- **Pruebas de E8.1 a E8.7:** 1318 en verde y 39 de integración contra el servidor empaquetado, con todas las demos (258 de 269 funcionan); log limpio. 87 ejemplos en Swagger, comparados con Java directo.
- **Commit:** `[E8.7] …`, con push de `v2`
- **Siguiente:** E8.8

### [E8.8] Regresión logística por capas · 11.12.2026
- **Agente:** Claude.
- Aprende AND con su curva de error. `trainWithErrors` de 0.5.0 y `finalError` dan los mismos números que Java directo.
- Los pasos E8.8 a E8.14 se desarrollaron y probaron juntos; cada uno tiene su commit.
- **Commit:** `[E8.8] …`, con push de `v2`
- **Siguiente:** E8.9

### [E8.9] Red multicapa (MLP) y retropropagación · 11.12.2026
- **Agente:** Claude.
- Una red de dos capas aprende XOR, con su curva de error. `BackpropMLPTrainer`, `LegacyMLPTrainerAdapter` y `TrainingResult` comparados con Java directo.
- **Commit:** `[E8.9] …`, con push de `v2`
- **Siguiente:** E8.10

### [E8.10] Demos de regresión con MLP y del precio de casas · 11.12.2026
- **Agente:** Claude.
- De las 18 demos, 8 se ejecutan por REST y terminan bien, 7 de ellas con su gráfico: `HousePriceReg`, `HousePriceReg12`, `HousePriceReg12b`, `HousePriceReg13`, `MLPReg5` (solo texto), `MLPReg9CDN`, `MLPReg9CDN2`, `MLPReg9Inline`.
- Las otras 10 siguen en MerLabCore y se usan en el IDE: las que abren una ventana no se ofrecen (DA-010, punto 4).
- Sin código nuevo: funcionan con la forma común de E4.
- **Commit:** `[E8.10] …`, con push de `v2`
- **Siguiente:** E8.11

### [E8.11] Demos de clasificación con MLP · 11.12.2026
- **Agente:** Claude.
- De las 7 demos, 2 se ejecutan por REST con su gráfico: `MLPClass11Log2` y `MLPClass11Log3` (unos 20 segundos cada una).
- Las otras 5 siguen en MerLabCore y se usan en el IDE: las que abren una ventana no se ofrecen (DA-010, punto 4).
- Sin código nuevo.
- **Commit:** `[E8.11] …`, con push de `v2`
- **Siguiente:** E8.12

### [E8.12] Informe de un modelo · 11.12.2026
- **Agente:** Claude.
- `ModelReporter` escribe en la consola; la REST devuelve ese mismo texto como resultado.
- `ModelInfo` se da como un objeto: `modelName` y, si se quiere, `layers`, `epochs`, `learningRate`, `accuracy`, `mse`, `r2`, `centroids`, `maxIterations`.
- Una clase más utilizable: **329 algoritmos**, 113 componentes, 370 operaciones.
- **Commit:** `[E8.12] …`, con push de `v2`
- **Siguiente:** E8.13

### [E8.13] Variantes experimentales de capas y activaciones · 11.12.2026
- **Agente:** Claude.
- Las siete `Basic…Alternative`, con los mismos números que las clases de hoy.
- **Commit:** `[E8.13] …`, con push de `v2`
- **Siguiente:** E8.14

### [E8.14] Variantes experimentales de regresión y sus entrenadores · 11.12.2026
- **Agente:** Claude.
- Los cuatro `SimpleLinearRegressionTrainer` encuentran la recta 2x + 1; el 2 pone una sigmoide al final, por eso su resultado está entre 0 y 1.
- `LinearRegressionModel` y `SimpleRegressionModel` solo guardan números: salen en `state`. `LogisticRegressionTrainer` (experimental) está vacía en MerLabCore: se puede crear, pero no calcula nada.
- `BasicNN`, `BasicNN2` y `BasicNN3` (y `BasicNN4` de E8.6) necesitan la configuración de base de datos de MerLabCore: están entre las 9 demos ya conocidas.
- **Pruebas de E8:** 1319 en verde y 39 de integración contra el servidor empaquetado, con todas las demos (258 de 269 funcionan); log limpio. 106 ejemplos en Swagger, comparados con Java directo.
- **Commit:** `[E8.14] …`, con push de `v2`
- **Siguiente:** E9.1

### [E8] Código que faltaba en los commits E8.12 a E8.14 · 11.12.2026
- **Agente:** Claude.
- Por un error al separar los commits, el cambio del adaptador para `ModelReporter` (E8.12) y el de `ParameterNames` (E8.14) no entró en los suyos. Entra en este: los commits E8.12, E8.13 y E8.14 no pasan las pruebas por separado; desde este, sí.
- **Pruebas:** 1319 en verde y 39 de integración contra el servidor empaquetado, con todas las demos; log limpio.
- **Commit:** `[E8] …`, con push de `v2`
- **Siguiente:** E9.1

### [E9.1] Vecinos más próximos (KNN) · 11.12.2026
- **Agente:** Claude.
- Probado con `EUCLIDEAN` y con `MINKOWSKI` y su p; el parámetro `metric` admite las 12 de `DistanceMetrics`, comprobadas en E8.2. `train` cambia los ejemplos que conoce.
- `KNearestTrainer`, `KNearestTrainer2` y la versión antigua `BasicKNearestProcessorAlternative`. La clase experimental `KNearestTrainer` está vacía en MerLabCore: no calcula nada.
- Mejora común: un entrenador que hereda `trainWithErrors` pide ya su modelo de verdad; antes contestaba «must be a number». Si no mide errores por época, la lista sale vacía.
- Los pasos E9.1 a E9.12 se desarrollaron y probaron juntos; cada uno tiene su commit.
- **Commit:** `[E9.1] …`, con push de `v2`
- **Siguiente:** E9.2

### [E9.2] Naive Bayes gaussiano · 11.12.2026
- **Agente:** Claude.
- Aprende tres clases de flores por el tamaño de sus pétalos.
- Los mismos números que Java directo.
- **Commit:** `[E9.2] …`, con push de `v2`
- **Siguiente:** E9.3

### [E9.3] Naive Bayes multinomial · 11.12.2026
- **Agente:** Claude.
- Aprende qué mensajes son publicidad contando tres palabras.
- Los mismos números que Java directo.
- **Commit:** `[E9.3] …`, con push de `v2`
- **Siguiente:** E9.4

### [E9.4] Árbol de decisión · 11.12.2026
- **Agente:** Claude.
- Las mismas tres clases de flores, con sus límites (`maxDepth`, `minSamplesSplit`, `minImpurityDecrease`).
- Los mismos números que Java directo.
- **Commit:** `[E9.4] …`, con push de `v2`
- **Siguiente:** E9.5

### [E9.5] Árbol condicional · 11.12.2026
- **Agente:** Claude.
- Solo hace una pregunta si ayuda lo suficiente (`minImpurityDecrease`).
- Los mismos números que Java directo.
- **Commit:** `[E9.5] …`, con push de `v2`
- **Siguiente:** E9.6

### [E9.6] Random Forest · 11.12.2026
- **Agente:** Claude.
- 15 árboles que votan, con `maxFeatures` y `seed`: con la misma semilla sale siempre lo mismo.
- Los mismos números que Java directo.
- **Commit:** `[E9.6] …`, con push de `v2`
- **Siguiente:** E9.7

### [E9.7] AdaBoost · 11.12.2026
- **Agente:** Claude.
- Solo admite dos clases; con tres, MerLabCore da su motivo.
- Los mismos números que Java directo.
- **Commit:** `[E9.7] …`, con push de `v2`
- **Siguiente:** E9.8

### [E9.8] Gradient Boosting · 11.12.2026
- **Agente:** Claude.
- Da un número, no una clase: cerca de 1 o de 0.
- Los mismos números que Java directo.
- **Commit:** `[E9.8] …`, con push de `v2`
- **Siguiente:** E9.9

### [E9.9] SVM lineal · 11.12.2026
- **Agente:** Claude.
- `predict` da la clase y `decisionFunction` el lado y la distancia.
- Los mismos números que Java directo.
- **Commit:** `[E9.9] …`, con push de `v2`
- **Siguiente:** E9.10

### [E9.10] SVM polinómica y SVM RBF · 11.12.2026
- **Agente:** Claude.
- La polinómica resuelve XOR, que ninguna recta separa.
- Los mismos números que Java directo.
- **Commit:** `[E9.10] …`, con push de `v2`
- **Siguiente:** E9.11

### [E9.11] Learning Vector Quantization · 11.12.2026
- **Agente:** Claude.
- Dos puntos típicos se acercan a su clase; quedan en `state`.
- Los mismos números que Java directo.
- **Commit:** `[E9.11] …`, con push de `v2`
- **Siguiente:** E9.12

### [E9.12] Red bayesiana · 11.12.2026
- **Agente:** Claude.
- Lluvia, riego y hierba mojada: si la hierba está mojada, llovió con un 36 %.
- Ejemplo para el IDE: `ClassifiersExample` (Run File).
- Las 14 demos de E9 funcionan por REST; `KNN` y `KNN2` con gráfico.
- **Pruebas de E9:** 1320 en verde y 39 de integración contra el servidor empaquetado, con todas las demos (258 de 269 funcionan); log limpio. 128 ejemplos en Swagger, comparados con Java directo.
- **Commit:** `[E9.12] …`, con push de `v2`
- **Siguiente:** E10.1

### [E10.1] K-Medians · 11.12.2026
- **Agente:** Claude.
- Da el grupo de cada punto; los centros quedan en `state`.
- El `DataSet` de MerLabCore pide siempre `targets`: aquí se ponen ceros y no se usan.
- Ejemplo para el IDE: `GroupsExample` (Run File).
- Los pasos E10.1 a E10.6 se desarrollaron y probaron juntos; cada uno tiene su commit.
- **Commit:** `[E10.1] …`, con push de `v2`
- **Siguiente:** E10.2

### [E10.2] Agrupamiento jerárquico · 11.12.2026
- **Agente:** Claude.
- `fit` da los puntos de cada grupo; `state.dendrogram` cuenta en qué orden se unieron y a qué distancia. Probado con `EUCLIDEAN` y `MINKOWSKI`.
- Mejora común: la REST enseña también los campos públicos de las clases sin getters (`Cluster`, `Fusion`); antes salían vacías.
- **Commit:** `[E10.2] …`, con push de `v2`
- **Siguiente:** E10.3

### [E10.3] Mapa autoorganizado (SOM) · 11.12.2026
- **Agente:** Claude.
- Lo aprendido son los pesos, que salen en `state.weights`; comparados con Java directo.
- **Commit:** `[E10.3] …`, con push de `v2`
- **Siguiente:** E10.4

### [E10.4] Teoría de resonancia adaptativa (ART) · 11.12.2026
- **Agente:** Claude.
- Abre un grupo nuevo cuando nada conocido se parece bastante (`vigilance`).
- Los mismos números que Java directo.
- **Commit:** `[E10.4] …`, con push de `v2`
- **Siguiente:** E10.5

### [E10.5] PCA y PCA en 2D · 11.12.2026
- **Agente:** Claude.
- `PcaTransformer`: de tres números por persona a dos. `Pca2DTransformer`: de puntos con dos números a uno.
- Los mismos números que Java directo.
- **Commit:** `[E10.5] …`, con push de `v2`
- **Siguiente:** E10.6

### [E10.6] t-SNE · 11.12.2026
- **Agente:** Claude.
- Cinco personas como puntos de un dibujo en 2D. La REST da las coordenadas; dibujarlas es de la página web.
- Los mismos números que Java directo.
- Las 7 demos de E10 funcionan por REST; `KMedians`, `Hierarchical2` y `SOM` con gráfico.
- **Pruebas de E10:** 1321 en verde y 39 de integración contra el servidor empaquetado, con todas las demos (258 de 269 funcionan); log limpio. 137 ejemplos en Swagger.
- **Commit:** `[E10.6] …`, con push de `v2`
- **Siguiente:** E11.1

### [E11.1] Apriori · 11.12.2026
- **Agente:** Claude.
- Conjuntos frecuentes y reglas, en `state`; comparados con Java directo. El ejemplo de Swagger existe desde E4.
- Los pasos E11.1 a E11.7 se desarrollaron y probaron juntos; el código de las fórmulas (E11.4, E11.5) entra ya en este commit.
- **Commit:** `[E11.1] …`, con push de `v2`
- **Siguiente:** E11.2

### [E11.2] Eclat · 11.12.2026
- **Agente:** Claude.
- Los mismos conjuntos frecuentes, sin reglas; en `state`, comparados con Java directo.
- **Commit:** `[E11.2] …`, con push de `v2`
- **Siguiente:** E11.3

### [E11.3] Recomendación por usuarios y por artículos · 11.12.2026
- **Agente:** Claude.
- Recomienda películas a Ana por gustos parecidos y por películas parecidas.
- Los mismos números que Java directo.
- **Commit:** `[E11.3] …`, con push de `v2`
- **Siguiente:** E11.4

### [E11.4] Algoritmo genético · 11.12.2026
- **Agente:** Claude.
- `fitness` es una fórmula en RPN (DA-012): `x` es la lista, `x0`, `x1`… sus números. Encuentra 0.4998 y -0.2501 (exacto: 0.5 y -0.25).
- En una fórmula, `+ - * /` aceptan números sueltos: calcula siempre el motor de MerLabCore, que solo trabaja con listas. Un token desconocido responde 400 antes de calcular; `save` no se admite en una fórmula.
- Los mismos números que Java directo.
- **Commit:** `[E11.4] …`, con push de `v2`
- **Siguiente:** E11.5

### [E11.5] Recocido simulado · 11.12.2026
- **Agente:** Claude.
- `objective` y `neighborFunction` son fórmulas en RPN; la segunda deja una lista o varios números.
- El RPN no tiene números al azar: el paso siguiente sale siempre igual, como en la demo `ANNEALING`.
- Los mismos números que Java directo.
- **Commit:** `[E11.5] …`, con push de `v2`
- **Siguiente:** E11.6

### [E11.6] Q-Learning con tabla · 11.12.2026
- **Agente:** Claude.
- Un pasillo de cuatro sitios con premio al final: aprende a ir a la derecha. `fitFrom` aprende desde un sitio.
- Los mismos números que Java directo.
- **Commit:** `[E11.6] …`, con push de `v2`
- **Siguiente:** E11.7

### [E11.7] Deep Q-Network (DQN) · 11.12.2026
- **Agente:** Claude.
- Recuerda lo vivido (`remember`), entrena paso a paso (`trainStep`) y elige la mejor acción.
- Los mismos números que Java directo.
- Ejemplo para el IDE: `SearchExample` (Run File). Las 8 demos de E11 funcionan por REST.
- **Pruebas de E11:** 1323 en verde y 39 de integración contra el servidor empaquetado, con todas las demos (258 de 269 funcionan); log limpio. 144 ejemplos en Swagger.
- **Commit:** `[E11.7] …`, con push de `v2`
- **Siguiente:** E12.1

### [E12.1] ARIMA(1,1,0) · 11.12.2026
- **Agente:** Claude.
- Predice los 3 precios siguientes de una serie de 8; `intercept` y `autoregressiveCoefficient` salen en `state`.
- Los mismos números que Java directo.
- Las cuatro clases de E12 encajan sin cambiar el motor. Los pasos E12.1 a E12.4 se desarrollaron y probaron juntos.
- **Commit:** `[E12.1] …`, con push de `v2`
- **Siguiente:** E12.2

### [E12.2] Predicción al estilo Prophet · 11.12.2026
- **Agente:** Claude.
- Tendencia más una temporada que se repite cada 4 valores. Con `fourierOrder` 1 se acerca, no es exacta: 15.67, 19.15, 16.67, 14.16 donde la serie seguiría con 16, 19, 17, 14.
- MerLabCore exige `2 * fourierOrder < seasonalPeriod`; si no, responde 422.
- Los mismos números que Java directo.
- **Commit:** `[E12.2] …`, con push de `v2`
- **Siguiente:** E12.3

### [E12.3] Red convolucional temporal (TCN) · 11.12.2026
- **Agente:** Claude.
- Dos capas con pesos conocidos; cada valor solo mira hacia atrás, hasta 4 valores (`receptiveField`). Antes del primer valor cuenta 0, así que los primeros resultados no valen como predicción.
- La clase calcula con los pesos que recibe; MerLabCore no tiene un entrenador para ella.
- Los mismos números que Java directo.
- **Commit:** `[E12.3] …`, con push de `v2`
- **Siguiente:** E12.4

### [E12.4] Convolución 1D · 11.12.2026
- **Agente:** Claude.
- Solo las subidas de un precio al siguiente: núcleo `[-1, 1]` con RELU.
- Los mismos números que Java directo.
- Ejemplo para el IDE: `SeriesExample` (Run File). Las 4 demos de E12 funcionan.
- **Pruebas de E12:** 1324 en verde y 39 de integración contra el servidor empaquetado, con todas las demos; log limpio. 148 ejemplos en Swagger.
- **Commit:** `[E12.4] …`, con push de `v2`
- **Siguiente:** E13.1

### [E13.1] RNN de Elman · 11.12.2026
- **Agente:** Claude.
- Aprende a repetir el valor anterior de una secuencia, con su curva de error. `predictStateful` y `step` siguen donde se quedó; `resetState` borra la memoria.
- Los mismos números que Java directo, también todos los pesos que devuelve el entrenador.
- Las 15 clases de E13 encajan sin cambiar el motor. Los pasos E13.1 a E13.8 se desarrollaron y probaron juntos.
- **Commit:** `[E13.1] …`, con push de `v2`
- **Siguiente:** E13.2

### [E13.2] LSTM · 11.12.2026
- **Agente:** Claude.
- La misma tarea; con 2 neuronas necesita 1500 épocas. El ejemplo de E4 se conserva.
- Los mismos números que Java directo, también todos los pesos que devuelve el entrenador.
- **Commit:** `[E13.2] …`, con push de `v2`
- **Siguiente:** E13.3

### [E13.3] GRU · 11.12.2026
- **Agente:** Claude.
- La misma tarea, con menos puertas que la LSTM.
- Los mismos números que Java directo, también todos los pesos que devuelve el entrenador.
- **Commit:** `[E13.3] …`, con push de `v2`
- **Siguiente:** E13.4

### [E13.4] RNN bidireccional · 11.12.2026
- **Agente:** Claude.
- La tarea contraria: el valor siguiente. Solo lo encuentra la parte que lee hacia atrás (segundo canal de `predictChannels`); `predict` da la media de las dos partes. Necesita la secuencia completa: no sirve para predecir el futuro.
- Los mismos números que Java directo, también todos los pesos que devuelve el entrenador.
- **Commit:** `[E13.4] …`, con push de `v2`
- **Siguiente:** E13.5

### [E13.5] LSTM bidireccional · 11.12.2026
- **Agente:** Claude.
- Como E13.4, con LSTM.
- Los mismos números que Java directo, también todos los pesos que devuelve el entrenador.
- **Commit:** `[E13.5] …`, con push de `v2`
- **Siguiente:** E13.6

### [E13.6] Clockwork RNN · 11.12.2026
- **Agente:** Claude.
- Una parte trabaja en cada paso y otra cada dos. `moduleWidth`, `moduleOffset`, `moduleOfUnit` e `isConnectionAllowed` describen su forma.
- Los mismos números que Java directo, también todos los pesos que devuelve el entrenador.
- **Commit:** `[E13.6] …`, con push de `v2`
- **Siguiente:** E13.7

### [E13.7] Computación de reservorio (ESN) · 11.12.2026
- **Agente:** Claude.
- Memoria fija al azar; solo se aprende la última parte con `fitReadout`. Su respuesta se pasa como `model` a `predict`: una acción no puede usar todavía el resultado de otra de la misma petición.
- Los mismos números que Java directo.
- **Commit:** `[E13.7] …`, con push de `v2`
- **Siguiente:** E13.8

### [E13.8] Extreme Learning Machine y red RBF · 11.12.2026
- **Agente:** Claude.
- Las dos aprenden XOR en un solo cálculo, sin épocas, con `"create":"train"`.
- Los mismos números que Java directo.
- Ejemplo para el IDE: `RecurrentExample` (Run File). Las 9 demos de E13 funcionan.
- `trainWithErrors` de los seis entrenadores de E13 devuelve `epochErrors` vacío en MerLabCore 0.5.0; la curva de error se pide con `errorEvery`.
- **Pruebas de E13:** 1324 en verde y 39 de integración contra el servidor empaquetado, con todas las demos; log limpio. 163 ejemplos en Swagger.
- **Commit:** `[E13.8] …`, con push de `v2`
- **Siguiente:** E14.1

### [E14.1] Modelo de espacio de estados · 11.12.2026
- **Agente:** Claude.
- Encuentra la regla que hay detrás de los números: guardar 0,8 de la memoria y sumar 0,2 del valor nuevo. Lo aprendido (`decay`, `inputGain`) está en `state`.
- Se entrena con la acción `train` o con el propio entrenador. Los mismos números que Java directo.
- Las 13 clases de E14 encajan sin cambiar el motor. Los pasos E14.1 a E14.9 se desarrollaron y probaron juntos.
- Anotado en ACOMODO_MERLABCORE §7: cinco redes copian los pesos antes de comprobarlos.
- **Commit:** `[E14.1] …`, con push de `v2`
- **Siguiente:** E14.2

### [E14.2] S4 · 11.12.2026
- **Agente:** Claude.
- Dos memorias que olvidan a distinta velocidad: la media rápida menos la lenta. `step` sigue donde se quedó; `resetState` borra la memoria. La memoria se lee en `state`. 
- MerLabCore no tiene entrenador para esta red: los pesos se dan con `updateParameters`. Los mismos números que Java directo.
- **Commit:** `[E14.2] …`, con push de `v2`
- **Siguiente:** E14.3

### [E14.3] S5 · 11.12.2026
- **Agente:** Claude.
- Las memorias están conectadas entre sí; con los pesos del ejemplo repite el valor anterior. `predict` admite un número por paso; `step`, varios.
- MerLabCore no tiene entrenador para esta red: los pesos se dan con `updateParameters`. Los mismos números que Java directo.
- **Commit:** `[E14.3] …`, con push de `v2`
- **Siguiente:** E14.4

### [E14.4] Mamba para secuencias · 11.12.2026
- **Agente:** Claude.
- Aprende a repetir el valor anterior, la tarea de E13, con 31 números y 300 épocas. Se crea al azar con `"create":"random"`.
- `withParameters` no da respuesta: el modelo nuevo ocupa el lugar del anterior y se ve en `state`.
- El entrenador prueba cada número por separado, así que tarda más cuanto más grande es el modelo. Los mismos números que Java directo.
- La demo `MambaSequenceExample` ya se puede elegir: en la 0.5.0 tiene su propia clave, `MAMBA_SEQUENCE`.
- **Commit:** `[E14.4] …`, con push de `v2`
- **Siguiente:** E14.5

### [E14.5] Mamba y Mamba 2 · 11.12.2026
- **Agente:** Claude.
- La entrada decide qué se guarda: con los pesos del ejemplo, los valores negativos se ignoran y la memoria se queda. Mamba 2 reparte el trabajo en varias cabezas.
- MerLabCore no tiene entrenador para esta red: los pesos se dan con `updateParameters`. Los mismos números que Java directo.
- **Commit:** `[E14.5] …`, con push de `v2`
- **Siguiente:** E14.6

### [E14.6] Espacio de estados con puertas (GSS) · 11.12.2026
- **Agente:** Claude.
- Una puerta se abre con valores positivos y se cierra con negativos. `step` sigue donde se quedó; `resetState` borra la memoria. La memoria se lee en `state`. 
- MerLabCore no tiene entrenador para esta red: los pesos se dan con `updateParameters`. Los mismos números que Java directo.
- **Commit:** `[E14.6] …`, con push de `v2`
- **Siguiente:** E14.7

### [E14.7] Hyena · 11.12.2026
- **Agente:** Claude.
- Un filtro sobre los últimos valores, que se leen en `state.historySnapshot`. El del ejemplo repite el valor anterior.
- MerLabCore no tiene entrenador para esta red: los pesos se dan con `updateParameters`. Los mismos números que Java directo.
- **Commit:** `[E14.7] …`, con push de `v2`
- **Siguiente:** E14.8

### [E14.8] RetNet y RWKV · 11.12.2026
- **Agente:** Claude.
- RetNet: cada cabeza olvida a su velocidad. RWKV: una media lenta que deja pasar más cuanto más recuerda.
- MerLabCore no tiene entrenador para esta red: los pesos se dan con `updateParameters`. Los mismos números que Java directo.
- **Commit:** `[E14.8] …`, con push de `v2`
- **Siguiente:** E14.9

### [E14.9] Híbrido Transformer y espacio de estados · 11.12.2026
- **Agente:** Claude.
- Mezcla 0,6 de una red con memoria y 0,4 de un Transformer; las dos piezas se dan dentro de `params`.
- MerLabCore no tiene entrenador para esta red: usa los pesos con los que se crea. Los mismos números que Java directo.
- Ejemplo para el IDE: `StateSpaceExample` (Run File). Las 11 demos de E14 funcionan.
- **Pruebas de E14:** 1325 en verde y 39 de integración contra el servidor empaquetado, con todas las demos; log limpio. 176 ejemplos en Swagger.
- **Commit:** `[E14.9] …`, con push de `v2`
- **Siguiente:** E15.1

### [E15.1] Hopfield · 11.12.2026
- **Agente:** Claude.
- Guarda dos dibujos de 8 puntos y repara una copia con un error; el dibujo conocido tiene menos energía.
- Su memoria no se puede leer en `state`: MerLabCore no ofrece sus pesos (anotado en ACOMODO_MERLABCORE §7). Los mismos números que Java directo.
- Las 11 clases de E15 encajan sin cambiar el motor. Los pasos E15.1 a E15.6 se desarrollaron y probaron juntos.
- **Commit:** `[E15.1] …`, con push de `v2`
- **Siguiente:** E15.2

### [E15.2] Máquina de Boltzmann y RBM · 11.12.2026
- **Agente:** Claude.
- Boltzmann aprende que las dos primeras unidades van juntas. La RBM aprende `1 1 0 0` y `0 0 1 1`, y completa `1 0 0 0`.
- `trainContrastiveDivergence` no da respuesta: el modelo entrenado ocupa el lugar del anterior y sus pesos están en `state`. Las muestras usan la semilla: siempre salen iguales.
- Los mismos números que Java directo.
- **Commit:** `[E15.2] …`, con push de `v2`
- **Siguiente:** E15.3

### [E15.3] Red de creencia profunda y Boltzmann profunda · 11.12.2026
- **Agente:** Claude.
- La red de creencia se entrena capa a capa con `"create":"trainGreedy"`; cada patrón recibe su código. La Boltzmann profunda aprende los mismos patrones con tres capas.
- Los mismos números que Java directo.
- **Commit:** `[E15.3] …`, con push de `v2`
- **Siguiente:** E15.4

### [E15.4] Red de memoria y red de memoria de extremo a extremo · 11.12.2026
- **Agente:** Claude.
- La red de memoria busca la fila cuya clave encaja; su respuesta es esa fila más la pregunta, como en MerLabCore. La de extremo a extremo da dos saltos: la primera fila lleva a la segunda y esta a la tercera.
- Los mismos números que Java directo.
- **Commit:** `[E15.4] …`, con push de `v2`
- **Siguiente:** E15.5

### [E15.5] Máquina de Turing neuronal · 11.12.2026
- **Agente:** Claude.
- Aprende a repetir el valor anterior, la tarea de E13, en 500 épocas. Un segundo ejemplo escribe y lee la memoria a mano, sin entrenar.
- Su entrenador usa números al azar en cada llamada: no admite `errorEvery`. Los mismos números que Java directo.
- **Commit:** `[E15.5] …`, con push de `v2`
- **Siguiente:** E15.6

### [E15.6] Computador diferenciable (DNC) · 11.12.2026
- **Agente:** Claude.
- La misma tarea. A mano, dos valores van a sitios distintos de la memoria y vuelven con `read` y `predictWithKeys`.
- Los mismos números que Java directo.
- Ejemplo para el IDE: `MemoryExample` (Run File). Las 9 demos de E15 funcionan.
- **Pruebas de E15:** 1326 en verde y 39 de integración contra el servidor empaquetado, con todas las demos; log limpio. 189 ejemplos en Swagger.
- **Commit:** `[E15.6] …`, con push de `v2`
- **Siguiente:** E16.1

### [E16.1] Vocabulario y bolsa de palabras · 12.12.2026
- **Agente:** Claude.
- Cuenta las palabras de cada texto; la lista de palabras y los recuentos están en `state`.
- `TokenVocabulary` es un componente: se usa dentro de MiniGPT (`encode`, `decode`). Los mismos números que Java directo.
- Los pasos E16.1 a E16.6 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E16.1] …`, con push de `v2`
- **Siguiente:** E16.2

### [E16.2] Word2Vec · 12.12.2026
- **Agente:** Claude.
- Las palabras que aparecen en los mismos sitios reciben vectores parecidos: «cat» queda cerca de «dog» (0,999) y lejos de «car» (−0,33). El error del entrenamiento está en `state`.
- Los mismos números que Java directo.
- **Commit:** `[E16.2] …`, con push de `v2`
- **Siguiente:** E16.3

### [E16.3] MiniGPT · 12.12.2026
- **Agente:** Claude.
- Letras a números y vuelta; sin entrenar, continúa al azar (MerLabCore no trae entrenador). El ejemplo de E4 se conserva; este se llama `MiniGPTProcessor text`.
- Los mismos números que Java directo.
- **Commit:** `[E16.3] …`, con push de `v2`
- **Siguiente:** E16.4

### [E16.4] GPT-2 (arquitectura) · 12.12.2026
- **Agente:** Claude.
- La arquitectura de GPT-2 en pequeño: 6 palabras, una capa, 242 números. `forward` da los estados ocultos y los `logits`. Sin entrenar.
- Los mismos números que Java directo.
- **Commit:** `[E16.4] …`, con push de `v2`
- **Siguiente:** E16.5

### [E16.5] BERT · 12.12.2026
- **Agente:** Claude.
- Lee toda la secuencia a la vez; una máscara oculta un valor, y `pooledRepresentation` lo resume en un número.
- Los mismos números que Java directo.
- **Commit:** `[E16.5] …`, con push de `v2`
- **Siguiente:** E16.6

### [E16.6] T5 · 12.12.2026
- **Agente:** Claude.
- Un codificador lee el origen y un decodificador escribe la respuesta a partir de su comienzo.
- Los mismos números que Java directo.
- Ejemplo para el IDE: `TextExample` (Run File). Las 6 demos de E16.1–E16.6 funcionan.
- **Pruebas:** 1327 en verde y 39 de integración contra el servidor empaquetado, con todas las demos; log limpio. 195 ejemplos en Swagger.
- **E16.7 espera al usuario:** las clases de LLM son hoy componentes que no se ejecutan, y `MiniLLMLoader.loadModel` lee cualquier ruta (DA-013 solo permite `stackflow.ml.filesDir`). E16.8 también: dónde corre `LlamaCppLoader`.
- **Commit:** `[E16.6] …`, con push de `v2`
- **Siguiente:** E16.7

### [E16.7] Gestor de LLM y MiniLLM · 12.12.2026
- **Agente:** Claude.
- Decisión del usuario (DA-013, punto 5): `LLMManager`, `MiniLLMLoader` y `LLMRequestSimple` se pueden usar; aprenden de `memory:texto` o de un archivo de la carpeta `stackflow.ml.filesDir`. Una ruta de fuera da 400. Los ejemplos de Swagger usan `memory:` y funcionan tal cual.
- Cambio en el motor: `LibraryClasses` (dos categorías nuevas que calculan) y `JsonToJava` (la ruta de `loadModel`). Pruebas nuevas en `AlgorithmDataTest.textForALanguageModel`. Hay 3 algoritmos más.
- `LLMRequest`, `LLMResponse` y `LLMConfig` siguen como componentes: solo guardan datos. `LLMModelLoader` es una interfaz y se usa con `setLoader`. `LlamaCppLoader` se rechaza hasta E16.8.
- El modelo es pequeño: cuenta qué palabra sigue a cuál y elige con azar fijo, así que la misma pregunta da siempre la misma respuesta. Los mismos textos que Java directo.
- Demos: `MINI_LLM` funciona por REST. `LLMExampleDemo` y `LLMExampleDemo2` no están en el catálogo de MerLabCore; funcionan con Java directo y los ejemplos de Swagger hacen lo mismo. `LLMExampleDemo3` usa `LlamaCppLoader` (E16.8).
- **Pruebas:** 1328 en verde y 39 de integración contra el servidor empaquetado; log limpio. 198 ejemplos en Swagger.
- **Commit:** `[E16.7] …`, con push de `v2`
- **Siguiente:** E16.8

### [E16.8] LlamaCppLoader · 12.12.2026
- **Agente:** Claude.
- Decisión del usuario (DA-013, punto 6): `LlamaCppLoader` se puede usar como algoritmo o dentro de `LLMManager`, pero está **apagado de fábrica** con el ajuste nuevo `stackflow.ml.nativeModels=false`; apagado responde 400 y dice por qué. Encendido, `loadModel` e `initModel` solo leen modelos de `stackflow.ml.filesDir`.
- Cambio en el motor: `ConfigKeys.ML_NATIVE_MODELS`, `ServerAccess.nativeModels` (el constructor de antes sigue, apagado), `MerLabCoreProducer` y `JsonToJava`. Ejemplo comentado en `config/stackflow.local.properties.example`.
- Prueba nueva `AlgorithmDataTest.nativeModelsAreSwitchedOff`: apagado se rechaza de las dos formas; encendido lo intenta, pero solo con un archivo de la carpeta. No se ha probado con un modelo real: el PC no ejecuta LLM.
- El constructor con `NativeBindings` no se puede usar por JSON, porque es una interfaz de Java; los otros dos sí.
- La demo `TestDLL` solo carga `LlamaCppLoader.dll`; sigue fallando mientras esa DLL no esté en `java.library.path` (lista de E32.3). `LLMExampleDemo3` necesita un modelo `.gguf`.
- Sin ejemplo en Swagger: apagado daría siempre 400. Idea del usuario anotada (DA-013, punto 7): los modelos corren en un Mac mini o un PC Linux.
- **Pruebas de E16:** 1329 en verde y 39 de integración contra el servidor empaquetado; log limpio. 198 ejemplos en Swagger.
- **Commit:** `[E16.8] …`, con push de `v2`
- **Siguiente:** E17.1

### [E17.1] Autoatención · 12.12.2026
- **Agente:** Claude.
- Cada valor mira a todos los demás y toma sobre todo el mayor; una lista de señales va una a una.
- Los pasos E17.1 a E17.13 se desarrollaron y probaron juntos. El cambio del motor de E17.12 (expertos como fórmula) entra en este commit.
- **Commit:** `[E17.1] …`, con push de `v2`
- **Siguiente:** E17.2

### [E17.2] Red de atención · 12.12.2026
- **Agente:** Claude.
- Tres cabezas con temperaturas distintas; una alta mira a todo de forma más pareja.
- Los mismos números que Java directo.
- **Commit:** `[E17.2] …`, con push de `v2`
- **Siguiente:** E17.3

### [E17.3] Bloque Transformer · 12.12.2026
- **Agente:** Claude.
- Atención y después una capa pequeña que deja los valores entre -1 y 1.
- Los mismos números que Java directo.
- **Commit:** `[E17.3] …`, con push de `v2`
- **Siguiente:** E17.4

### [E17.4] Codificador Transformer · 12.12.2026
- **Agente:** Claude.
- Dos bloques Transformer, uno detrás de otro, en `params.layers`.
- Los mismos números que Java directo.
- **Commit:** `[E17.4] …`, con push de `v2`
- **Siguiente:** E17.5

### [E17.5] Decodificador Transformer · 12.12.2026
- **Agente:** Claude.
- Cada valor solo ve el suyo y los anteriores, como al escribir texto.
- Los mismos números que Java directo.
- **Commit:** `[E17.5] …`, con push de `v2`
- **Siguiente:** E17.6

### [E17.6] Codificador-decodificador · 12.12.2026
- **Agente:** Claude.
- El codificador lee el origen; el decodificador sigue desde el comienzo de la respuesta.
- Los mismos números que Java directo.
- **Commit:** `[E17.6] …`, con push de `v2`
- **Siguiente:** E17.7

### [E17.7] Longformer · 12.12.2026
- **Agente:** Claude.
- Para entradas largas: cada valor mira solo a sus vecinos; la posición 0 mira a todos.
- Los mismos números que Java directo.
- **Commit:** `[E17.7] …`, con push de `v2`
- **Siguiente:** E17.8

### [E17.8] Reformer · 12.12.2026
- **Agente:** Claude.
- Los valores van a cubos y solo miran dentro del suyo: positivos y negativos quedan aparte.
- Los mismos números que Java directo.
- **Commit:** `[E17.8] …`, con push de `v2`
- **Siguiente:** E17.9

### [E17.9] Performer · 12.12.2026
- **Agente:** Claude.
- Una aproximación rápida de la atención con pocas características.
- Los mismos números que Java directo.
- **Commit:** `[E17.9] …`, con push de `v2`
- **Siguiente:** E17.10

### [E17.10] Perceiver · 12.12.2026
- **Agente:** Claude.
- Una entrada larga se resume en pocos números (latentes).
- Los mismos números que Java directo.
- **Commit:** `[E17.10] …`, con push de `v2`
- **Siguiente:** E17.11

### [E17.11] Perceiver IO · 12.12.2026
- **Agente:** Claude.
- El resumen del Perceiver responde a cualquier número de preguntas (queries).
- Los mismos números que Java directo.
- **Commit:** `[E17.11] …`, con push de `v2`
- **Siguiente:** E17.12

### [E17.12] Mixture of Experts · 12.12.2026
- **Agente:** Claude.
- Los expertos llegan como fórmulas RPN que dan una lista (DA-012): `x0 x1 +`. Cambio en el motor: `JsonToJava` y `TypeText` aceptan `MixtureOfExpertsProcessor.Expert`; `MixtureOfExpertsProcessor` y `MoETransformerProcessor` salen de la lista de clases que esperan fórmula. Prueba nueva `AlgorithmDataTest.expertsAreFormulas`.
- La versión entrenable aprende |x| con dos expertos (pérdida 1e-22, semilla 1). Los mismos números que Java directo.
- **Commit:** `[E17.12] …`, con push de `v2`
- **Siguiente:** E17.13

### [E17.13] Transformer MoE · 12.12.2026
- **Agente:** Claude.
- Un bloque Transformer seguido de dos expertos: el segundo duplica los valores.
- Ejemplo para el IDE: `AttentionExample` (Run File). Las 13 demos de E17 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 213 ejemplos en Swagger.
- **Commit:** `[E17.13] …`, con push de `v2`
- **Siguiente:** E18.1

### [E18.1] Red convolucional base · 12.12.2026
- **Agente:** Claude.
- Dos filtros recorren la señal: el primero encuentra dónde sube, el segundo la suaviza. Un segundo ejemplo usa dos capas, la segunda con paso 2.
- Los pasos E18.1 a E18.12 se desarrollaron y probaron juntos, sin cambiar el motor. Una señal hace de fila de píxeles.
- **Commit:** `[E18.1] …`, con push de `v2`
- **Siguiente:** E18.2

### [E18.2] LeNet · 12.12.2026
- **Agente:** Claude.
- Los filtros, una media por canal y una capa: el primer número dice que la señal tiene un escalón; con una señal plana da 0.
- Los mismos números que Java directo.
- **Commit:** `[E18.2] …`, con push de `v2`
- **Siguiente:** E18.3

### [E18.3] AlexNet · 12.12.2026
- **Agente:** Claude.
- Los mismos filtros, pero se queda con el mayor valor de cada canal.
- Los mismos números que Java directo.
- **Commit:** `[E18.3] …`, con push de `v2`
- **Siguiente:** E18.4

### [E18.4] VGG · 12.12.2026
- **Agente:** Claude.
- Los mismos filtros al estilo VGG: núcleos pequeños y una media por canal.
- Los mismos números que Java directo.
- **Commit:** `[E18.4] …`, con push de `v2`
- **Siguiente:** E18.5

### [E18.5] Inception · 12.12.2026
- **Agente:** Claude.
- Dos ramas miran la misma señal a la vez; sus canales se juntan.
- Los mismos números que Java directo.
- **Commit:** `[E18.5] …`, con push de `v2`
- **Siguiente:** E18.6

### [E18.6] ResNet · 12.12.2026
- **Agente:** Claude.
- La entrada se suma a lo que las capas hacen con ella (conexión residual); los negativos pasan a 0.
- Los mismos números que Java directo.
- **Commit:** `[E18.6] …`, con push de `v2`
- **Siguiente:** E18.7

### [E18.7] DenseNet · 12.12.2026
- **Agente:** Claude.
- Cada bloque recibe también los canales de los bloques anteriores; un escalón que baja da 0.
- Para varios canales, un bloque se escribe con `layers`. Los mismos números que Java directo.
- **Commit:** `[E18.7] …`, con push de `v2`
- **Siguiente:** E18.8

### [E18.8] Xception · 12.12.2026
- **Agente:** Claude.
- Cada canal tiene su filtro (2 y 0,5); después los canales se mezclan: suma y diferencia.
- Los mismos números que Java directo.
- **Commit:** `[E18.8] …`, con push de `v2`
- **Siguiente:** E18.9

### [E18.9] MobileNet · 12.12.2026
- **Agente:** Claude.
- El mismo bloque que Xception, con la entrada sumada al final. Para eso los filtros tienen tamaño 1: la señal no puede acortarse.
- Los mismos números que Java directo.
- **Commit:** `[E18.9] …`, con push de `v2`
- **Siguiente:** E18.10

### [E18.10] ShuffleNet · 12.12.2026
- **Agente:** Claude.
- El bloque en dos grupos, cuyos canales se barajan después.
- Los mismos números que Java directo.
- **Commit:** `[E18.10] …`, con push de `v2`
- **Siguiente:** E18.11

### [E18.11] EfficientNet · 12.12.2026
- **Agente:** Claude.
- `depthScale` 2 repite cada etapa dos veces.
- Los mismos números que Java directo.
- **Commit:** `[E18.11] …`, con push de `v2`
- **Siguiente:** E18.12

### [E18.12] ConvNeXt · 12.12.2026
- **Agente:** Claude.
- El bloque escalado por 0,5 y sumado a la entrada.
- Ejemplo para el IDE: `ImageExample` (Run File). Las 12 demos de E18 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 226 ejemplos en Swagger.
- **Commit:** `[E18.12] …`, con push de `v2`
- **Siguiente:** E19.1

### [E19.1] U-Net · 12.12.2026
- **Agente:** Claude.
- Un codificador, un decodificador y la conexión entre ellos: los canales de los dos se juntan.
- Los pasos E19.1 a E19.9 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E19.1] …`, con push de `v2`
- **Siguiente:** E19.2

### [E19.2] Red totalmente convolucional · 12.12.2026
- **Agente:** Claude.
- Solo filtros, sin capa densa: un valor por posición, así que cada punto recibe su respuesta.
- Los mismos números que Java directo.
- **Commit:** `[E19.2] …`, con push de `v2`
- **Siguiente:** E19.3

### [E19.3] R-CNN · 12.12.2026
- **Agente:** Claude.
- Una ventana de 2 recorre la señal; una ventana cuya suma pasa de 1,5 es un objeto. Cada detección da `start`, `end` y `score`.
- Los mismos números que Java directo.
- **Commit:** `[E19.3] …`, con push de `v2`
- **Siguiente:** E19.4

### [E19.4] Fast R-CNN · 12.12.2026
- **Agente:** Claude.
- Las regiones se dan hechas; dice cuáles contienen un objeto (las regiones 1 y 3).
- Los mismos números que Java directo.
- **Commit:** `[E19.4] …`, con push de `v2`
- **Siguiente:** E19.5

### [E19.5] Faster R-CNN · 12.12.2026
- **Agente:** Claude.
- R-CNN propone las ventanas y Fast R-CNN las comprueba.
- Los mismos números que Java directo.
- **Commit:** `[E19.5] …`, con push de `v2`
- **Siguiente:** E19.6

### [E19.6] Mask R-CNN · 12.12.2026
- **Agente:** Claude.
- Lo mismo, y una máscara dice qué puntos de cada ventana son del objeto.
- Los mismos números que Java directo.
- **Commit:** `[E19.6] …`, con push de `v2`
- **Siguiente:** E19.7

### [E19.7] Vision Transformer · 12.12.2026
- **Agente:** Claude.
- La entrada se corta en parches de 2 y un Transformer los lee; también una imagen de 2 filas, con parches de 1×2.
- Los mismos números que Java directo.
- **Commit:** `[E19.7] …`, con push de `v2`
- **Siguiente:** E19.8

### [E19.8] Swin · 12.12.2026
- **Agente:** Claude.
- Atención solo dentro de ventanas de 2; el desplazamiento hace que las ventanas se solapen.
- Los mismos números que Java directo.
- **Commit:** `[E19.8] …`, con push de `v2`
- **Siguiente:** E19.9

### [E19.9] DeiT · 12.12.2026
- **Agente:** Claude.
- Un ViT alumno aprende de un maestro; sin modelo maestro, una escala y un sesgo hacen de maestro. Un segundo ejemplo usa un ViT maestro.
- Ejemplo para el IDE: `VisionExample` (Run File). Las 9 demos de E19 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 237 ejemplos en Swagger.
- **Commit:** `[E19.9] …`, con push de `v2`
- **Siguiente:** E20.1

### [E20.1] Autoencoder disperso · 12.12.2026
- **Agente:** Claude.
- 4 números se comprimen en un código de 2 y se reconstruyen; `create: train` aprende de dos patrones, 1 1 0 0 y 0 0 1 1.
- Los pasos E20.1 a E20.8 se desarrollaron y probaron juntos, sin cambiar el motor. La comparación con Java directo ahora entiende los `record` de MerLabCore (la REST los escribe como objetos).
- **Commit:** `[E20.1] …`, con push de `v2`
- **Siguiente:** E20.2

### [E20.2] Autoencoder de ruido · 12.12.2026
- **Agente:** Claude.
- Aprende a reconstruir el patrón limpio a partir de una copia con ruido (desviación 0,1, semilla fija).
- Los mismos números que Java directo.
- **Commit:** `[E20.2] …`, con push de `v2`
- **Siguiente:** E20.3

### [E20.3] Autoencoder contractivo · 12.12.2026
- **Agente:** Claude.
- El código solo puede cambiar un poco cuando la entrada cambia un poco.
- Los mismos números que Java directo.
- **Commit:** `[E20.3] …`, con push de `v2`
- **Siguiente:** E20.4

### [E20.4] Autoencoder convolucional · 12.12.2026
- **Agente:** Claude.
- El filtro del codificador divide los valores entre 2 y el del decodificador los multiplica por 2: la señal vuelve igual.
- Los mismos números que Java directo.
- **Commit:** `[E20.4] …`, con push de `v2`
- **Siguiente:** E20.5

### [E20.5] VAE · 12.12.2026
- **Agente:** Claude.
- Un código con media y dispersión; tras 3000 épocas reconstruye bien los dos patrones (pérdida 0,018).
- `train` cambia el modelo y da las pérdidas; después `reconstruct` usa el modelo entrenado. Los mismos números que Java directo.
- **Commit:** `[E20.5] …`, con push de `v2`
- **Siguiente:** E20.6

### [E20.6] β-VAE · 12.12.2026
- **Agente:** Claude.
- Con beta 4 la dispersión cuenta cuatro veces: el código se colapsa y los dos patrones salen casi iguales (pérdida 0,25). Así se ve el efecto de beta.
- Con tasa 0,2 las pérdidas dejan de ser finitas y MerLabCore lo rechaza; por eso el ejemplo usa 0,05. Los mismos números que Java directo.
- **Commit:** `[E20.6] …`, con push de `v2`
- **Siguiente:** E20.7

### [E20.7] VQ-VAE · 12.12.2026
- **Agente:** Claude.
- Cada entrada se sustituye por el más cercano de 2 códigos de un diccionario: el código 1 para 1 1 0 0 y el 0 para 0 0 1 1.
- Los mismos números que Java directo.
- **Commit:** `[E20.7] …`, con push de `v2`
- **Siguiente:** E20.8

### [E20.8] Autoencoder enmascarado · 12.12.2026
- **Agente:** Claude.
- La mitad de los valores se ocultan (`mask` true) y los rellena con lo que aprendió.
- Ejemplo para el IDE: `AutoencoderExample` (Run File). Las 8 demos de E20 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 245 ejemplos en Swagger.
- **Commit:** `[E20.8] …`, con push de `v2`
- **Siguiente:** E21.1

### [E21.1] GAN básica · 12.12.2026
- **Agente:** Claude.
- El generador convierte ruido en una muestra; el discriminador dice si una muestra parece real; `VectorGANTrainer` los hace competir y, tras 500 rondas, el generador da muestras cerca de 2 2, como las reales.
- `GANGenerator` y `GANDiscriminator` son interfaces: se usan con sus clases lineales. Los pasos E21.1 a E21.9 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E21.1] …`, con push de `v2`
- **Siguiente:** E21.2

### [E21.2] GAN condicional · 12.12.2026
- **Agente:** Claude.
- Una condición dice qué hacer: 0 para muestras cerca de 1 1, 1 para muestras cerca de 3 3.
- Los mismos números que Java directo.
- **Commit:** `[E21.2] …`, con push de `v2`
- **Siguiente:** E21.3

### [E21.3] DCGAN · 12.12.2026
- **Agente:** Claude.
- Pesos al azar (`create: randomModel`); el discriminador es una red convolucional.
- Los mismos números que Java directo.
- **Commit:** `[E21.3] …`, con push de `v2`
- **Siguiente:** E21.4

### [E21.4] WGAN · 12.12.2026
- **Agente:** Claude.
- Un crítico da puntuaciones en vez de probabilidades; real 2 2 contra generado 1 1 da 2.
- Los mismos números que Java directo.
- **Commit:** `[E21.4] …`, con push de `v2`
- **Siguiente:** E21.5

### [E21.5] Pix2Pix · 12.12.2026
- **Agente:** Claude.
- Aprende de pares a traducir un origen en un destino (`create: fitPairedLinear`): aquí duplica, y 3 1 da 6 2.
- Los mismos números que Java directo.
- **Commit:** `[E21.5] …`, con push de `v2`
- **Siguiente:** E21.6

### [E21.6] CycleGAN · 12.12.2026
- **Agente:** Claude.
- Dos traductores, de A a B y de vuelta; ir y volver da otra vez el punto de partida.
- Los mismos números que Java directo.
- **Commit:** `[E21.6] …`, con push de `v2`
- **Siguiente:** E21.7

### [E21.7] Progressive GAN · 12.12.2026
- **Agente:** Claude.
- Crece por etapas: primero 2 valores y luego 4; la mezcla combina las dos etapas.
- Los mismos números que Java directo.
- **Commit:** `[E21.7] …`, con push de `v2`
- **Siguiente:** E21.8

### [E21.8] StyleGAN · 12.12.2026
- **Agente:** Claude.
- El mismo ruido con otro estilo da otra muestra; los estilos se pueden mezclar.
- Los mismos números que Java directo.
- **Commit:** `[E21.8] …`, con push de `v2`
- **Siguiente:** E21.9

### [E21.9] BigGAN · 12.12.2026
- **Agente:** Claude.
- Un generador para varias clases: el número de clase elige qué genera. Ejemplo nuevo `BigGANProcessor classes`; el de E4 sigue igual.
- Ejemplo para el IDE: `GanExample` (Run File). Las 9 demos de E21 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 256 ejemplos en Swagger.
- **Commit:** `[E21.9] …`, con push de `v2`
- **Siguiente:** E22.1

### [E22.1] Difusión básica · 12.12.2026
- **Agente:** Claude.
- Se añade ruido en 3 pasos; `train` enseña a un modelo a predecir el ruido que hay que quitar. Incluye el modelo (`DiffusionDenoiserModel`) y su entrenador, con `noiseLoss` para un modelo sin entrenar.
- Los pasos E22.1 a E22.13 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E22.1] …`, con push de `v2`
- **Siguiente:** E22.2

### [E22.2] DDPM · 12.12.2026
- **Agente:** Claude.
- Difusión clásica: el ruido se añade y se quita paso a paso; `sample` parte de ruido puro.
- Los mismos números que Java directo.
- **Commit:** `[E22.2] …`, con push de `v2`
- **Siguiente:** E22.3

### [E22.3] DDIM · 12.12.2026
- **Agente:** Claude.
- El mismo calendario, pero puede saltarse pasos: aquí 5 en vez de 10.
- Los mismos números que Java directo.
- **Commit:** `[E22.3] …`, con push de `v2`
- **Siguiente:** E22.4

### [E22.4] Modelos por score · 12.12.2026
- **Agente:** Claude.
- El score apunta hacia los valores más probables y el muestreo de Langevin lo sigue; la versión SDE añade un término de difusión.
- Los mismos números que Java directo.
- **Commit:** `[E22.4] …`, con push de `v2`
- **Siguiente:** E22.5

### [E22.5] Difusión latente · 12.12.2026
- **Agente:** Claude.
- Difusión en un espacio más pequeño: `encode` reduce 2 4 a 1 2 y `decode` lo devuelve.
- Los mismos números que Java directo.
- **Commit:** `[E22.5] …`, con push de `v2`
- **Siguiente:** E22.6

### [E22.6] Difusión condicional · 12.12.2026
- **Agente:** Claude.
- La condición dirige las muestras: 1 da valores cerca de -3,3 y -1 valores cerca de 4.
- Los mismos números que Java directo.
- **Commit:** `[E22.6] …`, con push de `v2`
- **Siguiente:** E22.7

### [E22.7] Transformer de difusión · 12.12.2026
- **Agente:** Claude.
- Un bloque Transformer predice el ruido.
- Los mismos números que Java directo.
- **Commit:** `[E22.7] …`, con push de `v2`
- **Siguiente:** E22.8

### [E22.8] Modelo de consistencia · 12.12.2026
- **Agente:** Claude.
- Salta del ruido a una muestra en muy pocos pasos (aquí 2).
- Los mismos números que Java directo.
- **Commit:** `[E22.8] …`, con push de `v2`
- **Siguiente:** E22.9

### [E22.9] Rectified flow · 12.12.2026
- **Agente:** Claude.
- Caminos rectos desde el inicio hacia un objetivo; la velocidad dice lo rápido que avanza.
- Los mismos números que Java directo.
- **Commit:** `[E22.9] …`, con push de `v2`
- **Siguiente:** E22.10

### [E22.10] Puente de Schrödinger · 12.12.2026
- **Agente:** Claude.
- Un puente entre un origen y un destino: a mitad de camino entre 0 0 y 2 4 está 1 2.
- Los mismos números que Java directo.
- **Commit:** `[E22.10] …`, con push de `v2`
- **Siguiente:** E22.11

### [E22.11] Flujo normalizante y NADE · 12.12.2026
- **Agente:** Claude.
- El flujo es un cambio invertible que deja las muestras con media 0 y dispersión 1, y vuelta. NADE predice cada valor a partir de los anteriores: tras un 1 viene casi seguro otro 1.
- Los mismos números que Java directo.
- **Commit:** `[E22.11] …`, con push de `v2`
- **Siguiente:** E22.12

### [E22.12] PixelCNN · 12.12.2026
- **Agente:** Claude.
- La probabilidad de cada píxel a partir del anterior; `updateParameters` le da la vuelta y `train` aprende que tras 1 viene 0. El entrenador también aprende desde un modelo dado.
- Los mismos números que Java directo.
- **Commit:** `[E22.12] …`, con push de `v2`
- **Siguiente:** E22.13

### [E22.13] PixelRNN · 12.12.2026
- **Agente:** Claude.
- Lo mismo con una memoria de todos los píxeles anteriores.
- Ejemplo para el IDE: `DiffusionExample` (Run File). Las 15 demos de E22 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 275 ejemplos en Swagger.
- **Commit:** `[E22.13] …`, con push de `v2`
- **Siguiente:** E23.1

### [E23.1] Grafo · 12.12.2026
- **Agente:** Claude.
- `GraphDataSet` es un componente: es el grafo que va dentro de cada ejemplo (`nodeCount`, `nodeFeatures` y `edges` con `source` y `target`). Una arista va de `source` a `target`: los vecinos de un nodo son los nodos a los que apuntan sus aristas.
- Sin ejemplo propio en Swagger; su demo `GRAPHDATASET` funciona. Los pasos E23.1 a E23.6 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E23.1] …`, con push de `v2`
- **Siguiente:** E23.2

### [E23.2] Paso de mensajes y GNN · 12.12.2026
- **Agente:** Claude.
- Cada nodo conserva sus valores y suma la mitad del nodo al que apunta su arista; la GNN pone dos capas seguidas.
- Los mismos números que Java directo.
- **Commit:** `[E23.2] …`, con push de `v2`
- **Siguiente:** E23.3

### [E23.3] GCN y GraphSAGE · 12.12.2026
- **Agente:** Claude.
- GCN: cada nodo pasa a ser la media de sí mismo y sus vecinos. GraphSAGE: sus valores y los de los vecinos juntos, y una proyección.
- Los mismos números que Java directo.
- **Commit:** `[E23.3] …`, con push de `v2`
- **Siguiente:** E23.4

### [E23.4] GAT y GIN · 12.12.2026
- **Agente:** Claude.
- GAT pesa a cada vecino según lo parecido que es; GIN suma el nodo y sus vecinos y proyecta.
- Los mismos números que Java directo.
- **Commit:** `[E23.4] …`, con push de `v2`
- **Siguiente:** E23.5

### [E23.5] Pooling de grafos · 12.12.2026
- **Agente:** Claude.
- Todo el grafo en una señal: la media, la suma o el máximo de sus nodos.
- Los mismos números que Java directo.
- **Commit:** `[E23.5] …`, con push de `v2`
- **Siguiente:** E23.6

### [E23.6] Aristas · 12.12.2026
- **Agente:** Claude.
- La probabilidad de una arista entre cada par de nodos; y las aristas de las puntuaciones mayores que 0,5.
- Ejemplo para el IDE: `GraphExample` (Run File). Las 11 demos de E23 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 285 ejemplos en Swagger.
- **Commit:** `[E23.6] …`, con push de `v2`
- **Siguiente:** E24.1

### [E24.1] GCN completa · 12.12.2026
- **Agente:** Claude.
- Capas de medias sobre los vecinos; `train` aprende los objetivos 0,5, 1 y 1,5. El entrenador también se usa solo: devuelve la red entrenada, su error y sus épocas.
- Los pasos E24.1 a E24.13 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E24.1] …`, con push de `v2`
- **Siguiente:** E24.2

### [E24.2] Red GraphSAGE · 12.12.2026
- **Agente:** Claude.
- Los valores de cada nodo junto a los de sus vecinos; aprende los objetivos casi sin error. Ya había un ejemplo de E4 con esta clase: el nuevo se llama `GraphSAGENetworkProcessor classes`.
- Los mismos números que Java directo.
- **Commit:** `[E24.2] …`, con push de `v2`
- **Siguiente:** E24.3

### [E24.3] Red GAT · 12.12.2026
- **Agente:** Claude.
- Capas de atención; `train` cambia cuánto pesa cada vecino.
- Los mismos números que Java directo.
- **Commit:** `[E24.3] …`, con push de `v2`
- **Siguiente:** E24.4

### [E24.4] Red GIN · 12.12.2026
- **Agente:** Claude.
- Capas que suman cada nodo y sus vecinos y proyectan.
- Los mismos números que Java directo.
- **Commit:** `[E24.4] …`, con push de `v2`
- **Siguiente:** E24.5

### [E24.5] Autoencoder de grafos · 12.12.2026
- **Agente:** Claude.
- Cada nodo y sus vecinos se comprimen en 1 número y se reconstruyen; `train` lo mejora.
- Los mismos números que Java directo.
- **Commit:** `[E24.5] …`, con push de `v2`
- **Siguiente:** E24.6

### [E24.6] VAE de grafos · 12.12.2026
- **Agente:** Claude.
- Lo mismo con un código al azar; con ruido 0 el resultado se repite. `beta` pesa lo ordenado que debe estar el código.
- Los mismos números que Java directo.
- **Commit:** `[E24.6] …`, con push de `v2`
- **Siguiente:** E24.7

### [E24.7] Transformer de grafos · 12.12.2026
- **Agente:** Claude.
- Atención entre vecinos con consultas, claves y valores; aprende los objetivos.
- Los mismos números que Java directo.
- **Commit:** `[E24.7] …`, con push de `v2`
- **Siguiente:** E24.8

### [E24.8] Modelo base de grafos · 12.12.2026
- **Agente:** Claude.
- Una señal por grafo: aprende a dar 1 1 a un grafo y 0 0 a otro.
- Los mismos números que Java directo.
- **Commit:** `[E24.8] …`, con push de `v2`
- **Siguiente:** E24.9

### [E24.9] GGNN · 12.12.2026
- **Agente:** Claude.
- Puertas como en una GRU deciden cuánto se guarda de cada mensaje; `encodeSteps` muestra cada ronda. También con pesos al azar.
- Los mismos números que Java directo.
- **Commit:** `[E24.9] …`, con push de `v2`
- **Siguiente:** E24.10

### [E24.10] Grafos con tipos · 12.12.2026
- **Agente:** Claude.
- R-GCN: cada tipo de arista tiene su peso (un amigo suma, un rival resta). Heterogénea: nodos de distinto tipo (un usuario compra un artículo), también con `tanh` y al azar.
- Los mismos números que Java directo.
- **Commit:** `[E24.10] …`, con push de `v2`
- **Siguiente:** E24.11

### [E24.11] Grafo en el tiempo · 12.12.2026
- **Agente:** Claude.
- El mismo grafo en dos momentos: cada nodo mezcla lo que era con lo que es.
- Los mismos números que Java directo.
- **Commit:** `[E24.11] …`, con push de `v2`
- **Siguiente:** E24.12

### [E24.12] ODE de grafos · 12.12.2026
- **Agente:** Claude.
- Los valores de los nodos cambian con el tiempo como una ecuación; aprende a llegar a 0,9 y 0,1. El entrenador también mide un modelo con `meanSquaredError`.
- Los mismos números que Java directo.
- **Commit:** `[E24.12] …`, con push de `v2`
- **Siguiente:** E24.13

### [E24.13] Grafo multimodal · 12.12.2026
- **Agente:** Claude.
- Cada nodo tiene un segundo tipo de datos; se fusionan antes de pasar mensajes.
- Ejemplo para el IDE: `GraphNetworkExample` (Run File). Las 14 demos de E24 funcionan.
- **Pruebas:** 1330 en verde y 39 de integración contra el servidor empaquetado; log limpio. 314 ejemplos en Swagger.
- **Commit:** `[E24.13] …`, con push de `v2`
- **Siguiente:** E25.1

### [E25.1] PointNet · 12.12.2026
- **Agente:** Claude.
- Una nube de puntos es una lista de puntos: la clase 0 se extiende a lo largo de x y la 1 a lo largo de y. Usa todos sus métodos, también `fit`, y un segundo ejemplo con pesos al azar.
- Los pasos E25.1 a E25.7 se desarrollaron y probaron juntos. Este commit lleva también el cambio del motor de E25.3 (`JavaToJson.inOrder`) y su prueba.
- **Commit:** `[E25.1] …`, con push de `v2`
- **Siguiente:** E25.2

### [E25.2] PointNet++ · 12.12.2026
- **Agente:** Claude.
- PointNet sobre regiones pequeñas alrededor de 2 puntos centrales; cada región añade su tamaño como un valor más, así que el clasificador recibe la dimensión del punto + 1.
- Los mismos números que Java directo.
- **Commit:** `[E25.2] …`, con push de `v2`
- **Siguiente:** E25.3

### [E25.3] Grafos geométricos · 12.12.2026
- **Agente:** Claude.
- Grafos cuyos nodos tienen un sitio en el espacio: los vecinos cercanos pesan más. La red equivariante mueve también los puntos. El motor ordena ahora por clave los mapas sin orden propio (`Map.copyOf`), porque su orden cambiaba en cada arranque de Java; anotado en `ACOMODO_MERLABCORE.md`.
- Los mismos números que Java directo, también contra el servidor empaquetado.
- **Commit:** `[E25.3] …`, con push de `v2`
- **Siguiente:** E25.4

### [E25.4] EGNN · 12.12.2026
- **Agente:** Claude.
- Lo mismo, y una puerta dice cuánto cuenta cada arista.
- Los mismos números que Java directo.
- **Commit:** `[E25.4] …`, con push de `v2`
- **Siguiente:** E25.5

### [E25.5] SE(3)-Transformer · 12.12.2026
- **Agente:** Claude.
- Atención entre vecinos que respeta los giros en el espacio.
- Los mismos números que Java directo.
- **Commit:** `[E25.5] …`, con push de `v2`
- **Siguiente:** E25.6

### [E25.6] Tensor Field Network · 12.12.2026
- **Agente:** Claude.
- Cada nodo recibe una flecha en el espacio; `tensorNorms` da la longitud de cada una.
- Los mismos números que Java directo.
- **Commit:** `[E25.6] …`, con push de `v2`
- **Siguiente:** E25.7

### [E25.7] Mallas · 12.12.2026
- **Agente:** Claude.
- `MeshDataSet` es un componente, como `GraphDataSet`: va dentro de las peticiones (`vertices`, `vertexFeatures` y `faces` con `a`, `b` y `c`). La red de mallas mezcla el valor de cada esquina con sus vecinas y su normal, y aprende la clase.
- Ejemplo para el IDE: `GeometryExample` (Run File). Las 8 demos de E25 funcionan.
- **Pruebas:** 1331 en verde y 39 de integración contra el servidor empaquetado; log limpio. 330 ejemplos en Swagger.
- **Commit:** `[E25.7] …`, con push de `v2`
- **Siguiente:** E26.1

### [E26.1] EDO neuronal · 12.12.2026
- **Agente:** Claude.
- dy/dt = -0,5 y en 4 pasos de 0,5: y baja de 1 a unos 0,32. Ya había un ejemplo de E4 con esta clase: el nuevo se llama `NeuralODEProcessor classes`. El entrenador aprende la ecuación a partir de un camino.
- Los pasos E26.1 a E26.9 se desarrollaron y probaron juntos. Este commit lleva también el cambio del motor de E26.8 y E26.9 (fórmulas para PINN y operadores).
- **Commit:** `[E26.1] …`, con push de `v2`
- **Siguiente:** E26.2

### [E26.2] CDE neuronal · 12.12.2026
- **Agente:** Claude.
- Una ecuación guiada por un camino de control: el estado crece con cada cambio del control.
- Las fábricas que devuelven una función de Java (`neuralVectorField`, `quadraticHamiltonian`…) dan `null` por REST, como cualquier lambda; se usan dentro de `params` con `class`.
- **Commit:** `[E26.2] …`, con push de `v2`
- **Siguiente:** E26.3

### [E26.3] Red hamiltoniana · 12.12.2026
- **Agente:** Claude.
- Un muelle: la energía casi no cambia mientras oscila. También con la energía dada por una red pequeña.
- Los mismos números que Java directo.
- **Commit:** `[E26.3] …`, con push de `v2`
- **Siguiente:** E26.4

### [E26.4] Red lagrangiana · 12.12.2026
- **Agente:** Claude.
- El mismo muelle, desde su posición y su velocidad.
- Los mismos números que Java directo.
- **Commit:** `[E26.4] …`, con push de `v2`
- **Siguiente:** E26.5

### [E26.5] Red simpléctica · 12.12.2026
- **Agente:** Claude.
- Pasos que conservan el área en el espacio de fases: `symplecticError` es casi 0.
- Los mismos números que Java directo.
- **Commit:** `[E26.5] …`, con push de `v2`
- **Siguiente:** E26.6

### [E26.6] DeepONet · 12.12.2026
- **Agente:** Claude.
- Un operador: con muestras de una función y un punto da un valor; `fit` aprende de ejemplos. También con pesos al azar.
- Los mismos números que Java directo.
- **Commit:** `[E26.6] …`, con push de `v2`
- **Siguiente:** E26.7

### [E26.7] FNO · 12.12.2026
- **Agente:** Claude.
- Trabaja sobre las frecuencias de la señal; `fit` aprende a duplicarla. También con pesos al azar.
- Los mismos números que Java directo.
- **Commit:** `[E26.7] …`, con push de `v2`
- **Siguiente:** E26.8

### [E26.8] PINN · 12.12.2026
- **Agente:** Claude.
- La ecuación llega como fórmula RPN (DA-012): en `dynamics`, x0 es el tiempo y x1 el estado; en `solution`, x0 es el tiempo y x1, x2… los parámetros. Las fórmulas no tienen `exp`, así que el ejemplo busca un polinomio: `train` encuentra y ≈ 1 − 0,95 t + 0,31 t² con y(0) = 1 para dy/dt = −y.
- El motor (`JsonToJava`, `TypeText`) acepta ahora esas fórmulas; `PhysicsResidualProcessor` ya se puede ejecutar. Solo `DeepEquilibriumProcessor` sigue esperando su fórmula (E31.13); el ejemplo del error 409 lo usa a él.
- **Commit:** `[E26.8] …`, con push de `v2`
- **Siguiente:** E26.9

### [E26.9] Operadores · 12.12.2026
- **Agente:** Claude.
- Operador por puntos (un peso y un sesgo por punto, con núcleo o al azar). Operador informado por la física: el operador es una fórmula RPN sobre la lista (`x 2 *`), comprobada contra dy/dt = −y.
- Ejemplo para el IDE: `PhysicsExample` (Run File). Las 10 demos de E26 funcionan.
- **Pruebas:** 1331 en verde y 39 de integración contra el servidor empaquetado; log limpio. 346 ejemplos en Swagger.
- **Commit:** `[E26.9] …`, con push de `v2`
- **Siguiente:** E27.1

### [E27.1] Neurona LIF · 12.12.2026
- **Agente:** Claude.
- Una neurona que pierde carga y dispara al llegar a 1: con 0,5 en cada paso dispara en el tercero. Con ganancia 2 dispara un paso sí y otro no, porque descansa 1 paso tras cada impulso.
- Los pasos E27.1 a E27.6 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E27.1] …`, con push de `v2`
- **Siguiente:** E27.2

### [E27.2] Red de impulsos · 12.12.2026
- **Agente:** Claude.
- 2 neuronas; `fitReadout` aprende cuál dispara más y `predict` da la clase. Otro ejemplo añade conexiones entre las neuronas y descanso tras cada impulso.
- Los mismos números que Java directo.
- **Commit:** `[E27.2] …`, con push de `v2`
- **Siguiente:** E27.3

### [E27.3] Izhikevich · 12.12.2026
- **Agente:** Claude.
- El modelo de Izhikevich: el potencial sube desde −65 hasta que dispara en el quinto paso; también con otro potencial de partida.
- Los mismos números que Java directo.
- **Commit:** `[E27.3] …`, con push de `v2`
- **Siguiente:** E27.4

### [E27.4] STDP · 12.12.2026
- **Agente:** Claude.
- Un impulso antes de la respuesta refuerza la conexión; uno después la debilita.
- Los mismos números que Java directo.
- **Commit:** `[E27.4] …`, con push de `v2`
- **Siguiente:** E27.5

### [E27.5] Gradiente sustituto · 12.12.2026
- **Agente:** Claude.
- Un impulso no tiene pendiente, así que el entrenamiento usa una suave, máxima en el umbral.
- Los mismos números que Java directo.
- **Commit:** `[E27.5] …`, con push de `v2`
- **Siguiente:** E27.6

### [E27.6] Máquina de estado líquido · 12.12.2026
- **Agente:** Claude.
- Un conjunto de neuronas de impulsos; solo se entrena la lectura (regresión ridge).
- Ejemplo para el IDE: `SpikingExample` (Run File). Las 6 demos de E27 funcionan.
- **Pruebas:** 1331 en verde y 39 de integración contra el servidor empaquetado; log limpio. 355 ejemplos en Swagger.
- **Commit:** `[E27.6] …`, con push de `v2`
- **Siguiente:** E28.1

### [E28.1] Red siamesa · 14.12.2026
- **Agente:** Claude.
- Dos entradas por la misma red: las parecidas dan una similitud cercana a 1. `updateParameters` cambia sus pesos.
- Los pasos E28.1 a E28.9 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E28.1] …`, con push de `v2`
- **Siguiente:** E28.2

### [E28.2] Red de tripletes · 14.12.2026
- **Agente:** Claude.
- Un ancla, una entrada parecida y otra distinta: el error es 0 cuando quedan bastante separadas.
- Los mismos números que Java directo.
- **Commit:** `[E28.2] …`, con push de `v2`
- **Siguiente:** E28.3

### [E28.3] Red de relaciones · 14.12.2026
- **Agente:** Claude.
- Compara cada par de objetos y suma lo que encuentra.
- Los mismos números que Java directo.
- **Commit:** `[E28.3] …`, con push de `v2`
- **Siguiente:** E28.4

### [E28.4] Red de cápsulas · 14.12.2026
- **Agente:** Claude.
- Grupos de neuronas (cápsulas) que se ponen de acuerdo por enrutado; `predict` da la longitud de cada cápsula de salida.
- Los mismos números que Java directo.
- **Commit:** `[E28.4] …`, con push de `v2`
- **Siguiente:** E28.5

### [E28.5] Red de módulos · 14.12.2026
- **Agente:** Claude.
- Módulos pequeños unidos como un grafo: x y −x, se queda el positivo y suma: |x|. Las fábricas `affine`, `relu`, `tanh` y `sum` son acciones; dan `null` porque devuelven una función.
- Los mismos números que Java directo.
- **Commit:** `[E28.5] …`, con push de `v2`
- **Siguiente:** E28.6

### [E28.6] Hiperred · 14.12.2026
- **Agente:** Claude.
- Una red que escribe los pesos de otra red a partir de un contexto.
- Los mismos números que Java directo.
- **Commit:** `[E28.6] …`, con push de `v2`
- **Siguiente:** E28.7

### [E28.7] Meta-aprendizaje · 14.12.2026
- **Agente:** Claude.
- Se adapta en pocos pasos a una tarea nueva con 2 ejemplos (y = 2x) y responde para x = 3.
- Los mismos números que Java directo.
- **Commit:** `[E28.7] …`, con push de `v2`
- **Siguiente:** E28.8

### [E28.8] Red generada por NAS · 14.12.2026
- **Agente:** Claude.
- Prueba capas ocultas de 1, 2 y 4 neuronas y se queda con la mejor.
- Los mismos números que Java directo.
- **Commit:** `[E28.8] …`, con push de `v2`
- **Siguiente:** E28.9

### [E28.9] KAN · 14.12.2026
- **Agente:** Claude.
- Una suma de curvas, una por entrada: 2 + 3² = 11. El entrenador encuentra la curva x² con 4 puntos.
- Ejemplo para el IDE: `CompareExample` (Run File). Las 9 demos de E28 funcionan.
- **Pruebas:** 1331 en verde y 39 de integración contra el servidor empaquetado; log limpio. 365 ejemplos en Swagger.
- **Commit:** `[E28.9] …`, con push de `v2`
- **Siguiente:** E29.1

### [E29.1] Fusión multimodal · 14.12.2026
- **Agente:** Claude.
- Dos tipos de datos (por ejemplo imagen y texto) fusionados en una señal.
- Los pasos E29.1 a E29.12 se desarrollaron y probaron juntos, sin cambiar el motor.
- **Commit:** `[E29.1] …`, con push de `v2`
- **Siguiente:** E29.2

### [E29.2] Transformer multimodal · 14.12.2026
- **Agente:** Claude.
- La misma fusión y después un bloque Transformer.
- Los mismos números que Java directo.
- **Commit:** `[E29.2] …`, con push de `v2`
- **Siguiente:** E29.3

### [E29.3] Visión y lenguaje · 14.12.2026
- **Agente:** Claude.
- Una imagen y un texto que dicen casi lo mismo: similitud cercana a 1.
- Los mismos números que Java directo.
- **Commit:** `[E29.3] …`, con push de `v2`
- **Siguiente:** E29.4

### [E29.4] Transformer de visión y lenguaje · 14.12.2026
- **Agente:** Claude.
- La alineación de imagen y texto y después un Transformer; los que no tienen relación dan 0.
- Los mismos números que Java directo.
- **Commit:** `[E29.4] …`, con push de `v2`
- **Siguiente:** E29.5

### [E29.5] Visión y lenguaje por contraste · 14.12.2026
- **Agente:** Claude.
- Pares de imagen y texto: el error es pequeño cuando cada imagen encaja con su propio texto.
- Los mismos números que Java directo.
- **Commit:** `[E29.5] …`, con push de `v2`
- **Siguiente:** E29.6

### [E29.6] Estilo CLIP · 14.12.2026
- **Agente:** Claude.
- Como CLIP: un codificador para imágenes, otro para textos y un espacio común.
- Los mismos números que Java directo.
- **Commit:** `[E29.6] …`, con push de `v2`
- **Siguiente:** E29.7

### [E29.7] Imagen a texto · 14.12.2026
- **Agente:** Claude.
- Lee una imagen y el principio de un texto, y continúa el texto. También con los valores que trae MerLabCore (`defaults`).
- Los mismos números que Java directo.
- **Commit:** `[E29.7] …`, con push de `v2`
- **Siguiente:** E29.8

### [E29.8] Audio y lenguaje · 14.12.2026
- **Agente:** Claude.
- La misma alineación para un sonido y un texto.
- Los mismos números que Java directo.
- **Commit:** `[E29.8] …`, con push de `v2`
- **Siguiente:** E29.9

### [E29.9] Voz y lenguaje · 14.12.2026
- **Agente:** Claude.
- Primero se suavizan los fragmentos de voz; después se comparan con un texto del mismo tamaño.
- Los mismos números que Java directo.
- **Commit:** `[E29.9] …`, con push de `v2`
- **Siguiente:** E29.10

### [E29.10] Vídeo y lenguaje · 14.12.2026
- **Agente:** Claude.
- Un vídeo es una lista de fotogramas: su media se compara con un texto.
- Los mismos números que Java directo.
- **Commit:** `[E29.10] …`, con push de `v2`
- **Siguiente:** E29.11

### [E29.11] Frontera con un LLM · 14.12.2026
- **Agente:** Claude.
- Solo prepara el contexto y el prompt para un modelo de lenguaje; no llama a ninguno, así que es compatible con DA-013 (el PC no ejecuta LLM).
- Los mismos números que Java directo.
- **Commit:** `[E29.11] …`, con push de `v2`
- **Siguiente:** E29.12

### [E29.12] Mezcla de expertos multimodal · 14.12.2026
- **Agente:** Claude.
- Una mezcla de expertos por tipo de datos; solo responde el tipo más fuerte.
- Ejemplo para el IDE: `MultimodalExample` (Run File). Las 12 demos de E29 funcionan.
- **Pruebas:** 1331 en verde y 39 de integración contra el servidor empaquetado; log limpio. 379 ejemplos en Swagger.
- **Commit:** `[E29.12] …`, con push de `v2`
- **Siguiente:** E30.1

### [E30.1] Modelo fundacional · 14.12.2026
- **Agente:** Claude.
- Un modelo de lenguaje detrás de una sola puerta; aquí el pequeño de MerLabCore, que aprende de un texto. `load` acepta `memory:` o un archivo de la carpeta.
- Motor: `load` de `FoundationModelProcessor` sigue la regla de DA-013 punto 5. Los pasos E30.1 a E30.8 se desarrollaron y probaron juntos.
- **Commit:** `[E30.1] …`, con push de `v2`
- **Siguiente:** E30.2

### [E30.2] RAG · 14.12.2026
- **Agente:** Claude.
- Busca el documento más cercano y responde a partir de él. Decisión del usuario «Cargar al crear» (DA-013 punto 8): el modelo escrito en `params` acepta `load` y el motor lo carga al crearlo. Prueba nueva: `memory:`, un archivo de la carpeta y una ruta de fuera.
- Este cambio del motor entró en el commit de E30.1.
- **Commit:** `[E30.2] …`, con push de `v2`
- **Siguiente:** E30.3

### [E30.3] Modelo multimodal grande · 14.12.2026
- **Agente:** Claude.
- Junta varios tipos de datos y escribe la petición para un modelo grande; no llama a ninguno. También con `defaults`.
- Los mismos números que Java directo.
- **Commit:** `[E30.3] …`, con push de `v2`
- **Siguiente:** E30.4

### [E30.4] Visión, lenguaje y acción · 14.12.2026
- **Agente:** Claude.
- Ve una imagen, lee una orden y elige una acción.
- Los mismos números que Java directo.
- **Commit:** `[E30.4] …`, con push de `v2`
- **Siguiente:** E30.5

### [E30.5] Agente con cuerpo · 14.12.2026
- **Agente:** Claude.
- Elige una acción por lo que ve e imagina el estado siguiente, paso a paso.
- Los mismos números que Java directo.
- **Commit:** `[E30.5] …`, con push de `v2`
- **Siguiente:** E30.6

### [E30.6] Modelo del mundo · 14.12.2026
- **Agente:** Claude.
- Imagina el estado siguiente a partir del estado y de una acción, y un camino entero de acciones.
- Los mismos números que Java directo.
- **Commit:** `[E30.6] …`, con push de `v2`
- **Siguiente:** E30.7

### [E30.7] Modelo del mundo neuronal · 14.12.2026
- **Agente:** Claude.
- Lo mismo con una capa oculta de neuronas.
- Los mismos números que Java directo.
- **Commit:** `[E30.7] …`, con push de `v2`
- **Siguiente:** E30.8

### [E30.8] Modelo del mundo multimodal · 14.12.2026
- **Agente:** Claude.
- El estado sale de dos tipos de observación fusionados.
- Ejemplo para el IDE: `WorldExample` (Run File). Las 8 demos de E30 funcionan.
- **Pruebas:** 1332 en verde y 39 de integración contra el servidor empaquetado; log limpio. 388 ejemplos en Swagger.
- **Commit:** `[E30.8] …`, con push de `v2`
- **Siguiente:** E31.1

### [E31.1] Autómatas celulares neuronales · 14.12.2026
- **Agente:** Claude.
- Cada celda mira a sus vecinas: un 1 solo se extiende a los dos lados.
- Los pasos E31.1 a E31.13 se desarrollaron y probaron juntos; el cambio del motor de E31.13 entró en este commit.
- **Commit:** `[E31.1] …`, con push de `v2`
- **Siguiente:** E31.2

### [E31.2] Representación implícita · 14.12.2026
- **Agente:** Claude.
- Una señal guardada como una red pequeña: se le da una posición y devuelve el valor.
- Los mismos números que Java directo.
- **Commit:** `[E31.2] …`, con push de `v2`
- **Siguiente:** E31.3

### [E31.3] NeRF · 14.12.2026
- **Agente:** Claude.
- Cada punto del espacio tiene una densidad y un color; un rayo los suma. Los puntos son de 3 dimensiones.
- Los mismos números que Java directo.
- **Commit:** `[E31.3] …`, con push de `v2`
- **Siguiente:** E31.4

### [E31.4] Representación gaussiana · 14.12.2026
- **Agente:** Claude.
- La escena como manchas de color suaves: una roja en 0,0,0 y una azul en 1,1,1.
- Los mismos números que Java directo.
- **Commit:** `[E31.4] …`, con push de `v2`
- **Siguiente:** E31.5

### [E31.5] Campo neuronal · 14.12.2026
- **Agente:** Claude.
- Un campo hecho de ondas: su valor en un punto y lo rápido que cambia allí.
- Los mismos números que Java directo.
- **Commit:** `[E31.5] …`, con push de `v2`
- **Siguiente:** E31.6

### [E31.6] Red líquida · 14.12.2026
- **Agente:** Claude.
- Dos neuronas que reaccionan cada una a su ritmo; la segunda es más lenta.
- Los mismos números que Java directo.
- **Commit:** `[E31.6] …`, con push de `v2`
- **Siguiente:** E31.7

### [E31.7] Red LTC · 14.12.2026
- **Agente:** Claude.
- Lo mismo avanzando en pasos de tiempo de 0,1.
- Los mismos números que Java directo.
- **Commit:** `[E31.7] …`, con push de `v2`
- **Siguiente:** E31.8

### [E31.8] EDO neuronal líquida · 14.12.2026
- **Agente:** Claude.
- Lo mismo como ecuación resuelta con RK4, 4 pasos pequeños por entrada.
- Los mismos números que Java directo.
- **Commit:** `[E31.8] …`, con push de `v2`
- **Siguiente:** E31.9

### [E31.9] Razonamiento algorítmico · 14.12.2026
- **Agente:** Claude.
- Una red que hace un paso de un algoritmo cada vez: aquí recuerda el último valor.
- Los mismos números que Java directo.
- **Commit:** `[E31.9] …`, con push de `v2`
- **Siguiente:** E31.10

### [E31.10] Red neurosimbólica · 14.12.2026
- **Agente:** Claude.
- Una red más una regla: si el rasgo 1 llega a 0,5, la clase 1 recibe un impulso.
- Los mismos números que Java directo.
- **Commit:** `[E31.10] …`, con push de `v2`
- **Siguiente:** E31.11

### [E31.11] Razonamiento neuronal simbólico · 14.12.2026
- **Agente:** Claude.
- La red ve los hechos 0 y 1; la regla «0 y 1 dan 2» hace verdadero el hecho 2.
- Los mismos números que Java directo.
- **Commit:** `[E31.11] …`, con push de `v2`
- **Siguiente:** E31.12

### [E31.12] Programa diferenciable · 14.12.2026
- **Agente:** Claude.
- Un programa pequeño, tanh(a·b + 1), con su gradiente exacto.
- Los mismos números que Java directo.
- **Commit:** `[E31.12] …`, con push de `v2`
- **Siguiente:** E31.13

### [E31.13] Equilibrio profundo · 14.12.2026
- **Agente:** Claude.
- Motor (DA-012): la función de equilibrio es una fórmula RPN que da una lista; `x0, x1, …` son el estado y después la entrada. Repite estado = 0,5·estado + entrada hasta que no cambia: acaba en 2 veces la entrada. Prueba nueva con fórmula buena y mala.
- Ya ninguna clase espera fórmula. El ejemplo 409 de Swagger usa ahora un componente (`Signal`). Ejemplo para el IDE: `FrontierExample` (Run File). Las 13 demos de E31 funcionan.
- **Pruebas:** 1333 en verde y 39 de integración contra el servidor empaquetado; log limpio. 401 ejemplos en Swagger.
- **Commit:** `[E31.13] …`, con push de `v2`
- **Siguiente:** E32.1

### [E32.1] Demos que el catálogo no lista · 14.12.2026
- **Agente:** Claude.
- `ExtraDemos`: el servidor ofrece 6 demos con `main()` que el catálogo de MerLabCore no lista: `LLMExampleDemo`, `LLMExampleDemo2`, `DataSetPersistence`, `DataSetPersistence2`; solo en el IDE `LLMExampleDemo3` (llama.cpp apagado) y `LogRegSimpleAlternative` (ventana). Se ejecutan como las demás: consola y gráfico.
- Catálogo: 744 entradas, 302 demos, 273 en la lista. `.gitignore`: `out/`, que escribe `DataSetPersistence2`. Los cambios de E32.1 a E32.5 entraron en este commit.
- **Commit:** `[E32.1] …`, con push de `v2`
- **Siguiente:** E32.2

### [E32.2] Informe de todas las demos · 14.12.2026
- **Agente:** Claude.
- Todas las demos, una tras otra como jobs (`DemosIT`): 260 de 273 terminan, 24 con gráfico. 11 necesitan la base de datos de MerLabCore, `RealDataHTTP` un servidor de datos en `localhost:4567` y `TestDLL` la DLL nativa. Informe en `ACOMODO_MERLABCORE.md`.
- **Commit:** `[E32.2] …`, con push de `v2`
- **Siguiente:** E32.3

### [E32.4] Ejecución a la vez · 14.12.2026
- **Agente:** Claude.
- `AlgorithmRunIT.examplesAtTheSameTime`: los 401 ejemplos de Swagger en 8 hilos dan los mismos números que Java directo; todos los algoritmos aguantan peticiones simultáneas. `DemosIT.demosAtTheSameTime`: las demos van en fila y todas terminan.
- **Commit:** `[E32.4] …`, con push de `v2`
- **Siguiente:** E32.3

### [E32.5] Ejemplos main() por familia · 14.12.2026
- **Agente:** Claude.
- Los 31 ejemplos `main()` del módulo `stackflow-adapter-merlabcore` (Test Packages) se ejecutan sin argumentos. **Pruebas:** 1333 en verde y 41 de integración contra el servidor empaquetado; log limpio. E32.3 espera la respuesta del usuario.
- **Commit:** `[E32.5] …`, con push de `v2`
- **Siguiente:** E32.3

### [E32.3] Demos con base de datos · 14.12.2026
- **Agente:** Claude.
- Decisión del usuario «Pongo la base»: MariaDB `test`, tabla `house_prices` y `config/local-db.properties` en `stackflow-host-quarkus` (ignorado por Git; Claude no lo lee). Terminan 270 de 273 demos; quedan `DataSetPersistence` (conexión escrita en MerLabCore), `RealDataHTTP` (sin servidor de datos) y `TestDLL` (llama.cpp apagado).
- `DemosIT` espera las 10 de base de datos como fallidas solo donde falta el archivo; dos pruebas usan ahora `TestDLL` como demo que falla. Los cambios de E32.3 y E32.6 entraron en este commit.
- **Commit:** `[E32.3] …`, con push de `v2`
- **Siguiente:** E32.6

### [E32.6] Cobertura final · 14.12.2026
- **Agente:** Claude.
- `MerLabCoreCoverageTest.everythingCanBeUsed`: cada clase pública está en el catálogo (un resultado `record` llega como JSON), los 333 algoritmos se ejecutan, las 41 operaciones están y las 302 demos (296 de MerLabCore y 6 que no lista) están en el servidor o en el IDE.
- **Pruebas:** 1334 en verde y 41 de integración contra el servidor empaquetado; log limpio. **Grupo E terminado.**
- **Commit:** `[E32.6] …`, con push de `v2`
- **Siguiente:** F1.1

### [F1.1] StoredFiles y StoredFileDaoBean · 14.12.2026
- **Agente:** Claude.
- Entidad `StoredFiles` (tabla `stored_files` de C1.5) y `StoredFileDao`/`StoredFileDaoBean`: buscar, listar por dueño, contar por SHA-256, guardar (lee `createdAt` de la base), borrar y dejar sin dueño. `UserServiceBean.deleteUser` deja los archivos sin dueño, como las señales.
- **Pruebas:** `StoredFileDaoTest` (2, contra MariaDB) y `UserServiceBeanTest`; 1336 en verde.
- **Commit:** `[F1.1] …`, con push de `v2`
- **Siguiente:** F1.2

### [F1.2] FileStorageServiceBean · 14.12.2026
- **Agente:** Claude.
- `FileStorageService`/`FileStorageServiceBean` (`storage/file`) y el registro de dominio `StoredFile`: los bytes van a `stackflow.storage.dir/ab/<sha256>` (el nombre del archivo nunca es una ruta), se calcula el SHA-256 mientras llegan, `stackflow.storage.maxBytes` (100 MiB) corta los archivos grandes y borra lo escrito, y los bytes se borran con la última fila que los usa. Claves nuevas en `ConfigKeys` y en `stackflow.local.properties.example`.
- **Pruebas:** `FileStorageServiceBeanTest` (7, Mockito en `stackflow-storage`).
- **Commit:** `[F1.2] …`, con push de `v2`
- **Siguiente:** F1.3

### [F1.3] FileResource · 14.12.2026
- **Agente:** Claude.
- `FileResource`: `POST /files` (multipart, parte `file`), `GET /files`, `GET /files/{id}`, `GET /files/{id}/content` y `DELETE /files/{id}`. Cada usuario ve solo sus archivos; un ADMIN ve todos; el archivo de otro da 404. Quarkus REST no admite `EntityPart` de Jakarta REST 3.1, así que `MultipartReader` (Java puro) lee la parte mientras llega, sin guardarla en memoria. `quarkus.http.limits.max-body-size=101M`. Ejemplos en `FileExamples`.
- **Pruebas:** `FileResourceTest` (3, con un WAV y un PNG, contra MariaDB) y `MultipartReaderTest` (3); 1349 en verde y 41 de integración; log limpio.
- **Commit:** `[F1.3] …`, con push de `v2`
- **Siguiente:** F2.1

### [F2.1] Señales y datos de señal · 14.12.2026
- **Agente:** Claude.
- `Signals` gana proyecto, descripción y `createdAt`; `SignalDao` gana buscar, listar (todas o por usuario), cambiar, borrar (con sus datos) y `values(id, offset, limit)`: lee solo las filas de `signal_data` (65536 valores cada una) que tienen la página, por sus ids, y las suelta de memoria.
- **Pruebas:** `SignalDaoTest` (2, contra MariaDB; una página cruza dos filas); 1351 en verde. `unit` y `sampleRate` siguen en `meta_json`, como en E5.15.
- **Commit:** `[F2.1] …`, con push de `v2`
- **Siguiente:** F2.2

### [F2.2] Grupos y datasets · 14.12.2026
- **Agente:** Claude.
- Decisión del usuario «Tabla nueva»: `V013__datasets.sql` añade a `datasets` dueño, columnas, filas, formato y origen, y crea `dataset_data` (bloques de filas enteras, DOUBLE_LE, unos 65536 valores por bloque). Entidades `Datasets`, `DatasetData`, `SignalGroups`; `DatasetDao` (guardar con filas, leer una página de filas por bloques) y `SignalGroupDao`. Al borrar una señal, los grupos la pierden; al borrar un usuario, sus datasets quedan sin dueño y sus grupos se borran (un grupo necesita dueño; sus señales quedan).
- **Pruebas:** `DatasetDaoTest` (2, contra MariaDB; una página cruza dos bloques) y `UserServiceBeanTest`; 1353 en verde.
- **Commit:** `[F2.2] …`, con push de `v2`
- **Siguiente:** F2.3

### [F2.3] DataManager y ResourceManager · 14.12.2026
- **Agente:** Claude.
- `DataManagerService`/`DataManagerServiceBean` (`storage/data`): `load` de `signal:<id>` (SIGNAL), `dataset:<id>` (DATASET: las columnas marcadas como objetivo, o la última, van a `targets`) y `file:<id>` (TEXT para texto, IMAGE como data URL; otro tipo pide importarlo antes), solo para el dueño o un ADMIN; `save` de SIGNAL/VECTOR como señal y DATASET como dataset (`x0…`, `y0…`). `ResourceManagerBean` (`runtime`, puerto `MemoryBudget`): `stackflow.data.maxLoadBytes` (256 MiB) para una carga y para todas a la vez; lo más grande se lee por páginas. `ConfigKeys` pasa a `Map.ofEntries` (11 valores).
- **Pruebas:** `ResourceManagerBeanTest` (2) y `DataManagerTest` (2, contra MariaDB); 1357 en verde.
- **Commit:** `[F2.3] …`, con push de `v2`
- **Siguiente:** F2.4

### [F2.4] Recursos de señales, grupos y datasets · 14.12.2026
- **Agente:** Claude.
- `DataService`/`DataServiceBean` (`application/data`): el dueño o un ADMIN ven y cambian; para otro usuario no existen (404). `SignalResource` (CRUD sin valores; `unit` y `sampleRate` en meta; `GET /signals/{id}/data` por páginas), `SignalGroupResource` (CRUD; `PUT`/`DELETE /signal-groups/{id}/signals/{signalId}`) y `DatasetResource` (listar, ver, renombrar, borrar; `GET /datasets/{id}/data` por páginas, nuevo `DatasetRowsPageDTO` y `ApiPaths.Datasets.DATA`). No hay `POST /datasets`: llegan por importación, BD externa o job. Ejemplos en `DataExamples`.
- **Pruebas:** `DataResourceTest` (3, contra MariaDB); 1360 en verde y 41 de integración; log limpio. **F2 terminado.**
- **Commit:** `[F2.4] …`, con push de `v2`
- **Siguiente:** F3.1

### [F3.1] FileImporter y WavImporter · 14.12.2026
- **Agente:** Claude.
- `storage/importer`: `ImportFormat`, `FileImporter` (`supports`, `options`, `read(content, target, options)`; el destino SIGNAL o DATASET va aparte porque `ImportDTO` lo decide por el endpoint), `ImportOptions` (opción desconocida: 400) y `WavImporter` (`javax.sound.sampled`: un canal, `channel` 0 por defecto, valores de -1 a 1; PCM de 8, 16, 24 y 32 bits y float de 32; `sampleRate`, `channels`, `channel` y `bitsPerSample` en meta).
- **Pruebas:** `WavImporterTest` (4: mono, estéreo, 8 bits, bytes que no son WAV).
- **Commit:** `[F3.1] …`, con push de `v2`
- **Siguiente:** F3.2

### [F3.2] CsvImporter y JsonImporter · 14.12.2026
- **Agente:** Claude.
- En Java puro (leer un archivo no es un algoritmo de MerLabCore, así que no hace falta `MerLabCorePort`). `CsvImporter`: cabecera obligatoria, `delimiter` (`,` por defecto; `tab`), valores entre comillas, BOM; `columns` elige las columnas (la única de una señal). `JsonImporter`: lista de números o `{values,…}` como señal; lista de objetos o `{columns, rows}` como tabla; `{inputs, targets}` como dataset del stack. `Table` convierte una tabla en SIGNAL o DATASET (nombres en meta `columns`; `targets` vacío).
- **Pruebas:** `CsvJsonImporterTest` (4).
- **Commit:** `[F3.2] …`, con push de `v2`
- **Siguiente:** F3.3

### [F3.3] OhlcvImporter · 14.12.2026
- **Agente:** Claude.
- `OhlcvImporter`: CSV de velas → dataset `time, open, high, low, close` (+ `volume` si está), nombres en cualquier caso y orden. La hora pasa a milisegundos desde 1970 (UTC): ISO-8601 con o sin zona, fecha, `yyyy-MM-dd HH:mm[:ss]`, segundos o milisegundos. Opciones `delimiter` y `timeColumn`. Una señal por columna la crea la importación (F3.6). `CsvImporter.RawCsv` lee las celdas como texto para los dos.
- **Pruebas:** `OhlcvImporterTest` (3).
- **Commit:** `[F3.3] …`, con push de `v2`
- **Siguiente:** F3.4

### [F3.4] Spike: HDF5 e imágenes · 14.12.2026
- **Agente:** Claude.
- `HDF5DataLoader` de MerLabCore (jhdf 0.9.4) lee dos tablas `double[][]` y devuelve un `DataSet`: se usará vía `MerLabCorePort`. MerLabCore no tiene lector de imágenes (solo `ImageTextEncoderDecoderProcessor`, que no lee archivos): se usará `javax.imageio`. Decisión aprobada y anotada como DA-014.
- **Decisión:** «ROGER propuesta».
- **Commit:** `[F3.4] …`, con push de `v2`
- **Siguiente:** F3.5

### [F3.5] Hdf5Importer e ImageImporter · 14.12.2026
- **Agente:** Claude.
- `MerLabCorePort.loadHdf5(file, inputs, targets)` (método por defecto: «no se puede» en otros motores); `MerLabCoreAdapter` lo hace con `HDF5DataLoader`, y un fallo da 422. `Hdf5Importer` copia el archivo a un temporal (el loader lee una ruta) y lo borra; opciones `inputs`, `targets`, `column`. `ImageImporter` (`javax.imageio`): señal de 0 a 1 fila a fila, `width`/`height` en meta, `channel` gray/red/green/blue.
- **Pruebas:** `Hdf5ImageImporterTest` (2) y `LoadHdf5Test` (el `house_prices.h5` de muestra: 10 filas).
- **Commit:** `[F3.5] …`, con push de `v2`
- **Siguiente:** F3.6

### [F3.6] Importar y exportar por REST · 14.12.2026
- **Agente:** Claude.
- `DataImportService`/`Bean` (application): formato válido para el destino, archivo del usuario (otro: 404), opciones conocidas; nombre = opción `name` o el del archivo; meta `format`, `origin` IMPORT, `fileId`; `projectId` solo para señales. `DataImportJobHandler` (`DATA_IMPORT`, carril PARALLEL, con los derechos de quien lo crea). `DataImports` (adapter): 201 al momento o 202 con job desde `stackflow.data.importJobBytes` (16 MiB). `POST /signals/import`, `POST /datasets/import`, `GET /datasets/{id}/export?format=CSV|JSON` (descarga por páginas, se puede volver a importar). Un dataset importado guarda los nombres de sus columnas, su formato y su origen.
- **Pruebas:** `DataImportTest` (3: WAV, CSV con exportación CSV/JSON y vuelta, OHLCV grande por job); 1377 en verde y 41 de integración; log limpio. **F3 terminado.**
- **Commit:** `[F3.6] …`, con push de `v2`
- **Siguiente:** F4.1

### [F4.1] SecretCipher · 14.12.2026
- **Agente:** Claude.
- `security/SecretCipher`: AES-256-GCM en Java puro; clave = SHA-256 de un texto de al menos 32 caracteres (`stackflow.dbconnections.secret`); nonce aleatorio de 12 bytes por texto; resultado `v1:` + Base64(nonce, cifrado, tag). Un texto cambiado u otra clave dan error, nunca una contraseña equivocada.
- **Pruebas:** `SecretCipherTest` (2).
- **Commit:** `[F4.1] …`, con push de `v2`
- **Siguiente:** F4.2

### [F4.2] Conexiones a BD externas · 14.12.2026
- **Agente:** Claude.
- `V014` (columna `password_encrypted` a 512). `DbConnections` (la columna `user` se lee como `login`; `toString` sin contraseña), `DbConnectionDao`/`Bean`; al borrar un usuario se borran sus conexiones. `DbConnectionServiceBean` (application, ahora depende de `stackflow-security`): MARIADB/POSTGRESQL, host y base comprobados para que no cambien la URL JDBC, contraseña cifrada con `SecretCipher` (`stackflow.dbconnections.secret`; sin ella, 409); `PUT` sin contraseña conserva la guardada. `DbConnectionResource`: CRUD, nunca devuelve la contraseña (`passwordSet`). Driver `org.postgresql:postgresql` en el host.
- **Pruebas:** `DbConnectionResourceTest` (2, con la MariaDB de las pruebas como conexión externa); 1381 en verde.
- **Commit:** `[F4.2] …`, con push de `v2`
- **Siguiente:** F4.3

### [F4.3] Probar una conexión · 14.12.2026
- **Agente:** Claude.
- `POST /db-connections/{id}/test`: abre la conexión una vez (solo lectura, 5 s como máximo, el driver se carga por nombre: MariaDB o PostgreSQL) y responde 200 con `success`, `message`, `latencyMs` y `serverVersion`. Un fallo también es 200, con el mensaje de la base sin la contraseña (se sustituye por `***` si el driver la repitiera).
- **Pruebas:** `DbConnectionResourceTest.aTestSaysWhetherTheDatabaseAnswers` (MariaDB de las pruebas: conecta; contraseña mala: «Access denied» sin la contraseña; PostgreSQL en el puerto 1: rechazada).
- **Commit:** `[F4.3] …`, con push de `v2`
- **Siguiente:** F4.4

### [F4.4] Importar por consulta · 14.12.2026
- **Agente:** Claude.
- `QueryImportService`/`Bean`: solo `SELECT` o `WITH`; la consulta corre en una conexión de solo lectura sin auto-commit (y se hace rollback), 600 s como máximo, `maxRows`, filas por chunks de 1000 (`fetchSize`), cancelable entre chunks. Números, booleanos (1/0), fechas y horas (ms desde 1970, UTC), NULL (NaN); un texto que no es número para el job con 422. Dataset con los nombres de las columnas, origen `DB`, formato `SQL`. `DataImportJobHandler` acepta también `connectionId`, `query`, `datasetName`, `maxRows`. `POST /db-connections/{id}/import` responde 202 con el job.
- **Pruebas:** `DbConnectionResourceTest.theRowsOfAQueryBecomeADataset` (2 filas, `maxRows` 1, texto → FAILED, `DELETE` → 400, otro usuario → 404); 1383 en verde y 41 de integración; log limpio. **F4 terminado.**
- **Commit:** `[F4.4] …`, con push de `v2`
- **Siguiente:** G1.1

### [F.DoD] Cargar datos guardados en el stack · 14.12.2026
- **Agente:** Claude.
- Nuevo puerto `StoredData.load(username, ref)`; `DataManagerService` lo cumple (siempre los datos del propio usuario, también para un ADMIN). `RPNStackServiceBean` ya no rechaza referencias: `signal:`, `dataset:` y `file:` se sustituyen por sus valores en `evaluate`, `execute` y `push` (con su propio tipo: un vector guardado vuelve como señal). Una referencia desconocida o de otro usuario da 404 (antes 409); `StackExamples.ERROR_REFERENCE` y `StackResource` al día.
- **Pruebas:** `RPNStackServiceBeanTest.storedDataIsLoadedBeforeTheCalculation`, `DataResourceTest` (`mean` de `signal:<id>` por REST; otro usuario 404), `StackResourceTest`; 1384 en verde y 41 de integración. **Grupo F terminado.**
- **Commit:** `[F.DoD] …`, con push de `v2`
- **Siguiente:** G1.1

### [GSM] Plan del flujo de trabajo · 15.12.2026
- **Agente:** Claude.
- Solo documentos, sin código. Decisión DA-015 y grupo GSM en el ROADMAP y en el TRACKING: 9 milestones, 32 micropasos. Sustituye a G1, G2 y G4; G3 y G5 quedan después. GSM1.1 confirma los formatos antes de programar; GSM9 vuelve al diseño de escenarios y use cases.
- **Commit:** `[GSM] …`, con push de `v2`
- **Siguiente:** GSM1.1

### [GSM1.1] Nota de diseño del flujo de trabajo · 15.12.2026
- **Agente:** Claude.
- `design/DISENO_GSM.md`: campos exactos y ejemplos JSON de pipeline, workspace, escenario, ejecución y use case; peticiones para ejecutar; permisos, datos prestados y qué pasa al borrar. El usuario aprobó P1 a P6 y cinco correcciones.
- **Revisión del plan contra el código:** encaja. Aclarados en el ROADMAP GSM1.5, GSM2.3, GSM5.2, GSM5.3 y GSM6.1. El `+` de MerLabCore no suma dos números sueltos: `1 2 +` está listo para lanzarse, pero falla al calcular.
- **Pruebas:** los ejemplos JSON se leen bien; `norm`, `cutoff lpf` y `fft` probados con MerLabCore.
- **Commit:** `[GSM1.1] …`, con push de `v2`
- **Siguiente:** GSM1.2

### [GSM1.2] Contrato del pipeline · 15.12.2026
- **Agente:** Claude.
- `PipelineDTO` es el pipeline del proyecto: sin id ni nombre, `steps` puede estar vacío y ya no tiene que empezar por `LOAD` (retirada la regla `LoadFirst`). La misma forma sirve para la lista de versiones, así que `PipelineVersionDTO` sobraba. `PipelineStepDTO` describe las expresiones RPN, `$nombre` y `$stack`. Rutas `/projects/{id}/pipeline`, `…/versions`, `…/current-version` y `…/runs`, en lugar de `/pipelines`.
- **Pruebas:** `PipelineDTOTest`, `CurrentVersionDTOTest`, `ApiPathsTest`; 397 del contrato en verde.
- **Commit:** `[GSM1.2] …`, con push de `v2`
- **Siguiente:** GSM1.3

### [GSM1.3] Contratos de escenario, workspace y use case · 15.12.2026
- **Agente:** Claude.
- `ScenarioDTO`: solo el nombre es obligatorio; datos por referencia, `config`, versión fija del pipeline, `status` y `missing`. `ScenarioRunDTO` guarda versión, pasos, configuración y huellas. Peticiones para ejecutar: `PipelineRunRequestDTO` y su resultado, `ScenarioRunRequestDTO`, y `ScenarioBatchRunRequestDTO` con los omitidos y su motivo.
- `WorkspaceDTO` (`PROJECT`, `SCENARIO`, `USE_CASE`) y `MerLabUseCaseDTO`, con otro nombre que el de Pegasus. Rutas `/workspaces`, `/usecases`, `/scenarios/runs` y `/scenarios/{id}/entities/{entityId}`.
- **Pruebas:** ida y vuelta de cada ejemplo del diseño; 406 del contrato en verde.
- **Commit:** `[GSM1.3] …`, con push de `v2`
- **Siguiente:** GSM1.4

### [GSM1.4] Módulos `stackflow-pipeline` y `stackflow-scenario` · 15.12.2026
- **Agente:** Claude.
- Dos módulos nuevos, todavía sin clases: el motor del programa, y escenarios, workspaces y use cases. Están en el host y en las pruebas de arquitectura.
- Reglas ArchUnit nuevas: el pipeline no conoce los escenarios; ninguno de los dos usa los DTO; `PipelineRunner` es Java puro. Vigilan en cuanto haya clases.
- **Pruebas:** build completo, 1393 en verde.
- **Commit:** `[GSM1.4] …`, con push de `v2`
- **Siguiente:** GSM1.5

### [GSM1.5] Migración `V015__workflow.sql` · 15.12.2026
- **Agente:** Claude.
- Un pipeline por proyecto, con versiones y pasos; escenarios con proyecto opcional, datos en orden y ejecuciones completas; tablas `workspaces`, `use_cases` y `use_case_references`. La versión en uso es una columna de `pipelines`, así que GSM2.2 tiene tres entidades, no cuatro (ROADMAP corregido).
- Las cuatro tablas de pipelines de v1 conservan sus filas con el nombre `v1_…` (P6). Un estado de v1 que v2 no conoce pasa a `FAILED`. Las reglas de borrado de `DISENO_GSM` §9 que caben en la base están en sus claves foráneas.
- **Pruebas:** `WorkflowMigrationTest`, sobre base vacía y sobre tablas de v1 con filas y nombres de claves de MariaDB. Build completo: 1395 en verde; 41 de integración; log limpio. Aplicada también a `stackflowdb`.
- **Commit:** `[GSM1.5] …`, con push de `v2`
- **Siguiente:** GSM2.1 (espera ROGER)

### [GSM2.1] Dominio y validador del pipeline · 15.12.2026
- **Agente:** Claude.
- `PipelineDefinition`, `PipelineStep`, `StepKind` y `ConfigNames` en `domain.pipeline`. `PipelineValidator` (Java puro) revisa cada paso y nombra todos los que están mal: operaciones RPN, referencias, algoritmos, sus acciones y sus campos.
- Una palabra de un paso RPN que no es una operación se toma como nombre de la configuración; si falta, se sabrá al ejecutar. Un algoritmo sin `"$nombre"` se revisa entero con MerLabCore.
- **Pruebas:** `PipelineValidatorTest`, 8 en verde.
- **Commit:** `[GSM2.1] …`, con push de `v2`
- **Siguiente:** GSM2.2

### [GSM2.2] Entidades y DAO del pipeline · 15.12.2026
- **Agente:** Claude.
- `Pipelines`, `PipelineVersions` y `PipelineSteps`, con un solo `PipelineDao`. Quien cambia el pipeline bloquea la fila del proyecto, así dos versiones nunca reciben el mismo número.
- `DataManagerService.owner(ref)`: de quién es un dato, sin cargarlo. Sirve para los `LOAD` del pipeline y para los datos prestados (GSM5).
- **Pruebas:** `PipelineDaoTest` y `DataManagerTest`, en verde.
- **Commit:** `[GSM2.2] …`, con push de `v2`
- **Siguiente:** GSM2.3

### [GSM2.3] Servicio del pipeline · 15.12.2026
- **Agente:** Claude.
- `PipelineService`: leer, guardar como versión nueva, listar versiones y poner en uso otra. El dueño y un ADMIN lo cambian; un miembro lo ve. Cada cambio queda en el historial.
- Un `LOAD` solo acepta datos del dueño del proyecto (P4). Borrar un proyecto borra su pipeline en la base (V015), así que `ProjectServiceBean` no cambia. `stackflow-pipeline` usa `stackflow-application`, donde están las reglas de acceso y los algoritmos.
- **Pruebas:** `PipelineServiceBeanTest`; 14 del módulo en verde.
- **Commit:** `[GSM2.3] …`, con push de `v2`
- **Siguiente:** GSM2.4

### [GSM2.4] Endpoints del pipeline · 15.12.2026
- **Agente:** Claude.
- `GET` y `PUT /projects/{id}/pipeline`, `GET …/versions` (por páginas, la más nueva primero) y `PUT …/current-version`. Swagger trae cuatro programas listos para guardar: voz, precios, grupos y vacío.
- **Fallo encontrado al guardar ocho veces a la vez:** MariaDB rechaza cambiar una fila modificada después de la primera lectura de la transacción. Ahora el bloqueo del proyecto es lo primero (`PipelineDao.lock`).
- **Pruebas:** `PipelineResourceTest`, `PipelineIT`, `PipelineMapperTest`, `PipelineExamplesTest`. Build completo: 1420 en verde; 42 de integración; log limpio.
- **Commit:** `[GSM2.4] …`, con push de `v2`
- **Siguiente:** GSM3.1 (espera ROGER)

### [GSM3.1] Motor del pipeline · 15.12.2026
- **Agente:** Claude.
- `PipelineRunner` (Java puro) ejecuta los pasos sobre una `StackSession`. MerLabCore calcula; el motor solo pasa el stack de un paso al siguiente. Avisa a un `StepListener` y guarda y carga por `StepStorage`.
- Las reglas de qué queda en el stack están en DISENO_GSM §2.
- **Pruebas:** `PipelineRunnerTest`; 22 del módulo en verde.
- **Commit:** `[GSM3.1] …`, con push de `v2`
- **Siguiente:** GSM3.2

### [GSM3.2] Datos, permisos y job `ML_PIPELINE` · 15.12.2026
- **Agente:** Claude.
- `PipelineExecutorBean` comprueba qué falta (`ProgramCheck`), carga los datos y calcula su huella SHA-256. `PipelineJobHandler` lo ejecuta como job, con eventos por paso.
- Un miembro usa sus datos y los `LOAD` de la versión **en uso**. Los roles se leen de la base al ejecutar. Los préstamos por escenario llegan en GSM5.
- **Pruebas:** `PipelineExecutorBeanTest`, `ProgramCheckTest`, `DataFingerprintTest`; 35 del módulo en verde.
- **Commit:** `[GSM3.2] …`, con push de `v2`
- **Siguiente:** GSM3.3

### [GSM3.3] Endpoint para ejecutar el pipeline · 15.12.2026
- **Agente:** Claude.
- `POST /projects/{id}/pipeline/runs` responde 202 con el job; los pasos llegan por WebSocket y el resultado queda en `GET /jobs/{jobId}/result`. Swagger trae una ejecución lista para cada programa de ejemplo.
- `JobExamples.ERROR_TYPE` y tres pruebas usaban `ML_PIPELINE` como tipo sin soporte; ahora usan `ML_PREDICT` (grupo H).
- **Pruebas:** con el MerLabCore real, `PipelineResourceTest` y `PipelineIT` (WebSocket). Build completo: 1445 en verde; 43 de integración; log limpio.
- **Commit:** `[GSM3.3] …`, con push de `v2`
- **Siguiente:** GSM4.1 (espera ROGER)

### [GSM4.1] Entidad y DAO de los workspaces · 15.12.2026
- **Agente:** Claude.
- `Workspaces` y `WorkspaceDao` sobre la tabla de V015: usuario, nombre, objeto abierto y estado de la pantalla en JSON. Al borrar un usuario, la base borra los suyos.
- **Pruebas:** `WorkspaceDaoTest`, en verde.
- **Commit:** `[GSM4.1] …`, con push de `v2`
- **Siguiente:** GSM4.2

### [GSM4.2] Servicio de los workspaces · 15.12.2026
- **Agente:** Claude.
- `WorkspaceService`: crear, leer, cambiar y borrar. Es personal; un ADMIN los ve todos. Solo se abre lo que el usuario puede ver.
- Cada tipo de objeto es un `OpenableObject`. Hoy hay uno, `OpenableProject`; GSM5 añade los escenarios y GSM8 los use cases. Hasta entonces abrir uno da 400, porque no existe ninguno.
- **Pruebas:** `WorkspaceServiceBeanTest`, en verde.
- **Commit:** `[GSM4.2] …`, con push de `v2`
- **Siguiente:** GSM4.3

### [GSM4.3] Endpoints de los workspaces · 15.12.2026
- **Agente:** Claude.
- `/workspaces` y `/workspaces/{id}`: GET, POST, PUT y DELETE, con ejemplos en Swagger. Si el proyecto se borra o dejas de verlo, `objectAvailable` pasa a `false` y el workspace sigue ahí.
- **Pruebas:** `WorkspaceResourceTest`, `WorkspacesIT`, `WorkspaceMapperTest`, `WorkspaceExamplesTest`. Build completo: 1458 en verde; 44 de integración; log limpio.
- **Commit:** `[GSM4.3] …`, con push de `v2`
- **Siguiente:** GSM5.1 (espera ROGER)

### [GSM5.1] Entidades y DAO de los escenarios · 15.12.2026
- **Agente:** Claude.
- `Scenarios`, `ScenarioEntities` y `ScenarioRuns` sobre las tablas de V015, con un solo `ScenarioDao`: lista por páginas, bloqueo de fila, préstamos (`isKept`) y lo que pasa al borrar un proyecto o un usuario.
- **Pruebas:** `ScenarioDaoTest`, en verde.
- **Commit:** `[GSM5.1] …`, con push de `v2`
- **Siguiente:** GSM5.2

### [GSM5.2] Reglas de los escenarios · 15.12.2026
- **Agente:** Claude.
- `ScenarioManagerBean`: crear, cambiar y borrar; el proyecto se puede asignar después. El estado se calcula con las mismas comprobaciones que el botón Run (`PipelineExecutor.missing`).
- El estado se mira siempre con los ojos del creador, así es igual para todos los que ven el escenario. Si el proyecto aún no tiene pipeline, el escenario queda sin versión fija y usa la que esté en uso.
- Al borrar un proyecto, sus escenarios quedan como borrador. Al borrar un usuario se borran los suyos sin proyecto; los demás se quedan sin creador.
- **Pruebas:** `ScenarioManagerBeanTest`, `PipelineExecutorBeanTest`, `ProjectServiceBeanTest`, `UserServiceBeanTest`, en verde.
- **Commit:** `[GSM5.2] …`, con push de `v2`
- **Siguiente:** GSM5.3

### [GSM5.3] Permisos y datos prestados · 15.12.2026
- **Agente:** Claude.
- `LentData` es el único sitio con la regla del préstamo: un dato ajeno se usa en un proyecto mientras su dueño lo mantiene allí, en un escenario suyo o en un `LOAD` de la versión en uso. Vale igual para el botón Run. El préstamo sirve para calcular, no para leer el dato.
- Los workspaces ya pueden abrir escenarios (`OpenableScenario`).
- **Pruebas:** `LentDataTest` y `ScenarioAccessTest` (dueño, miembro y ajeno), en verde.
- **Commit:** `[GSM5.3] …`, con push de `v2`
- **Siguiente:** GSM5.4

### [GSM5.4] Endpoints de los escenarios · 15.12.2026
- **Agente:** Claude.
- `/scenarios` (por páginas), `/scenarios/{id}`, `/scenarios/{id}/entities` y `/scenarios/{id}/entities/{entityId}`, con ejemplos en Swagger. `status` dice si se puede lanzar y `missing`, qué falta.
- **Pruebas:** `ScenarioResourceTest`, `ScenariosIT`, `ScenarioMapperTest`, `ScenarioExamplesTest`. Build completo: 1492 en verde; 45 de integración; log limpio.
- **Commit:** `[GSM5.4] …`, con push de `v2`
- **Siguiente:** GSM6.1 (espera ROGER)

### [GSM6.1] Ejecutar un escenario · 15.12.2026
- **Agente:** Claude.
- `ScenarioJobHandler` (`ML_SCENARIO`): versión fija o la última. Cada ejecución guarda versión, pasos, configuración, huella de los datos y resultado. El permiso se comprueba al ejecutar, con los roles de la base.
- `ScenarioRunCloser` cierra las ejecuciones en `RUNNING` cuando su job termina por cancelación, tiempo o reinicio; también mira al arrancar el servidor.
- Si no se calcula ningún escenario, el job termina en `FAILED`; si se calcula alguno, en `COMPLETED`.
- **Pruebas:** `ScenarioJobHandlerTest`, `ScenarioRunOrderTest` y `ScenarioRunTest`, en verde.
- **Commit:** `[GSM6.1] …`, con push de `v2`
- **Siguiente:** GSM6.2

### [GSM6.2] Ejecutar muchos escenarios · 15.12.2026
- **Agente:** Claude.
- Un job ejecuta hasta 500, uno tras otro. Los que no están listos se omiten con su motivo (`NOT_READY`, `NOT_FOUND`, `FORBIDDEN`); si no queda ninguno, 409. Un fallo no detiene los demás.
- **Pruebas:** `ScenarioRunTest` y `ScenarioJobHandlerTest`, en verde. La prueba por HTTP va con los endpoints, en GSM6.3.
- **Commit:** `[GSM6.2] …`, con push de `v2`
- **Siguiente:** GSM6.3

### [GSM6.3] Endpoints de las ejecuciones · 15.12.2026
- **Agente:** Claude.
- `POST /scenarios/{id}/runs` (uno), `POST /scenarios/runs` (muchos) y `GET /scenarios/{id}/runs` (historial, lo más nuevo primero).
- Lo que no puede ejecutarse no crea ningún job: 403, 404 o 409 con lo que falta.
- **Pruebas:** `ScenarioRunResourceTest`, `ScenarioRunMapperTest` y `ScenariosIT`. Build completo: 1515 en verde; integración: 45; log limpio.
- **Commit:** `[GSM6.3] …`, con push de `v2`
- **Siguiente:** GSM7.1 (espera ROGER)

### [GSM7.1] Comparar dos ejecuciones · 15.12.2026
- **Agente:** Claude.
- `ScenarioComparator` (Java puro): compara los resultados y las métricas, número a número, con una tolerancia. Cuenta todas las diferencias y lista las 100 primeras.
- `changed` avisa si entre las dos cambió el programa, la configuración o los datos (por su huella).
- **Pruebas:** `ScenarioComparatorTest`, en verde.
- **Commit:** `[GSM7.1] …`, con push de `v2`
- **Siguiente:** GSM7.2

### [GSM7.2] Resultado de referencia y regresión · 15.12.2026
- **Agente:** Claude.
- `ScenarioManager.setReference` guarda qué ejecución es la referencia del escenario.
- `ScenarioRegressionJobHandler` (`SCENARIO_REGRESSION`) ejecuta los escenarios con referencia y compara. `passed` dice si todo fue igual; una diferencia no es un error del job.
- `ScenarioRunner` tiene ahora la ejecución común de los dos jobs.
- **Pruebas:** `ScenarioRegressionJobHandlerTest` y `ScenarioReferenceTest`, en verde.
- **Commit:** `[GSM7.2] …`, con push de `v2`
- **Siguiente:** GSM7.3

### [GSM7.3] Escenarios con horario · 15.12.2026
- **Agente:** Claude.
- `/schedules` (D6) lanza `ML_SCENARIO` (uno o varios escenarios) y `SCENARIO_REGRESSION` (comparar con la referencia). No hizo falta una clase nueva: el horario crea el job y el job comprueba todo.
- Un escenario borrado se omite y el resultado lo dice. Dos ejemplos nuevos en Swagger.
- **Pruebas:** dos casos nuevos en `ScenarioRunResourceTest`, con horarios reales y MerLabCore, en verde.
- **Commit:** `[GSM7.3] …`, con push de `v2`
- **Siguiente:** GSM7.4

### [GSM7.4] Endpoints para comparar · 15.12.2026
- **Agente:** Claude.
- `GET /scenarios/{id}/runs/{a}/compare/{b}`, `PUT /scenarios/{id}/golden` y `POST /scenarios/golden/runs`.
- `ScenarioCompareDTO` tiene ahora `changed`. Nuevos: `ScenarioGoldenDTO` y `ScenarioRegressionRequestDTO`.
- **Pruebas:** `ScenarioRunResourceTest`, `ScenarioRunMapperTest` y `ScenariosIT`. Build completo: 1533 en verde; integración: 45; log limpio.
- **Commit:** `[GSM7.4] …`, con push de `v2`
- **Siguiente:** GSM8.1 (espera ROGER)

### [GSM8.1] Use cases en la base · 15.12.2026
- **Agente:** Claude.
- Entidades `UseCases` y `UseCaseReferences`, y `UseCaseDao`. Usan las tablas que ya creó `V015__workflow.sql`.
- Las referencias no tienen clave foránea: el objeto puede borrarse y el use case se queda.
- **Pruebas:** `UseCaseDaoTest` contra MariaDB, en verde.
- **Commit:** `[GSM8.1] …`, con push de `v2`
- **Siguiente:** GSM8.2

### [GSM8.2] Servicio de use cases · 15.12.2026
- **Agente:** Claude.
- `UseCaseServiceBean`: crear, leer, cambiar y borrar. Solo se aceptan proyectos y escenarios que el usuario ve. Una referencia cuyo objeto se borró puede quedarse, con `available: false`.
- Las operaciones propias se guardan tal cual, sin comprobarlas.
- `OpenableUseCase`: un workspace ya puede abrir un use case.
- **Pruebas:** `UseCaseServiceBeanTest`, en verde.
- **Commit:** `[GSM8.2] …`, con push de `v2`
- **Siguiente:** GSM8.3

### [GSM8.3] Endpoints de use cases · 15.12.2026
- **Agente:** Claude.
- `/usecases` y `/usecases/{id}`: GET, POST, PUT y DELETE, con ejemplos en Swagger.
- Un workspace puede abrir un use case (`USE_CASE`).
- **Pruebas:** `UseCaseResourceTest`, `UseCaseMapperTest`, `UseCaseExamplesTest` y `UseCasesIT`. Build completo: 1548 en verde; integración: 46; log limpio.
- **Commit:** `[GSM8.3] …`, con push de `v2`
- **Siguiente:** GSM9.1 (espera ROGER)

### [GSM9.1] Revisión de escenarios y use cases · 15.12.2026
- **Agente:** Claude.
- Revisados con FlowScope V004 y con un ejemplo de audio y otro de trading (`DISENO_GSM.md` §7).
- Faltan en el use case: una lista ordenada de pasos (`steps`), `config`, `output`, `status` y `missing`. No sobra nada. En los escenarios no cambia nada.
- **Aprobado por el usuario.** Los ejemplos todavía no se han ejecutado; se prueban en GSM11.4.
- **Commit:** `[GSM9.1] …`, con push de `v2`
- **Siguiente:** GSM9.2

### [GSM9.2] Cómo se ejecuta un use case · 15.12.2026
- **Agente:** Claude.
- DA-016, decidida por el usuario: una parte tras otra; proyectos y operaciones usan resultados anteriores, los escenarios no; operaciones propias RPN, algoritmo, guardar y comparar; si una falla, se para.
- **Commit:** `[GSM9.2] …`, con push de `v2`
- **Siguiente:** GSM9.3

### [GSM9.3] Milestones nuevos para los use cases · 15.12.2026
- **Agente:** Claude.
- GSM10 (guardar los pasos, 3 pasos) y GSM11 (ejecutar, 4 pasos), antes del grupo G. **Aprobado por el usuario.**
- Un grafo se puede añadir después; anotado en el diseño.
- **Commit:** `[GSM9.3] …`, con push de `v2`
- **Siguiente:** GSM10.1 (espera ROGER)

### [GSM10.1] Los pasos de un use case en la base · 15.12.2026
- **Agente:** Claude.
- `V016__use_case_steps.sql`: `config_json`, `steps_json` y `output_step` en `use_cases`. Los use cases que ya había no cambian: no tienen pasos.
- Los pasos van en JSON, como las operaciones: apuntan a escenarios y proyectos que se pueden borrar.
- **Pruebas:** `UseCaseDaoTest` y las de migración, en verde.
- **Commit:** `[GSM10.1] …`, con push de `v2`
- **Siguiente:** GSM10.2

### [GSM10.2] Comprobar los pasos de un use case · 15.12.2026
- **Agente:** Claude.
- `UseCaseStep` y `UseCaseCheck`: nombres únicos, `input` solo de pasos anteriores, nada en `SCENARIO`, dos en `COMPARE`. Las operaciones se comprueban con el mismo `PipelineValidator` que un pipeline.
- Una comparación no da datos: no puede ser `input` de otro paso.
- `missing` usa estos nombres: `steps`, `config.k`, `steps[0].id` (borrado o no visible), `steps[0].input`, `steps[0].scenario.projectId` y `steps[1].project.signal:12`.
- Con `input`, solo se sabe si los datos bastan al ejecutar: depende de lo que dé el paso anterior.
- **Pruebas:** `UseCaseCheckTest` y `UseCaseServiceBeanTest`.
- **Commit:** `[GSM10.2] …`, con push de `v2`
- **Siguiente:** GSM10.3

### [GSM10.3] Endpoints de use cases con pasos · 15.12.2026
- **Agente:** Claude.
- `/usecases` acepta y devuelve `config`, `steps`, `output`, `status` y `missing`.
- En Swagger, «Ready to run» funciona sin proyectos ni escenarios; los de trading y audio necesitan ids propios.
- **Pruebas:** build completo, 1559 en verde; integración, 47; log limpio.
- **Commit:** `[GSM10.3] …`, con push de `v2`
- **Siguiente:** GSM11.1 (espera ROGER)

### [GSM11.1] Las ejecuciones de un use case en la base · 15.12.2026
- **Agente:** Claude.
- `V017__use_case_runs.sql`: `use_case_runs` y `use_case_run_steps`, una fila por paso con su copia, su estado y su resultado.
- Al acabar el job, lo que seguía en `RUNNING` recibe su estado final y los pasos que esperaban quedan en `SKIPPED`.
- **Pruebas:** `UseCaseDaoTest`.
- **Commit:** `[GSM11.1] …`, con push de `v2`
- **Siguiente:** GSM11.2

### [GSM11.2] El motor de los use cases · 15.12.2026
- **Agente:** Claude.
- `UseCaseRunner` (Java puro): un paso tras otro, todo el resultado de `input` al stack, comparar, y parar en el primer fallo.
- Calcula con lo que ya había: `PipelineExecutor` (con `runSteps`, para pasos sin proyecto) y `ScenarioComparator`.
- **Pruebas:** `UseCaseRunnerTest` y `PipelineExecutorBeanTest`.
- **Commit:** `[GSM11.2] …`, con push de `v2`
- **Siguiente:** GSM11.3

### [GSM11.3] El job de los use cases · 15.12.2026
- **Agente:** Claude.
- `ML_USE_CASE`, con payload `{"useCaseId":2}`: comprueba otra vez, ejecuta y guarda cada paso en cuanto termina.
- Un paso `SCENARIO` crea una ejecución normal en el historial del escenario.
- `ScenarioRunCloser` cierra también las ejecuciones de use cases al acabar el job y al arrancar el servidor.
- `missing` de un use case comprueba los escenarios para el usuario que pregunta, igual que al ejecutarlos.
- **Pruebas:** `UseCaseRunTest`, con MerLabCore y la base reales.
- **Commit:** `[GSM11.3] …`, con push de `v2`
- **Siguiente:** GSM11.4

### [GSM11.4] Endpoints para ejecutar use cases · 15.12.2026
- **Agente:** Claude.
- `POST` y `GET /usecases/{id}/runs`, y `GET /usecases/{id}/runs/{runId}` con todo lo que salió de cada paso.
- La lista no lleva `outputs`, porque pueden ser grandes.
- El ejemplo de audio guarda la voz limpia: un espectro de `fft` es complejo y `SAVE` no lo admite.
- **Pruebas:** `UseCaseRunResourceTest` (trading y audio con escenarios reales) y `UseCasesIT`. Completo: 1576 en verde, 48 de integración.
- **Commit:** `[GSM11.4] …`, con push de `v2`
- **Siguiente:** G3.1 (espera ROGER)

### [G3.1] Cortar los datos en partes · 15.12.2026
- **Agente:** Claude.
- `ChunkPlanner` (Java puro): dice dónde se corta, con `chunkSize` y `overlap`; como mucho 10 000 partes.
- **Decidido por el usuario (15.12.2026):** si falla una parte, se para todo; `overlap` es un campo opcional; lo que necesita la señal entera se rechaza con 400; `SAVE` guarda una vez el resultado unido.
- **Pruebas:** `ChunkPlannerTest`.
- **Commit:** `[G3.1] …`, con push de `v2`
- **Siguiente:** G3.2

### [G3.2] Calcular las partes y unirlas · 15.12.2026
- **Agente:** Claude.
- `BatchProcessorService`: corta los datos más largos, calcula las partes en varios hilos con el mismo `PipelineRunner` y une los resultados.
- Los datos cortos, como los pesos de un filtro, van enteros a cada parte. Dos señales se cortan juntas si tienen el mismo largo.
- Una operación que da menos valores (`deriv`, `gsmooth`) sale exacta con un `overlap` suficiente; si falta, el error dice cuánto.
- `BatchCheck` rechaza lo que necesita la señal entera o cambia su largo, los generadores, `save` dentro de una expresión y los algoritmos.
- Un resultado guardado con más de 1 000 000 de valores vuelve como referencia.
- **Pruebas:** `ChunkDataTest`, `BatchProcessorServiceBeanTest` y `BatchProcessorTest` (MerLabCore real, 1 000 000 de valores).
- **Commit:** `[G3.2] …`, con push de `v2`
- **Siguiente:** G3.3

### [G3.3] Pipelines por partes desde el REST · 15.12.2026
- **Agente:** Claude.
- `POST /projects/{id}/pipeline/runs` acepta `batch` (`chunkSize`, `overlap`, `parallelism`). Es el mismo job `ML_PIPELINE`; sustituye a `runBatch` de los diseños anteriores.
- Lo que no puede ir por partes se rechaza con 400 antes de crear el job (DA-017).
- `UseCaseRunResourceTest` (GSM11.4): corregido un fallo de la prueba, que dependía del número de los ids.
- **Pruebas:** `PipelineResourceTest.longDataRunsInParts`, con una señal guardada de 1 200 000 valores. Completo: 1595 en verde, 48 de integración.
- **Commit:** `[G3.3] …`, con push de `v2`
- **Siguiente:** G5.1 (espera ROGER)

### [G5.1] Tabla de versiones · 15.12.2026
- **Agente:** Claude.
- `V018__archives.sql`, entidad `Archives` y `ArchiveDao`. Cada versión es de un escenario o de un use case y se borra con él.
- **Decidido por el usuario (15.12.2026, DA-018):** se archivan escenarios y use cases, las últimas 50 versiones de cada uno; al borrar el objeto se borran.
- **Pruebas:** `ArchiveDaoTest` y `SchemaMigrationTest`.
- **Commit:** `[G5.1] …`, con push de `v2`
- **Siguiente:** G5.2

### [G5.2] Guardar versiones y volver atrás · 15.12.2026
- **Agente:** Claude.
- `ArchiveKeeper`: antes de cada cambio de un escenario (también al añadir o quitar datos) o de un use case guarda cómo estaba; si nada cambia, no guarda nada.
- `ArchivingService`: lista, lee y vuelve atrás; volver atrás es un cambio normal, con sus permisos y comprobaciones.
- Configuración nueva: `stackflow.archive.maxVersions` (50). Está en `stackflow-scenario`, que es donde están los escenarios y los use cases.
- **Pruebas:** `ArchivingServiceBeanTest`.
- **Commit:** `[G5.2] …`, con push de `v2`
- **Siguiente:** G5.3

### [G5.3] Ver versiones y volver atrás desde el REST · 15.12.2026
- **Agente:** Claude.
- `GET /archives?entityType=&entityId=`, `GET /archives/{id}` y `POST /archives/{id}/rollback`, con ejemplos para Swagger.
- Rol `ANALYST` también para leer (el diseño decía `VIEWER`): un `VIEWER` tampoco ve `/scenarios` ni `/usecases`.
- Volver atrás guarda antes el estado actual (`backupArchiveId`), así que se puede deshacer. Si falta un dato de la versión antigua, 400 y nada cambia.
- **Pruebas:** `ArchiveResourceTest` (dueño, miembro y extraño; 56 cambios, de ocho en ocho, dejan 50 versiones). Completo: 1604 en verde, 48 de integración.
- **Commit:** `[G5.3] …`, con push de `v2`
- **Siguiente:** U1.1 (espera ROGER)

### [U1.1] Qué audio ofrece MerLabCore · 15.12.2026
- **Agente:** Claude.
- Tabla completa en `design/ACOMODO_MERLABCORE.md` §11, comprobada ejecutando MerLabCore 0.5.0.
- **Hay:** normalizar, filtros, FFT y estadística. **Falta para el ejemplo:** magnitud, picos y ajustar la longitud a 2ⁿ. **Opcional:** ventanas, espectrograma, `ifft`, MFCC.
- Fallo anotado en MerLabCore: `decimate` da un resultado falso con valores repetidos.
- 👤 El usuario decide qué se añade a MerLabCore.
- **Commit:** `[U1.1] …`, con push de `v2`
- **Siguiente:** U1.2 (espera la decisión del usuario)

### [U1.2] Pipeline de ejemplo y WAV de prueba · 15.12.2026
- **Agente:** Claude.
- **Decidido por el usuario (15.12.2026):** seguir con lo que MerLabCore ya tiene. El ejemplo normaliza, filtra, guarda la voz limpia y calcula la FFT; magnitud y picos se añaden cuando existan.
- `docs/v2/examples/audio-spectrum.json` y `voice.wav`: una «a» artificial, 8192 valores a 8000 Hz, 16 bits, 16 KB. Su frecuencia más fuerte es 750 Hz.
- **Commit:** `[U1.2] …`, con push de `v2`
- **Siguiente:** U1.3

### [U1.3] Audio de punta a punta · 15.12.2026
- **Agente:** Claude.
- `AudioPipelineIT` usa los archivos de `docs/v2/examples`: sube el WAV, lo importa, guarda y ejecuta el pipeline, descarga el espectro y encuentra 750 Hz. Al final borra todo lo que creó.
- **Pruebas:** 1604 en verde, 49 de integración.
- **Commit:** `[U1.3] …`, con push de `v2`
- **Siguiente:** U1.4

### [U1.4] Guía de audio · 15.12.2026
- **Agente:** Claude.
- `docs/v2/guides/AUDIO.md`: seis pasos con `curl` para cmd, cómo leer el espectro, cómo usar una voz propia, Postman y Swagger.
- **Pruebas:** todas las órdenes con `curl` ejecutadas en cmd contra un servidor de pruebas; la de `ffmpeg`, con un WAV propio. Postman no se abrió.
- **Commit:** `[U1.4] …`, con push de `v2`
- **Siguiente:** U2.1 (espera ROGER)

### [U2.1] Qué ofrece MerLabCore para trading · 15.12.2026
- **Agente:** Claude.
- Tabla completa en `design/ACOMODO_MERLABCORE.md` §12, comprobada ejecutando MerLabCore 0.5.0.
- **Hay:** medias, cambio entre velas, volatilidad y algoritmos que predicen. MACD y RSI se componen con operaciones que ya existen. **Opcional:** ATR, estocástico, backtest.
- Para el ejemplo no falta nada, así que no hay decisión pendiente y se sigue. Algoritmo elegido: `Arima110Processor`, que con los mismos datos da siempre lo mismo.
- **Commit:** `[U2.1] …`, con push de `v2`
- **Siguiente:** U2.2

### [U2.2] Velas de prueba y pipeline · 15.12.2026
- **Agente:** Claude.
- `docs/v2/examples/eurusd-h1.csv`: 240 velas de una hora, inventadas (no son precios reales).
- `docs/v2/examples/trading-ma-ml.json`: media móvil (`window`) → `Arima110Processor` → los `horizon` valores siguientes.
- **Commit:** `[U2.2] …`, con push de `v2`
- **Siguiente:** U2.3

### [U2.3] Trading de punta a punta · 15.12.2026
- **Agente:** Claude.
- `TradingPipelineIT`: sube el CSV, importa las velas como dataset y el cierre como señal, ejecuta el pipeline y compara los cinco valores con un cálculo hecho aparte de MerLabCore. Borra todo lo que creó.
- `AbstractExampleIT`: lo que comparten las pruebas de audio y de trading.
- **Commit:** `[U2.3] …`, con push de `v2`
- **Siguiente:** U2.4

### [U2.4] Escenario de referencia · 15.12.2026
- **Agente:** Claude.
- `TradingPipelineIT` crea un escenario, guarda una ejecución como referencia y lanza `SCENARIO_REGRESSION`: sale exactamente lo mismo.
- **Pruebas:** completo, 1604 en verde y 50 de integración.
- **Commit:** `[U2.4] …`, con push de `v2`
- **Siguiente:** U2.5

### [U2.5] Guía de trading · 15.12.2026
- **Agente:** Claude.
- `docs/v2/guides/TRADING.md`: ocho pasos con `curl` para cmd, cómo leer el resultado, otros indicadores y cómo usar velas propias.
- **Pruebas:** todas las órdenes ejecutadas en cmd contra un servidor de pruebas. Postman no se abrió.
- **Commit:** `[U2.5] …`, con push de `v2`
- **Siguiente:** I1.1 (espera ROGER)

### [I1.1] Tablas de streams y alertas · 16.12.2026
- **Agente:** Claude.
- `V019__streams_alerts.sql`: `streams`, `stream_results`, `alert_rules` y `alert_events`, con sus entidades. `StreamDao` y `AlertDao`.
- **Decidido por el usuario (DA-019):** pipeline de un proyecto, quitar los puntos más viejos, seguir solos al reiniciar, una señal por número.
- `StreamDaoTest`: 4 pruebas con la base real.
- **Commit:** `[I1.1] …`, con push de `v2`
- **Siguiente:** I1.2

### [I1.2] Buffer y ventanas · 16.12.2026
- **Agente:** Claude.
- `Buffer`: memoria con límite; al llenarse quita los puntos más viejos y los cuenta.
- `WindowAssembler`: corta los puntos en ventanas, seguidas o deslizantes, por cantidad o por tiempo. Los puntos que llegan tarde se cuentan como perdidos; una ventana sin puntos no se calcula.
- **Commit:** `[I1.2] …`, con push de `v2`
- **Siguiente:** I1.3

### [I1.3] Ejecutar el pipeline en cada ventana · 16.12.2026
- **Agente:** Claude.
- `StreamProcessorServiceBean`: cada stream calcula sus ventanas una tras otra, y varios streams a la vez (`stackflow.stream.parallelism`).
- Una ventana que falla guarda su error y el stream sigue. Al arrancar el servidor continúan los que estaban en marcha.
- Estados y diagrama en `design/DISENO_STREAMS.md`.
- **Commit:** `[I1.3] …`, con push de `v2`
- **Siguiente:** I1.4

### [I1.4] Endpoints de streams · 16.12.2026
- **Agente:** Claude.
- `/streams`: crear, ver, cambiar, borrar, `start`, `stop` y `results`, con ejemplos en Swagger.
- **Pruebas:** completo, 1629 en verde y 51 de integración; reinicio real del servidor con un stream en marcha: siguió solo.
- **Commit:** `[I1.4] …`, con push de `v2`
- **Siguiente:** I2.1 (espera ROGER)

### [I2.1] Enviar puntos por HTTP · 16.12.2026
- **Agente:** Claude.
- `POST /streams/{id}/events`: hasta 10 000 puntos por envío, todos o ninguno; responde 202 enseguida. También con API key.
- Un stream solo acepta puntos de su `sourceType` y solo en marcha (409). Los envía su creador o un ADMIN.
- **Commit:** `[I2.1] …`, con push de `v2`
- **Siguiente:** I2.2

### [I2.2] Streams por WebSocket · 16.12.2026
- **Agente:** Claude.
- `/ws/streams/{id}/ingest`: cada mensaje es un lote de puntos; solo contesta si hay un error, y la conexión sigue abierta.
- `/ws/streams/{id}/results`: un mensaje por ventana, en orden y sin perder ninguno. Con `?after=` empieza después de esa ventana.
- **Dos fallos de I1 corregidos:** borrar un proyecto (o a un usuario) mientras su stream calculaba daba 500; y al apagar el servidor un stream podía quedar en `FAILED` en vez de seguir después.
- **Commit:** `[I2.2] …`, con push de `v2`
- **Siguiente:** I2.3

### [I2.3] Canal de mensajes interno · 16.12.2026
- **Agente:** Claude.
- `SignalProcessorConsumer` recibe puntos del canal `stream-points`, en memoria; `StreamPointPublisher` los envía. Es la puerta para las fuentes en vivo (I4).
- Dependencia nueva: `quarkus-messaging`, de la misma versión de Quarkus.
- **Pruebas:** completo, 1638 en verde y 51 de integración; log limpio.
- **Commit:** `[I2.3] …`, con push de `v2`
- **Siguiente:** I3.1 (espera ROGER)

### [I3.1] Comparar resultados con las reglas · 16.12.2026
- **Agente:** Claude.
- `AlertRuleEvaluator` (Java puro): mayor que, menor que y cambio entre dos ventanas; descanso después de una alerta.
- **Decidido por el usuario (DA-020):** una regla vigila una métrica o `output`; puede dar una señal, ejecutar un escenario o un caso de uso.
- **Commit:** `[I3.1] …`, con push de `v2`
- **Siguiente:** I3.2

### [I3.2] Reglas, alertas y aviso en directo · 16.12.2026
- **Agente:** Claude.
- `/alert-rules` (crear, ver, cambiar, borrar), `GET /alerts`, `PUT /alerts/{id}/ack` y `/ws/alerts`, con ejemplos en Swagger.
- Cada usuario ve las alertas de sus reglas; un ADMIN, todas. Un error en una regla no molesta al stream.
- **Commit:** `[I3.2] …`, con push de `v2`
- **Siguiente:** I3.3

### [I3.3] Lo que una alerta pone en marcha · 16.12.2026
- **Agente:** Claude.
- Una regla puede llevar `signal`, `scenarioId` y `useCaseId`. `OrchestratorService.triggerEvent` crea los jobs; la alerta guarda sus números o por qué no se pudo.
- Migración `V020__alert_actions.sql`. El servidor nunca envía una orden.
- **Pruebas:** completo, 1650 en verde y 51 de integración; log limpio.
- **Commit:** `[I3.3] …`, con push de `v2`
- **Siguiente:** I4.1 (espera ROGER)

### [I4.1] Puerto común para las fuentes · 16.12.2026
- **Agente:** Claude.
- `StreamSourcePort`: algo que alimenta un stream por sí mismo. El stream lo abre al arrancar y lo cierra al parar, al fallar y al apagar el servidor.
- `source` en `/streams`: los ajustes de la fuente (migración `V021__stream_source.sql`). Si la fuente se acaba, el stream calcula lo que falta y queda `STOPPED`. Si pierde la conexión sigue `RUNNING` y `error` dice por qué.
- **Commit:** `[I4.1] …`, con push de `v2`
- **Siguiente:** I4.2

### [I4.2] Elección de las fuentes · 16.12.2026
- **Agente:** Claude.
- **Decidido por el usuario (DA-021):** un archivo CSV que simula el mercado y fuentes públicas gratuitas sin cuenta.
- **Probado el 16.12.2026:** Kraken da EUR/USD (65 mensajes en 20 s), Binance da EUR/USDT, Coinbase da BTC-EUR. Se programan Kraken y Binance.
- **Commit:** `[I4.2] …`, con push de `v2`
- **Siguiente:** I4.3

### [I4.3] Archivo CSV simulado, Kraken y Binance · 16.12.2026
- **Agente:** Claude.
- `FILE` (un CSV de `/files` al ritmo que se quiera), `KRAKEN` y `BINANCE` (módulo `stackflow-adapter-market`, WebSocket del JDK, sin librerías nuevas). Si se corta internet, el stream sigue y el servidor lo intenta otra vez.
- En Windows usa los certificados de Windows, como el navegador; los de Java fallan en este PC.
- **Probado con internet el 16.12.2026:** EUR/USD de Kraken en ventanas de 5 segundos y BTC/USDT de Binance en ventanas de 10 precios. Las pruebas automáticas usan un Kraken simulado y no necesitan internet.
- **Commit:** `[I4.3] …`, con push de `v2`
- **Siguiente:** I4.4

### [I4.4] Kafka y RabbitMQ: ahora no · 16.12.2026
- **Agente:** Claude.
- Hay un solo servidor y los tres caminos de I2 más las fuentes de I4 bastan. El plan los dejaba para «si se necesitan»; se añadirían como otro `StreamSourcePort`, sin cambiar los streams.
- **Pruebas:** completo, 1664 en verde y 52 de integración; log limpio.
- **Commit:** `[I4.4] …`, con push de `v2`
- **Siguiente:** H1.1 (espera ROGER)

### [H1.1] Tablas y DAO de los modelos · 16.12.2026
- **Agente:** Claude.
- `V022__models.sql` amplía las tablas `models` y `model_files` de la v1: origen, estado, versión, métricas y el enlace al archivo guardado. `type` pasa a llamarse `algorithm`.
- Los bytes están en `/files`, no en la base de datos. La columna `file` de la v1 se conserva sin uso, para no borrar datos.
- Si se borra el usuario, el modelo queda sin dueño, como las señales y los datasets. Si se borra el archivo, desaparece su enlace.
- **Commit:** `[H1.1] …`, con push de `v2`
- **Siguiente:** H1.2

### [H1.2] Endpoints `/models` · 16.12.2026
- **Agente:** Claude.
- `/models`: crear, listar, ver, cambiar y borrar; `/models/{id}/files`: enlazar un archivo de `/files`, listar y descargar. El algoritmo de un modelo `MERLABCORE` debe existir en `GET /ml/algorithms`; el de `MODELFORGE` no se comprueba.
- Cada usuario ve solo sus modelos; un ADMIN, todos. El origen no cambia (409). Al borrar un modelo, sus archivos quedan en `/files`.
- Entrenar y predecir todavía no: H2 y H3.
- **Pruebas:** completo, 1671 en verde y 53 de integración; log limpio.
- **Commit:** `[H1.2] …`, con push de `v2`
- **Siguiente:** H2.1 (espera ROGER)

### [H2.1] Spike: guardar y usar modelos entrenados · 16.12.2026
- **Agente:** Claude.
- Comprobado con MerLabCore `d279cda`, sin código de producción:
- Se pueden ejecutar 333 algoritmos. 124 aprenden (tienen `fit`, `train`, `learn` o `adapt`); de ellos, 57 tienen en la misma clase una función para usar lo aprendido (`predict`, `transform`…). Muchos de los demás son entrenadores, que entregan un modelo.
- Guardan o cargan lo aprendido: ninguno.
- Dan lo mismo si se repite el entrenamiento: 131 de los 131 ejemplos que aprenden, comparando la respuesta completa. El más lento tarda 0,9 s.
- Decisión (DA-022): se guarda la receta, y el servidor repite el entrenamiento cuando el modelo no está en memoria. El usuario aprobó también `POST /models/{id}/train` en este servidor.
- Nota para MerLabCore, pedida por el usuario: aprender a guardar y leer ONNX (`ACOMODO_MERLABCORE.md` §13).
- **Commit:** `[H2.1] …`, con push de `v2`
- **Siguiente:** H2.2

### [H2.2] Entrenar y predecir en este servidor · 16.12.2026
- **Agente:** Claude.
- `MerLabCorePort.trainAlgorithm` devuelve el algoritmo entrenado (`TrainedAlgorithm`), que queda en memoria y predice muchas veces. MerLabCore no cambia.
- `TrainedModelCache`: si los modelos ocupan más de `stackflow.ml.modelCacheBytes` (256 MiB), sale el que lleva más tiempo sin usarse. Dos usuarios nunca entrenan el mismo a la vez. `ObjectSize` calcula cuánto ocupa cada uno, aproximadamente.
- `LocalModelService` está en `application`; su bean y `ModelRecipe` están en `pipeline`, porque la receta usa las mismas reglas que un paso `ALGORITHM`.
- El job `ML_ALGORITHM` con `modelId` entrena un modelo; el job `ML_PREDICT` predice. Cada entrada de una predicción da una salida.
- Si un entrenamiento falla o se cancela, el modelo queda `FAILED`, pero sus versiones anteriores siguen sirviendo. Al arrancar, lo que estaba a medias también pasa a `FAILED`.
- Verificado: tests unitarios de la memoria, la receta y el algoritmo entrenado. El build completo se hace al final de H2.
- **Commit:** `[H2.2] …`, con push de `v2`
- **Siguiente:** H2.3

### [H2.3] Endpoints para entrenar y predecir · 16.12.2026
- **Agente:** Claude.
- `POST /models/{id}/train` responde 202 con un job `ML_ALGORITHM`. Un error en la petición se responde antes de crear el job.
- `POST /models/{id}/predict` responde con las predicciones; con `?mode=async` da un job `ML_PREDICT`. Sin entrenar, 409. Un modelo `MODELFORGE` da 503 hasta H3.
- Los ejemplos de Swagger usan ahora `RandomForestProcessor`, porque `KMeansProcessor2` agrupa pero no tiene una función para predecir. Nuevos: `docs/v2/examples/flowers.json` y la guía `docs/v2/guides/MODELS.md`.
- Un dataset de CSV no tiene `targets`; para aprender con respuestas correctas se importa un JSON con `inputs` y `targets`.
- Tres tests usaban `ML_PREDICT` como tipo de job sin programar; ahora usan `RAG_QUERY`.
- Verificado: build completo con 1688 tests y 54 ITs en verde; log sin problemas. Swagger no se abrió en el navegador.
- **Commit:** `[H2.3] …`, con push de `v2`
- **Siguiente:** H3.1 (espera ROGER)

### [H3.1] Puerto de ModelForge y propuesta · 16.12.2026
- **Agente:** Claude.
- `ModelForgePort` solo dice si está instalado y su estado. Las llamadas al Mac mini se añaden cuando el usuario decida la API (H3.2).
- `/info` y `/health/ready` muestran ahora `modelforge` como `NOT_INSTALLED`. Eso no baja el estado del servidor.
- Entrenar o usar un modelo `MODELFORGE` sigue dando 503 `ENGINE_NOT_INSTALLED`, como desde H2.3.
- Propuesta para el usuario: ModelForge es el taller en Python del Mac mini y empieza con una lista de modelos que solo informa. Sin decidir todavía.
- Verificado: build completo con 1689 tests y 54 ITs en verde; log sin problemas. Swagger no se abrió en el navegador.
- **Commit:** `[H3.1] …`, con push de `v2`
- **Siguiente:** H3.2 (espera la decisión del usuario)

### [H3.2] API de ModelForge · 16.12.2026
- **Agente:** Claude.
- **Decidido por el usuario (DA-023):** ModelForge empieza con la lista de modelos. Contrato en `design/MODELFORGE_API.md`.
- El servidor tendrá `GET /modelforge/status` y `GET /modelforge/models`; el segundo es nuevo.
- Entrenar por API no se quita: pasa al milestone H4.
- Abierto para H3.5: quién hace el programa del Mac mini y en cuál corre.
- **Commit:** `[H3.2] …`, con push de `v2`
- **Siguiente:** H3.3

### [H3.3] Módulo que habla con el Mac mini · 16.12.2026
- **Agente:** Claude.
- Módulo `stackflow-adapter-modelforge`, solo en el perfil `modelforge`. Sustituye a `UnavailableModelForge`. Usa el cliente HTTP del JDK, sin librerías nuevas.
- Ajustes `stackflow.modelforge.url` y `stackflow.modelforge.apiKey` (la clave solo en la configuración local). Sin dirección, ModelForge cuenta como no instalado.
- Si una ficha está mal escrita, el error dice cuál y qué le falta. Ningún mensaje muestra la dirección ni la clave.
- Los tests usan el servidor HTTP del JDK como Mac mini simulado, no WireMock: así no hace falta otra librería.
- `/health/ready` recuerda el estado 30 segundos, para que un Mac mini apagado no lo haga lento.
- Verificado: con ModelForge 1699 tests; sin ModelForge 1689 tests y 54 ITs; todo en verde.
- **Commit:** `[H3.3] …`, con push de `v2`
- **Siguiente:** H3.4

### [H3.4] Estado y lista de modelos del Mac mini · 16.12.2026
- **Agente:** Claude.
- `GET /modelforge/status` responde siempre 200 y dice por qué no se puede usar. `GET /modelforge/models` da la lista, o 503 o 504. Rol ANALYST, como `/models`.
- Guía `docs/v2/guides/MODELFORGE.md`: cómo activarlo y qué significa cada mensaje.
- Probado con el servidor empaquetado y un Mac mini simulado por HTTP: con él encendido, `UP` y la lista; apagado, `DEGRADED` y el servidor sigue.
- `-Dstackflow.it.modelforge=true` hace que `ModelForgeIT` exija un Mac mini que responda; sirve para H3.5.
- Verificado: con ModelForge 1704 tests; sin ModelForge 1694 tests y 55 ITs; todo en verde. Swagger no se abrió en el navegador.
- **Commit:** `[H3.4] …`, con push de `v2`
- **Siguiente:** J1 (espera la información del usuario). H3.5 queda aplazado por decisión del usuario (16.12.2026): el programa pequeño en Python del Mac mini lee las fichas `model.json` y responde `/health`, `/models` y `/models/{name}`; contrato en `design/MODELFORGE_API.md`.

### [J1.1] PegasusRagPort y dominio RAG · 16.12.2026
- **Agente:** Claude.
- DA-024: un solo REST con Pegasus dentro; J1–J6 como estaban y nuevos J7–J11 para UseCase Factory.
- `PegasusRagPort` y `domain.rag` (pregunta, respuesta, fuentes, traza, conversaciones, logs, indexado), sin clases de Pegasus.
- El modo de orquestación queda como texto hasta decidir O1 en J3.1.
- **Commit:** `[J1.1] …`, con push de `v2`
- **Siguiente:** J1.2

### [J1.2] UnavailablePegasusRag y comprobaciones · 16.12.2026
- **Agente:** Claude.
- Sin Pegasus todo responde 503 `ENGINE_NOT_INSTALLED` y el servidor sigue `UP`. `pegasus` aparece en `/health/ready` y en `/info`.
- `PegasusRagService` solo tiene las comprobaciones previas (motor, caso de uso, archivos); el motor es el port.
- J1.4 va antes que J1.3, porque las rutas arrancan esos jobs.
- **Commit:** `[J1.2] …`, con push de `v2`
- **Siguiente:** J1.4

### [J1.4] Jobs RAG_QUERY, RAG_SCENARIO y RAG_INDEXING · 16.12.2026
- **Agente:** Claude.
- El resultado tiene los campos de `RagResponseDTO`. Sin Pegasus no se crea ningún job: 503.
- Preguntas y escenarios en paralelo; la indexación, de una en una (dos podrían tocar la misma colección).
- Los tests que usaban `RAG_QUERY` como tipo sin handler usan ahora `MODELFORGE_TRAIN`, y `SerialCheckHandler` usa `POST_PROCESS`.
- **Commit:** `[J1.4] …`, con push de `v2`
- **Siguiente:** J1.3

### [J1.3] Rutas de `/rag` · 16.12.2026
- **Agente:** Claude.
- `PegasusRagResource`, `RagConversationResource` y `RagRunLogResource`. Una pregunta espera hasta 2 minutos; después responde 202 con el job.
- 200 = respuesta válida; 422 = Pegasus no acepta su propia respuesta, con el mismo cuerpo. `Location` nombra siempre el job.
- `POST /rag/runs/{jobId}/export` responde 409 hasta J5.
- **Commit:** `[J1.3] …`, con push de `v2`
- **Siguiente:** J1.5

### [J1.5] Sin Pegasus el servidor sigue en pie · 16.12.2026
- **Agente:** Claude.
- `NoPegasusTest` (todas las rutas) y `NoPegasusIT` (servidor en marcha): 503 `ENGINE_NOT_INSTALLED`, y `/health/ready` está `UP`.
- Build completo: 1713 tests y 56 IT, sin errores en el log.
- **Commit:** `[J1.5] …`, con push de `v2`
- **Siguiente:** J2.1

### [J2.1] Pegasus instalado en `~/.m2` · 16.12.2026
- **Agente:** Claude.
- `git pull --ff-only` y `mvn install` de MerLabRAG (`73891c8`), con permiso del usuario. El repositorio de Pegasus queda sin cambios.
- **Commit:** `[J2.1] …`, con push de `v2`
- **Siguiente:** J2.2

### [J2.2] Módulo `stackflow-adapter-pegasus` · 16.12.2026
- **Agente:** Claude.
- Completo: la distribución y los dos módulos de diagnóstico, sin exclusiones. El perfil se activa solo si el JAR está en `~/.m2`.
- Versiones: mandan las del BOM de Quarkus (Jackson 2.21, Netty 4.1, gRPC 1.81, Protobuf 4.35). LangChain4j 1.13.0. Comprobado en vivo con Qdrant y Neo4j.
- SLF4J elige el registro de Quarkus; `slf4j-simple` sigue en el classpath.
- `PegasusEngine` llama a `MiniServerRunner` por HTTP en un puerto libre de `localhost`. Sustituye a las clases de reparto del diseño (DA-024, punto 4).
- **Commit:** `[J2.2] …`, con push de `v2`
- **Siguiente:** J2.3

### [J2.3] Configuración de Pegasus · 16.12.2026
- **Agente:** Claude.
- `PegasusServerConfig` copia el perfil `local-ollama` con la dirección del Mac mini en `data/pegasus`, fuera de git. Pegasus lo lee con su propio mecanismo.
- Las contraseñas las lee solo Pegasus, de `config/local-secrets.properties` de esa carpeta. El usuario dio el archivo; los valores no se mostraron.
- Los tests de Maven nunca llaman al Mac mini, aunque la configuración local lo nombre.
- **Commit:** `[J2.3] …`, con push de `v2`
- **Siguiente:** J2.4

### [J2.4] Estado y `POST /admin/pegasus/reload` · 16.12.2026
- **Agente:** Claude.
- Sin Ollama, `DEGRADED`: las listas y los logs siguen. El estado vale 30 segundos.
- `POST /admin/pegasus/reload` (ADMIN) arranca uno nuevo y después cierra el anterior; si el nuevo no arranca, sigue el viejo. La pregunta en curso recibe su respuesta.
- **Commit:** `[J2.4] …`, con push de `v2`
- **Siguiente:** J2.5

### [J2.5] Pegasus de verdad en `/rag` · 16.12.2026
- **Agente:** Claude.
- `PegasusIT` con el servidor empaquetado y el Mac mini real: 7 pruebas en verde (modelo, Qdrant, pgvector, Neo4j, Redis, logs y recarga). Guía `guides/PEGASUS.md`.
- Adelantado de J3: `POST /rag/query` ya funciona con 200, 422, 503 y 504. El 504 se probó con un Ollama simulado que no contesta.
- Los 11 casos publicados con UserFactory no se cargan todavía: uno necesita MinIO, y Pegasus los carga todos o ninguno (J8.1). Los de la Biblia necesitan sus archivos en este PC.
- Verificado: 1723 tests con Pegasus, 1713 sin él, y 56 ITs en verde. Swagger no se abrió en el navegador.
- **Commit:** `[J2.5] …`, con push de `v2`
- **Siguiente:** J3.1

### [J3.1] Respuesta de Pegasus y decisión O1 · 16.12.2026
- **Agente:** Claude.
- `PegasusAnswers` (escrito en J2) lee el texto y los datos del MiniServer: respuesta, pasos, fuentes nombradas y errores. No juzga ni repara nada.
- O1: el MiniServer no recibe ningún modo, así que un alias no tendría efecto. Si el cliente manda `orchestrationMode`, 409. Se informó al usuario al final de J2; siguió con ROGER sin cambiarlo.
- **Commit:** `[J3.1] …`, con push de `v2`
- **Siguiente:** J3.2

### [J3.2] Los pasos de Pegasus en el job · 16.12.2026
- **Agente:** Claude.
- Los pasos de la pregunta son eventos de su job y están en `trace` de la respuesta. Pegasus los dice solo al final, no mientras trabaja.
- No hacen falta `CurrentJobContext`, `StackflowObservabilityBridge` ni `StackflowAuditSink`: Pegasus se llama por su MiniServer (DA-024, punto 4), que ya escribe su propio log.
- Las pruebas HTTP esperan ahora hasta 130 segundos, porque el servidor retiene una pregunta hasta dos minutos.
- **Commit:** `[J3.2] …`, con push de `v2`
- **Siguiente:** J3.3

### [J3.3] Reparto por caso de uso · 16.12.2026
- **Agente:** Claude.
- Sin código nuevo: el reparto por caso de uso ya lo hace el MiniServer, para todos los casos. Sustituye a `FlowUseCaseExecutor` y `RagUseCaseDispatcher`.
- **Commit:** `[J3.3] …`, con push de `v2`
- **Siguiente:** J3.4

### [J3.4] Pregunta de extremo a extremo · 16.12.2026
- **Agente:** Claude.
- `PegasusQueryTest`: Pegasus de verdad con un Ollama hecho por el test. Comprueba 200, 422, 503, 504 y el 409 de `orchestrationMode` en cada build con Pegasus.
- `PegasusIT`: 8 pruebas en verde con el Mac mini real.
- Modelo lento, probado aparte con el servidor empaquetado: 504 a los 60 segundos.
- `UseCaseResourceTest` fallaba desde que los números de proyecto de la base de pruebas empiezan por 5: el test cambiaba también parte del número. Corregido en el test.
- Verificado: 1724 tests con Pegasus, 1713 sin él, y 56 ITs en verde. Swagger no se abrió en el navegador.
- **Commit:** `[J3.4] …`, con push de `v2`
- **Siguiente:** J4.1

### [J4.1] Inventario de casos de uso de Pegasus · 16.12.2026
- **Agente:** Claude.
- Los 72 casos se preguntaron de verdad con el Mac mini. Todos llegan a su runner; el reparto lo hace el MiniServer.
- Los 33 de exégesis y 3 de imagen o audio leen archivos que hoy solo están en la Mac: 422 con el nombre del archivo. La guía explica cómo copiarlos.
- **Commit:** `[J4.1] …`, con push de `v2`
- **Siguiente:** J4.2

### [J4.2] Casos de uso por familia · 16.12.2026
- **Agente:** Claude.
- Sin código nuevo de producción: los executors del diseño los sustituye el MiniServer (DA-024, punto 4). Una pregunta cada vez, como él.
- `PegasusIT` pregunta a Document, Music, Multimodal y Technical Tests, además de RAG QA. Exégesis no, porque sus archivos son del usuario.
- Los módulos de diagnóstico están en el servidor, pero el perfil `local-ollama` de Pegasus no tiene casos de uso con ellos.
- Defecto de Pegasus, solo anotado: su comprobación de Qdrant no cierra una conexión y ensucia el log.
- **Commit:** `[J4.2] …`, con push de `v2`
- **Siguiente:** J4.3

### [J4.3] Conversaciones y logs · 16.12.2026
- **Agente:** Claude.
- El MiniServer no guarda las conversaciones de las preguntas: las rutas lo dicen (`MEMORY_NOT_CONFIGURED`, 409). Por eso no hay nada que listar en Redis ni prefijo que confirmar. Decidido antes por el usuario: sin memoria en Pegasus.
- Los logs se leen en lista, con sus pasos, como texto y analizados; probado con una pregunta real. `PegasusIT`: 15 pruebas en verde.
- No cambió código de producción desde J3.4, así que no se repitieron los 1724 y 1713 tests.
- **Commit:** `[J4.3] …`, con push de `v2`
- **Siguiente:** J4.4

### [J4.4] Indexar archivos propios: análisis (sin terminar) · 16.12.2026
- **Agente:** Claude.
- Pegasus indexa archivos solo al publicar un caso de uso con UserFactory (`/user-factory/analyze` y `/publish`), y publicar exige MinIO. No hay otra llamada, y no se escribe un indexador propio.
- Propuesta, por decidir: `POST /rag/indexing` hace ese camino entero con los archivos de `/files`, y `collection` es el nombre del caso de uso que después se pregunta.
- Bloqueado: MinIO corre en la Mac, pero solo escucha en `127.0.0.1`. Es el mismo requisito que J8.1. `POST /rag/indexing` sigue en 409.
- **Commit:** `[J4.4] …`, con push de `v2`
- **Siguiente:** J5.1

### [J4.4] Indexar archivos propios · 16.12.2026
- **Agente:** Claude.
- Decisión del usuario (16.12.2026): indexar crea también el caso de uso. MinIO quedó alcanzable desde este PC; el usuario puso las cinco variables de Pegasus con `setx`.
- `PegasusFactory` llama a `/user-factory/analyze` y `/publish` del MiniServer. Antes se comprueban los archivos, el nombre y las opciones. Un nombre que ya existe da 409.
- Con MinIO y las variables aparecen los 11 casos que el usuario publicó con UserFactory: 83 en total, 84 con el ejemplo.
- Seguridad: `POST /jobs` dejaba a un ANALYST indexar; ahora pide ADMIN, como `/rag/indexing`.
- Probado con el Mac mini real: `ejemplo-manuales-bomba`, con dos manuales de `docs/v2/examples/rag`. Los trozos están bien en Qdrant y Pegasus los encuentra; `llama3.2:3b` contestó que no tiene bastante información. Es cosa del modelo y no se repara.
- Este commit lleva también el código de producción de J5, porque comparte clases.
- **Commit:** `[J4.4] …`, con push de `v2`
- **Siguiente:** J5.1

### [J5.1] `RagResultExporter` · 16.12.2026
- **Agente:** Claude.
- Archivo: JSON con todo o CSV con las fuentes. Dataset: solo números, leídos con los importadores que ya existen.
- **Commit:** `[J5.1] …`, con push de `v2`
- **Siguiente:** J5.2

### [J5.2] `POST /rag/runs/{jobId}/export` · 16.12.2026
- **Agente:** Claude.
- Solo un `RAG_QUERY` o `RAG_SCENARIO` propio con respuesta; si no, 409. Sin números para un dataset, 422 y el consejo de usar `FILE`.
- El código está en el commit de J4.4. El dataset nace con origen `JOB` y el id del job.
- **Commit:** `[J5.2] …`, con push de `v2`
- **Siguiente:** J5.3

### [J5.3] De Pegasus a un pipeline · 16.12.2026
- **Agente:** Claude.
- `PegasusQueryTest`: una respuesta con una tabla se guarda como dataset y como archivo, y un pipeline carga los dos (`DATASET` y `TEXT`).
- Verificado: 1734 tests con Pegasus, 1719 sin él y 56 ITs; `PegasusIT` con 16 pruebas contra el Mac mini. Swagger no se abrió en el navegador.
- **Commit:** `[J5.3] …`, con push de `v2`
- **Siguiente:** J6.1

### [J6.1] Paridad con el miniserver de Pegasus · 16.12.2026
- **Agente:** Claude.
- Las 8 pruebas cubren las filas de RU §5.6 y pasan contra el Mac mini: salud, flujos, casos, preguntas, escenarios, órdenes, última ejecución y logs.
- `/` y `/ui` no aplican (FlowScope). `/user-factory/*` no está en la tabla: llega con J7 y J8.
- La consola opcional `POST /admin/console` del diseño no existe: cada orden es una pregunta a un caso de uso, por `/rag/query` o `/jobs`.
- **Commit:** `[J6.1] …`, con push de `v2`
- **Siguiente:** J6.2

### [J6.2] Sin Pegasus, sin regresión · 16.12.2026
- **Agente:** Claude.
- Sin Pegasus, `/rag` responde 503 `ENGINE_NOT_INSTALLED` y MerLabCore sigue funcionando.
- Verificado: 1734 tests con Pegasus, 1719 sin él y 56 ITs; `PegasusIT` y `PegasusParityIT` con 24 pruebas contra el Mac mini. Swagger no se abrió en el navegador.
- **Commit:** `[J6.2] …`, con push de `v2`
- **Siguiente:** J7.1

### [J7.1] Catálogo de UseCase Factory · 17.12.2026
- **Agente:** Claude.
- `PegasusFactory` es ahora el adaptador de `UseCaseFactoryPort`; `PegasusProducer` ofrece los dos puertos con el mismo motor.
- El catálogo trae plantillas, pasos de recetas, lenguajes y tipos de script. Los informes ya publicados que Pegasus mete en esa respuesta se dejan para J10.
- Este commit lleva también el código de J7.2, porque comparte clases.
- **Commit:** `[J7.1] …`, con push de `v2`
- **Siguiente:** J7.2

### [J7.2] Borrador analizado · 17.12.2026
- **Agente:** Claude.
- Contesta 201 sin job: analizar no usa modelos y no espera a las preguntas. Solo ADMIN. El código está en el commit de J7.1.
- Con MinIO el borrador queda guardado (`publishable=true`); sin MinIO solo se analiza.
- Pegasus no lista ni borra borradores: los que no se publican se quedan en MinIO.
- **Commit:** `[J7.2] …`, con push de `v2`
- **Siguiente:** J7.3

### [J7.3] Prueba con el Mac mini · 17.12.2026
- **Agente:** Claude.
- La hizo el agente: dos manuales de `docs/v2/examples/rag` analizados, guardados en MinIO y sin caso de uso nuevo. Cada ejecución de `PegasusIT` deja un borrador pequeño en MinIO.
- Verificado: 1736 tests con Pegasus, 1719 sin él y 56 ITs; 25 pruebas contra el Mac mini. Swagger no se abrió en el navegador.
- **Commit:** `[J7.3] …`, con push de `v2`
- **Siguiente:** J8.1
### [J8.1] MinIO alcanzable · 17.12.2026
- **Agente:** Claude.
- Ya estaba hecho en J4.4 por el usuario: puerto 9000 abierto en el Mac mini y las variables `PEGASUS_MINIO_…`. `GET /rag/factory/catalog` contesta `publishing=true`.
- **Commit:** `[J8.1] …`, con push de `v2`
- **Siguiente:** J8.2
### [J8.2] Publicar y listar · 17.12.2026
- **Agente:** Claude.
- Un job `RAG_INDEXING` con `draftId`. `target`: QDRANT, NEO4J o HYBRID. La lista solo trae los casos hechos con UseCase Factory.
- Los 404 y 422 de Pegasus se entregan como tales, no como 503.
- Este commit lleva también el código de J8.3, J9, J10 y J11, porque comparte clases.
- **Commit:** `[J8.2] …`, con push de `v2`
- **Siguiente:** J8.3
### [J8.3] Borrar un caso publicado · 17.12.2026
- **Agente:** Claude.
- Probado con el Mac mini: un caso propio en HYBRID, publicado, preguntado, desactivado y limpiado. El código está en el commit de J8.2.
- Un `confirm` equivocado da 400; limpiar un caso activo, 409; un caso de Pegasus, 404. Los casos del usuario no se tocaron.
- **Commit:** `[J8.3] …`, con push de `v2`
- **Siguiente:** J9.1
### [J9.1] Publicar con una receta · 17.12.2026
- **Agente:** Claude.
- Sin `templateId`, una receta usa `document.compose:v1`. Swagger trae la receta de Research Report lista para cambiarla. El código está en el commit de J8.2.
- **Commit:** `[J9.1] …`, con push de `v2`
- **Siguiente:** J9.2
### [J9.2] Comprobar una receta · 17.12.2026
- **Agente:** Claude.
- Comprueba la librería; no publica nada ni ejecuta scripts. Probado con el Mac mini, la receta buena y una que no empieza por una pregunta.
- **Commit:** `[J9.2] …`, con push de `v2`
- **Siguiente:** J10.1
### [J10.1] Docker y las tres imágenes · 17.12.2026
- **Agente:** Claude.
- Lo hizo el agente: Docker Desktop arrancado y `pegasus-groovy-worker:m70`, `pegasus-graaljs-worker:m70` y `pegasus-graalpy-worker:m70` construidas desde `MerLabRAG/tools`, sin cambiar nada allí.
- Docker Desktop tiene que estar abierto para usar scripts; sin scripts no hace falta.
- **Commit:** `[J10.1] …`, con push de `v2`
- **Siguiente:** J10.2
### [J10.2] Cambiar el script de un informe · 17.12.2026
- **Agente:** Claude.
- Probado en Docker con un script de Python: publicado, preguntado, cambiado, preguntado otra vez y recuperado. El código está en el commit de J8.2.
- Groovy y JavaScript usan el mismo camino; no se probaron en vivo.
- **Commit:** `[J10.2] …`, con push de `v2`
- **Siguiente:** J10.3
### [J10.3] Scripts en una receta · 17.12.2026
- **Agente:** Claude.
- Probado con el Mac mini y Docker: un script de Python entre la pregunta y el resumen.
- **Commit:** `[J10.3] …`, con push de `v2`
- **Siguiente:** J11.1
### [J11.1] Herramientas · 17.12.2026
- **Agente:** Claude.
- Las herramientas usan las mismas carpetas que Pegasus. Los nombres de sus parámetros están escritos en `PegasusTools`, porque la librería no los da. El código está en el commit de J8.2.
- **Commit:** `[J11.1] …`, con push de `v2`
- **Siguiente:** J11.2
### [J11.2] Los archivos de Pegasus en `/files` · 17.12.2026
- **Agente:** Claude.
- Cada archivo sale como `artifact` de tipo `FILE` con su referencia. Solo se toman archivos de la carpeta de Pegasus.
- **Commit:** `[J11.2] …`, con push de `v2`
- **Siguiente:** J11.3
### [J11.3] Imagen y sonido · 17.12.2026
- **Agente:** Claude.
- Probado con el Mac mini: Pegasus dibuja una nota y la lee; hace un tono y lo reconoce. `m58a-ext-audio-model-note-recognition` usa el mismo camino; no se probó en vivo.
- Verificado: 1748 tests con Pegasus, 1723 sin él y 56 ITs; 31 pruebas contra el Mac mini. Swagger no se abrió en el navegador.
- **Commit:** `[J11.3] …`, con push de `v2`
- **Siguiente:** K1.1
### [K1.1] Métricas para Prometheus · 17.12.2026
- **Agente:** Claude.
- `quarkus-micrometer-registry-prometheus`. Cada número de `GET /admin/metrics` sale como `stackflow_…`, junto a los de Quarkus.
- `SocketLoginFilter` se llama ahora `RouteLoginFilter`: además de los WebSockets protege `/q/metrics` (DA-025).
- Este commit lleva también el código de K1.2 y parte de K2, porque comparte clases.
- **Commit:** `[K1.1] …`, con push de `v2`
- **Siguiente:** K1.2
### [K1.2] `MonitorServiceBean` · 17.12.2026
- **Agente:** Claude.
- Cada parte cuenta lo suyo (`MetricSource`). Si la base de datos está apagada, los demás números siguen saliendo. El código está en el commit de K1.1.
- **Commit:** `[K1.2] …`, con push de `v2`
- **Siguiente:** K1.3
### [K1.3] `GET /admin/metrics` · 17.12.2026
- **Agente:** Claude.
- Con ejemplo en Swagger y prueba de caja negra (`MonitorIT`). La clase tiene también `GET /admin/components` (K2.1).
- **Commit:** `[K1.3] …`, con push de `v2`
- **Siguiente:** K1.4
### [K1.4] Alertas del servidor · 17.12.2026
- **Agente:** Claude.
- Memoria, fallos y colas: tres ejemplos listos en `POST /alert-rules`. Solo ADMIN. El servidor mira cada 15 s.
- La prueba hace saltar una alerta de memoria en el servidor, con su tiempo de descanso.
- **Commit:** `[K1.4] …`, con push de `v2`
- **Siguiente:** K2.1
### [K2.1] `GET /admin/components` · 17.12.2026
- **Agente:** Claude.
- Cada parte se comprueba al preguntar. Mensajería sale `NOT_INSTALLED`: el servidor no necesita un broker. Nunca muestra usuarios ni contraseñas. El código está en los commits de K1.1 y K1.3.
- **Commit:** `[K2.1] …`, con push de `v2`
- **Siguiente:** K2.2
### [K2.2] Logs en JSON · 17.12.2026
- **Agente:** Claude.
- Los hilos que ayudan a un job por partes llevan los mismos números. Comprobado con el servidor empaquetado: cada línea es un JSON con `correlationId`; `jobId` lo comprueba `JobResourceTest`.
- **Commit:** `[K2.2] …`, con push de `v2`
- **Siguiente:** K2.3
### [K2.3] Eventos documentados · 17.12.2026
- **Agente:** Claude.
- Es la guía de este servidor; no contiene nada de los documentos de FlowScope (DA-025).
- Verificado: 1763 tests con Pegasus, 1738 sin él y 59 ITs. Swagger no se abrió en el navegador, y Prometheus no se instaló: solo se leyó su texto.
- **Commit:** `[K2.3] …`, con push de `v2`
- **Siguiente:** L1.1
### [H3.5] El programa del Mac mini y la prueba real · 17.12.2026
- **Agente:** Claude. Instalado en Archi por el usuario.
- Un archivo de Python sin librerías, fuera del repositorio (`StackFlowServer\modelforge-mac`, con `instalar.cmd`). Muestra los modelos de Ollama y las fichas `model.json`; arranca solo con el usuario del Mac.
- El módulo `stackflow-adapter-modelforge` se compila siempre. Los tests no llaman nunca al Mac mini, aunque la configuración local lo nombre.
- Probado con el servidor empaquetado y la configuración real: `/modelforge/status` alcanza el Mac y `/modelforge/models` da sus 8 modelos.
- Verificado: 1773 tests con Pegasus y ModelForge, 1738 sin ellos y 59 ITs. Swagger no se abrió en el navegador.
- **Commit:** `[H3.5] …`, con push de `v2`
- **Siguiente:** L1.1
### [L1.1] Módulo `stackflow-plugin-api` · 17.12.2026
- **Agente:** Claude.
- `OperationPlugin` añade operaciones e `ImporterPlugin` formatos. La única dependencia es `stackflow-domain`; una regla ArchUnit lo vigila.
- El ejemplo (L1.5) va también en este commit.
- **Commit:** `[L1.1] …`, con push de `v2`
- **Siguiente:** L1.2
### [L1.2] Tabla `plugins` · 17.12.2026
- **Agente:** Claude.
- V023: nombre único, SHA-256 aprobado, estado y motivo si falla.
- **Commit:** `[L1.2] …`, con push de `v2`
- **Siguiente:** L1.3
### [L1.3] `PluginManagerServiceBean` · 17.12.2026
- **Agente:** Claude.
- Con jars hechos en la prueba: otro SHA-256, jar cambiado en la carpeta, jar que falta, operación repetida, clase que no es un plugin y un plugin que mira donde no debe.
- DA-026.
- **Commit:** `[L1.3] …`, con push de `v2`
- **Siguiente:** L1.4
### [L1.4] Operaciones y formatos de los plugins · 17.12.2026
- **Agente:** Claude.
- Una operación de un plugin se puede mezclar con las de MerLabCore en una misma expresión. El resultado de un plugin se comprueba.
- **Commit:** `[L1.4] …`, con push de `v2`
- **Siguiente:** L1.5
### [L1.5] `/admin/plugins` y el ejemplo · 17.12.2026
- **Agente:** Claude.
- Registrar, activar, desactivar y borrar, solo ADMIN. `PluginResourceTest` y `PluginIT` usan el jar de verdad del ejemplo.
- Verificado: 1786 tests con Pegasus y ModelForge, 1751 sin ellos y 60 ITs. Swagger no se abrió en el navegador.
- **Commit:** `[L1.5] …`, con push de `v2`
- **Siguiente:** M1.1
### [M1.1] Matriz endpoint → prueba · 17.12.2026
- **Agente:** Claude.
- Medida en los logs del servidor, no escrita a mano: `docs/v2/tools/api_docs.py`.
- Pruebas nuevas: `DataIT`, `AlertsIT`, `ArchivesIT`; más casos en otras ocho.
- En dos endpoints de conversaciones de Pegasus la respuesta correcta es 409.
- **Commit:** `[M1.1] …`, con push de `v2`
- **Siguiente:** M1.2
### [M1.2] Todo con y sin motores · 17.12.2026
- **Agente:** Claude.
- Encontrado y arreglado: dos jobs creados en el mismo segundo salían en cualquier orden. V024 guarda las milésimas.
- Con motores y el Mac mini: 1789 tests y 97 ITs (2 no aplican). Una expectativa de `PegasusIT` estaba mal; corregida, sus 24 pruebas de Pegasus pasan. Sin motores: 1756 tests (2 no aplican) y 88 ITs (23 no aplican).
- **Commit:** `[M1.2] …`, con push de `v2`
- **Siguiente:** M1.3
### [M1.3] Carga y límites · 17.12.2026
- **Agente:** Claude.
- Unas 370 peticiones por segundo, 23 jobs por segundo y 90 ventanas de stream por segundo, sin errores. Una sola medición, en este PC.
- **Commit:** `[M1.3] …`, con push de `v2`
- **Siguiente:** M2.1
### [M2.1] Guía de la API y Postman · 17.12.2026
- **Agente:** Claude.
- Las escribe `docs/v2/tools/api_docs.py` desde OpenAPI, con los mismos ejemplos que Swagger. La colección no se importó en Postman: no está instalado.
- **Commit:** `[M2.1] …`, con push de `v2`
- **Siguiente:** M2.2
### [M2.2] Guía de instalación · 17.12.2026
- **Agente:** Claude.
- El arranque con `java -jar` se probó como está escrito. La instalación desde cero en otro PC no se probó.
- **Commit:** `[M2.2] …`, con push de `v2`
- **Siguiente:** M2.3
### [M2.3] Revisión de seguridad · 17.12.2026
- **Agente:** Claude.
- `AccessTest` llama a todos los endpoints sin login y a los de administración con otros roles.
- Arreglado: el login ya no deja saber si un usuario existe; dos cabeceras para navegadores.
- Quedan escritos tres puntos para antes de abrir el servidor a internet: HTTPS, límite de intentos de login y duración del token. Son decisiones del usuario.
- **Commit:** `[M2.3] …`, con push de `v2`
- **Siguiente:** M3.1
### [M3.1] Versión 2.0.0 · 17.12.2026
- **Agente:** Claude.
- Los 22 POM, `CHANGELOG.md` y README. M3.2 (tag) y M3.3 (rama por defecto) esperan al usuario.
- **Commit:** `[M3.1] …`, con push de `v2`
- **Siguiente:** M3.2
### [M4.1] Qué funciones llevan ejemplo · 17.12.2026
- **Agente:** Claude.
- La lista del roadmap, más el modelo y el caso de Pegasus que ya existían, una regla de memoria y un horario apagado.
- **Commit:** `[M4.1] …`, con push de `v2`
- **Siguiente:** M4.2
### [M4.2] Ejemplos en `stackflowdb` · 17.12.2026
- **Agente:** Claude.
- El primer juego (16.12.2026) sigue ahí y se ejecutó entero. Nuevo: referencia en los tres escenarios, la regla 29 y el horario 96.
- Kraken y Binance dieron precios reales. El caso de Pegasus contesta, pero `llama3.2:3b` dice que no hay bastante información.
- **Commit:** `[M4.2] …`, con push de `v2`
- **Siguiente:** M4.3
### [M4.3] Lista de ejemplos · 17.12.2026
- **Agente:** Claude.
- Swagger se abrió en el navegador: 192 endpoints, versión 2.0.0, sin errores. Los ejemplos se probaron por la API, no con clics.
- **Commit:** `[M4.3] …`, con push de `v2`
- **Siguiente:** M3.2
### [M3.2] Tag `v2.0.0` · 17.12.2026
- **Agente:** Claude.
- Aprobado por el usuario el 17.12.2026. El tag señala este commit.
- **Commit:** `[M3.2] …`, con push de `v2`
- **Siguiente:** M3.3
### [M3.3] Rama por defecto en GitHub · 17.12.2026
- **Agente:** Claude.
- Decisión del usuario, 17.12.2026: GitHub sigue enseñando `main`. Se trabaja en `v2`.
- **Commit:** `[M3.3] …`, con push de `v2`
- **Siguiente:** UC1.1
### [M5.3] Sin rojos en NetBeans y Project Group · 17.12.2026
- **Agente:** Claude.
- Confirmado por el usuario el 17.12.2026. A cinco módulos les faltaba `nb-configuration.xml` (Java 21).
- **Commit:** `[M5.3] …`, con push de `v2`
- **Siguiente:** UC1.1
### [UC1.5] Operaciones del stack para indicadores · 17.12.2026
- **Agente:** Claude.
- Pedidas por el usuario al probar UC1.1: `dup`, `swap`, `over`, `drop`, `rot`, `abs`, `sqrt`, `shift`, `last`, y `+ - * /` con un número.
- RSI, Bollinger, dos medias, MACD y momento, con 164 minutos grabados de Dukascopy, coinciden con una cuenta aparte. RSI, posición en las bandas, cruce y ARIMA menos el precio, también en streams, sin errores.
- Verificado: 1797 tests con motores, 1764 sin ellos (2 no aplican); 97 ITs con el Mac mini (2 no aplican) y 88 sin motores (23 no aplican). Swagger no se abrió en el navegador.
- **Commit:** `[UC1.5] …`, con push de `v2`
- **Siguiente:** UC1.1
### [UC1.1] Cómo llegan los precios y qué se calcula · 17.12.2026
- **Agente:** Claude.
- Decisión del usuario, 17.12.2026: «Dos medias» de EUR/USD. Un precio por minuto, media de 5 menos media de 20, aviso `REVIEW`, sin órdenes.
- Ingesta por `POST /streams/{id}/events` con una API key. En el REST faltaban operaciones del stack (UC1.5); en `merlab-trading`, un programa que envíe los precios (UC1.2).
- **Commit:** `[UC1.1] …`, con push de `v2`
- **Siguiente:** UC1.2
### [UC1.2] Precios de la cuenta demo · 17.12.2026
- **Agente:** Claude.
- Autorizado por el usuario. `PriceFeedMain` en `merlab-trading` (T9.1.1), sin órdenes; su SDK no entra en el servidor.
- Probado el 17.12.2026, 26 minutos: 5399 ticks, 26 precios enviados, ninguno perdido, una desconexión recuperada sola.
- **Commit:** `[UC1.2] …`, con push de `v2`
- **Siguiente:** UC1.3
### [UC1.3] De los precios al aviso · 17.12.2026
- **Agente:** Claude.
- Guardado en `stackflowdb`: proyecto 545, stream 76, regla 40. El stream queda parado.
- Con los precios en vivo: 7 resultados, iguales a una cuenta aparte, y el aviso `REVIEW`.
- Para UC1.4: el aviso se repite mientras la condición se cumple (como mucho una vez por hora); no hay un aviso solo en el momento del cruce.
- Solo cambió documentación en este repositorio; no se repitieron sus tests.
- **Commit:** `[UC1.3] …`, con push de `v2`
- **Siguiente:** UC1.4
### [UC1.4] Alertas en el momento del cruce · 17.12.2026
- **Agente:** Claude.
- Decisión del usuario: avisar solo en el cruce, hacia arriba y hacia abajo, en `GET /alerts`, con un precio por minuto. `CROSS_UP` y `CROSS_DOWN`; V025 ensancha `rule_condition`.
- El usuario probó UC1 en vivo el 17.12.2026: de su cuenta demo a su primera alerta (18:49).
- Con 164 minutos grabados de Dukascopy: 6 cruces contados a mano, 6 avisos en las mismas ventanas. Stream 76: regla 40 hacia arriba, 44 hacia abajo.
- Para MerLabCore quedan los puntos de `ACOMODO_MERLABCORE.md` §14; en el adaptador no falta nada.
- Orden acordado con el usuario: N1 y N2, cerrar el REST, y después los proyectos de operaciones y del frontend. H4 espera a ModelForge.
- Verificado: 1799 tests con motores, 1766 sin ellos (2 no aplican); 97 ITs con el Mac mini (2 no aplican) y 88 sin motores (23 no aplican). Swagger no se abrió en el navegador.
- **Commit:** `[UC1.4] …`, con push de `v2`
- **Siguiente:** N1.1
### [N1.1] Requisitos de Merlynix · 17.12.2026
- **Agente:** Claude.
- A partir de la gramática de 2025 (`merlynx-core`) y de los cálculos de trading y audio. El usuario eligió nombre, estilo y contenido de la primera versión.
- La propuesta de gramática para N1.2 se comprobó con ANTLR 4.13: cuatro programas correctos y uno con un error. Ningún nombre choca con las 383 operaciones.
- **Commit:** `[N1.1] …`, con push de `v2`
- **Siguiente:** N1.2
### [N1.2] Gramática y significado · 17.12.2026
- **Agente:** Claude.
- Aprobado por el usuario el 17.12.2026, con `for`, `while` y `break` y un tope de 10 000 vueltas. Comprobada con ANTLR 4.13 y seis programas.
- **Commit:** `[N1.2] …`, con push de `v2`
- **Siguiente:** N2.1
### [N2.1] Leer y ejecutar programas · 17.12.2026
- **Agente:** Claude.
- Módulo nuevo en Java puro con ANTLR 4.13.2: gramática, comprobaciones con línea y columna, e intérprete. Las señales las calcula `MerlynixEngine`, no el módulo.
- Topes: 10 000 vueltas, 1 000 000 de instrucciones y 50 000 caracteres. Una función no puede llamarse a sí misma, tampoco a través de otra.
- Verificado: 50 tests del módulo, reglas de arquitectura y arranque del servidor.
- **Commit:** `[N2.1] …`, con push de `v2`
- **Siguiente:** N2.2

### [N2.2] Merlynix en pipelines, jobs y streams · 17.12.2026
- **Agente:** Claude.
- Paso `{"kind":"MERLYNIX","operation":"nombre","params":{"code":"…"}}`. No se traduce a otros pasos: lo ejecuta el intérprete. Sirve en proyectos, escenarios, casos de uso, jobs y streams.
- `alert` llega a `GET /alerts` sin regla (V026: esos campos pueden faltar) y sale en el resultado y los eventos del job.
- Un programa no se ejecuta por partes (`batch`): vería cada parte sola.
- Verificado: 9 tests de `MerlynixSteps`, un stream con 2 cruces contra la cuenta a mano y el ejemplo de Swagger guardado y ejecutado con la MerLabCore real.
- **Commit:** `[N2.2] …`, con push de `v2`
- **Siguiente:** N2.3

### [N2.3] Guardar y probar programas por REST · 17.12.2026
- **Agente:** Claude.
- `GET|POST /merlynix/programs`, `GET|PUT|DELETE /merlynix/programs/{id}`: el texto se revisa al guardar; un error dice línea y columna. La respuesta dice qué entradas, parámetros, salidas y funciones tiene.
- Todos los analistas ven todos los programas; solo quien lo creó o un ADMIN lo cambia o borra. El nombre es único (409).
- `POST /merlynix/run`: ejecuta en el momento un texto o un programa guardado, como mucho 60 segundos.
- Un paso de pipeline o de caso de uso con `"operation":"program:3"` y sin `code` copia el texto al guardarse: la versión guardada calcula siempre igual aunque el programa cambie.
- Verificado: todos los ejemplos de Swagger se guardan y se ejecutan con la MerLabCore real; el `for` y las medias contra la cuenta a mano.
- **Commit:** `[N2.3] …`, con push de `v2`
- **Siguiente:** N2.4

### [N2.4] Funciones propias como operaciones · 17.12.2026
- **Agente:** Claude.
- `function smooth` del programa `averages` es la operación `averages.smooth`: en `GET /operations?source=MERLYNIX`, en el stack, en pipelines y en otros programas.
- Las reciben `OperationExtensions`, la misma puerta que las operaciones de los plugins. Cuenta siempre la función guardada en ese momento; al borrar el programa, desaparece.
- Programas que se llaman unos a otros sin fin se paran (16 niveles). Una función usada así no puede usar `save` y tiene 60 segundos.
- Crear, cambiar y borrar un programa queda en `GET /history?entity=MERLYNIX`.
- Guía nueva `guides/MERLYNIX.md`; `API.md` y Postman al día: 198 endpoints.
- Verificado: 1869 tests con todos los motores y 1836 sin ellos (2 saltados). Contra el servidor empaquetado, los 88 ITs sin motores y los 97 con motores: 36 de ellos, los de Pegasus, en una segunda vuelta con el Mac mini.
- **Commit:** `[N2.4] …`, con push de `v2`
- **Siguiente:** H4.1

### [FS1] FlowScope dentro del servidor · 18.12.2026
- **Agente:** Claude. Aprobado por el usuario en la sesión de FlowScope («ROGER, Quarkus»).
- `FlowScopePage` sirve en `/stackflow/flowscope/` la carpeta de `stackflow.flowscope.dir`. Con **Run** en NetBeans es `flow-scope/flowscope-ui/dist-server`; con el jar hay que poner el ajuste.
- La página se abre sin login; los datos los protege el REST. Una dirección que no es un archivo da `index.html`; un archivo que falta en `assets/`, 404.
- El ajuste **no** se lee de la base de datos: lo que hay en esa carpeta lo ve cualquiera, así que no se puede cambiar por REST.
- Una página nueva se ve sin reiniciar. Sin la carpeta, el servidor arranca igual.
- Verificado: 36 tests (`FlowScopePageTest`, `CorsTest`, `ArchitectureTest`), también con rutas que intentan salir de la carpeta. Con el jar y la página real: archivos, login y WebSocket con el mismo origen. Sin la regresión completa. En el navegador lo prueba la sesión de FlowScope.
- **Commit:** `[FS1] …`, con push de `v2`
- **Siguiente:** H4.1

### [FS2] Seis peticiones de FlowScope · 21.12.2026
- **Agente:** Claude. Elegidas por el usuario (1 a 4, 6 y 8 de su lista).
- **Errores sin clase de Java:** solo salía en desarrollo. Los errores propios ya no la llevan; los inesperados sí, en desarrollo.
- **`Location`** se puede leer desde el navegador (`CorsPolicy`).
- **Trabajo fallido:** el mensaje dice qué valor está mal (`WorkerServiceBean.reason`). Va en `message`; la base de datos solo guarda el mensaje, y `details` sigue vacío.
- **`GET /jobs?correlationId=`**: filtro exacto, `schedule-<id>` para un horario.
- **`"signal:12"` en un algoritmo**, en `params` y en `data` de una acción. Solo señales propias, como en el stack. Si no existe, 404.
- **`POST /projects/{id}/pipeline/trace`**: pasos sin guardar, y la pila después de cada uno. No guarda nada. Si un paso falla, la respuesta acaba en él, con su mensaje. Como mucho 60 segundos y los valores de una pila.
- Verificado: 924 tests de los módulos cambiados y 123 `@QuarkusTest` elegidos; las seis peticiones en vivo, con la MerLabCore real. Sin la regresión completa.
- **Commit:** `[FS2] …`, con push de `v2`
- **Siguiente:** H4.1

### [FS3] Pregunta de ejemplo de cada caso de Pegasus · 21.12.2026
- **Agente:** Claude. Elegida por el usuario en la sesión de FlowScope.
- Campo opcional `exampleQuestion` en `GET /rag/usecases`. Pegasus ya lo daba; el REST solo lo pasa. Sin pregunta, el campo no sale.
- Verificado con el Pegasus real: 87 casos, los 87 con pregunta, también los publicados (`example-pump-manuals`). 592 tests de los módulos cambiados y 16 `@QuarkusTest`. Sin la regresión completa ni los ITs.
- **Commit:** `[FS3] …`, con push de `v2`
- **Siguiente:** H4.1

### [FS4] Borradores con carpetas · 21.12.2026
- **Agente:** Claude. Aprobada por el usuario en la sesión de FlowScope.
- `POST /rag/factory/drafts` acepta `files` (`fileId` y `path` opcional) en lugar de `fileIds`; una de las dos, no ambas. Los nombres repetidos se miran por la ruta completa. Rutas rechazadas: más de 1024 caracteres, `\`, `:`, caracteres de control y partes vacías, `.` o `..`.
- Verificado con el Pegasus real: dos `manual.md` en carpetas distintas y las rutas en `documents[].path`.
- **No se cumple en Windows, por Pegasus:** los enlaces entre archivos con carpeta salen `OUTSIDE_FOLDER`. `DocumentCorpusAnalyzer.resolve` normaliza con `Path`, que en Windows escribe `\`. Pegasus no se cambia desde aquí.
- 502 tests de los módulos cambiados y 17 `@QuarkusTest`. Sin la regresión completa ni los ITs.
- **Commit:** `[FS4] …`, con push de `v2`
- **Siguiente:** H4.1

### [FS5] Versión base de FlowScope: señales ajenas, conexiones y ejemplos en inglés · 21.12.2026
- **Agente:** Claude. Decidido por el usuario: un ADMIN puede calcular con los datos de otras personas.
- `DataManagerService.load(username, ref)` mira si el usuario es ADMIN hoy. Vale para `/stack/evaluate`, las sesiones y `"signal:12"` en un algoritmo. Los demás siguen con 404.
- Una conexión sin contraseña que la base de datos rechaza lo dice, en lugar de solo «GSS-API authentication exception».
- `SETUP.md`: cómo crear `stackflow.dbconnections.secret`, en Windows y en el Mac mini, sin que salga en pantalla.
- Los 32 nombres y descripciones de ejemplo de `stackflowdb`, en inglés; los números no cambian. Fuera de git: `claude-tools/examples-english` tiene los textos nuevos y los antiguos (`before.tsv`).
- Verificación: 236 tests elegidos en verde (stack, algoritmos, pipelines, escenarios, conexiones, arquitectura) y el aviso de conexión en vivo. Sin la regresión completa.
- **Commit:** `[FS5] …`, con push de `v2`
- **Siguiente:** H4.1

### [FS6] Contraseña propia y sesiones · 21.12.2026
- **Agente:** Claude. Decidido por el usuario: 24 horas como máximo desde el login, y las claves API siguen valiendo al cambiar la contraseña.
- `PUT /users/me/password` con `{currentPassword, newPassword}`. Si la actual es falsa, 400 en `currentPassword`. Responde como el login, con un token nuevo. Queda en el historial.
- `POST /auth/refresh`: token nuevo a cambio de uno válido, con los roles de la base de datos. Cerca de las 24 horas, `expiresAt` llega antes. Después, 401. Con una clave API, los dos dan 403.
- `V028`: `users.sessions_from`. El token lleva ese valor (`ses`) y la hora del login (`auth_time`); uno con un valor menor ya no vale. Los tokens anteriores a este paso siguen valiendo hasta que caducan o cambia la contraseña.
- `SessionGate` guarda los valores en memoria, porque el filtro corre en hilos que no pueden esperar a la base de datos. Cuenta al momento en este servidor; en otro con la misma base de datos, en 30 segundos.
- Un WebSocket ya abierto sigue abierto: el login se mira solo al abrirlo.
- Verificación: regresión completa, 1900 tests en verde. 64 ITs en verde contra la app en marcha; los 24 de Pegasus con el Mac mini no se pasaron. Los tres pedidos, probados en vivo.
- **Commit:** `[FS6] …`, con push de `v2`
- **Siguiente:** H4.1
