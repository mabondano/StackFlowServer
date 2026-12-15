# Flujo de trabajo: pipeline, workspace, escenario, ejecución y use case

**Paso:** GSM1.1 · **Fecha:** 15.12.2026 · **Estado:** aprobado por el usuario el 15.12.2026, con cinco correcciones. Aplica [DA-015](DECISIONES.md).

> **En una frase:** el **proyecto** es el programa, el **escenario** es la prueba con sus datos, el **workspace** es la mesa de trabajo y el **use case** es la aplicación que los junta.

Lo marcado con **P1** a **P6** no estaba en DA-015: son propuestas aprobadas. La lista está en §10.

## 1. Quién apunta a quién

```mermaid
flowchart TD
    W[Workspace] -.-> P[Project]
    W -.-> S[Scenario]
    W -.-> U[Use Case]
    P --> PL[Pipeline y sus versiones]
    S -.->|versión fija| PL
    S -.-> D[Señales, datasets, archivos]
    S --> R[Ejecuciones]
    U -.-> P
    U -.-> S
```

Línea continua: le pertenece, y se borra con él. Línea de puntos: solo apunta a él.

## 2. Pipeline

Vive dentro del proyecto y no tiene id ni nombre propios: es «el pipeline del proyecto 4» (**P5**).

| Campo | Qué es | Petición | Respuesta |
|---|---|---|---|
| `projectId` | el proyecto | no, va en la ruta | sí |
| `version` | número de versión, desde 1; `null` si nunca se ha guardado | no | sí |
| `steps` | pasos en orden, de 0 a 200 | sí | sí |
| `steps[].kind` | `LOAD`, `RPN`, `ALGORITHM` o `SAVE` | sí | sí |
| `steps[].operation` | según `kind`, ver abajo; hasta 100 caracteres | sí | sí |
| `steps[].params` | opciones del paso | opcional | sí |
| `current` | si es la versión en uso | no | sí |
| `createdBy`, `createdAt` | quién la guardó y cuándo | no | sí |

| `kind` | `operation` | Ejemplo |
|---|---|---|
| `LOAD` | una referencia; pone esos datos en el stack | `signal:12` |
| `RPN` | una operación, o una expresión RPN corta (**P3**) | `norm`, `cutoff lpf`, `3 movavg` |
| `ALGORITHM` | el id del algoritmo; `params` tiene el formato de [DISENO_ALGORITMOS](DISENO_ALGORITMOS.md) | `com.merlab.signals.ml.KMeansProcessor2` |
| `SAVE` | dónde guardar lo de arriba del stack | `signal:espectro`, `dataset:grupos` |

```json
{ "projectId": 4, "version": 3, "current": true,
  "steps": [
    { "kind": "RPN", "operation": "norm" },
    { "kind": "RPN", "operation": "cutoff lpf" },
    { "kind": "RPN", "operation": "fft" } ],
  "createdBy": 1, "createdAt": "2026-12-15T12:00:00Z" }
```

- Cada `PUT` guarda una **versión nueva** y la pone en uso. Una versión no cambia nunca.
- Volver a una versión anterior no borra las nuevas.
- Un proyecto sin pipeline responde 200 con `version: null` y `steps: []`.
- Los datos los pone quien ejecuta, normalmente un escenario. `LOAD` sirve para datos que forman parte del programa, por ejemplo unos pesos.

### Cómo entra la configuración en el programa (P3)

Sin una regla, la configuración del escenario se guardaría pero no haría nada.

- **Paso `RPN`:** cada nombre de `config` es una variable. Con `"config": {"cutoff": 0.2}`, el paso `cutoff lpf` calcula `0.2 lpf`. El motor ya sabe hacerlo: son las `variables` de `/stack/evaluate`.
- **Paso `ALGORITHM`:** un valor `"$nombre"` se sustituye por el de `config`, y `"$stack"` por lo que está arriba del stack. Con un dataset arriba, `"$stack.inputs"` y `"$stack.targets"` dan sus dos tablas.

```json
{ "kind": "ALGORITHM", "operation": "com.merlab.signals.ml.KMeansProcessor2",
  "params": {
    "params": { "k": "$k", "maxIters": 100, "seed": 42 },
    "actions": [ { "name": "fit", "data": { "inputs": "$stack.inputs" } } ],
    "output": "state.labels" } }
```

