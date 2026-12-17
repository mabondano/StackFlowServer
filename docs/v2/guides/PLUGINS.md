# Plugins: operaciones y formatos propios

Un plugin es un jar que añade al servidor operaciones para el stack o formatos de importación, sin reiniciarlo y sin tocar su código.

**Cuidado:** el código de un plugin puede hacer todo lo que puede hacer el servidor. Registra solo jars tuyos o de alguien de confianza. Por eso todo esto necesita un usuario ADMIN.

## Probar el ejemplo

El ejemplo se compila con el servidor. Su jar está en `stackflow-plugin-example\target\stackflow-plugin-example-2.0.0-SNAPSHOT.jar`.

En Swagger:

1. `POST /files` con ese jar. De la respuesta, copia `id` y `sha256`.
2. `POST /admin/plugins` con esos dos valores en `fileId` y `sha256`, y `enable` en `true`. La respuesta tiene que decir `"state":"ENABLED"`.
3. `POST /stack/evaluate` con `{"expression":"a 2 ex.above","variables":{"a":{"type":"SIGNAL","value":[1,3,5]}}}`. Da `2`: hay dos valores por encima de 2.

El ejemplo añade:

| Nombre | Qué hace |
|---|---|
| `ex.above` | cuenta los valores de una señal que pasan de un límite |
| `ex.peak` | el valor más grande; llama a `max` de MerLabCore |
| `LINES` | formato de `POST /signals/import`: un número por línea; la opción `skip` salta las primeras líneas |

## Llamadas

| Llamada | Qué hace |
|---|---|
| `GET /admin/plugins` | la lista, con el estado y lo que añade cada uno |
| `POST /admin/plugins` | registra un jar: es tu aprobación de exactamente ese archivo |
| `POST /admin/plugins/{id}/enable` | lo carga, ahora y en cada arranque |
| `POST /admin/plugins/{id}/disable` | lo quita en el momento |
| `DELETE /admin/plugins/{id}` | lo olvida y borra su copia del jar |

Estados: `REGISTERED` (aprobado, nunca cargado), `ENABLED`, `DISABLED` y `FAILED`. Con `FAILED`, `message` dice el motivo. Un plugin que falla no impide que el servidor arranque.

Para cambiar de versión: `DELETE` del viejo y registrar el nuevo.

## Escribir uno

Copia el módulo `stackflow-plugin-example`. Lo importante:

- La única dependencia es `stackflow-plugin-api`, con scope `provided`.
- La clase principal implementa `OperationPlugin`, `ImporterPlugin` o las dos, y tiene un constructor sin parámetros.
- El manifiesto del jar lleva cuatro líneas: `Stackflow-Plugin-Name`, `Stackflow-Plugin-Version`, `Stackflow-Plugin-Class` y `Stackflow-Plugin-Kinds` (`OPERATION`, `IMPORTER` o las dos).
- Los nombres de las operaciones llevan un prefijo tuyo (`ex.`). Un plugin no puede cambiar una operación ni un formato que ya existe.
- Los formatos van en mayúsculas.
- Si los datos no sirven, lanza `IllegalArgumentException` con un mensaje claro: es lo que ve el usuario, con un 400. Cualquier otro error sale como 422.
- Una operación recibe valores, no referencias. Puede llegar desde varios hilos a la vez.
- `context.apply("max", señal)` calcula con MerLabCore.
- Si necesita una librería, tiene que ir dentro de su jar. Las del servidor no se ven.

Las operaciones funcionan en `/stack`, en `/operations/{token}/execute`, en los pipelines, los escenarios y los use cases. Un pipeline que usa una operación falla mientras su plugin esté desactivado.

## Dónde se guardan

Los jars se copian a `stackflow.plugins.dir` (por defecto `data/plugins`), con su SHA-256 como nombre. En cada carga el servidor comprueba que el archivo sigue siendo el aprobado.
