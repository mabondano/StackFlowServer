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
import com.merlab.stackflow.contract.common.ApiPaths;
import org.junit.jupiter.api.Test;

/** Audio from end to end (U1.3) with the files of {@code docs/v2/examples}: a WAV file becomes its spectrum. */
class AudioPipelineIT extends AbstractExampleIT {

    private static final int LENGTH = 8192;

    @Test
    void aVoiceBecomesItsSpectrum() throws Exception {
        long file = upload("voice.wav", "audio/wav");
        long signal = 0;
        long project = 0;
        long clean = 0;
        try {
            JsonNode imported = read(201, sendJson("POST", SIGNALS + ApiPaths.Signals.IMPORT,
                    "{\"fileId\":\"" + file + "\",\"format\":\"WAV\",\"options\":{\"name\":\"it-voice\"}}"));
            signal = imported.get("id").asLong();
            assertEquals(LENGTH, imported.get("length").asInt());
            assertEquals(8000, imported.get("sampleRate").asDouble());

            project = read(201, sendJson("POST", PROJECTS, "{\"name\":\"it-audio\"}")).get("id").asLong();
            JsonNode result = run(project, "audio-spectrum.json", signal, "{\"cutoff\":0.5}");

            clean = Long.parseLong(result.get("saved").get(0).asText().substring("signal:".length()));
            assertEquals(LENGTH, read(200, get(SIGNALS + "/" + clean)).get("length").asInt());
            JsonNode spectrum = result.get("outputs").get(0);
            assertEquals("COMPLEX_VECTOR", spectrum.get("type").asText());
            assertEquals(LENGTH, spectrum.get("value").size());
            assertEquals(768, strongest(spectrum.get("value")), "750 Hz, the first formant of an a");
        } finally {
            delete(PROJECTS, project);
            delete(SIGNALS, clean);
            delete(SIGNALS, signal);
            delete(FILES, file);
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
}
