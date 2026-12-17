# Trading con StackFlow

De velas en un CSV a una predicción de los precios siguientes. **Solo calcula:** no compra, no vende y no se conecta a ningún bróker. Las velas son inventadas y el resultado no es un consejo para invertir.

Los archivos ya están preparados en [docs/v2/examples](../examples):

| Archivo | Qué es |
|---|---|
| `eurusd-h1.csv` | 240 velas de una hora, inventadas: `time, open, high, low, close, volume` |
| `trading-ma-ml.json` | el pipeline: media móvil → ARIMA → los valores siguientes |

```mermaid
flowchart LR
    A[eurusd-h1.csv] -->|POST /files| B[file]
    B -->|POST /datasets/import| C[candles]
    B -->|POST /signals/import| D[close prices]
    D --> E[window movavg]
    E --> F[Arima110Processor]
    F --> G[next values]
    G --> H[scenario with a reference run]
```

## Precios reales de Dukascopy

`merlab-trading` entra en la cuenta **demo**, toma el precio de EUR/USD al final de cada minuto (la mitad entre compra y venta) y lo envía al REST. **No envía órdenes.**

```mermaid
flowchart LR
    A[Dukascopy demo] --> B[merlab-trading<br/>PriceFeedMain]
    B -->|POST /streams/76/events| C[stream, last 20 prices]
    C --> D[mean 5 minus mean 20]
    D --> E[alert REVIEW]
```

1. **Clave, solo la primera vez.** En Swagger, `POST /api-keys` con `{"name":"merlab-trading"}`. Copia `secret`: solo se ve una vez.
2. Pégala en `C:\merLab\projects\merlab-trading\config\stackflow.local.properties`, detrás de `stackflow.apiKey=`. El archivo no va a git.
3. En Swagger, `POST /streams/76/start`.
4. En Eclipse, `PriceFeedMain` → botón derecho → **Run As → Java Application**. Sale un precio por minuto.
5. Después de 20 minutos, `GET /streams/76/results`. El valor es la media de 5 minutos menos la de 20. El aviso está en `GET /alerts`.
6. Para terminar: cuadrado rojo en Eclipse y `POST /streams/76/stop`.

| Pasa esto | Qué hace |
|---|---|
| El REST está apagado o el stream parado | guarda hasta 120 precios y los envía después, en orden |
| Se corta internet | vuelve a conectar solo |
| La clave no vale | se para y lo dice |
| Se corta justo al enviar | ese precio se pierde; repetirlo podría contarlo dos veces |

Si tras un corte los precios siguen, faltan esos minutos: la media se hace con los últimos 20 precios que llegaron. El aviso sale **en el momento del cruce**: una regla avisa hacia arriba (`CROSS_UP`) y otra hacia abajo (`CROSS_DOWN`). Si el precio casi no se mueve, pueden salir varios seguidos. Es para mirar, no un consejo.

## Antes de empezar

- El servidor está en marcha (`http://localhost:8090/stackflow`).
- Abre **cmd** en la carpeta del repositorio (`cd C:\merLab\projects\StackFlowServer\stackflow`).
- Tu usuario tiene el rol `ANALYST` o `ADMIN`.

Cada respuesta trae un `id`. Escríbelo en el `set` del paso siguiente. Los números de abajo son ejemplos.

## Los pasos

**1. Entrar.** Escribe tu usuario y tu contraseña en lugar de `USUARIO` y `CLAVE`. Copia el `token` de la respuesta.

```bat
set API=http://localhost:8090/stackflow/api/v1
curl -s -X POST %API%/auth/login -H "Content-Type: application/json" -d "{\"username\":\"USUARIO\",\"password\":\"CLAVE\"}"
set TOKEN=pega-aqui-el-token
```

**2. Subir el CSV.** La respuesta trae el `id` del archivo.

```bat
curl -s -X POST %API%/files -H "Authorization: Bearer %TOKEN%" -F "file=@docs/v2/examples/eurusd-h1.csv;type=text/csv"
set FILE=1
```

**3. Importar las velas completas** como dataset, con `"rows":240`. Sirven para dibujarlas; el cálculo usa solo el cierre.

```bat
curl -s -X POST %API%/datasets/import -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"fileId\":\"%FILE%\",\"format\":\"OHLCV_CSV\",\"options\":{\"name\":\"EURUSD H1\"}}"
```

**4. Importar los precios de cierre** como señal, con `"length":240`.

```bat
curl -s -X POST %API%/signals/import -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"fileId\":\"%FILE%\",\"format\":\"CSV\",\"options\":{\"name\":\"EURUSD close\",\"columns\":[\"close\"]}}"
set SIGNAL=1
```

**5. Crear un proyecto y guardar el pipeline.**

