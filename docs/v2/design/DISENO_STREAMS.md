# Streams: calcular con datos que llegan continuamente

Decidido en [DA-019](DECISIONES.md). Código: `stackflow-pipeline` (`StreamProcessorServiceBean`, `StreamServiceBean`, `WindowAssembler`, `Buffer`).

## El camino de un punto

```mermaid
flowchart LR
    A[points] --> B["Buffer<br/>limited, oldest go first"]
    B --> C["WindowAssembler<br/>by count or by time"]
    C --> D["pipeline of the project<br/>one signal per channel"]
    D --> E[(stream_results)]
```

- Las ventanas de un stream se calculan **una tras otra**, en orden. Varios streams calculan a la vez (`stackflow.stream.parallelism`, 4).
- En espera caben `stackflow.stream.bufferPoints` puntos por stream (50 000). Si llegan más, se quitan los más viejos.
- Cada ventana se calcula con los permisos de quien creó el stream.

## Cómo entran los puntos

Cada stream tiene una sola entrada, su `sourceType`. Por otra entrada recibe 409.

| `sourceType` | Entrada | Si algo está mal |
|---|---|---|
| `REST` | `POST /streams/{id}/events`, hasta 10 000 puntos | 400, 403, 404 o 409 |
| `WEBSOCKET` | `/ws/streams/{id}/ingest`, un lote por mensaje (máximo 4 MB) | el servidor contesta con un `ErrorDTO` y la conexión sigue abierta |
| `MESSAGING` | canal `stream-points` dentro del servidor: `StreamPointPublisher` → `SignalProcessorConsumer` | el envío falla con el error |

- Un lote entra entero o no entra.
- Envían puntos el creador del stream y un ADMIN, también con API key.
- `MESSAGING` es la puerta para las fuentes en vivo (I4). Nada la usa todavía.

## Ventanas

| Unidad | Cuándo está completa |
|---|---|
| `COUNT` | con su último punto |
| `MILLISECONDS` | cuando llega un punto posterior a su final. Los inicios son múltiplos de `slide` |

- Una ventana por tiempo necesita `timestamp` en cada punto.
- Un punto desordenado se coloca en su sitio si su ventana sigue abierta. Si llega tarde para todas, se cuenta en `droppedPoints`.
- Una ventana sin puntos no se calcula.
- Todos los puntos de una ventana deben traer la misma cantidad de números. Si no, esa ventana falla.

## Estados

```mermaid
stateDiagram-v2
    [*] --> CREATED : create
    CREATED --> RUNNING : start
    RUNNING --> STOPPED : stop
    RUNNING --> FAILED : cannot go on
    STOPPED --> RUNNING : start
    FAILED --> RUNNING : start
    RUNNING --> RUNNING : server restarts
    CREATED --> [*] : delete
    STOPPED --> [*] : delete
    FAILED --> [*] : delete
```

- **Una ventana que falla no para el stream:** guarda su error y sigue con la siguiente.
- `FAILED` solo si no puede seguir: una ventana con más de un millón de números o un error inesperado, por ejemplo sin base de datos. `error` dice la causa.
- `stop` termina enseguida. La ventana a medias y los puntos en espera se pierden.
- `start` empieza con una ventana vacía; el número de ventana continúa.
- Un stream en marcha no se cambia ni se borra (409). Si se borra su proyecto, se borra con él.

## Resultados

`GET /streams/{id}/results` da páginas, lo más nuevo primero. `/ws/streams/{id}/results` envía cada ventana en cuanto está calculada, en orden. Con `?after=118` empieza en la 119, y con `?after=-1` en la más antigua guardada; así un cliente que se desconectó no pierde nada.

Los WebSockets empiezan en `ws://localhost:8090/stackflow`, no en `/api/v1`. El token va como en los de jobs: cabecera `Authorization`, o en un navegador como segundo subprotocolo (`bearer`, token).

Cada ventana deja una fila en `stream_results`: la pila final (`outputs`), los números del pipeline (`metrics`) o su error. Se borran al pasar `retentionDays`; el servidor lo comprueba como mucho una vez por hora, mientras calcula, y al arrancar.
