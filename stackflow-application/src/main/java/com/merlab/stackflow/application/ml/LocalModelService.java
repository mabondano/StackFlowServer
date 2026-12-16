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

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Trains the {@code MERLABCORE} models of {@link ModelService} on this server and predicts with them (H2.2, DA-022). It
 * stores the recipe of each training; the trained model itself stays in memory while there is room.
 */
public interface LocalModelService {

    /**
     * An order to train.
     *
     * @param datasetRef such as {@code dataset:3}; the recipe calls it {@code "$stack"}
     * @param algorithm  {@code null}, or the algorithm of the model, as a check
     * @param params     {@code create}, {@code params} and {@code actions} as in a run of the algorithm, {@code predict}
     *                   (the action that uses the model; its {@code "$stack"} is the input), and {@code output} if the
     *                   prediction is not the value of that action
     */
    record Order(String datasetRef, String algorithm, Map<String, Object> params) {
    }

    /** @param fileId id of the recipe, a file of the model */
    record Trained(long modelId, int version, long fileId, Map<String, Double> metrics) {
    }

    /** @param outputs one for each input */
    record Prediction(long modelId, int version, List<StackElement> outputs, long latencyMs) {
    }

    /**
     * Checks an order without calculating.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if the user has no such model or no such data
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if {@code params} are wrong
     * @throws com.merlab.stackflow.domain.error.ConflictException if the model is being trained, or has another algorithm
     * @throws com.merlab.stackflow.domain.error.EngineNotInstalledException for a {@code MODELFORGE} model
     */
    void check(String username, boolean admin, long id, Order order);

    /**
     * Checks the order again and trains a new version. The versions before it stay, also if it fails.
     *
     * @param username  its roles are read from the database
     * @param cancelled if it says so at the end, nothing is stored
     */
    Trained train(String username, long id, Order order, BooleanSupplier cancelled);

    /** Whether the model can predict, with the same exceptions as {@link #predict}, without calculating. */
    void checkPrediction(String username, boolean admin, long id, Integer version);

    /**
     * Predicts each input by itself.
     *
     * @param version {@code null} for the last one
     * @param inputs  values, or references of the data of the user
     * @throws com.merlab.stackflow.domain.error.ConflictException if the model has not been trained, or its recipe was
     *         deleted
     */
    Prediction predict(String username, boolean admin, long id, Integer version, List<StackElement> inputs);
}
