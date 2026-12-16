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
package com.merlab.stackflow.contract.rag;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link RagIndexingDTO} and {@link RagExportDTO}. */
class RagIndexingExportDTOTest {

    @Test
    void indexingReadsTheDocumentedJson() {
        RagIndexingDTO indexing = fromJson("{\"collection\":\"bible-es\",\"fileIds\":[\"7\",\"8\"],\"rebuild\":false,"
                + "\"options\":{\"target\":\"HYBRID\"}}", RagIndexingDTO.class);
        assertEquals(new RagIndexingDTO("bible-es", List.of("7", "8"), false, Map.of("target", "HYBRID")), indexing);
        assertEquals(indexing, roundTrip(indexing, RagIndexingDTO.class));
        assertValid(indexing);
        assertFalse(indexing.rebuildOrDefault());
        RagIndexingDTO add = RagIndexingDTO.add("music-scores", "12");
        assertEquals("{\"collection\":\"music-scores\",\"fileIds\":[\"12\"]}", toJson(add));
        assertFalse(add.rebuildOrDefault());
        assertTrue(new RagIndexingDTO("c", List.of("1"), true, null).rebuildOrDefault());
    }

    @Test
    void indexingIsChecked() {
        for (String collection : new String[] {"", "Bible", "-x", "bible es", "../x", "a_b", "a--b", "c".repeat(64)}) {
            assertEquals(Set.of("collection"), violatedFields(RagIndexingDTO.add(collection, "7")), collection);
        }
        assertEquals(Set.of("fileIds"), violatedFields(new RagIndexingDTO("c", List.of(), null, null)));
        assertEquals(Set.of("fileIds"), violatedFields(new RagIndexingDTO("c", null, null, null)));
        assertEquals(Set.of("fileIds"), violatedFields(new RagIndexingDTO("c",
                Collections.nCopies(RagIndexingDTO.MAX_FILES + 1, "7"), null, null)));
        assertValid(new RagIndexingDTO("c", Collections.nCopies(RagIndexingDTO.MAX_FILES, "7"), null, null));
        assertEquals(Set.of("fileIds[1].<list element>"), violatedFields(RagIndexingDTO.add("c", "7", " ")));
    }

    @Test
    void exportRequestAndResponse() {
        RagExportDTO request = fromJson("{\"format\":\"CSV\",\"target\":\"DATASET\",\"name\":\"chapter 9 sources\"}",
                RagExportDTO.class);
        assertEquals(RagExportDTO.request("CSV", "DATASET", "chapter 9 sources"), request);
        assertValid(request);
        RagExportDTO response = request.created("dataset:14");
        assertEquals("{\"format\":\"CSV\",\"target\":\"DATASET\",\"name\":\"chapter 9 sources\",\"ref\":\"dataset:14\"}",
                toJson(response));
        assertEquals(response, roundTrip(response, RagExportDTO.class));
        assertValid(response);
        assertValid(RagExportDTO.request("JSON", "FILE", null).created("file:9"));
    }

    @Test
    void exportIsChecked() {
        assertEquals(Set.of("format", "target", "name"),
                violatedFields(RagExportDTO.request("XML", "SIGNAL", "n".repeat(151))));
        assertEquals(Set.of("format", "target"), violatedFields(RagExportDTO.request(null, "", null)));
        for (String ref : new String[] {"signal:3", "dataset:0", "file:", "dataset:3 "}) {
            assertEquals(Set.of("ref"), violatedFields(RagExportDTO.request("JSON", "FILE", null).created(ref)), ref);
        }
    }
}
