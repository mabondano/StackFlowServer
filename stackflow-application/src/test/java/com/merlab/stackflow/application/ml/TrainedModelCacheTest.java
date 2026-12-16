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
package com.merlab.stackflow.application.ml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.ports.TrainedAlgorithm;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

/** {@link TrainedModelCache}: what stays, what goes, and that nothing is trained twice. */
class TrainedModelCacheTest {

    private record Model(long bytes) implements TrainedAlgorithm {

        @Override
        public AlgorithmOutcome run(List<AlgorithmRun.Action> actions) {
            throw new UnsupportedOperationException();
        }
    }

    private final List<Long> trained = new ArrayList<>();
    private long limit = 100;
    private final TrainedModelCache cache = new TrainedModelCache(() -> limit);

    private TrainedAlgorithm use(long id, long bytes) {
        return cache.get(id, () -> {
            trained.add(id);
            return new Model(bytes);
        });
    }

    @Test
    void theOneThatNobodyUsesGoesFirst() {
        TrainedAlgorithm first = use(1, 40);
        use(2, 40);
        assertSame(first, use(1, 40));
        use(3, 40); // 2 is the oldest one now
        assertEquals(2, cache.size());
        use(1, 40);
        use(3, 40);
        assertEquals(List.of(1L, 2L, 3L), trained);
        use(2, 40);
        assertEquals(List.of(1L, 2L, 3L, 2L), trained);
    }

    @Test
    void aModelThatIsTooLargeIsUsedButNotKept() {
        assertEquals(101, use(1, 101).bytes());
        assertEquals(0, cache.size());
        limit = 0;
        use(2, 1);
        assertEquals(0, cache.size());
    }

    @Test
    void aFailedTrainingLeavesNothing() {
        assertThrows(IllegalStateException.class, () -> cache.get(1, () -> {
            throw new IllegalStateException("no");
        }));
        assertEquals(0, cache.size());
        use(1, 10);
        assertEquals(1, cache.size());
    }

    @Test
    void manyCallersTrainItOnce() {
        ExecutorService threads = Executors.newFixedThreadPool(8);
        try {
            List<CompletableFuture<TrainedAlgorithm>> all = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                all.add(CompletableFuture.supplyAsync(() -> use(7, 10), threads));
            }
            TrainedAlgorithm one = all.get(0).join();
            all.forEach(other -> assertSame(one, other.join()));
            assertEquals(List.of(7L), trained);
        } finally {
            threads.shutdownNow();
        }
    }
}
