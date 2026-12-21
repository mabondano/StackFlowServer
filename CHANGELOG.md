# Changelog

## Next

- The web page **FlowScope** at `/stackflow/flowscope/`, from the folder in `stackflow.flowscope.dir`. Without that folder nothing changes.
- `POST /projects/{id}/pipeline/trace` tries steps that are not saved and gives the stack after each one. It stores nothing.
- An algorithm takes a stored signal: `"signal:12"` in the place of a list of numbers.
- `GET /jobs?correlationId=schedule-3` lists the jobs of one schedule.
- A job that fails because of a wrong value says which one.
- A web page may read the header `Location`; errors no longer name a Java class.
- `GET /rag/usecases` gives the example question of each use case of PegasusRAG.
- `POST /rag/factory/drafts` takes `files` with a path each, so the folders are kept and names may repeat.
- An ADMIN may calculate with the signals, datasets and files of everybody, also in the stack and in an algorithm.
- A database connection without a password says so when the database refuses it.
- `PUT /users/me/password`: everybody changes the own password; the answer has a new token.
- `POST /auth/refresh`: a new token without the password, until 24 hours after the login (`stackflow.jwt.maxSession`).
- A new password ends the earlier tokens of that user. API keys stay valid.

## 2.1.0 (2026-12)

- New words for the stack: `dup`, `swap`, `over`, `drop`, `rot`, `abs`, `sqrt`, `shift` and `last`.
- `+ - * /` also take a number and a signal.
- Alert rules: `CROSS_UP` and `CROSS_DOWN` raise one alert at the moment of a crossing.
- **Merlynix**, the language of the stack: names for results, functions, `if`, `for`, `while`, alerts, algorithms and models. Programs run in pipelines, jobs, scenarios, use cases and streams (step `MERLYNIX`), at once with `POST /merlynix/run`, and are saved in `/merlynix/programs`. Their functions are operations, such as `averages.smooth`.

The database gets V026 and V027 at the first start. Nothing else changes for a client of 2.0.0.

## 2.0.0 (2026-12)

Version 2 is written from scratch: Quarkus 3.40, Java 21, MariaDB. It shares no code with version 1.

- **MerLabCore over REST:** every operation of the RPN stack (`/stack`, `/operations`), all algorithms (`/ml/algorithms`) and its examples (`/ml/examples`). The server sends numbers; the client draws.
- **Data:** files, signals, groups, datasets, imports (WAV, CSV, OHLCV, JSON, HDF5, images) and queries to other databases.
- **Projects and pipelines** with versions, also in chunks; scenarios, reference runs, use cases, workspaces and archives with a way back.
- **Jobs** in the background with events over WebSockets, retries, time limits and schedules.
- **Streams:** prices and other values in real time from REST, WebSockets, Kraken, Binance or a file, with windows and alerts. The server never sends an order.
- **Models:** train, keep and use models of MerLabCore; read the models of ModelForge on another computer.
- **PegasusRAG** inside the server (optional): questions to documents, use cases from own files, recipes, scripts and tools. The language models run on another computer.
- **Plugins:** more operations and import formats from a jar, without a restart.
- **Administration:** users, roles, API keys, settings, history, metrics for Prometheus and logs as JSON.

Not in this version: training in ModelForge over its API (H4); the language Merlynix came after it.
