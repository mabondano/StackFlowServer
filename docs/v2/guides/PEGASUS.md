# PegasusRAG en StackFlowServer

Pegasus corre **dentro** de este servidor, como JAR y sin cambios (DA-024). Los modelos y las bases de datos corren en el Mac mini.

Qué encender cada día en el PC y en el Mac mini, paso a paso: [MACMINI.md](MACMINI.md).

## 1. Qué necesita

| Dónde | Qué |
|---|---|
| Mac mini | `ollama serve` con `OLLAMA_HOST=0.0.0.0`, y Docker con Qdrant, PostgreSQL, Neo4j, Redis y MinIO (puerto 9000 abierto a la red: `-p 9000:9000`) |
| Mac mini | que no se duerma: `caffeinate -dims` en una ventana de Terminal |
| Este PC | Pegasus instalado en `~/.m2` (`mvn install` en `MerLabRAG`). El perfil `pegasus` se activa solo si está |
| `config/stackflow.local.properties` | `stackflow.pegasus.host=` la IP o el nombre del Mac mini |
| `stackflow-host-quarkus/data/pegasus/config/local-secrets.properties` | las contraseñas, con los mismos nombres que en Pegasus. Fuera de git |
| Windows, variables de usuario | Pegasus las lee solo de ahí: `PEGASUS_MINIO_ENDPOINT` (`http://<IP>:9000`), `PEGASUS_MINIO_BUCKET` (`pegasus-drafts`) y, para los casos con scripts, `PEGASUS_GROOVY_WORKER_IMAGE`, `PEGASUS_GRAALJS_WORKER_IMAGE` y `PEGASUS_GRAALPY_WORKER_IMAGE` (`pegasus-…-worker:m70`) |

Las variables se ponen con `setx` y valen para los programas abiertos después. Sin ellas no salen los casos publicados con UserFactory: Pegasus los carga todos o ninguno.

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
| `POST /rag/indexing` | archivos de `/files` (txt, md, html, pdf) → un caso de uso nuevo, con `collection` como nombre (§8) |
| `GET /rag/factory/catalog` | de qué se puede hacer un caso nuevo: plantillas, pasos de recetas y lenguajes (§10) |
| `POST /rag/factory/drafts` | ver el análisis de unos archivos antes de publicarlos (§10) |
| `POST /rag/factory/recipes/check` | comprobar una receta sin publicar nada (§12) |
| `POST` y `GET /rag/factory/publications` | publicar un borrador y ver lo publicado (§11) |
| `GET …/publications/{useCaseId}/deletion`, `POST …/deactivation`, `POST …/cleanup` | borrar un caso publicado (§11) |
| `GET` y `POST …/publications/{useCaseId}/script`, `POST …/script/rollback` | ver, cambiar y recuperar el script de un informe (§13) |
| `POST /rag/runs/{jobId}/export` | guardar una respuesta para un pipeline (§9) |
| `GET /rag/tools`, `POST /rag/tools/{id}/runs` | las herramientas pequeñas de Pegasus (§14) |
| `GET /rag/run-logs` | los 50 últimos logs, con su texto y su análisis |
| `POST /rag/scenarios/{name}/runs` | `simple-qa`, `flowgraph-smoke`, `hybrid-retrieval-live`, `qdrant-live-smoke`, `neo4j-live-smoke` |

Los casos `qdrant-live-smoke`, `pgvector-live-smoke`, `neo4j-live-smoke` y `redis-memory-live-smoke` comprueban cada base de datos; se preguntan con `POST /rag/query` y el texto `smoke`.

Respuestas de `POST /rag/query`: 200 respuesta válida; 422 Pegasus no acepta su respuesta o se ha parado, con el motivo en `errors`; 503 no se llega al modelo; 504 el modelo tarda más de 60 segundos.

## 4. Lo que todavía no

- **Casos de exégesis (33):** leen tus archivos. Sin ellos, 422 con el nombre del archivo que falta. Están en la Mac; se copian una vez (§6).
- **Casos con scripts:** necesitan Docker Desktop abierto en este PC y las tres imágenes (§13).
- **Conversaciones:** Pegasus no guarda ninguna; las rutas lo dicen.
- **Cambiar un caso indexado:** Pegasus no puede añadir archivos a un caso ni reemplazarlo; un nombre que ya existe da 409. Se puede borrar (§11) y publicar otra vez.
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

