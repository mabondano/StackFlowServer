# Instrucciones para agentes (Codex, Claude)

Este repositorio, en la rama `v2`, es la implementación nueva de **StackFlowServer**: la runtime REST (Quarkus 3.40 LTS, Java 21; DA-006) de **MerLabCore** (stack RPN + ML sobre señales y datos; primeras aplicaciones: audio y trading). **PegasusRAG** y **ModelForge** (remoto, Mac mini) son motores opcionales y separados. **Merlynix** llega al final.

## Antes de hacer nada

1. Lee [docs/v2/README.md](docs/v2/README.md): protocolo **ROGER** y reglas.
2. Lee [docs/v2/TRACKING.md](docs/v2/TRACKING.md), sección "Paso actual".
3. Lee el milestone de ese paso en [docs/v2/ROADMAP.md](docs/v2/ROADMAP.md) y las secciones de diseño que cita. Precedencia: `design/DECISIONES.md` > `design/DISENO_REVISION_3.md` (el diseño completo, con Quarkus) > los demás `design/DISENO_*.md`. `DISENO_REVISION_2.md` es historial. Donde un documento anterior diga EJB, WildFly, WAR o Java 17, se traduce con la Revisión 3 §11.1.

## Cómo trabajar

- **Un micropaso tras otro** (ver «Ritmo»). Implementa, verifica, actualiza TRACKING y UMSETZUNGSPLAN, haz commit `[<ID>] <resumen>`, **push de `v2`** (`git push origin v2`) y sigue con el siguiente del mismo milestone; al final del milestone, **detente**. Continúa solo cuando el usuario escriba `ROGER` (o `ROGER <ID>`).
- **Ritmo** (usuario, 11.12.2026): un ROGER cubre el **milestone** entero, con un commit por paso. Las pruebas manuales las hace el agente; se para al final del milestone o ante una decisión del usuario. A una pregunta se responde, sin cambiar nada.
- **MerLabCore es lo principal** (DA-008): el REST existe para ella. Nunca se quita, excluye ni bloquea nada de MerLabCore ni de MerLabRAG/Pegasus; un conflicto se resuelve haciendo que funcione o preguntando. Única excepción, decidida por el usuario: DA-010, punto 4.
- **El REST devuelve números; el frontend dibuja** (DA-010). Los defectos que se encuentren en MerLabCore se anotan en `docs/v2/design/ACOMODO_MERLABCORE.md`; no se arreglan desde aquí.
- **Sin pendientes** (DA-003): cada paso termina cerrado del todo. Lo que no se pueda terminar queda `Bloqueado`, dicho explícitamente.
- Verificación mínima: `mvn -q -P!pegasus,!modelforge clean verify` en verde. Desde J2, también `-Ppegasus`; desde H3, también `-Pmodelforge`.
- **DA-006 (07.12.2026): Quarkus 3.40 LTS + CDI, sin EJB, Java 21** (sustituye a DA-001; DA-004 obsoleta). Detalle en `design/DISENO_REVISION_3.md`.
- Estilo: servicios y DAOs CDI (`XService` + `XServiceBean`, `XDao` + `XDaoBean`, `@ApplicationScoped` + `@Transactional`); Java puro para el motor (dominio, `StackSession`, `PipelineRunner`, importadores).
- Reglas R1–R8 (DA-002, redactadas sin EJB en Revisión 3 §13): beans delgados, adaptadores de motores sin EJB, datos solo por `XDao`, ITs HTTP de caja negra, config solo por `ConfigProvider`, logging neutro en el código puro, mappers con lógica en clases puras.
- **Solo cambia el servidor:** funciones, endpoints y login interno (grupo C) siguen como en el diseño.
- Tests: `*Test` = unitarios sin servidor (siempre, `mvn verify`); `@QuarkusTest` para transacciones y seguridad; `*IT` = HTTP de caja negra contra la app en marcha (solo con `mvn -Pit verify`).
- Cada **módulo nuevo** se añade también como dependencia de test en `stackflow-architecture-tests`, para que las reglas ArchUnit lo vean.
- Si un build dice SUCCESS con "Tests run: 0" donde debería haber tests, es un falso verde: investigar.
- Pasos 👤: prepara todo, explica qué debe hacer el usuario y espera su confirmación.
- Pasos Spike: sin código de producción; escribe la decisión en el UMSETZUNGSPLAN.

## Nunca

- Modificar MerLabCore o PegasusRAG/MerLabRAG (ni sus miniservers). Se usan como JAR desde `~/.m2`. Tampoco reimplementar algoritmos de MerLabCore.
- Entrenar modelos o ejecutar LLMs en el PC: eso va por API a los Mac mini (ModelForge, Ollama).
- Tocar la rama `master`, el tag `v1-legacy` o el código v1.
- Copiar código de `genai-java-rest-api` (proyecto de la empresa).
- Guardar secretos en el código o en git.
- `push --force`, reescribir historia publicada, o tocar `master` y tags existentes.

## Datos del entorno

- Java 21 · Quarkus 3.40 LTS (`stackflow-host-quarkus`, desde B0.2; `quarkus:dev`) · HTTP 8090. El host WildFly se retiró en B0.3 (punto de retorno: rama `v2-wildfly`).
- URL base: `http://localhost:8090/stackflow/api/v1`
- MariaDB `localhost:3307`, BD `stackflowdb`, DataSource por defecto de Quarkus (credenciales locales en `config/stackflow.local.properties`, fuera de git)
- **Maven:** `C:\apache-maven-3.9.16` (en el PATH todavía aparece 3.9.10; ambos sirven).
- **Certificados en este PC (resuelto de forma permanente, 15.10.2026):** algo intercepta TLS, así que Git y Maven usan el almacén de certificados de Windows:
  - variable de usuario `MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT`;
  - `git config --global http.sslBackend schannel`.
  Los comandos normales (`mvn …`, `git push`) funcionan sin opciones extra. Un proceso abierto **antes** del cambio no ve la variable: hay que reiniciarlo o añadir `-Djavax.net.ssl.trustStoreType=Windows-ROOT` a mano.
- IDE del usuario: NetBeans (proyecto Maven multi-módulo)
- Idioma con el usuario: español. Diagramas y código: inglés.
