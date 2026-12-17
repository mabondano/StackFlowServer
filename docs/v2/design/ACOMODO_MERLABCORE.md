# Acomodar MerLabCore para el servidor

**Fecha:** 11.12.2026 · **Estado:** fases 1 y 2 hechas en parte por Codex (MerLabCore `0.5.0-SNAPSHOT`, commit `d279cda`); el estado está en la [lista de control](#10-lista-de-control).
**Versión revisada:** `com.merlab:merlab-core:0.1.0-SNAPSHOT`, commit `01bc0fa`.
**Decisión relacionada:** [DA-010](DECISIONES.md) (el REST da números; el frontend dibuja) y [DA-011](DECISIONES.md) (cómo se acomoda). **Donde este documento diga otra cosa, vale DA-011.**

> **En una frase:** MerLabCore calcula bien, pero en algunos sitios calcular, dibujar, guardar y escribir en la consola están mezclados. En un programa de escritorio no se nota; en un servidor sí. Este documento dice dónde pasa, por qué molesta y cómo separarlo, paso a paso y sin perder nada.

## Contenido

1. [La idea](#1-la-idea)
2. [Cómo está MerLabCore hoy](#2-cómo-está-merlabcore-hoy)
3. [Lo que hay que acomodar, punto por punto](#3-lo-que-hay-que-acomodar-punto-por-punto)
4. [Cómo quedaría](#4-cómo-quedaría)
5. [En qué orden hacerlo](#5-en-qué-orden-hacerlo)
6. [Qué hace StackFlow mientras tanto](#6-qué-hace-stackflow-mientras-tanto)
7. [Qué números necesita el frontend para dibujar](#7-qué-números-necesita-el-frontend-para-dibujar)
8. [Demos que quedan fuera de la lista del REST](#8-demos-que-quedan-fuera-de-la-lista-del-rest)
9. [Reglas para este trabajo](#9-reglas-para-este-trabajo)
10. [Lista de control](#10-lista-de-control)
11. [Audio: qué hay y qué falta](#11-audio-qué-hay-y-qué-falta-u11-15122026)
12. [Trading: qué hay y qué falta](#12-trading-qué-hay-y-qué-falta-u21-15122026)
13. [Guardar y leer modelos entrenados: ONNX](#13-guardar-y-leer-modelos-entrenados-onnx-h21-16122026)

---

## 1. La idea

Cada parte hace **un solo trabajo**:

| Parte | Su trabajo | Lo que no hace |
|---|---|---|
| **MerLabCore** | calcular: señales, RPN, algoritmos, redes | no abre ventanas, no escribe en la consola y no abre bases de datos *mientras calcula* |
| **StackFlowServer (REST)** | recibir datos, llamar a MerLabCore, devolver **números** en JSON | no dibuja |
| **Frontend** (FlowScope) | pedir los números y **dibujarlos** con Plotly.js | no calcula |

```mermaid
flowchart LR
    F["Frontend<br/>dibuja con Plotly.js"] -- "datos (JSON)" --> R["StackFlowServer<br/>REST"]
    R --> A["Adaptador"]
    A --> M["MerLabCore<br/>calcula"]
    M --> A
    A --> R
    R -- "números (JSON)" --> F
```

Los programas de escritorio no pierden nada: siguen pudiendo dibujar con XChart o con Plotly. Solo cambia que **dibujar se pide**, en vez de ocurrir sin querer al calcular.

---

## 2. Cómo está MerLabCore hoy

Contado sobre el código del commit `01bc0fa`:

| Qué | Cuánto |
|---|---|
| Archivos Java | 747: 435 de la librería y 312 de ejemplos y pruebas manuales |
| Clases públicas (sin ejemplos ni internas) | 436 |
| Clases en el jar | 955; todas cargan dentro del servidor (E1.6) |
| Operaciones RPN | 41: 35 funcionan tal cual desde un texto y 6 necesitan ayuda (E1.3) |
| Demos del catálogo | 297 |
| Archivos de prueba JUnit | 419 |

**Lo que ya está bien y no hay que tocar:**
- Ninguna clase de la librería termina el programa con `System.exit`.
- No hay errores tragados en un `catch` vacío.
- Ninguna clase de la librería depende de un ejemplo.
- XChart se usa en **solo 2 clases** de la librería (las dos `SignalPlotter`). El resto son ejemplos.
- El motor RPN deja la pila como estaba si una operación falla.
- `RPNParser` ya tiene un constructor que acepta un motor preparado por fuera.

Es decir: **el problema es pequeño y está muy localizado.** No hace falta reescribir la librería.

---

## 3. Lo que hay que acomodar, punto por punto

Resumen, de más a menos importante:

| N.º | Qué pasa | Importancia para el servidor |
|---|---|---|
| [P1](#p1--rpnparser-depende-de-xchart) | `RPNParser` depende de XChart | alta |
| [P2](#p2--el-pipeline-dibuja-mientras-calcula) | El pipeline de señales abre ventanas mientras calcula | alta |
| [P3](#p3--cerrar-un-gráfico-apaga-el-programa) | Cerrar un gráfico apaga el programa entero | alta |
| [P4](#p4--seis-operaciones-rpn-que-el-texto-no-puede-usar) | 6 operaciones RPN no se pueden usar desde un texto | alta |
| [P5](#p5--save-y-databasemanager-esconden-los-errores) | `save` esconde los errores de la base de datos | alta |
| [P6](#p6--cuatro-demos-de-plotly-se-saltan-la-captura) | 4 demos de Plotly abren el navegador aunque se capture | media |
| [P7](#p7--la-librería-escribe-en-la-consola) | Operaciones que escriben en la consola al calcular | media |
| [P8](#p8--examplerunner-cambia-la-consola-de-todo-el-programa) | `ExampleRunner` cambia la consola de todo el programa | media |
| [P9](#p9--clases-y-nombres-repetidos) | Clases y nombres repetidos | media |
| [P10](#p10--paquetes-que-dependen-unos-de-otros-en-círculo) | Paquetes que dependen unos de otros en círculo | media |
| [P11](#p11--los-ejemplos-viajan-dentro-de-la-librería) | Los ejemplos viajan dentro de la librería | baja |
| [P12](#p12--detalles-pequeños) | Detalles pequeños | baja |

### P1 · `RPNParser` depende de XChart

**Qué pasa.** Un lector de expresiones no debería saber nada de gráficos. Pero le llega por una cadena:

```mermaid
flowchart LR
    A["RPNParser"] --> B["RPNOperationProfiles<br/>registerGeneral"]
    B --> C["PlotOp"] --> D["SignalPlotter"] --> E["XChart"]
    B --> G["SaveOp"] --> H["DatabaseManager"] --> I["JDBC"]
```

La causa es una línea de `RPNOperationProfiles.registerGeneral`:

```java
engine.register("plot", new PlotOp());
engine.register("save", new SaveOp());
```

**Por qué molesta.** Para calcular una media hay que tener en el programa una librería de ventanas y otra de base de datos. Sin XChart dejarían de cargar 36 clases, entre ellas `RPNParser`.

**Cómo se arregla.**
> **Cambiado por DA-011:** `registerGeneral` se queda con sus 41 operaciones. Se **añade** un perfil solo de cálculo (39), por ejemplo `registerCalculation`, y no se mueve ningún paquete todavía. Así no se rompe ningún programa. Lo que sigue es la primera propuesta.

1. `registerGeneral` registra solo operaciones de **cálculo** (39).
2. `plot` y `save` se registran aparte, por quien las quiera:

```java
// Servidor, o cualquier cálculo: sin ventanas
RPNEngine engine = new RPNEngine();
RPNOperationProfiles.registerGeneral(engine);

// Programa de escritorio que quiere dibujar: una línea más
PlotOperations.register(engine);      // nuevo, en com.merlab.signals.plot
RPNParser parser = new RPNParser(engine);   // este constructor ya existe
```

3. `PlotOp` pasa del paquete `rpn` al paquete `plot`, y `SaveOp` al paquete `persistence`. Así `rpn` ya no depende de ninguno de los dos.

**Qué puede romperse.** Un programa que escriba `plot` o `save` en una expresión con `new RPNParser()` tendrá que añadir la línea. Dentro de MerLabCore, `RPNSignalPlotSaveExample` ya registra las dos a mano, así que solo cambian sus `import`. `RPNOperationProfilesTest` comprueba hoy que el perfil general **tiene** `plot` y `save`: esa prueba cambia.

**Cómo se comprueba.** Una prueba que cargue `RPNParser` sin XChart en el classpath y calcule `a mean`.

### P2 · El pipeline dibuja mientras calcula

**Qué pasa.** `SignalPipelineFacade.runPipeline()` abre de 2 a 4 ventanas («Señal Original», «Señal Procesada», «Media & Varianza», «Características»), siempre, sin poder evitarlo. `SignalManager.runPipeline()` abre una más si usa la red neuronal.

**Por qué molesta.** El pipeline no se puede usar en un servidor, ni en una prueba automática sin pantalla. Además, el paquete `core`, el más básico, depende de los gráficos.

**Cómo se arregla.** `core` define **una interfaz pequeña** y no sabe quién la cumple:

```java
package com.merlab.signals.core;

/** Recibe las señales que un pipeline quiere enseñar. */
@FunctionalInterface
public interface SignalView {
    void show(String title, Signal signal);

    /** No enseña nada: para servidores y pruebas. */
    SignalView NONE = (title, signal) -> { };
}
```

`SignalPipelineFacade` recibe un `SignalView` y llama a `view.show("Señal Original", raw)`. Un programa de escritorio le pasa `SignalPlotter::plotSignal`; el servidor le pasa uno que **guarda las señales** para devolverlas como números.

**Decisión que hará falta:** qué hace el constructor antiguo, el que no recibe `SignalView`.
- **Recomendado:** no dibujar. Es lo que permite quitar la dependencia de XChart. Los ejemplos que quieran ventanas pasan `SignalPlotter::plotSignal`.
- Seguir dibujando mantiene el comportamiento de hoy, pero `core` seguiría atado a XChart.

### P3 · Cerrar un gráfico apaga el programa

**Qué pasa.** `SignalPlotter` usa `new SwingWrapper<>(chart).displayChart()`. Esa ventana lleva de fábrica la opción `EXIT_ON_CLOSE`: al cerrarla, termina **todo el proceso Java**.

**Por qué molesta.** En un servidor, cerrar un gráfico apagaría el servidor entero. En el escritorio también sorprende: cierras un gráfico y se cierran todos, y el cálculo que estuviera en marcha.

**Cómo se arregla.** `displayChart()` devuelve la ventana; basta con cambiarle la opción. Son 3 sitios en `SignalPlotter`:

```java
JFrame window = new SwingWrapper<>(chart).displayChart();
window.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
```

Hay que hacer lo mismo en los 9 archivos de ejemplo que usan `SwingWrapper` directamente. Hay que probarlo con una ventana real, porque la ventana se crea en otro hilo.

### P4 · Seis operaciones RPN que el texto no puede usar

Probado de verdad en E1.3. `RPNParser` solo entiende números (`Double`), variables (`Signal`) y operaciones; estas seis piden otra cosa:

| Operación | Qué falla | Arreglo en MerLabCore |
|---|---|---|
| `scale` | pide `true` o `false`, y el lector no los entiende. Su propio ejemplo, `sig1 2.0 scale`, falla: faltan argumentos | que el lector entienda `true` y `false`; corregir el ejemplo: `sig1 2.0 false scale` |
| `acor` | pide un `Integer` y recibe un `Double`; a su ejemplo le falta el desfase | aceptar cualquier `Number` sin decimales: `sig1 1 acor` |
| `wma` | pide `double[]` para los pesos | aceptar también una `Signal` como pesos |
| `lqr` | dice que toma **1** argumento, pero lee **2**: el motor nunca puede ejecutarla | `arity()` devuelve 2; aceptar `Signal`; ejemplo: `sig1 0.5 lqr` |
| `plot` | pide un título de texto, y el lector no entiende textos | que el lector entienda textos entre comillas, también con espacios |
| `save` | pide un `DatabaseManager` en la pila | ver P5 |

**Ojo con los textos:** hoy el lector separa por espacios (`split("\\s+")`). Para admitir `"Mi título" sig1 plot` hace falta separar respetando las comillas.

**Cómo se comprueba.** Que el ejemplo (`getExample()`) de cada operación **se ejecute de verdad** en una prueba. Así un ejemplo equivocado no vuelve a pasar sin que nadie lo vea.

### P5 · `save` y `DatabaseManager` esconden los errores

**Qué pasa.**
- `DatabaseManager.saveSignal` escribe «[Save] Signal with … points saved to DB» **antes** de guardar.
- Si la base de datos falla, escribe el error en la consola y sigue. Quien llamó cree que la señal está guardada, **y no lo está**.
- Cada guardado abre su propia conexión.
- `SaveOp` pide ese objeto concreto dentro de la pila, mezclado con los datos.

**Por qué molesta.** Se pierden datos sin aviso. Es el punto más delicado de la lista.

**Cómo se arregla.**
1. `saveSignal` lanza la excepción en vez de esconderla, y el mensaje sale **después** de guardar, o no sale.
2. Una interfaz pequeña, `SignalStore` (`void save(Signal signal)`), que `DatabaseManager` cumple. Cada programa decide dónde guarda: MerLabCore, en su base; StackFlow, en la suya.
3. `SaveOp` recibe el `SignalStore` **al crearse**, no por la pila. Entonces `sig1 save` ya se puede escribir como texto.
4. Revisar también la lectura: `SignalDatabaseLoader` y `SignalGenerator` escriben el error en la consola y devuelven la señal vacía o a medias, como si todo hubiera ido bien.

**Qué puede romperse.** Un programa que hoy sigue adelante sin base de datos recibirá un error. Es lo correcto, pero hay que saberlo. `PlotSaveOpTest` cambia.

### P6 · Cuatro demos de Plotly se saltan la captura

**Qué pasa.** Tu miniserver tiene una buena idea: con `PlotlyCapture` activo, `PlotlyBrowserViewer.showInBrowser` entrega la página en vez de abrir el navegador. Pero `showInBrowser2` **no mira si se está capturando** y abre siempre el navegador. La usan 4 demos del catálogo: `HousePriceReg`, `HousePriceReg12`, `HousePriceReg13` y `MLPClass11Log3`.

**Cómo se arregla.** Tres líneas al principio de `showInBrowser2`, iguales a las de `showInBrowser`:

```java
if (PlotlyCapture.isCapturing()) {
    PlotlyCapture.capture(htmlTemplate);   // aquí la página va sin la librería plotly.min.js
    return;
}
```

Como esa plantilla no carga Plotly, hay que capturarla ya completa, o añadirle la referencia que ya pone `ExampleRunner`.

**Es el arreglo con más beneficio por menos trabajo:** con él, esas 4 demos vuelven a la lista del REST.

### P7 · La librería escribe en la consola

**Qué pasa.** 12 clases de la librería escriben en la consola. Algunas lo hacen a propósito (`ModelReporter`, `printHelp`, `printOperations`) y están bien. Las que molestan escriben **al calcular**:

| Dónde | Qué escribe |
|---|---|
| `SignalProcessor` (suma de señales) | `ADD REQUIRE_EQUAL`, `ADD PAD_WITH_ZEROS`, y las señales enteras `x:` e `y:` en un caso |
| `SignalPlotter` (los dos) | `[Plot] …` |
| `DatabaseManager` | `[Save] …` |
| `SignalManager` | aviso de pila vacía |

**Por qué molesta.** Cada suma escribiría líneas en el log del servidor, que debe estar limpio. Con señales grandes, además, es lento.

**Cómo se arregla.** Borrar los mensajes que eran para depurar (los de la suma) y pasar los demás a `System.Logger`, que viene con Java y no añade ninguna dependencia.

### P8 · `ExampleRunner` cambia la consola de todo el programa

**Qué pasa.** Para recoger el texto de una demo, `ExampleRunner` usa `System.setOut`, que cambia la consola de **todo** el proceso, no solo la de esa demo.

**Por qué molesta.** Si dos demos corren a la vez, sus textos se mezclan, y lo que escriba el servidor en ese momento acaba dentro de la respuesta de una demo. Una demo que cree otros hilos tampoco entrega bien su gráfico, porque `PlotlyCapture` guarda por hilo.

**Cómo se arregla.** Dentro de MerLabCore no hace falta nada urgente: StackFlow ya prevé ejecutar las demos **de una en una** (`SerialExecutionBean`, E4.1). A largo plazo, un ejemplo podría recibir dónde escribir, en vez de usar `System.out`.

### P9 · Clases y nombres repetidos

| Repetido | Dónde | Qué hacer |
|---|---|---|
| `SignalPlotter` | `core` y `plot`, idénticas salvo el paquete | dejar la de `plot`; la de `core` se marca `@Deprecated` y se retira cuando nadie la use |
| `ChartType` | `core` y `plot` | igual |
| `SyntheticCirclesDataset` | `nn.examples` y `data.synthetic`; **no son iguales** | comparar; dejar la de `data.synthetic` con lo que falte de la otra |
| `KNearestTrainer` | `ml` y `experimental.nn.trainer` | **no son iguales**: comparar primero; si hacen cosas distintas, ponerles nombres distintos |
| `LogicGateScatterExample` | `nn.examples` y `signals.plot` | un ejemplo no debería estar en `plot` |
| Demo `MAMBA` | dos demos con la misma clave; `MambaSequenceExample` queda **escondida** | darle otra clave, por ejemplo `MAMBASEQ` |
| Demo `TSNE` | la misma clase, dos veces | dejar una |

La clave repetida `MAMBA` es un **fallo real**: hoy esa demo no se puede ejecutar desde el catálogo. Una prueba que compruebe que ninguna clave se repite evita que vuelva a pasar.

### P10 · Paquetes que dependen unos de otros en círculo

**Qué pasa.** `core` debería ser la base y no depender de nadie. Hoy depende de `rpn`, `nn.manager`, `nn.processor`, `persistence`, `features` y `plot`, y todos ellos dependen de `core`. También hay círculos entre `data` y `persistence`, `ml` y `nn.processor`, y `ml` y `nn.trainer`.

**Por qué molesta.** No se puede usar ni probar una parte sin arrastrar todas. Es la causa de fondo de P1 y P2.

**De dónde viene.** Casi todo lo de `core` sale de **dos clases**: `SignalManager` y `SignalPipelineFacade`. No son cálculo básico, sino coordinadores que unen varias partes.

**Cómo se arregla.** Mover esas dos clases a un paquete propio, por ejemplo `com.merlab.signals.pipeline`. Con eso y con P9, `core` queda solo con `math`, que es lo correcto. Los círculos de `ml` son más grandes y no molestan al servidor: se dejan para el final.

### P11 · Los ejemplos viajan dentro de la librería

**Qué pasa.** De los 747 archivos, 312 son ejemplos y pruebas manuales, y van dentro del mismo jar que usa el servidor.

**Cómo se arregla.** Se **mueven** a su propio módulo (`merlab-examples`), que depende de la librería. **No se borra ninguno.** Hay una condición: el catálogo (`ExampleRegistry`) y el miniserver los buscan por nombre, así que van al mismo módulo. StackFlow usaría los dos jars y la lista de demos seguiría igual.

Es ordenar, no arreglar: se puede hacer el último, o no hacerlo.

### P12 · Detalles pequeños

- **Leer una señal de un archivo falla siempre:** `SignalGenerator` con el tipo `FROM_FILE` convierte una lista en `Signal` y da `ClassCastException`. **Comprobado ejecutándolo.** Es un fallo real con arreglo de una línea: `return new Signal(loadSignalFromFile(filePath));`. Además, si el archivo no existe, el error dice «tipo de señal no soportado», que confunde.
- **`gsin`:** su ejemplo dice que toma 3 números, pero no toma ninguno. Corregir el texto.
- **Azar sin semilla:** un método de `SignalGenerator` usa `new Random()` sin semilla, así que no se puede repetir el mismo resultado. `AbstractSignalGenerator` ya permite darla: usar la misma idea.
- **`gsmooth`:** si la señal es más corta que la ventana, la devuelve sin suavizar y sin avisar. Documentarlo en su descripción.
- **Demos que leen sus datos del disco:** 6 demos abren `src/main/resources/data/...`, que solo existe en el proyecto. Deberían leerlos del classpath; los archivos ya viajan en el jar (visto en E4.5).
- **Dos demos con un error propio:** `RPNParser` y `HousePriceReg12b` (§8).
- **`ExampleRunner` no captura `Error`:** si falta una DLL (`TestDLL`), el error se escapa. El adaptador de StackFlow ya lo recoge.
- **`RPNSignalPlotSave`:** está en el catálogo, pero el `pom.xml` deja su clase fuera del jar.
- **JavaFX:** lo usa una sola clase, `PlotlyTestApp`, que es una prueba. Con los gráficos en su módulo, la librería de cálculo ya no lo necesitaría.
- **`module-info.java`:** exige XChart, JavaFX, el miniserver y JUnit para todo. Se simplifica solo al separar los módulos.
- **Cargadores de datos (vistos en E7):**
  - `HTTPCSVDataLoader` y `HTTPJSONDataLoader` no miran el código de la respuesta: un 404 acaba en un error de número mal escrito. Tampoco tienen límite de tiempo ni de tamaño.
  - `HTTPCSVDataLoader` recibe nombres de columnas, pero lee por posición. Si el orden del CSV es otro, mezcla los datos **sin avisar**.
  - `SimpleCSVDataLoader` no comprueba el número de columnas; `CSVDataLoader` sí.
  - `SyntheticCirclesLoader` usa `com.merlab.nn.examples.SyntheticCirclesDataset`, sin semilla, y no la clase de su paquete, que sí da siempre lo mismo.
  - `HDF5DataLoader` solo acepta tablas de `double` de dos dimensiones; con `float` o enteros falla al convertir.
  - `DatabaseManager.saveDataSet` solo guarda 2 entradas y 1 objetivo entero, añade filas a las que ya hay y no usa una transacción.
  - Los tres lectores de base de datos juntan los nombres de tabla y columnas en el texto SQL; `DataSetDatabaseLoader` y `SimpleDataSetDatabaseLoader` no los comprueban. En StackFlow los comprueba el adaptador.
- **JUnit en el `pom.xml`:** está sin `<scope>test</scope>`, así que viaja con la librería y hoy acaba dentro del servidor. No molesta, pero sobra. `module-info.java` también lo exige: hay que quitarlo de los dos sitios a la vez.

---

## 4. Cómo quedaría

```mermaid
flowchart TB
    subgraph nucleo["merlab-core · solo calcula"]
        MATH["math"] --> CORE["core<br/>Signal, SignalProcessor, SignalView"]
        CORE --> RPN["rpn<br/>39 operaciones de cálculo"]
        CORE --> ML["ml, nn, llm"]
        CORE --> PIPE["pipeline<br/>SignalManager, SignalPipelineFacade"]
        CORE --> DATA["data, persistence<br/>SignalStore"]
    end
    subgraph graf["merlab-plot · dibuja"]
        XC["SignalPlotter, PlotOp<br/>XChart"]
        PL["PlotlyBrowserViewer<br/>Plotly, JavaFX"]
    end
    subgraph ej["merlab-examples · enseña"]
        EX["ejemplos, ExampleRegistry, miniserver"]
    end
    graf --> nucleo
    ej --> graf
    ej --> nucleo
    SF["StackFlowServer"] --> nucleo
    SF -. "solo para las demos" .-> ej
```

**Regla de oro:** las flechas van siempre **hacia** el cálculo. El cálculo no conoce a nadie.

**Cuidado al separar módulos.** MerLabCore tiene `module-info.java`, y Java no permite que un mismo paquete esté en dos módulos. Por eso, antes de separar, `PlotOp` tiene que salir de `rpn` y `SignalPlotter` de `core` (P1 y P9).

**Los tres módulos no son obligatorios.** Con P1, P2 y P9 hechos dentro del proyecto actual ya se consigue casi todo el beneficio. Separar en módulos es la parte más grande y la menos urgente.

---

## 5. En qué orden hacerlo

De lo pequeño y seguro a lo grande. Cada fase se puede hacer sola, y después de cada una MerLabCore compila, pasa sus pruebas y se puede usar.

| Fase | Qué se hace | Puntos | Tamaño | ¿Cambia algo para tus programas? |
|---|---|---|---|---|
| **1. Arreglos seguros** | captura de las 4 demos, cierre de ventanas, clave `MAMBA`, `FROM_FILE`, mensajes de depuración, `lqr`, textos de ejemplo | P3, P6, parte de P4, P7, P9 y P12 | pequeño | no; solo se corrigen fallos |
| **2. RPN completo desde texto** | `true`/`false`, textos entre comillas, `acor` y `wma` más flexibles | P4 | pequeño | no; lo de antes sigue valiendo |
| **3. Separar el dibujo** | `SignalView`, perfil nuevo solo de cálculo, una sola `SignalPlotter` | P1, P2, P9 | mediano | no en el RPN: `registerGeneral` sigue igual (DA-011) |
| **4. Guardar sin esconder errores** | `SignalStore`, excepciones en vez de mensajes | P5 | mediano | sí: un fallo de la base ya no pasa en silencio |
| **5. Ordenar paquetes** | `pipeline` fuera de `core` | P10 | mediano | sí: cambian algunos `import` |
| **6. Separar módulos** (opcional) | `merlab-plot` y `merlab-examples` | P11 | grande | sí: cambian las dependencias de Maven |

**Recomendación:** hacer las fases 1 y 2 juntas, porque no rompen nada y son las que más ayudan al REST. La 3 arregla lo que encontraste tú: `RPNParser` sin XChart. La 6, solo si algún día hace falta.

**Cuándo:** nada de esto frena a StackFlow. Se puede hacer en cualquier momento, también al final.

---

## 6. Qué hace StackFlow mientras tanto

MerLabCore no se modifica, así que el adaptador (`stackflow-adapter-merlabcore`) resuelve cada punto por fuera. Cuando un punto se arregle en MerLabCore, su remiendo se quita.

| Punto | Remiendo en StackFlow | Paso | Se quita con la fase |
|---|---|---|---|
| P1 | XChart se queda como librería del servidor; no abre ninguna ventana | hecho (E1.2) | 3 |
| P2 | `runPipeline` ejecuta las etapas de MerLabCore una a una y devuelve los gráficos como título y valores | hecho (E6.7) | 3 |
| P3 | no se ejecuta nada que abra ventanas | E2.3, E4.3 | 1 |
| P4 | envolturas propias para las 6 operaciones, con el mismo nombre | E2.3 | 2 |
| P5 | `save` y `SignalManager` guardan en la base de StackFlow e informan de los errores | hecho (E5.15, E6.7) | 4 |
| P6 | esas 4 demos quedan fuera de la lista | E4.3 | 1 |
| P7 | el adaptador recoge el texto para que no llegue al log | E2.3 | 1 |
| P8 | las demos corren de una en una | E4.1 | no hace falta |
| P9 | ya no hace falta: `MambaSequenceExample` tiene su propia clave, `MAMBA_SEQUENCE` | E14.4 | 1 |

Las pruebas `RpnInventoryTest` y `MerLabCoreCoverageTest` **avisan solas** cuando una versión nueva de MerLabCore cambie algo de esto.

---

## 7. Qué números necesita el frontend para dibujar

El REST no dibuja, pero debe dar **todo** lo necesario. Si solo diera el resultado final, el frontend no podría hacer el gráfico.

| Gráfico | Números que devuelve el REST | Ejemplos |
|---|---|---|
| Señal | valores en orden; si se conoce, la frecuencia de muestreo | cualquier operación RPN, `plot` |
| Espectro | parte real e imaginaria de cada punto, y la frecuencia de muestreo | `fft` |
| Puntos por grupos | grupo de cada punto y centros | K-Means, K-Medians, SOM |
| Frontera de decisión | clase o probabilidad de cada punto de una rejilla | regresión logística, SVM |
| Real contra predicho | los dos valores de cada fila | regresión, redes, LSTM |
| Curva de error | el error de **cada época**, no solo el último | todo lo que se entrena |
| Matriz de confusión | la tabla clase real × clase predicha y los nombres de las clases | clasificadores |
| Mapa de calor | la matriz completa | atención, correlaciones |
| Árbol o grafo | nodos y uniones | árboles de decisión, agrupación jerárquica |

- Los **puntos originales** los tiene el frontend, porque los envió él. No hace falta devolverlos, salvo que vengan de la base de datos.
- **Con muchos datos**, el frontend no puede dibujar un millón de puntos. Habrá que poder pedir una versión reducida; se decide al llegar al paso, no ahora.
- El formato se aprobó en E4.6 ([DA-012](DECISIONES.md)) y está hecho en E4.11.

**Dónde está cada número en la respuesta** de `POST /ml/algorithms/{id}/runs`:

| Gráfico | Campo |
|---|---|
| Puntos por grupos | `state.labels` y `state.centroids` |
| Real contra predicho | `results[i].value` de cada `predict`; los valores reales los envió el frontend en `targets` |
| Curva de error | `results[i].errors` de `train`, con `"errorEvery": 10` en la acción |
| Frontera de decisión | `results[i].value`: un `predict` por cada punto de la rejilla |
| Pesos, árbol, grafo | `state`, completo |

Nada se recorta ni se redondea. Cada familia (E5–E31) comprueba que su clase da los números de su gráfico. Si una clase de MerLabCore no los deja leer, se anota aquí.

### Lo que conviene cambiar en MerLabCore

- **Casi ningún entrenador devuelve el error de cada época.** Desde la 0.4.0 lo hacen `BackpropMLPTrainer` y `BackpropLogisticTrainer`, y desde la 0.5.0 también `LayerBackpropLogisticTrainer` y `PerceptronTrainer` (este da la parte de filas mal clasificadas, no el error cuadrático), con `trainWithErrors`. En los demás, el servidor lo mide entrenando por tramos, pero solo en 14 entrenadores el resultado queda igual.
- **Algunos entrenadores de redes recurrentes modifican el modelo que reciben**, y otros devuelven uno nuevo. Debería ser siempre igual.
- **Algunas redes cambian sus pesos antes de comprobarlos** (visto en E14): en `updateParameters` de `S4Processor`, `MambaProcessor`, `Mamba2Processor`, `RetNetProcessor` y `RWKVProcessor`, un olvido fuera de rango da error, pero los números malos ya se han copiado. Convendría comprobar primero. Por REST no afecta: la petición termina con el error.
- **S4, S5, Mamba, Mamba 2, GSS, Hyena, RetNet, RWKV y el híbrido no tienen entrenador** (visto en E14): sus pesos se dan con `updateParameters`.
- **`HopfieldProcessor` no deja leer sus pesos** (visto en E15): por REST hay que repetir `fit` en cada petición, y el frontend no puede dibujarlos.
- **`geometricEdgeWeights` y `radialEdgeWeights` pierden el orden de las aristas** (visto en E25): `GeometricDeepLearningProcessor` y `TensorFieldNetworkProcessor` llenan un `LinkedHashMap` y lo devuelven con `Map.copyOf`, cuyo orden cambia en cada arranque de Java. El REST ordena esas entradas por su clave; convendría devolver el `LinkedHashMap` tal cual.

---

## 8. Demos que quedan fuera de la lista del REST

**Regla:** una demo que abre una ventana o el navegador **en el ordenador del servidor** no sale en `/ml/examples`. No se borra nada: sigue en MerLabCore y se ejecuta en Eclipse o NetBeans como siempre.

**Abren una ventana (27):**
`BasicPipeline`, `LogicGateChart`, `LogicGateScatter`, `LogReg2`, `LogRegLinear`, `LogRegRadial`, `Main`, `MinPipeline`, `MLPClass1`, `MLPClass10`, `MLPClass10b`, `MLPClass11`, `MLPClass11Log`, `MLPReg1`, `MLPReg12`, `MLPReg2`, `MLPReg3`, `MLPReg4`, `MLPReg5b`, `MLPReg6`, `MLPReg7`, `MLPReg8`, `MLPReg9`, `MultiStyleChart`, `PlotPersistPipeline`, `RPNSignalPlotSave`, `XORMLPPlot`.

**Volvieron a la lista con la 0.2.0 (4):**
`HousePriceReg`, `HousePriceReg12`, `HousePriceReg13`, `MLPClass11Log3`. Antes abrían el navegador sin poder capturarlo (P6).

**En la lista: 269** (el catálogo tiene 296 demos, cada una con su clave). Se ejecutaron todas por REST con la 0.5.0:

| Resultado | Cuántas |
|---|---|
| Funcionan | 258; 24 de ellas traen su gráfico Plotly, que llega en la respuesta como página HTML |
| No funcionan, y la respuesta dice por qué | 11 (con la 0.4.0 eran 10: `RealDataHTTP` fallaba igual, pero salía como correcta) |

Las 11 que no funcionan:

| Demo | Motivo |
|---|---|
| `BasicNN`, `BasicNN2`, `BasicNN3`, `BasicNN4`, `RealDataDBFactory`, `RealDataFromDB` | necesitan `config/local-db.properties` con una base de datos |
| `RealData`, `RealDataFactory`, `RealDataJSON` | ya leen su archivo del JAR, pero después necesitan también esa base de datos |
| `RealDataHTTP` | necesita un servidor HTTP con sus datos |
| `TestDLL` | necesita la DLL `LlamaCppLoader` |

Con la 0.4.0 funciona `RPNParser`. Con la 0.5.0 `RealDataHTTP` termina como fallida y dice por qué.

Con la 0.3.0 funcionan `HousePriceReg`, `HousePriceReg12`, `HousePriceReg12b`, `HousePriceReg13`, `MedLogReg` y `MedLogReg2`. Para ello, `HousePriceReg` y `HousePriceReg12b` ya no llevan las capas BatchNorm y Dropout; las clases siguen en MerLabCore y las usan `HousePriceReg13` y `MLPRegressionExample12`.

**Importante:**
- La lista es **definitiva** (E4.5): sale de ejecutar las demos una por una. `DemosIT` avisa si cambia.
- **No se pierde ningún cálculo.** Los algoritmos de esas demos (regresión, MLP, XOR…) se usan como algoritmos reales, con números.
- `BasicNN`, `BasicNN2` y las parecidas escriben `model*.txt` en la carpeta donde corre el servidor. Git ignora esos archivos.

**Informe E32.2 (14.12.2026, MerLabCore `d279cda`).** Con E32.1 el servidor ofrece además 6 demos con `main()` que el catálogo de MerLabCore no lista (`ExtraDemos`): `LLMExampleDemo`, `LLMExampleDemo2`, `DataSetPersistence`, `DataSetPersistence2`, y solo para el IDE `LLMExampleDemo3` (llama.cpp apagado, DA-013 punto 6) y `LogRegSimpleAlternative` (abre una ventana). Las demos se ejecutaron todas, una tras otra como jobs (`DemosIT`, `it.sh`):

| Resultado | Cuántas | Qué hace falta |
|---|---|---|
| Terminan | 260 de 273 en la lista; 24 traen gráfico | — |
| Base de datos de MerLabCore | 11: `BasicNN`, `BasicNN2`, `BasicNN3`, `BasicNN4`, `RealData`, `RealDataDBFactory`, `RealDataFactory`, `RealDataFromDB`, `RealDataJSON`, `DataSetPersistence`, `DataSetPersistence2` | `config/local-db.properties` en la carpeta del servidor, con una MariaDB (tabla `house_prices` para dos de ellas). `DataSetPersistence` lleva su propia conexión escrita en el código |
| Servidor de datos HTTP | 1: `RealDataHTTP` | un servidor en `localhost:4567` con `/data/json` y `/data/csv`; MerLabCore no trae ninguno |
| DLL nativa | 1: `TestDLL` | `LlamaCppLoader.dll`; en Windows no se ejecutan modelos (DA-013 puntos 6 y 7) |
| Solo en el IDE | 29: las 27 de ventana y las 2 de arriba | nada; se ejecutan en NetBeans |

**E32.3 (14.12.2026, decidido por el usuario: «Pongo la base»).** El usuario creó la base `test` en su MariaDB, la tabla `house_prices` (`claude-tools/house_prices.sql`, 10 casas de la muestra de MerLabCore) y `config/local-db.properties` en `stackflow-host-quarkus`, donde arranca el servidor. Git ignora ese archivo y Claude no lo lee. Con él terminan **270 de 273** demos. Siguen sin terminar `DataSetPersistence` (su conexión va escrita en el código de MerLabCore), `RealDataHTTP` (no hay servidor de datos en `localhost:4567`) y `TestDLL` (llama.cpp apagado). `DemosIT` espera las 10 de base de datos como fallidas solo donde falta el archivo.

**Ejecución a la vez (E32.4).** Los 401 ejemplos de Swagger, en 8 hilos a la vez, dan los mismos números que Java directo (`AlgorithmRunIT.examplesAtTheSameTime`): todos los algoritmos aguantan peticiones simultáneas, porque cada petición crea sus propios objetos. Solo `SyntheticCirclesLoader` cambia, pero ya cambia en cada llamada (puntos al azar). Las demos van en fila, porque cada una cambia la consola de todo el programa (`DemosIT.demosAtTheSameTime`).

---

## 9. Reglas para este trabajo

1. **MerLabCore solo se toca cuando el usuario lo pida**, en su propio proyecto y con sus propios commits. Nunca desde StackFlow.
2. **No se borra ningún algoritmo, operación ni ejemplo.** Se separa y se mueve.
3. **Los resultados numéricos no cambian.** Antes de cada fase se guardan los resultados de las pruebas; después tienen que ser los mismos.
4. **Una fase, un commit**, con todas las pruebas en verde.
5. Lo que se sustituye se marca `@Deprecated` y se mantiene un tiempo. No se quita de golpe.
6. Después de cada fase: `mvn install` en MerLabCore y build completo de StackFlow.

---

## 10. Lista de control

Marcado lo que trae la `0.5.0-SNAPSHOT` (`d279cda`), comprobado desde StackFlow o en el código.

**Fase 1 · Arreglos seguros**
- [x] `showInBrowser2` respeta `PlotlyCapture` (P6)
- [x] Cerrar una ventana ya no apaga el programa (P3)
- [x] `MambaSequenceExample` tiene su propia clave (`MAMBA_SEQUENCE`); `TSNE` aparece una vez (P9)
- [x] Sumar señales no escribe en la consola (P7)
- [x] Leer una señal de un archivo funciona (P12)
- [x] `lqr` declara 2 argumentos (P4)
- [x] Ejemplos de `scale`, `acor`, `lqr` y `gsin` corregidos (P4, P12); desde la 0.3.0 los de `acor` y `lqr` llevan números
- [x] Ejemplos de `clamp` (`sig1 min max clamp`) y `gnormall` (`size mean stddev gnormall`) corregidos: `min`, `max` y `mean` son también operaciones y el lector las ejecuta (P12, visto en E2.3)
- [x] `gsinall` acepta `true`/`false` como último argumento, igual que `scale` (P4, visto en E2.5)
- [ ] Prueba: el ejemplo de cada operación se ejecuta
- [ ] Prueba: ninguna clave de demo se repite
- [x] Las 9 demos que leen `src/main/resources/data/...` usan el classpath (P12, visto en E4.5)
- [x] Las demos `HousePriceReg` y `HousePriceReg12b` terminan sin error (P12)
- [x] La demo `RPNParser` termina sin error: suma señales de longitudes distintas (P12, visto en E4.5 y con la 0.3.0)
- [x] `ExampleRunner` captura también `Error` (P12, visto en E4.5)
- [x] Una demo que falla se marca como fallida: `RealDataHTTP` (0.5.0)
- [x] `StandardScaler` deja leer la media y la desviación que ha calculado: `getMeans`, `getStds` (§7, 0.5.0)

- [ ] Los entrenadores pueden devolver el error de cada época (§7, visto en E4.6). Hechos 4, `BackpropMLPTrainer`, `BackpropLogisticTrainer`, `LayerBackpropLogisticTrainer` y `PerceptronTrainer`, con `trainWithErrors`; en los demás la lista llega vacía
- [ ] Los entrenadores no modifican el modelo que reciben (§7, visto en E4.6)

**Fase 2 · RPN completo desde texto**
- [x] El lector entiende `true`, `false` y textos entre comillas (P4)
- [x] `acor` acepta `1.0`; `wma` acepta una señal como pesos (P4)

**Fase 3 · Separar el dibujo**
- [ ] `SignalView` en `core`; el pipeline ya no abre ventanas por su cuenta (P2)
- [ ] Perfil nuevo solo de cálculo, sin `plot` ni `save`; `registerGeneral` no cambia (P1, DA-011)
- [ ] Una sola `SignalPlotter` y un solo `ChartType` (P9)
- [ ] Prueba: `RPNParser` con el perfil nuevo calcula **sin XChart**

**Fase 4 · Guardar sin esconder errores**
- [ ] `SignalStore` (P5)
- [ ] `saveSignal` lanza el error (P5)

**Fase 5 · Ordenar paquetes**
- [ ] `SignalManager` y `SignalPipelineFacade` fuera de `core` (P10)
- [ ] `core` solo depende de `math`

**Fase 6 · Separar módulos (opcional)**
- [ ] `merlab-plot`
- [ ] `merlab-examples`

## 11. Audio: qué hay y qué falta (U1.1, 15.12.2026)

Comprobado con `merlab-core` 0.5.0. El ejemplo acordado es `voice.wav → normalize → lowpass → FFT → picos → guardar`.

| Paso | En MerLabCore | Estado |
|---|---|---|
| Leer el WAV | lo hace el REST (`WavImporter`): valores de -1 a 1, con `sampleRate` | ✅ |
| Normalizar | `norm` | ✅ Lleva la señal a 0…1, no a -1…1: añade una parte constante, que en el espectro es un valor muy grande en la frecuencia 0 |
| Filtros | `lpf`, `hpf`, `bpf` | ✅ Filtro sencillo con un factor de 0 a 1, no con Hz. Para una frecuencia `f`: factor ≈ `1 - exp(-2π·f/sampleRate)` (`lpf`) |
| FFT | `fft` | ✅ Solo con 2, 4, 8… 1024… valores; devuelve números complejos |
| **Magnitud** | no existe | ❌ Sin ella el espectro no se puede guardar ni pasar a otra operación |
| **Picos** | no existe (`FeatureExtractor.extractPeaks` y `extractSpectrum` están solo como comentario) | ❌ |
| Cortar o rellenar a 2ⁿ | no existe | ❌ Una voz real casi nunca tiene esa longitud |
| Ventana (Hann, Hamming) | no existe como operación | ❌ Opcional: el espectro sale más limpio |
| Espectrograma, `ifft`, MFCC | no existen | ❌ Opcional, para más adelante |
| Volumen y estadística | `rms`, `energy`, `crestFactor`, `zcr`… | ✅ |

**Fallo encontrado:** `SignalProcessor.decimate` y `decimateByTwo` buscan cada valor por su contenido (`indexOf`), no por su posición. Con valores repetidos el resultado es falso: `[5,1,2,1,5,3]` con factor 3 da `[5,5]` y debe dar `[5,1]`. Además, con señales largas es muy lento. En audio hay siempre valores repetidos, así que no sirve para bajar la frecuencia de muestreo.

## 12. Trading: qué hay y qué falta (U2.1, 15.12.2026)

Comprobado con `merlab-core` 0.5.0 y 240 velas inventadas. El ejemplo acordado es velas → indicadores → algoritmo → señal de salida.

| Qué | En MerLabCore | Estado |
|---|---|---|
| Leer velas | lo hace el REST (`OHLCV_CSV` → dataset; una columna del CSV → señal) | ✅ |
| Media móvil (SMA) | `movavg` | ✅ Los primeros `ventana - 1` valores son los precios sin cambiar |
| Media exponencial (EMA) | `lpf` con factor `2 / (periodo + 1)`; también `StatisticalProcessor.exponentialMovingAverage` | ✅ |
| Media ponderada | `wma` | ✅ |
| Cambio entre velas | `deriv` | ✅ Un valor menos que la señal |
| Desviación móvil (volatilidad, Bollinger) | `StatisticalProcessor.movingStdDev` | ✅ Salen `ventana - 1` valores menos que con `movavg` |
| **MACD** | no existe como operación | 🧩 Se compone: `EMA 12 - EMA 26`, con `lpf` y `-` |
| **RSI** | no existe como operación | 🧩 Se compone: `deriv`, `clamp`, `lpf`, `-` y `/`. Da de 0 a 1 en vez de 0 a 100; la media empieza con el primer cambio |
| ATR, estocástico | no existen | ❌ Opcional: necesitan el máximo y el mínimo móviles |
| Prueba con datos pasados (backtest), Sharpe, caída máxima | no existen | ❌ Opcional, para más adelante |
| Predecir los valores siguientes | `Arima110Processor`, `ProphetStyleProcessor`; redes (`LSTMProcessor`…) | ✅ |
| Clasificar (sube o baja) | `RandomForestProcessor`, `GradientBoostingProcessor`, `AdaBoostProcessor`… | ✅ Necesitan una tabla con características; nada en MerLabCore la construye a partir de velas |

MACD y RSI compuestos coinciden con el cálculo hecho aparte. Para el ejemplo no falta nada.

## 13. Guardar y leer modelos entrenados: ONNX (H2.1, 16.12.2026)

**Nota del usuario: pendiente para MerLabCore, no olvidar.** Se hace en el proyecto MerLabCore, no en el REST.

Comprobado en MerLabCore `d279cda`:

- Ningún algoritmo tiene una función para guardar o cargar lo aprendido, y ninguna clase es `Serializable`.
- Los pesos se pueden leer en algunas clases (`getWeights` en `LinearSVMProcessor`, `PolynomialSVMProcessor`, `SOMProcessor2`, `LinearProcessor`, `LogisticRegressionProcessor`, `ConfigPerceptronProcessor`, `Layer` y `RegressionModel`), pero no hay funciones para ponerlos de nuevo.

Qué falta:

| Qué | Para qué |
|---|---|
| Guardar un modelo entrenado en **ONNX** y leerlo | que otros programas lo usen, y usar aquí modelos entrenados fuera |
| Empezar por redes sencillas (`MultiLayerPerceptronProcessor`, `LogisticRegressionProcessor`), árboles y SVM | ONNX ya tiene operaciones para ellos |
| Un formato propio para los que no encajan en ONNX | por ejemplo Adaptive Resonance Theory o las memorias de Turing |
| La misma predicción antes de guardar y después de leer | la prueba de que funciona |

Mientras tanto el REST guarda la receta y repite el entrenamiento (DA-022).

## 14. Operaciones pequeñas para indicadores (UC1.1, 17.12.2026)

El REST las calcula porque `RPNEngine` no las tiene (DA-027). Si un día existen en MerLabCore, se usan las suyas y las del REST se quitan.

| Qué | Para qué |
|---|---|
| `abs`, `sqrt`, `shift`, `last` | RSI, Bollinger, momento, comparar con una predicción |
| `+ - * /` entre una señal y un número | hoy el REST convierte el número en una señal constante |
