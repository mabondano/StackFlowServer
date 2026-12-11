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
package com.merlab.stackflow.adapter.jakarta.ml;

import com.merlab.stackflow.application.ml.AlgorithmJobHandler;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.ml.AlgorithmActionDTO;
import com.merlab.stackflow.contract.ml.AlgorithmActionResultDTO;
import com.merlab.stackflow.contract.ml.AlgorithmCallDTO;
import com.merlab.stackflow.contract.ml.AlgorithmDTO;
import com.merlab.stackflow.contract.ml.AlgorithmInputDTO;
import com.merlab.stackflow.contract.ml.AlgorithmResultDTO;
import com.merlab.stackflow.contract.ml.AlgorithmRunDTO;
import com.merlab.stackflow.contract.ml.ExampleDTO;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** {@code /ml} (E4.3): parameters → {@link CatalogQuery}, {@code domain.ml} → DTOs. Pure Java (R8). */
public final class AlgorithmMapper {

    private AlgorithmMapper() {
    }

    /** An empty parameter does not filter (Swagger UI may send one). */
    public static CatalogQuery toQuery(String text, String category, String status) {
        return new CatalogQuery(filled(text), filled(category), filled(status));
    }

    public static AlgorithmDTO toDTO(CatalogEntry entry) {
        return new AlgorithmDTO(entry.id(), entry.aliases(), entry.name(), entry.category(), entry.description(),
                entry.status(), entry.parameters(), entry.executable());
    }

    /** @param shape what it asks for; empty for a component */
    public static AlgorithmDTO toDTO(CatalogEntry entry, Optional<AlgorithmShape> shape) {
        return new AlgorithmDTO(entry.id(), entry.aliases(), entry.name(), entry.category(), entry.description(),
                entry.status(), entry.parameters(), entry.executable(),
                shape.map(one -> one.create().stream()
                        .map(call -> new AlgorithmCallDTO(call.name(), toInputs(call.inputs()), null, null)).toList())
                        .orElse(null),
                shape.map(one -> one.actions().stream().map(call -> new AlgorithmCallDTO(call.name(), null,
                        toInputs(call.inputs()), call.trainerInputs().isEmpty() ? null : toInputs(call.trainerInputs())))
                        .toList()).orElse(null));
    }

    private static List<AlgorithmInputDTO> toInputs(List<AlgorithmShape.Input> inputs) {
        return inputs.stream().map(input -> new AlgorithmInputDTO(input.name(), input.type())).toList();
    }

    /** The payload of the job {@code ML_ALGORITHM}; a missing field stays out. */
    public static Map<String, Object> toPayload(String algorithm, AlgorithmRunDTO run) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(AlgorithmJobHandler.ALGORITHM, algorithm);
        putIfThere(payload, AlgorithmJobHandler.CREATE, filled(run.create()));
        putIfThere(payload, AlgorithmJobHandler.PARAMS, run.params());
        payload.put(AlgorithmJobHandler.ACTIONS, run.actions() == null ? List.of()
                : run.actions().stream().map(AlgorithmMapper::toPayload).toList());
        return payload;
    }

    private static Map<String, Object> toPayload(AlgorithmActionDTO action) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(AlgorithmJobHandler.NAME, action.name().trim());
        putIfThere(payload, AlgorithmJobHandler.DATA, action.data());
        putIfThere(payload, AlgorithmJobHandler.TRAINER, filled(action.trainer()));
        putIfThere(payload, AlgorithmJobHandler.TRAINER_PARAMS, action.trainerParams());
        putIfThere(payload, AlgorithmJobHandler.ERROR_EVERY, action.errorEvery());
        return payload;
    }

    private static void putIfThere(Map<String, Object> map, String name, Object value) {
        if (value != null) {
            map.put(name, value);
        }
    }

    public static ExampleDTO toExampleDTO(CatalogEntry entry) {
        return new ExampleDTO(entry.id(), entry.category(), entry.description());
    }

    /** One page of all that was found. */
    public static <T> PageDTO<T> toPage(List<CatalogEntry> found, Function<CatalogEntry, T> converter, int offset,
            int limit) {
        return new PageDTO<>(found.stream().skip(offset).limit(limit).map(converter).toList(), found.size(), offset, limit);
    }

    /** @param value result of the job {@code ML_EXAMPLE} or {@code ML_ALGORITHM}, a map with the fields of the DTO */
    @SuppressWarnings("unchecked") // the job handlers write exactly these types
    public static AlgorithmResultDTO toResultDTO(Object value) {
        Map<?, ?> result = (Map<?, ?>) value;
        return new AlgorithmResultDTO(Boolean.TRUE.equals(result.get("success")), (String) result.get("consoleOutput"),
                (String) result.get("chartHtml"),
                result.get("results") instanceof List<?> actions ? actions.stream().map(one -> (Map<?, ?>) one)
                        .map(one -> new AlgorithmActionResultDTO((String) one.get("name"), one.get("value"),
                                (List<Double>) one.get("errors"))).toList() : null,
                (Map<String, Object>) result.get("state"), (List<String>) result.get("saved"));
    }

    private static String filled(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
