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
package com.merlab.stackflow.storage.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** F3.3: trading candles as a dataset, with the time in milliseconds since 1970. */
class OhlcvImporterTest {

    private static StackElement read(String text, Map<String, Object> options) throws IOException {
        return new OhlcvImporter().read(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)),
                ElementType.DATASET, options);
    }

    private static double ms(String instant) {
        return Instant.parse(instant).toEpochMilli();
    }

    @Test
    void candlesWithVolumeInAnyOrderAndCase() throws IOException {
        StackElement dataset = read("""
                Date,Volume,Open,High,Low,Close
                2026-12-14 10:00,1500,1.0841,1.0850,1.0838,1.0846
                2026-12-14T11:00:00Z,1200,1.0846,1.0849,1.0835,1.0839
                """, Map.of());
        assertEquals(List.of("time", "open", "high", "low", "close", "volume"), dataset.meta().get("columns"));
        assertEquals("ms", dataset.meta().get("timeUnit"));
        List<?> rows = (List<?>) ((Map<?, ?>) dataset.value()).get("inputs");
        assertEquals(List.of(ms("2026-12-14T10:00:00Z"), 1.0841, 1.0850, 1.0838, 1.0846, 1500.0), rows.get(0));
        assertEquals(ms("2026-12-14T11:00:00Z"), ((List<?>) rows.get(1)).get(0));
    }

    @Test
    void timesAsNumbersDatesAndOffsetsWithoutVolume() throws IOException {
        StackElement dataset = read("""
                stamp;open;high;low;close
                1797247200;1;2;0.5;1.5
                1797250800000;1.5;2;1;1.8
                2026-12-15;1.8;1.9;1.7;1.75
                2026-12-15T09:00:00+01:00;1.75;1.8;1.7;1.72
                """, Map.of("delimiter", ";", "timeColumn", "STAMP"));
        assertEquals(List.of("time", "open", "high", "low", "close"), dataset.meta().get("columns"));
        List<?> rows = (List<?>) ((Map<?, ?>) dataset.value()).get("inputs");
        assertEquals(1_797_247_200_000.0, ((List<?>) rows.get(0)).get(0), "seconds");
        assertEquals(1_797_250_800_000.0, ((List<?>) rows.get(1)).get(0), "milliseconds");
        assertEquals(ms("2026-12-15T00:00:00Z"), ((List<?>) rows.get(2)).get(0));
        assertEquals(ms("2026-12-15T08:00:00Z"), ((List<?>) rows.get(3)).get(0));
    }

    @Test
    void whatIsMissingIsSaid() {
        ValidationFailedException time = assertThrows(ValidationFailedException.class,
                () -> read("when,open,high,low,close\n1,1,1,1,1\n", Map.of()));
        assertEquals("options.timeColumn", time.details().get(0).field());
        ValidationFailedException close = assertThrows(ValidationFailedException.class,
                () -> read("time,open,high,low\n1,1,1,1\n", Map.of()));
        assertTrue(close.getMessage().startsWith("The file has no column close"), close.getMessage());
        ValidationFailedException when = assertThrows(ValidationFailedException.class,
                () -> read("time,open,high,low,close\nyesterday,1,1,1,1\n", Map.of()));
        assertTrue(when.getMessage().startsWith("Line 2: the time 'yesterday'"), when.getMessage());
        assertThrows(ValidationFailedException.class, () -> new OhlcvImporter().read(
                new ByteArrayInputStream(new byte[0]), ElementType.SIGNAL, Map.of()));
    }
}
