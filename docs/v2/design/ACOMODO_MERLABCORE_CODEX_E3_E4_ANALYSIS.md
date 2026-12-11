# MerLabCore: análisis compatible con StackFlowServer E3.3-E4

**Fecha:** 11.12.2026  
**Estado:** propuesta para discusión; sin cambios de código  
**Regla:** no crear roadmap ni implementar hasta aprobar el diseño

## 1. Contexto confirmado

StackFlowServer ya consume MerLabCore como JAR externo. El estado del roadmap
es:

| Área | Estado | Consecuencia |
|---|---|---|
| E3.1 | Terminado | `OperationRegistryBean` registra operaciones y algoritmos |
| E3.2 | Terminado | `GET /operations` y detalle funcionan |
| E3.3 | Terminado | `POST /operations/{token}/execute` ejecuta operaciones RPN |
| E3.4 | Terminado | Recuentos en `/info` |
| E4.1 | Siguiente | Adaptador de algoritmos y demos |
| E4 | Pendiente | Algoritmos, demos y ejecución común |

El contrato usado por StackFlowServer es:

```text
MerLabCorePort
  listRpnOperations()
  listAlgorithms()
  applyRpn(token, session)
  evaluate(tokens, inputs, variables)
  runAlgorithm(id, session, params)  // futuro E4
  health()

MerLabCoreAdapter
  RPNEngine engine
  AlgorithmCatalog catalog
  StackElementCodec codec
```

Este contrato pertenece a StackFlowServer. MerLabCore no debe importar
`stackflow-*`, REST, CDI ni Quarkus.

## 2. Diagnóstico

Los algoritmos principales funcionan. El problema está en los límites entre
responsabilidades:

| Punto | Problema | Riesgo para REST |
|---|---|---|
| P1 | `RPNParser` llega indirectamente a XChart y persistencia | el servidor carga dependencias de escritorio |
| P2 | `SignalPipelineFacade` y `SignalManager` pueden abrir ventanas | cálculo no seguro para servidor |
| P3 | cerrar un gráfico puede terminar el proceso | puede apagar el servidor |
| P4 | algunas operaciones RPN no son completas desde texto | E3.3 no puede ejecutar todos los tokens |
| P5 | `save` puede ocultar errores de BD | respuesta REST incorrecta |
| P6 | algunas demos abren navegador aunque exista captura | afecta `/ml/examples` |
| P7 | clases de cálculo escriben en `System.out` | logs contaminados |
| P8 | `ExampleRunner` cambia `System.out` global | peligro con ejecuciones concurrentes |
| P9 | claves y clases repetidas | una demo puede quedar escondida |
| P10 | dependencias circulares entre paquetes | dificulta aislar el núcleo |
| P11 | ejemplos dentro del JAR de la librería | confunde producción con demos |

La conclusión es importante: **no hace falta reescribir los algoritmos**. Hay
que hacer que el cálculo sea independiente de gráficos, consola, persistencia y
ciclo de vida del servidor.

También deben incluirse los detalles de P12 que no estaban en la tabla inicial:

- corregir el ejemplo de `gsin`;
- hacer reproducible el azar mediante semilla;
- documentar el comportamiento de `gsmooth` con señales cortas;
- poner JUnit con `<scope>test</scope>` en Maven y actualizar `module-info.java`
  de forma coordinada.

## 3. Regla arquitectónica

```text
MerLabCore calcula.
Los puertos describen efectos externos.
Los adaptadores implementan efectos externos.
StackFlowServer expone REST.
El frontend dibuja.
Los ejemplos demuestran la librería.
```

La dirección correcta es:

```text
REST -> MerLabCorePort -> MerLabCoreAdapter -> MerLabCore
```

Nunca debe ser:

```text
REST -> SignalProcessor interno
REST -> RPNEngine interno
REST -> una clase ML concreta
```

## 4. Diagrama de clases propuesto

El diagrama agrupa las clases ML por contrato. No dibuja las cientos de clases
individuales, porque eso ocultaría las dependencias importantes.