- `output` dice qué resultado pasa al stack. Sin él pasa el valor de la última acción que devuelve algo.
- Un nombre de `config` empieza por letra, solo tiene letras, números y `_`, y no puede llamarse `stack` ni como una operación (`mean`, `fft`…), porque el motor usaría la operación. Se rechaza con 400.
- Si falta un nombre que el programa usa, el escenario no está listo y dice cuál es.

### Qué queda en el stack (GSM3.1)

- `SAVE` guarda lo de arriba y lo deja en el stack. Lo guardado se queda, aunque después falle otro paso.
- `ALGORITHM` pone su resultado en el lugar del elemento que usó con `"$stack"`. Si no usó el stack, lo pone encima. Si no da ningún resultado, el stack no cambia.
- `output` es una ruta en la respuesta del algoritmo: `state.labels` o `results[0].value`.
- Una lista de números pasa como `VECTOR`; una tabla, como `DATASET` con solo `inputs`; sí/no, como texto. Un objeto no cabe en el stack: el paso falla y pide elegir con `output`.
- `metrics` reúne los números sueltos de `state` y de las acciones. Si dos pasos dan el mismo nombre, queda el último.
- Si un paso falla, el mensaje dice cuál: `steps[1] cutoff lpf: …`.

## 3. Workspace

Solo guarda qué está abierto y cómo se ve la pantalla. Nunca guarda datos ni resultados.

| Campo | Qué es | Petición | Respuesta |
|---|---|---|---|
| `id` | id | no | sí |
| `name` | nombre, hasta 150 caracteres | sí | sí |
| `objectType` | `PROJECT`, `SCENARIO` o `USE_CASE`; `AGENT` y `MCP_SERVER` quedan reservados y hoy dan 400 | sí | sí |
| `objectId` | id del objeto | sí | sí |
| `uiState` | JSON libre del frontend, hasta 256 KiB; el servidor no lo interpreta | opcional | sí |
| `objectAvailable` | `false` si el objeto se borró o ya no lo puedes ver | no | sí |
| `createdAt`, `updatedAt` | fechas | no | sí |

```json
{ "id": 7, "name": "Audio · desarrollo", "objectType": "PROJECT", "objectId": 4,
  "uiState": { "layout": "Full editor", "selectedNode": 2 },
  "objectAvailable": true,
  "createdAt": "2026-12-15T12:00:00Z", "updatedAt": "2026-12-15T12:30:00Z" }
```

Es personal: lo ven su dueño y un ADMIN. Varios workspaces pueden abrir el mismo objeto.

## 4. Escenario

Se puede guardar solo con el nombre y completar después.

| Campo | Qué es | Petición | Respuesta |
|---|---|---|---|
| `id` | id | no | sí |
| `name` | nombre, hasta 150 caracteres | sí | sí |
| `description` | texto | opcional | sí |
| `projectId` | el programa que se ejecuta | opcional | sí |
| `pipelineVersion` | versión fija; si se da `projectId` sin ella, la que está en uso en ese momento | opcional | sí |
| `data` | datos de entrada, en orden; el último queda arriba del stack | opcional | sí |
| `data[].id` | id dentro del escenario, para quitarlo de la lista | no | sí |
| `data[].ref` | `signal:12`, `dataset:3` o `file:7` | sí | sí |
| `data[].role` | para qué sirve, hasta 100 caracteres | opcional | sí |
| `data[].available` | `false` si esos datos ya no existen o ya no están prestados (§8) | no | sí |
| `config` | valores con nombre: números, textos, sí/no o listas | opcional | sí |
| `stackSnapshot` | valores sueltos escritos en la petición; entran debajo de `data` | opcional | sí |
| `status` | `DRAFT` (en preparación) o `READY` (listo); lo calcula el servidor | no | sí |
| `missing` | qué falta para estar listo | no | sí |
| `golden`, `goldenRunId` | si tiene un resultado de referencia, y cuál (GSM7) | no | sí |
| `createdBy`, `createdAt`, `updatedAt` | quién y cuándo | no | sí |

