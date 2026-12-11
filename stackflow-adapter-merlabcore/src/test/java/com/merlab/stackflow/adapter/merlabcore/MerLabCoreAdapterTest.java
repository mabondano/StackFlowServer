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
package com.merlab.stackflow.adapter.merlabcore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** {@link MerLabCoreAdapter}: the 41 operations and the health of the real MerLabCore. */
class MerLabCoreAdapterTest {

    private final MerLabCoreAdapter adapter = new MerLabCoreAdapter();

    @Test
    void merLabCoreWorks() {
        assertEquals(EngineHealth.of("merlabcore", HealthState.UP), adapter.health());
    }

    @Test
    void offersEveryRpnOperation() {
        Map<String, OperationDescriptor> byToken = adapter.listRpnOperations().stream()
                .collect(Collectors.toMap(OperationDescriptor::token, Function.identity()));
        assertEquals(41, byToken.size());
        assertEquals(new OperationDescriptor("fft", "fft", "Transform", 1, "Computes the FFT of a signal (radix-2).",
                "sig1 fft", OperationSource.MERLABCORE_RPN, false), byToken.get("fft"));
        assertEquals(List.of("plot", "save"),
                byToken.values().stream().filter(OperationDescriptor::sideEffects).map(OperationDescriptor::token)
                        .sorted().toList());
    }

    /** The catalog has 737 entries: these 442 classes and 295 demos, which come in E4. */
    @Test
    void offersEveryAlgorithmWithoutTheDemos() {
        Map<String, OperationDescriptor> byToken = adapter.listAlgorithms().stream()
                .collect(Collectors.toMap(OperationDescriptor::token, Function.identity()));
        assertEquals(442, byToken.size());
        OperationDescriptor kMeans = byToken.get("com.merlab.signals.ml.KMeansProcessor2");
        assertEquals("KMeansProcessor2", kMeans.name());
        assertEquals(OperationSource.MERLABCORE_ALGORITHM, kMeans.source());
        assertTrue(byToken.keySet().stream().allMatch(token -> token.length() <= 100), "the limit of OperationDTO");
    }

    /** The example of an operation shows as many arguments as it takes. */
    @Test
    void theExamplesAreComplete() {
        for (OperationDescriptor operation : adapter.listRpnOperations()) {
            String example = operation.example().replaceAll("\"[^\"]*\"", "text");
            assertTrue(example.endsWith(operation.token()), example);
            assertEquals(operation.arity() + 1, example.split(" ").length, example);
        }
    }
}
