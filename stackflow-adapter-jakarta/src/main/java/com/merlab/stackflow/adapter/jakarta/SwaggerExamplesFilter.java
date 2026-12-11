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
package com.merlab.stackflow.adapter.jakarta;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.ml.AlgorithmExamples;
import com.merlab.stackflow.contract.operation.OperationRequests;
import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.examples.Example;

/**
 * Puts the examples of the operations (E5.1, {@link OperationRequests}) and of the algorithms (E6.1,
 * {@link AlgorithmExamples}) into the OpenAPI document: they would be too many annotations. The host names this class in
 * {@code mp.openapi.filter}.
 */
public final class SwaggerExamplesFilter implements OASFilter {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Override
    public void filterOpenAPI(OpenAPI document) {
        Map<String, Example> operations = new LinkedHashMap<>();
        OperationRequests.ALL.forEach(one -> operations.put(one.name(),
                example(one.name() + " · " + one.summary(), one.body())));
        Map<String, Example> algorithms = new LinkedHashMap<>();
        AlgorithmExamples.ALL.forEach(one -> algorithms.put(one.name(),
                example(one.id().substring(one.id().lastIndexOf('.') + 1) + " · " + one.summary(), one.body())));
        put(document, ApiPaths.Operations.RESOURCE + ApiPaths.Operations.EXECUTE, operations);
        put(document, ApiPaths.Ml.RESOURCE + ApiPaths.Ml.ALGORITHM_RUNS, algorithms);
    }

    private static void put(OpenAPI document, String path, Map<String, Example> examples) {
        document.getPaths().getPathItems().forEach((full, item) -> {
            if (full.endsWith(path)) {
                item.getPOST().getRequestBody().getContent().getMediaType(MediaType.APPLICATION_JSON).setExamples(examples);
            }
        });
    }

    private static Example example(String summary, String body) {
        try {
            return OASFactory.createExample().summary(summary).value(JSON.readValue(body, Map.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(summary, e);
        }
    }
}