```json
{ "id": 5, "name": "Voz con ruido", "description": "Grabación de prueba, 44,1 kHz",
  "projectId": 4, "pipelineVersion": 3,
  "data": [ { "id": 21, "ref": "signal:12", "role": "input", "available": true } ],
  "config": { "cutoff": 0.2 },
  "status": "READY", "missing": [],
  "golden": true, "goldenRunId": 17,
  "createdBy": 1, "createdAt": "2026-12-15T12:00:00Z", "updatedAt": "2026-12-15T12:00:00Z" }
```

Un borrador, preparado antes de tener el programa:

```json
{ "id": 6, "name": "EURUSD tranquilo", "projectId": null, "pipelineVersion": null,
  "data": [ { "id": 22, "ref": "dataset:3", "role": "velas", "available": true } ],
  "config": { "window": 20 },
  "status": "DRAFT", "missing": ["projectId"] }
```

Está `READY` cuando se cumple todo esto:
1. tiene proyecto, y su versión tiene al menos un paso;
2. todos sus datos existen y se pueden usar (§8);
3. `config` tiene todos los nombres que el programa usa;
4. tiene datos, **solo si el programa los necesita**.

Cómo se sabe lo último: el servidor mira los pasos hasta la primera operación. Cuenta lo que ya hay en el stack (`data`, `stackSnapshot`, `LOAD`, números y nombres de `config`) y lo compara con lo que esa operación pide. Si no alcanza, `missing` dice `data`. Un paso `ALGORITHM` solo los pide si usa `"$stack"`.

| Programa, sin `data` | ¿Listo? |
|---|---|
| `ALGORITHM` con sus números en `params` | sí |
| `RPN` `1 2 +` | sí (MerLabCore lo rechaza al calcular: su `+` suma listas o señales, no dos números sueltos) |
| `RPN` `x y +`, con `x` e `y` como listas en `config` | sí |
| `RPN` `fft` | no: falta `data` |

`READY` no promete que el cálculo salga bien; solo que se puede lanzar. Un WAV hay que importarlo antes: `file:` solo carga textos e imágenes.

`/scenarios/{id}/entities` cambia esa misma lista `data` de uno en uno. El tipo `PIPELINE` previsto en A6 sobra, porque el programa va en `projectId` (**P5**). `MODEL` queda para el grupo H.

## 5. Ejecución

La crea el servidor y no se cambia. Guarda todo lo necesario para saber qué se ejecutó.

| Campo | Qué es |
|---|---|
| `id`, `scenarioId`, `jobId` | la ejecución, su escenario y el job que la hizo |
| `status` | `RUNNING`, `COMPLETED`, `FAILED` o `CANCELLED` |
| `userId` | quién la lanzó; en un horario, su dueño |
| `projectId`, `pipelineVersion` | el programa usado |
| `revision` | `FIXED` (la versión del escenario) o `LATEST` (la que estaba en uso) |
| `steps` | copia de los pasos ejecutados |
| `config` | copia de la configuración usada |
| `data[].ref`, `data[].sha256` | los datos y su huella |
| `outputs` | el stack final |
| `metrics` | números con nombre que dan los algoritmos |
| `error` | por qué falló; solo en `FAILED` |
| `startedAt`, `finishedAt` | cuándo |

```json
{ "id": 17, "scenarioId": 5, "jobId": "0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48",
  "status": "COMPLETED", "userId": 1,
  "projectId": 4, "pipelineVersion": 3, "revision": "FIXED",
  "steps": [ { "kind": "RPN", "operation": "norm" }, { "kind": "RPN", "operation": "cutoff lpf" } ],
  "config": { "cutoff": 0.2 },
  "data": [ { "ref": "signal:12", "sha256": "9f2c…" } ],
  "outputs": [ { "type": "SIGNAL", "value": [0.5, 0.6, 0.58, 0.464] } ],
  "metrics": {},
  "startedAt": "2026-12-15T12:00:00Z", "finishedAt": "2026-12-15T12:00:01Z" }
```

