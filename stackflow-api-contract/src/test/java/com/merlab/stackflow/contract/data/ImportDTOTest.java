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
package com.merlab.stackflow.contract.data;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ImportDTOTest {

    @Test
    void readsTheDocumentedJsonShape() {
        ImportDTO wav = new ImportDTO("7", "WAV", Map.of("name", "voice", "channel", 0));
        assertEquals(wav, fromJson("{\"fileId\":\"7\",\"format\":\"WAV\",\"options\":{\"name\":\"voice\",\"channel\":0}}",
                ImportDTO.class));
        assertEquals(wav, roundTrip(wav, ImportDTO.class));
        assertValid(wav);
    }

    @Test
    void optionsAreOptional() {
        ImportDTO ohlcv = fromJson("{\"fileId\":\"9\",\"format\":\"OHLCV_CSV\"}", ImportDTO.class);
        assertEquals(new ImportDTO("9", "OHLCV_CSV", null), ohlcv);
        assertEquals("{\"fileId\":\"9\",\"format\":\"OHLCV_CSV\"}", toJson(ohlcv));
        assertValid(ohlcv);
    }

    @Test
    void everyFormatIsAccepted() {
        for (String format : ImportDTO.SIGNAL_FORMATS) {
            assertValid(new ImportDTO("1", format, null));
        }
        for (String format : ImportDTO.DATASET_FORMATS) {
            assertValid(new ImportDTO("1", format, null));
        }
        assertValid(new ImportDTO("1", "LINES", null)); // of a plugin
    }

    @Test
    void formatListsMatchTheDesign() {
        Set<String> all = Set.of("WAV", "CSV", "OHLCV_CSV", "JSON", "HDF5", "IMAGE");
        Set<String> union = new HashSet<>(ImportDTO.SIGNAL_FORMATS);
        union.addAll(ImportDTO.DATASET_FORMATS);
        assertEquals(all, union);
        assertTrue(new ImportDTO("1", "WAV", null).signalFormat());
        assertFalse(new ImportDTO("1", "WAV", null).datasetFormat());
        assertTrue(new ImportDTO("1", "OHLCV_CSV", null).datasetFormat());
        assertFalse(new ImportDTO("1", "OHLCV_CSV", null).signalFormat());
        assertTrue(new ImportDTO("1", "CSV", null).signalFormat() && new ImportDTO("1", "CSV", null).datasetFormat());
        assertFalse(new ImportDTO("1", null, null).signalFormat());
    }

    @Test
    void unknownOrMissingValuesAreRejected() {
        for (String format : new String[] {"wav", "2D", "A B", ""}) {
            assertEquals(Set.of("format"), violatedFields(new ImportDTO("1", format, null)), format);
        }
        assertEquals(Set.of("fileId", "format"), violatedFields(new ImportDTO(" ", null, null)));
    }
}
