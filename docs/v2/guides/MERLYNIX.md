# Merlynix: escribir tus propios cálculos

Merlynix es el lenguaje de la pila, pero con nombres. Tú escribes qué quieres calcular; MerLabCore calcula. La lista completa de palabras está en el [diseño](../design/MERLYNIX.md#5-qué-significa).

```mermaid
flowchart LR
    T[program text] -->|POST /merlynix/run| R[result at once]
    T -->|POST /merlynix/programs| S[saved program]
    S -->|program:3| P[pipeline step MERLYNIX]
    S -->|averages.smooth| O[operation of the stack]
    P --> J[job, scenario, use case]
    P --> W[stream: alerts in GET /alerts]
```

## 1. Probar un programa

En Swagger, grupo **Merlynix** → `POST /merlynix/run` → **Try it out**. Elige un ejemplo de la lista y pulsa **Execute**. No hace falta guardar nada.

```text
pipeline two_means
  input: price
  param fast = 5
  param slow = 20
  diff = movavg(price, fast) - movavg(price, slow)
  output: last(diff)
  alert REVIEW "The fast mean goes above" when crosses_up(diff, 0)
end
```

| Línea | Qué dice |
|---|---|
| `input: price` | lo que entra, aquí una señal de precios |
| `param fast = 5` | un valor que se cambia con `config`, sin tocar el texto |
| `diff = …` | un resultado con nombre |
| `output: …` | lo que sale |
| `alert … when …` | un aviso; nunca una orden |

En el JSON, el texto va en `code`: cada salto de línea se escribe `\n` y cada `"` se escribe `\"`.

## 2. Guardarlo

`POST /merlynix/programs` con `name`, `description` y `code`. Al guardar se revisa sin calcular. Si algo está mal, el error dice la línea y la columna, por ejemplo `line 3, column 20: unexpected 5`.

- El nombre es único. Todos los analistas ven todos los programas; solo quien lo creó o un `ADMIN` lo cambia o lo borra.
- Después se puede ejecutar con `{"programId":3, …}`.

## 3. Usarlo en un proyecto

Un paso de `PUT /projects/{id}/pipeline`:

```json
{"steps":[{"kind":"MERLYNIX","operation":"program:3"}]}
```

Al guardar, el proyecto **copia** el texto. Si cambias el programa, el proyecto sigue igual hasta que lo guardas otra vez. Los `param` se dan en `config` al ejecutar.

El mismo paso sirve en escenarios, casos de uso, jobs y streams. En un stream, cada aviso sale en `GET /alerts`.

## 4. Tus propias operaciones

Un programa puede tener solo funciones:

```text
function smooth(x, n)
  return movavg(movavg(x, n), n)
end
```

Guardado con el nombre `averages`, la función es la operación **`averages.smooth`**:

| Dónde | Cómo |
|---|---|
| en la pila, `POST /stack/evaluate` | `price 20 averages.smooth` |
| en otro programa | `averages.smooth(price, 20)` |
| en la lista | `GET /operations?source=MERLYNIX` |

Si cambias la función, quien la usa recibe la nueva al momento. Si borras el programa, la operación desaparece.

## 5. Condiciones y repeticiones

```text
pipeline best_mean
  input: price
  best = 0
  length = 0
  for n = 5 to 50 step 5
    distance = last(price) - last(movavg(price, n))
    if distance > best
      best = distance
      length = n
    end
  end
  output: length, best
end
```

También hay `while … end` y `break`. `if`, `while` y las comparaciones trabajan con **números**, no con señales: usa `last(x)`, `mean(x)` o `max(x)`.

## 6. Algoritmos y modelos

```text
pipeline forecast
  input: price
  param horizon = 5
  model arima = "com.merlab.signals.ml.Arima110Processor"
  output: arima.fit(series: price).forecast(horizon: horizon)
end
```

Sirve cualquier algoritmo de `GET /ml/algorithms`. Los nombres de sus acciones y valores están en `GET /ml/algorithms/{id}`. Con `model m = "model:4"` se usa un modelo guardado: `m.predict(inputs: x)`.

## 7. Límites

| Qué | Cuánto |
|---|---|
| texto | 50 000 caracteres |
| vueltas de todos los bucles | 10 000 |
| `POST /merlynix/run` | 60 segundos; para más tiempo, un proyecto |
| funciones de programas, una dentro de otra | 16 |
| `save` | en el programa, no en una función usada como operación |
