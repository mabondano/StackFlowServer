# Matriz endpoint → prueba

Está medida, no escrita a mano: cada respuesta del servidor deja una línea en su log, y `tools/api_docs.py` las cuenta. «Bien» es una respuesta 2xx; «error», un 4xx o 5xx que la prueba esperaba.

- **Maven:** `mvn clean verify`, con la base de datos de pruebas.
- **Caja negra:** los `*IT` por HTTP contra el servidor empaquetado.

**192 de 192 endpoints dan en una prueba de caja negra la respuesta correcta.** En dos, `GET /rag/conversations` y `DELETE /rag/conversations/{sessionId}`, la correcta es 409: este Pegasus no guarda conversaciones.

## API keys

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /api-keys` | 3 | 3 | 2 | 0 |
| `POST /api-keys` | 8 | 5 | 2 | 0 |
| `DELETE /api-keys/{id}` | 2 | 4 | 2 | 0 |

## Alerts

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /alert-rules` | 1 | 2 | 2 | 0 |
| `POST /alert-rules` | 7 | 8 | 4 | 0 |
| `GET /alert-rules/{id}` | 1 | 4 | 2 | 0 |
| `PUT /alert-rules/{id}` | 1 | 2 | 2 | 0 |
| `DELETE /alert-rules/{id}` | 1 | 2 | 2 | 0 |
| `GET /alerts` | 8 | 4 | 40 | 0 |
| `PUT /alerts/{id}/ack` | 3 | 3 | 2 | 0 |

## Archives

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /archives` | 6 | 8 | 2 | 0 |
| `GET /archives/{id}` | 2 | 4 | 2 | 0 |
| `POST /archives/{id}/rollback` | 4 | 6 | 2 | 0 |

## Auth

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `POST /auth/login` | 365 | 6 | 7 | 4 |
| `GET /auth/me` | 2 | 6 | 8 | 6 |

## Database connections

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /db-connections` | 1 | 2 | 2 | 0 |
| `POST /db-connections` | 7 | 4 | 2 | 0 |
| `GET /db-connections/{id}` | 0 | 4 | 2 | 0 |
| `PUT /db-connections/{id}` | 1 | 2 | 2 | 0 |
| `DELETE /db-connections/{id}` | 1 | 2 | 2 | 0 |
| `POST /db-connections/{id}/import` | 3 | 4 | 2 | 0 |
| `POST /db-connections/{id}/test` | 3 | 3 | 2 | 0 |

## Datasets

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /datasets` | 1 | 2 | 4 | 0 |
| `POST /datasets/import` | 6 | 5 | 6 | 0 |
| `GET /datasets/{id}` | 5 | 3 | 4 | 0 |
| `PUT /datasets/{id}` | 1 | 3 | 2 | 0 |
| `DELETE /datasets/{id}` | 6 | 2 | 8 | 0 |
| `GET /datasets/{id}/data` | 3 | 3 | 2 | 0 |
| `GET /datasets/{id}/export` | 2 | 4 | 2 | 0 |

## Files

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /files` | 4 | 4 | 2 | 0 |
| `POST /files` | 24 | 3 | 50 | 0 |
| `GET /files/{id}` | 4 | 4 | 12 | 0 |
| `DELETE /files/{id}` | 22 | 4 | 60 | 0 |
| `GET /files/{id}/content` | 2 | 3 | 2 | 0 |

## Health

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /health/live` | 9 | 0 | 6 | 0 |
| `GET /health/ready` | 4 | 0 | 9 | 0 |

## History

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /history` | 10 | 7 | 2 | 2 |

## Info

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /info` | 8 | 14 | 12 | 2 |

## Jobs

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /jobs` | 14 | 5 | 5 | 2 |
| `POST /jobs` | 8 | 10 | 55 | 0 |
| `GET /jobs/{jobId}` | 21 | 5 | 1642 | 2 |
| `DELETE /jobs/{jobId}` | 4 | 7 | 2 | 2 |
| `GET /jobs/{jobId}/events` | 4 | 3 | 30 | 0 |
| `GET /jobs/{jobId}/post-process-tasks` | 3 | 6 | 22 | 2 |
| `POST /jobs/{jobId}/post-process-tasks` | 5 | 7 | 4 | 0 |
| `GET /jobs/{jobId}/result` | 38 | 25 | 366 | 202 |

