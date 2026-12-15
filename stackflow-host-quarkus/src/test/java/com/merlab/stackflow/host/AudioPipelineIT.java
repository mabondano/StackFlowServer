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
import org.junit.jupiter.api.Test;

/** Audio from end to end (U1.3) with the files of {@code docs/v2/examples}: a WAV file becomes its spectrum. */
class AudioPipelineIT extends AbstractStackflowIT {

    private static final Path EXAMPLES = Path.of("../docs/v2/examples");
    private static final String FILES = ApiPaths.API_BASE + ApiPaths.Files.RESOURCE;
    private static final String SIGNALS = ApiPaths.API_BASE + ApiPaths.Signals.RESOURCE;
    private static final String PROJECTS = ApiPaths.API_BASE + ApiPaths.Projects.RESOURCE;
    private static final String JOBS = ApiPaths.API_BASE + "/jobs/";
    private static final int LENGTH = 8192;
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void aVoiceBecomesItsSpectrum() throws Exception {
        long file = upload(EXAMPLES.resolve("voice.wav"));
        long signal = 0;
        long project = 0;
        String clean = null;
        try {
            JsonNode imported = read(201, sendJson("POST", SIGNALS + ApiPaths.Signals.IMPORT,
                    "{\"fileId\":\"" + file + "\",\"format\":\"WAV\",\"options\":{\"name\":\"it-voice\"}}"));
            signal = imported.get("id").asLong();
            assertEquals(LENGTH, imported.get("length").asInt());
            assertEquals(8000, imported.get("sampleRate").asDouble());

            project = read(201, sendJson("POST", PROJECTS, "{\"name\":\"it-audio\"}")).get("id").asLong();
            String pipeline = PROJECTS + "/" + project + "/pipeline";
            read(200, sendJson("PUT", pipeline, Files.readString(EXAMPLES.resolve("audio-spectrum.json"))));
            String job = read(202, sendJson("POST", pipeline + "/runs", "{\"data\":[{\"ref\":\"signal:" + signal
                    + "\",\"role\":\"input\"}],\"config\":{\"cutoff\":0.5}}")).get("jobId").asText();
            JsonNode result = result(job);

            clean = result.get("saved").get(0).asText().substring("signal:".length());
            assertEquals(LENGTH, read(200, get(SIGNALS + "/" + clean)).get("length").asInt());
            JsonNode spectrum = result.get("outputs").get(0);
            assertEquals("COMPLEX_VECTOR", spectrum.get("type").asText());
            assertEquals(LENGTH, spectrum.get("value").size());
            assertEquals(768, strongest(spectrum.get("value")), "750 Hz, the first formant of an a");
        } finally {
            if (project > 0) {
                assertEquals(204, send("DELETE", PROJECTS + "/" + project).statusCode());
            }
            if (clean != null) {
                assertEquals(204, send("DELETE", SIGNALS + "/" + clean).statusCode());
            }
            if (signal > 0) {
                assertEquals(204, send("DELETE", SIGNALS + "/" + signal).statusCode());
            }
            assertEquals(204, send("DELETE", FILES + "/" + file).statusCode());
        }
    }

    /** Position of the strongest frequency; position 0 is the mean of the signal. */
    private static int strongest(JsonNode spectrum) {
        int best = 1;
        for (int k = 1; k < spectrum.size() / 2; k++) {
            best = magnitude(spectrum.get(k)) > magnitude(spectrum.get(best)) ? k : best;
        }
        return best;
    }

    private static double magnitude(JsonNode complex) {
        return Math.hypot(complex.get(0).asDouble(), complex.get(1).asDouble());
    }

    private static JsonNode result(String job) throws Exception {
        for (int i = 0; i < 300; i++) {
            HttpResponse<String> answer = get(JOBS + job + "/result");
            if (answer.statusCode() != 409) {
                return read(200, answer).get("result");
            }
            Thread.sleep(100);
        }
        throw new AssertionError("job " + job + " does not end");
    }

    private static JsonNode read(int status, HttpResponse<String> answer) throws IOException {
        assertEquals(status, answer.statusCode(), answer.body());
        return JSON.readTree(answer.body());
    }

    private static long upload(Path wav) throws Exception {
        String boundary = "audio-pipeline-it";
        ByteArrayOutputStream form = new ByteArrayOutputStream();
        form.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"voice.wav\"\r\n"
                + "Content-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        form.write(Files.readAllBytes(wav));
        form.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.US_ASCII));
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + FILES))
                .header("Authorization", "Bearer " + token())
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(form.toByteArray())).build();
        return read(201, HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString())).get("id").asLong();
    }
}