```plantuml
@startuml MerLabCore_StackFlow_E3_E4
left to right direction
skinparam packageStyle rectangle
skinparam classAttributeIconSize 0

package "StackFlowServer · ports" {
  interface MerLabCorePort <<pure Java>> {
    +listRpnOperations()
    +listAlgorithms()
    +applyRpn(token, session)
    +evaluate(tokens, inputs, variables)
    +runAlgorithm(id, session, params)  // futuro E4
    +health()
  }
}

package "StackFlowServer · adapter-merlabcore" {
  class MerLabCoreAdapter <<pure Java adapter>> {
    -engine : RPNEngine
    -catalog : AlgorithmCatalog
    -codec : StackElementCodec
  }
}

package "StackFlowServer · E3/E4" {
  class OperationRegistryBean <<ApplicationScoped>> {
    +get(token)
    +search(query)
    +count()
  }
  class RPNStackServiceBean <<ApplicationScoped>> {
    +createSession(user)
    +push(sessionId, element)
    +apply(sessionId, token)
    +evaluate(expression, inputs)
  }
  class OperationResource <<REST>>
  class AlgorithmResource <<REST · E4>>
  class MLCoreServiceBean <<ApplicationScoped · E4>>
}

package "MerLabCore · pure calculation" {
  class Signal
  class DataSet
  class SignalProcessor
  class StatisticalProcessor
  class RPNEngine
  class RPNParser
  interface RPNOperation
  class RPNStack
  class RPNOperationProfiles
  class AlgorithmCatalog
  class AlgorithmDescriptor
  interface ModelTrainer<P>
}

package "MerLabCore · optional effects" {
  interface SignalView <<proposed>>
  interface SignalStore <<proposed>>
  class PlotOp
  class SaveOp
  class DatabaseSignalStore <<proposed>>
  class SignalPlotter
}

MerLabCorePort <|.. MerLabCoreAdapter
MerLabCoreAdapter --> RPNEngine
MerLabCoreAdapter --> AlgorithmCatalog
MerLabCoreAdapter --> RPNParser
OperationRegistryBean --> MerLabCorePort
RPNStackServiceBean --> MerLabCorePort
OperationResource --> OperationRegistryBean
OperationResource --> RPNStackServiceBean
AlgorithmResource --> MLCoreServiceBean
MLCoreServiceBean --> MerLabCorePort

RPNParser --> RPNEngine
RPNOperationProfiles --> RPNEngine
RPNEngine o-- RPNOperation
RPNEngine --> RPNStack
RPNStack --> Signal
RPNOperation --> SignalProcessor
SignalProcessor --> Signal
StatisticalProcessor --> Signal
ModelTrainer --> DataSet
AlgorithmCatalog o-- AlgorithmDescriptor

PlotOp ..|> RPNOperation
SaveOp ..|> RPNOperation
DatabaseSignalStore ..|> SignalStore
SignalPlotter ..|> SignalView

note right of MerLabCorePort
  Contrato de StackFlowServer.
  Debe permanecer estable durante
  la limpieza en otra rama.
end note

note bottom of RPNOperationProfiles
  Clase real: registra operaciones.
  Se añade un perfil de cálculo
  sin cambiar registerGeneral.
end note
@enduml
```

## 5. Bloques y responsabilidades

### 5.0 Clases reales frente a clases propuestas

| Nombre | Estado | Corrección |
|---|---|---|
| `RPNEngine` | Existe | Se conserva |
| `RPNOperation` | Existe | Se conserva |
| `RPNOperationProfiles` | Existe | Sustituye al registro conceptual que había dibujado |
| `RPNStack` | Existe | Sustituye a `RPNContext` |
| `PlotOp` | Existe | Sustituye a `PlotOperation` |
| `SaveOp` | Existe | Sustituye a `SaveOperation` |
| `ModelTrainer<P>` | Existe parcialmente | Se conserva; no se presenta como contrato universal todavía |
| `AlgorithmCatalog` | Existe | Actualmente lista y ejecuta demos mediante `ExampleRunner` |
| `SignalView` | Propuesta | No existe todavía |
| `SignalStore` | Propuesta | No existe todavía |
| `DatabaseSignalStore` | Propuesta | No existe todavía |
| `ModelProcessor` | Retirado del diseño | No se creará como interfaz artificial |
| `RPNOperationRegistry` | Retirado del diseño | El registro real vive en `RPNEngine` y `RPNOperationProfiles` |
| `RPNContext` | Retirado del diseño | La pila real es `RPNStack` |

### Bloque A: MerLabCore puro

`Signal`, `DataSet`, operaciones matemáticas, RPN, ML, NN, trainers y modelos.
Calculan y devuelven resultados. No conocen REST, Quarkus, sesiones HTTP ni
DTOs.

### Bloque B: efectos opcionales

`SignalView`, `SignalStore`, `PlotOp`, `SaveOp` y adaptadores.
Los efectos se registran explícitamente. Un servidor puede guardar datos sin
que el cálculo conozca la base de datos y puede devolver números sin abrir una
ventana.

### Bloque C: frontera StackFlow

`MerLabCorePort` es el contrato de Claude. `MerLabCoreAdapter` traduce entre
tipos StackFlow y tipos MerLabCore. Ningún `Resource` debe saltarse esa frontera.

### Bloque D: E3.3

```text
OperationResource
  -> OperationRegistryBean
  -> RPNStackServiceBean
  -> MerLabCorePort
  -> MerLabCoreAdapter
  -> RPNEngine
```

### Bloque E: E4

```text
AlgorithmResource
  -> MLCoreServiceBean
  -> MerLabCorePort.runAlgorithm()       // contrato futuro E4
  -> MerLabCoreAdapter
  -> algoritmo real con datos del usuario
```