## 8. Indexar archivos propios (J4.4)

1. `POST /files` con cada archivo; apunta el `id`.
2. `POST /rag/indexing` (ADMIN):

```json
{"collection":"manuales-bomba","fileIds":["7","8"],
 "options":{"title":"Manuales de bombas","target":"QDRANT","exampleQuestion":"¿Cada cuántos días se cambia el filtro?"}}
```

3. Sigue el job. Al terminar, pregunta con `POST /rag/query` y `"useCaseId":"manuales-bomba"`.

`target` dice dónde se busca: `QDRANT` (por defecto), `NEO4J` o `HYBRID`. El nombre lleva letras minúsculas, números y guiones. Límites de Pegasus: 500 archivos, 20 MB cada uno y 100 MB juntos. Los originales quedan en MinIO.

Ejemplo guardado: el caso `ejemplo-manuales-bomba`, con los archivos de `docs/v2/examples/rag`. El modelo pequeño (`llama3.2:3b`) contesta a veces que no tiene bastante información aunque los trozos correctos estén ahí; eso depende del modelo.

## 9. Guardar una respuesta para un pipeline (J5)

`POST /rag/runs/{jobId}/export`. El `jobId` está al final de la cabecera `Location` de `POST /rag/query`. La respuesta trae `ref`, que sirve tal cual en un paso `LOAD`.

| `target` | `format` | Qué se guarda |
|---|---|---|
| `FILE` | `JSON` | la respuesta entera |
| `FILE` | `CSV` | una línea por fuente |
| `DATASET` | `JSON` | la respuesta, si ella misma es una tabla de números; si no, 422 |
| `DATASET` | `CSV` | los `score` de las fuentes; sin fuentes, 422 |

Un dataset solo tiene números. Para un texto, usa `FILE`: en el pipeline entra como `TEXT`. Pegasus no da un `score` a sus fuentes, así que hoy valen 0.

## 10. Ver el análisis antes de publicar (J7)

