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

import com.merlab.stackflow.application.ml.LocalModelService.Order;
import com.merlab.stackflow.application.ml.LocalModelService.Trained;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.ports.SignalStore;
import com.merlab.stackflow.ports.StoredData;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * {@code ML_ALGORITHM} (E4.9, DA-012): runs an algorithm of MerLabCore with the data of the user. Several run at the same
 * time.
 *
 * <p>Payload: the id and the fields of {@code AlgorithmRunDTO} without {@code mode}, such as {@code {"algorithm":
 * "com.merlab.signals.ml.KMeansProcessor2","params":{…},"actions":[{"name":"fit","data":{…}}]}}. Result, with the fields
 * of {@code AlgorithmResultDTO}: {@code {"success":true,"results":[…],"state":{…}}}, and {@code saved} with
 * the references of the signals that it was asked to store. Instead of a list of numbers, {@code "signal:12"} takes a stored
 * signal of the user.</p>
 *
 * <p>With {@code modelId} it trains a model instead (H2.2, DA-022): {@code {"modelId":2,"datasetRef":"dataset:3",
 * "params":{…}}}, as in {@link LocalModelService.Order}. Result: {@code {"modelId":2,"modelVersion":1,"fileId":"12",
 * "metrics":{…}}}.</p>
 */
@ApplicationScoped
public class AlgorithmJobHandler implements JobHandler {

    public static final String ALGORITHM = "algorithm";
    public static final String CREATE = "create";
    public static final String PARAMS = "params";
    public static final String ACTIONS = "actions";
    public static final String NAME = "name";
    public static final String DATA = "data";
    public static final String TRAINER = "trainer";
    public static final String TRAINER_PARAMS = "trainerParams";
    public static final String ERROR_EVERY = "errorEvery";
    public static final String MODEL_ID = "modelId";
    public static final String DATASET_REF = "datasetRef";

    private static final Pattern SIGNAL = Pattern.compile("signal:[1-9][0-9]{0,17}");

    private final MLCoreService mlCore;
    private final SignalStore signals;
    private final LocalModelService models;
    private final StoredData data;

    @Inject
    public AlgorithmJobHandler(MLCoreService mlCore, SignalStore signals, LocalModelService models,
            StoredData data) {
        this.mlCore = mlCore;
        this.signals = signals;
        this.models = models;
        this.data = data;
    }

    @Override
    public JobType type() {
        return JobType.ML_ALGORITHM;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        if (payload.containsKey(MODEL_ID)) {
            modelId(payload);
            toOrder(payload);
        } else {
            mlCore.checkAlgorithm(withSignals(toRun(payload), ref -> List.of(0.0))); // nobody has asked for the values yet
        }
    }