El `AlgorithmCatalog` actual no ejecuta todavía algoritmos reales con datos del
usuario. Sus 737 entradas se dividen así:

```text
295 demos       -> AlgorithmCatalog.run() -> ExampleRunner
442 clases      -> descripción no ejecutable
algoritmos REST -> todavía se diseña en E4.6 y se implementa desde E4.7
```

Las demos deben seguir otra ruta:

```text
/ml/algorithms  -> algoritmos reales con datos
/ml/examples    -> demos controladas como jobs
```

`ExampleRunner` no debe ejecutarse como mecanismo normal para peticiones de
algoritmos; sirve para demos y debe permanecer serializado.

## 6. Propuesta de compatibilidad

La primera rama de limpieza debe ser aditiva:

1. Añadir un perfil nuevo, por ejemplo `registerCalculation`, sin cambiar
   `registerGeneral`, que debe seguir registrando las 41 operaciones actuales.
2. Mantener `RPNEngine`, `AlgorithmCatalog` y los métodos consumidos por el
   adaptador.
3. Mantener resultados numéricos y tipos aceptados por `StackElementCodec`.
4. Marcar APIs antiguas como `@Deprecated` solo después de comprobar usos.
5. Ejecutar el mismo smoke test de E3.3 contra la rama nueva.
6. Cambiar la versión de MerLabCore a `0.2.0-SNAPSHOT` para que el JAR nuevo
   pueda convivir con `0.1.0-SNAPSHOT` mientras Claude termina E4.
7. Añadir `SignalView` y `SignalStore` únicamente en la rama 2, después de E4.
8. Antes de pedir a StackFlowServer el cambio de versión: pasar todos los
   tests de MerLabCore; después Claude debe cambiar la versión y ejecutar el
   build completo y los ITs de StackFlowServer.

## 7. Lo que no debe hacerse ahora

- No cambiar `MerLabCorePort` sin coordinarlo con StackFlowServer.
- No modificar código de StackFlowServer desde el repositorio MerLabCore.
- No mover paquetes antes de revisar los imports del adaptador.
- No separar Maven en módulos mientras E3/E4 consumen el JAR actual.
- No eliminar XChart, JavaFX o JDBC unilateralmente.
- No mezclar `AlgorithmCatalog` con `OperationRegistryBean`.
- No mezclar `/ml/algorithms` con `/ml/examples`.
- No borrar algoritmos ni ejemplos.

## 8. Orden propuesto para discutir

### Rama 1: arreglos seguros — `0.2.0-SNAPSHOT`

Captura de las cuatro demos, cierre de ventanas, claves repetidas, `FROM_FILE`,
mensajes de consola, ejemplos RPN y RPN completo desde texto (`true`/`false`,
comillas, `lqr`, `acor`, `wma`). No se cambia el contrato de E3.3.

### Rama 2: dibujo y guardado aparte

Añadir el perfil de cálculo, `SignalView`, `SignalStore` y propagación real de
errores de `save`. El cambio de comportamiento de `save` necesita aprobación
explícita antes de implementarse.

### Rama 3: después de E4

Revisar orden de paquetes, clases repetidas y separación Maven en
`merlab-core`, `merlab-plot` y `merlab-examples`.

## 9. Decisiones aprobadas para el roadmap

1. **Aprobado:** conservar toda la API pública actual en la primera rama; usar
   deprecaciones, no mover paquetes todavía.
2. **Aprobado:** mantener `plot` y `save`, pero añadir un registro explícito de efectos y un
   perfil separado de cálculo; `registerGeneral` permanece compatible y sigue
   registrando las 41 operaciones.
3. **Aprobado:** hacer primero cambios compatibles y dejar Maven para después de E4.
4. **Aprobado:** usar `0.2.0-SNAPSHOT` para que el JAR nuevo pueda coexistir con la versión
   que Claude consume actualmente.
5. **Aprobado:** cambiar StackFlowServer a `0.2.0-SNAPSHOT` solo después de que MerLabCore
   tenga todos sus tests verdes y Claude haya ejecutado build completo e ITs.
6. **Pendiente de decisión:** antes de la rama 2 se debe aprobar expresamente
   que `save` deje de esconder errores.

Hasta recibir estas decisiones, este archivo es solo análisis y prototipo.

## 10. Diferencias corregidas respecto al análisis inicial

Claude y Codex quedan alineados en la arquitectura general. Se corrigieron las
clases ficticias del diagrama, el estado real de E3.4, la operación
`evaluate(...)`, la distinción entre demos y algoritmos reales, los puntos P12,
la versión `0.2.0-SNAPSHOT` y la comprobación completa entre ambos repositorios.

No queda una discrepancia técnica pendiente con la respuesta de Claude. Las
decisiones 1–5 de este apartado fueron aprobadas por la usuaria; únicamente el
cambio de comportamiento de `save` queda pendiente antes de la rama 2.
