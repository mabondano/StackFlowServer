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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What to run and with what (GSM3.2): the payload of an {@code ML_PIPELINE} job, with the fields of
 * {@code PipelineRunRequestDTO} and the project.
 *
 * @param projectId     project of the pipeline
 * @param version       version to run; {@code null} for the one in use
 * @param data          references of stored data for the stack, the last one on top
 * @param config        named values for the program
 * @param stackSnapshot values below {@code data}, bottom first
 * @param batch         how to calculate in parts (G3.3); {@code null} for everything at once
 */
public record PipelineRunRequest(long projectId, Integer version, List<String> data, Map<String, Object> config,
        List<StackElement> stackSnapshot, BatchConfig batch) {

    public static final String PROJECT_ID = "projectId";
    public static final String VERSION = "version";
    public static final String DATA = "data";
    public static final String REF = "ref";
    public static final String ROLE = "role";
    public static final String CONFIG = "config";
    public static final String STACK_SNAPSHOT = "stackSnapshot";
    public static final String BATCH = "batch";
    public static final String CHUNK_SIZE = "chunkSize";
    public static final String OVERLAP = "overlap";
    public static final String PARALLELISM = "parallelism";
    public static final String TYPE = "type";
    public static final String VALUE = "value";
    public static final String META = "meta";

    private static final String STORED_DATA = "must be stored data: signal:12, dataset:3 or file:7";

    public PipelineRunRequest {
        data = List.copyOf(data);
        config = Collections.unmodifiableMap(new LinkedHashMap<>(config)); // ProgramCheck names a null inside
        stackSnapshot = List.copyOf(stackSnapshot);
    }

    /** Everything at once. */
    public PipelineRunRequest(long projectId, Integer version, List<String> data, Map<String, Object> config,
            List<StackElement> stackSnapshot) {
        this(projectId, version, data, config, stackSnapshot, null);
    }

    /** The same run with a fixed version. */
    public PipelineRunRequest withVersion(Integer fixed) {
        return new PipelineRunRequest(projectId, fixed, data, config, stackSnapshot, batch);
    }

    /** @throws ValidationFailedException (400) if a field is wrong; the detail names it */
    public static PipelineRunRequest of(Map<String, Object> payload) {
        onlyKnown(payload, Set.of(PROJECT_ID, VERSION, DATA, CONFIG, STACK_SNAPSHOT, BATCH), "");
        Long project = number(payload, PROJECT_ID, Long.MAX_VALUE);
        if (project == null) {
            throw invalid(PROJECT_ID, "must not be empty");
        }
        Long version = number(payload, VERSION, Integer.MAX_VALUE);
        List<String> data = new ArrayList<>();
        for (Object one : list(payload, DATA)) {
            data.add(reference(one, DATA + "[" + data.size() + "]"));
        }
        List<StackElement> snapshot = new ArrayList<>();
        for (Object one : list(payload, STACK_SNAPSHOT)) {
            snapshot.add(element(one, STACK_SNAPSHOT + "[" + snapshot.size() + "]"));
        }
        return new PipelineRunRequest(project, version == null ? null : version.intValue(), data,
                map(payload, CONFIG, ""), snapshot, batch(payload.get(BATCH)));
    }

    private static BatchConfig batch(Object value) {
        if (value == null) {
            return null;
        }
        Map<?, ?> fields = object(value, BATCH);
        String at = BATCH + ".";
        onlyKnown(fields, Set.of(CHUNK_SIZE, OVERLAP, PARALLELISM), at);
        int size = between(fields, CHUNK_SIZE, BatchConfig.DEFAULT_CHUNK_SIZE, 1, BatchConfig.MAX_CHUNK_SIZE);
        int overlap = between(fields, OVERLAP, BatchConfig.DEFAULT_OVERLAP, 0, BatchConfig.MAX_CHUNK_SIZE);
        if (overlap >= size) {
            throw invalid(at + OVERLAP, "must be less than chunkSize, which is " + size);
        }
        return new BatchConfig(size, overlap,
                between(fields, PARALLELISM, BatchConfig.DEFAULT_PARALLELISM, 1, BatchConfig.MAX_PARALLELISM));
    }

    private static int between(Map<?, ?> fields, String name, int missing, int least, int most) {
        Object value = fields.get(name);
        if (value == null) {
            return missing;
        }
        if ((value instanceof Integer || value instanceof Long) && ((Number) value).longValue() >= least
                && ((Number) value).longValue() <= most) {
            return ((Number) value).intValue();
        }
        throw invalid(BATCH + "." + name, "must be a whole number from " + least + " to " + most);
    }

    /** The payload of the job. */
    public Map<String, Object> toPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(PROJECT_ID, projectId);
        if (version != null) {
            payload.put(VERSION, version);
        }
        payload.put(DATA, data.stream().map(ref -> Map.of(REF, ref)).toList());
        payload.put(CONFIG, config);
        payload.put(STACK_SNAPSHOT, stackSnapshot.stream().map(PipelineRunRequest::toMap).toList());
        if (batch != null) {
            payload.put(BATCH, Map.of(CHUNK_SIZE, batch.chunkSize(), OVERLAP, batch.overlap(),
                    PARALLELISM, batch.parallelism()));
        }
        return payload;
    }

    /** A stack element in JSON, as in {@code StackElementDTO}. */
    public static Map<String, Object> toMap(StackElement element) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(TYPE, element.type().name());
        map.put(element.isReference() ? REF : VALUE, element.isReference() ? element.ref() : element.value());
        if (!element.meta().isEmpty()) {
            map.put(META, element.meta());
        }
        return map;
    }

    private static String reference(Object one, String at) {
        Map<?, ?> fields = object(one, at);
        onlyKnown(fields, Set.of(REF, ROLE), at + ".");
        if (isStoredData(fields.get(REF))) {
            return (String) fields.get(REF);
        }
        throw invalid(at + "." + REF, STORED_DATA);
    }

    private static boolean isStoredData(Object ref) {
        return ref instanceof String text && PipelineValidator.isStoredData(text);
    }

    private static StackElement element(Object one, String at) {
        Map<?, ?> fields = object(one, at);
        if (fields.get(REF) != null) {
            throw invalid(at + "." + REF, "stored data goes into " + DATA);
        }
        return anyElement(one, at);
    }

    /** A value or a reference of stored data. */
    static StackElement anyElement(Object one, String at) {
        Map<?, ?> fields = object(one, at);
        onlyKnown(fields, Set.of(TYPE, REF, VALUE, META), at + ".");
        ElementType type;
        try {
            type = ElementType.valueOf(String.valueOf(fields.get(TYPE)));
        } catch (IllegalArgumentException e) {
            throw invalid(at + "." + TYPE, "there is no type " + fields.get(TYPE));
        }
        try {
            if (fields.get(REF) != null && !isStoredData(fields.get(REF))) {
                throw invalid(at + "." + REF, STORED_DATA);
            }
            return new StackElement(type, (String) fields.get(REF), fields.get(VALUE), map(fields, META, at + "."));
        } catch (IllegalArgumentException e) {
            throw invalid(at + "." + VALUE, type + ": " + e.getMessage());
        }
    }

    private static void onlyKnown(Map<?, ?> fields, Set<String> known, String at) {
        fields.keySet().stream().filter(name -> !known.contains(name)).findFirst().ifPresent(name -> {
            throw invalid(at + name, "unknown field");
        });
    }

    private static Map<?, ?> object(Object value, String at) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw invalid(at, "must be an object");
    }

    @SuppressWarnings("unchecked") // JSON objects have texts as names
    private static Map<String, Object> map(Map<?, ?> fields, String name, String at) {
        Object value = fields.get(name);
        return value == null ? Map.of() : (Map<String, Object>) object(value, at + name);
    }

    private static List<?> list(Map<?, ?> fields, String name) {
        Object value = fields.get(name);
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            return list;
        }
        throw invalid(name, "must be a list");
    }

    /** @return {@code null} if it is missing */
    private static Long number(Map<?, ?> fields, String name, long largest) {
        Object value = fields.get(name);
        if (value == null) {
            return null;
        }
        if ((value instanceof Integer || value instanceof Long) && ((Number) value).longValue() >= 1
                && ((Number) value).longValue() <= largest) {
            return ((Number) value).longValue();
        }
        throw invalid(name, "must be a whole number from 1");
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
