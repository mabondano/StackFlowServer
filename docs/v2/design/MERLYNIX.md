# Merlynix

El lenguaje de MerLab: dice **qué** hay que calcular y cuándo avisar. StackFlowServer lo ejecuta y MerLabCore calcula. El texto es sencillo a propósito: se lee como matemáticas.

| Parte | Estado |
|---|---|
| §1 a §3, requisitos (N1.1) | decidido por el usuario, 17.12.2026 |
| §4 a §7, gramática y significado (N1.2) | aprobado por el usuario, 17.12.2026; programado en N2 |

## 1. De dónde viene

- **El proyecto de 2025:** `merlynx-core` (ANTLR 4) y la gramática `Merlynx.g4`, con `pipeline … end`, funciones, reglas y expresiones. También un plan de módulos: core, rules, datalog, logic, ml, signals y llm.
- **Los cálculos reales del REST:** dos medias, RSI, Bollinger, ARIMA (`guides/TRADING.md`) y limpiar audio (`guides/AUDIO.md`).

Lo que cuesta hoy, escrito solo con el stack:

| Problema | Ejemplo |
|---|---|
| no hay nombres: cada precio se copia y se mueve a mano | `dup 20 movavg dup rot dup * 20 movavg swap dup * - sqrt 2 * +` |
| un indicador no se puede guardar y usar en otro | el RSI se copia entero cada vez |
| no hay condiciones | `1e-12 +` para no dividir por cero |
| el aviso está en otro sitio que el cálculo | `/alert-rules` aparte |

## 2. Decisiones (DA-029)

1. **Nombre:** Merlynix. Archivos `.mlnx`.
2. **Estilo:** el de la gramática de 2025, `pipeline … end`, con nombres para los resultados.
3. **Primera versión:** cálculos con nombres, funciones propias, condiciones, `for`, `while` y `break`, avisos, y modelos y algoritmos.
4. **Merlynix no calcula señales:** cada operación la hace MerLabCore, o el REST si MerLabCore no la tiene (DA-027). Solo los números sueltos de una condición los compara Merlynix.
5. **Un aviso nunca es una orden** (DA-020).

## 3. Para más adelante

Reglas con `:-`, hechos y consultas (Datalog, Prolog, Drools), entrenar modelos (H4), llamar a un LLM o a Pegasus, e importar otros programas. De la gramática de 2025 se conservan las ideas; sus palabras reservadas no estorban, porque ahora solo lo son las que se usan.

## 4. Ejemplos

Dos medias, con el aviso dentro:

```text
// The mean of 5 minutes against the mean of 20
pipeline two_means
    input: price
    param fast = 5
    param slow = 20

    diff = movavg(price, fast) - movavg(price, slow)

    output: last(diff)
    alert REVIEW "The fast mean goes above" when crosses_up(diff, 0)
    alert REVIEW "The fast mean goes below" when crosses_down(diff, 0)
end
```

Una función propia y condiciones:

```text
function rsi(x, n)
    change = deriv(x)
    up = movavg(change, n)
    moved = movavg(abs(change), n) + 1e-12   // never divide by 0
    return 50 + 50 * up / moved
end

pipeline rsi_alert
    input: price
    value = last(rsi(price, 14))

    if value > 70
        state = 1
    else
        state = if value < 30 then -1 else 0
    end

    output: value, state
    alert SELL when value > 70
    alert BUY when value < 30
end
```

Un algoritmo de MerLabCore:

```text
pipeline forecast
    input: price
    param horizon = 5
    model arima = "com.merlab.signals.ml.Arima110Processor"

    next = arima.fit(series: movavg(price, 5)).forecast(horizon: horizon)
    rise = last(next) - last(price)

    output: next
    alert REVIEW when rise > 0.0005 and
                      last(price) > mean(price)
end
```

Un modelo guardado en `/models`:

```text
pipeline flowers
    input: sizes
    model saved = "model:4"
    output: saved.predict(inputs: sizes)
end
```

Repetir, para buscar el valor que más sirve:

