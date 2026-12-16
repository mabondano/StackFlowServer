# Entrenar un modelo y predecir con él

Un modelo pequeño de MerLabCore que aprende qué tipo de flor es por el tamaño de sus pétalos. Todo ocurre en este servidor. Los modelos grandes van al Mac mini, con ModelForge.

[flowers.json](../examples/flowers.json) tiene doce flores inventadas: en `inputs`, el largo y el ancho del pétalo en centímetros; en `targets`, el tipo (0, 1 o 2).

```mermaid
flowchart LR
    A[flowers.json] -->|POST /files| B[file]
    B -->|POST /datasets/import| C[dataset]
    C -->|POST /models/id/train| D[model version 1]
    D -->|POST /models/id/predict| E[kind of flower]
```

## Con Swagger

Abre `http://localhost:8090/stackflow/q/swagger-ui` y entra. Cada respuesta trae el `id` que necesita el paso siguiente.

1. **`POST /files`**: sube `docs/v2/examples/flowers.json`.
2. **`POST /datasets/import`**: con el `id` del archivo:
   ```json
   {"fileId":"1","format":"JSON","options":{"name":"flowers"}}
   ```
3. **`POST /models`**: el ejemplo ya sirve. Crea el modelo «Flowers», con un bosque de árboles.
4. **`POST /models/{id}/train`**: el ejemplo ya sirve; cambia solo `dataset:3` por el `id` de tu dataset.
5. **`GET /models/{id}`**: cuando `status` es `READY`, el modelo ya ha aprendido.
6. **`POST /models/{id}/predict`**: el ejemplo pregunta por dos flores. La respuesta es el tipo 0 para la primera y el tipo 2 para la segunda.

## Cómo se escribe el entrenamiento

| Campo de `params` | Qué es |
|---|---|
| `params` | con qué se crea el algoritmo: cuántos árboles, profundidad… |
| `actions` | qué se hace para aprender |
| `predict` | qué se hace para predecir |
| `output` | opcional: qué resultado se devuelve, por ejemplo `state.labels` |

- En `actions`, `"$stack"` es tu dataset; `"$stack.inputs"` y `"$stack.targets"` son sus dos tablas.
- En `predict`, `"$stack"` es cada entrada que envías.
- `GET /ml/algorithms/{id}` muestra los nombres de cada algoritmo.

## Qué queda guardado

- Cada entrenamiento crea una versión nueva. Las anteriores siguen disponibles: escribe `"version":1` al predecir.
- El servidor guarda la receta del entrenamiento, con sus datos, en un archivo del modelo (`GET /models/{id}/files`). Si borras ese archivo, esa versión ya no puede predecir.
- El modelo entrenado está en memoria. Después de reiniciar, la primera predicción tarda más, porque el servidor repite el entrenamiento.
- Un dataset importado de CSV no tiene `targets`. Para aprender con respuestas correctas, usa un JSON como el de este ejemplo.
