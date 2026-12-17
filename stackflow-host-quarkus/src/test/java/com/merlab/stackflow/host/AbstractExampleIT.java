/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** What the ITs of the applications in {@code docs/v2/examples} share (group U). */
abstract class AbstractExampleIT extends AbstractStackflowIT {

    static final Path EXAMPLES = Path.of("../docs/v2/examples");
    static final String FILES = ApiPaths.API_BASE + ApiPaths.Files.RESOURCE;
    static final String SIGNALS = ApiPaths.API_BASE + ApiPaths.Signals.RESOURCE;
    static final String PROJECTS = ApiPaths.API_BASE + ApiPaths.Projects.RESOURCE;

    private static final String JOBS = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE + "/";
    static final ObjectMapper JSON = new ObjectMapper();

    static JsonNode read(int status, HttpResponse<String> answer) throws IOException {
        assertEquals(status, answer.statusCode(), answer.body());
        return JSON.readTree(answer.body());
    }

    /** Waits for the end of the job. */
    static JsonNode result(String job) throws Exception {
        for (int i = 0; i < 300; i++) {
            HttpResponse<String> answer = get(JOBS + job + "/result");
            if (answer.statusCode() != 409) {
                return read(200, answer).get("result");
            }
            Thread.sleep(100);
        }
        throw new AssertionError("job " + job + " does not end");
    }

    /** Saves a program of the examples and runs it. */
    static JsonNode run(long project, String program, long signal, String config) throws Exception {
        String pipeline = PROJECTS + "/" + project + "/pipeline";
        read(200, sendJson("PUT", pipeline, Files.readString(EXAMPLES.resolve(program))));
        return result(read(202, sendJson("POST", pipeline + "/runs", "{\"data\":[{\"ref\":\"signal:" + signal
                + "\",\"role\":\"input\"}],\"config\":" + config + "}")).get("jobId").asText());
    }

    static long upload(String name, String mediaType) throws Exception {
        return upload(name, mediaType, Files.readAllBytes(EXAMPLES.resolve(name)));
    }

    static long upload(String name, String mediaType, byte[] content) throws Exception {
        String boundary = "stackflow-example-it";
        ByteArrayOutputStream form = new ByteArrayOutputStream();
        form.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name + "\"\r\n"
                + "Content-Type: " + mediaType + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        form.write(content);
        form.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.US_ASCII));
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + FILES))
                .header("Authorization", "Bearer " + token())
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(form.toByteArray())).build();
        return read(201, HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString())).get("id").asLong();
    }

    /** Deletes it, if it was created. */
    static void delete(String resource, long id) throws IOException {
        if (id > 0) {
            assertEquals(204, send("DELETE", resource + "/" + id).statusCode(), resource);
        }
    }
}
