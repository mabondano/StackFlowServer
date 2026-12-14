# Cómo se usa un algoritmo de MerLabCore por REST

**Paso:** E4.6 · **Fecha:** 11.12.2026 · **Estado:** aprobado por el usuario ([DA-012](DECISIONES.md)). Se programa en E4.7–E4.11.

> **En una frase:** una petición crea el algoritmo, le pide una o varias acciones y recibe números. El mismo formato sirve para todo el catálogo.

## 1. La petición

`POST /ml/algorithms/{id}/runs`

| Campo | Qué es | ¿Obligatorio? |
|---|---|---|
| `params` | valores para crear el algoritmo (su constructor) | no, si sus funciones se llaman sin crear nada |
| `create` | otra forma de crearlo, si la clase la ofrece, por ejemplo `randomModel`; en un enum, su función, por ejemplo `SIGMOID` (E8.1) | no |
| `actions` | lista de acciones, en orden | sí |
| `actions[].name` | el método: `fit`, `train`, `predict`, `detect`… | sí |
| `actions[].data` | todo lo que recibe ese método | según el método |
| `mode` | `sync` (espera la respuesta) o `async` (job) | no; `async` |

Los nombres son **los mismos que en tu código Java**. El servidor los lee de la librería, así que no hay que escribir nada por cada clase.

**Por qué una lista de acciones y no una sola.** Casi siempre se necesitan dos: aprender y después predecir. El servidor no guarda el algoritmo entre dos peticiones, así que las dos van juntas. Guardar modelos entrenados es un tema aparte (grupo H).

## 2. La respuesta

| Campo | Qué es |
|---|---|
| `success` | `true` si todo salió bien |
| `results` | lo que devolvió cada acción, en el mismo orden |
| `state` | lo que se puede leer del algoritmo al final: centros, grupos, pesos… |

Solo números, textos y listas (DA-010). Lo que la clase escriba en la consola no se devuelve ni llega al log.

## 3. Ejemplos reales

Todas estas peticiones se han ejecutado con MerLabCore en un prototipo desechable. Las respuestas son las que dio; los números largos están recortados a 4 decimales.

### Aprende solo: K-Means

```json
{ "params": { "k": 2, "maxIters": 100, "seed": 42 },
  "actions": [
    { "name": "fit", "data": { "inputs": [[1.0, 2.0], [1.1, 1.9], [8.0, 9.0], [8.2, 9.1]] } } ] }
```
```json
{ "success": true,
  "results": [ { "name": "fit" } ],
  "state": { "labels": [1, 1, 0, 0], "centroids": [[8.1, 9.05], [1.05, 1.95]] } }
```

### Necesita un entrenador: Random Forest

En MerLabCore entrena otra clase, `RandomForestTrainer`. No hay que saberlo: si la clase no tiene `train`, el servidor busca su entrenador.

```json
{ "params": { "treeCount": 5, "maxDepth": 3, "minSamplesSplit": 2, "seed": 42 },
  "actions": [
    { "name": "train", "data": {
        "data": { "inputs": [[1, 1], [1, 2], [8, 8], [9, 8]], "targets": [[0], [0], [1], [1]] },
        "epochs": 1, "learningRate": 0.1 } },
    { "name": "predict", "data": { "features": [8.5, 8] } } ] }
```
```json
{ "success": true, "results": [ { "name": "train" }, { "name": "predict", "value": [1.0] } ], "state": {} }
```

Si hay varios entrenadores, se elige con `"trainer": "KNearestTrainer2"`. Si el entrenador tiene sus propios valores, van en `"trainerParams"`.

### Una clase dentro de otra: red neuronal que aprende XOR

```json
{ "params": { "layers": [
      { "weights": [[0.5, -0.4], [0.3, 0.8], [-0.6, 0.5]], "biases": [0.1, -0.1, 0.2], "activation": "TANH" },
      { "weights": [[0.7, 0.2, -0.3]], "biases": [0.0], "activation": "SIGMOID" } ] },
  "actions": [
    { "name": "train", "data": {
        "data": { "inputs": [[0, 0], [0, 1], [1, 0], [1, 1]], "targets": [[0], [1], [1], [0]] },
        "epochs": 5000, "learningRate": 0.5 } },
    { "name": "predict", "data": { "features": [0, 1] } },
    { "name": "predict", "data": { "features": [1, 1] } } ] }
```

