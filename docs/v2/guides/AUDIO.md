# Audio con StackFlow

De una voz en WAV a su espectro, en seis pasos. Los archivos ya están preparados en [docs/v2/examples](../examples):

| Archivo | Qué es |
|---|---|
| `voice.wav` | una vocal «a» artificial: 8192 valores, 8000 por segundo (un segundo, más o menos) |
| `audio-spectrum.json` | el pipeline: `norm` → `cutoff lpf` → guardar la voz limpia → `fft` |

```mermaid
flowchart LR
    A[voice.wav] -->|POST /files| B[file]
    B -->|POST /signals/import| C[signal]
    C --> D[norm]
    D --> E[cutoff lpf]
    E --> F[SAVE clean voice]
    F --> G[fft]
    G --> H[spectrum in the job result]
```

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

**2. Subir el WAV.** La respuesta trae el `id` del archivo.

```bat
curl -s -X POST %API%/files -H "Authorization: Bearer %TOKEN%" -F "file=@docs/v2/examples/voice.wav;type=audio/wav"
set FILE=1
```

**3. Convertirlo en una señal.** La respuesta trae el `id` de la señal, con `"length":8192` y `"sampleRate":8000.0`.

```bat
curl -s -X POST %API%/signals/import -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"fileId\":\"%FILE%\",\"format\":\"WAV\",\"options\":{\"name\":\"voice\"}}"
set SIGNAL=1
```

**4. Crear un proyecto y guardar el pipeline.** El pipeline vive dentro de un proyecto.

```bat
curl -s -X POST %API%/projects -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"name\":\"audio\"}"
set PROJECT=1
curl -s -X PUT %API%/projects/%PROJECT%/pipeline -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d @docs/v2/examples/audio-spectrum.json
```

**5. Ejecutarlo.** La respuesta trae un `jobId`.

```bat
curl -s -X POST %API%/projects/%PROJECT%/pipeline/runs -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"data\":[{\"ref\":\"signal:%SIGNAL%\",\"role\":\"input\"}],\"config\":{\"cutoff\":0.5}}"
set JOB=pega-aqui-el-jobId
```

**6. Descargar el espectro** en `spectrum.json`. Si responde 409, el trabajo aún no ha terminado: repite la orden.

```bat
curl -s -o spectrum.json %API%/jobs/%JOB%/result -H "Authorization: Bearer %TOKEN%"
```

## Cómo leer el resultado

- `result.outputs[0].value` es el espectro: 8192 parejas `[real, imaginario]`.
- `result.saved[0]` es la voz limpia, por ejemplo `signal:2`. Se lee con `GET /signals/2/data`.
- La posición `k` es la frecuencia `k · 8000 / 8192` Hz. Solo interesa la primera mitad; la segunda es su espejo.
- La fuerza de cada frecuencia es `raíz(real² + imaginario²)`. Hoy la calcula quien lee el resultado, por ejemplo el frontend.
- La posición 0 es siempre muy grande, porque `norm` lleva la voz a valores de 0 a 1. No cuenta como frecuencia.
- En `voice.wav` la más fuerte está en la posición 768: **750 Hz**, típica de la «a». La voz tiene 125 Hz (posición 128).

## Con tu propia voz

- **La longitud debe ser 2, 4, 8, … 4096, 8192…** valores: `fft` no acepta otra. MerLabCore todavía no puede cortar ni rellenar una señal, así que el WAV se corta antes. Esta orden de `ffmpeg` toma el primer segundo y, si la voz es más corta, la rellena con silencio:

  ```bat
  ffmpeg -i mi-voz.wav -ac 1 -ar 8000 -af "aresample=8000,apad,atrim=end_sample=8192" -c:a pcm_s16le mi-voz-8192.wav
  ```

- Con más de 10 000 valores el espectro no cabe en la respuesta. Usa como mucho 8192.
- `cutoff` va de 0 a 1 y no son Hz. Cuanto más pequeño, más se quitan los agudos. Para una frecuencia `f`: `1 - exp(-2π · f / 8000)`, aproximadamente.

## Con Postman o Swagger

Son las mismas seis peticiones. En Postman: **Authorization → Bearer Token** con el token del paso 1, y en el paso 2 **Body → form-data** con una clave `file` de tipo *File*. En Swagger (`http://localhost:8090/stackflow/q/swagger-ui`) basta con entrar en la caja de arriba; el token se pone solo.

## Lo que falta

La magnitud, la búsqueda de picos y el ajuste de la longitud no existen todavía en MerLabCore. Cuando existan, se añaden al pipeline y el espectro se podrá guardar. La lista está en [ACOMODO_MERLABCORE.md](../design/ACOMODO_MERLABCORE.md), sección 11.
