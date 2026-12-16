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
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.contract.rag.RunLogAnalysisDTO;
import com.merlab.stackflow.contract.rag.RunLogDTO;
import com.merlab.stackflow.contract.rag.RunLogListDTO;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /rag/run-logs} (J1.3, DISENO_CLASES_REST §3.9): the logs that PegasusRAG writes. Read-only. */
@Path(ApiPaths.Rag.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.AUDITOR)
@Tag(name = "RAG")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role AUDITOR",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "The role is missing",
                        value = AuthExamples.ERROR_FORBIDDEN)))
@APIResponse(responseCode = "503", description = "PegasusRAG is not installed, or it cannot be used now",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "notInstalled", summary = "This server has no PegasusRAG",
                        value = RagExamples.ERROR_NOT_INSTALLED)))
public class RagRunLogResource {

    private static final String ID = "Name of the log, from GET /rag/run-logs";
    /** A name, never a path. */
    private static final String NAME = "(?!\\.+$)[^/\\\\]{1,200}";
    private static final String NOT_FOUND = "There is no such log";

    private final PegasusRagPort pegasus;

    @Inject
    public RagRunLogResource(PegasusRagPort pegasus) {
        this.pegasus = pegasus;
    }

    @GET
    @Path(ApiPaths.Rag.RUN_LOGS)
    @Operation(summary = "List the run logs", description = "Needs the role AUDITOR. The newest first, without their lines.")
    @APIResponse(responseCode = "200", description = "The logs, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RunLogListDTO.class),
                    examples = @ExampleObject(name = "one", summary = "One log", value = RagExamples.RUN_LOGS)))
    public RunLogListDTO list(@Parameter(description = "Most logs to show, 1 to " + RunLogListDTO.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + RunLogListDTO.DEFAULT_LIMIT) @Min(1) @Max(RunLogListDTO.MAX_LIMIT)
            int limit) {
        return PegasusRagMapper.toRunLogs(pegasus.runLogs(limit));
    }

    @GET
    @Path(ApiPaths.Rag.RUN_LOG)
    @Operation(summary = "Read a run log", description = "Needs the role AUDITOR. With all its lines.")
    @APIResponse(responseCode = "200", description = "The log",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RunLogDTO.class),
                    examples = @ExampleObject(name = "log", summary = "One log", value = RagExamples.RUN_LOG)))
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown log",
                            value = RagExamples.ERROR_RUN_LOG)))
    public RunLogDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) @Pattern(regexp = NAME) String id) {
        return PegasusRagMapper.toDTO(pegasus.runLog(id));
    }

    @GET
    @Path(ApiPaths.Rag.RUN_LOG_RAW)
    @Produces(MediaType.TEXT_PLAIN)
    @Operation(summary = "Read a run log as it is", description = "Needs the role AUDITOR. The text that PegasusRAG wrote.")
    @APIResponse(responseCode = "200", description = "The text", content = @Content(mediaType = MediaType.TEXT_PLAIN))
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown log",
                            value = RagExamples.ERROR_RUN_LOG)))
    public String raw(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) @Pattern(regexp = NAME) String id) {
        return pegasus.runLogText(id);
    }

    @GET
    @Path(ApiPaths.Rag.RUN_LOG_ANALYSIS)
    @Operation(summary = "What a run log says", description = "Needs the role AUDITOR. PegasusRAG finds the model, time, "
            + "sources and errors in it.")
    @APIResponse(responseCode = "200", description = "The main facts",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RunLogAnalysisDTO.class),
                    examples = @ExampleObject(name = "analysis", summary = "One run",
                            value = RagExamples.RUN_LOG_ANALYSIS)))
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown log",
                            value = RagExamples.ERROR_RUN_LOG)))
    public RunLogAnalysisDTO analysis(
            @Parameter(description = ID) @PathParam(ApiPaths.Params.ID) @Pattern(regexp = NAME) String id) {
        return PegasusRagMapper.toDTO(pegasus.analyzeRunLog(id));
    }
}
