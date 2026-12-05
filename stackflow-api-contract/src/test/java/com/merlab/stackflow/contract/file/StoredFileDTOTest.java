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
package com.merlab.stackflow.contract.file;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.common.PageDTO;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StoredFileDTOTest {

    private static final String SHA = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";
    private static final String CREATED = "2026-12-05T12:00:00Z";

    private static StoredFileDTO voice() {
        return new StoredFileDTO("7", "voice.wav", "audio/wav", 352_844, SHA, CREATED, "UPLOAD");
    }

    private static StoredFileDTO withName(String fileName) {
        return new StoredFileDTO("1", fileName, "text/csv", 10, SHA, CREATED, "UPLOAD");
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":\"7\",\"fileName\":\"voice.wav\",\"mediaType\":\"audio/wav\",\"sizeBytes\":352844,"
                + "\"sha256\":\"" + SHA + "\",\"createdAt\":\"2026-12-05T12:00:00Z\",\"origin\":\"UPLOAD\"}";
        assertEquals(voice(), fromJson(json, StoredFileDTO.class));
        assertEquals(json, toJson(voice()));
    }

    @Test
    void pageOfFilesRoundTripsAndIsValid() {
        PageDTO<StoredFileDTO> page = new PageDTO<>(List.of(voice(),
                new StoredFileDTO("8", "chart.png", "image/png", 20_480, SHA, CREATED, "JOB"),
                new StoredFileDTO("9", "EURUSD-H1.csv", "text/csv", 0, SHA, CREATED, "EXPORT"),
                new StoredFileDTO("10", "spectra.h5", "application/x-hdf5", 5_000_000_000L, SHA, CREATED, "UPLOAD")),
                4, 0, 50);
        assertEquals(page, roundTrip(page, new TypeReference<PageDTO<StoredFileDTO>>() {
        }));
        assertValid(page);
    }

    @Test
    void fileNameHasNoDirectory() {
        assertValid(withName("data set (1).csv"));
        for (String name : new String[] {"../etc/passwd", "dir/file.csv", "C:\\temp\\file.csv", "", "n".repeat(256)}) {
            assertEquals(Set.of("fileName"), violatedFields(withName(name)), name);
        }
    }

    @Test
    void mediaTypeAndHashAreChecked() {
        assertEquals(Set.of("mediaType", "sha256"),
                violatedFields(new StoredFileDTO("1", "a.wav", "wav", 1, "ABC", CREATED, "UPLOAD")));
        assertEquals(Set.of("sha256"),
                violatedFields(new StoredFileDTO("1", "a.wav", "audio/wav", 1, SHA.toUpperCase(), CREATED, "UPLOAD")));
    }

    @Test
    void requiredFieldsSizeAndOriginAreChecked() {
        assertEquals(Set.of("id", "fileName", "mediaType", "sizeBytes", "sha256", "createdAt", "origin"),
                violatedFields(new StoredFileDTO(null, null, null, -1, null, null, null)));
        assertEquals(Set.of("origin"),
                violatedFields(new StoredFileDTO("1", "a.wav", "audio/wav", 1, SHA, CREATED, "DOWNLOAD")));
    }
}
