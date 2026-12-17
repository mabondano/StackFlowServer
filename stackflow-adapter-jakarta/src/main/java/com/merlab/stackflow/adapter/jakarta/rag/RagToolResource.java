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
import com.merlab.stackflow.application.rag.PegasusRagService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.contract.rag.RagToolListDTO;
import com.merlab.stackflow.contract.rag.RagToolResultDTO;
import com.merlab.stackflow.contract.rag.RagToolRunDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.rag.RagTool;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** The small tools of PegasusRAG (J11.1): {@code /rag/tools}. */
@Path(ApiPaths.Rag.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "RAG")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role it needs",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "The role is missing",
                        value = AuthExamples.ERROR_FORBIDDEN)))
@APIResponse(responseCode = "503", description = "PegasusRAG is not installed, or it cannot be used now",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = {
                    @ExampleObject(name = "notInstalled", summary = "This server has no PegasusRAG",
                            value = RagExamples.ERROR_NOT_INSTALLED),
                    @ExampleObject(name = "unavailable", summary = "The Mac mini is off",
                            value = RagExamples.ERROR_UNAVAILABLE)}))
public class RagToolResource {

    private static final String BYTES = "contentBase64";

    private final PegasusRagPort pegasus;
    private final PegasusRagService service;

    @Inject
    public RagToolResource(PegasusRagPort pegasus, PegasusRagService service) {
        this.pegasus = pegasus;
        this.service = service;
    }

    @GET
    @Path(ApiPaths.Rag.TOOLS)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "The small tools of PegasusRAG",
            description = "They write, read and list files in the output folder of "
            + "PegasusRAG. No model is needed.")
    @APIResponse(responseCode = "200", description = "The tools",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RagToolListDTO.class),
                    examples = @ExampleObject(name = "tools", summary = "Two of them",
                            value = RagExamples.TOOLS)))
    public RagToolListDTO tools() {
        return PegasusRagMapper.toTools(pegasus.tools());
    }

    @POST
    @Path(ApiPaths.Rag.TOOL_RUNS)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Run a tool",
            description = "For generate-midi-file, content is a list of chords. A file that a tool "
            + "makes is also stored in /files: ref is its reference.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = RagToolRunDTO.class),
            examples = @ExampleObject(name = "midi", summary = "For generate-midi-file",
                        value = RagExamples.TOOL_RUN)))
    @APIResponse(responseCode = "200", description = "What it did",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RagToolResultDTO.class),
                    examples = @ExampleObject(name = "result", summary = "A MIDI file",
                            value = RagExamples.TOOL_RESULT)))
    @APIResponse(responseCode = "404", description = "There is no such tool",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    @APIResponse(responseCode = "422", description = "The tool failed; the message says why",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public RagToolResultDTO run(
            @Parameter(description = "Id of a tool of GET /rag/tools", example = "generate-midi-file")
            @PathParam(ApiPaths.Params.ID) String id,
            @Valid @NotNull RagToolRunDTO body, @Context SecurityContext security) {
        Map<String, String> parameters = new HashMap<>(body.parameters());
        String bytes = parameters.remove(BYTES);
        RagTool.Result result = pegasus.runTool(id, parameters, bytes == null ? null : decode(bytes));
        String ref = result.file() == null ? null
                : service.store(security.getUserPrincipal().getName(), List.of(result.file())).get(0).id();
        return new RagToolResultDTO(result.message(), result.metadata(), ref);
    }

    private static byte[] decode(String bytes) {
        try {
            return Base64.getDecoder().decode(bytes);
        } catch (IllegalArgumentException e) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("parameters." + BYTES, "is not Base64")));
        }
    }
}
