"""Writes docs/v2/API.md, docs/v2/postman/stackflow.postman_collection.json and docs/v2/TEST_MATRIX.md (M1.1, M2.1).

    python docs/v2/tools/api_docs.py openapi.json
    python docs/v2/tools/api_docs.py openapi.json --matrix maven.log server.log [server.log ...]

openapi.json: GET http://localhost:8090/stackflow/q/openapi?format=json of a server with all engines.
maven.log:    output of "mvn clean verify"; server.log: output of a server while the ITs ran against it.
The matrix is measured, not written by hand: every answer of the server leaves a line in its log.
Only the standard library of Python.
"""
import collections
import json
import pathlib
import re
import sys

DOCS = pathlib.Path(__file__).resolve().parent.parent
API = "/stackflow/api/v1"
METHODS = ("get", "post", "put", "delete")

# Right answers that are an error: the PegasusRAG of this server keeps no conversations (docs/v2/guides/PEGASUS.md)
REFUSED = {("GET", "/rag/conversations"), ("DELETE", "/rag/conversations/{sessionId}")}


def endpoints(spec):
    """Tag -> [(method, path, operation)], in the order of the document."""
    tags = collections.defaultdict(list)
    for path, item in spec["paths"].items():
        for method in METHODS:
            if method in item:
                operation = item[method]
                tags[(operation.get("tags") or ["Other"])[0]].append((method.upper(), path, operation))
    return dict(sorted(tags.items()))


def content(message):
    """The media type and its examples as {name: value}."""
    for media, body in (message or {}).get("content", {}).items():
        return media, {name: one.get("value") for name, one in body.get("examples", {}).items()}
    return None, {}


def cell(text):
    return " ".join((text or "").split()).replace("|", "\\|")


def api_md(spec, tags):
    count = sum(map(len, tags.values()))
    out = ["# API", "",
           f"Los {count} endpoints, generados desde OpenAPI por `tools/api_docs.py`. No se edita a mano. "
           "En Swagger (`http://localhost:8090/stackflow/q/swagger-ui`) se pueden probar todos, con ejemplos listos.", "",
           f"Todas las rutas empiezan por `http://localhost:8090{API}`. Salvo `/health` y `/auth/login`, piden "
           "`Authorization: Bearer <token>` (de `POST /auth/login`) o `X-API-Key: <clave>` (de `POST /api-keys`).", "",
           "## Contenido", ""]
    for tag, some in tags.items():
        out.append(f"- [{tag}](#{re.sub(r'[^a-z0-9 -]', '', tag.lower()).replace(' ', '-')}) ({len(some)})")
    descriptions = {one["name"]: one.get("description") for one in spec.get("tags", [])}
    for tag, some in tags.items():
        out += ["", f"## {tag}", ""]
        if descriptions.get(tag):
            out += [descriptions[tag], ""]
        out += ["| Llamada | Qué hace |", "|---|---|"]
        out += [f"| `{m} {p.removeprefix(API)}` | {cell(o.get('summary'))} |" for m, p, o in some]
        for method, path, operation in some:
            media, examples = content(operation.get("requestBody"))
            parameters = [p for p in operation.get("parameters", []) if p.get("in") == "query"]
            if not examples and not parameters:
                continue
            out += ["", f"### `{method} {path.removeprefix(API)}`", "", cell(operation.get("description")).replace("\\|", "|")]
            if parameters:
                out += ["", "Parámetros: " + ", ".join(f"`{p['name']}`" for p in parameters)]
            for name, value in list(examples.items())[:1]:
                out += ["", "```json", json.dumps(value, ensure_ascii=False, indent=2), "```"]
    return "\n".join(out) + "\n"


