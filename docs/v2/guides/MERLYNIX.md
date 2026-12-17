# Merlynix: escribir tus propios cálculos

Merlynix es el lenguaje de MerLab. Dices **qué** quieres calcular y cuándo avisar, y MerLabCore hace la cuenta. Se lee como matemáticas: `diff = movavg(price, 5) - movavg(price, 20)`.

| Parte | Para quién |
|---|---|
| §1 a §4: dónde está, cómo se compila y cómo se ejecuta | quien cambia el lenguaje |
| §5 y §6: cómo programar y ejemplos básicos | quien escribe programas |
| §7 a §13: guardar, usar y límites | quien escribe programas |
| §14: lo que vendrá | todos |

La lista completa de palabras está en el [diseño](../design/MERLYNIX.md#5-qué-significa).

## 1. Dónde está

Merlynix **no es un proyecto de Eclipse** ni un programa aparte. Es un módulo Maven del REST, en el mismo repositorio y la misma rama `v2`. Se abre en **NetBeans**, como los demás módulos.

| Qué | Dónde |
|---|---|
| El lenguaje (gramática, revisión y ejecución) | `stackflow\stackflow-adapter-merlynix` |
| Los programas de ejemplo y la herramienta para probarlos | `C:\merLab\projects\stackflow-lab` |
| Tu proyecto de 2025 | `C:\merLab\projects\merlynx`, sin cambios. Se tomaron sus ideas, no su código |
| MerLabCore (hace las cuentas) | Eclipse, `MerLabCore`. Merlynix no lo cambia |

Dentro del módulo:

```text
stackflow-adapter-merlynix
├── pom.xml                                   ANTLR 4.13.2: the plugin and the runtime
└── src
    ├── main
    │   ├── antlr4/com/merlab/stackflow/adapter/merlynix
    │   │   └── Merlynix.g4                   the grammar: which texts are a program
    │   └── java/com/merlab/stackflow/adapter/merlynix
    │       ├── MerlynixAdapter.java          entry: parse, run, call a function
    │       ├── ParsedProgram.java            the program read: inputs, params, functions, alerts
    │       ├── ProgramChecker.java           checks names, arguments and operations before running
    │       ├── Interpreter.java              runs it line by line (the "runner")
    │       ├── Builtin.java                  crosses_up and crosses_down
    │       ├── Problems.java                 errors with line and column
    │       └── MerlynixProducer.java         gives the adapter to Quarkus (CDI)
    └── test/java/…
        ├── MerlynixAdapterTest.java          the tests of the language
        └── FakeEngine.java                   a small stack for the tests, without MerLabCore
```

Las otras piezas, en otros módulos del REST:

| Módulo | Clase | Qué hace |
|---|---|---|
| `stackflow-ports` | `MerlynixPort`, `MerlynixEngine` | lo que el lenguaje ofrece y lo que necesita |
| `stackflow-pipeline` | `MerlynixSteps` | el `MerlynixEngine` de verdad: pasa cada cuenta a MerLabCore |
| `stackflow-pipeline` | `MerlynixFunctionsBean` | las funciones guardadas como operaciones (`averages.smooth`) |
| `stackflow-adapter-jakarta` | `MerlynixResource` | los endpoints `/merlynix/…` |
| `stackflow-api-contract` | `MerlynixRunDTO`, `MerlynixExamples` | lo que se envía y los ejemplos de Swagger |
| `stackflow-storage` | `V027__merlynix_programs.sql` | la tabla de los programas guardados |

## 2. Cómo se compila

**No hace falta instalar ANTLR.** Maven lo hace todo al compilar el REST:

```mermaid
flowchart LR
    G[Merlynix.g4] -->|antlr4-maven-plugin| P[MerlynixLexer.java<br/>MerlynixParser.java]
    P --> J[javac]
    C[our classes] --> J
    J --> JAR[stackflow-adapter-merlynix-2.1.0.jar]
    JAR --> S[StackFlowServer]
```

1. En la fase `generate-sources`, el plugin lee `Merlynix.g4` y escribe el lector (`MerlynixLexer`) y el analizador (`MerlynixParser`) en `target\generated-sources\antlr4`.
2. Maven compila esos archivos junto con las clases nuestras.
3. Al ejecutar, el jar `antlr4-runtime` (la misma versión, 4.13.2) usa ese analizador.

Los archivos generados **no van a git**: salen de nuevo en cada compilación.

**En NetBeans:** clic derecho en `stackflow-adapter-merlynix` → **Clean and Build**. Los archivos generados se ven en **Generated Sources (antlr4)**.

**En cmd**, desde la carpeta `stackflow`:

```cmd
mvn -q -pl stackflow-adapter-merlynix -am install
```

Para probar solo el lenguaje:

```cmd
mvn -q -pl stackflow-adapter-merlynix test
```

### Por qué antes costaba, y qué lo hace fácil ahora

Las trampas habituales con ANTLR, y cómo se evitan aquí:

| Trampa | Aquí |
|---|---|
| Generar el analizador a mano con el jar de ANTLR y copiarlo | lo hace el plugin de Maven en cada compilación |
| El plugin y el runtime en versiones distintas, con el error `Could not deserialize ATN` | los dos en 4.13.2, en el `pom.xml` |
| La carpeta de la gramática no coincide con el paquete Java | `src/main/antlr4/com/merlab/stackflow/adapter/merlynix`, igual que el paquete |
| El archivo no se llama como la gramática | `Merlynix.g4` empieza con `grammar Merlynix;` |
| Los saltos de línea se pierden y `end` no se encuentra | aquí `NL` es un símbolo de la gramática (la de 2025 los saltaba) |
| Todo el trabajo dentro de la gramática | la gramática solo dice la forma; revisar y ejecutar está en Java normal |

### Lo que hace falta para crear un lenguaje así

1. **JDK 21 y Maven.**
2. **Una gramática** (`.g4`): qué palabras hay y cómo se ordenan.
3. **El plugin y el runtime de ANTLR**, en la misma versión.
4. **Un lector del árbol** (`ParsedProgram`): convierte lo que entendió ANTLR en entradas, parámetros, funciones y avisos.
5. **Un revisor** (`ProgramChecker`): encuentra los errores antes de calcular nada. Un nombre que no existe, un número de argumentos que no cuadra.
6. **Un intérprete** (`Interpreter`): ejecuta línea a línea.
7. **Un motor que hace las cuentas** (`MerlynixEngine`): aquí, MerLabCore.
8. **Tests con un motor falso** (`FakeEngine`), para probar el lenguaje sin el servidor.

## 3. Cómo se ejecuta

```mermaid
flowchart LR
    T[program text] --> L[MerlynixLexer<br/>words]
    L --> P[MerlynixParser<br/>tree]
    P --> R[ParsedProgram]
    R --> C[ProgramChecker<br/>errors with line and column]
    C --> I[Interpreter]
    I -->|"price 5 movavg"| E[MerlynixSteps]
    E --> M[MerLabCore<br/>StackSession]
    M --> I
    I --> O[outputs and alerts]
```

1. **Leer** (`MerlynixAdapter.parse`): ANTLR convierte el texto en un árbol. Si algo no encaja, para y dice la línea y la columna.
2. **Revisar** (`ProgramChecker`): cada nombre existe y cada operación está en MerLabCore con ese número de argumentos. Esto pasa también **al guardar**, sin calcular.
3. **Ejecutar** (`Interpreter`): recorre las líneas. Con `movavg(price, 5)` escribe las palabras del stack `price 5 movavg` y se las pasa a `MerlynixSteps`, que llama a MerLabCore. Merlynix solo hace dos cosas él mismo: comparar números sueltos (`if`, `while`) y ver cruces (`crosses_up`).
4. **Devolver** las salidas (`output`) y los avisos (`alert`).

### Dónde está «el runner»

El que ejecuta es **`Interpreter.java`**. No tiene un `main()` propio, porque sin MerLabCore no sabría hacer ninguna cuenta. Se ejecuta de cuatro maneras:

| Cómo | Para qué |
|---|---|
| **Swagger**: grupo **Merlynix** → `POST /merlynix/run` | probar un programa a mano |
| **`stackflow-lab\tools\mlnx.py`** | escribir programas en archivos `.mlnx` y probarlos con datos (§5) |
| **un proyecto, escenario o stream** | usarlo de verdad (§9) |
| **`MerlynixAdapterTest`** en NetBeans: clic derecho → **Test File** | probar un cambio del lenguaje, con `FakeEngine` |

Para las tres primeras, el servidor tiene que estar en marcha: **Run** en NetBeans.

## 4. Cambiar el lenguaje

Por ejemplo, para añadir una palabra nueva:

1. Añadirla en `Merlynix.g4`.
2. **Clean and Build** del módulo: ANTLR genera las clases nuevas.
3. Leerla en `ParsedProgram`, revisarla en `ProgramChecker` y ejecutarla en `Interpreter`.
4. Un test en `MerlynixAdapterTest`.
5. Contarlo en el [diseño](../design/MERLYNIX.md) y en esta guía.

Una palabra nueva es un cambio de diseño: se habla antes con quien decide. Una operación nueva de cálculo **no** necesita cambiar el lenguaje: se escribe como función (§10) o se añade a MerLabCore.

## 5. Cómo programar en Merlynix

El sitio para escribir programas es la carpeta **`C:\merLab\projects\stackflow-lab`**:

```text
stackflow-lab
├── programs\       your programs, one .mlnx file each
├── data\           prices to try them (eurusd-h1.csv)
├── tools\mlnx.py   runs, checks and saves them
└── IDEAS.md        what to try next
```

1. Arranca el servidor: **Run** en NetBeans.
2. Escribe un archivo `programs\mi_programa.mlnx` con cualquier editor. La primera línea `// …` es su descripción.
3. Pruébalo con los precios de ejemplo, en cmd, desde `stackflow-lab`:

```cmd
python tools\mlnx.py run programs\mi_programa.mlnx --csv data\eurusd-h1.csv --column close
```

4. Mira cuántos avisos habría dado, ventana a ventana, como en un stream:

```cmd
python tools\mlnx.py alerts programs\mi_programa.mlnx --csv data\eurusd-h1.csv --column close --window 60
```

5. Cuando funciona, guárdalo en el servidor:

```cmd
python tools\mlnx.py save programs\mi_programa.mlnx
```

Con `python tools\mlnx.py ops movavg` ves las operaciones que se pueden usar. La herramienta necesita una clave en `config\stackflow.local.properties`; el chat de esa carpeta te guía para crearla (`PROMPT.md`).

## 6. Ejemplos básicos

Probados el 18.12.2026 en `POST /merlynix/run`, con el resultado que dieron. `price` es esta señal de diez precios:

```text
1.0842 1.0851 1.0847 1.0863 1.0871 1.0866 1.0859 1.0868 1.0874 1.0881
```

### 6.1 Un número

```text
pipeline half
  input: x
  output: x / 2
end
```

Con `x = 5` → **2.5**. Todo programa tiene `pipeline nombre`, `input`, `output` y `end`.

### 6.2 Nombres

```text
pipeline names
  input: a
  double = a * 2
  plus_one = double + 1
  output: double, plus_one
end
```

Con `a = 5` → **10** y **11**. Con `=` le pones nombre a un resultado y lo usas después. Puede haber varias salidas.

### 6.3 Una señal

```text
pipeline summary
  input: price
  output: last(price), mean(price), max(price), min(price)
end
```

→ **1.0881**, **1.08622**, **1.0881** y **1.0842**. `last`, `mean`, `max` y `min` convierten una señal en un número.

### 6.4 Dos entradas

```text
pipeline spread
  input: high, low
  output: last(high - low)
end
```

Con `high = 1.2 1.5 1.4` y `low = 1.0 1.1 1.3` → **0.1**. `high - low` resta punto a punto; da otra señal.

### 6.5 Un parámetro

```text
pipeline smooth
  input: price
  param n = 3
  output: last(movavg(price, n))
end
```

Con `"config": {"n": 5}` → **1.08696**, la media de los cinco últimos precios. Sin `config` vale 3. Cambias el valor sin tocar el texto.

### 6.6 Si… si no

```text
pipeline trend
  input: price
  if last(price) > mean(price)
    trend = 1
  else
    trend = -1
  end
  output: trend
end
```

→ **1**: el último precio está por encima de la media. En una sola línea: `output: if last(price) > mean(price) then 1 else -1`.

### 6.7 Repetir un número de veces

```text
pipeline squares
  input: limit
  total = 0
  for n = 1 to limit
    total = total + n * n
  end
  output: total
end
```

Con `limit = 10` → **385** (1 + 4 + 9 + … + 100).

### 6.8 Repetir mientras se cumpla

```text
pipeline doubling
  input: start
  value = start
  steps = 0
  while value < 1000
    value = value * 2
    steps = steps + 1
  end
  output: value, steps
end
```

Con `start = 3` → **1536** después de **9** vueltas.

### 6.9 Salir antes

```text
pipeline first_jump
  input: price
  found = 0
  for i = 2 to 10
    distance = last(price) - last(movavg(price, i))
    if distance > 0.001
      found = i
      break
    end
  end
  output: found
end
```

→ **4**: la media más corta con el precio más de 0.001 por encima.

### 6.10 Una función

```text
function spread_of(x)
  return max(x) - min(x)
end

pipeline width
  input: price
  output: spread_of(price)
end
```

→ **0.0039**. Una función no puede llamarse como una operación que ya existe: con `range` el error es `range is an operation already; choose another name`.

### 6.11 Un aviso

```text
pipeline up
  input: price
  diff = price - movavg(price, 3)
  output: last(diff)
  alert REVIEW "Above its mean of 3" when crosses_up(diff, 0)
end
```

Con `1.0 1.0 1.0 0.9 0.9 1.2` → **0.2** y el aviso `REVIEW "Above its mean of 3"`: el precio cruza su media hacia arriba en el último valor.

### 6.12 Errores

| Programa | Error |
|---|---|
| `output: last(pricee)` | `line 3, column 16: there is no pricee here`, al guardar |
| `if price > 1` | `line 3: price must be a number, not a SIGNAL of 10 values; use last(...) or mean(...)`, al ejecutar |

Lo que se puede hacer con un programa:

```mermaid
flowchart LR
    T[program text] -->|POST /merlynix/run| R[result at once]
    T -->|POST /merlynix/programs| S[saved program]
    S -->|program:3| P[pipeline step MERLYNIX]
    S -->|averages.smooth| O[operation of the stack]
    P --> J[job, scenario, use case]
    P --> W[stream: alerts in GET /alerts]
```

## 7. Probar un programa en Swagger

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

## 8. Guardarlo

`POST /merlynix/programs` con `name`, `description` y `code`. Al guardar se revisa sin calcular. Si algo está mal, el error dice la línea y la columna, por ejemplo `line 3, column 20: unexpected 5`.

- El nombre es único. Todos los analistas ven todos los programas; solo quien lo creó o un `ADMIN` lo cambia o lo borra.
- Después se puede ejecutar con `{"programId":3, …}`.

## 9. Usarlo en un proyecto

Un paso de `PUT /projects/{id}/pipeline`:

```json
{"steps":[{"kind":"MERLYNIX","operation":"program:3"}]}
```

Al guardar, el proyecto **copia** el texto. Si cambias el programa, el proyecto sigue igual hasta que lo guardas otra vez. Los `param` se dan en `config` al ejecutar.

El mismo paso sirve en escenarios, casos de uso, jobs y streams. En un stream, cada aviso sale en `GET /alerts`.

## 10. Tus propias operaciones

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

## 11. Condiciones y repeticiones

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

## 12. Algoritmos y modelos

```text
pipeline forecast
  input: price
  param horizon = 5
  model arima = "com.merlab.signals.ml.Arima110Processor"
  output: arima.fit(series: price).forecast(horizon: horizon)
end
```

Sirve cualquier algoritmo de `GET /ml/algorithms`. Los nombres de sus acciones y valores están en `GET /ml/algorithms/{id}`. Con `model m = "model:4"` se usa un modelo guardado: `m.predict(inputs: x)`.

## 13. Límites

| Qué | Cuánto |
|---|---|
| texto | 50 000 caracteres |
| vueltas de todos los bucles | 10 000 |
| `POST /merlynix/run` | 60 segundos; para más tiempo, un proyecto |
| funciones de programas, una dentro de otra | 16 |
| `save` | en el programa, no en una función usada como operación |

## 14. Lo que vendrá

Lo que ya está planeado, sin fecha. Cada punto se decide antes contigo.

**En el lenguaje** (diseño, §3):

| Qué | Para qué |
|---|---|
| Reglas con `:-`, hechos y consultas (estilo Datalog, Prolog, Drools) | decidir con reglas, no solo con cuentas |
| Entrenar modelos (H4) | `m.train(…)` en ModelForge, cuando entrene solo (DA-023) |
| Llamar a un LLM o a Pegasus | preguntar a documentos desde un programa |
| Importar otros programas | usar sus nombres sin copiarlos |

**Programas para escribir en Merlynix** (`stackflow-lab\IDEAS.md`). No cambian el lenguaje:

| Qué | Para qué |
|---|---|
| Distancia mínima en los cruces | menos avisos cuando el precio casi no se mueve |
| Media exponencial y MACD | como las dos medias, pero reaccionan antes |
| ATR | cuánto se mueve el precio en cada vela, con `high`, `low` y `close` |
| Puntuación de una estrategia | cuánto habría ganado o perdido un aviso con datos pasados |