Responde `0.9651` para `[0, 1]` y `0.0368` para `[1, 1]`: ha aprendido XOR.

### Un modelo creado al azar: BigGAN

```json
{ "create": "randomModel",
  "params": { "noiseSize": 2, "classCount": 2, "embeddingSize": 2, "outputSize": 3,
              "truncation": 0.8, "seed": 1, "scale": 0.5 },
  "actions": [ { "name": "sample", "data": { "seed": 3, "classIndex": 1 } } ] }
```

Responde `[0.1616, -0.3432, -0.0880]`.

### Solo una función: media móvil

```json
{ "actions": [ { "name": "movingAverage", "data": { "input": [1, 2, 3, 4, 5], "window": 3 } } ] }
```

Responde `[2.0, 3.0, 4.0]`.

## 4. Cómo se escribe cada tipo de dato

| En Java | En JSON |
|---|---|
| `int`, `long`, `double`, `boolean`, `String` | número, `true`/`false`, texto |
| `Signal`, `double[]`, `List<Double>` | `[1.0, 2.0, 3.0]` |
| `double[][]`, `List<Signal>` | `[[1, 2], [3, 4]]` |
| `DataSet` | `{"inputs": [[…]], "targets": [[…]]}` |
| `GraphDataSet` | `{"nodeCount": 3, "nodeFeatures": [[…]], "edges": [{"source": 0, "target": 1}]}` |
| opciones fijas (`enum`) | su nombre: `"EUCLIDEAN"` |
| otra clase de MerLabCore | un objeto con los valores de su constructor |
| una clase elegida entre varias | lo mismo, con su nombre: `{"class": "LeakyReLUActivation", …}` |
| función de un número | su nombre: `"tanh"`, `"sigmoid"`, `"relu"`… |
| función de una lista (`ToDoubleFunction<double[]>`, `UnaryOperator<double[]>`) | una fórmula en RPN, con `x` (la lista) o `x0`, `x1`… (sus números): `"x0 x0 * x1 +"` (E11.4). En una fórmula, `+ - * /` aceptan también números sueltos |
| `Random` | su semilla: `42` |
| `SignalStack` | una lista de señales; la última queda arriba: `[[1, 2], [3, 4]]` |
| `DatabaseManager` | no se envía: el servidor guarda en su propia base y devuelve `saved: ["signal:12"]` |

`NaN` e infinito van como texto, igual que ya hace el RPN.

**Una tabla desde fuera (E7).** Donde se pide un `DataSet` vale también un cargador de MerLabCore:

```json
{ "params": { "ds": { "class": "CSVDataLoader", "csvPath": "samples/house_prices.csv", "nColsInput": 3, "nColsTarget": 1 },
              "k": 1, "metric": "EUCLIDEAN" },
  "actions": [ { "name": "predict", "data": { "query": [760, 2, 10] } } ] }
```

| De dónde | Clases | Límite (DA-013) |
|---|---|---|
| un archivo | `CSVDataLoader`, `JSONDataLoader`, `HDF5DataLoader` | la carpeta `stackflow.ml.filesDir`; en `samples/` siempre hay tres tablas de muestra |
| otra dirección | `HTTPCSVDataLoader`, `HTTPJSONDataLoader` | los servidores de `stackflow.ml.httpHosts` |
| la base de datos | `DataSetDatabaseLoader` | tablas que empiezan por `ml_`; la dirección y la contraseña las pone el servidor |

## 5. Cómo se sabe qué pide cada algoritmo

`GET /ml/algorithms/{id}` lo dirá:

```json
{ "id": "com.merlab.signals.ml.KMeansProcessor2", "executable": true,
  "create":  [ { "name": "new", "params": [ { "name": "k", "type": "integer" },
                                            { "name": "maxIters", "type": "integer" },
                                            { "name": "seed", "type": "integer" } ] } ],
  "actions": [ { "name": "fit", "data": [ { "name": "inputs", "type": "list of signals" } ] } ] }
```

Además, cada familia tendrá sus datos de ejemplo listos en Swagger (E4.10 y grupos E5–E31). Si algo está mal, el error dice dónde y qué se esperaba:

- `params.k: must be a whole number`
- `actions[1]: needs [features], got [input]`
- `k must not exceed sample count` (lo dice el propio MerLabCore)