def postman(spec, tags):
    def request(method, path, operation, name, media, body):
        names = re.findall(r"\{(\w+)}", path)
        raw = "{{baseUrl}}" + re.sub(r"\{(\w+)}", r":\1", path.removeprefix(API))
        url = {"raw": raw, "host": ["{{baseUrl}}"], "path": raw.split("/")[1:],
               "variable": [{"key": one, "value": ""} for one in names]}
        query = [{"key": p["name"], "value": "", "disabled": True, "description": cell(p.get("description"))}
                 for p in operation.get("parameters", []) if p.get("in") == "query"]
        if query:
            url["query"] = query
        made = {"method": method, "header": [], "url": url, "description": operation.get("description", "")}
        if media == "multipart/form-data":
            made["body"] = {"mode": "formdata", "formdata": [{"key": "file", "type": "file", "src": []}]}
        elif media:
            made["header"].append({"key": "Content-Type", "value": media})
            made["body"] = {"mode": "raw", "raw": json.dumps(body, ensure_ascii=False, indent=2) if body is not None else "",
                            "options": {"raw": {"language": "json"}}}
        item = {"name": name, "request": made, "response": []}
        if path.endswith("/auth/login"):
            made["auth"] = {"type": "noauth"}
            item["event"] = [{"listen": "test", "script": {"type": "text/javascript", "exec": [
                "if (pm.response.code === 200) { pm.collectionVariables.set('token', pm.response.json().token); }"]}}]
        return item

    folders = []
    for tag, some in tags.items():
        items = []
        for method, path, operation in some:
            media, examples = content(operation.get("requestBody"))
            title = f"{method} {path.removeprefix(API)}"
            if len(examples) < 2:
                items.append(request(method, path, operation, title, media, next(iter(examples.values()), None)))
            else:
                items += [request(method, path, operation, f"{title} ({name})", media, body) for name, body in examples.items()]
        folders.append({"name": tag, "item": items})
    return {"info": {"name": "StackFlowServer v2", "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
                     "description": "Made by docs/v2/tools/api_docs.py. Start with Auth, POST /auth/login: it keeps the token."},
            "auth": {"type": "bearer", "bearer": [{"key": "token", "value": "{{token}}", "type": "string"}]},
            "variable": [{"key": "baseUrl", "value": "http://localhost:8090" + API}, {"key": "token", "value": ""}],
            "item": folders}


def answers(logs, tags):
    """(method, path) -> how often the server answered with a success, and with an error."""
    patterns = [(m, p, re.compile(re.sub(r"\\\{\w+\\}", "[^/]+", re.escape(p)) + "/?$"))
                for some in tags.values() for m, p, _ in some]
    patterns.sort(key=lambda one: one[1].count("{"))
    found = collections.defaultdict(lambda: [0, 0])
    for log in logs:
        for line in open(log, encoding="utf-8", errors="replace"):
            hit = re.search(r"stackflow\.request] \([^)]*\) (\w+) (\S+) -> (\d+)", line)
            if hit:
                for method, path, pattern in patterns:
                    if method == hit[1] and pattern.match(hit[2].split("?")[0]):
                        found[method, path][int(hit[3]) >= 400] += 1
                        break
    return found


def matrix(tags, maven, servers):
    inside, outside = answers([maven], tags), answers(servers, tags)
    total = sum(map(len, tags.values()))
    body, gaps = [], []
    for tag, some in tags.items():
        body += ["", f"## {tag}", "", "| Endpoint | Maven: bien | Maven: error | Caja negra: bien | Caja negra: error |",
                 "|---|---:|---:|---:|---:|"]
        for method, path, _ in some:
            a, b = inside[method, path], outside[method, path]
            body.append(f"| `{method} {path.removeprefix(API)}` | {a[0]} | {a[1]} | {b[0]} | {b[1]} |")
            refused = (method, path.removeprefix(API)) in REFUSED
            if not b[0] and not (refused and b[1]):
                gaps.append(f"{method} {path.removeprefix(API)}")
    covered = total - len(gaps)
    out = ["# Matriz endpoint → prueba", "",
           "Está medida, no escrita a mano: cada respuesta del servidor deja una línea en su log, y `tools/api_docs.py` las cuenta. "
           "«Bien» es una respuesta 2xx; «error», un 4xx o 5xx que la prueba esperaba.", "",
           "- **Maven:** `mvn clean verify`, con la base de datos de pruebas.",
           "- **Caja negra:** los `*IT` por HTTP contra el servidor empaquetado.", "",
           f"**{covered} de {total} endpoints dan en una prueba de caja negra la respuesta correcta.** En dos, `GET /rag/conversations` y "
           "`DELETE /rag/conversations/{sessionId}`, la correcta es 409: este Pegasus no guarda conversaciones."]
    if gaps:
        out += ["", "Faltan: " + ", ".join(f"`{one}`" for one in gaps) + "."]
    return "\n".join(out + body) + "\n", gaps


def main(arguments):
    spec = json.load(open(arguments[0], encoding="utf-8"))
    tags = endpoints(spec)
    (DOCS / "API.md").write_text(api_md(spec, tags), encoding="utf-8", newline="\n")
    (DOCS / "postman").mkdir(exist_ok=True)
    (DOCS / "postman" / "stackflow.postman_collection.json").write_text(
        json.dumps(postman(spec, tags), ensure_ascii=False, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(sum(map(len, tags.values())), "endpoints")
    if "--matrix" in arguments:
        logs = arguments[arguments.index("--matrix") + 1:]
        text, gaps = matrix(tags, logs[0], logs[1:])
        (DOCS / "TEST_MATRIX.md").write_text(text, encoding="utf-8", newline="\n")
        print("without a black-box success:", gaps)


if __name__ == "__main__":
    main(sys.argv[1:])
