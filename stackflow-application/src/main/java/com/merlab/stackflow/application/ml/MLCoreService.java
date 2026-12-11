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

import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import com.merlab.stackflow.domain.ml.ExampleRun;
import java.util.List;

/** The catalog of MerLabCore (E4.2): what there is, and its demos. Running algorithms comes in E4.7. */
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
