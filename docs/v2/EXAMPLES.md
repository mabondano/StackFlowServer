# Ejemplos guardados en la base de datos (M4)

Están en `stackflowdb` y todos se ejecutaron el 17.12.2026. Se ven al entrar en Swagger como `admin`. No los borres si quieres usarlos con FlowScope. Desde el 21.12.2026 sus nombres y descripciones están en inglés (`Example: …`); los números son los mismos.

Los streams están parados y el horario está apagado: nada trabaja solo. Los precios de Kraken y Binance son reales, pero el servidor **solo calcula**; nunca compra ni vende.

## Verlos

| Ejemplo | Dónde | Qué es |
|---|---|---|
| Trading, media de precios | `GET /projects/280/pipeline` | una media móvil; `window` dice cuántas horas |
| Media rápida (10 horas) | `GET /scenarios/20` | las velas de `eurusd-h1.csv` con la media de 10 |
| Media lenta (50 horas) | `GET /scenarios/21` | lo mismo con la media de 50 |
| Rápida menos lenta | `GET /usecases/31` | usa los dos escenarios y los resta |
| Audio, limpiar una voz | `GET /projects/281/pipeline` | filtra `voice.wav`, guarda la voz limpia y calcula su espectro |
| Voz limpia y su espectro | `GET /scenarios/22` | ese proyecto con su archivo de voz |
| Precios en vivo | `GET /projects/278/pipeline` | el cálculo de los dos streams en vivo: un precio medio |
| EUR/USD de Kraken | `GET /streams/7` | un precio medio cada 10 segundos |
| Bitcoin de Binance | `GET /streams/8` | la media de cada 20 precios |
| Mercado simulado | `GET /projects/279/pipeline`, `GET /streams/9` | lee el CSV como si fuera en vivo y predice 5 valores (ARIMA) |
| Dos medias con Dukascopy | `GET /projects/545/pipeline`, `GET /streams/76`, `GET /alert-rules/40`, `GET /alert-rules/44` | precios de la cuenta demo: media de 5 minutos menos media de 20, con aviso `REVIEW` en cada cruce, hacia arriba (40) y hacia abajo (44) ([guía](guides/TRADING.md)) |
| Programas Merlynix | `GET /merlynix/programs` | `two_means` (1), `indicators` (2), `rsi_alert` (3), `best_mean` (4) y `forecast` (5) ([guía](guides/MERLYNIX.md)) |
| Operaciones propias | `GET /operations?source=MERLYNIX` | `indicators.rsi`, `.spread`, `.upper` y `.lower` |
| Merlynix en un proyecto | `GET /projects/569/pipeline`, `GET /scenarios/80` | un solo paso, el programa `two_means`, con 240 horas de EUR/USD |
| Merlynix en vivo | `GET /streams/82` | EUR/USD de Kraken: avisa en `GET /alerts` cuando la media de 5 precios cruza la de 20 |
| EUR/USD por encima de 1.07 | `GET /alert-rules/3` | avisa cuando el stream 7 pasa de ese precio |
| Poca memoria en el servidor | `GET /alert-rules/29` | avisa si la memoria pasa del 90 % |
| Comparar cada mañana | `GET /schedules/96` | repite los escenarios a las 7:00 y los compara con su referencia; apagado |
| Trading y audio | `GET /workspaces/16` y `/17` | lo que FlowScope abre: el caso de uso 31 y el proyecto 281 |
| Tipo de flor | `GET /models/4` | un modelo ya entrenado |
| Manuales de dos bombas | caso `ejemplo-manuales-bomba` en `GET /rag/usecases` | dos manuales para preguntar con Pegasus; necesita el Mac mini |

## Probarlos

| Quiero | Llamada | Qué sale |
|---|---|---|
| Ejecutar un escenario | `POST /scenarios/20/runs` con `{"revision":"LATEST"}` | 202; el resultado, en `GET /scenarios/20/runs` |
| Ejecutar el caso de uso | `POST /usecases/31/runs` con `{}` | 202; el resultado, en `GET /usecases/31/runs` |
| Ver si algo cambió | `POST /scenarios/golden/runs` con `{"revision":"LATEST","tolerance":0.001}` | 202; el job termina con `passed: true` |
| Ejecutar un programa | `POST /merlynix/run` con `{"programId":3,"inputs":[{"type":"SIGNAL","ref":"signal:467"}]}` | el RSI, 65.9, y su estado: 0 |
| Usar una operación propia | `POST /stack/evaluate` con `{"expression":"price 14 indicators.rsi last","variables":{"price":{"type":"SIGNAL","ref":"signal:467"}}}` | 65.9 |
| Precios reales | `POST /streams/7/start`, esperar 20 segundos, `GET /streams/7/results`, y al final `POST /streams/7/stop` | un precio medio cada 10 segundos |
| Preguntar al modelo | `POST /models/4/predict` con el ejemplo de Swagger | el tipo de cada flor: `0` y `2` |
| Preguntar a los manuales | `POST /rag/query` con `{"useCaseId":"ejemplo-manuales-bomba","sessionId":"1","userInput":"¿Cada cuántos días se cambia el filtro de la bomba B?"}` | una respuesta del Mac mini |

El EUR/USD solo se mueve de lunes a viernes; Bitcoin, siempre.

**Manuales de bombas:** el 17.12.2026 el modelo pequeño del Mac mini (`llama3.2:3b`) contestó que no hay bastante información, aunque el texto correcto está guardado. Depende del modelo.
