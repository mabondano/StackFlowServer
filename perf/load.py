"""Load test of a running StackFlowServer (M1.3). Only the standard library of Python.

    set STACKFLOW_TOKEN=<token of POST /auth/login, role ADMIN>
    python perf/load.py [127.0.0.1:8090]

It creates its own project, signal and stream, and deletes them at the end; the jobs it ran stay in the list of jobs.
Not for a server that somebody is using.
"""
import http.client
import json
import os
import statistics
import sys
import threading
import time

SERVER = (sys.argv[1] if len(sys.argv) > 1 else "127.0.0.1:8090").split(":")
TOKEN = os.environ.get("STACKFLOW_TOKEN") or sys.exit("Set STACKFLOW_TOKEN first")


HERE = threading.local()


def send(method, path, body=None, data=None, kind="application/json"):
    """Every thread keeps its connection, as a browser does."""
    data = data if data is not None else None if body is None else json.dumps(body).encode()
    if not hasattr(HERE, "line"):
        HERE.line = http.client.HTTPConnection(*SERVER, timeout=300)
    HERE.line.request(method, "/stackflow/api/v1" + path, data,
                      {"Authorization": "Bearer " + TOKEN} | ({"Content-Type": kind} if data else {}))
    answer = HERE.line.getresponse()
    text = answer.read()
    return answer.status, json.loads(text) if text else None


def need(expected, answer):
    if answer[0] != expected:
        raise SystemExit(f"expected {expected}, got {answer}")
    return answer[1]


def wait(job):
    while True:
        found = need(200, send("GET", "/jobs/" + job))
        if found["status"] in ("COMPLETED", "FAILED", "CANCELLED"):
            return found
        time.sleep(0.05)


def heap():
    return need(200, send("GET", "/admin/metrics"))["values"]["jvm.heap.used.bytes"] / 2 ** 20


def upload(name, text):
    edge = "stackflow-load"
    data = (f'--{edge}\r\nContent-Disposition: form-data; name="file"; filename="{name}"\r\n'
            f"Content-Type: text/csv\r\n\r\n{text}\r\n--{edge}--\r\n").encode()
    return need(201, send("POST", "/files", data=data, kind="multipart/form-data; boundary=" + edge))["id"]


def requests(users, seconds=5):
    """Every user smooths 1000 values, again and again."""
    body = {"expression": "a 20 movavg", "variables": {"a": {"type": "SIGNAL", "value": [i % 17 / 17 for i in range(1000)]}}}
    times, errors, end = [], [], time.perf_counter() + seconds

    def user():
        while time.perf_counter() < end:
            start = time.perf_counter()
            status = send("POST", "/stack/evaluate", body)[0]
            times.append(time.perf_counter() - start)
            if status != 200:
                errors.append(status)
    threads = [threading.Thread(target=user) for _ in range(users)]
    [one.start() for one in threads]
    [one.join() for one in threads]
    cuts = statistics.quantiles(times, n=100)
    print(f"requests   {users:4} users   {len(times) / seconds:7.0f} per second   median {cuts[49] * 1000:6.1f} ms"
          f"   95 % below {cuts[94] * 1000:6.1f} ms   errors {len(errors)}", flush=True)


def jobs(project, signal, count):
    start = time.perf_counter()
    body = {"data": [{"ref": f"signal:{signal}", "role": "input"}], "config": {"window": 20}}
    started = [need(202, send("POST", f"/projects/{project}/pipeline/runs", body))["jobId"] for _ in range(count)]
    sent = time.perf_counter() - start
    states = [wait(one)["status"] for one in started]
    total = time.perf_counter() - start
    print(f"jobs       {count:4} at once   sent in {sent:5.1f} s   all done in {total:5.1f} s"
          f"   {count / total:5.0f} per second   failed {sum(s != 'COMPLETED' for s in states)}", flush=True)