    /** The payload that trains a model. */
    public static Map<String, Object> toPayload(long modelId, Order order) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(MODEL_ID, modelId);
        payload.put(DATASET_REF, order.datasetRef());
        putIfThere(payload, ALGORITHM, order.algorithm());
        putIfThere(payload, PARAMS, order.params());
        return payload;
    }

    private static Order toOrder(Map<String, Object> payload) {
        onlyKnown(payload, Set.of(MODEL_ID, DATASET_REF, ALGORITHM, PARAMS), "payload");
        return new Order(text(payload, DATASET_REF, "payload"), read(payload, ALGORITHM, String.class, "a text", "payload"),
                values(payload, PARAMS, "payload"));
    }

    private static long modelId(Map<String, Object> payload) {
        if (payload.get(MODEL_ID) instanceof Number number && number.longValue() > 0) {
            return number.longValue();
        }
        throw invalid("payload." + MODEL_ID, "must be the id of a model");
    }

    private JobResult train(Map<String, Object> payload, JobContext context) {
        long id = modelId(payload);
        context.emit(JobEvent.of(Instant.now(), "model:" + id, "STARTED", null));
        Trained trained = models.train(context.username(), id, toOrder(payload), context::isCancellationRequested);
        context.emit(JobEvent.of(Instant.now(), "model:" + id, "COMPLETED", "version " + trained.version()));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(MODEL_ID, id);
        result.put("modelVersion", trained.version());
        result.put("fileId", String.valueOf(trained.fileId()));
        result.put("metrics", trained.metrics());
        return JobResult.success(result);
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        if (payload.containsKey(MODEL_ID)) {
            return train(payload, context);
        }
        AlgorithmRun run = withSignals(toRun(payload), ref -> data.load(context.username(), ref).value());
        context.emit(JobEvent.of(Instant.now(), run.algorithm(), "STARTED", null));
        AlgorithmOutcome outcome = mlCore.runAlgorithm(run);
        context.emit(JobEvent.of(Instant.now(), run.algorithm(), "COMPLETED", null));

        List<Map<String, Object>> results = new ArrayList<>();
        for (AlgorithmOutcome.ActionResult action : outcome.results()) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("name", action.name());
            putIfThere(result, "value", action.value());
            putIfThere(result, "errors", action.errors());
            results.add(result);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("results", results);
        result.put("state", outcome.state());
        if (!outcome.toSave().isEmpty()) {
            result.put("saved", signals.together(() -> outcome.toSave().stream()
                    .map(signal -> signals.save(context.username(), signal)).toList()));
        }
        return JobResult.success(result);
    }

    /** A value {@code "signal:12"} becomes the numbers of that stored signal. */
    private static AlgorithmRun withSignals(AlgorithmRun run, Function<String, Object> values) {
        return new AlgorithmRun(run.algorithm(), run.create(), withSignals(run.params(), values),
                run.actions().stream().map(action -> new AlgorithmRun.Action(action.name(),
                        withSignals(action.data(), values), action.trainer(), action.trainerParams(),
                        action.errorEvery())).toList());
    }

    private static Map<String, Object> withSignals(Map<String, Object> given, Function<String, Object> values) {
        if (given == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>(given);
        result.replaceAll((name, value) -> value instanceof String text && SIGNAL.matcher(text).matches()
                ? values.apply(text) : value);
        return result;
    }

    private static void putIfThere(Map<String, Object> map, String name, Object value) {
        if (value != null) {
            map.put(name, value);
        }
    }

    /** The payload as a run; also for the steps of a pipeline (GSM2.1). */
    public static AlgorithmRun toRun(Map<String, Object> payload) {
        onlyKnown(payload, Set.of(ALGORITHM, CREATE, PARAMS, ACTIONS), "payload");
        List<AlgorithmRun.Action> actions = new ArrayList<>();
        List<?> given = read(payload, ACTIONS, List.class, "a list", "payload");
        for (Object one : given == null ? List.of() : given) {
            actions.add(toAction(one, ACTIONS + "[" + actions.size() + "]"));
        }
        return new AlgorithmRun(text(payload, ALGORITHM, "payload"), read(payload, CREATE, String.class, "a text", "payload"),
                values(payload, PARAMS, "payload"), actions);
    }

    private static AlgorithmRun.Action toAction(Object value, String at) {
        if (!(value instanceof Map<?, ?> fields)) {
            throw invalid(at, "must be an object with the field " + NAME);
        }
        onlyKnown(fields, Set.of(NAME, DATA, TRAINER, TRAINER_PARAMS, ERROR_EVERY), at);
        return new AlgorithmRun.Action(text(fields, NAME, at), values(fields, DATA, at),
                read(fields, TRAINER, String.class, "a text", at), values(fields, TRAINER_PARAMS, at),
                read(fields, ERROR_EVERY, Integer.class, "a whole number", at));
    }

    private static void onlyKnown(Map<?, ?> fields, Set<String> known, String at) {
        fields.keySet().stream().filter(name -> !known.contains(name)).findFirst().ifPresent(name -> {
            throw invalid(at + "." + name, "unknown field");
        });
    }

    private static String text(Map<?, ?> fields, String name, String at) {
        String text = read(fields, name, String.class, "a text", at);
        if (text == null || text.isBlank()) {
            throw invalid(at + "." + name, "must not be empty");
        }
        return text;
    }

    @SuppressWarnings("unchecked") // JSON objects have texts as names
    private static Map<String, Object> values(Map<?, ?> fields, String name, String at) {
        return read(fields, name, Map.class, "an object", at);
    }

    /** @return {@code null} if it is missing */
    private static <T> T read(Map<?, ?> fields, String name, Class<T> type, String expected, String at) {
        Object value = fields.get(name);
        if (value != null && !type.isInstance(value)) {
            throw invalid(at + "." + name, "must be " + expected);
        }
        return type.cast(value);
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
