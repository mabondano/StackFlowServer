# PegasusRAG en StackFlowServer

Pegasus corre **dentro** de este servidor, como JAR y sin cambios (DA-024). Los modelos y las bases de datos corren en el Mac mini.

## 1. Qué necesita

| Dónde | Qué |
|---|---|
| Mac mini | `ollama serve` con `OLLAMA_HOST=0.0.0.0`, y Docker con Qdrant, PostgreSQL, Neo4j y Redis |
| Mac mini | que no se duerma: `caffeinate -dims` en una ventana de Terminal |
| Este PC | Pegasus instalado en `~/.m2` (`mvn install` en `MerLabRAG`). El perfil `pegasus` se activa solo si está |
| `config/stackflow.local.properties` | `stackflow.pegasus.host=` la IP o el nombre del Mac mini |
| `stackflow-host-quarkus/data/pegasus/config/local-secrets.properties` | las contraseñas, con los mismos nombres que en Pegasus. Fuera de git |

Si cambia la IP o una contraseña: cambia el archivo y llama a `POST /admin/pegasus/reload`. No hace falta parar el servidor. Un cambio en `config/stackflow.local.properties` sí necesita un reinicio.

## 2. Cómo saber si funciona

`GET /health/ready`, parte `pegasus`:

| Estado | Significa |
|---|---|
| `UP` | Ollama responde |
| `DEGRADED` | Pegasus está, pero Ollama no responde: el Mac mini está apagado o dormido, o su IP ha cambiado |
| `DOWN` | Pegasus no puede arrancar; el motivo está en el log |
| `NOT_INSTALLED` | falta `stackflow.pegasus.host`, o el servidor se construyó sin Pegasus |

## 3. Qué se puede hacer

| Ruta | Para qué |
|---|---|
| `GET /rag/usecases` | qué se puede preguntar |
| `POST /rag/query` | preguntar. Más de dos minutos: 202 con un job |
| `GET /rag/run-logs` | los 50 últimos logs, con su texto y su análisis |
| `POST /rag/scenarios/{name}/runs` | `simple-qa`, `flowgraph-smoke`, `hybrid-retrieval-live`, `qdrant-live-smoke`, `neo4j-live-smoke` |

Los casos `qdrant-live-smoke`, `pgvector-live-smoke`, `neo4j-live-smoke` y `redis-memory-live-smoke` comprueban cada base de datos; se preguntan con `POST /rag/query` y el texto `smoke`.

Respuestas de `POST /rag/query`: 200 respuesta válida; 422 Pegasus no acepta su respuesta o se ha parado, con el motivo en `errors`; 503 no se llega al modelo; 504 el modelo tarda más de 60 segundos.

## 4. Lo que todavía no

- **Casos de exégesis (33):** leen tus archivos. Sin ellos, 422 con el nombre del archivo que falta. Están en la Mac; se copian una vez (§6).
- **Casos con imagen o audio de entrada (3):** leen de una carpeta fija de la Mac, `\Users\merlyabondano\Docs\atlas-resources`. Se miran en J11.3.
- **Casos publicados con UserFactory:** Pegasus los carga todos o ninguno, y alguno necesita MinIO. Hasta J8, donde MinIO será alcanzable, la lista solo tiene los que vienen con Pegasus.
- **Conversaciones:** Pegasus no guarda ninguna; las rutas lo dicen.
- **Indexar archivos propios:** Pegasus solo indexa al publicar un caso de uso con UserFactory, y para eso exige MinIO. J4.4 espera a eso.
- **Qdrant:** al comprobar Qdrant, Pegasus no cierra una de sus conexiones. En el log puede salir `Previous channel … was garbage collected without being shut down`. No afecta a las respuestas.
- Los logs están en `target/run-logs`, bajo la carpeta donde corre el servidor. Pegasus no deja cambiarla desde fuera; `mvn clean` los borra.

## 5. Probar con el Mac mini de verdad

```
mvn -Pit verify -pl stackflow-host-quarkus -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=PegasusIT -Dstackflow.it.pegasus=true
```

El servidor tiene que estar en marcha. No se comprueba qué contesta el modelo, solo que contesta.

## 6. Copiar los archivos de exégesis

En cmd, una sola vez. Pide la contraseña del usuario de la Mac:

```
mkdir "%USERPROFILE%\Docs"
scp -r merlyabondano@192.168.0.239:Docs/merlab-rag-usecases "%USERPROFILE%\Docs"
```

Los cuatro casos `uc-3-…` buscan además en `\Users\merlyabondano\Docs\merlab-rag-usecases`, escrito fijo en la configuración de Pegasus.

## 7. Casos de uso por familia (J4.1)

Probados los 72 con el Mac mini (16.12.2026). Todos llegan a Pegasus; el reparto lo hace él.

| Familia | Casos | Qué escribir | Estado |
|---|---|---|---|
| RAG QA | 13 | una pregunta; en `orchestration-mode-smoke`, un modo como `full-rag` | funcionan |
| Document | 4 | el texto a resumir; en `m73-…`, la pregunta | funcionan |
| Music | 6 | acordes (`C Am F G`) o una descripción | funcionan |
| Technical Tests | 9 | cualquier texto | funcionan; `external-source-root-smoke` necesita los archivos de exégesis |
| Multimodal | 7 | una nota (`A4`), un texto o el nombre de un archivo | nota a imagen y nota a sonido funcionan; los demás dependen de archivos o de modelos de audio |
| Exegesis | 33 | una pregunta sobre un pasaje | necesitan sus archivos |

Los módulos de diagnóstico (industrial y software) están en el servidor, pero el perfil `local-ollama` no tiene ningún caso de uso con ellos.
