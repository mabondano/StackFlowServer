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
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.BatchConfig;
import com.merlab.stackflow.pipeline.BatchProcessorService;
import com.merlab.stackflow.pipeline.StepFailedException;
import com.merlab.stackflow.pipeline.StepListener;
import com.merlab.stackflow.ports.MerLabCorePort;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** {@link BatchProcessorService} (G3.2) with the real MerLabCore: the parts give the same as the whole. */
@QuarkusTest
class BatchProcessorTest {

    private static final StepListener NOBODY = new StepListener() {
        @Override
        public void started(int index, PipelineStep step) {
            // not needed
        }

        @Override
        public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved) {
            // not needed
        }

        @Override
        public void failed(int index, PipelineStep step, String message) {
            // not needed
        }

        @Override
        public boolean isStopped() {
            return false;
        }
    };

    @Inject
    BatchProcessorService batch;

    @Inject
    MerLabCorePort merLabCore;

    private static StackElement noise(int length) {
        return StackElement.signal(new Random(42).doubles(length).boxed().toList());
    }

    private List<?> parts(StackElement data, String program, BatchConfig config) {
        List<StackElement> stack = batch.run(new PipelineDefinition(List.of(PipelineStep.of(StepKind.RPN, program))),
                List.of(data), Map.of(), config, null, NOBODY).stack();
        assertEquals(1, stack.size());
        return (List<?>) stack.get(0).value();
    }

    private List<?> whole(StackElement data, String program) {
        return (List<?>) merLabCore.evaluate(List.of(program.split(" ")), List.of(data), Map.of()).stack().get(0).value();
    }

    /** As a whole there is no room for the window next to the signal, so the expected values come from the definition. */
    @Test
    void aMillionValues() {
        StackElement data = noise(1_000_000);
        assertThrows(ValidationFailedException.class, () -> whole(data, "5 movavg"));
        List<?> values = (List<?>) data.value();
        List<?> means = parts(data, "5 movavg", new BatchConfig(30_000, 4, 4));
        assertEquals(1_000_000, means.size());
        assertEquals(values.subList(0, 4), means.subList(0, 4));
        for (int i = 4; i < values.size(); i++) {
            double sum = 0;
            for (int j = i - 4; j <= i; j++) {
                sum += (Double) values.get(j);
            }
            assertEquals(sum / 5, means.get(i));
        }
    }

    @Test
    void theOverlapIsWhatTheOperationNeeds() {
        StackElement data = noise(1_000);
        BatchConfig config = new BatchConfig(64, 12, 3);
        for (String program : List.of("deriv", "2 gsmooth", "3 movavg deriv", "2 *", "0.2 0.8 clamp", "0.5 true scale")) {
            assertEquals(whole(data, program), parts(data, program, config), program);
        }
        assertEquals("every part gives 12 values less than it gets; batch.overlap must be at least 12",
                assertThrows(RuntimeException.class, () -> parts(data, "2 gsmooth", new BatchConfig(64, 11, 1)))
                        .getMessage());
    }

    /** It remembers all values before, less and less: the overlap makes the difference as small as one likes. */
    @Test
    void aFilterNeedsSomeValuesToStart() {
        StackElement data = noise(1_000);
        List<?> whole = whole(data, "0.2 lpf");
        assertEquals(0, distance(whole, parts(data, "0.2 lpf", new BatchConfig(200, 150, 2))), 1e-12);
        assertEquals(true, distance(whole, parts(data, "0.2 lpf", new BatchConfig(200, 0, 2))) > 0.01);
    }

    private static double distance(List<?> a, List<?> b) {
        assertEquals(a.size(), b.size());
        double most = 0;
        for (int i = 0; i < a.size(); i++) {
            most = Math.max(most, Math.abs((Double) a.get(i) - (Double) b.get(i)));
        }
        return most;
    }

    @Test
    void theReasonNamesThePart() {
        StepFailedException e = assertThrows(StepFailedException.class,
                () -> parts(noise(100), "7 lpf", new BatchConfig(50, 0, 1)));
        assertEquals("part 1 of 2 (values 0 to 49): steps[0] 7 lpf: ", e.getMessage().substring(0, 46));
    }
}
