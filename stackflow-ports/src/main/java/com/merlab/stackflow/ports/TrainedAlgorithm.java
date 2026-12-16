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
package com.merlab.stackflow.ports;

import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import java.util.List;

/** An algorithm of MerLabCore that has learned and stays in memory (H2.2, DA-022). Several threads may use it. */
public interface TrainedAlgorithm {

    /**
     * It and what its training gave back.
     *
     * @param outcome as of {@link MerLabCorePort#runAlgorithm}
     */
    record Training(AlgorithmOutcome outcome, TrainedAlgorithm model) {
    }

    /**
     * Calls its methods, such as {@code predict}; one caller after the other.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if an action or its data does not fit
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if MerLabCore cannot calculate with the values
     */
    AlgorithmOutcome run(List<AlgorithmRun.Action> actions);

    /** About how much memory it needs. */
    long bytes();
}