```text
// Which mean is farthest below the last price?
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

## 5. Qué significa

| Se escribe | Significa |
|---|---|
| `input: price` | lo que entra. Con varios (`input: high, low`), el último es el de arriba en la pila |
| `param fast = 5` | un valor que se puede cambiar al ejecutar, con `config`. Sin `= 5`, es obligatorio |
| `diff = …` | da nombre a un resultado. El mismo nombre se puede volver a usar |
| `movavg(price, 5)` | la operación del stack `price 5 movavg`: los argumentos van en el mismo orden. Sirven las operaciones de `GET /operations` cuyo nombre es una palabra |
| `+ - * /` | los de MerLabCore, también entre una señal y un número |
| `> < >= <= == !=`, `and`, `or`, `not` | solo con números. Con una señal, error: se usa `last(…)` o `mean(…)` |
| `if … else … end`, `if a then b else c` | solo se calcula la parte que toca |
| `for n = 5 to 50 step 5 … end` | repite con `n` = 5, 10, … 50. Sin `step`, de 1 en 1; con un `step` negativo, hacia atrás |
| `while … end` | repite mientras se cumpla |
| `break` | sale del bucle |
| `function … return … end` | una operación propia. No ve los nombres de fuera ni se llama a sí misma |
| `model m = "…"` | un algoritmo de `GET /ml/algorithms` o un modelo guardado, `"model:4"` |
| `m.fit(series: x).forecast(horizon: 5)` | sus acciones, en orden; vale el resultado de la última |
| `m.fit(inputs: x).read(output: "state.labels")` | lo que el algoritmo ha aprendido, con los nombres de `state` de `POST /ml/algorithms/{id}/runs` |
| `m.new(lags: 2).fit(…)` | con valores para crear el algoritmo |
| `saved.predict(inputs: x)` | lo único que hace un modelo guardado (`"model:4"`). Tiene que ser de quien ejecuta |
| `output: a, b` | lo que queda en la pila. El último es `output` para las reglas de alerta |
| `alert REVIEW "texto" when …` | un aviso `BUY`, `SELL` o `REVIEW` si la condición se cumple |
| `crosses_up(x, 0)`, `crosses_down(x, 0)` | si la señal `x` cruza el límite entre sus dos últimos valores |
| `// …` y `/* … */` | comentarios |

Cada línea es una instrucción. Puede seguir en la línea siguiente dentro de un paréntesis o detrás de `+`, `and` y los demás signos.

**Avisos.** En un stream, el aviso llega a `GET /alerts` como los demás. No tiene regla ni descanso: si la condición se cumple en cada ventana, avisa en cada ventana; con un cruce, una sola vez. Fuera de un stream sale en el resultado de la ejecución y en los eventos del job. Para ver un cruce de una media de 20, la ventana necesita **21** precios: 20 para hoy y uno más para el valor anterior.

**Errores.** Dicen la línea y la columna, y se ven al guardar, no al ejecutar: un nombre que no existe, una operación con argumentos de más o un `end` que falta.

**Tope.** Entre todos los bucles, un programa da como mucho **10 000 vueltas**. Después se para y dice en qué línea.

## 6. Gramática

Comprobada con ANTLR 4.13 y los ejemplos de §4. Ninguna operación de `GET /operations` tiene el nombre de una palabra reservada.

