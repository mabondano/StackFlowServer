# Eventos del servidor

Qué manda el servidor sin que se le pregunte, para un programa como FlowScope. La lista completa de campos está en Swagger.

## Conectarse

Son WebSockets en `ws://localhost:8090/stackflow`. El login va al abrir la conexión:

- desde un navegador: `new WebSocket(url, ['bearer', token])`;
- desde un programa: la cabecera `Authorization: Bearer <token>` o `X-API-Key: <clave>`.

Sin login válido, 401 y no se abre. Si no puedes ver ese job o stream, se cierra con 1008 y el motivo.

| Dirección | Cada mensaje es | Permiso |
|---|---|---|
| `/ws/jobs/{jobId}` | los eventos nuevos de un job | quien puede ver el job |
| `/ws/streams/{id}/results` | el resultado de una ventana | quien ve el stream |
| `/ws/streams/{id}/ingest` | nada, salvo errores: aquí envías tú | quien puede enviar puntos |
| `/ws/alerts` | un aviso | los tuyos; ADMIN, todos |

**Si se corta:** vuelve a conectar con `?after=` y el último número recibido. No se pierde nada. Sin `after`, los jobs empiezan por el principio; los streams y los avisos, por lo siguiente que llegue.

## Un job

```json
{"jobId":"0d6f…","status":"RUNNING","nextSequence":2,
 "events":[{"sequence":1,"timestamp":"2026-12-17T12:00:00Z","node":"mean","status":"STARTED"},
           {"sequence":2,"timestamp":"2026-12-17T12:00:01Z","node":"mean","status":"COMPLETED"}]}
```

`after` es `nextSequence`. Los estados van así:

```
PENDING -> RUNNING -> COMPLETED
              |-----> FAILED
              '-----> CANCELLING -> CANCELLED
```

Con `COMPLETED`, `FAILED` o `CANCELLED` el servidor cierra con 1000. Entonces pide el resultado con `GET /jobs/{jobId}/result`.

## Un stream

```json
{"streamId":3,"windowIndex":12,"windowStart":1200,"windowEnd":1300,"pointCount":100,
 "outputs":[{"type":"SCALAR","value":1.0841}],"metrics":{"stdDev":0.0007},"producedAt":"2026-12-17T12:00:00Z"}
```

`after` es `windowIndex`; con `-1` llegan todos los guardados. Si una ventana falla, trae `error` y la siguiente sigue igual. La conexión queda abierta aunque el stream se pare.

## Un aviso

```json
{"id":7,"ruleId":4,"ruleName":"Little memory left","metric":"jvm.heap.used.percent","condition":"GT",
 "threshold":90.0,"value":93.5,"severity":"CRITICAL","message":"jvm.heap.used.percent 93.5 > 90.0",
 "state":"OPEN","triggeredAt":"2026-12-17T12:00:00Z"}
```

`after` es `id`; con `0` llegan todos. Con `streamId` es de un stream; sin él, del servidor. Para decir «visto»: `PUT /alerts/{id}/ack`. Un aviso de un programa Merlynix no tiene regla: faltan `ruleId`, `metric`, `condition`, `threshold` y `value`, y `ruleName` es el nombre del programa.

## Los números del servidor

No llegan solos: se piden con `GET /admin/metrics` (ADMIN), por ejemplo cada 5 segundos. Para no mirar todo el rato, crea una regla sin `streamId` y espera en `/ws/alerts`. Más en [MONITOR.md](MONITOR.md).

`GET /health/ready` no necesita login y dice si la base de datos y los motores funcionan.
