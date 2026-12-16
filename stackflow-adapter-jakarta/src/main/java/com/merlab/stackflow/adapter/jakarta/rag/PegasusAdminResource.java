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
package com.merlab.stackflow.adapter.jakarta.rag;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ComponentHealthDTO;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /admin/pegasus/reload} (J2.4): PegasusRAG reads its configuration again. */
@Path(ApiPaths.Admin.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ADMIN)
@Tag(name = "RAG")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
public class PegasusAdminResource {

    private final PegasusRagPort pegasus;

    @Inject
    public PegasusAdminResource(PegasusRagPort pegasus) {
        this.pegasus = pegasus;
    }

    @POST
    @Path(ApiPaths.Admin.PEGASUS_RELOAD)
    @Operation(summary = "Start PegasusRAG again", description = "Needs the role ADMIN. It reads its configuration and its "
            + "passwords again, so the server itself need not stop. A question that still runs gets its answer.")
    @APIResponse(responseCode = "200", description = "How it is now: UP, or DEGRADED if the Mac mini is off",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ComponentHealthDTO.class),
                    examples = @ExampleObject(name = "up", summary = "It works", value = RagExamples.RELOADED)))
    @APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                            value = AuthExamples.ERROR_TOKEN_INVALID)))
    @APIResponse(responseCode = "403", description = "Logged in, but without the role ADMIN",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "forbidden", summary = "The role is missing",
                            value = AuthExamples.ERROR_FORBIDDEN)))
    @APIResponse(responseCode = "503", description = "PegasusRAG is not installed, or cannot start",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notInstalled", summary = "This server has no PegasusRAG",
                            value = RagExamples.ERROR_NOT_INSTALLED)))
    public ComponentHealthDTO reload() {
        EngineHealth health = pegasus.reload();
        return new ComponentHealthDTO(health.engine(), health.state().name(), null);
    }
}
