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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.pipeline.WindowSpec.Unit;
import com.merlab.stackflow.ports.StreamSourcePort;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.entity.StreamResults;
import jakarta.enterprise.event.Event;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link StreamProcessorServiceBean} (I1.3): the start of the server and a full buffer; the rest with the database. */
class StreamProcessorServiceBeanTest {

    private final StreamDao dao = mock(StreamDao.class);
    private final PipelineExecutor pipeline = mock(PipelineExecutor.class);
    private final Queue<Runnable> waiting = new ArrayDeque<>();
    private final Source source = new Source();
    private StreamProcessorServiceBean processor;

    /** A source in the hands of the test. */
    private final class Source implements StreamSourcePort {

        private Receiver receiver;
        private Object settings;
        private int closed;

        @Override
        public String type() {
            return "TEST";
        }

        @Override
        public void check(String username, Map<String, Object> settings, boolean timed) {
            // always right
        }

        @Override
        public Connection open(String username, Map<String, Object> settings, Receiver receiver) {
            this.receiver = receiver;
            this.settings = username + settings;
            return () -> closed++;
        }
    }

    @BeforeEach
    void theServerStarts() {
        start("REST");
    }

    @SuppressWarnings("unchecked")
    private void start(String type) {
        StreamServiceBean streams = mock(StreamServiceBean.class);
        StreamLimitsBean limits = mock(StreamLimitsBean.class);
        SavedStream stream = new SavedStream(3, new StreamContent("prices", null, type, "TUMBLING",
                new WindowSpec(Unit.COUNT, 2, 2), 4, 1, Map.of(), 7, Map.of("symbol", "EUR/USD")), "RUNNING", null,
                7, 14, 0, 1, null);
        when(streams.leftRunning()).thenReturn(List.of(stream));
        when(streams.creator(stream)).thenReturn("ada");
        when(limits.bufferPoints()).thenReturn(3);
        when(pipeline.run(eq("ada"), any(), any())).thenReturn(new PipelineRun(4, 1, new PipelineDefinition(List.of()),
                Map.of(), List.of(), new PipelineOutcome(List.of(), Map.of(), List.of())));
        processor = new StreamProcessorServiceBean(streams, dao, pipeline, limits,
                new StreamSources(List.of(source)), new StreamResultBus(),
                mock(Event.class), waiting::add);
        processor.resume();
    }

    private void work() {
        while (!waiting.isEmpty()) {
            waiting.remove().run();
        }
    }

    @Test
    void aRunningStreamGoesOnAndAFullBufferLosesTheOldest() {
        when(dao.saveResult(any(), anyLong(), anyLong())).thenReturn(true);
        processor.accept(3, "REST", Collections.nCopies(5, new StreamPoint(null, List.of(1.0))));
        assertEquals(1, waiting.size());
        work();
        ArgumentCaptor<StreamResults> result = ArgumentCaptor.forClass(StreamResults.class);
        verify(dao).saveResult(result.capture(), eq(16L), eq(2L));
        assertEquals(List.of(7L, 14L, 16L), List.of(result.getValue().getWindowIndex(),
                result.getValue().getWindowStart(), result.getValue().getWindowEnd()));
    }

    @Test
    void anUnexpectedErrorEndsTheStream() {
        when(dao.saveResult(any(), anyLong(), anyLong())).thenThrow(new RuntimeException("database is gone"));
        processor.accept(3, "REST", Collections.nCopies(2, new StreamPoint(null, List.of(1.0))));
        work();
        verify(dao).setState(3, "FAILED", "Unexpected error in window 7; the server log has the cause.");
    }

    @Test
    void aSourceFeedsItsStreamToTheEnd() {
        when(dao.saveResult(any(), anyLong(), anyLong())).thenReturn(true);
        start("TEST");
        assertEquals("ada{symbol=EUR/USD}", source.settings);
        assertEquals(3, source.receiver.room());
        for (double value : new double[] {1, 2, 3}) {
            source.receiver.point(null, List.of(value));
        }
        assertEquals(0, source.receiver.room());
        source.receiver.ended(null);
        assertEquals(0, source.closed);
        work();
        verify(dao).saveResult(any(), eq(16L), eq(0L)); // the points that waited are calculated
        verify(dao).setState(3, "STOPPED", null);
        assertEquals(1, source.closed);
        assertThrows(ConflictException.class, () -> processor.accept(3, "TEST", List.of()));
    }

    @Test
    void aProblemOfTheSourceIsShownAndAnErrorEndsTheStream() {
        start("TEST");
        source.receiver.problem("no connection");
        verify(dao).setState(3, "RUNNING", "no connection");
        source.receiver.problem(null);
        verify(dao).setState(3, "RUNNING", null);
        source.receiver.ended("unknown symbol");
        verify(dao).setState(3, "FAILED", "unknown symbol");
        assertEquals(1, source.closed);
        source.receiver.problem("too late");
        source.receiver.point(null, List.of(1.0));
        assertEquals(0, waiting.size());
    }
}