## Machine learning

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /ml/algorithms` | 4 | 3 | 3 | 0 |
| `GET /ml/algorithms/{id}` | 314 | 3 | 2 | 0 |
| `POST /ml/algorithms/{id}/runs` | 418 | 19 | 1608 | 0 |
| `GET /ml/catalog` | 2 | 3 | 14 | 0 |
| `GET /ml/components` | 1 | 3 | 2 | 0 |
| `GET /ml/examples` | 4 | 2 | 3 | 0 |
| `POST /ml/examples/{key}/runs` | 4 | 7 | 285 | 0 |

## ModelForge

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /modelforge/models` | 1 | 5 | 1 | 1 |
| `GET /modelforge/status` | 3 | 3 | 2 | 0 |

## Models

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /models` | 3 | 4 | 2 | 0 |
| `POST /models` | 10 | 4 | 4 | 0 |
| `GET /models/{id}` | 3 | 4 | 2 | 0 |
| `PUT /models/{id}` | 1 | 4 | 2 | 0 |
| `DELETE /models/{id}` | 10 | 4 | 4 | 0 |
| `GET /models/{id}/files` | 7 | 3 | 2 | 0 |
| `POST /models/{id}/files` | 2 | 5 | 2 | 0 |
| `GET /models/{id}/files/{fileId}` | 1 | 3 | 2 | 0 |
| `POST /models/{id}/predict` | 4 | 9 | 2 | 0 |
| `POST /models/{id}/train` | 4 | 9 | 2 | 0 |

## Monitor

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /admin/components` | 2 | 7 | 2 | 0 |
| `GET /admin/metrics` | 1 | 7 | 2 | 0 |

## My settings

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /users/me/settings` | 3 | 3 | 4 | 2 |
| `PUT /users/me/settings` | 4 | 6 | 4 | 0 |

## Operations

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /operations` | 10 | 5 | 4 | 0 |
| `GET /operations/{token}` | 375 | 5 | 4 | 2 |
| `POST /operations/{token}/execute` | 54 | 173 | 92 | 0 |

## Pipeline

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /projects/{id}/pipeline` | 3 | 6 | 2 | 2 |
| `PUT /projects/{id}/pipeline` | 67 | 8 | 16 | 0 |
| `PUT /projects/{id}/pipeline/current-version` | 9 | 4 | 2 | 0 |
| `POST /projects/{id}/pipeline/runs` | 8 | 11 | 6 | 0 |
| `GET /projects/{id}/pipeline/versions` | 3 | 3 | 2 | 0 |

## Plugins

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /admin/plugins` | 1 | 7 | 2 | 0 |
| `POST /admin/plugins` | 1 | 9 | 2 | 0 |
| `DELETE /admin/plugins/{id}` | 1 | 6 | 2 | 0 |
| `POST /admin/plugins/{id}/disable` | 1 | 5 | 2 | 0 |
| `POST /admin/plugins/{id}/enable` | 1 | 6 | 2 | 0 |

