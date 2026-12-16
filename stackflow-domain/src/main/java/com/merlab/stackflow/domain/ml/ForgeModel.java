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
package com.merlab.stackflow.domain.ml;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The card of one model on the Mac mini (DA-023, step H3.3). It only describes the model; the model stays there. Except
 * {@code name}, {@code task} and {@code status}, everything may be {@code null}.
 *
 * @param name      unique name, such as {@code text-to-sql}
 * @param version   number of this version
 * @param task      what it is for
 * @param status    {@code EXPERIMENT}, {@code READY} or {@code RETIRED}
 * @param baseModel the model it was made from
 * @param method    how it was trained, such as {@code LoRA}
 * @param format    format of its files, such as {@code safetensors}
 * @param sizeBytes size of its files
 * @param trainedAt when it was trained, as ModelForge wrote it
 * @param dataset   name of its training data
 * @param metrics   how good it is; never {@code null}
 * @param usedBy    who uses it; never {@code null}
 * @param notes     free text
 */
public record ForgeModel(String name, Integer version, String task, String status, String baseModel, String method,
        String format, Long sizeBytes, String trainedAt, String dataset, Map<String, Double> metrics,
        List<String> usedBy, String notes) {

    /** The allowed values of {@code status}. */
    public static final List<String> STATUSES = List.of("EXPERIMENT", "READY", "RETIRED");

    public ForgeModel {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(status, "status");
        metrics = metrics == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(metrics));
        usedBy = usedBy == null ? List.of() : List.copyOf(usedBy);
    }
}
