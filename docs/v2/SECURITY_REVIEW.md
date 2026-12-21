# Revisión de seguridad (M2.3)

17.12.2026, versión 2.0.0. Revisado leyendo el código y con pruebas automáticas. No es una auditoría externa ni se buscaron fallos conocidos en las librerías con una herramienta.

## Qué se comprobó

| Tema | Resultado | Cómo se sabe |
|---|---|---|
| Nada sin login | Solo `/health/*` y `/auth/login` contestan sin login; los demás dan 401 | `AccessTest` llama a todos los endpoints de OpenAPI, sin token y con uno falso |
| Administración | `/admin/*` y publicar casos de Pegasus: solo ADMIN | `AccessTest` con VIEWER, ANALYST y AUDITOR |
| Datos de otros | Un usuario no ve los proyectos, archivos, jobs ni streams de otro: 404 | pruebas con «stranger» en cada recurso |
| WebSockets y `/q/metrics` | Piden login antes de abrirse | `RouteLoginFilter`, `JobSocketTest`, `StreamSocketTest`, `MonitorResourceTest` |
| Contraseñas de usuarios | BCrypt; nunca salen en una respuesta | `UserResourceTest` |
| Claves de programas | La base de datos solo guarda su SHA-256 | `ApiKeyResourceTest` |
| Contraseñas de otras bases de datos | Cifradas; la respuesta solo dice `passwordSet` | `DbConnectionResourceTest` |
| Secretos | No hay ninguno en git; `*.local.properties` está excluido | búsqueda en los archivos del repositorio |
| Logs | Método, dirección, estado y tiempo; nunca el cuerpo ni las cabeceras | `RequestLoggingTest` |
| Tamaño | 100 MiB por archivo, 10.000 puntos por envío, 1.000.000 de valores por cálculo, 256 elementos por stack | [LIMITS.md](LIMITS.md) |
| Nombres de archivo | El archivo se guarda con un nombre propio, no con el que envía el usuario; se descarga siempre como adjunto | `FileResourceTest` |
| SQL | Consultas con parámetros. Las de `/db-connections` solo pueden leer | `DbConnectionResourceTest` |
| Algoritmos de MerLabCore | Solo archivos de `stackflow.ml.filesDir` y servidores de `stackflow.ml.httpHosts` | `AlgorithmDataTest` |
| Plugins | Solo ADMIN, y solo el jar con el SHA-256 aprobado | `PluginManagerServiceBeanTest` |
| Navegadores | CORS solo para las páginas de `stackflow.cors.origins` | `CorsTest` |

## Qué se arregló

1. **Saber si un usuario existe.** El login contestaba antes cuando el nombre no existía. Ahora tarda lo mismo.
2. **Navegadores.** Cada respuesta lleva `X-Content-Type-Options: nosniff` y `X-Frame-Options: DENY`.

## Qué hay que saber

No son fallos del código. Son límites conocidos, aceptables en una red de casa. Antes de abrir el servidor a internet habría que resolver los tres primeros:

1. **HTTP sin cifrar.** Las contraseñas viajan en claro por la red local. La solución es un certificado en Quarkus o un proxy con HTTPS delante.
2. **No hay límite de intentos de login.** Se puede probar contraseñas sin pausa; BCrypt lo hace lento, no imposible. Es una función nueva y la decide el usuario.
3. **Un token vale 8 horas**, aunque entre tanto se borre al usuario o se le quite un rol. Desde FS6, una contraseña nueva acaba con los tokens anteriores de esa persona (no con sus claves API ni con un WebSocket ya abierto), y un token se puede renovar hasta 24 horas después de entrar (`stackflow.jwt.maxSession`). Para acortarlo: `stackflow.jwt.expiry`. Cambiar `stackflow.jwt.secret` acaba con todos a la vez.
4. **Un plugin puede hacer todo lo que puede el servidor.** Registra solo los de confianza (DA-026).
5. **Swagger y OpenAPI se ven sin login.** Muestran qué endpoints hay, no datos.
6. Un ANALYST puede crear conexiones a cualquier base de datos que el servidor alcance, con la contraseña que él ponga.
