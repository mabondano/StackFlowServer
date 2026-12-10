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

import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.CommonExamples;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.HealthDTO;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.runtime.MonitorService;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code GET /health/live} and {@code GET /health/ready} (DISENO_REST_UNIFICADO §5.1, DISENO_CLASES_REST §5.5).
 * Public. Readiness is {@code 503} only when the database is down; a failing engine gives {@code 200 DEGRADED}.
 */
@Path(ApiPaths.Health.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Health", description = "Is the server alive and able to work? Public, no login needed.")
@PermitAll
public class HealthResource {

    private final MonitorService monitor;

    @Inject
    public HealthResource(MonitorService monitor) {
        this.monitor = monitor;
    }

    /** The process is alive. Checks nothing else, so it never fails while the server answers. */
    @GET
    @Path(ApiPaths.Health.LIVE)
    @Operation(summary = "Liveness: the process answers",
            description = "Checks nothing but the process itself, so it is always UP while the server answers.")
    @APIResponse(responseCode = "200", description = "The process is alive",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = HealthDTO.class),
                    examples = @ExampleObject(name = "up", summary = "Alive", value = CommonExamples.HEALTH_LIVE)))
    public HealthDTO live() {
        return HealthMapper.live();
    }

    /** The server can work: database and engines. */
    @GET
    @Path(ApiPaths.Health.READY)
    @Operation(summary = "Readiness: database and engines",
            description = "State of every component. DOWN (503) only when the database is down; a failing engine "
                    + "gives DEGRADED (200). NOT_INSTALLED is an installation choice, not a failure.")
    @APIResponse(responseCode = "200", description = "UP or DEGRADED: the server can work",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = HealthDTO.class),
                    examples = {
                        @ExampleObject(name = "up", summary = "All UP, optional engines not installed",
                                value = CommonExamples.HEALTH_READY_UP),
                        @ExampleObject(name = "degraded", summary = "An engine is down",
                                value = CommonExamples.HEALTH_READY_DEGRADED)}))
    @APIResponse(responseCode = "503", description = "DOWN: the database does not answer",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = HealthDTO.class),
                    examples = @ExampleObject(name = "down", summary = "Database down",
                            value = CommonExamples.HEALTH_READY_DOWN)))
    @APIResponse(responseCode = "500", description = "Unexpected error",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "internalError", summary = "Unexpected error",
                            value = CommonExamples.ERROR_INTERNAL)))
    public Response ready() {
        EngineHealth health = monitor.health();
        return Response.status(HealthMapper.readyStatus(health)).entity(HealthMapper.toHealth(health)).build();
    }
}
