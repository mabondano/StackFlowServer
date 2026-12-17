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
import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.application.ml.ModelService;
import com.merlab.stackflow.application.ml.TrainedModelCache;
import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.TrainedAlgorithm;
import com.merlab.stackflow.ports.TrainedAlgorithm.Training;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import com.merlab.stackflow.storage.file.FileStorageService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/** {@link LocalModelService}. It calculates without a transaction; {@link ModelService} stores what comes out. */
@ApplicationScoped
public class LocalModelServiceBean implements LocalModelService {

    private static final Logger LOG = Logger.getLogger(LocalModelServiceBean.class.getName());

    private static final String MERLABCORE = "MERLABCORE";
    private static final String TRAINING = "TRAINING";

    private final ModelService models;
    private final MLCoreService mlCore;
    private final DataManagerService data;
    private final FileStorageService files;
    private final UserDao users;
    private final ConfigProvider config;
    private final PipelineValidator validator;
    private final TrainedModelCache cache;

    @Inject
    public LocalModelServiceBean(ModelService models, MLCoreService mlCore, MerLabCorePort merLabCore,
            DataManagerService data, FileStorageService files, UserDao users, ConfigProvider config) {
        this.models = models;
        this.mlCore = mlCore;
        this.data = data;
        this.files = files;
        this.users = users;
        this.config = config;
        this.validator = new PipelineValidator(merLabCore::listRpnOperations, mlCore, null);
        this.cache = new TrainedModelCache(this::maxBytes);
    }

    @Override
    public void check(String username, boolean admin, long id, Order order) {
        recipe(username, admin, id, order);
    }

    private ModelRecipe recipe(String username, boolean admin, long id, Order order) {
        Models model = local(username, admin, id);
        if (order.algorithm() != null && !order.algorithm().strip().equalsIgnoreCase(model.getAlgorithm())) {
            throw new ConflictException("The algorithm of model " + id + " is " + model.getAlgorithm());
        }
        if (TRAINING.equals(model.getStatus())) {
            throw alreadyTraining(id);
        }
        ModelRecipe recipe = ModelRecipe.of(model.getAlgorithm(), order.params() == null ? Map.of() : order.params());
        recipe.check(validator);
        String owner = data.owner(order.datasetRef());
        if (!admin && !username.equals(owner)) {
            throw new NotFoundException("You have no " + order.datasetRef());
        }
        return recipe;
    }

    private Models local(String username, boolean admin, long id) {
        Models model = models.get(username, admin, id);
        if (!MERLABCORE.equals(model.getOrigin())) {
            throw new EngineNotInstalledException("modelforge");
        }
        return model;
    }

    private static ConflictException alreadyTraining(long id) {
        return new ConflictException("Model " + id + " is being trained");
    }

    @Override
    public Trained train(String username, long id, Order order, BooleanSupplier cancelled) {
        boolean admin = isAdmin(users, username);
        ModelRecipe recipe = recipe(username, admin, id, order);
        if (!models.startTraining(id)) {
            throw alreadyTraining(id);
        }
        try {
            // from its JSON, as after a restart: both trainings get the very same numbers
            StackElement examples = data.load(username, admin, order.datasetRef());
            String json = DataManagerServiceBean.write(recipe.with(examples).toFile());
            Training training = train(ModelRecipe.ofFile(DataManagerServiceBean.object(json)));
            if (cancelled.getAsBoolean()) {
                throw new ConflictException("The training was cancelled");
            }
            return store(username, id, json, training);
        } catch (RuntimeException | Error e) {
            models.trainingFailed(id);
            throw e;
        }
    }

    private Training train(ModelRecipe recipe) {
        Training training = mlCore.trainAlgorithm(recipe.toRun());
        storesNothing(training.outcome());
        return training;
    }

    private static void storesNothing(AlgorithmOutcome outcome) {
        if (!outcome.toSave().isEmpty()) {
            throw new ConflictException("A model cannot store signals; run the algorithm with POST /ml/algorithms/{id}/runs");
        }
    }