- **Huella:** SHA-256 de los valores, la forma y los metadatos, sin contar el nombre. Los valores guardados no se pueden cambiar por REST, pero los metadatos sí, por ejemplo `sampleRate`.
- **Reinicio del servidor:** si el job se interrumpe, termina en `FAILED` con `SERVER_RESTART`, y sus ejecuciones en `RUNNING` también. Las que ya habían terminado no cambian. Pasa lo mismo si el job se cancela o se acaba su tiempo: la ejecución recibe el estado final del job.
- **Copia de los pasos:** así se puede leer una ejecución antigua aunque se borre el proyecto.
- **Uno o muchos:** una petición crea **un job**, con una ejecución por escenario. Es lo mismo que necesita un horario, que lanza un solo job. Por eso la ejecución tiene su propio estado.
- **El job y sus ejecuciones (GSM6.1):** el job termina en `COMPLETED` si al menos un escenario se calculó; su resultado dice cómo acabó cada uno (`runs`). Si no se calculó ninguno, el job termina en `FAILED` con el primer motivo.
- **Sin rastro ajeno:** si el usuario no ve un escenario, no se guarda nada en el historial de ese escenario; solo lo dice el job.
- **Comparar (GSM7.1):** se comparan `outputs` (tipo y valor) y `metrics`. Dos números son iguales si no se separan más que `tolerance`. `changed` avisa si entre las dos ejecuciones cambió `program`, `config` o `data` (por la huella).
- **Referencia (GSM7.2):** una ejecución terminada en `COMPLETED` puede ser la referencia de su escenario. La elige quien puede cambiar el escenario.
- **Regresión (GSM7.2):** el job `SCENARIO_REGRESSION` ejecuta los escenarios con referencia y compara. Su `payload` puede llevar `scenarioIds`, `revision` y `tolerance`; sin `scenarioIds` son todos los que ve el usuario en ese momento. Un resultado distinto no es un error: el job termina en `COMPLETED` y `passed` dice si todo fue igual.
- **Horarios (GSM7.3):** un horario de `/schedules` con `ML_SCENARIO` ejecuta uno o varios escenarios, y con `SCENARIO_REGRESSION` los compara con su referencia. Lo que se borró o no está listo se omite, y el resultado del job lo dice.
- Los resultados grandes se guardan con un paso `SAVE`; `outputs` tiene los mismos límites que el stack.

## 6. Cómo se ejecuta

Las tres peticiones responden **202**: el trabajo sigue en un job, con sus eventos por WebSocket.

### El programa, desde el botón Run del workspace

`POST /projects/{id}/pipeline/runs`

| Campo | Qué es |
|---|---|
| `version` | versión del pipeline; sin ella, la que está en uso |
| `data`, `config`, `stackSnapshot` | como en el escenario; todos opcionales |
| `batch` | calcular datos largos por partes (G3, DA-017); opcional |

```json
{ "version": 3,
  "data": [ { "ref": "signal:12", "role": "input" } ],
  "config": { "cutoff": 0.2 } }
```

Respuesta:

```json
{ "jobId": "5e1f0a52-8c1b-4c57-9d0a-3c1f5f0f2b11", "type": "ML_PIPELINE", "status": "PENDING",
  "createdAt": "2026-12-15T12:00:00Z" }
```

El resultado queda **en el job**: `GET /jobs/{jobId}/result`. No crea ningún escenario ni entra en ningún historial.

```json
{ "projectId": 4, "pipelineVersion": 3, "config": { "cutoff": 0.2 },
  "data": [ { "ref": "signal:12", "sha256": "9f2c…" } ],
  "outputs": [ { "type": "SIGNAL", "value": [0.5, 0.6, 0.58, 0.464] } ],
  "metrics": {}, "saved": [] }
```

Se ejecuta lo guardado: el frontend guarda el pipeline antes de Run. `saved` tiene las referencias que creó `SAVE`. Si falta algo para ejecutar, la respuesta es 409 y no hay job.

**Qué puede faltar (409, GSM3.2).** Hay un detalle por cada cosa: `steps`, `config.cutoff`, `data` o la referencia, por ejemplo `signal:12`. Son los mismos nombres que usará `missing` en el escenario.

**Eventos.** Cada paso da `STARTED` y `COMPLETED`, o `FAILED`, con el nodo `steps[0]`, `steps[1]`… `COMPLETED` dice qué queda arriba del stack y qué se guardó. Si se cancela el job, se detiene antes del paso siguiente.

