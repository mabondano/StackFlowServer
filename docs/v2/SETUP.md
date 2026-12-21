# Instalar y arrancar StackFlowServer

Para un PC con Windows, desde cero. Los comandos son para **cmd**. Lo que ya está instalado se salta.

## 1. Lo que hace falta

| Programa | Versión |
|---|---|
| Java (JDK) | 21 |
| Maven | 3.9 o más nuevo |
| MariaDB | 10.6 o más nuevo; aquí en el puerto 3307 |
| NetBeans | solo para programar |

Comprueba Java y Maven:

```bat
java -version
mvn -version
```

## 2. La base de datos

Con el usuario `root` de MariaDB (HeidiSQL o `mysql`), una sola vez. Pon tu propia contraseña:

```sql
CREATE DATABASE stackflowdb      CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE stackflowdb_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'stackflow'@'localhost' IDENTIFIED BY 'CHANGE_ME';
GRANT ALL PRIVILEGES ON stackflowdb.*      TO 'stackflow'@'localhost';
GRANT ALL PRIVILEGES ON stackflowdb_test.* TO 'stackflow'@'localhost';
```

Las tablas las crea el servidor al arrancar. `stackflowdb_test` es solo para las pruebas.

## 3. MerLabCore y Pegasus

El servidor los usa desde el repositorio local de Maven (`.m2`). En la carpeta de cada proyecto:

```bat
mvn install -DskipTests
```

- **MerLabCore** es obligatoria.
- **MerLabRAG** (Pegasus) es opcional. Si su jar está en `.m2`, entra solo en el servidor.

Cuando cambie MerLabCore, se repite su `mvn install` y se vuelve a compilar el servidor.

## 4. La configuración

En la carpeta del repositorio:

```bat
copy config\stackflow.local.properties.example config\stackflow.local.properties
notepad config\stackflow.local.properties
```

| Línea | Qué poner |
|---|---|
| `stackflow.db.port`, `.user`, `.password` | lo del paso 2 |
| `stackflow.jwt.secret` | cualquier texto de al menos 32 caracteres |
| `stackflow.admin.password` | la contraseña del primer usuario `admin`; después se puede borrar |
| `stackflow.dbconnections.secret` | otro texto de al menos 32 caracteres; sin él no se pueden guardar conexiones a otras bases de datos con contraseña (`/db-connections`) |
| `stackflow.pegasus.host` | opcional: la dirección del Mac mini con Ollama y las bases de datos ([PEGASUS.md](guides/PEGASUS.md)) |
| `stackflow.modelforge.url`, `.apiKey` | opcional: la lista de modelos del Mac mini ([MODELFORGE.md](guides/MODELFORGE.md)) |

Este archivo no entra en git. Guárdalo en un sitio seguro: si se pierde `stackflow.dbconnections.secret`, hay que escribir otra vez las contraseñas de esas conexiones.

### Clave para las contraseñas de otras bases de datos

Sin ella, guardar una conexión con contraseña da 409. En Windows, en **cmd**, una sola vez. La clave se crea sola y no sale en pantalla:

```cmd
powershell -NoProfile -Command "$f='C:\merLab\projects\StackFlowServer\stackflow\config\stackflow.local.properties'; if (Select-String -Path $f -Pattern '^stackflow.dbconnections.secret=' -Quiet) {'Ya estaba'} else {$b=New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); Add-Content -Path $f -Value @('',('stackflow.dbconnections.secret='+[BitConverter]::ToString($b).Replace('-',''))); 'Clave guardada'}"
```

No crea un archivo nuevo: añade una línea al final de `config\stackflow.local.properties`. Después se arranca otra vez el servidor.

En el Mac mini o en Linux, dentro de la carpeta del despliegue:

```sh
grep -q '^stackflow.dbconnections.secret=' config/stackflow.local.properties && echo "Ya estaba" || { printf '\nstackflow.dbconnections.secret=%s\n' "$(openssl rand -hex 32)" >> config/stackflow.local.properties; echo "Clave guardada"; }
```

Cada servidor puede tener la suya. Si dos usan la misma base de datos, necesitan la misma.

Encender y comprobar el Mac mini, paso a paso: [MACMINI.md](guides/MACMINI.md).

## 5. Compilar

```bat
mvn clean install
```

Tarda unos 5 minutos, con todas las pruebas. Termina con `BUILD SUCCESS`.

| Para | Comando |
|---|---|
| compilar sin pruebas | `mvn clean install -DskipTests` |
| sin Pegasus ni ModelForge | `mvn "-P!pegasus,!modelforge" clean install` |

## 6. Arrancar

**Como programa, sin NetBeans.** Se arranca desde esa carpeta, porque la configuración se busca en `..\config`:

```bat
cd stackflow-host-quarkus
java -jar target\quarkus-app\quarkus-run.jar
```

Para pararlo: `Ctrl+C`. Así el servidor escucha en toda la red (`0.0.0.0`) y sus logs son JSON. Si solo lo usas en este PC:

```bat
java -Dquarkus.http.host=localhost -jar target\quarkus-app\quarkus-run.jar
```

Para llevarlo a otro ordenador basta con Java 21, la carpeta `quarkus-app` entera y la configuración en `..\config`.

**Desde NetBeans, para programar:** abre el proyecto, botón derecho en `StackFlowServer :: Host Quarkus` → **Run**. Los cambios en el código se cargan solos. Después de añadir un módulo: botón derecho en el proyecto padre → **Clean and Build**.

## 7. Comprobar

1. Abre `http://localhost:8090/stackflow/api/v1/health/ready`. Tiene que decir `"status":"UP"` en `database` y en `merlabcore`. `NOT_INSTALLED` en los otros dos no es un fallo.
2. Abre `http://localhost:8090/stackflow/q/swagger-ui`.
3. Arriba, en la caja azul: usuario `admin`, tu contraseña, **Log in**.
4. Prueba `POST /stack/evaluate` con el ejemplo que ya viene escrito.

## Si algo falla

| Lo que se ve | Qué hacer |
|---|---|
| `Access denied for user` | usuario o contraseña de la base de datos en `stackflow.local.properties` |
| `Port 8090 seems to be in use` | el servidor ya está en marcha en otra ventana o en NetBeans |
| El login da 401 | `stackflow.admin.password` solo vale mientras no hay ningún administrador; pide a otro ADMIN que te cambie la contraseña |
| Maven dice `PKIX path building failed` | `setx MAVEN_OPTS -Djavax.net.ssl.trustStoreType=Windows-ROOT` y abrir otra ventana |
| `pegasus` o `modelforge` en `DOWN` | el Mac mini está apagado o su dirección cambió; lo demás sigue funcionando |

## Copia de seguridad

Guarda juntas la base de datos (`mysqldump stackflowdb`) y la carpeta `data` de `stackflow-host-quarkus` (archivos subidos, plugins, Pegasus). Una sin la otra no sirve.
