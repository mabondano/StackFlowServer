# Ver cómo está el servidor

Todo esto necesita un usuario ADMIN.

## Los números

`GET /admin/metrics` en Swagger:

| Nombre | Qué es |
|---|---|
| `jvm.heap.used.bytes`, `jvm.heap.max.bytes`, `jvm.heap.used.percent` | memoria usada, máxima y en % |
| `jvm.threads`, `jvm.uptime.seconds` | hilos y tiempo encendido |
| `data.loading.bytes` | datos que se están cargando |
| `jobs.pending`, `jobs.running`, `jobs.failed.total` | jobs que esperan, corren y han fallado |
| `jobs.serial.waiting` | trabajos que esperan turno en la cola de uno en uno |
| `batch.running` | pipelines por partes en marcha |
| `streams.running` | streams en marcha |
| `stack.sessions` | stacks abiertos |

Si la base de datos no responde, faltan los `jobs.*`; los demás salen igual.

## Prometheus

Los mismos números salen en `http://localhost:8090/stackflow/q/metrics` con otro nombre: `jobs.running` es `stackflow_jobs_running`. Quarkus añade los suyos: peticiones HTTP, memoria y base de datos.

Crea una clave con `POST /api-keys` como ADMIN y guárdala en un archivo que lea Prometheus:

```yaml
scrape_configs:
  - job_name: stackflow
    metrics_path: /stackflow/q/metrics
    http_headers:
      X-API-Key:
        files: [stackflow.key]
    static_configs:
      - targets: ["localhost:8090"]
```

`http_headers` necesita Prometheus 2.55 o más nuevo. Esta configuración no se ha probado con un Prometheus de verdad.

## Que avise solo

`POST /alert-rules` sin `streamId`. En Swagger hay tres ejemplos listos: `memory` (memoria por encima del 90 %), `failures` (un job ha fallado) y `queue` (más de 20 jobs esperan). El servidor mira cada 15 segundos. Los avisos salen en `GET /alerts` y en `/ws/alerts`.

## Las partes

`GET /admin/components` comprueba en ese momento la base de datos, MerLabCore, Pegasus, ModelForge, la carpeta de archivos y la mensajería. `NOT_INSTALLED` no es un fallo: esa parte es opcional. `detail` dice qué pasa si una no está bien.

## Los logs

En producción cada línea del log es un JSON. En `mdc` están `correlationId` (la petición) y `jobId` (el job), para buscar todo lo que pertenece a lo mismo.