**Por partes (`batch`, G3).** `{ "chunkSize": 10000, "overlap": 19, "parallelism": 4 }`; los tres campos son opcionales (10000, 0 y 1).

- Se corta el dato más largo, y los que tienen el mismo largo. Lo corto, como los pesos de un filtro, va entero a cada parte.
- `overlap` son valores de antes del corte que la parte recibe otra vez: `ventana - 1` para `movavg`, 1 para `deriv`, 6 veces sigma para `gsmooth`. Con eso el resultado es igual que entero. `lpf`, `hpf` y `bpf` recuerdan todo lo anterior, cada vez menos: cuanto mayor es `overlap`, menor es la diferencia.
- No van por partes (400, con el paso): `norm`, `fft`, `intg`, las estadísticas, `lqr`, lo que cambia el largo (`dec`, `ip`, `conv…`), los generadores y los algoritmos. Sin `batch` funcionan como siempre.
- Eventos: `parts` al empezar y `parts[3]` con `4 of 12`; como mucho unos 100.
- Un resultado guardado con más de 1 000 000 de valores vuelve como referencia (`signal:40`) en `outputs`.

### Un escenario

`POST /scenarios/{id}/runs`

| Campo | Qué es |
|---|---|
| `revision` | `FIXED`, la versión del escenario (por defecto), o `LATEST`, la que está en uso en el proyecto |

```json
{ "revision": "LATEST" }
```

La respuesta es el job, de tipo `ML_SCENARIO`. La ejecución aparece en `GET /scenarios/{id}/runs` cuando el job empieza. Si el escenario no está listo, la respuesta es 409 con lo que falta, y no hay job.

### Muchos escenarios

`POST /scenarios/runs`

```json
{ "scenarioIds": [5, 6, 99], "revision": "FIXED" }
```

Respuesta, con los que se ejecutan y los omitidos con su motivo:

```json
{ "job": { "jobId": "0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48", "type": "ML_SCENARIO", "status": "PENDING",
           "createdAt": "2026-12-15T12:00:00Z" },
  "accepted": [5],
  "skipped": [
    { "scenarioId": 6, "reason": "NOT_READY", "missing": ["projectId"] },
    { "scenarioId": 99, "reason": "NOT_FOUND", "missing": [] } ] }
```

- `NOT_READY`: le falta algo. `NOT_FOUND`: no existe, o no lo puedes ver.
- `FORBIDDEN`: lo ves, pero no lo puedes ejecutar, porque ya no eres miembro del proyecto.
- De 1 a 500 escenarios; un id repetido cuenta una vez. Si no se puede ejecutar ninguno, la respuesta es 409 con los motivos.
- El servidor lo comprueba todo otra vez al ejecutar. Si algo cambió entre tanto, esa ejecución termina en `FAILED` y las demás siguen.

## 7. Use case

Desde GSM8 se guarda. Cómo se ejecuta está al final de esta sección.

| Campo | Qué es | Petición | Respuesta |
|---|---|---|---|
| `id` | id | no | sí |
| `name`, `description` | el problema que resuelve | sí / opcional | sí |
| `references` | proyectos y escenarios que usa | opcional | sí |
| `references[].type`, `references[].id` | `PROJECT` o `SCENARIO`, y su id | sí | sí |
| `references[].role` | para qué sirve | opcional | sí |
| `references[].available` | `false` si se borró o no lo puedes ver | no | sí |
| `operations` | operaciones propias: `name` y `params` libres; no se comprueban | opcional | sí |
| `createdBy`, `createdAt`, `updatedAt` | quién y cuándo | no | sí |

```json
{ "id": 2, "name": "Análisis de EURUSD", "description": "Compara dos mercados con el mismo programa",
  "references": [
    { "type": "PROJECT", "id": 4, "role": "indicadores", "available": true },
    { "type": "SCENARIO", "id": 6, "role": "mercado tranquilo", "available": true } ],
  "operations": [ { "name": "Comparar resultados", "params": { "tolerance": 0.001 } } ],
  "createdBy": 1, "createdAt": "2026-12-15T12:00:00Z", "updatedAt": "2026-12-15T12:00:00Z" }
```

