# Cuánto aguanta el servidor (M1.3)

Medido el 17.12.2026 con [perf/load.py](../../perf/load.py), el servidor empaquetado con los dos motores y MariaDB en el mismo PC: Ryzen 7 PRO 7730U, 16 hilos, 31 GB. Una sola medición: en otro ordenador, o con el PC ocupado, los números cambian.

## Lo medido

**Peticiones** (`POST /stack/evaluate`, media móvil):

| Usuarios a la vez | Peticiones por segundo | Mitad de las respuestas antes de | 95 % antes de | Errores |
|---|---|---|---|---|
| 1 | 100 | 9 ms | 15 ms | 0 |
| 8 | 322 | 24 ms | 35 ms | 0 |
| 32 | 379 | 80 ms | 129 ms | 0 |
| 100 | 368 | 183 ms | 433 ms | 0 |

Desde unos 30 usuarios ya no va más rápido; solo se espera más.

**Jobs pequeños:**

| Jobs enviados a la vez | Todos terminados en | Fallidos |
|---|---|---|
| 10 | 1,0 s | 0 |
| 100 | 4,9 s | 0 |
| 500 | 21,6 s | 0 |

Son unos 23 jobs por segundo.

**Una señal de 1.000.000 de valores por partes** (`batch`):

| Valores por parte | Partes a la vez | Tiempo |
|---|---|---|
| 10.000 | 1 | 1,7 s |
| 10.000 | 4 | 1,1 s |
| 100.000 | 1 | 1,1 s |
| 100.000 | 4 | 1,2 s |
| 100.000 | 8 | 0,8 s |

Con una operación tan rápida casi todo es leer y guardar, y más partes a la vez ayudan poco.

**Stack:** 256 señales de 1000 valores en 0,3 s. La número 257 da 409.

**Un stream:** guarda unas **90 ventanas por segundo**, con cualquier tamaño de paso. Varios a la vez no se midieron. Los puntos entran mucho más rápido (más de 30.000 por segundo).

**Memoria:** el máximo visto fue 1,1 GB.

## Recomendado

| Para | Valor |
|---|---|
| Usuarios a la vez | hasta 30 |
| Partes (`batch`) | 100.000 valores por parte; partes a la vez, 4 |
| Stream con precios rápidos | un paso que dé menos de 90 ventanas por segundo. Con 1000 precios por segundo, `slide` 20 o más |
| Memoria de Java | 4 GB: `java -Xmx4g -jar …` |

Si un stream recibe más de lo que puede calcular, esperan hasta 50.000 puntos. Después se pierden los más viejos y se cuentan en `droppedPoints`.

## Límites fijos

| Qué | Límite | Si se pasa |
|---|---|---|
| Archivo subido | 100 MiB | 400; desde 101 MB, 413 |
| Valores a la vez en un cálculo | 1.000.000 | un error que lo dice |
| Expresión del stack | 4000 caracteres | 400 |
| Elementos en un stack | 256 | 409 |
| Sesiones de stack por usuario | 10 | 409 |
| Puntos en un envío a un stream | 10.000 | 400 |
| Partes de un `batch` | 10.000; a la vez, 16 | 400 |
| Datos cargados enteros en memoria | 256 MiB | se leen por páginas |

El número de elementos y de sesiones, el tamaño del archivo y la memoria se cambian en la configuración (ver `config/stackflow.local.properties.example`).

## Repetir la medición

Con el servidor en marcha y un token de ADMIN de `POST /auth/login`. Crea sus propios datos y los borra.

```bat
set STACKFLOW_TOKEN=el_token
python perf\load.py localhost:8090
```