## 6. La curva de error

**El problema.** Ningún entrenador de MerLabCore devuelve el error de cada época: algunos dan el error final y otros nada. Sin eso, el frontend no puede dibujar la curva.

**Propuesta.** Un campo opcional en `train`: `"errorEvery": 10`. El servidor entrena en tramos de 10 épocas y mide el error después de cada uno. La respuesta trae `"errors": [0.25, 0.19, …]`.

**Comprobado.** De los 16 entrenadores probados, en 14 entrenar 60 épocas seguidas o 6 tramos de 10 da **exactamente** el mismo resultado. En los otros dos (`NeuralTuringMachineTrainer` y `DifferentiableComputerTrainer`) cambia, porque usan azar en cada llamada: ahí el campo se rechaza con un error claro. Lo mismo hará cualquier otro entrenador hasta comprobarlo en su paso.

A la larga, lo mejor es que MerLabCore devuelva esa lista. Se anotará en ACOMODO_MERLABCORE.

## 7. Qué parte del catálogo queda cubierta

| Clases | Cuántas |
|---|---|
| Encajan solas en este formato | **295 de 307** |
| Piden un archivo | 5 |
| Piden una fórmula | 7 |

«Encajan» significa que todos sus datos se pueden escribir en JSON. Que cada una calcule bien se comprueba en su paso (E5–E31). Algunas necesitan además algo de fuera, como un modelo LLM.

**Las 5 de archivo:** `SimpleLinearRegressionTrainer` (4 versiones) y `LinearRegressionTrainer` guardan el modelo en un archivo.
También `SignalGenerator` lee una señal de un archivo.
**Propuesta:** solo pueden usar **una carpeta** fijada en la configuración. Así, quien use el REST no puede leer ni escribir en cualquier sitio del servidor.

**Las 7 de fórmula:** `GeneticAlgorithmProcessor`, `SimulatedAnnealingProcessor`, `DeepEquilibriumProcessor`, `PhysicsResidualProcessor`, `PhysicsInformedOperatorProcessor`, `MixtureOfExpertsProcessor` y `MoETransformerProcessor`. En Java reciben una función escrita por ti.
**Propuesta:** escribir la fórmula en **RPN**, con tu propio motor. Cada una se conecta en el paso de su familia; hasta entonces responde que todavía no está disponible. No se quita ninguna.
**Conectadas en E11:** `GeneticAlgorithmProcessor` y `SimulatedAnnealingProcessor`. Las operaciones `+ - * /` de MerLabCore solo calculan con listas; en una fórmula, un número suelto entra como una lista que lo repite y sale otra vez como número. El RPN de la pila (E2) no cambia.
**Conectadas después:** `MixtureOfExpertsProcessor` y `MoETransformerProcessor` en E17, `PhysicsResidualProcessor` y `PhysicsInformedOperatorProcessor` en E26, y `DeepEquilibriumProcessor` en E31.13 (`x0, x1, ...` son el estado y después la entrada). Ya no queda ninguna esperando; el ejemplo del error 409 de Swagger usa ahora un componente (`Signal`).

## 8. Qué cambia respecto a lo acordado antes

- El roadmap hablaba de un campo `data` y **una** acción. Ahora hay una lista `actions`, y `data` va dentro de cada una.
- `AlgorithmResultDTO` recibe `results` y `state`. Su campo `metrics`, que nadie usa todavía, deja de hacer falta y se retira.
- Los algoritmos no pasan por el carril de una en una de las demos: pueden ejecutarse varios a la vez.

## 9. Lo que aprobó el usuario

1. El formato: `params` + lista de `actions`, con respuesta en `results` y `state` (§1, §2, §8).
2. La curva de error con `errorEvery` (§6).
3. Los archivos, solo en una carpeta de la configuración (§7).
4. Las fórmulas, en RPN (§7).

## 10. Qué se hace después

| Paso | Qué |
|---|---|
| E4.7 | el servidor lee las clases y ejecuta el primero de verdad, K-Means |
| E4.8 | todos los tipos de dato de §4 |
| E4.9 | el endpoint `POST /ml/algorithms/{id}/runs`, directo y como job |
| E4.10 | ejemplos listos en Swagger |
| E4.11 | números completos para dibujar, con la curva de error |
