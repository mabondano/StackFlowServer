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
package com.merlab.stackflow.adapter.jakarta.job;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.job.JobEventDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link JobEventStream} (D5.1): the test runs the tasks itself, so every order can be tried. */
class JobEventStreamTest {

    private final Deque<Runnable> tasks = new ArrayDeque<>();
    private final List<JobEventDTO> stored = new ArrayList<>();
    private String status = "RUNNING";
    private RuntimeException broken;

    private final List<String> sent = new ArrayList<>();
    private Runnable confirm;

    private final JobEventStream stream = new JobEventStream(0, this::read, new JobEventStream.Channel() {
        @Override
        public void send(JobEventsDTO news, Runnable done) {
            sent.add(news.status() + news.events().stream().map(JobEventDTO::sequence).toList());
            confirm = done;
        }

        @Override
        public void end() {
            sent.add("end");
        }

        @Override
        public void fail(RuntimeException error) {
            sent.add(error.getMessage());
        }
    }, tasks::add);

    private JobEventsDTO read(long after) {
        if (broken != null) {
            throw broken;
        }
        List<JobEventDTO> news = stored.stream().filter(event -> event.sequence() > after).toList();
        return new JobEventsDTO("42", status, news.isEmpty() ? after : stored.size(), news);
    }

    private void event() {
        stored.add(new JobEventDTO(stored.size() + 1, "2026-12-10T12:00:00Z", null, "STEP", null));
        stream.signal();
    }

    private void run() {
        while (!tasks.isEmpty()) {
            tasks.poll().run();
        }
    }

    @Test
    void firstTheStateThenOnlyWhatIsNew() {
        stream.signal();
        run();
        assertEquals(List.of("RUNNING[]"), sent);
        confirm.run();
        event();
        run();
        confirm.run();
        stream.signal(); // nothing new
        run();
        event();
        run();
        assertEquals(List.of("RUNNING[]", "RUNNING[1]", "RUNNING[2]"), sent);
    }

    /** One message at a time; what happens meanwhile comes together in the next one. */
    @Test
    void aSlowClientGetsEverythingInFewerMessages() {
        stream.signal();
        run();
        event();
        event();
        event();
        run();
        assertEquals(List.of("RUNNING[]"), sent);
        confirm.run();
        run();
        confirm.run();
        run();
        assertEquals(List.of("RUNNING[]", "RUNNING[1, 2, 3]"), sent);
    }

    @Test
    void afterTheFinalStateComesTheEnd() {
        event();
        status = "COMPLETED";
        stream.signal();
        run();
        assertEquals(List.of("COMPLETED[1]"), sent);
        confirm.run();
        stream.signal();
        run();
        assertEquals(List.of("COMPLETED[1]", "end"), sent);
    }

    @Test
    void anErrorEndsTheStream() {
        broken = new IllegalStateException("database gone");
        stream.signal();
        run();
        stream.signal();
        run();
        assertEquals(List.of("database gone"), sent);
    }
}
