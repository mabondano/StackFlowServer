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

Cada stream tiene una sola entrada, su `sourceType`. Por otra entrada recibe 409. Así envía los puntos alguien de fuera:

| `sourceType` | Entrada | Si algo está mal |
|---|---|---|
| `REST` | `POST /streams/{id}/events`, hasta 10 000 puntos | 400, 403, 404 o 409 |
| `WEBSOCKET` | `/ws/streams/{id}/ingest`, un lote por mensaje (máximo 4 MB) | el servidor contesta con un `ErrorDTO` y la conexión sigue abierta |
| `MESSAGING` | canal `stream-points` dentro del servidor: `StreamPointPublisher` → `SignalProcessorConsumer` | el envío falla con el error |

- Un lote entra entero o no entra.
- Envían puntos el creador del stream y un ADMIN, también con API key.
- `MESSAGING` es la puerta para un repartidor de mensajes como Kafka. Nada la usa todavía (DA-021).

## Fuentes que alimentan el stream solas

Con `FILE`, `KRAKEN` o `BINANCE` nadie envía puntos: el stream los recibe desde `start` hasta `stop`. Los ajustes van en `source` (DA-021).

| `sourceType` | `source` | Puntos |
|---|---|---|
| `KRAKEN` | `{"symbol":"EUR/USD"}` | el precio cada vez que cambia, con la hora de Kraken |
| `BINANCE` | `{"symbol":"BTC/USDT"}` | igual, con la hora de llegada, porque Binance no la envía |
| `FILE` | `{"fileId":7,"values":["close"],"timeColumn":"time","speed":36000}` | cada fila de un CSV de `/files` |

**Kraken y Binance** son públicos y no piden cuenta. El servidor solo lee.

- `values`: `bid` (venta), `ask` (compra) o `mid` (la media de los dos, si no se dice nada). Cada uno es una señal en el stack.
- Si se corta la conexión, el stream sigue `RUNNING`, `error` dice por qué y el servidor lo intenta otra vez tras 1, 2, 4… hasta 60 segundos. Los precios de ese rato se pierden.
- Símbolo desconocido: Kraken lo dice y el stream queda `FAILED`. Binance no lo dice; tras 30 segundos sin precio, `error` lo avisa.
- Las direcciones se cambian con `stackflow.stream.krakenUrl` y `stackflow.stream.binanceUrl`.

**Un archivo** simula el mercado:

- `values`: las columnas que se envían, por su nombre en la primera línea.
- `speed`: 1 es el ritmo real, 3600 es una hora por segundo. Necesita `timeColumn`.
- Sin `speed`, `intervalMs` son los milisegundos entre dos filas (100; con 0, tan rápido como se calcule).
- Al final del archivo se calcula lo que falta y el stream queda `STOPPED`. `start`, o un reinicio del servidor, empieza otra vez por la primera fila.
- Las grabaciones de ticks de `merlab-trading` sirven tal cual: `"values":["bid","ask"],"timeColumn":"broker_time_ms"`.

Una fuente nueva es una clase que implementa `StreamSourcePort`.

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

## Alertas

Una regla (`/alert-rules`) vigila un número de cada ventana de un stream (DA-020).

| Campo | Significado |
|---|---|
| `metric` | el nombre de una métrica, o `output`: el último número de lo que queda arriba en la pila |
| `condition` | `GT` mayor que `threshold`, `LT` menor, `RATE` ha cambiado más que `threshold` desde la ventana anterior |
| `cooldownSeconds` | descanso después de una alerta (60) |
| `signal` | `BUY`, `SELL` o `REVIEW`: solo una palabra, **nunca una orden** |
| `scenarioId`, `useCaseId` | lo que la alerta ejecuta, con sus propios datos, no con la ventana |

- Las alertas se leen en `GET /alerts`, se marcan como vistas con `PUT /alerts/{id}/ack` y llegan en directo por `/ws/alerts` (`?after=<id>` para no perder ninguna).
- Cada usuario ve las alertas de sus reglas; un ADMIN, todas. Quien deja el proyecto ya no recibe alertas de sus streams.
- El escenario y el caso de uso son jobs normales, con los permisos de quien creó la regla. La alerta guarda `scenarioJobId` y `useCaseJobId`, o en `actionError` por qué no se pudo.
- La comprobación va en el mismo hilo que el stream, después de guardar el resultado. Un error en una regla no para el stream.
- Con `cooldownSeconds` 0 y una acción, cada ventana que cumple la regla crea un job.
- Si se borra el escenario o el caso de uso, la regla sigue y solo avisa.
