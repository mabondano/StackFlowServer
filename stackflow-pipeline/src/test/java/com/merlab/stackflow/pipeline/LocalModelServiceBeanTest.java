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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.ml.LocalModelService.Order;
import com.merlab.stackflow.application.ml.LocalModelService.Prediction;
import com.merlab.stackflow.application.ml.LocalModelService.Trained;
import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.application.ml.ModelService;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.TrainedAlgorithm;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.StoredFiles;
import com.merlab.stackflow.storage.entity.Users;
import com.merlab.stackflow.storage.file.FileStorageService;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link LocalModelServiceBean} (H2.2) with a MerLabCore that only counts. */
class LocalModelServiceBeanTest {

    private static final String FOREST = "com.merlab.signals.ml.RandomForestProcessor";
    private static final Map<String, Object> PARAMS = Map.of("params", Map.of("seed", 42),
            "actions", List.of(Map.of("name", "train", "data", Map.of("data", "$stack"))),
            "predict", Map.of("name", "predict", "data", Map.of("features", "$stack")));
    private static final Order ORDER = new Order("dataset:3", null, PARAMS);

    private final ModelService models = mock(ModelService.class);
    private final MLCoreService mlCore = mock(MLCoreService.class);
    private final DataManagerService data = mock(DataManagerService.class);
    private final FileStorageService files = mock(FileStorageService.class);
    private final UserDao users = mock(UserDao.class);
    private final TrainedAlgorithm trained = mock(TrainedAlgorithm.class);
    private final Models model = new Models(null, "flowers", "MERLABCORE", FOREST);
    private byte[] stored;
    private LocalModelServiceBean service;

    @BeforeEach
    void setUp() throws Exception {
        CatalogEntry entry = mock(CatalogEntry.class);
        when(entry.kind()).thenReturn(CatalogEntry.Kind.ALGORITHM);
        when(entry.executable()).thenReturn(true);
        when(mlCore.algorithm(FOREST)).thenReturn(entry);
        when(mlCore.shape(FOREST)).thenReturn(Optional.of(new AlgorithmShape(List.of(),
                List.of(new AlgorithmShape.Call("train", List.of()), new AlgorithmShape.Call("predict", List.of())))));
        when(mlCore.trainAlgorithm(any())).thenReturn(new TrainedAlgorithm.Training(
                new AlgorithmOutcome(List.of(), Map.of("treeCount", 5), List.of()), trained));
        when(trained.bytes()).thenReturn(1000L);
        when(trained.run(any())).thenReturn(new AlgorithmOutcome(
                List.of(new AlgorithmOutcome.ActionResult("predict", 1, null)), Map.of(), List.of()));
        Users ana = mock(Users.class);
        when(ana.getRolesList()).thenReturn(List.of(new Roles(1L, "ANALYST")));
        when(users.findByUsername("ana")).thenReturn(ana);
        when(models.get("ana", false, 2)).thenReturn(model);
        when(models.startTraining(2)).thenReturn(true);
        when(models.trained(anyLong(), anyLong(), any(), any())).thenReturn(1);
        when(data.owner("dataset:3")).thenReturn("ana");
        when(data.load("ana", false, "dataset:3")).thenReturn(new StackElement(ElementType.DATASET, null,
                Map.of("inputs", List.of(List.of(1, 2)), "targets", List.of(List.of(0))), null));
        StoredFile file = new StoredFile("12", "r.json", "application/json", 1, "", null, null, "ana");
        when(files.store(any(), any(), any(), eq("ana"))).thenAnswer(call -> {
            stored = call.getArgument(0, InputStream.class).readAllBytes();
            return file;
        });
        when(files.open(12)).thenAnswer(call -> new ByteArrayInputStream(stored));
        MerLabCorePort merLabCore = mock(MerLabCorePort.class);
        when(merLabCore.listRpnOperations()).thenReturn(List.of());
        ConfigProvider config = mock(ConfigProvider.class);
        when(config.find(any())).thenReturn(Optional.empty());
        service = new LocalModelServiceBean(models, mlCore, merLabCore, data, files, users, config);
    }

    private void hasVersionOne() {
        model.setVersion(1);
        StoredFiles file = mock(StoredFiles.class);
        when(file.getId()).thenReturn(12L);
        when(models.files("ana", false, 2)).thenReturn(List.of(new ModelFiles(2L, 1, "recipe", file)));
    }

    private static List<StackElement> inputs() {
        return List.of(StackElement.vector(List.of(8.5, 8.0)), StackElement.vector(List.of(1.0, 1.0)));
    }

