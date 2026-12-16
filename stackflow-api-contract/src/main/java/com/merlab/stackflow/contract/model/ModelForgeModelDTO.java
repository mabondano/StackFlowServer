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
package com.merlab.stackflow.contract.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import java.util.Map;

/**
 * One model of the Mac mini, as its card describes it ({@code GET /modelforge/models}, DA-023). The model itself stays
 * there. It is not a model of {@code /models}, which belong to this server.
 *
 * <p>Example: {@code {"name":"text-to-sql","version":1,"task":"Questions to SQL","status":"READY",
 * "metrics":{"validSql":0.93},"usedBy":["PegasusRAG"]}}</p>
 *
 * @param name      unique name
 * @param version   number of this version; optional
 * @param task      what it is for
 * @param status    {@code EXPERIMENT}, {@code READY} or {@code RETIRED}
 * @param baseModel the model it was made from; optional
 * @param method    how it was trained, such as {@code LoRA}; optional
 * @param format    format of its files, such as {@code safetensors}; optional
 * @param sizeBytes size of its files; optional
 * @param trainedAt when it was trained, as ModelForge wrote it; optional
 * @param dataset   name of its training data; optional
 * @param metrics   named numbers that say how good it is; possibly empty
 * @param usedBy    who uses it; possibly empty
 * @param notes     free text; optional
 */
public record ModelForgeModelDTO(
        @NotBlank String name,
        @PositiveOrZero Integer version,
        @NotBlank String task,
        @NotBlank @Pattern(regexp = "EXPERIMENT|READY|RETIRED") String status,
        String baseModel,
        String method,
        String format,
        @PositiveOrZero Long sizeBytes,
        String trainedAt,
        String dataset,
        @NotNull Map<String, Double> metrics,
        @NotNull List<String> usedBy,
        String notes) {
}
