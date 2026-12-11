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
package com.merlab.stackflow.adapter.jakarta.operation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.operation.OperationRequests;
import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.examples.Example;

/**
 * Puts {@link OperationRequests} into the OpenAPI document (E5.1), as the examples of
 * {@code POST /operations/{token}/execute}: one per operation would be too many annotations. The host names this class in
 * {@code mp.openapi.filter}.
 */
public final class OperationExamplesFilter implements OASFilter {

    private static final String PATH = ApiPaths.Operations.RESOURCE + ApiPaths.Operations.EXECUTE;
    private static final ObjectMapper JSON = new ObjectMapper();

    @Override
    public void filterOpenAPI(OpenAPI document) {
        Map<String, Example> examples = new LinkedHashMap<>();
        OperationRequests.ALL.forEach(request -> examples.put(request.name(), example(request)));
        document.getPaths().getPathItems().forEach((path, item) -> {
            if (path.endsWith(PATH)) {
                item.getPOST().getRequestBody().getContent().getMediaType(MediaType.APPLICATION_JSON).setExamples(examples);
            }
        });
    }

    private static Example example(OperationRequests.Request request) {
        try {
            return OASFactory.createExample().summary(request.name() + " · " + request.summary())
                    .value(JSON.readValue(request.body(), Map.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(request.name(), e);
        }
    }
}
