# ModelForge · API

**Estado:** decidido por el usuario el 16.12.2026 (DA-023): se empieza con la lista de modelos. El programa del Mac mini está hecho (H3.5).

## Qué hay hoy

| Dónde | Qué dice |
|---|---|
| `archi-docs/ModelForge/Settings` (plan de proyecto y prompt inicial) | Un proyecto en Python para adaptar un LLM propio con LoRA. Primer caso: convertir preguntas en SQL para el RAG. Dice expresamente: de momento sin API REST. |
| `MerLab-Oekosystem-Updated.md` | El taller de modelos de MerLab: entrenar, adaptar, evaluar, experimentar y administrar modelos. Estado: en desarrollo o planeado. |
| `MERLIN-Cluster/Infrastructure/Coddy.md` | El Mac mini Coddy empieza con fine-tuning. Primero MLX-LM. Menciona un `ModelRegistry`, una lista de modelos, todavía sin diseñar. |
| `C:\merLab\projects\llm_finetune_lab` | Carpetas vacías y un README corto. |
| Diseño del servidor (Revisión 3 §8) | El servidor envía un entrenamiento al Mac mini, pregunta cómo va y descarga el modelo. |

El diseño del servidor iba por delante: describe una API que nadie ha construido.

## Quién necesita ModelForge

- **MerLabCore, no.** No usa LLM, y desde H2 sus modelos se entrenan y se usan en este servidor.
- **El RAG, sí, más adelante.** Es quien usa los LLM. Podría usar un modelo adaptado, por ejemplo el de preguntas a SQL.
- **FlowScope, un poco.** Podría mostrar qué modelos hay y qué tan buenos son.

## ModelForge es el taller, y empieza con una lista de modelos

ModelForge es el nombre del proyecto en Python del Mac mini, con dos partes:

1. **El taller:** los scripts de Python que ya se usan o se vayan haciendo. Cada uno sigue funcionando como ahora.
2. **La lista de modelos:** una ficha pequeña por modelo y un programa que las muestra por HTTP. Solo informa; no entrena ni ejecuta nada.

### La ficha de un modelo

Un archivo `model.json` en la carpeta de cada modelo. Solo `name`, `task` y `status` son obligatorios. Los valores son inventados:

```json
{
  "name": "text-to-sql",
  "version": 1,
  "task": "Questions to SQL",
  "status": "READY",
  "baseModel": "name of the base model",
  "method": "LoRA",
  "format": "safetensors",
  "sizeBytes": 1200000000,
  "trainedAt": "2026-12-10T18:00:00Z",
  "dataset": "text_to_sql_sample.jsonl",
  "metrics": {"validSql": 0.93},
  "usedBy": ["PegasusRAG"],
  "notes": "First experiment"
}
```

`status`: `EXPERIMENT`, `READY` o `RETIRED`.

### La API en el Mac mini

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/health` | funciona, y su versión |
| GET | `/models` | todas las fichas |
| GET | `/models/{name}` | una ficha |

Las fichas llegan como una lista JSON: `[{…}, {…}]`. `/health` responde `{"status":"UP","version":"0.1.0"}`.

Solo en la red de casa y con una clave en la cabecera `X-API-Key`. La clave va en la configuración local, nunca en git.

Los modelos de Ollama salen también en la lista, sin ficha (usuario, 17.12.2026). `task` se deduce de lo que Ollama dice que saben hacer, `status` es siempre `READY` y `notes` empieza por `Ollama`.

### En StackFlowServer

| Método | Ruta | Respuesta | ¿Estaba en el diseño? |
|---|---|---|---|
| GET | `/modelforge/status` | si está instalado y si responde | sí |
| GET | `/modelforge/models` | la lista del Mac mini | no, se añade con DA-023 |

Si el Mac mini está apagado, el servidor sigue funcionando y lo dice en `/modelforge/status`.

## Qué queda para más adelante

Nada se quita del diseño. **Entrenar por API** (enviar la orden, ver el progreso, descargar el modelo) espera hasta que haya en el Mac mini un entrenamiento que se repita y funcione solo. Hacerlo antes obliga a inventar los ajustes sin conocerlos.

## Cómo queda H3

| Paso | Antes | Ahora |
|---|---|---|
| H3.1 | puerto, y el servidor dice que no está instalado | igual |
| H3.2 | decidir la API con el usuario | este documento |
| H3.3 | módulo que habla con el Mac mini | lee el estado y la lista; tests con un Mac mini simulado |
| H3.4 | entrenar por API + `/modelforge/status` | `/modelforge/status` y `/modelforge/models` |
| H3.5 | prueba real | leer la lista real del Mac mini |
| H4 | — | entrenar por API, cuando el taller esté maduro |

## Cómo quedó H3.5

- Corre en **Archi**, el Mac mini que ya usa Pegasus. El mismo programa vale para Coddy.
- Es un solo archivo de Python, sin librerías. Está fuera de este repositorio, en `C:\merLab\projects\StackFlowServer\modelforge-mac`.
- El módulo `stackflow-adapter-modelforge` se compila siempre; `-P!modelforge` lo quita.