En Java se llama `MerLabUseCaseDTO`, porque `UseCaseDTO` ya es de Pegasus. Lo ven su dueño y un ADMIN.

### Cómo se ejecuta (GSM9, DA-016)

> **Estado:** aprobado por el usuario el 15.12.2026. Hecho en GSM10 (guardar) y GSM11 (ejecutar).

**Qué faltaba.** `references` y `operations` son dos listas separadas, así que no se puede decir que una operación va entre dos escenarios. FlowScope V004 muestra además entradas (`inputs`), pasos (`steps`) y salidas (`outputs`), que no se guardan. No sobra nada: `references` y `operations` se quedan como están, para apuntar ideas.

**Campos nuevos del use case**

| Campo | Qué es | Petición | Respuesta |
|---|---|---|---|
| `config` | valores con nombre, como en un escenario; los usan los pasos que no son `SCENARIO` | opcional | sí |
| `steps` | lo que se ejecuta, en orden, uno tras otro | opcional | sí |
| `steps[].name` | nombre único del paso, para usar su resultado después | sí | sí |
| `steps[].kind` | `SCENARIO`, `PROJECT`, `RPN`, `ALGORITHM`, `SAVE` o `COMPARE` | sí | sí |
| `steps[].id` | el escenario o el proyecto; solo en esos dos | según `kind` | sí |
| `steps[].pipelineVersion` | versión fija del proyecto; sin ella, la que está en uso al guardar | opcional | sí |
| `steps[].input` | nombres de pasos anteriores; sus resultados entran en el stack en ese orden | opcional | sí |
| `steps[].operation`, `steps[].params` | lo mismo que en un paso de pipeline; en `COMPARE`, `params.tolerance` | según `kind` | sí |
| `output` | nombre del paso cuyo resultado es el del use case; sin él, el último | opcional | sí |
| `status`, `missing` | `DRAFT` o `READY`, y qué falta | no | sí |

**Nombres de `missing` (GSM10.2):** `steps` (no hay pasos), `config.window` (falta un valor), `steps[0].id` (se borró o no lo puedes ver), `steps[0].input` (la operación necesita datos), `steps[0].scenario.projectId` (lo que le falta a ese escenario) y `steps[1].project.signal:12` (lo que le falta a ese proyecto). Si un paso tiene `input`, solo al ejecutar se sabe si los datos bastan. Una comparación no puede ser `input` de otro paso, porque no da datos.

**Qué hace cada paso**

| `kind` | Qué hace | `input` |
|---|---|---|
| `SCENARIO` | ejecuta el escenario con **sus propios** datos y configuración | no se permite |
| `PROJECT` | ejecuta el pipeline del proyecto sobre los resultados anteriores | de 0 a varios |
| `RPN`, `ALGORITHM`, `SAVE` | como un paso de pipeline | de 0 a varios |
| `COMPARE` | compara dos resultados, como `/scenarios/{id}/runs/{a}/compare/{b}` | exactamente dos |

**Ejemplo de audio:** limpiar una voz, guardarla y calcular su espectro. Un espectro de `fft` tiene números complejos y hoy no se puede guardar con `SAVE`; se ve en el resultado del paso.

```json
{ "name": "Limpiar y analizar una voz", "config": {},
  "steps": [
    { "name": "limpia",   "kind": "SCENARIO", "id": 5 },
    { "name": "espectro", "kind": "PROJECT",  "id": 8, "pipelineVersion": 2, "input": ["limpia"] },
    { "name": "guardado", "kind": "SAVE",     "operation": "signal:Voz limpia", "input": ["limpia"] } ],
  "output": "espectro" }
```

**Ejemplo de trading:** dos medias de EURUSD, la diferencia entre ellas y una comprobación. Solo calcula; no envía órdenes.

```json
{ "name": "Dos medias de EURUSD", "config": {},
  "steps": [
    { "name": "rapida",     "kind": "SCENARIO", "id": 6 },
    { "name": "lenta",      "kind": "SCENARIO", "id": 7 },
    { "name": "diferencia", "kind": "RPN",      "operation": "-", "input": ["rapida", "lenta"] },
    { "name": "iguales",    "kind": "COMPARE",  "params": { "tolerance": 0.001 }, "input": ["rapida", "lenta"] } ],
  "output": "diferencia" }
```

