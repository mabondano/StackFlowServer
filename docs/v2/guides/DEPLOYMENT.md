# Llevar StackFlowServer y FlowScope a otro ordenador

**No existe un programa «Quarkus» que instalar.** Quarkus son unos jars que Maven mete dentro de nuestra aplicación. La carpeta `quarkus-app` es todo junto: nuestro código, MerLabCore, Pegasus y Quarkus.

| Antes, con WildFly | Ahora, con Quarkus |
|---|---|
| instalar WildFly y copiarle un `.war` | copiar la carpeta `quarkus-app` |
| arrancar WildFly | arrancar `quarkus-run.jar` con Java |

## 1. Qué se copia

```text
        YOUR PC                                               NEW MAC MINI

 C:\merLab\projects                                           ~/stackflow
 |
 |-- StackFlowServer\stackflow                                 |
 |   |-- (source code)                   NOT copied            |
 |   |-- stackflow-host-quarkus                                |
 |   |   `-- target                                            |
 |   |       `-- quarkus-app   ========= copy (1) =========>   |-- server/quarkus-app
 |   `-- config                                                |
 |       `-- stackflow.local.properties.example == copy (2) => |-- config/stackflow.local.properties
 |                                                             |
 `-- flow-scope\flowscope-ui                                   |
     |-- (source code)                   NOT copied            |
     `-- dist-server           ========= copy (3) =========>   `-- flowscope

 NetBeans, Maven, Node                   NOT needed there      Java 21 and MariaDB: install
```

Son **tres cosas**:

1. **`quarkus-app`**, la carpeta entera. Está en `C:\merLab\projects\StackFlowServer\stackflow\stackflow-host-quarkus\target\quarkus-app`.
2. **La configuración**, que se rellena allí (§4).
3. **`dist-server`**, la página FlowScope. Está en `C:\merLab\projects\flow-scope\flowscope-ui\dist-server`.

Dentro de `quarkus-app`:

| Carpeta o archivo | Qué es |
|---|---|
| `quarkus-run.jar` | lo que se arranca. Es pequeño y no funciona solo: necesita las demás |
| `app` | nuestro código del servidor |
| `lib` | los jars: Quarkus, MerLabCore, MariaDB, Pegasus y los demás |
| `quarkus` | lo que Quarkus preparó al compilar |

## 2. Cómo queda conectado

```text
 Browser  ------>  NEW MAC MINI                            PEGASUS MAC MINI
 (any PC)          java -jar quarkus-run.jar  ---------->  language models
                     port 8090                             and databases
                     |-- REST        /stackflow/api/v1
                     |-- FlowScope   /stackflow/flowscope/
                     `-- MariaDB (same Mac)
```

## 3. Construir en el PC

Para el servidor que está en marcha en NetBeans antes de construir.

1. **El REST**, en cmd, desde `C:\merLab\projects\StackFlowServer\stackflow`:

```cmd
mvn clean install -DskipTests
```

2. **FlowScope**, en cmd, desde `C:\merLab\projects\flow-scope\flowscope-ui`:

```cmd
npm run build:server
```

## 4. Preparar la Mac mini nueva (una sola vez)

1. Instalar **Java 21** y **MariaDB**.
2. Crear en MariaDB una base vacía, `stackflowdb`, y un usuario para ella. Las tablas las crea el servidor al arrancar.
3. Crear la carpeta `stackflow` con `server`, `config` y `flowscope`, y copiar las tres cosas de §1.
4. Cambiar el nombre de `stackflow.local.properties.example` a `stackflow.local.properties` y rellenarlo. Cada ajuste está explicado dentro:

| Ajuste | Qué se pone |
|---|---|
| `stackflow.db.port`, `.user`, `.password` | MariaDB de esa Mac |
| `stackflow.jwt.secret` | una clave larga nueva, al menos 32 caracteres |
| `stackflow.admin.password` | la contraseña del primer administrador |
| `stackflow.flowscope.dir` | `../flowscope` |
| `stackflow.pegasus.host` | la dirección de la Mac mini de Pegasus |

5. Pegasus necesita también su carpeta de configuración, con sus contraseñas: `server/data/pegasus`. Detalles en [PEGASUS.md](PEGASUS.md).

Las contraseñas se escriben en esa Mac. Nunca van a git ni a un chat.

## 5. Arrancar

En la Mac, siempre desde la carpeta `server`, porque desde ahí busca `../config`:

```bash
cd ~/stackflow/server
java -jar quarkus-app/quarkus-run.jar
```

Está listo cuando sale `Listening on`. Después, en el navegador de cualquier PC de la red:

`http://IP-DE-LA-MAC:8090/stackflow/flowscope/`

## 6. Poner una versión nueva

| Qué cambió | Qué se hace |
|---|---|
| solo FlowScope | cambiar la carpeta `flowscope` y recargar el navegador |
| el REST | parar, cambiar `quarkus-app` entera y arrancar |

`config`, `server/data` y la base de datos **no se tocan**: ahí están tus datos.

## 7. Lo que falta por comprobar

- El servidor todavía no se ha arrancado en un Mac.
- Que arranque solo al encender la Mac es un paso aparte.
- Sin HTTPS, solo para la red de casa, nunca abierto a internet.
