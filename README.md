# StackFlowServer

**StackFlowServer** is the runtime of the MerLab platform: a Quarkus application (Java 21, CDI) that exposes **MerLabCore** as a REST API. It runs RPN stack operations, signal processing and machine-learning algorithms on signals and data, chains them in pipelines and executes them as jobs. First applications: **audio** and **trading**.

It also runs calculations on live data (streams), keeps projects, scenarios and models, and takes **plugins** with more operations.

Optional engines, integrated through ports and adapters, never mixed with the core:

- **PegasusRAG**: RAG and knowledge engine (Maven profile `pegasus`).
- **ModelForge**: model training on a remote machine, reached over HTTP (Maven profile `modelforge`).
- **Merlynix**: the language of the RPN stack (planned after 2.0).

> **Status:** version 2.0.0, branch `v2` ([CHANGELOG.md](CHANGELOG.md)). Version 1 (3-tier) is preserved on `master` and in the tag `v1-legacy`.

## Build

Requirements: Java 21, Maven 3.9+, MariaDB. MerLabCore installed in the local Maven repository (`mvn install` in the MerLabCore project). Local database credentials go in `config/stackflow.local.properties` (template: `config/stackflow.local.properties.example`; never committed).

```bat
mvn clean install
```

The whole way from an empty computer, step by step (Spanish): [docs/v2/SETUP.md](docs/v2/SETUP.md). Without the optional engines: `mvn "-P!pegasus,!modelforge" clean install`.

Run (port 8090, base URL `http://localhost:8090/stackflow/api/v1`): NetBeans "Run" on `stackflow-host-quarkus`, or `mvn quarkus:dev` in that module. Both need the other modules in the local Maven repository: after adding or changing a module, run "Clean and Build" on the parent project in NetBeans (`mvn install`). Without that step, start from the root: `mvn -pl stackflow-host-quarkus -am quarkus:dev`.

At start, Flyway brings the database schema up to date (migrations in `stackflow-storage/src/main/resources/db/migration`).

Initial administrator: put `stackflow.admin.password` in `config/stackflow.local.properties` before the first start (the environment variable `STACKFLOW_ADMIN_PASSWORD` also works). While no user has the role `ADMIN`, the server gives the user `admin` (created if missing) the role `ADMIN` and this password (stored as a BCrypt hash). Once an administrator exists, the value is ignored.

Login tokens: `stackflow.jwt.secret` in the same file, any text of at least 32 characters (see the template). Every API call except `GET /health/live`, `GET /health/ready` and `POST /auth/login` needs `Authorization: Bearer <token>` (in Swagger UI: log in with the box on top of the page; the token is then sent with every call).

Programs can use an API key instead of a login: create one with `POST /api-keys` and send its secret as `X-API-Key: <secret>`. The key acts as the user who created it. The secret is shown only once; the database has only its SHA-256 hash.

Black-box tests (`mvn -Pit verify`, against the running server): they log in with their own account, `stackflow.it.username` and `stackflow.it.password` in the same file. Create it once as a user with the role `ADMIN` (`POST /users`).

API documentation of the running server: Swagger UI at `http://localhost:8090/stackflow/q/swagger-ui`, OpenAPI document at `http://localhost:8090/stackflow/q/openapi`.

## Documentation

All working documentation lives in [`docs/v2/`](docs/v2/README.md):

| Document | Purpose |
|---|---|
| [docs/v2/SETUP.md](docs/v2/SETUP.md) | installation and start |
| [docs/v2/API.md](docs/v2/API.md) | every endpoint with an example; also as a [Postman collection](docs/v2/postman/stackflow.postman_collection.json) |
| [docs/v2/EXAMPLES.md](docs/v2/EXAMPLES.md) | saved examples and how to run them |
| [docs/v2/guides/](docs/v2/guides/) | Merlynix, audio, trading, models, PegasusRAG, plugins, monitor, events |
| [docs/v2/LIMITS.md](docs/v2/LIMITS.md) | how much the server can take, measured |
| [docs/v2/TEST_MATRIX.md](docs/v2/TEST_MATRIX.md) | which endpoint is tested |
| [docs/v2/SECURITY_REVIEW.md](docs/v2/SECURITY_REVIEW.md) | security |
| [docs/v2/README.md](docs/v2/README.md) | ROGER protocol and rules for implementation agents |
| [docs/v2/ROADMAP.md](docs/v2/ROADMAP.md) | groups, milestones and micro-steps |
| [docs/v2/TRACKING.md](docs/v2/TRACKING.md) | status of every micro-step |
| [docs/v2/UMSETZUNGSPLAN.md](docs/v2/UMSETZUNGSPLAN.md) | implementation log |
| [docs/v2/design/](docs/v2/design/) | decisions (DA-xxx) and design |

Version 1 documentation: [`docs/v1/`](docs/v1/).

## License

Apache License 2.0. See [LICENSE.txt](LICENSE.txt).

## Author

Merly Abondano
