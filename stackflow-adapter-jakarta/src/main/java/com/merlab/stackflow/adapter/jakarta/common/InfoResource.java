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
package com.merlab.stackflow.adapter.jakarta.common;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.CommonExamples;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.InfoDTO;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.registry.OperationRegistry;
import com.merlab.stackflow.runtime.BuildInfo;
import com.merlab.stackflow.runtime.MonitorService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code GET /info}: version, build time and engines of this installation (DISENO_REST_UNIFICADO §5.1).
 * Clients such as FlowScope hide features whose engine is {@code NOT_INSTALLED}.
 *
 * <p>Needs a login (C3.3); role USER of the design = VIEWER, so every role (C3.4).</p>
 */
@Path(ApiPaths.Info.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Info", description = "What this installation is and offers.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token, or an invalid or expired one (C3.3)",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@RolesAllowed(Roles.VIEWER)
public class InfoResource {

    private final MonitorService monitor;
    private final OperationRegistry registry;
    private final MLCoreService mlCore;

    @Inject
    public InfoResource(MonitorService monitor, OperationRegistry registry, MLCoreService mlCore) {
        this.monitor = monitor;
        this.registry = registry;
        this.mlCore = mlCore;
    }

    @GET
    @Operation(summary = "Version, engines and counters of this installation",
            description = "Engines are UP, DEGRADED, DOWN or NOT_INSTALLED; clients hide what is not installed. "
                    + "Engines and counters appear as they are added to the server. GET /operations and "
                    + "GET /ml/examples list what is counted here.")
    @APIResponse(responseCode = "200", description = "Information about this installation",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = InfoDTO.class),
                    examples = @ExampleObject(name = "withMerLabCore",
                            summary = "MerLabCore installed, optional engines not installed",
                            value = CommonExamples.INFO)))
    @APIResponse(responseCode = "500", description = "Unexpected error",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "internalError", summary = "Unexpected error",
                            value = CommonExamples.ERROR_INTERNAL)))
    public InfoDTO info() {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("rpnOperations", registry.count(OperationSource.MERLABCORE_RPN));
        counts.put("algorithms", registry.count(OperationSource.MERLABCORE_ALGORITHM));
        counts.put("examples", (long) mlCore.examples(CatalogQuery.ALL).size());
        return HealthMapper.toInfo(BuildInfo.current(), monitor.health(), counts);
    }
}