## Projects

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /projects` | 9 | 4 | 2 | 2 |
| `POST /projects` | 67 | 3 | 22 | 0 |
| `GET /projects/{id}` | 6 | 5 | 2 | 2 |
| `PUT /projects/{id}` | 2 | 3 | 2 | 0 |
| `DELETE /projects/{id}` | 67 | 10 | 22 | 0 |
| `GET /projects/{id}/members` | 1 | 4 | 4 | 0 |
| `POST /projects/{id}/members` | 36 | 6 | 2 | 0 |
| `DELETE /projects/{id}/members/{userId}` | 4 | 3 | 2 | 0 |

## RAG

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `POST /admin/pegasus/reload` | 0 | 6 | 2 | 0 |
| `GET /rag/conversations` | 0 | 4 | 0 | 3 |
| `GET /rag/conversations/{sessionId}` | 1 | 3 | 2 | 0 |
| `DELETE /rag/conversations/{sessionId}` | 0 | 4 | 0 | 1 |
| `GET /rag/conversations/{sessionId}/messages` | 1 | 4 | 2 | 0 |
| `GET /rag/factory/catalog` | 0 | 3 | 2 | 0 |
| `POST /rag/factory/drafts` | 0 | 4 | 16 | 2 |
| `GET /rag/factory/publications` | 1 | 3 | 34 | 0 |
| `POST /rag/factory/publications` | 1 | 8 | 8 | 2 |
| `POST /rag/factory/publications/{useCaseId}/cleanup` | 1 | 7 | 10 | 2 |
| `POST /rag/factory/publications/{useCaseId}/deactivation` | 1 | 6 | 10 | 10 |
| `GET /rag/factory/publications/{useCaseId}/deletion` | 1 | 3 | 10 | 2 |
| `GET /rag/factory/publications/{useCaseId}/script` | 1 | 3 | 2 | 0 |
| `POST /rag/factory/publications/{useCaseId}/script` | 1 | 6 | 2 | 2 |
| `POST /rag/factory/publications/{useCaseId}/script/rollback` | 1 | 6 | 2 | 0 |
| `POST /rag/factory/recipes/check` | 1 | 3 | 6 | 0 |
| `GET /rag/flows` | 1 | 3 | 3 | 1 |
| `POST /rag/indexing` | 0 | 5 | 2 | 3 |
| `POST /rag/query` | 3 | 13 | 7 | 1 |
| `GET /rag/run-logs` | 2 | 4 | 7 | 1 |
| `GET /rag/run-logs/{id}` | 1 | 5 | 3 | 1 |
| `GET /rag/run-logs/{id}/analysis` | 1 | 3 | 3 | 0 |
| `GET /rag/run-logs/{id}/raw` | 1 | 3 | 3 | 0 |
| `POST /rag/runs/{jobId}/export` | 2 | 5 | 2 | 1 |
| `POST /rag/scenarios/{name}/runs` | 1 | 3 | 2 | 1 |
| `GET /rag/tools` | 1 | 3 | 2 | 0 |
| `POST /rag/tools/{id}/runs` | 1 | 5 | 2 | 2 |
| `GET /rag/usecases` | 2 | 4 | 19 | 1 |

## Scenarios

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /scenarios` | 2 | 5 | 2 | 0 |
| `POST /scenarios` | 33 | 9 | 6 | 0 |
| `POST /scenarios/golden/runs` | 2 | 4 | 4 | 0 |
| `POST /scenarios/runs` | 1 | 5 | 2 | 0 |
| `GET /scenarios/{id}` | 6 | 5 | 6 | 0 |
| `PUT /scenarios/{id}` | 62 | 3 | 4 | 0 |
| `DELETE /scenarios/{id}` | 6 | 3 | 6 | 0 |
| `GET /scenarios/{id}/entities` | 3 | 3 | 2 | 0 |
| `POST /scenarios/{id}/entities` | 10 | 6 | 2 | 0 |
| `DELETE /scenarios/{id}/entities/{entityId}` | 2 | 3 | 2 | 0 |
| `PUT /scenarios/{id}/golden` | 1 | 5 | 4 | 0 |
| `GET /scenarios/{id}/runs` | 10 | 3 | 8 | 0 |
| `POST /scenarios/{id}/runs` | 9 | 7 | 4 | 0 |
| `GET /scenarios/{id}/runs/{a}/compare/{b}` | 3 | 6 | 4 | 0 |

## Schedules

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /schedules` | 4 | 4 | 2 | 0 |
| `POST /schedules` | 7 | 9 | 2 | 0 |
| `GET /schedules/{id}` | 3 | 4 | 122 | 2 |
| `PUT /schedules/{id}` | 2 | 3 | 2 | 0 |
| `DELETE /schedules/{id}` | 1 | 4 | 2 | 0 |
| `POST /schedules/{id}/pause` | 3 | 3 | 2 | 0 |
| `POST /schedules/{id}/resume` | 1 | 3 | 2 | 0 |

## Server configuration

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /admin/config` | 3 | 7 | 2 | 2 |
| `PUT /admin/config/{key}` | 2 | 7 | 4 | 0 |
| `DELETE /admin/config/{key}` | 1 | 11 | 4 | 2 |

