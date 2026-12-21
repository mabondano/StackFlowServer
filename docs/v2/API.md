# API

Los 201 endpoints, generados desde OpenAPI por `tools/api_docs.py`. No se edita a mano. En Swagger (`http://localhost:8090/stackflow/q/swagger-ui`) se pueden probar todos, con ejemplos listos.

Todas las rutas empiezan por `http://localhost:8090/stackflow/api/v1`. Salvo `/health` y `/auth/login`, piden `Authorization: Bearer <token>` (de `POST /auth/login`) o `X-API-Key: <clave>` (de `POST /api-keys`).

## Contenido

- [API keys](#api-keys) (3)
- [Alerts](#alerts) (7)
- [Archives](#archives) (3)
- [Auth](#auth) (4)
- [Database connections](#database-connections) (7)
- [Datasets](#datasets) (7)
- [Files](#files) (5)
- [Health](#health) (2)
- [History](#history) (1)
- [Info](#info) (1)
- [Jobs](#jobs) (8)
- [Machine learning](#machine-learning) (7)
- [Merlynix](#merlynix) (6)
- [ModelForge](#modelforge) (2)
- [Models](#models) (10)
- [Monitor](#monitor) (2)
- [My settings](#my-settings) (2)
- [Operations](#operations) (3)
- [Pipeline](#pipeline) (6)
- [Plugins](#plugins) (5)
- [Projects](#projects) (8)
- [RAG](#rag) (28)
- [Scenarios](#scenarios) (14)
- [Schedules](#schedules) (7)
- [Server configuration](#server-configuration) (3)
- [Signal groups](#signal-groups) (7)
- [Signals](#signals) (7)
- [Stack](#stack) (8)
- [Streams](#streams) (9)
- [Use cases](#use-cases) (8)
- [Users](#users) (6)
- [Workspaces](#workspaces) (5)

## API keys

Keys for programs (machines), sent as header X-API-Key instead of a login. A key acts as the user who created it. People do not need one: in Swagger UI the login box is enough.

| Llamada | Qué hace |
|---|---|
| `GET /api-keys` | List my API keys |
| `POST /api-keys` | Create an API key |
| `DELETE /api-keys/{id}` | Delete an API key |

### `POST /api-keys`

The answer contains the secret. It is shown only this once: the server keeps only its hash. Without expiresAt the key does not expire.

```json
{
  "name": "trading-bot"
}
```

## Alerts

A rule watches a number in the results of a stream. You see your own rules and their alerts; an ADMIN sees all.

| Llamada | Qué hace |
|---|---|
| `GET /alert-rules` | List the alert rules |
| `POST /alert-rules` | Create an alert rule |
| `GET /alert-rules/{id}` | Get an alert rule |
| `PUT /alert-rules/{id}` | Change an alert rule |
| `DELETE /alert-rules/{id}` | Delete an alert rule |
| `GET /alerts` | List the alerts |
| `PUT /alerts/{id}/ack` | Acknowledge an alert |

### `POST /alert-rules`

metric is a name in metrics of GET /streams/{id}/results, or output for the last number of the last output, such as a mean or the last forecast price. condition: GT = greater than threshold, LT = less, RATE = it has changed by more since the window before, CROSS_UP and CROSS_DOWN = it was on the other side in the window before, so there is one alert at each crossing. After an alert the rule rests for cooldownSeconds (60 without it). An alert may also carry a signal (BUY, SELL or REVIEW; only a word, the server never sends an order) and run a saved scenario or use case. They run with the data they have, not with the window, and with your rights; the alert has the ids of the jobs.

```json
{
  "name": "EURUSD forecast is high",
  "streamId": 3,
  "metric": "output",
  "condition": "GT",
  "threshold": 1.09,
  "severity": "WARNING",
  "cooldownSeconds": 300
}
```

### `PUT /alert-rules/{id}`

Replaces everything. With enabled false it is not checked. The alerts it has raised stay as they are.

```json
{
  "name": "EURUSD forecast is low",
  "streamId": 3,
  "metric": "output",
  "condition": "LT",
  "threshold": 1.08,
  "severity": "CRITICAL",
  "cooldownSeconds": 60,
  "enabled": true
}
```

### `GET /alerts`

Those of your rules, the newest first; an ADMIN gets all. They also arrive at once over the WebSocket /stackflow/ws/alerts.

Parámetros: `from`, `limit`, `offset`, `state`

## Archives

Old versions of scenarios and use cases. The server keeps the state before each change, the last 50 of each object. A pipeline has versions of its own in /projects/{id}/pipeline/versions.

| Llamada | Qué hace |
|---|---|
| `GET /archives` | List the old versions of an object |
| `GET /archives/{id}` | Get an old version |
| `POST /archives/{id}/rollback` | Go back to an old version |

### `GET /archives`

The newest first, without their content. Who sees the scenario or the use case sees its versions. The list is empty until something is changed.

Parámetros: `entityId`, `entityType`, `limit`, `offset`

### `POST /archives/{id}/rollback`

The scenario or the use case gets its old content again. The state before is kept as a new version, so this can be taken back. The runs stay. Who may change the object may do this; the body is optional.

```json
{
  "reason": "bad window"
}
```

## Auth

Login: user name and password give a JWT, sent back as 'Authorization: Bearer <token>'.

| Llamada | Qué hace |
|---|---|
| `POST /auth/login` | Log in |
| `GET /auth/me` | Who am I |
| `POST /auth/refresh` | Stay logged in |
| `PUT /users/me/password` | Change my password |

### `POST /auth/login`

Checks user name and password and returns a signed token (JWT, valid 8 hours by default) with the roles of the user.

```json
{
  "username": "admin",
  "password": "your-password"
}
```

### `PUT /users/me/password`

All tokens of the user from before stop working at once; continue with the token of the answer. API keys stay valid, and a WebSocket that is open stays open.

```json
{
  "currentPassword": "C0bol-Compiler-1959",
  "newPassword": "Nanosecond-Wire-30cm"
}
```

## Database connections

External MariaDB and PostgreSQL databases. The password is write-only: answers only say passwordSet.

| Llamada | Qué hace |
|---|---|
| `GET /db-connections` | List my database connections |
| `POST /db-connections` | Create a database connection |
| `GET /db-connections/{id}` | Get a database connection |
| `PUT /db-connections/{id}` | Change a database connection |
| `DELETE /db-connections/{id}` | Delete a database connection |
| `POST /db-connections/{id}/import` | Import the rows of a query as a dataset |
| `POST /db-connections/{id}/test` | Test a database connection |

### `POST /db-connections`

type MARIADB or POSTGRESQL. The password is stored encrypted (AES-GCM) and never given back. Test it with POST /db-connections/{id}/test.

```json
{
  "name": "MerLabCore demos",
  "type": "MARIADB",
  "host": "localhost",
  "port": 3306,
  "database": "test",
  "user": "root",
  "password": "your password"
}
```

### `PUT /db-connections/{id}`

Without password, the stored one stays.

```json
{
  "name": "MerLabCore demos (read)",
  "type": "MARIADB",
  "host": "localhost",
  "port": 3306,
  "database": "test",
  "user": "root"
}
```

### `POST /db-connections/{id}/import`

Starts a DATA_IMPORT job: the answer is 202 with the job, whose result has the id of the dataset. Only SELECT or WITH; the query runs read-only, at most 600 seconds, and its rows are read in chunks of 1000. Numbers stay, true and false become 1 and 0, dates and times milliseconds since 1970, NULL NaN; a text that is no number stops it.

```json
{
  "query": "SELECT sqft, bedrooms, age, price FROM house_prices",
  "datasetName": "houses from MariaDB",
  "maxRows": 100000
}
```

## Datasets

Tables of named columns: on the stack as dataset:<id>. You see only your datasets; an ADMIN sees all.

| Llamada | Qué hace |
|---|---|
| `GET /datasets` | List my datasets |
| `POST /datasets/import` | Import a file as a dataset |
| `GET /datasets/{id}` | Get a dataset |
| `PUT /datasets/{id}` | Rename a dataset |
| `DELETE /datasets/{id}` | Delete a dataset |
| `GET /datasets/{id}/data` | Read the rows of a dataset |
| `GET /datasets/{id}/export` | Download a dataset |

### `POST /datasets/import`

Upload the file first with POST /files, then give its fileId. Formats: CSV, OHLCV_CSV, JSON and HDF5, and those of the plugins. A file of stackflow.data.importJobBytes (16 MiB) or more is imported by a DATA_IMPORT job: the answer is 202 with the job, whose result has the id.

```json
{
  "fileId": "1",
  "format": "CSV",
  "options": {
    "name": "houses",
    "columns": [
      "sqft",
      "bedrooms",
      "age",
      "price"
    ]
  }
}
```

### `PUT /datasets/{id}`

Only name is read; columns and rows stay.

```json
{
  "name": "EURUSD H1 2026"
}
```

### `GET /datasets/{id}/data`

One page: offset is the first row, limit at most 10000 (default 1000).

Parámetros: `limit`, `offset`

### `GET /datasets/{id}/export`

All rows as a file: CSV with a header line, or JSON {columns, rows}. Both can be imported again with POST /datasets/import.

Parámetros: `format`

## Files

Upload and download files such as WAV, PNG or CSV. You see only your files; an ADMIN sees all.

| Llamada | Qué hace |
|---|---|
| `GET /files` | List my files |
| `POST /files` | Upload a file |
| `GET /files/{id}` | Get the metadata of a file |
| `DELETE /files/{id}` | Delete a file |
| `GET /files/{id}/content` | Download a file |

## Health

Is the server alive and able to work? Public, no login needed.

| Llamada | Qué hace |
|---|---|
| `GET /health/live` | Liveness: the process answers |
| `GET /health/ready` | Readiness: database and engines |

## History

Who changed what and when (AUDITOR, ADMIN). The server writes it: users, API keys, projects, configuration and logins. The entries of a deleted user stay, with the name.

| Llamada | Qué hace |
|---|---|
| `GET /history` | Search the history |

### `GET /history`

The newest entry first. Without any filter: everything. Several filters apply together.

Parámetros: `entity`, `from`, `limit`, `offset`, `to`, `user`

## Info

What this installation is and offers.

| Llamada | Qué hace |
|---|---|
| `GET /info` | Version, engines and counters of this installation |

## Jobs

Work that runs in the background: create a job, follow it, read its result. You see your own jobs, an ADMIN sees all.

| Llamada | Qué hace |
|---|---|
| `GET /jobs` | List my jobs |
| `POST /jobs` | Create a job |
| `GET /jobs/{jobId}` | Get the state of a job |
| `DELETE /jobs/{jobId}` | Cancel a job |
| `GET /jobs/{jobId}/events` | Follow a job |
| `GET /jobs/{jobId}/post-process-tasks` | List the follow-up jobs of a job |
| `POST /jobs/{jobId}/post-process-tasks` | Attach a follow-up job |
| `GET /jobs/{jobId}/result` | Get the result of a job |

### `GET /jobs`

The newest first; an ADMIN gets the jobs of everybody. All filters apply together.

Parámetros: `correlationId`, `limit`, `offset`, `status`, `type`

### `POST /jobs`

Answers at once; the job runs in the background. Copy the jobId of the answer to follow it. TEST_ECHO only gives back its text, to try it out: text (optional) and seconds (optional, 0 to 60), how long it works.

```json
{
  "type": "TEST_ECHO",
  "payload": {
    "text": "Hello StackFlow"
  }
}
```

### `GET /jobs/{jobId}/events`

What the job has reported since your last call. Start with after=0, then send the nextSequence of the answer. Once status is COMPLETED, FAILED or CANCELLED, nothing more comes.

Parámetros: `after`

### `POST /jobs/{jobId}/post-process-tasks`

When the job ends in onStatus (COMPLETED if you leave it out), a new job of jobType starts with this payload; it belongs to the owner of the first one. If the job has already ended, that is decided at once. Only jobType, payload and onStatus are read.

```json
{
  "jobType": "TEST_ECHO",
  "payload": {
    "text": "The first job has worked"
  },
  "onStatus": "COMPLETED"
}
```

## Machine learning

The catalog of MerLabCore: algorithms to use with your data, the classes that help them, and demos that show how the library works.

| Llamada | Qué hace |
|---|---|
| `GET /ml/algorithms` | Search the algorithms |
| `GET /ml/algorithms/{id}` | Get an algorithm |
| `POST /ml/algorithms/{id}/runs` | Run an algorithm with your data |
| `GET /ml/catalog` | Search the whole catalog |
| `GET /ml/components` | Search the components |
| `GET /ml/examples` | Search the demos |
| `POST /ml/examples/{key}/runs` | Run a demo |

### `GET /ml/algorithms`

The classes of MerLabCore that calculate, such as KMeansProcessor2. So far you can look them up; running them with your data comes next.

Parámetros: `category`, `limit`, `offset`, `q`, `status`

### `POST /ml/algorithms/{id}/runs`

Needs the role ANALYST. First it is created with params, then it does the actions in this order. GET /ml/algorithms/{id} lists the names and how to write each value. Where it says signal or list of numbers, "signal:12" takes a stored signal of yours; an ADMIN may take those of everybody. Choosing an example below also puts its id into the field above. With mode=sync you get the numbers; with async, or if it takes longer than 30 seconds, you get a job to follow under /jobs.

Parámetros: `mode`

```json
{
  "params": {
    "k": 2,
    "maxIters": 100,
    "seed": 42
  },
  "actions": [
    {
      "name": "fit",
      "data": {
        "inputs": [
          [
            1.0,
            2.0
          ],
          [
            1.1,
            1.9
          ],
          [
            8.0,
            9.0
          ],
          [
            8.2,
            9.1
          ]
        ]
      }
    }
  ],
  "mode": "sync"
}
```

### `GET /ml/catalog`

Algorithms, components and demos in one list. Demos that open a window are here, too, with executable=false: they only run in the IDE.

Parámetros: `category`, `limit`, `offset`, `q`, `status`

### `GET /ml/components`

The classes that help the algorithms: data, interfaces, drawing, storing. They calculate nothing by themselves.

Parámetros: `category`, `limit`, `offset`, `q`, `status`

### `GET /ml/examples`

Programs that show how an algorithm works, always with their own data. Run one with POST /ml/examples/{key}/runs.

Parámetros: `category`, `limit`, `offset`, `q`

### `POST /ml/examples/{key}/runs`

Needs the role ANALYST. Demos run one after the other. With mode=sync you get what it shows; with async, or if it takes longer than 30 seconds, you get a job to follow under /jobs.

Parámetros: `mode`

## Merlynix

The language of the stack: names instead of dup and swap, functions, if, for, while, alerts and models. MerLabCore calculates. Every analyst sees every program; only its creator and an ADMIN change one.

| Llamada | Qué hace |
|---|---|
| `GET /merlynix/programs` | List the programs |
| `POST /merlynix/programs` | Save a program |
| `GET /merlynix/programs/{id}` | Get a program |
| `PUT /merlynix/programs/{id}` | Change a program |
| `DELETE /merlynix/programs/{id}` | Delete a program |
| `POST /merlynix/run` | Run a program at once |

### `GET /merlynix/programs`

Of all users, ordered by id.

Parámetros: `limit`, `offset`

### `POST /merlynix/programs`

Checks it without calculating: names, operations, how many values each one takes, algorithms. Then a step MERLYNIX of a pipeline can use it as program:3, and its functions are operations such as averages.smooth.

```json
{
  "name": "two_means",
  "description": "Says when the fast mean passes the slow one",
  "code": "pipeline two_means\n    input: price\n    param fast = 5\n    param slow = 20\n    diff = movavg(price, fast) - movavg(price, slow)\n    output: last(diff)\n    alert REVIEW \"The fast mean goes above\" when crosses_up(diff, 0)\n    alert REVIEW \"The fast mean goes below\" when crosses_down(diff, 0)\nend"
}
```

### `PUT /merlynix/programs/{id}`

Replaces everything. A pipeline keeps the text it has copied until it is saved again with program:3 and without code. Who uses its functions gets the new ones at once.

```json
{
  "name": "averages",
  "description": "Now with three means",
  "code": "function smooth(x, n)\n      return movavg(movavg(movavg(x, n), n), n)\n    end\n    function distance(x, n)\n      return last(x) - last(smooth(x, n))\n    end"
}
```

### `POST /merlynix/run`

Waits for the result, at most 60 seconds; a longer one belongs into the pipeline of a project, which runs as a job. Alerts are only told here; those of a stream go to GET /alerts.

```json
{
  "inputs": [
    {
      "type": "SIGNAL",
      "value": [
        1.0881,
        1.0874,
        1.0868,
        1.0859,
        1.0851,
        1.089
      ]
    }
  ],
  "config": {
    "fast": 2,
    "slow": 4
  },
  "code": "pipeline two_means\n    input: price\n    param fast = 5\n    param slow = 20\n    diff = movavg(price, fast) - movavg(price, slow)\n    output: last(diff)\n    alert REVIEW \"The fast mean goes above\" when crosses_up(diff, 0)\n    alert REVIEW \"The fast mean goes below\" when crosses_down(diff, 0)\nend"
}
```

## ModelForge

The models on the Mac mini. They stay there; here you only see what they are.

| Llamada | Qué hace |
|---|---|
| `GET /modelforge/models` | List the models of the Mac mini |
| `GET /modelforge/status` | Can ModelForge be used? |

## Models

A model has a name and an algorithm: one of MerLabCore for this server, or a type of ModelForge for the Mac mini. Only you and an ADMIN see it.

| Llamada | Qué hace |
|---|---|
| `GET /models` | List my models |
| `POST /models` | Create a model |
| `GET /models/{id}` | Get a model |
| `PUT /models/{id}` | Change a model |
| `DELETE /models/{id}` | Delete a model |
| `GET /models/{id}/files` | List the files of a model |
| `POST /models/{id}/files` | Attach a file to a model |
| `GET /models/{id}/files/{fileId}` | Download a file of a model |
| `POST /models/{id}/predict` | Predict with a model |
| `POST /models/{id}/train` | Train a model on this server |

### `POST /models`

It only gets its name and its algorithm; it is not trained yet. For origin MERLABCORE the algorithm is an id of GET /ml/algorithms. For MODELFORGE it is a model type of ModelForge, which this server does not check.

```json
{
  "name": "Flowers",
  "description": "The kind of a flower by the size of its petals",
  "origin": "MERLABCORE",
  "algorithm": "com.merlab.signals.ml.RandomForestProcessor"
}
```

### `PUT /models/{id}`

Name, description and algorithm; the origin never changes.

```json
{
  "name": "Kinds of flowers",
  "description": "The kind of a flower by the size of its petals",
  "origin": "MERLABCORE",
  "algorithm": "com.merlab.signals.ml.RandomForestProcessor"
}
```

### `POST /models/{id}/files`

First upload it with POST /files and take its id. Without version it belongs to the last one.

```json
{
  "fileId": "7",
  "format": "json"
}
```

### `POST /models/{id}/predict`

Each input gives one output, in the same order. For large data write {"type":"DATASET","ref":"dataset:3"} instead of a value. Without version it uses the last one. The first prediction after a start of the server takes longer: the model is trained again.

Parámetros: `mode`

```json
{
  "inputs": [
    {
      "type": "VECTOR",
      "value": [
        1.5,
        0.3
      ]
    },
    {
      "type": "VECTOR",
      "value": [
        5.8,
        2.2
      ]
    }
  ]
}
```

### `POST /models/{id}/train`

Only a model of MerLabCore, and only small ones: the large ones go to ModelForge on the Mac mini. "$stack" is your dataset, and in predict it is the input. GET /ml/algorithms/{id} lists the names for actions and predict. The job gives the number of the new version; GET /models/{id} shows when it is READY. The training is stored as a file of the model, with its data inside.

```json
{
  "datasetRef": "dataset:3",
  "params": {
    "params": {
      "treeCount": 15,
      "maxDepth": 3,
      "minSamplesSplit": 2,
      "seed": 42
    },
    "actions": [
      {
        "name": "train",
        "data": {
          "data": "$stack",
          "epochs": 1,
          "learningRate": 0.1
        }
      }
    ],
    "predict": {
      "name": "predict",
      "data": {
        "features": "$stack"
      }
    }
  }
}
```

## Monitor

How the running server is.

| Llamada | Qué hace |
|---|---|
| `GET /admin/components` | The parts of the installation |
| `GET /admin/metrics` | The numbers of the server |

## My settings

Personal settings of the logged-in user, for example theme or language.

| Llamada | Qué hace |
|---|---|
| `GET /users/me/settings` | Read my settings |
| `PUT /users/me/settings` | Save my settings |

### `PUT /users/me/settings`

Creates or replaces the keys in the list; all other settings stay as they are. The answer has all settings. updatedAt is set by the server.

```json
[
  {
    "key": "ui.theme",
    "value": "dark",
    "type": "STRING"
  },
  {
    "key": "charts.max-points",
    "value": "5000",
    "type": "NUMBER"
  },
  {
    "key": "trading.demo_only",
    "value": "true",
    "type": "BOOLEAN"
  },
  {
    "key": "dashboard.layout",
    "value": "{\"columns\":3}",
    "type": "JSON"
  }
]
```

## Operations

Everything the server can do, with a description of each: the RPN operations of MerLabCore, such as fft, and the classes of its algorithm catalog.

| Llamada | Qué hace |
|---|---|
| `GET /operations` | Search the operations |
| `GET /operations/{token}` | Get an operation |
| `POST /operations/{token}/execute` | Run one operation |

### `GET /operations`

First the RPN operations, then the algorithms, then those of the plugins and the functions of the saved Merlynix programs. All conditions apply together; without any, you get everything.

Parámetros: `category`, `limit`, `offset`, `q`, `source`

### `POST /operations/{token}/execute`

Needs the role ANALYST. inputs are the values it takes, in the order of its example; arity says how many. For several operations in a row use POST /stack/evaluate. params is only for + - * /: alignment PAD_WITH_ZEROS fills up the shorter signal with zeros; variant chooses another class of MerLabCore, such as AddOpSimpleAlternative for +.

```json
{
  "inputs": [
    {
      "type": "SIGNAL",
      "value": [
        1,
        0,
        0,
        0
      ]
    }
  ]
}
```

## Pipeline

The program of a project: steps that run one after the other on the stack. Who sees the project sees its pipeline; only the owner and an ADMIN change it.

| Llamada | Qué hace |
|---|---|
| `GET /projects/{id}/pipeline` | Get the pipeline |
| `PUT /projects/{id}/pipeline` | Save the pipeline |
| `PUT /projects/{id}/pipeline/current-version` | Use another version |
| `POST /projects/{id}/pipeline/runs` | Run the pipeline |
| `POST /projects/{id}/pipeline/trace` | Try steps and see the stack after each one |
| `GET /projects/{id}/pipeline/versions` | List the versions |

### `PUT /projects/{id}/pipeline`

Saves all the steps as a new version and puts it in use; the older versions stay. Only steps is read. A step is LOAD (signal:12), RPN (an operation or a short expression, such as 3 movavg), ALGORITHM (an id of GET /ml/algorithms), SAVE (signal:name) or MERLYNIX (the text of a program in params.code). A word that is no operation, such as cutoff in cutoff lpf, is a name of the configuration, which comes when it runs.

```json
{
  "steps": [
    {
      "kind": "RPN",
      "operation": "norm"
    },
    {
      "kind": "RPN",
      "operation": "cutoff lpf"
    },
    {
      "kind": "RPN",
      "operation": "fft"
    }
  ]
}
```

### `PUT /projects/{id}/pipeline/current-version`

Goes back to an older version, or forward again. No version is lost.

```json
{
  "version": 1
}
```

### `POST /projects/{id}/pipeline/runs`

Runs what is saved, in the background. Every field is optional: version is the one in use, data are stored signals, datasets and files for the stack, config has the names that the program uses, and stackSnapshot are values written here. batch calculates long data in parts; not every operation allows it. Follow the job with GET /jobs/{jobId}/events or by WebSocket; GET /jobs/{jobId}/result has the final stack. A member may run it, too, and what a SAVE step stores belongs to the one who runs it.

```json
{
  "config": {
    "cutoff": 0.2
  },
  "stackSnapshot": [
    {
      "type": "SIGNAL",
      "value": [
        0.0,
        0.7,
        1.0,
        0.7,
        0.0,
        -0.7,
        -1.0,
        -0.7
      ],
      "meta": {
        "sampleRate": 8000
      }
    }
  ]
}
```

### `POST /projects/{id}/pipeline/trace`

Needs the role ANALYST. The steps come from the body and are not saved, and a SAVE step or save stores nothing. If a step fails, the answer ends with it and its message. At most 60 seconds and as many values as one stack may hold; for more, save the pipeline and run it.

```json
{
  "steps": [
    {
      "kind": "RPN",
      "operation": "dup 2 movavg"
    },
    {
      "kind": "RPN",
      "operation": "swap window movavg"
    },
    {
      "kind": "RPN",
      "operation": "- last"
    }
  ],
  "config": {
    "window": 3
  },
  "stackSnapshot": [
    {
      "type": "SIGNAL",
      "value": [
        1,
        2,
        3,
        4,
        5,
        9
      ]
    }
  ]
}
```

### `GET /projects/{id}/pipeline/versions`

The newest first, with their steps; current marks the one in use.

Parámetros: `limit`, `offset`

## Plugins

More operations and import formats from a jar, without a restart. The code of a plugin can do everything the server can do: register only jars you trust.

| Llamada | Qué hace |
|---|---|
| `GET /admin/plugins` | List the plugins |
| `POST /admin/plugins` | Register a plugin |
| `DELETE /admin/plugins/{id}` | Delete a plugin |
| `POST /admin/plugins/{id}/disable` | Disable a plugin |
| `POST /admin/plugins/{id}/enable` | Enable a plugin |

### `POST /admin/plugins`

Needs the role ADMIN. First upload the jar with POST /files, then copy id and sha256 from its answer to fileId and sha256. Registering is your approval of exactly this jar; the server keeps a copy, so the uploaded file may be deleted. With enable=true it is also loaded at once; look at state. A newer version: DELETE the old one and register the new one.

```json
{
  "fileId": "1",
  "sha256": "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
  "enable": true
}
```

## Projects

Projects are private: the owner, the members and an ADMIN see them; only the owner and an ADMIN change them.

| Llamada | Qué hace |
|---|---|
| `GET /projects` | List my projects |
| `POST /projects` | Create a project |
| `GET /projects/{id}` | Get a project |
| `PUT /projects/{id}` | Change a project |
| `DELETE /projects/{id}` | Delete a project |
| `GET /projects/{id}/members` | List the members |
| `POST /projects/{id}/members` | Add a member |
| `DELETE /projects/{id}/members/{userId}` | Remove a member |

### `POST /projects`

You become its owner. Only name and description are read; the server sets the rest.

```json
{
  "name": "Audio filters",
  "description": "FFT and low-pass experiments with voice recordings"
}
```

### `PUT /projects/{id}`

Replaces name and description; without description the old one is removed. Owner and members stay.

```json
{
  "name": "Audio filters",
  "description": "Low-pass at 3.4 kHz works best for voice"
}
```

### `POST /projects/{id}/members`

The user then sees the project. Only userId is read. For the owner and an ADMIN.

```json
{
  "userId": 4
}
```

## RAG

Ask PegasusRAG about your documents. It is optional: without it, everything here answers 503 ENGINE_NOT_INSTALLED.

| Llamada | Qué hace |
|---|---|
| `POST /admin/pegasus/reload` | Start PegasusRAG again |
| `GET /rag/conversations` | List the conversations |
| `GET /rag/conversations/{sessionId}` | Look at one conversation |
| `DELETE /rag/conversations/{sessionId}` | Forget a conversation |
| `GET /rag/conversations/{sessionId}/messages` | Read its messages |
| `GET /rag/factory/catalog` | What a new use case can be made of |
| `POST /rag/factory/drafts` | Analyze documents before you publish them |
| `GET /rag/factory/publications` | The published use cases |
| `POST /rag/factory/publications` | Publish a draft |
| `POST /rag/factory/publications/{useCaseId}/cleanup` | Remove the data of a use case |
| `POST /rag/factory/publications/{useCaseId}/deactivation` | Take a use case out of service |
| `GET /rag/factory/publications/{useCaseId}/deletion` | What a deletion would remove |
| `GET /rag/factory/publications/{useCaseId}/script` | The script of a research report |
| `POST /rag/factory/publications/{useCaseId}/script` | Give a research report another script |
| `POST /rag/factory/publications/{useCaseId}/script/rollback` | Go back to the script before |
| `POST /rag/factory/recipes/check` | Check a recipe |
| `GET /rag/flows` | List the flows of PegasusRAG |
| `POST /rag/indexing` | Index files |
| `POST /rag/query` | Ask a question |
| `GET /rag/run-logs` | List the run logs |
| `GET /rag/run-logs/{id}` | Read a run log |
| `GET /rag/run-logs/{id}/analysis` | What a run log says |
| `GET /rag/run-logs/{id}/raw` | Read a run log as it is |
| `POST /rag/runs/{jobId}/export` | Save an answer for a pipeline |
| `POST /rag/scenarios/{name}/runs` | Run a technical scenario of PegasusRAG |
| `GET /rag/tools` | The small tools of PegasusRAG |
| `POST /rag/tools/{id}/runs` | Run a tool |
| `GET /rag/usecases` | List the use cases of PegasusRAG |

### `GET /rag/conversations/{sessionId}/messages`

Needs the role AUDITOR. The last ones, oldest first.

Parámetros: `limit`

### `POST /rag/factory/drafts`

PegasusRAG reads files of GET /files (txt, md, html or pdf) and says what is in them: sections, links and warnings. Nothing is published. Give fileIds, or files with a path each to keep their folders. Keep the draftId: PegasusRAG has no list of drafts.

```json
{
  "fileIds": [
    "7",
    "8"
  ]
}
```

### `POST /rag/factory/publications`

The documents of a draft become a use case: questions about them, a recipe of steps of the catalog, or a research report with scripts. You get a job; when it is COMPLETED, ask the use case with POST /rag/query. Scripts need Docker where the server runs.

```json
{
  "draftId": "b47110c9-5a0e-4f0c-9f0e-2d1c6a7b8e90",
  "useCaseId": "pump-manuals",
  "title": "Pump manuals",
  "target": "QDRANT",
  "exampleQuestion": "How often is the filter changed?"
}
```

### `POST /rag/factory/publications/{useCaseId}/deactivation`

Nobody can ask it any more. Its data stays until POST cleanup.

```json
{
  "confirm": "pump-manuals",
  "revision": "5d1f0c"
}
```

### `POST /rag/factory/publications/{useCaseId}/script`

PegasusRAG tries the script in Docker first. The one before is kept.

```json
{
  "revision": "9a3e71",
  "script": {
    "language": "python",
    "name": "groups.py",
    "source": "def execute(report):\n    return {'evidenceGroups': []}"
  }
}
```

### `POST /rag/factory/publications/{useCaseId}/script/rollback`

The script in use and the one before change places.

```json
{
  "revision": "9a3e71"
}
```

### `POST /rag/factory/recipes/check`

Says whether the steps fit together. Nothing is published and no script runs.

```json
{
  "recipe": [
    {
      "operationId": "document.qa:v1",
      "parameters": {}
    },
    {
      "operationId": "document.summarize-evidence:v1",
      "parameters": {}
    },
    {
      "operationId": "output.export-markdown:v1",
      "parameters": {}
    }
  ]
}
```

### `POST /rag/indexing`

Files of GET /files (txt, md, html or pdf) become a new use case of PegasusRAG: collection is its id. You get a job; when it is COMPLETED, ask the use case with POST /rag/query. PegasusRAG keeps the files in its MinIO. It cannot add files to a use case later.

```json
{
  "collection": "pump-manuals",
  "fileIds": [
    "7",
    "8"
  ],
  "options": {
    "title": "Pump manuals"
  }
}
```

### `POST /rag/query`

Waits for the answer. If it takes longer than two minutes you get a job instead; its result is at GET /jobs/{id}/result. The header Location always names the job.

```json
{
  "useCaseId": "doc-summary",
  "sessionId": "first-steps",
  "userInput": "The pump runs at 1500 rpm. The filter must be changed every 30 days. Wear gloves."
}
```

### `GET /rag/run-logs`

Needs the role AUDITOR. The newest first, without their lines.

Parámetros: `limit`

### `POST /rag/runs/{jobId}/export`

Makes a dataset or a file from the answer of a finished job, so a pipeline can LOAD it with the ref you get. A file takes every answer: JSON is all of it, CSV its sources. A dataset has only numbers: JSON if the answer itself is a table of numbers, CSV for the scores of the sources.

```json
{
  "format": "JSON",
  "target": "FILE",
  "name": "pump answer"
}
```

### `POST /rag/tools/{id}/runs`

For generate-midi-file, content is a list of chords. A file that a tool makes is also stored in /files: ref is its reference.

```json
{
  "parameters": {
    "fileName": "chords.mid",
    "content": "C | Am | F | G"
  }
}
```

## Scenarios

The program of a project with data and a configuration. Who sees the project sees its scenarios; without a project only you and an ADMIN do. Only its creator and an ADMIN change it.

| Llamada | Qué hace |
|---|---|
| `GET /scenarios` | List the scenarios |
| `POST /scenarios` | Create a scenario |
| `POST /scenarios/golden/runs` | Run the regression |
| `POST /scenarios/runs` | Run many scenarios |
| `GET /scenarios/{id}` | Get a scenario |
| `PUT /scenarios/{id}` | Change a scenario |
| `DELETE /scenarios/{id}` | Delete a scenario |
| `GET /scenarios/{id}/entities` | List the data |
| `POST /scenarios/{id}/entities` | Add data |
| `DELETE /scenarios/{id}/entities/{entityId}` | Remove data |
| `PUT /scenarios/{id}/golden` | Choose the reference run |
| `GET /scenarios/{id}/runs` | List the runs |
| `POST /scenarios/{id}/runs` | Run a scenario |
| `GET /scenarios/{id}/runs/{a}/compare/{b}` | Compare two runs |

### `GET /scenarios`

Yours and those of your projects, ordered by id; an ADMIN gets all.

Parámetros: `limit`, `offset`

### `POST /scenarios`

Only the name is needed; the rest can come later. Without pipelineVersion it keeps the version in use now. data is stored data of yours, or lent in the project; the last one lies on top of the stack, above stackSnapshot.

```json
{
  "name": "Short voice",
  "description": "Eight values at 8 kHz, for PUT /projects/{id}/pipeline with a low-pass",
  "config": {
    "cutoff": 0.2
  },
  "stackSnapshot": [
    {
      "type": "SIGNAL",
      "value": [
        0.0,
        0.7,
        1.0,
        0.7,
        0.0,
        -0.7,
        -1.0,
        -0.7
      ],
      "meta": {
        "sampleRate": 8000
      }
    }
  ]
}
```

### `POST /scenarios/golden/runs`

Runs all your scenarios with a reference run, in one job, and compares each result with it. The result of the job says passed, and for each scenario the comparison. A difference is no error: the job is COMPLETED. The body is optional: FIXED and 1e-9.

```json
{
  "revision": "LATEST",
  "tolerance": 0.001
}
```

### `POST /scenarios/runs`

1 to 500 in one job, one after the other. What cannot run is left out and named in skipped; a failure does not stop the others. Each scenario gets a run of its own.

```json
{
  "scenarioIds": [
    5,
    6,
    99
  ],
  "revision": "FIXED"
}
```

### `PUT /scenarios/{id}`

Replaces everything: what you leave out is removed, and the data list gets new ids. Without pipelineVersion it takes the version in use now.

```json
{
  "name": "Short voice",
  "description": "Eight values at 8 kHz",
  "projectId": 4,
  "config": {
    "cutoff": 0.3
  },
  "stackSnapshot": [
    {
      "type": "SIGNAL",
      "value": [
        0.0,
        0.7,
        1.0,
        0.7,
        0.0,
        -0.7,
        -1.0,
        -0.7
      ],
      "meta": {
        "sampleRate": 8000
      }
    }
  ]
}
```

### `POST /scenarios/{id}/entities`

It lies on top of the rest. ref is signal:, dataset: or file: with the id of stored data of yours, or lent in the project.

```json
{
  "ref": "signal:12",
  "role": "input"
}
```

### `PUT /scenarios/{id}/golden`

A completed run becomes the reference (golden) of its scenario. A regression compares with it. Who may change the scenario may do it.

```json
{
  "runId": 17
}
```

### `GET /scenarios/{id}/runs`

The history, the newest first: what ran (version, steps, configuration, data with fingerprints) and what came out. A run appears when its job starts.

Parámetros: `limit`, `offset`

### `POST /scenarios/{id}/runs`

In the background. FIXED, also without a body, runs the version that the scenario keeps; LATEST the one in use in the project. Follow the job with GET /jobs/{jobId}/events or by WebSocket; the result is in GET /scenarios/{id}/runs. Every member of the project may run it.

```json
{
  "revision": "FIXED"
}
```

### `GET /scenarios/{id}/runs/{a}/compare/{b}`

Type and value of the outputs, and the metrics. Two numbers are equal if they are not further apart than tolerance. changed names what was not the same before they ran: program, config or data.

Parámetros: `tolerance`

## Schedules

Jobs that start at certain times. cron has five fields: minute, hour, day of month, month, day of week (0 and 7 are Sunday), in the local time of the server. 0 8 * * * is every day at 08:00, 30 6 * * 1-5 is 06:30 from Monday to Friday. You see your own schedules, an ADMIN sees all.

| Llamada | Qué hace |
|---|---|
| `GET /schedules` | List my schedules |
| `POST /schedules` | Create a schedule |
| `GET /schedules/{id}` | Get a schedule |
| `PUT /schedules/{id}` | Change a schedule |
| `DELETE /schedules/{id}` | Delete a schedule |
| `POST /schedules/{id}/pause` | Pause a schedule |
| `POST /schedules/{id}/resume` | Resume a schedule |

### `POST /schedules`

It starts a new job each time, which belongs to you and carries the correlationId schedule-<id>; GET /jobs shows it. While the last job has not ended, no second one starts. What was due while the server was off is not made up for. ML_SCENARIO runs scenarios: one that was deleted or is not ready is left out, and the result of the job says so. SCENARIO_REGRESSION without scenarioIds runs all that have a reference run then.

```json
{
  "name": "Good morning",
  "cron": "0 8 * * *",
  "jobType": "TEST_ECHO",
  "payload": {
    "text": "Good morning"
  }
}
```

### `PUT /schedules/{id}`

Replaces name, cron, jobType, payload and enabled; without enabled it is active. A job that is already running goes on.

```json
{
  "name": "Good morning, weekdays",
  "cron": "30 6 * * 1-5",
  "jobType": "TEST_ECHO",
  "payload": {
    "text": "Good morning"
  },
  "enabled": true
}
```

## Server configuration

Settings of the server in the database (ADMIN). A change works at once, without a restart. Used so far: stackflow.cors.origins, the web pages that may call the API; stackflow.jobs.timeout.<job type>, the longest time of a background job, for example PT10M; and stackflow.jobs.retries.<job type>, how often it is tried again if an engine cannot be reached, 0 to 10. A value in a properties file or the environment wins over the one here.

| Llamada | Qué hace |
|---|---|
| `GET /admin/config` | List the entries |
| `PUT /admin/config/{key}` | Save an entry |
| `DELETE /admin/config/{key}` | Delete an entry |

### `PUT /admin/config/{key}`

Creates or replaces it. The key in the path and in the body must be the same. Secrets (names with password, secret, token or api-key) are refused: they belong in config/stackflow.local.properties.

```json
{
  "key": "stackflow.cors.origins",
  "value": "http://localhost:5173",
  "type": "STRING"
}
```

## Signal groups

Named groups of your signals, such as the channels of one recording.

| Llamada | Qué hace |
|---|---|
| `GET /signal-groups` | List my signal groups |
| `POST /signal-groups` | Create a signal group |
| `GET /signal-groups/{id}` | Get a signal group |
| `PUT /signal-groups/{id}` | Change a signal group |
| `DELETE /signal-groups/{id}` | Delete a signal group |
| `PUT /signal-groups/{id}/signals/{signalId}` | Add a signal to the group |
| `DELETE /signal-groups/{id}/signals/{signalId}` | Take a signal out of the group |

### `POST /signal-groups`

Only name and description are read; add the signals with PUT /signal-groups/{id}/signals/{signalId}.

```json
{
  "name": "stereo take 1",
  "description": "Left and right channel",
  "signalIds": []
}
```

### `PUT /signal-groups/{id}`

Replaces name and description; the signals stay.

```json
{
  "name": "stereo take 1",
  "description": "Left and right channel",
  "signalIds": []
}
```

## Signals

Stored signals: on the stack as signal:<id>. You see only your signals; an ADMIN sees all.

| Llamada | Qué hace |
|---|---|
| `GET /signals` | List my signals |
| `POST /signals` | Create a signal |
| `POST /signals/import` | Import a file as a signal |
| `GET /signals/{id}` | Get a signal |
| `PUT /signals/{id}` | Change a signal |
| `DELETE /signals/{id}` | Delete a signal |
| `GET /signals/{id}/data` | Read the values of a signal |

### `POST /signals`

Without values: they come from an import or from the stack (save). id, length and createdAt are ignored.

```json
{
  "name": "voice",
  "description": "First take, left channel",
  "unit": "V",
  "sampleRate": 44100.0,
  "meta": {
    "channel": 0
  }
}
```

### `POST /signals/import`

Upload the file first with POST /files, then give its fileId. Formats: WAV, CSV, JSON, HDF5 and IMAGE, and those of the plugins. A file of stackflow.data.importJobBytes (16 MiB) or more is imported by a DATA_IMPORT job: the answer is 202 with the job, whose result has the id.

```json
{
  "fileId": "1",
  "format": "WAV",
  "options": {
    "name": "voice",
    "channel": 0
  }
}
```

### `PUT /signals/{id}`

Replaces name, description, project, unit, sampleRate and meta; the values stay.

```json
{
  "name": "voice filtered",
  "description": "Low-pass at 3.4 kHz",
  "unit": "V",
  "sampleRate": 44100.0
}
```

### `GET /signals/{id}/data`

One page: offset is the first value, limit at most 100000 (default 10000).

Parámetros: `limit`, `offset`

## Stack

Calculations with MerLabCore in RPN: first the values, then the operation. a b + adds two signals, a 3 movavg smooths one. Either a whole expression at once, or step by step on a stack that stays in the memory of the server. The answers are numbers; the client draws them.

| Llamada | Qué hace |
|---|---|
| `POST /stack/evaluate` | Calculate an RPN expression |
| `POST /stack/sessions` | Create a stack session |
| `GET /stack/sessions/{id}` | Get a stack session |
| `DELETE /stack/sessions/{id}` | Delete a stack session |
| `POST /stack/sessions/{id}/apply` | Run an operation on the stack |
| `POST /stack/sessions/{id}/pop` | Take the top element away |
| `POST /stack/sessions/{id}/push` | Push elements |
| `GET /stack/sessions/{id}/snapshot` | Get the whole stack |

### `POST /stack/evaluate`

inputs lie on the stack at the beginning; variables are called by name. Between them: operations of MerLabCore, numbers, true, false, texts in quotes, and pad, which makes the next + fill up the shorter signal with zeros. plot does not draw: plots gives title and values. save stores a signal in the database; saved gives its reference. If the expression fails, nothing is stored.

```json
{
  "expression": "a b + mean",
  "variables": {
    "a": {
      "type": "SIGNAL",
      "value": [
        1,
        2,
        3,
        4
      ]
    },
    "b": {
      "type": "SIGNAL",
      "value": [
        10,
        20,
        30,
        40
      ]
    }
  }
}
```

### `POST /stack/sessions/{id}/apply`

It takes its arguments from the top and puts its result there. If it fails, the stack stays as it was.

```json
{
  "token": "movavg"
}
```

### `POST /stack/sessions/{id}/push`

The last one ends on top. All or none.

```json
{
  "elements": [
    {
      "type": "SIGNAL",
      "value": [
        101.2,
        101.9,
        103.4,
        102.8,
        104.1,
        105.0,
        104.2,
        106.3
      ]
    },
    {
      "type": "SCALAR",
      "value": 3
    }
  ]
}
```

## Streams

Data that keeps coming, cut into windows; each window runs the pipeline of a project. Who sees the project sees its streams. Only its creator and an ADMIN change, start, stop and feed one.

| Llamada | Qué hace |
|---|---|
| `GET /streams` | List the streams |
| `POST /streams` | Create a stream |
| `GET /streams/{id}` | Get a stream |
| `PUT /streams/{id}` | Change a stream |
| `DELETE /streams/{id}` | Delete a stream |
| `POST /streams/{id}/events` | Send points to a stream |
| `GET /streams/{id}/results` | List the results of a stream |
| `POST /streams/{id}/start` | Start a stream |
| `POST /streams/{id}/stop` | Stop a stream |

### `GET /streams`

Yours and those of your projects, ordered by id; an ADMIN gets all.

Parámetros: `limit`, `offset`

### `POST /streams`

The project needs a saved pipeline; without pipelineVersion the stream keeps the version in use now. A point with several values puts one signal for each on the stack; the last one lies on top. The stream does nothing before POST /streams/{id}/start. With the sourceType FILE, KRAKEN or BINANCE the points come by themselves: source has a fileId from GET /files and the columns in values, or a symbol such as EUR/USD. Kraken and Binance are public and need no account; the server only reads prices.

```json
{
  "name": "EURUSD close",
  "description": "The next 5 prices after every 60 candles",
  "sourceType": "REST",
  "window": {
    "type": "SLIDING",
    "unit": "COUNT",
    "size": 60,
    "slide": 1
  },
  "projectId": 4,
  "config": {
    "window": 5,
    "horizon": 5
  },
  "retentionDays": 7
}
```

### `PUT /streams/{id}`

Replaces everything; only while it does not run. Without pipelineVersion it takes the version in use now. The results stay.

```json
{
  "name": "EURUSD close",
  "description": "The next 10 prices after every 120 candles",
  "sourceType": "REST",
  "window": {
    "type": "SLIDING",
    "unit": "COUNT",
    "size": 120,
    "slide": 1
  },
  "projectId": 4,
  "config": {
    "window": 5,
    "horizon": 10
  },
  "retentionDays": 30
}
```

### `POST /streams/{id}/events`

Only for a running stream with sourceType REST; an API key works, too. The points are taken in this order, all or none, and the answer comes at once: look for the results in GET /streams/{id}/results. If they come faster than the server calculates, the oldest ones are lost (droppedPoints).

```json
{
  "points": [
    {
      "values": [
        1.0841
      ]
    },
    {
      "values": [
        1.0843
      ]
    },
    {
      "values": [
        1.0842
      ]
    },
    {
      "values": [
        1.0846
      ]
    },
    {
      "values": [
        1.0848
      ]
    },
    {
      "values": [
        1.0847
      ]
    }
  ]
}
```

### `GET /streams/{id}/results`

One for each window, the newest first. A window that has failed has an error instead of outputs. They are kept for retentionDays.

Parámetros: `limit`, `offset`

## Use cases

Applications of MerLabCore that solve a problem with projects, scenarios and operations of their own. Their steps run one after the other. A use case is personal: only you and an ADMIN see and run it.

| Llamada | Qué hace |
|---|---|
| `GET /usecases` | List my use cases |
| `POST /usecases` | Create a use case |
| `GET /usecases/{id}` | Get a use case |
| `PUT /usecases/{id}` | Change a use case |
| `DELETE /usecases/{id}` | Delete a use case |
| `GET /usecases/{id}/runs` | List the runs of a use case |
| `POST /usecases/{id}/runs` | Run a use case |
| `GET /usecases/{id}/runs/{runId}` | Get a run of a use case |

### `POST /usecases`

steps is what runs, in this order. A step uses the results of earlier steps by their name, in input. Its kind is SCENARIO (with its own data, so without input), PROJECT, RPN, ALGORITHM, SAVE or COMPARE (two results). config has named values for the steps that are no scenario. Without steps it is a draft. references and operations are notes and never run. The ids come from GET /projects and GET /scenarios.

```json
{
  "name": "How much does normalizing change",
  "description": "A sine wave, normalized, and what changed",
  "config": {
    "window": 3
  },
  "steps": [
    {
      "name": "wave",
      "kind": "RPN",
      "operation": "8 1 1 0 0 gsinall"
    },
    {
      "name": "smooth",
      "kind": "RPN",
      "input": [
        "wave"
      ],
      "operation": "window movavg"
    },
    {
      "name": "normalized",
      "kind": "RPN",
      "input": [
        "smooth"
      ],
      "operation": "norm"
    },
    {
      "name": "changed",
      "kind": "COMPARE",
      "input": [
        "smooth",
        "normalized"
      ],
      "params": {
        "tolerance": 0.001
      }
    }
  ],
  "output": "normalized"
}
```

### `PUT /usecases/{id}`

Replaces everything, also the steps. What was already there may stay, also if their project or scenario is gone.

```json
{
  "name": "EURUSD analysis",
  "description": "Compares three markets with the same program",
  "references": [
    {
      "type": "PROJECT",
      "id": 4,
      "role": "indicators"
    },
    {
      "type": "SCENARIO",
      "id": 6,
      "role": "calm market"
    },
    {
      "type": "SCENARIO",
      "id": 7,
      "role": "market after news"
    }
  ],
  "operations": [
    {
      "name": "Compare results",
      "params": {
        "tolerance": 0.01
      }
    }
  ]
}
```

### `GET /usecases/{id}/runs`

The newest first, with the state of every step. The outputs of the steps are only in GET /usecases/{id}/runs/{runId}. A run appears when its job starts.

Parámetros: `limit`, `offset`

## Users

Users and their roles (ADMIN). Passwords are stored only as BCrypt hashes and never returned.

| Llamada | Qué hace |
|---|---|
| `GET /users` | List all users |
| `POST /users` | Create a user |
| `GET /users/{id}` | Read one user |
| `PUT /users/{id}` | Change e-mail or password |
| `DELETE /users/{id}` | Delete a user |
| `PUT /users/{id}/roles` | Replace the roles of a user |

### `POST /users`

Name and e-mail must be free. Without roles the user gets VIEWER. The password needs at least 10 characters and is stored as a BCrypt hash.

```json
{
  "username": "grace",
  "email": "grace.hopper@merlab.local",
  "password": "C0bol-Compiler-1959",
  "roles": [
    "ANALYST"
  ]
}
```

### `PUT /users/{id}`

A field left out is not changed. The name never changes; roles change with PUT /users/{id}/roles. A new password ends all sessions of this user, also your own; for yours there is PUT /users/me/password.

```json
{
  "email": "grace@navy.merlab.local"
}
```

### `PUT /users/{id}/roles`

The body is the complete new set of roles (VIEWER, ANALYST, AUDITOR, ADMIN).

```json
{
  "roles": [
    "ANALYST",
    "AUDITOR"
  ]
}
```

## Workspaces

Which object you have open and how your screen looks; never data or results. A workspace is personal: only you and an ADMIN see it.

| Llamada | Qué hace |
|---|---|
| `GET /workspaces` | List my workspaces |
| `POST /workspaces` | Create a workspace |
| `GET /workspaces/{id}` | Get a workspace |
| `PUT /workspaces/{id}` | Change a workspace |
| `DELETE /workspaces/{id}` | Delete a workspace |

### `POST /workspaces`

objectId is the id of a project, a scenario or a use case that you see, from GET /projects, GET /scenarios or GET /usecases; several workspaces may open the same one. uiState is free JSON of the web page, at most 256 KiB; the server only keeps it.

```json
{
  "name": "Audio development",
  "objectType": "PROJECT",
  "objectId": 4,
  "uiState": {
    "layout": "Full editor",
    "selectedNode": 2,
    "zoom": 1.25,
    "panels": {
      "stack": true,
      "console": false
    }
  }
}
```

### `PUT /workspaces/{id}`

Replaces name, object and uiState; without uiState the old one is removed. If the object is gone, the workspace can still be changed while it keeps that object.

```json
{
  "name": "Audio development",
  "objectType": "PROJECT",
  "objectId": 4,
  "uiState": {
    "layout": "Results",
    "selectedNode": 0,
    "zoom": 1.0,
    "panels": {
      "stack": true,
      "console": true
    }
  }
}
```