Los dos ejemplos se prueban de verdad (`UseCaseRunResourceTest`) y están en Swagger.

**La ejecución de un use case**

- `POST /usecases/{id}/runs` crea **un job** (`ML_USE_CASE`) y una ejecución. Si el use case no está listo, 409 con lo que falta.
- La ejecución guarda una copia de los pasos y de `config`, y para cada paso: `status`, `outputs`, `metrics`, `error`, cuándo empezó y cuándo acabó.
- Un paso `SCENARIO` crea una ejecución normal de ese escenario, que se ve en su historial; el use case guarda su `runId`.
- **Si un paso falla, se para:** ese paso queda en `FAILED` con su motivo, los siguientes en `SKIPPED`, y el use case en `FAILED`. Lo ya calculado se conserva, también lo guardado con `SAVE`.
- Un `COMPARE` con diferencias **no es un fallo**: el resultado dice si son iguales y en qué se diferencian. Es lo mismo que en la regresión.
- `input` pone en el stack **todo** el resultado de cada paso, no solo lo de arriba; el primer nombre queda abajo.
- `GET /usecases/{id}/runs` da las ejecuciones sin `outputs`, porque pueden ser grandes; `GET /usecases/{id}/runs/{runId}` da todo.
- Un `COMPARE` guarda `comparison` (`equal`, `differenceCount`, `differences`, `tolerance`) en vez de `outputs`.
- Si entre pedirlo y empezar deja de estar listo, la ejecución queda en `FAILED` y sus pasos en `SKIPPED`.
- Cancelar, límite de tiempo y reinicio del servidor: como en un escenario (§5).
- Lo ejecutan su dueño y un ADMIN. Los permisos sobre escenarios y proyectos se comprueban otra vez al ejecutar.
- Los use cases ya guardados siguen siendo válidos: sin `steps` quedan en `DRAFT`.

**Un grafo, más adelante:** se puede añadir sin romper nada. `name` e `input` ya dicen qué paso usa el resultado de cuál; faltaría ejecutar a la vez los pasos independientes y, si hace falta, un campo opcional para esperar a otro paso. Los use cases guardados se ejecutarían igual.

**Fuera de este diseño:** partes a la vez y condiciones, horarios de use cases y una referencia (`golden`) del use case. Se deciden aparte si hacen falta.

## 8. Quién puede hacer qué

Se suma a los roles de siempre: para crear o ejecutar hace falta ANALYST.

| Acción | Dueño del proyecto | Miembro | Otro usuario |
|---|---|---|---|
| Ver el pipeline y los escenarios del proyecto | sí | sí | 404 |
| Cambiar el pipeline | sí | 403 | 404 |
| Ejecutar el pipeline o un escenario del proyecto | sí | sí | 404 |
| Crear un escenario en el proyecto | sí | sí | 404 |
| Cambiar un escenario | los suyos | los suyos | 404 |
| Borrar un escenario | todos los del proyecto | los suyos | 404 |

Un ADMIN puede todo. Un escenario sin proyecto lo ven solo su creador y un ADMIN.

**Datos prestados.** Las señales, datasets y archivos siguen siendo privados. Un dato ajeno solo se puede usar en un proyecto mientras **su dueño lo mantiene** allí, de una de estas dos formas:
1. en un escenario suyo del mismo proyecto;
2. en un `LOAD` de la versión en uso del pipeline, si es el dueño del proyecto (**P4**).

- Se comprueba al añadir el dato, al calcular si el escenario está listo y **otra vez al ejecutar**.
- Si el dueño lo retira, o su escenario deja de estar en el proyecto, el préstamo termina. El escenario que lo usaba pasa a `DRAFT` y `missing` dice cuál falta, por ejemplo `signal:12`.
- Cuenta la versión **en uso**, no las antiguas: como una versión no se borra, si contaran todas el dueño no podría retirar nunca un dato.
- Un miembro no puede volver a prestar un dato ajeno: solo cuenta lo que mantiene su dueño.
- Al guardar el pipeline se comprueba que los datos de sus `LOAD` son del dueño del proyecto.
- El préstamo solo sirve para ejecutar. `GET /signals/{id}` sigue dando 404 a los demás.
- Lo que guarda un paso `SAVE` es de quien ejecuta.
- Si se borró el usuario dueño, el dato se queda sin dueño. Sigue prestado mientras esté en un escenario del proyecto que también se quedó sin creador.

