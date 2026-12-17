# Conectar el PC y el Mac mini

Qué hay que encender en cada ordenador para que el REST pueda usar el Mac mini. Comprobado el 17.12.2026.

```mermaid
flowchart LR
    subgraph PC[Windows PC]
        S[StackFlowServer<br/>8090, with Pegasus inside]
        M[MariaDB 3307]
        D[Docker Desktop<br/>only for scripts]
    end
    subgraph MAC[Mac mini, 192.168.0.239]
        O[Ollama 11434]
        Q[Docker: Qdrant, PostgreSQL,<br/>Neo4j, Redis, MinIO]
        F[ModelForge list 8095]
    end
    S --> M
    S --> D
    S --> O
    S --> Q
    S --> F
```

## ¿Necesito el Mac mini?

| Qué quiero usar | Mac mini | Docker Desktop en el PC |
|---|---|---|
| Stack, proyectos, señales, streams, trading, escenarios, modelos de MerLabCore (`/models`) | no | no |
| Pegasus: todo lo que empieza por `/rag` | **sí** | solo para casos con scripts |
| La lista de modelos: `/modelforge` | **sí** | no |

Sin el Mac mini, el REST arranca igual. Solo fallan las rutas de `/rag` y `/modelforge`.

## Cada día, en este orden

### 1. En el Mac mini

1. Enciéndelo y entra con tu usuario.
2. Abre **Terminal** y escribe esto. Evita que se duerma; **deja la ventana abierta**:

   ```bash
   caffeinate -dims
   ```

3. Abre **Docker Desktop** y espera a que esté en marcha.
4. Abre otra ventana de Terminal (`Cmd` + `N`) y mira los contenedores:

   ```bash
   docker ps -a --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
   ```

   Qdrant, PostgreSQL, Neo4j, Redis y MinIO tienen que decir `Up`. Si uno dice `Exited`, arráncalo con el nombre que sale en la lista:

   ```bash
   docker start NOMBRE
   ```

5. Comprueba Ollama:

   ```bash
   curl http://localhost:11434/api/version
   ```

   Si contesta con una versión, está en marcha. Si no, arráncalo y deja también esta ventana abierta:

   ```bash
   OLLAMA_HOST=0.0.0.0 ollama serve
   ```

`OLLAMA_HOST=0.0.0.0` es lo que deja entrar al PC. Sin eso, Ollama solo contesta dentro del Mac.

La lista de ModelForge no hay que arrancarla: lo hace sola cuando entras con tu usuario.

### 2. En el PC con Windows

1. Comprueba que MariaDB está en marcha.
2. Abre **cmd** y prueba la conexión:

   ```bat
   curl http://192.168.0.239:11434/api/version
   curl http://192.168.0.239:6333/healthz
   curl -i http://192.168.0.239:9000/minio/health/live
   curl -i http://192.168.0.239:8095/health
   ```

   | Prueba | Respuesta buena |
   |---|---|
   | 11434, Ollama | una versión |
   | 6333, Qdrant | `healthz check passed` |
   | 9000, MinIO | `200 OK` |
   | 8095, ModelForge | `401`: contesta y pide su clave, que el REST ya tiene |

   Si una falla, repítela: la primera llamada puede tardar.

3. Solo si vas a usar casos con scripts: abre **Docker Desktop** en el PC.
4. Arranca el servidor en NetBeans: botón derecho en `StackFlowServer :: Host Quarkus` → **Run**.

Da igual si el REST arranca antes que el Mac mini: cuando el Mac contesta, lo encuentra solo.

### 3. Comprobar desde el REST

1. Abre `http://localhost:8090/stackflow/api/v1/health/ready`. Las cuatro partes tienen que decir `UP`.
2. En Swagger, entra y prueba `POST /rag/query` para cada base de datos:

   ```json
   {"useCaseId":"qdrant-live-smoke","sessionId":"1","userInput":"smoke"}
   ```

   Cambia el nombre para las otras: `pgvector-live-smoke` (PostgreSQL), `neo4j-live-smoke`, `redis-memory-live-smoke`. Cada una tarda unos 5 segundos y tiene que dar `"valid": true`.

Los demás ejemplos de Pegasus están en [PEGASUS.md](PEGASUS.md).

## Para no repetirlo cada día (opcional, en el Mac)

| Qué | Cómo |
|---|---|
| Que no se duerma | Ajustes del Sistema → **Energía** → activar la opción que impide el reposo automático con la pantalla apagada. Entonces no hace falta `caffeinate` |
| Docker al iniciar | Docker Desktop → Settings → General → **Start Docker Desktop when you sign in** |
| Que los contenedores arranquen solos | `docker update --restart unless-stopped NOMBRE`, una vez por contenedor |

## Al terminar

1. PC: para el servidor en NetBeans.
2. Mac: `Ctrl` + `C` en la ventana de `caffeinate`. Los contenedores pueden quedarse como están.

## Si algo falla

| Lo que se ve | Qué pasa | Qué hacer |
|---|---|---|
| `pegasus` en `DEGRADED` | Ollama no responde | Mac apagado o dormido, u Ollama parado: pasos 2 y 5 del Mac |
| `modelforge` en `DEGRADED` | el Mac no responde en el 8095 | entra con tu usuario en el Mac |
| `pegasus` en `DOWN` | Pegasus no puede arrancar | el motivo está en la consola de NetBeans |
| `NOT_INSTALLED` | se compiló sin motores o falta la dirección en la configuración | `mvn clean install -DskipTests` y mira `stackflow.pegasus.host` |
| `curl` funciona en el Mac, pero no desde el PC | el programa solo escucha dentro del Mac, o lo para el cortafuegos | Ollama con `OLLAMA_HOST=0.0.0.0`; los contenedores, con el puerto publicado |
| `pegasus` en `UP`, pero una pregunta da 503 o 422 | falta una base de datos | las cuatro pruebas `smoke` dicen cuál |
| faltan los casos que publicaste | no se llega a MinIO | prueba el puerto 9000 y las variables `PEGASUS_MINIO_…` |
| un caso con script falla | Docker Desktop del PC está cerrado, o faltan las imágenes | [PEGASUS.md](PEGASUS.md) §13 |
| 504 | el modelo tarda más de 60 segundos | repite: la primera pregunta carga el modelo |

## Si cambia la IP del Mac mini

En el Mac, `ipconfig getifaddr en0` la dice (si no sale nada, `en1`). Hay que cambiarla en el PC en tres sitios:

1. `config\stackflow.local.properties`: `stackflow.pegasus.host`
2. El mismo archivo: `stackflow.modelforge.url`
3. En **cmd**, con la IP nueva:

   ```bat
   setx PEGASUS_MINIO_ENDPOINT http://IP-NUEVA:9000
   ```

Después cierra NetBeans del todo, ábrelo y arranca el servidor. Para que no cambie, reserva la IP del Mac en el router.

## Puertos y contraseñas

| Programa en el Mac | Puerto |
|---|---|
| Ollama | 11434 |
| Qdrant | 6333 y 6334 |
| PostgreSQL | 5432 |
| Neo4j | 7474 y 7687 |
| Redis | 6379 |
| MinIO | 9000 |
| ModelForge | 8095 |

Las contraseñas de Pegasus están en `stackflow-host-quarkus\data\pegasus\config\local-secrets.properties` y la clave de ModelForge en `config\stackflow.local.properties`. Ninguno de los dos archivos va a git. Estos puertos son solo para tu red de casa: no los abras en el router.
