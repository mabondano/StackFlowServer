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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.pipeline.WindowSpec.Unit;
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
    private StreamProcessorServiceBean processor;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void theServerStarts() {
        StreamServiceBean streams = mock(StreamServiceBean.class);
        StreamLimitsBean limits = mock(StreamLimitsBean.class);
        SavedStream stream = new SavedStream(3, new StreamContent("prices", null, "REST", "TUMBLING",
                new WindowSpec(Unit.COUNT, 2, 2), 4, 1, Map.of(), 7), "RUNNING", null, 7, 14, 0, 1, null);
        when(streams.leftRunning()).thenReturn(List.of(stream));
        when(streams.creator(stream)).thenReturn("ada");
        when(limits.bufferPoints()).thenReturn(3);
        when(pipeline.run(eq("ada"), any(), any())).thenReturn(new PipelineRun(4, 1, new PipelineDefinition(List.of()),
                Map.of(), List.of(), new PipelineOutcome(List.of(), Map.of(), List.of())));
        processor = new StreamProcessorServiceBean(streams, dao, pipeline, limits, new StreamResultBus(), mock(Event.class),
                waiting::add);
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
}
