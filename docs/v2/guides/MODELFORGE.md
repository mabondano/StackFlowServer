# Ver los modelos del Mac mini

El servidor puede mostrar qué modelos hay en el Mac mini. Solo los muestra; no los entrena ni los ejecuta. El contrato completo está en [MODELFORGE_API.md](../design/MODELFORGE_API.md).

> El programa del Mac mini todavía no existe (H3.5). Hasta entonces, el servidor responde que ModelForge no está instalado, y todo lo demás funciona igual.

## Activarlo

1. Compila el servidor con ModelForge. En cmd, en la carpeta `stackflow`:

   ```cmd
   mvn -P!pegasus,modelforge clean install
   ```

2. Escribe la dirección y la clave en `config/stackflow.local.properties`:

   ```properties
   stackflow.modelforge.url=http://nombre-del-mac.local:8095
   stackflow.modelforge.apiKey=la-misma-clave-que-en-el-Mac
   ```

3. Arranca el servidor.

## Usarlo

| Endpoint | Qué da |
|---|---|
| `GET /modelforge/status` | si el Mac mini responde, y si no, por qué |
| `GET /modelforge/models` | los modelos del Mac mini |

No son los modelos de `GET /models`: esos son de este servidor.

## Si algo falla

| Mensaje | Qué hacer |
|---|---|
| `This server was built without the profile modelforge` | compila como en el paso 1 |
| `stackflow.modelforge.url is not set` | escribe la dirección, paso 2 |
| `ModelForge cannot be reached` | mira si el Mac mini está encendido y el programa en marcha |
| `ModelForge does not accept the key in …` | la clave no es la misma en los dos lados |
| `Model 2 of ModelForge cannot be read: task is missing` | corrige el `model.json` de ese modelo |

Con el Mac mini apagado, `GET /health/ready` dice `DEGRADED`. El servidor sigue funcionando.
