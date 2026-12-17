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
package com.merlab.stackflow.adapter.jakarta.admin;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.admin.ComponentDTO;
import com.merlab.stackflow.contract.admin.MetricsDTO;
import com.merlab.stackflow.contract.admin.MonitorExamples;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.runtime.MonitorService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** How the running server is (K1.3, K2.1): {@code /admin/metrics} and {@code /admin/components}. */
@Path(ApiPaths.Admin.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ADMIN)
@Tag(name = "Monitor", description = "How the running server is.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ADMIN",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "The role is missing",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class MonitorResource {

    private final MonitorService monitor;

    @Inject
    public MonitorResource(MonitorService monitor) {
        this.monitor = monitor;
    }

    @GET
    @Path(ApiPaths.Admin.METRICS)
    @Operation(summary = "The numbers of the server", description = "Needs the role ADMIN. Memory, jobs, streams and "
            + "stack sessions now. A rule of POST /alert-rules without streamId can watch each of them. Prometheus reads "
            + "them at /stackflow/q/metrics, with the same login.")
    @APIResponse(responseCode = "200", description = "Name and value",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = MetricsDTO.class),
                    examples = @ExampleObject(name = "metrics", summary = "One job runs", value = MonitorExamples.METRICS)))
    public MetricsDTO metrics() {
        return new MetricsDTO(now(), monitor.metrics());
    }

    @GET
    @Path(ApiPaths.Admin.COMPONENTS)
    @Operation(summary = "The parts of the installation", description = "Needs the role ADMIN. Database, engines, file "
            + "storage and messaging, checked now. NOT_INSTALLED is no problem: the part is optional.")
    @APIResponse(responseCode = "200", description = "Each part; detail says why one is not UP",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ComponentDTO.class),
                    examples = @ExampleObject(name = "components", summary = "Without ModelForge",
                            value = MonitorExamples.COMPONENTS)))
    public List<ComponentDTO> components() {
        return monitor.components().stream().map(part -> new ComponentDTO(part.name(), part.kind().name(),
                part.state().name(), part.version(), part.detail(), part.properties(), now())).toList();
    }

    private static String now() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