    private Trained store(String username, long id, String json, Training training) {
        long file = Long.parseLong(files.store(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)),
                "model-" + id + "-recipe.json", "application/json", username).id());
        Map<String, Double> metrics = StepValues.metrics(training.outcome());
        int version;
        try {
            version = models.trained(id, file, ModelRecipe.FORMAT, metrics);
        } catch (RuntimeException | Error e) {
            files.delete(file);
            throw e;
        }
        cache.get(file, training::model);
        return new Trained(id, version, file, metrics);
    }

    @Override
    public void checkPrediction(String username, boolean admin, long id, Integer version) {
        recipeOf(username, admin, id, version);
    }

    /** Which recipe predicts. */
    private record Used(int version, long file) {
    }

    private Used recipeOf(String username, boolean admin, long id, Integer version) {
        Models model = local(username, admin, id);
        if (model.getVersion() == null) {
            throw new ConflictException("Model " + id + " has not been trained; use POST /models/" + id + "/train first");
        }
        if (version != null && version > model.getVersion()) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("version", "the model has no version " + version)));
        }
        int used = version == null ? model.getVersion() : version;
        long file = models.files(username, admin, id).stream()
                .filter(one -> ModelRecipe.FORMAT.equals(one.getFormat()) && Integer.valueOf(used).equals(one.getVersion()))
                .findFirst().map(ModelFiles::getFile).orElseThrow(() -> new ConflictException("The recipe of version " + used
                        + " was deleted; train model " + id + " again")).getId();
        return new Used(used, file);
    }

    @Override
    public Prediction predict(String username, boolean admin, long id, Integer version, List<StackElement> inputs) {
        long start = System.nanoTime();
        Used used = recipeOf(username, admin, id, version);
        ModelRecipe recipe = read(used.file());
        TrainedAlgorithm trained = cache.get(used.file(), () -> train(recipe).model());
        List<StackElement> outputs = new ArrayList<>();
        for (StackElement input : inputs) {
            AlgorithmOutcome outcome = trained.run(recipe.toPrediction(
                    input.isReference() ? data.load(username, admin, input.ref()) : input));
            storesNothing(outcome);
            outputs.add(recipe.output(outcome));
        }
        return new Prediction(id, used.version(), outputs, (System.nanoTime() - start) / 1_000_000);
    }

    private ModelRecipe read(long file) {
        try (InputStream content = files.open(file)) {
            String json = new String(content.readAllBytes(), StandardCharsets.UTF_8);
            return ModelRecipe.ofFile(DataManagerServiceBean.object(json));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (IllegalStateException | ValidationFailedException e) {
            throw new ConflictException("File " + file + " is not the recipe of a model");
        }
    }

    /**
     * The roles of today, for a job.
     *
     * @throws ForbiddenException if the user may not use models (any more)
     */
    static boolean isAdmin(UserDao users, String username) {
        Users user = username == null ? null : users.findByUsername(username);
        Set<String> roles = user == null ? Set.of()
                : user.getRolesList().stream().map(Roles::getName).collect(Collectors.toSet());
        if (!roles.contains("ADMIN") && !roles.contains("ANALYST")) {
            throw new ForbiddenException("Only an ANALYST or an ADMIN may use a model");
        }
        return roles.contains("ADMIN");
    }

    private long maxBytes() {
        String standard = ConfigKeys.defaultValue(ConfigKeys.ML_MODEL_CACHE_BYTES).orElseThrow();
        String text = config.find(ConfigKeys.ML_MODEL_CACHE_BYTES).orElse(standard);
        try {
            long bytes = Long.parseLong(text.strip());
            if (bytes >= 0) {
                return bytes;
            }
        } catch (NumberFormatException e) {
            // the same warning as for a negative number
        }
        LOG.warning(ConfigKeys.ML_MODEL_CACHE_BYTES + "=" + text + " is not a number of bytes; " + standard + " counts");
        return Long.parseLong(standard);
    }
}
