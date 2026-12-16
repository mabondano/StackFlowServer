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

import com.merlab.stackflow.application.ml.LocalModelService;
import com.merlab.stackflow.application.ml.LocalModelService.Prediction;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.storage.dao.UserDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code ML_PREDICT} (H2.2): a slow prediction. Payload: {@code {"modelId":2,"version":3,"inputs":[{"type":"VECTOR",
 * "value":[8.5,8]}]}}, without {@code version} for the last one. Result: the fields of {@code PredictResultDTO}.
 */
@ApplicationScoped
public class PredictJobHandler implements JobHandler {

    private static final String MODEL_ID = "modelId";
    private static final String VERSION = "version";
    private static final String INPUTS = "inputs";

    /** As in {@code PredictRequestDTO}. */
    private static final int MOST = 64;

    private final LocalModelService models;
    private final UserDao users;

    @Inject
    public PredictJobHandler(LocalModelService models, UserDao users) {
        this.models = models;
        this.users = users;
    }

    @Override
    public JobType type() {
        return JobType.ML_PREDICT;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    /** @param version {@code null} for the last one */
    public static Map<String, Object> toPayload(long modelId, Integer version, List<StackElement> inputs) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(MODEL_ID, modelId);
        if (version != null) {
            payload.put(VERSION, version);
        }
        payload.put(INPUTS, inputs.stream().map(PipelineRunRequest::toMap).toList());
        return payload;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        payload.keySet().stream().filter(name -> !List.of(MODEL_ID, VERSION, INPUTS).contains(name)).findFirst()
                .ifPresent(name -> {
                    throw invalid(name, "unknown field");
                });
        if (number(payload, MODEL_ID, Long.MAX_VALUE) == null) {
            throw invalid(MODEL_ID, "must not be empty");
        }
        number(payload, VERSION, Integer.MAX_VALUE);
        inputs(payload);
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        validate(payload);
        Long version = number(payload, VERSION, Integer.MAX_VALUE);
        Prediction prediction = models.predict(context.username(), LocalModelServiceBean.isAdmin(users, context.username()),
                number(payload, MODEL_ID, Long.MAX_VALUE), version == null ? null : version.intValue(), inputs(payload));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(MODEL_ID, prediction.modelId());
        result.put("modelVersion", prediction.version());
        result.put("outputs", prediction.outputs().stream().map(PipelineRunRequest::toMap).toList());
        result.put("latencyMs", prediction.latencyMs());
        return JobResult.success(result);
    }

    private static List<StackElement> inputs(Map<String, Object> payload) {
        if (!(payload.get(INPUTS) instanceof List<?> given) || given.isEmpty() || given.size() > MOST) {
            throw invalid(INPUTS, "must be a list of 1 to " + MOST + " inputs");
        }
        List<StackElement> inputs = new ArrayList<>();
        for (Object one : given) {
            inputs.add(PipelineRunRequest.anyElement(one, INPUTS + "[" + inputs.size() + "]"));
        }
        return inputs;
    }

    /** @return {@code null} if it is missing */
    private static Long number(Map<String, Object> payload, String name, long largest) {
        Object value = payload.get(name);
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