**Los jobs.** `/jobs` y `/schedules` aceptan cualquier `payload`, así que el permiso se comprueba **al ejecutar**, con el usuario del job y sus roles leídos de la base. El `payload` nunca dice quién es ADMIN.

## 9. Qué pasa al borrar

**Regla (P1):** cada uno puede borrar lo suyo. Lo que apuntaba a ello no se borra: queda avisado.

| Se borra | Qué pasa |
|---|---|
| un proyecto | se borran su pipeline y sus versiones. Los escenarios quedan sin proyecto, en `DRAFT`, con su historial. Workspaces y use cases muestran `available: false`. Como hoy, un proyecto con señales da 409 |
| una señal, dataset o archivo | el escenario muestra `available: false` y pasa a `DRAFT`. Su historial se queda. Un pipeline con ese `LOAD` falla al ejecutarse y dice qué falta |
| un escenario, por su creador o por el dueño del proyecto | se borran sus ejecuciones. Los horarios que lo usan lo omiten y lo dicen |
| un miembro sale del proyecto | sus escenarios siguen en el proyecto. Él los ve, pero no los ejecuta |
| un usuario (**P2**) | se borran sus workspaces, sus use cases y sus escenarios sin proyecto. Los que están en un proyecto se quedan sin creador, como ya pasa con las señales, y solo entonces los puede cambiar el dueño del proyecto |

¿Por qué no un 409 al borrar datos en uso? Porque entonces el escenario de otro miembro te impediría borrar tus propios datos.

## 10. Propuestas aprobadas

| Nº | Qué dice |
|---|---|
| P1 | Siempre puedes borrar lo tuyo; quien lo usaba queda avisado (§9) |
| P2 | Al borrar un usuario: fuera lo personal, se queda lo que está en un proyecto (§9) |
| P3 | La configuración entra en el programa por su nombre, y un paso `RPN` puede ser una expresión corta (§2) |
| P4 | Los datos de un `LOAD` del pipeline se prestan a los miembros que lo ejecutan (§8). **Amplía el punto 4 de DA-015**, que solo habla de los datos de los escenarios |
| P5 | Se quitan tres cosas de A6 que sobran: el nombre propio del pipeline, `/pipelines/{id}/steps` (cada `PUT` guarda la lista entera) y el tipo `PIPELINE` de las entidades del escenario |
| P6 | Las cuatro tablas de pipelines de v1 se renombran a `v1_…` y se crean de nuevo. La de versiones guardaba resultados, no pasos. No se pierde ninguna fila. Los escenarios de v1 se conservan como borradores |

## 11. Endpoints que salen de aquí

| Ruta | Métodos | Paso |
|---|---|---|
| `/projects/{id}/pipeline` | GET, PUT | GSM2.4 |
| `/projects/{id}/pipeline/versions` | GET | GSM2.4 |
| `/projects/{id}/pipeline/current-version` | GET, PUT | GSM2.4 |
| `/projects/{id}/pipeline/runs` | POST | GSM3.3 |
| `/workspaces`, `/workspaces/{id}` | GET, POST, PUT, DELETE | GSM4.3 |
| `/scenarios`, `/scenarios/{id}` | GET, POST, PUT, DELETE | GSM5.4 |
| `/scenarios/{id}/entities` | GET, POST | GSM5.4 |
| `/scenarios/{id}/entities/{entityId}` | DELETE | GSM5.4 |
| `/scenarios/{id}/runs` | GET, POST | GSM6.3 |
| `/scenarios/runs` | POST | GSM6.3 |
| `/scenarios/{id}/runs/{a}/compare/{b}`, `/scenarios/{id}/golden`, `/scenarios/golden/runs` | GET, PUT, POST | GSM7.4 |
| `/usecases`, `/usecases/{id}` | GET, POST, PUT, DELETE | GSM8.3; con `steps`, GSM10.3 |
| `/usecases/{id}/runs` | GET, POST | GSM11.4 |
| `/usecases/{id}/runs/{runId}` | GET | GSM11.4 |