## Signal groups

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /signal-groups` | 1 | 2 | 2 | 0 |
| `POST /signal-groups` | 1 | 2 | 2 | 0 |
| `GET /signal-groups/{id}` | 1 | 3 | 2 | 0 |
| `PUT /signal-groups/{id}` | 0 | 2 | 2 | 0 |
| `DELETE /signal-groups/{id}` | 1 | 2 | 2 | 0 |
| `PUT /signal-groups/{id}/signals/{signalId}` | 3 | 3 | 2 | 0 |
| `DELETE /signal-groups/{id}/signals/{signalId}` | 1 | 3 | 2 | 0 |

## Signals

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /signals` | 8 | 2 | 2 | 0 |
| `POST /signals` | 1 | 3 | 4 | 0 |
| `POST /signals/import` | 3 | 7 | 6 | 0 |
| `GET /signals/{id}` | 3 | 5 | 2 | 0 |
| `PUT /signals/{id}` | 1 | 2 | 2 | 0 |
| `DELETE /signals/{id}` | 7 | 2 | 12 | 0 |
| `GET /signals/{id}/data` | 2 | 4 | 2 | 0 |

## Stack

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `POST /stack/evaluate` | 14 | 13 | 4 | 0 |
| `POST /stack/sessions` | 2 | 4 | 2 | 0 |
| `GET /stack/sessions/{id}` | 1 | 3 | 2 | 2 |
| `DELETE /stack/sessions/{id}` | 1 | 3 | 2 | 0 |
| `POST /stack/sessions/{id}/apply` | 2 | 6 | 2 | 0 |
| `POST /stack/sessions/{id}/pop` | 1 | 3 | 2 | 0 |
| `POST /stack/sessions/{id}/push` | 2 | 2 | 2 | 0 |
| `GET /stack/sessions/{id}/snapshot` | 1 | 2 | 2 | 0 |

## Streams

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /streams` | 1 | 2 | 2 | 0 |
| `POST /streams` | 22 | 10 | 4 | 0 |
| `GET /streams/{id}` | 13 | 5 | 14 | 0 |
| `PUT /streams/{id}` | 1 | 3 | 2 | 0 |
| `DELETE /streams/{id}` | 1 | 3 | 4 | 2 |
| `POST /streams/{id}/events` | 17 | 9 | 2 | 0 |
| `GET /streams/{id}/results` | 23 | 3 | 4 | 0 |
| `POST /streams/{id}/start` | 18 | 6 | 4 | 0 |
| `POST /streams/{id}/stop` | 3 | 3 | 2 | 0 |

## Use cases

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /usecases` | 4 | 4 | 2 | 0 |
| `POST /usecases` | 22 | 10 | 6 | 2 |
| `GET /usecases/{id}` | 7 | 4 | 2 | 2 |
| `PUT /usecases/{id}` | 7 | 3 | 2 | 0 |
| `DELETE /usecases/{id}` | 3 | 3 | 6 | 0 |
| `GET /usecases/{id}/runs` | 13 | 5 | 3 | 0 |
| `POST /usecases/{id}/runs` | 5 | 4 | 2 | 0 |
| `GET /usecases/{id}/runs/{runId}` | 5 | 5 | 2 | 0 |

## Users

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /users` | 4 | 8 | 4 | 4 |
| `POST /users` | 388 | 8 | 4 | 2 |
| `GET /users/{id}` | 2 | 6 | 2 | 2 |
| `PUT /users/{id}` | 2 | 3 | 2 | 2 |
| `DELETE /users/{id}` | 388 | 6 | 4 | 0 |
| `PUT /users/{id}/roles` | 2 | 7 | 2 | 0 |

## Workspaces

| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |
|---|---:|---:|---:|---:|
| `GET /workspaces` | 6 | 4 | 2 | 0 |
| `POST /workspaces` | 7 | 9 | 2 | 0 |
| `GET /workspaces/{id}` | 4 | 4 | 2 | 2 |
| `PUT /workspaces/{id}` | 2 | 3 | 2 | 0 |
| `DELETE /workspaces/{id}` | 1 | 3 | 2 | 0 |
