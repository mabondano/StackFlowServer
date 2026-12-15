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
package com.merlab.stackflow.scenario;

import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A scenario or a use case as JSON and back (G5.2). The fields are the ones of the request body of {@code /scenarios} and
 * {@code /usecases}. Plain Java.
 */
final class ArchiveContent {

    private static final String NAME = "name";
    private static final String DESCRIPTION = "description";
    private static final String PROJECT_ID = "projectId";
    private static final String PIPELINE_VERSION = "pipelineVersion";
    private static final String DATA = "data";
    private static final String REF = "ref";
    private static final String ROLE = "role";
    private static final String CONFIG = "config";
    private static final String STACK_SNAPSHOT = "stackSnapshot";
    private static final String REFERENCES = "references";
    private static final String TYPE = "type";
    private static final String ID = "id";
    private static final String OPERATIONS = "operations";
    private static final String PARAMS = "params";
    private static final String STEPS = "steps";
    private static final String OUTPUT = "output";

    private ArchiveContent() {
    }

    static String write(ScenarioContent scenario) {
        Map<String, Object> json = new LinkedHashMap<>();
        put(json, NAME, scenario.name());
        put(json, DESCRIPTION, scenario.description());
        put(json, PROJECT_ID, scenario.projectId());
        put(json, PIPELINE_VERSION, scenario.pipelineVersion());
        json.put(DATA, scenario.data().stream().map(data -> {
            Map<String, Object> one = new LinkedHashMap<>();
            put(one, REF, data.ref());
            put(one, ROLE, data.role());
            return one;
        }).toList());
        json.put(CONFIG, scenario.config());
        json.put(STACK_SNAPSHOT, scenario.stackSnapshot().stream().map(PipelineRunRequest::toMap).toList());
        return DataManagerServiceBean.write(json);
    }

    static ScenarioContent scenario(String content) {
        Map<String, Object> json = DataManagerServiceBean.object(content);
        PipelineRunRequest values = PipelineRunRequest.of(Map.of(PipelineRunRequest.PROJECT_ID, 1,
                PipelineRunRequest.STACK_SNAPSHOT, json.get(STACK_SNAPSHOT)));
        Number version = (Number) json.get(PIPELINE_VERSION);
        return new ScenarioContent(text(json, NAME), text(json, DESCRIPTION), id(json, PROJECT_ID),
                version == null ? null : version.intValue(),
                objects(json, DATA).stream().map(one -> new ScenarioContent.Data(text(one, REF), text(one, ROLE))).toList(),
                object(json, CONFIG), values.stackSnapshot());
    }

    static String write(UseCaseContent useCase) {
        Map<String, Object> json = new LinkedHashMap<>();
        put(json, NAME, useCase.name());
        put(json, DESCRIPTION, useCase.description());
        json.put(REFERENCES, useCase.references().stream().map(reference -> {
            Map<String, Object> one = new LinkedHashMap<>();
            put(one, TYPE, reference.type());
            put(one, ID, reference.id());
            put(one, ROLE, reference.role());
            return one;
        }).toList());
        json.put(OPERATIONS, useCase.operations().stream().map(operation -> {
            Map<String, Object> one = new LinkedHashMap<>();
            put(one, NAME, operation.name());
            put(one, PARAMS, operation.params());
            return one;
        }).toList());
        json.put(CONFIG, useCase.config());
        json.put(STEPS, useCase.steps().stream().map(UseCaseStep::toMap).toList());
        put(json, OUTPUT, useCase.output());
        return DataManagerServiceBean.write(json);
    }

    static UseCaseContent useCase(String content) {
        Map<String, Object> json = DataManagerServiceBean.object(content);
        return new UseCaseContent(text(json, NAME), text(json, DESCRIPTION),
                objects(json, REFERENCES).stream().map(one -> new UseCaseContent.Reference(text(one, TYPE), id(one, ID),
                        text(one, ROLE))).toList(),
                objects(json, OPERATIONS).stream().map(one -> new UseCaseContent.Operation(text(one, NAME),
                        object(one, PARAMS))).toList(),
                object(json, CONFIG), objects(json, STEPS).stream().map(UseCaseStep::of).toList(), text(json, OUTPUT));
    }

    private static void put(Map<String, Object> json, String name, Object value) {
        if (value != null) {
            json.put(name, value);
        }
    }

    private static String text(Map<String, Object> json, String name) {
        return (String) json.get(name);
    }

    private static Long id(Map<String, Object> json, String name) {
        Number id = (Number) json.get(name);
        return id == null ? null : id.longValue();
    }

    @SuppressWarnings("unchecked") // written above
    private static Map<String, Object> object(Map<String, Object> json, String name) {
        return (Map<String, Object>) json.get(name);
    }

    @SuppressWarnings("unchecked") // written above
    private static List<Map<String, Object>> objects(Map<String, Object> json, String name) {
        return (List<Map<String, Object>>) json.get(name);
    }
}
