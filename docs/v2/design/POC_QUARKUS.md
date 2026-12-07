# PoC Quarkus frente a WildFly · informe medido (Q0.6)

**Fecha:** 07.12.2026 · **Autor:** Claude · **Para:** la decisión **DA-006** (Q0.7, solo con ROGER)
**Código de la prueba:** `poc/quarkus/` (Q0.2–Q0.5), fuera del build principal.

---

## 1. Qué se comparó

| | WildFly | Quarkus |
|---|---|---|
| Versión | 36.0.1.Final, `standalone-microprofile.xml` | 3.40.2 LTS (Q0.1) |
| App | `stackflow.war` actual (grupo 0: página índice, sin recursos REST todavía) + DataSource `StackflowDS` | `host-quarkus`: `/info`, `fft` de MerLabCore, validación, errores `ErrorDTO`, OpenAPI, health, Hibernate ORM + DataSource |
| BD | MariaDB `stackflowdb`, 3307, pool 2–20 | la misma BD, el mismo pool, el mismo fichero de credenciales |
| JDK | Temurin 17.0.14 y 21.0.2 | los mismos |
| PC | Windows 11, el PC de desarrollo de siempre | el mismo |

**Límites de la medición:**
- **Las apps no son iguales.** La de Quarkus hace **más**: REST, ORM y MerLabCore. La de WildFly todavía está casi vacía, porque el grupo B aún no existe. Esto favorece a WildFly en arranque y memoria.
- Hay 3 repeticiones por caso y el PC no estaba aislado: durante las medidas seguía abierto el modo dev de Quarkus de la usuaria.
- Quarkus se midió en **modo producción** (`java -jar target/quarkus-app/quarkus-run.jar`), que es como se desplegaría.
- Scripts y datos brutos: `measure_q06.sh` y `cycle_q06.sh`, en el scratchpad de la sesión (no en git).

---

## 2. Arranque

Tiempo hasta la **primera respuesta 200** de `/stackflow/`, medido desde fuera y lanzando el proceso en frío, y el «started in» que da el propio log.

| Servidor | JDK | Run 1 | Run 2 | Run 3 | Mediana | «started in» (log) |
|---|---|---|---|---|---|---|
| WildFly 36 | 17 | 19,6 s (frío) | 7,4 s | 8,3 s | **8,3 s** | 6,4–7,1 s (18,2 s en frío) |
| WildFly 36 | 21 | 7,0 s | 6,1 s | 6,0 s | **6,1 s** | 5,0–5,6 s |
| Quarkus (prod) | 17 | 3,7 s | 3,7 s | 3,7 s | **3,7 s** | 3,2–3,3 s |
| Quarkus (prod) | 21 | 4,2 s | 3,5 s | 3,7 s | **3,7 s** | 3,1–3,5 s |
| Quarkus (dev) | 17 | — | — | — | — | 3,5–3,9 s (Q0.2–Q0.4) |

- **Quarkus arranca entre 1,6× y 2,2× más rápido**, aun haciendo más.
- **WildFly gana un 25 % con Java 21**: de 8,3 s a 6,1 s.
- Quarkus tarda ~3 s y no menos de 1 s, como suele anunciarse. Gran parte de ese tiempo es abrir el pool de MariaDB, arrancar Hibernate y cargar MerLabCore. No se ha optimizado nada.

## 3. Memoria

Memoria del proceso (working set de Windows) justo después de arrancar y de atender una petición. Cada servidor usa sus valores por defecto: WildFly con `-Xms64m -Xmx512m` de `standalone.conf.bat`, y Quarkus con el heap por defecto de la JVM.

| Servidor | JDK 17 | JDK 21 |
|---|---|---|
| WildFly 36 | 305–364 MB | 326–352 MB |
| Quarkus (prod) | 201–208 MB | 197–209 MB |

**Quarkus usa ~40 % menos memoria** (≈ 200 MB frente a ≈ 335 MB), aun con más funciones. La memoria privada de Quarkus con JDK 17 saltó a ~470 MB en dos runs. Es una reserva de heap sin usar, porque el working set no cambió; con JDK 21 se quedó en ~250 MB. Para comparar en serio habría que fijar `-Xmx` igual en los dos. Eso queda para el despliegue.

## 4. Ciclo de cambio (lo que más se nota al programar)

Tiempo desde **guardar un cambio** hasta que **el servidor responde con él**.

| Servidor | Cambio | Medidas | Típico |
|---|---|---|---|
| Quarkus dev | una clase Java (`OperationResource`) | 5,8 s (primera), 2,0 s, 1,9 s | **≈ 2 s** |
| WildFly | `index.html` + `scripts\deploy.ps1` (build completo + redeploy) | 19,2 s, 20,4 s | **≈ 20 s** |
| WildFly | solo redeploy (`deploy.ps1 -NoBuild`) | 6,1 s | 6 s |

- En Quarkus **no hay que hacer nada**: se guarda y la siguiente petición ya usa el código nuevo (live reload).
  - También se recargan **la configuración** (Q0.3) y **el `pom.xml`** (Q0.4: al añadir la BD se reinició solo).
  - Los tests pueden correr con el modo dev abierto, gracias al puerto aleatorio (Q0.5).
- En WildFly, cualquier cambio de Java (EJB, recurso, DTO) exige **compilar y redesplegar el WAR**:
  - con el script, unos 20 s, de los que ~14 s son el build de Maven y ~6 s el redeploy;
  - NetBeans («Run» o «Deploy on Save») puede acortar el build, pero el redeploy sigue ahí;
  - con más código (grupos B–L) los dos tiempos crecen; el de Quarkus apenas.

## 5. Configuración y despliegue