    @Test
    void theRecipeHasTheDataAndTrainsAgainAfterARestart() throws Exception {
        Trained result = service.train("ana", 2, ORDER, () -> false);
        assertEquals(new Trained(2, 1, 12, Map.of("treeCount", 5.0)), result);
        String recipe = new String(stored);
        assertTrue(recipe.contains("\"inputs\":[[1.0,2.0]]") || recipe.contains("\"inputs\":[[1,2]]"), recipe);
        assertTrue(recipe.contains("\"features\":\"$stack\""), recipe);

        hasVersionOne();
        Prediction prediction = service.predict("ana", false, 2, null, inputs());
        assertEquals(List.of(StackElement.scalar(1), StackElement.scalar(1)), prediction.outputs());
        assertEquals(1, prediction.version());
        verify(mlCore, times(1)).trainAlgorithm(any()); // it was still there

        LocalModelServiceBeanTest restarted = new LocalModelServiceBeanTest();
        restarted.setUp();
        restarted.stored = stored;
        restarted.hasVersionOne();
        restarted.service.predict("ana", false, 2, 1, inputs());
        restarted.service.predict("ana", false, 2, 1, inputs());
        verify(restarted.mlCore, times(1)).trainAlgorithm(any(AlgorithmRun.class));
    }

    @Test
    void aFailedOrCancelledTrainingStoresNothing() {
        assertThrows(ConflictException.class, () -> service.train("ana", 2, ORDER, () -> true));
        doThrow(new ConflictException("no")).when(mlCore).trainAlgorithm(any());
        assertThrows(ConflictException.class, () -> service.train("ana", 2, ORDER, () -> false));
        verify(models, times(2)).trainingFailed(2);
        verify(files, never()).store(any(), any(), any(), any());
    }

    @Test
    void aModelThatIsGoneLeavesNoFile() {
        when(models.trained(anyLong(), anyLong(), any(), any())).thenThrow(new NotFoundException("gone"));
        assertThrows(NotFoundException.class, () -> service.train("ana", 2, ORDER, () -> false));
        verify(files).delete(12);
    }

    @Test
    void whoMayTrainWhat() {
        when(data.owner("dataset:3")).thenReturn("eva");
        assertThrows(NotFoundException.class, () -> service.check("ana", false, 2, ORDER));
        assertThrows(ForbiddenException.class, () -> service.train("nobody", 2, ORDER, () -> false));
        when(models.get("ana", false, 3)).thenReturn(new Models(null, "voice", "MODELFORGE", "lora"));
        assertThrows(EngineNotInstalledException.class, () -> service.check("ana", false, 3, ORDER));
        assertThrows(ConflictException.class, () -> service.check("ana", false, 2, new Order("dataset:3", "other", PARAMS)));
        when(data.owner("dataset:3")).thenReturn("ana");
        model.setStatus("TRAINING");
        assertThrows(ConflictException.class, () -> service.check("ana", false, 2, ORDER));
        model.setStatus("READY");
        when(models.startTraining(2)).thenReturn(false);
        assertThrows(ConflictException.class, () -> service.train("ana", 2, ORDER, () -> false));
        verify(models, never()).trainingFailed(2); // it belongs to the other training
    }

    private String wrong(String name, Object value) {
        Map<String, Object> params = new HashMap<>(PARAMS);
        params.put(name, value);
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> service.check("ana", false, 2, new Order("dataset:3", null, params)));
        return e.details().get(0).field();
    }

    @Test
    void aWrongRecipeIsNamed() {
        service.check("ana", false, 2, new Order("dataset:3", FOREST.toUpperCase(), PARAMS));
        assertEquals("params.mode", wrong("mode", "sync"));
        assertEquals("params.output", wrong("output", 3));
        assertEquals("params.predict", wrong("predict", null));
        assertEquals("params.predict.data", wrong("predict", Map.of("name", "predict", "data", Map.of("features", 1))));
        assertEquals("params.predict.name", wrong("predict", Map.of("name", "guess", "data", Map.of("features", "$stack"))));
        assertEquals("params.actions", wrong("actions", List.of(Map.of("name", "train"))));
        assertEquals("params.actions[0].name",
                wrong("actions", List.of(Map.of("name", "learn", "data", Map.of("data", "$stack")))));
    }

    @Test
    void whatCannotPredict() {
        assertThrows(ConflictException.class, () -> service.predict("ana", false, 2, null, inputs()));
        hasVersionOne();
        assertThrows(ValidationFailedException.class, () -> service.predict("ana", false, 2, 2, inputs()));
        stored = "{\"k\":3}".getBytes();
        assertThrows(ConflictException.class, () -> service.predict("ana", false, 2, null, inputs()));
        when(models.files("ana", false, 2)).thenReturn(List.of());
        assertThrows(ConflictException.class, () -> service.predict("ana", false, 2, null, inputs()));
    }
}
