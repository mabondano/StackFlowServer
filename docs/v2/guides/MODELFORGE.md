# Ver los modelos del Mac mini

El servidor puede mostrar qué modelos hay en el Mac mini. Solo los muestra; no los entrena ni los ejecuta. El contrato completo está en [MODELFORGE_API.md](../design/MODELFORGE_API.md).

La lista junta dos cosas: los modelos de Ollama, que salen solos, y los modelos que entrenes tú, con una ficha cada uno.

Qué encender cada día en el PC y en el Mac mini, paso a paso: [MACMINI.md](MACMINI.md).

## Activarlo, una sola vez

1. Abre la carpeta `C:\merLab\projects\StackFlowServer\modelforge-mac` y haz doble clic en `instalar.cmd`.
2. Escribe la contraseña de tu usuario en el Mac y pulsa Enter. No se ve mientras la escribes.
3. Al final salen los modelos del Mac. Arranca otra vez StackFlowServer.

El programa crea su propia clave, la pone en los dos ordenadores y añade la dirección a `config/stackflow.local.properties`. En el Mac queda en `~/modelforge` y arranca solo cada vez que entras en tu usuario. Se puede repetir sin estropear nada.

## Añadir un modelo entrenado

En el Mac, crea `~/modelforge/models/<nombre>/model.json`:

```json
{"name": "text-to-sql", "task": "Questions to SQL", "status": "READY"}
```

`status` es `EXPERIMENT`, `READY` o `RETIRED`. Los demás campos están en el contrato. No hay que reiniciar nada. Una ficha con el nombre de un modelo de Ollama sustituye al de Ollama.

## Usarlo

| Endpoint | Qué da |
|---|---|
| `GET /modelforge/status` | si el Mac mini responde, y si no, por qué |
| `GET /modelforge/models` | los modelos del Mac mini |

No son los modelos de `GET /models`: esos son de este servidor.

## Si algo falla

| Mensaje | Qué hacer |
|---|---|
| `This server was built without the profile modelforge` | compila sin `-P!modelforge` |
| `stackflow.modelforge.url is not set` | ejecuta `instalar.cmd` y arranca otra vez el servidor |
| `ModelForge cannot be reached` | mira si el Mac mini está encendido y con tu usuario abierto. Si su dirección ha cambiado, corrígela en `config/stackflow.local.properties` |
| `ModelForge does not accept the key in …` | la clave no es la misma en los dos lados |
| `Model 2 of ModelForge cannot be read: task is missing` | corrige el `model.json` de ese modelo |
| `ModelForge answered with HTTP 500` | un `model.json` no es JSON; `~/modelforge/modelforge.log` dice cuál |
| faltan los modelos de Ollama | Ollama está apagado en el Mac |

Con el Mac mini apagado, `GET /health/ready` dice `DEGRADED`. El servidor sigue funcionando.