| Tema | WildFly | Quarkus |
|---|---|---|
| Dónde vive la configuración | `standalone-microprofile.xml` **fuera del repo** + scripts CLI (`datasources.cli`, 11 líneas; `http-port-8090.cli`) + driver MariaDB desplegado aparte | `application.properties` **en el repo**, 20 líneas, con comentarios |
| Credenciales | `scripts/wildfly/datasources.local.properties` (git-ignored) | **el mismo fichero** (`quarkus.config.locations`) |
| Qué hay que instalar en otra máquina | JDK + WildFly (~250 MB de módulos) + aplicar los CLI + desplegar el WAR (160 KB) | JDK + la carpeta `quarkus-app` (48 MB, con todo dentro); `java -jar quarkus-run.jar` |
| Swagger UI | no viene (WildFly da `/openapi`, sin interfaz) | viene en `/q/swagger-ui` |
| Health | `/health` de WildFly (puerto 9990) | `/q/health/ready` con la BD incluida (Q0.4) |

Para los **Mac mini** y para pasar todo a una sola máquina, Quarkus es más simple: una carpeta y un JDK.

## 6. Compatibilidad con lo ya hecho

| Pieza | Resultado en Quarkus |
|---|---|
| `stackflow-api-contract` (grupo A, 328 tests) | **sin cambios**: DTOs y validadores propios (`@RefXorValue` comprobado), gracias a `quarkus.index-dependency` |
| `stackflow-domain` | sin cambios |
| MerLabCore | sin cambios, como JAR. Sus dependencias de escritorio (JavaFX, XChart, Waffle, jHDF…) se excluyen; **en el WAR de WildFly hará falta lo mismo** |
| Tests de caja negra (R5) | **el mismo `IndexIT` pasa contra los dos** cambiando solo `-Dstackflow.baseUrl` |
| JSON | hay que fijar `non-null` y `fail-on-unknown-properties` (Quarkus por defecto hace lo contrario) |
| Idioma de los mensajes | en los dos servidores salen en alemán si no se fija el locale (`quarkus.default-locale=en`) |

## 7. Lo que cambiaría en el diseño si se elige Quarkus

Quarkus **no tiene EJB**. DA-001 («EJB para servicios y DAOs») pasaría a CDI:

| Hoy (DA-001, WildFly) | Con Quarkus |
|---|---|
| `XServiceLocal` + `XServiceBean` (`@Stateless`) | interfaz + `@ApplicationScoped` con `@Transactional` |
| `XDaoLocal` + `XDaoBean` | igual, con `EntityManager` inyectado (o Panache) |
| `@Schedule` (timers EJB) | `@Scheduled` (`quarkus-scheduler`) |
| `@Asynchronous` | `ManagedExecutor` o Mutiny |
| JMS / MDB | `quarkus-messaging` (AMQP/Artemis) o `quarkus-qpid-jms` |
| Arquillian / IT con WAR desplegado | `@QuarkusTest` + los mismos IT de caja negra |

- **No cambia:**
  - el núcleo en Java puro (dominio, `StackSession`, `PipelineRunner`, adaptadores);
  - las reglas R1–R8, salvo la redacción de las que dicen «EJB»;
  - el contrato;
  - los IT de caja negra;
  - la arquitectura de trading (DT-P21: el SDK de Dukascopy fuera del servidor, con el mismo MicroProfile REST Client en los dos).
- **Cambia:**
  - Revisión 3 del diseño y del roadmap desde el grupo B (host, servicios, configuración);
  - reglas ArchUnit que nombran `jakarta.ejb`.

## 8. Versión de Java

- Quarkus 3.40 LTS tiene soporte hasta 09.2027. Después toca Quarkus 4, que **exige Java 21** (Q0.1).
- La usuaria aclaró el 07.12.2026 que Java 17 solo se eligió por WildFly. MerLabCore y Pegasus, compilados para 17, funcionan en 21 sin tocarlos.
- **Java 21 también mejora a WildFly** (sección 2).
- Cambiar la base del proyecto a Java 21 es una decisión que se toma junto a DA-006.

## 9. No medido (riesgos abiertos)

- Pegasus (`adapter-pegasus`) dentro de Quarkus: posibles conflictos de dependencias (no probado en ninguno de los dos).
- JMS y jobs largos (grupo D) con Quarkus.
- Seguridad (usuarios, roles, API keys: grupo C) en los dos.
- Imagen nativa (GraalVM): no es un objetivo.

## 10. Lectura de los datos

| Criterio | Ventaja |
|---|---|
| Arranque | **Quarkus** (≈ 3,7 s frente a 6–8 s) |
| Memoria | **Quarkus** (≈ 200 MB frente a ≈ 335 MB) |
| Ciclo de cambio | **Quarkus**, con mucha diferencia (≈ 2 s frente a ≈ 20 s) |
| Configuración en el repo y despliegue en otras máquinas | **Quarkus** |
| Reutilizar lo hecho (contrato, dominio, tests) | empate: todo sirve en los dos |
| Diseño ya escrito (DA-001 con EJB, grupos B–L) | **WildFly**: no hay que revisar nada |
| Integración con NetBeans | **WildFly** (servidor registrado, Run/Deploy). Quarkus funciona con Maven y consola |
| Futuro de Java | Quarkus 4 pide Java 21, que ya no es un problema; WildFly también va mejor en 21 |

**Recomendación (la decisión es de la usuaria en Q0.7):** los datos favorecen a **Quarkus 3.40 LTS con Java 21**. El precio es una Revisión 3 del diseño desde el grupo B (EJB → CDI) antes de escribir código de servidor. Como el grupo B todavía no ha empezado, **este es el momento más barato** de hacer ese cambio.
