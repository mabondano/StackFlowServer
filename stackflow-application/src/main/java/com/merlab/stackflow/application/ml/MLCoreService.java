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

import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.ports.TrainedAlgorithm;
import java.util.List;
import java.util.Optional;

/** The catalog of MerLabCore (E4.2): what there is, its demos, and its algorithms with the data of the user (E4.9). */
public interface MLCoreService {

    /** The whole catalog, also the demos that only run in the IDE. */
    List<CatalogEntry> catalog(CatalogQuery query);

    /** The algorithms to use with own data. */
    List<CatalogEntry> algorithms(CatalogQuery query);

    /** The classes that help the algorithms. */
    List<CatalogEntry> components(CatalogQuery query);

    /** The demos that this server can run. */
    List<CatalogEntry> examples(CatalogQuery query);

    /**
     * One algorithm or component.
     *
     * @param id in any case
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is none; demos are not found here
     */
    CatalogEntry algorithm(String id);

    /**
     * What an algorithm asks for; empty for a component.
     *
     * @param id in any case
     * @throws com.merlab.stackflow.domain.error.NotFoundException like {@link #algorithm}
     */
    Optional<AlgorithmShape> shape(String id);

    /**
     * Checks a run without calculating.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is no such algorithm
     * @throws com.merlab.stackflow.domain.error.AlgorithmNotExecutableException if this server cannot run it
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if a value does not fit; the detail says where
     */
    void checkAlgorithm(AlgorithmRun run);

    /**
     * Runs an algorithm and waits for it; only for the job {@code ML_ALGORITHM}. Throws what {@link #checkAlgorithm} does.
     *
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if MerLabCore cannot calculate with the values
     */
    AlgorithmOutcome runAlgorithm(AlgorithmRun run);

    /** As {@link #runAlgorithm}, but the algorithm stays in memory with what it has learned (H2.2). */
    TrainedAlgorithm.Training trainAlgorithm(AlgorithmRun run);

    /**
     * One demo that this server can run.
     *
     * @param key in any case
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is none
     * @throws com.merlab.stackflow.domain.error.AlgorithmNotExecutableException if it only runs in the IDE
     */
    CatalogEntry example(String key);

    /**
     * Runs a demo and waits for it; only for the job {@code ML_EXAMPLE}.
     *
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if it fails; the message says why
     */
    ExampleRun runExample(String key);
}