1. `POST /files` con cada archivo; apunta el `id`.
2. `POST /rag/factory/drafts` (ADMIN) con `{"fileIds":["7","8"]}`. Contesta enseguida, sin job, porque no usa ningún modelo.
   - Para conservar las carpetas, en lugar de `fileIds`: `{"files":[{"fileId":"7","path":"bombas/a/manual.md"},{"fileId":"8","path":"bombas/b/manual.md"}]}`. Dos archivos pueden llamarse igual en carpetas distintas.
   - **Límite de Pegasus en Windows:** con carpetas, los enlaces entre archivos salen como `OUTSIDE_FOLDER`, aunque el otro archivo esté (`DocumentCorpusAnalyzer.resolve` escribe la ruta con `\`). Sin carpetas se encuentran.
3. Mira la respuesta:

| Campo | Qué dice |
|---|---|
| `draftId` | el borrador. Apúntalo: Pegasus no tiene una lista de borradores |
| `publishable` | `true` si Pegasus guardó los archivos en MinIO. Sin MinIO se analizan igual, pero no se pueden publicar |
| `index` | el índice de todos los documentos, en Markdown |
| `documents` | por archivo: partes con texto (`sections`), avisos (`warnings`) y enlaces (`references`) |

Con `sections` 0 no hay texto que buscar; por ejemplo, un PDF escaneado. Para publicarlo, §11. Pegasus no puede borrar un borrador que no se publica: se queda en MinIO.

`GET /rag/factory/catalog` enseña las plantillas (`documents=true`: sirven para documentos), los pasos de una receta con lo que reciben y entregan, y los lenguajes de script.

## 11. Publicar y borrar un caso (J8)

1. Haz un borrador (§10) y apunta el `draftId`.
2. `POST /rag/factory/publications` (ADMIN):

```json
{"draftId":"…","useCaseId":"manuales-bomba","title":"Manuales de bombas","target":"HYBRID",
 "exampleQuestion":"¿Cada cuántos días se cambia el filtro?"}
```

3. Sigue el job. Después, el caso sale en `GET /rag/usecases` y se puede preguntar.

Para borrarlo, en este orden:

1. `GET /rag/factory/publications/manuales-bomba/deletion`: qué se borra, qué se queda y la `revision`. No borra nada.
2. `POST …/deactivation` con `{"confirm":"manuales-bomba","revision":"…"}`: ya nadie puede preguntarlo. 409 si alguien lo cambió mientras tanto.
3. `POST …/cleanup`: borra sus datos. **No se puede deshacer.** Si un paso falla, `failedStep` dice cuál; repite la llamada.

Solo se pueden borrar los casos hechos así o con `POST /rag/indexing`; los que trae Pegasus, no (404).

## 12. Un caso hecho de pasos: receta (J9)

En la publicación (§11) se añade `recipe`. Cada paso es una operación de `GET /rag/factory/catalog`; lo que entrega un paso tiene que ser lo que recibe el siguiente. Esta es la receta de Research Report, para copiarla y cambiarla:

```json
"recipe":[{"operationId":"document.qa:v1","parameters":{}},
          {"operationId":"document.summarize-evidence:v1","parameters":{}},
          {"operationId":"output.export-markdown:v1","parameters":{}}]
```

Cada parámetro es una lista de textos, por ejemplo `"parameters":{"paths":["pump-a.md"]}`. Como mucho, 20 pasos.

`POST /rag/factory/recipes/check` con `{"recipe":[…]}` dice `valid` y, si no, el motivo en `message`. Publicar hace la misma comprobación antes de crear el job (400).

## 13. Scripts (J10)

Los scripts corren aislados en Docker, **en el ordenador donde corre el servidor**. Docker Desktop tiene que estar abierto. Las imágenes se construyen una vez, en la carpeta `tools` de MerLabRAG:

```
docker build -t pegasus-groovy-worker:m70 groovy-worker
docker build -t pegasus-graaljs-worker:m70 graaljs-worker
docker build -t pegasus-graalpy-worker:m70 graalpy-worker
```

**Un informe con script.** En la publicación (§11), `scripts` con uno a tres, uno detrás de otro:

```json
"scripts":[{"language":"python","name":"groups.py","source":"def execute(report): …"}]
```

Ejemplos de scripts: `MerLabRAG/tools/*-worker/examples`.

**Cambiarlo.** `GET …/publications/{useCaseId}/script` da la `revision`. `POST …/script` con `{"revision":"…","script":{…}}` pone otro; Pegasus lo prueba antes. `POST …/script/rollback` con `{"revision":"…"}` vuelve al anterior. Si la `revision` ya no es la actual, 409. Un informe con varios scripts seguidos no se puede cambiar así: es un límite de Pegasus.

**En una receta (§12).** Un paso puede ser `{"script":{…}}` en vez de `operationId`, con `inputType` y `outputType` de los `scriptTypes` del catálogo. Como mucho, tres por receta.

| Campo | Qué permite |
|---|---|
| `enableApi` | llamar a Pegasus; en una receta, solo con `report-draft` |
| `grantEvidence` | leer los trozos de los documentos; necesita `enableApi` |
| `bindToCorpus` | usar el script solo con los documentos de este caso |

## 14. Herramientas, imágenes y sonido (J11)

**Herramientas.** `GET /rag/tools` las enseña con sus parámetros. `POST /rag/tools/generate-midi-file/runs` (ADMIN) con `{"parameters":{"fileName":"chords.mid","content":"C | Am | F | G"}}` hace un MIDI; `ref` es el archivo en `/files`.

**Archivos que hace un caso.** Si un caso escribe un MIDI, un WAV, una imagen o un informe, el servidor lo guarda en `/files` a nombre de quien pregunta. En la respuesta sale en `artifacts` con `type=FILE`; `id` es su referencia, por ejemplo `file:13`. Se guarda una copia por pregunta; bórralas con `DELETE /files/{id}` si sobran.

**Preguntar por una imagen o un sonido.** Sube el archivo con `POST /files` y escribe `file:<id>` como pregunta:

| Caso | Archivo |
|---|---|
| `m58a-ext-image-note-recognition` | imagen PNG de una nota |
| `m58a-ext-audio-note-recognition` | sonido WAV de una nota |
| `m58a-ext-audio-model-note-recognition` | lo mismo, con un modelo de audio |

Estos casos comparan lo que ven con el nombre del archivo: `A.png` es un La. Con otro nombre, la respuesta puede ser buena y aun así salir como no válida (422).
