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
package com.merlab.stackflow.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.ports.StreamSourcePort;
import com.merlab.stackflow.storage.file.FileStorageService;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link FileStreamSource} (I4.3). */
class FileStreamSourceTest {

    private static final List<String> CLOSE = List.of("close");

    private final FileStorageService files = mock(FileStorageService.class);
    private final FileStreamSource source = new FileStreamSource(files);

    @BeforeEach
    void aFile() {
        when(files.find(anyLong())).thenThrow(new NotFoundException("no"));
        content("time,close,volume\n2026-11-02T00:00:00Z,1.5,7\n\n2026-11-02T01:00:00Z,1.6,8\n2026-11-02T02:00:00Z,1.7,9\n");
    }

    private void content(String text) {
        org.mockito.Mockito.doReturn(new StoredFile("7", "x.csv", "text/csv", 1, "", null, "UPLOAD", "ada")).when(files)
                .find(7);
        when(files.open(7)).thenAnswer(call -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    private String wrong(Map<String, Object> settings, boolean timed) {
        return assertThrows(ValidationFailedException.class, () -> source.check("ada", settings, timed)).details().get(0)
                .field();
    }

    /** What the stream gets, and at last how it ends. */
    private static final class Stream implements StreamSourcePort.Receiver {

        private final List<String> points = Collections.synchronizedList(new ArrayList<>());
        private final CompletableFuture<String> end = new CompletableFuture<>();
        private int full = 3;

        @Override
        public void point(Long timestamp, List<Double> values) {
            points.add(timestamp + " " + values);
        }

        @Override
        public int room() {
            return full-- > 0 ? 0 : 1;
        }

        @Override
        public void problem(String message) {
            throw new AssertionError(message);
        }

        @Override
        public void ended(String error) {
            end.complete(String.valueOf(error));
        }
    }

    private String play(Stream stream, Map<String, Object> settings) throws Exception {
        source.check("ada", settings, false);
        source.open("ada", settings, stream);
        return stream.end.get(10, TimeUnit.SECONDS);
    }

    @Test
    void theFileComesPointByPoint() throws Exception {
        Stream stream = new Stream();
        assertEquals("null", play(stream, Map.of("fileId", 7, "values", List.of("close", "volume"), "intervalMs", 0)));
        assertEquals(List.of("null [1.5, 7.0]", "null [1.6, 8.0]", "null [1.7, 9.0]"), stream.points);
    }

    @Test
    void withTheSpeedOfTheClock() throws Exception {
        Stream stream = new Stream();
        long start = System.nanoTime();
        assertEquals("null", play(stream, Map.of("fileId", "7", "values", CLOSE, "timeColumn", "time", "speed", 36_000)));
        assertTrue(System.nanoTime() - start >= 199_000_000, "two hours in 0.2 seconds");
        assertEquals(List.of("1793577600000 [1.5]", "1793581200000 [1.6]", "1793584800000 [1.7]"), stream.points);
    }

    @Test
    void aWrongLineTellsWhere() throws Exception {
        content("a;b\n1;2\n3;x\n");
        Stream stream = new Stream();
        assertEquals("Line 3: 'x' is no number", play(stream, Map.of("fileId", 7, "values", List.of("b"), "intervalMs", 0)));
        assertEquals(1, stream.points.size());
        content("a;b\n1;2;3\n");
        assertEquals("Line 2 has 3 values, the header 2",
                play(new Stream(), Map.of("fileId", 7, "values", List.of("b"), "intervalMs", 0)));
    }

    @Test
    void afterClosingNothingComes() throws Exception {
        Stream stream = new Stream();
        source.open("ada", Map.of("fileId", 7, "values", CLOSE, "intervalMs", 3_600_000), stream).close();
        Thread.sleep(100);
        assertTrue(stream.points.size() <= 1);
        assertTrue(!stream.end.isDone());
    }

    @Test
    void wrongSettingsAreNamed() {
        assertEquals("source.fileId", wrong(Map.of("values", CLOSE), false));
        assertEquals("source.fileId", wrong(Map.of("fileId", 8, "values", CLOSE), false));
        assertEquals("source.values", wrong(Map.of("fileId", 7), false));
        assertEquals("source.values", wrong(Map.of("fileId", 7, "values", List.of("price")), false));
        assertEquals("source.timeColumn", wrong(Map.of("fileId", 7, "values", CLOSE), true));
        assertEquals("source.timeColumn", wrong(Map.of("fileId", 7, "values", CLOSE, "timeColumn", "when"), true));
        assertEquals("source.speed", wrong(Map.of("fileId", 7, "values", CLOSE, "speed", 2), false));
        assertEquals("source.intervalMs", wrong(Map.of("fileId", 7, "values", CLOSE, "intervalMs", -1), false));
        assertEquals("source.symbol", wrong(Map.of("fileId", 7, "values", CLOSE, "symbol", "x"), false));
        assertEquals("source.fileId", assertThrows(ValidationFailedException.class,
                () -> source.check("eve", Map.of("fileId", 7, "values", CLOSE), false)).details().get(0).field());
    }
}