```bat
curl -s -X POST %API%/projects -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"name\":\"trading\"}"
set PROJECT=1
curl -s -X PUT %API%/projects/%PROJECT%/pipeline -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d @docs/v2/examples/trading-ma-ml.json
```

**6. Crear un escenario:** el pipeline con estos precios y esta configuración.

```bat
curl -s -X POST %API%/scenarios -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"name\":\"EURUSD next hours\",\"projectId\":%PROJECT%,\"data\":[{\"ref\":\"signal:%SIGNAL%\",\"role\":\"input\"}],\"config\":{\"window\":5,\"horizon\":5}}"
set SCENARIO=1
```

**7. Ejecutarlo y ver el resultado.** En la segunda respuesta, `outputs` trae los cinco valores siguientes: 1.08913, 1.08924, 1.08933, 1.08941 y 1.08947. Si `status` es `RUNNING`, repite la segunda orden. El `id` de `items` es el de la ejecución.

```bat
curl -s -X POST %API%/scenarios/%SCENARIO%/runs -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{}"
curl -s "%API%/scenarios/%SCENARIO%/runs" -H "Authorization: Bearer %TOKEN%"
set RUN=1
```

**8. Guardar esa ejecución como referencia.** Desde ahora, `POST /scenarios/golden/runs` calcula otra vez todos tus escenarios con referencia. La respuesta trae un `jobId`, y en su resultado `"passed":true` significa que todos dan lo mismo.

```bat
curl -s -X PUT %API%/scenarios/%SCENARIO%/golden -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"runId\":%RUN%}"
curl -s -X POST %API%/scenarios/golden/runs -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{}"
set JOB=pega-aqui-el-jobId
curl -s %API%/jobs/%JOB%/result -H "Authorization: Bearer %TOKEN%"
```

## Cómo leer el resultado

- Los valores siguen la **media móvil**, no el precio de cada vela. La media va un poco por detrás del precio.
- `window` es cuántas velas entran en la media; `horizon`, cuántos valores se calculan hacia adelante.
- `metrics` trae lo que el modelo aprendió: `autoregressiveCoefficient` cerca de 1 significa que un movimiento suele continuar.
- ARIMA(1,1,0) es un modelo sencillo. Sirve para probar el camino completo, no para decidir una operación.

## Otros indicadores

| Indicador | Cómo se calcula hoy |
|---|---|
| EMA de 12 | `0.153846 lpf` (el factor es `2 / (12 + 1)`) |
| Dos medias | `dup 5 movavg swap 20 movavg -`: por encima de 0, la rápida va por encima de la lenta |
| MACD (12, 26) | `dup 0.153846 lpf swap 0.074074 lpf -` |
| MACD, histograma (9) | lo anterior y después `dup 0.2 lpf -` |
| RSI (14), de 0 a 100 | `deriv dup 14 movavg swap abs 14 movavg 1e-12 + / 50 * 50 +` |
| Bollinger, banda de arriba (20, 2) | `dup 20 movavg dup rot dup * 20 movavg swap dup * - sqrt 2 * +` |
| Bollinger, banda de abajo | lo mismo con `-` al final |
| Cambio en 10 velas | `dup 10 shift -` |
| Cuánto se mueve de media | `deriv abs 14 movavg` |
| ARIMA menos el precio | `dup`, el paso ARIMA, y `last swap last -`: por encima de 0, espera una subida |

Van tal cual en un paso `RPN` de un proyecto, también para un stream. Comprobados el 17.12.2026 con precios grabados de Dukascopy contra una cuenta hecha aparte. El `1e-12` evita dividir por cero si el precio no se mueve. La ventana del stream debe tener más valores que la media más larga.

| Operación | Qué hace |
|---|---|
| `dup` | copia lo de arriba |
| `swap` | cambia el orden de los dos de arriba |
| `over` | copia el segundo arriba |
| `rot` | sube el tercero arriba |
| `drop` | quita lo de arriba |
| `abs`, `sqrt` | quita el signo, raíz cuadrada |
| `10 shift` | el valor de hace 10 lugares |
| `last` | el último valor, como número |

La lista completa está en [ACOMODO_MERLABCORE.md](../design/ACOMODO_MERLABCORE.md), sección 12.

## Con tus propias velas

El CSV necesita las columnas `time, open, high, low, close`; `volume` es opcional. `time` puede ser ISO-8601, `yyyy-MM-dd HH:mm:ss`, una fecha, o segundos o milisegundos desde 1970. Si la columna del tiempo tiene otro nombre, añade `"timeColumn":"…"` a `options` en el paso 3.

## Con Postman o Swagger

Son las mismas peticiones. En Postman: **Authorization → Bearer Token**, y en el paso 2 **Body → form-data** con una clave `file` de tipo *File*. En Swagger (`http://localhost:8090/stackflow/q/swagger-ui`) basta con entrar en la caja de arriba; el token se pone solo.