```antlr
grammar Merlynix;

program     : NL* ((functionDecl | pipelineDecl) (NL+ | EOF))* EOF ;

pipelineDecl: PIPELINE ID NL+ (line NL+)* END ;
line        : INPUT COLON ID (COMMA ID)*                    # input
            | PARAM ID (ASSIGN expression)?                 # param
            | MODEL ID ASSIGN STRING                        # model
            | OUTPUT COLON expression (COMMA expression)*   # output
            | ALERT ID STRING? WHEN expression              # alert
            | statement                                     # step
            ;

functionDecl: FUNCTION ID LPAREN (ID (COMMA ID)*)? RPAREN NL+ (statement NL+)* RETURN expression NL+ END ;

statement   : ID ASSIGN expression                          # assign
            | IF expression NL+ (statement NL+)+ (ELSE NL+ (statement NL+)+)? END   # condition
            | FOR ID ASSIGN expression TO expression (STEP expression)? NL+ (statement NL+)+ END   # count
            | WHILE expression NL+ (statement NL+)+ END         # repeat
            | BREAK                                             # leave
            ;

expression  : expression DOT word arguments                  # action
            | ID arguments                                  # call
            | LPAREN NL* expression NL* RPAREN              # group
            | MINUS expression                              # negative
            | expression (MULT | DIV) NL* expression        # product
            | expression (PLUS | MINUS) NL* expression      # sum
            | expression (GT | LT | GE | LE | EQ | NEQ) NL* expression   # compare
            | NOT expression                                # not
            | expression AND NL* expression                 # and
            | expression OR NL* expression                  # or
            | IF expression THEN expression ELSE expression # choice
            | (NUMBER | STRING | TRUE | FALSE | ID)         # atom
            ;
arguments   : LPAREN NL* (argument (NL* COMMA NL* argument)*)? NL* RPAREN ;
argument    : (word COLON)? expression ;
word        : ID | PIPELINE | FUNCTION | RETURN | END | INPUT | OUTPUT | PARAM | MODEL | ALERT | WHEN | IF | THEN | ELSE
            | AND | OR | NOT | FOR | TO | STEP | WHILE | BREAK | TRUE | FALSE ;   // MerLabCore has such names too

PIPELINE:'pipeline'; FUNCTION:'function'; RETURN:'return'; END:'end'; INPUT:'input'; OUTPUT:'output'; PARAM:'param';
MODEL:'model'; ALERT:'alert'; WHEN:'when'; IF:'if'; THEN:'then'; ELSE:'else'; AND:'and'; OR:'or'; NOT:'not';
FOR:'for'; TO:'to'; STEP:'step'; WHILE:'while'; BREAK:'break';
TRUE:'true'; FALSE:'false';
ID          : [a-zA-Z_] [a-zA-Z_0-9]* ;
NUMBER      : [0-9]+ ('.' [0-9]+)? ([eE] [+-]? [0-9]+)? ;
STRING      : '"' ~["\r\n]* '"' ;
ASSIGN:'='; COLON:':'; COMMA:','; DOT:'.'; LPAREN:'('; RPAREN:')';
PLUS:'+'; MINUS:'-'; MULT:'*'; DIV:'/'; GE:'>='; LE:'<='; EQ:'=='; NEQ:'!='; GT:'>'; LT:'<';
COMMENT     : '//' ~[\r\n]* -> skip ;
BLOCK       : '/*' .*? '*/' -> skip ;
SPACE       : [ \t]+ -> skip ;
NL          : '\r'? '\n' ;
```

Cambios frente a la de 2025:

- `=` da nombre a un resultado; antes no se podía. Por eso ya no hace falta `process:`.
- `*` va antes que `+`, y las comparaciones después.
- Los saltos de línea cuentan; antes se perdían antes de llegar a la gramática.
- `fft`, `filter` o `normalize` ya no son palabras reservadas: son operaciones normales.

## 7. Cómo entra en el servidor (N2)

```mermaid
flowchart LR
    P[program .mlnx] --> G[parser<br/>stackflow-adapter-merlynix]
    G --> C[check: names,<br/>arity, operations]
    C --> I[interpreter]
    I -->|RPN words| M[MerLabCore]
    I -->|actions| A[algorithms and models]
    I --> O[output on the stack]
    I --> L[alerts]
```

1. `MerlynixPort` y el módulo `stackflow-adapter-merlynix`, en Java puro, con ANTLR. El proyecto de 2025 no se toca.
2. Un paso nuevo de pipeline, `MERLYNIX`. Así un programa funciona en proyectos, jobs, streams, escenarios y casos de uso sin nada más.
3. `/merlynix/programs` para guardar programas y `/merlynix/run` para probarlos, como mucho 60 segundos. Un paso con `"operation":"program:3"` y sin `code` copia el texto al guardarse, para que una versión calcule siempre igual.
4. Las funciones de un programa guardado salen en `GET /operations` con `source=MERLYNIX`. `function smooth` del programa `averages` es `averages.smooth`, en el stack y en otros programas. Aquí no se copia nada: cuenta la función que hay al ejecutar. No pueden usar `save`, y como mucho 16 se llaman una dentro de otra.

Cómo se usa, paso a paso: [guía de Merlynix](../guides/MERLYNIX.md).
