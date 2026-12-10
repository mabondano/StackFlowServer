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
package com.merlab.stackflow.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.domain.job.JobId;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** {@link JobEventBus} (D5.1). */
class JobEventBusTest {

    private static final JobId JOB = JobId.create();

    private final JobEventBus bus = new JobEventBus();
    private final List<String> heard = new ArrayList<>();

    @Test
    void everySubscriberOfTheJobHearsIt() {
        bus.subscribe(JOB, () -> heard.add("a"));
        bus.subscribe(JOB, () -> heard.add("b"));
        bus.subscribe(JobId.create(), () -> heard.add("other job"));
        bus.publish(JOB);
        assertEquals(List.of("a", "b"), heard.stream().sorted().toList());
    }

    @Test
    void aClosedSubscriptionHearsNothingAndLeavesNothing() {
        JobEventBus.Subscription first = bus.subscribe(JOB, () -> heard.add("a"));
        JobEventBus.Subscription second = bus.subscribe(JOB, () -> heard.add("b"));
        first.close();
        first.close();
        bus.publish(JOB);
        assertEquals(List.of("b"), heard);
        second.close();
        bus.publish(JOB);
        assertEquals(List.of("b"), heard);
        assertEquals(0, bus.size());
    }

    /** As a connection does when the job has ended. */
    @Test
    void aSubscriberMayCloseItselfWhileItIsCalled() {
        JobEventBus.Subscription[] own = new JobEventBus.Subscription[1];
        own[0] = bus.subscribe(JOB, () -> {
            heard.add("last");
            own[0].close();
        });
        bus.publish(JOB);
        bus.publish(JOB);
        assertEquals(List.of("last"), heard);
    }

    @Test
    void anErrorDoesNotDisturbTheOthers() {
        Logger log = Logger.getLogger(JobEventBus.class.getName());
        log.setLevel(Level.OFF); // the warning is expected here
        try {
            bus.subscribe(JOB, () -> {
                throw new IllegalStateException("broken");
            });
            bus.subscribe(JOB, () -> heard.add("fine"));
            bus.publish(JOB);
            assertEquals(List.of("fine"), heard);
        } finally {
            log.setLevel(null);
        }
    }
}