def chunks(project, signal, length, size, parallelism):
    body = {"data": [{"ref": f"signal:{signal}", "role": "input"}], "config": {"window": 20},
            "batch": {"chunkSize": size, "overlap": 19, "parallelism": parallelism}}
    start = time.perf_counter()
    done = wait(need(202, send("POST", f"/projects/{project}/pipeline/runs", body))["jobId"])
    seconds = time.perf_counter() - start
    print(f"chunks     {length:8} values   chunkSize {size:7}   parallelism {parallelism:2}   {seconds:6.1f} s"
          f"   {length / seconds / 1e6:5.2f} million per second   {done['status']}   heap {heap():5.0f} MiB", flush=True)


def stack():
    session = "/stack/sessions/" + need(201, send("POST", "/stack/sessions"))["id"]
    signal = {"type": "SIGNAL", "value": [0.5] * 1000}
    start, depth = time.perf_counter(), 0
    while True:
        status, answer = send("POST", session + "/push", {"elements": [signal] * 16})
        if status != 200:
            break
        depth = answer["depth"]
    pushed = time.perf_counter() - start
    start = time.perf_counter()
    need(200, send("POST", session + "/apply", {"token": "+"}))
    print(f"stack      {depth:4} signals of 1000 values in {pushed:4.1f} s, then {status} {answer['code']}"
          f"   one + on the full stack {(time.perf_counter() - start) * 1000:5.0f} ms", flush=True)
    need(204, send("DELETE", session))


def stream(project, slide, windows):
    """Less than the 50,000 points that may wait (stackflow.streams.bufferPoints): beyond that the oldest are lost."""
    count = 100 + (windows - 1) * slide
    made = need(201, send("POST", "/streams", {"name": "load test", "sourceType": "REST", "projectId": project,
                "window": {"type": "SLIDING", "unit": "COUNT", "size": 100, "slide": slide}, "config": {"window": 20}}))["id"]
    path = f"/streams/{made}"
    try:
        need(200, send("POST", path + "/start"))
        points = [{"values": [1 + i % 13 / 100]} for i in range(count)]
        start = time.perf_counter()
        for first in range(0, count, 1000):
            need(202, send("POST", path + "/events", {"points": points[first:first + 1000]}))
        sent = time.perf_counter() - start
        done = 0
        while done < windows and time.perf_counter() - start < 180:
            time.sleep(0.05)
            done = need(200, send("GET", path + "/results?limit=1"))["total"]
        total = time.perf_counter() - start
        print(f"stream     a window every {slide:4} points   taken {count / sent:8.0f} points per second"
              f"   calculated and stored {done / total:5.0f} windows per second   {done} of {windows} windows", flush=True)
        need(200, send("POST", path + "/stop"))
    finally:
        send("POST", path + "/stop")
        need(204, send("DELETE", path))


def main():
    project = need(201, send("POST", "/projects", {"name": "load test"}))["id"]
    files, signals = [], []
    try:
        need(200, send("PUT", f"/projects/{project}/pipeline", {"steps": [{"kind": "RPN", "operation": "window movavg"}]}))
        for length in (1000, 1_000_000):
            files.append(upload("load.csv", "v\n" + "\n".join(str(i % 97 / 97)[:6] for i in range(length))))
            status, made = send("POST", "/signals/import", {"fileId": str(files[-1]), "format": "CSV", "options": {"columns": ["v"]}})
            if status == 202:
                wait(made["jobId"])
                made = need(200, send("GET", f"/jobs/{made['jobId']}/result"))["result"]
            signals.append(made["id"])
        requests(8)  # the server gets warm
        print("--- from here it counts")
        for users in (1, 8, 32, 100):
            requests(users)
        for count in (10, 100, 500):
            jobs(project, signals[0], count)
        for size, parallelism in ((10_000, 1), (10_000, 4), (100_000, 1), (100_000, 4), (100_000, 8)):
            chunks(project, signals[1], 1_000_000, size, parallelism)
        stack()
        for slide, windows in ((1, 3000), (10, 3000), (100, 400)):
            stream(project, slide, windows)
    finally:
        [send("DELETE", f"/signals/{one}") for one in signals]
        [send("DELETE", f"/files/{one}") for one in files]
        send("DELETE", f"/projects/{project}")


main()
